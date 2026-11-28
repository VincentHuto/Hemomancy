package com.vincenthuto.hemomancy.common.block.harbinger.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Hematic Armature's generated footprint: what its fillers cover and where the subject stands. */
class ArmatureGeometryTest {
	private static Set<BlockPos> fillers(Direction facing) {
		return new HashSet<>(Arrays.asList(ArmatureGeometry.fillers(facing)));
	}

	@Test
	void northFootprintReachesTheBowlStandsAndTheHeart() {
		Set<BlockPos> north = fillers(Direction.NORTH);
		for (BlockPos cell : List.of(new BlockPos(-2, 0, 0), new BlockPos(-2, 1, 0), new BlockPos(-1, 0, -1),
				new BlockPos(0, 3, 0), new BlockPos(0, 4, 0))) {
			assertTrue(north.contains(cell), "footprint covers " + cell);
		}
		assertFalse(north.contains(BlockPos.ZERO), "the controller is not its own filler");
	}

	@Test
	void footprintStaysTwoCellsOutAndFourHigh() {
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			for (BlockPos cell : fillers(facing)) {
				assertTrue(Math.abs(cell.getX()) <= 2 && Math.abs(cell.getZ()) <= 2, facing + " " + cell);
				assertTrue(cell.getY() >= 0 && cell.getY() <= 4, facing + " " + cell);
			}
		}
	}

	@Test
	void everyFacingIsTheNorthFootprintTurned() {
		BlockPos[] north = ArmatureGeometry.fillers(Direction.NORTH);
		Set<BlockPos> east = fillers(Direction.EAST);
		assertEquals(north.length, east.size(), "no two fillers share a cell");
		for (BlockPos cell : north) {
			assertTrue(east.contains(new BlockPos(-cell.getZ(), cell.getY(), cell.getX())), "east holds " + cell + " turned");
		}
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			assertEquals(north.length, fillers(facing).size(), facing.toString());
		}
	}

	@Test
	void fillersAreACopy() {
		BlockPos[] first = ArmatureGeometry.fillers(Direction.NORTH);
		first[0] = new BlockPos(99, 99, 99);
		assertFalse(fillers(Direction.NORTH).contains(new BlockPos(99, 99, 99)));
	}

	@Test
	void theSubjectStandsInTheTwoCellsAboveTheController() {
		assertTrue(ArmatureGeometry.holdsSubject(new BlockPos(0, 1, 0)));
		assertTrue(ArmatureGeometry.holdsSubject(new BlockPos(0, 2, 0)));
		assertFalse(ArmatureGeometry.holdsSubject(BlockPos.ZERO));
		assertFalse(ArmatureGeometry.holdsSubject(new BlockPos(0, 3, 0)));
		assertFalse(ArmatureGeometry.holdsSubject(new BlockPos(1, 1, 0)));
	}
}
