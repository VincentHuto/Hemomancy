package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingService;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingState;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingSurface;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.PlainBlood;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.MovePressDeclinedPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The movement key (blood moveset, stage 1): a press rushes, a press still held latches a cling or a tendon, and the
 * release lets go. The server decides everything from its own reading of the player (the focus, what is touched, what
 * is aimed at, blood and cooldown); the client only says when the key moved, which way the player walks and whether
 * it already moved the body itself ({@code MovesetMovePacket}).
 *
 * <p>Each part pays through the memory that owns it ({@link Moveset#moveOwner}), as one Sculpting pulse
 * ({@link BloodManipulation#tryPerformVerbPulse}), so the cast gates, {@code BloodAccounting}, the protected reserve
 * and {@code TemperCharge} all apply, and a dry pulse lands softer instead of being refused: a dry rush is shorter.
 * The rush pays through Blood Rush, the root through Venous Cling's own root, which {@code ClingService} then keeps for
 * its upkeep, and the line through the Tendon Line (its throw, then a pulse each tick of the haul). What each part does
 * is lent by its memory as {@link MoveParts}, registered in {@code ManipulationInit}; this class names none of them.
 *
 * <p>A school's movement move ({@link Moveset#move}, stage 3) is asked first: on the press, and at the latch, where a
 * hold it takes is ticked until the key comes up. A {@code false} answer lets plain blood's rush or latch answer the
 * same press, so a part the school move does not replace stays plain. A school hold ends cleanly (its
 * {@link MoveStrike#release} runs) when the active family changes, a weapon form is taken or put away, or the focus
 * leaves the hand; the new answer applies on the next press. A school hold that {@link MoveStrike#yields} hands the key
 * to plain blood's latch the same tick. While clinging, the press is plain blood's leap. A press the owner's client
 * guessed as the school's move that the server refuses is answered with one {@link MovePressDeclinedPacket} before the
 * plain rush, and so is a held motion the client guessed that the server did not give the school (a latch) or ended
 * itself ({@link #stopGuess}). A school's motion reaches the owner through {@link #push}, and {@link #plainLatch} tells a
 * school hold what plain blood would take instead. Work a move started that outlives the key ({@link MovesetTicks}) is ticked here
 * too, ahead of the hold.
 *
 * <p>The key works with the Staff in the weapon grip or with a Living weapon form in hand, never in the open grip or
 * with a cell hand or an empty hand. Every call may come for a player with nothing to let go of. The rush cooldown, the
 * held latch and the banked work toward a credited use are session maps, cleared through
 * {@code TransientServerStateEvents}; a held latch also ends on death, a respawn, a dimension change and whenever the
 * focus leaves the hand.
 */
public final class MoveService {
	private static final Map<UUID, Long> RUSH_READY = new HashMap<>();
	private static final Map<UUID, Hold> HOLDS = new HashMap<>();
	private static final Map<UUID, Integer> BANKED = new HashMap<>();
	/** The school movement move that took each held key at the latch. */
	private static final Map<UUID, MoveStrike> SCHOOL_HOLDS = new HashMap<>();

	private MoveService() {
	}

	/** What a still-held key has hold of: a line it hauls along, or the moment after the line let go. */
	private enum Phase {
		HAULING, LANDING
	}

	private static final class Hold {
		private Phase phase = Phase.HAULING;
		private long landUntil;
	}

	/** Whether the movement key works now: the Staff in the weapon grip, or a Living weapon form in the main hand. */
	public static boolean armed(Player player) {
		return Moveset.weaponGrip(player) || (Moveset.focusedOrForm(player) && !Moveset.focused(player));
	}

	// ── The key ──

	/** The key went down, with the player's move input as {@code direction}; the client moved nothing. */
	public static void press(ServerPlayer player, Vec3 direction) {
		press(player, direction, MoveStrike.Prediction.NONE);
	}

	/**
	 * The key went down, with the player's move input as {@code direction}: the school's movement move when it takes
	 * the press, else a rush, or while clinging a leap off along the look. {@code prediction} is what the owner's client
	 * already did with the body: the school move is told whether it was guessed, plain blood's rush sends its motion
	 * only when the client did not make it or its own result differs (a dry rush is shorter), and a press guessed as the
	 * school's that the server refuses is corrected ({@link MovePressDeclinedPacket}) before the rush answers.
	 */
	public static void press(ServerPlayer player, Vec3 direction, MoveStrike.Prediction prediction) {
		MoveStrike.Prediction sent = prediction == null ? MoveStrike.Prediction.NONE : prediction;
		if (!player.isAlive() || !armed(player)) {
			refused(player, sent);
			return;
		}
		Vec3 input = direction == null ? Vec3.ZERO : direction;
		ClingState clinging = HemoCapabilityAccess.getCling(player);
		Optional<MoveStrike> school = clinging.isClinging() ? Optional.empty() : Moveset.move(player);
		if (school.isPresent() && school.get().press(player, input, sent == MoveStrike.Prediction.SCHOOL)) return;
		// The school move could not answer: plain blood's rush does, and the player is told why (now and then).
		if (school.isPresent() && school.get().takesPress()) Moveset.sayFallback(player, MovesetSlot.MOVE);
		// A press the client guessed as its school's move that the server did not take (refused, clinging, or no school
		// move answering now) is corrected before plain blood answers it.
		refused(player, sent);
		boolean predicted = sent == MoveStrike.Prediction.PLAIN;
		Optional<BloodManipulation> owner = Moveset.moveOwner(MovePart.RUSH);
		if (owner.isEmpty()) return;
		if (!Moveset.knows(player, owner.get())) {
			Moveset.sayUnknown(player, MovesetSlot.MOVE);
			return;
		}
		if (!rushReady(player)) return;
		ClingState cling = HemoCapabilityAccess.getCling(player);
		VerbSculpting step = cling.isClinging()
				? new Leap(owner.get(), Vec3.atLowerCornerOf(cling.face().getNormal()), predicted)
				: new Rush(owner.get(), input, predicted);
		if (pay(player, owner.get(), step, new VerbTarget.Air(player.getEyePosition())).isPresent()) {
			RUSH_READY.put(player.getUUID(), now(player) + MovesetTuning.get().rushCooldownTicks());
		}
	}

	/**
	 * The key is still held after the latch delay. The server reads for itself whether the body touches a face that
	 * holds (a cling, once Venous Cling is known) or aims at a sturdy face within the line's reach (a tendon, once the
	 * Tendon Line is known); the cling wins.
	 */
	public static void latch(ServerPlayer player) {
		latch(player, MoveStrike.Prediction.NONE);
	}

	/**
	 * {@link #latch(ServerPlayer)}, told what the owner's client did at the latch: {@link MoveStrike.Prediction#SCHOOL}
	 * when it began the school move's held motion itself ({@link MoveStrike#predictHold}). A hold guessed so that the
	 * server does not give the school move is corrected ({@link MovePressDeclinedPacket}), so the client never carries a
	 * hold the server did not take.
	 */
	public static void latch(ServerPlayer player, MoveStrike.Prediction prediction) {
		MoveStrike.Prediction sent = prediction == null ? MoveStrike.Prediction.NONE : prediction;
		if (!player.isAlive() || !armed(player) || HemoCapabilityAccess.getCling(player).isClinging()) {
			refused(player, sent);
			return;
		}
		if (holding(player)) {
			// A school hold already holds the key (a repeated latch): the guess stands only if it is the school's.
			if (!schoolHolding(player)) refused(player, sent);
			return;
		}
		Optional<MoveStrike> school = Moveset.move(player);
		if (school.isPresent() && school.get().hold(player)) {
			SCHOOL_HOLDS.put(player.getUUID(), school.get());
			return;
		}
		refused(player, sent);
		latchPlain(player);
	}

	/**
	 * A movement-key packet the server could not answer as sent ({@code MovesetMovePacket} dropped it: paced, or the
	 * player not active), or a press or latch this service did not give the school move: when the client guessed the
	 * school's move, the guess is corrected once. Nothing is sent for any other guess.
	 */
	public static void refused(ServerPlayer player, MoveStrike.Prediction prediction) {
		if (player == null || prediction != MoveStrike.Prediction.SCHOOL) return;
		stopGuess(player);
	}

	/**
	 * Ends whatever school motion the owner's client is guessing now ({@link MoveStrike#predictTick}): one
	 * {@link MovePressDeclinedPacket} carrying the school move's {@link MoveStrike#readyIn}, after which the client moves
	 * the body no further as that move ({@link MoveStrike#declined}). A school move calls it when the server ends a move the
	 * client is carrying (an unpaid pulse, a wall, an end the client cannot see coming), from its hold or its
	 * {@link MovesetTicks} ticker; the service calls it for a refused guess and for a school hold it ends itself.
	 */
	public static void stopGuess(ServerPlayer player) {
		if (player == null) return;
		int readyIn = Moveset.move(player).map(move -> move.readyIn(player)).orElse(0);
		PacketHandler.sendToPlayer(player, new MovePressDeclinedPacket(readyIn));
	}

	/** Plain blood's latch: a cling on a touched face, else a tendon to an aimed one, else nothing. */
	private static void latchPlain(ServerPlayer player) {
		Optional<BloodManipulation> clingOwner = knownOwner(player, MovePart.CLING);
		Optional<BloodManipulation> tendonOwner = knownOwner(player, MovePart.TENDON);
		Optional<VerbTarget.Block> touched = clingOwner.isPresent() ? touchedFace(player) : Optional.empty();
		Optional<VerbTarget.Block> aimed = tendonOwner.isPresent() && touched.isEmpty() ? aimedFace(player) : Optional.empty();
		switch (MoveRules.latch(touched.isPresent(), aimed.isPresent())) {
			case CLING -> root(player, clingOwner.get(), touched.get());
			case TENDON -> {
				if (pay(player, tendonOwner.get(), parts().line(), aimed.get()).isPresent() && parts().anchor().rooted(player)) {
					HOLDS.put(player.getUUID(), new Hold());
				}
			}
			case NONE -> {
			}
		}
	}

	/** The key came up, or the moveset ended (the grip flipped): a line drops. A cling holds until jump, as ever. */
	public static void release(ServerPlayer player) {
		MoveStrike school = SCHOOL_HOLDS.remove(player.getUUID());
		if (school != null) school.release(player);
		Hold hold = HOLDS.remove(player.getUUID());
		if (hold != null && hold.phase == Phase.HAULING) parts().anchor().loosen(player);
	}

	// ── The held latch, each server tick ──

	/**
	 * One server tick of the movement key for this player: first any work a move started that outlives the key
	 * ({@link MovesetTicks}), then a held latch: a school hold's tick (or its yield to plain blood), or the haul's pulse
	 * along the line and a wall reached near the end of it becoming a cling. The hold ends when the player dies, the
	 * focus leaves the hand, something else roots them, or the blood for the haul runs short.
	 */
	public static void tick(ServerPlayer player) {
		MovesetTicks.tick(player);
		MoveStrike school = SCHOOL_HOLDS.get(player.getUUID());
		if (school != null) {
			// The answer changed under the hold (a new family, a form taken or put away): it ends, and the next press asks.
			if (!player.isAlive() || !armed(player) || Moveset.move(player).filter(now -> now == school).isEmpty()) {
				release(player);
				if (player.isAlive()) stopGuess(player);
			} else if (school.yields(player)) {
				// Handed back: the school hold lets go, the client stops carrying it, and plain blood's latch takes the
				// key this tick.
				SCHOOL_HOLDS.remove(player.getUUID());
				school.release(player);
				stopGuess(player);
				if (!HemoCapabilityAccess.getCling(player).isClinging()) latchPlain(player);
			} else {
				school.tick(player);
			}
			return;
		}
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null) return;
		if (!player.isAlive() || !armed(player) || HemoCapabilityAccess.getCling(player).isClinging()) {
			release(player);
			return;
		}
		if (clingOnArrival(player, hold)) return;
		if (hold.phase == Phase.LANDING) {
			if (now(player) >= hold.landUntil) HOLDS.remove(player.getUUID());
			return;
		}
		if (!parts().anchor().rooted(player)) {
			land(player, hold);
			return;
		}
		Optional<BloodManipulation> owner = Moveset.moveOwner(MovePart.TENDON);
		if (owner.isEmpty() || pay(player, owner.get(), parts().reel(), new VerbTarget.Air(player.getEyePosition())).isEmpty()) {
			release(player);
			return;
		}
		// The pulse lets the line go when the body arrives or strays too far; a wall it drifts into may still take it.
		if (!parts().anchor().rooted(player)) land(player, hold);
	}

	// ── Queries ──

	/** Whether the next rush is off its cooldown. */
	public static boolean rushReady(ServerPlayer player) {
		Long ready = RUSH_READY.get(player.getUUID());
		return ready == null || now(player) >= ready;
	}

	/** Whether the key is held on a line, hauling. */
	public static boolean hauling(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold != null && hold.phase == Phase.HAULING;
	}

	/** Whether the key holds anything at all: a haul, the landing after one, or a school move's hold. */
	public static boolean holding(Player player) {
		return HOLDS.containsKey(player.getUUID()) || SCHOOL_HOLDS.containsKey(player.getUUID());
	}

	/** Whether a school movement move holds the key. */
	public static boolean schoolHolding(Player player) {
		return SCHOOL_HOLDS.containsKey(player.getUUID());
	}

	/**
	 * What plain blood's latch would take now if the key were latched: a cling on a face the body touches (Venous Cling
	 * known), else a tendon to a sturdy face the crosshair rests on within the line's reach (the Tendon Line known), else
	 * nothing. Read the way the latch reads it, and changes nothing; a school hold asks it so it leaves plain blood what
	 * plain blood would take.
	 */
	public static MoveRules.Latch plainLatch(ServerPlayer player) {
		if (player == null || HemoCapabilityAccess.getCling(player).isClinging()) return MoveRules.Latch.NONE;
		return plainLatchSeen(player);
	}

	/**
	 * What plain blood's latch would take as this side sees the body: the touched and aimed faces read exactly as the
	 * latch reads them, without the server's own cling record. Safe on both sides: a client guessing a school hold asks
	 * this, so it never keeps a copy of the latch's rule; where it reads otherwise the server's answer corrects the guess.
	 */
	public static MoveRules.Latch plainLatchSeen(Player player) {
		if (player == null) return MoveRules.Latch.NONE;
		boolean touched = knownOwner(player, MovePart.CLING).isPresent() && touchedFace(player).isPresent();
		boolean aimed = !touched && knownOwner(player, MovePart.TENDON).isPresent() && aimedFace(player).isPresent();
		return MoveRules.latch(touched, aimed);
	}

	// ── Motion ──

	/**
	 * The one way a school's movement sets the player's own velocity: the body moves at {@code velocity} and the owner's
	 * client is told, as knockback is, so the server's motion lands whatever the client guessed. Fall distance is the
	 * move's own to keep or clear.
	 */
	public static void push(ServerPlayer player, Vec3 velocity) {
		push(player, velocity, true);
	}

	/**
	 * The one way a school's movement puts the body somewhere else at once (a shade step's landing, a walker put back
	 * in reach): the server moves the player to {@code at} and their client is told, as any teleport is. Fall distance
	 * and motion are the move's own to set after.
	 */
	public static void place(ServerPlayer player, Vec3 at) {
		if (player == null || at == null) return;
		player.teleportTo(at.x, at.y, at.z);
	}

	/**
	 * {@link #push(ServerPlayer, Vec3)}, telling the owner's client only when {@code tell}: a move whose client already
	 * makes the same motion ({@link MoveStrike#predictTick}) keeps the server's record in step without sending it, and
	 * tells the client only where its own result differs (a dry pulse, an end, a correction).
	 */
	public static void push(ServerPlayer player, Vec3 velocity, boolean tell) {
		if (player == null || velocity == null) return;
		player.setDeltaMovement(velocity);
		player.hasImpulse = true;
		if (tell) player.hurtMarked = true;
	}

	/** The player respawned or changed dimension: the key lets go of everything, and every running ticker ends. */
	public static void moved(ServerPlayer player) {
		release(player);
		MovesetTicks.moved(player);
	}

	// ── Session state ──

	public static void clearSessionState() {
		RUSH_READY.clear();
		HOLDS.clear();
		BANKED.clear();
		SCHOOL_HOLDS.clear();
	}

	/** A player leaving drops their line and any school hold quietly; nothing is sent to a connection that is closing. */
	public static void logout(Player player) {
		SCHOOL_HOLDS.remove(player.getUUID());
		Hold hold = HOLDS.remove(player.getUUID());
		if (hold != null && hold.phase == Phase.HAULING) HemoCapabilityAccess.getTendonAnchor(player).clear();
		RUSH_READY.remove(player.getUUID());
		BANKED.remove(player.getUUID());
	}

	// ── Helpers ──

	private static Optional<BloodManipulation> knownOwner(Player player, MovePart part) {
		return Moveset.moveOwner(part).filter(owner -> Moveset.knows(player, owner));
	}

	/**
	 * One pulse of {@code sculpting}, paid through {@code owner}, with the work banked toward a credited use as the
	 * Sculpting dispatcher banks it.
	 */
	private static OptionalDouble pay(ServerPlayer player, BloodManipulation owner, VerbSculpting sculpting, VerbTarget target) {
		int banked = BANKED.getOrDefault(player.getUUID(), 0);
		int credited = SculptingRules.creditedUses(banked, sculpting.cadence());
		OptionalDouble paid = owner.tryPerformVerbPulse(player, sculpting, target,
				new SculptingPulse(Verb.PROJECT, 0.0D, 1.0D, 0), credited, null);
		if (paid.isPresent()) BANKED.put(player.getUUID(), banked + Math.max(1, sculpting.cadence()));
		return paid;
	}

	/** Roots the player to {@code face} through Venous Cling's own root. */
	private static boolean root(ServerPlayer player, BloodManipulation owner, VerbTarget.Block face) {
		VerbSculpting root = parts().root();
		return root.claims(player, face) && pay(player, owner, root, face).isPresent();
	}

	/**
	 * Near the end of a haul, or just after the line let go, a face the body touches takes it: the line drops and the
	 * player clings. False when Venous Cling is not known, nothing is touched, or the root was refused.
	 */
	private static boolean clingOnArrival(ServerPlayer player, Hold hold) {
		if (hold.phase == Phase.HAULING && !MoveRules.clingsOnArrival(parts().anchor().distanceToAnchor(player))) {
			return false;
		}
		Optional<BloodManipulation> owner = knownOwner(player, MovePart.CLING);
		if (owner.isEmpty()) return false;
		Optional<VerbTarget.Block> touched = touchedFace(player);
		if (touched.isEmpty() || !root(player, owner.get(), touched.get())) return false;
		HOLDS.remove(player.getUUID());
		parts().anchor().loosen(player);
		return true;
	}

	/** The line let go: a player who can cling has a moment to reach the wall; otherwise the hold is over. */
	private static void land(ServerPlayer player, Hold hold) {
		if (knownOwner(player, MovePart.CLING).isEmpty()) {
			HOLDS.remove(player.getUUID());
			return;
		}
		hold.phase = Phase.LANDING;
		hold.landUntil = now(player) + MoveRules.LAND_GRACE_TICKS;
	}

	/** The face the body touches that can hold it, the one the look points into first. */
	private static Optional<VerbTarget.Block> touchedFace(Player player) {
		for (Direction face : MoveRules.clingFaces(player.getLookAngle())) {
			Optional<BlockPos> pos = ClingSurface.find(player, face);
			if (pos.isPresent()) return Optional.of(blockTarget(player, pos.get(), face));
		}
		return Optional.empty();
	}

	/**
	 * The sturdy face the crosshair rests on within the line's reach, read on either side; never floor the player could
	 * run on ({@link MoveRules#tendonTakes}).
	 */
	private static Optional<VerbTarget.Block> aimedFace(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getLookAngle().scale(parts().anchor().reach(player)));
		BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) return Optional.empty();
		if (!MoveRules.tendonTakes(hit.getDirection(), hit.getLocation().y, player.getY(),
				MovesetTuning.get().tendonFloorClearance())) {
			return Optional.empty();
		}
		VerbTarget.Block target = new VerbTarget.Block(hit, player.level().getBlockState(hit.getBlockPos()));
		return parts().line().claims(player, target) ? Optional.of(target) : Optional.empty();
	}

	private static VerbTarget.Block blockTarget(Player player, BlockPos pos, Direction face) {
		Vec3 point = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5D));
		return new VerbTarget.Block(new BlockHitResult(point, face, pos, false), player.level().getBlockState(pos));
	}

	/** What the movement key's parts do, as their memories lent it. */
	private static MoveParts parts() {
		return Moveset.moveParts();
	}

	private static long now(ServerPlayer player) {
		return player.server.getTickCount();
	}

	/** Shows the short rush on the body and sends the motion when the client did not already make it. */
	private static void launch(ServerPlayer player, BloodManipulation owner, Vec3 velocity, boolean predicted, double workScale) {
		player.setDeltaMovement(velocity);
		player.hasImpulse = true;
		player.resetFallDistance();
		// A dry pulse lands softer than the client guessed, so its motion is sent; a predicted full one is already moving.
		if (!predicted || workScale < 1.0D) player.hurtMarked = true;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.RUSH, 1, parts().rushLookTicks(), PlainBlood.forCaster(player, 1));
		ManipulationCastSounds.play(player.level(), player, owner);
	}

	// ── The press's two pulses ──

	/** A short burst along the walking input, or the look laid flat when standing still. */
	private record Rush(BloodManipulation owner, Vec3 direction, boolean predicted) implements VerbSculpting {
		@Override
		public Set<VerbTargetKind> wants() {
			return Set.of(VerbTargetKind.AIR);
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			return true;
		}

		@Override
		public int cadence() {
			return MovesetTuning.get().rushCooldownTicks();
		}

		@Override
		public double bloodPerPulse() {
			return MovesetTuning.get().rushMl();
		}

		@Override
		public boolean presentsCast() {
			return false;
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
			Vec3 rush = MoveRules.rushVelocity(direction, player.getLookAngle(),
					MovesetTuning.get().rushImpulse() * pulse.workScale());
			launch(player, owner, new Vec3(rush.x, Math.max(rush.y, player.getDeltaMovement().y), rush.z), predicted,
					pulse.workScale());
		}
	}

	/** While clinging: off the face along the look. */
	private record Leap(BloodManipulation owner, Vec3 faceNormal, boolean predicted) implements VerbSculpting {
		@Override
		public Set<VerbTargetKind> wants() {
			return Set.of(VerbTargetKind.AIR);
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			return true;
		}

		@Override
		public int cadence() {
			return MovesetTuning.get().rushCooldownTicks();
		}

		@Override
		public double bloodPerPulse() {
			return MovesetTuning.get().rushMl();
		}

		@Override
		public boolean presentsCast() {
			return false;
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
			ClingService.release(player, null);
			launch(player, owner, MoveRules.leapVelocity(player.getLookAngle(), faceNormal,
					MovesetTuning.get().rushImpulse() * pulse.workScale()), predicted, pulse.workScale());
		}
	}
}
