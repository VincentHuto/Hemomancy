package com.vincenthuto.hemomancy.client.screen.overlay.bloodhud;

import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout;
import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Rect;

/** One layout made whole: its silhouette and the binding grown around it (the Crasis Gauge's dial among its parts). */
public final class HudAssembly {
    private final BloodHudLayout layout;
    private final HudBinding binding;
    private final int windowTop;
    private final int windowBottom;

    private HudAssembly(BloodHudLayout layout, HudBinding binding, int windowTop, int windowBottom) {
        this.layout = layout;
        this.binding = binding;
        this.windowTop = windowTop;
        this.windowBottom = windowBottom;
    }

    public static HudAssembly build(BloodHudLayout layout, HudMasks masks) {
        HudSilhouette silhouette = HudSilhouette.of(Math.max(1, layout.width()), Math.max(1, layout.height()));
        stamp(silhouette, masks.vessel(), layout.vessel());
        stamp(silhouette, masks.reserve(layout.reserve()), layout.reserveRect());
        stamp(silhouette, masks.jar(), layout.jarRect());
        stamp(silhouette, masks.dial(), layout.dialRect());
        for (int[][] polygon : layout.graftPolygons()) silhouette.fillPolygon(polygon);
        HudBinding grown = HudBinding.build(silhouette, masks.binding());
        BindingTile baked = masks.bakedLayouts().apply(layout.fileName());
        HudBinding binding = baked == null ? grown : grown.withLayers(baked);

        int top = Integer.MAX_VALUE, bottom = -1;
        HudMask window = masks.vesselWindow();
        for (int y = 0; y < window.height(); y++) for (int x = 0; x < window.width(); x++) {
            if (!window.at(x, y)) continue;
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return new HudAssembly(layout, binding, top, bottom);
    }

    private static void stamp(HudSilhouette silhouette, HudMask mask, Rect rect) {
        if (mask != null && rect != null) silhouette.stamp(mask, rect.x(), rect.y());
    }

    public BloodHudLayout layout() {
        return layout;
    }

    public HudBinding binding() {
        return binding;
    }

    /** The art-space row of the blood's surface in the vessel at this fill ratio. */
    public int vesselSurfaceY(double ratio) {
        int rows = windowBottom - windowTop + 1;
        int filled = (int) Math.round(rows * Math.max(0, Math.min(1, ratio)));
        return layout.vessel().y() + windowBottom + 1 - filled;
    }
}
