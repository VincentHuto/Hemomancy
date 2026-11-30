package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class LivingAxeItem extends LivingToolItem {
	/** Reserve-protected (F-15): a dormant volume pays nothing, and a short one loses the weapon without paying. */
	private static final BloodAccounting.Source BLOOD_PRICE = BloodAccounting.Source.of("living_axe", Category.TOOL, true);

	public static String TAG_STATE = "state";

	public LivingAxeItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -3.0f, EnumBloodTemper.FERRIC, BlockTags.MINEABLE_WITH_AXE, tier, builderIn);
	}

	/** Whether the axe is unleashed (its heavy, the use, toggles it): its swings then rip needles out (the finisher). */
	public static boolean isUnleashed(ItemStack stack) {
		return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG_STATE);
	}

	/** The axe digs: it follows the Staff's ring tier and pays blood per block (Track 8). */
	@Override
	public boolean digs() {
		return true;
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		super.appendHoverText(stack, context, tooltip, flagIn);
		if (stack.has(DataComponents.CUSTOM_DATA)) {
			if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG_STATE)) {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_axe.state_unleashed").withStyle(ChatFormatting.RED));
			} else {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_axe.state_tame").withStyle(ChatFormatting.GRAY));
			}
		}
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, attacker)) {
			return true;
		}
		if (stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG_STATE)) {
			attacker.heal(this.getLivingAttackDamage() / 2);
			if (!attacker.level().isClientSide && attacker instanceof Player playerIn) {
				IBloodVolume playerVolume = HemoCapabilityAccess.getBloodVolume(playerIn)
						;
				float damageMod = this.getLivingAttackDamage() * 75f;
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
		}
		return true;
	}

	@Override
	public boolean onEntitySwing(ItemStack stack, LivingEntity entity) {
		if (entity instanceof Player) {
			Player player = (Player) entity;
			if (stack.getItem() instanceof LivingAxeItem) {
				CompoundTag compound = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
				if (compound.getBoolean(TAG_STATE)) {
					if (player.onGround()) {

//						player.knockback(2F, Mth.sin(player.getXRot() * ((float) Math.PI / 180F)),
//								(-Mth.cos(player.getXRot() * ((float) Math.PI / 180F))));
						List<Entity> targets = player.level().getEntities(player, player.getBoundingBox().inflate(3.0));
						if (player.level() instanceof ServerLevel serverLevel) {
							Vec3 pos = player.position();
							PacketHandler.sendLivingToolBreakParticles(pos, ParticleColor.BLOOD, 64f, serverLevel);
						}
						if (targets.size() > 0) {

							for (Entity target : targets) {
								if (target instanceof LivingEntity) {
									LivingEntity livingTarget = (LivingEntity) target;
									float dam = 3f / targets.size();
										livingTarget.hurt(TemperWeaponHelper.createWeaponDamageSource(livingTarget, player), dam);
								}
							}
						}
					}
				}
			}

		}
		return super.onEntitySwing(stack, entity);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
		InteractionResultHolder<ItemStack> guard = FormGuard.use(worldIn, playerIn, handIn);
		if (guard != null) return guard;
		ItemStack stack = playerIn.getMainHandItem();
		if (stack.getItem() instanceof LivingAxeItem) {
			CompoundTag compound = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
			if (!compound.getBoolean(TAG_STATE)) {
				playerIn.playSound(SoundInit.ITEM_LIVING_WEAPON_WAKE.get(), 0.40f, 1F);
				compound.putBoolean(TAG_STATE, !compound.getBoolean(TAG_STATE));
			} else {
				playerIn.playSound(SoundInit.ITEM_LIVING_WEAPON_REST.get(), 0.40f, 1F);
				compound.putBoolean(TAG_STATE, !compound.getBoolean(TAG_STATE));
			}
			stack.set(DataComponents.CUSTOM_DATA, CustomData.of(compound));
		}
		return super.use(worldIn, playerIn, handIn);
	}
}

