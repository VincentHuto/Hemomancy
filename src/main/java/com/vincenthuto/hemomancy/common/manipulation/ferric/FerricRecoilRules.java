package com.vincenthuto.hemomancy.common.manipulation.ferric;

import net.minecraft.world.phys.Vec3;

/**
 * Ferric Recoil, the school's movement (blood moveset, stage 3), as plain numbers: the movement key's press returns the
 * motion the caster brings. Off a needled body in the crosshair both are shoved apart; off a sturdy face the body does not
 * touch it banks along a wall, brakes a fall off a floor, or dives off a ceiling. Anything else is plain blood's rush.
 * Only plain vectors, so it can be tested on the JVM.
 */
public final class FerricRecoilRules {
	/** What a press does. */
	public enum Kind {
		/** Nothing to push off: plain blood's rush answers. */
		NONE,
		/** A needled body in the crosshair: caster and body pushed apart. */
		SHOVE,
		/** A wall the caster runs at: the bank shot. */
		WALL,
		/** A floor below the airborne caster: the air brake. */
		FLOOR,
		/** A ceiling above: the dive. */
		CEILING
	}

	/** Which way the aimed face looks. */
	public enum Face {
		NONE, WALL, FLOOR, CEILING
	}

	/** A needled body is shoved within this many blocks, inside this cone of the crosshair (cosine). */
	public static final double SHOVE_RANGE = 8.0D, SHOVE_CONE = 0.97D;
	/** A face is kicked off within this many blocks of the eye. */
	public static final double KICK_RANGE = 4.0D;
	/** The bank needs at least this much horizontal speed into the wall, a tick. */
	public static final double MIN_INTO = 0.15D;
	/** The bank's outward speed is held between these, then times the strength; it lifts this much. */
	public static final double OUT_MIN = 0.7D, OUT_MAX = 1.2D, BANK_LIFT = 0.3D;
	/** The air brake's upward speed and the ceiling dive's downward speed, times the strength. */
	public static final double FLOOR_LIFT = 0.45D, CEILING_DIVE = 0.8D;
	/** Full strength at this distance or nearer, falling to {@link #FAR_STRENGTH} at {@link #KICK_RANGE}. */
	public static final double NEAR = 1.5D, FAR_STRENGTH = 0.6D;
	/** The shove: the caster back along the look and up; the body along the look, and a needle's worth more each. */
	public static final double SHOVE_BACK = 1.0D, SHOVE_LIFT = 0.25D;
	public static final double BODY_BASE = 0.5D, BODY_PER_NEEDLE = 0.12D, BODY_LIFT = 0.1D;
	/** A dry pulse pushes this much as hard. */
	public static final double DRY_STRENGTH = 0.8D;
	/** Recoil's own cooldown (the plain rush keeps its own), its price, one pulse of Ferric Recoil. */
	public static final int COOLDOWN_TICKS = 16;
	public static final double PRICE = 30.0D;
	/** The look's phases, in ticks: the print strikes, the ribbon stretches, the print cracks and frays. */
	public static final int STRIKE_END = 2, PUSH_END = 6, FRAY_END = 14;

	private FerricRecoilRules() {
	}

	/**
	 * What a press does: a shove before a kick before nothing. A face the body touches is never kicked (walking up to a
	 * wall and holding the key clings, as plain blood does), a floor only while airborne, a wall only when the caster
	 * runs at it.
	 */
	public static Kind decide(boolean needledBodyAimed, Face face, boolean touching, boolean airborne, double speedInto) {
		if (needledBodyAimed) return Kind.SHOVE;
		if (face == null || face == Face.NONE || touching) return Kind.NONE;
		return switch (face) {
			case FLOOR -> airborne ? Kind.FLOOR : Kind.NONE;
			case CEILING -> Kind.CEILING;
			case WALL -> speedInto >= MIN_INTO ? Kind.WALL : Kind.NONE;
			default -> Kind.NONE;
		};
	}

	/** The kick's strength off a face {@code distance} blocks from the eye: 1 to {@link #NEAR}, falling to 0.6 at 4. */
	public static double strength(double distance) {
		if (distance <= NEAR) return 1.0D;
		if (distance >= KICK_RANGE) return FAR_STRENGTH;
		double t = (distance - NEAR) / (KICK_RANGE - NEAR);
		return 1.0D + (FAR_STRENGTH - 1.0D) * t;
	}

	/** What a pulse's work share does to the push: full when paid in full, {@link #DRY_STRENGTH} when dry. */
	public static double dry(double work) {
		return work < 1.0D ? DRY_STRENGTH : 1.0D;
	}

	/** Horizontal speed toward the wall whose outward normal is {@code normal} (positive: running into it). */
	public static double speedInto(Vec3 velocity, Vec3 normal) {
		Vec3 n = flat(normal);
		return n.lengthSqr() < 1.0E-8D ? 0.0D : -(velocity.x * n.x + velocity.z * n.z);
	}

	/**
	 * The bank: the horizontal velocity mirrored about the wall's plane, its outward part held between
	 * {@link #OUT_MIN} and {@link #OUT_MAX} and times {@code strength}, the part along the wall kept, and a lift.
	 */
	public static Vec3 bank(Vec3 velocity, Vec3 normal, double strength) {
		Vec3 n = flat(normal);
		double into = speedInto(velocity, n);
		Vec3 horizontal = new Vec3(velocity.x, 0.0D, velocity.z);
		double normalPart = horizontal.x * n.x + horizontal.z * n.z;
		Vec3 along = horizontal.subtract(n.scale(normalPart));
		double out = Math.max(OUT_MIN, Math.min(OUT_MAX, into)) * strength;
		return new Vec3(along.x + n.x * out, Math.max(velocity.y, 0.0D) + BANK_LIFT, along.z + n.z * out);
	}

	/** The air brake: the fall stopped, an upward push, the horizontal kept. */
	public static Vec3 brake(Vec3 velocity, double strength) {
		return new Vec3(velocity.x, FLOOR_LIFT * strength, velocity.z);
	}

	/** The dive off a ceiling: a downward push, the horizontal kept. */
	public static Vec3 dive(Vec3 velocity, double strength) {
		return new Vec3(velocity.x, -CEILING_DIVE * strength, velocity.z);
	}

	/** The caster's half of a shove: back along the flat look, and up. */
	public static Vec3 shoveCaster(Vec3 look, double strength) {
		Vec3 back = flat(look).scale(-1.0D);
		Vec3 unit = back.lengthSqr() < 1.0E-8D ? Vec3.ZERO : back.normalize();
		return new Vec3(unit.x * SHOVE_BACK * strength, SHOVE_LIFT, unit.z * SHOVE_BACK * strength);
	}

	/** The body's half: along the flat look, 0.5 and 0.12 a needle, its knockback resistance taken off. */
	public static Vec3 shoveBody(Vec3 look, int needles, double knockbackResistance, double strength) {
		Vec3 flat = flat(look);
		Vec3 unit = flat.lengthSqr() < 1.0E-8D ? Vec3.ZERO : flat.normalize();
		double speed = (BODY_BASE + BODY_PER_NEEDLE * Math.max(0, needles)) * strength
				* (1.0D - Math.max(0.0D, Math.min(1.0D, knockbackResistance)));
		return new Vec3(unit.x * speed, speed > 0.0D ? BODY_LIFT : 0.0D, unit.z * speed);
	}

	private static Vec3 flat(Vec3 vector) {
		return new Vec3(vector.x, 0.0D, vector.z);
	}
}
