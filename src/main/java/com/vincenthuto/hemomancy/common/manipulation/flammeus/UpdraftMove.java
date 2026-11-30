package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Updraft, Flammeus's school movement (blood moveset, stage 3), carried by Scalding Updraft's kit. The press
 * lights a short jet under the soles off footing, the gesture picking the jet (sneaking Expulsive, looking up Soaring,
 * else Scalding, each paid through its own form); the jet is a thrust the body rides, steered along the walking input,
 * and it scalds the column it leaves. The hold, with Suspended Updraft known and unlocked and nothing for plain blood's
 * latch to take, hangs the body dead still on the heat once the jet burns out, banking stoke with each pulse, and the
 * release (or the hang's last tick) drops it like a stone into a slam. It replaces the press only on footing and the
 * hold only where plain blood's latch would take nothing, so a Flammeus player still dashes in the air, clings and zips.
 *
 * <p>The jet, the coast after it, the plunge and the fall-distance hold above the take-off height run as one
 * {@link MovesetTicks} ticker; the hang is the hold's own {@link #tick}, driven from the server. Fall distance is kept
 * at nothing while the body is above where it took off, so landing back at the same level hurts nothing and a drop below
 * it counts from there. The owner's client guesses the jet ({@link #predictPress}, {@link #predictTick}) against its own
 * mirror of the cooldown; the server pushes the jet's motion itself whenever the client did not make it (unguessed, or a
 * dry press, which it corrects first), and the hang and the plunge always.
 *
 * <p>The flights and the cooldowns are session maps, cleared through {@code TransientServerStateEvents}; the client's
 * mirror and guess are forgotten when the client leaves a world.
 */
public final class UpdraftMove implements MoveStrike {
	private static final String TICKER = "flammeus.updraft";
	/** A hair under the take-off height still counts as at it. */
	private static final double TAKEOFF_SLACK = 0.05D;

	private static final Map<UUID, Flight> FLIGHTS = new HashMap<>();
	/** The game tick each player's Updraft may light again. */
	private static final Map<UUID, Long> READY_AT = new HashMap<>();
	/** The owner's client: its mirror of when the Updraft may light again, and the jet it is guessing. */
	private static final Map<UUID, Long> CLIENT_READY_AT = new ConcurrentHashMap<>();
	private static final Map<UUID, ClientJet> CLIENT_JETS = new ConcurrentHashMap<>();

	private enum Phase {
		/** The jet burns. */
		JET,
		/** The jet is out: falling free, fall distance held above the take-off height until landing. */
		COAST,
		/** Hanging on the heat while the key is held. */
		HANG,
		/** Dropping like a stone into the slam. */
		PLUNGE
	}

	/** One press's flight, as the server drives it. */
	private static final class Flight {
		final UpdraftMoveRules.Form form;
		final BloodManipulation owner;
		final double work;
		/** Whether the owner's client is making the jet's motion itself, so the server's pushes are not sent. */
		final boolean guessed;
		final double takeoffY;
		final Vec3 steer;
		final Set<Integer> scalded = new HashSet<>();
		Phase phase = Phase.JET;
		int ticks;
		double vx, vy, vz;
		/** Whether this press's hold may still be taken: a later press that the Updraft did not take ends it. */
		boolean latchable = true;
		boolean held;
		int hangTicks;
		int stoke;
		int plungeTicks;
		boolean cooling;

		Flight(UpdraftMoveRules.Form form, BloodManipulation owner, double work, boolean guessed, double takeoffY, Vec3 steer) {
			this.form = form;
			this.owner = owner;
			this.work = work;
			this.guessed = guessed;
			this.takeoffY = takeoffY;
			this.steer = steer;
		}
	}

	/** The jet the owner's client is guessing. */
	private record ClientJet(UpdraftMoveRules.Form form, Vec3 steer) {
	}

