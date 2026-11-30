package com.vincenthuto.hemomancy.common.entity.projectile;

import net.minecraft.sounds.SoundEvent;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.manipulation.TemperDamageCarrier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class BloodNeedleEntity extends AbstractArrow implements CombatWeaponCarrierProjectile, TemperDamageCarrier {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> CORONATION_SWORD =
            net.minecraft.network.syncher.SynchedEntityData.defineId(BloodNeedleEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private static final net.minecraft.network.syncher.EntityDataAccessor<Byte> PIERCE_STYLE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(BloodNeedleEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.BYTE);
    /** Ferric needles cast by the Blood Needle family render as forged iron rather than glossy blood. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> FORGED =
            net.minecraft.network.syncher.SynchedEntityData.defineId(BloodNeedleEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private static final net.minecraft.network.syncher.EntityDataAccessor<org.joml.Vector3f> LAUNCH_VELOCITY =
            net.minecraft.network.syncher.SynchedEntityData.defineId(BloodNeedleEntity.class,
                    net.minecraft.network.syncher.EntityDataSerializers.VECTOR3);

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CORONATION_SWORD, false);
        builder.define(PIERCE_STYLE, (byte)0);
        builder.define(FORGED, false);
        builder.define(LAUNCH_VELOCITY, new org.joml.Vector3f());
    }

    // Spawn and motion packets clamp each axis to 3.9 blocks/tick. These projectiles fly faster, so the client would
    // simulate a slower, skewed flight and later jump to the server's; the true velocity rides in entity data instead.
    @Override
    public void shoot(double x, double y, double z, float velocity, float inaccuracy) {
        super.shoot(x, y, z, velocity, inaccuracy);
        syncLaunchVelocity();
    }

    protected void syncLaunchVelocity() {
        if (level().isClientSide) return;
        Vec3 motion = getDeltaMovement();
        entityData.set(LAUNCH_VELOCITY, new org.joml.Vector3f((float) motion.x, (float) motion.y, (float) motion.z));
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!LAUNCH_VELOCITY.equals(key) || level() == null || !level().isClientSide) return;
        org.joml.Vector3f velocity = entityData.get(LAUNCH_VELOCITY);
        if (velocity.lengthSquared() > 0) setDeltaMovement(velocity.x, velocity.y, velocity.z);
    }

    public boolean isCoronationSword() { return entityData.get(CORONATION_SWORD); }
    public boolean isLanceNeedle() { return entityData.get(PIERCE_STYLE) >= 3; }
    public float swordOpacity() { return Math.max(0, 1 - inGroundTime / 25F); }
    public void setCoronationSword(boolean sword) { entityData.set(CORONATION_SWORD, sword); }
    public boolean isForged() { return entityData.get(FORGED); }
    public void setForged(boolean forged) { entityData.set(FORGED, forged); }

    @Override
    protected void onHit(net.minecraft.world.phys.HitResult hit) {
        super.onHit(hit);
        if (isCoronationSword() && level() instanceof net.minecraft.server.level.ServerLevel server) {
            com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.burst(server,
                    com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form.ANIMUS_IMPACT,
                    hit.getLocation(), hit.getLocation().add(getDeltaMovement().normalize()), 1, 16);
        }
    }
	private ItemStack combatWeaponItem = ItemStack.EMPTY;
	private boolean bloodburstNeedle = false;
	private byte configuredPierceLevel;
	@Nullable
	private EnumBloodTemper damageTemper;
	@Nullable
	private EnumBloodTemper secondaryDamageTemper;

	public BloodNeedleEntity(EntityType<? extends BloodNeedleEntity> type, Level worldIn) {
		super(type, worldIn);
	}

	public BloodNeedleEntity(Level worldIn, double x, double y, double z) {
		super(EntityInit.blood_needle.get(), x, y, z, worldIn, new ItemStack(Items.ARROW), (ItemStack) null);
		this.pickup = Pickup.DISALLOWED;
	}

	public BloodNeedleEntity(Level worldIn, LivingEntity shooter) {
		this(worldIn, shooter, null);
	}

	public BloodNeedleEntity(Level worldIn, LivingEntity shooter, @Nullable ItemStack firedFromWeapon) {
		this(EntityInit.blood_needle.get(), worldIn, shooter, firedFromWeapon);
	}

	/**
	 * A needle shed by a manipulation. The held item still lends its temper through {@link #getCombatWeaponItem()},
	 * but vanilla arrow hooks never see it: no Sharpness, Piercing or post-attack enchantments ride the blood.
	 */
	public static BloodNeedleEntity fromManipulation(Level worldIn, LivingEntity shooter, @Nullable ItemStack heldItem) {
		BloodNeedleEntity needle = new BloodNeedleEntity(worldIn, shooter, null);
		needle.combatWeaponItem = CombatWeaponCarrierProjectile.copyOf(heldItem);
		return needle;
	}

	protected BloodNeedleEntity(EntityType<? extends BloodNeedleEntity> type, Level worldIn, LivingEntity shooter,
			@Nullable ItemStack firedFromWeapon) {
		super(type, shooter, worldIn, new ItemStack(Items.ARROW),
				firedFromWeapon != null && !firedFromWeapon.isEmpty() ? firedFromWeapon : null);
		this.pickup = Pickup.DISALLOWED;
		this.combatWeaponItem = CombatWeaponCarrierProjectile.copyOf(firedFromWeapon);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag compound) {
		super.addAdditionalSaveData(compound);
        compound.putBoolean("CoronationSword", isCoronationSword());
        compound.putBoolean("Forged", isForged());
		CombatWeaponCarrierProjectile.save(compound, this.combatWeaponItem, this.registryAccess());
		compound.putBoolean("BloodburstNeedle", this.bloodburstNeedle);
		compound.putByte("ConfiguredPierceLevel", configuredPierceLevel);
		if (damageTemper != null) compound.putString("DamageTemper", damageTemper.name());
		if (secondaryDamageTemper != null) {
			compound.putString("SecondaryDamageTemper", secondaryDamageTemper.name());
		}

	}

	@Override
	public ItemStack getCombatWeaponItem() {
		return this.combatWeaponItem;
	}

	@Override
	@Nullable
	public EnumBloodTemper getDamageTemper() {
		return damageTemper;
	}

	public void setDamageTemper(@Nullable EnumBloodTemper damageTemper) {
		this.damageTemper = damageTemper;
	}

	@Override
	@Nullable
	public EnumBloodTemper getSecondaryDamageTemper() {
		return secondaryDamageTemper;
	}

	public void setSecondaryDamageTemper(@Nullable EnumBloodTemper secondaryDamageTemper) {
		this.secondaryDamageTemper = secondaryDamageTemper;
	}

	/** FX-26: a blood needle is not an arrow, so it takes back the stuck arrow the base class leaves in what it hits. */
	@Override
	protected void onHitEntity(net.minecraft.world.phys.EntityHitResult result) {
		int arrows = result.getEntity() instanceof LivingEntity struck ? struck.getArrowCount() : 0;
		super.onHitEntity(result);
		if (result.getEntity() instanceof LivingEntity struck) struck.setArrowCount(arrows);
	}

	@Override
	protected void doPostHurtEffects(LivingEntity living) {
		super.doPostHurtEffects(living);
        if (com.vincenthuto.hemomancy.common.damage.SchoolDamage.projectileContext(this) == null)
            living.addEffect(new MobEffectInstance(EffectInit.blood_loss, 1000, 2));
		com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles.impact(
				living, damageTemper, secondaryDamageTemper, getDeltaMovement());
		Entity entity = living;
		if (entity instanceof LivingEntity) {
			applyBloodburstEffects((LivingEntity) entity);

		}
		// A barbed iron lance pins what it strikes; bosses shrug it off.
		if (isForged() && isLanceNeedle()
				&& !com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates.isBoss(living))
			living.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,
					com.vincenthuto.hemomancy.common.manipulation.ferric.ForgedNeedleRules.LANCE_PIN_TICKS,
					com.vincenthuto.hemomancy.common.manipulation.ferric.ForgedNeedleRules.LANCE_PIN_AMPLIFIER, false, true));

	}

	@Nonnull

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag compound) {
		super.readAdditionalSaveData(compound);
        setCoronationSword(compound.getBoolean("CoronationSword"));
        setForged(compound.getBoolean("Forged"));
		this.combatWeaponItem = CombatWeaponCarrierProjectile.load(compound, this.registryAccess());
		this.bloodburstNeedle = compound.getBoolean("BloodburstNeedle");
		configurePiercing(compound.getByte("ConfiguredPierceLevel"));
		this.damageTemper = readDamageTemper(compound);
		this.secondaryDamageTemper = readTemper(compound, "SecondaryDamageTemper");
	}

	public void setBloodburstNeedle(boolean bloodburstNeedle) {
		this.bloodburstNeedle = bloodburstNeedle;
	}

	public void configurePiercing(byte pierceLevel) {
		this.configuredPierceLevel = pierceLevel;
        entityData.set(PIERCE_STYLE,pierceLevel);
	}

	@Override
	public byte getPierceLevel() {
		return (byte) Math.max(super.getPierceLevel(), configuredPierceLevel);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.inGround && this.inGroundTime != 0 && this.inGroundTime >= 25) {
			this.level().broadcastEntityEvent(this, (byte) 0);
			this.remove(RemovalReason.KILLED);
		}

	}

	@Nullable
	private static EnumBloodTemper readDamageTemper(CompoundTag compound) {
		return readTemper(compound, "DamageTemper");
	}

	@Nullable
	private static EnumBloodTemper readTemper(CompoundTag compound, String key) {
		try {
			return compound.contains(key) ? EnumBloodTemper.valueOf(compound.getString(key)) : null;
		} catch (IllegalArgumentException ignored) {
			return null;
		}
	}

	private void applyBloodburstEffects(LivingEntity target) {
		if (!this.bloodburstNeedle) {
			return;
		}
		target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.HUNGER, 160, 1, false, true, true));
		target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WITHER, 100, 0, false, true, true));
	}

	/** Sound S3/S4: a needle, bolt, barb or harpoon landing (in a body or the ground) plays the needle hit. */
	@Override
	protected SoundEvent getDefaultHitGroundSoundEvent() {
		return SoundInit.MANIPULATION_BLOOD_NEEDLE_HIT.get();
	}
}
