package com.vincenthuto.hemomancy.common.event;

import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.shared.cooldown.PlayerCooldowns;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.Reach;
import com.vincenthuto.hemomancy.common.armor.ArmorSetHelper;
import com.vincenthuto.hemomancy.common.armor.ArmorSetBonusRules;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.*;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.IInitiatoryDegree;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.BloodLustArmorItem;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.BloodLustLineageRules;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.MarrowCrownArmorItem;
import com.vincenthuto.hemomancy.common.item.shared.armor.EnumModArmorTiers;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerProgressionRules.ForkFamily;
import com.vincenthuto.hemomancy.common.util.ArmorSets;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Handles armor set bonuses for all Hemomancy armor sets.
 * Full-set bonuses require all 4 armor pieces of the same material.
 *
 * <ul>
 *   <li><b>Hematic Iron:</b> Passive blood regeneration (+2 blood/second)</li>
 *   <li><b>Blood Lust:</b> Lifesteal 10% of melee damage dealt heals the player</li>
 *   <li><b>Barbed:</b> Thorns attackers take 2 damage and receive Blood Loss</li>
 *   <li><b>Chitinite:</b> +2.0 Armor Toughness and 25% projectile damage reduction</li>
 *   <li><b>Unstained:</b> Immunity to Blood Loss and Hemolysis effects</li>
 *   <li><b>Marrow Crown:</b> Artifact helmet +10% melee damage when blood &gt; 50%</li>
 * </ul>
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class ArmorSetBonusHandler {
	private static final BloodAccounting.Source SILENT_REFUSAL = BloodAccounting.Source.of("silent_archon_refusal", Category.ARMOR, false);
	private static final BloodAccounting.Source COVENANT_MANTLE = BloodAccounting.Source.of("covenant_mantle", Category.ARMOR, true);

	private static final net.minecraft.resources.ResourceLocation CHITINITE_TOUGHNESS_ID = Hemomancy.rloc("chitinite_toughness");
	private static final net.minecraft.resources.ResourceLocation MARROW_CROWN_DAMAGE_ID = Hemomancy.rloc("marrow_crown_damage");
	private static final net.minecraft.resources.ResourceLocation PELAGIC_MOTION_ID = Hemomancy.rloc("pelagic_motion");

	private static final double HEMATIC_IRON_BLOOD_REGEN = 2.0;
	private static final int HEMATIC_IRON_REGEN_INTERVAL = 20; // Every 20 ticks = 1 second
	private static final float BLOOD_LUST_LIFESTEAL_FRACTION = 0.10f;
	private static final float BARBED_THORNS_DAMAGE = 2.0f;
	private static final int BARBED_BLOOD_LOSS_DURATION = 60; // 3 seconds
	private static final int BARBED_BLOOD_LOSS_AMPLIFIER = 0;
	private static final int BARBED_POISON_DURATION = 80;
	private static final double CHITINITE_TOUGHNESS_BONUS = 2.0;
	private static final float CHITINITE_PROJECTILE_REDUCTION = 0.25f;
	private static final int PRISMATIC_FLASH_COOLDOWN_TICKS = 160;
	private static final int PRISMATIC_FLASH_BLINDNESS_TICKS = 40;
	private static final int PRISMATIC_FLASH_CONFUSION_TICKS = 80;
	private static final int PRISMATIC_FLASH_SPEED_TICKS = 60;
	private static final double PRISMATIC_FLASH_RANGE = 4.0D;
	private static final double MARROW_CROWN_DAMAGE_BONUS = 0.10;
	private static final double MARROW_CROWN_BLOOD_THRESHOLD = 0.50;
	private static final int UNSTAINED_CHECK_INTERVAL = 10; // Check every 10 ticks
	private static final float VENOUS_STRIDER_SABATONS_DAMAGE_REDUCTION = 0.15F;
	private static final double COVENANT_MANTLE_BLOOD_COST = 10.0D;

	//  Equipment Change: Attribute Modifiers 

	/**
	 * Update attribute modifiers when armor equipment changes, avoiding per-tick overhead.
	 */
	@SubscribeEvent
	public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
		if (!(event.getEntity() instanceof Player player)) return;
		if (player.level().isClientSide()) return;

		EquipmentSlot slot = event.getSlot();
		if (slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return;

		// Chitinite set bonus: attribute modifier for toughness
		updateChitiniteToughness(player);

		// Marrow Crown artifact: damage bonus attribute modifier
		updateMarrowCrownDamage(player);
		updatePelagicMotion(player);

		syncSilentArchonLastRite(player);
	}

	//  Tick-Based Bonuses (rate-limited) 

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		Player player = event.getEntity();
		if (player.level().isClientSide()) return;

		// Hematic Iron set bonus: passive blood regen (every HEMATIC_IRON_REGEN_INTERVAL ticks)
		if (player.tickCount % HEMATIC_IRON_REGEN_INTERVAL == 0 && ArmorSets.isFullSet(player, EnumModArmorTiers.HEMATIC_IRON.holder())) {
			var volume = HemoCapabilityAccess.getBloodVolume(player);
			if (player instanceof ServerPlayer serverPlayer) {
				BloodFlowLedger.applyCirculationIncome(serverPlayer, volume, "hematic_iron_set",
						"blood_source.hemomancy.hematic_iron_set", Category.ARMOR, HEMATIC_IRON_BLOOD_REGEN,
						HEMATIC_IRON_REGEN_INTERVAL, CirculationIncomeHelper.IncomeChannel.ARMOR);
			}
		}

		if (player.tickCount % HEMATIC_IRON_REGEN_INTERVAL == 0 && LastRiteHelper.isOpenToArm(player)) {
			armLegacyLastRiteSource(player);
		}

		// Marrow Crown: re-check blood threshold periodically (blood level can change without equipment change)
		if (player.tickCount % HEMATIC_IRON_REGEN_INTERVAL == 0) {
			updateMarrowCrownDamage(player);
			updatePelagicMotion(player);
		}

		// Unstained set bonus: remove blood-related debuffs (check every UNSTAINED_CHECK_INTERVAL ticks)
		if (player.tickCount % UNSTAINED_CHECK_INTERVAL == 0 && ArmorSets.isFullSet(player, EnumModArmorTiers.UNSTAINED.holder())) {
			if (player.hasEffect(EffectInit.blood_loss)) {
				player.removeEffect(EffectInit.blood_loss);
			}
			if (player.hasEffect(EffectInit.hemolysis)) {
				player.removeEffect(EffectInit.hemolysis);
			}
		}

		if (player.tickCount % 20 == 0
				&& player.getItemBySlot(EquipmentSlot.FEET).is(ItemInit.venous_strider_sabatons.get())
				&& player.fallDistance > 3.0F) {
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, false, true, true));
		}

		if (player.tickCount % 40 == 0
				&& player.getItemBySlot(EquipmentSlot.CHEST).is(ItemInit.covenant_mantle.get())) {
			pulseCovenantMantle(player);
		}
	}

	//  Blood Lust: Lifesteal 

	@SubscribeEvent
	public static void onLivingDamage(LivingDamageEvent.Post event) {
		if (!(event.getSource().getEntity() instanceof Player player)) return;
		if (player.level().isClientSide()) return;
		if (!event.getSource().isDirect() || !HemoDamageTypes.paysAttacker(event.getSource())) return;

		if (ArmorSets.isFullSet(player, EnumModArmorTiers.BLOODLUST.holder())) {
			float healAmount = event.getNewDamage() * BLOOD_LUST_LIFESTEAL_FRACTION;
			if (healAmount > 0) {
				float healthBefore = player.getHealth();
				player.heal(healAmount);
				// Lifesteal past full health is not wasted: the overkill slice
				// banks into the borrowed-blood reserve.
				float overkill = BorrowedBloodRules.overkillHealing(healthBefore, player.getMaxHealth(), healAmount);
				if (overkill > 0.0F) {
					BorrowedBloodReserve.deposit(player, overkill * BorrowedBloodRules.BLOOD_PER_OVERKILL_HEALTH);
				}
			}
			applyBloodLustMaskBonus(player, event.getEntity());
			if (SchoolDamage.hasHealthDamage(event)
					&& player instanceof ServerPlayer serverPlayer) {
				ArtificerAssignments.onBloodLustDemonstrated(serverPlayer);
			}
		}
	}

	//  Barbed: Thorns + Blood Loss 

	/** Defender stage of {@link com.vincenthuto.hemomancy.common.damage.DamageStages}. */
	public static void onPlayerHurt(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof Player player)) return;
		if (player.level().isClientSide()) return;

		if (player.getItemBySlot(EquipmentSlot.FEET).is(ItemInit.venous_strider_sabatons.get())
				&& (event.getSource().is(DamageTypeTags.IS_PROJECTILE)
				|| event.getSource().is(DamageTypes.FALL))) {
			event.setNewDamage(event.getNewDamage() * (1.0F - VENOUS_STRIDER_SABATONS_DAMAGE_REDUCTION));
		}

		String bloodLustLineage = ArmorSetHelper.bloodLustLineage(player);
		BloodLustLineageRules.InheritedTrait inherited = BloodLustLineageRules.inheritedTrait(bloodLustLineage);

		float projectileReduction = ArmorSets.isFullSet(player, EnumModArmorTiers.CHITINITE.holder())
				? CHITINITE_PROJECTILE_REDUCTION : inherited.projectileReduction();
		if (projectileReduction > 0) {
			if (!event.getSource().isDirect() || event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
				event.setNewDamage(event.getNewDamage() * (1.0f - projectileReduction));
				if (ArmorSets.isFullSet(player, EnumModArmorTiers.CHITINITE.holder()) && player instanceof ServerPlayer serverPlayer) {
					ArtificerAssignments.onForkDemonstrated(serverPlayer, ForkFamily.CHITINITE);
				}
			}
		}

		LivingEntity attacker = null;
		if (event.getSource().getEntity() instanceof LivingEntity living) {
			attacker = living;
		}
		if (attacker == null) return;

		boolean fullBarbed = ArmorSets.isFullSet(player, EnumModArmorTiers.BARBED.holder());
		float thornsDamage = fullBarbed ? BARBED_THORNS_DAMAGE : inherited.thornsDamage();
		if (thornsDamage > 0) {
			// Thorns damage
			boolean retaliated = attacker.hurt(player.damageSources().thorns(player), thornsDamage);

			// Apply Blood Loss and venom to attacker.
			attacker.addEffect(new MobEffectInstance(
					EffectInit.blood_loss,
					fullBarbed ? BARBED_BLOOD_LOSS_DURATION : inherited.bloodLossTicks(),
					BARBED_BLOOD_LOSS_AMPLIFIER));
			attacker.addEffect(new MobEffectInstance(MobEffects.POISON,
					fullBarbed ? BARBED_POISON_DURATION : inherited.poisonTicks(), 0, false, true, true));
			if (fullBarbed && retaliated && player instanceof ServerPlayer serverPlayer) {
				ArtificerAssignments.onForkDemonstrated(serverPlayer, ForkFamily.BARBED);
			}
		}

		boolean fullPrismatic = ArmorSets.isFullSet(player, EnumModArmorTiers.PRISMATIC.holder());
		if (fullPrismatic || inherited.speedTicks() > 0) {
			triggerPrismaticFlash(player, attacker,
					fullPrismatic ? PRISMATIC_FLASH_SPEED_TICKS : inherited.speedTicks(),
					fullPrismatic ? PRISMATIC_FLASH_BLINDNESS_TICKS : inherited.blindnessTicks(),
					fullPrismatic ? PRISMATIC_FLASH_CONFUSION_TICKS : inherited.confusionTicks(),
					fullPrismatic);
		}
	}

	private static void triggerPrismaticFlash(Player player, LivingEntity attacker,
			int speedTicks, int blindnessTicks, int confusionTicks, boolean recordForkAssignment) {
		long now = player.level().getGameTime();
		if (PlayerCooldowns.of(player).until(PlayerCooldowns.PRISMATIC_FLASH) > now) {
			return;
		}

		PlayerCooldowns.of(player).setUntil(PlayerCooldowns.PRISMATIC_FLASH, now + PRISMATIC_FLASH_COOLDOWN_TICKS);
		player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, speedTicks, 0, false, true, true));

		player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PRISMATIC_FLASH_RANGE),
				target -> (target == attacker || target instanceof Monster)
						&& ManipulationCombatHelper.canHarm(player, target, Reach.MONSTER_FILTER))
				.forEach(target -> applyPrismaticFlashEffects(target, blindnessTicks, confusionTicks));
		if (recordForkAssignment && player instanceof ServerPlayer serverPlayer) {
			ArtificerAssignments.onForkDemonstrated(serverPlayer, ForkFamily.PRISMATIC);
		}
	}

	private static void syncSilentArchonLastRite(Player player) {
		// The refusal is Silentium's alone; the set arms nothing for anyone else.
		if (com.vincenthuto.hemomancy.common.armor.ability.SilentArchonArmorAbilityHandler.hasFullSilentArchonSet(player)) {
			LastRiteHelper.arm(player, LastRiteHelper.SILENT_REFUSAL_ID);
		} else {
			LastRiteHelper.clearIfArmed(player, LastRiteHelper.SILENT_REFUSAL_ID);
		}
	}

	private static void armLegacyLastRiteSource(Player player) {
		var morphCap = HemoCapabilityAccess.getEquippedMorphling(player);
		if (morphCap.hasMorphling()) {
			LastRiteHelper.armForMorphling(player, morphCap.getEquippedMorphling());
		}
		if (LastRiteHelper.isOpenToArm(player)
				&& com.vincenthuto.hemomancy.common.armor.ability.SilentArchonArmorAbilityHandler.hasFullSilentArchonSet(player)) {
			LastRiteHelper.arm(player, LastRiteHelper.SILENT_REFUSAL_ID);
		}
	}

	private static void applyPrismaticFlashEffects(LivingEntity target, int blindnessTicks, int confusionTicks) {
		target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindnessTicks, 0, false, true, true));
		target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, confusionTicks, 0, false, true, true));
		target.addEffect(new MobEffectInstance(MobEffects.GLOWING, confusionTicks, 0, false, true, true));
	}

	/** A Last Rite of the death-save stage in {@link com.vincenthuto.hemomancy.common.damage.DamageStages}. */
	public static boolean trySilentArchonDeathRefusal(Player player, LivingDamageEvent.Pre event) {
		if (event.getNewDamage() < player.getHealth()) {
			return false;
		}

		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (volume == null || !volume.isActive()) {
			return false;
		}

		long now = player.level().getGameTime();
		long cooldownUntil = PlayerCooldowns.of(player).until(PlayerCooldowns.SILENT_ARCHON_REFUSAL);
		IInitiatoryDegree degree = HemoCapabilityAccess.getInitiatoryDegree(player);
		if (degree == null) return false;
		// A broken mind silences the vestments, the refusal with them.
		if (player.hasEffect(EffectInit.mind_broken)) return false;
		boolean canRefuse = SilentArchonArmorRules.canRefuseDeath(
				ArmorSets.isFullSet(player, EnumModArmorTiers.SILENT_ARCHON.holder()),
				degree.getDegreeNumber(),
				degree.getArchonPath(),
				volume.getBloodVolume(),
				SilentArchonArmorRules.DEATH_REFUSAL_BLOOD_COST,
				now,
				cooldownUntil);
		if (!canRefuse) {
			return false;
		}
		if (!LastRiteHelper.canFire(player, LastRiteHelper.SILENT_REFUSAL_ID)) {
			return false;
		}

		BloodAccounting.pay(player, SilentArchonArmorRules.DEATH_REFUSAL_BLOOD_COST, SILENT_REFUSAL);
		PlayerCooldowns.of(player).setUntil(PlayerCooldowns.SILENT_ARCHON_REFUSAL,
				SilentArchonArmorRules.nextCooldownUntil(now));
		LastRiteHelper.consume(player, LastRiteHelper.SILENT_REFUSAL_ID);
		event.setNewDamage(SilentArchonArmorRules.damageLeavingBarelyAlive(player.getHealth()));
		player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, true, true));
		player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 240, 1, false, true, true));
		player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 240, 1, false, true, true));
		player.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 240, 1, false, true, true));
		player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0, false, true, true));
		return true;
	}

	private static void applyBloodLustMaskBonus(Player player, LivingEntity target) {
		BloodLustArmorItem.MaskType maskType = getBloodLustMaskType(player);
		if (maskType == null) {
			return;
		}
		switch (maskType) {
			case TENGU -> target.addEffect(new MobEffectInstance(EffectInit.blood_loss, 40, 0, false, true, true));
			case GRINNING -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, false, true, true));
			case LODESTONE -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 80, 0, false, true, true));
			case VELORUM -> {
				var volume = HemoCapabilityAccess.getBloodVolume(player);
				if (volume.isActive() && !volume.isFull()) {
					CirculationIncomeHelper.grant(player, volume, 4.0D,
							CirculationIncomeHelper.IncomeChannel.ARMOR);
					if (player instanceof ServerPlayer serverPlayer) {
						syncVolume(serverPlayer, volume);
					}
				}
			}
			default -> {
			}
		}
	}

	private static BloodLustArmorItem.MaskType getBloodLustMaskType(Player player) {
		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		if (helmet.getItem() instanceof BloodLustArmorItem bloodLustArmor) {
			return bloodLustArmor.getMaskType();
		}
		return null;
	}

	private static void pulseCovenantMantle(Player player) {
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (volume == null || !volume.isActive()
				|| volume.getBloodVolume() < COVENANT_MANTLE_BLOOD_COST) {
			return;
		}

		boolean granted = false;
		for (Player nearby : player.level().getEntitiesOfClass(Player.class,
				player.getBoundingBox().inflate(8.0D),
				nearby -> nearby != player && HemoCapabilityAccess.getBloodVolume(nearby)
						.isActive())) {
			nearby.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, false, true, true));
			granted = true;
		}
		if (granted && player instanceof ServerPlayer serverPlayer) {
			BloodAccounting.payUpkeep(serverPlayer, COVENANT_MANTLE_BLOOD_COST, COVENANT_MANTLE, 40, true);
		}
	}

	//  Chitinite: Armor Toughness Modifier 

	private static void updateChitiniteToughness(Player player) {
		double bonus = ArmorSets.isFullSet(player, EnumModArmorTiers.CHITINITE.holder())
				? CHITINITE_TOUGHNESS_BONUS
				: BloodLustLineageRules.inheritedTrait(ArmorSetHelper.bloodLustLineage(player)).toughness();
		// Pre-clamped against the triad toughness budget; morphling and
		// scar layers join this accounting on the dev-machine pass.
		AttributeModifiers.sync(player.getAttribute(Attributes.ARMOR_TOUGHNESS), CHITINITE_TOUGHNESS_ID,
				TriadAttributeCaps.clampToughness(0.0D, bonus), AttributeModifier.Operation.ADD_VALUE, bonus > 0);
	}

	private static void updatePelagicMotion(Player player) {
		double amount = ArmorSetBonusRules.pelagicSwimMultiplier(
				ArmorSetHelper.hasFullPrismaticSet(player), ArmorSetHelper.hasFullPhantasmalBloodlust(player)) - 1.0D;
		AttributeModifiers.sync(player.getAttribute(NeoForgeMod.SWIM_SPEED), PELAGIC_MOTION_ID, amount,
				AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, amount > 0.0D);
	}

	//  Marrow Crown: Damage Bonus 

	private static void updateMarrowCrownDamage(Player player) {
		ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
		boolean hasCrown = helmet.getItem() instanceof MarrowCrownArmorItem;

		boolean hasBlood = false;
		if (hasCrown) {
			var vol = HemoCapabilityAccess.getBloodVolume(player);
			hasBlood = vol.isActive() && vol.getBloodVolume() > vol.getMaxBloodVolume() * MARROW_CROWN_BLOOD_THRESHOLD;
		}

		AttributeModifiers.sync(player.getAttribute(Attributes.ATTACK_DAMAGE), MARROW_CROWN_DAMAGE_ID,
				MARROW_CROWN_DAMAGE_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, hasCrown && hasBlood);
	}

	//  Utility 

	private static void syncVolume(ServerPlayer player, IBloodVolume volume) {
		BloodVolumeEvents.syncVolume(player, volume);
	}
}
