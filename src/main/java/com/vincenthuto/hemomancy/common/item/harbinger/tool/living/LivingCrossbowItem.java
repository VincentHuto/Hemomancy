package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.google.common.collect.Lists;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.entity.projectile.GoreWoundHarpoonEntity;
import com.vincenthuto.hutoslib.client.HLTextUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

public class LivingCrossbowItem extends CrossbowItem implements IDispellable, ITemperAlignedWeapon {
	/** Reserve-protected (F-15): a dormant volume pays nothing, and a short one loses the weapon without paying. */
	private static final BloodAccounting.Source BLOOD_PRICE = BloodAccounting.Source.of("living_crossbow", Category.TOOL, true);
	private static final EnumBloodTemper WEAPON_TEMPER = EnumBloodTemper.DUCTILIS;

	private static void addChargedProjectile(ItemStack crossbow, ItemStack projectile, HolderLookup.Provider registryAccess) {
		CompoundTag CompoundTag = crossbow.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		ListTag listnbt;
		if (CompoundTag.contains("ChargedProjectiles", 9)) {
			listnbt = CompoundTag.getList("ChargedProjectiles", 10);
		} else {
			listnbt = new ListTag();
		}

		Tag projectileTag = projectile.save(registryAccess);
		if (projectileTag instanceof CompoundTag compoundTag1) {
			listnbt.add(compoundTag1);
		}
		CompoundTag.put("ChargedProjectiles", listnbt);
		crossbow.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag));
	}

	private static void clearProjectiles(ItemStack stack) {
		net.minecraft.world.item.component.CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		if (customData != null) {
			CompoundTag CompoundTag = customData.copyTag();
			CompoundTag.put("ChargedProjectiles", new ListTag());
			CustomData.set(DataComponents.CUSTOM_DATA, stack, CompoundTag);
		}

	}

	private static AbstractArrow createArrow(Level worldIn, LivingEntity shooter, ItemStack ammo, ItemStack weaponStack) {
		ArrowItem arrowitem = (ArrowItem) (ammo.getItem() instanceof ArrowItem ? ammo.getItem() : Items.ARROW);
		AbstractArrow AbstractArrow = arrowitem.createArrow(worldIn, ammo, shooter, weaponStack);
		if (shooter instanceof Player) {
			AbstractArrow.setCritArrow(true);
		}

		AbstractArrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);

		return AbstractArrow;
	}

	private static void fireProjectile(Level worldIn, LivingEntity shooter, InteractionHand handIn, ItemStack crossbow,
			ItemStack projectile, float soundPitch, boolean isCreativeMode, float velocity, float inaccuracy,
			float projectileAngle) {
		if (!worldIn.isClientSide) {
			boolean restoredStaffForm = false;
			boolean flag = projectile.getItem() == Items.FIREWORK_ROCKET;
			Projectile Projectile;
			if (flag) {
				Projectile = new FireworkRocketEntity(worldIn, projectile, shooter, shooter.getX(),
						shooter.getEyeY() - 0.15F, shooter.getZ(), true);
			} else {
				Projectile = createArrow(worldIn, shooter, projectile, crossbow);
				if (Projectile instanceof GoreWoundHarpoonEntity harpoon) {
					harpoon.setReturnPolicy(isCreativeMode, projectileAngle != 0.0F);
				}
				if (isCreativeMode || projectileAngle != 0.0F) {
					((AbstractArrow) Projectile).pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
				}
			}

			if (!(shooter instanceof CrossbowAttackMob)) {
				Vec3 vec31 = shooter.getUpVector(1.0F);
	            Quaternionf quaternionf = (new Quaternionf()).setAngleAxis((double)(projectileAngle * ((float)Math.PI / 180F)), vec31.x, vec31.y, vec31.z);
	            Vec3 vec3 = shooter.getViewVector(1.0F);
	            Vector3f vector3f = vec3.toVector3f().rotate(quaternionf);
				Projectile.shoot(vector3f.x(), vector3f.y(), vector3f.z(), velocity, inaccuracy);
			} else {
				Projectile.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot() + projectileAngle, 0.0F,
						velocity, inaccuracy);
			}
			if (!isCreativeMode && projectile.getItem() == ItemInit.blood_bolt.get()) {
				if (shooter.level().random.nextBoolean()) {
					if (shooter instanceof Player) {
						Player playerIn = (Player) shooter;
						IBloodVolume playerVolume = HemoCapabilityAccess.getBloodVolume(playerIn)
								;
						float damageMod = 50f;
						if (!playerVolume.isActive()) {
							// A dormant volume owes the bolt nothing.
						} else if (BloodAccounting.canPayInFull(playerIn, damageMod, BLOOD_PRICE)) {
							BloodAccounting.pay(playerIn, damageMod, BLOOD_PRICE);
						} else {
							restoredStaffForm = LivingStaffWeaponFormHelper.restoreStaffAfterBloodFailure(crossbow, shooter, handIn);
							if (!restoredStaffForm) {
								crossbow.hurtAndBreak(2050, shooter,
										handIn == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
							}
						}

					}
				}
			}
			if (!restoredStaffForm) {
				crossbow.hurtAndBreak(flag ? 3 : 1, shooter,
						handIn == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
			}
			worldIn.addFreshEntity(Projectile);
			worldIn.playSound((Player) null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundInit.ITEM_LIVING_CROSSBOW_SHOOT.get(),
					SoundSource.PLAYERS, 1.0F, soundPitch);
		}
	}

	public static void fireProjectiles(Level worldIn, LivingEntity shooter, InteractionHand handIn, ItemStack stack,
			float velocityIn, float inaccuracyIn) {
		List<ItemStack> list = getChargedProjectiles(stack, worldIn.registryAccess());
		// Consume the volley before a blood failure can restore and save the staff.
		clearProjectiles(stack);
		setCharged(stack, false);
		float[] afloat = getRandomSoundPitches(shooter.getRandom());

		for (int i = 0; i < list.size(); ++i) {
			ItemStack itemstack = list.get(i);
			boolean flag = shooter instanceof Player && ((Player) shooter).getAbilities().instabuild;
			if (!itemstack.isEmpty()) {
				if (i == 0) {
					fireProjectile(worldIn, shooter, handIn, stack, itemstack, afloat[i], flag, velocityIn,
							inaccuracyIn, 0.0F);
				} else if (i == 1) {
					fireProjectile(worldIn, shooter, handIn, stack, itemstack, afloat[i], flag, velocityIn,
							inaccuracyIn, -10.0F);
				} else if (i == 2) {
					fireProjectile(worldIn, shooter, handIn, stack, itemstack, afloat[i], flag, velocityIn,
							inaccuracyIn, 10.0F);
				}
			}
		}

		fireProjectilesAfter(worldIn, shooter, stack);
	}

	/**
	 * Called after {@plainlink #fireProjectiles} to clear the charged projectile
	 * and to update the player advancements.
	 */

	private static void fireProjectilesAfter(Level worldIn, LivingEntity shooter, ItemStack stack) {
		if (shooter instanceof ServerPlayer) {
			ServerPlayer serverplayerentity = (ServerPlayer) shooter;
			if (!worldIn.isClientSide) {
				CriteriaTriggers.SHOT_CROSSBOW.trigger(serverplayerentity, stack);
			}

			serverplayerentity.awardStat(Stats.ITEM_USED.get(stack.getItem()));
		}

		clearProjectiles(stack);
	}

	private static float getCharge(int useTime, ItemStack stack) {
		float f = (float) useTime / (float) getChargeTime(stack);
		if (f > 1.0F) {
			f = 1.0F;
		}

		return f;
	}

	private static List<ItemStack> getChargedProjectiles(ItemStack stack, HolderLookup.Provider registryAccess) {
		List<ItemStack> list = Lists.newArrayList();
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		if (customData != null) {
			CompoundTag CompoundTag = customData.copyTag();
			if (CompoundTag.contains("ChargedProjectiles", 9)) {
				ListTag listnbt = CompoundTag.getList("ChargedProjectiles", 10);
				if (listnbt != null) {
					for (int i = 0; i < listnbt.size(); ++i) {
						CompoundTag CompoundTag1 = listnbt.getCompound(i);
						list.add(ItemStack.parseOptional(registryAccess, CompoundTag1));
					}
				}
			}
		}

		return list;
	}

	/**
	 * The time the crossbow must be used to reload it
	 */

	public static int getChargeTime(ItemStack stack) {
		return 25;
	}

	public static int getChargeTime(ItemStack stack, HolderLookup.Provider registryAccess) {
		int i = getItemEnchantmentLevel(registryAccess, Enchantments.QUICK_CHARGE, stack);
		return i == 0 ? 25 : 25 - 5 * i;
	}

	private static int getItemEnchantmentLevel(HolderLookup.Provider registryAccess, ResourceKey<Enchantment> enchantmentKey,
			ItemStack stack) {
		return registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
				.get(enchantmentKey)
				.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack))
				.orElse(0);
	}

	private static float getRandomSoundPitch(boolean flagIn) {
		float f = flagIn ? 0.63F : 0.43F;
		Random random = new Random();
		return 1.0F / (random.nextFloat() * 0.5F + 1.8F) + f;
	}

	private static float[] getRandomSoundPitches(RandomSource randomSource) {
		boolean flag = randomSource.nextBoolean();
		return new float[] { 1.0F, getRandomSoundPitch(flag), getRandomSoundPitch(!flag) };
	}

	private static float getShootingPower(ItemStack p_220013_0_) {
		return p_220013_0_.getItem() == Items.CROSSBOW && hasChargedProjectile(p_220013_0_, Items.FIREWORK_ROCKET)
				? 1.6F
				: 3.15F;
	}

	private static boolean hasAmmo(LivingEntity entityIn, ItemStack stack) {
		int i = getItemEnchantmentLevel(entityIn.level().registryAccess(), Enchantments.MULTISHOT, stack);
		int j = i == 0 ? 1 : 3;
		boolean flag = entityIn instanceof Player && ((Player) entityIn).getAbilities().instabuild;
		ItemStack itemstack = entityIn.getProjectile(stack);
		if (flag) {
			itemstack = creativeProjectile(itemstack);
		}
		ItemStack itemstack1 = itemstack.copy();

		for (int k = 0; k < j; ++k) {
			if (k > 0) {
				itemstack = itemstack1.copy();
			}
			if (itemstack.isEmpty()) {
				if (flag) {
					itemstack = new ItemStack(ItemInit.blood_bolt.get());
					itemstack1 = itemstack.copy();
				} else {
					Player playerIn = (Player) entityIn;
					IBloodVolume playerVolume = HemoCapabilityAccess.getBloodVolume(playerIn)
							;
					if (playerVolume.getBloodVolume() >= 0) {
						itemstack = new ItemStack(ItemInit.blood_bolt.get());
						itemstack1 = itemstack.copy();
					}
				}
			}
			if (!loadProjectile(entityIn, stack, itemstack, k > 0, flag)) {
				return false;
			}
		}

		return true;
	}

	private static ItemStack creativeProjectile(ItemStack projectile) {
		if (projectile.isEmpty() || projectile.getItem() == Items.ARROW) {
			return new ItemStack(ItemInit.blood_bolt.get());
		}
		return projectile;
	}

	public static boolean hasChargedProjectile(ItemStack stack, Item ammoItem) {
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		if (customData == null) {
			return false;
		}
		CompoundTag tag = customData.copyTag();
		if (!tag.contains("ChargedProjectiles", 9)) {
			return false;
		}
		String itemId = BuiltInRegistries.ITEM.getKey(ammoItem).toString();
		ListTag listnbt = tag.getList("ChargedProjectiles", 10);
		for (int i = 0; i < listnbt.size(); ++i) {
			if (itemId.equals(listnbt.getCompound(i).getString("id"))) {
				return true;
			}
		}
		return false;
	}

	public static boolean isCharged(ItemStack stack) {
		CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
		return customData != null && customData.copyTag().getBoolean("Charged");
	}

	private static boolean loadProjectile(LivingEntity p_220023_0_, ItemStack stack, ItemStack p_220023_2_,
			boolean p_220023_3_, boolean p_220023_4_) {
		if (p_220023_2_.isEmpty()) {
			return false;
		} else {
			boolean flag = p_220023_4_ && p_220023_2_.getItem() instanceof ArrowItem;
			ItemStack itemstack;
			if (!flag && !p_220023_4_ && !p_220023_3_) {
				itemstack = p_220023_2_.split(1);
				if (p_220023_2_.isEmpty() && p_220023_0_ instanceof Player) {
					((Player) p_220023_0_).getInventory().removeItem(p_220023_2_);
				}
			} else {
				itemstack = p_220023_2_.copy();
			}
			addChargedProjectile(stack, itemstack, p_220023_0_.level().registryAccess());
			return true;
		}
	}

	public static void setCharged(ItemStack stack, boolean chargedIn) {
		CompoundTag CompoundTag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		CompoundTag.putBoolean("Charged", chargedIn);
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag));
	}

	private boolean isLoadingStart = false;

	private boolean isLoadingMiddle = false;

	public LivingCrossbowItem(Item.Properties propertiesIn) {
		super(propertiesIn.stacksTo(1).durability(2048));
	}

	/**
	 * allows items to add custom lines of information to the mouseover description
	 */
	@OnlyIn(Dist.CLIENT)
	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flagIn) {
		TemperWeaponHelper.appendTemperTooltip(stack, tooltip);
		tooltip.add(Component.translatable("tooltip.hemomancy.living_crossbow.blood_bolt_50_chance_of_50").withStyle(ChatFormatting.DARK_RED));
		List<ItemStack> list = getChargedProjectiles(stack, context.registries());
		if (isCharged(stack) && !list.isEmpty()) {
			ItemStack itemstack = list.get(0);
			tooltip.add((Component.translatable("tooltip.hemomancy.living_crossbow.item_minecraft_crossbow_projectile")).append(" ")
					.append(itemstack.getDisplayName()));
			if (flagIn.isAdvanced() && itemstack.getItem() == Items.FIREWORK_ROCKET) {
				List<Component> list1 = Lists.newArrayList();
				Items.FIREWORK_ROCKET.appendHoverText(itemstack, context, list1, flagIn);
				if (!list1.isEmpty()) {
					for (int i = 0; i < list1.size(); ++i) {
						list1.set(i, (Component.literal("  ")).append(list1.get(i)).withStyle(ChatFormatting.GRAY));
					}

					tooltip.addAll(list1);
				}
			}

		}
	}

	@Override
	public Predicate<ItemStack> getAllSupportedProjectiles() {
		return ARROW_ONLY;
	}

	@Override
	public int getDefaultProjectileRange() {
		return 8;
	}

	@Override
	public int getEntityLifespan(ItemStack itemStack, Level world) {
		return 0;
	}

	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	@Override
	@OnlyIn(Dist.CLIENT)
	public Component getName(ItemStack stack) {
		return Component
				.literal(HLTextUtils.stringToBloody(
						HLTextUtils.convertInitToLang(HLTextUtils.getItemRegistryName(stack.getItem()))))
				.withStyle(ChatFormatting.DARK_RED);
	}

	private SoundEvent getSoundEvent(int enchantmentLevel) {
		switch (enchantmentLevel) {
		case 1:
			return SoundEvents.CROSSBOW_QUICK_CHARGE_1.value();
		case 2:
			return SoundEvents.CROSSBOW_QUICK_CHARGE_2.value();
		case 3:
			return SoundEvents.CROSSBOW_QUICK_CHARGE_3.value();
		default:
			return SoundEvents.CROSSBOW_LOADING_START.value();
		}
	}

	@Override
	public Predicate<ItemStack> getSupportedHeldProjectiles() {
		return ARROW_OR_FIREWORK;
	}

	/**
	 * returns the action that specifies what animation to play when the items is
	 * being used
	 */
	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	/**
	 * How long it takes to use or consume an item
	 */
	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return FormGuard.useDuration(entity, getChargeTime(stack, entity.level().registryAccess()) + 3);
	}

	/**
	 * Called as the item is being used by an entity.
	 */
	@Override
	public void onUseTick(Level worldIn, LivingEntity livingEntityIn, ItemStack stack, int count) {
		if (FormGuard.tick(livingEntityIn)) return;
		if (!worldIn.isClientSide) {
			int i = getItemEnchantmentLevel(worldIn.registryAccess(), Enchantments.QUICK_CHARGE, stack);
			SoundEvent soundevent = this.getSoundEvent(i);
			SoundEvent soundevent1 = i == 0 ? SoundEvents.CROSSBOW_LOADING_MIDDLE.value() : null;
			float f = (float) (this.getUseDuration(stack, livingEntityIn) - count)
					/ (float) getChargeTime(stack, worldIn.registryAccess());
			if (f < 0.2F) {
				this.isLoadingStart = false;
				this.isLoadingMiddle = false;
			}

			if (f >= 0.2F && !this.isLoadingStart) {
				this.isLoadingStart = true;
				worldIn.playSound((Player) null, livingEntityIn.getX(), livingEntityIn.getY(), livingEntityIn.getZ(),
						soundevent, SoundSource.PLAYERS, 0.5F, 1.0F);
			}

			if (f >= 0.5F && soundevent1 != null && !this.isLoadingMiddle) {
				this.isLoadingMiddle = true;
				worldIn.playSound((Player) null, livingEntityIn.getX(), livingEntityIn.getY(), livingEntityIn.getZ(),
						soundevent1, SoundSource.PLAYERS, 0.5F, 1.0F);
			}
		}

	}

	@Override
	public void releaseUsing(ItemStack stack, Level worldIn, LivingEntity entityLiving, int timeLeft) {
		if (FormGuard.release(entityLiving)) return;
		int i = this.getUseDuration(stack, entityLiving) - timeLeft;
		float f = getCharge(i, stack, entityLiving.level().registryAccess());

		if (f >= 1.0F && !isCharged(stack) && hasAmmo(entityLiving, stack)) {

			setCharged(stack, true);
			SoundSource soundcategory = entityLiving instanceof Player ? SoundSource.PLAYERS : SoundSource.HOSTILE;
			worldIn.playSound((Player) null, entityLiving.getX(), entityLiving.getY(), entityLiving.getZ(),
					SoundEvents.CROSSBOW_LOADING_END.value(), soundcategory, 1.0F,
					1.0F / (worldIn.random.nextFloat() * 0.5F + 1.0F) + 0.2F);
		}

	}

	private static float getCharge(int useTime, ItemStack stack, HolderLookup.Provider registryAccess) {
		float f = (float) useTime / (float) getChargeTime(stack, registryAccess);
		if (f > 1.0F) {
			f = 1.0F;
		}

		return f;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
		// A weapon form with no sneak-use of its own guards on sneak and use (blood moveset, stage 3).
		InteractionResultHolder<ItemStack> guard = FormGuard.use(worldIn, playerIn, handIn);
		if (guard != null) return guard;
		ItemStack itemstack = playerIn.getItemInHand(handIn);
		if (isCharged(itemstack)) {
			fireProjectiles(worldIn, playerIn, handIn, itemstack, getShootingPower(itemstack), 1.0F);
			setCharged(itemstack, false);
			return InteractionResultHolder.consume(itemstack);
		} else if (!playerIn.getProjectile(itemstack).isEmpty()) {
			if (!isCharged(itemstack)) {
				this.isLoadingStart = false;
				this.isLoadingMiddle = false;
				playerIn.startUsingItem(handIn);
			}
			return InteractionResultHolder.consume(itemstack);
		} else {
			IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(playerIn)
					;
			double vol = volume.getBloodVolume();
			if (vol >= 0) {
				if (!isCharged(itemstack)) {
					this.isLoadingStart = false;
					this.isLoadingMiddle = false;
					playerIn.startUsingItem(handIn);
				}
				return InteractionResultHolder.consume(itemstack);

			} else {
				return InteractionResultHolder.fail(itemstack);

			}
		}
	}

	@Override
	public void onStopUsing(ItemStack stack, LivingEntity entity, int count) {
		super.onStopUsing(stack, entity, count);
		FormGuard.stop(entity);
	}

	@Override
	public boolean useOnRelease(ItemStack stack) {
		return true;
	}

	@Override
	public EnumBloodTemper hemomancy$getWeaponTemper() {
		return WEAPON_TEMPER;
	}
}
