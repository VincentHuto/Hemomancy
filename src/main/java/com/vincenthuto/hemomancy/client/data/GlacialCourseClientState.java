package com.vincenthuto.hemomancy.client.data;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every Glacial Course this client sees (Congeatio's movement, blood moveset stage 3), read from the caster's keyed
 * {@code GLACIAL_COURSE} cue: when it began, whether it is sliding or paving, the last kick-off and the body it kicked,
 * when it ended, and the caster's last few foot positions for the track. The cue reaches every client near the caster,
 * the owner included, so the slide pose and the track read the same thing for a player and an onlooker.
 */
public final class GlacialCourseClientState {
	/** Foot positions kept for the track, one a tick. */
	private static final int TRACK = 12;
	/** How far ahead of the caster a kicked body is looked for. */
	private static final double KICK_REACH = 2.5D;
	/** How long an ended course is remembered for its fray. */
	private static final long FORGET_AFTER = 20L;

	/** One caster's course as the cues told it. */
	public static final class Run {
		private final long born;
		private long until;
		private int mode;
		private long kickAt = -1;
		private int kickBody = -1;
		private long endedAt = -1;
		private long sampledAt = -1;
		private final ArrayDeque<Vec3> feet = new ArrayDeque<>(TRACK);

		private Run(long born) {
			this.born = born;
		}

		/** The game tick the course's first cue arrived. */
		public long born() {
			return born;
		}

		/** The cue's count: {@link GlacialCourseMove#CUE_SLIDE}, {@code CUE_PAVING} or {@code CUE_KICK}. */
		public int mode() {
			return mode;
		}

		public boolean paving() {
			return mode == GlacialCourseMove.CUE_PAVING;
		}

		/** The game tick of the last kick-off, or -1. */
		public long kickAt() {
			return kickAt;
		}

		/** The entity id of the body last kicked off, or -1. */
		public int kickBody() {
			return kickBody;
		}

		/** The game tick the course ended, or -1 while it runs. */
		public long endedAt() {
			return endedAt;
		}

		/** The caster's last foot positions in the world, oldest first. */
		public List<Vec3> feet() {
			return new ArrayList<>(feet);
		}

		boolean live(long now) {
			return endedAt < 0 && now <= until;
		}
	}

	private static final Map<Integer, Run> RUNS = new HashMap<>();
	private static ClientLevel world;

	private GlacialCourseClientState() {
	}

	/** Takes a cue; anything but a caster's {@code GLACIAL_COURSE} is passed over. */
	public static void accept(ManipulationVisualPacket packet, ClientLevel level) {
		if (packet.form() != ManipulationVisuals.Form.GLACIAL_COURSE || packet.entityId() < 0 || level == null) return;
		reset(level);
		long now = level.getGameTime();
		Run run = RUNS.get(packet.entityId());
		if (packet.ticks() <= 0) {
			if (run != null && run.endedAt < 0) run.endedAt = now;
			return;
		}
		if (run == null || run.endedAt >= 0) {
			run = new Run(now);
			RUNS.put(packet.entityId(), run);
		}
		run.until = now + packet.ticks();
		run.mode = packet.count();
		if (packet.count() == GlacialCourseMove.CUE_KICK) {
			run.kickAt = now;
			run.kickBody = kicked(level, level.getEntity(packet.entityId()));
		}
		RUNS.entrySet().removeIf(entry -> entry.getValue().endedAt >= 0 && now - entry.getValue().endedAt > FORGET_AFTER);
	}

	/** The course of entity {@code id}, live or fraying, or null. */
	public static Run run(int id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.level != world) return null;
		return RUNS.get(id);
	}

	/** Whether {@code player} is sliding on a course now: the slide pose's question. */
	public static boolean sliding(Player player) {
		Run run = run(player.getId());
		return run != null && run.live(player.level().getGameTime());
	}

	/** Records {@code entity}'s feet once a game tick while its course runs, for the track. */
	public static void sample(Entity entity, long now) {
		Run run = run(entity.getId());
		if (run == null || run.sampledAt == now || run.endedAt >= 0) return;
		run.sampledAt = now;
		if (run.feet.size() >= TRACK) run.feet.removeFirst();
		run.feet.addLast(entity.position());
	}

	/** Forgets everything, so nothing outlives the world it was seen in. */
	public static void clear() {
		RUNS.clear();
		world = null;
	}

	private static void reset(ClientLevel level) {
		if (world != level) {
			RUNS.clear();
			world = level;
		}
	}

	/** The body a kick-off sprang from: the nearest living body ahead of the caster within reach, or -1. */
	private static int kicked(ClientLevel level, Entity caster) {
		if (caster == null) return -1;
		Vec3 motion = caster.getDeltaMovement();
		Vec3 ahead = new Vec3(motion.x, 0, motion.z);
		if (ahead.lengthSqr() < 1e-4) ahead = Vec3.directionFromRotation(0, caster.getYRot());
		Vec3 along = ahead.normalize();
		Vec3 at = caster.position();
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(KICK_REACH),
				body -> body != caster && body.isAlive())) {
			Vec3 to = body.position().subtract(at);
			double distance = to.length();
			if (to.dot(along) < -0.5 || distance > KICK_REACH) continue;
			if (distance < bestDistance) {
				bestDistance = distance;
				best = body;
			}
		}
		return best == null ? -1 : best.getId();
	}
}
