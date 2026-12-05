package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.client.player.AbsolutionDaggerMotions.DAGGER_CONTACT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The Absolution Dagger's look on weapon arts (stage 3, 2026-12-04), ported from the old stroke tests unchanged: it rises
 * under the guard and twists in the gap, rests where it began and mirrors for the left hand. The glaive and warhammer
 * take both hands since 2026-12-05 and play the Steeple's and Living Axe's motions instead.
 */
class UnstainedWeaponMotionsTest {
    private static final float COIL = .18F;

    @Test
    void daggerDrivesUpAndForwardFromItsLowCoil() {
        var low = hand(Weapon.DAGGER, COIL, true);
        var strike = hand(Weapon.DAGGER, DAGGER_CONTACT, true);
        // Grip centre after the authored renderer, before the animated hand transform.
        Vector3f lowGrip = new Vector3f(.10F, -.185F, -.16F).mulPosition(low);
        Vector3f highGrip = new Vector3f(.10F, -.185F, -.16F).mulPosition(strike);
        assertTrue(highGrip.y > lowGrip.y + .3F, "The dagger must rise from below the target");
        assertTrue(highGrip.z < lowGrip.z, "The rising strike must also reach outward");
        Vector3f lowBlade = new Vector3f(0, 1, 0).mulDirection(low);
        Vector3f highBlade = new Vector3f(0, 1, 0).mulDirection(strike);
        assertTrue(lowBlade.y < 0, "The blade must begin pointing down, not stay upright behind a punching hilt");
        assertTrue(highBlade.y > .5F && highBlade.z < -.4F, "The tip must rise and extend ahead of the hilt");
        assertTrue(highGrip.y - lowGrip.y > 2 * (lowGrip.z - highGrip.z),
                "The dagger should travel mostly upward instead of lunging straight forward");
        Vector3f lowTip = thirdPersonBlade(third(AbsolutionDaggerMotions.MOTION, COIL, true));
        Vector3f highTip = thirdPersonBlade(third(AbsolutionDaggerMotions.MOTION, DAGGER_CONTACT, true));
        assertTrue(lowTip.y < 0, "The dagger starts below the guard");
        assertTrue(highTip.y > .5F && highTip.z > .2F, "The blade must point up and forward, not back over the shoulder");
    }

    @Test
    void daggerTwistsInTheGapAfterTheThrustLands() {
        var contact = hand(Weapon.DAGGER, DAGGER_CONTACT, true);
        var twisted = hand(Weapon.DAGGER, .48F, true);
        Vector3f contactBlade = new Vector3f(0, 1, 0).mulDirection(contact).normalize();
        Vector3f twistedBlade = new Vector3f(0, 1, 0).mulDirection(twisted).normalize();
        assertTrue(contactBlade.angle(twistedBlade) < Math.toRadians(15), "The point must stay in the gap");
        Vector3f contactFlat = new Vector3f(1, 0, 0).mulDirection(contact).normalize();
        Vector3f twistedFlat = new Vector3f(1, 0, 0).mulDirection(twisted).normalize();
        assertTrue(contactFlat.angle(twistedFlat) > Math.toRadians(25), "The blade must turn about its own axis");
    }

    /** The dagger keeps its own blend: fully posed until .90 of the thrust. */
    @Test
    void theDaggerBlendsOnItsOwnCurve() {
        assertEquals(1.0F, third(AbsolutionDaggerMotions.MOTION, .89F, true).weight(), .0001F,
                "the dagger stays fully posed until .90");
    }

    @Test
    void swingsEaseBackIntoTheSameRestingGrip() {
        for (Weapon weapon : Weapon.values()) {
            var rest = hand(weapon, 0, true);
            assertTrue(rest.equals(hand(weapon, 1, true), .00001F));
            assertTrue(rest.equals(hand(weapon, .999F, true), .001F), weapon + " recovery must not snap at the final frame");
            assertEquals(0, arm(weapon, 1).weight(), weapon + " must hand the arm back to vanilla");
        }
    }

    @Test
    void framesNeverJump() {
        for (Weapon weapon : Weapon.values()) {
            Matrix4f previous = hand(weapon, 0, true);
            var previousArm = arm(weapon, 0);
            // Fine sampling: strikes are fast, but no channel may step discontinuously.
            for (int i = 1; i <= 4000; i++) {
                float progress = i / 4000.0F;
                Matrix4f current = hand(weapon, progress, true);
                Vector3f a = new Vector3f(0, 1, 0).mulPosition(previous);
                Vector3f b = new Vector3f(0, 1, 0).mulPosition(current);
                assertTrue(a.distance(b) < .05F, weapon + " first-person jump at " + progress);
                var currentArm = arm(weapon, progress);
                assertTrue(Math.abs(currentArm.armXRot() - previousArm.armXRot()) < .05F,
                        weapon + " third-person jump at " + progress);
                assertTrue(Math.abs(currentArm.weight() - previousArm.weight()) < .01F,
                        weapon + " blend jump at " + progress);
                previous = current;
                previousArm = currentArm;
            }
        }
    }

    @Test
    void leftHandMirrorsTheStrokeWithoutReversingItsHeightOrReach() {
        for (Weapon weapon : Weapon.values()) {
            for (float progress : new float[]{.15F, .35F, .45F, .55F, .8F}) {
                var right = hand(weapon, progress, true);
                var left = hand(weapon, progress, false);
                assertEquals(-right.m30(), left.m30(), .00001F);
                assertEquals(right.m31(), left.m31(), .00001F);
                assertEquals(right.m32(), left.m32(), .00001F);
                var rightArm = armFor(weapon, progress, true);
                var leftArm = armFor(weapon, progress, false);
                assertEquals(rightArm.armXRot(), leftArm.armXRot(), .00001F);
                assertEquals(-rightArm.armYRot(), leftArm.armYRot(), .00001F);
                assertEquals(-rightArm.armZRot(), leftArm.armZRot(), .00001F);
                assertEquals(-rightArm.bodyYRot(), leftArm.bodyYRot(), .00001F);
                assertEquals(rightArm.offXRot(), leftArm.offXRot(), .00001F);
                assertEquals(-rightArm.offYRot(), leftArm.offYRot(), .00001F);
            }
        }
    }

    private enum Weapon { DAGGER }

    private static Matrix4f hand(Weapon weapon, float progress, boolean right) {
        PoseStack poses = new PoseStack();
        switch (weapon) {
            case DAGGER -> AbsolutionDaggerMotions.MOTION.firstPerson(poses, progress, 0, right, WeaponArtPose.WEIGHT);
        }
        return poses.last().pose();
    }

    private static ArmPose arm(Weapon weapon, float progress) {
        return armFor(weapon, progress, true);
    }

    private static ArmPose armFor(Weapon weapon, float progress, boolean right) {
        return switch (weapon) {
            case DAGGER -> third(AbsolutionDaggerMotions.MOTION, progress, right);
        };
    }

    private static ArmPose third(WeaponMotion motion, float progress, boolean right) {
        return motion.thirdPerson(progress, right, WeaponArtPose.weightFor(motion));
    }

    private static Vector3f thirdPersonBlade(ArmPose arm) {
        // Player renderer, arm, vanilla held-item grip, then the Unstained model's upright axis.
        Matrix4f transform = new Matrix4f().rotateY((float)Math.PI).scale(-1, -1, 1)
                .rotateZYX(arm.armZRot(), arm.armYRot(), arm.armXRot())
                .rotateX((float)-Math.PI / 2).rotateY((float)Math.PI).rotateX((float)Math.PI);
        return new Vector3f(0, -1, 0).mulDirection(transform);
    }
}
