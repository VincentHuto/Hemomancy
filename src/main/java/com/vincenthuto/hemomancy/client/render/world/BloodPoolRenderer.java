package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData;
import com.vincenthuto.hemomancy.common.item.harbinger.EntityBloodProfile;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Draws spilled blood (ground blood, stage 1): every pool within {@link #RANGE} blocks of the camera, read from the
 * client chunks' synced pools, as one surface over the cells of its plane that {@link BloodPoolFootprint} keeps. One
 * render type for all of them ({@link HemoRenderTypes#GROUND_BLOOD}); each vertex carries its pool's folded seed, drawn
 * radius and age, so the shader trims the disc, raggeds its edge and shows it wet, tacky or dry. The oldest pools draw
 * first, so fresh blood lies over old.
 *
 * <p>Stage 2: a pool turned in place also hands its footprint to its school's look ({@link #collectTurned}), drawn in
 * the manipulation flow pass.
 *
 * <p>The pools near the camera are gathered once a frame (by {@link #render}, the first pass to draw) and shared with the
 * turned looks; at most {@link #MAX_DRAWN} are drawn, the nearest. A pool's footprint cells are kept between frames,
 * keyed by its id and checked against its anchor, facing and reach (which its amount and age band set), and found again
 * when a block changes near it ({@link #invalidate}, from {@code MixinClientLevel}) or every {@link #FOOTPRINT_FRAMES}
 * frames, so a neighbour chunk that arrives late is still seen.
 */
public final class BloodPoolRenderer {
	/** Pools anchored this far from the camera are drawn, at most {@link #MAX_DRAWN} of them. */
	private static final double RANGE = 48.0D;
	/** The footprint reaches this far past the drawn radius, in radii, for the lobed edge and the spatter beyond it. */
	private static final double SPATTER_REACH = 1.7D;
	private static final double SPATTER_MARGIN = 0.06D;
	/** How far off the surface a pool lies, plus a little more by its seed so overlapping pools never fight. */
	private static final double LIFT = 0.0015D;
	private static final double LIFT_STEP = 0.0002D;
	/** Seeds fold into this many outlines. */
	private static final int SEED_FOLD = 128;
	/** The drawn radius is packed in steps of 1/32 block. */
	private static final double RADIUS_STEPS = 32.0D;
	private static final int MAX_RADIUS_STEPS = 200;
	/** The most pools drawn in a frame, the nearest to the camera. */
	private static final int MAX_DRAWN = 256;
	/** A kept footprint is found again after this many frames, block changes or not. */
	private static final int FOOTPRINT_FRAMES = 40;

	/** A pool's footprint cells as last found: for which anchor, facing and reach, and in which frame. */
	private record Footprint(Vec3 anchor, Direction facing, double reach, long frame, List<BloodPoolFootprint.Cell> cells) {
	}

	/** Footprints with the spatter, for the blood itself, by pool id. */
	private static final Long2ObjectOpenHashMap<Footprint> SPATTERED = new Long2ObjectOpenHashMap<>();
	/** Footprints clipped at the drawn radius, for the turned looks, by pool id. */
	private static final Long2ObjectOpenHashMap<Footprint> BARE = new Long2ObjectOpenHashMap<>();
	private static long frame;
	private static ClientLevel framedLevel;
	private static Vec3 framedCamera;
	private static List<BloodPool> framed = List.of();

	/** One tint a blood property, cosmetic: the colour the pool leans toward, keeping its lightness. */
	private static final Map<ResourceLocation, Integer> PROPERTY_TINTS = Map.of(
			Hemomancy.rloc("blood_properties/undead"), 0x7A5A44,
			Hemomancy.rloc("blood_properties/ender"), 0x8A2AB8,
			Hemomancy.rloc("blood_properties/nether_native"), 0xF0581A,
			Hemomancy.rloc("blood_properties/aquatic"), 0x3A5CC8,
			Hemomancy.rloc("blood_properties/arthropod"), 0x4E9A7A,
			Hemomancy.rloc("blood_properties/cold_native"), 0x9AB8E0,
			Hemomancy.rloc("blood_properties/venomous"), 0x6AB83A,
			Hemomancy.rloc("blood_properties/explosive"), 0x8E9A30,
			Hemomancy.rloc("blood_properties/burrowing"), 0x8A5A30,
			EntityBloodProfile.FUNGAL, 0xD8902A);
	/** How strongly one property tints; more properties tint no harder. */
	private static final float TINT_STRENGTH = 0.55F;

	private BloodPoolRenderer() {
	}

	public static void render(PoseStack poseStack, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) return;
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		frame++;
		framedCamera = null;
		List<BloodPool> pools = new ArrayList<>(frame(level, camera));
		if (pools.isEmpty()) return;
		pools.sort(Comparator.comparingLong(BloodPool::wettedAt).thenComparingLong(BloodPool::id));
		long now = level.getGameTime();
		HemoRenderTypes.GROUND_BLOOD_CLOCK.begin(AnimationTime.gameTime(level, partialTick));
		PoseStack.Pose pose = poseStack.last();
		Vector3f up = pose.normal().transform(new Vector3f(0.0F, 1.0F, 0.0F));
		HemoRenderTypes.GROUND_BLOOD_UP.set(up);
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer consumer = buffers.getBuffer(HemoRenderTypes.GROUND_BLOOD);
		BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();
		for (BloodPool pool : pools) draw(consumer, pose, level, camera, pool, now, probe);
		buffers.endBatch(HemoRenderTypes.GROUND_BLOOD);
	}

	private static void draw(VertexConsumer consumer, PoseStack.Pose pose, ClientLevel level, Vec3 camera, BloodPool pool,
			long now, BlockPos.MutableBlockPos probe) {
		BloodPoolRules.Age age = pool.age(now);
		double radius = BloodPoolRules.drawnRadius(pool.amount(), age);
		if (age == BloodPoolRules.Age.GONE || radius <= 0.0D) return;
		Direction facing = pool.facing();
		List<BloodPoolFootprint.Cell> cells = footprint(SPATTERED, level, pool, radius * SPATTER_REACH + SPATTER_MARGIN);
		if (cells.isEmpty()) return;
		int tint = tint(pool.source());
		int r = tint >> 16 & 0xFF, g = tint >> 8 & 0xFF, b = tint & 0xFF;
		int strength = tint == 0 ? 0 : Math.round(TINT_STRENGTH * 255.0F);
		int folded = Math.floorMod(pool.seed(), SEED_FOLD);
		int packedRadius = folded | Mth.clamp((int) Math.round(radius * RADIUS_STEPS), 1, MAX_RADIUS_STEPS) << 7;
		int packedAge = Mth.clamp((int) Math.round(phase(pool.wettedAt(), now) * 1000.0D), 0, 3000);
		double lift = LIFT + (folded & 7) * LIFT_STEP;
		double cu = BloodPoolFootprint.u(facing, pool.anchor());
		double cv = BloodPoolFootprint.v(facing, pool.anchor());
		float nx = facing.getStepX(), ny = facing.getStepY(), nz = facing.getStepZ();
		for (BloodPoolFootprint.Cell cell : cells) {
			int light = LevelRenderer.getLightColor(level, probe.setWithOffset(cell.support(), facing));
			corner(consumer, pose, pool, camera, cell.minU(), cell.minV(), cu, cv, lift, r, g, b, strength, packedRadius, packedAge, light, nx, ny, nz);
			corner(consumer, pose, pool, camera, cell.minU(), cell.maxV(), cu, cv, lift, r, g, b, strength, packedRadius, packedAge, light, nx, ny, nz);
			corner(consumer, pose, pool, camera, cell.maxU(), cell.maxV(), cu, cv, lift, r, g, b, strength, packedRadius, packedAge, light, nx, ny, nz);
			corner(consumer, pose, pool, camera, cell.maxU(), cell.minV(), cu, cv, lift, r, g, b, strength, packedRadius, packedAge, light, nx, ny, nz);
		}
	}

	private static void corner(VertexConsumer consumer, PoseStack.Pose pose, BloodPool pool, Vec3 camera, double u, double v,
			double cu, double cv, double lift, int r, int g, int b, int strength, int packedRadius, int packedAge, int light,
			float nx, float ny, float nz) {
		Vec3 at = BloodPoolFootprint.point(pool, u, v, lift);
		consumer.addVertex(pose, (float) (at.x - camera.x), (float) (at.y - camera.y), (float) (at.z - camera.z))
				.setColor(r, g, b, strength)
				.setUv((float) (u - cu), (float) (v - cv))
				.setUv1(packedRadius, packedAge)
				.setLight(light)
				.setNormal(pose, nx, ny, nz);
	}

	// ── What a frame draws, and what it keeps ──

	/**
	 * The pools to draw this frame: gathered afresh by the blood pass, which runs first each frame, and shared with the
	 * turned looks drawn later in the same frame; at most {@link #MAX_DRAWN}, the nearest.
	 */
	private static List<BloodPool> frame(ClientLevel level, Vec3 camera) {
		if (level != framedLevel) {
			SPATTERED.clear();
			BARE.clear();
		} else if (camera.equals(framedCamera)) {
			return framed;
		}
		List<BloodPool> near = BloodPools.near(level, camera, RANGE);
		if (near.size() > MAX_DRAWN) {
			near = new ArrayList<>(near);
			near.sort(Comparator.comparingDouble(pool -> pool.anchor().distanceToSqr(camera)));
			near = List.copyOf(near.subList(0, MAX_DRAWN));
		}
		framedLevel = level;
		framedCamera = camera;
		framed = near;
		forgetUnseen(SPATTERED, near);
		forgetUnseen(BARE, near);
		return near;
	}

	/** Drops the kept footprints of pools no longer drawn. */
	private static void forgetUnseen(Long2ObjectOpenHashMap<Footprint> kept, List<BloodPool> drawn) {
		if (kept.isEmpty()) return;
		LongOpenHashSet ids = new LongOpenHashSet(drawn.size());
		for (BloodPool pool : drawn) ids.add(pool.id());
		kept.long2ObjectEntrySet().removeIf(entry -> !ids.contains(entry.getLongKey()));
	}

	/**
	 * {@code pool}'s footprint out to {@code reach}: the kept one while its anchor, facing and reach hold and it is young
	 * enough, else found again from the blocks.
	 */
	private static List<BloodPoolFootprint.Cell> footprint(Long2ObjectOpenHashMap<Footprint> kept, ClientLevel level, BloodPool pool,
			double reach) {
		Footprint found = kept.get(pool.id());
		if (found != null && found.reach() == reach && found.facing() == pool.facing() && found.anchor().equals(pool.anchor())
				&& frame - found.frame() < FOOTPRINT_FRAMES) {
			return found.cells();
		}
		Direction facing = pool.facing();
		boolean onFace = BloodPoolFootprint.onBlockFace(pool);
		List<BloodPoolFootprint.Cell> cells = BloodPoolFootprint.cells(pool, reach,
				pos -> holds(level, pos, facing, onFace), pos -> open(level, pos, facing));
		// Staggered by id, so pools found in one frame are not all found again in one later frame.
		kept.put(pool.id(), new Footprint(pool.anchor(), facing, reach, frame - Math.floorMod(pool.id(), FOOTPRINT_FRAMES / 2), cells));
		return cells;
	}

	/** A block changed at {@code pos}: the kept footprints of pools whose reach takes in its cell are found again. */
	public static void invalidate(BlockPos pos) {
		if (SPATTERED.isEmpty() && BARE.isEmpty()) return;
		Vec3 centre = Vec3.atCenterOf(pos);
		drop(SPATTERED, centre);
		drop(BARE, centre);
	}

	private static void drop(Long2ObjectOpenHashMap<Footprint> kept, Vec3 centre) {
		// A cell's corner lies up to 0.87 from its centre, and the block behind or in front of a pool's cell counts too.
		kept.values().removeIf(found -> found.anchor().distanceTo(centre) <= found.reach() + 1.9D);
	}

	/** A pool's age as one number: 0 to 1 through its wet span, 1 to 2 tacky, 2 to 3 dry. */
	static double phase(long wettedAt, long now) {
		double elapsed = Math.max(0L, now - wettedAt);
		if (elapsed < BloodPoolRules.WET_TICKS) return elapsed / BloodPoolRules.WET_TICKS;
		elapsed -= BloodPoolRules.WET_TICKS;
		if (elapsed < BloodPoolRules.TACKY_TICKS) return 1.0D + elapsed / BloodPoolRules.TACKY_TICKS;
		elapsed -= BloodPoolRules.TACKY_TICKS;
		return Math.min(3.0D, 2.0D + elapsed / BloodPoolRules.DRY_TICKS);
	}

	/** The source creature's property tint as 0xRRGGBB, the average of its properties' tints; 0 for plain blood. */
	private static int tint(ResourceLocation source) {
		EntityBloodProfile profile = BloodProfileData.profile(BuiltInRegistries.ENTITY_TYPE.getOptional(source).orElse(null), true);
		int r = 0, g = 0, b = 0, count = 0;
		for (ResourceLocation property : profile.properties()) {
			Integer colour = PROPERTY_TINTS.get(property);
			if (colour == null) continue;
			r += colour >> 16 & 0xFF;
			g += colour >> 8 & 0xFF;
			b += colour & 0xFF;
			count++;
		}
		if (count == 0) return 0;
		return Math.max(1, (r / count) << 16 | (g / count) << 8 | (b / count));
	}

	// ── Turned pools (stage 2) ──

	/** A school's look for a pool turned as its Temper, handed the pool's footprint; points are offsets from its anchor. */
	@FunctionalInterface
	interface TurnedLook {
		void draw(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack poses, LuxUmbraBatch batch,
				Vec3 eye, Vec3 right, Vec3 up, double time);
	}

	/** Each school's turned look; a school with none draws its turned pool as plain blood. */
	private static final Map<EnumBloodTemper, TurnedLook> TURNED_LOOKS = Map.of(
			EnumBloodTemper.FLAMMEUS, WokenFlameGeometry::pool,
			EnumBloodTemper.ANIMUS, WokenPulseGeometry::pool,
			EnumBloodTemper.FERRIC, LodestoneBedGeometry::pool,
			EnumBloodTemper.MORTEM, RotBedGeometry::pool,
			EnumBloodTemper.CONGEATIO, GlazeGeometry::pool,
			EnumBloodTemper.DUCTILIS, LiveNetGeometry::pool,
			EnumBloodTemper.LUX, LensPoolGeometry::pool,
			EnumBloodTemper.TENEBRIS, ShadePoolGeometry::pool);

	/** A school's look in iron for a pool turned as its Temper, drawn in the solid pass; points are offsets from its anchor. */
	@FunctionalInterface
	interface TurnedIronLook {
		void draw(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack poses, VertexConsumer iron, Vec3 eye,
				double time);
	}

	/** Each school's turned look in iron; most schools have none. */
	private static final Map<EnumBloodTemper, TurnedIronLook> TURNED_IRON = Map.of(
			EnumBloodTemper.FERRIC, LodestoneBedGeometry::poolIron);

	/**
	 * Hands every turned pool within {@link #RANGE} of the camera to its school's look, with the footprint its blood is
	 * drawn on (clipped at the drawn radius, without the spatter), in the manipulation flow pass so the look draws on the
	 * school's own material. The blood itself still lies under it.
	 */
	static void collectTurned(ClientLevel level, PoseStack poses, LuxUmbraBatch batch, Vec3 camera, Vec3 right, Vec3 up, double time) {
		long now = level.getGameTime();
		for (BloodPool pool : frame(level, camera)) {
			if (!BloodPools.turned(pool, now)) continue;
			EnumBloodTemper as = pool.turnedAs();
			TurnedLook look = as == null ? null : TURNED_LOOKS.get(as);
			if (look == null) continue;
			double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(now));
			if (radius <= 0.0D) continue;
			List<BloodPoolFootprint.Cell> cells = footprint(BARE, level, pool, radius);
			if (cells.isEmpty()) continue;
			Vec3 anchor = pool.anchor();
			poses.pushPose();
			poses.translate(anchor.x - camera.x, anchor.y - camera.y, anchor.z - camera.z);
			look.draw(pool, cells, radius, poses, batch, camera.subtract(anchor), right, up, time);
			poses.popPose();
		}
	}

	/**
	 * Hands every turned pool within {@link #RANGE} of the camera whose school has a look in iron to it, with its
	 * footprint, in the solid pass (ground blood, stage 3).
	 */
	static void collectTurnedIron(ClientLevel level, PoseStack poses, VertexConsumer iron, Vec3 camera, double time) {
		long now = level.getGameTime();
		for (BloodPool pool : frame(level, camera)) {
			if (!BloodPools.turned(pool, now)) continue;
			EnumBloodTemper as = pool.turnedAs();
			TurnedIronLook look = as == null ? null : TURNED_IRON.get(as);
			if (look == null) continue;
			double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(now));
			if (radius <= 0.0D) continue;
			List<BloodPoolFootprint.Cell> cells = footprint(BARE, level, pool, radius);
			if (cells.isEmpty()) continue;
			Vec3 anchor = pool.anchor();
			poses.pushPose();
			poses.translate(anchor.x - camera.x, anchor.y - camera.y, anchor.z - camera.z);
			look.draw(pool, cells, radius, poses, iron, camera.subtract(anchor), time);
			poses.popPose();
		}
	}

	/** Whether the block behind a cell holds blood: its face sturdy, or for a plane inside a cell, a body at all. */
	private static boolean holds(ClientLevel level, BlockPos pos, Direction facing, boolean onFace) {
		BlockState state = level.getBlockState(pos);
		if (onFace) return state.isFaceSturdy(level, pos, facing);
		return !state.getCollisionShape(level, pos, CollisionContext.empty()).isEmpty();
	}

	/** Whether nothing presses a sturdy face against the cell from in front. */
	private static boolean open(ClientLevel level, BlockPos pos, Direction facing) {
		return !level.getBlockState(pos).isFaceSturdy(level, pos, facing.getOpposite());
	}
}
