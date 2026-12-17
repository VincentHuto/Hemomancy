package com.vincenthuto.hemomancy.common.menu.tile.functional;

import com.vincenthuto.hemomancy.common.init.ContainerInit;
import com.vincenthuto.hemomancy.common.menu.HemoContainerMenu;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenBrood;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessels;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessel;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.VesselView;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

/**
 * A Specimen Jar's or Vat's screen (core-loop round two, P6): no slots, only the vessel's position and its
 * {@link VesselView} data, which the server works out for its one viewer. Its one button asks the vessel to pair or
 * part its brood ({@link SpecimenVessel#pressBrood}, which runs {@link SpecimenBrood#press}); the work is never the
 * menu's.
 */
public class SpecimenVesselMenu extends HemoContainerMenu {
	public static final int BROOD_BUTTON = 0;
	public static final int RELEASE_BUTTON = 1;
	public static final int FIRST_NURSERY_BUTTON = 2;
	public static final int NEXT_PAIR_BUTTON = 3;
	private static final double REACH_SQR = 8.0D * 8.0D;

	private final BlockPos pos;
	private final Level level;
	private final ContainerData data;
	private SpecimenVatBlockEntity.NurseryParents parents;
	private final int[] parentOffsets = {0, 0};

	/** The client's copy, opened by the server's {@code openMenu(vessel, pos)}. */
	public SpecimenVesselMenu(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
		this(containerId, inventory, buffer.readBlockPos(), new SimpleContainerData(VesselView.COUNT));
	}

	public SpecimenVesselMenu(int containerId, Inventory inventory, SpecimenVessel vessel, ServerPlayer viewer) {
		this(containerId, inventory, ((BlockEntity) vessel).getBlockPos(), new VesselView(vessel, viewer));
	}

	private SpecimenVesselMenu(int containerId, Inventory inventory, BlockPos pos, ContainerData data) {
		super(ContainerInit.specimen_vessel.get(), containerId);
		this.pos = pos.immutable();
		this.level = inventory.player.level();
		this.data = data;
		addDataSlots(data);
		if (inventory.player instanceof ServerPlayer viewer && vessel() instanceof SpecimenVatBlockEntity vat) {
			var choices = vat.parentChoices(viewer.serverLevel(), viewer);
			if (!choices.isEmpty()) parents = choices.getFirst();
		}
		for (int i = 0; i < parentOffsets.length; i++) {
			int index = i;
			addDataSlot(new net.minecraft.world.inventory.DataSlot() {
				@Override public int get() {
					if (level.isClientSide) return parentOffsets[index];
					return parents == null ? 0 : packOffset((index == 0 ? parents.first() : parents.second()).subtract(pos));
				}
				@Override public void set(int value) { parentOffsets[index] = value; }
			});
		}
	}

	private static int packOffset(BlockPos relative) {
		return (relative.getX() + 8) << 8 | (relative.getY() + 8) << 4 | (relative.getZ() + 8);
	}

	public BlockPos parentPos(int index) {
		int packed = parentOffsets[index];
		return packed == 0 ? null : pos.offset(((packed >> 8) & 15) - 8, ((packed >> 4) & 15) - 8, (packed & 15) - 8);
	}

	public BlockPos pos() {
		return pos;
	}

	/** The vessel this screen is of, or null when it is gone. */
	@Nullable
	public SpecimenVessel vessel() {
		return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SpecimenVessel vessel ? vessel.vessel() : null;
	}

	public int data(int slot) {
		return data.get(slot);
	}

	public boolean flag(int flag) {
		return (data.get(VesselView.FLAGS) & flag) != 0;
	}

	@Override
	public boolean stillValid(Player player) {
		SpecimenVessel vessel = vessel();
		return vessel != null && !((BlockEntity) vessel).isRemoved() && (vessel.kept().occupied() || vessel instanceof SpecimenVatBlockEntity) && player.isAlive()
				&& player.distanceToSqr(pos.getCenter()) <= REACH_SQR;
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id < 0) return false;
		SpecimenVessel vessel = vessel();
		if (vessel != null && player instanceof ServerPlayer presser && level instanceof ServerLevel server
				&& stillValid(player)) {
			if (id == RELEASE_BUTTON) {
				SpecimenVessels.release(server, vessel, presser);
			} else if (id == BROOD_BUTTON && vessel.kept().paired()) {
				vessel.pressBrood(server, presser);
			} else if (vessel instanceof SpecimenVatBlockEntity vat && id == NEXT_PAIR_BUTTON) {
				var choices = vat.parentChoices(server, presser);
				parents = choices.isEmpty() ? null : choices.get(((parents == null ? -1 : choices.indexOf(parents)) + 1) % choices.size());
			} else if (vessel instanceof SpecimenVatBlockEntity vat && id == FIRST_NURSERY_BUTTON) {
				if (parents == null) {
					var choices = vat.parentChoices(server, presser);
					if (!choices.isEmpty()) parents = choices.getFirst();
				}
				vat.startNursery(server, presser, parents);
			}
		}
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}
}
