package com.vincenthuto.hemomancy.common.manipulation.tenebris;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationCombatHelper;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The Rend, Umbral Rend's family in the Staff's weapon grip (blood moveset, stage 3): one loadout entry brings Umbral
 * Rend and, once it is unlocked, Eclipse Well. The hold is free. Let go inside the quick window and Umbral Rend opens every
 * Obscured body in front; held on, the seam stitches the Obscured body nearest the aim, one at a time, and the release
 * rends them all, the stitched ones harder. Held on with the Well available, the stitches let go and the Well gathers at
 * the aim: a release casts it part charged, or full. With a well of one's own standing, the attack button lapses it now.
 * Each form is cast through its own entry ({@code tryPerformAction}), so its price, cooldown, Temper and practice are its
 * own. The thresholds are {@link UmbralRendFamilyRules}.
 *
 * <p>It names its forms only through {@link Forms}, set from {@code ManipulationInit}. Each caster's hold (its ticks, the
 * stitched bodies, whether the accent spent it) is a session map cleared through {@code TransientServerStateEvents}.
 */
public final class UmbralRendFamilySculpting implements VerbSculpting {
	/** The family's two registry entries: the baseline Rend and the Well form. */
	public record Forms(Supplier<? extends BloodManipulation> rend, Supplier<? extends BloodManipulation> well) {
	}

	private static Forms forms;
	private static final Map<UUID, Hold> HOLDS = new HashMap<>();

	/** One caster's hold. */
	private static final class Hold {
		int ticks;
		final List<Integer> seamed = new ArrayList<>();
		/** The accent lapsed a well this hold: the release casts nothing. */
		boolean spent;
		boolean charging;
	}

	/** Names the family's forms; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	/** It works along the look whatever is aimed at; the weapon grip pours nothing. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/** The hold is free; what leaves on release is paid by its own form. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** Every tick, so a press soon after another pulse still opens at once and a quick release always rends. */
	@Override
	public int cadence() {
		return 1;
	}

	/** The opening is free and works nothing: a quick release is never lost to another Sculpting's pacing. */
	@Override
	public boolean opensAtOnce(ServerPlayer player) {
		return true;
	}

	@Override
	public boolean holdsChannel() {
		return true;
	}

	@Override
	public boolean drawsOwnStream() {
		return true;
	}

