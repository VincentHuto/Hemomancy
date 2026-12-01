package com.vincenthuto.hemomancy.gametest;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.aim;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.clear;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.cradle;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.feet;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.holdStaff;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.learn;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.prepare;

import java.util.UUID;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingFlailHeadProjectileEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailDeployment;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Living Flail on weapon arts (stage 2, 2026-11-30), with a real player who flicks it out of the Staff: the overhand
 * smash strikes down its line and knocks back, sparing a body beside the line that the whirling sweep then takes; with
 * the head thrown a press starts nothing until the head is back; and the hold-and-throw use is still the flail's own.
 * The thrown head's shatter is {@code FormFinisherGameTests.theFlailsThrownHeadShattersASetBody}, unchanged.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingFlailArtGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final float HEALTH = 300.0F;

	private LivingFlailArtGameTests() {
	}

	/** Active blood, Congeatio at the Cradle, the Flail grafted, the Staff in hand and G pressed: the Flail out. */
	private static ItemStack flail(GameTestHelper helper, ServerPlayer player) {
		prepare(player, BLOOD, null);
		learn(player, LivingStaffWeaponFormRules.CONJURE_FLAIL);
		cradle(player, EnumBloodTemper.CONGEATIO, "");
		holdStaff(player);
		helper.assertTrue(FormFlick.press(player), "G did not flick out the Flail");
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(held.getItem() instanceof LivingFlailItem && Moveset.formOut(player), "G flicked out " + held);
		return held;
	}

	/** A still, armourless body at {@code x}, {@code z} that takes knockback in full. */
	private static Vindicator body(GameTestHelper helper, double x, double z) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		Vec3 at = feet(helper, x, z);
		body.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
		body.setHealth(HEALTH);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static boolean hurt(Vindicator body) {
		return body.getHealth() < HEALTH;
	}

	/** The player at the room's middle, facing north down the lane (toward lower z). */
	private static void faceNorth(GameTestHelper helper, ServerPlayer player) {
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 2.5D).add(0.0D, 1.0D, 0.0D));
		player.setOnGround(true);
	}

	/**
	 * The smash strikes down its line and knocks the body there away (its knockback on top of the hit's own), and spares
	 * a body a block and a half beside the line; the queued second link, the whirling sweep, takes that body.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void theSmashHitsInLineAndKnocksBackThenTheSweepTakesTheSide(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flail(helper, player);
		faceNorth(helper, player);
		helper.assertTrue(!TwoHandLock.locked(player), "the one-handed Flail took both hands");
		Vindicator inLine = body(helper, 10.5D, 5.0D);
		Vindicator beside = body(helper, 12.0D, 5.0D);
		Vec3[] knocked = {null};
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(LivingFlailArtRules.OVERHAND_SMASH.id().equals(WeaponArtService.playing(player)),
							"a press did not start the overhand smash: " + WeaponArtService.playing(player));
					WeaponArtService.press(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(hurt(inLine), "the smash has not landed on the body in its line"))
				.thenExecute(() -> {
					knocked[0] = inLine.getDeltaMovement();
					helper.assertTrue(!hurt(beside), "the smash reached the body beside its line");
				})
				.thenWaitUntil(() -> helper.assertTrue(
						LivingFlailArtRules.WHIRLING_SWEEP.id().equals(WeaponArtService.playing(player)),
						"the queued whirling sweep has not begun"))
				.thenExecute(() -> {
					helper.assertTrue(!hurt(beside), "the smash reached the body beside its line");
					// The hit's own knock alone is 0.4 a tick; the smash's 0.8 on top of it (half the first, less the
					// second) throws the body about a block a tick down the line, away from the wielder.
					helper.assertTrue(knocked[0].z <= -0.45D && Math.abs(knocked[0].x) < 0.2D,
							"the smash did not knock the body back down its line: " + knocked[0]);
				})
				.thenWaitUntil(() -> helper.assertTrue(hurt(beside), "the whirling sweep did not take the body beside"))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the sweep is still playing"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** With the head thrown, a press starts nothing and strikes nothing; once the head is back, a press smashes again. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aPressWithTheHeadThrownStartsNothing(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack flail = flail(helper, player);
		faceNorth(helper, player);
		Vindicator front = body(helper, 10.5D, 5.0D);
		UUID head = new UUID(0L, 0x5EEDL);
		LivingFlailDeployment.markDeployed(flail, head);
		helper.assertTrue(((LivingFlailItem) flail.getItem()).moveset(flail).lights().isEmpty(),
				"the thrown flail still offers a light move");
		WeaponArtService.press(player);
		helper.assertTrue(!WeaponArtService.busy(player) && WeaponArtService.playing(player) == null,
				"a press with the head thrown started " + WeaponArtService.playing(player));
		helper.startSequence()
				.thenIdle(25)
				.thenExecute(() -> {
					helper.assertTrue(!hurt(front), "the handle struck with the head thrown");
					helper.assertTrue(!WeaponArtService.busy(player), "a move began with the head thrown");
					LivingFlailDeployment.clear(flail, head);
					WeaponArtService.press(player);
					helper.assertTrue(LivingFlailArtRules.OVERHAND_SMASH.id().equals(WeaponArtService.playing(player)),
							"the head came back and a press did not smash");
				})
				.thenWaitUntil(() -> helper.assertTrue(hurt(front), "the smash after the head came back did not land"))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the smash is still playing"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Use is still the flail's own: it charges the throw (no weapon-art move), and its release throws the head. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theHoldStillThrowsTheHead(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack flail = flail(helper, player);
			faceNorth(helper, player);
			flail.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem() == flail, "use did not begin the throw's charge");
			helper.assertTrue(!WeaponArtService.busy(player), "use with the flail started a weapon-art move");
			int used = LivingFlailRules.MINIMUM_RELEASE_TICKS + 10;
			flail.releaseUsing(player.level(), player, flail.getUseDuration(player) - used);
			helper.assertTrue(LivingFlailDeployment.isDeployed(flail), "the release did not throw the head");
			Entity thrown = helper.getLevel().getEntity(LivingFlailDeployment.deploymentId(flail).orElseThrow());
			helper.assertTrue(thrown instanceof LivingFlailHeadProjectileEntity, "no thrown head in the level: " + thrown);
			helper.assertTrue(!WeaponArtService.busy(player), "the throw started a weapon-art move");
			thrown.discard();
			player.stopUsingItem();
		}
		helper.succeed();
	}
}
