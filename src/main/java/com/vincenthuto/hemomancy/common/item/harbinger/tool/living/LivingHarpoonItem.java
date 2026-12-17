package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.entity.mob.aquatic.MnemonicWhaleEntity;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin;
import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The Living Harpoon (2026-12-10): the weapon form the Whalesong Scrimshaw gives the Living Staff, flicked out with G
 * whatever Temper is set at the Staff Cradle. Two-handed; its swings are weapon-art moves ({@link LivingHarpoonArtRules}),
 * its sneak-use is the Cradle Temper's guard, and its use draws and throws the chained head ({@link HarpoonHeads}). It is a
 * plain weapon (the owner, 2026-12-11): it shares the Spear's style of moveset and none of Lux's states, so its hits,
 * struck or thrown, carry no Temper whatever the Cradle holds ({@link TemperWeaponHelper#getWeaponTemper} is empty).
 */
public class LivingHarpoonItem extends LivingToolItem implements WeaponArtItem, TakesBothHands {
	public LivingHarpoonItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -2.4f, null, tier, builderIn);
	}

	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingHarpoonArtRules.MOVESET;
	}

	/** The long shaft is held in both hands, always. */
	@Override
	public boolean takesBothHands(ItemStack stack) {
		return true;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.SPEAR;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return FormGuard.useDuration(entity, FormGuard.USE_TICKS);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		return true;
	}

	/**
	 * Sneak and use is the Cradle Temper's guard, also while the head is out. Otherwise, with the head out, use drags in
	 * the body it holds ({@link HarpoonHeads#pull}); with it home, use draws the throw, as a trident.
	 */
	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		InteractionResultHolder<ItemStack> guard = FormGuard.use(level, player, hand);
		if (guard != null) return guard;
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		if (HarpoonHeads.headOf(player) != null) {
			if (player instanceof ServerPlayer server) HarpoonHeads.pull(server);
			return InteractionResultHolder.consume(stack);
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	/** Release throws the head once the draw has been held long enough; a guard has nothing to release. */
	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		if (FormGuard.release(entity)) return;
		int drawn = getUseDuration(stack, entity) - timeLeft;
		if (drawn >= HarpoonRules.MIN_DRAW_TICKS && entity instanceof ServerPlayer server) {
			HarpoonHeads.throwHead(server, 1.0F);
		}
	}

	/** While the head is out the attack button reels it home and no stroke starts. */
	@Override
	public boolean claimsPress(ServerPlayer player, ItemStack stack) {
		return HarpoonHeads.recall(player);
	}

	@Override
	public boolean wouldClaimPress(Player player, ItemStack stack) {
		return HarpoonHeads.headOf(player) != null;
	}

	/** A stroke that lands on a Mnemonic Whale, aimed or not, is the whale sin. */
	@Override
	public void struck(ServerPlayer player, ItemStack stack, LivingEntity target) {
		if (target instanceof MnemonicWhaleEntity) WhaleSin.commit(player);
	}
}
