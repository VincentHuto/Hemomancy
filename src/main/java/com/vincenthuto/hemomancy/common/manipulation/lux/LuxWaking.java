package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPoolRules;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Lux blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool turns to light for {@link LuxWakingRules#LIGHT_TICKS}. A real Lux trace is laid on
 * its anchor cell for the spiller ({@link LuxTraceSculpting#light}, through {@code PlayerBlockEdits}), which gives light
 * and fades by itself; where none can lie (protected ground, no room) the pool still turns. While it lies turned,
 * {@link #touch} Illuminates each enemy standing in it;</li>
 * <li>middle, {@link #SWEEP}: a prism stands up out of the pool and sweeps its light over every enemy in reach: each is
 * Illuminated and wounded, and stripped of invisibility as the Reveal strips it (never a boss's);</li>
 * <li>major, {@link #EYE}: the pool is spent whole on a faceted eye standing over it ({@link LuxWakingSession}), which
 * Illuminates every enemy in reach at once and turns hostile shots back on their shooters as beams.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), and states go through {@link SchoolStates}.
 * Every strike needs a clear line from the pool or the eye.
 */
public final class LuxWaking {
	private LuxWaking() {
	}

	public static final WokenReaction TURN = reaction(false, LuxWaking::turn);
	public static final WokenReaction SWEEP = reaction(true, LuxWaking::sweep);
	public static final WokenReaction EYE = reaction(true, LuxWaking::eye);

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

	// ── Slight: the light ──

	/**
	 * The pool turns to light: it is turned for {@link LuxWakingRules#LIGHT_TICKS}, a trace is laid on its anchor cell for
	 * the spiller where one can lie, and it spends nothing yet.
	 */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.LUX, LuxWakingRules.LIGHT_TICKS);
		if (turned.turned() == 0) return 0.0D;
		lightCell(level, waking.spiller(), pool);
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_LENS, anchor, anchor.add(normal(pool)), radius(level, pool),
				LuxWakingRules.TURN_LOOK_TICKS, LuxWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_LUX_TURN.get(), 0.9F);
		return 0.0D;
	}

	/**
	 * Lays a Lux trace on the cell in front of {@code pool}'s anchor, on the surface it lies on, as {@code spiller}'s edit.
	 * False, and nothing laid, where none can lie: the cell is taken, the surface will not hold one, or the ground is
	 * protected from them.
	 */
	public static boolean lightCell(ServerLevel level, ServerPlayer spiller, BloodPool pool) {
		Direction toSurface = pool.facing().getOpposite();
		BlockPos cell = BlockPos.containing(pool.anchor().add(normal(pool).scale(0.5D)));
		return LuxTraceSculpting.lightable(level, cell, toSurface) && LuxTraceSculpting.light(level, spiller, cell, toSurface);
	}

	/** The pool lights {@code enemy}, standing in it: Illuminated. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		SchoolStates.apply(spiller, enemy, SchoolState.ILLUMINATED, LuxWakingRules.TOUCH_ILLUMINATED, 1);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_LENS, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, LuxWakingRules.TOUCH_LOOK_TICKS, LuxWakingRules.TOUCH_CUE);
	}

	// ── Middle: the prism sweep ──

	/**
	 * A prism sweeps every enemy the pool can reach: Illuminated, invisibility stripped, a wound. Spends
	 * {@link SympathyRules#MIDDLE_ML}, or what is left; nothing when no enemy can be reached.
	 */
	private static double sweep(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> swept = new ArrayList<>();
		for (LivingEntity body : waking.enemies()) {
			if (body.isAlive() && SympathyService.clearLine(level, spiller, mouth, body)) swept.add(body);
		}
		if (swept.isEmpty()) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.PRISM_SWEEP, anchor, anchor.add(normal(pool)), SympathyRules.REACH,
				LuxWakingRules.SWEEP_LOOK_TICKS, LuxWakingRules.facingCue(pool.facing().get3DDataValue()));
		for (int i = 0; i < swept.size(); i++) {
			LivingEntity body = swept.get(i);
			reveal(spiller, body, LuxWakingRules.SWEEP_ILLUMINATED);
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(spiller), LuxWakingRules.SWEEP_DAMAGE);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.PRISM_SWEEP, mouth.add(normal(pool).scale(0.9D)),
					body.getBoundingBox().getCenter(), body.getBbWidth() * 0.5D, LuxWakingRules.SWEEP_LOOK_TICKS, LuxWakingRules.rayCue(i));
		}
		sound(level, anchor, SoundInit.GROUND_WOKEN_LUX_STRIKE.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	/** {@code body} is stripped of invisibility as the Reveal strips it (never a boss), and Illuminated for {@code ticks}. */
	static void reveal(ServerPlayer spiller, LivingEntity body, int ticks) {
		if (FlareRevealRules.strips(HemoEntityPredicates.isBoss(body)) && body.hasEffect(MobEffects.INVISIBILITY)) {
			body.removeEffect(MobEffects.INVISIBILITY);
		}
		SchoolStates.apply(spiller, body, SchoolState.ILLUMINATED, ticks, 1);
	}

	// ── Major: the faceted eye ──

	/** A faceted eye opens over the pool, spent whole, and lights every enemy it can see in reach. */
	private static double eye(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 eye = pool.anchor().add(normal(pool).scale(LuxWakingRules.lift(pool.facing().get3DDataValue())));
		List<LivingEntity> seen = new ArrayList<>();
		for (LivingEntity body : waking.enemies()) {
			if (body.isAlive() && SympathyService.clearLine(level, spiller, eye, body)) seen.add(body);
		}
		if (seen.isEmpty()) return 0.0D;
		for (LivingEntity body : seen) reveal(spiller, body, LuxWakingRules.EYE_ILLUMINATED);
		LuxWakingSession.open(spiller, level, eye, pool.anchor(), radius(level, pool), pool.facing().get3DDataValue(), ml);
		sound(level, eye, SoundInit.GROUND_WOKEN_LUX_STRIKE.get(), 1.2F);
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
