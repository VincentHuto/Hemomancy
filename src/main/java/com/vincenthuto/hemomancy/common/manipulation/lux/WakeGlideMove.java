package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Wake glide, Lux's school movement (blood moveset, stage 3), on Radiant Wake's kit ({@link WakeGlideRules} holds
 * its numbers). It replaces only the hold of the movement key: the press stays plain blood's rush, and the cling and the
 * tendon stay plain wherever they would take. Held at the latch in the air, near a jump's top or falling, with nothing
 * for plain blood's latch to take, the key becomes a glide: a drift that trades speed for height, its fall clamped,
 * lighting what it passes over each pulse. It is not flight: no grant, and wings are never touched.
 *
 * <p>The glide ends on release, landing, water, elytra, creative flight, or when the Wake's own R channel starts (the
 * channel glides on its own terms). Meeting a face, it yields the key to plain blood's latch, which clings. A pulse that
 * cannot be paid ends it and the body falls from there.
 *
 * <p>The owner's client carries the motion ({@link #predictHold}, {@link #predictTick}) by the same rules; the server
 * keeps its own record of it, pays, lights, keeps the fall from counting, and tells the client only where it ends the
 * glide itself ({@link MoveService#stopGuess}). The glides and the pulse banks are session maps, cleared through
 * {@code TransientServerStateEvents}.
 */
public final class WakeGlideMove implements MoveStrike {
	/** The Wake's own memory id. */
	public static final String OWNER = "radiant_wake";

	private static final Map<UUID, Glide> GLIDES = new HashMap<>();
	/** Player to the paid pulse work banked toward a credited use of the Wake. */
	private static final Map<UUID, Integer> BANKED = new HashMap<>();

	/** One glide on the server: its own record of the motion, its ticks, its pose and how long its body has overrun it. */
	private static final class Glide {
		Vec3 velocity;
		int ticks;
		int overrun;
		WakeGlideRules.Pose pose = WakeGlideRules.Pose.CRUISE;

		Glide(Vec3 velocity) {
			this.velocity = velocity;
		}
	}

	// ── The key, on the server ──

	/** The press is plain blood's rush. */
	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		return false;
	}

	/** The press is plain blood's by design, never a fallback. */
	@Override
	public boolean takesPress() {
		return false;
	}

	/** The latch: a glide when the body is in the air and nothing else would take the key; its first pulse is paid now. */
	@Override
	public boolean hold(ServerPlayer player) {
		BloodManipulation owner = owner();
		if (owner == null || !Moveset.knows(player, owner) || !claims(player, MoveService.plainLatch(player) == MoveRules.Latch.NONE)) {
			return false;
		}
		Glide glide = new Glide(motion(player));
		GLIDES.put(player.getUUID(), glide);
		if (!pulse(player, glide)) {
			GLIDES.remove(player.getUUID());
			return false;
		}
		ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, OWNER, 1.2F);
		return true;
	}

	/** A glide that meets a face hands the key to plain blood's latch the same tick: a cling where it may take. */
	@Override
	public boolean yields(ServerPlayer player) {
		return GLIDES.containsKey(player.getUUID())
				&& (player.horizontalCollision || MoveService.plainLatch(player) == MoveRules.Latch.CLING);
	}

	/**
	 * One held tick: the glide ends on footing, in water, on wings or once the Wake's channel runs; otherwise the server's
	 * record takes this tick's step, the fall is kept from counting, and a pulse falls due every {@link WakeGlideRules#PULSE_TICKS}.
	 * A body the server sees falling well past the glide for a few ticks is not gliding on its client: the glide ends.
	 */
	@Override
	public void tick(ServerPlayer player) {
		Glide glide = GLIDES.get(player.getUUID());
		if (glide == null) return;
		if (player.onGround() || player.isInWater() || player.isFallFlying() || player.getAbilities().flying
				|| RadiantWakeManip.channelling(player)) {
			end(player);
			return;
		}
		glide.ticks++;
		Vec3 look = player.getLookAngle();
		Vec3 before = WakeGlideRules.drag(glide.velocity);
		glide.velocity = WakeGlideRules.step(before, look);
		MoveService.push(player, glide.velocity, false);
		player.resetFallDistance();
		Vec3 known = player.getKnownMovement();
		glide.overrun = WakeGlideRules.overruns(known.y, WakeGlideRules.clamp(before, look)) ? glide.overrun + 1 : 0;
		if (glide.overrun >= WakeGlideRules.OVERRUN_TICKS) {
			end(player);
			return;
		}
		WakeGlideRules.Pose pose = WakeGlideRules.pose(before, look);
		boolean changed = pose != glide.pose;
		glide.pose = pose;
		if (WakeGlideRules.pulseDue(glide.ticks)) {
			// Unpaid: the glide ends and the body falls normally from here.
			if (!pulse(player, glide)) end(player);
		} else if (changed) {
			cue(player, glide);
		}
	}

	/** The key came up, or the hold was ended for it: the glide is over. */
	@Override
	public void release(ServerPlayer player) {
		if (GLIDES.remove(player.getUUID()) != null) {
			ManipulationVisuals.attached(player, ManipulationVisuals.Form.WAKE_GLIDE, 0.0D, 0, 0);
		}
	}

	/** The server ends the glide itself: the key lets go of it, and the client stops carrying it. */
	static void end(ServerPlayer player) {
		if (!GLIDES.containsKey(player.getUUID())) return;
		MoveService.release(player);
		// The movement service has let the key go; a glide the service no longer held is forgotten here.
		if (GLIDES.remove(player.getUUID()) != null) ManipulationVisuals.attached(player, ManipulationVisuals.Form.WAKE_GLIDE, 0.0D, 0, 0);
		MoveService.stopGuess(player);
	}

	/**
	 * One pulse, paid through the Wake: the bodies under and around the glide are Illuminated (no damage), each crowned
	 * by a mote, and the glide's cue is refreshed. False when it could not be paid.
	 */
	private static boolean pulse(ServerPlayer player, Glide glide) {
		BloodManipulation owner = owner();
		if (owner == null) return false;
		int banked = BANKED.getOrDefault(player.getUUID(), 0);
		if (PulsePrice.pay(player, owner, WakeGlideRules.PULSE_ML, WakeGlideRules.PULSE_TICKS,
				SculptingRules.creditedUses(banked, WakeGlideRules.PULSE_TICKS)).isEmpty()) return false;
		BANKED.put(player.getUUID(), banked + WakeGlideRules.PULSE_TICKS);
		Vec3 feet = player.position();
		AABB below = new AABB(feet.x - WakeGlideRules.LIGHT_OUT, feet.y - WakeGlideRules.LIGHT_DOWN, feet.z - WakeGlideRules.LIGHT_OUT,
				feet.x + WakeGlideRules.LIGHT_OUT, feet.y + player.getBbHeight(), feet.z + WakeGlideRules.LIGHT_OUT);
		for (LivingEntity body : player.level().getEntitiesOfClass(LivingEntity.class, below,
				body -> body != player && body.isAlive() && ManipulationCombatHelper.canHarm(player, body))) {
			SchoolStates.apply(player, body, SchoolState.ILLUMINATED, WakeGlideRules.LIGHT_TICKS);
			ManipulationVisuals.attached(body, ManipulationVisuals.Form.WAKE_GLIDE, 0.0D, WakeGlideRules.CROWN_TICKS,
					WakeGlideRules.CUE_CROWN);
		}
		cue(player, glide);
		return true;
	}

	/** The glide's cue on the caster: its radius the horizontal speed, its count the pose. */
	private static void cue(ServerPlayer player, Glide glide) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.WAKE_GLIDE, glide.velocity.horizontalDistance(),
				WakeGlideRules.CUE_TICKS, glide.pose.cue());
	}

	// ── The key, on the owner's client ──

	/** The press is the plain rush, which the client guesses as it always has. */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		return Prediction.PLAIN;
	}

	/** At the latch, the client's own copy of the claim: the glide begins here when it says the server will take it. */
	@Override
	public boolean predictHold(Player player) {
		BloodManipulation owner = owner();
		if (owner == null || !Moveset.knows(player, owner)) return false;
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive() || volume.getBloodVolume() < WakeGlideRules.PULSE_ML) return false;
		return claims(player, clientLatchTakesNothing(player));
	}

	/** One client tick of the guessed glide, the same step the server takes; it ends on any end the client can see. */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		if (!held || player.onGround() || player.isInWater() || player.isFallFlying() || player.getAbilities().flying
				|| player.horizontalCollision) return false;
		player.setDeltaMovement(WakeGlideRules.step(player.getDeltaMovement(), player.getLookAngle()));
		player.resetFallDistance();
		return true;
	}

	/**
	 * The Wake takes no press, so a press is always plain blood's rush; the glide answers only a hold in the air (the
	 * owner's decision, 2026-11-27: show that). Ready while {@link #hold} (on the server) or {@link #predictHold} (on a
	 * client) would take the key now, and its first pulse's blood is there; "hold in the air" otherwise.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		boolean latchFree = player instanceof ServerPlayer server ? MoveService.plainLatch(server) == MoveRules.Latch.NONE
				: clientLatchTakesNothing(player);
		if (!claims(player, latchFree)) return MoveReadiness.not(HOLD_IN_THE_AIR);
		return MoveReadiness.blood(player, WakeGlideRules.PULSE_ML);
	}

	/** The HUD's reason while the glide would not take the hold: on footing, rising, or with a face for the cling. */
	public static final String HOLD_IN_THE_AIR = "hold_in_the_air";

	// ── Readings ──

	/** The claim, read the same way on both sides but for what plain blood would take, which each side reads its own way. */
	private static boolean claims(Player player, boolean plainLatchTakesNothing) {
		return WakeGlideRules.claims(!player.onGround(), player.isInWater(), player.isFallFlying(), player.getAbilities().flying,
				motion(player).y, RadiantWakeManip.channelling(player), plainLatchTakesNothing);
	}

	/**
	 * The body's motion. A client reads its own velocity; the server, which does not move its players, reads the movement
	 * the client last reported, or the velocity it was given when there is none.
	 */
	private static Vec3 motion(Player player) {
		if (player.level().isClientSide) return player.getDeltaMovement();
		Vec3 known = player.getKnownMovement();
		return known.lengthSqr() > 1.0E-8D ? known : player.getDeltaMovement();
	}

	/** Whether plain blood's latch takes nothing as the client sees the body ({@link MoveService#plainLatchSeen}). */
	private static boolean clientLatchTakesNothing(Player player) {
		return MoveService.plainLatchSeen(player) == MoveRules.Latch.NONE;
	}

	@Nullable
	private static BloodManipulation owner() {
		return ManipulationInit.getByName(OWNER);
	}

	// ── Queries ──

	/** Whether {@code player} glides on the server now. */
	public static boolean gliding(Player player) {
		return player != null && GLIDES.containsKey(player.getUUID());
	}

	// ── Session state ──

	public static void clearSessionState() {
		GLIDES.clear();
		BANKED.clear();
	}

	public static void logout(Player player) {
		GLIDES.remove(player.getUUID());
		BANKED.remove(player.getUUID());
	}
}
