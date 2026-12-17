package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.PendingDelivery;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.ILivingStaffProgress;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.livingstaff.SeatedStaffReturns;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.rite.ActiveCardinalRite;
import com.vincenthuto.hemomancy.common.rite.CardinalRiteSavedData;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import javax.annotation.Nullable;

import java.util.List;

/**
 * The Living Staff's fitting (the Staff Cradle, 2026-11-27): one Living Staff Fitting seated on the Staff's head, stored
 * on the Staff itself as the {@code hemomancy:staff_fitting} component. The Staff's model reads it from the stack, so
 * the look travels with the Staff through its weapon forms (which keep the Staff inside them), a rite's Focus and the
 * conjured Staff; a dispelled Staff leaves it with the player for the next conjure. A fitting may declare one
 * {@link FittingBonus} (the Whalesong Scrimshaw's form override, {@link #formOverride}); the rest change only the look.
 */
public final class LivingStaffFittingHelper {
	public static final int WORN_VOW_VISUAL = 9;
	public static final int BARBED_VISUAL = 10;
	public static final int CHITINITE_VISUAL = 11;
	public static final int PRISMATIC_VISUAL = 12;
	public static final int CRIMSON_VESTMENT_VISUAL = 13;
	public static final int MONOLITHIC_FRAME_VISUAL = 14;
	public static final int ASSUMED_LIMB_VISUAL = 15;
	public static final int WHALESONG_VISUAL = 16;

	/**
	 * The Scarlet Vanity's equipment index that held the fitting before the Cradle took it. Nothing goes in it now; a
	 * fitting still found there is handed back through {@link #VANITY_RETURN}.
	 */
	public static final int OLD_VANITY_SLOT = 8;

	/**
	 * A fitting left in the Vanity's old slot, handed back to the player's inventory: to a living player, counting only
	 * what lands, never dropped. The slot empties only once it does.
	 */
	public static final PendingDelivery.Claim VANITY_RETURN = new PendingDelivery.Claim("vanity_fitting_return",
			player -> {
				ItemStack left = HemoCapabilityAccess.getEquipment(player).getStackInSlot(OLD_VANITY_SLOT);
				return left.isEmpty() ? List.of() : List.of(left.copy());
			},
			player -> true,
			(player, left) -> HemoCapabilityAccess.getEquipment(player).setStackInSlot(OLD_VANITY_SLOT,
					left.isEmpty() ? ItemStack.EMPTY : left.get(0).copy()));

	/** The fitting component's id as it is saved inside a stored Staff. */
	private static final String FITTING_COMPONENT_ID = "hemomancy:staff_fitting";

	private LivingStaffFittingHelper() {
	}

	/** The look a Staff (or a form that carries its fitting) shows: its fitting's visual id, 0 for none. */
	public static int staffVisualFor(ItemStack staff) {
		Item fitting = fittingItem(staff);
		return fitting instanceof LivingStaffFittingItem fitted ? fitted.getStaffVisualId() : 0;
	}

	/**
	 * The weapon form the fitting seated on {@code staffOrForm} makes G flick, or null when it declares no override. A
	 * weapon form is read through to the Staff stored inside it, so a form out still answers for the Staff it came from.
	 */
	@Nullable
	public static String formOverride(ItemStack staffOrForm) {
		Item fitting = LivingStaffWeaponFormHelper.isTransformedStaffWeapon(staffOrForm)
				? storedStaffFitting(staffOrForm) : fittingItem(staffOrForm);
		if (fitting instanceof LivingStaffFittingItem fitted
				&& fitted.bonus().orElse(null) instanceof FittingBonus.FormOverride override) {
			return override.form();
		}
		return null;
	}

	/** The fitting on the Staff saved inside weapon form {@code form}, read from its saved components; else the form's own. */
	@Nullable
	private static Item storedStaffFitting(ItemStack form) {
		CustomData data = form.get(DataComponents.CUSTOM_DATA);
		if (data != null) {
			CompoundTag staff = data.copyTag().getCompound(LivingStaffWeaponFormHelper.STORED_STAFF_KEY);
			if (!staff.isEmpty()) {
				String id = staff.getCompound("components").getString(FITTING_COMPONENT_ID);
				ResourceLocation key = id.isEmpty() ? null : ResourceLocation.tryParse(id);
				return key == null ? null : BuiltInRegistries.ITEM.getOptional(key).orElse(null);
			}
		}
		return fittingItem(form);
	}

	/** Whether {@code stack} is a fitting the Cradle can seat. */
	public static boolean isFitting(ItemStack stack) {
		return stack != null && !stack.isEmpty() && stack.getItem() instanceof LivingStaffFittingItem;
	}

	/** The fitting seated on {@code staff}, or null. */
	public static Item fittingItem(ItemStack staff) {
		if (staff == null || staff.isEmpty()) return null;
		Holder<Item> fitting = staff.get(DataComponentInit.STAFF_FITTING.get());
		return fitting == null ? null : fitting.value();
	}

