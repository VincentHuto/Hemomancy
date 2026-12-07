package com.vincenthuto.hemomancy.common.manipulation.flammeus;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Napalm, the major Flammeus waking's sticking fire (ground blood, stage 2): orbs in flight from a burst pool toward
 * their bodies, and the bodies they stuck to, burning. Session state on the server, no entity: an orb homes at
 * {@link FlammeusWakingRules#ORB_SPEED} for at most {@link FlammeusWakingRules#ORB_LIFE_TICKS} and sticks when it
 * reaches its body's box; the body then takes {@link FlammeusWakingRules#napalmPulse} as woken blood every
 * {@link FlammeusWakingRules#NAPALM_GAP} for {@link FlammeusWakingRules#NAPALM_TICKS}. Water and rain do not put it out.
 *
 * <p>Everything ends with its spiller: an orb or a burn whose spiller logged out, died or left the level is dropped, and
 * so is one whose body died or left. Both are cleared through {@code TransientServerStateEvents}.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class Napalm {
	private Napalm() {
	}

	/** An orb in flight: whose, toward which body, where it is and where it heads. */
	private static final class Orb {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		final long born;
		final float ml;
		Vec3 at;
		Vec3 heading;

		Orb(ServerPlayer owner, ServerLevel level, LivingEntity body, Vec3 at, Vec3 heading, long born, float ml) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.at = at;
			this.heading = heading;
			this.born = born;
			this.ml = ml;
		}
	}

	/** A body napalm stuck to: whose, until when, how hard each pulse burns and when the next one does. */
	private static final class Burning {
		final ServerPlayer owner;
		final ServerLevel level;
		final LivingEntity body;
		long until;
		float pulse;
		long nextPulse;

		Burning(ServerPlayer owner, ServerLevel level, LivingEntity body, long until, float pulse, long nextPulse) {
			this.owner = owner;
			this.level = level;
			this.body = body;
			this.until = until;
			this.pulse = pulse;
			this.nextPulse = nextPulse;
		}
	}

	private static final List<Orb> ORBS = new ArrayList<>();
	/** Burning bodies by their UUID; one burn a body, the latest spiller's. */
	private static final Map<UUID, Burning> BURNING = new HashMap<>();

	/**
	 * An orb leaves {@code from}, out of a pool facing {@code facing} (its 3D data value), for {@code body}, carrying a
	 * pool of {@code ml}'s napalm. Its look rides the body it seeks, so a client can follow it.
	 */
	public static void launch(ServerLevel level, ServerPlayer owner, Vec3 from, int facing, LivingEntity body, float ml, int seed) {
		Vec3 normal = Vec3.atLowerCornerOf(Direction.from3DDataValue(facing).getNormal());
		Vec3 heading = FlammeusWakingRules.launch(normal, body.getBoundingBox().getCenter().subtract(from));
		ORBS.add(new Orb(owner, level, body, from, heading, level.getGameTime(), ml));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.NAPALM_ORB, from, 0.3D, FlammeusWakingRules.ORB_LIFE_TICKS,
				FlammeusWakingRules.turnCue(facing) + 6 * Math.floorMod(seed, 1000));
	}

	/** Napalm from a pool of {@code ml} sticks to {@code body}: it burns for {@link FlammeusWakingRules#NAPALM_TICKS}. */
	public static void stick(ServerPlayer owner, ServerLevel level, LivingEntity body, float ml) {
		long now = level.getGameTime();
		BURNING.put(body.getUUID(), new Burning(owner, level, body, now + FlammeusWakingRules.NAPALM_TICKS,
				FlammeusWakingRules.napalmPulse(ml), now + FlammeusWakingRules.NAPALM_GAP));
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.NAPALM_CLING, body.position(), body.getBbWidth() * 0.5D,
				FlammeusWakingRules.NAPALM_TICKS, 1);
		level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundInit.GROUND_WOKEN_FLAMMEUS_CLING.get(),
				SoundSource.PLAYERS, 0.9F, 0.9F + level.random.nextFloat() * 0.2F);
	}

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (ORBS.isEmpty() && BURNING.isEmpty()) return;
		for (Iterator<Orb> orbs = ORBS.iterator(); orbs.hasNext(); ) {
			Orb orb = orbs.next();
			if (!fly(orb)) {
				orbs.remove();
				ManipulationVisuals.attached(orb.body, ManipulationVisuals.Form.NAPALM_ORB, orb.at, 0.0D, 0, 0);
			}
		}
		for (Iterator<Burning> burns = BURNING.values().iterator(); burns.hasNext(); ) {
			Burning burn = burns.next();
			if (!ends(burn.owner, burn.level, burn.body)) {
				long now = burn.level.getGameTime();
				if (now >= burn.nextPulse) {
					burn.nextPulse += FlammeusWakingRules.NAPALM_GAP;
					// Napalm sticks through the body's grace after a blow: every pulse lands.
					burn.body.invulnerableTime = 0;
					burn.body.hurt(SympathyService.damage(burn.owner), burn.pulse);
				}
				if (now < burn.until && burn.body.isAlive()) continue;
			}
			burns.remove();
			if (burn.body.isAlive()) ManipulationVisuals.attached(burn.body, ManipulationVisuals.Form.NAPALM_CLING, 0.0D, 0, 0);
		}
	}

	/**
	 * One tick of an orb's flight; false once it is spent, stuck or dropped. It is dropped when its body is no longer an
	 * enemy of the spiller or has run past {@link SympathyRules#LEASH}, and when a step meets a block before its body.
	 */
	private static boolean fly(Orb orb) {
		if (ends(orb.owner, orb.level, orb.body)) return false;
		if (orb.level.getGameTime() - orb.born > FlammeusWakingRules.ORB_LIFE_TICKS) return false;
		if (!SympathyService.stillSeeks(orb.owner, orb.at, orb.body)) return false;
		var box = orb.body.getBoundingBox().inflate(FlammeusWakingRules.ORB_STICK_REACH);
		if (!box.contains(orb.at)) {
			orb.heading = FlammeusWakingRules.steer(orb.heading, orb.body.getBoundingBox().getCenter().subtract(orb.at));
			Vec3 next = orb.at.add(orb.heading);
			// A fast orb may step through a small body: it sticks if its step crossed the box, unless a block came first.
			Optional<Vec3> crossing = box.clip(orb.at, next);
			boolean reaches = crossing.isPresent() || box.contains(next);
			if (SympathyService.blocked(orb.level, orb.owner, orb.at, crossing.orElse(next))) return false;
			orb.at = next;
			if (!reaches) return true;
		}
		stick(orb.owner, orb.level, orb.body, orb.ml);
		return false;
	}

	/** Whether a spiller's napalm on {@code body} in {@code level} has to end: either of them is dead, gone or elsewhere. */
	private static boolean ends(ServerPlayer owner, ServerLevel level, LivingEntity body) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level
				|| body.isRemoved() || !body.isAlive() || body.level() != level;
	}

	/** Whether napalm burns on {@code body}. */
	public static boolean burning(LivingEntity body) {
		return BURNING.containsKey(body.getUUID());
	}

	/** How many of {@code owner}'s orbs are in flight. */
	public static int inFlight(Player owner) {
		int count = 0;
		for (Orb orb : ORBS) if (orb.owner.getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	/** Test hook: whether any of {@code owner}'s orbs or burns is still held. */
	public static boolean remembers(UUID owner) {
		return ORBS.stream().anyMatch(orb -> orb.owner.getUUID().equals(owner))
				|| BURNING.values().stream().anyMatch(burn -> burn.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		ORBS.clear();
		BURNING.clear();
	}

	/** A spiller who leaves takes their orbs and their burns with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		ORBS.removeIf(orb -> orb.owner.getUUID().equals(id));
		BURNING.values().removeIf(burn -> burn.owner.getUUID().equals(id));
	}
}
