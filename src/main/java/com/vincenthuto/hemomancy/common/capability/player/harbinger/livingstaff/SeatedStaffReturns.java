package com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff;

import com.vincenthuto.hemomancy.common.capability.PendingDelivery;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A Living Staff on its way back from a Staff Cradle, kept in the world by its owner's UUID. Whatever takes the Staff
 * out of a Cradle (the menu closing, the block breaking, the owner leaving, dying or going out of reach, the chunk
 * unloading) owes it here first, then the {@link #CLAIM} hands it over: to a living player, outside an observational
 * Chamber visit, counting only what lands, never dropped. An owner who is offline gets it at their next login. The
 * Staff is in exactly one place at a time: the Cradle, this ledger or the player's inventory.
 */
public final class SeatedStaffReturns extends SavedData {
	private static final String DATA_NAME = "hemomancy_seated_staff_returns";
	private static final SavedData.Factory<SeatedStaffReturns> FACTORY =
			new SavedData.Factory<>(SeatedStaffReturns::new, SeatedStaffReturns::load, null);

	/** The Staff owed back to its owner, delivered like any other earned item. */
	public static final PendingDelivery.Claim CLAIM = new PendingDelivery.Claim("seated_staff_returns",
			player -> get(player.server).owed(player.getUUID()), player -> true,
			(player, left) -> get(player.server).settle(player.getUUID(), left));

	private final Map<UUID, List<ItemStack>> owed = new HashMap<>();
	/**
	 * Seatings whose Staff went back while a saved copy may still sit in a Cradle on disk, each with the game time it
	 * may be forgotten at: a return during an unload is kept until that Cradle loads again; any other, for as long as a
	 * chunk save that predates it can still be what a restart loads.
	 */
	private final Map<UUID, Long> returnedSeatings = new HashMap<>();
	/** How long a return outside an unload is remembered: two autosaves. */
	public static final long RETURN_MEMORY_TICKS = 12_000L;

	public static SeatedStaffReturns get(MinecraftServer server) {
		return server.overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
	}

	/** Owes {@code staff} to {@code owner}, then hands it over at once when they are online and able to take it. */
	public static void handBack(MinecraftServer server, UUID owner, ItemStack staff, UUID seating, boolean unloading) {
		if (server == null || owner == null || staff == null || staff.isEmpty()) return;
		SeatedStaffReturns data = get(server);
		long now = server.overworld().getGameTime();
		data.returnedSeatings.values().removeIf(until -> until <= now);
		data.owe(owner, staff);
		if (seating != null) data.returnedSeatings.put(seating, unloading ? Long.MAX_VALUE : now + RETURN_MEMORY_TICKS);
		data.setDirty();
		ServerPlayer player = server.getPlayerList().getPlayer(owner);
		if (player != null) PendingDelivery.deliver(player, CLAIM);
	}

	void owe(UUID owner, ItemStack staff) {
		owed.computeIfAbsent(owner, id -> new ArrayList<>()).add(staff.copy());
		setDirty();
	}

	/**
	 * Whether {@code seating}'s Staff has already gone back; forgets it, since the one Cradle copy that asks is cleared.
	 */
	public boolean forgetReturned(UUID seating) {
		if (seating == null || returnedSeatings.remove(seating) == null) return false;
		setDirty();
		return true;
	}

	/** What is owed to {@code owner}, as copies. */
	public List<ItemStack> owed(UUID owner) {
		List<ItemStack> stacks = owed.get(owner);
		return stacks == null ? List.of() : stacks.stream().map(ItemStack::copy).toList();
	}

	void settle(UUID owner, List<ItemStack> left) {
		if (left.isEmpty()) owed.remove(owner);
		else owed.put(owner, new ArrayList<>(left.stream().map(ItemStack::copy).toList()));
		setDirty();
	}

	public static SeatedStaffReturns load(CompoundTag tag, HolderLookup.Provider provider) {
		SeatedStaffReturns data = new SeatedStaffReturns();
		CompoundTag players = tag.getCompound("Owed");
		for (String key : players.getAllKeys()) {
			UUID id;
			try {
				id = UUID.fromString(key);
			} catch (IllegalArgumentException ignored) {
				continue;
			}
			List<ItemStack> stacks = new ArrayList<>();
			ListTag list = players.getList(key, Tag.TAG_COMPOUND);
			for (int i = 0; i < list.size(); i++) ItemStack.parse(provider, list.getCompound(i)).ifPresent(stacks::add);
			if (!stacks.isEmpty()) data.owed.put(id, stacks);
		}
		ListTag seatings = tag.getList("Returned", Tag.TAG_COMPOUND);
		for (int i = 0; i < seatings.size(); i++) {
			CompoundTag seating = seatings.getCompound(i);
			if (seating.hasUUID("Id")) data.returnedSeatings.put(seating.getUUID("Id"), seating.getLong("Until"));
		}
		return data;
	}

	@Override
	@Nonnull
	public CompoundTag save(@Nonnull CompoundTag tag, HolderLookup.Provider provider) {
		CompoundTag players = new CompoundTag();
		for (Map.Entry<UUID, List<ItemStack>> entry : owed.entrySet()) {
			ListTag list = new ListTag();
			for (ItemStack stack : entry.getValue()) if (!stack.isEmpty()) list.add(stack.save(provider));
			if (!list.isEmpty()) players.put(entry.getKey().toString(), list);
		}
		tag.put("Owed", players);
		ListTag seatings = new ListTag();
		for (Map.Entry<UUID, Long> seating : returnedSeatings.entrySet()) {
			CompoundTag entry = new CompoundTag();
			entry.putUUID("Id", seating.getKey());
			entry.putLong("Until", seating.getValue());
			seatings.add(entry);
		}
		tag.put("Returned", seatings);
		return tag;
	}
}
