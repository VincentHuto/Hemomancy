package com.vincenthuto.hemomancy.common.manipulation.ductilis;

/**
 * The signal run's look as plain numbers (blood moveset, stage 3: Saltatory Conduction, drawn by
 * {@code SaltatoryStepGeometry}). A leg is drawn as a path being ridden: its nodes (the nodes of Ranvier) are spaced
 * along it, the ones ahead of the rider are faint pricks of road, the ones behind are joined by a laid sheath of clot
 * dark myelin, each node flares as the rider's chest crosses it and then cools, and the laid sheath frays once the body
 * is let go. Times are ticks from the leg's cue; distances are blocks along the leg ({@code s}, as {@link SaltatoryRules}
 * measures it). No Minecraft types, so it can be tested on the JVM.
 */
public final class SaltatoryTrailRules {
	/** The distance between two nodes along the leg. */
	public static final double NODE_SPACING = 1.4D;
	/** The road ahead's alpha for an onlooker; the caster's own first-person road is drawn whole, as the aim cue. */
	public static final float ROAD_ALPHA = 0.3F, ROAD_ALPHA_FIRST_PERSON = 1.0F;
	/** How long a crossed node flares before it cools, and the glow it cools to while the sheath stands. */
	public static final int NODE_FLARE_TICKS = 4;
	public static final float NODE_COOLED = 0.35F;
	/** The contact's flare at the node: the sheath splits round the body, sparks thrown along the shove. */
	public static final int CONTACT_FLARE_TICKS = 5;
	/** How long the laid sheath takes to fray once the body is let go. */
	public static final int FRAY_TICKS = 8;
	/** The gap left in the sheath at each node, as a share of the spacing. */
	public static final double NODE_GAP = 0.18D;
	/** The translucent wake behind the rider: its length (about a body) and its alpha at the rider. */
	public static final double WAKE_LENGTH = 1.8D;
	public static final float WAKE_ALPHA = 0.25F;
	/** The rider's cage: filaments round the body from the feet to the shoulders, streaming back along the run. */
	public static final int CAGE_FILAMENTS = 7;
	public static final double CAGE_STREAM = 0.45D;

	private SaltatoryTrailRules() {
	}

	/** How many nodes a leg of {@code length} carries: one at each end and one every {@link #NODE_SPACING} between. */
	public static int nodeCount(double length) {
		if (!(length > 0.0D)) return 2;
		return Math.max(2, (int) Math.ceil(length / NODE_SPACING) + 1);
	}

	/** Where node {@code index} of {@code count} sits along a leg of {@code length}. */
	public static double nodeAt(int index, int count, double length) {
		if (count <= 1) return 0.0D;
		return length * Math.max(0, Math.min(count - 1, index)) / (count - 1);
	}

	/** Whether the node at {@code nodeS} is behind a rider at {@code riderS}: laid and lit, not road ahead. */
	public static boolean behind(double nodeS, double riderS) {
		return nodeS <= riderS + 1.0E-6D;
	}

	/** Where along the leg the rider is expected after {@code age} ticks of the cue (the press took the first step). */
	public static double expectedRider(double age, double length) {
		return Math.max(0.0D, Math.min(length, (age + 1.0D) * SaltatoryRules.SPEED));
	}

	/** The tick (from the cue) the rider's chest crosses the node at {@code nodeS}. */
	public static double crossedAt(double nodeS) {
		return Math.max(0.0D, nodeS / SaltatoryRules.SPEED - 1.0D);
	}

	/**
	 * How many ticks the body is carried along a leg of {@code length}: until the overrun's end at the run's speed, never
	 * past the leg's limit (a leg that met nothing lets go there).
	 */
	public static int rideTicks(double length) {
		int ride = (int) Math.ceil(Math.max(0.0D, length) / SaltatoryRules.SPEED) + 1;
		return Math.min(SaltatoryRules.LEG_LIMIT_TICKS, Math.max(1, ride));
	}

	/** The glow of a node {@code since} ticks after the rider crossed it: a flare that cools to {@link #NODE_COOLED}. */
	public static float nodeGlow(double since) {
		if (since < 0.0D) return 0.0F;
		if (since >= NODE_FLARE_TICKS) return NODE_COOLED;
		double t = since / NODE_FLARE_TICKS;
		// A short overshoot on the crossing, then down to the cooled glow.
		return (float) (NODE_COOLED + (1.0D - NODE_COOLED) * (1.0D - t) * (1.0D + 0.6D * Math.sin(t * Math.PI)));
	}

	/** The contact flare at the node, 0 to 1 to 0 over {@link #CONTACT_FLARE_TICKS} from {@code since} the contact. */
	public static float contactFlare(double since) {
		if (since < 0.0D || since >= CONTACT_FLARE_TICKS) return 0.0F;
		double t = since / CONTACT_FLARE_TICKS;
		return (float) Math.sin(Math.PI * Math.min(1.0D, t * 1.6D)) * (float) (1.0D - t * 0.4D);
	}

	/** How far the laid sheath has frayed {@code age} ticks into a cue whose ride lasts {@code ride} ticks, 0 to 1. */
	public static float fray(double age, int ride) {
		double t = (age - ride) / FRAY_TICKS;
		return (float) Math.max(0.0D, Math.min(1.0D, t));
	}

	/** Whether the rider's cage is drawn {@code age} ticks into a cue whose ride lasts {@code ride} ticks. */
	public static boolean riding(double age, int ride) {
		return age >= 0.0D && age < ride;
	}

	/**
	 * The node the signal's core sits on: the first node at least a tick's run ahead of the rider, so the signal leaps
	 * node to node ahead of the body. -1 once the rider is past the last node.
	 */
	public static int coreNode(double riderS, int count, double length) {
		double lead = riderS + SaltatoryRules.SPEED;
		for (int i = 0; i < count; i++) {
			if (nodeAt(i, count, length) >= lead - 1.0E-6D) return i;
		}
		return riderS < length ? count - 1 : -1;
	}
}
