package com.vincenthuto.hemomancy.common.menu.tile.functional;

import com.vincenthuto.hemomancy.common.init.ContainerInit;
import com.vincenthuto.hemomancy.common.menu.HemoContainerMenu;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.MosquitoRoostBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class MosquitoRoostMenu extends HemoContainerMenu {
    private final MosquitoRoostBlockEntity roost;
    private final int[] state = new int[6];

    public MosquitoRoostMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, null, new SimpleContainer(4));
    }

    public MosquitoRoostMenu(int id, Inventory inventory, MosquitoRoostBlockEntity roost) {
        this(id, inventory, roost, roost.inventory());
    }

    private MosquitoRoostMenu(int id, Inventory inventory, MosquitoRoostBlockEntity roost, SimpleContainer slots) {
        super(ContainerInit.mosquito_roost.get(), id);
        this.roost = roost;
        for (int i = 0; i < 4; i++) {
            int slotIndex = i;
            addSlot(new Slot(slots, i, 20 + 40 * i, 39) {
                @Override public boolean mayPlace(ItemStack stack) { return MosquitoRoostBlockEntity.accepts(slotIndex, stack); }
                @Override public int getMaxStackSize() { return slotIndex == MosquitoRoostBlockEntity.SCENT ? 1 : super.getMaxStackSize(); }
            });
        }
        for (int i = 0; i < state.length; i++) {
            int field = i;
            addDataSlot(new DataSlot() {
                @Override public int get() { return roost == null ? state[field] : roost.status(field); }
                @Override public void set(int value) { state[field] = value; }
            });
        }
        addPlayerInventory(inventory, 8, 118);
    }

    public int status(int field) { return state[field]; }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (roost != null && player instanceof ServerPlayer server && button >= 0 && button <= 1 && stillValid(player)) {
            roost.dispatch(server, button == 1);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return roost == null || !roost.isRemoved() && roost.mayUse(player) && player.distanceToSqr(roost.getBlockPos().getCenter()) <= 64;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 4 ? !moveItemStackTo(stack, 4, slots.size(), true) : !moveItemStackTo(stack, 0, 3, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return copy;
    }
}
