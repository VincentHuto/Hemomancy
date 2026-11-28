package com.vincenthuto.hemomancy.common.menu.tile.functional;

import com.vincenthuto.hemomancy.common.init.ContainerInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.menu.HemoContainerMenu;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * The Staff Cradle's menu (2026-11-27). It holds no Staff itself: the Staff sits in the block entity while this menu is
 * open, and closing it hands the Staff back. One slot, the Staff's head, shows and sets the seated Staff's fitting
 * through the block entity; then the player's inventory. The Staff's moveset (its active Temper and each Temper's
 * heavy family) and the families' variants are set by their own payloads ({@code CradleMovesetPacket},
 * {@code ChooseFamilyVariantPacket}), which need this menu open with the player's Staff seated.
 *
 * <p>Menu data ({@link #data}): {@link #DATA_SEATED} 1 while their Staff is seated. Button {@link #BUTTON_TAKE_FITTING} takes the fitting off
 * into the inventory.
 */
public class StaffCradleMenu extends HemoContainerMenu {
	public static final int FITTING_SLOT = 0;
	public static final int INVENTORY_START = 1;
	public static final int INVENTORY_END = INVENTORY_START + 36;
	public static final int DATA_SEATED = 0;
	public static final int DATA_COUNT = 1;
	public static final int BUTTON_TAKE_FITTING = 0;
	/** The fitting slot and the inventory, in panel pixels: where StaffCradleLayout draws them (StaffCradleLayoutTest). */
	public static final int FITTING_X = 208;
	public static final int FITTING_Y = 26;
	public static final int INVENTORY_LEFT = 97;
	public static final int INVENTORY_TOP = 152;

	private final Level level;
	private final BlockPos pos;
	@Nullable
	private final StaffCradleBlockEntity cradle;
	private final ContainerData data;

	/** Server: the Cradle at {@code cradle}, its Staff already seated for {@code playerInventory.player}. */
	public StaffCradleMenu(int windowId, Inventory playerInventory, StaffCradleBlockEntity cradle) {
		super(ContainerInit.staff_cradle.get(), windowId);
		this.level = cradle.getLevel();
		this.pos = cradle.getBlockPos();
		this.cradle = cradle;
		Player player = playerInventory.player;
		this.data = new ContainerData() {
			@Override
			public int get(int index) {
				return switch (index) {
					case DATA_SEATED -> player instanceof ServerPlayer server && cradle.seats(server) ? 1 : 0;
					default -> 0;
				};
			}

			@Override
			public void set(int index, int value) {
			}

			@Override
			public int getCount() {
				return DATA_COUNT;
			}
		};
		addSlots(new CradleFitting(cradle), playerInventory);
	}

	/** Client: opened with the Cradle's position. */
	public StaffCradleMenu(int windowId, Inventory playerInventory, FriendlyByteBuf buf) {
		super(ContainerInit.staff_cradle.get(), windowId);
		this.level = playerInventory.player.level();
		this.pos = buf.readBlockPos();
		this.cradle = level.getBlockEntity(pos) instanceof StaffCradleBlockEntity found ? found : null;
		this.data = new SimpleContainerData(DATA_COUNT);
		addSlots(new SimpleContainer(1), playerInventory);
	}

	private void addSlots(Container fitting, Inventory playerInventory) {
		addSlot(new Slot(fitting, 0, FITTING_X, FITTING_Y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return LivingStaffFittingHelper.isFitting(stack) && (cradle == null || cradle.hasSeatedStaff());
			}

			@Override
			public int getMaxStackSize() {
				return 1;
			}
		});
		addPlayerInventory(playerInventory, INVENTORY_LEFT, INVENTORY_TOP);
		addDataSlots(data);
	}

	public BlockPos getPos() {
		return pos;
	}

	/** The menu data: see the class comment. */
	public int data(int index) {
		return data.get(index);
	}

	public boolean staffSeated() {
		return data.get(DATA_SEATED) == 1;
	}

	/** The Cradle's block entity on this side, if loaded: its seated Staff is synced for drawing. */
	@Nullable
	public StaffCradleBlockEntity cradle() {
		return cradle;
	}

	/** Server: whether this menu's Cradle holds {@code player}'s own Staff. */
	public boolean seatsStaffOf(ServerPlayer player) {
		return cradle != null && !cradle.isRemoved() && cradle.seats(player);
	}

	public boolean isAt(Level level, BlockPos pos) {
		return this.level == level && this.pos.equals(pos);
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id != BUTTON_TAKE_FITTING || !(player instanceof ServerPlayer server) || !seatsStaffOf(server)) return false;
		ItemStack fitting = cradle.takeFitting();
		if (fitting.isEmpty()) return false;
		if (!player.getInventory().add(fitting)) cradle.setFitting(fitting);
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (!(player instanceof ServerPlayer server) || !seatsStaffOf(server)) return ItemStack.EMPTY;
		if (index == FITTING_SLOT) {
			ItemStack fitting = cradle.takeFitting();
			if (fitting.isEmpty()) return ItemStack.EMPTY;
			ItemStack moving = fitting.copy();
			if (!moveItemStackTo(moving, INVENTORY_START, INVENTORY_END, true)) {
				cradle.setFitting(fitting);
				return ItemStack.EMPTY;
			}
			return fitting;
		}
		if (index < INVENTORY_START || index >= INVENTORY_END) return ItemStack.EMPTY;
		Slot slot = slots.get(index);
		ItemStack stack = slot.getItem();
		if (!cradle.acceptsFitting(stack) || !cradle.fitting().isEmpty()) return ItemStack.EMPTY;
		ItemStack original = stack.copy();
		cradle.setFitting(stack.split(1));
		slot.setChanged();
		return original;
	}

	@Override
	public boolean stillValid(Player player) {
		if (cradle == null || cradle.isRemoved() || player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D,
				pos.getZ() + 0.5D) > 64.0D) return false;
		return !(player instanceof ServerPlayer server) || cradle.seats(server);
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (player instanceof ServerPlayer server && cradle != null && cradle.seats(server)) cradle.handBack();
	}

	/** The head slot's view of the seated Staff's fitting: what it holds is the Staff's component. */
	private static final class CradleFitting implements Container {
		private final StaffCradleBlockEntity cradle;

		CradleFitting(StaffCradleBlockEntity cradle) {
			this.cradle = cradle;
		}

		@Override
		public int getContainerSize() {
			return 1;
		}

		@Override
		public boolean isEmpty() {
			return cradle.fitting().isEmpty();
		}

		@Override
		public ItemStack getItem(int slot) {
			return slot == 0 ? cradle.fitting() : ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItem(int slot, int amount) {
			return slot == 0 && amount > 0 ? cradle.takeFitting() : ItemStack.EMPTY;
		}

		@Override
		public ItemStack removeItemNoUpdate(int slot) {
			return slot == 0 ? cradle.takeFitting() : ItemStack.EMPTY;
		}

		@Override
		public void setItem(int slot, ItemStack stack) {
			if (slot == 0) cradle.setFitting(stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public void setChanged() {
		}

		@Override
		public boolean stillValid(Player player) {
			return true;
		}

		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return slot == 0 && cradle.acceptsFitting(stack);
		}

		/** Never empties the head: a fitting leaves only into a hand or the inventory. */
		@Override
		public void clearContent() {
		}
	}
}
