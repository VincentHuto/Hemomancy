package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import com.vincenthuto.hemomancy.common.manipulation.animus.BloodShotVolleyRules.Shot;
import org.junit.jupiter.api.Test;

class BloodShotVolleyRulesTest {
    @Test void theMortarNeedsItsFullCharge() {
        assertNotEquals(Shot.MORTAR, BloodShotVolleyRules.onRelease(39, false, true));
        assertEquals(Shot.MORTAR, BloodShotVolleyRules.onRelease(40, false, true));
        assertEquals(Shot.MORTAR, BloodShotVolleyRules.onRelease(200, true, true));
        assertEquals(Shot.GUIDED, BloodShotVolleyRules.onRelease(39, true, true), "short of full charge the quick shot fires");
    }

    @Test void theMortarNeedsItsForm() {
        assertEquals(Shot.PLAIN, BloodShotVolleyRules.onRelease(80, false, false));
        assertEquals(Shot.GUIDED, BloodShotVolleyRules.onRelease(80, true, false));
    }

    @Test void guidedNeedsItsForm() {
        assertEquals(Shot.GUIDED, BloodShotVolleyRules.onRelease(1, true, false));
        assertEquals(Shot.PLAIN, BloodShotVolleyRules.onRelease(1, false, true));
    }

    @Test void nothingUnlockedIsThePlainShot() {
        assertEquals(Shot.PLAIN, BloodShotVolleyRules.onRelease(0, false, false));
        assertEquals(Shot.PLAIN, BloodShotVolleyRules.onRelease(40, false, false));
    }

    @Test void theThresholdFollowsTheMortarsOwnCharge() {
        assertEquals(40, BloodShotVolleyRules.MORTAR_CHARGE_TICKS);
        assertNotEquals(Shot.MORTAR, BloodShotVolleyRules.onRelease(59, false, true, 60));
        assertEquals(Shot.MORTAR, BloodShotVolleyRules.onRelease(60, false, true, 60));
    }
}
