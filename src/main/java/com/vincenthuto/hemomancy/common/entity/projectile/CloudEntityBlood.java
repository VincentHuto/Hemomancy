package com.vincenthuto.hemomancy.common.entity.projectile;

import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondenseRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.entity.summon.BloodConstructEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.damage.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class CloudEntityBlood extends BloodConstructEntity {
	private static final EntityDataAccessor<Float> EFFECT_RADIUS = SynchedEntityData.defineId(
			CloudEntityBlood.class, EntityDataSerializers.FLOAT);
	/** A condensed cloud's fed ticks, for the feed's look (blood moveset, stage 3); 0 for any other cloud. */
	private static final EntityDataAccessor<Integer> FED_TICKS = SynchedEntityData.defineId(
			CloudEntityBlood.class, EntityDataSerializers.INT);
	/** The tick a condensed cloud's burst began, or -1 while it is fed. */
	private static final EntityDataAccessor<Integer> BURST_START = SynchedEntityData.defineId(
			CloudEntityBlood.class, EntityDataSerializers.INT);
	/** Whether the cloud is condensed, synced so the look can tell a fed cloud from a lobbed one. */
	private static final EntityDataAccessor<Boolean> CONDENSED = SynchedEntityData.defineId(
			CloudEntityBlood.class, EntityDataSerializers.BOOLEAN);
	/** The entity id of the caster feeding a condensed cloud, so the look can run the feed from their Staff; -1 else. */
	private static final EntityDataAccessor<Integer> CONDENSER_ID = SynchedEntityData.defineId(
			CloudEntityBlood.class, EntityDataSerializers.INT);
	public float deathTicks = 1;
	@Nullable
	private UUID creatorId;
	@Nullable
	private EnumBloodTemper damageTemper;
	@Nullable
	private EnumBloodTemper secondaryDamageTemper;
	private int durationTicks = 100;
	private Mode mode = Mode.STATIC;
	static final String DAMAGE_MULTIPLIER_TAG = "DamageMultiplier";
	/** Caster's Crimson Mastery captured at cast time; scales the tick and bolt damage. */
	private float damageMultiplier = 1.0F;
	/** Targets this cloud has already struck: the first strike is the cast's direct hit, the rest are its periodic tail. */
	private final Set<UUID> struck = new HashSet<>();
	/** A condensed cloud's rain: its interval, the tick it last fell, the tick it was last fed, and when the burst ends. */
	private int rainInterval = BloodCloudCondenseRules.SLOW_INTERVAL;
	private int lastRain;
	private int lastFed;
	private int burstEnd = -1;

	public CloudEntityBlood(EntityType<? extends CloudEntityBlood> type, Level worldIn) {
		super(type, worldIn);

	}

	public CloudEntityBlood(EntityType<? extends CloudEntityBlood> type, Level worldIn, LivingEntity creator) {
		super(type, worldIn);
		this.creator = creator;
		this.creatorId = creator != null ? creator.getUUID() : null;
	}

	public void setDamageTempers(@Nullable EnumBloodTemper damageTemper,
			@Nullable EnumBloodTemper secondaryDamageTemper) {
		this.damageTemper = damageTemper;
		this.secondaryDamageTemper = secondaryDamageTemper;
	}

	public void setDamageMultiplier(float multiplier) {
		this.damageMultiplier = Float.isFinite(multiplier) && multiplier > 0 ? multiplier : 1.0F;
	}

	public float getDamageMultiplier() {
		return damageMultiplier;
	}

	static float readDamageMultiplier(CompoundTag tag) {
		float stored = tag.contains(DAMAGE_MULTIPLIER_TAG) ? tag.getFloat(DAMAGE_MULTIPLIER_TAG) : 1.0F;
		return Float.isFinite(stored) && stored > 0 ? stored : 1.0F;
	}

	public void configure(double radius, int durationTicks, Mode mode) {
		this.entityData.set(EFFECT_RADIUS, (float) Math.max(0.5D, radius));
		this.durationTicks = Math.max(1, durationTicks);
		this.mode = mode != null ? mode : Mode.STATIC;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(EFFECT_RADIUS, 1.25F);
		builder.define(FED_TICKS, 0);
		builder.define(BURST_START, -1);
		builder.define(CONDENSED, false);
		builder.define(CONDENSER_ID, -1);
	}

	// ── Condensed (blood moveset, stage 3: the Blood Cloud family's held heavy) ──

	/**
	 * The cloud is condensed where it stands for {@code owner}'s hold: it never moves again, lives only while fed and
	 * rains at its fed interval, each drop a direct hit. Works on a new cloud and on the owner's own standing lob, whose
	 * timer stops. Returns false for a cloud that cannot be taken (a Tempest, or one already bursting).
	 */
	public boolean condense(LivingEntity owner) {
		if (mode == Mode.TEMPEST || bursting()) return false;
		this.creator = owner;
		this.creatorId = owner != null ? owner.getUUID() : null;
		this.mode = Mode.CONDENSED;
		this.durationTicks = Integer.MAX_VALUE;
		this.lastFed = tickCount;
		this.lastRain = tickCount;
		entityData.set(CONDENSED, true);
		entityData.set(CONDENSER_ID, owner != null ? owner.getId() : -1);
		setNoGravity(true);
		setDeltaMovement(Vec3.ZERO);
		return true;
	}

	/** One fed tick of a condensed cloud: its radius, its rain's interval and how long it has been fed. */
	public void feed(double radius, int intervalTicks, int fedTicks) {
		if (mode != Mode.CONDENSED || bursting()) return;
		entityData.set(EFFECT_RADIUS, (float) Math.max(0.5D, radius));
		this.rainInterval = Math.max(1, intervalTicks);
		this.lastFed = tickCount;
		entityData.set(FED_TICKS, Math.max(0, fedTicks));
	}

	/** The cloudburst: the condensed cloud rains out over {@code ticks} at half its interval, then is gone. */
	public void rainOut(int ticks) {
		if (mode != Mode.CONDENSED || bursting()) return;
		this.rainInterval = BloodCloudCondenseRules.burstInterval(rainInterval);
		this.burstEnd = tickCount + Math.max(1, ticks);
		entityData.set(BURST_START, tickCount);
	}

	/** The condensed cloud breaks into a Sanguine Tempest where it is: hands-free, for {@code ticks}. */
	public void becomeTempest(double radius, int ticks) {
		this.mode = Mode.TEMPEST;
		this.burstEnd = -1;
		this.durationTicks = tickCount + Math.max(1, ticks);
		entityData.set(EFFECT_RADIUS, (float) Math.max(0.5D, radius));
		entityData.set(CONDENSED, false);
		entityData.set(CONDENSER_ID, -1);
		entityData.set(BURST_START, -1);
	}

	public boolean condensed() {
		return entityData.get(CONDENSED);
	}

	/** The entity id of the caster feeding this condensed cloud on this side; -1 when none. */
	public int condenserId() {
		return entityData.get(CONDENSER_ID);
	}

	/** Whether a condensed cloud is raining out. */
	public boolean bursting() {
		return entityData.get(BURST_START) >= 0;
	}

	/** Ticks since the burst began; 0 while fed. */
	public int burstAge() {
		int start = entityData.get(BURST_START);
		return start < 0 ? 0 : Math.max(0, tickCount - start);
	}

	public int fedTicks() {
		return entityData.get(FED_TICKS);
	}

	public double radius() {
		return effectRadius();
	}

	public Mode mode() {
		return mode;
	}

	/** Whether {@code player} cast this cloud. */
	public boolean castBy(Player player) {
		return player != null && player.getUUID().equals(creatorId);
	}

	/** A condensed cloud's rain: on its interval, a direct Animus hit on each harmable body under it. */
	private void rain() {
		if (!(level() instanceof ServerLevel server) || !(creator instanceof Player owner)) return;
		if (tickCount - lastRain < rainInterval) return;
		lastRain = tickCount;
		double radius = effectRadius();
		AABB below = new AABB(getX(), getY(), getZ(), getX(), getY() - 10.0D, getZ()).inflate(radius, 1, radius);
		float damage = (float) (BloodCloudCondenseRules.RAIN_DAMAGE * damageMultiplier);
		for (LivingEntity body : server.getEntitiesOfClass(LivingEntity.class, below,
				body -> body != owner && body.isAlive() && !(body instanceof BloodConstructEntity))) {
			com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper.hurt(
					com.vincenthuto.hemomancy.common.init.ManipulationInit.blood_cloud.get(), owner, body, server, damage);
		}
	}

	@Override
	public boolean shouldBeSaved() {
		// A condensed cloud lives only while its caster feeds it, so it never outlives the server.
		return mode != Mode.CONDENSED && super.shouldBeSaved();
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (creatorId != null) tag.putUUID("Creator", creatorId);
		if (damageTemper != null) tag.putString("DamageTemper", damageTemper.name());
		if (secondaryDamageTemper != null) {
			tag.putString("SecondaryDamageTemper", secondaryDamageTemper.name());
		}
		tag.putDouble("EffectRadius", effectRadius());
		tag.putInt("DurationTicks", durationTicks);
		tag.putString("CloudMode", mode.name());
		tag.putFloat(DAMAGE_MULTIPLIER_TAG, damageMultiplier);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		creatorId = tag.hasUUID("Creator") ? tag.getUUID("Creator") : null;
		damageTemper = readTemper(tag, "DamageTemper");
		secondaryDamageTemper = readTemper(tag, "SecondaryDamageTemper");
		if (tag.contains("EffectRadius")) entityData.set(EFFECT_RADIUS,
				(float) Math.max(0.5D, tag.getDouble("EffectRadius")));
		if (tag.contains("DurationTicks")) durationTicks = tag.getInt("DurationTicks");
		damageMultiplier = readDamageMultiplier(tag);
		if (tag.contains("CloudMode")) {
			try {
				mode = Mode.valueOf(tag.getString("CloudMode"));
			} catch (IllegalArgumentException ignored) {
				mode = Mode.STATIC;
			}
		}
	}

    private net.minecraft.world.damagesource.DamageSource cloudDamage(net.minecraft.world.damagesource.DamageSource nativeSource,
            boolean firstContact) {
        SchoolHitContext hit = SchoolDamage.projectileContext(this);
        if (hit == null && damageTemper != null) {
            hit = SchoolHitContext.direct(com.vincenthuto.hemomancy.Hemomancy.rloc("blood_cloud"),
                    damageTemper, secondaryDamageTemper, creator);
            SchoolDamage.capture(this, hit);
        }
        if (hit == null) return nativeSource;
        // The cast's own context applies the school state; one root attack means it lands once per target.
        SchoolHitContext kind = firstContact && hit.kind() == SchoolHitContext.Kind.DIRECT ? hit
                : hit.child(SchoolHitContext.Kind.PERIODIC);
        return SchoolDamage.attributed(SchoolDamage.projectileSource(nativeSource, this, creator), kind, creator);
    }

    private void strike(LivingEntity target, net.minecraft.world.damagesource.DamageSource nativeSource, float amount) {
        boolean first = !struck.contains(target.getUUID());
        if (target.hurt(cloudDamage(nativeSource, first), amount) && first) struck.add(target.getUUID());
    }


	@Override
	public void aiStep() {
		super.aiStep();
		resolveCreator();
		if (mode == Mode.CONDENSED) {
			// It never moves after forming; its rain is its fed interval's, each drop a direct hit.
			setDeltaMovement(Vec3.ZERO);
			if (!level().isClientSide) rain();
			return;
		}
		// Prevents it from falling
		Vec3 vector3d = this.getDeltaMovement();
		if (!this.onGround() && vector3d.y < 0.0D) {
			this.setDeltaMovement(vector3d.multiply(1.0D, 0.0D, 1.0D));
		}

		double x = this.getX();
		double y = this.getY();
		double offY = this.getY() - 10.0d;
		double z = this.getZ();
		AABB scanBelow = new AABB(x, y, z, x, offY, z).inflate(effectRadius(), 1, effectRadius());
		List<LivingEntity> entList = level().getEntitiesOfClass(LivingEntity.class, scanBelow);
		for (LivingEntity ent : entList) {
			if (ent != null) {
				if (ent != creator && ent != this && (creator == null || !creator.isAlliedTo(ent))) {
					if (!(ent instanceof BloodConstructEntity)) {
                        if (!level().isClientSide && (creator == null || ManipulationCombatHelper.canHarmFor(creator, ent)))
                            strike(ent, ent.damageSources().generic(), 2 * damageMultiplier);
					}
				}
			}
		}
		if (!level().isClientSide && mode == Mode.PURSUING) pursueTarget();
		if (!level().isClientSide && mode == Mode.TEMPEST && tickCount % 20 == 0) strikeTarget();
	}

	private void resolveCreator() {
		if (creator != null || creatorId == null || !(level() instanceof ServerLevel server)) return;
		if (server.getEntity(creatorId) instanceof LivingEntity living) creator = living;
	}

	@Nullable
	private static EnumBloodTemper readTemper(CompoundTag tag, String key) {
		try {
			return tag.contains(key) ? EnumBloodTemper.valueOf(tag.getString(key)) : null;
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	@Override
	public void tick() {
		super.tick();
        if (!level().isClientSide && tickCount % 20 == 1) {
            com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.attached(this,
                    com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.CLOUD,
                    effectRadius(), Math.min(25, durationTicks-tickCount), mode.ordinal()+1);
        }
		if (!level().isClientSide && mode == Mode.CONDENSED) {
			// Nobody fed it a moment: its caster let go, died or left, so it rains out.
			if (!bursting() && tickCount - lastFed > BloodCloudCondenseRules.UNFED_GRACE_TICKS) {
				rainOut(BloodCloudCondenseRules.RAIN_OUT_TICKS);
			}
			if (burstEnd >= 0 && tickCount >= burstEnd) this.remove(RemovalReason.KILLED);
			return;
		}
		if (!level().isClientSide && tickCount > durationTicks) {
			this.remove(RemovalReason.KILLED);
		}
	}

	private void pursueTarget() {
		LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12),
				candidate -> candidate != this && candidate != creator && candidate.isAlive()
						&& (creator == null || ManipulationCombatHelper.canHarmFor(creator, candidate))).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (target == null) {
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		Vec3 direction = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
		setDeltaMovement(direction.lengthSqr() > 0.001D ? direction.normalize().scale(0.08D) : Vec3.ZERO);
	}

	private void strikeTarget() {
		if (!(level() instanceof ServerLevel server)) return;
		LivingEntity target = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(effectRadius()),
				candidate -> candidate != this && candidate != creator && candidate.isAlive()
						&& (creator == null || ManipulationCombatHelper.canHarmFor(creator, candidate))).stream()
				.min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
		if (target == null) return;
        com.vincenthuto.hutoslib.common.lightning.LightningTesterSpawner.spawn(server, position().add(0,.4,0), target.getEyePosition(),
                new com.vincenthuto.hutoslib.common.lightning.LightningTestConfig(
                        com.vincenthuto.hutoslib.common.lightning.LightningTestConfig.Backend.BOLT,
                        0xBB800B24,0xBB800B24,0xFFF3ACAF,16F,0F,0F,0F,.25F,1F,10,3,.12F,.035F,
                        true,getUUID().getLeastSignificantBits() ^ tickCount,false,20));
        server.playSound(null,target.blockPosition(),net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_THUNDER,
                net.minecraft.sounds.SoundSource.WEATHER,10000F,.8F+random.nextFloat()*.2F);
        server.playSound(null,target.blockPosition(),net.minecraft.sounds.SoundEvents.LIGHTNING_BOLT_IMPACT,
                net.minecraft.sounds.SoundSource.WEATHER,2F,.5F+random.nextFloat()*.2F);
        strike(target, server.damageSources().magic(), 4 * damageMultiplier);
	}

	private double effectRadius() {
		return entityData.get(EFFECT_RADIUS);
	}

	public enum Mode {
		STATIC,
		PURSUING,
		TEMPEST,
		/** Fed in place by the Blood Cloud family's hold (blood moveset, stage 3); never saved. */
		CONDENSED
	}

	@Override
	protected void tickDeath() {
		deathTicks -= 0.05;
		if (this.deathTicks <= 0.1) {
			if (level().isClientSide) {
				playConstructDissolutionSound();

			}
		}
		if (this.deathTicks <= 0.1 && !this.level().isClientSide) {
			this.remove(RemovalReason.KILLED);
		}

	}
}
