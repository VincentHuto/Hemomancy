package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The Living Staff's weapon forms by their memories' ids. Each Temper's form is flicked out with G
 * ({@link FormFlickRules}); a form is known, never equipped. The Living Harpoon is a form nobody learns: the Whalesong
 * Scrimshaw's {@link FittingBonus.FormOverride} gives it, so it is never on a memory surface ({@link #isFittingForm}).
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
	/** The Whalesong Scrimshaw's form (2026-12-10): registered so G can flick it, never learned. */
	public static final String CONJURE_HARPOON = "conjure_harpoon";

	private LivingStaffWeaponFormRules() {
	}

	public static boolean isStaffWeaponFormManip(String manipName) {
		return switch (manipName) {
			case CONJURE_BLADE, CONJURE_AXE, CONJURE_SPEAR, CONJURE_CLAWS, CONJURE_CROSSBOW,
					CONJURE_TORCH, CONJURE_FLAIL, CONJURE_SICKLE, CONJURE_HARPOON -> true;
			default -> false;
		};
	}

	/**
	 * A form a fitting gives and nobody learns: no memory item, Loom recipe, tree node, Liber line or grant teaches it, and
	 * no memory surface (the Reliquary, the radial, the tree, the Loom, {@code /hemo manipulations}) lists it.
	 */
	public static boolean isFittingForm(String manipName) {
		return CONJURE_HARPOON.equals(manipName);
	}

	/** The form that digs: the Axe follows the Staff's ring tier and pays blood for each block it breaks. */
	public static boolean isDiggingForm(String manipName) {
		return CONJURE_AXE.equals(manipName);
	}

	/**
	 * Whether the Living arsenal stack in {@code slot} stays when the player's arsenal is tidied: only the one at
	 * {@code keepSlot}. No form ever fills the off hand (the Claws show in both hands through the two-hand lock, the
	 * owner's request of 2026-11-30), so any second arsenal stack, an old off-hand claw included, goes.
	 */
	public static boolean keepsArsenalStack(int slot, int keepSlot) {
		return slot == keepSlot;
	}
}
