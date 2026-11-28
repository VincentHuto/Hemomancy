package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3: the three lash traits the school designs ask for ({@code searsLength}, {@code darkBy},
 * {@code opensChain}) are neutral on a plain lash, set one at a time, and carried through every other builder, so a
 * school that sets one never loses it to the next trait it sets. The behaviour that reads them is each school's own.
 */
class LashStyleTraitsTest {
	private static final LashStyle.ShadeTest ALWAYS_DARK = (level, pos) -> true;
	private static final Predicate<net.minecraft.world.entity.player.Player> ALWAYS_OPENS = player -> true;

	@Test
	void aPlainLashSearsNothingAndAsksNoShadeOrOpening() {
		LashStyle plain = LashStyle.PLAIN;
		assertEquals(0.0F, plain.searsLength());
		assertFalse(plain.sears(), "a plain tap stops at the first body");
		assertNull(plain.darkBy());
		assertNull(plain.opensChain());
		assertFalse(plain.opensChainFor(null), "no opening is asked when none is set");
	}

	@Test
	void eachTraitIsSetOnItsOwn() {
		LashStyle searing = LashStyle.PLAIN.searsLength(0.5F);
		assertTrue(searing.sears());
		assertEquals(3.5F, searing.searedDamage(7.0F), 1.0E-6F);
		assertNull(searing.darkBy());
		assertNull(searing.opensChain());

		LashStyle shaded = LashStyle.PLAIN.darkBy(ALWAYS_DARK);
		assertSame(ALWAYS_DARK, shaded.darkBy());
		assertTrue(shaded.inTheDark(null, BlockPos.ZERO), "a set shade test decides, whatever the light");
		assertFalse(shaded.sears());

		LashStyle opening = LashStyle.PLAIN.opensChain(ALWAYS_OPENS);
		assertTrue(opening.opensChainFor(null));
		assertNull(opening.darkBy());
	}

	@Test
	void theShareOnTheLineIsHeldBetweenNothingAndTheWholeBlow() {
		assertEquals(1.0F, LashStyle.PLAIN.searsLength(3.0F).searsLength());
		assertEquals(0.0F, LashStyle.PLAIN.searsLength(-1.0F).searsLength());
		assertFalse(LashStyle.PLAIN.searsLength(-1.0F).sears());
	}

	@Test
	void everyOtherBuilderKeepsTheThreeTraits() {
		LashStyle set = LashStyle.PLAIN.searsLength(0.5F).darkBy(ALWAYS_DARK).opensChain(ALWAYS_OPENS);
		LashStyle[] built = {
				set.rope(1.25D, 1.0D, 1.0D, 1.0D), set.tails(3, 0.85F), set.root(40), set.burst(1.0D, 80), set.pierce(0.6D),
				set.sweepReturn(0.5D), set.heat(0.1F, 3, 20), set.ambush(1.75F), set.tapChain(3), set.hidden()};
		for (LashStyle style : built) {
			assertEquals(0.5F, style.searsLength());
			assertSame(ALWAYS_DARK, style.darkBy());
			assertSame(ALWAYS_OPENS, style.opensChain());
		}
	}
}
