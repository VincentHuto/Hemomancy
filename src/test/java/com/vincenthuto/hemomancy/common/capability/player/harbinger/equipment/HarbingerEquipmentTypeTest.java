package com.vincenthuto.hemomancy.common.capability.player.harbinger.equipment;

import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HarbingerEquipmentTypeTest {
    @Test
    void theGaugeHasASlotOfItsOwn() {
        assertEquals(9, HarbingerEquipmentMenu.GAUGE_SLOT_INDEX);
        assertTrue(HarbingerEquipmentType.GAUGE.hasSlot(HarbingerEquipmentMenu.GAUGE_SLOT_INDEX));
        for (HarbingerEquipmentType type : HarbingerEquipmentType.values()) {
            if (type != HarbingerEquipmentType.GAUGE) {
                assertFalse(type.hasSlot(HarbingerEquipmentMenu.GAUGE_SLOT_INDEX), type + " cannot take the gauge's slot");
            }
        }
    }
}
