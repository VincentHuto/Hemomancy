package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.vincenthuto.hemomancy.client.render.SchoolRenderTypes;
import com.vincenthuto.hemomancy.client.render.shader.ShaderInit;
import net.minecraft.client.renderer.RenderType;

/**
 * Animus's render type: its memories' looks and, with Animus set at the Staff Cradle, the plain kit's. Its shader only
 * gains shapes from the manipulation looks pass on (2026-12-07); plain blood keeps today's look on its own copy. Its own
 * clock, set by {@link #begin}.
 */
public final class AnimusRenderTypes {
	private static final SchoolRenderTypes.Clock CLOCK = new SchoolRenderTypes.Clock();
	public static final RenderType ANIMUS = SchoolRenderTypes.create(CLOCK, "living_blood", ShaderInit.MANIPULATION_ANIMUS,
			DefaultVertexFormat.POSITION_TEX_COLOR, false, false, 1f);

	private AnimusRenderTypes() {
	}

	public static void begin(double ticks) {
		CLOCK.begin(ticks);
	}
}
