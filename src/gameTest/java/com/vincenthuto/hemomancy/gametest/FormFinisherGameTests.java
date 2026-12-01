package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingFlailHeadProjectileEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingFlailImpactEffects;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeRipRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingBladeItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchBreathRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Weapon forms in the moveset (the owner's finisher table of 2026-11-28), finishers A: each form's heavy use spends its
 * Temper's state on a body that carries it and pays off, does nothing extra on a body that does not, and is otherwise
 * the use it was. The Blade's rupture (a full-charge hit on three Pressure), the Torch's flare (a Searing body the
 * breath first reaches), the Flail's shatter (a Set body under the thrown head) and the Axe's rip (a needled body under
 * an unleashed swing). Each form is flicked out of the Staff with G, as a player takes it. The bodies are Vindicators:
 * no armour, so two bodies struck by one use differ by exactly the finisher's bonus.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class FormFinisherGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final float EPSILON = 0.01F;
	/** The Living Axe's unleashed hit price and the Living tools' rolled price (its attack damage is 1: 75 and 25 mL). */
	private static final double UNLEASHED_PRICE = 75.0D, ROLLED_PRICE = 25.0D;

	private FormFinisherGameTests() {
	}

	/** A still, armourless, bloodied body at {@code feet}, slow to kill. */
	private static Vindicator body(GameTestHelper helper, Vec3 feet) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		body.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		body.setHealth(300.0F);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	/** Active blood, {@code temper} set at the Cradle, its form grafted, the Staff in hand, and G pressed: the form out. */
	private static ItemStack flick(GameTestHelper helper, ServerPlayer player, EnumBloodTemper temper, String form, Item expected) {
		prepare(player, BLOOD, null);
		learn(player, form);
		cradle(player, temper, "");
		holdStaff(player);
		helper.assertTrue(FormFlick.press(player), "G did not flick out " + form);
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(held.is(expected) && Moveset.formOut(player), "G flicked out " + held + ", not " + form);
		return held;
	}

	private static void near(GameTestHelper helper, float actual, float expected, String what) {
		helper.assertTrue(Math.abs(actual - expected) < EPSILON, what + ": " + actual + ", not " + expected);
	}

	private static float lost(LivingEntity body, float before) {
		return before - body.getHealth();
	}

	// ── The Blade: only unleashed, a full-charge hit on three Pressure ruptures it (the shared school finisher, BM-151) ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theUnleashedBladesFullChargeHitRupturesThreePressure(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack blade = flick(helper, player, EnumBloodTemper.ANIMUS, LivingStaffWeaponFormRules.CONJURE_BLADE,
					ItemInit.living_blade.get());
			Vindicator pressed = body(helper, feet(helper, 8.5D, 7.5D));
			Vindicator light = body(helper, feet(helper, 10.5D, 7.5D));
			Vindicator early = body(helper, feet(helper, 12.5D, 7.5D));
			Vindicator tame = body(helper, feet(helper, 14.5D, 7.5D));
			pressure(player, pressed, 3);
			pressure(player, light, 2);
			pressure(player, early, 3);
			pressure(player, tame, 3);
			// The Blade comes out tame: a full-charge hit on three Pressure lays Pressure and never ruptures (BM-151).
			helper.assertTrue(!LivingBladeItem.isUnleashed(blade), "the flicked Blade came out unleashed");
			float tameBefore = tame.getHealth();
			strike(player, tame, blade, 1.0F);
			helper.assertTrue(SchoolStates.levels(tame, SchoolState.PRESSURE) >= 3, "a tame Blade ruptured three Pressure");
			// The unleash, as the heavy takes it; its full-charge hit is the finisher.
			blade.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(LivingBladeItem.isUnleashed(player.getMainHandItem()), "the heavy did not unleash the Blade");
			float before = pressed.getHealth(), lightBefore = light.getHealth(), earlyBefore = early.getHealth();
			strike(player, pressed, blade, 1.0F);
			strike(player, light, blade, 1.0F);
			strike(player, early, blade, 0.5F);
			near(helper, lost(pressed, before) - lost(light, lightBefore), SchoolStateRules.ruptureDamage(3),
					"the rupture added");
			helper.assertTrue(!SchoolStates.has(pressed, SchoolState.PRESSURE), "the rupture left Pressure behind");
			helper.assertTrue(SchoolStates.levels(light, SchoolState.PRESSURE) >= 2, "two Pressure was spent without a rupture");
			helper.assertTrue(SchoolStates.levels(early, SchoolState.PRESSURE) >= 3, "a half-charged hit ruptured");
			near(helper, lost(tame, tameBefore), lost(light, lightBefore), "the tame hit on three Pressure added");
		}
		helper.succeed();
	}

	private static void pressure(ServerPlayer player, LivingEntity body, int levels) {
		SchoolStates.apply(player, body, SchoolState.PRESSURE, SchoolState.PRESSURE.duration);
		SchoolStates.setLevels(body, SchoolState.PRESSURE, levels);
	}

	/** One swing of the blade at {@code charge}, as the swing's attack strength carries it. */
	private static void strike(ServerPlayer player, LivingEntity body, ItemStack blade, float charge) {
		SchoolHitContext hit = SchoolDamage.weaponContext(player, blade).withCharge(charge);
		body.invulnerableTime = 0;
		body.hurt(SchoolDamage.attributed(body.damageSources().playerAttack(player), hit, player), 2.0F);
	}

	// ── The Torch: the breath, and a Searing body it first reaches flares once ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theTorchsBreathFlaresASearingBodyOnceAndSpendsIt(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			ItemStack torch = flick(helper, player, EnumBloodTemper.FLAMMEUS, LivingStaffWeaponFormRules.CONJURE_TORCH,
					ItemInit.living_torch.get());
			Vindicator searing = body(helper, feet(helper, 10.0D, 7.5D));
			Vindicator plain = body(helper, feet(helper, 11.0D, 7.5D));
			aim(player, feet(helper, 10.5D, 4.5D), feet(helper, 10.5D, 7.5D).add(0.0D, 1.0D, 0.0D));
			SchoolStates.apply(player, searing, SchoolState.SEARING, 80);
			helper.assertTrue(SchoolStates.has(searing, SchoolState.SEARING), "the fixture did not set the body burning");
			int seconds = LivingTorchBreathRules.flareSeconds(SchoolStates.data(searing).get(SchoolState.SEARING).expires
					- helper.getLevel().getGameTime());
			torch.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem() == torch, "the breath did not begin");
			float searingBefore = searing.getHealth(), plainBefore = plain.getHealth();
			double blood = blood(player);
			pulse(player, torch, LivingTorchBreathRules.WINDUP_TICKS);
			float plainLoss = lost(plain, plainBefore);
			helper.assertTrue(plainLoss > 0.0F, "the breath missed the bare body");
			near(helper, lost(searing, searingBefore) - plainLoss, LivingTorchBreathRules.flareDamage(seconds), "the flare added");
			helper.assertTrue(!SchoolStates.has(searing, SchoolState.SEARING), "the flare left its Searing, or laid new");
			helper.assertTrue(SchoolStates.has(plain, SchoolState.SEARING), "the breath no longer sets a body burning");
			helper.assertTrue(Math.abs(blood - blood(player) - LivingTorchBreathRules.BLOOD_COST_PER_TICK) < 1.0E-6D,
					"the pulse cost " + (blood - blood(player)) + " mL, not the breath's own price");
			// The next pulse: the body the breath set burning does not flare in this breath; the flared one burns again.
			float searingAgain = searing.getHealth(), plainAgain = plain.getHealth();
			pulse(player, torch, LivingTorchBreathRules.WINDUP_TICKS + LivingTorchBreathRules.PULSE_INTERVAL_TICKS);
			near(helper, lost(plain, plainAgain), plainLoss, "the breath's own Searing fed a flare");
			near(helper, lost(searing, searingAgain), plainLoss, "a body flared twice in one breath");
			helper.assertTrue(SchoolStates.has(plain, SchoolState.SEARING) && SchoolStates.has(searing, SchoolState.SEARING),
					"the second pulse did not keep both bodies burning");
			player.releaseUsingItem();
		}
		helper.succeed();
	}

	/** One server use tick of the breath, {@code elapsed} ticks into it. */
	private static void pulse(ServerPlayer player, ItemStack torch, int elapsed) {
		torch.getItem().onUseTick(player.level(), player, torch, torch.getUseDuration(player) - elapsed);
	}

	// ── The Flail: the thrown head, and a Set body in the impact shatters ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theFlailsThrownHeadShattersASetBody(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flick(helper, player, EnumBloodTemper.CONGEATIO, LivingStaffWeaponFormRules.CONJURE_FLAIL, ItemInit.living_flail.get());
			aim(player, feet(helper, 10.5D, 2.5D), feet(helper, 10.5D, 7.5D));
			Vindicator set = body(helper, feet(helper, 10.0D, 7.5D));
			Vindicator cold = body(helper, feet(helper, 11.0D, 7.5D));
			SchoolStates.apply(player, set, SchoolState.RIME, SchoolState.RIME.duration);
			SchoolStates.setLevels(set, SchoolState.RIME, SchoolStateRules.FINISHER_LEVELS);
			SchoolStates.apply(player, cold, SchoolState.RIME, SchoolState.RIME.duration);
			helper.assertTrue(SchoolStates.levels(set, SchoolState.RIME) == 3 && SchoolStates.levels(cold, SchoolState.RIME) == 1,
					"the fixture did not set three Rime and one");
			float setBefore = set.getHealth(), coldBefore = cold.getHealth();
			ServerLevel level = helper.getLevel();
			float charge = 1.0F;
			LivingFlailHeadProjectileEntity head = new LivingFlailHeadProjectileEntity(level, player);
			head.configure(charge, InteractionHand.MAIN_HAND, EnumBloodTemper.CONGEATIO, null);
			Vec3 centre = feet(helper, 10.5D, 7.5D).add(0.0D, 0.5D, 0.0D);
			head.setPos(centre);
			LivingFlailImpactEffects.impact(level, head, centre, false);
			float coldLoss = lost(cold, coldBefore);
			near(helper, coldLoss, LivingFlailRules.damage(charge) * damageScale(player, cold), "the head's own impact landed");
			near(helper, lost(set, setBefore) - coldLoss, LivingFlailRules.shatterDamage(3, charge), "the shatter added");
			helper.assertTrue(!SchoolStates.has(set, SchoolState.RIME), "the shatter left Rime, or the head froze it again");
			helper.assertTrue(SchoolStates.has(cold, SchoolState.RIME), "the head no longer lays Rime on a body it does not shatter");
			head.discard();
		}
		helper.succeed();
	}

	/** The share the caster's Temperament gives a Congeatio hit on {@code body} (1 on a body it does not oppose). */
	private static float damageScale(ServerPlayer player, LivingEntity body) {
		return com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules.damageMultiplier(player, body,
				EnumBloodTemper.CONGEATIO, null);
	}

	// ── The Axe: the unleashed swing, and the needles in a needled body are ripped out ──

	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void theAxesUnleashedSwingRipsNeedlesOut(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack axe = flick(helper, player, EnumBloodTemper.FERRIC, LivingStaffWeaponFormRules.CONJURE_AXE,
				ItemInit.living_axe.get());
		Vindicator needled = body(helper, feet(helper, 9.5D, 7.5D));
		Vindicator bare = body(helper, feet(helper, 11.5D, 7.5D));
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 10.5D));
		player.setOnGround(true);
		for (int i = 0; i < 3; i++) LodgedNeedles.lodge(player, needled, null);
		SchoolStates.apply(player, bare, SchoolState.LODESTONE, 160);
		helper.assertTrue(LodgedNeedles.count(needled) == 3 && SchoolStates.has(bare, SchoolState.LODESTONE)
				&& LodgedNeedles.count(bare) == 0, "the fixture did not lodge three needles and leave bare Lodestone");
		float[] before = new float[2];
		helper.startSequence()
				// A tame chop cuts the front only: neither body at the axe's sides is touched, and the needles stay.
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the tame chop is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(LodgedNeedles.count(needled) == 3, "a tame chop ripped needles out");
					helper.assertTrue(lost(bare, bare.getMaxHealth()) == 0.0F, "a tame chop reached the axe's side");
					axe.use(player.level(), player, InteractionHand.MAIN_HAND);
					helper.assertTrue(LivingAxeItem.isUnleashed(axe), "the axe's heavy did not unleash it");
					before[0] = needled.getHealth();
					before[1] = bare.getHealth();
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.switching(player), "the haft is still stretching"))
				// The unleashed sweep's wide arc takes both sides.
				.thenExecute(() -> WeaponArtService.press(player))
				// Read in the tick the sweep lands: a Blood Loss it rolled can bleed a body only once its brief immunity is over.
				.thenWaitUntil(() -> helper.assertTrue(lost(bare, before[1]) > 0.0F && lost(needled, before[0]) > 0.0F,
						"the unleashed sweep has not landed on both bodies"))
				.thenExecute(() -> {
					float bareLoss = lost(bare, before[1]);
					near(helper, lost(needled, before[0]) - bareLoss, LivingAxeRipRules.ripDamage(3), "the rip added");
					helper.assertTrue(LodgedNeedles.count(needled) == 0, "the rip left needles in the body");
					helper.assertTrue(SchoolStates.has(needled, SchoolState.LODESTONE), "the rip took the Lodestone as well as the needles");
					helper.assertTrue(SchoolStates.has(bare, SchoolState.LODESTONE), "the swing lost a bare body its Lodestone");
					captured.close();
				})
				.thenSucceed();
	}

	// ── The Axe on weapon arts (2026-11-30): its hands follow its state; its guard is still the Temper's ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theUnleashedAxeIsTwoHanded(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack axe = flick(helper, player, EnumBloodTemper.FERRIC, LivingStaffWeaponFormRules.CONJURE_AXE,
					ItemInit.living_axe.get());
			helper.assertTrue(!TwoHandLock.locked(player), "the tame axe took both hands");
			axe.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(TwoHandLock.locked(player), "the unleashed axe left a hand free");
			helper.assertTrue(WeaponArtService.switching(player), "unleashing had no lockout while the haft stretched");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theAxesSneakUseStillRaisesTheTempersGuard(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack axe = flick(helper, player, EnumBloodTemper.FERRIC, LivingStaffWeaponFormRules.CONJURE_AXE,
					ItemInit.living_axe.get());
			player.setShiftKeyDown(true);
			axe.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(FormGuard.channelling(player), "sneak and use with the axe did not raise the Temper's guard");
			helper.assertTrue(!LivingAxeItem.isUnleashed(axe), "the guard's press also unleashed the axe");
			player.stopUsingItem();
		}
		helper.succeed();
	}

	/**
	 * An unleashed sweep through two bodies pays the Axe's price once: its unleashed hit's 75 mL, and at most the Living
	 * tools' 25 mL roll, never once per body (the roll is the level's, so the bound holds on every run).
	 */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void anUnleashedSweepPaysOncePerMove(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack axe = flick(helper, player, EnumBloodTemper.FERRIC, LivingStaffWeaponFormRules.CONJURE_AXE,
				ItemInit.living_axe.get());
		axe.use(player.level(), player, InteractionHand.MAIN_HAND);
		Vindicator one = body(helper, feet(helper, 9.5D, 7.5D));
		Vindicator two = body(helper, feet(helper, 11.5D, 7.5D));
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 10.5D));
		double[] blood = new double[1];
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.switching(player), "the haft is still stretching"))
				.thenExecute(() -> {
					blood[0] = HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					WeaponArtService.press(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(one.getHealth() < one.getMaxHealth() && two.getHealth() < two.getMaxHealth(),
						"the sweep has not landed on both bodies"))
				.thenExecute(() -> {
					double spent = blood[0] - HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
					helper.assertTrue(spent >= UNLEASHED_PRICE - EPSILON, "the unleashed sweep cost " + spent + " mL, under its price");
					helper.assertTrue(spent <= UNLEASHED_PRICE + ROLLED_PRICE + EPSILON,
							"a sweep through two bodies cost " + spent + " mL, more than one move's price");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void miningWithTheAxeHurtsNobody(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack axe = flick(helper, player, EnumBloodTemper.FERRIC, LivingStaffWeaponFormRules.CONJURE_AXE,
					ItemInit.living_axe.get());
			axe.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(LivingAxeItem.isUnleashed(axe), "the axe did not unleash");
			Vindicator near = body(helper, feet(helper, 11.5D, 7.5D));
			aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 10.5D));
			player.setOnGround(true);
			float health = near.getHealth();
			// The swing a mining stroke sends: it used to hurt everything within three blocks while unleashed.
			axe.getItem().onEntitySwing(axe, player);
			helper.assertTrue(near.getHealth() == health, "a mining swing hurt a body beside the axe");
		}
		helper.succeed();
	}
}
