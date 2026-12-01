package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PlayerAnimationKind;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class LivingTorchItem extends LivingToolItem implements WeaponArtItem {
	private static final BloodAccounting.Source BREATH = BloodAccounting.Source.of("living_torch_breath", Category.TOOL, false);
	/**
	 * The bodies each breath has reached, by breather: a body flares only on the first pulse of a breath to reach it
	 * (the finisher, {@link LivingTorchBreathRules#flares}). Session state: a breath starts it, its end forgets it, and
	 * {@code TransientServerStateEvents} clears it with the server.
	 */
	private static final Map<UUID, Set<UUID>> REACHED = new HashMap<>();
	public LivingTorchItem(float speedIn, float attackDamageIn, Tier tier, Properties builderIn) {
		super(speedIn, attackDamageIn, -2.1f, EnumBloodTemper.FLAMMEUS, tier, builderIn);
	}

	/**
	 * Its swings are weapon-art moves (stage 2, 2026-11-30): a jab and a swung brand. Use stays the breath, which the
	 * moveset leaves alone (no heavy or channel).
	 */
	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return LivingTorchArtRules.MOVESET;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		super.hurtEnemy(stack, target, attacker);
		if (LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, attacker)) {
			return true;
		}
		if (!attacker.level().isClientSide) {
			attacker.level().playSound(null, target.blockPosition(), SoundEvents.FLINTANDSTEEL_USE,
					SoundSource.PLAYERS, 0.45f, 0.85f);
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
		IBloodVolume blood = HemoCapabilityAccess.getBloodVolume(player);
		if (!level.isClientSide && (blood == null || !blood.isActive() || isBlockingCardinalRite(player))) {
			return new InteractionResultHolder<>(InteractionResult.FAIL, stack);
		}
		player.startUsingItem(hand);
		if (!level.isClientSide) {
			REACHED.put(player.getUUID(), new HashSet<>());
			PacketHandler.syncPlayerAnimation(player, PlayerAnimationKind.LIVING_TORCH_BREATH, true, hand);
			level.playSound(null, player.blockPosition(), SoundInit.ITEM_LIVING_TORCH_WINDUP.get(),
					SoundSource.PLAYERS, 0.8F, 1.0F);
		}
		return new InteractionResultHolder<>(InteractionResult.CONSUME, stack);
	}

	@Override
	public void onUseTick(Level level, LivingEntity living, ItemStack stack, int remainingUseDuration) {
		if (FormGuard.tick(living)) return;
		if (level.isClientSide || !(living instanceof ServerPlayer player)) return;
		InteractionHand hand = player.getUsedItemHand();
		IBloodVolume blood = HemoCapabilityAccess.getBloodVolume(player);
		boolean valid = player.isUsingItem() && player.getUseItem() == stack && player.isAlive()
				&& player.getServer() != null
				&& player.getServer().getPlayerList().getPlayer(player.getUUID()) == player
				&& !LivingStaffWeaponFormHelper.wasRestoredOutOfHand(stack, player)
				&& !isBlockingCardinalRite(player)
				&& blood != null && blood.isActive();
		if (!valid) {
			stopChannel(player, hand);
			return;
		}
		int elapsed = getUseDuration(stack, living) - remainingUseDuration;
		if (elapsed == LivingTorchBreathRules.WINDUP_TICKS - 1) {
			level.playSound(null, player.blockPosition(), SoundInit.ITEM_LIVING_TORCH_BREATH_START.get(),
					SoundSource.PLAYERS, 0.7F, 1.0F);
		}
		if (!LivingTorchBreathRules.shouldDrainBlood(elapsed)) return;
		if (!LivingTorchBreathRules.canPay(blood.getBloodVolume())) {
			stopChannel(player, hand);
			return;
		}
		BloodAccounting.pay(player, LivingTorchBreathRules.BLOOD_COST_PER_TICK, BREATH);
		if (LivingTorchBreathRules.isDamagePulse(elapsed)) damageCone(player);
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity living, int timeLeft) {
		if (FormGuard.release(living)) return;
		if (!level.isClientSide && living instanceof ServerPlayer player) {
			stopChannel(player, player.getUsedItemHand());
		}
	}

	public static void stopChannel(ServerPlayer player, InteractionHand hand) {
		forget(player);
		PacketHandler.syncPlayerAnimation(player, PlayerAnimationKind.LIVING_TORCH_BREATH, false, hand);
		player.stopUsingItem();
	}

	private static void damageCone(ServerPlayer player) {
        var hit = com.vincenthuto.hemomancy.common.damage.SchoolDamage.weaponContext(player, player.getUseItem());
        try (var scope = com.vincenthuto.hemomancy.common.damage.SchoolDamage.scope(hit, player)) {

		Vec3 origin = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		AABB bounds = new AABB(origin, origin).inflate(LivingTorchBreathRules.RANGE);
		Set<Integer> hitThisPulse = new HashSet<>();
		Set<UUID> reached = REACHED.computeIfAbsent(player.getUUID(), ignored -> new HashSet<>());
		for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, bounds,
				candidate -> candidate != player && candidate.isAlive()
						&& player.canAttack(candidate) && !candidate.isAlliedTo(player)
						&& !player.isAlliedTo(candidate))) {
			Vec3 aim = target.getBoundingBox().getCenter();
			boolean alreadyHit = !hitThisPulse.add(target.getId());
			if (!LivingTorchBreathRules.isInsideCone(origin.x, origin.y, origin.z,
					look.x, look.y, look.z, aim.x, aim.y, aim.z)
					|| !LivingTorchBreathRules.canHitCandidate(player.hasLineOfSight(target), true, alreadyHit)) continue;
			boolean firstReach = reached.add(target.getUUID());
			if (hit != null && LivingTorchBreathRules.flares(firstReach,
					com.vincenthuto.hemomancy.common.damage.SchoolStates.has(target,
							com.vincenthuto.hemomancy.common.damage.SchoolState.SEARING))) {
				// The finisher: this pulse carries the flare, which spends the Searing and lays none of its own.
				try (var flare = com.vincenthuto.hemomancy.common.damage.SchoolDamage.scope(flareContext(hit), player)) {
					target.hurt(HemoDamageTypes.livingTorchBreath(player.level(), player),
							LivingTorchBreathRules.DAMAGE_PER_PULSE);
				}
				continue;
			}
			target.hurt(HemoDamageTypes.livingTorchBreath(player.level(), player),
                    LivingTorchBreathRules.DAMAGE_PER_PULSE);
		}

        }
    }

	/** A flaring pulse's hit: the breath's own, as a new attack under the flare's ability that spends its state. */
	private static com.vincenthuto.hemomancy.common.damage.SchoolHitContext flareContext(
			com.vincenthuto.hemomancy.common.damage.SchoolHitContext breath) {
		return new com.vincenthuto.hemomancy.common.damage.SchoolHitContext(
				com.vincenthuto.hemomancy.Hemomancy.rloc(LivingTorchBreathRules.FLARE_ABILITY), breath.primary(),
				breath.secondary(), breath.owner(), breath.direct(), UUID.randomUUID(),
				com.vincenthuto.hemomancy.common.damage.SchoolHitContext.Kind.DIRECT,
				com.vincenthuto.hemomancy.common.damage.SchoolHitContext.Role.EXPLOIT_STATE,
				breath.charge(), breath.duration(), breath.levels(), breath.strength());
	}

	/** Forgets {@code player}'s breath: it ended, or the player left. */
	public static void forget(Player player) {
		REACHED.remove(player.getUUID());
	}

	/** Called by {@code TransientServerStateEvents} when a server starts and stops. */
	public static void clearSessionState() {
		REACHED.clear();
	}

	private static boolean isBlockingCardinalRite(Player player) {
		if (!(player.level() instanceof ServerLevel server)) return false;
		ActiveCardinalRite rite = CardinalRiteSavedData.get(server).getRite(player.getUUID());
		return rite != null && rite.isStaffPlanting();
	}

}

