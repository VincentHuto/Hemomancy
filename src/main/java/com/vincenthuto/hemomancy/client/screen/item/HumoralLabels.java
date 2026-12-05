package com.vincenthuto.hemomancy.client.screen.item;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading;
import net.minecraft.network.chat.Component;

/**
 * The name a humoral reading goes by: "Eukrasia", "Leaning: Sanguine, running hot", "Dyskrasia: Phlegmatic crisis,
 * running cold". The quadrant gives the humor, a point off the diagonal adds the quality it runs to, and a crisis is
 * called one.
 */
public final class HumoralLabels {
	private HumoralLabels() {
	}

	public static Component label(HumoralReading reading) {
		if (reading.band() == HumoralReading.Band.EUKRASIA || reading.humor() == null) {
			return Component.translatable("humoral.hemomancy.label.eukrasia");
		}
		boolean crisis = reading.band() == HumoralReading.Band.DYSKRASIA;
		Component name = Component.translatable("humoral.hemomancy.humor." + reading.humor().key());
		if (crisis) name = Component.translatable("humoral.hemomancy.label.crisis", name);
		if (reading.running() != null) {
			name = Component.translatable("humoral.hemomancy.label.running", name,
					Component.translatable("humoral.hemomancy.quality." + reading.running().key()));
		}
		return Component.translatable(crisis ? "humoral.hemomancy.label.dyskrasia" : "humoral.hemomancy.label.leaning",
				name);
	}
}
