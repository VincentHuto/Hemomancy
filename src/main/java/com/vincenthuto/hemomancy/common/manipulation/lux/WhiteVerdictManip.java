package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.manipulation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * White Verdict — Lux Perfectus: a line of judgement down the look that cashes Illuminated (x1.5) on every body it
 * passes. Charged on R it is pinned as ever; since the blood moveset's stage 3 it is also a form of Hematic Flare at
 * level 4, loosed by letting go of a searchlight held to full heat on its focus ({@link FlareBeamSculpting}).
 */
public class WhiteVerdictManip extends BloodManipulation {
	public static final String ID = "white_verdict";
	private static final int CHARGE_TICKS = 60;
	/** Damage is {@code BASE_DAMAGE + CHARGE_DAMAGE x charge}, scaled by Crimson Mastery. */
	public static final float BASE_DAMAGE = 3.0F;
	public static final float CHARGE_DAMAGE = 9.0F;
	/** The line's reach and half-width at no charge, and what a full charge adds to each. */
	public static final double BASE_RANGE = 8.0D, CHARGE_RANGE = 16.0D, BASE_WIDTH = 0.25D, CHARGE_WIDTH = 1.25D;
	/** How long the line's cue lives. */
	public static final int CUE_TICKS = 40;

	public WhiteVerdictManip(String name, double cost, double alignment, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignment, xpCost, type, rank, temper, section);
	}

	@Override public int getRequiredChargeTicks() { return CHARGE_TICKS; }

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position, float heldTicks) {
		if (!(world instanceof ServerLevel)) return;
		float charge = ManipulationCastingRules.chargeFraction(heldTicks, CHARGE_TICKS);
		loose(player, this, charge, player.getEyePosition(), player.getLookAngle());
	}

	/**
	 * The Verdict's line from {@code origin} along {@code look} at {@code charge} (0 to 1), as {@code owner}'s hit: every
	 * hostile body the caster sees in front of the origin within the line's width takes the judgement. The R cast and
	 * the searchlight's release both loose it here; the caller has paid.
	 */
	public static void loose(Player player, BloodManipulation owner, float charge, Vec3 origin, Vec3 look) {
		if (!(player.level() instanceof ServerLevel level)) return;
		float clamped = Math.max(0.0F, Math.min(1.0F, charge));
		try (var schoolCast = SchoolDamage.cast(owner, player, clamped)) {
			float mastery = (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
			double range = BASE_RANGE + CHARGE_RANGE * clamped;
			double width = BASE_WIDTH + CHARGE_WIDTH * clamped;
			Vec3 dir = look.lengthSqr() < 1.0E-8D ? player.getLookAngle() : look.normalize();
			Vec3 end = ManipulationCombatHelper.clipToGeometry(player, origin.add(dir.scale(range)));
			LivingEntity first = null;
			for (LivingEntity target : ManipulationCombatHelper.hostileTargets(player, level, range)) {
				if (!ManipulationCombatHelper.visible(player, target) || target.getEyePosition().subtract(origin).dot(dir) <= 0) continue;
				if (ManipulationCombatHelper.distanceToSegment(target.getEyePosition(), origin, end) > width) continue;
				ManipulationCombatHelper.hurt(owner, player, target, level, (BASE_DAMAGE + CHARGE_DAMAGE * clamped) * mastery);
				if (first == null) first = target;
			}
			// One judgement heard where it first lands, however many it strikes.
			if (first != null) {
				level.playSound(null, first.blockPosition(), SoundInit.MANIPULATION_WHITE_VERDICT_STRIKE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
			}
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.WHITE_VERDICT, origin, end, width, CUE_TICKS);
		}
	}
}
