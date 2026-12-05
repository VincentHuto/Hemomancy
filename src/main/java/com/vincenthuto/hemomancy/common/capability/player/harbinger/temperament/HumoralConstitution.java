package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.util.ProgressionGates;
import net.minecraft.world.entity.player.Player;

/**
 * A player's humoral reading, worked out from grown and scar alignment whenever it is asked for and never stored.
 * Works on either side: the client's mirrored alignment gives the Scrying podium the same reading the server acts on.
 * Below the third Degree, or with inactive blood, the reading is shown but does nothing.
 */
public final class HumoralConstitution {
	private HumoralConstitution() {
	}

	public static HumoralReading of(Player player) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		EnumBloodTemper[] tempers = EnumBloodTemper.values();
		float[] grown = new float[tempers.length];
		float[] scar = new float[tempers.length];
		for (EnumBloodTemper temper : tempers) {
			float base = temperament.getBaseAlignment(temper);
			grown[temper.ordinal()] = base;
			scar[temper.ordinal()] = temperament.getAlignmentByTemper(temper) - base;
		}
		HumoralReading reading = HumoralRules.read(grown, scar);
		boolean settled = HemoCapabilityAccess.getBloodVolume(player).isActive()
				&& ProgressionGates.hasDegree(player, HumoralRules.GATE_DEGREE);
		return settled ? reading : reading.unsettled();
	}

	/** How much faster {@code school} fills for this player: more only when a crisis drives it. */
	public static float fillScale(Player player, EnumBloodTemper school) {
		HumoralReading reading = of(player);
		return reading.dominates(school) ? HumoralRules.fillScale(reading.crisis()) : 1.0F;
	}

	/** How much faster {@code school} burns for this player: more only when a crisis drives it. */
	public static float burnScale(Player player, EnumBloodTemper school) {
		HumoralReading reading = of(player);
		return reading.dominates(school) ? HumoralRules.burnScale(reading.crisis()) : 1.0F;
	}
}
