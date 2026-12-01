package com.vincenthuto.hemomancy.gametest;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Living Blade on weapon arts (stage 2, 2026-11-30) with a real player who flicks it out of the Staff with G: an
 * unleashed cut through two bodies pays the unleashed price once, not once per body; the unleashed cut, a full-strength
 * weapon-art hit, still ruptures three Pressure while a tame cut never does (BM-151); and the Blade's use still unleashes
 * and rests it, swapping its moveset, without starting a move. The player stands at (10.5, 7.5) facing +z; the bodies
 * are armourless, still Vindicators in front of the cut.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingBladeArtGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final double EPSILON = 0.01D;
	/** The Blade's attack damage (ItemInit registers it with 3): its unleashed price and the Living tools' rolled price. */
	private static final double BLADE_DAMAGE = 3.0D;
	private static final double UNLEASHED_PRICE = BLADE_DAMAGE * LivingBladeArtRules.UNLEASHED_PRICE_PER_DAMAGE;
	private static final double ROLLED_PRICE = BLADE_DAMAGE * 25.0D;

	private LivingBladeArtGameTests() {
	}

	// ── Fixtures ──

	/** A still, armourless body at {@code feet}, slow to kill. */
	private static Vindicator body(GameTestHelper helper, Vec3 feet) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		body.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		body.setHealth(300.0F);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static boolean hurt(LivingEntity body) {
		return body.getHealth() < body.getMaxHealth();
	}

	/** Active blood, Animus set at the Cradle, the Blade grafted, the Staff in hand, G pressed: the tame Blade out. */
	private static ItemStack flick(GameTestHelper helper, ServerPlayer player) {
		prepare(player, BLOOD, null);
		learn(player, LivingStaffWeaponFormRules.CONJURE_BLADE);
		cradle(player, EnumBloodTemper.ANIMUS, "");
		holdStaff(player);
		helper.assertTrue(FormFlick.press(player), "G did not flick out the Blade");
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(held.is(ItemInit.living_blade.get()) && Moveset.formOut(player), "G flicked out " + held + ", not the Blade");
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 10.5D).add(0.0D, 1.0D, 0.0D));
		player.setOnGround(true);
		return held;
	}

	private static void pressure(ServerPlayer player, LivingEntity body, int levels) {
		SchoolStates.apply(player, body, SchoolState.PRESSURE, SchoolState.PRESSURE.duration);
		SchoolStates.setLevels(body, SchoolState.PRESSURE, levels);
	}

	// ── The price: the unleashed heal, extra wound and blood answer the move once ──

	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void anUnleashedCutThroughTwoBodiesPaysItsPriceOnce(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack blade = flick(helper, player);
		blade.use(player.level(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(LivingBladeItem.isUnleashed(player.getMainHandItem()), "the Blade's use did not unleash it");
		// Both well inside the unleashed cut's 110-degree, 3.5-block arc, one to either side of the look.
		Vindicator one = body(helper, feet(helper, 10.0D, 9.0D));
		Vindicator two = body(helper, feet(helper, 11.0D, 9.0D));
		double[] blood = new double[1];
		helper.startSequence()
				.thenExecute(() -> {
					blood[0] = HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					WeaponArtService.press(player);
					helper.assertTrue(LivingBladeArtRules.UNLEASHED_FOREHAND.id().equals(WeaponArtService.playing(player)),
							"the press played " + WeaponArtService.playing(player) + ", not the unleashed forehand");
				})
				.thenWaitUntil(() -> helper.assertTrue(hurt(one) && hurt(two), "the cut has not landed on both bodies"))
				.thenExecute(() -> {
					double spent = blood[0] - HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					helper.assertTrue(spent >= UNLEASHED_PRICE - EPSILON, "the unleashed cut cost " + spent + " mL, under its price");
					helper.assertTrue(spent <= UNLEASHED_PRICE + ROLLED_PRICE + EPSILON,
							"a cut through two bodies cost " + spent + " mL, more than one move's price");
					captured.close();
				})
				.thenSucceed();
	}

	// ── The finisher: only the unleashed cut ruptures three Pressure (BM-151), through a weapon-art strike ──

	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void theUnleashedCutRupturesThreePressureAndTheTameCutDoesNot(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack blade = flick(helper, player);
		helper.assertTrue(!LivingBladeItem.isUnleashed(blade), "the flicked Blade came out unleashed");
		Vindicator tame = body(helper, feet(helper, 10.5D, 9.0D));
		pressure(player, tame, 3);
		Vindicator[] pressed = new Vindicator[1];
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(tame), "the tame cut has not landed"))
				.thenExecute(() -> {
					helper.assertTrue(SchoolStates.levels(tame, SchoolState.PRESSURE) >= 3, "a tame Blade ruptured three Pressure");
					tame.discard();
					player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
					helper.assertTrue(LivingBladeItem.isUnleashed(player.getMainHandItem()), "the Blade's use did not unleash it");
					pressed[0] = body(helper, feet(helper, 10.5D, 9.0D));
					pressure(player, pressed[0], 3);
					WeaponArtService.press(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(hurt(pressed[0]), "the unleashed cut has not landed"))
				.thenExecute(() -> {
					// The rupture spends the Pressure it pays off; the extra wound the unleashed cut adds lands on the same
					// attack, so it neither ruptures again nor lays Pressure back.
					helper.assertTrue(!SchoolStates.has(pressed[0], SchoolState.PRESSURE),
							"the unleashed weapon-art cut left three Pressure unruptured");
					captured.close();
				})
				.thenSucceed();
	}

	// ── The use: still the unleash, never a weapon-art move ──

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void theBladesUseStillTogglesUnleashed(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack blade = flick(helper, player);
		WeaponArtItem art = (WeaponArtItem) blade.getItem();
		helper.assertTrue(art.moveset(blade) == LivingBladeArtRules.TAME_SET, "the tame Blade did not swing its tame cuts");
		blade.use(player.level(), player, InteractionHand.MAIN_HAND);
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(LivingBladeItem.isUnleashed(held), "the Blade's use did not unleash it");
		helper.assertTrue(!WeaponArtService.busy(player), "the Blade's use started a weapon-art move");
		helper.assertTrue(art.moveset(held) == LivingBladeArtRules.UNLEASHED_SET, "the unleashed Blade kept its tame cuts");
		held.use(player.level(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(!LivingBladeItem.isUnleashed(player.getMainHandItem()), "the Blade's second use did not rest it");
		helper.assertTrue(!WeaponArtService.busy(player), "the Blade's second use started a weapon-art move");
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(LivingBladeArtRules.FOREHAND.id().equals(WeaponArtService.playing(player)),
							"a press with the rested Blade played " + WeaponArtService.playing(player));
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the tame forehand is still playing"))
				.thenExecute(captured::close)
				.thenSucceed();
	}
}
