package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

/**
 * Pure rules for the vitric seed, Vitric Combustion's held heavy (blood moveset, stage 3): where the seed forms and how
 * fast it follows the aim, how a held charge becomes a blast's strength, the blast's reach and blow, and what it does
 * to a burn. The same rule reads every Vitric Combustion hit's charge, so a part-charged cast on R chips the burn as a
 * pop does and a full one spends it. Every number is a first value.
 */
public final class VitricSeedRules {
	// ── The seed ──

	/** How far the aim reaches before Sanguine Reach, and the least distance the seed keeps from the eye. */
	public static final double RANGE = 22.0D, MIN_DISTANCE = 2.0D;
	/** The most the seed moves toward the aim a tick. */
	public static final double FOLLOW_SPEED = 1.5D;
	/** A pulse: its cadence, its blood, and the charge it buys at full work. */
	public static final int PULSE_TICKS = 10;
	public static final double BLOOD_PER_PULSE = 25.0D;
	public static final double CHARGE_PER_PULSE = 10.0D;
	/** The charge of a full seed. */
	public static final double FULL_CHARGE = 40.0D;
	/** Walking pace while the seed is held. */
	public static final double PACE = 0.6D;

	// ── The blast ──

	public static final double MIN_STRENGTH = 0.2D;
	public static final double BASE_RADIUS = 1.5D, RADIUS_PER_STRENGTH = 2.5D;
	/** The blast before Crimson Mastery at full strength, and its knockback. */
	public static final double DAMAGE = 12.0D, KNOCKBACK = 1.0D, KNOCKBACK_UP = 0.4D;
	/** From this strength (three pulses) the blast spends the burn; below it the burn is cut short by {@link #CHIP_TICKS}. */
	public static final double SPEND_STRENGTH = 0.75D;
	public static final int CHIP_TICKS = 20;
	/** Ticks after a blast before a new seed may form (the kit's own, not the cast's cooldown). */
	public static final int BLAST_GAP_TICKS = 20;

	// ── Anneal ──

	/** Ticks between two anneals, how long an annealed seed waits, and how close a body sets it off. */
	public static final int ANNEAL_GAP_TICKS = 20, FUSE_TICKS = 100;
	public static final double TRIGGER_RADIUS = 1.5D;

	// ── Cues (the looks read these) ──

	/** The held seed's cue lives a little over a pulse and is re-sent each pulse and whenever it moves. */
	public static final int HELD_CUE_TICKS = 14;
	/** The held cue is re-sent once the seed has moved this far since the last one, at most every other tick. */
	public static final double CUE_MOVE = 0.25D;
	public static final int CUE_EVERY_TICKS = 2;
	/** An annealed seed's cue is re-sent each core tick. */
	public static final int CORE_TICK = 10;
	public static final int BURST_TICKS = 22;

	private VitricSeedRules() {
	}

	/** The blast's strength for a held charge: its share of a full one, never under {@link #MIN_STRENGTH}. */
	public static double strength(double charge) {
		return Math.max(MIN_STRENGTH, Math.min(1.0D, charge / FULL_CHARGE));
	}

	/** The charge after one more pulse bought at {@code work} (1 at full; a dry pulse swells it slower). */
	public static double charged(double charge, double work) {
		return Math.max(0.0D, Math.min(FULL_CHARGE, charge + CHARGE_PER_PULSE * Math.max(0.0D, Math.min(1.0D, work))));
	}

	public static double radius(double strength) {
		return BASE_RADIUS + RADIUS_PER_STRENGTH * HemoEasing.clamp01(strength);
	}

	/** The blast's blow before Crimson Mastery. */
	public static double damage(double strength) {
		return DAMAGE * HemoEasing.clamp01(strength);
	}

	public static double knockback(double strength) {
		return KNOCKBACK * HemoEasing.clamp01(strength);
	}

	/** The share of a burn's combustion bonus a Vitric Combustion hit of this charge cashes. */
	public static double combustionShare(double charge) {
		return 0.5D + 0.5D * HemoEasing.clamp01(charge);
	}

	/** Whether a Vitric Combustion hit of this charge spends the burn; below it the burn is chipped and left burning. */
	public static boolean spends(double charge) {
		return charge >= SPEND_STRENGTH - 1.0E-6D;
	}

	/** The seed's next point: toward {@code aim}, at most {@link #FOLLOW_SPEED} along the way. */
	public static Vec3 follow(Vec3 seed, Vec3 aim) {
		Vec3 to = aim.subtract(seed);
		double distance = to.length();
		return distance <= FOLLOW_SPEED ? aim : seed.add(to.scale(FOLLOW_SPEED / distance));
	}

	/**
	 * Where the seed forms for an aim from {@code eye} along {@code look} whose clip came to {@code point}: that point,
	 * held at least {@link #MIN_DISTANCE} from the eye along the look.
	 */
	public static Vec3 held(Vec3 eye, Vec3 look, Vec3 point) {
		if (point.distanceTo(eye) >= MIN_DISTANCE) return point;
		Vec3 unit = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
		return eye.add(unit.scale(MIN_DISTANCE));
	}

	/** Whole pulses a charge holds, 0 to 4. */
	public static int pulses(double charge) {
		return (int) Math.max(0, Math.min(FULL_CHARGE / CHARGE_PER_PULSE, Math.floor(charge / CHARGE_PER_PULSE + 1.0E-6D)));
	}

	/** The seed cue's count: 1 + whole pulses (0 to 4), and 8 more when annealed. */
	public static int seedCue(double charge, boolean annealed) {
		return 1 + pulses(charge) + (annealed ? 8 : 0);
	}

	/** The blast cue's count: 1 + whole pulses, 8 more when it spent the burn, 16 more when the seed guttered unblown. */
	public static int burstCue(double charge, boolean spent, boolean guttered) {
		return 1 + pulses(charge) + (spent ? 8 : 0) + (guttered ? 16 : 0);
	}
}
