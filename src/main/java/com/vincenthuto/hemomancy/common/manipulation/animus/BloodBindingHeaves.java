package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Blood Binding's heave (blood moveset, stage 3): the accent of a binding hold. Every body the hold binds is torn loose
 * and reeled in to a fan of landing points before the caster's feet, where it lands with one level of Sanguine Pressure
 * and is staggered, so the tap and a pinned Aneurysm land next. A body Animus's mass may not move is hit where it
 * stands and tugged once. The reel runs as the caster's {@link MovesetTicks} work, so it goes on after the heavy is let
 * go; the caster's death, logout, respawn or a change of dimension lets every body in flight go where it is.
 *
 * <p>One heave a hold: once it is done the bind holds nothing more ({@link #holds}) until the heavy is let go. The per-
 * caster state (when the hold first bound a body, what it binds, the heave and its cooldown) is a session map, cleared
 * and removed on logout through {@code TransientServerStateEvents}. Every number is in {@link BloodBindingHeaveRules}.
 */
public final class BloodBindingHeaves {
	/** The reel's name among the caster's moveset work. */
	public static final String TICKER = "animus.heave";
	private static final Map<UUID, State> STATES = new ConcurrentHashMap<>();

	/** One caster's binding hold, as the heave reads it. */
	private static final class State {
		/** The game tick the current hold first bound a body; -1 with none bound yet. */
		long boundSince = -1L;
		/** The bodies the hold's last paid pulse bound. */
		final List<Integer> bound = new ArrayList<>();
		/** Set by a heave, cleared when the heavy is let go: the bind holds nothing more meanwhile. */
		boolean heaved;
		long heavedAt = Long.MIN_VALUE;
		/** The game tick the next heave may come. */
		long readyAt = Long.MIN_VALUE;
	}

	private BloodBindingHeaves() {
	}

	/** A pulse of the binding hold bound {@code bodies}: they are the ones a heave would take. */
	static void bound(ServerPlayer player, List<LivingEntity> bodies) {
		State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
		state.bound.clear();
		for (LivingEntity body : bodies) state.bound.add(body.getId());
		if (!bodies.isEmpty() && state.boundSince < 0L) state.boundSince = player.level().getGameTime();
	}

	/**
	 * The binding session ended. Let go ({@code released}), the heave's hold is over and the bind may hold again;
	 * otherwise (the aim moved off, the claim lapsed) only the bound-since count starts again.
	 */
	static void ended(ServerPlayer player, boolean released) {
		State state = STATES.get(player.getUUID());
		if (state == null) return;
		state.boundSince = -1L;
		state.bound.clear();
		if (released) state.heaved = false;
	}

	/**
	 * Whether the bind may hold this pulse: not after a heave in the same hold. A hold begun after the heave (the
	 * use button let go and pressed again) clears it, even when no binding session was open to be released.
	 */
	static boolean holds(ServerPlayer player) {
		State state = STATES.get(player.getUUID());
		if (state == null || !state.heaved) return true;
		int held = MovesetHolds.heldTicks(player);
		if (held >= 0 && player.level().getGameTime() - held > state.heavedAt) {
			state.heaved = false;
			return true;
		}
		return false;
	}

	/** Whether the caster heaved during this hold; for tests and the HUD. */
	public static boolean heaved(Player player) {
		State state = STATES.get(player.getUUID());
		return state != null && state.heaved;
	}

	/** Whether bodies are still being reeled in to the caster. */
	public static boolean reeling(Player player) {
		return MovesetTicks.running(player, TICKER);
	}

	/**
	 * The accent: heaves every body the hold binds, paying {@link BloodBindingHeaveRules#PRICE_PULSES} of the form's
	 * pulse through {@code owner}, the form whose hold is open. Returns whether it heaved; short blood, a hold too young,
	 * the cooldown or nothing bound does nothing and the bind holds on.
	 */
	static boolean heave(ServerPlayer player, BloodManipulation owner, double formPulsePrice, int formCadence) {
		State state = STATES.get(player.getUUID());
		if (owner == null || state == null) return false;
		long now = player.level().getGameTime();
		int boundTicks = state.boundSince < 0L ? 0 : (int) Math.min(Integer.MAX_VALUE, now - state.boundSince);
		if (!BloodBindingHeaveRules.mayHeave(boundTicks, now < state.readyAt, state.heaved)) return false;
		ServerLevel level = player.serverLevel();
		List<LivingEntity> bodies = new ArrayList<>();
		for (int id : state.bound) {
			if (level.getEntity(id) instanceof LivingEntity body && heaveable(body)) bodies.add(body);
		}
		if (bodies.isEmpty()) return false;
		if (PulsePrice.pay(player, owner, BloodBindingHeaveRules.price(formPulsePrice),
				BloodBindingHeaveRules.priceCadence(formCadence), 1).isEmpty()) return false;
		Vec3 feet = player.position();
		float yaw = player.getYRot();
		float mastery = (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
		List<Flight> flights = new ArrayList<>();
		int landing = 0;
		for (LivingEntity body : bodies) {
			// The binding lets go whole: no constricted tail, so the heaved body is free to be hit.
			body.removeEffect(EffectInit.blood_binding);
			body.removeEffect(EffectInit.constricted);
			if (AnimusMassRules.movable(body)) {
				Vec3 point = feet.add(BloodBindingHeaveRules.landing(landing++, yaw));
				flights.add(new Flight(body.getId(), point, body.position()));
				ManipulationVisuals.attached(body, ManipulationVisuals.Form.BINDING_HEAVE, point, 1.0D,
						BloodBindingHeaveRules.REEL_TICKS + BloodBindingHeaveRules.SNAP_TICKS, player.getId());
			} else {
				arrive(player, owner, body, mastery);
				tug(player, body);
				ManipulationVisuals.attached(body, ManipulationVisuals.Form.BINDING_HEAVE, feet, 0.0D,
						BloodBindingHeaveRules.SNAP_TICKS, player.getId());
			}
		}
		state.heaved = true;
		state.heavedAt = now;
		state.readyAt = now + BloodBindingHeaveRules.COOLDOWN_TICKS;
		state.boundSince = -1L;
		state.bound.clear();
		if (!flights.isEmpty()) MovesetTicks.start(player, TICKER, new Reel(owner, flights, mastery));
		return true;
	}

	/** A body the heave takes: alive and held by a binding that ends (a surrogate's endless hold is left alone). */
	private static boolean heaveable(LivingEntity body) {
		if (!body.isAlive()) return false;
		MobEffectInstance binding = body.getEffect(EffectInit.blood_binding);
		return binding != null && !binding.isInfiniteDuration();
	}

	/** The arrival: one direct Animus hit (a level of Pressure), Crimson Mastery scaled, through the paying form. */
	private static void arrive(ServerPlayer player, BloodManipulation owner, LivingEntity body, float mastery) {
		ManipulationCombatHelper.hurt(owner, player, body, player.serverLevel(),
				(float) (BloodBindingHeaveRules.ARRIVAL_DAMAGE * mastery));
	}

	/** One impulse toward the caster on a body the mass may not move; a player's client is told, as knockback is. */
	private static void tug(ServerPlayer player, LivingEntity body) {
		Vec3 toward = new Vec3(player.getX() - body.getX(), 0.0D, player.getZ() - body.getZ());
		if (toward.lengthSqr() < 1.0E-6D) return;
		Vec3 impulse = toward.normalize().scale(BloodBindingHeaveRules.tug(HemoEntityPredicates.isBoss(body)));
		body.setDeltaMovement(body.getDeltaMovement().add(impulse));
		body.hasImpulse = true;
		body.hurtMarked = true;
	}

	/** One body in flight: where it lands, where it was last tick, and once it has arrived, when. */
	private static final class Flight {
		final int id;
		final Vec3 landing;
		Vec3 last;
		int ticks;
		int arrivedAt = -1;
		boolean done;

		Flight(int id, Vec3 landing, Vec3 from) {
			this.id = id;
			this.landing = landing;
			this.last = from;
		}
	}

	/** The reel: each body in flight is drawn to its point, arrives, and is held staggered a moment. */
	private static final class Reel implements MovesetTicks.Ticker {
		private final BloodManipulation owner;
		private final List<Flight> flights;
		private final float mastery;
		private int age;

		Reel(BloodManipulation owner, List<Flight> flights, float mastery) {
			this.owner = owner;
			this.flights = flights;
			this.mastery = mastery;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			age++;
			boolean any = false;
			for (Flight flight : flights) {
				if (flight.done) continue;
				Entity found = player.serverLevel().getEntity(flight.id);
				if (!(found instanceof LivingEntity body) || BloodBindingHeaveRules.lost(body.isAlive(),
						body.level() == player.level(), body.distanceTo(player))) {
					flight.done = true;
					continue;
				}
				if (flight.arrivedAt >= 0) {
					boolean boss = HemoEntityPredicates.isBoss(body);
					if (age - flight.arrivedAt >= AnimusMassRules.holdTicks(boss)) {
						flight.done = true;
						continue;
					}
					hold(body);
					any = true;
					continue;
				}
				flight.ticks++;
				Vec3 now = body.position();
				double moved = now.distanceTo(flight.last);
				flight.last = now;
				if (BloodBindingHeaveRules.arrived(now.distanceTo(flight.landing), moved, flight.ticks)) {
					arrive(player, owner, body, mastery);
					flight.arrivedAt = age;
					hold(body);
				} else {
					Vec3 step = BloodBindingHeaveRules.reel(now, flight.landing);
					body.fallDistance = 0.0F;
					if (body instanceof Mob mob) mob.getNavigation().stop();
					body.move(MoverType.SELF, step);
					body.setDeltaMovement(step);
					body.hasImpulse = true;
					body.hurtMarked = true;
				}
				any = true;
			}
			return any;
		}

		/** The stagger: no motion of its own and no path. */
		private static void hold(LivingEntity body) {
			if (body instanceof Mob mob) mob.getNavigation().stop();
			body.setDeltaMovement(0.0D, Math.min(0.0D, body.getDeltaMovement().y), 0.0D);
			body.fallDistance = 0.0F;
			body.hurtMarked = true;
		}
	}

	public static void clearSessionState() {
		STATES.clear();
	}

	/** The caster logs out: their state goes, and their reel ({@code MovesetTicks}) lets every body go where it is. */
	public static void logout(Player player) {
		STATES.remove(player.getUUID());
	}
}
