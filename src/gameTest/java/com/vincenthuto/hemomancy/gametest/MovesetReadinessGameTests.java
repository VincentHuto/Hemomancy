package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Every fallback is visible (the owner's decision, 2026-11-27). Each school move that can decline reports, through
 * {@link Moveset#readiness}, that it cannot answer with its reason in the matching condition and that it answers
 * otherwise, read by the rule its press or claim uses; and a press or hold that falls to plain blood shows only plain
 * blood's look: the rush's cue, the plain block, never a cue of the school move that did not answer.
 *
 * <p>The caster is a captured player who is never ticked, so footing is set by hand. Light is never read the tick it was
 * placed: a shade case waits until it has settled. The cases that read cues put the caster in the level's player list
 * (cues go to players near them) and have their own batch; they count only cues on the caster or at its place.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetReadinessGameTests {
	private static final String EMPTY = "empty";
	private static final String CUE_BATCH = "moveset_fallback_cues";
	private static final double BLOOD = 4_000.0D;
	private static final Vec3 EAST = new Vec3(1.0D, 0.0D, 0.0D);

	private MovesetReadinessGameTests() {
	}

	// ── Reading ──

	/** {@code slot} answered by {@code owner}, ready when {@code reason} is null, otherwise not ready for {@code reason}. */
	private static void reads(GameTestHelper helper, ServerPlayer player, MovesetSlot slot, String owner, String reason) {
		String answering = Moveset.answering(player, slot).map(BloodManipulation::getName).orElse("plain blood");
		helper.assertTrue(owner.equals(answering), slot + " is answered by " + answering + ", not " + owner);
		MoveReadiness readiness = Moveset.readiness(player, slot);
		if (reason == null) helper.assertTrue(readiness.ready(), owner + " is not ready: " + readiness);
		else helper.assertTrue(!readiness.ready() && reason.equals(readiness.reason()), owner + " reads " + readiness + ", not " + reason);
	}

	/** The cues sent about the caster: on its body, or drawn from where it stands. */
	private static List<Form> cuesOn(CapturedPlayer captured, Vec3 at) {
		ServerPlayer player = captured.player;
		return captured.sent(ManipulationVisualPacket.class).stream()
				.filter(cue -> cue.entityId() == player.getId() || cue.entityId() < 0 && cue.from().distanceTo(at) < 4.0D)
				.map(ManipulationVisualPacket::form).toList();
	}

	private static void standStill(ServerPlayer player, Vec3 feet, float yaw, float pitch, boolean onGround) {
		player.setPos(feet.x, feet.y, feet.z);
		player.setDeltaMovement(Vec3.ZERO);
		player.setYRot(yaw);
		player.setXRot(pitch);
		player.setYHeadRot(yaw);
		player.setYBodyRot(yaw);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
		player.setOnGround(onGround);
	}

	private static Husk husk(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	// ── Tenebris: the step and the slip need shade ──

	/** The usual room sealed in blackstone, so no light reaches inside. Every block stays inside the template. */
	private static void darkRoom(GameTestHelper helper) {
		clear(helper);
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 21; x++) {
			for (int z = 0; z <= 15; z++) {
				level.setBlock(at(helper, x, 6, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
				if (x == 0 || x == 21 || z == 0 || z == 15) {
					for (int y = 0; y <= 5; y++) level.setBlock(at(helper, x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
				}
			}
		}
	}

	/** The usual room on a glowstone floor: every place a body stands is lit well over shade. */
	private static void litRoom(GameTestHelper helper) {
		clear(helper);
		for (int x = 0; x <= 20; x++) {
			for (int z = 0; z <= 14; z++) helper.getLevel().setBlock(at(helper, x, 0, z), Blocks.GLOWSTONE.defaultBlockState(), 2);
		}
	}

	private static void tenebris(ServerPlayer player) {
		prepare(player, BLOOD, "blood_eclipse", "blood_eclipse", "blood_rush");
		learn(player, "void_shroud");
		learn(player, "umbral_step");
		holdStaff(player);
	}

	/**
	 * In the light the shade step and the slip read "needs shade"; a press there is plain blood's rush with the rush's
	 * cue and no step's, and a sneaking hold is the plain block with no slip, told once on the action bar.
	 */
	@GameTest(template = EMPTY, batch = CUE_BATCH, timeoutTicks = 100)
	public static void tenebrisInTheLightNeedsShadeAndFallsToPlainBlood(GameTestHelper helper) {
		litRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		tenebris(player);
		Vec3 stand = feet(helper, 10.5D, 4.5D);
		standStill(player, stand, 0.0F, 0.0F, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!TenebrisShade.dark(helper.getLevel(), BlockPos.containing(stand))
						&& !TenebrisShade.dark(helper.getLevel(), BlockPos.containing(stand.add(0.0D, 0.0D, 6.0D))), "the light has not settled"))
				.thenExecute(() -> {
					try {
						reads(helper, player, MovesetSlot.MOVE, "umbral_step", VeilSlip.NEEDS_SHADE);
						reads(helper, player, MovesetSlot.GUARD, "void_shroud", VeilSlip.NEEDS_SHADE);
						captured.payloads.clear();
						captured.chat.clear();
						MoveService.press(player, Vec3.ZERO);
						List<Form> cues = cuesOn(captured, stand);
						helper.assertTrue(cues.contains(Form.RUSH), "the fallback press showed no rush: " + cues);
						helper.assertTrue(!cues.contains(Form.SHADE_STEP) && !cues.contains(Form.VEIL_SLIP), "the fallback press showed the step: " + cues);
						helper.assertTrue(!MoveService.rushReady(player), "the fallback press was not the plain rush");
						helper.assertTrue(captured.said().contains("needs shade"), "the fallback press was not explained: " + captured.said());
						captured.payloads.clear();
						raiseGuard(player);
						useTick(player);
						useTick(player);
						helper.assertTrue(GuardService.hasSession(player) && GuardService.guarding(player) && !VeilSlip.up(player),
								"the plain block did not stand in for the slip in the light");
						helper.assertTrue(!cuesOn(captured, stand).contains(Form.VEIL_SLIP), "the fallback hold showed the slip");
						helper.assertTrue(captured.said().contains("Void Shroud: needs shade"), "the fallback hold was not explained: " + captured.said());
					} finally {
						release(player);
						player.setShiftKeyDown(false);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** In shade both answer; after a step the step reads its own rest, swept from the step's cooldown. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void tenebrisInShadeIsReadyAndTheStepRests(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player);
		Vec3 stand = feet(helper, 10.5D, 4.5D);
		standStill(player, stand, 0.0F, 0.0F, true);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(TenebrisShade.dark(helper.getLevel(), BlockPos.containing(stand))
						&& TenebrisShade.dark(helper.getLevel(), BlockPos.containing(stand.add(0.0D, 0.0D, 6.0D))), "the shade has not settled"))
				.thenExecute(() -> {
					try {
						reads(helper, player, MovesetSlot.MOVE, "umbral_step", null);
						reads(helper, player, MovesetSlot.GUARD, "void_shroud", null);
						MoveService.press(player, Vec3.ZERO);
						helper.assertTrue(new ShadeStepMove().readyIn(player) > 0, "the press in shade did not step");
						MoveReadiness rest = Moveset.readiness(player, MovesetSlot.MOVE);
						helper.assertTrue(rest.cooling() && MoveReadiness.COOLING.equals(rest.reason()) && rest.sweep() > 0.0F,
								"the step does not read its rest: " + rest);
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── Flammeus: the Updraft needs footing and rests ──

	/** Off footing the Updraft reads "in the air" and a press is the rush with no jet's cue; on footing it lights and then rests. */
	@GameTest(template = EMPTY, batch = CUE_BATCH, timeoutTicks = 40)
	public static void updraftReadsInTheAirThenCooling(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel()) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "crimson_flame_conjuration", "crimson_flame_conjuration", "blood_rush");
			learn(player, "scalding_updraft");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 7.5D).add(0.0D, 2.0D, 0.0D);
			standStill(player, stand, 0.0F, 0.0F, false);
			reads(helper, player, MovesetSlot.MOVE, "scalding_updraft", MoveReadiness.IN_THE_AIR);
			captured.payloads.clear();
			MoveService.press(player, Vec3.ZERO);
			List<Form> cues = cuesOn(captured, stand);
			helper.assertTrue(cues.contains(Form.RUSH) && !cues.contains(Form.UPDRAFT_LAUNCH), "the press in the air was not plain: " + cues);
			helper.assertTrue(!UpdraftMove.flying(player), "the Updraft lit in the air");

			Vec3 floor = feet(helper, 4.5D, 7.5D);
			standStill(player, floor, 0.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.MOVE, "scalding_updraft", null);
			MoveService.press(player, Vec3.ZERO);
			helper.assertTrue(UpdraftMove.flying(player), "the Updraft did not light on footing");
			// The body is still on its footing (it is never ticked): only the rest stands in the way now.
			player.setOnGround(true);
			MoveReadiness rest = Moveset.readiness(player, MovesetSlot.MOVE);
			helper.assertTrue(rest.cooling() && rest.sweep() > 0.0F, "the Updraft does not read its rest: " + rest);
		}
		helper.succeed();
	}

	// ── Congeatio: the course needs footing, the rampart a face ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseReadsInTheAirOffFooting(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "glacial_grasp", "glacial_grasp");
			learn(player, "glacial_course");
			holdStaff(player);
			standStill(player, feet(helper, 10.5D, 7.5D).add(0.0D, 2.0D, 0.0D), -90.0F, 0.0F, false);
			reads(helper, player, MovesetSlot.MOVE, "glacial_course", MoveReadiness.IN_THE_AIR);
			standStill(player, feet(helper, 10.5D, 7.5D), -90.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.MOVE, "glacial_course", null);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rampartReadsAimAtABlockOverTheSky(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "glacial_grasp", "glacial_grasp");
			learn(player, "glacial_rampart");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
			reads(helper, player, MovesetSlot.GUARD, "glacial_rampart", null);
			standStill(player, stand, 0.0F, -90.0F, true);
			reads(helper, player, MovesetSlot.GUARD, "glacial_rampart", "aim_at_a_block");
		}
		helper.succeed();
	}

	// ── Animus: the slab needs a floor ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabReadsNoFloorOverTheSkyAndRests(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_shot", "blood_shot", "blood_lash", "hematic_riposte");
			learn(player, "hematic_slab");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
			reads(helper, player, MovesetSlot.GUARD, "hematic_slab", null);
			standStill(player, stand, 0.0F, -90.0F, true);
			reads(helper, player, MovesetSlot.GUARD, "hematic_slab", "no_floor");
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
			ManipulationInit.hematic_slab.get().restartCooldown(player);
			MoveReadiness rest = Moveset.readiness(player, MovesetSlot.GUARD);
			helper.assertTrue(rest.cooling(), "the slab does not read its rest: " + rest);
		}
		helper.succeed();
	}

	// ── Ferric: the Retort needs a foe, Recoil something to push ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortReadsNoFoeUntilACreatureIsInReach(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			learn(player, "iron_retort");
			holdStaff(player);
			Vec3 stand = feet(helper, 4.5D, 7.5D);
			standStill(player, stand, -90.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.GUARD, "iron_retort", "no_foe");
			Husk husk = husk(helper, feet(helper, 7.5D, 7.5D));
			try {
				aim(player, stand, husk.getBoundingBox().getCenter());
				reads(helper, player, MovesetSlot.GUARD, "iron_retort", null);
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilReadsNothingToPushUnderTheSky(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			learn(player, "ferric_recoil");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 7.5D);
			standStill(player, stand, 0.0F, -90.0F, true);
			reads(helper, player, MovesetSlot.MOVE, "ferric_recoil", "nothing_to_push");
			// A ceiling two blocks over the head: the dive off it answers.
			helper.getLevel().setBlock(at(helper, 10, 4, 7), Blocks.STONE.defaultBlockState(), 2);
			reads(helper, player, MovesetSlot.MOVE, "ferric_recoil", null);
		}
		helper.succeed();
	}

	// ── Ductilis: the run needs a charged body ──

	/** With no charged body near the look the run reads "no charged body" and a press is the rush; marked, it answers. */
	@GameTest(template = EMPTY, batch = CUE_BATCH, timeoutTicks = 40)
	public static void signalRunReadsNoChargedBodyAndFallsToTheRush(GameTestHelper helper) {
		floor(helper, 30, 8, 14);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel()) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "deadly_gaze", "deadly_gaze", "blood_lash", "blood_rush", "venous_cling");
			learn(player, "saltatory_conduction");
			holdStaff(player);
			Vec3 stand = feet(helper, 1.5D, 7.5D);
			Husk husk = husk(helper, feet(helper, 7.5D, 7.5D));
			try {
				aim(player, stand, stand.add(0.0D, player.getEyeHeight(), 0.0D).add(EAST.scale(30.0D)));
				player.setOnGround(true);
				reads(helper, player, MovesetSlot.MOVE, "saltatory_conduction", SaltatoryRun.NO_CHARGED_BODY);
				captured.payloads.clear();
				MoveService.press(player, EAST);
				List<Form> cues = cuesOn(captured, stand);
				helper.assertTrue(cues.contains(Form.RUSH) && !cues.contains(Form.SALTATORY_STEP), "the press with no node was not plain: " + cues);
				helper.assertTrue(!SaltatoryRun.riding(player), "the run rode with no charged body");
				SchoolHitHelper.charge(null, husk, 1);
				aim(player, stand, stand.add(0.0D, player.getEyeHeight(), 0.0D).add(EAST.scale(30.0D)));
				reads(helper, player, MovesetSlot.MOVE, "saltatory_conduction", null);
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** The sheath reads Sanguine Ward's rest while the ward cools, and answers once it has. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void sheathReadsTheWardsRest(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "deadly_gaze", "deadly_gaze");
			learn(player, "sanguine_ward");
			holdStaff(player);
			standStill(player, feet(helper, 10.5D, 7.5D), 0.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.GUARD, "sanguine_ward", null);
			ManipulationInit.getByName("sanguine_ward").restartCooldown(player);
			MoveReadiness rest = Moveset.readiness(player, MovesetSlot.GUARD);
			helper.assertTrue(rest.cooling() && rest.sweep() > 0.0F, "the sheath does not read the ward's rest: " + rest);
		}
		helper.succeed();
	}

	// ── Mortem: the walk needs ground ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkReadsNoGroundInTheAir(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "insatiable_hunger", "insatiable_hunger");
			learn(player, "gravewalk");
			holdStaff(player);
			standStill(player, feet(helper, 10.5D, 7.5D).add(0.0D, 2.0D, 0.0D), 0.0F, 0.0F, false);
			reads(helper, player, MovesetSlot.MOVE, "gravewalk", "no_ground");
			standStill(player, feet(helper, 10.5D, 7.5D), 0.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.MOVE, "gravewalk", null);
		}
		helper.succeed();
	}

	// ── Lux: the press is always plain; the glide answers a hold in the air ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeReadsHoldInTheAirOnFooting(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "hematic_flare", "hematic_flare");
			learn(player, "radiant_wake");
			holdStaff(player);
			standStill(player, feet(helper, 10.5D, 7.5D), 0.0F, 0.0F, true);
			reads(helper, player, MovesetSlot.MOVE, "radiant_wake", "hold_in_the_air");
			standStill(player, feet(helper, 10.5D, 7.5D).add(0.0D, 3.0D, 0.0D), 0.0F, 0.0F, false);
			reads(helper, player, MovesetSlot.MOVE, "radiant_wake", null);
		}
		helper.succeed();
	}
}
