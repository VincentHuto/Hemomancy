package com.vincenthuto.hemomancy.common.entity.projectile;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.entity.mob.aquatic.MnemonicWhaleEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonItem;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The Living Harpoon's thrown head (2026-12-10): it leaves the shaft on a chain of the thrower's blood, flies without
 * gravity in water and with it on land, and reels home past its range. A block it strikes drags the thrower to it; a body
 * it strikes takes one thrown hit and holds it, and a second use drags that body in when the mass may move it, while a
 * body too heavy drags the thrower to it instead. Every whole block of chain paid out costs blood
 * ({@link HarpoonHeads#CHAIN}); a chain the thrower cannot pay for stops and reels. It is session state: never saved, and
 * gone the tick its owner is gone, dead, in another level, or no longer holds the harpoon.
 *
 * <p>Synced for the client: its owner's id, the body it is lodged in ({@code -1} for none) and its {@link State}.
 */
public class HarpoonHeadEntity extends AbstractArrow implements CombatWeaponCarrierProjectile {
	private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(HarpoonHeadEntity.class,
			EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> LODGED_IN = SynchedEntityData.defineId(HarpoonHeadEntity.class,
			EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(HarpoonHeadEntity.class,
			EntityDataSerializers.BYTE);

	public enum State { FLYING, LODGED_BLOCK, LODGED_BODY, HAULING, REELING }

	private ItemStack weapon = ItemStack.EMPTY;
	private Vec3 origin = Vec3.ZERO;
	private double range = HarpoonRules.LAND_RANGE;
	/** The whole blocks of chain already paid for. */
	private int paidBlocks;
	private HarpoonRules.Lodge lodge = HarpoonRules.Lodge.PLAYER_TO_BLOCK;
	private int stateTicks;
	/** The tick the chain last rattled, so a fast pay-out sounds a few times a second, not once a block. */
	private int chainSoundTick = -100;

	public HarpoonHeadEntity(EntityType<? extends HarpoonHeadEntity> type, Level level) {
		super(type, level);
		pickup = Pickup.DISALLOWED;
	}

	/** A head thrown by {@code owner} from {@code harpoon}, reeling once it has flown {@code range} blocks. */
	public HarpoonHeadEntity(Level level, ServerPlayer owner, ItemStack harpoon, double range) {
		super(EntityInit.harpoon_head.get(), owner, level, new ItemStack(ItemInit.living_harpoon.get()), null);
		pickup = Pickup.DISALLOWED;
		this.weapon = CombatWeaponCarrierProjectile.copyOf(harpoon);
		this.origin = position();
		this.range = range;
		entityData.set(OWNER, owner.getId());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		super.defineSynchedData(builder);
		builder.define(OWNER, -1);
		builder.define(LODGED_IN, -1);
		builder.define(STATE, (byte) State.FLYING.ordinal());
	}

	// ── What the client reads ──

	/** The thrower's entity id. */
	public int ownerId() {
		return entityData.get(OWNER);
	}

	/** The id of the body the head is lodged in, or -1. */
	public int lodgedInId() {
		return entityData.get(LODGED_IN);
	}

	public State state() {
		int ordinal = entityData.get(STATE);
		State[] all = State.values();
		return ordinal >= 0 && ordinal < all.length ? all[ordinal] : State.REELING;
	}

	/** The body the head is lodged in, when it is still in this level. */
	@Nullable
	public LivingEntity lodgedBody() {
		int id = lodgedInId();
		return id >= 0 && level().getEntity(id) instanceof LivingEntity body ? body : null;
	}

	/** Where the chain is measured from on the server: the thrower's eyes. */
	public static Vec3 chainAnchor(Player owner) {
		return owner.getEyePosition();
	}

	// ── Flight ──

	@Override
	public void tick() {
		if (!level().isClientSide && (!ownerHolds() || HarpoonHeads.headOf((Player) getOwner()) != this)) {
			discard();
			return;
		}
		if (state() == State.FLYING && !isNoPhysics()) {
			super.tick();
			if (!level().isClientSide && !isRemoved() && state() == State.FLYING) {
				if (inGround) lodgeInBlock();
				else flown();
			}
			return;
		}
		baseTick();
		setDeltaMovement(Vec3.ZERO);
		LivingEntity body = lodgedBody();
		boolean holdsBody = state() == State.LODGED_BODY || state() == State.HAULING;
		if (body != null && holdsBody) {
			Vec3 centre = body.getBoundingBox().getCenter();
			// A body that jumped farther than any walk or haul in one tick has teleported: let go where the head was.
			if (!level().isClientSide && centre.distanceTo(position()) > HarpoonRules.TELEPORT_JUMP) reel();
			else setPos(centre);
		}
		if (level().isClientSide) return;
		stateTicks++;
		ServerPlayer owner = (ServerPlayer) getOwner();
		// A lodged or hauling chain stretched past the throw's range (the thrower walked or was carried off) lets go.
		if (state() != State.REELING && state() != State.FLYING
				&& chainAnchor(owner).distanceTo(position()) > range + HarpoonRules.LEASH_MARGIN) {
			reel();
		}
		switch (state()) {
			case LODGED_BLOCK -> {
				if (payChain(owner)) dragOwner(owner);
			}
			case LODGED_BODY -> {
				if (!present(body) || stateTicks > HarpoonRules.GIVE_UP_TICKS) {
					reel();
				} else if (payChain(owner) && lodge == HarpoonRules.Lodge.PLAYER_TO_BODY) {
					dragOwner(owner);
				}
			}
			case HAULING -> haul(owner, body);
			case REELING -> reelHome(owner);
			default -> {
			}
		}
	}

	/** Each flying tick: past its range the head stops at the range and reels; otherwise it pays for its chain. */
	private void flown() {
		Vec3 out = position().subtract(origin);
		if (out.length() >= range) {
			setPos(origin.add(out.normalize().scale(range)));
			reel();
			return;
		}
		payChain((ServerPlayer) getOwner());
	}

	/**
	 * Pays for every whole block of chain paid out since the last charge, one block at a time, each checked before it is
	 * paid. False, with nothing more charged, the head held at the chain's paid length and reeling, when a block cannot
	 * be paid in full. Reeling chain is free.
	 */
	private boolean payChain(ServerPlayer owner) {
		Vec3 anchor = chainAnchor(owner);
		Vec3 out = position().subtract(anchor);
		int whole = (int) Math.floor(out.length());
		while (paidBlocks < whole) {
			double price = HarpoonRules.chainPrice(1);
			if (!BloodAccounting.canPayInFull(owner, price, HarpoonHeads.CHAIN)) {
				if (state() == State.FLYING) setPos(anchor.add(out.normalize().scale(paidBlocks + 0.999D)));
				reel();
				return false;
			}
			BloodAccounting.pay(owner, price, HarpoonHeads.CHAIN);
			paidBlocks++;
			chainRattle(owner);
		}
		return true;
	}

	@Override
	protected boolean canHitEntity(Entity target) {
		if (!super.canHitEntity(target) || !(target instanceof LivingEntity body) || target == getOwner()) return false;
		if (level().isClientSide) return true;
		return getOwner() instanceof Player owner && ManipulationCombatHelper.canHarm(owner, body);
	}

	@Override
	protected void onHitEntity(EntityHitResult hit) {
		if (level().isClientSide || state() != State.FLYING || !(hit.getEntity() instanceof LivingEntity body)
				|| !(getOwner() instanceof ServerPlayer owner)) return;
		strike(owner, body);
		// The whale sin, after the hit's damage: it takes this head with the harpoon.
		if (body instanceof MnemonicWhaleEntity) WhaleSin.commit(owner);
		if (isRemoved()) return;
		setNoPhysics(true);
		setDeltaMovement(Vec3.ZERO);
		if (!body.isAlive() || isRemoved()) {
			reel();
			return;
		}
		lodge = HarpoonRules.lodge(false, WokenForce.movable(body));
		entityData.set(LODGED_IN, body.getId());
		setPos(body.getBoundingBox().getCenter());
		enter(State.LODGED_BODY);
		sound(this, SoundInit.ITEM_LIVING_HARPOON_LODGE.get(), 1.0F, 0.95F + random.nextFloat() * 0.1F);
	}

	/** The thrown hit: one blow with the thrown damage, carrying the harpoon as its weapon: plain, no Temper. */
	protected void strike(ServerPlayer owner, LivingEntity body) {
		body.hurt(damageSources().trident(this, owner), HarpoonRules.THROWN_DAMAGE);
	}

	@Override
	protected void onHitBlock(BlockHitResult hit) {
		Vec3 motion = getDeltaMovement();
		Vec3 back = motion.lengthSqr() > 1.0E-7D ? motion.normalize().scale(0.05D) : Vec3.ZERO;
		// The rest of this flight tick moves the head by its motion: let that motion end it at the face it struck.
		setDeltaMovement(hit.getLocation().subtract(back).subtract(position()));
		setNoPhysics(true);
		if (!level().isClientSide) lodgeInBlock();
	}

	private void lodgeInBlock() {
		setNoPhysics(true);
		lodge = HarpoonRules.Lodge.PLAYER_TO_BLOCK;
		enter(State.LODGED_BLOCK);
		sound(this, SoundInit.ITEM_LIVING_HARPOON_LODGE.get(), 0.9F, 0.85F + random.nextFloat() * 0.1F);
	}

	// ── Drags ──

	/** The second use: a lodged body the mass may move starts coming in. False for anything else. */
	public boolean haul() {
		if (state() != State.LODGED_BODY || lodge != HarpoonRules.Lodge.AWAIT_PULL) return false;
		LivingEntity body = lodgedBody();
		if (!present(body) || !WokenForce.movable(body)) return false;
		enter(State.HAULING);
		return true;
	}

	/** The thrower is drawn to the head; within reach of it, the drag is over and the head reels. */
	private void dragOwner(ServerPlayer owner) {
		Vec3 to = position().subtract(owner.getBoundingBox().getCenter());
		if (to.length() <= HarpoonRules.ARRIVAL || stateTicks > HarpoonRules.GIVE_UP_TICKS) {
			reel();
			return;
		}
		double speed = Math.min(HarpoonRules.dragSpeed(owner.isInWater()), to.length());
		MoveService.push(owner, to.normalize().scale(speed));
		owner.resetFallDistance();
	}

	/** The lodged body comes to the thrower; once there, gone, or no longer movable, the head reels. */
	private void haul(ServerPlayer owner, @Nullable LivingEntity body) {
		if (!present(body) || body.distanceTo(owner) <= HarpoonRules.ARRIVAL || stateTicks > HarpoonRules.GIVE_UP_TICKS
				|| !WokenForce.pull(body, owner.position(), HarpoonRules.dragSpeed(body.isInWater()))) {
			reel();
		}
	}

	/** Whether the lodged body is still here to hold: alive and in this level. */
	private boolean present(@Nullable LivingEntity body) {
		return body != null && body.isAlive() && !body.isRemoved() && body.level() == level();
	}

	// ── Reeling ──

	/** The head lets go of whatever it holds and comes home, for free. A drag of the thrower stops where it is. */
	public void reel() {
		if (level().isClientSide || state() == State.REELING) return;
		stopDraggedOwner();
		entityData.set(LODGED_IN, -1);
		setNoPhysics(true);
		setDeltaMovement(Vec3.ZERO);
		enter(State.REELING);
		if (getOwner() instanceof ServerPlayer owner) sound(owner, SoundInit.ITEM_LIVING_HARPOON_REEL.get(), 0.9F, 1.0F);
	}

	// ── Sound ──

	/**
	 * The chain paying out, heard at the thrower where it leaves the body: at most once every four ticks, a little higher
	 * the faster the head flies.
	 */
	private void chainRattle(ServerPlayer owner) {
		if (tickCount - chainSoundTick < 4) return;
		chainSoundTick = tickCount;
		float pace = (float) Math.min(1.0D, getDeltaMovement().length() / HarpoonRules.THROW_SPEED);
		sound(owner, SoundInit.ITEM_LIVING_HARPOON_CHAIN.get(), 0.7F, 0.8F + pace * 0.2F + random.nextFloat() * 0.05F);
	}

	/** A level sound at {@code at}, heard by every player near it. */
	private void sound(Entity at, SoundEvent event, float volume, float pitch) {
		level().playSound(null, at.getX(), at.getY(), at.getZ(), event, SoundSource.PLAYERS, volume, pitch);
	}

	private void reelHome(ServerPlayer owner) {
		Vec3 home = chainAnchor(owner).subtract(position());
		if (home.length() <= HarpoonRules.ARRIVAL || stateTicks > HarpoonRules.GIVE_UP_TICKS) {
			discard();
			return;
		}
		setPos(position().add(home.normalize().scale(Math.min(HarpoonRules.REEL_SPEED, home.length()))));
	}

	private void enter(State state) {
		entityData.set(STATE, (byte) state.ordinal());
		stateTicks = 0;
	}

	/** Whether this head drags its thrower now. */
	private boolean draggingOwner() {
		return state() == State.LODGED_BLOCK || state() == State.LODGED_BODY && lodge == HarpoonRules.Lodge.PLAYER_TO_BODY;
	}

	private void stopDraggedOwner() {
		if (draggingOwner() && getOwner() instanceof ServerPlayer owner && !owner.isRemoved()) {
			MoveService.push(owner, Vec3.ZERO);
		}
	}

	/** Whether the owner is here, alive, in this level and holding a Living Harpoon in the main hand. */
	private boolean ownerHolds() {
		Entity owner = getOwner();
		return owner instanceof ServerPlayer player && !player.isRemoved() && player.isAlive() && player.level() == level()
				&& player.getMainHandItem().getItem() instanceof LivingHarpoonItem;
	}

	/**
	 * The owner's tick ({@link HarpoonHeads#ownerTick}) dropped this head: a drag of {@code owner} stops, and the head goes
	 * if it is still in its level.
	 */
	public void drop(ServerPlayer owner) {
		if (draggingOwner() && !owner.isRemoved()) MoveService.push(owner, Vec3.ZERO);
		if (!isRemoved()) discard();
	}

	/**
	 * However the head leaves its level (a discard, a kill, or its chunk unloading, which skips {@link #remove}), a drag
	 * of its thrower stops and it leaves the table; a client stops drawing it.
	 */
	@Override
	public void onRemovedFromLevel() {
		super.onRemovedFromLevel();
		if (level().isClientSide) {
			ClientBridge.get().harpoonHeadSeen(this, false);
			return;
		}
		stopDraggedOwner();
		HarpoonHeads.forget(this);
	}

	@Override
	public void onAddedToLevel() {
		super.onAddedToLevel();
		if (level().isClientSide) ClientBridge.get().harpoonHeadSeen(this, true);
	}

	// ── Never saved, never picked up ──

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected boolean tryPickup(Player player) {
		return false;
	}

	@Override
	protected ItemStack getDefaultPickupItem() {
		return new ItemStack(ItemInit.living_harpoon.get());
	}

	@Override
	public ItemStack getCombatWeaponItem() {
		return weapon;
	}

	/** No gravity in water; a thrown weapon's on land. */
	@Override
	protected double getDefaultGravity() {
		return isInWater() ? 0.0D : super.getDefaultGravity();
	}

	/** It keeps its pace through water. */
	@Override
	protected float getWaterInertia() {
		return 0.99F;
	}
}
