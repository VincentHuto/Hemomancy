package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.init.SoundInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * What woken Lux blood leaves running after its call (ground blood, stage 3): a faceted eye standing over its spent pool.
 * Session state on the server, no entity, ticked from the server tick. Each tick an eye looks only in its own small box
 * ({@link LuxWakingRules#searchReach}) for hostile shots: a projectile whose owner is an enemy of the spiller
 * ({@link SympathyService#enemy}) and not of the Specular Pane's unreflectable kinds, whose path this tick comes within
 * {@link LuxWakingRules#CATCH_REACH} of it ({@link LuxWakingRules#catches}). Each is burnt away and answered with a beam at
 * its shooter, {@link LuxWakingRules#answerDamage} as woken blood and Illuminated, if a clear line reaches it within
 * {@link LuxWakingRules#ANSWER_REACH}. The eye closes after {@link LuxWakingRules#EYE_TICKS}, or once it has caught
 * {@link LuxWakingRules#answers} shots.
 *
 * <p>An eye ends with its spiller (dead, gone or elsewhere). Each spiller keeps at most {@link LuxWakingRules#MOST_EYES};
 * past that the oldest closes. Cleared through {@code TransientServerStateEvents}, a spiller's at logout.
 */
@EventBusSubscriber(modid = Hemomancy.MOD_ID)
public final class LuxWakingSession {
	private LuxWakingSession() {
	}

	/** An eye standing: whose, where, over which pool, how much blood it carries, when it closes and what it may answer. */
	private static final class Eye {
		final ServerPlayer owner;
		final ServerLevel level;
		final Vec3 at;
		final Vec3 anchor;
		final float ml;
		final long closesAt;
		int left;

		Eye(ServerPlayer owner, ServerLevel level, Vec3 at, Vec3 anchor, float ml) {
			this.owner = owner;
			this.level = level;
			this.at = at;
			this.anchor = anchor;
			this.ml = ml;
			this.closesAt = level.getGameTime() + LuxWakingRules.EYE_TICKS;
			this.left = LuxWakingRules.answers(ml);
		}
	}

	private static final List<Eye> EYES = new ArrayList<>();

	// ── Opening ──

	/** An eye opens at {@code at} over a pool anchored at {@code anchor} (drawn at {@code radius}), carrying {@code ml}. */
	public static void open(ServerPlayer owner, ServerLevel level, Vec3 at, Vec3 anchor, double radius, int facing, float ml) {
		if (count(owner) >= LuxWakingRules.MOST_EYES) {
			for (Iterator<Eye> each = EYES.iterator(); each.hasNext(); ) {
				Eye oldest = each.next();
				if (!oldest.owner.getUUID().equals(owner.getUUID())) continue;
				each.remove();
				close(oldest);
				break;
			}
		}
		EYES.add(new Eye(owner, level, at, anchor, ml));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FACETED_EYE, at, anchor, radius, LuxWakingRules.EYE_TICKS,
				LuxWakingRules.facingCue(facing));
	}

	/** The eye's look closes: its keyed cue retired. */
	private static void close(Eye eye) {
		ManipulationVisuals.burst(eye.level, ManipulationVisuals.Form.FACETED_EYE, eye.at, eye.anchor, 0.0D, 0, 1);
	}

	// ── The tick ──

	@SubscribeEvent
	public static void tick(ServerTickEvent.Post event) {
		if (EYES.isEmpty()) return;
		// An answer may kill, and nothing here reads the list from a death; it is still walked over a copy.
		for (Eye eye : List.copyOf(EYES)) {
			if (!watch(eye)) {
				EYES.remove(eye);
				close(eye);
			}
		}
	}

	/** One tick of an eye; false once it has stood its time, answered its last, or its spiller is gone. */
	private static boolean watch(Eye eye) {
		ServerPlayer owner = eye.owner;
		if (owner.isRemoved() || !owner.isAlive() || owner.level() != eye.level) return false;
		if (eye.level.getGameTime() >= eye.closesAt) return false;
		AABB around = new AABB(eye.at, eye.at).inflate(LuxWakingRules.searchReach());
		List<Projectile> shots = eye.level.getEntitiesOfClass(Projectile.class, around, shot -> hostile(owner, shot)
				&& LuxWakingRules.catches(eye.at, shot.position(), shot.getDeltaMovement()));
		for (Projectile shot : shots) {
			if (eye.left <= 0) break;
			eye.left--;
			answer(eye, shot);
		}
		return eye.left > 0;
	}

	/** A shot the eye may turn: not gone, not of the pane's unreflectable kinds, its owner an enemy of the spiller. */
	private static boolean hostile(ServerPlayer owner, Projectile shot) {
		if (shot.isRemoved() || shot.getType().is(SpecularPaneGuard.UNREFLECTABLE)) return false;
		if (!(shot.getOwner() instanceof LivingEntity shooter) || !shooter.isAlive()) return false;
		return ManipulationCombatHelper.hostileProjectile(owner, shot) && SympathyService.enemy(owner, shooter);
	}

	/** The eye burns {@code shot} away and answers it with a beam at its shooter, where a clear line reaches. */
	private static void answer(Eye eye, Projectile shot) {
		Vec3 burnt = shot.position();
		Entity owner = shot.getOwner();
		shot.discard();
		if (owner instanceof LivingEntity shooter && shooter.level() == eye.level
				&& shooter.getBoundingBox().getCenter().distanceTo(eye.at) <= LuxWakingRules.ANSWER_REACH
				&& SympathyService.clearLine(eye.level, eye.owner, eye.at, shooter)) {
			Vec3 middle = shooter.getBoundingBox().getCenter();
			shooter.invulnerableTime = 0;
			shooter.hurt(SympathyService.damage(eye.owner), LuxWakingRules.answerDamage(eye.ml));
			if (shooter.isAlive()) LuxWaking.reveal(eye.owner, shooter, LuxWakingRules.ANSWER_ILLUMINATED);
			ManipulationVisuals.burst(eye.level, ManipulationVisuals.Form.EYE_ANSWER, eye.at, middle, shooter.getBbWidth() * 0.5D,
					LuxWakingRules.ANSWER_LOOK_TICKS, LuxWakingRules.ANSWERED);
			eye.level.playSound(null, eye.at.x, eye.at.y, eye.at.z, SoundInit.GROUND_WOKEN_LUX_MAJOR.get(), SoundSource.PLAYERS, 1.0F,
					0.9F + eye.level.random.nextFloat() * 0.2F);
			return;
		}
		ManipulationVisuals.burst(eye.level, ManipulationVisuals.Form.EYE_ANSWER, eye.at, burnt, 0.3D, LuxWakingRules.ANSWER_LOOK_TICKS,
				LuxWakingRules.BURNT);
		eye.level.playSound(null, burnt.x, burnt.y, burnt.z, SoundInit.GROUND_WOKEN_LUX_MAJOR.get(), SoundSource.PLAYERS, 0.6F, 1.4F);
	}

	// ── Helpers ──

	private static int count(Player owner) {
		int count = 0;
		for (Eye eye : EYES) if (eye.owner.getUUID().equals(owner.getUUID())) count++;
		return count;
	}

	// ── Reading and clearing ──

	/** How many of {@code owner}'s eyes are open. */
	public static int eyes(Player owner) {
		return count(owner);
	}

	/** How many shots {@code owner}'s eyes may still answer, all told. */
	public static int answersLeft(Player owner) {
		int left = 0;
		for (Eye eye : EYES) if (eye.owner.getUUID().equals(owner.getUUID())) left += eye.left;
		return left;
	}

	/** Test hook: whether any of {@code owner}'s eyes is still held. */
	public static boolean remembers(UUID owner) {
		return EYES.stream().anyMatch(eye -> eye.owner.getUUID().equals(owner));
	}

	public static void clearSessionState() {
		EYES.clear();
	}

	/** A spiller who leaves takes their eyes with them. */
	public static void logout(Player player) {
		UUID id = player.getUUID();
		EYES.removeIf(eye -> eye.owner.getUUID().equals(id));
	}
}
