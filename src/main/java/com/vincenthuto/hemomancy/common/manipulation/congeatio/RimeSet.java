package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import net.minecraft.world.entity.LivingEntity;

/**
 * Congeatio's reading of a body (blood moveset, stage 3): a body is <em>Set</em> once it carries three Rime levels, the
 * base cap, for every caster alike. Set is a reading, not a state of its own: the server reads the levels from the
 * effect, the client from the synced school-state icons ({@link SchoolStates#levels}). The school's moves treat a Set
 * body as already still: the hand closes on it at once, a drawn javelin goes through it, the course kicks off it.
 */
public final class RimeSet {
	/** The Rime levels at which a body reads as Set. */
	public static final int LEVELS = SchoolStateRules.BASE_CAP;

	private RimeSet() {
	}

	/** Whether {@code levels} of Rime read as Set. */
	public static boolean set(int levels) {
		return levels >= LEVELS;
	}

	/** Whether {@code body} is Set now, on either side. */
	public static boolean set(LivingEntity body) {
		return body != null && set(SchoolStates.levels(body, SchoolState.RIME));
	}
}
