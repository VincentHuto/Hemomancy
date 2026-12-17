package com.vincenthuto.hemomancy.client.model.entity.boss.endgame;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperEveningStarPresentationRules;
import net.minecraft.client.animation.KeyframeAnimations;
import org.joml.Vector3f;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

final class VesperModelAssetContractTest {
	private static final Path TEXTURE_ROOT = Path.of(
			"src/main/resources/assets/hemomancy/textures/entity/boss/endgame");

	@Test
	void crownedRefusalSplitsTheBlockbenchRiderFromTheGeneratedSixLeggedMount() {
		ModelPart whole = VesperRiderMesh.createRoot().getChild("whole");
		ModelPart rider = whole.getChild("vesper");
		assertThrows(java.util.NoSuchElementException.class, () -> whole.getChild("lowerBody"),
				"the rider model must no longer carry the old mount");
		assertNotNull(rider.getChild("head2").getChild("crown"));
		assertNotNull(rider.getChild("leftArm").getChild("lShoulder").getChild("lElbow"));

		ModelPart body = VesperMountModel.createBodyLayer().bakeRoot().getChild("root").getChild("body");
		ModelPart thorax = body.getChild("thorax");
		assertNotNull(thorax.getChild("seat"));
		assertNotNull(thorax.getChild("neck").getChild("head").getChild("mandible_r"));
		assertNotNull(thorax.getChild("neck").getChild("burrow_neck_grip"));
		assertNotNull(thorax.getChild("neck").getChild("wound_neck"));
		assertNotNull(thorax.getChild("claw_arm_l").getChild("claw_fore_l").getChild("pincer_l")
				.getChild("pincer_finger_l"));
		for (int pair = 0; pair < 3; pair++) {
			for (String side : new String[] { "r", "l" }) {
				assertNotNull(thorax.getChild("leg" + pair + "_coxa_" + side).getChild("leg" + pair + "_femur_" + side)
						.getChild("leg" + pair + "_tibia_" + side).getChild("leg" + pair + "_tarsus_" + side));
			}
		}
		for (String wing : new String[] { "wing_fore_r", "wing_fore_l", "wing_hind_r", "wing_hind_l" }) {
			assertNotNull(thorax.getChild(wing).getChild(wing.replace("_r", "_membrane_r").replace("_l", "_membrane_l")));
		}
		ModelPart abdomen = body.getChild("abdomen");
		assertNotNull(abdomen.getChild("wound_carapace"));
		assertNotNull(abdomen.getChild("wound_tail"));
		assertNotNull(abdomen.getChild("scute_front"));
		assertNotNull(abdomen.getChild("scute_mid"));
		assertNotNull(abdomen.getChild("scute_rear"));
		assertNotNull(abdomen.getChild("tail0").getChild("tail1").getChild("tail2").getChild("tail3")
				.getChild("tail4").getChild("tail5").getChild("stinger").getChild("stinger_tip"));
	}

	@Test
	void eveningStarUsesTheAuthoredClothAndWeaponAttachmentHierarchy() {
		ModelPart whole = VesperEveningStarMesh.createRoot().getChild("whole");

		// The head and arms ride the torso, so a lean or a twist carries the shoulders and neck with it.
		ModelPart body = whole.getChild("body");
		assertNotNull(body.getChild("head").getChild("crown"));
		assertNotNull(body.getChild("head").getChild("hood"));
		assertNotNull(body.getChild("head").getChild("face"));
		assertNotNull(body.getChild("ClothBack").getChild("ClothBack1").getChild("ClothBack2"));
		assertNotNull(body.getChild("leftArm").getChild("rShoulder2").getChild("rElbow2"));
		// A real elbow: the sleeve splits into an upper arm and a forearm that carries the hand.
		assertNotNull(body.getChild("rightArm").getChild("rShoulder").getChild("rElbow").getChild("rightGrip"));
		assertNotNull(body.getChild("leftArm").getChild("rShoulder2").getChild("rElbow2").getChild("leftGrip"));
		// Boots hinge at the ankle; the shin plates belong to the shin.
		assertNotNull(whole.getChild("leftLeg").getChild("leftLeg2").getChild("leftBoot"));
		assertNotNull(whole.getChild("rightLeg").getChild("rightLeg2").getChild("rightBoot"));
	}

	@Test
	void vesperHeadsRotateAtTheCollar() {
		ModelPart crownedWhole = VesperRiderMesh.createRoot().getChild("whole");
		ModelPart crownedHead = crownedWhole.getChild("vesper").getChild("head2");
		assertPartPosition(crownedHead, 0.0F, -11.8297F, -0.2018F);
		assertPartPosition(crownedHead.getChild("hood"), 0.0F, 0.0F, 0.0F);

		ModelPart eveningWhole = VesperEveningStarMesh.createRoot().getChild("whole");
		ModelPart eveningHead = eveningWhole.getChild("body").getChild("head");
		assertPartPosition(eveningHead, 0.0F, -15.5F, 0.0F);
		assertPartPosition(eveningHead.getChild("hood"), 0.0F, 0.0F, 0.0F);
	}

	@Test
	void eveningStarBodyRotatesAroundTheWaist() {
		ModelPart whole = VesperEveningStarMesh.createRoot().getChild("whole");
		ModelPart body = whole.getChild("body");

		assertPartPosition(body, 0.0F, -26.0F, 0.0F);
		assertPartPosition(body.getChild("ClothBack"), 0.0F, -17.0F, 4.0F);
		assertPartPosition(body.getChild("SideclothL1"), -4.0F, 1.0F, -1.25F);
		assertPartPosition(body.getChild("SideclothL5"), 4.0F, 1.0F, -1.25F);
		assertPartPosition(body.getChild("belt"), 0.0F, 0.0F, 0.0F);
		assertPartPosition(body.getChild("rightArm"), -7.0F, -14.75F, 0.0F);
		assertPartPosition(body.getChild("leftArm"), 7.0F, -14.75F, 0.0F);
	}

