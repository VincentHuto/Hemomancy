package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who has traded damage with whom, and when (ground blood, stage 2): {@link SympathyService}'s fight memory, keyed by
 * UUID and kept by the level clock. An entry older than {@code keepTicks} no longer counts. Pure.
 */
final class FightMemory {
	/** Past this many bodies the memory drops the fights too old to matter, at most once a {@code keepTicks}. */
	static final int PRUNE_AT = 64;

	private final long keepTicks;
	private final Map<UUID, Map<UUID, Long>> fought = new HashMap<>();
	private long lastPrune;
	private int prunes;

	FightMemory(long keepTicks) {
		this.keepTicks = keepTicks;
	}

	/**
	 * {@code body} hurt or was hurt by {@code other} at {@code now}. A crowded memory is swept for fights past
	 * {@code keepTicks} at most once a {@code keepTicks} (or when the clock runs backward), never on every blow.
	 */
	void remember(UUID body, UUID other, long now) {
		fought.computeIfAbsent(body, key -> new HashMap<>()).put(other, now);
		if (fought.size() <= PRUNE_AT || now - lastPrune < keepTicks && now >= lastPrune) return;
		lastPrune = now;
		prunes++;
		for (Map<UUID, Long> others : fought.values()) others.values().removeIf(old -> now - old > keepTicks);
		fought.values().removeIf(Map::isEmpty);
	}

	/** Whether {@code body} and {@code other} traded damage within {@code keepTicks} of {@code now}. */
	boolean inFight(UUID body, UUID other, long now) {
		Map<UUID, Long> others = fought.get(body);
		Long at = others == null ? null : others.get(other);
		return at != null && now - at <= keepTicks;
	}

	/** Forgets {@code id} on both sides of every fight. */
	void forget(UUID id) {
		fought.remove(id);
		fought.values().forEach(others -> others.remove(id));
		fought.values().removeIf(Map::isEmpty);
	}

	boolean remembers(UUID id) {
		return fought.containsKey(id) || fought.values().stream().anyMatch(others -> others.containsKey(id));
	}

	void clear() {
		fought.clear();
		lastPrune = 0L;
	}

	/** Test hook: how many times the memory has been swept for old fights. */
	int prunes() {
		return prunes;
	}

	/** Test hook: how many bodies the memory holds. */
	int bodies() {
		return fought.size();
	}
}
