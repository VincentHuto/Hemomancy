package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.armor.ArmorSetHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.cling.ClingRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCastSounds;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.util.ClientBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * The shade step, Tenebris's school movement (blood moveset, stage 3), on Umbral Step's kit. It takes the movement key's
 * press only; the hold still latches plain blood's cling or tendon from wherever the step landed. The server decides
 * ({@link ShadeStepRules}): along the look (or flat along a strafe) the line is searched for a safe landing in shade,
 * first just behind the first body on it (the cross-up), then from the far end back. The caster is moved there at once,
 * leaves at a walk along the step, and every body the line crossed is Obscured. With no dark landing the press is plain
 * blood's rush; in the light that is all it ever is. The back press is Umbral Reversal once that form is unlocked, ready
 * and a creature is near, priced as a gesture and sharing the R cast's cooldown; otherwise the plain rush backwards.
 *
 * <p>Each step pays one pulse of Umbral Step (a credited use, which is how Reversal is reached); a pulse that cannot be
 * paid moves nothing and lets no rush answer. The step keeps its own cooldown, a session map cleared through
 * {@code TransientServerStateEvents}, apart from the R cast's. The owner's client never guesses the step: it guesses the
 * plain rush only where its own reading says every landing on the line is lit, and otherwise waits a tick for the
 * server, whose teleport and motion overwrite any guess.
 */
public final class ShadeStepMove implements MoveStrike {
	/** The memory that owns and pays the step. */
	public static final String OWNER = "umbral_step";
	/** The form that answers the back press. */
	public static final String REVERSAL = "umbral_reversal";

	/** The game tick each caster's next step is ready. */
	private static final Map<UUID, Long> READY = new HashMap<>();

	/** The step's line: from the eyes along {@code direction}, {@code length} long once a collider cut it. */
	public record Line(Vec3 eye, Vec3 direction, double reach, double length) {
		Vec3 at(double distance) {
			return eye.add(direction.scale(distance));
		}
	}

	/** A landing on the line: the block the feet stand in, how far along the line it was found, and whether it crosses up. */
	public record Landing(BlockPos pos, double distance, boolean crossUp) {
	}

	// ── The press ──

