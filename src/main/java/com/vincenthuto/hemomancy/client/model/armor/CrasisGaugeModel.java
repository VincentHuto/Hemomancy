package com.vincenthuto.hemomancy.client.model.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.LivingEntity;

/**
 * The worn Crasis Gauge, in a left arm's space (the layer mirrors it onto a right arm): a bracer of bone and hematic
 * iron round the forearm, a round vivianite face on its outer side, and the lancet under it at the wrist vein. The
 * face's reading is drawn over {@link #FACE_X} by {@code CrasisFaceRenderer}.
 * Texture: {@code tools/model_export/crasis_gauge.py}.
 */
public class CrasisGaugeModel<T extends LivingEntity> extends EntityModel<T> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(Hemomancy.rloc("crasis_gauge"), "main");
	/** The face's outer plane and centre, in model pixels of the left arm's space. */
	public static final float FACE_X = 4.50F;
	public static final float FACE_Y = 7.0F;
	public static final float FACE_RADIUS = 1.53F;

	private final ModelPart root;

	public CrasisGaugeModel(ModelPart root) {
		this.root = root;
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// Three split-bone plates, parted at the corners so the lashings show through.
		root.addOrReplaceChild("plates", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-0.75F, 4.85F, -2.45F, 3.65F, 4.45F, 0.3F)
				.texOffs(8, 0).addBox(-0.75F, 4.85F, 2.15F, 3.65F, 4.45F, 0.3F)
				.texOffs(16, 0).addBox(3.15F, 4.85F, -1.66F, 0.3F, 4.45F, 3.32F), PartPose.ZERO);
		root.addOrReplaceChild("bands", CubeListBuilder.create()
				.texOffs(0, 8).addBox(-1.46F, 4.5F, -2.46F, 4.92F, 0.70F, 4.92F)
				.texOffs(24, 8).addBox(-1.5F, 8.90F, -2.52F, 5.0F, 0.75F, 5.04F), PartPose.ZERO);
		root.addOrReplaceChild("lashings", CubeListBuilder.create()
				.texOffs(44, 0).addBox(2.62F, 5.48F, -2.39F, 0.77F, 0.30F, 0.93F)
				.texOffs(44, 0).addBox(2.62F, 8.52F, -2.39F, 0.77F, 0.30F, 0.93F)
				.texOffs(44, 0).addBox(2.62F, 5.48F, 1.46F, 0.77F, 0.30F, 0.93F)
				.texOffs(44, 0).addBox(2.62F, 8.52F, 1.46F, 0.77F, 0.30F, 0.93F), PartPose.ZERO);
		// Five stepped bars per tier form the rounded case, lacquer gasket and plain glass.
		CubeListBuilder face = CubeListBuilder.create();
		bezel(face, 0, 3.24F, 0.76F, 2.0F, 1.5F, 1.0F);
		bezel(face, 12, 4.0F, 0.25F, 1.88F, 1.44F, 0.98F);
		bezel(face, 24, 4.25F, 0.25F, 1.76F, 1.36F, 0.93F);
		root.addOrReplaceChild("face", face, PartPose.ZERO);

		// The lancet sits on the -Z wrist face. Its short bone barb turns inward toward the skin.
		root.addOrReplaceChild("lancet", CubeListBuilder.create()
				.texOffs(34, 16).addBox(-0.21F, 9.38F, -2.60F, 1.36F, 0.80F, 0.50F)
				.texOffs(40, 16).addBox(0.14F, 10.11F, -2.56F, 0.65F, 0.31F, 0.25F), PartPose.ZERO);
		root.addOrReplaceChild("barb", CubeListBuilder.create()
				.texOffs(48, 16).addBox(-0.17F, 0.0F, -0.14F, 0.34F, 0.40F, 0.25F),
				PartPose.offsetAndRotation(0.48F, 10.05F, -2.33F, 0.59F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	private static void bezel(CubeListBuilder face, int u, float x, float depth, float radius, float shoulder,
			float corner) {
		face.texOffs(u, 16).addBox(x, FACE_Y - corner, -radius, depth, 2 * corner, 2 * radius)
				.addBox(x, FACE_Y - shoulder, -shoulder, depth, shoulder - corner, 2 * shoulder)
				.addBox(x, FACE_Y + corner, -shoulder, depth, shoulder - corner, 2 * shoulder)
				.addBox(x, FACE_Y - radius, -corner, depth, radius - shoulder, 2 * corner)
				.addBox(x, FACE_Y + shoulder, -corner, depth, radius - shoulder, 2 * corner);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
			float headPitch) {
	}

	@Override
	public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
		root.render(pose, buffer, light, overlay, colour);
	}
}
