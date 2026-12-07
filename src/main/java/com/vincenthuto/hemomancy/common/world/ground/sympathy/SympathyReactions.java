package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Each school's three woken reactions (ground blood, stage 2), registered from {@code ManipulationInit} only, as a
 * school's moveset is, so the waking engine names no Temper. A Temper with nothing registered never wakes. A school whose
 * turned pool does something for its own spiller standing in it registers a {@link TurnedHost} beside them (stage 3).
 */
public final class SympathyReactions {
	private SympathyReactions() {
	}

	/** One school's reactions, one a step, and what its turned pool does by contact (null for nothing). */
	private record Ladder(WokenReaction slight, WokenReaction middle, WokenReaction major, @Nullable Touching touching) {
	}

	/** A turned pool's contact: {@code touch} for each enemy in it, at most once every {@code gapTicks}. */
	public record Touching(TurnedTouch touch, int gapTicks) {
	}

	private static final Map<EnumBloodTemper, Ladder> LADDERS = new EnumMap<>(EnumBloodTemper.class);
	/** What each school's turned pool does for its own spiller standing in it (stage 3); most schools have none. */
	private static final Map<EnumBloodTemper, TurnedHost> HOSTS = new EnumMap<>(EnumBloodTemper.class);

	/**
	 * {@code temper}'s blood wakes as {@code slight}, {@code middle} or {@code major} by its spiller's step; a pool it
	 * turned does nothing by contact.
	 */
	public static void register(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major) {
		LADDERS.put(temper, ladder(temper, slight, middle, major, null, 0));
	}

	/**
	 * {@code temper}'s blood wakes as {@code slight}, {@code middle} or {@code major} by its spiller's step, and a pool it
	 * turned passes each enemy standing in it to {@code touch} every {@code touchGapTicks}.
	 */
	public static void register(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major,
			TurnedTouch touch, int touchGapTicks) {
		LADDERS.put(temper, ladder(temper, slight, middle, major, touch, touchGapTicks));
	}

	private static Ladder ladder(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major,
			@Nullable TurnedTouch touch, int touchGapTicks) {
		if (temper == null || slight == null || middle == null || major == null) {
			throw new IllegalArgumentException("a school's waking needs a Temper and a reaction for each step");
		}
		if (touch != null && touchGapTicks <= 0) throw new IllegalArgumentException("a turned pool's touch needs a gap");
		return new Ladder(slight, middle, major, touch == null ? null : new Touching(touch, touchGapTicks));
	}

	/** The reaction {@code temper}'s blood wakes as at {@code step}; empty at {@link SympathyRules.Step#NONE} or unregistered. */
	public static Optional<WokenReaction> of(EnumBloodTemper temper, SympathyRules.Step step) {
		Ladder ladder = LADDERS.get(temper);
		if (ladder == null) return Optional.empty();
		return Optional.ofNullable(switch (step) {
			case NONE -> null;
			case SLIGHT -> ladder.slight();
			case MIDDLE -> ladder.middle();
			case MAJOR -> ladder.major();
		});
	}

	/** What a pool turned as {@code temper} does to an enemy standing in it; empty when nothing, or unregistered. */
	public static Optional<Touching> touch(EnumBloodTemper temper) {
		Ladder ladder = LADDERS.get(temper);
		return Optional.ofNullable(ladder == null ? null : ladder.touching());
	}

	/**
	 * A pool turned as {@code temper} passes its own spiller to {@code host} at each visit while they stand in it.
	 * Registered beside {@link #register}, from {@code ManipulationInit} only.
	 */
	public static void host(EnumBloodTemper temper, TurnedHost host) {
		if (temper == null || host == null) throw new IllegalArgumentException("a turned pool's host needs a Temper and a host");
		HOSTS.put(temper, host);
	}

	/** What a pool turned as {@code temper} does for its spiller standing in it; empty when nothing. */
	public static Optional<TurnedHost> host(EnumBloodTemper temper) {
		return Optional.ofNullable(temper == null ? null : HOSTS.get(temper));
	}

	/**
	 * Test hook: {@code temper} wakes as these reactions until the returned {@link Lent} is closed, which puts back what
	 * was registered before (or nothing). The swap is server-wide: hold it inside one synchronous block, or in a GameTest
	 * batch of its own.
	 */
	public static Lent lendForTest(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major) {
		return lend(temper, ladder(temper, slight, middle, major, null, 0));
	}

	/** {@link #lendForTest(EnumBloodTemper, WokenReaction, WokenReaction, WokenReaction)} with a turned pool's touch. */
	public static Lent lendForTest(EnumBloodTemper temper, WokenReaction slight, WokenReaction middle, WokenReaction major,
			TurnedTouch touch, int touchGapTicks) {
		return lend(temper, ladder(temper, slight, middle, major, touch, touchGapTicks));
	}

	/**
	 * Test hook: a pool turned as {@code temper} hosts its spiller with {@code host} until the returned {@link Lent} is
	 * closed, which puts back the earlier host (or none). The ladder is untouched; lend one beside it if the test needs it.
	 * Server-wide, as the ladder's lend is.
	 */
	public static Lent lendForTest(EnumBloodTemper temper, TurnedHost host) {
		if (temper == null || host == null) throw new IllegalArgumentException("a turned pool's host needs a Temper and a host");
		TurnedHost before = HOSTS.get(temper);
		HOSTS.put(temper, host);
		return () -> {
			if (before == null) HOSTS.remove(temper);
			else HOSTS.put(temper, before);
		};
	}

	private static Lent lend(EnumBloodTemper temper, Ladder ladder) {
		Ladder before = LADDERS.get(temper);
		LADDERS.put(temper, ladder);
		return () -> {
			if (before == null) LADDERS.remove(temper);
			else LADDERS.put(temper, before);
		};
	}

	/** A lent ladder; closing it puts the earlier one back. */
	@FunctionalInterface
	public interface Lent extends AutoCloseable {
		@Override
		void close();
	}
}
