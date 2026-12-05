package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtStrikes;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.server.level.ServerPlayer;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.unstained.PaleHumorFlaskItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;

import java.util.List;

/**
 * Unstained Warhammer — a blunt, heavy weapon for followers of the Path of the
 * Unstained. Deals high base damage with strong knockback but never draws blood,
 * so it does not aid opponents who use hemomancy. Damage scales with the
 * wielder's purity level.
 */
public class UnstainedWarhammerItem extends DiggerItem implements WeaponArtItem, TakesBothHands {
	private static final int CRIPPLE_DURATION = 100;
	private static final int CRIPPLE_AMPLIFIER = 0;

	public UnstainedWarhammerItem(float attackDamage, float attackSpeed, Tier tier, Properties properties) {
		super(tier, BlockTags.MINEABLE_WITH_PICKAXE,
				properties.attributes(DiggerItem.createAttributes(tier, attackDamage, attackSpeed)));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("tooltip.hemomancy.unstained_warhammer.a_bell_headed_pale_silver_hammer")
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		tooltip.add(Component.translatable("tooltip.hemomancy.unstained_warhammer.on_hit_cripples_enemies_with_slowness")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.unstained_warhammer.heavy_impact_knocks_enemies_back_scaling")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.unstained_warhammer.when_coated_with_white_humor_applies")
				.withStyle(ChatFormatting.AQUA));
	}

	/** Its swings are weapon-art moves (stage 3, 2026-12-04): since 2026-12-05 the unleashed Living Axe's chain. */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return UnstainedWarhammerArtRules.MOVESET;
	}

	/** A pickaxe: aimed at a block it mines; only at a body or the air does it swing. */
	@Override
	public boolean digs(ItemStack stack) {
		return true;
	}

	/** Two-handed, always (the owner's ruling of 2026-12-05): the off-hand item stays in its slot, hidden and unusable. */
	@Override
	public boolean takesBothHands(ItemStack stack) {
		return true;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (attacker instanceof Player player && !player.level().isClientSide) {
			// Apply knockback — warhammers are blunt impact weapons
			var progress = HemoCapabilityAccess.getUnstainedProgress(player);
			// Extra knockback at higher purity
			double bonus = progress.getPurity() / 100.0 * 0.4;
			double total = 0.8 + bonus;
			double dx = player.getX() - target.getX();
			double dz = player.getZ() - target.getZ();
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > 0.01) {
				target.push((-dx / dist) * total, 0.25, (-dz / dist) * total);
			}
			target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CRIPPLE_DURATION, CRIPPLE_AMPLIFIER,
					false, true, true));
			target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, CRIPPLE_DURATION, CRIPPLE_AMPLIFIER,
					false, true, true));

			// The coating's charge and the ring of the bell land once a slam, on its first body.
			if (!WeaponArtStrikes.repeatHit(attacker)) {
				if (PaleHumorFlaskItem.consumeCoatingHit(stack)) {
					target.addEffect(new MobEffectInstance(EffectInit.hemolysis, 120, 0, false, true, true));
				}
				player.level().playSound(null, target.blockPosition(),
						SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.4f, 1.2f);
			}
		}

		return super.hurtEnemy(stack, target, attacker);
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(this.getDescriptionId(stack))
				.withStyle(ChatFormatting.WHITE);
	}

}
