package com.vincenthuto.hemomancy.common.manipulation.moveset;

/**
 * What a memory's R press does, declared on its registration in {@code ManipulationInit} ({@code setKeyPress}) and
 * read by {@link ReliquaryPool} to decide whether the Reliquary equips it and what R does with it, so the moveset names no
 * manipulation (closing pass, review fixes).
 */
public enum KeyPress {
	/** It casts on R: the default. */
	CASTS,
	/** Its R press only says it has nothing to cast: it answers through its verbs or its kit. */
	REFUSES,
	/** A Living Staff weapon form: known, never equipped or cast; G flicks the Cradle Temper's form (2026-11-28). */
	WEAPON_FORM,
	/** A verb's cell hand, conjured by picking its verb on the radial's inner ring, never by R. */
	VERB_HAND
}
