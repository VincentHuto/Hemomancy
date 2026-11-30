package com.vincenthuto.hemomancy.common.tile.harbinger.crafting;

import com.vincenthuto.hemomancy.common.tile.HemoContainerBlockEntity;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.ArmatureGeometry;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.entity.utility.ArmatureRestraintEntity;
import com.vincenthuto.hemomancy.common.init.BlockEntityInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodyFlaskItem;
import com.vincenthuto.hemomancy.common.item.harbinger.armor.CleatsFitting;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.BloodGourdItem;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hemomancy.common.recipe.ArmatureUpgradeRecipe;
import com.vincenthuto.hemomancy.common.recipe.ArmatureUpgradeRules;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.StationTierProperty;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.UpgradeStation;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.UpgradeableStation;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.HematicArmatureBlock;
import com.vincenthuto.hemomancy.common.tile.BloodContainerTransfer;
import com.vincenthuto.hemomancy.common.tile.IBloodContainerSlotAccess;
import com.vincenthuto.hemomancy.common.tile.IBloodReservoir;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import com.vincenthuto.hutoslib.common.registry.HLItemInit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

public class HematicArmatureBlockEntity extends HemoContainerBlockEntity implements IBloodReservoir, IBloodContainerSlotAccess,
		UpgradeableStation {
	public static final int SLOT_HEAD_REAGENT = 0;
	public static final int SLOT_CHEST_REAGENT = 1;
	public static final int SLOT_LEGS_REAGENT = 2;
	public static final int SLOT_FEET_REAGENT = 3;
	public static final int SLOT_BLOOD_INPUT = 4;
	public static final int SLOT_EMPTY_OUTPUT = 5;
	public static final int INVENTORY_SIZE = 6;
	public static final int MAX_BLOOD = 8_000;
	public static final int PROCESS_INTERVAL_TICKS = 100;
	private static final double HAND_GOURD_TRANSFER_TICKS = 20.0D;
	private static final ParticleColor CRIMSON_FLASH = new ParticleColor(214, 30, 46);
	private static final ParticleColor BOWL_FIRE = new ParticleColor(238, 98, 30);
	private static final ParticleColor BLOOD = new ParticleColor(150, 14, 26);
	private static final ParticleColor CLOT = new ParticleColor(70, 6, 14);
	private static final ParticleColor CRIMSON_SPORE = new ParticleColor(150, 40, 58);
	private static final double[][] BOWL_PARTICLE_OFFSETS = ArmatureGeometry.BOWLS;

	private static final String TAG_RESTRAINED_PLAYER = "RestrainedPlayer";
	private static final String TAG_BLOOD_LEVEL = "BloodLevel";
	private static final String TAG_ARMATURE_TIER = "ArmatureTier";
	private static final String TAG_RITE_LOCKED = "RiteLocked";
	private static final String TAG_MACHINE_IDENTITY = "MachineIdentity";
	private static final String TAG_LAST_UPGRADE_RITE = "LastUpgradeRite";

	private NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
	@Nullable
	private UUID restrainedPlayer;
	@Nullable
	private ArmatureUpgradeRules.ArmatureSlot pendingSlot;
	private int pendingBowlSlot = -1;
	private long craftStartTick = -1L;
	private boolean riteLocked;
	private UUID machineIdentity = UUID.randomUUID();
	@Nullable
	private UUID lastUpgradeRite;

	public HematicArmatureBlockEntity(BlockPos pos, BlockState state) {
		super(BlockEntityInit.hematic_armature.get(), pos, state);
	}

	public static void serverTick(Level level, BlockPos pos, BlockState state, HematicArmatureBlockEntity armature) {
		if (armature.riteLocked) return;
		boolean changed = armature.processBloodContainerInputSlot(armature, armature);
		changed |= armature.tryProcessRestrainedPlayer(level);
		if (changed) {
			armature.sendUpdates();
			setChanged(level, pos, state);
		}
	}

	private boolean tryProcessRestrainedPlayer(Level level) {
		if (restrainedPlayer == null || !(level instanceof ServerLevel serverLevel)) {
			return false;
		}
		ServerPlayer player = serverLevel.getServer().getPlayerList().getPlayer(restrainedPlayer);
		if (!isValidRestrainedPlayer(player)) {
			clearRestrainedPlayer(null);
			return true;
		}
		return processRestrainedPlayer(serverLevel, player);
	}

	/**
	 * One cycle of the Armature's work on the player it holds: the first worn piece with a matching bowl reagent is
	 * upgraded, or, when the worn boots take cleats and a bowl holds Hematic Cleats, the cleats are fitted to them.
	 */
	public boolean processRestrainedPlayer(ServerLevel serverLevel, ServerPlayer player) {
		long now = serverLevel.getGameTime();
		IBloodVolume reservoir = getBloodCapability();
		if (reservoir == null) {
			return false;
		}

		List<ArmatureUpgradeRecipe> recipes = ArmatureUpgradeRecipe.getAllRecipes(serverLevel);
		for (ArmatureUpgradeRules.ArmatureSlot slot : ArmatureUpgradeRules.processingOrder()) {
			EquipmentSlot equipmentSlot = toEquipmentSlot(slot);
			ItemStack worn = player.getItemBySlot(equipmentSlot);
			if (worn.isEmpty()) {
				continue;
			}
			MatchedUpgrade match = findMatchingUpgrade(recipes, slot, worn, player);
			if (match == null) {
				continue;
			}
			double bloodCost = match.bloodCost();
			if (reservoir.getBloodVolume() < bloodCost) {
				if (!isPendingCraft(slot, match.bowlSlot())
						|| now - craftStartTick >= PROCESS_INTERVAL_TICKS) {
					startPendingCraft(slot, match.bowlSlot(), now);
					player.sendSystemMessage(Component.translatable(
							"block.hemomancy.hematic_armature.insufficient_blood",
							(int) bloodCost).withStyle(ChatFormatting.DARK_RED));
				}
				return false;
			}

			if (!isPendingCraft(slot, match.bowlSlot())) {
				startPendingCraft(slot, match.bowlSlot(), now);
				player.sendSystemMessage(match.recipe() == null
						? Component.translatable("block.hemomancy.hematic_armature.fitting_cleats", worn.getHoverName(),
								(int) bloodCost, Component.keybind("key.sneak"))
						: Component.translatable("block.hemomancy.hematic_armature.preparing",
								match.recipe().createResult(serverLevel.registryAccess()).getHoverName(), (int) bloodCost,
								match.reagent().getHoverName(), Component.keybind("key.sneak")));
				spawnWindupEffects(serverLevel, player, match.bowlSlot(), 0.0D);
				serverLevel.playSound(null, worldPosition, SoundInit.STATION_HEMATIC_ARMATURE_START.get(),
						SoundSource.BLOCKS, 0.8F, 1.0F);
				return false;
			}

			long elapsed = now - craftStartTick;
			if (elapsed < PROCESS_INTERVAL_TICKS) {
				spawnWindupEffects(serverLevel, player, match.bowlSlot(),
						(double) elapsed / (double) PROCESS_INTERVAL_TICKS);
				return false;
			}

			Component done;
			ArmatureUpgradeRecipe recipe = match.recipe();
			if (recipe == null) {
				// A fitting keeps the worn boots and records no armor-upgrade practice (NQ-05-11).
				CleatsFitting.fit(worn);
				done = Component.translatable("block.hemomancy.hematic_armature.cleats_fitted", worn.getHoverName());
			} else {
				ItemStack upgraded = recipe.createResult(serverLevel.registryAccess());
				mergeCustomData(worn, upgraded);
				copyDamage(worn, upgraded);
				CleatsFitting.carry(worn, upgraded);
				player.setItemSlot(equipmentSlot, upgraded);
				ArtificerAssignments.onArmatureUpgrade(player, upgraded, recipe.getRequiredDegree());
				var stationProgress = HemoCapabilityAccess.stationUpgrades(player);
				stationProgress.recordUse(UpgradeStation.ARMATURE,
						com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeCatalog.ARMOR_UPGRADE);
				if (getArmatureTier().id() >= ArmatureUpgradeRules.ArmatureTier.VICAR_CONSECRATED.id())
					stationProgress.recordUse(UpgradeStation.ARMATURE,
							com.vincenthuto.hemomancy.common.tile.harbinger.crafting.upgrade.StationUpgradeCatalog.ARMOR_UPGRADE_CONSECRATED);
				done = Component.translatable("block.hemomancy.hematic_armature.upgraded", upgraded.getHoverName());
			}
			ItemStack reagent = match.reagent();
			reagent.shrink(1);
			if (reagent.isEmpty()) {
				setItem(match.bowlSlot(), ItemStack.EMPTY);
			}
			reservoir.drain(bloodCost);
			spawnUpgradeEffects(serverLevel, player, match.bowlSlot());
			serverLevel.playSound(null, worldPosition, SoundInit.STATION_HEMATIC_ARMATURE_COMPLETE.get(),
					SoundSource.BLOCKS, 0.8F, 1.0F);
			clearPendingCraft();
			player.sendSystemMessage(done.copy().withStyle(ChatFormatting.DARK_RED));
			return true;
		}
		clearPendingCraft();
		return false;
	}

	@Nullable
	private MatchedUpgrade findMatchingUpgrade(List<ArmatureUpgradeRecipe> recipes,
			ArmatureUpgradeRules.ArmatureSlot slot, ItemStack worn, Player player) {
		for (int bowlSlot : ArmatureUpgradeRules.bowlSlotsInInsertionOrder()) {
			ItemStack reagent = getItem(bowlSlot);
			if (reagent.isEmpty()) {
				continue;
			}
			ArmatureUpgradeRecipe recipe = findMatchingRecipe(recipes, slot, worn, reagent, player, getArmatureTier());
			if (recipe != null) {
				return new MatchedUpgrade(recipe, bowlSlot, reagent, recipe.getBloodCost());
			}
			if (slot == ArmatureUpgradeRules.ArmatureSlot.FEET && CleatsFitting.isCleats(reagent)
					&& CleatsFitting.canFit(worn)) {
				return new MatchedUpgrade(null, bowlSlot, reagent, CleatsFitting.BLOOD_COST);
			}
		}
		return null;
	}

	private boolean isValidRestrainedPlayer(@Nullable ServerPlayer player) {
		return player != null
				&& player.isAlive()
				&& player.getVehicle() instanceof ArmatureRestraintEntity restraint
				&& restraint.isForArmature(worldPosition);
	}

	@Nullable
	private static ArmatureUpgradeRecipe findMatchingRecipe(List<ArmatureUpgradeRecipe> recipes,
			ArmatureUpgradeRules.ArmatureSlot slot, ItemStack worn, ItemStack reagent, Player player,
			ArmatureUpgradeRules.ArmatureTier armatureTier) {
		for (ArmatureUpgradeRecipe recipe : recipes) {
			if (recipe.matchesUpgrade(slot, worn, reagent, player, armatureTier)) {
				return recipe;
			}
		}
		return null;
	}

	private void spawnUpgradeEffects(ServerLevel serverLevel, ServerPlayer player, int bowlSlot) {
		Vec3 bowl = bowlParticlePosition(bowlSlot);
		serverLevel.sendParticles(HemoParticleData.emberSpark(BOWL_FIRE, 0.05F, 1F, 20),
				bowl.x, bowl.y, bowl.z,
				14, 0.14D, 0.08D, 0.14D, 0.02D);
		serverLevel.sendParticles(HemoParticleData.darkGlow(CLOT),
				bowl.x, bowl.y + 0.04D, bowl.z,
				6, 0.10D, 0.04D, 0.10D, 0.01D);

		double playerY = player.getY() + player.getBbHeight() * 0.55D;
		serverLevel.sendParticles(HemoParticleData.hitGlow(CRIMSON_FLASH),
				player.getX(), playerY, player.getZ(),
				1, 0.0D, 0.0D, 0.0D, 0.0D);
		serverLevel.sendParticles(HemoParticleData.bloodCell(BLOOD),
				player.getX(), playerY, player.getZ(),
				24, 0.30D, 0.45D, 0.30D, 0.06D);
		serverLevel.sendParticles(HemoParticleData.darkGlow(CLOT),
				player.getX(), playerY, player.getZ(),
				12, 0.40D, 0.55D, 0.40D, 0.01D);
		serverLevel.sendParticles(HemoParticleData.sporiticSpore(CRIMSON_SPORE),
				player.getX(), playerY, player.getZ(),
				26, 0.50D, 0.68D, 0.50D, 0.02D);
	}

	private void spawnWindupEffects(ServerLevel serverLevel, ServerPlayer player, int bowlSlot, double progress) {
		if (serverLevel.getGameTime() % 5L != 0L) {
			return;
		}
		Vec3 bowl = bowlParticlePosition(bowlSlot);
		double spread = 0.04D + progress * 0.10D;
		serverLevel.sendParticles(HemoParticleData.emberSpark(BOWL_FIRE, 0.031F, 0.9F, 14),
				bowl.x, bowl.y, bowl.z,
				2, spread, 0.04D, spread, 0.005D);
		// Spores drawn from the bowl into the restrained body: the glow flies its offset back to where it spawned.
		double chestY = player.getY() + player.getBbHeight() * 0.55D;
		double reach = 0.25D + progress * 0.20D;
		for (int i = 0; i < 2; i++) {
			double x = player.getX() + (serverLevel.random.nextDouble() - 0.5D) * reach;
			double y = chestY + (serverLevel.random.nextDouble() - 0.5D) * reach;
			double z = player.getZ() + (serverLevel.random.nextDouble() - 0.5D) * reach;
			serverLevel.sendParticles(HemoParticleData.willAbsorptionGlow(CRIMSON_SPORE),
					x, y, z, 0, bowl.x - x, bowl.y - y, bowl.z - z, 1.0D);
		}
	}

	private Vec3 bowlParticlePosition(int bowlSlot) {
		int index = Math.max(0, Math.min(BOWL_PARTICLE_OFFSETS.length - 1, bowlSlot));
		double[] offset = BOWL_PARTICLE_OFFSETS[index];
		BlockState state = getBlockState();
		Direction facing = state.hasProperty(HematicArmatureBlock.FACING)
				? state.getValue(HematicArmatureBlock.FACING)
				: Direction.SOUTH;
		Vec3 rotated = rotateBowlOffset(offset[0], offset[2], facing);
		return new Vec3(
				worldPosition.getX() + 0.5D + rotated.x,
				worldPosition.getY() + offset[1],
				worldPosition.getZ() + 0.5D + rotated.z);
	}

	private static Vec3 rotateBowlOffset(double x, double z, Direction facing) {
		return switch (facing) {
			case NORTH -> new Vec3(-x, 0.0D, -z);
			case EAST -> new Vec3(z, 0.0D, -x);
			case WEST -> new Vec3(-z, 0.0D, x);
			default -> new Vec3(x, 0.0D, z);
		};
	}

	private static EquipmentSlot toEquipmentSlot(ArmatureUpgradeRules.ArmatureSlot slot) {
		return switch (slot) {
			case HEAD -> EquipmentSlot.HEAD;
			case CHEST -> EquipmentSlot.CHEST;
			case LEGS -> EquipmentSlot.LEGS;
			case FEET -> EquipmentSlot.FEET;
		};
	}

	private boolean isPendingCraft(ArmatureUpgradeRules.ArmatureSlot slot, int bowlSlot) {
		return pendingSlot == slot && pendingBowlSlot == bowlSlot && craftStartTick >= 0L;
	}

	private void startPendingCraft(ArmatureUpgradeRules.ArmatureSlot slot, int bowlSlot, long now) {
		pendingSlot = slot;
		pendingBowlSlot = bowlSlot;
		craftStartTick = now;
	}

	private void clearPendingCraft() {
		pendingSlot = null;
		pendingBowlSlot = -1;
		craftStartTick = -1L;
	}

	/** A matched piece of work; {@code recipe} is null for a cleats fitting. */
	private record MatchedUpgrade(@Nullable ArmatureUpgradeRecipe recipe, int bowlSlot, ItemStack reagent, double bloodCost) {
	}

	private static void copyDamage(ItemStack from, ItemStack to) {
		if (!from.isDamageableItem() || !to.isDamageableItem() || from.getMaxDamage() <= 0) {
			return;
		}
		float damageRatio = (float) from.getDamageValue() / (float) from.getMaxDamage();
		to.setDamageValue(Math.min(to.getMaxDamage() - 1, Math.round(damageRatio * to.getMaxDamage())));
	}

	private static void mergeCustomData(ItemStack from, ItemStack to) {
		CustomData baseData = from.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
		CustomData resultData = to.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
		CompoundTag merged = baseData.copyTag();
		merged.merge(resultData.copyTag());
		if (!merged.isEmpty()) {
			to.set(DataComponents.CUSTOM_DATA, CustomData.of(merged));
		}
	}

	public boolean insertHeldBowlItems(ServerPlayer player, InteractionHand hand) {
		if (riteLocked) return false;
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty() || BloodContainerTransfer.isFilledBloodContainer(held)
				|| BloodContainerTransfer.isBloodGourd(held)) {
			return false;
		}

		int slot = ArmatureUpgradeRules.nextInsertableBowlSlot(occupiedBowlSlots());
		if (slot < 0) {
			return false;
		}
		int moved = ArmatureUpgradeRules.insertedCountForBowl(getItem(slot).isEmpty(), held.getCount());
		if (moved <= 0) {
			return false;
		}
		ItemStack inserted = held.copy();
		inserted.setCount(moved);
		setItem(slot, inserted);
		if (!player.getAbilities().instabuild) {
			held.shrink(moved);
		}
		sendUpdates();
		return true;
	}

	private List<Boolean> occupiedBowlSlots() {
		return List.of(
				!getItem(SLOT_HEAD_REAGENT).isEmpty(),
				!getItem(SLOT_CHEST_REAGENT).isEmpty(),
				!getItem(SLOT_LEGS_REAGENT).isEmpty(),
				!getItem(SLOT_FEET_REAGENT).isEmpty());
	}

	public boolean extractMostRecentBowlItem(ServerPlayer player) {
		if (riteLocked) return false;
		for (int slot : ArmatureUpgradeRules.bowlSlotsInWithdrawalOrder()) {
			ItemStack removed = removeItemNoUpdate(slot);
			if (removed.isEmpty()) {
				continue;
			}
			giveOrDrop(player, removed);
			sendUpdates();
			return true;
		}
		return false;
	}

	public boolean useBloodContainerInHand(ServerPlayer player, InteractionHand hand) {
		if (riteLocked) return false;
		ItemStack held = player.getItemInHand(hand);
		if (held.isEmpty()) {
			return false;
		}

		IBloodVolume reservoir = getBloodCapability();
		if (reservoir == null || reservoir.isFull()) {
			return false;
		}

		if (held.getItem() instanceof BloodyFlaskItem flask) {
			double amount = flask.getAmount();
			if (!BloodContainerTransfer.canAcceptFilledContainer(
					reservoir.getBloodVolume(), reservoir.getMaxBloodVolume(), amount)) {
				return false;
			}
			if (!player.getAbilities().instabuild) {
				held.shrink(1);
				giveOrDrop(player, new ItemStack(HLItemInit.cured_clay_flask.get()));
			}
			reservoir.addBloodVolume(amount);
			sendUpdates();
			return true;
		}

		if (held.getItem() instanceof BloodGourdItem) {
			IBloodVolume gourdVolume = HemoCapabilityAccess.getBloodVolume(held).orElse(null);
			if (gourdVolume == null) {
				return false;
			}
			double transfer = BloodContainerTransfer.calculateGourdTransfer(
					gourdVolume.getBloodVolume(),
					reservoir.getBloodVolume(),
					reservoir.getMaxBloodVolume(),
					getBloodGourdInputTransferRate() * HAND_GOURD_TRANSFER_TICKS);
			if (transfer <= 0.0D) {
				return false;
			}
			gourdVolume.subtractBloodVolume(transfer);
			reservoir.addBloodVolume(transfer);
			sendUpdates();
			return true;
		}

		return false;
	}

	public ArmatureUpgradeRules.ArmatureTier getArmatureTier() {
		return ArmatureUpgradeRules.ArmatureTier.byId(StationTierProperty.stage(getBlockState()));
	}

	public boolean isRiteLocked() { return riteLocked; }
	public boolean idleForRite() { return !riteLocked && pendingSlot == null && restrainedPlayer == null; }
	@Override public boolean canReceiveBlood() { return !riteLocked; }
	@Override public boolean canProvideBlood() { return !riteLocked; }
	public UUID machineIdentity() { return machineIdentity; }
	public boolean wasUpgradedBy(@Nullable UUID riteId) { return riteId != null && riteId.equals(lastUpgradeRite); }

	public CompoundTag upgradeSnapshot(HolderLookup.Provider registries) {
		CompoundTag tag = saveWithoutMetadata(registries);
		tag.remove(TAG_RITE_LOCKED);
		tag.remove(TAG_LAST_UPGRADE_RITE);
		tag.remove("neoforge:attachments");
		// Blood lives in the attachment; keep it in the snapshot under its old key so a mid-rite change still aborts.
		IBloodVolume volume = getBloodCapability();
		if (volume != null) tag.putDouble(TAG_BLOOD_LEVEL, volume.getBloodVolume());
		return tag;
	}

	public void setRiteLocked(boolean value) {
		riteLocked = value;
		sendUpdates();
	}

	@Override public UpgradeStation upgradeStation() { return UpgradeStation.ARMATURE; }

	@Override public boolean readyForUpgradeRite(ServerLevel level, Direction riteForward) {
		return idleForRite() && getBlockState().getValue(HematicArmatureBlock.FACING) == riteForward;
	}

	@Override public void markUpgradedBy(UUID riteId) { lastUpgradeRite = riteId; setChanged(); }

	@Override public void onUpgraded(ServerPlayer owner) {
		ArtificerAssignments.onArmatureTierApplied(owner, getArmatureTier());
	}

	/** The Armature only accepts a tier while a rite holds it and nobody is restrained in it. */
	@Override public boolean completeUpgrade(int targetTier, UUID riteId) {
		if (!riteLocked || pendingSlot != null || restrainedPlayer != null) return false;
		boolean upgraded = UpgradeableStation.super.completeUpgrade(targetTier, riteId);
		if (upgraded) sendUpdates();
		return upgraded;
	}

	public boolean completeUpgrade(ArmatureUpgradeRules.ArmatureTier target, UUID riteId) {
		return target != null && completeUpgrade(target.id(), riteId);
	}

	private static void giveOrDrop(Player player, ItemStack stack) {
		if (stack.isEmpty()) {
			return;
		}
		if (!player.getInventory().add(stack)) {
			player.drop(stack, false);
		}
	}

	public void setRestrainedPlayer(UUID playerId) {
		if (riteLocked) return;
		this.restrainedPlayer = playerId;
		clearPendingCraft();
		sendUpdates();
	}

	public boolean hasRestrainedPlayer() {
		return restrainedPlayer != null;
	}

	public void clearRestrainedPlayer(@Nullable UUID playerId) {
		if (restrainedPlayer == null) return;
		if (playerId == null || restrainedPlayer.equals(playerId)) {
			restrainedPlayer = null;
			clearPendingCraft();
			sendUpdates();
		}
	}

	public AABB getRenderBoundingBox() {
		return AABB.INFINITE;
	}

	@Nullable
	@Override
	public IBloodVolume getBloodCapability() {
		return HemoCapabilityAccess.getBloodVolume(this).orElse(null);
	}

	@Override
	public int getBloodContainerInputSlot() {
		return SLOT_BLOOD_INPUT;
	}

	@Override
	public int getEmptyBloodContainerOutputSlot() {
		return SLOT_EMPTY_OUTPUT;
	}

	@Override
	public boolean acceptsBloodGourdInput() {
		return true;
	}

	@Override
	public double getBloodGourdInputTransferRate() {
		return 40D;
	}

	@Override
	public int getContainerSize() {
		return INVENTORY_SIZE;
	}

	@Override
	public boolean isEmpty() {
		for (ItemStack stack : items) {
			if (!stack.isEmpty()) {
				return false;
			}
		}
		return true;
	}

	@Override
	public ItemStack getItem(int slot) {
		return items.get(slot);
	}

	@Override
	public ItemStack removeItem(int slot, int amount) {
		ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
		if (!removed.isEmpty()) {
			setChanged();
		}
		return removed;
	}

	@Override
	public ItemStack removeItemNoUpdate(int slot) {
		return ContainerHelper.takeItem(items, slot);
	}

	@Override
	public void setItem(int slot, ItemStack stack) {
		items.set(slot, stack);
		if (stack.getCount() > getMaxStackSize()) {
			stack.setCount(getMaxStackSize());
		}
		setChanged();
	}

	@Override
	public boolean canPlaceItem(int slot, ItemStack stack) {
		if (slot == SLOT_EMPTY_OUTPUT) {
			return false;
		}
		if (slot == SLOT_BLOOD_INPUT) {
			return BloodContainerTransfer.isFilledBloodContainer(stack)
					|| BloodContainerTransfer.isBloodGourd(stack);
		}
		return slot >= SLOT_HEAD_REAGENT && slot <= SLOT_FEET_REAGENT;
	}

	@Override
	public boolean stillValid(Player player) {
		return level != null && level.getBlockEntity(worldPosition) == this
				&& player.distanceToSqr(worldPosition.getX() + 0.5,
				worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
	}

	@Override
	public void clearContent() {
		items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return items;
	}

	@Override
	protected void setItems(NonNullList<ItemStack> items) {
		this.items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
		for (int i = 0; i < Math.min(items.size(), INVENTORY_SIZE); i++) {
			this.items.set(i, items.get(i));
		}
	}

	@Override
	@Nullable
	protected AbstractContainerMenu createMenu(int id, Inventory playerInventory) {
		return null;
	}

	@Override
	protected Component getDefaultName() {
		return Component.translatable("container.hemomancy.hematic_armature");
	}

	@Override
	public void onLoad() {
		IBloodVolume volume = getBloodCapability();
		if (volume != null) {
			volume.setActive(true);
			volume.setMaxBloodVolume(MAX_BLOOD);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		restrainedPlayer = tag.hasUUID(TAG_RESTRAINED_PLAYER) ? tag.getUUID(TAG_RESTRAINED_PLAYER) : null;
		riteLocked = tag.getBoolean(TAG_RITE_LOCKED);
		if (tag.hasUUID(TAG_MACHINE_IDENTITY)) machineIdentity = tag.getUUID(TAG_MACHINE_IDENTITY);
		lastUpgradeRite = tag.hasUUID(TAG_LAST_UPGRADE_RITE) ? tag.getUUID(TAG_LAST_UPGRADE_RITE) : null;
		IBloodVolume volume = getBloodCapability();
		if (volume != null) {
			volume.setActive(true);
			volume.setMaxBloodVolume(MAX_BLOOD);
			// Saves before the attachment became the only store still carry their own copy.
			if (tag.contains(TAG_BLOOD_LEVEL)) volume.setBloodVolume(tag.getDouble(TAG_BLOOD_LEVEL));
		}
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		ContainerHelper.saveAllItems(tag, items, registries);
		if (restrainedPlayer != null) {
			tag.putUUID(TAG_RESTRAINED_PLAYER, restrainedPlayer);
		}
		tag.putBoolean(TAG_RITE_LOCKED, riteLocked);
		tag.putUUID(TAG_MACHINE_IDENTITY, machineIdentity);
		if (lastUpgradeRite != null) tag.putUUID(TAG_LAST_UPGRADE_RITE, lastUpgradeRite);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		CompoundTag tag = new CompoundTag();
		ContainerHelper.saveAllItems(tag, items, registries);
		if (restrainedPlayer != null) {
			tag.putUUID(TAG_RESTRAINED_PLAYER, restrainedPlayer);
		}
		tag.putBoolean(TAG_RITE_LOCKED, riteLocked);
		tag.putUUID(TAG_MACHINE_IDENTITY, machineIdentity);
		if (lastUpgradeRite != null) tag.putUUID(TAG_LAST_UPGRADE_RITE, lastUpgradeRite);
		IBloodVolume volume = getBloodCapability();
		if (volume != null) {
			tag.putDouble(TAG_BLOOD_LEVEL, volume.getBloodVolume());
		}
		return tag;
	}

	@Override
	public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
		super.handleUpdateTag(tag, registries);
		items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(tag, items, registries);
		restrainedPlayer = tag.hasUUID(TAG_RESTRAINED_PLAYER) ? tag.getUUID(TAG_RESTRAINED_PLAYER) : null;
		riteLocked = tag.getBoolean(TAG_RITE_LOCKED);
		if (tag.hasUUID(TAG_MACHINE_IDENTITY)) machineIdentity = tag.getUUID(TAG_MACHINE_IDENTITY);
		lastUpgradeRite = tag.hasUUID(TAG_LAST_UPGRADE_RITE) ? tag.getUUID(TAG_LAST_UPGRADE_RITE) : null;
		IBloodVolume volume = getBloodCapability();
		if (volume != null) {
			volume.setActive(true);
			volume.setMaxBloodVolume(MAX_BLOOD);
			volume.setBloodVolume(tag.getDouble(TAG_BLOOD_LEVEL));
		}
	}

	@Override
	public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt,
			HolderLookup.Provider registries) {
		if (pkt.getTag() != null) {
			handleUpdateTag(pkt.getTag(), registries);
		}
	}

}
