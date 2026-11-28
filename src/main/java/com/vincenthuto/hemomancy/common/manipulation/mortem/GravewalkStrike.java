package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.OptionalDouble;

/**
 * Gravewalk, Mortem's movement key (blood moveset, stage 3; the walk itself is {@link GravewalkPassages}'). It takes the
 * press on sturdy ground, out of water and off its cooldown, paid through Gravewalk as one pulse; anywhere else, or
 * short of blood, the plain rush answers. It takes the key's hold only while a walk is still sinking or passing, so the
 * walker lies under at its end; any other hold is plain blood's latch, and a hold whose walk has risen hands the key back
 * to it. A press while a walk runs is taken and does nothing, so a mashed key never rushes the walker out of the ground.
 *
 * <p>The owner's client carries the walker's own crawl ({@link #predictPress}, {@link #predictTick}) by the same rules
 * the server walks; the server tells it only when it ends the walk itself ({@code MoveService.stopGuess}).
 */
public final class GravewalkStrike implements MoveStrike {
	/** The owner's client: the walk it carries now, and its mirror of the key's cooldown. */
	private static ClientWalk clientWalk;
	private static int clientReadyAt;
	private static Player clientOwner;

	/** The walk the owner's client carries: its heading, how far it has crawled, and whether the passage is over. */
	private static final class ClientWalk {
		final Player player;
		double headingX, headingZ;
		double travelled;
		boolean passed;

		ClientWalk(Player player, Vec3 heading) {
			this.player = player;
			this.headingX = heading.x;
			this.headingZ = heading.z;
		}
	}

