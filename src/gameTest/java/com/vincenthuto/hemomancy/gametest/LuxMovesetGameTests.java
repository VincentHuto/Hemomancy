package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationGrantHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.DamageStages;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationChannelManager;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareBeamSculpting;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintLight;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxFocus;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxFocusRules;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneGuard;
import com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideMove;
import com.vincenthuto.hemomancy.common.manipulation.lux.WhiteVerdictManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import net.minecraft.commands.arguments.EntityAnchorArgument;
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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3: Lux. The glint (Hematic Flare's quick needle of light that banks once off a wall), the
 * Specular Pane (the guard that returns what is thrown and glares a striker), the Wake glide (the movement key's hold
 * as a drift that lights what it passes over), the Reveal (the Flare's R cast) and the White Verdict loosed by
 * releasing a searchlight held to full heat on its focus. Each wakes only when its memory is known, pays through its
 * owner, and lets go when the blood runs short. The caster is a captured player who is never ticked, so a test drives
 * the movement key's tick ({@code MoveService.tick}), the held slot ({@code useTick}, {@code heavy}) and the click
 * ({@code MovesetDispatcher.light}) itself; projectiles and creatures are real and tick in the level.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class LuxMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final double HP = 300.0D;
	private static final float EPS = 1.0E-3F;
	private static final double BLOOD = 4_000.0D;

	private LuxMovesetGameTests() {
	}

	// ── Fixtures ──

	/** A still husk with plenty of health, never knocked about by a blow's own knockback. */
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
	}

	/** {@code family} active (equipped and selected), each of {@code known} learned, the Staff in the weapon grip. */
	private static void lux(ServerPlayer player, String family, String... known) {
		prepare(player, BLOOD, family, family);
		for (String id : known) learn(player, id);
		holdStaff(player);
	}

	private static float lost(LivingEntity body) {
		return (float) (body.getMaxHealth() - body.getHealth());
	}

	private static boolean lit(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.ILLUMINATED);
	}

	/** Ticks of Illuminated {@code body} has left. */
	private static long litFor(GameTestHelper helper, LivingEntity body) {
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(SchoolState.ILLUMINATED);
		return entry == null ? 0L : entry.expires - helper.getLevel().getGameTime();
	}

	private static float luxTemper(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodTemper(player).get(EnumBloodTemper.LUX);
	}

	private static double price(ServerPlayer player, String owner, double base) {
		return base * ManipulationCostLedger.collect(player, ManipulationInit.getByName(owner), 1.0D, null).totalMultiplier();
	}

	private static boolean close(double paid, double price) {
		return paid > 0.0D && Math.abs(paid - price) <= price * 0.01D + 1.0E-6D;
	}

	private static LivingDamageEvent.Pre hit(ServerPlayer player, DamageSource source, float amount) {
		return new LivingDamageEvent.Pre(player, new DamageContainer(source, amount));
	}

	/** A Living weapon form in the main hand, as the Staff's reshaping leaves it. */
	private static void holdForm(ServerPlayer player, ItemStack form, String formName) {
		CompoundTag tag = new CompoundTag();
		tag.putString(LivingStaffWeaponFormHelper.FORM_KEY, formName);
		form.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, form);
	}

	/** An arrow shot by {@code owner}, at {@code at} flying along {@code motion}, in the level. */
	private static Arrow arrow(GameTestHelper helper, LivingEntity owner, Vec3 at, Vec3 motion) {
		Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
		arrow.setOwner(owner);
		arrow.setPos(at.x, at.y, at.z);
		arrow.setDeltaMovement(motion);
		helper.getLevel().addFreshEntity(arrow);
		return arrow;
	}

	/** In the air above {@code feet}, falling, looking level along {@code yaw}. */
	private static void aloft(ServerPlayer player, Vec3 feet, float yaw) {
		face(player, feet, yaw, 0.0F);
		player.setOnGround(false);
		player.setDeltaMovement(0.0D, -0.3D, 0.0D);
	}

	// ── The glint ──

	/** Nothing active: the click is the plain whip's; the Flare active: the glint strikes a husk 10 out; the spear out: no glint. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void glintAnswersOnlyUnderTheFlare(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, null, "hematic_flare");
			Moveset.baseOwner(MovesetSlot.LIGHT)
					.ifPresent(base -> learn(player, base.getName()));
			holdStaff(player);
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk far = husk(helper, stand.add(0.0D, 0.0D, 10.0D));
			try {
				helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof FlareGlintLight).isEmpty(),
						"the glint answered with nothing active");
				MovesetFixtures.moveset(player, "hematic_flare");
				helper.assertTrue(Moveset.light(player).filter(strike -> strike instanceof FlareGlintLight).isPresent(),
						"the glint is not the light with the Flare active");
				helper.assertTrue(MovesetDispatcher.light(player), "the glint was refused");
				helper.assertTrue(lit(far), "the glint did not light the husk ten out");
				helper.assertTrue(landed(player, far, "hematic_flare", lost(far), FlareGlintRules.UNLIT_DAMAGE),
						"the glint struck the husk ten out for " + lost(far) + ", not 1.5 x Mastery");
				holdForm(player, new ItemStack(ItemInit.living_spear.get()), LivingStaffWeaponFormRules.CONJURE_SPEAR);
				helper.assertTrue(Moveset.light(player).isEmpty(), "the spear out did not leave its clicks its own");
			} finally {
				far.discard();
			}
		}
		helper.succeed();
	}

	/** A tap on an unlit husk lights it for 60 ticks and pays 5 mL through the Flare, burning no Temper. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void glintLaysIlluminatedAndPaysTheFlare(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 stand = feet(helper, 10.5D, 1.5D);
			face(player, stand, 0.0F, 0.0F);
			Husk husk = husk(helper, stand.add(0.0D, 0.0D, 6.0D));
			try {
				float temper = luxTemper(player);
				helper.assertTrue(MovesetDispatcher.light(player), "the glint was refused");
				helper.assertTrue(lit(husk), "the glint did not light the husk");
				long left = litFor(helper, husk);
				helper.assertTrue(left == FlareGlintRules.ILLUMINATED_TICKS, "a direct glint laid " + left + " ticks of Illuminated, not 60");
				helper.assertTrue(landed(player, husk, "hematic_flare", lost(husk), FlareGlintRules.UNLIT_DAMAGE),
						"a glint on an unlit husk struck " + lost(husk) + ", not 1.5 x Mastery");
				helper.assertTrue(FlareGlintLight.cooling(player) == FlareGlintRules.COOLDOWN_TICKS,
						"the glint's pace is " + FlareGlintLight.cooling(player) + " ticks, not 12");
				helper.assertTrue(close(BLOOD - blood(player), price(player, "hematic_flare", 5.0D)),
						"the glint was not 5 mL through the Flare: " + (BLOOD - blood(player)));
				helper.assertTrue(Math.abs(luxTemper(player) - temper) < EPS, "the glint burned Temper");
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** A husk behind a wall's corner, out of the line of sight: a tap at the wall at 45 degrees banks onto it and lights it 120. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void glintBanksAroundACorner(GameTestHelper helper) {
		clear(helper);
		// The mirror: a wall along x = 6. The screen: a wall across z = 5, from x 0 to 3, between the caster and the husk,
		// short of the banked leg's path. The needle meets the mirror inside a block's face (z 4.7), never on the seam
		// between two blocks, where the face it reports turns on the last bit of the coordinates.
		for (int y = 1; y <= 4; y++) {
			for (int z = 0; z <= 12; z++) helper.getLevel().setBlock(at(helper, 6, y, z), Blocks.STONE.defaultBlockState(), 2);
			for (int x = 0; x <= 3; x++) helper.getLevel().setBlock(at(helper, x, y, 5), Blocks.STONE.defaultBlockState(), 2);
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 stand = feet(helper, 3.5D, 2.2D);
			face(player, stand, -45.0F, 0.0F);
			Husk hidden = husk(helper, feet(helper, 3.4D, 7.3D));
			try {
				helper.assertTrue(!player.hasLineOfSight(hidden), "the husk round the corner was in plain sight");
				helper.assertTrue(MovesetDispatcher.light(player), "the glint was refused");
				helper.assertTrue(lost(hidden) > 0.0F && lit(hidden), "the banked glint did not reach the husk round the corner");
				helper.assertTrue(litFor(helper, hidden) == FlareGlintRules.BANKED_ILLUMINATED_TICKS,
						"a banked glint laid " + litFor(helper, hidden) + " ticks, not 120");
				helper.assertTrue(landed(player, hidden, "hematic_flare", lost(hidden), FlareGlintRules.UNLIT_DAMAGE),
						"the banked glint struck " + lost(hidden) + ", not 1.5 x Mastery");
			} finally {
				hidden.discard();
			}
		}
		helper.succeed();
	}

	/** The second tap on a lit husk makes it the focus at 0.12 heat. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void glintOnALitBodyHeatsTheFocus(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare");
		Vec3 stand = feet(helper, 10.5D, 1.5D);
		face(player, stand, 0.0F, 0.0F);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 6.0D));
		float[] first = new float[1];
		long[] litLeft = new long[1];
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(MovesetDispatcher.light(player), "the first glint was refused");
					helper.assertTrue(LuxFocus.heat(player) == 0.0D, "a glint on an unlit husk heated the focus");
					first[0] = lost(husk);
				})
				.thenExecuteAfter(13, () -> {
					litLeft[0] = litFor(helper, husk);
					helper.assertTrue(MovesetDispatcher.light(player), "the second glint was refused");
					helper.assertTrue(landed(player, husk, "hematic_flare", lost(husk) - first[0], FlareGlintRules.LIT_DAMAGE),
							"a glint on a lit husk struck " + (lost(husk) - first[0]) + ", not 2.0 x Mastery");
					helper.assertTrue(litFor(helper, husk) == litLeft[0], "a glint on a lit husk laid Illuminated again: "
							+ litLeft[0] + " then " + litFor(helper, husk));
					helper.assertTrue(LuxFocus.isFocus(player, husk), "the lit husk did not become the focus");
					helper.assertTrue(Math.abs(LuxFocus.heat(player) - LuxFocusRules.GLINT_FEED) < 1.0E-6D,
							"the focus did not warm by 0.12: " + LuxFocus.heat(player));
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** No body on either leg: the needle pays 2 mL and lights nothing; a tap that cannot be paid charges nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void glintMissPaysLittle(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare");
		face(player, feet(helper, 10.5D, 1.5D), 0.0F, 0.0F);
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(MovesetDispatcher.light(player), "the missed glint handed the click on");
					helper.assertTrue(close(BLOOD - blood(player), price(player, "hematic_flare", 2.0D)),
							"a miss did not pay 2 mL: " + (BLOOD - blood(player)));
					double after = blood(player);
					helper.assertTrue(MovesetDispatcher.light(player), "a glint inside its cooldown handed the click to the whip");
					helper.assertTrue(blood(player) == after, "a glint inside its cooldown was paid");
				})
				.thenExecuteAfter(13, () -> {
					HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(1.0D);
					helper.assertTrue(MovesetDispatcher.light(player), "a dry glint handed the click on");
					helper.assertTrue(blood(player) == 1.0D, "a dry glint was charged");
					helper.assertTrue(FlareGlintLight.cooling(player) == 0, "a dry glint started its cooldown");
					captured.close();
				})
				.thenSucceed();
	}

	/** Three husks in a line, one invisible: the Reveal lights all three for 180, wounds none, and strips the invisibility. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flareRevealLightsTheLineAndStripsInvisibility(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 stand = feet(helper, 10.5D, 1.0D);
			face(player, stand, 0.0F, 0.0F);
			Husk near = husk(helper, stand.add(0.0D, 0.0D, 3.0D));
			Husk hidden = husk(helper, stand.add(0.0D, 0.0D, 6.0D));
			Husk far = husk(helper, stand.add(0.0D, 0.0D, 9.0D));
			hidden.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0));
			try {
				BloodManipulation flare = ManipulationInit.hematic_flare.get();
				double price = castCost(player, "hematic_flare", 0.0F);
				double before = blood(player);
				helper.assertTrue(flare.tryPerformAction(player, helper.getLevel(), player.getMainHandItem(), player.blockPosition(), 0.0F),
						"the Reveal was refused with three husks on its line");
				for (Husk husk : new Husk[] {near, hidden, far}) {
					helper.assertTrue(lit(husk), "the Reveal did not light a husk on its line");
					helper.assertTrue(litFor(helper, husk) == 180L, "the Reveal laid " + litFor(helper, husk) + " ticks, not 180");
					helper.assertTrue(lost(husk) == 0.0F, "the Reveal wounded");
				}
				helper.assertTrue(!hidden.hasEffect(MobEffects.INVISIBILITY), "the Reveal left the husk invisible");
				helper.assertTrue(close(before - blood(player), price), "the Reveal cost " + (before - blood(player)) + ", not its 125 mL (" + price + ")");
				helper.assertTrue(flare.getCooldownTicks() == 30 && coolingFromNow(player, flare), "the Reveal did not start its 30 ticks");
				// Nothing on the line: refused before it is paid.
				try (CapturedPlayer other = CapturedPlayer.create(helper)) {
					lux(other.player, "hematic_flare");
					face(other.player, feet(helper, 3.5D, 1.0D), 90.0F, 0.0F);
					double otherBefore = blood(other.player);
					helper.assertTrue(!flare.tryPerformAction(other.player, helper.getLevel(), other.player.getMainHandItem(),
							other.player.blockPosition(), 0.0F), "a Reveal with nothing on its line was cast");
					helper.assertTrue(blood(other.player) == otherBefore && !flare.isOnCooldown(other.player), "a refused Reveal was paid");
				}
			} finally {
				near.discard();
				hidden.discard();
				far.discard();
			}
		}
		helper.succeed();
	}

	// ── The Specular Pane ──

	/** A lit skeleton's arrow at the raised pane goes back into the skeleton; the caster is unhurt; the pane pays the return. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void paneReturnsAnArrowToALitShooter(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare", "specular_pane");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		Skeleton archer = still(helper, EntityType.SKELETON, stand.add(0.0D, 0.0D, 7.0D));
		SchoolStates.apply(player, archer, SchoolState.ILLUMINATED, 400);
		float health = player.getHealth();
		double[] raised = new double[2];
		Arrow[] shot = new Arrow[1];
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(SpecularPaneGuard.raised(player), "the sneaking hold did not raise the pane: " + sessionOf(player));
					raised[0] = blood(player);
					raised[1] = pulseCost(player, "specular_pane", SpecularPaneRules.RETURN_ML, SpecularPaneRules.RETURN_CADENCE);
					shot[0] = arrow(helper, archer, stand.add(0.0D, 1.4D, 3.0D), new Vec3(0.0D, 0.0D, -1.5D));
					useTick(player);
				})
				.thenExecuteFor(4, () -> useTick(player))
				.thenExecute(() -> {
					helper.assertTrue(SpecularPaneGuard.returnedBy(player, shot[0]), "the pane did not return the arrow");
					helper.assertTrue(paidExactly(raised[0] - blood(player), raised[1]),
							"the return cost " + (raised[0] - blood(player)) + ", not one 5 mL pulse of the pane (" + raised[1] + ")");
				})
				.thenWaitUntil(() -> helper.assertTrue(archer.getHealth() < archer.getMaxHealth(), "the arrow did not go back into the skeleton"))
				.thenExecute(() -> {
					helper.assertTrue(player.getHealth() == health, "the caster was hurt");
					release(player);
					player.setShiftKeyDown(false);
					archer.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** An arrow at crossbow speed, 3.15 a tick, loosed five blocks out is returned before it lands. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneCatchesACrossbowArrowFromFiveBlocks(GameTestHelper helper) {
		paneCatches(helper, 5.0D);
	}

	/** The same arrow loosed a block and a half out is still returned. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneCatchesAnArrowFromPointBlank(GameTestHelper helper) {
		paneCatches(helper, 1.5D);
	}

	private static void paneCatches(GameTestHelper helper, double out) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare", "specular_pane");
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand, 0.0F, 0.0F);
		// Off the arrow's line, so the arrow sent straight back does not land in its shooter before it is read.
		Zombie archer = still(helper, EntityType.ZOMBIE, stand.add(3.0D, 0.0D, 9.0D));
		float health = player.getHealth();
		Arrow[] shot = new Arrow[1];
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					shot[0] = arrow(helper, archer, stand.add(0.0D, 1.4D, out), new Vec3(0.0D, 0.0D, -3.15D));
					useTick(player);
				})
				.thenExecuteFor(3, () -> useTick(player))
				.thenExecute(() -> {
					helper.assertTrue(SpecularPaneGuard.returnedBy(player, shot[0]), "the arrow " + out + " out was not returned");
					helper.assertTrue(shot[0].getDeltaMovement().z > 0.0D, "the returned arrow still flies at the caster");
					// Returned by a fresh pane at half as fast again, less a few ticks of the arrow's own drag.
					helper.assertTrue(shot[0].getDeltaMovement().length() >= 3.15D * SpecularPaneRules.FRESH_SPEED * 0.9D,
							"the fresh pane did not send the arrow back at 1.5 x: " + shot[0].getDeltaMovement().length());
					helper.assertTrue(shot[0].getOwner() == player, "the returned arrow is not the caster's");
					helper.assertTrue(player.getHealth() == health, "the caster was hurt");
					release(player);
					player.setShiftKeyDown(false);
					shot[0].discard();
					archer.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** The pane held at 45 degrees: an unlit shooter's arrow leaves on the mirrored heading, not back along its path. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneBanksAnArrowFromAnUnlitShooter(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare", "specular_pane");
		Vec3 stand = feet(helper, 6.5D, 2.5D);
		face(player, stand, -45.0F, 0.0F);
		Zombie archer = still(helper, EntityType.ZOMBIE, stand.add(0.78D, 0.0D, 9.0D));
		Arrow[] shot = new Arrow[1];
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					shot[0] = arrow(helper, archer, stand.add(0.78D, 1.4D, 4.0D), new Vec3(0.0D, 0.0D, -2.0D));
					useTick(player);
				})
				.thenExecuteFor(3, () -> useTick(player))
				.thenExecute(() -> {
					helper.assertTrue(SpecularPaneGuard.returnedBy(player, shot[0]), "the angled pane did not return the arrow");
					Vec3 motion = shot[0].getDeltaMovement();
					helper.assertTrue(motion.x > 1.0D && Math.abs(motion.z) < 0.5D,
							"the arrow did not leave on the mirrored heading: " + motion);
					release(player);
					player.setShiftKeyDown(false);
					shot[0].discard();
					archer.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** A zombie's blow lands at the plain block's share, paid by the guard's own source; the zombie is glared and taken as the focus. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneMeetsMeleeAndGlaresTheStriker(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "specular_pane");
			Vec3 stand = feet(helper, 10.5D, 3.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie striker = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
			try {
				raiseGuard(player);
				useTick(player);
				helper.assertTrue(SpecularPaneGuard.raised(player) && !GuardService.hasSession(player),
						"the pane is not what raised: " + sessionOf(player));
				double before = blood(player);
				LivingDamageEvent.Pre blow = hit(player, player.damageSources().mobAttack(striker), 10.0F);
				DamageStages.defenders(blow);
				float share = (float) (10.0D * MovesetTuning.get().guardBlockShare());
				helper.assertTrue(Math.abs(blow.getNewDamage() - (10.0F - share)) < EPS, "the pane did not meet the blow as the plain block: "
						+ blow.getNewDamage());
				helper.assertTrue(close(before - blood(player), share * MovesetTuning.get().guardMlPerPoint()),
						"the met blow was not paid at the plain block's price: " + (before - blood(player)));
				helper.assertTrue(striker.hasEffect(MobEffects.BLINDNESS) && lit(striker), "the striker was not glared and lit");
				helper.assertTrue(effectTicks(striker, MobEffects.BLINDNESS) == SpecularPaneRules.GLARE_BLIND_TICKS,
						"the glare blinds for " + effectTicks(striker, MobEffects.BLINDNESS) + " ticks, not 30");
				helper.assertTrue(litFor(helper, striker) == SpecularPaneRules.GLARE_ILLUMINATED,
						"the glare lit the striker " + litFor(helper, striker) + " ticks, not 120");
				helper.assertTrue(Math.abs(striker.getDeltaMovement().z - SpecularPaneRules.GLARE_KNOCKBACK) < 0.1D,
						"the striker was not pushed back 0.4: " + striker.getDeltaMovement());
				helper.assertTrue(lost(striker) == 0.0F, "the glare wounded");
				helper.assertTrue(LuxFocus.isFocus(player, striker)
								&& Math.abs(LuxFocus.heat(player) - LuxFocusRules.MELEE_TAKE) < 1.0E-6D,
						"the striker did not take the focus at 0.35: " + LuxFocus.heat(player));
				release(player);
			} finally {
				player.setShiftKeyDown(false);
				striker.discard();
			}
		}
		helper.succeed();
	}

	/** No blood: the pane drops on its next upkeep and cannot be raised again for 10 ticks, then can. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void paneDropsWhenDry(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare", "specular_pane");
		face(player, feet(helper, 10.5D, 3.5D), 0.0F, 0.0F);
		helper.startSequence()
				.thenExecute(() -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(SpecularPaneGuard.raised(player), "the pane did not raise");
					HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
				})
				.thenExecuteAfter(11, () -> {
					useTick(player);
					helper.assertTrue(!SpecularPaneGuard.raised(player) && !player.isUsingItem(), "a dry pane was not dropped");
					HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(BLOOD);
				})
				.thenExecuteAfter(3, () -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(!SpecularPaneGuard.raised(player), "the pane rose inside its dry lockout");
				})
				.thenExecuteAfter(10, () -> {
					raiseGuard(player);
					useTick(player);
					helper.assertTrue(SpecularPaneGuard.raised(player), "the pane did not rise once the lockout ran out");
					release(player);
					player.setShiftKeyDown(false);
					captured.close();
				})
				.thenSucceed();
	}

	/** A tagged projectile (a wind charge) at the pane is not returned: it flies on at the caster. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneLetsUnreflectablesThrough(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "specular_pane");
			Vec3 stand = feet(helper, 10.5D, 2.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie owner = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 9.0D));
			Projectile charge = EntityType.WIND_CHARGE.create(helper.getLevel());
			try {
				raiseGuard(player);
				useTick(player);
				charge.setOwner(owner);
				charge.setPos(stand.x, stand.y + 1.4D, stand.z + 1.5D);
				charge.setDeltaMovement(0.0D, 0.0D, -2.0D);
				helper.getLevel().addFreshEntity(charge);
				double before = blood(player);
				useTick(player);
				helper.assertTrue(!SpecularPaneGuard.returnedBy(player, charge), "the pane returned a wind charge");
				helper.assertTrue(charge.getDeltaMovement().z < 0.0D, "the wind charge was turned");
				helper.assertTrue(before - blood(player) < price(player, "specular_pane", 5.0D), "a pass was paid as a return");
				release(player);
			} finally {
				player.setShiftKeyDown(false);
				charge.discard();
				owner.discard();
			}
		}
		helper.succeed();
	}

	/** Specular Pane unknown under a Lux family: the sneaking hold is the plain block, which halves the blow. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void paneUnknownFallsToThePlainBlock(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 stand = feet(helper, 10.5D, 3.5D);
			face(player, stand, 0.0F, 0.0F);
			Zombie striker = still(helper, EntityType.ZOMBIE, stand.add(0.0D, 0.0D, 2.0D));
			try {
				raiseGuard(player);
				useTick(player);
				helper.assertTrue(GuardService.hasSession(player) && !SpecularPaneGuard.raised(player), "the plain block did not answer");
				LivingDamageEvent.Pre blow = hit(player, player.damageSources().mobAttack(striker), 10.0F);
				DamageStages.defenders(blow);
				helper.assertTrue(Math.abs(blow.getNewDamage() - 5.0F) < EPS, "the plain block did not halve: " + blow.getNewDamage());
				release(player);
			} finally {
				player.setShiftKeyDown(false);
				striker.discard();
			}
		}
		helper.succeed();
	}

	/** The Living Spear out: the sneaking use raises the pane, a long guard released does not lunge, and the movement hold glides. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void spearTakesThePaneAndTheGlide(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, LivingStaffWeaponFormRules.CONJURE_SPEAR, LivingStaffWeaponFormRules.CONJURE_SPEAR);
			learn(player, "specular_pane");
			learn(player, "radiant_wake");
			holdForm(player, new ItemStack(ItemInit.living_spear.get()), LivingStaffWeaponFormRules.CONJURE_SPEAR);
			face(player, feet(helper, 10.5D, 4.5D), 0.0F, 0.0F);
			try {
				player.setShiftKeyDown(true);
				player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
				useTick(player);
				helper.assertTrue(SpecularPaneGuard.raised(player), "the spear's sneaking use did not raise the pane: " + sessionOf(player));
				for (int tick = 0; tick < 20; tick++) useTick(player);
				Vec3 before = player.getDeltaMovement();
				player.releaseUsingItem();
				SculptingSessions.end(player, true);
				helper.assertTrue(!player.isAutoSpinAttack() && player.getDeltaMovement().equals(before), "a released guard lunged");
				player.setShiftKeyDown(false);
				aloft(player, feet(helper, 10.5D, 4.5D).add(0.0D, 4.0D, 0.0D), 0.0F);
				MoveService.latch(player);
				helper.assertTrue(WakeGlideMove.gliding(player), "the spear's movement hold did not glide");
				MoveService.release(player);
			} finally {
				player.setShiftKeyDown(false);
			}
		}
		helper.succeed();
	}

	// ── The Wake glide ──

	/** Radiant Wake unknown, the hold is not a glide; known, it takes the hold in the air, clamps the fall and pays 5 mL a pulse. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeGlideTakesTheHoldInTheAir(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 high = feet(helper, 10.5D, 4.5D).add(0.0D, 5.0D, 0.0D);
			aloft(player, high, 0.0F);
			MoveService.latch(player);
			helper.assertTrue(!MoveService.schoolHolding(player), "an unknown Wake took the hold");
			MoveService.release(player);
			learn(player, "radiant_wake");
			aloft(player, high, 0.0F);
			double before = blood(player);
			MoveService.latch(player);
			helper.assertTrue(MoveService.schoolHolding(player) && WakeGlideMove.gliding(player), "the Wake did not take the hold in the air");
			for (int tick = 0; tick < 10; tick++) {
				MoveService.tick(player);
				helper.assertTrue(player.getDeltaMovement().y >= -0.08D - 1.0E-6D, "the glide fell faster than its clamp: "
						+ player.getDeltaMovement().y);
				helper.assertTrue(player.fallDistance == 0.0F, "the glide gathered fall distance");
			}
			helper.assertTrue(close(before - blood(player), 2.0D * price(player, "radiant_wake", 5.0D)),
					"the latch and the tenth tick did not each pay 5 mL through the Wake: " + (before - blood(player)));
			MoveService.release(player);
			helper.assertTrue(!WakeGlideMove.gliding(player), "the release left the glide running");
		}
		helper.succeed();
	}

	/** Flush to a wall the hold clings; gliding into a wall with the key held hands it to the cling. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeLeavesTheClingToPlainBlood(GameTestHelper helper) {
		clear(helper);
		for (int y = 1; y <= 8; y++) for (int z = 2; z <= 12; z++) {
			helper.getLevel().setBlock(at(helper, 6, y, z), Blocks.STONE.defaultBlockState(), 2);
			helper.getLevel().setBlock(at(helper, 7, y, z), Blocks.STONE.defaultBlockState(), 2);
		}
		Vec3 base = Vec3.atLowerCornerOf(at(helper, 0, 1, 0));
		Vec3 flush = base.add(6.0D - 0.3D - 0.01D, 3.0D, 7.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "radiant_wake", "venous_cling");
			player.setPos(flush.x, flush.y, flush.z);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, base.add(6.0D, 4.3D, 7.5D));
			player.setOldPosAndRot();
			player.setOnGround(false);
			MoveService.latch(player);
			helper.assertTrue(!MoveService.schoolHolding(player), "the glide took the key from the cling");
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the cling did not root at the wall: " + captured.said());
		}
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "radiant_wake", "venous_cling");
			aloft(player, base.add(2.5D, 3.0D, 7.5D), -90.0F);
			MoveService.latch(player);
			helper.assertTrue(WakeGlideMove.gliding(player), "the glide did not start in the open");
			player.setPos(flush.x, flush.y, flush.z);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, base.add(6.0D, 4.3D, 7.5D));
			player.setOldPosAndRot();
			MoveService.tick(player);
			helper.assertTrue(!WakeGlideMove.gliding(player), "the glide did not yield at the wall");
			helper.assertTrue(HemoCapabilityAccess.getCling(player).isClinging(), "the yielded key did not cling: " + captured.said());
		}
		helper.succeed();
	}

	/** Husks under the glide are lit for 60 ticks by its pulse and take no harm. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeGlideLightsWhatItPassesOver(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "radiant_wake");
			Vec3 ground = feet(helper, 10.5D, 6.5D);
			Husk under = husk(helper, ground);
			Husk beside = husk(helper, ground.add(3.0D, 0.0D, 0.0D));
			Husk wide = husk(helper, ground.add(0.0D, 0.0D, -6.0D));
			try {
				aloft(player, ground.add(0.0D, 4.0D, 0.0D), 0.0F);
				MoveService.latch(player);
				helper.assertTrue(WakeGlideMove.gliding(player), "the glide did not start");
				helper.assertTrue(lit(under) && lit(beside), "the glide's pulse did not light the husks under it");
				helper.assertTrue(litFor(helper, under) == 60L && litFor(helper, beside) == 60L,
						"the pulse laid " + litFor(helper, under) + " ticks, not 60");
				helper.assertTrue(!lit(wide), "the glide lit a husk six out");
				helper.assertTrue(lost(under) == 0.0F && lost(beside) == 0.0F, "the glide's light wounded");
				MoveService.release(player);
			} finally {
				under.discard();
				beside.discard();
				wide.discard();
			}
		}
		helper.succeed();
	}

	/** A pulse that cannot be paid ends the glide, the client is told, and the fall counts from there. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeGlideEndsDry(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", "radiant_wake");
			aloft(player, feet(helper, 10.5D, 4.5D).add(0.0D, 5.0D, 0.0D), 0.0F);
			MoveService.latch(player);
			helper.assertTrue(WakeGlideMove.gliding(player), "the glide did not start");
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(0.0D);
			for (int tick = 0; tick < 10; tick++) MoveService.tick(player);
			helper.assertTrue(!WakeGlideMove.gliding(player) && !MoveService.schoolHolding(player), "a dry pulse left the glide running");
			helper.assertTrue(!captured.sent(MovePressDeclinedPacket.class).isEmpty(), "the client was not told the glide ended");
			player.fallDistance = 6.0F;
			MoveService.tick(player);
			helper.assertTrue(player.fallDistance == 6.0F, "the ended glide still kept the fall from counting");
		}
		helper.succeed();
	}

	/** The Wake's R channel started mid-glide ends the glide, and the hold declines while the channel runs. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void wakeChannelAndGlideNeverStack(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "radiant_wake", "radiant_wake");
			holdStaff(player);
			BloodManipulation wake = ManipulationInit.radiant_wake.get();
			aloft(player, feet(helper, 10.5D, 4.5D).add(0.0D, 5.0D, 0.0D), 0.0F);
			MoveService.latch(player);
			helper.assertTrue(WakeGlideMove.gliding(player), "the glide did not start");
			try {
				ManipulationChannelManager.start(player, wake);
				helper.assertTrue(ManipulationChannelManager.isChanneling(player.getUUID()), "the Wake's channel did not start: " + captured.said());
				helper.assertTrue(!WakeGlideMove.gliding(player) && !MoveService.schoolHolding(player), "the channel and the glide stacked");
				double before = blood(player);
				MoveService.latch(player);
				helper.assertTrue(!MoveService.schoolHolding(player), "the hold glided while the channel ran");
				helper.assertTrue(blood(player) == before, "the declined hold was paid");
			} finally {
				ManipulationChannelManager.stop(player, true);
				MoveService.release(player);
			}
		}
		helper.succeed();
	}

	// ── The Flare family's release ──

	/** Verdict known at Flare level 4: a full-heat hold on a husk, let go, looses the Verdict through the Verdict. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void fullHeatReleaseLoosesTheVerdict(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare", WhiteVerdictManip.ID);
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
			try {
				aim(player, stand, husk.getBoundingBox().getCenter());
				for (int i = 0; i < 55; i++) heavy(player);
				helper.assertTrue(LuxFocus.isFocus(player, husk) && LuxFocusRules.full(LuxFocus.heat(player)),
						"fifty-five beam ticks on the husk did not bring the focus to full: " + LuxFocus.heat(player));
				helper.assertTrue(FlareBeamSculpting.ticksOnFocus(player) >= 10, "the beam did not stay on the focus");
				helper.assertTrue(lit(husk) && lost(husk) == 0.0F, "the beam wounded or did not light");
				double before = blood(player);
				SculptingSessions.end(player, true);
				float mastery = (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
				float judged = (WhiteVerdictManip.BASE_DAMAGE + WhiteVerdictManip.CHARGE_DAMAGE) * mastery * 1.5F;
				helper.assertTrue(landed(player, husk, WhiteVerdictManip.ID, lost(husk),
								(WhiteVerdictManip.BASE_DAMAGE + WhiteVerdictManip.CHARGE_DAMAGE) * 1.5D),
						"the release judged the husk for " + lost(husk) + ", not 12 x Mastery x 1.5 (" + judged + " before affinity)");
				helper.assertTrue(!lit(husk), "the Verdict did not consume Illuminated");
				helper.assertTrue(close(before - blood(player), price(player, WhiteVerdictManip.ID, 735.0D)),
						"the Verdict was not paid 735 mL through itself: " + (before - blood(player)));
				helper.assertTrue(ManipulationInit.white_verdict.get().getCooldownTicks() == 100
						&& coolingFromNow(player, ManipulationInit.white_verdict.get()), "the Verdict's 100-tick cooldown did not start");
				helper.assertTrue(LuxFocus.heat(player) == 0.0D, "the Verdict kept the heat");
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	/** Heat 1.0 from a held beam, then a three-tick hold let go: the beam only closes, and no Verdict is paid. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void quickReleaseAtFullHeatOnlyCloses(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		lux(player, "hematic_flare");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
		double[] before = new double[1];
		helper.startSequence()
				.thenExecute(() -> {
					aim(player, stand, husk.getBoundingBox().getCenter());
					for (int i = 0; i < 55; i++) heavy(player);
					SculptingSessions.end(player, true);
					helper.assertTrue(LuxFocusRules.full(LuxFocus.heat(player)), "the held beam did not reach full heat");
					learn(player, WhiteVerdictManip.ID);
				})
				.thenExecuteAfter(11, () -> {
					before[0] = blood(player);
					for (int i = 0; i < 3; i++) heavy(player);
					SculptingSessions.end(player, true);
					helper.assertTrue(lost(husk) == 0.0F, "a quick release loosed the Verdict");
					helper.assertTrue(before[0] - blood(player) < price(player, WhiteVerdictManip.ID, 735.0D) * 0.5D,
							"a quick release paid the Verdict: " + (before[0] - blood(player)));
					helper.assertTrue(!ManipulationInit.white_verdict.get().isOnCooldown(player), "a quick release started the Verdict's cooldown");
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Verdict unknown: the release only ends the beam, and the heat stays for a flash. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void releaseWithoutTheVerdictKeepsTheHeat(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			lux(player, "hematic_flare");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			Husk husk = husk(helper, feet(helper, 10.5D, 6.5D));
			try {
				aim(player, stand, husk.getBoundingBox().getCenter());
				for (int i = 0; i < 55; i++) heavy(player);
				SculptingSessions.end(player, true);
				helper.assertTrue(lost(husk) == 0.0F, "the release without the Verdict wounded");
				helper.assertTrue(LuxFocusRules.full(LuxFocus.heat(player)) && LuxFocus.isFocus(player, husk),
						"the release lost the heat: " + LuxFocus.heat(player));
			} finally {
				husk.discard();
			}
		}
		helper.succeed();
	}

	// ── The Loom's Degrees ──

	/** The glint's memory is learnable at Degree 0; the pane's and the glide's at Degree 3, and not at 2. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void luxSchoolSlotsWakeAtTheirDegree(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			HemoCapabilityAccess.getBloodVolume(player).setActive(true);
			var degree = HemoCapabilityAccess.getInitiatoryDegree(player);
			degree.setDegreeNumber(0);
			helper.assertTrue(KnownManipulationGrantHelper.checkMemoryGrant(player, ManipulationInit.hematic_flare.get()).success(),
					"Hematic Flare was refused at Degree 0");
			degree.setDegreeNumber(2);
			for (BloodManipulation late : new BloodManipulation[] {ManipulationInit.specular_pane.get(), ManipulationInit.radiant_wake.get()}) {
				helper.assertTrue(KnownManipulationGrantHelper.checkMemoryGrant(player, late).status()
						== KnownManipulationGrantHelper.MemoryGrantStatus.RANK_TOO_LOW, late.getName() + " was learnable at Degree 2");
			}
			degree.setDegreeNumber(3);
			for (BloodManipulation late : new BloodManipulation[] {ManipulationInit.specular_pane.get(), ManipulationInit.radiant_wake.get()}) {
				helper.assertTrue(KnownManipulationGrantHelper.checkMemoryGrant(player, late).success(), late.getName() + " was refused at Degree 3");
			}
		}
		helper.succeed();
	}
}
