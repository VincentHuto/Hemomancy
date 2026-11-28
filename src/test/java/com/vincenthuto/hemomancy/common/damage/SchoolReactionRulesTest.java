package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class SchoolReactionRulesTest {
	@Test
	void everySchoolHasOneRowOnTheStateOfItsOpposite() {
		assertEquals(EnumBloodTemper.values().length, SchoolReactionRules.ROWS.size());
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			var row = SchoolReactionRules.find(school, EnumSet.allOf(SchoolState.class));
			assertNotNull(row, school.name());
			assertEquals(EnumSet.of(SchoolStates.primaryState(school.opposite())), row.required(), school.name());
			assertFalse(row.required().contains(SchoolState.VEILED), school.name());
		}
	}

	@Test
	void onlyFerricAndDuctilisLeaveTheirReactionToTheArc() {
		for (var row : SchoolReactionRules.ROWS) {
			boolean conductive = row.incoming() == EnumBloodTemper.FERRIC || row.incoming() == EnumBloodTemper.DUCTILIS;
			assertEquals(conductive ? SchoolReactionRules.Kind.ARC : SchoolReactionRules.Kind.BURST, row.kind(),
					row.incoming().name());
		}
	}

	@Test
	void aHitReactsOnlyWithTheStateOfItsOpposite() {
		assertNull(SchoolReactionRules.find(EnumBloodTemper.MORTEM, EnumSet.noneOf(SchoolState.class)));
		assertNull(SchoolReactionRules.find(EnumBloodTemper.MORTEM, EnumSet.of(SchoolState.NECROSIS, SchoolState.RIME)));
		assertNotNull(SchoolReactionRules.find(EnumBloodTemper.MORTEM, EnumSet.of(SchoolState.PRESSURE, SchoolState.RIME)));
		assertNotNull(SchoolReactionRules.find(EnumBloodTemper.FLAMMEUS, EnumSet.of(SchoolState.RIME)));
		assertNotNull(SchoolReactionRules.find(EnumBloodTemper.CONGEATIO, EnumSet.of(SchoolState.SEARING)));
		assertNotNull(SchoolReactionRules.find(EnumBloodTemper.LUX, EnumSet.of(SchoolState.OBSCURED)));
		assertNull(SchoolReactionRules.find(EnumBloodTemper.LUX, EnumSet.of(SchoolState.VEILED)));
	}

	@Test
	void theMixBonusIsFivePercentAStateToTwenty() {
		assertEquals(1.0F, SchoolReactionRules.mixMultiplier(0), 0.0001F);
		assertEquals(1.05F, SchoolReactionRules.mixMultiplier(1), 0.0001F);
		assertEquals(1.20F, SchoolReactionRules.mixMultiplier(4), 0.0001F);
		assertEquals(1.20F, SchoolReactionRules.mixMultiplier(7), 0.0001F);
		assertEquals(1.0F, SchoolReactionRules.mixMultiplier(-1), 0.0001F);
	}

	@Test
	void aBurstDealsOneAndTheDepthToSixAndHalfBesideIt() {
		assertEquals(1, SchoolReactionRules.burstDamage(0, false));
		assertEquals(4, SchoolReactionRules.burstDamage(3, false));
		assertEquals(6, SchoolReactionRules.burstDamage(5, false));
		assertEquals(6, SchoolReactionRules.burstDamage(99, false));
		assertEquals(2, SchoolReactionRules.splashDamage(3, false));
	}

	@Test
	void aWearersBurstDealsThreeAndTheDepthToEight() {
		assertEquals(3, SchoolReactionRules.burstDamage(0, true));
		assertEquals(4, SchoolReactionRules.burstDamage(1, true));
		assertEquals(8, SchoolReactionRules.burstDamage(5, true));
		assertEquals(8, SchoolReactionRules.burstDamage(99, true));
		assertEquals(3, SchoolReactionRules.splashDamage(3, true));
		assertEquals(4, SchoolReactionRules.splashDamage(5, true));
		for (int depth = 0; depth <= 5; depth++)
			assertTrue(SchoolReactionRules.burstDamage(depth, true) > SchoolReactionRules.burstDamage(depth, false));
	}

	@Test
	void oneBodyBurstsOnceInThreeSeconds() {
		assertTrue(SchoolReactionRules.ready(10, -1));
		assertFalse(SchoolReactionRules.ready(159, 100));
		assertTrue(SchoolReactionRules.ready(160, 100));
	}
}
