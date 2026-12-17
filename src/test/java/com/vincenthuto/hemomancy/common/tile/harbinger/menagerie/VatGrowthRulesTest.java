package com.vincenthuto.hemomancy.common.tile.harbinger.menagerie;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class VatGrowthRulesTest {
    @Test
    void costsScaleWithTheAdultAndBroodsUseLessFeed() {
        assertEquals(150, VatGrowthRules.cost(4, false));
        assertEquals(300, VatGrowthRules.cost(10, false));
        assertEquals(225, VatGrowthRules.cost(10, true));
        assertEquals(120, VatGrowthRules.seconds(false));
        assertEquals(90, VatGrowthRules.seconds(true));
    }
}
