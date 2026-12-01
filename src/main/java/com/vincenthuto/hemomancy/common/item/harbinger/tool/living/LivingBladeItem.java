package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtStrikes;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

public class LivingBladeItem extends LivingToolItem implements WeaponArtItem {
	/** Reserve-protected (F-15): a dormant volume pays nothing, and a short one loses the weapon without paying. */
	private static final BloodAccounting.Source BLOOD_PRICE = BloodAccounting.Source.of("living_blade", Category.TOOL, true);

	public static String TAG_STATE = "state";
	/** Game time of the last toggle, which the client plays the blade's recurve from. */
	public static final String TAG_TOGGLED_AT = "toggled_at";
	public static final long NEVER_TOGGLED = Long.MIN_VALUE;

	public LivingBladeItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -2.3f, EnumBloodTemper.ANIMUS, tier, builderIn);
	}

	/** Whether the blade is in its untamed (unleashed) form. */
	public static boolean isUnleashed(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG_STATE);
	}

	/**
	 * Whether {@code owner} swings an unleashed Blade in its main hand: the Blade's rupture on three Pressure is the
	 * unleash's finisher, so a tame Blade (or a hit with no Blade in hand) never ruptures (BM-151, 2026-11-28).
	 */
	public static boolean wieldsUnleashed(@javax.annotation.Nullable net.minecraft.world.entity.Entity owner) {
		if (!(owner instanceof LivingEntity living)) return false;
		ItemStack held = living.getMainHandItem();
		return held.getItem() instanceof LivingBladeItem && isUnleashed(held);
	}

	/** Game time the blade last changed form, or {@link #NEVER_TOGGLED}. */
	public static long toggledAt(ItemStack stack) {
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		return tag.contains(TAG_TOGGLED_AT) ? tag.getLong(TAG_TOGGLED_AT) : NEVER_TOGGLED;
	}

	/** Its cuts are weapon-art moves (stage 2, 2026-11-30): a forehand and a backhand, longer and heavier unleashed. */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingBladeArtRules.moveset(isUnleashed(stack));
	}

	/** The tame blade's extra 5 is a flat bonus on each body it cuts; unleashed its extra wound lands once per move. */
	@Override
	public float strikeBonus(ServerPlayer player, ItemStack stack, LivingEntity target) {
		return isUnleashed(stack) ? 0 : LivingBladeArtRules.TAME_BONUS;
	}

	/** Changing form is played on the blade itself; only a new item or slot lowers and raises it. */
	@Override
	public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
		return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		if (stack.has(DataComponents.CUSTOM_DATA)) {
			if (stack.get(DataComponents.CUSTOM_DATA).copyTag().getBoolean(TAG_STATE)) {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blade.state_unleashed").withStyle(ChatFormatting.RED));
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blade.20_blood_damage").withStyle(ChatFormatting.RED));

			} else {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blade.state_tame").withStyle(ChatFormatting.GRAY));
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blade.5_blood_damage").withStyle(ChatFormatting.RED));

			}
		}
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, attacker)) {
			return true;
		}
		// Unleashed, the heal, the extra wound and the price answer the move once, on its first body, not once per body a cut
		// sweeps through. A player's tame extra is its strike bonus; a Will's tame Blade, which swings no weapon art, keeps
		// the old extra wound.
		if (isUnleashed(stack) && !WeaponArtStrikes.repeatHit(attacker)) {
			attacker.heal(this.getLivingAttackDamage() / 2);
			target.hurt(TemperWeaponHelper.createWeaponDamageSource(target, attacker), LivingBladeArtRules.UNLEASHED_WOUND);
			if (!attacker.level().isClientSide && attacker instanceof Player playerIn) {
				IBloodVolume playerVolume = HemoCapabilityAccess.getBloodVolume(playerIn)
						;
				float damageMod = this.getLivingAttackDamage() * LivingBladeArtRules.UNLEASHED_PRICE_PER_DAMAGE;
				if (!playerVolume.isActive()) {
					return true;
				}
				if (BloodAccounting.canPayInFull(playerIn, damageMod, BLOOD_PRICE)) {
					BloodAccounting.pay(playerIn, damageMod, BLOOD_PRICE);
				} else {
					if (!LivingStaffWeaponFormHelper.restoreStaffAfterBloodFailure(stack, attacker)) {
						crumble(stack, attacker, EquipmentSlot.MAINHAND);
					}
				}

			}
		} else if (!isUnleashed(stack) && !(attacker instanceof Player)) {
			target.hurt(TemperWeaponHelper.createWeaponDamageSource(target, attacker), LivingBladeArtRules.TAME_BONUS);
		}
		return true;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
		InteractionResultHolder<ItemStack> guard = FormGuard.use(worldIn, playerIn, handIn);
		if (guard != null) return guard;
		ItemStack stack = playerIn.getMainHandItem();
		// No toggle mid-cut: the moveset would change under a playing move (integrator's ruling, as the Axe refuses).
		if (!worldIn.isClientSide && com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService.busy(playerIn)) {
			return InteractionResultHolder.fail(stack);
		}
		if (stack.getItem() instanceof LivingBladeItem) {
			CompoundTag compound = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (!compound.getBoolean(TAG_STATE)) {
				playerIn.playSound(SoundInit.ITEM_LIVING_WEAPON_WAKE.get(), 0.40f, 1F);
				compound.putBoolean(TAG_STATE, !compound.getBoolean(TAG_STATE));
			} else {
				playerIn.playSound(SoundInit.ITEM_LIVING_WEAPON_REST.get(), 0.40f, 1F);
				compound.putBoolean(TAG_STATE, !compound.getBoolean(TAG_STATE));
			}
			compound.putLong(TAG_TOGGLED_AT, worldIn.getGameTime());
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compound));
		}
		return super.use(worldIn, playerIn, handIn);
	}
}