	@Test
	void crownedRiderWeaponAttachmentFollowsTheRightHandHierarchy() {
		var model = new VesperTheCrownedRefusalModel();
		PoseStack actual = new PoseStack();
		model.translateToRiderWeapon(actual);

		PoseStack expected = new PoseStack();
		ModelPart whole = model.root().getChild("whole");
		ModelPart rider = whole.getChild("vesper");
		ModelPart rightArm = rider.getChild("rightArm");
		ModelPart shoulder = rightArm.getChild("rShoulder");
		ModelPart elbow = shoulder.getChild("rElbow");
		whole.translateAndRotate(expected);
		rider.translateAndRotate(expected);
		rightArm.translateAndRotate(expected);
		shoulder.translateAndRotate(expected);
		elbow.translateAndRotate(expected);
		elbow.getChild("rightGrip").translateAndRotate(expected);

		assertMatrixEquals(expected.last().pose(), actual.last().pose());
	}

	@Test
	void runtimeTexturesMatchTheNewUvCanvases() throws Exception {
		var art = Path.of("docs/art/vesper_npc");
		assertArrayEquals(Files.readAllBytes(art.resolve("vesper_npc.png")),
				Files.readAllBytes(TEXTURE_ROOT.resolve("vesper_rider.png")));
		var phaseTwo = assertTextureSize("vesper_evening_star_redesign.png", 512, 256);
		var unhooded = ImageIO.read(art.resolve("vesper_evening_star_unhooded.png").toFile());
		var hooded = ImageIO.read(art.resolve("vesper_npc.png").toFile());
		for (int y = 0; y < 256; y++) {
			for (int x = 0; x < 256; x++) {
				assertEquals(unhooded.getRGB(x, y), phaseTwo.getRGB(x, y));
				assertEquals(hooded.getRGB(x, y), phaseTwo.getRGB(x + 256, y));
			}
		}
	}

	@Test
	void eveningStarLowHealthMaskOnlyContainsTheNewRedAccents() throws Exception {
		BufferedImage lines = assertTextureSize("vesper_evening_star_redesign_lines.png", 512, 256);
		long visiblePixels = 0L;
		for (int y = 0; y < lines.getHeight(); y++) {
			for (int x = 0; x < lines.getWidth(); x++) {
				int argb = lines.getRGB(x, y);
				if ((argb >>> 24) == 0) continue;
				visiblePixels++;
				int red = (argb >>> 16) & 0xFF;
				int green = (argb >>> 8) & 0xFF;
				int blue = argb & 0xFF;
				assertTrue(red > green * 1.6F && red > blue * 1.6F,
						"Emissive mask contains a non-red texel at " + x + "," + y);
			}
		}
		assertTrue(visiblePixels >= 500 && visiblePixels <= 4_096,
				"Emissive mask should isolate the authored red accents, not the entire skin");
	}

	@Test
	void crownAnimationBindsToTheRevealedMeshAndWaitsForTheHood() {
		var model = new VesperTheEveningStarModel();
		var animation = VesperBurningCrownAnimation.LOOP;
		assertTrue(animation.looping());
		assertEquals(2.5F, animation.lengthInSeconds());
		animation.boneAnimations().keySet().forEach(name ->
				assertTrue(model.getAnyDescendantWithName(name).isPresent(), name));
		var crown = model.getAnyDescendantWithName("burning_crown").orElseThrow();
		assertFalse(crown.visible, "the body pass must omit the translucent effects");
		var flame = model.getAnyDescendantWithName("left_brow_flame").orElseThrow();
		KeyframeAnimations.animate(model, animation, 625, 1.0F, new Vector3f());
		assertNotEquals(1.0F, flame.yScale);
		assertFalse(VesperEveningStarPresentationRules.shouldRenderBurningCrown(false, -1, false));
		assertFalse(VesperEveningStarPresentationRules.shouldRenderBurningCrown(true, 29, false));
		assertTrue(VesperEveningStarPresentationRules.shouldRenderBurningCrown(true, 30, false));
		assertFalse(VesperEveningStarPresentationRules.shouldRenderBurningCrown(true, 30, true));
	}

	private static BufferedImage assertTextureSize(String name, int width, int height) throws Exception {
		BufferedImage image = ImageIO.read(TEXTURE_ROOT.resolve(name).toFile());
		assertNotNull(image, name + " must be a readable PNG");
		assertEquals(width, image.getWidth(), name + " width");
		assertEquals(height, image.getHeight(), name + " height");
		return image;
	}

	private static void assertPartPosition(ModelPart part, float x, float y, float z) {
		assertEquals(x, part.x, 0.0001F, "x pivot");
		assertEquals(y, part.y, 0.0001F, "y pivot");
		assertEquals(z, part.z, 0.0001F, "z pivot");
	}

	private static void assertMatrixEquals(Matrix4f expected, Matrix4f actual) {
		for (int column = 0; column < 4; column++) {
			for (int row = 0; row < 4; row++) {
				assertEquals(expected.get(column, row), actual.get(column, row), 0.0001F,
						"pose matrix [" + column + "," + row + "]");
			}
		}
	}
}
