package com.vincenthuto.hemomancy.common.entity.projectile;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinThrowRules;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.RimeSet;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.RimeSplash;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.RimeStringRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandCue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * A thrown Cruor Javelin: a shaft of frozen cruor that flies in an arc. It strikes only what its thrower may harm, as a
 * Congeatio hit that drives Rime in, and breaks on the body, except a body already Set ({@link RimeSet}), which it goes
 * through at a little less speed to strike the next in line. In a block it sticks for a while, where its thrower's click
 * can take part of its blood back, and then shatters. It is drawn in the shared world pass from a cue keyed to it.
 *
 * <p>The same entity carries the rime string's flurry ({@link Kind#FLURRY}, blood moveset stage 3): a fist of rime shards
 * with no gravity whose box widens as it flies, which bursts on the first body it touches, a block, or the end of its
 * short life into a splash of frost ({@link RimeSplash}) and is gone. It never sticks and is never recalled.
 */
public class CruorJavelinEntity extends AbstractArrow {
	/** What was thrown: a drawn javelin, or a flurry of the rime string. */
	public enum Kind {
		JAVELIN, FLURRY;

		static Kind byId(int id) {
			return id >= 0 && id < values().length ? values()[id] : JAVELIN;
		}
	}

	private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(CruorJavelinEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(CruorJavelinEntity.class, EntityDataSerializers.BYTE);
	/** How long the keyed cue lives if nothing retires it: the javelin's whole life. */
	private static final int CUE_TICKS = CruorJavelinThrowRules.STUCK_TICKS + 200;
	private double paid;
	private int stuckTicks;
	/** Bodies a drawn javelin has gone through, each struck once. */
	private final Set<Integer> pierced = new HashSet<>();
	/** A flurry's splash, the share of work its beat bought, its age, and the bodies its throw has struck already. */
	private double splash = RimeStringRules.SPLASH_RADIUS;
	private double work = 1.0D;
	private int flurryAge;
	private Set<Integer> struck = new HashSet<>();

	public CruorJavelinEntity(EntityType<? extends CruorJavelinEntity> type, Level level) {
		super(type, level);
		this.pickup = Pickup.DISALLOWED;
	}

	/** A javelin of {@code stage} leaving {@code thrower}'s hand at {@code from}, with {@code paid} blood drawn into it. */
	public static CruorJavelinEntity thrown(ServerLevel level, ServerPlayer thrower, Vec3 from, int stage, double paid) {
		CruorJavelinEntity javelin = new CruorJavelinEntity(EntityInit.cruor_javelin.get(), level);
		javelin.setOwner(thrower);
		javelin.setPos(from);
		javelin.entityData.set(STAGE, (byte) stage);
		javelin.paid = paid;
		Vec3 look = thrower.getLookAngle();
		javelin.shoot(look.x, look.y, look.z, (float) CruorJavelinThrowRules.speed(stage), 0.0F);
		level.addFreshEntity(javelin);
		javelin.show(CUE_TICKS);
		return javelin;
	}

	/**
	 * A flurry of the rime string leaving {@code thrower}'s Staff at {@code from} along {@code direction}: it bursts into
	 * a splash of {@code radius}, landing softer by {@code work}, and strikes no body already in {@code struck} (shared by
	 * the fan's three, so a body in two of their splashes is struck once).
	 */
	public static CruorJavelinEntity flurry(ServerLevel level, ServerPlayer thrower, Vec3 from, Vec3 direction, double radius,
			double work, Set<Integer> struck) {
		CruorJavelinEntity flurry = new CruorJavelinEntity(EntityInit.cruor_javelin.get(), level);
		flurry.setOwner(thrower);
		flurry.setPos(from);
		flurry.entityData.set(KIND, (byte) Kind.FLURRY.ordinal());
		flurry.setNoGravity(true);
		flurry.splash = radius;
		flurry.work = work;
		flurry.struck = struck == null ? new HashSet<>() : struck;
		Vec3 along = direction.lengthSqr() < 1.0E-8D ? thrower.getLookAngle() : direction.normalize();
		flurry.setDeltaMovement(along.scale(RimeStringRules.FLURRY_SPEED));
		level.addFreshEntity(flurry);
		return flurry;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(STAGE, (byte) 1);
		builder.define(KIND, (byte) Kind.JAVELIN.ordinal());
	}

	public int stage() {
		return entityData.get(STAGE);
	}

	/** What was thrown; synced, so the client can draw a flurry as a flurry. */
	public Kind kind() {
		return Kind.byId(entityData.get(KIND));
	}

	/** A flurry's age in ticks of flight on this side, for the looks; 0 for a javelin. */
	public int flurryAge() {
		return flurryAge;
	}

	/** Blood drawn into this javelin. */
	public double paid() {
		return paid;
	}

	/** Takes the blood drawn into this javelin out of it, once: a second take finds none. */
	public double takePaid() {
		double taken = Math.max(0.0D, paid);
		paid = 0.0D;
		return taken;
	}

	/** Whether it is stuck in a block, where Absorption can take it. */
	public boolean stuck() {
		return inGround;
	}

	private void show(int ticks) {
		ManipulationVisuals.attached(this, ManipulationVisuals.Form.STRAND_ACCENT, position(), CruorJavelinThrowRules.length(stage()), ticks,
				StrandCue.encodeAccent(StrandCue.Accent.JAVELIN, EnumBloodTemper.CONGEATIO, EnumBloodTemper.FERRIC));
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		return super.canHitEntity(target) && target instanceof LivingEntity living && getOwner() instanceof Player thrower
				&& !pierced.contains(target.getId()) && ManipulationCombatHelper.canHarm(thrower, living);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof LivingEntity target)
				|| !(getOwner() instanceof Player thrower)) return;
		BloodManipulation javelin = ManipulationInit.getByName("cruor_javelin");
		int stage = stage();
		// Set is read on the levels the body had before this hit.
		boolean set = RimeSet.set(target);
		float damage = (float) (CruorJavelinThrowRules.damage(stage) * SkillPointHelper.getCrimsonMasteryMultiplier(thrower));
		try (var cast = SchoolDamage.cast(javelin, thrower, 1)) {
			if (ManipulationCombatHelper.hurt(javelin, thrower, target, level, damage, CruorJavelinThrowRules.RIME_TICKS,
					CruorJavelinThrowRules.rimeLevels(stage, target.isInWaterOrRain()))) {
				ManipulationVisuals.attached(target, ManipulationVisuals.Form.FROZEN_VEINS, target.getBbWidth(), CruorJavelinThrowRules.RIME_TICKS, 1);
			}
		}
		if (set) {
			// Through a Set body: it flies on, a little slower, to the next in line, and never strikes this one again.
			pierced.add(target.getId());
			setDeltaMovement(getDeltaMovement().scale(CruorJavelinThrowRules.PIERCE_KEEP));
			Vec3 on = getDeltaMovement().lengthSqr() < 1.0E-8D ? new Vec3(0.0D, 1.0D, 0.0D) : getDeltaMovement().normalize();
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.CRUOR_BREAK, hit.getLocation(),
					hit.getLocation().add(on.scale(0.5D)), 0.5D, 10);
			return;
		}
		shatter(level, hit.getLocation());
	}

	/** Bodies this javelin has gone through. For tests. */
	public Set<Integer> pierced() {
		return Set.copyOf(pierced);
	}

	@Override
	public void tick() {
		if (kind() == Kind.FLURRY) {
			flurryTick();
			return;
		}
		super.tick();
	}

	/**
	 * One tick of a flurry: it flies straight on, its box widening, and bursts on whichever it meets first along this
	 * tick's flight, a body it may harm or a block, or where it stops once its life is spent. On the client it only
	 * flies; the server's discard ends it there.
	 */
	private void flurryTick() {
		setOldPosAndRot();
		Vec3 from = position();
		Vec3 motion = getDeltaMovement();
		Vec3 to = from.add(motion);
		if (!(level() instanceof ServerLevel level)) {
			flurryAge++;
			setPos(to);
			return;
		}
		if (!(getOwner() instanceof ServerPlayer thrower) || !thrower.isAlive()) {
			discard();
			return;
		}
		flurryAge++;
		double half = RimeStringRules.box(flurryAge);
		BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		double blockAt = block.getType() == HitResult.Type.MISS ? Double.POSITIVE_INFINITY : from.distanceTo(block.getLocation());
		double bodyAt = Double.POSITIVE_INFINITY;
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(half + 1.0D),
				body -> body != thrower && body.isAlive() && ManipulationCombatHelper.canHarm(thrower, body))) {
			AABB box = body.getBoundingBox().inflate(half);
			double at = box.contains(from) ? 0.0D
					: box.clip(from, to).map(from::distanceTo).orElse(Double.POSITIVE_INFINITY);
			bodyAt = Math.min(bodyAt, at);
		}
		Vec3 along = motion.lengthSqr() < 1.0E-8D ? Vec3.ZERO : motion.normalize();
		switch (RimeStringRules.burst(bodyAt, blockAt, flurryAge)) {
			case NONE -> setPos(to);
			case BODY -> burst(level, thrower, from.add(along.scale(bodyAt)));
			// Short of the face, so the splash and the water under it are read in the open cell.
			case BLOCK -> burst(level, thrower, block.getLocation().subtract(along.scale(0.1D)));
			case SPENT -> {
				setPos(to);
				burst(level, thrower, to);
			}
		}
	}

	/** The flurry bursts at {@code at} into its splash, and is gone. */
	private void burst(ServerLevel level, ServerPlayer thrower, Vec3 at) {
		RimeSplash.burst(level, thrower, at, splash, work, struck);
		discard();
	}

	@Override
	protected void tickDespawn() {
		if (++stuckTicks >= CruorJavelinThrowRules.STUCK_TICKS && level() instanceof ServerLevel level) shatter(level, position());
	}

	/** The javelin breaks: frost bursts where it was and it is gone. */
	public void shatter(ServerLevel level, Vec3 at) {
		Vec3 along = getDeltaMovement().lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : getDeltaMovement().normalize();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.CRUOR_BREAK, at, at.add(along.scale(0.5D)), 0.8D, 18);
		level.playSound(null, blockPosition(), SoundInit.MANIPULATION_CRUOR_JAVELIN_IMPACT.get(), SoundSource.PLAYERS, 0.8F, 1.0F);
		discard();
	}

	@Override
	protected SoundEvent getDefaultHitGroundSoundEvent() {
		return SoundEvents.GLASS_HIT;
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(Items.ARROW);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putByte("Stage", (byte) stage());
		tag.putByte("Kind", (byte) kind().ordinal());
		tag.putDouble("Paid", paid);
		tag.putInt("StuckTicks", stuckTicks);
		tag.putDouble("Splash", splash);
		tag.putDouble("Work", work);
		tag.putInt("FlurryAge", flurryAge);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		entityData.set(STAGE, tag.getByte("Stage"));
		entityData.set(KIND, tag.getByte("Kind"));
		paid = tag.getDouble("Paid");
		stuckTicks = tag.getInt("StuckTicks");
		if (tag.contains("Splash")) splash = tag.getDouble("Splash");
		if (tag.contains("Work")) work = tag.getDouble("Work");
		flurryAge = tag.getInt("FlurryAge");
		if (kind() == Kind.FLURRY) setNoGravity(true);
	}
}
