package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingArsenalInventoryGuard;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Living Claws on weapon arts (stage 2, 2026-11-30) with a real player. They take both hands through the two-hand
 * lock instead of putting a second claw in the off hand (the owner's request): a shield there stays in its slot, refused
 * while the claws are out and usable once the Staff is back; an empty off hand stays empty; an old stray off-hand claw
 * is tidied away. A rake struck through weapon arts from behind on an Obscured body is still the blindside critical.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingClawsArtGameTests {
	private static final String EMPTY = "empty";
	private static final double HP = 300.0D;

	private LivingClawsArtGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, standing at the room's middle facing north (yaw 180), the Living Staff in hand. */
	private static ServerPlayer withStaff(GameTestHelper helper, CapturedPlayer captured) {
		ServerPlayer player = captured.player;
		MovesetFixtures.prepare(player, 2_000.0D, null);
		stand(helper, player, 10.5D, 7.5D);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
		return player;
	}

	private static void stand(GameTestHelper helper, ServerPlayer player, double x, double z) {
		Vec3 stand = MovesetFixtures.feet(helper, x, z);
		player.setPos(stand.x, stand.y, stand.z);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		player.setXRot(0.0F);
		player.setOldPosAndRot();
		player.getInventory().selected = 0;
	}

	/** How many stacks of {@code item} the player carries anywhere, the off hand included. */
	private static int carried(ServerPlayer player, Item item) {
		int count = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			if (player.getInventory().getItem(slot).is(item)) count++;
		}
		return count;
	}

	/** A still vindicator with plenty of health and no armour, never knocked about, facing {@code yaw}. */
	private static Vindicator body(GameTestHelper helper, double x, double z, float yaw) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		Vec3 feet = MovesetFixtures.feet(helper, x, z);
		body.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
		body.setYHeadRot(yaw);
		body.setYBodyRot(yaw);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		body.setHealth((float) HP);
		body.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static float lost(LivingEntity body) {
		return (float) (HP - body.getHealth());
	}

	// ── Both hands, one item ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void formingTheClawsLeavesTheShieldInItsSlotRefusedThenUsable(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = withStaff(helper, captured);
			ItemStack shield = new ItemStack(Items.SHIELD);
			player.setItemInHand(InteractionHand.OFF_HAND, shield);
			ItemStack before = shield.copy();
			helper.assertTrue(LivingStaffWeaponFormHelper.takeForm(player, LivingStaffWeaponFormRules.CONJURE_CLAWS),
					"the claws did not form from the Staff");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_baghnakh.get()), "the claws are not in the main hand");
			helper.assertTrue(carried(player, ItemInit.living_baghnakh.get()) == 1, "forming the claws made a second claw");
			helper.assertTrue(player.getOffhandItem() == shield && ItemStack.matches(shield, before),
					"the off-hand shield was moved or changed");
			helper.assertTrue(TwoHandLock.locked(player) && TwoHandLock.mirrored(player),
					"the claws do not take both hands with a claw drawn in each");
			InteractionResult click = CommonHooks.onItemRightClick(player, InteractionHand.OFF_HAND);
			helper.assertTrue(click != null, "the busy off hand's right click was not refused");
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(!player.isUsingItem(), "the shield was raised beside the claws");
			helper.assertTrue(CommonHooks.onLivingSwapHandItems(player).isCanceled(), "the hands could be swapped");

			// G: the claws go back into the Staff, and the shield is a shield again.
			helper.assertTrue(LivingStaffWeaponFormHelper.restoreMainHand(player), "the claws did not go back to the Staff");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get()), "the Staff did not come back");
			helper.assertTrue(carried(player, ItemInit.living_baghnakh.get()) == 0, "a claw was left behind");
			helper.assertTrue(player.getOffhandItem() == shield && ItemStack.matches(shield, before),
					"the shield did not come back untouched");
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem().is(Items.SHIELD),
					"the shield did not come back usable once the Staff was back");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anEmptyOffHandStaysEmpty(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = withStaff(helper, captured);
			helper.assertTrue(LivingStaffWeaponFormHelper.takeForm(player, LivingStaffWeaponFormRules.CONJURE_CLAWS),
					"the claws did not form from the Staff");
			helper.assertTrue(player.getOffhandItem().isEmpty(), "forming the claws filled the empty off hand");
			helper.assertTrue(carried(player, ItemInit.living_baghnakh.get()) == 1, "forming the claws made a second claw");
		}
		helper.succeed();
	}

	/** A claw left in the off hand by the old pairing (dev worlds) is tidied away; the held claws stay. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anOldStrayOffHandClawIsTidiedAway(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = withStaff(helper, captured);
			helper.assertTrue(LivingStaffWeaponFormHelper.takeForm(player, LivingStaffWeaponFormRules.CONJURE_CLAWS),
					"the claws did not form from the Staff");
			player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem().copy());
			LivingArsenalInventoryGuard.sanitizePlayerInventory(player);
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_baghnakh.get()), "the held claws were tidied away");
			helper.assertTrue(player.getOffhandItem().isEmpty(), "the stray off-hand claw was kept");
		}
		helper.succeed();
	}

	// ── The blindside ──

	/**
	 * One rake through weapon arts reaches two Obscured bodies: the one with its back to the raker is the blindside
	 * critical and has its Obscured spent; the one facing the raker keeps it.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void aWeaponArtRakeFromBehindOnAnObscuredBodyIsTheBlindside(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		MovesetFixtures.prepare(player, 2_000.0D, null);
		stand(helper, player, 10.5D, 11.5D);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_baghnakh.get()));
		// Turned away from the raker (north) straight ahead, and facing it (south) a little to the side, both in reach.
		Vindicator turned = body(helper, 10.5D, 9.5D, 180.0F);
		Vindicator facing = body(helper, 11.5D, 9.5D, 0.0F);
		SchoolStates.apply(player, turned, SchoolState.OBSCURED, 200);
		SchoolStates.apply(player, facing, SchoolState.OBSCURED, 200);
		helper.assertTrue(SchoolStates.has(turned, SchoolState.OBSCURED) && SchoolStates.has(facing, SchoolState.OBSCURED),
				"the bodies were not Obscured");
		WeaponArtService.press(player);
		helper.assertTrue(WeaponArtService.busy(player), "the press did not start a rake");
		helper.succeedWhen(() -> {
			helper.assertTrue(!WeaponArtService.busy(player), "the rake is still playing");
			helper.assertTrue(lost(turned) > 0.0F && lost(facing) > 0.0F, "the rake did not land on both bodies");
			helper.assertTrue(!SchoolStates.has(turned, SchoolState.OBSCURED),
					"the rake from behind was no blindside: the Obscured was not spent");
			helper.assertTrue(SchoolStates.has(facing, SchoolState.OBSCURED), "a rake from the front spent the Obscured");
			turned.discard();
			facing.discard();
			captured.close();
		});
	}
}
