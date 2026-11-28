package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideRules.Ground;
import org.junit.jupiter.api.Test;

import java.util.Set;

class HematicTideRulesTest {
    /** A column with these cells solid and these liquid, counted from the crest's foot cell. */
    private static HematicTideRules.Column column(Set<Integer> solid, Set<Integer> liquid) {
        return new HematicTideRules.Column() {
            @Override public boolean solid(int dy) { return solid.contains(dy); }
            @Override public boolean liquid(int dy) { return liquid.contains(dy); }
        };
    }

    @Test void theStageFollowsThePaidPulses() {
        assertEquals(0, HematicTideRules.stage(0));
        assertEquals(1, HematicTideRules.stage(1));
        assertEquals(1, HematicTideRules.stage(2));
        assertEquals(2, HematicTideRules.stage(3));
        assertEquals(3, HematicTideRules.stage(5));
        assertEquals(3, HematicTideRules.stage(9));
    }

    @Test void theStageByHoldTicks() {
        assertEquals(1, HematicTideRules.stageAt(0));
        assertEquals(1, HematicTideRules.stageAt(19));
        assertEquals(2, HematicTideRules.stageAt(20));
        assertEquals(2, HematicTideRules.stageAt(39));
        assertEquals(3, HematicTideRules.stageAt(40));
    }

    @Test void widthHeightTravelAndSpeedPerStage() {
        assertArrayEquals(new double[] {3, 5, 7}, new double[] {HematicTideRules.width(1), HematicTideRules.width(2), HematicTideRules.width(3)});
        assertArrayEquals(new double[] {1, 1.5, 2.2}, new double[] {HematicTideRules.height(1), HematicTideRules.height(2), HematicTideRules.height(3)});
        assertArrayEquals(new double[] {8, 12, 16}, new double[] {HematicTideRules.travel(1), HematicTideRules.travel(2), HematicTideRules.travel(3)});
        assertArrayEquals(new double[] {0.55, 0.6, 0.65}, new double[] {HematicTideRules.speed(1), HematicTideRules.speed(2), HematicTideRules.speed(3)});
        assertEquals(HematicTideRules.width(1), HematicTideRules.width(0), "stage 0 reads as stage 1");
    }

    @Test void contactAndSlam() {
        assertEquals(2.0D, HematicTideRules.contact(1));
        assertEquals(3.0D, HematicTideRules.contact(2));
        assertEquals(4.0D, HematicTideRules.contact(3));
        assertEquals(3.0D, HematicTideRules.SLAM_MULTIPLIER);
    }

    @Test void thePriceIsFortyThenTwentyToTheFullCrestThenEightToKeep() {
        assertEquals(40.0D, HematicTideRules.price(0));
        for (int paid = 1; paid < 5; paid++) assertEquals(20.0D, HematicTideRules.price(paid));
        assertEquals(8.0D, HematicTideRules.price(5));
        assertEquals(8.0D, HematicTideRules.price(12));
        assertEquals(120.0D, HematicTideRules.fullCrestPrice());
    }

    @Test void carryLengthIsFourAndFourMoreAPriorLevelAndWholeAtThree() {
        assertEquals(4.0D, HematicTideRules.carryBlocks(0));
        assertEquals(8.0D, HematicTideRules.carryBlocks(1));
        assertEquals(12.0D, HematicTideRules.carryBlocks(2));
        assertTrue(HematicTideRules.carryBlocks(3) >= HematicTideRules.travel(3), "at three it rides the whole roll");
        assertTrue(HematicTideRules.carryBlocks(5) >= HematicTideRules.travel(3));
    }

    @Test void onlyStageTwoOrThreeStaggers() {
        assertFalse(HematicTideRules.staggers(1));
        assertTrue(HematicTideRules.staggers(2));
        assertTrue(HematicTideRules.staggers(3));
    }

    @Test void bodiesTheMassRefusesAreNeverCarried() {
        // The tide asks AnimusMassRules: a 101-health body, a boss and a player all ride nothing.
        assertFalse(AnimusMassRules.movable(1.95D, 101.0D, false, false));
        assertFalse(AnimusMassRules.movable(1.95D, 20.0D, true, false));
        assertFalse(AnimusMassRules.movable(1.8D, 20.0D, false, true));
    }

    @Test void theReleaseSoundsLowerByStage() {
        assertEquals(1.0F, HematicTideRules.castPitch(1), 1.0E-6F);
        assertEquals(0.9F, HematicTideRules.castPitch(2), 1.0E-6F);
        assertEquals(0.8F, HematicTideRules.castPitch(3), 1.0E-6F);
    }

    @Test void itRollsByItselfAtOneHundredTicks() {
        assertFalse(HematicTideRules.rollsByItself(99));
        assertTrue(HematicTideRules.rollsByItself(100));
    }

    @Test void theFrontIsTheStagesWidthAndHeight() {
        assertTrue(HematicTideRules.inFront(0.5D, 1.4D, 0.5D, 1));
        assertFalse(HematicTideRules.inFront(0.5D, 1.6D, 0.5D, 1), "outside a stage-1 crest's width");
        assertTrue(HematicTideRules.inFront(0.5D, 3.4D, 2.0D, 3));
        assertFalse(HematicTideRules.inFront(1.5D, 0.0D, 0.5D, 3), "ahead of the front");
        assertFalse(HematicTideRules.inFront(0.0D, 0.0D, 2.5D, 3), "above a full crest");
    }

    @Test void itClimbsOneStepAndBreaksOnAFaceTwoHigh() {
        assertEquals(new HematicTideRules.Step(Ground.LEVEL, 0), HematicTideRules.step(column(Set.of(-1), Set.of())));
        assertEquals(new HematicTideRules.Step(Ground.CLIMB, 1), HematicTideRules.step(column(Set.of(-1, 0), Set.of())));
        assertEquals(Ground.FACE, HematicTideRules.step(column(Set.of(-1, 0, 1), Set.of())).ground());
        assertTrue(Ground.FACE.breaks());
    }

    @Test void itFallsUpToFourAndBreaksOverAFiveBlockDrop() {
        assertEquals(new HematicTideRules.Step(Ground.FALL, -4), HematicTideRules.step(column(Set.of(-5), Set.of())));
        assertEquals(Ground.DROP, HematicTideRules.step(column(Set.of(-6), Set.of())).ground(), "a five-block drop");
        assertEquals(Ground.DROP, HematicTideRules.step(column(Set.of(), Set.of())).ground());
    }

    @Test void itBreaksOnWater() {
        assertEquals(Ground.LIQUID, HematicTideRules.step(column(Set.of(), Set.of(0))).ground());
        assertEquals(Ground.LIQUID, HematicTideRules.step(column(Set.of(), Set.of(-1))).ground(), "a pond's surface");
        assertTrue(Ground.LIQUID.breaks());
        assertFalse(Ground.FALL.breaks());
    }
}
