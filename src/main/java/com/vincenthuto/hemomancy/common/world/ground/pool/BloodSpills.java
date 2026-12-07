package com.vincenthuto.hemomancy.common.world.ground.pool;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodProfileData;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.Sympathy;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Where a Harbinger's violence spills blood (ground blood, stage 1): a body they hit or kill, a body bleeding hard that
 * they hurt last, and the Harbinger themselves, hurt or casting. Each source rolls its chance in {@link SpillRules}, a
 * hit throws its drops in an arc away from the blow, and every drop lands through {@link BloodPools#spill}. Nothing
 * spills without a Harbinger to credit it to. {@code BloodSpillEvents} calls in; the R cast and a moveset opening call
 * {@link #cast}.
 *
 * <p>Three session maps, keyed by UUID and cleared through {@code TransientServerStateEvents}: the last Harbinger to hurt
 * each body (for its drip), and when each body and each caster last rolled.
 */
public final class BloodSpills {
	private BloodSpills() {
	}

	/** Past this many entries a session map drops the ones too old to matter. */
	private static final int PRUNE_AT = 256;

	private record Credit(UUID harbinger, long at) {
	}

	/** The last Harbinger to hurt each body, for the drip it may leave while it bleeds. */
	private static final Map<UUID, Credit> LAST_HURT_BY = new HashMap<>();
	/** When each body last rolled for a hit. */
	private static final Map<UUID, Long> LAST_HIT_ROLL = new HashMap<>();
	/** When each Harbinger last rolled for a cast. */
	private static final Map<UUID, Long> LAST_CAST_ROLL = new HashMap<>();

	// ── Who spills, and what ──

	/** A living player, not spectating, whose blood is active. */
	public static boolean harbinger(@Nullable Entity entity) {
		return entity instanceof Player player && player.isAlive() && !player.isSpectator()
				&& HemoCapabilityAccess.getBloodVolume(player).isActive();
	}

	/**
	 * The Tempers {@code body}'s blood carries, as a {@link BloodPool#mask}: a Harbinger's own blood carries every Temper
	 * they lean into at {@link SympathyRules.Step#SLIGHT} or above; another player's carries none; a creature's carries its
	 * blood profile's.
	 */
	public static int tempersOf(LivingEntity body) {
		if (body instanceof Player player) {
			if (!harbinger(player)) return 0;
			List<EnumBloodTemper> leaned = new ArrayList<>();
			for (EnumBloodTemper temper : EnumBloodTemper.values()) {
				if (Sympathy.step(player, temper) != SympathyRules.Step.NONE) leaned.add(temper);
			}
			return BloodPool.mask(leaned);
		}
		return BloodPool.mask(BloodProfileData.profile(body.getType(), false).tempers());
	}

	/** Whether {@code body}'s blood reaches the ground: its profile's {@code spills}, true with no profile and for players. */
	public static boolean spills(LivingEntity body) {
		return body instanceof Player || BloodProfileData.profile(body.getType(), false).spills();
	}

	/** Whether {@code source} is the damage of woken blood ({@link HemoDamageTypes#WOKEN_BLOOD}), which spills nothing. */
	public static boolean woken(DamageSource source) {
		return source.is(HemoDamageTypes.WOKEN_BLOOD);
	}

	/**
	 * Whether {@code source} is a blow rather than damage over time or blood drawn out (fire, wither, magic, starving, a
	 * blood draw and the rest of {@code #hemomancy:not_a_blow}): what opens a wound. Woken Mortem's mold reopens on the next one.
	 */
	public static boolean blow(DamageSource source) {
		return !notAHit(source);
	}

	// ── The sources ──

	/**
	 * A blow landed on {@code victim}: credited to a Harbinger (or a Harbinger's own wound), it may throw one to three
	 * drops away from the blow. One body rolls at most once every {@link SpillRules#HIT_ROLL_GAP_TICKS}.
	 */
	public static void hit(LivingEntity victim, DamageSource source, float damage) {
		if (!(victim.level() instanceof ServerLevel level) || victim.isSpectator()) return;
		if (damage < SpillRules.MIN_HIT_DAMAGE || notAHit(source) || woken(source)) return;
		ServerPlayer spiller = harbinger(victim) ? (ServerPlayer) victim : credited(source);
		if (spiller == null) return;
		long now = level.getGameTime();
		if (spiller != victim) remember(victim.getUUID(), new Credit(spiller.getUUID(), now));
		if (!spills(victim)) return;
		Long rolled = LAST_HIT_ROLL.get(victim.getUUID());
		if (rolled != null && now - rolled < SpillRules.HIT_ROLL_GAP_TICKS) return;
		LAST_HIT_ROLL.put(victim.getUUID(), now);
		RandomSource random = victim.getRandom();
		if (random.nextFloat() >= SpillRules.HIT_CHANCE) return;
		Vec3 wound = wound(victim, source);
		Vec3 from = source.getSourcePosition();
		Vec3 away = from == null ? Vec3.ZERO : wound.subtract(from);
		int drops = SpillRules.drops(damage, random);
		float each = SpillRules.hitMl(damage) / drops;
		int tempers = tempersOf(victim);
		ResourceLocation kind = kindOf(victim);
		for (int i = 0; i < drops; i++) {
			Vec3 velocity = SpillRules.throwVelocity(away, damage, random);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.BLOOD_SPLASH, wound, wound.add(velocity),
					BloodPoolRules.radius(each), SpillRules.SPLASH_CUE_TICKS);
			land(level, wound, velocity, each, tempers, kind, spiller);
		}
	}

	/**
	 * {@code victim} died with the kill credited to a Harbinger: its blood may lie under the body. A player's death spills
	 * nothing more: the killing blow already rolled as a hit.
	 */
	public static void killed(LivingEntity victim, DamageSource source) {
		if (!(victim.level() instanceof ServerLevel level)) return;
		LAST_HURT_BY.remove(victim.getUUID());
		LAST_HIT_ROLL.remove(victim.getUUID());
		if (victim instanceof Player || drawn(source) || woken(source) || !spills(victim)) return;
		ServerPlayer spiller = credited(source);
		if (spiller == null || victim.getRandom().nextFloat() >= SpillRules.KILL_CHANCE) return;
		land(level, chest(victim), Vec3.ZERO, SpillRules.killMl(victim.getMaxHealth()), tempersOf(victim), kindOf(victim), spiller);
	}

	/**
	 * Every {@link SpillRules#BLEED_CHECK_TICKS}: a body at Blood Loss II or worse may drip, credited to itself when it is
	 * a Harbinger, else to the last Harbinger who hurt it within {@link SpillRules#BLEED_CREDIT_TICKS} while they are
	 * still on the server.
	 */
	public static void bleeds(LivingEntity body) {
		if (!(body.level() instanceof ServerLevel level) || body.isSpectator() || !body.isAlive()) return;
		MobEffectInstance bleeding = body.getEffect(EffectInit.blood_loss);
		if (bleeding == null || bleeding.getAmplifier() < 1 || !spills(body)) return;
		ServerPlayer spiller = harbinger(body) ? (ServerPlayer) body : lastHurtBy(level, body);
		if (spiller == null || body.getRandom().nextFloat() >= SpillRules.BLEED_CHANCE) return;
		land(level, chest(body), Vec3.ZERO, SpillRules.BLEED_ML, tempersOf(body), kindOf(body), spiller);
	}

	/**
	 * A Harbinger paid {@code paidMl} for an R cast or a moveset move's opening: part of it may fall at their feet. One
	 * caster rolls at most once every {@link SpillRules#CAST_ROLL_GAP_TICKS}. It takes no extra blood.
	 */
	public static void cast(ServerPlayer caster, double paidMl) {
		if (!(caster.level() instanceof ServerLevel level) || !harbinger(caster)) return;
		float ml = SpillRules.castMl(paidMl);
		if (!(ml > 0.0F)) return;
		long now = level.getGameTime();
		Long rolled = LAST_CAST_ROLL.get(caster.getUUID());
		if (rolled != null && now - rolled < SpillRules.CAST_ROLL_GAP_TICKS) return;
		LAST_CAST_ROLL.put(caster.getUUID(), now);
		RandomSource random = caster.getRandom();
		if (random.nextFloat() >= SpillRules.CAST_CHANCE) return;
		land(level, chest(caster), SpillRules.throwVelocity(Vec3.ZERO, 0.0F, random), ml, tempersOf(caster), kindOf(caster), caster);
	}

	// ── Landing ──

	/**
	 * Traces a drop thrown from {@code from} at {@code velocity} (blocks per tick) as an arc under
	 * {@link SpillRules#DROP_GRAVITY} and lays it on the first surface it meets: floor, wall or ceiling. A drop that has
	 * crossed {@link SpillRules#MAX_THROW} of ground, flown {@link SpillRules#MAX_FLIGHT_TICKS}, or would pass into a
	 * chunk that is not loaded is lost; the trace never loads a chunk. Returns the pool the drop is now in.
	 */
	public static Optional<BloodPool> land(ServerLevel level, Vec3 from, Vec3 velocity, float ml, int tempers,
			ResourceLocation source, @Nullable ServerPlayer spiller) {
		Vec3 at = from;
		Vec3 motion = velocity;
		double travelled = 0.0D;
		for (int tick = 0; tick < SpillRules.MAX_FLIGHT_TICKS; tick++) {
			double flat = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
			boolean last = travelled + flat >= SpillRules.MAX_THROW;
			Vec3 next = at.add(last ? motion.scale((SpillRules.MAX_THROW - travelled) / flat) : motion);
			if (!loaded(level, at, next)) return Optional.empty();
			BlockHitResult hit = level.clip(new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY,
					CollisionContext.empty()));
			if (hit.getType() == HitResult.Type.BLOCK) {
				Optional<BloodPool> pool = BloodPools.spill(level, hit.getLocation(), hit.getDirection(), ml, tempers, source, spiller);
				pool.ifPresent(laid -> ManipulationVisuals.burst(level, ManipulationVisuals.Form.WOUND, hit.getLocation(),
						hit.getLocation(), BloodPoolRules.radius(laid.amount()), SpillRules.LANDING_CUE_TICKS));
				// The first blood a Harbinger spills opens the ground-blood page.
				if (pool.isPresent() && spiller != null) LiberKnowledgeHelper.unlockForSpill(spiller);
				return pool;
			}
			if (last) return Optional.empty();
			at = next;
			travelled += flat;
			motion = motion.subtract(0.0D, SpillRules.DROP_GRAVITY, 0.0D);
		}
		return Optional.empty();
	}

	/** Whether every chunk the segment from {@code a} to {@code b} can cross is already loaded. */
	private static boolean loaded(ServerLevel level, Vec3 a, Vec3 b) {
		int minX = Mth.floor(Math.min(a.x, b.x)) >> 4;
		int maxX = Mth.floor(Math.max(a.x, b.x)) >> 4;
		int minZ = Mth.floor(Math.min(a.z, b.z)) >> 4;
		int maxZ = Mth.floor(Math.max(a.z, b.z)) >> 4;
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				if (level.getChunkSource().getChunkNow(x, z) == null) return false;
			}
		}
		return true;
	}

	// ── Helpers ──

	/** Damage that is not a blow: what ticks on a body over time, and blood drawn out ({@link HemoDamageTypes#NOT_A_BLOW}). */
	private static boolean notAHit(DamageSource source) {
		return source.is(HemoDamageTypes.NOT_A_BLOW);
	}

	/** Blood drawn out of the body (a vial, Absorption): it went into the drawer, not onto the ground. */
	private static boolean drawn(DamageSource source) {
		return source.is(HemoDamageTypes.BLOOD_DRAW) || source.is(HemoDamageTypes.BLOOD_ABSORPTION);
	}

	/** The Harbinger a blow is credited to: its attacker, a projectile's owner, or whoever a summon or Drudge acts for. */
	@Nullable
	private static ServerPlayer credited(DamageSource source) {
		Entity attacker = source.getEntity();
		if (attacker instanceof LivingEntity living && !(attacker instanceof Player)) attacker = ManipulationCombatHelper.controller(living);
		return attacker instanceof ServerPlayer player && harbinger(player) ? player : null;
	}

	@Nullable
	private static ServerPlayer lastHurtBy(ServerLevel level, LivingEntity body) {
		Credit credit = LAST_HURT_BY.get(body.getUUID());
		if (credit == null) return null;
		if (level.getGameTime() - credit.at() > SpillRules.BLEED_CREDIT_TICKS) {
			LAST_HURT_BY.remove(body.getUUID());
			return null;
		}
		ServerPlayer player = level.getServer().getPlayerList().getPlayer(credit.harbinger());
		return harbinger(player) ? player : null;
	}

	private static void remember(UUID body, Credit credit) {
		LAST_HURT_BY.put(body, credit);
		if (LAST_HURT_BY.size() > PRUNE_AT) {
			LAST_HURT_BY.values().removeIf(old -> credit.at() - old.at() > SpillRules.BLEED_CREDIT_TICKS);
			LAST_HIT_ROLL.values().removeIf(old -> credit.at() - old >= SpillRules.HIT_ROLL_GAP_TICKS);
		}
	}

	/** Where the blow opened {@code victim}: the point of its box nearest the blow, at the height struck or its chest. */
	private static Vec3 wound(LivingEntity victim, DamageSource source) {
		Vec3 chest = chest(victim);
		Vec3 from = source.getSourcePosition();
		if (from == null) return chest;
		AABB box = victim.getBoundingBox();
		Entity direct = source.getDirectEntity();
		double y = direct != null && direct != source.getEntity() ? Mth.clamp(direct.getY(), box.minY, box.maxY) : chest.y;
		return new Vec3(Mth.clamp(from.x, box.minX, box.maxX), y, Mth.clamp(from.z, box.minZ, box.maxZ));
	}

	private static Vec3 chest(LivingEntity body) {
		return new Vec3(body.getX(), body.getY(SpillRules.CHEST_HEIGHT), body.getZ());
	}

	private static ResourceLocation kindOf(LivingEntity body) {
		return BuiltInRegistries.ENTITY_TYPE.getKey(body.getType());
	}

	// ── Session state ──

	public static void clearSessionState() {
		LAST_HURT_BY.clear();
		LAST_HIT_ROLL.clear();
		LAST_CAST_ROLL.clear();
	}

	public static void logout(Player player) {
		LAST_HURT_BY.remove(player.getUUID());
		LAST_HIT_ROLL.remove(player.getUUID());
		LAST_CAST_ROLL.remove(player.getUUID());
	}
}
