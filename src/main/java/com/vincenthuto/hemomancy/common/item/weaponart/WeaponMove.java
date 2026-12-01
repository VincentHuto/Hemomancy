package com.vincenthuto.hemomancy.common.item.weaponart;

/**
 * One move of a weapon art, in plain numbers. It winds up for {@code windup} ticks, strikes for {@code strike} ticks
 * (each target once), then recovers for {@code recovery}; a light press up to {@code chainWindow} ticks after it ends
 * takes the next link. {@code damage} multiplies the weapon's own hit; {@code lunge} pushes the wielder forward (blocks
 * per tick) on its strike ticks; {@code slow} takes that share off their walking pace during the wind-up.
 * {@code followsLook} measures the shape from the look each strike tick rather than from where the move began, and
 * {@code trail} asks the client to draw the blade's path.
 */
public record WeaponMove(String id, int windup, int strike, int recovery, int chainWindow, HitShape shape, float damage,
		float knockback, double lunge, float slow, boolean followsLook, boolean trail) {
	public int total() {
		return windup + strike + recovery;
	}

	public boolean striking(int tick) {
		return tick >= windup && tick < windup + strike;
	}
}
