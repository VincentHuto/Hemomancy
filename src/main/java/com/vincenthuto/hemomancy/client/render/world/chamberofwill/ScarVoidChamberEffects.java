package com.vincenthuto.hemomancy.client.render.world.chamberofwill;

import net.minecraft.world.phys.Vec3;

/**
 * The deep crimson void the scar carve's view hangs in (2026-11-29). It is the Chamber's own sky turned inward: the
 * shared nebula, capillary web, vessels and neural threads under a crimson skybox, with the membrane pulse beating
 * slowly, and a crimson fog so the distance closes in round the brain. {@link ChamberSkyThemeRegistry#activeTheme}
 * returns it over the stored theme while a carve is open.
 */
final class ScarVoidChamberEffects extends AbstractChamberThemeEffects {
	private static final Vec3 FOG = new Vec3(0.11D, 0.012D, 0.022D);

	ScarVoidChamberEffects(ChamberSkyTheme theme) {
		super(theme);
	}

	@Override
	public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
		return FOG;
	}
}
