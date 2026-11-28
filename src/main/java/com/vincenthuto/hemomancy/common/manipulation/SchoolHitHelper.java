package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowLedger;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisChargeRules;
import com.vincenthuto.hemomancy.common.item.harbinger.memories.LivingWeaponGraftRecipeUnlockEvents;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisLightningEffects;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Discharge;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.ConductionManager;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.UUID;

public final class SchoolHitHelper {
	private static final String GRAVE_DEBT_OWNER_KEY = "hemomancy:grave_debt_owner";
	private static final String GRAVE_DEBT_BURST_USED_KEY = "hemomancy:grave_debt_burst_used";
	private static final String GRAVE_DEBT_PAID_KEY = "hemomancy:grave_debt_paid";
	public static final String GRAVE_DEBT_REFUND_SOURCE = "grave_debt_refund";
	public static final String GRAVE_DEBT_REFUND_LABEL = "blood_source.hemomancy.grave_debt_refund";

	private SchoolHitHelper() {
	}

	/** Lays {@code levels} of Disrupted, Ductilis's charge, on {@code target} for {@code caster} (null for none). */
	public static boolean charge(@Nullable LivingEntity caster, LivingEntity target, int levels) {
		return SchoolStates.apply(caster, target, SchoolState.DISRUPTED, DuctilisChargeRules.DURATION_TICKS, levels);
	}

	/** Whether a hit carries Ductilis and so may arc its target's charge (the arc is Ductilis's own, 2026-11-27). */
	public static boolean arcsFrom(@Nullable SchoolHitContext hit) {
		return hit != null && hit.kind() == SchoolHitContext.Kind.DIRECT
				&& (hit.primary() == EnumBloodTemper.DUCTILIS || hit.secondary() == EnumBloodTemper.DUCTILIS);
	}

	public static boolean tryTriggerConductiveArc(LivingEntity attacker, LivingEntity markedTarget,
			EnumBloodTemper primary, @Nullable EnumBloodTemper secondary, float sourceDamage) {
        Discharge discharge = Discharge.current();
        if (discharge == null) discharge = new Discharge();
        if (attacker instanceof Player player && player.level() instanceof ServerLevel)
            ConductionManager.claimHit(player,markedTarget,discharge);
        else discharge.claim(markedTarget.getUUID(),markedTarget.level().getGameTime());
        return tryTriggerConductiveArc(attacker,markedTarget,primary,secondary,sourceDamage,discharge);
    }

    /**
     * The conductive arc (the owner's ruling of 2026-11-27): a Ductilis hit on a charged body (any level of Disrupted,
     * or Ferric's Lodestone) jumps to up to {@link DuctilisChargeRules#ARC_TARGETS} other bodies within
     * {@link DuctilisChargeRules#ARC_RADIUS}, one more from a full conductor, for reaction damage, laying a level of
     * Disrupted on each. An arc hit is a reaction and never arcs again; one body arcs no sooner than its pacing allows.
     */
    public static boolean tryTriggerConductiveArc(LivingEntity attacker, LivingEntity markedTarget,
            EnumBloodTemper primary, @Nullable EnumBloodTemper secondary, float sourceDamage, Discharge discharge) {
		if (primary != EnumBloodTemper.DUCTILIS && secondary != EnumBloodTemper.DUCTILIS) return false;
        var schoolHit = SchoolDamage.current();
        if (schoolHit != null && (schoolHit.kind() == SchoolHitContext.Kind.REACTION
                || SchoolStates.data(markedTarget).hasPaid(schoolHit.rootAttack()))) return false;
		return arc(attacker, markedTarget, discharge, reactionDamage(attacker, DuctilisChargeRules.ARC_DAMAGE));
	}

	/** The Conductive Mark's own arc from the body it just charged: the same jump, for its stronger damage. */
	public static boolean markArc(LivingEntity attacker, LivingEntity charged) {
		Discharge discharge = Discharge.current();
		if (discharge == null) discharge = new Discharge();
		discharge.claim(charged.getUUID(), charged.level().getGameTime());
		return arc(attacker, charged, discharge, DuctilisChargeRules.MARK_ARC_DAMAGE);
	}

