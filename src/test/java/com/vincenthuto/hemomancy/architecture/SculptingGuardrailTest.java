package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Core-loop Track 1: what a selected manipulation makes of Projection and Absorption (its Sculpting) is attached at
 * registration with {@code setProjectionSculpting(Sculptings::x)} / {@code setAbsorptionSculpting(Sculptings::x)} (and a narrow
 * one tried ahead of it with {@code addProjectionSculpting} / {@code addAbsorptionSculpting}, round two P4), like its
 * Drudge action and entity cast. {@code SculptingDispatcher} alone reads a Sculpting and never names a manipulation, and
 * each verb chain asks it at one pinned place: after rites, Saints and Wills, before the plain verb's endpoints.
 */
class SculptingGuardrailTest {
	private static final Pattern ATTACHED = Pattern.compile("\\.(set|add)(Projection|Absorption)Sculpting\\(([^)]*)\\)");
	private static final Pattern NAMED = Pattern.compile("Sculptings::(\\w+)");

	@Test
	void theDispatcherNamesNoManipulation() {
		String dispatcher = SourceAssertions.readMainJava("common/manipulation/verb/SculptingDispatcher.java");
		SourceAssertions.assertNotContains("no switch on a manipulation", dispatcher, "switch");
		SourceAssertions.assertNotContains("no manipulation registry handle", dispatcher, "ManipulationInit.blood_");
		Matcher literal = Pattern.compile("\"[a-z_]+\"").matcher(dispatcher);
		assertTrue(!literal.find(), "SculptingDispatcher names no manipulation; attach a Sculpting in ManipulationInit instead");
	}

