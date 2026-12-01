package com.vincenthuto.hemomancy.common.item.weaponart;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class WeaponArtShapesTest {
	/** Facing north is yaw 180; north is -z. */
	private static boolean contains(HitShape shape, double dx, double dz, double dy, double yaw) {
		return WeaponArtShapes.contains(shape, dx, dz, dy, yaw, 0.3, 0);
	}

	@Test
	void anArcTakesWhatIsInFront() {
		assertTrue(contains(new HitShape.Arc(150, 3.5), 0, -3, 0, 180));
	}

	@Test
	void anArcSparesWhatIsBehind() {
		assertFalse(contains(new HitShape.Arc(150, 3.5), 0, 3, 0, 180));
	}

	@Test
	void anArcSparesWhatIsPastItsRadius() {
		assertFalse(contains(new HitShape.Arc(150, 3.5), 0, -4.5, 0, 180));
	}

	@Test
	void anArcSparesWhatIsOutsideItsAngle() {
		assertFalse(contains(new HitShape.Arc(90, 3.5), 2.5, -0.5, 0, 180));
	}

	@Test
	void aLineIsNarrow() {
		assertTrue(contains(new HitShape.Line(5, 1), 0, -4.8, 0, 180));
		assertFalse(contains(new HitShape.Line(5, 1), 1.5, -3, 0, 180));
		assertFalse(contains(new HitShape.Line(5, 1), 0, 1, 0, 180));
	}

	@Test
	void aRingTakesEveryDirection() {
		assertTrue(contains(new HitShape.Ring(3.5), 0, 3, 0, 180));
		assertTrue(contains(new HitShape.Ring(3.5), -3, 0, 0, 180));
	}

	@Test
	void farAboveIsOut() {
		assertFalse(contains(new HitShape.Ring(3.5), 0, 1, 4, 180));
	}

	@Test
	void bothTakesWhatEitherTakes() {
		HitShape both = new HitShape.Both(new HitShape.Line(4, 1), new HitShape.Ring(1.5));
		assertTrue(contains(both, 0, -3.5, 0, 180));
		assertTrue(contains(both, 1.2, 0.5, 0, 180));
		assertFalse(contains(both, 3, 3, 0, 180));
	}

	@Test
	void aSpinTurnsTheArc() {
		// A 90 degree arc facing north spun a half turn faces south.
		assertTrue(WeaponArtShapes.contains(new HitShape.Arc(90, 3.5), 0, 3, 0, 180, 0.3, 180));
		assertFalse(WeaponArtShapes.contains(new HitShape.Arc(90, 3.5), 0, -3, 0, 180, 0.3, 180));
	}
}
