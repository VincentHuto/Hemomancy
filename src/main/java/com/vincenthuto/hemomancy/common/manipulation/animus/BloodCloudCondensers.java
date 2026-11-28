package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Blood Cloud family's hold, per caster (blood moveset, stage 3): the ticks held, and once the hold has condensed a
 * cloud, that one cloud and how it has been fed. One condensed cloud per caster. Session state, cleared and removed on
 * logout through {@code TransientServerStateEvents}; a logout rains the cloud out (a taken-over lob is spent with it).
 */
public final class BloodCloudCondensers {
	private static final Map<UUID, Condense> CONDENSERS = new ConcurrentHashMap<>();

	/** One caster's hold. */
	static final class Condense {
		/** Ticks held, counting the first. */
		int ticks;
		/** The condensed cloud, once formed or taken over. */
		CloudEntityBlood cloud;
		/** Ticks fed since forming. */
		int fedTicks;
		/** Feeding pulses paid, each counted at the work share it bought. */
		double growth;
		/** Fed ticks counted at the work share they bought: what quickens the rain. */
		double quickening;
		/** The fed tick the swell began, or -1; and the radius it swells from. */
		int swellStart = -1;
		double swellFrom;

		boolean formed() {
			return cloud != null;
		}

		boolean swollen() {
			return swellStart >= 0;
		}
	}

	private BloodCloudCondensers() {
	}

	/** A new hold for the caster: any cloud an earlier hold left condensed rains out. */
	static Condense open(Player player) {
		Condense before = CONDENSERS.put(player.getUUID(), new Condense());
		if (before != null) rainOut(before);
		return CONDENSERS.get(player.getUUID());
	}

	static Condense get(Player player) {
		return CONDENSERS.get(player.getUUID());
	}

	/** Takes the caster's hold out of the session; null when none. */
	static Condense take(Player player) {
		return CONDENSERS.remove(player.getUUID());
	}

	/** The caster's condensed cloud, while it is fed; for tests and the review scene. */
	public static Optional<CloudEntityBlood> cloud(Player player) {
		Condense condense = CONDENSERS.get(player.getUUID());
		return condense == null || condense.cloud == null || condense.cloud.isRemoved()
				? Optional.empty() : Optional.of(condense.cloud);
	}

	/** Rains out the hold's cloud, if it formed one and it still stands condensed. */
	static void rainOut(Condense condense) {
		if (condense.cloud != null && !condense.cloud.isRemoved()) {
			condense.cloud.rainOut(BloodCloudCondenseRules.RAIN_OUT_TICKS);
		}
	}

	public static void clearSessionState() {
		CONDENSERS.clear();
	}

	public static void logout(Player player) {
		Condense condense = CONDENSERS.remove(player.getUUID());
		if (condense != null) rainOut(condense);
	}
}
