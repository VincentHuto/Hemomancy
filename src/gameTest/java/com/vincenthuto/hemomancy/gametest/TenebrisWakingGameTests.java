package com.vincenthuto.hemomancy.gametest;

import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingSession;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Ground blood, stage 3: Tenebris blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight turns the pool to shade, which is synthetic dark for Tenebris's moves only while it lies turned as Tenebris,
 * Veils its spiller only while they stand in it and Obscures the enemy standing in it; middle raises a field that takes
 * the spiller from every enemy in reach (and any that comes into it) and refuses them back until it sinks; major sends
 * shadows to the nearest enemies' eyes that wound them in pulses and keep the spiller from them their whole life. A boss
 * keeps its target and only takes the wound; a spiller's held bodies are theirs alone; logging out lets everything go.
 * Zombies stand in for enemies under a stone roof; without AI they never travel or seek a target of themselves, so every
 * target here is set by hand, through the same event a mob's goals and brain go through.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class TenebrisWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "tenebris_waking";
	private static final EnumBloodTemper TENEBRIS = EnumBloodTemper.TENEBRIS;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private TenebrisWakingGameTests() {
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
		stand(helper, player, x, z);
		return player;
	}

	private static void stand(GameTestHelper helper, ServerPlayer player, int x, int z) {
		Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z)));
		player.setPos(feet.x, feet.y, feet.z);
	}

	private static ServerPlayer slight(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, TENEBRIS, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, TENEBRIS, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, TENEBRIS, 100);
	}

	/** {@code ml} of {@code temper}'s blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml, EnumBloodTemper temper) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(temper)), PIG, spiller);
		helper.assertTrue(laid.isPresent(), "no pool could be laid at " + floor);
		return laid.get();
	}

	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		return pool(helper, spiller, x, z, ml, TENEBRIS);
	}

	/** A still body at (x, 1, z), its armour taken off so every blow lands whole; without AI it never travels. */
	private static <T extends Mob> T body(GameTestHelper helper, EntityType<T> type, int x, int z) {
		T mob = helper.spawn(type, new BlockPos(x, 1, z));
		mob.setNoAi(true);
		AttributeInstance armour = mob.getAttribute(Attributes.ARMOR);
		if (armour != null) armour.setBaseValue(0.0D);
		return mob;
	}

	/** A still zombie at (x, 1, z) that has {@code quarry} as its target. */
	private static Zombie hunting(GameTestHelper helper, int x, int z, LivingEntity quarry) {
		Zombie zombie = body(helper, EntityType.ZOMBIE, x, z);
		zombie.setTarget(quarry);
		helper.assertTrue(zombie.getTarget() == quarry, "the zombie could not take its quarry to begin with");
		return zombie;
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

	private static boolean obscured(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.OBSCURED);
	}

	/** Whether {@code mob} takes {@code quarry} as its target when offered it now; leaves the target as it was. */
	private static boolean retakes(Mob mob, LivingEntity quarry) {
		LivingEntity before = mob.getTarget();
		mob.setTarget(quarry);
		boolean took = mob.getTarget() == quarry;
		mob.setTarget(before);
		return took;
	}

	/** The cell just over a floor pool, where a body standing in it has its feet. */
	private static BlockPos over(BloodPool pool) {
		return BlockPos.containing(pool.anchor().add(0.0D, 0.5D, 0.0D));
	}

	// ── Slight: the shade ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 240)
	public static void aSlightPoolIsShadeOnlyWhileTurnedAsTenebrisAndObscuresTheZombieInIt(GameTestHelper helper) {
		room(helper, 0, 12, 0, 8);
		ServerLevel level = helper.getLevel();
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		BloodPool lux = BloodPools.turn(level, pool(helper, player, 10.5D, 4.5D, 20.0F, EnumBloodTemper.LUX), EnumBloodTemper.LUX,
				SympathyRules.TURNED_TICKS);
		BloodPool plain = pool(helper, player, 10.5D, 1.5D, 20.0F, EnumBloodTemper.LUX);
		helper.assertFalse(TenebrisShade.synthetic(level, over(laid)), "the pool was shade before it turned");
		helper.assertFalse(TenebrisShade.synthetic(level, over(lux)) || TenebrisShade.synthetic(level, over(plain)),
				"a pool turned as Lux, or an unturned one, was shade");
		Zombie in = body(helper, EntityType.ZOMBIE, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Zombie beside = body(helper, EntityType.ZOMBIE, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 601L, TenebrisWakingGameTests::turned), "the slight pool never turned");
		BloodPool shade = now(helper, laid).orElseThrow();
		long until = shade.turnedUntil();
		helper.assertTrue(shade.turnedAs() == TENEBRIS && until - level.getGameTime() == TenebrisWakingRules.SHADE_TICKS,
				"the pool did not turn to shade for " + TenebrisWakingRules.SHADE_TICKS + " ticks: " + shade);
		helper.assertTrue(TenebrisShade.synthetic(level, over(laid)) && TenebrisShade.dark(level, over(laid)),
				"the turned pool is not shade for Tenebris's moves");
		helper.assertFalse(TenebrisShade.synthetic(level, over(laid).offset(3, 0, 0)), "the shade reached past its pool");
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_TENEBRIS) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Tenebris wake did not open Woken Tenebris and Ground Blood");
		SympathyService.visit(player, RandomSource.create(603L));
		helper.assertTrue(obscured(in), "the zombie standing in the shade was not Obscured");
		helper.assertFalse(obscured(beside) || obscured(cow), "the zombie beside the pool or the cow in it was Obscured");
		helper.assertTrue(lost(in) == 0.0F, "the shade wounded the zombie");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the shade did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(level.getGameTime() >= until, "the pool is still shade"))
				.thenExecute(() -> {
					helper.assertFalse(TenebrisShade.synthetic(level, over(laid)), "the pool stayed shade after its turn ended");
					SympathyService.visit(player, RandomSource.create(609L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its turn");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void theShadeVeilsItsSpillerOnlyWhileTheyStandInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = slight(captured, helper, 4, 4);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			helper.assertTrue(visitUntil(helper, player, laid, 611L, TenebrisWakingGameTests::turned), "the slight pool never turned");
			player.removeEffect(SchoolState.VEILED.effect());
			SympathyService.visit(player, RandomSource.create(613L));
			MobEffectInstance veil = player.getEffect(SchoolState.VEILED.effect());
			helper.assertTrue(veil != null && veil.getDuration() <= TenebrisWakingRules.HOST_VEILED,
					"the spiller standing in their shade was not Veiled, briefly: " + veil);
			helper.assertTrue(player.isInvisible(), "the Veiled spiller is not hidden");
			helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - 20.0F) < 1.0E-4F, "the Veil spent the pool");
			stand(helper, player, 8, 7);
			player.removeEffect(SchoolState.VEILED.effect());
			SympathyService.visit(player, RandomSource.create(617L));
			helper.assertFalse(SchoolStates.has(player, SchoolState.VEILED), "the shade Veiled its spiller standing out of it");
			stand(helper, player, 4, 4);
			SympathyService.visit(player, RandomSource.create(619L));
			helper.assertTrue(SchoolStates.has(player, SchoolState.VEILED), "the shade did not Veil its spiller stepping back in");
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}

	// ── Middle: the dark field ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 140)
	public static void theFieldTakesTheSpillerFromItsEnemiesUntilItSinks(GameTestHelper helper) {
		room(helper, 0, 12, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 2), Blocks.STONE_BRICKS);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		CapturedPlayer stranger = CapturedPlayer.create(helper, new GameProfile(UUID.nameUUIDFromBytes("tenebris-stranger".getBytes()),
				"tenebris_other"));
		ServerPlayer player = middle(captured, helper, 4, 7);
		ServerPlayer other = harbinger(stranger, helper, 5, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Zombie after = hunting(helper, 6, 4, player);
		Zombie idle = body(helper, EntityType.ZOMBIE, 3, 6);
		Zombie walled = hunting(helper, 4, 1, player);
		WitherBoss wither = body(helper, EntityType.WITHER, 7, 6);
		wither.setTarget(player);
		Cow cow = body(helper, EntityType.COW, 5, 5);
		Zombie late = hunting(helper, 11, 4, player);
		helper.assertTrue(visitUntil(helper, player, laid, 617L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
				"the field did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
		helper.assertTrue(TenebrisWakingSession.fields(player) == 1, "no field rose");
		helper.assertTrue(after.getTarget() == null, "the zombie after the spiller kept them");
		helper.assertFalse(retakes(after, player) || retakes(idle, player), "a zombie in the field took the spiller");
		helper.assertTrue(retakes(after, other), "the field kept a zombie from another player");
		helper.assertFalse(TenebrisWakingSession.blinds(after, other), "the spiller's field held a zombie blind to another player");
		helper.assertTrue(walled.getTarget() == player && retakes(walled, player), "the field reached a zombie behind a wall");
		helper.assertTrue(wither.getTarget() == player && !TenebrisWakingSession.blinds(wither, player), "the field blinded a boss");
		helper.assertTrue(lost(after) == 0.0F && lost(cow) == 0.0F && lost(wither) == 0.0F, "the field wounded something");
		long risen = helper.getLevel().getGameTime();
		Vec3 inReach = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 4)));
		helper.startSequence()
				.thenExecute(() -> late.teleportTo(inReach.x, inReach.y, inReach.z))
				.thenWaitUntil(() -> helper.assertTrue(late.getTarget() == null, "the field has not taken the zombie that came into it"))
				.thenExecute(() -> helper.assertFalse(retakes(late, player), "the zombie that came into the field took the spiller"))
				.thenWaitUntil(() -> helper.assertTrue(TenebrisWakingSession.fields(player) == 0, "the field still stands"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - risen >= TenebrisWakingRules.FIELD_TICKS - 1,
							"the field sank before its time");
					helper.assertTrue(retakes(after, player) && retakes(late, player), "the zombies could not take the spiller once the field sank");
					TransientServerStateEvents.endPlayerSession(player);
					stranger.close();
					captured.close();
				})
				.thenSucceed();
	}

	// ── Major: the shadows ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void shadowsWoundInPulsesAndKeepTheSpillerFromTheirBodiesTheirWholeLife(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 4, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Zombie first = hunting(helper, 6, 4, player);
		Zombie second = hunting(helper, 3, 6, player);
		Cow cow = body(helper, EntityType.COW, 5, 6);
		helper.assertTrue(visitUntil(helper, player, laid, 621L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(TenebrisWakingSession.shadows(player) == TenebrisWakingRules.shadows(20.0F),
				"a 20 mL pool did not tear " + TenebrisWakingRules.shadows(20.0F) + " shadows loose: " + TenebrisWakingSession.shadows(player));
		for (Zombie zombie : List.of(first, second)) {
			helper.assertTrue(TenebrisWakingSession.shadowed(zombie) && obscured(zombie) && zombie.getTarget() == null,
					"a zombie was not shadowed, Obscured and rid of the spiller");
			helper.assertFalse(retakes(zombie, player), "a shadowed zombie took the spiller");
		}
		helper.assertFalse(TenebrisWakingSession.shadowed(cow) || obscured(cow), "a shadow went to the cow");
		float pulse = TenebrisWakingRules.pulse(20.0F);
		float whole = SympathyRules.majorDamage(20.0F);
		long torn = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lost(first) > 0.0F, "the first pulse has not landed"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(first) - pulse) < 1.0E-3F, "the first pulse was not " + pulse + ": " + lost(first));
					helper.assertTrue(helper.getLevel().getGameTime() - torn >= TenebrisWakingRules.PULSE_GAP, "a shadow pulsed early");
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() - torn >= TenebrisWakingRules.SHADOW_TICKS - 5,
						"the shadows are young yet"))
				.thenExecute(() -> helper.assertFalse(retakes(first, player), "a shadowed zombie took the spiller late in its life"))
				.thenWaitUntil(() -> helper.assertFalse(TenebrisWakingSession.remembers(player.getUUID()), "the shadows still cling"))
				.thenExecute(() -> {
					for (Zombie zombie : List.of(first, second)) {
						helper.assertTrue(Math.abs(lost(zombie) - whole) < 1.0E-3F, "a shadow did not deal " + whole + " in all: " + lost(zombie));
						helper.assertTrue(retakes(zombie, player), "a zombie could not take the spiller once its shadow let go");
					}
					helper.assertTrue(lost(cow) == 0.0F, "the cow was wounded");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aBossKeepsItsTargetAndOnlyTakesTheShadowsWound(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 4, 8);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		wither.setTarget(player);
		helper.assertTrue(visitUntil(helper, player, laid, 623L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(TenebrisWakingSession.shadowed(wither), "no shadow went to the boss");
		helper.assertTrue(wither.getTarget() == player && !obscured(wither) && !TenebrisWakingSession.blinds(wither, player),
				"the shadow blinded or Obscured the boss");
		helper.assertTrue(retakes(wither, player), "the boss could not take the spiller under a shadow");
		float whole = SympathyRules.majorDamage(10.0F);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(TenebrisWakingSession.remembers(player.getUUID()), "the shadow still clings"))
				.thenExecute(() -> {
					helper.assertTrue(Math.abs(lost(wither) - whole) < 1.0E-3F, "the boss did not take " + whole + ": " + lost(wither));
					helper.assertTrue(wither.getTarget() == player, "the boss lost its target");
					captured.close();
				})
				.thenSucceed();
	}

	// ── Ending ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void aShadowEndsWithItsBodyAndEverythingEndsAtLogout(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 4, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Zombie doomed = hunting(helper, 6, 4, player);
		Zombie kept = hunting(helper, 3, 6, player);
		helper.assertTrue(visitUntil(helper, player, laid, 627L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(TenebrisWakingSession.shadows(player) == 2, "two shadows did not cling");
		Vec3 anchor = laid.anchor();
		helper.startSequence()
				.thenExecute(() -> doomed.kill())
				.thenWaitUntil(() -> helper.assertTrue(TenebrisWakingSession.shadows(player) == 1, "the dead zombie's shadow still clings"))
				.thenExecute(() -> {
					helper.assertTrue(TenebrisWakingSession.shadowed(kept), "the living zombie lost its shadow with the other");
					TenebrisWakingSession.raise(player, helper.getLevel(), anchor, anchor, Direction.UP.get3DDataValue(), List.of(kept));
					for (int i = 0; i < TenebrisWakingRules.MOST_FIELDS + 3; i++) {
						TenebrisWakingSession.raise(player, helper.getLevel(), anchor.add(0.0D, 0.0D, i * 0.1D), anchor,
								Direction.UP.get3DDataValue(), List.of());
					}
					helper.assertTrue(TenebrisWakingSession.fields(player) == TenebrisWakingRules.MOST_FIELDS,
							"a spiller kept " + TenebrisWakingSession.fields(player) + " fields, past " + TenebrisWakingRules.MOST_FIELDS);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(TenebrisWakingSession.remembers(player.getUUID()), "logging out left the spiller's fields or shadows");
					helper.assertTrue(retakes(kept, player), "a zombie stayed blind to a spiller who logged out");
					captured.close();
				})
				.thenSucceed();
	}
}
