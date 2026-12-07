package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.ConductionManager;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingSession;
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
 * Ground blood, stage 3: Ductilis blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight turns the pool live, charging what stands in it once a gap, and gone when its turn ends; a live pool counts as a
 * conductor only while it lies turned; middle arcs from the pool to the nearest enemy and on to one more, a conductor
 * passing it one jump further; major sends an impulse body to body, breaking attacks and seizing a full stack, a boss
 * taking the damage alone. Husks stand in for enemies under a stone roof; without AI they never travel.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class DuctilisWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "ductilis_waking";
	private static final EnumBloodTemper DUCTILIS = EnumBloodTemper.DUCTILIS;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private DuctilisWakingGameTests() {
	}

	// ── Review fixes: where the impulse may arrive ──

	/** An impulse arrives only over a clear line and only in an enemy: a body behind a wall, or a cow, takes nothing. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void anImpulseArrivesInNoBodyBehindAWallOrBystander(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int z = 0; z <= 8; z++) {
			for (int y = 1; y <= 5; y++) helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
		}
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		Husk walled = body(helper, EntityType.HUSK, 7, 4);
		Cow cow = body(helper, EntityType.COW, 2, 2);
		Vec3 mouth = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(3.5D, 0.1D, 4.5D);
		DuctilisWakingSession.send(player, helper.getLevel(), mouth, walled, 20.0F, 1);
		DuctilisWakingSession.send(player, helper.getLevel(), mouth, cow, 20.0F, 1);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(DuctilisWakingSession.impulses(player) == 0, "an impulse is still crossing"))
				.thenExecute(() -> {
					helper.assertTrue(lost(walled) == 0.0F, "the impulse arrived in a husk through the wall: " + lost(walled));
					helper.assertTrue(lost(cow) == 0.0F, "the impulse arrived in a cow, no enemy: " + lost(cow));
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
		return harbinger(captured, helper, x, z, DUCTILIS, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, DUCTILIS, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, DUCTILIS, 100);
	}

	/** {@code ml} of {@code temper} blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml, EnumBloodTemper temper) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(temper)), PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + floor);
		return laid.get();
	}

	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		return pool(helper, spiller, x, z, ml, DUCTILIS);
	}

	/** A still body at (x, 1, z), its armour taken off so every blow lands whole; without AI it never travels. */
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

	private static boolean wokeSome(Optional<BloodPool> pool, float from) {
		return pool.map(found -> found.amount() < from).orElse(true);
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static int charge(LivingEntity body) {
		return SchoolStates.levels(body, SchoolState.DISRUPTED);
	}

	/** Every block from (x0, 1, z0) to (x1, 3, z1) is still air: the pool set nothing. */
	private static void nothingSet(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = 1; y <= 3; y++) {
					BlockState state = helper.getBlockState(new BlockPos(x, y, z));
					helper.assertTrue(state.isAir(), "woken Ductilis blood set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
			}
		}
	}

	// ── Slight: the live pool ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolGoesLiveAndChargesTheHuskStandingInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 8, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 401L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == DUCTILIS && until - helper.getLevel().getGameTime() == DuctilisWakingRules.LIVE_TICKS,
				"the pool did not go live for " + DuctilisWakingRules.LIVE_TICKS + " ticks: " + turned);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_DUCTILIS) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Ductilis wake did not open Woken Ductilis and Ground Blood");
		SympathyService.visit(player, RandomSource.create(403L));
		helper.assertTrue(charge(in) == DuctilisWakingRules.SHOCK_LEVELS, "the husk standing in the live pool was not charged: " + charge(in));
		helper.assertTrue(charge(beside) == 0 && charge(cow) == 0, "the husk beside the pool or the cow in it was charged");
		helper.assertTrue(lost(in) == 0.0F, "the shock wounded the husk");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the shock did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		long second = helper.getLevel().getGameTime() + DuctilisWakingRules.SHOCK_GAP;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= second, "the next shock is not due"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(407L));
					helper.assertTrue(charge(in) == 2 * DuctilisWakingRules.SHOCK_LEVELS, "the next shock did not charge: " + charge(in));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the pool is still live"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(409L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its turn");
					nothingSet(helper, 2, 8, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void aTurnedPoolIsAConductorOnlyWhileItLiesLive(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 7);
		var level = helper.getLevel();
		BloodPool live = pool(helper, player, 3.5D, 3.5D, 20.0F);
		BloodPool flame = pool(helper, player, 8.5D, 3.5D, 20.0F, EnumBloodTemper.FLAMMEUS);
		BlockPos over = helper.absolutePos(new BlockPos(3, 1, 3));
		BlockPos overFlame = helper.absolutePos(new BlockPos(8, 1, 3));
		Husk standing = body(helper, EntityType.HUSK, 3, 3);
		helper.assertFalse(ConductionManager.isConductor(level, over), "an unturned pool conducted");
		helper.assertFalse(ConductionManager.conductive(standing), "a husk in an unturned pool conducted");
		BloodPools.turn(level, live, DUCTILIS, 30);
		BloodPools.turn(level, flame, EnumBloodTemper.FLAMMEUS, 30);
		helper.assertTrue(ConductionManager.isConductor(level, over), "a live pool's cell is no conductor");
		helper.assertFalse(ConductionManager.isConductor(level, overFlame), "a pool turned as another Temper conducted");
		helper.assertFalse(ConductionManager.isConductor(level, helper.absolutePos(new BlockPos(6, 1, 6))), "bare floor conducted");
		helper.assertTrue(ConductionManager.conductive(standing), "a husk standing in a live pool was not on a conductor");
		helper.assertTrue(ConductionManager.graph(level, over).contains(over), "the conductor graph did not take the live pool's cell");
		long ends = level.getGameTime() + 30;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= ends, "the turn has not ended"))
				.thenExecute(() -> {
					helper.assertFalse(ConductionManager.isConductor(level, over), "the pool conducted after its turn ended");
					helper.assertFalse(ConductionManager.conductive(standing), "the husk stayed on a conductor after the turn");
					captured.close();
				})
				.thenSucceed();
	}

	// ── Middle: the arc ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aMiddlePoolArcsToTheNearestAndJumpsToOneMore(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk first = body(helper, EntityType.HUSK, 6, 4);
			Husk second = body(helper, EntityType.HUSK, 8, 4);
			Husk third = body(helper, EntityType.HUSK, 10, 7);
			Cow cow = body(helper, EntityType.COW, 6, 6);
			helper.assertTrue(visitUntil(helper, player, laid, 411L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			for (Husk husk : List.of(first, second)) {
				helper.assertTrue(Math.abs(lost(husk) - DuctilisWakingRules.ARC_DAMAGE) < 1.0E-4F && charge(husk) == DuctilisWakingRules.ARC_LEVELS,
						"an arced husk took " + lost(husk) + " and " + charge(husk) + " levels");
			}
			helper.assertTrue(lost(third) == 0.0F && charge(third) == 0, "a plain arc jumped twice");
			helper.assertTrue(lost(cow) == 0.0F && charge(cow) == 0, "the arc struck the cow");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
					"the arc did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
			nothingSet(helper, 2, 10, 2, 8);
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aBodyCarryingLodestoneOrChargePassesTheArcOneJumpFurther(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk first = body(helper, EntityType.HUSK, 6, 4);
			Husk second = body(helper, EntityType.HUSK, 8, 4);
			Husk third = body(helper, EntityType.HUSK, 10, 7);
			SchoolStates.apply(player, first, SchoolState.LODESTONE, 400, 1);
			helper.assertTrue(visitUntil(helper, player, laid, 413L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			for (Husk husk : List.of(first, second, third)) {
				helper.assertTrue(Math.abs(lost(husk) - DuctilisWakingRules.ARC_DAMAGE) < 1.0E-4F,
						"the arc did not run on through the conductor: a husk took " + lost(husk));
			}
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theArcNeedsAClearLine(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk walled = body(helper, EntityType.HUSK, 4, 2);
			Husk open = body(helper, EntityType.HUSK, 7, 5);
			helper.assertTrue(visitUntil(helper, player, laid, 417L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			helper.assertTrue(lost(walled) == 0.0F && charge(walled) == 0, "the arc reached a husk behind a wall");
			helper.assertTrue(lost(open) > 0.0F, "the arc did not reach the husk in the open");
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	// ── Major: the impulse ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void anImpulseJumpsBodyToBodyAndSeizesAFullStack(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 80.0F);
		Husk first = body(helper, EntityType.HUSK, 6, 4);
		Husk second = body(helper, EntityType.HUSK, 8, 4);
		Husk third = body(helper, EntityType.HUSK, 8, 7);
		Husk fourth = body(helper, EntityType.HUSK, 10, 1);
		Cow cow = body(helper, EntityType.COW, 7, 2);
		SchoolHitHelper.charge(player, second, 1);
		SchoolStates.setLevels(second, SchoolState.DISRUPTED, SchoolStates.cap(player, SchoolState.DISRUPTED));
		helper.assertFalse(Paralysis.isParalyzed(second), "the fixture paralysed the stacked husk");
		helper.assertTrue(visitUntil(helper, player, laid, 421L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(DuctilisWakingSession.crossingTo(first) && lost(first) == 0.0F, "the impulse did not leave for the nearest husk");
		float damage = DuctilisWakingRules.impulseDamage(80.0F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(DuctilisWakingSession.remembers(player.getUUID()), "the impulse is still travelling"))
				.thenExecute(() -> {
					for (Husk husk : List.of(first, second, third)) {
						helper.assertTrue(Math.abs(lost(husk) - damage) < 1.0E-3F, "a husk the impulse reached took " + lost(husk) + ", not " + damage);
					}
					helper.assertTrue(lost(fourth) == 0.0F, "the impulse jumped past its " + DuctilisWakingRules.hops(80.0F) + " hops");
					helper.assertTrue(lost(cow) == 0.0F, "the impulse struck the cow");
					helper.assertTrue(Paralysis.isParalyzed(second), "the husk at a full stack was not seized");
					helper.assertFalse(Paralysis.isParalyzed(first) || Paralysis.isParalyzed(third), "a husk short of a full stack was seized");
					nothingSet(helper, 2, 10, 2, 8);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void aBossTakesTheImpulseButIsNeverSeized(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		Husk next = body(helper, EntityType.HUSK, 9, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 423L, Optional::isEmpty), "the major pool never woke");
		float damage = DuctilisWakingRules.impulseDamage(20.0F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(DuctilisWakingSession.remembers(player.getUUID()), "the impulse is still travelling"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(wither) - damage) < 1.0E-3F, "the boss took " + lost(wither) + ", not " + damage);
					helper.assertFalse(Paralysis.isParalyzed(wither) || charge(wither) > 0, "the boss was seized or charged");
					helper.assertTrue(Math.abs(lost(next) - damage) < 1.0E-3F, "the impulse did not jump on from the boss: " + lost(next));
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void anImpulseWhoseBodyDiesEndsAndTheSpillersImpulsesAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 80.0F);
		Husk husk = body(helper, EntityType.HUSK, 7, 4);
		Husk beyond = body(helper, EntityType.HUSK, 9, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 427L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(DuctilisWakingSession.crossingTo(husk), "no impulse left for the husk");
		husk.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(DuctilisWakingSession.impulses(player) == 0, "the impulse ran on after its body was gone"))
				.thenExecute(() -> {
					helper.assertTrue(lost(beyond) == 0.0F, "an impulse whose body was gone jumped on");
					helper.assertFalse(DuctilisWakingSession.remembers(player.getUUID()), "the ended impulse was left in session state");
					Vec3 from = Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
					for (int i = 0; i < DuctilisWakingRules.MOST_IMPULSES + 3; i++) {
						DuctilisWakingSession.send(player, helper.getLevel(), from, beyond, 10.0F, 1);
					}
					helper.assertTrue(DuctilisWakingSession.impulses(player) == DuctilisWakingRules.MOST_IMPULSES,
							"a spiller kept " + DuctilisWakingSession.impulses(player) + " impulses, past " + DuctilisWakingRules.MOST_IMPULSES);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(DuctilisWakingSession.remembers(player.getUUID()), "logging out left the spiller's impulses");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aSmallPoolsImpulseReachesOneBody(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Husk other = body(helper, EntityType.HUSK, 8, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 429L, Optional::isEmpty), "the major pool never woke");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(DuctilisWakingSession.remembers(player.getUUID()), "the impulse is still travelling"))
				.thenExecute(() -> {
					helper.assertTrue(lost(near) > 0.0F && lost(other) == 0.0F, "a 10 mL pool's impulse did not stop at one body");
					captured.close();
				})
				.thenSucceed();
	}
}
