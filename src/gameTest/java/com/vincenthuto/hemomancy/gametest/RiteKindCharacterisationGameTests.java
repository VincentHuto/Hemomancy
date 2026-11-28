package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.HarbingerRecipeMapDefinitions;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.network.PlaceStructurePacket;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteActivation;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteCeremonyRules;
import com.vincenthuto.hemomancy.common.rite.CardinalRitePhase;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStationMatcher;
import com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteActivationRules;
import com.vincenthuto.hemomancy.common.rite.harbinger.HarbingerCardinalRiteEvents;
import com.vincenthuto.hemomancy.common.rite.harbinger.RiteKind;
import com.vincenthuto.hemomancy.common.rite.harbinger.RiteOfferingEscrow;
import com.vincenthuto.hemomancy.common.rite.harbinger.StationUpgradeRites;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeCatalog;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeTier;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.UpgradeStation;
import com.vincenthuto.hemomancy.common.rite.succession.SuccessionRites;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.succession.SuccessionSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Characterisation of the Cardinal Rite tick, kind by kind, before its dispatch is split into strategies (step 11).
 * Every rite here runs through the real level tick ({@code HarbingerCardinalRiteEvents.onLevelTick}), not through a
 * controller called by hand: each kind's start, its completion and the ways it ends, and a save and load in the middle
 * of the rite. The kinds are the Harbinger ceremony, the Unstained countdown, the Working craft, the station upgrade,
 * the Puppeteer trial and the Succession.
 */
@GameTestHolder("rite_kind_validation")
@PrefixGameTestTemplate(false)
public final class RiteKindCharacterisationGameTests {
	static final String NAMESPACE = "rite_kind_validation";
	private static final String ROOM = "empty";
	private static final String WIDE = "wide";
	private static final ResourceLocation CEREMONY = Hemomancy.rloc("cardinal_rite/initiate_rite");
	private static final ResourceLocation COUNTDOWN = Hemomancy.rloc("cardinal_rite/still_waters");
	private static final ResourceLocation CRAFT = Hemomancy.rloc("cardinal_rite/working/somatic_loom");
	private static final ResourceLocation TRIAL = Hemomancy.rloc("cardinal_rite/puppeteer_trial_sanguine_hound");
	private static final ResourceLocation RETIRED = Hemomancy.rloc("cardinal_rite/votary_rite");
	private static final ResourceLocation DEGREE_FIVE = Hemomancy.rloc("cardinal_rite/sanguine_dominion");
	private static final BlockPos FOCUS = new BlockPos(16, 3, 12);

	private RiteKindCharacterisationGameTests() {
	}

