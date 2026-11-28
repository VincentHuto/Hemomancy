package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.entity.projectile.BloodShotEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CruorJavelinEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinLight;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinThrowRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;


import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;
import java.util.List;

/**
 * Blood moveset, stage 1 (Task 6, the families): Blood Shot is one entry whose heavy fires the shot on a quick release,
 * lobs the Hematic Mortar at full charge and raises the Sanguine Halo on the accent, each only once its form is
 * unlocked; the Ferric family fills the heavy and the guard from one entry and falls back to plain blood without its
 * forms; a click on the caster's own stuck Cruor Javelin takes it back. Driven through the Staff's own use, use tick
 * and stop, the way vanilla drives them.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetFamilyGameTests {
	private static final String EMPTY = "empty";

	private MovesetFamilyGameTests() {
	}

	// ── Fixtures ──

	private static List<BloodShotEntity> shots(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(BloodShotEntity.class, new AABB(player.blockPosition()).inflate(24.0D),
				shot -> shot.getOwner() == player);
	}

	// ── Blood Shot ──

	/** A quick press and release fires the plain shot, paid by Blood Shot itself; with no Halo the accent does nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void quickReleaseFiresAShot(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "blood_shot", "blood_shot");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			pressStaff(player);
			helper.assertTrue(MovesetHolds.holding(player) && MovesetHolds.held(player) == MovesetSlot.HEAVY,
					"a weapon-grip press opened no heavy");
			for (int i = 0; i < 3; i++) useTick(player);
			helper.assertTrue("blood_shot".equals(sessionOf(player)), "the heavy is not Blood Shot's charge: " + sessionOf(player));
			helper.assertTrue(blood(player) == 4_000.0D, "the charge itself cost blood: " + blood(player));
			helper.assertTrue(!SculptingSessions.current(player).sculpting().accent(player), "the accent raised a Halo not yet unlocked");
			helper.assertTrue(shots(helper, player).isEmpty(), "a shot left before the release");
			release(player);
			List<BloodShotEntity> fired = shots(helper, player);
			try {
				helper.assertTrue(fired.size() == 1, "a quick release fired " + fired.size() + " shots");
				helper.assertTrue(fired.getFirst().visualForm() == 0, "the quick shot is not the plain shot: form " + fired.getFirst().visualForm());
				helper.assertTrue(blood(player) < 4_000.0D, "the shot was not paid");
				helper.assertTrue(SculptingSessions.current(player) == null && !MovesetHolds.holding(player), "the hold outlived its release");
			} finally {
				fired.forEach(Entity::discard);
			}
		}
		helper.succeed();
	}

	/** Held to full charge with the Mortar unlocked, the release lobs the Mortar through its own cast. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void fullChargeLobsTheMortarWhenUnlocked(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "blood_shot", "blood_shot", "hematic_mortar");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			pressStaff(player);
			BloodManipulation mortar = ManipulationInit.hematic_mortar.get();
			for (int i = 0; i < mortar.getRequiredChargeTicks() + 2; i++) useTick(player);
			helper.assertTrue("blood_shot".equals(sessionOf(player)), "the charge did not hold: " + sessionOf(player));
			release(player);
			List<BloodShotEntity> fired = shots(helper, player);
			try {
				helper.assertTrue(fired.size() == 1, "a full charge fired " + fired.size() + " shots");
				helper.assertTrue(fired.getFirst().visualForm() == 2, "a full charge did not lob the Mortar: form " + fired.getFirst().visualForm());
				helper.assertTrue(mortar.isOnCooldown(player), "the Mortar's own cooldown did not start");
				helper.assertTrue(!ManipulationInit.blood_shot.get().isOnCooldown(player), "the Mortar spent the plain shot's cooldown");
			} finally {
				fired.forEach(Entity::discard);
			}
		}
		helper.succeed();
	}

	/** The accent during the hold raises the Sanguine Halo once it is unlocked, and the charge goes on. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void accentRaisesTheHaloWhenUnlocked(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "blood_shot", "blood_shot", "sanguine_halo");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			pressStaff(player);
			for (int i = 0; i < 2; i++) useTick(player);
			SculptingSessions.Session session = SculptingSessions.current(player);
			helper.assertTrue(session != null && session.sculpting().takesAccent(), "the charge takes no accent");
			helper.assertTrue(session.sculpting().accent(player), "the accent was refused");
			List<BloodShotEntity> orbiting = helper.getLevel().getEntitiesOfClass(BloodShotEntity.class,
					new AABB(player.blockPosition()).inflate(8.0D), shot -> shot.isOrbitingFor(player.getUUID()));
			try {
				helper.assertTrue(orbiting.size() == 5, "the Halo raised " + orbiting.size() + " shots, not five");
				helper.assertTrue(ManipulationInit.sanguine_halo.get().isOnCooldown(player), "the Halo's own cooldown did not start");
				useTick(player);
				helper.assertTrue("blood_shot".equals(sessionOf(player)), "the accent ended the charge");
			} finally {
				release(player);
				shots(helper, player).forEach(Entity::discard);
				orbiting.forEach(Entity::discard);
			}
		}
		helper.succeed();
	}

	// ── Ferric ──

	/** Sanguine Magnetism with Spikes unlocked: a plain hold runs the family's heavy, a sneaking hold the plain block. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void ferricKitFillsHeavyAndGuardFromOneEntry(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "sanguine_magnetism", "sanguine_magnetism", "ferric_spikes", "ferric_rampart");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Vec3 floor = Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D);
			aim(player, stand, floor);
			pressStaff(player);
			useTick(player);
			helper.assertTrue("sanguine_magnetism".equals(sessionOf(player)), "the plain hold did not run the family's heavy: " + sessionOf(player));
			release(player);
			helper.getLevel().getEntitiesOfClass(com.vincenthuto.hemomancy.common.entity.summon.EntityIronPillar.class, new AABB(stand, stand).inflate(24.0D)).forEach(Entity::discard);

			player.setShiftKeyDown(true);
			aim(player, stand, floor);
			pressStaff(player);
			helper.assertTrue(MovesetHolds.held(player) == MovesetSlot.GUARD, "a sneaking press is not the guard");
			useTick(player);
			helper.assertTrue(!"ferric_rampart".equals(sessionOf(player)), "the sneaking hold still raised the swept iron wall");
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService.hasSession(player),
					"with the Retort unknown the plain block did not answer the guard");
			release(player);
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	/** Sanguine Magnetism with neither form unlocked: the heavy is the family's pillar, and the guard plain blood's block. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void ferricKitWithoutFormsFallsBackToPlainBlood(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "sanguine_magnetism", "sanguine_magnetism", "blood_lash");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 3, 2)));
			helper.assertTrue(Moveset.held(player, MovesetSlot.HEAVY).map(selected -> selected.manipulation().getName())
					.orElse("").equals("sanguine_magnetism"), "without its forms the family's heavy is not its pillar");
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).isEmpty(), "without the Retort the family's guard is still a held move");
		}
		helper.succeed();
	}

	// ── Cruor Javelin ──

	/** A click with the crosshair on the caster's own stuck javelin takes it back, for half its blood. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void clickOnOwnJavelinRecallsIt(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "cruor_javelin", "cruor_javelin");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Vec3 floor = Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D);
		aim(player, stand, floor);
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
		double paid = 40.0D;
		CruorJavelinEntity javelin = CruorJavelinEntity.thrown(helper.getLevel(), player, player.getEyePosition(),
				CruorJavelinThrowRules.STAGES, paid);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(javelin.isAlive() && javelin.stuck(), "the javelin has not stuck in the floor"))
				.thenExecute(() -> {
					try {
						aim(player, stand, javelin.position());
						helper.assertTrue(Moveset.weaponGrip(player) && !player.isUsingItem(), "the Staff is not held as a weapon");
						helper.assertTrue(CruorJavelinLight.aimed(player) == javelin, "the click does not find the caster's stuck javelin");
						helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof CruorJavelinLight).isPresent(),
								"the light strike is not the recall");
						double before = blood(player);
						helper.assertTrue(MovesetDispatcher.light(player), "the recall was not taken");
						double back = blood(player) - before;
						helper.assertTrue(Math.abs(back - CruorJavelinThrowRules.refund(paid)) < 1.0E-6D,
								"the javelin gave back " + back + " of " + paid);
						helper.assertTrue(!javelin.isAlive(), "the recalled javelin still stands");
						helper.assertTrue(CruorJavelinLight.aimed(player) == null,
								"with no javelin in the look, the click still finds one to recall");
					} finally {
						if (javelin.isAlive()) javelin.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}
}
