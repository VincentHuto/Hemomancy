package com.vincenthuto.hemomancy.client.model.item;

import static com.vincenthuto.hemomancy.client.model.item.LivingAxeModel.RIDING;
import static com.vincenthuto.hemomancy.client.model.item.LivingAxeModel.RING_Y;
import static com.vincenthuto.hemomancy.client.model.item.LivingAxeModel.TAME_HAFT;

import java.util.ArrayList;
import java.util.List;

import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Poses the Living Axe's haft from one extension value, 0 (tame, one-handed) to 1 (unleashed, two-handed). The rear
 * grip stays in the hand; the living haft stretches from its foot, the bone rings part along it and swell out of the
 * sinew, and the forward grip and head ride up the stretched haft, overshooting a little and settling back (the recoil).
 * Falling, it is the rest: the haft draws in and the rings sink back inside it.
 */
public final class LivingAxePose {
	private static final float HAFT = 16;
	private static final float TAME = TAME_HAFT / HAFT;
	/** How far past full length the haft overreaches before it settles, as a share of its travel. */
	private static final float RECOIL = .06F;
	/** A tame ring is shrunk to this share of its width, inside the haft. */
	private static final float SUNK = .6F;

	private final ModelPart haft;
	private final List<ModelPart> riding = new ArrayList<>();
	private final List<ModelPart> rings = new ArrayList<>();

	public LivingAxePose(LivingAxeModel model) {
		this.haft = model.part("living_haft");
		for (String name : RIDING) riding.add(model.part(name));
		for (int i = 0; i < RING_Y.length; i++) rings.add(model.part("bone_ring_" + i));
	}

	public void apply(float extension) {
		float e = Mth.clamp(extension, 0, 1);
		float stretch = HemoEasing.smoothstep(e) + RECOIL * Mth.sin(e * Mth.PI) * e;
		float scale = Mth.lerp(stretch, TAME, 1);
		// Blockbench down is the axe part's +y: drawn in, everything above the haft rides down by what it lost.
		float drop = (1 - scale) * HAFT;
		haft.resetPose();
		haft.yScale = scale;
		for (ModelPart part : riding) {
			part.resetPose();
			part.y += drop;
		}
		float swell = Mth.lerp(HemoEasing.smoothstep(Mth.clamp((e - .3F) / .7F, 0, 1)), SUNK, 1);
		for (int i = 0; i < rings.size(); i++) {
			ModelPart ring = rings.get(i);
			ring.resetPose();
			ring.y += (RING_Y[i] - HAFT) * (1 - scale);
			ring.xScale = swell;
			ring.zScale = swell;
		}
	}
}
