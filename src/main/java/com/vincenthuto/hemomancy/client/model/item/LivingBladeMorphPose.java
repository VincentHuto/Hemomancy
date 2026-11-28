package com.vincenthuto.hemomancy.client.model.item;

import static com.vincenthuto.hemomancy.client.model.item.LivingBladeMorphMesh.*;

import com.vincenthuto.hemomancy.common.util.HemoEasing;
import java.util.Arrays;

/**
 * Where each joint of the Living Blade's morph rig sits at a moment: the blade recurving from one form into the other,
 * or idling in one. The motion is the generator's (tools/model_export/living_blade_morph.py), played live instead of
 * from baked keyframes. Bends are joint bends in Blockbench degrees; twist runs 0 (tame side out) to 180 (untamed side
 * out).
 */
public final class LivingBladeMorphPose {
	/** Seconds from the toggle until the blade has landed in its new form. */
	public static final float TRANSITION_SECONDS = LEAD + LAG * (SEGMENTS - 1) + DURATION + TAIL;
	/** Seconds the idle motion takes to fade in after a transition lands. */
	static final float IDLE_FADE_SECONDS = 0.6F;
	private static final double TAME_IDLE_PERIOD = 4.0;
	private static final double UNTAMED_IDLE_PERIOD = 2.0;

	/** Joint bend per segment, index 0 = segment 1. */
	public final float[] bend = new float[SEGMENTS];
	/** Twist about the blade's long axis per segment. */
	public final float[] twist = new float[SEGMENTS];
	/** Whether the untamed geometry is the set shown: index 0 = hilt, 1..8 = segments. */
	public final boolean[] untamedShown = new boolean[SEGMENTS + 1];
	/** Segment 2's length, 0 = tame .. 1 = untamed. */
	public float grow;

	/**
	 * @param untamed      the form the blade is in now (or is turning into)
	 * @param sinceToggle  seconds since it was toggled; anything past the transition (or negative) is settled
	 * @param clockSeconds a running clock for the idle motion
	 */
	public LivingBladeMorphPose sample(boolean untamed, float sinceToggle, double clockSeconds) {
		boolean crossing = sinceToggle >= 0 && sinceToggle < TRANSITION_SECONDS;
		float idle = 1.0F;
		if (crossing) {
			for (int i = 0; i < SEGMENTS; i++) {
				crossing(i, sinceToggle, untamed);
			}
			untamedShown[0] = untamedShown[1];
			idle = 0.0F;
		} else {
			for (int i = 0; i < SEGMENTS; i++) {
				bend[i] = untamed ? UNTAMED_BEND[i] : TAME_BEND[i];
				twist[i] = untamed ? 180.0F : 0.0F;
			}
			Arrays.fill(untamedShown, untamed);
			grow = untamed ? 1.0F : 0.0F;
			if (sinceToggle >= TRANSITION_SECONDS) {
				idle = smoother((sinceToggle - TRANSITION_SECONDS) / IDLE_FADE_SECONDS);
			}
		}
		if (idle > 0.0F) {
			addIdle(untamed, clockSeconds, idle);
		}
		return this;
	}

	private void crossing(int k, float t, boolean forward) {
		float u = (t - LEAD - LAG * k) / DURATION;
		float s = smoother(u);
		float m = forward ? s : 1.0F - s;
		float b = TAME_BEND[k] + (UNTAMED_BEND[k] - TAME_BEND[k]) * m;
		// anticipation: curl a little further into the old form first
		if (u > -0.3F && u < 0.15F) {
			b -= (PRECURL[0] + PRECURL[1] * k) * (float) Math.sin(Math.PI * (u + 0.3F) / 0.45F);
		}
		// mid crossing: whip through a counter-curve
		if (u > 0.0F && u < 1.0F) {
			b += (RECURVE[0] + RECURVE[1] * k) * (float) Math.sin(Math.PI * u);
		}
		// landing: overshoot past the new curve and settle
		if (u > 1.0F) {
			float w = u - 1.0F;
			// faded out over the last SETTLE seconds so the blade lands exactly in its form
			float fade = 1.0F - smoother((t - (TRANSITION_SECONDS - SETTLE)) / SETTLE);
			b -= (WOBBLE[0] + WOBBLE[1] * k) * fade
					* (float) (Math.exp(-4.0 * w) * Math.sin(w * 2.0 * Math.PI * 1.6));
		}
		bend[k] = b;
		float a = TWIST_WINDOW[0];
		float z = TWIST_WINDOW[1];
		float tw = smoother((u - a) / (z - a));
		twist[k] = 180.0F * (forward ? tw : 1.0F - tw);
		// the two geometry sets trade places when the segment is edge-on
		boolean swapped = u >= a + 0.5F * (z - a);
		untamedShown[k + 1] = swapped == forward;
		if (k == 1) {
			grow = m;
		}
	}

	private void addIdle(boolean untamed, double clockSeconds, float weight) {
		double period = untamed ? UNTAMED_IDLE_PERIOD : TAME_IDLE_PERIOD;
		double ph = 2.0 * Math.PI * (clockSeconds % period) / period;
		for (int k = 0; k < SEGMENTS; k++) {
			if (untamed) {
				// restless: the tip writhes and the edge keeps turning to look
				bend[k] += weight * (float) ((0.5 + 0.3 * k) * Math.sin(ph - 0.7 * k)
						+ 0.35 * k * Math.sin(2.0 * ph + 0.9 * k));
				twist[k] += weight * (float) (1.5 * k * Math.sin(2.0 * ph - 0.8 * k));
			} else {
				// slow breath: a faint flex that grows toward the tip
				bend[k] += weight * (float) ((0.25 + 0.12 * k) * Math.sin(ph - 0.35 * k));
			}
		}
	}

	private static float smoother(float u) {
		return HemoEasing.smootherstep(HemoEasing.clamp01(u));
	}
}
