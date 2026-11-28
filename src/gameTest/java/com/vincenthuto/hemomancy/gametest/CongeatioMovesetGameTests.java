package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.CruorJavelinEntity;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.animus.TendonLineSculpting;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinLight;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinThrowRules;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CrystallineBloomRules;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseRules;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import net.minecraft.world.entity.LivingEntity;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspRules;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialGraspSculpting;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.RimeSplash;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.RimeStringRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashTapStrike;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3 (Congeatio): the school's light is the rime string (two close flurries of rime shards that burst
 * a few paces ahead into a splash of frost, then a fan of three), paced by the Rime build limit so one string Sets a
 * knot of bodies; the recall of a stuck javelin comes first. A drawn javelin goes through a Set body. The school guard's
 * wall chills what stands beside it. The Glacial Course is the movement key: a slide that keeps its momentum, freezes
 * water, chills what it passes and kicks off a Set body; held with nothing to grab it paves ahead, a paid pulse at a
 * time, and gives the key to plain blood's cling or tendon where they would take it. The Glacial Grasp family's
 * gestures: a quick release bursts Cryogenic Pulse, a release at full grip passes the Rimebound Sentence on, and a hand
 * on a Set body forms at once. Crystalline Bloom spends Rime.
 *
 * <p>Every move wakes only when its memory is known, pays through its own owner, and stops short of blood. The movement
 * key is driven through {@link MoveService} as its payload calls it, the server's tick run by hand and the body moved by
 * its own velocity, since a captured player is not ticked by the level; a course stepped through in one game tick is
 * the same course, its timers counted by its own steps.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class CongeatioMovesetGameTests {
	private static final String EMPTY = "empty";
	/** The course lanes run along +x at this z on the raised floor. */
	private static final double LANE_Z = 11.5D;
	private static final Vec3 EAST = new Vec3(1.0D, 0.0D, 0.0D);

	private CongeatioMovesetGameTests() {
	}

	// ── Fixtures ──

	/** Two layers of stone at y 0 and 1 over x 0..30, z 0..22, air above to y 10: room to cut a pond or a gap. */
	private static void raised(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 30; x++) {
			for (int z = 0; z <= 22; z++) {
				for (int y = 0; y <= 10; y++) {
					level.setBlock(at(helper, x, y, z), (y <= 1 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
				}
			}
		}
	}

	/** Feet on the raised floor at {@code x}, {@code z} (relative). */
	private static Vec3 onRaised(GameTestHelper helper, double x, double z) {
		BlockPos base = at(helper, 0, 2, 0);
		return new Vec3(base.getX() + x, base.getY(), base.getZ() + z);
	}

	/** Fills x0..x1, y, z0..z1 (relative) with {@code block}. */
	private static void fill(GameTestHelper helper, int x0, int x1, int y0, int y1, int z0, int z1, Block block) {
		for (int x = x0; x <= x1; x++) {
			for (int y = y0; y <= y1; y++) {
				for (int z = z0; z <= z1; z++) helper.getLevel().setBlock(at(helper, x, y, z), block.defaultBlockState(), 2);
			}
		}
	}

	/** A still, sturdy husk with its feet at {@code feet}. */
	private static Husk husk(GameTestHelper helper, Vec3 feet, double health) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		husk.setHealth((float) health);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static int rime(Husk husk) {
		return SchoolStates.levels(husk, SchoolState.RIME);
	}


	/** Ticks of Rime {@code body} has left. */
	private static long rimeFor(LivingEntity body) {
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(SchoolState.RIME);
		return entry == null ? 0L : entry.expires - body.level().getGameTime();
	}

	/** Looks level along {@code along} from {@code feet}, at eye height. */
	private static void lookAlong(ServerPlayer player, Vec3 feet, Vec3 along) {
		aim(player, feet, feet.add(0.0D, player.getEyeHeight(), 0.0D).add(along.scale(30.0D)));
	}

	/**
	 * One pulse of {@code id} at {@code base} mL and {@code cadence}: its price after the cost ledger and Temper, as every
	 * moveset pulse pays.
	 */
	private static double pulsePrice(ServerPlayer player, String id, double base, int cadence) {
		BloodManipulation owner = ManipulationInit.getByName(id);
		var charge = TemperCharge.forPulse(player, owner, cadence, base);
		return base * ManipulationCostLedger.collect(player, owner, 1.0D, charge).totalMultiplier();
	}

	/** What an R cast of {@code id} costs now, after the cost ledger and Temper. */
	private static double castPrice(ServerPlayer player, String id) {
		BloodManipulation owner = ManipulationInit.getByName(id);
		var charge = TemperCharge.forCast(player, owner, 1.0F, false);
		return ManipulationCostLedger.collect(player, owner, 1.0D, charge).effectiveCost();
	}

	private static List<CruorJavelinEntity> flurries(GameTestHelper helper, ServerPlayer player) {
		AABB room = new AABB(Vec3.atLowerCornerOf(at(helper, -2, -2, -2)), Vec3.atLowerCornerOf(at(helper, 34, 14, 26)));
		return helper.getLevel().getEntitiesOfClass(CruorJavelinEntity.class, room,
				entity -> entity.kind() == CruorJavelinEntity.Kind.FLURRY && entity.getOwner() == player);
	}

	/** One tap that must throw {@code beat}, charged to Cruor Javelin at {@code base} mL, its flurries in the air. */
	private static void beat(GameTestHelper helper, ServerPlayer player, int beat, double base) {
		double price = pulsePrice(player, "cruor_javelin", base, RimeStringRules.CADENCE);
		double before = blood(player);
		helper.assertTrue(MovesetDispatcher.light(player), "the tap for beat " + beat + " was not taken");
		helper.assertTrue(CruorJavelinLight.lastBeat(player) == beat, "the tap threw beat " + CruorJavelinLight.lastBeat(player)
				+ ", not " + beat);
		double spent = before - blood(player);
		helper.assertTrue(Math.abs(spent - price) < 0.01D, "beat " + beat + " cost " + spent + " mL, not " + price);
		int expected = RimeStringRules.spread(beat).length;
		helper.assertTrue(flurries(helper, player).size() == expected, "beat " + beat + " threw " + flurries(helper, player).size()
				+ " flurries, not " + expected);
	}

	/**
	 * One server tick of the movement key as the level would run it for this player: the key's work and hold, then the
	 * cling, then the body moved by its own velocity while nothing roots it.
	 */
	private static void step(ServerPlayer player) {
		MoveService.tick(player);
		ClingService.serverTick(player);
		if (!HemoCapabilityAccess.getCling(player).isClinging()) player.move(MoverType.SELF, player.getDeltaMovement());
	}

	/** Grasp active, the course known, the Staff in hand, standing on the raised floor facing +x. */
	private static void courser(GameTestHelper helper, ServerPlayer player, double x, String... alsoKnown) {
		List<String> known = new ArrayList<>(List.of("glacial_grasp"));
		known.addAll(List.of(alsoKnown));
		prepare(player, 4_000.0D, "glacial_grasp", known.toArray(String[]::new));
		learn(player, "glacial_course");
		holdStaff(player);
		Vec3 feet = onRaised(helper, x, LANE_Z);
		lookAlong(player, feet, EAST);
		player.setDeltaMovement(Vec3.ZERO);
		player.setOnGround(true);
	}

	private static boolean cruor(GameTestHelper helper, int x, int y, int z) {
		return helper.getLevel().getBlockState(at(helper, x, y, z)).is(BlockInit.frozen_cruor.get());
	}

	private static boolean said(CapturedPlayer captured, String key, String english) {
		return captured.chat.stream().anyMatch(line -> line.contains(key) || line.contains(english));
	}

	private static long count(CapturedPlayer captured, String key, String english) {
		return captured.chat.stream().filter(line -> line.contains(key) || line.contains(english)).count();
	}

	/** Ends any course left running and lets go of the key. */
	private static void stopCourse(ServerPlayer player) {
		MoveService.release(player);
		MovesetTicks.stop(player, GlacialCourseMove.TICKER);
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static ItemStack holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
		return form;
	}

	// ── LIGHT: the rime string ──

	/** Glacial Grasp active, Cruor Javelin known and not carried: three taps ten ticks apart throw 1, 2 and the fan of 3. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void lightStringAnswersWithGraspActive(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof CruorJavelinLight).isPresent(),
							"Congeatio's school light is not the rime string with Glacial Grasp active");
					helper.assertTrue(!HemoCapabilityAccess.getKnownManipulations(player).isManipEquipped(ManipulationInit.cruor_javelin.get()),
							"the school light had to be carried");
					beat(helper, player, 1, RimeStringRules.BEAT_ML);
				})
				.thenIdle(RimeStringRules.MIN_GAP_TICKS)
				.thenExecute(() -> beat(helper, player, 2, RimeStringRules.BEAT_ML))
				.thenIdle(RimeStringRules.MIN_GAP_TICKS)
				.thenExecute(() -> beat(helper, player, 3, RimeStringRules.FAN_ML))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Taps every two ticks: only the beats are thrown and paid, every tap is taken, and no lash ever answers. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void mashedTapsNeverCrackTheWhip(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp", "blood_lash");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		List<Integer> beats = new ArrayList<>();
		GameTestSequence sequence = helper.startSequence();
		for (int tap = 0; tap < 12; tap++) {
			sequence = sequence.thenExecute(() -> {
				int was = CruorJavelinLight.lastBeat(player);
				double beat = pulsePrice(player, "cruor_javelin", RimeStringRules.BEAT_ML, RimeStringRules.CADENCE);
				double fan = pulsePrice(player, "cruor_javelin", RimeStringRules.FAN_ML, RimeStringRules.CADENCE);
				double before = blood(player);
				helper.assertTrue(MovesetDispatcher.light(player), "a mashed tap fell through");
				helper.assertTrue("no session".equals(sessionOf(player)), "a lash answered a mashed tap: " + sessionOf(player));
				int now = CruorJavelinLight.lastBeat(player);
				double spent = before - blood(player);
				if (now != was) {
					beats.add(now);
					double price = RimeStringRules.fan(now) ? fan : beat;
					helper.assertTrue(Math.abs(spent - price) < 0.01D, "beat " + now + " cost " + spent + ", not " + price);
				} else {
					helper.assertTrue(spent == 0.0D, "a dropped tap cost " + spent + " mL");
				}
			}).thenIdle(2);
		}
		sequence.thenExecute(() -> {
			helper.assertTrue(beats.equals(List.of(1, 2, 3)), "the mashed string threw " + beats + ", not 1, 2, 3");
			captured.close();
		}).thenSucceed();
	}

	/** Cruor Javelin unknown: the light falls to plain blood's whip tap. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void lightFallsToWhipWhenJavelinUnknown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp", "blood_lash");
			holdStaff(player);
			Optional<LightStrike> light = Moveset.light(player);
			helper.assertTrue(light.filter(strike -> strike instanceof LashTapStrike tap && "blood_lash".equals(tap.ownerId())).isPresent(),
					"an unknown rime string did not fall to the whip: " + light);
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).isEmpty(), "plain blood is named as a school light");
		}
		helper.succeed();
	}

	/** Short of blood, a tap fizzles: taken, nothing thrown, nothing paid, the string where it was. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void lightFizzlesShortOfBlood(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 1.0D, "glacial_grasp", "glacial_grasp");
			learn(player, "cruor_javelin");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 13.5D);
			lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
			helper.assertTrue(MovesetDispatcher.light(player), "a fizzled tap fell through to the whip");
			helper.assertTrue(CruorJavelinLight.lastBeat(player) == 0, "a fizzled tap advanced the string");
			helper.assertTrue(flurries(helper, player).isEmpty(), "a fizzled tap threw a flurry");
			helper.assertTrue(blood(player) == 1.0D, "a fizzled tap cost blood");
		}
		helper.succeed();
	}

	/** Aimed at a stuck drawn javelin, a tap recalls it for half its blood; elsewhere the same tap is the string's first beat. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void lightRecallComesFirst(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
		double paid = 40.0D;
		CruorJavelinEntity javelin = CruorJavelinEntity.thrown(helper.getLevel(), player, player.getEyePosition(),
				CruorJavelinThrowRules.STAGES, paid);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(javelin.isAlive() && javelin.stuck(), "the javelin has not stuck in the floor"))
				.thenExecute(() -> {
					try {
						aim(player, stand, javelin.position());
						helper.assertTrue(CruorJavelinLight.aimed(player) == javelin, "the click does not find the caster's stuck javelin");
						double before = blood(player);
						helper.assertTrue(MovesetDispatcher.light(player), "the recall was not taken");
						double back = blood(player) - before;
						helper.assertTrue(Math.abs(back - CruorJavelinThrowRules.refund(paid)) < 1.0E-6D, "the javelin gave back " + back);
						helper.assertTrue(BloodFlowLedger.collect(player, HemoCapabilityAccess.getBloodVolume(player))
								.contribution("cruor_javelin_recall").isPresent(), "the recall's return was not recorded in the flow ledger");
						helper.assertTrue(javelin.takePaid() == 0.0D, "the recalled javelin still holds blood to give back");
						helper.assertTrue(!javelin.isAlive(), "the recalled javelin still stands");
						helper.assertTrue(CruorJavelinLight.lastBeat(player) == 0, "the recall also threw a beat");
						lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
						helper.assertTrue(MovesetDispatcher.light(player) && CruorJavelinLight.lastBeat(player) == 1,
								"with no javelin in the look the tap is not the string's first beat");
					} finally {
						if (javelin.isAlive()) javelin.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** One dry husk four blocks out takes beats 1, 2 and the fan's middle burst: three levels, Set. A body struck twice by one throw builds once. */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void stringLaysThreeLevelsOnOneBody(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		Husk target = husk(helper, feet(helper, 10.8D, 9.5D), 300.0D);
		Husk twice = husk(helper, feet(helper, 3.5D, 3.5D), 300.0D);
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "beat 1 was not taken"))
				.thenIdle(RimeStringRules.MIN_GAP_TICKS)
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "beat 2 was not taken"))
				.thenIdle(RimeStringRules.MIN_GAP_TICKS)
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player) && CruorJavelinLight.lastBeat(player) == 3,
						"the fan was not thrown"))
				.thenWaitUntil(() -> helper.assertTrue(flurries(helper, player).isEmpty(), "the fan's flurries are still in the air"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(rime(target) == 3, "one string laid " + rime(target) + " Rime levels, not three");
						Set<Integer> struck = new HashSet<>();
						Vec3 centre = twice.getBoundingBox().getCenter();
						RimeSplash.burst(helper.getLevel(), player, centre, RimeStringRules.FAN_SPLASH_RADIUS, 1.0D, struck);
						float once = twice.getHealth();
						int rimeOnce = rime(twice);
						RimeSplash.burst(helper.getLevel(), player, centre, RimeStringRules.FAN_SPLASH_RADIUS, 1.0D, struck);
						helper.assertTrue(once < 300.0F, "the first splash did not strike");
						helper.assertTrue(twice.getHealth() == once && rime(twice) == rimeOnce && rimeOnce == 1,
								"a body in two splashes of one throw was struck twice");
					} finally {
						target.discard();
						twice.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Three husks in a knot four blocks out: one beat gives each a little damage and a Rime level; a tap inside ten ticks lays nothing more. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void flurrySplashRimesTheKnot(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		List<Husk> knot = List.of(husk(helper, feet(helper, 9.6D, 9.5D), 300.0D), husk(helper, feet(helper, 10.5D, 9.5D), 300.0D),
				husk(helper, feet(helper, 11.4D, 9.5D), 300.0D));
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "the beat was not taken"))
				.thenWaitUntil(() -> helper.assertTrue(flurries(helper, player).isEmpty(), "the flurry is still in the air"))
				.thenExecute(() -> {
					for (Husk husk : knot) {
						helper.assertTrue(landed(player, husk, "cruor_javelin", 300.0F - husk.getHealth(), RimeStringRules.SPLASH_DAMAGE) && rime(husk) == 1,
								"a husk in the knot took " + (300.0F - husk.getHealth()) + " and Rime " + rime(husk) + ", not 1.0 x mastery and Rime 1");
						helper.assertTrue(rimeFor(husk) == RimeStringRules.RIME_TICKS, "the splash's Rime runs " + rimeFor(husk) + " ticks");
					}
					helper.assertTrue(MovesetDispatcher.light(player) && CruorJavelinLight.lastBeat(player) == 1,
							"a tap inside ten ticks was not dropped");
				})
				.thenIdle(6)
				.thenExecute(() -> {
					try {
						for (Husk husk : knot) helper.assertTrue(rime(husk) == 1, "a dropped tap laid Rime: " + rime(husk));
					} finally {
						knot.forEach(Husk::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** With no body in line it bursts at its range: a husk a block beside the line 5.5 out takes Rime; one nine out ahead takes nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void flurryBurstsAtItsRange(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		Husk beside = husk(helper, feet(helper, 11.6D, 8.0D), 300.0D);
		Husk far = husk(helper, feet(helper, 10.8D, 4.5D), 300.0D);
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "the beat was not taken"))
				.thenWaitUntil(() -> helper.assertTrue(flurries(helper, player).isEmpty(), "the flurry is still in the air"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(rime(beside) == 1, "the husk beside the burst took Rime " + rime(beside));
						helper.assertTrue(rime(far) == 0 && far.getHealth() == 300.0F, "a husk nine blocks out was reached");
					} finally {
						beside.discard();
						far.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Two husks in line at two and five blocks: the flurry bursts at the first, and the second, three blocks off, is untouched. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void flurryBurstsOnTheFirstBody(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "cruor_javelin");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 13.5D);
		lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
		Husk near = husk(helper, feet(helper, 10.8D, 11.5D), 300.0D);
		Husk behind = husk(helper, feet(helper, 10.8D, 8.5D), 300.0D);
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "the beat was not taken"))
				.thenWaitUntil(() -> helper.assertTrue(flurries(helper, player).isEmpty(), "the flurry is still in the air"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(rime(near) == 1 && near.getHealth() < 300.0F, "the first body was not struck");
						helper.assertTrue(rime(behind) == 0 && behind.getHealth() == 300.0F, "the flurry flew on through its first body");
					} finally {
						near.discard();
						behind.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/**
	 * A burst over a pond freezes the surface water within a block of it (at most nine cells) and the ice melts back; in
	 * adventure mode nothing freezes and a husk at the edge still takes Rime.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void flurryFreezesThePondEdge(GameTestHelper helper) {
		raised(helper);
		// Two ponds, one a lane: water over the lower stone, a stone footing for the husk at each edge.
		for (int lane = 0; lane < 2; lane++) {
			int dx = lane * 14;
			fill(helper, 8 + dx, 12 + dx, 1, 1, 4, 9, Blocks.WATER);
			fill(helper, 12 + dx, 12 + dx, 1, 1, 7, 7, Blocks.STONE);
		}
		CapturedPlayer free = CapturedPlayer.create(helper);
		CapturedPlayer guarded = CapturedPlayer.create(helper);
		List<Husk> edges = new ArrayList<>();
		List<CapturedPlayer> casters = List.of(free, guarded);
		for (int lane = 0; lane < 2; lane++) {
			ServerPlayer player = casters.get(lane).player;
			int dx = lane * 14;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			learn(player, "cruor_javelin");
			holdStaff(player);
			if (lane == 1) player.setGameMode(GameType.ADVENTURE);
			Vec3 stand = onRaised(helper, 10.5D + dx, 12.5D);
			aim(player, stand, onRaised(helper, 10.5D + dx, 6.5D).subtract(0.0D, 0.1D, 0.0D));
			edges.add(husk(helper, onRaised(helper, 12.5D + dx, 7.5D), 300.0D));
		}
		int[] frozen = new int[2];
		helper.startSequence()
				.thenExecute(() -> {
					for (CapturedPlayer caster : casters) helper.assertTrue(MovesetDispatcher.light(caster.player), "the beat was not taken");
				})
				.thenWaitUntil(() -> helper.assertTrue(flurries(helper, free.player).isEmpty() && flurries(helper, guarded.player).isEmpty(),
						"the flurries are still in the air"))
				.thenExecute(() -> {
					for (int lane = 0; lane < 2; lane++) {
						int dx = lane * 14;
						for (int x = 8 + dx; x <= 12 + dx; x++) {
							for (int z = 4; z <= 9; z++) if (cruor(helper, x, 1, z)) frozen[lane]++;
						}
						helper.assertTrue(rime(edges.get(lane)) == 1, "the husk at the pond's edge took Rime " + rime(edges.get(lane)));
					}
					helper.assertTrue(frozen[0] > 0 && frozen[0] <= RimeStringRules.FREEZE_CAP, "the burst froze " + frozen[0] + " cells");
					helper.assertTrue(frozen[1] == 0, "the burst froze protected water: " + frozen[1]);
				})
				// The flurry burst inside its 4-tick life before the count: 50 ticks on, the ice still stands.
				.thenIdle(RimeStringRules.FREEZE_TICKS - RimeStringRules.FLURRY_LIFE_TICKS - 6)
				.thenExecute(() -> {
					int standing = 0;
					for (int x = 8; x <= 12; x++) {
						for (int z = 4; z <= 9; z++) if (cruor(helper, x, 1, z)) standing++;
					}
					helper.assertTrue(standing == frozen[0], "the pond's ice melted before its 60 ticks: " + standing + " of " + frozen[0]);
				})
				.thenIdle(RimeStringRules.FLURRY_LIFE_TICKS + 10)
				.thenExecute(() -> {
					for (int x = 8; x <= 12; x++) {
						for (int z = 4; z <= 9; z++) helper.assertTrue(!cruor(helper, x, 1, z), "the pond's ice has not melted");
					}
				})
				.thenExecute(() -> {
					for (int x = 8; x <= 12; x++) {
						for (int z = 4; z <= 9; z++) helper.assertTrue(!cruor(helper, x, 1, z), "the pond's ice outlived its 60 ticks");
					}
					helper.assertTrue(helper.getLevel().getBlockState(at(helper, 10, 1, 6)).is(Blocks.WATER), "the ice did not melt back to water");
					edges.forEach(Husk::discard);
					free.close();
					guarded.close();
				})
				.thenSucceed();
	}

	// ── HEAVY: the drawn javelin ──

	/** Two husks in line, the first Set: a stage-two javelin strikes both and sticks in neither; with the first at Rime 2 it breaks on the first. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void javelinPiercesASetBody(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "cruor_javelin", "cruor_javelin");
		holdStaff(player);
		List<Husk> firsts = new ArrayList<>();
		List<Husk> seconds = new ArrayList<>();
		List<CruorJavelinEntity> javelins = new ArrayList<>();
		for (int lane = 0; lane < 2; lane++) {
			double x = lane == 0 ? 4.5D : 16.5D;
			Vec3 stand = feet(helper, x, 13.5D);
			lookAlong(player, stand, new Vec3(0.0D, 0.0D, -1.0D));
			Vec3 hand = StrandCue.hand(player.getEyePosition(), player.getLookAngle(), player.getYRot(), false);
			// Both husks stand on the javelin's own line, three and six blocks out.
			Husk first = husk(helper, new Vec3(hand.x, stand.y, stand.z - 3.0D), 300.0D);
			Husk second = husk(helper, new Vec3(hand.x, stand.y, stand.z - 6.0D), 300.0D);
			SchoolStates.apply(player, first, SchoolState.RIME, 400, lane == 0 ? 3 : 2);
			firsts.add(first);
			seconds.add(second);
			javelins.add(CruorJavelinEntity.thrown(helper.getLevel(), player, hand.add(0.0D, 0.25D, 0.0D), 2, 50.0D));
		}
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(javelins.stream().noneMatch(CruorJavelinEntity::isAlive), "a javelin is still flying"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(firsts.get(0).getHealth() < 300.0F && seconds.get(0).getHealth() < 300.0F,
								"the javelin did not strike both husks through a Set body");
						helper.assertTrue(Math.abs(firsts.get(0).getHealth() - seconds.get(0).getHealth()) < 0.01F,
								"the javelin did not deal its full damage to the body past the Set one: "
										+ (300.0F - firsts.get(0).getHealth()) + " then " + (300.0F - seconds.get(0).getHealth()));
						helper.assertTrue(rime(seconds.get(0)) == 2, "the javelin past the Set body laid Rime " + rime(seconds.get(0)) + ", not its stage's 2");
						helper.assertTrue(javelins.get(0).pierced().contains(firsts.get(0).getId()), "the javelin broke on the Set body");
						helper.assertTrue(firsts.get(1).getHealth() < 300.0F && seconds.get(1).getHealth() == 300.0F,
								"a javelin went through a body that was not Set");
					} finally {
						firsts.forEach(Husk::discard);
						seconds.forEach(Husk::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── MOVE: the Glacial Course ──

	/** The course unknown, the press is the plain rush; known, it is the slide, charged to Glacial Course. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseWakesOnlyWhenKnown(GameTestHelper helper) {
		raised(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp", "blood_rush");
			holdStaff(player);
			Vec3 feet = onRaised(helper, 4.5D, LANE_Z);
			lookAlong(player, feet, EAST);
			player.setOnGround(true);
			helper.assertTrue(Moveset.move(player).isEmpty(), "an unknown course answers the movement key");
			MoveService.press(player, EAST);
			helper.assertTrue(!GlacialCourseMove.running(player) && !MoveService.rushReady(player), "the press was not the plain rush");

			learn(player, "glacial_course");
			aim(player, feet, feet.add(EAST.scale(30.0D)).add(0.0D, player.getEyeHeight(), 0.0D));
			player.setDeltaMovement(Vec3.ZERO);
			player.setOnGround(true);
			double price = pulsePrice(player, "glacial_course", GlacialCourseRules.PRESS_ML, GlacialCourseRules.GLIDE_TICKS);
			double before = blood(player);
			MoveService.press(player, EAST);
			helper.assertTrue(GlacialCourseMove.running(player), "a known course did not take the press");
			double spent = before - blood(player);
			helper.assertTrue(Math.abs(spent - price) < 0.01D, "the slide cost " + spent + " mL, not " + price);
			helper.assertTrue(Math.abs(player.getDeltaMovement().horizontalDistance() - GlacialCourseRules.IMPULSE) < 1.0E-6D,
					"the slide set off at " + player.getDeltaMovement().horizontalDistance() + ", not " + GlacialCourseRules.IMPULSE);
			helper.assertTrue(GlacialCourseMove.cooling(player) == 20, "the press started " + GlacialCourseMove.cooling(player)
					+ " ticks of cooldown, not 20");
			stopCourse(player);
		}
		helper.succeed();
	}

	/**
	 * A press the client guessed: tempered, the guess stands and the server sends no motion; dry, the slide is slower,
	 * the client's guess is stopped (its cooldown mirror restamped) and the server carries the slide, sending its motion
	 * each tick, so dry lands softer in the slide as well as the kick.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseDryPressSlidesSlower(GameTestHelper helper) {
		raised(helper);
		try (CapturedPlayer full = CapturedPlayer.create(helper); CapturedPlayer dry = CapturedPlayer.create(helper)) {
			ServerPlayer tempered = full.player;
			courser(helper, tempered, 4.5D);
			tempered.hurtMarked = false;
			MoveService.press(tempered, EAST, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(GlacialCourseMove.running(tempered), "a tempered guessed press did not slide");
			helper.assertTrue(full.sent(MovePressDeclinedPacket.class).isEmpty(), "a tempered guessed press stopped the client's guess");
			double speed = tempered.getDeltaMovement().horizontalDistance();
			helper.assertTrue(Math.abs(speed - GlacialCourseRules.IMPULSE) < 1.0E-6D, "a tempered slide set off at " + speed);
			helper.assertTrue(!tempered.hurtMarked, "a tempered guessed press sent its motion");
			step(tempered);
			helper.assertTrue(!tempered.hurtMarked, "a tempered guessed slide sent its motion");
			stopCourse(tempered);

			ServerPlayer parched = dry.player;
			courser(helper, parched, 4.5D);
			Vec3 lane = onRaised(helper, 4.5D, 5.5D);
			lookAlong(parched, lane, EAST);
			parched.setDeltaMovement(Vec3.ZERO);
			parched.setOnGround(true);
			var temper = HemoCapabilityAccess.getBloodTemper(parched);
			for (EnumBloodTemper school : EnumBloodTemper.values()) temper.set(school, 0.0F, TemperRules.MAX_CAP);
			parched.hurtMarked = false;
			MoveService.press(parched, EAST, MoveStrike.Prediction.SCHOOL);
			helper.assertTrue(GlacialCourseMove.running(parched), "a dry press was refused: Temper never refuses");
			double drySpeed = parched.getDeltaMovement().horizontalDistance();
			helper.assertTrue(drySpeed < GlacialCourseRules.IMPULSE - 1.0E-3D && drySpeed > 0.0D, "a dry slide set off at " + drySpeed);
			List<MovePressDeclinedPacket> stopped = dry.sent(MovePressDeclinedPacket.class);
			helper.assertTrue(stopped.size() == 1, "the dry press stopped the client's guess " + stopped.size() + " times, not once");
			helper.assertTrue(stopped.get(0).readyInTicks() > 0, "the stopped guess carried no cooldown");
			helper.assertTrue(parched.hurtMarked, "the dry press did not send its motion");
			parched.hurtMarked = false;
			step(parched);
			helper.assertTrue(parched.hurtMarked, "the server did not carry the dry slide");
			helper.assertTrue(parched.getDeltaMovement().horizontalDistance() <= drySpeed + 1.0E-6D, "the dry slide sped up");
			stopCourse(parched);
		}
		helper.succeed();
	}

	/** A slide across a six-wide pond freezes the water under its path, and the ice melts back to water. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void courseFreezesAPondAndItMelts(GameTestHelper helper) {
		raised(helper);
		fill(helper, 8, 13, 1, 1, 9, 14, Blocks.WATER);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		courser(helper, player, 4.5D);
		int[] path = new int[1];
		helper.startSequence()
				.thenExecute(() -> {
					MoveService.press(player, EAST);
					helper.assertTrue(GlacialCourseMove.running(player), "the press did not slide");
					for (int i = 0; i <= GlacialCourseRules.GLIDE_TICKS; i++) step(player);
					for (int x = 8; x <= 13; x++) if (cruor(helper, x, 1, 11)) path[0]++;
					helper.assertTrue(path[0] >= 5, "the slide froze " + path[0] + " of the six cells under its path");
					helper.assertTrue(!cruor(helper, 10, 1, 9) && !cruor(helper, 10, 1, 14), "the slide froze water off its path");
				})
				.thenIdle(GlacialCourseRules.ICE_TICKS - 5)
				.thenExecute(() -> {
					int standing = 0;
					for (int x = 8; x <= 13; x++) if (cruor(helper, x, 1, 11)) standing++;
					helper.assertTrue(standing == path[0], "the path's ice melted before its 60 ticks: " + standing + " of " + path[0]);
				})
				.thenIdle(10)
				.thenExecute(() -> {
					for (int x = 8; x <= 13; x++) helper.assertTrue(!cruor(helper, x, 1, 11), "the path's ice outlived its 60 ticks");
				})
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getBlockState(at(helper, 10, 1, 11)).is(Blocks.WATER), "the ice did not melt to water");
					stopCourse(player);
					captured.close();
				})
				.thenSucceed();
	}

	/** Held over a five-block gap with nothing to grab, the slide paves it, each pulse paid; with too little blood the hold ends and nothing is laid. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void courseHoldPavesAGapAndStopsDry(GameTestHelper helper) {
		raised(helper);
		fill(helper, 12, 16, 0, 1, 9, 13, Blocks.AIR);
		fill(helper, 12, 16, 0, 1, 3, 7, Blocks.AIR);
		try (CapturedPlayer paving = CapturedPlayer.create(helper); CapturedPlayer dry = CapturedPlayer.create(helper)) {
			ServerPlayer player = paving.player;
			courser(helper, player, 4.5D);
			MoveService.press(player, EAST);
			for (int i = 0; i < 5; i++) step(player);
			double before = blood(player);
			MoveService.latch(player);
			helper.assertTrue(GlacialCourseMove.paving(player) && MoveService.schoolHolding(player), "the held key did not pave");
			double pulse = pulsePrice(player, "glacial_course", GlacialCourseRules.PULSE_ML, GlacialCourseRules.PULSE_CADENCE);
			double paid = before - blood(player);
			int pulses = paid > 0.0D ? 1 : 0;
			helper.assertTrue(paid == 0.0D || Math.abs(paid - pulse) < 0.01D, "the hold's first pulse cost " + paid + ", not " + pulse);
			for (int i = 0; i < 40 && player.getX() < at(helper, 18, 0, 0).getX(); i++) {
				double was = blood(player);
				step(player);
				double spent = was - blood(player);
				helper.assertTrue(spent == 0.0D || Math.abs(spent - pulse) < 0.01D, "a paving tick cost " + spent + ", not a 6 mL pulse or nothing");
				if (spent > 0.0D) pulses++;
			}
			int paved = 0;
			for (int x = 12; x <= 16; x++) if (cruor(helper, x, 1, 11)) paved++;
			helper.assertTrue(paved >= 4, "the hold paved " + paved + " of the five gap cells");
			helper.assertTrue(pulses >= 2, "the paving hold paid " + pulses + " pulses");
			stopCourse(player);

			ServerPlayer parched = dry.player;
			courser(helper, parched, 4.5D);
			Vec3 lane = onRaised(helper, 4.5D, 5.5D);
			lookAlong(parched, lane, EAST);
			parched.setOnGround(true);
			MoveService.press(parched, EAST);
			for (int i = 0; i < 5; i++) step(parched);
			HemoCapabilityAccess.getBloodVolume(parched).setBloodVolume(1.0D);
			MoveService.latch(parched);
			helper.assertTrue(!GlacialCourseMove.paving(parched) && !GlacialCourseMove.running(parched), "an unpaid hold still paves");
			for (int i = 0; i < 20; i++) step(parched);
			for (int x = 12; x <= 16; x++) helper.assertTrue(!cruor(helper, x, 1, 5), "a dry course laid ice over the gap");
			stopCourse(parched);
		}
		helper.succeed();
	}

	/** At full glide speed over a gap, the cell under where the feet will be next is laid before they get there. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void courseCrossesAGapAtFullSpeed(GameTestHelper helper) {
		raised(helper);
		fill(helper, 10, 14, 0, 1, 9, 13, Blocks.AIR);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D);
			MoveService.press(player, EAST);
			for (int i = 0; i < 3; i++) step(player);
			MoveService.latch(player);
			helper.assertTrue(GlacialCourseMove.paving(player), "the held key did not pave");
			int checked = 0;
			for (int i = 0; i < 30; i++) {
				MoveService.tick(player);
				Vec3 next = player.position().add(player.getDeltaMovement());
				BlockPos under = BlockPos.containing(next.x, next.y - 1.0E-3D, next.z);
				BlockPos min = at(helper, 10, 1, 11), max = at(helper, 14, 1, 11);
				if (under.getY() == min.getY() && under.getZ() == min.getZ() && under.getX() >= min.getX() && under.getX() <= max.getX()) {
					checked++;
					helper.assertTrue(helper.getLevel().getBlockState(under).is(BlockInit.frozen_cruor.get()),
							"the feet reached " + under + " before its ice was laid");
				}
				player.move(MoverType.SELF, player.getDeltaMovement());
			}
			helper.assertTrue(checked >= 3, "the slide crossed only " + checked + " gap cells");
			stopCourse(player);
		}
		helper.succeed();
	}

	/** Paving over ice the course did not lay (a rampart top) costs no blood and still burns Temper. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseHoldRidesForeignIceFree(GameTestHelper helper) {
		raised(helper);
		fill(helper, 2, 28, 1, 1, 9, 13, BlockInit.frozen_cruor.get());
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D);
			double pressPrice = pulsePrice(player, "glacial_course", GlacialCourseRules.PRESS_ON_ICE_ML, GlacialCourseRules.GLIDE_TICKS);
			double before = blood(player);
			MoveService.press(player, EAST);
			helper.assertTrue(Math.abs(before - blood(player) - pressPrice) < 0.01D, "a press on Frozen Cruor did not cost the icy price");
			for (int i = 0; i < 5; i++) step(player);
			double held = blood(player);
			float temper = HemoCapabilityAccess.getBloodTemper(player).get(EnumBloodTemper.CONGEATIO);
			MoveService.latch(player);
			for (int i = 0; i < 12; i++) step(player);
			helper.assertTrue(GlacialCourseMove.paving(player), "the hold on foreign ice let go");
			helper.assertTrue(blood(player) == held, "riding foreign ice cost " + (held - blood(player)) + " mL");
			helper.assertTrue(HemoCapabilityAccess.getBloodTemper(player).get(EnumBloodTemper.CONGEATIO) < temper,
					"a free pulse burned no Temper");
			stopCourse(player);
		}
		helper.succeed();
	}

	/** A husk at Rime 3 is a springboard: it takes the blow and drops to Rime 2, and the key is ready again; the same husk at once is no springboard. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseKicksOffASetBody(GameTestHelper helper) {
		raised(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D);
			Husk husk = husk(helper, onRaised(helper, 9.5D, LANE_Z), 300.0D);
			try {
				SchoolStates.apply(player, husk, SchoolState.RIME, 400, 3);
				helper.assertTrue(rime(husk) == 3, "the husk is not Set");
				MoveService.press(player, EAST);
				helper.assertTrue(GlacialCourseMove.cooling(player) > 0, "the press started no cooldown");
				for (int i = 0; i < 8; i++) step(player);
				float taken = 300.0F - husk.getHealth();
				helper.assertTrue(landed(player, husk, "glacial_course", taken, GlacialCourseRules.KICK_DAMAGE), "the kick-off dealt " + taken + ", not 2 x mastery");
				helper.assertTrue(Math.abs(husk.getDeltaMovement().x - GlacialCourseRules.KICK_PUSH) < 0.05D,
						"the kick-off did not push the husk 0.8 along the slide: " + husk.getDeltaMovement());
				helper.assertTrue(rime(husk) == 2, "the kick-off left the husk at Rime " + rime(husk));
				helper.assertTrue(GlacialCourseMove.cooling(player) == 0, "the kick-off did not reset the cooldown");
				stopCourse(player);

				float health = husk.getHealth();
				player.setOnGround(true);
				player.setDeltaMovement(Vec3.ZERO);
				lookAlong(player, player.position(), EAST.reverse());
				MoveService.press(player, EAST.reverse());
				helper.assertTrue(GlacialCourseMove.running(player), "the reset key did not slide again");
				for (int i = 0; i < 8; i++) step(player);
				helper.assertTrue(husk.getHealth() == health, "a husk no longer Set was kicked off again");
				stopCourse(player);
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** Venous Cling known: a slide into a wall, then the held key, roots the cling. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseIntoAWallStillClings(GameTestHelper helper) {
		raised(helper);
		fill(helper, 8, 9, 2, 7, 6, 16, Blocks.STONE);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D, "venous_cling");
			MoveService.press(player, EAST);
			for (int i = 0; i < MovesetTuning.get().latchDelayTicks(); i++) step(player);
			MoveService.latch(player);
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "a slide into a wall did not cling: " + captured.said());
			helper.assertTrue(!GlacialCourseMove.paving(player), "the course paved against a wall");
			ClingService.release(player, null);
			stopCourse(player);
		}
		helper.succeed();
	}

	/** Gliding, touching nothing, with the crosshair on a face in reach: the held key throws the tendon and paves nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseTowardALedgeThrowsTheTendon(GameTestHelper helper) {
		raised(helper);
		fill(helper, 20, 21, 2, 10, 4, 18, Blocks.STONE);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D, "tendon_line");
			MoveService.press(player, EAST);
			for (int i = 0; i < MovesetTuning.get().latchDelayTicks(); i++) step(player);
			// The crosshair on the far wall's face, high above the feet: a face for the line, nothing touched.
			Vec3 lane = onRaised(helper, 0.0D, LANE_Z);
			aim(player, player.position(), new Vec3(at(helper, 20, 0, 0).getX(), lane.y + 3.0D, lane.z));
			MoveService.latch(player);
			helper.assertTrue(TendonLineSculpting.rooted(player), "the held key did not throw the tendon: " + captured.said());
			helper.assertTrue(!GlacialCourseMove.paving(player) && GlacialCourseMove.laid(player).isEmpty(), "the course paved instead");
			MoveService.release(player);
			stopCourse(player);
		}
		helper.succeed();
	}

	/** The hold taken over a gap, the slide meets a wall: the course yields and the cling roots that tick. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void pavingIntoAWallClings(GameTestHelper helper) {
		raised(helper);
		fill(helper, 10, 12, 0, 1, 9, 13, Blocks.AIR);
		fill(helper, 16, 17, 2, 7, 6, 16, Blocks.STONE);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D, "venous_cling");
			// Looking up along the lane: nothing in the crosshair for a line, and Tendon Line is not known anyway.
			Vec3 feet = onRaised(helper, 4.5D, LANE_Z);
			aim(player, feet, feet.add(40.0D, 60.0D, 0.0D));
			MoveService.press(player, EAST);
			for (int i = 0; i < 3; i++) step(player);
			MoveService.latch(player);
			helper.assertTrue(GlacialCourseMove.paving(player), "the hold over the gap was not taken");
			boolean clung = false;
			for (int i = 0; i < 40 && !clung; i++) {
				step(player);
				clung = HemoCapabilityAccess.getCling(player).isClinging();
			}
			helper.assertTrue(clung, "a paving slide into a wall did not cling: " + captured.said());
			helper.assertTrue(!MoveService.schoolHolding(player), "the course kept the key after yielding");
			ClingService.release(player, null);
			stopCourse(player);
		}
		helper.succeed();
	}

	/** In adventure mode the slide lays nothing on the pond, says so once, and runs on. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void courseRefusedOnProtectedGround(GameTestHelper helper) {
		raised(helper);
		fill(helper, 8, 13, 1, 1, 9, 14, Blocks.WATER);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			courser(helper, player, 4.5D);
			player.setGameMode(GameType.ADVENTURE);
			MoveService.press(player, EAST);
			helper.assertTrue(GlacialCourseMove.running(player), "the slide did not run on protected ground");
			for (int i = 0; i <= GlacialCourseRules.GLIDE_TICKS; i++) step(player);
			for (int x = 8; x <= 13; x++) helper.assertTrue(!cruor(helper, x, 1, 11), "the slide froze protected water");
			long lines = count(captured, "glacial_course.refused", "The ice will not take here");
			helper.assertTrue(lines == 1, "the refusal was said " + lines + " times: " + captured.said());
			stopCourse(player);
		}
		helper.succeed();
	}

	// ── GUARD: the swept ice wall ──

	/** A husk a block from a raised column takes a Rime level; the caster takes none. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rampartGuardRimesBesideTheWall(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			learn(player, "glacial_rampart");
			Husk husk = husk(helper, feet(helper, 11.9D, 9.5D), 300.0D);
			try {
				Vec3 stand = feet(helper, 10.5D, 12.5D);
				aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
				double price = pulsePrice(player, "glacial_rampart", 12.0D, 5);
				raiseGuard(player);
				useTick(player);
				helper.assertTrue("glacial_rampart".equals(sessionOf(player)), "the guard did not raise the wall: " + sessionOf(player));
				helper.assertTrue(Math.abs(4_000.0D - blood(player) - price) < 0.01D,
						"the wall's first column cost " + (4_000.0D - blood(player)) + ", not a 12 mL pulse");
				helper.assertTrue(cruor(helper, 10, 1, 9), "no column was raised");
				helper.assertTrue(rime(husk) == 1, "the husk beside the wall took Rime " + rime(husk));
				helper.assertTrue(SchoolStates.levels(player, SchoolState.RIME) == 0, "the wall chilled its own caster");
				release(player);
				player.setShiftKeyDown(false);
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	// ── HEAVY: the Glacial Grasp family's gestures ──

	/**
	 * Pressed and let go at once: with Cryogenic Pulse not unlocked nothing happens and nothing is paid; unlocked, the
	 * pulse bursts round the caster at its own R-cast price, and the hand pays no pulse of its own. Aimed at a husk the same.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void graspQuickReleaseCastsPulseWhenUnlocked(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 9.5D), 300.0D);
		BloodManipulation pulse = ManipulationInit.cryogenic_pulse.get();
		// Each tap opens the hand on its first pulse, free inside the quick window, which does not wait out the cadence
		// since the player's last pulse (VerbSculpting.opensAtOnce): a tap two ticks after the last one still bursts.
		int apart = 2;
		helper.assertTrue(apart < VerbSculpting.DEFAULT_CADENCE, "the taps are not inside one cadence");
		helper.startSequence()
				.thenExecute(() -> {
					aim(player, stand, stand.add(0.0D, 30.0D, -1.0D));
					double before = blood(player);
					pressStaff(player);
					useTick(player);
					release(player);
					helper.assertTrue(blood(player) == before, "a quick release with the pulse locked cost blood");
					helper.assertTrue(pulse.getRemainingCooldownTicks(player) == 0L && rime(husk) == 0, "a locked pulse burst");
				})
				.thenIdle(apart)
				.thenExecute(() -> {
					learn(player, "cryogenic_pulse");
					double price = castPrice(player, "cryogenic_pulse");
					double before = blood(player);
					pressStaff(player);
					useTick(player);
					release(player);
					double spent = before - blood(player);
					helper.assertTrue(Math.abs(spent - price) < 0.01D, "the quick release cost " + spent + " mL, not the pulse's " + price);
					helper.assertTrue(pulse.getRemainingCooldownTicks(player) == cooldownOf(player, pulse) && pulse.getCooldownTicks() == 30,
							"the pulse started " + pulse.getRemainingCooldownTicks(player) + " ticks of cooldown, not its 30");
					helper.assertTrue(rime(husk) == 1 && landed(player, husk, "cryogenic_pulse", 300.0F - husk.getHealth(), 3.0D),
							"the pulse did not strike the husk for 3 x mastery and Rime 1: " + (300.0F - husk.getHealth()));
					helper.assertTrue(rimeFor(husk) == 60L, "the pulse's Rime runs " + rimeFor(husk) + " ticks, not 60");
				})
				.thenWaitUntil(() -> helper.assertTrue(pulse.getRemainingCooldownTicks(player) == 0L, "the pulse is still cooling"))
				.thenExecute(() -> {
					try {
						aim(player, stand, husk.getBoundingBox().getCenter());
						double price = castPrice(player, "cryogenic_pulse");
						double before = blood(player);
						pressStaff(player);
						useTick(player);
						release(player);
						double spent = before - blood(player);
						helper.assertTrue(Math.abs(spent - price) < 0.01D, "aimed at a husk the quick release cost " + spent + ", not " + price);
						helper.assertTrue(GlacialGraspSculpting.gripped(player) == null, "the hand outlived a quick release");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/**
	 * Held to full grip and let go with no squeeze: with the Sentence unlocked the husk stays caged and at Rime 3 after the
	 * hand opens; locked, the hand just opens.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 260)
	public static void graspFullHoldPassesSentence(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer unlocked = CapturedPlayer.create(helper);
		CapturedPlayer locked = CapturedPlayer.create(helper);
		List<CapturedPlayer> casters = List.of(unlocked, locked);
		List<Husk> husks = new ArrayList<>();
		List<Vec3> stands = List.of(feet(helper, 4.5D, 12.5D), feet(helper, 15.5D, 12.5D));
		for (int i = 0; i < 2; i++) {
			ServerPlayer player = casters.get(i).player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
			if (i == 0) learn(player, "rimebound_sentence");
			husks.add(husk(helper, stands.get(i).subtract(0.0D, 0.0D, 3.0D), 300.0D));
		}
		int released = GlacialGraspRules.FORM_TICKS + GlacialGraspRules.FULL_GRIP_TICKS + 2;
		int[] tick = {0};
		// Read on the release tick: the Sentence's own cooldown runs out before the cage is looked at.
		long[] sentenceCooldown = {0L, 0L};
		double[] sentenceCost = {0.0D, 0.0D};
		float[] sentenceBlow = {0.0F};
		double[] expectedCost = {0.0D};
		helper.onEachTick(() -> {
			int t = tick[0]++;
			if (t > released) return;
			for (int i = 0; i < 2; i++) {
				ServerPlayer player = casters.get(i).player;
				if (t < released) {
					aim(player, stands.get(i), husks.get(i).getBoundingBox().getCenter());
					heavy(player);
				} else {
					if (i == 0) expectedCost[0] = castPrice(player, "rimebound_sentence");
					double before = blood(player);
					float health = husks.get(i).getHealth();
					release(player);
					sentenceCost[i] = before - blood(player);
					if (i == 0) sentenceBlow[0] = health - husks.get(i).getHealth();
					sentenceCooldown[i] = ManipulationInit.rimebound_sentence.get().getRemainingCooldownTicks(player);
				}
			}
		});
		helper.runAtTickTime(released + 2 + 125, () -> {
			Husk caged = husks.get(0);
			BlockPos base = caged.blockPosition();
			helper.assertTrue(!helper.getLevel().getBlockState(base.north()).is(BlockInit.frozen_cruor.get())
					&& !helper.getLevel().getBlockState(base.east()).is(BlockInit.frozen_cruor.get()), "the cage outlived its 120 ticks");
			husks.forEach(Husk::discard);
			helper.succeed();
		});
		helper.runAtTickTime(released + 100, () -> {
			try {
				Husk caged = husks.get(0);
				BlockPos base = caged.blockPosition();
				BloodManipulation sentence = ManipulationInit.rimebound_sentence.get();
				helper.assertTrue(sentence.getCooldownTicks() == 120 && sentenceCooldown[0] == cooldownOf(unlocked.player, sentence),
						"the Sentence was not passed on with its own 120-tick cooldown as mastery shortens it: " + sentenceCooldown[0]);
				helper.assertTrue(Math.abs(sentenceCost[0] - expectedCost[0]) < 0.01D,
						"the Sentence cost " + sentenceCost[0] + ", not its own " + expectedCost[0]);
				helper.assertTrue(landed(unlocked.player, caged, "rimebound_sentence", sentenceBlow[0], 8.0D), "the Sentence dealt " + sentenceBlow[0] + ", not 8 x mastery");
				helper.assertTrue(rimeFor(caged) > 0L && rimeFor(caged) <= 120L - 100L + 2L,
						"the Sentence's Rime does not run 120 ticks from the release: " + rimeFor(caged));
				helper.assertTrue(rime(caged) == 3, "the sentenced husk is at Rime " + rime(caged) + ", not Set");
				helper.assertTrue(helper.getLevel().getBlockState(base.north()).is(BlockInit.frozen_cruor.get())
						|| helper.getLevel().getBlockState(base.east()).is(BlockInit.frozen_cruor.get()), "the husk is not caged");
				helper.assertTrue(GlacialGraspSculpting.gripped(unlocked.player) == null, "the hand did not open");
				Husk open = husks.get(1);
				helper.assertTrue(sentenceCooldown[1] == 0L && sentenceCost[1] == 0.0D, "a locked Sentence was cast");
				helper.assertTrue(!helper.getLevel().getBlockState(open.blockPosition().north()).is(BlockInit.frozen_cruor.get()),
						"a locked Sentence caged its husk");
			} finally {
				unlocked.close();
				locked.close();
			}
		});
	}

	/** In adventure mode the Sentence lands its blow and no cage block is placed. */
	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void sentenceCageRefusedOnProtectedGround(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "rimebound_sentence");
		player.setGameMode(GameType.ADVENTURE);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, stand.subtract(0.0D, 0.0D, 3.0D), 300.0D);
		int released = GlacialGraspRules.FORM_TICKS + GlacialGraspRules.FULL_GRIP_TICKS + 2;
		float[] before = new float[1];
		int[] tick = {0};
		helper.onEachTick(() -> {
			int t = tick[0]++;
			if (t > released) return;
			if (t < released) {
				aim(player, stand, husk.getBoundingBox().getCenter());
				heavy(player);
			} else {
				before[0] = husk.getHealth();
				release(player);
			}
		});
		helper.runAtTickTime(released + 2, () -> {
			try {
				helper.assertTrue(husk.getHealth() < before[0], "the Sentence's blow did not land");
				BlockPos base = husk.blockPosition();
				for (BlockPos cell : List.of(base.north(), base.south(), base.east(), base.west(), base.above(2))) {
					helper.assertTrue(!helper.getLevel().getBlockState(cell).is(BlockInit.frozen_cruor.get()),
							"a cage block stands on protected ground at " + cell);
				}
			} finally {
				husk.discard();
				captured.close();
			}
			helper.succeed();
		});
	}

	/** On a husk at Rime 3 the hand holds from its first pulse, and the Sentence answers sixty held ticks later. */
	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void graspFormsAtOnceOnASetBody(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp");
		learn(player, "rimebound_sentence");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, stand.subtract(0.0D, 0.0D, 3.0D), 300.0D);
		SchoolStates.apply(player, husk, SchoolState.RIME, 400, 3);
		int released = GlacialGraspRules.FULL_GRIP_TICKS;
		boolean[] formed = {false};
		int[] tick = {0};
		helper.onEachTick(() -> {
			int t = tick[0]++;
			if (t > released) return;
			if (t < released) {
				aim(player, stand, husk.getBoundingBox().getCenter());
				heavy(player);
				if (t == 0) formed[0] = GlacialGraspRules.holds(GlacialGraspSculpting.held(player));
			} else {
				release(player);
			}
		});
		helper.runAtTickTime(released + 2, () -> {
			try {
				helper.assertTrue(formed[0], "the hand did not form at once on a Set husk");
				helper.assertTrue(ManipulationInit.rimebound_sentence.get().getRemainingCooldownTicks(player) > 0L,
						"the Sentence did not answer sixty held ticks after the instant hand");
			} finally {
				husk.discard();
				captured.close();
			}
			helper.succeed();
		});
	}

	// ── The spender: Crystalline Bloom ──

	/** Husks at Rime 3, 1 and 0: the first two are struck by their levels and cleared, the third is untouched. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bloomSpendsRimeAndSparesTheUnrimed(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "osseous_bloom");
			Vec3 stand = feet(helper, 10.5D, 10.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -5.0D));
			Husk three = husk(helper, feet(helper, 7.5D, 10.5D), 40.0D);
			Husk one = husk(helper, feet(helper, 13.5D, 10.5D), 40.0D);
			Husk none = husk(helper, feet(helper, 10.5D, 7.5D), 40.0D);
			try {
				SchoolStates.apply(player, three, SchoolState.RIME, 400, 3);
				SchoolStates.apply(player, one, SchoolState.RIME, 400, 1);
				BloodManipulation bloom = ManipulationInit.osseous_bloom.get();
				helper.assertTrue(bloom.tryPerformAction(player, helper.getLevel(), ItemStack.EMPTY, player.blockPosition(), 0.0F),
						"the Bloom refused with rimed bodies in reach: " + captured.said());
				float threeTaken = 40.0F - three.getHealth(), oneTaken = 40.0F - one.getHealth();
				helper.assertTrue(landed(player, three, "osseous_bloom", threeTaken, 40.0D * CrystallineBloomRules.HEALTH_SHARE)
								&& landed(player, one, "osseous_bloom", oneTaken, 40.0D * CrystallineBloomRules.HEALTH_SHARE / 3.0D),
						"the Bloom did not strike a quarter of the health by levels over three: " + threeTaken + " and " + oneTaken);
				helper.assertTrue(rime(three) == 0 && rime(one) == 0, "the Bloom left Rime unspent");
				helper.assertTrue(none.getHealth() == 40.0F && rime(none) == 0, "the Bloom struck a body with no Rime");
			} finally {
				three.discard();
				one.discard();
				none.discard();
			}
		}
		helper.succeed();
	}

	/** With no rimed body in reach the Bloom is refused before payment, and says so. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bloomRefusesWithNoRime(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "osseous_bloom");
			Vec3 stand = feet(helper, 10.5D, 10.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -5.0D));
			Husk husk = husk(helper, feet(helper, 10.5D, 7.5D), 40.0D);
			try {
				BloodManipulation bloom = ManipulationInit.osseous_bloom.get();
				helper.assertTrue(!bloom.tryPerformAction(player, helper.getLevel(), ItemStack.EMPTY, player.blockPosition(), 0.0F),
						"the Bloom cast with no Rime in reach");
				helper.assertTrue(blood(player) == 4_000.0D, "a refused Bloom cost blood");
				helper.assertTrue(bloom.getRemainingCooldownTicks(player) == 0L, "a refused Bloom started its cooldown");
				helper.assertTrue(said(captured, "osseous_bloom.no_rime", "No body near you carries Rime"),
						"the refusal was not said: " + captured.said());
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	// ── The weapon form ──

	/** With the Flail out, sneak and use raises the ice wall, and the movement key slides. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flailTakesCongeatioGuardAndMove(GameTestHelper helper) {
		raised(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "conjure_flail", "conjure_flail");
			learn(player, "glacial_rampart");
			learn(player, "glacial_course");
			ItemStack flail = holdForm(player, new ItemStack(ItemInit.living_flail.get()), LivingStaffWeaponFormRules.CONJURE_FLAIL);
			Vec3 stand = onRaised(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 1, 9)).add(0.0D, 0.5D, 0.0D));
			player.setShiftKeyDown(true);
			flail.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			useTick(player);
			helper.assertTrue("glacial_rampart".equals(sessionOf(player)), "the flail's guard did not raise the ice wall: " + sessionOf(player));
			release(player);
			player.setShiftKeyDown(false);

			lookAlong(player, stand, EAST);
			player.setOnGround(true);
			MoveService.press(player, EAST);
			helper.assertTrue(GlacialCourseMove.running(player), "the flail's movement key did not slide");
			stopCourse(player);
		}
		helper.succeed();
	}

}
