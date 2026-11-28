package com.vincenthuto.hemomancy.common.manipulation.mortem;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.AbsorptionRiders;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.HemoEntityPredicates;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.AbsorptionRiderEffects;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationParticles;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.moveset.PulsePrice;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Hunger, Mortem's heavy family in the Staff's weapon grip (blood moveset, stage 3), Insatiable Hunger's kit heavy;
 * every number is {@link HungerDrawRules}'. One loadout entry brings every gesture:
 * <ul>
 * <li>let go inside the quick window with nothing latched: <b>the bite</b>, Insatiable Hunger's own cast at the aimed
 * body;</li>
 * <li>hold: a tether latches on the first blood-bearing body under the aim and <b>drinks</b> it a pulse at a time, by
 * how many afflictions the body carries, spending its Necrosis bank at face value and keeping its Necrosis on; the
 * caster heals half what is drawn;</li>
 * <li>the attack button with the tether latched: <b>the wrench</b>, Exsanguinate's (a family form at level 2): its
 * execute at a third of health or less, else the tear, the body's whole bank spent at once; either ends the tether;</li>
 * <li>the attack button before a latch, Fruiting Contagion known: <b>the fruiting</b> of the aimed carrier, that
 * memory's own cast on that one body;</li>
 * <li>Carrion Communion chosen for the family (a choice of its own, not a form: {@link #communionChosen}): <b>the
 * communion</b>, each pulse forking from the first body to afflicted bodies near it, paid through Carrion.</li>
 * </ul>
 * Each gesture pays its own owner's price and cooldown. The opening is free and works nothing, so it opens at once and a
 * quick tap always reaches its release. It names its memories only through {@link Forms}, set from
 * {@code ManipulationInit}. Each caster's draw and tear wait are session maps cleared through
 * {@code TransientServerStateEvents}.
 */
public final class HungerDrawSculpting implements VerbSculpting {
	/** The family's baseline, its one form, and the two memories outside it whose moves its kit carries. */
	public record Forms(Supplier<? extends BloodManipulation> hunger, Supplier<? extends BloodManipulation> exsanguinate,
			Supplier<? extends BloodManipulation> carrion, Supplier<? extends BloodManipulation> fruiting) {
	}

	/** One hold: its ticks since it opened, the latched body (-1 none), and whether it already latched once. */
	private static final class Draw {
		final boolean communion;
		int ticks = -1;
		int body = -1;
		boolean latchedOnce;
		int unseen;

		Draw(boolean communion) {
			this.communion = communion;
		}

		boolean latched() {
			return body >= 0;
		}
	}

	private static Forms forms;
	private static final Map<UUID, Draw> DRAWS = new HashMap<>();
	/** The game tick each caster last tore, for the tear's wait. */
	private static final Map<UUID, Long> TORN = new HashMap<>();

	/** Names the family's memories; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.allOf(VerbTargetKind.class);
	}

	/** It aims along the look whatever is under the crosshair; the weapon grip pours nothing. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	@Override
	public int cadence() {
		return HungerDrawRules.CADENCE;
	}

	/** The opening is free and works nothing, so a quick tap straight after another pulse still reaches its bite. */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return true;
	}

	/** The drink, for what the HUD shows. */
	@Override
	public double bloodPerPulse() {
		return HungerDrawRules.DRINK_ML;
	}

	/** Only a pulse on a latched body is paid here; the communion pays its pulses through Carrion instead. */
	@Override
	public double bloodPerPulse(ServerPlayer player, VerbTarget target) {
		Draw draw = DRAWS.get(player.getUUID());
		return draw != null && draw.latched() && !draw.communion ? HungerDrawRules.DRINK_ML : 0.0D;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	/** The tether draws itself from the Staff's head to the body. */
	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, HungerDrawRules.PACE);
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		DRAWS.put(player.getUUID(), new Draw(communionChosen(player)));
	}

	/** Each held tick: the latch inside its window, and the tether's breaks. */
	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Draw draw = DRAWS.get(player.getUUID());
		if (draw == null) return;
		draw.ticks++;
		if (!draw.latched()) {
			if (draw.latchedOnce || !HungerDrawRules.mayLatch(draw.ticks, MovesetTuning.get().quickReleaseTicks())) return;
			LivingEntity body = aimedBody(player, true);
			if (body == null) return;
			draw.body = body.getId();
			draw.latchedOnce = true;
			draw.unseen = 0;
			drawCue(player, body);
			return;
		}
		LivingEntity body = latchedBody(player, draw);
		boolean seen = body != null && ManipulationCombatHelper.visible(player, body);
		draw.unseen = seen ? 0 : draw.unseen + 1;
		if (body == null || HungerDrawRules.breaks(body.isAlive(), ManipulationCombatHelper.canHarm(player, body),
				player.distanceTo(body), draw.unseen)) {
			letGo(player, draw);
		}
	}

	/** A paid pulse: the drink, when the tether holds a body. */
	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		Draw draw = DRAWS.get(player.getUUID());
		if (draw == null || !draw.latched()) return;
		LivingEntity body = latchedBody(player, draw);
		if (body == null) {
			letGo(player, draw);
			return;
		}
		if (draw.communion) {
			OptionalDouble paid = PulsePrice.pay(player, form(Forms::carrion), HungerDrawRules.COMMUNION_ML, HungerDrawRules.CADENCE, 1);
			// The communion's pulse could not be paid: the tether lets go, as an unpaid drink does.
			if (paid.isEmpty()) {
				letGo(player, draw);
				return;
			}
			drink(player, draw, body);
			if (body.isAlive()) fork(player, body, paid.getAsDouble());
		} else {
			drink(player, draw, body);
		}
	}

	/** The attack button: the wrench while latched, the fruiting before. A refusal pays nothing. */
	@Override
	public boolean accent(ServerPlayer player) {
		Draw draw = DRAWS.get(player.getUUID());
		if (draw == null) return false;
		LivingEntity body = draw.latched() ? latchedBody(player, draw) : null;
		return body != null ? wrench(player, draw, body) : fruit(player);
	}

	/** The hold ends: a quick release with nothing latched bites; anything else lets the tether go. */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Draw draw = DRAWS.remove(player.getUUID());
		if (draw == null) return;
		if (draw.latched()) retireCue(player);
		if (!released || !player.isAlive() || !Moveset.weaponGrip(player)) return;
		// Timed from the press when the Staff recorded the hold (a session reopened inside one hold is no new tap); a
		// bare fixture tick counts its own.
		int held = MovesetHolds.heldTicks(player);
		if (HungerDrawRules.released(held >= 0 ? held : draw.ticks, MovesetTuning.get().quickReleaseTicks(), draw.latched())
				== HungerDrawRules.Gesture.BITE) {
			bite(player);
		}
	}

	// ── The gestures ──

	/** The bite: Insatiable Hunger's own cast, at the aimed body (a body with no blood still takes it: it is a hit). */
	private static void bite(ServerPlayer player) {
		BloodManipulation hunger = form(Forms::hunger);
		LivingEntity body = aimedBody(player, false);
		if (hunger == null || body == null) return;
		if (MortemAim.at(body, () -> hunger.tryPerformAction(player, player.level(), player.getMainHandItem(),
				player.blockPosition(), 0.0F))) {
			ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.HUNGER_BITE, ReapingCutStrike.head(player),
					body.getBoundingBox().getCenter(), 0.5D, HungerDrawRules.BITE_TICKS, body.getId());
		}
	}

	/**
	 * One drink from the latched body: its invulnerability reset, a lingering Mortem hit of the drain by its afflictions
	 * plus what the pulse spends of its bank, Necrosis kept on, half the health drawn healed. A pulse on a Necrotic body
	 * carries Necrosis's Absorption rider, so a kill by the draw spreads the rot.
	 */
	private static void drink(ServerPlayer player, Draw draw, LivingEntity body) {
		BloodManipulation hunger = form(Forms::hunger);
		boolean necrotic = SchoolStates.has(body, SchoolState.NECROSIS);
		int afflictions = MortemAfflictions.count(body);
		float spent = spendBank(body, false);
		float amount = HungerDrawRules.drain(afflictions, SkillPointHelper.getCrimsonMasteryMultiplier(player)) + spent;
		float before = body.getHealth();
		body.invulnerableTime = 0;
		periodic(hunger, player, body, amount);
		float drawn = Math.max(0.0F, before - body.getHealth());
		player.heal(HungerDrawRules.heal(drawn, false));
		if (body.isAlive()) SchoolStates.apply(player, body, SchoolState.NECROSIS, HungerDrawRules.NECROSIS_TICKS);
		if (necrotic) AbsorptionRiderEffects.after(player, body, AbsorptionRiders.of(SchoolState.NECROSIS), drawn);
		if (!body.isAlive()) {
			letGo(player, draw);
			return;
		}
		drawCue(player, body);
	}

	/** The communion's forks: up to three afflicted bodies near the first, nearest first, each drunk and healing nothing. */
	private static void fork(ServerPlayer player, LivingEntity first, double work) {
		BloodManipulation carrion = form(Forms::carrion);
		ServerLevel level = player.serverLevel();
		double mastery = SkillPointHelper.getCrimsonMasteryMultiplier(player);
		List<LivingEntity> forks = level.getEntitiesOfClass(LivingEntity.class, first.getBoundingBox().inflate(HungerDrawRules.FORK_RANGE),
						other -> other != first && other != player && other.isAlive() && first.distanceTo(other) <= HungerDrawRules.FORK_RANGE
								&& ManipulationCombatHelper.canHarm(player, other) && !HemoEntityPredicates.NOBLOOD.test(other)
								&& HungerDrawRules.forks(MortemAfflictions.count(other)))
				.stream().sorted(Comparator.comparingDouble(first::distanceToSqr)).limit(HungerDrawRules.MAX_FORKS).toList();
		if (forks.isEmpty()) return;
		try (var cast = SchoolDamage.cast(carrion, player, 1.0F, (float) Math.min(1.0D, work))) {
			for (LivingEntity other : forks) {
				int afflictions = MortemAfflictions.count(other);
				float amount = HungerDrawRules.forkDrain(afflictions, mastery) + spendBank(other, true);
				other.invulnerableTime = 0;
				periodic(carrion, player, other, amount);
				// A burst of the draw's form from body to body is a fork: count the forked body's id, radius its afflictions.
				ManipulationVisuals.burst(level, ManipulationVisuals.Form.HUNGER_DRAW, first.getBoundingBox().getCenter(),
						other.getBoundingBox().getCenter(), afflictions, HungerDrawRules.BEAD_TICKS, other.getId());
			}
		}
	}

	/**
	 * The wrench, Exsanguinate's: at or under a third of health its own cast executes through the tether (its price,
	 * cooldown and refund); above it the tear spends the body's whole Necrosis bank at once, for a small price and a
	 * short wait. Either ends the tether. Nothing when Exsanguinate is not unlocked.
	 */
	private static boolean wrench(ServerPlayer player, Draw draw, LivingEntity body) {
		BloodManipulation exsanguinate = form(Forms::exsanguinate);
		if (exsanguinate == null || !Moveset.knows(player, exsanguinate)) return false;
		ServerLevel level = player.serverLevel();
		if (HungerDrawRules.executes(body.getHealth(), body.getMaxHealth())) {
			if (!MortemAim.at(body, () -> exsanguinate.tryPerformAction(player, level, player.getMainHandItem(),
					player.blockPosition(), 0.0F))) return false;
			wrenchCue(player, body, HungerDrawRules.WRENCH_EXECUTE);
			letGo(player, draw);
			return true;
		}
		long now = level.getGameTime();
		Long torn = TORN.get(player.getUUID());
		if (!HungerDrawRules.tearReady(torn == null ? Long.MAX_VALUE : now - torn)) return false;
		OptionalDouble work = PulsePrice.pay(player, exsanguinate, HungerDrawRules.TEAR_ML, HungerDrawRules.CADENCE, 0);
		if (work.isEmpty()) return false;
		TORN.put(player.getUUID(), now);
		float bank = spendWholeBank(body);
		if (bank > 0.0F) {
			try (var cast = SchoolDamage.cast(exsanguinate, player, 1.0F, (float) Math.min(1.0D, work.getAsDouble()))) {
				body.invulnerableTime = 0;
				periodic(exsanguinate, player, body, bank);
			}
		}
		wrenchCue(player, body, HungerDrawRules.WRENCH_TEAR_CUE);
		letGo(player, draw);
		return true;
	}

	/** The fruiting: Fruiting Contagion's own cast on the aimed body, only a Necrotic one; the hold goes on. */
	private static boolean fruit(ServerPlayer player) {
		BloodManipulation fruiting = form(Forms::fruiting);
		if (fruiting == null || !Moveset.knows(player, fruiting)) return false;
		LivingEntity body = aimedBody(player, false);
		if (!HungerDrawRules.fruits(body != null, body != null && SchoolStates.has(body, SchoolState.NECROSIS))) return false;
		return MortemAim.at(body, () -> fruiting.tryPerformAction(player, player.level(), player.getMainHandItem(),
				player.blockPosition(), 0.0F));
	}

	// ── Helpers ──

	/**
	 * Whether the communion answers {@code player}'s hold: Carrion Communion known and chosen for the Hunger family. It
	 * is not a form of the family, so the choice is the family's variant slot read as it is stored.
	 */
	public static boolean communionChosen(Player player) {
		BloodManipulation hunger = form(Forms::hunger);
		BloodManipulation carrion = form(Forms::carrion);
		if (hunger == null || carrion == null || player == null) return false;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		return known != null && carrion.getName().equals(known.getFamilyVariant(hunger.getName())) && Moveset.knows(player, carrion);
	}

	/**
	 * The first body under the aim the caster may harm and can see, within the aim's reach and cosine; with
	 * {@code bloodBearing}, only one that holds blood (the tether drinks; the bite and the fruiting only strike).
	 */
	@Nullable
	static LivingEntity aimedBody(Player player, boolean bloodBearing) {
		double range = HungerDrawRules.AIM_RANGE * SkillPointHelper.getSanguineReachMultiplier(player);
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		return ManipulationCombatHelper.hostileTargets(player, player.level(), range).stream()
				.filter(body -> body.isAlive() && body != player && (!bloodBearing || !HemoEntityPredicates.NOBLOOD.test(body)))
				.filter(body -> {
					Vec3 delta = body.getEyePosition().subtract(eye);
					return delta.lengthSqr() > 1.0E-3D && delta.length() <= range && look.dot(delta.normalize()) >= HungerDrawRules.AIM_DOT
							&& ManipulationCombatHelper.visible(player, body);
				})
				.min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
	}

	@Nullable
	private static LivingEntity latchedBody(ServerPlayer player, Draw draw) {
		return draw.body >= 0 && player.level().getEntity(draw.body) instanceof LivingEntity body ? body : null;
	}

	/** The tether lets go for the rest of the hold. */
	private static void letGo(ServerPlayer player, Draw draw) {
		draw.body = -1;
		retireCue(player);
	}

	/**
	 * A lingering Mortem hit of {@code amount} from {@code owner}: it lays no state and banks nothing (so the draw never
	 * fills the bank it drinks), and it reads as {@code owner}'s.
	 */
	private static void periodic(BloodManipulation owner, ServerPlayer player, LivingEntity body, float amount) {
		if (amount <= 0.0F || !ManipulationCombatHelper.canHarm(player, body)) return;
		SchoolHitContext hit = SchoolDamage.context(owner, player).child(SchoolHitContext.Kind.PERIODIC);
		ManipulationParticles.hurt(owner, body, SchoolDamage.attributed(player.serverLevel().damageSources().magic(), hit, player),
				amount);
	}

	/** Spends one pulse's share of {@code body}'s Necrosis bank (a fork's smaller share) and returns it. */
	private static float spendBank(LivingEntity body, boolean fork) {
		SchoolCombatState.Entry debt = necrosis(body);
		if (debt == null) return 0.0F;
		float spent = fork ? HungerDrawRules.forkBankSpent(debt.stored) : HungerDrawRules.bankSpent(debt.stored);
		if (spent <= 0.0F) return 0.0F;
		debt.stored -= spent;
		SchoolStates.data(body).changed();
		return spent;
	}

	/** Spends {@code body}'s whole Necrosis bank and returns it; the Necrosis itself stays. */
	private static float spendWholeBank(LivingEntity body) {
		SchoolCombatState.Entry debt = necrosis(body);
		if (debt == null || debt.stored <= 0.0F) return 0.0F;
		float spent = debt.stored;
		debt.stored = 0.0F;
		SchoolStates.data(body).changed();
		return spent;
	}

	/** The body's Necrosis meter, read only while it shows Necrosis, so a body outside school combat gains nothing. */
	@Nullable
	private static SchoolCombatState.Entry necrosis(LivingEntity body) {
		return SchoolStates.has(body, SchoolState.NECROSIS) ? SchoolStates.data(body).get(SchoolState.NECROSIS) : null;
	}

	/**
	 * The draw's keyed cue on the caster: {@code to} the drunk body, radius its afflictions (one root per mark), count
	 * the body's entity id. Refreshed each pulse; retired when the tether lets go.
	 */
	private static void drawCue(ServerPlayer player, LivingEntity body) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.HUNGER_DRAW, body.getBoundingBox().getCenter(),
				MortemAfflictions.count(body), HungerDrawRules.DRAW_CUE_TICKS, body.getId());
	}

	private static void retireCue(ServerPlayer player) {
		ManipulationVisuals.attached(player, ManipulationVisuals.Form.HUNGER_DRAW, 0.0D, 0, 0);
	}

	/** The wrench at the body: from the body to the Staff's head, radius the body's height, count execute or tear. */
	private static void wrenchCue(ServerPlayer player, LivingEntity body, int kind) {
		ManipulationVisuals.burst(player.serverLevel(), ManipulationVisuals.Form.HUNGER_WRENCH, body.getBoundingBox().getCenter(),
				ReapingCutStrike.head(player), body.getBbHeight(), HungerDrawRules.WRENCH_FRAY, kind);
	}

	@Nullable
	private static BloodManipulation form(java.util.function.Function<Forms, Supplier<? extends BloodManipulation>> which) {
		if (forms == null) return null;
		Supplier<? extends BloodManipulation> holder = which.apply(forms);
		return holder == null ? null : holder.get();
	}

	// ── Queries ──

	/** The entity id of the body {@code player}'s tether holds, or -1. For tests and the looks. */
	public static int latched(Player player) {
		Draw draw = DRAWS.get(player.getUUID());
		return draw == null ? -1 : draw.body;
	}

	/** Whether {@code player}'s running hold is the communion. */
	public static boolean communing(Player player) {
		Draw draw = DRAWS.get(player.getUUID());
		return draw != null && draw.communion;
	}

	/** Ticks {@code player}'s hold has run since it opened, or -1 with none. */
	public static int heldTicks(Player player) {
		Draw draw = DRAWS.get(player.getUUID());
		return draw == null ? -1 : draw.ticks;
	}

	// ── Session state ──

	public static void clearSessionState() {
		DRAWS.clear();
		TORN.clear();
	}

	public static void logout(Player player) {
		DRAWS.remove(player.getUUID());
		TORN.remove(player.getUUID());
	}
}
