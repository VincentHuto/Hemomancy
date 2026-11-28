package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardTerms;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * The Specular Pane's work (blood moveset, stage 3; {@link SpecularPaneRules} holds its numbers): the raised pane, what
 * it returns, and what it meets. {@link SpecularPaneSculpting} raises, holds and lowers it.
 *
 * <p>It is a mirror and stops nothing that is thrown. Each held tick it finds every projectile whose next move would
 * cross it ({@link #hold}, the early catch) and returns it at once: back at its shooter's body when the shooter is
 * Illuminated, else off its face, so a squarely faced pane sends a shot straight back and an angled one banks it. A shot
 * the early catch missed is returned at the caster's body instead ({@link #backstop}). A return keeps its speed (half
 * again on a fresh pane), becomes the caster's, and is paid as one pulse of the pane; one that cannot be paid passes
 * untouched. What a returned shot lands on is lit and warms the focus ({@link #returned}, a reader of what lands). A
 * melee blow from the front is met as the plain block meets it ({@link #struck}, the reduce band), and the striker is
 * glared: blinded, pushed back, lit, and made the focus. Projectiles in {@code #hemomancy:pane_unreflectable} pass.
 *
 * <p>The raised panes, the last lowers, the dry lockouts, the glare gaps and the returned shots are session maps,
 * cleared through {@code TransientServerStateEvents}.
 */
public final class SpecularPaneGuard {
	/** The pane's own memory id. */
	public static final String OWNER = "specular_pane";
	/** Projectiles the pane cannot return: they pass through and land as they would. */
	public static final TagKey<EntityType<?>> UNREFLECTABLE = TagKey.create(Registries.ENTITY_TYPE, Hemomancy.rloc("pane_unreflectable"));

	private static final Map<UUID, Raised> PANES = new HashMap<>();
	private static final Map<UUID, Long> LAST_LOWER = new HashMap<>();
	private static final Map<UUID, Long> DRY_AT = new HashMap<>();
	/** Per caster: each striker's id to the tick it was last glared. */
	private static final Map<UUID, Map<Integer, Long>> GLARED = new HashMap<>();
	/** Each returned shot's id to whose it is now, for {@link SpecularPaneRules#RETURN_MEMORY_TICKS}. */
	private static final Map<Integer, Returned> RETURNED = new HashMap<>();

	private SpecularPaneGuard() {
	}

	/** One raise: when it went up, how long before it the last was lowered (-1 for never), its upkeep, and its facing. */
	private static final class Raised {
		final long raisedAt;
		final long fromLastLower;
		long lastUpkeep;
		Vec3 normal;

		Raised(long raisedAt, long fromLastLower, Vec3 normal) {
			this.raisedAt = raisedAt;
			this.fromLastLower = fromLastLower;
			this.lastUpkeep = raisedAt;
			this.normal = normal;
		}
	}

	private record Returned(UUID caster, ResourceKey<Level> level, boolean fresh, long until) {
	}

	// ── Raise, hold, lower ──

	/** The pane went up, its first upkeep paid, facing the look. */
	static void raise(ServerPlayer player) {
		long now = now(player);
		Long last = LAST_LOWER.get(player.getUUID());
		Raised raised = new Raised(now, last == null ? -1L : now - last, player.getLookAngle());
		PANES.put(player.getUUID(), raised);
		cue(player, raised, fresh(player, raised) ? SpecularPaneRules.CUE_FRESH : SpecularPaneRules.CUE_RAISED);
		ManipulationCastSounds.play(player.level(), player.blockPosition(), SoundSource.PLAYERS, OWNER, 1.0F);
	}

	/** Whether the upkeep falls due on this tick: at the raise (no raise yet) and every upkeep cadence after it. */
	static boolean upkeepDue(ServerPlayer player) {
		Raised raised = PANES.get(player.getUUID());
		return raised == null || SpecularPaneRules.upkeepDue(now(player) - raised.lastUpkeep);
	}

	/** A pulse was paid: when it was the upkeep, the clock restarts and the pane's cue is kept alive. */
	static void upkept(ServerPlayer player) {
		Raised raised = PANES.get(player.getUUID());
		if (raised == null || !SpecularPaneRules.upkeepDue(now(player) - raised.lastUpkeep)) return;
		raised.lastUpkeep = now(player);
		cue(player, raised, fresh(player, raised) ? SpecularPaneRules.CUE_FRESH : SpecularPaneRules.CUE_RAISED);
	}

	/**
	 * One held tick: the pane turns toward the look by at most its turn rate, then every projectile within reach whose
	 * next move crosses its rectangle is returned now. The speed-scaled search means no shot can end one tick outside it
	 * and its next past the pane.
	 */
	static void hold(ServerPlayer player) {
		Raised raised = PANES.get(player.getUUID());
		if (raised == null || !(player.level() instanceof ServerLevel level)) return;
		raised.normal = SpecularPaneRules.turn(raised.normal, player.getLookAngle());
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(player.getEyePosition(), raised.normal);
		Vec3 eye = player.getEyePosition();
		AABB around = new AABB(eye, eye).inflate(SpecularPaneRules.searchRadius(SpecularPaneRules.MAX_SEARCH_SPEED));
		List<Projectile> near = level.getEntitiesOfClass(Projectile.class, around, shot -> reflectable(player, shot));
		for (Projectile shot : near) {
			Vec3 motion = shot.getDeltaMovement();
			if (shot.position().distanceTo(eye) > SpecularPaneRules.searchRadius(motion.length())) continue;
			if (!SpecularPaneRules.crosses(pane, shot.position(), motion, shot.getBbWidth() * 0.5D)) continue;
			returnShot(player, raised, pane, shot, SpecularPaneRules.contact(pane, shot.position(), motion));
		}
	}

	/** The pane came down: it is gone, and the time is kept for the next raise's fresh window. */
	static void lower(ServerPlayer player) {
		if (PANES.remove(player.getUUID()) == null) return;
		LAST_LOWER.put(player.getUUID(), now(player));
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.SPECULAR_PANE, 0.0D, 0, 0);
	}

	/**
	 * An upkeep pulse could not be paid (or a raise was refused inside the lockout): the pane drops as the plain guard
	 * does when it runs dry, and cannot be raised again for {@link SpecularPaneRules#DRY_LOCKOUT} ticks from the first
	 * dry pulse.
	 */
	static void refused(ServerPlayer player) {
		if (!lockedOut(player)) DRY_AT.put(player.getUUID(), now(player));
		lower(player);
		GuardService.dropHold(player);
	}

	/** Whether {@code player}'s pane ran dry too lately to be raised again. */
	static boolean lockedOut(ServerPlayer player) {
		Long dry = DRY_AT.get(player.getUUID());
		return dry != null && now(player) - dry < SpecularPaneRules.DRY_LOCKOUT;
	}

	// ── Returning ──

	/**
	 * Returns {@code shot} off the pane at {@code contact}: paid as one pulse of the pane, it leaves back at an
	 * Illuminated shooter's body, else by reflection off the pane, at its own speed (half again fresh), and becomes the
	 * caster's. Returns false, touching nothing, when the return cannot be paid.
	 */
	private static boolean returnShot(ServerPlayer player, Raised raised, SpecularPaneRules.Pane pane, Projectile shot, Vec3 contact) {
		BloodManipulation owner = owner();
		if (owner == null) return false;
		OptionalDouble paid = PulsePrice.pay(player, owner, SpecularPaneRules.RETURN_ML, SpecularPaneRules.RETURN_CADENCE, 0);
		if (paid.isEmpty()) return false;
		boolean fresh = fresh(player, raised);
		Vec3 incoming = shot.getDeltaMovement();
		double speed = SpecularPaneRules.returnSpeed(incoming.length(), fresh);
		LivingEntity shooter = litShooter(player, shot);
		Vec3 out = shooter != null
				? SpecularPaneRules.aimAt(shot.position(), shooter.getBoundingBox().getCenter(), speed,
						shot instanceof AbstractArrow ? SpecularPaneRules.ARROW_GRAVITY : 0.0D)
				: SpecularPaneRules.reflect(incoming, pane.normal()).normalize().scale(speed);
		send(shot, out);
		shot.setOwner(player);
		RETURNED.values().removeIf(old -> old.until() < now(player));
		RETURNED.put(shot.getId(), new Returned(player.getUUID(), player.level().dimension(), fresh,
				now(player) + SpecularPaneRules.RETURN_MEMORY_TICKS));
		show(player, contact, incoming, out, fresh, shooter != null);
		return true;
	}

	/** The shot flies on along {@code velocity}, turned to face it, and its clients are told. */
	private static void send(Projectile shot, Vec3 velocity) {
		shot.setDeltaMovement(velocity);
		double flat = velocity.horizontalDistance();
		shot.setYRot((float) (Mth.atan2(velocity.x, velocity.z) * Mth.RAD_TO_DEG));
		shot.setXRot((float) (Mth.atan2(velocity.y, flat) * Mth.RAD_TO_DEG));
		shot.yRotO = shot.getYRot();
		shot.xRotO = shot.getXRot();
		shot.hasImpulse = true;
		shot.hurtMarked = true;
	}

	/** The shooter a return is aimed back at: alive, here, and Illuminated (the light knows its source); else null. */
	@Nullable
	private static LivingEntity litShooter(ServerPlayer player, Projectile shot) {
		Entity owner = shot.getOwner();
		if (!(owner instanceof LivingEntity shooter) || owner == player || !shooter.isAlive() || shooter.level() != player.level()) return null;
		return SchoolStates.has(shooter, SchoolState.ILLUMINATED) ? shooter : null;
	}

	/** Whether the pane may return {@code shot}: someone else's hostile shot, not tagged unreflectable, not already returned. */
	private static boolean reflectable(ServerPlayer player, Projectile shot) {
		if (shot.isRemoved() || shot.getType().is(UNREFLECTABLE)) return false;
		Returned returned = RETURNED.get(shot.getId());
		if (returned != null && returned.caster().equals(player.getUUID())) return false;
		return ManipulationCombatHelper.hostileProjectile(player, shot);
	}

	/**
	 * The backstop ({@code SpecularPaneEvents}): a shot about to strike a caster with a raised pane. One the caster
	 * returned is never let strike them; a reflectable one that came from inside the front arc and moves against the
	 * pane's face is returned here, if it can be paid. Returns whether the impact must be cancelled.
	 */
	static boolean backstop(ServerPlayer player, Projectile shot) {
		Returned returned = RETURNED.get(shot.getId());
		if (returned != null && returned.caster().equals(player.getUUID())) return true;
		Raised raised = PANES.get(player.getUUID());
		if (raised == null || !player.isUsingItem() || !reflectable(player, shot)) return false;
		Vec3 motion = shot.getDeltaMovement();
		if (motion.dot(raised.normal) >= 0.0D || !SpecularPaneRules.inFrontArc(raised.normal, motion.scale(-1.0D))) return false;
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(player.getEyePosition(), raised.normal);
		return returnShot(player, raised, pane, shot, shot.position());
	}

	// ── The damage stages ──

	/**
	 * The pane's entry in the reduce band: while it is raised, a direct melee blow from within the front arc is met as
	 * the plain block meets it ({@link GuardService#meet}, its share and its price per point, paid by the plain block's
	 * source), and the striker is glared. A blow that cannot be paid lands whole and drops the pane. Shots are not the
	 * pane's to meet: it returns them before they land, or lets them pass.
	 */
	public static void struck(LivingDamageEvent.Pre event) {
		if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0.0F) return;
		if (!PANES.containsKey(player.getUUID()) || !player.isUsingItem()) return;
		DamageSource source = event.getSource();
		if (!(source.getDirectEntity() instanceof LivingEntity striker) || striker != source.getEntity() || striker == player) return;
		GuardService.Met met = GuardService.meet(event, player, GuardTerms.plain().arc(SpecularPaneRules.ARC_DEGREES));
		if (met.result() == GuardService.Met.Result.UNPAID) {
			// The blow landed whole and the hold was dropped: the pane goes with it.
			lower(player);
			return;
		}
		if (met.met()) glare(player, striker);
	}

	/** The glare: the striker is blinded, pushed back without harm, lit, and taken as the focus; once a lockout each. */
	private static void glare(ServerPlayer player, LivingEntity striker) {
		long now = now(player);
		Map<Integer, Long> last = GLARED.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
		// A lockout that has run out reads as none, so it leaves the map rather than gather in it.
		last.values().removeIf(at -> SpecularPaneRules.glareReady(at, now));
		if (!SpecularPaneRules.glareReady(last.getOrDefault(striker.getId(), -1L), now)) return;
		last.put(striker.getId(), now);
		if (!ManipulationCombatHelper.canHarm(player, striker)) return;
		striker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, SpecularPaneRules.GLARE_BLIND_TICKS, 0, false, true, true), player);
		striker.knockback(SpecularPaneRules.GLARE_KNOCKBACK, player.getX() - striker.getX(), player.getZ() - striker.getZ());
		if (striker instanceof ServerPlayer struck) struck.hurtMarked = true;
		SchoolStates.apply(player, striker, SchoolState.ILLUMINATED, SpecularPaneRules.GLARE_ILLUMINATED);
		LuxFocus.take(player, striker);
		Raised raised = PANES.get(player.getUUID());
		Vec3 toward = striker.getEyePosition().subtract(player.getEyePosition());
		Vec3 contact = player.getEyePosition().add(toward.lengthSqr() < 1.0E-6D ? player.getLookAngle() : toward.normalize().scale(SpecularPaneRules.REACH));
		if (raised != null) ManipulationVisuals.attached(player, ManipulationVisuals.Form.SPECULAR_PANE, contact, 1.0D,
				SpecularPaneRules.CUE_TICKS, SpecularPaneRules.CUE_STRUCK);
	}

	/**
	 * A reader of what lands: a shot the pane returned that lands for more than nothing lights what it strikes (twice as
	 * long from a fresh pane) and warms the caster's focus there, by the focus's switching rule. Its damage is its own.
	 */
	public static void returned(LivingDamageEvent.Pre event) {
		if (event.getNewDamage() <= 0.0F || !(event.getSource().getDirectEntity() instanceof Projectile shot)) return;
		Returned returned = RETURNED.get(shot.getId());
		LivingEntity body = event.getEntity();
		if (returned == null || !(body.level() instanceof ServerLevel level) || !level.dimension().equals(returned.level())
				|| level.getGameTime() > returned.until()) return;
		if (!(shot.getOwner() instanceof ServerPlayer caster) || !caster.getUUID().equals(returned.caster()) || body == caster
				|| !ManipulationCombatHelper.canHarm(caster, body)) return;
		SchoolStates.apply(caster, body, SchoolState.ILLUMINATED, SpecularPaneRules.returnedIlluminated(returned.fresh()));
		LuxFocus.feed(caster, body, LuxFocusRules.Feed.RETURN);
	}

	// ── Cues ──

	/** The raised pane's cue on the caster: {@code to} is where it faces, its count raised or fresh. */
	private static void cue(ServerPlayer player, Raised raised, int count) {
		SpecularPaneRules.Pane pane = SpecularPaneRules.Pane.of(player.getEyePosition(), raised.normal);
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.SPECULAR_PANE, pane.centre().add(pane.normal()), 1.0D,
				SpecularPaneRules.CUE_TICKS, count);
	}

	/** A return's two legs, the incoming one up to the contact and the outgoing one away from it. */
	private static void show(ServerPlayer player, Vec3 contact, Vec3 incoming, Vec3 out, boolean fresh, boolean aimed) {
		ServerLevel level = player.serverLevel();
		Vec3 in = incoming.lengthSqr() < 1.0E-8D ? player.getLookAngle().scale(-1.0D) : incoming.normalize();
		Vec3 away = out.lengthSqr() < 1.0E-8D ? player.getLookAngle() : out.normalize();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.PANE_RETURN, contact.subtract(in.scale(SpecularPaneRules.RETURN_IN_LENGTH)),
				contact, 0.5D, SpecularPaneRules.RETURN_CUE_TICKS, SpecularPaneRules.returnCue(false, fresh, aimed));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.PANE_RETURN, contact,
				contact.add(away.scale(SpecularPaneRules.RETURN_OUT_LENGTH)), 0.5D, SpecularPaneRules.RETURN_CUE_TICKS,
				SpecularPaneRules.returnCue(true, fresh, aimed));
	}

	// ── Helpers ──

	private static boolean fresh(ServerPlayer player, Raised raised) {
		return SpecularPaneRules.fresh(now(player) - raised.raisedAt, raised.fromLastLower);
	}

	@Nullable
	private static BloodManipulation owner() {
		return ManipulationInit.getByName(OWNER);
	}

	private static long now(ServerPlayer player) {
		return player.level().getGameTime();
	}

	// ── Queries ──

	/** Whether the pane is raised for {@code player} now. */
	public static boolean raised(Player player) {
		return player != null && PANES.containsKey(player.getUUID());
	}

	/** Whether {@code shot} is one {@code player}'s pane returned. For tests. */
	public static boolean returnedBy(Player player, Projectile shot) {
		Returned returned = shot == null ? null : RETURNED.get(shot.getId());
		return returned != null && player != null && returned.caster().equals(player.getUUID());
	}

	// ── Session state ──

	public static void clearSessionState() {
		PANES.clear();
		LAST_LOWER.clear();
		DRY_AT.clear();
		GLARED.clear();
		RETURNED.clear();
	}

	public static void logout(Player player) {
		UUID id = player.getUUID();
		PANES.remove(id);
		LAST_LOWER.remove(id);
		DRY_AT.remove(id);
		GLARED.remove(id);
		RETURNED.values().removeIf(returned -> returned.caster().equals(id));
	}
}
