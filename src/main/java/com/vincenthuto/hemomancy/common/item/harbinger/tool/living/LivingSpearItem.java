package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.entity.projectile.DirectedBloodOrbEntity;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import com.vincenthuto.hutoslib.math.Vector3;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Living Spear, Lux's form. Its swings are weapon-art moves ({@link LivingSpearArtRules}) and it always takes both
 * hands; its use is still the Illuminated lunge (hold, release) and its sneak-use the Temper's guard.
 */
public class LivingSpearItem extends LivingToolItem implements WeaponArtItem, TakesBothHands {

	public static final String TAG_LUX_CHARGE = "LuxChargeDamage";

	public LivingSpearItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -2.3f, EnumBloodTemper.LUX, tier, builderIn);
	}

	/** Thrusts down the look and a sweep of the haft (weapon arts, 2026-11-30). */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingSpearArtRules.MOVESET;
	}

	/** The long haft is held in both hands, always. */
	@Override
	public boolean takesBothHands(ItemStack stack) {
		return true;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.SPEAR;
	}

	/** The riptide's charge, or as long as the button is held while the use is the guard (blood moveset, stage 3). */
	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return FormGuard.useDuration(entity, 72000 / 2);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		return true;
	}

	public static float getLuxCharge(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		return data == null ? 0.0F : Mth.clamp(data.copyTag().getFloat(TAG_LUX_CHARGE),
				0.0F, LivingSpearLuxRules.DAMAGE_THRESHOLD);
	}

	public static void setLuxCharge(ItemStack stack, float charge) {
		CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		tag.putFloat(TAG_LUX_CHARGE, Mth.clamp(charge, 0.0F, LivingSpearLuxRules.DAMAGE_THRESHOLD));
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	@Override
	public void releaseUsing(ItemStack stack, Level worldIn, LivingEntity entityLiving, int timeLeft) {
		if (FormGuard.release(entityLiving)) return;
		int i = this.getUseDuration(stack, entityLiving) - timeLeft;
		if (i >= 10) {
			if (entityLiving instanceof Player player) {

				float f7 = player.getYRot();
				float f = player.getXRot();
				float f1 = -Mth.sin(f7 * ((float) Math.PI / 180F)) * Mth.cos(f * ((float) Math.PI / 180F));
				float f2 = -Mth.sin(f * ((float) Math.PI / 180F));
				float f3 = Mth.cos(f7 * ((float) Math.PI / 180F)) * Mth.cos(f * ((float) Math.PI / 180F));
				float f4 = Mth.sqrt(f1 * f1 + f2 * f2 + f3 * f3);
				float f5 = 3.0F * ((1.0F + 3) / 4.0F);
				f1 = f1 * (f5 / f4);
				f2 = f2 * (f5 / f4);
				f3 = f3 * (f5 / f4);
				player.push(f1, f2, f3);
				// A new lunge, which passes through lit bodies (LivingSpearLunge, weapon forms in the moveset).
				LivingSpearLunge.begin(player);
				player.startAutoSpinAttack(20, this.getLivingAttackDamage(), stack);
				if (player.onGround()) {
					player.move(MoverType.SELF, new Vec3(0.0D, 1.1999999F, 0.0D));
				}
				worldIn.playSound(null, player, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 1.0F, 1.0F);

				Vec3 pos = player.position();
				if (player.level() instanceof ServerLevel serverLevel) {
					PacketHandler.sendLivingToolBreakParticles(pos, ParticleColor.BLOOD, 64f, serverLevel);
				}

			}

			if (entityLiving instanceof Player player) {
				player.awardStat(Stats.ITEM_USED.get(this));
			}
		}
	}

	public void summonDirectedOrb(Level worldIn, Player playerIn) {
		DirectedBloodOrbEntity miss = new DirectedBloodOrbEntity(playerIn, false);
		Vector3 vec = Vector3.fromEntityCenter(playerIn);
		miss.setPos(vec.x - 0.5, vec.y + 1, vec.z - 0.5);
		miss.shootFromRotation(playerIn, playerIn.getXRot(), playerIn.getYRot(), 0.0F, 1.0F, 1.0F);
		worldIn.addFreshEntity(miss);
	}
	@Override
	public InteractionResultHolder<ItemStack> use(Level worldIn, Player playerIn, InteractionHand handIn) {
		InteractionResultHolder<ItemStack> guard = FormGuard.use(worldIn, playerIn, handIn);
		if (guard != null) return guard;
		playerIn.startUsingItem(handIn);
		return super.use(worldIn, playerIn, handIn);
	}
}

