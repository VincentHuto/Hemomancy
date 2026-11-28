package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardTerms;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetKit;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.blood;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.heavy;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.holdStaff;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.learn;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.prepare;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.raiseGuard;

/**
 * Blood moveset, stage 3 (the shared hooks, built once before any school): a school hold that yields hands the key to
 * plain blood's latch; {@code MoveService.plainLatch} says what that latch would take and changes nothing;
 * {@code MoveService.push} moves the body and tells the owner; a press the client guessed as a school move that the server
 * refuses is corrected once and then rushes; work started on the key runs on after it ({@code MovesetTicks}) and ends
 * once; {@code GuardService.meet} gives any guard the plain block's arithmetic at its own terms; school guards run in
 * their bands; {@code ManipulationCombatHelper.untarget} makes a creature forget; the accent reaches any open session
 * that takes it; and a hold's quick release is one window for every family. The tests that lend a memory a kit or put a
 * guard in a band change server-wide state, keep their own batch and put it back.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetHookGameTests {
	private static final String EMPTY = "empty";
	private static final String HOOK_FIXTURE = "moveset_hook_fixture";
	/** Flush against the wall's west face (x = 6): the body's half width and a hair. */
	private static final double FLUSH_X = 6.0D - 0.3D - 0.01D;
	private static final double FAR_X = 18.5D;
	private static final double LANE_Z = 8.5D;

	private MovesetHookGameTests() {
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

	private static void stand(ServerPlayer player, Vec3 feet, Vec3 lookAt) {
		player.setPos(feet.x, feet.y, feet.z);
		player.setDeltaMovement(Vec3.ZERO);
		player.lookAt(EntityAnchorArgument.Anchor.EYES, lookAt);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
		player.setYBodyRot(player.getYRot());
	}

	/** Flush against the wall's west face, looking into it. */
	private static void againstWall(GameTestHelper helper, ServerPlayer player) {
		stand(player, at(helper, FLUSH_X, 1.0D, LANE_Z), at(helper, 6.0D, 2.3D, LANE_Z));
	}

	/** Out in the open east of the wall, looking up at the sky. */
	private static void inTheOpen(GameTestHelper helper, ServerPlayer player) {
		stand(player, at(helper, 14.5D, 1.0D, LANE_Z), at(helper, 14.5D, 30.0D, LANE_Z + 0.1D));
	}

	/** A movement move that counts what it was asked, takes or declines the press, and yields once told to. */
	private static final class CountingStep implements MoveStrike {
		boolean takesPress = true;
		boolean takesHold = true;
		boolean yielding;
		int readyIn;
		int presses;
		int holds;
		int ticks;
		int releases;
		final List<Boolean> predicted = new ArrayList<>();

		@Override
		public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
			presses++;
			this.predicted.add(predicted);
			return takesPress;
		}

		@Override
		public boolean hold(ServerPlayer player) {
			holds++;
			return takesHold;
		}

		@Override
		public boolean yields(ServerPlayer player) {
			return yielding;
		}

		@Override
		public void tick(ServerPlayer player) {
			ticks++;
		}

		@Override
		public void release(ServerPlayer player) {
			releases++;
		}

		@Override
		public int readyIn(ServerPlayer player) {
			return readyIn;
		}
	}

	/** Puts server-wide state back when a test ends. */
	@FunctionalInterface
	private interface Restore extends AutoCloseable {
		@Override
		void close();
	}

	/**
	 * Lends {@code owner} a kit (its own taken aside) and, for a movement kit, makes it {@code temper}'s school movement
	 * for the test; closing puts its own kit and the school owner registered before back.
	 */
	private static Restore lendKit(EnumBloodTemper temper, BloodManipulation owner, MovesetKit kit) {
		Optional<BloodManipulation> before = Moveset.schoolOwner(temper, MovesetSlot.MOVE);
		Optional<MovesetKit> own = owner.getKit();
		owner.setKit(() -> kit);
		if (kit.move().isPresent()) Moveset.registerSchool(temper, MovesetSlot.MOVE, owner);
		return () -> {
			owner.setKit(own.isPresent() ? own::get : null);
			if (kit.move().isPresent()) before.ifPresent(previous -> Moveset.registerSchool(temper, MovesetSlot.MOVE, previous));
		};
	}

	private static Restore schoolStep(CountingStep step) {
		return lendKit(EnumBloodTemper.CONGEATIO, ManipulationInit.osseous_bloom.get(), MovesetKit.of().move(() -> step).build());
	}

	/** Glacial Grasp active (a Congeatio family), Osseous Bloom known as the lent school movement's owner. */
	private static void prepareSchool(ServerPlayer player, String... known) {
		List<String> all = new ArrayList<>(List.of("glacial_grasp"));
		all.addAll(List.of(known));
		prepare(player, 4_000.0D, "glacial_grasp", all.toArray(String[]::new));
		learn(player, "osseous_bloom");
		holdStaff(player);
	}

	private static boolean clinging(ServerPlayer player) {
		return HemoCapabilityAccess.getCling(player).isClinging();
	}

	/** A still zombie {@code dz} blocks along +Z from the player: in front when positive, behind when negative. */
	private static Zombie zombie(GameTestHelper helper, ServerPlayer player, double dz) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.setPos(player.position().add(0.0D, 0.0D, dz));
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	/** Stands the player in the room facing +Z, every yaw agreed. */
	private static void faceSouth(GameTestHelper helper, ServerPlayer player) {
		BlockPos base = helper.absolutePos(new BlockPos(14, 1, 5));
		player.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, 0.0F, 0.0F);
		player.setYHeadRot(0.0F);
		player.setYBodyRot(0.0F);
		player.setOldPosAndRot();
	}

	private static LivingDamageEvent.Pre hit(ServerPlayer player, Zombie zombie, float amount) {
		return new LivingDamageEvent.Pre(player, new DamageContainer(player.damageSources().mobAttack(zombie), amount));
	}

	// ── Yielding, the plain latch, push ──

	/** A school hold that yields at a wall lets go and plain blood's cling roots the same tick. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void aSchoolHoldThatYieldsHandsTheKeyToTheCling(GameTestHelper helper) {
		room(helper);
		CountingStep step = new CountingStep();
		try (CapturedPlayer captured = CapturedPlayer.create(helper); Restore school = schoolStep(step)) {
			ServerPlayer player = captured.player;
			prepareSchool(player, "venous_cling");
			againstWall(helper, player);
			MoveService.latch(player);
			helper.assertTrue(step.holds == 1 && MoveService.schoolHolding(player), "the school movement did not take the hold");
			helper.assertTrue(!clinging(player), "plain blood clung under a school hold");
			MoveService.tick(player);
			helper.assertTrue(step.ticks == 1 && step.releases == 0, "a hold that does not yield was not ticked");
			step.yielding = true;
			MoveService.tick(player);
			helper.assertTrue(step.releases == 1 && step.ticks == 1, "the yielding hold was ticked or not let go");
			helper.assertTrue(!MoveService.schoolHolding(player), "the school still holds the key after yielding");
			helper.assertTrue(clinging(player), "plain blood's cling did not take the key the yield handed back: " + captured.said());
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).size() == 1,
					"the yield did not end the client's guess of the hold once");
			MoveService.release(player);
		}
		helper.succeed();
	}

	/** The plain latch read as a query: a cling at a wall, a tendon at a far face, nothing in the open; nothing changes. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void plainLatchSaysWhatThePlainLatchWouldTake(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "venous_cling", "tendon_line");
			holdStaff(player);
			againstWall(helper, player);
			helper.assertTrue(MoveService.plainLatch(player) == MoveRules.Latch.CLING, "flush against the wall is not a cling");
			stand(player, at(helper, FAR_X, 1.0D, LANE_Z), at(helper, 8.0D, 3.5D, LANE_Z));
			helper.assertTrue(MoveService.plainLatch(player) == MoveRules.Latch.TENDON, "the far face is not a tendon");
			helper.assertTrue(blood(player) == 4_000.0D && !clinging(player) && !MoveService.holding(player),
					"asking what the latch would take changed something");

		}
		// A player who knows only the cling: nothing out in the open, whatever lies beyond the room; at the wall, a cling.
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "venous_cling");
			holdStaff(player);
			inTheOpen(helper, player);
			helper.assertTrue(MoveService.plainLatch(player) == MoveRules.Latch.NONE, "the open floor offers a latch");
		}
		// A player who knows only the line: never a cling.
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "tendon_line");
			holdStaff(player);
			againstWall(helper, player);
			helper.assertTrue(MoveService.plainLatch(player) != MoveRules.Latch.CLING, "an unknown cling is offered");
		}
		helper.succeed();
	}

	/** {@code push} sets the body's motion and tells the owner; told nothing, the server's record moves alone. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void pushMovesTheBodyAndTellsTheOwner(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			inTheOpen(helper, player);
			player.hurtMarked = false;
			Vec3 shove = new Vec3(0.4D, 0.3D, -0.2D);
			MoveService.push(player, shove);
			helper.assertTrue(player.getDeltaMovement().equals(shove) && player.hurtMarked, "the push did not move and tell");
			player.hurtMarked = false;
			Vec3 carried = new Vec3(0.0D, 0.1D, 1.4D);
			MoveService.push(player, carried, false);
			helper.assertTrue(player.getDeltaMovement().equals(carried) && !player.hurtMarked,
					"a push the client already makes was sent anyway");
		}
		helper.succeed();
	}

	// ── The press guessed on the client ──

	/** A press guessed as the school's that the server refuses is corrected once, with the wait, and then rushes. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void aRefusedGuessedSchoolPressIsCorrectedThenRushes(GameTestHelper helper) {
		room(helper);
		CountingStep step = new CountingStep();
		step.takesPress = false;
		step.readyIn = 7;
		try (CapturedPlayer captured = CapturedPlayer.create(helper); Restore school = schoolStep(step)) {
			ServerPlayer player = captured.player;
			prepareSchool(player, "blood_rush");
			inTheOpen(helper, player);
			MoveService.press(player, new Vec3(0.0D, 0.0D, -1.0D), MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(step.presses == 1 && step.predicted.equals(List.of(true)),
					"the school move was not told its press was guessed: " + step.predicted);
			List<MovePressDeclinedPacket> sent = captured.sent(MovePressDeclinedPacket.class);
			helper.assertTrue(sent.size() == 1 && sent.getFirst().readyInTicks() == 7, "the correction was not sent once with the wait: "
					+ sent);
			helper.assertTrue(blood(player) < 4_000.0D && !MoveService.rushReady(player), "the plain rush did not answer the refusal");
			helper.assertTrue(player.hurtMarked, "the rush the client never guessed was not sent");
		}
		helper.succeed();
	}

	/** A press guessed as plain blood, or not guessed, is never corrected; a taken school press is told whether it was guessed. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void onlyARefusedSchoolGuessIsCorrected(GameTestHelper helper) {
		room(helper);
		CountingStep step = new CountingStep();
		try (CapturedPlayer captured = CapturedPlayer.create(helper); Restore school = schoolStep(step)) {
			ServerPlayer player = captured.player;
			prepareSchool(player, "blood_rush");
			inTheOpen(helper, player);
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.SCHOOL);
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.PLAIN);
			helper.assertTrue(step.predicted.equals(List.of(true, false, false)),
					"the school move was told the wrong guess: " + step.predicted);
			helper.assertTrue(blood(player) == 4_000.0D, "a press the school took also rushed");
			step.takesPress = false;
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.PLAIN);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).isEmpty(), "a press not guessed as the school's was corrected");
			helper.assertTrue(blood(player) < 4_000.0D, "the refused press did not fall to the rush");
		}
		helper.succeed();
	}

	/**
	 * A hold the client guessed as the school's that the server does not give the school is corrected once; a school move
	 * ends a guess it no longer carries with one stop; a packet dropped before the service corrects only a school guess;
	 * and a school guess the unarmed key cannot answer is corrected. Nothing is sent for an unguessed latch.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void everyGuessTheServerDoesNotMakeIsCorrected(GameTestHelper helper) {
		room(helper);
		CountingStep step = new CountingStep();
		step.takesHold = false;
		step.readyIn = 3;
		try (CapturedPlayer captured = CapturedPlayer.create(helper); Restore school = schoolStep(step)) {
			ServerPlayer player = captured.player;
			prepareSchool(player, "blood_rush");
			inTheOpen(helper, player);
			MoveService.latch(player, MoveStrike.Prediction.NONE);
			MoveService.release(player);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).isEmpty(), "an unguessed latch was corrected");
			MoveService.latch(player, MoveStrike.Prediction.SCHOOL);
			List<MovePressDeclinedPacket> sent = captured.sent(MovePressDeclinedPacket.class);
			helper.assertTrue(step.holds == 2 && !MoveService.schoolHolding(player), "the school took a hold it refused");
			helper.assertTrue(sent.size() == 1 && sent.getFirst().readyInTicks() == 3,
					"a guessed hold the school did not take was not corrected once: " + sent);
			MoveService.release(player);
			step.takesHold = true;
			MoveService.latch(player, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(MoveService.schoolHolding(player) && captured.sent(MovePressDeclinedPacket.class).size() == 1,
					"a guessed hold the school took was corrected");
			MoveService.release(player);
			// A move the server ends while the client carries it: one stop.
			MoveService.stopGuess(player);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).size() == 2, "stopGuess did not send one stop");
			// A packet dropped before the service (paced, or the player not active) ends a school guess only.
			MoveService.refused(player, MoveStrike.Prediction.PLAIN);
			MoveService.refused(player, MoveStrike.Prediction.NONE);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).size() == 2, "a dropped plain guess was corrected");
			MoveService.refused(player, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).size() == 3, "a dropped school guess was not corrected");
			// The Staff out of hand: the key answers nothing, and a school guess is still ended.
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			int presses = step.presses;
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(step.presses == presses && captured.sent(MovePressDeclinedPacket.class).size() == 4,
					"a school guess the unarmed key could not answer was not corrected");
		}
		helper.succeed();
	}

	/** A school press guessed while the server has the player clinging is corrected; plain blood's leap answers it. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void aSchoolGuessWhileClingingIsCorrected(GameTestHelper helper) {
		room(helper);
		CountingStep step = new CountingStep();
		step.takesHold = false;
		try (CapturedPlayer captured = CapturedPlayer.create(helper); Restore school = schoolStep(step)) {
			ServerPlayer player = captured.player;
			prepareSchool(player, "venous_cling", "blood_rush");
			againstWall(helper, player);
			MoveService.latch(player);
			helper.assertTrue(clinging(player), "plain blood did not cling at the wall: " + captured.said());
			int corrections = captured.sent(MovePressDeclinedPacket.class).size();
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(step.presses == 0, "the school move was asked while clinging");
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).size() == corrections + 1,
					"the guess made while clinging was not corrected");
			helper.assertTrue(!clinging(player), "plain blood's leap did not answer the press: " + captured.said());
			MoveService.release(player);
		}
		helper.succeed();
	}

	// ── Work that outlives the key ──

	/** A ticker runs on after the key comes up, until its work is done, and is told once why it ended. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTickerRunsOnAfterTheKeyAndEndsOnce(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null);
			holdStaff(player);
			int[] ran = new int[1];
			List<MovesetTicks.End> ends = new ArrayList<>();
			MovesetTicks.start(player, "test.count", counting(ran, ends, 3));
			MoveService.release(player);
			for (int tick = 0; tick < 6; tick++) MoveService.tick(player);
			helper.assertTrue(ran[0] == 3, "the ticker did not run three ticks after the key came up: " + ran[0]);
			helper.assertTrue(ends.equals(List.of(MovesetTicks.End.DONE)), "the ticker was not ended once as done: " + ends);
			helper.assertTrue(!MovesetTicks.running(player, "test.count"), "a done ticker still runs");

			ends.clear();
			MovesetTicks.start(player, "test.count", counting(ran, ends, 100));
			MovesetTicks.start(player, "test.count", counting(ran, ends, 100));
			helper.assertTrue(ends.equals(List.of(MovesetTicks.End.STOPPED)), "a replaced ticker was not stopped: " + ends);
			MoveService.moved(player);
			helper.assertTrue(ends.equals(List.of(MovesetTicks.End.STOPPED, MovesetTicks.End.MOVED)),
					"a dimension change did not end the ticker: " + ends);

			ends.clear();
			MovesetTicks.start(player, "test.count", counting(ran, ends, 100));
			MovesetTicks.logout(player);
			helper.assertTrue(ends.equals(List.of(MovesetTicks.End.LOGOUT)), "a logout did not end the ticker: " + ends);

			ends.clear();
			MovesetTicks.start(player, "test.count", counting(ran, ends, 100));
			player.setHealth(0.0F);
			MoveService.tick(player);
			helper.assertTrue(ends.equals(List.of(MovesetTicks.End.DEATH)), "death did not end the ticker: " + ends);
			player.setHealth(player.getMaxHealth());
		}
		helper.succeed();
	}

	private static MovesetTicks.Ticker counting(int[] ran, List<MovesetTicks.End> ends, int limit) {
		ran[0] = 0;
		return new MovesetTicks.Ticker() {
			@Override
			public boolean tick(ServerPlayer player) {
				return ++ran[0] < limit;
			}

			@Override
			public void end(ServerPlayer player, MovesetTicks.End why) {
				ends.add(why);
			}
		};
	}

	// ── The guard's arithmetic ──

	/** {@code meet} takes the caller's share off a frontal hit and charges the caller's price per point. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void meetTakesTheCallersShareAtItsPrice(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null);
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				GuardService.Met met = GuardService.meet(event, player, GuardTerms.plain().share(0.4D).price(3.0D));
				helper.assertTrue(met.met() && Math.abs(met.taken() - 4.0F) < 1.0E-4F, "four points were not taken off: " + met);
				helper.assertTrue(Math.abs(event.getNewDamage() - 6.0F) < 1.0E-4F, "the hit did not land as 6: " + event.getNewDamage());
				helper.assertTrue(Math.abs(4_000.0D - blood(player) - 12.0D) < 1.0E-6D,
						"four points at 3 mL did not cost 12 mL: " + (4_000.0D - blood(player)));
			} finally {
				zombie.discard();
			}
		}
		helper.succeed();
	}

	/** A hit from behind misses a front arc and is met by a whole one; a fall is never met. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void meetReadsTheCallersArcAndTheSourcesNoGuardMeets(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null);
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, -1.5D);
			try {
				LivingDamageEvent.Pre behind = hit(player, zombie, 10.0F);
				helper.assertTrue(GuardService.meet(behind, player, GuardTerms.plain().arc(90.0D)).result() == GuardService.Met.Result.MISSED
						&& behind.getNewDamage() == 10.0F, "a front arc met a hit from behind");
				LivingDamageEvent.Pre around = hit(player, zombie, 10.0F);
				helper.assertTrue(GuardService.meet(around, player, GuardTerms.plain().arc(180.0D)).met()
						&& around.getNewDamage() < 10.0F, "a whole arc did not meet a hit from behind");
				LivingDamageEvent.Pre fall = new LivingDamageEvent.Pre(player,
						new DamageContainer(player.damageSources().fall(), 10.0F));
				helper.assertTrue(!GuardService.meet(fall, player, GuardTerms.plain().arc(180.0D)).met() && fall.getNewDamage() == 10.0F,
						"a fall was met");
			} finally {
				zombie.discard();
			}
		}
		helper.succeed();
	}

	/** A met hit that cannot be paid lands whole and drops the hold. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void meetLetsAnUnpaidHitLandWholeAndDropsTheHold(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			faceSouth(helper, player);
			raiseGuard(player);
			helper.assertTrue(player.isUsingItem(), "the guard hold did not start: " + captured.said());
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(5.0D);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				GuardService.Met met = GuardService.meet(event, player, GuardTerms.plain().share(0.5D).price(10.0D));
				helper.assertTrue(met.result() == GuardService.Met.Result.UNPAID, "an unpaid hit was not reported unpaid: " + met);
				helper.assertTrue(event.getNewDamage() == 10.0F, "an unpaid hit did not land whole: " + event.getNewDamage());
				helper.assertTrue(!player.isUsingItem() && !GuardService.hasSession(player), "the unpaid hold was not dropped");
			} finally {
				zombie.discard();
				player.setShiftKeyDown(false);
			}
		}
		helper.succeed();
	}

	/** Paid by a memory, a met hit is one priced pulse of that memory. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void meetPaidByItsOwnerChargesThatMemorysPulse(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				GuardService.Met met = GuardService.meet(event, player,
						GuardTerms.plain().share(0.4D).price(3.0D).paidBy(ManipulationInit.blood_lash.get()));
				helper.assertTrue(met.met() && met.taken() > 0.0F && event.getNewDamage() < 10.0F,
						"the owner-paid guard took nothing off: " + met + " " + captured.said());
				helper.assertTrue(blood(player) < 4_000.0D, "the owner's pulse cost no blood");
			} finally {
				zombie.discard();
			}
		}
		helper.succeed();
	}

	// ── The defender bands ──

	/** School guards run negate, then reduce, then defer after every other defender, whatever order they joined in. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void guardBandsRunNegateThenReduceThenDefer(GameTestHelper helper) {
		room(helper);
		List<String> order = new ArrayList<>();
		List<Float> seen = new ArrayList<>();
		DamageStages.SchoolGuard defer = event -> {
			order.add("defer");
			seen.add(event.getNewDamage());
		};
		DamageStages.SchoolGuard reduce = event -> {
			order.add("reduce");
			seen.add(event.getNewDamage());
		};
		DamageStages.SchoolGuard negate = event -> {
			order.add("negate");
			seen.add(event.getNewDamage());
		};
		// Registered out of order on purpose: the band decides, not when a guard joined.
		DamageStages.guard(DamageStages.GuardBand.DEFER, defer);
		DamageStages.guard(DamageStages.GuardBand.REDUCE, reduce);
		DamageStages.guard(DamageStages.GuardBand.NEGATE, negate);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				DamageStages.defenders(hit(player, zombie, 10.0F));
				helper.assertTrue(order.equals(List.of("negate", "reduce", "defer")), "the bands ran out of order: " + order);
				helper.assertTrue(seen.equals(List.of(10.0F, 10.0F, 10.0F)), "a band that answered nothing changed the blow: " + seen);
			} finally {
				zombie.discard();
			}
		} finally {
			DamageStages.unguard(DamageStages.GuardBand.DEFER, defer);
			DamageStages.unguard(DamageStages.GuardBand.REDUCE, reduce);
			DamageStages.unguard(DamageStages.GuardBand.NEGATE, negate);
		}
		helper.succeed();
	}

	/**
	 * One hit, one guard: the plain block standing in answers a blow and no school band meets it after; a negating school
	 * guard answers first and the plain block is neither met nor paid; a reducing one leaves nothing for the defer band.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void oneGuardAnswersAHit(GameTestHelper helper) {
		room(helper);
		List<String> asked = new ArrayList<>();
		boolean[] negating = {false};
		DamageStages.SchoolGuard negate = event -> {
			asked.add("negate");
			if (negating[0]) event.setNewDamage(0.0F);
		};
		DamageStages.SchoolGuard reduce = event -> {
			asked.add("reduce");
			event.setNewDamage(event.getNewDamage() * 0.5F);
		};
		DamageStages.SchoolGuard defer = event -> {
			asked.add("defer");
			event.setNewDamage(0.0F);
		};
		DamageStages.guard(DamageStages.GuardBand.NEGATE, negate);
		DamageStages.guard(DamageStages.GuardBand.REDUCE, reduce);
		DamageStages.guard(DamageStages.GuardBand.DEFER, defer);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				raiseGuard(player);
				helper.assertTrue(GuardService.hasSession(player), "the plain guard did not go up: " + captured.said());
				LivingDamageEvent.Pre blocked = hit(player, zombie, 10.0F);
				DamageStages.defenders(blocked);
				helper.assertTrue(asked.equals(List.of("negate")), "a school band met a blow the plain block answered: " + asked);
				helper.assertTrue(Math.abs(blocked.getNewDamage() - 5.0F) < 1.0E-4F, "the plain block did not halve the blow once: "
						+ blocked.getNewDamage());
				asked.clear();
				negating[0] = true;
				double before = blood(player);
				LivingDamageEvent.Pre negated = hit(player, zombie, 10.0F);
				DamageStages.defenders(negated);
				helper.assertTrue(asked.equals(List.of("negate")) && negated.getNewDamage() == 0.0F,
						"a negated blow went on to other guards: " + asked);
				helper.assertTrue(blood(player) == before, "the plain block was paid for a blow a school guard took away");
				player.stopUsingItem();
				GuardService.lower(player);
				player.setShiftKeyDown(false);
				asked.clear();
				negating[0] = false;
				LivingDamageEvent.Pre reduced = hit(player, zombie, 10.0F);
				DamageStages.defenders(reduced);
				helper.assertTrue(asked.equals(List.of("negate", "reduce")), "the defer band met a blow the reduce band answered: "
						+ asked);
				helper.assertTrue(Math.abs(reduced.getNewDamage() - 5.0F) < 1.0E-4F, "the reduce band's answer did not land: "
						+ reduced.getNewDamage());
			} finally {
				zombie.discard();
				player.stopUsingItem();
				player.setShiftKeyDown(false);
			}
		} finally {
			DamageStages.unguard(DamageStages.GuardBand.NEGATE, negate);
			DamageStages.unguard(DamageStages.GuardBand.REDUCE, reduce);
			DamageStages.unguard(DamageStages.GuardBand.DEFER, defer);
		}
		helper.succeed();
	}

	/** A guard move told a pulse was refused stands down to the plain block for the rest of the hold, or drops it. */
	private static final class DryGuard implements VerbSculpting {
		final boolean standsDown;
		int claims;
		int refusals;

		DryGuard(boolean standsDown) {
			this.standsDown = standsDown;
		}

		@Override
		public Set<VerbTargetKind> wants() {
			return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			claims++;
			return true;
		}

		@Override
		public double bloodPerPulse() {
			return 500.0D;
		}

		@Override
		public void refused(ServerPlayer player) {
			refusals++;
			if (standsDown) MovesetHolds.standDown(player);
			else GuardService.dropHold(player);
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		}
	}

	/**
	 * A guard move's refused pulse reaches it ({@code VerbSculpting.refused}); standing down lets the plain block answer the
	 * rest of that hold without asking the move again, and a new hold asks it afresh; dropping ends the use and locks the
	 * plain block out for a moment.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void aRefusedGuardPulseStandsDownOrDrops(GameTestHelper helper) {
		room(helper);
		BloodManipulation owner = ManipulationInit.osseous_bloom.get();
		for (boolean standsDown : new boolean[] {true, false}) {
			DryGuard guard = new DryGuard(standsDown);
			try (CapturedPlayer captured = CapturedPlayer.create(helper);
					// A heavy beside the lent guard makes the family one the Staff Cradle can choose (2026-11-27).
					Restore kit = lendKit(EnumBloodTemper.CONGEATIO, owner, MovesetKit.of().heavy("osseous_bloom", () -> guard)
							.guard("osseous_bloom", () -> guard).build())) {
				ServerPlayer player = captured.player;
				prepare(player, 100.0D, "osseous_bloom", "osseous_bloom");
				inTheOpen(helper, player);
				try {
					raiseGuard(player);
					helper.assertTrue(player.isUsingItem() && MovesetHolds.held(player) == MovesetSlot.GUARD,
							"the guard hold did not start: " + captured.said());
					MovesetDispatcher.runHeld(player);
					helper.assertTrue(guard.refusals == 1, "the refused pulse did not reach the guard move: " + captured.said());
					if (standsDown) {
						helper.assertTrue(MovesetHolds.stoodDown(player) && !GuardService.hasSession(player),
								"the guard move did not stand down");
						int asked = guard.claims;
						MovesetDispatcher.runHeld(player);
						helper.assertTrue(GuardService.hasSession(player) && player.isUsingItem(),
								"the plain block did not stand in for the rest of the hold: " + captured.said());
						helper.assertTrue(guard.claims == asked, "a guard move that stood down was asked again in the same hold");
						player.stopUsingItem();
						MovesetHolds.end(player);
						GuardService.lower(player);
						raiseGuard(player);
						helper.assertTrue(!MovesetHolds.stoodDown(player), "a new hold began stood down");
					} else {
						helper.assertTrue(!player.isUsingItem() && !GuardService.hasSession(player),
								"the dropped guard still holds the use");
						GuardService.raise(player);
						helper.assertTrue(!GuardService.hasSession(player), "the plain block rose at once after a drop");
					}
				} finally {
					player.stopUsingItem();
					MovesetHolds.end(player);
					GuardService.lower(player);
					SculptingSessions.end(player, false);
					player.setShiftKeyDown(false);
				}
			}
		}
		helper.succeed();
	}

	/** A school scene's shots follow the tuning client's own, kept by a scene's name or a shot's. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void theSceneListKeepsShotsByName(GameTestHelper helper) {
		List<MovesetTuningClient.Shot> own = List.of(shot("guard_up"), shot("rush"));
		MovesetTuningScene bay = new MovesetTuningScene() {
			@Override
			public String name() {
				return "flammeus";
			}

			@Override
			public List<MovesetTuningClient.Shot> shots() {
				return List.of(shot("updraft_jet"), shot("cautery_vent"));
			}
		};
		helper.assertTrue(names(MovesetTuningScene.select(own, List.of(bay), List.of()))
				.equals(List.of("guard_up", "rush", "updraft_jet", "cautery_vent")), "no word did not keep every shot in order");
		helper.assertTrue(names(MovesetTuningScene.select(own, List.of(bay), List.of("flammeus")))
				.equals(List.of("updraft_jet", "cautery_vent")), "a scene's name did not keep its shots");
		helper.assertTrue(names(MovesetTuningScene.select(own, List.of(bay), List.of(" cautery", "rush")))
				.equals(List.of("rush", "cautery_vent")), "a shot's name did not keep it");
		helper.succeed();
	}

	private static MovesetTuningClient.Shot shot(String name) {
		return new MovesetTuningClient.Shot(name, null, null, false, null, null, null, null, 0, 0, null);
	}

	private static List<String> names(List<MovesetTuningClient.Shot> shots) {
		return shots.stream().map(MovesetTuningClient.Shot::name).toList();
	}

	/** A school's reader of what lands runs in the consumers' stage and sees the amount the defenders left. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void aSchoolReaderSeesWhatLands(GameTestHelper helper) {
		room(helper);
		List<Float> read = new ArrayList<>();
		DamageStages.SchoolReader reader = event -> read.add(event.getNewDamage());
		DamageStages.reader(reader);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null);
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 6.0F);
				event.setNewDamage(4.0F);
				DamageStages.consumers(event);
				helper.assertTrue(read.equals(List.of(4.0F)), "the reader did not read the landed amount once: " + read);
				helper.assertTrue(event.getNewDamage() == 4.0F, "reading changed the amount");
			} finally {
				zombie.discard();
			}
		} finally {
			DamageStages.unreader(reader);
		}
		helper.succeed();
	}

	// ── A one-pulse price ──

	/** A price paid as one pulse of its owner costs blood through that memory; a refused gate pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aPulsePricePaysThroughItsOwner(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			var paid = com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice.pay(player,
					ManipulationInit.blood_lash.get(), 10.0D, 20, 0);
			helper.assertTrue(paid.isPresent() && paid.getAsDouble() > 0.0D, "the price was refused: " + captured.said());
			helper.assertTrue(blood(player) < 4_000.0D, "the price cost no blood");
			double before = blood(player);
			HemoCapabilityAccess.getBloodVolume(player).setActive(false);
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice.pay(player,
					ManipulationInit.blood_lash.get(), 10.0D, 20, 0).isEmpty(), "a refused gate still paid");
			helper.assertTrue(blood(player) == before, "a refused price cost blood");
		}
		helper.succeed();
	}

	// ── Losing a target ──

	/** {@code untarget} drops a creature's target and last attacker, and a brain-driven one's attack memory. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void untargetMakesACreatureForget(GameTestHelper helper) {
		room(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			faceSouth(helper, player);
			Zombie zombie = zombie(helper, player, 3.0D);
			Piglin piglin = EntityType.PIGLIN.create(helper.getLevel());
			try {
				zombie.setTarget(player);
				zombie.setLastHurtByMob(player);
				ManipulationCombatHelper.untarget(zombie);
				helper.assertTrue(zombie.getTarget() == null && zombie.getLastHurtByMob() == null, "the zombie still has the caster");
				piglin.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
				ManipulationCombatHelper.untarget(piglin);
				helper.assertTrue(!piglin.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET),
						"the piglin's brain still holds its attack target");
				ManipulationCombatHelper.untarget(null);
			} finally {
				zombie.discard();
				piglin.discard();
			}
		}
		helper.succeed();
	}

	// ── The accent and the quick release ──

	/** A heavy whose Sculpting takes the button but keeps no channel: counts the accents it is given. */
	private static final class AccentCounter implements VerbSculpting {
		final boolean takes;
		int accents;

		AccentCounter(boolean takes) {
			this.takes = takes;
		}

		@Override
		public Set<VerbTargetKind> wants() {
			return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			return true;
		}

		@Override
		public double bloodPerPulse() {
			return 1.0D;
		}

		@Override
		public boolean takesAccent() {
			return takes;
		}

		@Override
		public boolean accent(ServerPlayer player) {
			accents++;
			return true;
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		}
	}

	/** The accent reaches an open session whose Sculpting takes it with no held channel, and none that does not take it. */
	@GameTest(template = EMPTY, timeoutTicks = 40, batch = HOOK_FIXTURE)
	public static void theAccentReachesAnOpenSessionThatTakesIt(GameTestHelper helper) {
		room(helper);
		BloodManipulation owner = ManipulationInit.osseous_bloom.get();
		for (boolean takes : new boolean[] {true, false}) {
			AccentCounter heavy = new AccentCounter(takes);
			try (CapturedPlayer captured = CapturedPlayer.create(helper);
					Restore kit = lendKit(EnumBloodTemper.CONGEATIO, owner, MovesetKit.of().heavy("osseous_bloom", () -> heavy).build())) {
				ServerPlayer player = captured.player;
				prepare(player, 4_000.0D, "osseous_bloom", "osseous_bloom");
				inTheOpen(helper, player);
				helper.assertTrue(!SculptingSessions.accent(player), "an accent reached a session that is not open");
				heavy(player);
				helper.assertTrue(SculptingSessions.current(player) != null && !heavy.holdsChannel(),
						"the heavy opened no session: " + captured.said());
				boolean done = SculptingSessions.accent(player);
				helper.assertTrue(done == takes && heavy.accents == (takes ? 1 : 0),
						"the accent " + (takes ? "missed a session that takes it" : "reached a session that does not take it"));
				SculptingSessions.end(player, true);
			}
		}
		helper.succeed();
	}

	/** A hold let go inside the window is a quick release, the same window for every family; one past it is not. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void aQuickReleaseIsOneWindowForEveryHold(GameTestHelper helper) {
		room(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(!MovesetHolds.quickRelease(player), "no hold begun read as a quick release");
					MovesetHolds.begin(player, MovesetSlot.HEAVY);
					helper.assertTrue(MovesetHolds.heldTicks(player) == 0 && MovesetHolds.quickRelease(player),
							"a hold let go at once is not a quick release");
				})
				// The level's clock moves a tick at a time, so each wait lands on exactly the tick it names.
				.thenWaitUntil(() -> {
					int held = MovesetHolds.heldTicks(player);
					helper.assertTrue(held >= MovesetTuning.get().quickReleaseTicks() - 1, "waiting for the window's last tick");
					helper.assertTrue(held >= MovesetTuning.get().quickReleaseTicks() || MovesetHolds.quickRelease(player),
							"a hold inside the window is not quick: " + held);
				})
				.thenWaitUntil(() -> helper.assertTrue(MovesetHolds.heldTicks(player) >= MovesetTuning.get().quickReleaseTicks(),
						"waiting for the window to pass"))
				.thenExecute(() -> {
					helper.assertTrue(!MovesetHolds.quickRelease(player), "a hold at the window is still quick: "
							+ MovesetHolds.heldTicks(player));
					MovesetHolds.end(player);
					helper.assertTrue(MovesetHolds.heldTicks(player) == -1, "an ended hold kept its start");
					captured.close();
				})
				.thenSucceed();
	}
}
