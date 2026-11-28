package com.vincenthuto.hemomancy.common.mission.circus;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CircusSchoolRulesTest {
    @Test void classroomEventsRequireTheCorrectLivingTeacherAndEligiblePlayer() {
        assertTrue(CircusSchoolRules.canTeach("circus_acrobat", "veinwing_vulture", 3, true, true, false, false));
        assertFalse(CircusSchoolRules.canTeach("circus_fire_eater", "veinwing_vulture", 4, true, true, false, false));
        assertFalse(CircusSchoolRules.canTeach("circus_acrobat", "veinwing_vulture", 3, true, true, true, false));
        assertFalse(CircusSchoolRules.canTeach("circus_acrobat", "veinwing_vulture", 3, true, false, false, false));
        assertFalse(CircusSchoolRules.canTeach("circus_stilt_walker", "scarlet_mummer", 3, true, true, false, false));
    }
    /** D-31 (faculty), 2026-11-25: every professor refuses an Unstained pupil; the clerk is not a professor. */
    @Test void everyProfessorRefusesAnUnstainedPupilAndTeachesAnyoneElse() {
        for (CircusCurriculum.Lesson lesson : CircusCurriculum.lessons()) {
            assertTrue(CircusSchoolRules.refusesPupil(lesson.teacher(), true), lesson.teacher());
            assertFalse(CircusSchoolRules.refusesPupil(lesson.teacher(), false), lesson.teacher());
            assertFalse(CircusSchoolRules.canTeach(lesson.teacher(), lesson.summon(), 9, true, true, false, true),
                    lesson.teacher() + " teaches an Unstained pupil");
            assertTrue(CircusSchoolRules.canTeach(lesson.teacher(), lesson.summon(), 9, true, true, false, false),
                    lesson.teacher() + " refuses an ordinary pupil");
        }
        assertFalse(CircusSchoolRules.refusesPupil("circus_threadkeeper", true));
    }
    @Test void guestRewardsCannotDuplicateDuringOverflowOrOnTheSameDay() {
        assertTrue(CircusSchoolRules.canEarnGuestReward(0, -1, 0));
        assertFalse(CircusSchoolRules.canEarnGuestReward(3, 3, 0));
        assertFalse(CircusSchoolRules.canEarnGuestReward(4, 3, 2));
        assertTrue(CircusSchoolRules.canEarnGuestReward(4, 3, 0));
    }
}
