package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.model.item.LivingBladeMorphModel;
import com.vincenthuto.hemomancy.client.model.item.LivingBladeMorphPose;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the Living Blade on its morph rig, recurving between tame and untamed when it is toggled. */
public class LivingBladeItemRenderer extends BlockEntityWithoutLevelRenderer {
	private final LivingBladeMorphModel model = new LivingBladeMorphModel();
	private final LivingBladeMorphPose pose = new LivingBladeMorphPose();

	public LivingBladeItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
		super(dispatcher, models);
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffers,
			int light, int overlay) {
		if (!(stack.getItem() instanceof LivingBladeItem)) {
			return;
		}
		boolean untamed = LivingBladeItem.isUnleashed(stack);
		ClientLevel level = Minecraft.getInstance().level;
		float sinceToggle = Float.POSITIVE_INFINITY;
		long toggled = LivingBladeItem.toggledAt(stack);
		if (level != null && toggled != LivingBladeItem.NEVER_TOGGLED) {
			sinceToggle = (AnimationTime.gameTime(level) - toggled) / 20.0F;
		}
		model.pose(pose.sample(untamed, sinceToggle, AnimationTime.itemMillis() / 1000.0));

		ms.pushPose();
		ms.mulPose(Axis.XP.rotationDegrees(180.0F));
		ms.mulPose(Axis.YP.rotationDegrees(180.0F));
		ms.scale(0.5F, 0.5F, 0.5F);
		ms.translate(-1.0F, -1.0F, 1.0F);
		model.renderToBuffer(ms, buffers.getBuffer(model.renderType(LivingBladeMorphModel.TEXTURE)), light,
				OverlayTexture.NO_OVERLAY, -1);
		FormFittingRenderer.render("blade", stack, ms, buffers, light, OverlayTexture.NO_OVERLAY);
		if (untamed && !LivingStaffMorphRenderer.isMorphBuffer(buffers)) {
			model.renderToBuffer(ms, buffers.getBuffer(RenderTypeInit.getCrimsonGlint()), light,
					OverlayTexture.NO_OVERLAY, -1);
		}
		ms.popPose();
	}
}
