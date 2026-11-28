package com.vincenthuto.hemomancy.common.manipulation.ductilis;

/**
 * The arc tap's numbers (blood moveset, stage 3: Ductilis's school light, on Synaptic Jolt's kit), free of Minecraft
 * types. A click picks the nearest body in a wide cone and jolts it lightly; a second tap on the same body inside the
 * circuit window closes the circuit, hitting harder and laying a short Conductive Mark, which one caster may lay on one
 * body only so often.
 */
public final class SynapticArcRules {
	/** The cone's reach before Sanguine Reach, and its half-angle as a cosine. */
	public static final double RANGE = 7.0D, CONE_DOT = 0.72D;
	/** Blood a tap costs before the cost ledger. A tap burns no Temper, as a lash tap does. */
	public static final double TAP_ML = 8.0D;
	/** Ticks between taps: a click inside this is taken and does nothing. */
	public static final int COOLDOWN_TICKS = 12;
	/** A second tap on the same body within this many ticks of the first closes the circuit. */
	public static final int CIRCUIT_WINDOW_TICKS = 20;
	/**
	 * The Disrupted levels a closed circuit adds over the tap's own (the Conductive Mark's tag until 2026-11-27), and how
	 * long one caster must wait to circuit-charge the same body again.
	 */
	public static final int CIRCUIT_CHARGE_LEVELS = 1, REMARK_WAIT_TICKS = 40;
	/** Damage before Crimson Mastery: an ordinary tap, and the tap that closes the circuit. */
	public static final double TAP_DAMAGE = 1.5D, CIRCUIT_DAMAGE = 2.5D;
	/** How long the tap leaves its body Disrupted (the school's state). */
	public static final int DISRUPTED_TICKS = 10;

	private SynapticArcRules() {
	}

	/** Whether a tap may strike at {@code now}, the last having struck at {@code lastTap} (negative: never). */
	public static boolean ready(long lastTap, long now) {
		return lastTap < 0L || now - lastTap >= COOLDOWN_TICKS;
	}

	/** Ticks until a tap may strike again; 0 when it may. */
	public static int readyIn(long lastTap, long now) {
		return lastTap < 0L ? 0 : (int) Math.max(0L, COOLDOWN_TICKS - (now - lastTap));
	}

	/**
	 * Whether a tap on body {@code body} at {@code now} closes the circuit: this caster's previous tap struck the same
	 * body ({@code lastBody}, -1 with none) no more than {@link #CIRCUIT_WINDOW_TICKS} ago.
	 */
	public static boolean closesCircuit(int lastBody, long lastStruck, int body, long now) {
		return lastBody >= 0 && lastBody == body && lastStruck >= 0L && now - lastStruck <= CIRCUIT_WINDOW_TICKS;
	}

	/** Whether this caster may circuit-mark a body it last circuit-marked at {@code lastMarked} (negative: never). */
	public static boolean mayMark(long lastMarked, long now) {
		return lastMarked < 0L || now - lastMarked >= REMARK_WAIT_TICKS;
	}

	/** A tap's damage after Crimson Mastery, landing softer by a dry pulse's {@code work} share. */
	public static float damage(boolean circuit, double mastery, double work) {
		return (float) ((circuit ? CIRCUIT_DAMAGE : TAP_DAMAGE) * mastery * Math.max(0.0D, work));
	}
}
