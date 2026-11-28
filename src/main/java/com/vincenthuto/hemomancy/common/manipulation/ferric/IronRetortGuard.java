package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardTerms;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * The Retort guard's hit rule (blood moveset, stage 3): one entry in the {@code DamageStages} reduce band, registered
 * in {@code ManipulationInit} beside Iron Retort's kit, that reads whether the caster's Retort is raised
 * ({@link IronRetortGuardSculpting}). A direct melee blow from a living striker, from any side, is cut by the needles
 * already in the striker and barbs it with one more, each turned blow one more pulse of Iron Retort; a striker at the
 * caster's cap is thrown off, its needles bursting out, the blow turned whole. A projectile meets only the plain block's
 * own rule at its own price ({@link GuardService#meet}). Magic, falls and the rest pass to the other stages untouched.
 *
 * <p>Which casters have it raised, and when each striker was last repelled, are session maps cleared through
 * {@code TransientServerStateEvents}.
 */
public final class IronRetortGuard {
	/** Casters whose Retort is raised, to the game tick it went up. */
	private static final Map<UUID, Long> RAISED = new HashMap<>();
	/** Caster to striker entity id to the game tick that striker was last repelled. */
	private static final Map<UUID, Map<Integer, Long>> REPELLED = new HashMap<>();

	private IronRetortGuard() {
	}

	/** The Retort goes up for {@code player} (its first pulse is paid). */
	static void raise(ServerPlayer player) {
		RAISED.put(player.getUUID(), player.level().getGameTime());
	}

	/** The Retort comes down. */
	static void lower(Player player) {
		RAISED.remove(player.getUUID());
	}

	/** Whether {@code player}'s Retort is raised now: recorded up, and still holding the guard. */
	public static boolean raised(Player player) {
		return player != null && RAISED.containsKey(player.getUUID()) && player.isUsingItem()
				&& MovesetHolds.held(player) == MovesetSlot.GUARD;
	}

	/** The reduce band's Retort entry. */
	public static void defend(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F || !raised(player)) return;
		DamageSource source = event.getSource();
		Entity direct = source.getDirectEntity();
		if (direct instanceof Projectile) {
			// Against shots the Retort is only the plain block: its share, arc and price, paid by the plain source.
			GuardService.meet(event, player, GuardTerms.plain());
			return;
		}
		if (!(direct instanceof LivingEntity striker) || striker == player || source.getEntity() != striker || !melee(source)) return;
		BloodManipulation owner = ManipulationInit.iron_retort.get();
		OptionalDouble work = PulsePrice.pay(player, owner, IronRetortGuardRules.TURN_PRICE, 0);
		if (work.isEmpty()) {
			// A turned blow it cannot pay for lowers the Retort: this blow lands whole, the plain block takes the rest of the hold.
			lower(player);
			MovesetHolds.standDown(player);
			return;
		}
		int needles = LodgedNeedles.count(striker);
		long now = player.level().getGameTime();
		if (IronRetortGuardRules.repels(needles, LodgedNeedles.cap(player)) && repelReady(player, striker, now)) {
			event.setNewDamage(0.0F);
			repel(player, owner, striker, needles, now);
			return;
		}
		event.setNewDamage(IronRetortGuardRules.turned(event.getNewDamage(), needles, work.getAsDouble()));
		LodgedNeedles.lodge(player, striker, null);
		// count 1: a turned hit; the spine nearest the striker fires toward it.
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.RETORT_GUARD, striker.position(), needles,
				IronRetortGuardRules.TURN_TICKS, 1);
		ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, owner.getName(),
				IronRetortGuardRules.TURN_PITCH);
	}

	/** A plain melee blow: a mob's or a player's attack, nothing thrown, burning, falling or magical. */
	private static boolean melee(DamageSource source) {
		return source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypes.PLAYER_ATTACK);
	}

	private static boolean repelReady(ServerPlayer player, LivingEntity striker, long now) {
		Map<Integer, Long> mine = REPELLED.get(player.getUUID());
		Long last = mine == null ? null : mine.get(striker.getId());
		return IronRetortGuardRules.repelReady(last == null ? -1L : now - last);
	}

	/** At the cap: the striker is thrown back and its needles burst out of it as one Ferric hit. */
	private static void repel(ServerPlayer player, BloodManipulation owner, LivingEntity striker, int needles, long now) {
		Map<Integer, Long> repelled = REPELLED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		// A lockout that has run out reads as none, so it leaves the map rather than gather in it.
		repelled.values().removeIf(last -> IronRetortGuardRules.repelReady(now - last));
		repelled.put(striker.getId(), now);
		Vec3 away = striker.position().subtract(player.position());
		striker.knockback(IronRetortGuardRules.REPEL_KNOCKBACK, -away.x, -away.z);
		striker.hurtMarked = true;
		LodgedNeedles.spendAll(striker);
		if (player.level() instanceof ServerLevel level) {
			float damage = IronRetortGuardRules.repelDamage(needles, SkillPointHelper.getCrimsonMasteryMultiplier(player));
			SchoolHitContext hit = SchoolDamage.context(owner, player).withRole(SchoolHitContext.Role.EXPLOIT_STATE);
			ManipulationParticles.hurt(owner, striker, SchoolDamage.attributed(level.damageSources().magic(), hit, player), damage);
			// count 2: a repel; every spine aimed at the striker fires, and the striker's needles rip out (RETORT_REPEL).
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.RETORT_GUARD, striker.position(), needles,
					IronRetortGuardRules.REPEL_TICKS, 2);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.RETORT_REPEL, striker.position().add(0.0D, striker.getBbHeight() * 0.6D, 0.0D),
					player.position(), needles, IronRetortGuardRules.REPEL_TICKS, striker.getId());
			ManipulationCastSounds.play(level, striker.blockPosition(), SoundSource.PLAYERS, owner.getName(),
					IronRetortGuardRules.REPEL_PITCH);
		}
	}

	public static void clearSessionState() {
		RAISED.clear();
		REPELLED.clear();
	}

	public static void logout(Player player) {
		RAISED.remove(player.getUUID());
		REPELLED.remove(player.getUUID());
	}
}
