package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

/**
 * The school shapes the second wave of strands needs (core-loop round two P5), drawn from the mod's own toolkit so each
 * strand reads as its school at the Riposte bar: a dark lash's widths and Ferric's ground spikes (iron in the solid
 * pass, through {@link FerricDuctilisGeometry}). Every position is relative to the pose.
 */
final class StrandSchoolGeometry {
	private StrandSchoolGeometry() {
	}

	/** A width profile scaled by {@code by}: the pale edge under a dark lash, a thinner seam inside it. */
	static double[] scaled(double[] widths, double by) {
		double[] out = new double[widths.length];
		for (int i = 0; i < widths.length; i++) out[i] = widths[i] * by;
		return out;
	}

	// ── Iron, in the solid pass ──

	/** Ferric's eruption: iron spikes driven up round the point, leaning out, as tall as the burst has grown. */
	static void ironSpikes(PoseStack p, VertexConsumer iron, double radius, int seed, float age, float grow, float fade) {
		int spikes = spikeCount(radius);
		for (int i = 0; i < spikes; i++) {
			double a = i * Math.PI * 2 / spikes + seed;
			double at = radius * (0.25D + 0.65D * ((i * 0.618D) % 1.0D));
			double height = (0.55D + 0.8D * ((i * 0.37D) % 1.0D)) * Math.min(1.0D, radius) * grow
					* (1.0D - 0.4D * Math.max(0, (age - 14) / 10.0D));
			if (height < 0.02D) continue;
			p.pushPose();
			p.translate(Math.cos(a) * at, -0.05D, Math.sin(a) * at);
			p.mulPose(Axis.YP.rotation((float) -a));
			p.mulPose(Axis.ZP.rotation((float) (-0.18D - 0.12D * ((i * 0.53D) % 1.0D))));
			FerricDuctilisGeometry.spike(p, iron, Math.max(0.35D, height * 2.4D), 0.11D + 0.07D * Math.min(1.0D, radius), seed + i, fade);
			p.popPose();
		}
	}

	/** Spikes in an eruption of {@code radius}: about three in a small burst, twelve in a full ring. */
	static int spikeCount(double radius) {
		return Math.max(3, Math.min(12, (int) Math.round(radius * 3.5D)));
	}
}
