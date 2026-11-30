package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import com.vincenthuto.hemomancy.common.encounter.ChamberOfWillManager;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarving;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * The Vivianite Scalpel carves a Cerebral Scar in its owner's Chamber: held in the main hand with a pattern paper in
 * the off hand, use held on the cracked sky opens the cut, and from then each use is a stroke of the blade. The carve
 * itself, every refusal and every price, is {@link ScarCarving}'s.
 */
public class VivianiteScalpelItem extends Item {
	private static final int USE_DURATION = 72000;

	public VivianiteScalpelItem(Properties prop) {
		super(prop.durability(128));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (!player.getOffhandItem().is(ItemInit.scar_pattern.get())) {
			// outside the Chamber the scalpel is only a tool; inside it, an empty off hand is told what the cut needs
			if (!player.level().dimension().equals(ChamberOfWillManager.CHAMBER_OF_WILL)) {
				return InteractionResultHolder.pass(stack);
			}
			if (player instanceof ServerPlayer server) {
				ScarCarving.Refusal refusal = ScarCarving.check(server).orElse(ScarCarving.Refusal.NO_PAPER);
				server.displayClientMessage(ScarCarving.message(server, refusal), true);
			}
			return InteractionResultHolder.fail(stack);
		}
		if (player instanceof ServerPlayer server && !ScarCarving.active(server)) {
			var refusal = ScarCarving.check(server);
			if (refusal.isPresent()) {
				server.displayClientMessage(ScarCarving.message(server, refusal.get()), true);
				return InteractionResultHolder.fail(stack);
			}
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
		if (!(entity instanceof ServerPlayer player)) return;
		if (ScarCarving.active(player)) ScarCarving.cut(player);
		else ScarCarving.aim(player);
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (entity instanceof ServerPlayer player) ScarCarving.lift(player);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return USE_DURATION;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.NONE;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		tooltip.add(Component.translatable("item.hemomancy.vivianite_scalpel.tooltip1").withStyle(ChatFormatting.DARK_RED));
		tooltip.add(Component.translatable("item.hemomancy.vivianite_scalpel.tooltip2").withStyle(ChatFormatting.DARK_GRAY));
	}

}
