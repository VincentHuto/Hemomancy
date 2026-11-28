package com.vincenthuto.hemomancy.common.manipulation.mortem;

import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

/**
 * The body a Hunger gesture casts another memory's R cast at (blood moveset, stage 3). The bite, the wrench and the
 * fruiting are those memories' own casts, run through their own cast path so their price, cooldown, Temper and refund
 * stay theirs; for the length of that one call the cast takes the body the gesture aimed at instead of choosing the
 * nearest. Server thread only, and never kept past the call, so nothing needs clearing.
 */
public final class MortemAim {
	@Nullable
	private static LivingEntity aimed;

	private MortemAim() {
	}

	/** Runs {@code cast} with {@code body} as the aimed body; whatever the cast returns. */
	public static boolean at(LivingEntity body, BooleanSupplier cast) {
		LivingEntity before = aimed;
		aimed = body;
		try {
			return cast.getAsBoolean();
		} finally {
			aimed = before;
		}
	}

	/** The body the running cast is aimed at, or null when the cast chooses its own. */
	@Nullable
	public static LivingEntity current() {
		return aimed != null && aimed.isAlive() ? aimed : null;
	}

	/** Whether a gesture is casting now, so a cast takes only the aimed body (or nothing). */
	public static boolean aiming() {
		return aimed != null;
	}
}
