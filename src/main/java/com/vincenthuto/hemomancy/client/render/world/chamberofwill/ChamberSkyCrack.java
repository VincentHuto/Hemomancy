package com.vincenthuto.hemomancy.client.render.world.chamberofwill;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.vincenthuto.hemomancy.client.data.CardinalRiteStaffPlantingClientState;
import com.vincenthuto.hemomancy.client.data.ChamberOfWillClientData;
import com.vincenthuto.hemomancy.client.event.CardinalRiteImpactClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.encounter.carve.ChamberCrackRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.Random;

/**
 * The tear the Mind Spike leaves in a player's own Chamber sky (scar carving, 2026-11-29): one jagged gash at
 * {@link ChamberCrackRules#YAW} / {@link ChamberCrackRules#PITCH}, beyond the Arbor as seen from the gate. It is drawn
 * over every ordinary sky theme after the theme's own sky, never inside one, and only while
 * {@link ChamberSkyThemeRegistry#showsCrack()} allows it.
 *
 * <p>Four looks: the tear (when the room's {@code skyCracked} fact turns true, with a camera shake), the resting
 * crack, the open cut {@link #open(float)} widens while a carve is opened, and the seal (when the fact turns false:
 * the owner hid the crack). The seal is a whip stitch: one needle laces a single deep purple and black thread from
 * one end of the open gash to the other, then the thread is hauled and the lips are drawn shut along it, and the hot
 * seam cools as the thread dissolves. A crack opened again after that finds the stitching there and rips through it,
 * hard: the thread surfaces and strains, every stitch bursts as the rip passes, and the ends whip back and dissolve.
 * The Spike's first tear has no thread: nothing was ever stitched. Back to front: a crimson bloom,
 * the dark gash with the void's crimson showing through as it opens, a seething crimson rim on the theme's own noise
 * tile, a thin hot-pale lip, short side fractures and a few fine motes off the lips. Immediate-mode sky drawing on the
 * vanilla position shaders, as every Chamber sky layer is; no render type is built.
 */
public final class ChamberSkyCrack {
	/** Distance of the crack's plane from the eye, inside the shared sky layers (the sky box is 128). */
	private static final float DISTANCE = 100.0F;
	/**
	 * Length of the gash across the sky (about 53 degrees wide at {@link #DISTANCE}); a change here changes
	 * {@link ChamberCrackRules#HALF_SPAN_DEGREES} with it.
	 */
	private static final float SPAN = 100.0F;
	/** Half the gash's width at rest, at its widest. */
	private static final float REST_HALF_WIDTH = 2.6F;
	/** How much an open cut adds, in multiples of the resting width. */
	private static final float OPEN_WIDENING = 3.4F;
	/** The crack leans a little off level, so it reads as torn rather than ruled; the aim test reads the same lean. */
	private static final float ROLL_DEGREES = ChamberCrackRules.ROLL_DEGREES;
	private static final int NODES = 33;
	private static final long SEED = 0x5CA4C8L;

	/** The tear's timeline, in ticks: strain (a hot point), rip (the fronts run out), then the heat settles. */
	private static final float STRAIN_END = 5.0F;
	private static final float RIP_END = 30.0F;
	private static final float GAPE_PEAK = 12.0F;
	private static final float GAPE_HELD = 18.0F;
	private static final float GAPE_SETTLED = 42.0F;
	private static final float TEAR_TICKS = 50.0F;
	private static final float GAPE = 0.8F;
	private static final int SHAKE_TICKS = 28;
	/** A hidden crack opening again: a fifth of the Spike's shake, for half as long. */
	private static final float REOPEN_SHAKE = 0.2F;
	private static final int REOPEN_SHAKE_TICKS = 14;
	/**
	 * The seal's timeline, in ticks: the whip stitch runs from one end of the open gash to the other, the thread is
	 * hauled and the lips close along it, then the seam cools and the thread dissolves.
	 */
	private static final float SEAL_STITCH_END = 30.0F;
	private static final float SEAL_HAUL_END = 42.0F;
	private static final float SEAL_TICKS = 62.0F;

	/**
	 * The whip stitch: one thread, deep purple with a black body, laced over the gash at every other node. Each
	 * stitch crosses the front from the upper lip to the lower, slanted the way the needle travels, then passes
	 * behind to the upper lip of the next.
	 */
	private static final int STITCHES = (NODES - 1) / 2;
	/** How far past a lip the thread bites while it is laced loose, and once it is hauled tight. */
	private static final float STITCH_LOOSE = 3.6F;
	private static final float STITCH_TIGHT = 2.3F;
	private static final float STITCH_SLANT = 1.9F;
	/** The share of each stitch's turn spent crossing the front; the rest is the pass behind to the next. */
	private static final float FRONT_SHARE = 0.55F;
	/** How many straight pieces a run of thread is drawn in, and how far it rounds each bite (0 is a sharp corner). */
	private static final int THREAD_STEPS = 8;
	private static final float THREAD_ROUNDING = 0.5F;
	/**
	 * A pass behind is seen only through the open gash, fainter and finer than a stitch across the front; where the
	 * lips are shut it lies behind the sky and does not show, so shut stitching reads as a row of slanted stitches.
	 */
	private static final float BEHIND_STRENGTH = 0.4F;
	/** How far apart the lips must stand for a pass behind to show at its full strength. */
	private static final float BEHIND_GAP = 1.6F;
	/** The bow a stitch keeps even hauled tight, so it lies over the seam as a loop of thread and not a ruled line. */
	private static final float STITCH_BOW = 0.5F;
	/** How much finer a stitch runs at the bites it goes into than over its middle. */
	private static final float STITCH_BELLY = 0.5F;
	private static final float BEHIND_GAUGE = 0.5F;
	/** A stitched crack opening again rips this much faster than the Spike's tear, and gapes this much wider. */
	private static final float RIP_HASTE = 1.6F;
	private static final float SUTURED_GAPE = 1.9F;
	/** Ticks a burst stitch's ends and scraps take to whip away and dissolve. */
	private static final float SNAP_TICKS = 16.0F;
	private static final int THREAD_R = 74, THREAD_G = 12, THREAD_B = 108;
	private static final int CORE_R = 6, CORE_G = 2, CORE_B = 10;
	private static final int SHEEN_R = 132, SHEEN_G = 52, SHEEN_B = 172;
	/** A crack already standing when the room's state first arrives is shown resting, not torn again. */
	private static final double ARM_TICKS = 40.0D;

	private static final int HOT_R = 255, HOT_G = 210, HOT_B = 196;
	private static final int CLOT_R = 122, CLOT_G = 16, CLOT_B = 32;
	private static final int GLOW_R = 200, GLOW_G = 22, GLOW_B = 44;

