package com.vincenthuto.hemomancy.common.manipulation.animus;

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
 * Animus blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool turns into a beating bed of vessels for {@link AnimusWakingRules#BEAT_TICKS}. While
 * it beats, {@link #touch} presses each enemy standing in it, one level of Pressure a beat;</li>
 * <li>middle, {@link #SEIZE}: tendons leave the pool and seize the {@link AnimusWakingRules#TENDONS} nearest enemies, wound
 * them and reel them into each other; one enemy alone is reeled to the pool ({@link AnimusWakingSession});</li>
 * <li>major, {@link #HEART}: the pool tears loose as crawling hearts, one for each of its
 * {@link SympathyRules#majorTargets} enemies, those under Pressure first; each ruptures on reaching its body and spends
 * the Pressure.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), so no rupture payoff of a cast fires and the
 * major works out its own; states go through {@link SchoolStates}, so a bloodless body takes no Pressure. Bodies move
 * only through {@link WokenForce}: a boss, a player or anything too heavy is wounded where it stands. Every strike needs
 * a clear line from the pool.
 */
public final class AnimusWaking {
	private AnimusWaking() {
	}

	public static final WokenReaction TURN = reaction(false, AnimusWaking::turn);
	public static final WokenReaction SEIZE = reaction(true, AnimusWaking::seize);
	public static final WokenReaction HEART = reaction(true, AnimusWaking::heart);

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

	// ── Slight: the beat ──

	/** The pool starts to beat: it is turned for {@link AnimusWakingRules#BEAT_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.ANIMUS, AnimusWakingRules.BEAT_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_PULSE, anchor, anchor.add(normal(pool)), radius(level, pool),
				AnimusWakingRules.TURN_LOOK_TICKS, AnimusWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_ANIMUS_TURN.get(), 1.0F);
		return 0.0D;
	}

	/** A beating pool presses {@code enemy}, standing in it: one level of Pressure. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		SchoolStates.apply(spiller, enemy, SchoolState.PRESSURE, AnimusWakingRules.BEAT_PRESSURE_TICKS);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_PULSE, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, AnimusWakingRules.TOUCH_LOOK_TICKS, AnimusWakingRules.TOUCH_CUE);
	}

	// ── Middle: the tendons ──

	/**
	 * Tendons seize the nearest enemies the pool can reach, wound them and reel them together, or one alone to the pool.
	 * Spends {@link SympathyRules#MIDDLE_ML}, or what is left; nothing when no enemy can be reached.
	 */
	private static double seize(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> seized = new ArrayList<>(AnimusWakingRules.TENDONS);
		for (LivingEntity body : waking.enemies()) {
			if (seized.size() == AnimusWakingRules.TENDONS) break;
			if (body.isAlive() && SympathyService.clearLine(level, spiller, mouth, body)) seized.add(body);
		}
		if (seized.isEmpty()) return 0.0D;
		double radius = radius(level, pool);
		int facing = pool.facing().get3DDataValue();
		for (LivingEntity body : seized) {
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(spiller), AnimusWakingRules.SEIZE_DAMAGE);
		}
		if (seized.size() == 1) {
			LivingEntity body = seized.getFirst();
			AnimusWakingSession.reel(spiller, level, body, null, landing(pool, body), mouth, radius, facing);
		} else {
			LivingEntity a = seized.get(0), b = seized.get(1);
			AnimusWakingSession.reel(spiller, level, a, b, AnimusWakingRules.meeting(b.position(), a.position(), WokenForce.movable(b)),
					mouth, radius, facing);
			AnimusWakingSession.reel(spiller, level, b, a, AnimusWakingRules.meeting(a.position(), b.position(), WokenForce.movable(a)),
					mouth, radius, facing);
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_ANIMUS_STRIKE.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	/** Where a body reeled to the pool stands: on a floor pool, over it; before a wall or under a ceiling, at its foot. */
	private static Vec3 landing(BloodPool pool, LivingEntity body) {
		Vec3 anchor = pool.anchor();
		if (pool.facing() == Direction.UP) return anchor;
		Vec3 out = pool.facing() == Direction.DOWN ? anchor : anchor.add(normal(pool).scale(body.getBbWidth() * 0.5D + 0.1D));
		return new Vec3(out.x, body.getY(), out.z);
	}

	// ── Major: the hearts ──

	/**
	 * The pool tears loose as crawling hearts, spent whole: one for each of the {@link SympathyRules#majorTargets}
	 * enemies it can reach, those under Pressure first, nearest first among each.
	 */
	private static double heart(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> order = new ArrayList<>();
		for (LivingEntity body : waking.enemies()) if (SchoolStates.has(body, SchoolState.PRESSURE)) order.add(body);
		for (LivingEntity body : waking.enemies()) if (!order.contains(body)) order.add(body);
		int hearts = SympathyRules.majorTargets(ml);
		int facing = pool.facing().get3DDataValue();
		boolean launched = false;
		for (LivingEntity body : order) {
			if (hearts == 0) break;
			if (!body.isAlive() || !SympathyService.clearLine(level, spiller, mouth, body)) continue;
			AnimusWakingSession.launch(level, spiller, mouth, facing, body, ml, waking.random().nextInt(1000));
			hearts--;
			launched = true;
		}
		if (!launched) return 0.0D;
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_ANIMUS_TURN.get(), 1.2F);
		return ml;
	}

	// ── Helpers ──

	/** The way {@code pool}'s surface faces, as a unit vector. */
	private static Vec3 normal(BloodPool pool) {
		return Vec3.atLowerCornerOf(pool.facing().getNormal());
	}

	/** Where the pool's strikes leave it: just off its surface. */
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
