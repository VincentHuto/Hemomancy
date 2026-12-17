package com.vincenthuto.hemomancy.client.data;

import java.util.ArrayList;
import java.util.List;

import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalCloudBanks;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalMinds;
import com.vincenthuto.hemomancy.common.worldgen.terrain.cortical.CorticalStormRules;

/**
 * The Cortical Storm as this client holds it (design 2026-12-08): the anchor the server named (the nearest Drift Mind's
 * centre column), how strongly the storm shows, and the flashes lighting its cloud from inside.
 *
 * <p>Presence eases toward {@link CorticalStormRules#presence} of the camera's distance, {@link #EASE_PER_TICK} a tick.
 * A new anchor never snaps: the storm already drawn fades out first, then the new one fades in. Flashes keep absolute
 * world positions; {@link #uniforms} hands the shader everything relative to the anchor, whose y is 0. Holds no
 * Minecraft type, so it is tested on the plain JVM; cleared with the other session state in
 * {@code ClientSessionEvents}.
 */
public final class CorticalStormClientState {
	/** How far presence moves in one client tick. */
	static final float EASE_PER_TICK = 0.05F;
	/** The shader's noise clock wraps here (about 14.5 hours), far from any float precision trouble. */
	private static final long TIME_WRAP = 1L << 20;

	/** A flash inside the cloud: an absolute world position, its strength (0..1) and its age in ticks. */
	public record Flash(double x, double y, double z, float strength, float age) {
		float intensity(float partialTick) {
			return strength * CorticalStormRules.flashIntensity(age + partialTick);
		}
	}

	/** What the shader reads this frame. Positions are relative to the anchor (anchor y is 0). */
	public record Uniforms(float time, float camX, float camY, float camZ, float presence, int detail,
			float[] flashes /* MAX_FLASHES * 4: x, y, z, intensity */) {
		public Uniforms withDetail(int newDetail) {
			return new Uniforms(time, camX, camY, camZ, presence, newDetail, flashes);
		}
	}

	/** What the server named: the Mind's centre and its archipelago. */
	private record Anchor(int x, int y, int z, List<CorticalCloudBanks.Node> nodes, List<CorticalCloudBanks.Cable> cables) {
	}

	private static boolean hasAnchor;
	private static Anchor anchor;
	private static List<CorticalCloudBanks.Bank> banks = List.of();
	/** The anchor named last, taken once the storm drawn now has faded out; null for none. */
	private static Anchor pending;
	private static float presence;
	private static float previousPresence;
	private static final List<Flash> FLASHES = new ArrayList<>();

	private CorticalStormClientState() {
	}

	/** From the server's anchor payload (and from the review client): the Mind's centre and its archipelago, or none. */
	public static void setAnchor(boolean present, int x, int y, int z, List<CorticalCloudBanks.Node> nodes,
			List<CorticalCloudBanks.Cable> cables) {
		pending = present ? new Anchor(x, y, z, List.copyOf(nodes), List.copyOf(cables)) : null;
		if (!hasAnchor && present) {
			// Nothing drawn yet: take it at once and fade in.
			take();
		} else if (hasAnchor && present && anchor.x() == x && anchor.z() == z && !anchor.equals(pending)) {
			// The same Mind, better known (its real height once its chunk is read): replan in place, no fade.
			anchor = pending;
			banks = CorticalCloudBanks.plan(anchor.x(), anchor.y(), anchor.z(), anchor.nodes(), anchor.cables());
		}
	}

	/** An anchor with no archipelago at the fallback height: the brain's collar and the free banks only. */
	public static void setAnchor(boolean present, int x, int z) {
		setAnchor(present, x, CorticalMinds.FALLBACK_HEIGHT, z, List.of(), List.of());
	}

	/** The banks of the storm drawn now (empty with none). */
	public static List<CorticalCloudBanks.Bank> banks() {
		return banks;
	}

	/** Absolute Mind centre height; meaningful only while {@link #active()}. */
	public static int anchorY() {
		return anchor == null ? CorticalMinds.FALLBACK_HEIGHT : anchor.y();
	}

	/** The archipelago's nodes, for thinning cloud where islands stand. */
	public static List<CorticalCloudBanks.Node> nodes() {
		return anchor == null ? List.of() : anchor.nodes();
	}

	/** An anchor is held and the storm shows. */
	public static boolean active() {
		return hasAnchor && (presence > 0.0F || previousPresence > 0.0F);
	}

