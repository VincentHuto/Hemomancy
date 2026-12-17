package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.player.TransfusionChairPose;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.TransfusionChairBlock;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Transfusion Chair's line: while a drip runs, a thin run of the donor's blood from the Drip Stand's chamber, sagging
 * a little, to the sitter's forearm on the arm board, tinted toward the donor's Tempers. Drawn for every player in the
 * level riding a dripping seat, from the seat's synced chair, flag and colour; the stand's chamber is found from the
 * chair's facing as its renderer turns the model.
 */
public final class TransfusionLineRenderer {
	private static final int SEGMENTS = 16;
	/** The drip chamber's port, in pixels of the north-facing chair model (transfusion_chair.py). */
	private static final double PORT_X = 20.5D, PORT_Y = 13.4D, PORT_Z = 8.0D;
	/** The line's half-width as the blood looks, at the chamber and at the arm. */
	private static final double WIDTH_AT_PORT = 0.016D, WIDTH_AT_ARM = 0.013D;
	/** How far the line sags below the straight run, and how much more for each block it spans. */
	private static final double SAG = 0.06D, SAG_PER_BLOCK = 0.12D;
	/** How far toward the donor's colour the blood is tinted. */
	private static final float TINT = 0.5F;

	private TransfusionLineRenderer() {
	}

	public static void render(PoseStack poseStack, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		List<Player> sitters = new ArrayList<>();
		for (Player player : mc.level.players()) {
			if (player.getVehicle() instanceof TransfusionSeatEntity seat && seat.dripping()) sitters.add(player);
		}
		if (sitters.isEmpty()) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		var buffers = mc.renderBuffers().bufferSource();
		PlainBloodRenderTypes.begin(AnimationTime.gameTime(mc.level, partialTick));
		poseStack.pushPose();
		poseStack.translate(-camera.x, -camera.y, -camera.z);
		boolean drew = false;
		for (Player player : sitters) {
			TransfusionSeatEntity seat = (TransfusionSeatEntity) player.getVehicle();
			Vec3 port = port(mc.level.getBlockState(seat.chairPos()), seat.chairPos());
			if (port == null) continue;
			Vec3 arm = TransfusionChairPose.forearm(player, partialTick);
			BloodStreams.stream(poseStack, buffers, path(port, arm), camera, WIDTH_AT_PORT, WIDTH_AT_ARM, player.getId(), 0.95F,
					tint(seat.color()));
			drew = true;
		}
		poseStack.popPose();
		if (drew) buffers.endBatch(PlainBloodRenderTypes.PLAIN_DEPTH);
	}

	/** The chamber's port in the world, or null when the block is not a chair. */
	private static Vec3 port(BlockState state, BlockPos chair) {
		if (!state.is(BlockInit.transfusion_chair.get())) return null;
		Direction facing = state.getValue(TransfusionChairBlock.FACING);
		double degrees = switch (facing) {
			case EAST -> -90.0D;
			case SOUTH -> 180.0D;
			case WEST -> 90.0D;
			default -> 0.0D;
		};
		Vec3 local = new Vec3(PORT_X / 16.0D - 0.5D, PORT_Y / 16.0D, PORT_Z / 16.0D - 0.5D).yRot((float) Math.toRadians(degrees));
		return Vec3.atLowerCornerOf(chair).add(0.5D + local.x, local.y, 0.5D + local.z);
	}

	/** A line that hangs a little between its two ends. */
	private static List<Vec3> path(Vec3 port, Vec3 arm) {
		double sag = SAG + SAG_PER_BLOCK * port.distanceTo(arm);
		List<Vec3> points = new ArrayList<>(SEGMENTS + 1);
		for (int i = 0; i <= SEGMENTS; i++) {
			double t = i / (double) SEGMENTS;
			points.add(port.lerp(arm, t).add(0.0D, -sag * 4.0D * t * (1.0D - t), 0.0D));
		}
		return points;
	}

	/** White eased toward the donor's colour, so the blood stays blood and leans toward its Tempers. */
	private static int tint(int color) {
		int r = Mth.lerpInt(TINT, 255, (color >> 16) & 0xFF);
		int g = Mth.lerpInt(TINT, 255, (color >> 8) & 0xFF);
		int b = Mth.lerpInt(TINT, 255, color & 0xFF);
		return (r << 16) | (g << 8) | b;
	}
}
