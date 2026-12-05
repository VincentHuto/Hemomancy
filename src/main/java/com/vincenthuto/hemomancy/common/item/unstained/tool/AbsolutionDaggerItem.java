package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.server.level.ServerPlayer;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.unstained.EnumPurityStage;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Absolution Dagger — a light, fast Unstained weapon.
 * <p>
 * The blade is coated in a hyper coagulant that seems to halt any blood from
 * being spilled, making it the perfect tool for those who walk the path of
 * purification yet still need to defend themselves.
 * <p>
 * On hit: applies Weakness I for 2 seconds, briefly suppressing blood-magic output.
 * At CLEANSING+ purity: every 10th hit strips one random beneficial effect from
 * the target (a small cleanse).
 */
public class AbsolutionDaggerItem extends SwordItem implements WeaponArtItem {

	private static final String TAG_HIT_COUNT = "absolution_hit_count";

	/** Duration of Weakness in ticks (2 seconds). */
	private static final int WEAKNESS_DURATION = 40;

	/** How many hits before the CLEANSING+ cleanse triggers. */
	private static final int CLEANSE_HIT_THRESHOLD = 10;

	public AbsolutionDaggerItem(Tier tier, int attackDamageIn, float attackSpeedIn, Properties properties) {
		super(tier, properties.attributes(SwordItem.createAttributes(tier, attackDamageIn, attackSpeedIn)));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("tooltip.hemomancy.absolution_dagger.coated_in_a_hyper_coagulant_that")
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		tooltip.add(Component.translatable("tooltip.hemomancy.absolution_dagger.inherent_hemolytic_edge_hemolysis_and_weakness")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.absolution_dagger.deals_increased_damage_to_low_health")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.absolution_dagger.cleansing_every_10th_hit_strips_a")
				.withStyle(ChatFormatting.AQUA));
	}

	/** Its swing is a weapon-art move (stage 3, 2026-12-04): the old thrust, one light move. */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return AbsolutionDaggerArtRules.MOVESET;
	}

	/** The execution bonus lands inside the hit, so no second hurt is swallowed by the first's invulnerability. */
	@Override
	public float strikeBonus(ServerPlayer player, ItemStack stack, LivingEntity target) {
		return AbsolutionDaggerArtRules.executionBonus(target.getHealth(), target.getMaxHealth());
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		boolean hit = super.hurtEnemy(stack, target, attacker);
		if (!hit) {
			return false;
		}

		if (!attacker.level().isClientSide && attacker instanceof Player player) {
			// Always apply Weakness I for 2 seconds
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_DURATION, 0, false, true, true));

			// Every initiated Unstained dagger carries its special hemolytic edge inherently.
			target.addEffect(new MobEffectInstance(EffectInit.hemolysis, 120, 0, false, true, true));
			// The execution bonus is the weapon art's strikeBonus, inside the hit.

			// At CLEANSING+ purity: every 10th hit strips a random positive effect
			var progress = HemoCapabilityAccess.getUnstainedProgress(player);
			if (EnumPurityStage.byPurity(progress.getPurity()).getLevel()
					>= EnumPurityStage.CLEANSING.getLevel()) {
				CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
				int hits = tag.getInt(TAG_HIT_COUNT) + 1;
				if (hits >= CLEANSE_HIT_THRESHOLD) {
					hits = 0;
					List<MobEffectInstance> beneficial = target.getActiveEffects().stream()
							.filter(e -> e.getEffect().value().isBeneficial())
							.collect(Collectors.toList());
					if (!beneficial.isEmpty()) {
						MobEffectInstance toRemove = beneficial.get(
								player.getRandom().nextInt(beneficial.size()));
						target.removeEffect(toRemove.getEffect());
						player.displayClientMessage(
								Component.translatable("message.hemomancy.absolution_dagger_item.the_coagulant_purges_a_corruption_from").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC),
								true);
					}
				}
				tag.putInt(TAG_HIT_COUNT, hits);
				stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
			}
		}
		return true;
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.WHITE);
	}

}
