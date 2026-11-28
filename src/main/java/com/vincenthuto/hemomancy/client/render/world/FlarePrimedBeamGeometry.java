package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Hematic Flare's searchlight once a release would loose the White Verdict (blood moveset, stage 3): the focus is at full
 * heat and the beam has held on it. Laid over the searchlight the strand renderer draws: the core throbs on the
 * heartbeat, a clot thread winds down it, and the far end swells into a knot of light on the body the beam is judging,
 * a crimson heart inside it and short spokes standing off it, so the player reads "let go now" without a meter. The
 * Verdict that follows is the Verdict's own geometry.
 */
final class FlarePrimedBeamGeometry {
	private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final int THREAD_SAMPLES = 16;
	/** How far before the judged body's face the knot stands. */
	private static final double KNOT_STANDOFF = 0.25D;

	private FlarePrimedBeamGeometry() {
	}

	/**
	 * {@code start} and {@code end} are the beam's palm and far end as offsets from {@code feet}, the caster's feet in the
	 * world; {@code open} the beam's own presence.
	 */
	static void draw(PoseStack p, VertexConsumer light, Vec3 start, Vec3 end, Vec3 eye, Vec3 right, Vec3 up, double time, float open,
			int seed, Level level, LivingEntity caster, Vec3 feet) {
		if (open <= 0.003F) return;
		Vec3 span = end.subtract(start);
		double length = span.length();
		if (length < 0.2D) return;
		Vec3 dir = span.scale(1.0D / length);
		double throb = LuxLooksRules.primedThrob(time);
		Vec3 knot = focus(level, caster, feet.add(start), feet.add(end)).map(at -> at.subtract(feet)).orElse(end);

		// 1. The core, throbbing on the heartbeat.
		ribbon(p, light, start, knot, eye, 0.18D + 0.14D * throb, WHITE_BEAM, seed + 30, CORE, open * (float) (0.6D + 0.4D * throb), 0, 1);
		// 2. A clot thread winding down the core: the light is still blood.
		Vec3[] basis = basis(dir);
		List<Vec3> thread = new ArrayList<>(THREAD_SAMPLES + 1);
		double run = knot.subtract(start).length();
		for (int i = 0; i <= THREAD_SAMPLES; i++) {
			double t = i / (double) THREAD_SAMPLES;
			double angle = t * run * 2.2D - time * 0.35D + seed;
			thread.add(start.add(dir.scale(run * t)).add(basis[0].scale(Math.cos(angle) * 0.07D)).add(basis[1].scale(Math.sin(angle) * 0.07D)));
		}
		ribbonPath(p, light, thread, eye, 0.12D, 0.08D, RIBBON, seed + 31, CLOT, open * 0.85F);
		// 3. The knot on the body being judged: it swells with each beat, a crimson heart, a star of spokes standing off it
		// in the view's own plane, so it reads from the side as well as down the beam.
		double size = LuxLooksRules.PRIMED_KNOT * throb;
		card(p, light, knot, right, up, size, size, FOCUS, seed + 32, WHITE, open);
		card(p, light, knot, right, up, size * 0.6D, size * 0.6D, FOCUS, seed + 33, CRIMSON, open);
		for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4 + time * 0.05D + seed;
			double reach = (i % 2 == 0 ? 0.55D : 0.35D) + 0.35D * throb;
			Vec3 spoke = right.scale(Math.cos(a)).add(up.scale(Math.sin(a))).scale(reach);
			ribbon(p, light, knot.add(spoke.scale(0.25D)), knot.add(spoke), eye, i % 2 == 0 ? 0.14D : 0.1D, WHITE_BEAM, seed + 34 + i,
					i % 2 == 0 ? CORE : CRIMSON, open * (float) (0.6D + 0.4D * throb), 0, 1);
		}
	}

	/**
	 * Where the beam first meets a living body other than its caster, in the world: on the body's near face, a little
	 * toward the caster, so the knot stands before the body rather than inside it. Empty when it meets none.
	 */
	private static Optional<Vec3> focus(Level level, LivingEntity caster, Vec3 from, Vec3 to) {
		Vec3 best = null;
		double bestDistance = Double.MAX_VALUE;
		for (Entity entity : level.getEntities(caster, new AABB(from, to).inflate(1.0D), e -> e instanceof LivingEntity && e.isAlive())) {
			Optional<Vec3> hit = entity.getBoundingBox().clip(from, to);
			if (hit.isEmpty()) continue;
			double distance = hit.get().distanceToSqr(from);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = hit.get();
			}
		}
		if (best == null) return Optional.empty();
		Vec3 back = from.subtract(best);
		return Optional.of(back.lengthSqr() < 1.0E-6D ? best : best.add(back.normalize().scale(KNOT_STANDOFF)));
	}

	private static Vec3[] basis(Vec3 axis) {
		Vec3 a = axis.lengthSqr() < 1.0E-8D ? new Vec3(0, 0, 1) : axis.normalize();
		Vec3 reference = Math.abs(a.y) > 0.9D ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 first = a.cross(reference).normalize();
		return new Vec3[] { first, first.cross(a).normalize() };
	}
}
