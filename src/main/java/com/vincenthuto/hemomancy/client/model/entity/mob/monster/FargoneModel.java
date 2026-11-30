package com.vincenthuto.hemomancy.client.model.entity.mob.monster;

import com.vincenthuto.hemomancy.common.entity.mob.arthropod.FargoneEntity;
import com.vincenthuto.hemomancy.common.entity.mob.arthropod.FargoneVariant;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

public final class FargoneModel extends HierarchicalModel<FargoneEntity> {
    private final ModelPart root;
    private final ModelPart pelvis;
    private final ModelPart abdomen;
    private final ModelPart thorax;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart lance;
    private final Side left;
    private final Side right;

    public FargoneModel(FargoneVariant variant) {
        super(RenderType::entityTranslucentCull);
        root = switch (variant) {
            case SCOUT -> FargoneScoutMesh.createRoot();
            case ATTENDANT -> FargoneAttendantMesh.createRoot();
            case GUARD -> FargoneGuardMesh.createRoot();
            case ELDER -> FargoneElderMesh.createRoot();
            case RECLAIMED -> FargoneReclaimedMesh.createRoot();
        };
        pelvis = root.getChild("pelvis");
        abdomen = pelvis.getChild("abdomen");
        thorax = pelvis.getChild("thorax");
        neck = thorax.getChild("neck");
        head = neck.getChild("head");
        lance = head.getChild("feeding_lance");
        left = new Side("left_", 1.0F);
        right = new Side("right_", -1.0F);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(FargoneEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        float partial = Mth.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        // Melee damage lands when the swing starts, before the first positive interpolated swing value.
        float attack = entity.swinging ? 0.18F + 0.82F * entity.getAttackAnim(partial) : 0.0F;
        pose(limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch, attack,
                !entity.onGround() && !entity.isInWaterOrBubble());
    }

    void pose(float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
            float attack, boolean airborne) {
        root.getAllParts().forEach(ModelPart::resetPose);

        float pace = Mth.clamp(limbSwingAmount * 1.35F, 0.0F, 1.0F);
        float cycle = limbSwing * 0.86F;
        float stride = Mth.cos(cycle) * pace;
        float breath = Mth.sin(age * 0.17F);
        // The vanilla melee swing marks the strike. Reach quickly, then recoil over the remaining swing.
        float thrust = HemoEasing.smoothstep(0.0F, 0.26F, attack)
                * (1.0F - HemoEasing.smoothstep(0.30F, 1.0F, attack));
        float wingBeat = Mth.sin(age * 2.35F);
        float wingSpread = thrust * 0.55F + (airborne ? 0.60F : 0.0F);
        pelvis.y += Mth.abs(Mth.sin(cycle)) * pace * -0.23F;
        thorax.xRot += 0.023F * breath + 0.12F * pace + 0.24F * thrust;
        thorax.yRot += stride * 0.065F;
        thorax.zRot += stride * 0.045F;
        abdomen.xRot += Mth.sin(age * 0.17F - 1.0F) * 0.045F - 0.15F * thrust;
        abdomen.yRot -= stride * 0.09F;

        neck.xRot += 0.26F * thrust - 0.035F * breath;
        head.xRot += Mth.clamp(headPitch, -30F, 30F) * Mth.DEG_TO_RAD * 0.65F - 0.27F * thrust;
        head.yRot += Mth.clamp(headYaw, -48F, 48F) * Mth.DEG_TO_RAD * (0.82F - 0.35F * thrust);
        lance.xRot += Mth.sin(age * 0.23F) * 0.025F - 0.17F * thrust;

        left.animate(stride, pace, age, thrust, wingBeat, wingSpread, airborne);
        right.animate(stride, pace, age, thrust, wingBeat, wingSpread, airborne);
    }

    private final class Side {
        private final float sign;
        private final ModelPart upperArm;
        private final ModelPart forearm;
        private final ModelPart hand;
        private final ModelPart lowerArm;
        private final ModelPart lowerForearm;
        private final ModelPart lowerHand;
        private final ModelPart thigh;
        private final ModelPart shank;
        private final ModelPart tarsus;
        private final ModelPart foot;
        private final ModelPart antenna;
        private final ModelPart wing;

        private Side(String prefix, float sign) {
            this.sign = sign;
            upperArm = thorax.getChild(prefix + "upper_arm");
            forearm = upperArm.getChild(prefix + "forearm");
            hand = forearm.getChild(prefix + "hand");
            lowerArm = thorax.getChild(prefix + "lower_upper_arm");
            lowerForearm = lowerArm.getChild(prefix + "lower_forearm");
            lowerHand = lowerForearm.getChild(prefix + "lower_hand");
            thigh = pelvis.getChild(prefix + "thigh");
            shank = thigh.getChild(prefix + "shank");
            tarsus = shank.getChild(prefix + "tarsus");
            foot = tarsus.getChild(prefix + "foot");
            antenna = head.getChild(prefix + "antenna");
            wing = thorax.getChild(prefix + "wing");
        }

        private void animate(float stride, float pace, float age, float thrust, float wingBeat, float wingSpread,
                boolean airborne) {
            float step = sign * stride;
            float lift = Math.max(0.0F, -step);
            float feeler = Mth.sin(age * 0.24F + sign * 1.7F);
            float idle = Mth.sin(age * 0.14F + sign) * 0.04F;

            thigh.xRot += 0.41F * step - (airborne ? 0.11F : 0.0F);
            shank.xRot += 0.44F * lift;
            tarsus.xRot -= 0.19F * lift;
            foot.xRot -= 0.29F * step + 0.15F * lift;

            upperArm.xRot += idle - 0.28F * step - 0.35F * thrust;
            upperArm.zRot -= sign * 0.15F * thrust;
            forearm.xRot -= 0.12F * lift + 0.20F * thrust;
            hand.xRot += idle - 0.14F * thrust;
            lowerArm.xRot += -idle + 0.21F * step - 0.49F * thrust;
            lowerArm.zRot -= sign * 0.10F * thrust;
            lowerForearm.xRot += 0.09F * step + 0.18F * thrust;
            lowerHand.yRot += sign * (idle + 0.15F * thrust);

            antenna.xRot += feeler * 0.09F - 0.20F * thrust;
            antenna.yRot += feeler * 0.075F;
            wing.xRot += feeler * (0.020F + pace * 0.045F);
            wing.yRot += sign * (wingSpread + wingBeat * (0.015F + 0.16F * wingSpread));
            wing.zRot -= sign * (0.20F * wingSpread + 0.06F * step);
        }
    }
}
