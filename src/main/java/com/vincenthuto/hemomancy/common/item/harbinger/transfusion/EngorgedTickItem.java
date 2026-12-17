package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSamplingCost;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSamplingResult;
import com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessel;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * A Lantern Tick bred in a vat and taken out on a cord (temperament transfusion, stage 1). Set on a creature, wild or
 * kept, it latches and drinks up to {@link DonorBloodRules#TICK_ML} of one kind's blood, and carries it alive: it never
 * clots. It is its own keeper and eats {@link DonorBloodRules#TICK_UPKEEP_ML_PER_DAY} of its load a day; a tick that has
 * been empty a full day dies and leaves its husk. As it fills, its skin stretches until the blood shows through it.
 *
 * The stack carries the tick's saved entity (as a jar does) and a {@link TransfusionBlood} whose stamp is when its load
 * was last settled.
 */
public class EngorgedTickItem extends Item implements TransfusionDonor {
	/** How often, in ticks, a carried tick is checked for starving. */
	private static final int STARVE_CHECK_TICKS = 20;
	/** Below this a tick's load counts as gone. */
	private static final double EMPTY_ML = 1.0E-6D;

	public EngorgedTickItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	/** A tick taken out of its vessel at {@code now}: its saved entity, unlatched, and nothing in it yet. */
	public static ItemStack tether(CompoundTag specimen, long now) {
		ItemStack stack = new ItemStack(ItemInit.engorged_tick.get());
		CompoundTag saved = specimen.copy();
		saved.putInt("LatchedPlayerId", -1);
		SpecimenJarData.setSpecimen(stack, saved);
		stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), TransfusionBlood.none(now));
		return stack;
	}

	/** What {@code stack} carries, brought to {@code now}: what it has eaten is gone, and an empty load has no kind. */
	public static TransfusionBlood settled(ItemStack stack, long now) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		if (blood == null) return TransfusionBlood.none(now);
		if (!blood.holds()) return blood;
		double left = DonorBloodRules.tickMl(blood.ml(), blood.stamp(), now);
		return left <= EMPTY_ML ? new TransfusionBlood(Optional.empty(), 0.0D, blood.stamp()) : blood;
	}

	/** How much {@code stack} carries at {@code now}. */
	public static double carried(ItemStack stack, long now) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		return blood == null || !blood.holds() ? 0.0D : DonorBloodRules.tickMl(blood.ml(), blood.stamp(), now);
	}

	/** Share of a full tick that it carries at {@code now}: 0 slack, 1 engorged. */
	public static double fullness(ItemStack stack, long now) {
		return Math.clamp(carried(stack, now) / DonorBloodRules.TICK_ML, 0.0D, 1.0D);
	}

	/** Whether the tick on {@code stack} has starved by {@code now}: empty, and a day past its stamp. */
	public static boolean starved(ItemStack stack, long now) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		long stamp = blood == null ? now : blood.stamp();
		return DonorBloodRules.tickStarved(carried(stack, now), stamp, now);
	}

	@Override
	@Nullable
	public ResourceLocation kind(ItemStack stack) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		return blood == null || !blood.holds() ? null : blood.kind().orElse(null);
	}

	@Override
	public double freshMl(ItemStack stack, long now) {
		return carried(stack, now);
	}

	/** Settles the load to {@code now}, takes {@code ml} of it, and stamps the rest at {@code now}. */
	@Override
	public void drain(ItemStack stack, double ml, long now) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		if (blood == null || !blood.holds() || ml <= 0.0D) return;
		double left = DonorBloodRules.tickMl(blood.ml(), blood.stamp(), now) - ml;
		stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), left <= EMPTY_ML ? TransfusionBlood.none(now)
				: new TransfusionBlood(blood.kind(), left, now));
	}

	/** Fills {@code stack} to a full load of {@code kind} at {@code now}. */
	private static void fill(ItemStack stack, ResourceLocation kind, long now) {
		stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(Optional.of(kind), DonorBloodRules.TICK_ML, now));
	}

	/**
	 * Why the tick on {@code stack} will not take {@code kind} at {@code now}, or null when it will: it holds another
	 * kind, or it is already full.
	 */
	@Nullable
	private static Component refusal(ItemStack stack, ResourceLocation kind, long now) {
		TransfusionBlood blood = settled(stack, now);
		if (blood.holds() && !blood.kind().orElseThrow().equals(kind)) {
			return Component.translatable("message.hemomancy.engorged_tick.other_kind",
					VellumTransfusionSacItem.kindName(blood.kind().orElseThrow()));
		}
		if (DonorBloodRules.TICK_ML - carried(stack, now) <= EMPTY_ML) {
			return Component.translatable("message.hemomancy.engorged_tick.full");
		}
		return null;
	}

	/** The tick latches onto a living creature that is not a player and drinks the rest of its load. */
	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (target instanceof Player || !target.isAlive()) return InteractionResult.PASS;
		ResourceLocation kind = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
		Level level = target.level();
		if (level.isClientSide) {
			return BloodProfileData.snapshot(true).json().containsKey(kind) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		}
		if (!BloodProfileData.snapshot(false).json().containsKey(kind)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.engorged_tick.no_blood", target.getName())
					.withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.PASS;
		}
		if (BloodSamplingCost.recentlyDrawn(target)) {
			player.displayClientMessage(Component.translatable(BloodSamplingResult.RECENTLY_DRAWN.translationKey(),
					target.getName()).withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.PASS;
		}
		long now = level.getGameTime();
		Component why = refusal(stack, kind, now);
		if (why != null) {
			player.displayClientMessage(why.copy().withStyle(ChatFormatting.GRAY), true);
			return InteractionResult.PASS;
		}
		double drunk = DonorBloodRules.TICK_ML - carried(stack, now);
		fill(stack, kind, now);
		BloodSamplingCost.charge(player, target, DonorBloodRules.TICK_HEALTH_COST);
		BloodResearch.recordMet(player, target.getType());
		level.playSound(null, target.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 0.8F, 0.5F);
		player.displayClientMessage(Component.translatable("message.hemomancy.engorged_tick.drank",
				Math.round(drunk), VellumTransfusionSacItem.kindName(kind)), true);
		return InteractionResult.CONSUME;
	}

	/**
	 * The tick used on a placed Specimen Jar or Vat drinks the rest of its load from the creature kept there, which pays
	 * in Vigor. It takes kinds only the Living Syringe pierces. Returns whether it drank.
	 */
	public static boolean drinkAt(ServerLevel level, BlockPos pos, SpecimenVessel vessel, ServerPlayer player, ItemStack stack) {
		long now = level.getGameTime();
		ResourceLocation keptKind = vessel.kept().living() ? vessel.kept().typeId() : null;
		if (keptKind != null) {
			Component why = refusal(stack, keptKind, now);
			if (why != null) {
				player.displayClientMessage(why.copy().withStyle(ChatFormatting.GRAY), true);
				return false;
			}
		}
		double want = DonorBloodRules.TICK_ML - carried(stack, now);
		ResourceLocation kind = SpecimenVessels.drawForTransfusion(level, pos, vessel, player, want, true);
		if (kind == null) return false;
		fill(stack, kind, now);
		level.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.BLOCKS, 0.8F, 0.5F);
		player.displayClientMessage(Component.translatable("message.hemomancy.engorged_tick.drank",
				Math.round(want), VellumTransfusionSacItem.kindName(kind)), true);
		return true;
	}

	/** On the server, once a second, a carried tick that has starved is replaced by its husk. */
	@Override
	public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean selected) {
		if (level.isClientSide || !(entity instanceof Player player) || entity.tickCount % STARVE_CHECK_TICKS != 0) return;
		if (!starved(stack, level.getGameTime())) return;
		var inventory = player.getInventory();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot) != stack) continue;
			inventory.setItem(slot, new ItemStack(ItemInit.chitinous_husk.get()));
			player.displayClientMessage(Component.translatable("message.hemomancy.engorged_tick.starved")
					.withStyle(ChatFormatting.GRAY), true);
			return;
		}
	}

	/** "Lantern Tick" while it carries nothing, "Engorged Tick" once it carries blood. */
	@Override
	public Component getName(ItemStack stack) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		return Component.translatable(blood != null && blood.holds() ? getDescriptionId() : getDescriptionId() + ".empty");
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		Level level = context.level();
		long now = level == null ? 0L : level.getGameTime();
		TransfusionBlood blood = level == null ? stack.get(DataComponentInit.TRANSFUSION_BLOOD) : settled(stack, now);
		if (blood == null || !blood.holds()) {
			tooltip.add(Component.translatable("tooltip.hemomancy.engorged_tick.empty").withStyle(ChatFormatting.GRAY));
			tooltip.add(Component.translatable("tooltip.hemomancy.engorged_tick.drink", Math.round(DonorBloodRules.TICK_ML))
					.withStyle(ChatFormatting.DARK_GRAY));
			tooltip.add(Component.translatable("tooltip.hemomancy.engorged_tick.starves").withStyle(ChatFormatting.DARK_GRAY));
			return;
		}
		double ml = level == null ? blood.ml() : carried(stack, now);
		tooltip.add(Component.translatable("tooltip.hemomancy.transfusion_sac.holds",
				Math.round(ml), VellumTransfusionSacItem.kindName(blood.kind().orElseThrow())).withStyle(ChatFormatting.DARK_RED));
		tooltip.add(Component.translatable("tooltip.hemomancy.engorged_tick.full").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("tooltip.hemomancy.engorged_tick.eats",
				Math.round(DonorBloodRules.TICK_UPKEEP_ML_PER_DAY)).withStyle(ChatFormatting.DARK_GRAY));
	}
}
