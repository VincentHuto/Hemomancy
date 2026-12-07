package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Where a blood pool is drawn (ground blood, stage 1): the cells of its plane its drawn disc reaches, each clipped to the
 * disc's square, kept only where something holds blood behind the plane and nothing presses against it in front. The
 * cells meet edge to edge, so one pool lies across block edges as one surface and ends where the surface does. Pure
 * geometry: the renderer supplies the two block questions.
 *
 * <p>In-plane coordinates: a floor or ceiling uses (x, z), a wall facing along x uses (z, y), one facing along z
 * (x, y). They are world positions, so a pool's pattern runs on unbroken from one cell to the next.
 */
public final class BloodPoolFootprint {
	/** How far off the plane the block behind and the block in front are looked for. */
	private static final double PROBE = 1.0E-3D;
	/** A plane this close to a block boundary lies on that boundary (spills land a hair off the face they hit). */
	private static final double ON_FACE = 0.01D;

	private BloodPoolFootprint() {
	}

	/** One cell of a pool's plane: the block that holds it, the way it faces, and its rectangle in plane coordinates. */
	public record Cell(BlockPos support, Direction facing, double minU, double minV, double maxU, double maxV) {
	}

	/**
	 * The cells of {@code pool}'s plane within {@code drawnRadius} of its anchor whose block behind is
	 * {@code sturdyBehind} and whose block in front is {@code openInFront}. A plane inside a block (a slab's top) has
	 * the same block behind and in front; only {@code sturdyBehind} is asked of it.
	 */
	public static List<Cell> cells(BloodPool pool, double drawnRadius, Predicate<BlockPos> sturdyBehind,
			Predicate<BlockPos> openInFront) {
		List<Cell> cells = new ArrayList<>();
		if (!(drawnRadius > 0.0D)) return cells;
		Direction facing = pool.facing();
		double cu = u(facing, pool.anchor());
		double cv = v(facing, pool.anchor());
		double r2 = drawnRadius * drawnRadius;
		int minU = Mth.floor(cu - drawnRadius);
		int maxU = Mth.floor(cu + drawnRadius);
		int minV = Mth.floor(cv - drawnRadius);
		int maxV = Mth.floor(cv + drawnRadius);
		for (int iu = minU; iu <= maxU; iu++) {
			for (int iv = minV; iv <= maxV; iv++) {
				double nu = Mth.clamp(cu, iu, iu + 1.0D) - cu;
				double nv = Mth.clamp(cv, iv, iv + 1.0D) - cv;
				if (nu * nu + nv * nv >= r2) continue;
				double u0 = Math.max(iu, cu - drawnRadius);
				double u1 = Math.min(iu + 1.0D, cu + drawnRadius);
				double v0 = Math.max(iv, cv - drawnRadius);
				double v1 = Math.min(iv + 1.0D, cv + drawnRadius);
				if (u1 - u0 <= 0.0D || v1 - v0 <= 0.0D) continue;
				Vec3 middle = point(pool, (u0 + u1) * 0.5D, (v0 + v1) * 0.5D, 0.0D);
				BlockPos support = BlockPos.containing(middle.relative(facing, -PROBE));
				BlockPos front = BlockPos.containing(middle.relative(facing, PROBE));
				if (!sturdyBehind.test(support)) continue;
				if (!front.equals(support) && !openInFront.test(front)) continue;
				cells.add(new Cell(support, facing, u0, v0, u1, v1));
			}
		}
		return cells;
	}

	/** The point of {@code pool}'s plane at plane coordinates ({@code u}, {@code v}), {@code lift} out along its facing. */
	public static Vec3 point(BloodPool pool, double u, double v, double lift) {
		Direction facing = pool.facing();
		double at = plane(pool) + lift * facing.getAxisDirection().getStep();
		return switch (facing.getAxis()) {
			case Y -> new Vec3(u, at, v);
			case X -> new Vec3(at, v, u);
			case Z -> new Vec3(u, v, at);
		};
	}

	/** Where {@code pool}'s plane lies along its facing's axis: on the block boundary when it is within a hair of one. */
	public static double plane(BloodPool pool) {
		double along = pool.facing().getAxis().choose(pool.anchor().x, pool.anchor().y, pool.anchor().z);
		double boundary = Math.rint(along);
		return Math.abs(along - boundary) < ON_FACE ? boundary : along;
	}

	/** Whether {@code pool}'s plane lies on a block boundary rather than inside a cell (a slab's top). */
	public static boolean onBlockFace(BloodPool pool) {
		double along = pool.facing().getAxis().choose(pool.anchor().x, pool.anchor().y, pool.anchor().z);
		return Math.abs(along - Math.rint(along)) < ON_FACE;
	}

	/** The first plane coordinate of {@code at} on a surface facing {@code facing}. */
	public static double u(Direction facing, Vec3 at) {
		return facing.getAxis() == Direction.Axis.X ? at.z : at.x;
	}

	/** The second plane coordinate of {@code at} on a surface facing {@code facing}. */
	public static double v(Direction facing, Vec3 at) {
		return facing.getAxis() == Direction.Axis.Y ? at.z : at.y;
	}
}
