package com.vincenthuto.hemomancy.common.capability.player.harbinger.manip;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import com.vincenthuto.hemomancy.common.capability.block.vein.VeinLocation;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import net.minecraft.core.BlockPos;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface IKnownManipulations {

	/** Flags owner-visible state as changed outside the setters; PlayerStateSync sends it at the end of the tick. */
	default void markSyncDirty() {
	}

	default boolean isSyncDirty() {
		return false;
	}

	default void clearSyncDirty() {
	}

	public BlockPos getLastVeinMineStart();

	public void setLastVeinMineStart(BlockPos newPos);

	public void setCapa(IKnownManipulations old);

	public boolean doesListContainName(LinkedHashMap<BloodManipulation, ManipLevel> knownList, BloodManipulation manip);

	public LinkedHashMap<BloodManipulation, ManipLevel> getKnownManips();

	public List<ManipLevel> getLevelList();

	public ManipLevel getManipLevel(BloodManipulation manip);

	public List<BloodManipulation> getManipList();

	public BloodManipulation getSelectedManip();

	public ManipLevel getSelectedManipLevel();

	public VeinLocation getSelectedVein();

	public List<BlockPos> getVeinBlockList();

	public List<VeinLocation> getVeinList();

	public List<String> getVeinNameList();

	public void incrSelectedManipLevel(int incr);

	public String getActiveAvatarForm();

	public void setActiveAvatarForm(String manipulationId);

	default void setAvatarActive(boolean avatarActive) {
		setActiveAvatarForm(avatarActive ? "summon_avatar" : "");
	}

	/** The verb the Living Staff channels and whose cell hand the inner ring conjures; its own state, never a selection (CL-2). */
	public Verb getActiveVerb();

	public void setActiveVerb(Verb verb);

	/** How the Living Staff is held: the weapon grip's moveset or the open grip's two verbs (blood moveset, stage 1). */
	public StaffGrip getStaffGrip();

	public void setStaffGrip(StaffGrip grip);

	/**
	 * The Temper whose moveset the Living Staff plays, set at the Staff Cradle with the Staff seated (the owner's
	 * correction, 2026-11-27); {@code null} for none, when every slot is plain blood. Never set by the radial.
	 */
	public EnumBloodTemper getMovesetTemper();

	/** Sets the Staff's active Temper; {@code null} for plain blood. Only {@code CradleMoveset} calls this in play. */
	public void setMovesetTemper(EnumBloodTemper temper);

	/**
	 * The heavy family chosen at the Staff Cradle for {@code temper}, as a registry name; {@code ""} when none is
	 * chosen. Read through {@code Moveset.activeFamily}, which falls back when the choice is no longer known.
	 */
	public String getMovesetHeavy(EnumBloodTemper temper);

	/** Chooses {@code familyId} as {@code temper}'s heavy family; blank or {@code null} clears the choice. */
	public void setMovesetHeavy(EnumBloodTemper temper, String familyId);

	/** Every chosen heavy family, Temper to registry name, unmodifiable: for saving, the death copy and the owner sync. */
	public Map<EnumBloodTemper, String> getMovesetHeavies();

	/**
	 * The form chosen to answer for the mastery family {@code baselineId} (blood moveset, stage 3), as a registry name;
	 * {@code ""} when none is chosen. Read through {@code Moveset.variant}, which falls back to the baseline when the
	 * chosen form is not (or no longer) unlocked.
	 */
	public String getFamilyVariant(String baselineId);

	/** Chooses {@code formId} for the family {@code baselineId}; blank or {@code null} clears the choice. */
	public void setFamilyVariant(String baselineId, String formId);

	/** Every chosen family variant, baseline to form, unmodifiable: for saving, the death copy and the owner sync. */
	public Map<String, String> getFamilyVariants();

	public void setKnownManips(LinkedHashMap<BloodManipulation, ManipLevel> knownManips);

	public Set<String> getGrandfatheredFamilyForms();

	public void setGrandfatheredFamilyForms(Set<String> forms);

	default boolean isManipulationAvailable(BloodManipulation manipulation) {
		if (manipulation == null || !doesListContainName(getKnownManips(), manipulation)) return false;
		var form = ManipulationFamilyRegistry.form(manipulation.getName());
		if (form.isEmpty() || getGrandfatheredFamilyForms().contains(manipulation.getName())) return true;
		String baselineId = ManipulationFamilyRegistry.baselineId(manipulation.getName());
		BloodManipulation baseline = getManipList().stream()
				.filter(known -> known != null && baselineId.equals(known.getName())).findFirst().orElse(null);
		ManipLevel level = baseline == null ? null : getManipLevel(baseline);
		return level != null && level.getCurrentLevel() >= form.orElseThrow().requiredLevel();
	}

	public void setSelectedManip(BloodManipulation selectedManip);

	public void setSelectedManipLevel(int level);

	public void setSelectedVein(VeinLocation selectedVein);

	public void setVeinList(List<VeinLocation> dimPos);

	// ── Equipped manipulation slots ──

	/** Returns the list of manipulation names currently equipped in the player's limited slots. */
	public List<String> getEquippedManipNames();

	/** Overwrites the equipped manipulation name list. */
	public void setEquippedManipNames(List<String> names);

	public List<MemorySlotRef> getEquippedMemoryRefs();

	public void setEquippedMemoryRefs(List<MemorySlotRef> refs);

	public MemorySlotRef getSelectedMemoryRef();

	public void setSelectedMemoryRef(MemorySlotRef ref);

	public boolean isMemoryEquipped(MemorySlotRef ref);

	public boolean equipMemory(MemorySlotRef ref, int maxSlots);

	public boolean unequipMemory(MemorySlotRef ref);

	/** Returns {@code true} if the given manipulation is currently equipped. */
	public boolean isManipEquipped(BloodManipulation manip);

	/**
	 * Attempts to equip a manipulation by name into a free slot.
	 *
	 * @return {@code true} if the manipulation was equipped, {@code false} if no free slot
	 */
	public boolean equipManip(String manipName, int maxSlots);

	/** Removes a manipulation from the equipped slots. */
	public boolean unequipManip(String manipName);

	public boolean isPassiveActive(String manipName);

	/** Toggles an equipped passive and returns its new active state. */
	public boolean togglePassive(String manipName);

	// Synaptic memory loadouts

	public List<ManipulationLoadout> getLoadouts();

	public void setLoadouts(List<ManipulationLoadout> loadouts);

	public ManipulationLoadout getLoadout(int slotIndex);

	public void setLoadout(int slotIndex, ManipulationLoadout loadout);

}
