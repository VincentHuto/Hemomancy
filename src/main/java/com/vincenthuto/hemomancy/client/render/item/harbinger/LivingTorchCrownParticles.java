package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingTorchModel;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Small, short-lived flame sprites simulated in the crown's own frame. */
final class LivingTorchCrownParticles {
	private static final int FLAME_FRAMES = 32;
	private static final float PARTICLE_LIFETIME = 8.0F;
	private static final RenderType FLAME = RenderType.entityTranslucentEmissive(
			Hemomancy.rloc("textures/block/crimson_flames.png"));

	private LivingTorchCrownParticles() {
	}

	static void render(PoseStack poseStack, MultiBufferSource buffers) {
		VertexConsumer vertices = buffers.getBuffer(FLAME);
		PoseStack.Pose pose = poseStack.last();
		double ticks = AnimationTime.itemMillis() / 50.0;
		int count = Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL ? 2 : 4;
		for (int i = 0; i < count; i++) {
			double time = ticks + i * 2.0;
			long cycle = Mth.lfloor(time / PARTICLE_LIFETIME);
			float age = (float) (time - cycle * PARTICLE_LIFETIME) / PARTICLE_LIFETIME;
			float angle = (float) ((cycle & 15) * 0.71 + i * Math.PI / 2.0);
			float radius = 0.025F + age * 0.045F;
			float x = Mth.cos(angle) * radius;
			float z = Mth.sin(angle) * radius;
			float y = LivingTorchModel.EMBER_EMITTER_Y - 0.035F + age * 0.15F;
			float halfWidth = Mth.lerp(age, 0.095F, 0.043F);
			float height = Mth.lerp(age, 0.20F, 0.12F);
			int frame = Math.floorMod(Mth.lfloor(time) + i * 7 + 16, FLAME_FRAMES);
			float v0 = (frame + 0.001F) / FLAME_FRAMES;
			float v1 = (frame + 0.999F) / FLAME_FRAMES;
			int alpha = (int) (220 * Mth.sin(age * Mth.PI));
			// Cross the sprites so the flame reads from either side of the three prongs.
			quad(vertices, pose, x, y, z, halfWidth, 0.0F, height, v0, v1, alpha);
			quad(vertices, pose, x, y, z, 0.0F, halfWidth, height, v0, v1, alpha);
		}
	}

	private static void quad(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z,
			float dx, float dz, float height, float v0, float v1, int alpha) {
		vertex(vertices, pose, x - dx, y, z - dz, 0.0F, v1, alpha);
		vertex(vertices, pose, x + dx, y, z + dz, 1.0F, v1, alpha);
		vertex(vertices, pose, x + dx, y + height, z + dz, 1.0F, v0, alpha);
		vertex(vertices, pose, x - dx, y + height, z - dz, 0.0F, v0, alpha);
	}

	private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y, float z,
			float u, float v, int alpha) {
		vertices.addVertex(pose, x, y, z).setColor(255, 255, 255, alpha).setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}

