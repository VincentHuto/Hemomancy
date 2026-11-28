package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class BloodCloudCondenseRulesTest {
    @Test void theQuickReleaseIsTheSharedWindow() {
        int window = MovesetTuning.get().quickReleaseTicks();
        assertTrue(BloodCloudCondenseRules.quickRelease(window - 1));
        assertFalse(BloodCloudCondenseRules.quickRelease(window));
        assertTrue(BloodCloudCondenseRules.formsAt(window), "the hold condenses the first tick past the window");
        assertFalse(BloodCloudCondenseRules.formsAt(window - 1));
    }

    @Test void pursuingOnlyOnAnAimedCreatureWithTheFormUnlocked() {
        assertTrue(BloodCloudCondenseRules.pursues(true, true));
        assertFalse(BloodCloudCondenseRules.pursues(false, true));
        assertFalse(BloodCloudCondenseRules.pursues(true, false));
        assertEquals(12.0D, BloodCloudCondenseRules.PURSUE_RANGE);
    }

    @Test void oneHundredToFormNoneToTakeOverWithinSixteen() {
        assertEquals(100.0D, BloodCloudCondenseRules.FORM_PRICE);
        Vec3 eye = Vec3.ZERO;
        Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
        assertTrue(BloodCloudCondenseRules.takesOver(eye, look, new Vec3(1.0D, 0.0D, 10.0D), 1.25D));
        assertFalse(BloodCloudCondenseRules.takesOver(eye, look, new Vec3(2.0D, 0.0D, 10.0D), 1.25D), "the look misses it");
        assertFalse(BloodCloudCondenseRules.takesOver(eye, look, new Vec3(0.0D, 0.0D, 17.0D), 1.25D), "past sixteen");
        assertFalse(BloodCloudCondenseRules.takesOver(eye, look, new Vec3(0.0D, 0.0D, -5.0D), 1.25D), "behind the caster");
    }

    @Test void fifteenAPulseAndTwentyOnceSwollen() {
        assertEquals(15.0D, BloodCloudCondenseRules.feedPrice(false));
        assertEquals(20.0D, BloodCloudCondenseRules.feedPrice(true));
        assertFalse(BloodCloudCondenseRules.feedDue(0), "the forming price paid the first");
        assertTrue(BloodCloudCondenseRules.feedDue(10));
        assertFalse(BloodCloudCondenseRules.feedDue(15));
        assertTrue(BloodCloudCondenseRules.feedDue(20));
    }

    @Test void theRadiusGrowsAQuarterAPulseToTwoAndAHalf() {
        assertEquals(1.25D, BloodCloudCondenseRules.radius(0));
        assertEquals(1.5D, BloodCloudCondenseRules.radius(1));
        assertEquals(2.5D, BloodCloudCondenseRules.radius(5));
        assertEquals(2.5D, BloodCloudCondenseRules.radius(9), "it stops at two and a half");
        assertEquals(1.375D, BloodCloudCondenseRules.radius(0.5D), 1.0E-9D, "a dry pulse grows it by its work share");
    }

    @Test void itSwellsToFourAtFortyTicksOnlyWithExpansive() {
        assertFalse(BloodCloudCondenseRules.swells(39, true));
        assertTrue(BloodCloudCondenseRules.swells(40, true));
        assertFalse(BloodCloudCondenseRules.swells(80, false));
        assertEquals(2.5D, BloodCloudCondenseRules.swollen(2.5D, 0), 1.0E-9D);
        assertEquals(4.0D, BloodCloudCondenseRules.swollen(2.5D, 10), 1.0E-9D);
        assertEquals(4.0D, BloodCloudCondenseRules.swollen(2.5D, 30), 1.0E-9D);
    }

    @Test void theRainQuickensWithFeedingAndHalvesInTheBurst() {
        assertEquals(30, BloodCloudCondenseRules.rainInterval(0));
        assertEquals(30, BloodCloudCondenseRules.rainInterval(19));
        assertEquals(20, BloodCloudCondenseRules.rainInterval(20));
        assertEquals(15, BloodCloudCondenseRules.rainInterval(40));
        assertEquals(15, BloodCloudCondenseRules.burstInterval(30));
        assertEquals(7, BloodCloudCondenseRules.burstInterval(15));
        assertEquals(20, BloodCloudCondenseRules.RAIN_OUT_TICKS);
    }

    @Test void itLivesOneHundredTicksOrOneHundredTwentySwollen() {
        assertFalse(BloodCloudCondenseRules.spent(99, false));
        assertTrue(BloodCloudCondenseRules.spent(100, false));
        assertFalse(BloodCloudCondenseRules.spent(119, true));
        assertTrue(BloodCloudCondenseRules.spent(120, true));
    }

    @Test void theTempestBrokenFromTheCloudIsTheTempestsOwn() {
        assertEquals(3.0D, BloodCloudCondenseRules.TEMPEST_RADIUS);
        assertEquals(160, BloodCloudCondenseRules.TEMPEST_TICKS);
    }

    @Test void itFormsThreeAboveTheAimedBlockOrEightAlongTheLook() {
        Vec3 eye = new Vec3(0.0D, 1.6D, 0.0D);
        Vec3 look = new Vec3(0.0D, 0.0D, 2.0D);
        assertEquals(new Vec3(0.5D, 4.0D, 6.5D), BloodCloudCondenseRules.formPoint(eye, look, new Vec3(0.5D, 1.0D, 6.5D)));
        assertEquals(new Vec3(0.0D, 1.6D, 8.0D), BloodCloudCondenseRules.formPoint(eye, look, null));
    }
}
