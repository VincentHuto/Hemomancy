package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.block.harbinger.CrimsonFireHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import com.vincenthuto.hemomancy.common.manipulation.TemperAffinityRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Sanguine Ignition — a T1 (HUMILIS) FLAMMEUS quick manipulation that ignites
 * all living entities within a 5-block radius using superheated blood expelled
 * from the caster's pores.
 *
 * <p>Enemies catch fire for 2 seconds and receive 1 heart of direct heat damage.
 * The caster is unaffected. A reliable, low-cost area denial ability that pairs
 * well with the field-smelting utility of Pyretic Forge.
 */
public class SanguineIgnitionManip extends BloodManipulation {

	private static final double RADIUS = 5.0;
	/** Seconds of fire applied to each target. */
	private static final int FIRE_SECONDS = 2;
	/** Direct damage dealt on ignition (in half-hearts). */
	private static final float IGNITION_DAMAGE = 2.0f; // 1 heart

	public SanguineIgnitionManip(String name, double cost, double alignLevel, double xpCost,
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

		int hit = 0;
		for (LivingEntity target : targets) {
			if (target.distanceTo(player) <= RADIUS) {
				float damage = (float) (IGNITION_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player));
				ManipulationParticles.hurt(this, target, world.damageSources().onFire(),
						(damage));
				// Same ignition rule as Searing: Rime, water and fire immunity all refuse the flame.
				if (target.isAlive() && SchoolStateRules.mayIgnite(SchoolStates.levels(target, SchoolState.RIME),
						target.isInWaterOrRain(), target.fireImmune() || target.hasEffect(MobEffects.FIRE_RESISTANCE)))
					target.igniteForSeconds(FIRE_SECONDS);
				hit++;
			}
		}

		world.playSound(null, center, SoundInit.MANIPULATION_SANGUINE_IGNITION_BURST.get(), SoundSource.PLAYERS, 0.9f, 1.0f);
		if (hit > 0) {
			world.playSound(null, center, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.6f, 1.1f);
		}

		ManipulationVisuals.burst(sLevel, ManipulationVisuals.Form.IGNITION, player.position(), player.position(), RADIUS, 18);

	        }
    }
}
