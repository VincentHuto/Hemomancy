package com.vincenthuto.hemomancy.common.encounter;

public final class ChamberVisitRules {
	private ChamberVisitRules() {
	}

	public static double dreamChance(int priorFailedAttempts, boolean firstDreamSeen) {
		if (firstDreamSeen) return 0.25D;
		return switch (Math.max(0, priorFailedAttempts)) {
			case 0 -> 0.35D;
			case 1 -> 0.65D;
			default -> 1.0D;
		};
	}

	public static int durationTicks(int degree, ChamberVisitMode mode, boolean attuned) {
		if (mode == ChamberVisitMode.GUIDED) return 2_400;
		if (mode == ChamberVisitMode.DREAM && !attuned) return Math.max(1, Math.min(2, degree)) * 1_200;
		// A Seat visit, attuned or not, runs on no clock: it ends at the paired Seat (owner's ruling, 2026-11-29).
		return 0;
	}

	public static int radiusForDegree(int degree) {
		return Math.max(3, Math.min(10, degree + 2));
	}

	public static boolean ordinaryBedDreamEligible(int degree, boolean activeVisit, boolean activeProjection) {
		return degree >= 1 && degree <= 2 && !activeVisit && !activeProjection;
	}

	public static boolean canBuild(ChamberVisitMode mode) {
		return mode != ChamberVisitMode.DREAM && mode != ChamberVisitMode.GUIDED;
	}

	public static boolean canMoveItems(ChamberVisitMode mode) {
		return mode != ChamberVisitMode.DREAM && mode != ChamberVisitMode.GUIDED;
	}

	public static boolean isProtected(ChamberVisitMode mode) {
		return mode == ChamberVisitMode.DREAM || mode == ChamberVisitMode.GUIDED
				|| mode == ChamberVisitMode.CHAIR;
	}
}
