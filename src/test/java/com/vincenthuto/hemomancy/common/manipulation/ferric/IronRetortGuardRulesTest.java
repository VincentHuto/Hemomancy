package com.vincenthuto.hemomancy.common.manipulation.ferric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Retort guard (blood moveset, stage 3): the cut grows a needle to its limit, and the repel fires at the cap. */
class IronRetortGuardRulesTest {
	@Test
	void theCutGrowsANeedleToItsLimit() {
		assertEquals(0.30D, IronRetortGuardRules.cut(0), 1.0E-9D);
		assertEquals(0.42D, IronRetortGuardRules.cut(1), 1.0E-9D);
		assertEquals(0.54D, IronRetortGuardRules.cut(2), 1.0E-9D);
		assertEquals(0.66D, IronRetortGuardRules.cut(3), 1.0E-9D);
		assertEquals(0.66D, IronRetortGuardRules.cut(4), 1.0E-9D);
	}

	@Test
	void aTurnedBlowLandsLessByTheCutAndADryPulseTakesOffItsShare() {
		assertEquals(7.0F, IronRetortGuardRules.turned(10.0F, 0, 1.0D), 1.0E-4F);
		assertEquals(4.6F, IronRetortGuardRules.turned(10.0F, 2, 1.0D), 1.0E-4F);
		assertEquals(10.0F - 3.0F * 0.8F, IronRetortGuardRules.turned(10.0F, 0, 0.8D), 1.0E-4F);
	}

	@Test
	void theRepelFiresAtTheCastersCap() {
		assertFalse(IronRetortGuardRules.repels(2, LodgedNeedleRules.cap(false)));
		assertTrue(IronRetortGuardRules.repels(3, LodgedNeedleRules.cap(false)));
		assertFalse(IronRetortGuardRules.repels(3, LodgedNeedleRules.cap(true)), "a raised cap repelled at three");
		assertTrue(IronRetortGuardRules.repels(5, LodgedNeedleRules.cap(true)));
		assertEquals(4.5F, IronRetortGuardRules.repelDamage(3, 1.0D), 1.0E-4F);
		assertEquals(7.5F, IronRetortGuardRules.repelDamage(5, 1.0D), 1.0E-4F);
	}

	@Test
	void aStrikerIsRepelledOnceInItsLockout() {
		assertTrue(IronRetortGuardRules.repelReady(-1L));
		assertFalse(IronRetortGuardRules.repelReady(IronRetortGuardRules.REPEL_LOCKOUT_TICKS - 1L));
		assertTrue(IronRetortGuardRules.repelReady(IronRetortGuardRules.REPEL_LOCKOUT_TICKS));
	}
}
