package com.vincenthuto.hemomancy.client.data;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CardinalRiteImpactClientStateTest {
	@Test
	void impactShakeIsSharpAndClearsAfterEightTicks() {
		CardinalRiteImpactClientState state = new CardinalRiteImpactClientState();
		state.start(8, 17);

		assertTrue(state.isActive());
		assertTrue(Math.abs(state.pitchShake(0.0F)) > 0.1F);
		for (int tick = 0; tick < 8; tick++) state.tick();
		assertFalse(state.isActive());
		assertEquals(0.0F, state.pitchShake(0.5F), 0.0001F);
	}

	@Test
	void aLighterImpulseShakesByItsShare() {
		CardinalRiteImpactClientState full = new CardinalRiteImpactClientState();
		CardinalRiteImpactClientState light = new CardinalRiteImpactClientState();
		full.start(8, 17);
		light.start(8, 17, 0.25F);

		assertEquals(full.pitchShake(0.0F) * 0.25F, light.pitchShake(0.0F), 0.0001F);
		assertEquals(full.rollShake(0.3F) * 0.25F, light.rollShake(0.3F), 0.0001F);
		light.start(8, 17);
		assertEquals(full.pitchShake(0.0F), light.pitchShake(0.0F), 0.0001F, "a plain start is full strength again");
	}

	@Test
	void clearImmediatelyRemovesAnyImpactShake() {
		CardinalRiteImpactClientState state = new CardinalRiteImpactClientState();
		state.start(8, 31);
		state.clear();

		assertFalse(state.isActive());
		assertEquals(0.0F, state.rollShake(0.0F), 0.0001F);
	}
}
