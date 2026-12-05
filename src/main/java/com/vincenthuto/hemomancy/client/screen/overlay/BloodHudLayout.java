package com.vincenthuto.hemomancy.client.screen.overlay;

import java.util.ArrayList;
import java.util.List;

/**
 * Art-space geometry of the living hematic HUD for one set of visible parts: the vessel (drawn 1:1 at 64×128), an
 * equipped reserve grafted on the inward flank, the Morphling jar above it, and the Crasis Gauge's dial seated on the
 * outward flank, opposite the jar (2026-12-03). Unmirrored,
 * the HUD sits on the left and its inward side faces right; {@code mirrored} moves every position for the right-hand
 * corners while textures stay unflipped.
 */
public record BloodHudLayout(boolean blood, Reserve reserve, boolean dial, boolean jar, boolean mirrored) {
    public static final float SCALE = 0.6F;
    public static final int MARGIN = 8;
    public static final int LABEL_BAND = 16;
    public static final int VESSEL_W = 64;
    public static final int VESSEL_H = 128;
    public static final int JAR_W = 28;
    public static final int JAR_H = 40;
    /** The jar's glass, relative to the jar, where the Morphling sits. */
    public static final Rect JAR_WINDOW = new Rect(4, 14, 20, 20);
    /** The Crasis Gauge's dial, square. */
    public static final int DIAL = 28;

    public enum Reserve {
        NONE(0), GOURD(64), HORN(48), RIB(64);

        private final int height;

        Reserve(int height) {
            this.height = height;
        }

        public int height() {
            return height;
        }
    }

    public record Rect(int x, int y, int w, int h) {
        Rect shift(int dx, int dy) {
            return new Rect(x + dx, y + dy, w, h);
        }
    }

    private record Geometry(int width, int height, Rect vessel, Rect reserveRect, Rect jarRect, Rect dialRect,
                            List<int[][]> grafts) {
    }

    /**
     * The state's file name under {@code textures/gui/blood_hud/layouts/}, e.g. {@code vessel_gourd_dial_jar_right}:
     * the parts shown, then {@code _right} for the mirrored right-hand corners.
     */
    public String fileName() {
        StringBuilder name = new StringBuilder();
        if (blood) name.append("vessel_");
        if (reserve != Reserve.NONE) name.append(reserve.name().toLowerCase(java.util.Locale.ROOT)).append('_');
        if (dial) name.append("dial_");
        if (jar) name.append("jar_");
        if (name.isEmpty()) name.append("empty_");
        name.setLength(name.length() - 1);
        return mirrored ? name + "_right" : name.toString();
    }

    /** One more than the largest {@link #code()}. */
    public static final int CODES = 64;
    private static final Geometry[] GEOMETRY = new Geometry[CODES];

    private Geometry geometry() {
        // A benign race: two threads may both compute the same immutable geometry.
        Geometry cached = GEOMETRY[code()];
        if (cached == null) GEOMETRY[code()] = cached = compute();
        return cached;
    }

    /** A small integer naming this exact state, for array-indexed caches with no per-frame allocation. */
    public int code() {
        return (blood ? 1 : 0) | (dial ? 2 : 0) | (jar ? 4 : 0) | (mirrored ? 8 : 0) | reserve.ordinal() << 4;
    }

    private Geometry compute() {
        Rect vessel = null, reserveRect = null, jarRect = null, dialRect = null;
        List<int[][]> grafts = new ArrayList<>();
        int h = reserve.height();
        if (blood) {
            vessel = new Rect(0, 0, VESSEL_W, VESSEL_H);
            if (reserve != Reserve.NONE) {
                int rx = 70, ry = 130 - h;
                reserveRect = new Rect(rx, ry, 32, h);
                grafts.add(new int[][]{{61, ry + 22}, {rx + 4, ry + 26}, {rx + 5, ry + h - 2}, {46, 127}});
            }
            if (jar) {
                jarRect = new Rect(72, 12, JAR_W, JAR_H);
                grafts.add(new int[][]{{60, 24}, {75, 26}, {75, 46}, {60, 50}});
                // With a reserve below, the jar and reserve graft into one column; a channel between them reads as a gap.
                if (reserveRect != null) {
                    grafts.add(new int[][]{{60, 44}, {97, 46}, {99, reserveRect.y() + 10}, {61, reserveRect.y() + 24}});
                }
            }
            if (dial) {
                // On the outward flank, grafted to the vessel's shoulder: the instrument reads the blood beside it.
                dialRect = new Rect(-34, 44, DIAL, DIAL);
                grafts.add(new int[][]{{-12, 50}, {8, 52}, {8, 66}, {-12, 68}});
            }
        } else if (reserve != Reserve.NONE) {
            int ry = jar ? 46 : 0;
            reserveRect = new Rect(0, ry, 32, h);
            if (jar) jarRect = new Rect(2, 0, JAR_W, JAR_H);
            if (dial) {
                dialRect = new Rect(-32, ry + 6, DIAL, DIAL);
                grafts.add(new int[][]{{-10, ry + 12}, {6, ry + 14}, {6, ry + 26}, {-10, ry + 28}});
            }
        } else if (dial) {
            int top = jar ? 46 : 0;
            dialRect = new Rect(0, top, DIAL, DIAL);
            if (jar) {
                jarRect = new Rect(0, 0, JAR_W, JAR_H);
                grafts.add(new int[][]{{9, 36}, {19, 36}, {19, top + 6}, {9, top + 6}});
            }
        } else if (jar) {
            jarRect = new Rect(0, 0, JAR_W, JAR_H);
        }
        if (vessel == null && reserveRect == null && jarRect == null && dialRect == null) {
            return new Geometry(0, 0, null, null, null, null, List.of());
        }

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        for (Rect r : new Rect[]{vessel, reserveRect, jarRect, dialRect}) {
            if (r == null) continue;
            minX = Math.min(minX, r.x);
            minY = Math.min(minY, r.y);
            maxX = Math.max(maxX, r.x + r.w);
            maxY = Math.max(maxY, r.y + r.h);
        }
        int dx = MARGIN - minX, dy = MARGIN - minY;
        int width = maxX - minX + 2 * MARGIN;
        int height = maxY - minY + 2 * MARGIN + (vessel != null || reserveRect != null ? LABEL_BAND : 0);

        Rect[] rects = {vessel, reserveRect, jarRect, dialRect};
        for (int i = 0; i < rects.length; i++) {
            if (rects[i] == null) continue;
            Rect r = rects[i].shift(dx, dy);
            rects[i] = mirrored ? new Rect(width - r.x - r.w, r.y, r.w, r.h) : r;
        }
        List<int[][]> placedGrafts = new ArrayList<>();
        for (int[][] polygon : grafts) {
            int[][] placed = new int[polygon.length][];
            for (int i = 0; i < polygon.length; i++) {
                int x = polygon[i][0] + dx;
                placed[i] = new int[]{mirrored ? width - x : x, polygon[i][1] + dy};
            }
            placedGrafts.add(placed);
        }
        return new Geometry(width, height, rects[0], rects[1], rects[2], rects[3], List.copyOf(placedGrafts));
    }

