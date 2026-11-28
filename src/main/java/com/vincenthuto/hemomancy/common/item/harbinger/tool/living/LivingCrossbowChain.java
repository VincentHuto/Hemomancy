package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Discharge;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisLightningEffects;
import com.vincenthuto.hemomancy.common.manipulation.impact.CastImpactRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Living Crossbow bolt's chain, run once from the body the bolt struck, and its finisher (weapon forms in the
 * moveset, 2026-11-28): it jumps along Disrupted bodies, spending each one's Disrupted and going one hop further for
 * every level it carried ({@link LivingCrossbowChainRules}). A hop onto a Disrupted body strikes without laying a fresh
 * level, so the charge it spent stays spent; a hop onto a plain body lays one level, as the chain always did.
 */
public final class LivingCrossbowChain {
	public static final String ABILITY = "living_crossbow_chain";

	private LivingCrossbowChain() {
	}

	/**
	 * Runs the chain from {@code directTarget}. {@code directDisrupted} is the Disrupted the struck body carried before
	 * the bolt landed (read in {@link LivingCrossbowCombatEvents}), so the bolt's own fresh level never conducts. Returns
	 * the hops made.
	 */
	public static int run(ServerLevel level, LivingEntity owner, ItemStack weapon, LivingEntity directTarget,
			float initialDamage, int directDisrupted) {
		SchoolHitContext chainHit = SchoolHitContext.direct(Hemomancy.rloc(ABILITY), EnumBloodTemper.DUCTILIS,
				TemperWeaponHelper.getWeaponSecondaryTemper(weapon).orElse(null), owner)
				.withApplication(10, 1);
		SchoolHitContext conductedHit = chainHit.withRole(SchoolHitContext.Role.DAMAGE_ONLY);
		int made = 0;
		try (var scope = SchoolDamage.scope(chainHit, owner)) {
			Discharge discharge = new Discharge();
			discharge.suppressReactiveArcs();
			Set<UUID> visited = new HashSet<>();
			visited.add(owner.getUUID());
			visited.add(directTarget.getUUID());
			int budget = LivingCrossbowChainRules.MAX_HOPS;
			if (directDisrupted > 0) {
				budget = LivingCrossbowChainRules.hopBudget(budget, directDisrupted);
				SchoolStates.clear(directTarget, SchoolState.DISRUPTED);
				conductCue(level, owner, directTarget, directDisrupted, directTarget.position().subtract(owner.position()), -1, 0);
			}
			LivingEntity previous = directTarget;
			for (int hop = 0; hop < budget; hop++) {
				LivingEntity next = nextTarget(level, owner, previous, visited,
						LivingCrossbowChainRules.onlyAlongDisrupted(hop));
				if (next == null) break;
				visited.add(next.getUUID());
				int levels = SchoolStates.levels(next, SchoolState.DISRUPTED);
				boolean conducted = levels > 0;
				if (conducted) {
					budget = LivingCrossbowChainRules.hopBudget(budget, levels);
					// Spent before the hop lands, so the struck body no longer reads as a conductor for the arc either.
					SchoolStates.clear(next, SchoolState.DISRUPTED);
				}
				// Every hop strikes now; its cue shows a beat after the one before, so the chain runs body to body.
				int delay = (hop + 1) * LivingCrossbowChainRules.HOP_CUE_TICKS;
				if (conducted) {
					DuctilisLightningEffects.conductedArc(owner, previous, next, hop, delay);
					conductCue(level, owner, next, levels, next.position().subtract(previous.position()), hop, delay);
				} else {
					DuctilisLightningEffects.conductiveArc(previous, next, hop, delay);
				}
				float damage = LivingCrossbowChainRules.chainDamage(initialDamage, hop, conducted);
				next.hurt(SchoolDamage.attributed(level.damageSources().magic(), conducted ? conductedHit : chainHit,
						owner), damage);
				previous = next;
				made++;
			}
			discharge.finishChain(level.getGameTime());
		}
		return made;
	}

	@Nullable
	private static LivingEntity nextTarget(ServerLevel level, LivingEntity owner, LivingEntity previous,
			Set<UUID> visited, boolean onlyDisrupted) {
		AABB bounds = previous.getBoundingBox().inflate(LivingCrossbowChainRules.HOP_RANGE);
		List<LivingEntity> entities = level.getEntitiesOfClass(LivingEntity.class, bounds,
				target -> canChainTo(owner, target));
		List<LivingCrossbowChainRules.Candidate> candidates = entities.stream().map(target -> {
			Vec3 eye = target.getEyePosition();
			return new LivingCrossbowChainRules.Candidate(target.getUUID(), eye.x, eye.y, eye.z,
					true, previous.hasLineOfSight(target), SchoolStates.levels(target, SchoolState.DISRUPTED));
		}).toList();
		Vec3 source = previous.getEyePosition();
		LivingCrossbowChainRules.Candidate selected = LivingCrossbowChainRules.nextHop(candidates,
				source.x, source.y, source.z, visited, onlyDisrupted);
		if (selected == null) return null;
		return entities.stream().filter(entity -> entity.getUUID().equals(selected.id())).findFirst().orElse(null);
	}

	private static boolean canChainTo(LivingEntity owner, LivingEntity target) {
		if (target == owner || !target.isAlive() || target.isSpectator()
				|| owner.isAlliedTo(target) || target.isAlliedTo(owner)) return false;
		return !(owner instanceof Player player) || ManipulationCombatHelper.canHarm(player, target);
	}

	/**
	 * The spent charge discharging out of a conducting body, {@code delay} ticks from now as the chain reaches it: a bolt
	 * struck down onto it and a star of bolts out of it ({@link DuctilisLightningEffects#discharge}), Ductilis's cast
	 * impact at its heaviest along the way the chain came ({@code travel}), a burst of nerve light, a ring of current at
	 * its feet, and the signal run's crack, pitched up a step each hop ({@code hop} -1 for the body the bolt struck).
	 * Positions are taken now, so a body the hop killed still shows it.
	 */
	private static void conductCue(ServerLevel level, LivingEntity owner, LivingEntity body, int levels, Vec3 travel, int hop,
			int delay) {
		Vec3 feet = body.position();
		Vec3 chest = feet.add(0.0D, body.getBbHeight() * 0.6D, 0.0D);
		Vec3 way = travel.multiply(1.0D, 0.0D, 1.0D).lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D)
				: travel.multiply(1.0D, 0.0D, 1.0D).normalize();
		BlockPos at = body.blockPosition();
		DuctilisLightningEffects.later(level, delay, () -> {
			DuctilisLightningEffects.discharge(level, owner, chest, feet, levels);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.CAST_IMPACT, chest, chest.add(way),
					LivingCrossbowChainRules.conductImpactRadius(levels), CastImpactRules.LIFE,
					CastImpactRules.encode(EnumBloodTemper.DUCTILIS, null, CastImpactRules.Delivery.AREA, 2));
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.NERVE_HIT, chest, feet,
					LivingCrossbowChainRules.conductCueRadius(levels), 18);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.NERVE_PULSE, feet, feet,
					LivingCrossbowChainRules.conductRingRadius(levels), 16);
			ManipulationCastSounds.play(level, at, SoundSource.PLAYERS, SIGNAL_CRACK, LivingCrossbowChainRules.conductPitch(hop));
			level.playSound(null, at, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.3F, 1.7F);
		});
	}

	/** The conducting body's sound: the Ductilis signal run's sourced crack, the nearest the mod has to a nerve arcing. */
	private static final String SIGNAL_CRACK = "saltatory_conduction";
}
