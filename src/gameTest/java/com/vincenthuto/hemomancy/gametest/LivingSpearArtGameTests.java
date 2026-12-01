package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLuxRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLunge;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Living Spear on weapon arts (stage 2, 2026-11-30) with a real player: it takes both hands, so the off-hand item
 * stays in its slot refused; a thrust reaches down the look and spares a body beside it; its weapon-art hits still feed
 * and burst the Lux meter; and its use is still its own, the lunge starting on release.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingSpearArtGameTests {
	private static final String EMPTY = "empty";
	private static final double HUSK_HEALTH = 300.0D;

	private LivingSpearArtGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, standing at the room's middle facing north (yaw 180), the Spear in hand. */
	private static ServerPlayer wield(GameTestHelper helper, CapturedPlayer captured) {
		ServerPlayer player = captured.player;
		MovesetFixtures.prepare(player, 2_000.0D, null);
		Vec3 stand = MovesetFixtures.feet(helper, 10.5D, 7.5D);
		player.setPos(stand.x, stand.y, stand.z);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		player.setXRot(0.0F);
		player.setOldPosAndRot();
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_spear.get()));
		return player;
	}

	private static Husk dummy(GameTestHelper helper, double x, double z) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, x, z);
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

	// ── Both hands ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theSpearLocksTheOffHandAndLeavesTheShieldInItsSlot(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured);
			ItemStack shield = new ItemStack(Items.SHIELD);
			player.setItemInHand(InteractionHand.OFF_HAND, shield);
			ItemStack before = shield.copy();
			helper.assertTrue(TwoHandLock.locked(player), "the Spear left a hand free");
			InteractionResult click = CommonHooks.onItemRightClick(player, InteractionHand.OFF_HAND);
			helper.assertTrue(click != null, "the busy off hand's right click was not refused");
			player.startUsingItem(InteractionHand.OFF_HAND);
			helper.assertTrue(!player.isUsingItem(), "the shield was raised in a hand the Spear took");
			helper.assertTrue(player.getOffhandItem() == shield && ItemStack.matches(shield, before),
					"the off-hand shield was moved or changed");
		}
		helper.succeed();
	}

	// ── The thrust ──

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aThrustHitsTheBodyInLineAndSparesTheOneBeside(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured);
		Husk inLine = dummy(helper, 10.5D, 4.5D);
		Husk beside = dummy(helper, 12.5D, 5.5D);
		WeaponArtService.press(player);
		helper.assertTrue(LivingSpearArtRules.THRUST_ONE.id().equals(WeaponArtService.playing(player)),
				"a press did not start the first thrust");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the thrust is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(hurt(inLine), "the body down the look was not hit");
					helper.assertTrue(!hurt(beside), "the thrust struck a body beside its line");
					inLine.discard();
					beside.discard();
					captured.close();
				})
				.thenSucceed();
	}

	// ── The Lux meter ──

	/** A weapon-art hit on a lit body fills the meter by what it dealt. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aThrustOnALitBodyChargesTheLuxMeter(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured);
		Husk lit = dummy(helper, 10.5D, 4.5D);
		SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, LivingSpearLuxRules.ILLUMINATION_TICKS);
		WeaponArtService.press(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(lit),
						"the thrust has not landed"))
				.thenExecute(() -> {
					float charge = LivingSpearItem.getLuxCharge(player.getMainHandItem());
					helper.assertTrue(charge > 0.0F, "a weapon-art hit on a lit body did not charge the Lux meter");
					lit.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** With the meter full, a weapon-art hit on a lit body bursts it: the meter empties, and a body near it burns and lights. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aThrustOnALitBodyBurstsAFullLuxMeter(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = wield(helper, captured);
		LivingSpearItem.setLuxCharge(player.getMainHandItem(), LivingSpearLuxRules.DAMAGE_THRESHOLD);
		Husk lit = dummy(helper, 10.5D, 4.5D);
		// Two blocks beside the struck body: outside the thrust's line, inside the burst.
		Husk near = dummy(helper, 12.5D, 4.5D);
		SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, LivingSpearLuxRules.ILLUMINATION_TICKS);
		WeaponArtService.press(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(lit),
						"the thrust has not landed"))
				.thenExecute(() -> {
					helper.assertTrue(LivingSpearItem.getLuxCharge(player.getMainHandItem()) == 0.0F,
							"the full Lux meter was not spent by the weapon-art hit");
					helper.assertTrue(hurt(near) && SchoolStates.has(near, SchoolState.ILLUMINATED),
							"the Lux burst did not strike and light the body beside the struck one");
					lit.discard();
					near.discard();
					captured.close();
				})
				.thenSucceed();
	}

	// ── The lunge ──

	/** The Spear's use is its own: holding it is no weapon-art move, and letting go after a charge starts the lunge. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theLungeStillStartsOnRelease(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = wield(helper, captured);
			ItemStack spear = player.getMainHandItem();
			try {
				spear.use(player.level(), player, InteractionHand.MAIN_HAND);
				helper.assertTrue(player.isUsingItem() && player.getUseItem() == spear, "the Spear's use did not start its hold");
				helper.assertTrue(!WeaponArtService.busy(player), "holding the Spear's use started a weapon-art move");
				// Let go after twelve ticks of charge (the lunge needs ten).
				spear.getItem().releaseUsing(spear, player.level(), player, spear.getUseDuration(player) - 12);
				helper.assertTrue(player.isAutoSpinAttack(), "letting go of a charged hold did not start the lunge");
				helper.assertTrue(!WeaponArtService.busy(player), "the lunge started a weapon-art move");
			} finally {
				player.stopUsingItem();
				LivingSpearLunge.logout(player);
			}
		}
		helper.succeed();
	}
}
