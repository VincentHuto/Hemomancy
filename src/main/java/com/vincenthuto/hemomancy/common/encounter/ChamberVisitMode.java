package com.vincenthuto.hemomancy.common.encounter;

public enum ChamberVisitMode {
	DREAM,
	CHAIR,
	ATTUNED,
	ADMIN,
	GUIDED;

	public boolean timed() {
		return this == DREAM || this == GUIDED;
	}
}
