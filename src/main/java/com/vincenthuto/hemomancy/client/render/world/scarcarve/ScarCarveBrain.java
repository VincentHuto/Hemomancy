package com.vincenthuto.hemomancy.client.render.world.scarcarve;

import javax.annotation.Nullable;

import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * The carve's brain: the voxel cortex {@code tools/model_export/cortex_brain.py} generates at 16 pixels per block,
 * registered and cached as the Lowtide ruin pieces are. Its origin is the cerebrum's centre and its frontal lobe faces
 * -z. {@link #top} mirrors the generator's crown so the 8x8 grid floats on the cortex; keep the two in step.
 */
public final class ScarCarveBrain {
	public static final ModelResourceLocation MODEL =
			ModelResourceLocation.standalone(Hemomancy.rloc("world/scar_carve/cortex_brain"));

	/** The generator's numbers, in pixels from the brain's centre. */
	private static final double HALF_WIDTH = 26.0D;
	private static final double HALF_LENGTH = 32.0D;
	private static final double TOP = 20.0D;
	private static final double P = 2.6D;
	private static final double Q = 2.2D;
	private static final double FRONT_NARROWING = 0.07D;

	@Nullable
	private static BakedModel model;

	private ScarCarveBrain() {
	}

	public static void register(ModelEvent.RegisterAdditional event) {
		event.register(MODEL);
	}

	public static void cache(ModelEvent.BakingCompleted event) {
		model = event.getModels().get(MODEL);
	}

	@Nullable
	static BakedModel model() {
		return model;
	}

	/** Height of the cerebrum's crown above its centre at (x, z), all in blocks; 0 outside its plan. */
	public static double top(double x, double z) {
		double px = x * 16.0D, pz = z * 16.0D;
		double halfWidth = HALF_WIDTH * (1.0D - FRONT_NARROWING
				+ FRONT_NARROWING * Math.max(-1.0D, Math.min(1.0D, pz / HALF_LENGTH)));
		double r = Math.pow(Math.pow(Math.abs(px / halfWidth), P) + Math.pow(Math.abs(pz / HALF_LENGTH), P), 1.0D / P);
		if (r >= 1.0D) return 0.0D;
		return TOP * Math.pow(1.0D - Math.pow(r, Q), 1.0D / Q) / 16.0D;
	}
}
