package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.vincenthuto.hemomancy.client.render.SchoolRenderTypes;
import com.vincenthuto.hemomancy.client.render.shader.ShaderHolder;
import com.vincenthuto.hemomancy.client.render.shader.ShaderInit;
import net.minecraft.client.renderer.RenderType;

/** Mortem's render types: decay, Putriciel's rot and the infection on a body's skin. Its own clock, set by {@link #begin}. */
public final class MortemRenderTypes {
	private static final SchoolRenderTypes.Clock CLOCK = new SchoolRenderTypes.Clock();
	public static final RenderType MORTEM = create("blood_decay", ShaderInit.MANIPULATION_MORTEM, false);
	public static final RenderType PUTRICIEL_ROT = create("putriciel_rot", ShaderInit.MANIPULATION_PUTRICIEL_ROT, false);
	public static final RenderType INFECTION = create("blood_infection", ShaderInit.MANIPULATION_INFECTION, true);

	private MortemRenderTypes() {
	}

	public static void begin(double ticks) {
		CLOCK.begin(ticks);
	}

	private static RenderType create(String name, ShaderHolder holder, boolean entity) {
		return SchoolRenderTypes.create(CLOCK, name, holder,
				entity ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.POSITION_TEX_COLOR, false, false, 1f);
	}
}
