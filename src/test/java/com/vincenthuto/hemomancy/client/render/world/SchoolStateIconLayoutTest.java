package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules;
import com.vincenthuto.hemomancy.support.RepoPaths;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;

import static org.junit.jupiter.api.Assertions.*;

class SchoolStateIconLayoutTest {
	@Test
	void everySchoolHasOneIconAndVeiledHasNone() {
		assertEquals(EnumBloodTemper.values().length, SchoolStateIconLayout.ORDER.size());
		var schools = EnumSet.noneOf(EnumBloodTemper.class);
		for (SchoolState state : SchoolStateIconLayout.ORDER) assertTrue(schools.add(SchoolStates.school(state)), state.name());
		assertFalse(SchoolStateIconLayout.ORDER.contains(SchoolState.VEILED));
	}

	@Test
	void theRowIsCentredAndItsIconsStandSideBySide() {
		assertEquals(0, SchoolStateIconLayout.rowWidth(0));
		assertEquals(16, SchoolStateIconLayout.rowWidth(1));
		assertEquals(52, SchoolStateIconLayout.rowWidth(3));
		assertEquals(-8.0F, SchoolStateIconLayout.left(0, 1));
		assertEquals(-26.0F, SchoolStateIconLayout.left(0, 3));
		assertEquals(-8.0F, SchoolStateIconLayout.left(1, 3));
		assertEquals(10.0F, SchoolStateIconLayout.left(2, 3));
		for (int count = 1; count <= 8; count++) {
			float first = SchoolStateIconLayout.left(0, count);
			float lastRight = SchoolStateIconLayout.left(count - 1, count) + SchoolStateIconLayout.ICON;
			assertEquals(-first, lastRight, 0.0001F, "a row of " + count + " is off centre");
		}
	}

	@Test
	void theNumeralFollowsTheLevelFromOneToFive() {
		assertEquals(0, SchoolStateIconLayout.numeral(1));
		assertEquals(2, SchoolStateIconLayout.numeral(3));
		assertEquals(4, SchoolStateIconLayout.numeral(5));
		assertEquals(4, SchoolStateIconLayout.numeral(9));
		assertEquals(0, SchoolStateIconLayout.numeral(0));
	}

	@Test
	void lodestonePrintsItsNeedleCount() {
		for (int needles = 1; needles <= LodgedNeedleRules.RAISED_CAP; needles++) {
			int shown = SchoolStateIconLayout.shown(SchoolState.LODESTONE, 1, needles);
			assertEquals(needles, shown, "Lodestone with " + needles + " needles");
			assertEquals(needles - 1, SchoolStateIconLayout.numeral(shown));
		}
		assertEquals(1, SchoolStateIconLayout.shown(SchoolState.LODESTONE, 1, 0), "Lodestone with no needle prints its level");
		assertEquals(2, SchoolStateIconLayout.shown(SchoolState.RIME, 2, 4), "another state printed needles");
		assertTrue(LodgedNeedleRules.RAISED_CAP <= SchoolStateIconLayout.NUMERALS,
				"the numeral strip cannot print the raised needle cap");
	}

	@Test
	void anIconFadesOverItsLastTicksAndRidesAboveAName() {
		assertEquals(1.0F, SchoolStateIconLayout.alpha(40));
		assertEquals(0.5F, SchoolStateIconLayout.alpha(5), 0.0001F);
		assertEquals(0.0F, SchoolStateIconLayout.alpha(-3));
		assertTrue(SchoolStateIconLayout.height(1.8, true) > SchoolStateIconLayout.height(1.8, false));
		assertEquals(1.8 + SchoolStateIconLayout.LIFT, SchoolStateIconLayout.height(1.8, false), 0.0001);
	}

	@Test
	void theArtIsWhatTheLayoutSaysItIs() throws IOException {
		Path textures = RepoPaths.ROOT.resolve("src/main/resources/assets/hemomancy/textures");
		BufferedImage numerals = ImageIO.read(Files.newInputStream(textures.resolve("gui/school_state/numerals.png")));
		assertEquals(SchoolStateIconLayout.NUMERAL_WIDTH * SchoolStateIconLayout.NUMERALS, numerals.getWidth());
		assertEquals(SchoolStateIconLayout.NUMERAL_HEIGHT, numerals.getHeight());
		for (SchoolState state : SchoolStateIconLayout.ORDER) {
			String name = switch (state) {
				case PRESSURE -> "sanguine_pressure";
				default -> state.name().toLowerCase(java.util.Locale.ROOT);
			};
			BufferedImage icon = ImageIO.read(Files.newInputStream(textures.resolve("mob_effect/" + name + ".png")));
			assertEquals(SchoolStateIconLayout.SOURCE, icon.getWidth(), name);
			assertEquals(SchoolStateIconLayout.SOURCE, icon.getHeight(), name);
			// Nothing of the art lies in the margin the row crops away.
			int edge = SchoolStateIconLayout.SOURCE - 1;
			for (int i = 0; i < SchoolStateIconLayout.SOURCE; i++) {
				for (int[] at : new int[][] {{i, 0}, {i, edge}, {0, i}, {edge, i}})
					assertEquals(0, icon.getRGB(at[0], at[1]) >>> 24, name + " has art in its margin at " + at[0] + "," + at[1]);
			}
		}
	}
}
