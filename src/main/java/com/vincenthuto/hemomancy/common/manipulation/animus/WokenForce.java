package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The one way woken blood moves a body (ground blood, stage 3): every school's woken reaction that pulls, drags or throws
 * goes through here, so none decides on its own who may be moved. A body moves only if Animus's mass may move it
 * ({@link AnimusMassRules#movable}: never a boss, never a player, nothing too tall or too heavy), and its knockback
 * resistance takes its share of the speed. The motion is sent to every client watching the body.
 *
 * <p>It lives beside the mass rule it asks because the waking engine ({@code common/world/ground/sympathy}) may name no
 * school's package; the schools call it from their own waking classes.
 */
public final class WokenForce {
	/** Below this a motion is no motion. */
	private static final double STILL = 1.0E-6D;

	private WokenForce() {
	}

	/** Whether woken blood may move {@code body}: alive, no boss, and within Animus's mass. */
	public static boolean movable(LivingEntity body) {
		return body != null && body.isAlive() && !HemoEntityPredicates.isBoss(body) && AnimusMassRules.movable(body);
	}

	/**
	 * Sets {@code body} moving toward {@code toward} at {@code speed} blocks a tick, less its knockback resistance. False,
	 * and no motion, when it may not be moved, already stands there, or resists the whole of it.
	 */
	public static boolean pull(LivingEntity body, Vec3 toward, double speed) {
		if (body == null || toward == null) return false;
		return shove(body, toward.subtract(body.position()), speed);
	}

	/**
	 * Sets {@code body} moving along {@code direction} at {@code speed} blocks a tick, less its knockback resistance. False,
	 * and no motion, when it may not be moved, the direction is nothing, or it resists the whole of it.
	 */
	public static boolean shove(LivingEntity body, Vec3 direction, double speed) {
		if (direction == null || !movable(body) || direction.lengthSqr() < STILL * STILL) return false;
		double moved = speed * (1.0D - resistance(body));
		if (!(moved > STILL)) return false;
		body.setDeltaMovement(direction.normalize().scale(moved));
		body.hasImpulse = true;
		body.hurtMarked = true;
		if (body instanceof Mob mob) mob.getNavigation().stop();
		return true;
	}

	/**
	 * Carries {@code body} across the ground at {@code way} (blocks a tick; its own rise or fall is kept), less its
	 * knockback resistance: what a slick does to a body losing its footing. False, and no motion, when it may not be moved,
	 * the way is nothing, or it resists the whole of it. Its navigation is left alone, so it may still steer a little.
	 */
	public static boolean glide(LivingEntity body, Vec3 way) {
		if (way == null || !movable(body)) return false;
		Vec3 across = new Vec3(way.x, 0.0D, way.z).scale(1.0D - resistance(body));
		if (across.lengthSqr() < STILL * STILL) return false;
		body.setDeltaMovement(across.x, body.getDeltaMovement().y, across.z);
		body.hasImpulse = true;
		body.hurtMarked = true;
		return true;
	}

	/** {@code mob} forgets whom it was after: its target, its last attacker and its brain's attack target are cleared. */
	public static void loseTarget(Mob mob) {
		ManipulationCombatHelper.untarget(mob);
	}

	/** {@code body}'s knockback resistance, from 0 to 1. */
	private static double resistance(LivingEntity body) {
		return Math.max(0.0D, Math.min(1.0D, body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)));
	}
}
