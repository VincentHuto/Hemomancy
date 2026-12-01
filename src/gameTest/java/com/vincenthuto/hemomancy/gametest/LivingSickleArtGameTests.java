package com.vincenthuto.hemomancy.gametest;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleCombatRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleMode;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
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
 * The Living Sickle on weapon arts (stage 2, 2026-11-30) with a real player who flicks it out of the Staff with G: Short
 * Reap's arc adds the execution bonus to a body at a quarter of its health and not to a whole one beside it; Blood Hook
 * swings its own moves, never Short Reap's; sneak and use still cycles the mode (and cuts a swing in flight, so the next
 * press starts the new mode's chain) without raising the Temper's guard; and the plain use is still the spin, not a
 * weapon-art move. The player stands at (10.5, 7.5) facing +z; the bodies are armourless, still Vindicators.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingSickleArtGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final float EPSILON = 0.05F;
	private static final float HP = 300.0F;

	private LivingSickleArtGameTests() {
	}

	// ── Fixtures ──

	/** A still, armourless body at {@code feet}, slow to kill. */
	private static Vindicator body(GameTestHelper helper, Vec3 feet) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		body.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		body.setHealth(HP);
		body.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static float lost(LivingEntity body, float before) {
		return before - body.getHealth();
	}

	/**
	 * Active blood, Mortem set at the Cradle, Vesper's memory taught, the Staff in hand, G pressed: the Sickle out, in
	 * Short Reap.
	 */
	private static ItemStack flick(GameTestHelper helper, ServerPlayer player) {
		prepare(player, BLOOD, null);
		learn(player, LivingStaffWeaponFormRules.CONJURE_SICKLE);
		cradle(player, EnumBloodTemper.MORTEM, "");
		holdStaff(player);
		helper.assertTrue(FormFlick.press(player), "G did not flick out the Sickle");
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(held.is(ItemInit.living_sickle.get()) && Moveset.formOut(player),
				"G flicked out " + held + ", not the Sickle");
		helper.assertTrue(LivingSickleItem.mode(held) == LivingSickleMode.SHORT_REAP, "the Sickle came out in "
				+ LivingSickleItem.mode(held));
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 10.5D).add(0.0D, 1.0D, 0.0D));
		player.setOnGround(true);
		return held;
	}

	/** Sneak and use, as the player cycles the mode. */
	private static void sneakUse(ServerPlayer player, ItemStack sickle) {
		player.setShiftKeyDown(true);
		sickle.use(player.level(), player, InteractionHand.MAIN_HAND);
		player.setShiftKeyDown(false);
	}

	// ── Short Reap's execution ──

	/**
	 * One reap through two bodies, one at a quarter of its health and one whole: the low one loses exactly the execution
	 * bonus more (a flat bonus on the weapon-art hit, read before the hit lands), the whole one nothing extra.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void shortReapsArcExecutesABodyAtAQuarterHealth(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flick(helper, player);
		Vindicator low = body(helper, feet(helper, 9.5D, 9.5D));
		Vindicator whole = body(helper, feet(helper, 11.5D, 9.5D));
		low.setHealth(HP * .25F);
		float[] before = {low.getHealth(), whole.getHealth()};
		helper.assertTrue(LivingSickleCombatRules.executionBonus(before[0], HP) > 0.0F
				&& LivingSickleCombatRules.executionBonus(before[1], HP) == 0.0F, "the fixture's bodies do not straddle the line");
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(LivingSickleArtRules.REAP_CUT.id().equals(WeaponArtService.playing(player)),
							"the press started " + WeaponArtService.playing(player) + ", not the reap");
				})
				// Read in the tick the reap lands on both: a Blood Loss it rolled cannot bleed either yet.
				.thenWaitUntil(() -> helper.assertTrue(lost(low, before[0]) > 0.0F && lost(whole, before[1]) > 0.0F,
						"the reap has not landed on both bodies"))
				.thenExecute(() -> {
					float extra = lost(low, before[0]) - lost(whole, before[1]);
					helper.assertTrue(Math.abs(extra - LivingSickleCombatRules.EXECUTION_BONUS_DAMAGE) < EPSILON,
							"the low body lost " + extra + " more than the whole one, not the execution bonus");
					captured.close();
				})
				.thenSucceed();
	}

	// ── The mode picks the moves ──

	/** No move id is shared between the modes, or within one: the client finds each cue's motion by it. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void bloodHooksMovesetDiffersFromShortReaps(GameTestHelper helper) {
		java.util.Set<String> ids = new java.util.HashSet<>();
		for (WeaponMove move : LivingSickleArtRules.SHORT_REAP_SET.lights()) {
			helper.assertTrue(ids.add(move.id()), "a move id repeats: " + move.id());
			helper.assertTrue(LivingSickleArtRules.BLOOD_HOOK_SET.byId(move.id()).isEmpty(),
					"Blood Hook shares Short Reap's " + move.id());
		}
		for (WeaponMove move : LivingSickleArtRules.BLOOD_HOOK_SET.lights()) {
			helper.assertTrue(ids.add(move.id()), "a move id repeats: " + move.id());
		}
		helper.assertTrue(LivingSickleArtRules.SHORT_REAP_SET.lights().size() == 3
				&& LivingSickleArtRules.BLOOD_HOOK_SET.lights().size() == 2, "the chains are not three reaps and two draws");
		for (var set : java.util.List.of(LivingSickleArtRules.SHORT_REAP_SET, LivingSickleArtRules.BLOOD_HOOK_SET)) {
			helper.assertTrue(set.heavy().isEmpty() && set.channel().isEmpty() && set.guard().isEmpty()
					&& set.movement().isEmpty(), "a Sickle moveset claims an input beyond the click");
		}
		helper.succeed();
	}

	/**
	 * Sneak and use cycles the mode and raises no guard; a reap in flight is cut by the change, and the next press starts
	 * Blood Hook's first draw; a second cycle returns to Short Reap's first reap.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void sneakUseCyclesTheModeAndTheNextPressFollowsIt(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack sickle = flick(helper, player);
			WeaponArtService.press(player);
			helper.assertTrue(LivingSickleArtRules.REAP_CUT.id().equals(WeaponArtService.playing(player)),
					"the first press did not start the reap");
			sneakUse(player, sickle);
			helper.assertTrue(LivingSickleItem.mode(sickle) == LivingSickleMode.BLOOD_HOOK, "sneak and use did not cycle the mode");
			helper.assertTrue(!FormGuard.channelling(player) && !player.isUsingItem(),
					"sneak and use with the Sickle raised the Temper's guard");
			helper.assertTrue(!WeaponArtService.busy(player), "the reap played on into the other mode");
			WeaponArtService.press(player);
			helper.assertTrue(LivingSickleArtRules.HOOK_DRAW.id().equals(WeaponArtService.playing(player)),
					"a press in Blood Hook started " + WeaponArtService.playing(player) + ", not the first draw");
			sneakUse(player, sickle);
			helper.assertTrue(LivingSickleItem.mode(sickle) == LivingSickleMode.SHORT_REAP, "a second cycle did not return");
			WeaponArtService.press(player);
			helper.assertTrue(LivingSickleArtRules.REAP_CUT.id().equals(WeaponArtService.playing(player)),
					"back in Short Reap, a press started " + WeaponArtService.playing(player));
		}
		helper.succeed();
	}

	// ── The use is the Sickle's own ──

	/** The plain use is still Short Reap's spin: it cuts a body beside the reaper and starts no weapon-art move. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theUseStillSpinsAndStartsNoMove(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack sickle = flick(helper, player);
			Vindicator beside = body(helper, feet(helper, 12.5D, 7.5D));
			float before = beside.getHealth();
			sickle.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(lost(beside, before) > 0.0F, "the spin did not cut the body beside the reaper");
			helper.assertTrue(!WeaponArtService.busy(player), "the use started a weapon-art move");
			helper.assertTrue(player.getCooldowns().isOnCooldown(sickle.getItem()), "the spin set no cooldown");
			beside.discard();
		}
		helper.succeed();
	}
}
