package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * What woken Congeatio blood leaves running after its call (ground blood, stage 3): glazed pools carrying the enemies on
 * them, and frost fronts running out of a pool. Session state on the server, no entity and no block, ticked from the
 * server tick:
 * <ul>
 * <li>a slick, while its pool lies turned as Congeatio, finds the enemies standing on it each tick (within its drawn disc,
 * on their feet) and carries each one the way it was already going ({@link CongeatioWakingRules#slide}, through
 * {@link WokenForce#glide}): it cannot stop or turn sharply until it leaves the pool. A body woken blood may not move (a
 * boss, a player, anything too heavy) keeps its footing;</li>
 * <li>a front runs out from its pool's mouth to {@link CongeatioWakingRules#FRONT_REACH} over
 * {@link CongeatioWakingRules#FRONT_TICKS}; each of its bodies it reaches (with a clear line) takes
 * {@link CongeatioWakingRules#frontDamage} as woken blood and a level of Rime, and one that comes to three levels
 * ({@link RimeSet}) is set solid for {@link CongeatioWakingRules#SET_TICKS}: paralysed, never a boss.</li>
 * </ul>
 * Each spiller keeps at most {@link CongeatioWakingRules#MOST_SLICKS} slicks and {@link CongeatioWakingRules#MOST_FRONTS}
 * fronts; past that the oldest is let go. Everything ends with its spiller; a body that dies or leaves is passed over.
 * Cleared through {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class CongeatioWakingSession {
	private CongeatioWakingSession() {
	}

	/** A glazed pool: whose, which pool, and where each body on it stood last tick. */
	private static final class Slick {
		final ServerPlayer owner;
		final ServerLevel level;
		final BloodPool pool;
		final Map<LivingEntity, Vec3> last = new HashMap<>();

		Slick(ServerPlayer owner, ServerLevel level, BloodPool pool) {
			this.owner = owner;
			this.level = level;
			this.pool = pool;
		}
	}

	/** A frost front: whose, from where, how much blood it carries, when it left, and the bodies it runs for. */
	private static final class Front {
		final ServerPlayer owner;
		final ServerLevel level;
		final Vec3 mouth;
		final float ml;
		final long born;
		final List<LivingEntity> bodies;
		final Set<LivingEntity> passed = new HashSet<>();

		Front(ServerPlayer owner, ServerLevel level, Vec3 mouth, float ml, long born, List<LivingEntity> bodies) {
			this.owner = owner;
			this.level = level;
			this.mouth = mouth;
			this.ml = ml;
			this.born = born;
			this.bodies = bodies;
		}
	}

	private static final List<Slick> SLICKS = new ArrayList<>();
	private static final List<Front> FRONTS = new ArrayList<>();

	// ── Starting ──

	/** {@code pool}, turned as Congeatio, starts carrying the enemies on it. */
	public static void slick(ServerPlayer owner, ServerLevel level, BloodPool pool) {
		SLICKS.removeIf(slick -> slick.pool.id() == pool.id());
		if (count(SLICKS, owner, slick -> slick.owner) >= CongeatioWakingRules.MOST_SLICKS) dropOldest(SLICKS, owner, slick -> slick.owner);
		SLICKS.add(new Slick(owner, level, pool));
	}

	/** A frost front leaves {@code mouth}, carrying a pool of {@code ml}, for {@code bodies}. */
	public static void front(ServerPlayer owner, ServerLevel level, Vec3 mouth, float ml, List<LivingEntity> bodies) {
		if (count(FRONTS, owner, front -> front.owner) >= CongeatioWakingRules.MOST_FRONTS) dropOldest(FRONTS, owner, front -> front.owner);
		FRONTS.add(new Front(owner, level, mouth, ml, level.getGameTime(), List.copyOf(bodies)));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (SLICKS.isEmpty() && FRONTS.isEmpty()) return;
		SLICKS.removeIf(slick -> !carry(slick));
		// A front's blow may kill, and nothing here reads the list from a death; it is still walked over a copy.
		for (Front front : List.copyOf(FRONTS)) {
			if (!run(front)) FRONTS.remove(front);
		}
	}

	/** One tick of a slick; false once its pool is gone, no longer glazed, or its spiller is. */
	private static boolean carry(Slick slick) {
		if (gone(slick.owner, slick.level)) return false;
		Optional<BloodPool> current = BloodPools.current(slick.level, slick.pool);
		long now = slick.level.getGameTime();
		if (current.isEmpty() || !BloodPools.turned(current.get(), now) || current.get().turnedAs() != EnumBloodTemper.CONGEATIO) return false;
		BloodPool pool = current.get();
		double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(now));
		Set<LivingEntity> standing = new HashSet<>();
		for (LivingEntity body : SympathyService.enemies(slick.owner, pool.anchor(), radius + SympathyRules.TOUCH_OUT + 1.0D,
				SympathyRules.MAX_TARGETS * 2)) {
			if (!body.onGround() || !WokenForce.movable(body) || !SympathyService.standsIn(slick.level, slick.owner, pool, body, radius)) continue;
			standing.add(body);
			Vec3 at = body.position();
			Vec3 before = slick.last.put(body, at);
			if (before == null) continue;
			Vec3 way = CongeatioWakingRules.slide(at.subtract(before), body.getDeltaMovement());
			if (way != null) WokenForce.glide(body, way);
		}
		slick.last.keySet().retainAll(standing);
		return true;
	}

	/** One tick of a front; false once it has run its time or its spiller is gone. */
	private static boolean run(Front front) {
		if (gone(front.owner, front.level)) return false;
		long age = front.level.getGameTime() - front.born;
		double reach = CongeatioWakingRules.front(age);
		for (LivingEntity body : front.bodies) {
			if (front.passed.contains(body)) continue;
			if (body.isRemoved() || !body.isAlive() || body.level() != front.level) {
				front.passed.add(body);
				continue;
			}
			if (body.getBoundingBox().distanceToSqr(front.mouth) > reach * reach) continue;
			front.passed.add(body);
			if (SympathyService.enemy(front.owner, body) && SympathyService.clearLine(front.level, front.owner, front.mouth, body)) {
				strike(front, body);
			}
		}
		return age < CongeatioWakingRules.FRONT_TICKS && front.passed.size() < front.bodies.size();
	}

	/** The front passes {@code body}: the major's damage, a level of Rime, and, at three levels, set solid. */
	private static void strike(Front front, LivingEntity body) {
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(front.owner), CongeatioWakingRules.frontDamage(front.ml));
		Vec3 middle = body.getBoundingBox().getCenter();
		front.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_CONGEATIO_STRIKE.get(), SoundSource.PLAYERS, 0.9F,
				0.75F + front.level.random.nextFloat() * 0.2F);
		if (!body.isAlive()) return;
		SchoolStates.apply(front.owner, body, SchoolState.RIME, CongeatioWakingRules.FRONT_RIME_TICKS, CongeatioWakingRules.FRONT_RIME_LEVELS);
		if (!RimeSet.set(body) || HemoEntityPredicates.isBoss(body)) return;
		if (!Paralysis.apply(body, CongeatioWakingRules.SET_TICKS)) return;
		ManipulationVisuals.burst(front.level, ManipulationVisuals.Form.HOUR_PRESERVE, body.position(), body.position(), body.getBbHeight(),
				CongeatioWakingRules.SET_TICKS, 1);
		front.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_CONGEATIO_MAJOR.get(), SoundSource.PLAYERS, 0.8F,
				1.2F + front.level.random.nextFloat() * 0.2F);
	}

	// ── Helpers ──

	/** Whether a spiller's effect in {@code level} has to end: they are dead, gone or elsewhere. */
	private static boolean gone(ServerPlayer owner, ServerLevel level) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level;
	}

	private static <T> int count(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		int count = 0;
		for (T each : held) if (whose.apply(each).getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	private static <T> void dropOldest(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		for (Iterator<T> each = held.iterator(); each.hasNext(); ) {
			if (!whose.apply(each.next()).getUUID().equals(owner.getUUID())) continue;
			each.remove();
			return;
		}
	}

	// ── Reading and clearing ──

	/** How many of {@code owner}'s slicks are carrying. */
	public static int slicks(Player owner) {
		return count(SLICKS, owner, slick -> slick.owner);
	}

	/** How many of {@code owner}'s frost fronts are running. */
	public static int fronts(Player owner) {
		return count(FRONTS, owner, front -> front.owner);
	}

	/** Test hook: whether any of {@code owner}'s slicks or fronts is still held. */
	public static boolean remembers(UUID owner) {
		return SLICKS.stream().anyMatch(slick -> slick.owner.getUUID().equals(owner))
				|| FRONTS.stream().anyMatch(front -> front.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		SLICKS.clear();
		FRONTS.clear();
	}

	/** A spiller who leaves takes their slicks and their fronts with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		SLICKS.removeIf(slick -> slick.owner.getUUID().equals(id));
		FRONTS.removeIf(front -> front.owner.getUUID().equals(id));
	}
}
