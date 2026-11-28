package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Pure rules for a tap that sears (blood moveset, stage 3): a lash whose {@link LashStyle#searsLength} is above nothing
 * runs its tap along the strand's whole clipped length instead of stopping at the first body, and strikes every body on
 * the line. The tip, the body nearest the line's end where the crack is, takes the whole tap; each other takes the
 * lash's share of it. Also the {@code SEAR} accent's timeline. Names no manipulation.
 */
public final class SearRules {
	/** The strand leaves the hand straight to its full length. */
	public static final int THROW_TICKS = 2;
	/** The seam burns from the hand to the tip. */
	public static final int SEAM_END = 5;
	/** The strand frays and drops. */
	public static final int FRAY_END = 11;
	/** The accent's whole life. */
	public static final int LIFE = FRAY_END;

	private SearRules() {
	}

	/** The index of the body whose centre is nearest {@code end}: the tip. -1 with no body on the line. */
	public static int tip(List<Vec3> centres, Vec3 end) {
		int tip = -1;
		double best = Double.MAX_VALUE;
		for (int i = 0; i < centres.size(); i++) {
			double distance = centres.get(i).distanceToSqr(end);
			if (distance < best) {
				best = distance;
				tip = i;
			}
		}
		return tip;
	}

	/** What a body on the seared line takes of a tap worth {@code tapDamage}: the whole at the tip, the share elsewhere. */
	public static float damage(boolean tip, float tapDamage, LashStyle style) {
		return tip ? tapDamage : style.searedDamage(tapDamage);
	}
}
