package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Kind;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Traits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the Reliquary equips into the radial's pool (2026-11-27): no pins, one selected memory, R casts it. */
class ReliquaryPoolTest {
	@Test
	void aMemoryWithAnRCastIsEquippedToBeCast() {
		assertEquals(Kind.CASTS, ReliquaryPool.kind(new Traits(false, false, false, false)));
		assertEquals(Kind.CASTS, ReliquaryPool.kind(Traits.THELEMIC));
		// A tool memory that also casts on R is equipped for its cast; selected, it also sculpts the open grip.
		assertEquals(Kind.CASTS, ReliquaryPool.kind(new Traits(false, false, false, true)));
	}

	@Test
	void aWeaponFormIsKnownNeverEquipped() {
		// Weapon forms in the moveset (2026-11-28): G flicks the Cradle Temper's form; the radial never carries one.
		assertEquals(Kind.NONE, ReliquaryPool.kind(new Traits(false, false, true, false)));
		assertEquals(Kind.NONE, ReliquaryPool.kind(new Traits(true, false, true, false)));
	}

	@Test
	void aRingOnlyToolWithNothingToCastIsEquippedToBeSelected() {
		assertEquals(Kind.TOOL, ReliquaryPool.kind(new Traits(true, false, false, true)));
		assertTrue(Kind.TOOL.equippable());
		assertFalse(Kind.TOOL.castsOnR());
	}

	@Test
	void nothingToCastAndNothingToSelectIsNeverEquipped() {
		assertEquals(Kind.NONE, ReliquaryPool.kind(new Traits(true, false, false, false)));
		assertEquals(Kind.NONE, ReliquaryPool.kind(new Traits(false, true, false, false)));
		assertFalse(Kind.NONE.equippable());
	}
}