	private static final float[] T = new float[NODES];
	private static final float[] CENTER = new float[NODES];
	private static final float[] TOP = new float[NODES];
	private static final float[] BOTTOM = new float[NODES];
	/** Side fractures: node, side (+1 above, -1 below), lean (radians off the outward normal), length, kink. */
	private static final int[] SPUR_NODE = {5, 9, 12, 16, 20, 23, 27};
	private static final float[] SPUR_SIDE = {1, -1, 1, -1, 1, -1, 1};
	private static final float[] SPUR_LEAN = new float[SPUR_NODE.length];
	private static final float[] SPUR_LENGTH = new float[SPUR_NODE.length];
	private static final float[] SPUR_KINK = new float[SPUR_NODE.length];
	private static final int MOTES = 14;
	private static final int[] MOTE_NODE = new int[MOTES];
	private static final float[] MOTE_SIDE = new float[MOTES];
	private static final float[] MOTE_PHASE = new float[MOTES];

	/** The crack's frame in sky space: centre, along the gash, across it. Set by {@link #frame} before each draw. */
	private static float CX, CY, CZ, AX, AY, AZ, UX, UY, UZ;
	/** Where the crack rests in the sky: {@link ChamberCrackRules}' direction. */
	private static final float REST_X, REST_Y, REST_Z;

	/**
	 * The carve's flight through the crack. While one is set and answers, the crack is drawn where it says: aimed
	 * along {x, y, z} (the way from the camera to what lies inside it), its plane brought to {@code near} of its
	 * resting distance so it swells as the view flies at it, and thinned by {@code veil} (1 whole, 0 gone) once the
	 * view has passed its mouth.
	 */
	@FunctionalInterface
	public interface Flight {
		/** {x, y, z, near, veil}, or null when the crack should rest where it always is. */
		@javax.annotation.Nullable
		float[] at(float partialTick);
	}

	@javax.annotation.Nullable
	private static Flight flight;

	static {
		Random random = new Random(SEED);
		for (int i = 0; i < NODES; i++) {
			float t = i / (float) (NODES - 1);
			if (i > 0 && i < NODES - 1) t += (random.nextFloat() - 0.5F) * 0.6F / (NODES - 1);
			T[i] = t;
			float body = Mth.sin(t * Mth.PI);
			float zig = (i % 2 == 0 ? 1.0F : -1.0F) * (0.5F + random.nextFloat() * 1.3F) * body;
			CENTER[i] = Mth.sin(t * Mth.PI * 1.6F + 0.4F) * 3.2F + zig;
			TOP[i] = tooth(random, i);
			BOTTOM[i] = tooth(random, i);
		}
		for (int s = 0; s < SPUR_NODE.length; s++) {
			SPUR_LEAN[s] = (random.nextFloat() - 0.5F) * 1.5F;
			SPUR_LENGTH[s] = 4.0F + random.nextFloat() * 5.0F;
			SPUR_KINK[s] = (random.nextFloat() - 0.5F) * 1.6F;
		}
		for (int m = 0; m < MOTES; m++) {
			MOTE_NODE[m] = 3 + random.nextInt(NODES - 6);
			MOTE_SIDE[m] = random.nextBoolean() ? 1.0F : -1.0F;
			MOTE_PHASE[m] = random.nextFloat();
		}

		float yaw = ChamberCrackRules.YAW * Mth.DEG_TO_RAD;
		float pitch = ChamberCrackRules.PITCH * Mth.DEG_TO_RAD;
		REST_X = -Mth.sin(yaw) * Mth.cos(pitch);
		REST_Y = -Mth.sin(pitch);
		REST_Z = Mth.cos(yaw) * Mth.cos(pitch);
		frame(REST_X, REST_Y, REST_Z, DISTANCE);
	}

	/** Sets the crack's frame: its centre {@code distance} out along the unit direction (fx, fy, fz), leaning as it does. */
	private static void frame(float fx, float fy, float fz, float distance) {
		// Right of the look (forward x world up), then the look's own up (right x forward).
		float rx = -fz, rz = fx;
		float rl = Math.max(1.0E-4F, Mth.sqrt(rx * rx + rz * rz));
		rx /= rl;
		rz /= rl;
		float ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
		float roll = ROLL_DEGREES * Mth.DEG_TO_RAD;
		float cos = Mth.cos(roll), sin = Mth.sin(roll);
		CX = fx * distance;
		CY = fy * distance;
		CZ = fz * distance;
		AX = rx * cos + ux * sin;
		AY = uy * sin;
		AZ = rz * cos + uz * sin;
		UX = -rx * sin + ux * cos;
		UY = uy * cos;
		UZ = -rz * sin + uz * cos;
	}

	private static ClientLevel seenLevel;
	private static double armedAt;
	private static boolean lastCracked;
	/** Game time the tear began; negative when no tear is playing. */
	private static double tearStart = -1.0D;
	/** A review still's frozen tear age in ticks; negative when the tear runs on the clock. */
	private static float heldTearAge = -1.0F;
	/** Game time the seal began; negative when no seal is playing. */
	private static double sealStart = -1.0D;
	/** A review still's frozen seal age in ticks; negative when the seal runs on the clock. */
	private static float heldSealAge = -1.0F;
	/** Whether the tear now playing rips through sutures: every tear but the Spike's first. */
	private static boolean tearSutured;
	private static boolean heldSutured;
	private static float openAmount;

	private ChamberSkyCrack() {
	}

	/** How open the cut is: 0 resting, 1 open. The carve's view drives it. */
	public static void open(float amount) {
		openAmount = HemoEasing.clamp01(amount);
	}

	/** The carve's flight through the crack, or null when none is under way. */
	public static void flight(@javax.annotation.Nullable Flight through) {
		flight = through;
	}

	/** Plays the tear from its first tick with the Spike's full shake, as the crack's first arrival does. */
	public static void playTear() {
		playTear(true);
	}

	/** The tear with the full shake of the Spike's blow, or the light one of a hidden crack opening again. */
	private static void playTear(boolean spikeBlow) {
		if (seenLevel == null) return;
		tearStart = AnimationTime.gameTime(seenLevel, (double) AnimationTime.partialTick());
		tearSutured = !spikeBlow;
		if (spikeBlow) CardinalRiteImpactClientEvents.start(SHAKE_TICKS, (int) SEED);
		else CardinalRiteImpactClientEvents.start(REOPEN_SHAKE_TICKS, (int) SEED, REOPEN_SHAKE);
	}

	/** The first tear is the one the Mind Spike's blow makes: its owner is still mid-plant when the sky gives. */
	private static boolean spikeBlow() {
		return CardinalRiteStaffPlantingClientState.isAnimating(Minecraft.getInstance().player);
	}

	/** Review stills: freezes the tear at {@code progress} (0..1) of its timeline; a negative value lets it go. */
	public static void holdTear(float progress) {
		heldTearAge = progress < 0.0F ? -1.0F : HemoEasing.clamp01(progress) * TEAR_TICKS;
		heldSutured = false;
	}

	/** Review stills: as {@link #holdTear}, for a hidden crack opening again, tearing through its sutures. */
	public static void holdSuturedTear(float progress) {
		holdTear(progress);
		heldSutured = progress >= 0.0F;
	}

