package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingSession;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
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
import net.minecraft.world.entity.monster.EnderMan;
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
 * Ground blood, stage 3: Ferric blood woken for a real player at each step of their lean, visited with a seeded random.
 * Slight stands the pool up as filings that lodge a burr (and Lodestone) in what stands in them once a gap, and is gone
 * when its turn ends; middle snaps the two nearest marked enemies into each other (a lone one, marked first, into the
 * pool) and bodies that meet in time clash, a boss never moved; major closes plates on the nearest marked enemies (an
 * unmarked one marked first), which crush after their fold and spend the Lodestone. Husks stand in for enemies under a
 * stone roof. A body that has to be drawn keeps its AI with every goal taken away, since a body without AI never travels.
 */
@GameTestHolder("ground_network_validation")
@PrefixGameTestTemplate(false)
public final class FerricWakingGameTests {
	private static final String EMPTY = "empty";
	private static final String BATCH = "ferric_waking";
	private static final EnumBloodTemper FERRIC = EnumBloodTemper.FERRIC;
	private static final ResourceLocation PIG = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
	/** Enough visits that a step's chance would all but surely have rolled. */
	private static final int MANY = 400;

	private FerricWakingGameTests() {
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
		return harbinger(captured, helper, x, z, FERRIC, 35, EnumBloodTemper.FLAMMEUS, 65);
	}

