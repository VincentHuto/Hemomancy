package com.vincenthuto.hemomancy.client.model.entity.mob.animal;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.mob.animal.SamplingMountEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public final class SamplingMountModel extends EntityModel<SamplingMountEntity> {
    public static final ModelLayerLocation FLEA = new ModelLayerLocation(Hemomancy.rloc("riding_flea"), "main");
    public static final ModelLayerLocation LEECH = new ModelLayerLocation(Hemomancy.rloc("riding_leech"), "main");
    private final ModelPart root;
    private final ModelPart saddle;
    private final boolean aquatic;

    public SamplingMountModel(ModelPart root, boolean aquatic) {
        this.root = root;
        this.aquatic = aquatic;
        saddle = root.getChild("saddle");
    }

    public static LayerDefinition flea() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5, -15, -10, 10, 11, 20).texOffs(61, 0)
                .addBox(-6, -16, 0, 12, 13, 13).texOffs(0, 32)
                .addBox(-4, -11, -15, 8, 8, 6), PartPose.offset(0, 20, 0));
        for (int side = 0; side < 2; side++) {
            int sign = side == 0 ? -1 : 1;
            for (int leg = 0; leg < 3; leg++) {
                boolean spring = leg == 2;
                root.addOrReplaceChild("leg" + (side * 3 + leg), CubeListBuilder.create().texOffs(29, 32)
                        .addBox(sign < 0 ? -5 : 0, -2, -1, 5, 4, 4).texOffs(spring ? 48 : 0, spring ? 32 : 65)
                        .addBox(sign < 0 ? -7 : 4, 1, 0, 3, spring ? 7 : 5, spring ? 11 : 5).texOffs(spring ? 77 : 17, spring ? 32 : 65)
                        .addBox(sign < 0 ? -7 : 5, spring ? 7 : 5, spring ? 6 : 1, 2, 2, spring ? 9 : 4),
                        PartPose.offset(sign * 4, spring ? 14 : 16, -10 + leg * 6));
            }
        }
        saddle(root, 3, false);
        return LayerDefinition.create(mesh, 128, 128);
    }

    public static LayerDefinition leech() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6, -5, -10, 12, 10, 20).texOffs(65, 0)
                .addBox(-5, -4, -17, 10, 8, 7).texOffs(100, 0)
                .addBox(-4, -3, -19, 8, 6, 2), PartPose.offset(0, 18, 0));
        int[] tailU = {0, 37, 72, 0, 31};
        int[] tailV = {31, 31, 31, 45, 45};
        PartDefinition parent = root;
        for (int i = 0; i < 5; i++) {
            int width = 11 - i;
            parent = parent.addOrReplaceChild("tail" + i, CubeListBuilder.create().texOffs(tailU[i], tailV[i])
                    .addBox(-width / 2F, -3, 0, width, 6 - i / 2, 7),
                    PartPose.offset(0, i == 0 ? 18 : 0, i == 0 ? 9 : 6));
        }
        parent.addOrReplaceChild("sucker", CubeListBuilder.create().texOffs(60, 45)
                .addBox(-4, -2, 4, 8, 4, 5), PartPose.ZERO);
        saddle(root, 12, true);
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void saddle(PartDefinition root, int y, boolean aquatic) {
        int uvY = aquatic ? 58 : 51;
        root.addOrReplaceChild("saddle", CubeListBuilder.create().texOffs(0, uvY)
                .addBox(-7, -2, -4, 14, 3, 10).texOffs(49, uvY)
                .addBox(-7, 1, 3, 2, 7, 3).addBox(5, 1, 3, 2, 7, 3)
                .texOffs(60, uvY).addBox(-8, -1, 5, 16, 3, 5).texOffs(103, uvY)
                .addBox(-7, -5, 6, 3, 4, 3).addBox(-3, -5, 6, 3, 4, 3)
                .addBox(1, -5, 6, 3, 4, 3).addBox(5, -5, 6, 3, 4, 3),
                PartPose.offset(0, y, 0));
    }

    @Override
    public void setupAnim(SamplingMountEntity mount, float swing, float intensity, float age, float yaw, float pitch) {
        saddle.visible = mount.saddled();
        if (aquatic) {
            ModelPart segment = root;
            for (int i = 0; i < 5; i++) {
                segment = segment.getChild("tail" + i);
                segment.yRot = mount.anchored() ? 0.12F : Mth.sin(age * 0.22F - i * 0.84F) * 0.20F;
                segment.xRot = mount.anchored() ? -0.14F : Mth.cos(age * 0.14F - i * 0.5F) * 0.055F;
            }
        } else {
            for (int i = 0; i < 6; i++) {
                ModelPart leg = root.getChild("leg" + i);
                leg.xRot = Mth.cos(swing * 1.3F + i * 2.1F) * intensity * 0.55F;
                if (!mount.onGround() && i % 3 == 2) leg.xRot -= 0.52F;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int color) {
        root.render(pose, out, light, overlay, color);
    }
}
