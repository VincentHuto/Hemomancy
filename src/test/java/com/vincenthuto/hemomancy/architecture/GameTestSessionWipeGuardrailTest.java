package com.vincenthuto.hemomancy.architecture;

import com.vincenthuto.hemomancy.support.RepoPaths;
import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A GameTest never wipes a session map other tests share (2026-12-04). A {@code clearSessionState()} empties the map
 * for every player on the server, so a test that called {@code BloodManipulation.clearSessionState()} in the shared
 * default batch zeroed whichever test was mid-cooldown in the same chunk of fifty
 * ({@code AnimusMovesetGameTests.slabFallsOnReleaseAndLaysPressure}, "the fall started no cooldown", four failures).
 * A test resets its own player instead ({@code capCooldown(player, 0)}, a map's {@code logout(uuid)}); a wipe that
 * must stay runs in a batch of its own, or outside the test grid, and is listed here as file and class with its
 * reason.
 */
class GameTestSessionWipeGuardrailTest {
	private static final Pattern WIPE = Pattern.compile("\\b([A-Z]\\w*)\\.clearSessionState\\(\\)");
	private static final Map<String, String> ALLOWED = Map.ofEntries(
			Map.entry("HarbingerJourneyAutomation.java BloodManipulation", "the opt-in playthrough driver, one player at a time"),
			Map.entry("AnimusMortemVisualReview.java BloodManipulation", "a review client, no test beside it"),
			Map.entry("FerricDuctilisReview.java BloodManipulation", "a review client, no test beside it"),
			Map.entry("LuxUmbraRibbonReview.java BloodManipulation", "a review client, no test beside it"),
			Map.entry("ManipulationChargeVisualReview.java BloodManipulation", "a review client, no test beside it"),
			Map.entry("ThermalCastReview.java BloodManipulation", "a review client, no test beside it"),
			Map.entry("ManipulationRemoteAcceptance.java BloodManipulation", "the opt-in disposable acceptance server"),
			Map.entry("LuxUmbraVisualReview.java ManipulationReactiveEvents", "a review client, no test beside it"),
			Map.entry("ManipulationVisualReview.java ManipulationReactiveEvents", "a review client, no test beside it"),
			Map.entry("CombatTargetingMatrixGameTests.java StillArt", "batch combat_matrix_court_followers, one test"),
			Map.entry("ManipulationCastFixGameTests.java ManipulationReactiveEvents", "batch hematic_beacon_refresh, one test"),
			Map.entry("LidlessPassageGameTests.java LidlessPassageService", "batch lidless_server_stop, one test: it proves the wipe"));

	@Test
	void noGameTestWipesASessionMapOtherTestsShare() throws IOException {
		List<String> found = new ArrayList<>();
		try (Stream<Path> files = Files.walk(RepoPaths.GAMETEST_JAVA)) {
			for (Path path : files.filter(p -> p.toString().endsWith(".java")).toList()) {
				Matcher wipe = WIPE.matcher(SourceAssertions.read(path));
				while (wipe.find()) found.add(path.getFileName() + " " + wipe.group(1));
			}
		}
		List<String> offenders = found.stream().filter(key -> !ALLOWED.containsKey(key)).distinct().toList();
		assertTrue(offenders.isEmpty(), "These GameTests wipe a session map for every player while other tests run: "
				+ offenders + ". Reset your own player (capCooldown(player, 0), the map's logout(uuid)), or give the test "
				+ "a batch of its own and list it here with the reason.");
		assertEquals(new TreeSet<>(ALLOWED.keySet()), new TreeSet<>(found), "an allowed wipe that is gone comes off the list");
	}
}
