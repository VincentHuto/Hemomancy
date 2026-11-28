package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The Glacial Course's look (Congeatio's movement, blood moveset stage 3) as plain numbers. The press blooms ice under
 * the leading foot (0 to 3 ticks), the glide lays the track behind (3 to 16), a held course keeps that steady, and the
 * end frays for eight ticks: the strands whiten, the track's alpha falls and the heel spray drifts up. A kick-off flares
 * at the heel and dents the kicked body with frost for its own ten ticks. Ticks, no Minecraft types.
 */
final class GlacialCourseTimeline {
	static final double BLOOM_END = 3.0D, GLIDE_END = 16.0D, FRAY_TICKS = 8.0D, KICK_TICKS = 10.0D;
	/** Foot positions the track runs through, one a tick, oldest first. */
	static final int TRACK_POINTS = 12;
	/** Heel spray cards and leg strands. */
	static final int SPRAY_CARDS = 6, STRANDS = 3;
	/** How far ahead of the feet the forming ice reaches while paving, and in first person. */
	static final double AHEAD = 1.4D;
	/**
	 * First person: the eye looks down past the feet, so the road is drawn from {@code FIRST_PERSON_NEAR} to
	 * {@code FIRST_PERSON_FAR} ahead (the view's lower edge meets the ground about a block out), its knot at the near end.
	 */
	static final double FIRST_PERSON_NEAR = 1.0D, FIRST_PERSON_FAR = 3.4D;

	private GlacialCourseTimeline() {
	}

	/** The ice blooming under the leading foot at the press, 0 to 1. */
	static double bloom(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(age / BLOOM_END));
	}

	/** The fray after the course ends, 0 (running) to 1 (gone), {@code sinceEnd} ticks after it; negative while it runs. */
	static double fray(double sinceEnd) {
		return sinceEnd < 0 ? 0 : HemoEasing.clamp01(sinceEnd / FRAY_TICKS);
	}

	/** How far the frost strands have crept up the shin, 0 to 1: they grow with the bloom and the glide's first ticks. */
	static double creep(double age) {
		return HemoEasing.smoothstep(HemoEasing.clamp01(age / (BLOOM_END + 3.0D)));
	}

	/** The heartbeat the strands pulse with. */
	static double heartbeat(double time) {
		return Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
	}

	/**
	 * The kick-off flare {@code sinceKick} ticks after it, 0 to a little past 1 and back to 0: an overshoot over the
	 * first three ticks, then a fade to the tenth. Zero before it and after.
	 */
	static double kick(double sinceKick) {
		if (sinceKick < 0 || sinceKick >= KICK_TICKS) return 0;
		if (sinceKick < 3) return overshoot(sinceKick / 3);
		return 1 - HemoEasing.smoothstep(HemoEasing.clamp01((sinceKick - 3) / (KICK_TICKS - 3)));
	}

	/** How wide the track is at point {@code i} of {@code n}: it narrows toward its oldest end, as laid ice thins. */
	static double trackWidth(int i, int n) {
		return n <= 1 ? 1 : 0.55 + 0.45 * i / (double) (n - 1);
	}

	/** A rise past 1 that settles back on it (an ease-out with overshoot): 0 at 0, about 1.1 at its peak, 1 at 1. */
	private static double overshoot(double t) {
		double u = Math.max(0, Math.min(1, t)) - 1;
		return 1 + 2.70158D * u * u * u + 1.70158D * u * u;
	}
}
