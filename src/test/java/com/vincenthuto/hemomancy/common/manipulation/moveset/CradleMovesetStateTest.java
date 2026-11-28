package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Staff's moveset as the Staff Cradle sets it, on the known-manipulations attachment (2026-11-27). */
class CradleMovesetStateTest {
	@Test
	void plainBloodIsTheDefault() {
		KnownManipulations known = new KnownManipulations();
		assertNull(known.getMovesetTemper());
		assertEquals("", known.getMovesetHeavy(EnumBloodTemper.FERRIC));
		assertTrue(known.getMovesetHeavies().isEmpty());
	}

	@Test
	void theTemperAndEachHeavyAreSaved() {
		KnownManipulations known = new KnownManipulations();
		known.setMovesetTemper(EnumBloodTemper.FERRIC);
		known.setMovesetHeavy(EnumBloodTemper.FERRIC, "sanguine_magnetism");
		known.setMovesetHeavy(EnumBloodTemper.ANIMUS, "blood_lash");
		known.setFamilyVariant("blood_needle", "blood_needle_fan");
		KnownManipulations restored = new KnownManipulations();
		restored.deserializeNBT(null, known.serializeNBT(null));
		assertEquals(EnumBloodTemper.FERRIC, restored.getMovesetTemper());
		assertEquals("sanguine_magnetism", restored.getMovesetHeavy(EnumBloodTemper.FERRIC));
		assertEquals("blood_lash", restored.getMovesetHeavy(EnumBloodTemper.ANIMUS));
		assertEquals("", restored.getMovesetHeavy(EnumBloodTemper.LUX));
		assertEquals("blood_needle_fan", restored.getFamilyVariant("blood_needle"));
	}

	@Test
	void plainBloodIsSavedAsNoTemper() {
		KnownManipulations known = new KnownManipulations();
		known.setMovesetTemper(EnumBloodTemper.LUX);
		known.setMovesetTemper(null);
		KnownManipulations restored = new KnownManipulations();
		restored.setMovesetTemper(EnumBloodTemper.MORTEM);
		restored.deserializeNBT(null, known.serializeNBT(null));
		assertNull(restored.getMovesetTemper());
	}

	@Test
	void theMovesetIsCopiedOnDeath() {
		KnownManipulations old = new KnownManipulations();
		old.setMovesetTemper(EnumBloodTemper.TENEBRIS);
		old.setMovesetHeavy(EnumBloodTemper.TENEBRIS, "umbral_rend");
		KnownManipulations clone = new KnownManipulations();
		clone.setCapa(old);
		assertEquals(EnumBloodTemper.TENEBRIS, clone.getMovesetTemper());
		assertEquals("umbral_rend", clone.getMovesetHeavy(EnumBloodTemper.TENEBRIS));
		// The copy is its own: changing the old one after death leaves the clone as it was.
		old.setMovesetHeavy(EnumBloodTemper.TENEBRIS, "");
		assertEquals("umbral_rend", clone.getMovesetHeavy(EnumBloodTemper.TENEBRIS));
	}

	@Test
	void aBlankHeavyClearsTheChoice() {
		KnownManipulations known = new KnownManipulations();
		known.setMovesetHeavy(EnumBloodTemper.LUX, "hematic_flare");
		known.setMovesetHeavy(EnumBloodTemper.LUX, "");
		assertEquals("", known.getMovesetHeavy(EnumBloodTemper.LUX));
		assertTrue(known.getMovesetHeavies().isEmpty());
	}

	@Test
	void anOlderSavesPinsRingAndToolSelectionAreIgnored() {
		CompoundTag movesetState = new CompoundTag();
		movesetState.putString("staffGrip", "OPEN");
		ListTag pins = new ListTag();
		for (String key : new String[] { "manipulation:blood_shot", "", "thelemic:sanguine_fists", "" }) pins.add(StringTag.valueOf(key));
		movesetState.put("auxiliaryPins", pins);
		movesetState.putString("selectedTool", "manipulation:vascular_dowsing");
		movesetState.putString("movesetTemper", "NOT_A_TEMPER");
		CompoundTag heavies = new CompoundTag();
		heavies.putString("NOT_A_TEMPER", "blood_shot");
		heavies.putString("ANIMUS", "blood_shot");
		movesetState.put("movesetHeavies", heavies);
		movesetState.put("familyVariants", new CompoundTag());
		ListTag saved = new ListTag();
		saved.add(movesetState);
		KnownManipulations restored = new KnownManipulations();
		restored.deserializeNBT(null, saved);
		assertEquals(StaffGrip.OPEN, restored.getStaffGrip());
		assertNull(restored.getMovesetTemper());
		assertEquals("blood_shot", restored.getMovesetHeavy(EnumBloodTemper.ANIMUS));
		assertEquals(1, restored.getMovesetHeavies().size());
	}
}
