package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import com.vincenthuto.hemomancy.client.screen.skilltree.util.ConcentricTreeGeometry;
import net.minecraft.resources.ResourceLocation;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Radial layout shared by the Harbinger Rites and Crafting maps.
 *
 * <p>Distance from the hub is the unlock degree, direction is the family. Each layer (D0-4 surface,
 * D5-8 deep) divides the circle, minus a gap at north reserved for degree labels, between the
 * families it shows; a family's sector is proportional to the arc its widest degree cell needs.
 * Nodes in a cell are spaced by chord length, and a cell too wide for its sector splits into two
 * staggered rows either side of the ring. Positions depend only on the entries passed in, never on
 * their visibility, so callers pass the full definition set and hidden nodes keep their slots.
 */
public final class RecipeMapLayout {
	public static final String MISC_FAMILY = "Miscellaneous";
	public static final int NODE_SIZE = 28;
	/** Centre-to-centre chord between neighbours: the 38 px minimum plus room for integer rounding. */
	static final int SLOT_SPACING = NODE_SIZE + 12;
	static final int STAGGER_OFFSET = 12;
	static final double STAGGER_THRESHOLD = 1.0;
	static final double LABEL_GAP_RADIANS = Math.toRadians(14.0);
	static final int LABEL_MARGIN = 100;
	/**
	 * Surface rings (Degrees 0 to 4) are packed close around the hub: the early rings hold only a handful of rites and
	 * crafts, and each ring seats its own nodes near their family's direction (owner, 2026-11-28: the map was far too
	 * spread out at the low degrees). Rings step a node and a gap apart, so neighbours on adjacent rings never touch.
	 */
	private static final int[] SURFACE_RING_RADII = {70, 115, 160, 205, 250};
	/** Deep degrees start at the fourth radius, so D5, the busiest deep ring, gets a usable circumference. */
	private static final int DEEP_RING_OFFSET = -2;
	private static final double NORTH = -Math.PI / 2.0;

	private RecipeMapLayout() {}

	public static int ringRadius(int degree) {
		int clamped = Math.max(0, Math.min(8, degree));
		if (clamped <= SkillTreeLayerRules.SURFACE_MAX_DEGREE) return SURFACE_RING_RADII[clamped];
		return ConcentricTreeGeometry.radiusForDegree(clamped + DEEP_RING_OFFSET);
	}

	public static int outerRingRadius(SkillTreeLayer layer) {
		return ringRadius(layer == SkillTreeLayer.DEEP ? 8 : SkillTreeLayerRules.SURFACE_MAX_DEGREE);
	}

	public static Result build(List<RecipeMapEntry> sourceEntries, List<String> authoredFamilies) {
		return build(sourceEntries, authoredFamilies, Map.of());
	}

	public static Result build(List<RecipeMapEntry> sourceEntries, List<String> authoredFamilies,
			Map<RecipeMapKey, AuthoredPosition> authoredPositions) {
		return build(sourceEntries, authoredFamilies, authoredPositions, family -> 0);
	}

