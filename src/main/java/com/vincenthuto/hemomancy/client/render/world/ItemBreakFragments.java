package com.vincenthuto.hemomancy.client.render.world;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.phys.Vec3;

/** The quarter-sprite fragments used by item breaking, with caller-controlled motion. */
public final class ItemBreakFragments {
	public static final RenderType TYPE = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);

	private ItemBreakFragments() {}

	public static void draw(PoseStack.Pose pose, VertexConsumer consumer, Quaternionf facing, Vec3 at,
			float half, TextureAtlasSprite sprite, float u, float v) {
		float left = sprite.getU(u / 4.0F), right = sprite.getU((u + 1.0F) / 4.0F);
		float top = sprite.getV(v / 4.0F), bottom = sprite.getV((v + 1.0F) / 4.0F);
		vertex(pose, consumer, facing, at, -half, -half, left, bottom);
		vertex(pose, consumer, facing, at, -half, half, left, top);
		vertex(pose, consumer, facing, at, half, half, right, top);
		vertex(pose, consumer, facing, at, half, -half, right, bottom);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, Quaternionf facing, Vec3 at,
			float x, float y, float u, float v) {
		Vector3f point = new Vector3f(x, y, 0.0F).rotate(facing).add((float) at.x, (float) at.y, (float) at.z);
		consumer.addVertex(pose, point.x(), point.y(), point.z()).setColor(255, 255, 255, 255)
				.setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
