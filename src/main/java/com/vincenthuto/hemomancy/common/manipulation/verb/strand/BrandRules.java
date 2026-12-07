package com.vincenthuto.hemomancy.common.manipulation.verb.strand;

/**
 * The brand Blood Binding lays: a mark on a creature that names the caster, and Absorption then reaches it from twice
 * as far and picks it before anything nearer. The strand that set a brand by being held on a creature was retired with
 * the other strand kits (2026-12-06); what is left is how long a brand lasts and how far it lets Absorption reach.
 */
public final class BrandRules {
	/** How long a set brand lasts. */
	public static final int BRAND_TICKS = 600;
	/** A branded creature is valid for Absorption at this many times the reach. */
	public static final double ABSORPTION_REACH = 2.0D;

	private BrandRules() {
	}

	/** Whether a brand set at {@code setAt} still holds at {@code now}. */
	public static boolean holds(long until, long now) {
		return now < until;
	}
}
