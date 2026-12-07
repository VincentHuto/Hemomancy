package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What woken Animus blood leaves running after its call (ground blood, stage 3): bodies its tendons are reeling, and the
 * crawling hearts its major tore loose. Session state on the server, no entity, ticked from the server tick:
 * <ul>
 * <li>a reeled body is pulled ({@link WokenForce#pull}) each tick toward where it meets its partner (halfway, or at the
 * partner when the partner cannot be moved) or toward the pool, at {@link AnimusWakingRules#REEL_SPEED}, until it
 * {@link AnimusWakingRules#arrived}; a body woken blood may not move is let go at once;</li>
 * <li>a heart crawls at {@link AnimusWakingRules#HEART_SPEED} for at most {@link AnimusWakingRules#HEART_LIFE_TICKS}
 * toward its body and ruptures when it reaches it: {@link AnimusWakingRules#rupture} as woken blood, and the Pressure
 * spent.</li>
 * </ul>
 * Each spiller keeps at most {@link AnimusWakingRules#MOST_REELS} reels and {@link AnimusWakingRules#MOST_HEARTS} hearts;
 * past that the oldest is let go. Everything ends with its spiller or its body: dead, gone or elsewhere. Cleared through
 * {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class AnimusWakingSession {
	private AnimusWakingSession() {
	}

	/** A body being reeled: whose, toward whom (null for the pool), from which mouth, and how its reel goes. */
	private static final class Reel {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		@Nullable
		final LivingEntity partner;
		final Vec3 mouth;
		final double radius;
		final int facing;
		Vec3 meet;
		Vec3 last;
		int ticks;

		Reel(ServerPlayer owner, ServerLevel level, LivingEntity body, @Nullable LivingEntity partner, Vec3 meet, Vec3 mouth,
				double radius, int facing) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.partner = partner;
			this.meet = meet;
			this.mouth = mouth;
			this.radius = radius;
			this.facing = facing;
			this.last = body.position();
		}
	}

	/** A heart crawling toward its body: whose, how much blood it carries, where it is and when it left. */
	private static final class Heart {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final float ml;
		final long born;
		Vec3 at;

		Heart(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml, Vec3 at, long born) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.ml = ml;
			this.at = at;
			this.born = born;
		}
	}

	private static final List<Reel> REELS = new ArrayList<>();
	private static final List<Heart> HEARTS = new ArrayList<>();

	// ── Starting ──

	/**
	 * {@code body} is reeled toward {@code partner} (where they meet), or, with no partner, toward {@code pool}: the
	 * point before the pool it stops at. A body woken blood may not move takes no reel. Its tendon runs back to
	 * {@code mouth}.
	 */
	public static void reel(ServerPlayer owner, ServerLevel level, LivingEntity body, @Nullable LivingEntity partner, Vec3 pool,
			Vec3 mouth, double radius, int facing) {
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.WOKEN_TENDON, mouth, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.WOKEN_TENDON, mouth, radius, AnimusWakingRules.TENDON_LOOK_TICKS,
				AnimusWakingRules.facingCue(facing));
		if (!WokenForce.movable(body)) return;
		REELS.removeIf(reel -> reel.body == body);
		if (count(REELS, owner, reel -> reel.owner) >= AnimusWakingRules.MOST_REELS) {
			for (Iterator<Reel> reels = REELS.iterator(); reels.hasNext(); ) {
				Reel oldest = reels.next();
				if (!oldest.owner.getUUID().equals(owner.getUUID())) continue;
				reels.remove();
				snap(oldest);
				break;
			}
		}
		REELS.add(new Reel(owner, level, body, partner, pool, mouth, radius, facing));
	}

	/** A heart leaves {@code from}, out of a pool facing {@code facing} (its 3D data value), for {@code body}, carrying a pool of {@code ml}. */
	public static void launch(ServerLevel level, ServerPlayer owner, Vec3 from, int facing, LivingEntity body, float ml, int seed) {
		if (count(HEARTS, owner, heart -> heart.owner) >= AnimusWakingRules.MOST_HEARTS) {
			for (Iterator<Heart> hearts = HEARTS.iterator(); hearts.hasNext(); ) {
				Heart oldest = hearts.next();
				if (!oldest.owner.getUUID().equals(owner.getUUID())) continue;
				hearts.remove();
				retire(oldest);
				break;
			}
		}
		HEARTS.add(new Heart(owner, level, body, ml, from, level.getGameTime()));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.CRAWLING_HEART, from, 0.0D, 0, 0);
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.CRAWLING_HEART, from, 0.3D, AnimusWakingRules.HEART_LIFE_TICKS,
				AnimusWakingRules.heartCue(facing, seed));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (REELS.isEmpty() && HEARTS.isEmpty()) return;
		for (Iterator<Reel> reels = REELS.iterator(); reels.hasNext(); ) {
			Reel reel = reels.next();
			if (!pull(reel)) {
				reels.remove();
				snap(reel);
			}
		}
		for (Iterator<Heart> hearts = HEARTS.iterator(); hearts.hasNext(); ) {
			Heart heart = hearts.next();
			if (!crawl(heart)) {
				hearts.remove();
				retire(heart);
			}
		}
	}

	/** One tick of a reel; false once it has arrived, or its body or spiller is gone. */
	private static boolean pull(Reel reel) {
		if (ends(reel.owner, reel.level, reel.body)) return false;
		reel.ticks++;
		Vec3 now = reel.body.position();
		double moved = now.distanceTo(reel.last);
		reel.last = now;
		if (AnimusWakingRules.gripping(reel.ticks)) return true;
		double apart = reel.body.getBbWidth() * 0.5D;
		LivingEntity partner = reel.partner;
		if (partner != null && partner.isAlive() && !partner.isRemoved() && partner.level() == reel.level) {
			boolean partnerMoves = WokenForce.movable(partner);
			reel.meet = AnimusWakingRules.meeting(partner.position(), now, partnerMoves);
			if (!partnerMoves) apart += partner.getBbWidth() * 0.5D;
		}
		Vec3 point = AnimusWakingRules.stand(reel.meet, now, partner == null ? 0.0D : apart);
		double distance = now.distanceTo(point);
		if (AnimusWakingRules.arrived(distance, moved, reel.ticks)) return false;
		return WokenForce.pull(reel.body, point, AnimusWakingRules.reelSpeed(now, point));
	}

	/**
	 * One tick of a heart's crawl; false once it has ruptured, run out of life or lost its body. It is let go when its
	 * body is no longer an enemy of the spiller or has run past {@link SympathyRules#LEASH}, and when a step meets a
	 * block before its body.
	 */
	private static boolean crawl(Heart heart) {
		if (ends(heart.owner, heart.level, heart.body)) return false;
		if (heart.level.getGameTime() - heart.born > AnimusWakingRules.HEART_LIFE_TICKS) return false;
		if (!SympathyService.stillSeeks(heart.owner, heart.at, heart.body)) return false;
		AABB box = heart.body.getBoundingBox().inflate(AnimusWakingRules.HEART_REACH);
		if (!box.contains(heart.at)) {
			Vec3 next = AnimusWakingRules.crawl(heart.at, AnimusWakingRules.heartAim(heart.body.position(), heart.body.getBbHeight()));
			// A heart may step through a small body's corner: it ruptures if its step crossed the box, unless a block came first.
			Optional<Vec3> crossing = box.clip(heart.at, next);
			boolean reaches = crossing.isPresent() || box.contains(next);
			if (SympathyService.blocked(heart.level, heart.owner, heart.at, crossing.orElse(next))) return false;
			heart.at = next;
			if (!reaches) return true;
		}
		rupture(heart);
		return false;
	}

	/** The heart reaches its body and ruptures: the major's damage and the Pressure's, and the Pressure is spent. */
	private static void rupture(Heart heart) {
		LivingEntity body = heart.body;
		int levels = SchoolStates.levels(body, SchoolState.PRESSURE);
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(heart.owner), AnimusWakingRules.rupture(heart.ml, levels));
		if (levels > 0) SchoolStates.clear(body, SchoolState.PRESSURE);
		Vec3 middle = body.getBoundingBox().getCenter();
		ManipulationVisuals.burst(heart.level, ManipulationVisuals.Form.HEART_RUPTURE, middle, middle.add(0.0D, body.getBbHeight() * 0.5D, 0.0D),
				Math.max(0.3D, body.getBbWidth() * 0.5D), AnimusWakingRules.RUPTURE_LOOK_TICKS, 1 + levels);
		heart.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_ANIMUS_MAJOR.get(), SoundSource.PLAYERS,
				1.1F, 0.85F + heart.level.random.nextFloat() * 0.2F);
	}

	/** A reel's tendon tears from the pool and draws back into its body. */
	private static void snap(Reel reel) {
		if (!reel.body.isAlive() || reel.body.isRemoved()) return;
		ManipulationVisuals.attached(reel.body, ManipulationVisuals.Form.WOKEN_TENDON, reel.mouth, 0.0D, 0, 0);
		ManipulationVisuals.attached(reel.body, ManipulationVisuals.Form.WOKEN_TENDON, reel.mouth, reel.radius,
				AnimusWakingRules.SNAP_LOOK_TICKS, AnimusWakingRules.snapCue(reel.facing));
	}

	private static void retire(Heart heart) {
		ManipulationVisuals.attached(heart.body, ManipulationVisuals.Form.CRAWLING_HEART, heart.at, 0.0D, 0, 0);
	}

	/** Whether a spiller's effect on {@code body} in {@code level} has to end: either of them is dead, gone or elsewhere. */
	private static boolean ends(ServerPlayer owner, ServerLevel level, LivingEntity body) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level
				|| body.isRemoved() || !body.isAlive() || body.level() != level;
	}

	private static <T> int count(List<T> held, Player owner, java.util.function.Function<T, ServerPlayer> whose) {
		int count = 0;
		for (T each : held) if (whose.apply(each).getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	// ── Reading and clearing ──

	/** Whether {@code body} is being reeled. */
	public static boolean reeling(LivingEntity body) {
		for (Reel reel : REELS) if (reel.body == body) return true;
		return false;
	}

	/** How many of {@code owner}'s hearts are crawling. */
	public static int inFlight(Player owner) {
		return count(HEARTS, owner, heart -> heart.owner);
	}

	/** How many bodies {@code owner}'s tendons are reeling. */
	public static int reels(Player owner) {
		return count(REELS, owner, reel -> reel.owner);
	}

	/** Test hook: whether any of {@code owner}'s reels or hearts is still held. */
	public static boolean remembers(UUID owner) {
		return REELS.stream().anyMatch(reel -> reel.owner.getUUID().equals(owner))
				|| HEARTS.stream().anyMatch(heart -> heart.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		REELS.clear();
		HEARTS.clear();
	}

	/** A spiller who leaves takes their reels and their hearts with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		REELS.removeIf(reel -> reel.owner.getUUID().equals(id));
		HEARTS.removeIf(heart -> heart.owner.getUUID().equals(id));
	}
}
