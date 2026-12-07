package com.vincenthuto.hemomancy.common.manipulation.ferric;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * What woken Ferric blood leaves running after its call (ground blood, stage 3): snaps drawing marked bodies together,
 * and plates folding shut on them. Session state on the server, no entity and no construct, ticked from the server tick:
 * <ul>
 * <li>a snap pulls ({@link WokenForce#pull}) each of its bodies at the other, or a lone body at its point in the pool,
 * harder as they close ({@link FerricWakingRules#snapSpeed}); bodies that meet within
 * {@link FerricWakingRules#CLASH_TICKS} each take {@link FerricWakingRules#CLASH_DAMAGE} as woken blood, once, and the
 * snap ends; one that runs out of time lets go with no clash. What cannot be drawn ({@code WokenForce.movable}) is met
 * where it stands: a lone one at once, a pair of them at once, one of a pair by the other drawn to it;</li>
 * <li>plates fold on their body for {@link FerricWakingRules#FOLD_TICKS} and crush it: {@link FerricWakingRules#crush}
 * as woken blood, and its Lodestone (and the needles in it) spent.</li>
 * </ul>
 * Each spiller keeps at most {@link FerricWakingRules#MOST_SNAPS} snaps and {@link FerricWakingRules#MOST_FOLDS} folds;
 * past that the oldest is let go. Everything ends with its spiller or its body: dead, gone or elsewhere. Cleared through
 * {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class FerricWakingSession {
	private FerricWakingSession() {
	}

	/** Bodies drawn together: whose, the one or two bodies, the point a lone body is drawn to, and how long it has run. */
	private static final class Snap {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity a;
		@Nullable
		final LivingEntity b;
		final Vec3 landing;
		int ticks;

		Snap(ServerPlayer owner, ServerLevel level, LivingEntity a, @Nullable LivingEntity b, Vec3 landing) {
			this.owner = owner;
			this.level = level;
			this.a = a;
			this.b = b;
			this.landing = landing;
		}
	}

	/** Plates folding on a body: whose, how much blood they carry and when they crush. */
	private static final class Fold {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final float ml;
		final long crushAt;

		Fold(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, long crushAt) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.ml = ml;
			this.crushAt = crushAt;
		}
	}

	private static final List<Snap> SNAPS = new ArrayList<>();
	private static final List<Fold> FOLDS = new ArrayList<>();

	// ── Starting ──

	/** {@code a} and {@code b} are snapped at each other. */
	public static void snap(ServerPlayer owner, ServerLevel level, LivingEntity a, LivingEntity b) {
		start(new Snap(owner, level, a, b, a.position().add(b.position()).scale(0.5D)));
		cue(a, b.position(), FerricWakingRules.TOWARD_BODY);
		cue(b, a.position(), FerricWakingRules.TOWARD_BODY);
	}

	/** {@code body}, alone, is snapped into its pool, to {@code landing}. */
	public static void snapToPool(ServerPlayer owner, ServerLevel level, LivingEntity body, Vec3 landing) {
		start(new Snap(owner, level, body, null, landing));
		cue(body, landing, FerricWakingRules.TOWARD_POOL);
	}

	private static void start(Snap snap) {
		SNAPS.removeIf(held -> held.a == snap.a || held.b == snap.a || snap.b != null && (held.a == snap.b || held.b == snap.b));
		if (count(SNAPS, snap.owner, held -> held.owner) >= FerricWakingRules.MOST_SNAPS) dropOldest(SNAPS, snap.owner, held -> held.owner);
		SNAPS.add(snap);
	}

	private static void cue(LivingEntity body, Vec3 toward, int kind) {
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.FILING_SNAP, toward, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.FILING_SNAP, toward, body.getBbWidth() * 0.5D,
				FerricWakingRules.SNAP_LOOK_TICKS, kind);
	}

	/** Plates close on {@code body}, carrying a pool of {@code ml}: they crush it {@link FerricWakingRules#FOLD_TICKS} from now. */
	public static void close(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, int seed) {
		FOLDS.removeIf(fold -> fold.body == body);
		if (count(FOLDS, owner, fold -> fold.owner) >= FerricWakingRules.MOST_FOLDS) {
			for (Iterator<Fold> folds = FOLDS.iterator(); folds.hasNext(); ) {
				Fold oldest = folds.next();
				if (!oldest.owner.getUUID().equals(owner.getUUID())) continue;
				folds.remove();
				retire(oldest.body);
				break;
			}
		}
		FOLDS.add(new Fold(owner, level, body, ml, level.getGameTime() + FerricWakingRules.FOLD_TICKS));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.CLOSING_PLATES, body.position(), 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.CLOSING_PLATES, body.position(), body.getBbWidth() * 0.5D,
				FerricWakingRules.FOLD_TICKS, 1 + Math.floorMod(seed, 1000));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (SNAPS.isEmpty() && FOLDS.isEmpty()) return;
		for (Iterator<Snap> snaps = SNAPS.iterator(); snaps.hasNext(); ) {
			Snap snap = snaps.next();
			if (!draw(snap)) {
				snaps.remove();
				ManipulationVisuals.attached(snap.a, ManipulationVisuals.Form.FILING_SNAP, snap.landing, 0.0D, 0, 0);
				if (snap.b != null) ManipulationVisuals.attached(snap.b, ManipulationVisuals.Form.FILING_SNAP, snap.landing, 0.0D, 0, 0);
			}
		}
		for (Iterator<Fold> folds = FOLDS.iterator(); folds.hasNext(); ) {
			Fold fold = folds.next();
			if (ends(fold.owner, fold.level, fold.body)) {
				folds.remove();
				retire(fold.body);
			} else if (fold.level.getGameTime() >= fold.crushAt) {
				folds.remove();
				crush(fold);
			}
		}
	}

	/** One tick of a snap; false once its bodies met, its time ran out, or a body or the spiller is gone. */
	private static boolean draw(Snap snap) {
		if (ends(snap.owner, snap.level, snap.a) || snap.b != null && ends(snap.owner, snap.level, snap.b)) return false;
		snap.ticks++;
		if (!FerricWakingRules.inTime(snap.ticks)) return false;
		if (snap.b == null) {
			Vec3 at = snap.a.position();
			// A body the filings cannot draw (a boss, a player, one too heavy) takes the pool's iron where it stands.
			if (!WokenForce.movable(snap.a) || Math.hypot(at.x - snap.landing.x, at.z - snap.landing.z) <= FerricWakingRules.LANDED) {
				clash(snap, snap.a.getBoundingBox().getCenter());
				return false;
			}
			WokenForce.pull(snap.a, snap.landing, FerricWakingRules.loneStep(at.distanceTo(snap.landing)));
			return true;
		}
		// Two the filings cannot draw meet where they stand; otherwise they meet when their boxes do.
		if (!WokenForce.movable(snap.a) && !WokenForce.movable(snap.b)
				|| snap.a.getBoundingBox().inflate(FerricWakingRules.MEET_REACH).intersects(snap.b.getBoundingBox())) {
			clash(snap, snap.a.getBoundingBox().getCenter().add(snap.b.getBoundingBox().getCenter()).scale(0.5D));
			return false;
		}
		double distance = snap.a.position().distanceTo(snap.b.position());
		double speed = FerricWakingRules.pairStep(distance);
		WokenForce.pull(snap.a, flat(snap.b.position(), snap.a), speed);
		WokenForce.pull(snap.b, flat(snap.a.position(), snap.b), speed);
		return true;
	}

	/** Bodies that met: each takes the clash once, and iron rings where they met. */
	private static void clash(Snap snap, Vec3 at) {
		for (LivingEntity body : snap.b == null ? List.of(snap.a) : List.of(snap.a, snap.b)) {
			body.invulnerableTime = 0;
			body.hurt(SympathyService.damage(snap.owner), FerricWakingRules.CLASH_DAMAGE);
		}
		// The look's floor lies half the first body's height under where they met.
		ManipulationVisuals.burst(snap.level, ManipulationVisuals.Form.FILING_CLASH, at, at.add(0.0D, snap.a.getBbHeight() * 0.5D, 0.0D),
				snap.b == null ? 0.6D : 1.0D, FerricWakingRules.CLASH_LOOK_TICKS, snap.b == null ? 1 : 2);
		snap.level.playSound(null, at.x, at.y, at.z, SoundInit.GROUND_WOKEN_FERRIC_STRIKE.get(), SoundSource.PLAYERS, 1.0F,
				0.9F + snap.level.random.nextFloat() * 0.2F);
	}

	/** The plates crush their body: the major's damage, and its Lodestone and needles spent. */
	private static void crush(Fold fold) {
		LivingEntity body = fold.body;
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(fold.owner), FerricWakingRules.crush(fold.ml));
		if (body.isAlive()) {
			LodgedNeedles.spend(body, LodgedNeedles.count(body), false);
			SchoolStates.clear(body, SchoolState.LODESTONE);
			retire(body);
		}
		Vec3 middle = body.getBoundingBox().getCenter();
		ManipulationVisuals.burst(fold.level, ManipulationVisuals.Form.PLATE_CRUSH, middle, middle.add(0.0D, body.getBbHeight() * 0.5D, 0.0D),
				Math.max(0.3D, body.getBbWidth() * 0.5D), FerricWakingRules.CRUSH_LOOK_TICKS, 1);
		fold.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_FERRIC_MAJOR.get(), SoundSource.PLAYERS, 1.1F,
				0.85F + fold.level.random.nextFloat() * 0.2F);
	}

	private static void retire(LivingEntity body) {
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.CLOSING_PLATES, body.position(), 0.0D, 0, 0);
	}

	/** {@code toward} at {@code body}'s own height, so a snap draws across the ground and lifts nothing. */
	private static Vec3 flat(Vec3 toward, LivingEntity body) {
		return new Vec3(toward.x, body.getY(), toward.z);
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

	private static <T> void dropOldest(List<T> held, Player owner, Function<T, ServerPlayer> whose) {
		for (Iterator<T> each = held.iterator(); each.hasNext(); ) {
			if (!whose.apply(each.next()).getUUID().equals(owner.getUUID())) continue;
			each.remove();
			return;
		}
	}

	// ── Reading and clearing ──

	/** Whether {@code body} is being snapped. */
	public static boolean snapping(LivingEntity body) {
		for (Snap snap : SNAPS) if (snap.a == body || snap.b == body) return true;
		return false;
	}

	/** Whether plates are folding on {@code body}. */
	public static boolean folding(LivingEntity body) {
		for (Fold fold : FOLDS) if (fold.body == body) return true;
		return false;
	}

	/** How many bodies {@code owner}'s plates are folding on. */
	public static int folds(Player owner) {
		return count(FOLDS, owner, fold -> fold.owner);
	}

	/** Test hook: whether any of {@code owner}'s snaps or folds is still held. */
	public static boolean remembers(UUID owner) {
		return SNAPS.stream().anyMatch(snap -> snap.owner.getUUID().equals(owner))
				|| FOLDS.stream().anyMatch(fold -> fold.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		SNAPS.clear();
		FOLDS.clear();
	}

	/** A spiller who leaves takes their snaps and their plates with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		SNAPS.removeIf(snap -> snap.owner.getUUID().equals(id));
		FOLDS.removeIf(fold -> fold.owner.getUUID().equals(id));
	}
}
