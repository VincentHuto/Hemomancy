package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.item.harbinger.HeldWeaponPose;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxLooksRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Reveal, Hematic Flare's R cast (blood moveset, stage 3): Form {@code FLARE} sent as a line, from the caster's eye
 * to the first block in the look's way, where the Flare's old cue was a point. A harmless line, so nothing in it
 * flashes like a hit: a pale core races out to the end in two ticks, a wide soft shell of light settles round it, beads
 * of light stand along it like a lit wick, and it lifts away in wisps as it fades. Drawn on the Lux flow material from
 * the caster's drawn Staff head (the cue starts at the eye); the caster's own view drops the stretch nearest the eye.
 * Widths are quad half-widths: the material shows a ribbon as a filament about a fifth of that inside a faint skirt.
 */
final class FlareRevealGeometry {
	private static final int CORE = 0xFFD2C4;
	private static final Vec3 UP = new Vec3(0, 1, 0);
	/** Ticks for the core to reach the line's end, and the stretch the caster's own view leaves out. */
	private static final double RACE_TICKS = 2.0D, NEAR_EYE = 1.2D, NEAR_HAND = 0.3D;
	/** How far apart the beads stand along the line. */
	private static final double BEAD_GAP = 1.6D;
	/** How near a player's eye must be to the cue's start to be its caster, and how far their Staff head may stand. */
	private static final double OWNER_REACH = 0.6D, ROOT_REACH = 2.0D;

	private FlareRevealGeometry() {
	}

	/** Whether a {@code FLARE} cue is the Reveal's line rather than a point flare. */
	static boolean line(ManipulationVisualPacket packet) {
		return packet.to().distanceToSqr(packet.from()) > 0.25D;
	}

	/**
	 * Where the line leaves its caster, as an offset from the cue's start (the eye): the drawn Staff head of the player
	 * whose eye it left, else their drawn palm; zero when no player stands there.
	 */
	private static Vec3 root(Vec3 eye) {
		// No client (a geometry test draws the cue bare): nothing to root on.
		Minecraft minecraft = Minecraft.getInstance();
		var level = minecraft == null ? null : minecraft.level;
		if (level == null) return Vec3.ZERO;
		for (Player player : level.players()) {
			if (player.getEyePosition(AnimationTime.partialTick()).distanceToSqr(eye) > OWNER_REACH * OWNER_REACH) continue;
			Vec3 head = HeldWeaponPose.top(player, player.getMainArm(), player.getMainHandItem());
			if (head == null || head.distanceToSqr(eye) > ROOT_REACH * ROOT_REACH)
				head = CellHandStreams.palm(player, player.getMainArm() == HumanoidArm.LEFT, AnimationTime.partialTick());
			return head != null && head.distanceToSqr(eye) < ROOT_REACH * ROOT_REACH ? head.subtract(eye) : Vec3.ZERO;
		}
		return Vec3.ZERO;
	}

	static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
			double time, float age, float alpha, int seed) {
		if (alpha <= 0) return;
		Vec3 root = root(packet.from());
		Vec3 end = packet.to().subtract(packet.from()).subtract(root);
		double length = end.length();
		if (length < 1.0E-3D) return;
		Vec3 dir = end.scale(1.0D / length);
		double life = Math.max(1, packet.ticks());
		double race = HemoEasing.easeOutCubic(LuxLooksRules.phase(age, 0.0D, RACE_TICKS));
		double fade = HemoEasing.smoothstep(LuxLooksRules.phase(age, life * 0.45D, life));
		float body = alpha * (float) (1.0D - fade);
		// The caster's own view: rooted on the Staff, only the stretch in the hand is dropped; unrooted, the eye's.
		double near = camera.lengthSqr() < 0.09D ? Math.min(length * 0.5D, root.lengthSqr() < 1.0E-8D ? NEAR_EYE : NEAR_HAND) : 0.0D;
		Vec3 start = root.add(dir.scale(near)), tip = root.add(dir.scale(Math.max(near, length * race)));
		// 0. The spark the line leaves from, there from the first frame, before the core has raced out.
		double spark = 0.6D * (1.0D - LuxLooksRules.phase(age, RACE_TICKS, life * 0.45D)) + 0.2D;
		card(p, v, start, right, up, spark, spark, FOCUS, seed + 6, CORE, body * 0.8F);
		if (tip.distanceToSqr(start) < 1.0E-4D) return;

		// 1. The shell: wide and soft, lifting a little as it fades.
		List<Vec3> shell = new ArrayList<>(9);
		for (int i = 0; i <= 8; i++) shell.add(start.lerp(tip, i / 8.0D).add(UP.scale(fade * 0.3D * Math.sin(i / 8.0D * Math.PI))));
		ribbonPath(p, v, shell, camera, packet.radius() * 0.9D * (1.0D + fade), packet.radius() * 0.6D * (1.0D + fade), RIBBON, seed,
				WHITE, body * 0.55F);
		// 2. The core: racing out, then holding.
		stream(p, v, start, tip, camera, 0.2D * (1.0D - fade * 0.5D), 0.03D, time * 0.2D + seed, WHITE_BEAM, seed + 1, CORE, body);
		stream(p, v, start.add(UP.scale(-0.04D)), tip.add(UP.scale(-0.04D)), camera, 0.09D, 0.05D, time * 0.25D + seed, RIBBON, seed + 2, CRIMSON,
				body * 0.7F);
		// 3. Beads along the line, lit as the core passes them; wisps lifting off them as it fades.
		int beads = (int) Math.floor((length - near) / BEAD_GAP);
		for (int i = 1; i <= beads; i++) {
			double at = near + i * BEAD_GAP;
			if (at > length * race) break;
			Vec3 bead = root.add(dir.scale(at));
			double flicker = 0.85D + 0.2D * Math.sin(time * 0.8D + i * 1.9D + seed);
			card(p, v, bead, right, up, 0.45D * flicker, 0.45D * flicker, FOCUS, seed + 10 + i, WHITE, body * 0.8F);
			if (fade > 0) card(p, v, bead.add(UP.scale(0.15D + fade * 0.5D)), right, up, 0.16D, 0.3D, WISP, seed + 40 + i, WHITE,
					alpha * (float) (fade * (1.0D - fade)) * 1.6F);
		}
		// 4. Where the line ends: a soft pool of light on whatever stopped it.
		card(p, v, tip, right, up, 1.0D * (0.5D + 0.5D * race), 1.0D * (0.5D + 0.5D * race), FOCUS, seed + 5, WHITE, body * 0.7F);
	}
}
