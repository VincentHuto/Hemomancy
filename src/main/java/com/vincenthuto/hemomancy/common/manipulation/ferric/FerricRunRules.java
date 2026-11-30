package com.vincenthuto.hemomancy.common.manipulation.ferric;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The Magnetism family's heavy (blood moveset, stage 3), as plain numbers: the pillar on a quick release (or the whole
 * heavy before Ferric Spikes is unlocked), and the run of blades that travels through the ground toward wherever the
 * caster looks. The run moves at a steady pace however far the aim is, climbs a block, drops two, and stops at anything
 * more. It turns onto a needled body near its head, and its bite moves nothing: on a needled body it forks the run
 * through the body's iron to the next needled bodies, one fork a needle. No Minecraft types, so it can be tested on the
 * JVM.
 */
public final class FerricRunRules {
	/** Blocks the run travels a tick. */
	public static final double SPEED = 0.45D;
	/** The most the ground may rise and fall under the run in one step before it stops. */
	public static final int MAX_CLIMB = 1, MAX_DROP = 2;
	/** How far from its caster the run may go. */
	public static final double LEASH = 16.0D;
	/** How close to the run's middle a body must stand to be impaled, and how far above or below it. */
	public static final double BITE_RADIUS = 0.9D, BITE_HEIGHT = 1.6D;
	/** Damage a pass deals before Crimson Mastery, how long its Lodestone lasts, and ticks before the same body is bitten again. */
	public static final float BITE_DAMAGE = 3.0F;
	public static final int LODESTONE_TICKS = 120, BITE_LOCKOUT = 10;
	/** Blood a pulse costs before the cost ledger: 50 mL a second. */
	public static final double BLOOD_PER_PULSE = 25.0D;
	/** How long the standing blades of an eruption last, how many rise, and how far apart. */
	public static final int ERUPTION_TICKS = 80, ERUPTION_BLADES = 3;
	public static final double ERUPTION_SPACING = 0.9D;
	/** Ticks after an eruption before a new run may start. */
	public static final int SPENT_TICKS = 30;
	/** How fast the caster walks while steering, as a share of their pace. */
	public static final double PACE = 0.7D;

	/** The run's pulse cadence; the run starts and its pulses begin at the end of the quick-release window. */
	public static final int RUN_CADENCE = 10;
	/** How often the run's grind loop (one 3 s file, 60 ticks) is played again: a little short, so it overlaps. */
	public static final int GRIND_LOOP_TICKS = 56;

	/** The pillar: one priced pulse of Sanguine Magnetism, its cooldown, and how long it stands (the R cast's). */
	public static final double PILLAR_PRICE = 385.0D;
	public static final int PILLAR_COOLDOWN_TICKS = 140, PILLAR_TICKS = 120;
	/** How far off the pillar may be raised (before Sanguine Reach), the R cast's own reach. */
	public static final double PILLAR_RANGE = 18.0D;

	/** The head turns onto a needled hostile within this many blocks and this cone of the look (degrees), so far a tick. */
	public static final double SEEK_RADIUS = 4.0D, SEEK_CONE = 60.0D, SEEK_TURN = 20.0D;

	/** A fork: the radius round the bitten body it looks in, the most a run sends, its pace, turn, life and leash. */
	public static final double FORK_RADIUS = 6.0D;
	public static final int MAX_FORKS = 6;
	public static final double FORK_SPEED = 0.6D, FORK_TURN = 30.0D;
	public static final int FORK_LIFE = 16;
	public static final double FORK_LEASH = 10.0D;
	/** How close a fork's head must come to bite its target. */
	public static final double FORK_BITE_RADIUS = 0.9D;

	/** The accent: one blade under each needled body within this many blocks of the head, at most this many. */
	public static final double ACCENT_RADIUS = 6.0D;
	public static final int ACCENT_MAX = 3;

	/** The fork's look: it dives, crawls, bites and sinks, in ticks; its blades are drawn at this scale of the run's. */
	public static final int FORK_DIVE_TICKS = 3, FORK_BITE_TICKS = 5, FORK_SINK_TICKS = 6;
	public static final double FORK_SCALE = 0.55D;

	/** A body near a bitten one, as the fork rule weighs it. */
	public record Candidate(int id, double distance, boolean needled, boolean harmable, boolean taken) {
	}

	private FerricRunRules() {
	}

