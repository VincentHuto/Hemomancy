package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.data.ScarCarveClientData;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.HemoRenderTypes;
import com.vincenthuto.hemomancy.client.render.RenderTypeInit;
import com.vincenthuto.hemomancy.client.render.world.IchorianSigilGougeRenderer;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScar;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScarPattern;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.VivianiteScalpelItem;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilGougeGeometry;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilRenderPalette;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws the cortex, stencil, connected incisions and the player's scalpel in the Chamber of Will. */
public final class ScarCarveRenderer {
	private static final RenderType CORTEX = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
	private static final RenderType GLOW = RenderTypeInit.RITE_BOUNDARY_GLOW;

	private static final RenderType TISSUE_LIGHT = RenderTypeInit.RITE_BOUNDARY_BLOOM;
	private static final RenderType GOUGE = HemoRenderTypes.ichorianSigilGouge();
	private static final double GOUGE_SCALE = 0.19D;
	private static final IchorianSigilGougeRenderer.Surface CORTEX_SURFACE =
			new IchorianSigilGougeRenderer.Surface(Vec3.ZERO, GOUGE_SCALE,
					(x, z) -> ScarCarveBrain.top(x, z) + ScarCarveView.GRID_LIFT + 0.012D);

	private static final int BLOOD = 0xA52236;
	private static final int GROUND = 0x1A0508;
	private static final int BONE = 0xD8C9A3;
	private static final int FALLBACK_TEMPER = 0xB01428;
	private static final ParticleColor STRAY_CELL = new ParticleColor(150, 12, 28);
	private static final ParticleColor CLOSE_CELL = new ParticleColor(255, 196, 180);

	private static final float CELL_GAP = 0.035F;
	private static final float FLASH_TICKS = 8.0F;
	private static final int SIZE = ScarLayers.SIZE;
	private static final int[] FORWARD_NEIGHBOURS = {1, SIZE - 1, SIZE, SIZE + 1};
	private static final int CELLS = SIZE * SIZE;
	private static final float CLOSE_FLASH_TICKS = 14.0F;

	@Nullable
	private static ResourceLocation cachedScar;
	@Nullable
	private static ScarRecipe cachedRecipe;

	private ScarCarveRenderer() {
	}

	/** One client tick: a fresh cut wells up, a stray bleeds, and a kept layer sends off pale motes. */
	static void tick(Minecraft mc) {
		Vec3 brain = ScarCarveView.brain();
		if (!ScarCarveView.over() || brain == null || mc.level == null) return;
		ScarRecipe recipe = recipe(mc, ScarCarveClientData.scarId());
		if (recipe == null) return;
		ScarLayers layers = recipe.layers();
		int kept = ScarCarveClientData.carvedLayers();
		boolean closedNow = ScarCarveClientData.layerClosedAge() == 1L;
		boolean freshEmitted = false;
		for (int cell = 0; cell < CELLS; cell++) {
			boolean fresh = !closedNow && !freshEmitted && ScarCarveClientData.cutAge(cell) == 1L
					&& (ScarCarveClientData.opened() & (1L << cell)) != 0L;
			boolean stray = ScarCarveClientData.strayAge(cell) == 1L;
			boolean closing = closedNow && layers.layerAt(cell) == kept;
			if (!fresh && !stray && !closing) continue;
			Vec3 at = brain.add(ScarCarveView.gridPoint(centre(cell % SIZE), centre(cell / SIZE), 0.025D));
			var data = closing ? HemoParticleData.glow(CLOSE_CELL) : HemoParticleData.bloodCell(STRAY_CELL);
			mc.level.addParticle(data, at.x, at.y, at.z, 0.0D, closing ? 0.05D : 0.022D, 0.0D);
			freshEmitted |= fresh;
		}
	}

