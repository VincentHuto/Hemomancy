package com.vincenthuto.hemomancy.common.manipulation.ductilis;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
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

/**
 * What woken Ductilis blood leaves running after its call (ground blood, stage 3): an impulse jumping enemy to enemy.
 * Session state on the server, no entity and no conduction network, ticked from the server tick. An impulse crosses to
 * its next body in {@link DuctilisWakingRules#HOP_TICKS}; arriving, it deals {@link DuctilisWakingRules#impulseDamage} as
 * woken blood and breaks the body's attack ({@link SchoolStates#interrupt}), paralysing for
 * {@link DuctilisWakingRules#SEIZE_TICKS} a body it finds at a full stack of Disrupted ({@link Paralysis#apply}); a boss
 * takes the damage and neither. It then jumps to the nearest enemy within {@link DuctilisWakingRules#JUMP_REACH} it has
 * not struck, until its hops are spent or nothing is in reach.
 *
 * <p>An impulse whose next body dies or leaves the level before it arrives ends there, as does one whose spiller is dead,
 * gone or elsewhere. Each spiller keeps at most {@link DuctilisWakingRules#MOST_IMPULSES}; past that the oldest is let go.
 * Cleared through {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class DuctilisWakingSession {
	private DuctilisWakingSession() {
	}

	/** An impulse on its way: whose, how much blood it carries, where it left, the body it crosses to, and what is left. */
	private static final class Impulse {
		final ServerPlayer owner;
		final ServerLevel level;
		final float ml;
		final List<LivingEntity> struck = new ArrayList<>();
		Vec3 from;
		@Nullable
		LivingEntity last;
		LivingEntity next;
		int hop;
		int left;
		long arriveAt;

		Impulse(ServerPlayer owner, ServerLevel level, float ml, Vec3 from, LivingEntity next, int hops) {
			this.owner = owner;
			this.level = level;
			this.ml = ml;
			this.from = from;
			this.next = next;
			this.left = hops;
			this.arriveAt = level.getGameTime() + DuctilisWakingRules.HOP_TICKS;
		}
	}

	private static final List<Impulse> IMPULSES = new ArrayList<>();

	// ── Starting ──

	/** An impulse carrying a pool of {@code ml} leaves {@code from} for {@code first}, and may reach {@code hops} bodies. */
	public static void send(ServerPlayer owner, ServerLevel level, Vec3 from, LivingEntity first, float ml, int hops) {
		if (hops <= 0) return;
		if (count(owner) >= DuctilisWakingRules.MOST_IMPULSES) {
			for (Iterator<Impulse> each = IMPULSES.iterator(); each.hasNext(); ) {
				if (!each.next().owner.getUUID().equals(owner.getUUID())) continue;
				each.remove();
				break;
			}
		}
		Impulse impulse = new Impulse(owner, level, ml, from, first, hops);
		IMPULSES.add(impulse);
		cross(impulse);
	}

	/** The impulse's crossing to its next body, shown as it leaves. */
	private static void cross(Impulse impulse) {
		Vec3 to = DuctilisWaking.middle(impulse.next);
		ManipulationVisuals.burst(impulse.level, ManipulationVisuals.Form.WOKEN_IMPULSE, impulse.from, to, impulse.next.getBbWidth() * 0.5D,
				DuctilisWakingRules.HOP_TICKS + 6, DuctilisWakingRules.impulseCue(impulse.hop, false, false));
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (IMPULSES.isEmpty()) return;
		// An arrival may kill, and nothing here reads the list from a death; it is still walked over a copy.
		for (Impulse impulse : List.copyOf(IMPULSES)) {
			if (!run(impulse)) IMPULSES.remove(impulse);
		}
	}

	/** One tick of an impulse; false once it has spent its hops, found nothing more, or its spiller or body is gone. */
	private static boolean run(Impulse impulse) {
		if (gone(impulse.owner, impulse.level)) return false;
		LivingEntity body = impulse.next;
		if (body.isRemoved() || !body.isAlive() || body.level() != impulse.level) return false;
		if (impulse.level.getGameTime() < impulse.arriveAt) return true;
		// It arrives only in an enemy still reached by a clear line from where it left: a body that stepped behind a wall
		// or stopped being an enemy while it crossed ends it.
		if (!SympathyService.enemy(impulse.owner, body) || !SympathyService.clearLine(impulse.level, impulse.owner, impulse.from, body)) {
			return false;
		}
		Vec3 middle = DuctilisWaking.middle(body);
		arrive(impulse, body, middle);
		impulse.struck.add(body);
		impulse.left--;
		if (impulse.left <= 0 || gone(impulse.owner, impulse.level)) return false;
		LivingEntity next = DuctilisWaking.nextBody(impulse.owner, impulse.level, middle, impulse.struck);
		if (next == null) return false;
		impulse.last = body;
		impulse.from = middle;
		impulse.next = next;
		impulse.hop++;
		impulse.arriveAt = impulse.level.getGameTime() + DuctilisWakingRules.HOP_TICKS;
		cross(impulse);
		return true;
	}

	/**
	 * The impulse arrives in {@code body}: the major's damage, its attack broken, and a body at a full stack seized. A boss
	 * takes the damage alone.
	 */
	private static void arrive(Impulse impulse, LivingEntity body, Vec3 middle) {
		boolean boss = HemoEntityPredicates.isBoss(body);
		boolean full = DuctilisWakingRules.fullStack(SchoolStates.levels(body, SchoolState.DISRUPTED),
				SchoolStates.cap(impulse.owner, SchoolState.DISRUPTED));
		body.invulnerableTime = 0;
		body.hurt(SympathyService.damage(impulse.owner), DuctilisWakingRules.impulseDamage(impulse.ml));
		boolean seized = false;
		if (body.isAlive() && !boss) {
			SchoolStates.interrupt(body);
			if (full) seized = Paralysis.apply(body, DuctilisWakingRules.SEIZE_TICKS);
		}
		if (impulse.last == null) DuctilisLightningEffects.conductorDischarge(impulse.owner, impulse.from, body);
		else DuctilisLightningEffects.conductiveArc(impulse.last, body, impulse.hop);
		ManipulationVisuals.burst(impulse.level, ManipulationVisuals.Form.WOKEN_IMPULSE, middle, middle.add(0.0D, body.getBbHeight() * 0.5D, 0.0D),
				Math.max(0.3D, body.getBbWidth() * 0.5D), DuctilisWakingRules.IMPULSE_LOOK_TICKS,
				DuctilisWakingRules.impulseCue(impulse.hop, true, seized));
		impulse.level.playSound(null, middle.x, middle.y, middle.z, SoundInit.GROUND_WOKEN_DUCTILIS_MAJOR.get(), SoundSource.PLAYERS, 1.0F,
				0.85F + 0.1F * impulse.hop + impulse.level.random.nextFloat() * 0.1F);
	}

	// ── Helpers ──

	/** Whether a spiller's effect in {@code level} has to end: they are dead, gone or elsewhere. */
	private static boolean gone(ServerPlayer owner, ServerLevel level) {
		return owner.isRemoved() || !owner.isAlive() || owner.level() != level;
	}

	private static int count(Player owner) {
		int count = 0;
		for (Impulse impulse : IMPULSES) if (impulse.owner.getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	// ── Reading and clearing ──

	/** How many of {@code owner}'s impulses are travelling. */
	public static int impulses(Player owner) {
		return count(owner);
	}

	/** Whether an impulse is crossing to {@code body}. */
	public static boolean crossingTo(LivingEntity body) {
		for (Impulse impulse : IMPULSES) if (impulse.next == body) return true;
		return false;
	}

	/** Test hook: whether any of {@code owner}'s impulses is still held. */
	public static boolean remembers(UUID owner) {
		return IMPULSES.stream().anyMatch(impulse -> impulse.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		IMPULSES.clear();
	}

	/** A spiller who leaves takes their impulses with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		IMPULSES.removeIf(impulse -> impulse.owner.getUUID().equals(id));
	}
}
