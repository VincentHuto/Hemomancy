package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.HeldReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * The Retort guard, Ferric's school guard (blood moveset, stage 3), on Iron Retort's kit: sneak and hold in the weapon
 * grip, aimed at a creature the caster may harm within six blocks, and a collar of iron spines rises. Once raised it
 * stays the Retort while held, wherever the aim turns. Its hit rule is {@link IronRetortGuard#defend}, a reduce-band
 * entry; this Sculpting raises and lowers it and pays its upkeep. Aimed at anything else it claims nothing and the plain
 * block stands in (BM-2). A pulse it cannot pay lowers it and the plain block takes the rest of the hold.
 */
public final class IronRetortGuardSculpting implements VerbSculpting, HeldReadiness {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return target instanceof VerbTarget.Creature creature && creature.living() != player
				&& creature.living().isAlive() && ManipulationCombatHelper.canHarm(player, creature.living())
				&& creature.living().distanceTo(player) <= IronRetortGuardRules.RANGE;
	}

	/**
	 * The owner's decision, 2026-11-27: the Retort answers only a creature it may harm in the aim within its reach; "no foe
	 * in reach" otherwise, when the plain block stands in. The same reading as {@link #claims}.
	 */
	@Override
	public MoveReadiness readiness(Player player, boolean claimsAim) {
		return MoveReadiness.unless(claimsAim, NO_FOE);
	}

	/** The HUD's reason while no creature is in the Retort's reach. */
	public static final String NO_FOE = "no_foe";

	@Override
	public double bloodPerPulse() {
		return IronRetortGuardRules.UPKEEP_PER_PULSE;
	}

	/** The Retort is a guard: its collar rises on the tick it is raised, whatever was pulsed before (BM-86). */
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

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(IronRetortGuardRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		IronRetortGuard.raise(player);
		// count 0: the collar rises (and holds while the attached cue is refreshed each pulse). A replay, so a Retort raised
		// again while the last one is still lowering rises from the start.
		ManipulationVisuals.replay(player, ManipulationVisuals.Form.RETORT_GUARD, 0.0D,
				IronRetortGuardRules.RAISE_TICKS + DEFAULT_CADENCE, 0);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.RETORT_GUARD, target.point(), 0.0D,
				DEFAULT_CADENCE + 2, 0);
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		IronRetortGuard.lower(player);
		// count 3: the collar lowers, its spines softening back into blood.
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.RETORT_GUARD, player.position(), 0.0D,
				IronRetortGuardRules.LOWER_TICKS, 3);
	}

	/** An upkeep pulse it could not pay: the Retort lowers and the plain block answers the rest of this hold. */
	@Override
	public void refused(ServerPlayer player) {
		IronRetortGuard.lower(player);
		MovesetHolds.standDown(player);
	}
}
