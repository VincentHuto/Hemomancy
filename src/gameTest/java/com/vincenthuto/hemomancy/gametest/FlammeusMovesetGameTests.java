package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryGuard;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMoveRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeeds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SmallFireball;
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
 * Blood moveset, stage 3: Flammeus. The sear (Searing Lash's tap burns the strand's whole length), Cautery (the guard
 * that banks the heat of what it stops and vents it on release), the Updraft (a jet off footing, its forms on the key's
 * gestures, the hold a hang and a slam) and the vitric seed (Vitric Combustion held at the aim, blown on release,
 * annealed on the attack button). Each wakes only when its memory is known, pays through its owner, and lets go when the
 * blood runs short. The caster is a captured player who is never ticked, so a test drives the movement key's tick
 * ({@code MoveService.tick}) and the held slot ({@code useTick}, {@code heavy}) itself.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class FlammeusMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final double HP = 300.0D;
	private static final float EPS = 1.0E-3F;

	private FlammeusMovesetGameTests() {
	}

	// ── Fixtures ──

	/** A still husk with plenty of health, never knocked about by its own resistance. */
	private static Husk husk(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		husk.setHealth((float) HP);
		// Only a move's own throw moves it: a blow's vanilla knockback does not.
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static Zombie zombie(GameTestHelper helper, Vec3 feet) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.moveTo(feet.x, feet.y, feet.z, 180.0F, 0.0F);
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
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

	/** {@code family} active (equipped and selected), each of {@code known} learned, the Staff in the weapon grip. */
	private static void flammeus(ServerPlayer player, String family, String... known) {
		prepare(player, 4_000.0D, family, family);
		for (String id : known) learn(player, id);
		holdStaff(player);
	}

	private static float lost(LivingEntity body) {
		return (float) (HP - body.getHealth());
	}

	private static boolean searing(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.SEARING);
	}

	/** Ticks of Searing {@code body} has left. */
	private static long searingFor(LivingEntity body) {
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(SchoolState.SEARING);
		return entry == null ? 0L : entry.expires - body.level().getGameTime();
	}


	/** Health lost from its own maximum (a creature not made by {@link #husk}). */
	private static float wounded(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static LivingDamageEvent.Pre hit(ServerPlayer player, DamageSource source, float amount) {
		return new LivingDamageEvent.Pre(player, new DamageContainer(source, amount));
	}

	/** Whether a pulse's payment came to its price: the pulse path's own multipliers may move it by a hair. */
	private static boolean close(double paid, double price) {
		return paid > 0.0D && Math.abs(paid - price) <= price * 0.01D + 1.0E-6D;
	}

	private static double price(ServerPlayer player, String owner, double base) {
		return base * ManipulationCostLedger.collect(player, ManipulationInit.getByName(owner), 1.0D, null).totalMultiplier();
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static void holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
	}

	// ── The sear ──

	/** Vitric Combustion active and Searing Lash known, not carried: the click taps a lone husk and lays Searing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void searingTapIsTheLightWithVitricActive(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "vitric_combustion");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.searing_lash.get()::equals).isEmpty(),
					"an unknown Searing Lash answered the light");
			learn(player, "searing_lash");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk lone = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
			try {
				helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.searing_lash.get()::equals)
						.isPresent(), "Searing Lash is not the light with Vitric Combustion active");
				helper.assertTrue(MovesetDispatcher.light(player), "the click was refused");
				helper.assertTrue(landed(player, lone, "searing_lash", lost(lone), 7.0D), "the sear's lone tip took " + lost(lone) + ", not the whole tap's 7 x mastery");
				helper.assertTrue(searingFor(lone) == 80L, "the sear laid " + searingFor(lone) + " ticks of Searing, not 80");
			} finally {
				lone.discard();
			}
		}
		helper.succeed();
	}

	/** Three husks in a file down the look: the far one is the tip and takes twice what each near one takes; all burn. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void searSearsEveryBodyOnTheLine(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "vitric_combustion", "searing_lash");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk first = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
			Husk second = husk(helper, stand.add(0.0D, 0.0D, 3.5D));
			Husk tip = husk(helper, stand.add(0.0D, 0.0D, 4.5D));
			Husk aside = husk(helper, stand.add(1.6D, 0.0D, 3.5D));
			try {
				helper.assertTrue(MovesetDispatcher.light(player), "the sear was refused");
				helper.assertTrue(landed(player, first, "searing_lash", lost(first), 3.5D) && landed(player, second, "searing_lash", lost(second), 3.5D),
						"the length did not take its 3.5 x mastery share: " + lost(first) + ", " + lost(second));
				helper.assertTrue(landed(player, tip, "searing_lash", lost(tip), 7.0D), "the tip did not take the whole tap's 7 x mastery: " + lost(tip));
				for (Husk burnt : List.of(first, second, tip)) {
					helper.assertTrue(searingFor(burnt) == 80L, "a body on the line burns " + searingFor(burnt) + " ticks, not 80");
				}
				helper.assertTrue(lost(aside) == 0.0F && !searing(aside), "a husk off the line was struck");
				double paid = 4_000.0D - blood(player);
				helper.assertTrue(Math.abs(paid - price(player, "searing_lash", 24.0D)) < 1.0E-6D,
						"the line was not paid once: " + paid);
			} finally {
				first.discard();
				second.discard();
				tip.discard();
				aside.discard();
			}
		}
		helper.succeed();
	}

	/** A wall cuts the line: the husk in front of it is the tip, the one behind is untouched. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void searStopsAtAWall(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "vitric_combustion", "searing_lash");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			for (int x = 9; x <= 12; x++) for (int y = 1; y <= 3; y++) helper.getLevel().setBlock(at(helper, x, y, 6), Blocks.STONE.defaultBlockState(), 2);
			Husk front = husk(helper, stand.add(0.0D, 0.0D, 3.0D));
			Husk behind = husk(helper, stand.add(0.0D, 0.0D, 6.5D));
			try {
				helper.assertTrue(MovesetDispatcher.light(player), "the sear was refused");
				helper.assertTrue(landed(player, front, "searing_lash", lost(front), 7.0D) && searing(front),
						"the husk before the wall was not the tip: " + lost(front));
				helper.assertTrue(lost(behind) == 0.0F && !searing(behind), "the sear reached through the wall");
			} finally {
				front.discard();
				behind.discard();
			}
		}
		helper.succeed();
	}

	/** Nothing on the line: the sear still burns its length and is paid, and the tap's gap runs. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void searWithNoBodyIsPaid(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "vitric_combustion", "searing_lash");
			face(player, feet(helper, 10.5D, 1.5D), 0.0F, 0.0F);
			helper.assertTrue(MovesetDispatcher.light(player), "an empty line was refused");
			helper.assertTrue(Math.abs(4_000.0D - blood(player) - price(player, "searing_lash", 24.0D)) < 1.0E-6D,
					"an empty line was not paid");
			helper.assertTrue(!MovesetDispatcher.light(player), "a second sear came inside the tap's gap");
		}
		helper.succeed();
	}

	/** Blood Lash's tap down the same file strikes only the first husk: the trait is Searing Lash's alone. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void plainTapStillStopsAtTheFirstBody(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "blood_lash");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk first = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
			Husk second = husk(helper, stand.add(0.0D, 0.0D, 3.5D));
			Husk third = husk(helper, stand.add(0.0D, 0.0D, 4.5D));
			try {
				helper.assertTrue(StrandService.tap(player), "the whip tap was refused");
				helper.assertTrue(lost(first) > 0.0F, "the whip tap missed the first husk");
				helper.assertTrue(lost(second) == 0.0F && lost(third) == 0.0F, "the whip tap ran past the first body");
			} finally {
				first.discard();
				second.discard();
				third.discard();
			}
		}
		helper.succeed();
	}

	// ── Cautery ──

	/** Cautery and the Updraft are Flammeus's school moves: known is enough, never a heavy family at the Cradle. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void cauteryAndUpdraftAreNotOnTheWeaponRing(GameTestHelper helper) {
		var rebuke = ManipulationInit.cauterizing_rebuke.get();
		var updraft = ManipulationInit.scalding_updraft.get();
		for (var school : List.of(rebuke, updraft)) {
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.role(school).orElse(null) == com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Role.SCHOOL,
					school.getName() + " is not a school move: " + com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.role(school));
			helper.assertTrue(!Moveset.heavyFamily(school), school.getName() + " is a heavy family");
		}
		helper.assertTrue(Moveset.schoolOwner(EnumBloodTemper.FLAMMEUS, MovesetSlot.GUARD).filter(rebuke::equals).isPresent(),
				"Cauterizing Rebuke is not Flammeus's guard");
		helper.assertTrue(Moveset.schoolOwner(EnumBloodTemper.FLAMMEUS, MovesetSlot.MOVE).filter(updraft::equals).isPresent(),
				"Scalding Updraft is not Flammeus's movement");
		helper.assertTrue(Moveset.heavyFamily(ManipulationInit.vitric_combustion.get()),
				"Vitric Combustion is not a heavy family the Cradle can choose");
		helper.succeed();
	}

	/** Rebuke unknown, the sneaking hold is the plain block (half); known, it is Cautery (40%), paid through Rebuke. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryWakesOnlyWhenRebukeKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration");
			Vec3 stand = feet(helper, 10.5D, 3.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie striker = zombie(helper, stand.add(0.0D, 0.0D, 2.0D));
			try {
				raiseGuard(player);
				useTick(player);
				helper.assertTrue(GuardService.hasSession(player) && !CauteryGuard.raised(player), "the plain block did not answer");
				LivingDamageEvent.Pre plain = hit(player, player.damageSources().mobAttack(striker), 10.0F);
				DamageStages.defenders(plain);
				helper.assertTrue(Math.abs(plain.getNewDamage() - 5.0F) < EPS, "the plain block did not halve: " + plain.getNewDamage());
				release(player);

				learn(player, "cauterizing_rebuke");
				double before = blood(player);
				raiseGuard(player);
				useTick(player);
				helper.assertTrue("cauterizing_rebuke".equals(sessionOf(player)) && CauteryGuard.raised(player),
						"the sneaking hold did not raise Cautery: " + sessionOf(player));
				helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in under Cautery");
				helper.assertTrue(close(before - blood(player), price(player, "cauterizing_rebuke", CauteryRules.UPKEEP_ML)),
						"Cautery's first upkeep at the raise was " + (before - blood(player)) + ", not 3 mL");
				double raised = blood(player);
				LivingDamageEvent.Pre met = hit(player, player.damageSources().mobAttack(striker), 10.0F);
				DamageStages.defenders(met);
				helper.assertTrue(Math.abs(met.getNewDamage() - 6.0F) < EPS, "Cautery did not take 40% off: " + met.getNewDamage());
				helper.assertTrue(close(raised - blood(player), price(player, "cauterizing_rebuke", 4.0D * CauteryRules.ML_PER_POINT)),
						"the four points taken off cost " + (raised - blood(player)) + ", not 3 mL a point");
				release(player);
			} finally {
				player.setShiftKeyDown(false);
				striker.discard();
			}
		}
		helper.succeed();
	}

	/** A blow in the hot raise banks double; a blow late in a raise single; a raise within 10 ticks of a lower is never hot. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void cauteryBanksHeatAndDoublesOnTheHotRaise(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
		Vec3 stand = feet(helper, 10.5D, 3.5D);
		face(player, stand, 0.0F, 0.0F);
		Zombie striker = zombie(helper, stand.add(0.0D, 0.0D, 2.0D));
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
				})
				.thenExecuteAfter(3, () -> {
					CauteryGuard.block(hit(player, player.damageSources().mobAttack(striker), 5.0F));
					helper.assertTrue(Math.abs(CauteryGuard.heat(player) - 4.0D) < EPS,
							"a blow in the hot raise did not bank double: " + CauteryGuard.heat(player));
					release(player);
				})
				.thenExecuteAfter(12, () -> {
					raiseGuard(player);
					useTick(player);
				})
				.thenExecuteAfter(20, () -> {
					CauteryGuard.block(hit(player, player.damageSources().mobAttack(striker), 5.0F));
					helper.assertTrue(Math.abs(CauteryGuard.heat(player) - 2.0D) < EPS,
							"a blow at tick 20 did not bank single: " + CauteryGuard.heat(player));
					release(player);
				})
				.thenExecuteAfter(2, () -> {
					raiseGuard(player);
					useTick(player);
				})
				.thenExecuteAfter(2, () -> {
					CauteryGuard.block(hit(player, player.damageSources().mobAttack(striker), 5.0F));
					helper.assertTrue(Math.abs(CauteryGuard.heat(player) - 2.0D) < EPS,
							"a raise right after a lower was hot: " + CauteryGuard.heat(player));
					release(player);
					player.setShiftKeyDown(false);
					striker.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** A blaze's shot from the front is drunk whole and banked; the same from behind is not; lava still burns. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryDrinksAimedFireOnly(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
			Vec3 stand = feet(helper, 10.5D, 6.5D);
			face(player, stand, 0.0F, 0.0F);
			Blaze blaze = EntityType.BLAZE.create(helper.getLevel());
			blaze.moveTo(stand.x, stand.y, stand.z + 5.0D, 180.0F, 0.0F);
			try {
				raiseGuard(player);
				useTick(player);
				double before = blood(player);
				LivingDamageEvent.Pre front = hit(player, player.damageSources().fireball(shot(helper, blaze, stand.add(0.0D, 1.0D, 2.0D),
						new Vec3(0.0D, 0.0D, -1.0D)), blaze), 5.0F);
				DamageStages.defenders(front);
				helper.assertTrue(front.getNewDamage() < EPS, "the aimed shot was not drunk whole: " + front.getNewDamage());
				// Drunk inside the hot raise: 1 heat a point, doubled.
				helper.assertTrue(Math.abs(CauteryGuard.heat(player) - 5.0D * CauteryRules.HOT_MULTIPLIER) < EPS,
						"the hot drink of 5 points banked " + CauteryGuard.heat(player) + ", not 10");
				helper.assertTrue(close(before - blood(player), price(player, "cauterizing_rebuke", 5.0D * CauteryRules.DRINK_ML_PER_POINT)),
						"the drink cost " + (before - blood(player)) + ", not 1.5 mL a point");
				double heat = CauteryGuard.heat(player);
				LivingDamageEvent.Pre back = hit(player, player.damageSources().fireball(shot(helper, blaze, stand.add(0.0D, 1.0D, -2.0D),
						new Vec3(0.0D, 0.0D, 1.0D)), blaze), 5.0F);
				DamageStages.defenders(back);
				helper.assertTrue(Math.abs(back.getNewDamage() - 5.0F) < EPS, "a shot from behind was met: " + back.getNewDamage());
				LivingDamageEvent.Pre lava = hit(player, player.damageSources().lava(), 4.0F);
				DamageStages.defenders(lava);
				helper.assertTrue(Math.abs(lava.getNewDamage() - 4.0F) < EPS, "lava was met");
				helper.assertTrue(CauteryGuard.heat(player) == heat, "a blow not met banked heat");
				release(player);
			} finally {
				player.setShiftKeyDown(false);
				blaze.discard();
			}
		}
		helper.succeed();
	}

	/** A small fireball at {@code at} flying along {@code motion}, shot by {@code owner}. */
	private static SmallFireball shot(GameTestHelper helper, Blaze owner, Vec3 at, Vec3 motion) {
		SmallFireball ball = new SmallFireball(EntityType.SMALL_FIREBALL, helper.getLevel());
		ball.setOwner(owner);
		ball.setPos(at.x, at.y, at.z);
		ball.setDeltaMovement(motion);
		return ball;
	}

	/** Standing in painted fire and set alight while guarding: health lost, no heat. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryBanksNothingFromOwnFire(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
			face(player, feet(helper, 10.5D, 6.5D), 0.0F, 0.0F);
			try {
				raiseGuard(player);
				useTick(player);
				for (DamageSource burn : List.of(player.damageSources().inFire(), player.damageSources().onFire())) {
					LivingDamageEvent.Pre event = hit(player, burn, 2.0F);
					DamageStages.defenders(event);
					helper.assertTrue(Math.abs(event.getNewDamage() - 2.0F) < EPS, "standing fire was met: " + burn.getMsgId());
				}
				helper.assertTrue(CauteryGuard.heat(player) == 0.0D, "standing fire banked heat");
				release(player);
			} finally {
				player.setShiftKeyDown(false);
			}
		}
		helper.succeed();
	}

	/** Below 6 heat a striker gains nothing; at 6 it is scalded the next tick for 1 heat; an arrow never scalds. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void cauteryScaldsOnlyWhenHot(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
		Vec3 stand = feet(helper, 10.5D, 3.5D);
		face(player, stand, 0.0F, 0.0F);
		Zombie cold = zombie(helper, stand.add(-0.8D, 0.0D, 2.0D));
		Zombie hot = zombie(helper, stand.add(0.8D, 0.0D, 2.0D));
		Skeleton archer = EntityType.SKELETON.create(helper.getLevel());
		archer.moveTo(stand.x, stand.y, stand.z + 6.0D, 180.0F, 0.0F);
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
				})
				// Out of the hot raise, so each blow banks what it takes and no more.
				.thenExecuteAfter(8, () -> {
					CauteryGuard.setHeat(player, 3.0D);
					CauteryGuard.block(hit(player, player.damageSources().mobAttack(cold), 2.0F));
					helper.assertTrue(!MovesetTicks.running(player, "flammeus.cautery_scald"), "a cool guard queued a scald");
					CauteryGuard.setHeat(player, 6.0D);
					CauteryGuard.block(hit(player, player.damageSources().mobAttack(hot), 2.0F));
					helper.assertTrue(MovesetTicks.running(player, "flammeus.cautery_scald"), "a hot guard queued no scald");
					helper.assertTrue(Math.abs(CauteryGuard.heat(player) - 5.8D) < EPS,
							"the scald did not cost one heat: " + CauteryGuard.heat(player));
					helper.assertTrue(!SchoolStates.has(hot, SchoolState.SEARING), "the scald landed inside the damage stage");
				})
				.thenExecuteAfter(1, () -> {
					// The zombies burn in the daylight on their own ticks: the scald is read across its own tick of the moveset.
					float unscalded = wounded(hot);
					MoveService.tick(player);
					helper.assertTrue(SchoolStates.has(hot, SchoolState.SEARING), "the hot guard's striker was not scalded");
					helper.assertTrue(searingFor(hot) == CauteryRules.SCALD_SEARING_TICKS,
							"the scald laid " + searingFor(hot) + " ticks of Searing, not " + CauteryRules.SCALD_SEARING_TICKS);
					helper.assertTrue(landed(player, hot, "cauterizing_rebuke", wounded(hot) - unscalded, CauteryRules.SCALD_DAMAGE),
							"the scald dealt " + (wounded(hot) - unscalded) + ", not " + CauteryRules.SCALD_DAMAGE + " x mastery");
					helper.assertTrue(!SchoolStates.has(cold, SchoolState.SEARING), "the cool guard's striker was scalded");
					CauteryGuard.setHeat(player, 8.0D);
					Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
					arrow.setOwner(archer);
					arrow.setPos(stand.x, stand.y + 1.0D, stand.z + 2.0D);
					arrow.setDeltaMovement(0.0D, 0.0D, -2.0D);
					CauteryGuard.block(hit(player, player.damageSources().arrow(arrow, archer), 2.0F));
					helper.assertTrue(!MovesetTicks.running(player, "flammeus.cautery_scald"), "an arrow was scalded");
					release(player);
					player.setShiftKeyDown(false);
					cold.discard();
					hot.discard();
					archer.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** The release vents forward: the struck husk and one behind it in the fan burn; one behind the caster does not. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryVentsForwardOnRelease(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
			Vec3 stand = feet(helper, 10.5D, 4.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk struck = husk(helper, stand.add(0.0D, 0.0D, 3.0D));
			Husk fanned = husk(helper, stand.add(0.0D, 0.0D, 5.0D));
			Husk behind = husk(helper, stand.add(0.0D, 0.0D, -3.0D));
			try {
				raiseGuard(player);
				useTick(player);
				CauteryGuard.setHeat(player, 6.0D);
				double before = blood(player);
				release(player);
				helper.assertTrue(!CauteryGuard.raised(player) && CauteryGuard.heat(player) == 0.0D, "the release kept its heat");
				helper.assertTrue(close(before - blood(player), price(player, "cauterizing_rebuke", 6.0D * CauteryRules.VENT_ML_PER_HEAT)),
						"the 6-heat vent cost " + (before - blood(player)) + ", not 2 mL a heat point");
				for (int tick = 0; tick < 4; tick++) MoveService.tick(player);
				double ventDamage = CauteryRules.VENT_BASE_DAMAGE + CauteryRules.VENT_DAMAGE_PER_HEAT * 6.0D;
				long ventSearing = CauteryRules.VENT_BASE_SEARING + CauteryRules.VENT_SEARING_PER_HEAT * 6L;
				for (Husk burnt : List.of(struck, fanned)) {
					helper.assertTrue(landed(player, burnt, "cauterizing_rebuke", lost(burnt), ventDamage), "a vented husk took " + lost(burnt) + ", not (1 + 0.5 x heat) x mastery");
					helper.assertTrue(searingFor(burnt) == ventSearing, "a vented husk burns " + searingFor(burnt) + " ticks, not 40 + 10 x heat");
				}
				helper.assertTrue(lost(behind) == 0.0F, "the vent struck behind the caster");
			} finally {
				player.setShiftKeyDown(false);
				struck.discard();
				fanned.discard();
				behind.discard();
			}
		}
		helper.succeed();
	}

	/** At 6 heat the vent burns Poison out for 1 health; at 5 it does not. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryVentBurnsOutPoisonAtSixHeat(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
		face(player, feet(helper, 10.5D, 4.5D), 0.0F, 0.0F);
		float[] health = new float[1];
		helper.startSequence()
				.thenExecute(() -> {
					player.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
					raiseGuard(player);
					useTick(player);
					CauteryGuard.setHeat(player, 5.0D);
					release(player);
					helper.assertTrue(player.hasEffect(MobEffects.POISON), "a vent at 5 heat burned Poison out");
					health[0] = player.getHealth();
				})
				// A tick apart: a session's pulses are paced by the tick.
				.thenExecuteAfter(1, () -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(CauteryGuard.raised(player), "the second raise did not come up");
					CauteryGuard.setHeat(player, 6.0D);
					release(player);
					helper.assertTrue(!player.hasEffect(MobEffects.POISON), "a vent at 6 heat kept Poison");
					helper.assertTrue(Math.abs(player.getHealth() - (health[0] - 1.0F)) < EPS, "burning it out did not cost 1 health");
					player.setShiftKeyDown(false);
					captured.close();
				})
				.thenSucceed();
	}

	/** An upkeep that cannot be paid drops the guard and loses the heat: no vent. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void cauteryDryDropsAndLosesHeat(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
		Vec3 stand = feet(helper, 10.5D, 4.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk ahead = husk(helper, stand.add(0.0D, 0.0D, 3.0D));
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					CauteryGuard.setHeat(player, 8.0D);
					HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
				})
				.thenExecuteAfter(21, () -> {
					useTick(player);
					helper.assertTrue(!CauteryGuard.raised(player) && CauteryGuard.heat(player) == 0.0D, "a dry guard kept its heat");
					helper.assertTrue(!player.isUsingItem(), "a dry guard was not dropped");
					for (int tick = 0; tick < 4; tick++) MoveService.tick(player);
					helper.assertTrue(lost(ahead) == 0.0F, "a dropped guard vented");
					player.setShiftKeyDown(false);
					ahead.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Heat banked in one raise is gone by the next. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cauteryHeatDoesNotOutliveTheRaise(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "cauterizing_rebuke");
		face(player, feet(helper, 10.5D, 4.5D), 0.0F, 0.0F);
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					CauteryGuard.setHeat(player, 4.0D);
					release(player);
				})
				.thenExecuteAfter(1, () -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(CauteryGuard.raised(player) && CauteryGuard.heat(player) == 0.0D,
							"the new raise kept the old heat: " + CauteryGuard.heat(player));
					release(player);
					player.setShiftKeyDown(false);
					captured.close();
				})
				.thenSucceed();
	}

	/** The Living Torch out: the sneaking use raises Cautery, not the breath, and the movement key lights the jet. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void torchFormTakesCauteryAndTheUpdraft(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "conjure_torch", "conjure_torch");
			learn(player, "cauterizing_rebuke");
			learn(player, "scalding_updraft");
			holdForm(player, new ItemStack(ItemInit.living_torch.get()), LivingStaffWeaponFormRules.CONJURE_TORCH);
			face(player, feet(helper, 10.5D, 4.5D), 0.0F, 0.0F);
			try {
				player.setShiftKeyDown(true);
				player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
				useTick(player);
				helper.assertTrue("cauterizing_rebuke".equals(sessionOf(player)) && CauteryGuard.raised(player),
						"the torch's sneaking use did not raise Cautery: " + sessionOf(player));
				player.stopUsingItem();
				SculptingSessions.end(player, true);
				player.setShiftKeyDown(false);
				player.setOnGround(true);
				MoveService.press(player, Vec3.ZERO);
				helper.assertTrue(UpdraftMove.flying(player), "the movement key did not light the jet with the torch out");
			} finally {
				player.setShiftKeyDown(false);
			}
		}
		helper.succeed();
	}

	// ── The Updraft ──

	/** Scalding Updraft unknown, the key's press is plain blood's; known, it answers the movement key. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void updraftWakesOnlyWhenScaldingKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "blood_rush");
			helper.assertTrue(Moveset.move(player).isEmpty(), "an unknown Updraft answered the movement key");
			learn(player, "scalding_updraft");
			helper.assertTrue(Moveset.move(player).filter(move -> move instanceof UpdraftMove).isPresent(),
					"the known Updraft does not answer the movement key");
		}
		helper.succeed();
	}

	/** Off footing the jet lifts at once, thrusts to near its cap, and scalds a husk under the column once. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftJetsOffFootingAndScalds(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft");
			Vec3 stand = feet(helper, 10.5D, 6.5D);
			Husk under = husk(helper, stand);
			face(player, stand.add(0.0D, 2.5D, 0.0D), 0.0F, 0.0F);
			player.setOnGround(true);
			try {
				MoveService.press(player, Vec3.ZERO);
				helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.SCALDING, "the press lit no Scalding jet");
				helper.assertTrue(Math.abs(player.getDeltaMovement().y - UpdraftMoveRules.FIRST_LIFT) < EPS, "the jet did not lift at once");
				helper.assertTrue(close(4_000.0D - blood(player), price(player, "scalding_updraft", 30.0D)),
						"the press was not paid through Scalding Updraft: " + (4_000.0D - blood(player)));
				float scalded = lost(under);
				helper.assertTrue(landed(player, under, "scalding_updraft", scalded, UpdraftMoveRules.SCALD_DAMAGE), "the column scalded " + scalded + ", not 1 x mastery");
				helper.assertTrue(searingFor(under) == UpdraftMoveRules.SCALD_SEARING_TICKS,
						"the column laid " + searingFor(under) + " ticks of Searing, not " + UpdraftMoveRules.SCALD_SEARING_TICKS);
				player.setOnGround(false);
				double last = player.getDeltaMovement().y;
				double top = last;
				for (int tick = 1; tick < UpdraftMoveRules.Form.SCALDING.jetTicks; tick++) {
					MoveService.tick(player);
					top = Math.max(top, player.getDeltaMovement().y);
				}
				helper.assertTrue(top >= 0.85D && top <= UpdraftMoveRules.Form.SCALDING.cap + EPS, "the jet did not thrust to near its cap: " + top);
				helper.assertTrue(lost(under) == scalded, "the column scalded the same husk twice");
				helper.assertTrue(player.fallDistance == 0.0F, "fall distance gathered above the take-off height");
			} finally {
				under.discard();
			}
		}
		helper.succeed();
	}

	/** The jet's wash at the press singes a husk beside the feet once, and leaves one beyond its reach alone (2026-11-29). */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftWashSingesWhatStandsNear(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft");
			Vec3 stand = feet(helper, 10.5D, 6.5D);
			Husk near = husk(helper, stand.add(1.5D, 0.0D, 0.0D));
			Husk far = husk(helper, stand.add(-(UpdraftMoveRules.WASH_RADIUS + 2.0D), 0.0D, 0.0D));
			face(player, stand, 0.0F, 0.0F);
			player.setOnGround(true);
			try {
				MoveService.press(player, Vec3.ZERO);
				helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.SCALDING, "the press lit no Scalding jet");
				float washed = lost(near);
				helper.assertTrue(landed(player, near, "scalding_updraft", washed, UpdraftMoveRules.WASH_DAMAGE),
						"the wash singed " + washed + ", not 1 x mastery");
				helper.assertTrue(lost(far) == 0.0F, "the wash reached a husk " + (UpdraftMoveRules.WASH_RADIUS + 2.0D) + " off");
				player.setOnGround(false);
				for (int tick = 1; tick < UpdraftMoveRules.Form.SCALDING.jetTicks; tick++) MoveService.tick(player);
				helper.assertTrue(lost(near) == washed, "the wash singed the same husk twice in one press");
			} finally {
				near.discard();
				far.discard();
			}
		}
		helper.succeed();
	}

	/** Looking up lights the Soaring jet, sneaking the Expulsive hop that throws a husk out; unknown, each is Scalding. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftGesturesPickTheForm(GameTestHelper helper) {
		clear(helper);
		Vec3 stand = feet(helper, 10.5D, 6.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "soaring_updraft");
			face(player, stand, 0.0F, -60.0F);
			player.setOnGround(true);
			MoveService.press(player, Vec3.ZERO);
			helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.SOARING, "looking up did not light the Soaring jet");
			helper.assertTrue(close(4_000.0D - blood(player), price(player, "soaring_updraft", 40.0D)),
					"the Soaring jet cost " + (4_000.0D - blood(player)) + ", not 40 mL through Soaring Updraft");
			helper.assertTrue(UpdraftMoveRules.Form.SOARING.jetTicks == 12 && UpdraftMoveRules.Form.SOARING.cooldownTicks == 50,
					"the Soaring jet is not 12 ticks with a 50-tick cooldown");
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "expulsive_updraft");
			face(player, stand, 0.0F, 0.0F);
			Husk near = husk(helper, stand.add(2.0D, 0.0D, 0.0D));
			try {
				player.setOnGround(true);
				player.setShiftKeyDown(true);
				MoveService.press(player, Vec3.ZERO);
				helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.EXPULSIVE, "sneaking did not light the Expulsive hop");
				Vec3 thrown = near.getDeltaMovement();
				double out = Math.sqrt(thrown.x * thrown.x + thrown.z * thrown.z);
				helper.assertTrue(Math.abs(out - UpdraftMoveRules.THROW_OUT) < 0.05D && thrown.x > 0.0D,
						"the hop did not throw the husk out 0.8: " + thrown);
				helper.assertTrue(Math.abs(thrown.y - UpdraftMoveRules.THROW_UP) < 0.05D, "the hop did not throw the husk up 0.6: " + thrown);
				helper.assertTrue(landed(player, near, "expulsive_updraft", lost(near), UpdraftMoveRules.THROW_DAMAGE), "the hop's throw scalded " + lost(near) + ", not 2 x mastery");
				helper.assertTrue(searingFor(near) == UpdraftMoveRules.SCALD_SEARING_TICKS, "the hop's throw laid " + searingFor(near) + " ticks of Searing");
				helper.assertTrue(close(4_000.0D - blood(player), price(player, "expulsive_updraft", 45.0D)),
						"the Expulsive hop cost " + (4_000.0D - blood(player)) + ", not 45 mL through Expulsive Updraft");
			} finally {
				player.setShiftKeyDown(false);
				near.discard();
			}
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft");
			face(player, stand, 0.0F, -60.0F);
			player.setOnGround(true);
			MoveService.press(player, Vec3.ZERO);
			helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.SCALDING, "an unknown Soaring did not fall to Scalding");
		}
		helper.succeed();
	}

	/** In the air the press is plain blood's rush, paid through Blood Rush. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void updraftInTheAirIsThePlainRush(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "blood_rush");
			face(player, feet(helper, 10.5D, 6.5D).add(0.0D, 3.0D, 0.0D), 0.0F, 0.0F);
			player.setOnGround(false);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!UpdraftMove.flying(player), "the Updraft lit off no footing");
			helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not answer in the air");
			helper.assertTrue(close(4_000.0D - blood(player), price(player, "blood_rush", 25.0D)),
					"the air press cost " + (4_000.0D - blood(player)) + ", not the rush's 25 mL through Blood Rush");
		}
		helper.succeed();
	}

	/** Blood short for the jet: the press falls to the rush, which is cheaper. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void updraftShortBloodFallsToTheRush(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "blood_rush");
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(price(player, "scalding_updraft", 30.0D) - 1.0D);
			face(player, feet(helper, 10.5D, 6.5D), 0.0F, 0.0F);
			player.setOnGround(true);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!UpdraftMove.flying(player), "an unpaid jet was lit");
			helper.assertTrue(!MoveService.rushReady(player), "the rush did not answer the refused jet");
		}
		helper.succeed();
	}

	/** A second press while the first jet's cooldown runs is the plain rush. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftCooldownLetsThePlainRushAnswer(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "blood_rush");
			face(player, feet(helper, 10.5D, 6.5D), 0.0F, 0.0F);
			player.setOnGround(true);
			MoveService.press(player, Vec3.ZERO);
			for (int tick = 0; tick < UpdraftMoveRules.Form.SCALDING.jetTicks; tick++) MoveService.tick(player);
			helper.assertTrue(MoveService.rushReady(player), "the jet paid a rush");
			double before = blood(player);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!MoveService.rushReady(player) && blood(player) < before, "the cooled-down press did not rush");
		}
		helper.succeed();
	}

	/** A press the client guessed as the jet while the cooldown runs is corrected with the wait left, then rushes. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftMispredictCorrects(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "blood_rush");
			face(player, feet(helper, 10.5D, 6.5D), 0.0F, 0.0F);
			player.setOnGround(true);
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.SCHOOL);
			for (int tick = 0; tick < UpdraftMoveRules.Form.SCALDING.jetTicks; tick++) MoveService.tick(player);
			helper.assertTrue(captured.sent(MovePressDeclinedPacket.class).isEmpty(), "a jet the server took was corrected");
			MoveService.press(player, Vec3.ZERO, MoveStrike.Prediction.SCHOOL);
			List<MovePressDeclinedPacket> sent = captured.sent(MovePressDeclinedPacket.class);
			helper.assertTrue(sent.size() == 1 && sent.getFirst().readyInTicks() > 0
							&& sent.getFirst().readyInTicks() <= UpdraftMoveRules.Form.SCALDING.cooldownTicks,
					"the refused guess was not corrected once with the wait: " + sent);
			helper.assertTrue(!MoveService.rushReady(player), "the plain rush did not follow the correction");
		}
		helper.succeed();
	}

	/** Lights a Scalding jet off footing and takes the hold at the latch, in the air. */
	private static void jetAndHold(ServerPlayer player) {
		player.setOnGround(true);
		MoveService.press(player, Vec3.ZERO);
		player.setOnGround(false);
		MoveService.latch(player);
	}

	/** The hold hangs still once the jet is out, paying Suspended Updraft; the release plunges; the landing slams. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void updraftHangAndSlam(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "suspended_updraft");
			Vec3 stand = feet(helper, 10.5D, 6.5D);
			face(player, stand.add(0.0D, 4.0D, 0.0D), 0.0F, 0.0F);
			Husk below = husk(helper, stand.add(1.0D, 0.0D, 0.0D));
			try {
				jetAndHold(player);
				helper.assertTrue(MoveService.schoolHolding(player), "the Updraft did not take the hold");
				for (int tick = 0; tick < UpdraftMoveRules.Form.SCALDING.jetTicks; tick++) MoveService.tick(player);
				helper.assertTrue(UpdraftMove.hanging(player), "the hang did not begin when the jet burned out");
				double before = blood(player);
				for (int tick = 0; tick < 12; tick++) {
					MoveService.tick(player);
					helper.assertTrue(Math.abs(player.getDeltaMovement().y) < EPS, "the hang let the body move up or down");
				}
				helper.assertTrue(UpdraftMove.stoke(player) == 2, "two hang pulses did not bank two stoke: " + UpdraftMove.stoke(player));
				helper.assertTrue(close(before - blood(player), price(player, "suspended_updraft", 6.0D)),
						"the second hang pulse was not 6 mL through Suspended Updraft: " + (before - blood(player)));
				MoveService.release(player);
				helper.assertTrue(UpdraftMove.plunging(player) && Math.abs(player.getDeltaMovement().y + UpdraftMoveRules.PLUNGE_SPEED) < EPS,
						"the release did not plunge");
				player.fallDistance = 6.0F;
				MoveService.tick(player);
				helper.assertTrue(player.fallDistance == 0.0F, "the plunge gathered fall distance");
				face(player, stand, 0.0F, 0.0F);
				player.setOnGround(true);
				float beforeSlam = lost(below);
				MoveService.tick(player);
				float slam = lost(below) - beforeSlam;
				helper.assertTrue(landed(player, below, "suspended_updraft", slam, UpdraftMoveRules.slamDamage(2)),
						"the two-stoke slam dealt " + slam + ", not (1 + stoke) x mastery: "
								+ expectedHit(player, below, "suspended_updraft", UpdraftMoveRules.slamDamage(2)));
				helper.assertTrue(searingFor(below) == UpdraftMoveRules.slamSearingTicks(2),
						"the two-stoke slam laid " + searingFor(below) + " ticks of Searing, not 40 + 20 x stoke");
				helper.assertTrue(!UpdraftMove.flying(player), "the flight outlived the slam");
			} finally {
				below.discard();
			}
		}
		helper.succeed();
	}

	/** The cooldown starts at the slam: a press right after it rushes, one 40 ticks later lights the jet again. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void updraftCooldownStartsAtTheSlam(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "suspended_updraft", "blood_rush");
		Vec3 stand = feet(helper, 10.5D, 6.5D);
		helper.startSequence()
				.thenExecute(() -> {
					face(player, stand.add(0.0D, 4.0D, 0.0D), 0.0F, 0.0F);
					jetAndHold(player);
					for (int tick = 0; tick < UpdraftMoveRules.Form.SCALDING.jetTicks + 2; tick++) MoveService.tick(player);
					MoveService.release(player);
					face(player, stand, 0.0F, 0.0F);
					player.setOnGround(true);
					MoveService.tick(player);
					helper.assertTrue(!UpdraftMove.flying(player), "the plunge did not land");
					MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
					helper.assertTrue(!UpdraftMove.flying(player) && !MoveService.rushReady(player),
							"a press right after the slam was not the rush");
				})
				.thenExecuteAfter(UpdraftMoveRules.Form.SCALDING.cooldownTicks - 2, () -> {
					player.setOnGround(true);
					MoveService.press(player, Vec3.ZERO);
					helper.assertTrue(!UpdraftMove.flying(player), "the jet lit before its 40 ticks from the slam were out");
				})
				.thenExecuteAfter(3, () -> {
					player.setOnGround(true);
					MoveService.press(player, Vec3.ZERO);
					helper.assertTrue(UpdraftMove.flying(player), "the jet did not light again after its cooldown");
					captured.close();
				})
				.thenSucceed();
	}

	/** The longest press and hold (Soaring, a full hang) stays under the float limit before it falls. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void updraftNeverFloatsPastTheKick(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "soaring_updraft", "suspended_updraft");
			face(player, feet(helper, 10.5D, 6.5D).add(0.0D, 4.0D, 0.0D), 0.0F, -60.0F);
			jetAndHold(player);
			helper.assertTrue(UpdraftMove.form(player) == UpdraftMoveRules.Form.SOARING && MoveService.schoolHolding(player),
					"the Soaring jet and its hold did not start");
			int floating = 1;
			while (!UpdraftMove.plunging(player) && floating < UpdraftMoveRules.FLOATING_KICK_TICKS) {
				MoveService.tick(player);
				if (player.getDeltaMovement().y >= 0.0D) floating++;
			}
			helper.assertTrue(UpdraftMove.plunging(player), "the hang never ended in a plunge");
			helper.assertTrue(floating < UpdraftMoveRules.FLOAT_LIMIT, "the body floated " + floating + " ticks");
			MoveService.release(player);
		}
		helper.succeed();
	}

	/** At the latch a wall to cling to roots the cling, and an aimed sturdy face throws the line: the hold leaves them. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void hangYieldsToClingAndTendon(GameTestHelper helper) {
		clear(helper);
		for (int y = 1; y <= 6; y++) for (int z = 2; z <= 12; z++) {
			helper.getLevel().setBlock(at(helper, 6, y, z), Blocks.STONE.defaultBlockState(), 2);
			helper.getLevel().setBlock(at(helper, 7, y, z), Blocks.STONE.defaultBlockState(), 2);
		}
		Vec3 base = Vec3.atLowerCornerOf(at(helper, 0, 1, 0));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "suspended_updraft", "venous_cling");
			Vec3 flush = base.add(6.0D - 0.3D - 0.01D, 0.0D, 7.5D);
			player.setPos(flush.x, flush.y, flush.z);
			player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, base.add(6.0D, 1.3D, 7.5D));
			player.setOldPosAndRot();
			jetAndHold(player);
			helper.assertTrue(!MoveService.schoolHolding(player), "the hang took the key from the cling");
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the cling did not root at the wall: " + captured.said());
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft", "suspended_updraft", "tendon_line");
			Vec3 far = base.add(16.5D, 0.0D, 7.5D);
			player.setPos(far.x, far.y, far.z);
			player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, base.add(8.0D, 3.5D, 7.5D));
			player.setOldPosAndRot();
			jetAndHold(player);
			helper.assertTrue(!MoveService.schoolHolding(player), "the hang took the key from the line");
			helper.assertTrue(MoveService.hauling(player), "the line was not thrown at the aimed face: " + captured.said());
			MoveService.release(player);
		}
		helper.succeed();
	}

	/** Suspended Updraft unknown: the latch in the air is not the hang. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void hangNeedsSuspendedUnlocked(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			flammeus(player, "crimson_flame_conjuration", "scalding_updraft");
			face(player, feet(helper, 10.5D, 6.5D).add(0.0D, 4.0D, 0.0D), 0.0F, 0.0F);
			jetAndHold(player);
			helper.assertTrue(!MoveService.schoolHolding(player), "the hold was taken without Suspended Updraft");
			for (int tick = 0; tick < UpdraftMoveRules.Form.SCALDING.jetTicks + 2; tick++) MoveService.tick(player);
			helper.assertTrue(!UpdraftMove.hanging(player), "the body hung without Suspended Updraft");
			MoveService.release(player);
		}
		helper.succeed();
	}

	// ── The vitric seed ──

	/** The combustion bonus a burn on {@code body} is worth now, before a hit's share of it. */
	private static float combustion(LivingEntity body) {
		SchoolCombatState.Entry heat = SchoolStates.data(body).get(SchoolState.SEARING);
		return heat == null ? 0.0F : SchoolStateRules.combustionDamage(heat.expires, heat.nextTick, body.level().getGameTime());
	}

	/** A husk with no armour, so an explosion-typed blast lands at its own amount. */
	private static Husk bare(GameTestHelper helper, Vec3 feet) {
		Husk husk = husk(helper, feet);
		husk.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
		return husk;
	}

	/** Vitric Combustion active, looking down at the floor by a husk. */
	private static void seedAt(GameTestHelper helper, ServerPlayer player, Vec3 stand, BlockPos floor) {
		flammeus(player, "vitric_combustion");
		player.setPos(stand.x, stand.y, stand.z);
		player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(floor).add(0.0D, 0.5D, 0.0D));
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
	}

	/** A full seed (four pulses) on a burning husk strikes it with the blast and the combustion and spends the burn. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void vitricSeedFullChargeSpendsTheBurn(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		BlockPos floor = at(helper, 10, 0, 8);
		Husk burning = bare(helper, Vec3.atBottomCenterOf(floor.above()));
		seedAt(helper, player, stand, floor);
		SchoolStates.apply(player, burning, SchoolState.SEARING, 200);
		helper.startSequence()
				.thenExecuteFor(VitricSeedRules.PULSE_TICKS * 3 + 2, () -> heavy(player))
				.thenExecute(() -> {
					helper.assertTrue(VitricSeedRules.strength(VitricSeeds.charge(player)) >= 1.0D - EPS,
							"four pulses did not fill the seed: " + VitricSeeds.charge(player));
					helper.assertTrue(close(4_000.0D - blood(player), 4.0D * price(player, "vitric_combustion", VitricSeedRules.BLOOD_PER_PULSE)),
							"the full seed cost " + (4_000.0D - blood(player)) + ", not four 25 mL pulses");
					float bonus = combustion(burning);
					double before = blood(player);
					// The burn's own ticks have worn the husk while the seed swelled: the blast is read across the release.
					float worn = lost(burning);
					double expected = expectedHit(player, burning, "vitric_combustion", VitricSeedRules.DAMAGE) + bonus;
					release(player);
					helper.assertTrue(blood(player) == before, "the detonation cost blood");
					float blast = lost(burning) - worn;
					helper.assertTrue(Math.abs(blast - expected) < 0.01D + expected * 0.005D,
							"the full seed dealt " + blast + ", not 12 x mastery and the burn's " + bonus + " (" + expected + ")");
					helper.assertTrue(!searing(burning), "the full seed did not spend the burn");
					burning.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Released after one pulse: a pop that cashes part of the bonus and cuts the burn short, leaving it burning. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void vitricPopChipsTheBurn(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			BlockPos floor = at(helper, 10, 0, 8);
			Husk burning = bare(helper, Vec3.atBottomCenterOf(floor.above()));
			try {
				seedAt(helper, player, stand, floor);
				SchoolStates.apply(player, burning, SchoolState.SEARING, 200);
				long before = searingFor(burning);
				heavy(player);
				helper.assertTrue(VitricSeeds.holding(player), "the seed did not form");
				helper.assertTrue(close(4_000.0D - blood(player), price(player, "vitric_combustion", VitricSeedRules.BLOOD_PER_PULSE)),
						"the seed's first pulse cost " + (4_000.0D - blood(player)) + ", not 25 mL");
				double strength = VitricSeedRules.strength(VitricSeeds.charge(player));
				float bonus = combustion(burning);
				release(player);
				double expected = expectedHit(player, burning, "vitric_combustion", VitricSeedRules.damage(strength))
						+ bonus * VitricSeedRules.combustionShare(strength);
				helper.assertTrue(Math.abs(strength - 0.25D) < 1.0E-6D && Math.abs(VitricSeedRules.combustionShare(strength) - 0.625D) < 1.0E-6D,
						"one pulse is not a quarter's strength cashing 0.625 of the bonus: " + strength);
				helper.assertTrue(Math.abs(lost(burning) - expected) < 0.01D + expected * 0.005D,
						"the pop dealt " + lost(burning) + ", not 3 x mastery and 0.625 of the burn's " + bonus + " (" + expected + ")");
				helper.assertTrue(searing(burning), "a pop spent the whole burn");
				long after = searingFor(burning);
				helper.assertTrue(after == before - VitricSeedRules.CHIP_TICKS,
						"the pop did not cut the burn short by one 20-tick step: " + before + " to " + after);
			} finally {
				burning.discard();
			}
		}
		helper.succeed();
	}

	/** The attack button anneals the seed: the release blows nothing, and a husk walked near sets it off. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void vitricSeedAnnealsAndTriggersOnApproach(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			BlockPos floor = at(helper, 10, 0, 8);
			Husk waiting = bare(helper, Vec3.atBottomCenterOf(at(helper, 16, 1, 12)));
			try {
				seedAt(helper, player, stand, floor);
				heavy(player);
				Vec3 seed = VitricSeeds.point(player);
				helper.assertTrue(seed != null, "the seed did not form");
				helper.assertTrue(SculptingSessions.accent(player), "the attack button did not anneal the seed");
				helper.assertTrue(VitricSeeds.annealed(player) && !VitricSeeds.holding(player), "the seed was not left annealed");
				release(player);
				MoveService.tick(player);
				helper.assertTrue(lost(waiting) == 0.0F && VitricSeeds.annealed(player), "the annealed seed blew on the release");
				waiting.moveTo(seed.x, seed.y - 0.5D, seed.z, 0.0F, 0.0F);
				MoveService.tick(player);
				helper.assertTrue(!VitricSeeds.annealed(player), "a husk near the annealed seed did not set it off");
				helper.assertTrue(landed(player, waiting, "vitric_combustion", lost(waiting),
						VitricSeedRules.damage(VitricSeedRules.strength(VitricSeedRules.CHARGE_PER_PULSE))),
						"the annealed seed's blast dealt " + lost(waiting) + ", not its frozen one-pulse strength");
			} finally {
				waiting.discard();
			}
		}
		helper.succeed();
	}

	/** A pulse that cannot be paid lets the seed gutter out: no blast, no damage. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void vitricSeedGuttersWhenBloodShort(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		BlockPos floor = at(helper, 10, 0, 8);
		Husk near = husk(helper, Vec3.atBottomCenterOf(floor.above()));
		seedAt(helper, player, stand, floor);
		helper.startSequence()
				.thenExecute(() -> {
					heavy(player);
					helper.assertTrue(VitricSeeds.holding(player), "the seed did not form");
					HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
				})
				.thenExecuteAfter(VitricSeedRules.PULSE_TICKS + 1, () -> {
					heavy(player);
					helper.assertTrue(!VitricSeeds.holding(player), "the seed outlived a refused pulse");
					release(player);
					helper.assertTrue(lost(near) == 0.0F, "a guttered seed blew");
					near.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Blown against a wall, the seed breaks no block. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void vitricSeedNeverBreaksBlocks(GameTestHelper helper) {
		clear(helper);
		for (int x = 8; x <= 12; x++) for (int y = 1; y <= 4; y++) helper.getLevel().setBlock(at(helper, x, y, 8), Blocks.STONE.defaultBlockState(), 2);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		flammeus(player, "vitric_combustion");
		face(player, stand, 0.0F, 0.0F);
		helper.startSequence()
				.thenExecuteFor(VitricSeedRules.PULSE_TICKS * 3 + 2, () -> heavy(player))
				.thenExecute(() -> {
					release(player);
					for (int x = 8; x <= 12; x++) for (int y = 1; y <= 4; y++) {
						helper.assertTrue(helper.getLevel().getBlockState(at(helper, x, y, 8)).is(Blocks.STONE),
								"the seed broke the wall at " + x + ", " + y);
					}
					captured.close();
				})
				.thenSucceed();
	}
}
