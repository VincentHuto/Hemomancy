package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.BodyRefinementSkillRules;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.*;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Hematic Flare — Lux Humilis, the Flare family's baseline. In the weapon grip its light is the glint
 * ({@link FlareGlintLight}), its hold the searchlight ({@link FlareBeamSculpting}) and its accent the flash. Its R cast
 * is the Reveal (blood moveset, stage 3): a piercing line of light down the look that wounds nothing, Illuminates every
 * body it passes and strips their invisibility (never a boss's), so a line of hidden things stands lit for a Verdict.
 * It refuses, before paying, when no body stands in the line.
 */
public class HematicFlareManip extends BloodManipulation {
	public HematicFlareManip(String name, double cost, double alignLevel, double xpCost,
			EnumManipulationType type, EnumManipulationRank rank, EnumBloodTemper temper,
			EnumVeinSections section) {
		super(name, cost, alignLevel, xpCost, type, rank, temper, section);
	}

	private static double range(Player player) {
		return FlareRevealRules.range(SkillPointHelper.getSanguineReachMultiplier(player),
				BodyRefinementSkillRules.perceptionRangeMultiplier(SkillPointHelper.getBrightEyedLevel(player)));
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (inLine(player).isEmpty()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.hematic_flare_manip.no_visible_target_answers_your_flare"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position) {
		if (!(world instanceof ServerLevel level)) return;
		try (var schoolCast = SchoolDamage.cast(this, player, 1)) {
			int ticks = BodyRefinementSkillRules.revealTicks(FlareRevealRules.ILLUMINATED_TICKS, SkillPointHelper.getBrightEyedLevel(player));
			for (LivingEntity body : inLine(player)) {
				if (FlareRevealRules.strips(HemoEntityPredicates.isBoss(body)) && body.hasEffect(MobEffects.INVISIBILITY)) {
					body.removeEffect(MobEffects.INVISIBILITY);
				}
				SchoolStates.apply(player, body, SchoolState.ILLUMINATED, ticks, 1);
			}
		}
		Vec3 eye = player.getEyePosition();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE, eye, lineEnd(player), FlareRevealRules.RADIUS,
				FlareRevealRules.CUE_TICKS);
		world.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.7F, 1.45F);
	}

	/** Where the line ends: the first block in the look's way, or its full reach. */
	private static Vec3 lineEnd(Player player) {
		Vec3 eye = player.getEyePosition();
		return ManipulationCombatHelper.clipToGeometry(player, eye.add(player.getLookAngle().normalize().scale(range(player))));
	}

	/** Every body the caster may harm that the line passes, nearest first. */
	private static List<LivingEntity> inLine(Player player) {
		Vec3 eye = player.getEyePosition();
		return ManipulationCombatHelper.swept(player, List.<Vec3[]>of(new Vec3[] {eye, lineEnd(player)}), FlareRevealRules.RADIUS)
				.stream().sorted(Comparator.comparingDouble(player::distanceToSqr)).toList();
	}
}
