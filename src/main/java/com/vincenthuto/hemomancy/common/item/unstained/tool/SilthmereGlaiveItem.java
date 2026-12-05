package com.vincenthuto.hemomancy.common.item.unstained.tool;

import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtStrikes;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.unstained.PaleHumorFlaskItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;

import java.util.List;

/**
 * Silthmere Glaive — a reach weapon for the Unstained path.
 * <p>
 * A pale silver glaive blessed under Silthmere, the liturgical title of Our Lady. Its extended
 * reach lets the wielder keep blood-touched foes at a safe distance.
 * <p>
 * Passive (mainhand): removes Glowing from the wielder every 40 ticks,
 * reducing mob target-acquisition against them.
 * <p>
 * At ABSOLVED+ purity: killing a mob grants +0.5 purity.
 * This is handled by {@link SilthmereGlaiveEvents}.
 */
public class SilthmereGlaiveItem extends SwordItem implements WeaponArtItem, TakesBothHands {
	private static final int USE_TICKS = 72000;

	public SilthmereGlaiveItem(int attackDamage, float attackSpeed, Tier tier, Properties properties) {
		super(tier, properties.attributes(SwordItem.createAttributes(tier, attackDamage, attackSpeed)));
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("tooltip.hemomancy.silthmere_glaive.a_pale_silver_glaive_consecrated_under")
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		tooltip.add(Component.translatable("tooltip.hemomancy.silthmere_glaive.1_5_attack_range").withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.silthmere_glaive.its_cut_strikes_every_enemy_in_its_arc")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.silthmere_glaive.passive_removes_glowing_from_the_wielder").withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.silthmere_glaive.absolved_killing_a_mob_grants_0").withStyle(ChatFormatting.AQUA));
	}

	/**
	 * Its swings are weapon-art moves (stage 3, 2026-12-04): since 2026-12-05 the sword-spear's chain with the glaive's
	 * broad cut kept (its arc is the old cleave), and a held run-through.
	 */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return SilthmereGlaiveArtRules.MOVESET;
	}

	/**
	 * Held use is the heavy, the run-through, as the sword-spear's: the hold winds it up and letting go (or a full hold)
	 * strikes. The glaive has no channel, so sneaking and using does nothing of its own.
	 */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
		if (!level.isClientSide && WeaponArtService.busy(player)) return InteractionResultHolder.fail(stack);
		player.startUsingItem(hand);
		if (player instanceof ServerPlayer server) WeaponArtService.beginHold(server, false);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_TICKS;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.NONE;
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
		if (entity instanceof ServerPlayer player) WeaponArtService.holdTick(player, USE_TICKS - remaining);
		else if (level.isClientSide && entity instanceof Player player) {
			// The wielder's own client lets go with the server when the heavy strikes by itself at full charge.
			int full = moveset(stack).heavy().map(held -> held.fullHold()).orElse(Integer.MAX_VALUE);
			if (USE_TICKS - remaining >= full) {
				player.stopUsingItem();
				ClientBridge.get().predictWeaponArtHeavy(player, full);
			}
		}
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (entity instanceof ServerPlayer player) WeaponArtService.releaseHold(player, USE_TICKS - timeLeft);
		else if (level.isClientSide && entity instanceof Player player) {
			ClientBridge.get().predictWeaponArtHeavy(player, USE_TICKS - timeLeft);
		}
	}

	/** Two-handed, always (the owner's ruling of 2026-12-05): the off-hand item stays in its slot, hidden and unusable. */
	@Override
	public boolean takesBothHands(ItemStack stack) {
		return true;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		boolean hit = super.hurtEnemy(stack, target, attacker);
		// A coating's charge is spent once a cut, on its first body, as its hemolysis was the primary target's alone.
		if (hit && !attacker.level().isClientSide && !WeaponArtStrikes.repeatHit(attacker)
				&& PaleHumorFlaskItem.consumeCoatingHit(stack)) {
			target.addEffect(new MobEffectInstance(EffectInit.hemolysis, 120, 0, false, true, true));
		}
		return hit;
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.WHITE);
	}

}
