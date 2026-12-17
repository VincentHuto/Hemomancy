package com.vincenthuto.hemomancy.common.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

/**
 * Mnemonic Drowning (2026-12-10): the mark of striking a Mnemonic Whale with the Living Harpoon. The whales are loud in
 * the player's blood and drown out their craft. The effect only shows the mark; the mark itself is saved on the player
 * ({@code WhaleSin}), which puts the effect back if anything strips it. Nothing cures it: not milk, not a totem.
 */
public class MnemonicDrowningEffect extends MobEffect {
	public MnemonicDrowningEffect(MobEffectCategory category, int color) {
		super(category, color);
	}

	@Override
	public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance instance) {
		// No cures: a fresh recording brought to a Voyager or the Mnemonist's tithe lifts it.
	}
}
