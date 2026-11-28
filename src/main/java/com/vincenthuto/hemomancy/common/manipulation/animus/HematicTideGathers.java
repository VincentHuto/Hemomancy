package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Hematic Tide's gather, per caster (blood moveset, stage 3): the ticks held, the pulses paid, whether the gather
 * ran dry (it stops growing and the release rolls the last stage paid) and the gathering crest. A gather outlives one
 * refused pulse, which ends the held channel for a moment, so the hold picks it up again; the crest dissolves by itself
 * when nothing feeds it. Session state, cleared and removed on logout through {@code TransientServerStateEvents}; a
 * logout breaks the caster's gathering crest (a rolling one breaks itself when it finds its caster gone).
 */
public final class HematicTideGathers {
	private static final Map<UUID, Gather> GATHERS = new ConcurrentHashMap<>();

	/** One caster's gather. */
	static final class Gather {
		int heldTicks;
		int paidPulses;
		/** A pulse went unpaid: the crest stops at the stage paid and the rest of the hold is free. */
		boolean dry;
		/** The release had nothing to roll and said so, once a gather. */
		boolean toldThin;
		HematicTideEntity crest;

		int stage() {
			return HematicTideRules.stage(paidPulses);
		}

		boolean live() {
			return crest == null || !crest.isRemoved() && crest.phase() == HematicTideEntity.Phase.GATHER;
		}
	}

	private HematicTideGathers() {
	}

	/** The caster's gather, or null. */
	static Gather get(Player player) {
		Gather gather = GATHERS.get(player.getUUID());
		if (gather != null && !gather.live()) {
			GATHERS.remove(player.getUUID(), gather);
			return null;
		}
		return gather;
	}

	/** The caster's gather, a fresh one when none runs or the last had nothing paid. */
	static Gather open(Player player) {
		Gather gather = get(player);
		if (gather != null && gather.paidPulses > 0) return gather;
		Gather fresh = new Gather();
		if (gather != null) fresh.toldThin = gather.toldThin;
		GATHERS.put(player.getUUID(), fresh);
		return fresh;
	}

	/** A pulse was refused with no gather open yet: remembers the thin release was told. */
	static Gather refusedBeforeAny(Player player) {
		return GATHERS.computeIfAbsent(player.getUUID(), id -> new Gather());
	}

	/** A paid pulse grows the gather; the first raises the crest at the caster's feet. */
	static void paid(ServerPlayer player, Gather gather) {
		gather.paidPulses++;
		if (gather.crest == null || gather.crest.isRemoved()) {
			ServerLevel level = player.serverLevel();
			HematicTideEntity crest = new HematicTideEntity(EntityInit.hematic_tide.get(), level);
			crest.gather(player);
			if (level.addFreshEntity(crest)) gather.crest = crest;
		}
		if (gather.crest != null) gather.crest.setStage(gather.stage());
	}

	/** Takes the caster's gather for the roll; null when none. */
	static Gather take(Player player) {
		Gather gather = get(player);
		if (gather != null) GATHERS.remove(player.getUUID(), gather);
		return gather;
	}

	/** Whether the caster gathers a crest now; for tests and the HUD. */
	public static boolean gathering(Player player) {
		Gather gather = get(player);
		return gather != null && gather.crest != null;
	}

	/** The stage the caster's gather has reached; 0 with none. */
	public static int stage(Player player) {
		Gather gather = get(player);
		return gather == null ? 0 : gather.stage();
	}

	public static void clearSessionState() {
		GATHERS.clear();
	}

	public static void logout(Player player) {
		Gather gather = GATHERS.remove(player.getUUID());
		if (gather != null && gather.crest != null) gather.crest.breakNow();
	}
}
