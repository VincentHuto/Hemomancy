package com.vincenthuto.hemomancy.architecture;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vincenthuto.hemomancy.support.SourceAssertions;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * Mortem's moveset looks (blood moveset, stage 3): the four new focal moves (the reaping cut, the Hunger's tether, the
 * Dead Pledge, Gravewalk) are each their own geometry class hooked in the one manipulation pass ahead of the shared
 * Animus and Mortem tier, the pledge rooted on the body, none borrowing another move's geometry or a vanilla particle;
 * the body behind them is one claiming pose, and the walker's hiding and vignette are their own client classes.
 */
class MortemMovesetVisualSourceTest {
	private static final String WORLD = "client/render/world/";
	private static final List<String> GEOMETRY = List.of("ReapingCutGeometry", "HungerDrawGeometry", "DeadPledgeGeometry",
			"GravewalkGeometry");
	/** Other moves' geometry the new classes must not borrow: the siphon rope, Carrion's tendril, the riposte, the old tier. */
	private static final List<String> NOT_REUSED = List.of("MycophantSiphonTetherGeometry", "AnimusMortemGeometry",
			"HematicRiposteGeometry", "FruitingContagionGeometry", "FuneralBellGeometry", "BloomOfRotGeometry",
			"BloodGuardGeometry", "StrandSchoolGeometry", "CauteryGuardGeometry", "IronRetortGuardGeometry", "NeedleFlickGeometry",
			"GlacialCourseGeometry", "RadiantWakeGeometry");

	@Test
	void eachFocalMoveIsHookedAheadOfTheSharedTiers() {
		String renderer = SourceAssertions.readMainJava(WORLD + "ManipulationVisualRenderer.java");
		int shared = renderer.indexOf("if(AnimusMortemGeometry.handles(packet.form())) {");
		assertTrue(shared > 0, "the shared Animus and Mortem tier moved; re-anchor this guardrail");
		for (String geometry : GEOMETRY) {
			int hook = renderer.indexOf(geometry + ".handles(");
			assertTrue(hook > 0 && hook < shared, geometry + " must be hooked before the shared tiers");
		}
		String anchored = SourceAssertions.methodBody(renderer, "static boolean bodyAnchored(");
		SourceAssertions.assertContains("bodyAnchored", anchored, "DeadPledgeGeometry.handles(form)");
		SourceAssertions.assertContains("bodyAnchored", anchored, "ReapingCutGeometry.handles(form)");
		SourceAssertions.assertContains("bodyAnchored", anchored, "HungerDrawGeometry.anchored(form)");
	}

	@Test
	void noFocalMoveBorrowsAnotherMovesGeometry() {
		for (String geometry : GEOMETRY) {
			String source = SourceAssertions.readMainJava(WORLD + geometry + ".java");
			for (String other : NOT_REUSED) SourceAssertions.assertNotContains(geometry, source, other + ".");
			SourceAssertions.assertNotContains(geometry, source, "ParticleTypes");
			SourceAssertions.assertNotContains(geometry, source, "Mth.smoothstep");
			SourceAssertions.assertNotContains(geometry, source, "RenderType.create");
			SourceAssertions.assertNotContains(geometry, source, "RenderLevelStageEvent");
		}
	}

	@Test
	void theBodyBehindTheMovesIsOneClaimingPose() {
		String registry = SourceAssertions.readMainJava("client/player/PlayerAnimationRegistry.java");
		int mortem = registry.indexOf("claims(\"mortem_moveset\"");
		assertTrue(mortem > 0 && mortem < registry.indexOf("claims(\"strand_stroke\""),
				"Mortem's poses claim the frame ahead of the strand stroke");
		SourceAssertions.assertContains("PlayerAnimationRegistry", registry, "MortemMovesetPlayerPose.apply(");
	}

	@Test
	void theWalkerUnderTheGroundIsHiddenAndSeesSoil() {
		String events = SourceAssertions.readMainJava("client/event/GravewalkClientEvents.java");
		SourceAssertions.assertContains("GravewalkClientEvents", events, "RenderPlayerEvent.Pre");
		SourceAssertions.assertContains("GravewalkClientEvents", events, "RenderHandEvent");
		String layers = SourceAssertions.readMainJava("client/registry/GuiLayerRegistrar.java");
		SourceAssertions.assertContains("GuiLayerRegistrar", layers, "GravewalkVignetteLayer.render(");
	}
}
