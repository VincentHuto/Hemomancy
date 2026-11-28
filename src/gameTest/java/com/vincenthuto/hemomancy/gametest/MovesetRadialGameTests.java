package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationUpkeep;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.RadialSelection;
import com.vincenthuto.hemomancy.common.manipulation.SelectedCasts;
import com.vincenthuto.hemomancy.common.manipulation.VerbsOnlyManip;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodLashManip;
import com.vincenthuto.hemomancy.common.manipulation.animus.TendonLineManip;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.manipulation.ferric.StaffMiningManip;
import com.vincenthuto.hemomancy.common.manipulation.ferric.StaffWeaponFormManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.KeyPress;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.EquipManipulationPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.UseManipKeyPacket;
import com.vincenthuto.hemomancy.gametest.playthrough.PayloadContexts;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * The radial and R (the owner's correction, 2026-11-27): the Reliquary equips into the radial's pool what has an R cast,
 * a weapon form or a selection-only tool, and nothing else; the radial or the cycle key selects one equipped entry and R
 * casts it, whatever is in hand; the selected memory gives the open grip its tool Sculpting; there are no pins and no
 * other key casts. Driven through the services and the payloads' own handlers.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetRadialGameTests {
	private static final String EMPTY = "empty";

	private MovesetRadialGameTests() {
	}

	// ── Fixtures ──

	/** Active blood and each of {@code equipped} known and equipped, plain blood, nothing selected, empty hands. */
	private static IKnownManipulations prepare(ServerPlayer player, String... equipped) {
		MovesetFixtures.prepare(player, 4_000.0D, null, equipped);
		MovesetFixtures.selectTool(player, null);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return HemoCapabilityAccess.getKnownManipulations(player);
	}

	private static double blood(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodVolume(player).getBloodVolume();
	}

	private static void pick(ServerPlayer player, IKnownManipulations known, String id) {
		List<BloodManipulation> list = known.getManipList();
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i) != null && id.equals(list.get(i).getName())) {
				RadialSelection.choose(player, i);
				return;
			}
		}
	}

	private static void press(ServerPlayer player) {
		SelectedCasts.use(player, SelectedCasts.Action.CAST, 0.0F);
	}

	// ── R casts the one selected memory ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rCastsTheSelectedMemoryWithoutTheStaff(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "blood_cloud");
			BloodManipulation cloud = ManipulationInit.blood_cloud.get();
			press(player);
			helper.assertTrue(cloud.getRemainingCooldownTicks(player) == 0L && blood(player) == 4_000.0D, "R cast with nothing selected");
			pick(player, known, "blood_cloud");
			helper.assertTrue("blood_cloud".equals(known.getSelectedMemoryRef().id()), "the radial did not select Blood Cloud");
			helper.assertTrue(player.getMainHandItem().isEmpty(), "fixture: something is in hand");
			press(player);
			helper.assertTrue(cloud.getRemainingCooldownTicks(player) > 0, "R did not cast the selected Blood Cloud with no Staff");
			helper.assertTrue(blood(player) < 4_000.0D, "the selected cast was free");
			helper.assertTrue(known.getMovesetTemper() == null, "casting the selection changed the Staff's moveset");
		}
		helper.succeed();
	}

	/** A selection put down at the Reliquary casts nothing, and the selection goes with it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anUnequippedSelectionCastsNothing(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "blood_cloud");
			pick(player, known, "blood_cloud");
			EntryEquip.request(player, "blood_cloud", false);
			helper.assertTrue(known.getSelectedManip() == BloodManipulation.BLANK && !"blood_cloud".equals(known.getSelectedMemoryRef().id()),
					"unequipping the selection left it selected");
			known.setSelectedMemoryRef(MemorySlotRef.manipulation("blood_cloud"));
			press(player);
			helper.assertTrue(ManipulationInit.blood_cloud.get().getRemainingCooldownTicks(player) == 0L && blood(player) == 4_000.0D,
					"R cast a selection that is not equipped");
		}
		helper.succeed();
	}

	/** A form selected before it is unlocked casts nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aLockedFormSelectedDoesNothing(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "expansive_blood_cloud");
			BloodManipulation form = ManipulationInit.expansive_blood_cloud.get();
			known.getKnownManips().put(ManipulationInit.blood_cloud.get(), new ManipLevel(0, 0));
			known.getKnownManips().put(form, new ManipLevel(0, 0));
			helper.assertTrue(!known.isManipulationAvailable(form), "fixture: the form is unlocked");
			known.setSelectedMemoryRef(MemorySlotRef.manipulation("expansive_blood_cloud"));
			press(player);
			helper.assertTrue(form.getRemainingCooldownTicks(player) == 0L && blood(player) == 4_000.0D,
					"a selected form that is not yet unlocked cast");
		}
		helper.succeed();
	}

	/** The cycle key steps through every equipped entry and wraps; the radial's centre selects nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCycleKeyStepsThroughEveryEquippedEntry(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "blood_cloud", "blood_binding", "hemorrhage");
			List<String> seen = new ArrayList<>();
			for (int press = 0; press < 4; press++) {
				RadialSelection.cycle(player);
				seen.add(known.getSelectedMemoryRef().id());
			}
			helper.assertTrue(seen.equals(List.of("blood_cloud", "blood_binding", "hemorrhage", "blood_cloud")),
					"the cycle key stepped " + seen);
			RadialSelection.choose(player, RadialSelection.NOTHING);
			helper.assertTrue(known.getSelectedManip() == BloodManipulation.BLANK
					&& ReliquaryPool.kind(known.getSelectedMemoryRef()) == ReliquaryPool.Kind.NONE, "the radial's centre left a memory selected");
		}
		helper.succeed();
	}

	// ── The open grip's tool ──

	/**
	 * A selection-only tool equipped and selected gives the open grip's verbs its Sculpting; a memory with only an unasked tool
	 * half is never equipped, and answers once known; nothing selected, the target decides.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theSelectedToolSculptsTheOpenGrip(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player);
			MovesetFixtures.learn(player, "hematic_hewing");
			MovesetFixtures.learn(player, "lode_draw");
			helper.assertTrue(ReliquaryPool.kind(ManipulationInit.hematic_hewing.get()).equippable(), "Hematic Hewing cannot be equipped");
			helper.assertTrue(!ReliquaryPool.equippable(MemorySlotRef.manipulation("lode_draw")), "Lode Draw, a tool only, can be equipped");
			EntryEquip.request(player, "lode_draw", true);
			helper.assertTrue(!known.isManipEquipped(ManipulationInit.lode_draw.get()), "Lode Draw, a tool only, was equipped");
			EntryEquip.request(player, "hematic_hewing", true);
			helper.assertTrue(known.isManipEquipped(ManipulationInit.hematic_hewing.get()), "Hematic Hewing was not equipped");
			MovesetFixtures.holdStaff(player);
			known.setStaffGrip(StaffGrip.OPEN);
			helper.assertTrue(SculptingDispatcher.selectedTool(player).isEmpty(), "a tool answered as selected with nothing selected");
			pick(player, known, "hematic_hewing");
			helper.assertTrue(SculptingDispatcher.selectedTool(player).filter(ManipulationInit.hematic_hewing.get()::equals).isPresent(),
					"the selected Hewing does not sculpt the open grip");
			RadialSelection.choose(player, RadialSelection.NOTHING);
			helper.assertTrue(SculptingDispatcher.selectedTool(player).isEmpty(), "the radial's centre left the tool selected");
			helper.assertTrue(known.getMovesetTemper() == null, "selecting a tool changed the moveset");
		}
		helper.succeed();
	}

	/** An entry an old save carries that the Reliquary could not equip now is put down by upkeep; the rest stay. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void upkeepPutsDownWhatCannotBeEquipped(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "lode_draw", "blood_cloud", "hematic_hewing");
			KnownManipulationUpkeep.sanitizeKnownManipulations(known);
			helper.assertTrue(!known.isManipEquipped(ManipulationInit.lode_draw.get()), "upkeep kept a tool-only memory equipped");
			helper.assertTrue(known.isManipEquipped(ManipulationInit.blood_cloud.get())
					&& known.isManipEquipped(ManipulationInit.hematic_hewing.get()), "upkeep put down an equippable memory");
		}
		helper.succeed();
	}

	// ── The payloads' guards ──

	/**
	 * The R payload takes a living player's press at most once a tick for each action (a second press in the same tick
	 * is dropped, the next tick's lands), and nothing from a spectator; a stop always lands.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theKeyPayloadIsGuardedAndPaced(GameTestHelper helper) {
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		IKnownManipulations known = prepare(player, "blackhearted");
		pick(player, known, "blackhearted");
		boolean before = known.isPassiveActive("blackhearted");
		UseManipKeyPacket.handle(UseManipKeyPacket.cast(0.0F), PayloadContexts.of(player));
		UseManipKeyPacket.handle(UseManipKeyPacket.cast(0.0F), PayloadContexts.of(player));
		boolean once = known.isPassiveActive("blackhearted") != before;
		helper.runAfterDelay(1, () -> {
			try {
				helper.assertTrue(once, "two presses in one tick did not toggle the selected passive exactly once");
				UseManipKeyPacket.handle(UseManipKeyPacket.cast(0.0F), PayloadContexts.of(player));
				helper.assertTrue(known.isPassiveActive("blackhearted") == before, "the next tick's press was paced away");
				UseManipKeyPacket.handle(UseManipKeyPacket.stopContinuous(), PayloadContexts.of(player));
				UseManipKeyPacket.handle(UseManipKeyPacket.stopContinuous(), PayloadContexts.of(player));
				player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
				helper.runAfterDelay(1, () -> {
					try {
						UseManipKeyPacket.handle(UseManipKeyPacket.cast(0.0F), PayloadContexts.of(player));
						helper.assertTrue(known.isPassiveActive("blackhearted") == before, "a spectator's press was taken");
						helper.succeed();
					} finally {
						captured.close();
					}
				});
			} catch (RuntimeException failure) {
				captured.close();
				throw failure;
			}
		});
	}

	/** The equip payload is the Reliquary's: with the Reliquary closed it equips nothing, and the service still does. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theEquipPayloadNeedsTheReliquaryOpen(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player);
			MovesetFixtures.learn(player, "blood_cloud");
			BloodManipulation memory = ManipulationInit.blood_cloud.get();
			EquipManipulationPacket.handle(new EquipManipulationPacket("blood_cloud", true), PayloadContexts.of(player));
			helper.assertTrue(!known.isManipEquipped(memory), "the equip payload was taken with the Reliquary closed");
			EntryEquip.request(player, "blood_cloud", true);
			helper.assertTrue(known.isManipEquipped(memory), "fixture: the service refused the equip");
		}
		helper.succeed();
	}

	// ── What an R press does ──

	/**
	 * Every registration declares what its R press does, so the pool reads the flag and names no class: a memory that only
	 * answers through its verbs or kit refuses, a Staff weapon form is known and never equipped (G flicks it), a verb's
	 * hand is conjured from the inner ring, and the rest cast. A new member of one of those classes left unflagged fails here.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void everyRegistrationDeclaresItsKeyPress(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		for (var holder : ManipulationInit.MANIPS.getEntries()) {
			BloodManipulation registered = holder.get();
			KeyPress expected;
			if (registered instanceof VerbsOnlyManip || registered instanceof BloodLashManip
					|| registered instanceof TendonLineManip || registered instanceof StaffMiningManip) {
				expected = KeyPress.REFUSES;
			} else if (registered instanceof StaffWeaponFormManip) {
				expected = KeyPress.WEAPON_FORM;
			} else if (registered instanceof ConjurationManip && ManipulationEquipHelper.isVerb(registered.getName())) {
				expected = KeyPress.VERB_HAND;
			} else {
				expected = KeyPress.CASTS;
			}
			if (registered.getKeyPress() != expected) wrong.add(registered.getName() + " " + registered.getKeyPress() + " != " + expected);
		}
		helper.assertTrue(wrong.isEmpty(), "registrations with the wrong key press: " + wrong);
		helper.assertTrue(!ReliquaryPool.castsOnR(MemorySlotRef.manipulation("blood_lash"))
				&& ReliquaryPool.kind(ManipulationInit.conjure_blade.get()) == ReliquaryPool.Kind.NONE
				&& !ReliquaryPool.equippable(MemorySlotRef.manipulation("blood_projection"))
				&& ReliquaryPool.castsOnR(MemorySlotRef.manipulation("blood_cloud")),
				"the pool does not follow the declared key presses");
		helper.succeed();
	}

	/**
	 * Weapon forms in the moveset (2026-11-28): R never touches a form. Picked on the radial a form is refused (it is
	 * never equipped), and an old save that still has one selected and equipped presses R for nothing.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void rNeverPutsAWeaponFormOn(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, "conjure_blade");
			MovesetFixtures.holdStaff(player);
			CradleMoveset.chooseTemper(player, EnumBloodTemper.ANIMUS);
			pick(player, known, "conjure_blade");
			helper.assertTrue(!Moveset.formOut(player), "picking the blade on the radial changed the Staff");
			helper.assertTrue(!MemorySlotRef.manipulation("conjure_blade").equals(known.getSelectedMemoryRef()),
					"the radial selected a weapon form");
			known.setEquippedManipNames(new ArrayList<>(List.of("conjure_blade")));
			known.setSelectedMemoryRef(MemorySlotRef.manipulation("conjure_blade"));
			press(player);
			helper.assertTrue(Moveset.focused(player), "R put an old save's selected blade form on");
			helper.assertTrue(known.getMovesetTemper() == EnumBloodTemper.ANIMUS, "R changed the Cradle's Temper");
		}
		helper.succeed();
	}
}
