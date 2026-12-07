package com.vincenthuto.hemomancy.common.capability.player.harbinger.scar;

import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.AfflictionDigestHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.ConserveStateHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.RootedStateHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.scar.fungal.VeinMinerHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.fungal.SaprovittaVestigiumItem;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockEvent.BreakEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.EnumMap;
import java.util.List;

@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public class ScarsEntityEventHandler {

	private static final EnumMap<EnumBloodTemper, SynergyBonus> SYNERGY_BONUSES = new EnumMap<>(
			EnumBloodTemper.class);

	static {
		SYNERGY_BONUSES.put(EnumBloodTemper.ANIMUS, new SynergyBonus(Attributes.MAX_HEALTH,
				Hemomancy.rloc("synergy_animus"), 2.0, AttributeModifier.Operation.ADD_VALUE));
		SYNERGY_BONUSES.put(EnumBloodTemper.FLAMMEUS, new SynergyBonus(Attributes.ATTACK_DAMAGE,
				Hemomancy.rloc("synergy_flammeus"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		SYNERGY_BONUSES.put(EnumBloodTemper.MORTEM, new SynergyBonus(Attributes.ATTACK_DAMAGE,
				Hemomancy.rloc("synergy_mortem"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		SYNERGY_BONUSES.put(EnumBloodTemper.CONGEATIO, new SynergyBonus(Attributes.MOVEMENT_SPEED,
				Hemomancy.rloc("synergy_congeatio"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		SYNERGY_BONUSES.put(EnumBloodTemper.DUCTILIS, new SynergyBonus(Attributes.ATTACK_SPEED,
				Hemomancy.rloc("synergy_ductilis"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		SYNERGY_BONUSES.put(EnumBloodTemper.LUX, new SynergyBonus(Attributes.ARMOR_TOUGHNESS,
				Hemomancy.rloc("synergy_lux"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		SYNERGY_BONUSES.put(EnumBloodTemper.FERRIC, new SynergyBonus(Attributes.ARMOR,
				Hemomancy.rloc("synergy_ferric"), 1.0, AttributeModifier.Operation.ADD_VALUE));
		SYNERGY_BONUSES.put(EnumBloodTemper.TENEBRIS, new SynergyBonus(Attributes.MOVEMENT_SPEED,
				Hemomancy.rloc("synergy_tenebris"), 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void playerTickScars(PlayerTickEvent.Post event) {
		Player player = event.getEntity();

		HemoCapabilityAccess.getScarState(player).tick();

		if (!player.level().isClientSide && player.tickCount % 20 == 0) {
			checkScarSynergy(player);
		}

		if (!player.level().isClientSide) {
			var scars = HemoCapabilityAccess.getScarState(player);
			ItemStack fungalSlot = scars.getFungalScar();
			RootedStateHelper.tick(player, fungalSlot);
			AfflictionDigestHelper.tick(player, fungalSlot);
			ConserveStateHelper.tick(player, fungalSlot);
		}

		if (!player.level().isClientSide && player.tickCount % SaprovittaVestigiumItem.TRAIL_INTERVAL_TICKS == 0) {
			var scars = HemoCapabilityAccess.getScarState(player);
			ItemStack fungalSlot = scars.getFungalScar();
			if (fungalSlot.getItem() instanceof SaprovittaVestigiumItem) {
				double movSq = player.getDeltaMovement().horizontalDistanceSqr();
				if (movSq > SaprovittaVestigiumItem.MOVEMENT_THRESHOLD_SQ) {
					int symbiosis = SkillPointHelper.getFungalSymbiosisLevel(player);
					AABB area = player.getBoundingBox().inflate(SaprovittaVestigiumItem.TRAIL_RADIUS
							+ symbiosis * 0.4D);
					float damage = SaprovittaVestigiumItem.TRAIL_DAMAGE * (1.0F + symbiosis * 0.08F);
					List<Monster> mobs = player.level().getEntitiesOfClass(Monster.class, area, candidate -> ManipulationCombatHelper.canHarm(player, candidate));
					for (Monster mob : mobs) {
						mob.hurt(player.damageSources().indirectMagic(player, player), damage);
					}
				}
			}
		}
	}

	/** A reaction in the defender stage of {@link com.vincenthuto.hemomancy.common.damage.DamageStages}. */
	public static void onLivingHurt(LivingDamageEvent.Pre event) {
		LivingEntity harmed = event.getEntity();
		Entity sourceEntity = event.getContainer().getSource().getEntity();

		if (sourceEntity instanceof Player player && !player.level().isClientSide
				&& HemoDamageTypes.paysAttacker(event.getContainer().getSource())) {
			HemoCapabilityAccess.getScarState(player).forEachActiveCerebralScar(scar -> scar.onPlayerAttack(player, harmed));
		}

		if (harmed instanceof Player player && !player.level().isClientSide && sourceEntity instanceof LivingEntity attacker) {
			HemoCapabilityAccess.getScarState(player).forEachActiveCerebralScar(scar -> scar.onPlayerDefend(player, attacker));
		}
	}

	@SubscribeEvent
	public static void onEntityKilledByPlayer(LivingDeathEvent event) {
		if (event.getSource().getEntity() instanceof Player player && !player.level().isClientSide
				&& HemoDamageTypes.paysAttacker(event.getSource())) {
			LivingEntity killed = event.getEntity();
			HemoCapabilityAccess.getScarState(player).forEachActiveCerebralScar(scar -> scar.onPlayerKill(player, killed));
		}
	}

	private static void checkScarSynergy(Player player) {
		var scars = HemoCapabilityAccess.getScarState(player);
		EnumMap<EnumBloodTemper, Integer> counts = new EnumMap<>(EnumBloodTemper.class);
		scars.forEachActiveCerebralScar(scar -> counts.merge(scar.getAssignedTemper(), 1, Integer::sum));

		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			SynergyBonus bonus = SYNERGY_BONUSES.get(temper);
			if (bonus == null) {
				continue;
			}

			boolean hasSynergy = counts.getOrDefault(temper, 0) >= 2;
			double scaledAmount = bonus.amount() * SkillPointHelper.getScarAffinityMultiplier(player);
			AttributeModifiers.syncPermanent(player.getAttribute(bonus.attribute()), bonus.modifierId(), scaledAmount,
					bonus.operation(), hasSynergy);
		}
	}

	@SubscribeEvent
	public static void onBlockBreak(BreakEvent event) {
		// A permission check (an infusion, a craft, a conversion) is not a pickaxe swing: it never starts a vein.
		if (com.vincenthuto.hemomancy.common.util.PlayerBlockEdits.isCheckingBreak()) return;
		var scars = HemoCapabilityAccess.getScarState(event.getPlayer());
		var manips = HemoCapabilityAccess.getKnownManipulations(event.getPlayer());
		if (scars.getFungalScar().getItem() == ItemInit.talaromyces_minus.get()
				&& event.getPlayer().isShiftKeyDown()) {
			if (manips.getLastVeinMineStart() == BlockPos.ZERO && event.getState().is(Tags.Blocks.ORES)) {
				VeinMinerHelper.tryVeinMine(event.getPlayer().getMainHandItem(), event.getPlayer(),
						event.getPos());
			}
		}
	}

	private record SynergyBonus(Holder<Attribute> attribute, ResourceLocation modifierId, double amount,
			AttributeModifier.Operation operation) {
	}
}
