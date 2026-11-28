package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetKit;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashTapStrike;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3 (the model): a slot the active family leaves empty is answered by the school move of the
 * family's Temper once it is known, else by plain blood, never by nothing; a guard move that claims nothing at the aim
 * lets the plain block stand in; a school movement's hold ends when the family changes; and a Living weapon form takes
 * its own Temper's movement. The tests that put a stand-in movement move on a registered memory change server-wide
 * state and keep their own batch, putting it back when they end.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetSchoolGameTests {
	private static final String EMPTY = "empty";
	private static final String SCHOOL_FIXTURE = "moveset_school_fixture";

	private MovesetSchoolGameTests() {
	}

	// ── Fixtures ──

	/** A movement move that takes the press and the hold and counts what it was asked. */
	private static final class CountingStep implements MoveStrike {
		int presses;
		int holds;
		int ticks;
		int releases;

		@Override
		public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
			presses++;
			return true;
		}

		@Override
		public boolean hold(ServerPlayer player) {
			holds++;
			return true;
		}

		@Override
		public void tick(ServerPlayer player) {
			ticks++;
		}

		@Override
		public void release(ServerPlayer player) {
			releases++;
		}
	}

	/**
	 * Gives {@code owner} (a memory with no kit of its own) a kit holding {@code step} and makes it {@code temper}'s
	 * school movement for the test; closing takes the kit away and puts back the owner registered before, if any.
	 */
	private static Restore schoolStep(EnumBloodTemper temper, BloodManipulation owner, MoveStrike step) {
		Optional<BloodManipulation> before = Moveset.schoolOwner(temper, MovesetSlot.MOVE);
		owner.setKit(() -> MovesetKit.of().move(() -> step).build());
		Moveset.registerSchool(temper, MovesetSlot.MOVE, owner);
		return () -> {
			owner.setKit(null);
			before.ifPresent(previous -> Moveset.registerSchool(temper, MovesetSlot.MOVE, previous));
		};
	}

	/** Puts server-wide state back when a test ends. */
	@FunctionalInterface
	private interface Restore extends AutoCloseable {
		@Override
		void close();
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static ItemStack holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
		return form;
	}

	private static String lightOwner(ServerPlayer player) {
		Optional<LightStrike> light = Moveset.light(player);
		return light.filter(strike -> strike instanceof LashTapStrike).map(strike -> ((LashTapStrike) strike).ownerId())
				.orElse(light.isPresent() ? "another strike" : "nothing");
	}

	// ── School slots ──

	/** Crimson Flame active, Searing Lash known and not carried: the tap is the Searing tap, Flammeus's school light. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolLightAnswersWhenAFamilyOfItsTemperIsActive(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "crimson_flame_conjuration", "crimson_flame_conjuration", "blood_lash");
			learn(player, "searing_lash");
			holdStaff(player);
			helper.assertTrue(Moveset.activeTemper(player).filter(temper -> temper == EnumBloodTemper.FLAMMEUS).isPresent(),
					"Crimson Flame did not make Flammeus the active Temper");
			helper.assertTrue("searing_lash".equals(lightOwner(player)), "the light is not the Searing tap: " + lightOwner(player));
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.searing_lash.get()::equals)
					.isPresent(), "Searing Lash is not named as answering the light");
			helper.assertTrue(!HemoCapabilityAccess.getKnownManipulations(player).isManipEquipped(ManipulationInit.searing_lash.get()),
					"the school light had to be carried");
		}
		helper.succeed();
	}

	/** The same family with Searing Lash unknown: the light falls to plain blood's whip tap, and the guard to the plain block. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolSlotFallsToPlainBloodWhenUnknown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "crimson_flame_conjuration", "crimson_flame_conjuration", "blood_lash");
			holdStaff(player);
			helper.assertTrue("blood_lash".equals(lightOwner(player)), "an unknown school light did not fall to the whip: "
					+ lightOwner(player));
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).isEmpty(), "plain blood is named as a school move");

			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			holdStaff(player);
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).isEmpty(), "an unknown ice wall still answers the guard");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(GuardService.hasSession(player) && GuardService.guarding(player),
					"the guard slot fell to nothing instead of the plain block");
			release(player);
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	/** Glacial Grasp active, Glacial Rampart known and not carried: sneak and hold raises the ice wall. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolGuardAnswersForAnotherFamilyOfTheTemper(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			learn(player, "glacial_rampart");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Vec3 floor = Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D);
			aim(player, stand, floor);
			raiseGuard(player);
			helper.assertTrue(MovesetHolds.held(player) == MovesetSlot.GUARD, "a sneaking press is not the guard");
			useTick(player);
			helper.assertTrue("glacial_rampart".equals(sessionOf(player)), "the sneaking hold did not raise the ice wall: "
					+ sessionOf(player));
			helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in while the wall claimed the floor");
			release(player);
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	/** The ice wall aimed at open air claims nothing: the plain block stands in for the same hold (BM-2). */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void plainBlockStandsInWhenTheWallClaimsNothing(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			learn(player, "glacial_rampart");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 6.0D, -2.0D));
			raiseGuard(player);
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).isPresent(), "the ice wall does not answer the guard");
			useTick(player);
			helper.assertTrue(player.isUsingItem(), "the hold let go when the wall claimed nothing");
			helper.assertTrue(GuardService.hasSession(player) && GuardService.guarding(player),
					"the plain block did not stand in for a wall aimed at the air");
			helper.assertTrue("no session".equals(sessionOf(player)), "the wall opened on the air: " + sessionOf(player));

			Vec3 floor = Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D);
			aim(player, stand, floor);
			useTick(player);
			helper.assertTrue("glacial_rampart".equals(sessionOf(player)), "the wall did not take the floor: " + sessionOf(player));
			helper.assertTrue(!GuardService.hasSession(player), "the plain block stayed up once the wall claimed");
			release(player);
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	// ── The movement key ──

	/** A school movement that took the held key ends cleanly when the active family changes to another Temper. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = SCHOOL_FIXTURE)
	public static void schoolMoveEndsWhenTheFamilyChanges(GameTestHelper helper) {
		clear(helper);
		CountingStep step = new CountingStep();
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				Restore school = schoolStep(EnumBloodTemper.CONGEATIO, ManipulationInit.osseous_bloom.get(), step)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp", "hematic_flare");
			learn(player, "osseous_bloom");
			holdStaff(player);
			helper.assertTrue(Moveset.move(player).filter(found -> found == step).isPresent(),
					"Congeatio's school movement does not answer with Glacial Grasp active");
			MoveService.latch(player);
			helper.assertTrue(step.holds == 1 && MoveService.schoolHolding(player), "the school movement did not take the hold");
			MoveService.tick(player);
			helper.assertTrue(step.ticks == 1, "the held school movement was not ticked");

			MovesetFixtures.moveset(player, "hematic_flare");
			MoveService.tick(player);
			helper.assertTrue(step.releases == 1, "the school hold was not released when the family changed");
			helper.assertTrue(!MoveService.schoolHolding(player) && !MoveService.holding(player), "the school hold outlived its family");
			helper.assertTrue(step.ticks == 1, "the old school movement ran under the new family");
			helper.assertTrue(Moveset.move(player).filter(found -> found == step).isEmpty(),
					"Congeatio's school movement still answers with a Lux family active");
			MoveService.release(player);
		}
		helper.succeed();
	}

	/** With the Flail out (a Congeatio form), the movement key asks Congeatio's school movement. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = SCHOOL_FIXTURE)
	public static void weaponFormTakesItsTempersMovement(GameTestHelper helper) {
		clear(helper);
		CountingStep step = new CountingStep();
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				Restore school = schoolStep(EnumBloodTemper.CONGEATIO, ManipulationInit.osseous_bloom.get(), step)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "conjure_flail", "conjure_flail", "blood_rush");
			learn(player, "osseous_bloom");
			holdForm(player, new ItemStack(ItemInit.living_flail.get()), LivingStaffWeaponFormRules.CONJURE_FLAIL);
			helper.assertTrue(Moveset.formOut(player) && MoveService.armed(player), "the flail is not an armed weapon form");
			helper.assertTrue(Moveset.activeTemper(player).filter(temper -> temper == EnumBloodTemper.CONGEATIO).isPresent(),
					"the flail did not make Congeatio the active Temper");
			double before = blood(player);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(step.presses == 1, "the press did not reach Congeatio's school movement");
			helper.assertTrue(blood(player) == before, "plain blood's rush also ran and was paid");
		}
		helper.succeed();
	}
}
