package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationDiagnosticsSync;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The Staff's moveset as the Staff Cradle sets it (the owner's correction, 2026-11-27): the active Temper (one of the
 * eight, or none for plain blood) and, for each Temper, the heavy family whose kit fills {@code HEAVY}. Family variants
 * are chosen beside them ({@link FamilyEntries#choose}). The state lives on the player's known-manipulations attachment
 * (saved, copied on death, synced to the owner); only the Cradle's payload, with the Staff seated, sets it in play, so
 * the radial and the cycle key never change the moveset. {@link Moveset} reads it. Names no manipulation.
 */
public final class CradleMoveset {
	private CradleMoveset() {
	}

	/** What a Cradle request sets. The ordinal is the payload's byte. */
	public enum Op {
		/** The active Temper ({@code null} for plain blood). */
		TEMPER,
		/** The heavy family of a Temper ({@code ""} clears the choice; plain blood's whip, for Animus, chooses it). */
		HEAVY,
		/** Both at once: the Temper becomes active with the family as its heavy (a blank family sets the Temper only). */
		ACTIVATE;

		public static Op byId(int id) {
			return id >= 0 && id < values().length ? values()[id] : null;
		}
	}

	// ── Reading, both sides ──

	/** The active Temper set at the Cradle, or empty for plain blood. A weapon form's own Temper is not read here. */
	public static Optional<EnumBloodTemper> temper(Player player) {
		IKnownManipulations known = player == null ? null : HemoCapabilityAccess.getKnownManipulations(player);
		return known == null ? Optional.empty() : Optional.ofNullable(known.getMovesetTemper());
	}

	/** The heavy family chosen for {@code temper} as saved (blank when none), before any fallback. */
	public static String chosenHeavy(Player player, EnumBloodTemper temper) {
		IKnownManipulations known = player == null ? null : HemoCapabilityAccess.getKnownManipulations(player);
		return known == null ? "" : known.getMovesetHeavy(temper);
	}

	/**
	 * The heavy {@code temper} plays now: the chosen family, the first learned known family, or empty for plain blood's whip, as
	 * {@link Moveset#activeFamily} resolves it for the active Temper.
	 */
	public static Optional<BloodManipulation> heavy(Player player, EnumBloodTemper temper) {
		if (player == null || temper == null) return Optional.empty();
		List<String> candidates = Moveset.heavyFamilies(player, temper).stream().map(BloodManipulation::getName).toList();
		return CradleMovesetRules.heavy(chosenHeavy(player, temper), candidates,
				Moveset.plainWhip().map(BloodManipulation::getName).orElse(""), Moveset.choosesPlainWhip(temper))
				.map(ManipulationInit::getByName);
	}

	/**
	 * The known families of {@code temper} with a real choice of variant ({@link Moveset#choosesVariant}), heavy families
	 * and R-only families alike (the Avatar's stages), in the order the player learned them.
	 */
	public static List<BloodManipulation> variantFamilies(Player player, @Nullable EnumBloodTemper temper) {
		List<BloodManipulation> families = new ArrayList<>();
		IKnownManipulations known = player == null ? null : HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return families;
		for (BloodManipulation entry : known.getManipList()) {
			BloodManipulation registered = entry == null ? null : ManipulationInit.getByName(entry.getName());
			if (registered == null || families.contains(registered) || (temper != null && registered.getTend() != temper)) continue;
			if (Moveset.choosesVariant(registered.getName()) && Moveset.knows(player, registered)) families.add(registered);
		}
		return families;
	}

	// ── Refusals ──

	/** Why {@code familyId} may not be chosen as {@code temper}'s heavy, as a lang key, or empty when it may. */
	public static Optional<String> heavyRefusal(Player player, EnumBloodTemper temper, String familyId) {
		if (temper == null) return Optional.of("message.hemomancy.moveset.cradle.no_temper");
		BloodManipulation family = familyId == null || familyId.isBlank() ? null : ManipulationInit.getByName(familyId);
		List<String> candidates = Moveset.heavyFamilies(player, temper).stream().map(BloodManipulation::getName).toList();
		return CradleMovesetRules.refusal(familyId, candidates, Moveset.plainWhip().map(BloodManipulation::getName).orElse(""),
				Moveset.choosesPlainWhip(temper), Moveset.heavyFamily(family), family != null && family.getTend() == temper);
	}

	// ── Setting, server, from the Cradle's payload only ──

	/** Sets the active Temper ({@code null} for plain blood) and tells the player. Always allowed. */
	public static boolean chooseTemper(ServerPlayer player, @Nullable EnumBloodTemper temper) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known == null) return false;
		known.setMovesetTemper(temper);
		player.displayClientMessage(temper == null
				? Component.translatable("message.hemomancy.moveset.cradle.plain_blood_chosen")
				: Component.translatable("message.hemomancy.moveset.cradle.temper_chosen", BloodManipulation.temperName(temper)),
				true);
		return true;
	}

	/**
	 * Chooses {@code familyId} as {@code temper}'s heavy, or clears the choice for a blank id, when
	 * {@link #heavyRefusal} allows it; otherwise says why. Does not change the active Temper.
	 */
	public static boolean chooseHeavy(ServerPlayer player, EnumBloodTemper temper, String familyId) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		Optional<String> refused = heavyRefusal(player, temper, familyId);
		if (known == null || refused.isPresent()) {
			player.displayClientMessage(Component.translatable(refused.orElse("message.hemomancy.moveset.cradle.not_a_heavy"))
					.withStyle(ChatFormatting.RED), true);
			return false;
		}
		known.setMovesetHeavy(temper, familyId);
		BloodManipulation chosen = familyId == null || familyId.isBlank() ? null : ManipulationInit.getByName(familyId);
		player.displayClientMessage(chosen == null
				? Component.translatable("message.hemomancy.moveset.cradle.heavy_cleared", BloodManipulation.temperName(temper))
				: Component.translatable("message.hemomancy.moveset.cradle.heavy_chosen", BloodManipulation.temperName(temper),
						chosen.getDisplayName()).withStyle(ChatFormatting.GRAY), true);
		return true;
	}

	/** Server: one Cradle request, then the owner's resync when it changed anything. */
	public static boolean request(ServerPlayer player, Op op, @Nullable EnumBloodTemper temper, String familyId) {
		if (op == null) return false;
		boolean changed = switch (op) {
			case TEMPER -> chooseTemper(player, temper);
			case HEAVY -> chooseHeavy(player, temper, familyId);
			case ACTIVATE -> (familyId == null || familyId.isBlank() || chooseHeavy(player, temper, familyId))
					&& chooseTemper(player, temper);
		};
		if (changed) {
			KnownManipulationEvents.syncPlayerEvent(player);
			ManipulationDiagnosticsSync.sync(player);
		}
		return changed;
	}
}
