package com.vincenthuto.hemomancy.client.model.armor;

import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnstainedArmorModelTest {
    @Test
    void bakesHoodedRespiratorAndNearlyLevelPauldrons() {
        var helm = UnstainedArmorModel.createHeadLayer(EquipmentSlot.HEAD).bakeRoot().getChild("head");
        assertTrue(helm.hasChild("main_face_shield"));
        assertEquals((float) Math.toRadians(-9), helm.getChild("main_face_shield").xRot, 0.0001F);

        var chest = UnstainedArmorModel.createBodyLayer(EquipmentSlot.CHEST).bakeRoot();
        var left = chest.getChild("left_arm").getChild("lacquered_shoulder_cap");
        var right = chest.getChild("right_arm").getChild("lacquered_shoulder_cap");
        assertEquals((float) Math.toRadians(3), left.zRot, 0.0001F);
        assertEquals(-left.zRot, right.zRot, 0.0001F);
    }

    @Test
    void capeAndTabardsReturnToTheirAuthoredPoseAfterWalking() {
        var chest = new UnstainedArmorModel<>(UnstainedArmorModel.createBodyLayer(EquipmentSlot.CHEST).bakeRoot());
        var legs = new UnstainedArmorModel<>(UnstainedArmorModel.createBodyLayer(EquipmentSlot.LEGS).bakeRoot());
        var cape = chest.body.getChild("cape");
        var front = legs.body.getChild("front_tabard");
        var back = legs.body.getChild("back_tabard");
        legs.leftLeg.xRot = -0.5F;
        legs.rightLeg.xRot = 0.5F;

        chest.animateRobes(1, 0);
        legs.animateRobes(1, 0);
        assertTrue(cape.xRot > cape.getInitialPose().xRot);
        assertTrue(front.xRot < front.getInitialPose().xRot);
        assertTrue(back.xRot > back.getInitialPose().xRot);

        legs.leftLeg.xRot = 0;
        legs.rightLeg.xRot = 0;
        chest.animateRobes(0, 0);
        legs.animateRobes(0, 0);
        assertEquals(cape.getInitialPose().xRot, cape.xRot);
        assertEquals(front.getInitialPose().xRot, front.xRot);
        assertEquals(back.getInitialPose().xRot, back.xRot);
    }
}
