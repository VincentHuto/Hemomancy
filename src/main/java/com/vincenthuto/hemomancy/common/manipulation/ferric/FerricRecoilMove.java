package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingSurface;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.OptionalDouble;

/**
 * Ferric Recoil, Ferric's school movement (blood moveset, stage 3), on its own memory's kit. It takes the movement key's
 * press only; the hold still latches plain blood's cling or tendon. The server decides ({@link FerricRecoilRules}): a
 * needled body in the crosshair is shoved off and the caster with it, one needle spent; a sturdy face the body does not
 * touch is kicked off (a bank along a wall the caster runs at, the air brake off a floor, a dive off a ceiling). With
 * nothing to push off the press is plain blood's rush. All motion goes through {@link MoveService#push}.
 *
 * <p>The owner's client guesses only a kick, and only with no body in its crosshair ({@link #predictPress}); a shove's
 * motion, both bodies', comes from the server. Its cooldown is its own ({@link FerricCooldowns}); the client keeps a
 * mirror of it, restamped when the server declines a guess.
 */
public final class FerricRecoilMove implements MoveStrike {
	/** The memory that owns and pays the press. */
	public static final String OWNER = "ferric_recoil";

	/** The owner's client's own cooldown mirror, by game time. Only the local player is ever guessed for. */
	private static long clientReadyAt;

