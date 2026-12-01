package com.vincenthuto.hemomancy.gametest;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.aim;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.blood;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.clear;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.cradle;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.feet;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.holdStaff;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.learn;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.prepare;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingTorchBreathRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Living Torch on weapon arts (stage 2, 2026-11-30), with a real player who flicks it out of the Staff with G: its
 * jab reaches down the look and spares a body beside it, the swung brand that answers it takes that body, and holding
 * use is still the breath, never a weapon-art move. The breath's flare finisher is {@code FormFinisherGameTests}'.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class LivingTorchArtGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	private static final float HEALTH = 300.0F;

	private LivingTorchArtGameTests() {
	}

	/** Active blood, Flammeus at the Cradle, the Torch grafted, the Staff in hand, and G pressed: the Torch out. */
	private static ItemStack flick(GameTestHelper helper, ServerPlayer player) {
		prepare(player, BLOOD, null);
		learn(player, LivingStaffWeaponFormRules.CONJURE_TORCH);
		cradle(player, EnumBloodTemper.FLAMMEUS, "");
		holdStaff(player);
		helper.assertTrue(FormFlick.press(player), "G did not flick out the Torch");
		ItemStack held = player.getMainHandItem();
		helper.assertTrue(held.is(ItemInit.living_torch.get()) && Moveset.formOut(player), "G flicked out " + held);
		return held;
	}

	/** A still, armourless body at {@code feet}, slow to kill. */
	private static Vindicator body(GameTestHelper helper, Vec3 feet) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		body.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
		body.setHealth(HEALTH);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static boolean hurt(LivingEntity body) {
		return body.getHealth() < HEALTH;
	}

	/**
	 * Facing north, a body two blocks ahead and one a block and a half to its side. The jab's line takes only the one in
	 * front; the swung brand's arc, the next link, reaches the one beside.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void theJabHitsInLineAndTheBrandSwingTakesTheBodyBeside(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		flick(helper, player);
		Vindicator ahead = body(helper, feet(helper, 10.5D, 5.5D));
		Vindicator beside = body(helper, feet(helper, 12.0D, 5.5D));
		aim(player, feet(helper, 10.5D, 7.5D), feet(helper, 10.5D, 4.5D).add(0.0D, 1.0D, 0.0D));
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(LivingTorchArtRules.JAB.id().equals(WeaponArtService.playing(player)),
							"the first press played " + WeaponArtService.playing(player) + ", not the jab");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(ahead),
						"the jab has not finished on the body in front"))
				.thenExecute(() -> {
					helper.assertTrue(!hurt(beside), "the jab's line reached the body beside it");
					WeaponArtService.press(player);
					helper.assertTrue(LivingTorchArtRules.BRAND_SWING.id().equals(WeaponArtService.playing(player)),
							"the answering press played " + WeaponArtService.playing(player) + ", not the swung brand");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && hurt(beside),
						"the swung brand has not caught the body beside"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Holding use with the Torch draws the breath and pays its price; it starts no weapon-art move. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void holdingUseStillDrawsTheBreathNotAMove(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			ItemStack torch = flick(helper, player);
			torch.use(player.level(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(player.isUsingItem() && player.getUseItem() == torch, "holding use did not draw the breath");
			helper.assertTrue(!WeaponArtService.busy(player), "holding use started weapon-art move "
					+ WeaponArtService.playing(player));
			double before = blood(player);
			torch.getItem().onUseTick(player.level(), player, torch,
					torch.getUseDuration(player) - LivingTorchBreathRules.WINDUP_TICKS);
			helper.assertTrue(player.isUsingItem(), "the breath stopped on its first paying tick");
			helper.assertTrue(Math.abs(before - blood(player) - LivingTorchBreathRules.BLOOD_COST_PER_TICK) < 1.0E-6D,
					"the breath's tick cost " + (before - blood(player)) + " mL, not its own price");
			helper.assertTrue(!WeaponArtService.busy(player), "the breath's tick started a weapon-art move");
			player.releaseUsingItem();
			helper.assertTrue(!player.isUsingItem(), "letting go did not end the breath");
		}
		helper.succeed();
	}
}
