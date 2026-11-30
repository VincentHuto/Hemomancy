package com.vincenthuto.hemomancy.common.tile.harbinger.crafting;

import com.vincenthuto.hemomancy.common.tile.HemoContainerBlockEntity;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.RecipeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.EnzymeItem;
import com.vincenthuto.hemomancy.common.item.harbinger.RecycledEnzymeItem;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.IMorphling;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingBloodBondingRules;
import com.vincenthuto.hemomancy.common.item.harbinger.morphlings.MorphlingItem;
import com.vincenthuto.hemomancy.common.menu.tile.crafting.MorphlingIncubatorMenu;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hemomancy.common.recipe.IncubatorRecipe;
import com.vincenthuto.hemomancy.common.tile.IBloodContainerSlotAccess;
import com.vincenthuto.hemomancy.common.tile.IBloodReservoir;
import com.vincenthuto.hutoslib.client.particle.util.HLParticleUtils;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class MorphlingIncubatorBlockEntity extends HemoContainerBlockEntity implements IBloodReservoir, IBloodContainerSlotAccess {

	static final String TAG_BLOOD_LEVEL = "bloodLevel";
	public static final int CRAFT_TIME = 200;
	private static final int ENZYME_TIME_BASE = 100;
	private static final int ENZYME_TIME_PER_ITEM = 60;
	public static final float BLOOD_COST_PER_TICK = 0.5f;
	private static final ParticleColor BLOOD = new ParticleColor(150, 14, 26);
	private static final ParticleColor PALE_SPORE = new ParticleColor(214, 196, 150);
	private static final ParticleColor CRIMSON_SPORE = new ParticleColor(150, 40, 58);

	// Slot layout:
	// 0 = center (polyp or morphling)
	// 1-4 = catalysts / enzymes
	// 5 = output
	// 6 = blood flask/gourd
	public static final int SLOT_CENTER = 0;
	public static final int SLOT_CATALYST_START = 1;
	public static final int SLOT_CATALYST_END = 4;
	public static final int SLOT_OUTPUT = 5;
	public static final int SLOT_BLOOD = 6;
	public static final int SLOT_FLASK_OUTPUT = 7;
	public static final int INVENTORY_SIZE = 8;

	public NonNullList<ItemStack> inventory = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);

	int craftingProgress;
	int craftingTotalTime;
	int mode; // 0 = idle, 1 = polyp crafting, 2 = enzyme feeding
	int enzymeFeedStatus;
	int selectedEnzymeMask;
	float targetEnzymePower;
	boolean enzymeSnapshotReady;
	final double[] enzymeContributions = new double[SLOT_CATALYST_END - SLOT_CATALYST_START + 1];

	public final ContainerData dataAccess = new ContainerData() {
		@Override
		public int get(int index) {
			return switch (index) {
				case 0 -> craftingProgress;
				case 1 -> craftingTotalTime;
				case 2 -> mode;
				case 3 -> enzymeFeedStatus;
				default -> 0;
			};
		}

		@Override
		public int getCount() {
			return 4;
		}

		@Override
		public void set(int index, int val) {
			switch (index) {
				case 0 -> craftingProgress = val;
				case 1 -> craftingTotalTime = val;
				case 2 -> mode = val;
				case 3 -> enzymeFeedStatus = val;
			}
		}
	};

	public MorphlingIncubatorBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.morphling_incubator.get(), pos, state);
	}

	// ---- Lazy capability access ----

	@Nullable
	private IBloodVolume resolveVolume() {
		return HemoCapabilityAccess.getBloodVolume(this).orElse(null);
	}

	// ---- Ticking ----

	public static void clientTick(Level level, BlockPos worldPosition, BlockState state,
			MorphlingIncubatorBlockEntity self) {
		long gameTime = level.getGameTime();
		int progress = self.craftingProgress;
		int index = 0;
		for (ItemStack stack : self.getCatalystStacks()) {
			if (stack.isEmpty()) continue;
			Vec3 at = catalystOrbit(worldPosition, index++, progress, gameTime);
			level.addParticle(HemoParticleData.ember(ParticleColor.PURPLE, 2, 0.12f, 14), at.x, at.y, at.z, 0, 0, 0);
			if (progress > 0 && progress < 25) {
				// Crumbs of the catalyst being drawn into the tank.
				for (Vec3 v : HLParticleUtils.randomSphere(4, 0.25f, 0.25f)) {
					level.addParticle(new net.minecraft.core.particles.ItemParticleOption(
							net.minecraft.core.particles.ParticleTypes.ITEM, stack), at.x + v.x, at.y + v.y, at.z + v.z, 0, 0, 0);
				}
			}
		}
		if (!self.getCenterStack().isEmpty() && gameTime % 4 == 0) {
			level.addParticle(HemoParticleData.emberSpark(PALE_SPORE, 0.031F, 0.6F, 30), worldPosition.getX() + 0.5,
					worldPosition.getY() + incubatedItemY(gameTime), worldPosition.getZ() + 0.5, 0, 0.005, 0);
		}
	}

	/**
	 * Height in the tank of the incubated item's centre, bobbing in the blood: 11 px, the centre of the art's
	 * "Suspended polyp reference" (tools/model_export/morphling_incubator.py ITEM_Y).
	 */
	public static float incubatedItemY(float time) {
		return 11F / 16F + (float) Math.sin(time * 0.06F) * 0.4F / 16F;
	}

	/**
	 * Where the {@code index}-th present catalyst circles the incubator: it closes in on the tank as the craft counts
	 * down from {@code progress} and bobs with the game time.
	 */
	public static Vec3 catalystOrbit(BlockPos pos, int index, double progress, long gameTime) {
		float radius = 1.5f;
		float t = (float) progress * 0.125f;
		if (t < 1.5 && t > 0) {
			radius = radius - (1.5f - t);
		}
		double angle = t + index * Math.PI / 2;
		double bob = index % 2 == 0 ? Math.sin(gameTime * 0.1f) * 0.1f : Math.cos(gameTime * 0.1f) * 0.1f;
		return new Vec3(pos.getX() + 0.5f + radius * Math.cos(angle), pos.getY() + 1 + bob,
				pos.getZ() + 0.5f + radius * Math.sin(angle));
	}

	@Override
	public void onLoad() {
		IBloodVolume vol = resolveVolume();
		if (vol != null) {
			vol.setActive(true);
			// A working buffer (core-loop Track 3): a few crafts' worth, topped by a suture or filled and spent.
			vol.setMaxBloodVolume(com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.routing.BloodRoutingRules.DEFAULT_WORKING_RESERVE);
		}
	}

	public static void serverTick(Level level, BlockPos pos, BlockState blockState, MorphlingIncubatorBlockEntity te) {
		// Process blood flask / gourd in the blood slot
		te.processBloodSlot();

		boolean changed = false;

		if (te.craftingProgress > 0) {
			// Check blood — consume per tick
			IBloodVolume vol = te.resolveVolume();
			if (vol != null && vol.getBloodVolume() >= BLOOD_COST_PER_TICK) {
				vol.subtractBloodVolume(BLOOD_COST_PER_TICK);
				te.craftingProgress--;
				changed = true;

				ServerLevel server = (ServerLevel) level;
				server.sendParticles(HemoParticleData.sporiticSpore(PALE_SPORE),
						pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 2, 0.17, 0.17, 0.17, 0.01);

				if (te.craftingProgress <= 0) {
					// A Morphling is born: wet and alive.
					HLParticleUtils.spawnPoof(server, pos, HemoParticleData.bloodCell(BLOOD));
					for (int i = 0; i < 8; i++) {
						server.sendParticles(HemoParticleData.serpent(CRIMSON_SPORE),
								pos.getX() + 0.5 + (server.random.nextDouble() - 0.5) * 0.4, pos.getY() + 1.0,
								pos.getZ() + 0.5 + (server.random.nextDouble() - 0.5) * 0.4, 0,
								(server.random.nextDouble() - 0.5) * 0.02, 0.04, (server.random.nextDouble() - 0.5) * 0.02, 1.0);
					}
					te.finishCrafting();
				}
			}
			// Not enough blood — pause (don't reset progress)
		} else {
			// Try to start a new craft
			int previousFeedStatus = te.enzymeFeedStatus;
			if (te.tryStartPolypCraft()) {
				changed = true;
			} else if (te.tryStartEnzymeFeed()) {
				changed = true;
			} else {
				if (te.mode != 0) {
					te.mode = 0;
					changed = true;
				}
			}
			if (te.enzymeFeedStatus != previousFeedStatus) changed = true;
		}

		if (changed) {
			te.sendUpdates();
			setChanged(level, pos, blockState);
		}
	}

	// ---- Blood slot processing ----

	private void processBloodSlot() {
		if (processBloodContainerInputSlot(this, this)) sendUpdates();
	}

	@Override
	public int getBloodContainerInputSlot() {
		return SLOT_BLOOD;
	}

	@Override
	public int getEmptyBloodContainerOutputSlot() {
		return SLOT_FLASK_OUTPUT;
	}

	@Override
	public boolean acceptsBloodGourdInput() {
		return true;
	}

	// ---- Polyp crafting ----

	private boolean tryStartPolypCraft() {
		IncubatorRecipe recipe = findMatchingRecipe();
		if (recipe != null && inventory.get(SLOT_OUTPUT).isEmpty()) {
			craftingProgress = CRAFT_TIME;
			craftingTotalTime = CRAFT_TIME;
			mode = 1;
			return true;
		}
		return false;
	}

	@Nullable
	public IncubatorRecipe findMatchingRecipe() {
		ItemStack center = inventory.get(SLOT_CENTER);
		if (center.isEmpty() || center.getItem() != ItemInit.morphling_polyp.get()) {
			return null;
		}
		List<Item> catalysts = collectCatalystItems();
		if (catalysts.isEmpty()) {
			return null;
		}
		if (level == null) return null;
		for (var recipeHolder : level.getRecipeManager().getAllRecipesFor(RecipeInit.incubator_recipe_type.get())) {
			if (recipeHolder.value().matchesCatalysts(catalysts)) {
				return recipeHolder.value();
			}
		}
		return null;
	}

	private List<Item> collectCatalystItems() {
		List<Item> items = new ArrayList<>();
		for (int i = SLOT_CATALYST_START; i <= SLOT_CATALYST_END; i++) {
			ItemStack stack = inventory.get(i);
			if (!stack.isEmpty()) {
				items.add(stack.getItem());
			}
		}
		return items;
	}

	// ---- Enzyme feeding ----

	private boolean tryStartEnzymeFeed() {
		ItemStack center = inventory.get(SLOT_CENTER);
		if (center.isEmpty() || !(center.getItem() instanceof IMorphling morphling)) {
			enzymeFeedStatus = 0;
			return false;
		}
		int maturity = MorphlingItem.getMaturityLevel(center);
		targetEnzymePower = MorphlingBloodBondingRules.nextEnzymeTarget(maturity, MorphlingItem.MATURITY_THRESHOLDS);
		if (targetEnzymePower < 0.0F) {
			enzymeFeedStatus = 3;
			return false;
		}
		if (!MorphlingItem.isBondingReady(center)) {
			enzymeFeedStatus = 1;
			return false;
		}
		if (!inventory.get(SLOT_OUTPUT).isEmpty()) {
			enzymeFeedStatus = 0;
			return false;
		}

		if (!enzymeSnapshotReady) {
			snapshotEnzymeContributions(morphling);
		}
		CompoundTag tag = center.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		double neededPower = Math.max(0.0D, targetEnzymePower - tag.getFloat("EnzymePower"));
		selectedEnzymeMask = MorphlingBloodBondingRules.selectEnzymeSlots(enzymeContributions, neededPower);
		if (selectedEnzymeMask == 0) {
			enzymeFeedStatus = 2;
			return false;
		}

		int enzymeCount = Integer.bitCount(selectedEnzymeMask);
		int totalTime = ENZYME_TIME_BASE + (enzymeCount * ENZYME_TIME_PER_ITEM);
		craftingProgress = totalTime;
		craftingTotalTime = totalTime;
		mode = 2;
		enzymeFeedStatus = 4;
		return true;
	}

	private void snapshotEnzymeContributions(IMorphling morphling) {
		EnumBloodTemper preferred = morphling.getPreferredTemper();
		EnumBloodTemper secondary = morphling.getSecondaryTemper();
		for (int slot = SLOT_CATALYST_START; slot <= SLOT_CATALYST_END; slot++) {
			ItemStack stack = inventory.get(slot);
			double contribution = 0.0D;
			if (stack.getItem() instanceof EnzymeItem enzyme) {
				contribution = MorphlingItem.calculateEffectivePower(
						enzyme.getAmount(), enzyme.getTend(), preferred, secondary);
			} else if (stack.getItem() instanceof RecycledEnzymeItem recycled) {
				contribution = MorphlingItem.calculateEffectivePower(
						recycled.getAmount(stack), recycled.getTend(stack), preferred, secondary);
			}
			enzymeContributions[slot - SLOT_CATALYST_START] = contribution;
		}
		enzymeSnapshotReady = true;
	}

	// ---- Finish crafting ----

	private void finishCrafting() {
		if (mode == 1) {
			finishPolypCraft();
		} else if (mode == 2) {
			finishEnzymeFeed();
			clearEnzymeSnapshot();
		}
		craftingProgress = 0;
		craftingTotalTime = 0;
		mode = 0;
		sendUpdates();
	}

	private void finishPolypCraft() {
		IncubatorRecipe recipe = findMatchingRecipe();
		if (recipe == null) {
			return;
		}

		// Consume center polyp
		inventory.get(SLOT_CENTER).shrink(1);

		// Consume catalysts
		for (int i = SLOT_CATALYST_START; i <= SLOT_CATALYST_END; i++) {
			inventory.get(i).shrink(1);
		}

		// Place result in output
		inventory.set(SLOT_OUTPUT, recipe.getResultItemStack().copy());
	}

	private void finishEnzymeFeed() {
		ItemStack center = inventory.get(SLOT_CENTER);
		if (center.isEmpty() || !(center.getItem() instanceof IMorphling) || selectedEnzymeMask == 0) return;
		int enzymeCount = Integer.bitCount(selectedEnzymeMask);

		for (int i = SLOT_CATALYST_START; i <= SLOT_CATALYST_END; i++) {
			int bit = 1 << (i - SLOT_CATALYST_START);
			if ((selectedEnzymeMask & bit) != 0) {
				ItemStack stack = inventory.get(i);
				if (!(stack.getItem() instanceof EnzymeItem) && !(stack.getItem() instanceof RecycledEnzymeItem)) {
					return;
				}
			}
		}
		for (int i = SLOT_CATALYST_START; i <= SLOT_CATALYST_END; i++) {
			if ((selectedEnzymeMask & (1 << (i - SLOT_CATALYST_START))) != 0) inventory.get(i).shrink(1);
		}

		// Remove center morphling and create enhanced copy in output
		ItemStack result = center.copy();

		// Store enzyme power as NBT on the morphling
		CompoundTag tag = result.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
		tag.putFloat("EnzymePower", targetEnzymePower);
		int existingFeedings = tag.getInt("EnzymeFeedings");
		tag.putInt("EnzymeFeedings", existingFeedings + enzymeCount);
		tag.remove(MorphlingItem.WILD_BOUND_KEY);
		result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		MorphlingItem.resetBondingProgress(result, MorphlingItem.getMaturityLevel(result));
		if (level != null) {
			MorphlingItem.markFedNow(result, level.getGameTime());
		}

		// Move center to output
		inventory.set(SLOT_CENTER, ItemStack.EMPTY);
		inventory.set(SLOT_OUTPUT, result);
		clearEnzymeSnapshot();
	}

	private void clearEnzymeSnapshot() {
		enzymeSnapshotReady = false;
		selectedEnzymeMask = 0;
		targetEnzymePower = 0.0F;
		for (int i = 0; i < enzymeContributions.length; i++) enzymeContributions[i] = 0.0D;
	}

	// ---- Inventory helpers (for renderer) ----

	public ItemStack getCenterStack() {
		return inventory.get(SLOT_CENTER);
	}

	public List<ItemStack> getCatalystStacks() {
		return inventory.subList(SLOT_CATALYST_START, SLOT_CATALYST_END + 1);
	}

	// ---- Container implementation ----

	@Override
	public int getContainerSize() {
		return INVENTORY_SIZE;
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : inventory) {
			if (!stack.isEmpty()) return false;
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return inventory.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = ContainerHelper.removeItem(inventory, slot, amount);
		if (!removed.isEmpty()) resetForInputChange(slot);
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		ItemStack removed = ContainerHelper.takeItem(inventory, slot);
		if (!removed.isEmpty()) resetForInputChange(slot);
		return removed;
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		ItemStack oldStack = inventory.get(slot);
		boolean isSameItem = !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, oldStack);
		inventory.set(slot, stack);
		if (stack.getCount() > getMaxStackSize()) {
			stack.setCount(getMaxStackSize());
		}
		// Reset crafting progress when an input slot changes during active crafting
		if (!isSameItem && (slot == SLOT_CENTER || (slot >= SLOT_CATALYST_START && slot <= SLOT_CATALYST_END))) {
			resetForInputChange(slot);
		}
	}

	private void resetForInputChange(int slot) {
		if (slot != SLOT_CENTER && (slot < SLOT_CATALYST_START || slot > SLOT_CATALYST_END)) return;
		clearEnzymeSnapshot();
		enzymeFeedStatus = 0;
		if (craftingProgress > 0) {
			craftingProgress = 0;
			craftingTotalTime = 0;
			mode = 0;
		}
		setChanged();
	}

	@Override
	public boolean stillValid(Player player) {
		if (this.level.getBlockEntity(this.worldPosition) != this) return false;
		return player.distanceToSqr(this.worldPosition.getX() + 0.5D,
				this.worldPosition.getY() + 0.5D,
				this.worldPosition.getZ() + 0.5D) <= 64.0D;
	}

	@Override
	public void clearContent() {
		inventory.clear();
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.inventory;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.inventory = items;
	}

	@Override
	protected AbstractContainerMenu createMenu(int containerId, Inventory playerInventory) {
		return new MorphlingIncubatorMenu(containerId, playerInventory, this, this.dataAccess);
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("message.hemomancy.morphling_incubator_block_entity.morphling_incubator");
	}

	// ---- Serialization ----

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		this.inventory = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, this.inventory, registries);
		this.craftingProgress = tag.getInt("CraftProgress");
		this.craftingTotalTime = tag.getInt("CraftTotalTime");
		this.mode = tag.getInt("Mode");
		this.enzymeFeedStatus = tag.getInt("EnzymeFeedStatus");
		this.selectedEnzymeMask = tag.getInt("SelectedEnzymeMask");
		this.targetEnzymePower = tag.getFloat("TargetEnzymePower");
		this.enzymeSnapshotReady = tag.getBoolean("EnzymeSnapshotReady");
		for (int i = 0; i < enzymeContributions.length; i++) enzymeContributions[i] = tag.getDouble("EnzymeContribution" + i);
		IBloodVolume vol = resolveVolume();
		if (vol != null && tag.contains(TAG_BLOOD_LEVEL)) {
			vol.setBloodVolume(tag.getFloat(TAG_BLOOD_LEVEL));
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, this.inventory, registries);
		tag.putInt("CraftProgress", this.craftingProgress);
		tag.putInt("CraftTotalTime", this.craftingTotalTime);
		tag.putInt("Mode", this.mode);
		saveEnzymeState(tag);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		ContainerHelper.saveAllItems(tag, this.inventory, registries);
		tag.putInt("CraftProgress", this.craftingProgress);
		tag.putInt("CraftTotalTime", this.craftingTotalTime);
		tag.putInt("Mode", this.mode);
		saveEnzymeState(tag);
		IBloodVolume vol = resolveVolume();
		if (vol != null) {
			tag.putDouble(TAG_BLOOD_LEVEL, vol.getBloodVolume());
		}
		return tag;
	}

	@Override
	public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
		super.handleUpdateTag(tag, registries);
		this.inventory = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, this.inventory, registries);
		this.craftingProgress = tag.getInt("CraftProgress");
		this.craftingTotalTime = tag.getInt("CraftTotalTime");
		this.mode = tag.getInt("Mode");
		this.enzymeFeedStatus = tag.getInt("EnzymeFeedStatus");
	}

	private void saveEnzymeState(CompoundTag tag) {
		tag.putInt("EnzymeFeedStatus", enzymeFeedStatus);
		tag.putInt("SelectedEnzymeMask", selectedEnzymeMask);
		tag.putFloat("TargetEnzymePower", targetEnzymePower);
		tag.putBoolean("EnzymeSnapshotReady", enzymeSnapshotReady);
		for (int i = 0; i < enzymeContributions.length; i++) tag.putDouble("EnzymeContribution" + i, enzymeContributions[i]);
	}

	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider registries) {
		super.onDataPacket(net, pkt, registries);
		if (pkt.getTag() != null) {
			CompoundTag tag = pkt.getTag();
			IBloodVolume vol = resolveVolume();
			if (vol != null && tag.contains(TAG_BLOOD_LEVEL)) {
				vol.setBloodVolume(tag.getFloat(TAG_BLOOD_LEVEL));
			}
		}
	}

	// ---- Blood access ----

	@Nullable
	public IBloodVolume getBloodCapability() {
		return resolveVolume();
	}

	public double getBloodVolume() {
		IBloodVolume vol = resolveVolume();
		return vol != null ? vol.getBloodVolume() : 0;
	}

	public double getMaxBloodVolume() {
		IBloodVolume vol = resolveVolume();
		return vol != null ? vol.getMaxBloodVolume() : 0;
	}

}
