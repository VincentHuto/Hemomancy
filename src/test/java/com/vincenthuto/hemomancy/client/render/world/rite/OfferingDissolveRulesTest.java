package com.vincenthuto.hemomancy.client.render.world.rite;

import com.vincenthuto.hemomancy.common.rite.harbinger.WorkingCraftDaemonPath;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

final class OfferingDissolveRulesTest {
	@Test
	void theOfferingBreaksWhileTheDaemonStillHangsOverIt() {
		assertTrue(OfferingDissolveRules.BREAK_TICKS < WorkingCraftDaemonPath.ABSORB_TICKS);
		assertTrue(OfferingDissolveRules.BREAK_TICKS >= 4, "long enough to see it pulled up and strain");
	}

	@Test
	void itRisesTowardTheDaemonAndNeverSinksBack() {
		float previous = 0.0F;
		for (int tick = 0; tick <= OfferingDissolveRules.BREAK_TICKS; tick++) {
			float lift = OfferingDissolveRules.lift(tick);
			assertTrue(lift >= previous, "never sinks back into the brazier at tick " + tick);
			previous = lift;
		}
		assertTrue(OfferingDissolveRules.lift(OfferingDissolveRules.BREAK_TICKS) > 0.4F, "pulled well up toward the daemon");
	}

	@Test
	void itStrainsThenIsGoneOnceItBreaks() {
		assertTrue(OfferingDissolveRules.strain(OfferingDissolveRules.BREAK_TICKS - 1.0F) > OfferingDissolveRules.strain(1.0F),
				"shudders harder as it is about to break");
		assertTrue(OfferingDissolveRules.scale(0.0F) > 0.0F);
		assertEquals(0.0F, OfferingDissolveRules.scale(OfferingDissolveRules.BREAK_TICKS), 1.0E-6F, "broken, not shrunk away");
		assertEquals(0.0F, OfferingDissolveRules.scale(OfferingDissolveRules.BREAK_TICKS + 10.0F), 1.0E-6F);
	}

	@Test
	void itShattersOnceAndNeverAgainWhileItsBeatLingers() throws IOException {
		assertTrue(OfferingDissolveRules.shattersNow(OfferingDissolveRules.BREAK_TICKS));
		assertFalse(OfferingDissolveRules.shattersNow(OfferingDissolveRules.BREAK_TICKS - 1.0F));
		assertFalse(OfferingDissolveRules.shattersNow(OfferingDissolveRules.BREAK_TICKS + 50.0F),
				"a beat that lingers in the event list must not spray crumbs again");
	}

}
