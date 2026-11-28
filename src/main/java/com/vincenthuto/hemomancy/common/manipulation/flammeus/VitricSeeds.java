package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The vitric seeds (blood moveset, stage 3): the one a player holds at the aim while the heavy is held
 * ({@link VitricSeedSculpting}), the one they left annealed on a fuse, and the blast either ends in. A blast strikes
 * every body it may harm with a line of sight to the seed's centre, as an explosion-typed Vitric Combustion hit at the
 * seed's strength that breaks no terrain, so the shared combustion rule reads that strength as the hit's charge: three
 * pulses or more spend the burn, fewer chip it. The caster is never struck. The annealed seed waits as a
 * {@link MovesetTicks} ticker, so a death, a respawn, a change of dimension or a logout clears it unblown.
 *
 * <p>The held and annealed seeds and the gaps are session maps, cleared through {@code TransientServerStateEvents}.
 */
public final class VitricSeeds {
	private static final String ANNEAL_TICKER = "flammeus.vitric_anneal";

	private static final Map<UUID, Seed> HELD = new HashMap<>();
	private static final Map<UUID, Seed> ANNEALED = new HashMap<>();
	/** The game tick each player's last seed was blown, for the gap before the next forms. */
	private static final Map<UUID, Long> LAST_BLAST = new HashMap<>();
	private static final Map<UUID, Long> LAST_ANNEAL = new HashMap<>();
	/** Players whose held seed guttered this tick, so the refusal that caused it says so once. */
	private static final Set<UUID> GUTTERED = new HashSet<>();

	private VitricSeeds() {
	}

	/** One seed: where it is, the charge it holds, and for an annealed one when it was left and where. */
	private static final class Seed {
		Vec3 point;
		double charge;
		long annealedAt;
		ResourceKey<Level> dimension;
		Vec3 cued;
		long cuedAt;

		Seed(Vec3 point, ResourceKey<Level> dimension) {
			this.point = point;
			this.dimension = dimension;
		}
	}

	// ── The held seed ──

	/** Whether a new seed may form: the gap after the last blast has passed. */
	static boolean ready(ServerPlayer player) {
		Long last = LAST_BLAST.get(player.getUUID());
		return last == null || player.level().getGameTime() - last >= VitricSeedRules.BLAST_GAP_TICKS;
	}

	/** Whether the player holds a seed now. */
	public static boolean holding(Player player) {
		return player != null && HELD.containsKey(player.getUUID());
	}

	/** The seed forms at the aim, its first pulse paid. */
	static void form(ServerPlayer player) {
		GUTTERED.remove(player.getUUID());
		Seed seed = new Seed(aim(player), player.level().dimension());
		HELD.put(player.getUUID(), seed);
		heldCue(player, seed);
	}

	/** A pulse was paid: the seed swells by its work. */
	static void swell(ServerPlayer player, double work) {
		Seed seed = HELD.get(player.getUUID());
		if (seed == null) return;
		seed.charge = VitricSeedRules.charged(seed.charge, work);
		heldCue(player, seed);
	}

	/** Each held tick: the seed moves toward the aim, so a sweep of the aim drags it. */
	static void follow(ServerPlayer player) {
		Seed seed = HELD.get(player.getUUID());
		if (seed == null) return;
		seed.point = VitricSeedRules.follow(seed.point, aim(player));
		long now = player.level().getGameTime();
		if (seed.cued == null || (seed.point.distanceTo(seed.cued) >= VitricSeedRules.CUE_MOVE
				&& now - seed.cuedAt >= VitricSeedRules.CUE_EVERY_TICKS)) heldCue(player, seed);
	}

