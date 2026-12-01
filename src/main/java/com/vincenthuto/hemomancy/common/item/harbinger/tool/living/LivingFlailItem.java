package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.entity.projectile.LivingFlailHeadProjectileEntity;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class LivingFlailItem extends LivingToolItem implements WeaponArtItem {
	public static final double CHARGING_MOVEMENT_SCALE = LivingFlailRules.CHARGING_MOVEMENT_SCALE;
	private static final ParticleColor ICE_BLUE = new ParticleColor(95, 205, 255);

	public LivingFlailItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -2.9f, EnumBloodTemper.CONGEATIO, tier, builderIn);
	}

	/** Its swings are weapon-art moves (stage 2, 2026-11-30): a smash and a sweep in hand, nothing while the head is thrown. */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingFlailArtRules.moveset(LivingFlailDeployment.isDeployed(stack));
	}

	/** The smash lands with the head's own thud. */
	@Override
	public void strikeOpened(ServerPlayer player, ItemStack stack, WeaponMove move) {
		if (move != LivingFlailArtRules.OVERHAND_SMASH) return;
		player.level().playSound(null, player.blockPosition(), SoundInit.ITEM_LIVING_FLAIL_IMPACT.get(), SoundSource.PLAYERS,
				0.45F, 1.1F + player.getRandom().nextFloat() * 0.1F);
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, attacker)) {
			return true;
		}
		return true;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.NONE;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 72000;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		InteractionResultHolder<ItemStack> guard = FormGuard.use(level, player, hand);
		if (guard != null) return guard;
		ItemStack stack = player.getItemInHand(hand);
		if (LivingFlailDeployment.isDeployed(stack)) return InteractionResultHolder.fail(stack);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
		if (FormGuard.tick(living)) return;
		if (!(living instanceof Player player) || LivingFlailDeployment.isDeployed(stack)) {
			living.releaseUsingItem();
			return;
		}
		Vec3 movement = player.getDeltaMovement();
		player.setDeltaMovement(movement.x * CHARGING_MOVEMENT_SCALE, movement.y,
				movement.z * CHARGING_MOVEMENT_SCALE);
		int usedTicks = getUseDuration(stack, living) - remainingUseDuration;
		if (!level.isClientSide && LivingFlailRules.shouldPlayMaximumCue(usedTicks)) {
			level.playSound(null, player.blockPosition(), SoundInit.ITEM_LIVING_FLAIL_CHARGE_FULL.get(), SoundSource.PLAYERS,
					1.25F, 1.0F);
			if (level instanceof ServerLevel server) {
				server.sendParticles(HemoParticleData.glow(ICE_BLUE), player.getX(),
						player.getEyeY() - 0.35D, player.getZ(), 18, 0.45D, 0.25D, 0.45D, 0.04D);
			}
		}
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
		if (FormGuard.release(living)) return;
		if (!(living instanceof Player player) || level.isClientSide) return;
		InteractionHand hand = player.getUsedItemHand();
		if (player.getItemInHand(hand) != stack || LivingFlailDeployment.isDeployed(stack)) return;
		int usedTicks = getUseDuration(stack, living) - timeLeft;
		if (!LivingFlailRules.mayFire(usedTicks)) return;
		float charge = LivingFlailRules.charge(usedTicks);
		LivingFlailHeadProjectileEntity projectile = new LivingFlailHeadProjectileEntity(level, player);
		projectile.configure(charge, hand, EnumBloodTemper.CONGEATIO,
				TemperWeaponHelper.getWeaponSecondaryTemper(stack).orElse(null));
		Vec3 look = player.getLookAngle().normalize();
		double angle = LivingFlailRules.orbitAngle(usedTicks, 0.0F);
		HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
		LivingFlailRules.LaunchGeometry geometry = LivingFlailRules.launchGeometry(look, angle,
				arm == HumanoidArm.RIGHT);
		Vec3 start = player.getEyePosition().add(geometry.offset());
		projectile.setPos(start);
		Vec3 launch = LivingFlailRules.launchDirection(look, geometry.tangent(), charge)
				.scale(LivingFlailRules.launchSpeed(charge));
		projectile.setDeltaMovement(launch);
		projectile.setYRot((float) (Math.atan2(launch.x, launch.z) * 180.0D / Math.PI));
		projectile.setXRot((float) (Math.atan2(launch.y, launch.horizontalDistance()) * 180.0D / Math.PI));
		LivingFlailDeployment.markDeployed(stack, projectile.getDeploymentId());
		if (!level.addFreshEntity(projectile)) {
			LivingFlailDeployment.clear(stack, projectile.getDeploymentId());
			return;
		}
		level.playSound(null, player.blockPosition(), SoundInit.ITEM_LIVING_FLAIL_LAUNCH.get(), SoundSource.PLAYERS,
				0.9F, 0.95F + player.getRandom().nextFloat() * 0.1F);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
			TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("item.hemomancy.living_flail.charge"));
		tooltip.add(Component.translatable("item.hemomancy.living_flail.release"));
	}

}

