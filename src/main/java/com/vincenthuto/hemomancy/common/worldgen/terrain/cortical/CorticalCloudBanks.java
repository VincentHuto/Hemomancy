package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Where the Cortical Storm's cloud banks hang (design 2026-12-08, revision 2): separate, torn banks of very different
 * sizes inside a Vagrant Mind's archipelago, with open End sky between them. A ragged collar around the brain, banks
 * under and around the rims of some islands, thin wisps along some cables, and free banks drifting slowly around the
 * axis above and below the rings.
 *
 * <p>Minecraft-free and deterministic like {@link CorticalArchipelagoPlan}: every client plans the same banks from the
 * nodes and cables the server sends with the anchor. Positions are absolute; a free bank's centre moves with the game
 * time and is read through {@link #centre}.
 */
public final class CorticalCloudBanks {
	/** An island or hub of the archipelago: centre, radius, and how far the island hangs below its centre. */
	public record Node(int x, int y, int z, int radius, int depth, boolean hub) {
	}

	/** A nerve cable between two nodes, by index. */
	public record Cable(int from, int to) {
	}

	public enum Kind {
		/** Around the brain, at differing heights and distances. */
		COLLAR,
		/** Under and around an island's rim. */
		RIM,
		/** Thin, along a nerve cable. */
		WISP,
		/** Drifting slowly around the axis. */
		FREE
	}

	/**
	 * One bank: its centre (for a free bank, where it stands at orbit phase 0), its three radii (x and z before its yaw
	 * turns it about the vertical), its yaw, a seed for its noise, and for a free bank its orbit around the axis.
	 */
	public record Bank(Kind kind, double x, double y, double z, double rx, double ry, double rz, double yaw, long seed,
			double orbitRadius, double orbitPhase, int orbitTicks) {
		public double largest() {
			return Math.max(rx, Math.max(ry, rz));
		}
	}

	/** Sizes: the largest radius of any bank is within these; no radius is thinner than {@link #MIN_THICKNESS}. */
	public static final double MIN_RADIUS = 12.0D, MAX_RADIUS = 90.0D, MIN_THICKNESS = 3.0D;
	/** How many banks an archipelago holds, and how many the client draws at most. */
	public static final int MIN_BANKS = 80, MAX_BANKS = 130, DRAW_CAP = 40;
	/** The brain, as an ellipsoid round the Mind's centre: horizontal and vertical radii. */
	public static final double BRAIN_RADIUS = 100.0D, BRAIN_HALF_HEIGHT = 90.0D;
	/** How far a lightning hop reaches from bank to bank. */
	public static final double HOP_RANGE = 170.0D;

	private static final double TWO_PI = Math.PI * 2.0D;

	private CorticalCloudBanks() {
	}

	/** The planned islands and hubs as the banks read them, each with the depth its island hangs below its centre. */
	public static List<Node> nodesOf(List<CorticalArchipelagoPlan.Node> planned) {
		List<Node> nodes = new ArrayList<>(planned.size());
		for (CorticalArchipelagoPlan.Node node : planned) {
			boolean hub = node.kind() == CorticalArchipelagoPlan.Kind.HUB;
			nodes.add(new Node(node.x(), node.y(), node.z(), node.radius(),
					hub ? node.radius() + 2 : CorticalIslandShape.maxDepth(node), hub));
		}
		return nodes;
	}

	/** Plans the banks of one archipelago. */
	public static List<Bank> plan(int mindX, int mindY, int mindZ, List<Node> nodes, List<Cable> cables) {
		Random random = new Random(mindX * 341873128712L ^ mindZ * 132897987541L ^ mindY * 0x9E3779B97F4A7C15L ^ 0xC10D5L);
		List<Bank> collar = collar(random, mindX, mindY, mindZ, nodes);
		List<Bank> rims = rims(random, mindX, mindY, mindZ, nodes);
		List<Bank> wisps = wisps(random, mindX, mindY, mindZ, nodes, cables);
		List<Bank> banks = new ArrayList<>();
		banks.addAll(collar);
		banks.addAll(rims);
		// Wisps and free banks give way first when an archipelago is crowded.
		int room = MAX_BANKS - banks.size() - 10;
		for (int i = 0; i < wisps.size() && i < Math.max(0, room); i++) {
			banks.add(wisps.get(i));
		}
		int free = Math.max(10, MIN_BANKS - banks.size());
		free = Math.min(free, MAX_BANKS - banks.size());
		banks.addAll(free(random, mindX, mindY, mindZ, nodes, free));
		while (banks.size() > MAX_BANKS) {
			banks.remove(banks.size() - 1);
		}
		return List.copyOf(banks);
	}

	/** A bank's centre at a game time: a free bank moves round the axis; the rest stay where they were planned. */
	public static double[] centre(Bank bank, double mindX, double mindZ, long gameTime, float partialTick) {
		if (bank.kind() != Kind.FREE || bank.orbitTicks() <= 0) {
			return new double[] { bank.x(), bank.y(), bank.z() };
		}
		double turn = (Math.floorMod(gameTime, (long) bank.orbitTicks()) + (double) partialTick) / bank.orbitTicks();
		double angle = bank.orbitPhase() + turn * TWO_PI;
		return new double[] { mindX + Math.cos(angle) * bank.orbitRadius(), bank.y(),
				mindZ + Math.sin(angle) * bank.orbitRadius() };
	}

	/** Whether a point lies inside an island (by its planned footprint and depth) or the brain. */
	public static boolean insideTerrain(double x, double y, double z, int mindX, int mindY, int mindZ, List<Node> nodes) {
		double bx = (x - mindX) / BRAIN_RADIUS;
		double by = (y - mindY) / BRAIN_HALF_HEIGHT;
		double bz = (z - mindZ) / BRAIN_RADIUS;
		if (bx * bx + by * by + bz * bz < 1.0D) {
			return true;
		}
		for (Node node : nodes) {
			double dx = x - node.x();
			double dz = z - node.z();
			double reach = node.radius() * 1.25D + 1.0D;
			if (dx * dx + dz * dz < reach * reach && y <= node.y() + 3 && y >= node.y() - node.depth()) {
				return true;
			}
		}
		return false;
	}

	/**
	 * How far a point lies inside a bank, by the bank's own shape: 0 at its centre, 1 at its bound. A bank placed at
	 * {@code centre} (see {@link #centre}).
	 */
	public static double reach(Bank bank, double[] centre, double x, double y, double z) {
		double dx = x - centre[0];
		double dy = y - centre[1];
		double dz = z - centre[2];
		double cos = Math.cos(bank.yaw());
		double sin = Math.sin(bank.yaw());
		double along = (dx * cos + dz * sin) / bank.rx();
		double across = (-dx * sin + dz * cos) / bank.rz();
		double up = dy / bank.ry();
		return Math.sqrt(along * along + across * across + up * up);
	}

	/** The index of the bank whose bound is nearest a point, or -1 with none. */
	public static int nearest(List<Bank> banks, List<double[]> centres, double x, double y, double z) {
		int best = -1;
		double bestGap = Double.MAX_VALUE;
		for (int i = 0; i < banks.size(); i++) {
			double[] c = centres.get(i);
			double gap = Math.sqrt(square(c[0] - x) + square(c[1] - y) + square(c[2] - z)) - banks.get(i).largest() * 0.6D;
			if (gap < bestGap) {
				bestGap = gap;
				best = i;
			}
		}
		return best;
	}

	/**
	 * The bank a strike from a node goes into: the nearest whose centre stands above the node, by a gap that also
	 * favours height; a bank level with or below the node only when none above is within {@link #HOP_RANGE}.
	 */
	public static int strikeTarget(List<Bank> banks, List<double[]> centres, double x, double y, double z) {
		int best = -1;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < banks.size(); i++) {
			double[] c = centres.get(i);
			double rise = c[1] - y;
			double gap = Math.sqrt(square(c[0] - x) + square(rise) + square(c[2] - z)) - banks.get(i).largest() * 0.6D;
			double score = gap - Math.min(rise, 60.0D) * 0.5D + (rise < 8.0D ? HOP_RANGE : 0.0D);
			if (score < bestScore) {
				bestScore = score;
				best = i;
			}
		}
		return best;
	}

	/**
	 * Up to {@code count} banks a flash hops to from bank {@code from}: the nearest others within {@link #HOP_RANGE}
	 * of it, one or two picked by the seed. Never the bank itself.
	 */
	public static List<Integer> hops(List<Bank> banks, List<double[]> centres, int from, int count, long seed) {
		List<Integer> candidates = new ArrayList<>();
		double[] origin = centres.get(from);
		for (int i = 0; i < banks.size(); i++) {
			if (i == from) continue;
			double[] c = centres.get(i);
			double gap = Math.sqrt(square(c[0] - origin[0]) + square(c[1] - origin[1]) + square(c[2] - origin[2]));
			if (gap <= HOP_RANGE) candidates.add(i);
		}
		candidates.sort(Comparator.comparingDouble(i -> {
			double[] c = centres.get(i);
			return square(c[0] - origin[0]) + square(c[1] - origin[1]) + square(c[2] - origin[2]);
		}));
		List<Integer> picked = new ArrayList<>();
		Random random = new Random(seed);
		int last = from;
		for (int n = 0; n < count && !candidates.isEmpty(); n++) {
			int choice = candidates.remove(Math.min(candidates.size() - 1, random.nextInt(Math.min(3, candidates.size()))));
			if (choice == last) continue;
			picked.add(choice);
			last = choice;
		}
		return picked;
	}

	/** A point inside a bank, {@code depth} (0 centre to 1 bound) of the way from its centre toward a target. */
	public static double[] pointToward(Bank bank, double[] centre, double towardX, double towardY, double towardZ,
			double depth) {
		double dx = towardX - centre[0];
		double dy = towardY - centre[1];
		double dz = towardZ - centre[2];
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 1.0E-6D) {
			return centre.clone();
		}
		double scale = Math.min(length, Math.min(bank.rx(), Math.min(bank.ry() * 1.4D, bank.rz())) * depth) / length;
		return new double[] { centre[0] + dx * scale, centre[1] + dy * scale, centre[2] + dz * scale };
	}

	// ---- planning ----

	private static List<Bank> collar(Random random, int mindX, int mindY, int mindZ, List<Node> nodes) {
		List<Bank> banks = new ArrayList<>();
		int clumps = 5 + random.nextInt(3);
		int bigOnes = 1 + random.nextInt(2);
		double start = random.nextDouble() * TWO_PI;
		for (int clump = 0; clump < clumps; clump++) {
			// Clumps at uneven angles, so the collar has gaps and is never a ring.
			double clumpAngle = start + clump * TWO_PI / clumps + (random.nextDouble() - 0.5D) * 0.9D;
			// A clump is a mass of overlapping banks, not a few separate puffs.
			int size = 5 + random.nextInt(5);
			double clumpHeight = (random.nextDouble() - 0.4D) * 110.0D;
			for (int i = 0; i < size; i++) {
				boolean big = bigOnes > 0 && i == 0 && random.nextFloat() < 0.6F;
				if (big) bigOnes--;
				double width = big ? 70.0D + random.nextDouble() * 20.0D : 26.0D + random.nextDouble() * 36.0D;
				double angle = clumpAngle + random.nextGaussian() * 0.14D;
				double distance = BRAIN_RADIUS + 12.0D + width * 0.35D + random.nextDouble() * 45.0D;
				double y = mindY + clumpHeight + random.nextGaussian() * 16.0D;
				add(banks, Kind.COLLAR, mindX + Math.cos(angle) * distance, y, mindZ + Math.sin(angle) * distance, width,
						flatness(random), random, mindX, mindY, mindZ, nodes);
			}
		}
		return banks;
	}

	private static List<Bank> rims(Random random, int mindX, int mindY, int mindZ, List<Node> nodes) {
		List<Bank> banks = new ArrayList<>();
		for (Node node : nodes) {
			if (node.hub() || random.nextFloat() > 0.5F) continue;
			// Some islands are wreathed in a mass of cloud; the rest stand in open air.
			int count = 2 + random.nextInt(4);
			double massAngle = random.nextDouble() * TWO_PI;
			for (int i = 0; i < count; i++) {
				double width = clamp(node.radius() * (1.1D + random.nextDouble() * 1.4D), 14.0D, 60.0D);
				double angle = massAngle + random.nextGaussian() * 0.7D;
				double x;
				double y;
				double z;
				if (random.nextBoolean()) {
					// Beside the rim, a little below the island's top.
					double out = node.radius() * 1.3D + width * (0.3D + random.nextDouble() * 0.4D);
					x = node.x() + Math.cos(angle) * out;
					z = node.z() + Math.sin(angle) * out;
					y = node.y() - node.depth() * (0.1D + random.nextDouble() * 0.35D);
				} else {
					// Under the island, hanging off its root.
					double off = node.radius() * random.nextDouble() * 0.6D;
					x = node.x() + Math.cos(angle) * off;
					z = node.z() + Math.sin(angle) * off;
					y = node.y() - node.depth() - width * 0.25D - random.nextDouble() * 10.0D;
				}
				add(banks, Kind.RIM, x, y, z, width, flatness(random), random, mindX, mindY, mindZ, nodes);
			}
		}
		return banks;
	}

	private static List<Bank> wisps(Random random, int mindX, int mindY, int mindZ, List<Node> nodes, List<Cable> cables) {
		List<Bank> banks = new ArrayList<>();
		for (Cable cable : cables) {
			if (cable.from() < 0 || cable.to() < 0 || cable.from() >= nodes.size() || cable.to() >= nodes.size()) continue;
			if (random.nextFloat() > 0.3F) continue;
			Node a = nodes.get(cable.from());
			Node b = nodes.get(cable.to());
			double dx = b.x() - a.x();
			double dy = b.y() - a.y();
			double dz = b.z() - a.z();
			double length = Math.sqrt(dx * dx + dz * dz);
			if (length < 30.0D) continue;
			double yaw = Math.atan2(dz, dx);
			int count = 2 + random.nextInt(2);
			for (int i = 0; i < count; i++) {
				double t = 0.2D + random.nextDouble() * 0.6D;
				double sag = 0.12D * length * Math.sin(Math.PI * t);
				double along = 14.0D + random.nextDouble() * 16.0D;
				double x = a.x() + dx * t;
				double y = a.y() + dy * t - sag + random.nextGaussian() * 3.0D;
				double z = a.z() + dz * t;
				if (insideTerrain(x, y, z, mindX, mindY, mindZ, nodes)) continue;
				banks.add(new Bank(Kind.WISP, x, y, z, along, 4.0D + random.nextDouble() * 3.0D,
						5.0D + random.nextDouble() * 4.0D, yaw + random.nextGaussian() * 0.15D, random.nextLong(), 0.0D,
						0.0D, 0));
			}
		}
		return banks;
	}

	private static List<Bank> free(Random random, int mindX, int mindY, int mindZ, List<Node> nodes, int count) {
		List<Bank> banks = new ArrayList<>();
		int attempts = 0;
		while (banks.size() < count && attempts++ < count * 20) {
			double width = 20.0D + random.nextDouble() * 60.0D;
			double orbit = 130.0D + random.nextDouble() * 210.0D;
			double phase = banks.isEmpty() || random.nextFloat() < 0.4F ? random.nextDouble() * TWO_PI
					: banks.get(banks.size() - 1).orbitPhase() + random.nextGaussian() * 0.12D;
			// Above the rings or below them, rarely between.
			double roll = random.nextDouble();
			double y = roll < 0.45D ? mindY + 70.0D + random.nextDouble() * 70.0D
					: roll < 0.85D ? mindY - 70.0D - random.nextDouble() * 50.0D
							: mindY + (random.nextDouble() - 0.5D) * 40.0D;
			double x = mindX + Math.cos(phase) * orbit;
			double z = mindZ + Math.sin(phase) * orbit;
			if (insideTerrain(x, y, z, mindX, mindY, mindZ, nodes)) continue;
			double flat = flatness(random);
			int ticks = 7200 + random.nextInt(9600);
			banks.add(new Bank(Kind.FREE, x, y, z, width, Math.max(MIN_THICKNESS, width * flat),
					width * (0.6D + random.nextDouble() * 0.5D), random.nextDouble() * Math.PI, random.nextLong(), orbit,
					phase, ticks));
		}
		return banks;
	}

	/** A bank somewhat wider than tall, pushed clear of any terrain it was planned inside. */
	private static void add(List<Bank> banks, Kind kind, double x, double y, double z, double width, double flat,
			Random random, int mindX, int mindY, int mindZ, List<Node> nodes) {
		width = clamp(width, MIN_RADIUS, MAX_RADIUS);
		for (int push = 0; push < 8 && insideTerrain(x, y, z, mindX, mindY, mindZ, nodes); push++) {
			y -= 12.0D;
		}
		if (insideTerrain(x, y, z, mindX, mindY, mindZ, nodes)) return;
		double ry = Math.max(MIN_THICKNESS, width * flat);
		double rz = clamp(width * (0.55D + random.nextDouble() * 0.5D), MIN_THICKNESS, MAX_RADIUS);
		banks.add(new Bank(kind, x, y, z, width, ry, rz, random.nextDouble() * Math.PI, random.nextLong(), 0.0D, 0.0D, 0));
	}

	/** Height over width: mostly 0.3 to 0.6, now and then a taller head. */
	private static double flatness(Random random) {
		return random.nextFloat() < 0.15F ? 0.6D + random.nextDouble() * 0.3D : 0.3D + random.nextDouble() * 0.3D;
	}

	private static double clamp(double value, double min, double max) {
		return Math.max(min, Math.min(max, value));
	}

	private static double square(double value) {
		return value * value;
	}
}
