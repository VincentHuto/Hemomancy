package com.vincenthuto.hemomancy.common.entity.utility;

import java.util.UUID;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.common.item.unstained.tool.PeoplesSteepleRules;
import com.vincenthuto.hemomancy.common.item.unstained.tool.SteepleFlame;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * A patch of the People's Steeple's cleansing flame left on the ground by a burning heavy blow. It burns for a few
 * seconds, singeing whatever its owner may harm that stands in it, and never touches a block: nothing is set alight,
 * placed or broken. The client draws it as ghost-white tongues shedding embers and ash.
 */
public final class PurifyingFlameEntity extends Entity {
	public static final double RADIUS = 1.2;
	private static final int SINGE_EVERY = 20;
	private static final float SINGE = 1.0F;
	@Nullable
	private UUID owner;

	public PurifyingFlameEntity(EntityType<? extends PurifyingFlameEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
	}

	public void setOwner(@Nullable LivingEntity owner) {
		this.owner = owner == null ? null : owner.getUUID();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) return;
		if (tickCount >= PeoplesSteepleRules.GROUND_FLAME_TICKS) {
			discard();
			return;
		}
		if (tickCount % SINGE_EVERY != 0 || owner == null) return;
		Entity source = ((ServerLevel) level()).getEntity(owner);
		if (!(source instanceof LivingEntity caster)) return;
		for (LivingEntity body : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS, .5, RADIUS),
				body -> body != caster && body.isAlive())) {
			if (!ManipulationCombatHelper.canHarmFor(caster, body)) continue;
			float scale = SteepleFlame.purifiable(body) ? PeoplesSteepleRules.PURIFYING_MULTIPLIER : 1;
			body.hurt(damageSources().indirectMagic(this, caster), SINGE * scale);
		}
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		if (owner != null) tag.putUUID("owner", owner);
	}
}
