package com.vincenthuto.hemomancy.common.entity.manipulation;

import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMassRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Hematic Tide's crest (blood moveset, stage 3). While the heavy is held it gathers at the caster's feet, growing a
 * stage at a time as the gather is paid; on release it rolls along the ground, unsteered, climbing one-block steps and
 * falling drops of up to four, and breaks at a face two high, a deeper drop, water or lava, or the end of its travel.
 * Its front hits each harmable body once a roll (a direct Animus hit, one level of Sanguine Pressure), carries the
 * bodies Animus's mass may move ({@link AnimusMassRules}) further the more Pressure they already held, staggers the
 * ones it cannot carry and throws everything it still holds when it breaks; a body carried into the face that broke it
 * takes the slam. It edits no block.
 *
 * <p>Server-driven and never saved. A gathering crest no one has fed for a moment dissolves; a rolling crest whose
 * caster is gone or dead breaks at once. The client reads its phase, stage, heading, the tick the phase began, how
 * many bodies ride it and what broke it, for the look. Every number is in {@link HematicTideRules}.
 */
public final class HematicTideEntity extends Entity {
	/** The crest's phases; their index is synced. */
	public enum Phase {
		GATHER, ROLL, BREAK;

		public static Phase byId(int id) {
			Phase[] all = values();
			return id >= 0 && id < all.length ? all[id] : BREAK;
		}
	}

	/** What broke the crest; its index is synced (0 while it still runs). */
	public enum Broke {
		NONE, END, FACE, DROP, LIQUID, CASTER_GONE
	}

