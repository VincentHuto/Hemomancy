package com.vincenthuto.hemomancy.common.item.weaponart;

/** Where a weapon-art move reaches on its strike ticks, measured from the wielder's feet along their look. */
public sealed interface HitShape {
	/** A fan in front of the wielder: everything within {@code radius} and half of {@code angleDegrees} of the look. */
	record Arc(double angleDegrees, double radius) implements HitShape { }

	/** A straight reach down the look: {@code length} ahead, {@code width} across. */
	record Line(double length, double width) implements HitShape { }

	/** Everything around the wielder within {@code radius}. */
	record Ring(double radius) implements HitShape { }

	/** What either shape takes, such as a slam's line and the ring where it lands. */
	record Both(HitShape first, HitShape second) implements HitShape { }
}