	/**
	 * Lays out the map with families gathered by {@code groupRank} first (lower ranks run clockwise from the
	 * north gap), then by their earliest degree, then in authored order.
	 */
	public static Result build(List<RecipeMapEntry> sourceEntries, List<String> authoredFamilies,
			Map<RecipeMapKey, AuthoredPosition> authoredPositions, Function<String, Integer> groupRank) {
		List<String> familyList = new ArrayList<>(new LinkedHashSet<>(authoredFamilies));
		if (!familyList.contains(MISC_FAMILY)) familyList.add(MISC_FAMILY);
		List<RecipeMapEntry> known = sourceEntries.stream()
				.map(entry -> familyList.contains(entry.family()) ? entry
						: new RecipeMapEntry(entry.key(), entry.displayName(), entry.description(), entry.column(), MISC_FAMILY,
								entry.order(), entry.visible(), entry.unlocked()))
				.toList();

		Map<String, Integer> earliestDegree = new HashMap<>();
		for (RecipeMapEntry entry : known) earliestDegree.merge(entry.family(), entry.column(), Math::min);
		List<String> familyOrder = familyList.stream().filter(earliestDegree::containsKey)
				.sorted(Comparator.comparingInt((String family) -> groupRank.apply(family))
						.thenComparingInt(family -> earliestDegree.get(family))
						.thenComparingInt(familyList::indexOf))
				.toList();
		List<RecipeMapEntry> entries = known.stream()
				.sorted(Comparator.comparingInt((RecipeMapEntry entry) -> familyOrder.indexOf(entry.family()))
						.thenComparingInt(RecipeMapEntry::column)
						.thenComparingInt(RecipeMapEntry::order)
						.thenComparing(entry -> entry.id().toString()))
				.toList();

		List<Sector> sectors = new ArrayList<>();
		Map<RecipeMapKey, Placement> placements = new HashMap<>();
		for (SkillTreeLayer layer : SkillTreeLayer.values()) {
			placeLayer(layer, entries, familyOrder, sectors, placements);
		}

		Map<SkillTreeLayer, Integer> rims = new EnumMap<>(SkillTreeLayer.class);
		for (SkillTreeLayer layer : SkillTreeLayer.values()) rims.put(layer, outerRingRadius(layer));
		for (RecipeMapEntry entry : entries) {
			rims.merge(SkillTreeLayerRules.layerForDegree(entry.column()), placements.get(entry.key()).radius(), Math::max);
		}
		int half = Collections.max(rims.values()) + LABEL_MARGIN;
		int contentSize = half * 2;

		Map<RecipeMapKey, NodeBounds> nodes = new LinkedHashMap<>();
		for (RecipeMapEntry entry : entries) {
			Placement placement = placements.get(entry.key());
			AuthoredPosition authored = authoredPositions.get(entry.key());
			int x = authored == null ? half + (int) Math.round(Math.cos(placement.angle()) * placement.radius())
					: clampAuthoredCoordinate(authored.x(), contentSize);
			int y = authored == null ? half + (int) Math.round(Math.sin(placement.angle()) * placement.radius())
					: clampAuthoredCoordinate(authored.y(), contentSize);
			nodes.put(entry.key(), new NodeBounds(entry, x - NODE_SIZE / 2, y - NODE_SIZE / 2, NODE_SIZE, NODE_SIZE));
		}
		return new Result(entries, Collections.unmodifiableMap(nodes), sectors, rims, half, half, contentSize, contentSize);
	}

	private static void placeLayer(SkillTreeLayer layer, List<RecipeMapEntry> entries, List<String> familyOrder,
			List<Sector> sectors, Map<RecipeMapKey, Placement> placements) {
		Map<String, Map<Integer, List<RecipeMapEntry>>> cells = new LinkedHashMap<>();
		for (String family : familyOrder) {
			for (RecipeMapEntry entry : entries) {
				if (!family.equals(entry.family()) || SkillTreeLayerRules.layerForDegree(entry.column()) != layer) continue;
				cells.computeIfAbsent(family, ignored -> new TreeMap<>())
						.computeIfAbsent(entry.column(), ignored -> new ArrayList<>()).add(entry);
			}
		}
		if (cells.isEmpty()) return;

		Map<String, Double> single = new LinkedHashMap<>();
		Map<String, Double> least = new LinkedHashMap<>();
		cells.forEach((family, byDegree) -> byDegree.forEach((degree, cell) -> {
			int radius = ringRadius(degree);
			single.merge(family, singleRowDemand(cell.size(), radius), Math::max);
			least.merge(family, leastDemand(cell.size(), radius), Math::max);
		}));
		double available = Math.PI * 2.0 - LABEL_GAP_RADIANS;
		double singleTotal = single.values().stream().mapToDouble(Double::doubleValue).sum();
		double leastTotal = least.values().stream().mapToDouble(Double::doubleValue).sum();

		double start = NORTH + LABEL_GAP_RADIANS / 2.0;
		for (String family : cells.keySet()) {
			double width;
			if (singleTotal <= available) {
				width = single.get(family) * available / singleTotal;
			} else if (leastTotal < singleTotal && leastTotal <= available) {
				double share = (available - leastTotal) / (singleTotal - leastTotal);
				width = least.get(family) + share * (single.get(family) - least.get(family));
			} else {
				width = least.get(family) * available / leastTotal;
			}
			sectors.add(new Sector(family, layer, start, start + width));
			start += width;
		}

		if (layer == SkillTreeLayer.SURFACE) {
			packRings(layer, cells, sectors, placements);
			return;
		}
		for (Sector sector : sectors) {
			if (sector.layer() != layer) continue;
			for (Map.Entry<Integer, List<RecipeMapEntry>> cellEntry : cells.get(sector.family()).entrySet()) {
				List<RecipeMapEntry> cell = cellEntry.getValue();
				cell.sort(Comparator.comparingInt(RecipeMapEntry::order).thenComparing(entry -> entry.id().toString()));
				int radius = ringRadius(cellEntry.getKey());
				int size = cell.size();
				boolean staggered = size >= 3 && singleRowDemand(size, radius) > STAGGER_THRESHOLD * sector.width();
				double step = staggered ? staggerStep(radius) : slotAngle(radius);
				for (int slot = 0; slot < size; slot++) {
					double angle = sector.midAngle() + (slot - (size - 1) / 2.0) * step;
					int rowRadius = !staggered ? radius : slot % 2 == 0 ? radius - STAGGER_OFFSET : radius + STAGGER_OFFSET;
					placements.put(cell.get(slot).key(), new Placement(angle, rowRadius));
				}
			}
		}
	}

