package com.vincenthuto.hemomancy.client.player;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaffHoldPoseTest {
	private static final Matrix4f DRAWN = new Matrix4f().translate(0.28F, -0.34F, -0.56F).rotateX(-0.24F).rotateY(0.62F)
			.scale(1.0F, 1.0F, 1.2F);
	private static final Matrix4f PLAIN = new Matrix4f().translate(0.56F, -0.52F, -0.72F);

	@Test
	void aMoveAtNoWeightIsHeldAsTheStaffIsDrawnAndAtFullWeightInThePlainHold() {
		assertTrue(StaffHoldPose.blend(DRAWN, PLAIN, 0.0F).equals(DRAWN, 1.0E-6F));
		assertTrue(StaffHoldPose.blend(DRAWN, PLAIN, 1.0F).equals(PLAIN, 1.0E-6F));
		assertTrue(StaffHoldPose.blend(DRAWN, PLAIN, -3.0F).equals(DRAWN, 1.0E-6F));
		assertTrue(StaffHoldPose.blend(DRAWN, PLAIN, 7.0F).equals(PLAIN, 1.0E-6F));
	}

	@Test
	void theGripTravelsStraightFromTheDrawToThePlainHoldWithNoJump() {
		Vector3f from = DRAWN.transformPosition(new Vector3f()), to = PLAIN.transformPosition(new Vector3f());
		float whole = from.distance(to);
		Vector3f last = from;
		for (int step = 1; step <= 20; step++) {
			Vector3f at = StaffHoldPose.blend(DRAWN, PLAIN, step / 20.0F).transformPosition(new Vector3f());
			assertEquals(whole / 20.0F, last.distance(at), 1.0E-5F, "step " + step);
			last = at;
		}
	}
}
