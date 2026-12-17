package com.vincenthuto.hemomancy.client.render.world.cortical;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.joml.Matrix4f;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.data.CorticalStormClientState;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Draws the Cortical Storm's cloud banks (design 2026-12-08, revision 2). After the translucent blocks, the nearest
 * and largest {@link CorticalCloudBanks#DRAW_CAP} banks are drawn back to front in one batch: a box round each, whose
 * shader marches the bank's volume up to the scene's depth (a copy of the depth buffer taken just before). A bank near
 * the cap fades with its distance, so the cap never pops one in or out. Called from {@code WorldEffectDispatcher}.
 */
public final class CorticalStormRenderer {
	/** Below this render distance (in chunks) the storm is not drawn. */
	private static final int MIN_RENDER_DISTANCE = 4;
	/** A bank this far inside the cap's distance has faded out by the time it reaches it. */
	private static final double CAP_FADE = 60.0D;
	/** The thin haze filling the archipelago between the banks: one wide, faint volume round the brain, drawn first. */
	private static final double HAZE_RADIUS = 380.0D, HAZE_HALF_HEIGHT = 150.0D;
	/** The kind value the shader reads as the haze; the planned kinds are 0 to 3. */
	private static final float HAZE_KIND = 9.0F;

	private static final Matrix4f VIEW = new Matrix4f();
	private static final Matrix4f[] BANKS = new Matrix4f[CorticalCloudBanks.DRAW_CAP];
	private static final float[] FLASHES = new float[32];
	/** This frame's storm values (time, presence, detail), set before the draw. */
	private static CorticalStormClientState.Uniforms frame;
	private static float brainX;
	private static float brainY;
	private static float brainZ;

	static {
		for (int i = 0; i < BANKS.length; i++) {
			BANKS[i] = new Matrix4f().zero();
		}
	}

	private CorticalStormRenderer() {
	}

	/** One bank chosen for this frame: where it stands relative to the camera, and how far it has faded. */
	private record Drawn(CorticalCloudBanks.Bank bank, double x, double y, double z, double distance, float fade,
			boolean haze) {
	}

	public static void render(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.level.dimension() != Level.END || !CorticalStormClientState.active()) return;
		if (!HemoClientConfig.renderCorticalStorm() || mc.options.getEffectiveRenderDistance() < MIN_RENDER_DISTANCE) return;
		float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera().getPosition();
		CorticalStormClientState.Uniforms uniforms = CorticalStormClientState.uniforms(camera.x, camera.y, camera.z,
				mc.level.getGameTime(), partialTick);
		if (uniforms.presence() <= 0.0F) return;
		List<Drawn> drawn = choose(camera, mc.level.getGameTime(), partialTick,
				mc.options.getEffectiveRenderDistance() * 16.0D);
		if (drawn.isEmpty()) return;

		frame = uniforms.withDetail(HemoClientConfig.corticalStormDetail());
		VIEW.set(event.getModelViewMatrix());
		int anchorX = CorticalStormClientState.anchorX();
		int anchorZ = CorticalStormClientState.anchorZ();
		brainX = (float) (anchorX - camera.x);
		brainY = (float) (CorticalStormClientState.anchorY() - camera.y);
		brainZ = (float) (anchorZ - camera.z);
		float[] flashes = uniforms.flashes();
		for (int i = 0; i < 8; i++) {
			FLASHES[i * 4] = (float) (flashes[i * 4] + anchorX - camera.x);
			FLASHES[i * 4 + 1] = (float) (flashes[i * 4 + 1] - camera.y);
			FLASHES[i * 4 + 2] = (float) (flashes[i * 4 + 2] + anchorZ - camera.z);
			FLASHES[i * 4 + 3] = flashes[i * 4 + 3];
		}
		List<CorticalCloudBanks.Node> nodes = CorticalStormClientState.nodes();
		for (int i = 0; i < drawn.size(); i++) {
			BANKS[i].set(values(drawn.get(i), nodes, camera));
		}
		com.vincenthuto.hemomancy.client.render.world.SceneDepthCopy.take(mc);

		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer consumer = buffers.getBuffer(HemoRenderTypes.CORTICAL_STORM);
		for (int i = 0; i < drawn.size(); i++) {
			box(consumer, drawn.get(i), i);
		}
		buffers.endBatch(HemoRenderTypes.CORTICAL_STORM);
	}

	/** Sets the draw's uniforms and binds the depth copy; called by the render type as it sets up. */
	public static void applyUniforms(ShaderInstance shader) {
		if (shader == null || frame == null) return;
		set(shader, "HemoTime", frame.time());
		set(shader, "StormPresence", frame.presence());
		set(shader, "StormDetail", frame.detail());
		set(shader, "Stylized", HemoClientConfig.stylizedStormAndSmog() ? 1.0F : 0.0F);
		Uniform brain = shader.getUniform("BrainCentre");
		if (brain != null) brain.set(brainX, brainY, brainZ);
		for (int i = 0; i < 8; i++) {
			Uniform flash = shader.getUniform("Flash" + i);
			if (flash != null) flash.set(FLASHES[i * 4], FLASHES[i * 4 + 1], FLASHES[i * 4 + 2], FLASHES[i * 4 + 3]);
		}
		for (int i = 0; i < BANKS.length; i++) {
			Uniform bank = shader.getUniform("Bank" + i);
			if (bank != null) bank.set(BANKS[i]);
		}
		Uniform view = shader.getUniform("StormView");
		if (view != null) view.set(VIEW);
		Uniform colour = shader.getUniform("ColorModulator");
		if (colour != null) colour.set(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShaderTexture(0, com.vincenthuto.hemomancy.client.render.world.SceneDepthCopy.textureId());
	}

	/**
	 * The banks drawn this frame: within the render distance, ranked by distance less size, at most the cap, sorted
	 * back to front. Those near the cap's distance fade, so a bank crossing it never pops.
	 */
	private static List<Drawn> choose(Vec3 camera, long gameTime, float partialTick, double renderReach) {
		List<CorticalCloudBanks.Bank> banks = CorticalStormClientState.banks();
		int anchorX = CorticalStormClientState.anchorX();
		int anchorZ = CorticalStormClientState.anchorZ();
		List<Drawn> all = new ArrayList<>(banks.size());
		for (CorticalCloudBanks.Bank bank : banks) {
			double[] centre = CorticalCloudBanks.centre(bank, anchorX, anchorZ, gameTime, partialTick);
			double x = centre[0] - camera.x;
			double y = centre[1] - camera.y;
			double z = centre[2] - camera.z;
			double distance = Math.sqrt(x * x + y * y + z * z);
			if (distance - bank.largest() > renderReach) continue;
			all.add(new Drawn(bank, x, y, z, distance, 1.0F, false));
		}
		all.sort(Comparator.comparingDouble(d -> d.distance() - d.bank().largest()));
		int banksCap = CorticalCloudBanks.DRAW_CAP - 1;
		double cap = all.size() > banksCap
				? all.get(banksCap).distance() - all.get(banksCap).bank().largest()
				: Double.MAX_VALUE;
		List<Drawn> chosen = new ArrayList<>();
		// One slot is the haze's.
		for (int i = 0; i < all.size() && i < CorticalCloudBanks.DRAW_CAP - 1; i++) {
			Drawn d = all.get(i);
			double score = d.distance() - d.bank().largest();
			float fade = (float) Math.min(HemoEasing.clamp01((cap - score) / CAP_FADE),
					HemoEasing.clamp01((renderReach - (d.distance() - d.bank().largest())) / (renderReach * 0.2D)));
			if (fade > 0.0F) chosen.add(new Drawn(d.bank(), d.x(), d.y(), d.z(), d.distance(), fade, false));
		}
		chosen.sort(Comparator.comparingDouble(Drawn::distance).reversed());
		// The haze goes first, under every bank.
		double hx = anchorX - camera.x;
		double hy = CorticalStormClientState.anchorY() - camera.y;
		double hz = anchorZ - camera.z;
		CorticalCloudBanks.Bank haze = new CorticalCloudBanks.Bank(CorticalCloudBanks.Kind.FREE, anchorX,
				CorticalStormClientState.anchorY(), anchorZ, HAZE_RADIUS, HAZE_HALF_HEIGHT, HAZE_RADIUS, 0.0D, 0L, 0.0D,
				0.0D, 0);
		chosen.add(0, new Drawn(haze, hx, hy, hz, Math.sqrt(hx * hx + hy * hy + hz * hz), 1.0F, true));
		return chosen;
	}

	/**
	 * A bank's values for its matrix uniform (camera-relative): column 0 its centre; 1 its radii and yaw; 2 the island
	 * it hangs by (centre at the island's top, and radius, or 0 for none); 3 that island's depth, the seed and kind.
	 */
	private static Matrix4f values(Drawn drawn, List<CorticalCloudBanks.Node> nodes, Vec3 camera) {
		CorticalCloudBanks.Bank bank = drawn.bank();
		CorticalCloudBanks.Node hole = null;
		double best = 0.0D;
		for (CorticalCloudBanks.Node node : drawn.haze() ? List.<CorticalCloudBanks.Node>of() : nodes) {
			double dx = node.x() + 0.5D - (drawn.x() + camera.x);
			double dz = node.z() + 0.5D - (drawn.z() + camera.z);
			double gap = Math.sqrt(dx * dx + dz * dz) - node.radius() * 1.3D - bank.largest();
			if (gap < best) {
				best = gap;
				hole = node;
			}
		}
		float seed = (float) Math.floorMod(bank.seed(), 1000L);
		return new Matrix4f(
				(float) drawn.x(), (float) drawn.y(), (float) drawn.z(), drawn.fade(),
				(float) bank.rx(), (float) bank.ry(), (float) bank.rz(), (float) bank.yaw(),
				hole == null ? 0.0F : (float) (hole.x() + 0.5D - camera.x),
				hole == null ? 0.0F : (float) (hole.y() + 1.0D - camera.y),
				hole == null ? 0.0F : (float) (hole.z() + 0.5D - camera.z),
				hole == null ? 0.0F : hole.radius(),
				hole == null ? 0.0F : hole.depth(), seed, drawn.haze() ? HAZE_KIND : bank.kind().ordinal(), 0.0F);
	}

	/**
	 * The far faces of a box round the bank: the ones a view ray leaves through. Every ray that crosses the box in front
	 * of the camera leaves it through exactly one, in front of the camera, whether the camera stands outside or in, so
	 * nothing is drawn twice and nothing is lost to the near plane. The shader marches from the camera and stops at
	 * the scene's depth, so the face only marks which pixels to shade and the render type passes every depth: a far
	 * face behind an island must still shade the cloud in front of it.
	 */
	private static void box(VertexConsumer consumer, Drawn drawn, int index) {
		CorticalCloudBanks.Bank bank = drawn.bank();
		float half = (float) Math.max(bank.rx(), bank.rz());
		float minX = (float) drawn.x() - half;
		float maxX = (float) drawn.x() + half;
		float minY = (float) (drawn.y() - bank.ry());
		float maxY = (float) (drawn.y() + bank.ry());
		float minZ = (float) drawn.z() - half;
		float maxZ = (float) drawn.z() + half;
		int alpha = Math.round(drawn.fade() * 255.0F);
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

	private static void set(ShaderInstance shader, String name, float value) {
		Uniform uniform = shader.getUniform(name);
		if (uniform != null) uniform.set(value);
	}
}
