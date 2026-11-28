package com.vincenthuto.hemomancy.common.manipulation.moveset;

/**
 * The four inputs of the weapon grip. Each asks the active family for its move in that slot, and plain blood answers
 * when the family has none.
 */
public enum MovesetSlot {
	/** A left click: the whip tap, or the family's own light strike. */
	LIGHT,
	/** A held right click: the charged whip, or the family's held mechanic. */
	HEAVY,
	/** A sneaking, held right click: the blood guard, or the family's own wall. */
	GUARD,
	/** The movement key: rush, cling and tendon. */
	MOVE;

	public String langKey() {
		return "moveset.hemomancy.slot." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
