package com.vincenthuto.hemomancy.common.manipulation.moveset;

import java.util.List;
import java.util.Optional;

/**
 * How the Staff Cradle's choice of heavy resolves (the owner's correction, 2026-11-27). Pure: names, no game state.
 * The active Temper's heavy is the family chosen for it while that family is still a known heavy family of the Temper;
 * plain blood's whip when that was chosen and the Temper may choose it (Animus); else the first heavy family of the
 * Temper the player learned; else plain blood's whip. The candidates come in learning order and a new memory joins at
 * the end, so learning another heavy family away from the Cradle never changes which one plays (the spec: the Staff
 * keeps one moveset until the player goes back and changes it).
 */
public final class CradleMovesetRules {
	private CradleMovesetRules() {
	}

	/**
	 * The family whose kit fills {@code HEAVY} for the active Temper, or empty for plain blood's whip.
	 *
	 * @param chosen       the family chosen at the Cradle for the Temper, or blank
	 * @param candidates   the known heavy families of the Temper, in the order the player learned them
	 * @param plainWhip    plain blood's heavy owner, which a Temper that may choose it names to choose it
	 * @param plainAllowed whether this Temper may choose plain blood's whip over its families
	 */
	public static Optional<String> heavy(String chosen, List<String> candidates, String plainWhip, boolean plainAllowed) {
		if (chosen != null && !chosen.isBlank()) {
			if (plainAllowed && chosen.equals(plainWhip)) return Optional.empty();
			if (candidates.contains(chosen)) return Optional.of(chosen);
		}
		return candidates.isEmpty() ? Optional.empty() : Optional.of(candidates.getFirst());
	}

	/** Why choosing heavy {@code familyId} fails, as a lang key, or empty when it may be chosen. Blank clears the choice. */
	public static Optional<String> refusal(String familyId, List<String> candidates, String plainWhip, boolean plainAllowed,
			boolean heavyFamily, boolean ofTemper) {
		if (familyId == null || familyId.isBlank()) return Optional.empty();
		if (familyId.equals(plainWhip)) {
			return plainAllowed ? Optional.empty() : Optional.of("message.hemomancy.moveset.cradle.plain_whip_not_this_temper");
		}
		if (!heavyFamily) return Optional.of("message.hemomancy.moveset.cradle.not_a_heavy");
		if (!ofTemper) return Optional.of("message.hemomancy.moveset.cradle.heavy_other_temper");
		if (!candidates.contains(familyId)) return Optional.of("message.hemomancy.moveset.cradle.heavy_unknown");
		return Optional.empty();
	}
}