	// ── The press ──

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		UUID id = player.getUUID();
		Flight running = FLIGHTS.get(id);
		if (running != null && running.phase != Phase.COAST) {
			// A press while the jet burns or the body plunges is plain blood's dash: the jet or plunge is cut short.
			running.latchable = false;
			if (running.phase == Phase.JET || running.phase == Phase.PLUNGE) coast(player, running);
			return false;
		}
		if (!footing(player) || !ready(player)) {
			if (running != null) running.latchable = false;
			return false;
		}
		UpdraftMoveRules.Form form = gesture(player);
		BloodManipulation owner = ManipulationInit.getByName(form.owner);
		OptionalDouble work = owner == null ? OptionalDouble.empty()
				: PulsePrice.pay(player, owner, form.price, form.cooldownTicks, 1);
		if (work.isEmpty()) {
			if (running != null) running.latchable = false;
			return false;
		}
		launch(player, form, owner, work.getAsDouble(), predicted, direction);
		return true;
	}

	/** Lights the jet: the first lift, the throw or the first scald, the cue, and the ticker that carries the rest. */
	private void launch(ServerPlayer player, UpdraftMoveRules.Form form, BloodManipulation owner, double work, boolean predicted,
			Vec3 direction) {
		boolean guessed = predicted && work >= 1.0D;
		Flight flight = new Flight(form, owner, work, guessed, player.getY(), UpdraftMoveRules.steer(direction, form.steer));
		flight.vx = flight.steer.x;
		flight.vz = flight.steer.z;
		flight.vy = UpdraftMoveRules.lift(0.0D);
		FLIGHTS.put(player.getUUID(), flight);
		// The client guessed a full jet the server could not pay in full: its guess ends (told the wait of this jet and
		// its cooldown, now that the flight is recorded) and the server's motion stands.
		if (predicted && !guessed) MoveService.stopGuess(player);
		MoveService.push(player, new Vec3(flight.vx, flight.vy, flight.vz), !guessed);
		player.resetFallDistance();
		if (form == UpdraftMoveRules.Form.EXPULSIVE) expel(player, flight);
		else {
			wash(player, flight);
			scald(player, flight);
		}
		MovesetTicks.start(player, TICKER, new Burn(this, flight));
		// Replayed, not refreshed: a second jet inside the last one's cue would otherwise draw on that cue's spent clock.
		ManipulationVisuals.replay(player, ManipulationVisuals.Form.UPDRAFT_LAUNCH, form.ordinal(),
				form.jetTicks + UpdraftMoveRules.TRAIL_TICKS + UpdraftMoveRules.FRAY_TICKS, UpdraftMoveRules.launchCue(form));
		ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, "scalding_updraft",
				form == UpdraftMoveRules.Form.SOARING ? 0.8F : form == UpdraftMoveRules.Form.EXPULSIVE ? 1.2F : 1.0F);
	}

	/** The ticker that carries a flight: the jet, the coast, the plunge, and the fall-distance hold all through. */
	private record Burn(UpdraftMove move, Flight flight) implements MovesetTicks.Ticker {
		@Override
		public boolean tick(ServerPlayer player) {
			return move.step(player, flight);
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			if (FLIGHTS.get(player.getUUID()) == flight) FLIGHTS.remove(player.getUUID());
			// A flight cut off by a death or a move still starts its cooldown; a logout forgets it.
			if (why != MovesetTicks.End.LOGOUT && why != MovesetTicks.End.STOPPED) cool(player, flight);
		}
	}

	/** One server tick of a flight; false when it is over. */
	private boolean step(ServerPlayer player, Flight flight) {
		flight.ticks++;
		if (HemoCapabilityAccess.getCling(player).isClinging() || player.getAbilities().flying) {
			// A cling or another flight grant ends it where it stands: no plunge, no slam.
			flight.held = false;
			cool(player, flight);
			return false;
		}
		if (flight.phase == Phase.HANG || flight.phase == Phase.PLUNGE || player.getY() >= flight.takeoffY - TAKEOFF_SLACK) {
			player.resetFallDistance();
		}
		return switch (flight.phase) {
			case JET -> {
				jet(player, flight);
				yield true;
			}
			// The hold drives the hang; a hang whose hold is gone falls free.
			case HANG -> {
				if (!MoveService.schoolHolding(player)) {
					flight.held = false;
					coast(player, flight);
				}
				yield true;
			}
			case PLUNGE -> plunge(player, flight);
			case COAST -> !landed(player, flight) && flight.ticks <= UpdraftMoveRules.COAST_MAX_TICKS;
		};
	}

	/** One tick of the jet: thrust under the cap, steer, scald the column; at its last tick, the hang or the coast. */
	private void jet(ServerPlayer player, Flight flight) {
		if (flight.ticks >= flight.form.jetTicks) {
			if (flight.held) hang(player, flight);
			else coast(player, flight);
			return;
		}
		flight.vy = UpdraftMoveRules.thrust(UpdraftMoveRules.fall(flight.vy), flight.form.cap, flight.work);
		flight.vx = UpdraftMoveRules.drift(flight.vx) + flight.steer.x;
		flight.vz = UpdraftMoveRules.drift(flight.vz) + flight.steer.z;
		MoveService.push(player, new Vec3(flight.vx, flight.vy, flight.vz), !flight.guessed);
		scald(player, flight);
	}

	/** The jet is out and the body falls free; the cooldown starts now unless the hold took it. */
	private static void coast(ServerPlayer player, Flight flight) {
		flight.phase = Phase.COAST;
		cool(player, flight);
	}

	/** Whether a coasting body is down: on footing, in water, clinging, or fallen below where it took off. */
	private static boolean landed(ServerPlayer player, Flight flight) {
		return player.onGround() || player.isInWater() || player.onClimbable()
				|| player.getY() < flight.takeoffY - TAKEOFF_SLACK;
	}

	// ── The hold: hang and slam ──

	@Override
	public boolean hold(ServerPlayer player) {
		Flight flight = FLIGHTS.get(player.getUUID());
		if (flight == null || !flight.latchable || flight.held || (flight.phase != Phase.JET && flight.phase != Phase.COAST)) return false;
		BloodManipulation suspended = ManipulationInit.getByName(UpdraftMoveRules.HANG_OWNER);
		if (player.onGround() || !Moveset.knows(player, suspended)) return false;
		// Plain blood keeps whatever its latch would take: a wall to cling to, a face for the line.
		if (MoveService.plainLatch(player) != MoveRules.Latch.NONE) return false;
		flight.held = true;
		if (flight.phase == Phase.COAST) {
			// The jet already burned out (Expulsive's is short): the hang begins now, and the cooldown waits for the slam.
			READY_AT.remove(player.getUUID());
			flight.cooling = false;
			hang(player, flight);
		}
		return true;
	}

	/** The hang begins: vertical speed held at nothing from here. */
	private static void hang(ServerPlayer player, Flight flight) {
		flight.phase = Phase.HANG;
		flight.hangTicks = 0;
		flight.vy = 0.0D;
	}

	/** One held tick: while hanging, a pulse every ten ticks banking stoke, the body held still, and at its end the plunge. */
	@Override
	public void tick(ServerPlayer player) {
		Flight flight = FLIGHTS.get(player.getUUID());
		if (flight == null || !flight.held || flight.phase != Phase.HANG) return;
		if (UpdraftMoveRules.hangPulseDue(flight.hangTicks)) {
			BloodManipulation suspended = ManipulationInit.getByName(UpdraftMoveRules.HANG_OWNER);
			OptionalDouble paid = suspended == null ? OptionalDouble.empty()
					: PulsePrice.pay(player, suspended, UpdraftMoveRules.HANG_PULSE_ML, UpdraftMoveRules.HANG_PULSE_EVERY, 1);
			if (paid.isEmpty()) {
				// Unpaid: the hold lets go of the body, which falls normally from here, with no plunge.
				flight.held = false;
				coast(player, flight);
				return;
			}
			flight.stoke = UpdraftMoveRules.stoke(flight.stoke);
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.UPDRAFT_HANG, flight.stoke,
					UpdraftMoveRules.HANG_PULSE_EVERY + UpdraftMoveRules.HANG_CUE_TICKS, UpdraftMoveRules.hangCue(flight.stoke, false));
		}
		flight.vx *= UpdraftMoveRules.HANG_KEEP;
		flight.vz *= UpdraftMoveRules.HANG_KEEP;
		flight.vy = 0.0D;
		MoveService.push(player, new Vec3(flight.vx, 0.0D, flight.vz));
		player.resetFallDistance();
		if (++flight.hangTicks >= UpdraftMoveRules.HANG_MAX_TICKS) {
			flight.held = false;
			plungeFrom(player, flight);
		}
	}

	/**
	 * The key came up, or the hold was ended for it. Let go during the hang, the body plunges, unless it was ended
	 * because the key no longer answers this move (the focus left the hand, the family changed), the body clings, flies
	 * or is dead: then it falls normally. Let go before the hang began, the hold simply ends.
	 */
	@Override
	public void release(ServerPlayer player) {
		Flight flight = FLIGHTS.get(player.getUUID());
		if (flight == null || !flight.held) return;
		flight.held = false;
		if (flight.phase != Phase.HANG) return;
		if (plungeAllowed(player)) plungeFrom(player, flight);
		else coast(player, flight);
	}

	private boolean plungeAllowed(ServerPlayer player) {
		return player.isAlive() && MoveService.armed(player) && !HemoCapabilityAccess.getCling(player).isClinging()
				&& !player.getAbilities().flying && Moveset.move(player).filter(move -> move == this).isPresent();
	}

	/** Straight down, fast. */
	private static void plungeFrom(ServerPlayer player, Flight flight) {
		flight.phase = Phase.PLUNGE;
		flight.plungeTicks = 0;
		flight.vx = 0.0D;
		flight.vz = 0.0D;
		flight.vy = -UpdraftMoveRules.PLUNGE_SPEED;
		MoveService.push(player, new Vec3(0.0D, flight.vy, 0.0D));
		player.resetFallDistance();
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.UPDRAFT_HANG, flight.stoke,
				UpdraftMoveRules.PLUNGE_MAX_TICKS + UpdraftMoveRules.HANG_CUE_TICKS, UpdraftMoveRules.hangCue(flight.stoke, true));
	}

	/** One plunge tick: water stops it, landing slams, and one that finds no ground by its last tick lets the body fall. */
	private static boolean plunge(ServerPlayer player, Flight flight) {
		if (player.isInWater()) {
			endPlunge(player, flight);
			return false;
		}
		if (player.onGround()) {
			slam(player, flight);
			endPlunge(player, flight);
			return false;
		}
		if (++flight.plungeTicks > UpdraftMoveRules.PLUNGE_MAX_TICKS) {
			endPlunge(player, flight);
			return false;
		}
		MoveService.push(player, new Vec3(0.0D, -UpdraftMoveRules.PLUNGE_SPEED, 0.0D));
		player.resetFallDistance();
		return true;
	}

	private static void endPlunge(ServerPlayer player, Flight flight) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.UPDRAFT_HANG, 0.0D, 0, 0);
		cool(player, flight);
	}

	/** The slam: what stands round the landing takes the stoke, as a direct Flammeus hit, and is thrown out. */
	private static void slam(ServerPlayer player, Flight flight) {
		ServerLevel level = player.serverLevel();
		BloodManipulation suspended = ManipulationInit.getByName(UpdraftMoveRules.HANG_OWNER);
		double radius = UpdraftMoveRules.slamRadius(flight.stoke);
		Vec3 feet = player.position();
		float damage = (float) (UpdraftMoveRules.slamDamage(flight.stoke) * SkillPointHelper.getCrimsonMasteryMultiplier(player));
		if (suspended != null) {
			try (var cast = SchoolDamage.cast(suspended, player, 1.0F)) {
				for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(radius + 1.0D),
						body -> ManipulationCombatHelper.canHarm(player, body)
								&& horizontal(body.position(), feet) <= radius + body.getBbWidth() * 0.5D
								&& Math.abs(body.getY() - feet.y) <= radius)) {
					body.invulnerableTime = 0;
					ManipulationCombatHelper.hurt(suspended, player, body, level, damage, UpdraftMoveRules.slamSearingTicks(flight.stoke), 1);
					throwOut(body, feet, UpdraftMoveRules.SLAM_OUT, UpdraftMoveRules.SLAM_UP);
				}
			}
		}
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.UPDRAFT_SLAM, feet, feet.add(0.0D, 1.0D, 0.0D), radius,
				UpdraftMoveRules.SLAM_CUE_TICKS, UpdraftMoveRules.slamCue(flight.stoke));
		ManipulationCastSounds.play(level, player.blockPosition(), SoundSource.PLAYERS, "scalding_updraft", 0.6F);
	}

	// ── The scald ──

	/** Each jet tick, the column under the soles: each body in it scalded once a press. */
	private static void scald(ServerPlayer player, Flight flight) {
		Vec3 feet = player.position();
		AABB column = new AABB(feet.x - UpdraftMoveRules.COLUMN_HALF_WIDTH, feet.y - UpdraftMoveRules.COLUMN_DEPTH,
				feet.z - UpdraftMoveRules.COLUMN_HALF_WIDTH, feet.x + UpdraftMoveRules.COLUMN_HALF_WIDTH, feet.y,
				feet.z + UpdraftMoveRules.COLUMN_HALF_WIDTH);
		ServerLevel level = player.serverLevel();
		float damage = (float) (UpdraftMoveRules.SCALD_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player) * flight.work);
		try (var cast = SchoolDamage.cast(flight.owner, player, 1.0F)) {
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, column,
					body -> ManipulationCombatHelper.canHarm(player, body))) {
				if (!flight.scalded.add(body.getId())) continue;
				body.invulnerableTime = 0;
				ManipulationCombatHelper.hurt(flight.owner, player, body, level, damage, UpdraftMoveRules.SCALD_SEARING_TICKS, 1);
			}
		}
	}

	/** A Scalding or Soaring jet's wash at the press: what stands near the feet is singed, once a press, and not thrown. */
	private static void wash(ServerPlayer player, Flight flight) {
		Vec3 feet = player.position();
		double radius = UpdraftMoveRules.WASH_RADIUS;
		ServerLevel level = player.serverLevel();
		float damage = (float) (UpdraftMoveRules.WASH_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player) * flight.work);
		try (var cast = SchoolDamage.cast(flight.owner, player, 1.0F)) {
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(radius + 1.0D),
					body -> ManipulationCombatHelper.canHarm(player, body)
							&& body.position().distanceTo(feet) <= radius + body.getBbWidth() * 0.5D)) {
				if (!flight.scalded.add(body.getId())) continue;
				body.invulnerableTime = 0;
				ManipulationCombatHelper.hurt(flight.owner, player, body, level, damage, UpdraftMoveRules.SCALD_SEARING_TICKS, 1);
			}
		}
	}

	/** Expulsive's throw at the press: everything round the feet is scalded and thrown out. */
	private static void expel(ServerPlayer player, Flight flight) {
		Vec3 feet = player.position();
		double radius = UpdraftMoveRules.THROW_RADIUS;
		ServerLevel level = player.serverLevel();
		float damage = (float) (UpdraftMoveRules.THROW_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player) * flight.work);
		try (var cast = SchoolDamage.cast(flight.owner, player, 1.0F)) {
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(radius + 1.0D),
					body -> ManipulationCombatHelper.canHarm(player, body)
							&& body.position().distanceTo(feet) <= radius + body.getBbWidth() * 0.5D)) {
				if (!flight.scalded.add(body.getId())) continue;
				body.invulnerableTime = 0;
				ManipulationCombatHelper.hurt(flight.owner, player, body, level, damage, UpdraftMoveRules.SCALD_SEARING_TICKS, 1);
				throwOut(body, feet, UpdraftMoveRules.THROW_OUT * flight.work, UpdraftMoveRules.THROW_UP * flight.work);
			}
		}
	}

	private static void throwOut(LivingEntity body, Vec3 from, double out, double up) {
		Vec3 away = new Vec3(body.getX() - from.x, 0.0D, body.getZ() - from.z);
		away = away.lengthSqr() < 1.0E-6D ? Vec3.ZERO : away.normalize().scale(out);
		body.push(away.x, up, away.z);
		body.hurtMarked = true;
	}

	private static double horizontal(Vec3 a, Vec3 b) {
		double dx = a.x - b.x, dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	// ── Cooldown ──

	/** Starts the flight's cooldown once. */
	private static void cool(ServerPlayer player, Flight flight) {
		if (flight.cooling) return;
		flight.cooling = true;
		READY_AT.put(player.getUUID(), player.level().getGameTime() + flight.form.cooldownTicks);
	}

	private static boolean ready(ServerPlayer player) {
		Long ready = READY_AT.get(player.getUUID());
		return ready == null || player.level().getGameTime() >= ready;
	}

	@Override
	public int readyIn(ServerPlayer player) {
		Flight flight = FLIGHTS.get(player.getUUID());
		if (flight != null && !flight.cooling) {
			// Not cooling yet: at least the rest of the jet and the whole cooldown.
			return Math.max(0, flight.form.jetTicks - flight.ticks) + flight.form.cooldownTicks;
		}
		Long ready = READY_AT.get(player.getUUID());
		return ready == null ? 0 : (int) Math.max(0L, ready - player.level().getGameTime());
	}

	// ── Both sides ──

	/** Off footing, the Updraft does not light: on the ground, in water, or on a ladder, as the cast on R needs. */
	private static boolean footing(Player player) {
		return player.onGround() || player.isInWater() || player.onClimbable();
	}

	/** The jet the player's gesture lights now, falling to Scalding when its form is not known and unlocked. */
	private static UpdraftMoveRules.Form gesture(Player player) {
		return UpdraftMoveRules.gesture(player.isShiftKeyDown(), player.getXRot(),
				form -> Moveset.knows(player, ManipulationInit.getByName(form.owner)));
	}

	// ── The owner's client ──

	/**
	 * The owner's client on the press: it lights the jet itself when its mirror says the Updraft is ready, the body has
	 * footing and is not clinging, and the blood it sees covers the gesture's price; the jet is then carried by
	 * {@link #predictTick}. Off footing, or while its mirror counts down, the server will rush, so it guesses the plain
	 * rush. Otherwise it guesses nothing and the server's answer sends its motion.
	 */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		if (!footing(player)) return Prediction.PLAIN;
		UUID id = player.getUUID();
		long now = player.level().getGameTime();
		Long ready = CLIENT_READY_AT.get(id);
		if (ready != null && now < ready) return Prediction.PLAIN;
		if (HemoCapabilityAccess.getCling(player).isClinging()) return Prediction.NONE;
		UpdraftMoveRules.Form form = gesture(player);
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		if (volume == null || !volume.isActive() || volume.getBloodVolume() < form.price) return Prediction.NONE;
		Vec3 steer = UpdraftMoveRules.steer(direction, form.steer);
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x + steer.x, UpdraftMoveRules.lift(motion.y), motion.z + steer.z);
		player.hasImpulse = true;
		player.resetFallDistance();
		CLIENT_JETS.put(id, new ClientJet(form, steer));
		CLIENT_READY_AT.put(id, now + form.jetTicks + form.cooldownTicks);
		return Prediction.SCHOOL;
	}

	/**
	 * Whether a press would light the jet now (the owner's decision, 2026-11-27), by {@link #press}'s and
	 * {@link #predictPress}'s rules in their order: footing ("in the air" otherwise, when the plain rush dashes), the
	 * Updraft's rest (the server's record, a client's mirror), and the blood for the gesture's jet.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		if (!footing(player)) return MoveReadiness.not(MoveReadiness.IN_THE_AIR);
		UpdraftMoveRules.Form form = gesture(player);
		long rest = player instanceof ServerPlayer server ? readyIn(server)
				: CLIENT_READY_AT.getOrDefault(player.getUUID(), 0L) - player.level().getGameTime();
		return MoveReadiness.first(MoveReadiness.cooling(rest, form.jetTicks + form.cooldownTicks),
				MoveReadiness.blood(player, form.price));
	}

	/** The owner's client, each tick of a jet it lit: the same thrust and steer the server's record gives, to its end. */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		ClientJet jet = CLIENT_JETS.get(player.getUUID());
		if (jet == null) return false;
		if (ticks >= jet.form().jetTicks) {
			CLIENT_JETS.remove(player.getUUID());
			return false;
		}
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(motion.x + jet.steer().x, UpdraftMoveRules.thrust(motion.y, jet.form().cap, 1.0D),
				motion.z + jet.steer().z);
		player.hasImpulse = true;
		return true;
	}

	/** The server refused or ended the guessed jet: stop it, and restamp the mirror from what the server said. */
	@Override
	public void declined(Player player, int readyInTicks) {
		CLIENT_JETS.remove(player.getUUID());
		CLIENT_READY_AT.put(player.getUUID(), player.level().getGameTime() + Math.max(0, readyInTicks));
	}

	// ── Queries ──

	/** Whether a flight of the player's is running now (a jet, a coast, a hang or a plunge). For tests. */
	public static boolean flying(Player player) {
		return player != null && FLIGHTS.containsKey(player.getUUID());
	}

	/** Whether the player is hanging on the heat now. For tests. */
	public static boolean hanging(Player player) {
		Flight flight = player == null ? null : FLIGHTS.get(player.getUUID());
		return flight != null && flight.phase == Phase.HANG;
	}

	/** Whether the player is plunging now. For tests. */
	public static boolean plunging(Player player) {
		Flight flight = player == null ? null : FLIGHTS.get(player.getUUID());
		return flight != null && flight.phase == Phase.PLUNGE;
	}

	/** The stoke the hang has banked. For tests. */
	public static int stoke(Player player) {
		Flight flight = player == null ? null : FLIGHTS.get(player.getUUID());
		return flight == null ? 0 : flight.stoke;
	}

	/** The form the running flight lit, or null. For tests. */
	public static UpdraftMoveRules.Form form(Player player) {
		Flight flight = player == null ? null : FLIGHTS.get(player.getUUID());
		return flight == null ? null : flight.form;
	}

	// ── Session state ──

	public static void clearSessionState() {
		FLIGHTS.clear();
		READY_AT.clear();
	}

	public static void logout(Player player) {
		FLIGHTS.remove(player.getUUID());
		READY_AT.remove(player.getUUID());
	}

	/** The client forgets its mirror and guess when it leaves a world. */
	public static void clearClient() {
		CLIENT_READY_AT.clear();
		CLIENT_JETS.clear();
	}
}
