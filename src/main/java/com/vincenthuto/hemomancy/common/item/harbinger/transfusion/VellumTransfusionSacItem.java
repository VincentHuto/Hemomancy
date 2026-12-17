package com.vincenthuto.hemomancy.common.item.harbinger.transfusion;

import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.tile.CoagulationRules;
import com.vincenthuto.hemomancy.common.tile.HeldFormations;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessel;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessels;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

/**
 * A stitched bladder of Insatiate Vellum holding 500 mL of one kind's blood (temperament transfusion, stage 1). It is
 * dead: what it holds clots by {@link CoagulationRules} from the moment it was filled, so it carries blood from a kept
 * creature to the Transfusion Chair and keeps nothing. It fills only at a placed Specimen Jar or Vat, from the creature
 * kept there, which pays in Vigor; a sac that holds any blood refuses another fill. Sneak-use pours it out, and what
 * had set comes away as Sanguine Formations.
 */
public class VellumTransfusionSacItem extends Item implements TransfusionDonor {
	/** Empty sacs stack; a filled one does not. */
	public static final int EMPTY_STACK = 16;

	public VellumTransfusionSacItem(Properties properties) {
		super(properties.stacksTo(EMPTY_STACK));
	}

	/** A sac holding {@code ml} of {@code kind}'s blood, filled at {@code stamp}. */
	public static ItemStack filled(ResourceLocation kind, double ml, long stamp) {
		ItemStack stack = new ItemStack(ItemInit.vellum_transfusion_sac.get());
		stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(Optional.of(kind), ml, stamp));
		stack.set(DataComponents.MAX_STACK_SIZE, 1);
		return stack;
	}

	/** What {@code stack} holds, or null for an empty sac. */
	@Nullable
	public static TransfusionBlood held(ItemStack stack) {
		TransfusionBlood blood = stack.get(DataComponentInit.TRANSFUSION_BLOOD);
		return blood != null && blood.holds() ? blood : null;
	}

	/** Empties {@code stack} in place: no blood, and it stacks again. */
	private static void empty(ItemStack stack) {
		stack.remove(DataComponentInit.TRANSFUSION_BLOOD.get());
		stack.set(DataComponents.MAX_STACK_SIZE, EMPTY_STACK);
	}

	@Override
	@Nullable
	public ResourceLocation kind(ItemStack stack) {
		TransfusionBlood blood = held(stack);
		return blood == null ? null : blood.kind().orElse(null);
	}

	@Override
	public double freshMl(ItemStack stack, long now) {
		TransfusionBlood blood = held(stack);
		return blood == null ? 0.0D : DonorBloodRules.sacFreshMl(blood.ml(), blood.stamp(), now);
	}

	/**
	 * Takes {@code ml} of fresh blood. The sac keeps its stamp, so what is left clots on as before; the held total falls
	 * by the drawn share of the fresh fraction, which keeps the fresh blood left exactly what it was less {@code ml}.
	 */
	@Override
	public void drain(ItemStack stack, double ml, long now) {
		TransfusionBlood blood = held(stack);
		if (blood == null || ml <= 0.0D) return;
		double fresh = CoagulationRules.freshFraction(now - blood.stamp());
		if (fresh <= 0.0D) return;
		double left = blood.ml() - ml / fresh;
		if (left <= CoagulationRules.CLOT_EPSILON) empty(stack);
		else stack.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(blood.kind(), left, blood.stamp()));
	}

	/** Share of a full sac that is fresh blood at {@code now}: 0 empty or clotted through, 1 freshly filled. */
	public static double fullness(ItemStack stack, long now) {
		TransfusionBlood blood = held(stack);
		return blood == null ? 0.0D
				: Math.clamp(DonorBloodRules.sacFreshMl(blood.ml(), blood.stamp(), now) / DonorBloodRules.SAC_ML, 0.0D, 1.0D);
	}

	/**
	 * An empty sac used on a placed vessel draws a full sac from the creature kept there, paid in its Vigor. Returns
	 * whether it filled.
	 */
	public static boolean fillAt(ServerLevel level, BlockPos pos, SpecimenVessel vessel, ServerPlayer player, ItemStack stack,
			InteractionHand hand) {
		if (held(stack) != null) {
			player.displayClientMessage(Component.translatable("message.hemomancy.transfusion_sac.holds")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		ResourceLocation kind = SpecimenVessels.drawForTransfusion(level, pos, vessel, player, DonorBloodRules.SAC_ML, false);
		if (kind == null) return false;
		ItemStack filled = filled(kind, DonorBloodRules.SAC_ML, level.getGameTime());
		stack.shrink(1);
		if (stack.isEmpty()) player.setItemInHand(hand, filled);
		else if (!player.addItem(filled)) player.drop(filled, false);
		level.playSound(null, pos, SoundEvents.HONEY_DRINK, SoundSource.BLOCKS, 0.8F, 0.6F);
		player.displayClientMessage(Component.translatable("message.hemomancy.transfusion_sac.filled",
				Math.round(DonorBloodRules.SAC_ML), kindName(kind)), true);
		return true;
	}

	/** The kind's name, as a creature's blood is named. */
	public static Component kindName(ResourceLocation kind) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(kind)
				.map(type -> (Component) type.getDescription())
				.orElse(Component.translatable("tooltip.hemomancy.transfusion_sac.unknown_kind"));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		TransfusionBlood blood = held(stack);
		if (blood == null || !player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
		if (level.isClientSide || !(player instanceof ServerPlayer server)) return InteractionResultHolder.success(stack);
		double clot = blood.ml() - DonorBloodRules.sacFreshMl(blood.ml(), blood.stamp(), level.getGameTime());
		int formations = CoagulationRules.neglectFormations(clot);
		empty(stack);
		if (formations > 0) {
			int given = HeldFormations.give(server, formations);
			if (given < formations) server.drop(new ItemStack(ItemInit.sanguine_formation.get(), formations - given), false);
			server.displayClientMessage(Component.translatable("message.hemomancy.transfusion_sac.emptied_clot", formations)
					.withStyle(ChatFormatting.GRAY), true);
		} else {
			server.displayClientMessage(Component.translatable("message.hemomancy.transfusion_sac.emptied")
					.withStyle(ChatFormatting.GRAY), true);
		}
		level.playSound(null, player.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.5F, 0.7F);
		return InteractionResultHolder.success(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		TransfusionBlood blood = held(stack);
		if (blood == null) {
			tooltip.add(Component.translatable("tooltip.hemomancy.transfusion_sac.empty").withStyle(ChatFormatting.GRAY));
			tooltip.add(Component.translatable("tooltip.hemomancy.transfusion_sac.fill",
					Math.round(DonorBloodRules.SAC_ML), Math.round(DonorBloodRules.vigorCost(DonorBloodRules.SAC_ML)))
					.withStyle(ChatFormatting.DARK_GRAY));
			return;
		}
		tooltip.add(Component.translatable("tooltip.hemomancy.transfusion_sac.holds",
				Math.round(blood.ml()), kindName(blood.kind().orElseThrow())).withStyle(ChatFormatting.DARK_RED));
		Level level = context.level();
		if (level != null) {
			double fresh = CoagulationRules.freshFraction(level.getGameTime() - blood.stamp());
			if (fresh >= 1.0D) {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blood.fresh").withStyle(ChatFormatting.RED));
			} else if (fresh <= 0.0D) {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blood.clotted").withStyle(ChatFormatting.DARK_GRAY));
			} else {
				tooltip.add(Component.translatable("tooltip.hemomancy.living_blood.clotting",
						Math.round((1.0D - fresh) * 100.0D)).withStyle(ChatFormatting.GRAY));
			}
		}
		tooltip.add(Component.translatable("tooltip.hemomancy.transfusion_sac.pour").withStyle(ChatFormatting.DARK_GRAY));
	}
}
