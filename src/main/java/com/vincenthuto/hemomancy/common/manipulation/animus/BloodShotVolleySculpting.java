package com.vincenthuto.hemomancy.common.manipulation.animus;

import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.HeldSkills;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * The Blood Shot family's heavy in the Staff's weapon grip (blood moveset, stage 1): one loadout entry brings every
 * unlocked form. Holding the right click charges and pays nothing; letting go fires the shot (Guided once that form is
 * unlocked) or, held to full charge with the Mortar unlocked and ready, lobs the Hematic Mortar. The attack button
 * during the hold raises the Sanguine Halo once it is unlocked. Each form is cast through its own registry entry's cast
 * path ({@code tryPerformAction}), so its price, cooldown, Temper and practice are its own.
 *
 * <p>It names its forms only through {@link Forms}, set from {@code ManipulationInit}. Each caster's charge is a
 * session map cleared through {@code TransientServerStateEvents}.
 */
public final class BloodShotVolleySculpting implements VerbSculpting {
	/** The family's four registry entries: the plain shot, and the Guided, Mortar and Halo forms. */
	public record Forms(Supplier<? extends BloodManipulation> shot, Supplier<? extends BloodManipulation> guided,
			Supplier<? extends BloodManipulation> mortar, Supplier<? extends BloodManipulation> halo) {
	}

	private static Forms forms;
	/** Ticks each caster has charged, from the hold's first paid pulse. */
	private static final Map<UUID, Integer> CHARGES = new HashMap<>();

	/** Names the family's forms; called once, from {@code ManipulationInit}. */
	public static void forms(Forms set) {
		forms = set;
	}

	@Override
	public Set<VerbTargetKind> wants() {
		return EnumSet.of(VerbTargetKind.CREATURE, VerbTargetKind.BLOCK, VerbTargetKind.AIR);
	}

	/** It fires along the look whatever is aimed at; the weapon grip pours nothing, so no block is taken from a verb. */
	@Override
	public boolean claims(Player player, VerbTarget target) {
		return true;
	}

	/** The charge is free; the shot that leaves on release is paid by its own form. */
	@Override
	public double bloodPerPulse() {
		return 0.0D;
	}

	/** Every tick, so a press soon after the last shot still opens at once and a quick release always fires. */
	@Override
	public int cadence() {
		return BloodShotVolleyRules.CHARGE_CADENCE;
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
	public OptionalDouble movement(Player player) {
		return HeldSkills.pace(player, BloodShotVolleyRules.PACE);
	}

	@Override
	public boolean takesAccent() {
		return true;
	}

	@Override
	public void begin(ServerPlayer player, VerbTarget target) {
		CHARGES.put(player.getUUID(), 0);
	}

	@Override
	public void hold(ServerPlayer player, VerbTarget aimed) {
		Integer before = CHARGES.get(player.getUUID());
		if (before == null) return;
		int ticks = before + 1;
		CHARGES.put(player.getUUID(), ticks);
		// The Mortar sets with a sound, so the hand knows when a release will lob it.
		BloodManipulation mortar = form(Forms::mortar);
		if (mortar != null && mortarReady(player, mortar)
				&& BloodShotVolleyRules.fullyCharged(ticks, mortar.getRequiredChargeTicks())
				&& !BloodShotVolleyRules.fullyCharged(before, mortar.getRequiredChargeTicks())) {
			player.level().playSound(null, player.blockPosition(), SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.PLAYERS, 0.8F, 0.6F);
		}
	}

	@Override
	public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
	}

	/** The Sanguine Halo, through its own cast, once it is unlocked. */
	@Override
	public boolean accent(ServerPlayer player) {
		BloodManipulation halo = form(Forms::halo);
		if (halo == null || !Moveset.knows(player, halo)) return false;
		return halo.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
	}

	/**
	 * The release fires. Only a real release counts: the Staff still in the main hand in the weapon grip and the caster
	 * alive, so a hold ended by a hotbar swap, a grip flip, a planted Staff or death fires nothing.
	 */
	@Override
	public void end(ServerPlayer player, boolean released) {
		Integer ticks = CHARGES.remove(player.getUUID());
		if (ticks == null || !released || !player.isAlive() || !Moveset.weaponGrip(player)) return;
		BloodManipulation guided = form(Forms::guided);
		BloodManipulation mortar = form(Forms::mortar);
		int mortarCharge = mortar == null ? BloodShotVolleyRules.MORTAR_CHARGE_TICKS : mortar.getRequiredChargeTicks();
		BloodShotVolleyRules.Shot shot = BloodShotVolleyRules.onRelease(ticks,
				guided != null && Moveset.knows(player, guided), mortar != null && mortarReady(player, mortar), mortarCharge);
		BloodManipulation chosen = switch (shot) {
			case MORTAR -> mortar;
			case GUIDED -> guided;
			case PLAIN -> form(Forms::shot);
		};
		if (chosen == null) return;
		float charge = shot == BloodShotVolleyRules.Shot.MORTAR ? mortarCharge : 0.0F;
		chosen.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), charge);
	}

	/** The Mortar answers a full charge only when it is unlocked and off cooldown; otherwise the release is the quick shot. */
	private static boolean mortarReady(Player player, BloodManipulation mortar) {
		return Moveset.knows(player, mortar) && !mortar.isOnCooldown(player);
	}

	private static BloodManipulation form(java.util.function.Function<Forms, Supplier<? extends BloodManipulation>> which) {
		if (forms == null) return null;
		Supplier<? extends BloodManipulation> holder = which.apply(forms);
		return holder == null ? null : holder.get();
	}

	/** Ticks {@code player} has charged, or 0 with no charge in hand. */
	public static int chargedTicks(Player player) {
		return CHARGES.getOrDefault(player.getUUID(), 0);
	}

	public static void clearSessionState() {
		CHARGES.clear();
	}

	public static void logout(Player player) {
		CHARGES.remove(player.getUUID());
	}
}
