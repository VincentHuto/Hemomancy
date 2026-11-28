package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Cryogenic Pulse — a T1 (HUMILIS) CONGEATIO quick manipulation that detonates
 * a burst of crystallised blood-ice in a 5-block radius around the caster.
 *
 * <p>Every harmable entity caught in the pulse receives:
 * <ul>
 *   <li>3 freeze damage, scaled by Crimson Mastery</li>
 *   <li>One Rime level for 3 seconds, the Congeatio school state applied by the direct hit</li>
 * </ul>
 * The caster and allies are spared. Useful for crowd control in tight situations when
 * Glacial Grasp (the aimed starter) is not appropriate.
 */
public class CryogenicPulseManip extends BloodManipulation {

	private static final double RADIUS = 5.0;
	private static final float DAMAGE = 3.0f; // 1.5 hearts
	private static final int RIME_DURATION = 60;

	public CryogenicPulseManip(String name, double cost, double alignLevel, double xpCost,
			EnumManipulationType type, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {

		if (!(world instanceof ServerLevel sLevel)) return;

		BlockPos center = player.blockPosition();
		AABB searchBox = new AABB(center).inflate(RADIUS);
		List<LivingEntity> targets = world.getEntitiesOfClass(LivingEntity.class, searchBox,
				e -> ManipulationCombatHelper.canHarm(player, e));

		for (LivingEntity target : targets) {
			if (target.distanceTo(player) <= RADIUS) {
				ManipulationVisuals.attached(target, ManipulationVisuals.Form.BONE, target.getBbWidth()*.5, 24, 1);
				float damage = (float) (DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player));
				ManipulationParticles.hurt(this, target, world.damageSources().freeze(),
						damage, RIME_DURATION, 1);
			}
		}

		world.playSound(null, center, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.0f, 0.7f);
		world.playSound(null, center, SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.8f, 0.5f);

		ManipulationVisuals.burst(sLevel, ManipulationVisuals.Form.CRYOGENIC_PULSE, player.position(), player.position(), RADIUS, 28);
	        }
    }

	/**
	 * The Glacial Grasp family's quick release (blood moveset, stage 3): the heavy let go inside the quick window bursts
	 * this nova round the caster, aimless, as its own R cast, at its own price, Temper and cooldown. Not unlocked or
	 * still cooling, it does nothing and pays nothing. Returns whether it burst.
	 */
	public boolean gesture(ServerPlayer player) {
		if (!Moveset.knows(player, this) || isOnCooldown(player)) return false;
		return tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
	}
}
