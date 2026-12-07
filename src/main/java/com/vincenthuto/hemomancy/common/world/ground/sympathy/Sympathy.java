package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * A Harbinger's sympathy read off their effective Temperament (scars included), at the moment it is asked: a spill
 * asks which Tempers their own blood carries, and the waking engine asks at each roll, so a lean that changed since the
 * spill is the one that counts. The numbers are {@link SympathyRules}'.
 */
public final class Sympathy {
	private Sympathy() {
	}

	/** {@code player}'s lean toward {@code temper}: its share of their Temperament times their maturity. */
	public static double lean(Player player, EnumBloodTemper temper) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		return SympathyRules.lean(temperament.getPercentByTemper(temper) / 100.0D, temperament.getTotalAlignment());
	}

	/** The step of sympathy {@code player}'s lean toward {@code temper} reaches. */
	public static SympathyRules.Step step(Player player, EnumBloodTemper temper) {
		return SympathyRules.step(lean(player, temper));
	}

	/** The Temper {@code player} leans toward most, when that lean reaches {@link SympathyRules.Step#SLIGHT}; else null. */
	@Nullable
	public static EnumBloodTemper strongest(Player player) {
		EnumBloodTemper strongest = HemoCapabilityAccess.getBloodTemperament(player).strongestTemper();
		return strongest == null || step(player, strongest) == SympathyRules.Step.NONE ? null : strongest;
	}
}
