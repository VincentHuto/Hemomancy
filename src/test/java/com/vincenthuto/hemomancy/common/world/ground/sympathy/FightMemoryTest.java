package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FightMemoryTest {
	private static final long KEEP = 200L;

	private static List<UUID> bodies(int count) {
		List<UUID> ids = new ArrayList<>();
		for (int i = 0; i < count; i++) ids.add(new UUID(7L, i));
		return ids;
	}

	@Test
	void aCrowdedMemoryIsSweptOnATimerNotOnEveryBlow() {
		FightMemory memory = new FightMemory(KEEP);
		UUID player = new UUID(1L, 1L);
		for (UUID body : bodies(300)) {
			memory.remember(body, player, 1_000L);
			memory.remember(player, body, 1_000L);
		}
		assertTrue(memory.prunes() <= 1, "the memory was swept " + memory.prunes() + " times inside one tick");
		for (long tick = 1_001L; tick < 1_000L + KEEP; tick++) memory.remember(player, new UUID(9L, tick), tick);
		assertTrue(memory.prunes() <= 2, "the memory was swept " + memory.prunes() + " times inside one keep span");
	}

	@Test
	void theSweepStillDropsOldFightsAndKeepsFreshOnes() {
		FightMemory memory = new FightMemory(KEEP);
		UUID player = new UUID(1L, 1L);
		List<UUID> old = bodies(100);
		for (UUID body : old) memory.remember(body, player, 0L);
		UUID fresh = new UUID(2L, 2L);
		memory.remember(fresh, player, 5L * KEEP);
		memory.remember(new UUID(3L, 3L), player, 6L * KEEP);
		assertTrue(memory.bodies() <= FightMemory.PRUNE_AT, "old fights outlived a sweep: " + memory.bodies() + " bodies");
		assertTrue(memory.inFight(fresh, player, 5L * KEEP + KEEP), "a fresh fight was forgotten");
		assertFalse(memory.inFight(old.getFirst(), player, 5L * KEEP), "a fight older than the keep span still counts");
	}

	@Test
	void forgettingABodyClearsBothSides() {
		FightMemory memory = new FightMemory(KEEP);
		UUID a = new UUID(1L, 1L), b = new UUID(2L, 2L);
		memory.remember(a, b, 10L);
		memory.remember(b, a, 10L);
		memory.forget(a);
		assertFalse(memory.remembers(a));
		assertEquals(0, memory.bodies());
	}
}
