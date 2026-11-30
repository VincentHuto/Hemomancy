package com.vincenthuto.hemomancy.client.render.entity.mob.arthropod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.entity.mob.monster.FargoneModel;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.FargoneEntity;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.FargoneVariant;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public final class FargoneRenderer extends MobRenderer<FargoneEntity, FargoneModel> {
    private static final Map<FargoneVariant, ResourceLocation> TEXTURES = new EnumMap<>(FargoneVariant.class);

    static {
        for (FargoneVariant variant : FargoneVariant.values()) {
            String name = variant.name().toLowerCase(Locale.ROOT);
            TEXTURES.put(variant, Hemomancy.rloc("textures/entity/fargone/fargone_" + name + ".png"));
        }
    }

    private final Map<FargoneVariant, FargoneModel> models = new EnumMap<>(FargoneVariant.class);

    public FargoneRenderer(Context context) {
        super(context, new FargoneModel(FargoneVariant.SCOUT), 0.5F);
        models.put(FargoneVariant.SCOUT, model);
        for (FargoneVariant variant : FargoneVariant.values()) {
            if (variant != FargoneVariant.SCOUT) models.put(variant, new FargoneModel(variant));
        }
    }

    @Override
    public void render(FargoneEntity entity, float entityYaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light) {
        model = models.get(entity.getVariant());
        super.render(entity, entityYaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void scale(FargoneEntity entity, PoseStack pose, float partialTick) {
        // Keep the eyes near the existing 1.8-block hitbox and let the antennae clear it.
        pose.scale(0.92F, 0.92F, 0.92F);
    }

    @Override
    public ResourceLocation getTextureLocation(FargoneEntity entity) {
        return TEXTURES.get(entity.getVariant());
    }
}
