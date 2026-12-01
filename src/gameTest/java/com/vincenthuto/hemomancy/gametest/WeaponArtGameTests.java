package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleRules;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleFlame;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleForm;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Weapon arts and the two-hand lock (2026-11-30) with a real player and the People's Steeple: the server plays each
 * move, hits what is inside its shape once, chains a light press, weighs a heavy by its hold, ends a move the moment the
 * weapon leaves the hand, and changes mode with a lockout. While two-handed the off-hand item stays exactly where it is,
 * refused and hidden, and a passive one still works; the greatsword leaves a usable off hand its right click.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class WeaponArtGameTests {
	private static final String EMPTY = "empty";
	private static final double HUSK_HEALTH = 300.0D;

	private WeaponArtGameTests() {
	}

	// ── Fixtures ──

	/** A clear room: a stone floor at y 0 over x 0..20, z 0..14 and air above it to y 6. */
	private static void clear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 20; x++) {
			for (int z = 0; z <= 14; z++) {
				level.setBlock(at(helper, x, 0, z), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 1; y <= 6; y++) level.setBlock(at(helper, x, y, z), Blocks.AIR.defaultBlockState(), 2);
			}
		}
	}

	private static BlockPos at(GameTestHelper helper, int x, int y, int z) {
		return helper.absolutePos(new BlockPos(x, y, z));
	}

	private static Vec3 feet(GameTestHelper helper, double x, double z) {
		BlockPos base = at(helper, 0, 1, 0);
		return new Vec3(base.getX() + x, base.getY(), base.getZ() + z);
	}

	/** The player stands at the room's middle facing north (yaw 180), the Steeple in hand in {@code form}. */
	private static ServerPlayer wield(GameTestHelper helper, CapturedPlayer captured, SteepleForm form) {
		ServerPlayer player = captured.player;
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		player.setPos(stand.x, stand.y, stand.z);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		player.setOldPosAndRot();
		player.getInventory().selected = 0;
		ItemStack steeple = new ItemStack(ItemInit.peoples_steeple.get());
		steeple.set(DataComponentInit.STEEPLE_FORM.get(), form);
		player.setItemInHand(InteractionHand.MAIN_HAND, steeple);
		return player;
	}

	private static Husk dummy(GameTestHelper helper, double x, double z) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		Vec3 at = feet(helper, x, z);
		husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HUSK_HEALTH);
		husk.setHealth((float) HUSK_HEALTH);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static boolean hurt(Husk husk) {
		return husk.getHealth() < HUSK_HEALTH;
	}

	// ── Moves ──

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void anArcHitsTheHuskInFrontAndSparesTheOneBehind(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk front = dummy(helper, 10.5D, 5.5D);
		Husk behind = dummy(helper, 10.5D, 9.5D);
		WeaponArtService.press(player);
		helper.succeedWhen(() -> {
			helper.assertTrue(!WeaponArtService.busy(player), "the down-cut is still playing");
			helper.assertTrue(hurt(front), "the husk in front of the cut was not hit");
			helper.assertTrue(!hurt(behind), "the husk behind the wielder was hit");
			captured.close();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void spamQueuesOneLinkAndHitsOncePerMove(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk husk = dummy(helper, 10.5D, 5.5D);
		for (int i = 0; i < 5; i++) WeaponArtService.press(player);
		int[] drops = {0};
		float[] last = {husk.getHealth()};
		boolean[] sawSecond = {false};
		helper.succeedWhen(() -> {
			if (husk.getHealth() < last[0]) {
				drops[0]++;
				last[0] = husk.getHealth();
			}
			int link = WeaponArtService.link(player);
			if (link == 1) sawSecond[0] = true;
			if (link == 2) helper.fail("five presses in one tick queued more than one link");
			helper.assertTrue(drops[0] <= 2, "a move hit the same husk twice: " + drops[0] + " hits");
			helper.assertTrue(sawSecond[0] && !WeaponArtService.busy(player), "the queued second link has not played");
			helper.assertTrue(drops[0] == 2, "expected one hit per move, got " + drops[0]);
			captured.close();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void aHeavyGrowsWithItsHold(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk husk = dummy(helper, 10.5D, 5.5D);
		float[] short_ = {0};
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.beginHold(player, false);
					WeaponArtService.releaseHold(player, 15);
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(husk),
						"the short cleave has not landed"))
				.thenExecute(() -> {
					short_[0] = (float) HUSK_HEALTH - husk.getHealth();
					husk.setHealth((float) HUSK_HEALTH);
					WeaponArtService.beginHold(player, false);
					WeaponArtService.releaseHold(player, 30);
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(husk),
						"the full cleave has not landed"))
				.thenExecute(() -> {
					float full = (float) HUSK_HEALTH - husk.getHealth();
					helper.assertTrue(full > short_[0], "a full hold (" + full + ") hit no harder than a short one ("
							+ short_[0] + ")");
					captured.close();
				})
				.thenSucceed();
	}

	/** A heavy held to its full hold strikes by itself, so the player need not guess when to let go (2026-11-30). */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aFullyChargedHeavyStrikesUnreleased(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk husk = dummy(helper, 10.5D, 5.5D);
		int full = PeoplesSteepleRules.GREATSWORD_SET.heavy().orElseThrow().fullHold();
		WeaponArtService.beginHold(player, false);
		WeaponArtService.holdTick(player, full - 1);
		helper.assertFalse(WeaponArtService.busy(player), "the heavy struck before its full hold");
		WeaponArtService.holdTick(player, full);
		helper.assertTrue(PeoplesSteepleRules.CHARGED_CLEAVE.id().equals(WeaponArtService.playing(player)),
				"a full hold did not start the charged cleave");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(husk),
						"the unreleased cleave has not landed"))
				.thenExecute(() -> {
					// The later release finds the heavy already spent and starts nothing more.
					WeaponArtService.releaseHold(player, full + 10);
					helper.assertFalse(WeaponArtService.busy(player), "the release struck a second time");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aMoveEndsWhenTheWeaponLeavesTheHand(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk husk = dummy(helper, 10.5D, 5.5D);
		WeaponArtService.press(player);
		player.getInventory().selected = 1;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the move outlived its weapon"))
				.thenIdle(25)
				.thenExecute(() -> {
					helper.assertTrue(!hurt(husk), "a move struck after the weapon left the hand");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aBrokenWeaponStopsTheSweep(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		ItemStack steeple = player.getMainHandItem();
		steeple.setDamageValue(steeple.getMaxDamage() - 1);
		Husk left = dummy(helper, 9.8D, 5.5D);
		Husk right = dummy(helper, 11.2D, 5.5D);
		WeaponArtService.press(player);
		helper.succeedWhen(() -> {
			helper.assertTrue(!WeaponArtService.busy(player), "the cut is still playing");
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the worn Steeple did not break on its hit");
			helper.assertTrue(hurt(left) != hurt(right), "the sweep went on after the weapon broke ("
					+ hurt(left) + ", " + hurt(right) + ")");
			captured.close();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aStrikeStopsAtAWall(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		for (int x = 8; x <= 12; x++) {
			for (int y = 1; y <= 3; y++) helper.getLevel().setBlock(at(helper, x, y, 6), Blocks.STONE.defaultBlockState(), 2);
		}
		Husk walled = dummy(helper, 10.5D, 4.8D);
		WeaponArtService.press(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the cut is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(!hurt(walled), "the cut reached through a stone wall");
					captured.close();
				})
				.thenSucceed();
	}

	// ── Modes and the lock ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aRaisedShieldDropsWhenTheSpearIsDrawn(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(player.isUsingItem(), "the shield was not raised beside the greatsword");
			WeaponArtService.toggle(player);
			helper.assertTrue(!player.isUsingItem(), "the shield stayed raised in a hand the spear took");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theGreatswordIsOneHandedAndTheSpearTwo(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			helper.assertTrue(!TwoHandLock.locked(player), "the greatsword took both hands");
			WeaponArtService.toggle(player);
			helper.assertTrue(TwoHandLock.locked(player), "the sword-spear left a hand free");
			helper.assertTrue(player.getMainHandItem().get(DataComponentInit.WEAPON_STATE_CHANGED.get()) != null,
					"the change of mode was not stamped for its animation");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void noMoveStartsMidSwitch(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			WeaponArtService.toggle(player);
			WeaponArtService.press(player);
			helper.assertTrue(WeaponArtService.switching(player), "the change of mode had no lockout");
			helper.assertTrue(!WeaponArtService.busy(player), "a move started while the hilt was still moving");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theShieldStaysAndIsRefusedWhileTwoHanded(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.SPEAR);
			ItemStack shield = new ItemStack(Items.SHIELD);
			player.setItemInHand(InteractionHand.OFF_HAND, shield);
			ItemStack before = shield.copy();
			InteractionResult click = CommonHooks.onItemRightClick(player, InteractionHand.OFF_HAND);
			helper.assertTrue(click != null, "the busy off hand's right click was not refused");
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(!player.isUsingItem(), "the shield was raised in a busy off hand");
			helper.assertTrue(CommonHooks.onLivingSwapHandItems(player).isCanceled(), "the hands could be swapped");
			helper.assertTrue(player.getOffhandItem() == shield && ItemStack.matches(shield, before),
					"the off-hand shield was moved or changed");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theShieldWorksAgainOnRetract(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.SPEAR);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
			WeaponArtService.toggle(player);
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem().is(Items.SHIELD),
					"the shield did not come back usable when the hilt slid home");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTotemStillSavesATwoHandedWielder(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).vulnerable()) {
			ServerPlayer player = wield(helper, captured, SteepleForm.SPEAR);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
			player.hurt(player.damageSources().generic(), 1000.0F);
			helper.assertTrue(player.isAlive(), "the totem in the busy off hand did not save its holder");
			helper.assertTrue(player.getOffhandItem().isEmpty(), "the totem was not spent");
		}
		helper.succeed();
	}

	// ── The flame ──

	private static void channel(ServerPlayer player, int ticks) {
		WeaponArtService.beginHold(player, true);
		WeaponArtService.holdTick(player, ticks);
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void theFlameSurvivesAModeChange(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		channel(player, PeoplesSteepleRules.CHANNEL_TICKS);
		helper.assertTrue(SteepleFlame.lit(player.getMainHandItem(), helper.getLevel().getGameTime()),
				"a full channel did not light the blade");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the ignition is still playing"))
				.thenExecute(() -> {
					WeaponArtService.toggle(player);
					helper.assertTrue(PeoplesSteepleItem.form(player.getMainHandItem()) == SteepleForm.SPEAR,
							"the mode did not change");
					helper.assertTrue(SteepleFlame.lit(player.getMainHandItem(), helper.getLevel().getGameTime()),
							"the flame went out when the hilt was drawn");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theFlameEndsOnTime(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			long lit = helper.getLevel().getGameTime();
			channel(player, PeoplesSteepleRules.CHANNEL_TICKS);
			ItemStack stack = player.getMainHandItem();
			helper.assertTrue(SteepleFlame.lit(stack, lit + PeoplesSteepleRules.FLAME_TICKS - 1), "the flame ended early");
			helper.assertTrue(!SteepleFlame.lit(stack, lit + PeoplesSteepleRules.FLAME_TICKS), "the flame outlasted its time");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void earlyReleaseLightsNothing(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			channel(player, PeoplesSteepleRules.CHANNEL_TICKS - 10);
			WeaponArtService.releaseHold(player, PeoplesSteepleRules.CHANNEL_TICKS - 10);
			helper.assertTrue(!SteepleFlame.lit(player.getMainHandItem(), helper.getLevel().getGameTime()),
					"a channel let go early lit the blade");
			helper.assertTrue(!WeaponArtService.busy(player), "a channel let go early struck");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theFlameBurnsTheInfectedHarder(GameTestHelper helper) {
		clear(helper);
		Husk husk = dummy(helper, 4.5D, 4.5D);
		net.minecraft.world.entity.Entity fungling = com.vincenthuto.hemomancy.common.init.EntityInit.fungling.get()
				.create(helper.getLevel());
		helper.assertTrue(fungling instanceof net.minecraft.world.entity.LivingEntity, "no fungling");
		float plain = SteepleFlame.purifyingBonus(husk);
		float infected = SteepleFlame.purifyingBonus((net.minecraft.world.entity.LivingEntity) fungling);
		helper.assertTrue(plain > 0, "the flame added nothing against a husk");
		helper.assertTrue(infected > plain, "the flame burned the infected no harder (" + infected + " vs " + plain + ")");
		husk.discard();
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aLitHitAddsPurifyingDamage(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		Husk unlit = dummy(helper, 10.5D, 5.5D);
		float[] plain = {0};
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(unlit), "the cut has not landed"))
				.thenExecute(() -> {
					plain[0] = (float) HUSK_HEALTH - unlit.getHealth();
					unlit.setHealth((float) HUSK_HEALTH);
					SteepleFlame.ignite(player.getMainHandItem(), helper.getLevel().getGameTime());
				})
				.thenIdle(25)
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(unlit), "the lit cut has not landed"))
				.thenExecute(() -> {
					float burning = (float) HUSK_HEALTH - unlit.getHealth();
					helper.assertTrue(burning >= plain[0] + PeoplesSteepleRules.FLAME_BONUS - .01F,
							"a lit cut (" + burning + ") added no purifying damage over a plain one (" + plain[0] + ")");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void groundFlameTouchesNoBlock(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
		helper.getLevel().setBlock(at(helper, 10, 1, 5), Blocks.OAK_LEAVES.defaultBlockState(), 2);
		SteepleFlame.ignite(player.getMainHandItem(), helper.getLevel().getGameTime());
		WeaponArtService.beginHold(player, false);
		WeaponArtService.releaseHold(player, 30);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(PurifyingFlameEntity.class,
						new net.minecraft.world.phys.AABB(at(helper, 0, 0, 0)).inflate(24)).isEmpty(),
						"the lit cleave left no flame on the ground"))
				.thenExecute(() -> {
					for (int x = 4; x <= 16; x++) {
						for (int z = 0; z <= 12; z++) {
							helper.assertTrue(helper.getLevel().getBlockState(at(helper, x, 0, z)).is(Blocks.STONE),
									"the ground flame changed the floor");
							boolean leaves = x == 10 && z == 5;
							helper.assertTrue(helper.getLevel().getBlockState(at(helper, x, 1, z))
											.is(leaves ? Blocks.OAK_LEAVES : Blocks.AIR),
									"the ground flame set or burned a block at " + x + ", " + z);
						}
					}
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void greatswordLeavesTheShieldItsRightClick(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured, SteepleForm.GREATSWORD);
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
			ServerLevel level = helper.getLevel();
			InteractionResult main = player.gameMode.useItem(player, level, player.getMainHandItem(),
					InteractionHand.MAIN_HAND);
			helper.assertTrue(!main.consumesAction() && !player.isUsingItem(),
					"the greatsword took the right click from a usable off hand");
			player.gameMode.useItem(player, level, player.getOffhandItem(), InteractionHand.OFF_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem().is(Items.SHIELD), "the shield was not raised");
			player.stopUsingItem();
			player.setShiftKeyDown(true);
			player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem().is(ItemInit.peoples_steeple.get()),
					"sneak and use did not begin the flame's channel");
			player.stopUsingItem();
		}
		helper.succeed();
	}
}
