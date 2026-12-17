package com.vincenthuto.hemomancy.common.mission.voyager;

import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules.Reason;
import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules.mayHear;
import static com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules.mayRecord;
import static com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules.recordsThisTick;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Long Dive's rules (2026-12-10): who may record a whale's song, when a second counts, and who hears it played. */
class WhaleSongRulesTest {
	@Test
	void whoMayRecord() {
		assertEquals(Reason.QUEST, mayRecord(true, false, false, false, false, false));
		assertEquals(Reason.NONE, mayRecord(false, false, false, false, false, false), "not on the quest");
		assertEquals(Reason.NONE, mayRecord(true, true, true, false, false, false), "already recorded and carried");
		assertEquals(Reason.ATONE, mayRecord(true, false, false, true, true, false));
		assertEquals(Reason.REPLACE, mayRecord(true, false, false, true, false, false));
		assertEquals(Reason.NONE, mayRecord(true, false, false, true, false, true), "still has the charm");
	}

	@Test
	void aLostRecordingMayBeCarvedAgain() {
		assertEquals(Reason.QUEST, mayRecord(true, true, false, false, false, false), "recorded, cylinder gone, not handed in");
		assertEquals(Reason.ATONE, mayRecord(true, true, false, true, true, false), "a marked player's lost recording");
		assertEquals(Reason.NONE, mayRecord(false, true, false, false, false, false), "not on the quest");
	}

	@Test
	void aSecondCountsOnlyInWaterWithABlankCylinderNearAWhale() {
		assertTrue(recordsThisTick(Reason.QUEST, true, true, 12.0));
		assertFalse(recordsThisTick(Reason.QUEST, false, true, 3.0), "not in water");
		assertFalse(recordsThisTick(Reason.QUEST, true, false, 3.0), "no blank cylinder");
		assertFalse(recordsThisTick(Reason.QUEST, true, true, 12.5), "too far");
		assertFalse(recordsThisTick(Reason.NONE, true, true, 3.0), "may not record");
	}

	@Test
	void onlyARecorderWhoHasNotHeardItHearsIt() {
		assertTrue(mayHear(true, true, false));
		assertFalse(mayHear(true, false, false));
		assertFalse(mayHear(false, true, false));
		assertFalse(mayHear(true, true, true));
	}

	@Test
	void theNumbersAreTheSpecsFirstGuesses() {
		assertEquals(12.0D, WhaleSongRules.RECORD_RANGE);
		assertEquals(1200, WhaleSongRules.RECORD_TICKS);
		assertEquals(8.0D, WhaleSongRules.HEAR_RADIUS);
	}
}
