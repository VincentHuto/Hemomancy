package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

/**
 * The one bonus a Living Staff fitting may declare while it is seated on the Staff (the Whalesong Scrimshaw, 2026-12-10).
 * Most fittings declare none and only change the Staff's look.
 */
public sealed interface FittingBonus permits FittingBonus.FormOverride {
	/**
	 * While seated, G flicks {@code form} (a weapon form's memory id) out of the Staff in place of the Cradle Temper's
	 * form, whatever that Temper is and whether or not its form is learned.
	 */
	record FormOverride(String form) implements FittingBonus {
	}
}
