package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.SLASH;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WHITE_BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Lux blood woken (ground blood, stage 3): a turned pool become a lens of light, and its two short cues, on the Lux
 * material. Not glass and not flame: the blood has gone clear and bright and gathers the light to a point. Back to front:
 * <ol>
 * <li>the lens: a bright disc lying over the footprint, cut by facet lines from its heart to its rim, so it reads as a
 * ground lens and not a puddle;</li>
 * <li>caustics: rings of light running out from the heart over and over, as light through moving water;</li>
 * <li>the shaft: a column of light standing up out of the heart, a white filament at its core, and glints splitting at the
 * rim into white, gold and pale rose, the prism's colours.</li>
 * </ol>
 * The turn ({@code WOKEN_LENS}, a burst from the anchor) gathers the blood to a flash, throws a ring out over it and sends
 * the shaft up. A body lit standing in it is wound in a ring of light rising from its feet to its crown.
 */
final class LensPoolGeometry {
    static final int TINT = 0xFFFAEF, CORE = 0xFFD2C4, GOLD = 0xFFD27A;
    private static final double GOLDEN = 2.39996;
    /** Ticks the lens takes to gather, and to go dark at the end of the turn. */
    private static final double GATHER_TICKS = 6.0, DARK_TICKS = 12.0;

