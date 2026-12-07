package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.SLASH;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.UMBRA_WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Tenebris blood woken (ground blood, stage 3): a turned pool gone to shade, and the two short cues round it, on the Umbra
 * material. Ink, not a hole: the blood blackens like a drop of ink in wet paper, and the shade it casts bleeds out past its
 * rim in fine threads, back to front:
 * <ol>
 * <li>the ink: overlapping liquid blots that blacken the blood, slowly turning;</li>
 * <li>threads of ink bleeding out over the surface past the rim, wandering and breathing, each ending in a blot, every
 * other one with a violet thread in it;</li>
 * <li>the shade it casts: a soft dark lying on the surface round it, wider than the pool and partly clear;</li>
 * <li>slow curls of ink lifting off it and thinning; every {@link TenebrisWakingRules#SHADE_GAP} (the touch) a ring of ink
 * runs out over the surface and the curls flare.</li>
 * </ol>
 * The turn ({@code WOKEN_SHADE}, a burst from the anchor) drops the ink in: a blot blooms from the middle, threads shoot out
 * across the surface and a tongue of ink leaps up and falls back. A body touched standing in the shade gets ink climbing
 * its legs to its face and a band of it drawn across its eyes.
 */
final class ShadePoolGeometry {
    private static final int INK = 0xFFFFFF, CLOT = 0x7A1020;
    /** Umbra shapes: the ink line, the liquid void, the violet-cored thread. */
    static final int INK_LINE = RIBBON, VOID = POOL, CUT = SLASH;
    private static final double GOLDEN = 2.39996;
    /** Ticks the ink takes to spread through the pool, and to thin away at the end of its turn. */
    private static final double SPREAD_TICKS = 12.0, THIN_TICKS = 16.0;
    /** A touch's ring runs out over this many ticks. */
    private static final double RING_TICKS = 12.0;

    private ShadePoolGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_SHADE;
    }

    // ── The shaded pool ──

    /**
     * A turned pool's shade, points as offsets from the pool's anchor: {@code cells} are the footprint the pool is drawn on,
     * {@code radius} its drawn radius, {@code time} the level clock with the partial tick.
     */
    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        VertexConsumer ink = batch.vertices(LuxUmbraBatch.Material.UMBRA);
        double elapsed = time - (pool.turnedUntil() - TenebrisWakingRules.SHADE_TICKS);
        double left = pool.turnedUntil() - time;
        double spread = HemoEasing.smoothstep(HemoEasing.clamp01(elapsed / SPREAD_TICKS));
        double thin = 1.0 - HemoEasing.smoothstep(HemoEasing.clamp01(left / THIN_TICKS));
        double envelope = spread * (1.0 - 0.85 * thin);
        if (envelope <= 0.002) return;
        float a = (float) envelope;
        int seed = Math.floorMod(pool.seed(), 113);
        TurnedPoolFrame f = new TurnedPoolFrame(pool, cells);
        double size = Math.min(1.0, radius);
        double since = elapsed - Math.floor(elapsed / TenebrisWakingRules.SHADE_GAP) * TenebrisWakingRules.SHADE_GAP;
        double flare = elapsed > SPREAD_TICKS && since < RING_TICKS ? 1.0 - since / RING_TICKS : 0.0;

        // 1. The cast shade: a soft dark lying round the pool, wider than it.
        flat(p, ink, f, f.at(0.0, 0.0, 0.004), radius * (1.25 + 0.45 * spread), UMBRA_WISP, seed, INK, a * 0.42F);

        // 2. The ink: liquid blots blackening the blood, the middle first.
        int blots = Math.max(3, Math.min(12, (int) Math.round(radius * 7.0)));
        for (int i = 0; i < blots; i++) {
            double rim = Math.sqrt((i + 0.5) / blots);
            double r = radius * 0.72 * rim * spread;
            double angle = i * GOLDEN + seed + time * 0.004;
            if (!f.inside(angle, r)) continue;
            double s = (0.28 + 0.18 * ThermalMotion.random(seed, i) + 0.25 * size) * (0.5 + 0.5 * spread);
            flat(p, ink, f, f.at(angle, r, 0.012 + 0.001 * i), s, VOID, seed + i, i % 3 == 0 ? CLOT : INK, a * 0.92F);
        }

        // 3. Threads of ink bleeding out past the rim, breathing, each ending in a blot.
        int threads = Math.max(6, Math.min(14, (int) Math.round(radius * 9.0)));
        for (int i = 0; i < threads; i++) {
            double angle = i * Math.PI * 2 / threads + seed + 0.3 * Math.sin(i * 1.7 + seed);
            double breathe = 0.06 * Math.sin(time * 0.05 + i * 1.3) * size;
            double reach = (radius * (1.08 + 0.5 * ThermalMotion.random(seed, i + 20)) + breathe + 0.12 * flare) * spread;
            List<Vec3> thread = thread(f, angle, radius * 0.35, reach, seed + i);
            ribbonPath(p, ink, thread, eye, 0.07 + 0.035 * size, 0.014, INK_LINE, seed + 40 + i, INK, a);
            if (i % 2 == 0) ribbonPath(p, ink, thread.subList(0, Math.max(2, thread.size() * 2 / 3)), eye, 0.02, 0.008, CUT,
                    seed + 60 + i, INK, a * 0.45F);
            double blot = (0.035 + 0.025 * ThermalMotion.random(seed, i + 80)) * (0.6 + 0.4 * size);
            flat(p, ink, f, thread.getLast().add(f.normal.scale(0.01)), blot, VOID, seed + 90 + i, INK, a * 0.9F);
        }

        // 4. Curls of ink lifting off it and thinning; they flare on each touch.
        Vec3 rise = f.rise();
        int curls = Math.max(2, Math.min(6, (int) Math.round(radius * 4.0)));
        for (int c = 0; c < curls; c++) {
            double cycle = (time * 0.011 + ThermalMotion.random(seed, c + 120)) % 1.0;
            double angle = c * GOLDEN * 1.4 + seed + 0.5;
            double r = radius * 0.55 * ThermalMotion.random(seed, c + 130);
            if (!f.inside(angle, r)) continue;
            Vec3 root = f.at(angle, r, 0.02);
            double tall = (0.35 + 0.3 * size) * (0.4 + 0.6 * cycle) * (1.0 + 0.6 * flare);
            List<Vec3> curl = new ArrayList<>(8);
            for (int k = 0; k <= 7; k++) {
                double s = k / 7.0;
                double twist = angle + s * 2.6 + time * 0.03;
                curl.add(root.add(rise.scale(s * tall)).add(f.out(twist).scale(0.08 * s * (1.0 + cycle))));
            }
            float fade = a * (float) (0.6 * Math.sin(Math.PI * cycle) + 0.3 * flare);
            ribbonPath(p, ink, curl, eye, 0.07, 0.025, INK_LINE, seed + 140 + c, INK, fade);
            card(p, ink, curl.getLast(), right, up, 0.09 + 0.1 * cycle, 0.09 + 0.1 * cycle, UMBRA_WISP, seed + 150 + c, INK, fade * 0.6F);
        }

        // 5. Each touch: a ring of ink running out over the surface.
        if (flare > 0.0) {
            double run = 1.0 - flare;
            double ring = radius * (0.5 + 0.9 * HemoEasing.easeOutCubic(run));
            ribbonPath(p, ink, circle(f, ring, 0.02, seed, 32), eye, 0.09 * flare + 0.02, INK_LINE, seed + 170, INK, a * (float) flare);
        }
    }

    // ── The cues ──

    /** The ink dropping in as a pool turns, or a body touched standing in the shade; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (TenebrisWakingRules.touchCue(packet.count())) touch(packet, p, ink, eye, right, up, time, age, alpha);
        else drop(packet, p, ink, eye, right, up, time, age, alpha);
    }

    /** The ink dropping in: a blot blooms from the middle, threads shoot across the surface, a tongue of ink leaps and falls. */
    private static void drop(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(TenebrisWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        double radius = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.45) / 0.55)));

        // The blot blooming out of the middle, overshooting and settling.
        double bloom = HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0));
        double settle = 1.0 + 0.3 * Math.sin(Math.PI * Math.min(1.0, age / 10.0));
        flat(p, ink, f, f.normal.scale(0.02), radius * (0.2 + 0.9 * bloom) * settle, VOID, seed, INK, fade);
        // Threads shooting out across the surface.
        double shoot = HemoEasing.easeOutCubic(Math.min(1.0, age / 8.0));
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI * 2 / 10 + seed + 0.2 * Math.sin(i * 3.1);
            double reach = radius * (1.1 + 0.7 * ThermalMotion.random(seed, i)) * shoot;
            List<Vec3> thread = thread(f, angle, radius * 0.2, Math.max(radius * 0.25, reach), seed + i);
            ribbonPath(p, ink, thread, eye, 0.09, 0.015, INK_LINE, seed + 10 + i, INK, fade);
            flat(p, ink, f, thread.getLast().add(f.normal.scale(0.012)), 0.04 + 0.03 * shoot, VOID, seed + 20 + i, INK, fade);
        }
        // A tongue of ink leaping up out of it and falling back.
        double leap = Math.sin(Math.PI * Math.min(1.0, age / (life * 0.6)));
        if (leap > 0.01) {
            List<Vec3> tongue = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0;
                tongue.add(rise.scale(s * (0.5 + 0.6 * radius) * leap).add(f.out(seed + s * 3.0).scale(0.1 * s * leap)));
            }
            ribbonPath(p, ink, tongue, eye, 0.16 * leap + 0.03, 0.04, INK_LINE, seed + 40, INK, fade);
            ribbonPath(p, ink, tongue, eye, 0.035, 0.01, CUT, seed + 41, INK, fade * 0.6F);
            card(p, ink, tongue.getLast(), right, up, 0.14 * leap, 0.14 * leap, VOID, seed + 42, INK, fade);
        }
        // Shade rolling off the rim as the ink settles.
        double roll = HemoEasing.easeOutCubic(t);
        for (int i = 0; i < 6; i++) {
            double angle = i * GOLDEN + seed + 1.0;
            Vec3 at = f.at(angle, radius * (0.6 + 0.6 * roll), 0.05).add(rise.scale(0.08 + 0.25 * roll));
            double cloud = 0.25 + 0.35 * roll;
            card(p, ink, at, right, up, cloud, cloud, UMBRA_WISP, seed + 50 + i, INK, alpha * (float) (0.55 * (1.0 - t)));
        }
    }

    /** A body Obscured where it stands in the shade: ink climbs its legs to its face and a band of it crosses its eyes. */
    private static void touch(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double half = Math.max(0.2, packet.radius());
        double tall = Math.max(0.5, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double creep = HemoEasing.easeOutCubic(Math.min(1.0, age / 9.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.55) / 0.45)));
        TurnedPoolFrame floor = new TurnedPoolFrame(Direction.UP);

        // The shade pooling under it.
        flat(p, ink, floor, new Vec3(0, 0.02, 0), half * (1.3 + 0.4 * creep), VOID, seed, INK, fade * 0.8F);
        // Ink climbing the legs to the face.
        double eyes = tall * 0.86;
        for (int i = 0; i < 4; i++) {
            double start = i * Math.PI / 2 + seed;
            List<Vec3> climb = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0 * creep;
                double angle = start + s * 2.2;
                climb.add(new Vec3(Math.cos(angle) * half * 1.06, 0.03 + s * eyes, Math.sin(angle) * half * 1.06));
            }
            ribbonPath(p, ink, climb, eye, 0.06, 0.025, INK_LINE, seed + 10 + i, INK, fade);
        }
        // The band across the eyes once the ink has climbed.
        double band = HemoEasing.smoothstep(HemoEasing.clamp01((age - 6.0) / 5.0));
        if (band > 0.01) {
            List<Vec3> loop = new ArrayList<>(17);
            for (int k = 0; k <= 16; k++) {
                double angle = k * Math.PI * 2 / 16 + seed;
                loop.add(new Vec3(Math.cos(angle) * half * 1.12, eyes + 0.02 * Math.sin(angle * 2 + time * 0.2), Math.sin(angle) * half * 1.12));
            }
            ribbonPath(p, ink, loop, eye, 0.07 * band, INK_LINE, seed + 20, INK, fade);
            ribbonPath(p, ink, loop, eye, 0.02 * band, CUT, seed + 21, INK, fade * 0.5F);
        }
    }

    // ── Helpers ──

    /** A thread of ink over the plane from {@code from} to {@code to} out along {@code angle}, wandering; not cut at the footprint. */
    static List<Vec3> thread(TurnedPoolFrame f, double angle, double from, double to, int seed) {
        List<Vec3> spine = new ArrayList<>(9);
        Vec3 across = f.out(angle + Math.PI / 2);
        for (int k = 0; k <= 8; k++) {
            double s = k / 8.0;
            double r = from + (to - from) * s;
            double wander = Math.sin(s * 6.0 + seed * 1.3) * 0.12 * (to - from) * s;
            spine.add(f.at(angle, r, 0.016).add(across.scale(wander)));
        }
        return spine;
    }

    /** A ring of {@code points} round the frame's middle at {@code radius}, {@code lift} off it, its edge a little ragged. */
    static List<Vec3> circle(TurnedPoolFrame f, double radius, double lift, int seed, int points) {
        List<Vec3> ring = new ArrayList<>(points + 1);
        for (int k = 0; k <= points; k++) {
            double angle = k * Math.PI * 2 / points;
            double ragged = 1.0 + 0.06 * Math.sin(angle * 5 + seed) + 0.04 * Math.sin(angle * 9 + seed * 2);
            ring.add(f.at(angle, radius * ragged, lift));
        }
        return ring;
    }

    /** A flat card lying in the frame's plane at {@code at}. */
    static void flat(PoseStack p, VertexConsumer v, TurnedPoolFrame f, Vec3 at, double size, int shape, int seed, int color, float alpha) {
        card(p, v, at, f.u, f.w, size, size, shape, seed, color, alpha);
    }
}
