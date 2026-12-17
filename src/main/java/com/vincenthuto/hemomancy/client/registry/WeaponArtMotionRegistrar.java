package com.vincenthuto.hemomancy.client.registry;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.LivingAxeMotions;
import com.vincenthuto.hemomancy.client.player.LivingBladeMotions;
import com.vincenthuto.hemomancy.client.player.LivingTorchMotions;
import com.vincenthuto.hemomancy.client.player.PeoplesSteepleMotions;
import com.vincenthuto.hemomancy.client.player.AbsolutionDaggerMotions;
import com.vincenthuto.hemomancy.client.player.ArmPose;
import com.vincenthuto.hemomancy.client.player.SilthmereGlaiveMotions;
import com.vincenthuto.hemomancy.client.player.UnstainedWarhammerMotions;
import com.vincenthuto.hemomancy.client.player.WeaponArtMotions;
import com.vincenthuto.hemomancy.client.render.world.WeaponTrailRenderer;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleFlame;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** Registers each weapon-art weapon's motions and swing-trail look at client setup. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WeaponArtMotionRegistrar {
	private WeaponArtMotionRegistrar() {
	}

	@SubscribeEvent
	public static void register(FMLClientSetupEvent event) {
		PeoplesSteepleMotions.register();
		LivingAxeMotions.register();
		AbsolutionDaggerMotions.register();
		SilthmereGlaiveMotions.register();
		UnstainedWarhammerMotions.register();
		com.vincenthuto.hemomancy.client.player.LivingClawsMotions.register();
		com.vincenthuto.hemomancy.client.player.LivingSickleMotions.register();
		com.vincenthuto.hemomancy.client.player.LivingSpearMotions.register();
		com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.register();
		com.vincenthuto.hemomancy.client.player.LivingFlailMotions.register();
		LivingBladeMotions.register();
		LivingTorchMotions.register();
		// Two hands, resting (the owner's notes of 2026-11-30): the sword-spear lies out across the body, tip to the left,
		// the weapon hand just short of the butt and the free hand just behind the guard; the unleashed axe takes the same
		// carry, held by the heel with the free hand behind the head. First person: out and up toward the crosshair, the
		// butt or heel running off the bottom-right where the weapon hand is.
		WeaponArtMotions.registerCarry(ItemInit.peoples_steeple.get(), new WeaponArtMotions.Carry(
				new ArmPose(PeoplesSteepleMotions.CARRY_X, -PeoplesSteepleMotions.CARRY_Y, 0, 0, 1,
						PeoplesSteepleMotions.CARRY_OFF_X, -.10F, 0),
				-.32F, .10F, -.20F, 0, -.72F, .82F));
		WeaponArtMotions.registerCarry(ItemInit.living_axe.get(), new WeaponArtMotions.Carry(
				new ArmPose(PeoplesSteepleMotions.CARRY_X, -PeoplesSteepleMotions.CARRY_Y, 0, 0, 1,
						PeoplesSteepleMotions.CARRY_OFF_X, -.10F, 0),
				-.26F, .06F, -.08F, 0, -.72F, .82F));
		// The Living Spear rests in the sword-spear's carry, held at its rear grip with the free hand on the forward grip;
		// its first-person frame is sized so the same offsets place it (LivingSpearItemRenderer).
		WeaponArtMotions.registerCarry(ItemInit.living_spear.get(), new WeaponArtMotions.Carry(
				new ArmPose(PeoplesSteepleMotions.CARRY_X, -PeoplesSteepleMotions.CARRY_Y, 0, 0, 1,
						PeoplesSteepleMotions.CARRY_OFF_X, -.10F, 0),
				-.32F, .10F, -.20F, 0, -.72F, .82F));
		// The Living Harpoon (2026-12-10) rests in a whaler's carry of its own in third person: the point raised ahead, the
		// weapon hand low on the rear whipping, the free hand forward on the shaft; in first person it takes the Spear's
		// carry across the view, point to the left (LivingHarpoonMotions).
		WeaponArtMotions.registerCarry(ItemInit.living_harpoon.get(), new WeaponArtMotions.Carry(
				new ArmPose(com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_X,
						-com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_Y, 0, 0, 1,
						com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_OFF_X,
						com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_OFF_Y, 0),
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_X,
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_Y,
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_Z,
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_YAW,
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_PITCH,
				com.vincenthuto.hemomancy.client.player.LivingHarpoonMotions.CARRY_FP_ROLL));
		// The Silthmere Glaive and the Unstained Warhammer take both hands (the owner's ruling of 2026-12-05): the glaive
		// rests in the sword-spear's carry, the warhammer in the unleashed axe's; each renderer sizes its first-person frame
		// so the same offsets place it.
		WeaponArtMotions.registerCarry(ItemInit.silthmere_glaive.get(), new WeaponArtMotions.Carry(
				new ArmPose(PeoplesSteepleMotions.CARRY_X, -PeoplesSteepleMotions.CARRY_Y, 0, 0, 1,
						PeoplesSteepleMotions.CARRY_OFF_X, -.10F, 0),
				-.32F, .10F, -.20F, 0, -.72F, .82F));
		WeaponArtMotions.registerCarry(ItemInit.unstained_warhammer.get(), new WeaponArtMotions.Carry(
				new ArmPose(PeoplesSteepleMotions.CARRY_X, -PeoplesSteepleMotions.CARRY_Y, 0, 0, 1,
						PeoplesSteepleMotions.CARRY_OFF_X, -.10F, 0),
				-.26F, .06F, -.08F, 0, -.72F, .82F));
		WeaponTrailRenderer.register(ItemInit.living_axe.get(), (stack, gameTime) -> WeaponTrailRenderer.bloodStreak());
		WeaponTrailRenderer.register(ItemInit.living_spear.get(), (stack, gameTime) -> WeaponTrailRenderer.bloodStreak());
		WeaponTrailRenderer.register(ItemInit.living_harpoon.get(), (stack, gameTime) -> WeaponTrailRenderer.bloodStreak());
		WeaponTrailRenderer.register(ItemInit.living_blade.get(), (stack, gameTime) -> WeaponTrailRenderer.bloodStreak());
		WeaponTrailRenderer.register(ItemInit.peoples_steeple.get(),
				(stack, gameTime) -> WeaponTrailRenderer.ghostflame(SteepleFlame.lit(stack, gameTime)));
	}
}