	public static void render(PoseStack poseStack, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		Vec3 brain = ScarCarveView.brain();
		if (!ScarCarveView.out() || brain == null || mc.level == null) return;
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 cam = camera.getPosition();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		float time = AnimationTime.gameTime(mc.level, partialTick);

		poseStack.pushPose();
		poseStack.translate(brain.x - cam.x, brain.y - cam.y, brain.z - cam.z);
		drawCortex(poseStack, buffers.getBuffer(CORTEX), ScarCarveView.emerged(partialTick));
		buffers.endBatch(CORTEX);

		ScarRecipe recipe = recipe(mc, ScarCarveClientData.scarId());
		if (recipe != null && ScarCarveClientData.isActive()) {
			// the grid comes up as the view arrives over the crown
			float reveal = HemoEasing.smoothstep(0.82F, 1.0F, ScarCarveView.progress(partialTick));
			int temper = temperColor(recipe);
			Matrix4f pose = poseStack.last().pose();
			VertexConsumer glow = buffers.getBuffer(GLOW);
			ScarLayers layers = recipe.layers();
			int kept = Math.min(ScarCarveClientData.carvedLayers(), layers.count());
			long cut = (ScarCarveClientData.opened() & layers.mask(kept + 1)) | layersThrough(layers, kept);
			drawGrid(glow, pose, layers, temper, time, reveal, kept, cut);
			buffers.endBatch(GLOW);
			HemoRenderTypes.beginIchorianSigilGouge(time);
			drawIncisions(buffers, pose, layers, temper, kept, cut, reveal, partialTick);
			if (ScarCarveView.over()) drawBlade(poseStack, buffers, camera, mc, partialTick, time);
			ScarCarveOffering.draw(poseStack, buffers, camera, mc, recipe, kept, time, partialTick, reveal);
		} else {
			drawKeptScar(mc, buffers, poseStack, camera, partialTick, time);
		}
		poseStack.popPose();
	}

	// ---------------------------------------------------------------- the cortex

	/**
	 * The brain, {@code emerged} of the way up out of the void's dark: seen from the Chamber through the crack it is a
	 * dim crimson shape deep inside, and it comes up to its own colour as the view flies in to it.
	 */
	private static void drawCortex(PoseStack poseStack, VertexConsumer consumer, float emerged) {
		BakedModel model = ScarCarveBrain.model();
		if (model == null) return;
		PoseStack.Pose pose = poseStack.last();
		float red = HemoEasing.lerp(0.53F, 1.0F, emerged);
		float green = HemoEasing.lerp(0.24F, 0.9F, emerged);
		float blue = HemoEasing.lerp(0.33F, 0.9F, emerged);
		RandomSource random = RandomSource.create(42L);
		for (Direction direction : Direction.values()) {
			random.setSeed(42L);
			for (BakedQuad quad : model.getQuads(null, direction, random, ModelData.EMPTY, null)) {
				consumer.putBulkData(pose, quad, red, green, blue, 1.0F, LightTexture.FULL_BRIGHT,
						OverlayTexture.NO_OVERLAY);
			}
		}
		random.setSeed(42L);
		for (BakedQuad quad : model.getQuads(null, null, random, ModelData.EMPTY, null)) {
			consumer.putBulkData(pose, quad, red, green, blue, 1.0F, LightTexture.FULL_BRIGHT,
					OverlayTexture.NO_OVERLAY);
		}
	}

	// ---------------------------------------------------------------- the grid

	private static void drawGrid(VertexConsumer glow, Matrix4f pose, ScarLayers layers, int temper, float time,
			float reveal, int kept, long cut) {
		if (reveal <= 0.0F) return;
		int current = kept + 1;
		float pulse = 0.5F + 0.5F * Mth.sin(time * 0.16F);

		frame(glow, pose, reveal);
		for (int cell = 0; cell < CELLS; cell++) {
			int layer = layers.layerAt(cell);
			float u = (cell % SIZE) / (float) SIZE, v = (cell / SIZE) / (float) SIZE;
			float u1 = u + 1.0F / SIZE, v1 = v + 1.0F / SIZE;
			cell(glow, pose, u, v, u1, v1, CELL_GAP, 0.0D, GROUND, 0.24F * reveal);
			if (layer > 0 && (cut & (1L << cell)) == 0L) {
				int tint = ScarCarvingRules.tint(layer, layers.count(), temper);
				float opacity = layer == current ? 0.29F + 0.13F * pulse : 0.09F;
				cell(glow, pose, u, v, u1, v1, CELL_GAP, 0.004D, tint, opacity * reveal);
			}
		}
	}

