package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardTerms;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The slip's work (blood moveset, stage 3): Void Shroud's sheath peeling off in a blow's way. {@link VeilSlipSculpting}
 * holds it up while it claims (shade at the feet, the slip drawn); the negate band of the damage stages calls
 * {@link #defend} for every blow on a player (registered in {@code ManipulationInit}).
 *
 * <p>A direct blow or projectile, from any side, is taken off whole (half from a boss), paid as one pulse of Void
 * Shroud ({@link VeilSlipRules#price}); a dry pulse takes off its work share, never under three quarters, and a pulse that
 * cannot be paid lets the blow land whole and drops the guard. The striker is Obscured and, a creature that is no boss,
 * loses the caster for a moment; the caster is Veiled, their knockback for the tick is cancelled, and their first Gloam
 * tap out of the Veil is the chain's finisher ({@link #consumeOpening}). The slip is then spent: the claim lapses, so the
 * plain block stands in for the same hold until it re-forms. A striker slipped once meets the plain block's own numbers
 * until its window has passed. Areas, falls and anything with no striker are never slipped
 * ({@code GuardService.meet}'s source rules).
 *
 * <p>The spent slips, the strikers slipped and forgetting, the openings, the upkeep clock and the knockback flags are
 * session maps, cleared through {@code TransientServerStateEvents}. The owner's client keeps its own mirror of the spent
 * slip, stamped from the slip's cue, so its claim (the pose, the pace) agrees with the server's.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class VeilSlip {
	private static final String CUE_TICKER = "tenebris.slip";

	/** The game tick each caster's slip was last spent. */
	private static final Map<UUID, Long> SPENT = new HashMap<>();
	/** The owner's client: the game tick its own slip was last spent, from the slip's cue. */
	private static final Map<UUID, Long> CLIENT_SPENT = new ConcurrentHashMap<>();
	/** The game tick each caster's upkeep was last paid. */
	private static final Map<UUID, Long> UPKEPT = new HashMap<>();
	/** Per caster: each striker slipped and the tick it was. */
	private static final Map<UUID, Map<UUID, Long>> SLIPPED = new HashMap<>();
	/** Per slipped creature: whom it may not take again, and until when. */
	private static final Map<UUID, Forget> FORGET = new HashMap<>();
	/** Per caster: the tick their slip's Veil runs out, while its first tap is still a finisher. */
	private static final Map<UUID, Long> OPENINGS = new HashMap<>();
	/** Per caster: the tick a slip cancels their knockback in. */
	private static final Map<UUID, Long> KNOCKBACK = new HashMap<>();

	private VeilSlip() {
	}

	private record Forget(UUID caster, long until) {
	}

	// ── The claim ──

	/**
	 * Whether the slip holds for {@code player} now: their feet in shade ({@link TenebrisShade}) and the slip drawn. Safe
	 * on both sides; a client reads its mirror of shade and of its own spent slip.
	 */
	public static boolean holds(Player player) {
		return TenebrisShade.dark(player.level(), player.blockPosition()) && drawn(player);
	}

	/** The HUD's reason for a slip, step or tap that wants shade and has none (the owner's decision, 2026-11-27). */
	public static final String NEEDS_SHADE = "needs_shade";

	/** Ticks until {@code player}'s spent slip is drawn again; 0 when it is drawn. Safe on both sides, as {@link #drawn}. */
	public static long reformsIn(Player player) {
		Long spent = (player.level().isClientSide ? CLIENT_SPENT : SPENT).get(player.getUUID());
		if (spent == null || VeilSlipRules.drawn(spent, player.level().getGameTime())) return 0L;
		return spent + VeilSlipRules.RECHARGE_TICKS - player.level().getGameTime();
	}

	/** Whether {@code player}'s slip is drawn: never spent, or re-formed since. Safe on both sides. */
	public static boolean drawn(Player player) {
		Long spent = (player.level().isClientSide ? CLIENT_SPENT : SPENT).get(player.getUUID());
		return VeilSlipRules.drawn(spent == null ? Long.MIN_VALUE : spent, player.level().getGameTime());
	}

	/**
	 * Server: whether the slip is up for {@code player} now, so a blow meets it: the guard held, the slip's session open
	 * and claiming, and the plain block not standing in.
	 */
	public static boolean up(ServerPlayer player) {
		if (!player.isUsingItem() || MovesetHolds.held(player) != MovesetSlot.GUARD || GuardService.hasSession(player)) return false;
		SculptingSessions.Session session = SculptingSessions.current(player);
		return session != null && session.opened() && session.sculpting() instanceof VeilSlipSculpting && holds(player);
	}

	// ── Raise, upkeep, refusal ──

	/** The slip's first pulse was paid: its cue goes up and is kept for the rest of the guard's hold. */
	static void raised(ServerPlayer player) {
		if (!MovesetTicks.running(player, CUE_TICKER)) MovesetTicks.start(player, CUE_TICKER, new Cue());
	}

	/** Whether the upkeep falls due on this tick: at the first raise and every {@link VeilSlipRules#UPKEEP_CADENCE} after. */
	static boolean upkeepDue(ServerPlayer player) {
		Long last = UPKEPT.get(player.getUUID());
		return VeilSlipRules.upkeepDue(last == null ? -1L : player.level().getGameTime() - last);
	}

	/** A pulse was paid: when it was the upkeep, its clock restarts. */
	static void upkept(ServerPlayer player) {
		if (upkeepDue(player)) UPKEPT.put(player.getUUID(), player.level().getGameTime());
	}

	/** An upkeep could not be paid: the guard drops as the plain one does when it runs dry. */
	static void refused(ServerPlayer player) {
		GuardService.dropHold(player);
	}

	// ── The blow ──

	/**
	 * The slip's entry in the negate band: while it is up, a direct blow or projectile from any side is taken off whole
	 * (half from a boss) and paid as one pulse of Void Shroud; a striker slipped within its window meets the plain block's
	 * own numbers instead. A blow that cannot be paid lands whole and drops the guard.
	 */
	public static void defend(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F || !up(player)) return;
		DamageSource source = event.getSource();
		Entity striker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
		if (striker == null || striker == player) return;
		long now = player.level().getGameTime();
		if (recentlySlipped(player, striker, now)) {
			// Once slipped, the same striker meets the plain block until its window passes.
			GuardService.meet(event, player, GuardTerms.plain());
			return;
		}
		BloodManipulation owner = ManipulationInit.void_shroud.get();
		boolean boss = striker instanceof LivingEntity body && HemoEntityPredicates.isBoss(body);
		float amount = event.getNewDamage();
		// The plain block's source and side rules, at no price: the slip prices the whole blow itself below.
		GuardService.Met met = GuardService.meet(event, player, GuardTerms.plain()
				.share(boss ? VeilSlipRules.BOSS_SHARE : 1.0D).price(0.0D).arc(180.0D));
		if (!met.met()) return;
		OptionalDouble work = PulsePrice.pay(player, owner, VeilSlipRules.price(amount), VeilSlipRules.PRICE_CADENCE, 1);
		if (work.isEmpty()) {
			event.setNewDamage(amount);
			GuardService.dropHold(player);
			return;
		}
		event.setNewDamage(Math.max(0.0F, amount - VeilSlipRules.taken(amount, work.getAsDouble(), boss)));
		slipped(player, owner, striker, met.from(), boss, now);
	}

	/** Whether {@code striker} was slipped by {@code player} within its window. */
	private static boolean recentlySlipped(ServerPlayer player, Entity striker, long now) {
		Map<UUID, Long> slipped = SLIPPED.get(player.getUUID());
		Long at = slipped == null ? null : slipped.get(striker.getUUID());
		return at != null && VeilSlipRules.recentlySlipped(at, now);
	}

	/** A blow was slipped: the slip is spent, the striker Obscured and lost, the caster Veiled, the shed shade shown. */
	private static void slipped(ServerPlayer player, BloodManipulation owner, Entity striker, Vec3 from, boolean boss, long now) {
		UUID id = player.getUUID();
		SPENT.put(id, now);
		Map<UUID, Long> mine = SLIPPED.computeIfAbsent(id, key -> new HashMap<>());
		// A striker past its window reads as never slipped, so it leaves the map rather than gather in it.
		mine.values().removeIf(at -> !VeilSlipRules.recentlySlipped(at, now));
		mine.put(striker.getUUID(), now);
		KNOCKBACK.put(id, now);
		if (striker instanceof LivingEntity body) {
			SchoolStates.apply(SchoolDamage.context(owner, player), player, body, SchoolState.OBSCURED, VeilSlipRules.OBSCURED_TICKS, 1);
		}
		// A creature loses the caster for a moment; a boss and a player keep their aim.
		if (striker instanceof Mob mob && !boss) {
			ManipulationCombatHelper.untarget(mob);
			// A creature whose window has run out (or that died inside it) leaves the map here, not only on its next target.
			FORGET.values().removeIf(forget -> now >= forget.until());
			FORGET.put(mob.getUUID(), new Forget(id, now + VeilSlipRules.FORGET_TICKS));
		}
		SchoolStates.apply(player, player, SchoolState.VEILED, VeilSlipRules.VEILED_TICKS);
		OPENINGS.put(id, now + VeilSlipRules.VEILED_TICKS);
		Vec3 flat = new Vec3(from.x, 0.0D, from.z);
		Vec3 toward = flat.lengthSqr() < 1.0E-6D ? player.getLookAngle() : flat.normalize();
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.VEIL_SLIP, player.position().add(0.0D, 1.0D, 0.0D).add(toward),
				1.0D, VeilSlipRules.RECHARGE_TICKS, VeilSlipRules.CUE_SLIPPED);
		ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, "void_shroud", 1.0F);
	}

	/**
	 * Asked by Gloam Laceration's tap chain before it counts a tap ({@code LashStyle.opensChain}): true, once, when this
	 * tap is the first out of a slip's Veil, which makes it the chain's finisher.
	 */
	public static boolean consumeOpening(Player player) {
		Long until = OPENINGS.remove(player.getUUID());
		return until != null && player.level().getGameTime() <= until && SchoolStates.has(player, SchoolState.VEILED);
	}

	/** Whether a slip cancels {@code player}'s knockback this tick; for fixtures. */
	public static boolean cancelsKnockback(Player player) {
		Long at = KNOCKBACK.get(player.getUUID());
		return at != null && at == player.level().getGameTime();
	}

	/** Whether {@code player}'s slip is spent now (server); for fixtures. */
	public static boolean spent(Player player) {
		return !drawn(player);
	}

	// ── The owner's client ──

	/** The owner's client: its slip was spent at {@code gameTime} (the slip's cue arrived for it). */
	public static void spentOnClient(Player player, long gameTime) {
		CLIENT_SPENT.put(player.getUUID(), gameTime);
	}

	/** The owner's client forgets its mirror (a world change). */
	public static void clearClient() {
		CLIENT_SPENT.clear();
	}

	// ── Events ──

	/** The slip's tick takes the knockback with it. */
	@SubscribeEvent
	public static void knockBack(LivingKnockBackEvent event) {
		if (KNOCKBACK.isEmpty() || !(event.getEntity() instanceof ServerPlayer player)) return;
		if (cancelsKnockback(player)) event.setCanceled(true);
	}

	/** A slipped creature cannot take the caster again inside its window. */
	@SubscribeEvent
	public static void changeTarget(LivingChangeTargetEvent event) {
		if (FORGET.isEmpty() || !(event.getNewAboutToBeSetTarget() instanceof Player target)) return;
		Forget forget = FORGET.get(event.getEntity().getUUID());
		if (forget == null) return;
		if (event.getEntity().level().getGameTime() >= forget.until()) {
			FORGET.remove(event.getEntity().getUUID());
			return;
		}
		if (forget.caster().equals(target.getUUID())) event.setCanceled(true);
	}

	// ── The cue ──

	/**
	 * The slip's cue for the rest of the guard's hold: drawn while it holds (refreshed), cleared while it does not, and
	 * left to the slipped cue's own re-forming while it is spent. Ends when the guard comes down.
	 */
	private static final class Cue implements MovesetTicks.Ticker {
		private int state = -1;
		private long sentAt;

		@Override
		public boolean tick(ServerPlayer player) {
			if (!player.isUsingItem() || MovesetHolds.held(player) != MovesetSlot.GUARD) return false;
			long now = player.level().getGameTime();
			if (!drawn(player)) {
				state = VeilSlipRules.CUE_SLIPPED;
				return true;
			}
			int next = holds(player) ? VeilSlipRules.CUE_DRAWN : 0;
			if (next != state || next == VeilSlipRules.CUE_DRAWN && now - sentAt >= VeilSlipRules.DRAWN_CUE_REFRESH) {
				if (next == VeilSlipRules.CUE_DRAWN) {
					ManipulationVisuals.attached(player, ManipulationVisuals.Form.VEIL_SLIP, 1.0D, VeilSlipRules.DRAWN_CUE_TICKS,
							VeilSlipRules.CUE_DRAWN);
				} else {
					ManipulationVisuals.attached(player, ManipulationVisuals.Form.VEIL_SLIP, 0.0D, 0, 0);
				}
				state = next;
				sentAt = now;
			}
			return true;
		}

		@Override
		public void end(ServerPlayer player, MovesetTicks.End why) {
			UPKEPT.remove(player.getUUID());
			if (why != MovesetTicks.End.LOGOUT) ManipulationVisuals.attached(player, ManipulationVisuals.Form.VEIL_SLIP, 0.0D, 0, 0);
		}
	}

	// ── Session state ──

	public static void clearSessionState() {
		SPENT.clear();
		UPKEPT.clear();
		SLIPPED.clear();
		FORGET.clear();
		OPENINGS.clear();
		KNOCKBACK.clear();
	}

	public static void logout(Player player) {
		UUID id = player.getUUID();
		SPENT.remove(id);
		UPKEPT.remove(id);
		SLIPPED.remove(id);
		OPENINGS.remove(id);
		KNOCKBACK.remove(id);
		FORGET.values().removeIf(forget -> forget.caster().equals(id));
	}
}
