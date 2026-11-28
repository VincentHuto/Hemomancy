package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.data.GlacialCourseClientState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Glacial Course (Congeatio's movement, blood moveset stage 3): blood runs cold out of the legs and lays the road
 * the caster slides on. Back to front: (1) the track, a ground-hugging translucent ribbon of frozen cruor through the
 * last twelve foot positions over a dark clot underside; (2) the heel spray, rime cards thrown off the trailing foot
 * against the motion; (3) sinew, three frost strands creeping from the planted foot to the knee on the heartbeat;
 * (4) the knot of ice forming under the leading foot, which runs ahead while the hold paves; (5) on a kick-off, a skid
 * flare at the heel and a dent of frost on the kicked body's side, nothing shattering (the spars are the Bloom's).
 * Points are world-axis offsets from the caster's feet. In first person only the ice ahead of the feet is drawn: the
 * spray's rime powder, a step from the eye, reads as dark squares over the road. With no caster (a Loom echo) the course runs from the cue's start to its end.
 */
final class GlacialCourseGeometry {
	private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = CasterFrame.UP;
	private static final int SHELL = ThermalGeometry.FROST_STRAND, SOLID = 3;

	/** What the client knows of the course beyond its cue. Points are offsets from the caster's feet. */
	record Trail(List<Vec3> feet, double sinceKick, Vec3 kicked, double kickedWidth, double kickedHeight, double sinceEnd,
			boolean paving) {
	}

	private GlacialCourseGeometry() {
	}

	static boolean handles(Form form) {
		return form == Form.GLACIAL_COURSE;
	}

