package com.vincenthuto.hemomancy.common.manipulation.ferric;

/**
 * The needle flick, Ferric's light strike (blood moveset, stage 3), as plain numbers: one forged needle off the Staff's
 * head along the look, the builder of the school's count. No Minecraft types, so it can be tested on the JVM.
 */
public final class NeedleFlickRules {
	/** Blood a flick costs, one pulse of Blood Needle on the Sculpting pulse path. */
	public static final double PRICE = 8.0D;
	/** Ticks between flicks (2.5 a second). A click while cooling is taken and does nothing. */
	public static final int COOLDOWN_TICKS = 8;
	/** The needle's speed, spread and hit before Crimson Mastery. */
	public static final float SPEED = 5.0F, INACCURACY = 0.0F;
	public static final double DAMAGE = 3.0D;
	/** Where the needle leaves the Staff's head, from the eye: forward along the look, down, and to the main-hand side. */
	public static final double HEAD_FORWARD = 0.7D, HEAD_DOWN = 0.25D, HEAD_SIDE = 0.35D;

	/** The flick plays Blood Needle's cast event, pitched up: a lighter, quicker crack than the volley. */
	public static final float SOUND_PITCH = 1.35F;

	/** The look's phases at the Staff's head, in ticks: the bead forges, the head snaps, the ribbon frays. */
	public static final int FORGE_END = 2, SNAP_END = 3, FRAY_END = 8;

	private NeedleFlickRules() {
	}

	/**
	 * The needle's base damage, so that an arrow's hit (speed times base, rounded up) lands {@link #DAMAGE} times
	 * {@code mastery}.
	 */
	public static double baseDamage(double mastery) {
		return DAMAGE * Math.max(0.0D, mastery) / SPEED;
	}

	/** Damage a second of flicking at {@code mastery}: one needle every {@link #COOLDOWN_TICKS}. */
	public static double damagePerSecond(double mastery) {
		return DAMAGE * mastery * 20.0D / COOLDOWN_TICKS;
	}

	/** Blood a second of flicking. */
	public static double bloodPerSecond() {
		return PRICE * 20.0D / COOLDOWN_TICKS;
	}
}
