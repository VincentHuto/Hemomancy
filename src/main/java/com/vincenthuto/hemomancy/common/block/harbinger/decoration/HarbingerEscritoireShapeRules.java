package com.vincenthuto.hemomancy.common.block.harbinger.decoration;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class HarbingerEscritoireShapeRules {
	// The art's footprint (docs/art/stations/harbinger_escritoire, tools/model_export/harbinger_escritoire.py): the
	// pedestals and worktop reach x -7..23, z -1..16 up to y 16; the hutch ("Raised back and side brackets") x -5..21,
	// z 1..16, up to y 27. Each facing turns the north boxes the way the blockstate turns the model.
	private static final VoxelShape NORTH = join(
			box(-7, 0, -1, 23, 16, 16), box(-5, 16, 1, 21, 27, 16));
	private static final VoxelShape SOUTH = join(
			box(-7, 0, 0, 23, 16, 17), box(-5, 16, 0, 21, 27, 15));
	private static final VoxelShape EAST = join(
			box(0, 0, -7, 17, 16, 23), box(0, 16, -5, 15, 27, 21));
	private static final VoxelShape WEST = join(
			box(-1, 0, -7, 16, 16, 23), box(1, 16, -5, 16, 27, 21));

	private HarbingerEscritoireShapeRules() {
	}

	public static VoxelShape shape(Direction facing) {
		return switch (facing) {
			case SOUTH -> SOUTH;
			case EAST -> EAST;
			case WEST -> WEST;
			default -> NORTH;
		};
	}

	private static VoxelShape box(double minX, double minY, double minZ,
			double maxX, double maxY, double maxZ) {
		return Shapes.box(minX / 16.0, minY / 16.0, minZ / 16.0,
				maxX / 16.0, maxY / 16.0, maxZ / 16.0);
	}

	private static VoxelShape join(VoxelShape first, VoxelShape second) {
		return Shapes.or(first, second);
	}
}
