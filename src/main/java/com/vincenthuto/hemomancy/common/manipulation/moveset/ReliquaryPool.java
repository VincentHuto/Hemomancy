package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.verb.UnaskedSculptings;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What the Mnemonic Reliquary equips into the radial's pool (the owner's correction, 2026-11-27): every memory with an
 * R cast (Noetic and Thelemic memories, a moveset memory for its own R cast) and the selection-only tool memories,
 * which are chosen by selecting them. A Living Staff weapon form is known, never equipped: G flicks it (2026-11-28). The radial lists what is equipped; the one selected
 * entry is what R casts. Nothing here touches the Staff's moveset, which is set at the Staff Cradle ({@link CradleMoveset}).
 * Names no manipulation.
 */
public final class ReliquaryPool {
	private ReliquaryPool() {
	}

	/** What equipping a memory gives the player. */
	public enum Kind {
		/** R casts it (quick, charged, continuous, passive or Thelemic). */
		CASTS,
		/** A selection-only tool memory: selected, it gives the open grip's verbs its Sculpting. Nothing to cast. */
		TOOL,
		/** Nothing to equip: no R cast, and a tool half that answers once known. */
		NONE;

		public boolean equippable() {
			return this != NONE;
		}

		public boolean castsOnR() {
			return this == CASTS;
		}
	}

	/**
	 * What a memory is in the moveset, for its icon's frame: a family the Cradle can choose as a heavy (or a weapon form),
	 * a school or plain-blood move, a memory with an R cast of its own, or a tool.
	 */
	public enum Role {
		FAMILY,
		SCHOOL,
		CASTS,
		TOOL
	}

	/**
	 * What decides a memory's {@link Kind}, read once from its registration so the rule stays pure.
	 *
	 * @param refusesKey   its R press only says it has nothing to cast
	 * @param conjuredHand a verb's cell hand, conjured by picking its verb on the inner ring
	 * @param weaponForm   a Living Staff weapon form
	 * @param selectedOnlyTool a tool memory that answers only when selected (it acts on any face)
	 */
	public record Traits(boolean refusesKey, boolean conjuredHand, boolean weaponForm, boolean selectedOnlyTool) {
		/** A Thelemic memory: cast on R, nothing else. */
		public static final Traits THELEMIC = new Traits(false, false, false, false);

		public static Traits of(BloodManipulation registered) {
			KeyPress press = registered.getKeyPress();
			return new Traits(press == KeyPress.REFUSES, press == KeyPress.VERB_HAND, press == KeyPress.WEAPON_FORM,
					UnaskedSculptings.selectedOnly(registered));
		}
	}

	/**
	 * A weapon form is nothing to equip (G flicks it); then anything with an R cast, then a selection-only tool, else
	 * nothing. Pure. A save that equipped a form puts it down at login ({@code KnownManipulationUpkeep}).
	 */
	public static Kind kind(Traits traits) {
		if (traits.weaponForm()) return Kind.NONE;
		if (!traits.refusesKey() && !traits.conjuredHand()) return Kind.CASTS;
		if (traits.selectedOnlyTool()) return Kind.TOOL;
		return Kind.NONE;
	}

	public static Kind kind(BloodManipulation registered) {
		return registered == null || registered == BloodManipulation.BLANK ? Kind.NONE : kind(Traits.of(registered));
	}

	/** The kind of an entry; {@link Kind#NONE} for an unregistered id. A Thelemic memory casts on R. */
	public static Kind kind(MemorySlotRef ref) {
		if (ref == null || ref.id().isEmpty()) return Kind.NONE;
		if (ref.kind() == MemoryEntryKind.THELEMIC_MEMORY) return ref.thelemicMemory().map(memory -> Kind.CASTS).orElse(Kind.NONE);
		return kind(ManipulationInit.getByName(ref.id()));
	}

	/** Whether the Reliquary can equip {@code ref} into the radial's pool. */
	public static boolean equippable(MemorySlotRef ref) {
		return kind(ref).equippable();
	}

	/** Whether R casts {@code ref} once it is selected. */
	public static boolean castsOnR(MemorySlotRef ref) {
		return kind(ref).castsOnR();
	}

	/** The storage keys of {@code storageKeys} the Reliquary can equip, in order. */
	public static List<String> carried(List<String> storageKeys) {
		List<String> carried = new ArrayList<>();
		for (String key : storageKeys) {
			if (equippable(MemorySlotRef.fromStorageKey(key))) carried.add(key);
		}
		return carried;
	}

	/** What {@code registered} is in the moveset, for its frame; empty for an unregistered memory. */
	public static Optional<Role> role(BloodManipulation registered) {
		if (registered == null || registered == BloodManipulation.BLANK) return Optional.empty();
		if (Moveset.heavyFamily(registered) || registered.getKeyPress() == KeyPress.WEAPON_FORM) return Optional.of(Role.FAMILY);
		if (!Moveset.slotsOf(registered).isEmpty()) return Optional.of(Role.SCHOOL);
		Kind kind = kind(registered);
		return Optional.of(kind.castsOnR() ? Role.CASTS : Role.TOOL);
	}

	/** {@link #role(BloodManipulation)} of an entry; a Thelemic memory casts on R. */
	public static Optional<Role> role(MemorySlotRef ref) {
		if (ref == null || ref.id().isEmpty()) return Optional.empty();
		if (ref.kind() == MemoryEntryKind.THELEMIC_MEMORY) return ref.thelemicMemory().map(memory -> Role.CASTS);
		return role(ManipulationInit.getByName(ref.id()));
	}
}
