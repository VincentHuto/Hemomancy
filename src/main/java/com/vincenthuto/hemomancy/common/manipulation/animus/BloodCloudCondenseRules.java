package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The Blood Cloud family's heavy as plain numbers (blood moveset, stage 3). A quick release lobs the cloud (or, with
 * Pursuing unlocked and a creature in the crosshair, the pursuing one), each through its own cast. Held past the quick
 * window, the hold condenses a cloud where it formed (or takes over the caster's own standing lob) and feeds it: it
 * never moves, grows wider and rains harder the longer it is fed, each drop a direct hit that lays Sanguine Pressure.
 * Release bursts it. Every number is a first value.
 */
public final class BloodCloudCondenseRules {
	/** Ticks between feeding pulses once the cloud has formed. */
	public static final int CADENCE = 10;
	/** The free pulses that keep the hold open before it forms: every tick, as Blood Shot's charge. */
	public static final int OPEN_CADENCE = 1;
	public static final double FORM_PRICE = 100.0D;
	/** The forming price's Temper band is read over one second. */
	public static final int FORM_PRICE_CADENCE = 20;
	public static final double FEED_PRICE = 15.0D;
	/** A swollen cloud's feeding pulse, paid through Expansive Blood Cloud. */
	public static final double EXPANSIVE_FEED_PRICE = 20.0D;
	/** Sanguine Tempest's price, paid as one pulse over this long a band when the accent breaks the cloud. */
	public static final int TEMPEST_PRICE_CADENCE = 40;
	/** A Tempest broken from the condensed cloud: the radius and life Sanguine Tempest's own cast gives one. */
	public static final double TEMPEST_RADIUS = 3.0D;
	public static final int TEMPEST_TICKS = 160;
	/** A creature this close in the crosshair turns a quick release into the pursuing lob. */
	public static final double PURSUE_RANGE = 12.0D;
	/** How true the crosshair must be on the creature (the cosine of the cone's half-angle). */
	public static final double PURSUE_AIM_DOT = 0.97D;
	/** The caster's own standing lob within this range, crossed by the look, is taken over rather than a new cloud formed. */
	public static final double TAKE_OVER_RANGE = 16.0D;
	/** The aim's block is found this far out; with none, the cloud forms {@link #OPEN_AIR_DISTANCE} along the look. */
	public static final double BLOCK_CLIP = 16.0D;
	public static final double OPEN_AIR_DISTANCE = 8.0D;
	/** The cloud forms this high above the aimed block. */
	public static final double FORM_HEIGHT = 3.0D;
	public static final double FORM_RADIUS = 1.25D;
	public static final double GROWTH_PER_PULSE = 0.25D;
	public static final double MAX_RADIUS = 2.5D;
	/** Fed this long with Expansive unlocked, the cloud swells to {@link #SWELL_RADIUS} over {@link #SWELL_TICKS}. */
	public static final int FULL_CHARGE_TICKS = 40;
	public static final double SWELL_RADIUS = 4.0D;
	public static final int SWELL_TICKS = 10;
	/** The rain's interval at forming, from {@link #QUICKER_AT}, and from {@link #QUICKEST_AT} ticks fed. */
	public static final int SLOW_INTERVAL = 30;
	public static final int QUICKER_INTERVAL = 20;
	public static final int QUICKEST_INTERVAL = 15;
	public static final int QUICKER_AT = 20;
	public static final int QUICKEST_AT = 40;
	/** Each rain hit, times Crimson Mastery. */
	public static final double RAIN_DAMAGE = 1.5D;
	/** A cloud fed this long from forming rains out by itself; a swollen one lasts {@link #SWOLLEN_LIFE_TICKS}. */
	public static final int LIFE_TICKS = 100;
	public static final int SWOLLEN_LIFE_TICKS = 120;
	/** The cloudburst: how long it rains out, at half the interval it had. */
	public static final int RAIN_OUT_TICKS = 20;
	/** A condensed cloud nobody has fed for this long rains out by itself (its caster let go, died or left). */
	public static final int UNFED_GRACE_TICKS = 3;
	/** How fast the caster walks while feeding the cloud, as a share of their pace. */
	public static final double PACE = 0.75D;

	private BloodCloudCondenseRules() {
	}

	/** Whether a hold let go after {@code heldTicks} lobs the cloud rather than condensing one: the shared quick window. */
	public static boolean quickRelease(int heldTicks) {
		return MovesetTuning.quickRelease(heldTicks);
	}

	/** Whether the hold condenses now: the first tick past the quick window. */
	public static boolean formsAt(int heldTicks) {
		return heldTicks == Math.max(1, MovesetTuning.get().quickReleaseTicks());
	}

	/** Whether a quick release lobs the pursuing cloud: its form unlocked and a creature in the crosshair. */
	public static boolean pursues(boolean pursuingUnlocked, boolean creatureAimed) {
		return pursuingUnlocked && creatureAimed;
	}

	/**
	 * Where a new cloud forms: {@link #FORM_HEIGHT} above the aimed block's top ({@code blockTop}, the hit block's upper
	 * face centre), or {@link #OPEN_AIR_DISTANCE} along the look with no block in reach.
	 */
	public static Vec3 formPoint(Vec3 eye, Vec3 look, @Nullable Vec3 blockTop) {
		if (blockTop != null) return blockTop.add(0.0D, FORM_HEIGHT, 0.0D);
		Vec3 unit = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
		return eye.add(unit.scale(OPEN_AIR_DISTANCE));
	}

	/** Whether a standing cloud at {@code centre} of {@code radius} is crossed by the look and close enough to take over. */
	public static boolean takesOver(Vec3 eye, Vec3 look, Vec3 centre, double radius) {
		if (eye.distanceTo(centre) > TAKE_OVER_RANGE) return false;
		Vec3 unit = look.lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 0.0D, 1.0D) : look.normalize();
		Vec3 to = centre.subtract(eye);
		double along = to.dot(unit);
		if (along < 0.0D) return false;
		return to.subtract(unit.scale(along)).length() <= radius;
	}

	/**
	 * The fed cloud's radius after {@code paidFeeds} feeding pulses, each counted at the work share it bought (a dry
	 * pulse grows it less).
	 */
	public static double radius(double paidFeeds) {
		return Math.min(MAX_RADIUS, FORM_RADIUS + GROWTH_PER_PULSE * Math.max(0.0D, paidFeeds));
	}

	/** The radius {@code swellTicks} into the swell, from {@code from} to {@link #SWELL_RADIUS}. */
	public static double swollen(double from, int swellTicks) {
		double t = Math.max(0.0D, Math.min(1.0D, swellTicks / (double) SWELL_TICKS));
		return from + (SWELL_RADIUS - from) * t;
	}

	/** Whether the cloud swells now: fed to the full charge with Expansive unlocked. */
	public static boolean swells(int fedTicks, boolean expansiveUnlocked) {
		return expansiveUnlocked && fedTicks >= FULL_CHARGE_TICKS;
	}

	/** A feeding pulse's price: Expansive's once the cloud swells. */
	public static double feedPrice(boolean swollen) {
		return swollen ? EXPANSIVE_FEED_PRICE : FEED_PRICE;
	}

	/** Whether a feeding pulse falls due {@code fedTicks} after forming (the forming price paid the first). */
	public static boolean feedDue(int fedTicks) {
		return fedTicks > 0 && fedTicks % CADENCE == 0;
	}

	/** The rain's interval after {@code fedTicks} of feeding (a dry feed counts its work share of the ticks). */
	public static int rainInterval(int fedTicks) {
		if (fedTicks >= QUICKEST_AT) return QUICKEST_INTERVAL;
		return fedTicks >= QUICKER_AT ? QUICKER_INTERVAL : SLOW_INTERVAL;
	}

	/** The cloudburst's interval: half the fed one. */
	public static int burstInterval(int fedInterval) {
		return Math.max(1, fedInterval / 2);
	}

	/** How long a cloud may be fed from forming before it rains out by itself. */
	public static int lifeTicks(boolean swollen) {
		return swollen ? SWOLLEN_LIFE_TICKS : LIFE_TICKS;
	}

	public static boolean spent(int fedTicks, boolean swollen) {
		return fedTicks >= lifeTicks(swollen);
	}
}
