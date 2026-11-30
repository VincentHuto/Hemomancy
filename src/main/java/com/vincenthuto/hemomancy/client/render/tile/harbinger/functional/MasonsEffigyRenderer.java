package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.MasonsEffigyBlock;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.MasonsEffigyBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/**
 * Draws the Mason's Effigy's moving parts over its baked body: the iron halo turning behind the head and the four bone
 * tablets swaying on their links, then the prepared motif floating above the crown. Parts come from
 * tools/model_export/masons_effigy.py (the owner's art, docs/art/stations/masons_effigy), each written about its group
 * origin; the pivots below are those origins in block pixels of the north-facing block ({@code --pivots} prints them).
 */
public class MasonsEffigyRenderer implements BlockEntityRenderer<MasonsEffigyBlockEntity> {
	public static final String[] PART_MODELS = {"halo", "tablet_1", "tablet_2", "tablet_3", "tablet_4"};

	/** "Rotating iron halo" origin: the ring's centre behind the head, turned about +z. */
	private static final float[] HALO_PIVOT = {8F, 20.25616F, 14F};
	/** Radians a tick; the ring reaches about 10 px from its pivot and stays behind the cranium (art z 4.3 vs 5.33). */
	private static final float HALO_SPIN = 0.045F;
	/** "Hanging tablet 1" to "4" origins, at the top of each link. */
	private static final float[][] TABLET_PIVOTS = {{14.35F, 5F, 8F}, {12.175F, 6.1F, 1.409F}, {3.95F, 6F, 1.534F},
			{1.525F, 6.1F, 8F}};
	/**
	 * Each tablet's turn about y in the art (-90, -30, 30, 90 degrees). A tablet sways about its own face normal, so it
	 * swings along the pedestal's side rather than into it, and tilts only a hair toward the stone.
	 */
	private static final float[] TABLET_YAW = {-90F, -30F, 30F, 90F};
	private static final float SWAY_SPEED = 0.12F, SWAY = 0.08F, TILT = 0.02F;
	/**
	 * The motif floats over the "Bone-stone mask and crown" (crown top 22.6 px): the 0.55-size item spans 23.6 to 32.4 px
	 * and spins within 4.4 px of the block's centre, in front of the halo's face (13.33 px).
	 */
	private static final float MOTIF_Y = 28F / 16F;

	private final ItemRenderer itemRenderer;

	public MasonsEffigyRenderer(BlockEntityRendererProvider.Context context) {
		this.itemRenderer = context.getItemRenderer();
	}

	public static ModelResourceLocation part(String name) {
		return ModelResourceLocation.standalone(Hemomancy.rloc("block/mason_effigy_" + name));
	}

	@Override
	public void render(MasonsEffigyBlockEntity te, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
			int combinedLight, int combinedOverlay) {
		Minecraft mc = Minecraft.getInstance();
		float time = te.getLevel() != null ? AnimationTime.gameTime(te.getLevel(), partialTicks) : 0F;

		poseStack.pushPose();
		// The same turn the blockstate gives the baked body: north unturned, east 90 degrees clockwise from above.
		poseStack.translate(0.5D, 0.0D, 0.5D);
		poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - te.getBlockState().getValue(MasonsEffigyBlock.FACING).toYRot()));
		poseStack.translate(-0.5D, 0.0D, -0.5D);

		poseStack.pushPose();
		pivot(poseStack, HALO_PIVOT);
		poseStack.mulPose(Axis.ZP.rotation(time * HALO_SPIN));
		renderPart(mc, "halo", poseStack, buffer, combinedLight, combinedOverlay);
		poseStack.popPose();

		for (int i = 0; i < TABLET_PIVOTS.length; i++) {
			float yaw = TABLET_YAW[i] * Mth.DEG_TO_RAD;
			float phase = i * 1.2F;
			poseStack.pushPose();
			pivot(poseStack, TABLET_PIVOTS[i]);
			// Face normal (sin yaw, 0, cos yaw) and the face's horizontal (cos yaw, 0, -sin yaw).
			poseStack.mulPose(new Quaternionf().rotationAxis(Mth.sin(time * SWAY_SPEED + phase) * SWAY,
					Mth.sin(yaw), 0.0F, Mth.cos(yaw)));
			poseStack.mulPose(new Quaternionf().rotationAxis(Mth.sin(time * SWAY_SPEED + phase + 0.5F) * TILT,
					Mth.cos(yaw), 0.0F, -Mth.sin(yaw)));
			renderPart(mc, "tablet_" + (i + 1), poseStack, buffer, combinedLight, combinedOverlay);
			poseStack.popPose();
		}
		poseStack.popPose();

		ItemStack displayed = te.getPendingMotifDisplayStack();
		if (displayed.isEmpty()) {
			return;
		}

		float bob = Mth.sin(time * 0.08F) * 0.035F;
		float spin = (time * 2.0F) % 360.0F;

		poseStack.pushPose();
		poseStack.translate(0.5F, MOTIF_Y + bob, 0.5F);
		poseStack.mulPose(Axis.YP.rotationDegrees(spin));
		poseStack.mulPose(Axis.XP.rotationDegrees(12.0F));
		poseStack.scale(0.55F, 0.55F, 0.55F);
		this.itemRenderer.renderStatic(null, displayed, ItemDisplayContext.FIXED, false,
				poseStack, buffer, te.getLevel(), combinedLight, combinedOverlay, 0);
		poseStack.popPose();
	}

	private static void pivot(PoseStack poseStack, float[] pixels) {
		poseStack.translate(pixels[0] / 16.0F, pixels[1] / 16.0F, pixels[2] / 16.0F);
	}

	private static void renderPart(Minecraft mc, String name, PoseStack pose, MultiBufferSource buffers, int light,
			int overlay) {
		var model = mc.getModelManager().getModel(part(name));
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
				buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS)), null, model, 1.0F, 1.0F, 1.0F,
				light, overlay);
	}

	@Override
	public AABB getRenderBoundingBox(MasonsEffigyBlockEntity te) {
		// The halo rises to 30.6 px and the motif floats above it.
		return new AABB(te.getBlockPos()).expandTowards(0.0D, 1.25D, 0.0D);
	}
}
