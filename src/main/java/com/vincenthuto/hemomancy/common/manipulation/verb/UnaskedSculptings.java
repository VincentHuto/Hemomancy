package com.vincenthuto.hemomancy.common.manipulation.verb;

import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The memories that answer a verb unasked (blood moveset, stage 2: the target decides): with nothing selected on the
 * radial, each tick asks every known memory in this order and the first whose narrowed claim
 * ({@link VerbSculpting#answersUnasked}) takes the aim runs. Where two would answer, the order decides; to get the
 * other, the player selects it. The order is registered from {@code ManipulationInit} only, so this class names no
 * manipulation. A memory with a verb Sculpting that is in neither order is selection-only: it acts on any block face and
 * would swallow every pour, so it answers only when selected.
 */
public final class UnaskedSculptings {
	private static final Map<Verb, List<BloodManipulation>> ORDER = new EnumMap<>(Verb.class);

	private UnaskedSculptings() {
	}

	/** Sets the order in which {@code verb}'s unasked memories are asked. From {@code ManipulationInit} only. */
	public static void register(Verb verb, BloodManipulation... inOrder) {
		List<BloodManipulation> order = new ArrayList<>(inOrder.length);
		for (BloodManipulation manipulation : inOrder) {
			if (manipulation != null && !order.contains(manipulation)) order.add(manipulation);
		}
		ORDER.put(verb, List.copyOf(order));
	}

	/** The registered order for {@code verb}. */
	public static List<BloodManipulation> order(Verb verb) {
		return ORDER.getOrDefault(verb, List.of());
	}

	/**
	 * Every Sculpting of {@code verb} the player's known (and, for a family form, unlocked) memories in the order have,
	 * in that order and each memory's own claim order, marked to claim through {@link VerbSculpting#answersUnasked}.
	 * Empty for an onlooker, whose memories this client does not hold. Safe on both sides.
	 */
	public static List<SculptingDispatcher.Selected> candidates(Player player, Verb verb) {
		List<SculptingDispatcher.Selected> candidates = new ArrayList<>();
		for (BloodManipulation manipulation : order(verb)) {
			if (!Moveset.knows(player, manipulation)) continue;
			for (VerbSculpting sculpting : manipulation.getSculptings(verb)) {
				candidates.add(SculptingDispatcher.Selected.unasked(manipulation, sculpting));
			}
		}
		return candidates;
	}

	/** Whether {@code registered} has a verb Sculpting and is in no registered order: it answers only when selected. */
	public static boolean selectedOnly(BloodManipulation registered) {
		if (registered == null) return false;
		boolean sculpts = !registered.getSculptings(Verb.PROJECT).isEmpty() || !registered.getSculptings(Verb.ABSORB).isEmpty();
		if (!sculpts) return false;
		for (List<BloodManipulation> order : ORDER.values()) {
			if (order.contains(registered)) return false;
		}
		return true;
	}
}
