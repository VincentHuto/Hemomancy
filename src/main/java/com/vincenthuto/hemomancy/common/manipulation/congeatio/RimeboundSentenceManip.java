package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.damage.*;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.*;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Rimebound Sentence — Congeatio Magister, a Glacial Grasp family form. The R cast charges a sentence on an aimed body:
 * damage and Rime by charge, at full charge Rime set to three, and a body less than a boss caged in Frozen Cruor.
 *
 * <p>As the family's gesture (blood moveset, stage 3) it is the hand's full grip passed on: let go at full grip with no
 * squeeze and the held body takes the Sentence through this memory's own cast, price and cooldown, staying caged and Set
 * after the hand opens ({@link #gesture}). The cage is the caster's block edit either way.
 */
public class RimeboundSentenceManip extends BloodManipulation {
	private static final int CHARGE_TICKS = 70;
	/** Damage is BASE + CHARGE x charge fraction, before Crimson Mastery. */
	public static final float BASE_DAMAGE = 4.0F;
	public static final float CHARGE_DAMAGE = 8.0F;
	/** The gesture's damage before Crimson Mastery, and how long its Rime and cage last. */
	public static final float GESTURE_DAMAGE = 8.0F;
	public static final int GESTURE_TICKS = 120;
	/** The body the hand passes on, while its gesture's cast runs. */
	private static final ThreadLocal<LivingEntity> GESTURE = new ThreadLocal<>();

	public RimeboundSentenceManip(String name, double cost, double alignment, double xpCost, EnumManipulationType type,
			EnumManipulationRank rank, EnumBloodTemper temper, EnumVeinSections section) {
		super(name, cost, alignment, xpCost, type, rank, temper, section);
	}

	@Override public int getRequiredChargeTicks() { return CHARGE_TICKS; }

	private static LivingEntity target(Player player) {
		LivingEntity passed = GESTURE.get();
		if (passed != null) return passed;
		return ManipulationCombatHelper.aimedTarget(player, player.level(), 20, 0.75D);
	}

	/**
	 * The Glacial Grasp family's full-grip release: {@code held} takes the Sentence as this memory's own full-charge
	 * cast (its price, Temper and cooldown), the hand's hold made to last. Not unlocked, still cooling, or the body dead
	 * this tick: nothing happens and nothing is paid, and the hand simply opens. Returns whether it was passed.
	 */
	public boolean gesture(ServerPlayer player, LivingEntity held) {
		if (held == null || !held.isAlive() || !Moveset.knows(player, this) || isOnCooldown(player)) return false;
		GESTURE.set(held);
		// As the squeeze does: the hand's own hold never left a hurt's grace on the body to swallow the Sentence.
		held.invulnerableTime = 0;
		try {
			return tryPerformAction(player, player.level(), player.getMainHandItem(), held.blockPosition(), CHARGE_TICKS);
		} finally {
			GESTURE.remove();
		}
	}

	@Override
	protected boolean canPerformAction(Player player, ItemStack heldItem, float ticks) {
		if (target(player) == null) {
			player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.hemomancy.rimebound_sentence_manip.no_vessel_in_your_sights_to"), true);
			return false;
		}
		return super.canPerformAction(player, heldItem, ticks);
	}

	@Override
	public void getAction(Player player, Level world, ItemStack heldItemMainhand, BlockPos position, float heldTicks) {
        try (var schoolCast = com.vincenthuto.hemomancy.common.damage.SchoolDamage.cast(this, player, getRequiredChargeTicks() <= 0 ? 1 : heldTicks / getRequiredChargeTicks())) {

		if (!(world instanceof ServerLevel level)) return;
		LivingEntity target = target(player);
		if (target == null) return;
		boolean passed = GESTURE.get() != null;
		float charge = passed ? 1.0F : ManipulationCastingRules.chargeFraction(heldTicks, CHARGE_TICKS);
		int duration = passed ? GESTURE_TICKS : ManipulationScalingRules.scaledInt(20, 120, heldTicks, CHARGE_TICKS);
		float damage = passed ? GESTURE_DAMAGE : BASE_DAMAGE + CHARGE_DAMAGE * charge;
		if (!ManipulationCombatHelper.hurt(this, player, target, level,
				damage * (float) com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper.getCrimsonMasteryMultiplier(player), duration, charge >= 1 ? 3 : 1)) return;
        ManipulationVisuals.attached(target, ManipulationVisuals.Form.RIMEBOUND, .7, duration, 1);
		if (!HemoEntityPredicates.isBoss(target) && player instanceof ServerPlayer caster) {
			BlockPos base = target.blockPosition();
			for (BlockPos offset : List.of(base.north(), base.south(), base.east(), base.west(), base.above(2))) {
				TemporaryIceManager.placeFor(caster, offset, BlockInit.frozen_cruor.get().defaultBlockState(), duration);
			}
		}
	        }
    }
}
