package com.vincenthuto.hemomancy.common.manipulation.mortem;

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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.ToDoubleFunction;

/**
 * Mortem blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool rots where it lies into a bed of mold and small caps for
 * {@link MortemWakingRules#ROT_TICKS}. While it rots, {@link #touch} lays Necrosis on each enemy standing in it;</li>
 * <li>middle, {@link #MOLD}: mold leaves the pool and takes the nearest enemy for {@link MortemWakingRules#MOLD_TICKS}.
 * The next blow that body takes from anyone reopens the tick after, once: woken damage and Necrosis
 * ({@link MortemWakingSession});</li>
 * <li>major, {@link #FRUIT}: the pool is spent whole on a fruiting body that rides the nearest enemy for
 * {@link MortemWakingRules#FRUIT_TICKS}, wounding it in {@link MortemWakingRules#PULSES} pulses; if its host dies while
 * it rides, its spores seed the enemies round it, once.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), and states go through {@link SchoolStates}.
 * Woken damage on a body carrying Necrosis feeds its bank as any blow does. Nothing is moved and nothing is built. Every
 * strike needs a clear line from the pool.
 */
public final class MortemWaking {
	private MortemWaking() {
	}

	public static final WokenReaction TURN = reaction(false, MortemWaking::turn);
	public static final WokenReaction MOLD = reaction(true, MortemWaking::mold);
	public static final WokenReaction FRUIT = reaction(true, MortemWaking::fruit);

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

	// ── Slight: the rot ──

	/** The pool rots: it is turned for {@link MortemWakingRules#ROT_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.MORTEM, MortemWakingRules.ROT_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_ROT, anchor, anchor.add(normal(pool)), radius(level, pool),
				MortemWakingRules.TURN_LOOK_TICKS, MortemWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_MORTEM_TURN.get(), 0.9F);
		return 0.0D;
	}

	/** The rot lays Necrosis on {@code enemy}, standing in it. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		SchoolStates.apply(spiller, enemy, SchoolState.NECROSIS, MortemWakingRules.ROT_NECROSIS_TICKS);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_ROT, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, MortemWakingRules.TOUCH_LOOK_TICKS, MortemWakingRules.TOUCH_CUE);
	}

	// ── Middle: the mold ──

	/**
	 * Mold takes the nearest enemy the pool can reach, to reopen its next wound. Spends {@link SympathyRules#MIDDLE_ML},
	 * or what is left; nothing when no enemy can be reached.
	 */
	private static double mold(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		LivingEntity body = nearest(waking, mouth);
		if (body == null) return 0.0D;
		MortemWakingSession.mold(waking.spiller(), level, body, mouth, waking.random().nextInt(1000));
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_MORTEM_TURN.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	// ── Major: the fruiting body ──

	/** A fruiting body leaves the pool, spent whole, to ride the nearest enemy it can reach. */
	private static double fruit(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 mouth = mouth(pool);
		LivingEntity body = nearest(waking, mouth);
		if (body == null) return 0.0D;
		MortemWakingSession.ride(waking.spiller(), level, body, ml, mouth, waking.random().nextInt(1000));
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_MORTEM_MAJOR.get(), 1.1F);
		return ml;
	}

	// ── Helpers ──

	/** The nearest enemy the pool can reach from {@code mouth}, or null. */
	@Nullable
	private static LivingEntity nearest(WokenReaction.Waking waking, Vec3 mouth) {
		for (LivingEntity body : waking.enemies()) {
			if (body.isAlive() && SympathyService.clearLine(waking.level(), waking.spiller(), mouth, body)) return body;
		}
		return null;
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
