package com.vincenthuto.hemomancy.common.item.unstained.tool;

import java.util.List;

import com.vincenthuto.hemomancy.common.util.ClientBridge;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.utility.PurifyingFlameEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.TakesBothHands;
import com.vincenthuto.hemomancy.common.item.TwoHandLock;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.EnumModToolTiers;
import com.vincenthuto.hemomancy.common.item.unstained.PaleHumorFlaskItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMoveset;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The People's Steeple: a late Unstained greatsword of solid pale silver with pale-blue stones and a verdigris grip,
 * after Helphen's Steeple with its colours turned round. Two modes the wielder toggles with the flick key: a one-handed
 * greatsword of slow, wide cuts, whose off hand keeps its right click; and, its hilt drawn out, a two-handed sword-spear
 * of quick thrusts, a spin and a charge, whose off hand is busy ({@link TwoHandLock}). Sneak and hold use in either mode
 * wreathes the blade in a cleansing ghost-white flame. Its swings are weapon-art moves ({@link PeoplesSteepleRules}).
 */
public class PeoplesSteepleItem extends Item implements WeaponArtItem, TakesBothHands {
	private static final int USE_TICKS = 72000;
	private static final ParticleColor IGNITION = new ParticleColor(214, 232, 255);
	/** Where down the blow's line the ground flames stand, in blocks from the wielder. */
	private static final double[] GROUND_FLAME_REACH = {1.6, 3.0, 4.4};
	/** The crackle file runs a little over three seconds. */
	private static final int FLAME_SOUND_EVERY = 64;

	public PeoplesSteepleItem(Properties properties) {
		super(properties.durability(EnumModToolTiers.UNSTAINED.getUses())
				.attributes(SwordItem.createAttributes(EnumModToolTiers.UNSTAINED, PeoplesSteepleRules.ATTACK_DAMAGE,
						PeoplesSteepleRules.ATTACK_SPEED)));
	}

	public static SteepleForm form(ItemStack stack) {
		return stack.getOrDefault(DataComponentInit.STEEPLE_FORM.get(), SteepleForm.GREATSWORD);
	}

	@Override
	public WeaponMoveset moveset(ItemStack stack) {
		return PeoplesSteepleRules.moveset(form(stack));
	}

	@Override
	public boolean takesBothHands(ItemStack stack) {
		return form(stack) == SteepleForm.SPEAR;
	}

	@Override
	public boolean togglesOnFlick(ItemStack stack) {
		return true;
	}

	@Override
	public void toggleState(ServerPlayer player, ItemStack stack) {
		SteepleForm next = form(stack).other();
		stack.set(DataComponentInit.STEEPLE_FORM.get(), next);
		play(player, next == SteepleForm.SPEAR ? SoundInit.PEOPLES_STEEPLE_EXTEND.get() : SoundInit.PEOPLES_STEEPLE_RETRACT.get());
	}

