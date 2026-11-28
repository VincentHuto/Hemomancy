package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolDamageSource;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardTerms;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * Cautery's work (blood moveset, stage 3): the heat one raise banks, what the raised guard meets, the scald a hot guard
 * deals its strikers, and the vent the release throws. {@link CauteryGuardSculpting} raises and lowers it; the reduce
 * band of the damage stages calls {@link #block} for every blow on a player (registered in {@code ManipulationInit}).
 *
 * <p>A met blow loses {@link CauteryRules#BLOCK_SHARE} through the plain block's own arithmetic
 * ({@link GuardService#meet}, paid as one pulse of Cauterizing Rebuke) and banks the points taken off as heat, double in
 * the hot raise. Aimed fire (a blaze's shot, a fireball, another caster's breath) is drunk whole at its own price
 * instead; the caster's own burns and standing fire are never met. At {@link CauteryRules#SCALD_HEAT} a melee striker
 * is queued for a scald, dealt the next tick outside the damage stage. Letting go throws the bank as one slug of molten
 * blood that splashes into a flat fan where it stops; a guard that drops (an unpaid pulse or blow) loses its heat.
 *
 * <p>The raises, the last lowers, the scald queue and its gaps are session maps, cleared through
 * {@code TransientServerStateEvents}. The scald and the slug run as {@link MovesetTicks} tickers, so a death, a respawn,
 * a change of dimension or a logout ends them.
 */
public final class CauteryGuard {
	private static final String SCALD_TICKER = "flammeus.cautery_scald";
	private static final String VENT_TICKER = "flammeus.cautery_vent";
	/** The ailments the vent burns out at high heat, in the order the cast on R burns them. */
	private static final List<Holder<MobEffect>> AILMENTS = List.of(MobEffects.POISON, MobEffects.WITHER, EffectInit.necrosis,
			EffectInit.blood_loss);

	private static final Map<UUID, Raise> RAISES = new HashMap<>();
	/** The game tick each player last lowered the guard, for the hot raise's lockout. */
	private static final Map<UUID, Long> LAST_LOWER = new HashMap<>();
	/** Per caster: each striker's id to the tick it was last scalded. */
	private static final Map<UUID, Map<Integer, Long>> SCALDED = new HashMap<>();
	/** Per caster: the strikers waiting for their scald. */
	private static final Map<UUID, List<Scald>> SCALDS = new HashMap<>();

	private CauteryGuard() {
	}

	/** One raise: when it went up, how long before it the last was lowered (-1 for never), and its heat. */
	private static final class Raise {
		final long raisedAt;
		final long fromLastLower;
		/** When the upkeep was last paid; the raise's own pulse paid the first. */
		long lastUpkeep;
		double heat;
		/** Set while a blow is being met: a guard that drops now loses its heat instead of venting it. */
		boolean inStage;

		Raise(long raisedAt, long fromLastLower) {
			this.raisedAt = raisedAt;
			this.fromLastLower = fromLastLower;
			this.lastUpkeep = raisedAt;
		}
	}

	private record Scald(int striker, long at) {
	}

	// ── Raise and lower ──

	/** The guard went up, its first upkeep paid. Heat starts at nothing. */
	static void raise(ServerPlayer player) {
		long now = player.level().getGameTime();
		Long last = LAST_LOWER.get(player.getUUID());
		Raise raise = new Raise(now, last == null ? -1L : now - last);
		RAISES.put(player.getUUID(), raise);
		guardCue(player, raise);
	}

	/**
	 * Whether the upkeep falls due on this tick: at the raise (no raise yet: the pulse that raises it) and on every
	 * {@link CauteryRules#UPKEEP_CADENCE}-th tick after it.
	 */
	static boolean upkeepDue(ServerPlayer player) {
		Raise raise = RAISES.get(player.getUUID());
		return raise == null || CauteryRules.upkeepDue(player.level().getGameTime() - raise.lastUpkeep);
	}

	/** A pulse was paid: when it was the upkeep, the clock restarts and the guard's cue is kept alive. */
	static void upkept(ServerPlayer player) {
		Raise raise = RAISES.get(player.getUUID());
		long now = player.level().getGameTime();
		if (raise == null || !CauteryRules.upkeepDue(now - raise.lastUpkeep)) return;
		raise.lastUpkeep = now;
		guardCue(player, raise);
	}

	/**
	 * The guard came down. Let go ({@code released}) with heat to spend, the bank is vented; dropped (an unpaid pulse or
	 * blow, a changed answer, the session lapsing), the heat is lost.
	 */
	static void lower(ServerPlayer player, boolean released) {
		Raise raise = RAISES.remove(player.getUUID());
		if (raise == null) return;
		LAST_LOWER.put(player.getUUID(), player.level().getGameTime());
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.CAUTERY_GUARD, 0.0D, 0, 0);
		if (!released || raise.inStage) {
			if (raise.heat > 0.0D) lost(player);
			return;
		}
		if (CauteryRules.vents(raise.heat)) vent(player, raise.heat);
	}

	/** An upkeep pulse could not be paid: the heat is lost and the guard drops as the plain one does when it runs dry. */
	static void refused(ServerPlayer player) {
		Raise raise = RAISES.get(player.getUUID());
		if (raise != null) raise.inStage = true;
		GuardService.dropHold(player);
		// The use may already have stopped (a held channel ends before it is told): whatever is left goes now.
		lower(player, false);
	}

	// ── The block ──

	/**
	 * Cautery's entry in the reduce band: while the guard is raised, aimed fire from inside the arc is drunk whole and
	 * banked; any other direct blow or projectile from inside the arc is met through the plain block's arithmetic at
	 * Cautery's terms and banked, and a hot guard queues its melee striker for a scald. A blow that cannot be paid lands
	 * whole and drops the guard, losing the heat.
	 */
	public static void block(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F) return;
		Raise raise = RAISES.get(player.getUUID());
		if (raise == null || !player.isUsingItem()) return;
		BloodManipulation owner = ManipulationInit.cauterizing_rebuke.get();
		long now = player.level().getGameTime();
		boolean hot = CauteryRules.hotRaise(now - raise.raisedAt, raise.fromLastLower);
		DamageSource source = event.getSource();
		if (drinkable(player, source)) {
			drink(event, player, raise, owner, hot);
			return;
		}
		raise.inStage = true;
		GuardService.Met met;
		try {
			met = GuardService.meet(event, player, GuardTerms.plain().share(CauteryRules.BLOCK_SHARE)
					.price(CauteryRules.ML_PER_POINT).arc(CauteryRules.ARC_DEGREES).paidBy(owner));
		} finally {
			raise.inStage = false;
		}
		if (met.result() == GuardService.Met.Result.UNPAID) {
			// The blow landed whole and the hold was dropped: the heat goes with it.
			lower(player, false);
			return;
		}
		if (!met.met() || RAISES.get(player.getUUID()) != raise) return;
		raise.heat = CauteryRules.bank(raise.heat, met.taken(), hot);
		Entity direct = source.getDirectEntity();
		if (!met.projectile() && direct instanceof LivingEntity striker && direct == source.getEntity()) {
			scald(player, raise, striker, now);
		}
		guardCue(player, raise);
	}

	/** Aimed fire Cautery drinks: tagged fire, carried by something that struck or flew, from inside the arc. */
	private static boolean drinkable(ServerPlayer player, DamageSource source) {
		Entity direct = source.getDirectEntity();
		if (direct == null || direct == player) return false;
		if (source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| source.is(DamageTypeTags.IS_EXPLOSION)) return false;
		// A school's area or lingering hit is never met, as for the plain block.
		if (source instanceof SchoolDamageSource school && school.context().kind() != SchoolHitContext.Kind.DIRECT) return false;
		String type = source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse("");
		boolean inArc = GuardRules.inArc(Vec3.directionFromRotation(0.0F, player.getYRot()), toward(player, direct),
				CauteryRules.ARC_DEGREES);
		return CauteryRules.drinks(type, source.is(DamageTypeTags.IS_FIRE), true, inArc);
	}

	private static void drink(LivingDamageEvent.Pre event, ServerPlayer player, Raise raise, BloodManipulation owner,
			boolean hot) {
		float amount = event.getNewDamage();
		OptionalDouble work = PulsePrice.pay(player, owner, CauteryRules.drinkPrice(amount), CauteryRules.UPKEEP_CADENCE, 0);
		if (work.isEmpty()) {
			// It cannot be paid: the fire lands whole and the guard drops, losing its heat.
			raise.inStage = true;
			GuardService.dropHold(player);
			lower(player, false);
			return;
		}
		float taken = GuardRules.taken(amount, work.getAsDouble());
		event.setNewDamage(amount - taken);
		// A shot drunk whole sets nothing alight: the fire a blaze's shot lights as it strikes goes into the guard with it.
		if (taken >= amount && event.getSource().getDirectEntity() instanceof Projectile) player.clearFire();
		raise.heat = CauteryRules.bank(raise.heat, taken, hot);
		Vec3 from = player.getEyePosition().add(toward(player, event.getSource().getDirectEntity()).normalize()
				.scale(CauteryVisualRules.DRINK_REACH));
		ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.CAUTERY_DRINK, from, hand(player), 0.5D,
				CauteryRules.DRINK_CUE_TICKS, CauteryRules.cueCount(raise.heat));
		guardCue(player, raise);
	}

	/** From the player back toward where a blow came from: a projectile's along its flight, a striker's from its place. */
	private static Vec3 toward(ServerPlayer player, Entity direct) {
		if (direct instanceof Projectile shot) {
			Vec3 motion = shot.getDeltaMovement();
			if (motion.horizontalDistanceSqr() > 1.0E-4D) return motion.scale(-1.0D);
		}
		Vec3 to = direct.position().subtract(player.position());
		return to.lengthSqr() < 1.0E-8D ? player.getLookAngle() : to;
	}

	// ── The scald ──

	private static void scald(ServerPlayer player, Raise raise, LivingEntity striker, long now) {
		if (!CauteryRules.scalds(raise.heat) || striker.distanceTo(player) > CauteryRules.SCALD_REACH
				|| !ManipulationCombatHelper.canHarm(player, striker)) return;
		Map<Integer, Long> last = SCALDED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		// A gap that has run out reads as none, so it leaves the map rather than gather in it.
		last.values().removeIf(at -> CauteryRules.scaldReady(at, now));
		if (!CauteryRules.scaldReady(last.getOrDefault(striker.getId(), -1L), now)) return;
		last.put(striker.getId(), now);
		raise.heat = Math.max(0.0D, raise.heat - CauteryRules.SCALD_COST);
		SCALDS.computeIfAbsent(player.getUUID(), id -> new ArrayList<>())
				.add(new Scald(striker.getId(), now + CauteryRules.SCALD_DELAY_TICKS));
		if (!MovesetTicks.running(player, SCALD_TICKER)) MovesetTicks.start(player, SCALD_TICKER, new ScaldQueue());
	}

	/** Deals each queued scald on its tick: a direct Flammeus hit that lays Searing, outside the damage stage. */
	private static final class ScaldQueue implements MovesetTicks.Ticker {
		@Override
		public boolean tick(ServerPlayer player) {
			List<Scald> queue = SCALDS.get(player.getUUID());
			if (queue == null || queue.isEmpty()) return false;
			ServerLevel level = player.serverLevel();
			long now = level.getGameTime();
			BloodManipulation owner = ManipulationInit.cauterizing_rebuke.get();
			float damage = (float) (CauteryRules.SCALD_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player));
			// Taken off the queue before any lands, so a blow the scald provokes may queue the next one safely.
			List<Scald> due = new ArrayList<>();
			for (Iterator<Scald> it = queue.iterator(); it.hasNext(); ) {
				Scald scald = it.next();
				if (scald.at() > now) continue;
				it.remove();
				due.add(scald);
			}
			for (Scald scald : due) {
				if (!(level.getEntity(scald.striker()) instanceof LivingEntity body) || !body.isAlive()
						|| !ManipulationCombatHelper.canHarm(player, body)) continue;
				try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
					body.invulnerableTime = 0;
					ManipulationCombatHelper.hurt(owner, player, body, level, damage, CauteryRules.SCALD_SEARING_TICKS, 1);
				}
			}
			if (!queue.isEmpty()) return true;
			SCALDS.remove(player.getUUID());
			return false;
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			if (why != MovesetTicks.End.DONE) SCALDS.remove(player.getUUID());
		}
	}

	// ── The vent ──

	/**
	 * The release with heat to spend: paid as one pulse, the clot leaves the palm as one slug along the look that stops
	 * at the first body, the first solid face or its reach, and splashes there a tick or so later. At high heat it also
	 * burns one ailment out of the caster. Unpaid, the heat is lost.
	 */
	private static void vent(ServerPlayer player, double heat) {
		BloodManipulation owner = ManipulationInit.cauterizing_rebuke.get();
		OptionalDouble work = PulsePrice.pay(player, owner, CauteryRules.ventPrice(heat), CauteryRules.VENT_CADENCE, 1);
		if (work.isEmpty()) {
			lost(player);
			return;
		}
		if (CauteryRules.burnsOut(heat)) burnOut(player);
		ServerLevel level = player.serverLevel();
		Vec3 look = player.getLookAngle();
		Vec3 from = hand(player);
		double range = CauteryRules.SLUG_RANGE * SkillPointHelper.getSanguineReachMultiplier(player);
		Vec3 far = from.add(look.scale(range));
		BlockHitResult wall = level.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 end = wall.getType() == HitResult.Type.BLOCK ? wall.getLocation() : far;
		LivingEntity struck = ManipulationCombatHelper.swept(player, List.<Vec3[]>of(new Vec3[] {from, end}), CauteryRules.SLUG_RADIUS)
				.stream().min(Comparator.comparingDouble(body -> body.getBoundingBox().getCenter().distanceToSqr(from))).orElse(null);
		Vec3 stop = struck == null ? end : struck.getBoundingBox().getCenter();
		Vec3 flat = new Vec3(look.x, 0.0D, look.z);
		flat = flat.lengthSqr() < 1.0E-6D ? Vec3.directionFromRotation(0.0F, player.getYRot()) : flat.normalize();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.CAUTERY_VENT, from, stop, CauteryRules.SPLASH_DEPTH,
				CauteryRules.VENT_CUE_TICKS, CauteryRules.cueCount(heat));
		ManipulationCastSounds.play(level, player.blockPosition(), SoundSource.PLAYERS, owner.getName(), 1.0F);
		MovesetTicks.start(player, VENT_TICKER, new Slug(stop, struck == null ? -1 : struck.getId(), flat, heat,
				work.getAsDouble(), CauteryRules.slugTicks(from.distanceTo(stop))));
	}

	/** The slug in flight: it splashes when its flight is over. */
	private static final class Slug implements MovesetTicks.Ticker {
		private final Vec3 stop;
		private final int struck;
		private final Vec3 flat;
		private final double heat;
		private final double work;
		private int flight;

		Slug(Vec3 stop, int struck, Vec3 flat, double heat, double work, int flight) {
			this.stop = stop;
			this.struck = struck;
			this.flat = flat;
			this.heat = heat;
			this.work = work;
			this.flight = flight;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			if (--flight > 0) return true;
			splash(player, this);
			return false;
		}
	}

	/** The splash: a flat fan along the look from where the slug stopped; the body it struck is always in it. */
	private static void splash(ServerPlayer player, Slug slug) {
		ServerLevel level = player.serverLevel();
		BloodManipulation owner = ManipulationInit.cauterizing_rebuke.get();
		LivingEntity struck = slug.struck >= 0 && level.getEntity(slug.struck) instanceof LivingEntity body && body.isAlive()
				? body : null;
		Vec3 at = struck == null ? slug.stop : struck.getBoundingBox().getCenter();
		List<LivingEntity> fan = new ArrayList<>();
		for (LivingEntity body : ManipulationCombatHelper.cone(player, at, slug.flat, CauteryRules.SPLASH_DEPTH,
				CauteryRules.splashMinDot())) {
			if (body == struck || open(level, player, at, body)) fan.add(body);
		}
		if (struck != null && ManipulationCombatHelper.canHarm(player, struck) && !fan.contains(struck)) fan.add(struck);
		float damage = (float) (CauteryRules.ventDamage(slug.heat) * SkillPointHelper.getCrimsonMasteryMultiplier(player) * slug.work);
		int searing = (int) Math.round(CauteryRules.ventSearingTicks(slug.heat) * slug.work);
		double knockback = CauteryRules.ventKnockback(slug.heat) * slug.work;
		try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
			for (LivingEntity body : fan) {
				body.invulnerableTime = 0;
				ManipulationCombatHelper.hurt(owner, player, body, level, damage, searing, 1);
				body.push(slug.flat.x * knockback, 0.0D, slug.flat.z * knockback);
				body.hurtMarked = true;
			}
		}
	}

	/** Burns the first ailment found out of the caster, for a little health, never the last. */
	private static void burnOut(ServerPlayer player) {
		for (Holder<MobEffect> ailment : AILMENTS) {
			if (!player.removeEffect(ailment)) continue;
			player.setHealth(Math.max(1.0F, player.getHealth() - CauteryRules.BURN_OUT_HEALTH));
			return;
		}
	}

	// ── Helpers ──

	/** Whether nothing solid stands between the splash at {@code at} and {@code body}. */
	private static boolean open(ServerLevel level, Player player, Vec3 at, LivingEntity body) {
		if (body.getBoundingBox().inflate(0.05D).contains(at)) return true;
		return level.clip(new ClipContext(at, body.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}

	/** About where the guarding palm is: in front of and below the eye. */
	private static Vec3 hand(ServerPlayer player) {
		return player.getEyePosition().add(0.0D, -0.35D, 0.0D).add(player.getLookAngle().scale(0.5D));
	}

	/** The raised guard's cue on the caster: its count carries the heat. */
	private static void guardCue(ServerPlayer player, Raise raise) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.CAUTERY_GUARD, 1.0D, CauteryRules.GUARD_CUE_TICKS,
				CauteryRules.cueCount(raise.heat));
	}

	/** A dropped guard's heat goes up as smoke: a vent cue with nowhere to go and no heat. */
	private static void lost(ServerPlayer player) {
		Vec3 at = hand(player);
		ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.CAUTERY_VENT, at, at, 0.0D,
				CauteryRules.LOST_CUE_TICKS, CauteryRules.cueCount(0.0D));
	}

	// ── Queries ──

	/** The heat the raised guard holds now; nothing when it is not raised. For tests and the HUD. */
	public static double heat(Player player) {
		Raise raise = player == null ? null : RAISES.get(player.getUUID());
		return raise == null ? 0.0D : raise.heat;
	}

	/** Whether Cautery is raised for {@code player} now. */
	public static boolean raised(Player player) {
		return player != null && RAISES.containsKey(player.getUUID());
	}

	/** Test hook: sets the raised guard's heat. */
	public static void setHeat(Player player, double heat) {
		Raise raise = player == null ? null : RAISES.get(player.getUUID());
		if (raise != null) raise.heat = Math.max(0.0D, Math.min(CauteryRules.HEAT_CAP, heat));
	}

	// ── Session state ──

	public static void clearSessionState() {
		RAISES.clear();
		LAST_LOWER.clear();
		SCALDED.clear();
		SCALDS.clear();
	}

	public static void logout(Player player) {
		RAISES.remove(player.getUUID());
		LAST_LOWER.remove(player.getUUID());
		SCALDED.remove(player.getUUID());
		SCALDS.remove(player.getUUID());
	}
}
