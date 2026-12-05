package com.vincenthuto.hemomancy.common.item.harbinger.tool;

import com.vincenthuto.hemomancy.common.util.HemoEasing;

/**
 * The numbers of the Crasis Gauge's glance (2026-12-03). The wrist rises over {@link #RAISE_TICKS} and falls the same
 * way, eased; any action lowers it and latches it down until the key is let go and pressed again. Pure.
 */
public final class CrasisGlanceRules {
	public static final int RAISE_TICKS = 7;

	private CrasisGlanceRules() {
	}

	/** The raise's level after one tick toward up ({@code raising}) or down, 0 to 1. */
	public static float step(float level, boolean raising) {
		float next = level + (raising ? 1.0F : -1.0F) / RAISE_TICKS;
		return Math.clamp(next, 0.0F, 1.0F);
	}

	/** How far the arm is raised at {@code level}: slow out of rest and slow into view. */
	public static float eased(float level) {
		return HemoEasing.smoothstep(Math.clamp(level, 0.0F, 1.0F));
	}

	/** Whether the wrist rises: the key held, and no action has latched it down since the key was pressed. */
	public static boolean raising(boolean keyDown, boolean latched) {
		return keyDown && !latched;
	}

	/**
	 * Whether a hit landed since last tick: the hurt time rose. Read against last tick's value, since by the time a
	 * client tick reads it the level tick has already counted it down once.
	 */
	public static boolean hitTaken(int previousHurtTime, int hurtTime) {
		return hurtTime > previousHurtTime;
	}

	/** The latch after this tick: it holds while the key stays down, and clears when it is let go. */
	public static boolean latched(boolean latched, boolean keyDown) {
		return latched && keyDown;
	}
}
