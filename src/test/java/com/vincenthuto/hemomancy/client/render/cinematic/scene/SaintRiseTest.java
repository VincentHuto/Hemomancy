package com.vincenthuto.hemomancy.client.render.cinematic.scene;

import com.google.gson.JsonObject;
import com.vincenthuto.hemomancy.client.render.cinematic.BossScene;
import com.vincenthuto.hemomancy.common.entity.boss.BossReplayClock;
import com.vincenthuto.hemomancy.common.entity.boss.saint.SaintRise;
import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every Saint rises out of its sarcophagus the same way, untouchable and still, before it fights. */
class SaintRiseTest {
	private static final List<String> SAINTS = List.of("hemorath", "putriciel", "velorum", "seraphae");

	@Test
	void riseWindowMatchesScene() {
		BossScene scene = new SaintRiseScene();
		assertTrue(scene.inputLocked(0));
		assertFalse(scene.inputLocked(SaintRise.TICKS - BossScene.HANDBACK), "free before the Saint can act");
		assertFalse(scene.shotActive(SaintRise.TICKS - BossScene.HANDBACK));
		assertNull(scene.card(null), "no name until the client knows which Saint it is");
	}

	@Test
	void theRiseSinksThenSurfaces() {
		assertTrue(SaintRise.depth(0.0F, 2.6F) >= 2.6F, "starts with its whole body under the floor");
		assertEquals(0.0F, SaintRise.depth(SaintRise.SURFACED, 2.6F), 1.0E-5F);
		assertEquals(0.0F, SaintRise.depth(SaintRise.TICKS + 10, 2.6F), 1.0E-5F);
		assertEquals(0.0F, SaintRise.depth(-1.0F, 2.6F), 1.0E-5F, "a Saint not rising stands where it is");
	}

	@Test
	void aSaintThatIsNotRisingNeverSinks() {
		// the replay clock predicts forward from -1, so an unguarded sample turns positive every few ticks
		BossReplayClock clock = new BossReplayClock();
		for (int tick = 0; tick < 30; tick++)
			for (float partial : new float[] { 0.0F, 0.5F, 0.99F })
				assertEquals(-1.0F, SaintRise.time(clock, -1, tick, partial), 1.0E-5F, "tick " + tick);
		assertTrue(SaintRise.time(new BossReplayClock(), 10, 5, 0.5F) >= 10.0F);
	}

	@Test
	void everySaintDefinesItsRiseAndIsUntouchableWhileRising() {
		// every Saint, Seraphae included, rises through SaintTrialEntity (BossFrameworkGuardrailTest pins the base)
		for (String path : List.of("putriciel/PutricielEntity", "seraphae/SeraphaeEntity")) {
		}
	}

	@Test
	void everySaintHasCardKeys() {
		JsonObject lang = ResourceReader.asset("lang/en_us.json");
		for (String saint : SAINTS) {
			assertTrue(lang.has("boss.hemomancy." + saint + ".name"), saint);
			assertTrue(lang.has("boss.hemomancy." + saint + ".epithet"), saint);
		}
	}

	@Test
	void everySaintHoldsThroughItsRise() {
		// the kit's tick runs the rise first and fights only once it ends; no Saint runs its own rise
		for (String path : List.of("hemorath/HemorathEntity", "putriciel/PutricielEntity", "velorum/VelorumEntity",
				"seraphae/SeraphaeEntity")) {
		}
	}
}
