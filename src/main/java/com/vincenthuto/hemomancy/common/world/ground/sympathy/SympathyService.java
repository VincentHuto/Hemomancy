package com.vincenthuto.hemomancy.common.world.ground.sympathy;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The waking engine (ground blood, stage 2). Twice a second ({@code SympathyEvents}) it visits one Harbinger's own pools
 * within {@link SympathyRules#RANGE}: the pool's Temper the spiller leans toward most reacts, at the spiller's step for
 * it read at that moment and lowered by the pool's age, by chance; the school's {@link WokenReaction} fires (a middle or
 * major one only with an enemy in reach) and what it spent leaves the pool as woken blood. A pool holding only the
 * opposite of the spiller's strongest Temper recoils from them instead, a look and nothing more. A pool a reaction turned
 * rolls no more: each visit it passes its spiller, if they stand in it, to its school's {@link TurnedHost}, and lays its
 * school's {@link TurnedTouch} on the enemies standing in it, once a gap.
 *
 * <p>Names no Temper and no manipulation: each school registers its reactions in {@link SympathyReactions}. Three session
 * maps, keyed by UUID and cleared through {@code TransientServerStateEvents} (a player's entries leave at logout): who
 * has traded damage with whom, when each spiller's pools last recoiled, and when their turned pools last touched.
 */
public final class SympathyService {
	private SympathyService() {
	}

	/** Past this many entries a session map drops the ones too old to matter. */
	private static final int PRUNE_AT = 64;
	/** How far off its surface a pool's {@link #mouth} lies, in blocks. */
	private static final double MOUTH_OUT = 0.1D;

	/** For each body, the bodies it hurt or was hurt by, and when. Only fights with a player in them are kept. */
	private static final FightMemory FOUGHT = new FightMemory(SympathyRules.FIGHT_TICKS);
	/** For each spiller, when each of their pools last recoiled from them. */
	private static final Map<UUID, Map<Long, Long>> RECOILED = new HashMap<>();
	/** For each spiller, when each of their turned pools last touched the bodies standing in it. */
	private static final Map<UUID, Map<Long, Long>> TOUCHED = new HashMap<>();

	// ── The visit ──

	/**
	 * One pass over {@code spiller}'s pools in their level, rolling on {@code random}: a turn that has ended is taken whole
	 * as woken blood, a turned pool rolls no more, a pool beyond {@link SympathyRules#RANGE} waits. Nothing while the
	 * spiller is dead, spectating or their blood is not active.
	 */
	public static void visit(ServerPlayer spiller, RandomSource random) {
		if (!BloodSpills.harbinger(spiller)) return;
		ServerLevel level = spiller.serverLevel();
		List<BloodPool> pools = BloodPools.of(level, spiller.getUUID());
		forgetGone(spiller, pools);
		if (pools.isEmpty()) return;
		long now = level.getGameTime();
		Vec3 at = spiller.position();
		EnumBloodTemper strongest = Sympathy.strongest(spiller);
		EnumBloodTemper opposite = strongest == null ? null : strongest.opposite();
		for (BloodPool pool : pools) {
			if (BloodPools.turnEnded(pool, now)) {
				BloodPools.take(level, pool, pool.amount(), BloodPools.Removal.WOKEN);
				forgetTouches(spiller, pool);
				continue;
			}
			if (BloodPools.turned(pool, now)) {
				Optional<BloodPool> hosting = host(level, spiller, pool, now);
				if (hosting.isPresent()) touch(level, spiller, hosting.get(), now);
				else forgetTouches(spiller, pool);
				continue;
			}
			if (pool.anchor().distanceToSqr(at) > SympathyRules.RANGE * SympathyRules.RANGE) continue;
			Optional<EnumBloodTemper> temper = SympathyRules.reacting(pool.temperList(), each -> Sympathy.lean(spiller, each));
			if (temper.isEmpty()) continue;
			BloodPoolRules.Age age = pool.age(now);
			SympathyRules.Step step = SympathyRules.lowered(Sympathy.step(spiller, temper.get()), age);
			if (step == SympathyRules.Step.NONE) {
				recoil(level, spiller, pool, opposite, age, now);
				continue;
			}
			Optional<WokenReaction> reaction = SympathyReactions.of(temper.get(), step);
			if (reaction.isEmpty() || random.nextFloat() >= SympathyRules.chance(step)) continue;
			List<LivingEntity> enemies = enemies(spiller, pool.anchor(), SympathyRules.REACH, SympathyRules.MAX_TARGETS);
			// A middle or major pool with no enemy in reach waits; it never falls back to a lower step.
			if (reaction.get().needsEnemy() && enemies.isEmpty()) continue;
			float spent = reaction.get().wake(new WokenReaction.Waking(level, spiller, pool, enemies, random));
			if (spent > 0.0F) BloodPools.take(level, pool, spent, BloodPools.Removal.WOKEN);
			boolean turnedNow = BloodPools.current(level, pool).map(found -> found.turned() != 0).orElse(false);
			if (spent > 0.0F || turnedNow) SympathyFirsts.woke(spiller, temper.get());
		}
	}

	/**
	 * A pool holding only the opposite of {@code spiller}'s strongest Temper draws back from them as they come within
	 * {@link SympathyRules#RECOIL_REACH}, at most once a {@link SympathyRules#RECOIL_GAP_TICKS}. Wet and tacky blood only.
	 */
	private static void recoil(ServerLevel level, ServerPlayer spiller, BloodPool pool, @Nullable EnumBloodTemper opposite,
			BloodPoolRules.Age age, long now) {
		if (age != BloodPoolRules.Age.WET && age != BloodPoolRules.Age.TACKY) return;
		if (!SympathyRules.recoils(pool.temperList(), opposite)) return;
		if (pool.anchor().distanceToSqr(spiller.position()) > SympathyRules.RECOIL_REACH * SympathyRules.RECOIL_REACH) return;
		Map<Long, Long> recoiled = RECOILED.computeIfAbsent(spiller.getUUID(), key -> new HashMap<>());
		Long last = recoiled.get(pool.id());
		if (last != null && now - last < SympathyRules.RECOIL_GAP_TICKS) return;
		recoiled.put(pool.id(), now);
		if (recoiled.size() > PRUNE_AT) recoiled.values().removeIf(old -> now - old >= SympathyRules.RECOIL_GAP_TICKS);
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.BLOOD_RECOIL, anchor, spiller.position(),
				BloodPoolRules.drawnRadius(pool.amount(), age), SympathyRules.RECOIL_LOOK_TICKS, pool.facing().get3DDataValue());
		level.playSound(null, anchor.x, anchor.y, anchor.z, SoundInit.GROUND_BLOOD_RECOIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	// ── A turned pool's host and touch ──

	/**
	 * A turned pool passes its own spiller to its school's {@link TurnedHost} while their body stands in it (within its
	 * drawn disc and {@link SympathyRules#TOUCH_OUT} out from its surface). Returns the pool as it lies after, empty once
	 * the host took the last of it.
	 */
	private static Optional<BloodPool> host(ServerLevel level, ServerPlayer spiller, BloodPool pool, long now) {
		Optional<TurnedHost> host = SympathyReactions.host(pool.turnedAs());
		if (host.isEmpty()) return Optional.of(pool);
		double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(now));
		if (!standsIn(level, spiller, pool, spiller, radius)) return Optional.of(pool);
		host.get().stands(level, spiller, pool);
		return BloodPools.current(level, pool);
	}

	/**
	 * A turned pool lays its school's touch ({@link SympathyReactions#touch}) on the enemies standing in it, at most once
	 * a gap: each body whose box is within its drawn disc and {@link SympathyRules#TOUCH_OUT} out from its surface
	 * (nearest first, at most {@link SympathyRules#MAX_TARGETS}) is passed to the touch, and the pool spends
	 * {@link SympathyRules#TURNED_TOUCH_ML} as woken blood for each. A pool that runs dry is gone, and its turn with it.
	 * The gap is kept on the level clock and read at each visit, so it counts in steps of {@link SympathyRules#ROLL_TICKS}.
	 */
	private static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, long now) {
		EnumBloodTemper as = pool.turnedAs();
		Optional<SympathyReactions.Touching> touching = as == null ? Optional.empty() : SympathyReactions.touch(as);
		if (touching.isEmpty()) return;
		Map<Long, Long> touched = TOUCHED.computeIfAbsent(spiller.getUUID(), key -> new HashMap<>());
		Long last = touched.get(pool.id());
		if (last != null && now - last < touching.get().gapTicks()) return;
		touched.put(pool.id(), now);
		if (touched.size() > PRUNE_AT) touched.values().removeIf(old -> now - old > SympathyRules.TURNED_TICKS);
		double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(now));
		List<LivingEntity> standing = enemies(spiller, pool.anchor(), radius + SympathyRules.TOUCH_OUT + 1.0D, Integer.MAX_VALUE).stream()
				.filter(body -> standsIn(level, spiller, pool, body, radius))
				.limit(SympathyRules.MAX_TARGETS)
				.toList();
		BloodPool current = pool;
		for (LivingEntity body : standing) {
			touching.get().touch().touch(level, spiller, current, body);
			BloodPools.take(level, current, SympathyRules.TURNED_TOUCH_ML, BloodPools.Removal.WOKEN);
			Optional<BloodPool> left = BloodPools.current(level, current);
			if (left.isEmpty()) {
				forgetTouches(spiller, pool);
				return;
			}
			current = left.get();
		}
	}

	/**
	 * Forgets the touch gaps of {@code spiller}'s pools that no longer lie, taken by something other than the visit (the
	 * sweep takes an ended turn while its spiller is away, a cut takes the pools on its face), so none is left behind.
	 */
	private static void forgetGone(ServerPlayer spiller, List<BloodPool> pools) {
		Map<Long, Long> touched = TOUCHED.get(spiller.getUUID());
		if (touched == null) return;
		Set<Long> lying = new HashSet<>();
		for (BloodPool pool : pools) lying.add(pool.id());
		touched.keySet().retainAll(lying);
		if (touched.isEmpty()) TOUCHED.remove(spiller.getUUID());
	}

	private static void forgetTouches(ServerPlayer spiller, BloodPool pool) {
		Map<Long, Long> touched = TOUCHED.get(spiller.getUUID());
		if (touched == null) return;
		touched.remove(pool.id());
		if (touched.isEmpty()) TOUCHED.remove(spiller.getUUID());
	}

	// ── Who is in the fight ──

	/**
	 * The enemies of {@code spiller} within {@code reach} of {@code at}, nearest first, at most {@code most}: bodies the
	 * spiller may harm that are also in the fight, a hostile monster, anything that targets the spiller, or anything the
	 * spiller has traded damage with in the last {@link SympathyRules#FIGHT_TICKS}. Livestock and bystanders never are.
	 */
	public static List<LivingEntity> enemies(ServerPlayer spiller, Vec3 at, double reach, int most) {
		return spiller.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach),
						body -> body.getBoundingBox().distanceToSqr(at) <= reach * reach && enemy(spiller, body)).stream()
				.sorted(Comparator.comparingDouble(body -> body.getBoundingBox().distanceToSqr(at)))
				.limit(Math.max(0, most))
				.toList();
	}

	/**
	 * Whether {@code body} is an enemy of {@code spiller} as {@link #enemies} reads one, wherever it stands: what a woken
	 * reaction asks of a body it did not find through {@link #enemies}, such as the shooter of a shot (stage 3).
	 */
	public static boolean enemy(ServerPlayer spiller, LivingEntity body) {
		if (!ManipulationCombatHelper.canHarm(spiller, body)) return false;
		return body instanceof Enemy || body instanceof Mob mob && mob.getTarget() == spiller || inFight(spiller, body);
	}

	/** Whether {@code spiller} and {@code body} have hurt one another, either way, in the last {@link SympathyRules#FIGHT_TICKS}. */
	public static boolean inFight(ServerPlayer spiller, LivingEntity body) {
		return FOUGHT.inFight(spiller.getUUID(), body.getUUID(), spiller.level().getGameTime());
	}

	/** {@code a} and {@code b} traded damage: each is in the other's fight. Kept only when one of them is a player. */
	public static void traded(LivingEntity a, LivingEntity b) {
		if (a == b || a.level().isClientSide() || !(a instanceof Player || b instanceof Player)) return;
		long now = a.level().getGameTime();
		FOUGHT.remember(a.getUUID(), b.getUUID(), now);
		FOUGHT.remember(b.getUUID(), a.getUUID(), now);
	}

	/**
	 * Whether {@code body} stands in {@code pool}: its box within the drawn disc and {@link SympathyRules#TOUCH_OUT} out
	 * from the surface ({@link SympathyRules#touches}), and a clear line from the pool's {@link #mouth} to it, so a turned
	 * pool or a slick never reaches a body on the far side of a wall its disc runs under.
	 */
	public static boolean standsIn(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity body, double drawnRadius) {
		return SympathyRules.touches(pool, body.getBoundingBox(), drawnRadius) && clearLine(level, spiller, mouth(pool), body);
	}

	/** Where a pool's woken blood leaves it: just off its surface, along its facing. */
	public static Vec3 mouth(BloodPool pool) {
		return pool.anchor().add(Vec3.atLowerCornerOf(pool.facing().getNormal()).scale(MOUTH_OUT));
	}

	/**
	 * Whether nothing solid stands between a pool's {@code mouth} and {@code body}'s centre or eyes: what every woken
	 * strike asks before it reaches a body (stage 3; Flammeus keeps its own copy of the same rule).
	 */
	public static boolean clearLine(ServerLevel level, ServerPlayer spiller, Vec3 mouth, LivingEntity body) {
		if (body.getBoundingBox().inflate(0.05D).contains(mouth)) return true;
		for (Vec3 to : new Vec3[] {body.getBoundingBox().getCenter(), body.getEyePosition()}) {
			if (level.clip(new ClipContext(mouth, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spiller)).getType()
					== HitResult.Type.MISS) return true;
		}
		return false;
	}

	/**
	 * Whether something solid stands on the step from {@code from} to {@code to}: what a travelling woken effect (an orb,
	 * a heart) asks of each step it takes, so it stops at a wall instead of passing through.
	 */
	public static boolean blocked(ServerLevel level, ServerPlayer spiller, Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spiller)).getType()
				!= HitResult.Type.MISS;
	}

	/**
	 * Whether a travelling woken effect at {@code at} still seeks {@code body}: it is still an enemy of the spiller
	 * ({@link #enemy}) and within {@link SympathyRules#LEASH} of the effect. Asked each tick of its travel.
	 */
	public static boolean stillSeeks(ServerPlayer spiller, Vec3 at, LivingEntity body) {
		return body.getBoundingBox().distanceToSqr(at) <= SympathyRules.LEASH * SympathyRules.LEASH && enemy(spiller, body);
	}

	/** The damage woken blood deals: {@code hemomancy:woken_blood}, naming the spiller, never a school hit. */
	public static DamageSource damage(ServerPlayer spiller) {
		return HemoDamageTypes.wokenBlood(spiller.level(), spiller);
	}

	// ── Session state ──

	public static void clearSessionState() {
		FOUGHT.clear();
		RECOILED.clear();
		TOUCHED.clear();
	}

	public static void logout(Player player) {
		UUID id = player.getUUID();
		FOUGHT.forget(id);
		RECOILED.remove(id);
		TOUCHED.remove(id);
	}

	/** Test hook: whether any session map still holds {@code id}. */
	public static boolean remembers(UUID id) {
		return FOUGHT.remembers(id) || RECOILED.containsKey(id) || TOUCHED.containsKey(id);
	}
}
