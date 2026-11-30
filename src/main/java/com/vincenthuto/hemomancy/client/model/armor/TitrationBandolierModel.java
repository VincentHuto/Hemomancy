package com.vincenthuto.hemomancy.client.model.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;

/**
 * The worn Titration Bandolier: a strap from the left shoulder to the right hip, front and back, over a shoulder pad,
 * with a hematic iron buckle and eight vials tilted at 45 degrees, one per Temper, along the front. The layer draws it in three
 * passes: the leather, iron and bone; each vial's liquid in its Temper's colour; then the glass over them.
 * Texture: {@code tools/model_export/titration_bandolier.py}.
 */
public class TitrationBandolierModel<T extends LivingEntity> extends EntityModel<T> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Hemomancy.rloc("titration_bandolier"), "main");
	public static final int VIALS = 8;

	/** The strap's lean from upright, in radians. */
	private static final float LEAN = 0.55F;
	private static final float STRAP_Z = 2.3F;
	/** Out past a chestplate's inflated shell. */
	private static final float ARMOURED_STRAP_Z = 3.3F;
	private static final float VIAL_PITCH = 1.5F;
	/** The vials' tilt from upright, against the strap's lean. */
	private static final float VIAL_TILT = (float) (Math.PI / 4.0);

	private final ModelPart root;
	private final ModelPart front;
	private final ModelPart back;
	private final ModelPart shoulder;
	private final ModelPart[] vials = new ModelPart[VIALS];

	public TitrationBandolierModel(ModelPart root) {
		this.root = root;
		this.front = root.getChild("front");
		this.back = root.getChild("back");
		this.shoulder = front.getChild("shoulder");
		for (int i = 0; i < VIALS; i++) vials[i] = front.getChild("vial_" + i);
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		CubeListBuilder strap = CubeListBuilder.create().texOffs(0, 0)
				.addBox(-1.0F, -8.0F, -0.5F, 2.0F, 16.0F, 1.0F, new CubeDeformation(-0.25F));
		PartDefinition front = root.addOrReplaceChild("front", strap,
				PartPose.offsetAndRotation(0.0F, 6.0F, -STRAP_Z, 0.0F, 0.0F, LEAN));
		root.addOrReplaceChild("back", strap, PartPose.offsetAndRotation(0.0F, 6.0F, STRAP_Z, 0.0F, 0.0F, LEAN));

		// The pad over the shoulder joins the two straps' upper ends.
		front.addOrReplaceChild("shoulder", CubeListBuilder.create().texOffs(8, 0)
						.addBox(-1.0F, -0.5F, -0.7F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F)),
				PartPose.offsetAndRotation(0.0F, -7.6F, 0.0F, 0.0F, 0.0F, -LEAN));
		front.addOrReplaceChild("buckle", CubeListBuilder.create().texOffs(8, 8)
						.addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(-0.3F)),
				PartPose.offset(0.0F, 6.75F, -0.45F));

		for (int i = 0; i < VIALS; i++) {
			float along = -VIAL_PITCH * (VIALS - 1) / 2.0F + i * VIAL_PITCH;
			// Each vial sits at 45 degrees, leaning across the strap rather than with it.
			PartDefinition vial = front.addOrReplaceChild("vial_" + i, CubeListBuilder.create(),
					PartPose.offsetAndRotation(0.0F, along, -0.75F, 0.0F, 0.0F, -LEAN - VIAL_TILT));
			vial.addOrReplaceChild("loop", CubeListBuilder.create().texOffs(8, 13)
					.addBox(-0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.08F)), PartPose.ZERO);
			vial.addOrReplaceChild("stopper", CubeListBuilder.create().texOffs(12, 13)
					.addBox(-0.5F, -2.25F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.ZERO);
			vial.addOrReplaceChild("liquid", CubeListBuilder.create().texOffs(16, 13)
					.addBox(-0.5F, -0.5F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.12F)), PartPose.ZERO);
			vial.addOrReplaceChild("glass", CubeListBuilder.create().texOffs(20, 13)
					.addBox(-0.5F, -1.5F, -0.5F, 1.0F, 3.0F, 1.0F, CubeDeformation.NONE), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 32, 32);
	}

	/** Lays the straps on the body, or out over a chestplate. */
	public void fitOver(boolean chestplate) {
		float z = chestplate ? ARMOURED_STRAP_Z : STRAP_Z;
		front.z = -z;
		back.z = z;
		shoulder.zScale = z / STRAP_Z;
	}

	/** Leather, iron and bone: everything but the liquid and the glass. */
	public void renderSolid(PoseStack pose, VertexConsumer buffer, int light) {
		setVials(false);
		root.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
		setVials(true);
	}

	public void renderLiquid(PoseStack pose, VertexConsumer buffer, int light, int vial, int colour) {
		renderVialPart(pose, buffer, light, vial, "liquid", colour);
	}

	public void renderGlass(PoseStack pose, VertexConsumer buffer, int light) {
		for (int i = 0; i < VIALS; i++) renderVialPart(pose, buffer, light, i, "glass", -1);
	}

	private void renderVialPart(PoseStack pose, VertexConsumer buffer, int light, int vial, String part, int colour) {
		pose.pushPose();
		root.translateAndRotate(pose);
		front.translateAndRotate(pose);
		vials[vial].translateAndRotate(pose);
		vials[vial].getChild(part).render(pose, buffer, light, OverlayTexture.NO_OVERLAY, colour);
		pose.popPose();
	}

	private void setVials(boolean visible) {
		for (ModelPart vial : vials) {
			vial.getChild("liquid").visible = visible;
			vial.getChild("glass").visible = visible;
		}
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
		renderSolid(pose, buffer, light);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
			float headPitch) {
	}
}
