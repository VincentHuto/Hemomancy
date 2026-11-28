package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * Pure numbers for the Hunger, Mortem's heavy family (blood moveset, stage 3; {@link HungerDrawSculpting}). A quick
 * release is the bite; the hold latches a tether on the aimed body and drinks it a pulse at a time, harder the more
 * afflictions the body carries, spending its Necrosis bank as it goes; the accent breaks the tether with Exsanguinate's
 * wrench, or before a latch fruits the aimed carrier. The communion forks the drink to afflicted bodies near the first.
 * Free of Minecraft types so the JVM tests read it.
 */
public final class HungerDrawRules {
	/** The aim the bite and the latch take: this many blocks times Sanguine Reach, inside this cosine of the look. */
	public static final double AIM_RANGE = 10.0D;
	public static final double AIM_DOT = 0.985D;
	/** No body latched by this held tick: the hold does nothing more until it is let go. */
	public static final int LATCH_UNTIL = 40;
	/** Ticks between the draw's pulses, the session's cadence. */
	public static final int CADENCE = 10;
	/** Blood one drinking pulse costs (30 mL/s, the 1.5-a-second band); the communion's, through Carrion. */
	public static final double DRINK_ML = 15.0D, COMMUNION_ML = 20.0D;
	/** Walking pace while the hold gathers or drinks. */
	public static final double PACE = 0.6D;
	/** A pulse's base drain and what each affliction on the body adds, before Crimson Mastery. */
	public static final float DRAIN_BASE = 1.0F, DRAIN_PER_AFFLICTION = 0.5F;
	/** The most of the body's Necrosis bank one pulse spends, at face value. */
	public static final float BANK_PER_PULSE = 1.0F;
	/** Necrosis each pulse keeps on the drunk body, at least, so a held body stays afflicted. */
	public static final int NECROSIS_TICKS = 80;
	/** The share of the health drawn the caster heals; forks heal nothing. */
	public static final float HEAL_SHARE = 0.5F;
	/** The tether lets go beyond this distance, or after this many ticks with the body out of sight. */
	public static final double BREAK_DISTANCE = 14.0D;
	public static final int BREAK_UNSEEN_TICKS = 20;
	/** The communion's forks: how many, how far from the first body, and from how many afflictions a body is forked. */
	public static final int MAX_FORKS = 3;
	public static final double FORK_RANGE = 6.0D;
	public static final int FORK_MIN_AFFLICTIONS = 1;
	/** A fork's drain base and per affliction, and the most of its bank it spends. */
	public static final float FORK_BASE = 0.5F, FORK_PER_AFFLICTION = 0.25F, FORK_BANK = 0.5F;
	/** The wrench executes at or under this share of the body's health; above it, the tear. */
	public static final float EXECUTE_SHARE = 0.30F;
	/** The tear's price, through Exsanguinate, and the accent's wait after it. */
	public static final double TEAR_ML = 40.0D;
	public static final int TEAR_COOLDOWN = 40;
	// The open accent's spread (4 blocks, Necrosis 160) is Fruiting Contagion's own cast: its numbers stay in
	// FruitingContagionManip, so they are not repeated here.

	/** The cue's timeline in ticks: the bite, the latch, a bead per pulse, the wrench's taut, tear and fray. */
	public static final int BITE_TICKS = 6, LATCH_TICKS = 4, BEAD_TICKS = 10, WRENCH_TAUT = 3, WRENCH_TEAR = 8, WRENCH_FRAY = 16;
	/** How long the draw's keyed cue lives before a pulse refreshes it. */
	public static final int DRAW_CUE_TICKS = 14;
	/** The wrench cue's count: the execute, the tear. */
	public static final int WRENCH_EXECUTE = 1, WRENCH_TEAR_CUE = 2;

	/** What a gesture did, once the hold ends. */
	public enum Gesture {
		/** Let go inside the quick window with nothing latched: the bite. */
		BITE,
		/** Let go after the quick window, or with the tether latched: the draw simply ends. */
		END
	}

	private HungerDrawRules() {
	}

	/** What letting go after {@code heldTicks} does: a bite inside {@code quickReleaseTicks} with nothing latched. */
	public static Gesture released(int heldTicks, int quickReleaseTicks, boolean latched) {
		return !latched && heldTicks >= 0 && heldTicks < Math.max(1, quickReleaseTicks) ? Gesture.BITE : Gesture.END;
	}

	/** Whether the hold may latch on this held tick: from the end of the quick window to {@link #LATCH_UNTIL}. */
	public static boolean mayLatch(int heldTicks, int quickReleaseTicks) {
		return heldTicks >= Math.max(1, quickReleaseTicks) && heldTicks <= LATCH_UNTIL;
	}

	/** One pulse's drain on a body carrying {@code afflictions}, at {@code mastery}. */
	public static float drain(int afflictions, double mastery) {
		return (float) ((DRAIN_BASE + DRAIN_PER_AFFLICTION * clampAfflictions(afflictions)) * Math.max(0.0D, mastery));
	}

	/** What one pulse spends of a bank holding {@code stored}. */
	public static float bankSpent(float stored) {
		return Math.max(0.0F, Math.min(stored, BANK_PER_PULSE));
	}

	/** A fork's drain on a body carrying {@code afflictions}, at {@code mastery}; nothing below the fork's floor. */
	public static float forkDrain(int afflictions, double mastery) {
		if (!forks(afflictions)) return 0.0F;
		return (float) ((FORK_BASE + FORK_PER_AFFLICTION * clampAfflictions(afflictions)) * Math.max(0.0D, mastery));
	}

	/** What one fork spends of a bank holding {@code stored}. */
	public static float forkBankSpent(float stored) {
		return Math.max(0.0F, Math.min(stored, FORK_BANK));
	}

	/** Whether a body carrying {@code afflictions} is forked to. */
	public static boolean forks(int afflictions) {
		return afflictions >= FORK_MIN_AFFLICTIONS;
	}

	/** What the caster heals for {@code drawn} health taken from the first body (forks give nothing). */
	public static float heal(float drawn, boolean fork) {
		return fork ? 0.0F : Math.max(0.0F, drawn) * HEAL_SHARE;
	}

	/** Whether the tether lets go: the body gone or unharmable, too far, or out of sight too long. */
	public static boolean breaks(boolean alive, boolean harmable, double distance, int unseenTicks) {
		return !alive || !harmable || distance > BREAK_DISTANCE || unseenTicks >= BREAK_UNSEEN_TICKS;
	}

	/** Whether the latched accent executes (at or under the share) rather than tears. */
	public static boolean executes(float health, float maxHealth) {
		return maxHealth > 0.0F && health <= maxHealth * EXECUTE_SHARE;
	}

	/** Whether the open accent fruits: a body is aimed and it carries Necrosis. */
	public static boolean fruits(boolean aimed, boolean necrotic) {
		return aimed && necrotic;
	}

	/** Whether the tear's wait is over {@code sinceTear} ticks after it (never torn: {@link Long#MAX_VALUE}). */
	public static boolean tearReady(long sinceTear) {
		return sinceTear >= TEAR_COOLDOWN;
	}

	/** The latch drawn taut, 0 to 1, over its first ticks. */
	public static double latch(double age) {
		return HemoEasing.smoothstep(age / LATCH_TICKS);
	}

	private static int clampAfflictions(int afflictions) {
		return Math.clamp(afflictions, 0, MortemAfflictions.MAX);
	}
}
