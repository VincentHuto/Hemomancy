package com.vincenthuto.hemomancy.client.render.world.looks;

import com.vincenthuto.hemomancy.client.render.world.looks.animus.AnimusLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.congeatio.CongeatioLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.ductilis.DuctilisLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.ferric.FerricLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.flammeus.FlammeusLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.lux.LuxLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.mortem.MortemLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.plain.PlainLooks;
import com.vincenthuto.hemomancy.client.render.world.looks.tenebris.TenebrisLooks;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The manipulation looks, by form, one school at a time (the manipulation looks pass, 2026-12-07). The renderer asks
 * {@link #of} for every cue and draws the old shared switch only when no look claims the form, so a school replaces a
 * look in its own package without touching another's. A form has at most one look; one manipulation's forms share its
 * look. Each school also holds eight reserved forms ({@code <SCHOOL>_LOOK_1..8}) for cues of its own.
 */
public final class SchoolLooks {
	public static final int RESERVED_PER_SCHOOL = 8;
	private static final Map<Form, ManipulationLook> LOOKS = new EnumMap<>(Form.class);
	private static final Set<Form> RESERVED = Arrays.stream(Form.values())
			.filter(form -> form.name().matches("[A-Z]+_LOOK_[1-8]"))
			.collect(Collectors.toCollection(() -> EnumSet.noneOf(Form.class)));

	private SchoolLooks() {}

	/** Claims {@code form} for {@code look}; called only from a school's {@code <School>Looks.register()}. */
	public static void register(Form form, ManipulationLook look) {
		if (LOOKS.putIfAbsent(form, look) != null)
			throw new IllegalStateException(form + " already has a look: " + LOOKS.get(form).getClass().getName());
	}

	/** The look that draws {@code form}, or empty for a form the old shared switch still draws. */
	public static Optional<ManipulationLook> of(Form form) {
		return Optional.ofNullable(LOOKS.get(form));
	}

	/** Registers every school's looks, from nothing (client setup; a test may call it again). */
	public static void registerAll() {
		LOOKS.clear();
		AnimusLooks.register();
		FlammeusLooks.register();
		DuctilisLooks.register();
		LuxLooks.register();
		MortemLooks.register();
		CongeatioLooks.register();
		FerricLooks.register();
		TenebrisLooks.register();
		PlainLooks.register();
	}

	/** Whether {@code form} is one of a school's reserved look forms. */
	public static boolean reserved(Form form) {
		return RESERVED.contains(form);
	}
}
