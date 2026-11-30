package com.vincenthuto.hemomancy.client.render.world.scarcarve;

/** Places each layer at a fixed position on an evenly divided arc. */
final class ScarCarveOfferingLayout {
	static final double RADIUS = 1.92D;
	private static final double HALF_SWEEP = Math.toRadians(57.0D);

	private ScarCarveOfferingLayout() {}

	static int slot(int layer, int count) {
		if (layer == 1) return 0;
		if (layer == 2) return count - 1;
		boolean odd = (count & 1) != 0;
		if (odd && layer == 3) return count / 2;
		int offset = layer - (odd ? 4 : 3);
		int distance = offset / 2 + 1;
		return (offset & 1) == 0 ? distance : count - 1 - distance;
	}

	static double angle(int layer, int count) {
		return count == 1 ? 0.0D : HALF_SWEEP * (2.0D * slot(layer, count) / (count - 1) - 1.0D);
	}

	static double rise(double angle) {
		return RADIUS * (Math.cos(angle) - Math.cos(HALF_SWEEP));
	}

	static float scale(int count) {
		if (count < 2) return 1.0F;
		double spacing = 2.0D * RADIUS * Math.sin(HALF_SWEEP / (count - 1));
		return (float) Math.min(1.0D, spacing / 0.70D);
	}
}
