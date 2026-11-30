package com.vincenthuto.hemomancy.common.block.harbinger.decoration;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class HarbingerEscritoireShapeTest {
	@Test
	void authoredRectanglesRotateWithEveryHorizontalFacing() {
		assertShape(Direction.NORTH,
				box(-7, 0, -1, 23, 16, 16),
				box(-5, 16, 1, 21, 27, 16));
		assertShape(Direction.SOUTH,
				box(-7, 0, 0, 23, 16, 17),
				box(-5, 16, 0, 21, 27, 15));
		assertShape(Direction.EAST,
				box(0, 0, -7, 17, 16, 23),
				box(0, 16, -5, 15, 27, 21));
		assertShape(Direction.WEST,
				box(-1, 0, -7, 16, 16, 23),
				box(1, 16, -5, 16, 27, 21));
	}

	private static void assertShape(Direction facing, AABB lower, AABB upper) {
		VoxelShape shape = HarbingerEscritoireShapeRules.shape(facing);
		assertEquals(2, shape.toAabbs().size());
		assertTrue(shape.toAabbs().contains(lower), () -> facing + " missing lower " + lower);
		assertTrue(shape.toAabbs().contains(upper), () -> facing + " missing upper " + upper);
	}

	private static AABB box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
		return new AABB(minX / 16.0, minY / 16.0, minZ / 16.0, maxX / 16.0, maxY / 16.0, maxZ / 16.0);
	}
}