	private static ServerPlayer middle(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, FERRIC, 50, EnumBloodTemper.FLAMMEUS, 50);
	}

	private static ServerPlayer major(CapturedPlayer captured, GameTestHelper helper, int x, int z) {
		return harbinger(captured, helper, x, z, FERRIC, 100);
	}

	/** {@code ml} of Ferric blood credited to {@code spiller}, on the floor at (x, z). */
	private static BloodPool pool(GameTestHelper helper, ServerPlayer spiller, double x, double z, float ml) {
		Vec3 floor = Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(0, 1, 0))).add(x, 0.0D, z);
		Optional<BloodPool> laid = BloodPools.spill(helper.getLevel(), floor, Direction.UP, ml, BloodPool.mask(List.of(FERRIC)), PIG, spiller);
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

	private static boolean marked(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.LODESTONE);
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
					helper.assertTrue(state.isAir(), "woken Ferric blood set a block at " + new BlockPos(x, y, z) + ": " + state);
				}
			}
		}
	}

	// ── Slight: the filings ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 200)
	public static void aSlightPoolStandsAsFilingsAndLodgesABurrInTheHuskStandingInIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = slight(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk in = body(helper, EntityType.HUSK, 4, 4);
		Cow cow = body(helper, EntityType.COW, 4, 4);
		Husk beside = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 301L, found -> found.map(pool -> pool.turned() != 0).orElse(false)),
				"the slight pool never turned");
		BloodPool turned = now(helper, laid).orElseThrow();
		long until = turned.turnedUntil();
		helper.assertTrue(turned.turnedAs() == FERRIC && until - helper.getLevel().getGameTime() == FerricWakingRules.FIELD_TICKS,
				"the pool did not stand as filings for " + FerricWakingRules.FIELD_TICKS + " ticks: " + turned);
		var knowledge = HemoCapabilityAccess.getLiberKnowledge(player);
		helper.assertTrue(knowledge.hasEntry(LiberEntryDefinitions.WOKEN_FERRIC) && knowledge.hasEntry(LiberEntryDefinitions.GROUND_BLOOD),
				"the first Ferric wake did not open Woken Ferric and Ground Blood");
		SympathyService.visit(player, RandomSource.create(303L));
		helper.assertTrue(marked(in) && LodgedNeedles.count(in) == 1, "the husk standing in the filings took no burr: " + LodgedNeedles.count(in));
		helper.assertFalse(marked(beside) || marked(cow), "the husk beside the pool or the cow in it was marked");
		helper.assertTrue(lost(in) == 0.0F, "the burr wounded the husk");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.TURNED_TOUCH_ML)) < 1.0E-4F,
				"the burr did not spend " + SympathyRules.TURNED_TOUCH_ML + " mL for the one enemy in it: " + now(helper, laid));
		long second = helper.getLevel().getGameTime() + FerricWakingRules.BURR_GAP;
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= second, "the next burr is not due"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(307L));
					helper.assertTrue(LodgedNeedles.count(in) == 2, "the next burr did not lodge: " + LodgedNeedles.count(in));
				})
				.thenWaitUntil(() -> helper.assertTrue(helper.getLevel().getGameTime() >= until, "the filings still stand"))
				.thenExecute(() -> {
					SympathyService.visit(player, RandomSource.create(309L));
					helper.assertTrue(now(helper, laid).isEmpty(), "the pool outlived its filings");
					nothingSet(helper, 2, 7, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	// ── Middle: the snap ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void aMiddlePoolSnapsTheTwoMarkedTogetherAndTheyClash(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk west = mover(helper, EntityType.HUSK, 2, 4);
		Husk east = mover(helper, EntityType.HUSK, 7, 4);
		Husk unmarked = body(helper, EntityType.HUSK, 4, 6);
		Cow cow = body(helper, EntityType.COW, 4, 2);
		Vec3 cowAt = cow.position();
		LodgedNeedles.lodge(player, west, null);
		LodgedNeedles.lodge(player, east, null);
		double apart = flat(west.position(), east.position());
		helper.assertTrue(visitUntil(helper, player, laid, 311L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(FerricWakingSession.snapping(west) && FerricWakingSession.snapping(east), "the two marked are not snapped");
		helper.assertFalse(FerricWakingSession.snapping(unmarked) || marked(unmarked), "the nearer unmarked husk was snapped or marked");
		helper.assertTrue(Math.abs(now(helper, laid).map(BloodPool::amount).orElse(0.0F) - (20.0F - SympathyRules.MIDDLE_ML)) < 1.0E-4F,
				"the snap did not spend " + SympathyRules.MIDDLE_ML + " mL: " + now(helper, laid));
		long snapped = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!FerricWakingSession.snapping(west) && !FerricWakingSession.snapping(east),
						"the snap has not ended"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - snapped <= FerricWakingRules.CLASH_TICKS + 1, "the snap ran past its time");
					double together = flat(west.position(), east.position());
					helper.assertTrue(together < 1.5D && together < apart - 3.0D, "the two were not snapped together: " + apart + " -> " + together);
					helper.assertTrue(Math.abs(lost(west) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F
							&& Math.abs(lost(east) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F,
							"the two did not clash for " + FerricWakingRules.CLASH_DAMAGE + " each: " + lost(west) + ", " + lost(east));
					helper.assertTrue(lost(unmarked) == 0.0F && lost(cow) == 0.0F && cow.position().distanceTo(cowAt) < 1.0E-6D,
							"a bystander was wounded or moved");
					helper.assertFalse(FerricWakingSession.remembers(player.getUUID()), "the ended snap was left in session state");
					nothingSet(helper, 0, 10, 0, 3);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void withFewerThanTwoMarkedTheNearestIsMarkedAndSnappedIntoThePool(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		Husk near = mover(helper, EntityType.HUSK, 7, 4);
		Husk far = body(helper, EntityType.HUSK, 4, 8);
		LodgedNeedles.lodge(player, far, null);
		helper.assertTrue(visitUntil(helper, player, laid, 313L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(marked(near) && FerricWakingSession.snapping(near), "the nearest was not marked and snapped");
		helper.assertFalse(FerricWakingSession.snapping(far), "the one marked body was snapped alone");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(FerricWakingSession.snapping(near), "the snap has not ended"))
				.thenExecute(() -> {
					double off = flat(near.position(), laid.anchor());
					helper.assertTrue(off <= FerricWakingRules.LANDED + 0.4D, "the husk was not snapped into the pool: " + off + " off");
					helper.assertTrue(Math.abs(lost(near) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F, "the pool's iron did not meet it: " + lost(near));
					helper.assertTrue(lost(far) == 0.0F, "the far husk was wounded");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void aBossTheFilingsCannotDrawTakesTheSnapWhereItStands(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		// A Wither takes no effect at all, so it can never carry Lodestone: it is the nearest, never marked.
		WitherBoss wither = body(helper, EntityType.WITHER, 6, 4);
		Husk marked = body(helper, EntityType.HUSK, 4, 8);
		LodgedNeedles.lodge(player, marked, null);
		Vec3 witherAt = wither.position();
		helper.assertTrue(visitUntil(helper, player, laid, 317L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertFalse(marked(wither), "a Wither carried Lodestone");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(FerricWakingSession.snapping(wither), "the snap has not ended"))
				.thenExecute(() -> {
					helper.assertTrue(flat(wither.position(), witherAt) < 1.0E-6D, "the boss was moved");
					helper.assertTrue(Math.abs(lost(wither) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F, "the boss took no snap: " + lost(wither));
					helper.assertTrue(lost(marked) == 0.0F, "the lone marked husk was snapped");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 80)
	public static void aBodyTooHeavyToDrawClashesWithTheOneDrawnToIt(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = middle(captured, helper, 1, 7);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
		// An enderman stands taller than Animus's mass may move.
		EnderMan tall = body(helper, EntityType.ENDERMAN, 6, 4);
		Husk husk = mover(helper, EntityType.HUSK, 2, 4);
		LodgedNeedles.lodge(player, tall, null);
		LodgedNeedles.lodge(player, husk, null);
		Vec3 tallAt = tall.position();
		helper.assertTrue(visitUntil(helper, player, laid, 319L, found -> wokeSome(found, 20.0F)), "the middle pool never woke");
		helper.assertTrue(FerricWakingSession.snapping(tall) && FerricWakingSession.snapping(husk), "the enderman and the husk were not snapped");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(FerricWakingSession.snapping(husk), "the snap has not ended"))
				.thenExecute(() -> {
					helper.assertTrue(flat(tall.position(), tallAt) < 1.0E-6D, "the enderman was moved");
					helper.assertTrue(Math.abs(lost(tall) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F
							&& Math.abs(lost(husk) - FerricWakingRules.CLASH_DAMAGE) < 1.0E-4F,
							"the enderman and the husk drawn to it did not clash: " + lost(tall) + ", " + lost(husk));
					captured.close();
				})
				.thenSucceed();
	}

	// ── Major: the plates ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 120)
	public static void platesCloseOnTheMarkedFirstAndCrushSpendingTheLodestone(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk near = body(helper, EntityType.HUSK, 6, 4);
		Husk far = body(helper, EntityType.HUSK, 4, 7);
		LodgedNeedles.lodge(player, far, null);
		helper.assertTrue(visitUntil(helper, player, laid, 323L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(FerricWakingSession.folding(far) && !FerricWakingSession.folding(near) && FerricWakingSession.folds(player) == 1,
				"a 10 mL pool did not close plates on the one marked husk alone");
		long closed = helper.getLevel().getGameTime();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertFalse(FerricWakingSession.folding(far), "the plates still fold"))
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getGameTime() - closed >= FerricWakingRules.FOLD_TICKS, "the plates crushed before their fold");
					helper.assertTrue(Math.abs(lost(far) - FerricWakingRules.crush(10.0F)) < 1.0E-3F,
							"the crush dealt " + lost(far) + ", not " + FerricWakingRules.crush(10.0F));
					helper.assertFalse(marked(far) || LodgedNeedles.count(far) > 0, "the crush left the Lodestone");
					helper.assertTrue(lost(near) == 0.0F && !marked(near), "the nearer unmarked husk was touched");
					helper.assertFalse(FerricWakingSession.remembers(player.getUUID()), "the crushed plates were left in session state");
					nothingSet(helper, 2, 8, 2, 7);
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void anUnmarkedEnemyIsMarkedFirstAndALargePoolClosesOnMore(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = major(captured, helper, 1, 1);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 20.0F);
			Husk a = body(helper, EntityType.HUSK, 6, 4);
			Husk b = body(helper, EntityType.HUSK, 2, 4);
			Husk c = body(helper, EntityType.HUSK, 4, 7);
			helper.assertTrue(visitUntil(helper, player, laid, 327L, Optional::isEmpty), "the major pool never woke");
			helper.assertTrue(FerricWakingSession.folds(player) == SympathyRules.majorTargets(20.0F),
					"a 20 mL pool closed plates on " + FerricWakingSession.folds(player) + " bodies, not " + SympathyRules.majorTargets(20.0F));
			for (Husk husk : List.of(a, b, c)) {
				if (FerricWakingSession.folding(husk)) helper.assertTrue(marked(husk), "plates closed on an unmarked body");
			}
			helper.assertTrue(lost(a) == 0.0F && lost(b) == 0.0F && lost(c) == 0.0F, "the plates crushed at once");
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertFalse(FerricWakingSession.remembers(player.getUUID()), "logging out left the spiller's plates in session state");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 60)
	public static void platesWhoseBodyDiesAreDroppedAndTheSpillersFoldsAreCapped(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = major(captured, helper, 1, 1);
		BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
		Husk husk = body(helper, EntityType.HUSK, 7, 4);
		helper.assertTrue(visitUntil(helper, player, laid, 329L, Optional::isEmpty), "the major pool never woke");
		helper.assertTrue(FerricWakingSession.folding(husk), "no plates closed on the husk");
		husk.discard();
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(FerricWakingSession.folds(player) == 0, "the plates folded on after their body was gone"))
				.thenExecute(() -> {
					helper.assertFalse(FerricWakingSession.remembers(player.getUUID()), "the dropped plates were left in session state");
					for (int i = 0; i < FerricWakingRules.MOST_FOLDS + 3; i++) {
						Husk more = body(helper, EntityType.HUSK, 1 + i % 8, 1);
						FerricWakingSession.close(player, helper.getLevel(), more, 10.0F, i);
					}
					helper.assertTrue(FerricWakingSession.folds(player) == FerricWakingRules.MOST_FOLDS,
							"a spiller kept " + FerricWakingSession.folds(player) + " folds, past " + FerricWakingRules.MOST_FOLDS);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertFalse(FerricWakingSession.remembers(player.getUUID()), "logging out left the spiller's plates");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void platesNeedAClearLine(GameTestHelper helper) {
		room(helper, 0, 10, 0, 8);
		for (int x = 2; x <= 6; x++) for (int y = 1; y <= 4; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.STONE_BRICKS);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = major(captured, helper, 1, 7);
			BloodPool laid = pool(helper, player, 4.5D, 4.5D, 10.0F);
			Husk walled = body(helper, EntityType.HUSK, 4, 2);
			Husk open = body(helper, EntityType.HUSK, 7, 4);
			LodgedNeedles.lodge(player, walled, null);
			helper.assertTrue(visitUntil(helper, player, laid, 331L, Optional::isEmpty), "the major pool never woke");
			helper.assertFalse(FerricWakingSession.folding(walled), "plates closed on a husk behind a wall");
			helper.assertTrue(FerricWakingSession.folding(open), "plates did not close on the husk in the open");
			TransientServerStateEvents.endPlayerSession(player);
		}
		helper.succeed();
	}
}
