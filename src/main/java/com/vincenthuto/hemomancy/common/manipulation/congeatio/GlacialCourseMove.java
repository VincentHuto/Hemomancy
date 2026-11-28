package com.vincenthuto.hemomancy.common.manipulation.congeatio;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingRules;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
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
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The Glacial Course, Congeatio's movement key (blood moveset, stage 3; {@link GlacialCourseRules} holds its numbers).
 * The press, on ground or hopping off a bank over water, drops the caster into a slide that keeps its momentum and
 * steers toward the walking input; the water it crosses freezes, a body it passes takes a Rime level and a shove out of
 * the path, and a Set body is kicked off: it takes a blow and loses a level, and the slide is back at full speed with
 * the key ready again. Held with nothing for plain blood's latch in reach, the slide paves Frozen Cruor ahead over air
 * and water at the feet's level, a paid pulse at a time, free of blood on ice the course did not lay itself. A slide that
 * meets a wall yields the held key to plain blood, so it clings; a hold over a ledge in reach throws the tendon.
 *
 * <p>The owner's client carries the glide ({@link #predictPress}, {@link #predictTick}); the server pays, lays the ice
 * ahead of where it sees the feet (they arrive a round trip late), chills and kicks off, and tells the client only where
 * its result differs: a kick-off ({@link MoveService#push}), an end ({@link MoveService#stopGuess}). A dry press, which
 * slides slower than the client guessed, stops the client's guess at once and is carried by the server as an unguessed
 * course, its motion sent each tick, so dry lands softer in the slide as well as the kick. The
 * server's own run of the slide is a {@link MovesetTicks} ticker, {@code "congeatio.course"}.
 *
 * <p>Running courses and the key's cooldown are session maps, cleared through {@code TransientServerStateEvents}.
 */
public final class GlacialCourseMove implements MoveStrike {
	/** The server's run of a course, under this name in {@link MovesetTicks}. */
	public static final String TICKER = "congeatio.course";
	/** How long the course's keyed cue lives on the caster before a pulse refreshes it. */
	public static final int VISUAL_TICKS = 20;
	/** The cue's count: the slide, the paving hold, a kick-off. */
	public static final int CUE_SLIDE = 1, CUE_PAVING = 2, CUE_KICK = 3;

	private static final Map<UUID, Course> COURSES = new HashMap<>();
	/** Player to the game time the course may be pressed again. */
	private static final Map<UUID, Long> READY = new HashMap<>();

	/** The owner's client: the glide it carries now, and the tick its own mirror of the cooldown runs out. */
	private static Glide clientGlide;
	private static int clientReadyAt;
	private static Player clientOwner;

	/** The glide the owner's client carries: its heading and the speed it set last tick. */
	private static final class Glide {
		final Player player;
		Vec3 heading;
		double speed;
		/** The key was still down past the latch: the server took the hold (else it stopped this guess). */
		boolean latched;

		Glide(Player player, Vec3 heading, double speed) {
			this.player = player;
			this.heading = heading;
			this.speed = speed;
		}
	}

	/** One running course on the server. */
	private static final class Course implements MovesetTicks.Ticker {
		Vec3 heading;
		double speed;
		final double work;
		final boolean predicted;
		final int startLayY;
		Vec3 lastPos;
		int ticks;
		boolean held;
		int holdTicks;
		int pulses;
		int paidThrough = -1;
		boolean walled;
		boolean saidRefused;
		int airLaid;
		final Set<Long> laid = new HashSet<>();
		final Set<Integer> touched = new HashSet<>();
		final Set<Integer> kicked = new HashSet<>();

		Course(Vec3 heading, double work, boolean predicted, int startLayY, Vec3 at) {
			this.heading = heading;
			this.work = work;
			this.speed = GlacialCourseRules.IMPULSE * work;
			this.predicted = predicted;
			this.startLayY = startLayY;
			this.lastPos = at;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			return step(player, this);
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			COURSES.remove(player.getUUID(), this);
			if (why != MovesetTicks.End.LOGOUT) ManipulationVisuals.attached(player, ManipulationVisuals.Form.GLACIAL_COURSE, 0.0D, 0, 0);
		}
	}

	// ── The key, on the server ──

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		BloodManipulation owner = owner();
		if (!(player.level() instanceof ServerLevel level) || !Moveset.knows(player, owner) || !ready(player) || !footing(player)) {
			return false;
		}
		OptionalDouble paid = PulsePrice.pay(player, owner, GlacialCourseRules.pressPrice(onCruor(player)),
				GlacialCourseRules.GLIDE_TICKS, 1);
		if (paid.isEmpty()) return false;
		double work = Math.min(1.0D, paid.getAsDouble());
		// A dry press slides slower than the client guessed, and the client's glide keeps the faster of its own speed and
		// the body's, so a pushed correction alone would be lost: its guess is stopped and the server carries the slide.
		boolean guessed = predicted && work >= 1.0D;
		Course course = new Course(heading(player, direction), work, guessed,
				GlacialCourseRules.layY(player.getY(), Integer.MAX_VALUE), player.position());
		READY.put(player.getUUID(), level.getGameTime() + MovesetTuning.get().rushCooldownTicks());
		// The cooldown first: the stopped guess restamps the client's mirror of it.
		if (predicted && !guessed) MoveService.stopGuess(player);
		MoveService.push(player, velocity(player, course), !guessed);
		COURSES.put(player.getUUID(), course);
		MovesetTicks.start(player, TICKER, course);
		ManipulationCastSounds.play(level, player, owner);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GLACIAL_COURSE, GlacialCourseRules.IMPULSE * work,
				VISUAL_TICKS, CUE_SLIDE);
		return true;
	}

	/**
	 * The latch: the course paves only while its slide still runs and plain blood would take nothing. Otherwise the
	 * slide ends here (the client stops carrying it) and plain blood clings or throws the tendon. A first pulse that
	 * cannot be paid gives the key up the same way.
	 */
	@Override
	public boolean hold(ServerPlayer player) {
		Course course = COURSES.get(player.getUUID());
		boolean gliding = course != null && !course.held && !course.walled;
		if (!GlacialCourseRules.holdTakes(gliding, MoveService.plainLatch(player))) {
			if (course != null) end(player);
			return false;
		}
		course.held = true;
		course.holdTicks = 0;
		if (!payPulse(player, course)) {
			end(player);
			return false;
		}
		return true;
	}

	/** A paving slide that meets a wall, or touches a face it could cling to, hands the key to plain blood's latch. */
	@Override
	public boolean yields(ServerPlayer player) {
		Course course = COURSES.get(player.getUUID());
		return course != null && course.held && (course.walled || MoveService.plainLatch(player) == MoveRules.Latch.CLING);
	}

	/** One tick of the paving hold: a pulse every {@link GlacialCourseRules#PULSE_CADENCE}; an unpaid one ends it. */
	@Override
	public void tick(ServerPlayer player) {
		Course course = COURSES.get(player.getUUID());
		if (course == null || !course.held) return;
		if (++course.holdTicks % GlacialCourseRules.PULSE_CADENCE != 0) return;
		if (!payPulse(player, course)) end(player);
	}

	/** The key came up: the slide ends and the ground's own friction takes over (on laid ice it keeps sliding). */
	@Override
	public void release(ServerPlayer player) {
		if (COURSES.containsKey(player.getUUID())) MovesetTicks.stop(player, TICKER);
	}

	@Override
	public int readyIn(ServerPlayer player) {
		return cooling(player);
	}

	/** Ticks until the course may be pressed again; 0 when ready (a kick-off makes it ready at once). */
	public static int cooling(ServerPlayer player) {
		Long ready = READY.get(player.getUUID());
		return ready == null ? 0 : (int) Math.max(0L, ready - player.level().getGameTime());
	}

	// ── The key, on the owner's client ──

	/**
	 * Whether a press would slide now (the owner's decision, 2026-11-27), by {@link #press}'s and {@link #predictPress}'s
	 * rules: footing or open water under the feet ("in water" with the feet in it, "in the air" otherwise), the key's rest
	 * (the server's record, a client's mirror), and the press's blood.
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		if (!footing(player)) return MoveReadiness.not(player.isInWater() ? MoveReadiness.IN_WATER : MoveReadiness.IN_THE_AIR);
		long rest = player instanceof ServerPlayer server ? cooling(server)
				: player == clientOwner ? clientReadyAt - player.tickCount : 0L;
		return MoveReadiness.first(MoveReadiness.cooling(rest, MovesetTuning.get().rushCooldownTicks()),
				MoveReadiness.blood(player, GlacialCourseRules.pressPrice(onCruor(player))));
	}

	/** The client begins the slide itself when its own copy says the server will take it; otherwise the plain rush's guess. */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		if (player != clientOwner) {
			clientOwner = player;
			clientReadyAt = 0;
			clientGlide = null;
		}
		if (!Moveset.knows(player, owner()) || player.tickCount < clientReadyAt || !footing(player)) return Prediction.PLAIN;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive() || volume.getBloodVolume() < GlacialCourseRules.pressPrice(onCruor(player))) return Prediction.PLAIN;
		Vec3 heading = heading(player, direction);
		clientGlide = new Glide(player, heading, GlacialCourseRules.IMPULSE);
		clientReadyAt = player.tickCount + MovesetTuning.get().rushCooldownTicks();
		Vec3 motion = player.getDeltaMovement();
		player.setDeltaMovement(heading.x * GlacialCourseRules.IMPULSE, motion.y, heading.z * GlacialCourseRules.IMPULSE);
		return Prediction.SCHOOL;
	}

	/**
	 * One client tick of the guessed slide: the kept speed (or a faster one the server or a jump gave the body), turned
	 * toward the walking input, and while the key is held the paving floor. A wall or the end of the course ends it.
	 */
	@Override
	public boolean predictTick(Player player, int ticks, boolean held) {
		Glide glide = clientGlide;
		if (glide == null || glide.player != player) return false;
		if (held && ticks > MovesetTuning.get().latchDelayTicks()) glide.latched = true;
		// A taken hold let go ends the slide on the server (release); the guess ends with it.
		boolean letGo = glide.latched && !held;
		if (letGo || (ticks > 1 && player.horizontalCollision) || !GlacialCourseRules.continues(ticks, held)) {
			clientGlide = null;
			return false;
		}
		Vec3 motion = player.getDeltaMovement();
		double speed = GlacialCourseRules.nextSpeed(glide.speed, motion.horizontalDistance(), ticks, held);
		Vec3 input = ClingRules.intent(player.zza, player.xxa, player.getYRot());
		glide.heading = GlacialCourseRules.steer(glide.heading,
				input.lengthSqr() < GlacialCourseRules.MIN_INPUT * GlacialCourseRules.MIN_INPUT ? player.getLookAngle() : input);
		glide.speed = speed;
		player.setDeltaMovement(glide.heading.x * speed, motion.y, glide.heading.z * speed);
		return true;
	}

	@Override
	public void declined(Player player, int readyInTicks) {
		clientGlide = null;
		clientReadyAt = player.tickCount + Math.max(0, readyInTicks);
	}

	// ── The server's run of the slide ──

	/** One server tick of {@code course}: false when it is over. */
	private static boolean step(ServerPlayer player, Course course) {
		course.ticks++;
		Vec3 at = player.position();
		Vec3 observed = at.subtract(course.lastPos);
		course.lastPos = at;
		course.speed = GlacialCourseRules.nextSpeed(course.speed, 0.0D, course.ticks, course.held);
		if (!GlacialCourseRules.continues(course.ticks, course.held)) return false;
		if (!course.predicted) course.heading = GlacialCourseRules.steer(course.heading, player.getLookAngle());
		// The server makes the motion only for a course the client did not guess; else it keeps its own record in step.
		MoveService.push(player, velocity(player, course), !course.predicted);
		if (walled(player, course, observed)) {
			course.walled = true;
			// Held, the key yields to plain blood this same tick; unheld, the slide just stops.
			if (course.held) return true;
			MoveService.stopGuess(player);
			return false;
		}
		lay(player, course, observed, course.held && course.paidThrough >= course.ticks);
		pass(player, course);
		return true;
	}

	/** The ice ahead: every cell the box will cross over the lead, water always, air only while a paid pulse paves. */
	private static void lay(ServerPlayer player, Course course, Vec3 observed, boolean paving) {
		ServerLevel level = player.serverLevel();
		int y = GlacialCourseRules.layY(player.getY(), course.startLayY);
		for (long[] xz : GlacialCourseRules.crossed(player.position(), estimate(observed, course), lead(player, observed, course))) {
			BlockPos cell = new BlockPos((int) xz[0], y, (int) xz[1]);
			GlacialCourseRules.Cell kind = cell(level, cell);
			if (!GlacialCourseRules.mayLay(kind, paving)) continue;
			if (kind == GlacialCourseRules.Cell.AIR && !GlacialCourseRules.airAllowed(course.airLaid)) continue;
			if (TemporaryIceManager.placeFor(player, cell, BlockInit.frozen_cruor.get().defaultBlockState(), GlacialCourseRules.ICE_TICKS)) {
				course.laid.add(cell.asLong());
				if (kind == GlacialCourseRules.Cell.AIR) course.airLaid++;
			} else if (!course.saidRefused) {
				course.saidRefused = true;
				player.displayClientMessage(Component.translatable("message.hemomancy.glacial_course.refused")
						.withStyle(ChatFormatting.DARK_RED), true);
			}
		}
	}

	/** Bodies the box passes: a Set one is kicked off, any other takes a Rime level and a shove, each once a course. */
	private static void pass(ServerPlayer player, Course course) {
		ServerLevel level = player.serverLevel();
		BloodManipulation owner = owner();
		AABB reach = player.getBoundingBox().inflate(GlacialCourseRules.BODY_REACH);
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, reach,
				body -> body != player && body.isAlive() && ManipulationCombatHelper.canHarm(player, body))) {
			int levels = SchoolStates.levels(body, SchoolState.RIME);
			// A body this course has already passed is not a springboard for it, even once its pass has Set it.
			if (GlacialCourseRules.kicksOff(levels) && !course.touched.contains(body.getId()) && course.kicked.add(body.getId())) {
				kick(player, level, owner, course, body, levels);
			} else if (course.touched.add(body.getId())) {
				try (var cast = SchoolDamage.cast(owner, player, 1)) {
					SchoolStates.apply(player, body, SchoolState.RIME, GlacialCourseRules.RIME_TICKS, GlacialCourseRules.RIME_LEVELS);
				}
				Vec3 shove = GlacialCourseRules.shove(course.heading, body.position().subtract(player.position()));
				body.push(shove.x, 0.0D, shove.z);
				body.hurtMarked = true;
			}
		}
	}

	/** Off a Set body: it takes the blow and a level less, and the slide is back at full speed with the key ready. */
	private static void kick(ServerPlayer player, ServerLevel level, BloodManipulation owner, Course course, LivingEntity body, int levels) {
		float damage = (float) (GlacialCourseRules.KICK_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player) * course.work);
		try (var cast = SchoolDamage.cast(owner, player, 1)) {
			ManipulationCombatHelper.hurt(owner, player, body, level, damage, GlacialCourseRules.RIME_TICKS, GlacialCourseRules.RIME_LEVELS);
		}
		// The springboard spends a level, whatever the blow laid: it is no longer Set.
		SchoolStates.setLevels(body, SchoolState.RIME, GlacialCourseRules.afterKick(levels));
		body.push(course.heading.x * GlacialCourseRules.KICK_PUSH, GlacialCourseRules.KICK_LIFT, course.heading.z * GlacialCourseRules.KICK_PUSH);
		body.hurtMarked = true;
		course.touched.add(body.getId());
		course.speed = GlacialCourseRules.IMPULSE * course.work;
		MoveService.push(player, velocity(player, course), true);
		READY.remove(player.getUUID());
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GLACIAL_COURSE, course.speed, VISUAL_TICKS, CUE_KICK);
	}

	/**
	 * One paving pulse: free of blood on Frozen Cruor this course did not lay when it lays nothing new, else
	 * {@link GlacialCourseRules#PULSE_ML}. Paid, it covers the next pulse's ticks of laying.
	 */
	private static boolean payPulse(ServerPlayer player, Course course) {
		BlockPos under = under(player);
		boolean onCruor = player.level().getBlockState(under).is(BlockInit.frozen_cruor.get());
		boolean free = GlacialCourseRules.freePulse(onCruor, course.laid.contains(under.asLong()), laysNewCell(player, course));
		OptionalDouble paid = PulsePrice.pay(player, owner(), GlacialCourseRules.pulsePrice(free), GlacialCourseRules.PULSE_CADENCE,
				GlacialCourseRules.creditedUses(++course.pulses));
		if (paid.isEmpty()) return false;
		course.paidThrough = course.ticks + GlacialCourseRules.PULSE_CADENCE;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.GLACIAL_COURSE, course.speed, VISUAL_TICKS, CUE_PAVING);
		return true;
	}

	/** Whether paving on would lay a cell it has not laid: open air (within the cap) or water ahead at the feet's level. */
	private static boolean laysNewCell(ServerPlayer player, Course course) {
		ServerLevel level = player.serverLevel();
		int y = GlacialCourseRules.layY(player.getY(), course.startLayY);
		Vec3 velocity = course.heading.scale(Math.max(course.speed, GlacialCourseRules.FLOOR_SPEED));
		for (long[] xz : GlacialCourseRules.crossed(player.position(), velocity, lead(player, velocity, course))) {
			GlacialCourseRules.Cell kind = cell(level, new BlockPos((int) xz[0], y, (int) xz[1]));
			if (kind == GlacialCourseRules.Cell.WATER_SOURCE) return true;
			if (kind == GlacialCourseRules.Cell.AIR && GlacialCourseRules.airAllowed(course.airLaid)) return true;
		}
		return false;
	}

	/** The course ends for this player: its run stops and their client stops carrying it. */
	private static void end(ServerPlayer player) {
		MovesetTicks.stop(player, TICKER);
		MoveService.stopGuess(player);
	}

	// ── Readings ──

	/** Whether the slide is blocked ahead: a face the box cannot step up, along where it is going. */
	private static boolean walled(ServerPlayer player, Course course, Vec3 observed) {
		Vec3 along = estimate(observed, course);
		if (along.horizontalDistanceSqr() < 1.0E-6D) return false;
		Vec3 step = new Vec3(along.x, 0.0D, along.z).normalize().scale(GlacialCourseRules.WALL_PROBE);
		Level level = player.level();
		if (level.noCollision(player, player.getBoundingBox().move(step.x, 0.01D, step.z))) return false;
		return !level.noCollision(player, player.getBoundingBox().move(step.x, player.maxUpStep() + 0.01D, step.z));
	}

	/** Where the feet are going: what the server saw them do last tick, else the course's own heading and speed. */
	private static Vec3 estimate(Vec3 observed, Course course) {
		Vec3 flat = new Vec3(observed.x, 0.0D, observed.z);
		return flat.lengthSqr() >= GlacialCourseRules.MOVING * GlacialCourseRules.MOVING ? flat : course.heading.scale(course.speed);
	}

	private static double lead(ServerPlayer player, Vec3 observed, Course course) {
		return GlacialCourseRules.lead(estimate(observed, course).horizontalDistance(),
				player.connection == null ? 0 : player.connection.latency());
	}

	/** The course's velocity now: along its heading at its speed, the body's fall or jump left as it is. */
	private static Vec3 velocity(Player player, Course course) {
		return new Vec3(course.heading.x * course.speed, player.getDeltaMovement().y, course.heading.z * course.speed);
	}

	/** The slide's heading from the walking input, else the look laid flat, else the way the body faces. */
	private static Vec3 heading(Player player, Vec3 direction) {
		Vec3 heading = GlacialCourseRules.heading(direction, player.getLookAngle());
		return heading.lengthSqr() > 0.0D ? heading : GlacialCourseRules.heading(Vec3.directionFromRotation(0.0F, player.getYRot()), Vec3.ZERO);
	}

	/** Whether the press is the course's, read the same way on both sides. */
	private static boolean footing(Player player) {
		BlockPos feet = player.blockPosition();
		return GlacialCourseRules.takesPress(player.onGround(), player.isInWater(), player.level().getBlockState(feet).isAir(),
				waterSource(player.level().getBlockState(feet.below())));
	}

	private static boolean onCruor(Player player) {
		return player.level().getBlockState(under(player)).is(BlockInit.frozen_cruor.get());
	}

	/** The block the feet stand on. */
	private static BlockPos under(Player player) {
		return BlockPos.containing(player.getX(), player.getY() - 1.0E-3D, player.getZ());
	}

	private static GlacialCourseRules.Cell cell(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir()) return GlacialCourseRules.Cell.AIR;
		if (waterSource(state)) return GlacialCourseRules.Cell.WATER_SOURCE;
		if (state.getFluidState().is(FluidTags.LAVA)) return GlacialCourseRules.Cell.LAVA;
		return GlacialCourseRules.Cell.OTHER;
	}

	private static boolean waterSource(BlockState state) {
		return state.is(Blocks.WATER) && state.getFluidState().isSource();
	}

	private static boolean ready(ServerPlayer player) {
		return cooling(player) == 0;
	}

	private static BloodManipulation owner() {
		return ManipulationInit.getByName("glacial_course");
	}

	// ── Queries ──

	/** Whether a course runs for {@code player} on the server now. */
	public static boolean running(Player player) {
		return COURSES.containsKey(player.getUUID());
	}

	/** Whether {@code player}'s running course is paving (its hold taken). */
	public static boolean paving(Player player) {
		Course course = COURSES.get(player.getUUID());
		return course != null && course.held;
	}

	/** Cells {@code player}'s running course has laid, as packed positions. For tests. */
	public static Set<Long> laid(Player player) {
		Course course = COURSES.get(player.getUUID());
		return course == null ? Set.of() : Set.copyOf(course.laid);
	}

	// ── Session state ──

	public static void clearSessionState() {
		COURSES.clear();
		READY.clear();
	}

	public static void logout(Player player) {
		COURSES.remove(player.getUUID());
		READY.remove(player.getUUID());
	}

	/** The owner's client forgets its glide and its mirror of the cooldown (a world change, a review scene's reset). */
	public static void clearClient() {
		clientGlide = null;
		clientReadyAt = 0;
		clientOwner = null;
	}
}
