package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import java.util.Set;

/**
 * Pure rules for Cautery, Flammeus's school guard (blood moveset, stage 3; owned and paid by Cauterizing Rebuke). The
 * guard takes less off a blow than the plain block, keeps what it takes as heat, drinks aimed fire whole, scalds a
 * striker once the heat runs high, and spends the bank on release as one slug of molten blood that splashes where it
 * lands. Heat lives inside one raise: it starts at nothing, the release spends it and a dropped guard loses it. Every
 * number is a first value.
 */
public final class CauteryRules {
	// ── The guard ──

	/** The share of a met blow taken off. */
	public static final double BLOCK_SHARE = 0.4D;
	/** Blood for each point taken off, as one pulse of Cauterizing Rebuke. */
	public static final double ML_PER_POINT = 3.0D;
	/** How far either side of the look a blow still counts as met. */
	public static final double ARC_DEGREES = 90.0D;
	/** The upkeep: one pulse at the raise, then one every second. */
	public static final double UPKEEP_ML = 3.0D;
	public static final int UPKEEP_CADENCE = 20;
	/** Walking pace while raised. */
	public static final double PACE = 0.45D;

	// ── Heat ──

	/** The most heat one raise banks. */
	public static final double HEAT_CAP = 12.0D;
	/** A blow met within this many ticks of the raise banks double: the hot raise. */
	public static final int HOT_RAISE_TICKS = 6;
	/** A raise begun within this many ticks of the last lower gets no hot raise. */
	public static final int HOT_RAISE_LOCKOUT = 10;
	public static final double HOT_MULTIPLIER = 2.0D;

	// ── The drink ──

	/** Blood for each point of aimed fire drunk whole. */
	public static final double DRINK_ML_PER_POINT = 1.5D;
	/**
	 * Fire that is never drunk and banks nothing: a burn on the caster's own body or under their feet (the school's own
	 * Searing, standing fire, lava, a campfire, a magma floor), whatever its tag.
	 */
	public static final Set<String> NEVER_DRUNK = Set.of("hemomancy:searing", "minecraft:on_fire", "minecraft:in_fire",
			"minecraft:hot_floor", "minecraft:campfire", "minecraft:lava");

	// ── The scald ──

	/** The heat from which a melee striker is scalded, and what each scald costs. */
	public static final double SCALD_HEAT = 6.0D;
	public static final double SCALD_COST = 1.0D;
	/** How close the striker must stand. */
	public static final double SCALD_REACH = 3.0D;
	/** The scald before Crimson Mastery, and the Searing it lays. */
	public static final float SCALD_DAMAGE = 1.0F;
	public static final int SCALD_SEARING_TICKS = 60;
	/** At most one scald a striker in this many ticks. */
	public static final int SCALD_GAP_TICKS = 10;
	/** The scald lands this many ticks after the blow, outside the damage stage. */
	public static final int SCALD_DELAY_TICKS = 1;

	// ── The vent ──

	/** A release with less heat than this vents nothing and costs nothing. */
	public static final double VENT_MIN_HEAT = 2.0D;
	public static final double VENT_BASE_DAMAGE = 1.0D, VENT_DAMAGE_PER_HEAT = 0.5D;
	public static final int VENT_BASE_SEARING = 40, VENT_SEARING_PER_HEAT = 10, VENT_MAX_SEARING = 160;
	public static final double VENT_BASE_KNOCKBACK = 0.3D, VENT_KNOCKBACK_PER_HEAT = 0.05D;
	/** The vent's price: so much blood a heat point, paid as one pulse read at {@link #VENT_CADENCE}. */
	public static final double VENT_ML_PER_HEAT = 2.0D;
	public static final int VENT_CADENCE = 20;
	/** From this heat the vent also burns one ailment out of the caster, for {@link #BURN_OUT_HEALTH}. */
	public static final double BURN_OUT_HEAT = 6.0D;
	public static final float BURN_OUT_HEALTH = 1.0F;
	/** The slug: blocks a tick, its reach before Sanguine Reach, and how wide it is. */
	public static final double SLUG_SPEED = 2.0D, SLUG_RANGE = 6.0D, SLUG_RADIUS = 0.3D;
	/** The splash: how deep its flat fan carries along the look, and its half-angle. */
	public static final double SPLASH_DEPTH = 3.0D, SPLASH_HALF_ANGLE = 50.0D;

	// ── Cues (the looks read these) ──

