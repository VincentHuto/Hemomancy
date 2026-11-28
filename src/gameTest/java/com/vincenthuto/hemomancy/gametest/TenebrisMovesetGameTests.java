package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilyRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendManip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilySculpting;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlipRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.world.ground.DarkFields;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3: Tenebris. The slip (Void Shroud's guard: in shade the first blow passes through a shed shade,
 * the striker loses the caster, and the caster is Veiled), Gloam's tap as the school light (ambush in Tenebris's shade,
 * a finisher out of a slip), the shade step (Umbral Step's press blinks to a dark landing, behind the first body on the
 * line; Umbral Reversal on the back press), Blood Eclipse's quick release (the cone) and the Rend (Umbral Rend's family:
 * the Rend, the seam, Eclipse Well, the accent's lapse). Each wakes only when its memory is known, pays through its
 * owner, and lets go when the blood runs short.
 *
 * <p>A dark case builds a sealed blackstone room round the usual moveset room and waits until the light inside has
 * settled before reading it; a lit case lays a glowstone floor and waits the same way. The caster is a captured player
 * who is never ticked, so a test drives the held slot ({@code useTick}, {@code heavy}) and the movement key
 * ({@code MoveService.press}) itself. The dome and the Well touch server-wide state and have their own batch.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class TenebrisMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final String SHADE_BATCH = "tenebris_shade";
	private static final double HP = 300.0D;
	private static final float EPS = 1.0E-3F;
	/** The shade step's move, asked only for its rest (one instance serves every player). */
	private static final ShadeStepMove STEP = new ShadeStepMove();

	private TenebrisMovesetGameTests() {
	}

	// ── Rooms ──

	/**
	 * The usual room sealed in blackstone: walls on its edge rows and a roof at y 6, so no light reaches inside. Every
	 * block stays inside the template (32 by 24), so nothing outlives the test.
	 */
	private static void darkRoom(GameTestHelper helper) {
		clear(helper);
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 21; x++) {
			for (int z = 0; z <= 15; z++) {
				level.setBlock(at(helper, x, 6, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
				if (x == 0 || x == 21 || z == 0 || z == 15) {
					for (int y = 0; y <= 5; y++) level.setBlock(at(helper, x, y, z), Blocks.BLACKSTONE.defaultBlockState(), 2);
				}
			}
		}
	}

	/** The usual room with a glowstone floor: every place a body stands is lit well over shade. */
	private static void litRoom(GameTestHelper helper) {
		clear(helper);
		for (int x = 0; x <= 20; x++) {
			for (int z = 0; z <= 14; z++) helper.getLevel().setBlock(at(helper, x, 0, z), Blocks.GLOWSTONE.defaultBlockState(), 2);
		}
	}

	private static boolean dark(GameTestHelper helper, Vec3 feet) {
		return TenebrisShade.dark(helper.getLevel(), BlockPos.containing(feet));
	}

	/** Waits until every spot reads as {@code wanted} (shade or not): light is never read the tick it was placed. */
	private static void settled(GameTestHelper helper, boolean wanted, Vec3... spots) {
		for (Vec3 spot : spots) helper.assertTrue(dark(helper, spot) == wanted, "the light has not settled at " + spot);
	}

	// ── Bodies ──

	/** A still husk with plenty of health and no armour, never knocked about. */
	private static Husk husk(GameTestHelper helper, Vec3 feet, float yaw) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
		husk.setYHeadRot(yaw);
		husk.setYBodyRot(yaw);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		husk.setHealth((float) HP);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static Zombie zombie(GameTestHelper helper, Vec3 feet) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.moveTo(feet.x, feet.y, feet.z, 90.0F, 0.0F);
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	private static float lost(LivingEntity body) {
		return (float) (HP - body.getHealth());
	}

	// ── The caster ──

	/** {@code family} active (equipped and selected), each of {@code known} learned, the Staff in the weapon grip. */
	private static void tenebris(ServerPlayer player, String family, String... known) {
		prepare(player, 4_000.0D, family, family);
		for (String id : known) learn(player, id);
		holdStaff(player);
	}

	private static void face(ServerPlayer player, Vec3 feet, float yaw, float pitch) {
		player.setPos(feet.x, feet.y, feet.z);
		player.setDeltaMovement(Vec3.ZERO);
		player.setYRot(yaw);
		player.setXRot(pitch);
		player.setYHeadRot(yaw);
		player.setYBodyRot(yaw);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
	}

	/** A blow on {@code player} by {@code by}, run through the defender stages. */
	private static LivingDamageEvent.Pre struck(ServerPlayer player, LivingEntity by, float amount) {
		DamageSource source = player.damageSources().mobAttack(by);
		LivingDamageEvent.Pre event = new LivingDamageEvent.Pre(player, new DamageContainer(source, amount));
		DamageStages.defenders(event);
		return event;
	}

	private static double price(ServerPlayer player, String owner, double base) {
		return base * ManipulationCostLedger.collect(player, ManipulationInit.getByName(owner), 1.0D, null).totalMultiplier();
	}

	/**
	 * One pulse of {@code owner} at {@code base} mL read at {@code cadence}: its price after the cost ledger and the
	 * Temper band, as the pulse path charges it. Read before the payment, while the Temper is still carried.
	 */
	private static double pulsePrice(ServerPlayer player, String owner, double base, int cadence) {
		var manipulation = ManipulationInit.getByName(owner);
		var charge = TemperCharge.forPulse(player, manipulation, cadence, base);
		return base * ManipulationCostLedger.collect(player, manipulation, 1.0D, charge).totalMultiplier();
	}

	/** Whether a payment came to its price: the pulse path's own multipliers may move it by a hair. */
	private static boolean close(double paid, double price) {
		return paid > 0.0D && Math.abs(paid - price) <= price * 0.01D + 1.0E-6D;
	}

	/** Whether {@code body} lost what the Rend lands: {@code base} x Mastery through the caster's affinity, and the spent Obscured's 4. */
	private static boolean rended(ServerPlayer player, LivingEntity body, float base) {
		double expected = expectedHit(player, body, "umbral_rend", base) + UmbralRendManip.OBSCURED_BONUS;
		return Math.abs(lost(body) - expected) <= 0.01D + expected * 0.005D;
	}

	private static boolean paidPlainBlock(ServerPlayer player) {
		return BloodFlowLedger.collect(player, HemoCapabilityAccess.getBloodVolume(player))
				.contribution(GuardService.SOURCE.id()).isPresent();
	}

	private static float temper(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodTemper(player).get(EnumBloodTemper.TENEBRIS);
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static void holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
	}

	/** Lets go of the guard: the use stops and the sneak is released. */
	private static void lowerGuard(ServerPlayer player) {
		release(player);
		player.setShiftKeyDown(false);
	}

	// ── The slip ──

	/** Blood Eclipse active, Void Shroud unknown: the sneaking hold is the plain block; known, it is the slip. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void slipWakesOnlyWhenVoidShroudKnown(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						raiseGuard(player);
						useTick(player);
						helper.assertTrue(GuardService.hasSession(player) && !VeilSlip.up(player), "an unknown Void Shroud slipped");
						lowerGuard(player);
						learn(player, "void_shroud");
						raiseGuard(player);
						useTick(player);
						helper.assertTrue("void_shroud".equals(sessionOf(player)) && VeilSlip.up(player),
								"the sneaking hold did not draw the slip: " + sessionOf(player));
						helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in under the slip");
						helper.assertTrue(Moveset.schoolOwner(EnumBloodTemper.TENEBRIS, MovesetSlot.GUARD)
								.filter(ManipulationInit.void_shroud.get()::equals).isPresent(), "Void Shroud is not Tenebris's guard");
					} finally {
						lowerGuard(player);
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** In shade the first blow is taken off whole, paid through Void Shroud; the husk is Obscured and loses the caster. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void slipNegatesFirstHitInShade(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						husk.setTarget(player);
						raiseGuard(player);
						useTick(player);
						double before = blood(player);
						float temperBefore = temper(player);
						double price = pulsePrice(player, "void_shroud", VeilSlipRules.price(5.0D), VeilSlipRules.PRICE_CADENCE);
						LivingDamageEvent.Pre blow = struck(player, husk, 5.0F);
						helper.assertTrue(blow.getNewDamage() < EPS, "the slip did not take the blow off: " + blow.getNewDamage());
						double paid = before - blood(player);
						// The slip's base is 30 mL; the carried Temper's band may take a share off it, as on any pulse.
						helper.assertTrue(VeilSlipRules.price(5.0D) >= 30.0D && close(paid, price),
								"the slip was not paid through Void Shroud: " + paid);
						helper.assertTrue(temper(player) < temperBefore, "the slip burned no Temper");
						helper.assertTrue(!paidPlainBlock(player), "the plain block paid for the slip");
						helper.assertTrue(SchoolStates.has(husk, SchoolState.OBSCURED), "the striker was not Obscured");
						helper.assertTrue(stateTicks(husk, SchoolState.OBSCURED) == VeilSlipRules.OBSCURED_TICKS,
								"the striker is Obscured " + stateTicks(husk, SchoolState.OBSCURED) + " ticks, not 80");
						helper.assertTrue(husk.getTarget() == null, "the striker kept the caster");
						husk.setTarget(player);
						helper.assertTrue(husk.getTarget() == null, "the striker took the caster again inside its forty ticks");
						helper.assertTrue(SchoolStates.has(player, SchoolState.VEILED), "the caster was not Veiled");
						helper.assertTrue(stateTicks(player, SchoolState.VEILED) == VeilSlipRules.VEILED_TICKS,
								"the caster is Veiled " + stateTicks(player, SchoolState.VEILED) + " ticks, not 40");
						helper.assertTrue(VeilSlip.spent(player) && !VeilSlip.up(player), "the slip was not spent");
						helper.assertTrue(VeilSlip.cancelsKnockback(player), "the slip's tick keeps its knockback");
						player.knockback(0.4D, 0.0D, -1.0D);
						helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-8D, "the caster was knocked back");
					} finally {
						lowerGuard(player);
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Inside the recharge the claim lapses: the plain block stands in and halves a second blow, paid as its own. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void slipSecondHitInRechargeIsPlainBlock(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk first = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		Husk second = husk(helper, stand.add(0.8D, 0.0D, 1.5D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						raiseGuard(player);
						useTick(player);
						helper.assertTrue(struck(player, first, 5.0F).getNewDamage() < EPS, "the first blow was not slipped");
						useTick(player);
						helper.assertTrue(GuardService.hasSession(player) && !VeilSlip.up(player),
								"the plain block did not stand in for the spent slip");
						double before = blood(player);
						LivingDamageEvent.Pre blow = struck(player, second, 10.0F);
						helper.assertTrue(Math.abs(blow.getNewDamage() - 5.0F) < EPS, "the stand-in did not halve: " + blow.getNewDamage());
						helper.assertTrue(paidPlainBlock(player), "the stand-in was not paid as the plain block");
						helper.assertTrue(close(before - blood(player), 5.0D * MovesetTuning.get().guardMlPerPoint()),
								"the stand-in's five points cost " + (before - blood(player)) + ", not the plain block's 4 mL a point");
					} finally {
						lowerGuard(player);
						first.discard();
						second.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Re-formed, the slip still sends the same striker to the plain block inside its hundred ticks; another is slipped. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void slipSameStrikerMeetsPlainBlock(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		Husk other = husk(helper, stand.add(0.8D, 0.0D, 1.5D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(struck(player, husk, 5.0F).getNewDamage() < EPS, "the first blow was not slipped");
				})
				// The slip re-forms at sixty ticks, well inside the same striker's hundred.
				.thenWaitUntil(() -> helper.assertTrue(VeilSlip.drawn(player), "the slip has not re-formed yet"))
				.thenExecute(() -> {
					try {
						useTick(player);
						helper.assertTrue(VeilSlip.up(player), "the slip did not re-form after its recharge");
						LivingDamageEvent.Pre again = struck(player, husk, 10.0F);
						helper.assertTrue(Math.abs(again.getNewDamage() - 5.0F) < EPS,
								"the same striker did not meet the plain block: " + again.getNewDamage());
						helper.assertTrue(paidPlainBlock(player), "the same striker's blow was not paid as the plain block");
						helper.assertTrue(VeilSlip.up(player), "the plain block's numbers spent the slip");
						helper.assertTrue(struck(player, other, 5.0F).getNewDamage() < EPS, "another striker was not slipped");
					} finally {
						lowerGuard(player);
						husk.discard();
						other.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A light placed mid-hold: the plain block stands in and halves; the light gone, the slip claims again. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void slipLeavingShadeMidHoldIsPlainBlock(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		BlockPos lamp = at(helper, 11, 1, 7);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(VeilSlip.up(player), "the slip was not drawn in shade");
					helper.getLevel().setBlock(lamp, Blocks.GLOWSTONE.defaultBlockState(), 2);
				})
				.thenWaitUntil(() -> settled(helper, false, stand))
				.thenExecute(() -> {
					useTick(player);
					helper.assertTrue(GuardService.hasSession(player) && !VeilSlip.up(player), "the plain block did not stand in in the light");
					LivingDamageEvent.Pre blow = struck(player, husk, 10.0F);
					helper.assertTrue(Math.abs(blow.getNewDamage() - 5.0F) < EPS, "the stand-in did not halve: " + blow.getNewDamage());
					helper.getLevel().setBlock(lamp, Blocks.AIR.defaultBlockState(), 2);
				})
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						useTick(player);
						helper.assertTrue(VeilSlip.up(player) && !GuardService.hasSession(player),
								"back in shade, the slip did not claim and lower the stand-in");
					} finally {
						lowerGuard(player);
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** In a lit room the slip never claims: the plain block's numbers. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void slipInLightIsPlainBlock(GameTestHelper helper) {
		litRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, false, stand))
				.thenExecute(() -> {
					try {
						raiseGuard(player);
						useTick(player);
						helper.assertTrue(GuardService.hasSession(player) && !VeilSlip.up(player), "the slip claimed in the light");
						LivingDamageEvent.Pre blow = struck(player, husk, 10.0F);
						helper.assertTrue(Math.abs(blow.getNewDamage() - 5.0F) < EPS, "not the plain block's half: " + blow.getNewDamage());
						helper.assertTrue(!VeilSlip.spent(player), "a slip was spent in the light");
					} finally {
						lowerGuard(player);
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Too little blood for the slip's price: the blow lands whole and the guard drops. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void slipShortBloodLandsWhole(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud");
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 1.5D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						raiseGuard(player);
						useTick(player);
						helper.assertTrue(VeilSlip.up(player), "the slip was not drawn");
						HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(20.0D);
						LivingDamageEvent.Pre blow = struck(player, husk, 10.0F);
						helper.assertTrue(Math.abs(blow.getNewDamage() - 10.0F) < EPS, "an unpaid slip took something off: " + blow.getNewDamage());
						helper.assertTrue(!player.isUsingItem(), "the guard did not drop");
						helper.assertTrue(!SchoolStates.has(husk, SchoolState.OBSCURED), "an unpaid slip Obscured the striker");
					} finally {
						lowerGuard(player);
						husk.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── Gloam's tap ──

	/** A lit room: a husk facing the caster takes the plain tap; inside another's carried dome, the ambush. */
	@GameTest(template = EMPTY, batch = SHADE_BATCH, timeoutTicks = 200)
	public static void gloamTapAmbushesInsideCarriedDome(GameTestHelper helper) {
		litRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		CapturedPlayer carrier = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "gloam_laceration");
		Vec3 stand = feet(helper, 10.5D, 1.5D);
		face(player, stand, 0.0F, 0.0F);
		Vec3 spot = stand.add(0.0D, 0.0D, 3.0D);
		Husk husk = husk(helper, spot, 180.0F);
		float[] plain = new float[1];
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, false, stand, spot))
				.thenExecute(() -> {
					float before = lost(husk);
					helper.assertTrue(MovesetDispatcher.light(player), "the tap was refused in the light");
					plain[0] = lost(husk) - before;
					helper.assertTrue(plain[0] > 0.0F, "the plain tap missed");
					face(carrier.player, spot.add(1.0D, 0.0D, 0.0D), 0.0F, 0.0F);
					DarkFields.carry(carrier.player, 8.0D, 400);
					helper.assertTrue(dark(helper, spot), "the carried dome does not shade the husk");
				})
				// The plain tap's tails have all landed and the husk has stopped flinching.
				.thenWaitUntil(() -> helper.assertTrue(husk.hurtTime == 0, "the plain tap's tails are still landing"))
				.thenExecute(() -> {
					try {
						float before = lost(husk);
						DarkFields.carry(carrier.player, 8.0D, 400);
						helper.assertTrue(MovesetDispatcher.light(player), "the tap was refused in the dome");
						float ambush = lost(husk) - before;
						helper.assertTrue(Math.abs(ambush / plain[0] - 1.75F) < 0.05F,
								"the dome's shade did not ambush: " + ambush + " against " + plain[0]);
					} finally {
						DarkFields.drop(carrier.player);
						husk.discard();
						captured.close();
						carrier.close();
					}
				})
				.thenSucceed();
	}

	/** After a slip, the first tap out of the Veil is the chain's finisher: it lays Obscured at once. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void gloamTapOutOfSlipIsFinisher(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud", "gloam_laceration");
		Vec3 stand = feet(helper, 10.5D, 3.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk striker = husk(helper, stand.add(2.0D, 0.0D, 0.0D), 90.0F);
		Husk target = husk(helper, stand.add(0.0D, 0.0D, 4.0D), 180.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					try {
						raiseGuard(player);
						useTick(player);
						helper.assertTrue(struck(player, striker, 5.0F).getNewDamage() < EPS, "the blow was not slipped");
						lowerGuard(player);
						helper.assertTrue(SchoolStates.has(player, SchoolState.VEILED), "the slip left no Veil");
						helper.assertTrue(!SchoolStates.has(target, SchoolState.OBSCURED), "the target was Obscured before the tap");
						helper.assertTrue(MovesetDispatcher.light(player), "the tap was refused");
						helper.assertTrue(lost(target) > 0.0F && SchoolStates.has(target, SchoolState.OBSCURED),
								"the first tap out of the slip was not the finisher");
						helper.assertTrue(stateTicks(target, SchoolState.OBSCURED) == 60L,
								"the finisher laid Obscured " + stateTicks(target, SchoolState.OBSCURED) + " ticks, not 60");
						helper.assertTrue(!VeilSlip.consumeOpening(player), "the opening was not spent by the tap");
					} finally {
						lowerGuard(player);
						striker.discard();
						target.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** Blood Eclipse active, Gloam known and not carried: the click taps, paid through Gloam. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void schoolLightAnswersForDomeFamily(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "blood_eclipse");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.gloam_laceration.get()::equals).isEmpty(),
					"an unknown Gloam answered the light");
			learn(player, "gloam_laceration");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk husk = husk(helper, stand.add(0.0D, 0.0D, 3.0D), 180.0F);
			try {
				helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.gloam_laceration.get()::equals)
						.isPresent(), "Gloam is not the light with Blood Eclipse active");
				double before = blood(player);
				float temperBefore = temper(player);
				helper.assertTrue(MovesetDispatcher.light(player), "the click was refused");
				helper.assertTrue(lost(husk) > 0.0F, "the tap missed");
				helper.assertTrue(Math.abs(before - blood(player) - price(player, "gloam_laceration", 12.0D)) < 1.0E-6D,
						"the tap was not paid through Gloam");
				helper.assertTrue(temper(player) == temperBefore, "the tap burned Temper");
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	// ── The shade step ──

	/** In shade the press blinks to the far landing, paid through Umbral Step; a wall ends the line short of it. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void stepBlinksToDarkLanding(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step");
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, stand.add(8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					double before = blood(player);
					double cost = pulsePrice(player, "umbral_step", ShadeStepRules.PRICE, ShadeStepRules.PRICE_CADENCE);
					MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
					helper.assertTrue(Math.abs(player.getX() - (stand.x + 8.0D)) < 0.01D, "the step did not land eight blocks on: " + player.getX());
					helper.assertTrue(player.getY() - stand.y <= 2.5D, "the step rose past its cap");
					helper.assertTrue(close(before - blood(player), cost),
							"the step cost " + (before - blood(player)) + ", not one 30 mL pulse of Umbral Step (" + cost + ")");
					helper.assertTrue(STEP.readyIn(player) == ShadeStepRules.COOLDOWN_TICKS, "the step rests " + STEP.readyIn(player) + " ticks, not 24");
					helper.assertTrue(!ManipulationInit.umbral_step.get().isOnCooldown(player), "the step started Umbral Step's R cooldown");
					helper.assertTrue(Math.abs(player.getDeltaMovement().length() - ShadeStepRules.EXIT_SPEED) < 0.01D,
							"the step left the caster moving " + player.getDeltaMovement().length() + ", not 0.3");
					helper.assertTrue(player.fallDistance == 0.0F, "the step kept the fall distance");
					for (int y = 1; y <= 4; y++) {
						for (int z = 6; z <= 8; z++) helper.getLevel().setBlock(at(helper, 7, y, z), Blocks.STONE.defaultBlockState(), 2);
					}
					face(player, stand, -90.0F, 0.0F);
				})
				.thenWaitUntil(() -> helper.assertTrue(STEP.readyIn(player) == 0, "the step is still resting"))
				.thenExecute(() -> {
					try {
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						BlockPos wall = at(helper, 7, 1, 7);
						helper.assertTrue(player.getX() > stand.x + 1.0D && player.getX() < wall.getX(),
								"the step went through the wall: " + player.getX());
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A lit line has no landing: the press is plain blood's rush, paid through Blood Rush. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stepInLightIsPlainRush(GameTestHelper helper) {
		litRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step", "blood_rush");
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, false, stand, stand.add(8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						double before = blood(player);
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - stand.x) < 1.0E-6D, "the press blinked in the light");
						helper.assertTrue(player.getDeltaMovement().x > 0.3D, "the plain rush did not answer");
						helper.assertTrue(close(before - blood(player), price(player, "blood_rush", MovesetTuning.get().rushMl())),
								"the rush was not paid through Blood Rush");
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** A lit room with a zombie on the line: no cross-up in the light, the plain rush. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stepCrossUpInLightIsPlainRush(GameTestHelper helper) {
		litRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step", "blood_rush");
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		Zombie zombie = zombie(helper, stand.add(3.0D, 0.0D, 0.0D));
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, false, stand, zombie.position().add(2.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - stand.x) < 1.0E-6D, "the step crossed up in the light");
						helper.assertTrue(player.getDeltaMovement().x > 0.3D, "the plain rush did not answer");
						helper.assertTrue(!SchoolStates.has(zombie, SchoolState.OBSCURED), "the rush Obscured the zombie");
					} finally {
						zombie.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** In shade a zombie on the line: the step lands just behind it and Obscures it. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stepCrossesBehindABody(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step");
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		Zombie zombie = zombie(helper, stand.add(3.0D, 0.0D, 0.0D));
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, zombie.position().add(2.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						double beyond = player.getX() - zombie.getX();
						helper.assertTrue(Math.abs(beyond - ShadeStepRules.CROSS_UP[0]) < 0.6D, "the step did not land 1.5 behind the zombie: " + beyond);
						helper.assertTrue(SchoolStates.has(zombie, SchoolState.OBSCURED), "the crossed zombie was not Obscured");
						helper.assertTrue(stateTicks(zombie, SchoolState.OBSCURED) == ShadeStepRules.OBSCURED_TICKS,
								"the crossed zombie is Obscured " + stateTicks(zombie, SchoolState.OBSCURED) + " ticks, not 40");
						helper.assertTrue(lost(zombie) == 0.0F || zombie.getHealth() == zombie.getMaxHealth(), "the step struck the zombie");
					} finally {
						zombie.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/**
	 * Reversal unlocked, ready and a zombie near: the back press is Reversal (its landing, 90 mL through it, the zombie
	 * Obscured 80 ticks). Resting, or with nothing near, the back press is the plain rush backwards.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void stepBackPressRunsReversal(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		CapturedPlayer alone = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step", "umbral_reversal", "blood_rush");
		tenebris(alone.player, "blood_eclipse", "umbral_step", "umbral_reversal", "blood_rush");
		Vec3 stand = feet(helper, 12.5D, 7.5D);
		Vec3 lone = feet(helper, 12.5D, 1.5D);
		Vec3 back = new Vec3(-1.0D, 0.0D, 0.0D);
		face(player, stand, -90.0F, 0.0F);
		face(alone.player, lone, -90.0F, 0.0F);
		Zombie zombie = zombie(helper, stand.add(2.0D, 0.0D, 0.0D));
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, stand.add(-8.0D, 0.0D, 0.0D), lone, lone.add(-8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					double before = blood(player);
					MoveService.press(player, back, MoveStrike.Prediction.NONE);
					helper.assertTrue(player.getX() < stand.x - 1.5D, "the back press did not reverse: " + player.getX());
					helper.assertTrue(close(before - blood(player), price(player, "umbral_reversal", 90.0D)),
							"Reversal was not paid as its gesture: " + (before - blood(player)));
					helper.assertTrue(stateTicks(zombie, SchoolState.OBSCURED) == ShadeStepRules.REVERSAL_OBSCURED_TICKS,
							"Reversal Obscured the near zombie " + stateTicks(zombie, SchoolState.OBSCURED) + " ticks, not 80");
					helper.assertTrue(ManipulationInit.umbral_reversal.get().getCooldownTicks() == 100
							&& coolingFromNow(player, ManipulationInit.umbral_reversal.get()), "the gesture did not start Reversal's 100 ticks");
					helper.assertTrue(player.getX() >= stand.x - ShadeStepRules.REVERSAL_FAR - 0.01D && player.getX() <= stand.x - ShadeStepRules.REVERSAL_NEAR_LANDING + 0.01D,
							"Reversal landed " + (stand.x - player.getX()) + " back, not 2 to 8");
					double aloneBefore = blood(alone.player);
					MoveService.press(alone.player, back, MoveStrike.Prediction.NONE);
					helper.assertTrue(Math.abs(alone.player.getX() - lone.x) < 1.0E-6D && alone.player.getDeltaMovement().x < -0.3D,
							"with nothing near the back press was not the plain rush");
					helper.assertTrue(close(aloneBefore - blood(alone.player), price(alone.player, "blood_rush", MovesetTuning.get().rushMl())),
							"the lone back rush was not paid through Blood Rush");
					face(player, stand, -90.0F, 0.0F);
				})
				// The step's own rest (24 ticks) is over; Reversal's (100) is not.
				.thenWaitUntil(() -> helper.assertTrue(STEP.readyIn(player) == 0, "the step is still resting"))
				.thenExecute(() -> {
					try {
						double before = blood(player);
						MoveService.press(player, back, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - stand.x) < 1.0E-6D && player.getDeltaMovement().x < -0.3D,
								"a resting Reversal still answered the back press");
						helper.assertTrue(close(before - blood(player), price(player, "blood_rush", MovesetTuning.get().rushMl())),
								"the back rush was not paid through Blood Rush");
					} finally {
						zombie.discard();
						captured.close();
						alone.close();
					}
				})
				.thenSucceed();
	}

	/** A step that lands against a wall, the key still held: plain blood's latch takes it and the caster clings. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stepThenHoldClings(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step", "venous_cling");
		for (int y = 1; y <= 4; y++) {
			for (int z = 6; z <= 8; z++) helper.getLevel().setBlock(at(helper, 11, y, z), Blocks.STONE.defaultBlockState(), 2);
		}
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, stand.add(8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - (stand.x + 8.0D)) < 0.01D, "the step did not land by the wall: " + player.getX());
						player.setDeltaMovement(Vec3.ZERO);
						MoveService.latch(player);
						helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the held key did not cling after the step");
					} finally {
						HemoCapabilityAccess.getCling(player).clear();
						captured.close();
					}
				})
				.thenSucceed();
	}

	// ── Blood Eclipse ──

	/** Let go inside the quick window: the cone (its Obscured and price), and no dome pulse paid or carried. */
	@GameTest(template = EMPTY, batch = SHADE_BATCH, timeoutTicks = 40)
	public static void eclipseQuickReleaseCastsCone(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "blood_eclipse");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk husk = husk(helper, stand.add(0.0D, 0.0D, 6.0D), 180.0F);
			try {
				double before = blood(player);
				pressStaff(player);
				for (int i = 0; i < MovesetTuning.get().quickReleaseTicks() - 1; i++) {
					heavy(player);
					helper.assertTrue(DarkFields.carried(player) == null, "a dome was carried inside the quick window");
				}
				helper.assertTrue(blood(player) == before, "the quick window paid for a dome");
				release(player);
				helper.assertTrue(SchoolStates.has(husk, SchoolState.OBSCURED) && lost(husk) > 0.0F, "the cone did not strike");
				helper.assertTrue(landed(player, husk, "blood_eclipse", lost(husk), 3.0D), "the cone struck " + lost(husk) + ", not 3 x Mastery");
				helper.assertTrue(stateTicks(husk, SchoolState.OBSCURED) == 100L,
						"the cone Obscured the husk " + stateTicks(husk, SchoolState.OBSCURED) + " ticks, not 100");
				helper.assertTrue(close(before - blood(player), price(player, "blood_eclipse", 300.0D)),
						"the cone was not paid as its cast: " + (before - blood(player)));
				helper.assertTrue(ManipulationInit.blood_eclipse.get().getCooldownTicks() == 45
						&& coolingFromNow(player, ManipulationInit.blood_eclipse.get()), "the cone did not rest its 45 ticks");
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** The cone resting: a tap carries no shade on any tick and pays nothing. */
	@GameTest(template = EMPTY, batch = SHADE_BATCH, timeoutTicks = 40)
	public static void eclipseTapOnCooldownCarriesNoShade(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "blood_eclipse");
			face(player, feet(helper, 10.5D, 1.5D), 0.0F, 0.0F);
			ManipulationInit.blood_eclipse.get().restartCooldown(player);
			double before = blood(player);
			pressStaff(player);
			for (int i = 0; i < MovesetTuning.get().quickReleaseTicks() - 1; i++) {
				heavy(player);
				helper.assertTrue(DarkFields.carried(player) == null, "a resting cone's tap carried a dome");
			}
			release(player);
			helper.assertTrue(DarkFields.carried(player) == null, "a resting cone's tap left a dome");
			helper.assertTrue(blood(player) == before, "a resting cone's tap was paid: " + (before - blood(player)));
		}
		helper.succeed();
	}

	// ── The Rend ──

	/** A quick release rends the Obscured husk (5 + 4) through Umbral Rend's cast; with none Obscured, refused and unpaid. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rendFamilyQuickReleaseRendsObscured(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer bare = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "umbral_rend");
			tenebris(bare.player, "umbral_rend");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			face(bare.player, feet(helper, 3.5D, 1.5D), 0.0F, 0.0F);
			Husk husk = husk(helper, stand.add(0.0D, 0.0D, 5.0D), 180.0F);
			Husk plain = husk(helper, feet(helper, 3.5D, 6.5D), 180.0F);
			try {
				// Nothing Obscured anywhere yet: the bare caster's Rend is refused before it is paid.
				double bareBefore = blood(bare.player);
				pressStaff(bare.player);
				for (int i = 0; i < 3; i++) heavy(bare.player);
				release(bare.player);
				helper.assertTrue(blood(bare.player) == bareBefore && lost(plain) == 0.0F, "a Rend with nothing Obscured was paid");

				SchoolStates.apply(player, husk, SchoolState.OBSCURED, 200);
				double before = blood(player);
				pressStaff(player);
				for (int i = 0; i < 3; i++) heavy(player);
				release(player);
				helper.assertTrue(rended(player, husk, UmbralRendManip.BASE_DAMAGE),
						"the quick release rent the Obscured husk for " + lost(husk) + ", not 5 x Mastery + 4");
				helper.assertTrue(!SchoolStates.has(husk, SchoolState.OBSCURED), "the Rend did not spend the Obscured");
				helper.assertTrue(effectTicks(husk, EffectInit.blood_loss) == 100, "the Rend bled the husk " + effectTicks(husk, EffectInit.blood_loss) + " ticks, not 100");
				helper.assertTrue(close(before - blood(player), price(player, "umbral_rend", 450.0D)),
						"the Rend was not paid as its cast: " + (before - blood(player)));
				helper.assertTrue(ManipulationInit.umbral_rend.get().getCooldownTicks() == 80
						&& coolingFromNow(player, ManipulationInit.umbral_rend.get()), "the Rend did not rest its 80 ticks");
			} finally {
				husk.discard();
				plain.discard();
			}
		}
		helper.succeed();
	}

	/** Two Obscured husks, the aim held on one past the quick window: it is stitched, and takes the Rend harder. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rendFamilySeamMarksByAim(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "umbral_rend");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk aimed = husk(helper, stand.add(0.0D, 0.0D, 5.0D), 180.0F);
			Husk aside = husk(helper, stand.add(3.0D, 0.0D, 5.0D), 180.0F);
			try {
				SchoolStates.apply(player, aimed, SchoolState.OBSCURED, 200);
				SchoolStates.apply(player, aside, SchoolState.OBSCURED, 200);
				pressStaff(player);
				for (int i = 0; i < MovesetTuning.get().quickReleaseTicks() + 2; i++) heavy(player);
				helper.assertTrue(UmbralRendFamilySculpting.seamed(player).equals(List.of(aimed.getId())),
						"the seam did not stitch the aimed husk alone: " + UmbralRendFamilySculpting.seamed(player));
				release(player);
				helper.assertTrue(rended(player, aside, UmbralRendManip.BASE_DAMAGE),
						"the unstitched husk took " + lost(aside) + ", not the Rend's 5 x Mastery + 4");
				helper.assertTrue(rended(player, aimed, UmbralRendManip.BASE_DAMAGE + UmbralRendFamilyRules.SEAM_BONUS),
						"the stitched husk took " + lost(aimed) + ", not 7 x Mastery + 4");
				helper.assertTrue(effectTicks(aimed, EffectInit.blood_loss) == UmbralRendFamilyRules.SEAM_BLOOD_LOSS_TICKS,
						"the stitched husk bleeds " + effectTicks(aimed, EffectInit.blood_loss) + " ticks, not 160");
				helper.assertTrue(effectTicks(aside, EffectInit.blood_loss) == 100, "the unstitched husk bleeds " + effectTicks(aside, EffectInit.blood_loss) + " ticks, not 100");
			} finally {
				aimed.discard();
				aside.discard();
			}
		}
		helper.succeed();
	}

	/** Held to 80 with Eclipse Well unlocked: a well at the aim. With Rend under its third level the release is the Rend. */
	@GameTest(template = EMPTY, batch = SHADE_BATCH, timeoutTicks = 40)
	public static void rendFamilyFullChargePlacesWell(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer early = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "umbral_rend", "eclipse_well");
			tenebris(early.player, "umbral_rend");
			Vec3 stand = feet(helper, 4.5D, 1.5D);
			Vec3 earlyStand = feet(helper, 16.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			face(early.player, earlyStand, 0.0F, 0.0F);
			Husk target = husk(helper, earlyStand.add(0.0D, 0.0D, 5.0D), 180.0F);
			try {
				pressStaff(player);
				for (int i = 0; i < 80; i++) heavy(player);
				double wellCost = castCost(player, "eclipse_well", ManipulationInit.eclipse_well.get().getRequiredChargeTicks());
				double before = blood(player);
				release(player);
				Vec3 aim = player.getEyePosition().add(player.getLookAngle().scale(12.0D));
				helper.assertTrue(ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(aim)),
						"a full charge placed no well at the aim");
				helper.assertTrue(close(before - blood(player), wellCost), "the full Well cost " + (before - blood(player)) + ", not its own " + wellCost);
				helper.assertTrue(ManipulationInit.eclipse_well.get().getCooldownTicks() == 140
						&& coolingFromNow(player, ManipulationInit.eclipse_well.get()), "the Well's cast did not rest its 140 ticks");
				// A full well is seven blocks wide: shade six blocks from its middle, none at eight.
				helper.assertTrue(ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(aim.add(6.0D, 0.0D, 0.0D))),
						"the full well does not reach six blocks out");
				helper.assertTrue(!ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(aim.add(8.5D, 0.0D, 0.0D))),
						"the full well reaches past its seven blocks");

				SchoolStates.apply(early.player, target, SchoolState.OBSCURED, 200);
				pressStaff(early.player);
				for (int i = 0; i < 80; i++) heavy(early.player);
				release(early.player);
				Vec3 earlyAim = early.player.getEyePosition().add(early.player.getLookAngle().scale(12.0D));
				helper.assertTrue(!ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(earlyAim)),
						"a Rend under its third level placed a well");
				helper.assertTrue(lost(target) > 0.0F, "a Rend under its third level did not rend on release");
			} finally {
				target.discard();
			}
		}
		helper.succeed();
	}

	/** With one's own well standing, the attack button during the Rend's hold lapses it, and the release casts nothing. */
	@GameTest(template = EMPTY, batch = SHADE_BATCH, timeoutTicks = 40)
	public static void rendFamilyAccentLapsesWell(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			tenebris(player, "umbral_rend", "eclipse_well");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Vec3 centre = stand.add(0.0D, 1.0D, 8.0D);
			ManipulationReactiveEvents.createEclipseWell(helper.getLevel(), centre, 3.0D, 400, player.getUUID(), 0.0F, false);
			helper.assertTrue(ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(centre)), "no well stood");
			pressStaff(player);
			heavy(player);
			double before = blood(player);
			helper.assertTrue(SculptingSessions.accent(player), "the accent did not lapse the well");
			helper.assertTrue(!ManipulationReactiveEvents.isEclipseDarkness(helper.getLevel(), BlockPos.containing(centre)),
					"the well still stands after the accent");
			release(player);
			helper.assertTrue(blood(player) == before, "the release after the accent cast something");
		}
		helper.succeed();
	}

	// ── Short blood, and a player in play ──

	/** Too little blood for a step: nothing is paid and nothing moves, and the press does not fall to the rush. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void stepShortOfBloodMovesNothing(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "umbral_step", "blood_rush");
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, stand.add(8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(5.0D);
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - stand.x) < 1.0E-6D, "a step short of blood moved the caster");
						helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-8D, "a step short of blood fell to the rush");
						helper.assertTrue(blood(player) == 5.0D, "a step short of blood was paid");
						helper.assertTrue(STEP.readyIn(player) == 0, "a step short of blood started its rest");
					} finally {
						captured.close();
					}
				})
				.thenSucceed();
	}

	/**
	 * A player in play, ticked as the server ticks one: the slip's cue goes up and stays drawn, a real blow through the
	 * hurt pipeline is slipped, the slip re-forms on its own sixty ticks and its cue is drawn again; and the tap's later
	 * tails land on their own ticks, each what the first did.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void slipAndTapOnAPlayerInPlay(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		tenebris(player, "blood_eclipse", "void_shroud", "gloam_laceration");
		CapturedPlayer.endSpawnProtection(player);
		Vec3 stand = feet(helper, 10.5D, 3.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk striker = husk(helper, stand.add(2.0D, 0.0D, 0.0D), 90.0F);
		Husk target = husk(helper, stand.add(0.0D, 0.0D, 4.0D), 180.0F);
		long[] at = { -1L, -1L };
		int[] drawnCues = { 0 };
		float[] tap = { 0.0F };
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand))
				.thenExecute(() -> {
					raiseGuard(player);
					player.doTick();
					player.doTick();
					helper.assertTrue(VeilSlip.up(player), "the ticked player's sneaking hold did not draw the slip: " + sessionOf(player));
					helper.assertTrue(slipCues(captured) > 0, "the slip's cue ticker sent no drawn cue");
					float health = player.getHealth();
					helper.assertTrue(!player.hurt(player.damageSources().mobAttack(striker), 5.0F) || player.getHealth() == health,
							"a real blow landed through the slip");
					helper.assertTrue(player.getHealth() == health, "a real blow took health through the slip: " + (health - player.getHealth()));
					helper.assertTrue(VeilSlip.spent(player) && SchoolStates.has(striker, SchoolState.OBSCURED), "the real blow was not slipped");
					at[0] = helper.getLevel().getGameTime();
					drawnCues[0] = slipCues(captured);
				})
				.thenWaitUntil(() -> {
					player.doTick();
					if (helper.getLevel().getGameTime() - at[0] < VeilSlipRules.RECHARGE_TICKS - 1) {
						helper.assertTrue(!VeilSlip.up(player) && GuardService.hasSession(player), "the spent slip did not stand the plain block in");
					}
					helper.assertTrue(VeilSlip.up(player), "the slip has not re-formed yet");
					if (at[1] < 0L) at[1] = helper.getLevel().getGameTime();
				})
				.thenExecute(() -> {
					long recharge = at[1] - at[0];
					helper.assertTrue(Math.abs(recharge - VeilSlipRules.RECHARGE_TICKS) <= 1L, "the slip re-formed after " + recharge + " ticks, not 60");
					player.doTick();
					helper.assertTrue(slipCues(captured) > drawnCues[0], "the re-formed slip's cue was not drawn again");
					lowerGuard(player);
					player.doTick();
					float before = lost(target);
					helper.assertTrue(MovesetDispatcher.light(player), "the ticked player's tap was refused");
					tap[0] = lost(target) - before;
					helper.assertTrue(tap[0] > 0.0F, "the tap's first tail missed");
				})
				.thenExecuteAfter(2 * com.vincenthuto.hemomancy.common.manipulation.verb.strand.LashStyle.TAIL_GAP + 1, () -> {
					try {
						helper.assertTrue(Math.abs(lost(target) - 3.0F * tap[0]) < 0.05F,
								"the tap's three tails landed " + lost(target) + ", not three of " + tap[0]);
					} finally {
						lowerGuard(player);
						striker.discard();
						target.discard();
						captured.close();
					}
				})
				.thenSucceed();
	}

	/** How many drawn slip cues the caster's client has been sent. */
	private static int slipCues(CapturedPlayer captured) {
		return (int) captured.sent(com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket.class).stream()
				.filter(cue -> cue.form() == com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.VEIL_SLIP
						&& cue.count() == VeilSlipRules.CUE_DRAWN)
				.count();
	}

	// ── The claws ──

	/** With the baghnakh out, the sneaking use slips (through the form's guard) and the press steps. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void clawsTakeTenebrisGuardAndStep(GameTestHelper helper) {
		darkRoom(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, "conjure_claws", "conjure_claws");
		learn(player, "void_shroud");
		learn(player, "umbral_step");
		holdForm(player, new ItemStack(ItemInit.living_baghnakh.get()), LivingStaffWeaponFormRules.CONJURE_CLAWS);
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		face(player, stand, -90.0F, 0.0F);
		helper.startSequence()
				.thenWaitUntil(() -> settled(helper, true, stand, stand.add(8.0D, 0.0D, 0.0D)))
				.thenExecute(() -> {
					try {
						player.setShiftKeyDown(true);
						player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
						useTick(player);
						helper.assertTrue("void_shroud".equals(sessionOf(player)) && VeilSlip.up(player),
								"the claws' sneaking use did not draw the slip: " + sessionOf(player));
						player.stopUsingItem();
						SculptingSessions.end(player, true);
						player.setShiftKeyDown(false);
						MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.NONE);
						helper.assertTrue(Math.abs(player.getX() - (stand.x + 8.0D)) < 0.01D,
								"the press did not step with the claws out: " + player.getX());
					} finally {
						player.setShiftKeyDown(false);
						captured.close();
					}
				})
				.thenSucceed();
	}
}
