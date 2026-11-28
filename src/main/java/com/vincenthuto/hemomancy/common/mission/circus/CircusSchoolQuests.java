package com.vincenthuto.hemomancy.common.mission.circus;

import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinitions;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.MarionetteCrossbarItem;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusApprenticeshipProgress;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;

public final class CircusSchoolQuests {
    private CircusSchoolQuests() {}
    public static String nextStep(ServerPlayer player, String role) {
        var lesson = CircusCurriculum.forTeacher(role).orElse(null);
        if (lesson == null) return "preparation";
        if (CircusApprenticeshipProgress.refusedPupil(player, role)) return "unstained";
        if (!ProgressionGates.hasDegree(player, lesson.degree())) return "degree";
        if (!CircusApprenticeshipProgress.instructionSatisfied(player, lesson.summon())) return "lesson";
        if (!CircusApprenticeshipProgress.knows(player, lesson.summon())) return "ordeal";
        return CircusApprenticeshipProgress.practicalComplete(player, lesson.summon()) ? "mastered" : "practical";
    }
    public static boolean inspect(ServerPlayer player) {
        if (!ProgressionGates.hasDegree(player, 3)) {
            player.displayClientMessage(Component.translatable("message.hemomancy.circus.school.inspect_degree"), false);
            return false;
        }
        for (ItemStack stack : new ItemStack[]{player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.getItem() instanceof MarionetteCrossbarItem && MarionetteCrossbarItem.validateControl(stack, player, false)
                    && MarionetteCrossbarItem.getThread(stack) > 0) {
                var state = CircusApprenticeshipProgress.state(player);
                UUID id = MarionetteCrossbarItem.ensureCrossbarId(stack);
                if (!state.hasUUID("primer.crossbar") || !id.equals(state.getUUID("primer.crossbar"))) {
                    state.remove("primer.call"); state.remove("primer.command"); state.remove("primer.recall");
                }
                state.putUUID("primer.crossbar", id);
                player.displayClientMessage(Component.translatable("hemomancy.circus.school.inspected"), false);
                return true;
            }
        }
        player.displayClientMessage(Component.translatable("hemomancy.circus.school.inspect_failed"), false);
        return false;
    }
    public static void observeControl(ServerPlayer player, UUID crossbar, String action, String summon) {
        var state = CircusApprenticeshipProgress.state(player);
        if (state.hasUUID("primer.crossbar") && state.getUUID("primer.crossbar").equals(crossbar)
                && CircusApprenticeshipProgress.knows(player, summon)) {
            if (action.equals("call")) { state.putString("primer.shape", summon); state.putBoolean("primer.call", true); }
            else if (summon.equals(state.getString("primer.shape")) && state.getBoolean("primer.call")) {
                if (action.equals("command") && MarionetteCrossbarItem.activeSummonsForOwner(player).stream().anyMatch(body ->
                        body instanceof com.vincenthuto.hemomancy.common.entity.summon.BoundPuppeteerSummon bound
                        && crossbar.equals(bound.hemomancy$getCrossbarUUID()) && summon.equals(bound.hemomancy$getSummonName()))) state.putBoolean("primer.command", true);
                if (action.equals("recall") && state.getBoolean("primer.command")) state.putBoolean("primer.recall", true);
            }
        }
        if (action.equals("recall")) CircusPracticalController.recall(player, crossbar, summon);
    }
    public static void testimony(ServerPlayer player, String role) {
        CircusApprenticeshipProgress.state(player).putBoolean("testimony." + role, true);
    }
    /** D-30: any one of the three school reports is on record. */
    public static boolean hasAnyReport(net.minecraft.world.entity.player.Player player) {
        var state = CircusApprenticeshipProgress.state(player);
        return state.getBoolean("quest.empty_ring") || state.getBoolean("quest.wrong_audience")
                || state.getBoolean("quest.missing_understudy");
    }
    public static boolean hasUnderstudyReport(net.minecraft.world.entity.player.Player player) {
        return CircusApprenticeshipProgress.state(player).getBoolean("quest.missing_understudy");
    }
    /** Files every finished report; for an Unstained player only The Missing Understudy ({@link CircusTroupeRules#files}). */
    public static boolean report(ServerPlayer player) {
        boolean unstained = CircusTroupeRules.turnsAway(player);
        boolean delivered = false;
        if (CircusTroupeRules.files("empty_ring", unstained) && emptyRingDone(player))
            delivered |= finish(player, "empty_ring", 100);
        if (CircusTroupeRules.files("wrong_audience", unstained) && wrongAudienceDone(player))
            delivered |= finish(player, "wrong_audience", 150);
        if (CircusTroupeRules.files(CircusTroupeRules.LIBERATION_REPORT, unstained) && missingUnderstudyDone(player))
            delivered |= finish(player, CircusTroupeRules.LIBERATION_REPORT, 150);
        player.displayClientMessage(Component.translatable("hemomancy.circus.school." + (delivered ? "report_complete" : "report_incomplete")), false);
        return delivered;
    }
    /** Whether a report now would complete an investigation not yet reported. */
    public static boolean reportReady(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        boolean unstained = CircusTroupeRules.turnsAway(player);
        return (CircusTroupeRules.files("empty_ring", unstained) && emptyRingDone(player) && !state.getBoolean("quest.empty_ring"))
                || (CircusTroupeRules.files("wrong_audience", unstained) && wrongAudienceDone(player)
                        && !state.getBoolean("quest.wrong_audience"))
                || (missingUnderstudyDone(player) && !state.getBoolean("quest.missing_understudy"));
    }
    private static boolean emptyRingDone(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        return state.getBoolean("primer.call") && state.getBoolean("primer.command") && state.getBoolean("primer.recall");
    }
    private static boolean wrongAudienceDone(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        return ProgressionGates.hasDegree(player, 4) && state.getBoolean("testimony.circus_stilt_walker")
                && state.getBoolean("testimony.circus_knife_thrower")
                && CircusApprenticeshipProgress.practicalComplete(player, PuppeteerSummonDefinitions.SCARLET_MUMMER)
                && CircusApprenticeshipProgress.practicalComplete(player, PuppeteerSummonDefinitions.MARROW_SPITTER);
    }
    private static boolean missingUnderstudyDone(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        return state.getBoolean("clue.stage") && state.getBoolean("clue.loft") && state.getBoolean("clue.quarters")
                && state.getBoolean("testimony.circus_understudy") && state.getBoolean("clue.carousel");
    }
    private static boolean finish(ServerPlayer player, String quest, int points) {
        var state = CircusApprenticeshipProgress.state(player);
        if (state.getBoolean("quest." + quest)) return false;
        state.putBoolean("quest." + quest, true);
        // A report's acclimation is the troupe's to hand out; an Unstained filer gets the record and no points.
        if (CircusTroupeRules.serves(player, CircusTroupeRules.THREADKEEPER, CircusTroupeRules.Service.ACCLIMATION))
            CircusPlayerProgress.awardMilestone(player, quest, points);
        return true;
    }
    public static boolean guestEligible(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        return CircusSchoolRules.canEarnGuestReward(player.serverLevel().getDayTime() / 24000,
                state.contains("guest.day") ? state.getLong("guest.day") : -1, state.getInt("guest.pending"));
    }
    public static void guestReward(ServerPlayer player) {
        if (!guestEligible(player)) return;
        var state = CircusApprenticeshipProgress.state(player);
        state.putLong("guest.day", player.serverLevel().getDayTime() / 24000);
        state.putInt("guest.pending", 4);
        claim(player);
    }
    public static boolean claim(ServerPlayer player) {
        var state = CircusApprenticeshipProgress.state(player);
        int pending = state.getInt("guest.pending");
        int owed = pending;
        if (pending <= 0) {
            player.displayClientMessage(Component.translatable("message.hemomancy.circus.school.nothing_to_claim"), false);
            return false;
        }
        // Slot insertion preserves exact overflow even for creative players with a full inventory.
        for (int slot = 0; slot < player.getInventory().items.size() && pending > 0; slot++) {
            ItemStack held = player.getInventory().items.get(slot);
            if (held.isEmpty()) { player.getInventory().items.set(slot, new ItemStack(ItemInit.enthralling_filament.get(), pending)); pending = 0; }
            else if (held.is(ItemInit.enthralling_filament.get())) {
                int inserted = Math.min(pending, Math.max(0, held.getMaxStackSize() - held.getCount()));
                held.grow(inserted); pending -= inserted;
            }
        }
        state.putInt("guest.pending", pending);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(pending == 0
                ? Component.translatable("hemomancy.circus.school.reward.delivered", owed)
                : Component.translatable("hemomancy.circus.school.reward", pending), false);
        return pending == 0;
    }
}
