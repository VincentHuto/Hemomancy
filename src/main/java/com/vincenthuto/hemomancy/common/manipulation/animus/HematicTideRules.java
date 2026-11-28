package com.vincenthuto.hemomancy.common.manipulation.animus;

/**
 * The Hematic Tide as plain numbers (blood moveset, stage 3): a crest of blood gathered at the caster's feet while the
 * heavy is held, in three stages paid pulse by pulse, and rolled along the ground on release, unsteered. Its front hits
 * each body it meets once, carries the light ones (further for those already under Sanguine Pressure), staggers what
 * it cannot carry and throws everything it still holds when it breaks. Every number is a first value.
 */
public final class HematicTideRules {
	/** Ticks between the gather's pulses. */
	public static final int CADENCE = 10;
	/** The first paid pulse raises stage 1. */
	public static final double FIRST_PRICE = 40.0D;
	/** Each pulse after it, to the full crest. */
	public static final double GROW_PRICE = 20.0D;
	/** Each pulse that keeps a full crest gathered. */
	public static final double KEEP_PRICE = 8.0D;
	/** Paid pulses (counting the first) that make stage 2, at hold 20. */
	public static final int STAGE_TWO_PULSES = 3;
	/** Paid pulses that make the full crest, stage 3, at hold 40. */
	public static final int STAGE_THREE_PULSES = 5;
	public static final int MAX_STAGE = 3;
	/** A crest held this long rolls by itself. */
	public static final int AUTO_ROLL_TICKS = 100;
	/** How fast the caster walks while gathering, as a share of their pace. */
	public static final double PACE = 0.5D;
	/** The claim: the caster's feet on a sturdy face, or no more than this far above one. */
	public static final double MAX_GROUND_GAP = 1.5D;
	/** The crest leaves this far ahead of the caster's feet. */
	public static final double LAUNCH_AHEAD = 1.0D;
	/** Steps the crest climbs, and the deepest drop it falls, in blocks. */
	public static final int MAX_CLIMB = 1;
	public static final int MAX_DROP = 4;
	/** At most this many bodies ride the crest at once. */
	public static final int MAX_CARRIED = 6;
	/** Carry length for a body under no Pressure, and what each prior level adds; at {@link #WHOLE_ROLL_LEVELS} it rides the whole roll. */
	public static final double BASE_CARRY = 4.0D;
	public static final double CARRY_PER_LEVEL = 4.0D;
	public static final int WHOLE_ROLL_LEVELS = 3;
	/** A front of this stage or higher staggers what it cannot carry. */
	public static final int STAGGER_STAGE = 2;
	/** The extra hit, times Crimson Mastery, on a body carried into the face that broke the crest. */
	public static final double SLAM_MULTIPLIER = 3.0D;
	/** How high a thrown body is lifted. */
	public static final double THROW_LIFT = 0.3D;
	/** The broken crest lingers this long for its fall and fray before it is gone. */
	public static final int BREAK_TICKS = 16;
	/** How deep the front reaches along the roll, behind and ahead of the crest's centre. */
	public static final double FRONT_BEHIND = 0.5D;
	public static final double FRONT_AHEAD = 1.0D;
	/** A crest no one has fed for this long while gathering dissolves (the caster let go, died or went dry and left). */
	public static final int GATHER_GRACE_TICKS = CADENCE + 5;
	/** The release's cast sound: its pitch before the stage, and how much lower each stage sounds. */
	public static final float CAST_PITCH = 1.1F;
	public static final float CAST_PITCH_PER_STAGE = 0.1F;

	private static final double[] WIDTH = {3.0D, 5.0D, 7.0D};
	private static final double[] HEIGHT = {1.0D, 1.5D, 2.2D};
	private static final double[] SPEED = {0.55D, 0.6D, 0.65D};
	private static final double[] TRAVEL = {8.0D, 12.0D, 16.0D};
	private static final double[] CONTACT = {2.0D, 3.0D, 4.0D};
	private static final double[] THROW = {0.8D, 1.1D, 1.4D};

	private HematicTideRules() {
	}

	/** The crest's stage after {@code paidPulses} paid gather pulses: 0 with none. */
	public static int stage(int paidPulses) {
		if (paidPulses >= STAGE_THREE_PULSES) return 3;
		if (paidPulses >= STAGE_TWO_PULSES) return 2;
		return paidPulses >= 1 ? 1 : 0;
	}

	/** The stage a gather reaches after {@code heldTicks} with every pulse paid (pulses fall at 0, 10, 20 and so on). */
	public static int stageAt(int heldTicks) {
		return heldTicks < 0 ? 0 : stage(heldTicks / CADENCE + 1);
	}

