package com.vincenthuto.hemomancy.common.capability.player.harbinger.circus;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonTrialEvents;
import com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum;
import com.vincenthuto.hemomancy.common.mission.circus.CircusSchoolRules;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** The apprenticeship record lives in the CircusProgress attachment, so it survives death with pending rewards. */
public final class CircusApprenticeshipProgress {
    private CircusApprenticeshipProgress() {}

    public static CompoundTag state(Player player) {
        return HemoCapabilityAccess.circusProgress(player).apprenticeship();
    }

    /** The in-game day a professor last gave their ordeal key, or -1 if never (Chamber ordeals, 2026-11-17). */
    public static long ordealKeyDay(Player player, String role) {
        CompoundTag keys = state(player).getCompound("ordeal_keys");
        return keys.contains(role) ? keys.getLong(role) : -1L;
    }

    public static void setOrdealKeyDay(Player player, String role, long day) {
        CompoundTag keys = state(player).getCompound("ordeal_keys");
        keys.putLong(role, day);
        state(player).put("ordeal_keys", keys);
    }

    public static boolean knows(Player player, String summon) {
        return HemoCapabilityAccess.getKnownSummons(player).getKnownSummonNames().contains(summon);
    }

    public static boolean instructionSatisfied(Player player, String summon) {
        return CircusCurriculum.instructionSatisfied(state(player).getBoolean("taught." + summon), knows(player, summon));
    }

    /** Whether {@code teacher} refuses to school {@code player}: the pact's own Unstained check (D-31, faculty). */
    public static boolean refusedPupil(Player player, String teacher) {
        return CircusSchoolRules.refusesPupil(teacher, com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.turnsAway(player));
    }

    public static boolean teach(ServerPlayer player, String summon) {
        var lesson = CircusCurriculum.lesson(summon).orElse(null);
        if (lesson == null || refusedPupil(player, lesson.teacher()) || !player.isAlive() || player.isSpectator()
                || !ProgressionGates.hasDegree(player, lesson.degree())
                || !ProgressionGates.isBloodActive(player)) return false;
        state(player).putBoolean("taught." + summon, true);
        CircusSchoolKnowledge.discover(player, summon);
        PuppeteerSummonTrialEvents.awardOrdealRecipes(player, HemoCapabilityAccess.getPlayerDegreeNumber(player));
        return true;
    }

    public static boolean practicalComplete(Player player, String summon) {
        return state(player).getBoolean("practical." + summon);
    }

    /** Whether {@link #completePractical} would record {@code summon}'s practical now. */
    public static boolean canCompletePractical(Player player, String summon) {
        return knows(player, summon) && CircusCurriculum.lesson(summon).isPresent() && !practicalComplete(player, summon);
    }

    public static boolean completePractical(ServerPlayer player, String summon) {
        if (!canCompletePractical(player, summon)) return false;
        state(player).putBoolean("practical." + summon, true);
        CircusPlayerProgress.awardMilestone(player, "practical." + summon, 100);
        return true;
    }
}