	/** A full Phantasmal set's arc bites harder (SS-6). */
	private static float reactionDamage(LivingEntity attacker, float plain) {
		return com.vincenthuto.hemomancy.common.damage.SchoolReactions.reacts(attacker)
				? Math.max(plain, com.vincenthuto.hemomancy.common.damage.SchoolReactionRules.WEARER_ARC_DAMAGE) : plain;
	}

	private static boolean arc(LivingEntity attacker, LivingEntity from, Discharge discharge, float damage) {
		if (!discharge.allowsReactiveArcs() || !(from.level() instanceof ServerLevel level)
				|| !(SchoolStates.charged(from) || SchoolStates.has(from, SchoolState.LODESTONE))) {
			return false;
		}
		long now = level.getGameTime();
		SchoolCombatState data = SchoolStates.data(from);
		if (!DuctilisChargeRules.arcReady(now, data.lastArc)) return false;

		int reach = DuctilisChargeRules.arcTargets(SchoolStates.levels(from, SchoolState.DISRUPTED),
				SchoolStates.cap(attacker, SchoolState.DISRUPTED));
		Vec3 center = from.position().add(0.0D, from.getBbHeight() * 0.5D, 0.0D);
		var targets = level.getEntitiesOfClass(LivingEntity.class,
						new AABB(from.blockPosition()).inflate(DuctilisChargeRules.ARC_RADIUS),
						target -> target != from && target != attacker && target.isAlive()
								&& ManipulationCombatHelper.canHarmFor(attacker, target)
								&& ConductionManager.canClaimHit(attacker, target, discharge)
								&& target.position().distanceTo(center) <= DuctilisChargeRules.ARC_RADIUS
								&& ConductionManager.visible(level, from.getEyePosition(), target.getEyePosition(), attacker))
				.stream()
				.sorted(Comparator.comparingDouble((LivingEntity target) -> target.distanceToSqr(from))
						.thenComparing(LivingEntity::getUUID))
				.limit(reach)
				.toList();
		int arcs = 0;
		LivingEntity previous = from;
		for (LivingEntity target : targets) {
			if (!ConductionManager.claimHit(attacker, target, discharge)) continue;
			// Drawn as one charge travelling body to body, nearest first; each body is still reached from the struck one.
			DuctilisLightningEffects.conductiveArc(previous, target, arcs++);
			previous = target;
			var source = SchoolDamage.reaction(attacker, "conductive_arc", EnumBloodTemper.DUCTILIS);
			target.hurt(source, damage);
			if (target.isAlive() && source instanceof com.vincenthuto.hemomancy.common.damage.SchoolDamageSource school)
				SchoolStates.apply(school.context(), attacker, target, SchoolState.DISRUPTED,
						DuctilisChargeRules.DURATION_TICKS, DuctilisChargeRules.ARC_LEVELS);
		}

		if (arcs > 0) {
			data.lastArc = now;
			level.playSound(null, from.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.45F, 1.85F);
			LivingWeaponGraftRecipeUnlockEvents.onConductiveArcTriggered(attacker);
		}
		return arcs > 0;
	}

	/** {@code paid} is the blood the caster paid for this mark; a share of it comes back on the caster's kill. */
	public static void markGraveDebt(LivingEntity target, Player caster, int durationTicks, double paid) {
		markGraveDebt(target, caster.getUUID(), durationTicks, paid);
		LivingWeaponGraftRecipeUnlockEvents.onAxeAlignedManipulation(caster);
	}

	public static void markGraveDebt(LivingEntity target, @Nullable UUID ownerId, int durationTicks, double paid) {
		target.addEffect(new MobEffectInstance(EffectInit.grave_debt, durationTicks, 0, false, true, true));
		CompoundTag data = target.getPersistentData();
		if (ownerId != null) {
			data.putUUID(GRAVE_DEBT_OWNER_KEY, ownerId);
		} else {
			data.remove(GRAVE_DEBT_OWNER_KEY);
		}
		data.putBoolean(GRAVE_DEBT_BURST_USED_KEY, false);
		data.putDouble(GRAVE_DEBT_PAID_KEY, Math.max(0.0D, paid));
	}

	public static boolean tryTriggerGraveDebtBurst(LivingEntity target, float previousHealth) {
        return tryTriggerGraveDebtBurst(target, previousHealth, null);
    }

