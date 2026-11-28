package com.vincenthuto.hemomancy.common.mission.vicar;

public record FirstBloodcraftLedgerProgress(double absorbedMl, boolean formationProjected,
		boolean venousStoneProjected, boolean structureCrafted, boolean votaryReached) {
	/** Blood a Degree 1 player absorbs for the First Bloodcraft proof (NQ-10-1, 2026-11-25: 500 down to 150). */
	public static final int ABSORPTION_PROOF_ML = 150;

	public boolean absorptionDone() {
		return absorbedMl >= ABSORPTION_PROOF_ML;
	}

	public boolean readyForVicar() {
		return absorptionDone() && formationProjected && venousStoneProjected && structureCrafted;
	}

	public int completedProofs() {
		return (absorptionDone() ? 1 : 0) + (formationProjected ? 1 : 0)
				+ (venousStoneProjected ? 1 : 0) + (structureCrafted ? 1 : 0);
	}
}
