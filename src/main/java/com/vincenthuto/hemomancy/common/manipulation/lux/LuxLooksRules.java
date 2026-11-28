package com.vincenthuto.hemomancy.common.manipulation.lux;

/**
 * The timelines of Lux's moveset looks (blood moveset, stage 3), as plain numbers: when the glint's needle strikes,
 * holds and frays; how the Specular Pane's veins and membrane grow, beat, flare when struck and fray when lowered; how a
 * returned shot's two legs travel; when the Wake glide's falling streams leave the soles; how a crown of light blooms on
 * a body the glide lit; and how the searchlight throbs once a release would loose the Verdict. The server keeps only
 * what it reads in {@link FlareGlintRules}, {@link SpecularPaneRules} and {@link WakeGlideRules}; the client draws from
 * these.
 */
public final class LuxLooksRules {
	/** The heartbeat every Lux moveset look pulses on: sharp beats, a rest between them. */
	public static final double HEART_RATE = 0.6D;

	// ── The glint ──

	/** How much of the shell the first person drops nearest the hand. */
	public static final double GLINT_NEAR_DROP = 0.3D;

	// ── The pane ──

	/** The veins reach the pane over this many ticks; the membrane spreads from the base up between these two. */
	public static final double VEINS_TICKS = 1.5D, MEMBRANE_FROM = 1.0D, MEMBRANE_TO = 3.0D;
	/** Where the veins enter the glass, as a share of its height up from the base tip (the forearm holds it there). */
	public static final double VEIN_ENTRY = 0.18D;
	/** How far the membrane bows toward the caster, as a share of its half height. */
	public static final double BOW = 0.08D;
	/** The membrane's rows and columns of quads. */
	public static final int ROWS = 6, COLUMNS = 4;
	/** The membrane's alpha, and its cap in first person. */
	public static final float MEMBRANE_ALPHA = 0.3F, FIRST_PERSON_MEMBRANE = 0.15F;
	/** How much lower the first person draws the pane, so its base is not across the crosshair. */
	public static final double FIRST_PERSON_DROP = 0.2D;
	/** How far the struck rim overshoots, as a share of its half width. */
	public static final double STRUCK_OVERSHOOT = 0.12D;

	// ── A return ──

	/** The incoming leg runs in to the contact over this many ticks; the outgoing leg leaves over the next. */
	public static final double RETURN_IN_TICKS = 2.0D, RETURN_OUT_TICKS = 2.0D;

	// ── The glide ──

	/** Falling streams alive at once (one leaves every period over this), and the crown's bloom. */
	public static final int STREAMS = 4;
	public static final double CROWN_BLOOM_TICKS = 3.0D;

	// ── The primed beam ──

	/** The far knot on the focus grows to this half size while primed. */
	public static final double PRIMED_KNOT = 1.3D;

	private LuxLooksRules() {
	}

	/** The shared heartbeat at {@code time}: 0 between beats, a sharp rise to 1 on each. */
	public static double heartbeat(double time) {
		return Math.pow(Math.max(0.0D, Math.sin(time * HEART_RATE)), 4.0D);
	}

	/** 0 to 1 over {@code from} to {@code to}, clamped. */
	public static double phase(double age, double from, double to) {
		if (to <= from) return age >= to ? 1.0D : 0.0D;
		return Math.max(0.0D, Math.min(1.0D, (age - from) / (to - from)));
	}

	// ── The pane ──

	/** How far the veins have grown from the forearm toward the pane, 0 to 1. */
	public static double veins(double sinceRaise) {
		return phase(sinceRaise, 0.0D, VEINS_TICKS);
	}

	/** How far up from its base the membrane has spread, 0 to 1. */
	public static double membrane(double sinceRaise) {
		return phase(sinceRaise, MEMBRANE_FROM, MEMBRANE_TO);
	}

	/** The fresh pane's sheen, base to tip, 0 to 1 over the fresh window; above 1 once it is spent. */
	public static double sheen(double sinceRaise) {
		return sinceRaise / SpecularPaneRules.FRESH_TICKS;
	}

	/** The glare after a blow, 1 at the blow falling to 0 by its end. */
	public static double glare(double sinceStruck) {
		if (sinceStruck < 0.0D) return 0.0D;
		return 1.0D - phase(sinceStruck, 0.0D, SpecularPaneRules.STRUCK_TICKS);
	}

	/** The rim's overshoot after a blow: out past its line and back, once, by the struck flare's end. */
	public static double overshoot(double sinceStruck) {
		if (sinceStruck < 0.0D || sinceStruck > SpecularPaneRules.STRUCK_TICKS) return 0.0D;
		double t = sinceStruck / SpecularPaneRules.STRUCK_TICKS;
		return Math.sin(t * Math.PI * 2.0D) * (1.0D - t) * STRUCK_OVERSHOOT;
	}

	/** How far the lowered pane has frayed, 0 to 1. */
	public static double lowered(double sinceLower) {
		return phase(sinceLower, 0.0D, SpecularPaneRules.LOWER_TICKS);
	}

	// ── A return ──

	/** The incoming leg's head, 0 at its far end to 1 at the contact. */
	public static double returnIn(double age) {
		return phase(age, 0.0D, RETURN_IN_TICKS);
	}

	/** The outgoing leg's head, 0 at the contact to 1 at its far end, after the incoming leg has arrived. */
	public static double returnOut(double age) {
		return phase(age, RETURN_IN_TICKS, RETURN_IN_TICKS + RETURN_OUT_TICKS);
	}

	/** A return's fray, 0 until both legs are drawn, then to 1 at the cue's end. */
	public static double returnFray(double age) {
		return phase(age, RETURN_IN_TICKS + RETURN_OUT_TICKS, SpecularPaneRules.RETURN_CUE_TICKS);
	}

	// ── The glide ──

	/** The ticks between one stream leaving the soles and the next. */
	public static double streamPeriod() {
		return (double) WakeGlideRules.STREAM_FADE_TICKS / STREAMS;
	}

	/** How old stream {@code slot} is at {@code time}: each slot leaves the soles once a stream's life, staggered. */
	public static double streamAge(double time, int slot) {
		return floorMod(time + slot * streamPeriod(), WakeGlideRules.STREAM_FADE_TICKS);
	}

	/** Which leaving of slot {@code slot} is drawn at {@code time}, for its seed. */
	public static long streamBirth(double time, int slot) {
		return (long) Math.floor((time + slot * streamPeriod()) / WakeGlideRules.STREAM_FADE_TICKS);
	}

	/** A crown's bloom, 0 to 1 over its first ticks. */
	public static double crownBloom(double age) {
		return phase(age, 0.0D, CROWN_BLOOM_TICKS);
	}

	/** A crown's fade, 0 after the bloom to 1 at its end. */
	public static double crownFade(double age) {
		return phase(age, CROWN_BLOOM_TICKS, WakeGlideRules.CROWN_TICKS);
	}

	// ── The primed beam ──

	/** The primed searchlight's throb: the core and the far knot beat with the heart, never below half. */
	public static double primedThrob(double time) {
		return 0.5D + 0.5D * heartbeat(time);
	}

	private static double floorMod(double value, double period) {
		double mod = value % period;
		return mod < 0.0D ? mod + period : mod;
	}
}
