package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingSession;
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
 * Ground blood, stage 3: Mortem blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight rots the pool into a bed that lays Necrosis on what stands in it once a gap, and is gone when its turn ends;
 * middle sends mold over the nearest enemy, whose next blow from anyone (not damage over time) reopens the tick after,
 * once, and mold that meets no blow runs out; major sends a fruiting body to ride the nearest enemy, wounding it in pulses
 * for the major damage, and a host that dies under it seeds the enemies round it once, a seeded body never seeding in
 * turn. A boss takes all of it. Husks stand in for enemies under a stone roof.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class MortemWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "mortem_waking";
	private static final EnumBloodTemper MORTEM = EnumBloodTemper.MORTEM;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private MortemWakingGameTests() {
	}

	// ── Review fixes: what opens the mold ──

	/** Woken blood is not a blow: a woken strike on a molded body leaves the mold waiting for a real one. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void wokenDamageNeverReopensTheMold(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		Husk molded = body(helper, EntityType.HUSK, 6, 4);
		Vec3 mouth = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(4.5D, 0.1D, 4.5D);
		MortemWakingSession.mold(player, helper.getLevel(), molded, mouth, 1);
		helper.assertTrue(MortemWakingSession.molded(molded), "the fixture's mold did not take the husk");
		molded.invulnerableTime = 0;
		molded.hurt(SympathyService.damage(player), 1.0F);
		helper.startSequence()
				.thenExecuteAfter(MortemWakingRules.REOPEN_DELAY + 2, () -> {
					helper.assertTrue(MortemWakingSession.molded(molded), "woken damage reopened the mold");
					helper.assertTrue(Math.abs(lost(molded) - 1.0F) < 1.0E-4F, "the woken strike reopened the wound: " + lost(molded));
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
		return harbinger(captured, helper, x, z, MORTEM, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, MORTEM, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, MORTEM, 100);
	}

	/** {@code ml} of Mortem blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(MORTEM)), PIG, spiller);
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

	private static boolean rotting(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.NECROSIS);
	}

	/** A blow from {@code by}: a mob's melee, which opens a wound. */
	private static void strike(LivingEntity body, LivingEntity by, float amount) {
		body.invulnerableTime = 0;
		body.hurt(body.damageSources().mobAttack(by), amount);
	}

	/** Every block from (x0, 1, z0) to (x1, 3, z1) is still air: the pool set nothing. */
	private static void nothingSet(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				for (int y = 1; y <= 3; y++) {
					BlockState state = helper.getBlockState(new BlockPos(x, y, z));
					helper.assertTrue(state.isAir(), "woken Mortem blood set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
			}
		}
	}

	// ── Slight: the rot ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolRotsAndLaysNecrosisOnTheHuskStandingInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 401L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == MORTEM && until - helper.getLevel().getGameTime() == MortemWakingRules.ROT_TICKS,
				"the pool did not rot for " + MortemWakingRules.ROT_TICKS + " ticks: " + turned);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_MORTEM) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Mortem wake did not open Woken Mortem and Ground Blood");
		SympathyService.visit(player, RandomSource.create(403L));
		helper.assertTrue(rotting(in), "the husk standing in the rot took no Necrosis");
		helper.assertFalse(rotting(beside) || rotting(cow), "the husk beside the pool or the cow in it took Necrosis");
		helper.assertTrue(lost(in) == 0.0F, "the rot wounded the husk");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the rot did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the rot still lies"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(409L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its rot");
					nothingSet(helper, 2, 7, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Middle: the mold ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void moldTakesTheNearestAndItsNextBlowReopensTheTickAfterOnce(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Husk far = body(helper, EntityType.HUSK, 4, 8);
		Cow cow = body(helper, EntityType.COW, 4, 3);
		helper.assertTrue(visitUntil(helper, player, laid, 411L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(MortemWakingSession.molded(near), "mold did not take the nearest husk");
		helper.assertFalse(MortemWakingSession.molded(far) || MortemWakingSession.molded(cow), "mold took the far husk or the cow");
		helper.assertTrue(lost(near) == 0.0F && !rotting(near), "the mold wounded or rotted the husk as it took it");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
				"the mold did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
		// Damage over time opens no wound.
		near.invulnerableTime = 0;
		near.hurt(near.damageSources().magic(), 1.0F);
		long[] struckAt = {-1L};
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(MortemWakingSession.molded(near) && Math.abs(lost(near) - 1.0F) < 1.0E-4F,
							"damage over time reopened the wound: " + lost(near));
					strike(near, far, 2.0F);
					struckAt[0] = helper.getLevel().getGameTime();
					helper.assertTrue(Math.abs(lost(near) - 3.0F) < 1.0E-4F, "the wound reopened on the blow itself: " + lost(near));
				})
				.thenWaitUntil(() -> helper.assertFalse(MortemWakingSession.molded(near), "the wound has not reopened"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - struckAt[0] <= MortemWakingRules.REOPEN_DELAY + 1,
							"the wound reopened late");
					helper.assertTrue(Math.abs(lost(near) - (3.0F + MortemWakingRules.REOPEN_DAMAGE)) < 1.0E-4F,
							"the reopening did not deal " + MortemWakingRules.REOPEN_DAMAGE + ": " + lost(near));
					helper.assertTrue(rotting(near), "the reopening laid no Necrosis");
					strike(near, far, 2.0F);
				})
				.thenExecuteAfter(3, () -> {
					helper.assertTrue(Math.abs(lost(near) - (5.0F + MortemWakingRules.REOPEN_DAMAGE)) < 1.0E-4F,
							"the wound reopened twice: " + lost(near));
					helper.assertTrue(lost(far) == 0.0F && lost(cow) == 0.0F, "a bystander was wounded");
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "the spent mold was left in session state");
					nothingSet(helper, 0, 10, 0, 3);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 160)
	public static void moldThatMeetsNoBlowRunsOutAndABossIsMoldedToo(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		Vec3 witherAt = wither.position();
		helper.assertTrue(visitUntil(helper, player, laid, 413L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(MortemWakingSession.molded(wither), "mold did not take the boss");
		long took = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(MortemWakingSession.molded(wither), "the mold still holds"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - took >= MortemWakingRules.MOLD_TICKS, "the mold ran out early");
					helper.assertTrue(lost(wither) == 0.0F, "mold that met no blow wounded the boss");
					helper.assertTrue(wither.position().distanceTo(witherAt) < 1.0E-6D, "the boss was moved");
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "run-out mold was left in session state");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void moldNeedsAClearLine(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk walled = body(helper, EntityType.HUSK, 4, 2);
			Husk open = body(helper, EntityType.HUSK, 7, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 415L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			helper.assertFalse(MortemWakingSession.molded(walled), "mold took a husk behind a wall");
			helper.assertTrue(MortemWakingSession.molded(open), "mold did not take the husk in the open");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "logging out left the spiller's mold");
		}
		helper.succeed();
	}

	// ── Major: the fruiting body ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aFruitingBodyRidesTheNearestAndDealsTheMajorDamageInPulses(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Husk far = body(helper, EntityType.HUSK, 4, 7);
		helper.assertTrue(visitUntil(helper, player, laid, 421L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(MortemWakingSession.ridden(near) && !MortemWakingSession.ridden(far) && MortemWakingSession.fruits(player) == 1,
				"the fruiting body did not ride the nearest husk alone");
		helper.assertTrue(lost(near) == 0.0F, "the fruiting body wounded its host as it took hold");
		long took = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenExecuteAfter(MortemWakingRules.PULSE_GAP + 1, () -> helper.assertTrue(
						Math.abs(lost(near) - MortemWakingRules.pulse(20.0F)) < 1.0E-3F, "the first pulse dealt " + lost(near)))
				.thenWaitUntil(() -> helper.assertFalse(MortemWakingSession.ridden(near), "the fruiting body still rides"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - took >= MortemWakingRules.FRUIT_TICKS, "the ride ended early");
					helper.assertTrue(Math.abs(lost(near) - SympathyRules.majorDamage(20.0F)) < 1.0E-3F,
							"the ride dealt " + lost(near) + ", not " + SympathyRules.majorDamage(20.0F));
					helper.assertTrue(lost(far) == 0.0F, "the far husk was wounded");
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "the ended ride was left in session state");
					nothingSet(helper, 2, 8, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 120)
	public static void aHostThatDiesRiddenSeedsItsNeighboursOnceAndASeededBodyNeverSeeds(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk host = body(helper, EntityType.HUSK, 6, 4);
		host.setHealth(1.0F);
		Husk seeded = body(helper, EntityType.HUSK, 8, 4);
		Husk further = body(helper, EntityType.HUSK, 8, 7);
		Cow cow = body(helper, EntityType.COW, 7, 3);
		helper.assertTrue(visitUntil(helper, player, laid, 423L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(MortemWakingSession.ridden(host), "the fruiting body did not ride the nearest husk");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(host.isAlive(), "the host has not died"))
				.thenExecute(() -> {
					helper.assertTrue(MortemWakingRules.seeds(10.0F) == 1, "a 10 mL pool seeds one");
					helper.assertTrue(rotting(seeded) && Math.abs(lost(seeded) - MortemWakingRules.SEED_DAMAGE) < 1.0E-4F,
							"the nearest neighbour was not seeded: " + lost(seeded));
					helper.assertTrue(MortemWakingSession.seeded(seeded), "the seeded husk is not remembered as seeded");
					helper.assertFalse(rotting(further) || lost(further) > 0.0F, "a 10 mL pool seeded past its one");
					helper.assertFalse(rotting(cow) || lost(cow) > 0.0F, "the cow was seeded");
					// A fruiting body riding the seeded husk falls with it and seeds nothing.
					seeded.setHealth(1.0F);
					MortemWakingSession.ride(player, helper.getLevel(), seeded, 10.0F, seeded.position(), 7);
				})
				.thenWaitUntil(() -> helper.assertFalse(seeded.isAlive(), "the seeded husk has not died"))
				.thenExecuteAfter(2, () -> {
					helper.assertFalse(rotting(further) || lost(further) > 0.0F, "a seeded body seeded in turn");
					helper.assertFalse(MortemWakingSession.ridden(seeded), "the fallen fruiting body still rides");
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "logging out left the spiller's seeded bodies");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void aFruitingBodyWhoseHostIsGoneIsDroppedSeedingNothingAndTheSpillersAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk host = body(helper, EntityType.HUSK, 6, 4);
		Husk beside = body(helper, EntityType.HUSK, 7, 5);
		helper.assertTrue(visitUntil(helper, player, laid, 427L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(MortemWakingSession.ridden(host), "no fruiting body rode the husk");
		host.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(MortemWakingSession.fruits(player) == 0, "the fruiting body rode on after its host was gone"))
				.thenExecute(() -> {
					helper.assertFalse(rotting(beside) || lost(beside) > 0.0F, "a host that left the level seeded its neighbour");
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "the dropped ride was left in session state");
					for (int i = 0; i < MortemWakingRules.MOST_FRUITS + 3; i++) {
						Husk more = body(helper, EntityType.HUSK, 1 + i % 8, 1);
						MortemWakingSession.ride(player, helper.getLevel(), more, 10.0F, more.position(), i);
					}
					helper.assertTrue(MortemWakingSession.fruits(player) == MortemWakingRules.MOST_FRUITS,
							"a spiller kept " + MortemWakingSession.fruits(player) + " fruiting bodies, past " + MortemWakingRules.MOST_FRUITS);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(MortemWakingSession.remembers(player.getUUID()), "logging out left the spiller's fruiting bodies");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aFruitingBodyRidesABossForItsWholeDamage(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		Vec3 witherAt = wither.position();
		helper.assertTrue(visitUntil(helper, player, laid, 429L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(MortemWakingSession.ridden(wither), "the fruiting body did not ride the boss");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(MortemWakingSession.ridden(wither), "the fruiting body still rides"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(wither) - SympathyRules.majorDamage(20.0F)) < 1.0E-3F,
							"the boss took " + lost(wither) + ", not " + SympathyRules.majorDamage(20.0F));
					helper.assertTrue(wither.position().distanceTo(witherAt) < 1.0E-6D, "the boss was moved");
					captured.close();
				})
				.thenSucceed();
	}
}
