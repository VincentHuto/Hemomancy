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
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.gametest.playthrough.PayloadContexts;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * A mastery family and its forms at the Reliquary and the Staff Cradle (the owner's correction, 2026-11-27): a form
 * with an R cast of its own is equipped into the radial's pool as itself, never as its family, and stays so through
 * upkeep; the family's chosen variant must be an unlocked form of its own, falling back to the baseline once that form
 * is lost; and every form of a family a school move heads is either chosen at the Cradle or equipped for its R cast.
 * Driven through the services the payloads call.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetFamilyEntryGameTests {
	private static final String EMPTY = "empty";
	private static final String BINDING = "blood_binding";
	private static final String LINGERING = "lingering_blood_binding";
	private static final String CHAIN = "chain_blood_binding";

	private MovesetFamilyEntryGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, each of {@code known} known (a form's baseline at the form's level) and equipped, empty hands. */
	private static void prepare(ServerPlayer player, String selected, String... known) {
		MovesetFixtures.prepare(player, 4_000.0D, selected, known);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
	}

	private static IKnownManipulations known(ServerPlayer player) {
		return HemoCapabilityAccess.getKnownManipulations(player);
	}

	private static boolean carries(ServerPlayer player, String id) {
		return known(player).isManipEquipped(ManipulationInit.getByName(id));
	}

	/** The family's shared mastery set to {@code level} on the baseline and on every listed member. */
	private static void mastery(ServerPlayer player, int level, String... members) {
		IKnownManipulations known = known(player);
		known.getKnownManips().put(ManipulationInit.getByName(BINDING), new ManipLevel(level, 0));
		for (String id : members) known.getKnownManips().put(ManipulationInit.getByName(id), new ManipLevel(level, 0));
	}

	// ── A family is one entry ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aFormWithAnRCastIsEquippedAsItself(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, null);
			MovesetFixtures.learn(player, LINGERING);
			helper.assertTrue(known(player).isManipulationAvailable(ManipulationInit.getByName(LINGERING)),
					"fixture: Lingering Binding is not unlocked");
			EntryEquip.request(player, LINGERING, true);
			helper.assertTrue(carries(player, LINGERING), "Lingering Binding was not equipped for its R cast");
			helper.assertTrue(!carries(player, BINDING), "equipping the form carried its family instead");
			helper.assertTrue(ManipulationEquipHelper.countNormalEquippedNames(known(player).getEquippedManipNames()) == 1,
					"the form took more than one slot");
			helper.assertTrue(known(player).getMovesetTemper() == null, "equipping a form changed the Staff's moveset");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void upkeepKeepsFormsEquippedAsThemselves(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, null, LINGERING, CHAIN);
			IKnownManipulations known = known(player);
			helper.assertTrue(carries(player, LINGERING) && carries(player, CHAIN) && !carries(player, BINDING),
					"fixture: the forms are not carried one by one");
			KnownManipulationUpkeep.sanitizeKnownManipulations(known);
			helper.assertTrue(carries(player, LINGERING) && carries(player, CHAIN), "upkeep put down a form equipped for its R cast");
			helper.assertTrue(!carries(player, BINDING), "upkeep carried the family the forms belong to");
		}
		helper.succeed();
	}

	// ── The chosen variant ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void variantNeedsTheFormUnlocked(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BINDING, BINDING);
			// Chain Binding known, but the family below the second mastery level it needs.
			mastery(player, 1, CHAIN);
			IKnownManipulations known = known(player);
			helper.assertTrue(!known.isManipulationAvailable(ManipulationInit.getByName(CHAIN)), "fixture: Chain Binding is unlocked");
			helper.assertTrue(!FamilyEntries.choose(player, BINDING, CHAIN), "a locked form was taken as the variant");
			helper.assertTrue(known.getFamilyVariant(BINDING).isEmpty(), "a refused variant was stored");
			helper.assertTrue(!FamilyEntries.choose(player, BINDING, "guided_blood_shot"),
					"a form of another family was taken as the variant");
			mastery(player, 2, CHAIN);
			helper.assertTrue(FamilyEntries.choose(player, BINDING, CHAIN), "an unlocked form was refused as the variant");
			helper.assertTrue(CHAIN.equals(Moveset.variant(player, BINDING)), "the chosen variant does not answer for its family");
			helper.assertTrue(FamilyEntries.choose(player, BINDING, ""), "clearing the variant was refused");
			helper.assertTrue(BINDING.equals(Moveset.variant(player, BINDING)), "a cleared variant still answers");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void variantFallsBackWhenTheFormIsLost(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BINDING, BINDING);
			mastery(player, 2, CHAIN);
			helper.assertTrue(FamilyEntries.choose(player, BINDING, CHAIN), "fixture: Chain Binding could not be chosen");
			helper.assertTrue(CHAIN.equals(Moveset.variant(player, BINDING)), "fixture: the variant does not answer");
			// The family's mastery falls below the form's level: the form is locked again.
			mastery(player, 1, CHAIN);
			helper.assertTrue(BINDING.equals(Moveset.variant(player, BINDING)),
					"a variant that is no longer unlocked still answers for its family");
			// Forgotten outright, it still falls back; the stored choice is harmless.
			known(player).getKnownManips().remove(ManipulationInit.getByName(CHAIN));
			mastery(player, 4);
			helper.assertTrue(BINDING.equals(Moveset.variant(player, BINDING)), "a forgotten variant still answers for its family");
			KnownManipulationUpkeep.sanitizeKnownManipulations(known(player));
			helper.assertTrue(carries(player, BINDING), "upkeep put the family down when its variant was lost");
		}
		helper.succeed();
	}

	// ── A school move that heads a family (closing review, finding 1) ──

	/**
	 * A school move that heads a family (Umbral Step with its Reversal, the Updraft with Soaring, Suspended and
	 * Expulsive): every unlocked form is either a variant chosen at the Staff Cradle or equipped at the Reliquary for its
	 * own R cast, which the one selection then reaches.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSchoolMovesFormsAreChosenOrEquipped(GameTestHelper helper) {
		java.util.Set<String> heads = new java.util.TreeSet<>();
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			for (MovesetSlot slot : new MovesetSlot[] { MovesetSlot.LIGHT, MovesetSlot.GUARD, MovesetSlot.MOVE }) {
				String head = Moveset.schoolOwner(temper, slot).map(BloodManipulation::getName).orElse(null);
				if (head == null || !FamilyEntries.head(head)) continue;
				heads.add(head);
				try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
					ServerPlayer player = captured.player;
					prepare(player, null);
					MovesetFixtures.learn(player, head);
					List<String> forms = FamilyEntries.forms(head).stream().map(form -> form.id()).toList();
					for (String form : forms) MovesetFixtures.learn(player, form);
					IKnownManipulations known = known(player);
					List<String> members = FamilyEntries.fanMembers(known, head);
					for (String form : forms) {
						helper.assertTrue(members.contains(form), head + "'s members leave out " + form);
						MemorySlotRef ref = MemorySlotRef.manipulation(form);
						if (Moveset.isChoice(head, form)) {
							helper.assertTrue(FamilyEntries.choose(player, head, form), form + " could not be chosen");
						} else if (com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.equippable(ref)) {
							EntryEquip.request(player, form, true);
							helper.assertTrue(carries(player, form), form + " was not equipped for its R cast");
							com.vincenthuto.hemomancy.common.manipulation.RadialSelection.cycle(player);
							helper.assertTrue(ref.equals(known.getSelectedMemoryRef()), "the selection does not reach " + form);
							EntryEquip.request(player, form, false);
						} else {
							helper.fail(form + " heads no choice and has nothing to equip");
						}
					}
				}
			}
		}
		helper.assertTrue(heads.containsAll(List.of("umbral_step", "scalding_updraft")),
				"fixture: Umbral Step and the Updraft no longer head their school's slot: " + heads);
		helper.succeed();
	}

}
