package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Whether the move that would answer a weapon-grip slot can answer right now, and if not, why (the owner's decision,
 * 2026-11-27: keep the fallback and make every fallback visible). A school move that cannot answer declines and plain
 * blood answers the same press; the HUD dims that move's cell and shows {@link #reasonKey}. A cooldown is a reason of its
 * own, with how long is left for the cell's sweep. The record itself is pure; only {@link #blood} reads a player.
 *
 * @param ready     whether the move answers now
 * @param reason    the reason's short id ({@code needs_shade}), or null when ready
 * @param remaining ticks of cooldown still to run, 0 when the reason is not a cooldown
 * @param total     the cooldown's whole length, for the sweep; at least {@code remaining}
 */
public record MoveReadiness(boolean ready, @Nullable String reason, int remaining, int total) {
	/** Where the reasons' lang keys live. */
	public static final String KEY_PREFIX = "hud.hemomancy.moveset.reason.";
	/** The cooldown's reason id. */
	public static final String COOLING = "cooling";
	/** Reasons more than one school gives: off footing, in water, short of the press's blood. */
	public static final String IN_THE_AIR = "in_the_air", IN_WATER = "in_water", LOW_BLOOD = "low_blood";
	/** The move answers. */
	public static final MoveReadiness READY = new MoveReadiness(true, null, 0, 0);

	public MoveReadiness {
		if (!ready && (reason == null || reason.isBlank())) throw new IllegalArgumentException("a move that cannot answer says why");
		if (ready) {
			reason = null;
			remaining = 0;
			total = 0;
		}
		remaining = Math.max(0, remaining);
		total = Math.max(total, remaining);
	}

	/** The move cannot answer now, for {@code reason} (a short id, its lang key under {@link #KEY_PREFIX}). */
	public static MoveReadiness not(String reason) {
		return new MoveReadiness(false, reason, 0, 0);
	}

	/** {@link #not} when {@code answers} is false, else {@link #READY}. */
	public static MoveReadiness unless(boolean answers, String reason) {
		return answers ? READY : not(reason);
	}

	/**
	 * A cooldown with {@code remaining} of {@code total} ticks to run: ready once nothing remains. Each move passes its
	 * own mirror or record of its rest, so the HUD sweeps what the press reads.
	 */
	public static MoveReadiness cooling(long remaining, long total) {
		return cooling(COOLING, remaining, total);
	}

	/** {@link #cooling(long, long)} under a reason of its own (a slip re-forming), still swept on the cell. */
	public static MoveReadiness cooling(String reason, long remaining, long total) {
		if (remaining <= 0) return READY;
		int left = (int) Math.min(Integer.MAX_VALUE, remaining);
		return new MoveReadiness(false, reason, left, (int) Math.min(Integer.MAX_VALUE, Math.max(total, remaining)));
	}

	/**
	 * Whether {@code player}'s active blood covers {@code price} mL before the cost ledger: what a school's client guess
	 * reads before it moves the body, so a press it would leave to the plain rush for want of blood reads "low blood".
	 */
	public static MoveReadiness blood(Player player, double price) {
		IBloodVolume volume = player == null ? null : HemoCapabilityAccess.getBloodVolume(player);
		return unless(volume != null && volume.isActive() && volume.getBloodVolume() >= price, LOW_BLOOD);
	}

	/** The first of {@code checks} that is not ready, in the order given (the press's own order); ready when all are. */
	public static MoveReadiness first(MoveReadiness... checks) {
		for (MoveReadiness check : checks) if (check != null && !check.ready()) return check;
		return READY;
	}

	/** Whether the reason is a rest still running, swept on the cell. */
	public boolean cooling() {
		return !ready && remaining > 0;
	}

	/** The reason's lang key, or null when ready. */
	@Nullable
	public String reasonKey() {
		return reason == null ? null : KEY_PREFIX + reason;
	}

	/** How much of the cooldown is still to run, 1 at its start, 0 when none. */
	public float sweep() {
		return remaining <= 0 || total <= 0 ? 0.0F : Math.min(1.0F, remaining / (float) total);
	}
}
