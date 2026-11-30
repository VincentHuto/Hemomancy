package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronSpike;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricConstructShapes.Kind;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandSculpting;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;

/**
 * The Magnetism family's heavy in the weapon grip (blood moveset, stage 3), one loadout entry on Sanguine Magnetism: it
 * moves needled bodies, and its run is a road through their iron. Blood Shot's hold shape: the hold charges and pays
 * nothing through the quick-release window.
 *
 * <ul>
 * <li>Before Ferric Spikes is unlocked the whole heavy is the pillar: let go at any hold length and the magnetic pillar
 * rises at the aimed floor, one priced pulse of Sanguine Magnetism. With Spikes unlocked, a quick release raises it.</li>
 * <li>Held past the window (Spikes unlocked), a run of blades breaks the ground ahead and travels toward wherever the
 * caster looks, a pulse of Ferric Spikes each half second. Its head turns onto a needled body near it. A bite wounds and
 * lays Lodestone and moves nothing. On a needled body the bite forks the run through its iron: a narrow run of its own
 * leaves under the bitten body toward each other needled body near it, one fork a needle (spent), and bites that body
 * once. Forks never steer by the look, never fork, and sink with the run.</li>
 * <li>The attack button stands the run up as blades where it is, as built, and one more under each needled body near the
 * head, throwing it up by its needles; then the run is spent a moment.</li>
 * </ul>
 *
 * <p>The holds and the spent runs are session maps cleared through {@code TransientServerStateEvents}.
 */
public final class FerricRunSculpting implements VerbSculpting {
	/** A fork: a narrow run under one bitten body's iron, crawling to one target. */
	private static final class Fork {
		Vec3 at;
		double[] heading;
		final int target;
		int age;

		Fork(Vec3 at, double[] heading, int target) {
			this.at = at;
			this.heading = heading;
			this.target = target;
		}
	}

	/** One caster's run: where its head is, which way it heads, when it last bit each body, and its forks. */
	private static final class Run {
		Vec3 at;
		double[] heading = {0.0D, 0.0D};
		boolean stuck;
		int ticks;
		/** Ticks until the run's grind loop is played again. */
		int grindIn;
		final Map<Integer, Long> bitten = new HashMap<>();
		/** Bodies the main head forked through this run, and bodies a fork of this run went to. */
		final Set<Integer> forked = new HashSet<>();
		final Set<Integer> taken = new HashSet<>();
		int forksLaunched;
		final List<Fork> forks = new ArrayList<>();

		Run(Vec3 at) {
			this.at = at;
		}
	}

	/**
	 * One caster's hold: ticks held, its run once out, whether short blood stopped the run, and whether its session began
	 * late in a hold already running (the key still down after the accent ended the last session), so it is no tap.
	 */
	private static final class Hold {
		int ticks;
		@Nullable
		Run run;
		boolean dry;
		boolean lateStart;
	}

	private static final Map<UUID, Hold> HOLDS = new HashMap<>();
	/** Player to the game time a new run may start after an eruption. */
	private static final Map<UUID, Long> SPENT = new HashMap<>();

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	@Override
	public boolean claims(Player player, VerbTarget target) {
		return !(target instanceof VerbTarget.Block block) || !StrandSculpting.takesBlood(player.level(), block);
	}

	/** The charge is free; the pillar and each pulse of the run are paid as their own pulses. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** Every tick, so the hold counts its own ticks and a quick release always reaches {@link #end}. */
	@Override
	public int cadence() {
		return 1;
	}

