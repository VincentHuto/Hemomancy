package com.vincenthuto.hemomancy.gametest;

import java.util.List;

/**
 * The schools' scenes in the moveset tuning client (blood moveset, stage 3), one line each, taken after the tuning
 * client's own shots in this order. A school's builder adds its scene here and nowhere in {@link MovesetTuningClient}.
 * Loading this class builds every scene, and a scene names client classes, so only the client reads it: the
 * selection is {@link MovesetTuningScene#select}, which a GameTest server can run.
 */
public final class MovesetTuningScenes {
	/** Every school's scene. */
	static final List<MovesetTuningScene> ALL = List.of(
			new AnimusMovesetScene(),
			new FlammeusMovesetScene(),
			new CongeatioMovesetScene(),
			new FerricMovesetScene(),
			new DuctilisMovesetScene(),
			new LuxMovesetScene(),
			new MortemMovesetScene(),
			new TenebrisMovesetScene(),
			new StaffCradleMovesetScene(),
			// Every fallback visible (2026-11-27): the panel dimmed with its reasons, a fallback rush and block.
			new FallbackMovesetScene(),
			// Weapon forms in the moveset (2026-11-28): each form flicked out with G, each finisher, the form cell's reasons,
			// the inner ring's grips and cell hands, and Hematic Hewing at Degree 1.
			new WeaponFormsMovesetScene(),
			// The eight side by side; it leaves everything known, so it runs last.
			new ClosingMovesetScene()
	);

	private MovesetTuningScenes() {
	}
}
