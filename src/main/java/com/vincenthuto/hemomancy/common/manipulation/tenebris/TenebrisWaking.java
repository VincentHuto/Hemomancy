package com.vincenthuto.hemomancy.common.manipulation.tenebris;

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
 * Tenebris blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool turns to shade for {@link TenebrisWakingRules#SHADE_TICKS}. While it lies turned it
 * counts as synthetic dark for Tenebris's own moves ({@link TenebrisShade#synthetic} asks
 * {@link BloodPools#turnedCovers}, on both sides), {@link #host} Veils its spiller standing in it, and {@link #touch}
 * Obscures each enemy standing in it;</li>
 * <li>middle, {@link #FIELD}: a low dark field rises over the pool for {@link TenebrisWakingRules#FIELD_TICKS}; every enemy
 * it takes loses the spiller as its target and cannot take them again until it sinks ({@link TenebrisWakingSession});</li>
 * <li>major, {@link #SHADOW}: the pool is spent whole on shadows that tear loose for the nearest enemies, one each up to
 * {@link TenebrisWakingRules#shadows}, and cling to their eyes for {@link TenebrisWakingRules#SHADOW_TICKS}, wounding
 * them in pulses, Obscuring them and keeping the spiller from them the whole time.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), and states go through {@link SchoolStates}.
 * Sight is not dimmed but taken: perception within four blocks is never broken, so the field and the shadows take the
 * target away and refuse it back. A boss is never blinded; a shadow on one only wounds it. Nothing is moved and nothing is
 * built. Every strike needs a clear line from the pool.
 */
public final class TenebrisWaking {
	private TenebrisWaking() {
	}

	public static final WokenReaction TURN = reaction(false, TenebrisWaking::turn);
	public static final WokenReaction FIELD = reaction(true, TenebrisWaking::field);
	public static final WokenReaction SHADOW = reaction(true, TenebrisWaking::shadow);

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

	// ── Slight: the shade ──

	/** The pool turns to shade: it is turned for {@link TenebrisWakingRules#SHADE_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.TENEBRIS, TenebrisWakingRules.SHADE_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_SHADE, anchor, anchor.add(normal(pool)), radius(level, pool),
				TenebrisWakingRules.TURN_LOOK_TICKS, TenebrisWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_TENEBRIS_TURN.get(), 0.9F);
		return 0.0D;
	}

	/**
	 * The shade hides its own spiller standing in it: Veiled for {@link TenebrisWakingRules#HOST_VEILED}, laid again at each
	 * visit, so it holds while they stay and lifts soon after they step out (or the moment they strike, as any Veil does).
	 */
	public static void host(ServerLevel level, ServerPlayer spiller, BloodPool pool) {
		SchoolStates.apply(spiller, spiller, SchoolState.VEILED, TenebrisWakingRules.HOST_VEILED);
	}

	/** The shade Obscures {@code enemy}, standing in it. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		SchoolStates.apply(spiller, enemy, SchoolState.OBSCURED, TenebrisWakingRules.TOUCH_OBSCURED);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_SHADE, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, TenebrisWakingRules.TOUCH_LOOK_TICKS, TenebrisWakingRules.TOUCH_CUE);
	}

	// ── Middle: the dark field ──

	/**
	 * A low dark field rises over the pool and takes every enemy it can reach. Spends {@link SympathyRules#MIDDLE_ML}, or
	 * what is left; nothing when no enemy can be reached (a boss alone is never taken).
	 */
	private static double field(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> taken = new ArrayList<>();
		for (LivingEntity body : reached(waking, mouth)) {
			if (!HemoEntityPredicates.isBoss(body)) taken.add(body);
		}
		if (taken.isEmpty()) return 0.0D;
		TenebrisWakingSession.raise(spiller, level, pool.anchor(), mouth, pool.facing().get3DDataValue(), taken);
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_TENEBRIS_STRIKE.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	// ── Major: the shadows ──

	/** Shadows tear out of the pool, spent whole, for the nearest enemies it can reach, one each. */
	private static double shadow(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> reached = reached(waking, mouth);
		if (reached.isEmpty()) return 0.0D;
		int most = TenebrisWakingRules.shadows(ml);
		for (int i = 0; i < reached.size() && i < most; i++) {
			TenebrisWakingSession.cling(waking.spiller(), level, reached.get(i), ml, mouth, waking.random().nextInt(1000));
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_TENEBRIS_MAJOR.get(), 1.1F);
		return ml;
	}

	// ── Helpers ──

	/** The enemies the pool can reach from {@code mouth}, nearest first. */
	private static List<LivingEntity> reached(WokenReaction.Waking waking, Vec3 mouth) {
		List<LivingEntity> reached = new ArrayList<>();
		for (LivingEntity body : waking.enemies()) {
			if (body.isAlive() && SympathyService.clearLine(waking.level(), waking.spiller(), mouth, body)) reached.add(body);
		}
		return reached;
	}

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
