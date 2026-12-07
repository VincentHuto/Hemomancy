package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * A turned pool's plane, for the school looks drawn over its footprint (ground blood, stage 3): the surface's normal and
 * its two in-plane axes, where the anchor lies on the plane, and whether a point of the plane holds blood. Points are
 * offsets from the pool's anchor. Its axes match {@link BloodPoolFootprint}'s plane coordinates.
 */
final class TurnedPoolFrame {
	final Vec3 normal, u, w, plane;
	final double cu, cv;
	final Direction facing;
	private final List<BloodPoolFootprint.Cell> cells;

	TurnedPoolFrame(BloodPool pool, List<BloodPoolFootprint.Cell> cells) {
		this(pool.facing(), BloodPoolFootprint.u(pool.facing(), pool.anchor()), BloodPoolFootprint.v(pool.facing(), pool.anchor()),
				BloodPoolFootprint.point(pool, BloodPoolFootprint.u(pool.facing(), pool.anchor()),
						BloodPoolFootprint.v(pool.facing(), pool.anchor()), 0.0).subtract(pool.anchor()), cells);
	}

	/** A plane facing {@code facing} through the origin, with no footprint: every point of it holds. */
	TurnedPoolFrame(Direction facing) {
		this(facing, 0.0, 0.0, Vec3.ZERO, null);
	}

	private TurnedPoolFrame(Direction facing, double cu, double cv, Vec3 plane, List<BloodPoolFootprint.Cell> cells) {
		this.facing = facing;
		this.normal = Vec3.atLowerCornerOf(facing.getNormal());
		this.u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		this.w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
		this.cu = cu;
		this.cv = cv;
		this.plane = plane;
		this.cells = cells;
	}

	/** The way {@code angle} points across the plane. */
	Vec3 out(double angle) {
		return u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
	}

	/** The point {@code r} out along {@code angle} from the anchor, {@code lift} off the surface. */
	Vec3 at(double angle, double r, double lift) {
		return plane.add(out(angle).scale(r)).add(normal.scale(lift));
	}

	/** Whether the plane holds blood {@code r} out along {@code angle}. */
	boolean inside(double angle, double r) {
		if (cells == null) return true;
		double pu = cu + Math.cos(angle) * r, pv = cv + Math.sin(angle) * r;
		for (BloodPoolFootprint.Cell cell : cells) {
			if (pu >= cell.minU() && pu <= cell.maxU() && pv >= cell.minV() && pv <= cell.maxV()) return true;
		}
		return false;
	}

	/**
	 * The way something grown out of the surface rises: along the normal on a floor or under a ceiling, and turning up
	 * off a wall, as stalks and frost do.
	 */
	Vec3 rise() {
		return facing.getAxis().isHorizontal() ? normal.scale(0.55).add(0, 0.85, 0).normalize() : normal;
	}
}