	/** The raised guard's cue lives this long and is re-sent on every pulse and every change of heat. */
	public static final int GUARD_CUE_TICKS = 30;
	public static final int DRINK_CUE_TICKS = 6;
	public static final int VENT_CUE_TICKS = 24;
	/** The smoke when a dropped guard loses its heat. */
	public static final int LOST_CUE_TICKS = 12;

	private CauteryRules() {
	}

	/**
	 * Whether a blow met {@code ticksSinceRaise} after the raise banks double. {@code ticksFromLastLower} is how long
	 * before this raise the last one was lowered, or below 0 when none was.
	 */
	public static boolean hotRaise(long ticksSinceRaise, long ticksFromLastLower) {
		return ticksSinceRaise >= 0 && ticksSinceRaise <= HOT_RAISE_TICKS
				&& (ticksFromLastLower < 0 || ticksFromLastLower >= HOT_RAISE_LOCKOUT);
	}

	/** The heat after {@code points} are taken off a blow: one a point, double in the hot raise, never past the cap. */
	public static double bank(double heat, double points, boolean hot) {
		return Math.max(0.0D, Math.min(HEAT_CAP, heat + Math.max(0.0D, points) * (hot ? HOT_MULTIPLIER : 1.0D)));
	}

	/**
	 * Whether a blow of the damage type {@code typeId} is aimed fire the guard drinks whole: tagged fire, carried by
	 * something that flew or struck ({@code direct}), from inside the arc, and never a burn in {@link #NEVER_DRUNK}.
	 */
	public static boolean drinks(String typeId, boolean fire, boolean direct, boolean inArc) {
		return fire && direct && inArc && !NEVER_DRUNK.contains(typeId);
	}

	public static double drinkPrice(double points) {
		return Math.max(0.0D, points) * DRINK_ML_PER_POINT;
	}

	public static double blockPrice(double points) {
		return Math.max(0.0D, points) * ML_PER_POINT;
	}

	/** Whether a melee striker is scalded at {@code heat}. */
	public static boolean scalds(double heat) {
		return heat >= SCALD_HEAT;
	}

	/** Whether the upkeep falls due {@code ticksSinceUpkeep} after the last one was paid (the raise pays the first). */
	public static boolean upkeepDue(long ticksSinceUpkeep) {
		return ticksSinceUpkeep >= UPKEEP_CADENCE;
	}

	/** Whether a striker last scalded at {@code last} (or never, when negative) may be scalded again at {@code now}. */
	public static boolean scaldReady(long last, long now) {
		return last < 0 || now - last >= SCALD_GAP_TICKS;
	}

	public static boolean vents(double heat) {
		return heat >= VENT_MIN_HEAT;
	}

	public static boolean burnsOut(double heat) {
		return heat >= BURN_OUT_HEAT;
	}

	public static double ventDamage(double heat) {
		return VENT_BASE_DAMAGE + VENT_DAMAGE_PER_HEAT * clampHeat(heat);
	}

	public static int ventSearingTicks(double heat) {
		return (int) Math.min(VENT_MAX_SEARING, Math.round(VENT_BASE_SEARING + VENT_SEARING_PER_HEAT * clampHeat(heat)));
	}

	public static double ventKnockback(double heat) {
		return VENT_BASE_KNOCKBACK + VENT_KNOCKBACK_PER_HEAT * clampHeat(heat);
	}

	public static double ventPrice(double heat) {
		return VENT_ML_PER_HEAT * clampHeat(heat);
	}

	/** The cosine of the splash's half-angle, for the shared cone gather. */
	public static double splashMinDot() {
		return Math.cos(Math.toRadians(SPLASH_HALF_ANGLE));
	}

	/** Ticks the slug flies before it splashes {@code distance} away: at least one. */
	public static int slugTicks(double distance) {
		return Math.max(1, (int) Math.ceil(Math.max(0.0D, distance) / SLUG_SPEED));
	}

	/** The guard cue's count: 1 + heat, rounded, so a cue at no heat is still positive. */
	public static int cueCount(double heat) {
		return 1 + (int) Math.round(clampHeat(heat));
	}

	/** The heat a guard cue's count carries. */
	public static int heatOf(int count) {
		return Math.max(0, Math.min((int) HEAT_CAP, count - 1));
	}

	private static double clampHeat(double heat) {
		return Math.max(0.0D, Math.min(HEAT_CAP, heat));
	}
}
