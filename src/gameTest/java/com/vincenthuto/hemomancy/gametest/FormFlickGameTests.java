package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Weapon forms in the moveset (2026-11-28): G flicks out the weapon form of the Temper set at the Staff Cradle and back,
 * through the service its payload calls ({@code FormFlickPacket} adds only the living-player guard and a two-tick pace).
 * The price (20 mL and a Temper of the form's school, dearer dry, never refused for want of Temper), the free flick
 * back, the ten-tick lockout, and every reason G gives when it cannot answer, as the moveset HUD reads them.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class FormFlickGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 1_000.0D;

	private FormFlickGameTests() {
	}

	/** Active blood, plain blood at the Cradle unless {@code temper} is set, each of {@code forms} known, the Staff in hand. */
	private static IKnownManipulations ready(ServerPlayer player, EnumBloodTemper temper, String... forms) {
		MovesetFixtures.prepare(player, BLOOD, null);
		for (String form : forms) MovesetFixtures.learn(player, form);
		MovesetFixtures.cradle(player, temper, "");
		MovesetFixtures.holdStaff(player);
		return HemoCapabilityAccess.getKnownManipulations(player);
	}

	private static double blood(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
	}

	private static float temper(ServerPlayer player, EnumBloodTemper school) {
		return HemoCapabilityAccess.getBloodTemper(player).get(school);
	}

	/** From the open grip: G takes out Ferric's Axe for 20 mL and a Ferric Temper, in the weapon grip; ten ticks on it comes back free. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void gFlicksTheCradleTempersFormOutAndBack(GameTestHelper helper) {
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		IKnownManipulations known = ready(player, EnumBloodTemper.FERRIC, "conjure_axe");
		known.setStaffGrip(StaffGrip.OPEN);
		float ferric = temper(player, EnumBloodTemper.FERRIC);
		long[] flickedAt = {0L};
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(FormFlick.press(player), "G did not flick the Axe out");
					flickedAt[0] = player.level().getGameTime();
					helper.assertTrue(player.getMainHandItem().is(ItemInit.living_axe.get()) && Moveset.formOut(player),
							"G flicked out " + player.getMainHandItem() + ", not Ferric's Axe");
					helper.assertTrue(known.getStaffGrip() == StaffGrip.WEAPON, "the form came out of the open grip into it");
					helper.assertTrue(BLOOD - blood(player) == FormFlickRules.FLICK_ML,
							"the flick out cost " + (BLOOD - blood(player)) + " mL, not " + FormFlickRules.FLICK_ML);
					helper.assertTrue(Math.abs(ferric - temper(player, EnumBloodTemper.FERRIC) - FormFlickRules.FLICK_TEMPER) < 1.0E-4F,
							"the flick out did not burn one Ferric Temper");
					// Inside the lockout G answers neither way, and the HUD sweeps what is left of it.
					helper.assertTrue(!FormFlick.press(player), "G flicked again inside the lockout");
					MoveReadiness locked = FormFlick.readiness(player);
					helper.assertTrue(!locked.ready() && FormFlickRules.LOCKED.equals(locked.reason()) && locked.cooling(),
							"the lockout reads " + locked);
				})
				.thenWaitUntil(() -> helper.assertTrue(player.level().getGameTime() - flickedAt[0] >= FormFlickRules.LOCKOUT_TICKS,
						"the lockout is still running"))
				.thenExecute(() -> {
					helper.assertTrue(FormFlick.readiness(player).ready(), "G is not ready once the lockout ran out");
					double before = blood(player);
					helper.assertTrue(FormFlick.press(player), "G did not flick back to the Staff");
					helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get()) && Moveset.weaponGrip(player),
							"the flick back did not land on the Staff in the weapon grip");
					helper.assertTrue(blood(player) == before, "the flick back cost blood");
				})
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Dry of Ferric Temper the flick still answers, dearer: Temper never refuses. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aDryFlickCostsMoreButIsNeverRefused(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ready(player, EnumBloodTemper.FERRIC, "conjure_axe");
			HemoCapabilityAccess.getBloodTemper(player).set(EnumBloodTemper.FERRIC, 0.0F, TemperRules.MAX_CAP);
			helper.assertTrue(FormFlick.press(player), "a flick dry of Temper was refused");
			double paid = BLOOD - blood(player);
			helper.assertTrue(paid > FormFlickRules.FLICK_ML, "a dry flick cost " + paid + " mL, no more than a fed one");
		}
		helper.succeed();
	}

	/**
	 * Each reason G gives, as the HUD reads it ({@link FormFlick#readiness}) and as the press refuses: no Temper set (plain
	 * blood), the form not yet grafted (named), Mortem's form not yet the player's (never named), no Staff in hand; a
	 * form out is always ready to go back.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void eachReasonGCannotAnswer(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = ready(player, null);
			refused(helper, player, FormFlickRules.NO_TEMPER);
			known.setMovesetTemper(EnumBloodTemper.ANIMUS);
			refused(helper, player, "flick_graft_blade");
			known.setMovesetTemper(EnumBloodTemper.MORTEM);
			refused(helper, player, FormFlickRules.VEILED);
			helper.assertTrue(!FormFlickRules.VEILED.contains("sickle"), "Mortem's reason names its form");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			refused(helper, player, FormFlickRules.NO_STAFF);
			// Vesper's memory taught, Mortem's form answers.
			MovesetFixtures.learn(player, "conjure_sickle");
			MovesetFixtures.holdStaff(player);
			helper.assertTrue(FormFlick.readiness(player).ready(), "G is not ready with the Sickle learned");
			helper.assertTrue(FormFlick.press(player) && player.getMainHandItem().is(ItemInit.living_sickle.get()),
					"G did not flick out Mortem's Sickle");
			FormFlick.logout(player);
			known.setMovesetTemper(null);
			helper.assertTrue(FormFlick.readiness(player).ready(), "a form out cannot go back once the Cradle is plain blood");
		}
		helper.succeed();
	}

	private static void refused(GameTestHelper helper, ServerPlayer player, String reason) {
		MoveReadiness readiness = FormFlick.readiness(player);
		helper.assertTrue(!readiness.ready() && reason.equals(readiness.reason()), "G reads " + readiness + ", not " + reason);
		ItemStack held = player.getMainHandItem().copy();
		double before = blood(player);
		helper.assertTrue(!FormFlick.press(player), "G answered with " + reason);
		helper.assertTrue(ItemStack.isSameItemSameComponents(held, player.getMainHandItem()) && blood(player) == before,
				"a refused G changed the hand or took blood (" + reason + ")");
	}
}
