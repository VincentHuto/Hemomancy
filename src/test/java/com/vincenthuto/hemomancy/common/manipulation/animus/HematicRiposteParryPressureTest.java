package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Blood moveset, stage 3: a landed parry or plain whip tap primes its body only under Animus or with nothing active. */
class HematicRiposteParryPressureTest {
    @Test void aParryLaysPressureUnderAnimusOrNothing() {
        assertTrue(HematicRiposteRules.plainLaysPressure(true, false), "nothing active");
        assertTrue(HematicRiposteRules.plainLaysPressure(false, true), "an Animus family active");
        assertFalse(HematicRiposteRules.plainLaysPressure(false, false), "another school's family active");
    }

    @Test void itLastsTheStatesOwnLength() {
        assertEquals(120, HematicRiposteRules.PARRY_PRESSURE_TICKS);
        assertEquals(HematicRiposteRules.PARRY_PRESSURE_TICKS, HematicRiposteRules.TAP_PRESSURE_TICKS);
    }
}