	/** Review stills: freezes the seal at {@code progress} (0..1) of its timeline; a negative value lets it go. */
	public static void holdSeal(float progress) {
		heldSealAge = progress < 0.0F ? -1.0F : HemoEasing.clamp01(progress) * SEAL_TICKS;
	}

	/** Called after the active theme has drawn its sky. Watches the cracked fact every frame, draws when shown. */
	public static void render(ChamberThemeRenderContext context) {
		ClientLevel level = context.level();
		double now = AnimationTime.gameTime(level, (double) context.partialTick());
		boolean cracked = ChamberOfWillClientData.skyCracked();
		if (level != seenLevel) {
			seenLevel = level;
			armedAt = now + ARM_TICKS;
			lastCracked = cracked;
			tearStart = -1.0D;
			sealStart = -1.0D;
		} else if (cracked != lastCracked) {
			lastCracked = cracked;
			if (cracked) {
				sealStart = -1.0D;
				if (now >= armedAt) playTear(spikeBlow());
			} else {
				tearStart = -1.0D;
				// a crack that leaves a sky the player is looking at seals shut; one that was never shown just goes
				if (now >= armedAt && ChamberSkyThemeRegistry.showsCrack()) sealStart = now;
			}
		}

		float seal;
		if (heldSealAge >= 0.0F) {
			seal = heldSealAge;
		} else if (sealStart >= 0.0D && now - sealStart < SEAL_TICKS) {
			seal = (float) (now - sealStart);
		} else {
			sealStart = -1.0D;
			seal = -1.0F;
		}
		boolean sealing = seal >= 0.0F;
		if ((!cracked && !sealing) || !ChamberSkyThemeRegistry.showsCrack()) return;

		float age;
		if (sealing) {
			age = -1.0F;
		} else if (heldTearAge >= 0.0F) {
			age = heldTearAge;
		} else if (tearStart >= 0.0D && now - tearStart < TEAR_TICKS) {
			age = (float) (now - tearStart);
		} else {
			tearStart = -1.0D;
			age = -1.0F;
		}
		float veil = 1.0F;
		float[] aim = flight == null ? null : flight.at(context.partialTick());
		if (aim != null) {
			frame(aim[0], aim[1], aim[2], DISTANCE * aim[3]);
			veil = aim[4];
		} else {
			frame(REST_X, REST_Y, REST_Z, DISTANCE);
		}
		if (veil <= 0.0F) return;
		draw(context, (float) (now % 24000.0D), age, seal, heldTearAge >= 0.0F ? heldSutured : tearSutured, veil);
	}

	private static void draw(ChamberThemeRenderContext context, float time, float tearAge, float sealAge,
							 boolean sutured, float veil) {
		boolean tearing = tearAge >= 0.0F;
		boolean sealing = sealAge >= 0.0F;
		boolean ripping = tearing && sutured;
		// a stitched crack rips faster than the Spike's first tear
		float ripAge = ripping ? STRAIN_END + (tearAge - STRAIN_END) * RIP_HASTE : tearAge;
		float reveal = tearing ? reveal(ripAge) : 1.0F;
		float heat = sealing ? sealHeat(sealAge) : tearing ? heat(tearAge) : 0.0F;
		float gape = tearing ? HemoEasing.window(tearAge, STRAIN_END, GAPE_PEAK, GAPE_HELD, GAPE_SETTLED) * GAPE
				* (ripping ? SUTURED_GAPE : 1.0F) : 0.0F;
		// a sealing crack is never the open cut: the carve cannot be open on a crack that is going
		float open = sealing ? 0.0F : openAmount;
		// the seal: the thread is hauled from the needle's far end, and the lips close back along it toward the first
		// stitch; once shut, what is left of the lips is the hot seam, which cools away
		float haul = sealing ? HemoEasing.ramp(sealAge, SEAL_STITCH_END, SEAL_HAUL_END) : 0.0F;
		float cooled = sealing ? HemoEasing.smoothstep(SEAL_HAUL_END, SEAL_TICKS - 6.0F, sealAge) : 0.0F;
		float beat = (float) Math.pow(Math.max(0.0F, Mth.sin(time * 0.11F)), 4.0D);
		float widthScale = (1.0F + gape + open * OPEN_WIDENING) * (1.0F + beat * 0.06F);

		float[] x = new float[NODES];
		float[] c = new float[NODES];
		float[] top = new float[NODES];
		float[] bottom = new float[NODES];
		float[] mask = new float[NODES];
		for (int i = 0; i < NODES; i++) {
			float t = T[i];
			float profile = (float) Math.pow(Math.max(0.0F, Mth.sin(t * Mth.PI)), 0.6D);
			float shut = sealing ? HemoEasing.smoothstep(HemoEasing.clamp01(haul * 1.5F - (1.0F - t) * 0.5F)) : 0.0F;
			mask[i] = sealing ? 1.0F - cooled : HemoEasing.clamp01((reveal - Math.abs(2.0F * t - 1.0F)) / 0.1F);
			float half = REST_HALF_WIDTH * profile * widthScale * mask[i] * (1.0F - shut);
			x[i] = (t - 0.5F) * SPAN;
			c[i] = CENTER[i];
			top[i] = c[i] + half * TOP[i];
			bottom[i] = c[i] - half * BOTTOM[i];
		}

		// past the mouth the crack thins away over the void's own sky; its shape is already set
		if (veil < 1.0F) for (int i = 0; i < NODES; i++) mask[i] *= veil;

		Matrix4f matrix = new Matrix4f(context.modelViewMatrix());
		Tesselator tesselator = context.tesselator();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.enableBlend();
		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.disableCull();
		RenderSystem.setShader(GameRenderer::getPositionColorShader);

		// 1. Bloom: crimson light spilling onto the sky round the gash, brighter while it tears or opens.
		additive();
		BufferBuilder buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
		float bloomAlpha = (62.0F + heat * 130.0F + open * 70.0F) * (0.88F + beat * 0.24F);
		for (int i = 0; i + 1 < NODES; i++) {
			int a0 = alpha(bloomAlpha * mask[i]);
			int a1 = alpha(bloomAlpha * mask[i + 1]);
			float reach0 = (top[i] - c[i]) * 3.0F + 6.0F * mask[i];
			float reach1 = (top[i + 1] - c[i + 1]) * 3.0F + 6.0F * mask[i + 1];
			band(buffer, matrix, x[i], c[i], c[i] + reach0, x[i + 1], c[i + 1], c[i + 1] + reach1,
					GLOW_R, GLOW_G, GLOW_B, a0, a1);
			reach0 = (c[i] - bottom[i]) * 3.0F + 6.0F * mask[i];
			reach1 = (c[i + 1] - bottom[i + 1]) * 3.0F + 6.0F * mask[i + 1];
			band(buffer, matrix, x[i], c[i], c[i] - reach0, x[i + 1], c[i + 1], c[i + 1] - reach1,
					GLOW_R, GLOW_G, GLOW_B, a0, a1);
		}
		if (tearing) flash(buffer, matrix, tearAge, ripping);
		upload(buffer);

		// 2. The gash: near black at its heart, clot-dark at its lips; the void's crimson shows as the cut opens.
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
				GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
				GlStateManager.DestFactor.ZERO);
		buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
		int heartR = (int) HemoEasing.lerp(6.0F, 92.0F, open * 0.8F);
		int heartG = (int) HemoEasing.lerp(0.0F, 6.0F, open * 0.8F);
		int heartB = (int) HemoEasing.lerp(2.0F, 22.0F, open * 0.8F);
		for (int i = 0; i + 1 < NODES; i++) {
			if (mask[i] <= 0.0F && mask[i + 1] <= 0.0F) continue;
			int lipA = alpha(244.0F * veil), heartA = alpha(250.0F * veil);
			quad(buffer, matrix, x[i], top[i], x[i + 1], top[i + 1], x[i + 1], c[i + 1], x[i], c[i],
					argb(lipA, 46, 4, 12), argb(lipA, 46, 4, 12), argb(heartA, heartR, heartG, heartB),
					argb(heartA, heartR, heartG, heartB));
			quad(buffer, matrix, x[i], c[i], x[i + 1], c[i + 1], x[i + 1], bottom[i + 1], x[i], bottom[i],
					argb(heartA, heartR, heartG, heartB), argb(heartA, heartR, heartG, heartB), argb(lipA, 46, 4, 12),
					argb(lipA, 46, 4, 12));
		}
		upload(buffer);

