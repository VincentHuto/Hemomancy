package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Congeatio blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool glazes where it lies for {@link CongeatioWakingRules#GLAZE_TICKS}. A floor pool is a
 * slick ({@link CongeatioWakingSession}): an enemy on it keeps its way and cannot stop or turn sharply while it stays on
 * it. A glazed wall or ceiling only shines; nothing stands on it. It touches nothing and spends nothing;</li>
 * <li>middle, {@link #CLIMB}: frost climbs the {@link CongeatioWakingRules#CLIMBED} nearest enemies, a level of Rime and a
 * wound each;</li>
 * <li>major, {@link #FRONT}: the pool is spent whole on a frost front that runs out from it, wounding and riming each of
 * its {@link SympathyRules#majorTargets} enemies as it passes, and setting solid one it brings to three levels.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), and states go through {@link SchoolStates}.
 * No ice block is laid. A boss, a player or anything too heavy keeps its footing on the slick, and a boss is never set.
 * Every strike needs a clear line from the pool.
 */
public final class CongeatioWaking {
	private CongeatioWaking() {
	}

	public static final WokenReaction TURN = reaction(false, CongeatioWaking::turn);
	public static final WokenReaction CLIMB = reaction(true, CongeatioWaking::climb);
	public static final WokenReaction FRONT = reaction(true, CongeatioWaking::front);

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

	// ── Slight: the glaze ──

	/** The pool glazes: it is turned for {@link CongeatioWakingRules#GLAZE_TICKS}, a slick on a floor, and spends nothing. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.CONGEATIO, CongeatioWakingRules.GLAZE_TICKS);
		if (turned.turned() == 0) return 0.0D;
		if (pool.facing() == Direction.UP) CongeatioWakingSession.slick(waking.spiller(), level, turned);
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_GLAZE, anchor, anchor.add(normal(pool)), radius(level, pool),
				CongeatioWakingRules.TURN_LOOK_TICKS, CongeatioWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_CONGEATIO_TURN.get(), 0.9F);
		return 0.0D;
	}

	// ── Middle: the climbing frost ──

	/**
	 * Frost climbs the nearest enemies the pool can reach: Rime and a wound each. Spends {@link SympathyRules#MIDDLE_ML},
	 * or what is left; nothing when no enemy can be reached.
	 */
	private static double climb(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> climbed = new ArrayList<>(CongeatioWakingRules.CLIMBED);
		for (LivingEntity body : waking.enemies()) {
			if (climbed.size() == CongeatioWakingRules.CLIMBED) break;
			if (body.isAlive() && SympathyService.clearLine(level, spiller, mouth, body)) climbed.add(body);
		}
		if (climbed.isEmpty()) return 0.0D;
		for (LivingEntity body : climbed) {
			SchoolStates.apply(spiller, body, SchoolState.RIME, CongeatioWakingRules.CLIMB_RIME_TICKS, CongeatioWakingRules.CLIMB_RIME_LEVELS);
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(spiller), CongeatioWakingRules.CLIMB_DAMAGE);
			ManipulationVisuals.attached(body, ManipulationVisuals.Form.FROST_CLIMB, mouth, 0.0D, 0, 0);
			ManipulationVisuals.attached(body, ManipulationVisuals.Form.FROST_CLIMB, mouth, body.getBbWidth() * 0.5D,
					CongeatioWakingRules.CLIMB_LOOK_TICKS, 1 + waking.random().nextInt(1000));
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_CONGEATIO_STRIKE.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	// ── Major: the frost front ──

	/** A frost front runs out of the pool, spent whole, for the {@link SympathyRules#majorTargets} nearest enemies. */
	private static double front(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> bodies = new ArrayList<>();
		for (LivingEntity body : waking.enemies()) {
			if (bodies.size() == SympathyRules.majorTargets(ml)) break;
			if (body.isAlive() && SympathyService.clearLine(level, spiller, mouth, body)) bodies.add(body);
		}
		if (bodies.isEmpty()) return 0.0D;
		CongeatioWakingSession.front(spiller, level, mouth, ml, bodies);
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FROST_FRONT, anchor, anchor.add(normal(pool)), CongeatioWakingRules.FRONT_REACH,
				CongeatioWakingRules.FRONT_LOOK_TICKS, CongeatioWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_CONGEATIO_MAJOR.get(), 1.2F);
		return ml;
	}

	// ── Helpers ──

	/** The way {@code pool}'s surface faces, as a unit vector. */
	private static Vec3 normal(BloodPool pool) {
		return Vec3.atLowerCornerOf(pool.facing().getNormal());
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
