package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.manipulation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Osseous Bloom (displayed as "Crystalline Bloom"; the registry ID stays {@code osseous_bloom}) — a T3 (SUMMA)
 * CONGEATIO quick manipulation, and since the blood moveset's stage 3 the school's own spender of Rime.
 *
 * <p>Every body within six blocks that carries Rime has it turned into damage and cleared: a share of its
 * <em>current</em> health by the levels spent ({@link CrystallineBloomRules}: a quarter at three, more on a full
 * Edacious caster's fourth and fifth), scaled by Crimson Mastery. Bosses (the shared {@link HemoEntityPredicates#isBoss}
 * predicate) are capped at twelve, and any other body over 100 max health at twenty. A body with no Rime is untouched,
 * and with no rimed body in reach the cast is refused before payment. Unlike the Ferric shatter (one direct hit, a flat
 * number) and the Flammeus burst (a reaction to the opposite school), the Bloom spends every level on every body at once.
 */
public class OsseousBloomManip extends BloodManipulation {
	/** How long the bloom's cue plays on each spent body. */
	public static final int VISUAL_TICKS = 24;

	public OsseousBloomManip(String name, double cost, double alignLevel, double xpCost,
			EnumManipulationType type, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	/** The most one bloom deals to {@code target}; no cap for an ordinary body. */
	public static float damageCap(LivingEntity target) {
		return CrystallineBloomRules.cap(HemoEntityPredicates.isBoss(target), target.getMaxHealth());
	}

	private static List<LivingEntity> targets(Player player, Level world) {
		double radius = CrystallineBloomRules.RADIUS;
		return world.getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(radius),
				e -> ManipulationCombatHelper.canHarm(player, e) && e.distanceTo(player) <= radius
						&& CrystallineBloomRules.target(SchoolStates.levels(e, SchoolState.RIME)));
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (targets(player, player.level()).isEmpty()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.osseous_bloom.no_rime"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, 1)) {

		if (!(world instanceof ServerLevel)) return;

		BlockPos center = player.blockPosition();
		List<LivingEntity> targets = targets(player, world);
		if (targets.isEmpty()) return;

		double mastery = SkillPointHelper.getCrimsonMasteryMultiplier(player);
		for (LivingEntity target : targets) {
			int levels = SchoolStates.levels(target, SchoolState.RIME);
			float damage = CrystallineBloomRules.damage(target.getHealth(), mastery, levels, damageCap(target));
			com.vincenthuto.hemomancy.common.damage.SchoolDamage.hurt(target, world.damageSources().freeze(), damage, 1, 1);
			// The Rime is spent, whatever the blow did.
			SchoolStates.clear(target, SchoolState.RIME);
			ManipulationVisuals.attached(target, ManipulationVisuals.Form.CRYSTALLINE_BLOOM, target.getBbWidth() * .7,
					VISUAL_TICKS, Math.max(1, levels));
		}

		world.playSound(null, center, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0f, 0.5f);
		world.playSound(null, center, SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.8f, 0.4f);
	        }
    }
}
