package com.vincenthuto.hemomancy.common.manipulation.lux;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.BodyRefinementSkillRules;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.LightStrike;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The glint, Lux's school light (blood moveset, stage 3), on Hematic Flare's kit ({@link FlareGlintRules} holds its
 * numbers): a left click in the weapon grip fires a needle of light down the crosshair. If it meets a wall before a body
 * it banks once off the face, as light off a mirror, and runs on, so a player lights what stands round a corner by aiming
 * at the wall. An unlit body is struck and Illuminated (twice as long on a banked hit); a lit one is struck a little
 * harder and warms Lux's focus ({@link LuxFocus}), never past the feed cap.
 *
 * <p>A tap pays through the Flare's cost ledger as a lash's tap does, from its own {@link #SOURCE}, and burns no Temper;
 * each paid tap banks work toward a credited use of the Flare. A miss pays less. A click while it cools is taken and
 * does nothing, so a mashed click never falls through to the plain whip; a click it cannot pay for fizzles at the
 * Staff's head and costs nothing. Touches no block: the bank only reads a face.
 *
 * <p>The cooldowns and the tap banks are session maps, cleared through {@code TransientServerStateEvents}.
 */
public final class FlareGlintLight implements LightStrike {
	/** The Flare's own memory id. */
	public static final String OWNER = "hematic_flare";
	/** A tap's blood: a one-off spend on the Flare, no Temper. */
	public static final BloodAccounting.Source SOURCE = BloodAccounting.Source.of("flare_glint", Category.CAST, false);

	/** Player to the game tick of their last paid tap. */
	private static final Map<UUID, Long> LAST_TAP = new HashMap<>();
	/** Player to the work their paid taps have banked toward a credited use. */
	private static final Map<UUID, Integer> BANKED = new HashMap<>();

	/** Where the needle went: its legs' ends, the bank's face normal when it banked, and the body it struck. */
	record Path(Vec3 from, Vec3 bankAt, @Nullable Vec3 bankNormal, Vec3 end, @Nullable LivingEntity struck) {
		boolean banked() {
			return bankNormal != null;
		}
	}

	@Override
	public boolean wants(Player player) {
		return !player.isUsingItem();
	}

	@Override
	public boolean strike(ServerPlayer player) {
		if (!wants(player)) return false;
		BloodManipulation flare = ManipulationInit.getByName(OWNER);
		if (flare == null || !(player.level() instanceof ServerLevel level)) return false;
		if (UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) return true;
		long now = level.getGameTime();
		if (!FlareGlintRules.ready(LAST_TAP.getOrDefault(player.getUUID(), -1L), now)) return true;
		Path path = trace(player);
		double price = FlareGlintRules.price(path.struck() != null)
				* ManipulationCostLedger.collect(player, flare, 1.0D, null).totalMultiplier();
		if (!HemoCapabilityAccess.getBloodVolume(player).isActive() || !BloodAccounting.canPayInFull(player, price, SOURCE)
				|| !BloodAccounting.pay(player, price, SOURCE).satisfied()) {
			fizzle(player, level);
			return true;
		}
		LAST_TAP.put(player.getUUID(), now);
		credit(player, flare);
		FlareGlintRules.Outcome outcome = path.struck() == null ? FlareGlintRules.Outcome.MISS : strikeBody(player, level, flare, path);
		show(level, path, head(player), outcome);
		ManipulationCastSounds.play(level, player.blockPosition(), SoundSource.PLAYERS, OWNER, FlareGlintRules.SOUND_PITCH);
		return true;
	}

	/** The needle reaches the body: an unlit one is lit, a lit one is struck harder and warms the focus. */
	private static FlareGlintRules.Outcome strikeBody(ServerPlayer player, ServerLevel level, BloodManipulation flare, Path path) {
		LivingEntity body = path.struck();
		boolean lit = SchoolStates.has(body, SchoolState.ILLUMINATED);
		float damage = (float) (FlareGlintRules.damage(lit) * SkillPointHelper.getCrimsonMasteryMultiplier(player));
		body.invulnerableTime = 0;
		try (var cast = SchoolDamage.cast(flare, player, 1)) {
			if (lit) {
				// A lit body is not lit again: the hit only wounds, and the light it already wears feeds the focus.
				SchoolHitContext hit = SchoolDamage.context(flare, player).withRole(SchoolHitContext.Role.DAMAGE_ONLY);
				ManipulationParticles.hurt(flare, body, SchoolDamage.attributed(level.damageSources().magic(), hit, player), damage);
			} else {
				ManipulationCombatHelper.hurt(flare, player, body, level, damage, FlareGlintRules.illuminatedTicks(path.banked()), 1);
			}
		}
		if (lit && body.isAlive()) LuxFocus.feed(player, body, LuxFocusRules.Feed.GLINT);
		return lit ? FlareGlintRules.Outcome.LIT : FlareGlintRules.Outcome.UNLIT;
	}

	/**
	 * The needle's path from the eye down the crosshair: the first body on the first leg, else, when a face was met first,
	 * the first body on the banked leg. One bounce at most, one body at most; fluids are passed through.
	 */
	static Path trace(Player player) {
		double scale = SkillPointHelper.getSanguineReachMultiplier(player)
				* BodyRefinementSkillRules.perceptionRangeMultiplier(SkillPointHelper.getBrightEyedLevel(player));
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		BlockHitResult wall = clip(player, eye, eye.add(look.scale(FlareGlintRules.REACH * scale)));
		Vec3 first = wall.getLocation();
		LivingEntity met = nearest(player, eye, first);
		if (met != null || wall.getType() != HitResult.Type.BLOCK) {
			return new Path(eye, first, null, met == null ? first : met.getBoundingBox().getCenter(), met);
		}
		Vec3 normal = Vec3.atLowerCornerOf(wall.getDirection().getNormal());
		Vec3 heading = FlareGlintRules.bank(look, normal);
		Vec3 start = FlareGlintRules.bankStart(first, normal);
		Vec3 second = clip(player, start, start.add(heading.scale(FlareGlintRules.BANK_REACH * scale))).getLocation();
		LivingEntity banked = nearest(player, start, second);
		return new Path(eye, first, normal, banked == null ? second : banked.getBoundingBox().getCenter(), banked);
	}

	private static BlockHitResult clip(Player player, Vec3 from, Vec3 to) {
		return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
	}

	@Nullable
	private static LivingEntity nearest(Player player, Vec3 from, Vec3 to) {
		return ManipulationCombatHelper.swept(player, List.<Vec3[]>of(new Vec3[] {from, to}), FlareGlintRules.RADIUS).stream()
				.min(Comparator.comparingDouble(body -> body.getBoundingBox().getCenter().distanceToSqr(from))).orElse(null);
	}

	/** Banks the paid tap's work and credits the Flare a use for every share of it, as a held Sculpting's would. */
	private static void credit(ServerPlayer player, BloodManipulation flare) {
		int banked = BANKED.getOrDefault(player.getUUID(), 0);
		int credited = FlareGlintRules.creditedUses(banked);
		BANKED.put(player.getUUID(), banked + FlareGlintRules.BANKED_TICKS);
		for (int use = 0; use < credited; use++) flare.recordSuccessfulUse(player);
	}

	/**
	 * The needle's cue, one burst a leg: the first leg from the Staff's head to the bank (or the end), the second from
	 * the bank to the end. Each count carries its leg, whether the needle banked, and what it came to.
	 */
	private static void show(ServerLevel level, Path path, Vec3 head, FlareGlintRules.Outcome outcome) {
		if (!path.banked()) {
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE_GLINT, head, path.end(), FlareGlintRules.RADIUS,
					FlareGlintRules.FRAY_END, FlareGlintRules.cue(false, false, outcome));
			return;
		}
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE_GLINT, head, path.bankAt(), FlareGlintRules.RADIUS,
				FlareGlintRules.FRAY_END, FlareGlintRules.cue(false, true, outcome));
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE_GLINT, path.bankAt(), path.end(), FlareGlintRules.RADIUS,
				FlareGlintRules.FRAY_END, FlareGlintRules.cue(true, true, outcome));
	}

	/** A tap that cannot be paid: a dim spark at the Staff's head, and the dry line. */
	private static void fizzle(ServerPlayer player, ServerLevel level) {
		Vec3 head = head(player);
		ManipulationVisuals.burst(level, ManipulationVisuals.Form.FLARE_GLINT, head, head.add(player.getLookAngle().scale(0.3D)),
				0.0D, FlareGlintRules.FRAY_END, FlareGlintRules.cue(false, false, FlareGlintRules.Outcome.FIZZLE));
		player.displayClientMessage(Component.translatable("message.hemomancy.blood_manipulation.not_enough_blood_to_be_shed")
				.withStyle(ChatFormatting.RED), true);
	}

	/** Where the needle leaves the Staff's head: before the eye, a little down and to the main hand's side. */
	static Vec3 head(Player player) {
		Vec3 look = player.getLookAngle();
		Vec3 side = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
		side = side.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
		if (player.getMainArm() == HumanoidArm.LEFT) side = side.scale(-1.0D);
		return player.getEyePosition().add(look.scale(FlareGlintRules.HEAD_FORWARD))
				.add(side.scale(FlareGlintRules.HEAD_SIDE)).add(0.0D, -FlareGlintRules.HEAD_DOWN, 0.0D);
	}

	/** Ticks until {@code player} may glint again; 0 when ready. */
	public static int cooling(ServerPlayer player) {
		Long last = LAST_TAP.get(player.getUUID());
		if (last == null) return 0;
		return (int) Math.max(0L, FlareGlintRules.COOLDOWN_TICKS - (player.level().getGameTime() - last));
	}

	// ── Session state ──

	public static void clearSessionState() {
		LAST_TAP.clear();
		BANKED.clear();
	}

	public static void logout(Player player) {
		LAST_TAP.remove(player.getUUID());
		BANKED.remove(player.getUUID());
	}
}