	/**
	 * Seats each ring on its own: every family's nodes on that ring form one run centred on the family's wedge, and
	 * runs that would touch are pushed apart along the ring, keeping the families' order. A sparse inner ring keeps
	 * its few nodes close to their family instead of reserving room sized for the busiest ring.
	 */
	private static void packRings(SkillTreeLayer layer, Map<String, Map<Integer, List<RecipeMapEntry>>> cells,
			List<Sector> sectors, Map<RecipeMapKey, Placement> placements) {
		Map<Integer, List<Run>> rings = new TreeMap<>();
		for (Sector sector : sectors) {
			if (sector.layer() != layer) continue;
			for (Map.Entry<Integer, List<RecipeMapEntry>> cellEntry : cells.get(sector.family()).entrySet()) {
				List<RecipeMapEntry> cell = cellEntry.getValue();
				cell.sort(Comparator.comparingInt(RecipeMapEntry::order).thenComparing(entry -> entry.id().toString()));
				rings.computeIfAbsent(cellEntry.getKey(), ignored -> new ArrayList<>())
						.add(new Run(cell, sector.midAngle()));
			}
		}
		double low = NORTH + LABEL_GAP_RADIANS / 2.0;
		double high = NORTH + Math.PI * 2.0 - LABEL_GAP_RADIANS / 2.0;
		for (Map.Entry<Integer, List<Run>> ring : rings.entrySet()) {
			int radius = ringRadius(ring.getKey());
			double slot = slotAngle(radius);
			List<Run> runs = ring.getValue();
			double total = runs.stream().mapToDouble(run -> run.cell().size() * slot).sum();
			double fit = Math.min(1.0, (high - low) / total);
			// Clusters of touching runs, each placed at the mean of its runs' wishes, merged until none overlap.
			List<List<Run>> clusters = new ArrayList<>();
			for (Run run : runs) clusters.add(new ArrayList<>(List.of(run)));
			boolean merged = true;
			while (merged) {
				merged = false;
				for (int i = 0; i + 1 < clusters.size(); i++) {
					double[] a = span(clusters.get(i), slot * fit, low, high);
					double[] b = span(clusters.get(i + 1), slot * fit, low, high);
					if (a[1] > b[0] + 1e-9) {
						clusters.get(i).addAll(clusters.remove(i + 1));
						merged = true;
						break;
					}
				}
			}
			for (List<Run> cluster : clusters) {
				double angle = span(cluster, slot * fit, low, high)[0] + slot * fit / 2.0;
				for (Run run : cluster) {
					for (RecipeMapEntry entry : run.cell()) {
						placements.put(entry.key(), new Placement(angle, radius));
						angle += slot * fit;
					}
				}
			}
		}
	}

	/** Start and end angle of a cluster centred on the weighted mean of its runs' wishes, kept inside the ring. */
	private static double[] span(List<Run> cluster, double slot, double low, double high) {
		int count = cluster.stream().mapToInt(run -> run.cell().size()).sum();
		double wish = cluster.stream().mapToDouble(run -> run.wish() * run.cell().size()).sum() / count;
		double width = count * slot;
		double start = Math.max(low, Math.min(high - width, wish - width / 2.0));
		return new double[] {start, start + width};
	}

	private record Run(List<RecipeMapEntry> cell, double wish) {}

	static double slotAngle(int radius) {
		return 2.0 * Math.asin(Math.min(1.0, SLOT_SPACING / (2.0 * radius)));
	}

