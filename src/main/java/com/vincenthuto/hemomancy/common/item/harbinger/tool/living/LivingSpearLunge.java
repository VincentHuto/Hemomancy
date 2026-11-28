package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Living Spear's lunge finisher (weapon forms in the moveset, 2026-11-28): the riptide lunge passes through
 * Illuminated bodies instead of stopping on the first body it touches, spending each one's light to strike it
 * ({@link LivingSpearLuxRules#lungeStrike}). A plain body stops the lunge as it always did.
 *
 * <p>Vanilla stops a spin on the first living body in the box it swept ({@code LivingEntity.checkAutoSpinAttack});
 * {@link #passThrough} is handed that list on both sides and takes the lit bodies out of it, so the client's predicted
 * lunge and the server's agree. Only the server strikes and spends. Which bodies one lunge has passed is session state:
 * a lunge begins in {@link LivingSpearItem#releaseUsing} ({@link #begin}), the server side is cleared through
 * {@code TransientServerStateEvents} and on logout, the client side on the client's logout.
 */
public final class LivingSpearLunge {
	public static final String ABILITY = "living_spear_lunge";
	private static final Map<UUID, Set<UUID>> SERVER_PASSED = new HashMap<>();
	private static final Map<UUID, Set<UUID>> CLIENT_PASSED = new HashMap<>();
	/** Where each server-side lunge stood when it last swept, so the server sweeps the path the client moved it along. */
	private static final Map<UUID, Vec3> SERVER_LAST = new HashMap<>();

	private LivingSpearLunge() {
	}

	/** A new lunge: it has passed through nothing yet. */
	public static void begin(Player player) {
		passed(player).put(player.getUUID(), new HashSet<>());
		if (!player.level().isClientSide) SERVER_LAST.put(player.getUUID(), player.position());
	}

	/**
	 * The bodies the lunge's box touched, less the Illuminated ones it passes through this tick or already passed. A body
	 * it passes is struck once per lunge, server side, and its light is spent.
	 */
	public static List<Entity> passThrough(LivingEntity spinner, List<Entity> touched) {
		if (!(spinner instanceof Player player)
				|| !(player.getMainHandItem().getItem() instanceof LivingSpearItem spear)) return touched;
		Set<UUID> passed = passed(player).computeIfAbsent(player.getUUID(), ignored -> new HashSet<>());
		if (player.level() instanceof ServerLevel level) sweep(level, player, spear, passed);
		if (touched.isEmpty()) return touched;
		List<Entity> left = new ArrayList<>(touched.size());
		for (Entity entity : touched) {
			if (entity instanceof LivingEntity body && body != player) {
				if (passed.contains(body.getUUID())) continue;
				if (LivingSpearLuxRules.lungePasses(lit(player, body), passed.size())) {
					passed.add(body.getUUID());
					if (player.level() instanceof ServerLevel level) strike(level, player, spear, player.getMainHandItem(), body);
					continue;
				}
			}
			left.add(entity);
		}
		return left;
	}

	/**
	 * The server's own pass: a player's lunge is moved by their client, between server ticks, so the box vanilla sweeps
	 * on the server is only where the player stands now. The server sweeps instead from where the lunge stood at its
	 * last tick to where it stands now, and strikes the lit bodies on that path, nearest first. The client, which moves
	 * the player, stops the lunge on a plain body as vanilla does.
	 */
	private static void sweep(ServerLevel level, Player player, LivingSpearItem spear, Set<UUID> passed) {
		Vec3 now = player.position();
		Vec3 last = SERVER_LAST.getOrDefault(player.getUUID(), now);
		SERVER_LAST.put(player.getUUID(), now);
		var box = player.getBoundingBox().minmax(player.getBoundingBox().move(last.subtract(now)));
		List<LivingEntity> path = level.getEntitiesOfClass(LivingEntity.class, box, body -> body != player && body.isAlive());
		path.sort(java.util.Comparator.comparingDouble(body -> body.distanceToSqr(last)));
		for (LivingEntity body : path) {
			if (passed.contains(body.getUUID()) || !LivingSpearLuxRules.lungePasses(lit(player, body), passed.size())) continue;
			passed.add(body.getUUID());
			strike(level, player, spear, player.getMainHandItem(), body);
		}
	}

	/** Whether the lunge may pass through {@code body}: it carries light and is a body the caster may harm. */
	private static boolean lit(Player player, LivingEntity body) {
		if (!body.isAlive() || !SchoolStates.has(body, SchoolState.ILLUMINATED)) return false;
		return player.level().isClientSide
				? !player.isAlliedTo(body) && !body.isAlliedTo(player)
				: ManipulationCombatHelper.canHarm(player, body);
	}

	/** The light spent: the strike, then the light cleared once it landed, and the flare and beam left behind. */
	private static void strike(ServerLevel level, Player player, LivingSpearItem spear, ItemStack stack, LivingEntity body) {
		SchoolHitContext hit = SchoolHitContext.direct(Hemomancy.rloc(ABILITY), EnumBloodTemper.LUX,
				TemperWeaponHelper.getWeaponSecondaryTemper(stack).orElse(null), player)
				.withRole(SchoolHitContext.Role.EXPLOIT_STATE);
		float amount = LivingSpearLuxRules.lungeStrike(spear.getLivingAttackDamage());
		// The lunge may have touched this body a tick ago without stopping; its hurt immunity must not swallow the strike.
		int immunity = body.invulnerableTime;
		body.invulnerableTime = 0;
		boolean landed;
		try {
			landed = body.hurt(SchoolDamage.attributed(player.damageSources().playerAttack(player), hit, player), amount);
		} finally {
			body.invulnerableTime = Math.max(immunity, body.invulnerableTime);
		}
		if (!landed) return;
		SchoolStates.clear(body, SchoolState.ILLUMINATED);
		Vec3 chest = body.position().add(0.0D, body.getBbHeight() * 0.55D, 0.0D);
		Vec3 heading = player.getDeltaMovement().lengthSqr() > 1.0E-4D ? player.getDeltaMovement().normalize()
				: player.getLookAngle();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE, chest, chest,
				LivingSpearLuxRules.LUNGE_FLARE_RADIUS, LivingSpearLuxRules.LUNGE_FLARE_TICKS);
		// The lunge's line run on through the body, so the pass reads as a pass and not a stop.
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WHITE_VERDICT, chest.subtract(heading.scale(1.2D)),
				chest.add(heading.scale(1.8D)), 0.45D, LivingSpearLuxRules.LUNGE_FLARE_TICKS);
		level.playSound(null, body.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9F, 1.7F);
	}

	private static Map<UUID, Set<UUID>> passed(Player player) {
		return player.level().isClientSide ? CLIENT_PASSED : SERVER_PASSED;
	}

	public static void logout(Player player) {
		SERVER_PASSED.remove(player.getUUID());
		SERVER_LAST.remove(player.getUUID());
	}

	public static void clearSessionState() {
		SERVER_PASSED.clear();
		SERVER_LAST.clear();
	}

	public static void clearClientState() {
		CLIENT_PASSED.clear();
	}
}
