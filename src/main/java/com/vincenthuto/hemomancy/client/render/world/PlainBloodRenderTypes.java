package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.vincenthuto.hemomancy.client.render.SchoolRenderTypes;
import com.vincenthuto.hemomancy.client.render.shader.ShaderHolder;
import com.vincenthuto.hemomancy.client.render.shader.ShaderInit;
import net.minecraft.client.renderer.RenderType;

/**
 * Plain blood's render types (the manipulation looks pass, 2026-12-07): liquid red blood, today's Animus shader copied
 * under its own name, for everything that means "blood" (rites, Hemorath, the Saint gifts, the cell hands and verbs,
 * chum, the recoil, the plain kit with no Temper or another Temper set). Its own clock, set by {@link #begin}.
 */
public final class PlainBloodRenderTypes {
	private static final SchoolRenderTypes.Clock CLOCK = new SchoolRenderTypes.Clock();
	public static final RenderType PLAIN = create("plain_blood", ShaderInit.MANIPULATION_PLAIN, false, false);
	/** Plain blood that writes depth, for streams fixed in the world: translucent water drawn later then sorts behind it. */
	public static final RenderType PLAIN_DEPTH = create("plain_blood_depth", ShaderInit.MANIPULATION_PLAIN, false, true);
	/** The blood avatar's body in plain blood (an entity model). */
	public static final RenderType AVATAR = create("plain_blood_avatar", ShaderInit.MANIPULATION_PLAIN_MODEL, true, false);

	private PlainBloodRenderTypes() {
	}

	public static void begin(double ticks) {
		CLOCK.begin(ticks);
	}

	private static RenderType create(String name, ShaderHolder holder, boolean entity, boolean depth) {
		return SchoolRenderTypes.create(CLOCK, name, holder,
				entity ? DefaultVertexFormat.NEW_ENTITY : DefaultVertexFormat.POSITION_TEX_COLOR, false, depth, 1f);
	}
}
