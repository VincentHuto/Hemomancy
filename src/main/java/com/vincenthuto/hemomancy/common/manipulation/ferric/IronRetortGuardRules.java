package com.vincenthuto.hemomancy.common.manipulation.ferric;

/**
 * The Retort guard, Ferric's school guard (blood moveset, stage 3), as plain numbers: it turns melee by the iron already
 * in the striker, barbs the striker with one more needle, and at the caster's cap throws the striker off and bursts the
 * needles out. Against shots it is only the plain block. No Minecraft types, so it can be tested on the JVM.
 */
public final class IronRetortGuardRules {
	/** The Retort is raised only on a creature the caster may harm within this many blocks. */
	public static final double RANGE = 6.0D;
	/** Walking pace while it is raised. */
	public static final double PACE = 0.6D;
	/** Upkeep: blood a pulse, at the default cadence (4 mL a second). */
	public static final double UPKEEP_PER_PULSE = 2.0D;
	/** Blood a turned melee hit costs, as one more pulse of Iron Retort. */
	public static final double TURN_PRICE = 12.0D;
	/** The share of a melee hit taken off with no needles in the striker, what each needle adds, and the most. */
	public static final double CUT_BASE = 0.30D, CUT_PER_NEEDLE = 0.12D, CUT_MAX = 0.66D;
	/** The repel at the cap: knockback, damage a needle before Crimson Mastery, and ticks before it bursts that striker again. */
	public static final double REPEL_KNOCKBACK = 1.4D;
	public static final double REPEL_DAMAGE_PER_NEEDLE = 1.5D;
	public static final int REPEL_LOCKOUT_TICKS = 20;

	/** The look's phases, in ticks: the collar rises, a spine fires on a turned hit, every spine fires on a repel, it lowers. */
	public static final int RAISE_TICKS = 4, TURN_TICKS = 6, REPEL_TICKS = 8, LOWER_TICKS = 6;
	/** A turned blow and a repel play Iron Retort's cast event at these pitches: a lighter ring, then a heavier one. */
	public static final float TURN_PITCH = 0.9F, REPEL_PITCH = 0.7F;
	/** Strikers within this many blocks get a spine aimed at them in the look. */
	public static final double SPINE_RANGE = 4.0D;

	private IronRetortGuardRules() {
	}

	/** The share of a melee blow taken off when the striker carries {@code needles}: 0.30, 0.42, 0.54, then 0.66. */
	public static double cut(int needles) {
		return Math.min(CUT_MAX, CUT_BASE + CUT_PER_NEEDLE * Math.max(0, needles));
	}

	/** What a blow of {@code amount} lands as once the Retort cuts it, a dry pulse taking off only its work share. */
	public static float turned(float amount, int needles, double work) {
		double share = cut(needles) * Math.max(0.0D, Math.min(1.0D, work));
		return (float) (Math.max(0.0F, amount) * (1.0D - share));
	}

	/** Whether a striker carrying {@code needles} is repelled by a caster whose cap is {@code cap}. */
	public static boolean repels(int needles, int cap) {
		return needles >= cap;
	}

	/** Whether the striker may be repelled again, {@code sinceLast} ticks after its last repel (negative: never). */
	public static boolean repelReady(long sinceLast) {
		return sinceLast < 0 || sinceLast >= REPEL_LOCKOUT_TICKS;
	}

	/** The repel's burst damage before the striker's own reductions: 1.5 a needle times Crimson Mastery. */
	public static float repelDamage(int needles, double mastery) {
		return (float) (REPEL_DAMAGE_PER_NEEDLE * Math.max(0, needles) * Math.max(0.0D, mastery));
	}
}
