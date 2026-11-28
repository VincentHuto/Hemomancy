package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The arc tap, Ductilis's school light (blood moveset, stage 3), on Synaptic Jolt's kit ({@link SynapticArcRules} holds
 * its numbers). A left click in the weapon grip picks the nearest body in a wide cone and jolts it lightly, laying
 * Disrupted; a second tap on the same body inside the circuit window closes the circuit, hits harder and lays a short
 * Conductive Mark. With no body in the cone an aimed conductor is energized for the same price; with nothing at all a
 * bolt fizzles to the cone's end, free.
 *
 * <p>A tap pays through its own {@link #SOURCE}, priced by Synaptic Jolt's cost ledger, and burns no Temper, as a lash
 * tap does. Every click is taken ({@link #strike} returns true), so the plain whip never fires in its place: one while it
 * cools, or one it cannot pay for (which says so), does nothing.
 *
 * <p>The last tap and the bodies each caster has circuit-marked are session maps, cleared through
 * {@code TransientServerStateEvents}. Server only, but for {@link #wants}.
 */
public final class SynapticArcLight implements LightStrike {
	/** The tap's own price: one-off, and never reaching into the Sanguine Reserve. */
	public static final BloodAccounting.Source SOURCE = BloodAccounting.Source.of("synaptic_arc_tap", Category.CAST, true);

	/** One caster's last tap: the body it struck (-1 for none) and when. */
	private record Tap(int body, long at) {
	}

	private static final Map<UUID, Tap> LAST = new HashMap<>();
	/** Caster to body id to the game tick that caster last circuit-marked it. */
	private static final Map<UUID, Map<Integer, Long>> MARKED = new HashMap<>();

	@Override
	public boolean wants(Player player) {
		return !player.isUsingItem();
	}

	@Override
	public boolean strike(ServerPlayer player) {
		if (!wants(player)) return false;
		BloodManipulation owner = ManipulationInit.synaptic_jolt.get();
		if (!(player.level() instanceof ServerLevel level)) return false;
		long now = level.getGameTime();
		Tap last = LAST.get(player.getUUID());
		if (!SynapticArcRules.ready(last == null ? -1L : last.at(), now)) return true;
		if (!HemoCapabilityAccess.getBloodVolume(player).isActive() || Paralysis.blocksActions(player)
				|| UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) return true;
		double range = SynapticArcRules.RANGE * SkillPointHelper.getSanguineReachMultiplier(player);
		LivingEntity body = body(player, range);
		if (body == null) {
			if (aimsAtConductor(player, range)) {
				if (!pay(player, owner)) return true;
				LAST.put(player.getUUID(), new Tap(-1, now));
				try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
					ConductionManager.energizeAimed(player, range, new Discharge());
				}
				return true;
			}
			// Nothing to strike: a thin bolt runs out to the end of the cone, unpaid.
			LAST.put(player.getUUID(), new Tap(-1, now));
			Vec3 eye = player.getEyePosition();
			DuctilisLightningEffects.conductorStrike(player,
					ManipulationCombatHelper.clipToGeometry(player, eye.add(player.getLookAngle().scale(range))));
			level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.2F, 2.0F);
			return true;
		}
		if (!pay(player, owner)) return true;
		boolean circuit = last != null && SynapticArcRules.closesCircuit(last.body(), last.at(), body.getId(), now);
		LAST.put(player.getUUID(), new Tap(body.getId(), now));
		jolt(player, level, owner, body, circuit);
		if (circuit && SynapticArcRules.mayMark(markedAt(player, body), now)) {
			// After the hit, so the circuit's own jolt does not fire the arc of the level it lays.
			SchoolHitHelper.charge(player, body, SynapticArcRules.CIRCUIT_CHARGE_LEVELS);
			Map<Integer, Long> marked = MARKED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
			// A mark old enough to lay again reads as none, so it leaves the map rather than gather in it.
			marked.values().removeIf(at -> SynapticArcRules.mayMark(at, now));
			marked.put(body.getId(), now);
		}
		return true;
	}

	/** The jolt itself: the bolt, the hit (Disrupted), the conductors the body touches made live. */
	private static void jolt(ServerPlayer player, ServerLevel level, BloodManipulation owner, LivingEntity body, boolean circuit) {
		try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
			Discharge discharge = new Discharge();
			DuctilisLightningEffects.synapticJolt(player, body);
			if (ConductionManager.claimHit(player, body, discharge)) {
				float damage = SynapticArcRules.damage(circuit, SkillPointHelper.getCrimsonMasteryMultiplier(player), 1.0D);
				if (ManipulationCombatHelper.hurt(owner, player, body, level, damage, SynapticArcRules.DISRUPTED_TICKS, 1)) {
					ConductionManager.energizeTouching(player, body, discharge);
				}
			}
		}
		Vec3 chest = body.getBoundingBox().getCenter();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.NERVE_HIT, chest, body.position(), 0.6D, 10, circuit ? 2 : 1);
		level.playSound(null, body.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F,
				circuit ? 1.6F : 1.9F);
	}

	/**
	 * The tap's price, through Synaptic Jolt's cost ledger and the tap's own source, no Temper. False, with the short
	 * line shown, when it cannot be met whole.
	 */
	private static boolean pay(ServerPlayer player, BloodManipulation owner) {
		double price = SynapticArcRules.TAP_ML * ManipulationCostLedger.collect(player, owner, 1.0D, null).totalMultiplier();
		if (!BloodAccounting.canPayInFull(player, price, SOURCE) || !BloodAccounting.pay(player, price, SOURCE).satisfied()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.blood_manipulation.not_enough_blood_to_be_shed")
					.withStyle(ChatFormatting.RED), true);
			return false;
		}
		return true;
	}

	/** The nearest body in the cone the caster may harm and can see, or null. */
	@Nullable
	public static LivingEntity body(Player player, double range) {
		Vec3 eye = player.getEyePosition();
		return ManipulationCombatHelper.cone(player, eye, player.getLookAngle(), range, SynapticArcRules.CONE_DOT).stream()
				.filter(body -> body != player && body.isAlive())
				.min(Comparator.comparingDouble((LivingEntity body) -> body.getBoundingBox().getCenter().distanceToSqr(eye))
						.thenComparingInt(LivingEntity::getId))
				.orElse(null);
	}

	/** Whether the look rests on a conductor block (water included) within {@code range}. */
	private static boolean aimsAtConductor(ServerPlayer player, double range) {
		Vec3 eye = player.getEyePosition();
		BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
		if (hit.getType() != HitResult.Type.BLOCK) return false;
		BlockPos pos = hit.getBlockPos();
		return ConductionManager.isConductor(player.level(), pos);
	}

	private static long markedAt(Player player, LivingEntity body) {
		Map<Integer, Long> mine = MARKED.get(player.getUUID());
		Long at = mine == null ? null : mine.get(body.getId());
		return at == null ? -1L : at;
	}

	/** Ticks until {@code player}'s next tap may strike; 0 when it may. Server only. */
	public static int readyIn(ServerPlayer player) {
		Tap last = LAST.get(player.getUUID());
		return SynapticArcRules.readyIn(last == null ? -1L : last.at(), player.level().getGameTime());
	}

	public static void clearSessionState() {
		LAST.clear();
		MARKED.clear();
	}

	public static void logout(Player player) {
		LAST.remove(player.getUUID());
		MARKED.remove(player.getUUID());
	}
}