    public static boolean tryTriggerGraveDebtBurst(LivingEntity target, float previousHealth,
            @Nullable com.vincenthuto.hemomancy.common.damage.SchoolHitContext hit) {
		if (target.level().isClientSide() || !target.hasEffect(EffectInit.grave_debt)) {
			return false;
		}
		CompoundTag data = target.getPersistentData();
		if (data.getBoolean(GRAVE_DEBT_BURST_USED_KEY)
				|| !ManipulationStatusRules.crossedGraveDebtThreshold(previousHealth, target.getHealth(),
				target.getMaxHealth())) {
			return false;
		}
		data.putBoolean(GRAVE_DEBT_BURST_USED_KEY, true);
        if (hit != null) {
            var states = com.vincenthuto.hemomancy.common.damage.SchoolStates.data(target);
            if (states.hasPaid(hit.rootAttack())) return false;
            states.recordPayoff(hit.rootAttack(), target.level().getGameTime());
        }

		Player owner = graveDebtOwner(target, data);
		Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.45D, 0.0D);
		float burst = ManipulationStatusRules.GRAVE_DEBT_BURST_DAMAGE * (owner == null ? 1.0F
				: (float) com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper.getCrimsonMasteryMultiplier(owner));
		target.level().getEntitiesOfClass(LivingEntity.class,
						new AABB(target.blockPosition()).inflate(ManipulationStatusRules.GRAVE_DEBT_RADIUS),
						victim -> victim != target && victim.isAlive()
								&& (owner == null ? !data.hasUUID(GRAVE_DEBT_OWNER_KEY) : ManipulationCombatHelper.canHarm(owner, victim))
								&& victim.position().distanceTo(center) <= ManipulationStatusRules.GRAVE_DEBT_RADIUS)
				.forEach(victim -> victim.hurt(com.vincenthuto.hemomancy.common.damage.SchoolDamage.reaction(owner == null ? target : owner, "grave_debt", EnumBloodTemper.MORTEM),
						burst));
		sendGraveBurst(target, center);
		return true;
	}

	public static void tryRefundGraveDebt(LivingEntity target) {
		if (target.level().isClientSide() || !target.hasEffect(EffectInit.grave_debt)) {
			return;
		}
		CompoundTag data = target.getPersistentData();
		Player owner = graveDebtOwner(target, data);
		if (!(owner instanceof ServerPlayer serverPlayer)) {
			return;
		}
		double refund = ManipulationStatusRules.graveDebtRefund(data.getDouble(GRAVE_DEBT_PAID_KEY),
				target.getKillCredit() == serverPlayer);
		if (refund <= 0.0D) {
			return;
		}
		var volume = HemoCapabilityAccess.getBloodVolume(serverPlayer);
		if (BloodFlowLedger.applyDirectIncome(serverPlayer, volume, GRAVE_DEBT_REFUND_SOURCE, GRAVE_DEBT_REFUND_LABEL,
				BloodFlowContribution.Category.CAST, refund, 1) > 0.0D) {
			BloodFlowVisuals.connect(serverPlayer, target, com.vincenthuto.hemomancy.common.network.particle.BloodFlowPacket.Style.EXTRACTION);
		}
	}

	@Nullable
	private static Player graveDebtOwner(LivingEntity target, CompoundTag data) {
		if (!(target.level() instanceof ServerLevel serverLevel)) {
			return null;
		}
		if (!data.hasUUID(GRAVE_DEBT_OWNER_KEY)) {
			return null;
		}
		UUID ownerId = data.getUUID(GRAVE_DEBT_OWNER_KEY);
		return serverLevel.getServer().getPlayerList().getPlayer(ownerId);
	}

	private static void sendGraveBurst(LivingEntity target, Vec3 center) {
		if (!(target.level() instanceof ServerLevel serverLevel)) {
			return;
		}
        ManipulationVisuals.burst(serverLevel,ManipulationVisuals.Form.MORTEM_BURST,center,center,
                ManipulationStatusRules.GRAVE_DEBT_RADIUS,24);
		target.level().playSound(null, target.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS,
				0.65F, 1.45F);
	}
}
