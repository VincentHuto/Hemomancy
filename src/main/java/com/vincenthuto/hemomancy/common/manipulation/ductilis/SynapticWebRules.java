package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The Current's web as plain numbers (blood moveset, stage 3: Synaptic Jolt's heavy, drawn by
 * {@code SynapticCurrentGeometry}). Each pulse re-strings a web: the trunk strikes from the hand to the root (0 to 1),
 * the links travel out from the root to each charged body (1 to 2), every struck body's bead flares (1 to 4), the web
 * holds dim (4 to 8) and frays (8 to 10) so the next pulse strings a clean one. A body the current struck stays live for
 * {@link SynapticCurrentRules#LIVE_TICKS} and keeps a dim bead that long. Times are ticks from the pulse's cue. No
 * Minecraft types, so it can be tested on the JVM.
 */
public final class SynapticWebRules {
	/** The pulse's phases, in ticks. */
	public static final int TRUNK_END = 1, LINKS_START = 1, LINKS_END = 2, FLARE_START = 1, FLARE_END = 4, DIM_END = 8,
			FRAY_END = SynapticCurrentRules.CADENCE;
	/** The trunk's kinks: one every this many blocks, thrown this far off the line (re-seeded each pulse). */
	public static final double KINK_SPACING = 0.8D, KINK_THROW = 0.18D;
	/** The web holds at this share of its brightness through the dim phase. */
	public static final float DIM_LEVEL = 0.45F;
	/** A live body's bead between pulses: its glow and its size against a struck bead. */
	public static final float LIVE_GLOW = 0.3F;
	/**
	 * The trunk's half-width; a link's is this times {@link #linkShare} of its index. The nerve material draws a line as a
	 * hot core about a ninth of this wide in a soft halo, so the quad is wider than the line it shows.
	 */
	public static final double TRUNK_WIDTH = 0.2D;
	/** Where along a link it forks into two crackling branches, and where they rejoin. */
	public static final double FORK_AT = 0.42D, REJOIN_AT = 0.68D;

	private SynapticWebRules() {
	}

	/** How far the trunk has struck from the hand toward the root, 0 to 1. */
	public static double trunkReach(double age) {
		return HemoEasing.clamp01(age / TRUNK_END);
	}

	/** How far a link has travelled from the root toward its body, 0 to 1: after the trunk, so the current runs outward. */
	public static double linkReach(double age) {
		return HemoEasing.clamp01((age - LINKS_START) / (LINKS_END - LINKS_START));
	}

	/** The struck beads' flare, 0 to 1 with an overshoot on the strike. */
	public static float flare(double age) {
		if (age < FLARE_START || age >= FLARE_END) return 0.0F;
		double t = (age - FLARE_START) / (FLARE_END - FLARE_START);
		return (float) (Math.sin(Math.PI * t) * (1.0D + 0.35D * (1.0D - t)));
	}

	/** The web's brightness: whole until the flare ends, down to {@link #DIM_LEVEL} by the dim's end, then out by the fray's. */
	public static float brightness(double age) {
		if (age < 0.0D) return 0.0F;
		if (age < FLARE_END) return 1.0F;
		if (age < DIM_END) return (float) (1.0D - (1.0D - DIM_LEVEL) * (age - FLARE_END) / (DIM_END - FLARE_END));
		if (age < FRAY_END) return (float) (DIM_LEVEL * (1.0D - (age - DIM_END) / (FRAY_END - DIM_END)));
		return 0.0F;
	}

	/** How far the web has frayed, 0 to 1 over the fray: its widths grow and it drifts up as it goes. */
	public static double fray(double age) {
		return HemoEasing.clamp01((age - DIM_END) / (FRAY_END - DIM_END));
	}

	/** How many kinks a trunk of {@code length} blocks takes (its points less the two ends). */
	public static int kinks(double length) {
		return Math.max(1, (int) Math.ceil(Math.max(0.0D, length) / KINK_SPACING) - 1);
	}

	/** A link's width share by its index from 1: each extra link thinner, so three links read as a star, not a bundle. */
	public static double linkShare(int index) {
		return 0.75D / (1.0D + 0.3D * Math.max(0, index - 1));
	}

	/** Whether a body struck at {@code struck} still carries a live bead at {@code now}. */
	public static boolean liveBead(double struck, double now) {
		return now >= struck && now - struck < SynapticCurrentRules.LIVE_TICKS;
	}
}
