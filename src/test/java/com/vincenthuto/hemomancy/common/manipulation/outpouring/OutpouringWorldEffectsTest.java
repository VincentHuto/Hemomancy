package com.vincenthuto.hemomancy.common.manipulation.outpouring;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OutpouringWorldEffectsTest {

    @Test void allEffectsAreNoOps() {
        for (var school : EnumBloodTemper.values()) assertSame(OutpouringWorldEffects.NONE, OutpouringWorldEffects.effect(school));
    }

}
