package com.vincenthuto.hemomancy.client.render.entity.misc;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The Transfusion Chair's seat draws nothing; the chair and its sitter are what is seen. */
public class TransfusionSeatRenderer extends EntityRenderer<TransfusionSeatEntity> {
	private static final ResourceLocation TEXTURE = Hemomancy.rloc("textures/entity/blank.png");

	public TransfusionSeatRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public ResourceLocation getTextureLocation(TransfusionSeatEntity entity) {
		return TEXTURE;
	}
}
