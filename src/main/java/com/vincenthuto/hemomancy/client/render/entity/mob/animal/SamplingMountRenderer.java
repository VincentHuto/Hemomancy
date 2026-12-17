package com.vincenthuto.hemomancy.client.render.entity.mob.animal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.entity.mob.animal.SamplingMountModel;
import com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class SamplingMountRenderer extends MobRenderer<SamplingMountEntity, SamplingMountModel> {
    private final ResourceLocation texture;

    public SamplingMountRenderer(EntityRendererProvider.Context context, boolean aquatic) {
        super(context, new SamplingMountModel(context.bakeLayer(aquatic ? SamplingMountModel.LEECH : SamplingMountModel.FLEA), aquatic), 0.55F);
        texture = Hemomancy.rloc("textures/entity/" + (aquatic ? "riding_leech" : "riding_flea") + ".png");
    }

    @Override public ResourceLocation getTextureLocation(SamplingMountEntity entity) { return texture; }

    @Override
    protected void scale(SamplingMountEntity mount, PoseStack poses, float partialTick) {
        if (mount.wildFlea()) poses.scale(0.3F, 0.3F, 0.3F);
    }
}
