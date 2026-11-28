package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.tile.harbinger.functional.DendriticSelectorRules;

import net.minecraft.world.phys.Vec3;

/** North-facing routes in Blockbench units, with the pulse on the front surface of each branch. */
final class DendriticBranchPaths {
	private static final double PIXEL = 1.0 / 16.0;
	private static final Vec3 GANGLION = point(8, 8.5, 5.25);
	private static final Vec3 FORK = point(8, 11, 6.1);
	private static final Branch[] BRANCHES = {
			branch(-0.85, 12.2, 6.18, point(4.45, 13.4, 6.8), point(1.95, 12.6, 7.1)),
			branch(0.95, 16.5, 6.08, point(4.35, 13.6, 6.8), point(2.7, 15.65, 7.05)),
			branch(3.9, 17.8, 6.5, point(4.7, 13.8, 6.8), point(5.3, 16.65, 7.45)),
			branch(7.05, 19.25, 6.36, point(8.05, 16.4, 6.8), point(8.05, 17.85, 7.35)),
			branch(10.5, 18.35, 6.88, point(11.4, 14, 7.05), point(10.75, 16.75, 7.85)),
			branch(13.2, 15.5, 6.38, point(11.7, 13.7, 7.05), point(13.5, 15.5, 7.35)),
			branch(15.05, 12.8, 6.78, point(11.9, 13.25, 7.05), point(14.2, 12.75, 7.75))
	};

	private DendriticBranchPaths() {
	}

	static Branch forSlot(int slot) {
		return BRANCHES[DendriticSelectorRules.clampSlot(slot)];
	}

	private static Branch branch(double x, double y, double z, Vec3 junction, Vec3 elbow) {
		Vec3 bud = point(x, y, z);
		return new Branch(bud, new Vec3[] { GANGLION, FORK, junction, elbow, point(x + 1, y + 1, z - .125) });
	}

	private static Vec3 point(double x, double y, double z) {
		return new Vec3(x * PIXEL, y * PIXEL, z * PIXEL);
	}

	static final class Branch {
		private final Vec3 budOrigin;
		private final Vec3[] path;
		private final double[] distances;

		private Branch(Vec3 budOrigin, Vec3[] path) {
			this.budOrigin = budOrigin;
			this.path = path;
			distances = new double[path.length];
			for (int i = 1; i < path.length; i++) {
				distances[i] = distances[i - 1] + path[i - 1].distanceTo(path[i]);
			}
		}

		Vec3 budOrigin() {
			return budOrigin;
		}

		Vec3 pulseAt(float progress) {
			double distance = Math.clamp(progress, 0, 1) * distances[distances.length - 1];
			for (int i = 1; i < path.length; i++) {
				if (distance <= distances[i]) {
					return path[i - 1].lerp(path[i], (distance - distances[i - 1]) / (distances[i] - distances[i - 1]));
				}
			}
			return path[path.length - 1];
		}
	}
}
