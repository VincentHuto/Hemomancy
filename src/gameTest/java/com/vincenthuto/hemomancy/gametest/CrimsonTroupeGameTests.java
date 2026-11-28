package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.npc.circus.CircusPerformerEntity;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.CircusSchoolDialogue;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueNode;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueOption;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueTree;
import com.vincenthuto.hemomancy.common.entity.summon.BoundSummonBehavior;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.MarionetteCrossbarItem;
import com.vincenthuto.hemomancy.common.network.dialogue.DialogueOptionPacket;
import com.vincenthuto.hemomancy.common.rite.harbinger.PuppeteerTrialRiteController;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusApprenticeshipProgress;
import com.vincenthuto.hemomancy.common.mission.circus.CircusDemonstrations;
import com.vincenthuto.hemomancy.common.mission.circus.CircusSchoolQuests;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppetStrings;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerCommandMode;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerCrossbarCommands;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinitions;
import com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.UUID;

@GameTestHolder("crimson_troupe_validation")
@PrefixGameTestTemplate(false)
public final class CrimsonTroupeGameTests {
    private CrimsonTroupeGameTests() {}
    private static ServerPlayer pupil(GameTestHelper helper, int degree) { return StationUpgradeGameTests.claimant(helper, degree); }
    private static ItemStack crossbar(ServerPlayer player) {
        var stack = new ItemStack(ItemInit.marionette_crossbar.get());
        MarionetteCrossbarItem.bindCrossbar(stack, player); MarionetteCrossbarItem.addThread(stack, 200);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack); return stack;
    }
    private static <T extends CircusPerformerEntity> T teacher(GameTestHelper helper, ServerPlayer pupil, EntityType<T> type) {
        T teacher = type.create(helper.getLevel()); teacher.setPos(pupil.position().add(1, 0, 0));
        helper.getLevel().addFreshEntity(teacher); return teacher;
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void realProfessorDispatchRequiresDegreeBloodAndProximity(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 3);
        var fire = teacher(helper, player, EntityInit.circus_fire_eater.get());
        try {
            DialogueOptionPacket.dispatch(player, "circus_school_teach", fire.getId());
            helper.assertTrue(!CircusApprenticeshipProgress.instructionSatisfied(player, "cinder_bellows"), "D3 learned Bellows");
            HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(4);
            HemoCapabilityAccess.getBloodVolume(player).setActive(false);
            DialogueOptionPacket.dispatch(player, "circus_school_teach", fire.getId());
            helper.assertTrue(!CircusApprenticeshipProgress.instructionSatisfied(player, "cinder_bellows"), "inactive blood learned Bellows");
            HemoCapabilityAccess.getBloodVolume(player).setActive(true);
            player.setPos(player.position().add(20, 0, 0));
            helper.assertTrue(DialogueOptionPacket.dispatch(player, "circus_school_teach", fire.getId()) == null, "remote lesson packet accepted");
            player.setPos(fire.position());
            var result = DialogueOptionPacket.dispatch(player, "circus_school_teach", fire.getId());
            helper.assertTrue(result != null && result.wasRewardDelivered(), "legitimate professor did not teach");
            helper.assertTrue(player.getRecipeBook().contains(Hemomancy.rloc("cinder_bellows_frame")), "frame recipe not taught");
            helper.assertTrue(!CircusApprenticeshipProgress.knows(player, "cinder_bellows") && !CircusApprenticeshipProgress.practicalComplete(player, "cinder_bellows"), "instruction forged unlock or practical");
            helper.succeed();
        } finally { fire.discard(); player.discard(); }
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void ordealGateAndLegacyKnowledgeStaySeparate(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 4); var crossbar = crossbar(player);
        var fire = teacher(helper, player, EntityInit.circus_fire_eater.get());
        try {
            helper.assertTrue(!PuppeteerTrialRiteController.canBegin(player, crossbar, "cinder_bellows", 0, false), "untaught ordeal accepted");
            DialogueOptionPacket.dispatch(player, "circus_school_teach", fire.getId());
            // The ordeal itself runs on a stage in the Chamber of Will, which the GameTest world lacks: teaching must
            // clear the curriculum's gate, and the stage is then the only thing left to refuse it.
            helper.assertTrue(com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.mayBeginOrdeal("cinder_bellows",
                    HemoCapabilityAccess.getPlayerDegreeNumber(player),
                    CircusApprenticeshipProgress.instructionSatisfied(player, "cinder_bellows"), false), "taught ordeal refused");
            boolean stage = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(player) == null;
            helper.assertTrue(PuppeteerTrialRiteController.canBegin(player, crossbar, "cinder_bellows", 0, false) == stage,
                    "a taught ordeal is refused only for want of a stage");
            var hulk = PuppeteerSummonDefinitions.byName("gorebound_hulk").orElseThrow();
            HemoCapabilityAccess.getKnownSummons(player).learn(hulk);
            helper.assertTrue(CircusApprenticeshipProgress.instructionSatisfied(player, hulk.name())
                    && !CircusApprenticeshipProgress.practicalComplete(player, hulk.name()), "legacy shape lost or fake mastery awarded");
            helper.succeed();
        } finally { fire.discard(); player.discard(); }
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void demonstrationsBypassOwnershipCombatAndFinale(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 4);
        var fire = teacher(helper, player, EntityInit.circus_fire_eater.get());
        var stage = EntityInit.cinder_bellows.get().create(helper.getLevel());
        try {
            stage.setPos(fire.position().add(2, 0, 0)); stage.setNoAi(true); stage.setInvulnerable(true);
            stage.getPersistentData().putUUID(CircusDemonstrations.TEACHER, fire.getUUID()); helper.getLevel().addFreshEntity(stage);
            var before = new EntityTickEvent.Pre(stage); CircusDemonstrations.beforeTick(before);
            helper.assertTrue(before.isCanceled() && stage.isAlive(), "stage body entered ownership reconciliation");
            // The teacher is synced as owner only so clients can draw its control thread.
            helper.assertTrue(fire.getUUID().equals(stage.hemomancy$getOwnerUUID()) && !stage.hemomancy$isTrialSummon()
                    && !stage.canAttack(player), "stage body acquired a foreign owner, trial, or visitor target");
            var pupilBody = PuppeteerSummonFactory.create(PuppeteerSummonDefinitions.byName("gorebound_hulk").orElseThrow(),
                    helper.getLevel(), player, UUID.randomUUID(), 0).orElseThrow();
            helper.assertTrue(!pupilBody.canAttack(stage), "owned puppet targets an invulnerable demonstration");
            pupilBody.discard();
            var faculty = teacher(helper, player, EntityInit.circus_strongman.get());
            helper.assertTrue(!faculty.participatesInFinale() && fire.participatesInFinale(), "faculty expanded the original finale cast");
            faculty.discard(); fire.discard(); CircusDemonstrations.beforeTick(new EntityTickEvent.Pre(stage));
            helper.assertTrue(PuppetStrings.isUnspooling(stage), "orphan demonstration was not hauled away"); helper.succeed();
        } finally { stage.discard(); fire.discard(); player.discard(); }
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void guestOverflowAndClonePreserveExactPayment(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 4), clone = pupil(helper, 4);
        try {
            for (int i = 0; i < player.getInventory().items.size(); i++) player.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
            CircusSchoolQuests.guestReward(player);
            helper.assertTrue(CircusApprenticeshipProgress.state(player).getInt("guest.pending") == 4, "full inventory lost payment");
            clone.restoreFrom(player, false);
            helper.assertTrue(CircusApprenticeshipProgress.state(clone).getInt("guest.pending") == 4 && !CircusSchoolQuests.guestEligible(clone), "clone lost escrow or daily lock");
            for (int i = 0; i < clone.getInventory().items.size(); i++) clone.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
            clone.getInventory().items.set(0, ItemStack.EMPTY);
            helper.assertTrue(CircusSchoolQuests.claim(clone) && clone.getInventory().items.get(0).is(ItemInit.enthralling_filament.get())
                    && clone.getInventory().items.get(0).getCount() == 4 && !CircusSchoolQuests.claim(clone), "reserved payment duplicated or changed");
            helper.succeed();
        } finally { player.discard(); clone.discard(); }
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void primerRequiresARealActiveBodyAndOneInspectedCrossbar(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 4); Mob body = null;
        try {
            var definition = PuppeteerSummonDefinitions.byName("veinwing_vulture").orElseThrow();
            HemoCapabilityAccess.getKnownSummons(player).learn(definition);
            var crossbar = crossbar(player); MarionetteCrossbarItem.prepareSelectedSummon(crossbar, player, definition.name());
            helper.assertTrue(CircusSchoolQuests.inspect(player), "charged Crossbar rejected");
            UUID id = MarionetteCrossbarItem.ensureCrossbarId(crossbar);
            CircusSchoolQuests.observeControl(player, id, "command", definition.name());
            helper.assertTrue(!CircusApprenticeshipProgress.state(player).getBoolean("primer.command"), "command without a body counted");
            body = PuppeteerSummonFactory.create(definition, helper.getLevel(), player, id, 0).orElseThrow(); helper.getLevel().addFreshEntity(body);
            CircusSchoolQuests.observeControl(player, id, "call", definition.name());
            PuppeteerCrossbarCommands.setMode(player, crossbar, PuppeteerCommandMode.GUARD);
            CircusSchoolQuests.observeControl(player, UUID.randomUUID(), "recall", definition.name());
            helper.assertTrue(!CircusApprenticeshipProgress.state(player).getBoolean("primer.recall"), "another Crossbar completed primer");
            CircusSchoolQuests.observeControl(player, id, "recall", definition.name());
            helper.assertTrue(CircusSchoolQuests.report(player) && !CircusSchoolQuests.report(player), "primer reward missing or repeated");
            helper.succeed();
        } finally { if (body != null) body.discard(); player.discard(); }
    }
    @GameTest(template = "empty", timeoutTicks = 40)
    public static void newBodySaveAndAllyFilteringUseTheSharedLifecycle(GameTestHelper helper) {
        ServerPlayer player = pupil(helper, 4); var id = UUID.randomUUID();
        var definition = PuppeteerSummonDefinitions.byName("cinder_bellows").orElseThrow();
        var body = PuppeteerSummonFactory.create(definition, helper.getLevel(), player, id, 0).orElseThrow();
        var other = PuppeteerSummonFactory.create(PuppeteerSummonDefinitions.byName("gorebound_hulk").orElseThrow(), helper.getLevel(), player, id, 0).orElseThrow();
        var loaded = EntityInit.cinder_bellows.get().create(helper.getLevel());
        try {
            helper.assertTrue(!body.canAttack(player) && !body.canAttack(other), "Bellows targets allies");
            var tag = new CompoundTag(); body.saveWithoutId(tag); loaded.load(tag);
            helper.assertTrue(id.equals(loaded.hemomancy$getCrossbarUUID()) && player.getUUID().equals(loaded.hemomancy$getOwnerUUID())
                    && loaded.getMaxHealth() == 30 && loaded.getBreathCycle() == 0, "new body loses ownership or resumes an unsafe breath after reload");
            helper.succeed();
        } finally { body.discard(); other.discard(); loaded.discard(); player.discard(); }
    }

    /**
     * D-31 (faculty), owner 2026-11-25: every professor refuses an Unstained pupil in their own words, offers them no
     * lesson, key, practical or guest act and refuses a forged lesson; testimony (a Liberation step) stays. A pupil who
     * is not Unstained is still taught by each.
     */
    @GameTest(template = "empty", timeoutTicks = 60)
    public static void everyProfessorRefusesAnUnstainedPupilAndTeachesOthers(GameTestHelper helper) {
        ServerPlayer unstained = pupil(helper, 5);
        HemoCapabilityAccess.getUnstainedProgress(unstained).setBaselineRestored(true);
        ServerPlayer stained = pupil(helper, 5);
        try {
            for (var lesson : com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.lessons()) {
                String role = lesson.teacher();
                @SuppressWarnings("unchecked")
                EntityType<CircusPerformerEntity> type = (EntityType<CircusPerformerEntity>)
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(Hemomancy.rloc(role));
                CircusPerformerEntity teacher = teacher(helper, unstained, type);
                try {
                    DialogueTree tree = CircusSchoolDialogue.tree(teacher, unstained, false);
                    helper.assertTrue(tree.getNode("greeting").lines().contains("hemomancy.circus.school." + role + ".status.unstained"),
                            role + " does not refuse the Unstained pupil in their own line");
                    helper.assertFalse(tree.getNode("greeting").lines().contains("hemomancy.circus.school." + role + ".welcome"),
                            role + " gives an Unstained pupil their teaching welcome");
                    boolean schooling = false, testimony = false;
                    for (DialogueNode node : tree.nodes().values()) for (DialogueOption option : node.options()) {
                        schooling |= option.eventId() != null && CircusSchoolDialogue.SCHOOLING.contains(option.eventId());
                        testimony |= "circus_school_testimony".equals(option.eventId());
                    }
                    helper.assertFalse(schooling, role + " offers schooling to an Unstained pupil");
                    // D-31 widened: only the Retired Understudy's testimony is a Liberation step.
                    helper.assertTrue(testimony == role.equals("circus_understudy"),
                            role + (testimony ? " gives testimony Liberation does not need" : " withholds Liberation's testimony"));
                    var refused = DialogueOptionPacket.dispatch(unstained, "circus_school_teach", teacher.getId());
                    helper.assertTrue((refused == null || !refused.wasRewardDelivered())
                            && !CircusApprenticeshipProgress.instructionSatisfied(unstained, lesson.summon()),
                            role + " taught a forged lesson to an Unstained pupil");
                    helper.assertTrue(CircusSchoolDialogue.tree(teacher, stained, false).getNode("greeting").options().stream()
                            .anyMatch(option -> "circus_school_teach".equals(option.eventId())), role + " hides the lesson from a stained pupil");
                    var taught = DialogueOptionPacket.dispatch(stained, "circus_school_teach", teacher.getId());
                    helper.assertTrue(taught != null && taught.wasRewardDelivered()
                            && CircusApprenticeshipProgress.instructionSatisfied(stained, lesson.summon()),
                            role + " no longer teaches a pupil who is not Unstained");
                } finally { teacher.discard(); }
            }
            helper.succeed();
        } finally { unstained.discard(); stained.discard(); }
    }

    /**
     * D-31 widened (owner, 2026-11-25, option C): every school speaker (the seven professors and the Threadkeeper) turns an
     * Unstained visitor away with their one line and nothing else under it but Liberation's step (the Retired
     * Understudy's testimony, the Threadkeeper's report). A forged event for any closed service (schooling, another
     * professor's testimony, inspection, a report Liberation does not need, the filament claim) is refused with that line
     * and changes nothing, and a professor's key vial from before opens no Chamber ordeal. A visitor who is not Unstained
     * still gets each of them.
     */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theTroupeTurnsAnUnstainedVisitorAwayFromEveryClosedService(GameTestHelper helper) {
        java.util.List<String> speakers = new java.util.ArrayList<>();
        com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.lessons().forEach(lesson -> speakers.add(lesson.teacher()));
        speakers.add("circus_threadkeeper");
        java.util.List<String> events = java.util.List.of("circus_school_teach", "circus_school_key", "circus_school_practical",
                "circus_school_guest", "circus_school_testimony", "circus_school_inspect", "circus_school_report", "circus_school_claim");
        for (String role : speakers) {
            @SuppressWarnings("unchecked")
            EntityType<CircusPerformerEntity> type = (EntityType<CircusPerformerEntity>)
                    net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(Hemomancy.rloc(role));
            CapturedPlayer unstained = CapturedPlayer.create(helper), stained = CapturedPlayer.create(helper);
            CircusPerformerEntity teacher = null;
            try {
                for (CapturedPlayer visitor : java.util.List.of(unstained, stained)) {
                    visitor.player.setPos(helper.absolutePos(new BlockPos(5, 3, 5)).getCenter());
                    HemoCapabilityAccess.getInitiatoryDegree(visitor.player).setDegreeNumber(5);
                    HemoCapabilityAccess.getBloodVolume(visitor.player).setActive(true);
                }
                HemoCapabilityAccess.getUnstainedProgress(unstained.player).setBaselineRestored(true);
                teacher = teacher(helper, unstained.player, type);
                String refusal = com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.rejectionKey(role);
                String refusalText = net.minecraft.network.chat.Component.translatable(refusal).getString();

                // The tree: the refusal, the speaker's Liberation step if they keep one, and the way out.
                DialogueTree tree = CircusSchoolDialogue.tree(teacher, unstained.player, true);
                helper.assertTrue(tree.getNode("greeting").lines().equals(java.util.List.of(refusal)),
                        role + " greets an Unstained visitor with more than the refusal: " + tree.getNode("greeting").lines());
                java.util.Set<String> offered = new java.util.TreeSet<>();
                for (DialogueNode node : tree.nodes().values()) for (DialogueOption option : node.options()) {
                    helper.assertFalse(option.presentation().lore(), role + " offers an Unstained visitor a lore card");
                    if (option.eventId() != null) offered.add(option.eventId());
                }
                java.util.Set<String> kept = role.equals("circus_understudy") ? java.util.Set.of("circus_school_testimony")
                        : role.equals("circus_threadkeeper") ? java.util.Set.of("circus_school_report") : java.util.Set.of();
                helper.assertTrue(offered.equals(new java.util.TreeSet<>(kept)), role + " offers " + offered + ", not " + kept);
                helper.assertTrue(tree.getNode("history") == null && tree.getNode("colleagues") == null
                        && tree.getNode("aftermath") == null, role + " keeps a lore or aftermath node for an Unstained visitor");

                // Forged events for every closed service: the refusal, and nothing changes.
                var state = CircusApprenticeshipProgress.state(unstained.player);
                state.putInt("guest.pending", 4);
                state.putBoolean("primer.call", true); state.putBoolean("primer.command", true); state.putBoolean("primer.recall", true);
                crossbar(unstained.player);
                for (String event : events) {
                    if (kept.contains(event)) continue;
                    CompoundTag before = state.copy();
                    int acclimation = com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress.acclimation(unstained.player);
                    unstained.chat.clear();
                    var forged = DialogueOptionPacket.dispatch(unstained.player, event, teacher.getId());
                    helper.assertTrue(forged == null || !forged.wasRewardDelivered(), role + " delivered a forged " + event);
                    helper.assertTrue(CircusApprenticeshipProgress.state(unstained.player).equals(before)
                            && com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress.acclimation(unstained.player) == acclimation,
                            role + "'s forged " + event + " changed the Unstained visitor's school state");
                    helper.assertTrue(forged == null || unstained.said().contains(refusalText),
                            role + " refused " + event + " without the refusal: " + unstained.said());
                }
                helper.assertTrue(unstained.player.getInventory().countItem(ItemInit.enthralling_filament.get()) == 0,
                        "an Unstained visitor collected filaments owed from before");

                // The Threadkeeper files only The Missing Understudy for them, and hands out no points for it.
                if (role.equals("circus_threadkeeper")) {
                    for (String clue : new String[]{"stage", "loft", "quarters", "carousel"}) state.putBoolean("clue." + clue, true);
                    state.putBoolean("testimony.circus_understudy", true);
                    int acclimation = com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress.acclimation(unstained.player);
                    var filed = DialogueOptionPacket.dispatch(unstained.player, "circus_school_report", teacher.getId());
                    helper.assertTrue(filed != null && filed.wasRewardDelivered() && CircusSchoolQuests.hasUnderstudyReport(unstained.player),
                            "the Threadkeeper refuses Liberation's report");
                    helper.assertFalse(state.getBoolean("quest.empty_ring"), "the Threadkeeper filed An Empty Ring for an Unstained visitor");
                    helper.assertTrue(com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress.acclimation(unstained.player) == acclimation,
                            "the report handed an Unstained visitor acclimation");
                }
                if (role.equals("circus_understudy")) {
                    var told = DialogueOptionPacket.dispatch(unstained.player, "circus_school_testimony", teacher.getId());
                    helper.assertTrue(told != null && told.wasRewardDelivered() && state.getBoolean("testimony.circus_understudy"),
                            "the Retired Understudy withholds Liberation's testimony");
                }

                // A professor's key vial from before opens no Chamber ordeal for them.
                var lesson = com.vincenthuto.hemomancy.common.mission.circus.CircusCurriculum.forTeacher(role);
                if (lesson.isPresent()) {
                    state.putBoolean("taught." + lesson.get().summon(), true);
                    unstained.player.getInventory().add(com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealKey.vial(role));
                    unstained.chat.clear();
                    helper.assertFalse(PuppeteerTrialRiteController.canBegin(unstained.player, unstained.player.getMainHandItem(),
                            lesson.get().summon(), 0, true), role + "'s ordeal begins for an Unstained visitor with an old key");
                    helper.assertTrue(unstained.said().contains(refusalText), role + "'s ordeal refuses without the line: " + unstained.said());
                    var stainedCrossbar = crossbar(stained.player);
                    CircusApprenticeshipProgress.state(stained.player).putBoolean("taught." + lesson.get().summon(), true);
                    boolean stage = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(stained.player) == null;
                    helper.assertTrue(PuppeteerTrialRiteController.canBegin(stained.player, stainedCrossbar, lesson.get().summon(), 0, false) == stage,
                            role + "'s ordeal is refused to a taught visitor who is not Unstained for anything but the stage");
                }

                // Everyone else is still served: the welcome, the lore, the testimony.
                DialogueTree open = CircusSchoolDialogue.tree(teacher, stained.player, true);
                helper.assertTrue(open.getNode("greeting").lines().contains("hemomancy.dialogue.circus_performer.welcome")
                        && open.getNode("history") != null && open.getNode("colleagues") != null && open.getNode("aftermath") != null,
                        role + " no longer welcomes or talks with a visitor who is not Unstained");
                var testimony = DialogueOptionPacket.dispatch(stained.player, "circus_school_testimony", teacher.getId());
                helper.assertTrue(testimony != null && testimony.wasRewardDelivered()
                        && CircusApprenticeshipProgress.state(stained.player).getBoolean("testimony." + role),
                        role + " no longer gives testimony to a visitor who is not Unstained");
            } finally {
                if (teacher != null) teacher.discard();
                unstained.close();
                stained.close();
            }
        }
        helper.succeed();
    }
}
