package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.item.weaponart.HitShape;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Living Harpoon's strokes (2026-12-10): its own four-stroke chain in the Spear's family, and nothing else. */
class LivingHarpoonArtRulesTest {
	@Test
	void fourLightsAndNoOtherSlot() {
		var moveset = LivingHarpoonArtRules.MOVESET;
		assertEquals(4, moveset.lights().size());
		assertTrue(moveset.heavy().isEmpty(), "the throw takes the use, not a heavy");
		assertTrue(moveset.channel().isEmpty());
		assertTrue(moveset.guard().isEmpty(), "sneak-use stays the Temper's guard");
		assertTrue(moveset.movement().isEmpty());
	}

	@Test
	void noStrokeIsTheSpears() {
		Set<WeaponMove> spear = Set.copyOf(LivingSpearArtRules.MOVESET.lights());
		for (WeaponMove move : LivingHarpoonArtRules.MOVESET.lights()) {
			assertFalse(spear.contains(move), move.id() + " is one of the Spear's");
			assertFalse(move.id().startsWith("living_spear/"), move.id());
		}
	}

	@Test
	void everyStrokeIsTheHarpoonsAndInTheSpearsFamily() {
		int thrusts = 0, sweeps = 0;
		for (WeaponMove move : LivingHarpoonArtRules.MOVESET.lights()) {
			assertTrue(move.id().startsWith(LivingHarpoonArtRules.LIGHT), move.id());
			assertTrue(move.id().contains("harpoon"), move.id());
			if (move.shape() instanceof HitShape.Line) thrusts++;
			if (move.shape() instanceof HitShape.Arc) sweeps++;
		}
		assertEquals(3, thrusts, "three thrusts");
		assertEquals(1, sweeps, "one sweep");
		assertEquals(LivingHarpoonArtRules.BUTT_SWEEP, LivingHarpoonArtRules.MOVESET.lights().get(3), "the sweep ends the chain");
	}
}