	/**
	 * Where the forks go when the run's main head bites a body carrying {@code needles}: the ids of other needled bodies
	 * the caster may harm within {@link #FORK_RADIUS} that no fork of this run has taken, nearest first, one a needle,
	 * and no more than the run has left of {@link #MAX_FORKS}. A body that already forked this run sends none.
	 */
	public static List<Integer> forkTargets(int bittenId, int needles, boolean alreadyForked, int forksLaunched,
			List<Candidate> candidates) {
		int room = Math.min(Math.max(0, needles), Math.max(0, MAX_FORKS - forksLaunched));
		if (alreadyForked || room <= 0) return List.of();
		List<Candidate> eligible = new ArrayList<>();
		for (Candidate candidate : candidates) {
			if (candidate.id() == bittenId || !candidate.needled() || !candidate.harmable() || candidate.taken()
					|| candidate.distance() > FORK_RADIUS) continue;
			eligible.add(candidate);
		}
		eligible.sort(Comparator.comparingDouble(Candidate::distance));
		List<Integer> chosen = new ArrayList<>();
		for (int i = 0; i < eligible.size() && chosen.size() < room; i++) chosen.add(eligible.get(i).id());
		return chosen;
	}

	/** The needles left in a bitten body that sent {@code forks}: one spent a fork launched, the rest stay. */
	public static int needlesAfterForks(int needles, int forks) {
		return Math.max(0, Math.max(0, needles) - Math.max(0, forks));
	}

	/** Whether a fork sinks: its target too far from it, its life run out, its target dead or no longer harmable. */
	public static boolean forkSinks(double distanceToTarget, int age, boolean targetAlive, boolean harmable) {
		return distanceToTarget > FORK_LEASH || age >= FORK_LIFE || !targetAlive || !harmable;
	}

	/** Whether a fork's head is close enough to its target to bite. */
	public static boolean forkBites(double distanceToTarget, double targetWidth) {
		return distanceToTarget <= FORK_BITE_RADIUS + Math.max(0.0D, targetWidth) * 0.5D;
	}

	/** Whether the main head turns onto a needled body {@code distance} from it, {@code degreesOffLook} off the look. */
	public static boolean seeks(double distance, double degreesOffLook) {
		return distance <= SEEK_RADIUS && degreesOffLook <= SEEK_CONE;
	}

	/**
	 * A heading on the ground plane ({@code hx}, {@code hz}) turned toward ({@code dx}, {@code dz}) by at most
	 * {@code maxDegrees}. Returns a unit {@code {x, z}}; a zero heading takes the target's direction at once.
	 */
	public static double[] turn(double hx, double hz, double dx, double dz, double maxDegrees) {
		double targetLength = Math.hypot(dx, dz);
		double headingLength = Math.hypot(hx, hz);
		if (targetLength < 1.0E-9D) return headingLength < 1.0E-9D ? new double[] {0.0D, 0.0D} : new double[] {hx / headingLength, hz / headingLength};
		if (headingLength < 1.0E-9D) return new double[] {dx / targetLength, dz / targetLength};
		double from = Math.atan2(hz, hx);
		double to = Math.atan2(dz, dx);
		double delta = Math.IEEEremainder(to - from, Math.PI * 2.0D);
		double max = Math.toRadians(Math.max(0.0D, maxDegrees));
		double angle = from + Math.max(-max, Math.min(max, delta));
		return new double[] {Math.cos(angle), Math.sin(angle)};
	}

	/** One stride of {@code speed} along a unit heading from ({@code x}, {@code z}). */
	public static double[] step(double x, double z, double[] heading, double speed) {
		return new double[] {x + heading[0] * speed, z + heading[1] * speed};
	}

	/** Whether the run's pulse is due on its {@code heldTicks}-th tick: from the quick-release window, each cadence. */
	public static boolean runPulseDue(int heldTicks, int quickReleaseTicks) {
		return heldTicks >= quickReleaseTicks && (heldTicks - quickReleaseTicks) % RUN_CADENCE == 0;
	}

	/**
	 * One tick of travel on the ground plane from ({@code x}, {@code z}) toward ({@code toX}, {@code toZ}): a full
	 * stride while the aim is further off than one, else onto the aim. Returns {@code {x, z}}.
	 */
	public static double[] stride(double x, double z, double toX, double toZ) {
		double dx = toX - x, dz = toZ - z;
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance <= SPEED) return new double[] {toX, toZ};
		return new double[] {x + dx / distance * SPEED, z + dz / distance * SPEED};
	}

	/** Whether the run may follow ground that changes by {@code rise} blocks in one stride (negative for a drop). */
	public static boolean follows(int rise) {
		return rise <= MAX_CLIMB && rise >= -MAX_DROP;
	}

	/** Whether a point {@code distance} from the caster is still on the run's leash. */
	public static boolean leashed(double distance) {
		return distance <= LEASH;
	}

	/** How far to either side of the run's middle blade {@code index} of an eruption stands. */
	public static double bladeOffset(int index) {
		return (index - (ERUPTION_BLADES - 1) / 2.0D) * ERUPTION_SPACING;
	}
}
