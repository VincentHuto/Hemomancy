package com.vincenthuto.hemomancy.common.manipulation.moveset;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The order a slot is answered in (blood moveset, stage 3), with no registry or player: {@link Moveset} builds the
 * layers and this picks. The layers are, in order, the active family's own kit, the school move of the active family's
 * Temper, and plain blood's base owner; the first layer that is known and has a move for the slot answers. A layer
 * whose memory is not known is passed over, so a school move not yet learned falls to plain blood, never to nothing.
 */
public final class SlotResolution {
	private SlotResolution() {
	}

	/**
	 * One place a slot may be answered from: {@code owner} (the family, the school owner or the base owner, as the
	 * caller names it), its kit, and whether the player knows it.
	 */
	public record Layer<T>(T owner, MovesetKit kit, boolean known) {
		/** A layer for {@code owner} when it has a kit; empty otherwise, so a missing owner or kit is simply skipped. */
		public static <T> Optional<Layer<T>> of(T owner, Optional<MovesetKit> kit, boolean known) {
			return owner == null || kit.isEmpty() ? Optional.empty() : Optional.of(new Layer<>(owner, kit.get(), known));
		}
	}

	/** The move that answers and the layer it came from. */
	public record Answer<T, M>(T owner, M move) {
	}

	/** The held move ({@code HEAVY} or {@code GUARD}) of the first known layer that has one whose paying owner is known. */
	public static <T> Optional<Answer<T, KitMove>> held(List<Layer<T>> layers, MovesetSlot slot, Predicate<String> ownerKnown) {
		for (Layer<T> layer : layers) {
			if (!layer.known()) continue;
			Optional<KitMove> move = layer.kit().held(slot).filter(kitMove -> ownerKnown.test(kitMove.ownerId()));
			if (move.isPresent()) return Optional.of(new Answer<>(layer.owner(), move.get()));
		}
		return Optional.empty();
	}

	/**
	 * Every light strike that would take this click, in answer order, each once: the dispatcher strikes with the first
	 * and, when it declines, the next.
	 */
	public static <T> List<Answer<T, LightStrike>> lights(List<Layer<T>> layers, Predicate<LightStrike> wants) {
		List<Answer<T, LightStrike>> lights = new ArrayList<>();
		for (Layer<T> layer : layers) {
			if (!layer.known()) continue;
			Optional<LightStrike> strike = layer.kit().light().filter(wants);
			if (strike.isEmpty() || lights.stream().anyMatch(seen -> seen.move() == strike.get())) continue;
			lights.add(new Answer<>(layer.owner(), strike.get()));
		}
		return lights;
	}

	/** The movement move of the first known layer that has one; empty means plain blood's rush and latch. */
	public static <T> Optional<Answer<T, MoveStrike>> move(List<Layer<T>> layers) {
		for (Layer<T> layer : layers) {
			if (!layer.known()) continue;
			Optional<MoveStrike> move = layer.kit().move();
			if (move.isPresent()) return Optional.of(new Answer<>(layer.owner(), move.get()));
		}
		return Optional.empty();
	}

	/**
	 * The form a family entry answers with: {@code chosen} when it is a form of {@code baselineId} the player has
	 * available, else the baseline. A blank choice, a form of another family, and a form not (or no longer) unlocked
	 * all fall back to the baseline.
	 */
	public static String variant(String baselineId, String chosen, Predicate<String> formOfBaseline, Predicate<String> available) {
		if (chosen == null || chosen.isBlank() || chosen.equals(baselineId)) return baselineId;
		return formOfBaseline.test(chosen) && available.test(chosen) ? chosen : baselineId;
	}
}
