package com.vincenthuto.hemomancy.common.entity.npc.circus;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusPlayerProgress;
import com.vincenthuto.hemomancy.common.entity.boss.BossMoveTimeline;
import com.vincenthuto.hemomancy.common.entity.mob.monster.BloodDrunkPuppeteerTuning;
import com.vincenthuto.hemomancy.common.entity.mob.monster.EnthralledDollEntity;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueNode;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueOption;
import com.vincenthuto.hemomancy.common.entity.npc.dialogue.DialogueTree;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.dialogue.OpenDialoguePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

public abstract class CircusPerformerEntity extends PathfinderMob
		implements com.vincenthuto.hemomancy.common.entity.npc.trade.NpcTradeSpeaker, TrueSelf {
	/**
	 * In their Chamber a professor is their true self (2026-11-17): out of reach of the ordeal's ring, never struck,
	 * moved by the ordeal rather than by goals, and drawn with their true-self model.
	 */
	private static final EntityDataAccessor<Boolean> TRUE_SELF = SynchedEntityData.defineId(CircusPerformerEntity.class,
			EntityDataSerializers.BOOLEAN);
	/** Where a true self's gesture reaches, in world space: a mark, the ring's centre, or the fighter. */
	private static final EntityDataAccessor<org.joml.Vector3f> GESTURE_AT = SynchedEntityData.defineId(
			CircusPerformerEntity.class, EntityDataSerializers.VECTOR3);
	/**
	 * A true self's gestures for its ordeal interventions, sent to clients as entity events when a move's wind-up
	 * begins; the true self's model times the gesture from then. Event ids 80 to 87 (the troupe's own wind-up uses 70
	 * to 72). What each kind means is the professor's own (the Strongman's are {@code CircusFacultyEntity.GESTURE_*}).
	 */
	public static final byte GESTURE_EVENT = 80;
	public static final int GESTURES = 8;
	/** Client side: the gesture under way (-1 for none) and the tick it began. */
	private int gesture = -1;
	private int gestureStart;
	private static final EntityDataAccessor<Byte> ACT_STATE = SynchedEntityData.defineId(
			CircusPerformerEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Byte> VARIANT = SynchedEntityData.defineId(
			CircusPerformerEntity.class, EntityDataSerializers.BYTE);
	private BlockPos home;
	private UUID threatId;
	private int phaseTicks;
	private int warningTicks;
	private int outsideThreatTicks;
	private int downedTicks;
	private boolean dollsSummonedForThreat;
	private UUID finaleOwner;
	/** Players told this act or finale is someone else's; cleared when it ends. */
	private boolean finaleLethal;
	private static final byte WINDUP_EVENT = 70;
	private static final byte WINDUP_END_EVENT = 71;
	/** Started by the wind-up entity event; the model reads it against {@link #defenseMove()} to coil and strike. */
	public final AnimationState windupState = new AnimationState();
	/** Ticks into the current defense move, counted from its start; -1 when none is running. */
	private int moveTick = -1;
	/** The game time a called Cue lands this performer's move, on the Ringmaster's beat; -1 for none. */
	private long cueCommit = -1L;
	/** The game time of this performer's last landed move, for the Cue's one-beat check. */
	private long lastStrikeTime = -1L;

	protected CircusPerformerEntity(EntityType<? extends CircusPerformerEntity> type, Level level) {
		super(type, level);
		setPersistenceRequired();
		xpReward = 0;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(TRUE_SELF, false);
		builder.define(GESTURE_AT, new org.joml.Vector3f());
		builder.define(ACT_STATE, (byte) ActState.REST.ordinal());
		builder.define(VARIANT, (byte) -1);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
	}

	@Override
	public void tick() {
		super.tick();
		// A true self is placed and turned by its ordeal every tick; left alone the body would turn to its line of travel
		// (sideways on an orbit). It keeps the body where the ordeal turned it; only the head is free.
		if (isTrueSelf()) {
			yBodyRotO = yRotO;
			yBodyRot = getYRot();
		}
		if (level().isClientSide) return;
		// A finale's stand-in on his stage holds its pose; one no finale owns (a crash's) removes itself.
		if (getTags().contains(com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.COPY_TAG)) {
			if (!com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.ownsCopy(this)) discard();
			return;
		}
		initializeHome();
		if (participatesInFinale() && level() instanceof ServerLevel here) {
			// A ruined ring's finale troupe leaves, however long after the settlement it loads (2026-11-18 fix pass).
			if (CircusPavilionSavedData.get(here).isRuinedRingAt(here, getHome())) {
				leaveRing();
				return;
			}
			// While a finale in his Chamber holds this ring its finale troupe stands still, as the Ringmaster does.
			if (com.vincenthuto.hemomancy.common.encounter.ordeal.finale.RingmasterFinaleDirector.holdsArenaOf(here.dimension(),
					getHome())) {
				getNavigation().stop();
				setTarget(null);
				return;
			}
		}
		if (finaleOwner != null && level() instanceof ServerLevel server
				&& server.getPlayerByUUID(finaleOwner) instanceof LivingEntity owner && owner.isAlive()) {
			if (!owner.getUUID().equals(threatId)) setThreat(owner);
		}
		if (isDowned()) {
			tickDowned();
			return;
		}
		LivingEntity threat = resolveThreat();
		if (threat != null) {
			tickThreat(threat);
			return;
		}
		if (threatId != null) clearThreat();
		setTarget(null);
		warningTicks = 0;
		outsideThreatTicks = 0;
		returnHomeIfNeeded();
		tickPerformanceCycle();
	}

	private void initializeHome() {
		if (home == null) home = blockPosition();
		if (getVariant() < 0) setVariant(Math.floorMod(home.hashCode(), 2));
		restrictTo(home, 8);
	}

	private void tickPerformanceCycle() {
		Player player = level().getNearestPlayer(this, 24.0D);
		double distanceSqr = player == null ? Double.MAX_VALUE : distanceToSqr(player);
		if (!CircusPerformerRules.shouldPerform(distanceSqr, false, false)) {
			setActState(ActState.REST);
			phaseTicks = 0;
			return;
		}
		phaseTicks++;
		switch (getActState()) {
			case REST -> {
				if (phaseTicks >= restDuration()) changeState(ActState.SETUP);
			}
			case SETUP -> {
				if (phaseTicks >= 20) changeState(ActState.PERFORM);
			}
			case PERFORM -> {
				tickPerformance(phaseTicks);
				if (phaseTicks >= performanceDuration()) changeState(ActState.RECOVER);
			}
			case RECOVER -> {
				if (phaseTicks >= 40) changeState(ActState.REST);
			}
			default -> changeState(ActState.REST);
		}
	}

	private int restDuration() {
		return 100 + Math.floorMod(getId() * 31, 81);
	}

	private void tickThreat(LivingEntity threat) {
		setActState(ActState.ALERT);
		if (moveTick < 0 || tracksDuringWindup()) getLookControl().setLookAt(threat, 30.0F, 30.0F);
		double distanceSqr = distanceToSqr(threat);
		outsideThreatTicks = distanceSqr > CircusPerformerRules.THREAT_RANGE_SQR
				? outsideThreatTicks + 1 : 0;
		if (CircusPerformerRules.shouldClearThreat(threat.isAlive(), threat.level() == level(), distanceSqr,
				outsideThreatTicks)) {
			clearThreat();
			return;
		}
		// A called Cue keeps the Ringmaster's beat, ahead of this performer's own warning and cadence.
		if (cueCommit >= 0L && moveTick < 0) {
			setTarget(threat);
			long start = cueCommit - defenseMove().windup();
			long now = level().getGameTime();
			if (now >= start) {
				cueCommit = -1L;
				beginDefenseMove(threat);
				// Started a tick late (the call came after this performer's tick): count from the called start.
				moveTick = (int) (now - start);
			}
			return;
		}
		if (moveTick < 0 && !CircusPerformerRules.warningComplete(++warningTicks)) return;
		setTarget(threat);
		if (moveTick >= 0) {
			tickMove(threat);
			return;
		}
		tickDefense(threat);
	}

	/**
	 * Starts a defense move: the model coils through {@link #defenseMove()}'s wind-up while
	 * {@link #telegraphDefense} marks where it will land, and {@link #strikeDefense} lands it on the commit tick.
	 * Nothing here deals damage early; the wind-up is the warning.
	 */
	protected final void beginDefenseMove(LivingEntity target) {
		moveTick = 0;
		level().broadcastEntityEvent(this, WINDUP_EVENT);
		level().playSound(null, blockPosition(), SoundInit.ENTITY_CIRCUS_PERFORMER_WINDUP.get(), SoundSource.HOSTILE,
				0.8F, 0.9F + random.nextFloat() * 0.2F);
		if (level() instanceof ServerLevel server) telegraphDefense(server, target, 0, defenseMove());
	}

	protected final boolean isWindingUp() {
		return moveTick >= 0;
	}

	private void tickMove(LivingEntity target) {
		BossMoveTimeline move = defenseMove();
		moveTick++;
		if (move.stageAt(moveTick) == BossMoveTimeline.Stage.WINDUP && level() instanceof ServerLevel server)
			telegraphDefense(server, target, moveTick, move);
		if (moveTick == move.commitTick()) {
			lastStrikeTime = level().getGameTime();
			strikeDefense(target);
		}
		if (move.stageAt(moveTick + 1) == BossMoveTimeline.Stage.COMPLETE) moveTick = -1;
	}

	/**
	 * The Ringmaster's Cue: start this performer's move so it lands {@code commitIn} ticks from now, on the beat he
	 * called. A performer that is downed, has no threat or is already striking keeps its own beat.
	 */
	public boolean answerCue(int commitIn) {
		if (isDowned() || moveTick >= 0 || threatId == null) return false;
		cueCommit = level().getGameTime() + Math.max(commitIn, defenseMove().windup());
		return true;
	}

	public boolean awaitingCue() {
		return cueCommit >= 0L;
	}

	public long lastStrikeTime() {
		return lastStrikeTime;
	}

	private void cancelDefenseMove() {
		cueCommit = -1L;
		if (moveTick < 0) return;
		moveTick = -1;
		level().broadcastEntityEvent(this, WINDUP_END_EVENT);
	}

	@Override
	public boolean isTrueSelf() {
		return entityData.get(TRUE_SELF);
	}

	@Override
	public void setTrueSelf(boolean trueSelf) {
		entityData.set(TRUE_SELF, trueSelf);
		setNoAi(trueSelf);
		setNoGravity(trueSelf);
		setInvulnerable(trueSelf);
	}

	/** Starts gesture {@code kind} reaching for {@code at} on every watching client. */
	public void gesture(int kind, net.minecraft.world.phys.Vec3 at) {
		if (kind < 0 || kind >= GESTURES) return;
		entityData.set(GESTURE_AT, at.toVector3f());
		level().broadcastEntityEvent(this, (byte) (GESTURE_EVENT + kind));
	}

	public net.minecraft.world.phys.Vec3 gestureAt() {
		return new net.minecraft.world.phys.Vec3(entityData.get(GESTURE_AT));
	}

	/** The gesture under way on this client, or -1. */
	public int gesture() {
		return gesture;
	}

	/** Ticks since the gesture's wind-up began, with the partial tick. */
	public float gestureAge(float partialTick) {
		return tickCount - gestureStart + partialTick;
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id >= GESTURE_EVENT && id < GESTURE_EVENT + GESTURES) {
			gesture = id - GESTURE_EVENT;
			gestureStart = tickCount;
		} else if (id == WINDUP_EVENT) {
			windupState.start(tickCount);
		} else if (id == WINDUP_END_EVENT) {
			windupState.stop();
		} else {
			super.handleEntityEvent(id);
		}
	}

	private LivingEntity resolveThreat() {
		if (threatId == null || !(level() instanceof ServerLevel server)) return null;
		return server.getEntity(threatId) instanceof LivingEntity living ? living : null;
	}

	private void tickDowned() {
		cancelDefenseMove();
		setActState(ActState.DOWNED);
		setTarget(null);
		getNavigation().stop();
		LivingEntity threat = resolveThreat();
		if (threat != null && threat.isAlive() && threat.level() == level()
				&& distanceToSqr(threat) <= CircusPerformerRules.THREAT_RANGE_SQR) {
			downedTicks = 0;
			return;
		}
		if (++downedTicks >= CircusPerformerRules.THREAT_CLEAR_TICKS) {
			setHealth(getMaxHealth() * 0.5F);
			clearThreat();
			setActState(ActState.REST);
			downedTicks = 0;
		}
	}

	private void returnHomeIfNeeded() {
		if (home != null && distanceToSqr(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D) > 9.0D) {
			getNavigation().moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 1.0D);
		}
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		boolean administrative = source.is(DamageTypes.GENERIC_KILL)
				|| source.getEntity() instanceof Player player && player.isCreative();
		if (administrative) return super.hurt(source, amount);
		if (finaleOwner != null && !finaleOwner.equals(CircusPavilionStateRules.actingFor(source))) {
			CircusPavilionStateRules.refuseBystander(this, CircusPavilionStateRules.actingFor(source), finaleOwner);
			return false;
		}
		if (finaleLethal) return super.hurt(source, amount);
		if (isDowned()) return false;
		if (source.getEntity() instanceof LivingEntity attacker) {
			summonDolls();
			alertTroupe(attacker);
		}
		if (CircusPerformerRules.shouldEnterDowned(getHealth(), amount, false)) {
			setHealth(1.0F);
			setActState(ActState.DOWNED);
			return true;
		}
		return super.hurt(source, amount);
	}

	public void beginFinale(LivingEntity owner, boolean lethal) {
		if (owner.getUUID().equals(finaleOwner) && finaleLethal == lethal) return;
		finaleOwner = owner.getUUID();
		finaleLethal = lethal;
		if (isDowned()) {
			setHealth(getMaxHealth());
			setActState(ActState.REST);
		}
		setThreat(owner);
	}

	/** Takes the look of {@code other} (its costume variant), for a stand-in of it. */
	public void copyLook(CircusPerformerEntity other) {
		setVariant(other.getVariant());
	}

	/** Leaves a ruined ring: freed of the finale, the performer is gone in a burst of crimson. */
	public void leaveRing() {
		if (!isAlive() || !(level() instanceof ServerLevel server)) return;
		com.vincenthuto.hemomancy.common.entity.boss.BossTelegraphs.spores(server, position().add(0.0D, 1.0D, 0.0D),
				CircusEffects.CRIMSON, 18, 0.6D, 0.04D);
		discard();
	}

	public void resetFinale() {
		if (finaleOwner == null) return;
		finaleOwner = null;
		finaleLethal = false;
		if (isAlive()) {
			setHealth(getMaxHealth());
			setActState(ActState.REST);
			clearThreat();
		}
	}

	private void alertTroupe(LivingEntity attacker) {
		AABB area = getBoundingBox().inflate(32.0D);
		for (CircusPerformerEntity performer : level().getEntitiesOfClass(CircusPerformerEntity.class, area)) {
			if (!performer.isDowned() && (finaleOwner == null || performer.participatesInFinale())) performer.setThreat(attacker);
		}
	}

	private void summonDolls() {
		if (dollsSummonedForThreat) return;
		dollsSummonedForThreat = true;
		int count = CircusPerformerRules.dollCount(random.nextInt(3));
		for (int i = 0; i < count; i++) {
			EnthralledDollEntity doll = new EnthralledDollEntity(level(), this);
			double[] offset = BloodDrunkPuppeteerTuning.dollSpawnOffset(i);
			doll.setPos(getX() + offset[0], getY() + offset[1], getZ() + offset[2]);
			doll.setSummonedByPuppeteer(true);
			level().addFreshEntity(doll);
		}
	}

	public void summonControlledDolls() {
		summonDolls();
	}

	private void setThreat(LivingEntity threat) {
		cancelDefenseMove();
		threatId = threat.getUUID();
		warningTicks = 0;
		outsideThreatTicks = 0;
		phaseTicks = 0;
		setActState(ActState.ALERT);
		getNavigation().stop();
	}

	private void clearThreat() {
		cancelDefenseMove();
		threatId = null;
		dollsSummonedForThreat = false;
		setTarget(null);
		warningTicks = 0;
		outsideThreatTicks = 0;
		phaseTicks = 0;
	}

	private void changeState(ActState state) {
		setActState(state);
		phaseTicks = 0;
	}

	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND || isDowned() || threatId != null)
			return InteractionResult.PASS;
		if (!level().isClientSide && player instanceof ServerPlayer serverPlayer) {
			com.vincenthuto.hemomancy.common.capability.player.harbinger.circus.CircusSchoolKnowledge.discover(serverPlayer, "school");
			// A first talk's acclimation and welcome are the troupe's to give; an Unstained visitor is turned away (D-31).
			boolean firstVisit = com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.serves(serverPlayer,
					roleId(), com.vincenthuto.hemomancy.common.mission.circus.CircusTroupeRules.Service.ACCLIMATION)
					&& CircusPlayerProgress.awardMilestone(serverPlayer, "performer." + roleId(), 50);
			changeState(ActState.RECOVER);
			PacketHandler.sendToPlayer(serverPlayer, new OpenDialoguePacket(
					com.vincenthuto.hemomancy.common.entity.npc.dialogue.CircusSchoolDialogue.hub(this, serverPlayer, firstVisit)));
		}
		return InteractionResult.sidedSuccess(level().isClientSide);
	}

	public ActState getActState() {
		int index = Byte.toUnsignedInt(entityData.get(ACT_STATE));
		return index < ActState.values().length ? ActState.values()[index] : ActState.REST;
	}

	protected void setActState(ActState state) {
		entityData.set(ACT_STATE, (byte) state.ordinal());
	}

	public int getVariant() {
		return entityData.get(VARIANT);
	}

	private void setVariant(int variant) {
		entityData.set(VARIANT, (byte) Math.floorMod(variant, 2));
	}

	public boolean isDowned() {
		return getActState() == ActState.DOWNED;
	}

	@Override
	public boolean isAttackable() {
		return !isDowned() && super.isAttackable();
	}

	public BlockPos getHome() {
		return home == null ? blockPosition() : home;
	}

	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		if (home != null) tag.putLong("CircusHome", home.asLong());
		if (finaleOwner != null) tag.putUUID("CircusFinaleOwner", finaleOwner);
		tag.putBoolean("CircusFinaleLethal", finaleLethal);
		tag.putInt("CircusVariant", getVariant());
		tag.putBoolean("CircusDowned", isDowned());
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		home = tag.contains("CircusHome") ? BlockPos.of(tag.getLong("CircusHome")) : null;
		finaleOwner = tag.hasUUID("CircusFinaleOwner") ? tag.getUUID("CircusFinaleOwner") : null;
		finaleLethal = tag.getBoolean("CircusFinaleLethal");
		setVariant(tag.getInt("CircusVariant"));
		setActState(tag.getBoolean("CircusDowned") ? ActState.DOWNED : ActState.REST);
	}

	/**
	 * D-34: whether this performer's strike may land on {@code victim}. Never on the troupe; through the shared
	 * targeting rule; and during an act or finale only on its owner and the bodies they hold.
	 */
	public boolean canStrike(LivingEntity victim) {
		if (victim == this || isTroupeMember(victim) || !ManipulationCombatHelper.canHarmFor(this, victim)) return false;
		return finaleOwner == null || finaleOwner.equals(CircusPavilionStateRules.actingFor(victim));
	}

	protected boolean isTroupeMember(LivingEntity entity) {
		return entity instanceof CircusPerformerEntity
				|| entity instanceof EnthralledDollEntity doll && doll.isOwnedByCircusPerformer();
	}

	public String facultyRoleId() { return roleId(); }
	@Override public String tradeSpeakerId() { return facultyRoleId(); }
	/** A performer deals only when it would talk: not downed and not mid-threat. */
	@Override public boolean tradesWith(ServerPlayer player) { return !isDowned() && threatId == null; }
	public boolean participatesInFinale() { return true; }
	public boolean canTeachNow() { return isAlive() && !isDowned() && threatId == null && finaleOwner == null; }

	protected abstract String roleId();
	protected abstract String texturePath();
	protected abstract int performanceDuration();
	protected abstract void tickPerformance(int actTick);
	protected abstract void tickDefense(LivingEntity target);

	/** The defense move's wind-up, strike and follow-through; read by the server and the model alike. */
	public BossMoveTimeline defenseMove() {
		return CircusPerformerRules.MELEE_MOVE;
	}

	/** False when the move locks its aim at the start, so the head holds the telegraphed line instead of the target. */
	protected boolean tracksDuringWindup() {
		return true;
	}

	/** Marks where the strike will land, every wind-up tick from 0; draw it from the same geometry the strike tests. */
	protected void telegraphDefense(ServerLevel server, LivingEntity target, int tick, BossMoveTimeline move) {
	}

	/** Lands the move on its commit tick. */
	protected void strikeDefense(LivingEntity target) {
	}

	public enum ActState {
		REST, SETUP, PERFORM, RECOVER, ALERT, DOWNED
	}
}
