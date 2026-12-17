package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import java.util.List;
import net.minecraft.core.BlockPos;

/** Pure scheduling and distance policy for player-proximate Cortical Drift nerve activity. */
final class CorticalArcActivity {
	private static final int ARC_INTERVAL = 10;
	private static final int SCAN_RADIUS = 72;
	private static final double PAIR_RANGE_SQR = (double) CorticalStormRules.PAIR_RANGE * CorticalStormRules.PAIR_RANGE;

	record ScanBounds(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
		boolean contains(BlockPos pos) {
			return pos.getX() >= minX && pos.getX() <= maxX
					&& pos.getY() >= minY && pos.getY() <= maxY
					&& pos.getZ() >= minZ && pos.getZ() <= maxZ;
		}
	}

	/** A storm strike: the node it leaves from and the node it returns to, -1 with no partner in reach. */
	record StrikePick(int from, int to) {
	}

	private CorticalArcActivity() {
	}

	static boolean shouldScan(boolean inEnd, boolean spectator, long gameTime, int playerId) {
		return inEnd && !spectator && (gameTime + playerId) % ARC_INTERVAL == 0L;
	}

	static ScanBounds scanBounds(BlockPos center, int minBuildHeight, int maxBuildHeight) {
		return new ScanBounds(
				center.getX() - SCAN_RADIUS,
				center.getX() + SCAN_RADIUS,
				Math.max(minBuildHeight, center.getY() - SCAN_RADIUS),
				Math.min(maxBuildHeight - 1, center.getY() + SCAN_RADIUS),
				center.getZ() - SCAN_RADIUS,
				center.getZ() + SCAN_RADIUS);
	}

	/** Returns the nearest unused endpoint within one bridge-scale span. */
	static int nearest(List<BlockPos> nodes, int index, boolean[] consumed) {
		BlockPos from = nodes.get(index);
		int best = -1;
		double bestDistance = PAIR_RANGE_SQR;
		for (int i = 0; i < nodes.size(); i++) {
			if (i == index || consumed[i]) {
				continue;
			}
			double distance = from.distSqr(nodes.get(i));
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i;
			}
		}
		return best;
	}

	/**
	 * Whether this scan sends a storm strike, and between which nodes: one roll in {@code STRIKE_ONE_IN} strikes, from a
	 * node the roll names, returning to that node's nearest partner within {@code PAIR_RANGE}. Null on a miss or with no
	 * nodes.
	 */
	static StrikePick strikePick(List<BlockPos> nodes, long roll) {
		if (nodes.isEmpty() || Math.floorMod(roll, (long) CorticalStormRules.STRIKE_ONE_IN) != 0L) {
			return null;
		}
		int from = (int) Math.floorMod(Math.floorDiv(roll, (long) CorticalStormRules.STRIKE_ONE_IN), (long) nodes.size());
		return new StrikePick(from, nearest(nodes, from, new boolean[nodes.size()]));
	}
}