	@Override
	public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
		if (!ready(player)) return false;
		Vec3 look = player.getLookAngle();
		ShadeStepRules.Kind kind = ShadeStepRules.kind(ShadeStepRules.forward(direction, look), ShadeStepRules.strafe(direction, look));
		if (kind == ShadeStepRules.Kind.BACK) return reversal(player);
		BloodManipulation owner = ManipulationInit.getByName(OWNER);
		Vec3 along = ShadeStepRules.direction(kind, direction, look);
		if (owner == null || along.lengthSqr() < 1.0E-8D) return false;
		boolean phantasmal = ArmorSetHelper.hasFullPhantasmalBloodlust(player);
		Line line = line(player, along, ShadeStepRules.reach(kind));
		List<Landing> landings = landings(player, line, phantasmal);
		// No dark landing on the line: the plain rush answers the same press.
		if (landings.isEmpty()) return false;
		OptionalDouble work = PulsePrice.pay(player, owner, ShadeStepRules.PRICE, ShadeStepRules.PRICE_CADENCE, 1);
		// Unpaid: the pulse said why; nothing moves, and no rush is spent in its place.
		if (work.isEmpty()) return true;
		READY.put(player.getUUID(), player.level().getGameTime() + ShadeStepRules.COOLDOWN_TICKS);
		step(player, owner, line, choose(landings, ShadeStepRules.dryReach(line.reach(), work.getAsDouble())));
		return true;
	}

	/** The hold stays plain blood's: a step into a wall with the key held clings. */
	@Override
	public boolean hold(ServerPlayer player) {
		return false;
	}

	@Override
	public int readyIn(ServerPlayer player) {
		Long ready = READY.get(player.getUUID());
		return ready == null ? 0 : (int) Math.max(0L, ready - player.level().getGameTime());
	}

	/**
	 * The owner's client: the plain rush when the step cannot answer (cooling down, or every landing on the line lit and
	 * no shade mirrored there); otherwise nothing, and the server's teleport arrives a tick later. The back press guesses
	 * nothing while Reversal could answer.
	 */
	@Override
	public Prediction predictPress(Player player, Vec3 direction) {
		Vec3 look = player.getLookAngle();
		ShadeStepRules.Kind kind = ShadeStepRules.kind(ShadeStepRules.forward(direction, look), ShadeStepRules.strafe(direction, look));
		if (kind == ShadeStepRules.Kind.BACK) {
			BloodManipulation reversal = ManipulationInit.getByName(REVERSAL);
			return reversal != null && Moveset.knows(player, reversal) && !reversal.isOnCooldown(player)
					? Prediction.NONE : Prediction.PLAIN;
		}
		return clientSeesShade(player, kind, direction, look) ? Prediction.NONE : Prediction.PLAIN;
	}

	/**
	 * The owner's client's reading of the line a press of {@code kind} would step along: false when it says the plain rush
	 * answers (every sample lit and no shade mirrored there), true otherwise (with Phantasmal Bloodlust always). What
	 * {@link #predictPress} guesses by and what the HUD shows.
	 */
	private static boolean clientSeesShade(Player player, ShadeStepRules.Kind kind, Vec3 direction, Vec3 look) {
		if (ArmorSetHelper.hasFullPhantasmalBloodlust(player)) return true;
		Vec3 along = ShadeStepRules.direction(kind, direction, look);
		if (along.lengthSqr() < 1.0E-8D) return false;
		Line line = line(player, along, ShadeStepRules.reach(kind));
		List<Double> samples = ShadeStepRules.samples(line.length());
		int[] lights = new int[samples.size()];
		boolean synthetic = false;
		for (int i = 0; i < samples.size(); i++) {
			BlockPos feet = feetAt(player, line.at(samples.get(i)));
			lights[i] = TenebrisShade.rawLight(player.level(), feet);
			synthetic |= ClientBridge.get().syntheticShade(feet);
		}
		return !ShadeStepRules.predictsRush(lights, synthetic);
	}

	/**
	 * Whether a press now would step (the owner's decision, 2026-11-27): along the walking input held now (the back press
	 * read as the step ahead, Reversal being a form's gesture), a safe landing in shade found by {@link #press}'s own
	 * search ({@link #landings}), on both sides; then the step's own rest, on the server. In the light the press is plain
	 * blood's rush: "needs shade".
	 */
	@Override
	public MoveReadiness readiness(Player player) {
		Vec3 look = player.getLookAngle();
		Vec3 input = ClingRules.intent(player.zza, player.xxa, player.getYRot());
		ShadeStepRules.Kind kind = ShadeStepRules.kind(ShadeStepRules.forward(input, look), ShadeStepRules.strafe(input, look));
		if (kind == ShadeStepRules.Kind.BACK) kind = ShadeStepRules.Kind.LOOK;
		// The press's own search on both sides (a client finds no cross-up behind a body, which only adds landings): the
		// client's lighter guess reads the light inside a floor the line dips into as shade, so the HUD uses the search.
		Vec3 along = ShadeStepRules.direction(kind, input, look);
		boolean shade = along.lengthSqr() >= 1.0E-8D && !landings(player, line(player, along, ShadeStepRules.reach(kind)),
				ArmorSetHelper.hasFullPhantasmalBloodlust(player)).isEmpty();
		if (!shade) return MoveReadiness.not(VeilSlip.NEEDS_SHADE);
		return player instanceof ServerPlayer server ? MoveReadiness.cooling(readyIn(server), ShadeStepRules.COOLDOWN_TICKS)
				: MoveReadiness.READY;
	}

	// ── The line and its landings ──

	/** The step's line from the eyes, cut short of the first collider: never through a wall or a pane. */
	public static Line line(Player player, Vec3 direction, double reach) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(direction.scale(reach));
		BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		double length = hit.getType() == HitResult.Type.BLOCK ? Math.max(0.0D, eye.distanceTo(hit.getLocation()) - 0.3D) : reach;
		return new Line(eye, direction, reach, length);
	}

	/**
	 * Every landing on {@code line} the step may take, in the order it tries them: the cross-up spots behind the first
	 * harmable body on the line (server only: the client never guesses a body's place), then the line from the far end
	 * back to {@link ShadeStepRules#MIN_DISTANCE}. Each is a safe landing in shade (anywhere with Phantasmal Bloodlust)
	 * rising no more than the cap.
	 */
	public static List<Landing> landings(Player player, Line line, boolean phantasmal) {
		List<Landing> landings = new ArrayList<>();
		LivingEntity first = player.level().isClientSide ? null : firstBody(player, line);
		if (first != null) {
			double bodyDistance = first.getBoundingBox().getCenter().subtract(line.eye()).dot(line.direction());
			for (double distance : ShadeStepRules.crossUp(bodyDistance, line.length())) {
				BlockPos pos = landingNear(player, line.at(distance), phantasmal);
				if (pos != null) landings.add(new Landing(pos, distance, true));
			}
		}
		for (double distance : ShadeStepRules.samples(line.length())) {
			BlockPos pos = landingNear(player, line.at(distance), phantasmal);
			if (pos != null && landings.stream().noneMatch(landing -> landing.pos().equals(pos))) {
				landings.add(new Landing(pos, distance, false));
			}
		}
		return landings;
	}

	/** The first landing within a dry pulse's reach; the nearest of all when none is. */
	static Landing choose(List<Landing> landings, double reach) {
		for (Landing landing : landings) if (landing.distance() <= reach + 1.0E-9D) return landing;
		return landings.stream().min(Comparator.comparingDouble(Landing::distance)).orElse(landings.get(0));
	}

	/** The first harmable body the line crosses, nearest the eyes. */
	@Nullable
	private static LivingEntity firstBody(Player player, Line line) {
		Vec3 eye = line.eye();
		return ManipulationCombatHelper.swept(player, List.<Vec3[]>of(new Vec3[] {eye, line.at(line.length())}),
				ShadeStepRules.SWEEP_RADIUS).stream().min(Comparator.comparingDouble(body -> body.distanceToSqr(eye))).orElse(null);
	}

	/**
	 * The landing for a body whose eyes would sit at {@code point}: the block its feet would stand in, or one of those just
	 * below it down to {@link ShadeStepRules#DROP_SEARCH}, the first that is a safe landing, in shade and within the rise.
	 */
	@Nullable
	private static BlockPos landingNear(Player player, Vec3 point, boolean phantasmal) {
		BlockPos feet = feetAt(player, point);
		Level level = player.level();
		for (int down = -1; down <= ShadeStepRules.DROP_SEARCH; down++) {
			BlockPos pos = feet.below(down);
			if (!ShadeStepRules.risesWithin(pos.getY() - player.getY(), phantasmal)) continue;
			if (ManipulationCombatHelper.safeLanding(player, pos) && TenebrisShade.stepLanding(level, pos, phantasmal)) return pos;
		}
		return null;
	}

	private static BlockPos feetAt(Player player, Vec3 eyes) {
		return BlockPos.containing(eyes.x, eyes.y - player.getEyeHeight() + 0.1D, eyes.z);
	}

	// ── The step ──

	/** Moves the caster to {@code landing}, Obscures what the line crossed, and shows the step. */
	private static void step(ServerPlayer player, BloodManipulation owner, Line line, Landing landing) {
		Vec3 from = player.position();
		Vec3 to = Vec3.atBottomCenterOf(landing.pos());
		List<LivingEntity> crossed = ManipulationCombatHelper.swept(player,
						List.<Vec3[]>of(new Vec3[] {line.eye(), to.add(0.0D, player.getEyeHeight(), 0.0D)}), ShadeStepRules.SWEEP_RADIUS)
				.stream().sorted(Comparator.comparingDouble(body -> body.distanceToSqr(from)))
				.limit(ShadeStepRules.MAX_CROSSED).toList();
		MoveService.place(player, to);
		player.resetFallDistance();
		// The server's motion overwrites whatever the client guessed.
		MoveService.push(player, line.direction().scale(ShadeStepRules.EXIT_SPEED));
		for (LivingEntity body : crossed) {
			SchoolStates.apply(SchoolDamage.context(owner, player), player, body, SchoolState.OBSCURED, ShadeStepRules.OBSCURED_TICKS, 1);
		}
		if (player.level() instanceof ServerLevel level) {
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.SHADE_STEP, from, to, from.distanceTo(to), ShadeStepRules.FRAY_END,
					ShadeStepRules.encode(level.random.nextInt(2), !crossed.isEmpty()));
			ManipulationCastSounds.play(level, landing.pos(), SoundSource.PLAYERS, OWNER, 1.0F);
		}
	}

	// ── The back press ──

	/**
	 * Umbral Reversal on the back press: its own search straight back from the flat look, its Obscured on the creatures
	 * near the origin, then the move. Priced as a gesture (one pulse of Reversal) and sharing the R cast's cooldown. False
	 * (the plain back rush) when it is not unlocked, resting, nothing is near or no landing answers, all before payment.
	 */
	private boolean reversal(ServerPlayer player) {
		BloodManipulation reversal = ManipulationInit.getByName(REVERSAL);
		boolean known = reversal != null && Moveset.knows(player, reversal);
		boolean ready = known && !reversal.isOnCooldown(player);
		List<LivingEntity> near = ready ? nearFoes(player) : List.of();
		if (ShadeStepRules.back(known, ready, !near.isEmpty()) != ShadeStepRules.Back.REVERSAL) return false;
		BlockPos landing = reversalLanding(player);
		if (landing == null) return false;
		OptionalDouble work = PulsePrice.pay(player, reversal, ShadeStepRules.REVERSAL_PRICE, ShadeStepRules.PRICE_CADENCE, 1);
		if (work.isEmpty()) return true;
		reversal.restartCooldown(player);
		READY.put(player.getUUID(), player.level().getGameTime() + ShadeStepRules.COOLDOWN_TICKS);
		for (LivingEntity body : near) {
			SchoolStates.apply(SchoolDamage.context(reversal, player), player, body, SchoolState.OBSCURED,
					ShadeStepRules.REVERSAL_OBSCURED_TICKS, 1);
		}
		Vec3 from = player.position();
		Vec3 to = Vec3.atBottomCenterOf(landing);
		if (player.level() instanceof ServerLevel level) {
			// Reversal's own look, as its cast shows it.
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.TELEPORT, from, from, 1, 18);
			ManipulationVisuals.burst(level, ManipulationVisuals.Form.UMBRA_ARRIVAL, to, to, 1, 22);
		}
		MoveService.place(player, to);
		player.resetFallDistance();
		player.level().playSound(null, landing, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
		return true;
	}

	/** Every creature the caster may harm within {@link ShadeStepRules#REVERSAL_NEAR} of where they stand. */
	private static List<LivingEntity> nearFoes(ServerPlayer player) {
		Vec3 origin = player.position();
		return player.level().getEntitiesOfClass(LivingEntity.class,
				new AABB(origin, origin).inflate(ShadeStepRules.REVERSAL_NEAR),
				body -> ManipulationCombatHelper.canHarm(player, body)
						&& body.position().distanceTo(origin) <= ShadeStepRules.REVERSAL_NEAR);
	}

	/** Reversal's landing: straight back from the flat look, far to near, safe and in shade. */
	@Nullable
	private static BlockPos reversalLanding(ServerPlayer player) {
		Vec3 flat = new Vec3(player.getLookAngle().x, 0.0D, player.getLookAngle().z);
		if (flat.lengthSqr() < 0.01D) flat = new Vec3(0.0D, 0.0D, 1.0D);
		flat = flat.normalize();
		for (int i = ShadeStepRules.REVERSAL_FAR; i >= ShadeStepRules.REVERSAL_NEAR_LANDING; i--) {
			BlockPos candidate = BlockPos.containing(player.position().subtract(flat.scale(i)));
			if (ManipulationCombatHelper.safeLanding(player, candidate) && TenebrisShade.dark(player.level(), candidate)) return candidate;
		}
		return null;
	}

	// ── Session state ──

	private static boolean ready(ServerPlayer player) {
		Long ready = READY.get(player.getUUID());
		return ready == null || player.level().getGameTime() >= ready;
	}

	public static void clearSessionState() {
		READY.clear();
	}

	public static void logout(Player player) {
		READY.remove(player.getUUID());
	}
}
