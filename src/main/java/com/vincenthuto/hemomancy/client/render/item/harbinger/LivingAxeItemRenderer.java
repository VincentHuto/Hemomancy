package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingAxeModel;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeItem;
import com.vincenthuto.hutoslib.math.Quaternion;
import com.vincenthuto.hutoslib.math.Vector3;

import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public class LivingAxeItemRenderer extends BlockEntityWithoutLevelRenderer {

	static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/model_living_axe_hand.png");
	/**
	 * Where the busy off hand closes on the unleashed axe, in model pixels: the forward grip's lower end, a hand behind the
	 * head (the axe part sits at (-1.5, 3, 7.5) turned a quarter about y; the forward grip runs from y -30 to -40 along it).
	 * The weapon hand stays on the rear grip by the heel, as the sword-spear is held by its butt (the owner's note of
	 * 2026-11-30: the same layout for both).
	 */
	private static final Vector3f OFF_HAND_GRIP = new Vector3f(-1.5F, 3F - 30F, 7.5F);
	/** Model pixels the weapon hand moves up the haft when unleashed; none, it holds the rear grip by the heel. */
	private static final float FORWARD_GRIP_PX = 0F;
	/** The unleashed axe's first-person scale, the sword-spear's size in the same carry. */
	private static final float UNLEASHED_FIRST_PERSON_SCALE = .42F;
	/** The tame axe's first-person scale, the greatsword's size in the same frame. */
	private static final float TAME_FIRST_PERSON_SCALE = .36F;
	/** Blocks the tame axe sits lower in first person than the greatsword's frame, so its head clears the view less high. */
	private static final float TAME_FIRST_PERSON_DROP = .22F;
	/**
	 * Degrees the head turns about the haft in the unleashed first-person frame, so the edge faces down and out toward the
	 * ground and the opponent, not back at the player (the owner's note of 2026-11-30).
	 */
	private static final float FIRST_PERSON_EDGE_TURN = 90F;
	/** The rear grip's middle in model pixels, negated: where the weapon hand closes. */
	private static final Vector3f REAR_GRIP = new Vector3f(1.5F, 6F, -7.5F);

	public final LivingAxeModel axeModel;
	/** Draws the haft in (tame) or stretched (unleashed), easing through the change on the level clock. */
	private final com.vincenthuto.hemomancy.client.model.item.LivingAxePose axePose;

	public LivingAxeItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
		super(dispatcher, models);
		axeModel = new LivingAxeModel(models.bakeLayer(LivingAxeModel.living_axe));
		axePose = new com.vincenthuto.hemomancy.client.model.item.LivingAxePose(axeModel);
	}

	public LivingAxeModel getModel() {
		return axeModel;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffers,
			int light, int overlay) {
		if (!(stack.getItem() instanceof LivingAxeItem)) {
			return;
		}
		float extension = extension(stack);
		axePose.apply(extension);
		ms.pushPose();
		if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED
				|| context == ItemDisplayContext.GROUND) {
			frameAxe(ms, context);
		} else {
			held(ms, context, extension);
			carry(ms, extension);
		}
		VertexConsumer baseBuffer = buffers.getBuffer(axeModel.renderType(TEXTURE));
		axeModel.renderToBuffer(ms, baseBuffer, light, OverlayTexture.NO_OVERLAY, -1);
		FormFittingRenderer.render("axe", stack, ms, buffers, light, OverlayTexture.NO_OVERLAY);
		if (!LivingStaffMorphRenderer.isMorphBuffer(buffers)) {
			VertexConsumer glint = buffers.getBuffer(RenderTypeInit.getCrimsonGlint());
			axeModel.renderToBuffer(ms, glint, light, OverlayTexture.NO_OVERLAY, -1);
		}
		ms.popPose();
	}

	private static float extension(ItemStack stack) {
		return com.vincenthuto.hemomancy.client.player.WeaponStateTween.extension(stack, LivingAxeItem.isUnleashed(stack) ? 1 : 0,
				com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingAxeArtRules.UNLEASH_TICKS,
				com.vincenthuto.hemomancy.client.render.AnimationTime.partialTick());
	}

	/**
	 * Unleashed, the weapon hand moves up to the forward grip under the head, so the haft runs down across the body to the
	 * free hand at the heel; tame it is held at the rear grip.
	 */
	private static void carry(PoseStack ms, float extension) {
		ms.translate(0, FORWARD_GRIP_PX * extension / 16F, 0);
	}

	/**
	 * Where the busy off hand closes on the unleashed axe: the rear grip, the weapon hand at the forward grip.
	 * {@code poses} is the held item's pose as the item renderer receives it, and is changed.
	 */
	public static Vector3f offHandGrip(ItemStack stack, ItemDisplayContext context, PoseStack poses) {
		held(poses, context, extension(stack));
		carry(poses, extension(stack));
		return poses.last().pose().transformPosition(new Vector3f(OFF_HAND_GRIP.x / 16, OFF_HAND_GRIP.y / 16,
				OFF_HAND_GRIP.z / 16));
	}

	/**
	 * The axe in a hand, first or third person. Unleashed (two-handed) in first person it takes the sword-spear's own frame,
	 * so the shared carry places it the same way (the owner's note of 2026-11-30); in third person the carry's arms alone
	 * lay it out, the edge toward the ground.
	 */
	private static void held(PoseStack ms, ItemDisplayContext context, float extension) {
		boolean firstPerson = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
				|| context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
		if (firstPerson) {
			// The Steeple's own first-person frame, held at the rear grip: tame it leans up and left from the hand as the
			// greatsword does, unleashed the shared carry places it as the sword-spear (the owner's notes of 2026-11-30).
			float scale = Mth.lerp(extension, TAME_FIRST_PERSON_SCALE, UNLEASHED_FIRST_PERSON_SCALE);
			ms.translate(.5F, .5F - TAME_FIRST_PERSON_DROP * (1 - extension), .5F);
			ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
			ms.mulPose(new Quaternion(Vector3.YP, 90, true).toMoj());
			ms.mulPose(new Quaternion(Vector3.ZP, -18, true).toMoj());
			ms.scale(scale, scale, scale);
			ms.mulPose(new Quaternion(Vector3.YP, FIRST_PERSON_EDGE_TURN, true).toMoj());
			ms.translate(REAR_GRIP.x / 16F, REAR_GRIP.y / 16F, REAR_GRIP.z / 16F);
			return;
		}
		ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
		ms.mulPose(new Quaternion(Vector3.YP, 180, true).toMoj());
		ms.scale(0.65f, 0.65f, 0.65f);
		ms.translate(-0.6, 0.25, 0.25);
	}

	/** Lays the long axe across the slot corner to corner, head up and to the right, its blade turned to face out. */
	private static void frameAxe(PoseStack pose, ItemDisplayContext context) {
		float scale = context == ItemDisplayContext.GROUND ? 0.2F : 0.3F;
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		pose.mulPose(Axis.YP.rotationDegrees(90.0F));
		pose.scale(scale, scale, scale);
		// Centre the 64-pixel axe (heel at y 3, crown at y -61) a little toward its blade, which points along -z.
		pose.translate(1.5F / 16, 29.0F / 16, -5.5F / 16);
	}
}
