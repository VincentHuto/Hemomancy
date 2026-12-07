package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Congeatio blood woken (ground blood, stage 3): a turned pool glazed where it lies, and the glaze skinning over as it
 * turns, on the cruor and rime materials. Not rot and not iron: the blood sets to a slick of frozen glass, back to front:
 * <ol>
 * <li>the glaze: a pane of frosted cruor over every cell of the footprint, its cracks lit, the blood dark under it;</li>
 * <li>frost creeping in from the rim, a ring of white crust, and short rime needles standing round the edge;</li>
 * <li>a glint sliding across the pane, and a cold haze lying low over it.</li>
 * </ol>
 * The turn ({@code WOKEN_GLAZE}, a burst from the anchor) skins the pool over from the middle: a ring of frost runs out,
 * cracks shoot across it, needles pop up at the rim and a puff of frost rolls off.
 */
final class GlazeGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** The cruor and rime shaders' shapes: a frost spread (revealed by its alpha), a lit solid and a frosted translucent one. */
    static final int FROST = POOL, SOLID = 3, FROSTED = ThermalGeometry.FROST_STRAND;
    private static final double GOLDEN = 2.39996;
    /** Ticks the glaze takes to set, and to thaw at the end of its turn. */
    private static final double SET_TICKS = 8.0, THAW_TICKS = 16.0;

    private GlazeGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_GLAZE;
    }

    // ── The glazed pool ──

    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        VertexConsumer cruor = batch.vertices(LuxUmbraBatch.Material.CRUOR);
        VertexConsumer rime = batch.vertices(LuxUmbraBatch.Material.RIME);
        double elapsed = time - (pool.turnedUntil() - CongeatioWakingRules.GLAZE_TICKS);
        double left = pool.turnedUntil() - time;
        double set = HemoEasing.smoothstep(HemoEasing.clamp01(elapsed / SET_TICKS));
        double thaw = 1.0 - HemoEasing.smoothstep(HemoEasing.clamp01(left / THAW_TICKS));
        double envelope = set * (1.0 - thaw);
        if (envelope <= 0.002) return;
        float a = (float) envelope;
        int seed = Math.floorMod(pool.seed(), 113);
        TurnedPoolFrame f = new TurnedPoolFrame(pool, cells);
        double size = Math.min(1.0, radius);

        // 1. The glaze: overlapping skins of frost over the blood, the middle first, and cracks running through them.
        int skins = Math.max(4, Math.min(16, (int) Math.round(radius * 10.0)));
        for (int i = 0; i < skins; i++) {
            double ring = Math.sqrt((i + 0.5) / skins);
            double r = radius * 0.72 * ring;
            double angle = i * GOLDEN + seed;
            if (!f.inside(angle, r)) continue;
            double skin = (0.24 + 0.16 * ThermalMotion.random(seed, i) + 0.16 * size) * (0.5 + 0.5 * set);
            card(p, rime, f.at(angle, r, 0.02 + 0.001 * i), f.u, f.w, skin, skin, FROST, seed + i, TINT, a * 0.8F);
        }
        int cracks = Math.max(5, Math.min(12, (int) Math.round(radius * 8.0)));
        for (int i = 0; i < cracks; i++) {
            double angle = i * Math.PI * 2 / cracks + seed + 0.3 * Math.sin(i * 2.3);
            List<Vec3> crack = new ArrayList<>(7);
            for (int k = 0; k <= 6; k++) {
                double r = radius * 0.85 * k / 6.0 * set;
                double bend = angle + Math.sin(k * 1.9 + i) * 0.14;
                if (!f.inside(bend, r)) break;
                crack.add(f.at(bend, r, 0.03));
            }
            ribbonPath(p, rime, crack, eye, 0.03 + 0.01 * size, 0.008, FROSTED, seed + 20 + i, TINT, a);
            if (crack.size() > 3) {
                double fork = angle + (i % 2 == 0 ? 0.5 : -0.5);
                Vec3 from = crack.get(crack.size() / 2);
                Vec3 to = f.at(fork, radius * 0.7 * set, 0.03);
                double du = to.subtract(f.plane).dot(f.u), dv = to.subtract(f.plane).dot(f.w);
                if (f.inside(Math.atan2(dv, du), Math.hypot(du, dv)))
                    ribbonPath(p, rime, List.of(from, from.lerp(to, 0.5), to), eye, 0.02, 0.005, FROSTED, seed + 40 + i, TINT, a * 0.9F);
            }
        }
        // 2. The crust at the rim and the needles standing round it.
        int rim = Math.max(10, Math.min(30, (int) Math.round(radius * 18.0)));
        Vec3 rise = f.rise();
        for (int i = 0; i < rim; i++) {
            double angle = i * Math.PI * 2 / rim + seed + 0.2 * Math.sin(i * 1.9);
            double r = radius * (0.82 + 0.12 * ThermalMotion.random(seed, i));
            if (!f.inside(angle, r)) continue;
            Vec3 at = f.at(angle, r, 0.03);
            double crust = (0.12 + 0.08 * ThermalMotion.random(seed, i + 40)) * (0.6 + 0.4 * size);
            card(p, rime, at, f.u, f.w, crust, crust, FROST, seed + 50 + i, TINT, a);
            if (i % 2 == 0) {
                double tall = (0.1 + 0.12 * ThermalMotion.random(seed, i + 80)) * set * (1.0 - 0.6 * thaw);
                Vec3 dir = rise.add(f.out(angle).scale(0.45)).normalize();
                Vec3 tip = at.add(dir.scale(tall));
                ribbonPath(p, cruor, List.of(at, at.lerp(tip, 0.5), tip), eye, 0.035, 0.002, FROSTED, seed + 90 + i, TINT, a);
                ribbonPath(p, cruor, List.of(at, tip), eye, 0.012, 0.001, FROSTED, seed + 120 + i, CORE, a);
            }
        }
        // 3. A glint sliding across the pane, and a cold haze lying low over it.
        double sweep = ((time * 0.02 + seed * 0.13) % 1.0) * 2.4 - 1.2;
        double glintAngle = seed * 0.37;
        Vec3 along = f.out(glintAngle), across = f.out(glintAngle + Math.PI / 2);
        List<Vec3> glint = new ArrayList<>(5);
        for (int k = -2; k <= 2; k++) {
            double r = radius * 0.7 * k / 2.0;
            double off = radius * sweep;
            double du = along.dot(f.u) * r + across.dot(f.u) * off, dv = along.dot(f.w) * r + across.dot(f.w) * off;
            if (!f.inside(Math.atan2(dv, du), Math.hypot(du, dv))) continue;
            glint.add(f.plane.add(along.scale(r)).add(across.scale(off)).add(f.normal.scale(0.035)));
        }
        if (glint.size() >= 2) ribbonPath(p, rime, glint, eye, 0.05 * size + 0.02, FROSTED, seed + 200, TINT, a * 0.8F);
        int haze = Math.max(3, Math.min(8, (int) Math.round(radius * 5.0)));
        for (int i = 0; i < haze; i++) {
            double cycle = ((time * 0.01 + ThermalMotion.random(seed, i + 300)) % 1.0);
            double angle = i * GOLDEN + seed;
            double r = radius * 0.6 * ThermalMotion.random(seed, i + 310);
            if (!f.inside(angle, r)) continue;
            Vec3 at = f.at(angle, r + cycle * 0.3, 0.08 + 0.15 * cycle);
            double puff = 0.25 + 0.25 * cycle;
            card(p, rime, at, right, up, puff, puff * 0.6, WISP, seed + 320 + i, TINT, a * (float) (0.5 * Math.sin(Math.PI * cycle)));
        }
        // The blood darkening under the ice at the heart.
        card(p, cruor, f.at(0, 0, 0.01), f.u, f.w, radius * 0.45, radius * 0.45, SOLID, seed + 400, CLOT, a * 0.4F);
    }

    // ── The turn ──

    /** The pool skinning over: frost runs out from the middle, cracks shoot across, needles pop up and frost rolls off. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor, VertexConsumer rime, Vec3 eye, Vec3 right,
            Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(CongeatioWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        double radius = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.45) / 0.55)));
        double run = HemoEasing.easeOutCubic(Math.min(1.0, age / (life * 0.5)));

        // The frost running out from the middle, white at its edge.
        double spread = radius * (0.25 + 1.0 * run);
        card(p, rime, f.normal.scale(0.03), f.u, f.w, spread, spread, FROST, seed, TINT, fade);
        // Cracks shooting across it.
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI * 2 / 10 + seed + 0.3 * Math.sin(i * 2.7);
            List<Vec3> crack = new ArrayList<>(6);
            for (int k = 0; k <= 5; k++) {
                double s = k / 5.0;
                crack.add(f.at(angle + Math.sin(s * 6 + i) * 0.12, spread * 1.05 * s, 0.04));
            }
            ribbonPath(p, rime, crack, eye, 0.035, 0.008, FROSTED, seed + 10 + i, TINT, fade);
        }
        // Needles popping up at the running edge.
        double pop = Math.sin(Math.PI * Math.min(1.0, age / (life * 0.6)));
        for (int i = 0; i < 12; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 at = f.at(angle, spread * (0.85 + 0.1 * ThermalMotion.random(seed, i)), 0.02);
            Vec3 tip = at.add(rise.add(f.out(angle).scale(0.6)).normalize().scale((0.18 + 0.15 * ThermalMotion.random(seed, i + 20)) * pop));
            ribbonPath(p, cruor, List.of(at, at.lerp(tip, 0.5), tip), eye, 0.05, 0.002, FROSTED, seed + 30 + i, TINT, fade);
            ribbonPath(p, cruor, List.of(at, tip), eye, 0.016, 0.001, SOLID, seed + 50 + i, CLOT, fade);
        }
        // The frost rolling off it.
        double roll = HemoEasing.easeOutCubic(Math.min(1.0, age / life));
        for (int i = 0; i < 7; i++) {
            double angle = i * GOLDEN + seed + 1.0;
            Vec3 at = f.at(angle, spread * 0.7, 0.1).add(rise.scale(0.15 + 0.4 * roll));
            double puff = 0.3 + 0.5 * roll;
            card(p, rime, at, right, up, puff, puff, WISP, seed + 70 + i, TINT, alpha * (float) (0.8 * (1.0 - t)));
        }
    }
}
