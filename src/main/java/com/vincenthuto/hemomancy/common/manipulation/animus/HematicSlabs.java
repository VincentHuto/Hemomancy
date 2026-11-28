package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Hematic Slab's session (blood moveset, stage 3): at most one standing slab per caster, the ticks it has been
 * held, and every way it ends. A struck slab charges its caster for each point it soaks ({@link #SOURCE}, no Temper)
 * and bursts when its pool is spent or a strike cannot be paid; a fall or a burst starts the entry's cooldown; the
 * caster's death or logout drops it at once with no fall. A projectile of the caster's own, or of anyone the caster may
 * not harm, passes through it. Session state, cleared and removed on logout through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class HematicSlabs {
	/** What the slab soaks is paid by its caster here: a recurring guard's price, never reaching into the Reserve. */
	public static final BloodAccounting.Source SOURCE = BloodAccounting.Source.of("hematic_slab", Category.CAST, true);
	private static final Map<UUID, Slab> SLABS = new ConcurrentHashMap<>();

	private static final class Slab {
		final HematicSlabEntity entity;
		int heldTicks;

		Slab(HematicSlabEntity entity) {
			this.entity = entity;
		}
	}

	private HematicSlabs() {
	}

	/** Raises the caster's slab with its foot at {@code foot}; null when the entity could not be added. */
	static HematicSlabEntity raise(ServerPlayer player, Vec3 foot) {
		drop(player);
		ServerLevel level = player.serverLevel();
		HematicSlabEntity slab = new HematicSlabEntity(EntityInit.hematic_slab.get(), level);
		slab.raise(player, foot);
		if (!level.addFreshEntity(slab)) return null;
		SLABS.put(player.getUUID(), new Slab(slab));
		ManipulationCastSounds.play(level, slab.blockPosition(), SoundSource.PLAYERS, "hematic_slab", 1.0F);
		return slab;
	}

	/** The caster's standing slab, on the server from the session, on a client from the synced entities near them. */
	public static Optional<HematicSlabEntity> standing(Player player) {
		if (player == null) return Optional.empty();
		if (!player.level().isClientSide) {
			Slab slab = SLABS.get(player.getUUID());
			return slab == null || !slab.entity.standing() ? Optional.empty() : Optional.of(slab.entity);
		}
		double reach = HematicSlabRules.MAX_DISTANCE + HematicSlabRules.WIDTH;
		return player.level().getEntitiesOfClass(HematicSlabEntity.class, player.getBoundingBox().inflate(reach),
				slab -> slab.ownerId() == player.getId() && slab.standing()).stream().findFirst();
	}

	/** Whether {@code slab} is still the caster's standing one. */
	public static boolean owns(ServerPlayer player, HematicSlabEntity slab) {
		Slab held = SLABS.get(player.getUUID());
		return held != null && held.entity == slab;
	}

	/** One held tick: how many the slab has been held, counting this one. */
	static int held(ServerPlayer player) {
		Slab slab = SLABS.get(player.getUUID());
		return slab == null ? 0 : ++slab.heldTicks;
	}

	/**
	 * A strike on the caster's slab: {@code points} are paid at {@link HematicSlabRules#ML_PER_POINT} and come off its
	 * pool. A strike that cannot be paid, or that spends the pool, bursts it.
	 */
	public static void strike(ServerPlayer player, HematicSlabEntity slab, double points) {
		if (!owns(player, slab) || points <= 0.0D) return;
		double price = HematicSlabRules.strikePrice(points);
		if (!HemoCapabilityAccess.getBloodVolume(player).isActive() || !BloodAccounting.canPayInFull(player, price, SOURCE)) {
			burst(player);
			return;
		}
		BloodAccounting.pay(player, price, SOURCE);
		if (HematicSlabRules.bursts(slab.soak(points))) burst(player);
	}

	/**
	 * The slab falls: released, held to its cap, its upkeep unpaid or its foot lost. The fall is one upkeep pulse,
	 * paid through Hematic Slab; unpaid, it falls all the same. The entry's cooldown starts.
	 */
	public static void fall(ServerPlayer player) {
		Slab slab = SLABS.remove(player.getUUID());
		if (slab == null) return;
		slab.entity.fall();
		PulsePrice.pay(player, ManipulationInit.hematic_slab.get(), HematicSlabRules.UPKEEP_PRICE, HematicSlabRules.CADENCE, 0);
		ManipulationInit.hematic_slab.get().restartCooldown(player);
		player.stopUsingItem();
	}

	/** The slab bursts: its pool is spent or a strike went unpaid. The guard ends and the entry's cooldown starts. */
	public static void burst(ServerPlayer player) {
		Slab slab = SLABS.remove(player.getUUID());
		if (slab == null) return;
		slab.entity.burst();
		ManipulationInit.hematic_slab.get().restartCooldown(player);
		player.stopUsingItem();
	}

	/** The caster died or left: the slab splashes where it stands, with no fall and no cooldown. */
	static void drop(ServerPlayer player) {
		Slab slab = SLABS.remove(player.getUUID());
		if (slab != null) slab.entity.burst();
	}

	/**
	 * A projectile meets a slab. One of the caster's own, or of anyone the caster may not harm, passes through; any other
	 * stops, is discarded and strikes the slab for what it would have dealt (at least one point).
	 */
	@SubscribeEvent
	public static void onProjectileImpact(ProjectileImpactEvent event) {
		Projectile shot = event.getProjectile();
		if (shot.level().isClientSide || !(event.getRayTraceResult() instanceof EntityHitResult hit)
				|| !(hit.getEntity() instanceof HematicSlabEntity slab) || slab.owner() == null
				|| !(shot.level() instanceof ServerLevel level)) return;
		ServerPlayer caster = level.getServer().getPlayerList().getPlayer(slab.owner());
		if (caster == null) return;
		event.setCanceled(true);
		Entity shooter = shot.getOwner();
		if (shooter == caster) return;
		if (shooter instanceof LivingEntity living && !ManipulationCombatHelper.canHarmFor(caster, living)) return;
		double amount = shot instanceof AbstractArrow arrow
				? Mth.ceil(Mth.clamp(arrow.getDeltaMovement().length() * arrow.getBaseDamage(), 0.0D, Integer.MAX_VALUE))
				: 0.0D;
		shot.discard();
		strike(caster, slab, HematicSlabRules.points(amount, true));
	}

	/** Slabs near {@code at}; for tests and the review scene. */
	public static java.util.List<HematicSlabEntity> near(ServerLevel level, Vec3 at, double radius) {
		return level.getEntitiesOfClass(HematicSlabEntity.class, new AABB(at, at).inflate(radius), slab -> !slab.isRemoved());
	}

	public static void clearSessionState() {
		SLABS.clear();
	}

	/** The caster logs out: the slab splashes at once and the session goes. */
	public static void logout(Player player) {
		if (player instanceof ServerPlayer server) drop(server);
		else SLABS.remove(player.getUUID());
	}
}
