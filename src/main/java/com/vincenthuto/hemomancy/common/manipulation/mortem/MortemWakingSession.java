package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodSpills;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * What woken Mortem blood leaves running after its call (ground blood, stage 3): mold on a body waiting for its next
 * wound, and fruiting bodies riding their hosts. Session state on the server, no entity, ticked from the server tick:
 * <ul>
 * <li>a molded body keeps its mold for {@link MortemWakingRules#MOLD_TICKS}; the first blow that lands on it from anyone
 * ({@link #reopen}, a reader in {@code DamageStages}, registered in {@code ManipulationInit}) marks the wound, and the
 * tick after it reopens: {@link MortemWakingRules#REOPEN_DAMAGE} as woken blood and Necrosis, once, and the mold is
 * gone;</li>
 * <li>a fruiting body rides its host for {@link MortemWakingRules#FRUIT_TICKS}, wounding it every
 * {@link MortemWakingRules#PULSE_GAP} for {@link MortemWakingRules#pulse}. If the host dies while it rides
 * ({@link #died}), its spores seed up to {@link MortemWakingRules#seeds} enemies within
 * {@link MortemWakingRules#SEED_REACH}: Necrosis and {@link MortemWakingRules#SEED_DAMAGE}, once. A seeded body is
 * remembered for {@link MortemWakingRules#SEEDED_MEMORY_TICKS}, and never seeds in turn.</li>
 * </ul>
 * Each spiller keeps at most {@link MortemWakingRules#MOST_MOLDS} molds and {@link MortemWakingRules#MOST_FRUITS}
 * fruiting bodies; past that the oldest is let go. Everything ends with its spiller or its body: dead, gone or elsewhere.
 * Cleared through {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class MortemWakingSession {
	private MortemWakingSession() {
	}

	/** Mold on a body: whose, until when, and when its wound reopens (-1 while no blow has landed). */
	private static final class Mold {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final long until;
		long reopenAt = -1L;

		Mold(ServerPlayer owner, ServerLevel level, LivingEntity body, long until) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.until = until;
		}
	}

	/** A fruiting body riding its host: whose, how much blood it carries, when it took hold and how often it has pulsed. */
	private static final class Fruit {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final float ml;
		final long born;
		int pulses;
		boolean fell;

		Fruit(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, long born) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.ml = ml;
			this.born = born;
		}
	}

	/** A body a fruiting body seeded: by whom, and when. */
	private record Seeded(UUID owner, long at) {
	}

	/** Past this many entries the seeded memory drops the ones too old to matter. */
	private static final int PRUNE_AT = 64;

	private static final List<Mold> MOLDS = new ArrayList<>();
	private static final List<Fruit> FRUITS = new ArrayList<>();
	private static final Map<UUID, Seeded> SEEDED = new HashMap<>();

	// ── Starting ──

	/** Mold takes {@code body} for {@link MortemWakingRules#MOLD_TICKS}, grown out of the pool's {@code mouth}. */
	public static void mold(ServerPlayer owner, ServerLevel level, LivingEntity body, Vec3 mouth, int seed) {
		MOLDS.removeIf(mold -> mold.body == body);
		if (count(MOLDS, owner, mold -> mold.owner) >= MortemWakingRules.MOST_MOLDS) {
			dropOldest(MOLDS, owner, mold -> mold.owner).ifPresent(oldest -> retire(oldest.body, ManipulationVisuals.Form.MOLD_MANTLE));
		}
		MOLDS.add(new Mold(owner, level, body, level.getGameTime() + MortemWakingRules.MOLD_TICKS));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.MOLD_MANTLE, mouth, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.MOLD_MANTLE, mouth, body.getBbWidth() * 0.5D,
				MortemWakingRules.MOLD_TICKS, 1 + Math.floorMod(seed, 1000));
	}

	/** A fruiting body leaves the pool's {@code mouth} to ride {@code body}, carrying a pool of {@code ml}. */
	public static void ride(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, Vec3 mouth, int seed) {
		FRUITS.removeIf(fruit -> fruit.body == body);
		if (count(FRUITS, owner, fruit -> fruit.owner) >= MortemWakingRules.MOST_FRUITS) {
			dropOldest(FRUITS, owner, fruit -> fruit.owner).ifPresent(oldest -> retire(oldest.body, ManipulationVisuals.Form.FRUITING_BODY));
		}
		FRUITS.add(new Fruit(owner, level, body, ml, level.getGameTime()));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.FRUITING_BODY, mouth, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.FRUITING_BODY, mouth, body.getBbWidth() * 0.5D,
				MortemWakingRules.FRUIT_TICKS, 1 + Math.floorMod(seed, 1000));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (MOLDS.isEmpty() && FRUITS.isEmpty()) return;
		for (Iterator<Mold> molds = MOLDS.iterator(); molds.hasNext(); ) {
			Mold mold = molds.next();
			long now = mold.level.getGameTime();
			if (ends(mold.owner, mold.level, mold.body)) {
				molds.remove();
			} else if (MortemWakingRules.reopens(mold.reopenAt, now)) {
				molds.remove();
				reopenWound(mold);
			} else if (mold.reopenAt < 0L && now >= mold.until) {
				molds.remove();
				retire(mold.body, ManipulationVisuals.Form.MOLD_MANTLE);
			}
		}
		// A pulse may kill its host, and the host's death reads this list ({@link #died}); it is only marked there, so the
		// list is walked over a copy and changed here alone.
		for (Fruit fruit : List.copyOf(FRUITS)) {
			if (fruit.fell || ends(fruit.owner, fruit.level, fruit.body)) {
				FRUITS.remove(fruit);
				continue;
			}
			long age = fruit.level.getGameTime() - fruit.born;
			if (MortemWakingRules.pulsesNow(age, fruit.pulses)) {
				fruit.pulses++;
				fruit.body.invulnerableTime = 0;
				fruit.body.hurt(SympathyService.damage(fruit.owner), MortemWakingRules.pulse(fruit.ml));
			}
			if (fruit.fell || ends(fruit.owner, fruit.level, fruit.body)) {
				FRUITS.remove(fruit);
			} else if (fruit.pulses >= MortemWakingRules.PULSES) {
				FRUITS.remove(fruit);
				retire(fruit.body, ManipulationVisuals.Form.FRUITING_BODY);
			}
		}
	}

	/** The wound reopens: woken damage and Necrosis, once; the mold is spent. */
	private static void reopenWound(Mold mold) {
		LivingEntity body = mold.body;
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(mold.owner), MortemWakingRules.REOPEN_DAMAGE);
		if (body.isAlive()) SchoolStates.apply(mold.owner, body, SchoolState.NECROSIS, MortemWakingRules.REOPEN_NECROSIS_TICKS);
		retire(body, ManipulationVisuals.Form.MOLD_MANTLE);
		Vec3 middle = body.getBoundingBox().getCenter();
		ManipulationVisuals.burst(mold.level, ManipulationVisuals.Form.MOLD_REOPEN, middle, middle.add(0.0D, body.getBbHeight() * 0.5D, 0.0D),
				Math.max(0.3D, body.getBbWidth() * 0.5D), MortemWakingRules.REOPEN_LOOK_TICKS, 1);
		mold.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_MORTEM_STRIKE.get(), SoundSource.PLAYERS, 1.0F,
				0.85F + mold.level.random.nextFloat() * 0.2F);
	}

	// ── What lands and what dies ──

	/**
	 * A reader of what lands ({@code DamageStages.reader}): the first blow that lands on a molded body, from anyone, marks
	 * its wound to reopen {@link MortemWakingRules#REOPEN_DELAY} ticks later. Never changes the amount.
	 */
	public static void reopen(LivingDamageEvent.Pre event) {
		// Only a real blow opens it: never damage over time, and never woken blood's own (a pulse, a flame, a shadow).
		if (MOLDS.isEmpty() || event.getNewDamage() <= 0.0F || !BloodSpills.blow(event.getSource())
				|| BloodSpills.woken(event.getSource())) return;
		LivingEntity body = event.getEntity();
		if (body.level().isClientSide) return;
		for (Mold mold : MOLDS) {
			if (mold.body != body || mold.reopenAt >= 0L) continue;
			mold.reopenAt = mold.level.getGameTime() + MortemWakingRules.REOPEN_DELAY;
		}
	}

	/** A host that dies while a fruiting body rides it seeds the enemies round it, unless it was itself seeded. */
	@SubscribeEvent
	public static void died(LivingDeathEvent event) {
		if (FRUITS.isEmpty() || !(event.getEntity().level() instanceof ServerLevel)) return;
		LivingEntity host = event.getEntity();
		for (Fruit fruit : FRUITS) {
			if (fruit.body != host || fruit.fell) continue;
			fruit.fell = true;
			if (fruit.owner.isRemoved() || !fruit.owner.isAlive() || fruit.owner.level() != fruit.level) continue;
			fall(fruit);
		}
	}

	/** The fruiting body falls with its host and, once, carries its spores to the enemies near it. */
	private static void fall(Fruit fruit) {
		LivingEntity host = fruit.body;
		ServerLevel level = fruit.level;
		Vec3 middle = host.getBoundingBox().getCenter();
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FRUIT_SEED, middle, middle.add(0.0D, host.getBbHeight() * 0.5D, 0.0D),
				Math.max(0.3D, host.getBbWidth() * 0.5D), MortemWakingRules.FALL_LOOK_TICKS, MortemWakingRules.FALLING);
		level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_MORTEM_MAJOR.get(), SoundSource.PLAYERS, 1.0F,
				1.05F + level.random.nextFloat() * 0.15F);
		long now = level.getGameTime();
		if (seeded(host, now)) return;
		int left = MortemWakingRules.seeds(fruit.ml);
		for (LivingEntity near : SympathyService.enemies(fruit.owner, middle, MortemWakingRules.SEED_REACH, left + 1)) {
			if (left == 0) break;
			if (near == host || !near.isAlive() || !SympathyService.clearLine(level, fruit.owner, middle, near)) continue;
			left--;
			remember(near, fruit.owner, now);
			SchoolStates.apply(fruit.owner, near, SchoolState.NECROSIS, MortemWakingRules.SEED_NECROSIS_TICKS);
			near.invulnerableTime = 0;
			near.hurt(SympathyService.damage(fruit.owner), MortemWakingRules.SEED_DAMAGE);
			Vec3 to = near.getBoundingBox().getCenter();
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.FRUIT_SEED, middle, to, Math.max(0.3D, host.getBbWidth() * 0.5D),
					MortemWakingRules.SEED_LOOK_TICKS, MortemWakingRules.SEEDING);
		}
	}

	private static boolean seeded(LivingEntity body, long now) {
		Seeded seeded = SEEDED.get(body.getUUID());
		return seeded != null && now - seeded.at() <= MortemWakingRules.SEEDED_MEMORY_TICKS;
	}

	private static void remember(LivingEntity body, ServerPlayer owner, long now) {
		SEEDED.put(body.getUUID(), new Seeded(owner.getUUID(), now));
		if (SEEDED.size() > PRUNE_AT) SEEDED.values().removeIf(old -> now - old.at() > MortemWakingRules.SEEDED_MEMORY_TICKS);
	}

	// ── Helpers ──

	private static void retire(LivingEntity body, ManipulationVisuals.Form form) {
		if (body.isAlive() && !body.isRemoved()) ManipulationVisuals.attached(body, form, body.position(), 0.0D, 0, 0);
	}

	/** Whether a spiller's effect on {@code body} in {@code level} has to end: either of them is dead, gone or elsewhere. */
	private static boolean ends(ServerPlayer owner, ServerLevel level, LivingEntity body) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level
				|| body.isRemoved() || !body.isAlive() || body.level() != level;
	}

	private static <T> int count(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		int count = 0;
		for (T each : held) if (whose.apply(each).getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	private static <T> java.util.Optional<T> dropOldest(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		for (Iterator<T> each = held.iterator(); each.hasNext(); ) {
			T next = each.next();
			if (!whose.apply(next).getUUID().equals(owner.getUUID())) continue;
			each.remove();
			return java.util.Optional.of(next);
		}
		return java.util.Optional.empty();
	}

	// ── Reading and clearing ──

	/** Whether mold has {@code body}. */
	public static boolean molded(LivingEntity body) {
		for (Mold mold : MOLDS) if (mold.body == body) return true;
		return false;
	}

	/** Whether a fruiting body rides {@code body}. */
	public static boolean ridden(LivingEntity body) {
		for (Fruit fruit : FRUITS) if (fruit.body == body && !fruit.fell) return true;
		return false;
	}

	/** Whether {@code body} was seeded by a fruiting body and so will never seed. */
	public static boolean seeded(LivingEntity body) {
		return seeded(body, body.level().getGameTime());
	}

	/** How many bodies {@code owner}'s mold has. */
	public static int molds(Player owner) {
		return count(MOLDS, owner, mold -> mold.owner);
	}

	/** How many fruiting bodies of {@code owner}'s ride. */
	public static int fruits(Player owner) {
		return count(FRUITS, owner, fruit -> fruit.owner);
	}

	/** Test hook: whether any of {@code owner}'s molds, fruiting bodies or seeded bodies is still held. */
	public static boolean remembers(UUID owner) {
		return MOLDS.stream().anyMatch(mold -> mold.owner.getUUID().equals(owner))
				|| FRUITS.stream().anyMatch(fruit -> fruit.owner.getUUID().equals(owner))
				|| SEEDED.values().stream().anyMatch(seeded -> seeded.owner().equals(owner));
	}

	public static void clearSessionState() {
		MOLDS.clear();
		FRUITS.clear();
		SEEDED.clear();
	}

	/** A spiller who leaves takes their mold, their fruiting bodies and their seeded bodies with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		MOLDS.removeIf(mold -> mold.owner.getUUID().equals(id));
		FRUITS.removeIf(fruit -> fruit.owner.getUUID().equals(id));
		SEEDED.values().removeIf(seeded -> seeded.owner().equals(id));
	}
}
