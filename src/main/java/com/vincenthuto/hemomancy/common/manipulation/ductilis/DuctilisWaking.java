package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Ductilis blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool goes live for {@link DuctilisWakingRules#LIVE_TICKS}. While it lies live,
 * {@link #touch} lays a level of Disrupted on each enemy standing in it ({@link SchoolHitHelper#charge}), and the pool
 * counts as a conductor for Ductilis's own moves ({@code ConductionManager} asks {@link BloodPools#turnedCovers});</li>
 * <li>middle, {@link #ARC}: an arc leaves the pool for the nearest enemy and jumps on to one more within
 * {@link DuctilisWakingRules#JUMP_REACH} of it, a wound and a level of Disrupted each; a body already carrying Lodestone
 * or charge passes it one jump further;</li>
 * <li>major, {@link #IMPULSE}: the pool is spent whole on an impulse that jumps enemy to enemy
 * ({@link DuctilisWakingSession}), breaking each one's attack.</li>
 * </ul>
 * Not a cast, and no conduction network is started (a network's pulses are school damage and take the spiller's own
 * network slots): damage is woken blood's own ({@link SympathyService#damage}), and the bolts are looks from
 * {@link DuctilisLightningEffects}. Every strike needs a clear line from the pool or the body the arc left.
 */
public final class DuctilisWaking {
	private DuctilisWaking() {
	}

	public static final WokenReaction TURN = reaction(false, DuctilisWaking::turn);
	public static final WokenReaction ARC = reaction(true, DuctilisWaking::arc);
	public static final WokenReaction IMPULSE = reaction(true, DuctilisWaking::impulse);

	private static WokenReaction reaction(boolean needsEnemy, ToDoubleFunction<WokenReaction.Waking> wake) {
		return new WokenReaction() {
			@Override
			public boolean needsEnemy() {
				return needsEnemy;
			}

			@Override
			public float wake(Waking waking) {
				return (float) wake.applyAsDouble(waking);
			}
		};
	}

	// ── Slight: the live pool ──

	/** The pool goes live: it is turned for {@link DuctilisWakingRules#LIVE_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.DUCTILIS, DuctilisWakingRules.LIVE_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_CURRENT, anchor, anchor.add(normal(pool)), radius(level, pool),
				DuctilisWakingRules.TURN_LOOK_TICKS, DuctilisWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_DUCTILIS_TURN.get(), 0.9F);
		return 0.0D;
	}

	/** The live pool shocks {@code enemy}, standing in it: a level of Disrupted. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		SchoolHitHelper.charge(spiller, enemy, DuctilisWakingRules.SHOCK_LEVELS);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_CURRENT, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, DuctilisWakingRules.TOUCH_LOOK_TICKS, DuctilisWakingRules.TOUCH_CUE);
		DuctilisLightningEffects.conductorDischarge(spiller, onSurface(pool, feet), enemy);
	}

	// ── Middle: the arc ──

	/**
	 * An arc leaves the pool for the nearest enemy it can reach and jumps on body to body
	 * ({@link DuctilisWakingRules#jumpsOn}). Spends {@link SympathyRules#MIDDLE_ML}, or what is left; nothing when no
	 * enemy can be reached.
	 */
	private static double arc(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		LivingEntity body = null;
		for (LivingEntity each : waking.enemies()) {
			if (each.isAlive() && SympathyService.clearLine(level, spiller, mouth, each)) {
				body = each;
				break;
			}
		}
		if (body == null) return 0.0D;
		List<LivingEntity> struck = new ArrayList<>(DuctilisWakingRules.MOST_ARCED);
		int conductors = 0;
		LivingEntity last = null;
		Vec3 from = mouth;
		int seed = waking.random().nextInt(1000);
		while (body != null) {
			// What the body carried before the arc reached it decides whether it passes the arc on.
			if (conducts(body)) conductors++;
			Vec3 middle = middle(body);
			arcLook(level, spiller, pool, last, body, from, middle, struck.size(), seed);
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(spiller), DuctilisWakingRules.ARC_DAMAGE);
			if (body.isAlive()) SchoolHitHelper.charge(spiller, body, DuctilisWakingRules.ARC_LEVELS);
			struck.add(body);
			if (!DuctilisWakingRules.jumpsOn(struck.size(), conductors)) break;
			last = body;
			from = middle;
			body = nextBody(spiller, level, middle, struck);
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_DUCTILIS_STRIKE.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	/** One leg of the arc: the bolt (from the pool, or body to body) and the nerve drawn under it, a leg shown at a time. */
	private static void arcLook(ServerLevel level, ServerPlayer spiller, BloodPool pool, @Nullable LivingEntity last, LivingEntity body,
			Vec3 from, Vec3 to, int leg, int seed) {
		int delay = leg * DuctilisWakingRules.LEG_DELAY;
		double radius = last == null ? radius(level, pool) : body.getBbWidth() * 0.5D;
		int count = DuctilisWakingRules.legCue(leg, seed + leg * 37);
		DuctilisLightningEffects.later(level, delay, () -> ManipulationVisuals.burst(level, ManipulationVisuals.Form.NERVE_ARC, from, to,
				radius, DuctilisWakingRules.ARC_LOOK_TICKS, count));
		if (last == null) DuctilisLightningEffects.conductorDischarge(spiller, from, body);
		else DuctilisLightningEffects.conductiveArc(last, body, leg, delay);
	}

	// ── Major: the impulse ──

	/**
	 * An impulse leaves the pool, spent whole, for the nearest enemy it can reach, and jumps on from there
	 * ({@link DuctilisWakingSession}).
	 */
	private static double impulse(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 mouth = mouth(pool);
		LivingEntity first = null;
		for (LivingEntity each : waking.enemies()) {
			if (each.isAlive() && SympathyService.clearLine(level, spiller, mouth, each)) {
				first = each;
				break;
			}
		}
		if (first == null) return 0.0D;
		DuctilisWakingSession.send(spiller, level, mouth, first, ml, DuctilisWakingRules.hops(ml));
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_DUCTILIS_STRIKE.get(), 1.1F);
		return ml;
	}

	// ── Helpers ──

	/**
	 * The nearest enemy of {@code spiller} within {@link DuctilisWakingRules#JUMP_REACH} of {@code from} that has not been
	 * struck and that a clear line reaches; null when none.
	 */
	@Nullable
	static LivingEntity nextBody(ServerPlayer spiller, ServerLevel level, Vec3 from, List<LivingEntity> struck) {
		for (LivingEntity each : SympathyService.enemies(spiller, from, DuctilisWakingRules.JUMP_REACH,
				DuctilisWakingRules.MOST_ARCED + struck.size())) {
			if (struck.contains(each) || !each.isAlive()) continue;
			if (SympathyService.clearLine(level, spiller, from, each)) return each;
		}
		return null;
	}

	/** Whether {@code body} already carries what passes current on: Lodestone or charge. */
	static boolean conducts(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.LODESTONE) || SchoolStates.charged(body);
	}

	static Vec3 middle(LivingEntity body) {
		return body.getBoundingBox().getCenter();
	}

	/** The way {@code pool}'s surface faces, as a unit vector. */
	private static Vec3 normal(BloodPool pool) {
		return Vec3.atLowerCornerOf(pool.facing().getNormal());
	}

	/** {@code point} brought onto {@code pool}'s surface along its facing, a hair out from it. */
	private static Vec3 onSurface(BloodPool pool, Vec3 point) {
		Vec3 normal = normal(pool);
		return point.subtract(normal.scale(point.subtract(pool.anchor()).dot(normal) - 0.05D));
	}

	private static Vec3 mouth(BloodPool pool) {
		return pool.anchor().add(normal(pool).scale(0.1D));
	}

	private static double radius(ServerLevel level, BloodPool pool) {
		return BloodPoolRules.drawnRadius(pool.amount(), pool.age(level.getGameTime()));
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, 0.9F + level.random.nextFloat() * 0.2F);
	}
}
