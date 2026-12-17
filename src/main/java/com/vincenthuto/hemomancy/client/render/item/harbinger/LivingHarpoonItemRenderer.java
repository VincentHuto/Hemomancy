package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.item.LivingHarpoonModel;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * The Living Harpoon in the hands, in a slot, on the ground and in item frames (2026-12-10). In a slot it lies on the
 * diagonal as the other Living forms do, but larger, its head filling the upper corner and its shaft cut off cleanly at
 * the slot's lower edges ({@link SlotClippingVertexConsumer}), since the whole harpoon in 16 pixels leaves the head a few.
 * It is held as the Living Spear is, at
 * its rear whipping with the free hand on the forward whipping, so the Spear's carry offsets place it. The charm's runes
 * on the shaft are drawn a second time on their own glow sheet, lit; while the holder's head is out on its chain the
 * model's head is left off, so the shaft ends at its socket and shackle.
 */
public class LivingHarpoonItemRenderer extends BlockEntityWithoutLevelRenderer {
	public static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/model_living_harpoon.png");
	private static final RenderType BASE = RenderType.entityCutoutNoCull(TEXTURE);
	private static final RenderType RUNES = RenderType.eyes(Hemomancy.rloc("textures/entity/model_living_harpoon_runes.png"));

	/** The rear whipping's middle in model pixels: where the weapon hand closes. */
	private static final Vector3f REAR_GRIP = new Vector3f(LivingHarpoonModel.AXIS_X, -12F, LivingHarpoonModel.AXIS_Z);
	/** The forward whipping's lower end in model pixels: where the free hand closes. */
	private static final Vector3f OFF_HAND_GRIP = new Vector3f(LivingHarpoonModel.AXIS_X, -36F, LivingHarpoonModel.AXIS_Z);
	/** First-person size: the Spear's, so the shared carry lays it out the same way across the view. */
	private static final float FIRST_PERSON_SCALE = .30F;
	/** The blood rising up the shaft: how far off the axis (just outside the 3-pixel shaft, under the whippings), how wide,
	 * how bright the vein, how many pulses, how long each (model pixels), and the ticks one takes to climb. */
	private static final float VEIN_OFFSET = 1.53F, VEIN_WIDTH = 0.5F, VEIN_DIM = 0.22F, VEIN_PULSE_PX = 3F;
	private static final int VEIN_PULSES = 3;
	private static final float VEIN_PAYING_TICKS = 8F, VEIN_HOLDING_TICKS = 28F;
	/** Model pixels the shaft slides back through the hands while the throw is drawn. */
	private static final float DRAW_BACK_PX = 10F;
	/** In a slot: the size, the model y set on the slot's centre, and how far off the axis toward the edge (model pixels)
	 * the slot's diagonal runs, so the one-sided blade sits across it. */
	private static final float GUI_SCALE = 0.40F, GUI_CENTRE_Y = -66F, GUI_EDGE_SHIFT = 1.5F;

	private final LivingHarpoonModel model;

