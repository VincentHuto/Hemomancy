package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationUpkeep;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.RadialSelection;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSelection;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * The Staff's moveset is set at the Staff Cradle (the owner's correction, 2026-11-27): the Cradle's choice of Temper
 * and heavy family is what the weapon grip plays, its family's kit first, then the Temper's school moves, then plain
 * blood; a variant chosen there is what plays; nothing the radial, the cycle key, the Reliquary, the verb wheel, upkeep
 * or death does changes it; and a chosen family no longer known falls back cleanly. Driven through the services the
 * payloads call ({@link CradleMoveset}, {@link RadialSelection}, {@link EntryEquip}); the Cradle's payload and its
 * seated-Staff guard are proved in {@code StaffCradleGameTests}.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetCradleGameTests {
	private static final String EMPTY = "empty";
	private static final String NEEDLE = "blood_needle";
	private static final String MAGNETISM = "sanguine_magnetism";
	private static final String RETORT = "iron_retort";

	private MovesetCradleGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, each of {@code known} known and equipped, plain blood (no Temper), the Staff in the weapon grip. */
	private static IKnownManipulations prepare(ServerPlayer player, String... known) {
		MovesetFixtures.prepare(player, 4_000.0D, null, known);
		MovesetFixtures.holdStaff(player);
		return HemoCapabilityAccess.getKnownManipulations(player);
	}

	private static String owner(ServerPlayer player, MovesetSlot slot) {
		return Moveset.held(player, slot).map(SculptingDispatcher.Selected::manipulation).map(BloodManipulation::getName)
				.orElse("plain");
	}

	private static String answering(ServerPlayer player, MovesetSlot slot) {
		return Moveset.answering(player, slot).map(BloodManipulation::getName).orElse("plain");
	}

	private static String family(ServerPlayer player) {
		return Moveset.activeFamily(player).map(BloodManipulation::getName).orElse("none");
	}

	private static int knownIndex(IKnownManipulations known, String id) {
		List<BloodManipulation> list = known.getManipList();
		for (int i = 0; i < list.size(); i++) {
			if (list.get(i) != null && id.equals(list.get(i).getName())) return i;
		}
		return -2;
	}

	// ── The Cradle's choice is what plays ──

	/** The Cradle's Temper and heavy fill the slots: the family's heavy, the Temper's school light and guard. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCradlesChoiceSetsTheHeavyAndTheSchoolMoves(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, NEEDLE, MAGNETISM, RETORT);
			helper.assertTrue(Moveset.activeTemper(player).isEmpty() && "none".equals(family(player)),
					"plain blood is not the default moveset");
			helper.assertTrue("plain".equals(answering(player, MovesetSlot.GUARD)), "a school guard answered with no Temper set");

			helper.assertTrue(CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, MAGNETISM),
					"the Cradle refused Magnetism as Ferric's heavy");
			helper.assertTrue(Moveset.activeTemper(player).filter(EnumBloodTemper.FERRIC::equals).isPresent(),
					"Ferric is not the active Temper");
			helper.assertTrue(MAGNETISM.equals(family(player)), "the active family is " + family(player));
			helper.assertTrue(MAGNETISM.equals(owner(player, MovesetSlot.HEAVY)), "the heavy plays " + owner(player, MovesetSlot.HEAVY));
			helper.assertTrue(RETORT.equals(owner(player, MovesetSlot.GUARD)), "the guard plays " + owner(player, MovesetSlot.GUARD)
					+ ", not Ferric's school guard");
			helper.assertTrue(NEEDLE.equals(answering(player, MovesetSlot.LIGHT)), "the light is " + answering(player, MovesetSlot.LIGHT)
					+ ", not Ferric's school light");

			helper.assertTrue(CradleMoveset.request(player, CradleMoveset.Op.HEAVY, EnumBloodTemper.FERRIC, NEEDLE),
					"the Cradle refused the needle family as Ferric's heavy");
			helper.assertTrue(NEEDLE.equals(owner(player, MovesetSlot.HEAVY)), "the heavy did not follow the Cradle's new choice");
			helper.assertTrue(RETORT.equals(owner(player, MovesetSlot.GUARD)), "changing the heavy lost the school guard");

			helper.assertTrue(CradleMoveset.request(player, CradleMoveset.Op.TEMPER, null, ""), "the Cradle refused plain blood");
			helper.assertTrue(Moveset.activeTemper(player).isEmpty() && "plain".equals(owner(player, MovesetSlot.GUARD))
					&& "none".equals(family(player)), "plain blood did not clear the moveset");
			helper.assertTrue(NEEDLE.equals(HemoCapabilityAccess.getKnownManipulations(player).getMovesetHeavy(EnumBloodTemper.FERRIC)),
					"plain blood forgot Ferric's chosen heavy");
		}
		helper.succeed();
	}

	/** A Temper with one known heavy family plays it without asking. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTempersOneKnownHeavyFamilyAnswersUnasked(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, NEEDLE);
			CradleMoveset.request(player, CradleMoveset.Op.TEMPER, EnumBloodTemper.FERRIC, "");
			helper.assertTrue(NEEDLE.equals(family(player)), "Ferric's one known heavy family did not answer: " + family(player));
			helper.assertTrue(NEEDLE.equals(owner(player, MovesetSlot.HEAVY)), "the heavy is " + owner(player, MovesetSlot.HEAVY));
		}
		helper.succeed();
	}

	/**
	 * Learning a second heavy family of the active Temper away from the Cradle keeps the heavy that played: the first
	 * learned family still answers, with nothing chosen, until the player changes it at the Cradle.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void learningAnotherHeavyFamilyKeepsTheHeavy(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, NEEDLE);
			CradleMoveset.request(player, CradleMoveset.Op.TEMPER, EnumBloodTemper.FERRIC, "");
			helper.assertTrue(NEEDLE.equals(owner(player, MovesetSlot.HEAVY)), "fixture: the heavy is " + owner(player, MovesetSlot.HEAVY));
			MovesetFixtures.learn(player, MAGNETISM);
			helper.assertTrue(Moveset.heavyFamilies(player, EnumBloodTemper.FERRIC).size() == 2, "fixture: Magnetism is not a known Ferric heavy");
			helper.assertTrue(known.getMovesetHeavy(EnumBloodTemper.FERRIC).isEmpty(), "learning chose a heavy");
			helper.assertTrue(NEEDLE.equals(family(player)) && NEEDLE.equals(owner(player, MovesetSlot.HEAVY)),
					"learning Magnetism away from the Cradle changed the heavy to " + owner(player, MovesetSlot.HEAVY));
			helper.assertTrue(CradleMoveset.request(player, CradleMoveset.Op.HEAVY, EnumBloodTemper.FERRIC, MAGNETISM),
					"the Cradle refused Magnetism");
			helper.assertTrue(MAGNETISM.equals(owner(player, MovesetSlot.HEAVY)), "the Cradle's choice did not take");
		}
		helper.succeed();
	}

	/** A variant chosen at the Cradle is what plays: Blood Needle's Fan, and Chain Binding's own kit for the Binding. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aVariantChosenAtTheCradleIsWhatPlays(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, NEEDLE, "blood_binding");
			MovesetFixtures.learn(player, "blood_needle_fan");
			MovesetFixtures.learn(player, "chain_blood_binding");
			helper.assertTrue(Moveset.isChoice(NEEDLE, "blood_needle_fan"), "Blood Needle versus the Fan is not a choice");
			helper.assertTrue(FamilyEntries.choose(player, NEEDLE, "blood_needle_fan"), "the Fan could not be chosen");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, NEEDLE);
			helper.assertTrue("blood_needle_fan".equals(Moveset.variant(player, NEEDLE)), "the Fan does not answer for the needle family");
			helper.assertTrue(NEEDLE.equals(owner(player, MovesetSlot.HEAVY)), "the needle family's heavy, which reads the Fan, does not play");

			helper.assertTrue(FamilyEntries.choose(player, "blood_binding", "chain_blood_binding"), "Chain Binding could not be chosen");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.ANIMUS, "blood_binding");
			helper.assertTrue("chain_blood_binding".equals(owner(player, MovesetSlot.HEAVY)),
					"the Binding's heavy plays " + owner(player, MovesetSlot.HEAVY) + ", not the chosen Chain Binding");
			helper.assertTrue(FamilyEntries.choose(player, "blood_binding", ""), "clearing the variant was refused");
			helper.assertTrue("blood_binding".equals(owner(player, MovesetSlot.HEAVY)), "the cleared variant still plays");
		}
		helper.succeed();
	}

	// ── Nothing but the Cradle changes it ──

	/** The radial's pick and the cycle key select the one memory R casts and never touch the moveset. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theRadialSelectionNeverChangesTheMoveset(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, NEEDLE, MAGNETISM, "blood_cloud", "blood_binding");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, MAGNETISM);
			// Another Temper's family, picked on the radial: it is selected for R, the Staff stays Ferric's.
			RadialSelection.choose(player, knownIndex(known, "blood_binding"));
			helper.assertTrue("blood_binding".equals(known.getSelectedMemoryRef().id()), "the radial did not select Blood Binding");
			helper.assertTrue(Moveset.activeTemper(player).filter(EnumBloodTemper.FERRIC::equals).isPresent()
					&& MAGNETISM.equals(family(player)), "the radial's pick changed the moveset to " + family(player));
			for (int press = 0; press < 5; press++) {
				RadialSelection.cycle(player);
				helper.assertTrue(MAGNETISM.equals(family(player)) && MAGNETISM.equals(owner(player, MovesetSlot.HEAVY)),
						"the cycle key changed the moveset to " + family(player));
			}
			RadialSelection.choose(player, RadialSelection.NOTHING);
			helper.assertTrue(known.getSelectedManip() == BloodManipulation.BLANK, "the radial's centre left a memory selected");
			helper.assertTrue(MAGNETISM.equals(family(player)), "the radial's centre cleared the moveset");
		}
		helper.succeed();
	}

	/**
	 * The moveset persists until changed at the Cradle: the verb wheel, equipping and unequipping at the Reliquary,
	 * upkeep, a save and the death copy all leave it as it was.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMovesetPersistsUntilChangedAtTheCradle(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, NEEDLE, MAGNETISM, "blood_cloud");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, MAGNETISM);
			VerbSelection.choose(player, Verb.ABSORB);
			MovesetFixtures.holdStaff(player);
			helper.assertTrue(MAGNETISM.equals(family(player)), "the verb wheel changed the moveset");
			EntryEquip.request(player, MAGNETISM, false);
			EntryEquip.request(player, "blood_cloud", false);
			helper.assertTrue(!known.isManipEquipped(ManipulationInit.getByName(MAGNETISM)), "fixture: Magnetism is still equipped");
			helper.assertTrue(MAGNETISM.equals(family(player)), "unequipping at the Reliquary changed the moveset");
			EntryEquip.request(player, "blood_cloud", true);
			KnownManipulationUpkeep.sanitizeKnownManipulations(known);
			helper.assertTrue(MAGNETISM.equals(family(player)), "equipping or upkeep changed the moveset");

			KnownManipulations saved = new KnownManipulations();
			saved.deserializeNBT(player.registryAccess(), ((KnownManipulations) known).serializeNBT(player.registryAccess()));
			KnownManipulations clone = new KnownManipulations();
			clone.setCapa(saved);
			helper.assertTrue(clone.getMovesetTemper() == EnumBloodTemper.FERRIC && MAGNETISM.equals(clone.getMovesetHeavy(EnumBloodTemper.FERRIC)),
					"the moveset was lost through a save and the death copy");

			CradleMoveset.request(player, CradleMoveset.Op.TEMPER, EnumBloodTemper.FERRIC, "");
			CradleMoveset.request(player, CradleMoveset.Op.HEAVY, EnumBloodTemper.FERRIC, NEEDLE);
			helper.assertTrue(NEEDLE.equals(family(player)), "the Cradle's own change did not take");
		}
		helper.succeed();
	}

	// ── Falling back ──

	/** A chosen family no longer known, or of another Temper, falls back to the first known family learned, else plain blood. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anUnknownChosenFamilyFallsBack(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			IKnownManipulations known = prepare(player, NEEDLE, MAGNETISM, "blood_lash");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, MAGNETISM);
			helper.assertTrue(MAGNETISM.equals(family(player)), "fixture: Magnetism is not the heavy");
			// Forgotten: the one known Ferric family answers.
			known.getKnownManips().remove(ManipulationInit.getByName(MAGNETISM));
			helper.assertTrue(NEEDLE.equals(family(player)), "a forgotten heavy did not fall back to the one known family: " + family(player));
			// A stale choice of another Temper's family, with two Ferric families known: the first one learned.
			MovesetFixtures.learn(player, MAGNETISM);
			known.setMovesetHeavy(EnumBloodTemper.FERRIC, "blood_binding");
			helper.assertTrue(NEEDLE.equals(family(player)), "a stale choice did not fall to the first learned family: " + family(player));
			helper.assertTrue(NEEDLE.equals(owner(player, MovesetSlot.HEAVY)), "the heavy did not fall to the first learned family: "
					+ owner(player, MovesetSlot.HEAVY));
			helper.assertTrue(CradleMoveset.heavyRefusal(player, EnumBloodTemper.FERRIC, "blood_binding").isPresent(),
					"the Cradle offers another Temper's family as Ferric's heavy");
		}
		helper.succeed();
	}

	/** Animus alone may keep plain blood's whip over its families. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void onlyAnimusKeepsThePlainWhip(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, "blood_lash", "blood_binding", NEEDLE);
			helper.assertTrue(CradleMoveset.heavyRefusal(player, EnumBloodTemper.FERRIC, "blood_lash").isPresent(),
					"Ferric was offered plain blood's whip");
			helper.assertTrue(CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.ANIMUS, "blood_lash"),
					"Animus was refused plain blood's whip");
			helper.assertTrue("none".equals(family(player)) && "blood_lash".equals(owner(player, MovesetSlot.HEAVY)),
					"Animus with the whip chosen plays " + owner(player, MovesetSlot.HEAVY) + " over its one family");
			CradleMoveset.request(player, CradleMoveset.Op.HEAVY, EnumBloodTemper.ANIMUS, "");
			helper.assertTrue("blood_binding".equals(family(player)), "with nothing chosen, Animus's one family did not answer");
		}
		helper.succeed();
	}

	/**
	 * Weapon forms in the moveset (2026-11-28): G flicks out the Cradle Temper's form; while it is out the Cradle's Temper
	 * stays the active one and its heavy family does not answer; G again brings the Staff and the family back.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aWeaponFormFollowsTheCradleTemperWhileOut(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, NEEDLE, "conjure_axe");
			CradleMoveset.request(player, CradleMoveset.Op.ACTIVATE, EnumBloodTemper.FERRIC, NEEDLE);
			helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.press(player),
					"fixture: G did not flick the Axe out");
			helper.assertTrue(Moveset.formOut(player) && player.getMainHandItem().is(com.vincenthuto.hemomancy.common.init.ItemInit.living_axe.get()),
					"G did not flick out Ferric's form, the Axe: " + player.getMainHandItem());
			helper.assertTrue(Moveset.activeFamily(player).isEmpty(), "the Cradle's heavy family answered while a weapon form is out");
			helper.assertTrue(Moveset.activeTemper(player).filter(EnumBloodTemper.FERRIC::equals).isPresent(),
					"the Cradle's Temper is not the active one while its form is out");
			com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.logout(player);
			helper.assertTrue(com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick.press(player),
					"G did not flick back to the Staff");
			helper.assertTrue(Moveset.weaponGrip(player), "the flick back did not land in the weapon grip");
			helper.assertTrue(NEEDLE.equals(family(player)), "the Cradle's moveset did not come back with the Staff");
		}
		helper.succeed();
	}
}
