package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Blood moveset, stage 3: the looks' timelines for the tide, the slab, the heave and the condensed cloud. */
class AnimusMovesetLookRulesTest {
    @Test void theCrestSwellsBetweenTheServersStages() {
        assertEquals(0.0D, AnimusMovesetLookRules.tideSwell(0), 1e-9);
        assertEquals(1.0D, AnimusMovesetLookRules.tideSwell(AnimusMovesetLookRules.TIDE_SWELL_TICKS), 1e-9);
        assertEquals(HematicTideRules.width(1), AnimusMovesetLookRules.tideWidth(1), 1e-9);
        assertEquals(HematicTideRules.width(3), AnimusMovesetLookRules.tideWidth(3), 1e-9);
        assertEquals(HematicTideRules.height(2), AnimusMovesetLookRules.tideHeight(2), 1e-9);
        double halfway = AnimusMovesetLookRules.tideWidth(2.5);
        assertTrue(halfway > HematicTideRules.width(2) && halfway < HematicTideRules.width(3));
    }

    @Test void theLipCurlsOnceABlockAndFallsWithAnOvershootOnTheBreak() {
        assertEquals(0.0D, AnimusMovesetLookRules.tideLipCurl(3.0), 1e-9);
        assertEquals(0.5D, AnimusMovesetLookRules.tideLipCurl(3.5), 1e-9);
        double peak = 0;
        for (double age = 0; age <= AnimusMovesetLookRules.TIDE_LIP_FALL_END; age += 0.25)
            peak = Math.max(peak, AnimusMovesetLookRules.tideLipFall(age));
        assertTrue(peak > 1.0D, "the lip overshoots as it falls");
        assertEquals(1.0D, AnimusMovesetLookRules.tideLipFall(AnimusMovesetLookRules.TIDE_LIP_FALL_END), 1e-9);
        assertEquals(0.0D, AnimusMovesetLookRules.tideFray(AnimusMovesetLookRules.TIDE_LIP_FALL_END), 1e-9);
        assertEquals(1.0D, AnimusMovesetLookRules.tideFray(HematicTideRules.BREAK_TICKS), 1e-9);
    }

    @Test void theCrestTapersAtItsEnds() {
        assertEquals(1.0D, AnimusMovesetLookRules.tideColumnHeight(0, 3.5), 1e-9);
        assertEquals(0.25D, AnimusMovesetLookRules.tideColumnHeight(3.5, 3.5), 1e-9);
    }

    @Test void theSlabEmergesTopplesAndThinsAsItsPoolIsSpent() {
        assertEquals(1.0D, AnimusMovesetLookRules.slabEmerge(HematicSlabRules.RAISE_TICKS), 1e-9);
        assertEquals(1.0D, AnimusMovesetLookRules.slabTopple(HematicSlabRules.FALL_TICKS), 1e-9);
        assertEquals(1.0D, AnimusMovesetLookRules.slabThickness(HematicSlabRules.POOL), 1e-9);
        assertEquals(AnimusMovesetLookRules.SLAB_THINNEST, AnimusMovesetLookRules.slabThickness(0), 1e-9);
    }

    @Test void aStruckDentSnapsInWithAnOvershootAndHealsOver() {
        assertEquals(0.0D, AnimusMovesetLookRules.slabDimple(0), 1e-9);
        assertTrue(AnimusMovesetLookRules.slabDimple(AnimusMovesetLookRules.SLAB_STRUCK_END - 1) > 1.0D);
        assertEquals(0.0D, AnimusMovesetLookRules.slabDimple(AnimusMovesetLookRules.SLAB_DIMPLE_END), 1e-9);
        assertEquals(0.0D, AnimusMovesetLookRules.slabDimple(Integer.MAX_VALUE), 1e-9);
    }

    @Test void theHeaveTearsReelsAndSnaps() {
        assertTrue(AnimusMovesetLookRules.heaveTear(1) > 1.0D);
        assertEquals(1.0D, AnimusMovesetLookRules.heaveTear(AnimusMovesetLookRules.HEAVE_TEAR_END), 1e-9);
        assertEquals(AnimusMovesetLookRules.HEAVE_KNOT_LEAST, AnimusMovesetLookRules.heaveKnot(100), 1e-9);
        assertTrue(AnimusMovesetLookRules.heaveArrived(true, 9, AnimusMovesetLookRules.HEAVE_TEAR_END), "a tug shows tear and snap only");
        assertFalse(AnimusMovesetLookRules.heaveArrived(false, 5, 4));
        assertTrue(AnimusMovesetLookRules.heaveArrived(false, BloodBindingHeaveRules.ARRIVE_DISTANCE, 4));
        assertTrue(AnimusMovesetLookRules.heaveArrived(false, 5,
                AnimusMovesetLookRules.HEAVE_TEAR_END + BloodBindingHeaveRules.REEL_TICKS));
        assertEquals(1.0D, AnimusMovesetLookRules.heaveSnap(BloodBindingHeaveRules.SNAP_TICKS), 1e-9);
        assertEquals(0.0D, AnimusMovesetLookRules.heaveDrip(AnimusMovesetLookRules.HEAVE_DRIP_TICKS), 1e-9);
    }

    @Test void theCloudsThreadThickensWithItsFeedAndSnapsOnRelease() {
        assertEquals(AnimusMovesetLookRules.CLOUD_THREAD_THIN, AnimusMovesetLookRules.cloudThread(0), 1e-9);
        assertEquals(AnimusMovesetLookRules.CLOUD_THREAD_THICK,
                AnimusMovesetLookRules.cloudThread(BloodCloudCondenseRules.FULL_CHARGE_TICKS), 1e-9);
        assertTrue(AnimusMovesetLookRules.cloudBelly(20) < AnimusMovesetLookRules.cloudBelly(40));
        assertEquals(1.0D, AnimusMovesetLookRules.cloudForm(AnimusMovesetLookRules.CLOUD_FORM_TICKS), 1e-9);
        assertEquals(1.0D, AnimusMovesetLookRules.cloudSnap(AnimusMovesetLookRules.CLOUD_SNAP_TICKS), 1e-9);
        assertEquals(0.0D, AnimusMovesetLookRules.cloudBurstLeft(BloodCloudCondenseRules.RAIN_OUT_TICKS), 1e-9);
    }
}
