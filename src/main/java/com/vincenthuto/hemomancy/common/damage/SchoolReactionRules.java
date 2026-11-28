package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The numbers and the table of the opposite-school reactions (SS-5 to SS-7). A state struck by its opposite school is
 * spent in a burst for any caster; a full Phantasmal set's burst is the stronger one, and only that set takes the mix
 * bonus for any states on a body. A row names the states it needs, so a row of three can be added beside the pairs
 * and wins over them.
 */
public final class SchoolReactionRules {
	/** What each state of another school on the body adds to a direct hit. */
	public static final float MIX_PER_STATE = 0.05F;
	/** No more states than this feed the mix bonus: 20 percent. */
	public static final int MIX_STATES = 4;
	/** A burst deals this and the spent state's depth to the body that carried it. */
	public static final float BURST_BASE = 1.0F;
	public static final float BURST_MAX = 6.0F;
	/** The same for a full Phantasmal set, whose burst also lays the hit's state on every enemy it catches. */
	public static final float WORN_BURST_BASE = 3.0F;
	public static final float WORN_BURST_MAX = 8.0F;
	/** The burst reaches every enemy this near the body, for half. */
	public static final double BURST_RADIUS = 3.0D;
	/** One body bursts no sooner than this after its last. */
	public static final int GAP_TICKS = 60;
	/** What a conductive arc deals for a wearer; 2 for anyone else. */
	public static final float WEARER_ARC_DAMAGE = 3.0F;

	public enum Kind {
		/** The state is spent and bursts. */
		BURST,
		/**
		 * Ferric and Ductilis: the conductive arc is the reaction, and it runs itself. Since 2026-11-27 the arc fires only
		 * for a hit that carries Ductilis, so a plain Ferric hit on a Disrupted body reacts with nothing.
		 */
		ARC
	}

	/** A hit of {@code incoming} on a body carrying every state in {@code required}. */
	public record Row(EnumBloodTemper incoming, Set<SchoolState> required, Kind kind) {
	}

	/** One row a school: the state of its opposite. */
	public static final List<Row> ROWS = rows();

	private SchoolReactionRules() {
	}

	private static List<Row> rows() {
		List<Row> rows = new ArrayList<>();
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			EnumBloodTemper opposite = school.opposite();
			boolean conductive = school == EnumBloodTemper.FERRIC || school == EnumBloodTemper.DUCTILIS;
			rows.add(new Row(school, EnumSet.of(SchoolStates.primaryState(opposite)), conductive ? Kind.ARC : Kind.BURST));
		}
		return List.copyOf(rows);
	}

	/** The row a hit of {@code incoming} meets on a body carrying {@code present}: the one that needs the most states. */
	@Nullable
	public static Row find(EnumBloodTemper incoming, Set<SchoolState> present) {
		Row best = null;
		for (Row row : ROWS) {
			if (row.incoming() != incoming || !present.containsAll(row.required())) continue;
			if (best == null || row.required().size() > best.required().size()) best = row;
		}
		return best;
	}

	/** What a direct hit is multiplied by against a body carrying {@code states} states of other schools. */
	public static float mixMultiplier(int states) {
		return 1 + MIX_PER_STATE * Math.clamp(states, 0, MIX_STATES);
	}

	/** What a burst deals to the body whose state, {@code depth} deep, was spent; {@code worn} for a full Phantasmal set. */
	public static float burstDamage(int depth, boolean worn) {
		return Math.min(worn ? WORN_BURST_MAX : BURST_MAX, (worn ? WORN_BURST_BASE : BURST_BASE) + Math.max(0, depth));
	}

	/** What the same burst deals to each enemy caught beside it. */
	public static float splashDamage(int depth, boolean worn) {
		return burstDamage(depth, worn) / 2;
	}

	/** Whether a body that last burst at {@code last} (negative for never) may burst again at {@code now}. */
	public static boolean ready(long now, long last) {
		return last < 0 || now - last >= GAP_TICKS;
	}
}
