package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingRules;
import net.minecraft.world.phys.Vec3;

/**
 * The glint, Lux's school light (blood moveset, stage 3), as plain numbers: a needle of light down the crosshair that
 * banks once off the first wall it meets, as light off a mirror ({@link SpecularPaneRules#reflect}), and runs on. It
 * lights an unlit body (longer when it found it round a corner) and warms a lit one into Lux's focus.
 */
public final class FlareGlintRules {
	/** The first leg's reach and the banked leg's, before Sanguine Reach and Bright Eyed; how wide the needle is. */
	public static final double REACH = 12.0D, BANK_REACH = 8.0D, RADIUS = 0.35D;
	/** How far off the face the banked leg starts, so it does not meet the face it left. */
	public static final double BANK_LIFT = 0.02D;
	/** The hit on an unlit body and on a lit one, before Crimson Mastery. */
	public static final float UNLIT_DAMAGE = 1.5F, LIT_DAMAGE = 2.0F;
	/** What an unlit body is given: Illuminated, longer when the needle banked to reach it. */
	public static final int ILLUMINATED_TICKS = 60, BANKED_ILLUMINATED_TICKS = 120;
	/** A tap's price and a miss's, before the cost ledger; neither burns Temper (a tap, as a lash's). */
	public static final double PRICE = 5.0D, MISS_PRICE = 2.0D;
	/** Ticks between taps, and the work each paid tap banks toward a credited use of the Flare. */
	public static final int COOLDOWN_TICKS = 12, BANKED_TICKS = 12;
	/** Where the needle leaves the Staff's head: before the eye, a little down and to the main hand's side. */
	public static final double HEAD_FORWARD = 0.6D, HEAD_SIDE = 0.3D, HEAD_DOWN = 0.25D;
	/** The cast sound's pitch. */
	public static final float SOUND_PITCH = 1.6F;

	// ── The cue (ManipulationVisuals FLARE_GLINT, one burst a leg) ──

	/** What a leg came to, carried in its cue's count. */
	public enum Outcome {
		MISS, UNLIT, LIT, FIZZLE
	}

	/** The cue's count bits: the banked leg, and a needle that banked. The outcome sits above them. */
	public static final int CUE_SECOND_LEG = 1, CUE_BANKED = 2, CUE_OUTCOME_SHIFT = 2;
	/** Look phases: the strike, the hold, the fray to the cue's end. */
	public static final int STRIKE_END = 1, HOLD_END = 3, FRAY_END = 8;

	private FlareGlintRules() {
	}

	/** The hit on a body, before Crimson Mastery. */
	public static float damage(boolean lit) {
		return lit ? LIT_DAMAGE : UNLIT_DAMAGE;
	}

	/** How long an unlit body stays Illuminated: longer when the needle banked to reach it. */
	public static int illuminatedTicks(boolean banked) {
		return banked ? BANKED_ILLUMINATED_TICKS : ILLUMINATED_TICKS;
	}

	/** A tap's price before the cost ledger: the whole one when a body was struck, the miss's when none was. */
	public static double price(boolean struck) {
		return struck ? PRICE : MISS_PRICE;
	}

	/** Whether a tap at {@code now} is off the cooldown of one at {@code last} (under 0 for never). */
	public static boolean ready(long last, long now) {
		return last < 0L || now - last >= COOLDOWN_TICKS;
	}

	/** Credited uses of the Flare a paid tap earns, with {@code banked} ticks already banked before it. */
	public static int creditedUses(int banked) {
		return SculptingRules.creditedUses(banked, BANKED_TICKS);
	}

	/** The banked leg's heading: the first leg's, mirrored off the face it met. */
	public static Vec3 bank(Vec3 heading, Vec3 faceNormal) {
		return SpecularPaneRules.reflect(heading, faceNormal).normalize();
	}

	/** Where the banked leg starts: the contact point lifted off the face. */
	public static Vec3 bankStart(Vec3 contact, Vec3 faceNormal) {
		return contact.add(faceNormal.normalize().scale(BANK_LIFT));
	}

	/** One leg's cue count. */
	public static int cue(boolean secondLeg, boolean banked, Outcome outcome) {
		return (secondLeg ? CUE_SECOND_LEG : 0) | (banked ? CUE_BANKED : 0) | (outcome.ordinal() << CUE_OUTCOME_SHIFT);
	}

	public static boolean secondLeg(int cue) {
		return (cue & CUE_SECOND_LEG) != 0;
	}

	public static boolean banked(int cue) {
		return (cue & CUE_BANKED) != 0;
	}

	public static Outcome outcome(int cue) {
		int ordinal = cue >>> CUE_OUTCOME_SHIFT;
		Outcome[] all = Outcome.values();
		return ordinal >= 0 && ordinal < all.length ? all[ordinal] : Outcome.MISS;
	}

	/** The strike's progress, 0 to 1 over the first tick. */
	public static double strike(double age) {
		return Math.max(0.0D, Math.min(1.0D, age / STRIKE_END));
	}

	/** The fray's progress, 0 until the hold ends, then to 1 at the cue's end. */
	public static double fray(double age) {
		return Math.max(0.0D, Math.min(1.0D, (age - HOLD_END) / (FRAY_END - HOLD_END)));
	}
}
