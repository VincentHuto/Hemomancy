package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The signal run's numbers and geometry (blood moveset, stage 3: Saltatory Conduction, Ductilis's school movement),
 * using only Minecraft's plain vector and box types. The press finds a node, a charged body near the look, and rides a
 * leg to it: a shallow arc from the caster's chest to the node's, then an overrun straight on past it. The caster is
 * carried along it a step at a time, never teleported, meets the node, and runs on. A press inside the chain window of
 * a contact rides the next leg from wherever the caster is; three nodes at most.
 */
public final class SaltatoryRules {
	/** How far a node may be, before Sanguine Reach, and how close to the look (a cosine). */
	public static final double NODE_RANGE = 12.0D, NODE_DOT = 0.94D;
	/** The arc's rise at its midpoint as a share of the leg, and its cap in blocks. */
	public static final double ARC_RISE = 0.15D, ARC_RISE_CAP = 1.5D;
	/** How far the run carries on past the node. */
	public static final double OVERRUN = 2.5D;
	/** The run's speed in blocks a tick, and the longest single step the body may ever be given. */
	public static final double SPEED = 1.4D, MAX_STEP = 1.5D;
	/** The swept check's spacing along the leg. */
	public static final double SWEEP_STEP = 0.5D;
	/** The caster's box within this of the node's box is contact. */
	public static final double CONTACT_GAP = 0.8D;
	/** The knock a met body takes along the run, and the share of the run's speed the caster keeps when let go. */
	public static final double SHOVE = 0.4D, RELEASE_SHARE = 0.45D;
	/** A leg that has made no contact by this many ticks lets go, unstruck. */
	public static final int LEG_LIMIT_TICKS = 14;
	/** A press within this many ticks of a contact rides the next leg; nodes in one chain. */
	public static final int CHAIN_WINDOW_TICKS = 12, MAX_NODES = 3;
	/** The first leg's price and every later leg's, before the cost ledger. */
	public static final double FIRST_LEG_ML = 30.0D, LATER_LEG_ML = 15.0D;
	/** Each leg is one pulse of a Sculpting that would cost this a second: its Temper band. */
	public static final double BAND_ML_PER_SECOND = 60.0D;
	/** The contact hit's damage before Crimson Mastery. */
	public static final double CONTACT_DAMAGE = 2.0D;
	/** How long the contact leaves the node Disrupted. */
	public static final int DISRUPTED_TICKS = 10;
	/** The cooldown that starts when a chain ends, shared with the R cast. */
	public static final int COOLDOWN_TICKS = 30;
	/** A caster this far off where the leg has them is corrected (their motion sent) even while their client guesses. */
	public static final double CORRECTION = 1.0D;

	private SaltatoryRules() {
	}

	// ── Who may run ──

	/** Whether the caster may run at all: not riding, asleep, gliding on an elytra, or travelling a nerve network. */
	public static boolean mayRun(boolean passenger, boolean sleeping, boolean fallFlying, boolean travelling) {
		return !passenger && !sleeping && !fallFlying && !travelling;
	}

	// ── The node ──

	/** A body the press might ride to, as read: its id, its chest, whether it carries charge, and whether it is seen. */
	public record Body(int id, Vec3 chest, boolean charged, boolean seen) {
	}

	/**
	 * The node for a press from {@code eye} looking along {@code look}: a charged, seen body within {@code range} and the
	 * cone, not already passed in this chain; the best aligned, a tie to the nearer.
	 */
	public static Optional<Body> node(Vec3 eye, Vec3 look, double range, List<Body> bodies, Set<Integer> passed) {
		Vec3 axis = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
		return bodies.stream()
				.filter(body -> body.charged() && body.seen() && !passed.contains(body.id()))
				.filter(body -> {
					double distance = body.chest().distanceTo(eye);
					return distance > 1.0E-4D && distance <= range && dot(axis, eye, body.chest()) >= NODE_DOT;
				})
				.max(Comparator.comparingDouble((Body body) -> round(dot(axis, eye, body.chest())))
						.thenComparing(Comparator.comparingDouble((Body body) -> body.chest().distanceToSqr(eye)).reversed())
						.thenComparing(Comparator.comparingInt(Body::id).reversed()));
	}

	private static double dot(Vec3 axis, Vec3 eye, Vec3 chest) {
		return axis.dot(chest.subtract(eye).normalize());
	}

	/** Dots compared to a thousandth, so two bodies the eye cannot tell apart go to the nearer. */
	private static double round(double dot) {
		return Math.round(dot * 1000.0D) / 1000.0D;
	}

	// ── The leg ──

	/**
	 * One leg: from {@code start} (the caster's chest) along a shallow arc to {@code node} (the node's chest), then
	 * {@code overrun} blocks straight on along {@code along}. Positions are measured by {@code s}, the distance along the
	 * chord to the node and then along the overrun.
	 */
	public record Leg(Vec3 start, Vec3 node, double rise, double chord, Vec3 along, double overrun) {
		/** The point the leg reaches at {@code s}. */
		public Vec3 at(double s) {
			if (chord < 1.0E-6D) return node.add(along.scale(Math.max(0.0D, Math.min(overrun, s))));
			if (s <= chord) {
				double t = Math.max(0.0D, s / chord);
				return start.lerp(node, t).add(0.0D, rise * 4.0D * t * (1.0D - t), 0.0D);
			}
			return node.add(along.scale(Math.min(overrun, s - chord)));
		}