	/**
	 * The trail of {@code source}'s course as this client saw it, its feet sampled this tick. {@code from} is where the
	 * pose stands (the caster's feet, or the echo's start); {@code time} is the game time.
	 */
	static Trail trail(ClientLevel world, ManipulationVisualPacket packet, Entity source, Vec3 from, double time, float partial) {
		if (source == null || world == null) {
			// A Loom echo: a straight course from the cue's start toward its end, laid over the cue's first ticks.
			Vec3 to = packet.to().subtract(packet.from());
			List<Vec3> feet = new ArrayList<>(GlacialCourseTimeline.TRACK_POINTS);
			for (int i = 0; i < GlacialCourseTimeline.TRACK_POINTS; i++) feet.add(to.scale(i / (double) GlacialCourseTimeline.TRACK_POINTS));
			return new Trail(feet, -1, null, 0, 0, -1, false);
		}
		long now = world.getGameTime();
		GlacialCourseClientState.sample(source, now);
		GlacialCourseClientState.Run run = GlacialCourseClientState.run(source.getId());
		if (run == null) return new Trail(List.of(), -1, null, 0, 0, -1, false);
		List<Vec3> feet = new ArrayList<>();
		for (Vec3 at : run.feet()) feet.add(at.subtract(from));
		double sinceKick = run.kickAt() < 0 ? -1 : time - run.kickAt();
		Vec3 kicked = null;
		double width = 0, height = 0;
		Entity body = run.kickBody() < 0 ? null : world.getEntity(run.kickBody());
		if (body != null && sinceKick >= 0 && sinceKick < GlacialCourseTimeline.KICK_TICKS) {
			kicked = body.getPosition(partial).subtract(from);
			width = body.getBbWidth();
			height = body.getBbHeight();
		}
		return new Trail(feet, sinceKick, kicked, width, height, run.endedAt() < 0 ? -1 : time - run.endedAt(), run.paving());
	}

	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor, VertexConsumer rime, VertexConsumer core,
			Vec3 camera, Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, Trail trail) {
		if (alpha <= 0) return;
		int seed = Math.floorMod(packet.entityId() * 37 + 11, 113);
		double s = frame.scale();
		boolean echo = packet.entityId() < 0;
		Vec3 travel = echo && !trail.feet().isEmpty()
				? flat(trail.feet().getLast().subtract(trail.feet().getFirst()), frame.forward()) : frame.travel();
		Vec3 side = travel.cross(UP).normalize();
		double fray = GlacialCourseTimeline.fray(trail.sinceEnd());
		double bloom = GlacialCourseTimeline.bloom(age);
		float pulse = (float) GlacialCourseTimeline.heartbeat(time);
		float body = alpha * (float) (1 - fray * 0.85);
		Vec3 here = echo ? echoHead(trail, age) : Vec3.ZERO;

		// 1. The track: frozen cruor laid through the last foot positions, a dark clot underneath and frost over it.
		List<Vec3> track = new ArrayList<>(trail.feet());
		if (echo) track = echoTrack(trail, age);
		else track.add(Vec3.ZERO);
		if (frame.firstPerson()) {
			track = new ArrayList<>(5);
			for (int i = 0; i <= 4; i++) track.add(travel.scale((GlacialCourseTimeline.FIRST_PERSON_NEAR
					+ (GlacialCourseTimeline.FIRST_PERSON_FAR - GlacialCourseTimeline.FIRST_PERSON_NEAR) * i / 4.0) * s));
		}
		float laid = alpha * (float) (1 - fray);
		strip(p, cruor, track, 0.32 * s, 0.012, SOLID, seed, CLOT, laid * 0.6f);
		strip(p, cruor, track, 0.4 * s, 0.022, SHELL, seed + 1, TINT, laid * 0.8f);
		strip(p, cruor, track, 0.1 * s, 0.026, SHELL, seed + 2, CORE, laid * (0.6f + 0.3f * pulse));

		// 2. The heel spray: rime cards thrown off the trailing foot against the motion; on the fray it drifts up.
		Vec3 heel = here.subtract(travel.scale(0.22 * s)).add(side.scale(-0.12 * s)).add(UP.scale(0.06 * s));
		double speed = Math.min(1.5, frame.speed() * 2 + 0.4);
		for (int k = 0; !frame.firstPerson() && k < GlacialCourseTimeline.SPRAY_CARDS; k++) {
			double drift = (k + (time * 0.35 + random(seed, k)) % 1.0) / GlacialCourseTimeline.SPRAY_CARDS;
			Vec3 at = heel.subtract(travel.scale(drift * 0.9 * s * speed))
					.add(side.scale((random(seed, k + 10) - 0.5) * 0.35 * s))
					.add(UP.scale((0.04 + drift * 0.25 + fray * 0.4) * s));
			double w = (0.05 + 0.05 * random(seed, k + 20)) * s * (1 + fray * 0.6);
			float flicker = (float) (0.8 + 0.2 * Math.sin(time * 0.9 + k * 1.7 + seed));
			card(p, rime, at, right, up, w, w * 0.8, WISP, seed + 30 + k, TINT, body * 0.6f * flicker * (float) (1 - drift * 0.6));
		}

		// 3. Sinew: three frost strands creeping from the planted foot up to the knee, on the heartbeat (third person only).
		if (!frame.firstPerson() && !echo) {
			double creep = GlacialCourseTimeline.creep(age);
			Vec3 ankle = travel.scale(0.18 * s).add(side.scale(0.12 * s)).add(UP.scale(0.06 * s));
			Vec3 knee = ankle.add(UP.scale((frame.crouching() ? 0.36 : 0.44) * s)).add(travel.scale(0.08 * s));
			int tint = lerp(TINT, CORE, fray);
			for (int strand = 0; strand < GlacialCourseTimeline.STRANDS; strand++) {
				List<Vec3> path = new ArrayList<>(7);
				double[] widths = new double[7];
				for (int i = 0; i <= 6; i++) {
					double t = creep * i / 6.0;
					double angle = t * 5 + strand * Math.PI * 2 / 3 + time * 0.08;
					double radius = 0.05 * s * (1 - t * 0.4);
					path.add(ankle.lerp(knee, t).add(travel.scale(Math.cos(angle) * radius)).add(side.scale(Math.sin(angle) * radius)));
					// Three segments, thinning: 0.07, 0.05, 0.035 of the body, swelling on the beat.
					double segment = i < 2 ? 0.07 : i < 5 ? 0.05 : 0.035;
					widths[i] = segment * 0.45 * s * (1 + 0.3 * pulse) * (1 + fray);
				}
				float strandAlpha = body * (0.8f + 0.2f * (float) Math.sin(time * 0.9 + strand * 1.7 + seed));
				ribbonPath(p, cruor, path, camera, widths, SHELL, seed + 40 + strand, tint, strandAlpha);
			}
		}

		// 4. The knot of ice under the leading foot, and ahead of it while the hold paves.
		Vec3 toe = frame.firstPerson() ? travel.scale(GlacialCourseTimeline.FIRST_PERSON_NEAR * s).add(UP.scale(0.02))
				: here.add(travel.scale(0.3 * s)).add(side.scale(0.1 * s)).add(UP.scale(0.02));
		double knot = bloom * (1 - fray);
		if (knot > 0.01) {
			ground(p, cruor, toe, (0.32 + 0.08 * pulse) * s * knot, POOL, seed + 50, TINT, (float) knot * alpha);
			if (!frame.firstPerson()) ThermalGeometry.clot(p, core, cruor, toe.add(UP.scale(0.03 * s)), 0.05 * s * knot, seed + 51,
					time * 0.04, alpha * (float) knot);
			if (trail.paving()) for (int k = 1; k <= 2; k++) {
				Vec3 ahead = toe.add(travel.scale(k * 0.6 * s));
				float lay = alpha * (float) (knot * (0.7 - 0.25 * k) * (0.8 + 0.2 * Math.sin(time * 0.5 + k)));
				ground(p, cruor, ahead, 0.4 * s, POOL, seed + 52 + k, TINT, lay);
			}
		}

		// 5. The kick-off: a skid flare at the heel and a dent of frost on the body it sprang from.
		double kick = GlacialCourseTimeline.kick(trail.sinceKick());
		if (kick > 0) {
			Vec3 skid = here.subtract(travel.scale(0.15 * s)).add(UP.scale(0.08 * s));
			for (int k = -1; k <= 1; k++) {
				Vec3 out = travel.scale(-1).add(side.scale(k * 0.55)).normalize();
				Vec3 tip = skid.add(out.scale(0.55 * s * kick)).add(UP.scale(0.15 * s * kick));
				ribbonPath(p, cruor, List.of(skid, skid.lerp(tip, 0.5).add(UP.scale(0.05 * s)), tip), camera,
						0.09 * s, 0.01 * s, SHELL, seed + 60 + k, TINT, alpha * (float) Math.min(1, kick));
				ribbonPath(p, cruor, List.of(skid, tip), camera, 0.02 * s, 0.004 * s, SHELL, seed + 63 + k, CORE,
						alpha * (float) Math.min(1, kick));
			}
			card(p, rime, skid.add(UP.scale(0.1 * s)), right, up, 0.3 * s * kick, 0.22 * s * kick, WISP, seed + 66, TINT,
					alpha * 0.7f * (float) Math.min(1, kick));
			if (trail.kicked() != null) dent(p, cruor, trail, here, seed + 70, alpha * (float) Math.min(1, kick), kick);
		}
	}

	/** The frost dent on the kicked body's side toward the caster: a translucent plate and a dark crust over it. */
	private static void dent(PoseStack p, VertexConsumer cruor, Trail trail, Vec3 here, int seed, float alpha, double kick) {
		Vec3 toward = flat(here.subtract(trail.kicked()), new Vec3(1, 0, 0));
		Vec3 across = toward.cross(UP).normalize();
		Vec3 at = trail.kicked().add(toward.scale(trail.kickedWidth() * 0.5 + 0.03)).add(UP.scale(trail.kickedHeight() * 0.45));
		double size = trail.kickedWidth() * 0.42 * Math.min(1, kick * 1.2);
		card(p, cruor, at, across, UP, size, size * 1.3, SHELL, seed, TINT, alpha * 0.8f);
		card(p, cruor, at.add(toward.scale(0.005)), across, UP, size * 0.9, size * 1.15, POOL, seed + 1, CLOT, alpha);
		card(p, cruor, at.add(toward.scale(0.01)), across, UP, size * 0.4, size * 0.5, POOL, seed + 2, CORE, alpha);
	}

	/** A flat strip lying on the ground through {@code points}, {@code lift} above them, its width thinning toward the oldest. */
	private static void strip(PoseStack p, VertexConsumer v, List<Vec3> points, double width, double lift, int shape, int seed,
			int color, float alpha) {
		if (points.size() < 2 || alpha <= 0) return;
		Vec3 previousLeft = null, previousRight = null;
		for (int i = 0; i < points.size(); i++) {
			Vec3 at = points.get(i).add(0, lift, 0);
			Vec3 tangent = points.get(Math.min(i + 1, points.size() - 1)).subtract(points.get(Math.max(0, i - 1)));
			Vec3 flatTangent = new Vec3(tangent.x, 0, tangent.z);
			if (flatTangent.lengthSqr() < 1e-6) continue;
			Vec3 across = flatTangent.normalize().cross(UP).scale(width * GlacialCourseTimeline.trackWidth(i, points.size()));
			Vec3 left = at.subtract(across), right = at.add(across);
			if (previousLeft != null) surface(p, v, previousLeft, left, right, previousRight, shape, seed + i, color, alpha);
			previousLeft = left;
			previousRight = right;
		}
	}

	/** Where the echo's caster stands {@code age} ticks into its course. */
	private static Vec3 echoHead(Trail trail, double age) {
		List<Vec3> feet = trail.feet();
		if (feet.isEmpty()) return Vec3.ZERO;
		double t = Math.min(1, age / GlacialCourseTimeline.GLIDE_END);
		return feet.getFirst().lerp(feet.getLast(), t);
	}

	/** The echo's track so far: from its start to where its caster stands now. */
	private static List<Vec3> echoTrack(Trail trail, double age) {
		List<Vec3> track = new ArrayList<>();
		Vec3 head = echoHead(trail, age);
		if (trail.feet().isEmpty()) return track;
		Vec3 start = trail.feet().getFirst();
		for (int i = 0; i <= 8; i++) track.add(start.lerp(head, i / 8.0));
		return track;
	}

	private static Vec3 flat(Vec3 v, Vec3 fallback) {
		Vec3 f = new Vec3(v.x, 0, v.z);
		return f.lengthSqr() < 1e-6 ? fallback : f.normalize();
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
}