    private LensPoolGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_LENS;
    }

    // ── The lens ──

    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        double elapsed = time - (pool.turnedUntil() - LuxWakingRules.LIGHT_TICKS);
        double left = pool.turnedUntil() - time;
        double lit = HemoEasing.smoothstep(HemoEasing.clamp01(elapsed / GATHER_TICKS))
                * HemoEasing.smoothstep(HemoEasing.clamp01(left / DARK_TICKS));
        if (lit <= 0.002) return;
        VertexConsumer v = batch.vertices(LuxUmbraBatch.Material.LUX);
        float a = (float) lit;
        int seed = Math.floorMod(pool.seed(), 113);
        TurnedPoolFrame f = new TurnedPoolFrame(pool, cells);
        double size = Math.min(1.0, radius);
        Vec3 rise = f.rise();

        // 1. The lens: a bright disc over the blood, and facet lines from its heart to its rim.
        card(p, v, f.at(0, 0, 0.02), f.u, f.w, radius * 1.05, radius * 1.05, POOL, seed, TINT, a * 0.75F);
        card(p, v, f.at(0, 0, 0.03), f.u, f.w, radius * 0.75, radius * 0.75, FOCUS, seed + 1, CORE, a * 0.8F);
        int facets = 6;
        for (int i = 0; i < facets; i++) {
            double angle = i * Math.PI * 2 / facets + seed + time * 0.01;
            List<Vec3> facet = new ArrayList<>(4);
            for (int k = 0; k <= 3; k++) {
                double r = radius * 0.92 * k / 3.0;
                if (!f.inside(angle, r)) break;
                facet.add(f.at(angle, r, 0.04));
            }
            if (facet.size() >= 2) ribbonPath(p, v, facet, eye, 0.07 + 0.03 * size, 0.04, RIBBON, seed + 10 + i, TINT, a);
            // The facet's edge: a chord to the next spoke, so the lens reads cut, not round.
            double next = angle + Math.PI * 2 / facets, r = radius * 0.62;
            if (f.inside(angle, r) && f.inside(next, r))
                ribbonPath(p, v, List.of(f.at(angle, r, 0.04), f.at(next, r, 0.04)), eye, 0.05, RIBBON, seed + 20 + i, GOLD, a * 0.8F);
        }

        // 2. Caustics: rings running out from the heart, one after another.
        for (int i = 0; i < 3; i++) {
            double cycle = ((time * 0.035 + i / 3.0) % 1.0);
            double r = radius * (0.15 + 0.95 * cycle);
            float ring = a * (float) Math.sin(Math.PI * cycle) * 0.9F;
            if (f.inside(0, 0)) card(p, v, f.at(0, 0, 0.05 + 0.01 * i), f.u, f.w, r, r, RIPPLE, seed + 30 + i, i == 1 ? GOLD : TINT, ring);
        }

        // 3. The shaft standing up out of the heart, its white filament, and the prism's glints at the rim.
        double tall = 1.3 + 1.2 * size;
        double sway = 0.04 * Math.sin(time * 0.2 + seed);
        Vec3 base = f.at(0, 0, 0.05), top = base.add(rise.scale(tall)).add(f.u.scale(sway));
        List<Vec3> shaft = List.of(base, base.lerp(top, 0.33), base.lerp(top, 0.66), top);
        ribbonPath(p, v, shaft, eye, new double[] {radius * 0.85, radius * 0.7, radius * 0.5, radius * 0.25}, BEAM, seed + 40, TINT, a * 0.55F);
        ribbonPath(p, v, shaft, eye, 0.18 + 0.1 * size, 0.04, WHITE_BEAM, seed + 41, TINT, a * 0.9F);
        card(p, v, base.add(rise.scale(0.08)), right, up, 0.35 + 0.25 * size, 0.35 + 0.25 * size, FOCUS, seed + 42, TINT, a);
        int glints = Math.max(4, Math.min(10, (int) Math.round(radius * 6)));
        int[] spectrum = {TINT, GOLD, CORE};
        for (int i = 0; i < glints; i++) {
            double angle = i * GOLDEN + seed;
            double r = radius * (0.85 + 0.1 * ThermalMotion.random(seed, i));
            if (!f.inside(angle, r)) continue;
            float twinkle = (float) Math.pow(Math.max(0.0, Math.sin(time * 0.45 + i * 1.7 + seed)), 6.0);
            Vec3 at = f.at(angle, r, 0.08);
            card(p, v, at, right, up, 0.08 + 0.16 * twinkle, 0.08 + 0.16 * twinkle, FOCUS, seed + 50 + i, spectrum[i % 3], a * (0.4F + 0.6F * twinkle));
            if (twinkle > 0.2F) {
                for (int s = 0; s < 3; s++) {
                    Vec3 ray = rise.scale(0.6).add(f.out(angle + (s - 1) * 0.18).scale(0.8)).normalize();
                    ribbonPath(p, v, List.of(at, at.add(ray.scale(0.25 + 0.35 * twinkle))), eye, 0.035, 0.005, SLASH, seed + 60 + i * 3 + s,
                            spectrum[s], a * twinkle);
                }
            }
        }
    }

    // ── The cues ──

    /** The pool gathering to a lens, or a body lit where it stands; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0) return;
        if (LuxWakingRules.touchCue(packet.count())) lit(packet, p, v, eye, right, up, age, alpha);
        else gather(packet, p, v, eye, right, up, age, alpha);
    }

    /** The turn: the blood gathers to a flash, a ring runs out over it and the shaft shoots up. */
    private static void gather(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(LuxWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        double radius = Math.max(0.3, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float flash = (float) Math.max(0.0, 1.0 - age / 5.0);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.35) / 0.65)));
        double run = HemoEasing.easeOutCubic(Math.min(1.0, age / 8.0));
        card(p, v, f.normal.scale(0.1), right, up, 0.6 + 1.2 * flash, 0.6 + 1.2 * flash, FOCUS, seed, TINT, alpha * Math.max(flash, 0.3F));
        card(p, v, f.normal.scale(0.04), f.u, f.w, radius * (0.3 + 1.3 * run), radius * (0.3 + 1.3 * run), RIPPLE, seed + 1, TINT, fade);
        card(p, v, f.normal.scale(0.05), f.u, f.w, radius * (0.2 + 1.0 * run), radius * (0.2 + 1.0 * run), RIPPLE, seed + 2, GOLD, fade * 0.8F);
        Vec3 top = rise.scale(0.2 + 2.6 * run);
        ribbonPath(p, v, List.of(Vec3.ZERO, top.scale(0.5), top), eye, new double[] {radius * 0.8, radius * 0.6, radius * 0.25}, BEAM, seed + 3,
                TINT, fade * 0.7F);
        ribbonPath(p, v, List.of(Vec3.ZERO, top), eye, 0.3, 0.05, WHITE_BEAM, seed + 4, TINT, fade);
        // Rays fanned out over the pool as it gathers, split three ways at their tips.
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + seed;
            Vec3 at = f.at(angle, radius * 0.3, 0.06), tip = f.at(angle, radius * (0.6 + 0.9 * run), 0.06).add(rise.scale(0.25 * run));
            ribbonPath(p, v, List.of(at, tip), eye, 0.08, 0.01, SLASH, seed + 10 + i, i % 2 == 0 ? TINT : GOLD, fade);
        }
    }

    /** A body lit standing in the lens: a ring of light rising up it from its feet, a flare at its feet. */
    private static void lit(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double height = Math.max(0.5, packet.to().y - packet.from().y), half = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double climb = HemoEasing.easeInOutCubic(Math.min(1.0, age / (life * 0.7)));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.6) / 0.4)));
        Vec3 flat = new Vec3(1, 0, 0), deep = new Vec3(0, 0, 1);
        for (int i = 0; i < 2; i++) {
            double y = height * Math.max(0.0, climb - 0.25 * i);
            double r = half * (1.6 - 0.4 * climb);
            card(p, v, new Vec3(0, y, 0), flat, deep, r, r, RIPPLE, seed + i, i == 0 ? TINT : GOLD, fade);
        }
        card(p, v, new Vec3(0, 0.05, 0), flat, deep, half * 2.2, half * 2.2, FOCUS, seed + 3, TINT, fade * 0.6F);
        card(p, v, new Vec3(0, height * climb, 0), right, up, 0.3, 0.3, FOCUS, seed + 4, CORE, fade);
        ribbonPath(p, v, List.of(new Vec3(0, 0, 0), new Vec3(0, height * climb, 0)), eye, half * 1.3, half * 0.6, BEAM, seed + 5, TINT, fade * 0.5F);
    }
}
