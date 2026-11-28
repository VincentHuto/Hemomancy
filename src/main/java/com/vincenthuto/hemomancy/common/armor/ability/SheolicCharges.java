package com.vincenthuto.hemomancy.common.armor.ability;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/**
 * The Sheolic set's charges (SS-11 to SS-13). Every level of a school state on an enemy is a charge. A charge the set
 * spends leaves the enemy and adds a few seconds to its school's bonus on the wearer. Spending deals no damage and is
 * no payoff on an attack root, so it neither starts nor blocks a reaction.
 */
public final class SheolicCharges {
	private SheolicCharges() {
	}

	/** Whether {@code player} wears the full set. */
	public static boolean worn(ServerPlayer player) {
		return ArmorSetAbilityRegistry.isAbilityAvailable(player, ArmorSetAbilityRegistry.SHEOLIC_BASTION_STANCE);
	}

	/**
	 * The charges {@code enemy} holds, by school: the levels of each hostile state (Ductilis's are its Disrupted
	 * levels). Veiled is the caster's own concealment and never counts; Necrosis is one whatever debt it holds.
	 */
	public static Map<EnumBloodTemper, Integer> charges(LivingEntity enemy) {
		Map<EnumBloodTemper, Integer> charges = new EnumMap<>(EnumBloodTemper.class);
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			int count = SchoolStates.levels(enemy, SchoolStates.primaryState(school));
			if (count > 0) charges.put(school, count);
		}
		return charges;
	}

	/** A charged enemy has hit the wearer: one charge is spent. */
	public static boolean onHit(ServerPlayer wearer, LivingEntity attacker) {
		if (!worn(wearer) || !attacker.isAlive() || !ManipulationCombatHelper.canHarm(wearer, attacker)) return false;
		Map<EnumBloodTemper, Integer> charges = charges(attacker);
		EnumBloodTemper school = SheolicChargeRules.first(charges, candidate -> remaining(wearer, candidate));
		if (school == null) return false;
		takeOne(attacker, school);
		pay(wearer, school, 1);
		cue(wearer, attacker, school);
		return true;
	}

	/** A charged enemy has died to the wearer: every charge it held is paid. Death clears its states itself. */
	public static int onKill(ServerPlayer wearer, LivingEntity dying) {
		if (!worn(wearer) || wearer.level() != dying.level()
				|| wearer.distanceToSqr(dying) > SheolicChargeRules.DEATH_RADIUS * SheolicChargeRules.DEATH_RADIUS) return 0;
		return payAll(wearer, dying);
	}

	/** Bastion Stance has begun: every charge on every enemy near the wearer is spent. Returns how many. */
	public static int harvest(ServerPlayer wearer) {
		if (!worn(wearer)) return 0;
		double radius = SheolicChargeRules.HARVEST_RADIUS;
		int spent = 0;
		for (LivingEntity enemy : wearer.level().getEntitiesOfClass(LivingEntity.class,
				wearer.getBoundingBox().inflate(radius), body -> body != wearer && body.isAlive()
						&& body.distanceToSqr(wearer) <= radius * radius && ManipulationCombatHelper.canHarm(wearer, body))) {
			int paid = payAll(wearer, enemy);
			if (paid <= 0) continue;
			spent += paid;
			for (SchoolState state : SchoolState.values()) {
				if (state != SchoolState.VEILED) SchoolStates.clear(enemy, state);
			}
		}
		return spent;
	}

	private static int payAll(ServerPlayer wearer, LivingEntity enemy) {
		Map<EnumBloodTemper, Integer> charges = charges(enemy);
		// In the tie order, so a cleanse or a refill lands the same way every time.
		for (EnumBloodTemper school : SheolicChargeRules.ORDER) {
			int count = charges.getOrDefault(school, 0);
			if (count <= 0) continue;
			pay(wearer, school, count);
			cue(wearer, enemy, school);
		}
		return SheolicChargeRules.total(charges);
	}

	private static void takeOne(LivingEntity enemy, EnumBloodTemper school) {
		SchoolState state = SchoolStates.primaryState(school);
		int levels = SchoolStates.levels(enemy, state);
		if (levels > 0) SchoolStates.setLevels(enemy, state, levels - 1);
	}

	/** The bonus a school's charge feeds, or null for Lux, whose charge cleanses at once. */
	@Nullable
	public static Holder<MobEffect> bonus(EnumBloodTemper school) {
		return switch (school) {
			case FERRIC -> MobEffects.DAMAGE_RESISTANCE;
			case DUCTILIS -> MobEffects.DIG_SPEED;
			case ANIMUS -> MobEffects.REGENERATION;
			case MORTEM -> MobEffects.ABSORPTION;
			case FLAMMEUS -> MobEffects.DAMAGE_BOOST;
			case CONGEATIO -> EffectInit.clotted_footing;
			case TENEBRIS -> EffectInit.veiled;
			case LUX -> null;
		};
	}

	/** How long the wearer's bonus for {@code school} still runs; the measure a single spend is chosen by. */
	static int remaining(LivingEntity wearer, EnumBloodTemper school) {
		Holder<MobEffect> bonus = bonus(school);
		if (bonus == null) return harmful(wearer) == null ? SheolicChargeRules.NEVER : 0;
		MobEffectInstance held = wearer.getEffect(bonus);
		if (held == null) return 0;
		return held.isInfiniteDuration() || held.getAmplifier() > 0 ? SheolicChargeRules.NEVER : held.getDuration();
	}

	private static void pay(ServerPlayer wearer, EnumBloodTemper school, int charges) {
		Holder<MobEffect> bonus = bonus(school);
		if (bonus == null) {
			for (int i = 0; i < charges; i++) {
				Holder<MobEffect> worst = harmful(wearer);
				if (worst == null) return;
				wearer.removeEffect(worst);
			}
			return;
		}
		MobEffectInstance held = wearer.getEffect(bonus);
		// A stronger or endless bonus from somewhere else is left as it is.
		if (held != null && (held.isInfiniteDuration() || held.getAmplifier() > 0)) return;
		int ticks = SheolicChargeRules.extended(held == null ? 0 : held.getDuration(), charges);
		if (school == EnumBloodTemper.TENEBRIS) {
			SchoolStates.apply(wearer, wearer, SchoolState.VEILED, ticks);
			return;
		}
		// Absorption only fills when it is first laid, so each charge lays it again: refilled, never stacked.
		if (school == EnumBloodTemper.MORTEM) wearer.removeEffect(bonus);
		wearer.addEffect(new MobEffectInstance(bonus, ticks, 0, false, false, true));
	}

	/** The harmful effect on {@code wearer} with the most time left, or null. */
	@Nullable
	private static Holder<MobEffect> harmful(LivingEntity wearer) {
		Holder<MobEffect> worst = null;
		int longest = -1;
		for (MobEffectInstance effect : wearer.getActiveEffects()) {
			if (effect.getEffect().value().getCategory() != MobEffectCategory.HARMFUL) continue;
			int left = effect.isInfiniteDuration() ? Integer.MAX_VALUE : effect.getDuration();
			if (left > longest) {
				longest = left;
				worst = effect.getEffect();
			}
		}
		return worst;
	}

	/** A thin thread of the school's colour from the enemy to the wearer. */
	private static void cue(ServerPlayer wearer, LivingEntity enemy, EnumBloodTemper school) {
		Vec3 from = enemy.position().add(0.0D, enemy.getBbHeight() * 0.6D, 0.0D);
		Vec3 to = wearer.position().add(0.0D, wearer.getBbHeight() * 0.6D, 0.0D);
		int motes = Math.clamp((int) (from.distanceTo(to) * 2.0D), 3, 16);
		for (int i = 0; i <= motes; i++) {
			Vec3 at = from.lerp(to, i / (double) motes);
			wearer.serverLevel().sendParticles(HemoParticleData.willAbsorptionGlow(school.getColor()),
					at.x, at.y, at.z, 1, 0.03D, 0.03D, 0.03D, 0.0D);
		}
	}
}