	/** Angle between consecutive slots when alternate slots sit on the inner and outer staggered rows. */
	static double staggerStep(int radius) {
		double inner = radius - STAGGER_OFFSET;
		double outer = radius + STAGGER_OFFSET;
		double cosAlternate = (inner * inner + outer * outer - SLOT_SPACING * SLOT_SPACING) / (2.0 * inner * outer);
		double alternateRows = Math.acos(Math.max(-1.0, Math.min(1.0, cosAlternate)));
		double sameRow = Math.asin(Math.min(1.0, SLOT_SPACING / (2.0 * inner)));
		return Math.max(alternateRows, sameRow);
	}

	private static double singleRowDemand(int size, int radius) {
		return size * slotAngle(radius);
	}

	private static double leastDemand(int size, int radius) {
		if (size < 3) return singleRowDemand(size, radius);
		double staggered = (size - 1) * staggerStep(radius) + slotAngle(radius - STAGGER_OFFSET);
		return Math.min(singleRowDemand(size, radius), staggered);
	}

	public record AuthoredPosition(int x, int y) {}

	private record Placement(double angle, int radius) {}

	private static int clampAuthoredCoordinate(int coordinate, int contentSize) {
		return Math.max(NODE_SIZE / 2, Math.min(contentSize - NODE_SIZE / 2, coordinate));
	}

	/** One family's wedge on one layer; angles in radians, clockwise from east, {@code end > start}. */
	public record Sector(String family, SkillTreeLayer layer, double startAngle, double endAngle) {
		public double width() { return endAngle - startAngle; }
		public double midAngle() { return (startAngle + endAngle) / 2.0; }
	}

	public record NodeBounds(RecipeMapEntry entry, int x, int y, int width, int height) {
		public int centerX() { return x + width / 2; }
		public int centerY() { return y + height / 2; }
		public boolean contains(double pointX, double pointY) {
			if (pointX < x || pointX >= x + width || pointY < y || pointY >= y + height) return false;
			if (entry.key().kind() != RecipeMapEntry.Kind.FLOOR) return true;
			double halfWidth = width / 2.0;
			double halfHeight = height / 2.0;
			return Math.abs(pointX - centerX()) / halfWidth
					+ Math.abs(pointY - centerY()) / halfHeight <= 1.0;
		}
	}

	public record Result(List<RecipeMapEntry> entries, Map<RecipeMapKey, NodeBounds> nodes,
			List<Sector> sectors, Map<SkillTreeLayer, Integer> rimRadii, int centerX, int centerY,
			int contentWidth, int contentHeight) {
		public Result {
			entries = List.copyOf(entries);
			sectors = List.copyOf(sectors);
			rimRadii = Map.copyOf(rimRadii);
		}

		public List<Sector> sectors(SkillTreeLayer layer) {
			return sectors.stream().filter(sector -> sector.layer() == layer).toList();
		}

		/** Outer ring or outermost generated row of the layer, whichever is further out; family labels sit beyond it. */
		public int rimRadius(SkillTreeLayer layer) {
			return rimRadii.getOrDefault(layer, outerRingRadius(layer));
		}

		public NodeBounds node(ResourceLocation id) {
			return nodes.values().stream().filter(node -> node.entry().id().equals(id)).findFirst().orElse(null);
		}

		public NodeBounds node(RecipeMapKey key) { return nodes.get(key); }

		public NodeBounds nodeAt(double x, double y) {
			return nodeAt(x, y, entry -> true);
		}

		/** The eligible node under the point whose centre is closest, so overlapping bounds resolve predictably. */
		public NodeBounds nodeAt(double x, double y, Predicate<RecipeMapEntry> eligible) {
			NodeBounds closest = null;
			double closestDistance = Double.MAX_VALUE;
			for (NodeBounds node : nodes.values()) {
				if (!node.contains(x, y) || !eligible.test(node.entry())) continue;
				double distance = Math.hypot(x - node.centerX(), y - node.centerY());
				if (distance < closestDistance) {
					closest = node;
					closestDistance = distance;
				}
			}
			return closest;
		}

		public NodeBounds visibleNodeAt(double x, double y) {
			return visibleNodeAt(x, y, entry -> true);
		}

		public NodeBounds visibleNodeAt(double x, double y, Predicate<RecipeMapEntry> eligible) {
			return nodeAt(x, y, entry -> entry.visible() && eligible.test(entry));
		}
	}
}
