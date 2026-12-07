package com.vincenthuto.hemomancy.common.world.ground.pool;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A blood pool's numbers (ground blood, stage 1): its size from its blood, its age from the level clock, how rain hurries
 * it, and when a fresh drop joins it rather than lying beside it. Pure: the service and the renderer read these.
 */
public final class BloodPoolRules {
	private BloodPoolRules() {
	}

	/** The most blood one pool holds; a spill past it is lost. */
	public static final float MAX_ML = 400.0F;
	/** How far past a pool's edge a drop of the same spiller still joins it, in blocks. */
	public static final double MERGE_REACH = 0.5D;
	/** Ticks a pool stays wet, then tacky, then a dry crust, before it is gone. */
	public static final int WET_TICKS = 2400;
	public static final int TACKY_TICKS = 2400;
	public static final int DRY_TICKS = 4800;
	/** Rain on an exposed pool ages it this many times as fast. */
	public static final int RAIN_SPEED = 4;
	/** Pools a Harbinger remembers; past this the oldest loses its spiller and can never wake. */
	public static final int OWNER_CEILING = 48;
	/** Ticks between sweeps of a level's pools (expiry, rain, water, lost support). */
	public static final int SWEEP_TICKS = 100;
	/** The share of wet blood Absorption draws out of a pool that returns to the player; older blood returns nothing. */
	public static final double REABSORB_SHARE = 0.5D;

	/** How far off a pool's plane a point may lie and still be on it. */
	private static final double PLANE_TOLERANCE = 0.01D;

	public enum Age {
		WET, TACKY, DRY, GONE
	}

	/** The age of a pool last wetted at {@code wettedAt}, read at {@code now}; a clock that ran back reads wet. */
	public static Age age(long wettedAt, long now) {
		long elapsed = now - wettedAt;
		if (elapsed < WET_TICKS) return Age.WET;
		if (elapsed < WET_TICKS + TACKY_TICKS) return Age.TACKY;
		if (elapsed < WET_TICKS + TACKY_TICKS + DRY_TICKS) return Age.DRY;
		return Age.GONE;
	}

	/** A pool's full radius in blocks: 4 mL is a quarter block, 64 mL one block. */
	public static double radius(float ml) {
		return 0.125D * Math.sqrt(Math.max(0.0F, ml));
	}

	/** The radius a pool is drawn and read at: whole when wet, three quarters tacky, half dry, nothing gone. */
	public static double drawnRadius(float ml, Age age) {
		return radius(ml) * switch (age) {
			case WET -> 1.0D;
			case TACKY -> 0.75D;
			case DRY -> 0.5D;
			case GONE -> 0.0D;
		};
	}

	/** Whether a drop of {@code spiller}'s landing at {@code point} on a surface facing {@code facing} joins {@code pool}. */
	public static boolean joins(BloodPool pool, Vec3 point, Direction facing, @Nullable UUID spiller, long now) {
		if (spiller == null || !spiller.equals(pool.spiller()) || pool.facing() != facing) return false;
		Age age = age(pool.wettedAt(), now);
		if (age == Age.GONE || !onPlane(pool, point)) return false;
		return planarDistance(pool, point) <= drawnRadius(pool.amount(), age) + MERGE_REACH;
	}

	/** Whether {@code point} lies on {@code pool}'s plane inside its drawn radius. */
	public static boolean covers(BloodPool pool, Vec3 point, long now) {
		Age age = age(pool.wettedAt(), now);
		return age != Age.GONE && onPlane(pool, point) && planarDistance(pool, point) <= drawnRadius(pool.amount(), age);
	}

	/** The wet clock of a pool that sat {@code ticksInRain} ticks in rain: each such tick ages it {@link #RAIN_SPEED} ticks. */
	public static long rained(long wettedAt, int ticksInRain) {
		return wettedAt - (long) (RAIN_SPEED - 1) * Math.max(0, ticksInRain);
	}

	/** The blood Absorption gets back from {@code taken} mL drawn out of a pool of {@code age}: half while wet, else none. */
	public static double reabsorbed(float taken, Age age) {
		return age == Age.WET ? Math.max(0.0F, taken) * REABSORB_SHARE : 0.0D;
	}

	/** Whether {@code point} lies in the plane of {@code pool}'s surface. */
	public static boolean onPlane(BloodPool pool, Vec3 point) {
		Direction.Axis axis = pool.facing().getAxis();
		return Math.abs(axis.choose(point.x, point.y, point.z) - axis.choose(pool.anchor().x, pool.anchor().y, pool.anchor().z))
				<= PLANE_TOLERANCE;
	}

	/** The distance from {@code pool}'s anchor to {@code point}, measured in the pool's plane. */
	public static double planarDistance(BloodPool pool, Vec3 point) {
		Vec3 offset = point.subtract(pool.anchor());
		return switch (pool.facing().getAxis()) {
			case X -> Math.sqrt(offset.y * offset.y + offset.z * offset.z);
			case Y -> Math.sqrt(offset.x * offset.x + offset.z * offset.z);
			case Z -> Math.sqrt(offset.x * offset.x + offset.y * offset.y);
		};
	}
}