	private static void play(ServerPlayer player, SoundEvent sound) {
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, 1.0F,
				.95F + player.getRandom().nextFloat() * .1F);
	}

	@Override
	public int stateTransitionTicks(ItemStack stack) {
		return PeoplesSteepleRules.SWITCH_TICKS;
	}

	@Override
	public float strikeBonus(ServerPlayer player, ItemStack stack, LivingEntity target) {
		float purity = PeoplesSteepleRules.PURITY_BONUS * HemoCapabilityAccess.getUnstainedProgress(player).getPurity() / 100F;
		return purity + (SteepleFlame.lit(stack, player.level().getGameTime()) ? SteepleFlame.purifyingBonus(target) : 0);
	}

	/** The channel's full hold: the blade takes the flame (afresh, if it already burned). */
	@Override
	public void channelled(ServerPlayer player, ItemStack stack) {
		SteepleFlame.ignite(stack, player.level().getGameTime());
		play(player, SoundInit.PEOPLES_STEEPLE_IGNITE.get());
		if (player.level() instanceof ServerLevel level) {
			Vec3 at = player.position().add(0, 1.2, 0);
			level.sendParticles(HemoParticleData.emberSpark(IGNITION, .06F, .95F, 16), at.x, at.y, at.z, 24, .6, .8, .6, .02);
			level.sendParticles(HemoParticleData.steepleAsh(), at.x, at.y, at.z, 14, .7, .6, .7, .02);
		}
	}

	/** Each blow's sound as it strikes; a burning heavy blow also leaves cleansing flame on the ground down its line. */
	@Override
	public void strikeOpened(ServerPlayer player, ItemStack stack, WeaponMove move) {
		play(player, PeoplesSteepleRules.strikeSound(move).get());
		if (!PeoplesSteepleRules.leavesGroundFlame(move) || !SteepleFlame.lit(stack, player.level().getGameTime())) return;
		play(player, SoundInit.PEOPLES_STEEPLE_BURST.get());
		float yaw = player.getYRot() * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
		for (double reach : GROUND_FLAME_REACH) {
			PurifyingFlameEntity flame = EntityInit.purifying_flame.get().create(player.level());
			if (flame == null) continue;
			Vec3 at = player.position().add(forward.scale(reach));
			flame.moveTo(at.x, player.getY(), at.z);
			flame.setOwner(player);
			player.level().addFreshEntity(flame);
		}
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
		boolean channel = player.isShiftKeyDown();
		// The greatsword leaves a usable off-hand item its right click; sneaking still wreathes the blade.
		if (!channel && form(stack) == SteepleForm.GREATSWORD && !TwoHandLock.passiveOffhand(player.getOffhandItem())) {
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && (WeaponArtService.busy(player) || WeaponArtService.switching(player))) {
			return InteractionResultHolder.fail(stack);
		}
		player.startUsingItem(hand);
		if (player instanceof ServerPlayer server) WeaponArtService.beginHold(server, channel);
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
		else if (level.isClientSide && entity instanceof Player player && !player.isShiftKeyDown()) {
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
		else if (level.isClientSide && entity instanceof Player player && !player.isShiftKeyDown()) {
			ClientBridge.get().predictWeaponArtHeavy(player, USE_TICKS - timeLeft);
		}
	}

	/** The flame's crackle, now and then, while the blade burns in a hand. */
	@Override
	public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
		if (level.isClientSide || !(entity instanceof ServerPlayer player) || !SteepleFlame.lit(stack, level.getGameTime())) return;
		if ((selected || player.getOffhandItem() == stack) && level.getGameTime() % FLAME_SOUND_EVERY == 0) {
			level.playSound(null, player.getX(), player.getY() + 1, player.getZ(), SoundInit.PEOPLES_STEEPLE_FLAME.get(),
					SoundSource.PLAYERS, 1.0F, 1.0F);
		}
	}

	@Override
	public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
		return false;
	}

	@Override
	public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		if (PaleHumorFlaskItem.consumeCoatingHit(stack)) {
			target.addEffect(new MobEffectInstance(EffectInit.hemolysis, 120, 0, false, true, true));
		}
		return true;
	}

	@Override
	public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
		stack.hurtAndBreak(1, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
	}

	@Override
	public Component getName(ItemStack stack) {
		return Component.translatable(this.getDescriptionId(stack)).withStyle(ChatFormatting.WHITE);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, context, tooltip, flag);
		tooltip.add(Component.translatable("tooltip.hemomancy.peoples_steeple.lore")
				.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
		tooltip.add(Component.translatable(form(stack) == SteepleForm.SPEAR
				? "tooltip.hemomancy.peoples_steeple.spear" : "tooltip.hemomancy.peoples_steeple.greatsword")
				.withStyle(ChatFormatting.WHITE));
		tooltip.add(Component.translatable("tooltip.hemomancy.peoples_steeple.switch").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("tooltip.hemomancy.peoples_steeple.flame").withStyle(ChatFormatting.AQUA));
	}
}
