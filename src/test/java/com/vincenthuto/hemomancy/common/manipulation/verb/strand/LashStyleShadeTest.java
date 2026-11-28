package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import com.vincenthuto.hemomancy.common.manipulation.verb.Sculptings;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3 (Tenebris): the two lash traits a school sets for its own tap. A lash's own shade test decides
 * "in the dark" for the ambush in place of block light, and its chain opener is asked before a tap is counted. Plain
 * lashes keep neither, and the traits carry through every other builder.
 */
class LashStyleShadeTest {
	@Test
	void aPlainLashHasNeitherTrait() {
		assertNull(LashStyle.PLAIN.darkBy());
		assertNull(LashStyle.PLAIN.opensChain());
		assertFalse(LashStyle.PLAIN.opensChainFor(null), "no opener means no tap opens the chain");
	}

	@Test
	void theChainOpenerIsAskedOnceATap() {
		AtomicInteger asked = new AtomicInteger();
		LashStyle style = LashStyle.PLAIN.tapChain(3).opensChain(player -> asked.incrementAndGet() == 1);
		assertTrue(style.opensChainFor(null), "the first ask opens");
		assertFalse(style.opensChainFor(null), "the opening was spent");
		assertEquals(2, asked.get());
	}

	@Test
	void theTraitsCarryThroughEveryBuilder() {
		LashStyle.ShadeTest shade = (level, pos) -> true;
		LashStyle style = LashStyle.PLAIN.darkBy(shade).opensChain(player -> true)
				.rope(0.8D, 2.2D, 0.85D, 0.15D).tails(3, 0.4F).pierce(0.6D).ambush(1.75F).tapChain(3).hidden();
		assertEquals(shade, style.darkBy());
		assertTrue(style.opensChainFor(null));
		assertEquals(3, style.tails());
		assertEquals(1.75F, style.ambush(), 1.0E-6F);
	}

	@Test
	void onlyGloamsLashReadsShadeAndOpensFromTheSlip() {
		LashStyle gloam = ((StrandSculpting) Sculptings.gloamLacerationLash()).spec().lash().style();
		assertNotNull(gloam.darkBy(), "Gloam's ambush reads Tenebris's shade");
		assertNotNull(gloam.opensChain(), "Gloam's chain opens from a slip");
		LashStyle whip = ((StrandSculpting) Sculptings.bloodLash()).spec().lash().style();
		assertNull(whip.darkBy());
		assertNull(whip.opensChain());
	}
}
