package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.damage.HemoDamageTypes;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.DeadPledgeSyncPacket;
import com.vincenthuto.hemomancy.common.util.LastSent;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Dead Pledge's tally of knots (blood moveset, stage 3; every number is {@link DeadPledgeRules}'): per player, what
 * is pledged under an open pledge and what is owed from one that has closed. The defer band's last entry
 * ({@link #defer}) moves a blow's points onto the open pledge instead of letting them land, and marks a striker in reach
 * with Necrosis; when the pledge closes its points are owed, the first instalment falls at once and one more every half
 * second after, whatever later pledge is open; a reader of what lands ({@link #redeem}) redeems owed points, then pledged
 * ones, when the pledger harms an afflicted body. After each close a new pledge cannot be raised for a while: the guard
 * key answers with the plain block.
 *
 * <p>A pledge is opened by the held guard ({@link DeadPledgeSculpting}) or the R cast ({@link DeadPledgeManip}). Its
 * instalments are its own damage type, which bypasses armour, knocks nothing back and is never pledged again. Death
 * clears it; a change of dimension keeps it; a logout saves everything pledged and owed as owed ({@link DeadPledgeSave})
 * and the instalments resume a moment after the next login. The tallies and what was last sent are session state,
 * cleared through {@code TransientServerStateEvents}. The owner's client mirror of the last sync lives here too.
 */
public final class DeadPledgeTally {
	/** The instalments' damage type. */
	public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Hemomancy.rloc("dead_pledge"));
	/** The owner memory, whose cast event the held guard's raise sounds. */
	private static final String OWNER = "dead_pledge";

	/** How a pledge was opened. */
	public enum Kind {
		/** The held guard: its upkeep is paid each half second and grows with what it takes. */
		HELD,
		/** The R cast: paid whole by the cast, open for its own window, holding nothing. */
		CAST
	}

	/** One player's pledge. */
	private static final class Pledge {
		boolean open;
		Kind kind = Kind.HELD;
		long openedAt;
		long lastUpkeep = Long.MIN_VALUE;
		float pledged;
		float owed;
		/** Points pledged since the held pledge's last upkeep. */
		float since;
		long closedAt = Long.MIN_VALUE;
		long lastFall = Long.MIN_VALUE;
		/** No instalment falls before this tick (a login's grace). */
		long resumeAt = Long.MIN_VALUE;
		/** The tick the keyed cues were last refreshed. */
		long cuedAt = Long.MIN_VALUE;

		boolean empty() {
			return !open && pledged <= 0.0F && owed <= 0.0F;
		}
	}

	/** What the owner was last sent. */
	private record Sent(float pledged, float owed, boolean open, long closedAt) {
	}

	private static final Map<UUID, Pledge> PLEDGES = new HashMap<>();
	private static final LastSent<Sent> SENT = new LastSent<>();

	/** The owner's client: the last sync. */
	private static float clientPledged, clientOwed;
	private static boolean clientOpen;
	private static long clientLockoutUntil = Long.MIN_VALUE;

	private DeadPledgeTally() {
	}

	// ── Opening and closing ──

	/**
	 * Opens a pledge for {@code player} by {@code kind}. A held pledge raised over an open cast one takes it over (its
	 * window starts again); a cast pledge is refused while one is open. Refused while the re-raise wait runs.
	 */
	public static boolean open(ServerPlayer player, Kind kind) {
		long now = player.level().getGameTime();
		Pledge pledge = PLEDGES.computeIfAbsent(player.getUUID(), id -> new Pledge());
		if (pledge.open && kind == Kind.CAST) return false;
		if (!pledge.open && lockedOut(player)) return false;
		boolean raised = !pledge.open;
		pledge.open = true;
		pledge.kind = kind;
		pledge.openedAt = now;
		pledge.lastUpkeep = now;
		pledge.since = 0.0F;
		if (raised) ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE, 0.0D, 0, 0);
		// The held guard's raise sounds the cast event; the R cast's pledge sounds from the cast itself.
		if (raised && kind == Kind.HELD) ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, OWNER, 1.0F);
		cue(player, pledge, now, true);
		return true;
	}

	/**
	 * The pledge closes (let go, its window run out, or a pulse unpaid): what is pledged is owed now, the first
	 * instalment falls at once and the re-raise wait starts. Nothing when no pledge is open.
	 */
	public static void close(ServerPlayer player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		if (pledge == null || !pledge.open) return;
		long now = player.level().getGameTime();
		pledge.open = false;
		pledge.owed = Math.min(DeadPledgeRules.CAP, pledge.owed + pledge.pledged);
		pledge.pledged = 0.0F;
		pledge.since = 0.0F;
		pledge.closedAt = now;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE, 0.0D, 0, 0);
		if (pledge.owed > 0.0F && now >= pledge.resumeAt) fall(player, pledge, now);
		cue(player, pledge, now, true);
		sync(player, pledge);
	}

	/** Whether a pledge is open for {@code player}; on the owner's client, by the last sync. */
	public static boolean isOpen(Player player) {
		if (player.level().isClientSide) return clientOpen;
		Pledge pledge = PLEDGES.get(player.getUUID());
		return pledge != null && pledge.open;
	}

	/** Whether the re-raise wait runs for {@code player} now; on the owner's client, by the last sync. */
	public static boolean lockedOut(Player player) {
		if (player.level().isClientSide) return player.level().getGameTime() < clientLockoutUntil;
		Pledge pledge = PLEDGES.get(player.getUUID());
		return pledge != null && !pledge.open && pledge.closedAt != Long.MIN_VALUE
				&& !DeadPledgeRules.mayRaise(player.level().getGameTime() - pledge.closedAt);
	}

	/** Ticks of the re-raise wait still to run for {@code player}, 0 when none; read as {@link #lockedOut} reads it. */
	public static long lockoutLeft(Player player) {
		if (!lockedOut(player)) return 0L;
		long now = player.level().getGameTime();
		if (player.level().isClientSide) return clientLockoutUntil - now;
		return PLEDGES.get(player.getUUID()).closedAt + DeadPledgeRules.RERAISE_LOCKOUT - now;
	}

	// ── The held pledge's upkeep ──

	/** Whether the held pledge's upkeep falls due on this tick: at the raise (none open yet), then each half second. */
	static boolean upkeepDue(ServerPlayer player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		if (pledge == null || !pledge.open) return true;
		return pledge.kind == Kind.HELD && DeadPledgeRules.upkeepDue(player.level().getGameTime() - pledge.lastUpkeep);
	}

	/** The upkeep due now: its base and a price for each point pledged since the last. */
	static double upkeepPrice(ServerPlayer player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		if (pledge != null && pledge.open && pledge.kind == Kind.CAST) return DeadPledgeRules.castUpkeep();
		return DeadPledgeRules.upkeep(pledge == null || !pledge.open ? 0.0F : pledge.since);
	}

	/** A pulse was paid: when it was the upkeep, the clock and the points since start again. */
	static void upkept(ServerPlayer player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		long now = player.level().getGameTime();
		// The raise's own pulse was paid before the pledge opened, and opening starts the clock.
		if (pledge == null || !pledge.open || pledge.kind != Kind.HELD || !DeadPledgeRules.upkeepDue(now - pledge.lastUpkeep)) return;
		pledge.lastUpkeep = now;
		pledge.since = 0.0F;
	}

	// ── The defer band and the reader ──

	/**
	 * The Dead Pledge's entry in the defer band, last of the defenders: while a pledge is open (and a held one is still
	 * held), a blow's points are pledged instead of landing, up to the cap with the excess landing now. A living striker
	 * that struck in reach, not by a projectile, takes Necrosis. What bypasses invulnerability, falls, drowning, starving,
	 * the world border and the pledge's own instalments land as struck.
	 */
	public static void defer(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player)) return;
		Pledge pledge = PLEDGES.get(player.getUUID());
		if (pledge == null || !pledge.open || (pledge.kind == Kind.HELD && !player.isUsingItem())) return;
		float amount = event.getNewDamage();
		DamageSource source = event.getSource();
		if (amount <= 0.0F || excluded(source)) return;
		float deferred = DeadPledgeRules.deferred(amount, pledge.pledged, pledge.owed);
		if (deferred > 0.0F) {
			event.setNewDamage(amount - deferred);
			pledge.pledged += deferred;
			if (pledge.kind == Kind.HELD) pledge.since += deferred;
		}
		Entity direct = source.getDirectEntity();
		boolean projectile = direct instanceof Projectile;
		if (direct instanceof LivingEntity striker && direct == source.getEntity() && striker != player
				&& DeadPledgeRules.marksStriker(true, projectile, striker.distanceTo(player))) {
			SchoolStates.apply(player, striker, SchoolState.NECROSIS, DeadPledgeRules.STRIKER_NECROSIS);
		}
		if (deferred > 0.0F) {
			// A burst of the pledge's form is a knot forming where the blow struck, drawn to the forearm.
			Vec3 struck = direct == null ? player.getEyePosition() : direct.getBoundingBox().getCenter();
			ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.PLEDGE, struck, player.getBoundingBox().getCenter(),
					deferred, DeadPledgeRules.KNOT_TICKS, DeadPledgeRules.knots(pledge.pledged));
			cue(player, pledge, player.level().getGameTime(), true);
		}
	}

	/**
	 * The Dead Pledge's reader of what lands: a blow the pledger lands on an afflicted body redeems owed points first,
	 * then pledged ones, half a point for each point dealt and three for a kill. Grave Debt counts as one affliction
	 * among six; nothing here reads it by name.
	 */
	public static void redeem(LivingDamageEvent.Pre event) {
		LivingEntity body = event.getEntity();
		if (!(event.getSource().getEntity() instanceof ServerPlayer pledger) || pledger == body
				|| !HemoDamageTypes.paysAttacker(event.getSource())) return;
		Pledge pledge = PLEDGES.get(pledger.getUUID());
		if (pledge == null || pledge.pledged + pledge.owed <= 0.0F || !MortemAfflictions.afflicted(body)) return;
		float held = body.getHealth() + body.getAbsorptionAmount();
		float dealt = Math.min(event.getNewDamage(), held);
		if (dealt <= 0.0F) return;
		float[] after = DeadPledgeRules.redeem(pledge.pledged, pledge.owed,
				DeadPledgeRules.redeemed(dealt, event.getNewDamage() >= held));
		pledge.pledged = after[0];
		pledge.owed = after[1];
		// A burst of the owed form with count 2 is a redeemed knot lifting from the pledger to the struck body.
		ManipulationVisuals.burst(pledger.serverLevel(), ManipulationVisuals.Form.PLEDGE_OWED, pledger.getBoundingBox().getCenter(),
				body.getBoundingBox().getCenter(), dealt, DeadPledgeRules.REDEEM_TICKS, 2);
		cue(pledger, pledge, pledger.level().getGameTime(), true);
		sync(pledger, pledge);
	}

	/** Whether a blow is never pledged. */
	static boolean excluded(DamageSource source) {
		String type = source.typeHolder().unwrapKey().map(key -> key.location().toString()).orElse("");
		return DeadPledgeRules.excluded(source.is(DamageTypeTags.BYPASSES_INVULNERABILITY), source.is(DamageTypeTags.IS_FALL),
				source.is(DamageTypeTags.IS_DROWNING), type);
	}

	// ── Each tick ──

	/**
	 * One server tick of {@code player}'s pledge: an open one whose window has run out closes, an instalment falls when
	 * one is due, and the owner is told what changed. A pledge with nothing left is forgotten once its wait is over.
	 */
	public static void tick(ServerPlayer player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		if (pledge == null) return;
		if (!player.isAlive()) {
			clear(player);
			return;
		}
		long now = player.level().getGameTime();
		if (pledge.open && DeadPledgeRules.expired(now - pledge.openedAt, pledge.kind == Kind.CAST)) close(player);
		if (pledge.owed > 0.0F && now >= pledge.resumeAt
				&& (pledge.lastFall == Long.MIN_VALUE || DeadPledgeRules.falls(now - pledge.lastFall))) {
			fall(player, pledge, now);
		}
		if (PLEDGES.get(player.getUUID()) != pledge) return;
		cue(player, pledge, now, false);
		sync(player, pledge);
		if (pledge.empty() && !lockedOut(player)) {
			PLEDGES.remove(player.getUUID());
			sync(player, null);
		}
	}

	/**
	 * One instalment falls due: it lands as the pledge's own damage, with no source entity. Only an instalment that
	 * lands is taken off what is owed: one a shelter turns away (a Gravewalk, a nerve passage, a parry) stays owed and
	 * falls again at the next cadence, so no shelter holds a pledge off.
	 */
	private static void fall(ServerPlayer player, Pledge pledge, long now) {
		float due = DeadPledgeRules.instalment(pledge.owed);
		pledge.lastFall = now;
		if (due <= 0.0F || !player.hurt(source(player), due)) return;
		pledge.owed = Math.max(0.0F, pledge.owed - due);
		// A burst of the owed form with count 1 is a knot sinking into the chest as it falls due.
		ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.PLEDGE_OWED, player.getBoundingBox().getCenter(),
				player.getBoundingBox().getCenter(), due, DeadPledgeRules.SINK_TICKS, 1);
	}

	/** The instalments' damage source: the pledge's own type, struck by no one. */
	public static DamageSource source(Player player) {
		return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
	}

	// ── Cues and the owner's readout ──

	/**
	 * The keyed cues on the caster: the open pledge ({@code PLEDGE}: radius what is pledged, count its knots) and what is
	 * owed ({@code PLEDGE_OWED}: radius what is owed, count its knots), each refreshed when it changes and before it would
	 * lapse, and retired when it is gone.
	 */
	private static void cue(ServerPlayer player, Pledge pledge, long now, boolean changed) {
		if (!changed && pledge.cuedAt != Long.MIN_VALUE && now - pledge.cuedAt < DeadPledgeRules.CUE_TICKS / 2) return;
		pledge.cuedAt = now;
		if (pledge.open) ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE, pledge.pledged,
				DeadPledgeRules.CUE_TICKS, Math.max(1, DeadPledgeRules.knots(pledge.pledged)));
		if (pledge.owed > 0.0F) ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE_OWED, pledge.owed,
				DeadPledgeRules.CUE_TICKS, DeadPledgeRules.knots(pledge.owed));
		else if (changed) ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE_OWED, 0.0D, 0, 0);
	}

	/** Tells the owner the two counts, whether a pledge is open and the re-raise wait, when any of it changed. */
	private static void sync(ServerPlayer player, Pledge pledge) {
		Sent now = pledge == null ? new Sent(0.0F, 0.0F, false, Long.MIN_VALUE)
				: new Sent(pledge.pledged, pledge.owed, pledge.open, pledge.closedAt);
		if (!SENT.changed(player, now) || player.connection == null) return;
		int lockout = pledge == null || pledge.closedAt == Long.MIN_VALUE ? 0
				: (int) Math.max(0L, pledge.closedAt + DeadPledgeRules.RERAISE_LOCKOUT - player.level().getGameTime());
		PacketHandler.sendToPlayer(player, new DeadPledgeSyncPacket(now.pledged(), now.owed(), now.open(), lockout));
	}

	/** The owner's client: the last sync arrived at its game tick {@code gameTime}. */
	public static void mirror(DeadPledgeSyncPacket packet, long gameTime) {
		clientPledged = packet.pledged();
		clientOwed = packet.owed();
		clientOpen = packet.open();
		clientLockoutUntil = gameTime + packet.lockoutTicks();
	}

	/** The owner's client: what is pledged, by the last sync. For the guard cell's pale fill. */
	public static float mirroredPledged() {
		return clientPledged;
	}

	/** The owner's client: what is owed, by the last sync. For the guard cell's dark fill. */
	public static float mirroredOwed() {
		return clientOwed;
	}

	/** The owner's client forgets its mirror (a world change). */
	public static void clearClient() {
		clientPledged = 0.0F;
		clientOwed = 0.0F;
		clientOpen = false;
		clientLockoutUntil = Long.MIN_VALUE;
	}

	// ── Queries ──

	/** What is pledged for {@code player} now. For tests. */
	public static float pledged(Player player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		return pledge == null ? 0.0F : pledge.pledged;
	}

	/** What is owed by {@code player} now. For tests. */
	public static float owed(Player player) {
		Pledge pledge = PLEDGES.get(player.getUUID());
		return pledge == null ? 0.0F : pledge.owed;
	}

	/** Test hook: sets the two counts (an open pledge keeps its window). */
	public static void set(ServerPlayer player, float pledged, float owed) {
		Pledge pledge = PLEDGES.computeIfAbsent(player.getUUID(), id -> new Pledge());
		pledge.pledged = Math.max(0.0F, pledged);
		pledge.owed = Math.max(0.0F, owed);
	}

	// ── Login, death, logout ──

	/** The player joined: what a logout saved is owed again, falling a moment from now. */
	public static void restore(ServerPlayer player) {
		float owed = DeadPledgeSave.take(player);
		if (owed <= 0.0F) return;
		Pledge pledge = PLEDGES.computeIfAbsent(player.getUUID(), id -> new Pledge());
		pledge.open = false;
		pledge.pledged = 0.0F;
		pledge.owed = Math.min(DeadPledgeRules.CAP, pledge.owed + owed);
		pledge.resumeAt = player.level().getGameTime() + DeadPledgeRules.LOGIN_GRACE;
		pledge.lastFall = Long.MIN_VALUE;
	}

	/** Death clears the pledge whole. */
	public static void clear(ServerPlayer player) {
		if (PLEDGES.remove(player.getUUID()) == null) return;
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE, 0.0D, 0, 0);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.PLEDGE_OWED, 0.0D, 0, 0);
		// The owner's guard cell and panel line read the last sync: tell it the pledge is gone.
		sync(player, null);
	}

	// ── Session state ──

	public static void clearSessionState() {
		PLEDGES.clear();
		SENT.clear();
	}

	/**
	 * The player leaves: everything pledged and owed is saved as owed for their return and nothing lands now; the tally
	 * and what was last sent are forgotten.
	 */
	public static void logout(Player player) {
		Pledge pledge = PLEDGES.remove(player.getUUID());
		if (pledge != null && player instanceof ServerPlayer server && player.isAlive()) {
			DeadPledgeSave.save(server, DeadPledgeRules.saved(pledge.pledged, pledge.owed));
		}
		SENT.forget(player);
	}
}
