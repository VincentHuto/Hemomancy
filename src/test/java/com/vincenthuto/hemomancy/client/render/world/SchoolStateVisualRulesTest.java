package com.vincenthuto.hemomancy.client.render.world;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SchoolStateVisualRulesTest {
    @Test
    void repeatedMarksTrackLevelAndDebt() {
        for (int level = 1; level <= 5; level++) {
            assertEquals(level, SchoolStateVisualRules.levelMarks(level));
        }
        assertEquals(1, SchoolStateVisualRules.rotMarks(0));
        assertEquals(2, SchoolStateVisualRules.rotMarks(1.5f));
        assertEquals(3, SchoolStateVisualRules.rotMarks(3));
        assertEquals(5, SchoolStateVisualRules.rotMarks(6));
    }

    @Test
    void flamesFadeIndividuallyAtSecondBoundaries() {
        assertEquals(4, SchoolStateVisualRules.burnMarks(80));
        assertEquals(3, SchoolStateVisualRules.burnMarks(60));
        assertEquals(1, SchoolStateVisualRules.burnMarks(0.5));
        assertEquals(0, SchoolStateVisualRules.burnMarks(0));
        assertEquals(0.5, SchoolStateVisualRules.burnUnit(3, 65), 1e-6);
        assertEquals(1, SchoolStateVisualRules.burnUnit(2, 61), 1e-6);
        assertEquals(0.5, SchoolStateVisualRules.burnMass(5), 1e-6);
        assertEquals(2.5, SchoolStateVisualRules.burnMass(45), 1e-6);
        assertEquals(4, SchoolStateVisualRules.burnMass(80), 1e-6);
    }

    @Test
    void newestMarkEasesInAndExpiringMarksFray() {
        assertEquals(0, SchoolStateVisualRules.arrival(0));
        assertEquals(0.5, SchoolStateVisualRules.arrival(4));
        assertEquals(1, SchoolStateVisualRules.arrival(8));
        assertEquals(0, SchoolStateVisualRules.fray(11));
        assertEquals(0.5, SchoolStateVisualRules.fray(5));
        assertEquals(1, SchoolStateVisualRules.fray(0));
    }

    @Test
    void frostBandsKeepTheirPositionsAndUseFewerFacetsOnSmallBodies() {
        assertTrue(SchoolStateVisualRules.rimeHeight(0) < 0.2);
        assertTrue(SchoolStateVisualRules.rimeHeight(4) < 0.9);
        for (int i = 1; i < 5; i++) {
            assertTrue(SchoolStateVisualRules.rimeHeight(i) > SchoolStateVisualRules.rimeHeight(i - 1));
        }
        assertTrue(SchoolStateVisualRules.rimeFacets(0.4) < SchoolStateVisualRules.rimeFacets(0.9));
        assertTrue(SchoolStateVisualRules.rimeFacets(0.9) <= SchoolStateVisualRules.rimeFacets(1.4));
    }

}
