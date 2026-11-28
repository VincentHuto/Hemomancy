package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Stare, Deadly Gaze as a heavy family of one (blood moveset, stage 3; {@link DeadlyGazeStareRules} holds its
 * numbers). The hold charges the gaze, free. From half charge the first body on the gaze's line is stared down: its
 * navigation stops and each pulse keeps it Disrupted, for a capped stall (shorter on a player), and the pulses that
 * stare are paid; then that body is spared another stare for a while, and the charge keeps building. A boss is never
 * stalled and costs nothing. Let go at half charge or more and the gaze is cast through its own entry at that charge
 * (the lift, and the slam at full charge); let go sooner and it fizzles before any payment. It takes no accent.
 *
 * <p>The holds and the bodies each caster has stared lately are session maps, cleared through
 * {@code TransientServerStateEvents}. It names its form only through {@link Forms}, set from {@code ManipulationInit}.
 */
public final class DeadlyGazeSculpting implements VerbSculpting {
	/** The family's one registry entry: Deadly Gaze, whose cast the release throws. */
	public record Forms(Supplier<? extends BloodManipulation> gaze) {
	}

	private static Forms forms;

	/** Names the family's form; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	/** One running hold: when it opened, and the body it stares now (-1 for none) since when. */
	private static final class Gaze {
		final long start;
		int stared = -1;
		long stalledAt = -1L;
		boolean player;

		Gaze(long start) {
			this.start = start;
		}
	}

	private static final Map<UUID, Gaze> GAZES = new HashMap<>();
	/** Caster to body id to the game tick that body may be stared again. */
	private static final Map<UUID, Map<Integer, Long>> SPARED = new HashMap<>();
	/** How often the hold refreshes its charging eye. */
	private static final int CUE_EVERY = 5;

	@Override
	public Set<VerbTargetKind> wants() {
		return Set.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.FLUID, VerbTargetKind.ITEMS, VerbTargetKind.AIR);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return DeadlyGazeStareRules.CADENCE;
	}

	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** Paid only while it stares a body down. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		return staring(player) == null ? 0.0D : DeadlyGazeStareRules.STARE_ML;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		GAZES.put(player.getUUID(), new Gaze(player.level().getGameTime()));
	}

	/** Each tick of the hold: the charge's eye, a stall kept or let go, and a new body stared down from half charge. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Gaze gaze = GAZES.get(player.getUUID());
		if (gaze == null) return;
		long now = player.level().getGameTime();
		double charge = DeadlyGazeStareRules.charge(now - gaze.start);
		if ((now - gaze.start) % CUE_EVERY == 0) {
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.GAZE_CHARGE, charge, CUE_EVERY + 2, 1);
		}
		LivingEntity stared = staring(player);
		if (stared != null) {
			stall(stared);
			return;
		}
		gaze.stared = -1;
		if (!DeadlyGazeStareRules.stares(charge)) return;
		LivingEntity body = onTheLine(player, DeadlyGazeStareRules.range(charge));
		if (body == null || HemoEntityPredicates.isBoss(body) || !DeadlyGazeStareRules.mayStare(sparedUntil(player, body), now)) return;
		gaze.stared = body.getId();
		gaze.stalledAt = now;
		gaze.player = body instanceof Player;
		Map<Integer, Long> spared = SPARED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		// Bodies whose spell is over read as never stared, so they leave the map rather than gather in it.
		spared.values().removeIf(until -> DeadlyGazeStareRules.mayStare(until, now));
		spared.put(body.getId(), DeadlyGazeStareRules.sparedUntil(now, gaze.player));
		stall(body);
		SchoolStates.apply(player, body, SchoolState.DISRUPTED, DeadlyGazeStareRules.DISRUPTED_TICKS);
		DeadlyGazeManip.grip(body, player.getEyePosition(), (float) charge, false);
	}

	/** A paid pulse keeps the stared body Disrupted. */
	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		LivingEntity stared = staring(player);
		if (stared != null) SchoolStates.apply(player, stared, SchoolState.DISRUPTED, DeadlyGazeStareRules.DISRUPTED_TICKS);
	}

	/** Let go at half charge or more: the gaze is cast through its own entry at that charge. Sooner, it fizzles. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Gaze gaze = GAZES.remove(player.getUUID());
		if (gaze == null) return;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GAZE_CHARGE, 0.0D, 0, 0);
		double charge = DeadlyGazeStareRules.charge(player.level().getGameTime() - gaze.start);
		if (!released || !player.isAlive() || !DeadlyGazeStareRules.casts(charge)) return;
		BloodManipulation cast = forms.gaze().get();
		if (!Moveset.knows(player, cast) || cast.isOnCooldown(player)) return;
		cast.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(),
				(float) (charge * cast.getRequiredChargeTicks()));
	}

	/** Its will stopped: a creature's path is dropped where it stands. */
	private static void stall(LivingEntity body) {
		if (body instanceof Mob mob) mob.getNavigation().stop();
	}

	/** The body {@code player}'s hold stares down now, while its stall lasts, or null. */
	@Nullable
	private static LivingEntity staring(ServerPlayer player) {
		Gaze gaze = GAZES.get(player.getUUID());
		if (gaze == null || gaze.stared < 0) return null;
		if (!DeadlyGazeStareRules.stalls(gaze.stalledAt, player.level().getGameTime(), gaze.player)) return null;
		return player.level().getEntity(gaze.stared) instanceof LivingEntity body && body.isAlive()
				&& ManipulationCombatHelper.canHarm(player, body) ? body : null;
	}

	/** The first body the caster may harm on the gaze's line, within {@code range}. */
	@Nullable
	private static LivingEntity onTheLine(ServerPlayer player, double range) {
		EntityHitResult hit = DeadlyGazeManip.rayTraceEntities(player, range,
				entity -> entity instanceof LivingEntity living && living != player && ManipulationCombatHelper.canHarm(player, living));
		return hit != null && hit.getEntity() instanceof LivingEntity living ? living : null;
	}

	private static long sparedUntil(Player player, LivingEntity body) {
		Map<Integer, Long> mine = SPARED.get(player.getUUID());
		Long until = mine == null ? null : mine.get(body.getId());
		return until == null ? -1L : until;
	}

	// ── Queries ──

	/** The id of the body {@code player}'s hold stares down now, or -1. Server only; for tests. */
	public static int staredId(ServerPlayer player) {
		LivingEntity stared = staring(player);
		return stared == null ? -1 : stared.getId();
	}

	public static void clearSessionState() {
		GAZES.clear();
		SPARED.clear();
	}

	public static void logout(Player player) {
		GAZES.remove(player.getUUID());
		SPARED.remove(player.getUUID());
	}
}