	/**
	 * What a press would do now, read from the level on either side: the kind, the shoved body, where the push lands,
	 * the face's outward normal and the push's strength before a dry pulse.
	 */
	public record Read(FerricRecoilRules.Kind kind, @Nullable LivingEntity body, Vec3 contact, Vec3 normal, double strength,
			@Nullable Direction face) {
		static final Read NONE = new Read(FerricRecoilRules.Kind.NONE, null, Vec3.ZERO, Vec3.ZERO, 0.0D, null);
	}

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		if (!FerricCooldowns.ready(player, FerricCooldowns.RECOIL)) return false;
		Read read = read(player, true);
		if (read.kind() == FerricRecoilRules.Kind.NONE) return false;
		BloodManipulation owner = ManipulationInit.getByName(OWNER);
		if (owner == null) return false;
		OptionalDouble work = PulsePrice.pay(player, owner, FerricRecoilRules.PRICE, 1);
		// Unpaid: the pulse said why, and plain blood's rush may still answer the same press.
		if (work.isEmpty()) return false;
		FerricCooldowns.start(player, FerricCooldowns.RECOIL, FerricRecoilRules.COOLDOWN_TICKS);
		double scale = FerricRecoilRules.dry(work.getAsDouble());
		// The client guessed a kick at full strength; anything else the server makes, it tells.
		boolean tell = !predicted || scale < 1.0D || read.kind() == FerricRecoilRules.Kind.SHOVE;
		apply(player, read, scale, tell);
		// The press is the cast: its event, as the plain rush plays Blood Rush's (the R cast sounds from the cast path).
		ManipulationCastSounds.play(player.level(), player, owner);
		return true;
	}

	/** The hold stays plain blood's: a cling on a touched face, a tendon to an aimed one. */
	@Override
	public boolean hold(ServerPlayer player) {
		return false;
	}

	@Override
	public int readyIn(ServerPlayer player) {
		return FerricCooldowns.readyIn(player, FerricCooldowns.RECOIL);
	}

	/**
	 * The owner's client: a kick it reads the same way the server will is begun here; a body in the crosshair is left
	 * to the server (a shove's motion is the server's to send); anything else is plain blood's rush.
	 */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		long now = player.level().getGameTime();
		if (now < clientReadyAt) return Prediction.PLAIN;
		if (bodyInCrosshair(player)) return Prediction.NONE;
		Read read = read(player, false);
		if (read.kind() == FerricRecoilRules.Kind.NONE || read.kind() == FerricRecoilRules.Kind.SHOVE) return Prediction.PLAIN;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive() || volume.getBloodVolume() < FerricRecoilRules.PRICE) return Prediction.PLAIN;
		player.setDeltaMovement(kick(player, read, 1.0D));
		if (read.kind() == FerricRecoilRules.Kind.FLOOR) player.resetFallDistance();
		clientReadyAt = now + FerricRecoilRules.COOLDOWN_TICKS;
		return Prediction.SCHOOL;
	}

	/**
	 * Whether a press would push off something now (the owner's decision, 2026-11-27), by {@link #read}: a needled body in
	 * the crosshair or a sturdy face to kick ("nothing to push" otherwise, when the plain rush answers); then Recoil's
	 * rest (the server's record, a client's mirror) and its blood. A client reads a body's needles from the synced school
	 * state, as the shove's own read does on the server.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		boolean client = player.level().isClientSide;
		boolean pushes = read(player, !client).kind() != FerricRecoilRules.Kind.NONE
				|| client && inCrosshair(player).anyMatch(LodgedNeedles::needled);
		if (!pushes) return MoveReadiness.not(NOTHING_TO_PUSH);
		long rest = client ? clientReadyAt - player.level().getGameTime() : FerricCooldowns.readyIn(player, FerricCooldowns.RECOIL);
		return MoveReadiness.first(MoveReadiness.cooling(rest, FerricRecoilRules.COOLDOWN_TICKS),
				MoveReadiness.blood(player, FerricRecoilRules.PRICE));
	}

	/** The HUD's reason when nothing in reach takes the push. */
	public static final String NOTHING_TO_PUSH = "nothing_to_push";

	/** The kick is one impulse: nothing is carried after the press. */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		return false;
	}

	@Override
	public void declined(Player player, int readyInTicks) {
		clientReadyAt = player.level().getGameTime() + Math.max(0, readyInTicks);
	}

	/** The owner's client forgets its mirror of the cooldown (a world change, a review scene's reset). */
	public static void clearClient() {
		clientReadyAt = 0;
	}

	// ── The read ──

	/**
	 * What a press would do for {@code player} now. On the server ({@code shoves}) a needled body the caster may harm in
	 * the crosshair comes first; the client never reads a shove.
	 */
	public static Read read(Player player, boolean shoves) {
		LivingEntity body = shoves ? needledBodyInCrosshair(player) : null;
		if (body != null) {
			return new Read(FerricRecoilRules.Kind.SHOVE, body, body.getBoundingBox().getCenter(), Vec3.ZERO, 1.0D, null);
		}
		Level level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getLookAngle().scale(FerricRecoilRules.KICK_RANGE));
		BlockHitResult hit = level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		if (hit.getType() != HitResult.Type.BLOCK) return Read.NONE;
		BlockPos pos = hit.getBlockPos();
		Direction face = hit.getDirection();
		if (!kickable(level, pos, face)) return Read.NONE;
		FerricRecoilRules.Face kind = face == Direction.UP ? FerricRecoilRules.Face.FLOOR
				: face == Direction.DOWN ? FerricRecoilRules.Face.CEILING : FerricRecoilRules.Face.WALL;
		Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
		FerricRecoilRules.Kind decided = FerricRecoilRules.decide(false, kind, ClingSurface.touching(player, pos, face),
				!player.onGround(), FerricRecoilRules.speedInto(motion(player), normal));
		if (decided == FerricRecoilRules.Kind.NONE) return Read.NONE;
		double strength = FerricRecoilRules.strength(hit.getLocation().distanceTo(eye));
		return new Read(decided, null, hit.getLocation(), normal, strength, face);
	}

	/** A face a kick may push off: sturdy, and not leaves (water, panes and the like are never sturdy). */
	private static boolean kickable(Level level, BlockPos pos, Direction face) {
		if (!level.isLoaded(pos)) return false;
		BlockState state = level.getBlockState(pos);
		return !state.is(BlockTags.LEAVES) && state.isFaceSturdy(level, pos, face);
	}

	/**
	 * The body's motion this tick. A client reads its own velocity; the server, which does not move its players, reads
	 * the movement the client last reported, how far the body came since the tick began, or the velocity it was given,
	 * whichever runs fastest along the ground.
	 */
	private static Vec3 motion(Player player) {
		Vec3 velocity = player.getDeltaMovement();
		if (player.level().isClientSide) return velocity;
		Vec3 fastest = velocity;
		Vec3 moved = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
		if (moved.horizontalDistanceSqr() > fastest.horizontalDistanceSqr()) fastest = moved;
		Vec3 known = player.getKnownMovement();
		if (known.horizontalDistanceSqr() > fastest.horizontalDistanceSqr()) fastest = known;
		return fastest;
	}

	/** The nearest needled body {@code player} may harm and sees within the shove's cone and reach. */
	@Nullable
	private static LivingEntity needledBodyInCrosshair(Player player) {
		return inCrosshair(player).filter(body -> ManipulationCombatHelper.canHarm(player, body) && LodgedNeedles.needled(body))
				.min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
	}

	/** Whether any creature stands in the crosshair within the shove's reach: the client then leaves the press to the server. */
	private static boolean bodyInCrosshair(Player player) {
		return inCrosshair(player).findAny().isPresent();
	}

	private static java.util.stream.Stream<LivingEntity> inCrosshair(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		return player.level().getEntitiesOfClass(LivingEntity.class,
						player.getBoundingBox().inflate(FerricRecoilRules.SHOVE_RANGE), body -> body != player && body.isAlive())
				.stream().filter(body -> {
					Vec3 to = body.getBoundingBox().getCenter().subtract(eye);
					double distance = to.length();
					return distance <= FerricRecoilRules.SHOVE_RANGE + body.getBbWidth() * 0.5D
							&& (distance < 1.0E-4D || look.dot(to.scale(1.0D / distance)) >= FerricRecoilRules.SHOVE_CONE)
							&& player.level().clip(new ClipContext(eye, body.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
									ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
				});
	}

	// ── The push ──

	/** The caster's velocity after a kick read as {@code read}, at {@code scale} of its strength. */
	static Vec3 kick(Player player, Read read, double scale) {
		double strength = read.strength() * scale;
		Vec3 velocity = motion(player);
		return switch (read.kind()) {
			case WALL -> FerricRecoilRules.bank(velocity, read.normal(), strength);
			case FLOOR -> FerricRecoilRules.brake(velocity, strength);
			case CEILING -> FerricRecoilRules.dive(velocity, strength);
			default -> velocity;
		};
	}

	/**
	 * Applies a read the server has paid for: the caster's motion through {@link MoveService#push} (told to the owner's
	 * client when {@code tell}), and for a shove the body's, with one of its needles spent. Shows the push's print.
	 */
	static void apply(ServerPlayer player, Read read, double scale, boolean tell) {
		if (read.kind() == FerricRecoilRules.Kind.SHOVE && read.body() != null) {
			LivingEntity body = read.body();
			Vec3 look = player.getLookAngle();
			MoveService.push(player, FerricRecoilRules.shoveCaster(look, scale), true);
			double resistance = body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
			body.setDeltaMovement(body.getDeltaMovement().add(FerricRecoilRules.shoveBody(look, LodgedNeedles.count(body), resistance, scale)));
			body.hasImpulse = true;
			body.hurtMarked = true;
			LodgedNeedles.spend(body, 1);
		} else {
			MoveService.push(player, kick(player, read, scale), tell);
			if (read.kind() == FerricRecoilRules.Kind.FLOOR) player.resetFallDistance();
		}
		if (player.level() instanceof ServerLevel level) {
			// Radius: the kind (1 shove, 2 wall, 3 floor, 4 ceiling); count: the shoved body's id, else the face's 3D data value.
			int count = read.body() != null ? read.body().getId() : read.face() == null ? -1 : read.face().get3DDataValue();
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.FERRIC_RECOIL, read.contact(), player.position(),
					read.kind().ordinal(), FerricRecoilRules.FRAY_END, count);
		}
	}
}
