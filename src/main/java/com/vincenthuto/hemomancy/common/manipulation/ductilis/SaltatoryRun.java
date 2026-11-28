package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The signal run, Ductilis's movement key (blood moveset, stage 3), on Saltatory Conduction's kit
 * ({@link SaltatoryRules} holds its numbers and geometry). The press finds a charged body near the look, Disrupted or
 * marked, and carries the caster along a leg to it: a shallow arc, then on past it. Every tick of the leg is the body
 * moving through the space between, never a teleport: at contact the node takes a Ductilis hit and a knock along the
 * run, and a mark that fires its arc on that hit is spent; the caster runs on through the overrun and is let go still
 * moving. A press within the chain window of a contact rides the next leg from wherever the caster is, three nodes in
 * all; a press that finds no next node is the plain rush, and the chain ends. It replaces the press only: the hold
 * stays plain blood's cling and tendon.
 *
 * <p>Each leg is one pulse of Saltatory Conduction ({@link PulsePrice}), the first dearer than the rest, burning the top
 * band's Temper; a dry pulse softens only the contact. The cooldown, shared with the pinned R cast, starts when the chain
 * ends. Refused (the plain rush answers) while riding, asleep, on an elytra, travelling a nerve network, on cooldown, or
 * with no clear leg to a charged body.
 *
 * <p>The owner's client finds the same node from the synced charge, carries its own body along the same leg
 * ({@link #predictPress}, {@link #predictTick}) and keeps its own mirror of the chain and the cooldown; the server pays,
 * strikes and keeps its record in step, telling the client only where its result differs: a press it refused (the
 * service corrects it), a body far off its leg, an end it decides ({@link MoveService#stopGuess}). The server's run of a
 * leg, and of the chain window after it, is a {@link MovesetTicks} ticker, {@code "ductilis.run"}. Chains are a session
 * map, cleared through {@code TransientServerStateEvents}.
 */
public final class SaltatoryRun implements MoveStrike {
	/** The server's run of a leg and its chain window, under this name in {@link MovesetTicks}. */
	public static final String TICKER = "ductilis.run";
	/** How long a leg's cue lives: the longest leg, then the laid path fraying. */
	public static final int CUE_TICKS = SaltatoryRules.LEG_LIMIT_TICKS + 8;

	/** One leg being ridden, on either side. */
	static final class Ride {
		final int node;
		final boolean airborne;
		SaltatoryRules.Leg leg;
		double s;
		int ticks;
		boolean met;

		/** A ride begun: its first step is the press's own, so it starts one step along, its first tick counted. */
		Ride(int node, boolean airborne, SaltatoryRules.Leg leg) {
			this.node = node;
			this.airborne = airborne;
			this.leg = leg;
			this.s = SaltatoryRules.advance(leg, 0.0D);
			this.ticks = 1;
		}

		/** The velocity of the press's first step, from the chest at {@code chest}. */
		Vec3 firstStep(Vec3 chest) {
			return SaltatoryRules.step(chest, leg.at(s));
		}

		boolean done() {
			return met && s >= leg.length();
		}
	}

	/** One chain on either side: legs ridden, bodies passed, and when its window opened (a contact or a spent leg). */
	static final class Chain {
		int legs;
		long openedAt = -1L;
		final Set<Integer> passed = new HashSet<>();
	}

	/** A leg found from where the caster is now: its node and the leg, its overrun cut at any wall. */
	record Plan(LivingEntity node, SaltatoryRules.Leg leg, boolean airborne) {
	}

	private static final Map<UUID, Chain> CHAINS = new HashMap<>();
	private static final Map<UUID, Run> RUNS = new HashMap<>();

	/** The owner's client: the leg it carries, its mirror of the chain, and the tick its cooldown mirror runs out. */
	private static Ride clientRide;
	private static Chain clientChain;
	private static int clientReadyAt;
	private static Player clientOwner;

	// ── The key, on the server ──

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		BloodManipulation owner = owner();
		if (owner == null || !(player.level() instanceof ServerLevel level) || !Moveset.knows(player, owner) || !mayRun(player)) {
			return false;
		}
		long now = level.getGameTime();
		Run running = RUNS.get(player.getUUID());
		// A press while a leg still closes on its node is taken and does nothing: the next leg waits for the contact.
		if (running != null && running.riding() && !running.ride.met) return true;
		Chain chain = CHAINS.get(player.getUUID());
		boolean chaining = chain != null && SaltatoryRules.chains(chain.legs, chain.openedAt, now);
		if (!chaining) {
			if (chain != null) closeChain(player);
			if (owner.isOnCooldown(player)) return false;
			chain = new Chain();
		}
		Optional<Plan> plan = plan(player, chain.passed);
		if (plan.isEmpty()) {
			// Run, run, rush out: a press that finds no next node ends the chain and is the plain rush.
			if (chaining) closeChain(player);
			return false;
		}
		double price = SaltatoryRules.price(chain.legs);
		OptionalDouble paid = PulsePrice.pay(player, owner, price, SaltatoryRules.cadence(price), 1);
		if (paid.isEmpty()) {
			// Short of blood nothing moves and the chain ends; the client stops whatever it guessed.
			if (chaining) closeChain(player);
			if (predicted) MoveService.stopGuess(player);
			return true;
		}
		CHAINS.put(player.getUUID(), chain);
		ride(player, level, owner, chain, plan.get(), paid.getAsDouble(), predicted, true);
		return true;
	}

	/** The hold stays plain blood's: a cling on a touched face, a tendon to an aimed one. */
	@Override
	public boolean hold(ServerPlayer player) {
		return false;
	}

	@Override
	public int readyIn(ServerPlayer player) {
		BloodManipulation owner = owner();
		return owner == null ? 0 : (int) Math.max(0L, Math.min(Integer.MAX_VALUE, owner.getRemainingCooldownTicks(player)));
	}

	/**
	 * The pinned R cast (Saltatory Conduction's own, {@link SaltatoryConductionManip}): one leg to the node near the look,
	 * carried as the key's is, struck and let go; it chains nothing. False when there is no clear leg to a charged body.
	 */
	public static boolean single(ServerPlayer player) {
		BloodManipulation owner = owner();
		if (owner == null || !(player.level() instanceof ServerLevel level) || !mayRun(player)) return false;
		Optional<Plan> plan = plan(player, Set.of());
		if (plan.isEmpty()) return false;
		ride(player, level, owner, null, plan.get(), 1.0D, false, false);
		return true;
	}

	/** Whether the pinned cast would find a leg now: a charged body near the look with a clear way to it. Server only. */
	public static boolean hasNode(ServerPlayer player) {
		return mayRun(player) && plan(player, Set.of()).isPresent();
	}

	/** Starts one leg: its cue, its first step, and its ticker. */
	private static void ride(ServerPlayer player, ServerLevel level, BloodManipulation owner, @Nullable Chain chain, Plan plan,
			double work, boolean predicted, boolean chained) {
		Ride ride = new Ride(plan.node().getId(), plan.airborne(), plan.leg());
		if (chain != null) {
			chain.legs++;
			chain.passed.add(plan.node().getId());
		}
		Run run = new Run(ride, Math.min(1.0D, work), predicted, chained);
		RUNS.put(player.getUUID(), run);
		MovesetTicks.start(player, TICKER, run);
		MoveService.push(player, ride.firstStep(chest(player)), !predicted);
		player.resetFallDistance();
		// The cue carries the leg: from where the caster's chest starts to the node's chest, the overrun's length as the
		// radius, and the caster's id with the node's airborne flag in its lowest bit as the count.
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.SALTATORY_STEP, plan.leg().start(), plan.leg().node(),
				plan.leg().overrun(), CUE_TICKS, (player.getId() << 1) | (plan.airborne() ? 1 : 0));
		// The key's leg sounds its cast here; the pinned R cast already sounded through the cast's own path.
		if (chained) ManipulationCastSounds.play(level, player, owner);
	}

	/** The server's run of one leg, and of the chain window after it. */
	private static final class Run implements MovesetTicks.Ticker {
		final Ride ride;
		final double work;
		final boolean predicted;
		final boolean chained;
		boolean windowOnly;

		Run(Ride ride, double work, boolean predicted, boolean chained) {
			this.ride = ride;
			this.work = work;
			this.predicted = predicted;
			this.chained = chained;
		}

		boolean riding() {
			return !windowOnly;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			return windowOnly ? waitWindow(player) : carry(player, this);
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			RUNS.remove(player.getUUID(), this);
			// Replaced by the next leg, or let go by the run itself: the chain goes on. Death, a move or a logout ends it.
			if (why == MovesetTicks.End.DEATH || why == MovesetTicks.End.MOVED || why == MovesetTicks.End.LOGOUT) {
				CHAINS.remove(player.getUUID());
			}
		}

		/** After the leg: the chain window, then the chain closes and the cooldown starts. */
		private boolean waitWindow(ServerPlayer player) {
			Chain chain = CHAINS.get(player.getUUID());
			if (chain != null && SaltatoryRules.chains(chain.legs, chain.openedAt, player.level().getGameTime())) return true;
			if (chain != null) closeChain(player);
			return false;
		}
	}

	/** One server tick of a leg: false once the leg and its window are over. */
	private static boolean carry(ServerPlayer player, Run run) {
		Ride ride = run.ride;
		long now = player.level().getGameTime();
		if (ride.done()) {
			// The overrun's end was reached last tick: let go, still moving along the run.
			MoveService.push(player, SaltatoryRules.release(ride.leg.along()), !run.predicted);
			return afterLeg(player, run, now);
		}
		Vec3 expected = ride.leg.at(Math.min(ride.s, ride.leg.length()));
		LivingEntity node = node(player.level(), ride.node);
		boolean meets = advance(player, ride, node);
		if (meets) meet(player, run, node, now);
		if (!ride.met && SaltatoryRules.legSpent(ride.ticks)) {
			// The node fled behind cover or the caster was stopped: no strike, gravity back, the window opens from here.
			if (run.predicted) MoveService.stopGuess(player);
			return afterLeg(player, run, now);
		}
		boolean off = chest(player).distanceTo(expected) > SaltatoryRules.CORRECTION;
		MoveService.push(player, SaltatoryRules.step(chest(player), ride.leg.at(Math.min(ride.s, ride.leg.length()))),
				!run.predicted || off);
		player.resetFallDistance();
		return true;
	}

	/** A leg is over: a pin's run ends; a chain's waits out its window, or closes at its last node. */
	private static boolean afterLeg(ServerPlayer player, Run run, long now) {
		Chain chain = CHAINS.get(player.getUUID());
		if (!run.chained || chain == null) return false;
		if (!run.ride.met) chain.openedAt = now;
		if (chain.legs >= SaltatoryRules.MAX_NODES) {
			closeChain(player);
			return false;
		}
		run.windowOnly = true;
		return true;
	}

	/**
	 * One tick along the ride, on either side: re-aimed at a moving node until contact, a step further on, and whether
	 * contact was made this tick.
	 */
	private static boolean advance(Player player, Ride ride, @Nullable LivingEntity node) {
		ride.ticks++;
		if (!ride.met && node != null) ride.leg = ride.leg.toward(aimPoint(player, node), ride.airborne);
		ride.s = SaltatoryRules.advance(ride.leg, ride.s);
		if (ride.met) return false;
		double gap = node == null ? Double.MAX_VALUE : SaltatoryRules.gap(player.getBoundingBox(), node.getBoundingBox());
		double lag = chest(player).distanceTo(ride.leg.at(Math.min(ride.s, ride.leg.length())));
		if (!SaltatoryRules.contact(gap, ride.leg, ride.s, lag)) return false;
		ride.met = true;
		return true;
	}

	/** Contact: the node takes the hit and the knock (a charged node arcs on it), and the chain window opens. */
	private static void meet(ServerPlayer player, Run run, @Nullable LivingEntity node, long now) {
		Chain chain = CHAINS.get(player.getUUID());
		if (run.chained && chain != null) chain.openedAt = now;
		if (node == null || !node.isAlive() || !ManipulationCombatHelper.canHarm(player, node)
				|| !(player.level() instanceof ServerLevel level)) return;
		BloodManipulation owner = owner();
		if (owner == null) return;
		boolean charged = charged(node);
		boolean arced = false;
		// Full strength in the scope: the contact's damage already lands softer by the dry pulse's work share.
		try (var cast = SchoolDamage.cast(owner, player, 1.0F, 1.0F)) {
			SchoolHitContext hit = SchoolDamage.current();
			Discharge discharge = new Discharge();
			if (ConductionManager.claimHit(player, node, discharge)) {
				ManipulationCombatHelper.hurt(owner, player, node, level,
						SaltatoryRules.damage(SkillPointHelper.getCrimsonMasteryMultiplier(player), run.work),
						SaltatoryRules.DISRUPTED_TICKS, 1);
			}
			// The arc fired on this hit (its payoff recorded against the hit's root). A school reaction burst is the one
			// other payoff a run's hit can record, and it keeps the arc from firing. The charge stays (2026-11-27).
			var struck = SchoolStates.data(node);
			arced = charged && hit != null && struck.hasPaid(hit.rootAttack()) && struck.reactedAt != now;
		}
		double resist = node.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
		Vec3 knock = SaltatoryRules.shove(run.ride.leg.along()).scale(Math.max(0.0D, 1.0D - resist));
		node.push(knock.x, knock.y, knock.z);
		node.hurtMarked = true;
		Vec3 chest = chest(node);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.NERVE_HIT, chest, chest.add(run.ride.leg.along()), 0.7D, 10,
				arced ? 2 : 1);
		level.playSound(null, node.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4F, 1.8F);
	}

	/** The chain ends: its cooldown, shared with the pinned cast, starts now. */
	private static void closeChain(ServerPlayer player) {
		if (CHAINS.remove(player.getUUID()) == null) return;
		BloodManipulation owner = owner();
		if (owner != null) owner.restartCooldown(player);
	}

	// ── The key, on the owner's client ──

	/**
	 * The client rides the leg itself when its own reading finds a node and its blood covers the leg; with a node but too
	 * little blood it guesses nothing (the server's dry press moves nothing); with no node it guesses the plain rush.
	 */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		if (player != clientOwner) clearClient(player);
		BloodManipulation owner = owner();
		if (owner == null || !Moveset.knows(player, owner) || !mayRun(player)) return Prediction.PLAIN;
		long now = player.level().getGameTime();
		// A press while the guessed leg still closes on its node: the server takes it and does nothing.
		if (clientRide != null && !clientRide.met) return Prediction.SCHOOL;
		boolean chaining = clientChain != null && SaltatoryRules.chains(clientChain.legs, clientChain.openedAt, now);
		if (!chaining) {
			if (clientChain != null) closeClientChain(player);
			if (player.tickCount < clientReadyAt) return Prediction.PLAIN;
		}
		Chain chain = chaining ? clientChain : new Chain();
		Optional<Plan> plan = plan(player, chain.passed);
		if (plan.isEmpty()) {
			if (chaining) closeClientChain(player);
			return Prediction.PLAIN;
		}
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive() || volume.getBloodVolume() < SaltatoryRules.price(chain.legs)) {
			// Short of blood the server takes the press and moves nothing, so no plain rush is guessed: the client waits,
			// and a leg the server rides after all reaches it as motion sent. A chain it was riding ends, as the server's does.
			if (chaining) closeClientChain(player);
			return Prediction.NONE;
		}
		chain.legs++;
		chain.passed.add(plan.get().node().getId());
		clientChain = chain;
		clientRide = new Ride(plan.get().node().getId(), plan.get().airborne(), plan.get().leg());
		player.setDeltaMovement(clientRide.firstStep(chest(player)));
		player.resetFallDistance();
		return Prediction.SCHOOL;
	}

	/**
	 * Whether a press would ride a leg now (the owner's decision, 2026-11-27), by {@link #press}'s and
	 * {@link #predictPress}'s rules: a body free to run ("can't run now" riding, asleep, on wings or in a nerve network), a
	 * charged body near the look with a clear way to it ("no charged body" otherwise, when the plain rush answers; a
	 * chain's next leg skips the bodies it passed), and, outside a chain, the key's rest (the cast's cooldown, and a
	 * client's mirror). A press while a leg closes on its node is taken. A press short of blood moves nothing and is no
	 * fallback, so blood is not read here.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		BloodManipulation owner = owner();
		if (owner == null) return MoveReadiness.READY;
		if (!mayRun(player)) return MoveReadiness.not(CANNOT_RUN);
		long now = player.level().getGameTime();
		boolean client = player.level().isClientSide;
		Chain chain;
		if (client) {
			if (player != clientOwner) return readiness(player, null, owner, 0L);
			if (clientRide != null && !clientRide.met) return MoveReadiness.READY;
			chain = clientChain;
		} else {
			Run running = RUNS.get(player.getUUID());
			if (running != null && running.riding() && !running.ride.met) return MoveReadiness.READY;
			chain = CHAINS.get(player.getUUID());
		}
		boolean chaining = chain != null && SaltatoryRules.chains(chain.legs, chain.openedAt, now);
		return readiness(player, chaining ? chain : null, owner, client ? clientReadyAt - player.tickCount : 0L);
	}

	private static MoveReadiness readiness(Player player, @Nullable Chain chaining, BloodManipulation owner, long mirrored) {
		if (plan(player, chaining == null ? Set.of() : chaining.passed).isEmpty()) return MoveReadiness.not(NO_CHARGED_BODY);
		if (chaining != null) return MoveReadiness.READY;
		long rest = Math.max(mirrored, owner.getRemainingCooldownTicks(player));
		return MoveReadiness.cooling(rest, Math.max(SaltatoryRules.COOLDOWN_TICKS, owner.getCooldownTicks()));
	}

	/** The HUD's reasons for a press the plain rush answers. */
	public static final String NO_CHARGED_BODY = "no_charged_body", CANNOT_RUN = "cannot_run";

	/** One client tick of the guessed leg: carried, met, run on and let go, as the server's run does. */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		Ride ride = clientRide;
		if (ride == null || player != clientOwner) return false;
		long now = player.level().getGameTime();
		if (ride.done()) {
			player.setDeltaMovement(SaltatoryRules.release(ride.leg.along()));
			endClientLeg(player, now);
			return false;
		}
		if (advance(player, ride, node(player.level(), ride.node)) && clientChain != null) clientChain.openedAt = now;
		if (!ride.met && SaltatoryRules.legSpent(ride.ticks)) {
			endClientLeg(player, now);
			return false;
		}
		player.setDeltaMovement(SaltatoryRules.step(chest(player), ride.leg.at(Math.min(ride.s, ride.leg.length()))));
		player.resetFallDistance();
		return true;
	}

	@Override
	public void declined(Player player, int readyInTicks) {
		clientRide = null;
		clientChain = null;
		clientReadyAt = player.tickCount + Math.max(0, readyInTicks);
	}

	private static void endClientLeg(Player player, long now) {
		Ride ride = clientRide;
		clientRide = null;
		if (clientChain == null) return;
		if (ride != null && !ride.met) clientChain.openedAt = now;
		if (clientChain.legs >= SaltatoryRules.MAX_NODES) closeClientChain(player);
	}

	private static void closeClientChain(Player player) {
		clientChain = null;
		clientReadyAt = player.tickCount + SaltatoryRules.COOLDOWN_TICKS;
	}

	/** The owner's client forgets its ride, its chain and its cooldown mirror (a world change, a review scene's reset). */
	public static void clearClient() {
		clearClient(null);
	}

	private static void clearClient(@Nullable Player owner) {
		clientRide = null;
		clientChain = null;
		clientReadyAt = 0;
		clientOwner = owner;
	}

	// ── Readings, both sides ──

	/** The node for a press now, and the clear leg to it; empty when there is none. */
	static Optional<Plan> plan(Player player, Set<Integer> passed) {
		Level level = player.level();
		double range = SaltatoryRules.NODE_RANGE * SkillPointHelper.getSanguineReachMultiplier(player);
		Vec3 eye = player.getEyePosition();
		Map<Integer, LivingEntity> byId = new HashMap<>();
		List<SaltatoryRules.Body> bodies = new ArrayList<>();
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
				body -> body != player && body.isAlive() && !body.isSpectator())) {
			// The server also asks whether the caster may harm it; a client cannot, and its guess is corrected if wrong.
			if (!level.isClientSide && !ManipulationCombatHelper.canHarm(player, body)) continue;
			byId.put(body.getId(), body);
			bodies.add(new SaltatoryRules.Body(body.getId(), chest(body), charged(body), ManipulationCombatHelper.visible(player, body)));
		}
		Optional<SaltatoryRules.Body> found = SaltatoryRules.node(eye, player.getLookAngle(), range, bodies, passed);
		if (found.isEmpty()) return Optional.empty();
		LivingEntity node = byId.get(found.get().id());
		boolean airborne = !node.onGround() && !node.isInWater();
		SaltatoryRules.Leg leg = SaltatoryRules.leg(chest(player), aimPoint(player, node), airborne);
		// The way to the node must be clear for the caster's box; a wall in the overrun only cuts it short.
		for (Vec3 point : SaltatoryRules.sweep(leg, 0.0D, leg.chord())) {
			if (!clear(player, point)) return Optional.empty();
		}
		double overrun = 0.0D;
		for (Vec3 point : SaltatoryRules.sweep(leg, leg.chord(), leg.length())) {
			if (!clear(player, point)) break;
			overrun = point.distanceTo(leg.node());
		}
		return Optional.of(new Plan(node, leg.cut(overrun), airborne));
	}

	/** Whether the caster's box, its centre moved to {@code chest}, meets no block. */
	private static boolean clear(Player player, Vec3 chest) {
		AABB box = player.getBoundingBox();
		return player.level().noCollision(player, box.move(chest.subtract(box.getCenter())));
	}

	/** Whether {@code body} carries the school's charge: any level of Disrupted, read from the synced state on a client. */
	static boolean charged(LivingEntity body) {
		return SchoolStates.charged(body);
	}

	static boolean mayRun(Player player) {
		return SaltatoryRules.mayRun(player.isPassenger(), player.isSleeping(), player.isFallFlying(),
				AxonalTransductionManager.isTraveling(player));
	}

	private static Vec3 chest(Entity entity) {
		return entity.getBoundingBox().getCenter();
	}

	/**
	 * Where the caster's chest is carried to at the node: the node's chest, raised for a body shorter than the caster so
	 * the caster's feet never run below the node's.
	 */
	private static Vec3 aimPoint(Player player, LivingEntity node) {
		Vec3 chest = chest(node);
		double lowest = node.getY() + player.getBbHeight() * 0.5D;
		return chest.y >= lowest ? chest : new Vec3(chest.x, lowest, chest.z);
	}

	@Nullable
	private static LivingEntity node(Level level, int id) {
		return level.getEntity(id) instanceof LivingEntity living && living.isAlive() ? living : null;
	}

	@Nullable
	private static BloodManipulation owner() {
		return ManipulationInit.getByName("saltatory_conduction");
	}

	// ── Queries ──

	/** Legs ridden in {@code player}'s running chain, or 0 with none. Server only. */
	public static int legs(Player player) {
		Chain chain = CHAINS.get(player.getUUID());
		return chain == null ? 0 : chain.legs;
	}

	/** Whether a leg is being ridden for {@code player} on the server now. */
	public static boolean riding(Player player) {
		Run run = RUNS.get(player.getUUID());
		return run != null && run.riding();
	}

	/** Whether {@code player}'s leg being ridden has met its node. Server only. */
	public static boolean met(Player player) {
		Run run = RUNS.get(player.getUUID());
		return run != null && run.riding() && run.ride.met;
	}

	public static void clearSessionState() {
		CHAINS.clear();
		RUNS.clear();
	}

	public static void logout(Player player) {
		CHAINS.remove(player.getUUID());
		RUNS.remove(player.getUUID());
	}
}
