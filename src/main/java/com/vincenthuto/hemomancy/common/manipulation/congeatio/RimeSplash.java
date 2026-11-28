package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/**
 * Where a flurry of the rime string bursts (blood moveset, stage 3): every body the caster may harm inside the splash
 * takes a little damage and a Rime level, and the water at the surface round the burst freezes for a moment. The splash
 * is the move; the shards only carried it there. Every body in it is treated alike, and a body already struck by
 * another burst of the same throw (the fan's three) is struck and built once.
 */
public final class RimeSplash {
	/** How long the splash's cue lives. */
	public static final int RIME_SPLASH_TICKS = 14;

	private RimeSplash() {
	}

	/**
	 * Bursts a flurry thrown by {@code thrower} at {@code at}: a splash of {@code radius} that strikes each body not in
	 * {@code struck} (and adds it there), landing softer by {@code work} (a dry beat's share), and the water round it
	 * frozen through the thrower's own block edits.
	 */
	public static void burst(ServerLevel level, ServerPlayer thrower, Vec3 at, double radius, double work, Set<Integer> struck) {
		BloodManipulation javelin = ManipulationInit.getByName("cruor_javelin");
		if (javelin != null && thrower.isAlive()) {
			float damage = (float) (RimeStringRules.SPLASH_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(thrower)
					* Math.max(0.0D, Math.min(1.0D, work)));
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 1.0D),
					body -> body.isAlive() && ManipulationCombatHelper.canHarm(thrower, body))) {
				if (!RimeStringRules.inSplash(distanceToBox(at, body.getBoundingBox()), radius) || !struck.add(body.getId())) continue;
				int rime = RimeStringRules.rime(body.isInWaterOrRain());
				try (var cast = SchoolDamage.cast(javelin, thrower, 1)) {
					// The Rime is laid whether or not the light blow gets through a fresh hurt's grace; the blow's own
					// application then builds nothing more this tick (the build limit).
					SchoolStates.apply(thrower, body, SchoolState.RIME, RimeStringRules.RIME_TICKS, rime);
					ManipulationCombatHelper.hurt(javelin, thrower, body, level, damage, RimeStringRules.RIME_TICKS, rime);
				}
				ManipulationVisuals.attached(body, ManipulationVisuals.Form.FROZEN_VEINS, body.getBbWidth(), RimeStringRules.RIME_TICKS, 1);
			}
		}
		freezeWater(thrower, at);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.RIME_SPLASH, at, at, radius, RIME_SPLASH_TICKS);
	}

	/** Water sources open to the sky within a block of the burst freeze, nearest first, at most nine. */
	static int freezeWater(ServerPlayer thrower, Vec3 at) {
		ServerLevel level = thrower.serverLevel();
		BlockPos centre = BlockPos.containing(at);
		int frozen = 0;
		int r = RimeStringRules.FREEZE_RADIUS;
		for (int dy = -r; dy <= r && frozen < RimeStringRules.FREEZE_CAP; dy++) {
			for (int dx = -r; dx <= r && frozen < RimeStringRules.FREEZE_CAP; dx++) {
				for (int dz = -r; dz <= r && frozen < RimeStringRules.FREEZE_CAP; dz++) {
					BlockPos cell = centre.offset(dx, dy, dz);
					if (!surfaceWater(level, cell)) continue;
					if (TemporaryIceManager.placeFor(thrower, cell, BlockInit.frozen_cruor.get().defaultBlockState(),
							RimeStringRules.FREEZE_TICKS)) frozen++;
				}
			}
		}
		return frozen;
	}

	/** A water source with air (or nothing solid) over it: the surface of a pond. */
	static boolean surfaceWater(ServerLevel level, BlockPos cell) {
		BlockState state = level.getBlockState(cell);
		if (!state.is(Blocks.WATER) || !state.getFluidState().isSource()) return false;
		return level.getBlockState(cell.above()).isAir();
	}

	/** The distance from {@code point} to the nearest point of {@code box}; 0 inside it. */
	static double distanceToBox(Vec3 point, AABB box) {
		double x = Mth.clamp(point.x, box.minX, box.maxX);
		double y = Mth.clamp(point.y, box.minY, box.maxY);
		double z = Mth.clamp(point.z, box.minZ, box.maxZ);
		return point.distanceTo(new Vec3(x, y, z));
	}
}
