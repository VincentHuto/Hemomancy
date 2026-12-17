package com.vincenthuto.hemomancy.common.entity.menagerie;

import org.junit.jupiter.api.Test;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WildParasiteRulesTest {
    @Test
    void initialAndRenewalRollsHaveSeparateChances() {
        assertEquals(WildParasite.TICK, WildParasiteRules.pick(List.of(WildParasite.TICK), true, .19, 0));
        assertNull(WildParasiteRules.pick(List.of(WildParasite.TICK), true, .2, 0));
        assertNull(WildParasiteRules.pick(List.of(WildParasite.TICK), false, .1, 0));
        assertEquals(WildParasite.FLEA, WildParasiteRules.pick(List.of(WildParasite.TICK, WildParasite.FLEA), false, .09, 1));
        assertNull(WildParasiteRules.pick(List.of(), true, 0, 0));
    }

    @Test
    void collectionWaitsTwoDaysAndClockNeverBackfills() {
        assertEquals(48_007, WildParasiteRules.nextRoll(7, true));
        assertEquals(24_007, WildParasiteRules.nextRoll(7, false));
    }
}
