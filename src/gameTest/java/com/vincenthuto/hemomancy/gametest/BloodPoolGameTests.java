package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills;
import com.vincenthuto.hemomancy.common.world.ground.pool.SpillRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoublePredicate;

/**
 * Ground blood, stage 1: where a Harbinger's violence spills blood, how a thrown drop lands, and how pools merge, fill,
 * lose their surface, wash away, survive their chunk's save and outlast their spiller. Every chance is rolled from a
 * seeded random, and pools are told apart by their spiller, so tests sharing the server never read each other's blood.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class BloodPoolGameTests {
	/** The suite's own 32 by 24 empty room. */
	private static final String EMPTY = "empty";
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);

	private BloodPoolGameTests() {
	}

	// ── Review fixes ──

	/** Kinbud's sting ticks once a second: damage over time ({@code #hemomancy:not_a_blow}), so it spills nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aStungHarbingerSpillsNothing(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 4, 4);
			DamageSource stung = new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
					.getHolderOrThrow(HemoDamageTypes.STUNG));
			player.getRandom().setSeed(passing(SpillRules.HIT_CHANCE));
			BloodSpills.hit(player, stung, 3.0F);
			helper.assertTrue(poolsOf(helper, player.getUUID()).isEmpty(), "a Harbinger's sting tick spilled blood: "
					+ poolsOf(helper, player.getUUID()));
		}
		helper.succeed();
	}

	/**
	 * A chunk that loads again brings its pools back into the index: past the ceiling, the least recently wetted lose
	 * their spiller as they would have when they were laid.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void poolsThatLoadPastTheCeilingLoseTheirSpiller(GameTestHelper helper) {
		floor(helper, 0, 0, 31, 0, 23);
		ServerLevel level = helper.getLevel();
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harbinger(captured, helper, 10, 20);
		Vec3 base = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0)));
		Vec3 oldA = base.add(30.5D, 0.0D, 2.5D);
		Vec3 oldB = base.add(30.5D, 0.0D, 5.5D);
		BloodPools.spill(level, oldA, Direction.UP, 4.0F, 0, PIG, player);
		BloodPools.spill(level, oldB, Direction.UP, 4.0F, 0, PIG, player);
		LevelChunk far = level.getChunkAt(BlockPos.containing(oldA));
		helper.assertTrue(far == level.getChunkAt(BlockPos.containing(oldB)), "the two old pools fell in different chunks");
		BloodPools.chunkUnloaded(level, far);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					for (int x = 0; x < 8; x++) {
						for (int z = 0; z < 6; z++) {
							BloodPools.spill(level, base.add(x + 0.5D, 0.0D, z + 0.5D), Direction.UP, 4.0F, 0, PIG, player);
						}
					}
					helper.assertTrue(poolsOf(helper, player.getUUID()).size() == BloodPoolRules.OWNER_CEILING,
							"the fixture did not lay " + BloodPoolRules.OWNER_CEILING + " remembered pools");
					BloodPools.chunkLoaded(level, far);
				})
				.thenWaitUntil(() -> helper.assertTrue(poolsOf(helper, player.getUUID()).size() == BloodPoolRules.OWNER_CEILING,
						"the reloaded chunk left " + poolsOf(helper, player.getUUID()).size() + " remembered pools"))
				.thenExecute(() -> {
					List<BloodPool> old = BloodPools.near(level, oldA, 4.0D).stream()
							.filter(pool -> pool.anchor().distanceToSqr(oldA) < 0.01D || pool.anchor().distanceToSqr(oldB) < 0.01D).toList();
					helper.assertTrue(old.size() == 2 && old.stream().allMatch(pool -> pool.spiller() == null),
							"the least recently wetted pools kept their spiller: " + old);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Fixtures ──

	/** A floor of polished andesite at helper y0 from x0..x1, z0..z1, four blocks of air above. */
	private static void floor(GameTestHelper helper, int y0, int x0, int x1, int z0, int z1) {
		for (int x = x0; x <= x1; x++) {
			for (int z = z0; z <= z1; z++) {
				helper.setBlock(new BlockPos(x, y0, z), Blocks.POLISHED_ANDESITE);
				for (int y = y0 + 1; y <= y0 + 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
			}
		}
	}

	/** A Harbinger: active blood in a large body, standing on the floor at (x, 1, z). */
	private static ServerPlayer harbinger(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		ServerPlayer player = captured.player;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5_000.0D);
		volume.setBloodVolume(5_000.0D);
		stand(player, helper, x, z);
		return player;
	}

	private static void stand(ServerPlayer player, GameTestHelper helper, int x, int z) {
		Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z)));
		player.setPos(feet.x, feet.y, feet.z);
	}

	private static <T extends Mob> T body(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		return mob;
	}

	/** The first seed whose first float passes {@code test}, so a roll made right after seeding is known. */
	private static long seedWhere(DoublePredicate test) {
		for (long seed = 0L; ; seed++) {
			if (test.test(RandomSource.create(seed).nextFloat())) return seed;
		}
	}

	private static long passing(float chance) {
		return seedWhere(roll -> roll < chance);
	}

	private static long failing(float chance) {
		return seedWhere(roll -> roll >= chance);
	}

	private static List<BloodPool> poolsOf(GameTestHelper helper, UUID spiller) {
		return BloodPools.of(helper.getLevel(), spiller);
	}

	private static float total(List<BloodPool> pools) {
		float ml = 0.0F;
		for (BloodPool pool : pools) ml += pool.amount();
		return ml;
	}

	/** {@code spiller}'s floor pool whose anchor lies within half a block of {@code body}'s feet, if any. */
	private static Optional<BloodPool> under(GameTestHelper helper, UUID spiller, LivingEntity body) {
		return poolsOf(helper, spiller).stream().filter(pool -> pool.facing() == Direction.UP
				&& Math.abs(pool.anchor().y - body.getY()) < 0.05D
				&& Math.hypot(pool.anchor().x - body.getX(), pool.anchor().z - body.getZ()) < 0.5D).findFirst();
	}

	/** The pools laid since {@code since} within {@code range} of {@code centre}, whoever spilled them. */
	private static List<BloodPool> laidSince(GameTestHelper helper, Vec3 centre, double range, long since) {
		return BloodPools.near(helper.getLevel(), centre, range).stream().filter(pool -> pool.wettedAt() >= since).toList();
	}

	private static Optional<BloodPool> byId(GameTestHelper helper, Vec3 centre, long id) {
		return BloodPools.near(helper.getLevel(), centre, 4.0D).stream().filter(pool -> pool.id() == id).findFirst();
	}

	/** Lets {@code ml} fall straight down from {@code above} as {@code spiller}'s blood, with no Temper. */
	private static Optional<BloodPool> drip(GameTestHelper helper, Vec3 above, float ml, ServerPlayer spiller) {
		return BloodSpills.land(helper.getLevel(), above, Vec3.ZERO, ml, 0, PIG, spiller);
	}

	private static Vec3 above(GameTestHelper helper, double x, double y, double z) {
		return Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)).add(x, y, z);
	}

	// ── What spills ──

	/** A Harbinger's real killing blow: within a handful of seeded kills, one leaves the pig's blood under it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aHarbingersKillLeavesAPoolUnderTheBodyWithItsTempers(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4);
			int tempers = BloodPool.mask(BloodProfileData.profile(EntityType.PIG, false).tempers());
			for (long seed = 0L; seed < 30L; seed++) {
				Pig pig = body(helper, EntityType.PIG, 4, 4);
				pig.getRandom().setSeed(seed);
				pig.hurt(player.damageSources().playerAttack(player), 100.0F);
				helper.assertTrue(pig.isDeadOrDying(), "the pig survived its killing blow");
				Optional<BloodPool> pool = under(helper, player.getUUID(), pig);
				if (pool.isPresent()) {
					helper.assertTrue(pool.get().tempers() == tempers, "the kill's pool lost the pig's Tempers: " + pool.get());
					helper.assertTrue(pool.get().amount() >= SpillRules.killMl(pig.getMaxHealth()) - 1.0E-4F,
							"the kill laid less than half the pig's health: " + pool.get());
					helper.assertTrue(player.getUUID().equals(pool.get().spiller()), "the kill's pool is not the killer's");
					helper.succeed();
					return;
				}
			}
			helper.fail("thirty seeded kills by a Harbinger left no pool under a body");
		}
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aKillWithoutAHarbingerLeavesNothing(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		long start = helper.getLevel().getGameTime();
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer outsider = captured.player;
			stand(outsider, helper, 1, 4);
			Pig killed = body(helper, EntityType.PIG, 4, 2);
			killed.getRandom().setSeed(passing(SpillRules.KILL_CHANCE));
			BloodSpills.killed(killed, outsider.damageSources().playerAttack(outsider));
			Pig fell = body(helper, EntityType.PIG, 4, 6);
			fell.getRandom().setSeed(passing(SpillRules.KILL_CHANCE));
			BloodSpills.killed(fell, fell.damageSources().fall());
			helper.assertTrue(laidSince(helper, killed.position(), 3.0D, start).isEmpty(),
					"a kill by a player whose blood is not active left blood");
			helper.assertTrue(laidSince(helper, fell.position(), 3.0D, start).isEmpty(), "a fall death left blood");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSkeletonsKillLeavesMortemAndAnimus(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4);
			Skeleton skeleton = body(helper, EntityType.SKELETON, 4, 4);
			skeleton.getRandom().setSeed(passing(SpillRules.KILL_CHANCE));
			BloodSpills.killed(skeleton, player.damageSources().playerAttack(player));
			Optional<BloodPool> pool = under(helper, player.getUUID(), skeleton);
			helper.assertTrue(pool.isPresent(), "the skeleton left no blood");
			helper.assertTrue(pool.get().temperList().equals(List.of(EnumBloodTemper.ANIMUS, EnumBloodTemper.MORTEM)),
					"the skeleton's blood is not Mortem and Animus: " + pool.get().temperList());
		}
		helper.succeed();
	}

	// ── How a drop lands ──

	/** A hard hit from the west throws the pig's blood onto the wall standing east of it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aHitThrowsADropAwayOntoAWallBehindTheVictim(GameTestHelper helper) {
		floor(helper, 0, 0, 10, 0, 10);
		for (int z = 1; z <= 9; z++) {
			for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 5);
			Pig pig = body(helper, EntityType.PIG, 3, 5);
			pig.getRandom().setSeed(passing(SpillRules.HIT_CHANCE));
			BloodSpills.hit(pig, player.damageSources().playerAttack(player), 20.0F);
			double wall = helper.absolutePos(new BlockPos(6, 0, 0)).getX();
			helper.assertTrue(poolsOf(helper, player.getUUID()).stream().anyMatch(pool -> pool.facing() == Direction.WEST
					&& Math.abs(pool.anchor().x - wall) < 1.0E-3D), "no drop reached the wall behind the pig: "
					+ poolsOf(helper, player.getUUID()));
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aDropThrownUpLandsOnTheCeiling(GameTestHelper helper) {
		floor(helper, 0, 0, 6, 0, 6);
		helper.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			Optional<BloodPool> pool = BloodSpills.land(helper.getLevel(), above(helper, 3.5D, 1.5D, 3.5D),
					new Vec3(0.0D, 0.3D, 0.0D), 6.0F, 0, PIG, player);
			helper.assertTrue(pool.isPresent() && pool.get().facing() == Direction.DOWN, "the drop did not cling to the ceiling: " + pool);
		}
		helper.succeed();
	}

	/** The first blood a Harbinger spills opens the ground-blood page (stage 2); a drop that lands nowhere opens nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theFirstSpillOpensTheGroundBloodPage(GameTestHelper helper) {
		floor(helper, 0, 0, 6, 0, 6);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
			helper.assertFalse(knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD), "a fresh Harbinger already read Ground Blood");
			Optional<BloodPool> pool = BloodSpills.land(helper.getLevel(), above(helper, 3.5D, 1.5D, 3.5D), Vec3.ZERO, 6.0F, 0, PIG, player);
			helper.assertTrue(pool.isPresent(), "the drop did not land");
			helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD), "the first spill did not open Ground Blood");
		}
		helper.succeed();
	}

	/** A drop that would pass into a chunk the server has not loaded is lost, and the chunk stays unloaded. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aDropThrownTowardAnUnloadedChunkLoadsNothing(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ChunkPos home = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
		int east = home.x;
		while (level.getChunkSource().getChunkNow(east + 1, home.z) != null) {
			east++;
			helper.assertTrue(east - home.x < 512, "found no unloaded chunk east of the test");
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			// High in the open air of the last loaded chunk, a block and a half from the unloaded one, thrown at it.
			Vec3 from = new Vec3((east + 1) * 16 - 1.5D, level.getMaxBuildHeight() - 8.0D, home.z * 16 + 8.0D);
			Optional<BloodPool> pool = BloodSpills.land(level, from, new Vec3(0.6D, 0.0D, 0.0D), 6.0F, 0, PIG, player);
			helper.assertTrue(pool.isEmpty(), "a drop landed past the loaded world: " + pool);
			helper.assertTrue(level.getChunkSource().getChunkNow(east + 1, home.z) == null, "tracing the drop loaded a chunk");
		}
		helper.succeed();
	}

	// ── A Harbinger's own blood, and a bleeding body's ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aHarbingerHurtByAZombieSpillsTheirOwnBlood(GameTestHelper helper) {
		floor(helper, 0, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 3, 4);
			HemoCapabilityAccess.getBloodTemperament(player).setTemperAlignment(EnumBloodTemper.FLAMMEUS, 100.0F);
			Zombie zombie = body(helper, EntityType.ZOMBIE, 1, 4);
			player.getRandom().setSeed(passing(SpillRules.HIT_CHANCE));
			BloodSpills.hit(player, zombie.damageSources().mobAttack(zombie), 6.0F);
			List<BloodPool> pools = poolsOf(helper, player.getUUID());
			helper.assertTrue(!pools.isEmpty(), "the Harbinger's wound spilled nothing");
			int flammeus = BloodPool.mask(List.of(EnumBloodTemper.FLAMMEUS));
			helper.assertTrue(pools.stream().allMatch(pool -> pool.tempers() == flammeus),
					"a Harbinger leaning wholly Flammeus spilled other Tempers: " + pools);
			helper.assertTrue(Math.abs(total(pools) - SpillRules.hitMl(6.0F)) < 1.0E-4F, "the wound spilled the wrong amount: " + pools);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bloodLossOnABodyLastHurtByAHarbingerDrips(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = harbinger(captured, helper, 1, 4);
			Pig pig = body(helper, EntityType.PIG, 4, 4);
			pig.getRandom().setSeed(failing(SpillRules.HIT_CHANCE));
			BloodSpills.hit(pig, player.damageSources().playerAttack(player), 2.0F);
			helper.assertTrue(poolsOf(helper, player.getUUID()).isEmpty(), "the failed hit roll spilled blood");
			pig.addEffect(new MobEffectInstance(EffectInit.blood_loss, 200, 1));
			pig.getRandom().setSeed(passing(SpillRules.BLEED_CHANCE));
			BloodSpills.bleeds(pig);
			Optional<BloodPool> pool = under(helper, player.getUUID(), pig);
			helper.assertTrue(pool.isPresent() && Math.abs(pool.get().amount() - SpillRules.BLEED_ML) < 1.0E-4F,
					"the bleeding pig left no drip credited to the Harbinger who cut it: " + poolsOf(helper, player.getUUID()));
		}
		helper.succeed();
	}

	/** Twenty blows inside one roll gap: only the first rolls, so only one hit's blood reaches the floor. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void twentyHitsInsideTheGapRollOnce(GameTestHelper helper) {
		floor(helper, 0, 0, 12, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 4);
			Pig pig = body(helper, EntityType.PIG, 4, 4);
			long seed = passing(SpillRules.HIT_CHANCE);
			for (int i = 0; i < 20; i++) {
				pig.getRandom().setSeed(seed);
				BloodSpills.hit(pig, player.damageSources().playerAttack(player), 2.0F);
			}
			List<BloodPool> pools = poolsOf(helper, player.getUUID());
			helper.assertTrue(Math.abs(total(pools) - SpillRules.hitMl(2.0F)) < 1.0E-4F,
					"twenty hits in one gap spilled more than one hit's blood: " + pools);
		}
		helper.succeed();
	}

	// ── Pools ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void nearbySpillsOfOneSpillerMergeAndTwoSpillersDoNot(GameTestHelper helper) {
		floor(helper, 0, 0, 6, 0, 6);
		try (CapturedPlayer first = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer one = harbinger(first, helper, 1, 1);
			ServerPlayer two = harbinger(second, helper, 1, 2);
			drip(helper, above(helper, 3.5D, 1.5D, 3.5D), 4.0F, one);
			drip(helper, above(helper, 4.0D, 1.5D, 3.5D), 4.0F, one);
			drip(helper, above(helper, 3.5D, 1.5D, 3.5D), 4.0F, two);
			List<BloodPool> ones = poolsOf(helper, one.getUUID());
			helper.assertTrue(ones.size() == 1 && Math.abs(ones.getFirst().amount() - 8.0F) < 1.0E-4F,
					"two spills half a block apart did not make one pool: " + ones);
			helper.assertTrue(poolsOf(helper, two.getUUID()).size() == 1, "another Harbinger's spill joined the first one's pool");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aFullPoolTakesNoMore(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			Vec3 at = above(helper, 4.5D, 1.5D, 4.5D);
			drip(helper, at, 300.0F, player);
			drip(helper, at, 300.0F, player);
			drip(helper, at, 50.0F, player);
			List<BloodPool> pools = poolsOf(helper, player.getUUID());
			helper.assertTrue(pools.size() == 1 && pools.getFirst().amount() == BloodPoolRules.MAX_ML,
					"a pool past " + BloodPoolRules.MAX_ML + " mL took more or spilled over: " + pools);
		}
		helper.succeed();
	}

	/** The block under a wet pool goes: the next sweep removes the pool and its blood falls to the floor below. */
	@GameTest(template = EMPTY, timeoutTicks = 300)
	public static void breakingTheSurfaceRemovesThePoolAndAWetOneFalls(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.STONE);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harbinger(captured, helper, 1, 1);
		Vec3 top = above(helper, 4.5D, 3.5D, 4.5D);
		Optional<BloodPool> laid = drip(helper, top, 6.0F, player);
		helper.assertTrue(laid.isPresent() && Math.abs(laid.get().anchor().y - helper.absolutePos(new BlockPos(0, 3, 0)).getY()) < 1.0E-3D,
				"no pool on top of the raised block: " + laid);
		long id = laid.get().id();
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
		double floorTop = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(byId(helper, top, id).isEmpty(), "the pool outlived its surface"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(poolsOf(helper, player.getUUID()).stream().anyMatch(pool -> pool.facing() == Direction.UP
								&& Math.abs(pool.anchor().y - floorTop) < 1.0E-3D), "the wet pool's blood did not fall to the floor below");
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Water set in a pool's space washes it away at the next sweep. */
	@GameTest(template = EMPTY, timeoutTicks = 300)
	public static void waterInItsSpaceWashesAPoolAway(GameTestHelper helper) {
		floor(helper, 0, 2, 6, 2, 6);
		for (int x = 3; x <= 5; x++) {
			for (int z = 3; z <= 5; z++) {
				if (x != 4 || z != 4) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		Optional<BloodPool> laid;
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 2, 2);
			laid = drip(helper, above(helper, 4.5D, 1.5D, 4.5D), 4.0F, player);
		}
		helper.assertTrue(laid.isPresent(), "no pool in the pit");
		long id = laid.get().id();
		Vec3 at = laid.get().anchor();
		helper.setBlock(new BlockPos(4, 1, 4), Blocks.WATER);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(byId(helper, at, id).isEmpty(), "water stood in the pool's space and it stayed"))
				.thenSucceed();
	}

	/** A chunk's pools written to its attachment tag and read back keep spiller, Tempers and wet clock; the index returns. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void poolsSurviveTheirChunksSaveAndLoad(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		ServerLevel level = helper.getLevel();
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			int tempers = BloodPool.mask(List.of(EnumBloodTemper.MORTEM, EnumBloodTemper.TENEBRIS));
			Vec3 a = above(helper, 3.5D, 1.5D, 3.5D);
			Vec3 b = above(helper, 3.5D, 1.5D, 6.5D);
			BloodSpills.land(level, a, Vec3.ZERO, 10.0F, tempers, PIG, player);
			BloodSpills.land(level, b, Vec3.ZERO, 20.0F, tempers, PIG, player);
			List<BloodPool> before = poolsOf(helper, player.getUUID());
			helper.assertTrue(before.size() == 2, "the two pools were not laid apart: " + before);
			LevelChunk chunk = level.getChunkAt(BlockPos.containing(a));
			helper.assertTrue(chunk == level.getChunkAt(BlockPos.containing(b)), "the two pools fell in different chunks");
			String key = Hemomancy.rloc("blood_pools").toString();
			CompoundTag saved = chunk.writeAttachmentsToNBT(level.registryAccess());
			helper.assertTrue(saved != null && saved.contains(key), "the chunk saved no pools: " + saved);
			CompoundTag only = new CompoundTag();
			only.put(key, saved.get(key));

			// What the chunk holds changes after the save (one pool drunk away), so only the tag can bring it back.
			BloodPools.take(level, before.getFirst(), before.getFirst().amount(), BloodPools.Removal.DRUNK);
			BloodPools.chunkUnloaded(level, chunk);
			helper.assertTrue(poolsOf(helper, player.getUUID()).isEmpty(), "the unloaded chunk's pools stayed in the index");
			chunk.readAttachmentsFromNBT(level.registryAccess(), only);
			BloodPools.chunkLoaded(level, chunk);

			List<BloodPool> after = poolsOf(helper, player.getUUID());
			helper.assertTrue(after.size() == before.size() && Set.copyOf(after).equals(Set.copyOf(before)),
					"the pools read back differ from those saved: " + before + " -> " + after);
			helper.assertTrue(after.stream().allMatch(pool -> pool.tempers() == tempers && player.getUUID().equals(pool.spiller())),
					"a pool read back lost its Tempers or spiller: " + after);
		}
		helper.succeed();
	}

	/** The spiller leaves the server: their pools stay, age, are read by {@code near} and pass a sweep. */
	@GameTest(template = EMPTY, timeoutTicks = 300)
	public static void anAbsentSpillersPoolsStillAgeAndAreRead(GameTestHelper helper) {
		floor(helper, 0, 0, 8, 0, 8);
		UUID gone;
		Optional<BloodPool> laid;
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = harbinger(captured, helper, 1, 1);
			gone = player.getUUID();
			laid = drip(helper, above(helper, 4.5D, 1.5D, 4.5D), 8.0F, player);
			captured.offline();
		}
		helper.assertTrue(laid.isPresent(), "no pool laid");
		long id = laid.get().id();
		Vec3 at = laid.get().anchor();
		long laidAt = helper.getLevel().getGameTime();
		helper.assertTrue(helper.getLevel().getServer().getPlayerList().getPlayer(gone) == null, "the spiller is still on the server");
		helper.assertTrue(laid.get().age(laidAt + BloodPoolRules.WET_TICKS) == BloodPoolRules.Age.TACKY,
				"an absent spiller's pool does not age");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() > laidAt + BloodPoolRules.SWEEP_TICKS,
						"no sweep has run yet"))
				.thenExecute(() -> {
					Optional<BloodPool> read = byId(helper, at, id);
					helper.assertTrue(read.isPresent() && gone.equals(read.get().spiller()),
							"an absent spiller's pool was not read back after a sweep: " + read);
				})
				.thenSucceed();
	}
}
