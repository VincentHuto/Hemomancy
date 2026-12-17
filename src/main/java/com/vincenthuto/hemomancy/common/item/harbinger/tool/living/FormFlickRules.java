package com.vincenthuto.hemomancy.common.item.harbinger.tool.living;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * The flick (weapon forms in the moveset, the owner's design of 2026-11-28): G flicks the weapon form of the Temper set
 * at the Staff Cradle out of the Living Staff, and back. What each Temper's form is, what a flick costs and what refuses
 * one. Pure; {@link FormFlick} reads the player and runs it.
 */
public final class FormFlickRules {
	/** Blood a flick out costs, before Weapons Master and the fifth ring. Flicking back is free. */
	public static final double FLICK_ML = 20.0D;
	/** What each Weapons Master level takes off a flick out. */
	public static final double WEAPONS_MASTER_STEP_ML = 4.0D;
	public static final int WEAPONS_MASTER_MAX_LEVEL = 4;
	/** The least a flick out costs: a fifth of its price, a tenth once the Staff's fifth ring is laid. */
	public static final double FLOOR_ML = 4.0D;
	public static final double RING_FIVE_FLOOR_ML = 2.0D;
	/** The fifth ring takes a tenth of the price off every flick out. */
	public static final double RING_FIVE_DISCOUNT_ML = 2.0D;
	public static final int RING_FIVE = 5;
	/** Temper a flick out burns in its form's school, under the shared dry rule (dearer, never refused). */
	public static final float FLICK_TEMPER = 1.0F;
	/** Ticks between two flicks, either way. */
	public static final int LOCKOUT_TICKS = 10;

	/** HUD reasons, each a key under {@code hud.hemomancy.moveset.reason.}. */
	public static final String NO_STAFF = "flick_no_staff", PLANTED = "flick_staff_planted", SEATED = "flick_staff_seated",
			LOCKED = "flick_locked", NO_TEMPER = "flick_no_temper", NO_FORM = "flick_no_form",
			/** A form not yet the player's that the reason must not name (Mortem's, Vesper's reward). */
			VEILED = "flick_form_veiled";

	/** One Temper's form: its weapon-form memory, and the reason G gives while it is not learned. */
	public record Form(String manipulation, String unlearnedReason) {
	}

	private static final Map<EnumBloodTemper, Form> FORMS = new EnumMap<>(EnumBloodTemper.class);

	static {
		FORMS.put(EnumBloodTemper.ANIMUS, new Form(LivingStaffWeaponFormRules.CONJURE_BLADE, "flick_graft_blade"));
		FORMS.put(EnumBloodTemper.FLAMMEUS, new Form(LivingStaffWeaponFormRules.CONJURE_TORCH, "flick_graft_torch"));
		FORMS.put(EnumBloodTemper.CONGEATIO, new Form(LivingStaffWeaponFormRules.CONJURE_FLAIL, "flick_graft_flail"));
		FORMS.put(EnumBloodTemper.FERRIC, new Form(LivingStaffWeaponFormRules.CONJURE_AXE, "flick_graft_axe"));
		FORMS.put(EnumBloodTemper.DUCTILIS, new Form(LivingStaffWeaponFormRules.CONJURE_CROSSBOW, "flick_graft_crossbow"));
		FORMS.put(EnumBloodTemper.LUX, new Form(LivingStaffWeaponFormRules.CONJURE_SPEAR, "flick_graft_spear"));
		// Mortem's form stays endgame and unnamed until it is the player's (the owner's answer, 2026-11-28).
		FORMS.put(EnumBloodTemper.MORTEM, new Form(LivingStaffWeaponFormRules.CONJURE_SICKLE, VEILED));
		FORMS.put(EnumBloodTemper.TENEBRIS, new Form(LivingStaffWeaponFormRules.CONJURE_CLAWS, "flick_graft_claws"));
	}

	private FormFlickRules() {
	}

	/** {@code temper}'s form; empty for plain blood (no Temper) and a Temper with none. */
	public static Optional<Form> formFor(@Nullable EnumBloodTemper temper) {
		return temper == null ? Optional.empty() : Optional.ofNullable(FORMS.get(temper));
	}

	/** Every Temper's form, in Temper order. */
	public static Map<EnumBloodTemper, Form> forms() {
		return java.util.Collections.unmodifiableMap(FORMS);
	}

	/** A flick out's blood for a Weapons Master level and a Staff that has laid {@code ring} growth rings. */
	public static double price(int weaponsMasterLevel, int ring) {
		int level = Math.max(0, Math.min(WEAPONS_MASTER_MAX_LEVEL, weaponsMasterLevel));
		double floor = ring >= RING_FIVE ? RING_FIVE_FLOOR_ML : FLOOR_ML;
		double discount = ring >= RING_FIVE ? RING_FIVE_DISCOUNT_ML : 0.0D;
		return Math.max(floor, FLICK_ML - WEAPONS_MASTER_STEP_ML * level - discount);
	}

	/** Ticks of lockout still to run {@code sinceLast} ticks after the last flick; 0 with none recorded. */
	public static int lockoutLeft(long sinceLast) {
		if (sinceLast < 0 || sinceLast >= LOCKOUT_TICKS) return 0;
		return (int) (LOCKOUT_TICKS - sinceLast);
	}

	/** What a G press does now. */
	public enum Outcome {
		OUT,
		BACK,
		REFUSED
	}

	/**
	 * A G press decided: {@code outcome}, and for a refusal the reason ({@code lockoutLeft} with {@link #LOCKED}).
	 *
	 * @param form the form a flick out takes, else null
	 */
	public record Decision(Outcome outcome, @Nullable String reason, int lockoutLeft, @Nullable String form) {
		static Decision refused(String reason) {
			return new Decision(Outcome.REFUSED, reason, 0, null);
		}
	}

	/**
	 * What G does, in this order: nothing while the Staff is planted in a rite or seated in a Cradle; nothing without
	 * the Staff or a form in the main hand; nothing inside the lockout; a form out goes back to the Staff; otherwise the Cradle Temper's
	 * form comes out, once a Temper is set, it has a form and the player has learned it.
	 *
	 * @param staff       the Living Staff in the main hand
	 * @param formOut     one of its weapon forms in the main hand instead
	 * @param sinceLast   ticks since the last flick, negative with none
	 * @param temper      the Temper set at the Cradle, null for plain blood
	 * @param formLearned whether the player knows that Temper's form
	 */
	public static Decision decide(boolean staff, boolean formOut, boolean planted, boolean seated, long sinceLast,
			@Nullable EnumBloodTemper temper, boolean formLearned) {
		return decide(staff, formOut, planted, seated, sinceLast, temper, formLearned, null);
	}

	/**
	 * {@link #decide(boolean, boolean, boolean, boolean, long, EnumBloodTemper, boolean)} with the seated fitting's form
	 * override: once the planted, seated, no-Staff, lockout and flick-back rules have answered, an override comes out in
	 * place of the Cradle Temper's form, with no Temper, any Temper, and the Temper's form unlearned alike.
	 *
	 * @param override the form the Staff's fitting gives ({@link LivingStaffFittingHelper#formOverride}), else null
	 */
	public static Decision decide(boolean staff, boolean formOut, boolean planted, boolean seated, long sinceLast,
			@Nullable EnumBloodTemper temper, boolean formLearned, @Nullable String override) {
		if (planted) return Decision.refused(PLANTED);
		if (seated) return Decision.refused(SEATED);
		if (!staff && !formOut) return Decision.refused(NO_STAFF);
		int left = lockoutLeft(sinceLast);
		if (left > 0) return new Decision(Outcome.REFUSED, LOCKED, left, null);
		if (formOut) return new Decision(Outcome.BACK, null, 0, null);
		if (override != null) return new Decision(Outcome.OUT, null, 0, override);
		if (temper == null) return Decision.refused(NO_TEMPER);
		Optional<Form> form = formFor(temper);
		if (form.isEmpty()) return Decision.refused(NO_FORM);
		if (!formLearned) return Decision.refused(form.get().unlearnedReason());
		return new Decision(Outcome.OUT, null, 0, form.get().manipulation());
	}
}
