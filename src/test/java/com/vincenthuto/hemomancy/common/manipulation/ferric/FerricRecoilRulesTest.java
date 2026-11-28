package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilRules.Face;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilRules.Kind;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ferric Recoil (blood moveset, stage 3): what a press does, and how hard it pushes. */
class FerricRecoilRulesTest {
	@Test
	void aShoveComesBeforeAKickAndAKickBeforeNothing() {
		assertEquals(Kind.SHOVE, FerricRecoilRules.decide(true, Face.WALL, false, true, 1.0D));
		assertEquals(Kind.WALL, FerricRecoilRules.decide(false, Face.WALL, false, false, 0.3D));
		assertEquals(Kind.NONE, FerricRecoilRules.decide(false, Face.NONE, false, true, 1.0D));
	}

	@Test
	void aTouchedFaceIsNeverKicked() {
		assertEquals(Kind.NONE, FerricRecoilRules.decide(false, Face.WALL, true, false, 0.5D));
		assertEquals(Kind.NONE, FerricRecoilRules.decide(false, Face.CEILING, true, true, 0.0D));
	}

	@Test
	void theFloorOnlyBrakesWhileAirborne() {
		assertEquals(Kind.NONE, FerricRecoilRules.decide(false, Face.FLOOR, false, false, 0.0D));
		assertEquals(Kind.FLOOR, FerricRecoilRules.decide(false, Face.FLOOR, false, true, 0.0D));
		Vec3 braked = FerricRecoilRules.brake(new Vec3(0.2D, -1.5D, 0.1D), 1.0D);
		assertEquals(FerricRecoilRules.FLOOR_LIFT, braked.y, 1.0E-9D);
		assertEquals(0.2D, braked.x, 1.0E-9D);
		assertEquals(-FerricRecoilRules.CEILING_DIVE, FerricRecoilRules.dive(Vec3.ZERO, 1.0D).y, 1.0E-9D);
	}

	@Test
	void aWallNeedsSpeedIntoItAndMirrorsIt() {
		Vec3 wall = new Vec3(0.0D, 0.0D, -1.0D);
		assertEquals(Kind.NONE, FerricRecoilRules.decide(false, Face.WALL, false, true,
				FerricRecoilRules.speedInto(new Vec3(0.0D, 0.0D, 0.1D), wall)));
		Vec3 running = new Vec3(0.3D, 0.0D, 0.9D);
		assertEquals(0.9D, FerricRecoilRules.speedInto(running, wall), 1.0E-9D);
		Vec3 banked = FerricRecoilRules.bank(running, wall, 1.0D);
		assertEquals(0.3D, banked.x, 1.0E-9D, "the share along the wall was not kept");
		assertEquals(-0.9D, banked.z, 1.0E-9D, "the speed into the wall was not mirrored out");
		assertEquals(FerricRecoilRules.BANK_LIFT, banked.y, 1.0E-9D);
		assertEquals(-FerricRecoilRules.OUT_MIN, FerricRecoilRules.bank(new Vec3(0.0D, 0.0D, 0.2D), wall, 1.0D).z, 1.0E-9D);
		assertEquals(-FerricRecoilRules.OUT_MAX, FerricRecoilRules.bank(new Vec3(0.0D, 0.0D, 3.0D), wall, 1.0D).z, 1.0E-9D);
	}

	@Test
	void theKickWeakensWithDistanceAndDry() {
		assertEquals(1.0D, FerricRecoilRules.strength(1.0D), 1.0E-9D);
		assertEquals(1.0D, FerricRecoilRules.strength(1.5D), 1.0E-9D);
		assertEquals(0.8D, FerricRecoilRules.strength(2.75D), 1.0E-9D);
		assertEquals(0.6D, FerricRecoilRules.strength(4.0D), 1.0E-9D);
		assertEquals(0.8D, FerricRecoilRules.dry(0.5D), 1.0E-9D);
		assertEquals(1.0D, FerricRecoilRules.dry(1.0D), 1.0E-9D);
	}

	@Test
	void aShovePushesBothApartTheBodyHarderANeedle() {
		Vec3 look = new Vec3(0.0D, 0.0D, 1.0D);
		Vec3 caster = FerricRecoilRules.shoveCaster(look, 1.0D);
		assertEquals(-FerricRecoilRules.SHOVE_BACK, caster.z, 1.0E-9D);
		assertEquals(FerricRecoilRules.SHOVE_LIFT, caster.y, 1.0E-9D);
		assertEquals(0.5D + 0.12D * 2, FerricRecoilRules.shoveBody(look, 2, 0.0D, 1.0D).z, 1.0E-9D);
		assertTrue(FerricRecoilRules.shoveBody(look, 2, 1.0D, 1.0D).horizontalDistance() < 1.0E-9D,
				"a body that resists knockback was shoved");
	}
}
