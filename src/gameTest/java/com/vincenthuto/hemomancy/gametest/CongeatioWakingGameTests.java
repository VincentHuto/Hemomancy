package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingSession;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Ground blood, stage 3: Congeatio blood woken for a real player at each step of their lean, visited with a seeded
 * random. Slight glazes a floor pool into a slick that carries an enemy on it far past where its own footing would stop
 * it (a cow beside it stops as on any floor), spends nothing and is gone when its turn ends; middle sends frost up the two
 * nearest enemies, Rime and a wound each; major sends a frost front out that reaches the near before the far, wounds and
 * rimes each, sets solid a body it brings to three levels, and never sets a boss. No ice is laid. Husks stand in for
 * enemies under a stone roof; a body that has to slide keeps its AI with every goal taken away.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class CongeatioWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "congeatio_waking";
	private static final EnumBloodTemper CONGEATIO = EnumBloodTemper.CONGEATIO;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private CongeatioWakingGameTests() {
	}

	// ── Review fixes: what woken frost reaches ──

	/** A glazed pool carries no body on the far side of a wall, though its disc reaches it; a front passes a cow by. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void theSlickCarriesNoBodyBehindAWallAndTheFrontNoBystander(GameTestHelper helper) {
		room(helper, 0, 12, 0, 8);
		for (int z = 0; z <= 8; z++) {
			for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
		}
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 400.0F);
		BloodPools.turn(helper.getLevel(), laid, CONGEATIO, CongeatioWakingRules.GLAZE_TICKS);
		CongeatioWakingSession.slick(player, helper.getLevel(), now(helper, laid).orElseThrow());
		// Behind the wall, inside the disc, sliding along the wall through the disc's width.
		Husk walled = mover(helper, EntityType.HUSK, 6, 6);
		Cow cow = body(helper, EntityType.COW, 2, 7);
		Vec3 mouth = laid.anchor().add(0.0D, 0.1D, 0.0D);
		CongeatioWakingSession.front(player, helper.getLevel(), mouth, 20.0F, List.of(cow));
		double[] from = new double[1];
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					from[0] = walled.getZ();
					walled.setDeltaMovement(0.0D, 0.0D, -0.35D);
					walled.hasImpulse = true;
					walled.hurtMarked = true;
				})
				.thenExecuteAfter(20, () -> {
					double went = from[0] - walled.getZ();
					helper.assertTrue(went < 1.2D, "the slick carried a husk through the wall: it went " + went);
					helper.assertTrue(lost(cow) == 0.0F && rime(cow) == 0, "the frost front struck a cow, no enemy");
					TransientServerStateEvents.endPlayerSession(player);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Fixtures ──

	/** A floor of andesite from (x0, z0) to (x1, z1), open to a stone roof five blocks up. */
	private static void room(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.POLISHED_ANDESITE);
				for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
				helper.setBlock(new BlockPos(x, 6, z), Blocks.STONE);
			}
		}
	}

	/** A Harbinger at (x, 1, z) with {@code alignments} as Temper then alignment pairs. */
	private static ServerPlayer harbinger(CapturedPlayer captured, GameTestHelper helper, int x, int z, Object... alignments) {
		ServerPlayer player = captured.player;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5_000.0D);
		volume.setBloodVolume(5_000.0D);
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper temper : EnumBloodTemper.values()) temperament.setTemperAlignment(temper, 0.0F);
		for (int i = 0; i < alignments.length; i += 2) {
			temperament.setTemperAlignment((EnumBloodTemper) alignments[i], ((Number) alignments[i + 1]).floatValue());
		}
		Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z)));
		player.setPos(feet.x, feet.y, feet.z);
		return player;
	}

	private static ServerPlayer slight(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, CONGEATIO, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, CONGEATIO, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, CONGEATIO, 100);
	}

	/** {@code ml} of Congeatio blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(CONGEATIO)), PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + floor);
		return laid.get();
	}

	/** A still body at (x, 1, z), its armour taken off so every blow lands whole; without AI it never travels. */
	private static <T extends Mob> T body(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		AttributeInstance armour = mob.getAttribute(Attributes.ARMOR);
		if (armour != null) armour.setBaseValue(0.0D);
		return mob;
	}

	/** A body that stands still on its own but travels when it is pushed: its AI kept, every goal taken away. */
	private static <T extends Mob> T mover(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = body(helper, type, x, z);
		mob.setNoAi(false);
		mob.goalSelector.removeAllGoals(goal -> true);
		mob.targetSelector.removeAllGoals(goal -> true);
		return mob;
	}

	private static Optional<BloodPool> now(GameTestHelper helper, BloodPool pool) {
		return BloodPools.current(helper.getLevel(), pool);
	}

	/** Visits on one seeded random until {@code woke} holds of the pool as it now lies (empty once gone); false if never. */
	private static boolean visitUntil(GameTestHelper helper, ServerPlayer spiller, BloodPool pool, long seed,
			Predicate<Optional<BloodPool>> woke) {
		RandomSource random = RandomSource.create(seed);
		for (int visit = 0; visit < MANY; visit++) {
			SympathyService.visit(spiller, random);
			if (woke.test(now(helper, pool))) return true;
		}
		return false;
	}

	private static boolean wokeSome(Optional<BloodPool> pool, float from) {
		return pool.map(found -> found.amount() < from).orElse(true);
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static int rime(LivingEntity body) {
		return SchoolStates.levels(body, SchoolState.RIME);
	}

	private static void push(LivingEntity body, double speed) {
		body.setDeltaMovement(speed, 0.0D, 0.0D);
		body.hasImpulse = true;
		body.hurtMarked = true;
	}

	/** Every block from (x0, 1, z0) to (x1, 3, z1) is still air: the pool set nothing, no ice included. */
	private static void nothingSet(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = 1; y <= 3; y++) {
					BlockState state = helper.getBlockState(new BlockPos(x, y, z));
					helper.assertTrue(state.isAir(), "woken Congeatio blood set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
				BlockState floor = helper.getBlockState(new BlockPos(x, 0, z));
				helper.assertTrue(floor.is(Blocks.POLISHED_ANDESITE), "woken Congeatio blood changed the floor at " + new BlockPos(x, 0, z));
			}
		}
	}

	// ── Slight: the slick ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolGlazesIntoASlickThatCarriesAnEnemyPastItsFooting(GameTestHelper helper) {
		room(helper, 0, 12, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 3.5D, 4.5D, 200.0F);
		Husk slid = mover(helper, EntityType.HUSK, 2, 4);
		Husk control = mover(helper, EntityType.HUSK, 2, 7);
		Cow cow = mover(helper, EntityType.COW, 3, 5);
		helper.assertTrue(visitUntil(helper, player, laid, 501L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == CONGEATIO && until - helper.getLevel().getGameTime() == CongeatioWakingRules.GLAZE_TICKS,
				"the pool did not glaze for " + CongeatioWakingRules.GLAZE_TICKS + " ticks: " + turned);
		helper.assertTrue(CongeatioWakingSession.slicks(player) == 1, "the glazed floor pool is not a slick");
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_CONGEATIO) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Congeatio wake did not open Woken Congeatio and Ground Blood");
		double[] from = new double[3];
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					from[0] = slid.getX();
					from[1] = control.getX();
					from[2] = cow.getX();
					push(slid, 0.35D);
					push(control, 0.35D);
					push(cow, 0.35D);
				})
				.thenExecuteAfter(20, () -> {
					double slick = slid.getX() - from[0], plain = control.getX() - from[1], cowWent = cow.getX() - from[2];
					helper.assertTrue(slick > 2.0D, "the slick did not carry the husk: it went " + slick);
					helper.assertTrue(plain < 1.2D, "the husk on plain floor slid: it went " + plain);
					helper.assertTrue(cowWent < 1.2D, "the cow, no enemy, was carried: it went " + cowWent);
					helper.assertTrue(lost(slid) == 0.0F && rime(slid) == 0, "the slick wounded or rimed the husk");
					helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 200.0F) < 1.0E-4F,
							"the slick spent blood: " + now(helper, laid));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the glaze still lies"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(509L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its glaze");
				})
				.thenExecuteAfter(1, () -> {
					helper.assertTrue(CongeatioWakingSession.slicks(player) == 0, "the slick outlived its pool");
					helper.assertFalse(CongeatioWakingSession.remembers(player.getUUID()), "the ended slick was left in session state");
					nothingSet(helper, 0, 12, 0, 8);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Middle: the climbing frost ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void frostClimbsTheTwoNearestWithRimeAndAWound(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk a = body(helper, EntityType.HUSK, 6, 4);
			Husk b = body(helper, EntityType.HUSK, 3, 4);
			Husk far = body(helper, EntityType.HUSK, 4, 8);
			Cow cow = body(helper, EntityType.COW, 4, 3);
			helper.assertTrue(visitUntil(helper, player, laid, 511L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			for (Husk husk : List.of(a, b)) {
				helper.assertTrue(rime(husk) == CongeatioWakingRules.CLIMB_RIME_LEVELS && Math.abs(lost(husk) - CongeatioWakingRules.CLIMB_DAMAGE) < 1.0E-4F,
						"the frost did not climb a near husk: Rime " + rime(husk) + ", lost " + lost(husk));
			}
			helper.assertTrue(rime(far) == 0 && lost(far) == 0.0F, "the frost climbed a third husk");
			helper.assertTrue(rime(cow) == 0 && lost(cow) == 0.0F, "the frost climbed the cow");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
					"the frost did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
			nothingSet(helper, 0, 10, 0, 2);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void frostNeedsAClearLine(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk walled = body(helper, EntityType.HUSK, 4, 2);
			Husk open = body(helper, EntityType.HUSK, 7, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 513L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			helper.assertTrue(rime(walled) == 0 && lost(walled) == 0.0F, "frost climbed a husk behind a wall");
			helper.assertTrue(rime(open) == 1, "frost did not climb the husk in the open");
		}
		helper.succeed();
	}

	// ── Major: the frost front ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void theFrontReachesTheNearBeforeTheFarAndRimesEach(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk near = body(helper, EntityType.HUSK, 5, 4);
		Husk far = body(helper, EntityType.HUSK, 4, 7);
		Husk third = body(helper, EntityType.HUSK, 8, 5);
		helper.assertTrue(visitUntil(helper, player, laid, 521L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(CongeatioWakingSession.fronts(player) == 1, "no frost front ran");
		long left = helper.getLevel().getGameTime();
		long[] reached = {-1L, -1L};
		helper.startSequence()
				.thenWaitUntil(() -> {
					long at = helper.getLevel().getGameTime();
					if (reached[0] < 0 && lost(near) > 0.0F) reached[0] = at;
					if (reached[1] < 0 && lost(far) > 0.0F) reached[1] = at;
					helper.assertTrue(CongeatioWakingSession.fronts(player) == 0, "the front still runs");
				})
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - left <= CongeatioWakingRules.FRONT_TICKS + 1, "the front ran past its time");
					helper.assertTrue(reached[0] >= 0 && reached[1] >= 0 && reached[0] < reached[1],
							"the front did not reach the near before the far: " + reached[0] + ", " + reached[1]);
					for (Husk husk : List.of(near, far)) {
						helper.assertTrue(Math.abs(lost(husk) - CongeatioWakingRules.frontDamage(20.0F)) < 1.0E-3F && rime(husk) == 1,
								"a passed husk took " + lost(husk) + " and Rime " + rime(husk));
						helper.assertFalse(Paralysis.isParalyzed(husk), "a husk at one level of Rime was set solid");
					}
					helper.assertTrue(lost(third) == 0.0F && rime(third) == 0, "a 20 mL front passed a third husk");
					helper.assertFalse(CongeatioWakingSession.remembers(player.getUUID()), "the spent front was left in session state");
					nothingSet(helper, 1, 9, 1, 8);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void theFrontSetsSolidABodyAtThreeLevelsButNeverABoss(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk rimed = body(helper, EntityType.HUSK, 6, 4);
		WitherBoss wither = body(helper, EntityType.WITHER, 2, 4);
		SchoolStates.apply(player, rimed, SchoolState.RIME, 400, 2);
		helper.assertTrue(rime(rimed) == 2, "the husk could not be rimed twice: " + rime(rimed));
		// Rime builds at most once every 10 ticks: the front comes after that.
		helper.startSequence()
				.thenExecuteAfter(12, () -> helper.assertTrue(visitUntil(helper, player, laid, 523L, Optional::isEmpty), "the major pool never woke"))
				.thenWaitUntil(() -> helper.assertTrue(CongeatioWakingSession.fronts(player) == 0, "the front still runs"))
				.thenExecute(() -> {
					helper.assertTrue(rime(rimed) == 3 && Paralysis.isParalyzed(rimed), "the husk brought to three levels was not set solid");
					helper.assertTrue(Math.abs(lost(wither) - CongeatioWakingRules.frontDamage(20.0F)) < 1.0E-3F,
							"the boss took " + lost(wither) + " from the front");
					helper.assertFalse(Paralysis.isParalyzed(wither), "the boss was set solid");
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(CongeatioWakingSession.remembers(player.getUUID()), "logging out left the spiller's fronts");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void aFrontWhoseBodyDiesPassesItAndTheSpillersFrontsAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk gone = body(helper, EntityType.HUSK, 7, 4);
		Husk stays = body(helper, EntityType.HUSK, 4, 7);
		helper.assertTrue(visitUntil(helper, player, laid, 527L, Optional::isEmpty), "the major pool never woke");
		gone.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(CongeatioWakingSession.fronts(player) == 0, "the front ran on"))
				.thenExecute(() -> {
					helper.assertTrue(lost(stays) > 0.0F, "the front did not reach the body still standing");
					for (int i = 0; i < CongeatioWakingRules.MOST_FRONTS + 3; i++) {
						Husk more = body(helper, EntityType.HUSK, 1 + i % 8, 1);
						CongeatioWakingSession.front(player, helper.getLevel(), more.position().add(9.0D, 0.0D, 0.0D), 10.0F, List.of(more));
					}
					helper.assertTrue(CongeatioWakingSession.fronts(player) == CongeatioWakingRules.MOST_FRONTS,
							"a spiller kept " + CongeatioWakingSession.fronts(player) + " fronts, past " + CongeatioWakingRules.MOST_FRONTS);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(CongeatioWakingSession.remembers(player.getUUID()), "logging out left the spiller's fronts");
					captured.close();
				})
				.thenSucceed();
	}
}