		/** The whole leg's length in {@code s}: the chord and the overrun. */
		public double length() {
			return chord + overrun;
		}

		/** Where the overrun ends. */
		public Vec3 end() {
			return at(length());
		}

		/** The same leg with its overrun cut to {@code overrun} (a wall in the way). */
		public Leg cut(double overrun) {
			return new Leg(start, node, rise, chord, along, Math.max(0.0D, Math.min(this.overrun, overrun)));
		}

		/** The same leg re-aimed at {@code node}, a moving body's chest now, from the same start. */
		public Leg toward(Vec3 node, boolean airborne) {
			return leg(start, node, airborne).cut(overrun);
		}
	}

	/** A leg from {@code start} to {@code node}: its arc's rise, and its overrun flattened unless the node is airborne. */
	public static Leg leg(Vec3 start, Vec3 node, boolean airborne) {
		Vec3 chordVector = node.subtract(start);
		double chord = chordVector.length();
		double rise = Math.min(ARC_RISE_CAP, ARC_RISE * chord);
		Vec3 along = airborne ? chordVector : new Vec3(chordVector.x, 0.0D, chordVector.z);
		if (along.lengthSqr() < 1.0E-8D) along = chordVector.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : chordVector;
		return new Leg(start, node, rise, chord, along.normalize(), OVERRUN);
	}

	/** The positions along the leg from {@code from} to {@code to} (in {@code s}), every {@link #SWEEP_STEP}, both ends kept. */
	public static List<Vec3> sweep(Leg leg, double from, double to) {
		List<Vec3> points = new ArrayList<>();
		double end = Math.max(from, to);
		for (double s = from; s < end; s += SWEEP_STEP) points.add(leg.at(s));
		points.add(leg.at(end));
		return points;
	}

	/** The {@code s} one tick on from {@code s}: a step of {@link #SPEED} along the leg's own curve. */
	public static double advance(Leg leg, double s) {
		if (s >= leg.chord() || leg.chord() < 1.0E-6D) return s + SPEED;
		double t = s / leg.chord();
		// The arc climbs as it runs, so the chord gives way by the slope there to keep the body's pace at SPEED.
		double slope = leg.rise() * 4.0D * (1.0D - 2.0D * t) / leg.chord();
		return s + SPEED / Math.sqrt(1.0D + slope * slope);
	}

	/** The velocity that carries a chest at {@code at} toward {@code target} this tick, never a step over {@link #MAX_STEP}. */
	public static Vec3 step(Vec3 at, Vec3 target) {
		Vec3 delta = target.subtract(at);
		double length = delta.length();
		return length <= MAX_STEP ? delta : delta.scale(MAX_STEP / length);
	}

	/** The gap between two boxes: 0 when they touch or overlap. */
	public static double gap(AABB a, AABB b) {
		double dx = Math.max(0.0D, Math.max(a.minX - b.maxX, b.minX - a.maxX));
		double dy = Math.max(0.0D, Math.max(a.minY - b.maxY, b.minY - a.maxY));
		double dz = Math.max(0.0D, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/**
	 * Whether the run has met its node: the boxes within {@link #CONTACT_GAP}, or the leg run past the node's point with
	 * the body still on it ({@code lag}, its distance from where the leg has it, no more than a step and the gap). A body
	 * held back by a wall never meets its node by the leg's count alone.
	 */
	public static boolean contact(double gap, Leg leg, double s, double lag) {
		return gap <= CONTACT_GAP || (s >= leg.chord() && lag <= MAX_STEP + CONTACT_GAP);
	}

	/** The knock the met body takes, along the run. */
	public static Vec3 shove(Vec3 along) {
		return along.lengthSqr() < 1.0E-8D ? Vec3.ZERO : along.normalize().scale(SHOVE);
	}

	/** The motion the caster keeps when let go at the leg's end, along the run. */
	public static Vec3 release(Vec3 along) {
		return along.lengthSqr() < 1.0E-8D ? Vec3.ZERO : along.normalize().scale(SPEED * RELEASE_SHARE);
	}

	/** Whether a leg with no contact after {@code ticks} ticks lets go. */
	public static boolean legSpent(int ticks) {
		return ticks >= LEG_LIMIT_TICKS;
	}

	/** The contact's damage after Crimson Mastery, softer by a dry pulse's {@code work} share. */
	public static float damage(double mastery, double work) {
		return (float) (CONTACT_DAMAGE * mastery * Math.max(0.0D, Math.min(1.0D, work)));
	}

	// ── The chain and its price ──

	/** A leg's price: the first of a chain, or a later one. */
	public static double price(int legsBefore) {
		return legsBefore <= 0 ? FIRST_LEG_ML : LATER_LEG_ML;
	}

	/** The cadence a leg's price is read at, so every leg burns the {@link #BAND_ML_PER_SECOND} band's Temper. */
	public static int cadence(double price) {
		return Math.max(1, (int) Math.round(price * 20.0D / BAND_ML_PER_SECOND));
	}

	/** Whether a chain with {@code legs} ridden, its window opened at {@code openedAt}, takes another leg at {@code now}. */
	public static boolean chains(int legs, long openedAt, long now) {
		return legs > 0 && legs < MAX_NODES && openedAt >= 0L && now - openedAt <= CHAIN_WINDOW_TICKS;
	}
}
