package com.vincenthuto.hemomancy.common.manipulation.moveset;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/**
 * What plain blood's guard memory lends the raised guard: its parry window, opened as its cast opens it and charged only
 * when it catches something ({@link GuardService#parryLanded}). Registered beside that memory in {@code ManipulationInit}
 * ({@link Moveset#registerParry}), so the guard reaches the parry through what was registered, never by class.
 *
 * @param open            opens the window for the player now, as the memory's cast does, charging nothing
 * @param chargeableTicks how long after it opened a window may still be charged
 */
public record GuardParry(Consumer<ServerPlayer> open, int chargeableTicks) {
	public GuardParry {
		if (open == null || chargeableTicks < 0) throw new IllegalArgumentException("a parry needs its opening and its window");
	}
}
