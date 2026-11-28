package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingService;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.animus.TendonLineSculpting;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;


import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;
import java.util.List;

/**
 * Blood moveset, stage 1 (Task 3, the movement key): a press rushes for Blood Rush's own short price and then cools
 * down; a press still held clings to a touched wall or throws a tendon at an aimed face and hauls along it, and a haul
 * that reaches a wall becomes a cling; the release drops the line, short blood drops the haul, and death, logout or a
 * respawn clear it; an empty hand, a cell hand and the open grip never move. Driven through {@link MoveService} as the
 * payload calls it, with the server's tick of the held latch run by hand and the body moved by its own velocity, since
 * a captured player is not ticked by the level.
 */
@GameTestHolder("cling_validation")
@PrefixGameTestTemplate(false)
public final class MovesetMoveGameTests {
	private static final String EMPTY = "empty";
	/** Flush against the wall's west face (x = 6): the body's half width and a hair. */
	private static final double FLUSH_X = 6.0D - 0.3D - 0.01D;
	private static final double FAR_X = 18.5D;
	private static final double LANE_Z = 8.5D;

	private MovesetMoveGameTests() {
	}

	// ── Fixtures ──

	/** A stone floor at y = 0 over x 0..20, z 0..16, air above, and a stone wall filling x 6..7, y 1..10, z 3..13. */
	private static void room(GameTestHelper helper) {
		for (int x = 0; x <= 20; x++) {
			for (int z = 0; z <= 16; z++) {
				for (int y = 0; y <= 11; y++) {
					boolean wall = x >= 6 && x <= 7 && y >= 1 && y <= 10 && z >= 3 && z <= 13;
					helper.setBlock(new BlockPos(x, y, z), y == 0 || wall ? Blocks.STONE : Blocks.AIR);
				}
			}
		}
	}

