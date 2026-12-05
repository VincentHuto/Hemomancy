package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Band;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Humor;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading.Quality;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The humoral constitution's numbers (2026-12-01). Pure: no level, no player. Each Temper is a point on a compass, hot
 * to cold across and wet to dry up and down; a body's grown alignment, averaged over those points, says how balanced
 * it is (the distance from the centre) and which humor rules it (the direction). Opposites cancel, so a body deep in
 * Flammeus and Congeatio is as balanced as one spread over all eight.
 *
 * <ul>
 * <li>Eukrasia (near the centre) is coction: pools refill a little by themselves and running dry costs less.</li>
 * <li>Dyskrasia (far out) is crisis: the three nearest schools fill and burn faster, and a full one sets off a
 * paroxysm that ends in a vent.</li>
 * <li>Nothing applies before the third Degree; maturity ramps it in after that.</li>
 * </ul>
 */
public final class HumoralRules {
	public static final int GATE_DEGREE = 3;
	/** Total grown alignment at which the body shows its constitution in full. */
	public static final float MATURITY_TOTAL = 100.0F;
	/** What an active scar pulls toward its school, per point of borrowed alignment, as a share of the total. */
	public static final float SCAR_PULL = 0.05F;
	public static final float EUKRASIA_FULL = 0.15F;
	public static final float EUKRASIA_EDGE = 0.35F;
	public static final float LEANING_EDGE = 0.55F;
	public static final float CRISIS_FULL = 0.85F;
	/** Below this distance the point has no direction and no humor. */
	public static final float MIN_DIRECTION = 0.02F;
	/** A point this near an axis is named for the quality alone. */
	public static final float AXIS_DEGREES = 2.0F;
	/** A point this near its quadrant's diagonal is named for the humor alone. */
	public static final float DIAGONAL_DEGREES = 15.0F;
	public static final int DOMINANT_COUNT = 3;
	public static final float COCTION_FLOOR_SHARE = 0.25F;
	public static final float COCTION_REFILL_PER_SECOND = 0.15F;
	/** How much shorter coction makes a school state laid on the body. */
	public static final float COCTION_STATE_CUT = 0.25F;
	public static final float CRISIS_FILL = 0.5F;
	public static final float CRISIS_BURN = 0.25F;
	public static final int PAROXYSM_TICKS = 160;
	public static final int PAROXYSM_GAP_TICKS = 600;
	public static final float PAROXYSM_SURGE = 0.3F;
	/** A pool within this of its cap counts as full for the paroxysm. */
	public static final float FULL_MARGIN = 0.5F;
	public static final float PAROXYSM_STATE_DURATION = 1.5F;
	public static final int PAROXYSM_EXTRA_LEVELS = 1;

	private HumoralRules() {
	}

	/** The Temper's place on the compass, in degrees: hot at 0, wet at 90, cold at 180, dry at -90. */
	public static float angle(EnumBloodTemper temper) {
		return switch (temper) {
			case FLAMMEUS -> 0.0F;
			case ANIMUS -> 45.0F;
			case DUCTILIS -> 90.0F;
			case TENEBRIS -> 135.0F;
			case CONGEATIO -> 180.0F;
			case MORTEM -> -135.0F;
			case FERRIC -> -90.0F;
			case LUX -> -45.0F;
		};
	}

	/**
	 * The Temper's contrary, straight across the compass: the cold to its hot, the dry to its wet. The Crasis Lens seeds
	 * each cut of its face with the contrary of the blood that runs into it (2026-12-04).
	 */
	public static EnumBloodTemper opposite(EnumBloodTemper temper) {
		return switch (temper) {
			case FLAMMEUS -> EnumBloodTemper.CONGEATIO;
			case CONGEATIO -> EnumBloodTemper.FLAMMEUS;
			case ANIMUS -> EnumBloodTemper.MORTEM;
			case MORTEM -> EnumBloodTemper.ANIMUS;
			case DUCTILIS -> EnumBloodTemper.FERRIC;
			case FERRIC -> EnumBloodTemper.DUCTILIS;
			case TENEBRIS -> EnumBloodTemper.LUX;
			case LUX -> EnumBloodTemper.TENEBRIS;
		};
	}

