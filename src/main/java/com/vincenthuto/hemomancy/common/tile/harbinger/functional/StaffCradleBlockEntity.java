package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.SeatedStaffReturns;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingArsenalInventoryGuard;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow;
import com.vincenthuto.hemomancy.common.tile.HemoBlockEntity;
import com.vincenthuto.hemomancy.common.util.BlockEntitySync;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * The Staff Cradle (2026-11-27): a Working-craft bench that holds a player's Living Staff while they set its ring and
 * its fitting. Its operations live here: {@link #seat}, {@link #handBack}, {@link #setFitting} and
 * {@link #takeFitting}; the menu offers and dispatches them. The Staff sits only while its owner has this Cradle's menu
 * open: closing it, breaking the block, the owner leaving, dying or going out of reach, and the chunk unloading all hand
 * it back through {@link SeatedStaffReturns}, so the Staff is never stranded, duplicated or dropped.
 */
public class StaffCradleBlockEntity extends HemoBlockEntity {
	private static final String TAG_STAFF = "SeatedStaff";
	private static final String TAG_OWNER = "SeatedBy";
	private static final String TAG_SEAT = "Seating";
	/** Always in the update tag: the client loads no empty tag, so an emptied seat would stay drawn without it. */
	private static final String TAG_SYNCED = "Synced";

	private ItemStack seated = ItemStack.EMPTY;
	@Nullable
	private UUID owner;
	/**
	 * This seating's own id. A Staff handed back while its chunk was being saved (an unload) is recorded as returned
	 * under it, so the saved copy is cleared, not returned twice, when the chunk loads again.
	 */
	@Nullable
	private UUID seating;

	public StaffCradleBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.staff_cradle.get(), pos, state);
	}

	/** The Staff seated here, as a copy for reading and drawing; empty when none is. */
	public ItemStack seatedStaff() {
		return seated.copy();
	}

	public boolean hasSeatedStaff() {
		return !seated.isEmpty();
	}

	/** Whose Staff is seated here, if any. */
	public Optional<UUID> seatedBy() {
		return Optional.ofNullable(seated.isEmpty() ? null : owner);
	}

	/** Whether {@code player}'s own Staff is the one seated here. */
	public boolean seats(ServerPlayer player) {
		return player != null && !seated.isEmpty() && player.getUUID().equals(owner);
	}

	/** Why {@code player} may not seat their Staff here now, as a lang key, or empty when they may. */
	public Optional<String> seatRefusal(ServerPlayer player) {
		if (!seated.isEmpty() && !player.getUUID().equals(owner)) return Optional.of("message.hemomancy.staff_cradle.occupied");
		if (seated.isEmpty() && CardinalRiteStaffEscrow.isPlanted(player)) return Optional.of("message.hemomancy.staff_cradle.staff_planted");
		if (seated.isEmpty() && findStaff(player) < 0 && !LivingStaffWeaponFormHelper.isTransformedStaffWeapon(player.getMainHandItem())) {
			return Optional.of("message.hemomancy.staff_cradle.no_staff");
		}
		return Optional.empty();
	}

	/**
	 * Takes {@code player}'s Living Staff (the main hand first, a weapon form in hand going back to the Staff it holds,
	 * else the first Staff in the inventory) and seats it. True when their Staff is seated here afterwards.
	 */
	public boolean seat(ServerPlayer player) {
		if (seats(player)) return true;
		if (seatRefusal(player).isPresent()) return false;
		ItemStack staff = takeStaff(player);
		if (staff.isEmpty()) return false;
		seated = staff;
		owner = player.getUUID();
		seating = UUID.randomUUID();
		BlockEntitySync.markAndSync(this);
		return true;
	}

	/**
	 * Hands the seated Staff back to its owner: owed to them first, then delivered now when they can take it, else on
	 * their next login or respawn. Does nothing when no Staff is seated, so every exit may call it.
	 */
	public void handBack() {
		handBack(false);
	}

	private void handBack(boolean unloading) {
		if (seated.isEmpty() || !(level instanceof ServerLevel server)) return;
		ItemStack staff = seated;
		UUID to = owner;
		UUID returned = seating;
		clearSeat(!unloading);
		SeatedStaffReturns.handBack(server.getServer(), to, staff, returned, unloading);
	}

	/** The fitting seated on the Staff here, as an item; empty when none is or no Staff is seated. */
	public ItemStack fitting() {
		return LivingStaffFittingHelper.fittingOf(seated);
	}

	/** Whether {@code stack} can go on the seated Staff's head now. */
	public boolean acceptsFitting(ItemStack stack) {
		return !seated.isEmpty() && LivingStaffFittingHelper.isFitting(stack);
	}

	/** Seats one fitting on the Staff, replacing any (an empty stack takes it off). The look follows at once. */
	public void setFitting(ItemStack fitting) {
		if (seated.isEmpty()) return;
		LivingStaffFittingHelper.fit(seated, fitting);
		BlockEntitySync.markAndSync(this);
	}

	/** Takes the fitting off the seated Staff and returns it; empty when there was none. */
	public ItemStack takeFitting() {
		ItemStack fitting = LivingStaffFittingHelper.unfit(seated);
		if (!fitting.isEmpty()) BlockEntitySync.markAndSync(this);
		return fitting;
	}

	private void clearSeat(boolean sync) {
		seated = ItemStack.EMPTY;
		owner = null;
		seating = null;
		if (sync && level != null && !isRemoved()) BlockEntitySync.markAndSync(this);
	}

	/** Server tick: a Staff whose owner no longer has this Cradle's menu open goes back to them. */
	public static void serverTick(Level level, BlockPos pos, BlockState state, StaffCradleBlockEntity cradle) {
		if (cradle.seated.isEmpty() || !(level instanceof ServerLevel server)) return;
		// A copy saved with its chunk after the Staff had already gone back: clear it, never return it twice.
		if (cradle.seating != null && SeatedStaffReturns.get(server.getServer()).forgetReturned(cradle.seating)) {
			cradle.clearSeat(true);
			return;
		}
		ServerPlayer player = cradle.owner == null ? null : server.getServer().getPlayerList().getPlayer(cradle.owner);
		if (player == null || !player.isAlive() || player.isRemoved()
				|| !(player.containerMenu instanceof StaffCradleMenu menu) || !menu.isAt(level, pos)) {
			cradle.handBack();
		}
	}

	@Override
	public void onChunkUnloaded() {
		// The chunk was saved with the Staff in it: the seating is remembered until this Cradle loads again.
		handBack(true);
		super.onChunkUnloaded();
	}

	@Override
	public void setRemoved() {
		handBack();
		super.setRemoved();
	}

	private static int findStaff(ServerPlayer player) {
		if (player.getMainHandItem().is(ItemInit.living_staff.get())) return player.getInventory().selected;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			if (player.getInventory().getItem(slot).is(ItemInit.living_staff.get())) return slot;
		}
		return -1;
	}

	private static ItemStack takeStaff(ServerPlayer player) {
		ItemStack held = player.getMainHandItem();
		if (LivingStaffWeaponFormHelper.isTransformedStaffWeapon(held)) {
			// A form in hand goes back to the Staff it holds; the paired off-hand claw goes with it.
			ItemStack staff = LivingStaffWeaponFormHelper.restoredStaffStack(held, player.registryAccess());
			LivingStaffWeaponFormHelper.removePairedOffhandClaw(player, held);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.getInventory().setChanged();
			return staff;
		}
		int slot = findStaff(player);
		if (slot < 0) return ItemStack.EMPTY;
		ItemStack stack = player.getInventory().getItem(slot);
		ItemStack staff = stack.split(1);
		// A fresh stack object in the slot, as the rite's escrow does, so a Creative use cannot revive the Staff.
		player.getInventory().setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
		player.getInventory().setChanged();
		LivingArsenalInventoryGuard.sanitizePlayerInventory(player);
		return staff;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.saveAdditional(tag, provider);
		if (!seated.isEmpty()) {
			tag.put(TAG_STAFF, seated.save(provider));
			if (owner != null) tag.putUUID(TAG_OWNER, owner);
			if (seating != null) tag.putUUID(TAG_SEAT, seating);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.loadAdditional(tag, provider);
		seated = tag.contains(TAG_STAFF, Tag.TAG_COMPOUND)
				? ItemStack.parseOptional(provider, tag.getCompound(TAG_STAFF)) : ItemStack.EMPTY;
		owner = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
		seating = tag.hasUUID(TAG_SEAT) ? tag.getUUID(TAG_SEAT) : null;
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
		CompoundTag tag = super.getUpdateTag(provider);
		saveAdditional(tag, provider);
		tag.putBoolean(TAG_SYNCED, true);
		return tag;
	}
}
