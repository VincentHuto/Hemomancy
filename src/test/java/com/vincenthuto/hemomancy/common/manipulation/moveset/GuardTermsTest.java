package com.vincenthuto.hemomancy.common.manipulation.moveset;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3: a school guard meets a hit with the plain block's arithmetic at its own terms. The plain terms
 * are the tuning's; each term is set on its own and held to what it can mean; a dry owner's pulse takes off its work
 * share of what was blocked.
 */
class GuardTermsTest {
	@AfterEach
	void restore() {
		MovesetTuning.set(null);
	}

	@Test
	void thePlainTermsAreTheTuningsAndPaidByNoMemory() {
		GuardTerms plain = GuardTerms.plain();
		assertEquals(MovesetTuning.DEFAULT.guardBlockShare(), plain.share());
		assertEquals(MovesetTuning.DEFAULT.guardMlPerPoint(), plain.mlPerPoint());
		assertEquals(MovesetTuning.DEFAULT.guardArcDegrees(), plain.arcDegrees());
		assertNull(plain.owner(), "the plain block pays through its own source");
		MovesetTuning.set(new MovesetTuning(0.3, 2.0, 2.0, 60.0, 0.5, 25.0, 20, 0.9, 5, true, 0.6, 6));
		assertEquals(0.3D, GuardTerms.plain().share(), "the plain terms follow the tuning");
	}

	@Test
	void eachTermIsSetOnItsOwnAndHeldToWhatItCanMean() {
		GuardTerms cautery = GuardTerms.plain().share(0.4D).price(3.0D).arc(90.0D);
		assertEquals(0.4D, cautery.share());
		assertEquals(3.0D, cautery.mlPerPoint());
		assertEquals(90.0D, cautery.arcDegrees());
		assertEquals(1.0D, GuardTerms.plain().share(2.0D).share());
		assertEquals(0.0D, GuardTerms.plain().price(-1.0D).mlPerPoint());
		assertEquals(180.0D, GuardTerms.plain().arc(360.0D).arcDegrees(), "180 meets a hit from any side");
	}

	@Test
	void aWholeArcMeetsAHitFromBehind() {
		assertTrue(GuardRules.inArc(new net.minecraft.world.phys.Vec3(0, 0, 1), new net.minecraft.world.phys.Vec3(0, 0, -1),
				GuardTerms.plain().arc(180.0D).arcDegrees()));
	}

	@Test
	void aDryPulseTakesOffItsWorkShare() {
		assertEquals(4.0F, GuardRules.taken(4.0F, 1.0D));
		assertEquals(3.0F, GuardRules.taken(4.0F, 0.75D), 1.0E-6F);
		assertEquals(4.0F, GuardRules.taken(4.0F, 1.5D), "never more than was blocked");
		assertEquals(0.0F, GuardRules.taken(4.0F, -1.0D));
		assertEquals(0.0F, GuardRules.taken(-2.0F, 1.0D));
	}
}
