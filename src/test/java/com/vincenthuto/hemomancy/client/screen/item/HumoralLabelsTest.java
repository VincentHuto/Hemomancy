package com.vincenthuto.hemomancy.client.screen.item;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralRules;
import com.vincenthuto.hemomancy.support.EnglishText;
import org.junit.jupiter.api.Test;

import static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** The Constitution tab names a body the way the doctrine does. */
class HumoralLabelsTest {
	@Test
	void labelsReadAsTheDoctrineNamesThem() {
		assertEquals("Dyskrasia: Phlegmatic crisis, running cold", label(CONGEATIO, 100, TENEBRIS, 50));
		assertEquals("Leaning: Sanguine, running hot", label(ANIMUS, 100, FERRIC, 50));
		assertEquals("Eukrasia", label(FLAMMEUS, 100, CONGEATIO, 100));
		assertEquals("Dyskrasia: Calidum crisis", label(FLAMMEUS, 100));
		assertEquals("Dyskrasia: Choleric crisis", label(LUX, 130, FLAMMEUS, 60, FERRIC, 55, ANIMUS, 2, DUCTILIS, 2,
				MORTEM, 2, CONGEATIO, 2, TENEBRIS, 2));
	}

	private static String label(Object... pairs) {
		float[] grown = new float[EnumBloodTemper.values().length];
		for (int i = 0; i < pairs.length; i += 2) {
			grown[((EnumBloodTemper) pairs[i]).ordinal()] = ((Number) pairs[i + 1]).floatValue();
		}
		HumoralReading reading = HumoralRules.read(grown, new float[grown.length]);
		return EnglishText.render(HumoralLabels.label(reading));
	}
}
