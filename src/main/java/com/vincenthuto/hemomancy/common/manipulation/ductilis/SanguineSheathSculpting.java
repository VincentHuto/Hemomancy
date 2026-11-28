package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.HeldReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.HashSet;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The sheath, Ductilis's school guard (blood moveset, stage 3), on Sanguine Ward's kit ({@link SanguineSheathRules}
 * holds its numbers). Sneak and hold in the weapon grip, at any aim: Sanguine Ward's own pool rises round the whole body
 * (one pool with the R cast: fresh, or the old one resumed) and each paid pulse puts a point back. While it is held the
 * pool takes hits from every side where it always has, on the incoming event before armour
 * ({@code ManipulationReactiveEvents}), each point absorbed paid for through {@link #SOURCE}, and whoever struck it, in
 * melee or by a shot, is jolted, Disrupted and marked ({@link #struck}). The plain block takes nothing while the sheath
 * is up; it meets a blow only once it has stood in.
 *
 * <p>Refused while Sanguine Ward cools from its last stop, and lowered by a pulse it cannot pay: either way the plain
 * block stands in for the rest of the hold, and a pool already up absorbs until it lapses. Letting go starts the ward's
 * stop cooldown; the pool keeps its last moments as the R cast's does. Which players hold the sheath is a session set,
 * cleared through {@code TransientServerStateEvents}.
 */
public final class SanguineSheathSculpting implements VerbSculpting, HeldReadiness {
	/** The price of the points the held sheath absorbs: recurring, never reaching into the Sanguine Reserve, no Temper. */
	public static final BloodAccounting.Source SOURCE = BloodAccounting.Source.of("sanguine_sheath", Category.CAST, true);

	private static final Set<UUID> SHEATHED = new HashSet<>();

	@Override
	public Set<VerbTargetKind> wants() {
		return Set.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.FLUID, VerbTargetKind.ITEMS, VerbTargetKind.AIR);
	}

	/** Any aim: the sheath is round the whole body. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/**
	 * The owner's decision, 2026-11-27: a sheath already up answers; otherwise Sanguine Ward's rest from its last stop,
	 * when {@link #admits} refuses and the plain block stands in, swept on the cell. A client reads the ward's cooldown.
	 */
	@Override
	public MoveReadiness readiness(Player player, boolean claimsAim) {
		if (!player.level().isClientSide && SHEATHED.contains(player.getUUID())) return MoveReadiness.READY;
		BloodManipulation owner = owner();
		return MoveReadiness.cooling(owner.getRemainingCooldownTicks(player), owner.getCooldownTicks());
	}

	/** Not while Sanguine Ward cools from its last stop: the plain block answers that hold instead. */
	@Override
	public boolean admits(ServerPlayer player, VerbTarget target) {
		return SHEATHED.contains(player.getUUID()) || !owner().isOnCooldown(player);
	}

	@Override
	public int cadence() {
		return SanguineSheathRules.CADENCE;
	}

	@Override
	public double bloodPerPulse() {
		return SanguineSheathRules.PULSE_ML;
	}

	/** The R cast's price for a pulse that raises a fresh pool; the upkeep for a resumed pool or a later pulse. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return SanguineSheathRules.pulsePrice(ManipulationReactiveEvents.sanguineWardFresh(player));
	}

	/** The sheath is a guard: it rises on the tick it is raised (BM-86); a re-raise waits out the ward's stop cooldown. */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return true;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	/** The ward's lattice is its look; the outpouring would bury it. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(SanguineSheathRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		SHEATHED.add(player.getUUID());
		DuctilisLightningEffects.sanguineWard(player);
	}

	/** A paid pulse: the pool rises fresh or takes a point back, a dry pulse giving back its work share of it. */
	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		ManipulationReactiveEvents.refreshSanguineWard(player, (float) Math.min(1.0D, pulse.workScale()));
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		if (SHEATHED.remove(player.getUUID())) owner().restartCooldown(player);
	}

	/** A pulse it could not pay lowers the sheath; the plain block stands in for the rest of this hold. */
	@Override
	public void refused(ServerPlayer player) {
		SHEATHED.remove(player.getUUID());
		MovesetHolds.standDown(player);
	}

	// ── Read by ManipulationReactiveEvents on an incoming hit ──

	/** Whether {@code player} holds the sheath up now. Server only. */
	public static boolean sheathed(Player player) {
		return SHEATHED.contains(player.getUUID());
	}

	/**
	 * The points of {@code wanted} the held sheath's pool may take: as many as {@code player} can pay
	 * {@link SanguineSheathRules#ML_PER_POINT} each for, paid now through {@link #SOURCE}.
	 */
	public static float absorb(ServerPlayer player, float wanted) {
		double points = SanguineSheathRules.affordable(wanted, price -> BloodAccounting.canPayInFull(player, price, SOURCE));
		if (points <= 0.0D) return 0.0F;
		if (!BloodAccounting.payUpkeep(player, SanguineSheathRules.price(points), SOURCE, SanguineSheathRules.CADENCE, true).satisfied()) {
			return 0.0F;
		}
		return (float) points;
	}

	/**
	 * Whoever struck the held sheath through {@code source} takes the school's charge: the striker in melee, or the
	 * owner of an absorbed shot within {@link SanguineSheathRules#SHOOTER_RANGE}, is marked, and a shooter is jolted and
	 * Disrupted as a melee striker already is. A boss takes the mark only (it cannot be Disrupted).
	 */
	public static void struck(ServerPlayer player, DamageSource source) {
		Entity direct = source.getDirectEntity();
		if (!(source.getEntity() instanceof LivingEntity striker) || striker == player || !striker.isAlive()
				|| !ManipulationCombatHelper.canHarm(player, striker)) return;
		boolean melee = direct == striker;
		boolean shot = direct instanceof Projectile && SanguineSheathRules.marksShooter(striker.distanceTo(player));
		if (!melee && !shot) return;
		SchoolHitHelper.charge(player, striker, SanguineSheathRules.STRIKER_CHARGE_LEVELS);
		if (shot) {
			DuctilisLightningEffects.synapticJolt(player, striker);
			SynapticJoltManip.staggerTarget(striker);
		}
	}

	private static BloodManipulation owner() {
		return ManipulationInit.sanguine_ward.get();
	}

	public static void clearSessionState() {
		SHEATHED.clear();
	}

	public static void logout(Player player) {
		SHEATHED.remove(player.getUUID());
	}
}
