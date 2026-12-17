package com.vincenthuto.hemomancy.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.model.item.LivingHarpoonModel;
import com.vincenthuto.hemomancy.client.render.item.harbinger.LivingHarpoonItemRenderer;
import com.vincenthuto.hemomancy.client.render.world.HarpoonChainRenderer;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Living Harpoon's thrown head (2026-12-10): the harpoon model's own head part (shank, collar and bearded blade) on
 * its own, at {@link HarpoonChainRenderer#HEAD_SCALE}, set where {@link HarpoonChainRenderer#frame} puts it: on its
 * heading in flight and in a wall, buried point-first in the near flank of a body it holds, edge and beard down. The
 * chain to its shank is drawn by {@link HarpoonChainRenderer}.
 */
public class HarpoonHeadRenderer extends EntityRenderer<HarpoonHeadEntity> {
	private static final RenderType BASE = RenderType.entityCutoutNoCull(LivingHarpoonItemRenderer.TEXTURE);
	private final LivingHarpoonModel model;

	public HarpoonHeadRenderer(EntityRendererProvider.Context context) {
		super(context);
		model = new LivingHarpoonModel(context.bakeLayer(LivingHarpoonModel.LAYER));
		shadowRadius = 0.0F;
	}

	@Override
	public boolean shouldRender(HarpoonHeadEntity head, Frustum frustum, double camX, double camY, double camZ) {
		// The head is small and may sit inside a body; draw it whenever it is near enough to be seen at all.
		return head.distanceToSqr(camX, camY, camZ) < 128 * 128;
	}

	@Override
	public void render(HarpoonHeadEntity head, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers,
			int light) {
		HarpoonChainRenderer.Frame frame = HarpoonChainRenderer.frame(head, partialTick);
		Vec3 offset = frame.tip().subtract(head.getPosition(partialTick));
		Vec3 d = frame.direction();
		poses.pushPose();
		poses.translate(offset.x, offset.y, offset.z);
		poses.mulPose(attitude(d));
		poses.scale(HarpoonChainRenderer.HEAD_SCALE, HarpoonChainRenderer.HEAD_SCALE, HarpoonChainRenderer.HEAD_SCALE);
		poses.translate(-LivingHarpoonModel.AXIS_X / 16F, -LivingHarpoonModel.TIP_Y / 16F, -LivingHarpoonModel.AXIS_Z / 16F);
		model.renderHead(poses, buffers.getBuffer(BASE), light, OverlayTexture.NO_OVERLAY, -1);
		poses.popPose();
		super.render(head, yaw, partialTick, poses, buffers, light);
	}

	/**
	 * The model's head points along its -Y; turn that onto the heading, then roll it about the heading so the bearded
	 * edge hangs down and the straight back rides up: in flight the beard trails under the point, and when the head sets
	 * the point goes in first with the beard behind it to catch.
	 */
	static Quaternionf attitude(Vec3 heading) {
		Vector3f d = new Vector3f((float) heading.x, (float) heading.y, (float) heading.z).normalize();
		Quaternionf turn = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), d);
		// Down, square to the heading; straight up or down, any level way will do.
		Vector3f down = new Vector3f(0, -1, 0).fma(d.y, d);
		if (down.lengthSquared() < 1.0E-4F) down.set(1, 0, 0).fma(-d.x, d);
		down.normalize();
		Vector3f edge = turn.transform(new Vector3f(0, 0, LivingHarpoonModel.EDGE_Z));
		float roll = (float) Math.atan2(new Vector3f(edge).cross(down).dot(d), edge.dot(down));
		return new Quaternionf().rotationAxis(roll, d).mul(turn);
	}

	@Override
	public ResourceLocation getTextureLocation(HarpoonHeadEntity head) {
		return LivingHarpoonItemRenderer.TEXTURE;
	}
}
