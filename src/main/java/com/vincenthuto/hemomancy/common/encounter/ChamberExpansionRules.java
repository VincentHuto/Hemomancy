package com.vincenthuto.hemomancy.common.encounter;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Pure geometry for non-destructive, outward-only Chamber floor growth. */
public final class ChamberExpansionRules {
	private ChamberExpansionRules() {
	}

	public static int nextBuiltRadius(int builtRadius, int requestedRadius) {
		return Math.max(builtRadius, requestedRadius);
	}

	/** The floor cells a room of {@code expandedRadius} has that a room of {@code previousRadius} does not. */
	public static Set<Offset> floorBand(int previousRadius, int expandedRadius) {
		Set<Offset> offsets = new LinkedHashSet<>();
		if (expandedRadius <= previousRadius) return offsets;
		for (int x = -expandedRadius; x <= expandedRadius; x++) {
			for (int z = -expandedRadius; z <= ChamberRoomShape.reach(expandedRadius); z++) {
				if (ChamberRoomShape.contains(x, z, expandedRadius) && !ChamberRoomShape.contains(x, z, previousRadius)) {
					offsets.add(new Offset(x, z));
				}
			}
		}
		return offsets;
	}

	/** The four light markers, set into the circle on its diagonals. */
	public static Set<Offset> markerOffsets(int radius) {
		int inset = Math.max(1, Math.round(radius * 0.66F));
		return Set.of(new Offset(inset, inset), new Offset(-inset, inset),
				new Offset(inset, -inset), new Offset(-inset, -inset));
	}

	/**
	 * The four standing Braziers, as {dx, dz} from the room centre: one either side of the Arbor and two flanking the
	 * far side, so none stands on the walk in from the gate (+z), on a light marker, or within two blocks of the Arbor.
	 */
	public static List<int[]> brazierOffsets(int radius) {
		int side = Math.max(2, Math.round(radius * 0.5F));
		int flank = Math.max(1, Math.round(side * 0.5F));
		return List.of(new int[] {side, 0}, new int[] {-side, 0}, new int[] {flank, -side}, new int[] {-flank, -side});
	}

	public record Offset(int x, int z) {
	}
}
