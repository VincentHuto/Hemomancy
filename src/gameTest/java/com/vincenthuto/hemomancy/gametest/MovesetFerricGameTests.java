package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.entity.boss.saint.hemorath.HemorathEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuardRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleFlickRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodNeedleEntity;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronPillar;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronSpike;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricCooldowns;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilMove;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuard;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleFlickStrike;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleVolleyGestureRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleVolleySculpting;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashTapStrike;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3 (Ferric): the needle flick, the lodged needles it leaves, the needle family's quick release
 * and hold, the Magnetism family's pillar, run, forks and accent, the Retort guard and Ferric Recoil. Each school move
 * wakes only when its memory is known, pays its owner, and drops or stands down on short blood. The run is driven in one
 * game tick (each held tick of the dispatcher is one stride), so its travel, bites and forks read the same every run.
 * Needles in flight are real projectiles and are waited on by condition.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetFerricGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final int WINDOW = MovesetTuning.DEFAULT.quickReleaseTicks();

	private MovesetFerricGameTests() {
	}

	// ── Fixtures ──

	/** A still husk standing at {@code feet}, slow to kill. */
	private static Husk husk(GameTestHelper helper, Vec3 feet, double resistance) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(resistance);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static Zombie zombie(GameTestHelper helper, Vec3 feet) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		zombie.setNoAi(true);
		zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		zombie.setHealth(300.0F);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	/** {@code count} needles lodged in {@code body} by {@code player}, each a lone barb. */
	private static void needle(ServerPlayer player, LivingEntity body, int count) {
		for (int i = 0; i < count; i++) LodgedNeedles.lodge(player, body, null);
	}

	/** A Ferric family active (Sanguine Magnetism), its forms as given, and each school owner in {@code known} learned. */
	private static void ferric(ServerPlayer player, double blood, String... known) {
		prepare(player, blood, "sanguine_magnetism", "sanguine_magnetism", "blood_lash", "blood_rush", "venous_cling");
		for (String id : known) learn(player, id);
		holdStaff(player);
	}

	private static void edacious(ServerPlayer player) {
		player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ItemInit.edacious_blood_lust_helm.get()));
		player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ItemInit.edacious_blood_lust_chest.get()));
		player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ItemInit.edacious_blood_lust_legs.get()));
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ItemInit.edacious_blood_lust_boots.get()));
	}

	private static List<BloodNeedleEntity> needles(GameTestHelper helper, Vec3 near) {
		return helper.getLevel().getEntitiesOfClass(BloodNeedleEntity.class, new AABB(near, near).inflate(40.0D));
	}

	/** {@code ticks} of the weapon grip's held heavy, all in this game tick. */
	private static void hold(ServerPlayer player, int ticks) {
		for (int i = 0; i < ticks; i++) heavy(player);
	}

	/** A zombie's {@code amount}-point blow reaching the Retort's stage. */
	private static LivingDamageEvent.Pre blow(ServerPlayer player, LivingEntity striker, float amount) {
		LivingDamageEvent.Pre event = new LivingDamageEvent.Pre(player,
				new DamageContainer(player.damageSources().mobAttack(striker), amount));
		IronRetortGuard.defend(event);
		return event;
	}

	private static void lower(ServerPlayer player) {
		release(player);
		player.setShiftKeyDown(false);
	}

	/** One pulse of {@code id} at {@code base} mL and {@code cadence}: its price after the cost ledger and Temper. */
	private static double pulsePrice(ServerPlayer player, String id, double base, int cadence) {
		BloodManipulation owner = ManipulationInit.getByName(id);
		var charge = TemperCharge.forPulse(player, owner, cadence, base);
		return base * ManipulationCostLedger.collect(player, owner, 1.0D, charge).totalMultiplier();
	}

	/** {@link #pulsePrice} at the default cadence, as a gesture's one priced pulse is paid. */
	private static double gesturePrice(ServerPlayer player, String id, double base) {
		return pulsePrice(player, id, base, VerbSculpting.DEFAULT_CADENCE);
	}

	private static boolean paid(double spent, double price) {
		return Math.abs(spent - price) < 0.01D;
	}


	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static String lightOwner(ServerPlayer player) {
		Optional<LightStrike> light = Moveset.light(player);
		if (light.isEmpty()) return "nothing";
		if (light.get() instanceof NeedleFlickStrike flick) return flick.ownerId();
		if (light.get() instanceof LashTapStrike lash) return lash.ownerId();
		return "another strike";
	}

	// ── The flick ──

	/** With Blood Needle unknown the click is plain blood's whip tap; once known it is the flick. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flickWakesOnlyWithBloodNeedleKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD);
			helper.assertTrue("blood_lash".equals(lightOwner(player)), "an unknown flick did not fall to the whip: " + lightOwner(player));
			learn(player, "blood_needle");
			helper.assertTrue("blood_needle".equals(lightOwner(player)), "a known Blood Needle did not answer the light: " + lightOwner(player));
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.blood_needle.get()::equals).isPresent(),
					"Blood Needle is not named as Ferric's light");
		}
		helper.succeed();
	}

	/** Two clicks in the same tick: one needle, one price, and the second click is taken rather than whipped. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flickOnCooldownDoesNotFallToTheWhip(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "blood_needle");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			double before = blood(player);
			double price = gesturePrice(player, "blood_needle", NeedleFlickRules.PRICE);
			helper.assertTrue(MovesetDispatcher.light(player), "the first click struck nothing");
			double once = blood(player);
			helper.assertTrue(paid(before - once, price), "the flick cost " + (before - once) + ", not 8 mL through Blood Needle");
			helper.assertTrue(FerricCooldowns.readyIn(player, FerricCooldowns.FLICK) == NeedleFlickRules.COOLDOWN_TICKS,
					"the flick's gap is " + FerricCooldowns.readyIn(player, FerricCooldowns.FLICK) + " ticks, not 8");
			helper.assertTrue(MovesetDispatcher.light(player), "the cooling click fell through");
			helper.assertTrue(blood(player) == once, "the cooling click was paid: " + (once - blood(player)));
			helper.assertTrue(needles(helper, stand).size() == 1, "two clicks loosed " + needles(helper, stand).size() + " needles");
			helper.assertTrue(SculptingSessions.current(player) == null, "the cooling click opened a whip");
			needles(helper, stand).forEach(BloodNeedleEntity::discard);
		}
		helper.succeed();
	}

	/** Short of blood the click is taken, says so, and looses nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flickShortOfBloodLoosesNothing(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, 2.0D, "blood_needle");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			helper.assertTrue(MovesetDispatcher.light(player), "a dry click fell through to the whip");
			helper.assertTrue(needles(helper, stand).isEmpty(), "a dry click loosed a needle");
		}
		helper.succeed();
	}

	/** Three flicks on a husk lodge three needles, one a hit, and Lodestone stays one level. */
	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void flickLaysOneNeedleAHit(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ferric(player, BLOOD, "blood_needle");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 8.5D), 1.0D);
		Runnable flick = () -> {
			aim(player, stand, husk.getBoundingBox().getCenter());
			double price = gesturePrice(player, "blood_needle", NeedleFlickRules.PRICE);
			double before = blood(player);
			helper.assertTrue(MovesetDispatcher.light(player), "the flick struck nothing");
			helper.assertTrue(paid(before - blood(player), price), "a flick cost " + (before - blood(player)) + ", not 8 mL through Blood Needle");
		};
		helper.startSequence()
				.thenExecute(flick)
				.thenWaitUntil(() -> helper.assertTrue(LodgedNeedles.count(husk) == 1, "the first flick lodged " + LodgedNeedles.count(husk)))
				.thenExecuteAfter(12, flick)
				.thenWaitUntil(() -> helper.assertTrue(LodgedNeedles.count(husk) == 2, "the second flick lodged " + LodgedNeedles.count(husk)))
				.thenExecuteAfter(12, flick)
				.thenWaitUntil(() -> helper.assertTrue(LodgedNeedles.count(husk) == 3, "the third flick lodged " + LodgedNeedles.count(husk)))
				.thenExecute(() -> {
					try {
						helper.assertTrue(SchoolStates.levels(husk, SchoolState.LODESTONE) == 1, "needles became Lodestone levels");
						helper.assertTrue(husk.getHealth() < 300.0F, "the flicks did not wound");
					} finally {
						husk.discard();
						needles(helper, stand).forEach(BloodNeedleEntity::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── Lodged needles ──

	/** Four needles read three; in a full Edacious set six read five; when Lodestone ends they fall out together. */
	@GameTest(template = EMPTY, timeoutTicks = 220)
	public static void needlesCapByEdaciousAndFallOutTogether(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ferric(player, BLOOD, "blood_needle");
		Husk plain = husk(helper, feet(helper, 6.5D, 6.5D), 1.0D);
		Husk gorged = husk(helper, feet(helper, 14.5D, 6.5D), 1.0D);
		needle(player, plain, 4);
		helper.assertTrue(LodgedNeedles.count(plain) == 3, "four needles read " + LodgedNeedles.count(plain));
		SchoolCombatState.Entry lodestone = SchoolStates.data(plain).get(SchoolState.LODESTONE);
		long laidAt = helper.getLevel().getGameTime();
		helper.assertTrue(lodestone != null && lodestone.expires - laidAt == LodgedNeedleRules.LODESTONE_TICKS,
				"the needles' Lodestone runs " + (lodestone == null ? 0 : lodestone.expires - laidAt) + " ticks, not 160");
		edacious(player);
		needle(player, gorged, 6);
		helper.assertTrue(LodgedNeedles.count(gorged) == 5, "six needles in a full Edacious set read " + LodgedNeedles.count(gorged));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(LodgedNeedles.count(plain) == 0 && !SchoolStates.has(plain, SchoolState.LODESTONE),
						"the needles outlived their Lodestone"))
				.thenExecute(() -> helper.assertTrue(helper.getLevel().getGameTime() - laidAt >= LodgedNeedleRules.LODESTONE_TICKS - 1,
						"the needles fell out after " + (helper.getLevel().getGameTime() - laidAt) + " ticks, before their 160"))
				.thenExecute(() -> {
					plain.discard();
					gorged.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** A Ferric hit that is no needle (the run's bite) refreshes Lodestone and keeps the count. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void otherFerricHitsKeepTheCount(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "blood_needle", "ferric_spikes");
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D), 1.0D);
			needle(player, husk, 3);
			com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.hurt(ManipulationInit.ferric_spikes.get(), player,
					husk, helper.getLevel(), 2.0F, 120, 1);
			helper.assertTrue(LodgedNeedles.count(husk) == 3, "a blade's bite changed the count to " + LodgedNeedles.count(husk));
			husk.discard();
		}
		helper.succeed();
	}

	/** Bare Lodestone (as the Living Axe's field lays it) is no needle: nothing homes on it, Recoil does not shove it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void axeFieldLaysBareLodestone(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "blood_needle", "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D), 1.0D);
			SchoolStates.apply(player, husk, SchoolState.LODESTONE, 40);
			aim(player, stand, husk.getBoundingBox().getCenter());
			helper.assertTrue(SchoolStates.has(husk, SchoolState.LODESTONE) && LodgedNeedles.count(husk) == 0,
					"bare Lodestone carried needles");
			helper.assertTrue(NeedleVolleySculpting.homingTarget(player) == null, "the volley would home on bare Lodestone");
			helper.assertTrue(FerricRecoilMove.read(player, true).kind() != FerricRecoilRules.Kind.SHOVE, "Recoil would shove bare Lodestone");
			husk.discard();
		}
		helper.succeed();
	}

	/** A needle no player loosed (a Will's, a zombie's) wounds and never lodges. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void entityNeedlesNeverLodge(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD);
			Zombie zombie = zombie(helper, feet(helper, 4.5D, 4.5D));
			BloodNeedleEntity needle = BloodNeedleEntity.fromManipulation(helper.getLevel(), zombie, ItemStack.EMPTY);
			needle.setForged(true);
			player.hurt(player.damageSources().arrow(needle, zombie), 2.0F);
			helper.assertTrue(LodgedNeedles.count(player) == 0, "a creature's needle lodged");
			zombie.discard();
		}
		helper.succeed();
	}

	/** Five needles are not five levels: Lodestone reads one, and ending it ends the needles with it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void needlesAreNotLevels(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD);
			edacious(player);
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D), 1.0D);
			needle(player, husk, 5);
			helper.assertTrue(LodgedNeedles.count(husk) == 5, "five needles read " + LodgedNeedles.count(husk));
			helper.assertTrue(SchoolStates.levels(husk, SchoolState.LODESTONE) == 1,
					"five needles read as " + SchoolStates.levels(husk, SchoolState.LODESTONE) + " levels");
			SchoolStates.clear(husk, SchoolState.LODESTONE);
			helper.assertTrue(LodgedNeedles.count(husk) == 0, "the needles outlived their Lodestone");
			husk.discard();
		}
		helper.succeed();
	}

	// ── The needle family ──

	/** A quick release fires five needles through Blood Needle; with the Fan chosen, seven through the Fan. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void quickReleaseFiresTheBurstOrTheChosenFan(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "blood_needle", "blood_needle");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
		// The second hold a tick later: a hold opens on its first paid pulse, which waits out the cadence since the
		// player's last pulse (SculptingDispatcher), and no player lets go and presses again inside one tick.
		helper.startSequence()
				.thenExecute(() -> {
					double before = blood(player);
					double price = gesturePrice(player, "blood_needle", NeedleVolleyGestureRules.BURST_PRICE);
					hold(player, WINDOW - 2);
					release(player);
					helper.assertTrue(needles(helper, stand).size() == NeedleVolleyGestureRules.BURST_NEEDLES,
							"the quick release loosed " + needles(helper, stand).size() + " needles");
					helper.assertTrue(paid(before - blood(player), price), "the burst cost " + (before - blood(player)) + ", not 50 mL through Blood Needle");
					helper.assertTrue(FerricCooldowns.readyIn(player, FerricCooldowns.BURST) == NeedleVolleyGestureRules.GESTURE_COOLDOWN_TICKS,
							"the burst's cooldown is " + FerricCooldowns.readyIn(player, FerricCooldowns.BURST) + ", not 40");
					needles(helper, stand).forEach(BloodNeedleEntity::discard);
				})
				.thenIdle(1)
				.thenExecute(() -> {
					try {
						FerricCooldowns.logout(player);
						learn(player, "blood_needle_fan");
						HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant("blood_needle", "blood_needle_fan");
						double fan = blood(player);
						double price = gesturePrice(player, "blood_needle_fan", NeedleVolleyGestureRules.FAN_PRICE);
						hold(player, WINDOW - 2);
						release(player);
						helper.assertTrue(needles(helper, stand).size() == NeedleVolleyGestureRules.FAN_NEEDLES,
								"the chosen Fan loosed " + needles(helper, stand).size() + " needles");
						helper.assertTrue(paid(fan - blood(player), price), "the fan cost " + (fan - blood(player)) + ", not 60 mL through the Fan");
					} finally {
						needles(helper, stand).forEach(BloodNeedleEntity::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A quick release forms no needle first and pays no hold pulse: only the burst. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void quickReleaseFormsNoNeedleFirst(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			double before = blood(player);
			hold(player, WINDOW - 1);
			helper.assertTrue(NeedleVolleySculpting.hovering(player) == 0, "a needle formed inside the quick-release window");
			helper.assertTrue(blood(player) == before, "the window was paid for: " + (before - blood(player)));
			release(player);
			helper.assertTrue(needles(helper, stand).size() == NeedleVolleyGestureRules.BURST_NEEDLES, "the tap was not the burst");
			needles(helper, stand).forEach(BloodNeedleEntity::discard);
		}
		helper.succeed();
	}

	/** Before the Lance the hold forms plain needles at the window, no pierce; its release looses them. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void heldNeedlesBeforeLanceArePlain(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			double before = blood(player);
			double price = pulsePrice(player, "blood_needle", NeedleVolleyGestureRules.HOLD_PRICE, NeedleVolleyGestureRules.HOLD_CADENCE);
			hold(player, WINDOW);
			helper.assertTrue(NeedleVolleySculpting.hovering(player) == 1, "the first needle did not form at the window");
			helper.assertTrue(paid(before - blood(player), price), "the first held needle cost " + (before - blood(player)) + ", not 17.5 mL");
			release(player);
			List<BloodNeedleEntity> loosed = needles(helper, stand);
			helper.assertTrue(loosed.size() == 1 && loosed.getFirst().getPierceLevel() == 0, "the plain hold's needle pierces");
			helper.assertTrue(Math.abs(loosed.getFirst().getBaseDamage() - NeedleVolleyGestureRules.PLAIN_BASE) < 1.0E-6D,
					"the plain hold's needle is not base " + NeedleVolleyGestureRules.PLAIN_BASE + ": " + loosed.getFirst().getBaseDamage());
			loosed.forEach(BloodNeedleEntity::discard);
		}
		helper.succeed();
	}

	/** With the Lance the hold's needles are barbed and pierce three. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void heldNeedlesWithLanceArePiercing(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			learn(player, "blood_needle_lance");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			hold(player, WINDOW + NeedleVolleyGestureRules.HOLD_CADENCE);
			helper.assertTrue(NeedleVolleySculpting.hovering(player) == 2, "a pulse past the window did not form a second needle");
			release(player);
			List<BloodNeedleEntity> loosed = needles(helper, stand);
			helper.assertTrue(loosed.size() == 2 && loosed.stream().allMatch(n -> n.getPierceLevel() == NeedleVolleyGestureRules.LANCE_PIERCE),
					"the Lance hold's needles do not pierce three");
			loosed.forEach(BloodNeedleEntity::discard);
		}
		helper.succeed();
	}

	/** A needled husk a few degrees off the aim is the volley's homing target; the unneedled one beside it is not. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void volleySeeksANeedledBody(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_needle", "blood_needle");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk bare = husk(helper, feet(helper, 10.5D, 2.5D), 1.0D);
			Husk needled = husk(helper, feet(helper, 11.5D, 2.5D), 1.0D);
			needle(player, needled, 1);
			aim(player, stand, bare.getBoundingBox().getCenter());
			helper.assertTrue(NeedleVolleySculpting.homingTarget(player) == needled, "the volley does not seek the needled husk");
			bare.discard();
			needled.discard();
		}
		helper.succeed();
	}

	/** A full Lance volley pins a needled husk longer: Slowness for 20 ticks and 5 a needle in it. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void fullLanceVolleyPinsLongerPerNeedle(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "blood_needle", "blood_needle");
		learn(player, "blood_needle_lance");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 7.5D), 1.0D);
		needle(player, husk, 2);
		aim(player, stand, husk.getBoundingBox().getCenter());
		hold(player, WINDOW + 5 * NeedleVolleyGestureRules.HOLD_CADENCE);
		helper.assertTrue(NeedleVolleySculpting.hovering(player) == NeedleVolleyGestureRules.MAX_NEEDLES, "the volley did not fill");
		release(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the volley did not pin"))
				.thenExecute(() -> {
					try {
						int duration = husk.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration();
						int needled = LodgedNeedles.count(husk);
						helper.assertTrue(needled >= 2, "the pin spent needles: " + needled);
						// The volley lodges one needle a body before its pin is read, so the pin reads 2 or 3 needles.
						int least = LodgedNeedleRules.lancePinTicks(2), most = LodgedNeedleRules.lancePinTicks(needled);
						helper.assertTrue(duration >= least - 1 && duration <= most,
								"a body with " + needled + " needles was pinned " + duration + " ticks, not 20 + 5 a needle");
					} finally {
						husk.discard();
						needles(helper, stand).forEach(BloodNeedleEntity::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── The Magnetism family ──

	private static List<EntityIronPillar> pillars(GameTestHelper helper, Vec3 near) {
		return helper.getLevel().getEntitiesOfClass(EntityIronPillar.class, new AABB(near, near).inflate(24.0D));
	}

	/** Spikes unknown: the whole heavy is the pillar, raised on release at any hold length, and nothing runs. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void magnetismHoldBeforeSpikesRaisesThePillar(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 6)).add(0.0D, 0.5D, 0.0D));
			hold(player, 30);
			helper.assertTrue(FerricRunSculpting.at(player) == null, "a run started with Spikes unknown");
			release(player);
			helper.assertTrue(pillars(helper, stand).size() == 1, "the release raised " + pillars(helper, stand).size() + " pillars");
			pillars(helper, stand).forEach(EntityIronPillar::discard);
		}
		helper.succeed();
	}

	/** Spikes unlocked: a quick release raises the pillar and pays Sanguine Magnetism. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void magnetismQuickReleaseRaisesThePillar(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			learn(player, "ferric_spikes");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 6)).add(0.0D, 0.5D, 0.0D));
			double before = blood(player);
			double price = gesturePrice(player, "sanguine_magnetism", FerricRunRules.PILLAR_PRICE);
			hold(player, WINDOW - 2);
			release(player);
			helper.assertTrue(pillars(helper, stand).size() == 1, "the tap raised " + pillars(helper, stand).size() + " pillars");
			helper.assertTrue(paid(before - blood(player), price), "the pillar cost " + (before - blood(player)) + ", not 385 mL");
			helper.assertTrue(FerricCooldowns.readyIn(player, FerricCooldowns.PILLAR) == FerricRunRules.PILLAR_COOLDOWN_TICKS,
					"the pillar's cooldown is " + FerricCooldowns.readyIn(player, FerricCooldowns.PILLAR) + ", not 140");
			pillars(helper, stand).forEach(EntityIronPillar::discard);
		}
		helper.succeed();
	}

	/** The run turns onto a needled husk; its bite wounds and lays Lodestone, and the husk has not moved. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void runSeeksANeedledBodyAndLeavesItStanding(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			learn(player, "ferric_spikes");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 12.0D, 8.5D), 0.0D);
			needle(player, husk, 3);
			Vec3 placed = husk.position();
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 2)).add(0.0D, 0.5D, 0.0D));
			hold(player, WINDOW + 14);
			helper.assertTrue(landed(player, husk, "ferric_spikes", lost(husk), FerricRunRules.BITE_DAMAGE),
					"the run's bite on the needled husk dealt " + lost(husk) + ", not 3 x mastery");
			helper.assertTrue(SchoolStates.has(husk, SchoolState.LODESTONE), "the bite laid no Lodestone");
			helper.assertTrue(husk.getDeltaMovement().horizontalDistance() < 1.0E-6D && husk.position().distanceTo(placed) < 1.0E-6D,
					"the bite moved the husk");
			release(player);
			husk.discard();
		}
		helper.succeed();
	}

	/**
	 * Husk A with three needles, B and C with one each near A, D with none: the bite on A sends two forks, A keeps one
	 * needle, B and C are each bitten once and keep their needle, D is untouched, and nobody moved.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void runForksThroughTheIron(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			learn(player, "ferric_spikes");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk a = husk(helper, feet(helper, 10.5D, 9.5D), 0.0D);
			Husk b = husk(helper, feet(helper, 6.5D, 8.5D), 0.0D);
			Husk c = husk(helper, feet(helper, 14.5D, 8.5D), 0.0D);
			// D inside the fork's 6 blocks of A but past Lodestone's conductive arc (5 blocks) from A, B and C, so only a fork
			// could reach it.
			Husk d = husk(helper, feet(helper, 10.5D, 3.9D), 0.0D);
			needle(player, a, 3);
			needle(player, b, 1);
			needle(player, c, 1);
			List<Vec3> placed = List.of(a.position(), b.position(), c.position(), d.position());
			aim(player, stand, a.getBoundingBox().getCenter().add(0.0D, -1.0D, 0.0D));
			for (int i = 0; i < WINDOW + 40 && FerricRunSculpting.forksLaunched(player) == 0; i++) heavy(player);
			helper.assertTrue(FerricRunSculpting.forksLaunched(player) == 2, "the bite on A sent " + FerricRunSculpting.forksLaunched(player) + " forks");
			helper.assertTrue(LodgedNeedles.count(a) == 1, "A kept " + LodgedNeedles.count(a) + " needles, not one");
			aim(player, stand, stand.add(0.0D, 1.6D, 10.0D));
			hold(player, FerricRunRules.FORK_LIFE);
			helper.assertTrue(landed(player, b, "ferric_spikes", lost(b), FerricRunRules.BITE_DAMAGE) && landed(player, c, "ferric_spikes", lost(c), FerricRunRules.BITE_DAMAGE),
					"a fork did not bite its target once for 3 x mastery: " + lost(b) + ", " + lost(c));
			helper.assertTrue(SchoolStates.has(b, SchoolState.LODESTONE) && SchoolStates.has(c, SchoolState.LODESTONE), "a fork's bite laid no Lodestone");
			helper.assertTrue(LodgedNeedles.count(b) == 1 && LodgedNeedles.count(c) == 1, "a fork's bite took a needle");
			helper.assertTrue(d.getHealth() == 300.0F, "the unneedled husk was bitten");
			List<Husk> husks = List.of(a, b, c, d);
			for (int i = 0; i < husks.size(); i++) {
				helper.assertTrue(husks.get(i).position().distanceTo(placed.get(i)) < 1.0E-6D, "a bite moved husk " + i);
			}
			release(player);
			husks.forEach(Husk::discard);
		}
		helper.succeed();
	}

	/**
	 * A husk with two needles standing against the quick-release pillar is pinned there 20 ticks (10 a needle), its
	 * needles spent as it is pinned; when the pillar expires it is crushed for 4, 6 on Lodestone, x mastery.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void pillarPinsANeedledBodyPerNeedle(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 6)).add(0.0D, 0.5D, 0.0D));
		hold(player, WINDOW - 2);
		release(player);
		List<EntityIronPillar> raised = pillars(helper, stand);
		helper.assertTrue(raised.size() == 1, "the release raised " + raised.size() + " pillars");
		EntityIronPillar pillar = raised.getFirst();
		// Against the iron: inside the pin's 1.3 of the pillar's axis. A still husk is not moved by the pull, so it stays.
		Husk husk = husk(helper, pillar.position().add(0.9D, 0.0D, 0.0D), 0.0D);
		needle(player, husk, 2);
		long[] pinnedFor = {-1L};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pillar.pinnedUntil(husk) >= 0L, "the needled husk against the pillar was not pinned"))
				.thenExecute(() -> {
					pinnedFor[0] = pillar.pinnedUntil(husk) - helper.getLevel().getGameTime();
					helper.assertTrue(pinnedFor[0] >= LodgedNeedleRules.pinTicks(2) - 1 && pinnedFor[0] <= LodgedNeedleRules.pinTicks(2),
							"two needles pinned the husk " + pinnedFor[0] + " ticks, not 20");
					helper.assertTrue(LodgedNeedles.count(husk) == 0, "the pin left " + LodgedNeedles.count(husk) + " needles in the husk");
					helper.assertTrue(SchoolStates.has(husk, SchoolState.LODESTONE), "the pin ended the husk's Lodestone");
				})
				.thenWaitUntil(() -> helper.assertTrue(!pillar.isAlive(), "the pillar has not expired"))
				.thenExecute(() -> {
					try {
						helper.assertTrue(landed(player, husk, "sanguine_magnetism", lost(husk), EntityIronPillar.CRUSH_DAMAGE + EntityIronPillar.CRUSH_LODESTONE_BONUS),
								"the expiring pillar crushed the Lodestoned husk for " + lost(husk) + ", not 6 x mastery");
					} finally {
						husk.discard();
						pillars(helper, stand).forEach(EntityIronPillar::discard);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/**
	 * Only the main head forks: A (one needle) sends its fork to B (three needles); B, bitten by that fork, sends none to E
	 * (needled, inside the fork radius of B, past it from A), and E is untouched. When the main head itself reaches B, B
	 * forks to E.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void forksNeverFork(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
		learn(player, "ferric_spikes");
		holdStaff(player);
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk a = husk(helper, feet(helper, 10.5D, 9.5D), 0.0D);
		Husk b = husk(helper, feet(helper, 6.5D, 8.5D), 0.0D);
		// E inside the fork's 6 blocks of B, past them from A, and past Lodestone's 5-block conductive arc from both.
		Husk e = husk(helper, feet(helper, 1.0D, 8.5D), 0.0D);
		needle(player, a, 1);
		needle(player, b, 3);
		needle(player, e, 1);
		Vec3 near = feet(helper, 6.5D, 12.5D);
		helper.startSequence()
				.thenExecute(() -> {
					aim(player, stand, a.getBoundingBox().getCenter().add(0.0D, -1.0D, 0.0D));
					for (int i = 0; i < WINDOW + 40 && FerricRunSculpting.forksLaunched(player) == 0; i++) heavy(player);
					helper.assertTrue(FerricRunSculpting.forksLaunched(player) == 1,
							"the bite on A sent " + FerricRunSculpting.forksLaunched(player) + " forks");
					// The head turned off along the lane, away from B, while A's fork crosses to B and bites it.
					aim(player, stand, stand.add(0.0D, 1.6D, 10.0D));
					hold(player, FerricRunRules.FORK_LIFE);
					helper.assertTrue(landed(player, b, "ferric_spikes", lost(b), FerricRunRules.BITE_DAMAGE), "A's fork did not bite B: " + lost(b));
					helper.assertTrue(FerricRunSculpting.forksLaunched(player) == 1,
							"a fork's bite on B forked: " + FerricRunSculpting.forksLaunched(player));
					helper.assertTrue(LodgedNeedles.count(b) == 3, "a fork's bite took B's needles: " + LodgedNeedles.count(b));
					helper.assertTrue(e.getHealth() == 300.0F, "E was bitten before the main head reached B");
					release(player);
				})
				// A new hold opens once a pulse's cadence has passed since the last one.
				.thenIdle(FerricRunRules.RUN_CADENCE + 1)
				.thenExecute(() -> {
					// A new run whose own head reaches B: now B forks, and the fork bites E.
					aim(player, near, b.getBoundingBox().getCenter().add(0.0D, -1.0D, 0.0D));
					for (int i = 0; i < WINDOW + 40 && FerricRunSculpting.forksLaunched(player) == 0; i++) heavy(player);
					helper.assertTrue(FerricRunSculpting.forksLaunched(player) == 1, "the main head's bite on B sent "
							+ FerricRunSculpting.forksLaunched(player) + " forks, not one to E");
					aim(player, near, near.add(10.0D, 1.6D, 0.0D));
					hold(player, FerricRunRules.FORK_LIFE);
					helper.assertTrue(lost(e) > 0.0F, "the fork the main head sent from B never bit E");
				})
				.thenExecute(() -> {
					release(player);
					List.of(a, b, e).forEach(Husk::discard);
					captured.close();
				})
				.thenSucceed();
	}

	/** A fork whose target flees past its leash sinks: the target takes nothing and the spent needle is not returned. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void forkSinksWhenItsTargetFlees(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			learn(player, "ferric_spikes");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk a = husk(helper, feet(helper, 10.5D, 9.5D), 0.0D);
			Husk b = husk(helper, feet(helper, 6.5D, 6.5D), 0.0D);
			needle(player, a, 1);
			needle(player, b, 1);
			aim(player, stand, a.getBoundingBox().getCenter().add(0.0D, -1.0D, 0.0D));
			for (int i = 0; i < WINDOW + 40 && FerricRunSculpting.forksLaunched(player) == 0; i++) heavy(player);
			helper.assertTrue(FerricRunSculpting.forksLaunched(player) == 1, "no fork left A");
			b.teleportTo(b.getX() + 16.0D, b.getY(), b.getZ());
			hold(player, 2);
			helper.assertTrue(FerricRunSculpting.forks(player) == 0, "the fork chased a target that fled");
			helper.assertTrue(b.getHealth() == 300.0F, "the fled husk was bitten");
			helper.assertTrue(LodgedNeedles.count(a) == 0, "A's spent needle came back");
			release(player);
			a.discard();
			b.discard();
		}
		helper.succeed();
	}

	/** The accent stands three blades and one more under each needled husk near the head, throwing each up. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void runAccentThrowsEachNeedledBody(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "sanguine_magnetism", "sanguine_magnetism");
			learn(player, "ferric_spikes");
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 11)).add(0.0D, 0.5D, 0.0D));
			hold(player, WINDOW + 2);
			Vec3 run = FerricRunSculpting.at(player);
			helper.assertTrue(run != null, "no run started");
			List<Husk> husks = List.of(husk(helper, run.add(3.0D, 0.0D, -2.0D), 0.0D), husk(helper, run.add(-3.0D, 0.0D, -2.0D), 0.0D),
					husk(helper, run.add(0.0D, 0.0D, -4.0D), 0.0D));
			for (int i = 0; i < husks.size(); i++) needle(player, husks.get(i), i + 1);
			var sculpting = Moveset.held(player, MovesetSlot.HEAVY).orElseThrow().sculpting();
			helper.assertTrue(sculpting.accent(player), "the accent was refused");
			for (int i = 0; i < husks.size(); i++) {
				Husk husk = husks.get(i);
				helper.assertTrue(Math.abs(husk.getDeltaMovement().y - LodgedNeedleRules.throwSpeed(i + 1)) < 0.05D,
						"a husk with " + (i + 1) + " needles was thrown " + husk.getDeltaMovement() + ", not 0.4 + 0.1 a needle up");
				helper.assertTrue(LodgedNeedles.count(husk) == 0, "a thrown husk kept its needles");
			}
			List<EntityIronSpike> blades = helper.getLevel().getEntitiesOfClass(EntityIronSpike.class, new AABB(run, run).inflate(8.0D));
			helper.assertTrue(blades.size() == FerricRunRules.ERUPTION_BLADES + husks.size(), "the accent raised " + blades.size() + " blades");
			blades.forEach(EntityIronSpike::discard);
			husks.forEach(Husk::discard);
		}
		helper.succeed();
	}

	/** Magnetism active and Iron Retort known: the guard is the Retort; no family kit guards. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void magnetismFamilyGuardsWithTheRetort(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort", "ferric_rampart");
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(selected -> selected.manipulation().getName())
					.filter("iron_retort"::equals).isPresent(), "the Magnetism family's guard is not the Retort");
			helper.assertTrue(ManipulationInit.ferric_rampart.get().getKit().isEmpty(), "Ferric Rampart still carries a kit");
			helper.assertTrue(ManipulationInit.sanguine_magnetism.get().getKit().flatMap(kit -> kit.held(MovesetSlot.GUARD)).isEmpty(),
					"the Magnetism family keeps a guard of its own");
		}
		helper.succeed();
	}

	/** Ferric Rampart is an R cast only: no kit of its own, no guard in its family, and a sneaking hold raises nothing of it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rampartIsAPinOnly(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_rampart");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
			helper.assertTrue(Moveset.slotsOf(ManipulationInit.ferric_rampart.get()).isEmpty(), "Ferric Rampart still fills a slot: "
					+ Moveset.slotsOf(ManipulationInit.ferric_rampart.get()));
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(!"ferric_rampart".equals(sessionOf(player)) && GuardService.hasSession(player),
					"the sneaking hold raised iron instead of the plain block: " + sessionOf(player));
			lower(player);
		}
		helper.succeed();
	}

	/** Magnetism active, the needle family not carried: the flick, the Retort and Recoil all answer. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolMovesAnswerForTheMagnetismFamily(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "blood_needle", "iron_retort", "ferric_recoil");
			helper.assertTrue("blood_needle".equals(lightOwner(player)), "the light is not the flick: " + lightOwner(player));
			helper.assertTrue(Moveset.answering(player, MovesetSlot.GUARD).filter(ManipulationInit.iron_retort.get()::equals).isPresent(),
					"the guard is not the Retort");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof FerricRecoilMove).isPresent(), "the movement is not Recoil");
		}
		helper.succeed();
	}

	/** With the Living Axe flicked out of a Ferric moveset, the guard and the movement are Ferric's school moves. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void axeFormTakesTheRetortGuardAndRecoil(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "conjure_axe", "conjure_axe", "blood_rush");
			learn(player, "iron_retort");
			learn(player, "ferric_recoil");
			MovesetFixtures.cradle(player, com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.FERRIC, "");
			player.getInventory().selected = 0;
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_staff.get()));
			helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.press(player), "G did not flick the Axe out");
			helper.assertTrue(Moveset.formOut(player), "the axe is not a weapon form");
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(selected -> selected.manipulation().getName())
					.filter("iron_retort"::equals).isPresent(), "the axe's guard is not the Retort");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof FerricRecoilMove).isPresent(),
					"the axe's movement is not Recoil");
		}
		helper.succeed();
	}

	// ── The Retort guard ──

	/** Raised on a zombie: a blow is cut 0.30 with no needles, 0.54 with two, and each turned blow barbs it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardCutsMorePerNeedleAndBarbs(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Zombie zombie = zombie(helper, feet(helper, 10.5D, 10.5D));
			aim(player, stand, zombie.getBoundingBox().getCenter());
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(IronRetortGuard.raised(player), "the sneaking hold aimed at a zombie raised no Retort: " + sessionOf(player));
			helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in while the Retort claimed");
			double before = blood(player);
			double price = gesturePrice(player, "iron_retort", IronRetortGuardRules.TURN_PRICE);
			LivingDamageEvent.Pre first = blow(player, zombie, 10.0F);
			helper.assertTrue(Math.abs(first.getNewDamage() - 7.0F) < 1.0E-3F, "a bare striker's blow landed " + first.getNewDamage());
			helper.assertTrue(LodgedNeedles.count(zombie) == 1, "the turned blow barbed nothing");
			helper.assertTrue(paid(before - blood(player), price), "the turned blow cost " + (before - blood(player)) + ", not 12 mL through Iron Retort");
			needle(player, zombie, 1);
			LivingDamageEvent.Pre second = blow(player, zombie, 10.0F);
			helper.assertTrue(Math.abs(second.getNewDamage() - 4.6F) < 1.0E-3F, "a two-needle striker's blow landed " + second.getNewDamage());
			helper.assertTrue(LodgedNeedles.count(zombie) == 3, "the second barb did not lodge");
			lower(player);
			zombie.discard();
		}
		helper.succeed();
	}

	/** A striker at the cap is repelled: the blow lands as nothing, its needles burst out of it, and it is hurt. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardRepelsAtTheCap(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Zombie zombie = zombie(helper, feet(helper, 10.5D, 10.5D));
			aim(player, stand, zombie.getBoundingBox().getCenter());
			raiseGuard(player);
			useTick(player);
			needle(player, zombie, 3);
			LivingDamageEvent.Pre event = blow(player, zombie, 10.0F);
			helper.assertTrue(event.getNewDamage() == 0.0F, "a capped striker's blow landed " + event.getNewDamage());
			helper.assertTrue(LodgedNeedles.count(zombie) == 0, "the repel left needles in the striker");
			helper.assertTrue(landed(player, zombie, "iron_retort", lost(zombie), 3 * IronRetortGuardRules.REPEL_DAMAGE_PER_NEEDLE),
					"three needles bursting out dealt " + lost(zombie) + ", not 4.5 x mastery");
			Vec3 away = zombie.position().subtract(player.position());
			helper.assertTrue(new Vec3(zombie.getDeltaMovement().x, 0.0D, zombie.getDeltaMovement().z).dot(away.normalize()) > 0.5D,
					"the repelled striker was not thrown back: " + zombie.getDeltaMovement());
			lower(player);
			zombie.discard();
		}
		helper.succeed();
	}

	/** In a full Edacious set the cap is five: a striker at four is cut, one at five is repelled and takes 7.5. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardRepelsAtTheEdaciousCap(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort");
			edacious(player);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Zombie zombie = zombie(helper, feet(helper, 10.5D, 10.5D));
			aim(player, stand, zombie.getBoundingBox().getCenter());
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(IronRetortGuard.raised(player), "the Retort did not rise in the Edacious set");
			needle(player, zombie, 3);
			LivingDamageEvent.Pre cut = blow(player, zombie, 10.0F);
			helper.assertTrue(Math.abs(cut.getNewDamage() - 10.0F * (1.0F - (float) IronRetortGuardRules.CUT_MAX)) < 1.0E-3F,
					"a three-needle striker under a cap of five was not cut 0.66: " + cut.getNewDamage());
			helper.assertTrue(LodgedNeedles.count(zombie) == 4, "the cut blow did not barb a fourth needle");
			needle(player, zombie, 1);
			helper.assertTrue(LodgedNeedles.count(zombie) == LodgedNeedleRules.RAISED_CAP, "the striker does not carry five needles");
			float before = zombie.getHealth();
			LivingDamageEvent.Pre event = blow(player, zombie, 10.0F);
			helper.assertTrue(event.getNewDamage() == 0.0F, "a striker at the Edacious cap landed " + event.getNewDamage());
			helper.assertTrue(LodgedNeedles.count(zombie) == 0, "the repel left needles in the striker");
			// A full Edacious set's Gorge (SS-4) bites harder on the striker's Lodestone, depth 1, as on any direct hit.
			helper.assertTrue(landed(player, zombie, "iron_retort", before - zombie.getHealth(),
							LodgedNeedleRules.RAISED_CAP * IronRetortGuardRules.REPEL_DAMAGE_PER_NEEDLE * SchoolStateRules.gorgeMultiplier(1)),
					"five needles bursting out dealt " + (before - zombie.getHealth()) + ", not 7.5 x mastery under the Gorge");
			lower(player);
			zombie.discard();
		}
		helper.succeed();
	}

	/** A skeleton's arrow into a raised Retort meets only the plain block's rule: it is halved. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardHalvesFrontalArrows(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Skeleton skeleton = EntityType.SKELETON.create(helper.getLevel());
			skeleton.moveTo(stand.x, stand.y, stand.z - 3.0D, 0.0F, 0.0F);
			skeleton.setNoAi(true);
			helper.getLevel().addFreshEntity(skeleton);
			aim(player, stand, skeleton.getBoundingBox().getCenter());
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(IronRetortGuard.raised(player), "the Retort did not rise on the skeleton");
			Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
			arrow.setOwner(skeleton);
			arrow.setPos(stand.x, stand.y + 1.4D, stand.z - 1.0D);
			arrow.setDeltaMovement(0.0D, 0.0D, 1.5D);
			LivingDamageEvent.Pre event = new LivingDamageEvent.Pre(player,
					new DamageContainer(player.damageSources().arrow(arrow, skeleton), 8.0F));
			IronRetortGuard.defend(event);
			helper.assertTrue(Math.abs(event.getNewDamage() - 8.0F * (1.0F - (float) MovesetTuning.get().guardBlockShare())) < 1.0E-3F,
					"the arrow was not halved: " + event.getNewDamage());
			lower(player);
			skeleton.discard();
		}
		helper.succeed();
	}

	/** Aimed at the air the Retort claims nothing and the plain block stands in. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardFallsToThePlainBlock(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "iron_retort");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 6.0D, -2.0D));
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(!IronRetortGuard.raised(player), "the Retort rose on the air");
			helper.assertTrue(GuardService.hasSession(player) && GuardService.guarding(player), "the plain block did not stand in");
			lower(player);
		}
		helper.succeed();
	}

	/** A turned blow it cannot pay for lowers the Retort; the blow lands whole and the plain block takes the hold. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void retortGuardDropsToPlainWhenShort(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, 9.0D, "iron_retort");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Zombie zombie = zombie(helper, feet(helper, 10.5D, 10.5D));
			aim(player, stand, zombie.getBoundingBox().getCenter());
			raiseGuard(player);
			useTick(player);
			helper.assertTrue(IronRetortGuard.raised(player), "the Retort did not rise on 9 mL");
			LivingDamageEvent.Pre event = blow(player, zombie, 10.0F);
			helper.assertTrue(event.getNewDamage() == 10.0F, "an unpaid Retort still cut the blow: " + event.getNewDamage());
			helper.assertTrue(!IronRetortGuard.raised(player) && MovesetHolds.stoodDown(player), "the Retort outlived an unpaid blow");
			useTick(player);
			helper.assertTrue(GuardService.hasSession(player), "the plain block did not take the rest of the hold");
			lower(player);
			zombie.discard();
		}
		helper.succeed();
	}

	// ── Ferric Recoil ──

	/** A stone wall across x 8..12 at z 4, three high: its south face is at z 5. */
	private static void wall(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 8; x <= 12; x++) {
			for (int y = 1; y <= 3; y++) level.setBlock(at(helper, x, y, 4), Blocks.STONE.defaultBlockState(), 2);
		}
	}

	private static Vec3 wallFace(GameTestHelper helper) {
		BlockPos block = at(helper, 10, 2, 4);
		return new Vec3(block.getX() + 0.5D, block.getY() + 0.6D, block.getZ() + 1.0D);
	}

	/** Running at a wall three blocks off: the speed into it is mirrored out, paid through Ferric Recoil. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilBanksOffAWall(GameTestHelper helper) {
		clear(helper);
		wall(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 7.5D);
			aim(player, stand, wallFace(helper));
			player.setDeltaMovement(0.1D, 0.0D, -0.5D);
			double before = blood(player);
			double price = gesturePrice(player, "ferric_recoil", FerricRecoilRules.PRICE);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D), MoveStrike.Prediction.NONE);
			Vec3 after = player.getDeltaMovement();
			helper.assertTrue(after.z > 0.5D, "the speed into the wall was not mirrored out: " + after);
			helper.assertTrue(Math.abs(after.x - 0.1D) < 1.0E-6D, "the speed along the wall was not kept: " + after);
			helper.assertTrue(paid(before - blood(player), price), "the bank cost " + (before - blood(player)) + ", not 30 mL through Ferric Recoil");
			helper.assertTrue(FerricCooldowns.readyIn(player, FerricCooldowns.RECOIL) == FerricRecoilRules.COOLDOWN_TICKS,
					"Recoil's cooldown is " + FerricCooldowns.readyIn(player, FerricCooldowns.RECOIL) + ", not its own 16");
		}
		helper.succeed();
	}

	/** Against the wall, key pressed and held: the plain rush answers, then the cling latches; Recoil pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilAtATouchedWallRushesAndClings(GameTestHelper helper) {
		clear(helper);
		wall(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 5.31D);
			aim(player, stand, wallFace(helper));
			helper.assertTrue(FerricRecoilMove.read(player, true).kind() == FerricRecoilRules.Kind.NONE, "a touched wall was kicked");
			var recoil = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(ManipulationInit.ferric_recoil.get());
			double practice = recoil.getXp();
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D), MoveStrike.Prediction.NONE);
			helper.assertTrue(FerricCooldowns.ready(player, FerricCooldowns.RECOIL), "Recoil answered a touched wall");
			helper.assertTrue(recoil.getXp() == practice, "a touched wall was paid through Ferric Recoil");
			helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not answer");
			aim(player, stand, wallFace(helper));
			MoveService.latch(player);
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the held key did not cling");
			MoveService.release(player);
		}
		helper.succeed();
	}

	/** Standing and aiming down is the plain rush; falling and aiming down brakes the fall. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilOffTheFloorOnlyWhileAirborne(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 7.5D);
			Vec3 floor = Vec3.atCenterOf(at(helper, 10, 0, 7)).add(0.0D, 0.5D, 0.0D);
			aim(player, stand, floor);
			player.setOnGround(true);
			helper.assertTrue(FerricRecoilMove.read(player, true).kind() == FerricRecoilRules.Kind.NONE, "a standing caster kicked off the floor");

			Vec3 air = stand.add(0.0D, 2.0D, 0.0D);
			aim(player, air, floor);
			player.setOnGround(false);
			player.fallDistance = 10.0F;
			player.setDeltaMovement(0.0D, -1.2D, 0.0D);
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
			helper.assertTrue(player.fallDistance == 0.0F, "the brake left the fall: " + player.fallDistance);
			helper.assertTrue(player.getDeltaMovement().y > 0.0D, "the brake did not lift: " + player.getDeltaMovement());
		}
		helper.succeed();
	}

	/** A needled husk in the crosshair: both pushed apart, one needle spent, no damage. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilShovesANeedledBodyAndSpendsOne(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 8.5D), 0.0D);
			needle(player, husk, 2);
			aim(player, stand, husk.getBoundingBox().getCenter());
			float health = husk.getHealth();
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
			helper.assertTrue(Math.abs(player.getDeltaMovement().horizontalDistance() - FerricRecoilRules.SHOVE_BACK) < 0.05D
					&& player.getDeltaMovement().z > 0.0D, "the caster was not pushed back 1.0: " + player.getDeltaMovement());
			double shove = FerricRecoilRules.BODY_BASE + FerricRecoilRules.BODY_PER_NEEDLE * 2;
			helper.assertTrue(Math.abs(husk.getDeltaMovement().horizontalDistance() - shove) < 0.05D && husk.getDeltaMovement().z < 0.0D,
					"the two-needle husk was not shoved 0.74 along the look: " + husk.getDeltaMovement());
			helper.assertTrue(LodgedNeedles.count(husk) == 1, "the shove spent " + (2 - LodgedNeedles.count(husk)) + " needles");
			helper.assertTrue(husk.getHealth() == health, "the shove hurt the husk");
			husk.discard();
		}
		helper.succeed();
	}

	/** Nothing to push off: the plain rush answers and Recoil pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilWithNothingInReachRushesPlainly(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "ferric_recoil");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -12.0D));
			double before = blood(player);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D), MoveStrike.Prediction.NONE);
			helper.assertTrue(FerricCooldowns.ready(player, FerricCooldowns.RECOIL), "Recoil answered with nothing in reach");
			helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not answer");
			double rush = 25.0D * ManipulationCostLedger.collect(player, ManipulationInit.blood_rush.get(), 1.0D, null).totalMultiplier();
			helper.assertTrue(Math.abs(before - blood(player) - rush) <= rush * 0.01D,
					"the plain rush cost " + (before - blood(player)) + ", not its 25 mL through Blood Rush");
		}
		helper.succeed();
	}

	/** Recoil unknown: the movement key is plain blood's, whatever Ferric family is active. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recoilWakesOnlyWhenKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD);
			helper.assertTrue(Moveset.move(player).isEmpty(), "an unknown Recoil answers the movement key");
			learn(player, "ferric_recoil");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof FerricRecoilMove).isPresent(), "a known Recoil does not answer");
		}
		helper.succeed();
	}

	// ── Hemorath ──

	/**
	 * Hemorath tears one patch when Lodestone is laid on him, not one a needle: a burst's first needle and three flicks'
	 * needles (each a needle hit, laying or refreshing Lodestone) cost him one patch.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 60, batch = "ferric_hemorath")
	public static void hemorathTearsOnePatchPerLodestone(GameTestHelper helper) {
		clear(helper);
		HemorathEntity saint = EntityInit.hemorath.get().create(helper.getLevel());
		saint.moveTo(feet(helper, 10.5D, 6.5D));
		helper.getLevel().addFreshEntity(saint);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ferric(player, BLOOD, "blood_needle");
			saint.aiStep();
			// Just under a full meter, his leak raises patches.
			saint.meter().set(0.99F * saint.meter().max());
			for (int i = 0; i < 400 && saint.patchCount() < 3 && !saint.isRemoved(); i++) saint.aiStep();
			int before = saint.patchCount();
			helper.assertTrue(before >= 2, "his leak raised only " + before + " patches");
			helper.assertTrue(LodgedNeedles.lodge(player, saint, null), "the burst's needle did not lodge in Hemorath");
			saint.aiStep();
			helper.assertTrue(saint.patchCount() == before - 1, "laying Lodestone tore " + (before - saint.patchCount()) + " patches, not one");
			for (int flick = 0; flick < 3; flick++) {
				LodgedNeedles.lodge(player, saint, null);
				saint.aiStep();
			}
			helper.assertTrue(LodgedNeedles.count(saint) == LodgedNeedles.cap(player), "the flicks did not fill him to the cap");
			helper.assertTrue(saint.patchCount() == before - 1, "the flicks' needles tore " + (before - 1 - saint.patchCount())
					+ " more patches: a patch is torn a Lodestone, not a needle");
		} finally {
			saint.discard();
		}
		helper.succeed();
	}

	// ── Lodestone Collapse ──

	/** A four-needle husk beyond the charge's radius is caught and dragged in, its needles spent. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void collapseReachesFurtherPerNeedle(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 30, 8, 30);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "lodestone_collapse", "lodestone_collapse");
			holdStaff(player);
			Vec3 stand = feet(helper, 15.5D, 28.5D);
			Vec3 floor = Vec3.atCenterOf(at(helper, 15, 0, 18)).add(0.0D, 0.5D, 0.0D);
			aim(player, stand, floor);
			Vec3 centre = player.getEyePosition().add(player.getLookAngle().scale(16.0D));
			// Ten blocks from where the point lands: past the full charge's seven, inside seven and four needles (an
			// Edacious caster's, whose cap is five).
			edacious(player);
			Husk husk = husk(helper, feet(helper, 25.5D, 18.5D), 0.0D);
			needle(player, husk, 4);
			helper.assertTrue(LodgedNeedles.count(husk) == 4, "four needles did not lodge");
			ManipulationInit.lodestone_collapse.get().getAction(player, helper.getLevel(), player.getMainHandItem(),
					player.blockPosition(), 70.0F);
			helper.assertTrue(LodgedNeedles.count(husk) == 0, "the Collapse did not spend the needles of a body it caught");
			helper.assertTrue(husk.getDeltaMovement().x < 0.0D, "the four-needle husk was not dragged in: " + husk.getDeltaMovement()
					+ " toward " + centre);
			husk.discard();
		}
		helper.succeed();
	}
}
