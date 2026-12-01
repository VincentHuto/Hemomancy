package com.vincenthuto.hemomancy.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodBoltEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class BloodBoltRenderer extends EntityRenderer<BloodBoltEntity> {
    private final ItemRenderer itemRenderer;
    private final ItemStack bolt = new ItemStack(ItemInit.blood_bolt.get());

    public BloodBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BloodBoltEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) - 90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));

        float shake = entity.shakeTime - partialTick;
        if (shake > 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake * 3.0F) * shake));
        }

        // The item points along -Z. Extend its tip past the arrow's resting position into the hit surface.
        pose.mulPose(Axis.YN.rotationDegrees(90.0F));
        pose.translate(0.0, 0.0, -0.06);
        pose.scale(0.85F, 0.85F, 0.85F);
        pose.translate(0.0, (8.0 - 8.28) / 16.0, (8.0 + 1.25) / 16.0);
        itemRenderer.renderStatic(bolt, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, pose,
                buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(BloodBoltEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
