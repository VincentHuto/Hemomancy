package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulations;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StaffGripTest {
	@Test
	void defaultIsWeapon() {
		assertEquals(StaffGrip.WEAPON, StaffGrip.DEFAULT);
		assertEquals(StaffGrip.WEAPON, new KnownManipulations().getStaffGrip());
		assertEquals(StaffGrip.WEAPON, StaffGrip.byName(""));
		assertEquals(StaffGrip.WEAPON, StaffGrip.byName("sideways"));
		assertEquals(StaffGrip.OPEN, StaffGrip.WEAPON.other());
	}

	@Test
	void theGripIsSavedWithTheVerb() {
		KnownManipulations known = new KnownManipulations();
		known.setStaffGrip(StaffGrip.OPEN);
		KnownManipulations restored = new KnownManipulations();
		restored.deserializeNBT(null, known.serializeNBT(null));
		assertEquals(StaffGrip.OPEN, restored.getStaffGrip());
	}
}