	/** A finished scar stays on the tissue while the camera pulls back. */
	private static void drawKeptScar(Minecraft mc, MultiBufferSource.BufferSource buffers, PoseStack pose, Camera camera,
			float partialTick, float time) {
		ScarCarveClientData.KeptScar closed = ScarCarveClientData.closed();
		float reveal = HemoEasing.smoothstep(0.74F, 0.99F, ScarCarveView.progress(partialTick));
		if (closed == null || reveal <= 0.0F) return;
		ScarRecipe recipe = recipe(mc, closed.scarId());
		if (recipe == null || closed.layers() != recipe.layers().count()) return;
		ScarLayers layers = recipe.layers();
		HemoRenderTypes.beginIchorianSigilGouge(time);
		drawIncisions(buffers, pose.last().pose(), layers, temperColor(recipe), closed.layers(),
				layersThrough(layers, closed.layers()), reveal, partialTick);
		ScarCarveOffering.draw(pose, buffers, camera, mc, recipe, closed.layers(), time, partialTick, reveal);
	}

	static long cuttableCells(Minecraft mc) {
		ScarRecipe recipe = recipe(mc, ScarCarveClientData.scarId());
		return recipe == null ? 0L : layersThrough(recipe.layers(), ScarCarveClientData.layer());
	}

	private static long layersThrough(ScarLayers layers, int last) {
		long mask = 0L;
		for (int layer = 1; layer <= Math.min(last, layers.count()); layer++) mask |= layers.mask(layer);
		return mask;
	}

	private static void drawIncisions(MultiBufferSource.BufferSource buffers, Matrix4f pose, ScarLayers layers, int temper, int kept,
			long cut, float reveal, float partialTick) {
		if (reveal <= 0.0F) return;
		VertexConsumer consumer = buffers.getBuffer(GOUGE);
		List<IncisionLight> lighting = new ArrayList<>();
		long[] links = incisionLinks(ScarCarveView.stroke(), cut);
		for (int cell = 0; cell < CELLS; cell++) {
			long bit = 1L << cell;
			float u = centre(cell % SIZE), v = centre(cell / SIZE);
			double lean = (cell & 1) == 0 ? 0.037D : -0.037D;
			if ((cut & bit) == 0L) {
				stray(consumer, pose, cell, u, v, lean, reveal);
				continue;
			}
			int layer = layers.layerAt(cell);
			int tint = ScarCarvingRules.tint(layer, layers.count(), temper);
			float fresh = freshCut(cell, layer, kept);
			float charge = ScarCarveOffering.glow(layer, partialTick);
			if (links[cell] == 0L) {
				chargedIncision(consumer, pose, u - lean, v - 0.040D, u + lean, v + 0.040D,
						null, null, true, true, tint, reveal, cell, fresh, charge, lighting);
			}
			for (long neighbours = links[cell]; neighbours != 0L; neighbours &= neighbours - 1L) {
				int next = Long.numberOfTrailingZeros(neighbours);
				if (next <= cell) continue;
				float nextU = centre(next % SIZE), nextV = centre(next / SIZE);
				boolean startTip = Long.bitCount(links[cell]) == 1, endTip = Long.bitCount(links[next]) == 1;
				int nextLayer = layers.layerAt(next);
				float nextCharge = ScarCarveOffering.glow(nextLayer, partialTick);
				float heat = Math.max(fresh, freshCut(next, nextLayer, kept));
				int linkTint = nextCharge > charge ? ScarCarvingRules.tint(nextLayer, layers.count(), temper) : tint;
				float linkCharge = Math.max(charge, nextCharge);
				chargedIncision(consumer, pose, u, v, nextU, nextV, mitreArm(cell, links[cell] & ~(1L << next)),
						mitreArm(next, links[next] & ~(1L << cell)), startTip, endTip, linkTint, reveal, cell * 31 + next,
						heat, linkCharge, lighting);
			}
		}
		buffers.endBatch(GOUGE);
		if (!lighting.isEmpty()) {
			VertexConsumer light = buffers.getBuffer(TISSUE_LIGHT);
			for (IncisionLight spill : lighting) {
				IchorianSigilGougeRenderer.drawLight(light, pose, spill.sections(), CORTEX_SURFACE,
						spill.startArm(), spill.endArm(), spill.startTip(), spill.endTip(), spill.tint(), spill.strength());
			}
			buffers.endBatch(TISSUE_LIGHT);
		}
	}

