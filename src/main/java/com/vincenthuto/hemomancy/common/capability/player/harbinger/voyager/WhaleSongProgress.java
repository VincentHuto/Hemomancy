package com.vincenthuto.hemomancy.common.capability.player.harbinger.voyager;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/**
 * A player's Long Dive and whale sin (2026-12-10): whether a Voyager's quest was taken, the recording time banked beside
 * the whales, whether a whale song was recorded and heard aboard, whether the Whalesong Scrimshaw was ever earned, and
 * the mark of Mnemonic Drowning. Copied on death, so neither the quest nor the mark is lost to it. Read and change it
 * through {@code LongDive} and {@code WhaleSin}; nothing on the client reads it.
 */
public class WhaleSongProgress implements INBTSerializable<CompoundTag> {
	private static final String ACCEPTED = "Accepted";
	private static final String RECORD_TICKS = "RecordTicks";
	private static final String RECORDED = "Recorded";
	private static final String HEARD = "Heard";
	private static final String CHARM_EARNED = "CharmEarned";
	private static final String DROWNING = "Drowning";

	private boolean accepted;
	private int recordTicks;
	private boolean recorded;
	private boolean heard;
	private boolean charmEarned;
	private boolean drowning;

	public boolean accepted() {
		return accepted;
	}

	public void setAccepted(boolean accepted) {
		this.accepted = accepted;
	}

	/** Recording time banked beside a living whale, in ticks; kept when the player leaves and comes back. */
	public int recordTicks() {
		return recordTicks;
	}

	public void setRecordTicks(int recordTicks) {
		this.recordTicks = Math.max(0, recordTicks);
	}

	/** A blank cylinder carved itself into a whale song for this player, and it has not yet been handed in. */
	public boolean recorded() {
		return recorded;
	}

	public void setRecorded(boolean recorded) {
		this.recorded = recorded;
	}

	/** The player heard their recording played on a Clairaudiograph (step 3). */
	public boolean heard() {
		return heard;
	}

	public void setHeard(boolean heard) {
		this.heard = heard;
	}

	/** A Voyager has carved the player a Whalesong Scrimshaw at least once. */
	public boolean charmEarned() {
		return charmEarned;
	}

	public void setCharmEarned(boolean charmEarned) {
		this.charmEarned = charmEarned;
	}

	/** Marked with Mnemonic Drowning for striking a whale with the harpoon. */
	public boolean drowning() {
		return drowning;
	}

	public void setDrowning(boolean drowning) {
		this.drowning = drowning;
	}

	@Override
	public CompoundTag serializeNBT(HolderLookup.Provider provider) {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean(ACCEPTED, accepted);
		tag.putInt(RECORD_TICKS, recordTicks);
		tag.putBoolean(RECORDED, recorded);
		tag.putBoolean(HEARD, heard);
		tag.putBoolean(CHARM_EARNED, charmEarned);
		tag.putBoolean(DROWNING, drowning);
		return tag;
	}

	@Override
	public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
		accepted = tag.getBoolean(ACCEPTED);
		recordTicks = Math.max(0, tag.getInt(RECORD_TICKS));
		recorded = tag.getBoolean(RECORDED);
		heard = tag.getBoolean(HEARD);
		charmEarned = tag.getBoolean(CHARM_EARNED);
		drowning = tag.getBoolean(DROWNING);
	}
}
