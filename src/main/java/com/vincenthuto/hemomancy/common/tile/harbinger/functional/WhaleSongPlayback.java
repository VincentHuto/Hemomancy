package com.vincenthuto.hemomancy.common.tile.harbinger.functional;

import com.vincenthuto.hemomancy.common.item.component.AncientRecordings;
import com.vincenthuto.hemomancy.common.mission.voyager.LongDive;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Long Dive's playback proof (2026-12-10). The Clairaudiograph does not know who played a cylinder, so a whale song
 * that has played long enough credits every living listener close by; {@link LongDive#heard} counts only those on
 * step 3, each for themselves. Any Clairaudiograph counts, not only a ship's.
 */
public final class WhaleSongPlayback {
	/** How long the song must have played before a listener is credited: ten seconds. */
	public static final int CREDIT_TICKS = 200;

	private WhaleSongPlayback() {
	}

	public static void tick(ClairaudiographBlockEntity machine) {
		if (!(machine.getLevel() instanceof ServerLevel level) || machine.program() != AncientRecordings.WHALE_SONG
				|| machine.elapsed() < CREDIT_TICKS) return;
		var center = machine.getBlockPos().getCenter();
		double reach = WhaleSongRules.HEAR_RADIUS * WhaleSongRules.HEAR_RADIUS;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(center) <= reach) LongDive.heard(player);
		}
	}
}
