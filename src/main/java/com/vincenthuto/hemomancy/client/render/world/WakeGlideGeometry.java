package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.RadiantWakeRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Wake glide, Lux's school movement (blood moveset, stage 3). The Wake's own wings, flattened in their gliding
 * state, carry the body: the glide is Radiant Wake's, so its wings are drawn as the Wake draws them. What the glide adds
 * is what it drops: from the soles, thin streams of light fall toward the ground and fade before they reach it, four
 * at a time in staggered leavings, each a short tapering ribbon with a clot thread and a pale core. A stoop lengthens
 * them and leans them back along the travel; a pull-up shortens them and trails them low behind. On each pulse that
 * lights a body, a pale focus blooms on that body's crown with a thread of light down to it, and fades.
 *
 * <p>Timeline ({@link LuxLooksRules}, {@link WakeGlideRules}): each stream drops 0 to 6 and fades 6 to 12; a crown
 * blooms over 3 ticks and fades by 10. Points are world-axis offsets from the keyed body's feet.
 */
final class WakeGlideGeometry {
	private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	/** A stream's length while cruising, and how far below the soles it leaves. */
	private static final double STREAM_LENGTH = 1.5D, SOLE_DROP = 0.05D;

	private WakeGlideGeometry() {
	}

	static boolean handles(Form form) {
		return form == Form.WAKE_GLIDE;
	}

	/**
	 * The glide on its caster (the pose's count) or a crown on a body its pulse lit. {@code body} is the keyed entity,
	 * or null when it is out of sight.
	 */
	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha, CasterFrame frame, Entity body) {
		if (alpha <= 0) return;
		if (packet.count() == WakeGlideRules.CUE_CROWN) {
			crown(packet, p, v, camera, right, up, time, age, alpha, body == null ? 1.8D : body.getBbHeight());
			return;
		}
		// 1. The Wake's wings, in their gliding state.
		RadiantWakeGeometry.draw(new ManipulationVisualPacket(Form.RADIANT_WAKE, packet.entityId(), packet.from(), packet.to(), 1.0F,
				packet.ticks(), RadiantWakeRules.GLIDING), p, v, camera, right, up, time, age, alpha,
				new RadiantWakeGeometry.Frame(frame.bodyYaw(), frame.scale(), frame.crouching(), frame.firstPerson()));
		// 2. The streams falling from the soles.
		streams(packet, p, v, camera, time, alpha, frame);
	}

	private static void streams(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, double time, float alpha,
			CasterFrame frame) {
		double s = frame.scale();
		boolean stoop = packet.count() == WakeGlideRules.CUE_STOOP, pullUp = packet.count() == WakeGlideRules.CUE_PULL_UP;
		double length = STREAM_LENGTH * s * (stoop ? 1.6D : pullUp ? 0.6D : 1.0D);
		Vec3 travel = frame.travel();
		// How far a stream leans back along the travel over its fall: further in a stoop, low and behind in a pull-up.
		double lean = (stoop ? 0.9D : pullUp ? 0.5D : 0.35D) * s + Math.min(1.0D, packet.radius()) * 0.4D * s;
		Vec3 motion = frame.motion();
		int seed = Math.floorMod(packet.entityId() * 13, 113);
		float a = alpha * (frame.firstPerson() ? 0.7F : 1.0F);
		for (int slot = 0; slot < LuxLooksRules.STREAMS; slot++) {
			double streamAge = LuxLooksRules.streamAge(time, slot);
			long birth = LuxLooksRules.streamBirth(time, slot);
			double drop = HemoEasing.easeInCubic(WakeGlideRules.streamDrop(streamAge));
			double fade = HemoEasing.smoothstep(WakeGlideRules.streamFade(streamAge));
			if (fade >= 1.0D) continue;
			int own = Math.floorMod((int) (birth * 7 + slot * 31 + seed), 113);
			// Left and right soles in turn, a little seeded scatter; the stream stays where it left while the body flies on.
			double sideOf = (slot % 2 == 0 ? 1 : -1) * (0.1D + 0.04D * Math.sin(own)) * s;
			Vec3 sole = frame.right().scale(sideOf).add(UP.scale(-SOLE_DROP * s)).subtract(motion.scale(streamAge));
			Vec3 back = travel.scale(-lean);
			Vec3 head = sole.add(UP.scale(-length * (0.25D + 0.75D * drop))).add(back.scale(drop));
			Vec3 tail = sole.add(UP.scale(-length * 0.6D * drop)).add(back.scale(drop * 0.6D));
			if (tail.distanceToSqr(head) < 1.0E-4D) continue;
			float body = a * (float) (1.0D - fade) * (0.75F + 0.25F * (float) Math.sin(time * 0.9D + own));
			List<Vec3> path = List.of(tail, tail.lerp(head, 0.5D), head);
			ribbonPath(p, v, path, camera, 0.32D * s, 0.08D * s, RIBBON, own, WHITE, body * 0.8F);
			ribbonPath(p, v, path, camera, 0.18D * s, 0.05D * s, RIBBON, own + 1, CLOT, body * 0.9F);
			ribbonPath(p, v, path, camera, 0.12D * s, 0.03D * s, WHITE_BEAM, own + 2, CORE, body);
		}
	}

	/** A crown of light on a body the glide lit: a focus blooming over its head, a thread down to it, two motes. */
	private static void crown(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha, double height) {
		double bloom = HemoEasing.easeOutCubic(LuxLooksRules.crownBloom(age));
		double fade = HemoEasing.smoothstep(LuxLooksRules.crownFade(age));
		float a = alpha * (float) (1.0D - fade);
		if (a <= 0) return;
		int seed = Math.floorMod(packet.entityId() * 17 + 5, 113);
		Vec3 top = UP.scale(height + 0.35D + 0.15D * fade);
		double size = 0.6D + 0.6D * bloom;
		card(p, v, top, right, up, size, size, FOCUS, seed, WHITE, a);
		card(p, v, top, right, up, size * 0.5D, size * 0.5D, FOCUS, seed + 1, CORE, a);
		stream(p, v, top, UP.scale(height + 0.02D), camera, 0.09D, 0.03D, time * 0.2D + seed, WHITE_BEAM, seed + 2, CORE, a * 0.8F);
		for (int i = 0; i < 2; i++) {
			double angle = i * Math.PI + seed;
			Vec3 mote = top.add(new Vec3(Math.cos(angle) * 0.22D, -0.1D + age * 0.03D, Math.sin(angle) * 0.22D));
			card(p, v, mote, right, up, 0.18D, 0.18D, FOCUS, seed + 3 + i, CORE, a * 0.8F);
		}
	}
}
