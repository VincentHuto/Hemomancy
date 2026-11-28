package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.GravewalkPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The walks under the ground (blood moveset, stage 3; every number is {@link GravewalkRules}'). A walk is its own
 * server work, a {@link MovesetTicks} ticker ({@code "mortem.gravewalk"}), so it ends whatever the key does: a release
 * or a dropped Staff mid-passage changes nothing but whether the walker lies under at its end. It sinks, carries the
 * walker along the ground at a crawl, steering toward the look, laying Necrosis on whatever it passes under; at the end
 * of its length (or a wall, a drop, water, soft ground) the walker lies under while the key is held, paying a little
 * each half second, then rises: whatever stands round the exit takes a direct Mortem hit that grows with how long they
 * lay, Necrosis and a lift.
 *
 * <p>While it sinks and passes, the walker is sheltered: every blow that does not bypass invulnerability is cancelled
 * before it lands (no knockback, no grace ticks, nothing laid). Until the rise, no creature but a boss sees them: those
 * that had them as a target forget it ({@link ManipulationCombatHelper#untarget}) and none may take them again. Lying
 * under is hittable. The owner's client carries the walker's own motion ({@link GravewalkStrike}); the server owns the
 * price, the shelter and the end, and puts back a walker carried too far.
 *
 * <p>The walks and the key's cooldown are session maps, cleared through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class GravewalkPassages {
	/** A walk's run, under this name in {@link MovesetTicks}. */
	public static final String TICKER = "mortem.gravewalk";
	/** The walk's keyed cue: its count, the sink and passage or lying. */
	public static final int CUE_UNDER = 1, CUE_LYING = 2;
	/** How long the rise's burst lives. */
	public static final int RISE_CUE_TICKS = 20;

	private static final Map<UUID, Walk> WALKS = new HashMap<>();
	/** Player to the game tick their last walk was pressed. */
	private static final Map<UUID, Long> PRESSED = new HashMap<>();
	/** A client's mirror: the entity ids of walkers its server last said are under the ground. */
	private static final Set<Integer> CLIENT_UNDER = java.util.concurrent.ConcurrentHashMap.newKeySet();

	private GravewalkPassages() {
	}

	/** One walk. */
	private static final class Walk implements MovesetTicks.Ticker {
		final long startTick;
		final Vec3 start;
		final double work;
		final boolean dry;
		final boolean predicted;
		/** Whether the key's hold may keep the walker lying under (the R cast's walk holds nothing). */
		final boolean holdable;
		double headingX, headingZ;
		GravewalkRules.Phase phase = GravewalkRules.Phase.SINK;
		int tick;
		double travelled;
		boolean held;
		int lain;
		int rising;
		Vec3 lastGood;
		final Set<Integer> passed = new HashSet<>();

		Walk(long startTick, Vec3 start, double headingX, double headingZ, double work, boolean predicted, boolean holdable) {
			this.startTick = startTick;
			this.start = start;
			this.headingX = headingX;
			this.headingZ = headingZ;
			this.work = work;
			this.dry = work < 1.0D - 1.0E-6D;
			this.predicted = predicted;
			this.holdable = holdable;
			this.lastGood = start;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			return step(player, this);
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			finish(player, this, why);
		}
	}

	// ── Starting ──

	/**
	 * Starts a walk for {@code player} along {@code heading} (laid flat), the press paid at {@code work}: the body drops
	 * into the crawl and stops. {@code predicted} when the owner's client already carries it; {@code holdable} when the
	 * key's hold may keep the walker lying under. The key's cooldown starts here.
	 */
	static void start(ServerPlayer player, Vec3 heading, double work, boolean predicted, boolean holdable) {
		Vec3 flat = flat(heading, player);
		long now = player.level().getGameTime();
		Walk walk = new Walk(now, player.position(), flat.x, flat.z, Math.min(1.0D, Math.max(0.0D, work)), predicted, holdable);
		PRESSED.put(player.getUUID(), now);
		WALKS.put(player.getUUID(), walk);
		MovesetTicks.start(player, TICKER, walk);
		crawl(player, true);
		MoveService.push(player, new Vec3(0.0D, Math.min(0.0D, player.getDeltaMovement().y), 0.0D), !predicted);
		announce(player, walk);
		cue(player, walk);
	}

	// ── The key's hold ──

	/** The key latched: a walk still sinking or passing takes the hold, so the walker lies under at its end. */
	static boolean hold(ServerPlayer player) {
		Walk walk = WALKS.get(player.getUUID());
		if (walk == null || !walk.holdable
				|| (walk.phase != GravewalkRules.Phase.SINK && walk.phase != GravewalkRules.Phase.PASSAGE)) return false;
		walk.held = true;
		return true;
	}

	/** The key came up or the hold was ended for it (a dropped Staff): the walk goes on, and only rises at its end. */
	static void release(ServerPlayer player) {
		Walk walk = WALKS.get(player.getUUID());
		if (walk != null) walk.held = false;
	}

	// ── Each tick ──

	private static boolean step(ServerPlayer player, Walk walk) {
		walk.tick++;
		player.fallDistance = 0.0F;
		switch (walk.phase) {
			case SINK -> {
				if (walk.tick >= GravewalkRules.SINK_END) {
					walk.phase = GravewalkRules.Phase.PASSAGE;
					announce(player, walk);
					pass(player, walk);
				} else {
					MoveService.push(player, new Vec3(0.0D, Math.min(0.0D, player.getDeltaMovement().y), 0.0D), !walk.predicted);
				}
			}
			case PASSAGE -> pass(player, walk);
			case LYING -> lie(player, walk);
			case RISING -> {
				if (++walk.rising >= GravewalkRules.RISE_TICKS) return false;
			}
			case DONE -> {
				return false;
			}
		}
		if (GravewalkRules.unseen(walk.phase, walk.tick)) forget(player);
		if (walk.phase != GravewalkRules.Phase.RISING) keepNear(player, walk);
		return walk.phase != GravewalkRules.Phase.DONE;
	}

	/** One tick of the passage: a step along the ground, or its end. */
	private static void pass(ServerPlayer player, Walk walk) {
		if (walk.tick >= GravewalkRules.PASSAGE_END || GravewalkRules.walked(walk.travelled, walk.dry)) {
			endPassage(player, walk);
			return;
		}
		Vec3 look = player.getLookAngle();
		double[] heading = GravewalkRules.steer(new double[] { walk.headingX, walk.headingZ }, new double[] { look.x, look.z });
		walk.headingX = heading[0];
		walk.headingZ = heading[1];
		GravewalkRules.Step next = nextStep(player, walk.headingX, walk.headingZ);
		if (next.stops()) {
			endPassage(player, walk);
			return;
		}
		double stride = GravewalkRules.stepLength(walk.travelled, walk.dry);
		MoveService.push(player, new Vec3(walk.headingX * stride,
				GravewalkRules.climb(next.rise(), player.getDeltaMovement().y), walk.headingZ * stride), !walk.predicted);
		walk.travelled += stride;
		fromBelow(player, walk);
	}

	/** The passage is over: the walker lies under while the key is held, else rises now. */
	private static void endPassage(ServerPlayer player, Walk walk) {
		MoveService.push(player, new Vec3(0.0D, Math.min(0.0D, player.getDeltaMovement().y), 0.0D), !walk.predicted);
		if (walk.holdable && GravewalkRules.liesUnder(walk.held, walk.dry)) {
			walk.phase = GravewalkRules.Phase.LYING;
			walk.lain = 0;
			announce(player, walk);
			cue(player, walk);
			lie(player, walk);
			return;
		}
		rise(player, walk);
	}

	/** One tick lying under: a pulse when one falls due (unpaid: the walker rises), and the rise once let go or at its cap. */
	private static void lie(ServerPlayer player, Walk walk) {
		if (GravewalkRules.risesFromLying(walk.held, walk.lain)) {
			rise(player, walk);
			return;
		}
		if (GravewalkRules.lyingPulseDue(walk.lain)) {
			OptionalDouble paid = PulsePrice.pay(player, owner(), GravewalkRules.LIE_ML, GravewalkRules.LIE_CADENCE, 0);
			if (paid.isEmpty()) {
				rise(player, walk);
				return;
			}
		}
		walk.lain++;
	}

	/**
	 * The rise: the walker stands, the shelter and the hiding end, and whatever stands round the exit takes the rise's
	 * hit, Necrosis and a lift.
	 */
	private static void rise(ServerPlayer player, Walk walk) {
		walk.phase = GravewalkRules.Phase.RISING;
		walk.rising = 0;
		crawl(player, false);
		if (walk.predicted) MoveService.stopGuess(player);
		ServerLevel level = player.serverLevel();
		BloodManipulation owner = owner();
		float damage = (float) (GravewalkRules.riseDamage(walk.lain) * SkillPointHelper.getCrimsonMasteryMultiplier(player)
				* walk.work);
		Vec3 exit = player.position();
		try (var cast = SchoolDamage.cast(owner, player, 1.0F)) {
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(exit, exit).inflate(GravewalkRules.RISE_REACH + 1.0D),
					body -> body != player && body.isAlive() && body.position().distanceTo(exit) <= GravewalkRules.RISE_REACH
							&& ManipulationCombatHelper.canHarm(player, body))) {
				body.invulnerableTime = 0;
				ManipulationCombatHelper.hurt(owner, player, body, level, damage, GravewalkRules.RISE_NECROSIS, 1);
				if (!body.isAlive()) continue;
				SchoolStates.apply(player, body, SchoolState.NECROSIS, GravewalkRules.RISE_NECROSIS);
				body.push(0.0D, GravewalkRules.RISE_LIFT, 0.0D);
				body.hurtMarked = true;
			}
		}
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GRAVEWALK, 0.0D, 0, 0);
		Vec3 look = new Vec3(walk.headingX, 0.0D, walk.headingZ);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.GRAVE_RISE, exit, exit.add(look), GravewalkRules.RISE_REACH,
				RISE_CUE_TICKS, walk.lain);
		announce(player, walk);
	}

	/** Necrosis from below on every body the passage goes under, once a walk. */
	private static void fromBelow(ServerPlayer player, Walk walk) {
		AABB reach = player.getBoundingBox().inflate(GravewalkRules.PATH_REACH);
		for (LivingEntity body : player.level().getEntitiesOfClass(LivingEntity.class, reach,
				body -> body != player && body.isAlive() && ManipulationCombatHelper.canHarm(player, body))) {
			if (walk.passed.add(body.getId())) SchoolStates.apply(player, body, SchoolState.NECROSIS, GravewalkRules.PATH_NECROSIS);
		}
	}

	/** Every creature but a boss that had the walker as its target forgets them. */
	private static void forget(ServerPlayer player) {
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(GravewalkRules.UNSEEN_RANGE),
				mob -> mob.getTarget() == player && !HemoEntityPredicates.isBoss(mob))) {
			ManipulationCombatHelper.untarget(mob);
		}
	}

	/** A walker the client carried too far from the start is put back where the server last saw them in reach. */
	private static void keepNear(ServerPlayer player, Walk walk) {
		Vec3 at = player.position();
		if (GravewalkRules.drifted(Math.hypot(at.x - walk.start.x, at.z - walk.start.z))) {
			MoveService.place(player, walk.lastGood);
		} else {
			walk.lastGood = at;
		}
	}

	/** The walk ends for any reason: the crawl lets go; a death, a logout or a change of world ends it with no rise. */
	private static void finish(ServerPlayer player, Walk walk, MovesetTicks.End why) {
		WALKS.remove(player.getUUID(), walk);
		boolean rose = walk.phase == GravewalkRules.Phase.RISING;
		walk.phase = GravewalkRules.Phase.DONE;
		crawl(player, false);
		if (why == MovesetTicks.End.LOGOUT) return;
		if (!rose) ManipulationVisuals.attached(player, ManipulationVisuals.Form.GRAVEWALK, 0.0D, 0, 0);
		announce(player, walk);
	}

	// ── The ground and the body ──

	/** The next step along {@code headingX}, {@code headingZ} from where the feet stand now. */
	private static GravewalkRules.Step nextStep(Player player, double headingX, double headingZ) {
		BlockPos feet = feet(player);
		Vec3 ahead = player.position().add(headingX * GravewalkRules.STEP, 0.0D, headingZ * GravewalkRules.STEP);
		return GravewalkRules.next(ground(player.level()), feet.getX(), feet.getY(), feet.getZ(),
				net.minecraft.util.Mth.floor(ahead.x), net.minecraft.util.Mth.floor(ahead.z));
	}

	/** The ground as the passage reads it: open, sturdy-topped, soft (leaves, a slab) or fluid. Safe on both sides. */
	static GravewalkRules.Ground ground(Level level) {
		return (x, y, z) -> {
			BlockPos pos = new BlockPos(x, y, z);
			BlockState state = level.getBlockState(pos);
			if (!state.getFluidState().isEmpty()) return GravewalkRules.Cell.FLUID;
			if (state.getCollisionShape(level, pos).isEmpty()) return GravewalkRules.Cell.OPEN;
			if (state.is(BlockTags.LEAVES)) return GravewalkRules.Cell.SOFT;
			return state.isFaceSturdy(level, pos, Direction.UP) ? GravewalkRules.Cell.SOLID : GravewalkRules.Cell.SOFT;
		};
	}

	/** The block the feet stand in. */
	static BlockPos feet(Player player) {
		return BlockPos.containing(player.getX(), player.getY() + 1.0E-3D, player.getZ());
	}

	/** Whether the ground under the feet takes a walk: a sturdy top, not leaves, not fluid. Safe on both sides. */
	static boolean sturdyFooting(Player player) {
		BlockPos under = feet(player).below();
		return ground(player.level()).at(under.getX(), under.getY(), under.getZ()) == GravewalkRules.Cell.SOLID;
	}

	/** {@code heading} laid flat and made whole; the way the body faces when it has no length. */
	static Vec3 flat(Vec3 heading, Player player) {
		Vec3 flat = heading == null ? Vec3.ZERO : new Vec3(heading.x, 0.0D, heading.z);
		if (flat.lengthSqr() < 1.0E-6D) {
			Vec3 look = player.getLookAngle();
			flat = new Vec3(look.x, 0.0D, look.z);
		}
		if (flat.lengthSqr() < 1.0E-6D) flat = Vec3.directionFromRotation(0.0F, player.getYRot());
		return flat.normalize();
	}

	/** The crawl: the body held low (one block high), so it passes a one-high gap. */
	static void crawl(Player player, boolean down) {
		player.setForcedPose(down ? Pose.SWIMMING : null);
		if (down) player.setPose(Pose.SWIMMING);
	}

	// ── What the client is told ──

	/** The walker and everyone tracking them learn the walk's phase. */
	private static void announce(ServerPlayer player, Walk walk) {
		PacketHandler.sendTracking(player, new GravewalkPacket(player.getId(), walk.phase.ordinal(), walk.startTick,
				(float) walk.headingX, (float) walk.headingZ));
	}

	/**
	 * The walk's keyed cue on the walker: {@code to} where the passage would end, radius the walk's length, count
	 * {@link #CUE_UNDER} or {@link #CUE_LYING}; retired at the rise, which sends {@code GRAVE_RISE} at the exit.
	 */
	private static void cue(ServerPlayer player, Walk walk) {
		double length = GravewalkRules.length(walk.dry);
		Vec3 to = walk.start.add(walk.headingX * length, 0.0D, walk.headingZ * length);
		int ticks = walk.phase == GravewalkRules.Phase.LYING ? GravewalkRules.LIE_MAX + GravewalkRules.RISE_TICKS
				: GravewalkRules.PASSAGE_END + GravewalkRules.RISE_TICKS;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GRAVEWALK, to, length, ticks,
				walk.phase == GravewalkRules.Phase.LYING ? CUE_LYING : CUE_UNDER);
	}

	// ── The shelter and the hiding ──

	/** Sinking or passing, the walker is out of reach: a blow that does not bypass invulnerability never lands. */
	@SubscribeEvent
	public static void incomingDamage(LivingIncomingDamageEvent event) {
		if (event.getEntity() instanceof Player player && sheltered(player)
				&& !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			event.setCanceled(true);
		}
	}

	/** Until the rise no creature but a boss may take the walker as its target. */
	@SubscribeEvent
	public static void changeTarget(LivingChangeTargetEvent event) {
		if (event.getNewAboutToBeSetTarget() instanceof Player player && unseen(player)
				&& !HemoEntityPredicates.isBoss(event.getEntity())) {
			event.setNewAboutToBeSetTarget(null);
		}
	}

	// ── Queries ──

	@Nullable
	private static Walk walk(@Nullable Entity entity) {
		return entity instanceof Player player && !player.level().isClientSide ? WALKS.get(player.getUUID()) : null;
	}

	/** Whether {@code entity} is sheltered now: a walker sinking or passing. */
	public static boolean sheltered(@Nullable Entity entity) {
		Walk walk = walk(entity);
		return walk != null && GravewalkRules.sheltered(walk.phase, walk.tick);
	}

	/** Whether creatures stop seeing {@code entity} now: a walker under the ground, before the rise. */
	public static boolean unseen(@Nullable Entity entity) {
		Walk walk = walk(entity);
		return walk != null && GravewalkRules.unseen(walk.phase, walk.tick);
	}

	/**
	 * Whether {@code entity} is under the ground now (sinking, passing or lying), so bodies do not push it. On a client it
	 * is answered from what the server last sent ({@link #mirror}).
	 */
	public static boolean under(@Nullable Entity entity) {
		if (entity == null) return false;
		if (entity.level().isClientSide) return CLIENT_UNDER.contains(entity.getId());
		Walk walk = walk(entity);
		return walk != null && underPhase(walk.phase);
	}

	private static boolean underPhase(GravewalkRules.Phase phase) {
		return phase == GravewalkRules.Phase.SINK || phase == GravewalkRules.Phase.PASSAGE || phase == GravewalkRules.Phase.LYING;
	}

	/** A client: the walker {@code entityId} is now in {@code phase} (an ordinal of {@link GravewalkRules.Phase}). */
	public static void mirror(int entityId, int phase) {
		GravewalkRules.Phase[] phases = GravewalkRules.Phase.values();
		if (phase >= 0 && phase < phases.length && underPhase(phases[phase])) CLIENT_UNDER.add(entityId);
		else CLIENT_UNDER.remove(entityId);
	}

	/** A client forgets its mirror (a world change). */
	public static void clearClient() {
		CLIENT_UNDER.clear();
	}

	/** Whether a walk runs for {@code player} on the server now. */
	public static boolean walking(Player player) {
		return WALKS.containsKey(player.getUUID());
	}

	/** The phase of {@code player}'s walk, or {@code DONE} with none. */
	public static GravewalkRules.Phase phase(Player player) {
		Walk walk = WALKS.get(player.getUUID());
		return walk == null ? GravewalkRules.Phase.DONE : walk.phase;
	}

	/** Ticks {@code player}'s walk has lain under, or 0. For tests. */
	public static int lain(Player player) {
		Walk walk = WALKS.get(player.getUUID());
		return walk == null ? 0 : walk.lain;
	}

	/** How far {@code player}'s walk has carried, or 0. For tests. */
	public static double travelled(Player player) {
		Walk walk = WALKS.get(player.getUUID());
		return walk == null ? 0.0D : walk.travelled;
	}

	/** Ticks until the key takes another walk; 0 when ready. */
	static int readyIn(ServerPlayer player) {
		Long pressed = PRESSED.get(player.getUUID());
		if (pressed == null) return 0;
		return (int) Math.max(0L, pressed + GravewalkRules.COOLDOWN - player.level().getGameTime());
	}

	static boolean ready(ServerPlayer player) {
		return readyIn(player) == 0;
	}

	private static BloodManipulation owner() {
		return ManipulationInit.getByName("gravewalk");
	}

	// ── Session state ──

	public static void clearSessionState() {
		WALKS.clear();
		PRESSED.clear();
	}

	public static void logout(Player player) {
		WALKS.remove(player.getUUID());
		PRESSED.remove(player.getUUID());
	}
}
