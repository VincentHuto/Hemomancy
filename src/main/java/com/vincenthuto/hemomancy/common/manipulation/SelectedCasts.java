package com.vincenthuto.hemomancy.common.manipulation;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.PossessionWheelRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemoryEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.init.SkillPointInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.animation.CastingAnimationManager;
import com.vincenthuto.hemomancy.common.manipulation.animus.AvatarManifestationManager;
import com.vincenthuto.hemomancy.common.manipulation.animus.SummonAvatarManip;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSelection;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * R casts the one selected memory (the owner's correction, 2026-11-27): the entry selected on the radial or with the
 * cycle key, whatever is in hand, so an ordeal wave can be fought with the Staff planted. Quick, charged, continuous and
 * passive casts and Thelemic memories (sneak + R arms overexertion) each work on R alone; the Staff's weapon forms are
 * never selected (G flicks them, {@code FormFlick}). A selection-only tool memory has nothing to cast: selected, it gives the
 * open grip's verbs its Sculpting. Also the casts a selection makes at once: Conjure Staff picked on the radial, and
 * Quick Caster's cast on select. {@code UseManipKeyPacket} decodes, guards and paces a key press, then calls
 * {@link #use}. Nothing here touches the Staff's moveset.
 */
public final class SelectedCasts {
	private SelectedCasts() {
	}

	/** What an R press asks of the selected memory. The ordinal is the payload's byte. */
	public enum Action {
		CAST,
		START_CONTINUOUS,
		STOP_CONTINUOUS;

		public static Action byId(int id) {
			return id >= 0 && id < values().length ? values()[id] : CAST;
		}
	}

	/** One press of R: {@code action} on the selected memory, with the charge the client held. */
	public static void use(ServerPlayer player, Action action, float chargeTicks) {
		try {
			if (PossessionWheelRules.refusesManipulation(HemoCapabilityAccess.isPossessing(player),
					action == Action.STOP_CONTINUOUS)) {
				player.displayClientMessage(Component.translatable("message.hemomancy.possession.cannot_cast")
						.withStyle(ChatFormatting.DARK_GRAY), true);
				return;
			}
			boolean bloodPowersBlocked = UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player));
			if (action == Action.STOP_CONTINUOUS) {
				ManipulationChannelManager.stop(player, true);
				return;
			}
			if (Paralysis.isParalyzed(player)) return;
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			MemorySlotRef selected = known == null ? null : known.getSelectedMemoryRef();
			// Nothing selected, or a selection with nothing to cast (a selection-only tool), does nothing.
			if (selected == null || selected.id().isEmpty() || !ReliquaryPool.castsOnR(selected)) return;
			if (!known.isMemoryEquipped(selected)) {
				player.displayClientMessage(Component.translatable(
						"message.hemomancy.use_manip_key_packet.that_manipulation_is_unequipped").withStyle(ChatFormatting.RED), true);
				return;
			}
			if (selected.kind() == MemoryEntryKind.THELEMIC_MEMORY) {
				if (action != Action.CAST || bloodPowersBlocked) return;
				thelemicMemoryUse(player, known, selected, player.isShiftKeyDown());
				return;
			}
			BloodManipulation manip = ManipulationInit.getByName(selected.id());
			// A family form selected before it was unlocked: R does nothing until it is.
			if (manip == null || !known.isManipulationAvailable(manip)) return;
			float pTic = chargeTicks;

			if (action == Action.START_CONTINUOUS) {
				if (!bloodPowersBlocked && manip.getType() == EnumManipulationType.CONTINUOUS) {
					ManipulationChannelManager.start(player, manip);
				}
				return;
			}
			if (manip.getType() == EnumManipulationType.PASSIVE) {
				if (manip instanceof SummonAvatarManip avatar) {
					// R dismisses whatever stage is manifest; blocked blood powers may still dismiss (stage 3).
					if (bloodPowersBlocked && known.getActiveAvatarForm().isBlank()) return;
					boolean wasSelected = !known.getActiveAvatarForm().isBlank();
					boolean active = AvatarManifestationManager.toggle(player, avatar);
					if (active || wasSelected) {
						CastingAnimationManager.passive(player, manip, active);
						player.displayClientMessage(Component.translatable(active ? "message.hemomancy.use_manip_key_packet.manifested"
								: "message.hemomancy.use_manip_key_packet.dismissed", manip.getName().replace('_', ' '))
								.withStyle(active ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
					}
					return;
				}
				if (bloodPowersBlocked && !known.isPassiveActive(manip.getName())) return;
				boolean active = known.togglePassive(manip.getName());
				CastingAnimationManager.passive(player, manip, active);
				player.displayClientMessage(Component.translatable(active ? "message.hemomancy.use_manip_key_packet.enabled"
						: "message.hemomancy.use_manip_key_packet.disabled", manip.getName().replace('_', ' '))
						.withStyle(active ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
				return;
			}
			if (bloodPowersBlocked) return;
			IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
			if (!volume.isActive()) {
				player.displayClientMessage(Component.translatable("message.hemomancy.use_manip_key_packet.you_lack_the_skill_to_manifest").withStyle(ChatFormatting.RED), true);
				return;
			}
			if (manip.getType() == EnumManipulationType.CONTINUOUS) return;
			// The client's charge is only a claim; credit no more than the hold the server watched.
			if (manip.getType() == EnumManipulationType.CHARGED) {
				// No observed key-down: typically a repeat CAST sent after a full-charge release but before the
				// cooldown packet resets the client. Refuse quietly rather than flash a "requires a full charge" message.
				if (!ManipulationChargeClock.hasStart(player, manip)) return;
				pTic = ManipulationChargeClock.clamp(player, manip, pTic);
			}
			ItemStack mainStack = player.getMainHandItem();
			if (manip instanceof ConjurationManip) {
				conjure(player, manip, pTic);
			} else {
				// All other manipulation types — just perform
				manip.performAction(player, player.level(), mainStack,
						player.blockPosition(), pTic);
			}
		} finally {
			if (action == Action.CAST) CastingAnimationManager.finishChargeAttempt(player);
		}
	}

	/**
	 * A conjuration's cast: into an empty main hand it conjures; with something held it dispels that, or says the hand
	 * must be empty. From R, or from picking Conjure Staff on the radial's inner band.
	 */
	static void conjure(ServerPlayer player, BloodManipulation manip, float pTic) {
		ItemStack mainStack = player.getMainHandItem();
		ItemStack beforeMain = mainStack.copy();
		ItemStack beforeOff = player.getOffhandItem().copy();
		if (!mainStack.isEmpty()) {
			if (!ConjurationManip.dispelHeld(player)) {
				player.displayClientMessage(
						Component.translatable("message.hemomancy.use_manip_key_packet.conjuration_requires_an_empty_hand").withStyle(ChatFormatting.RED),
						true);
			}
		} else {
			manip.performAction(player, player.level(), mainStack, player.blockPosition(), pTic);
		}
		LivingStaffWeaponFormHelper.syncMorph(player, beforeMain, beforeOff);
	}

	/**
	 * The Living Staff picked on the radial's inner band (weapon forms in the moveset, 2026-11-28), behind the same
	 * refusals as R: a form out goes back to the Staff in the weapon grip, the open grip becomes the weapon grip, the
	 * weapon grip dismisses the Staff ({@link VerbSelection#pickStaff}); with no Staff in hand it is conjured, a cell hand
	 * held first let go so the Staff takes its place.
	 */
	static void conjureFromRing(ServerPlayer player, BloodManipulation manip) {
		if (Paralysis.isParalyzed(player)) return;
		if (PossessionWheelRules.refusesManipulation(HemoCapabilityAccess.isPossessing(player), false)) return;
		if (UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))
				|| !HemoCapabilityAccess.getBloodVolume(player).isActive()) return;
		if (VerbSelection.pickStaff(player)) return;
		try {
			if (CellHandFormHelper.isCellHandForm(player.getMainHandItem())) {
				ItemStack beforeMain = player.getMainHandItem().copy();
				ItemStack beforeOff = player.getOffhandItem().copy();
				SculptingSessions.end(player, false);
				ConjurationManip.dispelHeld(player);
				LivingStaffWeaponFormHelper.syncMorph(player, beforeMain, beforeOff);
			}
			conjure(player, manip, 0.0F);
		} finally {
			CastingAnimationManager.finishChargeAttempt(player);
		}
	}

	/**
	 * Quick Caster: casts a just-selected QUICK manipulation through the same server path as R.
	 * Anything the rules exclude, or a paralysed, Unstained-blocked or inactive caster, is left selected without
	 * feedback.
	 */
	public static void castOnSelect(ServerPlayer player, BloodManipulation selected) {
		BloodManipulation manip = selected == null ? null : ManipulationInit.getByName(selected.getName());
		if (manip == null) return;
		boolean enabled = SkillPointHelper.isTechniqueEnabled(player, SkillPointInit.skill_quick_caster);
		if (!QuickCasterRules.shouldCastOnSelect(enabled, manip.getType(),
				LivingStaffWeaponFormRules.isStaffWeaponFormManip(manip.getName()), manip instanceof ConjurationManip,
				manip.isOnCooldown(player))) return;
		if (Paralysis.isParalyzed(player)) return;
		if (PossessionWheelRules.refusesManipulation(HemoCapabilityAccess.isPossessing(player), false)) return;
		boolean bloodPowersBlocked = UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player));
		if (bloodPowersBlocked || !HemoCapabilityAccess.getBloodVolume(player).isActive())
			return;
		try {
			manip.performAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0);
		} finally {
			CastingAnimationManager.finishChargeAttempt(player);
		}
	}

	/**
	 * A selected Thelemic memory: R switches it on, and a second press off. Sneak + R while it is on arms overexertion
	 * instead, and a press while armed switches it off.
	 */
	private static void thelemicMemoryUse(ServerPlayer player, IKnownManipulations known, MemorySlotRef selected,
			boolean sneaking) {
		ThelemicMemory memory = selected.thelemicMemory().orElse(null);
		if (memory == null || !known.isMemoryEquipped(selected)) return;
		var state = HemoCapabilityAccess.thelemicMemory(player);
		long now = player.level().getGameTime();
		if (state.isEnabled(memory)) {
			if (sneaking && !state.isOverexertionArmed(memory, now)) {
				state.armOverexertion(memory, now);
				ThelemicMemoryEvents.sync(player);
				player.displayClientMessage(Component.translatable(
						"message.hemomancy.thelemic_memory.overexertion_armed").withStyle(ChatFormatting.RED), true);
				return;
			}
			state.deactivate(memory);
			ThelemicMemoryEvents.sync(player);
			return;
		}
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		boolean dead = VascularSystemEvents.isSectionDead(player, memory.section());
		if (volume == null || !volume.isActive() || dead || !state.activate(memory)) {
			player.displayClientMessage(Component.translatable(
					"message.hemomancy.thelemic_memory.activation_failed").withStyle(ChatFormatting.RED), true);
			return;
		}
		ThelemicMemoryEvents.sync(player);
	}
}