		// 3. The void behind it: a slow crimson swell travelling along the heart of the gash.
		additive();
		buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
		for (int i = 0; i + 1 < NODES; i++) {
			float swell0 = 0.7F + 0.3F * Mth.sin(T[i] * 9.0F - time * 0.08F);
			float swell1 = 0.7F + 0.3F * Mth.sin(T[i + 1] * 9.0F - time * 0.08F);
			float strength = 34.0F + open * 160.0F + heat * 40.0F;
			int a0 = alpha(strength * swell0 * mask[i]);
			int a1 = alpha(strength * swell1 * mask[i + 1]);
			float h0 = (top[i] - bottom[i]) * 0.3F;
			float h1 = (top[i + 1] - bottom[i + 1]) * 0.3F;
			band(buffer, matrix, x[i], c[i], c[i] + h0, x[i + 1], c[i + 1], c[i + 1] + h1, CLOT_R + 60, CLOT_G,
					CLOT_B + 6, a0, a1);
			band(buffer, matrix, x[i], c[i], c[i] - h0, x[i + 1], c[i + 1], c[i + 1] - h1, CLOT_R + 60, CLOT_G,
					CLOT_B + 6, a0, a1);
		}
		upload(buffer);

		// 4. A seething crimson rim on the theme's own noise tile, scrolling along each lip.
		RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
		RenderSystem.setShaderTexture(0, context.theme().noiseTexture());
		buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
		float rimWidth = 1.0F + heat * 1.4F + open * 0.9F;
		float rimAlpha = 150.0F + heat * 90.0F + open * 60.0F;
		float scroll = time * 0.004F;
		for (int i = 0; i + 1 < NODES; i++) {
			int a0 = alpha(rimAlpha * mask[i]);
			int a1 = alpha(rimAlpha * mask[i + 1]);
			float u0 = x[i] / 24.0F + scroll;
			float u1 = x[i + 1] / 24.0F + scroll;
			texturedBand(buffer, matrix, x[i], top[i], top[i] + rimWidth * 2.8F, x[i + 1], top[i + 1],
					top[i + 1] + rimWidth * 2.8F, u0, u1, 0.0F, 0.25F, a0, a1);
			texturedBand(buffer, matrix, x[i], bottom[i], bottom[i] - rimWidth * 2.8F, x[i + 1], bottom[i + 1],
					bottom[i + 1] - rimWidth * 2.8F, u0 + 0.5F, u1 + 0.5F, 0.5F, 0.75F, a0, a1);
		}
		upload(buffer);

		// 5. The hot lip, the side fractures, the tear's running fronts and the motes, all additive and fine.
		RenderSystem.setShader(GameRenderer::getPositionColorShader);
		buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
		float lip = 0.32F + heat * 0.5F + open * 0.28F;
		for (int i = 0; i + 1 < NODES; i++) {
			float flicker0 = 0.75F + 0.25F * Mth.sin(time * 0.9F + i * 1.7F);
			float flicker1 = 0.75F + 0.25F * Mth.sin(time * 0.9F + (i + 1) * 1.7F);
			float hot = 200.0F + heat * 55.0F;
			int a0 = alpha(hot * flicker0 * mask[i]);
			int a1 = alpha(hot * flicker1 * mask[i + 1]);
			band(buffer, matrix, x[i], top[i] - lip * 0.4F, top[i] + lip, x[i + 1], top[i + 1] - lip * 0.4F,
					top[i + 1] + lip, HOT_R, HOT_G, HOT_B, a0, a1);
			band(buffer, matrix, x[i], bottom[i] + lip * 0.4F, bottom[i] - lip, x[i + 1],
					bottom[i + 1] + lip * 0.4F, bottom[i + 1] - lip, HOT_R, HOT_G, HOT_B, a0, a1);
		}
		for (int s = 0; s < SPUR_NODE.length; s++) {
			int node = SPUR_NODE[s];
			float grow = HemoEasing.smoothstep(HemoEasing.clamp01((reveal - Math.abs(2.0F * T[node] - 1.0F)) / 0.3F));
			// the side fractures draw back in as the thread is hauled
			if (sealing) grow *= (1.0F - haul) * mask[node];
			if (grow <= 0.0F) continue;
			float rootY = SPUR_SIDE[s] > 0 ? top[node] : bottom[node];
			spur(buffer, matrix, x[node], rootY, s, grow * (1.0F + open * 0.4F), heat, time);
		}
		if (tearing && reveal < 1.0F) {
			float knot = (tearAge < STRAIN_END ? HemoEasing.ramp(tearAge, 0.0F, STRAIN_END) : heat);
			float burst = ripping ? 1.45F : 1.0F;
			for (float side : new float[] {-1.0F, 1.0F}) {
				float s = side * reveal;
				float frontX = s * SPAN * 0.5F;
				float frontY = centerAt((1.0F + s) * 0.5F);
				fan(buffer, matrix, frontX, frontY, (2.0F + knot * 4.0F) * burst, HOT_R, HOT_G, HOT_B, alpha(235.0F * knot));
				fan(buffer, matrix, frontX, frontY, (6.0F + knot * 7.0F) * burst, GLOW_R, GLOW_G, GLOW_B,
						alpha(90.0F * knot * burst));
			}
		}
		for (int m = 0; m < MOTES; m++) {
			int node = MOTE_NODE[m];
			if (mask[node] <= 0.0F) continue;
			float life = (MOTE_PHASE[m] + time * 0.012F) % 1.0F;
			float edge = MOTE_SIDE[m] > 0 ? top[node] : bottom[node];
			float moteY = edge + MOTE_SIDE[m] * (0.6F + life * 7.0F);
			float moteX = x[node] + Mth.sin(life * 5.0F + m) * 1.2F;
			int a = alpha((1.0F - life) * (160.0F + heat * 80.0F) * mask[node]);
			fan(buffer, matrix, moteX, moteY, 0.42F, HOT_R, HOT_G, HOT_B, a);
		}
		upload(buffer);

