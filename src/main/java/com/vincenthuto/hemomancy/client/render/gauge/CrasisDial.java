package com.vincenthuto.hemomancy.client.render.gauge;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading;
import com.vincenthuto.hemomancy.common.util.HemoEasing;

import java.util.Arrays;
import java.util.List;

/** The gauge's shared display state. Spoke lengths and pool steps are indexed by Temper ordinal. */
public record CrasisDial(boolean lit, boolean slack, float[] spokes, int[] wells, Tone tone,
		EnumBloodTemper leading, boolean showDots) {
	public static final int WELL_STEPS = 4;
	public static final float MIN_SPOKE = 0.2F;
	private static final int TEMPER_COUNT = EnumBloodTemper.values().length;

	public enum Tone {
		PALE, LEANING, CRISIS
	}

	public CrasisDial {
		spokes = spokes.clone();
		wells = wells.clone();
	}

	public static CrasisDial of(HumoralReading reading, float[] shares, float[] pools, float[] caps,
			boolean bloodActive) {
		int[] wells = new int[TEMPER_COUNT];
		float largest = 0.0F;
		for (int i = 0; i < TEMPER_COUNT; i++) {
			float cap = caps[i] > 0.0F ? caps[i] : 1.0F;
			wells[i] = Math.round(WELL_STEPS * Math.clamp(pools[i] / cap, 0.0F, 1.0F));
			largest = Math.max(largest, shares[i]);
		}
		float[] spokes = floorSpokes();
		if (reading.settled() && largest > 0.0F) {
			for (int i = 0; i < TEMPER_COUNT; i++) {
				spokes[i] = Math.max(MIN_SPOKE, shares[i] / largest);
			}
		}
		Tone tone = switch (reading.band()) {
			case EUKRASIA -> Tone.PALE;
			case LEANING -> Tone.LEANING;
			case DYSKRASIA -> Tone.CRISIS;
		};
		return new CrasisDial(bloodActive, !reading.settled(), spokes, wells, tone, leadingTemper(reading), true);
	}

	private static EnumBloodTemper leadingTemper(HumoralReading reading) {
		return switch (reading.humor()) {
			case null -> null;
			case SANGUINE -> EnumBloodTemper.ANIMUS;
			case CHOLERIC -> EnumBloodTemper.LUX;
			case MELANCHOLIC -> EnumBloodTemper.MORTEM;
			case PHLEGMATIC -> EnumBloodTemper.TENEBRIS;
			case CALIDUM -> EnumBloodTemper.FLAMMEUS;
			case HUMIDUM -> EnumBloodTemper.DUCTILIS;
			case FRIGIDUM -> EnumBloodTemper.CONGEATIO;
			case SICCUM -> EnumBloodTemper.FERRIC;
		};
	}

	/** The idle graph is safe to show when the wearer's blood is private. */
	public static CrasisDial idle() {
		return new CrasisDial(true, true, floorSpokes(), new int[TEMPER_COUNT], Tone.PALE, null, false);
	}

	/** The already-public surge cue supplies the three corners that spike. */
	public CrasisDial flared(List<EnumBloodTemper> schools) {
		float[] spikes = spokes.clone();
		for (EnumBloodTemper school : schools) {
			spikes[school.ordinal()] = 1.0F;
		}
		return new CrasisDial(lit, false, spikes, new int[TEMPER_COUNT], Tone.CRISIS, null, showDots);
	}

	private static float[] floorSpokes() {
		float[] spokes = new float[TEMPER_COUNT];
		Arrays.fill(spokes, MIN_SPOKE);
		return spokes;
	}

	/** All local views sample the same four-tick transition using the game clock. */
	static final class Easing {
		private static final float TICKS = 4.0F;
		private float[] from;
		private float[] target;
		private double started;

		CrasisDial sample(CrasisDial dial, double time, boolean flaring) {
			if (target == null || time < started || !dial.lit || dial.slack || flaring) {
				from = target = dial.spokes;
				started = time;
				return dial;
			}
			if (!Arrays.equals(target, dial.spokes)) {
				from = at(time);
				target = dial.spokes;
				started = time;
			}
			if (time - started >= TICKS || from == target) return dial;
			return new CrasisDial(dial.lit, dial.slack, at(time), dial.wells, dial.tone, dial.leading, dial.showDots);
		}

		private float[] at(double time) {
			float t = HemoEasing.smoothstep(Math.clamp((float) (time - started) / TICKS, 0.0F, 1.0F));
			float[] result = new float[TEMPER_COUNT];
			for (int i = 0; i < TEMPER_COUNT; i++) {
				result[i] = from[i] + (target[i] - from[i]) * t;
			}
			return result;
		}
	}
}
