package com.vincenthuto.hemomancy.common.entity.mob.animal;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/**
 * The Hollowhind (the female) and the Hollowhart (the male): one kind with a sex. A deer killed and drained of its
 * blood, then raised by the infection; gaunt and bloodless, its raised vein and blood-crystal growths pulsing. Flees
 * when attacked. The sex is rolled once, on the server, when the animal is first made (so a spawn egg's and a brood's
 * young get one too), and a saved value wins on load.
 */
public class HollowhindEntity extends PathfinderMob {
	/** The saved and synced sex flag; a kept specimen's NBT carries it too. */
	public static final String TAG_HART = "Hart";
	public static final String HART_NAME = "entity.hemomancy.hollowhart";
	private static final EntityDataAccessor<Boolean> HART = SynchedEntityData.defineId(HollowhindEntity.class,
			EntityDataSerializers.BOOLEAN);

	public static AttributeSupplier.Builder setAttributes() {
		return Mob.createMobAttributes()
				.add(Attributes.MAX_HEALTH, 10.0D)
				.add(Attributes.MOVEMENT_SPEED, 0.25D);
	}

	public HollowhindEntity(EntityType<? extends HollowhindEntity> type, Level worldIn) {
		super(type, worldIn);
		if (!worldIn.isClientSide()) rollSex(random);
	}

	/** Even odds of either sex. */
	public void rollSex(RandomSource roll) {
		setHart(roll.nextBoolean());
	}

	public boolean isHart() {
		return entityData.get(HART);
	}

	public void setHart(boolean hart) {
		entityData.set(HART, hart);
	}

	/** Whether a kept specimen's saved NBT is a hart, so a jar or vat names it rightly. */
	public static boolean isKeptHart(CompoundTag specimen) {
		return specimen.getString("id").equals(Hemomancy.rloc("hollowhind").toString())
				&& specimen.getBoolean(TAG_HART);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(HART, false);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean(TAG_HART, isHart());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains(TAG_HART, Tag.TAG_BYTE)) setHart(tag.getBoolean(TAG_HART));
	}

	@Override
	public Component getTypeName() {
		return isHart() ? Component.translatable(HART_NAME) : super.getTypeName();
	}

	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(1, new PanicGoal(this, 1.8D));
		this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7D));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
	}

	public static boolean canSpawnHere(EntityType<? extends HollowhindEntity> type, LevelAccessor world,
			MobSpawnType spawnReason, BlockPos pos, RandomSource random) {
		BlockPos below = pos.below();
		return world.getBlockState(below).isSolidRender(world, below)
				&& (!world.dimensionType().hasSkyLight() || world.getRawBrightness(pos, 0) > 8);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundInit.ENTITY_HOLLOWHIND_AMBIENT.get();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundInit.ENTITY_HOLLOWHIND_DEATH.get();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource damageSourceIn) {
		return SoundInit.ENTITY_HOLLOWHIND_HURT.get();
	}

	@Override
	protected float getSoundVolume() {
		return 0.3f;
	}

	public boolean isMovingOnLand() {
		return this.onGround() && this.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6D
				&& !this.isInWaterOrBubble();
	}

	@Override
	public void tick() {
		super.tick();
	}

	/** Herd life stays where it was found, like a vanilla animal; it is not a monster that fades at range. */
	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}
}
