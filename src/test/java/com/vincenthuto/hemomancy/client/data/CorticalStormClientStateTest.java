package com.vincenthuto.hemomancy.client.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormRules;

/**
 * The Cortical Storm's client state (design 2026-12-08): what it holds, how its presence eases when the anchor changes,
 * and how its eight flashes are kept.
 */
class CorticalStormClientStateTest {
	@AfterEach
	void reset() {
		CorticalStormClientState.clear();
	}

	@Test
	void clears() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		for (int i = 0; i < 30; i++) {
			CorticalStormClientState.tick(0.0D, 0.0D);
		}
		CorticalStormClientState.addFlash(10.0D, 210.0D, 10.0D, 1.0F);
		assertTrue(CorticalStormClientState.active());
		CorticalStormClientState.clear();
		assertFalse(CorticalStormClientState.active());
		CorticalStormClientState.Uniforms uniforms = CorticalStormClientState.uniforms(0.0D, 100.0D, 0.0D, 1000L, 0.5F);
		assertEquals(0.0F, uniforms.presence());
		for (int i = 0; i < CorticalStormRules.MAX_FLASHES; i++) {
			assertEquals(0.0F, uniforms.flashes()[i * 4 + 3], "flash " + i + " outlived the clear");
		}
	}

	@Test
	void anchor_change_eases() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		float last = 0.0F;
		for (int i = 0; i < 40; i++) {
			CorticalStormClientState.tick(0.0D, 0.0D);
			float now = presence(0.0D, 0.0D);
			assertTrue(Math.abs(now - last) <= 0.1F + 1.0E-6F, "presence jumped " + last + " to " + now);
			last = now;
		}
		assertEquals(1.0F, last, 1.0E-6F);

		// The camera stands by the new Mind; the old storm still draws, fading, until it is gone.
		CorticalStormClientState.setAnchor(true, 5000, 0);
		boolean sawOld = false;
		boolean sawNew = false;
		boolean reachedZero = false;
		for (int i = 0; i < 80; i++) {
			CorticalStormClientState.tick(5000.0D, 0.0D);
			float now = presence(5000.0D, 0.0D);
			assertTrue(Math.abs(now - last) <= 0.1F + 1.0E-6F, "presence jumped " + last + " to " + now);
			CorticalStormClientState.Uniforms uniforms = CorticalStormClientState.uniforms(5000.0D, 100.0D, 0.0D, 0L, 0.0F);
			if (!reachedZero) {
				if (now > 0.0F) {
					assertEquals(5000.0F, uniforms.camX(), 1.0E-3F, "the old anchor stopped drawing while it faded");
					sawOld = true;
				} else {
					reachedZero = true;
				}
			} else if (now > 0.0F) {
				assertEquals(0.0F, uniforms.camX(), 1.0E-3F, "the new anchor was not taken");
				sawNew = true;
			}
			last = now;
		}
		assertTrue(sawOld && reachedZero && sawNew, "old " + sawOld + ", zero " + reachedZero + ", new " + sawNew);
		assertEquals(1.0F, last, 1.0E-6F);
	}

	@Test
	void weakest_flash_is_replaced() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		CorticalStormClientState.tick(0.0D, 0.0D);
		for (int i = 0; i < 9; i++) {
			CorticalStormClientState.addFlash(i, 210.0D, 0.0D, 0.1F * (i + 1));
		}
		CorticalStormClientState.Uniforms uniforms = CorticalStormClientState.uniforms(0.0D, 100.0D, 0.0D, 0L, 0.0F);
		List<Float> kept = new ArrayList<>();
		for (int i = 0; i < CorticalStormRules.MAX_FLASHES; i++) {
			kept.add(uniforms.flashes()[i * 4 + 3]);
		}
		kept.sort(null);
		for (int i = 0; i < CorticalStormRules.MAX_FLASHES; i++) {
			assertEquals(0.1F * (i + 2), kept.get(i), 1.0E-4F, "kept " + kept);
		}
	}

	@Test
	void flashes_expire() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		CorticalStormClientState.tick(0.0D, 0.0D);
		CorticalStormClientState.addFlash(0.0D, 210.0D, 0.0D, 1.0F);
		for (int i = 0; i < CorticalStormRules.FLASH_TICKS - 1; i++) {
			CorticalStormClientState.tick(0.0D, 0.0D);
		}
		assertTrue(CorticalStormClientState.flashCount() == 1, "the flash ended early");
		CorticalStormClientState.tick(0.0D, 0.0D);
		assertEquals(0, CorticalStormClientState.flashCount());
		assertEquals(0.0F, CorticalStormClientState.uniforms(0.0D, 100.0D, 0.0D, 0L, 0.0F).flashes()[3]);
	}

	@Test
	void far_camera_has_no_presence() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		for (int i = 0; i < 30; i++) {
			CorticalStormClientState.tick(1300.0D, 0.0D);
		}
		assertFalse(CorticalStormClientState.active());
	}

	@Test
	void no_anchor_fades_out() {
		CorticalStormClientState.setAnchor(true, 0, 0);
		for (int i = 0; i < 30; i++) {
			CorticalStormClientState.tick(0.0D, 0.0D);
		}
		CorticalStormClientState.setAnchor(false, 0, 0);
		for (int i = 0; i < 30; i++) {
			CorticalStormClientState.tick(0.0D, 0.0D);
		}
		assertFalse(CorticalStormClientState.active());
	}

	private static float presence(double camX, double camZ) {
		return CorticalStormClientState.uniforms(camX, 100.0D, camZ, 0L, 1.0F).presence();
	}
}
