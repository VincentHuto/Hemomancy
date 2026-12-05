package com.vincenthuto.hemomancy.client.screen.overlay.bloodhud;

import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout;
import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Reserve;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HudAssemblyTest {
    @Test
    void theDialIsGraftedIntoTheBinding() {
        for (Reserve reserve : Reserve.values()) for (boolean mirrored : new boolean[]{false, true}) {
            var layout = new BloodHudLayout(true, reserve, true, false, mirrored);
            var dial = layout.dialRect();
            int[] paint = HudAssembly.build(layout, HudMasksFixture.masks()).binding().paint(7, false);
            // The binding wraps the dial's rim: a ring just outside the dial's art carries binding all round its middle.
            int y = dial.y() + dial.h() / 2;
            int outside = mirrored ? dial.x() - 1 : dial.x() + dial.w();
            boolean bound = false;
            for (int x = Math.min(outside, dial.x() + dial.w() / 2); x <= Math.max(outside, dial.x() + dial.w() / 2); x++) {
                if (x >= 0 && x < layout.width() && paint[y * layout.width() + x] != 0) bound = true;
            }
            assertTrue(bound, layout.key() + ": the dial is joined to the body by binding");
        }
    }

    @Test
    void theSurfaceRisesWithTheBlood() {
        var assembly = HudAssembly.build(new BloodHudLayout(true, Reserve.NONE, true, false, false), HudMasksFixture.masks());
        assertTrue(assembly.vesselSurfaceY(1.0) < assembly.vesselSurfaceY(0.5));
        assertTrue(assembly.vesselSurfaceY(0.5) < assembly.vesselSurfaceY(0.0));
    }

    @Test
    void theJarArtHasAClearWindow() {
        var back = HudMasksFixture.image("blood_hud/morphling_jar_back");
        var front = HudMasksFixture.image("blood_hud/morphling_jar_front");
        for (var image : new java.awt.image.BufferedImage[]{back, front}) {
            assertEquals(BloodHudLayout.JAR_W, image.getWidth());
            assertEquals(BloodHudLayout.JAR_H, image.getHeight());
        }
        var window = BloodHudLayout.JAR_WINDOW;
        int clear = 0, green = 0, cells = window.w() * window.h();
        for (int y = window.y(); y < window.y() + window.h(); y++) for (int x = window.x(); x < window.x() + window.w(); x++) {
            assertEquals(255, back.getRGB(x, y) >>> 24, "tinted glass behind the Morphling");
            int argb = front.getRGB(x, y);
            if ((argb >>> 24) < 128) clear++;
            if ((argb >>> 24) > 0 && ((argb >> 8) & 0xFF) > ((argb >> 16) & 0xFF) && ((argb >> 8) & 0xFF) > (argb & 0xFF)) green++;
        }
        // Vivianite glass: a thin green tint the Morphling shows through, pitted with a few pores.
        assertTrue(clear >= cells * 9 / 10, "the Morphling shows through the front glass: " + clear + "/" + cells);
        assertTrue(green >= cells * 8 / 10, "the front glass is vivianite green: " + green + "/" + cells);
    }

    @Test
    void noSkyIsTrappedInsideTheBinding() {
        var masks = HudMasksFixture.masks();
        for (boolean mirrored : new boolean[]{false, true}) for (int bits = 1; bits < 16; bits++) {
            for (Reserve reserve : Reserve.values()) {
                if (((bits & 2) != 0) == (reserve == Reserve.NONE)) continue;
                var layout = new BloodHudLayout((bits & 1) != 0, reserve, (bits & 4) != 0, (bits & 8) != 0, mirrored);
                var assembly = HudAssembly.build(layout, masks);
                int w = layout.width(), h = layout.height();
                boolean[] covered = new boolean[w * h];
                int[] paint = assembly.binding().paint(7, false);
                for (int i = 0; i < covered.length; i++) covered[i] = paint[i] != 0;
                cover(covered, w, masks.vessel(), layout.vessel());
                cover(covered, w, masks.reserve(reserve), layout.reserveRect());
                cover(covered, w, masks.jar(), layout.jarRect());
                cover(covered, w, masks.dial(), layout.dialRect());
                // Flood the open sky in from the canvas edge; any uncovered pixel it cannot reach is a trapped gap.
                boolean[] sky = new boolean[w * h];
                java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
                for (int x = 0; x < w; x++) for (int y : new int[]{0, h - 1}) seed(sky, covered, queue, x + y * w);
                for (int y = 0; y < h; y++) for (int x : new int[]{0, w - 1}) seed(sky, covered, queue, x + y * w);
                while (!queue.isEmpty()) {
                    int i = queue.poll(), x = i % w, y = i / w;
                    if (x > 0) seed(sky, covered, queue, i - 1);
                    if (x < w - 1) seed(sky, covered, queue, i + 1);
                    if (y > 0) seed(sky, covered, queue, i - w);
                    if (y < h - 1) seed(sky, covered, queue, i + w);
                }
                int trapped = 0;
                StringBuilder where = new StringBuilder();
                for (int i = 0; i < covered.length; i++) if (!covered[i] && !sky[i]) {
                    if (trapped++ < 40) where.append(" (").append(i % w).append(',').append(i / w).append(')');
                }
                assertEquals(0, trapped, layout.key() + " has sky trapped behind its parts:" + where);
            }
        }
    }

    @Test
    void theJarAndReserveAreGraftedTogether() {
        for (Reserve reserve : new Reserve[]{Reserve.GOURD, Reserve.HORN, Reserve.RIB}) for (boolean mirrored : new boolean[]{false, true}) {
            var layout = new BloodHudLayout(true, reserve, true, true, mirrored);
            int[] paint = HudAssembly.build(layout, HudMasksFixture.masks()).binding().paint(7, false);
            var jar = layout.jarRect();
            var res = layout.reserveRect();
            int y = (jar.y() + jar.h() + res.y()) / 2;
            for (int x = jar.x() + 6; x < jar.x() + jar.w() - 6; x++) {
                assertNotEquals(0, paint[y * layout.width() + x], layout.key() + ": no sky between the jar and the reserve at x=" + x);
            }
        }
    }

    @Test
    void theAssemblyCacheKeepsOnlyTheRecentStates() {
        var cache = new HudAssemblyCache(2);
        var masks = HudMasksFixture.masks();
        var a = new BloodHudLayout(true, Reserve.NONE, false, false, false);
        var b = new BloodHudLayout(true, Reserve.GOURD, false, false, false);
        var c = new BloodHudLayout(false, Reserve.NONE, true, false, false);
        var first = cache.get(a, masks);
        assertSame(first, cache.get(a, masks), "a hit returns the built assembly");
        cache.get(b, masks);
        cache.get(a, masks);
        cache.get(c, masks);
        assertEquals(2, cache.size());
        assertSame(first, cache.get(a, masks), "the recently used state survives");
        cache.clear();
        assertEquals(0, cache.size());
    }

    @Test
    void aBakedLayoutIsDrawnExactlyAsPainted() {
        var layout = new BloodHudLayout(true, Reserve.GOURD, true, true, false);
        var plain = HudMasksFixture.masks();
        var grown = HudAssembly.build(layout, plain).binding();
        BindingTile layers = grown.layers();
        int[] edited = layers.art().clone();
        int pixel = java.util.stream.IntStream.range(0, edited.length).filter(i -> edited[i] != 0).findFirst().orElseThrow();
        edited[pixel] = 0xFF00FF00;
        var baked = new BindingTile(layers.width(), layers.height(), edited, layers.dormant(), layers.apotheos());
        var masks = new HudMasks(plain.vessel(), plain.gourd(), plain.horn(), plain.rib(), plain.jar(), plain.dial(),
                plain.vesselWindow(), plain.binding(), name -> name.equals(layout.fileName()) ? baked : null);
        int[] paint = HudAssembly.build(layout, masks).binding().paint(7, false);
        assertEquals(0xFF00FF00, paint[pixel], "the hand-edited pixel is what shows");
        assertEquals(grown.paint(3, false).length, paint.length);
    }

    @Test
    void anUneditedBakeLooksLikeTheGrownBinding() {
        var plain = HudMasksFixture.masks();
        var layout = new BloodHudLayout(true, Reserve.HORN, true, true, true);
        var grown = HudAssembly.build(layout, plain).binding();
        var masks = new HudMasks(plain.vessel(), plain.gourd(), plain.horn(), plain.rib(), plain.jar(), plain.dial(),
                plain.vesselWindow(), plain.binding(), name -> grown.layers());
        var baked = HudAssembly.build(layout, masks).binding();
        for (int degree : new int[]{0, 3, 7}) {
            assertArrayEquals(grown.paint(degree, false), baked.paint(degree, false), "degree " + degree);
        }
        assertArrayEquals(grown.paint(8, true), baked.paint(8, true));
        assertArrayEquals(grown.beatBand(7, 2, 8), baked.beatBand(7, 2, 8));
    }

    @Test
    void everyStateHasItsOwnFileName() {
        var names = new java.util.HashSet<String>();
        for (var layout : HudLayoutExport.everyState()) {
            assertTrue(layout.fileName().matches("[a-z_]+"), layout.fileName());
            assertTrue(names.add(layout.fileName()), "unique: " + layout.fileName());
        }
        assertEquals("vessel_gourd_dial_jar_right", new BloodHudLayout(true, Reserve.GOURD, true, true, true).fileName());
    }

    private static void cover(boolean[] covered, int w, HudMask mask, BloodHudLayout.Rect rect) {
        if (mask == null || rect == null) return;
        for (int y = 0; y < mask.height(); y++) for (int x = 0; x < mask.width(); x++) {
            if (mask.at(x, y)) covered[(rect.y() + y) * w + rect.x() + x] = true;
        }
    }

    private static void seed(boolean[] sky, boolean[] covered, java.util.ArrayDeque<Integer> queue, int i) {
        if (sky[i] || covered[i]) return;
        sky[i] = true;
        queue.add(i);
    }
}
