package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.unstained.EnumClarityStage;
import com.vincenthuto.hemomancy.common.capability.player.unstained.EnumPurityStage;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.effect.SilverWardEffect;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Applies Unstained stage effects and advancement rewards. */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class UnstainedMilestoneHandler {

	/** How often to refresh the passive effects (every 5 seconds). */
	private static final int EFFECT_REFRESH_INTERVAL = 100;
	/** Duration of auto-applied effects (6 seconds slightly longer than refresh). */
	private static final int AUTO_EFFECT_DURATION = 130;
	/** Extra damage dealt to hemomancy mobs at ABSOLVED+ stage. */
	private static final float ABSOLVED_BONUS_DAMAGE = 2.0f;

	//
	//  Passive Effect Application (Tick-Based)
	//

	/**
	 * Periodically applies Silver Ward and Verdigris Aura effects based on
	 * the player's current purity/clarity stage and toggle state, and grants
	 * stage-based advancements whenever a new threshold is crossed.
	 */
	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (player.level().isClientSide()) return;
		if (!(player instanceof ServerPlayer serverPlayer)) return;
		if (player.tickCount % EFFECT_REFRESH_INTERVAL != 0) return;

		var progress = HemoCapabilityAccess.getUnstainedProgress(serverPlayer);
		if (!progress.hasBegunPurification()) return;

		EnumPurityStage purityStage = EnumPurityStage.byPurity(progress.getPurity());
		EnumClarityStage clarityStage = progress.hasClarityUnlocked()
				? EnumClarityStage.byClarity(progress.getClarity())
				: EnumClarityStage.AWAKENED;

		//  Grant purity stage advancements
		boolean stageReached = checkPurityStageAdvancements(serverPlayer, purityStage);
		// The Liber Immaculatus pages each stage opens (core-loop round two P9), the Unstained floor beside the advancements.
		LiberKnowledgeHelper.unlockForUnstained(serverPlayer, progress);

		//  Grant clarity stage advancements 
		if (progress.hasClarityUnlocked()) {
			stageReached |= checkClarityStageAdvancements(serverPlayer, clarityStage);
		}
		if (stageReached) {
			serverPlayer.level().playSound(null, serverPlayer.blockPosition(), SoundInit.PROGRESSION_UNSTAINED_STAGE.get(),
					SoundSource.PLAYERS, 0.9F, 1.0F);
		}

		//  Verdigris Aura: unlocked at TAINTED (25+), amplifier scales with purity stage 
		if (progress.isVerdigrisAuraEnabled() && purityStage.getLevel() >= EnumPurityStage.TAINTED.getLevel()) {
			int auraAmplifier = purityStage.getLevel() - 1; // 0 at TAINTED, 1 at CLEANSING, 2 at ABSOLVED, 3 at PURIFIED
			MobEffectInstance existing = serverPlayer.getEffect(EffectInit.verdigris_aura);
			if (existing == null || existing.getAmplifier() < auraAmplifier || existing.getDuration() < 40) {
				serverPlayer.addEffect(new MobEffectInstance(
						EffectInit.verdigris_aura, AUTO_EFFECT_DURATION, auraAmplifier, false, false, false));
			}
		}

		//  Silver Ward: unlocked at DISCERNING clarity (25+), amplifier scales with clarity stage 
		if (progress.isSilverWardEnabled() && progress.hasClarityUnlocked()
				&& clarityStage.getLevel() >= EnumClarityStage.DISCERNING.getLevel()) {
			int wardAmplifier = clarityStage.getLevel() - 1; // 0 at DISCERNING, 1 at VIGILANT, 2 at RESOLUTE, 3 at ENLIGHTENED
			MobEffectInstance existing = serverPlayer.getEffect(EffectInit.silver_ward);
			if (existing == null || existing.getAmplifier() < wardAmplifier || existing.getDuration() < 40) {
				serverPlayer.addEffect(new MobEffectInstance(
						EffectInit.silver_ward, AUTO_EFFECT_DURATION, wardAmplifier, false, false, false));
			}
		}

		//  Vigilant+ clarity: apply Glowing to nearby hemomancy mobs 
		if (progress.hasClarityUnlocked() && clarityStage.getLevel() >= EnumClarityStage.VIGILANT.getLevel()) {
			double detectionRadius = 16.0 + clarityStage.getLevel() * 4.0;
			serverPlayer.level().getEntitiesOfClass(LivingEntity.class,
					serverPlayer.getBoundingBox().inflate(detectionRadius),
					e -> e != serverPlayer && e.getType().is(EntityInit.HEMOMANCY_MOB)
			).forEach(mob -> {
				mob.addEffect(new MobEffectInstance(
						net.minecraft.world.effect.MobEffects.GLOWING, AUTO_EFFECT_DURATION, 0, false, false, false));
			});
		}
	}

	//
	//  Advancement Granting Purity & Clarity Stage Thresholds
	//

	/**
	 * Grants purity-stage advancements for any stage the player has already
	 * reached. Safe to call on every tick check because
	 * {@link UnstainedAdvancementGranter#grantIfNotDone} is a no-op once done.
	 */
	private static boolean checkPurityStageAdvancements(ServerPlayer player, EnumPurityStage stage) {
		boolean reached = false;
		if (stage.getLevel() >= EnumPurityStage.TAINTED.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_TAINTED);
		}
		if (stage.getLevel() >= EnumPurityStage.CLEANSING.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_CLEANSING);
		}
		if (stage.getLevel() >= EnumPurityStage.ABSOLVED.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_ABSOLVED);
		}
		if (stage.getLevel() >= EnumPurityStage.PURIFIED.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_PURIFIED);
		}
		return reached;
	}

	/**
	 * Grants clarity-stage advancements for any stage the player has reached.
	 * Called only after {@code hasClarityUnlocked()} returns {@code true}.
	 */
	private static boolean checkClarityStageAdvancements(ServerPlayer player, EnumClarityStage stage) {
		boolean reached = grantStage(player, UnstainedAdvancementGranter.ADV_CLARITY_AWAKENED);
		if (stage.getLevel() >= EnumClarityStage.DISCERNING.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_DISCERNING);
		}
		if (stage.getLevel() >= EnumClarityStage.VIGILANT.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_VIGILANT);
		}
		if (stage.getLevel() >= EnumClarityStage.RESOLUTE.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_RESOLUTE_STAGE);
		}
		if (stage.getLevel() >= EnumClarityStage.ENLIGHTENED.getLevel()) {
			reached |= grantStage(player, UnstainedAdvancementGranter.ADV_ENLIGHTENED_SEEKER);
		}
		return reached;
	}

	/** Grants a stage advancement and says whether this call is the one that completed it. */
	private static boolean grantStage(ServerPlayer player, ResourceLocation id) {
		if (player.connection == null) {
			UnstainedAdvancementGranter.grantIfNotDone(player, id);
			return false;
		}
		AdvancementHolder advancement = player.server.getAdvancements().get(id);
		if (advancement == null || player.getAdvancements().getOrStartProgress(advancement).isDone()) return false;
		UnstainedAdvancementGranter.grantIfNotDone(player, id);
		return player.getAdvancements().getOrStartProgress(advancement).isDone();
	}

	//
	//  Damage Modification Silver Ward Reduction & Absolved Bonus
	//

	/**
	 * Silver Ward: reduces incoming damage from hemomancy-tagged sources. Defender stage of
	 * {@link com.vincenthuto.hemomancy.common.damage.DamageStages}.
	 */
	public static void applySilverWard(LivingDamageEvent.Pre event) {
		if (event.getEntity() instanceof Player player && !player.level().isClientSide()) {
			MobEffectInstance ward = player.getEffect(EffectInit.silver_ward);
			if (ward != null) {
				boolean isBloodDamage = false;
				if (event.getSource().getEntity() instanceof LivingEntity attacker) {
					isBloodDamage = attacker.getType().is(EntityInit.HEMOMANCY_MOB);
				}
				if (isBloodDamage) {
					float reduction = SilverWardEffect.getBloodDamageReduction(ward.getAmplifier());
					event.setNewDamage(event.getNewDamage() * (1.0f - reduction));
				}
			}
		}
	}

	/**
	 * Absolved+ purity: extra damage to hemomancy mobs. Attacker stage of
	 * {@link com.vincenthuto.hemomancy.common.damage.DamageStages}.
	 */
	public static void applyAbsolvedBonus(LivingDamageEvent.Pre event) {
		if (event.getSource().getEntity() instanceof Player attacker && !attacker.level().isClientSide()) {
			LivingEntity target = event.getEntity();
			if (target.getType().is(EntityInit.HEMOMANCY_MOB)) {
				var progress = HemoCapabilityAccess.getUnstainedProgress(attacker);
				if (progress.hasBegunPurification()) {
					EnumPurityStage stage = EnumPurityStage.byPurity(progress.getPurity());
					if (stage.getLevel() >= EnumPurityStage.ABSOLVED.getLevel()) {
						event.setNewDamage(event.getNewDamage() + ABSOLVED_BONUS_DAMAGE);
					}
				}
			}
		}
	}
}
