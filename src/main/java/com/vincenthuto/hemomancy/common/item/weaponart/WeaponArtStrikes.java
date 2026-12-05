package com.vincenthuto.hemomancy.common.item.weaponart;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.util.AttributeModifiers;
import com.vincenthuto.hemomancy.mixin.core.LivingEntityAttackStrengthAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * A weapon-art hit is a full player attack: the item's enchantments, its {@code hurtEnemy}, the attack events (so the
 * school capture and every payoff keyed on it) and durability all run, at full attack strength, with no vanilla sweep.
 * The move's weight scales the weapon's own attack for the length of the swing (a modifier on attack damage, lifted at
 * once), so a finisher's or a school's own damage is never scaled by it; a move's flat bonus (purity, a buff) is added in
 * {@code DamageStages.attackers} through {@link #applyStrike}. The target's brief immunity is cleared first: a move hits
 * each target once by its own rule.
 */
public final class WeaponArtStrikes {
	/** Far past any weapon's attack delay, so the attack lands at full strength. */
	private static final int FULL_STRENGTH = 1000;
	/** The move's weight on the weapon's attack, present only while its strike is in flight. */
	private static final ResourceLocation WEIGHT = Hemomancy.rloc("weapon_art_weight");
	private static Striking striking;

	private WeaponArtStrikes() {
	}

	private static final class Striking {
		final ServerPlayer player;
		final LivingEntity target;
		final float bonus;
		final boolean first;
		/** The hit reached the damage stage: it hurt the body, not a shield or an invulnerable one. */
		boolean landed;

		Striking(ServerPlayer player, LivingEntity target, float bonus, boolean first) {
			this.player = player;
			this.target = target;
			this.bonus = bonus;
			this.first = first;
		}
	}

	/**
	 * Lands one move's hit on {@code target}; {@code first} while the move has hurt no body yet. Returns whether it hurt
	 * the body (a shielded or invulnerable body is untouched, and the next body is still the move's first).
	 */
	public static boolean strike(ServerPlayer player, LivingEntity target, WeaponMove move, float charge, float bonus,
			boolean first) {
		target.invulnerableTime = 0;
		((LivingEntityAttackStrengthAccessor) player).hemomancy$setAttackStrengthTicker(FULL_STRENGTH);
		AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
		AttributeModifiers.sync(attack, WEIGHT, move.damage() * charge - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
				true);
		Striking now = new Striking(player, target, bonus, first);
		striking = now;
		try {
			player.attack(target);
		} finally {
			striking = null;
			AttributeModifiers.sync(attack, WEIGHT, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, false);
		}
		if (move.knockback() > 0 && target.isAlive()) {
			float yaw = player.getYRot() * Mth.DEG_TO_RAD;
			target.knockback(move.knockback(), Mth.sin(yaw), -Mth.cos(yaw));
		}
		return now.landed;
	}

	/** Whether {@code attacker} is landing a weapon-art hit right now (a move's strike is inside its attack). */
	public static boolean striking(net.minecraft.world.entity.player.Player attacker) {
		Striking now = striking;
		return now != null && now.player == attacker;
	}

	/**
	 * Whether {@code attacker} is landing a second or later body of one move. A weapon's own on-hit price and procs (a
	 * Living tool's blood, its rush) answer the move once, on its first body, not once per body a sweep passes through.
	 */
	public static boolean repeatHit(LivingEntity attacker) {
		Striking now = striking;
		return now != null && now.player == attacker && !now.first;
	}

	/** The move's flat bonus on the hit it is landing; nothing for any other hit. */
	public static void applyStrike(LivingDamageEvent.Pre event) {
		Striking now = striking;
		if (now == null || event.getEntity() != now.target || event.getSource().getEntity() != now.player) return;
		now.landed = true;
		if (now.bonus != 0) event.setNewDamage(event.getNewDamage() + now.bonus);
	}
}
