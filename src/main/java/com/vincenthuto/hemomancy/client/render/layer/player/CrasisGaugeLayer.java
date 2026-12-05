package com.vincenthuto.hemomancy.client.render.layer.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.model.armor.CrasisGaugeModel;
import com.vincenthuto.hemomancy.client.render.gauge.CrasisFaceRenderer;
import com.vincenthuto.hemomancy.client.render.gauge.CrasisReadout;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.CrasisGauges;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Crasis Gauge strapped to the off-hand forearm, shown while it sits in the Scarlet Vanity's gauge slot and its
 * layer is not hidden there. The bracer follows the arm; the face shows the wearer's own reading on their own client,
 * an idle face to everyone else, and the paroxysm's red flare to all.
 */
public class CrasisGaugeLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
	private static final RenderType SOLID = RenderType.entityCutoutNoCull(CrasisFaceRenderer.TEXTURE);

	private final CrasisGaugeModel<T> model;

	public CrasisGaugeLayer(LivingEntityRenderer<T, M> owner) {
		super(owner);
		model = new CrasisGaugeModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CrasisGaugeModel.LAYER));
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
			float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
		if (!(entity instanceof Player player) || player.isInvisible() || !CrasisGauges.worn(player)) return;
		if (!HemoCapabilityAccess.getEquipment(player).isRenderLayerVisible(HarbingerEquipmentMenu.GAUGE_SLOT_INDEX)) return;
		boolean left = CrasisGauges.arm(player) == HumanoidArm.LEFT;
		ModelPart arm = left ? getParentModel().leftArm : getParentModel().rightArm;
		pose.pushPose();
		arm.translateAndRotate(pose);
		drawOnArm(pose, buffer, light, left, CrasisReadout.dialFor(player), 1.0F, model);
		pose.popPose();
	}

	/**
	 * The bracer and its face in an arm's space ({@code left} or mirrored onto the right). Shared with the first-person
	 * glance, which places the pose on its own raised arm.
	 */
	public static <E extends LivingEntity> void drawOnArm(PoseStack pose, MultiBufferSource buffer, int light,
			boolean left, com.vincenthuto.hemomancy.client.render.gauge.CrasisDial dial, float faceAlpha,
			CrasisGaugeModel<E> model) {
		drawBracer(pose, buffer, light, left, model);
		// The face is placed unmirrored, so hot stays to the reader's right on either arm.
		float side = left ? 1.0F : -1.0F;
		pose.pushPose();
		pose.translate(side * (CrasisGaugeModel.FACE_X + 0.01F) / 16.0F, CrasisGaugeModel.FACE_Y / 16.0F, 0.0F);
		pose.mulPose(Axis.YP.rotationDegrees(side * 90.0F));
		pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
		CrasisFaceRenderer.draw(pose, buffer, dial, CrasisGaugeModel.FACE_RADIUS / 16.0F, faceAlpha);
		pose.popPose();
	}

	/** The bracer alone, in an arm's space ({@code left} or mirrored onto the right). */
	public static <E extends LivingEntity> void drawBracer(PoseStack pose, MultiBufferSource buffer, int light,
			boolean left, CrasisGaugeModel<E> model) {
		pose.pushPose();
		if (!left) pose.scale(-1.0F, 1.0F, 1.0F);
		model.renderToBuffer(pose, buffer.getBuffer(SOLID), light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
		pose.popPose();
	}

	/** The baked model, for the first-person glance. */
	public static <E extends LivingEntity> CrasisGaugeModel<E> bake() {
		return new CrasisGaugeModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CrasisGaugeModel.LAYER));
	}
}
