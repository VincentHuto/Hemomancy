package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 1: what a family puts into the Staff's weapon grip is data on its registration
 * ({@code setKit} in {@code ManipulationInit}), run only by {@code MovesetDispatcher} through {@code SculptingDispatcher},
 * so the moveset package names no manipulation, as {@code SculptingDispatcher} names none.
 */
class MovesetGuardrailTest {
	private static final Path MOVESET = RepoPaths.MAIN_JAVA.resolve("common/manipulation/moveset");
	private static final Pattern REGISTERED = Pattern.compile("MANIPS\\.register\\(\"([a-z_]+)\"");

	@Test
	void theMovesetPackageNamesNoManipulation() throws IOException {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		TreeSet<String> ids = new TreeSet<>();
		Matcher registered = REGISTERED.matcher(init);
		while (registered.find()) ids.add(registered.group(1));
		assertFalse(ids.isEmpty(), "no registered manipulation was read from ManipulationInit");
		TreeSet<String> naming = new TreeSet<>();
		TreeSet<String> sharedSeen = new TreeSet<>();
		for (Path file : javaFiles(MOVESET)) {
			String text = SourceAssertions.read(file);
			boolean handle = Pattern.compile("ManipulationInit\\.[a-z][a-z_]*\\b(?!\\()").matcher(text).find();
			boolean literal = ids.stream().anyMatch(id -> text.contains("\"" + id + "\""));
			// Closing pass review fixes: a memory's class decides nothing here either, imported or named in full; the package
			// reaches a memory through what ManipulationInit registered (base owners, move parts, kits, the parry).
			boolean byClass = false;
			Matcher named = MANIPULATION_CLASS.matcher(text);
			while (named.find()) {
				String name = named.group(1) != null ? named.group(1) : named.group(0);
				if (SHARED_RULES.containsKey(name)) sharedSeen.add(name);
				else byClass = true;
			}
			if (handle || literal || byClass) naming.add(RepoPaths.display(file));
		}
		assertEquals(new TreeSet<>(), naming, "the moveset names no manipulation; register what it needs in ManipulationInit instead");
		assertEquals(new TreeSet<>(SHARED_RULES.keySet()), sharedSeen, "remove stale entries from SHARED_RULES");
	}

	/**
	 * A school package's class, or a memory's class anywhere under {@code common/manipulation}, named by the moveset:
	 * group 1 is {@code <school>.<Class>} for a school package's class.
	 */
	private static final Pattern MANIPULATION_CLASS = Pattern.compile(
			"common\\.manipulation\\.((?:animus|congeatio|ductilis|ferric|flammeus|lux|mortem|tenebris|saint|stillarts)\\.\\w+)"
					+ "|common\\.manipulation\\.\\w+Manip\\b|common\\.manipulation\\.HematicCommand\\w*|instanceof \\w+Manip\\b");

	/** Rules a school package holds that every system shares on purpose, so the moveset may read them; each with why. */
	private static final java.util.Map<String, String> SHARED_RULES = java.util.Map.of(
			"ductilis.Paralysis", "the paralysis status, not a memory: every cast, key, guard and Still Art asks whether it "
					+ "blocks actions (BloodManipulation, StillArt, the morphlings, the client's charge input)");

