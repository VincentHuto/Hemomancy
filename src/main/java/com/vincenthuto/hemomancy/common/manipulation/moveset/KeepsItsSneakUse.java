package com.vincenthuto.hemomancy.common.manipulation.moveset;

/**
 * A Living weapon form whose item does something of its own on a sneaking use (blood moveset, stage 3), so sneak and
 * use stays the weapon's and never raises its Temper's school guard ({@link Moveset#formGuards}). A form's item without
 * this mark guards on sneak and use; its plain use stays its own.
 */
public interface KeepsItsSneakUse {
}