		// 6. The thread, over everything: dark cord reads against the lit lips and the hot seam behind it.
		if (sealing || ripping) {
			RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
					GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
					GlStateManager.DestFactor.ZERO);
			buffer = tesselator.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
			if (sealing) whipStitch(buffer, matrix, x, top, bottom, sealAge, haul, time);
			else ripStitches(buffer, matrix, x, top, bottom, tearAge, reveal, time);
			upload(buffer);
		}

		RenderSystem.enableCull();
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static float tooth(Random random, int node) {
		float tooth = 0.55F + random.nextFloat() * 0.8F;
		// Odd nodes notch in or bite out, so each lip is torn on its own rather than mirroring the other.
		if (node % 2 == 1) tooth *= random.nextBoolean() ? 0.6F : 1.4F;
		return tooth;
	}

	/** How far the rip has run out from the centre: 0 a point, 1 the whole gash. */
	private static float reveal(float age) {
		if (age < STRAIN_END) return 0.02F;
		return Math.max(0.02F, HemoEasing.easeOutCubic((age - STRAIN_END) / (RIP_END - STRAIN_END)));
	}

	/** White heat: rises through the strain, then cools to the resting glow by the tear's end. */
	private static float heat(float age) {
		if (age < STRAIN_END) return HemoEasing.ramp(age, 0.0F, STRAIN_END);
		return 1.0F - HemoEasing.smoothstep(STRAIN_END, TEAR_TICKS, age);
	}

	/** The seal's heat: low while the needle laces, rising as the thread is hauled, then cooling out of the shut seam. */
	private static float sealHeat(float age) {
		if (age < SEAL_STITCH_END) return 0.12F * HemoEasing.ramp(age, 0.0F, 6.0F);
		if (age < SEAL_HAUL_END) return HemoEasing.lerp(0.12F, 1.0F, HemoEasing.ramp(age, SEAL_STITCH_END, SEAL_HAUL_END));
		return 1.0F - HemoEasing.smoothstep(SEAL_HAUL_END, SEAL_TICKS - 6.0F, age);
	}

	/**
	 * The stitching's path: where the thread goes into the sky, in the order the needle makes them. Point {@code 2k}
	 * is stitch k's bite above the upper lip, point {@code 2k + 1} its bite below the lower; the thread runs through
	 * them as one smooth line, so run {@code 2k} is stitch k crossing the front and run {@code 2k + 1} is the pass
	 * behind to the next stitch.
	 */
	private static void stitchPath(float[] x, float[] top, float[] bottom, float bite, float[] cx, float[] cy) {
		for (int k = 0; k < STITCHES; k++) {
			int n = 2 * k + 1;
			cx[2 * k] = x[n] - STITCH_SLANT;
			cy[2 * k] = top[n] + bite;
			cx[2 * k + 1] = x[n] + STITCH_SLANT;
			cy[2 * k + 1] = bottom[n] - bite;
		}
	}

	/**
	 * Samples run {@code run} of the path, from its start as far as {@code upTo} (0..1), into {@code px}/{@code py}
	 * and returns how many points it wrote. The line is a spline through the path's points, so the thread rounds each
	 * bite instead of turning a corner on it; {@code sway} bows the run sideways by that much at its middle, which is
	 * the slack of a loose thread or the shudder of a strained one.
	 */
	private static int sampleRun(float[] cx, float[] cy, int run, float upTo, float sway, float[] px, float[] py) {
		int last = 2 * STITCHES - 1;
		int p0 = Math.max(0, run - 1), p1 = run, p2 = run + 1, p3 = Math.min(last, run + 2);
		float m1x = THREAD_ROUNDING * (cx[p2] - cx[p0]), m1y = THREAD_ROUNDING * (cy[p2] - cy[p0]);
		float m2x = THREAD_ROUNDING * (cx[p3] - cx[p1]), m2y = THREAD_ROUNDING * (cy[p3] - cy[p1]);
		float dx = cx[p2] - cx[p1], dy = cy[p2] - cy[p1];
		float length = Math.max(1.0E-4F, Mth.sqrt(dx * dx + dy * dy));
		float nx = -dy / length, ny = dx / length;
		int steps = Math.max(1, Mth.ceil(THREAD_STEPS * upTo));
		for (int i = 0; i <= steps; i++) {
			float f = upTo * i / steps;
			float f2 = f * f, f3 = f2 * f;
			float h1 = 2.0F * f3 - 3.0F * f2 + 1.0F, h2 = f3 - 2.0F * f2 + f, h3 = -2.0F * f3 + 3.0F * f2, h4 = f3 - f2;
			float bow = Mth.sin(f * Mth.PI) * sway;
			px[i] = h1 * cx[p1] + h2 * m1x + h3 * cx[p2] + h4 * m2x + nx * bow;
			py[i] = h1 * cy[p1] + h2 * m1y + h3 * cy[p2] + h4 * m2y + ny * bow;
		}
		return steps + 1;
	}

	/**
	 * The seal's thread. One needle laces it from the gash's first end to its last while the gash still stands open:
	 * over the front from the upper lip to the lower, round behind to the next upper lip, and on, one unbroken line.
	 * It hangs a little slack and stirs while it is laced. Then the free end is hauled ({@code haul} 0..1): the slack
	 * goes and the bites shorten as the lips come together under them. It dissolves with the last of the seal.
	 */
	private static void whipStitch(BufferBuilder buffer, Matrix4f matrix, float[] x, float[] top, float[] bottom,
								   float sealAge, float haul, float time) {
		float strength = 1.0F - HemoEasing.smoothstep(SEAL_HAUL_END + 4.0F, SEAL_TICKS, sealAge);
		if (strength <= 0.0F) return;
		float needle = HemoEasing.clamp01(sealAge / SEAL_STITCH_END) * STITCHES;
		float bite = HemoEasing.lerp(STITCH_LOOSE, STITCH_TIGHT, haul);
		float slack = (1.0F - haul) * 1.25F;
		float[] cx = new float[2 * STITCHES], cy = new float[2 * STITCHES];
		float[] px = new float[THREAD_STEPS + 1], py = new float[THREAD_STEPS + 1];
		stitchPath(x, top, bottom, bite, cx, cy);

		// The passes behind first, thinner and fainter, so each front crossing lies over them.
		for (int k = 0; k + 1 < STITCHES; k++) {
			float behind = HemoEasing.clamp01((needle - k - FRONT_SHARE) / (1.0F - FRONT_SHARE));
			if (behind <= 0.0F) break;
			int n = 2 * k + 1;
			float gap = HemoEasing.clamp01(((top[n] - bottom[n]) + (top[n + 2] - bottom[n + 2])) * 0.5F / BEHIND_GAP);
			if (gap <= 0.0F) continue;
			float sway = STITCH_BOW + slack * (0.6F + 0.4F * Mth.sin(time * 0.31F + k * 1.7F));
			int count = sampleRun(cx, cy, n, behind, -sway, px, py);
			cord(buffer, matrix, px, py, count, strength * BEHIND_STRENGTH * gap, BEHIND_GAUGE, BEHIND_GAUGE, 0.0F);
		}
		float leadX = cx[0], leadY = cy[0];
		for (int k = 0; k < STITCHES; k++) {
			float turn = needle - k;
			if (turn <= 0.0F) break;
			float front = HemoEasing.clamp01(turn / FRONT_SHARE);
			float sway = STITCH_BOW + slack * (0.6F + 0.4F * Mth.sin(time * 0.27F + k * 2.3F));
			int count = sampleRun(cx, cy, 2 * k, front, sway, px, py);
			cord(buffer, matrix, px, py, count, strength, 1.0F, 1.0F, front >= 1.0F ? STITCH_BELLY : 0.0F);
			puncture(buffer, matrix, cx[2 * k], cy[2 * k], strength);
			if (front >= 1.0F) puncture(buffer, matrix, cx[2 * k + 1], cy[2 * k + 1], strength);
			leadX = px[count - 1];
			leadY = py[count - 1];
			if (turn < 1.0F && turn > FRONT_SHARE && k + 1 < STITCHES) {
				count = sampleRun(cx, cy, 2 * k + 1, (turn - FRONT_SHARE) / (1.0F - FRONT_SHARE), -sway, px, py);
				leadX = px[count - 1];
				leadY = py[count - 1];
			}
		}
		// The knot the thread starts from.
		fan(buffer, matrix, cx[0], cy[0], 2.0F, THREAD_R, THREAD_G, THREAD_B, alpha(245.0F * strength));
		fan(buffer, matrix, cx[0], cy[0], 1.1F, CORE_R, CORE_G, CORE_B, alpha(255.0F * strength));
		if (needle < STITCHES) {
			// The needle: a pale point leading the thread.
			fan(buffer, matrix, leadX, leadY, 1.6F, SHEEN_R, SHEEN_G, SHEEN_B, alpha(235.0F));
			fan(buffer, matrix, leadX, leadY, 0.6F, HOT_R, HOT_G, HOT_B, alpha(255.0F));
		} else {
			// The free end, trailing out past the last stitch and drawn straighter as it is hauled.
			int end = 2 * STITCHES - 1;
			float reach = 3.0F + haul * 8.0F;
			int count = tendril(cx[end], cy[end], -0.35F, reach, (1.0F - haul) * 1.1F + Mth.sin(time * 0.4F) * slack * 0.5F,
					0.0F, px, py);
			cord(buffer, matrix, px, py, count, strength, 0.95F, 0.4F, 0.0F);
		}
	}

	/**
	 * The thread of a crack opening again. The stitching surfaces along the shut seam while the sky strains against
	 * it and shudders along its length as the rip nears. Each stitch bursts as the rip passes: a pale pop, its two
	 * ends lashing back to their own lips and curling away from the gash's centre, and loose lengths of thread thrown
	 * clear, curling as they turn. All of it thins and flickers out as it dissolves.
	 */
	private static void ripStitches(BufferBuilder buffer, Matrix4f matrix, float[] x, float[] top, float[] bottom,
									float tearAge, float reveal, float time) {
		float surfaced = HemoEasing.ramp(tearAge, 0.0F, STRAIN_END * 0.6F);
		float strain = HemoEasing.ramp(tearAge, 0.0F, STRAIN_END);
		float[] cx = new float[2 * STITCHES], cy = new float[2 * STITCHES];
		float[] px = new float[THREAD_STEPS + 1], py = new float[THREAD_STEPS + 1];
		stitchPath(x, top, bottom, STITCH_TIGHT, cx, cy);
		float[] since = new float[STITCHES];
		float[] near = new float[STITCHES];
		for (int k = 0; k < STITCHES; k++) {
			float reach = Math.abs(2.0F * T[2 * k + 1] - 1.0F);
			// the tick the rip's front reaches this stitch: reveal's own curve, turned round, at the rip's haste
			since[k] = tearAge - (STRAIN_END + (1.0F - (float) Math.cbrt(1.0F - reach)) * (RIP_END - STRAIN_END) / RIP_HASTE);
			near[k] = 1.0F - HemoEasing.clamp01((reach - reveal) / 0.25F);
		}
		for (int k = 0; k < STITCHES; k++) {
			if (since[k] >= SNAP_TICKS) continue;
			float ax = cx[2 * k], ay = cy[2 * k], bx = cx[2 * k + 1], by = cy[2 * k + 1];
			if (since[k] < 0.0F) {
				float shudder = Mth.sin(time * 3.7F + k * 1.9F) * (0.15F + 0.75F * near[k]) * strain;
				int count = sampleRun(cx, cy, 2 * k, 1.0F, STITCH_BOW + shudder, px, py);
				cord(buffer, matrix, px, py, count, surfaced, 1.0F + near[k] * 0.15F, 1.0F + near[k] * 0.15F, STITCH_BELLY);
				puncture(buffer, matrix, ax, ay, surfaced);
				puncture(buffer, matrix, bx, by, surfaced);
				continue;
			}
			float side = T[2 * k + 1] < 0.5F ? -1.0F : 1.0F;
			float gone = since[k] / SNAP_TICKS;
			float recoil = HemoEasing.easeOutCubic(gone);
			float flicker = 0.7F + 0.3F * Mth.sin(time * 4.3F + k * 2.1F);
			float strength = (float) Math.pow(1.0F - gone, 1.3D) * flicker;
			float mx = (ax + bx) * 0.5F, my = (ay + by) * 0.5F;
			float half = Mth.sqrt((mx - ax) * (mx - ax) + (my - ay) * (my - ay));
			// the thread is one length, so a parted end draws more of it out from behind as it lashes
			float length = half * (1.0F + 0.9F * recoil);
			float flutter = Mth.sin(time * 2.9F + k * 1.4F) * 0.6F * recoil;
			// each end lashes back from where it parted, curling up and over its own lip, away from the centre
			float lash = recoil * 3.1F;
			int count = tendril(ax, ay, (float) Mth.atan2(my - ay, mx - ax), length, side * lash + flutter, 0.0F, px, py);
			cord(buffer, matrix, px, py, count, strength, 1.0F, 0.25F, 0.0F);
			count = tendril(bx, by, (float) Mth.atan2(my - by, mx - bx), length, -side * lash - flutter, 0.0F, px, py);
			cord(buffer, matrix, px, py, count, strength, 1.0F, 0.25F, 0.0F);
			puncture(buffer, matrix, ax, ay, strength);
			puncture(buffer, matrix, bx, by, strength);
			if (since[k] < 3.0F) {
				float pop = 1.0F - since[k] / 3.0F;
				fan(buffer, matrix, mx, my, 2.2F + since[k] * 0.9F, SHEEN_R, SHEEN_G, SHEEN_B, alpha(240.0F * pop));
				fan(buffer, matrix, mx, my, 1.2F, HOT_R, HOT_G, HOT_B, alpha(255.0F * pop));
			}
			for (int j = 0; j < 2; j++) {
				float angle = hash(k, j) * Mth.TWO_PI;
				float thrown = recoil * (4.5F + 5.5F * hash(k, j + 7));
				float fx = mx + (Mth.cos(angle) * 0.6F + side * 0.7F) * thrown;
				float fy = my + Mth.sin(angle) * thrown;
				float turn = angle * 3.0F + gone * (2.5F + 3.0F * hash(k, j + 13));
				float curl = (hash(k, j + 19) - 0.5F) * 5.0F + Mth.sin(time * 1.7F + j + k) * 0.6F;
				count = tendril(fx, fy, turn, 5.2F * (1.0F - 0.4F * gone), curl, 0.5F, px, py);
				cord(buffer, matrix, px, py, count, strength * 0.9F, 0.75F, 0.2F, 0.0F);
			}
		}
	}

	/**
	 * Samples a loose length of thread from (x, y) setting off along {@code heading}, {@code length} long, bending
	 * round by {@code curl} radians over its length (more toward its free end, as a whipped thread does). With
	 * {@code centred} 0.5 the point given is its middle instead of its root. Returns the point count.
	 */
	private static int tendril(float x, float y, float heading, float length, float curl, float centred, float[] px,
							   float[] py) {
		float step = length / THREAD_STEPS;
		float sx = x, sy = y;
		if (centred > 0.0F) {
			// walk the same curve once to find where its share of the way along falls, then start that far back
			float wx = 0.0F, wy = 0.0F;
			int until = Math.round(THREAD_STEPS * centred);
			for (int i = 0; i < until; i++) {
				float bend = heading + curl * (float) Math.pow((i + 0.5F) / THREAD_STEPS, 1.5D);
				wx += Mth.cos(bend) * step;
				wy += Mth.sin(bend) * step;
			}
			sx -= wx;
			sy -= wy;
		}
		px[0] = sx;
		py[0] = sy;
		for (int i = 0; i < THREAD_STEPS; i++) {
			float bend = heading + curl * (float) Math.pow((i + 0.5F) / THREAD_STEPS, 1.5D);
			px[i + 1] = px[i] + Mth.cos(bend) * step;
			py[i + 1] = py[i] + Mth.sin(bend) * step;
		}
		return THREAD_STEPS + 1;
	}

	/**
	 * A length of the thread along a run of points: a black cord, deep purple along its back, with a thin lighter
	 * twist down the middle. The gauges scale its thickness from its first point to its last: 1 for a stitch across
	 * the front, less for a pass behind, tapering for a loose end. {@code belly} thins both ends toward the bites.
	 */
	private static void cord(BufferBuilder buffer, Matrix4f matrix, float[] px, float[] py, int count, float strength,
							 float gaugeFrom, float gaugeTo, float belly) {
		ribbon(buffer, matrix, px, py, count, 2.0F * gaugeFrom, 2.0F * gaugeTo, belly, CORE_R, CORE_G, CORE_B,
				alpha(245.0F * strength));
		ribbon(buffer, matrix, px, py, count, 1.05F * gaugeFrom, 1.05F * gaugeTo, belly, THREAD_R, THREAD_G, THREAD_B,
				alpha(255.0F * strength));
		ribbon(buffer, matrix, px, py, count, 0.3F * gaugeFrom, 0.3F * gaugeTo, belly, SHEEN_R, SHEEN_G, SHEEN_B,
				alpha(130.0F * strength));
	}

	/** A soft ribbon along a run of points: lit down its middle, clear at its edges, each side following the curve. */
	private static void ribbon(BufferBuilder buffer, Matrix4f matrix, float[] px, float[] py, int count, float widthFrom,
							   float widthTo, float belly, int r, int g, int b, int a) {
		if (a <= 0 || count < 2) return;
		int lit = argb(a, r, g, b);
		int clear = argb(0, r, g, b);
		float lastNx = 0.0F, lastNy = 0.0F, lastWidth = 0.0F;
		for (int i = 0; i < count; i++) {
			int before = Math.max(0, i - 1), after = Math.min(count - 1, i + 1);
			float dx = px[after] - px[before], dy = py[after] - py[before];
			float length = Math.max(1.0E-4F, Mth.sqrt(dx * dx + dy * dy));
			float nx = -dy / length, ny = dx / length;
			float along = i / (float) (count - 1);
			float width = HemoEasing.lerp(widthFrom, widthTo, along) * (1.0F - belly * (1.0F - Mth.sin(along * Mth.PI)));
			if (i > 0) {
				quad(buffer, matrix, px[i - 1], py[i - 1], px[i], py[i], px[i] + nx * width, py[i] + ny * width,
						px[i - 1] + lastNx * lastWidth, py[i - 1] + lastNy * lastWidth, lit, lit, clear, clear);
				quad(buffer, matrix, px[i - 1], py[i - 1], px[i], py[i], px[i] - nx * width, py[i] - ny * width,
						px[i - 1] - lastNx * lastWidth, py[i - 1] - lastNy * lastWidth, lit, lit, clear, clear);
			}
			lastNx = nx;
			lastNy = ny;
			lastWidth = width;
		}
	}

	/** Where the thread goes into the sky: a black prick in a purple bruise. */
	private static void puncture(BufferBuilder buffer, Matrix4f matrix, float x, float y, float strength) {
		fan(buffer, matrix, x, y, 1.15F, THREAD_R, THREAD_G, THREAD_B, alpha(225.0F * strength));
		fan(buffer, matrix, x, y, 0.6F, CORE_R, CORE_G, CORE_B, alpha(255.0F * strength));
	}

	/** A fixed 0..1 scatter for a stitch's loose lengths, so a rip throws the same way every frame. */
	private static float hash(int a, int b) {
		int h = a * 73856093 ^ b * 19349663;
		h ^= h >>> 13;
		h *= 0x5bd1e995;
		h ^= h >>> 15;
		return (h & 0xFFFF) / 65535.0F;
	}

	private static float centerAt(float t) {
		for (int i = 0; i + 1 < NODES; i++) {
			if (t <= T[i + 1]) {
				float span = Math.max(1.0E-4F, T[i + 1] - T[i]);
				return HemoEasing.lerp(CENTER[i], CENTER[i + 1], HemoEasing.clamp01((t - T[i]) / span));
			}
		}
		return CENTER[NODES - 1];
	}

	/** The sky-wide crimson flash as the rip runs; harder when it bursts through stitching. */
	private static void flash(BufferBuilder buffer, Matrix4f matrix, float tearAge, boolean ripping) {
		int a = alpha((ripping ? 125.0F : 70.0F) * HemoEasing.pulse(tearAge, STRAIN_END, RIP_END + 6.0F));
		if (a > 0) fan(buffer, matrix, 0.0F, CENTER[NODES / 2], 55.0F, GLOW_R, GLOW_G, GLOW_B, a);
	}

	/** A short fracture off a lip: two tapering legs with a kink, a hot core over a crimson glow. */
	private static void spur(BufferBuilder buffer, Matrix4f matrix, float rootX, float rootY, int s, float grow,
							 float heat, float time) {
		float length = SPUR_LENGTH[s] * grow;
		float side = SPUR_SIDE[s];
		float lean = SPUR_LEAN[s];
		float kinkX = rootX + Mth.sin(lean) * length * 0.5F + SPUR_KINK[s];
		float kinkY = rootY + side * Mth.cos(lean) * length * 0.5F;
		float tipX = kinkX + Mth.sin(lean - SPUR_KINK[s] * 0.4F) * length * 0.5F;
		float tipY = kinkY + side * Mth.cos(lean - SPUR_KINK[s] * 0.4F) * length * 0.5F;
		float flicker = 0.8F + 0.2F * Mth.sin(time * 0.7F + s * 2.3F);
		int glow = alpha((80.0F + heat * 90.0F) * flicker * grow);
		int core = alpha((190.0F + heat * 65.0F) * flicker * grow);
		leg(buffer, matrix, rootX, rootY, kinkX, kinkY, 1.5F, 0.8F, GLOW_R, GLOW_G, GLOW_B, glow);
		leg(buffer, matrix, kinkX, kinkY, tipX, tipY, 0.8F, 0.0F, GLOW_R, GLOW_G, GLOW_B, glow);
		leg(buffer, matrix, rootX, rootY, kinkX, kinkY, 0.34F, 0.18F, HOT_R, HOT_G, HOT_B, core);
		leg(buffer, matrix, kinkX, kinkY, tipX, tipY, 0.18F, 0.0F, HOT_R, HOT_G, HOT_B, core);
	}

	/** A tapering leg, bright along its line and clear at its sides. */
	private static void leg(BufferBuilder buffer, Matrix4f matrix, float x0, float y0, float x1, float y1,
							float width0, float width1, int r, int g, int b, int a) {
		if (a <= 0) return;
		float dx = x1 - x0;
		float dy = y1 - y0;
		float length = Math.max(1.0E-4F, Mth.sqrt(dx * dx + dy * dy));
		float nx = -dy / length;
		float ny = dx / length;
		int lit = argb(a, r, g, b);
		int clear = argb(0, r, g, b);
		quad(buffer, matrix, x0, y0, x1, y1, x1 + nx * width1, y1 + ny * width1, x0 + nx * width0, y0 + ny * width0,
				lit, lit, clear, clear);
		quad(buffer, matrix, x0, y0, x1, y1, x1 - nx * width1, y1 - ny * width1, x0 - nx * width0, y0 - ny * width0,
				lit, lit, clear, clear);
	}

	/** A band from an inner line (lit) to an outer line (clear) between two nodes. */
	private static void band(BufferBuilder buffer, Matrix4f matrix, float x0, float inner0, float outer0, float x1,
							 float inner1, float outer1, int r, int g, int b, int a0, int a1) {
		if (a0 <= 0 && a1 <= 0) return;
		quad(buffer, matrix, x0, inner0, x1, inner1, x1, outer1, x0, outer0, argb(a0, r, g, b), argb(a1, r, g, b),
				argb(0, r, g, b), argb(0, r, g, b));
	}

	private static void texturedBand(BufferBuilder buffer, Matrix4f matrix, float x0, float inner0, float outer0,
									 float x1, float inner1, float outer1, float u0, float u1, float vInner,
									 float vOuter, int a0, int a1) {
		if (a0 <= 0 && a1 <= 0) return;
		int lit0 = argb(a0, GLOW_R, GLOW_G, GLOW_B);
		int lit1 = argb(a1, GLOW_R, GLOW_G, GLOW_B);
		int clear = argb(0, GLOW_R, GLOW_G, GLOW_B);
		texturedVertex(buffer, matrix, x0, inner0, u0, vInner, lit0);
		texturedVertex(buffer, matrix, x1, inner1, u1, vInner, lit1);
		texturedVertex(buffer, matrix, x1, outer1, u1, vOuter, clear);
		texturedVertex(buffer, matrix, x0, inner0, u0, vInner, lit0);
		texturedVertex(buffer, matrix, x1, outer1, u1, vOuter, clear);
		texturedVertex(buffer, matrix, x0, outer0, u0, vOuter, clear);
	}

	/** A round glow: lit at its centre, clear at its rim. */
	private static void fan(BufferBuilder buffer, Matrix4f matrix, float cx, float cy, float radius, int r, int g,
							int b, int a) {
		if (a <= 0) return;
		int lit = argb(a, r, g, b);
		int clear = argb(0, r, g, b);
		int segments = radius > 10.0F ? 32 : 12;
		for (int k = 0; k < segments; k++) {
			float a0 = k / (float) segments * Mth.TWO_PI;
			float a1 = (k + 1) / (float) segments * Mth.TWO_PI;
			vertex(buffer, matrix, cx, cy, lit);
			vertex(buffer, matrix, cx + Mth.cos(a0) * radius, cy + Mth.sin(a0) * radius, clear);
			vertex(buffer, matrix, cx + Mth.cos(a1) * radius, cy + Mth.sin(a1) * radius, clear);
		}
	}

	private static void quad(BufferBuilder buffer, Matrix4f matrix, float x0, float y0, float x1, float y1, float x2,
							 float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
		vertex(buffer, matrix, x0, y0, c0);
		vertex(buffer, matrix, x1, y1, c1);
		vertex(buffer, matrix, x2, y2, c2);
		vertex(buffer, matrix, x0, y0, c0);
		vertex(buffer, matrix, x2, y2, c2);
		vertex(buffer, matrix, x3, y3, c3);
	}

	/** A point on the crack's plane: {@code along} the gash, {@code across} it. */
	private static void vertex(BufferBuilder buffer, Matrix4f matrix, float along, float across, int color) {
		buffer.addVertex(matrix, CX + AX * along + UX * across, CY + AY * along + UY * across,
				CZ + AZ * along + UZ * across).setColor(color);
	}

	private static void texturedVertex(BufferBuilder buffer, Matrix4f matrix, float along, float across, float u,
									   float v, int color) {
		buffer.addVertex(matrix, CX + AX * along + UX * across, CY + AY * along + UY * across,
				CZ + AZ * along + UZ * across).setUv(u, v).setColor(color);
	}

	private static void additive() {
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
				GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
	}

	private static void upload(BufferBuilder buffer) {
		MeshData mesh = buffer.build();
		if (mesh != null) BufferUploader.drawWithShader(mesh);
	}

	private static int alpha(float value) {
		return (int) Mth.clamp(value, 0.0F, 255.0F);
	}

	private static int argb(int a, int r, int g, int b) {
		return (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | (b & 255);
	}
}