	/** The fitting seated on {@code staff} as an item to hold, or empty. */
	public static ItemStack fittingOf(ItemStack staff) {
		Item fitting = fittingItem(staff);
		return fitting == null ? ItemStack.EMPTY : new ItemStack(fitting);
	}

	/** Seats one {@code fitting} on {@code staff}, replacing any; an empty or non-fitting stack clears it. */
	public static void fit(ItemStack staff, ItemStack fitting) {
		if (staff == null || staff.isEmpty()) return;
		if (isFitting(fitting)) staff.set(DataComponentInit.STAFF_FITTING.get(), fitting.getItemHolder());
		else staff.remove(DataComponentInit.STAFF_FITTING.get());
	}

	/** Takes the fitting off {@code staff} and returns it; empty when none was seated. */
	public static ItemStack unfit(ItemStack staff) {
		ItemStack fitting = fittingOf(staff);
		if (!fitting.isEmpty()) staff.remove(DataComponentInit.STAFF_FITTING.get());
		return fitting;
	}

	/** Copies {@code from}'s fitting onto {@code to} (a weapon form made from the Staff); clears it when there is none. */
	public static void carry(ItemStack from, ItemStack to) {
		if (to == null || to.isEmpty()) return;
		Holder<Item> fitting = from == null ? null : from.get(DataComponentInit.STAFF_FITTING.get());
		if (fitting == null) to.remove(DataComponentInit.STAFF_FITTING.get());
		else to.set(DataComponentInit.STAFF_FITTING.get(), fitting);
	}

	/**
	 * A Staff about to be dispelled leaves its fitting with the player (the Living Staff progress attachment), since the
	 * dispelled stack is gone. Anything else dispelled leaves nothing.
	 */
	public static void keepOnDispel(ServerPlayer player, ItemStack staff) {
		if (player == null || staff == null || !staff.is(ItemInit.living_staff.get())) return;
		Item fitting = fittingItem(staff);
		if (fitting instanceof LivingStaffFittingItem) {
			HemoCapabilityAccess.getLivingStaffProgress(player).setDispelledFitting(fitting);
		}
	}

	/** A freshly conjured Staff takes back the fitting its dispelled one left with the player, once. */
	public static void restoreOnConjure(Player player, ItemStack staff) {
		if (player == null || player.level().isClientSide || staff == null || !staff.is(ItemInit.living_staff.get())) return;
		ILivingStaffProgress progress = HemoCapabilityAccess.getLivingStaffProgress(player);
		Item fitting = progress.getDispelledFitting();
		if (fitting == null) return;
		if (fitting instanceof LivingStaffFittingItem && fittingItem(staff) == null) fit(staff, new ItemStack(fitting));
		progress.setDispelledFitting(null);
	}

	/**
	 * Whether {@code fitting} is seated on the player's Staff wherever that Staff is: anywhere in the inventory, inside a
	 * weapon form they hold, kept from a dispelled Staff, seated in the Staff Cradle whose menu they have open, owed back from a Cradle, or planted in
	 * a rite's Focus. Lets a reissue check count a fitting the player has already put on.
	 */
	public static boolean carriesFitted(ServerPlayer player, Item fitting) {
		if (player == null || fitting == null) return false;
		if (HemoCapabilityAccess.getLivingStaffProgress(player).getDispelledFitting() == fitting) return true;
		HolderLookup.Provider registries = player.registryAccess();
		for (ItemStack stack : player.getInventory().items) if (fittedWith(stack, fitting, registries)) return true;
		for (ItemStack stack : player.getInventory().offhand) if (fittedWith(stack, fitting, registries)) return true;
		if (player.containerMenu instanceof StaffCradleMenu menu && menu.seatsStaffOf(player)
				&& fittedWith(menu.cradle().seatedStaff(), fitting, registries)) {
			return true;
		}
		if (player.server == null) return false;
		for (ItemStack stack : SeatedStaffReturns.get(player.server).owed(player.getUUID())) {
			if (fittedWith(stack, fitting, registries)) return true;
		}
		for (ServerLevel level : player.server.getAllLevels()) {
			ActiveCardinalRite rite = CardinalRiteSavedData.get(level).getRite(player.getUUID());
			if (rite != null && rite.hasEscrowedStaff() && fittedWith(rite.escrowedStaff(registries), fitting, registries)) {
				return true;
			}
		}
		return false;
	}

	private static boolean fittedWith(ItemStack stack, Item fitting, HolderLookup.Provider registries) {
		if (stack.isEmpty()) return false;
		if (fittingItem(stack) == fitting) return true;
		return LivingStaffWeaponFormHelper.isTransformedStaffWeapon(stack)
				&& fittingItem(LivingStaffWeaponFormHelper.restoredStaffStack(stack, registries)) == fitting;
	}
}
