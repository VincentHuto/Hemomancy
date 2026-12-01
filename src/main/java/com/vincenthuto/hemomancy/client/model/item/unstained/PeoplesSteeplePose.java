package com.vincenthuto.hemomancy.client.model.item.unstained;

import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.INNER_DROP;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.LOWER_DROP;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.OUTER_DROP;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.SLIDE_END;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.SPIKE_EXTRA;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.TICKS;
import static com.vincenthuto.hemomancy.client.model.item.unstained.PeoplesSteepleModel.UNLOCK_END;

import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.util.Mth;

/**
 * Poses the Steeple's hilt from one extension value, 0 (greatsword) to 1 (sword-spear), timed as the Blockbench
 * build's extend animation: the pommel turns a quarter to unlock, the sleeves slide out with a pixel of overshoot, then
 * the binding pops as it locks and the butt spike slides out. Run backwards (extension falling) it is the retract:
 * spike and sleeves home first, then the pommel turns to lock.
 */
public final class PeoplesSteeplePose {
	private static final float UNLOCK = (float) UNLOCK_END / TICKS;
	private static final float SLID = (float) SLIDE_END / TICKS;
	/** Pixels the sliding parts run past their stop before settling. */
	private static final float OVERSHOOT_PX = 1.0F;

	private PeoplesSteeplePose() {
	}

	public static void apply(PeoplesSteepleModel model, float extension) {
		float e = Mth.clamp(extension, 0, 1);
		model.lowerAssembly.resetPose();
		model.binding.resetPose();
		model.outerSleeve.resetPose();
		model.innerSleeve.resetPose();
		model.buttSpike.resetPose();
		float turn = HemoEasing.smoothstep(Mth.clamp(e / UNLOCK, 0, 1)) * Mth.HALF_PI;
		float slide = slide(Mth.clamp((e - UNLOCK) / (SLID - UNLOCK), 0, 1));
		float lock = Mth.clamp((e - SLID) / (1 - SLID), 0, 1);
		// Blockbench down is model +y.
		model.lowerAssembly.y += LOWER_DROP * slide;
		model.lowerAssembly.yRot = turn;
		model.innerSleeve.y += INNER_DROP * slide;
		model.outerSleeve.y += OUTER_DROP * Math.min(1.0F, slide(Mth.clamp((e - UNLOCK) / ((SLID - UNLOCK) * .6F), 0, 1)));
		model.buttSpike.y += LOWER_DROP * slide + SPIKE_EXTRA * HemoEasing.smoothstep(lock);
		model.buttSpike.yRot = turn;
		float pop = 1 + .15F * Mth.sin(lock * Mth.PI);
		model.binding.xScale = pop;
		model.binding.zScale = pop;
	}

	/** Eases out past 1 by about a pixel of the longest travel, then settles. */
	private static float slide(float t) {
		float eased = HemoEasing.smoothstep(t);
		return eased + (OVERSHOOT_PX / LOWER_DROP) * Mth.sin(t * Mth.PI) * t;
	}
}
