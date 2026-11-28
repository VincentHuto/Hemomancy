package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.DendriticDistributorBlock;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.DendriticDistributorBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.DendriticSelectorRules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the full-bright ambergris bud and pulse for the synchronized loadout slot. */
public class DendriticDistributorRenderer implements BlockEntityRenderer<DendriticDistributorBlockEntity> {
	public static final String[] PART_MODELS = { "bouton_lit", "impulse" };
	private static final ModelResourceLocation BOUTON_LIT = part("bouton_lit");
	private static final ModelResourceLocation IMPULSE = part("impulse");

	public DendriticDistributorRenderer(BlockEntityRendererProvider.Context context) {
	}

	public static ModelResourceLocation part(String name) {
		return ModelResourceLocation.standalone(Hemomancy.rloc("block/dendritic_distributor_" + name));
	}

	@Override
	public void render(DendriticDistributorBlockEntity te, float partialTicks, PoseStack pose,
			MultiBufferSource buffers, int light, int overlay) {
		long time = te.selectionAnimationTime();
		DendriticBranchPaths.Branch branch = DendriticBranchPaths.forSlot(te.getSelectedSlot());
		pose.pushPose();
		pose.translate(0.5D, 0.0D, 0.5D);
		// Matches the blockstate's y rotation of the north-facing model.
		pose.mulPose(Axis.YP.rotationDegrees(switch (te.getBlockState().getValue(DendriticDistributorBlock.FACING)) {
			case EAST -> -90;
			case SOUTH -> 180;
			case WEST -> 90;
			default -> 0;
		}));
		pose.translate(-0.5D, 0.0D, -0.5D);
		if (time + partialTicks >= DendriticSelectorRules.IMPULSE_TRAVEL_TICKS) {
			drawAt(pose, buffers, BOUTON_LIT, branch.budOrigin(), DendriticSelectorRules.glow(time, partialTicks), overlay);
		}
		float travel = DendriticSelectorRules.impulseProgress(time, partialTicks);
		if (travel >= 0.0F) {
			drawAt(pose, buffers, IMPULSE, branch.pulseAt(travel), 1.0F, overlay);
		}
		pose.popPose();
	}

	@Override
	public AABB getRenderBoundingBox(DendriticDistributorBlockEntity te) {
		return new AABB(te.getBlockPos()).inflate(0.125D, 0.0D, 0.125D).expandTowards(0.0D, 0.375D, 0.0D);
	}

	private static void drawAt(PoseStack pose, MultiBufferSource buffers, ModelResourceLocation location, Vec3 origin,
			float tint, int overlay) {
		pose.pushPose();
		pose.translate(origin.x, origin.y, origin.z);
		Minecraft mc = Minecraft.getInstance();
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
				buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
				mc.getModelManager().getModel(location), tint, tint, tint, LightTexture.FULL_BRIGHT, overlay);
		pose.popPose();
	}
}
