package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.FlammeusWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.Napalm;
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
 * Ground blood, stage 2: Flammeus blood woken for a real player at each step of their lean, visited with a seeded
 * random. Slight turns the pool to drawn flame that burns and sears what stands in it, sets no block and is gone when the
 * flame ends; middle spurts jets at the near; major bursts and throws napalm orbs that stick and burn through water.
 * Husks stand in for enemies (a zombie would burn in the sun), under a roof so no rain falls on them.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class FlammeusWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "flammeus_waking";
	private static final EnumBloodTemper FLAMMEUS = EnumBloodTemper.FLAMMEUS;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private FlammeusWakingGameTests() {
	}

	// ── Fixtures ──

	/** A floor of andesite from (x0, z0) to (x1, z1), open to a stone roof four blocks up. */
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
		return harbinger(captured, helper, x, z, FLAMMEUS, 35, EnumBloodTemper.ANIMUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, FLAMMEUS, 50, EnumBloodTemper.ANIMUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, FLAMMEUS, 100);
	}

	/** {@code ml} of Flammeus blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		return lay(helper, spiller, floor, Direction.UP, ml);
	}

	private static BloodPool lay(GameTestHelper helper, ServerPlayer spiller, Vec3 point, Direction facing, float ml) {
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), point, facing, ml, BloodPool.mask(List.of(FLAMMEUS)), PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + point);
		return laid.get();
	}

	/** A still body at (x, 1, z), its armour taken off so every burn lands whole. */
	private static <T extends Mob> T body(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		AttributeInstance armour = mob.getAttribute(Attributes.ARMOR);
		if (armour != null) armour.setBaseValue(0.0D);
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

	private static boolean hurt(LivingEntity body) {
		return body.getHealth() < body.getMaxHealth();
	}

	private static boolean searing(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.SEARING);
	}

	/** Every block from (x0, 1, z0) to (x1, 3, z1) is still air: the flame set nothing. */
	private static void noFlameSet(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = 1; y <= 3; y++) {
					BlockState state = helper.getBlockState(new BlockPos(x, y, z));
					helper.assertTrue(state.isAir(), "woken flame set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
			}
		}
	}

	// ── Slight: the turn ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolTurnsToFlameAndBurnsTheHuskStandingInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 101L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == FLAMMEUS && until - helper.getLevel().getGameTime() == FlammeusWakingRules.FLAME_TICKS,
				"the pool did not turn to flame for " + FlammeusWakingRules.FLAME_TICKS + " ticks: " + turned);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_FLAMMEUS) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Flammeus wake did not open Woken Flammeus and Ground Blood");
		SympathyService.visit(player, RandomSource.create(103L));
		helper.assertTrue(hurt(in) && searing(in), "the husk standing in the flame was not burned and seared");
		helper.assertFalse(hurt(beside) || searing(beside), "the husk beside the flame was burned");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the burn did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL: " + now(helper, laid));
		noFlameSet(helper, 2, 7, 2, 7);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the flame still burns"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(107L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its flame");
					noFlameSet(helper, 2, 7, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aWallPoolTurnsToFlameAndBurnsWhatStandsBeforeIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 7), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = slight(captured, helper, 1, 2);
			Vec3 face = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(4.5D, 1.0D, 7.0D);
			BloodPool laid = lay(helper, player, face, Direction.NORTH, 20.0F);
			Husk before = body(helper, EntityType.HUSK, 4, 6);
			Husk off = body(helper, EntityType.HUSK, 4, 3);
			helper.assertTrue(visitUntil(helper, player, laid, 109L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
					"the wall pool never turned");
			SympathyService.visit(player, RandomSource.create(113L));
			helper.assertTrue(hurt(before) && searing(before), "the husk before the burning wall was not burned and seared");
			helper.assertFalse(hurt(off) || searing(off), "a husk three blocks off the wall was burned");
			for (int x = 2; x <= 6; x++) {
				for (int y = 1; y <= 4; y++) {
					helper.assertTrue(helper.getBlockState(new BlockPos(x, y, 6)).isAir(), "woken flame set a block before the wall");
				}
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aFireImmuneBossKeepsItsSearingImmunity(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = slight(captured, helper, 1, 1);
			BloodPool laid = BloodPools.turn(helper.getLevel(), pool(helper, player, 4.5D, 4.5D, 20.0F), FLAMMEUS,
					FlammeusWakingRules.FLAME_TICKS);
			WitherBoss wither = body(helper, EntityType.WITHER, 4, 4);
			Husk husk = body(helper, EntityType.HUSK, 4, 4);
			SympathyService.visit(player, RandomSource.create(127L));
			helper.assertTrue(searing(husk), "the husk beside the boss was not seared, so the flame never burned");
			helper.assertFalse(searing(wither), "woken flame seared a fire-immune boss");
			helper.assertTrue(now(helper, laid).map(BloodPool::amount).orElse(0.0F) < 20.0F - SympathyRules.TURNED_TOUCH_ML,
					"the flame did not touch both bodies standing in it");
		}
		helper.succeed();
	}

	// ── Middle: the spurt ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aMiddlePoolSpurtsAtTheHuskInFrontAndSpendsEightMl(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk front = body(helper, EntityType.HUSK, 6, 4);
			Cow cow = body(helper, EntityType.COW, 2, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 131L, found -> found.map(pool -> pool.amount() < 20.0F).orElse(true)),
					"the middle pool never spurted");
			helper.assertTrue(hurt(front) && searing(front), "the husk in front was not burned and seared by the spurt");
			helper.assertFalse(hurt(cow) || searing(cow), "the cow behind the pool was burned");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
					"the spurt did not spend " + SympathyRules.MIDDLE_ML + " mL and leave the rest: " + now(helper, laid));
			noFlameSet(helper, 2, 7, 2, 7);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aKillByWokenFlameLeavesNoPool(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk front = body(helper, EntityType.HUSK, 6, 4);
			front.setHealth(1.0F);
			Vec3 at = front.position();
			long start = helper.getLevel().getGameTime();
			helper.assertTrue(visitUntil(helper, player, laid, 137L, found -> found.map(pool -> pool.amount() < 20.0F).orElse(true)),
					"the middle pool never spurted");
			helper.assertTrue(front.isDeadOrDying(), "the spurt did not kill the husk at one health");
			helper.assertTrue(BloodPools.near(helper.getLevel(), at, 8.0D).stream().allMatch(pool -> pool.id() == laid.id()),
					"a kill by woken flame spilled blood");
			helper.assertTrue(now(helper, laid).map(BloodPool::wettedAt).orElse(-1L) < start + 1L
					&& Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 12.0F) < 1.0E-4F,
					"the kill's blood joined the woken pool: " + now(helper, laid));
		}
		helper.succeed();
	}

	// ── Major: the burst ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aMajorPoolBurstsAndThrowsOrbsByItsSize(GameTestHelper helper) {
		room(helper, 0, 14, 0, 8);
		try (CapturedPlayer first = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer small = major(first, helper, 3, 1);
			ServerPlayer large = major(second, helper, 10, 1);
			BloodPool twenty = pool(helper, small, 3.5D, 4.5D, 20.0F);
			BloodPool seventy = pool(helper, large, 10.5D, 4.5D, 70.0F);
			Husk near = body(helper, EntityType.HUSK, 4, 4);
			body(helper, EntityType.HUSK, 3, 6);
			body(helper, EntityType.HUSK, 1, 4);
			for (int[] spot : new int[][] {{10, 2}, {12, 4}, {10, 7}, {8, 5}}) body(helper, EntityType.HUSK, spot[0], spot[1]);
			float health = near.getHealth();
			helper.assertTrue(visitUntil(helper, small, twenty, 139L, Optional::isEmpty), "the 20 mL pool never burst");
			helper.assertTrue(Math.abs(health - near.getHealth() - FlammeusWakingRules.burstDamage(20.0F)) < 1.0E-3F,
					"the near husk did not take the burst's damage: " + (health - near.getHealth()));
			helper.assertTrue(Napalm.inFlight(small) == 2, "a 20 mL pool threw " + Napalm.inFlight(small) + " orbs, not two");
			helper.assertTrue(visitUntil(helper, large, seventy, 149L, Optional::isEmpty), "the 70 mL pool never burst");
			helper.assertTrue(Napalm.inFlight(large) == 4, "a 70 mL pool threw " + Napalm.inFlight(large) + " orbs, not four");
			TransientServerStateEvents.endPlayerSession(small);
			TransientServerStateEvents.endPlayerSession(large);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 260)
	public static void anOrbSticksAndItsNapalmBurnsThroughWater(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		// A walled cell of water the husk stands in, rimmed low so the orb still reaches it.
		for (int[] rim : new int[][] {{6, 3}, {6, 5}, {5, 4}, {7, 4}}) helper.setBlock(new BlockPos(rim[0], 1, rim[1]), Blocks.SMOOTH_STONE_SLAB);
		helper.setBlock(new BlockPos(6, 1, 4), Blocks.WATER);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 3.5D, 4.5D, 20.0F);
		Husk wet = body(helper, EntityType.HUSK, 6, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 151L, Optional::isEmpty), "the pool never burst");
		helper.assertTrue(Napalm.inFlight(player) == 1, "one husk in reach drew " + Napalm.inFlight(player) + " orbs");
		float[] stuck = new float[1];
		long[] stuckAt = new long[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Napalm.burning(wet), "the orb has not stuck"))
				.thenExecute(() -> {
					helper.assertTrue(wet.isInWaterOrRain(), "the husk does not stand in water");
					stuck[0] = wet.getHealth();
					stuckAt[0] = helper.getLevel().getGameTime();
				})
				.thenWaitUntil(() -> helper.assertFalse(Napalm.burning(wet), "the napalm still burns"))
				.thenExecute(() -> {
					long burned = helper.getLevel().getGameTime() - stuckAt[0];
					float lost = stuck[0] - wet.getHealth();
					float expected = FlammeusWakingRules.napalmPulse(20.0F) * FlammeusWakingRules.pulses();
					helper.assertTrue(burned >= FlammeusWakingRules.NAPALM_TICKS, "the water put the napalm out after " + burned + " ticks");
					helper.assertTrue(Math.abs(lost - expected) < 1.0E-3F, "the napalm burned " + lost + ", not " + expected);
					helper.assertTrue(now(helper, laid).isEmpty(), "the burst pool still lies");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void anOrbWhoseBodyDiesIsDropped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 3.5D, 4.5D, 20.0F);
		Husk far = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 157L, Optional::isEmpty), "the pool never burst");
		helper.assertTrue(Napalm.inFlight(player) == 1, "no orb left for the husk");
		far.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Napalm.inFlight(player) == 0, "the orb flew on after its body was gone"))
				.thenExecute(() -> {
					helper.assertFalse(Napalm.remembers(player.getUUID()), "the dropped orb was left in session state");
					captured.close();
				})
				.thenSucceed();
	}

	/** A stone wall across the room at x = {@code x}, floor to roof. */
	private static void wall(GameTestHelper helper, int x) {
		for (int z = 0; z <= 8; z++) {
			for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
		}
	}

	/** A spurt or a burst that can reach no enemy spends nothing, as the other seven schools' strikes do. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aSpurtOrBurstThatReachesNoEnemySpendsNothing(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		wall(helper, 5);
		try (CapturedPlayer first = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer spurter = middle(first, helper, 1, 7);
			ServerPlayer burster = major(second, helper, 1, 1);
			BloodPool spurt = pool(helper, spurter, 3.5D, 4.5D, 20.0F);
			BloodPool burst = pool(helper, burster, 3.5D, 2.5D, 20.0F);
			Husk walled = body(helper, EntityType.HUSK, 6, 4);
			helper.assertFalse(visitUntil(helper, spurter, spurt, 167L, found -> found.map(pool -> pool.amount() < 20.0F).orElse(true)),
					"a spurt with no enemy in a clear line spent blood: " + now(helper, spurt));
			helper.assertFalse(visitUntil(helper, burster, burst, 173L, found -> found.map(pool -> pool.amount() < 20.0F).orElse(true)),
					"a burst with no enemy in a clear line spent the pool: " + now(helper, burst));
			helper.assertFalse(hurt(walled) || Napalm.inFlight(burster) > 0, "woken flame reached the husk through the wall");
			TransientServerStateEvents.endPlayerSession(spurter);
			TransientServerStateEvents.endPlayerSession(burster);
		}
		helper.succeed();
	}

	/** An orb that meets a wall is gone, and so is one sent at a body that is no enemy of the spiller. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void anOrbStopsAtAWallAndSeeksNoBystander(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		wall(helper, 5);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		Husk walled = body(helper, EntityType.HUSK, 7, 4);
		Cow cow = body(helper, EntityType.COW, 2, 2);
		Vec3 mouth = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(3.5D, 0.15D, 4.5D);
		int up = Direction.UP.get3DDataValue();
		Napalm.launch(helper.getLevel(), player, mouth, up, walled, 20.0F, 1);
		Napalm.launch(helper.getLevel(), player, mouth, up, cow, 20.0F, 2);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(Napalm.inFlight(player) == 0, "an orb is still in flight"))
				.thenExecute(() -> {
					helper.assertFalse(Napalm.burning(walled) || hurt(walled), "an orb passed through the wall and stuck");
					helper.assertFalse(Napalm.burning(cow) || hurt(cow), "an orb stuck to a cow, no enemy");
					TransientServerStateEvents.endPlayerSession(player);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theSpillerLoggingOutClearsTheirNapalm(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = major(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 3.5D, 4.5D, 20.0F);
			body(helper, EntityType.HUSK, 7, 4);
			Husk burning = body(helper, EntityType.HUSK, 9, 1);
			helper.assertTrue(visitUntil(helper, player, laid, 163L, Optional::isEmpty), "the pool never burst");
			Napalm.stick(player, helper.getLevel(), burning, 20.0F);
			helper.assertTrue(Napalm.inFlight(player) == 1 && Napalm.burning(burning), "no orb in flight or no body burning");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertTrue(Napalm.inFlight(player) == 0 && !Napalm.burning(burning) && !Napalm.remembers(player.getUUID()),
					"logging out left the spiller's napalm in session state");
		}
		helper.succeed();
	}
}
