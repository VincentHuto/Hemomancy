package com.vincenthuto.hemomancy.common.item.weaponart;

/**
 * Whether a point is inside a {@link HitShape}. Offsets run from the wielder's feet to the target's middle; yaw is
 * Minecraft's (0 faces south, +z; 180 faces north). Targets are widened by their half-width so a broad body at the rim
 * still counts. Height is a loose band: from a block below the feet to two and a half above.
 */
public final class WeaponArtShapes {
	private static final double BELOW = 1.0, ABOVE = 2.5;

	private WeaponArtShapes() {
	}

	public static boolean contains(HitShape shape, double dx, double dz, double dy, double lookYawDegrees,
			double targetHalfWidth, double spinDegrees) {
		if (dy < -BELOW || dy > ABOVE) return false;
		double yaw = Math.toRadians(lookYawDegrees + spinDegrees);
		double fx = -Math.sin(yaw), fz = Math.cos(yaw);
		double ahead = dx * fx + dz * fz;
		double across = Math.abs(dx * fz - dz * fx);
		double distance = Math.sqrt(dx * dx + dz * dz);
		return switch (shape) {
			case HitShape.Ring ring -> distance <= ring.radius() + targetHalfWidth;
			case HitShape.Line line -> ahead >= -targetHalfWidth && ahead <= line.length() + targetHalfWidth
					&& across <= line.width() / 2 + targetHalfWidth;
			case HitShape.Arc arc -> {
				if (distance > arc.radius() + targetHalfWidth) yield false;
				if (distance <= targetHalfWidth) yield true;
				double off = Math.toDegrees(Math.atan2(across, ahead));
				double widen = Math.toDegrees(Math.asin(Math.min(1, targetHalfWidth / distance)));
				yield off <= arc.angleDegrees() / 2 + widen;
			}
			case HitShape.Both both -> contains(both.first(), dx, dz, dy, lookYawDegrees, targetHalfWidth, spinDegrees)
					|| contains(both.second(), dx, dz, dy, lookYawDegrees, targetHalfWidth, spinDegrees);
		};
	}
}
