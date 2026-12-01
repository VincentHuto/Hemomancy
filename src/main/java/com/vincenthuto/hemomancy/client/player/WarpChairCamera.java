package com.vincenthuto.hemomancy.client.player;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.cinematic.CameraTakeover;
import com.vincenthuto.hemomancy.client.render.cinematic.CinematicShot;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.WarpChairBlock;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The sleeper's own view while seated in a Somnolent Seat: the camera stands out in the open and looks back at the
 * body in the chair. It prefers the seat's front, a little above the head; when walls, a ceiling or the floor crowd that
 * spot it swings round the chair (and, failing that, over it) to whichever way has the most clear air, and pulls in short
 * of any block so it never sits inside one or under the seated body. The seat's own blocks never count as cover. The
 * spot is chosen each tick and the camera eases between ticks; third person is borrowed so the body is drawn.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID, value = Dist.CLIENT)
public final class WarpChairCamera {
	/** How far out the camera stands when the way is clear, and the least it will settle for before trying elsewhere. */
	private static final double DISTANCE = 3.2D;
	private static final double ENOUGH = 2.2D;
	/** How far short of a block the camera stops, and the half-size of the view's near box the rays sweep. */
	private static final double MARGIN = 0.25D;
	private static final double NEAR_BOX = 0.12D;
	/** The point looked at, above the sleeper's position: the seated chest and head (the body is drawn 0.5 lower). */
	private static final double LOOK_HEIGHT = 0.75D;
	/**
	 * Turns round the chair from its front (degrees) and rise per block out (so 0.3 looks down about 17 degrees), tried
	 * in order. None looks up: the camera never goes below the look point.
	 */
	private static final double[][] SPOTS = {
			{0, 0.3}, {25, 0.3}, {-25, 0.3}, {50, 0.4}, {-50, 0.4}, {0, 0.8}, {80, 0.45}, {-80, 0.45},
			{25, 0.9}, {-25, 0.9}, {115, 0.55}, {-115, 0.55}, {150, 0.7}, {-150, 0.7}, {180, 0.8},
			{0, 1.8}, {90, 1.8}, {-90, 1.8}, {180, 1.8}};
	/** Nearly straight over the chair, a hair to the front so the look down never flips: the last resort. */
	private static final double[] OVERHEAD = {0, 6.0};

	@Nullable
	private static Vec3 previous;
	@Nullable
	private static Vec3 current;
	@Nullable
	private static Vec3 look;
	/** The camera type third person was borrowed from; null when none is held. */
	@Nullable
	private static CameraType heldType;

	/** The seat's hold on the camera, after boss scenes and the scar carve in {@code CameraTakeovers}. */
	public static final CameraTakeover TAKEOVER = new CameraTakeover() {
		@Override
		public Vec3 position(float partialTick) {
			return cameraPosition(partialTick);
		}

		@Override
		public float[] angles(float partialTick) {
			Vec3 camera = cameraPosition(partialTick);
			if (camera == null || look == null) return null;
			float[] angles = CinematicShot.lookAngles(camera, look);
			return new float[] {angles[0], angles[1], 0.0F};
		}
	};

	private WarpChairCamera() {
	}

	@SubscribeEvent
	public static void tick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || !WarpChairPlayerPose.isSeated(player)) {
			release(mc);
			return;
		}
		BlockPos seat = player.getSleepingPos().orElse(null);
		if (seat == null) {
			release(mc);
			return;
		}
		Direction facing = mc.level.getBlockState(seat).getValue(WarpChairBlock.FACING);
		look = player.position().add(0.0D, LOOK_HEIGHT, 0.0D);
		Vec3 spot = chooseSpot(mc.level, look, facing);
		previous = current == null ? spot : current;
		current = spot;
		if (mc.options.getCameraType().isFirstPerson()) {
			if (heldType == null) heldType = mc.options.getCameraType();
			mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		}
	}

	@Nullable
	private static Vec3 cameraPosition(float partialTick) {
		if (current == null || previous == null) return null;
		return previous.lerp(current, partialTick);
	}

	private static void release(Minecraft mc) {
		previous = current = look = null;
		if (heldType == null) return;
		if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(heldType);
		heldType = null;
	}

	/**
	 * The first spot with {@link #ENOUGH} clear air on the way out, else whichever spot has the most; failing all,
	 * over the chair. The camera stands {@link #MARGIN} short of whatever stopped it.
	 */
	static Vec3 chooseSpot(Level level, Vec3 target, Direction facing) {
		float front = facing.toYRot();
		Vec3 best = null;
		double bestReach = -1.0D;
		for (double[] spot : SPOTS) {
			Vec3 way = way(front, spot);
			double reach = clearReach(level, target, way);
			if (reach >= ENOUGH) return target.add(way.scale(reach));
			if (reach > bestReach) {
				bestReach = reach;
				best = way;
			}
		}
		Vec3 up = way(front, OVERHEAD);
		double overhead = clearReach(level, target, up);
		if (overhead > bestReach || best == null) {
			best = up;
			bestReach = overhead;
		}
		return target.add(best.scale(Math.max(0.0D, bestReach)));
	}

	/** The unit way out from the look point for a turn round the chair's front and a rise per block out. */
	private static Vec3 way(float frontYaw, double[] spot) {
		float yaw = (float) ((frontYaw + spot[0]) * Mth.DEG_TO_RAD);
		// Minecraft yaw: 0 faces +z, 90 faces -x
		return new Vec3(-Mth.sin(yaw), spot[1], Mth.cos(yaw)).normalize();
	}

	/**
	 * How far the camera can stand out along {@code way}, up to {@link #DISTANCE}: the nearest block any corner of the
	 * view's near box meets, less {@link #MARGIN}. The seat's own blocks are passed through.
	 */
	private static double clearReach(Level level, Vec3 target, Vec3 way) {
		Vec3 end = target.add(way.scale(DISTANCE + MARGIN));
		double reach = DISTANCE + MARGIN;
		for (int corner = 0; corner < 8; corner++) {
			Vec3 offset = new Vec3((corner & 1) == 0 ? -NEAR_BOX : NEAR_BOX, (corner & 2) == 0 ? -NEAR_BOX : NEAR_BOX,
					(corner & 4) == 0 ? -NEAR_BOX : NEAR_BOX);
			Vec3 from = target.add(offset);
			BlockHitResult hit = clipPastSeat(level, from, end.add(offset));
			if (hit != null) reach = Math.min(reach, hit.getLocation().distanceTo(from));
		}
		return Math.min(DISTANCE, reach - MARGIN);
	}

	@Nullable
	private static BlockHitResult clipPastSeat(Level level, Vec3 from, Vec3 to) {
		ClipContext context = new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
				CollisionContext.empty());
		return BlockGetter.traverseBlocks(from, to, context, (ctx, pos) -> {
			BlockState state = level.getBlockState(pos);
			if (state.is(BlockInit.somnolent_seat.get()) || state.is(BlockInit.somnolent_seat_filler.get())) return null;
			VoxelShape shape = ctx.getBlockShape(state, level, pos);
			return level.clipWithInteractionOverride(from, to, pos, shape, state);
		}, ctx -> null);
	}
}