	public LivingHarpoonItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
		super(dispatcher, models);
		model = new LivingHarpoonModel(models.bakeLayer(LivingHarpoonModel.LAYER));
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers,
			int light, int overlay) {
		if (!(stack.getItem() instanceof LivingHarpoonItem)) return;
		Player holder = holder(stack, context);
		HarpoonHeadEntity head = holder == null ? null : HarpoonHeads.headOf(holder);
		boolean headOut = head != null;
		boolean slot = context == ItemDisplayContext.GUI;
		Matrix4f slotPose = slot ? new Matrix4f(poses.last().pose()) : null;
		poses.pushPose();
		if (slot) {
			frameInSlot(poses);
		} else if (context == ItemDisplayContext.FIXED || context == ItemDisplayContext.GROUND) {
			frame(poses, context);
		} else {
			applyHeldPose(stack, context, poses, holder);
			// The chain pays out of the empty socket: where it is drawn this frame, for HarpoonChainRenderer.
			if (headOut) HarpoonSocket.record(holder, context.firstPerson(), poses.last().pose(), AnimationTime.partialTickWhileFrozen());
		}
		VertexConsumer base = buffers.getBuffer(BASE);
		model.render(poses, slot ? new SlotClippingVertexConsumer(base, slotPose) : base, light, OverlayTexture.NO_OVERLAY, -1,
				headOut);
		VertexConsumer runes = buffers.getBuffer(RUNES);
		model.render(poses, slot ? new SlotClippingVertexConsumer(runes, slotPose) : runes, LightTexture.FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY, -1, true);
		if (headOut) drawBloodRising(poses.last(), runes, head);
		poses.popPose();
	}

	/**
	 * While the head is out the Staff draws the holder's blood up the shaft to feed the chain: a thin lit vein down each
	 * broad face, under the sinew whippings and out between them, with short bright pulses running from the weapon hand
	 * up to the socket, quick while the chain pays out and slow while it holds. Drawn with the runes' own glow.
	 */
	private static void drawBloodRising(PoseStack.Pose pose, VertexConsumer buffer, HarpoonHeadEntity head) {
		double time = head.level() == null ? 0 : AnimationTime.gameTime(head.level(), (double) AnimationTime.partialTick());
		float period = head.state() == HarpoonHeadEntity.State.FLYING ? VEIN_PAYING_TICKS : VEIN_HOLDING_TICKS;
		float from = REAR_GRIP.y, to = LivingHarpoonModel.SOCKET_Y, run = from - to;
		for (float side : new float[]{1F, -1F}) {
			float x = (LivingHarpoonModel.AXIS_X + side * VEIN_OFFSET) / 16F;
			// The vein itself, dim, all the way up.
			veinQuad(pose, buffer, x, side, to, from, VEIN_DIM);
			for (int i = 0; i < VEIN_PULSES; i++) {
				float phase = (float) (((time / period) + (float) i / VEIN_PULSES) % 1.0D);
				float y = from - phase * run;
				float fade = Math.min(1F, Math.min(phase, 1F - phase) * 6F);
				veinQuad(pose, buffer, x, side, Math.max(to, y - VEIN_PULSE_PX), y, fade);
			}
		}
	}

	/** One lit strip on a broad face of the shaft at {@code x} (blocks), from model y {@code top} down to {@code bottom}. */
	private static void veinQuad(PoseStack.Pose pose, VertexConsumer buffer, float x, float side, float top, float bottom,
			float brightness) {
		int c = Math.round(255 * Mth.clamp(brightness, 0F, 1F));
		if (c <= 0) return;
		float z0 = (LivingHarpoonModel.AXIS_Z - VEIN_WIDTH / 2F) / 16F, z1 = (LivingHarpoonModel.AXIS_Z + VEIN_WIDTH / 2F) / 16F;
		float y0 = top / 16F, y1 = bottom / 16F;
		float u = LivingHarpoonModel.GLOW_U, v = LivingHarpoonModel.GLOW_V;
		float[][] corners = side > 0 ? new float[][]{{z0, y0}, {z0, y1}, {z1, y1}, {z1, y0}}
				: new float[][]{{z1, y0}, {z1, y1}, {z0, y1}, {z0, y0}};
		for (float[] corner : corners) {
			buffer.addVertex(pose, x, corner[1], corner[0]).setColor(c, c, c, 255).setUv(u, v)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, side, 0, 0);
		}
	}

	/** Who holds this very stack in the main hand: the local player first, then anyone else drawn this frame. */
	@Nullable
	private static Player holder(ItemStack stack, ItemDisplayContext context) {
		if (!context.firstPerson() && context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
				&& context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) return null;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && mc.player.getMainHandItem() == stack) return mc.player;
		if (mc.level == null) return null;
		for (Player player : mc.level.players()) {
			if (player.getMainHandItem() == stack) return player;
		}
		return null;
	}

	/**
	 * The slot's frame: the other Living forms' diagonal (head up and to the right, the blade's flat to the viewer), at
	 * nearly twice their size, so the head and the upper shaft fill the slot and the lower shaft and whale butt are cut away.
	 */
	private static void frameInSlot(PoseStack pose) {
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
		pose.scale(GUI_SCALE, GUI_SCALE, GUI_SCALE);
		pose.translate(-LivingHarpoonModel.AXIS_X / 16F, -GUI_CENTRE_Y / 16F,
				-(LivingHarpoonModel.AXIS_Z + LivingHarpoonModel.EDGE_Z * GUI_EDGE_SHIFT) / 16F);
	}

	private static void frame(PoseStack pose, ItemDisplayContext context) {
		float scale = context == ItemDisplayContext.GROUND ? 0.16F : 0.2F;
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.ZP.rotationDegrees(-42.0F));
		pose.mulPose(Axis.XP.rotationDegrees(180.0F));
		// The bearded blade lies flat in the model's z-y; turn it to face the slot.
		pose.mulPose(Axis.YP.rotationDegrees(90.0F));
		pose.scale(scale, scale, scale);
		// Centre the harpoon (tip at TIP_Y, flukes at 13) in the slot before the diagonal turn.
		pose.translate(-LivingHarpoonModel.AXIS_X / 16F, -(LivingHarpoonModel.TIP_Y + 13F) / 2F / 16F,
				-LivingHarpoonModel.AXIS_Z / 16F);
	}

	/** Where the busy off hand closes on the shaft; {@code poses} is the held item's pose and is changed. */
	public static Vector3f offHandGrip(ItemStack stack, ItemDisplayContext context, PoseStack poses) {
		applyHeldPose(stack, context, poses, Minecraft.getInstance().player);
		return poses.last().pose().transformPosition(new Vector3f(OFF_HAND_GRIP.x / 16F, OFF_HAND_GRIP.y / 16F,
				OFF_HAND_GRIP.z / 16F));
	}

	private static void applyHeldPose(ItemStack stack, ItemDisplayContext context, PoseStack poses, @Nullable Player holder) {
		boolean drawing = holder != null && holder.getUseItem() == stack && holder.getUseItemRemainingTicks() > 0
				&& !holder.isCrouching();
		if (context.firstPerson()) {
			// The Spear's first-person frame, held at the rear whipping; drawing the throw slides the shaft back. (The item
			// model keeps no display transforms, so TwoHandedHandEvents' rebuilt pose and this one agree.)
			poses.translate(.5F, .5F, .5F);
			poses.mulPose(Axis.XP.rotationDegrees(180.0F));
			poses.mulPose(Axis.YP.rotationDegrees(90.0F));
			poses.mulPose(Axis.ZP.rotationDegrees(-18.0F));
			poses.scale(FIRST_PERSON_SCALE, FIRST_PERSON_SCALE, FIRST_PERSON_SCALE);
			poses.translate(-REAR_GRIP.x / 16F, (-REAR_GRIP.y + (drawing ? DRAW_BACK_PX : 0)) / 16F, -REAR_GRIP.z / 16F);
			return;
		}
		// Third person: the hand closes on the rear whipping, the point up the arm's line, as the Spear's grip.
		poses.mulPose(Axis.XP.rotationDegrees(180.0F));
		poses.mulPose(Axis.YP.rotationDegrees(180.0F));
		poses.scale(0.65F, 0.65F, 0.65F);
		poses.translate(-0.675F, 0, 0.25F);
		poses.translate(0, 7.0F / 16, 0);
	}
}
