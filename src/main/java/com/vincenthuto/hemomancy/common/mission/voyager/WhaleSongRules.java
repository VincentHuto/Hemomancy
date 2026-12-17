package com.vincenthuto.hemomancy.common.mission.voyager;

/**
 * The Long Dive's numbers and gates (2026-12-10): who may record a whale's song and why, when a second beside a whale
 * counts, and who is credited for hearing it played. Every number is a first guess for play and tune.
 */
public final class WhaleSongRules {
	/** How near a living Mnemonic Whale the recorder must swim, in blocks. */
	public static final double RECORD_RANGE = 12;
	/** Time beside a whale a recording takes, in total: 60 seconds. */
	public static final int RECORD_TICKS = 1200;
	/** How near a playing Clairaudiograph a listener must stand to be credited. */
	public static final double HEAR_RADIUS = 8;

	/** Why a player may record now: the quest's step 2, atoning for the whale sin, replacing a lost charm, or not at all. */
	public enum Reason { QUEST, ATONE, REPLACE, NONE }

	private WhaleSongRules() {
	}

	/**
	 * QUEST: the Long Dive is taken and its song not yet recorded. ATONE: marked with Mnemonic Drowning. REPLACE: the
	 * charm was earned and is gone. A recording carved, not handed in and still carried, or a charm still had, records
	 * nothing; a carved recording that is no longer carried may be carved again, as a lost one is replaced.
	 */
	public static Reason mayRecord(boolean accepted, boolean recorded, boolean carriesSong, boolean charmEarned, boolean drowning,
			boolean hasCharm) {
		if (recorded && carriesSong) return Reason.NONE;
		if (drowning) return Reason.ATONE;
		if (charmEarned) return hasCharm ? Reason.NONE : Reason.REPLACE;
		return accepted ? Reason.QUEST : Reason.NONE;
	}

	/** A second counts for a player who may record, in water, holding a blank Ambergris Cylinder, near a whale. */
	public static boolean recordsThisTick(Reason reason, boolean inWater, boolean holdsBlankAmbergrisCylinder, double distanceToWhale) {
		return reason != Reason.NONE && inWater && holdsBlankAmbergrisCylinder && distanceToWhale <= RECORD_RANGE;
	}

	/** Step 3: a player on the quest with a recording carved, not yet credited, hears it played. */
	public static boolean mayHear(boolean accepted, boolean recorded, boolean heard) {
		return accepted && recorded && !heard;
	}
}
