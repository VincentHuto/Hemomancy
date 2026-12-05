package com.vincenthuto.hemomancy.gametest;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.aim;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.clear;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.feet;

import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.unstained.PaleHumorFlaskItem;
import com.vincenthuto.hemomancy.common.item.unstained.tool.AbsolutionDaggerArtRules;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SilthmereGlaiveArtRules;
import com.vincenthuto.hemomancy.common.item.unstained.tool.UnstainedWarhammerArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import net.minecraft.world.item.Items;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Unstained dagger, glaive and warhammer on weapon arts (stage 3, 2026-12-04), with a real player: the dagger's
 * thrust reaches down the look and its execution bonus lands inside the one hit; the glaive's cut is its cleave, every
 * body in the arc once, and a coating spends one charge a cut; the warhammer still mines and still strikes a body.
 */
@GameTestHolder("weapon_art_validation")
@PrefixGameTestTemplate(false)
public final class UnstainedWeaponArtGameTests {
	private static final String EMPTY = "empty";
	private static final float HEALTH = 300.0F;

	private UnstainedWeaponArtGameTests() {
	}

	private static ItemStack wield(ServerPlayer player, Item item) {
		ItemStack stack = new ItemStack(item);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return stack;
	}

	/** A still, armourless body at {@code feet}, slow to kill and unmoved by knockback. */
	private static Vindicator body(GameTestHelper helper, Vec3 feet, float health) {
		Vindicator body = EntityType.VINDICATOR.create(helper.getLevel());
		body.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		body.setNoAi(true);
		body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
		body.setHealth(health);
		body.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(body);
		return body;
	}

	private static float lost(LivingEntity body, float from) {
		return from - body.getHealth();
	}

