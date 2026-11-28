package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolSwitchRulesTest {
	private static final UUID A = new UUID(0, 1), B = new UUID(0, 2);

	@Test
	void aSwitchIsAnotherEnemyAndAnotherSchoolInsideFiveSeconds() {
		assertTrue(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, B, EnumBloodTemper.FERRIC, 150));
		assertTrue(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, B, EnumBloodTemper.FERRIC, 200));
		assertFalse(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, B, EnumBloodTemper.FERRIC, 201));
	}

	@Test
	void mixingOnOneEnemyOrMovingOnWithOneSchoolIsNotASwitch() {
		assertFalse(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, A, EnumBloodTemper.FERRIC, 110));
		assertFalse(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, B, EnumBloodTemper.ANIMUS, 110));
		assertFalse(SchoolSwitchRules.switched(null, null, 0, B, EnumBloodTemper.ANIMUS, 110));
		assertFalse(SchoolSwitchRules.switched(A, EnumBloodTemper.ANIMUS, 100, B, EnumBloodTemper.FERRIC, 90));
	}

	@Test
	void oneRewardASecond() {
		assertTrue(SchoolSwitchRules.paced(5, -1));
		assertFalse(SchoolSwitchRules.paced(119, 100));
		assertTrue(SchoolSwitchRules.paced(120, 100));
	}
}
