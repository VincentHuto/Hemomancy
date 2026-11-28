package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationGrantHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.HematicCommandManager;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineSheathRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineSheathSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticArcLight;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticArcRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashTapStrike;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3 (Ductilis): the arc tap and its circuit, the sheath, the signal run, the Current, the Command
 * and the Stare. Each school move wakes only when its memory is known, pays through its own owner, and drops or stands
 * down short of blood. The signal run is driven through {@link MoveService} as its payload calls it, the body moved by
 * the velocity the server last set before each server tick, as a client would move it; a leg ridden in one game tick is
 * the same leg, its ticks counted by its own steps. Holds are driven one dispatcher tick a game tick, so their charge
 * counts real ticks; damage that a body's hurt cooldown would swallow is spread ten ticks apart.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class DuctilisMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final Vec3 EAST = new Vec3(1.0D, 0.0D, 0.0D);
	private static final Vec3 NORTH = new Vec3(0.0D, 0.0D, -1.0D);
	/** The run's lanes run along +x at this z. */
	private static final double LANE_Z = 7.5D;

	private DuctilisMovesetGameTests() {
	}

	// ── Fixtures ──

	/** A long room for the run: a stone floor at y 0 over x 0..30, z 0..14, air above to y 8. */
	private static void runRoom(GameTestHelper helper) {
		floor(helper, 30, 8, 14);
	}

	/** {@code family} active (a Ductilis family), plain blood's moves and each of {@code known} learned, the Staff in hand. */
	private static void ductilis(ServerPlayer player, double blood, String family, String... known) {
		prepare(player, blood, family, family, "blood_lash", "blood_rush", "venous_cling");
		for (String id : known) learn(player, id);
		holdStaff(player);
	}

	/** A still husk at {@code feet}: no AI, {@code health} to spare, {@code resistance} to knockback. */
	private static Husk husk(GameTestHelper helper, Vec3 feet, double health, double resistance) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		husk.setHealth((float) health);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(resistance);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static Husk husk(GameTestHelper helper, Vec3 feet) {
		return husk(helper, feet, 300.0D, 0.0D);
	}

	/** A commandable zombie (ordinary health) at {@code feet}, with no AI. */
	private static Zombie commandable(GameTestHelper helper, Vec3 feet) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	/** Looks level along {@code along} from {@code feet}, at eye height. */
	private static void lookAlong(ServerPlayer player, Vec3 feet, Vec3 along) {
		aim(player, feet, feet.add(0.0D, player.getEyeHeight(), 0.0D).add(along.scale(30.0D)));
	}

	private static void mark(LivingEntity body) {
		SchoolHitHelper.charge(null, body, 1);
	}

	private static int levels(LivingEntity body) {
		return com.vincenthuto.hemomancy.common.damage.SchoolStates.levels(body, SchoolState.DISRUPTED);
	}

	private static boolean marked(LivingEntity body) {
		return com.vincenthuto.hemomancy.common.damage.SchoolStates.charged(body);
	}

	private static float mastery(ServerPlayer player) {
		return (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
	}

	/** One pulse of {@code id} at {@code base} mL and {@code cadence}: its price after the cost ledger and Temper. */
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

	/** The arc tap's price: Synaptic Jolt's cost ledger, no Temper. */
	private static double tapPrice(ServerPlayer player) {
		return SynapticArcRules.TAP_ML * ManipulationCostLedger.collect(player, ManipulationInit.synaptic_jolt.get(), 1.0D, null)
				.totalMultiplier();
	}

	/** The plain rush's price: one Blood Rush pulse, as the movement key pays it. */
	private static double rushPrice(ServerPlayer player) {
		return pulseCost(player, "blood_rush", com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.get().rushMl(),
				com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.get().rushCooldownTicks());
	}

	private static String lightOwner(ServerPlayer player) {
		Optional<LightStrike> light = Moveset.light(player);
		if (light.isEmpty()) return "nothing";
		if (light.get() instanceof SynapticArcLight) return "synaptic_jolt";
		if (light.get() instanceof LashTapStrike lash) return lash.ownerId();
		return "another strike";
	}

	/**
	 * Rides the pressed leg out as the game would: each step the body moves by the velocity the server last set, then the
	 * server ticks. Stops once the leg is over (let go, or its window opened). Returns every position the body passed.
	 */
	private static List<Vec3> rideOut(ServerPlayer player, int limit) {
		List<Vec3> path = new ArrayList<>();
		path.add(player.position());
		for (int i = 0; i < limit && SaltatoryRun.riding(player); i++) {
			player.move(MoverType.SELF, player.getDeltaMovement());
			path.add(player.position());
			MoveService.tick(player);
		}
		return path;
	}

	/** The largest single move along {@code path}. */
	private static double largestStep(List<Vec3> path) {
		double largest = 0.0D;
		for (int i = 1; i < path.size(); i++) largest = Math.max(largest, path.get(i).distanceTo(path.get(i - 1)));
		return largest;
	}

	/** Builds a sequence that runs {@code tick} once a game tick for {@code ticks} ticks, from the next tick on. */
	private static GameTestSequence everyTick(GameTestSequence sequence, int ticks, Runnable tick) {
		for (int i = 0; i < ticks; i++) sequence = sequence.thenExecuteAfter(1, tick);
		return sequence;
	}

	private static ItemStack holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
		return form;
	}

	// ── Waking ──

	/** With Deadly Gaze active, each school move answers only once its memory is known. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolMovesWakeOnlyWhenKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, BLOOD, "deadly_gaze");
			helper.assertTrue(Moveset.move(player).isEmpty(), "an unknown signal run answered the movement key");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.GUARD).filter(ManipulationInit.sanguine_ward.get()::equals).isEmpty(),
					"an unknown sheath answered the guard");
			learn(player, "sanguine_ward");
			learn(player, "saltatory_conduction");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof SaltatoryRun).isPresent(), "the movement is not the signal run");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.GUARD).filter(ManipulationInit.sanguine_ward.get()::equals).isPresent(),
					"the guard is not the sheath");
		}
		helper.succeed();
	}

	// ── LIGHT: the arc tap ──

	/** Synaptic Jolt unknown: plain blood's whip. Known: the arc tap, 8 mL through its own price. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void arcTapWakesOnlyWhenSynapticJoltIsKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, BLOOD, "hematic_rebuke");
			helper.assertTrue("blood_lash".equals(lightOwner(player)), "an unknown arc tap did not fall to the whip: " + lightOwner(player));
			learn(player, "synaptic_jolt");
			helper.assertTrue("synaptic_jolt".equals(lightOwner(player)), "a known Synaptic Jolt did not answer the light: " + lightOwner(player));
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D));
			aim(player, stand, husk.getBoundingBox().getCenter());
			double price = tapPrice(player);
			double before = blood(player);
			helper.assertTrue(MovesetDispatcher.light(player), "the tap struck nothing");
			helper.assertTrue(Math.abs(before - blood(player) - price) < 0.01D, "the tap cost " + (before - blood(player)) + ", not " + price);
			helper.assertTrue(landed(player, husk, "synaptic_jolt", 300.0F - husk.getHealth(), SynapticArcRules.TAP_DAMAGE),
					"the tap struck " + (300.0F - husk.getHealth()) + ", not 1.5 x Mastery");
			helper.assertTrue(levels(husk) == 1, "the tap laid " + levels(husk) + " levels of Disrupted, not 1");
			helper.assertTrue(SynapticArcLight.readyIn(player) == SynapticArcRules.COOLDOWN_TICKS,
					"the tap's pace is " + SynapticArcLight.readyIn(player) + " ticks, not 12");
			helper.assertTrue(SculptingSessions.current(player) == null, "the tap opened a whip");
			husk.discard();
		}
		helper.succeed();
	}

	/** Deadly Gaze active, Synaptic Jolt known and not carried: the light is the arc tap. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void arcTapAnswersUnderDeadlyGaze(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, BLOOD, "deadly_gaze", "synaptic_jolt");
			helper.assertTrue(!HemoCapabilityAccess.getKnownManipulations(player).isManipEquipped(ManipulationInit.synaptic_jolt.get()),
					"fixture: Synaptic Jolt is carried");
			helper.assertTrue("synaptic_jolt".equals(lightOwner(player)), "the light under Deadly Gaze is " + lightOwner(player));
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.synaptic_jolt.get()::equals).isPresent(),
					"Synaptic Jolt is not named as Ductilis's light");
		}
		helper.succeed();
	}

	/**
	 * Two taps fourteen ticks apart on one husk: each lays its level of Disrupted, and the second closes the circuit and
	 * adds one more (the Conductive Mark's tag until 2026-11-27), so the husk is full.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void secondArcTapAddsALevelOfDisrupted(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "synaptic_jolt");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 8.5D));
		Runnable tap = () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			helper.assertTrue(MovesetDispatcher.light(player), "the tap was not taken");
		};
		helper.startSequence()
				.thenExecute(() -> {
					tap.run();
					helper.assertTrue(levels(husk) == 1, "one tap laid " + levels(husk) + " levels, not 1");
				})
				.thenExecuteAfter(14, () -> {
					try {
						float before = husk.getHealth();
						tap.run();
						helper.assertTrue(levels(husk) == 2 + SynapticArcRules.CIRCUIT_CHARGE_LEVELS,
								"the closed circuit left " + levels(husk) + " levels, not 3");
						float circuit = SynapticArcRules.damage(true, mastery(player), 1.0D);
						helper.assertTrue(Math.abs(before - husk.getHealth() - circuit) < 0.01F,
								"the circuit struck " + (before - husk.getHealth()) + ", not " + circuit);
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A click four ticks after a tap is taken: no whip fires and nothing is paid. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void arcTapOnCooldownSwallowsTheClick(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "synaptic_jolt");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 8.5D));
		aim(player, stand, husk.getBoundingBox().getCenter());
		helper.startSequence()
				.thenExecute(() -> helper.assertTrue(MovesetDispatcher.light(player), "the tap was not taken"))
				.thenExecuteAfter(4, () -> {
					double before = blood(player);
					helper.assertTrue(MovesetDispatcher.light(player), "the cooling click fell through");
					helper.assertTrue(blood(player) == before, "the cooling click was paid");
					helper.assertTrue(SculptingSessions.current(player) == null, "the cooling click opened a whip");
				})
				.thenExecuteAfter(SynapticArcRules.COOLDOWN_TICKS - 5, () -> {
					double before = blood(player);
					helper.assertTrue(MovesetDispatcher.light(player), "the click a tick short of the pace fell through");
					helper.assertTrue(blood(player) == before, "the click a tick short of the pace was paid");
				})
				.thenExecuteAfter(1, () -> {
					try {
						double price = tapPrice(player);
						double before = blood(player);
						helper.assertTrue(MovesetDispatcher.light(player), "the tap at twelve ticks was not taken");
						helper.assertTrue(Math.abs(before - blood(player) - price) < 0.01D,
								"the tap at twelve ticks cost " + (before - blood(player)) + ", not " + price);
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Nothing in the cone and no conductor: a free fizzle, the whip does not fire. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void arcTapWithNothingAimedFizzlesUnpaid(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, BLOOD, "deadly_gaze", "synaptic_jolt");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 20.0D, -2.0D));
			double before = blood(player);
			helper.assertTrue(MovesetDispatcher.light(player), "the fizzle fell through to the whip");
			helper.assertTrue(blood(player) == before, "the fizzle was paid");
			helper.assertTrue(SculptingSessions.current(player) == null, "the whip fired");
		}
		helper.succeed();
	}

	/** Short of blood a tap is taken, says so, and strikes nothing: the whip never fires in its place. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void arcTapShortOfBloodIsSwallowed(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, 2.0D, "deadly_gaze", "synaptic_jolt");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D));
			aim(player, stand, husk.getBoundingBox().getCenter());
			helper.assertTrue(MovesetDispatcher.light(player), "a dry tap fell through to the whip");
			helper.assertTrue(husk.getHealth() == 300.0F, "a dry tap struck");
			helper.assertTrue(blood(player) == 2.0D, "a dry tap was paid");
			helper.assertTrue(SculptingSessions.current(player) == null, "a dry tap opened a whip");
			husk.discard();
		}
		helper.succeed();
	}

	// ── GUARD: the sheath ──

	/**
	 * A husk striking the back: the pool takes the blow whole, four mL a point is paid, and the husk is Disrupted and
	 * marked. A skeleton's arrow marks the shooter.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void sheathAbsorbsFromBehindAndMarksTheStriker(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, BLOOD, "deadly_gaze", "sanguine_ward");
			Vec3 stand = feet(helper, 10.5D, 7.5D);
			lookAlong(player, stand, NORTH);
			Husk husk = husk(helper, feet(helper, 10.5D, 9.0D));
			double raise = pulseCost(player, "sanguine_ward", SanguineSheathRules.FRESH_ML, SanguineSheathRules.CADENCE);
			double unraised = blood(player);
			raiseGuard(player);
			heavy(player);
			helper.assertTrue(SanguineSheathSculpting.sheathed(player), "the sneaking hold raised no sheath: " + sessionOf(player));
			helper.assertTrue(paidExactly(unraised - blood(player), raise),
					"the fresh sheath cost " + (unraised - blood(player)) + ", not the R cast's 40 mL (" + raise + ")");
			helper.assertTrue(Math.abs(ManipulationReactiveEvents.sanguineWardPool(player) - 6.0F) < 1.0E-4F,
					"the fresh pool is " + ManipulationReactiveEvents.sanguineWardPool(player) + ", not 6");
			helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in while the sheath claimed");
			float pool = ManipulationReactiveEvents.sanguineWardPool(player);
			double before = blood(player);
			LivingIncomingDamageEvent blow = new LivingIncomingDamageEvent(player,
					new DamageContainer(player.damageSources().mobAttack(husk), 4.0F));
			NeoForge.EVENT_BUS.post(blow);
			helper.assertTrue(blow.getAmount() == 0.0F, "a blow from behind landed " + blow.getAmount());
			helper.assertTrue(Math.abs(ManipulationReactiveEvents.sanguineWardPool(player) - (pool - 4.0F)) < 1.0E-4F, "the pool did not pay the blow");
			helper.assertTrue(Math.abs(before - blood(player) - SanguineSheathRules.price(4.0D)) < 0.01D,
					"the absorbed points cost " + (before - blood(player)));
			helper.assertTrue(levels(husk) >= SanguineSheathRules.STRIKER_CHARGE_LEVELS, "the striker was not charged");

			Skeleton skeleton = EntityType.SKELETON.create(helper.getLevel());
			Vec3 at = feet(helper, 10.5D, 1.5D);
			skeleton.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
			skeleton.setNoAi(true);
			helper.getLevel().addFreshEntity(skeleton);
			Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
			arrow.setOwner(skeleton);
			arrow.setPos(player.getEyePosition());
			LivingIncomingDamageEvent shot = new LivingIncomingDamageEvent(player,
					new DamageContainer(player.damageSources().arrow(arrow, skeleton), 1.0F));
			NeoForge.EVENT_BUS.post(shot);
			helper.assertTrue(levels(skeleton) >= SanguineSheathRules.STRIKER_CHARGE_LEVELS,
					"the shooter of an absorbed arrow was not charged");
			release(player);
			helper.assertTrue(ManipulationInit.sanguine_ward.get().getCooldownTicks() == 20
					&& coolingFromNow(player, ManipulationInit.sanguine_ward.get()), "the lowered sheath did not start Sanguine Ward's 20-tick stop");
			player.setShiftKeyDown(false);
			husk.discard();
			skeleton.discard();
			arrow.discard();
		}
		helper.succeed();
	}

	/** Too little blood for the sheath's first pulse: the plain block stands in for the same hold. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void drySheathLowersToThePlainBlock(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ductilis(player, 20.0D, "deadly_gaze", "sanguine_ward");
			lookAlong(player, feet(helper, 10.5D, 7.5D), NORTH);
			raiseGuard(player);
			heavy(player);
			helper.assertTrue(!SanguineSheathSculpting.sheathed(player), "a sheath rose unpaid");
			heavy(player);
			helper.assertTrue(GuardService.hasSession(player), "the plain block did not stand in on the same hold");
			release(player);
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	/** The Living Crossbow out: its guard is the sheath and its movement the signal run. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void crossbowFormTakesTheSheathAndTheRun(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "conjure_crossbow", "conjure_crossbow", "blood_rush");
			learn(player, "sanguine_ward");
			learn(player, "saltatory_conduction");
			holdForm(player, new ItemStack(ItemInit.living_crossbow.get()), LivingStaffWeaponFormRules.CONJURE_CROSSBOW);
			helper.assertTrue(Moveset.formOut(player), "the crossbow is not a weapon form");
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(selected -> selected.manipulation().getName())
					.filter("sanguine_ward"::equals).isPresent(), "the crossbow's guard is not the sheath");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof SaltatoryRun).isPresent(),
					"the crossbow's movement is not the signal run");
			// The sheath rises on the crossbow's sneaking use, as on the Staff's.
			ItemStack crossbow = player.getMainHandItem();
			lookAlong(player, feet(helper, 1.5D, LANE_Z), EAST);
			player.setShiftKeyDown(true);
			crossbow.use(player.level(), player, InteractionHand.MAIN_HAND);
			useTick(player);
			helper.assertTrue(SanguineSheathSculpting.sheathed(player), "the crossbow's sneaking use raised no sheath: " + sessionOf(player));
			release(player);
			player.setShiftKeyDown(false);
			// And the key runs: a marked husk ahead draws the run with the crossbow out.
			Husk husk = husk(helper, feet(helper, 7.5D, LANE_Z));
			mark(husk);
			lookAlong(player, feet(helper, 1.5D, LANE_Z), EAST);
			player.setDeltaMovement(Vec3.ZERO);
			MoveService.press(player, EAST);
			helper.assertTrue(SaltatoryRun.riding(player), "the crossbow's movement key did not run");
			husk.discard();
		}
		helper.succeed();
	}

	/**
	 * A form's guard channels as the Staff's does (BM-53): the plain block on the crossbow walks at the guard's pace and
	 * is sent to onlookers with its held slot; with the sheath known the presence names the sheath.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void formGuardWalksAtTheGuardsPaceAndIsSentToOnlookers(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "conjure_crossbow", "conjure_crossbow", "blood_rush");
			ItemStack crossbow = holdForm(player, new ItemStack(ItemInit.living_crossbow.get()), LivingStaffWeaponFormRules.CONJURE_CROSSBOW);
			player.setShiftKeyDown(true);
			crossbow.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && GuardService.guarding(player), "the crossbow's sneaking use raised no plain block");
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel.channelling(player).isPresent(),
					"the form's guard is no channel");
			double pace = Math.max(0.0D, Math.min(1.0D, com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.get().guardPace()));
			helper.assertTrue(Math.abs(com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel.movementMultiplier(player) - pace) < 1.0E-6D
					&& com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel.declaresMovement(player),
					"the form's guard does not walk at the guard's pace");
			var presence = com.vincenthuto.hemomancy.common.manipulation.verb.VerbPresence.presence(player);
			helper.assertTrue(presence.filter(sent -> sent.heldSlot() == MovesetSlot.GUARD).isPresent(),
					"the form's guard sends onlookers nothing: " + presence);
			player.stopUsingItem();

			learn(player, "sanguine_ward");
			player.setShiftKeyDown(true);
			crossbow.use(player.level(), player, InteractionHand.MAIN_HAND);
			presence = com.vincenthuto.hemomancy.common.manipulation.verb.VerbPresence.presence(player);
			helper.assertTrue(presence.filter(sent -> "sanguine_ward".equals(sent.selected())).isPresent(),
					"the form's sheath is not what onlookers are sent: " + presence);
			player.stopUsingItem();
			player.setShiftKeyDown(false);
		}
		helper.succeed();
	}

	// ── MOVE: the signal run ──

	/** A marked husk six blocks ahead: the caster is carried, never more than a step and a half a tick, through and out past it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunCarriesThroughAMarkedBody(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk husk = husk(helper, feet(helper, 7.5D, LANE_Z));
		mark(husk);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						double huskX = husk.getX();
						double price = pulsePrice(player, "saltatory_conduction", SaltatoryRules.FIRST_LEG_ML, SaltatoryRules.cadence(SaltatoryRules.FIRST_LEG_ML));
						double before = blood(player);
						MoveService.press(player, EAST);
						helper.assertTrue(SaltatoryRun.riding(player), "the press did not start the run");
						helper.assertTrue(Math.abs(before - blood(player) - price) < 0.01D, "the leg cost " + (before - blood(player)) + ", not " + price);
						List<Vec3> path = rideOut(player, 30);
						helper.assertTrue(largestStep(path) <= SaltatoryRules.MAX_STEP + 1.0E-6D, "the body was moved " + largestStep(path) + " in a tick");
						double beyond = player.getX() - huskX;
						helper.assertTrue(beyond >= 2.0D && beyond <= 3.0D, "the run ended " + beyond + " past the husk");
						float took = 300.0F - husk.getHealth();
						helper.assertTrue(landed(player, husk, "saltatory_conduction", took, SaltatoryRules.CONTACT_DAMAGE),
								"the husk took " + took + ", not one strike of 2 x Mastery");
						helper.assertTrue(Math.abs(husk.getDeltaMovement().x - SaltatoryRules.SHOVE) < 0.05D && Math.abs(husk.getDeltaMovement().z) < 0.05D,
								"the husk was not shoved 0.4 along the run: " + husk.getDeltaMovement());
						helper.assertTrue(SchoolStates.has(husk, SchoolState.DISRUPTED), "the run's contact did not Disrupt the husk");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** The run's hit on a charged node arcs into a second husk, and the node keeps its charge (2026-11-27). */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunArcsFromItsChargedNode(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk node = husk(helper, feet(helper, 7.5D, LANE_Z));
		Husk beside = husk(helper, feet(helper, 7.5D, LANE_Z + 3.0D));
		mark(node);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						MoveService.press(player, EAST);
						rideOut(player, 30);
						helper.assertTrue(node.getHealth() < 300.0F, "the run did not strike its node");
						helper.assertTrue(beside.getHealth() < 300.0F, "the node's arc did not reach the second husk");
						helper.assertTrue(levels(node) == 2, "the node holds " + levels(node) + " levels, not its own and the run's");
						helper.assertTrue(levels(beside) == 1, "the arc laid no level on the second husk");
					} finally {
						node.discard();
						beside.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Three presses, each inside the window of the last contact: three contacts, every node still charged, 60 mL; a fourth is the rush. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void signalRunChainsAcrossThreeMarkedBodies(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		// Four and a half blocks apart: each within its neighbour's arc, so every contact's arc fires; the charge stays.
		List<Husk> chain = List.of(husk(helper, feet(helper, 6.5D, LANE_Z)), husk(helper, feet(helper, 11.0D, LANE_Z)),
				husk(helper, feet(helper, 15.5D, LANE_Z)));
		chain.forEach(DuctilisMovesetGameTests::mark);
		double[] expected = {0.0D};
		double[] start = {0.0D};
		Runnable leg = () -> {
			int legs = SaltatoryRun.legs(player);
			aim(player, player.position(), chain.get(legs).getBoundingBox().getCenter());
			double price = SaltatoryRules.price(legs);
			expected[0] += pulsePrice(player, "saltatory_conduction", price, SaltatoryRules.cadence(price));
			MoveService.press(player, EAST);
			helper.assertTrue(SaltatoryRun.riding(player), "the press did not ride a leg");
			rideOut(player, 30);
		};
		// Ten ticks apart, inside the chain's window, so each hit lands past the husk's own hurt cooldown.
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					aim(player, stand, chain.get(0).getBoundingBox().getCenter());
					start[0] = blood(player);
					leg.run();
				})
				.thenExecuteAfter(10, leg)
				.thenExecuteAfter(10, leg)
				.thenExecuteAfter(1, () -> {
					try {
						for (Husk husk : chain) helper.assertTrue(husk.getHealth() < 300.0F, "a husk in the chain was not struck");
						for (Husk husk : chain) helper.assertTrue(marked(husk), "a node in the chain lost its charge");
						helper.assertTrue(SaltatoryRun.legs(player) == 0, "the chain did not close at its third node");
						long left = ManipulationInit.saltatory_conduction.get().getRemainingCooldownTicks(player);
						long full = cooldownOf(player, ManipulationInit.saltatory_conduction.get());
						helper.assertTrue(left > 0L && left <= full && full <= SaltatoryRules.COOLDOWN_TICKS,
								"the closed chain started " + left + " of the run's " + full + "-tick cooldown");
						helper.assertTrue(Math.abs(start[0] - blood(player) - expected[0]) < 0.05D,
								"the chain cost " + (start[0] - blood(player)) + ", not " + expected[0]);
						MoveService.press(player, EAST);
						helper.assertTrue(!SaltatoryRun.riding(player) && !MoveService.rushReady(player), "the fourth press was not the plain rush");
					} finally {
						chain.forEach(Husk::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A press in the first overrun rides the second leg from where the caster is: it bends out and never runs back. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunBendsOutOfTheOverrun(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk first = husk(helper, feet(helper, 6.5D, LANE_Z));
		Husk second = husk(helper, feet(helper, 12.0D, LANE_Z + 1.5D));
		mark(first);
		mark(second);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						MoveService.press(player, EAST);
						List<Vec3> path = new ArrayList<>();
						for (int i = 0; i < 20 && !SaltatoryRun.met(player); i++) {
							player.move(MoverType.SELF, player.getDeltaMovement());
							MoveService.tick(player);
						}
						helper.assertTrue(SaltatoryRun.met(player), "the first leg made no contact");
						player.move(MoverType.SELF, player.getDeltaMovement());
						MoveService.tick(player);
						helper.assertTrue(SaltatoryRun.riding(player), "the first leg was over before its overrun");
						aim(player, player.position(), second.getBoundingBox().getCenter());
						MoveService.press(player, EAST);
						helper.assertTrue(SaltatoryRun.legs(player) == 2, "the press in the overrun did not ride the second leg");
						path.addAll(rideOut(player, 30));
						for (int i = 1; i < path.size(); i++) {
							helper.assertTrue(path.get(i).x >= path.get(i - 1).x - 1.0E-6D, "the second leg ran back toward the first husk");
						}
						helper.assertTrue(second.getHealth() < 300.0F, "the second leg did not strike its node");
					} finally {
						first.discard();
						second.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A puppet's hit marks the husk it strikes; the run then rides through that husk. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void signalRunReachesTheCommandsVictim(GameTestHelper helper) {
		runRoom(helper);
		// In the level, as a player in play is: the command's own tick lets a puppet go whose caster it cannot find there.
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "hematic_rebuke", "sanguine_marionette", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Zombie puppet = commandable(helper, feet(helper, 5.5D, LANE_Z + 2.0D));
		Husk victim = husk(helper, feet(helper, 8.5D, LANE_Z));
		GameTestSequence sequence = helper.startSequence().thenExecute(() -> {
			aim(player, stand, puppet.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, 10, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(NerveCommandSculpting.steering(player), "the hold took no puppet");
				NerveCommandSculpting.puppetHit(new LivingDamageEvent.Pre(victim,
						new DamageContainer(victim.damageSources().mobAttack(puppet), 2.0F)));
				helper.assertTrue(marked(victim), "the puppet's hit did not mark its victim");
				release(player);
				lookAlong(player, stand, EAST);
				MoveService.press(player, EAST);
				helper.assertTrue(SaltatoryRun.riding(player), "the run did not take the puppet's victim as its node");
				rideOut(player, 30);
				helper.assertTrue(victim.getHealth() < 300.0F && player.getX() > victim.getX(), "the run did not pass through the victim");
			} finally {
				puppet.discard();
				victim.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** No charged body: the plain rush answers, and the signal run pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunWithNoChargedBodyIsThePlainRush(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk husk = husk(helper, feet(helper, 7.5D, LANE_Z));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						double price = rushPrice(player);
						double before = blood(player);
						MoveService.press(player, EAST);
						helper.assertTrue(!SaltatoryRun.riding(player) && SaltatoryRun.legs(player) == 0, "a bare husk drew the run");
						helper.assertTrue(paidExactly(before - blood(player), price),
								"the press cost " + (before - blood(player)) + ", not Blood Rush's " + price);
						helper.assertTrue(!ManipulationInit.saltatory_conduction.get().isOnCooldown(player), "the rush started the run's cooldown");
						helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not answer");
						helper.assertTrue(player.getDeltaMovement().x > 0.0D, "the rush has no velocity");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Short of blood for a leg: nothing moves, the leg is not ridden, and the press does not fall to the rush. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunShortOfBloodMovesNothing(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, 5.0D, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk husk = husk(helper, feet(helper, 7.5D, LANE_Z));
		mark(husk);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						player.setDeltaMovement(Vec3.ZERO);
						// The owner's client, reading the same node and blood, guesses nothing: no plain rush the server never makes.
						MoveStrike.Prediction guess = new SaltatoryRun().predictPress(player, EAST);
						SaltatoryRun.clearClient();
						helper.assertTrue(guess == MoveStrike.Prediction.NONE, "a dry press was guessed as " + guess);
						helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0D, "the dry guess moved the body");
						MoveService.press(player, EAST, guess);
						helper.assertTrue(!SaltatoryRun.riding(player) && SaltatoryRun.legs(player) == 0, "a dry press rode a leg");
						helper.assertTrue(player.getDeltaMovement().lengthSqr() == 0.0D, "a dry press moved the body");
						helper.assertTrue(MoveService.rushReady(player), "a dry signal run fell through to the rush");
						helper.assertTrue(marked(husk) && husk.getHealth() == 300.0F, "a dry press touched the node");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A low wall across the way: the plain rush. A wall past the husk: contact made, and the body stops at the wall. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunRefusesABlockedLeg(GameTestHelper helper) {
		runRoom(helper);
		// Lane one (z 3): a block at the feet's level at x 4, under the eye line. Lane two (z 11): a wall past the husk at x 9.
		helper.getLevel().setBlock(at(helper, 4, 1, 3), Blocks.STONE.defaultBlockState(), 2);
		for (int y = 1; y <= 3; y++) helper.getLevel().setBlock(at(helper, 9, y, 11), Blocks.STONE.defaultBlockState(), 2);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Husk blocked = husk(helper, feet(helper, 7.5D, 3.5D));
		Husk walled = husk(helper, feet(helper, 7.5D, 11.5D));
		mark(blocked);
		mark(walled);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, feet(helper, 1.5D, 3.5D), EAST);
						double price = rushPrice(player);
						double before = blood(player);
						MoveService.press(player, EAST);
						helper.assertTrue(!SaltatoryRun.riding(player) && SaltatoryRun.legs(player) == 0, "a blocked leg was ridden");
						helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not answer a blocked leg");
						helper.assertTrue(blocked.getHealth() == 300.0F, "a blocked leg struck its node");
						helper.assertTrue(paidExactly(before - blood(player), price),
								"the blocked press cost " + (before - blood(player)) + ", not Blood Rush's " + price);

						lookAlong(player, feet(helper, 1.5D, 11.5D), EAST);
						player.setDeltaMovement(Vec3.ZERO);
						MoveService.press(player, EAST);
						helper.assertTrue(SaltatoryRun.riding(player), "a wall past the node refused the leg");
						rideOut(player, 30);
						helper.assertTrue(walled.getHealth() < 300.0F, "the walled leg made no contact");
						double face = at(helper, 9, 1, 11).getX();
						helper.assertTrue(player.getBoundingBox().maxX <= face + 1.0E-3D, "the run went through the wall: " + player.getBoundingBox());
					} finally {
						blocked.discard();
						walled.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A node led far off mid-leg: no strike, the run lets go at fourteen ticks, and the fall is the body's own again. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunLetsGoAfterFourteenTicks(GameTestHelper helper) {
		runRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze", "saltatory_conduction");
		Vec3 stand = feet(helper, 1.5D, LANE_Z);
		Husk husk = husk(helper, feet(helper, 7.5D, LANE_Z));
		mark(husk);
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						lookAlong(player, stand, EAST);
						MoveService.press(player, EAST);
						helper.assertTrue(SaltatoryRun.riding(player), "the press did not start the run");
						husk.setPos(husk.getX() + 40.0D, husk.getY(), husk.getZ());
						List<Vec3> path = rideOut(player, 30);
						helper.assertTrue(!SaltatoryRun.riding(player), "the leg never let go");
						helper.assertTrue(path.size() - 1 <= SaltatoryRules.LEG_LIMIT_TICKS, "the leg ran " + (path.size() - 1) + " ticks");
						helper.assertTrue(husk.getHealth() == 300.0F, "a node led off was struck");
						player.fallDistance = 3.0F;
						MoveService.tick(player);
						helper.assertTrue(player.fallDistance >= 3.0F, "the let-go run still clears the fall");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Saltatory Conduction is a Summa memory: the Brazier refuses it at Degree 2. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void signalRunNeedsDegreeThree(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			// Active blood first: the grant asks for it before it reads the Degree.
			HemoCapabilityAccess.getBloodVolume(player).setActive(true);
			HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(2);
			var refused = KnownManipulationGrantHelper.checkMemoryGrant(player, ManipulationInit.getByName("saltatory_conduction"));
			helper.assertTrue(refused.status() == KnownManipulationGrantHelper.MemoryGrantStatus.RANK_TOO_LOW,
					"Degree 2 was not refused Saltatory Conduction: " + refused.status());
		}
		helper.succeed();
	}

	// ── HEAVY: the Current ──

	/** On one husk with three Disrupted husks near it and one bare: root 3, each charged one 1, the bare one nothing; 30 mL. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void currentLinksChargedBodiesNearTheAim(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "synaptic_jolt", "synaptic_jolt");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk root = husk(helper, feet(helper, 10.5D, 7.5D));
		List<Husk> charged = List.of(husk(helper, feet(helper, 13.5D, 7.5D)), husk(helper, feet(helper, 7.5D, 7.5D)),
				husk(helper, feet(helper, 10.5D, 4.5D)));
		Husk bare = husk(helper, feet(helper, 13.0D, 5.0D));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						charged.forEach(husk -> SchoolStates.apply(null, husk, SchoolState.DISRUPTED, 200, 1));
						// This test reads the Current's links alone: each charged husk has just arced, so its own arc waits.
						charged.forEach(husk -> SchoolStates.data(husk).lastArc = helper.getLevel().getGameTime());
						aim(player, stand, root.getBoundingBox().getCenter());
						double price = pulsePrice(player, "synaptic_jolt", SynapticCurrentRules.price(true, 3), SynapticCurrentRules.CADENCE);
						double before = blood(player);
						pressStaff(player);
						heavy(player);
						float m = mastery(player);
						helper.assertTrue(Math.abs(300.0F - root.getHealth() - 3.0F * m) < 0.01F, "the root took " + (300.0F - root.getHealth()));
						for (Husk husk : charged) {
							helper.assertTrue(Math.abs(300.0F - husk.getHealth() - m) < 0.01F, "a charged husk took " + (300.0F - husk.getHealth()));
						}
						helper.assertTrue(bare.getHealth() == 300.0F, "the bare husk was linked");
						helper.assertTrue(Math.abs(before - blood(player) - price) < 0.01D, "the pulse cost " + (before - blood(player)) + ", not " + price);
						release(player);
					} finally {
						root.discard();
						charged.forEach(Husk::discard);
						bare.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** One bare husk, two pulses: each 1.5 times Mastery for 15 mL. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void currentAloneIsLight(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "synaptic_jolt", "synaptic_jolt");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 7.5D));
		double[] start = {0.0D, 0.0D};
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			start[1] = pulsePrice(player, "synaptic_jolt", SynapticCurrentRules.price(true, 0), SynapticCurrentRules.CADENCE);
			start[0] = blood(player);
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, SynapticCurrentRules.CADENCE, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				float twice = 2.0F * (float) SynapticCurrentRules.rootDamage(0) * mastery(player);
				helper.assertTrue(Math.abs(300.0F - husk.getHealth() - twice) < 0.01F, "two pulses struck " + (300.0F - husk.getHealth()));
				helper.assertTrue(Math.abs(start[0] - blood(player) - 2.0D * start[1]) < 0.05D,
						"two pulses cost " + (start[0] - blood(player)) + ", not " + 2.0D * start[1]);
				release(player);
			} finally {
				husk.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** A first pulse it cannot pay opens nothing: the Current lets go rather than hang on unpaid. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void currentShortOfBloodLetsGo(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 5.0D, "synaptic_jolt", "synaptic_jolt");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 7.5D));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						aim(player, stand, husk.getBoundingBox().getCenter());
						pressStaff(player);
						heavy(player);
						helper.assertTrue(husk.getHealth() == 300.0F, "an unpaid pulse struck");
						helper.assertTrue(SynapticCurrentSculpting.charge(player) < 0L, "an unpaid pulse opened the hold");
						release(player);
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** The aim swung from husk A to husk B between pulses: B is the second root and links A, which the first pulse left live. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void currentFollowsTheAim(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "synaptic_jolt", "synaptic_jolt");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk a = husk(helper, feet(helper, 10.5D, 7.5D));
		Husk b = husk(helper, feet(helper, 13.5D, 7.5D));
		int[] ticks = {0};
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, a.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
			helper.assertTrue(b.getHealth() == 300.0F, "the bare husk B was linked on the first pulse");
		});
		sequence = everyTick(sequence, SynapticCurrentRules.CADENCE, () -> {
			if (++ticks[0] == SynapticCurrentRules.CADENCE) aim(player, stand, b.getBoundingBox().getCenter());
			heavy(player);
		});
		sequence.thenExecuteAfter(1, () -> {
			try {
				float m = mastery(player);
				helper.assertTrue(SynapticCurrentSculpting.live(player, a), "the first root is not live");
				helper.assertTrue(Math.abs(300.0F - b.getHealth() - (float) SynapticCurrentRules.rootDamage(1) * m) < 0.01F,
						"B as the second root took " + (300.0F - b.getHealth()));
				float aTook = (float) (SynapticCurrentRules.rootDamage(0) + SynapticCurrentRules.LINK_DAMAGE) * m;
				helper.assertTrue(Math.abs(300.0F - a.getHealth() - aTook) < 0.01F, "A, root then link, took " + (300.0F - a.getHealth()));
				release(player);
			} finally {
				a.discard();
				b.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** At level 2, held thirty ticks: the accent grounds Activation Potential round the caster, and the hold ends. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void currentAccentGroundsActivationPotential(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "synaptic_jolt", "synaptic_jolt");
		learn(player, "activation_potential");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk ahead = husk(helper, feet(helper, 10.5D, 9.5D));
		// Beside the caster and past the arc's five blocks from the husk ahead, which the held current charges.
		Husk beside = husk(helper, feet(helper, 8.0D, 14.5D));
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, ahead.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, SynapticCurrentRules.ACCENT_FULL_TICKS, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(beside.getHealth() == 300.0F, "fixture: the husk beside was struck by the current");
				double price = castCost(player, "activation_potential", SynapticCurrentSculpting.charge(player));
				double before = blood(player);
				helper.assertTrue(SculptingSessions.accent(player), "the accent was refused");
				helper.assertTrue(paidExactly(before - blood(player), price),
						"the accent cost " + (before - blood(player)) + ", not Activation Potential's own " + price);
				helper.assertTrue(ManipulationInit.activation_potential.get().getCooldownTicks() == 30
						&& coolingFromNow(player, ManipulationInit.activation_potential.get()), "the accent did not start Activation Potential's 30 ticks");
				helper.assertTrue(beside.getHealth() < 300.0F, "the nova did not strike the husk beside the caster");
				helper.assertTrue(!player.isUsingItem() && SynapticCurrentSculpting.charge(player) < 0L, "the accent did not end the hold");
			} finally {
				ahead.discard();
				beside.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** At level 3 a full-charge release only ends the hold; at level 4 it throws the Storm, whose chain reaches the marked husk. */
	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void currentReleaseThrowsTheStormOnlyAtLevelFour(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "synaptic_jolt", "synaptic_jolt");
		var known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().put(ManipulationInit.synaptic_storm.get(), new ManipLevel(1, 0));
		known.getKnownManips().put(ManipulationInit.synaptic_jolt.get(), new ManipLevel(3, 0));
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk root = husk(helper, feet(helper, 10.5D, 8.5D));
		Husk markedHusk = husk(helper, feet(helper, 17.5D, 8.5D));
		mark(markedHusk);
		int hold = SynapticCurrentRules.STORM_MIN_TICKS + 2;
		Runnable press = () -> {
			aim(player, stand, root.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		};
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, press);
		sequence = everyTick(sequence, hold, () -> heavy(player));
		sequence = sequence.thenExecuteAfter(1, () -> {
			double before = blood(player);
			release(player);
			helper.assertTrue(markedHusk.getHealth() == 300.0F, "a level-3 release threw the Storm");
			helper.assertTrue(blood(player) == before && !ManipulationInit.synaptic_storm.get().isOnCooldown(player),
					"a level-3 release paid for the Storm");
			mark(markedHusk);
			learn(player, "synaptic_storm");
		}).thenExecuteAfter(20, press);
		sequence = everyTick(sequence, hold, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				BloodManipulation storm = ManipulationInit.synaptic_storm.get();
				double price = castCost(player, "synaptic_storm",
						(float) (SynapticCurrentRules.stormStrength(SynapticCurrentSculpting.charge(player)) * storm.getRequiredChargeTicks()));
				double before = blood(player);
				release(player);
				helper.assertTrue(markedHusk.getHealth() < 300.0F, "the level-4 release's Storm did not reach the marked husk");
				helper.assertTrue(paidExactly(before - blood(player), price),
						"the Storm cost " + (before - blood(player)) + ", not its own " + price);
				helper.assertTrue(storm.getCooldownTicks() == 100 && coolingFromNow(player, storm), "the Storm did not start its 100 ticks");
			} finally {
				root.discard();
				markedHusk.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	// ── HEAVY: the Command ──

	/** A quick release Rebukes the read body, through Rebuke's own cast. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void commandQuickReleaseRebukes(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "hematic_rebuke");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Zombie zombie = commandable(helper, feet(helper, 10.5D, 7.5D));
		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					try {
						aim(player, stand, zombie.getBoundingBox().getCenter());
						double price = castPrice(player, "hematic_rebuke");
						double before = blood(player);
						pressStaff(player);
						heavy(player);
						release(player);
						helper.assertTrue(HematicCommandManager.isRebuked(zombie), "the quick release did not Rebuke the read body");
						helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.HematicCommandRules.REBUKE_DURATION_TICKS == 160,
								"the Rebuke does not send the body off for 160 ticks");
						helper.assertTrue(ManipulationInit.hematic_rebuke.get().getCooldownTicks() == 100
								&& coolingFromNow(player, ManipulationInit.hematic_rebuke.get()), "the Rebuke did not start its 100 ticks");
						helper.assertTrue(Math.abs(before - blood(player) - price) < 0.05D, "the Rebuke cost " + (before - blood(player)) + ", not " + price);
					} finally {
						HematicCommandManager.releaseMarionette(player.getUUID());
						zombie.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Held past the window the read body becomes the puppet; forty ticks of puppet hold pay Marionette twice. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void commandHoldSteersThePuppet(GameTestHelper helper) {
		clear(helper);
		// In the level, as a player in play is: the command's own tick lets a puppet go whose caster it cannot find there.
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "hematic_rebuke", "sanguine_marionette");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Zombie zombie = commandable(helper, feet(helper, 10.5D, 7.5D));
		double[] start = {0.0D, 0.0D};
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, zombie.getBoundingBox().getCenter());
			start[1] = pulsePrice(player, "sanguine_marionette", 50.0D, 20);
			start[0] = blood(player);
			pressStaff(player);
			heavy(player);
		});
		// The puppet is taken at the end of the window and held forty ticks from there.
		sequence = everyTick(sequence, com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.DEFAULT.quickReleaseTicks() + 39,
				() -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(HematicCommandManager.marionette(player) == zombie, "the read body is not the puppet");
				double paid = start[0] - blood(player);
				helper.assertTrue(Math.abs(paid - 2.0D * start[1]) < 0.02D * start[1] + 0.05D,
						"forty ticks of puppet hold paid " + paid + ", not " + 2.0D * start[1]);
				release(player);
				helper.assertTrue(HematicCommandManager.marionette(player) == null, "the release did not let the puppet go");
				helper.assertTrue(ManipulationInit.sanguine_marionette.get().getCooldownTicks() == 120
						&& coolingFromNow(player, ManipulationInit.sanguine_marionette.get()), "the let-go puppet did not start Marionette's 120 ticks");
				helper.assertTrue(!HematicCommandManager.isRebuked(zombie), "the let-go puppet was Rebuked");
			} finally {
				HematicCommandManager.releaseMarionette(player.getUUID());
				zombie.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** The accent seals the puppet with Hematic Impressment and ends the hold; before a puppet it is refused. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void commandAccentImpressesThePuppet(GameTestHelper helper) {
		clear(helper);
		// In the level, as a player in play is: the command's own tick lets a puppet go whose caster it cannot find there.
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "hematic_rebuke", "sanguine_marionette", "hematic_impressment");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Zombie zombie = commandable(helper, feet(helper, 10.5D, 7.5D));
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, zombie.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
			double before = blood(player);
			helper.assertTrue(!SculptingSessions.accent(player), "the accent before a puppet was taken");
			helper.assertTrue(blood(player) == before, "the refused accent was paid");
		});
		sequence = everyTick(sequence, 10, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(NerveCommandSculpting.steering(player), "the hold took no puppet");
				double price = castCost(player, "hematic_impressment", 0.0F);
				double before = blood(player);
				helper.assertTrue(SculptingSessions.accent(player), "the accent did not seal the puppet");
				helper.assertTrue(HematicCommandManager.isImpressed(zombie, player), "the puppet was not Impressed");
				helper.assertTrue(paidExactly(before - blood(player), price),
						"the accent cost " + (before - blood(player)) + ", not Impressment's own " + price);
				helper.assertTrue(ManipulationInit.hematic_impressment.get().getCooldownTicks() == 200
						&& coolingFromNow(player, ManipulationInit.hematic_impressment.get()), "the accent did not start Impressment's 200 ticks");
				helper.assertTrue(!player.isUsingItem(), "the accent did not end the hold");
			} finally {
				HematicCommandManager.releaseMarionette(player.getUUID());
				zombie.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** An accent refused while Impressment cools keeps the puppet on the span it had: no fresh Marionette hold. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void commandRefusedAccentKeepsThePuppetsSpan(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "hematic_rebuke", "sanguine_marionette", "hematic_impressment");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Zombie zombie = commandable(helper, feet(helper, 10.5D, 7.5D));
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, zombie.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, 10, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(NerveCommandSculpting.steering(player), "the hold took no puppet");
				long until = HematicCommandManager.marionetteUntil(player);
				ManipulationInit.hematic_impressment.get().restartCooldown(player);
				helper.assertTrue(!SculptingSessions.accent(player), "the accent was taken while Impressment cools");
				helper.assertTrue(HematicCommandManager.marionette(player) == zombie, "the refused accent lost the puppet");
				helper.assertTrue(HematicCommandManager.marionetteUntil(player) == until,
						"the refused accent moved the puppet's span from " + until + " to " + HematicCommandManager.marionetteUntil(player));
			} finally {
				HematicCommandManager.releaseMarionette(player.getUUID());
				zombie.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	// ── HEAVY: the Stare ──

	/** From half charge the husk is stared down and Disrupted; a release at half charge or more lifts it. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void stareStallsAndReleaseLifts(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
		long[] start = {0L};
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
			start[0] = helper.getLevel().getGameTime();
		});
		sequence = everyTick(sequence, 25, () -> heavy(player));
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(DeadlyGazeSculpting.staredId(player) == husk.getId(), "the husk was not stared down at half charge");
				helper.assertTrue(SchoolStates.has(husk, SchoolState.DISRUPTED), "the stared husk is not Disrupted");
				helper.assertTrue(husk.getNavigation().isDone(), "the stared husk's path was not stopped");
				BloodManipulation gaze = ManipulationInit.deadly_gaze.get();
				double charge = com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeStareRules.charge(helper.getLevel().getGameTime() - start[0]);
				double price = castCost(player, "deadly_gaze", (float) (charge * gaze.getRequiredChargeTicks()));
				double rise = husk.getDeltaMovement().y;
				double before = blood(player);
				release(player);
				double lift = 0.25D + 0.75D * charge;
				helper.assertTrue(Math.abs(husk.getDeltaMovement().y - rise - lift) < 0.03D,
						"the release lifted the husk " + (husk.getDeltaMovement().y - rise) + ", not 0.25 + 0.75 x " + charge);
				helper.assertTrue(paidExactly(before - blood(player), price), "the gaze cost " + (before - blood(player)) + ", not its own " + price);
				helper.assertTrue(gaze.getCooldownTicks() == 20 && coolingFromNow(player, gaze), "the gaze did not start its 20 ticks");
			} finally {
				husk.discard();
				captured.close();
			}
		}).thenSucceed();
	}

	/** A full-charge release lifts, and twelve ticks later slams for six times Mastery. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stareFullReleaseSlams(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze");
		// The slam falls a dozen ticks later, from a caster it finds in the level, as a player in play is.
		captured.joinLevel();
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, 41, () -> heavy(player));
		long[] at = {0L, -1L};
		sequence.thenExecuteAfter(1, () -> {
					release(player);
					at[0] = helper.getLevel().getGameTime();
				})
				.thenWaitUntil(() -> {
					helper.assertTrue(husk.getHealth() < 300.0F, "the slam did not land");
					if (at[1] < 0L) at[1] = helper.getLevel().getGameTime();
				})
				.thenExecute(() -> {
					try {
						helper.assertTrue(at[1] - at[0] == 12L, "the slam fell " + (at[1] - at[0]) + " ticks after the release, not 12");
						float slam = 6.0F * mastery(player);
						helper.assertTrue(Math.abs(300.0F - husk.getHealth() - slam) < 0.01F + slam * 0.005F,
								"the slam struck " + (300.0F - husk.getHealth()) + ", not 6 x Mastery");
					} finally {
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** The stall ends at sixty ticks on a mob, and the same husk is not stared again for forty. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void stareReleasesItsHoldAfterTheCap(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ductilis(player, BLOOD, "deadly_gaze");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 6.5D), 1_000.0D, 1.0D);
		int[] ticks = {0};
		int[] staredAt = {-1};
		List<Integer> staredWhile = new ArrayList<>();
		GameTestSequence sequence = helper.startSequence().thenExecuteAfter(2, () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			pressStaff(player);
			heavy(player);
		});
		sequence = everyTick(sequence, 110, () -> {
			ticks[0]++;
			heavy(player);
			if (DeadlyGazeSculpting.staredId(player) == husk.getId()) {
				if (staredAt[0] < 0) staredAt[0] = ticks[0];
				staredWhile.add(ticks[0]);
			}
		});
		sequence.thenExecuteAfter(1, () -> {
			try {
				helper.assertTrue(staredAt[0] >= 0, "the husk was never stared down");
				int last = staredWhile.get(staredWhile.size() - 1);
				helper.assertTrue(last - staredAt[0] < 60, "the stall ran past its sixty ticks: " + (last - staredAt[0]));
				helper.assertTrue(staredWhile.size() == last - staredAt[0] + 1, "the husk was stared again inside its forty-tick wait");
				release(player);
			} finally {
				husk.discard();
				captured.close();
			}
		}).thenSucceed();
	}
}
