package com.vincenthuto.hemomancy.common.manipulation.lux;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Specular Pane's geometry: what crosses it, how far it searches, how it mirrors and aims, its arc and freshness. */
class SpecularPaneRulesTest {
	private static final double EPS = 1.0E-9D;
	private static final Vec3 EYE = new Vec3(0.0D, 1.62D, 0.0D);
	private static final Vec3 SOUTH = new Vec3(0.0D, 0.0D, 1.0D);

	@Test
	void thePaneSitsBeforeTheEyeAndALittleLow() {
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(EYE, SOUTH);
		assertEquals(1.1D, pane.centre().z, EPS);
		assertEquals(1.62D - 0.3D, pane.centre().y, EPS);
		assertEquals(1.0D, pane.up().y, EPS);
		assertEquals(0.0D, pane.right().dot(pane.normal()), EPS);
	}

	@Test
	void aShotThroughTheRectangleCrossesOneBesideItOrMovingAwayDoesNot() {
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(EYE, SOUTH);
		Vec3 incoming = new Vec3(0.0D, 0.0D, -3.15D);
		assertTrue(SpecularPaneRules.crosses(pane, new Vec3(0.0D, 1.4D, 3.0D), incoming, 0.25D));
		assertFalse(SpecularPaneRules.crosses(pane, new Vec3(2.0D, 1.4D, 3.0D), incoming, 0.25D), "a shot beside the pane crossed");
		assertFalse(SpecularPaneRules.crosses(pane, new Vec3(0.0D, 1.4D, 3.0D), incoming.scale(-1.0D), 0.25D), "a shot moving away crossed");
		assertFalse(SpecularPaneRules.crosses(pane, new Vec3(0.0D, 1.4D, 6.0D), incoming, 0.25D), "a shot still a tick away crossed");
		assertFalse(SpecularPaneRules.crosses(pane, new Vec3(0.0D, 1.4D, 0.5D), incoming, 0.25D), "a shot already behind crossed");
	}

	@Test
	void theSearchAtCrossbowSpeedReachesFourPointSixBlocks() {
		assertTrue(SpecularPaneRules.searchRadius(3.15D) >= 4.6D);
		// A crossbow bolt 4.6 blocks out is caught on the tick its next move would pass the pane.
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(EYE, SOUTH);
		Vec3 at = new Vec3(0.0D, 1.4D, 4.6D);
		Vec3 incoming = new Vec3(0.0D, 0.0D, -3.15D);
		assertFalse(SpecularPaneRules.crosses(pane, at, incoming, 0.25D));
		assertTrue(SpecularPaneRules.crosses(pane, at.add(incoming), incoming, 0.25D));
		assertTrue(at.add(incoming).distanceTo(EYE) <= SpecularPaneRules.searchRadius(3.15D));
	}

	@Test
	void aSquareFaceReversesAndFortyFiveDegreesMirrors() {
		Vec3 reversed = SpecularPaneRules.reflect(new Vec3(0.0D, 0.0D, -2.0D), SOUTH);
		assertEquals(2.0D, reversed.z, EPS);
		assertEquals(0.0D, reversed.x, EPS);
		Vec3 angled = new Vec3(1.0D, 0.0D, 1.0D).normalize();
		Vec3 banked = SpecularPaneRules.reflect(new Vec3(0.0D, 0.0D, -1.0D), angled);
		assertEquals(1.0D, banked.x, EPS);
		assertEquals(0.0D, banked.z, EPS);
	}

	@Test
	void aLitShooterIsAimedAtWithTheDropAllowedFor() {
		Vec3 from = new Vec3(0.0D, 1.5D, 1.0D);
		Vec3 shooter = new Vec3(0.0D, 1.5D, 10.0D);
		Vec3 flat = SpecularPaneRules.aimAt(from, shooter, 3.0D, 0.0D);
		assertEquals(3.0D, flat.length(), 1.0E-6D);
		assertEquals(0.0D, flat.y, 1.0E-6D);
		assertTrue(flat.z > 0.0D);
		Vec3 lofted = SpecularPaneRules.aimAt(from, shooter, 3.0D, SpecularPaneRules.ARROW_GRAVITY);
		assertTrue(lofted.y > 0.0D, "an arrow sent back was not aimed above the drop");
		assertEquals(3.0D, lofted.length(), 1.0E-6D);
	}

	@Test
	void theFrontArcIsSixtyDegrees() {
		assertTrue(SpecularPaneRules.inFrontArc(SOUTH, SOUTH));
		assertTrue(SpecularPaneRules.inFrontArc(SOUTH, new Vec3(Math.sin(Math.toRadians(59.0D)), 0.0D, Math.cos(Math.toRadians(59.0D)))));
		assertFalse(SpecularPaneRules.inFrontArc(SOUTH, new Vec3(Math.sin(Math.toRadians(61.0D)), 0.0D, Math.cos(Math.toRadians(61.0D)))));
		assertFalse(SpecularPaneRules.inFrontArc(SOUTH, SOUTH.scale(-1.0D)));
	}

	@Test
	void theFreshWindowIsSixTicksAndAQuickReRaiseHasNone() {
		assertTrue(SpecularPaneRules.fresh(0L, -1L));
		assertTrue(SpecularPaneRules.fresh(5L, -1L));
		assertFalse(SpecularPaneRules.fresh(6L, -1L));
		assertFalse(SpecularPaneRules.fresh(2L, 11L), "a raise 11 ticks after a lower was fresh");
		assertTrue(SpecularPaneRules.fresh(2L, 12L));
		assertEquals(3.0D, SpecularPaneRules.returnSpeed(2.0D, true), EPS);
		assertEquals(2.0D, SpecularPaneRules.returnSpeed(2.0D, false), EPS);
		assertEquals(240, SpecularPaneRules.returnedIlluminated(true));
		assertEquals(120, SpecularPaneRules.returnedIlluminated(false));
	}

	@Test
	void thePaneTurnsAtMostTwentyDegreesATick() {
		Vec3 east = new Vec3(1.0D, 0.0D, 0.0D);
		Vec3 turned = SpecularPaneRules.turn(SOUTH, east);
		assertEquals(Math.cos(Math.toRadians(20.0D)), turned.dot(SOUTH), 1.0E-6D);
		assertTrue(turned.x > 0.0D);
		Vec3 close = new Vec3(Math.sin(Math.toRadians(10.0D)), 0.0D, Math.cos(Math.toRadians(10.0D)));
		assertEquals(1.0D, SpecularPaneRules.turn(SOUTH, close).dot(close), 1.0E-9D);
		Vec3 behind = SpecularPaneRules.turn(SOUTH, SOUTH.scale(-1.0D));
		assertEquals(Math.cos(Math.toRadians(20.0D)), behind.dot(SOUTH), 1.0E-6D);
	}

	@Test
	void theUpkeepAndTheGlareKeepTheirGaps() {
		assertFalse(SpecularPaneRules.upkeepDue(9L));
		assertTrue(SpecularPaneRules.upkeepDue(10L));
		assertTrue(SpecularPaneRules.glareReady(-1L, 0L));
		assertFalse(SpecularPaneRules.glareReady(100L, 109L));
		assertTrue(SpecularPaneRules.glareReady(100L, 110L));
		int cue = SpecularPaneRules.returnCue(true, true, false);
		assertEquals(SpecularPaneRules.RETURN_OUT | SpecularPaneRules.RETURN_FRESH, cue);
	}
}