	// ---- Harbinger ceremony -------------------------------------------------------------------------------------

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_ceremony_start")
	public static void ceremonyStartsByPlantingTheStaff(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		ActiveCardinalRite active = rite.active();
		assertKind(helper, active, RiteKind.CEREMONY);
		helper.assertTrue(active.getPhase() == CardinalRitePhase.CONSECRATION && active.hasEscrowedStaff()
				&& active.isStaffPlanting() && active.ringsGated() && active.getMatchedFloorId() != null
				&& active.hasCapturedOfferingItinerary() && active.getOfferingItinerary().size() == 1,
				"A ceremony starts consecrating, with the staff planting, rings gated and its offering captured");
		helper.assertTrue(!rite.caster().player.getInventory().contains(new ItemStack(ItemInit.living_staff.get())),
				"The staff is escrowed while planting");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(active.isStaffImpactReached(), "The staff must finish planting"))
				.thenExecuteAfter(5, () -> helper.assertTrue(active.getPhase() == CardinalRitePhase.CONSECRATION
						&& active.getPhaseTicks() > 0, "The planted ceremony advances its phase clock"))
				.thenExecute(() -> rite.end(helper))
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 1200, batch = "rite_kind_ceremony_complete")
	public static void ceremonyCompletesThroughItsFinale(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> sealCeremony(helper, rite.active()))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The sealed ceremony must end through the tick, in phase " + rite.active().getPhase()))
				.thenExecute(() -> {
					assertCompletedCeremony(helper, rite);
					rite.close();
				})
				.thenSucceed();
	}

	/**
	 * The tick raises a ceremony's world stage as its milestones land, and a caster logging in is sent their rite
	 * with that stage and their bloodline pool.
	 */
	@GameTest(template = ROOM, timeoutTicks = 1200, batch = "rite_kind_ceremony_view")
	public static void ceremonyStageReachesItsCasterOnLogin(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> sealCeremony(helper, rite.active()))
				.thenWaitUntil(() -> helper.assertTrue(rite.active().getEscalationStage() > 0,
						"The tick must raise the stage of a sealed ceremony"))
				.thenExecute(() -> {
					rite.caster().payloads.clear();
					HarbingerCardinalRiteEvents.onPlayerLogin(
							new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(rite.caster().player));
					var entry = rite.caster().sent(
							com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncActiveRites.class).stream()
							.flatMap(packet -> packet.entries().stream())
							.filter(candidate -> rite.uuid().equals(candidate.getOwner()))
							.findFirst().orElse(null);
					helper.assertTrue(entry != null, "The login snapshot must carry the caster's rite");
					helper.assertTrue(entry.getEscalation() == rite.active().getEscalationStage()
							&& entry.getEscalationTotal() == rite.active().getEscalationTotal()
							&& entry.getPhase().equals(rite.active().getPhase().name()),
							"with its stage and phase: " + entry.getEscalation() + "/" + entry.getEscalationTotal());
				})
				.thenExecute(() -> rite.end(helper))
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 300, batch = "rite_kind_ceremony_broken")
	public static void ceremonyWhoseStructureBreaksLetsGo(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					BlockPos pillar = findAbove(helper.getLevel(), rite.focus(), BlockInit.hematic_iron_pillar.get());
					helper.getLevel().setBlock(pillar, Blocks.AIR.defaultBlockState(), 3);
					rite.caster().chat.clear();
				})
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A broken ceremony ends"))
				.thenExecute(() -> {
					helper.assertTrue(rite.caster().said().contains("The rite's structure was disturbed. The boundary lets go of you."),
							"A safe-retry ceremony lets go gently: " + rite.caster().said());
					helper.assertTrue(rite.active().isEnded() && !rite.active().hasEscrowedStaff(), "Ended, staff released");
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"The staff comes back to a living caster");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_ceremony_cancel")
	public static void ceremonyDrawnBackIntoTheStaffIsCancelled(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		boolean[] channel = {false};
		helper.onEachTick(() -> {
			if (channel[0] && rite.saved().hasActiveRite(rite.uuid())) {
				rite.active().requestCancellation(helper.getLevel().getGameTime() + 1);
			}
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> channel[0] = true)
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A recalled ceremony ends"))
				.thenExecute(() -> {
					// The "hold the absorption steady" prompt waits for a daemon, which a fresh ceremony has not called yet.
					helper.assertTrue(rite.caster().said().contains("The daemon folds into the Living Staff"),
							"Recall is announced and resolved: " + rite.caster().said());
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"A recalled rite returns the staff");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 300, batch = "rite_kind_ceremony_leash")
	public static void ceremonyBindsACasterWhoLeavesTheCircle(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		double[] before = new double[1];
		int[] phaseTicks = new int[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					ServerPlayer player = rite.caster().player;
					player.setPos(Vec3.atCenterOf(rite.focus()).add(40.0D, 1.0D, 0.0D));
					player.setHealth(player.getMaxHealth());
					before[0] = HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					phaseTicks[0] = rite.active().getPhaseTicks();
					rite.caster().chat.clear();
				})
				.thenExecuteAfter(4, () -> {
					ServerPlayer player = rite.caster().player;
					double drawn = before[0] - HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					// 25 mL a tick for each of the four ticks, plus whatever the boundary wounds bleed.
					helper.assertTrue(drawn >= 100.0D, "Outside the leash the rite draws 25 mL a tick, drew " + drawn);
					helper.assertTrue(player.getHealth() < player.getMaxHealth(), "and wounds the caster");
					helper.assertTrue(rite.caster().said().contains("The rite binds you! Return to the circle!"),
							"and says so: " + rite.caster().said());
					helper.assertTrue(rite.active().getPhaseTicks() == phaseTicks[0],
							"The rite does not advance while its caster is outside");
					player.setPos(Vec3.atCenterOf(rite.focus()).add(0.0D, 1.0D, 0.0D));
				})
				.thenExecuteAfter(3, () -> helper.assertTrue(rite.active().getPhaseTicks() > phaseTicks[0],
						"Back inside, the rite advances again"))
				.thenExecute(() -> rite.end(helper))
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 300, batch = "rite_kind_ceremony_abandoned")
	public static void ceremonyGuttersOutAfterItsCasterStaysAway(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					rite.caster().offline();
					rite.active().setDisconnectTicks(CardinalRiteCeremonyRules.DISCONNECT_GRACE_TICKS - 5);
				})
				.thenExecuteAfter(2, () -> helper.assertTrue(rite.saved().hasActiveRite(rite.uuid())
						&& rite.active().getDisconnectTicks() > CardinalRiteCeremonyRules.DISCONNECT_GRACE_TICKS - 5,
						"An absent caster's rite counts its grace"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"Past the grace the rite gutters out"))
				.thenExecute(() -> {
					ServerPlayer player = rite.caster().player;
					helper.assertTrue(player.getInventory().countItem(ItemInit.living_staff.get()) == 0,
							"An absent caster's staff goes to the recovery queue, not their inventory");
					CardinalRiteSavedData.get(helper.getLevel().getServer().overworld()).deliverRecovery(player);
					helper.assertTrue(player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"and comes back through recovery");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 300, batch = "rite_kind_ceremony_collapse")
	public static void ceremonyAtFullInstabilityCollapsesIntoBacklash(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					rite.caster().player.setHealth(rite.caster().player.getMaxHealth());
					rite.active().addInstability(CardinalRiteCeremonyRules.COLLAPSE_INSTABILITY);
				})
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A collapsed rite ends"))
				.thenExecute(() -> {
					helper.assertTrue(rite.caster().said().contains("The cardinal boundary collapses into backlash."),
							"Collapse backlash is announced: " + rite.caster().said());
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"A collapsed rite returns the staff");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_ceremony_death")
	public static void ceremonyEndsWithItsCastersDeath(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					ServerPlayer player = rite.caster().player;
					HarbingerCardinalRiteEvents.onPlayerDeath(new LivingDeathEvent(player, player.damageSources().magic()));
					helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()) && rite.active().isEnded(),
							"Death ends the rite at once");
					helper.assertTrue(rite.caster().said().contains("The rite has been broken by your death..."),
							"and says so: " + rite.caster().said());
					helper.assertTrue(player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"The staff returns to the inventory about to drop");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_ceremony_retired")
	public static void ceremonyWhoseRecipeIsRetiredDissolves(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 2);
		BlockPos center = helper.absolutePos(FOCUS);
		caster.player.setPos(Vec3.atCenterOf(center).add(0.0D, 1.0D, 0.0D));
		ActiveCardinalRite rite = ActiveCardinalRite.interactive(caster.player.getUUID(), center, RETIRED, 1200, 3, 2,
				false, 0, 4);
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		saved.startRite(rite);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!saved.hasActiveRite(caster.player.getUUID()), "A retired rite ends"))
				.thenExecute(() -> {
					helper.assertTrue(caster.said().contains("The rite dissolves harmlessly because its pattern is no longer known."),
							"Retirement is announced: " + caster.said());
					caster.close();
				})
				.thenSucceed();
	}

	/** A rite whose recipe left the datapack (not a named retired rite) dissolves and gives its staff back. */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_ceremony_retired")
	public static void ceremonyWhoseRecipeIsGoneReturnsItsStaff(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 2);
		BlockPos center = helper.absolutePos(FOCUS);
		caster.player.setPos(Vec3.atCenterOf(center).add(0.0D, 1.0D, 0.0D));
		ActiveCardinalRite rite = ActiveCardinalRite.interactive(caster.player.getUUID(), center,
				Hemomancy.rloc("cardinal_rite/withdrawn_by_a_datapack"), 1200, 3, 2, false, 0, 4);
		rite.setEscrowedStaff(new ItemStack(ItemInit.living_staff.get()), helper.getLevel().registryAccess());
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		saved.startRite(rite);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!saved.hasActiveRite(caster.player.getUUID()), "A recipeless rite ends"))
				.thenExecute(() -> {
					helper.assertTrue(caster.said().contains("The rite dissolves harmlessly because its pattern is no longer known."),
							"Retirement is announced: " + caster.said());
					helper.assertTrue(caster.player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"The retired rite's staff comes back");
					caster.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 1200, batch = "rite_kind_ceremony_reload")
	public static void ceremonySavedAndLoadedMidRiteResumesAndCompletes(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		ActiveCardinalRite[] resumed = new ActiveCardinalRite[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					rite.active().fillAnchor(0, 100);
					rite.active().fillAnchor(1, 100);
					resumed[0] = restart(helper, rite.active());
					helper.assertTrue(resumed[0].getPhase() == CardinalRitePhase.CONSECRATION
							&& resumed[0].hasEscrowedStaff() && resumed[0].getAnchorBloodMl()[1] > 0,
							"The reloaded ceremony keeps its phase, staff and anchor blood");
				})
				.thenExecuteAfter(3, () -> helper.assertTrue(rite.saved().getRite(rite.uuid()) == resumed[0]
						&& !rite.active().isEnded(), "The reloaded copy ticks in place of the original"))
				.thenExecute(() -> sealCeremony(helper, resumed[0]))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The reloaded ceremony must still end, in phase " + resumed[0].getPhase()))
				.thenExecute(() -> {
					assertCompletedCeremony(helper, new Rite(rite.caster(), rite.focus(), resumed[0], rite.saved()));
					rite.close();
				})
				.thenSucceed();
	}

	// ---- Unstained countdown ------------------------------------------------------------------------------------

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_countdown")
	public static void countdownTicksDownThenMeetsItsFinalGate(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 1);
		ActiveCardinalRite rite = countdown(helper, caster, 30);
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		assertKind(helper, rite, RiteKind.UNSTAINED);
		helper.startSequence()
				.thenExecuteAfter(5, () -> helper.assertTrue(rite.getPhase() == CardinalRitePhase.COUNTDOWN
						&& rite.getRemainingTicks() < 30 && rite.getRemainingTicks() > 0, "A countdown ticks down"))
				.thenWaitUntil(() -> helper.assertTrue(!saved.hasActiveRite(caster.player.getUUID()), "The countdown ends"))
				.thenExecute(() -> {
					helper.assertTrue(rite.getRemainingTicks() == 0, "It ran to zero");
					helper.assertTrue(caster.said().contains("The rite falls silent. It requires"),
							"An unqualified Unstained caster is refused at the end: " + caster.said());
					caster.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_countdown")
	public static void countdownWaitsHarmlesslyOutsideTheCircle(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 1);
		ActiveCardinalRite rite = countdown(helper, caster, 30);
		ServerPlayer player = caster.player;
		player.setPos(Vec3.atCenterOf(rite.getCenterPos()).add(40.0D, 1.0D, 0.0D));
		double blood = HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					helper.assertTrue(rite.getRemainingTicks() == 30, "The countdown waits for its caster");
					helper.assertTrue(HemoCapabilityAccess.getBloodVolume(player).getBloodVolume() == blood
							&& player.getHealth() == player.getMaxHealth(), "An Unstained caster is not bound in blood");
					helper.assertTrue(caster.said().contains("The stillness breaks. Return to the circle."),
							"but is told to return: " + caster.said());
					CardinalRiteSavedData.get(helper.getLevel()).removeRite(player.getUUID());
					caster.close();
				})
				.thenSucceed();
	}

	/**
	 * A caster's own running rite claims their plain Projection over its ground: blood that misses an anchor or the
	 * daemon and strikes a floor block neither infuses it (an infusion lifts the block, which broke the rite: the
	 * playthrough's d5MasonChainWithVascularMending) nor stains it. Once the rite is gone the same aim infuses.
	 */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_projection_ground")
	public static void projectionDoesNotInfuseTheCastersOwnRiteGround(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 5);
		ActiveCardinalRite rite = countdown(helper, caster, 2000);
		ServerPlayer player = caster.player;
		ServerLevel level = helper.getLevel();
		BlockPos floor = rite.getCenterPos().offset(2, 0, 2);
		level.setBlock(floor, Blocks.STONE_BRICKS.defaultBlockState(), 3);
		player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
				new Vec3(floor.getX() + 0.5D, floor.getY() + 1.0D, floor.getZ() + 0.5D));
		var blood = HemoCapabilityAccess.getBloodVolume(player);
		double before = blood.getBloodVolume();
		for (int tick = 0; tick < 20; tick++) {
			com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem.projectFromEntity(level, player,
					10.0D, 10.0D);
		}
		helper.assertTrue(blood.getBloodVolume() == before, "the rite's ground takes no blood; spent "
				+ (before - blood.getBloodVolume()));
		helper.assertTrue(level.getBlockState(floor).is(Blocks.STONE_BRICKS), "the rite's floor block stands");
		helper.assertTrue(level.getBlockState(floor.above()).isAir(), "and is not stained");

		CardinalRiteSavedData.get(level).removeRite(player.getUUID());
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem.projectFromEntity(level, player,
				10.0D, 10.0D);
		helper.assertTrue(blood.getBloodVolume() < before, "without a rite the same aim feeds an infusion");
		caster.close();
		helper.succeed();
	}

	/**
	 * CN-2: a running rite's ground refuses every player's plain Projection, not only its caster's. Another player's
	 * blood neither infuses nor stains a floor block there; the same aim outside the rite's cube still infuses.
	 */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_projection_ground")
	public static void projectionDoesNotInfuseAnotherPlayersRiteGround(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 5);
		ActiveCardinalRite rite = countdown(helper, caster, 2000);
		CapturedPlayer bystander = caster(helper, 5);
		ServerPlayer player = bystander.player;
		ServerLevel level = helper.getLevel();
		BlockPos floor = rite.getCenterPos().offset(2, 0, 2);
		level.setBlock(floor, Blocks.STONE_BRICKS.defaultBlockState(), 3);
		player.setPos(Vec3.atCenterOf(rite.getCenterPos()).add(-1.0D, 1.0D, -1.0D));
		aimAt(player, floor);
		var blood = HemoCapabilityAccess.getBloodVolume(player);
		double before = blood.getBloodVolume();
		for (int tick = 0; tick < 20; tick++) {
			com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem.projectFromEntity(level, player,
					10.0D, 10.0D);
		}
		helper.assertTrue(blood.getBloodVolume() == before, "another player's rite ground takes no blood; spent "
				+ (before - blood.getBloodVolume()));
		helper.assertTrue(level.getBlockState(floor).is(Blocks.STONE_BRICKS), "the rite's floor block stands");
		helper.assertTrue(level.getBlockState(floor.above()).isAir(), "and is not stained");

		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, rite.getRecipeId());
		int reach = (int) Math.ceil(Math.max(
				com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteBoundaryLeashRules.ritualRadius(rite.getRiteSize()),
				com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteFootprintResolver.radius(rite, recipe)));
		BlockPos outside = rite.getCenterPos().offset(reach + 2, 0, 0);
		level.setBlock(outside, Blocks.STONE_BRICKS.defaultBlockState(), 3);
		player.setPos(Vec3.atCenterOf(outside).add(-2.0D, 1.0D, 0.0D));
		aimAt(player, outside);
		com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem.projectFromEntity(level, player,
				10.0D, 10.0D);
		helper.assertTrue(blood.getBloodVolume() < before, "outside the rite's ground the same aim feeds an infusion");
		CardinalRiteSavedData.get(level).removeRite(caster.player.getUUID());
		bystander.close();
		caster.close();
		helper.succeed();
	}

	/** F-11: a pending Blood Structure craft counts down once per server tick, however many levels tick. */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_pending_craft")
	public static void pendingCraftCountsDownOncePerServerTick(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos at = helper.absolutePos(FOCUS);
		clear(level, at);
		level.setBlock(at, Blocks.STONE_BRICKS.defaultBlockState(), 3);
		var pattern = net.minecraft.world.level.block.state.pattern.BlockPatternBuilder.start().aisle("S")
				.where('S', net.minecraft.world.level.block.state.pattern.BlockInWorld.hasState(
						state -> state.is(Blocks.STONE_BRICKS)))
				.build();
		var match = pattern.find(level, at);
		helper.assertTrue(match != null, "the one-block pattern must match");
		CapturedPlayer crafter = CapturedPlayer.create(helper);
		com.vincenthuto.hemomancy.common.event.PendingBloodCraftManager.schedule(
				new com.vincenthuto.hemomancy.common.event.PendingBloodCraftManager.PendingCraft(level, match, 1, 1, 1, at,
						new ItemStack(Items.STONE_BRICKS), 20, crafter.player));
		helper.startSequence()
				.thenExecuteAfter(12, () -> helper.assertTrue(level.getBlockState(at).is(Blocks.STONE_BRICKS),
						"a 20 tick craft is still closing after 12 server ticks"))
				.thenExecuteAfter(13, () -> {
					helper.assertTrue(level.getBlockState(at).isAir(), "and has closed by tick 25");
					crafter.close();
				})
				.thenSucceed();
	}

	/**
	 * PT-32: a caster below the Degree of the rite their floor names is told the Degree it needs, not that no rite
	 * matches.
	 */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_degree_line")
	public static void aCasterBelowTheFloorsRiteIsToldItsDegree(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos focus = helper.absolutePos(FOCUS);
		CapturedPlayer caster = caster(helper, 4);
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, DEGREE_FIVE);
		helper.assertTrue(recipe != null && recipe.getRequiredDegree() == 5, DEGREE_FIVE + " must load as a D5 rite");
		clear(level, focus);
		helper.assertTrue(PlaceStructurePacket.placeLayeredCardinalRite(level, focus, recipe, caster.player) > 0,
				DEGREE_FIVE + " floor must place");
		ServerPlayer player = caster.player;
		player.setPos(Vec3.atCenterOf(focus).add(0.0D, 1.0D, 0.0D));
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.living_staff.get()));
		caster.chat.clear();
		var start = CardinalRiteActivation.tryStart(player, focus, CardinalRiteActivationRules.Trigger.LIVING_STAFF_BLOCK_USE);
		helper.assertTrue(start != CardinalRiteActivationRules.ActivationAttempt.STARTED
				&& CardinalRiteSavedData.get(level).getRite(player.getUUID()) == null, "a D4 caster starts no D5 rite");
		helper.assertTrue(caster.said().contains("This rite requires"), "the D4 caster is told the Degree: " + caster.said());
		helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get()), "and keeps the Staff");
		caster.close();
		helper.succeed();
	}

	/**
	 * PT-88: an anchor that is both dry and damaged by instability takes Projection as fill first; its repair waits
	 * until it is full.
	 */
	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_ceremony_fill_first")
	public static void aDryDamagedAnchorTakesProjectionAsFillFirst(GameTestHelper helper) {
		Rite rite = startCeremony(helper);
		ActiveCardinalRite active = rite.active();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(active.isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					active.addInstability(30);
					int anchor = -1;
					for (int index = 0; index < active.getAnchorBloodMl().length && anchor < 0; index++) {
						if (active.isInstabilityDamagedAnchor(index) && active.bloodNeededForAnchor(index) > 0) anchor = index;
					}
					helper.assertTrue(anchor >= 0, "instability must damage a dry anchor");
					CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(helper.getLevel(), active.getRecipeId());
					ServerPlayer player = rite.caster().player;
					player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
							com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteTargetGeometry.anchorAimPoint(
									active.getCenterPos(), recipe.getCeremony().anchors().get(anchor).offset()));
					int fillNeeded = active.bloodNeededForAnchor(anchor);
					int repairNeeded = active.instabilityRepairBloodNeeded(anchor);
					var paid = com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteInteractionHandler.tryProject(
							helper.getLevel(), player, 50.0D);
					helper.assertTrue(paid.handled() && paid.bloodSpent() > 0, "the anchor takes the Projection");
					helper.assertTrue(active.bloodNeededForAnchor(anchor) < fillNeeded,
							"the blood fills the dry anchor: needed " + fillNeeded + ", now " + active.bloodNeededForAnchor(anchor));
					helper.assertTrue(active.instabilityRepairBloodNeeded(anchor) == repairNeeded,
							"and its repair waits: needed " + repairNeeded + ", now " + active.instabilityRepairBloodNeeded(anchor));
					rite.end(helper);
				})
				.thenSucceed();
	}

	/** FX-12: every Harbinger rite on the Rites &amp; Crafts map shows its own icon item. */
	@GameTest(template = ROOM, timeoutTicks = 20, batch = "rite_kind_map_icons")
	public static void noTwoRitesShareAMapIcon(GameTestHelper helper) {
		java.util.Map<net.minecraft.world.item.Item, String> owners = new java.util.HashMap<>();
		for (String path : new java.util.TreeSet<>(HarbingerRecipeMapDefinitions.ritePaths())) {
			ItemStack icon = HarbingerRecipeMapDefinitions.riteIcon(path, ItemStack.EMPTY);
			helper.assertTrue(!icon.isEmpty(), path + " has no map icon");
			String other = owners.putIfAbsent(icon.getItem(), path);
			helper.assertTrue(other == null, path + " shares its map icon with " + other);
		}
		helper.succeed();
	}

	/** Every completion effect a recipe names is registered, and every registered effect is named by one rite. */
	@GameTest(template = ROOM, timeoutTicks = 20, batch = "rite_kind_map_icons")
	public static void everyNamedCompletionEffectRuns(GameTestHelper helper) {
		java.util.Set<net.minecraft.resources.ResourceLocation> named = new java.util.HashSet<>();
		for (CardinalRiteRecipe recipe : CardinalRiteRecipe.getAllRecipes(helper.getLevel())) {
			net.minecraft.resources.ResourceLocation effect = recipe.getCompletionEffect();
			if (effect == null) continue;
			helper.assertTrue(com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteCompletionEffects.ids()
					.contains(effect), recipe.getId() + " names the unregistered completion effect " + effect);
			helper.assertTrue(named.add(effect), effect + " is named by more than one rite");
		}
		helper.assertTrue(named.equals(com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteCompletionEffects.ids()),
				"registered effects no rite names: " + new java.util.TreeSet<>(
						com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteCompletionEffects.ids()).stream()
						.filter(id -> !named.contains(id)).toList());
		helper.succeed();
	}

	private static void aimAt(ServerPlayer player, BlockPos block) {
		player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
				new Vec3(block.getX() + 0.5D, block.getY() + 1.0D, block.getZ() + 0.5D));
	}

	@GameTest(template = ROOM, timeoutTicks = 300, batch = "rite_kind_countdown")
	public static void countdownOutlastsAnAbsentCaster(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 1);
		ActiveCardinalRite rite = countdown(helper, caster, 30);
		caster.offline();
		helper.startSequence()
				.thenExecuteAfter(CardinalRiteCeremonyRules.DISCONNECT_GRACE_TICKS + 10, () -> {
					helper.assertTrue(CardinalRiteSavedData.get(helper.getLevel()).getRite(caster.player.getUUID()) == rite
							&& rite.getRemainingTicks() == 30 && rite.getDisconnectTicks() == 0,
							"A countdown neither ticks nor gutters out while its caster is away");
					CardinalRiteSavedData.get(helper.getLevel()).removeRite(caster.player.getUUID());
					caster.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_countdown_reload")
	public static void countdownSavedAndLoadedMidRiteKeepsItsCount(GameTestHelper helper) {
		CapturedPlayer caster = caster(helper, 1);
		ActiveCardinalRite rite = countdown(helper, caster, 30);
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		ActiveCardinalRite[] resumed = new ActiveCardinalRite[1];
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					int remaining = rite.getRemainingTicks();
					resumed[0] = restart(helper, rite);
					helper.assertTrue(resumed[0].getPhase() == CardinalRitePhase.COUNTDOWN
							&& resumed[0].getRemainingTicks() == remaining, "The count survives the restart");
				})
				.thenWaitUntil(() -> helper.assertTrue(!saved.hasActiveRite(caster.player.getUUID()), "and runs out"))
				.thenExecute(() -> {
					helper.assertTrue(resumed[0].getRemainingTicks() == 0 && caster.said().contains("The rite falls silent."),
							"The reloaded countdown ends the same way: " + caster.said());
					caster.close();
				})
				.thenSucceed();
	}

	// ---- Working craft ------------------------------------------------------------------------------------------

	@GameTest(template = ROOM, timeoutTicks = 1600, batch = "rite_kind_craft_complete")
	public static void craftStartsFeedingAndCompletesWhenFed(GameTestHelper helper) {
		Rite rite = startCraft(helper);
		ActiveCardinalRite active = rite.active();
		assertKind(helper, active, RiteKind.WORKING_CRAFT);
		helper.assertTrue(active.isWorkingCraft() && active.getPhase() == CardinalRitePhase.SUBJECT_FEEDING
				&& RiteOfferingEscrow.isEscrowed(active.craft().tag()), "A craft starts feeding its subject with escrow held");
		helper.assertTrue(!active.ringsGated() && active.getAnchorBloodMl().length == 0,
				"A craft has no anchors, so no rings to gate");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(active.isStaffImpactReached(), "planted"))
				.thenExecute(() -> helper.assertTrue(active.feedSubject(active.subjectFeedNeeded())
						&& active.getPhase() != CardinalRitePhase.SUBJECT_FEEDING, "A fed subject seals the craft"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The sealed craft must end through the tick, in phase " + active.getPhase()))
				.thenExecute(() -> {
					helper.assertTrue(active.isComplete() && RiteOfferingEscrow.isConsumed(active.craft().tag()),
							"The craft completes and spends its escrow");
					helper.assertTrue(itemsNear(helper.getLevel(), rite.focus(), BlockInit.somatic_loom.get().asItem()) == 1,
							"Exactly one Somatic Loom condenses");
					CardinalRiteSavedData.get(helper.getLevel().getServer().overworld()).deliverRecovery(rite.caster().player);
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"The staff comes back");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_craft_focus")
	public static void craftWhoseFocusIsRemovedBreaksAndReturnsItsEscrow(GameTestHelper helper) {
		Rite rite = startCraft(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> helper.getLevel().setBlock(rite.focus(), Blocks.AIR.defaultBlockState(), 3))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A focusless craft ends"))
				.thenExecute(() -> {
					assertCraftEscrowReturned(helper, rite);
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_craft_subject")
	public static void craftWhoseSubjectBreaksFailsAndReturnsItsEscrow(GameTestHelper helper) {
		Rite rite = startCraft(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					BlockPos cell = com.vincenthuto.hemomancy.common.rite.harbinger.WorkingCraftRites
							.subjectPositions(rite.active()).getFirst();
					helper.getLevel().setBlock(cell, Blocks.AIR.defaultBlockState(), 3);
					rite.caster().chat.clear();
				})
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A broken craft ends"))
				.thenExecute(() -> {
					assertCraftEscrowReturned(helper, rite);
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_craft_absent")
	public static void craftWaitsForAnAbsentCaster(GameTestHelper helper) {
		Rite rite = startCraft(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> rite.caster().offline())
				.thenExecuteAfter(CardinalRiteCeremonyRules.DISCONNECT_GRACE_TICKS + 10, () -> {
					helper.assertTrue(rite.saved().getRite(rite.uuid()) == rite.active() && rite.active().getDisconnectTicks() == 0,
							"A craft waits for its caster instead of guttering out");
					rite.caster().online();
					rite.end(helper);
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 1600, batch = "rite_kind_craft_reload")
	public static void craftSavedAndLoadedMidRiteStillCompletesOnce(GameTestHelper helper) {
		Rite rite = startCraft(helper);
		ActiveCardinalRite[] resumed = new ActiveCardinalRite[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					rite.active().feedSubject(rite.active().subjectFeedNeeded() / 2);
					resumed[0] = restart(helper, rite.active());
					helper.assertTrue(resumed[0].isWorkingCraft() && resumed[0].subjectFill() > 0.0F
							&& RiteOfferingEscrow.isEscrowed(resumed[0].craft().tag()), "The reloaded craft keeps its feed and escrow");
					resumed[0].feedSubject(resumed[0].subjectFeedNeeded());
				})
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "The reloaded craft ends"))
				.thenExecute(() -> {
					helper.assertTrue(resumed[0].isComplete() && RiteOfferingEscrow.isConsumed(resumed[0].craft().tag()),
							"The reloaded craft completes");
					helper.assertTrue(itemsNear(helper.getLevel(), rite.focus(), BlockInit.somatic_loom.get().asItem()) == 1,
							"Exactly one Somatic Loom condenses");
					rite.close();
				})
				.thenSucceed();
	}

	// ---- Station upgrade ----------------------------------------------------------------------------------------

	@GameTest(template = ROOM, timeoutTicks = 3000, batch = "rite_kind_station_complete")
	public static void stationUpgradeStartsAndCompletesThroughTheTick(GameTestHelper helper) {
		Rite rite = startStation(helper);
		StationUpgradeTier tier = stationTier();
		ActiveCardinalRite active = rite.active();
		assertKind(helper, active, RiteKind.STATION_UPGRADE);
		helper.assertTrue(active.getRecipeId().equals(tier.rite()) && active.getPhase() == CardinalRitePhase.CONSECRATION
				&& StationUpgradeRites.station(helper.getLevel(), active).isRiteLocked() && active.ringsGated(),
				"A station upgrade starts consecrating with its station locked and its rings gated");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(active.isStaffImpactReached(), "planted"))
				.thenExecute(() -> sealStation(helper, active, tier))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The fed upgrade must end through the tick, in phase " + active.getPhase()))
				.thenExecute(() -> {
					var station = StationUpgradeRites.station(helper.getLevel(), active);
					helper.assertTrue(active.isComplete() && station.upgradeTier() == tier.tier() && !station.isRiteLocked()
							&& RiteOfferingEscrow.CONSUMED.equals(active.upgrade().tag().getString("EscrowState")),
							"The station upgrades and spends its escrow");
					CardinalRiteSavedData.get(helper.getLevel().getServer().overworld()).deliverRecovery(rite.caster().player);
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"The staff comes back");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_station_broken")
	public static void stationUpgradeWhoseStationGoesBreaksAndReturnsItsEscrow(GameTestHelper helper) {
		Rite rite = startStation(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> helper.getLevel().removeBlock(StationUpgradeRites.seat(rite.active()), false))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A stationless upgrade ends"))
				.thenExecute(() -> {
					helper.assertTrue(RiteOfferingEscrow.RETURNED.equals(rite.active().upgrade().tag().getString("EscrowState")),
							"Its escrow goes home");
					helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
							"and the staff to a living caster");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_station_absent")
	public static void stationUpgradeWaitsForAnAbsentCaster(GameTestHelper helper) {
		Rite rite = startStation(helper);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> rite.caster().offline())
				.thenExecuteAfter(CardinalRiteCeremonyRules.DISCONNECT_GRACE_TICKS + 10, () -> {
					helper.assertTrue(rite.saved().getRite(rite.uuid()) == rite.active() && rite.active().getDisconnectTicks() == 0,
							"A station upgrade waits for its caster instead of guttering out");
					rite.caster().online();
					rite.end(helper);
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 3000, batch = "rite_kind_station_reload")
	public static void stationUpgradeSavedAndLoadedMidProjectionCompletes(GameTestHelper helper) {
		Rite rite = startStation(helper);
		StationUpgradeTier tier = stationTier();
		ActiveCardinalRite[] resumed = new ActiveCardinalRite[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(rite.active().isStaffImpactReached(), "planted"))
				.thenExecute(() -> {
					ActiveCardinalRite active = rite.active();
					for (int anchor = 0; anchor < active.getAnchorBloodMl().length; anchor++) active.fillAnchor(anchor, 50);
					helper.assertTrue(active.enterInscription() && active.sealAltar(false)
							&& active.fillUpgradeCircuit(0, tier.bloodPerCircuit() / 2), "projection begun");
					resumed[0] = restart(helper, active);
					helper.assertTrue(resumed[0].getPhase() == CardinalRitePhase.STATION_PROJECTION
							&& resumed[0].upgradeBloodNeeded() == active.upgradeBloodNeeded(),
							"The reloaded upgrade keeps its circuit progress");
					resumed[0].fillUpgradeCircuit(0, resumed[0].upgradeBloodNeeded());
					for (int circuit = 1; circuit < tier.circuits(); circuit++)
						resumed[0].fillUpgradeCircuit(circuit, tier.bloodPerCircuit());
					for (int anchor = 0; anchor < resumed[0].getAnchorBloodMl().length; anchor++)
						resumed[0].fillAnchor(anchor, resumed[0].bloodNeededForAnchor(anchor));
				})
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The reloaded upgrade must end, in phase " + resumed[0].getPhase()))
				.thenExecute(() -> {
					helper.assertTrue(resumed[0].isComplete()
							&& StationUpgradeRites.station(helper.getLevel(), resumed[0]).upgradeTier() == tier.tier(),
							"The reloaded upgrade completes");
					rite.close();
				})
				.thenSucceed();
	}

	// ---- Puppeteer trial ----------------------------------------------------------------------------------------

	@GameTest(template = ROOM, timeoutTicks = 200, batch = "rite_kind_trial_unready")
	public static void puppeteerTrialWithoutAReadyCrossbarCollapses(GameTestHelper helper) {
		Rite rite = trial(helper);
		assertKind(helper, rite.active(), RiteKind.PUPPETEER_TRIAL);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "An unready trial ends"))
				.thenExecute(() -> {
					helper.assertTrue(rite.active().getPhase() == CardinalRitePhase.COLLAPSED
							&& !rite.active().puppeteerTrial().isManifested(), "No puppet manifests; the trial collapses");
					helper.assertTrue(rite.caster().said().contains("The cardinal boundary collapses into backlash."),
							"with the ceremony's backlash: " + rite.caster().said());
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_trial_vanished")
	public static void puppeteerTrialWhosePuppetVanishesCollapses(GameTestHelper helper) {
		Rite rite = trial(helper);
		rite.active().beginPuppeteerTrial("sanguine_hound", UUID.randomUUID(), UUID.randomUUID());
		helper.startSequence()
				.thenExecuteAfter(3, () -> helper.assertTrue(rite.active().puppeteerTrial().missingTicks() > 0,
						"A missing puppet is counted"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A puppetless trial ends"))
				.thenExecute(() -> {
					helper.assertTrue(rite.active().getPhase() == CardinalRitePhase.COLLAPSED, "It collapses");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 600, batch = "rite_kind_trial_defeated")
	public static void puppeteerTrialDefeatedMeetsItsCrossbarCheck(GameTestHelper helper) {
		Rite rite = trial(helper);
		UUID puppet = UUID.randomUUID();
		rite.active().beginPuppeteerTrial("sanguine_hound", puppet, UUID.randomUUID());
		helper.assertTrue(rite.active().markPuppeteerTrialDefeated(puppet)
				&& rite.active().getPhase() == CardinalRitePhase.CULMINATION, "A defeated puppet moves the trial to culmination");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The defeated trial ends through the tick, in phase " + rite.active().getPhase()))
				.thenExecute(() -> {
					helper.assertTrue(rite.active().isComplete(), "It reached completion");
					helper.assertTrue(!HemoCapabilityAccess.getKnownSummons(rite.caster().player).getKnownSummonNames()
							.contains("sanguine_hound"), "A trial whose seated crossbar is not its own grants nothing");
					rite.close();
				})
				.thenSucceed();
	}

	// ---- Chamber ordeals (2026-11-17) ------------------------------------------------------------------------------

	private static final ResourceLocation HULK_TRIAL = Hemomancy.rloc("cardinal_rite/puppeteer_trial_gorebound_hulk");

	/** The Hulk's trial handed to its ordeal: the caster on the Strongman's stage with the true-self Hulk. */
	private static Rite ordeal(GameTestHelper helper) {
		ChamberFixtures.require(helper);
		Rite rite = trial(helper, HULK_TRIAL);
		// However the test ends, no ordeal is left running on the shared Chamber.
		com.vincenthuto.hemomancy.gametest.playthrough.PlaythroughCleanup.onEnd(helper, () -> {
			com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.end(rite.caster().player,
					com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealRules.Outcome.LEFT);
			com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.admission(rite.uuid());
			rite.close();
		});
		var professor = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealProfessor.STRONGMAN;
		var definition = com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonDefinitions
				.byName("gorebound_hulk").orElseThrow();
		var puppet = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.begin(rite.caster().player,
				helper.getLevel(), rite.active(), professor,
				(chamber, at) -> com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppeteerSummonFactory
						.createTrial(definition, chamber, rite.caster().player, at).filter(chamber::addFreshEntity));
		helper.assertTrue(puppet.isPresent(), "The ordeal begins: " + rite.caster().said() + " refusal="
				+ com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(rite.caster().player) + " chamber="
				+ helper.getLevel().getServer().getLevel(com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager.CHAMBER_OF_WILL)
				+ " in=" + rite.caster().player.level().dimension().location());
		rite.active().beginPuppeteerTrial("gorebound_hulk", puppet.get().getUUID(), UUID.randomUUID());
		helper.assertTrue(rite.caster().player.level().dimension()
				.equals(com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager.CHAMBER_OF_WILL),
				"The caster is drawn into the Strongman's Chamber");
		ChamberFixtures.arrived(rite.caster().player);
		helper.assertTrue(puppet.get() instanceof com.vincenthuto.hemomancy.common.entity.npc.circus.TrueSelf self
				&& self.isTrueSelf(), "The Hulk is its true self there");
		return rite;
	}

	private static boolean home(GameTestHelper helper, Rite rite) {
		return rite.caster().player.level() == helper.getLevel();
	}

	/** Where no Chamber can hold it, the Hulk's ordeal refuses to begin, with a line: there is no open-world fallback. */
	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_ordeal_refused")
	public static void ordealRefusedWithoutAChamber(GameTestHelper helper) {
		// The Hulk's rite still loads with the Strongman's blood as a strict component ingredient among its offerings.
		CardinalRiteRecipe hulk = CardinalRiteRecipe.getRiteByLocation(helper.getLevel(), HULK_TRIAL);
		helper.assertTrue(hulk != null && hulk.isPuppeteerTrial(), HULK_TRIAL + " must load with its blood key");
		CapturedPlayer caster = caster(helper, 4);
		helper.assertTrue(com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(caster.player) == null,
				"With the Chamber loaded the ordeal may begin");
		var refusal = ChamberFixtures.withoutChamber(helper.getLevel().getServer(),
				() -> com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(caster.player));
		helper.assertTrue(refusal != null && refusal.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
				&& t.getKey().equals("hemomancy.circus.ordeal.refused.no_stage"), "No Chamber, no ordeal: " + refusal);
		caster.close();
		helper.succeed();
	}

	/**
	 * The Hulk's trial with the key the Strongman really gives ({@code OrdealKey.vial}): a drawn vial of his blood does
	 * not fit, the key does and the activation reaches the trial's own gates, and the running trial survives a save
	 * and reload and completes, binding the Hulk to the seated Crossbar. The started trial is set aside and the running
	 * rite raised as {@link #trial} does, so the reload is proved without an ordeal in the Chamber.
	 */
	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_trial_key")
	public static void puppeteerTrialTakesItsKeyVialReloadsAndCompletes(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos focus = helper.absolutePos(FOCUS);
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, HULK_TRIAL);
		helper.assertTrue(recipe != null && recipe.isPuppeteerTrial(), HULK_TRIAL + " must load");
		CapturedPlayer caster = caster(helper, recipe.getRequiredDegree());
		ServerPlayer player = caster.player;
		clear(level, focus);
		helper.assertTrue(PlaceStructurePacket.placeLayeredCardinalRite(level, focus, recipe, player) > 0, "trial floor");
		com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity keyBrazier = null;
		for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-8, 0, -8), focus.offset(8, 5, 8))) {
			if (level.getBlockEntity(pos) instanceof com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity brazier
					&& brazier.getOfferingForMatching().is(ItemInit.bloody_vial.get())) keyBrazier = brazier;
		}
		helper.assertTrue(keyBrazier != null, "The trial floor holds a vial offering");
		var key = com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealKey.vial("circus_strongman");
		ItemStack drawn = new ItemStack(ItemInit.bloody_vial.get());
		CompoundTag drawnData = new CompoundTag();
		drawnData.putString("entity_type", "hemomancy:circus_strongman");
		drawn.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(drawnData));

		keyBrazier.extractOffering();
		keyBrazier.insertOffering(null, drawn);
		helper.assertTrue(CardinalRiteStationMatcher.find(level, focus, recipe).isEmpty(),
				"A vial of the Strongman's blood drawn any other way is no key");
		keyBrazier.extractOffering();
		keyBrazier.insertOffering(null, key);
		var station = CardinalRiteStationMatcher.find(level, focus, recipe).orElse(null);
		helper.assertTrue(station != null, "The Strongman's key fits the Hulk's brazier");

		// The player's own attuned Crossbar in the Focus, and the Strongman's lesson taken.
		var crossbarItem = new ItemStack(ItemInit.marionette_crossbar.get());
		helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.MarionetteCrossbarItem.bindCrossbar(crossbarItem, player),
				"The Crossbar attunes");
		UUID crossbar = com.vincenthuto.hemomancy.common.item.harbinger.tool.MarionetteCrossbarItem.ensureCrossbarId(crossbarItem);
		var focusEntity = (com.vincenthuto.hemomancy.common.tile.harbinger.functional.CardinalFocusBlockEntity) level.getBlockEntity(focus);
		focusEntity.extractMedium();
		helper.assertTrue(focusEntity.insertMedium(null, crossbarItem), "The Crossbar seats");
		com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusApprenticeshipProgress.state(player)
				.putBoolean("taught.gorebound_hulk", true);

		player.setPos(Vec3.atCenterOf(focus).add(0.0D, 1.0D, 0.0D));
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.living_staff.get()));
		caster.chat.clear();
		var start = CardinalRiteActivation.tryStart(player, focus, CardinalRiteActivationRules.Trigger.LIVING_STAFF_BLOCK_USE);
		String noMatch = net.minecraft.network.chat.Component.translatable(
				"message.hemomancy.cardinal_rite_activation.the_floor_answers_but_no_structure").getString();
		helper.assertTrue(!caster.said().contains(noMatch), "The key's floor answers the Hulk's trial: " + caster.said());
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(level);
		ChamberFixtures.require(helper);
		helper.assertTrue(start == CardinalRiteActivationRules.ActivationAttempt.STARTED, "The trial starts: " + caster.said());
		saved.removeRite(player.getUUID());

		ActiveCardinalRite raised = ActiveCardinalRite.puppeteerTrial(player.getUUID(), focus, HULK_TRIAL,
				recipe.getRiteType().getSize());
		raised.setMatchedFloor(station.floor().id(), station.floorMatch().getForwards(), station.floorMatch().getUp());
		saved.startRite(raised);
		UUID puppet = UUID.randomUUID();
		raised.beginPuppeteerTrial("gorebound_hulk", puppet, crossbar);
		Rite rite = new Rite(caster, focus, restart(helper, raised), saved);
		helper.assertTrue(rite.active().puppeteerTrial().isManifested()
				&& crossbar.equals(rite.active().puppeteerTrial().crossbarId()), "The reloaded trial keeps its puppet and Crossbar");
		helper.assertTrue(rite.active().markPuppeteerTrialDefeated(puppet), "The reloaded trial knows its puppet");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!saved.hasActiveRite(rite.uuid()),
						"The trial ends, in phase " + rite.active().getPhase()))
				.thenExecute(() -> {
					helper.assertTrue(rite.active().isComplete(), "The reloaded trial completes: " + caster.said());
					helper.assertTrue(HemoCapabilityAccess.getKnownSummons(player).getKnownSummonNames().contains("gorebound_hulk"),
							"The Hulk is bound to the player's Crossbar: " + caster.said());
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 600, batch = "rite_kind_ordeal_won")
	public static void wonOrdealCompletesTheRite(GameTestHelper helper) {
		Rite rite = ordeal(helper);
		var chamber = ChamberFixtures.require(helper);
		helper.assertTrue(com.vincenthuto.hemomancy.common.rite.harbinger.RiteKind.of(rite.active(), null) != null, "kind");
		helper.startSequence()
				// The stage's chunk loads its entities a few ticks after the caster arrives.
				.thenWaitUntil(() -> helper.assertTrue(chamber.getEntity(rite.active().puppeteerTrial().entityId()) != null,
						"The Hulk stands on the stage"))
				.thenExecute(() -> chamber.getEntity(rite.active().puppeteerTrial().entityId()).kill())
				.thenWaitUntil(() -> helper.assertTrue(home(helper, rite), "The caster comes home"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()),
						"The won ordeal's rite runs to its end, in phase " + rite.active().getPhase()))
				.thenExecute(() -> {
					helper.assertTrue(rite.active().isComplete(), "It reached completion");
					helper.assertTrue(rite.caster().said().contains("That's the craft"), "The Strongman's judgement: " + rite.caster().said());
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 600, batch = "rite_kind_ordeal_caught")
	public static void caughtBlowFailsTheRite(GameTestHelper helper) {
		Rite rite = ordeal(helper);
		var player = rite.caster().player;
		int carried = player.getInventory().countItem(net.minecraft.world.item.Items.ARROW);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW, 3));
					player.setHealth(2.0F);
					player.hurt(helper.getLevel().damageSources().magic(), 50.0F);
					helper.assertTrue(player.isAlive(), "The killing blow is caught");
				})
				.thenWaitUntil(() -> helper.assertTrue(home(helper, rite), "The caster is thrown out"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "The rite ends"))
				.thenExecute(() -> {
					helper.assertTrue(!rite.active().isComplete(), "A caught blow fails the rite");
					helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.ARROW) == carried + 3,
							"Nothing dropped: the real inventory comes home");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_ordeal_second")
	public static void secondOrdealRefused(GameTestHelper helper) {
		Rite rite = ordeal(helper);
		helper.assertTrue(com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.refusal(rite.caster().player) != null,
				"A second ordeal is refused while one runs");
		com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealDirector.end(rite.caster().player,
				com.vincenthuto.hemomancy.common.encounter.ordeal.OrdealRules.Outcome.LEFT);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "A left ordeal ends its rite"))
				.thenExecute(() -> {
					helper.assertTrue(!rite.active().isComplete() && home(helper, rite), "Failed, and the caster is home");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 400, batch = "rite_kind_ordeal_floor")
	public static void brokenFocusPullsBack(GameTestHelper helper) {
		Rite rite = ordeal(helper);
		helper.startSequence()
				.thenExecuteAfter(5, () -> helper.getLevel().removeBlock(rite.focus(), false))
				.thenWaitUntil(() -> helper.assertTrue(home(helper, rite), "A broken Focus pulls the caster back"))
				.thenWaitUntil(() -> helper.assertTrue(!rite.saved().hasActiveRite(rite.uuid()), "and ends the rite"))
				.thenExecute(() -> {
					helper.assertTrue(!rite.active().isComplete(), "It failed");
					rite.close();
				})
				.thenSucceed();
	}

	@GameTest(template = ROOM, timeoutTicks = 100, batch = "rite_kind_trial_reload")
	public static void puppeteerTrialSavedAndLoadedKeepsItsPuppet(GameTestHelper helper) {
		Rite rite = trial(helper);
		UUID puppet = UUID.randomUUID();
		UUID crossbar = UUID.randomUUID();
		rite.active().beginPuppeteerTrial("sanguine_hound", puppet, crossbar);
		rite.active().puppeteerTrial().updateHealth(5.0F, 20.0F);
		ActiveCardinalRite resumed = restart(helper, rite.active());
		helper.assertTrue(resumed.puppeteerTrial().isManifested() && puppet.equals(resumed.puppeteerTrial().entityId())
				&& crossbar.equals(resumed.puppeteerTrial().crossbarId())
				&& "sanguine_hound".equals(resumed.puppeteerTrial().summonName())
				&& resumed.puppeteerTrial().progress() == 0.75F, "The trial's puppet survives the restart");
		rite.close();
		helper.succeed();
	}

	// ---- Succession ---------------------------------------------------------------------------------------------

	@GameTest(template = WIDE, timeoutTicks = 1600, batch = "rite_kind_succession_complete")
	public static void successionRunsItsCourseThroughTheTick(GameTestHelper helper) {
		Succession succession = succession(helper);
		assertKind(helper, succession.rite(), RiteKind.SUCCESSION);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!succession.saved().hasActiveRite(succession.uuid()),
						"The succession must end through the tick at " + succession.rite().succession().ticks()))
				.thenExecute(() -> {
					var context = succession.rite().succession().tag();
					helper.assertTrue(context.getBoolean("Resolved") && context.getInt("Ticks") == SuccessionRites.DURATION,
							"It runs its whole course and resolves");
					helper.assertTrue(succession.rite().getEscalationStage() > 0,
							"Its course raises the rite's world stage as it goes");
					helper.assertTrue(SuccessionSavedData.get(helper.getLevel()).residents.containsKey(context.getUUID("Identity")),
							"and creates its successor");
					succession.caster().close();
				})
				.thenSucceed();
	}

	@GameTest(template = WIDE, timeoutTicks = 300, batch = "rite_kind_succession_collapse")
	public static void successionWhoseBodyIsTakenCollapses(GameTestHelper helper) {
		Succession succession = succession(helper);
		helper.startSequence()
				.thenExecuteAfter(5, () -> {
					helper.assertTrue(succession.rite().succession().ticks() > 0, "The succession advances");
					helper.getLevel().setBlock(BlockPos.of(succession.rite().succession().tag().getLong("Body")),
							Blocks.AIR.defaultBlockState(), 3);
				})
				.thenWaitUntil(() -> helper.assertTrue(!succession.saved().hasActiveRite(succession.uuid()),
						"A succession without its body ends"))
				.thenExecute(() -> {
					helper.assertTrue(!succession.rite().succession().tag().getBoolean("Resolved") && !succession.rite().isComplete(),
							"without resolving");
					succession.caster().close();
				})
				.thenSucceed();
	}

	@GameTest(template = WIDE, timeoutTicks = 1600, batch = "rite_kind_succession_reload")
	public static void successionSavedAndLoadedMidRiteResolves(GameTestHelper helper) {
		Succession succession = succession(helper);
		ActiveCardinalRite[] resumed = new ActiveCardinalRite[1];
		helper.startSequence()
				.thenExecuteAfter(250, () -> {
					int ticks = succession.rite().succession().ticks();
					resumed[0] = restart(helper, succession.rite());
					helper.assertTrue(SuccessionRites.is(resumed[0]) && resumed[0].succession().ticks() == ticks
							&& resumed[0].succession().tag().getBoolean("BloodConsumed"), "The reloaded succession keeps its stage");
				})
				.thenWaitUntil(() -> helper.assertTrue(!succession.saved().hasActiveRite(succession.uuid()),
						"The reloaded succession ends at " + resumed[0].succession().ticks()))
				.thenExecute(() -> {
					helper.assertTrue(resumed[0].succession().tag().getBoolean("Resolved"), "and resolves");
					succession.caster().close();
				})
				.thenSucceed();
	}

	// ---- fixtures -----------------------------------------------------------------------------------------------

	private record Rite(CapturedPlayer caster, BlockPos focus, ActiveCardinalRite active, CardinalRiteSavedData saved) {
		UUID uuid() {
			return caster.player.getUUID();
		}

		/** Ends a rite the test left running, returning what it holds. */
		void end(GameTestHelper helper) {
			if (saved.hasActiveRite(uuid())) {
				com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteTermination.end(helper.getLevel(), caster.player,
						saved.getRite(uuid()), com.vincenthuto.hemomancy.common.rite.harbinger.CardinalRiteTermination.Outcome.CANCELLED);
				saved.removeRite(uuid());
			}
			close();
		}

		void close() {
			saved.removeRite(uuid());
			caster.close();
		}
	}

	private record Succession(CapturedPlayer caster, ActiveCardinalRite rite, CardinalRiteSavedData saved) {
		UUID uuid() {
			return caster.player.getUUID();
		}
	}

	private static void assertKind(GameTestHelper helper, ActiveCardinalRite rite, RiteKind expected) {
		RiteKind kind = RiteKind.of(rite, CardinalRiteRecipe.getRiteByLocation(helper.getLevel(), rite.getRecipeId()));
		helper.assertTrue(kind == expected, rite.getRecipeId() + " must run as " + expected + ", not " + kind);
	}

	private static CapturedPlayer caster(GameTestHelper helper, int degree) {
		CapturedPlayer caster = CapturedPlayer.create(helper).online();
		HemoCapabilityAccess.getInitiatoryDegree(caster.player).setDegreeNumber(degree);
		var blood = HemoCapabilityAccess.getBloodVolume(caster.player);
		blood.setActive(true);
		blood.setMaxBloodVolume(5000.0D);
		blood.setBloodVolume(5000.0D);
		// A captured player never ticks, so its spawn invulnerability would never wear off and hide rite damage.
		((com.vincenthuto.hemomancy.mixin.core.ServerPlayerSpawnGraceAccessor) caster.player)
				.hemomancy$setSpawnInvulnerableTime(0);
		return caster;
	}

	private static void clear(ServerLevel level, BlockPos focus) {
		for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-8, -1, -8), focus.offset(8, 5, 8))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		}
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(focus).inflate(9.0D))) item.discard();
	}

	/** Raises the recipe's floor at the room's focus and starts it with a Living Staff, as a player would. */
	private static Rite startLayered(GameTestHelper helper, ResourceLocation recipeId, int degree) {
		ServerLevel level = helper.getLevel();
		BlockPos focus = helper.absolutePos(FOCUS);
		CapturedPlayer caster = caster(helper, degree);
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, recipeId);
		helper.assertTrue(recipe != null, recipeId + " must load");
		clear(level, focus);
		helper.assertTrue(PlaceStructurePacket.placeLayeredCardinalRite(level, focus, recipe, caster.player) > 0,
				recipeId + " floor must place");
		return startAt(helper, caster, focus, recipeId);
	}

	private static Rite startAt(GameTestHelper helper, CapturedPlayer caster, BlockPos focus, ResourceLocation recipeId) {
		ServerPlayer player = caster.player;
		player.setPos(Vec3.atCenterOf(focus).add(0.0D, 1.0D, 0.0D));
		player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.living_staff.get()));
		caster.chat.clear();
		var start = CardinalRiteActivation.tryStart(player, focus,
				CardinalRiteActivationRules.Trigger.LIVING_STAFF_BLOCK_USE);
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		ActiveCardinalRite rite = saved.getRite(player.getUUID());
		helper.assertTrue(start == CardinalRiteActivationRules.ActivationAttempt.STARTED && rite != null
				&& rite.getRecipeId().equals(recipeId), recipeId + " must start, got " + start + ": " + caster.said());
		return new Rite(caster, focus, rite, saved);
	}

	private static Rite startCeremony(GameTestHelper helper) {
		return startLayered(helper, CEREMONY, 2);
	}

	/** Feeds every anchor and seals the altar, so the ceremony runs its finale on its own. */
	private static void sealCeremony(GameTestHelper helper, ActiveCardinalRite rite) {
		for (int anchor = 0; anchor < rite.getAnchorBloodMl().length; anchor++) {
			rite.fillAnchor(anchor, rite.bloodNeededForAnchor(anchor));
		}
		helper.assertTrue(rite.enterInscription() && rite.sealAltar(false), "The fed ceremony must seal");
	}

	private static void assertCompletedCeremony(GameTestHelper helper, Rite rite) {
		helper.assertTrue(rite.active().isComplete() && rite.active().isEnded(), "The ceremony completed");
		helper.assertTrue(rite.caster().said().contains("is complete!"),
				"The completion is announced: " + rite.caster().said());
		helper.assertTrue(rite.caster().player.getInventory().countItem(ItemInit.living_staff.get()) == 1,
				"The staff comes back");
	}

	private static ActiveCardinalRite countdown(GameTestHelper helper, CapturedPlayer caster, int ticks) {
		BlockPos center = helper.absolutePos(FOCUS);
		clear(helper.getLevel(), center);
		// Still Waters: calcite in a cross, cleansed stone at the corners, one layer.
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				helper.getLevel().setBlock(center.offset(x, 0, z), (x != 0 && z != 0
						? BlockInit.cleansed_stone.get().defaultBlockState() : Blocks.CALCITE.defaultBlockState()), 3);
			}
		}
		caster.player.setPos(Vec3.atCenterOf(center).add(0.0D, 1.0D, 0.0D));
		ActiveCardinalRite rite = new ActiveCardinalRite(caster.player.getUUID(), center, COUNTDOWN, ticks, 3);
		CardinalRiteSavedData.get(helper.getLevel()).startRite(rite);
		return rite;
	}

	private static Rite startCraft(GameTestHelper helper) {
		return startLayered(helper, CRAFT, 3);
	}

	private static void assertCraftEscrowReturned(GameTestHelper helper, Rite rite) {
		helper.assertTrue(RiteOfferingEscrow.RETURNED.equals(rite.active().craft().tag().getString("EscrowState")),
				"The craft's escrow goes home");
		CardinalRiteSavedData.get(helper.getLevel().getServer().overworld()).deliverRecovery(rite.caster().player);
		var inventory = rite.caster().player.getInventory();
		helper.assertTrue(inventory.countItem(Items.STRING) == 1 && inventory.countItem(ItemInit.neurotic_enzyme.get()) == 1,
				"The Loom's offerings come back");
		helper.assertTrue(inventory.countItem(ItemInit.living_staff.get()) == 1, "and so does the staff");
	}

	private static StationUpgradeTier stationTier() {
		return StationUpgradeCatalog.get(UpgradeStation.RESONANT_FORGE, 1);
	}

	private static Rite startStation(GameTestHelper helper) {
		StationUpgradeTier tier = stationTier();
		CapturedPlayer caster = caster(helper, 7);
		BlockPos center = StationUpgradeActivationGameTests.prepare(helper, tier);
		StationUpgradeActivationGameTests.practice(caster.player, tier);
		return startAt(helper, caster, center, tier.rite());
	}

	/** Feeds the anchors and every circuit, so the upgrade runs its finale on its own. */
	private static void sealStation(GameTestHelper helper, ActiveCardinalRite rite, StationUpgradeTier tier) {
		for (int anchor = 0; anchor < rite.getAnchorBloodMl().length; anchor++) rite.fillAnchor(anchor, 50);
		helper.assertTrue(rite.enterInscription() && rite.sealAltar(false)
				&& rite.getPhase() == CardinalRitePhase.STATION_PROJECTION, "The upgrade must enter projection");
		for (int circuit = 0; circuit < tier.circuits(); circuit++) {
			helper.assertTrue(rite.fillUpgradeCircuit(circuit, tier.bloodPerCircuit()), "circuit " + circuit);
		}
		for (int anchor = 0; anchor < rite.getAnchorBloodMl().length; anchor++) {
			rite.fillAnchor(anchor, rite.bloodNeededForAnchor(anchor));
		}
	}

	/** A Puppeteer trial on its own floor, started directly so no crossbar has to be attuned. */
	private static Rite trial(GameTestHelper helper) {
		return trial(helper, TRIAL);
	}

	private static Rite trial(GameTestHelper helper, ResourceLocation TRIAL) {
		ServerLevel level = helper.getLevel();
		BlockPos focus = helper.absolutePos(FOCUS);
		CapturedPlayer caster = caster(helper, 4);
		CardinalRiteRecipe recipe = CardinalRiteRecipe.getRiteByLocation(level, TRIAL);
		helper.assertTrue(recipe != null && recipe.isPuppeteerTrial(), TRIAL + " must load");
		clear(level, focus);
		helper.assertTrue(PlaceStructurePacket.placeLayeredCardinalRite(level, focus, recipe, caster.player) > 0, "trial floor");
		var station = CardinalRiteStationMatcher.find(level, focus, recipe).orElse(null);
		helper.assertTrue(station != null, "The trial floor must match");
		caster.player.setPos(Vec3.atCenterOf(focus).add(0.0D, 1.0D, 0.0D));
		caster.chat.clear();
		ActiveCardinalRite rite = ActiveCardinalRite.puppeteerTrial(caster.player.getUUID(), focus, TRIAL,
				recipe.getRiteType().getSize());
		rite.setMatchedFloor(station.floor().id(), station.floorMatch().getForwards(), station.floorMatch().getUp());
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(level);
		saved.startRite(rite);
		return new Rite(caster, focus, rite, saved);
	}

	private static Succession succession(GameTestHelper helper) {
		CapturedPlayer caster = CapturedPlayer.create(helper).online();
		var fixture = SuccessionGameTests.fixture(helper, caster.player);
		HemoCapabilityAccess.getBloodVolume(caster.player).setBloodVolume(1000.0D);
		ActiveCardinalRite rite = SuccessionGameTests.setup(helper, fixture, false, null, false);
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(helper.getLevel());
		saved.startRite(rite);
		return new Succession(caster, rite, saved);
	}

	/**
	 * A server restart in the middle of a rite: the level's rite data is written and read back the way the world
	 * saves it, the copy must write the same NBT, and the copy replaces the original in the running level.
	 */
	private static ActiveCardinalRite restart(GameTestHelper helper, ActiveCardinalRite rite) {
		ServerLevel level = helper.getLevel();
		CardinalRiteSavedData saved = CardinalRiteSavedData.get(level);
		CompoundTag written = rite.serialize(level.registryAccess());
		CardinalRiteSavedData single = new CardinalRiteSavedData();
		single.startRite(rite);
		CardinalRiteSavedData reloaded = CardinalRiteSavedData.load(single.save(new CompoundTag(), level.registryAccess()),
				level.registryAccess());
		ActiveCardinalRite copy = reloaded.getRite(rite.getPlayerUUID());
		helper.assertTrue(copy != null && copy != rite, "The rite must reload");
		CompoundTag rewritten = copy.serialize(level.registryAccess());
		helper.assertTrue(rewritten.equals(written), "A reloaded rite must write the same NBT:\n" + written + "\n" + rewritten);
		saved.removeRite(rite.getPlayerUUID());
		saved.startRite(copy);
		return copy;
	}

	private static BlockPos findAbove(ServerLevel level, BlockPos focus, net.minecraft.world.level.block.Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-4, 1, -4), focus.offset(4, 4, 4))) {
			if (level.getBlockState(pos).is(block)) return pos.immutable();
		}
		throw new IllegalStateException("No " + block + " above " + focus);
	}

	private static int itemsNear(ServerLevel level, BlockPos focus, net.minecraft.world.item.Item item) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(focus).inflate(5.0D), entity -> entity.getItem().is(item))
				.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
	}
}