	/** At a two-way bend, the other link is the arm the shared gouge renderer bisects. */
	@Nullable
	private static double[] mitreArm(int node, long others) {
		if (Long.bitCount(others) != 1) return null;
		int other = Long.numberOfTrailingZeros(others);
		int x = other % SIZE - node % SIZE, z = other / SIZE - node / SIZE;
		double length = Math.hypot(x, z);
		return new double[] {x / length, z / length};
	}

	private static long[] incisionLinks(ScarCarveStroke path, long cut) {
		long[] links = new long[CELLS];
		for (long cells = cut; cells != 0L; cells &= cells - 1L) {
			int cell = Long.numberOfTrailingZeros(cells);
			for (int offset : FORWARD_NEIGHBOURS) {
				int next = cell + offset;
				if (next >= CELLS || Math.abs(next % SIZE - cell % SIZE) > 1 || !path.connects(cell, next, cut)) continue;
				links[cell] |= 1L << next;
				links[next] |= 1L << cell;
			}
		}
		return links;
	}

	private static float freshCut(int cell, int layer, int kept) {
		if (layer == kept) {
			return 1.0F - Math.min(1.0F, ScarCarveClientData.layerClosedAge() / CLOSE_FLASH_TICKS);
		}
		if (layer < kept) return 0.0F;
		return 1.0F - Math.min(1.0F, ScarCarveClientData.cutAge(cell) / FLASH_TICKS);
	}

	/** A missed cell bleeds briefly and closes over. */
	private static void stray(VertexConsumer consumer, Matrix4f pose, int cell, float u, float v, double lean,
			float reveal) {
		long age = ScarCarveClientData.strayAge(cell);
		if (age < 0L || age >= ScarCarvingRules.STRAY_CLOSE_TICKS) return;
		float open = 1.0F - HemoEasing.easeOutCubic(age / (float) ScarCarvingRules.STRAY_CLOSE_TICKS);
		float flash = 1.0F - Math.min(1.0F, age / FLASH_TICKS);
		incision(consumer, pose, u - lean * open, v - 0.050D * open, u + lean * open, v + 0.050D * open,
				null, null, true, true, woundStyle(BLOOD, reveal * Mth.sqrt(open), cell, 0.0F), flash);
	}

	private static IchorianSigilGougeRenderer.Style woundStyle(int tint, float reveal, int seed, float charge) {
		float colour = 0.20F + charge * 0.73F;
		var blood = new IchorianSigilRenderPalette.Color(
				Mth.lerp(colour, 0.72F, (tint >> 16 & 0xFF) / 255.0F),
				Mth.lerp(colour, 0.16F, (tint >> 8 & 0xFF) / 255.0F),
				Mth.lerp(colour, 0.28F, (tint & 0xFF) / 255.0F));
		float noise = Mth.sin(seed * 12.9898F);
		return new IchorianSigilGougeRenderer.Style(blood, reveal, 1.0F, 0.56F, 0.0F, noise);
	}

