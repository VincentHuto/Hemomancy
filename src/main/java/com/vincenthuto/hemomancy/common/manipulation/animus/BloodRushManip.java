package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class BloodRushManip extends BloodManipulation {
	public static final int EFFECT_DURATION_TICKS = 160;
	public static final int EFFECT_AMPLIFIER = 0;

	public BloodRushManip(String name, double cost, double alignLevel, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {

		player.addEffect(new MobEffectInstance(EffectInit.blood_rush, EFFECT_DURATION_TICKS, EFFECT_AMPLIFIER));
		Vec3 look = player.getLookAngle();
		Vec3 horizontal = new Vec3(look.x, 0, look.z).normalize().scale(1.2D);
		player.setDeltaMovement(horizontal.x, Math.max(.1D, player.getDeltaMovement().y), horizontal.z);
		player.hasImpulse = true;
        ManipulationVisuals.attached(player, ManipulationVisuals.Form.RUSH, 1, 20,
                com.vincenthuto.hemomancy.common.manipulation.PlainBlood.forCaster(player, 1));
	        }
    }

}
