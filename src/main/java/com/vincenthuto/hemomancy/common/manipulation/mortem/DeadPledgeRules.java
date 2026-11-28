package com.vincenthuto.hemomancy.common.manipulation.mortem;

import java.util.Set;

/**
 * Pure numbers for the Dead Pledge, Mortem's school guard (blood moveset, stage 3; {@link DeadPledgeTally}). The caster
 * pledges their own body against the blows they take: while the pledge is open a blow's points are pledged instead of
 * landing; once it closes they are owed and fall due a little at a time; harming an afflicted body redeems them. Pledged
 * and owed together never pass the cap, the first instalment falls on the closing tick, the next pledge cannot be raised
 * for a while after each close, and owed points keep falling under any later pledge, so a pledge is never a way to hold
 * a blow off for good. Free of Minecraft types so the JVM tests read it.
 */
public final class DeadPledgeRules {
	/** Pledged and owed together never pass this. */
	public static final float CAP = 12.0F;
	/** A held pledge closes after this many ticks; one opened by the R cast after this many. */
	public static final int HELD_WINDOW = 80, CAST_WINDOW = 60;
	/** Ticks between the held pledge's upkeep pulses. */
	public static final int UPKEEP_CADENCE = 10;
	/** The held pledge's upkeep: a base each pulse, and a price for each point pledged since the last. */
	public static final double UPKEEP_ML = 4.0D, ML_PER_POINT = 3.0D;
	/** What falls due each instalment, and the ticks between instalments; the first falls on the closing tick. */
	public static final float FALL = 2.0F;
	public static final int FALL_CADENCE = 10;
	/** After each close the guard key answers with the plain block for this many ticks. */
	public static final int RERAISE_LOCKOUT = 40;
	/** What each point of final damage dealt to an afflicted body redeems, and what killing one redeems. */
	public static final float REDEEM_PER_POINT = 0.5F, REDEEM_ON_KILL = 3.0F;
	/** A striker within this many blocks (struck directly, not by a projectile) takes Necrosis for this long. */
	public static final double STRIKER_REACH = 4.0D;
	public static final int STRIKER_NECROSIS = 80;
	/** Walking pace while the pledge is held. */
	public static final double PACE = 0.75D;
	/** After a login the instalments wait this long before they fall again. */
	public static final int LOGIN_GRACE = 20;
	/** Damage types never pledged: they land as struck. */
	public static final Set<String> EXCLUDED_TYPES = Set.of("minecraft:starve", "minecraft:outside_border",
			"hemomancy:dead_pledge");

	/** The cue's timeline in ticks: the raise, a knot forming, an instalment sinking, a redeemed knot lifting. */
	public static final int RAISE_TICKS = 3, KNOT_TICKS = 5, SINK_TICKS = 8, REDEEM_TICKS = 10;
	/** How long the pledge's keyed cues live before a change refreshes them. */
	public static final int CUE_TICKS = 20;
	/** Points per knot on the forearm. */
	public static final float POINTS_PER_KNOT = 2.0F;

	private DeadPledgeRules() {
	}

	/** How much of a blow of {@code amount} the open pledge takes, with {@code pledged} and {@code owed} already held. */
	public static float deferred(float amount, float pledged, float owed) {
		return Math.max(0.0F, Math.min(Math.max(0.0F, amount), CAP - Math.max(0.0F, pledged) - Math.max(0.0F, owed)));
	}

	/**
	 * Whether a blow is never pledged: what bypasses invulnerability (the void, a kill command), a fall, drowning,
	 * starving, the world border, and the pledge's own instalments.
	 */
	public static boolean excluded(boolean bypassesInvulnerability, boolean fall, boolean drowning, String typeId) {
		return bypassesInvulnerability || fall || drowning || (typeId != null && EXCLUDED_TYPES.contains(typeId));
	}

	/** The held pledge's upkeep pulse, for {@code pointsSince} pledged since the last one. */
	public static double upkeep(float pointsSince) {
		return UPKEEP_ML + ML_PER_POINT * Math.max(0.0F, pointsSince);
	}

	/** The R cast's pledge is paid whole by its cast: its pulses charge nothing. */
	public static double castUpkeep() {
		return 0.0D;
	}

	/** Whether the upkeep falls due {@code sinceLast} ticks after the last. */
	public static boolean upkeepDue(long sinceLast) {
		return sinceLast >= UPKEEP_CADENCE;
	}

	/** Whether the pledge opened {@code openFor} ticks ago has run out its window (the held one's or the cast's). */
	public static boolean expired(long openFor, boolean cast) {
		return openFor >= (cast ? CAST_WINDOW : HELD_WINDOW);
	}

	/** What falls due on an instalment when {@code owed} is owed. */
	public static float instalment(float owed) {
		return Math.max(0.0F, Math.min(FALL, owed));
	}

	/** Whether an instalment falls {@code sinceLast} ticks after the last (the first falls at once on the close). */
	public static boolean falls(long sinceLast) {
		return sinceLast >= FALL_CADENCE;
	}

	/** Whether the guard key may raise a new pledge {@code sinceClose} ticks after the last closed (never: max). */
	public static boolean mayRaise(long sinceClose) {
		return sinceClose >= RERAISE_LOCKOUT;
	}

	/** What a blow that landed {@code dealt} on an afflicted body redeems, more when it killed. */
	public static float redeemed(float dealt, boolean killed) {
		return Math.max(0.0F, dealt) * REDEEM_PER_POINT + (killed ? REDEEM_ON_KILL : 0.0F);
	}

	/** The two counts after {@code amount} is redeemed: owed first, then pledged. {@code {pledged, owed}}. */
	public static float[] redeem(float pledged, float owed, float amount) {
		float left = Math.max(0.0F, amount);
		float fromOwed = Math.min(Math.max(0.0F, owed), left);
		left -= fromOwed;
		float fromPledged = Math.min(Math.max(0.0F, pledged), left);
		return new float[] { Math.max(0.0F, pledged) - fromPledged, Math.max(0.0F, owed) - fromOwed };
	}

	/** Whether the striker of a met blow takes Necrosis: struck in reach by a living body itself, not a projectile. */
	public static boolean marksStriker(boolean livingStriker, boolean projectile, double distance) {
		return livingStriker && !projectile && distance <= STRIKER_REACH;
	}

	/** Knots on the forearm for {@code points}: one per two points, any part of one a knot. */
	public static int knots(float points) {
		return points <= 1.0E-4F ? 0 : (int) Math.ceil(points / POINTS_PER_KNOT);
	}

	/** What a logout saves: everything pledged and owed, as owed. */
	public static float saved(float pledged, float owed) {
		return Math.min(CAP, Math.max(0.0F, pledged) + Math.max(0.0F, owed));
	}
}
