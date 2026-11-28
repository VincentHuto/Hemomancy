package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodBoltEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingSickleHookEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingClawsRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingCrossbowChain;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingCrossbowChainRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleCombatRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLuxRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLunge;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.TemperWeaponHelper;
import com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Weapon forms in the moveset (2026-11-28), finishers B: each form's heavy use reads its Temper's state on the bodies it
 * reaches, spends it and pays off, and does nothing extra on a body without it.
 *
 * <ul>
 * <li>Crossbow: the bolt's chain jumps along Disrupted bodies, spending each and going a hop further per level.</li>
 * <li>Spear: the lunge passes through Illuminated bodies, spending the light to strike each.</li>
 * <li>Sickle: the Blood Hook drains a body already Necrotic, healing the caster by its banked Necrosis.</li>
 * <li>Claws: a rake on an Obscured body from behind spends it for a guaranteed critical.</li>
 * </ul>
 *
 * The caster is a captured player who is never ticked, so each test drives the use's own service or hit itself.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class FormFinisherBGameTests {
	private static final String EMPTY = "empty";
	private static final double HP = 300.0D;
	private static final float EPS = 1.0E-3F;

	private FormFinisherBGameTests() {
	}

	// ── Fixtures ──

	private static ServerPlayer caster(CapturedPlayer captured, ItemStack held) {
		ServerPlayer player = captured.player;
		MovesetFixtures.prepare(player, 2_000.0D, null);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}

	/** A still vindicator with plenty of health and no armour, never knocked about, facing {@code yaw}. */
	private static Vindicator body(GameTestHelper helper, double x, double z, float yaw) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		Vec3 feet = MovesetFixtures.feet(helper, x, z);
		body.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
		body.setYHeadRot(yaw);
		body.setYBodyRot(yaw);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HP);
		body.setHealth((float) HP);
		body.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static float lost(LivingEntity body) {
		return (float) (HP - body.getHealth());
	}

	private static void disrupt(ServerPlayer player, LivingEntity body, int levels) {
		SchoolStates.apply(player, body, SchoolState.DISRUPTED, 0, levels);
	}

	private static void discard(Entity... entities) {
		for (Entity entity : entities) entity.discard();
	}

	// ── The Crossbow ──

	/**
	 * A struck body carrying two levels of Disrupted buys the chain two hops past its plain three; the bought hops land
	 * only on Disrupted bodies (each adding its own level), never softer than half, and spend what they land on.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theChainRunsOnAlongDisruptedBodiesAndSpendsThem(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_crossbow.get()));
		Vindicator primary = body(helper, 2, 7, 0), h1 = body(helper, 5, 7, 0), h2 = body(helper, 8, 7, 0);
		Vindicator h3 = body(helper, 11, 7, 0), h4 = body(helper, 14, 7, 0), h5 = body(helper, 17, 7, 0);
		Vindicator h6 = body(helper, 20, 7, 0);
		try {
			disrupt(player, primary, 2);
			disrupt(player, h4, 1);
			helper.assertTrue(SchoolStates.levels(primary, SchoolState.DISRUPTED) == 2, "the struck body was not charged to two");
			float mult = TemperAffinityRules.damageMultiplier(player, h4, EnumBloodTemper.DUCTILIS, null);
			int hops = LivingCrossbowChain.run(helper.getLevel(), player, player.getMainHandItem(), primary, 8.0F,
					SchoolStates.levels(primary, SchoolState.DISRUPTED));
			// Three plain hops, then the two the struck body bought: h4 (Disrupted, adds one more), h5 left plain stops it.
			helper.assertTrue(hops == 4, "the chain made " + hops + " hops, not four");
			helper.assertTrue(!SchoolStates.has(primary, SchoolState.DISRUPTED), "the struck body's Disrupted was not spent");
			helper.assertTrue(Math.abs(lost(h4) - LivingCrossbowChainRules.chainDamage(8.0F, 3, true) * mult) < 0.05F,
					"the conducted hop landed " + lost(h4) + ", not half the bolt");
			helper.assertTrue(!SchoolStates.has(h4, SchoolState.DISRUPTED), "the conducted hop laid Disrupted back on what it spent");
			helper.assertTrue(lost(h5) == 0.0F && lost(h6) == 0.0F, "a bought hop landed on a plain body");
			helper.assertTrue(SchoolStates.has(h1, SchoolState.DISRUPTED), "a plain hop no longer charges its body");
		} finally {
			discard(primary, h1, h2, h3, h4, h5, h6);
			captured.close();
		}
		helper.succeed();
	}

	/** A plain struck body: the chain keeps its three hops and leaves a Disrupted body out of reach as it was. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aPlainChainKeepsItsThreeHopsAndSpendsNothing(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_crossbow.get()));
		Vindicator primary = body(helper, 2, 7, 0), h1 = body(helper, 5, 7, 0), h2 = body(helper, 8, 7, 0);
		Vindicator h3 = body(helper, 11, 7, 0), h4 = body(helper, 17, 7, 0);
		try {
			disrupt(player, h4, 1);
			float mult = TemperAffinityRules.damageMultiplier(player, h1, EnumBloodTemper.DUCTILIS, null);
			int hops = LivingCrossbowChain.run(helper.getLevel(), player, player.getMainHandItem(), primary, 8.0F, 0);
			helper.assertTrue(hops == LivingCrossbowChainRules.MAX_HOPS, "the plain chain made " + hops + " hops");
			helper.assertTrue(Math.abs(lost(h1) - 6.0F * mult) < 0.05F && Math.abs(lost(h2) - 4.0F * mult) < 0.05F
					&& Math.abs(lost(h3) - 2.0F * mult) < 0.05F, "the plain falloff changed");
			helper.assertTrue(lost(h4) == 0.0F && SchoolStates.levels(h4, SchoolState.DISRUPTED) == 1,
					"the plain chain reached or spent a Disrupted body out of its reach");
		} finally {
			discard(primary, h1, h2, h3, h4);
			captured.close();
		}
		helper.succeed();
	}

	/** Through a real bolt: the struck body's charge is read before the bolt lays its own, so only a charged body conducts. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theBoltReadsTheChargeTheStruckBodyAlreadyCarried(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_crossbow.get()));
		Vindicator charged = body(helper, 2, 3, 0), c1 = body(helper, 5, 3, 0), c2 = body(helper, 8, 3, 0);
		Vindicator c3 = body(helper, 11, 3, 0), c4 = body(helper, 14, 3, 0);
		Vindicator plain = body(helper, 2, 11, 0), p1 = body(helper, 5, 11, 0), p2 = body(helper, 8, 11, 0);
		Vindicator p3 = body(helper, 11, 11, 0), p4 = body(helper, 14, 11, 0);
		TestBolt first = new TestBolt(helper.getLevel(), player, player.getMainHandItem());
		TestBolt second = new TestBolt(helper.getLevel(), player, player.getMainHandItem());
		try {
			disrupt(player, charged, 1);
			disrupt(player, c4, 1);
			disrupt(player, p4, 1);
			fire(helper, first, charged);
			fire(helper, second, plain);
			helper.assertTrue(lost(c4) > 0.0F && !SchoolStates.has(c4, SchoolState.DISRUPTED),
					"the charged body's bolt did not run its bought hop along the Disrupted body");
			helper.assertTrue(!SchoolStates.has(charged, SchoolState.DISRUPTED), "the charged body's Disrupted was not spent");
			helper.assertTrue(lost(p4) == 0.0F && SchoolStates.has(p4, SchoolState.DISRUPTED),
					"the bolt's own fresh level on a plain body bought a hop");
		} finally {
			discard(charged, c1, c2, c3, c4, plain, p1, p2, p3, p4, first, second);
			captured.close();
		}
		helper.succeed();
	}

	private static void fire(GameTestHelper helper, TestBolt bolt, LivingEntity target) {
		bolt.setPos(target.position().add(-1, .8, 0));
		bolt.setDeltaMovement(2, 0, 0);
		bolt.setBaseDamage(8);
		SchoolDamage.captureProjectile(bolt);
		helper.getLevel().addFreshEntity(bolt);
		bolt.impact(target);
	}

	private static final class TestBolt extends BloodBoltEntity {
		TestBolt(Level level, LivingEntity owner, ItemStack weapon) {
			super(level, owner, weapon);
		}

		@Override
		public byte getPierceLevel() {
			return 2;
		}

		void impact(LivingEntity target) {
			onHitEntity(new EntityHitResult(target));
		}
	}

	// ── The Spear ──

	/**
	 * The lunge's touched bodies: a lit one is taken out of the list (the lunge does not stop on it), struck once for the
	 * lunge and the light and has its light spent; a plain one stays for vanilla's stop; the second tick passes the lit
	 * body again without striking it twice.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theLungePassesThroughLitBodiesAndSpendsTheLight(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ItemStack spear = new ItemStack(ItemInit.living_spear.get());
		ServerPlayer player = caster(captured, spear);
		Vindicator lit = body(helper, 6, 7, 0), plain = body(helper, 8, 7, 0);
		try {
			SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, LivingSpearLuxRules.ILLUMINATION_TICKS);
			helper.assertTrue(SchoolStates.has(lit, SchoolState.ILLUMINATED), "the lit body was not lit");
			float mult = TemperAffinityRules.damageMultiplier(player, lit, EnumBloodTemper.LUX, null);
			LivingSpearLunge.begin(player);
			player.startAutoSpinAttack(20, 8.0F, spear);
			List<Entity> left = LivingSpearLunge.passThrough(player, List.of(lit, plain));
			helper.assertTrue(left.size() == 1 && left.get(0) == plain, "the lunge stops on " + left);
			helper.assertTrue(lost(lit) >= LivingSpearLuxRules.LUNGE_LIGHT_STRIKE * mult - EPS,
					"the passed body took " + lost(lit) + ", less than the light's strike");
			helper.assertTrue(!SchoolStates.has(lit, SchoolState.ILLUMINATED), "the lunge did not spend the light");
			helper.assertTrue(lost(plain) == 0.0F, "the lunge's pass struck a plain body");
			float once = lost(lit);
			lit.invulnerableTime = 0;
			List<Entity> again = LivingSpearLunge.passThrough(player, List.of(lit));
			helper.assertTrue(again.isEmpty() && lost(lit) == once, "the lunge struck the passed body twice");
		} finally {
			discard(lit, plain);
			LivingSpearLunge.logout(player);
			captured.close();
		}
		helper.succeed();
	}

	/**
	 * A player's lunge is moved by their client between server ticks, so the server's own box never touched the body it
	 * flew past: the server sweeps the path from where the lunge stood last tick and strikes the lit body on it, even
	 * with vanilla's touched list empty; a plain body on the path is left to vanilla.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theServerStrikesALitBodyOnThePathTheClientMovedTheLungeAlong(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ItemStack spear = new ItemStack(ItemInit.living_spear.get());
		ServerPlayer player = caster(captured, spear);
		Vec3 from = MovesetFixtures.feet(helper, 6, 3);
		player.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
		Vindicator lit = body(helper, 6, 5, 0), plain = body(helper, 7.5, 5.5, 0);
		try {
			SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, LivingSpearLuxRules.ILLUMINATION_TICKS);
			LivingSpearLunge.begin(player);
			player.startAutoSpinAttack(20, 8.0F, spear);
			// The client's movement lands: three blocks on, past the lit body, in one step.
			Vec3 to = MovesetFixtures.feet(helper, 6, 6.5);
			player.moveTo(to.x, to.y, to.z, 0.0F, 0.0F);
			List<Entity> left = LivingSpearLunge.passThrough(player, List.of());
			helper.assertTrue(left.isEmpty(), "the sweep added bodies to vanilla's list: " + left);
			helper.assertTrue(lost(lit) > 0.0F && !SchoolStates.has(lit, SchoolState.ILLUMINATED),
					"the server did not strike the lit body the lunge flew past");
			helper.assertTrue(lost(plain) == 0.0F, "the sweep struck a plain body");
		} finally {
			discard(lit, plain);
			LivingSpearLunge.logout(player);
			captured.close();
		}
		helper.succeed();
	}

	/** Without the light, or without the Spear in hand, the lunge's touched bodies are vanilla's as they were. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aPlainLungeStopsOnTheFirstBodyAsBefore(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ItemStack spear = new ItemStack(ItemInit.living_spear.get());
		ServerPlayer player = caster(captured, spear);
		Vindicator plain = body(helper, 6, 7, 0), lit = body(helper, 8, 7, 0);
		try {
			LivingSpearLunge.begin(player);
			player.startAutoSpinAttack(20, 8.0F, spear);
			List<Entity> touched = List.of(plain);
			helper.assertTrue(LivingSpearLunge.passThrough(player, touched).equals(touched) && lost(plain) == 0.0F,
					"a plain body did not stop the lunge as before");
			SchoolStates.apply(player, lit, SchoolState.ILLUMINATED, LivingSpearLuxRules.ILLUMINATION_TICKS);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.living_blade.get()));
			List<Entity> byBlade = List.of(lit);
			helper.assertTrue(LivingSpearLunge.passThrough(player, byBlade).equals(byBlade) && lost(lit) == 0.0F
					&& SchoolStates.has(lit, SchoolState.ILLUMINATED), "a spin without the Spear passed a lit body");
		} finally {
			discard(plain, lit);
			LivingSpearLunge.logout(player);
			captured.close();
		}
		helper.succeed();
	}

	// ── The Sickle ──

	/** The hook catches a Necrotic body: its banked Necrosis (with this catch's share) is spent and heals the caster. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theHookDrainsANecroticBodyIntoTheCaster(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_sickle.get()));
		Vindicator necrotic = body(helper, 6, 7, 0);
		try {
			SchoolStates.apply(player, necrotic, SchoolState.NECROSIS, 200);
			helper.assertTrue(SchoolStates.has(necrotic, SchoolState.NECROSIS), "the body was not made Necrotic");
			SchoolStates.data(necrotic).get(SchoolState.NECROSIS).stored = 4.0F;
			player.setHealth(6.0F);
			catchWithHook(helper, player, necrotic);
			float healed = player.getHealth() - 6.0F;
			helper.assertTrue(healed >= 4.0F - EPS && healed <= LivingSickleCombatRules.DRAIN_HEAL_CAP + EPS,
					"the drain healed " + healed + ", not the banked Necrosis");
			helper.assertTrue(!SchoolStates.has(necrotic, SchoolState.NECROSIS), "the drain did not spend the Necrosis");
			helper.assertTrue(lost(necrotic) > 0.0F, "the hook's catch itself did not land");
		} finally {
			discard(necrotic);
			captured.close();
		}
		helper.succeed();
	}

	/** A body the hook catches fresh is not drained: the caster heals nothing and the catch is the plain hook's. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aFreshCatchDrainsNothing(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_sickle.get()));
		Vindicator fresh = body(helper, 6, 7, 0);
		try {
			player.setHealth(6.0F);
			catchWithHook(helper, player, fresh);
			helper.assertTrue(player.getHealth() == 6.0F, "a catch on a fresh body healed the caster");
			helper.assertTrue(lost(fresh) > 0.0F, "the plain hook's catch did not land");
		} finally {
			discard(fresh);
			captured.close();
		}
		helper.succeed();
	}

	/** The hook's catch as {@code LivingSickleHookEntity.onHitEntity} lands it. */
	private static void catchWithHook(GameTestHelper helper, ServerPlayer player, LivingEntity body) {
		LivingSickleHookEntity hook = new LivingSickleHookEntity(helper.getLevel(), player);
		try {
			body.hurt(SchoolDamage.projectileSource(TemperWeaponHelper.createWeaponDamageSource(body, player), hook, player),
					LivingSickleCombatRules.hookDamage(4.0F));
		} finally {
			hook.discard();
		}
	}

	// ── The Claws ──

	/**
	 * Two Obscured bodies raked at full strength from the same place: the one with its back to the raker takes a critical
	 * (half again the one facing it) and has its Obscured spent; the one facing it keeps its Obscured.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aRakeFromBehindOnAnObscuredBodyIsACriticalThatSpendsIt(GameTestHelper helper) throws Exception {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_baghnakh.get()));
		Vec3 stand = MovesetFixtures.feet(helper, 10, 11);
		player.moveTo(stand.x, stand.y, stand.z, 180.0F, 0.0F);
		// Facing the raker (south, toward +z) and turned away from it (north).
		Vindicator facing = body(helper, 10, 9, 0.0F), turned = body(helper, 12, 9, 180.0F);
		try {
			SchoolStates.apply(player, facing, SchoolState.OBSCURED, 200);
			SchoolStates.apply(player, turned, SchoolState.OBSCURED, 200);
			helper.assertTrue(SchoolStates.has(facing, SchoolState.OBSCURED) && SchoolStates.has(turned, SchoolState.OBSCURED),
					"the bodies were not Obscured");
			fullStrength(player);
			player.attack(facing);
			fullStrength(player);
			player.attack(turned);
			helper.assertTrue(lost(facing) > 0.0F, "the rake on the facing body did not land");
			float ratio = lost(turned) / lost(facing);
			helper.assertTrue(Math.abs(ratio - LivingClawsRules.CRITICAL_MULTIPLIER) < 0.02F,
					"the rake from behind landed " + ratio + " times the rake from the front, not a critical");
			helper.assertTrue(!SchoolStates.has(turned, SchoolState.OBSCURED), "the critical did not spend the Obscured");
			helper.assertTrue(SchoolStates.has(facing, SchoolState.OBSCURED), "a rake from the front spent the Obscured");
		} finally {
			discard(facing, turned);
			captured.close();
		}
		helper.succeed();
	}

	/** From behind but without Obscured, the rake is no critical: the finisher asks for both. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aRakeFromBehindOnAPlainBodyIsNoCritical(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(captured, new ItemStack(ItemInit.living_baghnakh.get()));
		Vec3 stand = MovesetFixtures.feet(helper, 10, 11);
		player.moveTo(stand.x, stand.y, stand.z, 180.0F, 0.0F);
		Vindicator turned = body(helper, 10, 9, 180.0F);
		try {
			CriticalHitEvent event = NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, turned, 1.0F, false));
			helper.assertTrue(!event.isCriticalHit() && event.getDamageMultiplier() == 1.0F,
					"a rake on a plain body from behind was made critical");
			SchoolStates.apply(player, turned, SchoolState.OBSCURED, 200);
			CriticalHitEvent obscured = NeoForge.EVENT_BUS.post(new CriticalHitEvent(player, turned, 1.0F, false));
			helper.assertTrue(obscured.isCriticalHit() && obscured.getDamageMultiplier() == LivingClawsRules.CRITICAL_MULTIPLIER,
					"a rake on an Obscured body from behind was not made critical");
		} finally {
			discard(turned);
			captured.close();
		}
		helper.succeed();
	}

	private static void fullStrength(ServerPlayer player) throws ReflectiveOperationException {
		Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
		ticker.setAccessible(true);
		ticker.setInt(player, 1000);
	}
}
