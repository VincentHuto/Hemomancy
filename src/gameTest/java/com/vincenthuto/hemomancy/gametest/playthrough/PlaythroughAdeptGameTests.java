package com.vincenthuto.hemomancy.gametest.playthrough;

import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerVoyagerEntity;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.CourtDiscoveryDialogue;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryActivationService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperamentEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumBloodFlow;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularDiagnosisRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.ChamberVisitService;
import com.vincenthuto.hemomancy.common.encounter.carve.ChamberCrackRules;
import com.vincenthuto.hemomancy.common.encounter.carve.MindSpikePlanting;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueNode;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.HarbingerCicatrixAnchoriteDialogueTrees;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.HarbingerMnemonistDialogueTrees;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.HarbingerVicarDialogueTrees;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.VeinMasonScarLesson;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerVicarEntity;
import com.vincenthuto.hemomancy.common.entity.utility.ArborOfWillEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.event.MachineAccessEvents;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.menu.tile.functional.MasonsEffigyMenu;
import com.vincenthuto.hemomancy.common.mission.cicatrix_anchorite.VeinMasonAssignments;
import com.vincenthuto.hemomancy.common.mission.shared.HarbingerChapterMilestone;
import com.vincenthuto.hemomancy.common.mission.shared.HarbingerChapterProgression;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.scars.PacketPrepareScarPattern;
import com.vincenthuto.hemomancy.common.network.scar.ScarCarveStatePacket;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.recipe.RecipeDegreeGates;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRitePhase;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteTargetGeometry;
import com.vincenthuto.hemomancy.common.rite.sigil.CardinalRiteSigilPlacementRules;
import com.vincenthuto.hemomancy.common.rite.sigil.CardinalRiteSigilRules;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilDefinition;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilRegistry;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.SomaticLoomBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.MasonsEffigyBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import com.vincenthuto.hemomancy.config.HemoServerConfig;
import com.vincenthuto.hemomancy.gametest.ChamberFixtures;
import com.vincenthuto.hemomancy.gametest.LoomWeaveTestSupport;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Band d4_adept: the Harbinger player from the Sanguine Brotherhood (Degree 4) through the Vein-Mason chapter and the
 * Crimson Lodge into Degree 5, played as a person plays it. The Vicar's Mason's Respite directive and map, the Cicatrix
 * Anchorite's lessons at the Respite yard (the Somnolent Seat into the student's own Chamber, where the Mind Spike
 * cracks the sky and the first scar is carved with the Vivianite Scalpel; the Iron Brazier; the Mason's Effigy), the
 * Crimson Lodge rank rite, the continuation kit, and the Mason's fifth-Degree strain, diagnosis, treatment and reward.
 *
 * <p>Preconditions that are not under test are set by {@link PlaythroughStates} or a labelled {@code // ARRANGE}
 * line; every step under test goes through the entry point a real client reaches: the dialogue payload handlers,
 * {@code useOn} of a block, a held channel ({@code hold}), the Effigy payload through {@link PayloadContexts}, the
 * Scalpel held through the living use tick, a planted Living Staff and Blood Projection for rites, and real damage
 * then respawn. Decision probes are {@code required = false} and carry a {@code // DECISION:} line: they assert what
 * a player would expect and log what happens.
 */
@GameTestHolder("playthrough_validation")
@PrefixGameTestTemplate(false)
public final class PlaythroughAdeptGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "playthrough_d4_adept";
	private static final String RITES = "playthrough_d4_adept_rites";
	/** Tests that go into the Chamber of Will: the dimension and its visits are server-wide. */
	private static final String CHAMBER = "playthrough_d4_adept_chamber";

	private static final String UNREADY = "hemomancy.dialogue.event.vein_mason_unready";
	private static final String KNOWN = "hemomancy.dialogue.event.vein_mason_known";
	private static final String REWARD_UNREADY = "hemomancy.dialogue.event.vein_mason_reward_unready";
	private static final String REWARD_KNOWN = "hemomancy.dialogue.event.vein_mason_reward_known";
	private static final String RESPITE_KNOWN = "hemomancy.dialogue.event.vicar_masons_respite_known";
	private static final String RESPITE_MAP_SAID = "hemomancy.dialogue.event.vicar_masons_respite_map";
	private static final String MAP_NOT_FOUND = "item.hemomancy.masons_respite_map.not_found";
	private static final String MAP_POINTS = "item.hemomancy.masons_respite_map.points";
	private static final String TEMPLATE_NOT_PROOF = "message.hemomancy.scar_brazier_rite.the_loadout_takes_but_the_vein";
	private static final String RANK_SEALED = "message.hemomancy.cardinal_rite_activation.the_rank_rite_remains_sealed_complete";
	private static final String VEIN_MASON_CHAPTER = "milestone.hemomancy.chapter.vein_mason";
	private static final String SPIKE_UNNEEDED = "hemomancy.dialogue.event.vein_mason_spike_unneeded";
	private static final String SPIKE_CRACKED = "hemomancy.dialogue.event.vein_mason_spike_cracked";
	private static final String DIAGNOSIS_SAID = "hemomancy.dialogue.event.anchorite_diagnosis";

	/** Where every test that uses the Respite yard builds it (the Anchorite stands here). */
	private static final int RESPITE_X = 8;
	private static final int RESPITE_Z = 8;
	/** The yard spot in reach of the Anchorite, Seat, Effigy and Brazier. */
	private static final int YARD_X = 10;
	private static final int YARD_Z = 10;
	/** The rite ground: relative y 3 puts the Focus in the template's floor layer (y 4). */
	private static final BlockPos RITE_ORIGIN = new BlockPos(24, 3, 12);

	private PlaythroughAdeptGameTests() {
	}

	// =================================================================================================================
	// The chain from the previous band
	// =================================================================================================================

	/**
	 * The real D3 Main replayed from {@code initiateD3}: the Mnemonist teaches and indexes the Woven Vessel, the Loom
	 * weaves Blood Shot (stocked, chosen and paid by the player, the engram threaded), and the Sanguine Brotherhood
	 * runs its ceremony on its floor with the pillars and powder brazier the player sets. The result must be the state
	 * {@link PlaythroughStates#adeptD4} claims.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 6000, batch = RITES)
	public static void adeptChainFromPreviousBand(GameTestHelper helper) {
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 8, 6));
		PlaythroughStates.initiateD3(p); // ARRANGE: the D3 band's end state
		PlaythroughClock clock = PlaythroughClock.start(helper);
		chain(helper, p, clock);
		clock.run();
	}

	/**
	 * The D3 to D4 chain as steps on {@code clock}, for {@link #adeptChainFromPreviousBand} and the full run: sets up a
	 * Mnemonist, the Loom spot and the Sanguine Brotherhood floor now, then plays the Woven Vessel, the Blood Shot weave
	 * and the Brotherhood, and ends checking the player against {@link PlaythroughStates#adeptD4}. {@code p} must be a
	 * fresh Initiate.
	 */
	public static void chain(GameTestHelper helper, PlaythroughPlayer p, PlaythroughClock clock) {
		BlockPos spot = PlaythroughSites.stand(helper, 8, 6);
		PlaythroughSites.OutpostWing wing = PlaythroughSites.outpostWing(helper, spot, PlaythroughNpcs.Role.MNEMONIST);
		Entity mnemonist = wing.get(PlaythroughNpcs.Role.MNEMONIST);
		p.moveTo(spot);
		PlaythroughStates.blood(p, 2400); // ARRANGE
		tools(p); // ARRANGE: the Living Staff and the two utilities a D3 player carries
		BlockPos loomPos = PlaythroughSites.stand(helper, 8, 18);
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), "sanguine_brotherhood");
		clock
				.then(() -> {
					DialogueView first = p.talkTo(mnemonist);
					first.assertLangKeys(helper, "the Mnemonist at D3");
					if (first.offers(HarbingerMnemonistDialogueTrees.EVENT_BLANK_MEMORY_RECIPE)) {
						p.choose(mnemonist, HarbingerMnemonistDialogueTrees.EVENT_BLANK_MEMORY_RECIPE);
					}
					// ARRANGE: the blank is crafted and the archive bought (the D3 band covers both).
					p.give(new ItemStack(ItemInit.hematic_memory.get()));
					p.give(new ItemStack(Items.BOOK));
					p.give(new ItemStack(Items.INK_SAC));
					p.give(new ItemStack(Items.PAPER, 3));
					DialogueView ready = p.talkTo(mnemonist);
					helper.assertTrue(ready.offers(HarbingerMnemonistDialogueTrees.EVENT_WOVEN_VESSEL_TURN_IN),
							"the Mnemonist takes the Woven Vessel turn-in: " + ready);
					Outcome turnIn = p.choose(mnemonist, HarbingerMnemonistDialogueTrees.EVENT_WOVEN_VESSEL_TURN_IN);
					turnIn.earned(adv(HarbingerAdvancementGranter.ADV_MNEMONIST_WOVEN_VESSEL_COMPLETE))
							.gave(ItemInit.bleeding_bulb.get(), 1).gave(ItemInit.vivacious_enzyme.get(), 3);
					// ARRANGE: the Loom raised (its Working craft is the D3 band's).
					set(helper, loomPos, BlockInit.somatic_loom.get());
					MachineAccessEvents.awardMachineCrafted(p.player(), BlockInit.somatic_loom.get()); // ARRANGE: raised by this player
					p.moveTo(loomPos.north(2));
					wieldStack(p, s -> s.is(ItemInit.hematic_memory.get()), "blank memory");
					p.useOn(loomPos);
					wieldStack(p, s -> s.is(ItemInit.bleeding_bulb.get()), "bleeding bulb");
					p.useOn(loomPos);
					for (int i = 0; i < 3 && p.count(ItemInit.vivacious_enzyme.get()) > 0; i++) {
						wieldStack(p, s -> s.is(ItemInit.vivacious_enzyme.get()), "vivacious enzyme");
						p.useOn(loomPos);
					}
					SomaticLoomBlockEntity loom = loom(p, loomPos);
					for (int click = 0; click < 6 && !weavesBloodShot(p, loom); click++) {
						emptyHand(p);
						p.useOn(loomPos);
					}
					helper.assertTrue(weavesBloodShot(p, loom), "empty-hand clicks choose Blood Shot on the Loom");
				})
				.step(() -> p.holdUntil(ItemInit.blood_projection.get(), 200, () -> Vec3.atCenterOf(loomPos),
						() -> loom(p, loomPos).isWeaving()))
				.then(() -> {
					SomaticLoomBlockEntity loom = loom(p, loomPos);
					helper.assertTrue(loom.isWeaving(), "Projection pays the Blood Shot weave; " + p.last());
					helper.assertTrue(LoomWeaveTestSupport.weaveAll(p.player().serverLevel(), loomPos, loom, p.player()),
							"the engram threads and the weave finishes");
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_MNEMONIST_FIRST_WEAVE_COMPLETE)),
							"the first weave is recorded for the weaver");
					p.moveTo(riteStand(floor));
				});
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus()))
				.then(() -> {
					List<String> drift = new ArrayList<>();
					if (p.degree() != 4) drift.add("degree " + p.degree());
					for (ResourceLocation id : List.of(HarbingerAdvancementGranter.ADV_MNEMONIST_WOVEN_VESSEL_COMPLETE,
							HarbingerAdvancementGranter.ADV_MNEMONIST_FIRST_WEAVE_COMPLETE,
							HarbingerAdvancementGranter.ADV_MNEMONIST_WOVEN_VESSEL_FINISHED,
							HarbingerAdvancementGranter.ADV_DEGREE_4_ADEPT)) {
						if (!p.has(adv(id))) drift.add("missing " + id);
					}
					PlaythroughLog.note(helper, "real D3 Main end state vs adeptD4: " + (drift.isEmpty() ? "same" : drift)
							+ "; rite " + p.last());
					helper.assertTrue(drift.isEmpty(), "the real D3 Main ends where adeptD4 says: " + drift);
				});
	}


	/**
	 * The real D4 Main from {@code adeptD4}: the Vicar's directive and map, the Anchorite's first lesson at the Respite
	 * yard, the first scar carved in the student's own Chamber from the Respite's Seat, the Effigy's personal pattern,
	 * the loadout committed, then the Crimson Lodge. The player must end where {@link PlaythroughStates#illuminatusD5}
	 * puts a fixture player, short of the continuation kit (that is claimed after the Lodge, and is its own test). It
	 * goes into the Chamber, so it runs in the Chamber batch.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = CHAMBER)
	public static void illuminatusChainFromPreviousBand(GameTestHelper helper) {
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.adeptD4(p); // ARRANGE: the D3 band's end state
		PlaythroughClock clock = PlaythroughClock.start(helper);
		lodgeChain(helper, p, clock);
		clock.run();
	}

	/**
	 * The D4 to D5 chain as steps on {@code clock}, for {@link #illuminatusChainFromPreviousBand} and the full run: sets
	 * up a Vicar, the Mason's Respite yard and the Crimson Lodge floor now, then plays the Vein-Mason chapter and the
	 * Lodge and ends comparing the player's advancements with {@link PlaythroughStates#illuminatusD5}. {@code p} must
	 * be a fresh Adept.
	 */
	public static void lodgeChain(GameTestHelper helper, PlaythroughPlayer p, PlaythroughClock clock) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 4, 16));
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), "illuminatus_rite");
		p.moveTo(PlaythroughSites.stand(helper, 6, 16));
		PlaythroughStates.blood(p, 2000); // ARRANGE: a rested Adept's pool
		tools(p); // ARRANGE: the Living Staff and the two utilities an Adept carries
		VeinMasonScarLesson.Lesson[] lesson = new VeinMasonScarLesson.Lesson[1];
		clock
				.then(() -> {
					DialogueView view = p.approach(vicar).talkTo(vicar);
					view.assertLangKeys(helper, "the D4 Vicar").assertNoDeadEnds(helper, "the D4 Vicar");
					helper.assertTrue(view.offers(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE),
							"the D4 Vicar sends the player to the Mason's Respite: " + view);
					Outcome directive = p.choose(vicar, HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE);
					directive.earned(adv(HarbingerAdvancementGranter.ADV_VICAR_MASONS_RESPITE_DIRECTIVE))
							.gave(ItemInit.masons_respite_map.get(), 1);
					p.moveTo(yard(helper));
					DialogueView anchorite = p.talkTo(respite.anchorite());
					anchorite.assertLangKeys(helper, "the Anchorite at D4").assertNoDeadEnds(helper, "the Anchorite at D4");
					lesson[0] = takeFirstLesson(p, respite);
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_LESSON)), "the first lesson");
				});
		// The scar to carve is known only once the lesson is taken, so the carve reads it when its steps run.
		carveFromTheSeat(clock, p, respite, () -> lesson[0], new double[1]);
		clock.then(() -> {
					p.moveTo(yard(helper));
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED)),
							"the scar is learnt");
					// ARRANGE: one sheet of motif paper; the first lesson's kit carries none (logged for the user).
					PlaythroughLog.note(helper, "the D4 kit carries " + p.count(ItemInit.runic_motif_paper.get())
							+ " motif paper; the Effigy needs one");
					if (p.count(ItemInit.runic_motif_paper.get()) == 0) p.give(new ItemStack(ItemInit.runic_motif_paper.get()));
					prepareEffigy(p, respite.effigy(), lesson[0].patternScarId());
				})
				.step(() -> p.holdUntil(ItemInit.blood_projection.get(), 400, () -> Vec3.atCenterOf(respite.effigy()),
						() -> !effigy(p, respite.effigy()).hasPendingMotif()))
				.idle(2)
				.then(() -> {
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN)),
							"the charger earns first_effigy_pattern");
					p.pickUpNear(respite.effigy(), ItemInit.scar_pattern.get());
					helper.assertTrue(carries(p, prepared(lesson[0].patternScarId())), "the prepared pattern is carried");
				})
				.segment("commit the loadout", c -> learnAtBrazier(c, p, respite.brazier(),
						prepared(lesson[0].patternScarId()), "the prepared pattern"))
				.then(() -> {
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)),
							"the committed loadout earns first_effigy_loadout");
					helper.assertTrue(HarbingerChapterProgression.completedChapters(p.player())
							.contains(HarbingerChapterMilestone.VEIN_MASON), "the Vein-Mason chapter is complete");
					PlaythroughStates.blood(p, 2500); // ARRANGE: the pool rested before the Lodge
					p.moveTo(riteStand(floor));
				});
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus(), 7000, supportSigilNodes(p)))
				.then(() -> {
					helper.assertTrue(p.degree() == 5, "the Crimson Lodge promotes to degree 5; " + p.last());
					PlaythroughPlayer fixture = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 2, 22));
					PlaythroughStates.illuminatusD5(fixture); // ARRANGE: the state this chain must match
					Set<String> played = com.vincenthuto.hemomancy.gametest.PlaythroughFingerprints.earned(p.player());
					Set<String> fixed = com.vincenthuto.hemomancy.gametest.PlaythroughFingerprints.earned(fixture.player());
					Set<String> missing = new java.util.TreeSet<>(fixed);
					missing.removeAll(played);
					// The continuation kit is claimed after the Lodge, so its advancement is not expected here.
					missing.remove(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_REWARD_CLAIMED));
					Set<String> extra = new java.util.TreeSet<>(played);
					extra.removeAll(fixed);
					PlaythroughLog.note(helper, "played D5 vs illuminatusD5: missing=" + missing + " extra=" + extra);
					helper.assertTrue(missing.isEmpty(), "illuminatusD5 grants advancements real play does not reach: "
							+ missing);
				});
	}

	// =================================================================================================================
	// The Vicar's directive and the map
	// =================================================================================================================

	/** The D4 Vicar sends the player to the Mason's Respite: the map is given once, and the next talk shows the follow-up. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void vicarDirectiveGivesTheMapOnce(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.adeptD4(p); // ARRANGE
		DialogueView view = p.talkTo(vicar);
		view.assertLangKeys(helper, "the D4 Vicar").assertNoDeadEnds(helper, "the D4 Vicar");
		helper.assertTrue(view.offers(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE),
				"the D4 Vicar offers the Mason's Respite directive: " + view);
		Outcome directive = p.choose(vicar, HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE);
		directive.said(RESPITE_MAP_SAID).earned(adv(HarbingerAdvancementGranter.ADV_VICAR_MASONS_RESPITE_DIRECTIVE))
				.gave(ItemInit.masons_respite_map.get(), 1);
		helper.assertTrue(directive.drops().isEmpty(), "the map is not dropped; " + directive);
		DialogueView after = p.talkTo(vicar);
		helper.assertFalse(after.offers(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE),
				"the directive is not offered twice: " + after);
		helper.assertTrue(after.hasNode("masons_respite_followup") && !after.hasNode("masons_respite_directive"),
				"the next talk shows only the follow-up: " + after.nodes().keySet());
		after.assertLangKeys(helper, "the Vicar after the directive");
		helper.succeed();
	}

	/** The map, used in a world with no Mason's Respite near, says so (or points at one when the test world has one). */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void mapNotFoundInTheTestWorld(GameTestHelper helper) {
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.adeptD4(p); // ARRANGE
		p.give(new ItemStack(ItemInit.masons_respite_map.get())); // ARRANGE: the Vicar's map in hand
		p.wield(ItemInit.masons_respite_map.get());
		Outcome used = p.use(InteractionHand.MAIN_HAND);
		boolean notFound = used.saidKeys().contains(MAP_NOT_FOUND);
		boolean points = used.saidKeys().contains(MAP_POINTS);
		PlaythroughLog.note(helper, "map use said " + used.saidKeys());
		helper.assertTrue(notFound || points, "the map always answers its holder; " + used);
		helper.assertTrue(LangKeys.exists(MAP_NOT_FOUND) && LangKeys.exists(MAP_POINTS), "both map lines have English");
		helper.assertTrue(p.count(ItemInit.masons_respite_map.get()) == 1, "using the map keeps it");
		helper.succeed();
	}

	// FIX: PT-4 (was D-4). A directed player who carries no map is offered the directive again and gets one more.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void lostMapIsReissued(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.adeptD4(p); // ARRANGE
		p.talkTo(vicar);
		p.choose(vicar, HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE);
		p.pickUpNear(vicar.blockPosition(), ItemInit.masons_respite_map.get());
		helper.assertTrue(p.count(ItemInit.masons_respite_map.get()) == 1, "the first map is picked up");
		removeAll(p, ItemInit.masons_respite_map.get()); // ARRANGE: the map is lost (burnt, despawned, stolen)
		DialogueView again = p.talkTo(vicar);
		boolean offered = again.offers(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE);
		if (offered) p.choose(vicar, HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE);
		Outcome asked = p.forge(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE, vicar.getId());
		p.pickUpNear(vicar.blockPosition(), ItemInit.masons_respite_map.get());
		PlaythroughLog.note(helper, "lost map: directive offered again=" + offered + ", said known="
				+ asked.saidKeys().contains(RESPITE_KNOWN) + ", follow-up only="
				+ again.hasNode("masons_respite_followup") + ", asking again said " + asked.saidKeys()
				+ ", maps now " + p.count(ItemInit.masons_respite_map.get()));
		helper.assertTrue(offered, "the directive is offered again while no map is carried: " + again);
		helper.assertTrue(p.count(ItemInit.masons_respite_map.get()) == 1,
				"a player who lost the map gets exactly one more from the Vicar; asking said " + asked.saidKeys());
		asked.said(RESPITE_KNOWN);
		helper.succeed();
	}

	// =================================================================================================================
	// The Anchorite's first lesson
	// =================================================================================================================

	/** Below D4 the Anchorite shows only the locked greeting, and a forged first lesson is refused as unready. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void anchoriteLockedBelowD4(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.initiateD3(p); // ARRANGE
		DialogueView view = p.talkTo(respite.anchorite());
		view.assertLangKeys(helper, "the Anchorite at D3").assertNoDeadEnds(helper, "the Anchorite at D3");
		helper.assertTrue(view.lineKeys().contains("hemomancy.anchorite.locked.line1"), "the D3 Anchorite is locked: " + view);
		helper.assertFalse(view.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON),
				"no first lesson below D4: " + view);
		Outcome forged = p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON, respite.anchorite().getId());
		forged.said(UNREADY).gaveNothing();
		helper.assertTrue(forged.earned().isEmpty(), "a refused lesson earns nothing; " + forged);
		helper.succeed();
	}

	/**
	 * The first lesson: the kit goes to the player (the pattern for the strongest temper's scar, a Mind Spike, one
	 * offering per layer of that scar's recipe, and a Vivianite Scalpel, since they carry none; no blank and no
	 * knapper), the lesson advancement and the Scar Practice Liber page. Asking again says known and gives nothing.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void firstLessonKitCarriesSpikePaperOfferingsAndScalpel(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		removeAll(p, ItemInit.vivianite_scalpel.get()); // ARRANGE: a student with no Scalpel of their own
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		List<ItemStack> offerings = lesson.offerings(p.player().level());
		ScarRecipe recipe = recipeOf(p, lesson);
		helper.assertTrue(offerings.size() == recipe.layers().count(),
				"one offering per layer of " + lesson.patternScarId() + ": " + offerings);
		PlaythroughClock.start(helper)
				.then(() -> {
					DialogueView view = p.talkTo(respite.anchorite());
					view.assertLangKeys(helper, "the Anchorite's first lesson").assertNoDeadEnds(helper, "the first lesson");
					Outcome taught = p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON);
					taught.earned(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_LESSON));
					helper.assertTrue(taught.rewardDelivered(), "the lesson is delivered; " + taught);
					taught.gave(ItemInit.scar_pattern.get(), 1).gave(ItemInit.mind_spike.get(), 1)
							.gave(ItemInit.vivianite_scalpel.get(), 1);
					for (Item item : offerings.stream().map(ItemStack::getItem).distinct().toList()) {
						taught.gave(item, (int) offerings.stream().filter(stack -> stack.is(item)).count());
					}
					for (int layer = 1; layer <= offerings.size(); layer++) {
						helper.assertTrue(recipe.offering(layer).test(offerings.get(layer - 1)),
								"layer " + layer + "'s offering is the recipe's: " + offerings.get(layer - 1));
					}
					helper.assertTrue(taught.delta(ItemInit.hematic_iron_knapper.get()) == 0, "no knapper in the kit; " + taught);
					helper.assertTrue(taught.drops().isEmpty(), "nothing of the kit is dropped; " + taught);
					helper.assertTrue(carries(p, pattern(lesson.patternScarId())),
							"the pattern is for the strongest temper's scar " + lesson.patternScarId());
				})
				.idle(2)
				.then(() -> {
					helper.assertTrue(LiberKnowledgeHelper.hasEntry(p.player(), LiberEntryDefinitions.SCAR_PRACTICE),
							"the lesson unlocks the Liber's Scar Practice page");
					DialogueView after = p.talkTo(respite.anchorite());
					helper.assertFalse(after.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON),
							"the lesson is not offered twice: " + after);
					Outcome repeat = p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON,
							respite.anchorite().getId());
					repeat.said(KNOWN).gaveNothing();
				})
				.run();
	}

	/** A student who already carries a Vivianite Scalpel is given none; the rest of the kit is the same. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void firstLessonKitSkipsTheScalpelWhenOneIsCarried(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		removeAll(p, ItemInit.vivianite_scalpel.get());
		p.give(new ItemStack(ItemInit.vivianite_scalpel.get())); // ARRANGE: a Scalpel of their own
		p.talkTo(respite.anchorite());
		Outcome taught = p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON);
		helper.assertTrue(taught.rewardDelivered(), "the lesson is delivered; " + taught);
		taught.gave(ItemInit.scar_pattern.get(), 1).gave(ItemInit.mind_spike.get(), 1)
				.gave(ItemInit.vivianite_scalpel.get(), 0);
		helper.assertTrue(p.count(ItemInit.vivianite_scalpel.get()) == 1, "still exactly one Scalpel");
		helper.succeed();
	}

	/**
	 * A lost Mind Spike: after the first lesson, while the sky is whole and none is carried, the Vein-Mason offers and
	 * gives one more. While a Spike is carried none is offered or given, and once the sky has cracked a lost Spike is
	 * not replaced (the first stays lodged in the Arbor).
	 */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void lostSpikeIsReplacedOnlyBeforeTheSkyCracks(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		takeFirstLesson(p, respite);
		removeAll(p, ItemInit.mind_spike.get()); // ARRANGE: the Spike is lost before it went in
		DialogueView lost = p.talkTo(respite.anchorite());
		lost.assertLangKeys(helper, "the Anchorite, Spike lost").assertNoDeadEnds(helper, "the Anchorite, Spike lost");
		helper.assertTrue(lost.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE),
				"a lost Spike is offered again: " + lost.reachableEvents());
		p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE)
				.gave(ItemInit.mind_spike.get(), 1);
		DialogueView carried = p.talkTo(respite.anchorite());
		helper.assertFalse(carried.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE),
				"no second Spike while one is carried: " + carried.reachableEvents());
		p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE, respite.anchorite().getId())
				.said(SPIKE_UNNEEDED).gaveNothing();
		removeAll(p, ItemInit.mind_spike.get()); // ARRANGE: that one is lost as well
		ChamberOfWillManager.get(p.player().getServer()).crackSky(p.uuid()); // ARRANGE: a first Spike went in
		DialogueView cracked = p.talkTo(respite.anchorite());
		helper.assertFalse(cracked.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE),
				"no Spike is offered once the sky is cracked: " + cracked.reachableEvents());
		p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_SPIKE, respite.anchorite().getId())
				.said(SPIKE_CRACKED).gaveNothing();
		helper.succeed();
	}

	// FIX: F-10 the Anchorite's trees carry an item_hint node so dialogue_inquiry/cicatrix_anchorite can show.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void anchoriteItemInquiryReachable(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		p.give(new ItemStack(ItemInit.mind_spike.get())); // ARRANGE: carrying an item the Anchorite can speak to
		DialogueView view = p.talkTo(respite.anchorite());
		String node = "item_inquiry/hemomancy/mind_spike";
		helper.assertTrue(view.hasNode(node), "carrying a Mind Spike shows the Anchorite's inquiry " + node
				+ "; reachable " + view.nodes().keySet());
		DialogueNode inquiry = view.node(node).orElseThrow();
		for (String line : inquiry.lines()) {
			String key = Dialogue.lineKey(line).orElse(line);
			helper.assertTrue(LangKeys.exists(key), "the inquiry line " + key + " has English");
		}
		view.assertLangKeys(helper, "the Anchorite with an inquiry").assertNoDeadEnds(helper, "the Anchorite inquiry");
		helper.succeed();
	}

	// =================================================================================================================
	// The Seat, the carve in the Chamber, the Brazier, the Effigy
	// =================================================================================================================

	/**
	 * The Respite's Somnolent Seat: a D4 student who sneaks and sits on it goes into their own Chamber of Will, on a
	 * visit that carries their pack, into their own room, which stands with its four Braziers. The visit ends back at
	 * the Respite.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200, batch = CHAMBER)
	public static void respiteSeatSendsAD4PlayerToTheirOwnChamber(GameTestHelper helper) {
		ChamberFixtures.require(helper);
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		p.moveTo(respite.seat().west());
		Outcome sat = sitOnTheSeat(p, respite.seat());
		helper.assertTrue(inChamber(p), "the Seat takes a D4 student into the Chamber of Will; " + sat);
		helper.assertTrue(ChamberVisitService.isActive(p.player()) && !ChamberVisitService.isObservational(p.player()),
				"a visit that carries the pack: " + ChamberVisitService.mode(p.player()));
		helper.assertTrue(ChamberVisitService.isChairBound(p.player()), "the Seat binds the student");
		helper.assertTrue(ChamberOfWillManager.inOwnRoom(p.player()), "into their own room");
		helper.assertTrue(roomBraziers(p).size() == 4, "the room stands with its four Braziers: " + roomBraziers(p));
		ChamberVisitService.returnFromVisit(p.player()); // ARRANGE: out again (the paired chair is not under test)
		helper.assertTrue(p.player().level() == helper.getLevel(), "the visit ends at the Respite");
		helper.succeed();
	}

	/**
	 * The first scar carved as the Vein-Mason teaches it: the first lesson's kit, the Seat, the Mind Spike into the
	 * Arbor (the sky cracks and the Spike stays lodged), each layer's offering in a room Brazier lit by held Projection,
	 * then the Scalpel held on the crack until the cut opens and the layers cut in order. The scar is known and its
	 * proof recorded, every offering is burned and its Brazier out, the paper is kept, and the carve cost the tier's
	 * price: 50 mL to light each Brazier and 25 mL a layer, and 2 Scalpel wear a layer.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 1500, batch = CHAMBER)
	public static void firstScarCarvedFromTheRespiteSeat(GameTestHelper helper) {
		ChamberFixtures.require(helper);
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		removeAll(p, ItemInit.vivianite_scalpel.get()); // ARRANGE: the kit's Scalpel is the one that wears
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		double[] spent = new double[1];
		PlaythroughClock clock = PlaythroughClock.start(helper).then(() -> takeFirstLesson(p, respite));
		carveFromTheSeat(clock, p, respite, () -> lesson, spent);
		clock.then(() -> {
			int layers = recipeOf(p, lesson).layers().count();
			double price = layers * (LIGHTING_BLOOD + ScarCarvingRules.LAYER_BLOOD);
			helper.assertTrue(Math.abs(spent[0] - price) < 1.0D, "lighting and cutting " + layers + " layers cost "
					+ price + " mL, not " + spent[0]);
			helper.assertTrue(p.count(ItemInit.mind_spike.get()) == 0, "the Spike is spent in the Arbor");
			helper.assertTrue(p.count(ItemInit.vivianite_scalpel.get()) == 1, "the kit's one Scalpel");
			ItemStack scalpel = firstOf(p, ItemInit.vivianite_scalpel.get());
			helper.assertTrue(scalpel.getDamageValue() == layers * ScarCarvingRules.LAYER_DURABILITY,
					"the Scalpel wears " + layers * ScarCarvingRules.LAYER_DURABILITY + ", not " + scalpel.getDamageValue());
			helper.assertTrue(carries(p, pattern(lesson.patternScarId())), "the pattern paper is not consumed");
			p.moveTo(yard(helper));
			DialogueView after = p.talkTo(respite.anchorite());
			helper.assertTrue(after.lineKeys().contains("hemomancy.anchorite.effigy_instruction.line1"),
					"the Vein-Mason moves on to the Effigy: " + after.lineKeys());
		}).run();
	}

	/**
	 * The Effigy prepares the personal pattern: the student opens it, selects the learnt scar (the selection payload),
	 * sets motif paper on it and holds Projection until 500 mL is in. The prepared pattern pops and the advancement goes
	 * to the one who charged it.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 600, batch = BATCH)
	public static void effigyPreparationCreditsTheCharger(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE
		scarLearned(p, lesson); // ARRANGE: the carve is its own test
		p.give(new ItemStack(ItemInit.runic_motif_paper.get())); // ARRANGE: the paper the kit leaves out
		double[] before = new double[1];
		PlaythroughClock.start(helper)
				.then(() -> {
					before[0] = p.blood();
					prepareEffigy(p, respite.effigy(), lesson.patternScarId());
				})
				.step(() -> p.holdUntil(ItemInit.blood_projection.get(), 400, () -> Vec3.atCenterOf(respite.effigy()),
						() -> !effigy(p, respite.effigy()).hasPendingMotif()))
				.idle(2)
				.then(() -> {
					helper.assertFalse(effigy(p, respite.effigy()).hasPendingMotif(), "the motif is charged; " + p.last());
					double spent = before[0] - p.blood();
					helper.assertTrue(Math.abs(spent - MasonsEffigyBlockEntity.BLOOD_PER_SCAR) < 1.0D,
							"one scar costs 500 mL, not " + spent);
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN)),
							"the charger earns first_effigy_pattern");
					// NQ-10-10: the finished pattern goes to the preparer's pack, never to the floor.
					helper.assertTrue(dropsOf(p, respite.effigy(), ItemInit.scar_pattern.get()) == 0,
							"nothing falls at the Effigy");
					helper.assertTrue(carries(p, pattern(lesson.patternScarId())), "the prepared pattern names the scar");
				})
				.run();
	}

	/**
	 * The loadout committed: the scar learnt by a real carve from the Respite's Seat, then the prepared pattern burnt in
	 * a lit Brazier by held Absorption (50 mL). The active scars are the pattern's, and first_effigy_loadout,
	 * continuation_ready and the VEIN_MASON chapter are done.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 1800, batch = CHAMBER)
	public static void commitLoadoutCompletesVeinMason(GameTestHelper helper) {
		ChamberFixtures.require(helper);
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		PlaythroughClock clock = PlaythroughClock.start(helper).then(() -> takeFirstLesson(p, respite));
		carveFromTheSeat(clock, p, respite, () -> lesson, new double[1]);
		clock.then(() -> {
			p.moveTo(yard(helper));
			effigyPrepared(p, lesson); // ARRANGE: the Effigy's charge is its own test
		});
		learnAtBrazier(clock, p, respite.brazier(), prepared(lesson.patternScarId()), "the prepared pattern");
		clock.then(() -> {
			Set<ResourceLocation> active = HemoCapabilityAccess.getScarState(p.player()).getActiveCerebralScars();
			helper.assertTrue(active.equals(Set.of(lesson.patternScarId())), "the pattern's scars are active: " + active);
			helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)), "first_effigy_loadout");
			helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_CONTINUATION_READY)), "continuation_ready");
			helper.assertTrue(HarbingerChapterProgression.completedChapters(p.player()).contains(HarbingerChapterMilestone.VEIN_MASON),
					"the Vein-Mason chapter is complete");
		}).run();
	}

	/** The Mason's template pattern, committed without a personal Effigy pattern, takes but proves nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 500, batch = BATCH)
	public static void templatePatternCommitIsNotProof(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE: the lesson kit, template pattern included
		scarLearned(p, lesson); // ARRANGE
		int mark = p.mark();
		PlaythroughClock clock = PlaythroughClock.start(helper);
		learnAtBrazier(clock, p, respite.brazier(), pattern(lesson.patternScarId()), "the template pattern");
		clock.then(() -> {
			List<Outcome.ChatLine> said = p.chatSince(mark);
			helper.assertTrue(said.stream().anyMatch(line -> line.has(TEMPLATE_NOT_PROOF)),
					"the Brazier says the template is not the Mason's proof: " + said);
			helper.assertFalse(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)),
					"a template commit is not first_effigy_loadout");
			helper.assertFalse(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_CONTINUATION_READY)),
					"a template commit is not continuation_ready");
			helper.assertFalse(HarbingerChapterProgression.completedChapters(p.player()).contains(HarbingerChapterMilestone.VEIN_MASON),
					"the chapter stays open");
		}).run();
	}

	/**
	 * Held Absorption on a lit Brazier holding the template pattern of a scar not yet learnt, and on an unlit Brazier
	 * holding it again, burns nothing and teaches nothing: a scar is learnt only by carving it. Logs whether the player
	 * was told why.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 600, batch = BATCH)
	public static void wrongOrUnlitBrazierOffering(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE
		BlockPos brazierPos = respite.brazier();
		int[] mark = new int[1];
		double[] blood = new double[1];
		PlaythroughClock.start(helper)
				// Lit, the template of an unlearnt scar.
				.then(() -> insert(p, brazierPos, pattern(lesson.patternScarId()), "the template pattern"))
				.step(() -> lightBrazier(p, brazierPos))
				.then(() -> {
					helper.assertTrue(lit(p, brazierPos), "the Brazier lights; " + p.last());
					mark[0] = p.mark();
					blood[0] = p.blood();
				})
				.step(() -> p.hold(ItemInit.blood_absorption.get(), 100, bowl(brazierPos)))
				.then(() -> {
					List<Outcome.ChatLine> said = p.chatSince(mark[0]);
					PlaythroughLog.note(helper, "lit brazier + template of an unlearnt scar: feedback="
							+ (said.isEmpty() ? "none" : said) + ", blood " + (p.blood() - blood[0]));
					helper.assertTrue(brazier(p, brazierPos).hasOffering(), "the template is not consumed");
					helper.assertTrue(HemoCapabilityAccess.getScarState(p.player()).getActiveCerebralScars().isEmpty(),
							"nothing is committed");
					helper.assertFalse(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)), "no proof");
					emptyHand(p);
					p.sneakUseOn(brazierPos); // take the template back
					helper.assertFalse(brazier(p, brazierPos).hasOffering(), "sneaking takes the offering back");
				})
				// Unlit, the template again. Absorbing the lit, empty bowl puts it out first.
				.step(() -> p.holdUntil(ItemInit.blood_absorption.get(), 100, () -> bowl(brazierPos),
						() -> !lit(p, brazierPos)))
				.then(() -> {
					helper.assertFalse(lit(p, brazierPos), "drawing on the empty bowl puts the fire out; " + p.last());
					insert(p, brazierPos, pattern(lesson.patternScarId()), "the template pattern");
					mark[0] = p.mark();
					blood[0] = p.blood();
				})
				.step(() -> p.hold(ItemInit.blood_absorption.get(), 100, bowl(brazierPos)))
				.then(() -> {
					List<Outcome.ChatLine> said = p.chatSince(mark[0]);
					PlaythroughLog.note(helper, "unlit brazier + template: feedback=" + (said.isEmpty() ? "none" : said)
							+ ", blood " + (p.blood() - blood[0]));
					helper.assertTrue(brazier(p, brazierPos).hasOffering(), "the template is not consumed unlit");
					helper.assertFalse(HemoCapabilityAccess.getScarState(p.player()).knowsCerebralScar(lesson.patternScarId()),
							"an unlit Brazier teaches nothing");
					helper.assertFalse(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED)), "no proof");
				})
				.run();
	}

	// FIX: PT-14 (was D-14). The lesson the Mason issued is stored, so a temper drift neither changes what the carve
	// cuts nor offers a free extra pattern. The carve reads only the paper in the off hand, never the temper.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void temperDriftKeepsTheIssuedPattern(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson given = takeFirstLesson(p, respite);
		// ARRANGE: the player's blood drifts after the lesson (manipulation casts move alignment in play).
		EnumBloodTemper drift = VeinMasonScarLesson.forPlayer(p.player()).patternScarId().getPath().equals("scar_blight")
				? EnumBloodTemper.TENEBRIS : EnumBloodTemper.MORTEM;
		var temper = HemoCapabilityAccess.getBloodTemperament(p.player());
		temper.addTemperAlignment(drift, 5.0F);
		BloodTemperamentEvents.syncTemperament(p.player(), temper);
		VeinMasonScarLesson.Lesson now = VeinMasonScarLesson.forPlayer(p.player());
		helper.assertTrue(!now.patternScarId().equals(given.patternScarId()), "the drift changes the strongest temper");
		DialogueView view = p.talkTo(respite.anchorite());
		boolean freeExtra = view.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_D4);
		VeinMasonScarLesson.Lesson issued = VeinMasonScarLesson.issued(p.player(), VeinMasonScarLesson.Slot.FIRST);
		List<ItemStack> offerings = given.offerings(p.player().level());
		boolean carriesTheGivenOfferings = offerings.stream().allMatch(stack -> p.count(stack.getItem()) > 0);
		PlaythroughLog.note(helper, "drift " + given.patternScarId() + " -> " + now.patternScarId() + ": issued "
				+ issued.patternScarId() + ", the given offerings carried=" + carriesTheGivenOfferings
				+ "; the Anchorite offers a replacement pattern=" + freeExtra + " (" + view.reachableEvents() + ")");
		helper.assertTrue(issued.patternScarId().equals(given.patternScarId()), "the issued lesson stays the given one");
		helper.assertTrue(carries(p, pattern(given.patternScarId())), "the given pattern, the one the carve reads, is carried");
		helper.assertTrue(carriesTheGivenOfferings, "the kit's offerings are the given scar's: " + offerings);
		helper.assertFalse(freeExtra, "no free extra pattern is offered while the given one is carried: " + view);
		helper.succeed();
	}

	// RULING PT-3 (NQ-10-10, 2026-11-14): the finished pattern and its first-pattern credit go to the preparer.
	@GameTest(template = EMPTY, timeoutTicks = 600, batch = BATCH)
	public static void sharedEffigyChargeCredit(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p1 = adept(helper, yard(helper));
		PlaythroughPlayer p2 = adept(helper, PlaythroughSites.stand(helper, 11, 12));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p1); // ARRANGE
		scarLearned(p1, lesson); // ARRANGE
		learnSameScar(p2, lesson); // ARRANGE: P2 knows the same scar
		p1.give(new ItemStack(ItemInit.runic_motif_paper.get())); // ARRANGE
		PlaythroughClock.start(helper)
				.then(() -> prepareEffigy(p1, respite.effigy(), lesson.patternScarId()))
				.step(() -> p1.holdUntil(ItemInit.blood_projection.get(), 300, () -> Vec3.atCenterOf(respite.effigy()),
						() -> effigy(p1, respite.effigy()).getPendingBlood() >= 300.0D))
				.then(() -> helper.assertTrue(effigy(p1, respite.effigy()).hasPendingMotif(),
						"P1's 300 mL leaves the motif unfinished; " + p1.last()))
				.step(() -> p2.holdUntil(ItemInit.blood_projection.get(), 300, () -> Vec3.atCenterOf(respite.effigy()),
						() -> !effigy(p2, respite.effigy()).hasPendingMotif()))
				.idle(2)
				.then(() -> {
					p2.pickUpNear(respite.effigy(), ItemInit.scar_pattern.get());
					boolean p1Credit = p1.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN));
					boolean p2Credit = p2.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN));
					PlaythroughLog.note(helper, "shared charge P1 paid 300, P2 finished: P1 advancement=" + p1Credit
							+ " P2 advancement=" + p2Credit + "; patterns P1=" + p1.count(ItemInit.scar_pattern.get())
							+ " P2=" + p2.count(ItemInit.scar_pattern.get()) + " (P2 walked over the drop)");
					helper.assertTrue(p1Credit, "P1, who set the motif and paid most of it, is credited");
					helper.assertTrue(p2.count(ItemInit.scar_pattern.get()) == 0,
							"P1's pattern is not P2's to take");
					helper.assertFalse(p2Credit, "P2, who only finished the charge, is not credited");
					helper.assertTrue(carries(p1, pattern(lesson.patternScarId())), "the finished pattern is P1's");
				})
				.run();
	}

	/** The scar learnt, die, respawn: the scar stays known, the pattern is in the death drops, and recovered it commits. */
	@GameTest(template = EMPTY, timeoutTicks = 900, batch = BATCH)
	public static void deathBetweenLearnAndCommit(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE
		scarLearned(p, lesson); // ARRANGE: the carve is its own test (firstScarCarvedFromTheRespiteSeat)
		BlockPos deathSpot = yard(helper);
		PlaythroughClock clock = PlaythroughClock.start(helper);
		clock.then(() -> {
			helper.assertTrue(HemoCapabilityAccess.getScarState(p.player()).knowsCerebralScar(lesson.patternScarId()), "learnt");
			removeAll(p, ItemInit.scar_pattern.get()); // ARRANGE: the template is used up elsewhere
			effigyPrepared(p, lesson); // ARRANGE: the Effigy charge is its own test
			p.moveTo(deathSpot);
			Outcome death = p.die();
			helper.assertTrue(p.player().isDeadOrDying(), "real damage kills the player; " + death);
			p.respawn();
			helper.assertTrue(HemoCapabilityAccess.getScarState(p.player()).knowsCerebralScar(lesson.patternScarId()),
					"a death keeps the learnt scar");
			helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN)),
					"a death keeps first_effigy_pattern");
			PlaythroughLog.note(helper, "after respawn: blood active=" + p.bloodActive() + ", blood=" + p.blood()
					+ ", tools in drops: projection=" + dropsOf(p, deathSpot, ItemInit.blood_projection.get())
					+ " absorption=" + dropsOf(p, deathSpot, ItemInit.blood_absorption.get()));
			p.moveTo(deathSpot);
			Outcome recovered = p.pickUpNear(deathSpot, ItemInit.scar_pattern.get());
			recovered.gave(ItemInit.scar_pattern.get(), 1);
			helper.assertTrue(carries(p, pattern(lesson.patternScarId())), "the recovered pattern still names the scar");
			p.moveTo(yard(helper));
			p.pickUpNear(deathSpot, ItemInit.blood_projection.get());
			p.pickUpNear(deathSpot, ItemInit.blood_absorption.get());
			tools(p); // ARRANGE: whatever conjured tool did not survive the drop is remade
			PlaythroughStates.blood(p, 2000); // ARRANGE: the respawned pool refilled
		});
		learnAtBrazier(clock, p, respite.brazier(), pattern(lesson.patternScarId()), "the recovered pattern");
		clock.then(() -> {
			helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)),
					"the recovered pattern commits the loadout after a death");
			helper.assertTrue(HemoCapabilityAccess.getScarState(p.player()).getActiveCerebralScars()
					.equals(Set.of(lesson.patternScarId())), "the scar is active");
		}).run();
	}

	// =================================================================================================================
	// The Crimson Lodge
	// =================================================================================================================

	/** Without the loadout the Crimson Lodge stays sealed, names the Vein-Mason chapter, and takes nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 600, batch = RITES)
	public static void crimsonLodgeSealedWithoutLoadout(GameTestHelper helper) {
		PlaythroughPlayer p = adept(helper, PlaythroughSites.stand(helper, 20, 12));
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), "illuminatus_rite");
		p.moveTo(riteStand(floor));
		PlaythroughClock clock = PlaythroughClock.start(helper);
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		clock.then(() -> {
			ItemStack staff = p.wield(ItemInit.living_staff.get()).copy();
			Outcome start = p.useOn(floor.focus());
			start.said(RANK_SEALED).said(VEIN_MASON_CHAPTER);
			helper.assertTrue(CardinalRiteSavedData.get(p.player().serverLevel()).getRite(p.uuid()) == null,
					"a sealed rite does not start; " + start);
			helper.assertTrue(p.player().getMainHandItem().is(staff.getItem()), "the Staff is not escrowed");
			for (BlockPos socket : usedSockets(floor)) {
				helper.assertTrue(brazier(p, socket).hasOffering(), "the offering at " + socket.toShortString() + " stays");
			}
			helper.assertTrue(p.degree() == 4, "still degree 4");
		}).run();
	}

	/**
	 * The Crimson Lodge played through: the player sets the twelve pillars and lights the two offering braziers, plants
	 * the Staff, feeds the anchors and the required Bastion sigil and seals at the daemon, and the ceremony runs out.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 8000, batch = RITES)
	public static void crimsonLodgeCeremonyPromotesToD5(GameTestHelper helper) {
		PlaythroughPlayer p = adept(helper, PlaythroughSites.stand(helper, 20, 12));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE: the Vein-Mason chapter done, by its proofs
		scarLearned(p, lesson); // ARRANGE
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN,
				HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT);
		PlaythroughStates.blood(p, 2500); // ARRANGE
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), "illuminatus_rite");
		p.moveTo(riteStand(floor));
		PlaythroughClock clock = PlaythroughClock.start(helper);
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus(), 7000, supportSigilNodes(p)))
				.then(() -> {
					Outcome rite = p.last();
					PlaythroughLog.note(helper, "Crimson Lodge: " + rite);
					helper.assertTrue(p.degree() == 5, "the Crimson Lodge promotes to degree 5; " + rite);
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_DEGREE_5_ILLUMINATUS)), "degree_5_illuminatus");
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_CRIMSON_LODGE_CONSECRATED)),
							"crimson_lodge_consecrated");
					helper.assertTrue(p.count(ItemInit.living_staff.get()) >= 1, "the Staff comes back after the rite");
				})
				.run();
	}

	/** Before the loadout the continuation is unready; after it, exactly one kit; asking again says known. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void continuationRewardOnce(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		Entity mason = respite.anchorite();
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE
		scarLearned(p, lesson); // ARRANGE
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN); // ARRANGE: the loadout not committed
		DialogueView early = p.talkTo(mason);
		helper.assertFalse(early.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_CONTINUATION_REWARD),
				"no continuation before the loadout: " + early);
		p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_CONTINUATION_REWARD, mason.getId())
				.said(REWARD_UNREADY).gaveNothing();
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT,
				HarbingerAdvancementGranter.ADV_VEIN_MASON_CONTINUATION_READY); // ARRANGE: the loadout committed
		VeinMasonScarLesson.Lesson next = VeinMasonScarLesson.continuationForPlayer(p.player());
		DialogueView ready = p.talkTo(mason);
		ready.assertLangKeys(helper, "the continuation").assertNoDeadEnds(helper, "the continuation");
		Outcome claim = p.choose(mason, HarbingerCicatrixAnchoriteDialogueTrees.EVENT_CONTINUATION_REWARD);
		claim.earned(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_REWARD_CLAIMED));
		helper.assertTrue(claim.rewardDelivered(), "the kit is delivered; " + claim);
		// PT-3: the kit is owed and lands in the pack, never at the Mason's feet.
		claim.gave(ItemInit.scar_pattern.get(), 1).gave(next.catalyst(p.player().level()).getItem(), 1)
				.gave(ItemInit.runic_motif_paper.get(), 4);
		helper.assertTrue(claim.delta(ItemInit.mind_spike.get()) == 0, "a later kit carries no Mind Spike; " + claim);
		helper.assertTrue(carries(p, pattern(next.patternScarId())),
				"the continuation pattern is the second temper's " + next.patternScarId());
		DialogueView after = p.talkTo(mason);
		helper.assertFalse(after.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_CONTINUATION_REWARD),
				"the kit is offered once: " + after);
		p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_CONTINUATION_REWARD, mason.getId())
				.said(REWARD_KNOWN).gaveNothing();
		helper.succeed();
	}

	// =================================================================================================================
	// Forged packets
	// =================================================================================================================

	// FIX: F-3 progression events refuse entityId 0 and a speaker of the wrong type.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void forgedMasonEventsRefused(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 12));
		Entity mason = respite.anchorite();
		PlaythroughPlayer d5 = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(d5); // ARRANGE
		strainToVaricose(d5); // ARRANGE: the diagnosis would apply
		for (int speaker : new int[] {0, vicar.getId()}) {
			Outcome diagnosis = d5.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_DIAGNOSIS, speaker);
			helper.assertFalse(d5.has(adv(VeinMasonAssignments.D5_DIAGNOSED)),
					"a diagnosis forged at speaker " + speaker + " records nothing; " + diagnosis);
		}
		grant(d5, VeinMasonAssignments.D5_DIAGNOSED, VeinMasonAssignments.D5_TREATED, VeinMasonAssignments.D5_READY); // ARRANGE
		removeAll(d5, ItemInit.scar_pattern.get()); // ARRANGE: the continuation pattern is gone, so a replacement would apply
		for (int speaker : new int[] {0, vicar.getId()}) {
			Outcome reward = d5.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD, speaker);
			reward.gaveNothing();
			helper.assertFalse(d5.has(adv(VeinMasonAssignments.D5_REWARD)),
					"a D5 reward forged at speaker " + speaker + " is refused; " + reward);
			Outcome replace = d5.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_REPLACE_D4, speaker);
			replace.gaveNothing();
		}
		PlaythroughPlayer d4 = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 10));
		PlaythroughStates.adeptD4(d4); // ARRANGE: the directive would apply
		for (int speaker : new int[] {0, mason.getId()}) {
			Outcome directive = d4.forge(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE, speaker);
			directive.gaveNothing();
			helper.assertFalse(d4.has(adv(HarbingerAdvancementGranter.ADV_VICAR_MASONS_RESPITE_DIRECTIVE)),
					"a directive forged at speaker " + speaker + " is refused; " + directive);
		}
		helper.succeed();
	}

	// =================================================================================================================
	// Degree 5
	// =================================================================================================================

	/**
	 * The Mason's fifth-Degree work: strained to Varicose (ARRANGE by section health), the diagnosis chosen, Vascular
	 * Mending performed as a rite, Hematic Fortification performed, then the D5 reward chosen and its tier-2 kit picked
	 * up.
	 */
	// FIX: F-5 Vascular Mending records the Mason's prescribed treatment.
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = RITES)
	public static void d5MasonChainWithVascularMending(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		Entity mason = respite.anchorite();
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		PlaythroughStates.blood(p, 2500); // ARRANGE
		tools(p); // ARRANGE
		strainToVaricose(p); // ARRANGE: the Thelemic strain itself is preStrainedSectionNeverCounts' subject
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), "vascular_mending");
		CardinalRiteRecipe fortification = CardinalRiteRecipe.getRiteByLocation(p.player().level(),
				Hemomancy.rloc("cardinal_rite/hematic_fortification"));
		helper.assertTrue(fortification != null, "hematic_fortification is loaded");
		PlaythroughClock clock = PlaythroughClock.start(helper)
				.then(() -> {
					DialogueView view = p.talkTo(mason);
					view.assertLangKeys(helper, "the D5 Mason").assertNoDeadEnds(helper, "the D5 Mason");
					Outcome diagnosis = p.choose(mason, HarbingerCicatrixAnchoriteDialogueTrees.EVENT_DIAGNOSIS);
					diagnosis.said(DIAGNOSIS_SAID);
					helper.assertTrue(p.has(adv(VeinMasonAssignments.D5_DIAGNOSED)), "the diagnosis is recorded; " + diagnosis);
					p.closeMenu();
					p.moveTo(riteStand(floor));
				});
		braziers(clock, p, floor, offerings(floor.recipe()));
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus()))
				.then(() -> {
					PlaythroughLog.note(helper, "Vascular Mending: " + p.last());
					helper.assertTrue(p.has(adv(VeinMasonAssignments.D5_TREATED)),
							"Vascular Mending, the Mason's prescription, records the treatment");
				});
		braziers(clock, p, floor, offerings(fortification));
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus()))
				.then(() -> {
					PlaythroughLog.note(helper, "Hematic Fortification: " + p.last());
					helper.assertTrue(HemoCapabilityAccess.getInitiatoryDegree(p.player()).hasHematicFortification(),
							"the fortification takes");
					p.moveTo(yard(helper));
					DialogueView view = p.talkTo(mason);
					helper.assertTrue(view.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD),
							"the Mason offers the D5 reward: " + view);
					VeinMasonScarLesson.Lesson tier2 = VeinMasonScarLesson.strongestForPlayer(p.player(), 2);
					Outcome reward = p.choose(mason, HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD);
					helper.assertTrue(p.has(adv(VeinMasonAssignments.D5_REWARD)), "the D5 reward is recorded");
					// PT-3: the kit is owed and lands in the pack, never at the Mason's feet.
					reward.gave(ItemInit.scar_pattern.get(), 1).gave(tier2.catalyst(p.player().level()).getItem(), 1)
							.gave(ItemInit.runic_motif_paper.get(), 4);
					helper.assertTrue(carries(p, pattern(tier2.patternScarId())), "the tier-2 pattern " + tier2.patternScarId());
				})
				.run();
	}

	// FIX: F-7 the diagnosis names sections, flows and treatments in English, not enum constants.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void diagnosisMessageIsReadable(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		strainToVaricose(p); // ARRANGE
		p.talkTo(respite.anchorite());
		Outcome diagnosis = p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_DIAGNOSIS);
		Outcome.ChatLine line = diagnosis.chat().stream().filter(chat -> chat.has(DIAGNOSIS_SAID)).findFirst().orElse(null);
		helper.assertTrue(line != null, "the diagnosis is said; " + diagnosis);
		List<String> raw = new ArrayList<>();
		List<Enum<?>> constants = new ArrayList<>();
		constants.addAll(List.of(EnumVeinSections.values()));
		constants.addAll(List.of(EnumBloodFlow.values()));
		constants.addAll(List.of(VascularDiagnosisRules.Treatment.values()));
		for (Enum<?> constant : constants) {
			if (Pattern.compile("\\b" + Pattern.quote(constant.name()) + "\\b").matcher(line.text()).find()) raw.add(constant.name());
		}
		PlaythroughLog.note(helper, "diagnosis reads: " + line.text());
		helper.assertTrue(raw.isEmpty(), "the diagnosis shows raw enum names " + raw + ": " + line.text());
		helper.succeed();
	}

	// FIX: PT-22 (was D-22). A section already Varicose at D5 counts once as the Mason's strain at the next cast.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void preStrainedSectionCountsOnce(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.adeptD4(p); // ARRANGE
		ServerPlayer sp = p.player();
		var vascular = HemoCapabilityAccess.getVascularSystem(sp);
		vascular.getVascularSystem().put(EnumVeinSections.ARMS, 30.0F); // ARRANGE: the arms strained before D5
		VascularSystemEvents.syncVascular(sp, vascular);
		PlaythroughStates.illuminatusD5(p); // ARRANGE: promoted with the arms still Varicose
		var memory = HemoCapabilityAccess.thelemicMemory(sp);
		memory.learnAndAddReserve(ThelemicMemory.SANGUINE_FISTS, 1_200); // ARRANGE: a Thelemic memory to strain with
		memory.activate(ThelemicMemory.SANGUINE_FISTS);
		PlaythroughStates.blood(p, 1500); // ARRANGE
		boolean cast = ThelemicMemoryActivationService.tryTrigger(sp, ThelemicMemory.SANGUINE_FISTS, 20);
		boolean counted = p.has(adv(VeinMasonAssignments.D5_VARICOSE));
		DialogueView view = p.talkTo(respite.anchorite());
		PlaythroughLog.note(helper, "pre-strained arms: cast=" + cast + ", degradation config="
				+ HemoServerConfig.VASCULAR_DEGRADATION_ON_MANIP_ENABLED.get() + ", arms now "
				+ HemoCapabilityAccess.getVascularSystem(p.player()).getVascularSystem().get(EnumVeinSections.ARMS)
				+ ", strain recorded=" + counted + ", the Mason says " + view.lineKeys());
		helper.assertTrue(counted, "a section already Varicose counts as the Mason's strain");
		helper.assertTrue(view.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_DIAGNOSIS),
				"the Mason offers the diagnosis: " + view);
		helper.succeed();
	}

	// RULING PT-5 (2026-11-13): the Monolith Working craft opens at D5, where the Vicar gives its blueprint.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void d5MonolithCannotSpeak(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		DialogueView view = p.talkTo(vicar);
		helper.assertTrue(view.offers("give_sanguine_monolith_blueprint"), "the D5 Vicar hands out the Monolith's scrap: " + view);
		p.choose(vicar, "give_sanguine_monolith_blueprint").gave(ItemInit.mnemonic_blueprint.get(), 1);
		p.wield(ItemInit.mnemonic_blueprint.get());
		Outcome imprint = p.use(InteractionHand.MAIN_HAND);
		CardinalRiteRecipe monolith = CardinalRiteRecipe.getRiteByLocation(p.player().level(),
				Hemomancy.rloc("cardinal_rite/working/sanguine_monolith"));
		helper.assertTrue(monolith != null, "the Monolith's Working craft is loaded");
		int required = RecipeDegreeGates.getRequiredDegree(monolith);
		PlaythroughLog.note(helper, "D5 blueprint: imprint " + imprint + "; the Working craft requires degree " + required
				+ " while the Monolith has a D5 tree; a D5 player cannot raise it");
		helper.assertTrue(required <= 5, "the Monolith a D5 player is sent after can be raised at D5 (craft needs D"
				+ required + ")");
		helper.succeed();
	}

	/** At D5 the Vicar steps back: Lodge, Fane, Armature, Monolith and the covenant hint; no Mason's Respite. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void d5VicarStepsBack(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		DialogueView view = p.talkTo(vicar);
		view.assertLangKeys(helper, "the D5 Vicar").assertNoDeadEnds(helper, "the D5 Vicar");
		for (String node : List.of("lodge_lore", "founding_fane_lore", "armature_consecration", "monolith_rumor", "degree_hint")) {
			helper.assertTrue(view.hasNode(node), "the D5 Vicar shows " + node + "; reachable " + view.nodes().keySet());
		}
		List<String> hint = view.node("degree_hint").map(DialogueNode::lines).orElse(List.of());
		helper.assertTrue(hint.contains("hemomancy.vicar.covenant.found_bloodline"),
				"the D5 degree hint is the covenant guidance: " + hint);
		helper.assertFalse(view.offers(HarbingerVicarDialogueTrees.EVENT_MASONS_RESPITE_DIRECTIVE),
				"no Mason's Respite directive at D5");
		helper.assertFalse(view.hasNode("masons_respite_followup") || view.hasNode("masons_respite_directive"),
				"no Mason's Respite option at D5: " + view.nodes().keySet());
		helper.succeed();
	}

	// =================================================================================================================
	// Band-private helpers (candidates for the harness)
	// =================================================================================================================

	// =================================================================================================================
	// Review follow-ups: rank rites interrupted, relogs in the Vein-Mason chapter, the D5 hand-off, decision probes
	// =================================================================================================================

	/** The Sanguine Brotherhood (failure safe_retry): the caster dies mid-ceremony, then tries again. */
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = RITES)
	public static void brotherhoodInterruptedByDeath(GameTestHelper helper) {
		riteInterrupted(helper, false, true);
	}

	/** The Sanguine Brotherhood: the caster relogs mid-ceremony; the rite waits for them and completes. */
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = RITES)
	public static void brotherhoodInterruptedByRelog(GameTestHelper helper) {
		riteInterrupted(helper, false, false);
	}

	/** The Crimson Lodge (failure offering_loss): the caster dies mid-ceremony, then tries again. */
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = RITES)
	public static void crimsonLodgeInterruptedByDeath(GameTestHelper helper) {
		riteInterrupted(helper, true, true);
	}

	/** The Crimson Lodge: the caster relogs mid-ceremony; the rite waits for them and completes. */
	@GameTest(template = EMPTY, timeoutTicks = 9000, batch = RITES)
	public static void crimsonLodgeInterruptedByRelog(GameTestHelper helper) {
		riteInterrupted(helper, true, false);
	}

	/**
	 * A rank rite interrupted as a player interrupts one. The player lays the floor's pillars and braziers, plants the
	 * Staff and feeds the rite for 60 ticks, then either dies to real damage and respawns, or logs out and back in.
	 * After a death: the degree is unchanged, the rite is gone from the saved data, the Living Staff is not lost or
	 * duplicated (it comes back with the death drops), no offering is duplicated, and with the braziers re-armed a
	 * second planting starts the rite again. After a relog (inside the disconnect grace): the rite is still there and
	 * the player finishes it to the next Degree.
	 */
	private static void riteInterrupted(GameTestHelper helper, boolean lodge, boolean death) {
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 20, 12));
		if (lodge) {
			PlaythroughStates.adeptD4(p); // ARRANGE
			VeinMasonScarLesson.Lesson lesson = lessonTaken(p); // ARRANGE: the Vein-Mason chapter done, by its proofs
			scarLearned(p, lesson); // ARRANGE
			grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN,
					HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT);
		} else {
			PlaythroughStates.initiateD3(p); // ARRANGE
			grant(p, HarbingerAdvancementGranter.ADV_MNEMONIST_WOVEN_VESSEL_COMPLETE,
					HarbingerAdvancementGranter.ADV_MNEMONIST_FIRST_WEAVE_COMPLETE,
					HarbingerAdvancementGranter.ADV_MNEMONIST_WOVEN_VESSEL_FINISHED); // ARRANGE: the Woven Vessel done
		}
		tools(p); // ARRANGE
		PlaythroughStates.blood(p, 2500); // ARRANGE
		int from = p.degree();
		String label = (lodge ? "Crimson Lodge" : "Sanguine Brotherhood") + (death ? " death" : " relog");
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN),
				lodge ? "illuminatus_rite" : "sanguine_brotherhood");
		BiFunction<ActiveCardinalRite, CardinalRiteRecipe, Vec3> aim = lodge ? supportSigilNodes(p) : (rite, recipe) -> null;
		p.moveTo(riteStand(floor));
		int[] fed = new int[1];
		int[] offeringsBefore = new int[1];
		PlaythroughClock clock = PlaythroughClock.start(helper);
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		clock.then(() -> p.wield(ItemInit.living_staff.get()))
				.step(() -> PlaythroughClock.rite(p, floor.focus(), 7000, aim, true, () -> ++fed[0] > 60))
				.then(() -> {
					CardinalRiteSavedData saved = CardinalRiteSavedData.get(p.player().serverLevel());
					helper.assertTrue(saved.getRite(p.uuid()) != null, label + ": the rite is still running after 60 ticks");
					helper.assertTrue(p.count(ItemInit.living_staff.get()) == 0, "the planted Staff is held by the rite");
					offeringsBefore[0] = offeringsAround(p, floor);
				});
		if (death) {
			clock.then(() -> {
						BlockPos deathSpot = p.player().blockPosition();
						Outcome died = p.die();
						CardinalRiteSavedData saved = CardinalRiteSavedData.get(p.player().serverLevel());
						helper.assertTrue(saved.getRite(p.uuid()) == null, label + ": a death ends the rite; " + died);
						p.respawn();
						p.moveTo(deathSpot);
						for (Item item : List.of(ItemInit.living_staff.get(), ItemInit.blood_projection.get(),
								ItemInit.blood_absorption.get())) {
							p.pickUpNear(deathSpot, item);
						}
						int staffs = p.count(ItemInit.living_staff.get())
								+ dropsOf(p, deathSpot, ItemInit.living_staff.get());
						int offeringsAfter = offeringsAround(p, floor);
						PlaythroughLog.note(helper, label + ": died saying " + died.saidKeys() + "; degree " + p.degree()
								+ "; Staffs held " + p.count(ItemInit.living_staff.get()) + " (all " + staffs
								+ "); offerings " + offeringsBefore[0] + " -> " + offeringsAfter + " ("
								+ floor.recipe().getCeremony().failureProfile() + ")");
						helper.assertTrue(p.degree() == from, "a death keeps the degree at " + from + ", not " + p.degree());
						helper.assertTrue(p.count(ItemInit.living_staff.get()) == 1 && staffs == 1,
								"the Living Staff comes back once, not lost or doubled: held " + p.count(ItemInit.living_staff.get())
										+ ", in all " + staffs);
						helper.assertTrue(offeringsAfter <= offeringsBefore[0],
								"no offering is duplicated: " + offeringsBefore[0] + " -> " + offeringsAfter);
						tools(p); // ARRANGE: whatever conjured tool the death took is remade
						PlaythroughStates.blood(p, 2500); // ARRANGE: the respawned pool rested
					});
			braziers(clock, p, floor);
			clock.then(() -> {
				p.wield(ItemInit.living_staff.get());
				Outcome again = p.useOn(floor.focus());
				CardinalRiteSavedData saved = CardinalRiteSavedData.get(p.player().serverLevel());
				helper.assertTrue(saved.getRite(p.uuid()) != null, label + ": a second planting starts the rite; " + again);
			}).run();
			return;
		}
		clock.then(() -> {
					p.relog();
					CardinalRiteSavedData saved = CardinalRiteSavedData.get(p.player().serverLevel());
					helper.assertTrue(saved.getRite(p.uuid()) != null, label + ": a relog inside the grace keeps the rite");
				})
				.step(() -> PlaythroughClock.rite(p, floor.focus(), 7000, aim, false, () -> false))
				.then(() -> {
					PlaythroughLog.note(helper, label + ": after the relog the rite ended at degree " + p.degree() + "; " + p.last());
					helper.assertTrue(p.degree() == from + 1, "the relogged caster finishes the rite to degree " + (from + 1)
							+ ", not " + p.degree());
					helper.assertTrue(p.count(ItemInit.living_staff.get()) == 1, "the Staff comes back once");
				})
				.run();
	}

	/** Offerings this rite takes, wherever they are: in the floor's braziers, lying near it, or in the pack. */
	private static int offeringsAround(PlaythroughPlayer p, PlaythroughSites.RiteFloor floor) {
		int total = 0;
		for (ItemStack offering : offerings(floor.recipe())) {
			for (BlockPos socket : floor.brazierSockets()) {
				if (p.player().serverLevel().getBlockEntity(socket) instanceof IronBrazierBlockEntity brazier
						&& brazier.hasOffering() && ItemStack.isSameItem(brazier.getOfferingForMatching(), offering)) {
					total++;
				}
			}
			total += dropsOf(p, floor.focus(), offering.getItem()) + p.count(offering.getItem());
		}
		return total;
	}

	/**
	 * A prepared pattern naming a scar the player has not learned, committed at a lit Brazier with held Absorption:
	 * the refusal names the scar by its display name, not its id path.
	 */
	// FIX: ScarBrazierRite and ItemScarPattern showed the raw scar id path; they now show item.hemomancy.<scar>.
	@GameTest(template = EMPTY, timeoutTicks = 500, batch = BATCH)
	public static void scarRefusalNamesTheScar(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		p.give(ItemScarPattern.createPreparedPattern(List.of(lesson.patternScarId()))); // ARRANGE: a pattern from a friend
		String nameKey = "item." + lesson.patternScarId().getNamespace() + "." + lesson.patternScarId().getPath();
		int[] mark = new int[1];
		PlaythroughClock.start(helper)
				.then(() -> {
					insert(p, respite.brazier(), pattern(lesson.patternScarId()), "the unlearnt pattern");
					mark[0] = p.mark();
				})
				.step(() -> lightBrazier(p, respite.brazier()))
				.step(() -> p.hold(ItemInit.blood_absorption.get(), 30, bowl(respite.brazier())))
				.then(() -> {
					List<Outcome.ChatLine> said = p.chatSince(mark[0]);
					PlaythroughLog.note(helper, "unlearnt-scar refusal: " + said);
					boolean named = said.stream().anyMatch(line -> line.keys().contains(
							"message.hemomancy.scar_brazier_rite.the_pattern_contains_a_scar_you") && line.keys().contains(nameKey));
					helper.assertTrue(LangKeys.exists(nameKey), "the scar has a display name: " + nameKey);
					helper.assertTrue(named, "the refusal names the scar by " + nameKey + ": " + said);
				})
				.run();
	}

	/**
	 * Relogs through the Vein-Mason chapter: after the first lesson, with the Effigy charge 300 of 500 mL in, and with
	 * the scar learnt but the loadout not committed. Nothing is lost: the lesson advancement stays, the kit (Spike,
	 * pattern, offerings, Scalpel) is still in the pack and carves the scar for real from the Respite's Seat, the Effigy
	 * keeps the charge and finishes it, the pattern pops once and the commit still earns first_effigy_loadout.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 3000, batch = CHAMBER)
	public static void relogThroughTheVeinMasonChapter(GameTestHelper helper) {
		ChamberFixtures.require(helper);
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = adept(helper, yard(helper));
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		double[] charged = new double[1];
		PlaythroughClock clock = PlaythroughClock.start(helper)
				.then(() -> {
					p.talkTo(respite.anchorite());
					Outcome taught = p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON);
					helper.assertTrue(taught.rewardDelivered(), "the first lesson is given; " + taught);
					p.relog();
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_LESSON)),
							"a relog keeps the first lesson");
					DialogueView after = p.talkTo(respite.anchorite());
					PlaythroughLog.note(helper, "after a relog with the kit in the pack the Anchorite offers "
							+ after.reachableEvents());
					helper.assertTrue(p.count(ItemInit.mind_spike.get()) == 1 && carries(p, pattern(lesson.patternScarId())),
							"the Spike and the pattern are in the pack after the relog");
					for (ItemStack offering : lesson.offerings(p.player().level())) {
						helper.assertTrue(p.count(offering.getItem()) > 0, "the kit's " + offering + " is in the pack after the relog");
					}
				});
		carveFromTheSeat(clock, p, respite, () -> lesson, new double[1]);
		clock.then(() -> {
					p.moveTo(yard(helper));
					p.give(new ItemStack(ItemInit.runic_motif_paper.get())); // ARRANGE: the paper the kit leaves out
					prepareEffigy(p, respite.effigy(), lesson.patternScarId());
				})
				.step(() -> p.holdUntil(ItemInit.blood_projection.get(), 400, () -> Vec3.atCenterOf(respite.effigy()),
						() -> effigy(p, respite.effigy()).getPendingBlood() >= 300.0D))
				.then(() -> {
					charged[0] = effigy(p, respite.effigy()).getPendingBlood();
					p.relog();
					helper.assertTrue(effigy(p, respite.effigy()).hasPendingMotif()
							&& effigy(p, respite.effigy()).getPendingBlood() >= charged[0] - 0.01D,
							"the Effigy keeps the motif and the " + charged[0] + " mL across a relog");
				})
				.step(() -> p.holdUntil(ItemInit.blood_projection.get(), 400, () -> Vec3.atCenterOf(respite.effigy()),
						() -> !effigy(p, respite.effigy()).hasPendingMotif()))
				.idle(2)
				.then(() -> {
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN)),
							"the relogged charger earns first_effigy_pattern");
					p.pickUpNear(respite.effigy(), ItemInit.scar_pattern.get());
					helper.assertTrue(dropsOf(p, respite.effigy(), ItemInit.scar_pattern.get()) == 0
							&& carries(p, pattern(lesson.patternScarId())), "the pattern pops once and is picked up");
					p.relog();
					helper.assertFalse(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)),
							"nothing is committed yet");
				});
		learnAtBrazier(clock, p, respite.brazier(), prepared(lesson.patternScarId()), "the prepared pattern");
		clock.then(() -> helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_LOADOUT)),
				"after the relogs the commit still earns first_effigy_loadout")).run();
	}

	/**
	 * The D5 hand-off to the Brined Court: the Vicar's "Who else keeps to the sea?" topic, then a Voyager's Court
	 * explanation, which issues exactly one Relay Chart. Asking again while it is carried gives nothing; with the chart
	 * lost, whether it is reissued is logged.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void d5CourtReferralReachesTheVoyager(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		HarbingerVoyagerEntity voyager = PlaythroughNpcs.voyager(helper, PlaythroughSites.stand(helper, 6, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		DialogueView atVicar = p.talkTo(vicar);
		atVicar.assertLangKeys(helper, "the D5 Vicar").assertNoDeadEnds(helper, "the D5 Vicar");
		helper.assertTrue(atVicar.hasNode("court"), "the D5 Vicar has the Court topic: " + atVicar);
		helper.assertTrue(atVicar.optionByText("hemomancy.dialogue.vicar.option.ask_about_court").isPresent(),
				"the Court question is asked in the Vicar's tree: " + atVicar);
		p.approach(voyager);
		DialogueView atVoyager = p.talkTo(voyager);
		atVoyager.assertLangKeys(helper, "the Voyager to a D5 player").assertNoDeadEnds(helper, "the Voyager");
		helper.assertTrue(atVoyager.offers(CourtDiscoveryDialogue.VOYAGER_LEARN), "the Voyager explains the Court: " + atVoyager);
		Outcome learn = p.choose(voyager, CourtDiscoveryDialogue.VOYAGER_LEARN);
		p.pickUpNear(voyager.blockPosition(), ItemInit.relay_chart.get());
		PlaythroughLog.note(helper, "court learn: " + learn.describe() + "; charts carried " + p.count(ItemInit.relay_chart.get()));
		helper.assertTrue(p.count(ItemInit.relay_chart.get()) == 1, "exactly one Relay Chart arrives; " + learn);
		DialogueView again = p.talkTo(voyager);
		helper.assertFalse(again.offers(CourtDiscoveryDialogue.VOYAGER_CHART), "no chart is offered while one is carried: " + again);
		Outcome forged = p.forge(CourtDiscoveryDialogue.VOYAGER_CHART, voyager.getId());
		p.pickUpNear(voyager.blockPosition(), ItemInit.relay_chart.get());
		helper.assertTrue(p.count(ItemInit.relay_chart.get()) == 1, "asking again while carrying gives nothing; " + forged);
		removeAll(p, ItemInit.relay_chart.get()); // ARRANGE: the chart is lost
		DialogueView lost = p.talkTo(voyager);
		boolean reoffered = lost.offers(CourtDiscoveryDialogue.VOYAGER_CHART);
		if (reoffered) p.choose(voyager, CourtDiscoveryDialogue.VOYAGER_CHART);
		p.pickUpNear(voyager.blockPosition(), ItemInit.relay_chart.get());
		PlaythroughLog.note(helper, "lost Relay Chart: reoffered=" + reoffered + ", charts now " + p.count(ItemInit.relay_chart.get()));
		helper.succeed();
	}

	/** Founding a Bloodline, planted on its floor: at D4 it does not start; at D5 the same floor starts it. */
	@GameTest(template = EMPTY, timeoutTicks = 3000, batch = RITES)
	public static void bloodlineFoundingOpensAtD5(GameTestHelper helper) {
		covenantRiteOpensAtD5(helper, "bloodline_founding");
	}

	/** Founding a Fane, planted on its floor: at D4 it does not start; at D5 the same floor starts it. */
	@GameTest(template = EMPTY, timeoutTicks = 3000, batch = RITES)
	public static void foundingFaneOpensAtD5(GameTestHelper helper) {
		covenantRiteOpensAtD5(helper, "founding_fane");
	}

	/**
	 * A D5 Covenant rite's floor laid, its pillars and braziers set by the player. A D4 player plants the Staff and
	 * the rite does not start and they are told it needs Degree 5; promoted to D5, the same planting starts it.
	 */
	private static void covenantRiteOpensAtD5(GameTestHelper helper, String recipe) {
		PlaythroughPlayer p = adept(helper, PlaythroughSites.stand(helper, 20, 12));
		PlaythroughStates.blood(p, 3000); // ARRANGE
		PlaythroughSites.RiteFloor floor = PlaythroughSites.riteFloor(p, helper.absolutePos(RITE_ORIGIN), recipe);
		p.moveTo(riteStand(floor));
		PlaythroughClock clock = PlaythroughClock.start(helper);
		buildStructure(clock, p, floor);
		braziers(clock, p, floor);
		if (floor.recipe().hasMedium()) {
			clock.then(() -> {
				Item medium = floor.recipe().getMedium().getItems()[0].getItem();
				p.give(new ItemStack(medium)); // ARRANGE: the medium is made elsewhere (the Fane's Sanguine Quintessence)
				p.wield(medium);
				Outcome seated = p.useOn(floor.focus());
				PlaythroughLog.note(helper, recipe + ": seating the medium " + medium + ": " + seated.describe());
				helper.assertTrue(p.count(medium) == 0, "the player seats the medium in the Focus; " + seated);
			});
		}
		clock.then(() -> {
			p.wield(ItemInit.living_staff.get());
			Outcome early = p.useOn(floor.focus());
			CardinalRiteSavedData saved = CardinalRiteSavedData.get(p.player().serverLevel());
			PlaythroughLog.note(helper, recipe + " at D4 said " + early.saidKeys());
			helper.assertTrue(saved.getRite(p.uuid()) == null, recipe + " does not start at D4; " + early);
			early.said("message.hemomancy.cardinal_rite_activation.this_rite_requires");
			PlaythroughStates.illuminatusD5(p); // ARRANGE: the Crimson Lodge is its own test
			tools(p); // ARRANGE
			PlaythroughStates.blood(p, 3000); // ARRANGE
			p.moveTo(riteStand(floor));
			p.wield(ItemInit.living_staff.get());
			Outcome started = p.useOn(floor.focus());
			if (recipe.equals("founding_fane")) {
				// The Fane comes after the Bloodline: without one the planting is refused with a line saying so.
				helper.assertTrue(saved.getRite(p.uuid()) == null && started.saidKeys().contains(
						"message.hemomancy.cardinal_rite_activation.the_founding_fane_requires_an_established"),
						"a D5 player with no bloodline is told the Fane needs one; " + started);
				foundedBloodline(p); // ARRANGE: the Bloodline Founding is its own test
				p.wield(ItemInit.living_staff.get());
				started = p.useOn(floor.focus());
			}
			PlaythroughLog.note(helper, recipe + " at D5: " + started.describe());
			helper.assertTrue(saved.getRite(p.uuid()) != null, recipe + " starts at D5; " + started);
			clearRiteNow(p);
		}).run();
	}

	/** ARRANGE: the player founded and leads a registered bloodline (disbanded when the test ends). */
	private static void foundedBloodline(PlaythroughPlayer p) {
		ServerPlayer server = p.player();
		HemoCapabilityAccess.getInitiatoryDegree(server).setHasFoundedBloodline(true);
		var data = com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodlineSavedData
				.get(server.server.overworld());
		var line = new com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.Bloodline(
				"Fane test line", server.getUUID(), java.util.UUID.randomUUID(), new ArrayList<>());
		data.registerBloodline(line);
		PlaythroughCleanup.onEnd(p.helper(), () -> data.disbandBloodline(line.getBloodlineUUID()));
		var volume = HemoCapabilityAccess.getBloodVolume(server);
		volume.setBloodLine(line);
		com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents.syncVolume(server, volume);
	}

	/** Ends the player's running rite at once, Staff restored, as the clock's cleanup does at the end of a test. */
	private static void clearRiteNow(PlaythroughPlayer p) {
		ServerLevel level = p.player().serverLevel();
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(level);
		ActiveCardinalRite rite = saved.getRite(p.uuid());
		if (rite == null) return;
		com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteOrdealEngine.clearThreats(level, rite);
		com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow.restore(p.player(), rite);
		saved.removeRite(p.uuid());
	}

	// --- Decision probes -------------------------------------------------------------------------------------------

	/** The Vicar's Monolith scrap asked for three times at D5, then lost and asked for again. */
	// RULING PT-27 (NQ-10-7, 2026-11-14): a scrap whenever none is carried or owed, never a second while one is held.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void monolithScrapIsRepeatable(GameTestHelper helper) {
		HarbingerVicarEntity vicar = PlaythroughNpcs.vicar(helper, PlaythroughSites.stand(helper, 12, 8));
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, PlaythroughSites.stand(helper, 12, 11));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		for (int ask = 0; ask < 3; ask++) {
			p.talkTo(vicar);
			p.choose(vicar, "give_sanguine_monolith_blueprint");
		}
		int carried = p.count(ItemInit.mnemonic_blueprint.get());
		PlaythroughLog.note(helper, "PT-27 three asks for the Monolith scrap: " + carried + " carried");
		helper.assertTrue(carried == 1, "PT-27: one Monolith scrap at a time; " + carried + " carried");
		removeAll(p, ItemInit.mnemonic_blueprint.get()); // ARRANGE: the scrap is lost
		p.talkTo(vicar);
		p.choose(vicar, "give_sanguine_monolith_blueprint").gave(ItemInit.mnemonic_blueprint.get(), 1);
		helper.succeed();
	}

	/**
	 * A reward the Anchorite refuses (the D5 reward before D5_READY) moves the dialogue to a node that may say it was
	 * given. Logs the option's next node and what the server did; expects a refusal line at least.
	 */
	// FIX: PT-28 (was D-28). Wherever a reward can be refused, the refusal says why.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void refusedRewardSaysWhy(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(p); // ARRANGE: D5, the strain not yet caused
		DialogueView view = p.talkTo(respite.anchorite());
		var option = view.option(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD);
		Outcome asked = option.isPresent() && option.get().presentation().enabled()
				? p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD)
				: p.forge(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_D5_REWARD, respite.anchorite().getId());
		String next = option.map(o -> o.nextNodeId()).orElse("(not shown)");
		PlaythroughLog.note(helper, "D-28 early D5 reward: shown=" + option.isPresent() + ", next node " + next + ", server "
				+ asked.describe());
		helper.assertFalse(asked.rewardDelivered(), "the early D5 reward is refused; " + asked);
		asked.said("hemomancy.dialogue.event.anchorite_reward_unready");
		helper.succeed();
	}

	/** With the vascular-degradation server config off, the first Thelemic cast after the D4 reward is the strain. */
	// RULING PT-29 (NQ-10-11, 2026-11-14): the fallback strain route for a server that turns degradation off.
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void d5StrainWithDegradationOff(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		ServerPlayer sp = p.player();
		var memory = HemoCapabilityAccess.thelemicMemory(sp);
		memory.learnAndAddReserve(ThelemicMemory.SANGUINE_FISTS, 1_200); // ARRANGE: a Thelemic memory to strain with
		memory.activate(ThelemicMemory.SANGUINE_FISTS);
		var vascular = HemoCapabilityAccess.getVascularSystem(sp);
		vascular.getVascularSystem().put(EnumVeinSections.ARMS, 30.4F); // ARRANGE: one cast from Varicose
		VascularSystemEvents.syncVascular(sp, vascular);
		boolean before = HemoServerConfig.VASCULAR_DEGRADATION_ON_MANIP_ENABLED.get();
		int casts = 0;
		try {
			HemoServerConfig.VASCULAR_DEGRADATION_ON_MANIP_ENABLED.set(false); // ARRANGE: a server that turned it off
			for (int i = 0; i < 6; i++) {
				PlaythroughStates.blood(p, 1500); // ARRANGE
				if (ThelemicMemoryActivationService.tryTrigger(sp, ThelemicMemory.SANGUINE_FISTS, 20 + i)) casts++;
			}
		} finally {
			HemoServerConfig.VASCULAR_DEGRADATION_ON_MANIP_ENABLED.set(before);
		}
		boolean counted = p.has(adv(VeinMasonAssignments.D5_VARICOSE));
		DialogueView view = p.talkTo(respite.anchorite());
		PlaythroughLog.note(helper, "D-29 degradation off: " + casts + " casts, arms "
				+ HemoCapabilityAccess.getVascularSystem(sp).getVascularSystem().get(EnumVeinSections.ARMS)
				+ ", strain recorded=" + counted + ", the Mason says " + view.lineKeys());
		helper.assertTrue(counted, "PT-29: a server with degradation off still has a way through the D5 strain");
		helper.succeed();
	}

	/** PT-22: a section Varicose before the chapter counts once when the Mason's fifth-Degree tree opens. */
	@GameTest(template = EMPTY, timeoutTicks = 100, batch = BATCH)
	public static void varicoseSectionCountsWhenTheMasonTreeOpens(GameTestHelper helper) {
		PlaythroughSites.MasonsRespite respite = respite(helper);
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, yard(helper));
		PlaythroughStates.illuminatusD5(p); // ARRANGE
		ServerPlayer sp = p.player();
		var vascular = HemoCapabilityAccess.getVascularSystem(sp);
		vascular.getVascularSystem().put(EnumVeinSections.LEGS, 30.0F); // ARRANGE: Varicose before any cast
		VascularSystemEvents.syncVascular(sp, vascular);
		helper.assertFalse(p.has(adv(VeinMasonAssignments.D5_VARICOSE)), "no strain is recorded before the talk");
		DialogueView view = p.talkTo(respite.anchorite());
		helper.assertTrue(p.has(adv(VeinMasonAssignments.D5_VARICOSE)),
				"the Varicose legs count once the Mason's tree opens: " + view.lineKeys());
		helper.assertTrue(view.offers(HarbingerCicatrixAnchoriteDialogueTrees.EVENT_DIAGNOSIS),
				"the Mason offers the diagnosis: " + view);
		helper.succeed();
	}

	private static String adv(ResourceLocation id) {
		return id.getPath();
	}

	private static void grant(PlaythroughPlayer p, ResourceLocation... ids) {
		for (ResourceLocation id : ids) HarbingerAdvancementGranter.grantIfNotDone(p.player(), id);
	}

	private static BlockPos yard(GameTestHelper helper) {
		return PlaythroughSites.stand(helper, YARD_X, YARD_Z);
	}

	private static PlaythroughSites.MasonsRespite respite(GameTestHelper helper) {
		return PlaythroughSites.masonsRespite(helper, PlaythroughSites.stand(helper, RESPITE_X, RESPITE_Z));
	}

	/** ARRANGE: a degree 4 player with a full pool and the blood tools. */
	private static PlaythroughPlayer adept(GameTestHelper helper, BlockPos at) {
		PlaythroughPlayer p = PlaythroughPlayer.create(helper, at);
		PlaythroughStates.adeptD4(p);
		PlaythroughStates.blood(p, 2000);
		tools(p);
		return p;
	}

	/** ARRANGE: Blood Projection, Blood Absorption and a Living Staff, each given only when missing. */
	private static void tools(PlaythroughPlayer p) {
		for (Item tool : List.of(ItemInit.blood_projection.get(), ItemInit.blood_absorption.get(), ItemInit.living_staff.get())) {
			if (p.count(tool) == 0) p.give(new ItemStack(tool));
		}
	}

	/** ARRANGE: the first lesson as the Anchorite gives it, the kit (pattern, Spike, offerings, Scalpel) in the pack. */
	private static VeinMasonScarLesson.Lesson lessonTaken(PlaythroughPlayer p) {
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_LESSON);
		p.give(lesson.patternStack());
		p.give(new ItemStack(ItemInit.mind_spike.get()));
		for (ItemStack offering : lesson.offerings(p.player().level())) p.give(offering);
		if (p.count(ItemInit.vivianite_scalpel.get()) == 0) p.give(new ItemStack(ItemInit.vivianite_scalpel.get()));
		return lesson;
	}

	/** ARRANGE: the scar carved and so learnt (the carve is firstScarCarvedFromTheRespiteSeat's subject). */
	private static void scarLearned(PlaythroughPlayer p, VeinMasonScarLesson.Lesson lesson) {
		HemoCapabilityAccess.getScarState(p.player()).addKnownCerebralScar(lesson.patternScarId());
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED);
	}

	/** ARRANGE: a second student who learnt the same scar. */
	private static void learnSameScar(PlaythroughPlayer p, VeinMasonScarLesson.Lesson lesson) {
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_LESSON,
				HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED);
		HemoCapabilityAccess.getScarState(p.player()).addKnownCerebralScar(lesson.patternScarId());
	}

	/** ARRANGE: the Effigy's prepared pattern in the inventory and its advancement. */
	private static void effigyPrepared(PlaythroughPlayer p, VeinMasonScarLesson.Lesson lesson) {
		grant(p, HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_EFFIGY_PATTERN);
		p.give(ItemScarPattern.createPreparedPattern(List.of(lesson.patternScarId())));
	}

	/** ARRANGE: three sections Varicose and the strain recorded through its recorder (the cast is not under test). */
	private static void strainToVaricose(PlaythroughPlayer p) {
		ServerPlayer sp = p.player();
		var vascular = HemoCapabilityAccess.getVascularSystem(sp);
		for (EnumVeinSections section : List.of(EnumVeinSections.HEAD, EnumVeinSections.ARMS, EnumVeinSections.BODY)) {
			vascular.getVascularSystem().put(section, 30.0F);
		}
		VascularSystemEvents.syncVascular(sp, vascular);
		VeinMasonAssignments.onThelemicStrain(sp, EnumBloodFlow.VARICOSE);
		p.helper().assertTrue(p.has(adv(VeinMasonAssignments.D5_VARICOSE)), "the strain is recorded for the Mason");
	}

	/** The first lesson taken for real: talk and choose; the kit goes to the pack. */
	private static VeinMasonScarLesson.Lesson takeFirstLesson(PlaythroughPlayer p, PlaythroughSites.MasonsRespite respite) {
		VeinMasonScarLesson.Lesson lesson = VeinMasonScarLesson.forPlayer(p.player());
		p.talkTo(respite.anchorite());
		Outcome taught = p.choose(respite.anchorite(), HarbingerCicatrixAnchoriteDialogueTrees.EVENT_FIRST_LESSON);
		p.helper().assertTrue(taught.rewardDelivered(), "the first lesson is delivered; " + taught);
		return lesson;
	}

	// --- The carve in the student's own Chamber ---------------------------------------------------------------------

	/** What held Projection pays to light a cold Brazier. */
	private static final double LIGHTING_BLOOD = 50.0D;

	/**
	 * Adds the first carve to {@code clock}, as a player plays it from the Respite: a sneaking click on the Seat into
	 * their own Chamber; the Mind Spike driven into the Arbor, the player's tick run until its impact cracks the sky;
	 * each layer's offering put in one of the room's Braziers with ordinary use and lit by held Projection; the Scalpel
	 * held on the crack, the pattern paper in the off hand, until the cut opens; then one press of the blade on each
	 * cell of each layer, in layer order. Ends with the scar known, every offering burned, the paper put away and the
	 * visit over, the player back at the Respite. {@code spent[0]} gets what the lighting and the layers cost.
	 * {@code lesson} is read when the steps run, so a chain can take the lesson in an earlier step.
	 */
	private static void carveFromTheSeat(PlaythroughClock clock, PlaythroughPlayer p, PlaythroughSites.MasonsRespite respite,
			Supplier<VeinMasonScarLesson.Lesson> lesson, double[] spent) {
		GameTestHelper helper = p.helper();
		double[] before = new double[1];
		clock.then(() -> {
					ChamberFixtures.require(helper);
					p.moveTo(respite.seat().west());
					Outcome sat = sitOnTheSeat(p, respite.seat());
					helper.assertTrue(inChamber(p), "the Respite's Seat takes the student into their Chamber; " + sat);
					helper.assertTrue(ChamberOfWillManager.inOwnRoom(p.player()), "into their own room");
					ArborOfWillEntity arbor = arbor(p);
					p.moveTo(cell(p).offset(0, 1, 2));
					p.wield(ItemInit.mind_spike.get());
					Outcome driven = p.interactOn(arbor);
					helper.assertTrue(MindSpikePlanting.isPlanting(p.player()), "the Spike goes into the Arbor; " + driven);
				})
				.until(200, () -> {
					p.tickOnce();
					return skyCracked(p);
				}, "the Spike's impact cracks the sky")
				.then(() -> {
					helper.assertTrue(arbor(p).spiked(), "the Spike stays lodged in the Arbor");
					helper.assertTrue(p.count(ItemInit.mind_spike.get()) == 0, "the Spike is spent");
					before[0] = p.blood();
				})
				.segment("light the offerings", c -> {
					ScarRecipe recipe = recipeOf(p, lesson.get());
					List<BlockPos> braziers = roomBraziers(p);
					helper.assertTrue(braziers.size() >= recipe.layers().count(), "a room Brazier for each of the "
							+ recipe.layers().count() + " layers: " + braziers);
					for (int layer = 1; layer <= recipe.layers().count(); layer++) {
						BlockPos pos = braziers.get(layer - 1);
						Ingredient offering = recipe.offering(layer);
						String label = "layer " + layer + "'s offering";
						c.then(() -> {
									p.moveTo(besideBrazier(p, pos));
									insert(p, pos, offering, label);
								})
								.step(() -> lightBrazier(p, pos))
								.then(() -> helper.assertTrue(lit(p, pos), "held Projection lights " + label + "; " + p.last()));
					}
				})
				.then(() -> {
					p.moveTo(cell(p).offset(0, 1, 2));
					p.wield(ItemInit.vivianite_scalpel.get());
					toOffHand(p, pattern(lesson.get().patternScarId()));
					helper.assertTrue(ScarCarving.check(p.player()).isEmpty(),
							"nothing refuses the cut: " + ScarCarving.check(p.player()));
				})
				.step(() -> p.holdUntil(ItemInit.vivianite_scalpel.get(), ScarCarvingRules.OPEN_TICKS * 4, () -> crack(p),
						() -> ScarCarving.active(p.player())))
				.then(() -> helper.assertTrue(ScarCarving.active(p.player()),
						"held on the crack, the Scalpel opens the cut; " + p.last()))
				.segment("cut the layers", c -> {
					ScarCarveStatePacket state = ScarCarving.state(p.player()).orElseThrow();
					ScarRecipe recipe = recipeOf(p, lesson.get());
					helper.assertTrue(state.layer() == 1, "the carve starts on the first layer, not " + state.layer());
					for (int layer = state.layer(); layer <= recipe.layers().count(); layer++) {
						long mask = recipe.layers().mask(layer);
						for (int cell = 0; cell < 64; cell++) {
							if ((mask & (1L << cell)) == 0L) continue;
							int at = cell;
							// One press per cell: blade down on it for a tick, then lifted, so no stroke crosses the ground.
							c.step(() -> p.holdUntil(ItemInit.vivianite_scalpel.get(), 1,
									() -> onCell(p, state.yaw0(), state.pitch0(), at), () -> false));
						}
					}
				})
				.then(() -> {
					VeinMasonScarLesson.Lesson carved = lesson.get();
					helper.assertTrue(HemoCapabilityAccess.getScarState(p.player()).knowsCerebralScar(carved.patternScarId()),
							"the last layer closes and the scar " + carved.patternScarId() + " is learnt");
					helper.assertTrue(p.has(adv(HarbingerAdvancementGranter.ADV_VEIN_MASON_FIRST_SCAR_LEARNED)),
							"the carve records first_scar_learned");
					helper.assertFalse(ScarCarving.active(p.player()), "the carve has closed");
					for (BlockPos pos : roomBraziers(p)) {
						helper.assertFalse(lit(p, pos) && brazier(p, pos).hasOffering(),
								"every offering burned and its Brazier out: " + pos.toShortString());
					}
					spent[0] = before[0] - p.blood();
					PlaythroughLog.note(helper, "the first carve from the Seat (" + carved.patternScarId() + ") cost "
							+ spent[0] + " mL");
					emptyOffHand(p);
					ChamberVisitService.returnFromVisit(p.player()); // ARRANGE: out again (the paired chair is not under test)
					helper.assertTrue(p.player().level() == helper.getLevel(), "the visit ends at the Respite");
				});
	}

	/** A sneaking click on the Seat with both hands empty (a sneaking click with anything held skips the block). */
	private static Outcome sitOnTheSeat(PlaythroughPlayer p, BlockPos seat) {
		emptyHand(p);
		emptyOffHand(p);
		Outcome sat = p.sneakUseOn(seat);
		ChamberFixtures.arrived(p.player());
		return sat;
	}

	private static boolean inChamber(PlaythroughPlayer p) {
		return p.player().level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL);
	}

	private static boolean skyCracked(PlaythroughPlayer p) {
		return ChamberOfWillManager.get(p.player().getServer()).skyCracked(p.uuid());
	}

	/** The centre of the student's own cell in the Chamber; their room's floor is its y. */
	private static BlockPos cell(PlaythroughPlayer p) {
		ChamberOfWillManager manager = ChamberOfWillManager.get(p.player().getServer());
		return manager.cellPos(manager.idFor(p.uuid()));
	}

	/**
	 * The student's Arbor, bound to them as the Chamber's own pass binds it for a player on the server's list (a test
	 * player is never ticked, so the pass may not have run yet).
	 */
	private static ArborOfWillEntity arbor(PlaythroughPlayer p) {
		ServerLevel chamber = p.player().serverLevel();
		ChamberOfWillManager manager = ChamberOfWillManager.get(p.player().getServer());
		Vec3 centre = Vec3.atBottomCenterOf(cell(p).above());
		List<ArborOfWillEntity> found = chamber.getEntitiesOfClass(ArborOfWillEntity.class, new AABB(centre, centre).inflate(1.0D));
		ArborOfWillEntity arbor = found.isEmpty() ? manager.ensureArborOfWill(chamber, p.uuid()) : found.get(0);
		if (!arbor.isOwnedBy(p.player())) arbor.configure(p.player(), manager.builtRadiusFor(p.uuid()), 0);
		return arbor;
	}

	/** The Braziers standing in the student's room, in a fixed order (west to east, then north to south). */
	private static List<BlockPos> roomBraziers(PlaythroughPlayer p) {
		ServerLevel level = p.player().serverLevel();
		BlockPos cell = cell(p);
		List<BlockPos> found = new ArrayList<>();
		int span = ChamberOfWillManager.MAX_ROOM_RADIUS + 1;
		for (int x = -span; x <= span; x++) {
			for (int z = -span; z <= span; z++) {
				BlockPos pos = cell.offset(x, 1, z);
				if (level.getBlockState(pos).is(BlockInit.iron_brazier.get())) found.add(pos);
			}
		}
		return found;
	}

	/** A floor spot beside a room Brazier, one block toward the gate and toward the Arbor's side. */
	private static BlockPos besideBrazier(PlaythroughPlayer p, BlockPos brazier) {
		int dx = brazier.getX() - cell(p).getX();
		return brazier.offset(-Integer.signum(dx), 0, 1);
	}

	/** A point sixteen blocks out along the crack's direction from the player's eye. */
	private static Vec3 crack(PlaythroughPlayer p) {
		return along(p, ChamberCrackRules.YAW, ChamberCrackRules.PITCH);
	}

	/** A point the look of the centre of {@code cell} on the open carve's grid passes through. */
	private static Vec3 onCell(PlaythroughPlayer p, float yaw0, float pitch0, int cell) {
		float u = (cell % 8 + 0.5F) / 8.0F;
		float v = (cell / 8 + 0.5F) / 8.0F;
		return along(p, yaw0 + (u - 0.5F) * ScarCarvingRules.YAW_SPAN, pitch0 + (v - 0.5F) * ScarCarvingRules.PITCH_SPAN);
	}

	private static Vec3 along(PlaythroughPlayer p, float yaw, float pitch) {
		double[] look = ChamberCrackRules.direction(yaw, pitch);
		return p.player().getEyePosition().add(look[0] * 16.0D, look[1] * 16.0D, look[2] * 16.0D);
	}

	private static ScarRecipe recipeOf(PlaythroughPlayer p, VeinMasonScarLesson.Lesson lesson) {
		ScarRecipe recipe = ItemScarPattern.getRecipeForScarId(lesson.patternScarId(), p.player().level());
		p.helper().assertTrue(recipe != null, "the scar " + lesson.patternScarId() + " has a carving recipe");
		return recipe;
	}

	/** Moves the first pack stack matching {@code what} into the off hand, as the swap key does. */
	private static void toOffHand(PlaythroughPlayer p, Predicate<ItemStack> what) {
		ServerPlayer player = p.player();
		if (what.test(player.getOffhandItem())) return;
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.items.size(); slot++) {
			ItemStack stack = inventory.items.get(slot);
			if (stack.isEmpty() || !what.test(stack) || slot == inventory.selected) continue;
			inventory.items.set(slot, player.getOffhandItem().copy());
			player.setItemInHand(InteractionHand.OFF_HAND, stack);
			return;
		}
		p.helper().fail("the player has nothing matching to hold in the off hand");
	}

	/** Puts what the off hand holds back in the pack. */
	private static void emptyOffHand(PlaythroughPlayer p) {
		ServerPlayer player = p.player();
		ItemStack off = player.getOffhandItem();
		if (off.isEmpty()) return;
		int free = player.getInventory().getFreeSlot();
		p.helper().assertTrue(free >= 0, "a free slot to put the off hand's " + off + " away");
		player.getInventory().items.set(free, off.copy());
		player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
	}

	private static ItemStack firstOf(PlaythroughPlayer p, ItemLike item) {
		var inventory = p.player().getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(item.asItem())) return inventory.getItem(slot);
		}
		p.helper().fail("the player carries no " + item.asItem());
		return ItemStack.EMPTY;
	}

	/**
	 * Adds the Brazier's offering lifecycle to {@code clock}: the offering clicked in, the fire lit by held
	 * Projection, then held Absorption until the offering is drawn out (or 200 ticks).
	 */
	private static void learnAtBrazier(PlaythroughClock clock, PlaythroughPlayer p, BlockPos brazierPos,
			Predicate<ItemStack> offering, String label) {
		clock.then(() -> insert(p, brazierPos, offering, label))
				.step(() -> lightBrazier(p, brazierPos))
				.then(() -> p.helper().assertTrue(lit(p, brazierPos), "held Projection lights the Brazier; " + p.last()))
				.step(() -> p.holdUntil(ItemInit.blood_absorption.get(), 200, () -> bowl(brazierPos),
						() -> !brazier(p, brazierPos).hasOffering()))
				.then(() -> p.helper().assertFalse(brazier(p, brazierPos).hasOffering(),
						"held Absorption draws out " + label + "; " + p.last()));
	}

	/** Opens the Effigy, selects {@code scarId} through its payload, closes it and sets motif paper on it. */
	private static void prepareEffigy(PlaythroughPlayer p, BlockPos effigyPos, ResourceLocation scarId) {
		GameTestHelper helper = p.helper();
		emptyHand(p);
		Outcome open = p.useOn(effigyPos);
		helper.assertTrue(p.player().containerMenu instanceof MasonsEffigyMenu, "the Effigy opens; " + open);
		PacketPrepareScarPattern.handle(new PacketPrepareScarPattern(effigyPos, List.of(scarId)), PayloadContexts.of(p.player()));
		helper.assertTrue(effigy(p, effigyPos).getSelectedScarIds().equals(List.of(scarId)),
				"the Effigy holds the selected scar: " + effigy(p, effigyPos).getSelectedScarIds());
		p.closeMenu();
		p.wield(ItemInit.runic_motif_paper.get());
		Outcome motif = p.useOn(effigyPos);
		helper.assertTrue(effigy(p, effigyPos).hasPendingMotif(), "the motif paper settles on the Effigy; " + motif);
	}

	private static void insert(PlaythroughPlayer p, BlockPos brazierPos, Predicate<ItemStack> offering, String label) {
		wieldStack(p, offering, label);
		Outcome put = p.useOn(brazierPos);
		p.helper().assertTrue(brazier(p, brazierPos).hasOffering(), label + " goes into the Brazier; " + put);
	}

	private static PlaythroughClock.Step lightBrazier(PlaythroughPlayer p, BlockPos brazierPos) {
		return p.holdUntil(ItemInit.blood_projection.get(), 160, () -> bowl(brazierPos), () -> lit(p, brazierPos));
	}

	/** A point inside the bowl of a floor brazier, so the look ray meets the brazier and not the floor behind it. */
	private static Vec3 bowl(BlockPos pos) {
		return Vec3.atBottomCenterOf(pos).add(0.0D, 0.3D, 0.0D);
	}

	private static boolean lit(PlaythroughPlayer p, BlockPos pos) {
		return BrazierBlock.isLit(p.player().serverLevel().getBlockState(pos));
	}

	private static IronBrazierBlockEntity brazier(PlaythroughPlayer p, BlockPos pos) {
		if (p.player().serverLevel().getBlockEntity(pos) instanceof IronBrazierBlockEntity brazier) return brazier;
		p.helper().fail("no Iron Brazier at " + pos.toShortString());
		return null;
	}

	private static MasonsEffigyBlockEntity effigy(PlaythroughPlayer p, BlockPos pos) {
		if (p.player().serverLevel().getBlockEntity(pos) instanceof MasonsEffigyBlockEntity effigy) return effigy;
		p.helper().fail("no Mason's Effigy at " + pos.toShortString());
		return null;
	}

	private static SomaticLoomBlockEntity loom(PlaythroughPlayer p, BlockPos pos) {
		if (p.player().serverLevel().getBlockEntity(pos) instanceof SomaticLoomBlockEntity loom) return loom;
		p.helper().fail("no Somatic Loom at " + pos.toShortString());
		return null;
	}

	private static boolean weavesBloodShot(PlaythroughPlayer p, SomaticLoomBlockEntity loom) {
		var recipe = loom.getCurRecipe();
		return recipe != null && recipe.getResultItem(p.player().level().registryAccess()).is(ItemInit.memory_blood_shot.get());
	}

	private static Predicate<ItemStack> pattern(ResourceLocation scarId) {
		return stack -> stack.is(ItemInit.scar_pattern.get()) && ItemScarPattern.getScarIds(stack).contains(scarId);
	}

	/** An Effigy-prepared pattern naming {@code scarId}; the Mason's template paper is kept after a carve. */
	private static Predicate<ItemStack> prepared(ResourceLocation scarId) {
		return pattern(scarId).and(ItemScarPattern::hasPreparedLoadout);
	}

	private static boolean carries(PlaythroughPlayer p, Predicate<ItemStack> what) {
		var inventory = p.player().getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (what.test(inventory.getItem(slot))) return true;
		}
		return false;
	}

	private static int dropsOf(PlaythroughPlayer p, BlockPos near, ItemLike item) {
		return p.player().serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
				new net.minecraft.world.phys.AABB(near).inflate(3.0D), drop -> drop.getItem().is(item.asItem())).size();
	}

	/** Selects an empty hotbar slot, or moves what is held into a free inventory slot. */
	private static void emptyHand(PlaythroughPlayer p) {
		var inventory = p.player().getInventory();
		if (inventory.getSelected().isEmpty()) return;
		for (int slot = 0; slot < 9; slot++) {
			if (inventory.items.get(slot).isEmpty()) {
				inventory.selected = slot;
				return;
			}
		}
		int free = inventory.getFreeSlot();
		p.helper().assertTrue(free >= 0, "the player has a free slot to empty their hand into");
		inventory.items.set(free, inventory.getSelected().copy());
		inventory.items.set(inventory.selected, ItemStack.EMPTY);
	}

	/** Brings the first stack matching {@code what} into the main hand, as {@code wield} does for an item. */
	private static ItemStack wieldStack(PlaythroughPlayer p, Predicate<ItemStack> what, String label) {
		var inventory = p.player().getInventory();
		if (!inventory.getSelected().isEmpty() && what.test(inventory.getSelected())) return inventory.getSelected();
		for (int slot = 0; slot < inventory.items.size(); slot++) {
			ItemStack stack = inventory.items.get(slot);
			if (stack.isEmpty() || !what.test(stack)) continue;
			if (slot < 9) {
				inventory.selected = slot;
			} else {
				ItemStack held = inventory.getSelected();
				inventory.items.set(inventory.selected, stack);
				inventory.items.set(slot, held);
			}
			return inventory.getSelected();
		}
		p.helper().fail("the player has no " + label + " to hold");
		return ItemStack.EMPTY;
	}

	private static void removeAll(PlaythroughPlayer p, ItemLike item) {
		var inventory = p.player().getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(item.asItem())) inventory.setItem(slot, ItemStack.EMPTY);
		}
	}

	/** ARRANGE: a block set directly (a structure piece the test does not play), removed when the test ends. */
	private static void set(GameTestHelper helper, BlockPos pos, Block block) {
		ServerLevel level = helper.getLevel();
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
		PlaythroughCleanup.onEnd(helper, () -> {
			if (level.getBlockState(pos).is(block)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		});
	}

	// --- Rite ground (lifted to PlaythroughRites) -------------------------------------------------------------------

	private static Vec3 riteStand(PlaythroughSites.RiteFloor floor) { return PlaythroughRites.riteStand(floor); }

	private static List<BlockPos> structureCells(CardinalRiteRecipe recipe, BlockPos focus, List<Block> blocks) { return PlaythroughRites.structureCells(recipe, focus, blocks); }

	private static void buildStructure(PlaythroughClock clock, PlaythroughPlayer p, PlaythroughSites.RiteFloor floor) { PlaythroughRites.buildStructure(clock, p, floor); }

	private static void build(PlaythroughPlayer p, BlockPos pos, Block block) { PlaythroughRites.build(p, pos, block); }

	private static List<ItemStack> offerings(CardinalRiteRecipe recipe) { return PlaythroughRites.offerings(recipe); }

	private static List<BlockPos> usedSockets(PlaythroughSites.RiteFloor floor) { return PlaythroughRites.usedSockets(floor); }

	private static void braziers(PlaythroughClock clock, PlaythroughPlayer p, PlaythroughSites.RiteFloor floor) { PlaythroughRites.braziers(clock, p, floor); }

	private static void braziers(PlaythroughClock clock, PlaythroughPlayer p, PlaythroughSites.RiteFloor floor, List<ItemStack> offerings) { PlaythroughRites.braziers(clock, p, floor, offerings); }

	private static Vec3 besideSocket(PlaythroughSites.RiteFloor floor, BlockPos socket) { return PlaythroughRites.besideSocket(floor, socket); }

	private static BiFunction<ActiveCardinalRite, CardinalRiteRecipe, Vec3> supportSigilNodes(PlaythroughPlayer p) { return PlaythroughRites.supportSigilNodes(p); }
}
