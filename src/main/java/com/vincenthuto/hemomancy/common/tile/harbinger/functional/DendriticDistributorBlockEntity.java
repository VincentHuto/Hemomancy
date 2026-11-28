package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.tile.HemoBlockEntity;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DendriticDistributorBlockEntity extends HemoBlockEntity {
	private static final String SELECTED_SLOT_TAG = "SelectedSlot";

	/** The last pattern applied or saved here, synchronized to every viewer. */
	private int selectedSlot;
	private long selectionChangedAt = Long.MIN_VALUE;

	public DendriticDistributorBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.dendritic_distributor.get(), pos, state);
	}

	public int getSelectedSlot() {
		return selectedSlot;
	}

	public void setSelectedSlot(int slot) {
		int clamped = DendriticSelectorRules.clampSlot(slot);
		if (clamped == selectedSlot) {
			return;
		}
		selectedSlot = clamped;
		setChanged();
		if (level != null && !level.isClientSide) {
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	public long selectionAnimationTime() {
		long now = level == null ? 0L : level.getGameTime();
		// A newly tracked block already has a selection. A live change restarts the pulse.
		return selectionChangedAt == Long.MIN_VALUE
				? now + DendriticSelectorRules.IMPULSE_PERIOD_TICKS
				: now - selectionChangedAt;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		tag.putInt(SELECTED_SLOT_TAG, selectedSlot);
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		int updatedSlot = DendriticSelectorRules.clampSlot(tag.getInt(SELECTED_SLOT_TAG));
		if (level != null && level.isClientSide && updatedSlot != selectedSlot) {
			selectionChangedAt = level.getGameTime();
		}
		selectedSlot = updatedSlot;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		return saveWithoutMetadata(registries);
	}
}