    public int parts() {
        return (blood ? 1 : 0) | (reserve != Reserve.NONE ? 2 : 0) | (dial ? 4 : 0) | (jar ? 8 : 0);
    }

    public boolean empty() {
        return width() == 0;
    }

    public boolean gourd() {
        return reserve != Reserve.NONE;
    }

    public int width() {
        return geometry().width;
    }

    public int height() {
        return geometry().height;
    }

    public Rect vessel() {
        return geometry().vessel;
    }

    public Rect reserveRect() {
        return geometry().reserveRect;
    }

    public Rect jarRect() {
        return geometry().jarRect;
    }

    /** The Crasis Gauge's dial, or null when it is not shown. */
    public Rect dialRect() {
        return geometry().dialRect;
    }

    public List<int[][]> graftPolygons() {
        return geometry().grafts;
    }

    public int degreeLabelY() {
        return vessel().y() + VESSEL_H + MARGIN;
    }

    public int volumeLabelY() {
        return degreeLabelY() + 7;
    }

    public int reserveLabelY() {
        Rect r = reserveRect();
        return r.y() + r.h() + MARGIN;
    }

    /** Where the bond meter hangs beside the jar: its left edge unmirrored, its right edge mirrored. */
    public int jarMeterX() {
        Rect j = jarRect();
        return mirrored ? j.x() - 3 : j.x() + j.w() + 3;
    }

    public int jarMeterY() {
        return jarRect().y() + 2;
    }

    public String key() {
        return (blood ? "b" : "-") + reserve.name().charAt(0) + (dial ? "d" : "-") + (jar ? "j" : "-") + (mirrored ? "M" : "");
    }

    /**
     * Fit the entire assembly inside the selected corner, above the hotbar and below status icons. In a bottom corner
     * on a narrow screen it also rises clear of the health and armour rows when it reaches over them. The scale is
     * snapped so every art pixel covers a whole number of screen pixels at {@code guiScale}; a fractional size, which
     * draws thin lattice and tendril as uneven grain, is the last resort for a screen too small for one pixel each.
     */
    public Placement place(int screenWidth, int screenHeight, boolean left, boolean top, boolean statusIcons, int guiScale) {
        int topInset = !left && statusIcons ? 30 : 4;
        Placement placement = placeAt(screenWidth, screenHeight, left, top, topInset, 30, guiScale);
        float x0 = placement.x(), x1 = placement.screenX(width());
        if (!top && x1 > screenWidth / 2F - 91 && x0 < screenWidth / 2F + 91) {
            placement = placeAt(screenWidth, screenHeight, left, false, topInset, 52, guiScale);
        }
        return placement;
    }

    private Placement placeAt(int screenWidth, int screenHeight, boolean left, boolean top, int topInset, int bottomInset,
                              int guiScale) {
        int gui = Math.max(1, guiScale);
        float scale = Math.max(1, Math.round(SCALE * gui)) / (float) gui;
        if (!empty()) {
            float fit = Math.min((screenWidth - 8F) / width(), (screenHeight - topInset - bottomInset) / (float) height());
            if (scale > fit) {
                int whole = (int) Math.floor(fit * gui);
                scale = whole >= 1 ? whole / (float) gui : Math.max(0.01F, fit);
            }
        }
        float x = left ? 4 : screenWidth - 4 - width() * scale;
        float y = top ? topInset : screenHeight - bottomInset - height() * scale;
        return new Placement(Math.round(x * gui) / (float) gui, Math.round(y * gui) / (float) gui, scale);
    }

    public record Placement(float x, float y, float scale) {
        public float localX(double mouseX) { return (float) ((mouseX - x) / scale); }
        public float localY(double mouseY) { return (float) ((mouseY - y) / scale); }
        public float screenX(float localX) { return x + localX * scale; }
        public float screenY(float localY) { return y + localY * scale; }
    }
}
