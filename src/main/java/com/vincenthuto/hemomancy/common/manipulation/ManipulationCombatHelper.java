package com.vincenthuto.hemomancy.common.manipulation;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import com.vincenthuto.hemomancy.common.entity.boss.saint.SaintCompanion;
import com.vincenthuto.hemomancy.common.entity.summon.BloodConstructEntity;
import com.vincenthuto.hemomancy.common.entity.summon.BoundPuppeteerSummon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public final class ManipulationCombatHelper {
	private ManipulationCombatHelper() {
	}

	public static boolean allied(Player player, LivingEntity target) {
		if (target == player || player.isAlliedTo(target) || target.isAlliedTo(player)) return true;
		// a devotee woken to fight beside the challengers is every player's ally
		if (target instanceof SaintCompanion companion && companion.allegiance() == SaintCompanion.Allegiance.CHALLENGERS)
			return true;
		java.util.UUID owner = target instanceof OwnableEntity ownable ? ownable.getOwnerUUID()
				: target instanceof BoundPuppeteerSummon bound ? bound.hemomancy$getOwnerUUID() : null;
		if (player.getUUID().equals(owner)) return true;
		Player ownerPlayer = owner == null ? null : player.level().getPlayerByUUID(owner);
		return ownerPlayer != null && (player.isAlliedTo(ownerPlayer) || ownerPlayer.isAlliedTo(player))
				|| player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
				&& HematicCommandManager.isImpressed(target, serverPlayer);
	}

	public static boolean canHarm(Player player, LivingEntity target) {
		return canHarm(player, target, Reach.STRICT);
	}

	/**
	 * How far an effect reaches past {@link #canHarm(Player, LivingEntity)}. {@link #STRICT} is canHarm itself. The two
	 * Monster filters spare the caster's allies (G-2b) but still reach any monster whatever PvP says. The area damage
	 * from armour, Still Arts, Sheolic and Saprovitta asks STRICT (F-16).
	 *
	 * @param allies     also reach the caster's allies: itself excepted, its pets, teammates, its own and allied
	 *                   puppets, and mobs it has impressed
	 * @param anyPlayer  reach other players whatever PvP and team friendly fire say
	 * @param creative   reach players in creative mode
	 * @param spectators reach spectators
	 * @param dying      reach bodies already at zero health
	 */
	public record Reach(boolean allies, boolean anyPlayer, boolean creative, boolean spectators, boolean dying) {
		public static final Reach STRICT = new Reach(false, false, false, false, false);
		/** A {@code Monster.class} gather filtered on {@code isAlive}: every monster but the caster's allies (G-2b). */
		public static final Reach MONSTER_FILTER = new Reach(false, true, true, true, false);
		/** As {@link #MONSTER_FILTER}, but dying bodies are reached too. */
		public static final Reach MONSTER_FILTER_ANY_STATE = new Reach(false, true, true, true, true);

		boolean relational() {
			return !allies || !anyPlayer;
		}
	}

	/**
	 * Whether {@code caster}'s effect may reach {@code target}. Only a player caster can be held to allies or PvP; a
	 * Drudge or a scar's non-player wearer asks {@link #canHarmFor} instead.
	 */
	public static boolean canHarm(LivingEntity caster, LivingEntity target, Reach reach) {
		if (target == caster || !reach.dying() && !target.isAlive() || !reach.spectators() && target.isSpectator()) return false;
		// A marker armour stand (a map's hologram or anchor) has no body: vanilla never lets it be hurt, and nothing here may.
		if (marker(target)) return false;
		if (target instanceof Player other && !reach.creative() && other.isCreative()) return false;
		if (!reach.relational()) return true;
		if (!(caster instanceof Player player)) {
			throw new IllegalArgumentException("only a player caster can be held to allies or PvP: " + reach);
		}
		if (target instanceof Player other && !reach.anyPlayer() && !(player.canHarmPlayer(other)
				&& (player.getServer() == null || player.getServer().isPvpAllowed()))) return false;
		return reach.allies() || !allied(player, target);
	}

	/**
	 * Whether something acting for {@code source} (a construct, summon, projectile owner or effect holder) may harm
	 * {@code target}. When a player controls the source, that player's {@link #canHarm(Player, LivingEntity)} decides
	 * and Blood Constructs are spared. Otherwise the source's own team and, for a mob, its target or vanilla
	 * {@code canAttack} decide.
	 */
	public static boolean canHarmFor(LivingEntity source, LivingEntity target) {
		if (target instanceof BloodConstructEntity || target == source || !target.isAlive() || target.isSpectator() || marker(target)) return false;
		Boolean saintSide = saintSide(source, target);
		if (saintSide != null) return saintSide;
		LivingEntity controller = controller(source);
		if (controller instanceof Player player) return canHarm(player, target);
		if (target instanceof Player player && player.isCreative()) return false;
		if (source.isAlliedTo(target) || target.isAlliedTo(source)) return false;
		return !(source instanceof net.minecraft.world.entity.Mob mob) || mob.getTarget() == target || mob.canAttack(target);
	}

	/** A marker armour stand: no hitbox, never hurt (vanilla's {@code ArmorStand.hurt}). */
	private static boolean marker(LivingEntity target) {
		return target instanceof net.minecraft.world.entity.decoration.ArmorStand stand && stand.isMarker();
	}

	/**
	 * A Saint's trial sides: a CHALLENGERS companion harms only its Saint; a SAINT companion never harms its Saint or
	 * its Saint's other SAINT companions, nor does the Saint harm them. Null when neither side is a Saint's.
	 */
	private static Boolean saintSide(LivingEntity source, LivingEntity target) {
		if (source instanceof SaintCompanion companion) {
			if (companion.allegiance() == SaintCompanion.Allegiance.CHALLENGERS) {
				return target.getUUID().equals(companion.saintId());
			}
			if (target.getUUID().equals(companion.saintId())) return false;
			if (target instanceof SaintCompanion other && other.allegiance() == SaintCompanion.Allegiance.SAINT
					&& other.saintId().equals(companion.saintId())) return false;
			return null;
		}
		if (target instanceof SaintCompanion companion && companion.allegiance() == SaintCompanion.Allegiance.SAINT
				&& companion.saintId().equals(source.getUUID())) return false;
		return null;
	}

	/**
	 * Who acts for {@code entity}: the creator of a Blood Construct, the owner of a tamed, summoned or bound body (when
	 * that owner is a player in the same level), else the entity itself.
	 */
	public static LivingEntity controller(LivingEntity entity) {
		if (entity instanceof BloodConstructEntity construct && construct.getCreator() != null) return construct.getCreator();
		java.util.UUID id = entity instanceof OwnableEntity ownable ? ownable.getOwnerUUID()
				: entity instanceof BoundPuppeteerSummon bound ? bound.hemomancy$getOwnerUUID() : null;
		if (id != null && entity.level() instanceof ServerLevel level && level.getEntity(id) instanceof Player player) return player;
		return entity;
	}

	/**
	 * Auto-targeting only picks fights: monsters, mobs already hunting the caster, and players the caster may harm.
	 * Passive animals, pets and villagers stay out of a halo's or aneurysm's sights.
	 */
	public static boolean isHostileTarget(Player caster, LivingEntity e) {
		return canHarm(caster, e) && (e instanceof net.minecraft.world.entity.monster.Enemy
				|| e instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == caster
				|| e instanceof Player);
	}

	/** Whether a manipulation's caster may place or remove a block here, as with their own hands. */
	public static boolean mayAlter(Player p, net.minecraft.core.BlockPos pos) {
		return p.mayBuild() && p.level().mayInteract(p, pos);
	}

	public static Vec3 clipToGeometry(Entity caster, Vec3 end) {
		return caster.level().clip(new ClipContext(caster.getEyePosition(), end,
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster)).getLocation();
	}

	public static boolean safeLanding(Player player, net.minecraft.core.BlockPos pos) {
		Level world = player.level();
		if (!world.hasChunkAt(pos) || world.isOutsideBuildHeight(pos) || world.isOutsideBuildHeight(pos.above())
				|| !world.getWorldBorder().isWithinBounds(pos)) return false;
		Vec3 destination = Vec3.atBottomCenterOf(pos);
		var box = player.getBoundingBox().move(destination.subtract(player.position()));
		var floor = world.getBlockState(pos.below());
		return world.noCollision(player, box) && !world.containsAnyLiquid(box)
				&& floor.isFaceSturdy(world, pos.below(), net.minecraft.core.Direction.UP)
				&& !floor.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK)
				&& !floor.is(net.minecraft.world.level.block.Blocks.CAMPFIRE)
				&& !floor.is(net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE)
				&& !world.getBlockState(pos).is(net.minecraft.tags.BlockTags.FIRE);
	}

	public static boolean visible(Player player, LivingEntity target) {
		return player.level().clip(new ClipContext(player.getEyePosition(), target.getEyePosition(),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
	}

	public static List<LivingEntity> hostileTargets(Player player, Level world, double range) {
		return world.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range),
				target -> canHarm(player, target));
	}

	public static LivingEntity aimedTarget(Player player, Level world, double range, double dot) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		return hostileTargets(player, world, range).stream().filter(target -> {
			Vec3 delta = target.getEyePosition().subtract(eye);
			return delta.lengthSqr() > 0.001D && look.dot(delta.normalize()) >= dot && visible(player, target);
		}).min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
	}

	/**
	 * Every creature {@code player} may harm whose box, grown by {@code radius}, a swept segment crosses: what a strand
	 * swinging through the air strikes this tick (core-loop Track 12). Each segment is {@code {from, to}}. A creature
	 * the caster may not harm is never gathered, so it neither takes the hit nor shields the one behind it.
	 */
	public static List<LivingEntity> swept(Player player, List<Vec3[]> segments, double radius) {
		if (segments.isEmpty()) return List.of();
		net.minecraft.world.phys.AABB bounds = null;
		for (Vec3[] segment : segments) {
			net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(segment[0], segment[1]);
			bounds = bounds == null ? box : bounds.minmax(box);
		}
		return player.level().getEntitiesOfClass(LivingEntity.class, bounds.inflate(radius + 1.0D),
				target -> canHarm(player, target) && crossed(target.getBoundingBox().inflate(radius), segments));
	}

	private static boolean crossed(net.minecraft.world.phys.AABB box, List<Vec3[]> segments) {
		for (Vec3[] segment : segments) {
			if (box.contains(segment[0]) || box.contains(segment[1]) || box.clip(segment[0], segment[1]).isPresent()) return true;
		}
		return false;
	}

	/**
	 * Every creature {@code player} may harm and can see within a cone from {@code origin} along {@code axis}, out to
	 * {@code range}, whose half-angle has cosine {@code minDot}: the one shared cone gather (core-loop Track 12).
	 */
	public static List<LivingEntity> cone(Player player, Vec3 origin, Vec3 axis, double range, double minDot) {
		Vec3 unit = axis.lengthSqr() < 1.0E-8D ? player.getLookAngle() : axis.normalize();
		return player.level().getEntitiesOfClass(LivingEntity.class,
				new net.minecraft.world.phys.AABB(origin, origin).inflate(range + 1.0D),
				target -> canHarm(player, target) && inCone(origin, unit, target, range, minDot) && visible(player, target));
	}

	private static boolean inCone(Vec3 origin, Vec3 unit, LivingEntity target, double range, double minDot) {
		Vec3 centre = target.getBoundingBox().getCenter();
		Vec3 to = centre.subtract(origin);
		double distance = to.length();
		double reachable = range + target.getBbWidth() * 0.5D;
		if (distance > reachable) return false;
		return distance < 1.0E-4D || unit.dot(to.scale(1.0D / distance)) >= minDot;
	}

	public static boolean hostileProjectile(Player player, net.minecraft.world.entity.projectile.Projectile projectile) {
		Entity owner = projectile.getOwner();
		return owner != player && (!(owner instanceof LivingEntity living) || canHarm(player, living));
	}

	/**
	 * The one way a move makes a creature forget whom it was after (blood moveset, stage 3): its target and its last
	 * attacker are dropped, and a brain-driven creature's attack-target memory is erased with them. It may pick a target
	 * again on its next look round; a move that keeps it from doing so (a window in which it cannot take the caster
	 * again) keeps that rule itself.
	 */
	public static void untarget(net.minecraft.world.entity.Mob mob) {
		if (mob == null) return;
		mob.setTarget(null);
		mob.setLastHurtByMob(null);
		mob.getBrain().eraseMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.ATTACK_TARGET);
	}

	public static double distanceToSegment(Vec3 point, Vec3 start, Vec3 end) {
		Vec3 line = end.subtract(start);
		double t = Math.max(0, Math.min(1, point.subtract(start).dot(line) / Math.max(1.0E-12D, line.lengthSqr())));
		return point.distanceTo(start.add(line.scale(t)));
	}

	public static boolean hurt(BloodManipulation manipulation, Player player, LivingEntity target,
			ServerLevel level, float amount) {
        return hurt(manipulation, player, target, level, amount, 0, 1);
    }

    public static boolean hurt(BloodManipulation manipulation, Player player, LivingEntity target,
            ServerLevel level, float amount, int duration, int levels) {
        if (!canHarm(player, target)) return false;
		return ManipulationParticles.hurt(manipulation, target,
                com.vincenthuto.hemomancy.common.damage.SchoolDamage.attributed(level.damageSources().magic(),
                        com.vincenthuto.hemomancy.common.damage.SchoolDamage.context(manipulation, player).withApplication(duration, levels), player), amount);
	}
}
