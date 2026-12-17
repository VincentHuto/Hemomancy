package com.vincenthuto.hemomancy.client.render.layer.mob.endgame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.model.entity.boss.endgame.VesperTheEveningStarModel;
import com.vincenthuto.hemomancy.client.render.entity.boss.endgame.VesperTheEveningStarRenderer;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperEveningStarPresentationRules;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheEveningStarEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws the flame cores and translucent mist only after the reveal. */
public final class VesperBurningCrownLayer extends RenderLayer<VesperTheEveningStarEntity, VesperTheEveningStarModel> {
	private static final RenderType MIST = RenderType.entityTranslucent(VesperTheEveningStarRenderer.TEXTURE);
	private static final RenderType FIRE = RenderType.entityCutoutNoCull(VesperTheEveningStarRenderer.TEXTURE);

	public VesperBurningCrownLayer(RenderLayerParent<VesperTheEveningStarEntity, VesperTheEveningStarModel> parent) {
		super(parent);
	}

	@Override
	public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight,
			VesperTheEveningStarEntity entity, float limbSwing, float limbSwingAmount,
			float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
		if (entity.isInvisible() || !VesperEveningStarPresentationRules.shouldRenderBurningCrown(
				entity.isHoodRemoved(), entity.getHoodRemovalTick(), entity.isAwaitingAbsorption())) return;
		getParentModel().renderBurningCrown(poseStack, buffer, MIST, FIRE, packedLight, OverlayTexture.NO_OVERLAY);
	}
}