	private static Vec3 at(GameTestHelper helper, double x, double y, double z) {
		return Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)).add(x, y, z);
	}

	/**
	 * Active blood, both verbs and each of {@code known} known and equipped, nothing selected, the Living Staff in the
	 * main hand in the weapon grip. Temper is carried.
	 */
	private static void prepare(ServerPlayer player, double blood, String... known) {
		MovesetFixtures.prepare(player, blood, null, known);
		holdStaff(player);
	}

	private static void stand(ServerPlayer player, Vec3 feet, Vec3 lookAt) {
		player.setPos(feet.x, feet.y, feet.z);
		player.setDeltaMovement(Vec3.ZERO);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, lookAt);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
	}

	/** Flush against the wall's west face, looking into it. */
	private static void againstWall(GameTestHelper helper, ServerPlayer player) {
		stand(player, at(helper, FLUSH_X, 1.0D, LANE_Z), at(helper, 6.0D, 2.3D, LANE_Z));
	}

	/** Twelve blocks out from the wall's east face (x = 8), aiming at it. */
	private static void facingFarFace(GameTestHelper helper, ServerPlayer player) {
		stand(player, at(helper, FAR_X, 1.0D, LANE_Z), at(helper, 8.0D, 3.5D, LANE_Z));
	}

	/**
	 * One server tick as the level would run it for this player: the held latch, then the cling, then the body moved
	 * by its own velocity while nothing roots it.
	 */
	private static void step(ServerPlayer player) {
		MoveService.tick(player);
		ClingService.serverTick(player);
		if (!HemoCapabilityAccess.getCling(player).isClinging()) {
			player.move(MoverType.SELF, player.getDeltaMovement());
		}
	}

	/**
	 * What one rush costs this player: {@code rushMl} through Blood Rush's own pulse price, its Temper charge and cost
	 * modifiers included, as every moveset action pays through the memory that owns it.
	 */
	private static double rushPrice(ServerPlayer player) {
		var rush = com.vincenthuto.hemomancy.common.init.ManipulationInit.blood_rush.get();
		double base = MovesetTuning.get().rushMl();
		var charge = com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge.forPulse(player, rush,
				MovesetTuning.get().rushCooldownTicks(), base);
		return base * com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger
				.collect(player, rush, 1.0D, charge).totalMultiplier();
	}

	private static double blood(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
	}

	private static boolean clinging(ServerPlayer player) {
		return HemoCapabilityAccess.getCling(player).isClinging();
	}

	// ── The rush ──

	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void rushCostsTwentyFiveAndCoolsDown(GameTestHelper helper) {
		room(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		double[] before = new double[1];
		double[] rushMl = new double[1];
		helper.startSequence()
				.thenExecute(() -> {
					prepare(player, 4_000.0D, "blood_rush");
					stand(player, at(helper, FAR_X, 1.0D, LANE_Z), at(helper, FAR_X, 1.6D, 1.0D));
					rushMl[0] = rushPrice(player);
					MoveService.press(player, new Vec3(0.0D, 0.0D, -1.0D));
					double spent = 4_000.0D - blood(player);
					helper.assertTrue(Math.abs(spent - rushMl[0]) < 0.01D, "a rush cost " + spent + " mL, not " + rushMl[0]);
					helper.assertTrue(player.getDeltaMovement().horizontalDistance() > 0.5D, "the rush did not move the body");
					helper.assertTrue(!MoveService.rushReady(player), "the rush started no cooldown");
					before[0] = blood(player);
					player.setDeltaMovement(Vec3.ZERO);
					MoveService.press(player, new Vec3(0.0D, 0.0D, -1.0D));
					helper.assertTrue(blood(player) == before[0], "a second press inside the cooldown cost blood");
					helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0D, "a second press inside the cooldown moved");
				})
				.thenWaitUntil(() -> helper.assertTrue(MoveService.rushReady(player), "the rush never cooled down"))
				.thenExecute(() -> {
					rushMl[0] = rushPrice(player);
					MoveService.press(player, new Vec3(0.0D, 0.0D, -1.0D));
					double spent = before[0] - blood(player);
					helper.assertTrue(Math.abs(spent - rushMl[0]) < 0.01D, "the rush after the cooldown cost " + spent + " mL");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rushNeedsBloodRushKnown(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "tendon_line", "venous_cling");
			stand(player, at(helper, FAR_X, 1.0D, LANE_Z), at(helper, FAR_X, 1.6D, 1.0D));
			MoveService.press(player, new Vec3(0.0D, 0.0D, -1.0D));
			helper.assertTrue(blood(player) == 4_000.0D, "a rush without Blood Rush cost blood");
			helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0D, "a rush without Blood Rush moved the body");
		}
		helper.succeed();
	}

	// ── The latch ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void latchAtAWallClings(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "venous_cling", "tendon_line");
			againstWall(helper, player);
			MoveService.latch(player);
			helper.assertTrue(clinging(player), "a latch against a wall did not cling: " + captured.said());
			helper.assertTrue(blood(player) < 4_000.0D, "the root was not paid through Venous Cling");
			helper.assertTrue(!TendonLineSculpting.rooted(player) && !MoveService.holding(player),
					"a latch at a touched wall threw a line as well");
			ClingService.release(player, null);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void latchAtAFarFaceHauls(GameTestHelper helper) {
		room(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		double[] start = new double[1];
		helper.startSequence()
				.thenExecute(() -> {
					prepare(player, 4_000.0D, "tendon_line");
					facingFarFace(helper, player);
					MoveService.latch(player);
					helper.assertTrue(TendonLineSculpting.rooted(player) && MoveService.hauling(player),
							"a latch aimed at a far face threw no line: " + captured.said());
					start[0] = TendonLineSculpting.distanceToAnchor(player);
				})
				.thenExecuteFor(10, () -> step(player))
				.thenExecute(() -> {
					double now = TendonLineSculpting.distanceToAnchor(player);
					helper.assertTrue(now < start[0] - 2.0D, "the haul did not pull the player toward the face: "
							+ start[0] + " -> " + now);
					helper.assertTrue(blood(player) < 4_000.0D - 10.0D, "the throw and the haul were not paid");
					MoveService.release(player);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void haulIntoAWallBecomesACling(GameTestHelper helper) {
		room(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		helper.startSequence()
				.thenExecute(() -> {
					prepare(player, 4_000.0D, "tendon_line", "venous_cling");
					facingFarFace(helper, player);
					MoveService.latch(player);
					helper.assertTrue(MoveService.hauling(player), "no haul to bring into the wall: " + captured.said());
				})
				.thenExecuteFor(60, () -> {
					if (!clinging(player)) step(player);
				})
				.thenExecute(() -> {
					helper.assertTrue(clinging(player), "the haul reached the wall and did not cling: x = "
							+ (player.getX() - at(helper, 0.0D, 0.0D, 0.0D).x));
					helper.assertTrue(!TendonLineSculpting.rooted(player) && !MoveService.holding(player),
							"the line outlived the cling");
					ClingService.release(player, null);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void releaseDropsTheLine(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "tendon_line");
			facingFarFace(helper, player);
			MoveService.latch(player);
			helper.assertTrue(TendonLineSculpting.rooted(player), "no line to drop");
			MoveService.release(player);
			helper.assertTrue(!TendonLineSculpting.rooted(player), "the release left the line rooted");
			helper.assertTrue(!MoveService.holding(player), "the release left the hold");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void shortBloodDropsTheHaul(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "tendon_line");
			facingFarFace(helper, player);
			MoveService.latch(player);
			helper.assertTrue(MoveService.hauling(player), "no haul to run short");
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
			step(player);
			helper.assertTrue(!MoveService.holding(player), "the haul went on with no blood");
			helper.assertTrue(!TendonLineSculpting.rooted(player), "the line stayed rooted with no blood to haul");
			helper.assertTrue(blood(player) >= 0.0D, "the haul took blood below empty");
		}
		helper.succeed();
	}

	// ── Hygiene ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void moveStateClearsOnDeathAndLogout(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "tendon_line", "blood_rush");

			// Logout: the hold and the rush cooldown go.
			facingFarFace(helper, player);
			MoveService.latch(player);
			MoveService.press(player, Vec3.ZERO);
			helper.assertTrue(MoveService.hauling(player) && !MoveService.rushReady(player), "nothing held to clear");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertTrue(!MoveService.holding(player), "a hold outlived the logout");
			helper.assertTrue(MoveService.rushReady(player), "the rush cooldown outlived the logout");
			helper.assertTrue(!TendonLineSculpting.rooted(player), "the line outlived the logout");

			// Death: the next tick of a dead player drops the haul.
			facingFarFace(helper, player);
			MoveService.latch(player);
			helper.assertTrue(MoveService.hauling(player), "no haul to die in");
			player.setHealth(0.0F);
			MoveService.tick(player);
			helper.assertTrue(!MoveService.holding(player) && !TendonLineSculpting.rooted(player),
					"the haul outlived its player's death");
			player.setHealth(player.getMaxHealth());

			// A respawn or a dimension change: the PlayerStateSync resend lets the line go.
			facingFarFace(helper, player);
			MoveService.latch(player);
			helper.assertTrue(MoveService.hauling(player), "no haul to carry across");
			ClingService.resync(player);
			helper.assertTrue(!MoveService.holding(player) && !TendonLineSculpting.rooted(player),
					"the haul outlived a respawn or dimension change");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void emptyHandCannotRush(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "blood_rush", "tendon_line", "venous_cling");
			List<Runnable> hands = List.of(
					() -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY),
					() -> player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.blood_projection.get())),
					() -> {
						player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
						HemoCapabilityAccess.getKnownManipulations(player).setStaffGrip(StaffGrip.OPEN);
					});
			for (Runnable hand : hands) {
				hand.run();
				facingFarFace(helper, player);
				MoveService.press(player, new Vec3(1.0D, 0.0D, 0.0D));
				helper.assertTrue(blood(player) == 4_000.0D, "a refused hand paid for a rush");
				helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0D, "a refused hand rushed");
				MoveService.latch(player);
				helper.assertTrue(!TendonLineSculpting.rooted(player) && !MoveService.holding(player),
						"a refused hand threw a line");
				againstWall(helper, player);
				MoveService.latch(player);
				helper.assertTrue(!clinging(player), "a refused hand clung");
			}
		}
		helper.succeed();
	}
}
