package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.RadialSelection;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.KeyPress;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/**
 * The Mnemonic Reliquary (the owner's correction, 2026-11-27): what its drawers list is exactly what it can equip into
 * the radial's pool. Every memory the screen shows ({@code MnemonicReliquaryScreen.onTheRadial}: an R cast, a weapon
 * form or a selection-only tool), dropped on the relic as the screen sends it, is equipped, takes one of the Reliquary's
 * slots, and is the one selected memory once the cycle key comes to it. Driven through {@link EntryEquip}, the service
 * the screen's payload calls.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class ReliquaryDrawerGameTests {
	private static final String EMPTY = "empty";

	private ReliquaryDrawerGameTests() {
	}

	/** What the Reliquary's drawers list: a Temper's memory, no fixed mechanic, that the Reliquary can equip. */
	private static boolean listed(BloodManipulation registered) {
		if (registered == null || registered.getTend() == null
				|| ManipulationEquipHelper.isFixedMechanicalManip(registered.getName())) return false;
		return ReliquaryPool.equippable(MemorySlotRef.manipulation(registered.getName()));
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void everyDrawerMemoryIsEquippedAndSelectable(GameTestHelper helper) {
		int equipped = 0;
		int forms = 0;
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, 4_000.0D, null);
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			for (BloodManipulation registered : ManipulationInit.MANIPS_TYPE_REGISTRY) {
				if (!listed(registered)) continue;
				String id = registered.getName();
				// Each memory alone: nothing carried.
				known.setEquippedManipNames(new ArrayList<>());
				MovesetFixtures.learn(player, id);
				MemorySlotRef ref = MemorySlotRef.manipulation(id);
				if (registered.getKeyPress() == KeyPress.WEAPON_FORM) forms++;
				EntryEquip.request(player, id, true);
				helper.assertTrue(known.isMemoryEquipped(ref), id + " is listed in a drawer but was not equipped when dropped on the relic");
				helper.assertTrue(EntryEquip.used(known) == 1, id + " took " + EntryEquip.used(known) + " of the Reliquary's slots, not one");
				RadialSelection.cycle(player);
				helper.assertTrue(ref.equals(known.getSelectedMemoryRef()), "the cycle key does not select " + id);
				equipped++;
			}
		}
		helper.assertTrue(equipped > 0, "fixture: the drawers listed no memories");
		helper.assertTrue(forms == 0, "the drawers listed " + forms + " weapon forms; a form is known, never equipped (2026-11-28)");
		helper.succeed();
	}

	/**
	 * Weapon forms in the moveset (2026-11-28): a form is known, never equipped, so it never reaches the radial or the
	 * cycle key; a save that equipped one puts it down at its next upkeep without a crash.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aWeaponFormNeverReachesTheRadial(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, 4_000.0D, null);
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			int forms = 0;
			for (BloodManipulation registered : ManipulationInit.MANIPS_TYPE_REGISTRY) {
				if (registered.getKeyPress() != KeyPress.WEAPON_FORM) continue;
				String id = registered.getName();
				// The Whalesong Scrimshaw's harpoon (2026-12-10) is a form too and is checked here, but it is no Temper's.
				if (!com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules.isFittingForm(id)) forms++;
				MovesetFixtures.learn(player, id);
				known.setEquippedManipNames(new ArrayList<>());
				EntryEquip.request(player, id, true);
				helper.assertTrue(!known.isMemoryEquipped(MemorySlotRef.manipulation(id)), id + " was equipped at the Reliquary");
				// An old save that carried the form on the radial.
				known.setEquippedManipNames(new ArrayList<>(java.util.List.of(id)));
				helper.assertTrue(RadialSelection.cycleEntries(known).isEmpty(), id + " is offered by the cycle key");
				com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationUpkeep.sanitizeKnownManipulations(known);
				helper.assertTrue(!known.getEquippedManipNames().contains(id), "an old save's equipped " + id + " was not put down");
				helper.assertTrue(known.getKnownManips().containsKey(registered), "putting " + id + " down forgot it");
			}
			helper.assertTrue(forms == 8, "fixture: " + forms + " Temper weapon forms registered, not the eight Tempers' forms");
		}
		helper.succeed();
	}
}
