package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

class BloodBindingHeaveRulesTest {
    @Test void itNeedsTenTicksHeldItsCooldownAndNoHeaveThisHold() {
        assertFalse(BloodBindingHeaveRules.mayHeave(9, false, false));
        assertTrue(BloodBindingHeaveRules.mayHeave(10, false, false));
        assertFalse(BloodBindingHeaveRules.mayHeave(40, true, false), "on its cooldown");
        assertFalse(BloodBindingHeaveRules.mayHeave(40, false, true), "already heaved this hold");
        assertEquals(40, BloodBindingHeaveRules.COOLDOWN_TICKS);
    }

    @Test void theHeaveCostsThreeOfTheFormsPulses() {
        assertEquals(30.0D, BloodBindingHeaveRules.price(BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.BASELINE)));
        assertEquals(36.0D, BloodBindingHeaveRules.price(BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.LINGERING)));
        assertEquals(48.0D, BloodBindingHeaveRules.price(BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.CHAIN)));
        assertEquals(66.0D, BloodBindingHeaveRules.price(BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.LATTICE)));
        assertEquals(30, BloodBindingHeaveRules.priceCadence(10), "its band is read over a second and a half");
    }

    @Test void theLandingFanHasNinePointsTheFirstOneAndAHalfOutOnTheLook() {
        assertEquals(9, BloodBindingHeaveRules.LANDINGS);
        Vec3 first = BloodBindingHeaveRules.landing(0, 0.0F);
        assertEquals(0.0D, first.x, 1.0E-9D);
        assertEquals(1.5D, first.z, 1.0E-9D, "yaw 0 faces +z");
        Vec3 east = BloodBindingHeaveRules.landing(0, -90.0F);
        assertEquals(1.5D, east.x, 1.0E-9D, "yaw -90 faces +x");
        Set<String> distinct = new HashSet<>();
        for (int i = 0; i < 9; i++) {
            Vec3 point = BloodBindingHeaveRules.landing(i, 0.0F);
            double out = Math.hypot(point.x, point.z);
            assertTrue(Math.abs(out - (i < 5 ? 1.5D : 2.5D)) < 1.0E-9D, "point " + i + " is " + out + " out");
            assertTrue(point.z > 0.0D, "point " + i + " lands behind the caster");
            distinct.add(Math.round(point.x * 1000) + ":" + Math.round(point.z * 1000));
        }
        assertEquals(9, distinct.size(), "two bodies share a landing point");
    }

    @Test void theReelIsPointEightAndNeverOvershoots() {
        Vec3 step = BloodBindingHeaveRules.reel(Vec3.ZERO, new Vec3(0.0D, 0.0D, 8.0D));
        assertEquals(0.8D, step.length(), 1.0E-9D);
        Vec3 last = BloodBindingHeaveRules.reel(Vec3.ZERO, new Vec3(0.3D, 0.0D, 0.0D));
        assertEquals(0.3D, last.length(), 1.0E-9D);
    }

    @Test void aBodyArrivesNearItsPointStoppedOrAtTwelve() {
        assertTrue(BloodBindingHeaveRules.arrived(0.6D, 0.8D, 3));
        assertFalse(BloodBindingHeaveRules.arrived(0.7D, 0.8D, 3));
        assertTrue(BloodBindingHeaveRules.arrived(4.0D, 0.05D, 3), "a wall stopped it");
        assertFalse(BloodBindingHeaveRules.arrived(4.0D, 0.05D, 1), "its first tick of flight is not a stall");
        assertTrue(BloodBindingHeaveRules.arrived(4.0D, 0.8D, 12));
    }

    @Test void theTugIsPointSevenAndABossHalf() {
        assertEquals(0.7D, BloodBindingHeaveRules.tug(false));
        assertEquals(0.35D, BloodBindingHeaveRules.tug(true));
    }

    @Test void aBodyIsLetGoDeadGoneOrPastTwentyFour() {
        assertFalse(BloodBindingHeaveRules.lost(true, true, 24.0D));
        assertTrue(BloodBindingHeaveRules.lost(true, true, 24.1D));
        assertTrue(BloodBindingHeaveRules.lost(false, true, 2.0D));
        assertTrue(BloodBindingHeaveRules.lost(true, false, 2.0D));
    }
}
