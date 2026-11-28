package com.vincenthuto.hemomancy.common.manipulation.verb;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationEquipHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.PossessionWheelRules;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.CellHandFormHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGripPresence;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The verbs and the Staff's grips, picked on the radial's inner ring (weapon forms in the moveset, 2026-11-28: the verb
 * key Y is gone). A verb picked with the Living Staff (or its form) in hand opens the Staff's grip to channel it. Without
 * the Staff, a verb picked with an empty hand conjures its cell hand, the other verb turns the hand held, and the same
 * verb again dismisses it ({@link #choose}). The Living Staff's own slice moves the Staff through its grips
 * ({@link #pickStaff}). The Staff's open grip channels whichever verb is active.
 */
public final class VerbSelection {
	private VerbSelection() {
	}

	/**
	 * A verb picked on the inner ring: the plain verb, so the target decides (blood moveset, stage 2). The verb becomes
	 * active and the one selected memory is put down; the Staff's moveset, set at the Staff Cradle, stays. With the Staff
	 * in hand (a form out goes back to it first) the Staff opens to channel it. Without the Staff: an empty hand takes
	 * the verb's cell hand, the other verb's hand turns, and the same verb's hand is dismissed.
	 */
	public static void choose(ServerPlayer player, Verb verb) {
		if (!mayUse(player)) return;
		SculptingSessions.end(player, false);
		// A verb is the open grip's: a form out goes back to the Staff, and the Staff opens to channel it.
		if (Moveset.formOut(player)) LivingStaffWeaponFormHelper.restoreMainHand(player);
		if (Moveset.focused(player)) setGrip(player, StaffGrip.OPEN);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.setSelectedManip(BloodManipulation.BLANK);
		known.setSelectedMemoryRef(null);
		ItemStack held = player.getMainHandItem();
		if (!Moveset.focused(player) && CellHandFormHelper.isCellHandForm(held) && held.is(CellHandFormHelper.itemFor(verb))) {
			// The same verb again lets its hand go.
			ConjurationManip.dispelHeld(player);
			KnownManipulationEvents.syncPlayerEvent(player);
			return;
		}
		set(player, verb);
		player.displayClientMessage(Component.translatable("message.hemomancy.verb.switched",
				Component.translatable(verb.langKey())).withStyle(ChatFormatting.DARK_RED), true);
		if (player.getMainHandItem().isEmpty()) conjureHand(player);
	}

	/**
	 * The Living Staff's slice on the inner ring: with a form out, back to the Staff in the weapon grip; with the Staff
	 * open, the weapon grip; with the Staff in the weapon grip, the Staff is dismissed. Returns false when the Staff is
	 * not in hand, so the slice conjures it instead.
	 */
	public static boolean pickStaff(ServerPlayer player) {
		if (Moveset.formOut(player)) {
			SculptingSessions.end(player, false);
			MoveService.release(player);
			LivingStaffWeaponFormHelper.restoreMainHand(player);
			setGrip(player, StaffGrip.WEAPON);
			return true;
		}
		if (!Moveset.focused(player)) return false;
		if (Moveset.grip(player) == StaffGrip.OPEN) {
			setGrip(player, StaffGrip.WEAPON);
			return true;
		}
		SculptingSessions.end(player, false);
		MoveService.release(player);
		ItemStack beforeMain = player.getMainHandItem().copy();
		ItemStack beforeOff = player.getOffhandItem().copy();
		ConjurationManip.dispelHeld(player);
		LivingStaffWeaponFormHelper.syncMorph(player, beforeMain, beforeOff);
		return true;
	}

	private static boolean mayUse(ServerPlayer player) {
		if (PossessionWheelRules.refusesManipulation(HemoCapabilityAccess.isPossessing(player), false)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.possession.cannot_cast")
					.withStyle(ChatFormatting.DARK_GRAY), true);
			return false;
		}
		if (Paralysis.isParalyzed(player)
				|| UnstainedAccessRules.blocksKnownBloodPowerUse(HemoCapabilityAccess.getUnstainedProgress(player))) {
			return false;
		}
		if (!HemoCapabilityAccess.getBloodVolume(player).isActive()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.use_manip_key_packet.you_lack_the_skill_to_manifest")
					.withStyle(ChatFormatting.RED), true);
			return false;
		}
		return true;
	}

	/**
	 * Holds the Staff in {@code grip} (blood moveset, stage 1); nothing changes when it already is. Whatever the old grip
	 * was running ends: a held Sculpting's session and the movement key's line; a held use lets go on its next tick, on
	 * each side, once the grips disagree ({@code LivingStaffItem.onUseTick}).
	 */
	public static StaffGrip setGrip(ServerPlayer player, StaffGrip grip) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known.getStaffGrip() == grip) return grip;
		SculptingSessions.end(player, false);
		MoveService.release(player);
		known.setStaffGrip(grip);
		KnownManipulationEvents.syncPlayerEvent(player);
		StaffGripPresence.changed(player);
		player.displayClientMessage(Component.translatable("message.hemomancy.moveset.grip_switched",
				Component.translatable(grip.langKey())).withStyle(ChatFormatting.DARK_RED), true);
		return grip;
	}

	/** Makes {@code verb} active (a held cell hand follows) and tells the owner's client. */
	public static void set(ServerPlayer player, Verb verb) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known.getActiveVerb() != verb) SculptingSessions.end(player, false);
		known.setActiveVerb(verb);
		CellHandFormHelper.applyVerb(player, verb);
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	/**
	 * Conjures the active verb's cell hand into the empty main hand through that verb's own conjuration (its price,
	 * cooldown and gates). Refuses with a line when the verb is not yet known.
	 */
	public static boolean conjureHand(ServerPlayer player) {
		Verb verb = VerbChannel.activeVerb(player);
		String name = verb == Verb.ABSORB ? ManipulationEquipHelper.BLOOD_ABSORPTION : ManipulationEquipHelper.BLOOD_PROJECTION;
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		boolean knows = known.getManipList().stream().anyMatch(manip -> manip != null && name.equals(manip.getName()));
		BloodManipulation conjuration = ManipulationInit.getByName(name);
		if (!knows || conjuration == null) {
			player.displayClientMessage(Component.translatable("message.hemomancy.verb.unknown",
					Component.translatable(verb.langKey())).withStyle(ChatFormatting.RED), true);
			return false;
		}
		ItemStack beforeMain = player.getMainHandItem().copy();
		ItemStack beforeOff = player.getOffhandItem().copy();
		boolean cast = conjuration.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(), 0.0F);
		LivingStaffWeaponFormHelper.syncMorph(player, beforeMain, beforeOff);
		return cast && CellHandFormHelper.isCellHandForm(player.getMainHandItem());
	}
}
