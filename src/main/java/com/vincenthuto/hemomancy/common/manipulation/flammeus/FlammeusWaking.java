package com.vincenthuto.hemomancy.common.manipulation.flammeus;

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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Flammeus blood woken for its spiller (ground blood, stage 2), registered in {@code ManipulationInit}:
 * <ul>
 * <li>slight, {@link #TURN}: the pool turns to crimson flame where it lies, on a floor, a wall or a ceiling, for
 * {@link FlammeusWakingRules#FLAME_TICKS}. The flame is drawn over the pool, never a block, so nothing catches or
 * spreads. While it burns, {@link #touch} burns each enemy standing in it and lays Searing;</li>
 * <li>middle, {@link #SPURT}: {@link FlammeusWakingRules#SPURTS} jets of flame, the first at the nearest enemy, the rest
 * rising off the surface at a seeded slant; each enemy in a jet's cone is burned once and Searing;</li>
 * <li>major, {@link #BURST}: the pool bursts, burning the enemies near it, and throws a {@link Napalm} orb at each of
 * the nearest it reaches, which sticks and burns through water.</li>
 * </ul>
 * Not a cast: damage is woken blood's own ({@link SympathyService#damage}), states go through {@link SchoolStates}, so a
 * fire-immune body (and every boss that is) keeps its Searing immunity. Every flame needs a clear line from the pool.
 */
public final class FlammeusWaking {
	private FlammeusWaking() {
	}

	public static final WokenReaction TURN = reaction(false, FlammeusWaking::turn);
	public static final WokenReaction SPURT = reaction(true, FlammeusWaking::spurt);
	public static final WokenReaction BURST = reaction(true, FlammeusWaking::burst);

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

	// ── Slight: the turn ──

	/** The pool catches: it is turned for {@link FlammeusWakingRules#FLAME_TICKS} and spends nothing yet. */
	private static double turn(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		BloodPool pool = waking.pool();
		BloodPool turned = BloodPools.turn(level, pool, EnumBloodTemper.FLAMMEUS, FlammeusWakingRules.FLAME_TICKS);
		if (turned.turned() == 0) return 0.0D;
		Vec3 anchor = pool.anchor();
		double radius = BloodPoolRules.drawnRadius(pool.amount(), pool.age(level.getGameTime()));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_FLAME, anchor, anchor.add(normal(pool)), radius,
				FlammeusWakingRules.TURN_LOOK_TICKS, FlammeusWakingRules.turnCue(pool.facing().get3DDataValue()));
		sound(level, anchor, SoundInit.GROUND_WOKEN_FLAMMEUS_TURN.get(), 0.9F);
		return 0.0D;
	}

	/** A turned pool burns {@code enemy}, standing in it: woken damage and Searing. The engine takes what it spends. */
	public static void touch(ServerLevel level, ServerPlayer spiller, BloodPool pool, LivingEntity enemy) {
		enemy.hurt(SympathyService.damage(spiller), FlammeusWakingRules.FLAME_DAMAGE);
		SchoolStates.apply(spiller, enemy, SchoolState.SEARING, FlammeusWakingRules.FLAME_SEARING_TICKS);
		Vec3 feet = enemy.position();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOKEN_FLAME, feet, feet.add(0.0D, enemy.getBbHeight(), 0.0D),
				enemy.getBbWidth() * 0.5D, FlammeusWakingRules.TOUCH_LOOK_TICKS, FlammeusWakingRules.TOUCH_CUE);
	}

	// ── Middle: the spurt ──

	/**
	 * Jets of flame out of the pool, the first at the nearest enemy a clear line reaches; spends
	 * {@link SympathyRules#MIDDLE_ML}, or what is left, and nothing when no enemy can be reached.
	 */
	private static double spurt(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		Vec3 normal = normal(pool);
		Vec3 mouth = pool.anchor().add(normal.scale(0.1D));
		Vec3[] plane = plane(pool.facing());
		List<LivingEntity> enemies = waking.enemies();
		LivingEntity first = null;
		for (LivingEntity body : enemies) {
			if (body.isAlive() && open(level, spiller, mouth, body)) {
				first = body;
				break;
			}
		}
		if (first == null) return 0.0D;
		List<LivingEntity> burned = new ArrayList<>();
		for (int jet = 0; jet < FlammeusWakingRules.SPURTS; jet++) {
			Vec3 aim = jet == 0
					? first.getBoundingBox().getCenter().subtract(mouth).normalize()
					: FlammeusWakingRules.spurtHeading(normal, plane[0], plane[1], waking.random().nextDouble(), waking.random().nextDouble());
			for (LivingEntity body : enemies) {
				if (burned.contains(body)) continue;
				Vec3 toBody = body.getBoundingBox().getCenter().subtract(mouth);
				if (!FlammeusWakingRules.inSpurt(aim, toBody, body.getBbWidth() * 0.5D) || !open(level, spiller, mouth, body)) continue;
				burned.add(body);
				body.invulnerableTime = 0;
				body.hurt(SympathyService.damage(spiller), FlammeusWakingRules.SPURT_DAMAGE);
				SchoolStates.apply(spiller, body, SchoolState.SEARING, FlammeusWakingRules.SPURT_SEARING_TICKS);
			}
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLAME_SPURT, mouth, mouth.add(aim.scale(FlammeusWakingRules.SPURT_RANGE)),
					0.4D, FlammeusWakingRules.SPURT_LOOK_TICKS, 1 + waking.random().nextInt(1000));
		}
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_FLAMMEUS_SPURT.get(), 1.0F);
		return burned.isEmpty() ? 0.0D : Math.min(SympathyRules.MIDDLE_ML, pool.amount());
	}

	// ── Major: the burst ──

	/**
	 * The pool bursts: the enemies within {@link FlammeusWakingRules#BURST_REACH} take {@link FlammeusWakingRules#burstDamage},
	 * and an orb leaves for each of the {@link SympathyRules#majorTargets} nearest enemies in reach. Spends the whole pool,
	 * or nothing when no enemy can be reached.
	 */
	private static double burst(WokenReaction.Waking waking) {
		ServerLevel level = waking.level();
		ServerPlayer spiller = waking.spiller();
		BloodPool pool = waking.pool();
		float ml = pool.amount();
		Vec3 normal = normal(pool);
		Vec3 mouth = pool.anchor().add(normal.scale(0.15D));
		float damage = FlammeusWakingRules.burstDamage(ml);
		List<LivingEntity> burned = new ArrayList<>();
		for (LivingEntity body : SympathyService.enemies(spiller, pool.anchor(), FlammeusWakingRules.BURST_REACH, SympathyRules.MAX_TARGETS)) {
			if (open(level, spiller, mouth, body)) burned.add(body);
		}
		boolean sought = waking.enemies().stream().anyMatch(body -> body.isAlive() && open(level, spiller, mouth, body));
		if (burned.isEmpty() && !sought) return 0.0D;
		for (LivingEntity body : burned) {
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(spiller), damage);
		}
		int facing = pool.facing().get3DDataValue();
		int orbs = SympathyRules.majorTargets(ml);
		for (LivingEntity body : waking.enemies()) {
			if (orbs == 0) break;
			if (!body.isAlive() || !open(level, spiller, mouth, body)) continue;
			Napalm.launch(level, spiller, mouth, facing, body, ml, waking.random().nextInt(1000));
			orbs--;
		}
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.NAPALM_BURST, pool.anchor(), pool.anchor().add(normal),
				FlammeusWakingRules.BURST_REACH, FlammeusWakingRules.BURST_LOOK_TICKS, FlammeusWakingRules.turnCue(facing));
		sound(level, pool.anchor(), SoundInit.GROUND_WOKEN_FLAMMEUS_BURST.get(), 1.2F);
		return ml;
	}

	// ── Helpers ──

	/** The way {@code pool}'s surface faces, as a unit vector. */
	private static Vec3 normal(BloodPool pool) {
		return Vec3.atLowerCornerOf(pool.facing().getNormal());
	}

	/** Two unit vectors along a surface facing {@code facing}. */
	private static Vec3[] plane(Direction facing) {
		Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(1.0D, 0.0D, 0.0D);
		Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(0.0D, 1.0D, 0.0D);
		return new Vec3[] {u, w};
	}

	/** Whether nothing solid stands between the pool's mouth and {@code body}'s centre or eyes. */
	private static boolean open(ServerLevel level, ServerPlayer spiller, Vec3 mouth, LivingEntity body) {
		if (body.getBoundingBox().inflate(0.05D).contains(mouth)) return true;
		for (Vec3 to : new Vec3[] {body.getBoundingBox().getCenter(), body.getEyePosition()}) {
			if (level.clip(new ClipContext(mouth, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spiller)).getType()
					== HitResult.Type.MISS) return true;
		}
		return false;
	}

	private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume) {
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, 0.9F + level.random.nextFloat() * 0.2F);
	}
}
