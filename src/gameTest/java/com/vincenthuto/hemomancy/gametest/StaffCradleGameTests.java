package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.StaffCradleBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.PendingDelivery;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipSlotHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.SeatedStaffReturns;
import com.vincenthuto.hemomancy.common.event.StaffCradleEvents;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffCustody;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.KeyPress;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.ChooseFamilyVariantPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.CradleMovesetPacket;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity;
import com.vincenthuto.hemomancy.gametest.playthrough.PayloadContexts;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * The Staff Cradle (2026-11-27, with the owner's correction of the same day): the Staff is always handed back, never
 * duplicated or dropped; the moveset (the active Temper and its heavy family) is set only through the Cradle's payload
 * with the Staff seated; a variant chosen at the Cradle is what plays; a fitting seated on the Staff survives a weapon
 * form, a rite and the conjured Staff; a fitting left in the Scarlet Vanity's old slot comes back; and the Reliquary
 * equips a family for its R cast without touching the moveset. Driven through the block entity, the menu and the
 * payloads' own handlers.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class StaffCradleGameTests {
	private static final String EMPTY = "empty";
	private static final BlockPos CRADLE = new BlockPos(1, 1, 1);

	private StaffCradleGameTests() {
	}

	// ── Fixtures ──

	private static StaffCradleBlockEntity cradle(GameTestHelper helper) {
		helper.setBlock(CRADLE.below(), Blocks.STONE);
		helper.setBlock(CRADLE, BlockInit.staff_cradle.get());
		BlockPos at = helper.absolutePos(CRADLE);
		return (StaffCradleBlockEntity) helper.getLevel().getBlockEntity(at);
	}

	/** Active blood, standing beside the Cradle, a bare Living Staff in the main hand. */
	private static ItemStack ready(GameTestHelper helper, ServerPlayer player) {
		MovesetFixtures.prepare(player, 4_000.0D, null);
		BlockPos at = helper.absolutePos(CRADLE);
		player.setPos(at.getX() + 0.5D, at.getY(), at.getZ() + 1.5D);
		return MovesetFixtures.holdStaff(player);
	}

	private static boolean open(ServerPlayer player, StaffCradleBlockEntity cradle) {
		return StaffCradleBlock.open(player, cradle) && player.containerMenu instanceof StaffCradleMenu;
	}

	private static IKnownManipulations known(ServerPlayer player) {
		return HemoCapabilityAccess.getKnownManipulations(player);
	}

	private static int carriedStaffs(ServerPlayer player) {
		int count = 0;
		for (ItemStack stack : player.getInventory().items) if (stack.is(ItemInit.living_staff.get())) count += stack.getCount();
		for (ItemStack stack : player.getInventory().offhand) if (stack.is(ItemInit.living_staff.get())) count += stack.getCount();
		return count;
	}

	private static int owedStaffs(ServerPlayer player) {
		return SeatedStaffReturns.get(player.server).owed(player.getUUID()).stream().mapToInt(ItemStack::getCount).sum();
	}

	/** Every copy of the player's Staff that exists: carried, seated or owed. Always exactly one. */
	private static int everyStaff(ServerPlayer player, StaffCradleBlockEntity cradle) {
		return carriedStaffs(player) + (cradle.hasSeatedStaff() ? 1 : 0) + owedStaffs(player);
	}

	private static int droppedStaffs(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CRADLE)).inflate(16.0D),
				entity -> entity.getItem().is(ItemInit.living_staff.get())).size();
	}

	/** The heavy owner of the move the Staff's held {@code HEAVY} runs now, or "plain" for none. */
	private static String heavyOwner(ServerPlayer player) {
		return Moveset.held(player, MovesetSlot.HEAVY).map(SculptingDispatcher.Selected::manipulation)
				.map(BloodManipulation::getName).orElse("plain");
	}

	// ── The flick (weapon forms in the moveset, 2026-11-28) ──

	/** Seated in the Cradle the Staff has no form to flick: G says so and changes nothing; opening the Cradle takes a form back. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gGivesTheSeatedReasonAndTheCradleTakesTheFormBack(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			MovesetFixtures.learn(player, "conjure_axe");
			MovesetFixtures.cradle(player, com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.FERRIC, "");
			helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.press(player)
					&& Moveset.formOut(player), "fixture: G did not flick the Axe out");
			helper.assertTrue(open(player, cradle), "the Cradle did not open with a form in hand");
			helper.assertTrue(cradle.seats(player) && !Moveset.focusedOrForm(player) && everyStaff(player, cradle) == 1,
					"opening the Cradle did not take the form back to one seated Staff");
			var readiness = com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.readiness(player);
			helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules.SEATED.equals(readiness.reason()),
					"G with the Staff seated reads " + readiness);
			com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.logout(player);
			helper.assertTrue(!com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.press(player)
					&& cradle.seats(player), "G answered with the Staff seated");
			player.closeContainer();
			helper.assertTrue(carriedStaffs(player) == 1, "the Staff did not come back as the Staff");
		}
		helper.succeed();
	}

	// ── The Staff is always handed back ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theStaffIsAlwaysHandedBack(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);

			// Closing the screen.
			helper.assertTrue(open(player, cradle), "the Cradle did not open with a Staff in hand");
			helper.assertTrue(cradle.seats(player) && carriedStaffs(player) == 0, "the Staff was not seated");
			helper.assertTrue(LivingStaffCustody.seated(player) && !Moveset.focusedOrForm(player),
					"a seated Staff still gave the player a moveset");
			ManipulationInit.conjure_staff.get().getAction(player, player.level(), player.getMainHandItem(), player.blockPosition());
			helper.assertTrue(carriedStaffs(player) == 0, "a second Staff was conjured while the first was seated");
			player.closeContainer();
			helper.assertTrue(!cradle.hasSeatedStaff() && carriedStaffs(player) == 1, "closing did not hand the Staff back");
			// A client loads no empty update tag: the emptied seat must still send one, or onlookers keep drawing the Staff.
			helper.assertTrue(!cradle.getUpdateTag(helper.getLevel().registryAccess()).isEmpty(),
					"the emptied Cradle sends clients nothing, so they still draw the Staff");

			// Breaking the block.
			helper.assertTrue(open(player, cradle), "the Cradle did not open a second time");
			helper.getLevel().destroyBlock(helper.absolutePos(CRADLE), false);
			helper.assertTrue(carriedStaffs(player) == 1 && owedStaffs(player) == 0, "breaking the Cradle kept the Staff");
			player.closeContainer();
			helper.assertTrue(carriedStaffs(player) == 1, "the Staff was handed back twice");

			// Logging out.
			cradle = cradle(helper);
			helper.assertTrue(open(player, cradle), "the Cradle did not open after it was rebuilt");
			StaffCradleEvents.onLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
			helper.assertTrue(carriedStaffs(player) == 1 && !cradle.hasSeatedStaff(),
					"the Staff did not come back before the player's data was saved");
			player.closeContainer();

			// Leaving while it sits: the Cradle owes it, and it arrives at the next login.
			helper.assertTrue(open(player, cradle), "the Cradle did not open for the offline case");
			captured.offline();
			StaffCradleBlockEntity.serverTick(helper.getLevel(), cradle.getBlockPos(), cradle.getBlockState(), cradle);
			helper.assertTrue(!cradle.hasSeatedStaff() && owedStaffs(player) == 1 && carriedStaffs(player) == 0,
					"an absent owner's Staff was not recorded to come back");
			helper.assertTrue(everyStaff(player, cradle) == 1, "the Staff was lost or doubled while its owner was away");
			player.closeContainer();
			captured.online();
			PendingDelivery.deliver(player, SeatedStaffReturns.CLAIM);
			helper.assertTrue(carriedStaffs(player) == 1 && owedStaffs(player) == 0, "the owed Staff did not arrive at login");

			// Dying while it sits: owed, never put in a corpse's pack, delivered once alive.
			helper.assertTrue(open(player, cradle), "the Cradle did not open for the death case");
			player.setHealth(0.0F);
			StaffCradleBlockEntity.serverTick(helper.getLevel(), cradle.getBlockPos(), cradle.getBlockState(), cradle);
			PendingDelivery.deliver(player, SeatedStaffReturns.CLAIM);
			helper.assertTrue(owedStaffs(player) == 1 && carriedStaffs(player) == 0, "a dead player was handed the Staff");
			player.setHealth(20.0F);
			player.closeContainer();
			PendingDelivery.deliver(player, SeatedStaffReturns.CLAIM);
			helper.assertTrue(carriedStaffs(player) == 1 && owedStaffs(player) == 0, "the Staff did not come back after death");

			// A full pack: owed and never dropped, then delivered once there is room.
			helper.assertTrue(open(player, cradle), "the Cradle did not open for the full-pack case");
			for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
				player.getInventory().items.set(slot, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
			}
			player.closeContainer();
			helper.assertTrue(owedStaffs(player) == 1 && droppedStaffs(helper) == 0, "a full pack dropped the Staff");
			player.getInventory().items.set(4, ItemStack.EMPTY);
			PendingDelivery.deliver(player, SeatedStaffReturns.CLAIM);
			helper.assertTrue(carriedStaffs(player) == 1 && owedStaffs(player) == 0, "the owed Staff did not land in the room made");
			helper.assertTrue(everyStaff(player, cradle) == 1 && droppedStaffs(helper) == 0, "the Staff was doubled or dropped");
		}
		helper.succeed();
	}

	/** A Cradle copy saved with its chunk after the Staff went back is cleared on load, never returned a second time. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aStaleSavedSeatingIsNotReturnedTwice(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			helper.assertTrue(open(player, cradle), "the Cradle did not open");
			var saved = cradle.saveWithoutMetadata(helper.getLevel().registryAccess());
			cradle.onChunkUnloaded();
			player.closeContainer();
			helper.assertTrue(carriedStaffs(player) == 1, "the unload did not hand the Staff back");
			cradle.loadWithComponents(saved, helper.getLevel().registryAccess());
			helper.assertTrue(cradle.hasSeatedStaff(), "fixture: the saved copy did not load");
			StaffCradleBlockEntity.serverTick(helper.getLevel(), cradle.getBlockPos(), cradle.getBlockState(), cradle);
			helper.assertTrue(!cradle.hasSeatedStaff() && owedStaffs(player) == 0 && carriedStaffs(player) == 1,
					"a stale saved seating returned the Staff a second time");
		}
		helper.succeed();
	}

	// ── The ring's own count ──

	/**
	 * The moveset is set only at the Cradle with the Staff seated: the payload with the Cradle closed changes nothing; open,
	 * it makes a Temper active with its heavy family; closed again, nothing changes it.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMovesetIsSetOnlyWithTheStaffSeated(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			MovesetFixtures.learn(player, "blood_needle");
			MovesetFixtures.learn(player, "sanguine_magnetism");

			CradleMovesetPacket.handle(CradleMovesetPacket.activate(EnumBloodTemper.FERRIC, "sanguine_magnetism"),
					PayloadContexts.of(player));
			helper.assertTrue(known(player).getMovesetTemper() == null, "the moveset was set with the Cradle closed");

			helper.assertTrue(open(player, cradle), "the Cradle did not open");
			CradleMovesetPacket.handle(CradleMovesetPacket.activate(EnumBloodTemper.FERRIC, "sanguine_magnetism"),
					PayloadContexts.of(player));
			player.closeContainer();
			helper.assertTrue(known(player).getMovesetTemper() == EnumBloodTemper.FERRIC
					&& "sanguine_magnetism".equals(known(player).getMovesetHeavy(EnumBloodTemper.FERRIC)),
					"the Cradle did not set the Ferric moveset with Magnetism as its heavy");
			MovesetFixtures.holdStaff(player);
			helper.assertTrue(Moveset.activeFamily(player).map(BloodManipulation::getName).orElse("").equals("sanguine_magnetism"),
					"the Cradle's heavy family is not the active family");

			CradleMovesetPacket.handle(CradleMovesetPacket.temper(null), PayloadContexts.of(player));
			helper.assertTrue(known(player).getMovesetTemper() == EnumBloodTemper.FERRIC, "the moveset changed with the Cradle closed");
		}
		helper.succeed();
	}
	// ── The variant ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aVariantChosenAtTheCradleIsWhatPlays(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			String binding = "blood_binding";
			String chain = "chain_blood_binding";
			MovesetFixtures.learn(player, binding);
			MovesetFixtures.learn(player, chain);
			MovesetFixtures.cradle(player, EnumBloodTemper.ANIMUS, binding);
			helper.assertTrue(known(player).isManipulationAvailable(ManipulationInit.getByName(chain)), "fixture: the form is locked");

			ChooseFamilyVariantPacket.handle(new ChooseFamilyVariantPacket(binding, chain), PayloadContexts.of(player));
			helper.assertTrue(known(player).getFamilyVariant(binding).isEmpty(), "a variant was chosen with the Cradle closed");

			helper.assertTrue(open(player, cradle), "the Cradle did not open");
			ChooseFamilyVariantPacket.handle(new ChooseFamilyVariantPacket(binding, chain), PayloadContexts.of(player));
			player.closeContainer();
			helper.assertTrue(chain.equals(Moveset.variant(player, binding)), "the variant chosen at the Cradle does not answer");
			MovesetFixtures.holdStaff(player);
			BloodManipulation answering = FamilyEntries.answeringEntry(player, ManipulationInit.getByName(binding));
			BloodManipulation chained = ManipulationInit.getByName(chain);
			helper.assertTrue(answering == chained, "the family's moveset does not answer with the chosen variant");
			helper.assertTrue(chain.equals(heavyOwner(player)), "the heavy plays " + heavyOwner(player) + ", not the chosen variant");
		}
		helper.succeed();
	}

	/**
	 * A family cast only on its key with real variants (Summon Avatar's stages) has no heavy, yet chooses its variant at the
	 * Cradle (BM-136): variants are chosen only at the Cradle, so every family that has one is listed there.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aKeyOnlyFamilyChoosesItsVariantAtTheCradle(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			String avatar = "summon_avatar";
			String arms = "summon_avatar_arms";
			BloodManipulation avatarMemory = ManipulationInit.getByName(avatar);
			helper.assertTrue(!Moveset.heavyFamily(avatarMemory) && Moveset.choosesVariant(avatar),
					"fixture: the Avatar is not a family with a stage and no heavy");
			MovesetFixtures.learn(player, avatar);
			MovesetFixtures.learn(player, arms);
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset
					.variantFamilies(player, EnumBloodTemper.ANIMUS).contains(avatarMemory), "the Cradle does not list the Avatar's stages");
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset
					.heavyRefusal(player, EnumBloodTemper.ANIMUS, avatar).isPresent(), "the Avatar was offered as a heavy");

			helper.assertTrue(open(player, cradle), "the Cradle did not open");
			ChooseFamilyVariantPacket.handle(new ChooseFamilyVariantPacket(avatar, arms), PayloadContexts.of(player));
			player.closeContainer();
			helper.assertTrue(arms.equals(Moveset.variant(player, avatar)), "the Avatar's stage chosen at the Cradle does not answer");
		}
		helper.succeed();
	}

	// ── The fitting ──

	/**
	 * A fitting seated on the Staff is still the player's wherever the Staff is (BM-137): in the pack, seated in the open
	 * Cradle, owed back from it, or planted in a rite. The Artificer's reissue and return-ready checks read this.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aFittingOnTheStaffIsNotCountedLost(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			net.minecraft.world.item.Item fitting = ItemInit.worn_vow_fitting.get();
			helper.assertTrue(!ArtificerAssignments.hasFitting(player, fitting), "fixture: the player already has the fitting");
			LivingStaffFittingHelper.fit(player.getMainHandItem(), new ItemStack(fitting));
			helper.assertTrue(!player.getInventory().contains(new ItemStack(fitting))
					&& ArtificerAssignments.hasFitting(player, fitting), "a fitting on the carried Staff counted as lost");

			helper.assertTrue(open(player, cradle) && carriedStaffs(player) == 0, "the Cradle did not seat the Staff");
			helper.assertTrue(ArtificerAssignments.hasFitting(player, fitting), "a fitting on the seated Staff counted as lost");
			player.closeContainer();

			ActiveCardinalRite rite = new ActiveCardinalRite(player.getUUID(), helper.absolutePos(new BlockPos(3, 1, 3)),
					Hemomancy.rloc("cardinal_rite/still_waters"), 200, 3);
			rite.setEscrowedStaff(CardinalRiteStaffEscrow.capture(player), player.registryAccess());
			var rites = com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData.get(helper.getLevel());
			rites.startRite(rite);
			try {
				helper.assertTrue(carriedStaffs(player) == 0 && ArtificerAssignments.hasFitting(player, fitting),
						"a fitting on the Staff planted in a rite counted as lost");
			} finally {
				rites.removeRite(player.getUUID());
			}
			CardinalRiteStaffEscrow.restore(player, rite);

			// Owed back from a Cradle to a full pack.
			ItemStack back = ItemStack.EMPTY;
			for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
				ItemStack stack = player.getInventory().items.get(slot);
				if (stack.is(ItemInit.living_staff.get())) back = stack.copy();
				player.getInventory().items.set(slot, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
			}
			helper.assertTrue(!back.isEmpty() && carriedStaffs(player) == 0, "fixture: the Staff did not come out of the rite");
			SeatedStaffReturns.handBack(player.server, player.getUUID(), back, null, false);
			helper.assertTrue(owedStaffs(player) == 1 && ArtificerAssignments.hasFitting(player, fitting),
					"a fitting on the Staff owed back from the Cradle counted as lost");
			player.getInventory().items.set(0, ItemStack.EMPTY);
			PendingDelivery.deliver(player, SeatedStaffReturns.CLAIM);
			helper.assertTrue(owedStaffs(player) == 0, "fixture: the owed Staff was not delivered");

			LivingStaffFittingHelper.unfit(player.getInventory().items.get(0));
			helper.assertTrue(!ArtificerAssignments.hasFitting(player, fitting), "a Staff with no fitting still counted one");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void aFittingOnTheStaffSurvivesAFormARiteAndTheConjure(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			StaffCradleBlockEntity cradle = cradle(helper);
			ready(helper, player);
			ItemStack fitting = new ItemStack(ItemInit.worn_vow_fitting.get());
			player.getInventory().setItem(8, fitting);
			helper.assertTrue(open(player, cradle), "the Cradle did not open");
			StaffCradleMenu menu = (StaffCradleMenu) player.containerMenu;
			int inventorySlot = StaffCradleMenu.INVENTORY_END - 1;
			helper.assertTrue(menu.slots.get(inventorySlot).getItem().is(ItemInit.worn_vow_fitting.get()), "fixture: fitting slot");
			menu.quickMoveStack(player, inventorySlot);
			helper.assertTrue(menu.slots.get(StaffCradleMenu.FITTING_SLOT).getItem().is(ItemInit.worn_vow_fitting.get())
					&& player.getInventory().getItem(8).isEmpty(), "the fitting did not go on the seated Staff");
			player.closeContainer();
			ItemStack staff = player.getMainHandItem();
			int visual = LivingStaffFittingHelper.WORN_VOW_VISUAL;
			helper.assertTrue(staff.is(ItemInit.living_staff.get()) && LivingStaffFittingHelper.staffVisualFor(staff) == visual,
					"the Staff came back without its fitting");

			// A weapon form carries the fitting, and the Staff inside it keeps it.
			helper.assertTrue(LivingStaffWeaponFormHelper.takeForm(player,
					ManipulationInit.getByName(LivingStaffWeaponFormRules.CONJURE_AXE)), "fixture: the axe form did not answer");
			ItemStack form = player.getMainHandItem();
			helper.assertTrue(LivingStaffWeaponFormHelper.isTransformedStaffWeapon(form)
					&& LivingStaffFittingHelper.staffVisualFor(form) == visual, "the weapon form lost the fitting");
			LivingStaffWeaponFormHelper.restoreMainHand(player);
			helper.assertTrue(LivingStaffFittingHelper.staffVisualFor(player.getMainHandItem()) == visual,
					"the Staff came out of its form without its fitting");

			// Planted in a rite's Focus and handed back.
			ActiveCardinalRite rite = new ActiveCardinalRite(player.getUUID(), helper.absolutePos(new BlockPos(3, 1, 3)),
					Hemomancy.rloc("cardinal_rite/still_waters"), 200, 3);
			rite.setEscrowedStaff(CardinalRiteStaffEscrow.capture(player), player.registryAccess());
			helper.assertTrue(rite.escrowedStaffVisual(player.registryAccess()) == visual, "the planted Staff shows no fitting");
			CardinalRiteStaffEscrow.restore(player, rite);
			ItemStack back = player.getInventory().items.stream().filter(stack -> stack.is(ItemInit.living_staff.get()))
					.findFirst().orElse(ItemStack.EMPTY);
			helper.assertTrue(LivingStaffFittingHelper.staffVisualFor(back) == visual, "the Staff came out of the rite bare");

			// Conjured into an empty hand from the pack, it is the same Staff.
			for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
				if (player.getInventory().items.get(slot).is(ItemInit.living_staff.get())) {
					player.getInventory().items.set(slot, ItemStack.EMPTY);
					player.getInventory().items.set(6, back.copy());
				}
			}
			player.getInventory().selected = 0;
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			ManipulationInit.conjure_staff.get().getAction(player, player.level(), ItemStack.EMPTY, player.blockPosition());
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get())
					&& LivingStaffFittingHelper.staffVisualFor(player.getMainHandItem()) == visual,
					"the conjured Staff lost its fitting");

			// Taken off at the Cradle, the fitting comes back as an item.
			helper.assertTrue(open(player, cradle), "the Cradle did not open a second time");
			helper.assertTrue(player.containerMenu.clickMenuButton(player, StaffCradleMenu.BUTTON_TAKE_FITTING),
					"the fitting did not come off");
			player.closeContainer();
			helper.assertTrue(player.getInventory().contains(new ItemStack(ItemInit.worn_vow_fitting.get()))
					&& LivingStaffFittingHelper.staffVisualFor(player.getMainHandItem()) == 0,
					"the fitting was not handed back, or stayed on the Staff");
		}
		helper.succeed();
	}

	/**
	 * A dispelled Staff is gone, but its fitting is not: it waits with the player (still counted as theirs) and the next
	 * conjured Staff wears it again, whether the Staff or one of its weapon forms was dispelled.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aFittingSurvivesDispellingTheStaff(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.online().player;
			ready(helper, player);
			net.minecraft.world.item.Item fitting = ItemInit.worn_vow_fitting.get();
			int visual = LivingStaffFittingHelper.WORN_VOW_VISUAL;
			LivingStaffFittingHelper.fit(player.getMainHandItem(), new ItemStack(fitting));

			for (boolean asForm : new boolean[] {false, true}) {
				if (asForm) {
					helper.assertTrue(LivingStaffWeaponFormHelper.takeForm(player,
							ManipulationInit.getByName(LivingStaffWeaponFormRules.CONJURE_AXE))
							&& LivingStaffWeaponFormHelper.isTransformedStaffWeapon(player.getMainHandItem()),
							"fixture: the axe form did not answer");
				}
				helper.assertTrue(ConjurationManip.dispelHeld(player)
						&& player.getMainHandItem().isEmpty() && carriedStaffs(player) == 0,
						"fixture: the Staff was not dispelled (form " + asForm + ")");
				helper.assertTrue(ArtificerAssignments.hasFitting(player, fitting),
						"the fitting of a dispelled Staff counted as lost (form " + asForm + ")");
				ManipulationInit.conjure_staff.get().getAction(player, player.level(), ItemStack.EMPTY, player.blockPosition());
				helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get())
						&& LivingStaffFittingHelper.staffVisualFor(player.getMainHandItem()) == visual,
						"the reconjured Staff lost its fitting (form " + asForm + ")");
				helper.assertTrue(HemoCapabilityAccess.getLivingStaffProgress(player).getDispelledFitting() == null,
						"the kept fitting was not cleared once the Staff wore it again");
			}

			LivingStaffFittingHelper.unfit(player.getMainHandItem());
			helper.assertTrue(ConjurationManip.dispelHeld(player)
					&& HemoCapabilityAccess.getLivingStaffProgress(player).getDispelledFitting() == null,
					"a bare Staff's dispel kept a fitting");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theOldVanitySlotsFittingComesBack(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			var equipment = HemoCapabilityAccess.getEquipment(player);
			equipment.setStackInSlot(LivingStaffFittingHelper.OLD_VANITY_SLOT, new ItemStack(ItemInit.barbed_fitting.get()));
			player.setHealth(0.0F);
			PendingDelivery.deliver(player, LivingStaffFittingHelper.VANITY_RETURN);
			helper.assertTrue(!equipment.getStackInSlot(LivingStaffFittingHelper.OLD_VANITY_SLOT).isEmpty(),
					"a dead player was handed the fitting");
			player.setHealth(20.0F);
			for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
				player.getInventory().items.set(slot, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 64));
			}
			PendingDelivery.deliver(player, LivingStaffFittingHelper.VANITY_RETURN);
			helper.assertTrue(!equipment.getStackInSlot(LivingStaffFittingHelper.OLD_VANITY_SLOT).isEmpty(),
					"a full pack emptied the old slot");
			player.getInventory().items.set(0, ItemStack.EMPTY);
			PendingDelivery.deliverAll(player);
			helper.assertTrue(equipment.getStackInSlot(LivingStaffFittingHelper.OLD_VANITY_SLOT).isEmpty()
					&& player.getInventory().getItem(0).is(ItemInit.barbed_fitting.get()),
					"the old slot's fitting did not come back to the inventory");
		}
		helper.succeed();
	}

	// ── The Reliquary afterwards ──

	/**
	 * The Reliquary equips a family for its own R cast into the radial's pool, against its slots, and never touches the
	 * Staff's moveset; with every slot taken it refuses.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theReliquaryEquipsAFamilyForItsRCastWithoutTouchingTheMoveset(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, 4_000.0D, null);
			MovesetFixtures.learn(player, "blood_cloud");
			MovesetFixtures.learn(player, "blood_binding");
			MovesetFixtures.cradle(player, EnumBloodTemper.ANIMUS, "blood_binding");
			IKnownManipulations known = known(player);
			MemorySlotRef ref = MemorySlotRef.manipulation("blood_cloud");

			EntryEquip.request(player, "blood_cloud", true);
			helper.assertTrue(known.isMemoryEquipped(ref), "the Reliquary did not equip a family for its R cast");
			helper.assertTrue(EntryEquip.used(known) == 1, "the equipped family took " + EntryEquip.used(known) + " slots");
			helper.assertTrue(known.getMovesetTemper() == EnumBloodTemper.ANIMUS
					&& "blood_binding".equals(known.getMovesetHeavy(EnumBloodTemper.ANIMUS)), "equipping changed the moveset");
			EntryEquip.request(player, "blood_cloud", false);
			helper.assertTrue(!known.isMemoryEquipped(ref), "the family did not come off");
			helper.assertTrue("blood_binding".equals(known.getMovesetHeavy(EnumBloodTemper.ANIMUS)), "unequipping changed the moveset");

			// With every slot taken, a further memory is refused.
			int slots = ManipSlotHelper.getMaxSlots(player);
			List<String> carried = new ArrayList<>(known.getEquippedManipNames());
			for (BloodManipulation registered : ManipulationInit.MANIPS_TYPE_REGISTRY) {
				if (carried.size() > slots) break;
				String id = registered.getName();
				if (id.equals("blood_cloud") || !com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool
						.equippable(MemorySlotRef.manipulation(id))
						|| com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper
								.isMemorizationCapExempt(id)) continue;
				MovesetFixtures.learn(player, id);
				carried.add(id);
			}
			known.setEquippedManipNames(carried);
			helper.assertTrue(EntryEquip.used(known) >= slots, "fixture: the Reliquary is not full");
			EntryEquip.request(player, "blood_cloud", true);
			helper.assertTrue(!known.isMemoryEquipped(ref), "a memory was equipped past the Reliquary's slots");
		}
		helper.succeed();
	}
}
