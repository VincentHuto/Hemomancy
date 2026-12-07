package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.block.harbinger.ground.LuxTraceBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingSession;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Ground blood, stage 3: Lux blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight turns the pool to light, lays a real Lux trace on its cell (or turns without one where none can lie), lights what
 * stands in it once a gap and is gone when its turn ends; middle sweeps a prism over every enemy in reach, lighting,
 * wounding and unveiling them; major raises an eye that lights every enemy in reach and burns hostile shots away,
 * answering each with a beam at its shooter, as many as the pool allows. Husks and skeletons stand in for enemies under a
 * stone roof; without AI they never travel or shoot of themselves.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class LuxWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "lux_waking";
	private static final EnumBloodTemper LUX = EnumBloodTemper.LUX;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private LuxWakingGameTests() {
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
		return harbinger(captured, helper, x, z, LUX, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, LUX, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, LUX, 100);
	}

	/** {@code ml} of Lux blood credited to {@code spiller}, on the floor at (x, z), {@code y} over the floor block's top. */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double y, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, y, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(LUX)), PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + floor);
		return laid.get();
	}

	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		return pool(helper, spiller, x, 0.0D, z, ml);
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

	private static boolean turned(Optional<BloodPool> pool) {
		return pool.map(found -> found.turned() != 0).orElse(false);
	}

	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static boolean lit(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.ILLUMINATED);
	}

	/** An arrow loosed by {@code shooter} from {@code from}, flying straight at {@code speed} toward {@code toward}. */
	private static Arrow shot(GameTestHelper helper, LivingEntity shooter, Vec3 from, Vec3 toward, double speed) {
		Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
		arrow.setOwner(shooter);
		arrow.setPos(from.x, from.y, from.z);
		arrow.setNoGravity(true);
		arrow.setDeltaMovement(toward.subtract(from).normalize().scale(speed));
		helper.getLevel().addFreshEntity(arrow);
		return arrow;
	}

	private static Vec3 at(GameTestHelper helper, double x, double y, double z) {
		return Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 0, 0))).add(x, y, z);
	}

	// ── Slight: the light ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolTurnsToLightLaysATraceAndLightsTheHuskInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 8, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 501L, LuxWakingGameTests::turned), "the slight pool never turned");
		BloodPool light = now(helper, laid).orElseThrow();
		long until = light.turnedUntil();
		helper.assertTrue(light.turnedAs() == LUX && until - helper.getLevel().getGameTime() == LuxWakingRules.LIGHT_TICKS,
				"the pool did not turn to light for " + LuxWakingRules.LIGHT_TICKS + " ticks: " + light);
		BlockState trace = helper.getBlockState(new BlockPos(4, 1, 4));
		helper.assertTrue(trace.getBlock() instanceof LuxTraceBlock, "no Lux trace was laid on the pool's cell: " + trace);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_LUX) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Lux wake did not open Woken Lux and Ground Blood");
		SympathyService.visit(player, RandomSource.create(503L));
		helper.assertTrue(lit(in), "the husk standing in the light was not Illuminated");
		helper.assertFalse(lit(beside) || lit(cow), "the husk beside the pool or the cow in it was lit");
		helper.assertTrue(lost(in) == 0.0F, "the light wounded the husk");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the light did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the pool is still light"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(509L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its turn");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void wherePoolsCellHasNoRoomForATraceItStillTurnsAndLights(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		helper.setBlock(new BlockPos(4, 1, 4), Blocks.SMOOTH_STONE_SLAB);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = slight(captured, helper, 1, 1);
			BloodPool laid = pool(helper, player, 4.5D, 0.5D, 4.5D, 20.0F);
			Husk in = body(helper, EntityType.HUSK, 4, 4);
			helper.assertTrue(visitUntil(helper, player, laid, 511L, LuxWakingGameTests::turned), "the slight pool never turned");
			for (int y = 1; y <= 2; y++) {
				helper.assertFalse(helper.getBlockState(new BlockPos(4, y, 4)).getBlock() instanceof LuxTraceBlock, "a trace was laid with no room for it");
			}
			SympathyService.visit(player, RandomSource.create(513L));
			helper.assertTrue(lit(in), "a pool with no trace did not light the husk standing in it");
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	// ── Middle: the prism sweep ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aPrismSweepLightsWoundsAndUnveilsEveryEnemyInReach(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 2), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = middle(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk near = body(helper, EntityType.HUSK, 6, 4);
			Husk hidden = body(helper, EntityType.HUSK, 3, 6);
			hidden.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400));
			WitherBoss wither = body(helper, EntityType.WITHER, 7, 6);
			Husk walled = body(helper, EntityType.HUSK, 4, 1);
			Cow cow = body(helper, EntityType.COW, 5, 6);
			helper.assertTrue(visitUntil(helper, player, laid, 517L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
			for (LivingEntity body : List.of(near, hidden)) {
				helper.assertTrue(lit(body) && Math.abs(lost(body) - LuxWakingRules.SWEEP_DAMAGE) < 1.0E-4F,
						"a swept husk was not lit and wounded: " + lost(body));
			}
			helper.assertFalse(hidden.hasEffect(MobEffects.INVISIBILITY), "the sweep left the hidden husk invisible");
			helper.assertTrue(Math.abs(lost(wither) - LuxWakingRules.SWEEP_DAMAGE) < 1.0E-4F, "the boss took no sweep: " + lost(wither));
			helper.assertTrue(lost(walled) == 0.0F && !lit(walled), "the sweep reached a husk behind a wall");
			helper.assertTrue(lost(cow) == 0.0F && !lit(cow), "the sweep lit or wounded the cow");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
					"the sweep did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	// ── Major: the faceted eye ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void theEyeLightsTheNearAndAnswersAHostileShotAtItsShooter(GameTestHelper helper) {
		room(helper, 0, 14, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Skeleton archer = body(helper, EntityType.SKELETON, 13, 4);
		Cow cow = body(helper, EntityType.COW, 12, 1);
		helper.assertTrue(visitUntil(helper, player, laid, 521L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(LuxWakingSession.eyes(player) == 1 && lit(near), "no eye opened, or it did not light the husk near it");
		Vec3 eye = at(helper, 4.5D, 1.0D + LuxWakingRules.EYE_LIFT, 4.5D);
		Arrow hostile = shot(helper, archer, at(helper, 12.0D, 3.0D, 4.5D), eye, 1.0D);
		Arrow tame = shot(helper, cow, at(helper, 11.0D, 3.6D, 2.5D), eye.add(0.0D, 0.6D, 0.0D), 1.0D);
		float damage = LuxWakingRules.answerDamage(20.0F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(hostile.isRemoved(), "the eye has not burnt the hostile shot away"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(archer) - damage) < 1.0E-3F && lit(archer),
							"the shooter was not answered for " + damage + ": " + lost(archer));
					helper.assertTrue(LuxWakingSession.answersLeft(player) == LuxWakingRules.answers(20.0F) - 1,
							"the answer was not counted: " + LuxWakingSession.answersLeft(player));
					helper.assertTrue(lost(cow) == 0.0F, "a cow's shot was answered");
					helper.assertFalse(tame.isRemoved(), "the eye burnt away a cow's shot");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void aSmallPoolsEyeAnswersOneShotAndCloses(GameTestHelper helper) {
		room(helper, 0, 14, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		body(helper, EntityType.HUSK, 6, 4);
		Skeleton archer = body(helper, EntityType.SKELETON, 13, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 523L, Optional::isEmpty), "the major pool never woke");
		Vec3 eye = at(helper, 4.5D, 1.0D + LuxWakingRules.EYE_LIFT, 4.5D);
		Arrow first = shot(helper, archer, at(helper, 11.0D, 3.0D, 4.5D), eye, 1.0D);
		Arrow second = shot(helper, archer, at(helper, 11.0D, 3.0D, 3.5D), eye.add(0.0D, 0.0D, -1.0D), 1.0D);
		float damage = LuxWakingRules.answerDamage(10.0F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(LuxWakingSession.remembers(player.getUUID()), "the eye is still open"))
				.thenExecute(() -> {
					helper.assertTrue(first.isRemoved() != second.isRemoved(), "a 10 mL eye did not burn exactly one shot away");
					helper.assertTrue(Math.abs(lost(archer) - damage) < 1.0E-3F, "the shooter was answered " + lost(archer) + ", not once");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 160)
	public static void theEyeClosesInItsTimeAndAtLogoutAndTheSpillersEyesAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		body(helper, EntityType.HUSK, 6, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 527L, Optional::isEmpty), "the major pool never woke");
		long opened = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(LuxWakingSession.eyes(player) == 0, "the eye is still open"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - opened >= LuxWakingRules.EYE_TICKS, "the eye closed before its time");
					Vec3 at = at(helper, 4.5D, 2.6D, 4.5D);
					for (int i = 0; i < LuxWakingRules.MOST_EYES + 3; i++) {
						LuxWakingSession.open(player, helper.getLevel(), at.add(0.0D, 0.0D, i * 0.1D), at, 0.5D, 1, 20.0F);
					}
					helper.assertTrue(LuxWakingSession.eyes(player) == LuxWakingRules.MOST_EYES,
							"a spiller kept " + LuxWakingSession.eyes(player) + " eyes, past " + LuxWakingRules.MOST_EYES);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(LuxWakingSession.remembers(player.getUUID()), "logging out left the spiller's eyes");
					captured.close();
				})
				.thenSucceed();
	}
}