	private static final EntityDataAccessor<Integer> OWNER_ID =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> PHASE =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> STAGE =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.BYTE);
	/** The yaw the crest faces and rolls along. */
	private static final EntityDataAccessor<Float> HEADING =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> PHASE_START =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> CARRIED =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> BROKE =
			SynchedEntityData.defineId(HematicTideEntity.class, EntityDataSerializers.BYTE);

	@Nullable private UUID owner;
	private int lastFed;
	private double travelled;
	/** The block height of the cell the crest's foot runs in. */
	private int floorY;
	private final Set<Integer> hit = new HashSet<>();
	private final List<Ride> riders = new ArrayList<>();
	private final List<Held> held = new ArrayList<>();

	/** A body riding the front, and how much further it rides. */
	private static final class Ride {
		final int id;
		final double across;
		double left;

		Ride(int id, double across, double left) {
			this.id = id;
			this.across = across;
			this.left = left;
		}
	}

	/** A body the front could not carry, held staggered until {@code until}. */
	private record Held(int id, int until) {
	}

	public HematicTideEntity(EntityType<? extends HematicTideEntity> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	// ── Gathering ──

	/** The crest rises at {@code caster}'s feet at stage 1. */
	public void gather(ServerPlayer caster) {
		this.owner = caster.getUUID();
		entityData.set(OWNER_ID, caster.getId());
		entityData.set(STAGE, (byte) 1);
		setPhase(Phase.GATHER);
		follow(caster);
	}

	/** One fed tick of the gather: it stays at the caster's feet, facing their flat look. */
	public void follow(ServerPlayer caster) {
		lastFed = tickCount;
		entityData.set(HEADING, caster.getYRot());
		setPos(caster.getX(), caster.getY(), caster.getZ());
	}

	public void setStage(int stage) {
		entityData.set(STAGE, (byte) Mth.clamp(stage, 1, HematicTideRules.MAX_STAGE));
	}

	// ── Rolling ──

	/** Let go: the crest leaves a block ahead of the caster's feet along their flat look and rolls. */
	public void roll(ServerPlayer caster) {
		float yaw = caster.getYRot();
		entityData.set(HEADING, yaw);
		Vec3 start = caster.position().add(heading().scale(HematicTideRules.LAUNCH_AHEAD));
		floorY = Mth.floor(caster.getY() + 1.0E-3D);
		setPos(start.x, floorY, start.z);
		travelled = 0.0D;
		setPhase(Phase.ROLL);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(OWNER_ID, -1);
		builder.define(PHASE, (byte) Phase.GATHER.ordinal());
		builder.define(STAGE, (byte) 1);
		builder.define(HEADING, 0.0F);
		builder.define(PHASE_START, 0);
		builder.define(CARRIED, (byte) 0);
		builder.define(BROKE, (byte) Broke.NONE.ordinal());
	}

	// ── What the look reads ──

	public int ownerId() {
		return entityData.get(OWNER_ID);
	}

	@Nullable
	public UUID owner() {
		return owner;
	}

	public Phase phase() {
		return Phase.byId(entityData.get(PHASE));
	}

	public int stage() {
		return entityData.get(STAGE);
	}

	public float headingYaw() {
		return entityData.get(HEADING);
	}

	/** The flat unit vector the crest faces and rolls along. */
	public Vec3 heading() {
		double radians = Math.toRadians(headingYaw());
		return new Vec3(-Math.sin(radians), 0.0D, Math.cos(radians));
	}

	public int phaseAge() {
		return Math.max(0, tickCount - entityData.get(PHASE_START));
	}

	/** How many bodies ride the front now. */
	public int carried() {
		return entityData.get(CARRIED);
	}

	public Broke broke() {
		int id = entityData.get(BROKE);
		Broke[] all = Broke.values();
		return id >= 0 && id < all.length ? all[id] : Broke.NONE;
	}

	/** How far the rolling crest has come; for tests. */
	public double travelled() {
		return travelled;
	}

	private void setPhase(Phase phase) {
		entityData.set(PHASE, (byte) phase.ordinal());
		entityData.set(PHASE_START, tickCount);
	}

	@Override
	public void tick() {
		super.tick();
		if (!(level() instanceof ServerLevel level)) return;
		ServerPlayer caster = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
		switch (phase()) {
			case GATHER -> {
				if (caster == null || !caster.isAlive() || tickCount - lastFed > HematicTideRules.GATHER_GRACE_TICKS) discard();
			}
			case ROLL -> {
				if (caster == null || !caster.isAlive() || caster.level() != level) {
					breakCrest(level, null, Broke.CASTER_GONE);
					return;
				}
				rollTick(level, caster);
			}
			case BREAK -> {
				holdStaggered(level);
				if (phaseAge() >= HematicTideRules.BREAK_TICKS && held.isEmpty()) discard();
			}
		}
	}

	private void rollTick(ServerLevel level, ServerPlayer caster) {
		int stage = stage();
		double speed = HematicTideRules.speed(stage);
		Vec3 dir = heading();
		Vec3 from = position();
		Vec3 to = from.add(dir.scale(speed));
		if (Mth.floor(to.x) != Mth.floor(from.x) || Mth.floor(to.z) != Mth.floor(from.z)) {
			HematicTideRules.Step step = HematicTideRules.step(column(level, Mth.floor(to.x), Mth.floor(to.z)));
			if (step.ground().breaks()) {
				breakCrest(level, caster, switch (step.ground()) {
					case FACE -> Broke.FACE;
					case LIQUID -> Broke.LIQUID;
					default -> Broke.DROP;
				});
				return;
			}
			floorY += step.rise();
		}
		setPos(to.x, floorY, to.z);
		travelled += speed;
		meet(level, caster, stage, dir);
		ride(level, dir, speed, stage);
		holdStaggered(level);
		entityData.set(CARRIED, (byte) riders.size());
		if (travelled >= HematicTideRules.travel(stage)) breakCrest(level, caster, Broke.END);
	}

	/** The next column, read from the cell the crest's foot runs in. */
	private HematicTideRules.Column column(ServerLevel level, int x, int z) {
		return new HematicTideRules.Column() {
			@Override
			public boolean solid(int dy) {
				BlockPos pos = new BlockPos(x, floorY + dy, z);
				return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
			}

			@Override
			public boolean liquid(int dy) {
				return !level.getFluidState(new BlockPos(x, floorY + dy, z)).isEmpty();
			}
		};
	}

	/** The front meets what stands in it: each harmable body once a roll. */
	private void meet(ServerLevel level, ServerPlayer caster, int stage, Vec3 dir) {
		double width = HematicTideRules.width(stage);
		AABB reach = new AABB(position(), position()).inflate(width / 2.0D + 1.0D, HematicTideRules.height(stage) + 1.0D,
				width / 2.0D + 1.0D);
		Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
		float mastery = (float) SkillPointHelper.getCrimsonMasteryMultiplier(caster);
		// Only what a blow could touch: a marker armour stand (a camera, a label) is not swept up and carried.
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, reach,
				body -> body != caster && body.isAlive() && body.isPickable() && !hit.contains(body.getId())
						&& ManipulationCombatHelper.canHarm(caster, body))) {
			Vec3 offset = body.position().subtract(position());
			if (!HematicTideRules.inFront(offset.dot(dir), offset.dot(side), offset.y, stage)) continue;
			hit.add(body.getId());
			// Carry length is read from the Pressure the body held before the crest's own hit.
			int prior = SchoolStates.levels(body, SchoolState.PRESSURE);
			ManipulationCombatHelper.hurt(ManipulationInit.hematic_tide.get(), caster, body, level,
					(float) (HematicTideRules.contact(stage) * mastery));
			if (!body.isAlive()) continue;
			if (AnimusMassRules.movable(body) && riders.size() < HematicTideRules.MAX_CARRIED) {
				riders.add(new Ride(body.getId(), offset.dot(side), HematicTideRules.carryBlocks(prior)));
			} else if (body instanceof Player) {
				if (HematicTideRules.staggers(stage)) fling(body, dir, stage);
			} else if (HematicTideRules.staggers(stage)) {
				held.add(new Held(body.getId(), tickCount + AnimusMassRules.holdTicks(HemoEntityPredicates.isBoss(body))));
				stagger(body);
			}
		}
	}

	/** Each rider is carried on the front until its carry is spent, then shed along the roll. */
	private void ride(ServerLevel level, Vec3 dir, double speed, int stage) {
		Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
		riders.removeIf(rider -> {
			if (!(level.getEntity(rider.id) instanceof LivingEntity body) || !body.isAlive()) return true;
			rider.left -= speed;
			if (rider.left <= 0.0D) {
				fling(body, dir, stage);
				return true;
			}
			Vec3 seat = position().add(dir.scale(HematicTideRules.FRONT_AHEAD * 0.5D)).add(side.scale(rider.across));
			Vec3 step = new Vec3(seat.x - body.getX(), floorY - body.getY(), seat.z - body.getZ());
			if (body instanceof Mob mob) mob.getNavigation().stop();
			body.fallDistance = 0.0F;
			body.move(MoverType.SELF, step);
			body.setDeltaMovement(dir.scale(speed));
			body.hasImpulse = true;
			body.hurtMarked = true;
			return false;
		});
	}

	/** Staggered bodies stand still until their time is up, then are thrown along the roll. */
	private void holdStaggered(ServerLevel level) {
		Vec3 dir = heading();
		int stage = stage();
		held.removeIf(stand -> {
			if (!(level.getEntity(stand.id()) instanceof LivingEntity body) || !body.isAlive()) return true;
			if (tickCount >= stand.until()) {
				fling(body, dir, stage);
				return true;
			}
			stagger(body);
			return false;
		});
	}

	/**
	 * The crest breaks: everything still riding it is thrown, and when it broke on a face, each rider is slammed into it
	 * first. A crest whose caster is gone throws its riders and hits nothing more.
	 */
	private void breakCrest(ServerLevel level, @Nullable ServerPlayer caster, Broke why) {
		int stage = stage();
		Vec3 dir = heading();
		float mastery = caster == null ? 0.0F : (float) SkillPointHelper.getCrimsonMasteryMultiplier(caster);
		for (Ride rider : riders) {
			if (!(level.getEntity(rider.id) instanceof LivingEntity body) || !body.isAlive()) continue;
			if (why == Broke.FACE && caster != null) {
				ManipulationCombatHelper.hurt(ManipulationInit.hematic_tide.get(), caster, body, level,
						(float) (HematicTideRules.SLAM_MULTIPLIER * mastery));
			}
			if (body.isAlive()) fling(body, dir, stage);
		}
		riders.clear();
		entityData.set(CARRIED, (byte) 0);
		entityData.set(BROKE, (byte) why.ordinal());
		setPhase(Phase.BREAK);
	}

	/** Breaks the crest at once wherever it is in its life: the caster died or left while it gathered or rolled. */
	public void breakNow() {
		if (!(level() instanceof ServerLevel level)) return;
		if (phase() == Phase.GATHER) {
			discard();
			return;
		}
		if (phase() == Phase.ROLL) breakCrest(level, null, Broke.CASTER_GONE);
	}

	private static void stagger(LivingEntity body) {
		if (body instanceof Mob mob) mob.getNavigation().stop();
		body.setDeltaMovement(0.0D, Math.min(0.0D, body.getDeltaMovement().y), 0.0D);
		body.hurtMarked = true;
	}

	/** Throws a body along {@code dir} at the stage's strength, lifted a little; a player's client is told. */
	private static void fling(LivingEntity body, Vec3 dir, int stage) {
		double strength = HematicTideRules.throwStrength(stage);
		body.setDeltaMovement(dir.x * strength, HematicTideRules.THROW_LIFT, dir.z * strength);
		body.fallDistance = 0.0F;
		body.hasImpulse = true;
		body.hurtMarked = true;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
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