	/** The hold ended: let go, the seed blows at its strength; ended any other way, it gutters out unblown. */
	static void let(ServerPlayer player, boolean released) {
		Seed seed = HELD.remove(player.getUUID());
		if (seed == null) return;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED, seed.point, 0.0D, 0, 0);
		if (released && player.level().dimension() == seed.dimension) {
			detonate(player, seed.point, seed.charge);
			return;
		}
		GUTTERED.add(player.getUUID());
		ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.VITRIC_SEED_BURST, seed.point, seed.point,
				0.0D, VitricSeedRules.BURST_TICKS, VitricSeedRules.burstCue(seed.charge, false, true));
	}

	/** A pulse was refused: a seed that guttered for it says so once. */
	static void guttered(ServerPlayer player) {
		if (!GUTTERED.remove(player.getUUID())) return;
		player.displayClientMessage(Component.translatable("message.hemomancy.vitric_combustion.seed_guttered")
				.withStyle(ChatFormatting.DARK_RED), true);
	}

	// ── Anneal ──

	/**
	 * The attack button while the seed is held: it stops following, its charge is frozen, and the hold ends unblown. It
	 * waits on a fuse until it runs out or a body comes near, then blows. One annealed seed a player: annealing a second
	 * blows the first. Returns whether a seed was annealed.
	 */
	static boolean anneal(ServerPlayer player) {
		UUID id = player.getUUID();
		long now = player.level().getGameTime();
		Long last = LAST_ANNEAL.get(id);
		if (last != null && now - last < VitricSeedRules.ANNEAL_GAP_TICKS) return false;
		Seed seed = HELD.remove(id);
		if (seed == null) return false;
		LAST_ANNEAL.put(id, now);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED, seed.point, 0.0D, 0, 0);
		Seed before = ANNEALED.remove(id);
		if (before != null) blowAnnealed(player, before);
		seed.annealedAt = now;
		ANNEALED.put(id, seed);
		MovesetTicks.start(player, ANNEAL_TICKER, new Fuse(seed));
		annealedCue(player, seed);
		// The hold ends with nothing left in it to blow.
		player.stopUsingItem();
		return true;
	}

	/** An annealed seed's wait: it blows when its fuse runs out or a body it may harm comes near. */
	private static final class Fuse implements MovesetTicks.Ticker {
		private final Seed seed;

		Fuse(Seed seed) {
			this.seed = seed;
		}

		@Override
		public boolean tick(ServerPlayer player) {
			if (ANNEALED.get(player.getUUID()) != seed) return false;
			if (player.level().dimension() != seed.dimension) return false;
			long age = player.level().getGameTime() - seed.annealedAt;
			if (age >= VitricSeedRules.FUSE_TICKS || approached(player, seed.point)) {
				ANNEALED.remove(player.getUUID());
				blowAnnealed(player, seed);
				return false;
			}
			if (age > 0 && age % VitricSeedRules.CORE_TICK == 0) annealedCue(player, seed);
			return true;
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			// Cleared unblown on a death, a respawn, a change of dimension or a logout.
			if (ANNEALED.get(player.getUUID()) == seed) ANNEALED.remove(player.getUUID());
			if (why != MovesetTicks.End.LOGOUT && why != MovesetTicks.End.DONE) {
				ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED_ANNEALED, seed.point, 0.0D, 0, 0);
			}
		}
	}

	private static void blowAnnealed(ServerPlayer player, Seed seed) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED_ANNEALED, seed.point, 0.0D, 0, 0);
		if (player.level().dimension() == seed.dimension) detonate(player, seed.point, seed.charge);
	}

	/** Whether a body the caster may harm has come within the trigger's reach of the seed. */
	private static boolean approached(ServerPlayer player, Vec3 point) {
		double reach = VitricSeedRules.TRIGGER_RADIUS;
		return !player.level().getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(reach + 1.0D),
				body -> ManipulationCombatHelper.canHarm(player, body)
						&& body.getBoundingBox().getCenter().distanceTo(point) <= reach + body.getBbWidth() * 0.5D).isEmpty();
	}

	// ── The blast ──

	/**
	 * Blows a seed of {@code charge} at {@code at}: every body the caster may harm inside the blast's reach with a line
	 * of sight to its centre takes the blast as a Vitric Combustion hit whose charge is the seed's strength, and is
	 * thrown out. Breaks no block. Nothing more is paid for it.
	 */
	public static void detonate(ServerPlayer player, Vec3 at, double charge) {
		ServerLevel level = player.serverLevel();
		BloodManipulation owner = ManipulationInit.vitric_combustion.get();
		double strength = VitricSeedRules.strength(charge);
		double radius = VitricSeedRules.radius(strength);
		float damage = (float) (VitricSeedRules.damage(strength) * SkillPointHelper.getCrimsonMasteryMultiplier(player));
		double knockback = VitricSeedRules.knockback(strength);
		try (var cast = SchoolDamage.cast(owner, player, (float) strength)) {
			for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 1.0D),
					body -> ManipulationCombatHelper.canHarm(player, body))) {
				Vec3 centre = body.getBoundingBox().getCenter();
				if (centre.distanceTo(at) > radius + body.getBbWidth() * 0.5D || !open(level, player, at, body)) continue;
				body.invulnerableTime = 0;
				ManipulationParticles.hurt(owner, body, level.damageSources().explosion(null, player), damage);
				Vec3 away = new Vec3(centre.x - at.x, 0.0D, centre.z - at.z);
				away = away.lengthSqr() < 1.0E-6D ? Vec3.ZERO : away.normalize();
				body.push(away.x * knockback, VitricSeedRules.KNOCKBACK_UP * knockback, away.z * knockback);
				body.hurtMarked = true;
			}
		}
		LAST_BLAST.put(player.getUUID(), level.getGameTime());
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.VITRIC_SEED_BURST, at, at.add(0.0D, 1.0D, 0.0D), radius,
				VitricSeedRules.BURST_TICKS, VitricSeedRules.burstCue(charge, VitricSeedRules.spends(strength), false));
		ManipulationCastSounds.play(level, BlockPos.containing(at), SoundSource.PLAYERS, owner.getName(),
				(float) (1.3D - 0.4D * strength));
	}

	// ── Helpers ──

	/**
	 * Where the aim puts the seed: a clip from the eye to the seed's reach, the middle of the cell before the struck
	 * face or the ray's end, held at least {@link VitricSeedRules#MIN_DISTANCE} from the eye.
	 */
	static Vec3 aim(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.scale(VitricSeedRules.RANGE * SkillPointHelper.getSanguineReachMultiplier(player)));
		BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 point = hit.getType() == HitResult.Type.BLOCK ? Vec3.atCenterOf(hit.getBlockPos().relative(hit.getDirection())) : end;
		return VitricSeedRules.held(eye, look, point);
	}

	/** Whether nothing solid stands between the seed's centre and {@code body}. */
	private static boolean open(ServerLevel level, Player player, Vec3 at, LivingEntity body) {
		if (body.getBoundingBox().inflate(0.05D).contains(at)) return true;
		for (Vec3 to : new Vec3[] {body.getBoundingBox().getCenter(), body.getEyePosition()}) {
			if (level.clip(new ClipContext(at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
					== HitResult.Type.MISS) return true;
		}
		return false;
	}

	/** The held seed's cue on the caster: its point, its swell (0 to 1) and its whole pulses. */
	private static void heldCue(ServerPlayer player, Seed seed) {
		seed.cued = seed.point;
		seed.cuedAt = player.level().getGameTime();
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED, seed.point,
				seed.charge / VitricSeedRules.FULL_CHARGE, VitricSeedRules.HELD_CUE_TICKS, VitricSeedRules.seedCue(seed.charge, false));
	}

	/** The annealed seed's cue: its point, frozen swell and pulses, alive until its fuse would run out. */
	private static void annealedCue(ServerPlayer player, Seed seed) {
		long left = VitricSeedRules.FUSE_TICKS - (player.level().getGameTime() - seed.annealedAt);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VITRIC_SEED_ANNEALED, seed.point,
				seed.charge / VitricSeedRules.FULL_CHARGE, (int) Math.max(1L, left) + 2, VitricSeedRules.seedCue(seed.charge, true));
	}

	// ── Queries and session state ──

	/** The held seed's charge, 0 when none is held. For tests and the HUD. */
	public static double charge(Player player) {
		Seed seed = player == null ? null : HELD.get(player.getUUID());
		return seed == null ? 0.0D : seed.charge;
	}

	/** The held seed's point, or null. For tests. */
	public static Vec3 point(Player player) {
		Seed seed = player == null ? null : HELD.get(player.getUUID());
		return seed == null ? null : seed.point;
	}

	/** Whether the player has an annealed seed waiting. */
	public static boolean annealed(Player player) {
		return player != null && ANNEALED.containsKey(player.getUUID());
	}

	public static void clearSessionState() {
		HELD.clear();
		ANNEALED.clear();
		LAST_BLAST.clear();
		LAST_ANNEAL.clear();
		GUTTERED.clear();
	}

	public static void logout(Player player) {
		HELD.remove(player.getUUID());
		ANNEALED.remove(player.getUUID());
		LAST_BLAST.remove(player.getUUID());
		LAST_ANNEAL.remove(player.getUUID());
		GUTTERED.remove(player.getUUID());
	}
}
