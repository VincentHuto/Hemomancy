package com.vincenthuto.hemomancy.client.screen.overlay.bloodhud;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Objects;

/**
 * One grown {@link HudBinding} on the GPU: its paint and its heartbeat bands, uploaded once per (binding, degree,
 * Apotheos) and drawn 1:1 at the pose's origin with the red darkening on the beat. The blood HUD keeps one for its
 * layout and the moveset panel one for its seats, so both bindings beat as one heart.
 */
public final class BindingTextures {
    public static final int BANDS = 8;
    private static final float[] DEEP_RED = {0x28 / 255f, 0, 0x06 / 255f};
    private static final float[] DEEP_AMBER = {0x46 / 255f, 0x16 / 255f, 0};

    private final String name;
    private final DynamicTexture[] textures = new DynamicTexture[BANDS + 1];
    private final ResourceLocation[] ids = new ResourceLocation[BANDS + 1];
    /** The binding, degree and Apotheos flag the textures were painted for; null when none are. */
    private Object paintedFor;

    public BindingTextures(String name) {
        this.name = name;
    }

    /** Draws {@code binding} at the pose's origin, (re)uploading it when {@code key}, the degree or Apotheos changed. */
    public void draw(GuiGraphics gfx, HudBinding binding, Object key, int degree, boolean apotheos, float seconds,
                     float bloodRatio) {
        Object painted = List.of(key, degree, apotheos);
        if (!Objects.equals(painted, paintedFor)) {
            release();
            upload(0, binding.paint(degree, apotheos), binding.width(), binding.height(), name);
            for (int band = 0; band < BANDS; band++) {
                upload(band + 1, binding.beatBand(degree, band, BANDS), binding.width(), binding.height(), name + "_beat");
            }
            paintedFor = painted;
        }
        blit(gfx, ids[0], 0, 0, binding.width(), binding.height());
        drawBands(gfx, ids, 1, 0, 0, binding.width(), binding.height(), apotheos, seconds, bloodRatio);
    }

    /** Frees the textures; the next draw uploads them again. */
    public void release() {
        release(textures, ids);
        paintedFor = null;
    }

    private void upload(int slot, int[] argb, int w, int h, String name) {
        upload(slot, argb, w, h, textures, ids, name);
    }

    /** {@code BANDS} masks from {@code ids[first]} on, tinted toward deep blood (or amber) by the heartbeat's darkness. */
    static void drawBands(GuiGraphics gfx, ResourceLocation[] ids, int first, int x, int y, int w, int h,
                          boolean apotheos, float seconds, float bloodRatio) {
        float[] deep = apotheos ? DEEP_AMBER : DEEP_RED;
        for (int band = 0; band < BANDS; band++) {
            float alpha = HudHeartbeat.darkness(seconds, bloodRatio, (band + 0.5f) / BANDS);
            if (alpha < 0.01f) continue;
            RenderSystem.setShaderColor(deep[0], deep[1], deep[2], alpha);
            blit(gfx, ids[first + band], x, y, w, h);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void upload(int slot, int[] argb, int w, int h, DynamicTexture[] textures, ResourceLocation[] ids, String name) {
        NativeImage image = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = argb[y * w + x];
            image.setPixelRGBA(x, y, (c & 0xFF00FF00) | ((c & 0x00FF0000) >>> 16) | ((c & 0xFF) << 16));
        }
        textures[slot] = new DynamicTexture(image);
        ids[slot] = Minecraft.getInstance().getTextureManager().register("hemomancy_hud_" + name, textures[slot]);
    }

    static void release(DynamicTexture[] textures, ResourceLocation[] ids) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] != null) Minecraft.getInstance().getTextureManager().release(ids[i]);
            ids[i] = null;
            textures[i] = null;
        }
    }

    static void blit(GuiGraphics gfx, ResourceLocation id, int x, int y, int w, int h) {
        // Fills flush batched render types whose clear state disables blending.
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gfx.blit(id, x, y, 0, 0, w, h, w, h);
    }
}
