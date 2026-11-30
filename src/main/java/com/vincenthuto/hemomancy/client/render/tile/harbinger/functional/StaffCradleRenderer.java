package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.StaffCradleBlock;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Draws the Living Staff seated in a Staff Cradle (2026-11-27): the real Staff model, its fitting and its growth rings
 * read from the seated stack as every other viewer of the Staff reads them, standing upright in the cradle's foot socket
 * and through its collar. The cradle itself is the baked block model exported from the painted art
 * (docs/art/stations/staff_cradle) by {@code tools/model_export/staff_cradle.py}, whose {@code SOCKET},
 * {@code STAFF_SCALE} and {@code STAFF_AXIS} these constants mirror; the exporter checks that at this scale the Staff's
 * foot fits the open socket and its shaft passes the open collar (walls 10.75 to 12.5 px). Nothing is drawn while no
 * Staff is seated.
 */
public class StaffCradleRenderer implements BlockEntityRenderer<StaffCradleBlockEntity> {
	/** The Staff's foot, in model pixels of the north-facing block: the "Open foot socket" origin, its bone floor. */
	static final float SOCKET_X = 8.0F, SOCKET_Y = 4.5F, SOCKET_Z = 8.0F;
	/** The seated Staff is drawn at this share of its held size. */
	static final float STAFF_SCALE = 0.8F;
	/** The Living Staff item model's own shaft axis (x, z), in its model pixels. */
	static final float STAFF_AXIS_X = 8.0F, STAFF_AXIS_Z = 8.5F;

	public StaffCradleRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(StaffCradleBlockEntity cradle, float partialTick, PoseStack pose, MultiBufferSource buffers, int light,
			int overlay) {
		if (cradle.getLevel() == null || !cradle.hasSeatedStaff()) return;
		ItemStack staff = cradle.seatedStaff();
		Direction facing = cradle.getBlockState().hasProperty(StaffCradleBlock.FACING)
				? cradle.getBlockState().getValue(StaffCradleBlock.FACING) : Direction.NORTH;
		Minecraft mc = Minecraft.getInstance();
		BakedModel model = mc.getItemRenderer().getModel(staff, cradle.getLevel(), null, 0);
		pose.pushPose();
		pose.translate(0.5F, 0.0F, 0.5F);
		pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
			case EAST -> -90.0F;
			case SOUTH -> 180.0F;
			case WEST -> 90.0F;
			default -> 0.0F;
		}));
		pose.translate(-0.5F, 0.0F, -0.5F);
		pose.translate(SOCKET_X / 16.0F, SOCKET_Y / 16.0F, SOCKET_Z / 16.0F);
		pose.scale(STAFF_SCALE, STAFF_SCALE, STAFF_SCALE);
		// The item renderer moves the model back by half a block on each axis: undo it so the shaft's foot sits here.
		pose.translate(0.5F - STAFF_AXIS_X / 16.0F, 0.5F, 0.5F - STAFF_AXIS_Z / 16.0F);
		mc.getItemRenderer().render(staff, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model);
		pose.popPose();
	}

	/** The seated Staff stands well above the cradle's own block. */
	@Override
	public AABB getRenderBoundingBox(StaffCradleBlockEntity cradle) {
		return new AABB(cradle.getBlockPos()).expandTowards(0.0D, 1.2D, 0.0D);
	}
}