	/**
	 * The 2026-11-12 ruling (UN-5): strand forms are optional kits, and a held manipulation is its own
	 * {@code VerbSculpting} class with its own mechanic, never a recolour of another. The lash kit is data on its
	 * registration ({@code Strands.lash(...)} from a {@code Sculptings} factory), so nothing in the strand package names a
	 * manipulation; a lash's school is its manipulation's.
	 */
	@Test
	void theStrandPackageNamesNoManipulation() throws IOException {
		TreeSet<String> naming = new TreeSet<>();
		try (var files = Files.walk(RepoPaths.MAIN_JAVA.resolve("common/manipulation/verb/strand"))) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String text = SourceAssertions.read(file);
				boolean handle = Pattern.compile("ManipulationInit\\.[a-z][a-z_]*\\b(?!\\()").matcher(text).find();
				// A blood source's id is the one underscored literal a strand may carry.
				boolean literal = Pattern.compile("\"[a-z]+_[a-z_]+\"")
						.matcher(text.replaceAll("Source\\.of\\(\"[a-z_]+\"", "")).find();
				if (handle || literal) naming.add(RepoPaths.display(file));
			}
		}
		assertEquals(new TreeSet<>(), naming, "a strand names no manipulation; build it from a StrandSpec in Sculptings");
	}

	@Test
	void onlyTheDispatcherReadsASculpting() throws IOException {
		TreeSet<String> readers = new TreeSet<>();
		try (var files = Files.walk(RepoPaths.MAIN_JAVA)) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String text = SourceAssertions.read(file);
				if (text.contains(".getSculpting(") || text.contains(".getSculptings(")) readers.add(RepoPaths.display(file));
			}
		}
		// Blood moveset, stage 2: the unasked order lists its candidates' Sculptings for the dispatcher.
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/SculptingDispatcher.java",
						"src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/UnaskedSculptings.java"),
				readers, "read a Sculpting through SculptingDispatcher.selected or currentClaim");
	}

	@Test
	void sculptingsAreAttachedOnlyInManipulationInitAndNamedForTheirManipulation() throws IOException {
		TreeSet<String> attachers = new TreeSet<>();
		try (var files = Files.walk(RepoPaths.MAIN_JAVA)) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String display = RepoPaths.display(file);
				if (display.endsWith("common/manipulation/BloodManipulation.java")) continue;
				if (ATTACHED.matcher(SourceAssertions.read(file)).find()) attachers.add(display);
			}
		}
		assertTrue(attachers.isEmpty() || attachers.equals(Set.of(
						"src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java")),
				"attach Sculptings in ManipulationInit only: " + attachers);

		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		TreeMap<String, Integer> attached = new TreeMap<>();
		TreeSet<String> notAFactory = new TreeSet<>();
		Matcher hook = ATTACHED.matcher(init);
		while (hook.find()) {
			Matcher named = NAMED.matcher(hook.group(3).trim());
			if (named.matches()) attached.merge(named.group(1), 1, Integer::sum);
			else notAFactory.add(hook.group(3));
		}
		assertEquals(new TreeSet<>(), notAFactory, "attach a Sculpting as a Sculptings::factory method reference");

		// Blood moveset, stage 1: a Sculpting either answers a verb (attached once) or sits in weapon-grip kits
		// (setKit), never both. A kit factory may serve more than one kit: the Ferric family's kit shares its forms' moves.
		TreeMap<String, Integer> named = new TreeMap<>();
		Matcher reference = NAMED.matcher(init);
		while (reference.find()) named.merge(reference.group(1), 1, Integer::sum);
		TreeSet<String> both = new TreeSet<>();
		TreeSet<String> hookedTwice = new TreeSet<>();
		for (var hooked : attached.entrySet()) {
			if (hooked.getValue() != 1) hookedTwice.add(hooked.getKey());
			if (named.getOrDefault(hooked.getKey(), 0) > hooked.getValue()) both.add(hooked.getKey());
		}
		assertEquals(new TreeSet<>(), hookedTwice, "attach each verb Sculptings factory to exactly one manipulation");
		assertEquals(new TreeSet<>(), both, "a Sculpting answers a verb or fills a kit slot, never both");

		TreeSet<String> expected = new TreeSet<>();
		var sculptings = RepoPaths.MAIN_JAVA.resolve("common/manipulation/verb/Sculptings.java");
		if (Files.exists(sculptings)) {
			Matcher factory = Pattern.compile("public static VerbSculpting (\\w+)\\(\\)").matcher(SourceAssertions.read(sculptings));
			while (factory.find()) expected.add(factory.group(1));
		}
		assertEquals(expected, new TreeSet<>(named.keySet()),
				"every Sculptings factory is attached to a verb or held in a kit in ManipulationInit, and nothing else is");
	}

	/**
	 * Blood moveset, stage 1: in the weapon grip the Staff runs its held slot through {@code MovesetDispatcher} after
	 * engram tracing and ahead of every verb endpoint, so a held heavy or guard feeds no rite, Saint, Will, machine or
	 * ground. The open grip keeps the chains above.
	 */
	@Test
	void theStaffsWeaponGripRunsAheadOfEveryVerbEndpoint() {
		String staff = SourceAssertions.readMainJava("common/item/harbinger/tool/living/LivingStaffItem.java");
		assertOrdered("Staff weapon grip", staff, List.of(
				"EngramTracing.isTracing(tracer)",
				"MovesetHolds.holding(player) != Moveset.weaponGrip(player)",
				"MovesetDispatcher.runHeld(serverPlayer)",
				"VerbChannel.activeVerb(player)",
				"VesperBloodAbsorptionInteractions.tryAbsorb(",
				"projectWithStaff(pLevel, player, pStack)"));
	}

	@Test
	void eachVerbChainAsksTheDispatcherAtItsPinnedPlace() {
		String projection = SourceAssertions.readMainJava("common/item/harbinger/tool/living/BloodProjectionItem.java");
		assertOrdered("Projection", projection, List.of(
				"EarlyInitiation.tryProject(",
				"SaintChannelRouter.tryProject(",
				"WillBloodUtilityInteractions.tryProjectBanishFalteringWill(",
				"CardinalRiteInteractionHandler.tryProject(",
				"SculptingDispatcher.trySculpt(sculptor, Verb.PROJECT)",
				"BlockBloodInteractions.tryProjectIntoLookedAtBlock(",
				"GroundNetwork.tryProject(",
				"PhlegethosomaSummoning.tryProject(",
				"ChumPools.tryProject(",
				"BloodStructureFeedManager.feedStructure(",
				"SanguineCondenserProjection.tryProject(",
				"BloodInfusionManager.feedBlock(",
				"sink.takeProjectedBlood(",
				"GroundNetwork.stain("));
		String absorption = SourceAssertions.readMainJava("common/item/harbinger/tool/living/BloodAbsorptionItem.java");
		assertOrdered("Absorption", absorption, List.of(
				"VesperBloodAbsorptionInteractions.tryAbsorb(",
				"SaintChannelRouter.tryAbsorb(",
				"CardinalRiteCancellationHandler.tryChannel(",
				"BlockBloodInteractions.tryAbsorbFromLookedAtBlock(",
				"WillBloodUtilityInteractions.tryAbsorbFalteringWill(",
				"SculptingDispatcher.trySculpt(sculptor, Verb.ABSORB)",
				"GroundNetwork.tryAbsorb(",
				"BloodAbsorptionChannelRules.canDrainLivingTarget(",
				"findBareAbsorptionTarget(player, reach)"));
		String staff = SourceAssertions.readMainJava("common/item/harbinger/tool/living/LivingStaffItem.java");
		assertOrdered("Staff Absorption", staff, List.of(
				"EngramTracing.isTracing(tracer)",
				"VesperBloodAbsorptionInteractions.tryAbsorb(",
				"SaintChannelRouter.tryAbsorb(",
				"CardinalRiteCancellationHandler.tryChannel(",
				"tryAbsorbFromLookedAtBlockWithStaff(pLevel, player, focus, reach)",
				"WillBloodUtilityInteractions.tryAbsorbFalteringWill(",
				"SculptingDispatcher.trySculpt(serverPlayer, Verb.ABSORB)",
				"GroundNetwork.tryAbsorb(",
				"absorbWithStaff(pLevel, player, pStack)"));
	}

	/**
	 * Core-loop Track 2: Sculptings are for players. Entity casts (Wills, Vesper, Drudges) never go through the
	 * dispatcher or a Sculpting, so {@code entity-cast-fingerprints.txt} is untouched by any conversion.
	 */
	@Test
	void noEntityIsRoutedThroughASculpting() {
		for (String path : List.of("common/manipulation/EntityManipulationEffects.java", "common/manipulation/EntityCasts.java",
				"common/manipulation/DrudgeActions.java", "common/manipulation/WillManipulationCaster.java",
				"common/manipulation/EntityCastableManipulation.java")) {
			String text = SourceAssertions.readMainJava(path);
			SourceAssertions.assertNotContains(path + " routes an entity through the Sculpting dispatcher", text,
					"SculptingDispatcher");
			SourceAssertions.assertNotContains(path + " reaches a Sculpting", text, "Sculptings.");
			SourceAssertions.assertNotContains(path + " reaches a Sculpting", text, "VerbSculpting");
		}
	}

	@Test
	void theStaffReadsTheVerbNotTheSelection() {
		String staff = SourceAssertions.readMainJava("common/item/harbinger/tool/living/LivingStaffItem.java");
		SourceAssertions.assertNotContains("the Staff never decides its verb from the selection", staff,
				"getSelectedMemoryRef");
		SourceAssertions.assertContains("the Staff channels the active verb", staff, "VerbChannel.activeVerb(player)");
	}

	/**
	 * Blood moveset, stage 2 (the target decides): the unasked order is registered in {@code ManipulationInit} only,
	 * and the narrowed claim is asked only by the dispatcher (and the order that feeds it), so a memory never answers
	 * unasked by any other road.
	 */
	@Test
	void theUnaskedOrderIsRegisteredInManipulationInitAndAskedOnlyByTheDispatcher() throws IOException {
		TreeSet<String> registering = new TreeSet<>();
		TreeSet<String> asking = new TreeSet<>();
		try (var files = Files.walk(RepoPaths.MAIN_JAVA)) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String display = RepoPaths.display(file);
				String text = SourceAssertions.read(file);
				if (text.contains("UnaskedSculptings.register(")) registering.add(display);
				if (Pattern.compile("[.:]answersUnasked\\(").matcher(text).find()) asking.add(display);
			}
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/init/ManipulationInit.java"), registering,
				"register the unasked order in ManipulationInit only");
		TreeSet<String> allowed = new TreeSet<>(Set.of(
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/SculptingDispatcher.java",
				"src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/UnaskedSculptings.java"));
		asking.removeAll(allowed);
		assertEquals(new TreeSet<>(), asking, "only SculptingDispatcher asks a Sculpting's unasked claim");
		String unasked = SourceAssertions.readMainJava("common/manipulation/verb/UnaskedSculptings.java");
		Matcher literal = Pattern.compile("\"[a-z_]+\"").matcher(unasked);
		assertTrue(!literal.find(), "UnaskedSculptings names no manipulation; register the order in ManipulationInit");
	}

	/**
	 * Blood moveset, stage 2: what receives blood is decided in one place, {@code ReceivesBlood}, which the dispatcher
	 * reads for every unasked claim on a block; the strands' {@code takesBlood} delegates to it.
	 */
	@Test
	void receivesBloodIsTheOneRule() throws IOException {
		String dispatcher = SourceAssertions.readMainJava("common/manipulation/verb/SculptingDispatcher.java");
		SourceAssertions.assertContains("the dispatcher drops an unasked claim on a block that receives blood", dispatcher,
				"ReceivesBlood.test(");
		String strand = SourceAssertions.readMainJava("common/manipulation/verb/strand/StrandSculpting.java");
		SourceAssertions.assertContains("takesBlood delegates to ReceivesBlood", strand, "ReceivesBlood.test(");
		SourceAssertions.assertNotContains("takesBlood decides nothing itself", strand, "isBloodInteractionBlock");
		TreeSet<String> deciding = new TreeSet<>();
		try (var files = Files.walk(RepoPaths.MAIN_JAVA.resolve("common/manipulation"))) {
			for (var file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
				String text = SourceAssertions.read(file);
				if (text.contains("isBloodInteractionBlock(") || text.contains("instanceof ProjectedBloodSink")) {
					deciding.add(RepoPaths.display(file));
				}
			}
		}
		assertEquals(Set.of("src/main/java/com/vincenthuto/hemomancy/common/manipulation/verb/ReceivesBlood.java"), deciding,
				"decide what receives blood in ReceivesBlood only");
	}

	private static void assertOrdered(String label, String text, List<String> steps) {
		int last = -1;
		for (String step : steps) {
			int at = text.indexOf(step);
			assertTrue(at >= 0, label + " chain lost the step " + step);
			assertTrue(at > last, label + " chain runs " + step + " out of order");
			last = at;
		}
	}
}
