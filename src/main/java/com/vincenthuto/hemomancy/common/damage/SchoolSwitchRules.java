package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The switch reward's numbers (SS-9). A caster who carries a different school to a different enemy soon after their
 * last school hit is paid a little Temper of the new school, so killing quickly costs nothing: the first hit need only
 * have landed, not left a state behind.
 */
public final class SchoolSwitchRules {
	/** The new hit must land within this long of the last. */
	public static final int WINDOW_TICKS = 100;
	/** One reward in this long, however fast the caster alternates. */
	public static final int PACE_TICKS = 20;
	/** What a switch fills of the new hit's school. */
	public static final float FILL = 2.0F;
	/** How many attack roots a caster's record remembers, so a volley's late hits neither pay nor rewrite it. */
	public static final int ROOTS_KEPT = 16;

	private SchoolSwitchRules() {
	}

	/**
	 * Whether a school hit on {@code target} at {@code now} is a switch from the caster's last one: another enemy and
	 * another school, soon enough. A new school on the same enemy is mixing, and the same school on a new enemy is
	 * only moving on; neither is paid.
	 */
	public static boolean switched(@Nullable UUID lastTarget, @Nullable EnumBloodTemper lastSchool, long lastTick,
			UUID target, EnumBloodTemper school, long now) {
		if (lastTarget == null || lastSchool == null) return false;
		long since = now - lastTick;
		return since >= 0 && since <= WINDOW_TICKS && !lastTarget.equals(target) && lastSchool != school;
	}

	/** Whether a reward may be paid at {@code now} after one at {@code lastReward} (negative for never). */
	public static boolean paced(long now, long lastReward) {
		return lastReward < 0 || now - lastReward >= PACE_TICKS;
	}
}