	private record IncisionLight(List<IchorianSigilGougeGeometry.Cross> sections, @Nullable double[] startArm,
			@Nullable double[] endArm, boolean startTip, boolean endTip, int tint, float strength) {}

	private static void chargedIncision(VertexConsumer consumer, Matrix4f pose, double u0, double v0, double u1, double v1,
			@Nullable double[] startArm, @Nullable double[] endArm, boolean startTip, boolean endTip,
			int tint, float reveal, int seed, float fresh, float charge, List<IncisionLight> lighting) {
		var sections = incision(consumer, pose, u0, v0, u1, v1, startArm, endArm, startTip, endTip,
				woundStyle(tint, reveal, seed, charge), Math.max(fresh, charge * 0.76F));
		if (charge > 0.005F) {
			lighting.add(new IncisionLight(sections, startArm, endArm, startTip, endTip, tint, charge * reveal * 0.60F));
		}
	}

	/** Sample the rite's strip in its own units, then fit it to the crown at carving scale. */
	private static List<IchorianSigilGougeGeometry.Cross> incision(VertexConsumer consumer, Matrix4f pose, double u0, double v0, double u1, double v1,
			@Nullable double[] startArm, @Nullable double[] endArm, boolean startTip, boolean endTip,
			IchorianSigilGougeRenderer.Style style, float fresh) {
		double units = ScarCarveView.GRID / GOUGE_SCALE;
		var sections = IchorianSigilGougeGeometry.strip((u0 - 0.5D) * units, 0.0D, (v0 - 0.5D) * units,
				(u1 - 0.5D) * units, 0.0D, (v1 - 0.5D) * units);
		IchorianSigilGougeRenderer.draw(consumer, pose, sections, CORTEX_SURFACE, startArm, endArm, startTip, endTip,
				style, ignored -> 0.23F + 0.48F * fresh);
		return sections;
	}

	/** A thin bone frame round the grid. */
	private static void frame(VertexConsumer glow, Matrix4f pose, float reveal) {
		float w = 0.012F;
		float alpha = 0.45F * reveal;
		strip(glow, pose, -w, -w, 1.0F + w, 0.0F, alpha);
		strip(glow, pose, -w, 1.0F, 1.0F + w, 1.0F + w, alpha);
		strip(glow, pose, -w, 0.0F, 0.0F, 1.0F, alpha);
		strip(glow, pose, 1.0F, 0.0F, 1.0F + w, 1.0F, alpha);
	}

	private static void strip(VertexConsumer glow, Matrix4f pose, float u0, float v0, float u1, float v1, float alpha) {
		surface(glow, pose, u0, v0, u1, v1, 0.002D, BONE, alpha, 4);
	}

	/** A cell's tile inset by {@code inset} of its side (0..0.5), {@code lift} blocks over the grid. */
	private static void cell(VertexConsumer glow, Matrix4f pose, float u0, float v0, float u1, float v1, float inset,
			double lift, int rgb, float alpha) {
		if (alpha <= 0.004F) return;
		float side = (u1 - u0) * inset;
		surface(glow, pose, u0 + side, v0 + side, u1 - side, v1 - side, lift, rgb, alpha, 2);
	}

	/** A patch of the grid laid on the crown, split {@code steps} times each way so it follows the curve. */
	private static void surface(VertexConsumer glow, Matrix4f pose, float u0, float v0, float u1, float v1, double lift,
			int rgb, float alpha, int steps) {
		int r = rgb >> 16 & 0xFF, g = rgb >> 8 & 0xFF, b = rgb & 0xFF, a = (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F);
		for (int i = 0; i < steps; i++) {
			float ua = Mth.lerp(i / (float) steps, u0, u1), ub = Mth.lerp((i + 1) / (float) steps, u0, u1);
			for (int j = 0; j < steps; j++) {
				float va = Mth.lerp(j / (float) steps, v0, v1), vb = Mth.lerp((j + 1) / (float) steps, v0, v1);
				vertex(glow, pose, ScarCarveView.gridPoint(ua, va, lift), r, g, b, a);
				vertex(glow, pose, ScarCarveView.gridPoint(ua, vb, lift), r, g, b, a);
				vertex(glow, pose, ScarCarveView.gridPoint(ub, vb, lift), r, g, b, a);
				vertex(glow, pose, ScarCarveView.gridPoint(ub, va, lift), r, g, b, a);
			}
		}
	}

