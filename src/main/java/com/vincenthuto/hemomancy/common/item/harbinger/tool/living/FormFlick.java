package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodAccounting;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodFlowContribution.Category;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.possession.PossessionWheelRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperCharge;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedAccessRules;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.Paralysis;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGripPresence;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteStaffEscrow;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The flick (weapon forms in the moveset, 2026-11-28): G with the Living Staff in hand, in either grip, flicks out the
 * weapon form of the Temper set at the Staff Cradle, once that form is learned; G with the form out flicks back to the
 * Staff in the weapon grip. A fitting that overrides the form (the Whalesong Scrimshaw's Living Harpoon, 2026-12-10)
 * is asked first: its form comes out with any Temper or none. A flick out costs {@link FormFlickRules#price} blood and one Temper of the form's school
 * under the shared dry rule; flicking back is free; two flicks are {@link FormFlickRules#LOCKOUT_TICKS} apart.
 * {@code FormFlickPacket} decodes, guards and paces the press and calls {@link #press}.
 *
 * <p>When each player last flicked is a session map on the server, cleared through {@code TransientServerStateEvents};
 * the owner's client keeps its own guess of its last flick for the HUD's lockout sweep.
 */
public final class FormFlick {
	private static final BloodAccounting.Source FLICK = BloodAccounting.Source.of("living_staff_flick", Category.TOOL, false);
	private static final Map<UUID, Long> LAST_FLICK = new HashMap<>();
	/** The owner's client's guess of its own last flick, for the HUD: the game tick, or MIN_VALUE for none. */
	private static long clientLastFlick = Long.MIN_VALUE;

	private FormFlick() {
	}

	/**
	 * The form G would flick out for {@code player} now: the one the held Staff's fitting gives, else the Cradle Temper's,
	 * learned or not; null for none.
	 */
	@Nullable
	public static BloodManipulation formFor(Player player) {
		String override = override(player);
		if (override != null) return ManipulationInit.getByName(override);
		return FormFlickRules.formFor(Moveset.cradleTemper(player).orElse(null))
				.map(form -> ManipulationInit.getByName(form.manipulation())).orElse(null);
	}

	/** The form the fitting on the Staff (or the form) in the main hand gives in place of the Cradle Temper's; else null. */
	@Nullable
	public static String override(Player player) {
		return player == null ? null : LivingStaffFittingHelper.formOverride(player.getMainHandItem());
	}

	/** What G would do now, decided from this side's own state. */
	public static FormFlickRules.Decision decide(Player player) {
		boolean server = player instanceof ServerPlayer;
		boolean planted = server && CardinalRiteStaffEscrow.isPlanted((ServerPlayer) player);
		boolean seated = server && LivingStaffCustody.seated((ServerPlayer) player);
		EnumBloodTemper temper = Moveset.cradleTemper(player).orElse(null);
		BloodManipulation form = formFor(player);
		return FormFlickRules.decide(Moveset.focused(player), Moveset.formOut(player), planted, seated,
				sinceLast(player), temper, form != null && Moveset.knows(player, form), override(player));
	}

	/**
	 * Whether G answers now, and why not, for the moveset HUD (the fallback-visibility readiness): ready when G would
	 * flick either way; the lockout swept as a cooldown. Safe on both sides; changes nothing.
	 */
	public static MoveReadiness readiness(Player player) {
		if (player == null || Moveset.onlooker(player)) return MoveReadiness.READY;
		FormFlickRules.Decision decision = decide(player);
		if (decision.outcome() != FormFlickRules.Outcome.REFUSED) return MoveReadiness.READY;
		if (FormFlickRules.LOCKED.equals(decision.reason())) {
			return MoveReadiness.cooling(FormFlickRules.LOCKED, decision.lockoutLeft(), FormFlickRules.LOCKOUT_TICKS);
		}
		return MoveReadiness.not(decision.reason());
	}

	/** The blood a flick out costs {@code player} now, before the dry rule. */
	public static double price(Player player) {
		return SkillPointHelper.getLivingStaffFlickCost(player);
	}

	/**
	 * One G press: flicks the Cradle Temper's form out, or a form back to the Staff, or says in one action-bar line why
	 * not. Returns whether the hand changed.
	 */
	public static boolean press(ServerPlayer player) {
		if (!mayUse(player)) return false;
		FormFlickRules.Decision decision = decide(player);
		switch (decision.outcome()) {
			case BACK -> {
				return back(player);
			}
			case OUT -> {
				return out(player, decision.form());
			}
			default -> {
				if (!FormFlickRules.NO_STAFF.equals(decision.reason())) {
					player.displayClientMessage(Component.translatable("message.hemomancy.form_flick.refused",
							Component.translatable(MoveReadiness.KEY_PREFIX + decision.reason())).withStyle(ChatFormatting.DARK_GRAY), true);
				}
				return false;
			}
		}
	}

	/** The owner's client stamps its own guess of a flick it just asked for, so the HUD sweeps the lockout. */
	public static void predictPress(Player localPlayer) {
		if (localPlayer == null) return;
		FormFlickRules.Outcome outcome = decide(localPlayer).outcome();
		if (outcome != FormFlickRules.Outcome.REFUSED) clientLastFlick = localPlayer.level().getGameTime();
	}

	private static boolean out(ServerPlayer player, String formName) {
		BloodManipulation form = ManipulationInit.getByName(formName);
		if (form == null) return false;
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		// A fitting's form is a plain weapon and burns no Temper (the owner, 2026-12-11); its blood price is the same.
		EnumBloodTemper school = LivingStaffWeaponFormRules.isFittingForm(formName) ? null : form.getTend();
		TemperCharge.Charge temper = school == null ? null
				: TemperCharge.plan(player, school, TemperRules.Kind.CAST, FormFlickRules.FLICK_TEMPER);
		double cost = price(player) * (temper == null ? 1.0D : temper.costMultiplier());
		if (volume.getBloodVolume() < cost) {
			player.displayClientMessage(Component.translatable(
					"message.hemomancy.living_staff_weapon_form_helper.not_enough_blood_to_reshape_the").withStyle(ChatFormatting.RED), true);
			return false;
		}
		endHeld(player);
		if (!LivingStaffWeaponFormHelper.takeForm(player, formName)) return false;
		BloodAccounting.pay(player, cost, FLICK);
		TemperCharge.commit(player, temper);
		weaponGrip(player);
		stamp(player);
		return true;
	}

	private static boolean back(ServerPlayer player) {
		endHeld(player);
		if (!LivingStaffWeaponFormHelper.restoreMainHand(player)) return false;
		weaponGrip(player);
		stamp(player);
		return true;
	}

	/** Whatever the old hand was running ends: a held use, a Sculpting's session, the movement key's line. */
	private static void endHeld(ServerPlayer player) {
		if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) player.stopUsingItem();
		SculptingSessions.end(player, false);
		MoveService.release(player);
	}

	/** A form is held as a weapon, and comes back to the Staff in the weapon grip. */
	private static void weaponGrip(ServerPlayer player) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (known.getStaffGrip() == StaffGrip.WEAPON) return;
		known.setStaffGrip(StaffGrip.WEAPON);
		KnownManipulationEvents.syncPlayerEvent(player);
		StaffGripPresence.changed(player);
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
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		if (!volume.isActive()) {
			player.displayClientMessage(Component.translatable("message.hemomancy.use_manip_key_packet.you_lack_the_skill_to_manifest")
					.withStyle(ChatFormatting.RED), true);
			return false;
		}
		return true;
	}

	private static void stamp(ServerPlayer player) {
		LAST_FLICK.put(player.getUUID(), player.level().getGameTime());
	}

	private static long sinceLast(Player player) {
		long now = player.level().getGameTime();
		if (player instanceof ServerPlayer) {
			Long last = LAST_FLICK.get(player.getUUID());
			return last == null || last > now ? -1L : now - last;
		}
		return clientLastFlick == Long.MIN_VALUE || clientLastFlick > now ? -1L : now - clientLastFlick;
	}

	public static void clearSessionState() {
		LAST_FLICK.clear();
	}

	public static void logout(Player player) {
		LAST_FLICK.remove(player.getUUID());
	}

	/** Forgets the client's guess, as on leaving a world. */
	public static void clearClientGuess() {
		clientLastFlick = Long.MIN_VALUE;
	}
}
