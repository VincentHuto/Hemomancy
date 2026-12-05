package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * What the humoral constitution does to a school state as it lands ({@code SchoolStates.apply}). A hit surged by a
 * paroxysm (its strength above 1) lays its state half again as long, and a stacking state one level deeper, on a
 * creature; a plain hit (a melee blow, an armour ability) lays the plain state. A
 * balanced body's coction shortens a state a creature (or nothing) lays on it. Neither reaches between players, and a
 * state the player lays on themselves is never shortened.
 */
public final class HumoralStates {
	private HumoralStates() {
	}

	/** The duration {@code state} lands with from a hit of {@code hitStrength}, {@code ticks} before the constitution. */
	public static int ticks(@Nullable LivingEntity caster, LivingEntity target, SchoolState state, int ticks,
			float hitStrength) {
		float scale = 1.0F;
		if (surges(caster, target, hitStrength)) scale *= HumoralRules.PAROXYSM_STATE_DURATION;
		if (target instanceof Player player && !(caster instanceof Player)) {
			float coction = HumoralConstitution.of(player).coction();
			if (coction > 0.0F) scale *= HumoralRules.stateCut(coction);
		}
		return scale == 1.0F ? ticks : Math.max(1, Math.round(ticks * scale));
	}

	/** The extra levels a stacking {@code state} takes from a surged hit of {@code hitStrength}. */
	public static int extraLevels(@Nullable LivingEntity caster, LivingEntity target, SchoolState state,
			float hitStrength) {
		return SchoolStateRules.stacks(state) && surges(caster, target, hitStrength)
				? HumoralRules.PAROXYSM_EXTRA_LEVELS : 0;
	}

	/** Only a paroxysm lifts a hit's strength above 1; its extras land on a creature, never a player. */
	private static boolean surges(@Nullable LivingEntity caster, LivingEntity target, float hitStrength) {
		return hitStrength > 1.0F && caster instanceof Player && target != caster && !(target instanceof Player);
	}
}
