package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BorrowedBloodReserve;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingStrains;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.world.ground.GroundNetwork;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills;
import com.vincenthuto.hemomancy.common.world.ground.pool.SpillRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyReactions;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.TurnedHost;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.TurnedTouch;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * Ground blood, stage 2: the waking engine with a real player whose Temperament is set, visited with a seeded random.
 * A stand-in reaction is lent to one Temper for each test's synchronous body and put back before it returns; the tests
 * run in a batch of their own, apart from the schools' real reactions. Pools are told apart by their spiller.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class SympathyGameTests {
	/** The suite's own 32 by 24 empty room. */
	private static final String EMPTY = "empty";
	private static final String BATCH = "sympathy";
	/**
	 * The Temper the stand-in reactions are lent to. Every school's ladder is registered now (Tenebris's since stage 3), so
	 * each lend stands in for Tenebris's own and puts it back; Tenebris's host (a Veil on a spiller standing in a turned
	 * pool) stays, and nothing here reads a Veil.
	 */
	private static final EnumBloodTemper TEMPER = EnumBloodTemper.TENEBRIS;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private SympathyGameTests() {
	}

	// ── Fixtures ──

	/** A stand-in reaction: it records each waking and spends what {@code spend} says. */
	private static final class Recorder implements WokenReaction {
		private final boolean needsEnemy;
		private final ToDoubleFunction<Waking> spend;
		final List<Waking> wakes = new ArrayList<>();

		Recorder(boolean needsEnemy, ToDoubleFunction<Waking> spend) {
			this.needsEnemy = needsEnemy;
			this.spend = spend;
		}

		static Recorder spending(float ml) {
			return new Recorder(false, waking -> ml);
		}

		@Override
		public boolean needsEnemy() {
			return needsEnemy;
		}

		@Override
		public float wake(Waking waking) {
			wakes.add(waking);
			return (float) spend.applyAsDouble(waking);
		}
	}

	/** A stand-in turned pool's touch: it records each body it was handed. */
	private static final class Toucher implements TurnedTouch {
		final List<LivingEntity> touched = new ArrayList<>();

		@Override
		public void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
			touched.add(enemy);
		}
	}

	private static void floor(GameTestHelper helper, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				helper.setBlock(new BlockPos(x, 0, z), Blocks.POLISHED_ANDESITE);
				for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
			}
		}
	}

	/** A Harbinger standing on the floor at (x, 1, z), with {@code alignments} as Temper then alignment pairs. */
	private static ServerPlayer harbinger(CapturedPlayer captured, GameTestHelper helper, int x, int z, Object... alignments) {
		ServerPlayer player = captured.player;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5_000.0D);
		volume.setBloodVolume(5_000.0D);
		lean(player, alignments);
		Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z)));
		player.setPos(feet.x, feet.y, feet.z);
		return player;
	}

	/** Sets {@code player}'s Temperament to the given Temper then alignment pairs, every other Temper at nothing. */
	private static void lean(ServerPlayer player, Object... alignments) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper temper : EnumBloodTemper.values()) temperament.setTemperAlignment(temper, 0.0F);
		for (int i = 0; i < alignments.length; i += 2) {
			temperament.setTemperAlignment((EnumBloodTemper) alignments[i], ((Number) alignments[i + 1]).floatValue());
		}
	}

	/** {@code ml} of {@code tempers} blood credited to {@code spiller}, lying on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml, EnumBloodTemper... tempers) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(tempers)),
				PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + floor);
		return laid.get();
	}

	private static <T extends Mob> T body(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		return mob;
	}

	private static Optional<BloodPool> now(GameTestHelper helper, BloodPool pool) {
		return BloodPools.current(helper.getLevel(), pool);
	}

	/** Visits {@code spiller}'s pools up to {@code most} times on one seeded random; returns how many it took to wake. */
	private static int visitsUntil(ServerPlayer spiller, Recorder recorder, long seed, int most) {
		RandomSource random = RandomSource.create(seed);
		for (int visit = 1; visit <= most; visit++) {
			SympathyService.visit(spiller, random);
			if (!recorder.wakes.isEmpty()) return visit;
		}
		return -1;
	}

	/** The visit at which a lone pool rolling {@code chance} on {@code seed} first passes, when nothing else rolls. */
	private static int firstPassing(long seed, float chance) {
		RandomSource random = RandomSource.create(seed);
		for (int visit = 1; ; visit++) {
			if (random.nextFloat() < chance) return visit;
		}
	}

	private static boolean alongTheRed(ServerPlayer player) {
		AdvancementHolder holder = player.server.getAdvancements().get(HarbingerAdvancementGranter.ADV_STAIN_RUN);
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	// ── The roll ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void withNoLeanNothingWakes(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder slight = Recorder.spending(1.0F), middle = Recorder.spending(1.0F), major = Recorder.spending(1.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, middle, major)) {
			ServerPlayer player = harbinger(captured, helper, 2, 4);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
			body(helper, EntityType.ZOMBIE, 5, 4);
			helper.assertTrue(visitsUntil(player, slight, 7L, MANY) < 0 && middle.wakes.isEmpty() && major.wakes.isEmpty(),
					"a Harbinger with no lean woke their blood");
			helper.assertTrue(now(helper, laid).map(BloodPool::amount).orElse(0.0F) == 20.0F, "the unwoken pool lost blood");
			helper.assertFalse(alongTheRed(player), "nothing woke, yet Along the Red was granted");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aSlightLeanWakesWhenItsChanceRollsAndSpendsWhatTheReactionSpent(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder slight = Recorder.spending(3.0F), middle = Recorder.spending(1.0F), major = Recorder.spending(1.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, middle, major)) {
			ServerPlayer player = harbinger(captured, helper, 2, 4, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
			long seed = 11L;
			int woke = visitsUntil(player, slight, seed, MANY);
			helper.assertTrue(woke == firstPassing(seed, SympathyRules.SLIGHT_CHANCE),
					"the slight pool woke at visit " + woke + ", not where its chance first rolled");
			helper.assertTrue(middle.wakes.isEmpty() && major.wakes.isEmpty(), "a slight lean woke a higher step");
			helper.assertTrue(slight.wakes.getFirst().pool().id() == laid.id(), "the wrong pool woke");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 17.0F) < 1.0E-4F,
					"the pool did not lose what the reaction spent: " + now(helper, laid));
			helper.assertTrue(alongTheRed(player), "the first waking did not grant Along the Red");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aMajorLeanWaitsForAnEnemyThenWakes(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder slight = Recorder.spending(1.0F), middle = Recorder.spending(1.0F);
		Recorder major = new Recorder(true, waking -> waking.pool().amount());
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, middle, major)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 100);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
			helper.assertTrue(visitsUntil(player, major, 3L, MANY) < 0, "a major pool woke with no enemy in reach");
			helper.assertTrue(slight.wakes.isEmpty() && middle.wakes.isEmpty(), "a major pool fell back to a lower step");
			Zombie zombie = body(helper, EntityType.ZOMBIE, 6, 4);
			helper.assertTrue(visitsUntil(player, major, 5L, MANY) > 0, "a major pool never woke with a zombie two blocks off");
			helper.assertTrue(major.wakes.getFirst().enemies().equals(List.of(zombie)),
					"the reaction was handed the wrong enemies: " + major.wakes.getFirst().enemies());
			helper.assertTrue(now(helper, laid).isEmpty(), "a reaction that spent the whole pool left it lying");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void onlyBodiesInTheFightAreEnemies(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 100);
			Cow cow = body(helper, EntityType.COW, 4, 3);
			Villager villager = body(helper, EntityType.VILLAGER, 4, 5);
			Zombie zombie = body(helper, EntityType.ZOMBIE, 5, 4);
			Vec3 centre = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 4)));
			List<LivingEntity> enemies = SympathyService.enemies(player, centre, SympathyRules.REACH, SympathyRules.MAX_TARGETS);
			helper.assertTrue(enemies.equals(List.of(zombie)), "livestock or a villager were taken for enemies: " + enemies);
			cow.hurt(player.damageSources().playerAttack(player), 1.0F);
			helper.assertTrue(SympathyService.inFight(player, cow), "a cow the Harbinger just hit is not in their fight");
			enemies = SympathyService.enemies(player, centre, SympathyRules.REACH, SympathyRules.MAX_TARGETS);
			helper.assertTrue(enemies.contains(cow) && enemies.contains(zombie) && !enemies.contains(villager),
					"the hit cow did not join the fight, or the villager did: " + enemies);
			helper.assertTrue(SympathyService.enemies(player, centre, SympathyRules.REACH, 1).size() == 1,
					"a reaction reached more bodies than it may");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aTackyPoolReactsOneStepLowerAndADryOneNever(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder slight = Recorder.spending(0.0F), middle = Recorder.spending(0.0F), major = Recorder.spending(0.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, middle, major)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 50, EnumBloodTemper.ANIMUS, 50);
			long now = helper.getLevel().getGameTime();
			BloodPool tacky = BloodPools.rewet(helper.getLevel(), pool(helper, player, 4.5D, 2.5D, 20.0F, TEMPER),
					now - BloodPoolRules.WET_TICKS - 10L).orElseThrow();
			BloodPool dry = BloodPools.rewet(helper.getLevel(), pool(helper, player, 4.5D, 6.5D, 20.0F, TEMPER),
					now - BloodPoolRules.WET_TICKS - BloodPoolRules.TACKY_TICKS - 10L).orElseThrow();
			RandomSource random = RandomSource.create(13L);
			for (int i = 0; i < MANY; i++) SympathyService.visit(player, random);
			helper.assertTrue(middle.wakes.isEmpty() && major.wakes.isEmpty(), "a middle lean woke a tacky pool at its own step");
			helper.assertFalse(slight.wakes.isEmpty(), "the tacky pool never woke one step lower");
			helper.assertTrue(slight.wakes.stream().allMatch(waking -> waking.pool().id() == tacky.id()),
					"the dry pool woke: " + dry.id());
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aPoolBeyondRangeNeverWakes(GameTestHelper helper) {
		floor(helper, 0, 21, 0, 8);
		Recorder each = Recorder.spending(0.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, each, each, each)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 100);
			BloodPool near = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
			BloodPool far = pool(helper, player, 19.0D, 4.5D, 20.0F, TEMPER);
			helper.assertTrue(far.anchor().distanceTo(player.position()) > 17.0D, "the far pool is not 17 blocks off");
			RandomSource random = RandomSource.create(17L);
			for (int i = 0; i < MANY; i++) SympathyService.visit(player, random);
			helper.assertFalse(each.wakes.isEmpty(), "the near pool never woke");
			helper.assertTrue(each.wakes.stream().allMatch(waking -> waking.pool().id() == near.id()),
					"a pool beyond " + SympathyRules.RANGE + " blocks woke");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void anotherHarbingersPoolNeverWakesForThem(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder each = Recorder.spending(0.0F);
		try (CapturedPlayer first = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, each, each, each)) {
			ServerPlayer one = harbinger(first, helper, 1, 4, TEMPER, 100);
			ServerPlayer two = harbinger(second, helper, 1, 5, EnumBloodTemper.ANIMUS, 100);
			BloodPool theirs = pool(helper, two, 3.5D, 4.5D, 20.0F, TEMPER);
			RandomSource random = RandomSource.create(19L);
			for (int i = 0; i < MANY; i++) SympathyService.visit(one, random);
			helper.assertTrue(each.wakes.isEmpty(), "another Harbinger's pool woke for a stranger's lean");
			for (int i = 0; i < MANY; i++) SympathyService.visit(two, random);
			helper.assertTrue(each.wakes.isEmpty(), "a pool woke for a spiller who does not lean its way");
			helper.assertTrue(now(helper, theirs).isPresent(), "the pool did not lie on");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theLeanIsReadAtTheRollNotTheSpill(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Recorder slight = Recorder.spending(0.0F), middle = Recorder.spending(0.0F), major = Recorder.spending(0.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, middle, major)) {
			ServerPlayer player = harbinger(captured, helper, 2, 4);
			pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
			RandomSource random = RandomSource.create(23L);
			for (int i = 0; i < MANY; i++) SympathyService.visit(player, random);
			helper.assertTrue(slight.wakes.isEmpty() && middle.wakes.isEmpty() && major.wakes.isEmpty(), "unleaned blood woke");
			lean(player, TEMPER, 100);
			for (int i = 0; i < MANY && major.wakes.isEmpty(); i++) SympathyService.visit(player, random);
			helper.assertTrue(!major.wakes.isEmpty() && slight.wakes.isEmpty() && middle.wakes.isEmpty(),
					"the pool did not wake at the lean grown after the spill");
		}
		helper.succeed();
	}

	// ── A turned pool ──

	/**
	 * A reaction that turns the pool for 20 ticks: the pool rolls no more, Absorption takes nothing from it, the turn
	 * alone earns Along the Red, and once the turn ends the next visit takes it whole as woken blood.
	 */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 120)
	public static void aTurnedPoolRollsNoMoreGivesNothingBackAndIsGoneWhenItsTurnEnds(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harbinger(captured, helper, 4, 4, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
		HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(4_000.0D);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
		Recorder slight = new Recorder(false, waking -> {
			BloodPools.turn(waking.level(), waking.pool(), TEMPER, 20);
			return 0.0F;
		});
		Recorder other = Recorder.spending(0.0F);
		try (SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, other, other)) {
			helper.assertTrue(visitsUntil(player, slight, 29L, MANY) > 0, "the slight pool never turned");
			BloodPool turned = now(helper, laid).orElseThrow();
			helper.assertTrue(turned.turnedAs() == TEMPER && BloodPools.turned(turned, helper.getLevel().getGameTime()),
					"the reaction did not turn the pool: " + turned);
			helper.assertTrue(alongTheRed(player), "a turn alone did not grant Along the Red");
			RandomSource random = RandomSource.create(31L);
			for (int i = 0; i < MANY; i++) SympathyService.visit(player, random);
			helper.assertTrue(slight.wakes.size() == 1 && other.wakes.isEmpty(), "a turned pool rolled again");
			player.setXRot(90.0F);
			player.setYRot(0.0F);
			helper.assertTrue(GroundNetwork.tryAbsorb(player, 4.0D), "Absorption aimed down at the turned pool found nothing");
			helper.assertTrue(HemoCapabilityAccess.getBloodVolume(player).getBloodVolume() == 4_000.0D,
					"Absorption drew blood back out of a turned pool");
			helper.assertTrue(now(helper, laid).map(BloodPool::amount).orElse(0.0F) == 20.0F, "Absorption took from a turned pool");
		}
		long until = now(helper, laid).orElseThrow().turnedUntil();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the turn has not ended"))
				.thenExecute(() -> {
					try {
						SympathyService.visit(player, RandomSource.create(37L));
						helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its turn");
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── A turned pool's touch ──

	/**
	 * The stand-in touch's gap, short so the tests stay short. These tests hold a lent ladder across ticks, so each runs in
	 * a batch of its own.
	 */
	private static final int TOUCH_GAP = 10;

	/**
	 * A pool turned by its slight reaction touches the zombie standing in it once a gap and spends 2 mL each time; the
	 * zombie beside it and the cow in it are never touched.
	 */
	@GameTest(template = EMPTY, batch = BATCH + "_touch_gap", timeoutTicks = 80)
	public static void aTurnedPoolTouchesTheEnemyStandingInItOnTheGap(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harbinger(captured, helper, 1, 1, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER);
		Zombie in = body(helper, EntityType.ZOMBIE, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		body(helper, EntityType.ZOMBIE, 6, 4);
		Toucher toucher = new Toucher();
		Recorder slight = new Recorder(false, waking -> {
			BloodPools.turn(waking.level(), waking.pool(), TEMPER, SympathyRules.TURNED_TICKS);
			return 0.0F;
		});
		Recorder other = Recorder.spending(0.0F);
		SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, other, other, toucher, TOUCH_GAP);
		long[] first = new long[1];
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(visitsUntil(player, slight, 47L, MANY) > 0, "the slight pool never turned");
					helper.assertTrue(toucher.touched.isEmpty(), "the pool touched before its turn was visited");
					first[0] = helper.getLevel().getGameTime();
					SympathyService.visit(player, RandomSource.create(53L));
					SympathyService.visit(player, RandomSource.create(59L));
					helper.assertTrue(toucher.touched.equals(List.of(in)),
							"the turned pool did not touch only the zombie in it, once a gap: " + toucher.touched);
					helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 18.0F) < 1.0E-4F,
							"one touch did not spend 2 mL: " + now(helper, laid));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= first[0] + TOUCH_GAP, "the gap has not passed"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(61L));
					helper.assertTrue(toucher.touched.equals(List.of(in, in)), "the gap passed and the zombie was not touched again: "
							+ toucher.touched);
					helper.assertFalse(toucher.touched.contains(cow), "a cow standing in a turned pool was touched");
					helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 16.0F) < 1.0E-4F,
							"two touches did not spend 4 mL: " + now(helper, laid));
					lent.close();
					captured.close();
				})
				.thenSucceed();
	}

	/** A turned pool that runs dry is gone and touches no more; so is one whose turn ends, and nothing is left remembered. */
	@GameTest(template = EMPTY, batch = BATCH + "_touch_end", timeoutTicks = 100)
	public static void aTurnedPoolStopsTouchingWhenItRunsDryOrItsTurnEnds(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harbinger(captured, helper, 4, 7, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
		BloodPool small = BloodPools.turn(helper.getLevel(), pool(helper, player, 2.5D, 4.5D, 3.0F, TEMPER), TEMPER,
				SympathyRules.TURNED_TICKS);
		BloodPool brief = BloodPools.turn(helper.getLevel(), pool(helper, player, 7.5D, 4.5D, 20.0F, TEMPER), TEMPER, 15);
		Zombie inSmall = body(helper, EntityType.ZOMBIE, 2, 4);
		Zombie inBrief = body(helper, EntityType.ZOMBIE, 7, 4);
		Toucher toucher = new Toucher();
		Recorder each = Recorder.spending(0.0F);
		SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, each, each, each, toucher, TOUCH_GAP);
		long start = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(67L));
					helper.assertTrue(toucher.touched.size() == 2 && toucher.touched.containsAll(List.of(inSmall, inBrief)),
							"both turned pools did not touch their zombies: " + toucher.touched);
					helper.assertTrue(Math.abs(now(helper, small).map(BloodPool::amount).orElse(0.0F) - 1.0F) < 1.0E-4F,
							"the small pool did not spend 2 mL: " + now(helper, small));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= start + TOUCH_GAP, "the gap has not passed"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(71L));
					helper.assertTrue(toucher.touched.size() == 4, "the second gap did not touch both zombies: " + toucher.touched);
					helper.assertTrue(now(helper, small).isEmpty(), "the small pool spent its last blood and still lies");
					helper.assertTrue(now(helper, brief).isPresent(), "the brief pool went before its turn ended");
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= start + 2L * TOUCH_GAP, "the turn has not ended"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(73L));
					helper.assertTrue(now(helper, brief).isEmpty(), "the brief pool outlived its turn");
					helper.assertTrue(toucher.touched.size() == 4 && each.wakes.isEmpty(),
							"a dry or ended pool touched again, or rolled: " + toucher.touched);
					helper.assertFalse(SympathyService.remembers(player.getUUID()), "the ended touches were left in a session map");
					lent.close();
					captured.close();
				})
				.thenSucceed();
	}

	// ── A turned pool's host (stage 3) ──

	/**
	 * A pool turned as the lent Temper hosts its spiller at each visit while they stand in it; stepping onto an unturned
	 * pool, or off both, hosts nothing.
	 */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aTurnedPoolHostsItsSpillerOnlyWhileTheyStandInIt(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		List<BloodPool> hosted = new ArrayList<>();
		TurnedHost host = (level, spiller, pool) -> hosted.add(pool);
		Recorder each = Recorder.spending(0.0F);
		try (CapturedPlayer captured = CapturedPlayer.create(helper);
				SympathyReactions.Lent ladder = SympathyReactions.lendForTest(TEMPER, each, each, each);
				SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, host)) {
			ServerPlayer player = harbinger(captured, helper, 4, 4, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
			BloodPool turned = BloodPools.turn(helper.getLevel(), pool(helper, player, 4.5D, 4.5D, 20.0F, TEMPER), TEMPER,
					SympathyRules.TURNED_TICKS);
			pool(helper, player, 8.5D, 4.5D, 20.0F, TEMPER);
			SympathyService.visit(player, RandomSource.create(79L));
			helper.assertTrue(hosted.size() == 1 && hosted.getFirst().id() == turned.id(),
					"the turned pool did not host its spiller standing in it, once: " + hosted);
			SympathyService.visit(player, RandomSource.create(83L));
			helper.assertTrue(hosted.size() == 2, "the turned pool did not host its spiller again at the next visit");
			Vec3 onPlain = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(8, 1, 4)));
			player.setPos(onPlain.x, onPlain.y, onPlain.z);
			SympathyService.visit(player, RandomSource.create(89L));
			Vec3 off = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 1, 7)));
			player.setPos(off.x, off.y, off.z);
			SympathyService.visit(player, RandomSource.create(97L));
			helper.assertTrue(hosted.size() == 2, "a spiller off the turned pool, or on an unturned one, was hosted: " + hosted);
			helper.assertTrue(now(helper, turned).isPresent(), "the host spent the pool");
		}
		helper.succeed();
	}

	// ── What a turned pool covers (stage 3) ──

	/**
	 * {@code turnedCovers} is true for a point or a cell standing in a pool turned as that Temper, and false for another
	 * Temper, an unturned pool, a pool whose turn has ended and a point or cell outside.
	 */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aTurnedPoolCoversOnlyForItsOwnTemper(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		ServerLevel level = helper.getLevel();
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			BloodPool turned = BloodPools.turn(level, pool(helper, player, 3.5D, 4.5D, 20.0F, TEMPER), TEMPER, SympathyRules.TURNED_TICKS);
			BloodPool plain = pool(helper, player, 7.5D, 4.5D, 20.0F, TEMPER);
			BloodPool ended = BloodPools.turn(level, pool(helper, player, 7.5D, 1.5D, 20.0F, TEMPER), TEMPER, 0);
			Vec3 over = turned.anchor().add(0.0D, 0.5D, 0.0D);
			BlockPos cell = BlockPos.containing(over);
			helper.assertTrue(BloodPools.turnedCovers(level, over, TEMPER), "a point over the turned pool is not covered");
			helper.assertTrue(BloodPools.turnedCovers(level, cell, TEMPER), "the cell over the turned pool is not covered");
			helper.assertFalse(BloodPools.turnedCovers(level, over, EnumBloodTemper.ANIMUS), "the pool covered for another Temper");
			helper.assertFalse(BloodPools.turnedCovers(level, cell, EnumBloodTemper.ANIMUS), "the cell was covered for another Temper");
			Vec3 overPlain = plain.anchor().add(0.0D, 0.5D, 0.0D);
			helper.assertFalse(BloodPools.turnedCovers(level, overPlain, TEMPER), "an unturned pool covered");
			helper.assertFalse(BloodPools.turnedCovers(level, BlockPos.containing(overPlain), TEMPER), "an unturned pool covered its cell");
			helper.assertFalse(BloodPools.turnedCovers(level, ended.anchor().add(0.0D, 0.5D, 0.0D), TEMPER),
					"a pool whose turn has ended covered");
			helper.assertFalse(BloodPools.turnedCovers(level, over.add(2.0D, 0.0D, 0.0D), TEMPER), "a point beside the pool was covered");
			helper.assertFalse(BloodPools.turnedCovers(level, over.add(0.0D, 2.0D, 0.0D), TEMPER), "a point high over the pool was covered");
			helper.assertFalse(BloodPools.turnedCovers(level, cell.above(2), TEMPER), "a cell two over the pool was covered");
		}
		helper.succeed();
	}

	// ── Woken force (stage 3) ──

	/**
	 * Woken blood pulls a zombie toward a point at its speed, less its knockback resistance; a Wither, an iron golem past
	 * the mass limit, a player and a body that resists knockback wholly are not moved at all.
	 */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void wokenForceMovesOnlyWhatTheMassRulesLetIt(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		Vec3 toward = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 4)));
		Zombie zombie = steady(body(helper, EntityType.ZOMBIE, 2, 2), 0.0D);
		Zombie half = steady(body(helper, EntityType.ZOMBIE, 2, 4), 0.5D);
		Zombie steadfast = steady(body(helper, EntityType.ZOMBIE, 8, 6), 1.0D);
		WitherBoss wither = steady(body(helper, EntityType.WITHER, 8, 2), 0.0D);
		IronGolem golem = steady(body(helper, EntityType.IRON_GOLEM, 2, 7), 0.0D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 5, 7);
			player.setDeltaMovement(Vec3.ZERO);
			helper.assertTrue(WokenForce.pull(zombie, toward, 0.4D), "the zombie was not pulled");
			Vec3 way = toward.subtract(zombie.position()).normalize();
			Vec3 motion = zombie.getDeltaMovement();
			helper.assertTrue(Math.abs(motion.length() - 0.4D) < 1.0E-6D && motion.normalize().dot(way) > 0.999D && zombie.hurtMarked,
					"the zombie was not set moving toward the point at the pull's speed: " + motion);
			helper.assertTrue(WokenForce.pull(half, toward, 0.4D) && Math.abs(half.getDeltaMovement().length() - 0.2D) < 1.0E-6D,
					"half knockback resistance did not halve the pull: " + half.getDeltaMovement());
			helper.assertTrue(WokenForce.shove(half, new Vec3(0.0D, 0.0D, 1.0D), 0.4D)
					&& half.getDeltaMovement().normalize().dot(new Vec3(0.0D, 0.0D, 1.0D)) > 0.999D, "the shove went the wrong way");
			for (LivingEntity still : List.of(steadfast, wither, golem, player)) {
				helper.assertFalse(WokenForce.pull(still, toward, 0.4D), still.getType() + " was pulled");
				helper.assertFalse(WokenForce.shove(still, new Vec3(1.0D, 0.0D, 0.0D), 0.4D), still.getType() + " was shoved");
				helper.assertTrue(still.getDeltaMovement().equals(Vec3.ZERO), still.getType() + " moved: " + still.getDeltaMovement());
			}
			helper.assertFalse(WokenForce.movable(wither) || WokenForce.movable(golem) || WokenForce.movable(player),
					"a boss, a golem past the mass limit or a player is movable");
			zombie.setTarget(player);
			WokenForce.loseTarget(zombie);
			helper.assertTrue(zombie.getTarget() == null, "the zombie kept its target");
		}
		helper.succeed();
	}

	/** {@code body} at rest, with {@code resistance} knockback resistance. */
	private static <T extends LivingEntity> T steady(T body, double resistance) {
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(resistance);
		body.setDeltaMovement(Vec3.ZERO);
		return body;
	}

	// ── The recoil ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void bloodOfTheOppositeTemperRecoilsOnceInsideItsGap(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel()) {
			ServerPlayer player = harbinger(captured, helper, 2, 4, EnumBloodTemper.FLAMMEUS, 100);
			EnumBloodTemper opposite = EnumBloodTemper.FLAMMEUS.opposite();
			BloodPool near = pool(helper, player, 4.5D, 4.5D, 20.0F, opposite);
			pool(helper, player, 7.5D, 4.5D, 20.0F, opposite);
			pool(helper, player, 3.5D, 6.5D, 20.0F, opposite, EnumBloodTemper.MORTEM);
			RandomSource random = RandomSource.create(41L);
			for (int i = 0; i < 10; i++) SympathyService.visit(player, random);
			List<ManipulationVisualPacket> recoils = captured.sent(ManipulationVisualPacket.class).stream()
					.filter(packet -> packet.form() == ManipulationVisuals.Form.BLOOD_RECOIL).toList();
			helper.assertTrue(recoils.size() == 1, "the near pool did not recoil exactly once in its gap: " + recoils.size());
			helper.assertTrue(recoils.getFirst().from().equals(near.anchor()), "the recoil was not the near pool's");
			helper.assertTrue(recoils.getFirst().count() == Direction.UP.get3DDataValue(), "the recoil lost the pool's facing");
			helper.assertTrue(now(helper, near).map(BloodPool::amount).orElse(0.0F) == 20.0F, "the recoil took blood");
		}
		helper.succeed();
	}

	// ── Woken damage ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void wokenDamageNamesTheSpillerAndAKillByItSpillsNothing(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		long start = helper.getLevel().getGameTime();
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 100);
			DamageSource woken = SympathyService.damage(player);
			helper.assertTrue(woken.is(HemoDamageTypes.WOKEN_BLOOD), "woken damage is not hemomancy:woken_blood");
			helper.assertTrue(woken.getEntity() == player, "woken damage does not name the spiller");
			helper.assertTrue(BloodSpills.woken(woken), "BloodSpills does not know woken damage");
			Pig pig = body(helper, EntityType.PIG, 5, 4);
			pig.getRandom().setSeed(seedPassing(SpillRules.KILL_CHANCE));
			float alignment = HemoCapabilityAccess.getBloodTemperament(player).getTotalAlignment();
			pig.hurt(woken, 100.0F);
			helper.assertTrue(pig.isDeadOrDying(), "the pig survived woken damage");
			helper.assertTrue(HemoCapabilityAccess.getBloodTemperament(player).getTotalAlignment() == alignment,
					"a kill by woken blood shifted the spiller's Temperament");
			helper.assertTrue(BloodPools.near(helper.getLevel(), pig.position(), 4.0D).stream().noneMatch(pool -> pool.wettedAt() >= start),
					"a kill by woken blood spilled blood");
		}
		helper.succeed();
	}

	private static long seedPassing(float chance) {
		for (long seed = 0L; ; seed++) {
			if (RandomSource.create(seed).nextFloat() < chance) return seed;
		}
	}

	// ── Session state ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theSpillerLoggingOutLeavesNoSessionState(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 2, 4, EnumBloodTemper.FLAMMEUS, 100);
			Zombie zombie = body(helper, EntityType.ZOMBIE, 5, 4);
			SympathyService.traded(zombie, player);
			pool(helper, player, 3.5D, 4.5D, 20.0F, EnumBloodTemper.FLAMMEUS.opposite());
			SympathyService.visit(player, RandomSource.create(43L));
			helper.assertTrue(SympathyService.inFight(player, zombie), "the traded blow was not remembered");
			helper.assertTrue(SympathyService.remembers(player.getUUID()), "the fight and recoil left no session state to clear");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertFalse(SympathyService.remembers(player.getUUID()), "logging out left the spiller in a session map");
		}
		helper.succeed();
	}

	// ── What woken blood pays, and where it reaches ──

	/**
	 * Woken damage names the spiller but is not their blow: it has no direct entity, so a full Bloodlust set heals and banks
	 * nothing from it, a Kinbud lays no sting, and a kill by it counts toward no kill milestone. A real blow still heals.
	 */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void wokenBloodPaysTheSpillerNoOnHitOrKillPayoff(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4, TEMPER, 100);
			player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ItemInit.blood_lust_helm.get()));
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ItemInit.blood_lust_chest.get()));
			player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ItemInit.blood_lust_legs.get()));
			player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ItemInit.blood_lust_boots.get()));
			MorphlingPowerGameTests.equip(player, MorphlingStrains.KINBUD, 2);
			DamageSource woken = SympathyService.damage(player);
			helper.assertTrue(woken.getEntity() == player && woken.getDirectEntity() == null && !woken.isDirect(),
					"woken damage is read as the spiller's own blow: direct " + woken.getDirectEntity());
			player.setHealth(10.0F);
			double banked = BorrowedBloodReserve.get(player);
			Husk struck = body(helper, EntityType.HUSK, 4, 4);
			struck.hurt(woken, 4.0F);
			helper.assertTrue(struck.getHealth() < struck.getMaxHealth(), "the woken strike did not land");
			helper.assertTrue(player.getHealth() == 10.0F, "a woken strike healed the Bloodlust wearer to " + player.getHealth());
			helper.assertTrue(BorrowedBloodReserve.get(player) == banked, "a woken strike banked borrowed blood");
			helper.assertFalse(struck.hasEffect(EffectInit.stung), "a woken strike laid the Kinbud's sting");
			int kills = HemoCapabilityAccess.getSkillProgress(player).getTotalKillsWithBlood();
			Husk killed = body(helper, EntityType.HUSK, 6, 4);
			killed.hurt(woken, 100.0F);
			helper.assertTrue(killed.isDeadOrDying(), "the woken blow did not kill the husk");
			helper.assertTrue(HemoCapabilityAccess.getSkillProgress(player).getTotalKillsWithBlood() == kills,
					"a kill by woken blood counted toward the kill milestones");
			// The control: the spiller's own blow still heals through the set.
			struck.invulnerableTime = 0;
			struck.hurt(player.damageSources().playerAttack(player), 4.0F);
			helper.assertTrue(player.getHealth() > 10.0F, "the fixture's Bloodlust set does not heal on a real blow");
			HemoCapabilityAccess.getEquippedMorphling(player).setEquippedMorphling(ItemStack.EMPTY);
		}
		helper.succeed();
	}

	/** A turned pool's touch reaches a body standing in its disc only over a clear line: never one behind a wall. */
	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aTurnedPoolTouchesNoBodyBehindAWall(GameTestHelper helper) {
		floor(helper, 0, 10, 0, 8);
		for (int z = 0; z <= 8; z++) {
			for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1, TEMPER, 35, EnumBloodTemper.ANIMUS, 65);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, BloodPoolRules.MAX_ML, TEMPER);
			Zombie open = body(helper, EntityType.ZOMBIE, 3, 4);
			Zombie walled = body(helper, EntityType.ZOMBIE, 6, 4);
			double radius = BloodPoolRules.drawnRadius(laid.amount(), BloodPoolRules.Age.WET);
			helper.assertTrue(SympathyRules.touches(laid, walled.getBoundingBox(), radius),
					"the fixture's walled zombie is not inside the pool's disc");
			Toucher toucher = new Toucher();
			Recorder slight = new Recorder(false, waking -> {
				BloodPools.turn(waking.level(), waking.pool(), TEMPER, SympathyRules.TURNED_TICKS);
				return 0.0F;
			});
			Recorder other = Recorder.spending(0.0F);
			try (SympathyReactions.Lent lent = SympathyReactions.lendForTest(TEMPER, slight, other, other, toucher, TOUCH_GAP)) {
				helper.assertTrue(visitsUntil(player, slight, 67L, MANY) > 0, "the slight pool never turned");
				SympathyService.visit(player, RandomSource.create(71L));
				helper.assertTrue(toucher.touched.contains(open), "the turned pool did not touch the zombie in the open");
				helper.assertFalse(toucher.touched.contains(walled), "the turned pool touched a zombie through a wall");
			}
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}
}
