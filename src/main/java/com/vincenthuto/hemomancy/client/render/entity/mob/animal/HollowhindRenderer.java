package com.vincenthuto.hemomancy.client.render.entity.mob.animal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.entity.mob.animal.HollowhindModel;
import com.vincenthuto.hemomancy.common.entity.mob.animal.HollowhindEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** One kind, two rigs: the hind and the hart each draw their own model, atlas and glow. */
public final class HollowhindRenderer extends MobRenderer<HollowhindEntity, HollowhindModel> {
	private static final ResourceLocation HIND_TEXTURE = Hemomancy.rloc("textures/entity/hollowhind/model_hollowhind.png");
	private static final ResourceLocation HART_TEXTURE = Hemomancy.rloc("textures/entity/hollowhind/model_hollowhart.png");
	private static final RenderType HIND_GLOW = RenderType.eyes(Hemomancy.rloc("textures/entity/hollowhind/model_hollowhind_glow.png"));
	private static final RenderType HART_GLOW = RenderType.eyes(Hemomancy.rloc("textures/entity/hollowhind/model_hollowhart_glow.png"));

	private final HollowhindModel hind;
	private final HollowhindModel hart;

	public HollowhindRenderer(EntityRendererProvider.Context context) {
		super(context, HollowhindModel.hind(), 0.5F);
		hind = model;
		hart = HollowhindModel.hart();
		addLayer(new GlowLayer(this));
	}

	@Override
	public void render(HollowhindEntity entity, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
			int light) {
		model = entity.isHart() ? hart : hind;
		super.render(entity, entityYaw, partialTick, pose, buffers, light);
	}

	@Override
	public ResourceLocation getTextureLocation(HollowhindEntity entity) {
		return entity.isHart() ? HART_TEXTURE : HIND_TEXTURE;
	}

	/** Its veins, eyes and blood crystal brighten on a slow double heartbeat. */
	private static final class GlowLayer extends RenderLayer<HollowhindEntity, HollowhindModel> {
		GlowLayer(RenderLayerParent<HollowhindEntity, HollowhindModel> parent) {
			super(parent);
		}

		@Override
		public void render(PoseStack pose, MultiBufferSource buffers, int light, HollowhindEntity entity, float limbSwing,
				float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
			int level = (int) (255 * (0.35F + 0.65F * HollowhindModel.heartbeat(ageInTicks, entity.getId())));
			getParentModel().renderToBuffer(pose, buffers.getBuffer(entity.isHart() ? HART_GLOW : HIND_GLOW), light,
					OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, level, level, level));
		}
	}
}
