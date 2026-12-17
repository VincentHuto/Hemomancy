package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.damage.SchoolDamageSource;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.PlainBlood;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.particle.HemoParticleData;
import com.vincenthuto.hutoslib.client.particle.util.ParticleColor;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * The plain blood guard: a sneaking, held right click in the weapon grip (or with a Living weapon form that has no
 * sneak-use of its own, {@link Moveset#formGuards}) when nothing fills the guard slot, or standing in for a guard move
 * that claims nothing at the aim (BM-2: the guard key always guards). Raised by {@code LivingStaffItem.use} (or
 * {@link FormGuard#use}), ticked by {@link MovesetDispatcher#runHeld}, lowered when the use stops. Every call may come
 * more than once or for a guard that is not up.
 *
 * <p>While it is held, a direct hit or projectile from the front loses {@link MovesetTuning#guardBlockShare} of its
 * damage, paid at {@link MovesetTuning#guardMlPerPoint} for every point taken off ({@link #block}, one defender entry in
 * {@code DamageStages}), and the guard costs its upkeep each second. No memory owns the plain block, so it pays through
 * its own {@link #SOURCE} and burns no Temper. A guard that cannot be paid drops, and the hit lands whole.
 *
 * <p>Once Hematic Riposte, plain blood's guard memory, is known and off cooldown, raising the guard opens its parry window
 * exactly as its cast does. The window is charged Riposte's price, through Riposte, only when it catches something
 * ({@link #parryLanded}); one that catches nothing has still started Riposte's cooldown, so mashing guard blocks but
 * does not parry.
 *
 * <p>A school's guard (stage 3) that meets a hit as the plain block does calls {@link #meet} with its own
 * {@link GuardTerms} (share, price, arc, payer), from its own entry in a {@code DamageStages} guard band, and never copies
 * the arithmetic; one that claims nothing at the aim lets the plain block {@link #standIn}.
 *
 * <p>The raised guards, the guard-opened windows and the dry-guard lockouts are session maps, cleared through
 * {@code TransientServerStateEvents} and on death, respawn and a change of dimension.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class GuardService {
	/** The plain block's own price: recurring, and never reaching into the Sanguine Reserve. */
	public static final BloodAccounting.Source SOURCE = BloodAccounting.Source.of("moveset_guard", Category.CAST, true);
	private static final int TICKS_PER_SECOND = SharedConstants.TICKS_PER_SECOND;
	private static final ParticleColor GUARD_RED = new ParticleColor(214, 18, 48);

	private static final Map<UUID, Guard> GUARDS = new HashMap<>();
	/** The game tick a guard opened Riposte's window, while that window may still be charged. */
	private static final Map<UUID, Long> PARRIES = new HashMap<>();
	/** The game tick a guard ran dry. */
	private static final Map<UUID, Long> DROPPED = new HashMap<>();

	private GuardService() {
	}

	/** The guard goes up (a sneaking use starts and no kit fills {@code GUARD}). Its first second is paid now. */
	public static void raise(ServerPlayer player) {
		if (!Moveset.guardArmed(player) || !player.isAlive() || Paralysis.blocksActions(player)
				|| UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) return;
		UUID id = player.getUUID();
		long now = player.level().getGameTime();
		Long dropped = DROPPED.get(id);
		if (dropped != null && now - dropped < GuardRules.DROP_LOCKOUT_TICKS) return;
		if (!payUpkeep(player)) {
			sayDry(player);
			return;
		}
		GUARDS.put(id, new Guard());
		armParry(player, now);
	}

	/** Each held tick while no kit fills {@code GUARD}: the upkeep, once a second. A guard that was never raised lets go. */
	public static void tick(ServerPlayer player) {
		Guard guard = GUARDS.get(player.getUUID());
		if (guard == null) {
			player.stopUsingItem();
			return;
		}
		guard.heldTicks++;
		if (GuardRules.upkeepDue(guard.heldTicks, TICKS_PER_SECOND) && !payUpkeep(player)) drop(player);
	}

	/**
	 * Each held tick while the slot's guard move claims nothing at the aim: the plain block stands in for the same hold,
	 * raised on the first such tick (its first second paid then) and kept up as {@link #tick} keeps it. A stand-in that
	 * cannot be raised lets the hold go, as a plain guard that could not be raised does.
	 */
	public static void standIn(ServerPlayer player) {
		if (GUARDS.containsKey(player.getUUID())) {
			tick(player);
			return;
		}
		raise(player);
		if (!GUARDS.containsKey(player.getUUID())) player.stopUsingItem();
	}

	/** The use stopped. A parry window the guard opened stays open to its end, as the cast's does. */
	public static void lower(ServerPlayer player) {
		GUARDS.remove(player.getUUID());
	}

	/**
	 * Whether {@code player} holds the plain guard up now. Safe on both sides: the server asks its own record, a client
	 * asks the hold it sees (its own, or what an onlooker's server sent), so the pace, the pose and the shield agree. A
	 * client counts a guard move's hold as the plain block while that move cannot answer ({@link Moveset#readiness}: it
	 * claims nothing at the aim, or its own condition refuses it), so a fallback hold looks like the plain block.
	 */
	public static boolean guarding(Player player) {
		if (player == null || !player.isAlive() || !player.isUsingItem()) return false;
		if (!Moveset.guardArmed(player) || MovesetHolds.held(player) != MovesetSlot.GUARD) return false;
		if (!player.level().isClientSide) return GUARDS.containsKey(player.getUUID());
		Optional<SculptingDispatcher.Selected> move = Moveset.held(player, MovesetSlot.GUARD);
		if (move.isEmpty()) return true;
		// An onlooker's move is the one their server sent; only its claim can be read here.
		if (Moveset.onlooker(player)) return SculptingDispatcher.claim(player, Verb.PROJECT, List.of(move.get())).isEmpty();
		return !Moveset.readiness(player, MovesetSlot.GUARD).ready();
	}

	/** Whether the server still records a raised guard for {@code player}, whatever they hold; for fixtures. */
	public static boolean hasSession(Player player) {
		return GUARDS.containsKey(player.getUUID());
	}

	/** The walking pace the guard holds its bearer to, for {@code VerbChannel}'s declared movement; empty when not guarding. */
	public static OptionalDouble movement(Player player) {
		if (!guarding(player)) return OptionalDouble.empty();
		return OptionalDouble.of(Math.max(0.0D, Math.min(1.0D, MovesetTuning.get().guardPace())));
	}

	// ── The block ──

	/**
	 * The guard's defender entry in {@code DamageStages} (the reduce band's first): a direct hit or projectile from
	 * inside the arc loses the block share, and the points taken off are paid for ({@link #meet} on
	 * {@link GuardTerms#plain()}). A block that cannot be paid lets the hit land whole and drops the guard. Explosions,
	 * falls, thorns, bypassing sources and a school's area or lingering hits are never met.
	 */
	public static void block(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F || !guarding(player)) return;
		Met met = meet(event, player, GuardTerms.plain());
		if (met.met()) struck(player, met.from(), met.projectile());
	}

	/**
	 * What a hit met by a guard came to (blood moveset, stage 3).
	 *
	 * @param result     whether the hit was met, missed (outside the arc, a source no guard meets, nothing to take off),
	 *                   or met and not paid for (it landed whole and the hold was dropped)
	 * @param taken      the points taken off the hit
	 * @param from       from the player back toward where the hit came from (a projectile's along its flight)
	 * @param projectile whether a projectile struck
	 */
	public record Met(Result result, float taken, Vec3 from, boolean projectile) {
		public enum Result {
			MISSED, MET, UNPAID
		}

		static final Met MISSED = new Met(Result.MISSED, 0.0F, Vec3.ZERO, false);

		public boolean met() {
			return result == Result.MET;
		}
	}

	/**
	 * The plain block's arithmetic for any guard (blood moveset, stage 3): a direct hit or projectile from inside
	 * {@code terms}' arc of the look (a projectile judged by where it flew from) loses {@code terms}' share, and the points
	 * taken off are paid at its price, by its owner's pulse or the plain block's own source. A hit that cannot be paid
	 * lands whole and the hold drops (the use stops, the dry line shows, and the plain block cannot be raised again for a
	 * moment). A dry owner's pulse takes off its work share of the points. Explosions, falls, thorns, bypassing sources
	 * and a school's area or lingering hits are never met. The caller has already decided its guard is up; this draws
	 * nothing, so a school guard shows its own look on a met hit. Server only.
	 */
	public static Met meet(LivingDamageEvent.Pre event, ServerPlayer player, GuardTerms terms) {
		if (event == null || player == null || terms == null || event.getNewDamage() <= 0.0F) return Met.MISSED;
		DamageSource source = event.getSource();
		Entity direct = source.getDirectEntity();
		if (!GuardRules.blockable(direct != null && direct != player, excluded(source))) return Met.MISSED;
		boolean projectile = direct instanceof Projectile;
		Vec3 toward = direct instanceof Projectile shot ? incoming(player, shot) : direct.position().subtract(player.position());
		if (!GuardRules.inArc(Vec3.directionFromRotation(0.0F, player.getYRot()), toward, terms.arcDegrees())) return Met.MISSED;
		float amount = event.getNewDamage();
		float blocked = GuardRules.blocked(amount, terms.share());
		if (blocked <= 0.0F) return Met.MISSED;
		OptionalDouble work = payMet(player, GuardRules.price(blocked, terms.mlPerPoint()), terms.owner());
		if (work.isEmpty()) {
			dropHold(player);
			return new Met(Met.Result.UNPAID, 0.0F, toward, projectile);
		}
		float taken = GuardRules.taken(blocked, work.getAsDouble());
		event.setNewDamage(amount - taken);
		return new Met(Met.Result.MET, taken, toward, projectile);
	}

	/** Pays for a met hit; the work share the payment bought (1 at full), or empty when it could not be paid. */
	private static OptionalDouble payMet(ServerPlayer player, double price, BloodManipulation owner) {
		if (owner == null) {
			if (price <= 0.0D) return OptionalDouble.of(1.0D);
			if (!HemoCapabilityAccess.getBloodVolume(player).isActive() || !BloodAccounting.canPayInFull(player, price, SOURCE)) {
				return OptionalDouble.empty();
			}
			BloodAccounting.pay(player, price, SOURCE);
			return OptionalDouble.of(1.0D);
		}
		return PulsePrice.pay(player, owner, price, 0);
	}

	private static boolean excluded(DamageSource source) {
		if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FALL)
				|| source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				|| source.is(DamageTypes.THORNS)) return true;
		return source instanceof SchoolDamageSource school && school.context().kind() != SchoolHitContext.Kind.DIRECT;
	}

	/** From the player back toward where a projectile came from. */
	private static Vec3 incoming(ServerPlayer player, Projectile shot) {
		Vec3 motion = shot.getDeltaMovement();
		return motion.horizontalDistanceSqr() > 1.0E-4D ? motion.scale(-1) : shot.position().subtract(player.position());
	}

	/** The blocked hit's mark at the shield: Riposte's contact flash, smaller, with a few cells and the parry's sound. */
	private static void struck(ServerPlayer player, Vec3 toward, boolean projectile) {
		ServerLevel level = player.serverLevel();
		Vec3 flat = new Vec3(toward.x, 0.0D, toward.z);
		Vec3 dir = flat.lengthSqr() < 1.0E-6D ? player.getLookAngle() : flat.normalize();
		Vec3 contact = player.getEyePosition().add(0.0D, -0.4D, 0.0D).add(dir.scale(0.55D));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.RIPOSTE_STRIKE, contact, contact.add(dir),
				projectile ? 0.5D : 0.6D, 8, PlainBlood.forCaster(player, projectile ? 2 : 1));
		level.sendParticles(HemoParticleData.bloodCell(GUARD_RED), contact.x, contact.y, contact.z,
				projectile ? 4 : 6, 0.2D, 0.15D, 0.2D, 0.05D);
		level.playSound(null, contact.x, contact.y, contact.z, projectile
						? SoundInit.MANIPULATION_HEMATIC_RIPOSTE_SWAT.get() : SoundInit.MANIPULATION_HEMATIC_RIPOSTE_PARRY.get(),
				SoundSource.PLAYERS, 0.55F, 0.75F + player.getRandom().nextFloat() * 0.1F);
	}

	// ── Upkeep and dropping ──

	private static boolean payUpkeep(ServerPlayer player) {
		return BloodAccounting.payUpkeep(player, MovesetTuning.get().guardUpkeepMlPerSecond(), SOURCE, TICKS_PER_SECOND, true)
				.satisfied();
	}

	/** The guard runs dry: it drops, the use stops, and it cannot be raised again for a moment. */
	private static void drop(ServerPlayer player) {
		if (GUARDS.remove(player.getUUID()) == null) return;
		dropped(player);
	}

	/**
	 * Whatever guard holds the use drops as the plain one does when it runs dry (blood moveset, stage 3): the use stops,
	 * the dry line shows, and the plain block cannot be raised again for a moment. A met hit that could not be paid ends
	 * here, and so does a school guard whose design drops the hold on an unpaid pulse (from its
	 * {@code VerbSculpting.refused}); a school's own re-raise lockout is its own. Server only.
	 */
	public static void dropHold(ServerPlayer player) {
		if (player == null) return;
		GUARDS.remove(player.getUUID());
		dropped(player);
	}

	private static void dropped(ServerPlayer player) {
		DROPPED.put(player.getUUID(), player.level().getGameTime());
		sayDry(player);
		player.stopUsingItem();
	}

	private static void sayDry(ServerPlayer player) {
		player.displayClientMessage(Component.translatable("message.hemomancy.moveset.guard_dry")
				.withStyle(ChatFormatting.DARK_RED), true);
	}

	// ── The parry ──

	/**
	 * Opens Riposte's window as its cast does ({@link GuardParry}, registered with it), charging nothing yet, when Riposte
	 * is known, off cooldown and could be paid for now. Its cooldown starts here, so a window that catches nothing costs
	 * nothing but that cooldown.
	 */
	private static void armParry(ServerPlayer player, long now) {
		Optional<BloodManipulation> riposte = Moveset.baseOwner(MovesetSlot.GUARD).filter(owner -> Moveset.knows(player, owner));
		Optional<GuardParry> parry = Moveset.parry();
		if (riposte.isEmpty() || parry.isEmpty()) return;
		BloodManipulation owner = riposte.get();
		if (owner.isOnCooldown(player) || !couldPayParry(player, owner)) return;
		parry.get().open().accept(player);
		PARRIES.put(player.getUUID(), now);
		owner.restartCooldown(player);
	}

	private static boolean couldPayParry(ServerPlayer player, BloodManipulation owner) {
		return HemoCapabilityAccess.getBloodTemperament(player).getAlignmentByTemper(owner.getTend()) >= owner.getAlignLevel()
				&& BloodAccounting.canPayInFull(player, owner.getCost(), BloodManipulation.SCULPTING);
	}

	/**
	 * Called by {@code HematicRiposteEvents} when a window catches a hit, once per window, before Riposte shortens its
	 * own cooldown. A window the guard opened is charged Riposte's price now, through Riposte on the Sculpting pulse's
	 * path (its gates, the cost ledger, Temper and practice); a window a cast opened was paid by the cast. Returns
	 * whether Riposte's shortened cooldown applies: false only when a guard's parry could not be paid, which also drops
	 * the guard.
	 */
	public static boolean parryLanded(ServerPlayer player) {
		Long armed = PARRIES.remove(player.getUUID());
		int window = Moveset.parry().map(GuardParry::chargeableTicks).orElse(0);
		if (armed == null || player.level().getGameTime() - armed > window) return true;
		Optional<BloodManipulation> owner = Moveset.baseOwner(MovesetSlot.GUARD);
		if (owner.isEmpty()) return true;
		boolean paid = PulsePrice.pay(player, owner.get(), owner.get().getCost(), 1).isPresent();
		if (!paid) drop(player);
		return paid;
	}

	// ── Session state ──

	private static void forget(Player player) {
		UUID id = player.getUUID();
		GUARDS.remove(id);
		PARRIES.remove(id);
		DROPPED.remove(id);
	}

	public static void clearSessionState() {
		GUARDS.clear();
		PARRIES.clear();
		DROPPED.clear();
	}

	/** Called by {@code TransientServerStateEvents} when the player logs out. */
	public static void logout(Player player) {
		forget(player);
	}

	@SubscribeEvent
	public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
		forget(event.getEntity());
	}

	@SubscribeEvent
	public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
		forget(event.getEntity());
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void onDeath(LivingDeathEvent event) {
		if (event.getEntity() instanceof ServerPlayer player) forget(player);
	}

	private static final class Guard {
		int heldTicks;
	}
}
