package com.vincenthuto.hemomancy.common.manipulation.ferric;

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
 * Ferric blood woken for its spiller (ground blood, stage 3), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool stands up as a bed of iron filings for {@link FerricWakingRules#FIELD_TICKS}. While
 * it stands, {@link #touch} lodges a burr in each enemy standing in it ({@link LodgedNeedles#lodge}, no volley), which
 * lays Lodestone;</li>
 * <li>middle, {@link #SNAP}: the filings snap the {@link FerricWakingRules#SNAPPED} nearest enemies carrying Lodestone
 * into each other; with fewer than two marked, the nearest enemy is marked and snapped into the pool. Bodies that meet in
 * time clash ({@link FerricWakingSession});</li>
 * <li>major, {@link #PLATES}: iron plates close on the nearest marked enemy (an unmarked one is marked first), and on
 * more by {@link SympathyRules#majorTargets}; they fold for {@link FerricWakingRules#FOLD_TICKS} and crush, spending the
 * Lodestone.</li>
 * </ul>
 * Not a cast and not a construct: no pillar, spike or entity carries the waking, damage is woken blood's own
 * ({@link SympathyService#damage}), so no Lodestone payoff of a cast fires and the major works out its own. Bodies move
 * only through {@code WokenForce}. Every strike needs a clear line from the pool.
 */
public final class FerricWaking {
	private FerricWaking() {
	}

	public static final WokenReaction TURN = reaction(false, FerricWaking::turn);
	public static final WokenReaction SNAP = reaction(true, FerricWaking::snap);
	public static final WokenReaction PLATES = reaction(true, FerricWaking::plates);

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

	// ── Slight: the filings ──

	/** The pool's filings stand up: it is turned for {@link FerricWakingRules#FIELD_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.FERRIC, FerricWakingRules.FIELD_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.LODESTONE_BED, anchor, anchor.add(normal(pool)), radius(level, pool),
				FerricWakingRules.TURN_LOOK_TICKS, FerricWakingRules.facingCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_FERRIC_TURN.get(), 0.9F);
		return 0.0D;
	}

	/** Standing filings lodge a burr in {@code enemy}, standing in them: Lodestone. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		LodgedNeedles.lodge(spiller, enemy, null);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.LODESTONE_BED, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, FerricWakingRules.TOUCH_LOOK_TICKS, FerricWakingRules.TOUCH_CUE);
	}

	// ── Middle: the snap ──

	/**
	 * The filings snap the two nearest marked enemies into each other, or mark the nearest and snap it into the pool.
	 * Spends {@link SympathyRules#MIDDLE_ML}, or what is left; nothing when no enemy can be reached.
	 */
	private static double snap(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 mouth = mouth(pool);
		List<LivingEntity> reached = reached(waking, mouth);
		if (reached.isEmpty()) return 0.0D;
		List<LivingEntity> marked = new ArrayList<>(FerricWakingRules.SNAPPED);
		for (LivingEntity body : reached) {
			if (marked.size() < FerricWakingRules.SNAPPED && SchoolStates.has(body, SchoolState.LODESTONE)) marked.add(body);
		}
		if (marked.size() == FerricWakingRules.SNAPPED) {
			FerricWakingSession.snap(spiller, level, marked.get(0), marked.get(1));
		} else {
			LivingEntity nearest = reached.getFirst();
			LodgedNeedles.lodge(spiller, nearest, null);
			FerricWakingSession.snapToPool(spiller, level, nearest, landing(pool, nearest));
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_FERRIC_TURN.get(), 1.0F);
		return Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	/** Where a body snapped into the pool stands: on a floor pool, over it; before a wall or under a ceiling, at its foot. */
	private static Vec3 landing(BloodPool pool, LivingEntity body) {
		Vec3 anchor = pool.anchor();
		if (pool.facing() == Direction.UP) return anchor;
		Vec3 out = pool.facing() == Direction.DOWN ? anchor : anchor.add(normal(pool).scale(body.getBbWidth() * 0.5D + 0.1D));
		return new Vec3(out.x, body.getY(), out.z);
	}

	// ── Major: the plates ──

	/**
	 * Plates close on the {@link SympathyRules#majorTargets} nearest marked enemies the pool can reach, an unmarked one
	 * marked first when there are too few. Spends the whole pool.
	 */
	private static double plates(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		List<LivingEntity> reached = reached(waking, pool.anchor().add(normal(pool).scale(0.1D)));
		if (reached.isEmpty()) return 0.0D;
		List<LivingEntity> order = new ArrayList<>();
		for (LivingEntity body : reached) if (SchoolStates.has(body, SchoolState.LODESTONE)) order.add(body);
		for (LivingEntity body : reached) if (!order.contains(body)) order.add(body);
		int plates = SympathyRules.majorTargets(ml);
		for (LivingEntity body : order) {
			if (plates == 0) break;
			if (!SchoolStates.has(body, SchoolState.LODESTONE)) LodgedNeedles.lodge(spiller, body, null);
			FerricWakingSession.close(spiller, level, body, ml, waking.random().nextInt(1000));
			plates--;
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_FERRIC_TURN.get(), 1.2F);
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
