package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyDefinition;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFormDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A mastery family's members and its chosen variant (blood moveset, stage 3). Which form the family answers with in the
 * Staff's moveset is its chosen variant ({@link Moveset#variant}), chosen only at the Staff Cradle with the Staff seated
 * (the owner's correction, 2026-11-27). A form with an R cast of its own is equipped at the Reliquary as itself. Names
 * no manipulation.
 */
public final class FamilyEntries {

	private FamilyEntries() {
	}

	/** Whether {@code id} is a form of a mastery family (never its baseline). */
	public static boolean form(String id) {
		return id != null && ManipulationFamilyRegistry.form(id).isPresent();
	}

	/** Whether {@code id} heads a mastery family: the baseline its forms grow from. */
	public static boolean head(String id) {
		return id != null && ManipulationFamilyRegistry.family(id).filter(family -> family.baselineId().equals(id)).isPresent();
	}

	/** The forms of the family {@code baselineId} heads, in mastery order; empty when it heads none. */
	public static List<ManipulationFormDefinition> forms(String baselineId) {
		if (!head(baselineId)) return List.of();
		return ManipulationFamilyRegistry.family(baselineId).map(ManipulationFamilyDefinition::forms).orElse(List.of());
	}

	/**
	 * The members of the family {@code baselineId} past the baseline the player has, as ids: every form unlocked, in
	 * mastery order, then each known memory the baseline's kit offers as a choice of its own (the Hunger's communion).
	 * The Staff Cradle offers those that are real choices ({@link Moveset#isChoice}). Safe on both sides.
	 */
	public static List<String> fanMembers(IKnownManipulations known, String baselineId) {
		if (known == null || baselineId == null) return List.of();
		List<String> members = new ArrayList<>();
		for (ManipulationFormDefinition form : ManipulationFamilyRegistry.family(baselineId)
				.map(ManipulationFamilyDefinition::forms).orElse(List.of())) {
			if (available(known, form.id())) members.add(form.id());
		}
		BloodManipulation baseline = ManipulationInit.getByName(baselineId);
		for (String offer : baseline == null ? List.<String>of() : Moveset.offers(baseline)) {
			if (available(known, offer) && !members.contains(offer)) members.add(offer);
		}
		return members;
	}

	private static boolean available(IKnownManipulations known, String id) {
		BloodManipulation memory = ManipulationInit.getByName(id);
		// Known by name: the known map's keys are saved or synced copies, never the registered entry itself (C14).
		return memory != null && known.isManipulationAvailable(memory);
	}

	/**
	 * The registered memory whose kit the family {@code family} answers with now: its chosen variant's when that form
	 * has a kit of its own, else the family's own. A memory of no family answers as itself.
	 */
	public static BloodManipulation answeringEntry(Player player, BloodManipulation family) {
		if (family == null) return null;
		BloodManipulation registered = ManipulationInit.getByName(family.getName());
		if (registered == null) return family;
		String variant = Moveset.variant(player, registered.getName());
		if (variant != null && !variant.equals(registered.getName())) {
			BloodManipulation form = ManipulationInit.getByName(variant);
			if (form != null && form.getKit().isPresent()) return form;
		}
		return registered;
	}

	// ── Choosing the variant ──

	/**
	 * Why {@code formId} may not be chosen for the family {@code baselineId}, as a lang key, or empty when it may. A
	 * blank form, or the baseline itself, clears the choice and is always allowed for a known family. The form must be
	 * one of that family's and unlocked.
	 */
	public static Optional<String> refusal(IKnownManipulations known, String baselineId, String formId) {
		if (known == null || !head(baselineId)) return Optional.of("message.hemomancy.moveset.variant.not_a_family");
		BloodManipulation baseline = ManipulationInit.getByName(baselineId);
		if (baseline == null || !known.isManipulationAvailable(baseline)) {
			return Optional.of("message.hemomancy.moveset.variant.family_unknown");
		}
		if (formId == null || formId.isBlank() || formId.equals(baselineId)) return Optional.empty();
		// A memory the baseline's kit offers as a choice of its own (stage 3) is chosen as a form is.
		boolean offered = baseline.getKit().map(kit -> kit.offers().contains(formId)).orElse(false);
		if (!offered && (!form(formId) || !baselineId.equals(ManipulationFamilyRegistry.baselineId(formId)))) {
			return Optional.of("message.hemomancy.moveset.variant.not_a_form");
		}
		// A form that rides one of the family's gestures is no choice: it answers that gesture whatever is chosen.
		if (!Moveset.isChoice(baselineId, formId)) return Optional.of("message.hemomancy.moveset.variant.no_choice");
		BloodManipulation form = ManipulationInit.getByName(formId);
		if (form == null || !known.isManipulationAvailable(form)) {
			return Optional.of("message.hemomancy.moveset.variant.not_unlocked");
		}
		return Optional.empty();
	}

	/**
	 * Server, from the Staff Cradle with the Staff seated: chooses {@code formId} as the form the family {@code baselineId} answers with, or
	 * clears the choice for a blank form or the baseline, when {@link #refusal} allows it; otherwise says why. Syncs the
	 * owner. Returns whether the choice was taken.
	 */
	public static boolean choose(ServerPlayer player, String baselineId, String formId) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		Optional<String> refused = refusal(known, baselineId, formId);
		if (refused.isPresent()) {
			player.displayClientMessage(Component.translatable(refused.get()).withStyle(ChatFormatting.RED), true);
			return false;
		}
		boolean clears = formId == null || formId.isBlank() || formId.equals(baselineId);
		known.setFamilyVariant(baselineId, clears ? "" : formId);
		BloodManipulation answering = ManipulationInit.getByName(clears ? baselineId : formId);
		if (answering != null) {
			player.displayClientMessage(Component.translatable("message.hemomancy.moveset.variant.chosen",
					answering.getDisplayName()).withStyle(ChatFormatting.GRAY), true);
		}
		KnownManipulationEvents.syncPlayerEvent(player);
		return true;
	}
}
