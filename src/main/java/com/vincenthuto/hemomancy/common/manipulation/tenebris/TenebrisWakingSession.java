package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * What woken Tenebris blood leaves running after its call (ground blood, stage 3): low dark fields over spent pools, and
 * shadows clinging to their bodies' eyes. Session state on the server, no entity, ticked from the server tick:
 * <ul>
 * <li>a field stands for {@link TenebrisWakingRules#FIELD_TICKS} over its pool. It takes the enemies in reach as it
 * rises, and every {@link TenebrisWakingRules#FIELD_SCAN_GAP} those come into reach since, up to
 * {@link TenebrisWakingRules#FIELD_MOST} in all; each it takes loses the spiller as its target and is held blind to them
 * until the field sinks, wherever it goes;</li>
 * <li>a shadow clings to its body for {@link TenebrisWakingRules#SHADOW_TICKS}, wounding it every
 * {@link TenebrisWakingRules#PULSE_GAP} for {@link TenebrisWakingRules#pulse}, Obscuring it again on each pulse, and
 * holding it blind to the spiller its whole life.</li>
 * </ul>
 * Blind is toward the spiller only: a held body may fight anyone else, and each spiller's held bodies are their own. It
 * is enforced in one place, {@link #retarget}, which refuses the spiller as a new target while a body is held; the tick
 * also drops the spiller from a held body that somehow has them. A boss is never held: a shadow on one only wounds it.
 * Perception is left alone ({@code SchoolAwareness}): sight within four blocks is never broken, so the target is taken
 * instead.
 *
 * <p>Each spiller keeps at most {@link TenebrisWakingRules#MOST_FIELDS} fields and {@link TenebrisWakingRules#MOST_SHADOWS}
 * shadows; past that the oldest is let go. A field ends with its spiller (dead, gone or elsewhere) and lets go of a body
 * that dies or leaves its level; a shadow ends with its spiller or its body. Cleared through
 * {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class TenebrisWakingSession {
	private TenebrisWakingSession() {
	}

	/** A field standing: whose, where, which pool facing it rose from, when it sinks and whom it holds. */
	private static final class Field {
		final ServerPlayer owner;
		final ServerLevel level;
		final Vec3 anchor;
		final Vec3 mouth;
		final int facing;
		final long born;
		final long sinksAt;
		final List<LivingEntity> held = new ArrayList<>();

		Field(ServerPlayer owner, ServerLevel level, Vec3 anchor, Vec3 mouth, int facing, long born) {
			this.owner = owner;
			this.level = level;
			this.anchor = anchor;
			this.mouth = mouth;
			this.facing = facing;
			this.born = born;
			this.sinksAt = born + TenebrisWakingRules.FIELD_TICKS;
		}
	}

	/** A shadow clinging to a body: whose, how much blood it carries, when it took hold and how often it has pulsed. */
	private static final class Shadow {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final float ml;
		final long born;
		/** Whether it holds its body blind: never a boss. */
		final boolean blinds;
		int pulses;

		Shadow(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, long born) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.ml = ml;
			this.born = born;
			this.blinds = !HemoEntityPredicates.isBoss(body);
		}
	}

	private static final List<Field> FIELDS = new ArrayList<>();
	private static final List<Shadow> SHADOWS = new ArrayList<>();

	// ── Starting ──

	/**
	 * A field rises over a pool anchored at {@code anchor}, facing {@code facing} (its 3D data value), and takes
	 * {@code enemies} (each already found within reach on a clear line from the pool's {@code mouth}).
	 */
	public static void raise(ServerPlayer owner, ServerLevel level, Vec3 anchor, Vec3 mouth, int facing, List<LivingEntity> enemies) {
		if (count(FIELDS, owner, field -> field.owner) >= TenebrisWakingRules.MOST_FIELDS) {
			dropOldest(FIELDS, owner, field -> field.owner).ifPresent(TenebrisWakingSession::sink);
		}
		Field field = new Field(owner, level, anchor, mouth, facing, level.getGameTime());
		FIELDS.add(field);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.SHADE_FIELD, anchor, out(field), TenebrisWakingRules.FIELD_REACH,
				TenebrisWakingRules.FIELD_TICKS, TenebrisWakingRules.facingCue(facing));
		for (LivingEntity body : enemies) take(field, body);
	}

	/** A shadow tears out of the pool's {@code mouth} to cling to {@code body}, carrying a pool of {@code ml}. */
	public static void cling(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, Vec3 mouth, int seed) {
		UUID id = owner.getUUID();
		SHADOWS.removeIf(shadow -> shadow.body == body && shadow.owner.getUUID().equals(id));
		if (count(SHADOWS, owner, shadow -> shadow.owner) >= TenebrisWakingRules.MOST_SHADOWS) {
			dropOldest(SHADOWS, owner, shadow -> shadow.owner).ifPresent(oldest -> retire(oldest.body, ManipulationVisuals.Form.EYE_SHADOW));
		}
		Shadow shadow = new Shadow(owner, level, body, ml, level.getGameTime());
		SHADOWS.add(shadow);
		if (shadow.blinds) blind(owner, body, TenebrisWakingRules.SHADOW_OBSCURED);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.EYE_SHADOW, mouth, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.EYE_SHADOW, mouth, body.getBbWidth() * 0.5D,
				TenebrisWakingRules.SHADOW_TICKS, 1 + Math.floorMod(seed, 1000));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (FIELDS.isEmpty() && SHADOWS.isEmpty()) return;
		for (Iterator<Field> fields = FIELDS.iterator(); fields.hasNext(); ) {
			Field field = fields.next();
			if (gone(field.owner, field.level) || field.level.getGameTime() >= field.sinksAt) {
				fields.remove();
				sink(field);
				continue;
			}
			field.held.removeIf(body -> body.isRemoved() || !body.isAlive() || body.level() != field.level);
			for (LivingEntity body : field.held) forget(field.owner, body);
			if (TenebrisWakingRules.scansNow(field.level.getGameTime() - field.born)) scan(field);
		}
		// A pulse may kill its body, and nothing here reads the list from a death; it is still walked over a copy.
		for (Shadow shadow : List.copyOf(SHADOWS)) {
			if (ends(shadow)) {
				SHADOWS.remove(shadow);
				continue;
			}
			if (shadow.blinds) forget(shadow.owner, shadow.body);
			long age = shadow.level.getGameTime() - shadow.born;
			if (TenebrisWakingRules.pulsesNow(age, shadow.pulses)) pulse(shadow);
			if (ends(shadow)) {
				SHADOWS.remove(shadow);
			} else if (shadow.pulses >= TenebrisWakingRules.PULSES) {
				SHADOWS.remove(shadow);
				retire(shadow.body, ManipulationVisuals.Form.EYE_SHADOW);
			}
		}
	}

	/** The field looks again for enemies come into its reach, up to its most. */
	private static void scan(Field field) {
		int room = TenebrisWakingRules.FIELD_MOST - field.held.size();
		if (room <= 0) return;
		// Every enemy in its small reach, so a boss or a body behind a wall cannot crowd out one it may take.
		for (LivingEntity body : SympathyService.enemies(field.owner, field.anchor, TenebrisWakingRules.FIELD_REACH, Integer.MAX_VALUE)) {
			if (room <= 0) break;
			if (field.held.contains(body) || !SympathyService.clearLine(field.level, field.owner, field.mouth, body)) continue;
			if (take(field, body)) room--;
		}
	}

	/** The field takes {@code body}: it loses the spiller and is held blind to them. Never a boss; false when not taken. */
	private static boolean take(Field field, LivingEntity body) {
		if (!body.isAlive() || HemoEntityPredicates.isBoss(body) || field.held.contains(body)) return false;
		field.held.add(body);
		forget(field.owner, body);
		int left = (int) Math.max(1L, field.sinksAt - field.level.getGameTime());
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.SHADE_BLIND, field.anchor, body.getBbWidth() * 0.5D, left,
				1 + Math.floorMod(body.getId(), 1000));
		return true;
	}

	/** A shadow's pulse: a wound as woken blood and, on a body it holds blind, Obscured laid again. */
	private static void pulse(Shadow shadow) {
		shadow.pulses++;
		LivingEntity body = shadow.body;
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(shadow.owner), TenebrisWakingRules.pulse(shadow.ml));
		if (body.isAlive() && shadow.blinds) blind(shadow.owner, body, TenebrisWakingRules.SHADOW_OBSCURED);
		Vec3 eyes = body.getEyePosition();
		shadow.level.playSound(null, eyes.x, eyes.y, eyes.z, SoundInit.GROUND_WOKEN_TENEBRIS_MAJOR.get(), SoundSource.PLAYERS, 0.6F,
				0.85F + shadow.level.random.nextFloat() * 0.2F);
	}

	/** {@code body} loses {@code owner} and is Obscured for {@code ticks}. */
	private static void blind(ServerPlayer owner, LivingEntity body, int ticks) {
		forget(owner, body);
		SchoolStates.apply(owner, body, SchoolState.OBSCURED, ticks);
	}

	/** {@code body}, a creature after {@code owner}, forgets them; one after anyone else keeps its quarry. */
	private static void forget(ServerPlayer owner, LivingEntity body) {
		if (body instanceof Mob mob && targets(mob, owner)) WokenForce.loseTarget(mob);
	}

	/** Whether {@code mob} has {@code owner} as its target, by its goals or by its brain. */
	private static boolean targets(Mob mob, Player owner) {
		if (mob.getTarget() == owner) return true;
		Brain<?> brain = mob.getBrain();
		return brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
				&& brain.getMemory(MemoryModuleType.ATTACK_TARGET).map(target -> target == owner).orElse(false);
	}

	// ── Taking a target ──

	/** A held body cannot take its spiller as a target: blind to them until its field sinks or its shadow lets go. */
	@SubscribeEvent
	public static void retarget(LivingChangeTargetEvent event) {
		if (FIELDS.isEmpty() && SHADOWS.isEmpty()) return;
		if (!(event.getNewAboutToBeSetTarget() instanceof Player target) || event.getEntity().level().isClientSide) return;
		if (holds(event.getEntity(), target.getUUID())) event.setCanceled(true);
	}

	/** Whether {@code body} is held blind to the spiller {@code owner} by a field or a shadow of theirs. */
	private static boolean holds(LivingEntity body, UUID owner) {
		for (Field field : FIELDS) {
			if (field.owner.getUUID().equals(owner) && field.held.contains(body)) return true;
		}
		for (Shadow shadow : SHADOWS) {
			if (shadow.blinds && shadow.body == body && shadow.owner.getUUID().equals(owner)) return true;
		}
		return false;
	}

	// ── Helpers ──

	/** A field sinks: its keyed look closes, and the looks on the bodies it held with it. */
	private static void sink(Field field) {
		ManipulationVisuals.burst(field.level, ManipulationVisuals.Form.SHADE_FIELD, field.anchor, out(field), 0.0D, 0, 1);
		for (LivingEntity body : field.held) retire(body, ManipulationVisuals.Form.SHADE_BLIND);
	}

	/** A block out from the field's pool along its facing: where its look points. */
	private static Vec3 out(Field field) {
		return field.anchor.add(Vec3.atLowerCornerOf(Direction.from3DDataValue(field.facing).getNormal()));
	}

	private static void retire(LivingEntity body, ManipulationVisuals.Form form) {
		if (body.isAlive() && !body.isRemoved()) ManipulationVisuals.attached(body, form, body.position(), 0.0D, 0, 0);
	}

	/** Whether a spiller is dead, gone or out of {@code level}. */
	private static boolean gone(ServerPlayer owner, ServerLevel level) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level;
	}

	/** Whether a shadow has to end: its spiller or its body is dead, gone or elsewhere. */
	private static boolean ends(Shadow shadow) {
		LivingEntity body = shadow.body;
		return gone(shadow.owner, shadow.level) || body.isRemoved() || !body.isAlive() || body.level() != shadow.level;
	}

	private static <T> int count(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		int count = 0;
		for (T each : held) if (whose.apply(each).getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	private static <T> Optional<T> dropOldest(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		for (Iterator<T> each = held.iterator(); each.hasNext(); ) {
			T next = each.next();
			if (!whose.apply(next).getUUID().equals(owner.getUUID())) continue;
			each.remove();
			return Optional.of(next);
		}
		return Optional.empty();
	}

	// ── Reading and clearing ──

	/** Whether {@code body} is held blind to {@code owner} by a field or a shadow of theirs. */
	public static boolean blinds(LivingEntity body, Player owner) {
		return holds(body, owner.getUUID());
	}

	/** Whether a shadow of anyone's clings to {@code body}. */
	public static boolean shadowed(LivingEntity body) {
		for (Shadow shadow : SHADOWS) if (shadow.body == body) return true;
		return false;
	}

	/** How many of {@code owner}'s fields stand. */
	public static int fields(Player owner) {
		return count(FIELDS, owner, field -> field.owner);
	}

	/** How many of {@code owner}'s shadows cling. */
	public static int shadows(Player owner) {
		return count(SHADOWS, owner, shadow -> shadow.owner);
	}

	/** Test hook: whether any of {@code owner}'s fields or shadows is still held. */
	public static boolean remembers(UUID owner) {
		return FIELDS.stream().anyMatch(field -> field.owner.getUUID().equals(owner))
				|| SHADOWS.stream().anyMatch(shadow -> shadow.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		FIELDS.clear();
		SHADOWS.clear();
	}

	/** A spiller who leaves takes their fields and their shadows with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		FIELDS.removeIf(field -> field.owner.getUUID().equals(id));
		SHADOWS.removeIf(shadow -> shadow.owner.getUUID().equals(id));
	}
}