	/** What the next pulse costs once {@code paidPulses} are paid: the first, then each to the full crest, then the keep. */
	public static double price(int paidPulses) {
		if (paidPulses <= 0) return FIRST_PRICE;
		return paidPulses < STAGE_THREE_PULSES ? GROW_PRICE : KEEP_PRICE;
	}

	/** The blood a full crest costs, its first pulse to its last growing one. */
	public static double fullCrestPrice() {
		double total = 0.0D;
		for (int paid = 0; paid < STAGE_THREE_PULSES; paid++) total += price(paid);
		return total;
	}

	/** Whether a crest held {@code heldTicks} rolls by itself. */
	public static boolean rollsByItself(int heldTicks) {
		return heldTicks >= AUTO_ROLL_TICKS;
	}

	public static double width(int stage) {
		return WIDTH[index(stage)];
	}

	public static double height(int stage) {
		return HEIGHT[index(stage)];
	}

	/** Blocks a tick the rolling crest covers. */
	public static double speed(int stage) {
		return SPEED[index(stage)];
	}

	/** How far the crest rolls before it breaks by itself. */
	public static double travel(int stage) {
		return TRAVEL[index(stage)];
	}

	/** The contact hit, times Crimson Mastery. */
	public static double contact(int stage) {
		return CONTACT[index(stage)];
	}

	/** How hard a shed or broken-off body is thrown along the roll. */
	public static double throwStrength(int stage) {
		return THROW[index(stage)];
	}

	/** The release's cast pitch: 1.0, 0.9 and 0.8 by stage, so the full crest sounds heaviest. */
	public static float castPitch(int stage) {
		return CAST_PITCH - CAST_PITCH_PER_STAGE * (index(stage) + 1);
	}

	/** Whether a front of {@code stage} staggers a body it cannot carry. */
	public static boolean staggers(int stage) {
		return stage >= STAGGER_STAGE;
	}

	/**
	 * How far a carried body rides, read from the Pressure it carried before the crest's own hit: {@link #BASE_CARRY}
	 * and {@link #CARRY_PER_LEVEL} more a prior level; at {@link #WHOLE_ROLL_LEVELS} or more it rides the whole roll and
	 * is only thrown when the crest breaks.
	 */
	public static double carryBlocks(int priorLevels) {
		if (priorLevels >= WHOLE_ROLL_LEVELS) return Double.POSITIVE_INFINITY;
		return BASE_CARRY + CARRY_PER_LEVEL * Math.max(0, priorLevels);
	}

	/**
	 * Whether a point at {@code along} blocks ahead of the crest's centre (negative behind), {@code across} to its side
	 * and {@code up} above its floor lies inside the front of a {@code stage} crest.
	 */
	public static boolean inFront(double along, double across, double up, int stage) {
		return along >= -FRONT_BEHIND && along <= FRONT_AHEAD && Math.abs(across) <= width(stage) / 2.0D
				&& up >= -0.5D && up <= height(stage);
	}

	// ── The ground ──

	/** What the crest meets at the next block column along its roll. */
	public enum Ground {
		/** The floor goes on at the same height. */
		LEVEL,
		/** A one-block step up: it climbs. */
		CLIMB,
		/** A drop it falls, up to {@link #MAX_DROP}. */
		FALL,
		/** A face two blocks high: it breaks against it. */
		FACE,
		/** A drop deeper than it falls: it breaks over the edge. */
		DROP,
		/** Water or lava: it breaks. */
		LIQUID;

		/** Whether the crest breaks here. */
		public boolean breaks() {
			return this == FACE || this == DROP || this == LIQUID;
		}
	}

	/** The next column as the crest sees it, {@code dy} counted from the cell the crest's foot runs in (0). */
	public interface Column {
		boolean solid(int dy);

		boolean liquid(int dy);
	}

	/** What the crest does at the next column, and how far its foot rises (negative: falls). */
	public record Step(Ground ground, int rise) {
	}

	/** Reads the next column: climb a one-block step, fall any drop up to {@link #MAX_DROP}, break on anything else. */
	public static Step step(Column next) {
		if (next.liquid(0)) return new Step(Ground.LIQUID, 0);
		if (next.solid(0)) {
			if (next.solid(MAX_CLIMB) || next.liquid(MAX_CLIMB)) return new Step(Ground.FACE, 0);
			return new Step(Ground.CLIMB, MAX_CLIMB);
		}
		for (int drop = 0; drop <= MAX_DROP; drop++) {
			int floor = -1 - drop;
			if (next.liquid(floor)) return new Step(Ground.LIQUID, 0);
			if (next.solid(floor)) return drop == 0 ? new Step(Ground.LEVEL, 0) : new Step(Ground.FALL, -drop);
			// Falling, the crest passes through open cells only.
		}
		return new Step(Ground.DROP, 0);
	}

	private static int index(int stage) {
		return Math.max(1, Math.min(MAX_STAGE, stage)) - 1;
	}
}
