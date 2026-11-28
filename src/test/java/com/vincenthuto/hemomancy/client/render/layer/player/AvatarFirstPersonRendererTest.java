package com.vincenthuto.hemomancy.client.render.layer.player;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvatarFirstPersonRendererTest {
	@Test
	void rendersOnlyAnActiveAvatarInFirstPerson() {
		assertTrue(AvatarFirstPersonRenderer.shouldRender(true, "summon_avatar"));
		assertTrue(AvatarFirstPersonRenderer.shouldRender(true, "summon_avatar_complete"));
		assertFalse(AvatarFirstPersonRenderer.shouldRender(false, "summon_avatar_complete"));
		assertFalse(AvatarFirstPersonRenderer.shouldRender(true, ""));
		assertFalse(AvatarFirstPersonRenderer.shouldRender(true, "blood_shot"));
	}

	@Test
	void completeAvatarRendersItsHelmet() {
		assertFalse(AvatarFirstPersonRenderer.shouldRenderHelmet(3));
		assertTrue(AvatarFirstPersonRenderer.shouldRenderHelmet(4));
	}

	@Test
	void manifestedArmsRenderHeldItems() {
		assertFalse(AvatarFirstPersonRenderer.shouldRenderHeldItems(0));
		assertTrue(AvatarFirstPersonRenderer.shouldRenderHeldItems(1));
		assertTrue(AvatarFirstPersonRenderer.shouldRenderHeldItems(4));
	}

	@Test
	void manifestationTintStaysReadableNearTheCamera() {
		int exterior = BloodAvatarLayer.BLOOD_TRANSITION_COLOR;
		int firstPerson = BloodAvatarLayer.FIRST_PERSON_BLOOD_TRANSITION_COLOR;

		assertTrue((exterior >>> 24) <= 0x80);
		assertTrue((firstPerson >>> 24) <= 0x40);
		assertTrue(((firstPerson >>> 16) & 0xFF) < 0xB0);
	}

}
