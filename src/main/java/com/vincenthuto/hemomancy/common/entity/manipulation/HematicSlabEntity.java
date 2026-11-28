package com.vincenthuto.hemomancy.common.entity.manipulation;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The Hematic Slab (blood moveset, stage 3): a slab of the caster's blood raised from a floor by Animus's school guard,
 * standing only while the guard feeds it. It is solid to bodies and projectiles; every strike on it is taken whole and
 * paid for by its caster ({@link HematicSlabs#strike}) until its pool is spent and it bursts. Let go, it topples away
 * from the caster onto the strip before it. It edits no block.
 *
 * <p>Server-driven and never saved: the session ({@link HematicSlabs}) moves its foot and decides its fall or burst, and a
 * slab whose caster or session is gone discards itself. The client reads its phase, the tick the phase began, its
 * facing, its pool and the tick it was last struck, for the look.
 */
public final class HematicSlabEntity extends Entity {
	private static final EntityDataAccessor<Integer> OWNER_ID =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.INT);
	/** The yaw the slab's face looks along: toward its caster. */
	private static final EntityDataAccessor<Float> FACING =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Byte> PHASE =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Integer> PHASE_START =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> POOL =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> STRUCK_AT =
			SynchedEntityData.defineId(HematicSlabEntity.class, EntityDataSerializers.INT);

	@Nullable private UUID owner;
	private boolean landed;

	public HematicSlabEntity(EntityType<? extends HematicSlabEntity> type, Level level) {
		super(type, level);
		setNoGravity(true);
	}

	/** Raises the slab for {@code caster} with its foot at {@code foot}, facing them. */
	public void raise(ServerPlayer caster, Vec3 foot) {
		this.owner = caster.getUUID();
		entityData.set(OWNER_ID, caster.getId());
		entityData.set(POOL, (float) HematicSlabRules.POOL);
		setPhase(HematicSlabRules.Phase.RAISE);
		moveFoot(foot, caster.position());
	}

	/** Moves the slab's foot to {@code foot}, turned to face {@code caster}. */
	public void moveFoot(Vec3 foot, Vec3 caster) {
		Vec3 toward = new Vec3(caster.x - foot.x, 0.0D, caster.z - foot.z);
		if (toward.lengthSqr() > 1.0E-6D) {
			entityData.set(FACING, (float) Math.toDegrees(Math.atan2(-toward.x, toward.z)));
		}
		setPos(foot.x, foot.y, foot.z);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER_ID, -1);
		builder.define(FACING, 0.0F);
		builder.define(PHASE, (byte) HematicSlabRules.Phase.RAISE.ordinal());
		builder.define(PHASE_START, 0);
		builder.define(POOL, (float) HematicSlabRules.POOL);
		builder.define(STRUCK_AT, Integer.MIN_VALUE);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
		super.onSyncedDataUpdated(key);
		if (FACING.equals(key)) setBoundingBox(makeBoundingBox());
	}

	// ── What the look reads ──

	/** The caster's entity id on this side; -1 before it is raised. */
	public int ownerId() {
		return entityData.get(OWNER_ID);
	}

	@Nullable
	public UUID owner() {
		return owner;
	}

	public float facing() {
		return entityData.get(FACING);
	}

	public HematicSlabRules.Phase phase() {
		return HematicSlabRules.Phase.byId(entityData.get(PHASE));
	}

	/** Ticks since the phase began. */
	public int phaseAge() {
		return Math.max(0, tickCount - entityData.get(PHASE_START));
	}

	/** Points the slab still soaks before it bursts. */
	public float pool() {
		return entityData.get(POOL);
	}

	/** Ticks since the slab was last struck; a large number when never. */
	public int sinceStruck() {
		int struck = entityData.get(STRUCK_AT);
		return struck == Integer.MIN_VALUE ? Integer.MAX_VALUE : Math.max(0, tickCount - struck);
	}

	/** Whether the slab still stands and soaks: rising or held. */
	public boolean standing() {
		HematicSlabRules.Phase phase = phase();
		return !isRemoved() && (phase == HematicSlabRules.Phase.RAISE || phase == HematicSlabRules.Phase.HOLD);
	}

	/** The unit vector from the slab's face away from its caster: the way it falls. */
	public Vec3 away() {
		double radians = Math.toRadians(facing());
		return new Vec3(Math.sin(radians), 0.0D, -Math.cos(radians));
	}

	// ── Driven by the session ──

	/** A strike took {@code points} off the pool; returns the pool left. */
	public float soak(double points) {
		float left = (float) HematicSlabRules.poolAfter(pool(), points);
		entityData.set(POOL, left);
		entityData.set(STRUCK_AT, tickCount);
		return left;
	}

	/** The slab topples away from its caster; it lands on the strip {@link HematicSlabRules#FALL_TICKS} later. */
	public void fall() {
		if (!standing()) return;
		setPhase(HematicSlabRules.Phase.FALL);
	}

	/** The slab bursts where it stands: a splash, no hit. */
	public void burst() {
		if (phase() == HematicSlabRules.Phase.BURST) return;
		setPhase(HematicSlabRules.Phase.BURST);
	}

	private void setPhase(HematicSlabRules.Phase phase) {
		entityData.set(PHASE, (byte) phase.ordinal());
		entityData.set(PHASE_START, tickCount);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		ServerPlayer caster = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
		HematicSlabRules.Phase phase = phase();
		int age = phaseAge();
		switch (phase) {
			case RAISE, HOLD -> {
				if (caster == null || !HematicSlabs.owns(caster, this)) {
					discard();
					return;
				}
				if (phase == HematicSlabRules.Phase.RAISE && age >= HematicSlabRules.RAISE_TICKS) setPhase(HematicSlabRules.Phase.HOLD);
				// A slab whose foot loses its floor falls.
				if (!footed(level)) HematicSlabs.fall(caster);
			}
			case FALL -> {
				if (!landed && age >= HematicSlabRules.FALL_TICKS) {
					landed = true;
					if (caster != null) land(level, caster);
				}
				if (age >= HematicSlabRules.FALL_TICKS + HematicSlabRules.SPLASH_TICKS) discard();
			}
			case BURST -> {
				if (age >= HematicSlabRules.SPLASH_TICKS) discard();
			}
		}
	}

	/** Whether the block under the foot still offers a sturdy top. */
	private boolean footed(ServerLevel level) {
		BlockPos below = BlockPos.containing(getX(), getY() - 0.5D, getZ());
		return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
	}

	/** The fall lands: every body the caster may harm in the strip takes the hit and is knocked away. */
	private void land(ServerLevel level, ServerPlayer caster) {
		Vec3 away = away();
		Vec3 across = new Vec3(-away.z, 0.0D, away.x);
		Vec3 foot = position();
		float damage = (float) (HematicSlabRules.FALL_DAMAGE * SkillPointHelper.getCrimsonMasteryMultiplier(caster));
		AABB reach = new AABB(foot, foot).inflate(HematicSlabRules.WIDTH / 2.0D + HematicSlabRules.STRIP_DEPTH,
				HematicSlabRules.HEIGHT, HematicSlabRules.WIDTH / 2.0D + HematicSlabRules.STRIP_DEPTH);
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, reach,
				body -> body != caster && body.isAlive() && ManipulationCombatHelper.canHarm(caster, body))) {
			Vec3 offset = body.position().subtract(foot);
			if (!HematicSlabRules.inFallStrip(offset.dot(away), offset.dot(across))) continue;
			if (ManipulationCombatHelper.hurt(ManipulationInit.hematic_slab.get(), caster, body, level, damage)) {
				body.knockback(HematicSlabRules.FALL_KNOCKBACK, -away.x, -away.z);
				if (body instanceof ServerPlayer struck) struck.hurtMarked = true;
			}
		}
	}

	// ── Solid, struck ──

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (level().isClientSide || !standing() || isInvulnerableTo(source)) return false;
		if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)) return false;
		Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
		if (attacker == null || owner == null || !(level() instanceof ServerLevel level)) return false;
		ServerPlayer caster = level.getServer().getPlayerList().getPlayer(owner);
		// The caster's own blows, and anyone the caster may not harm, pass without a cost.
		if (caster == null || attacker == caster) return false;
		if (attacker instanceof LivingEntity living && !ManipulationCombatHelper.canHarmFor(caster, living)) return false;
		HematicSlabs.strike(caster, this, HematicSlabRules.points(amount, source.getDirectEntity() instanceof Projectile));
		return true;
	}

	@Override
	public boolean isPickable() {
		return standing();
	}

	@Override
	public boolean canBeCollidedWith() {
		return standing();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	/** Thin along its facing, its width across it, snapped to the nearer axis. */
	@Override
	protected AABB makeBoundingBox() {
		if (entityData == null) return super.makeBoundingBox();
		double radians = Math.toRadians(facing());
		boolean facesAlongX = Math.abs(Math.sin(radians)) > Math.abs(Math.cos(radians));
		double halfThin = HematicSlabRules.THICKNESS / 2.0D;
		double halfWide = HematicSlabRules.WIDTH / 2.0D;
		double hx = facesAlongX ? halfThin : halfWide;
		double hz = facesAlongX ? halfWide : halfThin;
		Vec3 at = position();
		return new AABB(at.x - hx, at.y, at.z - hz, at.x + hx, at.y + HematicSlabRules.HEIGHT, at.z + hz);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		// Never saved.
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		// Never saved.
	}
}
