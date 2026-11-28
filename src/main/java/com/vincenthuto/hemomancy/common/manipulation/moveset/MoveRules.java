package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * The movement key's pure rules (blood moveset, stage 1): which way a rush goes, how a leap leaves a wall, what a held
 * key latches, and when a haul that reaches a wall becomes a cling. The tuned numbers (price, cooldown, impulse, latch
 * delay) live in {@link MovesetTuning}; the fixed shape of the moves lives here. No level in here.
 */
public final class MoveRules {
	/** What a still-held movement key takes hold of. */
	public enum Latch {
		NONE, CLING, TENDON
	}

	/** The rush lifts the body off the ground by at least this much, so ground friction does not eat it. */
	public static final double RUSH_LIFT = 0.1D;
	/** A walking input shorter than this is no input: the rush goes along the look. */
	public static final double MIN_INPUT = 1.0E-4D;
	/** A leap off a wall leaves it at no less than this share of the impulse, even looking into the face. */
	public static final double LEAP_PUSH_OFF = 0.35D;
	/** A haul that brings the body within this many blocks of its anchor and onto a face it can hold becomes a cling. */
	public static final double ARRIVAL_CLING_DISTANCE = 2.5D;
	/** Ticks after a line lets go (arrived or snapped) in which a still-held key may yet cling to the wall it drifts into. */
	public static final int LAND_GRACE_TICKS = 10;

	private static final List<Direction> CLING_FACES = Arrays.stream(Direction.values())
			.filter(face -> face != Direction.UP).toList();

	private MoveRules() {
	}

	/**
	 * The rush's velocity: along the walking input when there is one, else along the look laid flat, at
	 * {@code impulse}, lifted by {@link #RUSH_LIFT}. Looking straight up or down with no input, it only lifts.
	 */
	public static Vec3 rushVelocity(Vec3 moveInput, Vec3 look, double impulse) {
		Vec3 flat = flat(moveInput);
		if (flat.lengthSqr() < MIN_INPUT * MIN_INPUT) flat = flat(look);
		if (flat.lengthSqr() < MIN_INPUT * MIN_INPUT) return new Vec3(0.0D, RUSH_LIFT, 0.0D);
		Vec3 along = flat.normalize().scale(impulse);
		return new Vec3(along.x, RUSH_LIFT, along.z);
	}

	/**
	 * The leap off a clung face: along the whole look at {@code impulse}, with at least {@link #LEAP_PUSH_OFF} of the
	 * impulse out of the face, so a look into the wall still leaves it. {@code faceNormal} points out of the block.
	 */
	public static Vec3 leapVelocity(Vec3 look, Vec3 faceNormal, double impulse) {
		Vec3 along = look.lengthSqr() < MIN_INPUT * MIN_INPUT ? Vec3.ZERO : look.normalize().scale(impulse);
		double out = along.dot(faceNormal);
		double least = impulse * LEAP_PUSH_OFF;
		return out >= least ? along : along.add(faceNormal.scale(least - out));
	}

	/** What a held key latches: a cling when the body touches a face that holds, else a line at an aimed face. */
	public static Latch latch(boolean touchingFace, boolean aimedSturdyFaceInReach) {
		if (touchingFace) return Latch.CLING;
		return aimedSturdyFaceInReach ? Latch.TENDON : Latch.NONE;
	}

	/**
	 * Whether the tendon takes a face (the owner's ruling of 2026-11-25): never floor the player could simply run on, an
	 * upward face no higher than {@code floorClearance} above the feet, so a held sprint on the shared key throws no
	 * line at the ground ahead. Walls, ledges above the feet and ceilings it takes. {@code faceY} is the face's height.
	 */
	public static boolean tendonTakes(Direction face, double faceY, double feetY, double floorClearance) {
		return face != Direction.UP || faceY > feetY + floorClearance;
	}

	/** With the rush only on a tap ({@code rushOnPress} false), a release before the latch delay is the rush. */
	public static boolean rushesOnRelease(boolean rushOnPress, int heldTicks, int latchDelayTicks) {
		return !rushOnPress && heldTicks < latchDelayTicks;
	}

	/** Whether a haul {@code distanceToAnchor} away has arrived near enough for a touched wall to take it. */
	public static boolean clingsOnArrival(double distanceToAnchor) {
		return distanceToAnchor <= ARRIVAL_CLING_DISTANCE;
	}

	/**
	 * The faces a body can cling to (every face but a block's top, which is standing), the one the look points into
	 * first: a wall ahead before a wall beside, a ceiling when looking up.
	 */
	public static List<Direction> clingFaces(Vec3 look) {
		return CLING_FACES.stream()
				.sorted(Comparator.comparingDouble((Direction face) -> Vec3.atLowerCornerOf(face.getNormal()).dot(look)))
				.toList();
	}

	private static Vec3 flat(Vec3 vector) {
		return vector == null ? Vec3.ZERO : new Vec3(vector.x, 0.0D, vector.z);
	}
}
