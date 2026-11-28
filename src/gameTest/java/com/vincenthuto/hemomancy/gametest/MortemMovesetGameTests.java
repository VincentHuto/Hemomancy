package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ExsanguinateManip;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkStrike;
import com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawSculpting;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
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
import net.minecraft.world.entity.Mob;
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
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.IntConsumer;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3: Mortem. The reaping cut (Hemorrhage's light: a short cut that lays Blood Loss, keeps Necrosis
 * on and reaps on the third), the Hunger (Insatiable Hunger's family: the bite, the draw that reads the afflictions and
 * spends the bank, Exsanguinate's wrench, the fruiting accent and the communion), the Dead Pledge (the guard that
 * pledges the blows taken and lets them fall due, redeemed by harming the afflicted) and Gravewalk (the walk under the
 * ground). Each wakes only when its memory is known, pays through its owner and does what the design says. The caster
 * is a captured player who is never ticked, so a test drives the held slot ({@code heavy}, {@code useTick}), the
 * movement key ({@code MoveService.tick} and the body's own move) and the pledge's clock ({@code DeadPledgeTally.tick})
 * itself.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MortemMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final double HP = 300.0D;
	private static final float EPS = 1.0E-3F;

	private MortemMovesetGameTests() {
	}

	// ── Fixtures ──

	/** A still husk with plenty of health that only a move's own throw moves. */
	private static Husk husk(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 180.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		husk.setHealth((float) HP);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, Vec3 feet) {
		T mob = type.create(helper.getLevel());
		mob.moveTo(feet.x, feet.y, feet.z, 180.0F, 0.0F);
		mob.setNoAi(true);
		helper.getLevel().addFreshEntity(mob);
		return mob;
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
		player.setOnGround(true);
	}

	/** The Hunger active (equipped and selected), each of {@code known} learned, the Staff in the weapon grip. */
	private static void mortem(ServerPlayer player, String... known) {
		prepare(player, BLOOD, "insatiable_hunger", "insatiable_hunger");
		for (String id : known) learn(player, id);
		holdStaff(player);
		// A player in play: the pledge's instalments must land to be taken off what is owed.
		CapturedPlayer.endSpawnProtection(player);
	}

	private static float lost(LivingEntity body) {
		return (float) (body.getMaxHealth() - body.getHealth());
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

	private static boolean near(double a, double b) {
		return Math.abs(a - b) <= Math.max(0.5D, Math.abs(b) * 0.02D);
	}

	private static LivingDamageEvent.Pre hit(LivingEntity victim, DamageSource source, float amount) {
		return new LivingDamageEvent.Pre(victim, new DamageContainer(source, amount));
	}

	/** Puts Necrosis on {@code body} with {@code stored} banked in it. */
	private static void necrotic(ServerPlayer player, LivingEntity body, float stored) {
		SchoolStates.apply(player, body, SchoolState.NECROSIS, 400);
		SchoolCombatState.Entry debt = SchoolStates.data(body).get(SchoolState.NECROSIS);
		if (debt != null) debt.stored = stored;
	}

	private static float bank(LivingEntity body) {
		SchoolCombatState.Entry debt = SchoolStates.data(body).get(SchoolState.NECROSIS);
		return debt == null ? 0.0F : debt.stored;
	}

	/**
	 * Runs {@code step} once a tick with its index from 0 for {@code ticks} ticks, then {@code after} on the next and
	 * succeeds; the captured player is closed either way.
	 */
	private static void script(GameTestHelper helper, CapturedPlayer captured, int ticks, IntConsumer step, Runnable after) {
		int[] tick = { 0 };
		helper.onEachTick(() -> {
			int now = tick[0]++;
			if (now < ticks) step.accept(now);
		});
		helper.runAtTickTime(ticks + 1, () -> {
			try {
				after.run();
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	/** One tick of the movement key's server work, then the body moves by its own motion (it is not ticked). */
	private static void step(ServerPlayer player) {
		MoveService.tick(player);
		player.move(MoverType.SELF, player.getDeltaMovement());
	}

	private static double fromStart(ServerPlayer player, Vec3 start) {
		return Math.hypot(player.getX() - start.x, player.getZ() - start.z);
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static void holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
	}

	// ── LIGHT: the reaping cut ──

	/** Hemorrhage unknown, the click is plain blood's whip; known with the Hunger active, it is the cut. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void reapingCutWakesOnlyWhenHemorrhageKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "blood_lash");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).isEmpty(), "an unknown Hemorrhage answers the light");
			helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof ReapingCutStrike).isEmpty(),
					"the cut answered before Hemorrhage was known");
			learn(player, "hemorrhage");
			helper.assertTrue(Moveset.answering(player, MovesetSlot.LIGHT).filter(ManipulationInit.hemorrhage.get()::equals).isPresent(),
					"Hemorrhage is not the light with the Hunger active");
			helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof ReapingCutStrike).isPresent(),
					"the click is not the reaping cut");
			helper.assertTrue(com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.role(ManipulationInit.hemorrhage.get()).orElse(null) == com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Role.SCHOOL,
					"Hemorrhage is not a school move: " + com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.role(ManipulationInit.hemorrhage.get()));
			helper.assertTrue(Moveset.schoolOwner(EnumBloodTemper.MORTEM, MovesetSlot.LIGHT)
					.filter(ManipulationInit.hemorrhage.get()::equals).isPresent(), "Hemorrhage is not Mortem's light");
		}
		helper.succeed();
	}

	/** One cut pays 10 mL through Hemorrhage and lays Blood Loss and Necrosis on the first two husks, never the third. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void reapingCutPaysHemorrhageAndLays(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "hemorrhage");
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			face(player, stand, 0.0F, 0.0F);
			List<Husk> line = List.of(husk(helper, stand.add(-1.0D, 0.0D, 2.4D)), husk(helper, stand.add(0.0D, 0.0D, 2.6D)),
					husk(helper, stand.add(1.0D, 0.0D, 2.4D)));
			try {
				double price = pulsePrice(player, "hemorrhage", ReapingCutRules.PRICE, ReapingCutRules.CADENCE);
				helper.assertTrue(MovesetDispatcher.light(player), "the cut was refused");
				helper.assertTrue(near(BLOOD - blood(player), price), "the cut was not paid once through Hemorrhage: " + (BLOOD - blood(player)));
				long cut = line.stream().filter(husk -> husk.hasEffect(EffectInit.blood_loss)).count();
				long rotting = line.stream().filter(husk -> SchoolStates.has(husk, SchoolState.NECROSIS)).count();
				helper.assertTrue(cut == 2 && rotting == 2, "the cut did not lay its afflictions on exactly two: " + cut + ", " + rotting);
				for (Husk husk : line) {
					if (!husk.hasEffect(EffectInit.blood_loss)) {
						helper.assertTrue(lost(husk) == 0.0F, "the uncut husk was struck");
						continue;
					}
					helper.assertTrue(effectTicks(husk, EffectInit.blood_loss) == ReapingCutRules.BLOOD_LOSS_TICKS,
							"a cut laid " + effectTicks(husk, EffectInit.blood_loss) + " ticks of Blood Loss, not 40");
					helper.assertTrue(stateTicks(husk, SchoolState.NECROSIS) >= ReapingCutRules.NECROSIS_TICKS,
							"a cut kept Necrosis on for " + stateTicks(husk, SchoolState.NECROSIS) + " ticks, under 120");
					helper.assertTrue(landed(player, husk, "hemorrhage", lost(husk), ReapingCutRules.DAMAGE),
							"a cut struck " + lost(husk) + ", not 1.0 x Mastery");
				}
			} finally {
				line.forEach(Husk::discard);
			}
		}
		helper.succeed();
	}

	/** A second cut eight ticks later on a husk carrying Blood Loss deals what the first did: nothing swallows it. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void reapingCutSecondCutLandsThroughBloodLoss(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "hemorrhage");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
		float[] dealt = new float[2];
		script(helper, captured, ReapingCutRules.CADENCE + 1, now -> {
			if (now != 0 && now != ReapingCutRules.CADENCE) return;
			float before = husk.getHealth();
			helper.assertTrue(MovesetDispatcher.light(player), "cut at " + now + " was refused");
			dealt[now == 0 ? 0 : 1] = before - husk.getHealth();
		}, () -> {
			helper.assertTrue(landed(player, husk, "hemorrhage", dealt[0], ReapingCutRules.DAMAGE), "the first cut dealt " + dealt[0]);
			helper.assertTrue(husk.hasEffect(EffectInit.blood_loss), "the first cut laid no Blood Loss");
			helper.assertTrue(landed(player, husk, "hemorrhage", dealt[1], ReapingCutRules.DAMAGE),
					"the second cut was swallowed: " + dealt[0] + " then " + dealt[1]);
			helper.assertTrue(effectTicks(husk, EffectInit.blood_loss) > ReapingCutRules.BLOOD_LOSS_TICKS,
					"the second cut did not stack its Blood Loss on the first's: " + effectTicks(husk, EffectInit.blood_loss));
			husk.discard();
		});
	}

	/** The third cut inside thirty ticks lays Wither; a third falling at tick 31 starts the count over and lays none. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void thirdCutReaps(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "hemorrhage");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk reaped = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
		Husk[] late = new Husk[1];
		script(helper, captured, 51, now -> {
			if (now == 0 || now == 8) {
				MovesetDispatcher.light(player);
				helper.assertTrue(!reaped.hasEffect(MobEffects.WITHER), "a cut before the third reaped");
			}
			if (now == 16) {
				MovesetDispatcher.light(player);
				helper.assertTrue(effectTicks(reaped, MobEffects.WITHER) == ReapingCutRules.WITHER_TICKS
								&& reaped.getEffect(MobEffects.WITHER).getAmplifier() == 0,
						"the third cut laid Wither " + effectTicks(reaped, MobEffects.WITHER) + " ticks, not Wither I for 60");
			}
			if (now == 17) {
				helper.assertTrue(reaped.hasEffect(MobEffects.WITHER), "the third cut inside the window did not reap");
				reaped.discard();
				late[0] = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
			}
			if (now == 18 || now == 26 || now == 18 + ReapingCutRules.REAP_WINDOW + 1) MovesetDispatcher.light(player);
		}, () -> {
			helper.assertTrue(late[0] != null && !late[0].hasEffect(MobEffects.WITHER), "a third cut past the window reaped");
			if (late[0] != null) late[0].discard();
		});
	}

	// ── HEAVY: the Hunger ──

	/** A quick release bites the aimed husk: Insatiable Hunger's cast, its price, the curse laid, no tether. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void hungerQuickReleaseBites(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		double price = castPrice(player, "insatiable_hunger");
		int[] curse = { -1 };
		script(helper, captured, 3, now -> {
			if (now == 0) pressStaff(player);
			if (now < 2) heavy(player);
			if (now == 2) {
				release(player);
				curse[0] = effectTicks(husk, EffectInit.insatiable_hunger);
			}
		}, () -> {
			helper.assertTrue(husk.hasEffect(EffectInit.insatiable_hunger), "the bite laid no Insatiable Hunger");
			helper.assertTrue(curse[0] == 220, "the bite laid Insatiable Hunger for " + curse[0] + " ticks, not 220");
			helper.assertTrue(landed(player, husk, "insatiable_hunger", lost(husk), 2.0D), "the bite struck " + lost(husk) + ", not 2 x Mastery");
			helper.assertTrue(ManipulationInit.insatiable_hunger.get().getCooldownTicks() == 70
					&& ManipulationInit.insatiable_hunger.get().isOnCooldown(player), "the bite did not start Insatiable Hunger's 70 ticks");
			helper.assertTrue(near(BLOOD - blood(player), price), "the bite was not Insatiable Hunger's own cast: " + (BLOOD - blood(player)));
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the bite left a tether");
			husk.discard();
		});
	}

	/** The same pulse on a clean husk and on one carrying three afflictions: 1 and 2.5 at mastery 1; the caster heals half. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void hungerDrawScalesWithAfflictions(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer cleanCaptured = CapturedPlayer.create(helper);
		CapturedPlayer afflictedCaptured = CapturedPlayer.create(helper);
		ServerPlayer clean = cleanCaptured.player;
		ServerPlayer afflicted = afflictedCaptured.player;
		mortem(clean);
		mortem(afflicted);
		Vec3 left = feet(helper, 4.5D, 2.5D);
		Vec3 right = feet(helper, 16.5D, 2.5D);
		face(clean, left, 0.0F, 0.0F);
		face(afflicted, right, 0.0F, 0.0F);
		Husk plain = husk(helper, left.add(0.0D, 0.0D, 4.0D));
		Husk marked = husk(helper, right.add(0.0D, 0.0D, 4.0D));
		marked.addEffect(new MobEffectInstance(EffectInit.blood_loss, 400, 0));
		marked.addEffect(new MobEffectInstance(EffectInit.insatiable_hunger, 400, 0));
		marked.addEffect(new MobEffectInstance(EffectInit.grave_debt, 400, 0));
		clean.setHealth(8.0F);
		float[] dealt = new float[2];
		float[] healed = new float[1];
		long[] kept = { -1L };
		script(helper, cleanCaptured, 12, now -> {
			if (now == 0) {
				pressStaff(clean);
				pressStaff(afflicted);
			}
			if (now == HungerDrawRules.CADENCE) {
				float plainBefore = plain.getHealth(), markedBefore = marked.getHealth(), casterBefore = clean.getHealth();
				heavy(clean);
				heavy(afflicted);
				dealt[0] = plainBefore - plain.getHealth();
				dealt[1] = markedBefore - marked.getHealth();
				healed[0] = clean.getHealth() - casterBefore;
				kept[0] = stateTicks(plain, SchoolState.NECROSIS);
				return;
			}
			heavy(clean);
			heavy(afflicted);
		}, () -> {
			try {
				helper.assertTrue(HungerDrawSculpting.latched(clean) == plain.getId(), "the clean husk was not latched");
				helper.assertTrue(landed(clean, plain, "insatiable_hunger", dealt[0], HungerDrawRules.DRAIN_BASE),
						"the draw on a clean husk dealt " + dealt[0] + ", not 1 x Mastery");
				helper.assertTrue(landed(afflicted, marked, "insatiable_hunger", dealt[1],
								HungerDrawRules.DRAIN_BASE + 3.0F * HungerDrawRules.DRAIN_PER_AFFLICTION),
						"three afflictions did not drink 2.5 x Mastery: " + dealt[1]);
				helper.assertTrue(kept[0] >= HungerDrawRules.NECROSIS_TICKS,
						"the draw did not keep Necrosis on the drunk husk for 80 ticks: " + kept[0]);
				helper.assertTrue(Math.abs(healed[0] - dealt[0] * HungerDrawRules.HEAL_SHARE) < 0.05F,
						"the caster did not heal half what was drawn: " + healed[0] + " of " + dealt[0]);
			} finally {
				release(clean);
				release(afflicted);
				afflictedCaptured.close();
				plain.discard();
				marked.discard();
			}
		});
	}

	/** Each pulse spends one of the husk's banked rot at face value and banks none: the bank falls by one a pulse. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void hungerDrawSpendsTheBank(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		necrotic(player, husk, 4.0F);
		double price = pulsePrice(player, "insatiable_hunger", HungerDrawRules.DRINK_ML, HungerDrawRules.CADENCE);
		float[] banks = new float[2];
		script(helper, captured, 22, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
			if (now == HungerDrawRules.CADENCE) banks[0] = bank(husk);
			if (now == 2 * HungerDrawRules.CADENCE) banks[1] = bank(husk);
		}, () -> {
			helper.assertTrue(Math.abs(banks[0] - 3.0F) < EPS, "the first pulse did not spend one: " + banks[0]);
			helper.assertTrue(Math.abs(banks[1] - 2.0F) < EPS, "the draw banked into the bank it drinks: " + banks[1]);
			helper.assertTrue(near(BLOOD - blood(player), 2.0D * price), "two drinks were not paid through Insatiable Hunger: "
					+ (BLOOD - blood(player)));
			release(player);
			husk.discard();
		});
	}

	/** The tether lets go of a husk carried past fourteen blocks, on an unpaid pulse, and never takes a skeleton. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void hungerTetherLetsGo(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		Vec3 stand = feet(helper, 2.5D, 2.5D);
		face(player, stand, -90.0F, 0.0F);
		Husk husk = husk(helper, stand.add(4.0D, 0.0D, 0.0D));
		Skeleton skeleton = still(helper, EntityType.SKELETON, feet(helper, 6.5D, 9.5D));
		script(helper, captured, 40, now -> {
			if (now == 0) pressStaff(player);
			if (now <= 8) heavy(player);
			if (now == 8) {
				helper.assertTrue(HungerDrawSculpting.latched(player) == husk.getId(), "the tether did not latch the husk");
				husk.teleportTo(husk.getX() + 15.0D, husk.getY(), husk.getZ());
				heavy(player);
				helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the tether held a husk past fourteen blocks");
				release(player);
				husk.teleportTo(stand.x + 4.0D, stand.y, stand.z);
			}
			if (now == 9) pressStaff(player);
			if (now >= 9 && now < 20) heavy(player);
			if (now == 18) {
				helper.assertTrue(HungerDrawSculpting.latched(player) == husk.getId(), "the tether did not latch again");
				HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
			}
			if (now == 20) {
				heavy(player);
				helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the tether held through an unpaid pulse");
				release(player);
				HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(BLOOD);
				face(player, feet(helper, 6.5D, 4.5D), 0.0F, 0.0F);
			}
			if (now == 21) pressStaff(player);
			if (now > 21) heavy(player);
		}, () -> {
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the tether latched a skeleton, which holds no blood");
			release(player);
			husk.discard();
			skeleton.discard();
		});
	}

	/** The latched accent wrenches only once Exsanguinate is unlocked: its form needs Insatiable Hunger at level 2. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void hungerAccentNeedsExsanguinate(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().put(ManipulationInit.exsanguinate.get(), new ManipLevel(1, 0));
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		necrotic(player, husk, 3.0F);
		script(helper, captured, 9, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(ManipulationFamilyRegistry.form("exsanguinate").map(form -> form.requiredLevel() == 2).orElse(false),
					"Exsanguinate is not a level-2 form of the Hunger");
			helper.assertTrue(HungerDrawSculpting.latched(player) == husk.getId(), "fixture: the tether did not latch");
			helper.assertTrue(!SculptingSessions.accent(player), "the wrench answered with Insatiable Hunger at level 1");
			helper.assertTrue(Math.abs(bank(husk) - 3.0F) < EPS, "a refused wrench tore the bank");
			learn(player, "exsanguinate");
			helper.assertTrue(SculptingSessions.accent(player), "the wrench did not answer once Exsanguinate was unlocked");
			release(player);
			husk.discard();
		});
	}

	/** At three tenths of its health or less the wrench is Exsanguinate's execute through the tether, with its refund. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void hungerAccentExecutes(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "exsanguinate");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		script(helper, captured, 9, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(HungerDrawSculpting.latched(player) == husk.getId(), "fixture: the tether did not latch");
			husk.setHealth((float) (HP * 0.25D));
			double price = castPrice(player, "exsanguinate");
			helper.assertTrue(SculptingSessions.accent(player), "the wrench was refused");
			helper.assertTrue(!husk.isAlive(), "the wrench did not execute a husk at a quarter of its health");
			// Read from the ledger: the kill also pays the ordinary kill blood, which is not the execute's.
			var flows = BloodFlowLedger.collect(player, HemoCapabilityAccess.getBloodVolume(player));
			double paid = -flows.contribution("manipulation_cast").map(BloodFlowContribution::appliedPerTick).orElse(0.0D);
			double refund = flows.contribution(ExsanguinateManip.REFUND_SOURCE).map(BloodFlowContribution::appliedPerTick).orElse(0.0D);
			helper.assertTrue(near(paid, price) && near(refund, price * ExsanguinateManip.REFUND_FRACTION),
					"the execute was not paid as Exsanguinate with its refund: paid " + paid + ", refunded " + refund + ", price " + price);
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the execute left the tether");
			release(player);
		});
	}

	/** Above three tenths the wrench tears: the husk's whole bank spent at once, the tether ended. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void hungerAccentTears(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "exsanguinate");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		script(helper, captured, 9, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			necrotic(player, husk, 4.0F);
			float health = husk.getHealth();
			double before = blood(player);
			helper.assertTrue(SculptingSessions.accent(player), "the tear was refused");
			helper.assertTrue(bank(husk) < EPS, "the tear left rot in the bank: " + bank(husk));
			double whole = 4.0D * com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules.manipulationDamageMultiplier(player, husk,
					ManipulationInit.exsanguinate.get());
			helper.assertTrue(Math.abs(health - husk.getHealth() - whole) < 0.01D + whole * 0.005D,
					"the torn bank dealt " + (health - husk.getHealth()) + ", not its whole 4 at face value");
			helper.assertTrue(near(before - blood(player), pulsePrice(player, "exsanguinate", HungerDrawRules.TEAR_ML,
					HungerDrawRules.CADENCE)), "the tear was not paid through Exsanguinate: " + (before - blood(player)));
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "the tear left the tether");
			helper.assertTrue(!SculptingSessions.accent(player), "a second tear came inside its wait");
			release(player);
			husk.discard();
		});
	}

	/** Before a latch, Fruiting known: the aimed rotting husk fruits and its neighbour takes Necrosis; a clean aim pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void hungerOpenAccentFruits(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "fruiting_contagion");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk carrier = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		Husk neighbour = husk(helper, stand.add(2.5D, 0.0D, 5.0D));
		script(helper, captured, 3, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0, "fixture: latched already");
			double before = blood(player);
			helper.assertTrue(!SculptingSessions.accent(player), "a clean aimed husk fruited");
			helper.assertTrue(blood(player) == before, "a refused fruiting was paid");
			necrotic(player, carrier, 0.0F);
			double price = castPrice(player, "fruiting_contagion");
			helper.assertTrue(SculptingSessions.accent(player), "the aimed carrier did not fruit");
			helper.assertTrue(near(before - blood(player), price), "the fruiting was not Fruiting Contagion's own cast: "
					+ (before - blood(player)));
			helper.assertTrue(landed(player, carrier, "fruiting_contagion", lost(carrier), 3.0D),
					"the carrier fruited for " + lost(carrier) + ", not 3 x Mastery");
			helper.assertTrue(effectTicks(carrier, MobEffects.WITHER) == 80, "the carrier withered " + effectTicks(carrier, MobEffects.WITHER) + " ticks, not 80");
			helper.assertTrue(stateTicks(neighbour, SchoolState.NECROSIS) == 160,
					"the rot spread to the neighbour for " + stateTicks(neighbour, SchoolState.NECROSIS) + " ticks, not 160");
			helper.assertTrue(HungerDrawSculpting.latched(player) < 0 && "insatiable_hunger".equals(sessionOf(player)),
					"the fruiting ended the hold: " + sessionOf(player));
			release(player);
			carrier.discard();
			neighbour.discard();
		});
	}

	/** Carrion chosen for the Hunger: each pulse forks to three afflicted husks near the first, none to a clean one. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void communionVariantForksToAfflicted(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "carrion_communion");
		HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant("insatiable_hunger", "carrion_communion");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk first = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		List<Husk> forks = List.of(husk(helper, stand.add(-2.5D, 0.0D, 6.0D)), husk(helper, stand.add(2.5D, 0.0D, 6.0D)),
				husk(helper, stand.add(0.0D, 0.0D, 8.0D)));
		Husk clean = husk(helper, stand.add(2.5D, 0.0D, 3.0D));
		for (Husk fork : forks) fork.addEffect(new MobEffectInstance(EffectInit.grave_debt, 400, 0));
		player.setHealth(8.0F);
		script(helper, captured, 11, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			try {
				// The Reliquary may choose it: the Hunger's kit offers Carrion as a choice of its own (wiring 28).
				helper.assertTrue(FamilyEntries.refusal(HemoCapabilityAccess.getKnownManipulations(player), "insatiable_hunger",
						"carrion_communion").isEmpty(), "the Reliquary cannot choose the communion for the Hunger");
				helper.assertTrue(HungerDrawSculpting.communing(player), "the chosen communion did not answer the hold");
				helper.assertTrue(HungerDrawSculpting.latched(player) == first.getId(), "the communion did not root on the aimed husk");
				helper.assertTrue(lost(first) > 0.0F, "the first husk was not drunk");
				helper.assertTrue(forks.stream().allMatch(fork -> lost(fork) > 0.0F), "not every afflicted husk was forked to");
				for (Husk fork : forks) {
					helper.assertTrue(landed(player, fork, "carrion_communion", lost(fork),
									HungerDrawRules.FORK_BASE + HungerDrawRules.FORK_PER_AFFLICTION),
							"a fork on a body with one affliction drank " + lost(fork) + ", not 0.75 x Mastery");
				}
				helper.assertTrue(lost(clean) == 0.0F, "a clean husk was forked to");
				helper.assertTrue(Math.abs(player.getHealth() - 8.0F - lost(first) * HungerDrawRules.HEAL_SHARE) < 0.05F,
						"the caster healed " + (player.getHealth() - 8.0F) + ", not half of the first body's " + lost(first));
			} finally {
				release(player);
				first.discard();
				forks.forEach(Husk::discard);
				clean.discard();
			}
		});
	}

	/** Carrion chosen but not known: the hold is the plain draw, with no forks. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void communionNeedsCarrionKnown(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant("insatiable_hunger", "carrion_communion");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk first = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		Husk fork = husk(helper, stand.add(2.5D, 0.0D, 6.0D));
		fork.addEffect(new MobEffectInstance(EffectInit.grave_debt, 400, 0));
		script(helper, captured, 11, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(FamilyEntries.refusal(HemoCapabilityAccess.getKnownManipulations(player), "insatiable_hunger",
					"carrion_communion").isPresent(), "an unknown Carrion was offered to the Hunger");
			helper.assertTrue(!HungerDrawSculpting.communing(player), "an unknown Carrion answered the hold");
			helper.assertTrue(lost(first) > 0.0F, "the plain draw did not drink");
			helper.assertTrue(lost(fork) == 0.0F, "the plain draw forked");
			release(player);
			first.discard();
			fork.discard();
		});
	}

	/**
	 * Carrion stays a memory of its own: its gates ask no Hunger level, so with Insatiable Hunger unknown its Absorption
	 * half still draws from remains on the ground and fills Mortem Temper from them.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void carrionToolKeepsItsGate(GameTestHelper helper) {
		clear(helper);
		Vec3 ground = feet(helper, 6.5D, 4.5D);
		net.minecraft.world.entity.item.ItemEntity flesh = new net.minecraft.world.entity.item.ItemEntity(helper.getLevel(),
				ground.x, ground.y, ground.z, new ItemStack(net.minecraft.world.item.Items.ROTTEN_FLESH, 3));
		flesh.setDeltaMovement(Vec3.ZERO);
		flesh.setNoGravity(true);
		helper.getLevel().addFreshEntity(flesh);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, null, "carrion_communion");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.getKnownManips().remove(ManipulationInit.insatiable_hunger.get());
			helper.assertTrue(ManipulationFamilyRegistry.form("carrion_communion").isEmpty(), "Carrion became a form of the Hunger");
			helper.assertTrue(ManipulationFamilyRegistry.form("fruiting_contagion").isEmpty(), "Fruiting became a form of the Hunger");
			helper.assertTrue(known.isManipulationAvailable(ManipulationInit.carrion_communion.get()),
					"Carrion asked for a Hunger level it does not need");
			helper.assertTrue(!ManipulationInit.carrion_communion.get().getSculptings(
					com.vincenthuto.hemomancy.common.manipulation.verb.Verb.ABSORB).isEmpty(), "Carrion lost its Absorption half");
			var temper = HemoCapabilityAccess.getBloodTemper(player);
			temper.set(EnumBloodTemper.MORTEM, 10.0F, TemperCharge.cap(player, EnumBloodTemper.MORTEM));
			aim(player, feet(helper, 3.5D, 4.5D), flesh.getBoundingBox().getCenter());
			FirstConversionsGameTests.absorbTick(player);
			helper.assertTrue(flesh.getItem().getCount() == 2, "the Absorption hand did not draw one flesh with the Hunger unknown: "
					+ flesh.getItem().getCount());
			// The flesh's 2 Mortem, less the pulse's quarter (as SecondSculptingsGameTests pins it).
			helper.assertTrue(Math.abs(temper.get(EnumBloodTemper.MORTEM) - 11.75F) < 1.0E-4F,
					"the remains did not fill Mortem Temper with the Hunger unknown: " + temper.get(EnumBloodTemper.MORTEM));
			player.stopUsingItem();
			SculptingSessions.end(player, true);
		} finally {
			flesh.discard();
		}
		helper.succeed();
	}

	// ── GUARD: the Dead Pledge ──

	/** The pledge known: the sneaking hold opens it, paid through Dead Pledge. */
	private static void pledge(ServerPlayer player) {
		raiseGuard(player);
		useTick(player);
	}

	/** A six-point blow lands nothing; let go, two fall due at once, then two every ten ticks. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void deadPledgeDefersThenFallsDue(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player);
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Zombie striker = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
		helper.assertTrue(Moveset.answering(player, MovesetSlot.GUARD).isEmpty(), "an unknown pledge answers the guard");
		learn(player, "dead_pledge");
		double before = blood(player);
		pledge(player);
		helper.assertTrue("dead_pledge".equals(sessionOf(player)) && DeadPledgeTally.isOpen(player),
				"the sneaking hold did not open the pledge: " + sessionOf(player));
		helper.assertTrue(near(before - blood(player), pulsePrice(player, "dead_pledge", DeadPledgeRules.UPKEEP_ML, 1)),
				"the raise's upkeep was not paid through Dead Pledge: " + (before - blood(player)));
		LivingDamageEvent.Pre blow = hit(player, player.damageSources().mobAttack(striker), 6.0F);
		DamageStages.defenders(blow);
		helper.assertTrue(blow.getNewDamage() < EPS, "a pledged blow landed: " + blow.getNewDamage());
		helper.assertTrue(Math.abs(DeadPledgeTally.pledged(player) - 6.0F) < EPS, "six were not pledged");
		float health = player.getHealth();
		release(player);
		long closed = helper.getLevel().getGameTime();
		helper.assertTrue(Math.abs(DeadPledgeTally.owed(player) - 4.0F) < EPS, "two did not fall due on the close: "
				+ DeadPledgeTally.owed(player));
		helper.assertTrue(Math.abs(health - player.getHealth() - DeadPledgeRules.FALL) < EPS,
				"the close's instalment landed " + (health - player.getHealth()) + ", not 2");
		helper.assertTrue(DeadPledgeTally.lockedOut(player), "the close did not start the re-raise lockout");
		float[] owed = { -1.0F, -1.0F };
		script(helper, captured, 22, now -> {
			DeadPledgeTally.tick(player);
			long since = helper.getLevel().getGameTime() - closed;
			if (since == DeadPledgeRules.FALL_CADENCE - 1) owed[0] = DeadPledgeTally.owed(player);
			if (since == DeadPledgeRules.FALL_CADENCE) owed[1] = DeadPledgeTally.owed(player);
		}, () -> {
			helper.assertTrue(Math.abs(owed[0] - 4.0F) < EPS && Math.abs(owed[1] - 2.0F) < EPS,
					"the next two did not fall ten ticks on: " + owed[0] + ", " + owed[1]);
			helper.assertTrue(DeadPledgeTally.owed(player) < EPS, "the pledge did not fall due whole");
			striker.discard();
		});
	}

	/** With twelve pledged and owed, a four-point blow lands four. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void deadPledgeCapLandsTheExcess(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "dead_pledge");
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie striker = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
			try {
				pledge(player);
				DeadPledgeTally.set(player, 8.0F, 4.0F);
				LivingDamageEvent.Pre blow = hit(player, player.damageSources().mobAttack(striker), 4.0F);
				DamageStages.defenders(blow);
				helper.assertTrue(Math.abs(blow.getNewDamage() - 4.0F) < EPS, "the excess over the cap did not land: " + blow.getNewDamage());
				helper.assertTrue(Math.abs(DeadPledgeTally.pledged(player) + DeadPledgeTally.owed(player) - DeadPledgeRules.CAP) < EPS,
						"the pledge passed its cap");
			} finally {
				release(player);
				DeadPledgeTally.clear(player);
				striker.discard();
			}
		}
		helper.succeed();
	}

	/** A re-raise inside forty ticks gets the plain block; after it a new pledge opens and the owed still fall due to nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void deadPledgeReRaiseStillFallsDue(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "dead_pledge");
		face(player, feet(helper, 10.5D, 2.5D), 0.0F, 0.0F);
		pledge(player);
		DeadPledgeTally.set(player, 12.0F, 0.0F);
		release(player);
		script(helper, captured, 71, now -> {
			DeadPledgeTally.tick(player);
			if (now == 5) {
				pledge(player);
				helper.assertTrue(!DeadPledgeTally.isOpen(player) && GuardService.hasSession(player),
						"a re-raise inside the lockout was not the plain block: " + sessionOf(player));
				release(player);
				GuardService.lower(player);
			}
			if (now == DeadPledgeRules.RERAISE_LOCKOUT + 1) {
				pledge(player);
				helper.assertTrue(DeadPledgeTally.isOpen(player), "the pledge did not open again after the lockout");
			}
			if (DeadPledgeTally.isOpen(player)) useTick(player);
		}, () -> {
			helper.assertTrue(DeadPledgeTally.owed(player) < EPS, "owed points stopped falling under the new pledge: "
					+ DeadPledgeTally.owed(player));
			release(player);
			DeadPledgeTally.clear(player);
		});
	}

	/** A fall and the void land in full under the pledge and add nothing to it. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void deadPledgeExcludesFallAndVoid(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "dead_pledge");
			face(player, feet(helper, 10.5D, 2.5D), 0.0F, 0.0F);
			try {
				pledge(player);
				for (DamageSource source : List.of(player.damageSources().fall(), player.damageSources().fellOutOfWorld(),
						DeadPledgeTally.source(player))) {
					LivingDamageEvent.Pre blow = hit(player, source, 3.0F);
					DamageStages.defenders(blow);
					helper.assertTrue(Math.abs(blow.getNewDamage() - 3.0F) < EPS, source.getMsgId() + " was pledged: " + blow.getNewDamage());
				}
				helper.assertTrue(DeadPledgeTally.pledged(player) < EPS, "an excluded blow was pledged");
			} finally {
				release(player);
				DeadPledgeTally.clear(player);
			}
		}
		helper.succeed();
	}

	/** A logout saves everything as owed and lands nothing; the next login owes it again, falling only after a moment. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void deadPledgeSurvivesRelog(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "dead_pledge");
		DeadPledgeTally.set(player, 3.0F, 5.0F);
		float health = player.getHealth();
		DeadPledgeTally.logout(player);
		helper.assertTrue(player.getHealth() == health, "something landed on the logout");
		helper.assertTrue(DeadPledgeTally.owed(player) == 0.0F, "the pledge outlived the logout in the session");
		DeadPledgeTally.restore(player);
		helper.assertTrue(Math.abs(DeadPledgeTally.owed(player) - 8.0F) < EPS, "the login did not owe what was saved: "
				+ DeadPledgeTally.owed(player));
		float[] early = new float[1];
		script(helper, captured, DeadPledgeRules.LOGIN_GRACE + 2, now -> {
			DeadPledgeTally.tick(player);
			if (now == DeadPledgeRules.LOGIN_GRACE - 2) early[0] = DeadPledgeTally.owed(player);
		}, () -> {
			helper.assertTrue(Math.abs(early[0] - 8.0F) < EPS, "an instalment fell inside the login's grace");
			helper.assertTrue(DeadPledgeTally.owed(player) < 8.0F - EPS, "the instalments did not resume after the grace");
			DeadPledgeTally.clear(player);
		});
	}

	/** Under the R cast's pledge and while owed, four dealt to a rotting husk redeems two; a kill redeems three more. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void deadPledgeRedeemedByHarmingAfflicted(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "dead_pledge");
			Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
			try {
				helper.assertTrue(ManipulationInit.dead_pledge.get().tryPerformAction(player, player.level(), player.getMainHandItem(),
						player.blockPosition(), 0.0F), "the R cast did not open a pledge");
				helper.assertTrue(DeadPledgeTally.isOpen(player), "the R cast's pledge is not open");
				DeadPledgeTally.set(player, 0.0F, 6.0F);
				necrotic(player, husk, 0.0F);
				DamageStages.consumers(hit(husk, player.damageSources().playerAttack(player), 4.0F));
				helper.assertTrue(Math.abs(DeadPledgeTally.owed(player) - 4.0F) < EPS, "four dealt did not redeem two: "
						+ DeadPledgeTally.owed(player));
				husk.setHealth(2.0F);
				DamageStages.consumers(hit(husk, player.damageSources().playerAttack(player), 4.0F));
				helper.assertTrue(DeadPledgeTally.owed(player) < EPS, "a kill did not redeem its three and the two it dealt: "
						+ DeadPledgeTally.owed(player));
			} finally {
				DeadPledgeTally.clear(player);
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** A husk carrying only Grave Debt is afflicted and redeems; its Grave Debt is left on it. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void deadPledgeLeavesGraveDebtAlone(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "dead_pledge");
			Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
			try {
				husk.addEffect(new MobEffectInstance(EffectInit.grave_debt, 400, 0));
				int left = husk.getEffect(EffectInit.grave_debt).getDuration();
				DeadPledgeTally.set(player, 0.0F, 6.0F);
				DamageStages.consumers(hit(husk, player.damageSources().playerAttack(player), 4.0F));
				helper.assertTrue(Math.abs(DeadPledgeTally.owed(player) - 4.0F) < EPS, "a Grave Debt body did not count as afflicted");
				helper.assertTrue(husk.hasEffect(EffectInit.grave_debt) && husk.getEffect(EffectInit.grave_debt).getDuration() == left,
						"the pledge touched the Grave Debt mark");
			} finally {
				DeadPledgeTally.clear(player);
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** A zombie that strikes the pledged caster takes Necrosis; an arrow's shooter does not. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void deadPledgeMarksTheStriker(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "dead_pledge");
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie zombie = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
			Skeleton skeleton = still(helper, EntityType.SKELETON, stand.add(0.0D, 0.0D, 3.0D));
			Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
			arrow.setOwner(skeleton);
			arrow.setPos(stand.add(0.0D, 1.0D, 1.0D));
			try {
				pledge(player);
				DamageStages.defenders(hit(player, player.damageSources().mobAttack(zombie), 2.0F));
				DamageStages.defenders(hit(player, player.damageSources().arrow(arrow, skeleton), 2.0F));
				helper.assertTrue(SchoolStates.has(zombie, SchoolState.NECROSIS), "the striker was not marked");
				helper.assertTrue(stateTicks(zombie, SchoolState.NECROSIS) == DeadPledgeRules.STRIKER_NECROSIS,
						"the striker's Necrosis lasts " + stateTicks(zombie, SchoolState.NECROSIS) + " ticks, not 80");
				helper.assertTrue(!SchoolStates.has(skeleton, SchoolState.NECROSIS), "an arrow's shooter was marked");
			} finally {
				release(player);
				DeadPledgeTally.clear(player);
				zombie.discard();
				skeleton.discard();
			}
		}
		helper.succeed();
	}

	/** An upkeep short of blood closes the pledge and what it took falls due as ever. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void deadPledgeShortBloodStillFallsDue(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "dead_pledge");
		face(player, feet(helper, 10.5D, 2.5D), 0.0F, 0.0F);
		pledge(player);
		DeadPledgeTally.set(player, 6.0F, 0.0F);
		HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
		script(helper, captured, 12, now -> {
			if (DeadPledgeTally.isOpen(player)) useTick(player);
			DeadPledgeTally.tick(player);
		}, () -> {
			helper.assertTrue(!DeadPledgeTally.isOpen(player), "an unpaid upkeep left the pledge open");
			helper.assertTrue(DeadPledgeTally.owed(player) > 0.0F && DeadPledgeTally.owed(player) < 6.0F,
					"what was pledged did not fall due: " + DeadPledgeTally.owed(player));
			DeadPledgeTally.clear(player);
		});
	}

	/**
	 * The instalments are the pledge's own damage, never Wither: with Blackhearted active, its handler turns a wither
	 * blow into saturation, and turns none of an instalment, which lands whole.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void blackheartedIgnoresThePledge(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "blackhearted");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			List<String> equipped = new java.util.ArrayList<>(known.getEquippedManipNames());
			equipped.add("blackhearted");
			known.setEquippedManipNames(equipped);
			if (!known.isPassiveActive("blackhearted")) known.togglePassive("blackhearted");
			helper.assertTrue(ManipulationInit.blackhearted.get().isPassiveReady(player), "fixture: Blackhearted is not active");
			DamageSource source = DeadPledgeTally.source(player);
			helper.assertTrue(source.is(DeadPledgeTally.DAMAGE), "an instalment is not the pledge's own damage");
			helper.assertTrue(!source.is(net.minecraft.world.damagesource.DamageTypes.WITHER), "an instalment reads as Wither");
			helper.assertTrue(source.getEntity() == null && source.getDirectEntity() == null, "an instalment names a striker");
			var hearts = HemoCapabilityAccess.getPowerGuardrails(player);
			// The control: Blackhearted's handler does turn a wither blow.
			var wither = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player,
					new DamageContainer(player.damageSources().wither(), 4.0F));
			net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(wither);
			helper.assertTrue(wither.getAmount() < 4.0F - EPS, "fixture: Blackhearted did not metabolise a wither blow: " + wither.getAmount());
			float saturation = hearts.getNecroticSaturation();
			// An instalment through the same handler: untouched.
			var pledged = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(player, new DamageContainer(source, 4.0F));
			net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(pledged);
			helper.assertTrue(Math.abs(pledged.getAmount() - 4.0F) < EPS, "Blackhearted turned part of an instalment: " + pledged.getAmount());
			helper.assertTrue(hearts.getNecroticSaturation() == saturation, "an instalment fed Blackhearted's saturation");
			// And a real instalment falling due lands whole.
			player.setHealth(player.getMaxHealth());
			float health = player.getHealth();
			DeadPledgeTally.set(player, 0.0F, 4.0F);
			DeadPledgeTally.tick(player);
			helper.assertTrue(Math.abs(health - player.getHealth() - DeadPledgeRules.FALL) < EPS,
					"an instalment under Blackhearted landed " + (health - player.getHealth()) + ", not 2");
			helper.assertTrue(hearts.getNecroticSaturation() == saturation, "the fallen instalment fed Blackhearted's saturation");
			DeadPledgeTally.clear(player);
		}
		helper.succeed();
	}

	/** Each upkeep while the pledge is held is 4 mL and 3 mL for each point pledged since the last. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void deadPledgeUpkeepPricesThePointsPledged(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		mortem(player, "dead_pledge");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Zombie striker = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
		pledge(player);
		DamageStages.defenders(hit(player, player.damageSources().mobAttack(striker), 6.0F));
		helper.assertTrue(Math.abs(DeadPledgeTally.pledged(player) - 6.0F) < EPS, "fixture: six were not pledged");
		double[] paid = { 0.0D, 0.0D };
		double[] price = { pulsePrice(player, "dead_pledge", DeadPledgeRules.upkeep(6.0F), 1) };
		script(helper, captured, DeadPledgeRules.UPKEEP_CADENCE + 1, now -> {
			double before = blood(player);
			useTick(player);
			paid[0] += before - blood(player);
			if (before - blood(player) > 0.0D) paid[1]++;
		}, () -> {
			helper.assertTrue(paid[1] == 1.0D, "the held pledge paid " + paid[1] + " upkeeps in the ten ticks after its raise, not one");
			helper.assertTrue(near(paid[0], price[0]), "the upkeep after six pledged cost " + paid[0] + ", not 4 + 3 x 6 (" + price[0] + ")");
			release(player);
			DeadPledgeTally.clear(player);
			striker.discard();
		});
	}

	// ── MOVE: Gravewalk ──

	/**
	 * Hunger active, Gravewalk and Blood Rush known, standing on the stone floor at x facing +z, out of its spawn
	 * protection so a blow that the walk lets through lands and one it turns aside is turned by the walk.
	 */
	private static Vec3 walker(GameTestHelper helper, ServerPlayer player, double x) {
		mortem(player, "gravewalk", "blood_rush");
		CapturedPlayer.endSpawnProtection(player);
		Vec3 stand = feet(helper, x, 1.5D);
		face(player, stand, 0.0F, 0.0F);
		return stand;
	}

	private static void endWalk(ServerPlayer player) {
		MoveService.release(player);
		MovesetTicks.stop(player, GravewalkPassages.TICKER);
	}

	/** Seven blocks under, Necrosis on the husk passed beneath, and the rise strikes the husk standing at the exit. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkPassesAndRises(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 start = walker(helper, player, 10.5D);
			Husk passed = husk(helper, start.add(0.0D, 0.0D, 3.0D));
			Husk exit = husk(helper, start.add(0.6D, 0.0D, 7.6D));
			try {
				helper.assertTrue(Moveset.move(player).filter(move -> move instanceof GravewalkStrike).isPresent(),
						"Gravewalk does not answer the movement key with the Hunger active");
				double before = blood(player);
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				helper.assertTrue(GravewalkPassages.walking(player), "the press did not sink the walker");
				helper.assertTrue(near(before - blood(player), pulsePrice(player, "gravewalk", GravewalkRules.PRESS_ML,
						GravewalkRules.PRESS_CADENCE)), "the press was not paid through Gravewalk: " + (before - blood(player)));
				for (int tick = 1; tick <= GravewalkRules.PASSAGE_END; tick++) step(player);
				helper.assertTrue(Math.abs(fromStart(player, start) - GravewalkRules.LENGTH) < 0.3D,
						"the passage did not carry seven blocks: " + fromStart(player, start));
				helper.assertTrue(SchoolStates.has(passed, SchoolState.NECROSIS), "the husk passed beneath took no Necrosis");
				long passedFor = stateTicks(passed, SchoolState.NECROSIS);
				helper.assertTrue(passedFor <= GravewalkRules.PATH_NECROSIS && passedFor > GravewalkRules.PATH_NECROSIS - GravewalkRules.PASSAGE_END,
						"the husk passed beneath took " + passedFor + " ticks of Necrosis left, not 80 laid in the passage");
				helper.assertTrue(lost(passed) == 0.0F, "the husk passed beneath was struck");
				helper.assertTrue(GravewalkPassages.phase(player) == GravewalkRules.Phase.RISING, "the walker did not rise at 14");
				helper.assertTrue(landed(player, exit, "gravewalk", lost(exit), GravewalkRules.RISE_BASE),
						"the rise struck the husk at the exit for " + lost(exit) + ", not 2 x Mastery");
				helper.assertTrue(stateTicks(exit, SchoolState.NECROSIS) == GravewalkRules.RISE_NECROSIS,
						"the rise laid " + stateTicks(exit, SchoolState.NECROSIS) + " ticks of Necrosis, not 120");
				helper.assertTrue(exit.getDeltaMovement().y > GravewalkRules.RISE_LIFT - 0.1D, "the rise did not lift the husk: " + exit.getDeltaMovement());
				helper.assertTrue(ManipulationInit.gravewalk.get().getCooldownTicks() == GravewalkRules.COOLDOWN,
						"Gravewalk's cooldown is not its 60 ticks");
			} finally {
				endWalk(player);
				passed.discard();
				exit.discard();
			}
		}
		helper.succeed();
	}

	/** A walk's shelter holds off no owed point: an instalment it turns away is still owed. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void gravewalkShelterKeepsWhatIsOwed(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			walker(helper, player, 10.5D);
			try {
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				for (int tick = 0; tick < 4 && !GravewalkPassages.sheltered(player); tick++) step(player);
				helper.assertTrue(GravewalkPassages.sheltered(player), "fixture: the walker is not sheltered");
				DeadPledgeTally.set(player, 0.0F, 4.0F);
				float health = player.getHealth();
				DeadPledgeTally.tick(player);
				helper.assertTrue(player.getHealth() == health, "fixture: the shelter let the instalment land");
				helper.assertTrue(Math.abs(DeadPledgeTally.owed(player) - 4.0F) < EPS,
						"the shelter erased owed points: " + DeadPledgeTally.owed(player));
			} finally {
				endWalk(player);
				DeadPledgeTally.clear(player);
			}
		}
		helper.succeed();
	}

	/** Airborne, on water, and on its cooldown after a walk, the press is the plain rush at Blood Rush's price. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void gravewalkFallsToPlainRush(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer airborne = CapturedPlayer.create(helper); CapturedPlayer wet = CapturedPlayer.create(helper);
				CapturedPlayer cooled = CapturedPlayer.create(helper)) {
			walker(helper, airborne.player, 3.5D);
			airborne.player.setOnGround(false);
			MoveService.press(airborne.player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!GravewalkPassages.walking(airborne.player) && !MoveService.rushReady(airborne.player),
					"in the air the press was not the rush");
			helper.getLevel().setBlockAndUpdate(at(helper, 10, 0, 1), Blocks.WATER.defaultBlockState());
			walker(helper, wet.player, 10.5D);
			MoveService.press(wet.player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!GravewalkPassages.walking(wet.player) && !MoveService.rushReady(wet.player),
					"over water the press was not the rush");
			helper.getLevel().setBlockAndUpdate(at(helper, 10, 0, 1), Blocks.STONE.defaultBlockState());
			ServerPlayer player = cooled.player;
			walker(helper, player, 17.5D);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			for (int tick = 1; tick <= GravewalkRules.PASSAGE_END + GravewalkRules.RISE_TICKS + 1; tick++) step(player);
			helper.assertTrue(!GravewalkPassages.walking(player), "fixture: the walk is still running");
			player.setOnGround(true);
			double rush = pulsePrice(player, "blood_rush", com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.get().rushMl(),
					com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning.get().rushCooldownTicks());
			double before = blood(player);
			MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
			helper.assertTrue(!GravewalkPassages.walking(player) && !MoveService.rushReady(player),
					"on its cooldown the press was not the rush");
			helper.assertTrue(near(before - blood(player), rush), "the rush on the walk's cooldown cost " + (before - blood(player))
					+ ", not Blood Rush's " + rush);
		}
		helper.succeed();
	}

	/** A wall two high ends the passage where it stands; a one-high gap is crawled under. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkStopsAtWallAndSlipsUnderGap(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer walled = CapturedPlayer.create(helper); CapturedPlayer gapped = CapturedPlayer.create(helper)) {
			for (int y = 1; y <= 2; y++) helper.getLevel().setBlockAndUpdate(at(helper, 4, y, 4), Blocks.STONE.defaultBlockState());
			for (int z = 3; z <= 6; z++) helper.getLevel().setBlockAndUpdate(at(helper, 14, 2, z), Blocks.STONE.defaultBlockState());
			Vec3 wallStart = walker(helper, walled.player, 4.5D);
			MoveService.press(walled.player, new Vec3(0.0D, 0.0D, 1.0D));
			for (int tick = 1; tick <= GravewalkRules.PASSAGE_END; tick++) step(walled.player);
			helper.assertTrue(fromStart(walled.player, wallStart) < 3.0D, "the walk passed through a wall: " + fromStart(walled.player, wallStart));
			Vec3 gapStart = walker(helper, gapped.player, 14.5D);
			MoveService.press(gapped.player, new Vec3(0.0D, 0.0D, 1.0D));
			for (int tick = 1; tick <= GravewalkRules.PASSAGE_END; tick++) step(gapped.player);
			helper.assertTrue(fromStart(gapped.player, gapStart) > 6.5D, "the walk did not crawl under a one-high gap: "
					+ fromStart(gapped.player, gapStart));
			endWalk(walled.player);
			endWalk(gapped.player);
		}
		helper.succeed();
	}

	/** In the passage a zombie's blow and an arrow are cancelled, and both creatures lose the walker until the rise. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkShelterAndUnseen(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 start = walker(helper, player, 10.5D);
			Zombie zombie = still(helper, EntityType.ZOMBIE, start.add(3.0D, 0.0D, 0.0D));
			Skeleton skeleton = still(helper, EntityType.SKELETON, start.add(-3.0D, 0.0D, 0.0D));
			try {
				zombie.setTarget(player);
				skeleton.setTarget(player);
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				for (int tick = 1; tick <= 6; tick++) step(player);
				float health = player.getHealth();
				Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
				arrow.setOwner(skeleton);
				helper.assertTrue(!player.hurt(player.damageSources().mobAttack(zombie), 4.0F), "a blow landed in the passage");
				helper.assertTrue(!player.hurt(player.damageSources().arrow(arrow, skeleton), 4.0F), "an arrow landed in the passage");
				helper.assertTrue(player.getHealth() == health && player.getArrowCount() == 0, "the passage was struck");
				helper.assertTrue(zombie.getTarget() == null && skeleton.getTarget() == null, "a creature still saw the walker");
				zombie.setTarget(player);
				helper.assertTrue(zombie.getTarget() == null, "a creature took the walker again under the ground");
			} finally {
				endWalk(player);
				zombie.discard();
				skeleton.discard();
			}
		}
		helper.succeed();
	}

	/** Lying under, a blow at the mound lands; the zombie still cannot take the walker. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkLyingIsHittable(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 start = walker(helper, player, 10.5D);
			Zombie zombie = still(helper, EntityType.ZOMBIE, start.add(3.0D, 0.0D, 3.0D));
			try {
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				step(player);
				MoveService.latch(player);
				helper.assertTrue(MoveService.schoolHolding(player), "Gravewalk did not take the held key");
				for (int tick = 2; tick <= GravewalkRules.PASSAGE_END + 1; tick++) step(player);
				helper.assertTrue(GravewalkPassages.phase(player) == GravewalkRules.Phase.LYING, "the held key did not lie under: "
						+ GravewalkPassages.phase(player));
				float health = player.getHealth();
				helper.assertTrue(player.hurt(player.damageSources().mobAttack(zombie), 3.0F) && player.getHealth() < health,
						"a blow at the mound did not land");
				zombie.setTarget(player);
				helper.assertTrue(zombie.getTarget() == null, "the zombie found the walker lying under");
			} finally {
				endWalk(player);
				zombie.discard();
			}
		}
		helper.succeed();
	}

	/** A boss keeps its target through the walk. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkBossKeepsTarget(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 start = walker(helper, player, 10.5D);
			Mob boss = still(helper, EntityType.ELDER_GUARDIAN, start.add(4.0D, 0.0D, 0.0D));
			try {
				boss.setTarget(player);
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				for (int tick = 1; tick <= 8; tick++) step(player);
				helper.assertTrue(boss.getTarget() == player, "a boss lost the walker");
			} finally {
				endWalk(player);
				boss.discard();
			}
		}
		helper.succeed();
	}

	/** A key let go at tick 8, and a Staff dropped at tick 8, each finish the passage and rise at 14, sheltered no more. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkReleaseMidPassageRises(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer released = CapturedPlayer.create(helper); CapturedPlayer dropped = CapturedPlayer.create(helper)) {
			for (ServerPlayer player : List.of(released.player, dropped.player)) {
				walker(helper, player, player == released.player ? 5.5D : 15.5D);
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				step(player);
				MoveService.latch(player);
				for (int tick = 2; tick <= 8; tick++) step(player);
				if (player == released.player) MoveService.release(player);
				else player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				for (int tick = 9; tick < GravewalkRules.PASSAGE_END; tick++) {
					step(player);
					helper.assertTrue(GravewalkPassages.phase(player) == GravewalkRules.Phase.PASSAGE, "the passage ended early at " + tick);
				}
				step(player);
				helper.assertTrue(GravewalkPassages.phase(player) == GravewalkRules.Phase.RISING, "the walker did not rise at 14");
				helper.assertTrue(!GravewalkPassages.sheltered(player) && !GravewalkPassages.unseen(player),
						"the shelter or the hiding outlived the rise");
				endWalk(player);
			}
		}
		helper.succeed();
	}

	/** Thirty ticks lain under rise at 2.5 times what a walk with none lain does (5 against 2). */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void gravewalkLyingUnderGrowsTheRise(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer lier = CapturedPlayer.create(helper); CapturedPlayer riser = CapturedPlayer.create(helper)) {
			Vec3 lieStart = walker(helper, lier.player, 4.5D);
			Vec3 riseStart = walker(helper, riser.player, 15.5D);
			Husk lying = husk(helper, lieStart.add(0.6D, 0.0D, 7.6D));
			Husk rising = husk(helper, riseStart.add(0.6D, 0.0D, 7.6D));
			try {
				MoveService.press(lier.player, new Vec3(0.0D, 0.0D, 1.0D));
				MoveService.press(riser.player, new Vec3(0.0D, 0.0D, 1.0D));
				double lieCost = pulsePrice(lier.player, "gravewalk", GravewalkRules.LIE_ML, GravewalkRules.LIE_CADENCE);
				double pressed = blood(lier.player);
				step(lier.player);
				step(riser.player);
				MoveService.latch(lier.player);
				for (int tick = 2; tick <= GravewalkRules.PASSAGE_END; tick++) {
					step(lier.player);
					step(riser.player);
				}
				for (int tick = 0; tick <= GravewalkRules.LIE_MAX; tick++) step(lier.player);
				helper.assertTrue(GravewalkPassages.phase(lier.player) == GravewalkRules.Phase.RISING,
						"the walker did not rise after thirty ticks lain");
				helper.assertTrue(landed(riser.player, rising, "gravewalk", lost(rising), GravewalkRules.RISE_BASE),
						"the walk with none lain rose for " + lost(rising) + ", not 2 x Mastery");
				helper.assertTrue(landed(lier.player, lying, "gravewalk", lost(lying), GravewalkRules.RISE_MAX),
						"thirty ticks lain rose for " + lost(lying) + ", not 5 x Mastery");
				helper.assertTrue(near(pressed - blood(lier.player), 3.0D * lieCost),
						"thirty ticks lain cost " + (pressed - blood(lier.player)) + ", not three 6 mL pulses (" + 3.0D * lieCost + ")");
			} finally {
				endWalk(lier.player);
				endWalk(riser.player);
				lying.discard();
				rising.discard();
			}
		}
		helper.succeed();
	}

	/** A press in the air is the plain rush, and the key held at a wall after it is plain blood's cling, not a walk's hold. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkLeavesTheClingToPlainBlood(GameTestHelper helper) {
		clear(helper);
		for (int y = 1; y <= 6; y++) for (int z = 2; z <= 12; z++) helper.getLevel().setBlock(at(helper, 6, y, z), Blocks.STONE.defaultBlockState(), 2);
		Vec3 base = Vec3.atLowerCornerOf(at(helper, 0, 1, 0));
		Vec3 flush = base.add(6.0D - 0.3D - 0.01D, 2.0D, 7.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			mortem(player, "gravewalk", "blood_rush", "venous_cling");
			player.setPos(flush.x, flush.y, flush.z);
			player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, base.add(6.0D, 3.3D, 7.5D));
			player.setOldPosAndRot();
			player.setOnGround(false);
			MoveService.press(player, new Vec3(1.0D, 0.0D, 0.0D));
			helper.assertTrue(!GravewalkPassages.walking(player) && !MoveService.rushReady(player), "the press in the air was not the rush");
			player.setDeltaMovement(Vec3.ZERO);
			MoveService.latch(player);
			helper.assertTrue(!GravewalkPassages.walking(player) && !MoveService.schoolHolding(player), "Gravewalk took the held key after a rush");
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the held key did not cling at the wall: " + captured.said());
			HemoCapabilityAccess.getCling(player).clear();
		}
		helper.succeed();
	}

	/** With Temper run dry the walk carries five blocks, never lies under with the key held, and rises at its work share. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void gravewalkDryWalksFiveAndNeverLies(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			Vec3 start = walker(helper, player, 10.5D);
			var temper = HemoCapabilityAccess.getBloodTemper(player);
			for (EnumBloodTemper school : EnumBloodTemper.values()) temper.set(school, 0.0F, TemperCharge.cap(player, school));
			Husk exit = husk(helper, start.add(0.6D, 0.0D, 5.6D));
			try {
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				helper.assertTrue(GravewalkPassages.walking(player), "a dry press did not walk (Temper never refuses)");
				step(player);
				MoveService.latch(player);
				for (int tick = 2; tick <= GravewalkRules.PASSAGE_END + 1; tick++) step(player);
				helper.assertTrue(Math.abs(fromStart(player, start) - GravewalkRules.DRY_LENGTH) < 0.4D,
						"a dry walk carried " + fromStart(player, start) + " blocks, not 5");
				helper.assertTrue(GravewalkPassages.phase(player) == GravewalkRules.Phase.RISING,
						"a dry walk with the key held did not rise: " + GravewalkPassages.phase(player));
				helper.assertTrue(lost(exit) > 0.0F && !landed(player, exit, "gravewalk", lost(exit), GravewalkRules.RISE_BASE),
						"a dry walk's rise did not land softer: " + lost(exit));
			} finally {
				endWalk(player);
				exit.discard();
			}
		}
		helper.succeed();
	}

	/** Temper run dry, a cut lands at 0.7 and adds 25 ticks of Blood Loss; blood short, it swings and lands nothing, unpaid. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void reapingCutDryLandsSofter(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer dry = CapturedPlayer.create(helper); CapturedPlayer short_ = CapturedPlayer.create(helper)) {
			ServerPlayer player = dry.player;
			mortem(player, "hemorrhage");
			var temper = HemoCapabilityAccess.getBloodTemper(player);
			for (EnumBloodTemper school : EnumBloodTemper.values()) temper.set(school, 0.0F, TemperCharge.cap(player, school));
			Vec3 stand = feet(helper, 5.5D, 2.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk husk = husk(helper, stand.add(0.0D, 0.0D, 2.5D));
			ServerPlayer broke = short_.player;
			mortem(broke, "hemorrhage");
			HemoCapabilityAccess.getBloodVolume(broke).setBloodVolume(2.0D);
			Vec3 other = feet(helper, 15.5D, 2.5D);
			face(broke, other, 0.0F, 0.0F);
			Husk spared = husk(helper, other.add(0.0D, 0.0D, 2.5D));
			try {
				helper.assertTrue(MovesetDispatcher.light(player), "the dry cut was refused");
				helper.assertTrue(landed(player, husk, "hemorrhage", lost(husk), ReapingCutRules.DAMAGE * ReapingCutRules.DRY_SCALE),
						"a dry cut struck " + lost(husk) + ", not 0.7 x Mastery");
				helper.assertTrue(effectTicks(husk, EffectInit.blood_loss) == ReapingCutRules.DRY_BLOOD_LOSS_TICKS,
						"a dry cut laid " + effectTicks(husk, EffectInit.blood_loss) + " ticks of Blood Loss, not 25");
				helper.assertTrue(MovesetDispatcher.light(broke), "a cut short of blood fell through to the whip");
				helper.assertTrue(lost(spared) == 0.0F && !spared.hasEffect(EffectInit.blood_loss), "a cut short of blood landed");
				helper.assertTrue(blood(broke) == 2.0D, "a cut short of blood was paid");
			} finally {
				husk.discard();
				spared.discard();
			}
		}
		helper.succeed();
	}

	/** With the Living Sickle out, the movement key walks under. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void sickleTakesGravewalk(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "conjure_sickle", "conjure_sickle");
			learn(player, "gravewalk");
			holdForm(player, new ItemStack(ItemInit.living_sickle.get()), LivingStaffWeaponFormRules.CONJURE_SICKLE);
			face(player, feet(helper, 10.5D, 1.5D), 0.0F, 0.0F);
			try {
				helper.assertTrue(Moveset.move(player).filter(move -> move instanceof GravewalkStrike).isPresent(),
						"the sickle's movement key is not Gravewalk");
				MoveService.press(player, new Vec3(0.0D, 0.0D, 1.0D));
				helper.assertTrue(GravewalkPassages.walking(player), "the sickle's key did not walk under");
			} finally {
				endWalk(player);
			}
		}
		helper.succeed();
	}
}
