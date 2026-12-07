package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;

import java.util.EnumSet;
import java.util.Set;

/**
 * The shape a strand takes. The lash is the one combat strand a memory holds (the jet, spray, plant and brand kits were
 * retired with the blood stain, 2026-12-06); how the player moves it decides what it does. A form sets the player's
 * pace while it is out (CL-25) and how far it reaches against the verb's reach.
 */
public enum StrandForm {
	/** Swept side to side; rewards stroke speed and clean reversals ({@link LashRules}). */
	LASH(0.8D, 1.0D);

	/** The player's pace while the strand is out, against walking (1). Replaces vanilla's use-item slowdown. */
	public final double movement;
	/** How far the strand reaches against the verb's reach (the lash adds {@link LashRules#REACH_BONUS} instead). */
	public final double reachScale;

	StrandForm(double movement, double reachScale) {
		this.movement = movement;
		this.reachScale = reachScale;
	}

	/** The strand's length for a verb reach. */
	public double length(double reach) {
		return this == LASH ? LashRules.length(reach) : reach * reachScale;
	}

	/** What the pick looks for: air, a creature or a block. */
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.AIR, VerbTargetKind.CREATURE, VerbTargetKind.BLOCK);
	}
}
