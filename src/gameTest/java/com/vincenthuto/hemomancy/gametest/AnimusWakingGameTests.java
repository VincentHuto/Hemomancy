package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingSession;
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
 * Ground blood, stage 3: Animus blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight turns the pool to a beating bed that presses one level of Pressure a beat on what stands in it and is gone when
 * the beat ends; middle seizes the two nearest enemies, wounds them and reels them into each other (one alone to the
 * pool), never a boss, never through a wall; major tears crawling hearts loose for the enemies under Pressure first,
 * which rupture for the major's damage and the Pressure's and spend it. Husks stand in for enemies under a stone roof. A
 * body that has to be reeled keeps its AI with every goal taken away, since a body without AI never travels.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class AnimusWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "animus_waking";
	private static final EnumBloodTemper ANIMUS = EnumBloodTemper.ANIMUS;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private AnimusWakingGameTests() {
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
		return harbinger(captured, helper, x, z, ANIMUS, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, ANIMUS, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, ANIMUS, 100);
	}

	/** {@code ml} of Animus blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(ANIMUS)), PIG, spiller);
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

	/** A body that stands still on its own but travels when it is pulled: its AI kept, every goal taken away. */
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

	private static int pressure(LivingEntity body) {
		return SchoolStates.levels(body, SchoolState.PRESSURE);
	}

	private static double flat(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** Every block from (x0, 1, z0) to (x1, 3, z1) is still air: the pool set nothing. */
	private static void nothingSet(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = 1; y <= 3; y++) {
					BlockState state = helper.getBlockState(new BlockPos(x, y, z));
					helper.assertTrue(state.isAir(), "woken Animus blood set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
			}
		}
	}

	// ── Slight: the beat ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolBeatsAndPressesTheHuskStandingInItOnceABeat(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 201L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == ANIMUS && until - helper.getLevel().getGameTime() == AnimusWakingRules.BEAT_TICKS,
				"the pool did not turn to a beating bed for " + AnimusWakingRules.BEAT_TICKS + " ticks: " + turned);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_ANIMUS) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Animus wake did not open Woken Animus and Ground Blood");
		SympathyService.visit(player, RandomSource.create(203L));
		helper.assertTrue(pressure(in) == 1, "the husk standing in the beat took " + pressure(in) + " levels of Pressure, not one");
		helper.assertTrue(pressure(beside) == 0 && pressure(cow) == 0, "the husk beside the pool or the cow in it was pressed");
		helper.assertTrue(lost(in) == 0.0F, "the beat wounded the husk");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the beat did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		SympathyService.visit(player, RandomSource.create(205L));
		helper.assertTrue(pressure(in) == 1, "the pool pressed again inside its beat");
		long second = helper.getLevel().getGameTime() + AnimusWakingRules.BEAT_GAP;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= second, "the next beat has not come"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(207L));
					helper.assertTrue(pressure(in) == 2, "the next beat did not press a second level: " + pressure(in));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the pool still beats"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(209L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its beat");
					nothingSet(helper, 2, 7, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Middle: the tendons ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void aMiddlePoolSeizesTheTwoNearestAndReelsThemTogether(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk west = mover(helper, EntityType.HUSK, 2, 4);
		Husk east = mover(helper, EntityType.HUSK, 7, 4);
		Husk third = body(helper, EntityType.HUSK, 4, 8);
		Cow cow = body(helper, EntityType.COW, 4, 2);
		Vec3 cowAt = cow.position();
		double apart = flat(west.position(), east.position());
		helper.assertTrue(visitUntil(helper, player, laid, 211L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(Math.abs(lost(west) - AnimusWakingRules.SEIZE_DAMAGE) < 1.0E-4F
				&& Math.abs(lost(east) - AnimusWakingRules.SEIZE_DAMAGE) < 1.0E-4F,
				"the two nearest were not wounded for " + AnimusWakingRules.SEIZE_DAMAGE + ": " + lost(west) + ", " + lost(east));
		helper.assertTrue(lost(third) == 0.0F && lost(cow) == 0.0F, "a third husk or the cow was seized");
		helper.assertTrue(AnimusWakingSession.reeling(west) && AnimusWakingSession.reeling(east), "the two seized are not reeled");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
				"the tendons did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!AnimusWakingSession.reeling(west) && !AnimusWakingSession.reeling(east),
						"the reel has not ended"))
				.thenExecute(() -> {
					double together = flat(west.position(), east.position());
					helper.assertTrue(together < 1.2D && together < apart - 3.0D, "the two were not reeled together: " + apart + " -> " + together);
					helper.assertTrue(cow.position().distanceTo(cowAt) < 1.0E-6D, "the cow was moved");
					helper.assertFalse(AnimusWakingSession.remembers(player.getUUID()), "the ended reels were left in session state");
					nothingSet(helper, 0, 10, 0, 3);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void aLoneEnemyIsReeledToThePool(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk far = mover(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 213L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(AnimusWakingSession.reeling(far), "the lone husk is not reeled");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(AnimusWakingSession.reeling(far), "the reel has not ended"))
				.thenExecute(() -> {
					double off = flat(far.position(), laid.anchor());
					helper.assertTrue(off < 0.7D, "the lone husk was not reeled onto the pool: " + off + " off");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void aBossIsWoundedWhereItStandsAndTheOtherIsReeledToIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		Husk husk = mover(helper, EntityType.HUSK, 2, 4);
		Vec3 witherAt = wither.position();
		helper.assertTrue(visitUntil(helper, player, laid, 217L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(Math.abs(lost(wither) - AnimusWakingRules.SEIZE_DAMAGE) < 1.0E-4F, "the boss was not wounded: " + lost(wither));
		helper.assertFalse(AnimusWakingSession.reeling(wither), "the boss is reeled");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(AnimusWakingSession.reeling(husk), "the reel has not ended"))
				.thenExecute(() -> {
					helper.assertTrue(flat(wither.position(), witherAt) < 1.0E-6D, "the boss was moved");
					double off = flat(husk.position(), wither.position());
					helper.assertTrue(off < 1.3D, "the husk was not reeled to the boss: " + off + " off");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aTendonNeedsAClearLine(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk walled = body(helper, EntityType.HUSK, 4, 2);
			Husk open = body(helper, EntityType.HUSK, 7, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 219L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			helper.assertTrue(lost(walled) == 0.0F, "a husk behind a wall was seized");
			helper.assertTrue(Math.abs(lost(open) - AnimusWakingRules.SEIZE_DAMAGE) < 1.0E-4F, "the husk in the open was not seized");
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	// ── Major: the hearts ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 120)
	public static void aHeartSeeksThePressuredFirstAndItsRuptureSpendsThePressure(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Husk pressed = body(helper, EntityType.HUSK, 4, 7);
		SchoolStates.apply(player, pressed, SchoolState.PRESSURE, 400);
		SchoolStates.apply(player, pressed, SchoolState.PRESSURE, 400);
		helper.assertTrue(pressure(pressed) == 2, "the fixture did not press the far husk twice");
		helper.assertTrue(visitUntil(helper, player, laid, 223L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(AnimusWakingSession.inFlight(player) == 1, "a 10 mL pool tore " + AnimusWakingSession.inFlight(player) + " hearts, not one");
		float expected = AnimusWakingRules.rupture(10.0F, 2);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(AnimusWakingSession.inFlight(player) == 0, "the heart still crawls"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(pressed) - expected) < 1.0E-3F, "the rupture dealt " + lost(pressed) + ", not " + expected);
					helper.assertTrue(pressure(pressed) == 0, "the rupture left the Pressure");
					helper.assertTrue(lost(near) == 0.0F, "the heart went to the nearer unpressured husk");
					helper.assertFalse(AnimusWakingSession.remembers(player.getUUID()), "the ruptured heart was left in session state");
					nothingSet(helper, 2, 8, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 120)
	public static void aMajorPoolTearsHeartsByItsSize(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk a = body(helper, EntityType.HUSK, 6, 4);
		Husk b = body(helper, EntityType.HUSK, 2, 4);
		Husk c = body(helper, EntityType.HUSK, 4, 7);
		helper.assertTrue(visitUntil(helper, player, laid, 227L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(AnimusWakingSession.inFlight(player) == SympathyRules.majorTargets(20.0F),
				"a 20 mL pool tore " + AnimusWakingSession.inFlight(player) + " hearts, not " + SympathyRules.majorTargets(20.0F));
		float expected = AnimusWakingRules.rupture(20.0F, 0);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(AnimusWakingSession.inFlight(player) == 0, "the hearts still crawl"))
				.thenExecute(() -> {
					int ruptured = 0;
					for (Husk husk : List.of(a, b, c)) {
						if (lost(husk) == 0.0F) continue;
						helper.assertTrue(Math.abs(lost(husk) - expected) < 1.0E-3F, "a rupture dealt " + lost(husk) + ", not " + expected);
						ruptured++;
					}
					helper.assertTrue(ruptured == 2, ruptured + " husks were ruptured, not two");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void aHeartWhoseBodyDiesIsDroppedAndTheSpillersHeartsAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 3.5D, 4.5D, 10.0F);
		Husk far = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 229L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(AnimusWakingSession.inFlight(player) == 1, "no heart left for the husk");
		for (int i = 0; i < AnimusWakingRules.MOST_HEARTS + 3; i++) {
			AnimusWakingSession.launch(helper.getLevel(), player, laid.anchor(), 1, far, 10.0F, i);
		}
		helper.assertTrue(AnimusWakingSession.inFlight(player) == AnimusWakingRules.MOST_HEARTS,
				"a spiller kept " + AnimusWakingSession.inFlight(player) + " hearts, past " + AnimusWakingRules.MOST_HEARTS);
		far.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(AnimusWakingSession.inFlight(player) == 0, "the hearts crawled on after their body was gone"))
				.thenExecute(() -> {
					helper.assertFalse(AnimusWakingSession.remembers(player.getUUID()), "the dropped hearts were left in session state");
					captured.close();
				})
				.thenSucceed();
	}

	/** A heart that meets a wall is gone, and so is one sent at a body that is no enemy of the spiller. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 100)
	public static void aHeartStopsAtAWallAndSeeksNoBystander(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int z = 0; z <= 8; z++) {
			for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
		}
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		Husk walled = body(helper, EntityType.HUSK, 7, 4);
		Cow cow = body(helper, EntityType.COW, 2, 2);
		Vec3 mouth = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(3.5D, 0.1D, 4.5D);
		int up = Direction.UP.get3DDataValue();
		AnimusWakingSession.launch(helper.getLevel(), player, mouth, up, walled, 20.0F, 1);
		AnimusWakingSession.launch(helper.getLevel(), player, mouth, up, cow, 20.0F, 2);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(AnimusWakingSession.inFlight(player) == 0, "a heart is still crawling"))
				.thenExecute(() -> {
					helper.assertTrue(lost(walled) == 0.0F, "a heart crawled through the wall and ruptured: " + lost(walled));
					helper.assertTrue(lost(cow) == 0.0F, "a heart ruptured on a cow, no enemy: " + lost(cow));
					TransientServerStateEvents.endPlayerSession(player);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theSpillerLoggingOutClearsTheirReelsAndHearts(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk reeled = mover(helper, EntityType.HUSK, 7, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 233L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			AnimusWakingSession.launch(helper.getLevel(), player, laid.anchor(), 1, reeled, 20.0F, 1);
			helper.assertTrue(AnimusWakingSession.reeling(reeled) && AnimusWakingSession.inFlight(player) == 1, "no reel or no heart");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertTrue(!AnimusWakingSession.reeling(reeled) && AnimusWakingSession.inFlight(player) == 0
					&& !AnimusWakingSession.remembers(player.getUUID()), "logging out left the spiller's reels or hearts in session state");
		}
		helper.succeed();
	}
}