	/** What an R press does is declared on the registration ({@code setKeyPress}), in {@code ManipulationInit} only. */
	@Test
	void keyPressesAreDeclaredOnlyInManipulationInit() throws IOException {
		TreeSet<String> declarers = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			String display = RepoPaths.display(file);
			if (display.endsWith("common/manipulation/BloodManipulation.java")) continue;
			if (SourceAssertions.read(file).contains(".setKeyPress(")) declarers.add(display);
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java"), declarers,
				"declare a key press in ManipulationInit only");
	}

	@Test
	void kitsAreAttachedOnlyInManipulationInit() throws IOException {
		TreeSet<String> attachers = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			String display = RepoPaths.display(file);
			if (display.endsWith("common/manipulation/BloodManipulation.java")) continue;
			if (SourceAssertions.read(file).contains(".setKit(")) attachers.add(display);
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java"), attachers,
				"attach a weapon-grip kit in ManipulationInit only");
	}

	/**
	 * Blood moveset, stage 3: a Temper's school moves are pointed at from {@code ManipulationInit}, beside the base kit,
	 * and nowhere else, so the moveset package still names no manipulation and no Temper-specific rule.
	 */
	@Test
	void schoolMovesAreRegisteredOnlyInManipulationInit() throws IOException {
		TreeSet<String> registrars = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			String display = RepoPaths.display(file);
			if (display.endsWith("common/manipulation/moveset/Moveset.java")) continue;
			if (SourceAssertions.read(file).contains("registerSchool(")) registrars.add(display);
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java"), registrars,
				"register a school move in ManipulationInit only");
		// What the plain guard and the movement key's parts take from their memories is registered there too.
		TreeSet<String> lenders = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			String display = RepoPaths.display(file);
			if (display.endsWith("common/manipulation/moveset/Moveset.java")) continue;
			String text = SourceAssertions.read(file);
			if (text.contains("registerParry(") || text.contains("registerMoveParts(")) lenders.add(display);
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java"), lenders,
				"register the guard's parry and the movement key's parts in ManipulationInit only");
		TreeSet<String> temperRules = new TreeSet<>();
		for (Path file : javaFiles(MOVESET)) {
			if (Pattern.compile("EnumBloodTemper\\.[A-Z]+").matcher(SourceAssertions.read(file)).find()) {
				temperRules.add(RepoPaths.display(file));
			}
		}
		assertEquals(new TreeSet<>(), temperRules, "the moveset names no Temper; a school's rules live in its own package");
	}

	/** Outside the moveset package, only the Sculpting dispatcher may read a kit; everything else asks {@code Moveset}. */
	@Test
	void onlyTheMovesetAndTheDispatchersReadAKit() throws IOException {
		TreeSet<String> readers = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			if (file.startsWith(MOVESET)) continue;
			if (SourceAssertions.read(file).contains(".getKit(") || SourceAssertions.read(file).contains("::getKit")) {
				readers.add(RepoPaths.display(file));
			}
		}
		TreeSet<String> allowed = new TreeSet<>(List.of(
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/SculptingDispatcher.java"));
		readers.removeAll(allowed);
		assertEquals(new TreeSet<>(), readers, "read a kit through Moveset.held or Moveset.light");
	}

	/** The weapon grip's slots are run in one place, and the Staff hands its held tick to it. */
	@Test
	void theStaffHandsItsHeldSlotToTheMovesetDispatcher() {
		String staff = SourceAssertions.readMainJava("common/item/harbinger/tool/living/LivingStaffItem.java");
		SourceAssertions.assertContains("the Staff runs its held slot through the moveset dispatcher", staff,
				"MovesetDispatcher.runHeld(serverPlayer)");
		String dispatcher = SourceAssertions.readMainJava("common/manipulation/moveset/MovesetDispatcher.java");
		SourceAssertions.assertContains("a held move pays as a Sculpting pulse", dispatcher,
				"SculptingDispatcher.run(player, Verb.PROJECT, List.of(move.get()))");
		SourceAssertions.assertNotContains("the moveset never pours into the world", dispatcher, "BloodProjectionItem");
		SourceAssertions.assertNotContains("the moveset never pours into the world", dispatcher, "GroundNetwork");
	}

	/** The plain guard meets a hit in the defenders' stage, charges a parry only when it lands, and is drawn by the one renderer. */
	@Test
	void theGuardIsWiredWhereItsSystemsLive() {
		String defenders = SourceAssertions.methodBody(SourceAssertions.readMainJava("common/damage/DamageStages.java"),
				"public static void defenders(");
		SourceAssertions.assertContains("the guard blocks in the defenders' stage", defenders, "GuardService.block(event)");
		String refund = SourceAssertions.methodBody(
				SourceAssertions.readMainJava("common/manipulation/animus/HematicRiposteEvents.java"),
				"private static void refund(");
		SourceAssertions.assertContains("a guard-opened parry is charged when it lands", refund, "GuardService.parryLanded(player)");
		String renderer = SourceAssertions.readMainJava("client/render/world/ManipulationVisualRenderer.java");
		SourceAssertions.assertContains("the guard's shield is drawn by the manipulation renderer", renderer,
				"BloodGuardGeometry.collect(");
		String pace = SourceAssertions.readMainJava("common/manipulation/verb/VerbChannel.java");
		SourceAssertions.assertContains("the guard's pace goes through the verb channel's declared movement", pace,
				"GuardService.movement(player)");
	}

	/**
	 * Another player's grip, held move and memories are answered only from what their server sent (the AGENTS.md
	 * presence rule), and every server change of the grip tells the trackers.
	 */
	@Test
	void anOnlookerIsAnsweredOnlyFromWhatItsServerSent() throws IOException {
		String moveset = SourceAssertions.readMainJava("common/manipulation/moveset/Moveset.java");
		for (String signature : List.of("public static StaffGrip grip(",
				"public static Optional<SculptingDispatcher.Selected> held(", "public static boolean knows(")) {
			SourceAssertions.assertContains(signature + " answers an onlooker before reading attachments",
					SourceAssertions.methodBody(moveset, signature), "onlooker(player)");
		}
		TreeSet<String> silent = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA.resolve("common"))) {
			String display = RepoPaths.display(file);
			// The attachment itself, and the owner's own sync from the server.
			if (display.endsWith("/KnownManipulations.java") || display.endsWith("/IKnownManipulations.java")
					|| display.endsWith("/KnownManipulationServerPacket.java")) continue;
			String text = SourceAssertions.read(file);
			if (text.contains(".setStaffGrip(") && !text.contains("StaffGripPresence.changed(")) silent.add(display);
		}
		assertEquals(new TreeSet<>(), silent, "a grip set on the server is sent to trackers through StaffGripPresence.changed");
		// Closing pass C7: a use tick runs on every client for every player, and an onlooker's client keeps no hold record, so
		// the Staff's grip check and a form's guard tick must leave another player's use to their server (seen from a
		// second client: the weapon grip's held moves drew in the idle pose).
		SourceAssertions.assertContains("the Staff's use tick leaves an onlooker's hold to their server",
				SourceAssertions.methodBody(SourceAssertions.readMainJava("common/item/harbinger/tool/living/LivingStaffItem.java"),
						"public void onUseTick("), "Moveset.onlooker(player)");
		SourceAssertions.assertContains("a form's guard tick leaves an onlooker's guard to their server",
				SourceAssertions.methodBody(SourceAssertions.readMainJava("common/manipulation/moveset/FormGuard.java"),
						"public static boolean tick("), "Moveset.onlooker(");
	}

	/**
	 * What an equip request carries into the radial's pool is decided by {@code EntryEquip} through {@code ReliquaryPool}
	 * (2026-11-27); the payload decodes and calls it once, so the rule lives outside {@code common/network}.
	 */
	@Test
	void theEquipPayloadHandsTheEntryRuleToTheService() {
		String packet = SourceAssertions.readMainJava(
				"common/network/capa/harbinger/manips/EquipManipulationPacket.java");
		SourceAssertions.assertContains("the equip payload calls the entry service", packet, "EntryEquip.request(");
		for (String rule : List.of("FamilyEntries", "ReliquaryPool", "equipManip(", "equipMemory(")) {
			SourceAssertions.assertNotContains("the equip payload decides no entry rule itself", packet, rule);
		}
		String service = SourceAssertions.readMainJava("common/manipulation/moveset/EntryEquip.java");
		SourceAssertions.assertContains("the pool carries only what the Reliquary can equip", service, "ReliquaryPool.equippable(ref)");
	}

	/**
	 * Blood moveset, stage 3 (the shared hooks): a school guard's defender entry joins its {@code DamageStages} band
	 * beside its kit in {@code ManipulationInit}, so the band, not where a school registered it, orders it.
	 */
	@Test
	void schoolGuardsJoinTheirBandOnlyInManipulationInit() throws IOException {
		TreeSet<String> registrars = new TreeSet<>();
		for (Path file : javaFiles(RepoPaths.MAIN_JAVA)) {
			String text = SourceAssertions.read(file);
			if (text.contains("DamageStages.guard(") || text.contains("DamageStages.reader(")) registrars.add(RepoPaths.display(file));
		}
		registrars.remove("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java");
		assertEquals(new TreeSet<>(), registrars, "register a school guard's band in ManipulationInit only");
	}

	/**
	 * Blood moveset, stage 3: a move makes a creature forget whom it was after through
	 * {@code ManipulationCombatHelper.untarget} only, so every school's forgetting drops the same things. The raw clears
	 * that were there when the helper was lifted are counted and may only go: the Command's are orders to a commanded body,
	 * not a forgetting, and Axonal Transduction's is its own until its school moves it onto the helper.
	 */
	@Test
	void aMoveMakesACreatureForgetOnlyThroughUntarget() throws IOException {
		java.util.Map<String, Integer> allowed = java.util.Map.of(
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/ManipulationCombatHelper.java", 1,
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/HematicCommandManager.java", 5,
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/ductilis/AxonalTransductionManager.java", 1);
		TreeSet<String> over = new TreeSet<>();
		List<Path> files = new java.util.ArrayList<>(javaFiles(RepoPaths.MAIN_JAVA.resolve("common/manipulation")));
		files.add(RepoPaths.MAIN_JAVA.resolve("common/item/harbinger/tool/living/AbsorptionRiderEffects.java"));
		for (Path file : files) {
			String text = SourceAssertions.read(file);
			int count = text.split("\\.setTarget\\(null\\)", -1).length - 1;
			String display = RepoPaths.display(file);
			if (count > allowed.getOrDefault(display, 0)) over.add(display + " (" + count + ")");
		}
		assertEquals(new TreeSet<>(), over, "make a creature forget its target through ManipulationCombatHelper.untarget");
	}

	/**
	 * Blood moveset, stage 3: the attack button reaches the open session through one rule
	 * ({@code SculptingSessions.accent}: open, and its Sculpting takes the button), held channel or not.
	 */
	@Test
	void theAccentGoesThroughTheSessionsOneRule() {
		String packet = SourceAssertions.readMainJava("common/network/capa/harbinger/manips/StrandSnapPacket.java");
		SourceAssertions.assertContains("the accent payload hands the press to the sessions", packet,
				"SculptingSessions.accent(player)");
		SourceAssertions.assertNotContains("the accent payload decides nothing itself", packet, "sculpting().accent(");
		String accent = SourceAssertions.methodBody(SourceAssertions.readMainJava("common/manipulation/verb/SculptingSessions.java"),
				"public static boolean accent(");
		SourceAssertions.assertContains("an accent needs a Sculpting that takes it", accent, "takesAccent()");
		SourceAssertions.assertNotContains("an accent does not need a held channel", accent, "holdsChannel()");
	}

	/**
	 * Blood moveset, stage 3: every refused pulse the dispatcher shows also reaches its Sculpting
	 * ({@code VerbSculpting.refused}), held channel or not, so a guard move can stand down or drop on it; and a press or
	 * latch the movement payload drops still ends a school guess through the service.
	 */
	@Test
	void aRefusalReachesTheSculptingAndADroppedGuessIsCorrected() {
		String dispatcher = SourceAssertions.readMainJava("common/manipulation/verb/SculptingDispatcher.java");
		int shown = dispatcher.split("showRefusal\\(player, sculpting\\);", -1).length - 1;
		int told = dispatcher.split("sculpting\\.refused\\(player\\);", -1).length - 1;
		assertTrue(shown == 2 && told == shown, "each refusal shown must also call sculpting.refused(player): shown " + shown
				+ ", told " + told);
		String packet = SourceAssertions.readMainJava("common/network/capa/harbinger/manips/MovesetMovePacket.java");
		int returns = packet.split("MoveService\\.refused\\(player, packet\\.prediction\\(\\)\\);", -1).length - 1;
		assertEquals(3, returns, "an inactive player, a paced press and a paced latch each end a school guess");
	}

	private static List<Path> javaFiles(Path root) throws IOException {
		try (var files = Files.walk(root)) {
			return files.filter(path -> path.toString().endsWith(".java")).sorted().toList();
		}
	}

	/** Blood moveset, stage 3 (Tenebris): the school's light, guard and movement are Gloam, Void Shroud and Umbral Step. */
	@Test
	void tenebrisSchoolOwnersAreGloamVoidShroudAndUmbralStep() throws IOException {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		assertTrue(init.contains("school(EnumBloodTemper.TENEBRIS, MovesetSlot.LIGHT, new GloamLacerationManip(\"gloam_laceration\""));
		assertTrue(init.contains("school(EnumBloodTemper.TENEBRIS, MovesetSlot.GUARD, new VoidShroudManip(\"void_shroud\""));
		assertTrue(init.contains("school(EnumBloodTemper.TENEBRIS, MovesetSlot.MOVE, new UmbralStepManip(\"umbral_step\""));
		String strand = SourceAssertions.readMainJava("common/manipulation/verb/strand/StrandService.java");
		assertFalse(strand.contains("tenebris") || strand.contains("VeilSlip") || strand.contains("TenebrisShade"),
				"the strand package names no Tenebris class");
	}

}
