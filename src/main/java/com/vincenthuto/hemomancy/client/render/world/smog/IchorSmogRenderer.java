package com.vincenthuto.hemomancy.client.render.world.smog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.client.render.world.SceneDepthCopy;
import com.vincenthuto.hemomancy.common.init.FluidInit;
import com.vincenthuto.hemomancy.config.HemoClientConfig;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The acrid smog boiling off Phlegethontic ichor: thin, churning black-red patches over its pools and clinging to its
 * falls, leaning and reaching toward whoever comes near. Client only. The loaded chunks round the camera are scanned
 * every {@link IchorSmogPatches#SCAN_INTERVAL} ticks for open and falling ichor; each patch eases in and out as it is
 * found or lost. Drawn after the translucent blocks in one batch, with the Cortical Storm's box-and-march vertex stage
 * and its own fragment shader. Called from {@code WorldEffectDispatcher}.
 */
public final class IchorSmogRenderer {
	private static final double FADE_PER_TICK = 0.08D;
	/** The box is padded by the reach the shader may give the smog toward a near viewer. */
	private static final float REACH_PAD = 3.0F;

	private static final class Live {
		IchorSmogPatches.Patch patch;
		double fade;
		boolean found;

		Live(IchorSmogPatches.Patch patch) {
			this.patch = patch;
		}
	}

	private static final Map<Long, Live> LIVE = new HashMap<>();
	private static final Matrix4f VIEW = new Matrix4f();
	private static final Matrix4f[] SLOTS = new Matrix4f[IchorSmogPatches.DRAW_CAP];
	private static int scanClock;
	/** This frame's values for the draw, set just before it. */
	private record Frame(float gameTime) {
	}

	private static Frame frame = new Frame(0.0F);

	static {
		for (int i = 0; i < SLOTS.length; i++) {
			SLOTS[i] = new Matrix4f().zero();
		}
	}

	private IchorSmogRenderer() {
	}

	/** Once a client tick: rescans now and then, and eases each patch toward found or gone. */
	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null || !HemoClientConfig.renderIchorSmog()) {
			LIVE.clear();
			return;
		}
		if (scanClock-- <= 0) {
			scanClock = IchorSmogPatches.SCAN_INTERVAL;
			scan(mc.level, mc.gameRenderer.getMainCamera().getBlockPosition());
		}
		for (Iterator<Live> it = LIVE.values().iterator(); it.hasNext();) {
			Live live = it.next();
			live.fade = Math.min(1.0D, live.fade + (live.found ? FADE_PER_TICK : -FADE_PER_TICK));
			if (live.fade <= 0.0D && !live.found) it.remove();
		}
	}

	public static void clear() {
		LIVE.clear();
		scanClock = 0;
	}

	private static void scan(ClientLevel level, BlockPos centre) {
		List<int[]> surface = new ArrayList<>();
		List<int[]> falling = new ArrayList<>();
		int r = IchorSmogPatches.SCAN_RADIUS;
		int minY = Math.max(level.getMinBuildHeight(), centre.getY() - IchorSmogPatches.SCAN_HEIGHT);
		int maxY = Math.min(level.getMaxBuildHeight() - 1, centre.getY() + IchorSmogPatches.SCAN_HEIGHT);
		BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
		for (int cx = (centre.getX() - r) >> 4; cx <= (centre.getX() + r) >> 4; cx++) {
			for (int cz = (centre.getZ() - r) >> 4; cz <= (centre.getZ() + r) >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
				if (chunk == null) continue;
				LevelChunkSection[] sections = chunk.getSections();
				for (int index = 0; index < sections.length; index++) {
					int bottom = (chunk.getMinSection() + index) << 4;
					if (bottom + 15 < minY || bottom > maxY) continue;
					LevelChunkSection section = sections[index];
					// Palette-level reject: a section with no ichor costs one lookup.
					if (section.hasOnlyAir() || !section.maybeHas(IchorSmogRenderer::ichor)) continue;
					for (int y = 0; y < 16; y++) {
						int wy = bottom + y;
						if (wy < minY || wy > maxY) continue;
						for (int x = 0; x < 16; x++) {
							for (int z = 0; z < 16; z++) {
								BlockState state = section.getBlockState(x, y, z);
								if (!ichor(state)) continue;
								int wx = (cx << 4) + x;
								int wz = (cz << 4) + z;
								FluidState fluid = state.getFluidState();
								if (!fluid.isSource() && fluid.getValue(FlowingFluid.FALLING)) {
									falling.add(new int[] { wx, wy, wz });
								} else if (level.getBlockState(above.set(wx, wy + 1, wz)).isAir()) {
									surface.add(new int[] { wx, wy, wz });
								}
							}
						}
					}
				}
			}
		}
		for (Live live : LIVE.values()) {
			live.found = false;
		}
		for (IchorSmogPatches.Patch patch : IchorSmogPatches.plan(surface, falling)) {
			Live live = LIVE.computeIfAbsent(patch.key(), k -> new Live(patch));
			live.patch = patch;
			live.found = true;
		}
	}

	private static boolean ichor(BlockState state) {
		return state.getFluidState().getType().isSame(FluidInit.PHLEGETHONTIC_ICHOR.get());
	}

	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || LIVE.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || !HemoClientConfig.renderIchorSmog()) return;
		float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera().getPosition();
		List<Live> drawn = new ArrayList<>();
		for (Live live : LIVE.values()) {
			if (live.fade > 0.0D) drawn.add(live);
		}
		if (drawn.isEmpty()) return;
		drawn.sort(Comparator.comparingDouble(l -> distance(l.patch, camera) - l.patch.largest()));
		if (drawn.size() > IchorSmogPatches.DRAW_CAP) drawn = new ArrayList<>(drawn.subList(0, IchorSmogPatches.DRAW_CAP));
		drawn.sort(Comparator.comparingDouble((Live l) -> distance(l.patch, camera)).reversed());

		frame = new Frame(AnimationTime.gameTime(mc.level, partialTick));
		VIEW.set(event.getModelViewMatrix());
		for (int i = 0; i < drawn.size(); i++) {
			IchorSmogPatches.Patch p = drawn.get(i).patch;
			float seed = (float) Math.floorMod(p.key(), 1000L);
			SLOTS[i].set(
					(float) (p.x() - camera.x), (float) (p.y() - camera.y), (float) (p.z() - camera.z),
					(float) drawn.get(i).fade,
					(float) p.rx(), (float) p.ry(), (float) p.rz(), p.kind().ordinal(),
					0.0F, (float) (p.surface() - camera.y), seed, 0.0F,
					0.0F, 0.0F, 0.0F, 0.0F);
		}
		SceneDepthCopy.take(mc);
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer consumer = buffers.getBuffer(HemoRenderTypes.ICHOR_SMOG);
		for (int i = 0; i < drawn.size(); i++) {
			box(consumer, drawn.get(i), camera, i);
		}
		buffers.endBatch(HemoRenderTypes.ICHOR_SMOG);
	}

	/** Sets the draw's uniforms and binds the depth copy; called by the render type as it sets up. */
	public static void applyUniforms(ShaderInstance shader) {
		if (shader == null) return;
		Uniform t = shader.getUniform("HemoTime");
		if (t != null) t.set(frame.gameTime());
		Uniform stylized = shader.getUniform("Stylized");
		if (stylized != null) stylized.set(HemoClientConfig.stylizedStormAndSmog() ? 1.0F : 0.0F);
		for (int i = 0; i < SLOTS.length; i++) {
			Uniform slot = shader.getUniform("Bank" + i);
			if (slot != null) slot.set(SLOTS[i]);
		}
		Uniform view = shader.getUniform("StormView");
		if (view != null) view.set(VIEW);
		Uniform colour = shader.getUniform("ColorModulator");
		if (colour != null) colour.set(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShaderTexture(0, SceneDepthCopy.textureId());
	}

	private static double distance(IchorSmogPatches.Patch p, Vec3 camera) {
		double dx = p.x() - camera.x;
		double dy = p.y() - camera.y;
		double dz = p.z() - camera.z;
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	/**
	 * The far faces of a box round the patch: the ones a view ray leaves through. Every ray that crosses the box in
	 * front of the camera leaves it through exactly one, in front of the camera, whether the camera stands outside or
	 * in, so nothing is drawn twice and nothing is lost to the near plane. The shader marches from the camera, not
	 * from the face, and stops at the scene's depth, so the face is only a stencil for which pixels to shade and the
	 * render type tests no depth: a far face buried in the bank or the pool floor must still shade the smog standing
	 * in front of it (testing it cut the near fumes away along the box's straight edges).
	 */
	private static void box(VertexConsumer consumer, Live live, Vec3 camera, int index) {
		IchorSmogPatches.Patch p = live.patch;
		float minX = (float) (p.x() - camera.x - p.rx()) - REACH_PAD;
		float maxX = (float) (p.x() - camera.x + p.rx()) + REACH_PAD;
		float minY = (float) (p.y() - camera.y - p.ry()) - REACH_PAD;
		float maxY = (float) (p.y() - camera.y + p.ry()) + REACH_PAD;
		float minZ = (float) (p.z() - camera.z - p.rz()) - REACH_PAD;
		float maxZ = (float) (p.z() - camera.z + p.rz()) + REACH_PAD;
		int alpha = (int) Math.round(live.fade * 255.0D);
		if (minX < 0.0F) quad(consumer, index, alpha, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ, minX, minY, maxZ);
		if (maxX > 0.0F) quad(consumer, index, alpha, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ);
		if (minY < 0.0F) quad(consumer, index, alpha, minX, minY, minZ, minX, minY, maxZ, maxX, minY, maxZ, maxX, minY, minZ);
		if (maxY > 0.0F) quad(consumer, index, alpha, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ);
		if (minZ < 0.0F) quad(consumer, index, alpha, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ);
		if (maxZ > 0.0F) quad(consumer, index, alpha, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, minY, maxZ);
	}

	private static void quad(VertexConsumer consumer, int index, int alpha, float ax, float ay, float az, float bx,
			float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
		consumer.addVertex(ax, ay, az).setUv(index, 0.0F).setColor(255, 255, 255, alpha);
		consumer.addVertex(bx, by, bz).setUv(index, 0.0F).setColor(255, 255, 255, alpha);
		consumer.addVertex(cx, cy, cz).setUv(index, 0.0F).setColor(255, 255, 255, alpha);
		consumer.addVertex(dx, dy, dz).setUv(index, 0.0F).setColor(255, 255, 255, alpha);
	}
}
