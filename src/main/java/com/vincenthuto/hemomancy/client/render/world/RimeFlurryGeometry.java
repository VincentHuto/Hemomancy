package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.entity.projectile.CruorJavelinEntity;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The rime string (Congeatio's light, blood moveset stage 3). In flight, a fistful of five frozen shards leaves the
 * Staff's head as one knot and loosens to a block apart, each tumbling on its own seeded axis: a translucent cruor
 * sliver smeared over its last two places, a pale slit down its length and a dark clot at its base, with rime flecks
 * shed against the motion, thickening toward the burst. There is no trail line: it reads as ice opening in the air.
 * At the burst ({@code RIME_SPLASH}) the knot cracks into a hanging spray of rime cards with an overshoot, the spray
 * falls while crust plates frost in on the ground under it and on each body in the splash, outer plates first, and the
 * plates whiten and flake away. Never a ring; nothing here is drawn as a circle.
 */
final class RimeFlurryGeometry {
	private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	/** The cruor shader's translucent frost shell (any shape over 3.5). */
	private static final int SHELL = ThermalGeometry.FROST_STRAND;
	/** How far below a burst the ground is looked for. */
	private static final int GROUND_SEARCH = 4;
	private static final double FLIGHT_VIEW = 96.0D;

	private RimeFlurryGeometry() {
	}

	static boolean handles(Form form) {
		return form == Form.RIME_SPLASH;
	}

	// ── In flight ──

	/** Every flurry in flight, drawn from its synced entity in the flow pass (javelins stay the strand renderer's). */
	static void collect(ClientLevel world, PoseStack p, LuxUmbraBatch flows, VertexConsumer core, Vec3 camera, Vec3 right,
			Vec3 up, double time, float partial) {
		Minecraft mc = Minecraft.getInstance();
		boolean firstPerson = mc.options.getCameraType().isFirstPerson();
		for (Entity entity : world.entitiesForRendering()) {
			if (!(entity instanceof CruorJavelinEntity flurry) || flurry.kind() != CruorJavelinEntity.Kind.FLURRY || !flurry.isAlive())
				continue;
			Vec3 at = flurry.getPosition(partial);
			if (at.distanceToSqr(camera) > FLIGHT_VIEW * FLIGHT_VIEW) continue;
			double age = flurry.flurryAge() + partial;
			if (firstPerson && flurry.getOwner() == mc.player && !RimeFlurryTimeline.firstPersonShows(age)) continue;
			Vec3 motion = flurry.getDeltaMovement();
			p.pushPose();
			p.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
			flight(p, flows.vertices(LuxUmbraBatch.Material.CRUOR), flows.vertices(LuxUmbraBatch.Material.RIME), core,
					camera.subtract(at), right, up, time, age, motion, Math.floorMod(flurry.getId() * 31, 113), 1.0F);
			p.popPose();
		}
	}

	/** One flurry about its centre, flying along {@code motion} (blocks a tick), {@code age} ticks out. */
	static void flight(PoseStack p, VertexConsumer cruor, VertexConsumer rime, VertexConsumer core, Vec3 camera, Vec3 right,
			Vec3 up, double time, double age, Vec3 motion, int seed, float alpha) {
		if (alpha <= 0) return;
		Vec3 dir = motion.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : motion.normalize();
		Vec3[] basis = basis(dir);
		double spread = RimeFlurryTimeline.spread(age);
		int flecks = RimeFlurryTimeline.flecks(age);
		double speed = Math.max(0.4, motion.length());
		for (int i = 0; i < RimeFlurryTimeline.SHARDS; i++) {
			int s = seed + i * 7;
			double around = random(s, 0) * Math.PI * 2, out = 0.45 + random(s, 1) * 0.55;
			// Each shard sits off the centre on its own bearing; the later ones lag a little behind the lead.
			Vec3 place = basis[0].scale(Math.cos(around) * spread * out).add(basis[1].scale(Math.sin(around) * spread * out))
					.subtract(dir.scale(spread * 0.4 * random(s, 2)));
			// Tumbling: the shard's axis leans off the flight and turns on its own seeded clock.
			double lean = 0.5 + 0.45 * Math.sin(time * 0.7 + i * 1.7 + seed);
			double spin = time * (0.45 + random(s, 3) * 0.5) + i * 2.1;
			Vec3 axis = dir.scale(Math.cos(lean)).add(basis[0].scale(Math.cos(spin) * Math.sin(lean)))
					.add(basis[1].scale(Math.sin(spin) * Math.sin(lean))).normalize();
			double length = (0.55 + random(s, 4) * 0.2);
			Vec3 tip = place.add(axis.scale(length * 0.55)), tail = place.subtract(axis.scale(length * 0.45));
			float flicker = (float) (0.85 + 0.15 * Math.sin(time * 0.9 + i * 1.7 + seed));

			// 1. Shell: a translucent sliver, smeared over its last two places along the flight.
			for (int smear = 2; smear >= 0; smear--) {
				Vec3 back = dir.scale(-speed * smear * 0.33);
				float a = alpha * flicker * (smear == 0 ? 0.75f : smear == 1 ? 0.4f : 0.18f);
				ribbonPath(p, cruor, List.of(tail.add(back), place.add(back), tip.add(back)), camera, 0.17, 0.025, SHELL, s, TINT, a);
			}
			// 2. Core: a pale slit down the shard's length.
			ribbonPath(p, cruor, List.of(tail.lerp(tip, 0.1), tip), camera, 0.035, 0.008, SHELL, s + 1, CORE, alpha);
			// 3. A dark clot at the shard's base.
			ThermalGeometry.clot(p, core, cruor, tail, 0.045 + 0.015 * random(s, 5), s + 2, spin, alpha);
			// 4. Rime flecks shed against the motion, more of them the nearer the burst.
			for (int k = 1; k <= flecks; k++) {
				double drift = 0.12 * k + 0.05 * Math.sin(time * 0.9 + k * 1.7 + s);
				Vec3 fleck = tail.subtract(dir.scale(drift * (1 + speed))).add(basis[1].scale(0.04 * Math.sin(k + i)));
				double w = 0.06 + 0.035 * random(s, 10 + k);
				card(p, rime, fleck, right, up, w, w, WISP, s + 20 + k, TINT, alpha * 0.55f * (1 - k / (flecks + 1.5f)));
			}
		}
	}

	// ── The burst ──

	/**
	 * The burst at the cue's point (the pose is already there): {@code camera} is the eye as an offset from it, the
	 * splash's radius is the packet's. The spray hangs and falls; crust plates frost in on the ground under the burst
	 * and on each body standing in the splash.
	 */
	static void splash(ClientLevel world, ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor,
			VertexConsumer rime, VertexConsumer core, Vec3 from, Vec3 camera, Vec3 right, Vec3 up, double time, float age, float alpha,
			long born, float partial) {
		if (alpha <= 0 || age >= RimeFlurryTimeline.FLAKE_END) return;
		int seed = Math.floorMod(CueSeed.of(packet, born), 113);
		double radius = Math.max(0.5, packet.radius());
		double floor = groundBelow(world, from) - from.y;

		// 1. The spray: the knot cracks into hanging rime cards, then they fall toward the ground and settle.
		double crack = RimeFlurryTimeline.crack(age), fall = RimeFlurryTimeline.fall(age);
		float spray = alpha * (float) RimeFlurryTimeline.sprayPresence(age);
		if (spray > 0.01f) {
			for (int i = 0; i < RimeFlurryTimeline.SPRAY_CARDS; i++) {
				int s = seed + i * 5;
				double bearing = random(s, 0) * Math.PI * 2, rise = random(s, 1) * 0.9 - 0.25;
				Vec3 out = new Vec3(Math.cos(bearing), rise, Math.sin(bearing)).normalize();
				Vec3 at = out.scale(radius * (0.3 + 0.35 * random(s, 2)) * crack);
				double drop = Math.max(floor + 0.05, at.y - (radius * RimeFlurryTimeline.SPRAY_FALL + 0.5) * fall);
				at = new Vec3(at.x, drop, at.z);
				double size = (0.14 + 0.12 * random(s, 3)) * (0.6 + 0.4 * crack);
				float flicker = (float) (0.85 + 0.15 * Math.sin(time * 0.9 + i * 1.7 + seed));
				// A rime card: a long diamond of frost, turned on its own angle in the view.
				double turn = random(s, 4) * Math.PI + time * 0.05;
				Vec3 a = right.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
				Vec3 b = up.scale(Math.cos(turn)).subtract(right.scale(Math.sin(turn)));
				diamond(p, cruor, at, a, b, size * 0.6, size * 1.5, SHELL, s, TINT, spray * flicker);
				card(p, rime, at.add(out.scale(0.05)), right, up, size * 0.7, size * 0.7, WISP, s + 1, TINT, spray * 0.5f);
			}
			// The knot's heart, a dark clot of cruor breaking as it opens.
			if (age < RimeFlurryTimeline.CRACK_END + 1)
				ThermalGeometry.clot(p, core, cruor, Vec3.ZERO, 0.09 * (1.2 - crack * 0.7), seed + 50, time * 0.05,
						spray * (float) (1 - crack * 0.5));
		}

		// 2. The crust on the ground under the burst: plates frost in from the edge toward the centre.
		float plates = alpha * (float) RimeFlurryTimeline.platePresence(age);
		double white = RimeFlurryTimeline.whiten(age), flake = RimeFlurryTimeline.flake(age);
		if (plates > 0.01f && floor > -GROUND_SEARCH) {
			for (int row = 0; row < 3; row++) {
				int count = row == 0 ? RimeFlurryTimeline.OUTER_PLATES : row == 1 ? RimeFlurryTimeline.INNER_PLATES : 1;
				double band = row == 0 ? 0.68 : row == 1 ? 0.32 : 0.0;
				double grown = RimeFlurryTimeline.plate(age, row);
				if (grown <= 0) continue;
				for (int k = 0; k < count; k++) {
					int s = seed + 60 + row * 10 + k;
					double bearing = (k + random(s, 0) * 0.5) * Math.PI * 2 / count + seed;
					double reach = radius * band * (0.85 + 0.3 * random(s, 1));
					Vec3 at = new Vec3(Math.cos(bearing) * reach, floor + 0.02 + row * 0.004, Math.sin(bearing) * reach);
					double size = radius * (row == 0 ? 0.3 : row == 1 ? 0.34 : 0.4) * (0.85 + 0.3 * random(s, 2));
					plate(p, cruor, rime, at, UP, bearing, size * grown, s, white, flake, plates, right, up, time);
				}
			}
		}

		// 3. The crust on each body standing in the splash, on the side facing the burst.
		if (plates > 0.01f) {
			Vec3 centre = from;
			for (LivingEntity body : world.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(radius + 1.0),
					body -> body.isAlive() && !(body instanceof Player) && !body.isInvisible())) {
				Vec3 feet = body.getPosition(partial);
				Vec3 toward = new Vec3(centre.x - feet.x, 0, centre.z - feet.z);
				if (toward.horizontalDistance() > radius + body.getBbWidth()) continue;
				toward = toward.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : toward.normalize();
				double half = body.getBbWidth() * 0.5 + 0.03;
				int s = seed + 90 + Math.floorMod(body.getId(), 31);
				for (int k = 0; k < 2; k++) {
					double height = body.getBbHeight() * (0.35 + 0.3 * k + 0.1 * random(s, k));
					Vec3 at = feet.subtract(centre).add(toward.scale(half)).add(0, height, 0)
							.add(toward.cross(UP).scale((random(s, 4 + k) - 0.5) * body.getBbWidth() * 0.6));
					double size = body.getBbWidth() * 0.38 * RimeFlurryTimeline.plate(age, k);
					plate(p, cruor, rime, at, toward, Math.atan2(toward.z, toward.x), size, s + k, white, flake, plates, right, up, time);
				}
			}
		}
	}

	/**
	 * One crust plate at {@code at}, lying flat in the plane whose normal is {@code normal}, turned by {@code bearing}:
	 * a translucent frost base, a dark crust over it and a pale core, whitening by {@code white} and lifting flakes by
	 * {@code flake}.
	 */
	private static void plate(PoseStack p, VertexConsumer cruor, VertexConsumer rime, Vec3 at, Vec3 normal, double bearing,
			double size, int seed, double white, double flake, float alpha, Vec3 right, Vec3 up, double time) {
		if (size <= 0.01) return;
		Vec3 n = normal.normalize();
		Vec3 reference = Math.abs(n.y) > 0.9 ? new Vec3(Math.cos(bearing), 0, Math.sin(bearing)) : UP;
		Vec3 a = reference.cross(n).normalize(), b = n.cross(a).normalize();
		Vec3 lift = n.scale(0.004);
		float base = alpha * (float) (0.8 - 0.3 * white);
		// The base: an angular plate of translucent frost, its four corners pulled out of square.
		Vec3[] corner = new Vec3[4];
		for (int k = 0; k < 4; k++) {
			double angle = k * Math.PI / 2 + Math.PI / 4 + (random(seed, 20 + k) - 0.5) * 0.6;
			double reach = size * (1.0 + (random(seed, 24 + k) - 0.5) * 0.5);
			corner[k] = at.add(a.scale(Math.cos(angle) * reach)).add(b.scale(Math.sin(angle) * reach * 0.85));
		}
		surface(p, cruor, corner[0], corner[1], corner[2], corner[3], SHELL, seed, lerp(TINT, CORE, white), base);
		card(p, cruor, at.add(lift), a, b, size * 1.08, size * 0.92, POOL, seed + 1, lerp(CLOT, CORE, white * 0.8),
				alpha * (float) (1 - white * 0.5));
		card(p, cruor, at.add(lift.scale(2)), a, b, size * 0.5, size * 0.42, POOL, seed + 2, CORE, alpha * (float) (0.6 + 0.4 * white));
		if (flake <= 0) return;
		for (int k = 0; k < 3; k++) {
			Vec3 off = a.scale((random(seed, k) - 0.5) * size * 1.4).add(b.scale((random(seed, k + 3) - 0.5) * size * 1.2));
			Vec3 fleck = at.add(off).add(n.scale(0.05 + flake * 0.25)).add(UP.scale(flake * 0.3 * (0.6 + random(seed, k + 6))));
			double w = 0.04 + 0.03 * random(seed, k + 9);
			card(p, rime, fleck, right, up, w, w, WISP, seed + 10 + k, TINT,
					alpha * (float) (flake * (1 - flake) * 2.2 * (0.8 + 0.2 * Math.sin(time * 0.9 + k * 1.7 + seed))));
		}
	}

	/** The top of the first solid block at or under {@code at}, within a few blocks; far below when there is none. */
	private static double groundBelow(ClientLevel world, Vec3 at) {
		if (world == null) return at.y - GROUND_SEARCH - 1;
		BlockPos.MutableBlockPos pos = BlockPos.containing(at).mutable();
		for (int i = 0; i <= GROUND_SEARCH; i++) {
			VoxelShape shape = world.getBlockState(pos).getCollisionShape(world, pos);
			if (!shape.isEmpty()) return pos.getY() + shape.max(Direction.Axis.Y);
			pos.move(0, -1, 0);
		}
		return at.y - GROUND_SEARCH - 1;
	}

	/** A diamond card: four points on the axes, {@code width} across and {@code height} tall. */
	private static void diamond(PoseStack p, VertexConsumer v, Vec3 at, Vec3 across, Vec3 along, double width, double height,
			int shape, int seed, int color, float alpha) {
		surface(p, v, at.subtract(along.scale(height)), at.add(across.scale(width)), at.add(along.scale(height)),
				at.subtract(across.scale(width)), shape, seed, color, alpha);
	}

	private static int lerp(int from, int to, double t) {
		t = Math.max(0, Math.min(1, t));
		int r = (int) Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * t);
		int g = (int) Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * t);
		int b = (int) Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
		return (r << 16) | (g << 8) | b;
	}

	private static double random(int seed, int slot) {
		return ThermalMotion.random(seed, slot);
	}

	private static Vec3[] basis(Vec3 axis) {
		Vec3 reference = Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
		Vec3 first = axis.cross(reference).normalize();
		return new Vec3[] {first, first.cross(axis).normalize()};
	}
}
