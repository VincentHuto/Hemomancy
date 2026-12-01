package com.vincenthuto.hemomancy.common.item.weaponart;

/** A move answered by holding use: nothing before {@code minHold} ticks, its full weight at {@code fullHold}. */
public record HeldMove(WeaponMove move, int minHold, int fullHold) { }
