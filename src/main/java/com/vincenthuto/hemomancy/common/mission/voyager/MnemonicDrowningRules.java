package com.vincenthuto.hemomancy.common.mission.voyager;

/**
 * Mnemonic Drowning's numbers (2026-12-10): while the whales are loud in a player's blood, every manipulation costs a
 * tenth more and deals a fifth less; the Mnemonist lifts the mark for a blood tithe and one Mnemonic Ambergris. The two
 * modifiers are the owner's; the tithe is a first guess for play and tune.
 */
public final class MnemonicDrowningRules {
	public static final double COST_MULTIPLIER = 1.10, DAMAGE_MULTIPLIER = 0.80, TITHE_ML = 1500;

	private MnemonicDrowningRules() {
	}

	/** The manipulation cost ledger's row: a tenth more while drowning. */
	public static double cost(boolean drowning) {
		return drowning ? COST_MULTIPLIER : 1.0;
	}

	/** Every school-tagged hit a drowning player owns lands a fifth softer. */
	public static double damage(boolean drowning) {
		return drowning ? DAMAGE_MULTIPLIER : 1.0;
	}

	/** The tithe is taken whole or not at all: from a marked player carrying Mnemonic Ambergris who can pay all of it. */
	public static boolean canTithe(boolean drowning, boolean hasAmbergris, boolean canPayInFull) {
		return drowning && hasAmbergris && canPayInFull;
	}
}
