package com.vincenthuto.hemomancy.common.damage;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SchoolStateRulesTest {
    @Test void pressureCannotOverfillOrAffectBloodlessTargets() {
        assertEquals(1, SchoolStateRules.pressure(0, false));
        assertEquals(3, SchoolStateRules.pressure(3, false));
        assertEquals(0, SchoolStateRules.pressure(0, true));
        assertEquals(6, SchoolStateRules.ruptureDamage(3));
        assertEquals(10, SchoolStateRules.ruptureDamage(99));
    }

    @Test void onlyPressureRimeAndDisruptedAreRaisedAndOnlyForARaisedCaster() {
        for (SchoolState state : SchoolState.values()) {
            assertEquals(3, SchoolStateRules.cap(state, false), state.name());
            boolean builds = state == SchoolState.PRESSURE || state == SchoolState.RIME || state == SchoolState.DISRUPTED;
            assertEquals(builds ? 5 : 3, SchoolStateRules.cap(state, true), state.name());
        }
        assertEquals(5, SchoolStateRules.MAX_LEVELS);
    }

    @Test void aBuildStopsAtItsCapAndNeverLowersADeeperLevel() {
        assertEquals(4, SchoolStateRules.pressure(3, false, 5));
        assertEquals(5, SchoolStateRules.pressure(5, false, 5));
        assertEquals(5, SchoolStateRules.pressure(5, false, 3));
        assertEquals(4, SchoolStateRules.pressure(4, false, 3));
        assertEquals(5, SchoolStateRules.rime(2, 5, 100, 90, 5));
        assertEquals(3, SchoolStateRules.rime(2, 5, 100, 90, 3));
        assertEquals(5, SchoolStateRules.rime(5, 1, 100, 90, 3));
        assertEquals(4, SchoolStateRules.rime(4, -3, 100, 90, 3));
        assertEquals(0, SchoolStateRules.build(-2, 0, 3));
    }

    @Test void finishersFireFromThreeLevelsAndGrowWithTheLevelsAbove() {
        assertFalse(SchoolStateRules.finisherReady(2));
        assertTrue(SchoolStateRules.finisherReady(3));
        assertTrue(SchoolStateRules.finisherReady(5));
        assertEquals(0, SchoolStateRules.shatterDamage(2));
        assertEquals(4, SchoolStateRules.shatterDamage(3));
        assertEquals(5, SchoolStateRules.shatterDamage(4));
        assertEquals(6, SchoolStateRules.shatterDamage(5));
        assertEquals(6, SchoolStateRules.shatterDamage(99));
        assertEquals(3, SchoolStateRules.sentenceLevels(1));
        assertEquals(5, SchoolStateRules.sentenceLevels(5));
    }

    @Test void rimeCannotBeAcceleratedByRefreshingItsDuration() {
        assertEquals(2, SchoolStateRules.rime(1, 1, 100, 90));
        assertEquals(1, SchoolStateRules.rime(1, 2, 99, 90));
        assertEquals(3, SchoolStateRules.rime(2, 2, 100, 90));
    }

    @Test void everyStateReadsOnOneDepthScale() {
        assertEquals(2, SchoolStateRules.depth(SchoolState.PRESSURE, 2, 0, 0));
        assertEquals(5, SchoolStateRules.depth(SchoolState.RIME, 9, 0, 0));
        assertEquals(1, SchoolStateRules.depth(SchoolState.NECROSIS, 1, 0, 0));
        assertEquals(1, SchoolStateRules.depth(SchoolState.NECROSIS, 1, 1.4F, 0));
        assertEquals(2, SchoolStateRules.depth(SchoolState.NECROSIS, 1, 1.5F, 0));
        assertEquals(5, SchoolStateRules.depth(SchoolState.NECROSIS, 1, 6, 0));
        assertEquals(1, SchoolStateRules.depth(SchoolState.SEARING, 1, 0, 0));
        assertEquals(2, SchoolStateRules.depth(SchoolState.SEARING, 1, 0, 21));
        assertEquals(4, SchoolStateRules.depth(SchoolState.SEARING, 1, 0, 80));
        assertEquals(4, SchoolStateRules.depth(SchoolState.SEARING, 1, 0, 4000));
        for (SchoolState flat : new SchoolState[] {SchoolState.LODESTONE, SchoolState.ILLUMINATED,
                SchoolState.OBSCURED, SchoolState.DISRUPTED})
            assertEquals(1, SchoolStateRules.depth(flat, 1, 0, 0), flat.name());
        assertEquals(0, SchoolStateRules.depth(SchoolState.VEILED, 1, 0, 0));
        assertFalse(SchoolStateRules.DEPTH_ORDER.contains(SchoolState.VEILED));
        assertEquals(SchoolState.values().length - 1, SchoolStateRules.DEPTH_ORDER.size());
    }

    @Test void theDeepestStateWinsAndATieGoesToTheHitsOwnSchoolThenTheOrder() {
        var depths = new java.util.EnumMap<SchoolState, Integer>(SchoolState.class);
        assertNull(SchoolStateRules.deepest(depths, SchoolState.RIME));
        depths.put(SchoolState.LODESTONE, 1);
        depths.put(SchoolState.ILLUMINATED, 1);
        assertEquals(SchoolState.LODESTONE, SchoolStateRules.deepest(depths, null));
        assertEquals(SchoolState.ILLUMINATED, SchoolStateRules.deepest(depths, SchoolState.ILLUMINATED));
        assertEquals(SchoolState.LODESTONE, SchoolStateRules.deepest(depths, SchoolState.RIME));
        depths.put(SchoolState.NECROSIS, 3);
        depths.put(SchoolState.RIME, 3);
        assertEquals(SchoolState.RIME, SchoolStateRules.deepest(depths, SchoolState.ILLUMINATED));
        assertEquals(SchoolState.NECROSIS, SchoolStateRules.deepest(depths, SchoolState.NECROSIS));
        depths.put(SchoolState.VEILED, 9);
        assertEquals(SchoolState.RIME, SchoolStateRules.deepest(depths, null));
    }

    @Test void gorgeAddsSixPercentAPointAndStopsAtThirty() {
        assertEquals(1.0F, SchoolStateRules.gorgeMultiplier(0), 0.0001F);
        assertEquals(1.06F, SchoolStateRules.gorgeMultiplier(1), 0.0001F);
        assertEquals(1.30F, SchoolStateRules.gorgeMultiplier(5), 0.0001F);
        assertEquals(1.30F, SchoolStateRules.gorgeMultiplier(99), 0.0001F);
        assertEquals(1.0F, SchoolStateRules.gorgeMultiplier(-3), 0.0001F);
    }

    @Test void necrosisStoresOnlyActualDirectHealthDamageAndCapsItsDebt() {
        assertEquals(2, SchoolStateRules.necrosisDebt(0, 8, true));
        assertEquals(6, SchoolStateRules.necrosisDebt(5, 20, true));
        assertEquals(5, SchoolStateRules.necrosisDebt(5, 20, false));
        assertEquals(5, SchoolStateRules.necrosisDebt(5, -2, true));
    }

    @Test void combustionSpendsRemainingHeatWithoutInventingMoreDamage() {
        assertEquals(0, SchoolStateRules.combustionDamage(0));
        assertEquals(2, SchoolStateRules.combustionDamage(30), 0.0001);
        assertEquals(2, SchoolStateRules.combustionDamage(80, 60, 51));
        assertEquals(1, SchoolStateRules.combustionDamage(79, 60, 51));
        assertEquals(0, SchoolStateRules.combustionDamage(79, 80, 70));
        assertEquals(4, SchoolStateRules.combustionDamage(400));
    }

    @Test void thermalOppositionConsumesTheExistingStateInsteadOfAddingBoth() {
        assertEquals(2, SchoolStateRules.rimeAfterHeat(3));
        assertEquals(0, SchoolStateRules.rimeAfterHeat(1));
        assertFalse(SchoolStateRules.mayIgnite(1, false, false));
        assertFalse(SchoolStateRules.mayIgnite(0, true, false));
        assertFalse(SchoolStateRules.mayIgnite(0, false, true));
        assertTrue(SchoolStateRules.mayIgnite(0, false, false));
    }

    @Test void awarenessKeepsCloseDefenseAndExplicitExposure() {
        assertFalse(SchoolStateRules.canPerceive(true, false, false, false, 25));
        assertTrue(SchoolStateRules.canPerceive(true, false, false, false, 16));
        assertTrue(SchoolStateRules.canPerceive(true, true, true, false, 100));
        assertTrue(SchoolStateRules.canPerceive(true, true, false, true, 100));
        assertFalse(SchoolStateRules.canPerceive(false, true, false, false, 100));
    }
}
