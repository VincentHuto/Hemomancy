package com.vincenthuto.hemomancy.client.screen.overlay.bloodhud;

import com.vincenthuto.hemomancy.client.render.gauge.CrasisDial;
import com.vincenthuto.hemomancy.client.render.gauge.CrasisFaceRenderer;
import com.vincenthuto.hemomancy.client.screen.overlay.GuiCanvas;

import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout;
import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Rect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;


/**
 * Draws the living binding with its heartbeat, the vessel frame's beat and the Crasis Gauge's dial reading. The
 * binding and every beat band are textures built once per (layout, degree).
 */
public final class LivingHudRenderer {
    private static final int BANDS = BindingTextures.BANDS;

    private final Minecraft mc = Minecraft.getInstance();
    private final HudAssemblyCache assemblies = new HudAssemblyCache(6);
    private HudMasks masks;
    private final BindingTextures binding = new BindingTextures("binding");
    private int vesselBeatFrame = -1;
    private final DynamicTexture[] vesselTextures = new DynamicTexture[BANDS];
    private final ResourceLocation[] vesselIds = new ResourceLocation[BANDS];

    public HudMasks masks() {
        if (masks == null) masks = HudMasksLoader.load(mc.getResourceManager());
        return masks;
    }

    public HudAssembly assembly(BloodHudLayout layout) {
        return assemblies.get(layout, masks());
    }

    /** Releases every texture and cached geometry; the next frame rebuilds from the current resources. */
    public void clear() {
        binding.release();
        BindingTextures.release(vesselTextures, vesselIds);
        vesselBeatFrame = -1;
        assemblies.clear();
        masks = null;
    }

    public void drawBinding(GuiGraphics gfx, HudAssembly assembly, int degree, boolean apotheos, float seconds, float bloodRatio) {
        binding.draw(gfx, assembly.binding(), assembly.layout().code(), degree, apotheos, seconds, bloodRatio);
    }

    /** The degree frame's own red (or Apotheos gold) clenching in time with the binding. */
    public void drawVesselBeat(GuiGraphics gfx, ResourceLocation frameTexture, int frameIndex, int x, int y,
                               boolean apotheos, float seconds, float bloodRatio) {
        if (frameIndex != vesselBeatFrame) {
            BindingTextures.release(vesselTextures, vesselIds);
            String path = frameTexture.getPath();
            int[] argb = HudMasksLoader.argb(mc.getResourceManager(), path.substring("textures/gui/".length(), path.length() - 4));
            int w = BloodHudLayout.VESSEL_W, h = BloodHudLayout.VESSEL_H;
            for (int band = 0; band < BANDS; band++) {
                int[] mask = new int[argb.length];
                for (int i = 0; i < argb.length; i++) {
                    if (!isRed(argb[i])) continue;
                    int row = i / w;
                    if (Math.min(BANDS - 1, (int) ((h - 1 - row) / (float) (h - 1) * BANDS)) == band) mask[i] = 0xFFFFFFFF;
                }
                BindingTextures.upload(band, mask, w, h, vesselTextures, vesselIds, "vessel_beat");
            }
            vesselBeatFrame = frameIndex;
        }
        BindingTextures.drawBands(gfx, vesselIds, 0, x, y, BloodHudLayout.VESSEL_W, BloodHudLayout.VESSEL_H, apotheos, seconds, bloodRatio);
    }

    /** Draws the same radar profile as the wrist over the HUD glass and under the bezel. */
    public void drawDial(GuiGraphics gfx, Rect dial, CrasisDial reading) {
        if (dial == null || !reading.lit()) return;
        float cx = dial.x() + dial.w() * 0.5F;
        float cy = dial.y() + dial.h() * 0.5F;
        float radius = 10.5F;
        var canvas = GuiCanvas.of(gfx);
        CrasisFaceRenderer.drawGraph(reading, (a, b, c, d, depth, color) -> canvas.quad(
                cx + a.x() * radius, cy - a.y() * radius, color,
                cx + b.x() * radius, cy - b.y() * radius, color,
                cx + c.x() * radius, cy - c.y() * radius, color,
                cx + d.x() * radius, cy - d.y() * radius, color));
    }

    private static boolean isRed(int argb) {
        int a = argb >>> 24, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        return a > 150 && r > 80 && r > g * 1.5f && r > b * 1.4f;
    }
}