	// ---------------------------------------------------------------- the blade

	private static void drawBlade(PoseStack poseStack, MultiBufferSource.BufferSource buffers, Camera camera,
			Minecraft mc, float partialTick, float time) {
		LocalPlayer player = mc.player;
		if (player == null) return;
		ItemStack scalpel = player.getMainHandItem();
		if (!(scalpel.getItem() instanceof VivianiteScalpelItem)) return;
		float[] tip = ScarCarveView.tip(player.getViewYRot(partialTick), player.getViewXRot(partialTick));
		float pressure = ScarCarveView.bladePressure(partialTick);
		Vec3 point = ScarCarveView.gridPoint(tip[0], tip[1], Mth.lerp(pressure, 0.14D, 0.018D));
		if (pressure > 0.5F) {
			HemoRenderTypes.beginIchorianSigilGouge(time);
			incision(buffers.getBuffer(GOUGE), poseStack.last().pose(), tip[0] - 0.024D, tip[1] + 0.022D,
					tip[0] + 0.022D, tip[1] - 0.021D, null, null, true, true, woundStyle(BLOOD, pressure, 0, 0.0F), pressure);
			buffers.endBatch(GOUGE);
		}
		poseStack.pushPose();
		poseStack.translate(point.x, point.y, point.z);
		poseStack.mulPose(camera.rotation());
		poseStack.mulPose(Axis.ZP.rotationDegrees(183.0F + pressure * 9.0F));
		poseStack.mulPose(Axis.YP.rotationDegrees(-16.0F + pressure * 10.0F));
		poseStack.scale(0.53F, 0.53F, 0.53F);
		// The item is centred by the item renderer. Move its upper-right blade point onto the contact point.
		poseStack.translate(-7.0D / 16.0D, -7.0D / 16.0D, 0.0D);
		mc.getItemRenderer().renderStatic(scalpel, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY, poseStack, buffers, mc.level, 0);
		poseStack.popPose();
		buffers.endBatch();
	}

	private static void vertex(VertexConsumer glow, Matrix4f pose, Vec3 p, int r, int g, int b, int a) {
		glow.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(r, g, b, a);
	}

	// ---------------------------------------------------------------- the offering

	// ---------------------------------------------------------------- the scar

	@Nullable
	private static ScarRecipe recipe(Minecraft mc, @Nullable ResourceLocation scar) {
		if (scar == null || mc.level == null) return null;
		if (!scar.equals(cachedScar)) {
			cachedScar = scar;
			cachedRecipe = ItemScarPattern.getRecipeForScarId(scar, mc.level);
		}
		return cachedRecipe;
	}

	/** The scar's Temper colour, which tints its first layer. */
	private static int temperColor(ScarRecipe recipe) {
		ItemStack result = recipe.getResultItem();
		if (result == null || !(result.getItem() instanceof ItemScar scar)) return FALLBACK_TEMPER;
		EnumBloodTemper temper = scar.getScarDefinition().getAssignedTemper();
		if (temper == null) return FALLBACK_TEMPER;
		ParticleColor color = temper.getColor();
		return ((int) color.getRed() << 16) | ((int) color.getGreen() << 8) | (int) color.getBlue();
	}

	private static float centre(int index) {
		return (index + 0.5F) / SIZE;
	}

	/** Clears the recipe cache, for a resource reload or a logout. */
	public static void clearCaches() {
		cachedScar = null;
		cachedRecipe = null;
	}
}
