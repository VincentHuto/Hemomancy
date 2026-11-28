package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Crystalline Bloom on a body it spends (Congeatio's Rime spender, blood moveset stage 3), keyed to the body, the
 * cue's count the levels spent. Back to front: (1) cracks open in the ground round its feet and climb its shins, a
 * translucent frost edge over an opaque cruor seam, with no line back to the caster; (2) spars of frozen blood erupt
 * from its torso, two a level, each in three passes (a frost base, a dark clot root, a pale core); (3) a clot knot at
 * each spar's root; (4) rime wisps off the spar tips. The spars hold, then crack in two and drop, fraying downward.
 * Points are offsets from the body's feet; sizes follow its width and height.
 */
final class CrystallineBloomGeometry {
	private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	private static final int SHELL = ThermalGeometry.FROST_STRAND, SOLID = 3;

	private CrystallineBloomGeometry() {
	}

	static boolean handles(Form form) {
		return form == Form.CRYSTALLINE_BLOOM;
	}

	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor, VertexConsumer rime, VertexConsumer core,
			Vec3 camera, Vec3 right, Vec3 up, double time, float age, float alpha, long born, double height, double width) {
		if (alpha <= 0 || age >= CrystallineBloomTimeline.FALL_END) return;
		int seed = Math.floorMod(CueSeed.of(packet, born), 113);
		double h = Math.max(0.5, height), w = Math.max(0.3, width);
		float whole = alpha * (float) CrystallineBloomTimeline.presence(age);
		double opened = CrystallineBloomTimeline.cracks(age), erupt = CrystallineBloomTimeline.erupt(age);
		double fall = CrystallineBloomTimeline.fall(age);

		// 1. Cracks: out across the ground from the feet, then up the shins.
		for (int i = 0; i < CrystallineBloomTimeline.CRACKS; i++) {
			int s = seed + i * 3;
			double bearing = (i + random(s, 0) * 0.6) * Math.PI * 2 / CrystallineBloomTimeline.CRACKS + seed;
			Vec3 out = new Vec3(Math.cos(bearing), 0, Math.sin(bearing));
			Vec3 across = out.cross(UP);
			double reach = (0.5 + 0.5 * random(s, 1)) * w * 1.6 * opened;
			List<Vec3> ground = new ArrayList<>(6);
			for (int k = 0; k <= 5; k++) {
				double t = k / 5.0;
				ground.add(out.scale(w * 0.45 + reach * t).add(across.scale(Math.sin(t * 6 + i) * 0.06 * t)).add(0, 0.015, 0));
			}
			flat(p, cruor, ground, 0.1 * (1 + fall), SHELL, s, TINT, whole * 0.8f);
			flat(p, cruor, ground, 0.035, SOLID, s + 1, CLOT, whole);
			// The same crack climbing the body's side from the feet.
			if (i % 2 == 0) {
				Vec3 foot = out.scale(w * 0.5);
				Vec3 shin = foot.add(UP.scale(h * 0.32 * opened)).add(across.scale(0.05));
				List<Vec3> climb = List.of(foot, foot.lerp(shin, 0.5).add(across.scale(-0.04)), shin);
				ribbonPath(p, cruor, climb, camera, 0.08, 0.015, SHELL, s + 2, TINT, whole * 0.8f);
				ribbonPath(p, cruor, climb, camera, 0.026, 0.006, SOLID, s + 3, CLOT, whole);
			}
		}

		// 2 to 4. The spars: two a level, erupting from the torso, then breaking and falling.
		int spars = CrystallineBloomTimeline.spars(packet.count());
		if (erupt <= 0) return;
		for (int k = 0; k < spars; k++) {
			int s = seed + 40 + k * 7;
			double bearing = (k + random(s, 0) * 0.7) * Math.PI * 2 / spars + seed * 0.3;
			double rise = Math.toRadians(20 + 45 * random(s, 1));
			Vec3 dir = new Vec3(Math.cos(bearing) * Math.cos(rise), Math.sin(rise), Math.sin(bearing) * Math.cos(rise));
			Vec3 root = UP.scale(h * (0.42 + 0.28 * random(s, 2))).add(new Vec3(dir.x, 0, dir.z).scale(w * 0.3));
			double length = h * (0.45 + 0.3 * random(s, 3)) * erupt;
			Vec3 tip = root.add(dir.scale(length));
			Vec3 mid = root.lerp(tip, 0.5);
			float flicker = (float) (0.85 + 0.15 * Math.sin(time * 0.9 + k * 1.7 + seed));
			float sparAlpha = whole * flicker;
			if (fall <= 0) {
				spar(p, cruor, List.of(root, mid, tip), camera, s, sparAlpha, 1);
			} else {
				// Cracked in two: each half drops and tips outward, the outer half further.
				for (int half = 0; half < 2; half++) {
					Vec3 a = half == 0 ? root : mid, b = half == 0 ? mid : tip;
					Vec3 drop = UP.scale(-fall * h * (0.35 + 0.5 * half)).add(new Vec3(dir.x, 0, dir.z).scale(fall * 0.3 * (half + 1)));
					Vec3 tilt = UP.scale(-fall * 0.15 * length * half);
					spar(p, cruor, List.of(a.add(drop), a.lerp(b, 0.5).add(drop), b.add(drop).add(tilt)), camera, s + half,
							sparAlpha * (float) (1 - fall * 0.5), half == 0 ? 1 : 0.6);
				}
			}
			// 3. A clot knot where the spar leaves the body, burst a little larger as it erupts.
			double knot = 0.045 * (1 + 0.4 * Math.max(0, 1.1 - erupt)) * (1 - fall);
			ThermalGeometry.clot(p, core, cruor, root, knot * Math.max(0.6, w), s + 5, time * 0.04 + k, whole);
			// 4. Rime wisps off the tip, fraying downward as the ice falls.
			Vec3 wispAt = tip.add(UP.scale(-fall * h * 0.8)).add(dir.scale(0.06));
			for (int f = 0; f < 2; f++) {
				double size = (0.1 + 0.06 * random(s, 6 + f)) * (1 + fall);
				card(p, rime, wispAt.add(dir.scale(0.08 * f)).add(UP.scale(-fall * 0.25 * f)), right, up, size, size, WISP,
						s + 10 + f, TINT, whole * 0.55f * flicker);
			}
		}
	}

	/** One spar in three passes: a broad translucent frost base, a dark clot over its root, and a pale core line. */
	private static void spar(PoseStack p, VertexConsumer cruor, List<Vec3> spine, Vec3 camera, int seed, float alpha, double scale) {
		ribbonPath(p, cruor, spine, camera, 0.17 * scale, 0.02, SHELL, seed, TINT, alpha);
		ribbonPath(p, cruor, spine.subList(0, 2), camera, 0.09 * scale, 0.045 * scale, SOLID, seed + 1, CLOT, alpha);
		ribbonPath(p, cruor, spine, camera, 0.04 * scale, 0.008, SHELL, seed + 2, CORE, alpha);
	}

	/** A flat line on the ground through {@code points}. */
	private static void flat(PoseStack p, VertexConsumer v, List<Vec3> points, double width, int shape, int seed, int color, float alpha) {
		if (points.size() < 2 || alpha <= 0) return;
		Vec3 previousLeft = null, previousRight = null;
		for (int i = 0; i < points.size(); i++) {
			Vec3 at = points.get(i);
			Vec3 tangent = points.get(Math.min(i + 1, points.size() - 1)).subtract(points.get(Math.max(0, i - 1)));
			Vec3 level = new Vec3(tangent.x, 0, tangent.z);
			if (level.lengthSqr() < 1e-8) continue;
			// Thinning to a point at the crack's far end.
			Vec3 across = level.normalize().cross(UP).scale(width * (1 - 0.8 * i / (points.size() - 1.0)));
			Vec3 left = at.subtract(across), right = at.add(across);
			if (previousLeft != null) surface(p, v, previousLeft, left, right, previousRight, shape, seed + i, color, alpha);
			previousLeft = left;
			previousRight = right;
		}
	}

	private static double random(int seed, int slot) {
		return ThermalMotion.random(seed, slot);
	}
}
