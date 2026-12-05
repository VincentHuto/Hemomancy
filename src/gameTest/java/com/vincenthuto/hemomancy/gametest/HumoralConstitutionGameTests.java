package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralConstitution;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralParoxysm;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralStates;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.*;

/**
 * The humoral constitution with a real player (2026-12-01): coction refills grown schools to a floor and eases the dry
 * rule; crisis fills and burns its three dominant schools faster; nothing applies below the third Degree or with
 * inactive blood.
 */
@GameTestHolder("temper_validation")
@PrefixGameTestTemplate(false)
public final class HumoralConstitutionGameTests {
	private static final String EMPTY = "bastion/mobs/empty";
	private static final String BATCH = "humoral";

	private HumoralConstitutionGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, Degree {@code degree}, only the given alignment (pairs of school and value) and empty pools. */
	static ServerPlayer harbinger(CapturedPlayer captured, int degree, Object... alignment) {
		ServerPlayer player = captured.player;
		HemoCapabilityAccess.getBloodVolume(player).setActive(true);
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(degree);
		align(player, alignment);
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temper.set(school, 0.0F, TemperRules.MAX_CAP);
		return player;
	}

	/** Sets grown alignment to exactly the given pairs, every other school to 0. */
	static void align(ServerPlayer player, Object... alignment) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temperament.setTemperAlignment(school, 0.0F);
		for (int i = 0; i < alignment.length; i += 2) {
			temperament.setTemperAlignment((EnumBloodTemper) alignment[i], ((Number) alignment[i + 1]).floatValue());
		}
	}

	static float pool(ServerPlayer player, EnumBloodTemper school) {
		return HemoCapabilityAccess.getBloodTemper(player).get(school);
	}

	static void near(GameTestHelper helper, double expected, double actual, String what) {
		helper.assertTrue(Math.abs(expected - actual) < 1.0E-3D, what + ": expected " + expected + ", got " + actual);
	}

	// ── Coction ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void coctionRefillsGrownSchoolsToTheFloor(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 100, CONGEATIO, 100);
			TemperEvents.settle(player, 10.0F);
			near(helper, 1.5D, pool(player, FLAMMEUS), "ten seconds of coction refill");
			near(helper, 0.0D, pool(player, DUCTILIS), "a school never grown gets nothing");
			TemperEvents.settle(player, 200.0F);
			near(helper, 20.0D, pool(player, FLAMMEUS), "the floor is a quarter of the 80 cap");
			near(helper, 0.0D, pool(player, DUCTILIS), "still nothing in an ungrown school");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void belowDegreeThreeNothingApplies(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 2, FLAMMEUS, 100, CONGEATIO, 100);
			TemperEvents.settle(player, 200.0F);
			near(helper, 0.0D, pool(player, FLAMMEUS), "no coction floor before the third Degree");
			TemperCharge.Charge charge = TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F);
			helper.assertTrue(charge.dry(), "an empty pool runs dry");
			near(helper, 1.25D, charge.costMultiplier(), "the plain dry rule below the third Degree");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void coctionEasesDryCasting(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 100, CONGEATIO, 100);
			TemperCharge.Charge charge = TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F);
			helper.assertTrue(charge.dry(), "an empty pool runs dry");
			near(helper, 1.10D, charge.costMultiplier(), "coction eases the dry blood cost");
			near(helper, 0.95D, charge.strength(), "coction eases the dry strength");
		}
		helper.succeed();
	}

	// ── Crisis ──

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void crisisFillsAndBurnsFasterInDominantOnly(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			near(helper, 15.0D, TemperCharge.fillFromFood(player, FLAMMEUS, 10.0F), "a dominant school fills half again");
			near(helper, 15.0D, TemperCharge.fillFromFood(player, LUX, 10.0F), "Lux is dominant beside Flammeus");
			near(helper, 10.0D, TemperCharge.fillFromFood(player, CONGEATIO, 10.0F), "Congeatio is not dominant");
			TemperFixtures.carry(player);
			near(helper, 2.5D, TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F).plan().burn(),
					"a dominant school burns a quarter faster");
			near(helper, 2.0D, TemperCharge.plan(player, CONGEATIO, TemperRules.Kind.CAST, 2.0F).plan().burn(),
					"a school outside the crisis burns as before");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void crisisHasNoCoctionFloor(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			TemperEvents.settle(player, 200.0F);
			near(helper, 0.0D, pool(player, FLAMMEUS), "a crisis body does not refill itself");
		}
		helper.succeed();
	}

	// ── The paroxysm ──

	/** A D3 Flammeus crisis (dominant Flammeus, Animus, Lux) with every pool full, the paroxysm started by a cast. */
	private static long startParoxysm(GameTestHelper helper, ServerPlayer player) {
		TemperFixtures.carry(player);
		long start = player.level().getGameTime();
		TemperCharge.commit(player, TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F));
		helper.assertTrue(HumoralParoxysm.active(player, FLAMMEUS), "a full dominant cast starts the paroxysm");
		return start;
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void paroxysmStartsOnAFullDominantCast(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			helper.assertTrue(player.hasEffect(EffectInit.paroxysm), "the paroxysm shows as its status effect");
			helper.assertTrue(HarbingerAdvancementGranter.hasAdvancement(player, HarbingerAdvancementGranter.ADV_PAROXYSM),
					"the first paroxysm is a core-loop first");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void paroxysmBurnsNothingAndSurges(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			TemperCharge.Charge flammeus = TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F);
			near(helper, 0.0D, flammeus.plan().burn(), "a dominant school burns nothing");
			near(helper, 1.3D, flammeus.strength(), "and works at the surge");
			HemoCapabilityAccess.getBloodTemper(player).set(LUX, 0.0F, TemperRules.MAX_CAP);
			TemperCharge.Charge lux = TemperCharge.plan(player, LUX, TemperRules.Kind.CAST, 2.0F);
			helper.assertTrue(lux.outcome() == TemperRules.Outcome.TEMPERED, "an empty dominant school is opened too");
			near(helper, 1.3D, lux.strength(), "at the surge");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void nonDominantSchoolIsUntouched(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			HemoCapabilityAccess.getBloodTemper(player).set(CONGEATIO, 0.0F, TemperRules.MAX_CAP);
			TemperCharge.Charge charge = TemperCharge.plan(player, CONGEATIO, TemperRules.Kind.CAST, 2.0F);
			helper.assertTrue(charge.dry(), "Congeatio stays outside the paroxysm and runs dry");
			near(helper, 0.90D, charge.strength(), "under the plain dry rule");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void paroxysmVentsAtTheEnd(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			long start = startParoxysm(helper, player);
			HumoralParoxysm.tick(player, start + 159);
			helper.assertTrue(pool(player, FLAMMEUS) > 0.0F, "no vent before the end");
			HumoralParoxysm.tick(player, start + 160);
			near(helper, 0.0D, pool(player, FLAMMEUS), "Flammeus vents");
			near(helper, 0.0D, pool(player, ANIMUS), "Animus vents");
			near(helper, 0.0D, pool(player, LUX), "Lux vents");
			near(helper, TemperRules.MAX_CAP, pool(player, CONGEATIO), "Congeatio keeps its pool");
			helper.assertFalse(HumoralParoxysm.active(player, FLAMMEUS), "the paroxysm is over");
			helper.assertFalse(player.hasEffect(EffectInit.paroxysm), "its status effect is gone");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void pulsesDoNotRestartIt(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			long start = startParoxysm(helper, player);
			helper.assertFalse(HumoralParoxysm.tryStart(player, FLAMMEUS, TemperRules.Outcome.TEMPERED, 80.0F, 80.0F,
					start + 10), "a pulse during a paroxysm does not start another");
			HumoralParoxysm.tick(player, start + 160);
			near(helper, 0.0D, pool(player, FLAMMEUS), "the vent still comes at the first one's end");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void gapHoldsBetweenParoxysms(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			long start = startParoxysm(helper, player);
			HumoralParoxysm.tick(player, start + 160);
			TemperFixtures.carry(player);
			helper.assertFalse(HumoralParoxysm.tryStart(player, FLAMMEUS, TemperRules.Outcome.TEMPERED, 80.0F, 80.0F,
					start + 300), "too soon after the last");
			helper.assertTrue(HumoralParoxysm.tryStart(player, FLAMMEUS, TemperRules.Outcome.TEMPERED, 80.0F, 80.0F,
					start + 600), "thirty seconds after the last began");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void dominantSetIsFixedAtTheStart(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			long start = startParoxysm(helper, player);
			align(player, CONGEATIO, 120);
			near(helper, 0.0D, TemperCharge.plan(player, FLAMMEUS, TemperRules.Kind.CAST, 2.0F).plan().burn(),
					"Flammeus stays in the paroxysm it started");
			HumoralParoxysm.tick(player, start + 160);
			near(helper, 0.0D, pool(player, FLAMMEUS), "the schools taken at the start vent");
			near(helper, 0.0D, pool(player, LUX), "the schools taken at the start vent");
			near(helper, TemperRules.MAX_CAP, pool(player, CONGEATIO), "the new lean does not");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void deathEndsItWithoutAVent(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			float held = pool(player, FLAMMEUS);
			HumoralParoxysm.endWithoutVent(player);
			helper.assertFalse(HumoralParoxysm.active(player, FLAMMEUS), "death ends it");
			near(helper, held, pool(player, FLAMMEUS), "without a vent");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void logoutVents(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			TransientServerStateEvents.endPlayerSession(player);
			near(helper, 0.0D, pool(player, FLAMMEUS), "logging out vents, so a relog keeps nothing");
			helper.assertFalse(HumoralParoxysm.active(player, FLAMMEUS), "and ends it");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void paroxysmStatesLastLongerAndStack(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
			helper.assertTrue(SchoolStates.apply(surged(player, FLAMMEUS), player, pig, SchoolState.SEARING, 0, 1),
					"Searing lands");
			MobEffectInstance searing = pig.getEffect(SchoolState.SEARING.effect());
			helper.assertTrue(searing != null && searing.getDuration() == 120,
					"Searing lasts half again (80 to 120), got " + (searing == null ? "none" : searing.getDuration()));
			helper.assertTrue(SchoolStates.apply(surged(player, ANIMUS), player, pig, SchoolState.PRESSURE, 0, 1),
					"Pressure lands");
			helper.assertTrue(SchoolStates.levels(pig, SchoolState.PRESSURE) == 2,
					"Pressure takes one more level, got " + SchoolStates.levels(pig, SchoolState.PRESSURE));
		}
		helper.succeed();
	}

	/** A hit of {@code school} cast by {@code player} at the paroxysm's surge, as a surged charge lays it. */
	private static SchoolHitContext surged(ServerPlayer player, EnumBloodTemper school) {
		return new SchoolHitContext(Hemomancy.rloc("humoral_test"), school, null, player.getUUID(), player.getUUID(),
				java.util.UUID.randomUUID(), SchoolHitContext.Kind.DIRECT, SchoolHitContext.Role.APPLY_STATE, 1.0F, 0, 1,
				HumoralParoxysm.surge(player, school));
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void plainHitsGetNoParoxysmStates(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
			helper.assertTrue(SchoolStates.apply(player, pig, SchoolState.SEARING, 0), "Searing lands");
			MobEffectInstance searing = pig.getEffect(SchoolState.SEARING.effect());
			helper.assertTrue(searing != null && searing.getDuration() == 80,
					"a plain hit (a melee blow, an armour ability) lays the plain state, got "
							+ (searing == null ? "none" : searing.getDuration()));
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void paroxysmLeavesPlayersAlone(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer target = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			startParoxysm(helper, player);
			float surge = HumoralParoxysm.surge(player, FLAMMEUS);
			helper.assertTrue(HumoralStates.ticks(player, target.player, SchoolState.SEARING, 80, surge) == 80,
					"no longer states on another player");
			helper.assertTrue(HumoralStates.extraLevels(player, target.player, SchoolState.PRESSURE, surge) == 0,
					"no extra levels on another player");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void coctionShortensStatesFromCreaturesOnly(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer other = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 100, CONGEATIO, 100);
			Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
			helper.assertTrue(HumoralStates.ticks(pig, player, SchoolState.RIME, 120, 1.0F) == 90, "a creature's state fades faster");
			helper.assertTrue(HumoralStates.ticks(null, player, SchoolState.RIME, 120, 1.0F) == 90, "so does a state with no caster");
			helper.assertTrue(HumoralStates.ticks(player, player, SchoolState.VEILED, 120, 1.0F) == 120, "a self-laid state is kept");
			helper.assertTrue(HumoralStates.ticks(other.player, player, SchoolState.RIME, 120, 1.0F) == 120,
					"another player's state is untouched");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, batch = BATCH, timeoutTicks = 40)
	public static void inactiveBloodNothingApplies(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, FLAMMEUS, 120);
			HemoCapabilityAccess.getBloodVolume(player).setActive(false);
			helper.assertFalse(HumoralConstitution.of(player).settled(), "inactive blood shows no constitution");
			near(helper, 10.0D, TemperCharge.fillFromFood(player, FLAMMEUS, 10.0F), "no crisis fill");
		}
		helper.succeed();
	}
}
