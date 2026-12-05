package com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * Where a body's grown alignment lands on the humoral compass ({@link HumoralRules#read}). {@code x} runs hot (+) to
 * cold (-), {@code y} wet (+) to dry (-); {@code imbalance} is the distance from the centre, 0 to 1, and {@code angle}
 * its direction in degrees. {@code coction} and {@code crisis} are the two bands' strengths, maturity included; an
 * {@linkplain #unsettled() unsettled} reading keeps its point and name but does nothing.
 */
public record HumoralReading(float x, float y, float imbalance, float angle, float maturity, Band band, float coction,
		float crisis, List<EnumBloodTemper> dominant, @Nullable Humor humor, @Nullable Quality running,
		boolean settled) {

	public enum Band {
		EUKRASIA, LEANING, DYSKRASIA;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The four humors by quadrant, and the four qualities for a point on an axis. */
	public enum Humor {
		SANGUINE, CHOLERIC, MELANCHOLIC, PHLEGMATIC, CALIDUM, HUMIDUM, FRIGIDUM, SICCUM;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** The quality a point off its quadrant's diagonal runs to. */
	public enum Quality {
		HOT, WET, COLD, DRY;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public HumoralReading {
		dominant = List.copyOf(dominant);
	}

	/** The same point and name with no effect: below the third Degree, or with inactive blood. */
	public HumoralReading unsettled() {
		return new HumoralReading(x, y, imbalance, angle, maturity, band, 0.0F, 0.0F, dominant, humor, running, false);
	}

	/** Whether {@code school} is one of the three a crisis drives. */
	public boolean dominates(EnumBloodTemper school) {
		return school != null && crisis > 0.0F && dominant.contains(school);
	}
}
