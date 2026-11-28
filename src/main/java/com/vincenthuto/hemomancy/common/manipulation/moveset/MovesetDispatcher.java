package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Optional;

/**
 * The one class that runs a weapon-grip slot (blood moveset, stages 1 and 3), as {@link SculptingDispatcher} is the one
 * that runs a Sculpting. A held slot's move is a Sculpting run through the dispatcher's own pulse and payment, so its
 * gates, price, Temper and practice are its owner's; nothing else in the Projection chain runs in the weapon grip, so it
 * feeds no rite, Saint, Will, machine or ground and leaves no stain. It names no manipulation
 * ({@code MovesetGuardrailTest}).
 */
public final class MovesetDispatcher {
	private MovesetDispatcher() {
	}

	/**
	 * One tick of the held slot: its move when one answers ({@link Moveset#held}), or the plain guard when the slot is
	 * {@code GUARD} and nothing fills it. A guard move that claims nothing at the aim (a wall aimed at a creature or the
	 * air) lets the plain block stand in for the same hold (BM-2), and lowers it again once it claims. A heavy with
	 * nothing to run ends any session and says once that the whip is not yet learned. A guard move that stood down
	 * ({@link MovesetHolds#standDown}) leaves the rest of the hold to the plain block. When what answers changes under
	 * the hold (the active family changed), the hold ends cleanly and the next press takes the new answer.
	 */
	public static SculptingDispatcher.Result runHeld(ServerPlayer player) {
		MovesetSlot slot = MovesetHolds.held(player);
		if (slot == MovesetSlot.GUARD && MovesetHolds.stoodDown(player)) {
			// The guard move stood down for the rest of this hold (an unpaid pulse): the plain block answers it.
			SculptingSessions.end(player, false);
			GuardService.standIn(player);
			return SculptingDispatcher.Result.NONE;
		}
		Optional<SculptingDispatcher.Selected> move = Moveset.held(player, slot);
		// Only a hold the use button runs is held to its first answer; a fixture's bare tick has nothing to end.
		if (MovesetHolds.holding(player)
				&& !MovesetHolds.answers(player, move.map(SculptingDispatcher.Selected::sculpting).orElse(null))) {
			SculptingSessions.end(player, false);
			GuardService.lower(player);
			player.stopUsingItem();
			return SculptingDispatcher.Result.NONE;
		}
		if (move.isPresent()) {
			SculptingDispatcher.Result result = SculptingDispatcher.run(player, Verb.PROJECT, List.of(move.get()));
			if (slot != MovesetSlot.GUARD) return result;
			if (result.claimed()) {
				GuardService.lower(player);
			} else {
				boolean standing = GuardService.hasSession(player);
				GuardService.standIn(player);
				// The guard move could not answer this hold: when the plain block first stands in, the player is told why.
				if (!standing && GuardService.hasSession(player)) Moveset.sayFallback(player, MovesetSlot.GUARD);
			}
			return result;
		}
		SculptingSessions.end(player, false);
		if (slot == MovesetSlot.GUARD) GuardService.tick(player);
		else Moveset.sayUnknown(player, slot);
		return SculptingDispatcher.Result.NONE;
	}

	/**
	 * One left-click strike in the weapon grip, with nothing being held: the active family's strike, else the active
	 * Temper's school strike, else plain blood's, each tried in turn when the one before declines. Returns whether
	 * anything struck; a refusal pays nothing.
	 */
	public static boolean light(ServerPlayer player) {
		if (!Moveset.weaponGrip(player) || player.isUsingItem()) return false;
		List<LightStrike> strikes = Moveset.lights(player);
		if (strikes.isEmpty()) {
			Moveset.sayUnknown(player, MovesetSlot.LIGHT);
			return false;
		}
		for (LightStrike strike : strikes) {
			if (strike.strike(player)) return true;
		}
		return false;
	}
}
