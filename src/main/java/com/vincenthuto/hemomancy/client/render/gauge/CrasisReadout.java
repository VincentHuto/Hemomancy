package com.vincenthuto.hemomancy.client.render.gauge;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralConstitution;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralParoxysm;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.lang.ref.WeakReference;

/** Reads owner-only alignment and pools, and uses the public surge cue for the flare on any wearer. */
public final class CrasisReadout {
	private static WeakReference<Player> displayedPlayer = new WeakReference<>(null);
	private static CrasisDial.Easing easing = new CrasisDial.Easing();

	private CrasisReadout() {
	}

	public static CrasisDial dialFor(Player player) {
		boolean owner = player == Minecraft.getInstance().player;
		CrasisDial dial = owner ? local(player) : CrasisDial.idle();
		var cue = ManipulationVisualRenderer.liveCue(player.getId(), ManipulationVisuals.Form.PAROXYSM_SURGE);
		if (cue != null) dial = dial.flared(HumoralParoxysm.cueSchools(cue.count()));
		if (!owner) return dial;

		if (displayedPlayer.get() != player) {
			displayedPlayer = new WeakReference<>(player);
			easing = new CrasisDial.Easing();
		}
		return easing.sample(dial, AnimationTime.gameTimeAsDouble(player.level()), cue != null);
	}

	private static CrasisDial local(Player player) {
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		var temperament = HemoCapabilityAccess.getBloodTemperament(player);
		EnumBloodTemper[] schools = EnumBloodTemper.values();
		float[] shares = new float[schools.length];
		float[] pools = new float[schools.length];
		float[] caps = new float[schools.length];
		float grownTotal = 0.0F;
		for (EnumBloodTemper school : schools) {
			int i = school.ordinal();
			shares[i] = Math.max(0.0F, temperament.getBaseAlignment(school));
			grownTotal += shares[i];
			pools[i] = temper.get(school);
			caps[i] = TemperRules.cap(temperament.getAlignmentByTemper(school));
		}
		if (grownTotal > 0.0F) {
			for (int i = 0; i < shares.length; i++) {
				shares[i] = 100.0F * shares[i] / grownTotal;
			}
		}
		return CrasisDial.of(HumoralConstitution.of(player), shares, pools, caps,
				HemoCapabilityAccess.getBloodVolume(player).isActive());
	}
}
