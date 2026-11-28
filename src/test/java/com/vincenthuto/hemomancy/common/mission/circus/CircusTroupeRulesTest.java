package com.vincenthuto.hemomancy.common.mission.circus;

import com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.Service;
import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * D-31 widened (owner, 2026-11-25, option C): the troupe turns an Unstained player away, and the Liberation steps are
 * the only exceptions. A player who is not Unstained is served everything.
 */
class CircusTroupeRulesTest {
	private static List<String> speakers() {
		List<String> speakers = new ArrayList<>();
		CircusCurriculum.lessons().forEach(lesson -> speakers.add(lesson.teacher()));
		speakers.add(CircusTroupeRules.THREADKEEPER);
		speakers.add(CircusTroupeRules.RINGMASTER);
		return speakers;
	}

	@Test
	void theUnstainedKeepOnlyTheLiberationSteps() {
		List<String> open = new ArrayList<>();
		for (String speaker : speakers()) {
			for (Service service : Service.values()) {
				assertTrue(CircusTroupeRules.serves(speaker, service, false), speaker + " refuses " + service + " to a non-Unstained player");
				if (CircusTroupeRules.serves(speaker, service, true)) open.add(speaker + " " + service);
			}
		}
		assertEquals(List.of("circus_understudy TESTIMONY", "circus_threadkeeper REPORT",
				"circus_ringmaster ATTENTION_ACT", "circus_ringmaster FINALE"), open);
	}

	@Test
	void theUnstainedFileOnlyTheMissingUnderstudy() {
		assertTrue(CircusTroupeRules.files("missing_understudy", true));
		assertFalse(CircusTroupeRules.files("empty_ring", true));
		assertFalse(CircusTroupeRules.files("wrong_audience", true));
		for (String quest : List.of("missing_understudy", "empty_ring", "wrong_audience"))
			assertTrue(CircusTroupeRules.files(quest, false), quest);
	}

	@Test
	void everySchoolEventNamesItsService() {
		assertEquals(Optional.of(Service.SCHOOLING), CircusTroupeRules.service("circus_school_teach"));
		assertEquals(Optional.of(Service.SCHOOLING), CircusTroupeRules.service("circus_school_key"));
		assertEquals(Optional.of(Service.SCHOOLING), CircusTroupeRules.service("circus_school_practical"));
		assertEquals(Optional.of(Service.SCHOOLING), CircusTroupeRules.service("circus_school_guest"));
		assertEquals(Optional.of(Service.TESTIMONY), CircusTroupeRules.service("circus_school_testimony"));
		assertEquals(Optional.of(Service.INSPECTION), CircusTroupeRules.service("circus_school_inspect"));
		assertEquals(Optional.of(Service.REPORT), CircusTroupeRules.service("circus_school_report"));
		assertEquals(Optional.of(Service.CLAIM), CircusTroupeRules.service("circus_school_claim"));
		assertEquals(Optional.empty(), CircusTroupeRules.service("circus_begin_finale"));
	}

	@Test
	void theRingmasterKeepsTheAttentionActThenOnlyTheFinale() {
		assertEquals(Service.ATTENTION_ACT, CircusTroupeRules.ringmasterAct(0));
		assertEquals(Service.SUCCESSION_ACT, CircusTroupeRules.ringmasterAct(1));
		assertFalse(CircusTroupeRules.serves(CircusTroupeRules.RINGMASTER, CircusTroupeRules.ringmasterAct(1), true));
	}

	/** The one line each speaker turns the Unstained away with exists, and no two speakers share it. */
	@Test
	void everySpeakerTurnsTheUnstainedAwayInTheirOwnLine() {
		List<String> lines = new ArrayList<>();
		for (String speaker : speakers()) {
			String line = EnglishText.of(CircusTroupeRules.rejectionKey(speaker));
			assertFalse(lines.contains(line), speaker + " repeats another speaker's refusal");
			assertFalse(line.contains("—"), speaker + "'s refusal has an em dash");
			lines.add(line);
		}
		assertEquals("hemomancy.circus.school.circus_acrobat.status.unstained", CircusTroupeRules.rejectionKey("circus_acrobat"));
	}
}
