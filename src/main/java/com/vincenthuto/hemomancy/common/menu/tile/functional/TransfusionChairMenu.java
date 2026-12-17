package com.vincenthuto.hemomancy.common.menu.tile.functional;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.init.ContainerInit;
import com.vincenthuto.hemomancy.common.menu.HemoContainerMenu;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionView;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The Transfusion Chair's screen: no slots, only the chair's position and its {@link TransfusionView} data, worked out
 * on the server for its one viewer. It is open only while the viewer sits in this chair. Its one button asks the chair
 * to open the line ({@link TransfusionChairBlockEntity#start}); the work and the checks are the chair's, the menu only
 * says the answer.
 */
public class TransfusionChairMenu extends HemoContainerMenu {
	public static final int START_BUTTON = 0;

	private final BlockPos pos;
	private final Level level;
	private final ContainerData data;

	/** The client's copy, opened by the server's {@code openMenu(provider, pos)}. */
	public TransfusionChairMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
		this(containerId, inventory, buffer.readBlockPos(), new SimpleContainerData(TransfusionView.COUNT));
	}

	public TransfusionChairMenu(int containerId, Inventory inventory, TransfusionChairBlockEntity chair, ServerPlayer viewer) {
		this(containerId, inventory, chair.getBlockPos(), new TransfusionView(chair, viewer));
	}

	private TransfusionChairMenu(int containerId, Inventory inventory, BlockPos pos, ContainerData data) {
		super(ContainerInit.transfusion_chair.get(), containerId);
		this.pos = pos.immutable();
		this.level = inventory.player.level();
		this.data = data;
		addDataSlots(data);
	}

	public BlockPos pos() {
		return pos;
	}

	/** The chair this screen is of, or null when it is gone. */
	@Nullable
	public TransfusionChairBlockEntity chair() {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TransfusionChairBlockEntity chair && !chair.isRemoved()
				? chair : null;
	}

	public int data(int slot) {
		return data.get(slot);
	}

	public boolean flag(int flag) {
		return (data.get(TransfusionView.FLAGS) & flag) != 0;
	}

	/** Open only while the viewer sits in this chair. */
	@Override
	public boolean stillValid(Player player) {
		return chair() != null && player.isAlive() && player.getVehicle() instanceof TransfusionSeatEntity seat && seat.isForChair(pos);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id != START_BUTTON) return false;
		TransfusionChairBlockEntity chair = chair();
		if (chair != null && player instanceof ServerPlayer sitter && stillValid(player)) {
			TransfusionRules.Refusal answer = chair.start(sitter);
			if (answer != null) {
				sitter.displayClientMessage(Component.translatable(TransfusionRules.messageKey(answer)).withStyle(ChatFormatting.GRAY), true);
			}
		}
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
