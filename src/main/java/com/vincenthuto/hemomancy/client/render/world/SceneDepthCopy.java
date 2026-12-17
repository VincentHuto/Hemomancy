package com.vincenthuto.hemomancy.client.render.world;

import org.lwjgl.opengl.GL11;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;

import net.minecraft.client.Minecraft;

/**
 * A copy of the scene's depth, for volume shaders that march a ray only as far as the world stands (the Cortical
 * Storm's banks, the Phlegethontic smog). Copied just before such a draw; the main target is given back after.
 */
public final class SceneDepthCopy {
	private static TextureTarget copy;

	private SceneDepthCopy() {
	}

	public static void take(Minecraft mc) {
		RenderTarget main = mc.getMainRenderTarget();
		if (copy == null || copy.width != main.width || copy.height != main.height) {
			if (copy != null) copy.destroyBuffers();
			copy = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
			copy.setFilterMode(GL11.GL_NEAREST);
		}
		copy.copyDepthFrom(main);
		main.bindWrite(false);
	}

	/** The copy's depth texture, or 0 before the first copy. */
	public static int textureId() {
		return copy == null ? 0 : copy.getDepthTextureId();
	}
}
