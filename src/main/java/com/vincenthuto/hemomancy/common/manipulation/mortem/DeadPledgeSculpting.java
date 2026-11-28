package com.vincenthuto.hemomancy.common.manipulation.mortem;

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
 * The Dead Pledge, Mortem's school guard (blood moveset, stage 3), held as the guard slot of Dead Pledge's own kit: sneak
 * and hold in the weapon grip with a Mortem family active. It is a body move, so it claims any aim and the plain block
 * never stands in for it, except while the re-raise wait runs after a pledge closed: then it claims nothing and the plain
 * block answers the guard key. The pledge opens at the raise (its first upkeep paid then) and closes when the hold is
 * let go, when its window runs out (a pulse is then refused and the channel lets go) or when an upkeep cannot be paid.
 * What it takes and what falls due is {@link DeadPledgeTally}'s.
 */
public final class DeadPledgeSculpting implements VerbSculpting, HeldReadiness {
	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	/** Any aim, unless the re-raise wait runs: then the plain block answers. Read on the owner's client from its mirror. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return !DeadPledgeTally.lockedOut(player);
	}

	/**
	 * The owner's decision, 2026-11-27: inside the re-raise wait after a pledge closed the claim lapses and the plain block
	 * stands in; "pledge resting", swept on the cell. The same reading as {@link #claims}.
	 */
	@Override
	public MoveReadiness readiness(Player player, boolean claimsAim) {
		return MoveReadiness.cooling(PLEDGE_RESTING, DeadPledgeTally.lockoutLeft(player), DeadPledgeRules.RERAISE_LOCKOUT);
	}

	/** The HUD's reason inside the re-raise wait. */
	public static final String PLEDGE_RESTING = "pledge_resting";

	/** A pledge whose window ran out refuses the next pulse, so the channel lets go and the plain block can answer. */
	@Override
	public boolean admits(ServerPlayer player, VerbTarget target) {
		return DeadPledgeTally.isOpen(player) || !DeadPledgeTally.lockedOut(player);
	}

	/**
	 * A pulse every tick, priced only when the upkeep falls due ({@link #bloodPerPulse(ServerPlayer, VerbTarget)}): the
	 * guard must come up on the tick it is raised, and a session's pacing would hold a quick raise back otherwise.
	 */
	@Override
	public int cadence() {
		return 1;
	}

	/** The empty pledge's upkeep spread over its cadence, for what the HUD shows. */
	@Override
	public double bloodPerPulse() {
		return DeadPledgeRules.UPKEEP_ML / DeadPledgeRules.UPKEEP_CADENCE;
	}

	/** The upkeep at the raise and each half second after, with a price for each point pledged since; free between. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return DeadPledgeTally.upkeepDue(player) ? DeadPledgeTally.upkeepPrice(player) : 0.0D;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	/** The pledge draws its own veins and knots on the forearm; no outpouring round the caster. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return OptionalDouble.of(DeadPledgeRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		DeadPledgeTally.open(player, DeadPledgeTally.Kind.HELD);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		DeadPledgeTally.upkept(player);
	}

	@Override
	public void end(ServerPlayer player, boolean released) {
		DeadPledgeTally.close(player);
	}

	/** An upkeep that cannot be paid (or a window run out) closes the pledge: what was pledged is owed. */
	@Override
	public void refused(ServerPlayer player) {
		DeadPledgeTally.close(player);
	}
}
