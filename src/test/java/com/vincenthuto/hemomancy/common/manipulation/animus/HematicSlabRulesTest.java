package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class HematicSlabRulesTest {
    @Test void theClaimNeedsASturdyTopFaceWithinSix() {
        assertTrue(HematicSlabRules.claims(true, true, 6.0D));
        assertFalse(HematicSlabRules.claims(true, true, 6.1D), "past six");
        assertFalse(HematicSlabRules.claims(false, true, 3.0D), "a wall or a ceiling");
        assertFalse(HematicSlabRules.claims(true, false, 3.0D), "a top that is not sturdy");
    }

    @Test void theStandIsHeldToTwoToSix() {
        assertEquals(2.0D, HematicSlabRules.clampDistance(0.5D));
        assertEquals(4.0D, HematicSlabRules.clampDistance(4.0D));
        assertEquals(6.0D, HematicSlabRules.clampDistance(9.0D));
        Vec3 near = HematicSlabRules.stand(Vec3.ZERO, new Vec3(1.0D, 1.0D, 0.0D));
        assertEquals(2.0D, near.x, 1.0E-9D, "a floor aimed at one block out is pushed out to two");
        assertEquals(1.0D, near.y, 1.0E-9D);
    }

    @Test void theFootFollowsAtItsSpeedAndOneBlockSteps() {
        Vec3 step = HematicSlabRules.follow(Vec3.ZERO, new Vec3(5.0D, 0.0D, 0.0D));
        assertEquals(HematicSlabRules.FOLLOW_SPEED, step.x, 1.0E-9D);
        assertEquals(0.35D, HematicSlabRules.FOLLOW_SPEED);
        Vec3 there = HematicSlabRules.follow(Vec3.ZERO, new Vec3(0.2D, 0.0D, 0.0D));
        assertEquals(0.2D, there.x, 1.0E-9D, "a short way is covered in one tick");
        assertTrue(HematicSlabRules.stepAllowed(1));
        assertTrue(HematicSlabRules.stepAllowed(-1));
        assertFalse(HematicSlabRules.stepAllowed(2));
    }

    @Test void sixAPointFromAPoolOfTwenty() {
        assertEquals(60.0D, HematicSlabRules.strikePrice(10.0D));
        assertEquals(10.0D, HematicSlabRules.poolAfter(HematicSlabRules.POOL, 10.0D));
        assertEquals(0.0D, HematicSlabRules.poolAfter(5.0D, 9.0D));
        assertTrue(HematicSlabRules.bursts(0.0D));
        assertFalse(HematicSlabRules.bursts(0.5D));
        assertEquals(120.0D, HematicSlabRules.maxSoakPrice());
        assertEquals(1.0D, HematicSlabRules.points(0.0D, true), "a projectile strikes for at least one point");
        assertEquals(0.0D, HematicSlabRules.points(0.0D, false));
    }

    @Test void slabCostsMoreAPointThanThePlainBlock() {
        assertTrue(HematicSlabRules.dearerThanThePlainBlock(MovesetTuning.DEFAULT.guardMlPerPoint()));
        assertTrue(HematicSlabRules.ML_PER_POINT > MovesetTuning.DEFAULT.guardMlPerPoint());
    }

    @Test void theRaiseThenTheUpkeepAndTheFallIsOneUpkeepPulse() {
        assertEquals(30.0D, HematicSlabRules.pulsePrice(false));
        assertEquals(4.0D, HematicSlabRules.pulsePrice(true));
        assertEquals(HematicSlabRules.UPKEEP_PRICE, HematicSlabRules.pulsePrice(true), "the fall costs one upkeep pulse");
    }

    @Test void theFallStripIsThreeByTwoAwayFromTheCaster() {
        assertTrue(HematicSlabRules.inFallStrip(0.0D, 0.0D));
        assertTrue(HematicSlabRules.inFallStrip(2.0D, 1.5D));
        assertFalse(HematicSlabRules.inFallStrip(2.1D, 0.0D), "past the strip's depth");
        assertFalse(HematicSlabRules.inFallStrip(1.0D, 1.6D), "past its width");
        assertFalse(HematicSlabRules.inFallStrip(-0.5D, 0.0D), "on the caster's side");
    }

    @Test void itFallsByItselfAtTwoHundredTicks() {
        assertFalse(HematicSlabRules.fallsByItself(199));
        assertTrue(HematicSlabRules.fallsByItself(200));
    }
}
