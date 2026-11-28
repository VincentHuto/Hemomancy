package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.init.EffectInit;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Mortem's second layer over Necrosis (blood moveset, stage 3): the six afflictions a body can carry, and how many it
 * carries now. The one shared rule the school's moves read, never a shared kit: the Hunger's draw and its communion
 * scale with the count, the fruiting accent and Carrion's channel ask whether a body is afflicted at all, and the Dead
 * Pledge redeems only by harming an afflicted body. Grave Debt is one affliction among six here and nothing more.
 * Funeral Bell keeps its own count, since it spends Necrosis apart from the rest. Server side: effects are not synced.
 */
public final class MortemAfflictions {
	/** The six afflictions, in the order the draw's roots are laid on a body. */
	public enum Affliction {
		NECROSIS, BLOOD_LOSS, INSATIABLE_HUNGER, GRAVE_DEBT, WITHER, POISON;

		/** The effect that carries it. */
		public Holder<MobEffect> effect() {
			return switch (this) {
				case NECROSIS -> EffectInit.necrosis;
				case BLOOD_LOSS -> EffectInit.blood_loss;
				case INSATIABLE_HUNGER -> EffectInit.insatiable_hunger;
				case GRAVE_DEBT -> EffectInit.grave_debt;
				case WITHER -> MobEffects.WITHER;
				case POISON -> MobEffects.POISON;
			};
		}
	}

	/** Most afflictions a body can carry at once. */
	public static final int MAX = Affliction.values().length;

	private MortemAfflictions() {
	}

	/** The afflictions {@code body} carries now. */
	public static Set<Affliction> on(LivingEntity body) {
		Set<Affliction> carried = EnumSet.noneOf(Affliction.class);
		if (body == null) return carried;
		for (Affliction affliction : Affliction.values()) {
			if (body.hasEffect(affliction.effect())) carried.add(affliction);
		}
		return carried;
	}

	/** How many afflictions {@code body} carries now, 0 to {@link #MAX}: the draw's A. */
	public static int count(LivingEntity body) {
		return count(on(body));
	}

	/** Whether {@code body} carries any affliction at all. */
	public static boolean afflicted(LivingEntity body) {
		return count(body) > 0;
	}

	/** How many of the afflictions are in {@code carried}. */
	public static int count(Set<Affliction> carried) {
		return carried == null ? 0 : Math.min(MAX, carried.size());
	}
}
