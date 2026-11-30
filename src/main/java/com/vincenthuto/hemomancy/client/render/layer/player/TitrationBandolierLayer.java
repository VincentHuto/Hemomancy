package com.vincenthuto.hemomancy.client.render.layer.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.model.armor.TitrationBandolierModel;
import com.vincenthuto.hemomancy.client.screen.widget.TemperPhials;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.TitrationBandolierItem;
import com.vincenthuto.hemomancy.common.menu.HarbingerEquipmentMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Titration Bandolier worn across the chest, shown while it sits in the Scarlet Vanity's bandolier slot and its
 * layer is not hidden there. Each vial holds its Temper's colour; the fill is fixed, since another player's Temper
 * is never sent to onlookers.
 */
public class TitrationBandolierLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
	private static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/titration_bandolier.png");
	private static final int[] VIAL_COLOURS = vialColours();

	private final TitrationBandolierModel<T> model;

	public TitrationBandolierLayer(LivingEntityRenderer<T, M> owner) {
		super(owner);
		model = new TitrationBandolierModel<>(
				Minecraft.getInstance().getEntityModels().bakeLayer(TitrationBandolierModel.LAYER));
	}

	@Override
	public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
			float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
		if (!(entity instanceof Player player) || player.isInvisible()) return;
		var equipment = HemoCapabilityAccess.getEquipment(player);
		if (!equipment.isRenderLayerVisible(HarbingerEquipmentMenu.BANDOLIER_SLOT_INDEX)) return;
		if (!(equipment.getStackInSlot(HarbingerEquipmentMenu.BANDOLIER_SLOT_INDEX).getItem()
				instanceof TitrationBandolierItem)) return;

		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		model.fitOver(!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty());
		model.renderSolid(pose, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light);
		var liquid = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
		for (int i = 0; i < TitrationBandolierModel.VIALS; i++) {
			model.renderLiquid(pose, liquid, light, i, VIAL_COLOURS[i]);
		}
		model.renderGlass(pose, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)), light);
		pose.popPose();
	}

	private static int[] vialColours() {
		EnumBloodTemper[] schools = EnumBloodTemper.values();
		int[] colours = new int[TitrationBandolierModel.VIALS];
		for (int i = 0; i < colours.length; i++) {
			colours[i] = i < schools.length ? 0xFF000000 | TemperPhials.schoolColour(schools[i], 1.0F) : 0xFFFFFFFF;
		}
		return colours;
	}
}
