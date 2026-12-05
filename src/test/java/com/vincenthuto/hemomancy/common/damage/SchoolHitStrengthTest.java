package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A paroxysm lifts a school hit's strength above 1 against creatures, never against a player. */
class SchoolHitStrengthTest {
	private static final float EPS = 1.0E-5F;

	@Test
	void surgeReachesCreaturesNotPlayers() {
		assertEquals(1.0F, SchoolHitContext.strengthAgainst(true, 1.3F), EPS);
		assertEquals(1.3F, SchoolHitContext.strengthAgainst(false, 1.3F), EPS);
		assertEquals(0.9F, SchoolHitContext.strengthAgainst(true, 0.9F), EPS, "a dry hit stays soft on anyone");
	}

	@Test
	void strengthIsHeldToItsCeiling() {
		SchoolHitContext hit = new SchoolHitContext(ResourceLocation.fromNamespaceAndPath("hemomancy", "test"),
				EnumBloodTemper.FLAMMEUS, null, null, null, UUID.randomUUID(), SchoolHitContext.Kind.DIRECT,
				SchoolHitContext.Role.APPLY_STATE, 1.0F, 0, 1, 2.0F);
		assertEquals(SchoolHitContext.MAX_STRENGTH, hit.strength(), EPS);
		assertEquals(1.5F, SchoolHitContext.MAX_STRENGTH, EPS);
	}

	@Test
	void aSurgedStrengthSurvivesSaveAndLoad() {
		SchoolHitContext surged = new SchoolHitContext(ResourceLocation.fromNamespaceAndPath("hemomancy", "test"),
				EnumBloodTemper.FLAMMEUS, null, null, null, UUID.randomUUID(), SchoolHitContext.Kind.DIRECT,
				SchoolHitContext.Role.APPLY_STATE, 1.0F, 0, 1, 1.3F);
		assertEquals(1.3F, SchoolHitContext.load(surged.save()).strength(), EPS,
				"a projectile or spawned thing keeps the surge it was cast with");
	}
}
