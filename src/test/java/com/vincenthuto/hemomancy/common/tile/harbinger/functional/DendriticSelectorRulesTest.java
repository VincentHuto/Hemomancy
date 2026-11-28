package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DendriticSelectorRulesTest {
    @Test
    void savedSlotsClampToTheSevenBuds() {
        assertEquals(0, DendriticSelectorRules.clampSlot(-4));
        assertEquals(3, DendriticSelectorRules.clampSlot(3));
        assertEquals(6, DendriticSelectorRules.clampSlot(99));
    }

    @Test
    void impulseTravelsThenTheBoutonFlaresAndRests() {
        assertEquals(0.0F, DendriticSelectorRules.impulseProgress(0L, 0.0F));
        assertEquals(0.5F, DendriticSelectorRules.impulseProgress(5L, 0.0F));
        assertEquals(-1.0F, DendriticSelectorRules.impulseProgress(DendriticSelectorRules.IMPULSE_TRAVEL_TICKS, 0.0F));
        assertEquals(1.0F, DendriticSelectorRules.glow(DendriticSelectorRules.IMPULSE_TRAVEL_TICKS, 0.0F));
        assertEquals(DendriticSelectorRules.RESTING_GLOW, DendriticSelectorRules.glow(0L, 0.0F));
        assertEquals(DendriticSelectorRules.RESTING_GLOW, DendriticSelectorRules.glow(39L, 0.5F));
        long late = 4_000_000_000L * DendriticSelectorRules.IMPULSE_PERIOD_TICKS + 5;
        assertEquals(0.625F, DendriticSelectorRules.impulseProgress(late, 1.25F), 1e-6F,
                "old worlds keep sub-tick impulse precision");
    }
}
