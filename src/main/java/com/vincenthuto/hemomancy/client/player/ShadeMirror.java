package com.vincenthuto.hemomancy.client.player;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlipRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The client's mirror of Tenebris's synthetic shade (blood moveset, stage 3), filled from cues the client already
 * receives: the Black Veil's packet, the hung fields' {@code UMBRAL_FIELD} bursts (radius 0 lifts one), the carried
 * dome's attached {@code UMBRAL_FIELD} cue (centred on its caster, radius 0 drops it) and the Eclipse Well's
 * {@code WELL} bursts. It only predicts (the slip's claim for the pose and pace, the HUD's guard cell, whether the
 * movement key guesses the plain rush); the server's own records decide. Read through {@code ClientBridge.syntheticShade}.
 * It also stamps the owner's own spent slip from the slip's cue. Cleared when the client leaves a world.
 */
public final class ShadeMirror {
	/** Above a caster's feet, where a carried dome is centred (as the server centres it). */
	private static final double DOME_LIFT = 1.0D;

	/**
	 * A zone of shade in {@code dimension}: fixed at {@code centre}, or carried by entity {@code entityId} (-1 for none),
	 * until a game time. A zone mirrored in one dimension never shades another the client has moved to.
	 */
	private record Zone(ResourceKey<Level> dimension, int entityId, Vec3 centre, double radius, long until) {
	}

	private static final Map<String, Zone> ZONES = new HashMap<>();

	private ShadeMirror() {
	}

	/** A manipulation cue arrived: the shade it raises or lifts is mirrored, and the owner's slip is stamped spent. */
	public static void accept(ManipulationVisualPacket packet) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || packet == null) return;
		long now = level.getGameTime();
		ManipulationVisuals.Form form = packet.form();
		if (form == ManipulationVisuals.Form.VEIL_SLIP) {
			var player = Minecraft.getInstance().player;
			if (player != null && packet.entityId() == player.getId() && packet.count() == VeilSlipRules.CUE_SLIPPED) {
				VeilSlip.spentOnClient(player, now);
			}
			return;
		}
		if (form != ManipulationVisuals.Form.UMBRAL_FIELD && form != ManipulationVisuals.Form.WELL) return;
		String key = packet.entityId() >= 0 ? "carried:" + packet.entityId() : form.name() + ":" + packet.from();
		if (packet.radius() <= 0.0F || packet.ticks() <= 0) {
			ZONES.remove(key);
			return;
		}
		ZONES.put(key, new Zone(level.dimension(), packet.entityId(), packet.from(), packet.radius(), now + packet.ticks()));
	}

	/** A Black Veil was raised at {@code pos}, {@code radius} wide, for {@code ticks}. */
	public static void veil(Vec3 pos, double radius, int ticks) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || radius <= 0.0D || ticks <= 0) return;
		ZONES.put("veil:" + pos, new Zone(level.dimension(), -1, pos, radius, level.getGameTime() + ticks));
	}

	/** Whether any mirrored zone of shade covers {@code pos} now. */
	public static boolean shades(BlockPos pos) {
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null || pos == null || ZONES.isEmpty()) return false;
		long now = level.getGameTime();
		Vec3 at = Vec3.atCenterOf(pos);
		for (Iterator<Zone> it = ZONES.values().iterator(); it.hasNext(); ) {
			Zone zone = it.next();
			if (zone.until() <= now) {
				it.remove();
				continue;
			}
			if (zone.dimension() != level.dimension()) continue;
			Vec3 centre = zone.centre();
			if (zone.entityId() >= 0) {
				Entity carrier = level.getEntity(zone.entityId());
				if (carrier == null) continue;
				centre = carrier.position().add(0.0D, DOME_LIFT, 0.0D);
			}
			if (at.distanceToSqr(centre) <= zone.radius() * zone.radius()) return true;
		}
		return false;
	}

	/** The client left a world: nothing it mirrored stands any more. */
	public static void clear() {
		ZONES.clear();
		VeilSlip.clearClient();
	}
}
