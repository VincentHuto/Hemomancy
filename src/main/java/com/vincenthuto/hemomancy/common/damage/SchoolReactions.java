package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.armor.ArmorSetHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * The opposite-school reactions (SS-5 to SS-7), run only from {@link SchoolCombatEvents}: the burst once a hit has
 * landed, for any caster, and for a full Phantasmal set the stronger burst and the mix bonus as a hit is prepared.
 * Not Distorted Presence, the set's defensive reaction, which is its own handler.
 */
public final class SchoolReactions {
	/** The ability a burst's damage is attributed to; its damage is fixed, as the arc's is. */
	public static final String ABILITY = "school_reaction";

	/** A state about to be spent by its opposite, and how deep it read before the hit. */
	public record Reaction(SchoolState spent, int depth) {
	}

	private SchoolReactions() {
	}

	/** Whether {@code caster} takes the set's share (mix bonus, stronger burst and arc): a player in a full Phantasmal set. */
	public static boolean reacts(@Nullable Entity caster) {
		return caster instanceof Player player && ArmorSetHelper.hasFullPhantasmalBloodlust(player);
	}

	/** What a direct hit of {@code incoming} is multiplied by for the states of other schools on {@code target}. */
	public static float mixMultiplier(LivingEntity target, EnumBloodTemper incoming) {
		int others = 0;
		for (SchoolState state : SchoolStates.depths(target).keySet()) {
			if (SchoolStates.school(state) != incoming) others++;
		}
		return SchoolReactionRules.mixMultiplier(others);
	}

	/** The burst a direct hit of {@code incoming} would set off on {@code target} as it stands, or null. */
	@Nullable
	public static Reaction find(LivingEntity target, EnumBloodTemper incoming) {
		Map<SchoolState, Integer> depths = SchoolStates.depths(target);
		SchoolReactionRules.Row row = SchoolReactionRules.find(incoming, depths.keySet());
		if (row == null || row.kind() != SchoolReactionRules.Kind.BURST) return null;
		SchoolState spent = null;
		int depth = 0;
		for (SchoolState state : row.required()) {
			// A row of several states spends them all and reads the deepest; a pair has one.
			if (spent == null || depths.get(state) > depth) {
				spent = state;
				depth = depths.get(state);
			}
		}
		return spent == null ? null : new Reaction(spent, depth);
	}

	/**
	 * Spends the state and bursts: the body takes the burst and every enemy beside it half; for a full Phantasmal set
	 * the burst is the stronger one and each enemy caught takes one level of the hit's own state. The damage is a
	 * reaction under the hit's root, so it pays that root once.
	 */
	public static void burst(SchoolHitContext hit, LivingEntity caster, LivingEntity target, Reaction reaction, long now) {
		if (!(target.level() instanceof ServerLevel level)) return;
		SchoolReactionRules.Row row = SchoolReactionRules.find(hit.primary(), java.util.Set.of(reaction.spent()));
		if (row != null) for (SchoolState state : row.required()) SchoolStates.clear(target, state);
		else SchoolStates.clear(target, reaction.spent());
		SchoolStates.data(target).reactedAt = now;
		Vec3 centre = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
		ManipulationVisuals.burst(level, form(hit.primary()), centre, centre, SchoolReactionRules.BURST_RADIUS, 16);
		double radius = SchoolReactionRules.BURST_RADIUS;
		var caught = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(radius),
				body -> body != target && body != caster && body.isAlive() && body.distanceToSqr(target) <= radius * radius
						&& ManipulationCombatHelper.canHarmFor(caster, body));
		SchoolState own = SchoolStates.primaryState(hit.primary());
		boolean worn = reacts(caster);
		try (var scope = SchoolDamage.scope(hit, caster)) {
			// The hit that set this off has just landed; its grace must not swallow the burst.
			target.invulnerableTime = 0;
			target.hurt(SchoolDamage.reaction(caster, ABILITY, hit.primary()), SchoolReactionRules.burstDamage(reaction.depth(), worn));
			for (LivingEntity body : caught) {
				body.invulnerableTime = 0;
				body.hurt(SchoolDamage.reaction(caster, ABILITY, hit.primary()), SchoolReactionRules.splashDamage(reaction.depth(), worn));
				if (worn && body.isAlive()) SchoolStates.apply(hit, caster, body, own, 0, 1);
			}
		}
	}

	private static ManipulationVisuals.Form form(EnumBloodTemper school) {
		return switch (school) {
			case MORTEM -> ManipulationVisuals.Form.MORTEM_BURST;
			case FLAMMEUS -> ManipulationVisuals.Form.IGNITION;
			case CONGEATIO -> ManipulationVisuals.Form.CRUOR_BREAK;
			case LUX -> ManipulationVisuals.Form.FLARE;
			case TENEBRIS -> ManipulationVisuals.Form.UMBRA_SLASH;
			case FERRIC -> ManipulationVisuals.Form.FERRIC_IMPACT;
			default -> ManipulationVisuals.Form.RUPTURE;
		};
	}
}
