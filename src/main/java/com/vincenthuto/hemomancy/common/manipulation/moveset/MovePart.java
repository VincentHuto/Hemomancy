package com.vincenthuto.hemomancy.common.manipulation.moveset;

/** The three things the movement key does, each owned and paid by its own memory. */
public enum MovePart {
	/** A press: a short burst along the move input. */
	RUSH,
	/** Still held at a wall or ceiling: the player roots to it. */
	CLING,
	/** Still held, aimed at a far face: a line is thrown and hauls. */
	TENDON
}
