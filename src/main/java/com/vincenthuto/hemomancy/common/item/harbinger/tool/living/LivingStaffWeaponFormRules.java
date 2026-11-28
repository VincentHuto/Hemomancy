package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The Living Staff's weapon forms by their memories' ids. Each Temper's form is flicked out with G
 * ({@link FormFlickRules}); a form is known, never equipped.
 */
public final class LivingStaffWeaponFormRules {
	public static final String CONJURE_BLADE = "conjure_blade";
	public static final String CONJURE_AXE = "conjure_axe";
	public static final String CONJURE_SPEAR = "conjure_spear";
	public static final String CONJURE_CLAWS = "conjure_claws";
	public static final String CONJURE_CROSSBOW = "conjure_crossbow";
	public static final String CONJURE_TORCH = "conjure_torch";
	public static final String CONJURE_FLAIL = "conjure_flail";
	public static final String CONJURE_SICKLE = "conjure_sickle";

	private LivingStaffWeaponFormRules() {
	}

	public static boolean isStaffWeaponFormManip(String manipName) {
		return switch (manipName) {
			case CONJURE_BLADE, CONJURE_AXE, CONJURE_SPEAR, CONJURE_CLAWS, CONJURE_CROSSBOW,
					CONJURE_TORCH, CONJURE_FLAIL, CONJURE_SICKLE -> true;
			default -> false;
		};
	}

	/** The form that digs: the Axe follows the Staff's ring tier and pays blood for each block it breaks. */
	public static boolean isDiggingForm(String manipName) {
		return CONJURE_AXE.equals(manipName);
	}

	public static boolean shouldEquipPairedOffhandClaw(String formName, boolean offhandEmpty) {
		return CONJURE_CLAWS.equals(formName) && offhandEmpty;
	}

	public static boolean isPairedClawForm(String mainHandFormName, String offhandFormName) {
		return CONJURE_CLAWS.equals(mainHandFormName) && CONJURE_CLAWS.equals(offhandFormName);
	}
}
