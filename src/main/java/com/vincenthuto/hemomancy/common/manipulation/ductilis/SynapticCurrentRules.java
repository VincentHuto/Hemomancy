package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import java.util.Comparator;
import java.util.List;

/**
 * The Current's numbers (blood moveset, stage 3: the Synaptic Jolt family's heavy), free of Minecraft types. Each pulse
 * the body under the aim is the root, picked afresh; the current arcs from it to up to three charged bodies round it
 * (Disrupted, Conductive-marked, or live: struck by this caster's current lately), never to a bare one, and strikes
 * them all. Its strength is how many bodies it links. Its charge, counted from the hold's first paid pulse, feeds the
 * family's accent (Activation Potential) and its full-charge release (Synaptic Storm).
 */
public final class SynapticCurrentRules {
	/** Ticks between pulses. */
	public static final int CADENCE = 10;
	/** The root cone: its reach before Long Strand and Sanguine Reach, and its half-angle as a cosine. */
	public static final double ROOT_RANGE = 7.0D, ROOT_DOT = 0.94D;
	/** How far round the root a charged body may be linked, and how many may be. */
	public static final double LINK_RADIUS = 5.0D;
	public static final int MAX_LINKS = 3;
	/** A body this caster's current struck stays live, and linkable, this many ticks. */
	public static final int LIVE_TICKS = 20;
	/** Damage before Crimson Mastery: the root's base and what each link adds to it, and each link's own. */
	public static final double ROOT_BASE = 1.5D, ROOT_PER_LINK = 0.5D, LINK_DAMAGE = 1.0D;
	/** Blood a pulse costs before the cost ledger: with no root, with a root, and for each link. */
	public static final double IDLE_ML = 10.0D, ROOT_ML = 15.0D, LINK_ML = 5.0D;
	/** How long each struck body stays Disrupted. */
	public static final int DISRUPTED_TICKS = 10;
	/** The accent grounds the charge at strength {@code charge / ACCENT_FULL_TICKS}, refused below half strength. */
	public static final int ACCENT_FULL_TICKS = 30;
	public static final double ACCENT_MIN_STRENGTH = 0.5D;
	/** A release at this many ticks of charge or more throws the Storm, at strength {@code charge / STORM_FULL_TICKS}. */
	public static final int STORM_MIN_TICKS = 30, STORM_FULL_TICKS = 60;

	private SynapticCurrentRules() {
	}

	/** A body near the root, as the server read it: its id, its distance from the root, and whether it may be linked. */
	public record Near(int id, double distance, boolean charged, boolean seen) {
	}

	/**
	 * The links of one pulse: the charged bodies near the root the root can see, within {@link #LINK_RADIUS}, nearest
	 * first (a tie to the lower id), at most {@link #MAX_LINKS}. The root itself is never among {@code near}.
	 */
	public static List<Near> links(List<Near> near) {
		return near.stream()
				.filter(body -> body.charged() && body.seen() && body.distance() <= LINK_RADIUS)
				.sorted(Comparator.comparingDouble(Near::distance).thenComparingInt(Near::id))
				.limit(MAX_LINKS)
				.toList();
	}

	/** Whether a body this caster's current last struck at {@code struck} (negative: never) is live at {@code now}. */
	public static boolean live(long struck, long now) {
		return struck >= 0L && now - struck <= LIVE_TICKS;
	}

	/** The root's damage before Crimson Mastery with {@code links} bodies linked. */
	public static double rootDamage(int links) {
		return ROOT_BASE + ROOT_PER_LINK * clampLinks(links);
	}

	/** What a pulse costs before the cost ledger: {@link #IDLE_ML} with no root, else the root's and each link's. */
	public static double price(boolean root, int links) {
		return root ? ROOT_ML + LINK_ML * clampLinks(links) : IDLE_ML;
	}

	/** The accent's strength for a hold charged {@code chargeTicks}: up to 1 at {@link #ACCENT_FULL_TICKS}. */
	public static double accentStrength(long chargeTicks) {
		return Math.min(1.0D, Math.max(0L, chargeTicks) / (double) ACCENT_FULL_TICKS);
	}

	/** Whether the accent may ground the charge: half strength or more. */
	public static boolean accentTakes(long chargeTicks) {
		return accentStrength(chargeTicks) >= ACCENT_MIN_STRENGTH;
	}

	/** Whether a release at {@code chargeTicks} of charge throws the Storm. */
	public static boolean stormTakes(long chargeTicks) {
		return chargeTicks >= STORM_MIN_TICKS;
	}

	/** The Storm's strength for a release at {@code chargeTicks}: up to 1 at {@link #STORM_FULL_TICKS}. */
	public static double stormStrength(long chargeTicks) {
		return Math.min(1.0D, Math.max(0L, chargeTicks) / (double) STORM_FULL_TICKS);
	}

	private static int clampLinks(int links) {
		return Math.max(0, Math.min(MAX_LINKS, links));
	}
}
