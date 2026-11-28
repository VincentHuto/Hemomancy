package com.vincenthuto.hemomancy.architecture;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.assertNotContains;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Lux's moveset (blood moveset, stage 3) keeps its moves its own: the glint, the pane and the glide name no other
 * school's class (no shared kit), move the body only through the movement service, and Lux's focus and every session
 * map the moves keep are cleared on the hub and at logout.
 */
final class LuxMovesetGuardrailTest {
	private static final String LUX = "common/manipulation/lux/";
	private static final List<String> MOVES = List.of("FlareGlintLight", "SpecularPaneSculpting", "SpecularPaneGuard",
			"SpecularPaneEvents", "WakeGlideMove", "LuxFocus");
	private static final List<String> OTHER_SCHOOLS = List.of("flammeus", "congeatio", "ferric", "ductilis", "mortem", "tenebris");

	@Test
	void theMovesNameNoOtherSchoolsClass() {
		for (String move : MOVES) {
			String source = SourceAssertions.readMainJava(LUX + move + ".java");
			for (String school : OTHER_SCHOOLS) {
				assertNotContains(move + " names no " + school + " class", source, ".manipulation." + school + ".");
			}
		}
	}

	@Test
	void theGlideMovesTheBodyOnlyThroughTheMovementService() {
		String glide = SourceAssertions.readMainJava(LUX + "WakeGlideMove.java");
		assertContains("the server's glide pushes through the movement service", glide, "MoveService.push(");
		assertNotContains("the glide never grants flight", glide, "mayfly");
		assertNotContains("the glide never grants flight", glide, "FlightArbiter");
		String server = SourceAssertions.methodBody(glide, "public void tick(ServerPlayer player)");
		assertNotContains("the server's tick sets no velocity of its own", server, "setDeltaMovement(");
	}

	@Test
	void theFocusAndTheMovesSessionsAreClearedOnTheHub() {
		String hub = SourceAssertions.readMainJava("common/event/TransientServerStateEvents.java");
		for (String owner : List.of("LuxFocus", "FlareGlintLight", "SpecularPaneGuard", "WakeGlideMove")) {
			assertContains(owner + " is cleared with the session", hub, "lux." + owner + ".clearSessionState()");
			assertContains(owner + " forgets a player who logs out", hub, "lux." + owner + ".logout(");
		}
	}

	@Test
	void thePaneJoinsTheReduceBandAndReadsWhatLandsOnlyFromManipulationInit() {
		String init = SourceAssertions.readMainJava("common/init/ManipulationInit.java");
		assertContains("the pane meets melee in the reduce band", init,
				"DamageStages.guard(DamageStages.GuardBand.REDUCE, SpecularPaneGuard::struck)");
		assertContains("the pane reads what its returns land", init, "DamageStages.reader(SpecularPaneGuard::returned)");
	}
}