	/** Absolute anchor x; meaningful only while {@link #active()}. */
	public static int anchorX() {
		return anchor == null ? 0 : anchor.x();
	}

	/** Absolute anchor z; meaningful only while {@link #active()}. */
	public static int anchorZ() {
		return anchor == null ? 0 : anchor.z();
	}

	/** Eased presence at this partial tick. */
	public static float presence(float partialTick) {
		return previousPresence + (presence - previousPresence) * partialTick;
	}

	/** A flash at an absolute world position; when all eight are live, the weakest now is replaced. */
	public static void addFlash(double x, double y, double z, float strength) {
		Flash flash = new Flash(x, y, z, strength, 0.0F);
		if (FLASHES.size() < CorticalStormRules.MAX_FLASHES) {
			FLASHES.add(flash);
			return;
		}
		int weakest = 0;
		for (int i = 1; i < FLASHES.size(); i++) {
			if (FLASHES.get(i).intensity(0.0F) < FLASHES.get(weakest).intensity(0.0F)) {
				weakest = i;
			}
		}
		FLASHES.set(weakest, flash);
	}

	/** Once a client tick while the world ticks: ease presence toward the camera's, age flashes. */
	public static void tick(double camX, double camZ) {
		previousPresence = presence;
		boolean leaving = hasAnchor && !anchor.equals(pending);
		float target = 0.0F;
		if (hasAnchor && !leaving) {
			double dx = camX - anchor.x();
			double dz = camZ - anchor.z();
			target = CorticalStormRules.presence(Math.sqrt(dx * dx + dz * dz));
		}
		presence = target > presence ? Math.min(target, presence + EASE_PER_TICK)
				: Math.max(target, presence - EASE_PER_TICK);
		if (leaving && presence <= 0.0F && previousPresence <= 0.0F) {
			hasAnchor = false;
			FLASHES.clear();
			if (pending != null) {
				take();
			}
		}
		for (int i = FLASHES.size() - 1; i >= 0; i--) {
			Flash flash = FLASHES.get(i);
			float age = flash.age() + 1.0F;
			if (age >= CorticalStormRules.FLASH_TICKS) {
				FLASHES.remove(i);
			} else {
				FLASHES.set(i, new Flash(flash.x(), flash.y(), flash.z(), flash.strength(), age));
			}
		}
	}

	/** What the shader reads this frame, for a camera at an absolute position. */
	public static Uniforms uniforms(double camX, double camY, double camZ, long gameTime, float partialTick) {
		float[] flashes = new float[CorticalStormRules.MAX_FLASHES * 4];
		for (int i = 0; i < FLASHES.size(); i++) {
			Flash flash = FLASHES.get(i);
			flashes[i * 4] = (float) (flash.x() - anchorX());
			flashes[i * 4 + 1] = (float) flash.y();
			flashes[i * 4 + 2] = (float) (flash.z() - anchorZ());
			flashes[i * 4 + 3] = flash.intensity(partialTick);
		}
		float time = (float) (Math.floorMod(gameTime, TIME_WRAP) + (double) partialTick);
		float shown = hasAnchor ? presence(partialTick) : 0.0F;
		return new Uniforms(time, (float) (camX - anchorX()), (float) camY, (float) (camZ - anchorZ()), shown, 5, flashes);
	}

	/** The brightest flash light reaching an absolute point within {@code range}, 0..1, for the fog. */
	public static float flashNear(double x, double y, double z, double range) {
		float best = 0.0F;
		for (Flash flash : FLASHES) {
			double dx = flash.x() - x;
			double dy = flash.y() - y;
			double dz = flash.z() - z;
			double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (distance >= range) {
				continue;
			}
			best = Math.max(best, flash.intensity(0.0F) * (float) (1.0D - distance / range));
		}
		return Math.min(1.0F, best);
	}

	/** Live flashes, for tests and the review client's log. */
	public static int flashCount() {
		return FLASHES.size();
	}

	public static void clear() {
		hasAnchor = false;
		anchor = null;
		pending = null;
		banks = List.of();
		presence = 0.0F;
		previousPresence = 0.0F;
		FLASHES.clear();
	}

	private static void take() {
		hasAnchor = true;
		anchor = pending;
		banks = CorticalCloudBanks.plan(anchor.x(), anchor.y(), anchor.z(), anchor.nodes(), anchor.cables());
		presence = 0.0F;
		previousPresence = 0.0F;
	}
}