	/** Facing north from (x, 7.5) toward (x, 4.5). */
	private static void faceNorth(GameTestHelper helper, ServerPlayer player, double x) {
		aim(player, feet(helper, x, 7.5D), feet(helper, x, 4.5D).add(0.0D, 1.0D, 0.0D));
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void theDaggerThrustsDownTheLookAndSparesTheBodyBeside(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		wield(player, ItemInit.absolution_dagger.get());
		Vindicator ahead = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator beside = body(helper, feet(helper, 12.0D, 5.5D), HEALTH);
		faceNorth(helper, player, 10.5D);
		helper.startSequence()
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(AbsolutionDaggerArtRules.THRUST.id().equals(WeaponArtService.playing(player)),
							"the press played " + WeaponArtService.playing(player) + ", not the thrust");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(ahead, HEALTH) > 0.0F,
						"the thrust has not finished on the body ahead"))
				.thenExecute(() -> helper.assertTrue(lost(beside, HEALTH) == 0.0F, "the thrust reached the body beside"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/**
	 * A body just beside the thrust's line, inside vanilla's sword sweep (a block round the target) but outside the move's
	 * shape: a weapon-art hit sweeps nothing, so it is untouched (the spec: "gets no vanilla sweep"; review 2026-12-04).
	 */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void aWeaponArtThrustSweepsNothing(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		wield(player, ItemInit.absolution_dagger.get());
		Vindicator ahead = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator close = body(helper, feet(helper, 11.4D, 5.5D), HEALTH);
		faceNorth(helper, player, 10.5D);
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				// Standing on the floor, as a player does: vanilla sweeps only for an attacker on the ground.
				.thenWaitUntil(() -> {
					player.setOnGround(true);
					helper.assertTrue(!WeaponArtService.busy(player) && lost(ahead, HEALTH) > 0.0F, "the thrust has not landed");
				})
				.thenExecute(() -> helper.assertTrue(lost(close, HEALTH) == 0.0F,
						"a body beside the line lost " + lost(close, HEALTH) + " to a vanilla sweep"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/**
	 * Two armoured bodies, one whole and one at half health, each thrust once: the wounded one loses the whole execution
	 * bonus more, inside the same hit (a second hurt would be swallowed by the first's invulnerability), and armour takes
	 * none of it. The owner's ruling of 2026-12-05: the bonus ignores armour, that is the dagger's whole point.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void theDaggersExecutionBonusLandsInsideTheHit(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		wield(player, ItemInit.absolution_dagger.get());
		float half = HEALTH / 2.0F;
		Vindicator whole = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator wounded = body(helper, feet(helper, 4.5D, 5.5D), half);
		for (Vindicator armoured : new Vindicator[]{whole, wounded}) {
			armoured.getAttribute(Attributes.ARMOR).setBaseValue(20.0D);
			armoured.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8.0D);
		}
		float[] wholeLoss = {0.0F};
		faceNorth(helper, player, 10.5D);
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(whole, HEALTH) > 0.0F,
						"the first thrust has not landed"))
				.thenExecute(() -> {
					wholeLoss[0] = lost(whole, HEALTH);
					whole.discard();
					faceNorth(helper, player, 4.5D);
					WeaponArtService.press(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(wounded, half) > 0.0F,
						"the second thrust has not landed"))
				.thenExecute(() -> {
					float bonus = lost(wounded, half) - wholeLoss[0];
					float expected = AbsolutionDaggerArtRules.executionBonus(half, HEALTH);
					helper.assertTrue(Math.abs(bonus - expected) < 0.01F,
							"the wounded body lost " + bonus + " more, not the execution bonus " + expected);
				})
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Plays the light chain from its first link, pressing each next link as the one before ends; checks each id in turn. */
	private static GameTestSequence chain(GameTestHelper helper, ServerPlayer player, WeaponMove... links) {
		GameTestSequence sequence = helper.startSequence();
		for (WeaponMove link : links) {
			sequence = sequence.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "a move still plays"))
					.thenExecute(() -> {
						WeaponArtService.press(player);
						helper.assertTrue(link.id().equals(WeaponArtService.playing(player)),
								"the press played " + WeaponArtService.playing(player) + ", not " + link.id());
					});
		}
		return sequence.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the chain has not ended"));
	}

	/**
	 * The owner's ruling of 2026-12-05: the glaive and the warhammer take both hands. The off-hand item stays in its slot
	 * (hidden and unusable while they are held, never moved); the dagger leaves the off hand free.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void theGlaiveAndWarhammerTakeBothHands(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
			for (Item item : new Item[]{ItemInit.silthmere_glaive.get(), ItemInit.unstained_warhammer.get()}) {
				wield(player, item);
				helper.assertTrue(TwoHandLock.locked(player), item + " leaves the off hand free");
				helper.assertTrue(player.getOffhandItem().is(Items.TORCH), item + " moved the off-hand torch");
			}
			wield(player, ItemInit.absolution_dagger.get());
			helper.assertFalse(TwoHandLock.locked(player), "the dagger takes both hands");
		}
		helper.succeed();
	}

	/**
	 * The glaive chains as the sword-spear does, with its broad cut kept: poke, poke, the cut, a spin. The cut takes every
	 * body in its 120 degree arc once, the same amount each, and not the body behind; the spin then takes that one too.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void theGlaiveChainsPokesItsCutAndASpin(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		wield(player, ItemInit.silthmere_glaive.get());
		Vindicator ahead = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator left = body(helper, feet(helper, 8.5D, 5.5D), HEALTH);
		Vindicator right = body(helper, feet(helper, 12.5D, 5.5D), HEALTH);
		Vindicator behind = body(helper, feet(helper, 10.5D, 9.5D), HEALTH);
		faceNorth(helper, player, 10.5D);
		float[] before = new float[3];
		chain(helper, player, SilthmereGlaiveArtRules.POKE_ONE, SilthmereGlaiveArtRules.POKE_TWO)
				.thenExecute(() -> {
					helper.assertTrue(lost(left, HEALTH) == 0.0F && lost(right, HEALTH) == 0.0F && lost(ahead, HEALTH) > 0.0F,
							"the pokes reached past the body ahead");
					before[0] = ahead.getHealth();
					before[1] = left.getHealth();
					before[2] = right.getHealth();
					WeaponArtService.press(player);
					helper.assertTrue(SilthmereGlaiveArtRules.CUT.id().equals(WeaponArtService.playing(player)),
							"the third press played " + WeaponArtService.playing(player) + ", not the cut");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the cut has not finished"))
				.thenExecute(() -> {
					float one = before[0] - ahead.getHealth();
					helper.assertTrue(one > 0.0F, "the cut missed the body ahead");
					helper.assertTrue(Math.abs(before[1] - left.getHealth() - one) < 0.01F
							&& Math.abs(before[2] - right.getHealth() - one) < 0.01F, "the arc's bodies lost unlike amounts");
					helper.assertTrue(lost(behind, HEALTH) == 0.0F, "the cut reached the body behind");
					WeaponArtService.press(player);
					helper.assertTrue(SilthmereGlaiveArtRules.SPIN.id().equals(WeaponArtService.playing(player)),
							"the fourth press played " + WeaponArtService.playing(player) + ", not the spin");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(behind, HEALTH) > 0.0F,
						"the spin has not reached the body behind"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** A coated glaive's poke through two bodies in line spends one White Humor charge, not one a body. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aCoatedGlaiveSpendsOneChargePerMove(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		coat(wield(player, ItemInit.silthmere_glaive.get()));
		Vindicator near = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator far = body(helper, feet(helper, 10.5D, 4.0D), HEALTH);
		faceNorth(helper, player, 10.5D);
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(near, HEALTH) > 0.0F
						&& lost(far, HEALTH) > 0.0F, "the poke has not gone through both bodies"))
				.thenExecute(() -> helper.assertTrue(charges(player) == 4,
						"a poke through two bodies left " + charges(player) + " charges, not 4"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/**
	 * The poke's first body cannot be hurt (invulnerable, as a blocked or shielded body is untouched): the charge is still
	 * spent once, on the first body the poke does hurt, and that body takes the hemolysis (review 2026-12-04).
	 */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aCoatedMoveSpendsItsChargeOnTheFirstBodyItHurts(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		coat(wield(player, ItemInit.silthmere_glaive.get()));
		// Spawned first and nearer, so the poke tries it first.
		Vindicator untouchable = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		untouchable.setInvulnerable(true);
		Vindicator behindIt = body(helper, feet(helper, 10.5D, 4.0D), HEALTH);
		faceNorth(helper, player, 10.5D);
		helper.startSequence()
				.thenExecute(() -> WeaponArtService.press(player))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(behindIt, HEALTH) > 0.0F,
						"the poke has not landed on the body behind"))
				.thenExecute(() -> {
					helper.assertTrue(lost(untouchable, HEALTH) == 0.0F, "the invulnerable body was hurt");
					helper.assertTrue(charges(player) == 4, "the poke left " + charges(player) + " charges, not 4");
					helper.assertTrue(behindIt.hasEffect(com.vincenthuto.hemomancy.common.init.EffectInit.hemolysis),
							"the first body the poke hurt took no hemolysis");
				})
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/**
	 * The owner's ruling of 2026-12-05: the dagger and the glaive break no block. Aimed at one they swing; only the
	 * warhammer digs.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void theDaggerAndGlaiveNeverDig(GameTestHelper helper) {
		for (Item item : new Item[]{ItemInit.absolution_dagger.get(), ItemInit.annettas_absolution_dagger.get(),
				ItemInit.silthmere_glaive.get()}) {
			ItemStack stack = new ItemStack(item);
			helper.assertTrue(stack.getItem() instanceof WeaponArtItem art && !art.digs(stack), item + " digs");
		}
		helper.succeed();
	}

	/**
	 * The warhammer is a pickaxe, and chains as the unleashed Living Axe: two wide swings, then a slam whose ring takes the
	 * body behind, which the swings never reach.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void theWarhammerSwingsTwiceThenSlamsARing(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ItemStack hammer = wield(player, ItemInit.unstained_warhammer.get());
		helper.assertTrue(hammer.getItem() instanceof WeaponArtItem art && art.digs(hammer), "the warhammer does not mine");
		Vindicator ahead = body(helper, feet(helper, 10.5D, 5.5D), HEALTH);
		Vindicator behind = body(helper, feet(helper, 10.5D, 9.0D), HEALTH);
		faceNorth(helper, player, 10.5D);
		chain(helper, player, UnstainedWarhammerArtRules.SWING, UnstainedWarhammerArtRules.REVERSE_SWING)
				.thenExecute(() -> {
					helper.assertTrue(lost(ahead, HEALTH) > 0.0F, "the swings missed the body ahead");
					helper.assertTrue(lost(behind, HEALTH) == 0.0F, "a swing reached the body behind");
					WeaponArtService.press(player);
					helper.assertTrue(UnstainedWarhammerArtRules.SLAM.id().equals(WeaponArtService.playing(player)),
							"the third press played " + WeaponArtService.playing(player) + ", not the slam");
				})
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player) && lost(behind, HEALTH) > 0.0F,
						"the slam's ring has not reached the body behind"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	private static void coat(ItemStack weapon) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(PaleHumorFlaskItem.TAG_WHITE_HUMOR_COATED, true);
		tag.putInt(PaleHumorFlaskItem.TAG_WHITE_HUMOR_CHARGES, 5);
		weapon.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	private static int charges(ServerPlayer player) {
		return player.getMainHandItem().getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()
				.getInt(PaleHumorFlaskItem.TAG_WHITE_HUMOR_CHARGES);
	}
}
