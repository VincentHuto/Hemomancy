package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;

/**
 * A held move in a kit: the memory that must be known and that pays ({@code ownerId}, a registry name), and the
 * Sculpting that runs. The owner is usually the kit's own entry; a family entry may name its forms (the Ferric family's
 * spike run is owned and paid by Ferric Spikes).
 */
public record KitMove(String ownerId, VerbSculpting sculpting) {
}
