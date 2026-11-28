package com.vincenthuto.hemomancy.client.player;

import java.util.HashMap;
import java.util.Map;

/**
 * What Tenebris's moveset cues have shown on each body (blood moveset, stage 3), kept for its poses and its looks: when
 * the slip's cue took its present state (drawn, or a blow slipped), and when a shade step landed. The slip's cue is keyed
 * to the caster and only refreshed when its state changes, so its age runs from the hold's first slip, not from the
 * blow; the geometry that draws it stamps here the frame the state changed, and the slip's timeline runs from that.
 * Every client stamps what the server's cues say, the caster's own and an onlooker's alike. Times are game ticks.
 * Render thread only.
 */
public final class TenebrisMovesetPoseState {
	/** A cue not drawn for this long is gone: the next frame it shows is a new one. */
	private static final double GAP_TICKS = 3;
	/** How long a stamp is kept once nothing has refreshed it. */
	private static final double KEEP_TICKS = 80;

	private record Slip(int count, double since, double seen) {
	}

	private record Step(double born) {
	}

	private static final Map<Integer, Slip> SLIPS = new HashMap<>();
	private static final Map<Integer, Step> STEPS = new HashMap<>();

	private TenebrisMovesetPoseState() {
	}

	/** Every stamp is keyed by entity id, which the next world reuses: forgotten on logout. */
	public static void clear() {
		SLIPS.clear();
		STEPS.clear();
	}

	/**
	 * {@code entityId}'s slip cue of {@code count} is drawn at {@code now}, the cue {@code age} ticks old. Returns the ticks
	 * since this state began: from the cue's birth when it is new, from this frame when its count just changed.
	 */
	public static double slipSeen(int entityId, int count, double now, double age) {
		Slip had = SLIPS.get(entityId);
		double since;
		if (had == null || now - had.seen() > GAP_TICKS || now < had.since()) since = now - Math.max(0, age);
		else if (had.count() != count) since = now;
		else since = had.since();
		SLIPS.put(entityId, new Slip(count, since, now));
		if (SLIPS.size() > 32) SLIPS.values().removeIf(slip -> now - slip.seen() > KEEP_TICKS);
		return now - since;
	}

	/** Ticks since {@code entityId}'s slip cue took {@code count}, while it is still drawn; -1 otherwise. */
	public static double sinceSlip(int entityId, int count, double now) {
		Slip had = SLIPS.get(entityId);
		if (had == null || had.count() != count || now - had.seen() > GAP_TICKS) return -1;
		return Math.max(0, now - had.since());
	}

	/** A shade step landed {@code entityId} at {@code born}. */
	public static void stepped(int entityId, double born) {
		Step had = STEPS.get(entityId);
		if (had != null && Math.abs(had.born() - born) < 0.5) return;
		STEPS.put(entityId, new Step(born));
		if (STEPS.size() > 32) STEPS.values().removeIf(step -> born - step.born() > KEEP_TICKS);
	}

	/** Ticks since {@code entityId}'s last shade step landed, or -1 with none kept. */
	public static double sinceStepped(int entityId, double now) {
		Step had = STEPS.get(entityId);
		if (had == null) return -1;
		double since = now - had.born();
		if (since < 0 || since > KEEP_TICKS) return -1;
		return since;
	}
}