	/** It draws itself: the hand pours no ordinary stream toward the aim while this holds the channel. */
	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, FerricRunRules.PACE);
	}

	@Override
	public double reachScale(Player player) {
		return HeldSkills.reach(player);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		Hold hold = new Hold();
		// The accent ends the session with the key still down; the session the same hold opens next must not read its
		// short release as a tap for the pillar.
		hold.lateStart = MovesetHolds.heldTicks(player) >= MovesetTuning.get().quickReleaseTicks();
		HOLDS.put(player.getUUID(), hold);
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null || !(player.level() instanceof ServerLevel level)) return;
		hold.ticks++;
		// Before Spikes the whole heavy is the pillar, raised on release; nothing runs while it is held.
		if (!spikesKnown(player) || hold.dry) return;
		if (hold.run == null) {
			if (hold.ticks < MovesetTuning.get().quickReleaseTicks()) return;
			hold.run = startRun(player);
			if (hold.run == null) return;
		} else if (++hold.run.ticks % FerricRunRules.RUN_CADENCE == 0 && !payRun(player)) {
			// Short of blood: the run and its forks sink; the hold stays, and its release raises nothing.
			sink(level, hold.run);
			hold.run = null;
			hold.dry = true;
			return;
		}
		Run run = hold.run;
		travel(player, level, run, steer(player), seek(player, run));
		bite(player, level, run);
		tickForks(player, level, run);
		// The blades break the ground afresh every other tick: the run reads as one moving ridge of iron.
		if (run.ticks % 2 == 0) {
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.STRAND_ACCENT, run.at, run.at.add(0.0D, 1.0D, 0.0D), 0.7D, 12,
					StrandCue.encodeAccent(StrandCue.Accent.ERUPTION, EnumBloodTemper.FERRIC, null));
		}
		// The grind is one 3 s loop, played again a little before it runs out so it overlaps rather than gaps.
		if (--run.grindIn <= 0 && !run.stuck) {
			level.playSound(null, BlockPos.containing(run.at), SoundInit.MANIPULATION_FERRIC_SPIKES_RUN_LOOP.get(), SoundSource.PLAYERS, 0.35F, 1.0F);
			run.grindIn = FerricRunRules.GRIND_LOOP_TICKS;
		}
	}

	// ── The pillar ──

	/**
	 * Letting go: the pillar, before Spikes at any hold length and with Spikes on a quick release, on a real release only
	 * (the Staff still in the weapon grip, the caster alive). A run ends and its forks sink.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Hold hold = HOLDS.remove(player.getUUID());
		if (hold == null) return;
		if (hold.run != null && player.level() instanceof ServerLevel level) sink(level, hold.run);
		if (!released || !player.isAlive() || !Moveset.weaponGrip(player) || hold.dry) return;
		boolean pillar = !spikesKnown(player) || hold.run == null && !hold.lateStart && MovesetTuning.quickRelease(hold.ticks);
		if (pillar) pillar(player);
	}

	/** The magnetic pillar at the aimed floor, one priced pulse of Sanguine Magnetism, on its own cooldown. */
	static boolean pillar(ServerPlayer player) {
		BloodManipulation magnetism = ManipulationInit.getByName("sanguine_magnetism");
		if (magnetism == null || !(player.level() instanceof ServerLevel level)) return false;
		if (!FerricCooldowns.ready(player, FerricCooldowns.PILLAR)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.sanguine_magnetism.pillar_cooling")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		FerricPlacement.Placement placement = FerricPlacement.aimed(player, Kind.PILLAR,
				FerricRunRules.PILLAR_RANGE * SkillPointHelper.getSanguineReachMultiplier(player));
		if (placement == null) {
			player.displayClientMessage(Component.translatable("message.hemomancy.sanguine_magnetism.no_ground")
					.withStyle(ChatFormatting.GRAY), true);
			return false;
		}
		OptionalDouble work = PulsePrice.pay(player, magnetism, FerricRunRules.PILLAR_PRICE, 1);
		if (work.isEmpty()) return false;
		FerricCooldowns.start(player, FerricCooldowns.PILLAR, FerricRunRules.PILLAR_COOLDOWN_TICKS);
		try (var cast = SchoolDamage.cast(magnetism, player, 1.0F, (float) work.getAsDouble())) {
			SanguineMagnetismManip.spawnMagneticPillar(player, level, placement.origins().getFirst(), FerricRunRules.PILLAR_TICKS);
		}
		return true;
	}

	// ── The run ──

	private static boolean spikesKnown(Player player) {
		BloodManipulation spikes = ManipulationInit.getByName("ferric_spikes");
		return spikes != null && Moveset.knows(player, spikes);
	}

	/** The run starts, its first pulse paid, unless it is spent from an eruption or there is no ground ahead. */
	@Nullable
	private static Run startRun(ServerPlayer player) {
		Long back = SPENT.get(player.getUUID());
		if (back != null && player.level().getGameTime() < back) return null;
		Vec3 start = start(player);
		if (start == null || !payRun(player)) return null;
		Run run = new Run(start);
		Vec3 look = player.getLookAngle();
		run.heading = FerricRunRules.turn(0.0D, 0.0D, look.x, look.z, 180.0D);
		player.level().playSound(null, BlockPos.containing(start), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.4F, 1.5F);
		return run;
	}

	/** One pulse of the run, through Ferric Spikes. */
	private static boolean payRun(ServerPlayer player) {
		BloodManipulation spikes = ManipulationInit.getByName("ferric_spikes");
		return spikes != null && PulsePrice.pay(player, spikes, FerricRunRules.BLOOD_PER_PULSE, FerricRunRules.RUN_CADENCE, 1).isPresent();
	}

	/**
	 * Where the run is steered to: the spot on the world the caster is looking at, out to the run's leash. Creatures are
	 * looked through, so an ally or a victim standing in the line of sight never stops the run short of the ground
	 * behind it.
	 */
	private static Vec3 steer(Player player) {
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getLookAngle().scale(FerricRunRules.LEASH));
		return player.level().clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
	}

	/** The needled body the head turns onto: one the caster may harm near the head and within the cone of the look. */
	@Nullable
	private static LivingEntity seek(ServerPlayer player, Run run) {
		Vec3 look = player.getLookAngle();
		return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(run.at, run.at).inflate(FerricRunRules.SEEK_RADIUS),
						body -> ManipulationCombatHelper.canHarm(player, body) && LodgedNeedles.needled(body)).stream()
				.filter(body -> {
					double dx = body.getX() - run.at.x, dz = body.getZ() - run.at.z;
					return FerricRunRules.seeks(Math.hypot(dx, dz), flatDegrees(look.x, look.z, dx, dz));
				})
				.min(Comparator.comparingDouble(body -> body.distanceToSqr(run.at)))
				.orElse(null);
	}

	private static double flatDegrees(double ax, double az, double bx, double bz) {
		double a = Math.hypot(ax, az), b = Math.hypot(bx, bz);
		if (a < 1.0E-9D || b < 1.0E-9D) return 0.0D;
		return Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, (ax * bx + az * bz) / (a * b)))));
	}

	/**
	 * One stride, following the ground: toward a needled body it seeks, turning at most the seek turn a tick; else toward
	 * the aim, as built. The run sticks where the ground will not carry it.
	 */
	private static void travel(ServerPlayer player, ServerLevel level, Run run, Vec3 aim, @Nullable LivingEntity sought) {
		double[] next;
		if (sought != null) {
			run.heading = FerricRunRules.turn(run.heading[0], run.heading[1], sought.getX() - run.at.x, sought.getZ() - run.at.z,
					FerricRunRules.SEEK_TURN);
			next = FerricRunRules.step(run.at.x, run.at.z, run.heading, FerricRunRules.SPEED);
		} else {
			next = FerricRunRules.stride(run.at.x, run.at.z, aim.x, aim.z);
			if (next[0] != run.at.x || next[1] != run.at.z) {
				run.heading = FerricRunRules.turn(0.0D, 0.0D, next[0] - run.at.x, next[1] - run.at.z, 180.0D);
			}
		}
		if (next[0] == run.at.x && next[1] == run.at.z) {
			run.stuck = false;
			return;
		}
		Double ground = ground(level, next[0], run.at.y, next[1]);
		Vec3 to = ground == null ? null : new Vec3(next[0], ground, next[1]);
		run.stuck = to == null || !FerricRunRules.leashed(to.distanceTo(player.position()));
		if (!run.stuck) run.at = to;
	}

	/** The main head bites what it passes under; a needled body it bites forks the run through its iron. */
	private static void bite(ServerPlayer player, ServerLevel level, Run run) {
		BloodManipulation spikes = ManipulationInit.getByName("ferric_spikes");
		if (spikes == null) return;
		long now = level.getGameTime();
		AABB reach = new AABB(run.at, run.at).inflate(FerricRunRules.BITE_RADIUS + 0.5D, FerricRunRules.BITE_HEIGHT, FerricRunRules.BITE_RADIUS + 0.5D);
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, reach, body -> ManipulationCombatHelper.canHarm(player, body))) {
			double dx = body.getX() - run.at.x, dz = body.getZ() - run.at.z;
			if (Math.sqrt(dx * dx + dz * dz) > FerricRunRules.BITE_RADIUS + body.getBbWidth() * 0.5D) continue;
			Long last = run.bitten.get(body.getId());
			if (last != null && now - last < FerricRunRules.BITE_LOCKOUT) continue;
			// Read before the bite: a blade is not a needle, so the bite leaves the count as it was.
			int needles = LodgedNeedles.count(body);
			if (!strike(player, level, spikes, body)) continue;
			run.bitten.put(body.getId(), now);
			if (needles > 0) fork(player, level, run, body, needles);
		}
	}

	/** The run's bite on one body: a Ferric hit with Lodestone, and nothing moved. Whether it landed. */
	private static boolean strike(ServerPlayer player, ServerLevel level, BloodManipulation spikes, LivingEntity body) {
		float damage = (float) (FerricRunRules.BITE_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(player));
		Vec3 before = body.getDeltaMovement();
		boolean landed;
		try (var cast = SchoolDamage.cast(spikes, player, 1)) {
			landed = ManipulationCombatHelper.hurt(spikes, player, body, level, damage, FerricRunRules.LODESTONE_TICKS, 1);
		}
		// The bite moves nothing: whatever knockback the hit gave is taken back.
		if (landed) {
			body.setDeltaMovement(before);
			body.hurtMarked = true;
		}
		return landed;
	}

	/** The fork rule: one fork a needle in the bitten body, to the nearest other needled bodies; a needle spent each. */
	private static void fork(ServerPlayer player, ServerLevel level, Run run, LivingEntity bitten, int needles) {
		List<FerricRunRules.Candidate> candidates = new ArrayList<>();
		for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, bitten.getBoundingBox().inflate(FerricRunRules.FORK_RADIUS),
				near -> near != bitten && near.isAlive())) {
			candidates.add(new FerricRunRules.Candidate(near.getId(), near.distanceTo(bitten), LodgedNeedles.needled(near),
					ManipulationCombatHelper.canHarm(player, near), run.taken.contains(near.getId())));
		}
		List<Integer> targets = FerricRunRules.forkTargets(bitten.getId(), needles, run.forked.contains(bitten.getId()),
				run.forksLaunched, candidates);
		run.forked.add(bitten.getId());
		if (targets.isEmpty()) return;
		LodgedNeedles.spend(bitten, targets.size(), false);
		Vec3 from = bitten.position();
		for (int id : targets) {
			if (!(level.getEntity(id) instanceof LivingEntity target)) continue;
			double[] heading = FerricRunRules.turn(0.0D, 0.0D, target.getX() - from.x, target.getZ() - from.z, 180.0D);
			run.forks.add(new Fork(from, heading, id));
			run.taken.add(id);
			run.forksLaunched++;
			// Radius 0: a fork launches; from the bitten body's feet toward the target; count the target's id.
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.IRON_FORK, from, target.position(), 0.0D,
					FerricRunRules.FORK_LIFE, id);
		}
	}

	/** One tick of every fork: it crawls toward its target along the ground, bites it once, or sinks. */
	private static void tickForks(ServerPlayer player, ServerLevel level, Run run) {
		if (run.forks.isEmpty()) return;
		BloodManipulation spikes = ManipulationInit.getByName("ferric_spikes");
		run.forks.removeIf(fork -> {
			fork.age++;
			LivingEntity target = level.getEntity(fork.target) instanceof LivingEntity living ? living : null;
			double distance = target == null ? Double.MAX_VALUE : Math.hypot(target.getX() - fork.at.x, target.getZ() - fork.at.z);
			if (target == null || spikes == null || FerricRunRules.forkSinks(distance, fork.age, target.isAlive(),
					ManipulationCombatHelper.canHarm(player, target))) {
				sinkFork(level, fork);
				return true;
			}
			if (FerricRunRules.forkBites(distance, target.getBbWidth())) {
				strike(player, level, spikes, target);
				// Radius 1: the fork bites; at its head, to the target; count the target's id.
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.IRON_FORK, fork.at, target.position(), 1.0D,
						FerricRunRules.FORK_BITE_TICKS, fork.target);
				return true;
			}
			fork.heading = FerricRunRules.turn(fork.heading[0], fork.heading[1], target.getX() - fork.at.x, target.getZ() - fork.at.z,
					FerricRunRules.FORK_TURN);
			double[] next = FerricRunRules.step(fork.at.x, fork.at.z, fork.heading, FerricRunRules.FORK_SPEED);
			Double ground = ground(level, next[0], fork.at.y, next[1]);
			if (ground == null) {
				sinkFork(level, fork);
				return true;
			}
			fork.at = new Vec3(next[0], ground, next[1]);
			return false;
		});
	}

	/** Radius 2: a fork sinks where it stopped; count the target's id. */
	private static void sinkFork(ServerLevel level, Fork fork) {
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.IRON_FORK, fork.at, fork.at, 2.0D, FerricRunRules.FORK_SINK_TICKS,
				fork.target);
	}

	/** The run ends: every fork it sent sinks at once. */
	private static void sink(ServerLevel level, Run run) {
		for (Fork fork : run.forks) sinkFork(level, fork);
		run.forks.clear();
	}

	// ── The accent ──

	/**
	 * The attack button: the run stands up as blades where it is, as the R cast's do, and one more under each needled body
	 * near the head throws it up by its needles, spending them. The run is spent a moment.
	 */
	@Override
	public boolean accent(ServerPlayer player) {
		Hold hold = HOLDS.get(player.getUUID());
		Run run = hold == null ? null : hold.run;
		BloodManipulation spikes = ManipulationInit.getByName("ferric_spikes");
		if (run == null || spikes == null || !(player.level() instanceof ServerLevel level)) return false;
		// The blades stand across the way the caster faces, as the R cast's do.
		Direction facing = player.getDirection();
		Vec3 across = new Vec3(facing.getClockWise().getStepX(), 0.0D, facing.getClockWise().getStepZ());
		try (var cast = SchoolDamage.cast(spikes, player, 1)) {
			for (int i = 0; i < FerricRunRules.ERUPTION_BLADES; i++) {
				Vec3 beside = run.at.add(across.scale(FerricRunRules.bladeOffset(i)));
				Double ground = ground(level, beside.x, run.at.y, beside.z);
				if (ground != null) blade(player, level, facing, new Vec3(beside.x, ground, beside.z));
			}
			for (LivingEntity body : thrown(player, level, run)) {
				Double ground = ground(level, body.getX(), body.getY(), body.getZ());
				if (ground != null) blade(player, level, facing, new Vec3(body.getX(), ground, body.getZ()));
				int needles = LodgedNeedles.count(body);
				double resistance = body.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
				double lift = LodgedNeedleRules.throwSpeed(needles) * (1.0D - Math.max(0.0D, Math.min(1.0D, resistance)));
				Vec3 motion = body.getDeltaMovement();
				body.setDeltaMovement(motion.x, Math.max(motion.y, lift), motion.z);
				body.hasImpulse = true;
				body.hurtMarked = true;
				LodgedNeedles.spendAll(body);
			}
		}
		level.playSound(null, BlockPos.containing(run.at), SoundInit.MANIPULATION_FERRIC_SPIKES_ERUPT.get(), SoundSource.PLAYERS, 0.65F, 1.0F);
		SPENT.put(player.getUUID(), level.getGameTime() + FerricRunRules.SPENT_TICKS);
		SculptingSessions.end(player, false);
		return true;
	}

	/** The needled bodies the accent throws: those the caster may harm within its radius of the head, nearest first. */
	private static List<LivingEntity> thrown(ServerPlayer player, ServerLevel level, Run run) {
		return level.getEntitiesOfClass(LivingEntity.class, new AABB(run.at, run.at).inflate(FerricRunRules.ACCENT_RADIUS),
						body -> ManipulationCombatHelper.canHarm(player, body) && LodgedNeedles.needled(body)
								&& body.position().distanceTo(run.at) <= FerricRunRules.ACCENT_RADIUS).stream()
				.sorted(Comparator.comparingDouble(body -> body.distanceToSqr(run.at)))
				.limit(FerricRunRules.ACCENT_MAX).toList();
	}

	private static void blade(ServerPlayer player, ServerLevel level, Direction facing, Vec3 at) {
		EntityIronSpike blade = new EntityIronSpike(EntityInit.iron_spike.get(), level, player);
		blade.moveTo(at.x, at.y, at.z, facing.toYRot(), 0.0F);
		blade.configure(player, Kind.SPIKE, facing, HeldSkills.accentState(player, FerricRunRules.ERUPTION_TICKS));
		level.addFreshEntity(blade);
	}

	// ── Ground ──

	/** Where a run starts: the ground a block ahead of the caster, or under them, or nowhere. */
	@Nullable
	private static Vec3 start(Player player) {
		Vec3 ahead = player.position().add(player.getLookAngle().multiply(1.0D, 0.0D, 1.0D).normalize());
		Double ground = ground(player.level(), ahead.x, player.getY(), ahead.z);
		if (ground != null) return new Vec3(ahead.x, ground, ahead.z);
		ground = ground(player.level(), player.getX(), player.getY(), player.getZ());
		return ground == null ? null : new Vec3(player.getX(), ground, player.getZ());
	}

	/**
	 * The height of the ground the run can stand in at ({@code x}, {@code z}), looking from a block above {@code from}
	 * down as far as it may drop: a sturdy top with open space over it. Null where there is none in that span.
	 */
	@Nullable
	private static Double ground(Level level, double x, double from, double z) {
		int base = (int) Math.floor(from + 1.0E-4D);
		for (int rise = FerricRunRules.MAX_CLIMB; rise >= -FerricRunRules.MAX_DROP; rise--) {
			BlockPos open = BlockPos.containing(x, base + rise, z);
			BlockPos floor = open.below();
			if (level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
					&& level.getBlockState(open).getCollisionShape(level, open).isEmpty()) {
				return (double) open.getY();
			}
		}
		return null;
	}

	// ── Reads, for the HUD and fixtures ──

	/**
	 * Whether the heavy {@code player} holds now is only the pillar: the Magnetism family answers the heavy and Ferric
	 * Spikes is not yet known, so the release raises the pillar at any hold length. Either side; the client shows the
	 * pillar's placement ghost and names the gesture while it is true.
	 */
	public static boolean pillarOnly(Player player) {
		return player != null && MovesetHolds.holding(player) && MovesetHolds.held(player) == MovesetSlot.HEAVY
				&& Moveset.answering(player, MovesetSlot.HEAVY).map(BloodManipulation::getName).filter("sanguine_magnetism"::equals)
						.isPresent()
				&& !spikesKnown(player);
	}

	/** Where {@code player}'s run is, or null with none out. */
	@Nullable
	public static Vec3 at(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null || hold.run == null ? null : hold.run.at;
	}

	/** Forks {@code player}'s run has crawling now. */
	public static int forks(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null || hold.run == null ? 0 : hold.run.forks.size();
	}

	/** Forks {@code player}'s run has launched in all. */
	public static int forksLaunched(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null || hold.run == null ? 0 : hold.run.forksLaunched;
	}

	/** Ticks {@code player}'s hold has run, or -1 with none. */
	public static int heldTicks(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? -1 : hold.ticks;
	}

	public static void clearSessionState() {
		HOLDS.clear();
		SPENT.clear();
	}

	public static void logout(Player player) {
		HOLDS.remove(player.getUUID());
		SPENT.remove(player.getUUID());
	}
}
