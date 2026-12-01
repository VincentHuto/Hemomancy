package com.vincenthuto.hemomancy.client.player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtItem;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponMove;
import com.vincenthuto.hemomancy.common.network.weaponart.WeaponArtCuePacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The weapon-art move each player is playing, as their server cued it ({@link WeaponArtCuePacket}). The local player's
 * press starts its own guess at once (the same chain rule the server uses), which the server's cue then replaces.
 */
public final class WeaponArtClientState {
	private static final Map<Integer, Cue> CUES = new HashMap<>();

	private WeaponArtClientState() {
	}

	/** A move playing: its id, the level game time it began, its link (-1 for a heavy or channel) and its charge. */
	public record Cue(String moveId, long start, int link, float charge) { }

	public static void accept(WeaponArtCuePacket packet) {
		if (packet.moveId().isEmpty()) {
			CUES.remove(packet.entityId());
			return;
		}
		CUES.put(packet.entityId(), new Cue(packet.moveId(), packet.startTick(), packet.link(), packet.charge()));
	}

	/** The local player's guess at the move their press starts, so the swing is not felt a round trip late. */
	public static void predict(Player player) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art)) return;
		long now = player.level().getGameTime();
		Cue current = CUES.get(player.getId());
		List<WeaponMove> lights = art.moveset(stack).lights();
		if (lights.isEmpty()) return;
		if (current != null) {
			WeaponMove playing = art.moveset(stack).byId(current.moveId()).orElse(null);
			if (playing != null && now < current.start() + playing.total()) return;
		}
		int link = 0;
		if (current != null && current.link() >= 0 && current.link() < lights.size()) {
			WeaponMove last = lights.get(current.link());
			link = WeaponArtRules.nextLink(current.link(), (int) (now - (current.start() + last.total())), last,
					lights.size());
		}
		CUES.put(player.getId(), new Cue(lights.get(link).id(), now, link, 1));
	}

	/**
	 * The local player's guess at the heavy their release (or a full hold) starts, so the hold's pose runs straight into
	 * the strike instead of dropping for the round trip before the server's cue (the owner's note of 2026-11-30).
	 */
	public static void predictHeavy(Player player, int heldTicks) {
		ItemStack stack = player.getMainHandItem();
		if (!(stack.getItem() instanceof WeaponArtItem art)) return;
		art.moveset(stack).heavy().ifPresent(held -> {
			float charge = WeaponArtRules.chargeScale(heldTicks, held);
			if (charge > 0) CUES.put(player.getId(), new Cue(held.move().id(), player.level().getGameTime(), -1, charge));
		});
	}

	@Nullable
	public static Cue cue(Player player) {
		return CUES.get(player.getId());
	}

	public static void clear() {
		CUES.clear();
	}
}
