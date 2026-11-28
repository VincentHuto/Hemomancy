package com.vincenthuto.hemomancy.common.armor.ability;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SheolicChargeRulesTest {
	@Test
	void aChargeAddsFourSecondsAndNoWardPassesTwenty() {
		assertEquals(80, SheolicChargeRules.extended(0, 1));
		assertEquals(240, SheolicChargeRules.extended(0, 3));
		assertEquals(130, SheolicChargeRules.extended(50, 1));
		assertEquals(400, SheolicChargeRules.extended(390, 1));
		assertEquals(400, SheolicChargeRules.extended(0, 99));
		assertEquals(400, SheolicChargeRules.extended(Integer.MAX_VALUE, Integer.MAX_VALUE));
		assertEquals(0, SheolicChargeRules.extended(-5, 0));
	}

	@Test
	void everySchoolHasOnePlaceInTheOrderAndMortemIsLast() {
		assertEquals(EnumBloodTemper.values().length, SheolicChargeRules.ORDER.size());
		assertEquals(EnumBloodTemper.values().length, SheolicChargeRules.ORDER.stream().distinct().count());
		assertEquals(EnumBloodTemper.MORTEM, SheolicChargeRules.ORDER.get(SheolicChargeRules.ORDER.size() - 1));
	}

	@Test
	void theWardWithTheLeastTimeLeftIsFedFirst() {
		Map<EnumBloodTemper, Integer> charges = new EnumMap<>(EnumBloodTemper.class);
		assertNull(SheolicChargeRules.first(charges, school -> 0));
		charges.put(EnumBloodTemper.FERRIC, 1);
		charges.put(EnumBloodTemper.CONGEATIO, 3);
		charges.put(EnumBloodTemper.MORTEM, 1);
		assertEquals(EnumBloodTemper.FERRIC, SheolicChargeRules.first(charges, school -> 0));
		assertEquals(EnumBloodTemper.CONGEATIO,
				SheolicChargeRules.first(charges, school -> school == EnumBloodTemper.CONGEATIO ? 10 : 200));
		assertEquals(EnumBloodTemper.MORTEM,
				SheolicChargeRules.first(charges, school -> school == EnumBloodTemper.MORTEM ? 0 : SheolicChargeRules.NEVER));
		assertEquals(5, SheolicChargeRules.total(charges));
	}

	@Test
	void aSchoolWithNoChargeIsNeverChosen() {
		Map<EnumBloodTemper, Integer> charges = new EnumMap<>(EnumBloodTemper.class);
		charges.put(EnumBloodTemper.DUCTILIS, 0);
		charges.put(EnumBloodTemper.ANIMUS, 2);
		assertEquals(EnumBloodTemper.ANIMUS, SheolicChargeRules.first(charges, school -> 0));
	}
}
