package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.phys.Vec3;

/**
 * The Living Claws: one item in the main hand, worn on both (the owner's request of 2026-11-30). The off hand is held
 * through the two-hand lock, so whatever it carried stays in its slot, hidden and refused, and the client draws a claw
 * there instead ({@link #mirroredInOffHand}). Its rakes alternate the hands on weapon arts ({@link LivingClawsArtRules}).
 */
public class LivingBaghnakhItem extends LivingToolItem implements WeaponArtItem, TakesBothHands {

	public LivingBaghnakhItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -1.8f, EnumBloodTemper.TENEBRIS, tier, builderIn);
	}

	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingClawsArtRules.MOVESET;
	}

	/** Holding attack rakes on, hand after hand, as the old auto-rake did. */
	@Override
	public boolean repeatsWhileHeld(ItemStack stack) {
		return true;
	}

	/** Always both hands: a claw on each. */
	@Override
	public boolean takesBothHands(ItemStack stack) {
		return true;
	}

	/** The off hand shows a second claw, drawn from this one; there is no second item. */
	@Override
	public boolean mirroredInOffHand(ItemStack stack) {
		return true;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		boolean hit = super.hurtEnemy(stack, target, attacker);
		if (!hit || LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, attacker)) {
			return hit;
		}
		if (attacker.level() instanceof ServerLevel serverLevel) {
			Vec3 forward = attacker.getLookAngle().normalize();
			Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.56D, 0.0D);
			ManipulationVisuals.burst(serverLevel, ManipulationVisuals.Form.UMBRA_SLASH,
					center, center.add(forward), 0.82F, 18);
		}
		return hit;
	}

}
