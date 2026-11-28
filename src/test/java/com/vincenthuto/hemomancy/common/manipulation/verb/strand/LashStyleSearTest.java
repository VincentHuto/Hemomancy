package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.verb.Sculptings;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3 (Flammeus): the sear is Searing Lash's alone. Its tap runs the strand's whole length, the tip
 * taking the whole tap and every other body on the line half of it; no other lash sets the trait, and the trait changes
 * nothing but the tap.
 */
class LashStyleSearTest {
	private static LashStyle style(Object sculpting) {
		return ((StrandSculpting) sculpting).spec().lash().style();
	}

	@Test
	void onlySearingLashSears() {
		assertEquals(0.0F, LashStyle.PLAIN.searsLength());
		assertFalse(style(Sculptings.bloodLash()).sears(), "the whip tap stops at the first body");
		assertFalse(style(Sculptings.gloamLacerationLash()).sears(), "Gloam's tap stops at the first body");
		assertEquals(0.5F, style(Sculptings.searingLashStrand()).searsLength(), 1.0E-6F);
	}

	@Test
	void theTipIsTheBodyNearestTheLinesEnd() {
		Vec3 end = new Vec3(0.0D, 1.5D, 9.0D);
		List<Vec3> centres = List.of(new Vec3(0.0D, 1.0D, 2.0D), new Vec3(0.1D, 1.0D, 7.5D), new Vec3(0.0D, 1.0D, 4.0D));
		assertEquals(1, SearRules.tip(centres, end));
		assertEquals(-1, SearRules.tip(List.of(), end), "no body on the line has no tip");
	}

	@Test
	void theTipTakesTheWholeTapAndTheLengthHalf() {
		LashStyle searing = style(Sculptings.searingLashStrand());
		float tap = ((StrandSculpting) Sculptings.searingLashStrand()).spec().lash().tapDamage();
		assertEquals(7.0F, SearRules.damage(true, tap, searing), 1.0E-6F);
		assertEquals(3.5F, SearRules.damage(false, tap, searing), 1.0E-6F);
	}

	@Test
	void theTraitChangesNothingButTheTap() {
		LashStyle searing = style(Sculptings.searingLashStrand());
		LashStyle without = searing.searsLength(0.0F);
		assertEquals(without.tailDamage(7.0F), searing.tailDamage(7.0F), 1.0E-6F);
		for (double charge : new double[] {0.0D, 0.5D, 1.0D}) {
			assertEquals(without.crackRadius(charge), searing.crackRadius(charge), 1.0E-9D);
		}
	}

	@Test
	void theSearAccentRoundTripsThroughTheAccentBits() {
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			StrandCue.DecodedAccent decoded = StrandCue.decodeAccent(StrandCue.encodeAccent(StrandCue.Accent.SEAR, school, null));
			assertEquals(StrandCue.Accent.SEAR, decoded.accent());
			assertEquals(school, decoded.primary());
		}
		assertTrue(SearRules.THROW_TICKS < SearRules.SEAM_END && SearRules.SEAM_END < SearRules.FRAY_END,
				"throw, seam, fray in order");
	}
}
