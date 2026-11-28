package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/**
 * The one selected memory (the owner's correction, 2026-11-27): the radial's pick ({@link #choose}) and the cycle key
 * ({@link #cycle}) select one equipped entry, which R casts ({@link SelectedCasts}) and whose tool Sculpting, if it has
 * one, answers the open grip's verbs. The radial is tied to no key, and selecting never changes the Staff's moveset,
 * which is set only at the Staff Cradle. A selection may cast at once through Quick Caster
 * ({@link SelectedCasts#castOnSelect}). {@code UpdateCurrentManipPacket} and {@code ChangeSelectedManipPacket} decode,
 * guard and pace the request, then call one of these.
 */
public final class RadialSelection {
	/** The index the radial's centre sends: nothing selected. */
	public static final int NOTHING = -1;

	private RadialSelection() {
	}

	/** The radial's pick of the known memory at {@code index} ({@link #NOTHING} for the centre). */
	public static void choose(ServerPlayer player, int index) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (index == NOTHING) {
			clear(player, known);
			return;
		}
		List<BloodManipulation> manips = known.getManipList();
		if (index < 0 || index >= manips.size() || manips.get(index) == null) return;
		BloodManipulation target = manips.get(index);
		BloodManipulation registered = ManipulationInit.getByName(target.getName());
		// The Living Staff on the inner band answers at once: the Staff's grips, its dismissal, or its conjuring.
		if (registered instanceof ConjurationManip && ManipulationEquipHelper.isMemorizationCapExempt(registered.getName())
				&& known.isManipEquipped(target)) {
			SelectedCasts.conjureFromRing(player, registered);
			return;
		}
		// A memory the Reliquary cannot equip (a weapon form: G flicks it, 2026-11-28) is never selected, whatever a save carried.
		if (!known.isManipEquipped(target) || !ReliquaryPool.equippable(MemorySlotRef.manipulation(target.getName()))) {
			player.displayClientMessage(Component.translatable(
					"message.hemomancy.update_current_manip_packet.that_manipulation_is_unequipped").withStyle(ChatFormatting.RED), true);
			return;
		}
		select(player, known, MemorySlotRef.manipulation(target.getName()), "message.hemomancy.update_current_manip_packet.selected");
	}

	/** The cycle key: the next equipped entry after the selection, the first after the last. */
	public static void cycle(ServerPlayer player) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<MemorySlotRef> entries = cycleEntries(known);
		if (entries.isEmpty()) {
			player.displayClientMessage(Component.translatable(
					"message.hemomancy.change_selected_manip_packet.no_equipped_manipulations_to_select"), true);
			return;
		}
		int at = entries.indexOf(known.getSelectedMemoryRef());
		MemorySlotRef next = at < 0 || at >= entries.size() - 1 ? entries.getFirst() : entries.get(at + 1);
		select(player, known, next, "message.hemomancy.change_selected_manip_packet.selected");
	}

	/** What the cycle key steps through: every equipped entry the Reliquary carries, in equipped order. */
	public static List<MemorySlotRef> cycleEntries(IKnownManipulations known) {
		List<MemorySlotRef> entries = new ArrayList<>();
		if (known == null) return entries;
		for (MemorySlotRef ref : known.getEquippedMemoryRefs()) {
			if (ManipulationEquipHelper.isMemorizationCapExempt(ref.storageKey()) || !ReliquaryPool.equippable(ref)) continue;
			if (ref.kind() == MemoryEntryKind.MANIPULATION && known.getManipList().stream()
					.noneMatch(memory -> memory != null && ref.id().equals(memory.getName()))) continue;
			entries.add(ref);
		}
		return entries;
	}

	/** The radial's centre: nothing selected, so R casts nothing and the target decides the open grip's verbs. */
	private static void clear(ServerPlayer player, IKnownManipulations known) {
		SculptingSessions.end(player, false);
		known.setSelectedManip(BloodManipulation.BLANK);
		known.setSelectedMemoryRef(null);
		player.displayClientMessage(Component.translatable("message.hemomancy.radial.selection_cleared"), true);
		KnownManipulationEvents.syncPlayerEvent(player);
		ManipulationDiagnosticsSync.sync(player);
	}

	/**
	 * {@code ref} becomes the one selected memory; a held verb channel ends first, since the selection may change what
	 * answers it. The owner is told, and Quick Caster may cast. The Staff's moveset is not touched.
	 */
	private static void select(ServerPlayer player, IKnownManipulations known, MemorySlotRef ref, String selectedKey) {
		SculptingSessions.end(player, false);
		BloodManipulation target = null;
		if (ref.kind() == MemoryEntryKind.MANIPULATION) {
			for (BloodManipulation memory : known.getManipList()) {
				if (memory != null && ref.id().equals(memory.getName())) {
					target = memory;
					break;
				}
			}
			if (target == null) return;
			known.setSelectedManip(target);
		} else {
			known.setSelectedManip(BloodManipulation.BLANK);
			known.setSelectedMemoryRef(ref);
		}
		Component name = target != null ? target.getDisplayName()
				: ref.thelemicMemory().<Component>map(memory -> Component.translatable("thelemic_memory.hemomancy." + memory.id())).orElse(Component.empty());
		player.displayClientMessage(Component.translatable(selectedKey, name), true);
		KnownManipulationEvents.syncPlayerEvent(player);
		ManipulationDiagnosticsSync.sync(player);
		if (target != null) SelectedCasts.castOnSelect(player, target);
	}
}
