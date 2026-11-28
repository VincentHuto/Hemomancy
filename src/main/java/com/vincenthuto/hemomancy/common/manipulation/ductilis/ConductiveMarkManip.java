package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

public class ConductiveMarkManip extends BloodManipulation {
	private static final double BASE_RANGE = 14.0D;
	private static final double TARGET_DOT = 0.86D;
	private static final int DURATION_TICKS = DuctilisChargeRules.DURATION_TICKS;

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		return findTarget(player, player.level(), BASE_RANGE * SkillPointHelper.getSanguineReachMultiplier(player)) != null
				&& super.canPerformAction(player, heldItem, ticks);
	}

	public ConductiveMarkManip(String name, double cost, double alignLevel, double xpCost,
			EnumManipulationType type, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {

		if (!(world instanceof ServerLevel)) return;
		LivingEntity target = findTarget(player, world, BASE_RANGE * SkillPointHelper.getSanguineReachMultiplier(player));
		if (target == null) {
			world.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.35F, 1.8F);
			return;
		}

		// The R cast lays two levels at once and fires the stronger arc from them (the owner's ruling of 2026-11-27).
		if (!SchoolHitHelper.charge(player, target, DuctilisChargeRules.MARK_LEVELS)) return;
		target.addEffect(new MobEffectInstance(MobEffects.GLOWING, DURATION_TICKS, 0, false, true, true));
		DuctilisLightningEffects.conductiveMark(player, target);
        ManipulationVisuals.attached(target, ManipulationVisuals.Form.MARK, .6, DURATION_TICKS, 1);
		SchoolHitHelper.markArc(player, target);
		world.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS,
				0.35F, 2.0F);
	        }
    }

	@Nullable
	private LivingEntity findTarget(Player player, Level world, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		return world.getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(range),
						target -> com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.canHarm(player, target)
								&& player.hasLineOfSight(target))
				.stream()
				.filter(target -> {
					Vec3 toTarget = target.getEyePosition().subtract(eye);
					double distance = toTarget.length();
					return distance > 0.001D && distance <= range && look.dot(toTarget.normalize()) >= TARGET_DOT;
				})
				.min((a, b) -> Double.compare(player.distanceToSqr(a), player.distanceToSqr(b)))
				.orElse(null);
	}
}