	@Override
	public boolean presentsCast() {
		return false;
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	/** The seam's pace, and the Well's slower one once its charge takes over. Read from the hold both sides record. */
	@Override
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, UmbralRendFamilyRules.pace(Math.max(0, MovesetHolds.heldTicks(player)),
				wellAvailable(player)));
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		HOLDS.put(player.getUUID(), new Hold());
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null || hold.spent) return;
		hold.ticks++;
		boolean well = wellAvailable(player);
		UmbralRendFamilyRules.Phase phase = UmbralRendFamilyRules.phase(hold.ticks, well);
		if (phase == UmbralRendFamilyRules.Phase.WELL) {
			if (!hold.charging) {
				// The Well's charge takes over: the seam's stitches are let go.
				letGo(player, hold);
				hold.charging = true;
			}
			if (hold.ticks == UmbralRendFamilyRules.WELL_FROM || hold.ticks % UmbralRendFamilyRules.CUE_REFRESH == 0) {
				ManipulationVisuals.attached(player, ManipulationVisuals.Form.WELL_CHARGE, wellPoint(player),
						UmbralRendFamilyRules.wellProgress(hold.ticks), UmbralRendFamilyRules.CUE_TICKS, UmbralRendFamilyRules.WELL_CUE_COUNT);
			}
			return;
		}
		if (UmbralRendFamilyRules.stitchDue(hold.ticks, hold.seamed.size(), well)) {
			LivingEntity next = nearestToAim(player, hold);
			if (next != null) {
				hold.seamed.add(next.getId());
				stitch(player, next, hold.seamed.size());
			}
		} else if (hold.ticks % UmbralRendFamilyRules.CUE_REFRESH == 0) {
			for (int i = 0; i < hold.seamed.size(); i++) {
				Entity body = player.level().getEntity(hold.seamed.get(i));
				if (body instanceof LivingEntity living && living.isAlive()) stitch(player, living, i + 1);
			}
		}
	}

	/** With a well of one's own standing, the attack button lapses it now; the release after casts nothing. */
	@Override
	public boolean accent(ServerPlayer player) {
		Hold hold = HOLDS.get(player.getUUID());
		if (hold == null || !ManipulationReactiveEvents.lapseEclipseWell(player)) return false;
		hold.spent = true;
		letGo(player, hold);
		return true;
	}

	/**
	 * The release casts. Only a real release counts: the Staff still in the main hand in the weapon grip and the caster
	 * alive, so a hold ended by a hotbar swap, a grip flip or death casts nothing.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Hold hold = HOLDS.remove(player.getUUID());
		if (hold == null) return;
		letGo(player, hold);
		if (hold.spent || !released || !player.isAlive() || !Moveset.weaponGrip(player)) return;
		boolean well = wellAvailable(player);
		UmbralRendFamilyRules.Release release = UmbralRendFamilyRules.release(hold.ticks, well, hold.seamed.size());
		switch (release) {
			case WELL_PARTIAL, WELL_FULL -> {
				BloodManipulation form = form(Forms::well);
				if (form != null) form.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(),
						UmbralRendFamilyRules.wellCharge(hold.ticks));
			}
			case SEAMED_REND -> {
				BloodManipulation rend = form(Forms::rend);
				if (rend != null) UmbralRendManip.castSeamed(rend, player, new HashSet<>(hold.seamed));
			}
			case REND -> {
				BloodManipulation rend = form(Forms::rend);
				if (rend != null) rend.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
			}
		}
	}

	// ── The seam ──

	/**
	 * The Obscured body nearest the aim that the caster may harm and sees, within the Rend's reach and inside
	 * {@link UmbralRendFamilyRules#SEAM_DOT} of the look, not stitched yet; null with none.
	 */
	@Nullable
	private static LivingEntity nearestToAim(ServerPlayer player, Hold hold) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle().normalize();
		LivingEntity best = null;
		double bestDot = UmbralRendFamilyRules.SEAM_DOT;
		for (LivingEntity body : ManipulationCombatHelper.hostileTargets(player, player.level(), UmbralRendManip.RANGE)) {
			if (hold.seamed.contains(body.getId()) || !SchoolStates.has(body, SchoolState.OBSCURED)) continue;
			Vec3 to = body.getEyePosition().subtract(eye);
			double distance = to.length();
			if (distance < 1.0E-3D || distance > UmbralRendManip.RANGE) continue;
			double dot = look.dot(to.scale(1.0D / distance));
			if (dot < bestDot || !ManipulationCombatHelper.visible(player, body)) continue;
			best = body;
			bestDot = dot;
		}
		return best;
	}

	/** A stitch from the hand to {@code body}: the Rend's own form, keyed to the body; count the stitch's order. */
	private static void stitch(ServerPlayer player, LivingEntity body, int order) {
		ManipulationVisuals.attached(body, ManipulationVisuals.Form.UMBRAL_REND, player.getEyePosition(),
				body.getBbHeight() * 0.55D, UmbralRendFamilyRules.CUE_TICKS, order);
	}

	/** The seam's stitches and the Well's charge are let go: their cues retire. */
	private static void letGo(ServerPlayer player, Hold hold) {
		if (player.level() instanceof ServerLevel level) {
			for (int id : hold.seamed) {
				Entity body = level.getEntity(id);
				if (body != null) ManipulationVisuals.attached(body, ManipulationVisuals.Form.UMBRAL_REND, 0.0D, 0, 0);
			}
		}
		if (hold.charging) ManipulationVisuals.attached(player, ManipulationVisuals.Form.WELL_CHARGE, 0.0D, 0, 0);
		if (hold.charging || hold.spent) hold.seamed.clear();
	}

	/** Where the Well gathers: twelve blocks along the aim, short of what it meets. */
	private static Vec3 wellPoint(ServerPlayer player) {
		return ManipulationCombatHelper.clipToGeometry(player,
				player.getEyePosition().add(player.getLookAngle().scale(UmbralRendFamilyRules.WELL_REACH)));
	}

	// ── The forms ──

	/** Whether the Well answers this hold: unlocked (Rend at its level) and off its cooldown. */
	private static boolean wellAvailable(Player player) {
		BloodManipulation well = form(Forms::well);
		return well != null && Moveset.knows(player, well) && !well.isOnCooldown(player);
	}

	private static BloodManipulation form(Function<Forms, Supplier<? extends BloodManipulation>> which) {
		if (forms == null) return null;
		Supplier<? extends BloodManipulation> holder = which.apply(forms);
		return holder == null ? null : holder.get();
	}

	/** Ticks {@code player} has held the Rend, or 0 with no hold. */
	public static int heldTicks(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? 0 : hold.ticks;
	}

	/** The bodies {@code player}'s seam has stitched, by entity id, in order. */
	public static List<Integer> seamed(Player player) {
		Hold hold = HOLDS.get(player.getUUID());
		return hold == null ? List.of() : List.copyOf(hold.seamed);
	}

	public static void clearSessionState() {
		HOLDS.clear();
	}

	public static void logout(Player player) {
		HOLDS.remove(player.getUUID());
	}
}
