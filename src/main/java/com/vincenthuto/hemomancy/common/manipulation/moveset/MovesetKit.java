package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * What a registry entry puts into the weapon grip's slots: a light strike, a held move for {@code HEAVY} and for
 * {@code GUARD}, and a movement move for {@code MOVE}. A slot the kit leaves empty is answered by its Temper's school
 * move, else plain blood's. Built once per entry, in {@code ManipulationInit} ({@code setKit}), beside where its verb
 * Sculptings are attached, and read only through {@link Moveset}. A school owner supplies its school move through its
 * own kit, so registering it as one only points at it.
 */
public final class MovesetKit {
	private final LightStrike light;
	private final Map<MovesetSlot, KitMove> held;
	private final MoveStrike move;
	private final List<String> offers;
	private final List<MovesetGesture> gestures;

	private MovesetKit(LightStrike light, Map<MovesetSlot, KitMove> held, MoveStrike move, List<String> offers,
			List<MovesetGesture> gestures) {
		this.light = light;
		this.held = held;
		this.move = move;
		this.offers = offers;
		this.gestures = gestures;
	}

	public static Builder of() {
		return new Builder();
	}

	public Optional<LightStrike> light() {
		return Optional.ofNullable(light);
	}

	/** The held move in {@code slot}; only {@code HEAVY} and {@code GUARD} ever hold one. */
	public Optional<KitMove> held(MovesetSlot slot) {
		return Optional.ofNullable(held.get(slot));
	}

	/** The movement key's move, in place of plain blood's rush or latch (stage 3). */
	public Optional<MoveStrike> move() {
		return Optional.ofNullable(move);
	}

	/**
	 * Memories outside the family whose move this kit carries as a choice of the family's own (stage 3: the Hunger's
	 * communion). The Reliquary's fan offers them beside the forms, and the family's variant slot may hold one.
	 */
	public List<String> offers() {
		return offers;
	}

	/**
	 * How the kit's slots are played (closing pass): every gesture it declares, in the order declared, each with the
	 * memory that answers it. What the Reliquary, the radial and the HUD show; read through {@link Moveset#gestures}.
	 */
	public List<MovesetGesture> gestures() {
		return gestures;
	}

	/** The gestures the kit declares for {@code slot}, in order. */
	public List<MovesetGesture> gestures(MovesetSlot slot) {
		return gestures.stream().filter(gesture -> gesture.slot() == slot).toList();
	}

	/** Whether the kit has a move of its own for {@code slot}. */
	public boolean fills(MovesetSlot slot) {
		return switch (slot) {
			case LIGHT -> light != null;
			case MOVE -> move != null;
			default -> held.containsKey(slot);
		};
	}

	public static final class Builder {
		private LightStrike light;
		private final Map<MovesetSlot, KitMove> held = new EnumMap<>(MovesetSlot.class);
		private MoveStrike move;
		private final List<String> offers = new ArrayList<>();
		private final List<MovesetGesture> gestures = new ArrayList<>();

		private Builder() {
		}

		public Builder light(LightStrike strike) {
			this.light = strike;
			return this;
		}

		/** The held right click: {@code factory}'s Sculpting, owned and paid by {@code ownerId}. */
		public Builder heavy(String ownerId, Supplier<? extends VerbSculpting> factory) {
			return held(MovesetSlot.HEAVY, ownerId, factory);
		}

		/** The sneaking, held right click: {@code factory}'s Sculpting, owned and paid by {@code ownerId}. */
		public Builder guard(String ownerId, Supplier<? extends VerbSculpting> factory) {
			return held(MovesetSlot.GUARD, ownerId, factory);
		}

		/** The movement key: {@code factory}'s move, asked before plain blood's rush and latch. */
		public Builder move(Supplier<? extends MoveStrike> factory) {
			this.move = factory == null ? null : factory.get();
			return this;
		}

		/** A memory outside the family whose move this kit carries as a choice of its own (stage 3, the Hunger's communion). */
		public Builder offers(String ownerId) {
			if (ownerId != null && !ownerId.isBlank()) offers.add(ownerId);
			return this;
		}

		/** One way {@code slot} is played: {@code gesture}, answered by {@code ownerId}, said by {@code lineKey}. */
		public Builder gesture(MovesetSlot slot, MovesetGesture.Gesture gesture, String ownerId, String lineKey) {
			gestures.add(new MovesetGesture(slot, gesture, ownerId, lineKey));
			return this;
		}

		/** Every gesture in {@code declared}, in order (a table kept beside the kit's registration). */
		public Builder gestures(List<MovesetGesture> declared) {
			if (declared != null) gestures.addAll(declared);
			return this;
		}

		private Builder held(MovesetSlot slot, String ownerId, Supplier<? extends VerbSculpting> factory) {
			if (ownerId != null && factory != null) held.put(slot, new KitMove(ownerId, factory.get()));
			return this;
		}

		public MovesetKit build() {
			return new MovesetKit(light, Map.copyOf(held), move, List.copyOf(offers), List.copyOf(gestures));
		}
	}
}
