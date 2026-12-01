package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingSpearModel;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearItem;
import com.vincenthuto.hutoslib.math.Quaternion;
import com.vincenthuto.hutoslib.math.Vector3;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public class LivingSpearItemRenderer extends BlockEntityWithoutLevelRenderer {

	static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/model_living_spear_hand.png");

	/** The rear grip's middle in model pixels: where the weapon hand closes. */
	private static final Vector3f REAR_GRIP = new Vector3f(-1.5F, -11F, 7.5F);
	/** The forward grip's lower end in model pixels: where the busy off hand closes, a forearm's length up the haft. */
	private static final Vector3f OFF_HAND_GRIP = new Vector3f(-1.5F, -29F, 7.5F);
	/** First-person size: the sword-spear's reach in the same carry, a little longer for the longer weapon. */
	private static final float FIRST_PERSON_SCALE = .30F;
	/** Model pixels the shaft slides back through the hands while the lunge charges. */
	private static final float DRAW_BACK_PX = 8F;

	public final LivingSpearModel spearModel;

	public LivingSpearItemRenderer(BlockEntityRenderDispatcher p_172550_, EntityModelSet p_172551_) {
		super(p_172550_, p_172551_);
		spearModel = new LivingSpearModel(p_172551_.bakeLayer(LivingSpearModel.living_spear));
	}

	public LivingSpearModel getModel() {
		return spearModel;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms,
			MultiBufferSource buffers, int light, int overlay) {

		if (stack.getItem() instanceof LivingSpearItem) {
			Minecraft mc = Minecraft.getInstance();
			LocalPlayer player = mc.player;
			ms.pushPose();
			if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.FIXED
					|| context == ItemDisplayContext.GROUND) {
				frameSpear(ms, context);
			} else {
				applyHeldPose(stack, context, ms, player);
			}

			VertexConsumer baseBuffer = buffers.getBuffer(spearModel.renderType(TEXTURE));
			spearModel.renderToBuffer(ms, baseBuffer, light, OverlayTexture.NO_OVERLAY, -1);
			FormFittingRenderer.render("spear", stack, ms, buffers, light, OverlayTexture.NO_OVERLAY);
			float lux = com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSpearLuxRules
					.chargeFraction(LivingSpearItem.getLuxCharge(stack));
			if (lux > 0.0F) {
				int color = Math.round(255 * lux) << 24 | 0xFFFFFF;
				VertexConsumer glow = buffers.getBuffer(RenderTypeInit.getLuxGlint());
				spearModel.renderToBuffer(ms, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
			}

			ms.popPose();
		}
	}

	private static void frameSpear(PoseStack pose, ItemDisplayContext context) {
		float scale = context == ItemDisplayContext.GROUND ? 0.18F : 0.23F;
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		pose.scale(scale, scale, scale);
		// Centre the 82-pixel spear in the item slot before the diagonal turn.
		pose.translate(1.5F / 16, 36.0F / 16, -7.5F / 16);
	}

	/**
	 * Where the busy off hand closes on the spear: the forward grip, ahead of the weapon hand on the rear grip.
	 * {@code poses} is the held item's pose as the item renderer receives it, and is changed.
	 */
	public static Vector3f offHandGrip(ItemStack stack, ItemDisplayContext context, PoseStack poses) {
		applyHeldPose(stack, context, poses, Minecraft.getInstance().player);
		return poses.last().pose().transformPosition(new Vector3f(OFF_HAND_GRIP.x / 16F, OFF_HAND_GRIP.y / 16F,
				OFF_HAND_GRIP.z / 16F));
	}

	private static void applyHeldPose(ItemStack stack, ItemDisplayContext context, PoseStack ms, LocalPlayer player) {
		boolean itemIsInUse = player != null && player.getUseItem() == stack && player.getUseItemRemainingTicks() > 0;
		if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
				|| context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
			// Two-handed (weapon arts, 2026-11-30): the sword-spear's own first-person frame, held at the rear grip, so the
			// shared carry lays it out across the view as it does the People's Steeple. Charging the lunge (or holding the
			// guard) draws the shaft back through the hands.
			// The item model's first-person display lifts it 2 px; taken back off so the frame is the Steeple's exactly.
			ms.translate(.5F, .5F - 2F / 16F, .5F);
			ms.mulPose(Axis.XP.rotationDegrees(180.0F));
			ms.mulPose(Axis.YP.rotationDegrees(90.0F));
			ms.mulPose(Axis.ZP.rotationDegrees(-18.0F));
			ms.scale(FIRST_PERSON_SCALE, FIRST_PERSON_SCALE, FIRST_PERSON_SCALE);
			ms.translate(-REAR_GRIP.x / 16F, (-REAR_GRIP.y + (itemIsInUse ? DRAW_BACK_PX : 0)) / 16F, -REAR_GRIP.z / 16F);
			return;
		}
		ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
		ms.mulPose(new Quaternion(Vector3.YP, 180, true).toMoj());

		InteractionHand activeHand = player == null ? InteractionHand.MAIN_HAND : player.getUsedItemHand();
		ms.scale(0.65f, 0.65f, 0.65f);
		ms.translate(-0.675, 0, 0.25);

		if (itemIsInUse) {
			// The lunge's raised throw (vanilla's spear pose; the two-handed carry yields to it while use is held).
			if (activeHand == InteractionHand.MAIN_HAND) {
				if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
					ms.translate(0, 1, -1);
				}
			} else {
				if (context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
					ms.mulPose(new Quaternion(Vector3.XP, 180, true).toMoj());
					ms.translate(0, -0.55, 0);
				}
			}
		}
		// Match the old rear-hand anchor after baking the longer haft in model space.
		ms.translate(0, 6.0F / 16, 0);
	}
}
