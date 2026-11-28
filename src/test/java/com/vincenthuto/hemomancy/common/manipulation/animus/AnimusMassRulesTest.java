package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AnimusMassRulesTest {
    @Test void aHuskIsMovable() {
        assertTrue(AnimusMassRules.movable(1.95D, 20.0D, false, false));
        assertTrue(AnimusMassRules.movable(2.5D, 100.0D, false, false), "the limits themselves are movable");
    }

    @Test void tallHeavyBossesAndPlayersAreNot() {
        assertFalse(AnimusMassRules.movable(2.6D, 20.0D, false, false), "a body taller than 2.5");
        assertFalse(AnimusMassRules.movable(1.95D, 101.0D, false, false), "a body over 100 max health");
        assertFalse(AnimusMassRules.movable(1.95D, 20.0D, true, false), "a boss");
        assertFalse(AnimusMassRules.movable(1.8D, 20.0D, false, true), "a player");
    }

    @Test void theStaggerIsTenAndABossFive() {
        assertEquals(10, AnimusMassRules.holdTicks(false));
        assertEquals(5, AnimusMassRules.holdTicks(true));
    }
}
