package com.vincenthuto.hemomancy.common.mission.circus;

public final class CircusSchoolRules {
    private CircusSchoolRules() {}
    public static boolean canTeach(String teacher, String summon, int degree, boolean active,
                                   boolean alive, boolean spectator, boolean unstained) {
        return active && alive && !spectator && !refusesPupil(teacher, unstained) && CircusCurriculum.lesson(summon)
                .map(lesson -> lesson.teacher().equals(teacher) && degree >= lesson.degree()).orElse(false);
    }
    /**
     * D-31 (faculty), owner 2026-11-25: a professor schools no pupil whose Unstained state blocks Harbinger progress
     * (lesson, ordeal key, practical or guest act); the troupe's own table decides ({@link CircusTroupeRules}). The
     * Threadkeeper is the clerk, not a professor.
     */
    public static boolean refusesPupil(String teacher, boolean unstained) {
        return CircusCurriculum.forTeacher(teacher).isPresent()
                && !CircusTroupeRules.serves(teacher, CircusTroupeRules.Service.SCHOOLING, unstained);
    }
    public static boolean canEarnGuestReward(long day, long lastDay, int pending) {
        return day > lastDay && pending == 0;
    }
}
