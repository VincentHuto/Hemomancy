package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ground blood stage 1: the cells of a pool's plane it is drawn on. A pool crosses block edges freely, is clipped where
 * the surface behind it ends or a block stands against it, and lies on floors, walls and ceilings alike.
 */
class BloodPoolFootprintTest {

	private static BloodPool pool(Vec3 anchor, Direction facing) {
		return new BloodPool(1L, anchor, facing, 64.0F, 0L, 0, Hemomancy.rloc("test"), null, 3, 0, 0L);
	}

	private static Set<BlockPos> supports(List<BloodPoolFootprint.Cell> cells) {
		return cells.stream().map(BloodPoolFootprint.Cell::support).collect(Collectors.toSet());
	}

	@Test
	void aFloorPoolOnABlockCornerCoversFourCells() {
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.0D, 1.0D, 0.0D), Direction.UP), 1.0D,
				pos -> true, pos -> true);
		assertEquals(Set.of(new BlockPos(-1, 0, -1), new BlockPos(0, 0, -1), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 0)),
				supports(cells));
		for (BloodPoolFootprint.Cell cell : cells) {
			assertEquals(Direction.UP, cell.facing());
			assertTrue(cell.maxU() - cell.minU() <= 1.0D + 1.0E-9D && cell.maxV() - cell.minV() <= 1.0D + 1.0E-9D);
		}
		// The cells meet edge to edge, so the pool is one surface: together they span the pool's square.
		assertEquals(-1.0D, cells.stream().mapToDouble(BloodPoolFootprint.Cell::minU).min().orElseThrow(), 1.0E-9D);
		assertEquals(1.0D, cells.stream().mapToDouble(BloodPoolFootprint.Cell::maxU).max().orElseThrow(), 1.0E-9D);
	}

	@Test
	void aMissingFloorBlockRemovesItsCell() {
		BlockPos hole = new BlockPos(0, 0, -1);
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.0D, 1.0D, 0.0D), Direction.UP), 1.0D,
				pos -> !pos.equals(hole), pos -> true);
		assertEquals(Set.of(new BlockPos(-1, 0, -1), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 0)), supports(cells));
	}

	@Test
	void aCellWithABlockInFrontIsSkipped() {
		BlockPos crate = new BlockPos(-1, 1, 0);
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.0D, 1.0D, 0.0D), Direction.UP), 1.0D,
				pos -> true, pos -> !pos.equals(crate));
		assertEquals(Set.of(new BlockPos(-1, 0, -1), new BlockPos(0, 0, -1), new BlockPos(0, 0, 0)), supports(cells));
	}

	@Test
	void aWallPoolsCellsFaceItsFacing() {
		// The north face of the blocks at z = 0, centred on the middle of one block's face.
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.5D, 1.5D, 0.0D), Direction.NORTH),
				0.4D, pos -> pos.getZ() == 0, pos -> pos.getZ() == -1);
		assertEquals(Set.of(new BlockPos(0, 1, 0)), supports(cells));
		assertEquals(Direction.NORTH, cells.get(0).facing());
		BloodPoolFootprint.Cell cell = cells.get(0);
		assertEquals(0.1D, cell.minU(), 1.0E-9D);
		assertEquals(0.9D, cell.maxU(), 1.0E-9D);
		assertEquals(1.1D, cell.minV(), 1.0E-9D);
		assertEquals(1.9D, cell.maxV(), 1.0E-9D);
	}

	@Test
	void aCeilingPoolHangsUnderItsBlocks() {
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.5D, 3.0D, 0.5D), Direction.DOWN),
				0.75D, pos -> pos.getY() == 3, pos -> pos.getY() == 2);
		assertEquals(Set.of(new BlockPos(-1, 3, -1), new BlockPos(0, 3, -1), new BlockPos(1, 3, -1), new BlockPos(-1, 3, 0),
				new BlockPos(0, 3, 0), new BlockPos(1, 3, 0), new BlockPos(-1, 3, 1), new BlockPos(0, 3, 1),
				new BlockPos(1, 3, 1)), supports(cells));
		cells.forEach(cell -> assertEquals(Direction.DOWN, cell.facing()));
	}

	@Test
	void cellsOutsideTheCircleAreLeftOut() {
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool(new Vec3(0.5D, 1.0D, 0.5D), Direction.UP), 0.6D,
				pos -> true, pos -> true);
		// 0.6 from a block's centre reaches 0.1 into each side neighbour, and the diagonal's nearest corner is 0.707 away.
		assertEquals(Set.of(new BlockPos(0, 0, 0), new BlockPos(1, 0, 0), new BlockPos(-1, 0, 0), new BlockPos(0, 0, 1),
				new BlockPos(0, 0, -1)), supports(cells));
	}

	@Test
	void aPointOnTheCellLiesOnThePoolsPlane() {
		BloodPool wall = pool(new Vec3(4.0D, 2.25D, 7.5D), Direction.EAST);
		Vec3 point = BloodPoolFootprint.point(wall, 7.25D, 2.0D, 0.01D);
		assertEquals(4.01D, point.x, 1.0E-9D);
		assertEquals(2.0D, point.y, 1.0E-9D);
		assertEquals(7.25D, point.z, 1.0E-9D);
		assertEquals(7.5D, BloodPoolFootprint.u(wall.facing(), wall.anchor()), 1.0E-9D);
		assertEquals(2.25D, BloodPoolFootprint.v(wall.facing(), wall.anchor()), 1.0E-9D);
	}
}
