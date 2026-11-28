package com.vincenthuto.hemomancy.client.model.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Living Blade, tame and untamed on one rig (docs/art/living_blade, generated into {@link LivingBladeMorphMesh}).
 * Each segment carries both forms' geometry in twist bones turned half a turn apart; {@link #pose} bends the chain,
 * twists the sets together and shows whichever form faces out.
 */
public final class LivingBladeMorphModel extends Model {
	public static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/living_blade_forms.png");
	/** Lifts the rig so its grip sits where the old blade's grip sat in the item renderer. */
	private static final float GRIP_Y = 1.88F;

	private final ModelPart root;
	private final ModelPart hiltTame;
	private final ModelPart hiltUntamed;
	private final ModelPart[] segments = new ModelPart[LivingBladeMorphMesh.SEGMENTS];
	private final ModelPart[] tame = new ModelPart[LivingBladeMorphMesh.SEGMENTS];
	private final ModelPart[] untamed = new ModelPart[LivingBladeMorphMesh.SEGMENTS];
	private final float segment3Y;

	public LivingBladeMorphModel() {
		super(RenderType::entityTranslucent);
		root = LivingBladeMorphMesh.createRoot();
		PartPose rest = PartPose.offsetAndRotation(0.0F, GRIP_Y, 0.0F, 0.0F, Mth.HALF_PI, 0.0F);
		root.setInitialPose(rest);
		root.loadPose(rest);
		ModelPart hilt = root.getChild("hilt");
		hiltTame = hilt.getChild("hilt_tame");
		hiltUntamed = hilt.getChild("hilt_untamed");
		ModelPart parent = root;
		for (int i = 0; i < segments.length; i++) {
			String name = "seg" + (i + 1);
			segments[i] = parent.getChild(name);
			tame[i] = segments[i].getChild(name + "_tame");
			untamed[i] = segments[i].getChild(name + "_untamed");
			parent = segments[i];
		}
		segment3Y = segments[2].getInitialPose().y;
	}

	/** Lays the rig out in the sampled pose. */
	public void pose(LivingBladeMorphPose pose) {
		hiltTame.visible = !pose.untamedShown[0];
		hiltUntamed.visible = pose.untamedShown[0];
		for (int i = 0; i < segments.length; i++) {
			// the generated mesh reflects Y, so a Blockbench Z bend reads negated and a Y twist as is
			segments[i].zRot = -pose.bend[i] * Mth.DEG_TO_RAD;
			tame[i].yRot = -pose.twist[i] * Mth.DEG_TO_RAD;
			untamed[i].yRot = (180.0F - pose.twist[i]) * Mth.DEG_TO_RAD;
			tame[i].visible = !pose.untamedShown[i + 1];
			untamed[i].visible = pose.untamedShown[i + 1];
		}
		// segment 2 lengthens into the untamed form: stretch it and carry the rest of the chain out
		float tameToUntamed = LivingBladeMorphMesh.SEG2_LENGTH_UNTAMED / LivingBladeMorphMesh.SEG2_LENGTH_TAME;
		tame[1].yScale = 1.0F + (tameToUntamed - 1.0F) * pose.grow;
		untamed[1].yScale = 1.0F / tameToUntamed + (1.0F - 1.0F / tameToUntamed) * pose.grow;
		segments[2].y = segment3Y - LivingBladeMorphMesh.SEG2_GROW * pose.grow;
	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
			int color) {
		root.render(poseStack, buffer, packedLight, packedOverlay, color);
	}
}
