package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Each caster's last school hit, for the switch reward (SS-9). Session state: a combat rhythm does not outlive a
 * logout or a restart, so it is a map by player and never a field on the Temper attachment
 * ({@code TransientServerStateEvents} clears it).
 */
public final class SchoolSwitches {
	private static final class Last {
		UUID target;
		EnumBloodTemper school;
		long tick;
		long rewarded = -1;
		final ArrayDeque<UUID> roots = new ArrayDeque<>();
	}

	private static final Map<UUID, Last> LAST = new HashMap<>();

	private SchoolSwitches() {
	}

	/**
	 * A direct school hit of {@code caster}'s has landed on {@code target}, a killing blow included. The first hit of
	 * an attack root counts and its later hits do nothing, so a volley pays once and cannot rewrite the record. Returns
	 * the Temper filled, 0 for none.
	 */
	public static float landed(ServerPlayer caster, LivingEntity target, SchoolHitContext hit, long now) {
		if (target == caster) return 0.0F;
		Last last = LAST.computeIfAbsent(caster.getUUID(), id -> new Last());
		if (last.roots.contains(hit.rootAttack())) return 0.0F;
		EnumBloodTemper school = hit.primary();
		boolean pay = SchoolSwitchRules.switched(last.target, last.school, last.tick, target.getUUID(), school, now)
				&& SchoolSwitchRules.paced(now, last.rewarded);
		last.target = target.getUUID();
		last.school = school;
		last.tick = now;
		last.roots.addLast(hit.rootAttack());
		while (last.roots.size() > SchoolSwitchRules.ROOTS_KEPT) last.roots.removeFirst();
		if (!pay) return 0.0F;
		last.rewarded = now;
		float filled = TemperCharge.fillFromSwitch(caster, school, SchoolSwitchRules.FILL);
		if (filled > 0.0F) {
			caster.serverLevel().sendParticles(HemoParticleData.willAbsorptionGlow(school.getColor()),
					caster.getX(), caster.getY() + caster.getBbHeight() * 0.6D, caster.getZ(), 4, 0.2D, 0.25D, 0.2D, 0.01D);
		}
		return filled;
	}

	public static void logout(ServerPlayer player) {
		LAST.remove(player.getUUID());
	}

	public static void clearSessionState() {
		LAST.clear();
	}
}
