package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipSlotHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.mission.mnemonist.MnemonicReliquaryProgression;
import com.vincenthuto.hemomancy.common.util.HemoText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * A player's request at the Mnemonic Reliquary to equip or unequip an entry of the radial's pool, as
 * {@code EquipManipulationPacket} carries it (the owner's correction, 2026-11-27). The pool is the Reliquary's slots
 * ({@link ManipSlotHelper#getMaxSlots}: 3, plus half the Degree, plus the slot skill, up to 9); what it carries is what
 * {@link ReliquaryPool} allows: any memory with an R cast, a Staff weapon form, a selection-only tool memory. A family's form
 * with an R cast of its own is equipped as itself. Unequipping the selected entry clears the selection. Nothing here
 * changes the Staff's moveset. Names no manipulation.
 */
public final class EntryEquip {

	private EntryEquip() {
	}

	/** Equips or unequips the entry {@code storageKey} from the player's own knowledge, then resends the loadout. */
	public static void request(ServerPlayer player, String storageKey, boolean equip) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return;

		MemorySlotRef ref = MemorySlotRef.fromStorageKey(storageKey);
		if (equip) {
			equip(player, known, ref);
		} else {
			unequip(player, known, ref);
		}
		MnemonicReliquaryProgression.onCapacityChanged(player, known);
		KnownManipulationEvents.syncPlayerEvent(player);
		ManipulationDiagnosticsSync.sync(player);
	}

	private static void unequip(ServerPlayer player, IKnownManipulations known, MemorySlotRef ref) {
		boolean removed = ref.kind() == MemoryEntryKind.THELEMIC_MEMORY ? known.unequipMemory(ref)
				: known.unequipManip(ref.id());
		if (!removed) return;
		if (ref.equals(known.getSelectedMemoryRef())) {
			known.setSelectedManip(com.vincenthuto.hemomancy.common.manipulation.BloodManipulation.BLANK);
			known.setSelectedMemoryRef(null);
		}
		if (ref.kind() == MemoryEntryKind.MANIPULATION) {
			player.displayClientMessage(
					HemoText.translatable("message.hemomancy.equip_manipulation_packet.manipulation_unequipped",
							ref.id()).withStyle(ChatFormatting.YELLOW), true);
		}
	}

	private static void equip(ServerPlayer player, IKnownManipulations known, MemorySlotRef ref) {
		if (ref.kind() == MemoryEntryKind.THELEMIC_MEMORY) {
			var memory = ref.thelemicMemory().orElse(null);
			if (memory == null || !HemoCapabilityAccess.thelemicMemory(player).knows(memory)) {
				player.displayClientMessage(Component.translatable("message.hemomancy.equip_manipulation_packet.that_thelemic_memory_is_still_unknown").withStyle(ChatFormatting.RED), true);
				return;
			}
		} else {
			boolean knownExact = known.getManipList().stream().anyMatch(manipulation -> manipulation != null
					&& ref.id().equals(manipulation.getName()));
			if (!knownExact) {
				player.displayClientMessage(Component.translatable("message.hemomancy.equip_manipulation_packet.that_manipulation_is_still_unknown").withStyle(ChatFormatting.RED), true);
				return;
			}
		}
		// A memory with nothing to cast and only an unasked tool half works once known and is never equipped (stage 2).
		if (!ReliquaryPool.equippable(ref)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.moveset.reliquary.nothing_to_equip")
					.withStyle(ChatFormatting.GRAY), true);
			return;
		}
		int cap = ManipSlotHelper.getMaxSlots(player);
		boolean equipped = ref.kind() == MemoryEntryKind.THELEMIC_MEMORY ? known.equipMemory(ref, cap)
				: known.equipManip(ref.id(), cap);
		if (!equipped) {
			if (known.isMemoryEquipped(ref)) return;
			player.displayClientMessage((ref.kind() == MemoryEntryKind.THELEMIC_MEMORY
					? HemoText.translatable("message.hemomancy.equip_manipulation_packet.no_free_shared_memory_slots_for",
							used(known), cap)
					: HemoText.translatable("message.hemomancy.equip_manipulation_packet.no_free_slots_for_this_equip",
							used(known), cap)).withStyle(ChatFormatting.RED), true);
			return;
		}
		if (ref.kind() == MemoryEntryKind.MANIPULATION) {
			player.displayClientMessage(
					HemoText.translatable("message.hemomancy.equip_manipulation_packet.manipulation_equipped",
							ref.id()).withStyle(ChatFormatting.GREEN), true);
		}
	}

	/** The Reliquary's slots in use: every equipped entry but the cap-exempt ones (the verbs, Conjure Staff). */
	public static int used(IKnownManipulations known) {
		return known == null ? 0 : ManipulationEquipHelper.countNormalEquippedNames(known.getEquippedManipNames());
	}
}
