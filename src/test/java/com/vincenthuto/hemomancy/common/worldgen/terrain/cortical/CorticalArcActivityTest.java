package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class CorticalArcActivityTest {
	@Test
	void nearbyEndPlayersReceiveTwoArcPassesPerSecond() {
		int passes = 0;
		for (long tick = 0; tick < 200; tick++) {
			if (CorticalArcActivity.shouldScan(true, false, tick, 0)) {
				passes++;
			}
		}
		assertEquals(20, passes, "nearby nerve activity should be checked twice per second");
		assertFalse(CorticalArcActivity.shouldScan(false, false, 0, 0),
				"the ambient network belongs only in the End");
		assertFalse(CorticalArcActivity.shouldScan(true, true, 0, 0),
				"spectators must not cause ambient effects");
	}

	@Test
	void scanBoundsReachBothEndsOfAPlayerAdjacentBridgeSpan() {
		BlockPos center = new BlockPos(200, 64, -100);
		CorticalArcActivity.ScanBounds bounds = CorticalArcActivity.scanBounds(center, 0, 256);
		assertTrue(bounds.contains(new BlockPos(136, 64, -100)), "negative bridge endpoint was missed");
		assertTrue(bounds.contains(new BlockPos(264, 64, -100)), "positive bridge endpoint was missed");
		assertFalse(bounds.contains(new BlockPos(273, 64, -100)), "scan must retain a finite work radius");
	}

	@Test
	void bridgeScaleNodePairsCanArcWithoutLinkingUnrelatedNetworks() {
		List<BlockPos> nodes = List.of(BlockPos.ZERO, new BlockPos(96, 0, 0), new BlockPos(160, 0, 0));
		assertEquals(1, CorticalArcActivity.nearest(nodes, 0, new boolean[nodes.size()]),
				"a real bridge-scale span should be eligible to fire");

		boolean[] firstTwoConsumed = { true, true, false };
		assertEquals(-1, CorticalArcActivity.nearest(nodes, 2, firstTwoConsumed),
				"a lone distant network must not arc to itself or a consumed endpoint");
	}

	@Test
	void strike_pick_misses_four_in_five() {
		List<BlockPos> nodes = List.of(BlockPos.ZERO, new BlockPos(40, 0, 0));
		int picks = 0;
		for (long roll = 0; roll < 1000; roll++) {
			if (CorticalArcActivity.strikePick(nodes, roll) != null) {
				picks++;
			}
		}
		assertTrue(picks >= 150 && picks <= 250, "about one scan in five should strike: " + picks);
	}

	@Test
	void strike_pick_lone_node() {
		List<BlockPos> nodes = List.of(new BlockPos(5, 100, 5));
		for (long roll = 0; roll < 100; roll++) {
			CorticalArcActivity.StrikePick pick = CorticalArcActivity.strikePick(nodes, roll);
			if (pick != null) {
				assertEquals(0, pick.from());
				assertEquals(-1, pick.to(), "a lone node has no return node");
			}
		}
	}

	@Test
	void strike_pick_far_partner() {
		List<BlockPos> nodes = List.of(BlockPos.ZERO, new BlockPos(200, 0, 0));
		for (long roll = 0; roll < 100; roll++) {
			CorticalArcActivity.StrikePick pick = CorticalArcActivity.strikePick(nodes, roll);
			if (pick != null) {
				assertEquals(-1, pick.to(), "a node 200 blocks off is beyond the bounce's reach");
			}
		}
	}

	@Test
	void strike_pick_empty() {
		for (long roll = 0; roll < 20; roll++) {
			assertNull(CorticalArcActivity.strikePick(List.of(), roll));
		}
	}
}
