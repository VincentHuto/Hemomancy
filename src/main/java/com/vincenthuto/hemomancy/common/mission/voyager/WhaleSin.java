package com.vincenthuto.hemomancy.common.mission.voyager;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerMnemonistEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem;
import com.vincenthuto.hemomancy.common.mission.vicar.EarlyInitiation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The whale sin (2026-12-10). A Living Harpoon hit that lands on a Mnemonic Whale, aimed or not, dissolves the Staff and
 * its Whalesong Scrimshaw with no refund and marks the player with Mnemonic Drowning: the whales are loud in their blood
 * and drown out their craft ({@link MnemonicDrowningRules}). The mark is saved on the player ({@code WhaleSongProgress}),
 * so death, relog and milk leave it; the effect only shows it and is put back once a second. A fresh whale-song recording
 * brought to a Voyager ({@link LongDive#handIn}) or the Mnemonist's tithe ({@link #tithe}) lifts it.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class WhaleSin {
	/** The Mnemonist's tithe. Not reserve-protected: the Sanguine Reserve does not raise the price. */
	public static final BloodAccounting.Source TITHE = BloodAccounting.Source.of("mnemonic_drowning_tithe", Category.WORLD, false);
	private static final int KEEP_TICKS = 20;

	private WhaleSin() {
	}

	/**
	 * Whether the player is marked. The server reads the saved mark, never creating it on a player who has none; a client
	 * knows only the mark's effect, which vanilla syncs to its own player, so its cost preview reads that.
	 */
	public static boolean drowning(Player player) {
		if (player.level().isClientSide) return player.hasEffect(EffectInit.mnemonic_drowning);
		return HemoCapabilityAccess.hasWhaleSong(player) && HemoCapabilityAccess.whaleSong(player).drowning();
	}

	/**
	 * The sin: the thrown head goes and the harpoon in hand (the Staff and its charm inside it) is removed outright with
	 * no refund and nothing kept for the next conjure, every time, so a spare charm buys no free strikes. The first time
	 * also sets the mark; a player already marked is told only that the harpoon is gone. A player with no harpoon held or
	 * thrown is left as they are. Called after the hit's damage, outside any loop over the struck bodies.
	 */
	public static void commit(ServerPlayer player) {
		HarpoonHeadEntity head = HarpoonHeads.headOf(player);
		int slot = harpoonSlot(player);
		if (head == null && slot < 0) return;
		if (head != null) head.discard();
		if (slot == Inventory.SLOT_OFFHAND) player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
		else if (slot >= 0) player.getInventory().setItem(slot, ItemStack.EMPTY);
		player.getInventory().setChanged();
		if (drowning(player)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.whale_sin.again").withStyle(ChatFormatting.DARK_RED), false);
			return;
		}
		HemoCapabilityAccess.whaleSong(player).setDrowning(true);
		keep(player);
		player.displayClientMessage(Component.translatable("message.hemomancy.whale_sin.committed").withStyle(ChatFormatting.DARK_RED), false);
	}

	/**
	 * The Mnemonist's atonement: a marked player near a Mnemonist pays the whole tithe and one Mnemonic Ambergris, and the
	 * mark is lifted. No charm is given. Refused whole, nothing taken, when anything is short.
	 */
	public static boolean tithe(ServerPlayer player, Entity mnemonist) {
		if (!(mnemonist instanceof HarbingerMnemonistEntity) || !EarlyInitiation.near(player, mnemonist) || !canTithe(player)) return false;
		carriedAmbergris(player).shrink(1);
		player.getInventory().setChanged();
		BloodAccounting.pay(player, MnemonicDrowningRules.TITHE_ML, TITHE);
		lift(player);
		return true;
	}

	/** Whether a marked player could pay the whole tithe now: one Mnemonic Ambergris carried and the blood in full. */
	public static boolean canTithe(ServerPlayer player) {
		return MnemonicDrowningRules.canTithe(drowning(player), !carriedAmbergris(player).isEmpty(),
				BloodAccounting.canPayInFull(player, MnemonicDrowningRules.TITHE_ML, TITHE));
	}

	/** Puts the mark's effect back on a marked player who has lost it (death, milk, anything else that strips it). */
	public static void keep(ServerPlayer player) {
		if (!drowning(player) || player.hasEffect(EffectInit.mnemonic_drowning)) return;
		player.addEffect(new MobEffectInstance(EffectInit.mnemonic_drowning, MobEffectInstance.INFINITE_DURATION, 0, false, false, true));
	}

	@SubscribeEvent
	public static void tick(PlayerTickEvent.Post event) {
		if (event.getEntity() instanceof ServerPlayer player && player.tickCount % KEEP_TICKS == 0) {
			if (drowning(player)) keep(player);
			else if (player.hasEffect(EffectInit.mnemonic_drowning)) player.removeEffect(EffectInit.mnemonic_drowning);
		}
	}

	/** Lifts the mark and its effect. */
	static void lift(ServerPlayer player) {
		if (HemoCapabilityAccess.hasWhaleSong(player)) HemoCapabilityAccess.whaleSong(player).setDrowning(false);
		player.removeEffect(EffectInit.mnemonic_drowning);
	}

	/** The harpoon's slot: the selected one when it is held, else the first carrying one; -1 when there is none. */
	private static int harpoonSlot(ServerPlayer player) {
		Inventory inventory = player.getInventory();
		if (inventory.getSelected().getItem() instanceof LivingHarpoonItem) return inventory.selected;
		if (player.getOffhandItem().getItem() instanceof LivingHarpoonItem) return Inventory.SLOT_OFFHAND;
		for (int i = 0; i < inventory.items.size(); i++) {
			if (inventory.items.get(i).getItem() instanceof LivingHarpoonItem) return i;
		}
		return -1;
	}

	private static ItemStack carriedAmbergris(ServerPlayer player) {
		for (ItemStack stack : player.getInventory().items) if (stack.is(ItemInit.mnemonic_ambergris.get())) return stack;
		for (ItemStack stack : player.getInventory().offhand) if (stack.is(ItemInit.mnemonic_ambergris.get())) return stack;
		return ItemStack.EMPTY;
	}
}
