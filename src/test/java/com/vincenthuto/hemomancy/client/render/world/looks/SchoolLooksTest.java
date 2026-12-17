package com.vincenthuto.hemomancy.client.render.world.looks;

import com.vincenthuto.hemomancy.client.render.world.ManipulationMaterials;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchoolLooksTest {
	private static final List<String> SCHOOLS = List.of("ANIMUS", "FLAMMEUS", "DUCTILIS", "LUX", "MORTEM", "CONGEATIO",
			"FERRIC", "TENEBRIS", "PLAIN");
	private static final String PACKAGE = "com.vincenthuto.hemomancy.client.render.world.looks.";

	@Test
	void eightFormsAreReservedForEachSchoolAtTheEndOfTheEnum() {
		Form[] forms = Form.values();
		int first = forms.length - SCHOOLS.size() * SchoolLooks.RESERVED_PER_SCHOOL;
		assertEquals(Form.EYE_SHADOW.ordinal() + 1, first, "the reserved block follows the last form in use");
		for (int school = 0; school < SCHOOLS.size(); school++)
			for (int n = 1; n <= SchoolLooks.RESERVED_PER_SCHOOL; n++) {
				Form form = forms[first + school * SchoolLooks.RESERVED_PER_SCHOOL + n - 1];
				assertEquals(SCHOOLS.get(school) + "_LOOK_" + n, form.name());
				assertTrue(SchoolLooks.reserved(form), form.name());
			}
		assertEquals(SCHOOLS.size() * SchoolLooks.RESERVED_PER_SCHOOL,
				Arrays.stream(forms).filter(SchoolLooks::reserved).count());
		assertFalse(SchoolLooks.reserved(Form.EYE_SHADOW));
		assertFalse(SchoolLooks.reserved(Form.STRAND));
	}

	@Test
	void aReservedFormDrawsOnItsSchoolsMaterial() {
		for (String school : SCHOOLS) {
			ManipulationMaterials expected = ManipulationMaterials.valueOf(school);
			for (int n = 1; n <= SchoolLooks.RESERVED_PER_SCHOOL; n++)
				assertEquals(expected, ManipulationMaterials.forForm(Form.valueOf(school + "_LOOK_" + n)), school + " " + n);
		}
	}

	@Test
	void aLookRegisteredOnAReservedFormIsThatSchools() {
		SchoolLooks.registerAll();
		for (String school : SCHOOLS)
			for (int n = 1; n <= SchoolLooks.RESERVED_PER_SCHOOL; n++) {
				Form form = Form.valueOf(school + "_LOOK_" + n);
				SchoolLooks.of(form).ifPresent(found -> assertEquals(PACKAGE + school.toLowerCase(Locale.ROOT),
						found.getClass().getPackageName(), form.name()));
			}
	}

	@Test
	void formsNoLookClaimsKeepTheOldDrawing() {
		SchoolLooks.registerAll();
		for (Form form : List.of(Form.STRAND, Form.STRAND_ACCENT, Form.RUSH, Form.WARD, Form.WEAPON_CONJURE,
				Form.CAST_IMPACT, Form.WOKEN_FLAME, Form.CHUM_BLOOM, Form.HEMORATH_RELIQUARY, Form.TENEBRIS_LOOK_8))
			assertTrue(SchoolLooks.of(form).isEmpty(), form.name());
	}

	@Test
	void eachLookIsItsOwnClassAndAFormHasOneLook() {
		SchoolLooks.registerAll();
		// One manipulation's forms share its look; two manipulations never share a class.
		assertSame(SchoolLooks.of(Form.ANEURYSM_CHARGE).orElseThrow(), SchoolLooks.of(Form.ANEURYSM_RUPTURE).orElseThrow());
		assertNotSame(SchoolLooks.of(Form.CLOUD).orElseThrow().getClass(),
				SchoolLooks.of(Form.ANIMUS_LOOK_3).orElseThrow().getClass());
		assertThrows(IllegalStateException.class, () -> SchoolLooks.register(Form.CLOUD, context -> {}));
	}

	@Test
	void registeringAgainStartsFromNothing() {
		SchoolLooks.registerAll();
		var cloud = SchoolLooks.of(Form.CLOUD).orElseThrow();
		SchoolLooks.registerAll();
		assertEquals(cloud.getClass(), SchoolLooks.of(Form.CLOUD).orElseThrow().getClass());
		assertNotSame(cloud, SchoolLooks.of(Form.CLOUD).orElseThrow());
	}

	@Test
	void aSharedFormsOtherManipulationsWaitOnTheirReservedFormsWithTheOldLook() {
		SchoolLooks.registerAll();
		for (Form form : List.of(Form.ANIMUS_LOOK_1, Form.ANIMUS_LOOK_2, Form.ANIMUS_LOOK_3, Form.ANIMUS_LOOK_4,
				Form.PLAIN_LOOK_1, Form.FLAMMEUS_LOOK_1, Form.FLAMMEUS_LOOK_2, Form.FLAMMEUS_LOOK_3, Form.DUCTILIS_LOOK_1,
				Form.DUCTILIS_LOOK_2, Form.DUCTILIS_LOOK_3, Form.LUX_LOOK_1, Form.LUX_LOOK_2, Form.FERRIC_LOOK_1,
				Form.TENEBRIS_LOOK_1, Form.TENEBRIS_LOOK_2))
			assertTrue(SchoolLooks.of(form).isPresent(), form.name());
		// A secondary drawing an iron form joins the solid pass with it.
		assertTrue(SchoolLooks.of(Form.FERRIC_LOOK_1).orElseThrow().solidPass());
		assertFalse(SchoolLooks.of(Form.FLAMMEUS_LOOK_1).orElseThrow().solidPass());
	}
}