	/**
	 * Reads a body from its {@code grown} alignment and its active scars' borrowed {@code scar} alignment, both indexed
	 * by {@link EnumBloodTemper#ordinal()}. Negative alignment weighs nothing.
	 */
	public static HumoralReading read(float[] grown, float[] scar) {
		EnumBloodTemper[] tempers = EnumBloodTemper.values();
		double total = 0.0D;
		for (EnumBloodTemper temper : tempers) total += positive(grown, temper);
		double weightSum = 0.0D, x = 0.0D, y = 0.0D;
		for (EnumBloodTemper temper : tempers) {
			double weight = positive(grown, temper) + SCAR_PULL * positive(scar, temper) * total;
			double radians = Math.toRadians(angle(temper));
			weightSum += weight;
			x += weight * Math.cos(radians);
			y += weight * Math.sin(radians);
		}
		if (weightSum > 0.0D) {
			x /= weightSum;
			y /= weightSum;
		}
		double r = Math.min(1.0D, Math.hypot(x, y));
		double angle = r > 0.0D ? Math.toDegrees(Math.atan2(y, x)) : 0.0D;
		float maturity = (float) Math.min(1.0D, total / MATURITY_TOTAL);
		float coction = maturity * (float) Math.clamp((EUKRASIA_EDGE - r) / (EUKRASIA_EDGE - EUKRASIA_FULL), 0.0D, 1.0D);
		float crisis = maturity * (float) Math.clamp((r - LEANING_EDGE) / (CRISIS_FULL - LEANING_EDGE), 0.0D, 1.0D);
		Band band = r < EUKRASIA_EDGE ? Band.EUKRASIA : r < LEANING_EDGE ? Band.LEANING : Band.DYSKRASIA;
		boolean directed = r >= MIN_DIRECTION;
		List<EnumBloodTemper> dominant = directed ? nearest(angle) : List.of();
		Humor humor = directed ? humor(angle) : null;
		Quality running = directed ? running(angle) : null;
		return new HumoralReading((float) x, (float) y, (float) r, (float) angle, maturity, band, coction, crisis,
				dominant, humor, running, true);
	}

	/** How much faster a dominant school fills at {@code crisis}. */
	public static float fillScale(float crisis) {
		return 1.0F + CRISIS_FILL * crisis;
	}

	/** How much faster a dominant school burns at {@code crisis}. */
	public static float burnScale(float crisis) {
		return 1.0F + CRISIS_BURN * crisis;
	}

	/** The strength a dominant school works at during a paroxysm begun at {@code crisis}. */
	public static float surge(float crisis) {
		return 1.0F + PAROXYSM_SURGE * crisis;
	}

	/** The floor coction refills a pool of {@code cap} toward. */
	public static float coctionFloor(float cap, float coction) {
		return COCTION_FLOOR_SHARE * cap * coction;
	}

	/** The share of its duration a school state laid on a body at {@code coction} lasts. */
	public static float stateCut(float coction) {
		return 1.0F - COCTION_STATE_CUT * coction;
	}

	private static List<EnumBloodTemper> nearest(double angle) {
		return Arrays.stream(EnumBloodTemper.values())
				.sorted(Comparator.comparingDouble(temper -> off(angle(temper), angle)))
				.limit(DOMINANT_COUNT)
				.toList();
	}

	/** The quadrant's humor, or the quality's alone within {@link #AXIS_DEGREES} of an axis. */
	private static Humor humor(double angle) {
		double axis = nearestAxis(angle);
		if (off(axis, angle) < AXIS_DEGREES) {
			return axis == 0.0D ? Humor.CALIDUM : axis == 90.0D ? Humor.HUMIDUM : axis == -90.0D ? Humor.SICCUM
					: Humor.FRIGIDUM;
		}
		if (angle >= 0.0D) return angle < 90.0D ? Humor.SANGUINE : Humor.PHLEGMATIC;
		return angle > -90.0D ? Humor.CHOLERIC : Humor.MELANCHOLIC;
	}

	/** The quality a point runs to, or none near an axis (named for it already) or near the diagonal. */
	private static Quality running(double angle) {
		double axis = nearestAxis(angle);
		double fromAxis = off(axis, angle);
		if (fromAxis < AXIS_DEGREES || Math.abs(fromAxis - 45.0D) < DIAGONAL_DEGREES) return null;
		return axis == 0.0D ? Quality.HOT : axis == 90.0D ? Quality.WET : axis == -90.0D ? Quality.DRY : Quality.COLD;
	}

	private static double nearestAxis(double angle) {
		double best = 0.0D;
		for (double axis : new double[] { 0.0D, 90.0D, 180.0D, -90.0D }) {
			if (off(axis, angle) < off(best, angle)) best = axis;
		}
		return best;
	}

	/** The angular distance between two directions, 0 to 180. */
	private static double off(double a, double b) {
		double d = Math.abs(a - b) % 360.0D;
		return d > 180.0D ? 360.0D - d : d;
	}

	private static double positive(float[] values, EnumBloodTemper temper) {
		if (values == null || temper.ordinal() >= values.length) return 0.0D;
		float value = values[temper.ordinal()];
		return Float.isFinite(value) ? Math.max(0.0F, value) : 0.0D;
	}
}
