package com.vincenthuto.hemomancy.common.manipulation.verb;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.VerbRefusalPacket;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFocusProfile;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFocusRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * Runs the Sculpting that answers a verb. Called from the verb chains after the early claims (founder initiation,
 * Saints, Wills, Cardinal Rites, and on Absorption the block endpoints) and before the plain verb's own endpoints: a
 * Sculpting that claims its target acts ahead of machines and reservoirs (CL-4); one that does not claim falls
 * through, so the plain verb behaves exactly as it does with nothing to answer.
 *
 * <p>Which Sculptings are asked (blood moveset, stage 2: the target decides): in the Staff's weapon grip, the held
 * slot's move. Outside it, the one selected memory when it has a verb Sculpting (the radial's selection, the owner's
 * correction of 2026-11-27), by its full {@link VerbSculpting#claims}; with
 * nothing selected, every known memory in {@link UnaskedSculptings}' order, each by its narrowed
 * {@link VerbSculpting#answersUnasked}, and never on a block that {@link ReceivesBlood}. Sneaking with nothing selected
 * asks none ({@link #poursPlainly}). Sneak and the aim are read every tick, so the answer can change mid-hold.
 *
 * <p>This class never names a manipulation; what a manipulation makes of a verb, and the unasked order, are attached in
 * {@code ManipulationInit} ({@code SculptingGuardrailTest}).
 */
public final class SculptingDispatcher {
	private SculptingDispatcher() {
	}

	/**
	 * A manipulation (the registry entry) and one of its Sculptings of a verb. {@code unasked} when it was not selected
	 * and claims through {@link VerbSculpting#answersUnasked} instead of {@link VerbSculpting#claims}.
	 */
	public record Selected(BloodManipulation manipulation, VerbSculpting sculpting, boolean unasked) {
		/** A selected (or weapon-grip) Sculpting, which claims by its full rule. */
		public Selected(BloodManipulation manipulation, VerbSculpting sculpting) {
			this(manipulation, sculpting, false);
		}

		/** A Sculpting asked unasked, through its narrowed claim. */
		public static Selected unasked(BloodManipulation manipulation, VerbSculpting sculpting) {
			return new Selected(manipulation, sculpting, true);
		}
	}

	/** What the Sculpting would take now, as both sides see it. */
	public record Claim(Selected selected, VerbTarget target) {
	}

	public enum Outcome {
		/** No Sculpting of this verb is selected and none answers unasked: the plain verb runs. */
		NONE,
		/** A Sculpting is selected but does not take what the player aims at: the plain verb runs. */
		PASSED,
		/** The Sculpting took the target this tick (paid, waiting for its next pulse, or refused by a gate). */
		CLAIMED
	}

	public record Result(Outcome outcome, double bloodPaid) {
		public static final Result NONE = new Result(Outcome.NONE, 0.0D);
		public static final Result PASSED = new Result(Outcome.PASSED, 0.0D);

		public boolean claimed() {
			return outcome == Outcome.CLAIMED;
		}
	}

	/**
	 * The Sculpting of {@code verb} the HUD names by default and whose movement the channel follows. In the Staff's
	 * weapon grip it is the held slot's move, on Projection only ({@link #weaponChannel}). Outside it, the selected tool
	 * memory's Sculpting, read from the registry entry (saved copies carry no Sculpting): its main one, or its first
	 * narrow one when it has no main one. With nothing selected, the one that answers the aim now. Safe on both sides.
	 */
	public static Optional<Selected> selected(Player player, Verb verb) {
		if (weaponChannel(player)) {
			return verb == Verb.PROJECT ? Moveset.held(player, MovesetHolds.held(player)) : Optional.empty();
		}
		Optional<Selected> chosen = selectedTool(player).flatMap(registered -> registered.getSculpting(verb)
				.or(() -> registered.getSculptings(verb).stream().findFirst())
				.map(sculpting -> new Selected(registered, sculpting)));
		return chosen.isPresent() ? chosen : currentClaim(player, verb).map(Claim::selected);
	}

	/**
	 * Every Sculpting asked for {@code verb} this tick, in the order they claim. In the Staff's weapon grip the one
	 * candidate is the held slot's move, and Absorption has none: a kit move never answers a verb, and no verb Sculpting
	 * answers the weapon grip. Outside it: the selected tool memory's Sculptings (its narrow ones first, then its main
	 * one); with nothing selected, the unasked candidates ({@link UnaskedSculptings#candidates}); none while the player
	 * pours plainly. Safe on both sides.
	 */
	public static List<Selected> sculptings(Player player, Verb verb) {
		if (weaponChannel(player)) {
			if (verb != Verb.PROJECT) return List.of();
			MovesetSlot slot = MovesetHolds.held(player);
			// A client draws a guard move that cannot answer now as nothing (the plain block stands in, with its own look):
			// no reticle, price or stream of the school guard on a fallback hold (the owner's decision, 2026-11-27).
			if (player.level().isClientSide && slot == MovesetSlot.GUARD && !Moveset.readiness(player, slot).ready()) return List.of();
			return Moveset.held(player, slot).stream().toList();
		}
		Optional<BloodManipulation> tool = selectedTool(player);
		if (tool.isPresent()) {
			BloodManipulation registered = tool.get();
			return registered.getSculptings(verb).stream().map(sculpting -> new Selected(registered, sculpting)).toList();
		}
		if (onlookerSent(player).isPresent() || poursPlainly(player)) return List.of();
		return UnaskedSculptings.candidates(player, verb);
	}

	/**
	 * Whether the player pours plainly: sneaking with no tool memory selected, so no memory answers unasked. With a
	 * memory selected, sneak stays that memory's own modifier. Safe on both sides.
	 */
	public static boolean poursPlainly(Player player) {
		return player.isShiftKeyDown() && selectedTool(player).isEmpty();
	}

	/**
	 * What would answer {@code verb} if the player channelled it now, outside the weapon grip: the selected tool
	 * memory's claim, or the first unasked one; empty in the weapon grip, which pours nothing. For the idle preview by
	 * the crosshair. Safe on both sides.
	 */
	public static Optional<Claim> preview(Player player, Verb verb) {
		if (Moveset.weaponGrip(player)) return Optional.empty();
		return currentClaim(player, verb);
	}

	/**
	 * Whether the player's channel is the Staff's weapon grip: the Staff in the main hand, held as a weapon, and any use
	 * running from that hand (an off-hand cell hand still channels its verb).
	 */
	private static boolean weaponChannel(Player player) {
		// A weapon form's guard is answered as the weapon grip's held slot is (BM-53).
		return Moveset.weaponGrip(player) && (!player.isUsingItem() || player.getUsedItemHand() == InteractionHand.MAIN_HAND)
				|| com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard.channelling(player);
	}

	/**
	 * The selected memory as the open grip's and the cell hands' tool: the one selected memory (the radial's pick or the
	 * cycle key's) when it is a known memory with a verb Sculpting, as its registry entry. For another player on this
	 * client it is the memory their server last sent as answering ({@code VerbPresence}), since their memories are not
	 * synced here.
	 */
	public static Optional<BloodManipulation> selectedTool(Player player) {
		Optional<String> sent = onlookerSent(player);
		if (sent.isPresent()) {
			return sent.get().isEmpty() ? Optional.empty() : Optional.ofNullable(ManipulationInit.getByName(sent.get()));
		}
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return Optional.empty();
		MemorySlotRef ref = known.getSelectedMemoryRef();
		if (ref == null || ref.kind() != MemoryEntryKind.MANIPULATION || ref.id().isEmpty()) return Optional.empty();
		BloodManipulation registered = ManipulationInit.getByName(ref.id());
		if (registered == null || !Moveset.knows(player, registered)
				|| (!sculpts(registered, Verb.PROJECT) && !sculpts(registered, Verb.ABSORB))) return Optional.empty();
		return Optional.of(registered);
	}

	/** What another player's server last sent as their selection, on this client; empty for the player's own state. */
	private static Optional<String> onlookerSent(Player player) {
		if (!player.level().isClientSide) return Optional.empty();
		return com.vincenthuto.hemomancy.common.util.ClientBridge.get().onlookerSelection(player);
	}

	/**
	 * The one selected memory, when it is an equipped manipulation: what R casts, as its registry entry. It never sets
	 * the Staff's moveset (the Staff Cradle does). For another player on this client it is what their server last sent
	 * ({@code VerbPresence}), since their memories are not synced here.
	 */
	public static Optional<BloodManipulation> selectedManipulation(Player player) {
		Optional<String> sent = onlookerSent(player);
		if (sent.isPresent()) {
			return sent.get().isEmpty() ? Optional.empty() : Optional.ofNullable(ManipulationInit.getByName(sent.get()));
		}
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null || known.getManipList().isEmpty()) return Optional.empty();
		MemorySlotRef ref = known.getSelectedMemoryRef();
		BloodManipulation chosen = known.getSelectedManip();
		if (ref == null || ref.kind() != MemoryEntryKind.MANIPULATION || chosen == null || chosen == BloodManipulation.BLANK) {
			return Optional.empty();
		}
		BloodManipulation registered = ManipulationInit.getByName(chosen.getName());
		if (registered == null || !known.isManipEquipped(registered)) return Optional.empty();
		return Optional.of(registered);
	}

	/**
	 * Whether {@code manipulation} sculpts {@code verb} at all: for its memory's tooltip and teaching, never to run one.
	 * Safe on both sides.
	 */
	public static boolean sculpts(BloodManipulation manipulation, Verb verb) {
		if (manipulation == null) return false;
		BloodManipulation registered = ManipulationInit.getByName(manipulation.getName());
		return registered != null && !registered.getSculptings(verb).isEmpty();
	}

	/** The selected Sculpting's reach for {@code verb}. */
	public static double reach(Player player, Verb verb, VerbSculpting sculpting) {
		return VerbReach.scaled(VerbReach.of(player, verb), sculpting.reachScale(player));
	}

	/**
	 * What would claim if the player channelled {@code verb} now: the first of this tick's Sculptings
	 * ({@link #sculptings}), in claim order, that takes what the player aims at. Safe on both sides.
	 */
	public static Optional<Claim> currentClaim(Player player, Verb verb) {
		return firstClaim(player, verb, sculptings(player, verb));
	}

	/**
	 * What the first of {@code candidates} would take now, in claim order: for a weapon-grip slot's move outside the
	 * Staff's own channel (a weapon form's guard), and for the plain block standing in where a guard move claims nothing.
	 * Safe on both sides.
	 */
	public static Optional<Claim> claim(Player player, Verb verb, List<Selected> candidates) {
		return firstClaim(player, verb, candidates);
	}

	/** The first candidate that claims; each pick (by how far and what it wants) is made once per call. */
	private static Optional<Claim> firstClaim(Player player, Verb verb, List<Selected> candidates) {
		Map<PickKey, Optional<VerbTarget>> picks = new HashMap<>();
		for (Selected candidate : candidates) {
			Optional<Claim> claim = claimFor(player, verb, candidate, picks);
			if (claim.isPresent()) return claim;
		}
		return Optional.empty();
	}

	private record PickKey(double reach, Set<VerbTargetKind> wants) {
	}

	private static Optional<Claim> claimFor(Player player, Verb verb, Selected selected,
			Map<PickKey, Optional<VerbTarget>> picks) {
		VerbSculpting sculpting = selected.sculpting();
		return picks.computeIfAbsent(new PickKey(reach(player, verb, sculpting), sculpting.wants()),
						key -> VerbTargeting.pick(player.level(), player, key.reach(), key.wants()))
				.filter(target -> claims(player, selected, target))
				.map(target -> new Claim(selected, target));
	}

	/**
	 * Whether {@code selected} takes {@code target}: by its full claim when selected; unasked, by its narrowed claim
	 * and never on a block that receives blood, which always gets the pour.
	 */
	private static boolean claims(Player player, Selected selected, VerbTarget target) {
		if (!selected.unasked()) return selected.sculpting().claims(player, target);
		if (!selected.sculpting().answersUnasked(player, target)) return false;
		return !(target instanceof VerbTarget.Block block && ReceivesBlood.test(player.level(), block, player));
	}

	/**
	 * One tick of {@code verb} on the server: a held channel already open keeps it (a strand swept over water stays
	 * a strand), otherwise the first Sculpting in claim order that takes the aim claims it; then the session is kept
	 * and a pulse runs when one is due.
	 */
	public static Result trySculpt(ServerPlayer player, Verb verb) {
		return run(player, verb, sculptings(player, verb));
	}

	/**
	 * {@link #trySculpt} over a given list of candidates, in claim order: the weapon grip's held slot runs its one move
	 * through here ({@code MovesetDispatcher.runHeld}), so its pulse and payment are a Sculpting's.
	 */
	public static Result run(ServerPlayer player, Verb verb, List<Selected> candidates) {
		if (candidates.isEmpty()) {
			SculptingSessions.end(player, false);
			return Result.NONE;
		}
		for (Selected candidate : candidates) {
			Optional<Result> held = continueHeld(player, verb, candidate);
			if (held.isPresent()) return held.get();
		}
		Optional<Claim> claim = firstClaim(player, verb, candidates);
		if (claim.isEmpty()) {
			SculptingSessions.end(player, false);
			// Nothing was selected and nothing answered unasked: as if there were no Sculpting at all.
			return candidates.stream().allMatch(Selected::unasked) ? Result.NONE : Result.PASSED;
		}
		Selected selected = claim.get().selected();
		VerbSculpting sculpting = selected.sculpting();
		SculptingSessions.Session session = SculptingSessions.track(player, selected, verb, claim.get().target());
		long now = player.level().getGameTime();
		// A free opening (a gesture's quick window, a guard raised) does not wait on the player's last pulse, so a quick tap
		// is never lost. A re-aim inside the same hold (a swept wall's next cell) is no opening and keeps the cadence.
		boolean opensNow = !session.opened && !session.retargeted && sculpting.opensAtOnce(player);
		if (!opensNow && !SculptingRules.pulseDue(SculptingSessions.lastPulse(player), now, sculpting.cadence())) {
			return new Result(Outcome.CLAIMED, 0.0D);
		}
		OptionalDouble paid = pulse(player, verb, selected, session, claim.get().target(), now);
		if (paid.isEmpty()) {
			// A refused pulse waits out a cadence too, so its refusal line is not repeated every tick, and nothing is
			// being worked meanwhile, so the cast presentation stops until a pulse is paid again.
			SculptingSessions.refused(player, session);
			showRefusal(player, sculpting);
			sculpting.refused(player);
			return new Result(Outcome.CLAIMED, 0.0D);
		}
		if (sculpting.holdsChannel() && session.opened) sculpting.hold(player, claim.get().target());
		return new Result(Outcome.CLAIMED, paid.getAsDouble());
	}

	/**
	 * A held channel (a strand): once its Sculpting has begun it keeps the channel wherever the aim goes, pulsing on
	 * its cadence and working every tick, until the use stops or a pulse is refused. Empty when no held session runs.
	 */
	private static Optional<Result> continueHeld(ServerPlayer player, Verb verb, Selected selected) {
		VerbSculpting sculpting = selected.sculpting();
		if (!sculpting.holdsChannel()) return Optional.empty();
		long now = player.level().getGameTime();
		SculptingSessions.Session session = SculptingSessions.held(player, selected, verb, now);
		if (session == null) return Optional.empty();
		double reach = reach(player, verb, sculpting);
		VerbTarget aimed = VerbTargeting.pick(player.level(), player, reach, sculpting.wants())
				.orElseGet(() -> new VerbTarget.Air(player.getEyePosition().add(player.getLookAngle().scale(reach))));
		double paid = 0.0D;
		if (SculptingRules.pulseDue(SculptingSessions.lastPulse(player), now, sculpting.cadence())) {
			OptionalDouble pulse = pulse(player, verb, selected, session, aimed, now);
			if (pulse.isEmpty()) {
				// Out of blood or refused by a gate: a held channel lets go rather than hang on unpaid.
				SculptingSessions.end(player, false);
				showRefusal(player, sculpting);
				sculpting.refused(player);
				return Optional.of(new Result(Outcome.CLAIMED, 0.0D));
			}
			paid = pulse.getAsDouble();
		}
		sculpting.hold(player, aimed);
		return Optional.of(new Result(Outcome.CLAIMED, paid));
	}

	/** How long past its cadence a refusal's HUD mark lasts, so a refusal repeated each cadence reads as steady. */
	public static final int REFUSAL_MARK_GRACE_TICKS = 4;

	/** Tells the owner's verb HUD the claim was refused; the mark lasts until the next refusal is due, and a little more. */
	private static void showRefusal(ServerPlayer player, VerbSculpting sculpting) {
		PacketHandler.sendToPlayer(player, new VerbRefusalPacket(Math.max(1, sculpting.cadence()) + REFUSAL_MARK_GRACE_TICKS));
	}

	/** Pays and runs one pulse of the session's Sculpting; empty when a gate refused it. */
	private static OptionalDouble pulse(ServerPlayer player, Verb verb, Selected selected, SculptingSessions.Session session,
			VerbTarget target, long now) {
		VerbSculpting sculpting = selected.sculpting();
		int cadence = Math.max(1, sculpting.cadence());
		int credited = SculptingRules.creditedUses(session.bankedTicks, cadence);
		SculptingPulse pulse = new SculptingPulse(verb, 0.0D, workScale(VerbReach.staffFocus(player), verb), session.pulses);
		OptionalDouble paid = selected.manipulation().tryPerformVerbPulse(player, sculpting, target,
				pulse, credited, () -> SculptingSessions.opened(player, session, selected, target));
		SculptingSessions.recordPulse(player, now);
		if (paid.isPresent()) {
			session.pulses++;
			session.bankedTicks += cadence;
		}
		return paid;
	}

	/**
	 * How much more work the tool does per pulse than a bare hand: the Living Staff's transfer rates over the bare
	 * hand's (its rate skills raise the work, never the price). 1 for a bare hand.
	 */
	public static double workScale(LivingStaffFocusProfile staffFocus, Verb verb) {
		if (staffFocus == null) return 1.0D;
		return verb == Verb.ABSORB
				? LivingStaffFocusRules.blockAbsorptionPerTick(staffFocus) / LivingStaffFocusRules.bareBlockAbsorptionPerTick()
				: LivingStaffFocusRules.bloodTileProjectionRate(true, staffFocus)
						/ LivingStaffFocusRules.bloodTileProjectionRate(false, LivingStaffFocusProfile.NONE);
	}
}
