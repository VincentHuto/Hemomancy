package com.vincenthuto.hemomancy.client.model.entity.mob.monster;

import com.vincenthuto.hemomancy.common.entity.mob.arthropod.FargoneVariant;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FargoneModelTest {
    @Test
    void everyDynastyBakesFourArmsTwoLegsAndItsAuthoredAtlas() throws Exception {
        for (FargoneVariant variant : FargoneVariant.values()) {
            ModelPart pelvis = new FargoneModel(variant).root().getChild("pelvis");
            ModelPart thorax = pelvis.getChild("thorax");
            for (String side : new String[] {"left", "right"}) {
                thorax.getChild(side + "_upper_arm").getChild(side + "_forearm").getChild(side + "_hand");
                thorax.getChild(side + "_lower_upper_arm").getChild(side + "_lower_forearm")
                        .getChild(side + "_lower_hand");
                pelvis.getChild(side + "_thigh").getChild(side + "_shank").getChild(side + "_tarsus")
                        .getChild(side + "_foot");
            }
            String filename = "fargone_" + variant.name().toLowerCase(Locale.ROOT) + ".png";
            assertArrayEquals(Files.readAllBytes(Path.of("docs/art/fargone-redesign", filename)),
                    Files.readAllBytes(Path.of("src/main/resources/assets/hemomancy/textures/entity/fargone", filename)));
        }
    }

    @Test
    void strideAndStrikeAnimateTheSecondPairAndResetCleanly() {
        var model = new FargoneModel(FargoneVariant.SCOUT);
        var pelvis = model.root().getChild("pelvis");
        var thorax = pelvis.getChild("thorax");
        var neck = thorax.getChild("neck");
        var leftLower = thorax.getChild("left_lower_upper_arm");
        var rightLower = thorax.getChild("right_lower_upper_arm");
        var leftThigh = pelvis.getChild("left_thigh");
        model.pose(0F, 0F, 8F, 0F, 0F, 0F, false);
        float idleArm = leftLower.xRot;
        float idleNeck = neck.xRot;
        float idleThigh = leftThigh.xRot;
        model.pose(0F, 0.5F, 8F, 0F, 0F, 0F, false);
        assertNotEquals(idleThigh, leftThigh.xRot);
        assertNotEquals(idleArm, leftLower.xRot);
        assertNotEquals(leftLower.xRot, rightLower.xRot);
        model.pose(0F, 0F, 8F, 0F, 0F, 0.42F, false);
        assertTrue(neck.xRot > idleNeck);
        assertTrue(leftLower.xRot < idleArm);
        model.pose(0F, 0F, 8F, 0F, 0F, 0F, false);
        assertArrayEquals(new float[] {idleThigh, idleArm, idleNeck},
                new float[] {leftThigh.xRot, leftLower.xRot, neck.xRot});
    }
}
