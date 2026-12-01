package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * The People's Steeple's cleansing ghostflame, drawn with the thermal flame shader's ghost palette (shape 40): white
 * edges over pale-blue hearts, ash grey where the tongues thin. Tongues lick up the blade while it burns, stand on the
 * ground where a burning heavy blow struck, and shed the mod's embers in the same pale white with tumbling ash.
 */
public final class SteepleFlames {
	/**
	 * The ghostflame's shape on the flame shader. Kept far above the shared material shapes (0 to 15), which the school
	 * impact layers also draw on the flame material and expect to burn crimson.
	 */
	static final int GHOST = 40;
	/** The ghost palette's soft ground glow. */
	private static final int GHOST_GLOW = 41;
	private static final int WHITE = 0xFFFFFF;
	private static final ParticleColor EMBER = new ParticleColor(214, 232, 255);
	/** Blockbench heights of the blade, from the heel to below the spire's apex, and the grip the model hangs from. */
	private static final float BLADE_FROM = 21, BLADE_TO = 62, ANCHOR = 12;
	private static final int BLADE_TONGUES = 13;

	private SteepleFlames() {
	}

	/**
	 * Tongues up both edges of the blade, in the Steeple model's own space (pixels, blade toward -y). {@code strength}
	 * (0 to 1) shrinks them as the flame burns down.
	 */
	public static void blade(PoseStack poses, MultiBufferSource buffers, double time, float strength) {
		if (strength <= 0) return;
		ThermalRenderTypes.begin(time);
		VertexConsumer vertices = buffers.getBuffer(ThermalRenderTypes.FLAME);
		poses.pushPose();
		poses.scale(1 / 16F, 1 / 16F, 1 / 16F);
		Vec3 up = new Vec3(0, -1, 0);
		float size = .55F + .45F * strength;
		for (int i = 0; i < BLADE_TONGUES; i++) {
			float t = (float) i / (BLADE_TONGUES - 1);
			double y = -(Mth.lerp(t, BLADE_FROM, BLADE_TO) - ANCHOR);
			// The blade narrows toward the spire, and the tongues with it.
			double half = Mth.lerp(t, 4.2, 2.0);
			double height = (10.0 - t * 4.0) * size * (1 + .14 * Math.sin(time * .21 + i * 1.7));
			double width = (2.8 - t * 1.0) * size;
			float alpha = (.72F + .2F * (float) Math.sin(time * .13 + i)) * Mth.clamp(strength * 1.6F, .35F, 1);
			int seed = i * 37 + 11;
			for (int side = -1; side <= 1; side += 2) {
				Vec3 root = new Vec3(side * half, y - height * .35, 0);
				LuxUmbraGeometry.card(poses, vertices, root.add(0, -height * .75, 0), new Vec3(0, 0, 1), up, width,
						height, GHOST, seed + side, WHITE, alpha);
				LuxUmbraGeometry.card(poses, vertices, root.add(0, -height * .75, 0), new Vec3(1, 0, 0), up, width * .7,
						height * .85, GHOST, seed + side * 5, WHITE, alpha * .8F);
			}
		}
		poses.popPose();
	}

	/** A ground patch, in the entity's own space (blocks): a ring of tongues round a taller middle, dying as it ages. */
	public static void ground(PoseStack poses, MultiBufferSource buffers, Vec3 camera, Vec3 at, double time,
			float life, int seed) {
		float fade = life < .15F ? life / .15F : life > .7F ? (1 - life) / .3F : 1;
		if (fade <= 0) return;
		ThermalRenderTypes.begin(time);
		VertexConsumer vertices = buffers.getBuffer(ThermalRenderTypes.STEADY_FLAME);
		Vec3 toCamera = camera.subtract(at);
		Vec3 right = new Vec3(-toCamera.z, 0, toCamera.x).normalize();
		if (right.lengthSqr() < 1e-6) right = new Vec3(1, 0, 0);
		Vec3 up = new Vec3(0, 1, 0);
		double tall = .9 * fade;
		LuxUmbraGeometry.card(poses, vertices, new Vec3(0, tall * .75, 0), right, up, .38 * fade, tall, GHOST, seed,
				WHITE, .9F * fade);
		for (int i = 0; i < 5; i++) {
			double angle = i * Mth.TWO_PI / 5 + seed;
			double h = tall * (.45 + .1 * Math.sin(time * .1 + i));
			Vec3 root = new Vec3(Math.cos(angle) * .55, 0, Math.sin(angle) * .55);
			LuxUmbraGeometry.card(poses, vertices, root.add(0, h * .75, 0), right, up, .22 * fade, h, GHOST,
					seed + 3 + i * 7, WHITE, .75F * fade);
		}
		LuxUmbraGeometry.ground(poses, vertices, new Vec3(0, .02, 0), .9 * fade, GHOST_GLOW, seed + 1, 0xFFFFFF, .45F * fade);
	}

	/** Sheds a few embers and flakes of ash from {@code at}, thrown along {@code motion}. */
	public static void shed(ClientLevel level, Vec3 at, Vec3 motion, int embers, int ash) {
		RandomSource random = level.getRandom();
		for (int i = 0; i < embers; i++) {
			level.addParticle(HemoParticleData.emberSpark(EMBER, .035F + random.nextFloat() * .03F, .9F,
							10 + random.nextInt(8)),
					at.x + (random.nextDouble() - .5) * .15, at.y + (random.nextDouble() - .5) * .15,
					at.z + (random.nextDouble() - .5) * .15, motion.x * .3, .02 + random.nextDouble() * .04,
					motion.z * .3);
		}
		for (int i = 0; i < ash; i++) {
			level.addParticle(HemoParticleData.steepleAsh(), at.x, at.y, at.z,
					motion.x * .25 + (random.nextDouble() - .5) * .04, .01 + random.nextDouble() * .03,
					motion.z * .25 + (random.nextDouble() - .5) * .04);
		}
	}
}