	// ── The key, on the server ──

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		BloodManipulation owner = owner();
		if (owner == null || !Moveset.knows(player, owner)) return false;
		if (GravewalkPassages.walking(player)) return true;
		if (!GravewalkRules.takesPress(player.onGround(), player.isInLiquid(), GravewalkPassages.sturdyFooting(player),
				GravewalkPassages.ready(player))) return false;
		OptionalDouble paid = PulsePrice.pay(player, owner, GravewalkRules.PRESS_ML, GravewalkRules.PRESS_CADENCE, 1);
		if (paid.isEmpty()) return false;
		GravewalkPassages.start(player, direction, paid.getAsDouble(), predicted, true);
		// The key's walk sounds its cast event; the R cast's walk sounds from the cast itself.
		ManipulationCastSounds.play(player.level(), player, owner);
		return true;
	}

	/** The latch: taken only while a walk sinks or passes, so its end lies under while the key stays down. */
	@Override
	public boolean hold(ServerPlayer player) {
		return GravewalkPassages.hold(player);
	}

	/** A hold whose walk has risen hands the key back to plain blood's latch. */
	@Override
	public boolean yields(ServerPlayer player) {
		return !GravewalkPassages.under(player);
	}

	@Override
	public void release(ServerPlayer player) {
		GravewalkPassages.release(player);
	}

	@Override
	public int readyIn(ServerPlayer player) {
		return GravewalkPassages.readyIn(player);
	}

	/**
	 * Whether a press would sink the walker now (the owner's decision, 2026-11-27), by {@link GravewalkRules#takesPress}
	 * as {@link #press} and {@link #predictPress} read it: out of water ("in water"), on sturdy ground ("no ground to sink
	 * into" in the air or on footing that is not solid), off the key's rest (the server's record, a client's mirror), and
	 * the press's blood. A press while a walk runs is taken.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		boolean client = player.level().isClientSide;
		if (client ? clientWalk != null && player == clientOwner : player instanceof ServerPlayer server && GravewalkPassages.walking(server)) {
			return MoveReadiness.READY;
		}
		if (player.isInLiquid()) return MoveReadiness.not(MoveReadiness.IN_WATER);
		if (!player.onGround() || !GravewalkPassages.sturdyFooting(player)) return MoveReadiness.not(NO_GROUND);
		long rest = player instanceof ServerPlayer server ? GravewalkPassages.readyIn(server)
				: player == clientOwner ? clientReadyAt - player.tickCount : 0L;
		return MoveReadiness.first(MoveReadiness.cooling(rest, GravewalkRules.COOLDOWN),
				MoveReadiness.blood(player, GravewalkRules.PRESS_ML));
	}

	/** The HUD's reason off sturdy ground. */
	public static final String NO_GROUND = "no_ground";

	// ── The key, on the owner's client ──

	/**
	 * The client begins the walk itself when its own copy says the server will take it: the memory known, sturdy ground
	 * underfoot, out of water, the mirror of the cooldown run out and the press's blood in the vein. Otherwise it guesses
	 * the plain rush; during a walk it guesses nothing.
	 */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		if (player != clientOwner) {
			clientOwner = player;
			clientWalk = null;
			clientReadyAt = 0;
		}
		if (clientWalk != null) return Prediction.NONE;
		if (!Moveset.knows(player, owner()) || player.tickCount < clientReadyAt) return Prediction.PLAIN;
		if (!GravewalkRules.takesPress(player.onGround(), player.isInLiquid(), GravewalkPassages.sturdyFooting(player), true)) {
			return Prediction.PLAIN;
		}
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive() || volume.getBloodVolume() < GravewalkRules.PRESS_ML) return Prediction.PLAIN;
		clientWalk = new ClientWalk(player, GravewalkPassages.flat(direction, player));
		clientReadyAt = player.tickCount + GravewalkRules.COOLDOWN;
		GravewalkPassages.crawl(player, true);
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(0.0D, Math.min(0.0D, motion.y), 0.0D);
		return Prediction.SCHOOL;
	}

	/**
	 * One client tick of the guessed walk: still while it sinks, a crawl step along the steered heading while it passes,
	 * still again while the key keeps it lying under. Let go at the passage's end, the walker rises and the guess ends;
	 * the server ends a lying walk itself.
	 */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		ClientWalk walk = clientWalk;
		if (walk == null || walk.player != player) return false;
		player.fallDistance = 0.0F;
		Vec3 motion = player.getDeltaMovement();
		if (ticks < GravewalkRules.SINK_END) {
			player.setDeltaMovement(0.0D, Math.min(0.0D, motion.y), 0.0D);
			return true;
		}
		if (!walk.passed && ticks < GravewalkRules.PASSAGE_END && !GravewalkRules.walked(walk.travelled, false)) {
			Vec3 look = player.getLookAngle();
			double[] heading = GravewalkRules.steer(new double[] { walk.headingX, walk.headingZ }, new double[] { look.x, look.z });
			walk.headingX = heading[0];
			walk.headingZ = heading[1];
			GravewalkRules.Step next = GravewalkRules.next(GravewalkPassages.ground(player.level()),
					GravewalkPassages.feet(player).getX(), GravewalkPassages.feet(player).getY(), GravewalkPassages.feet(player).getZ(),
					net.minecraft.util.Mth.floor(player.getX() + walk.headingX * GravewalkRules.STEP),
					net.minecraft.util.Mth.floor(player.getZ() + walk.headingZ * GravewalkRules.STEP));
			if (!next.stops()) {
				player.setDeltaMovement(walk.headingX * GravewalkRules.STEP, GravewalkRules.climb(next.rise(), motion.y),
						walk.headingZ * GravewalkRules.STEP);
				walk.travelled += GravewalkRules.STEP;
				return true;
			}
		}
		walk.passed = true;
		player.setDeltaMovement(0.0D, Math.min(0.0D, motion.y), 0.0D);
		if (held && ticks < GravewalkRules.PASSAGE_END + GravewalkRules.LIE_MAX) return true;
		endClient(player);
		return false;
	}

	@Override
	public void declined(Player player, int readyInTicks) {
		if (clientWalk != null) endClient(player);
		clientReadyAt = player.tickCount + Math.max(0, readyInTicks);
	}

	private static void endClient(Player player) {
		clientWalk = null;
		GravewalkPassages.crawl(player, false);
	}

	/** The owner's client forgets its walk and its mirror of the cooldown (a world change, a review scene's reset). */
	public static void clearClient() {
		if (clientWalk != null && clientWalk.player != null) clientWalk.player.setForcedPose(null);
		clientWalk = null;
		clientReadyAt = 0;
		clientOwner = null;
	}

	private static BloodManipulation owner() {
		return ManipulationInit.getByName("gravewalk");
	}
}
