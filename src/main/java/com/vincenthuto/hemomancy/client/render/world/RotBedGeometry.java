package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Mortem blood woken (ground blood, stage 3): a turned pool rotting where it lies, and the two short cues round it, on
 * the Mortem material. Not flesh and not iron: the pool goes to rot, a bed of sludge and pale mold out of which small
 * fruiting caps push, back to front:
 * <ol>
 * <li>the sludge: overlapping patches of rot with hyphae grown over them, darkening the blood;</li>
 * <li>rot veins wandering out from the middle to the rim, forking, a fuzz of pale mold along them;</li>
 * <li>clusters of small caps on pale stalks, rising out of the bed in the first ticks and withering at the end, turning
 * up off a wall and hanging under a ceiling;</li>
 * <li>spores: every {@link MortemWakingRules#ROT_GAP} ticks the caps puff (the touch), and motes drift up off the bed.</li>
 * </ol>
 * The turn ({@code WOKEN_ROT}, a burst from the anchor) throws the rot out from the middle: a dark ring running out, the
 * sludge blooming, caps shooting up and a cloud of spores; a body touched standing in the rot gets hyphae creeping up its
 * legs, mold fuzz on them and a puff at its shins.
 */
final class RotBedGeometry {
    private static final int TINT = 0xFFFFFF, CLOT = 0x7A1020;
    /**
     * The Mortem shader's shapes: sludge with hyphae over it, a cap's shell, a tan fungal blob, a ragged tuft of pale mold
     * and the pale flesh of a cap (21 and 22, woken rot's own).
     */
    static final int SLUDGE = 8, MOLD = 21, FLESH = 22;
    private static final double GOLDEN = 2.39996;
    /** Ticks the caps take to rise, and to wither at the end of the rot. */
    private static final double RISE_TICKS = 16.0, WITHER_TICKS = 14.0;
    /** A puff of spores after each touch lasts this long. */
    private static final double PUFF_TICKS = 12.0;

    private RotBedGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_ROT;
    }

    // ── The rotting bed ──

    /**
     * A turned pool's rot, points as offsets from the pool's anchor: {@code cells} are the footprint the pool is drawn on,
     * {@code radius} its drawn radius, {@code time} the level clock with the partial tick.
     */
    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        VertexConsumer rot = batch.vertices(LuxUmbraBatch.Material.MORTEM);
        double elapsed = time - (pool.turnedUntil() - MortemWakingRules.ROT_TICKS);
        double left = pool.turnedUntil() - time;
        double grow = HemoEasing.smoothstep(HemoEasing.clamp01(elapsed / RISE_TICKS));
        double wither = 1.0 - HemoEasing.smoothstep(HemoEasing.clamp01(left / WITHER_TICKS));
        double envelope = grow * (1.0 - 0.7 * wither);
        if (envelope <= 0.002) return;
        float a = (float) envelope;
        int seed = Math.floorMod(pool.seed(), 113);
        TurnedPoolFrame f = new TurnedPoolFrame(pool, cells);
        double size = Math.min(1.0, radius);
        double since = elapsed - Math.floor(elapsed / MortemWakingRules.ROT_GAP) * MortemWakingRules.ROT_GAP;

        // 1. The sludge: overlapping patches of rot, the middle first, spreading to the rim as it grows.
        int patches = Math.max(4, Math.min(14, (int) Math.round(radius * 9.0)));
        for (int i = 0; i < patches; i++) {
            double rim = Math.sqrt((i + 0.5) / patches);
            double r = radius * 0.8 * rim * grow;
            double angle = i * GOLDEN + seed;
            if (!f.inside(angle, r)) continue;
            double s = (0.22 + 0.2 * ThermalMotion.random(seed, i) + 0.18 * size) * (0.4 + 0.6 * grow);
            flat(p, rot, f, f.at(angle, r, 0.012 + 0.001 * i), s, SLUDGE, seed + i, TINT, a * 0.9F);
        }

        // 2. Rot veins out to the rim, forking, with mold along them.
        int veins = Math.max(5, Math.min(11, (int) Math.round(radius * 8.0)));
        for (int i = 0; i < veins; i++) {
            double angle = i * Math.PI * 2 / veins + seed + 0.3 * Math.sin(i * 2.3 + seed);
            double reach = radius * (0.7 + 0.25 * ThermalMotion.random(seed, i + 30)) * grow;
            List<Vec3> vein = vein(f, angle, 0.05, reach, seed + i);
            ribbonPath(p, rot, vein, eye, 0.045 + 0.02 * size, 0.012, RIBBON, seed + 40 + i, TINT, a);
            if (vein.size() > 4) {
                double fork = angle + (i % 2 == 0 ? 0.6 : -0.6);
                List<Vec3> branch = vein(f, fork, reach * 0.45, reach * 0.85, seed + 60 + i);
                if (branch.size() >= 2) {
                    branch.set(0, vein.get(vein.size() / 2));
                    ribbonPath(p, rot, branch, eye, 0.03, 0.008, RIBBON, seed + 80 + i, TINT, a * 0.9F);
                }
            }
            for (int k = 1; k < vein.size(); k += 2) {
                double fuzz = (0.06 + 0.05 * ThermalMotion.random(seed + i, k)) * (0.7 + 0.3 * size) * grow;
                card(p, rot, vein.get(k).add(f.normal.scale(0.035)), right, up, fuzz, fuzz * 0.85, MOLD, seed + 100 + i * 7 + k, TINT, a * 0.9F);
            }
        }

        // 3. The caps: clusters pushing up out of the bed, swaying, withering at the end.
        Vec3 rise = f.rise();
        int clusters = Math.max(2, Math.min(8, (int) Math.round(radius * 5.5)));
        for (int c = 0; c < clusters; c++) {
            double angle = c * GOLDEN * 1.3 + seed + 0.7;
            double r = radius * (0.12 + 0.6 * ThermalMotion.random(seed, c + 150));
            if (!f.inside(angle, r)) continue;
            Vec3 root = f.at(angle, r, 0.01);
            int caps = 2 + (int) Math.floor(ThermalMotion.random(seed, c + 170) * 2.99);
            for (int k = 0; k < caps; k++) {
                int s = seed + 200 + c * 5 + k;
                double own = HemoEasing.smoothstep(HemoEasing.clamp01((elapsed - k * 2.5 - c) / RISE_TICKS));
                if (own <= 0.01) continue;
                Vec3 lean = f.out(angle + (k - 1) * 0.9).scale(0.35 + 0.25 * k);
                double sway = Math.sin(time * 0.08 + s) * 0.06;
                Vec3 dir = rise.add(lean).add(f.out(angle + 1.57).scale(sway)).normalize();
                double tall = (0.18 + 0.14 * ThermalMotion.random(s, 1) + 0.12 * size) * (k == 0 ? 1.3 : 0.9) * own * (1.0 - 0.45 * wither);
                double width = (0.1 + 0.06 * ThermalMotion.random(s, 2) + 0.06 * size) * (k == 0 ? 1.35 : 1.0) * own;
                // A withering cap droops toward the bed.
                Vec3 droop = dir.lerp(rise.scale(-1).add(lean), 0.35 * wither).normalize();
                double puff = since < PUFF_TICKS ? Math.sin(Math.PI * since / PUFF_TICKS) : 0.0;
                cap(p, rot, eye, right, up, root.add(f.out(angle + k).scale(0.04 * k)), droop, tall, width * (1.0 - 0.12 * puff), s, a);
            }
            // Mold matting the cluster's foot.
            for (int k = 0; k < 4; k++) {
                Vec3 at = root.add(f.out(angle + k * 1.6).scale(0.06 + 0.03 * k)).add(f.normal.scale(0.03));
                card(p, rot, at, right, up, 0.09 * (0.5 + 0.5 * grow), 0.075 * (0.5 + 0.5 * grow), MOLD, seed + 260 + c * 4 + k, TINT, a * 0.95F);
            }
        }

        // 4. Spores: a puff off every cluster after each touch, and motes drifting up off the bed.
        if (since < PUFF_TICKS * 1.6 && elapsed > RISE_TICKS * 0.5) {
            double run = since / (PUFF_TICKS * 1.6);
            for (int c = 0; c < clusters; c++) {
                double angle = c * GOLDEN * 1.3 + seed + 0.7;
                double r = radius * (0.12 + 0.6 * ThermalMotion.random(seed, c + 150));
                if (!f.inside(angle, r)) continue;
                Vec3 at = f.at(angle, r, 0.18).add(rise.scale(0.1 + 0.45 * run));
                double cloud = 0.16 + 0.35 * HemoEasing.easeOutCubic(run);
                card(p, rot, at, right, up, cloud, cloud, WISP, seed + 300 + c, TINT, a * (float) (0.75 * (1.0 - run)));
                card(p, rot, at.add(rise.scale(0.06)), right, up, cloud * 0.6, cloud * 0.6, MOLD, seed + 320 + c, TINT,
                        a * (float) (0.35 * (1.0 - run)));
            }
        }
        int motes = Math.max(4, Math.min(12, (int) Math.round(radius * 8.0)));
        for (int i = 0; i < motes; i++) {
            double cycle = ((time * 0.012 + ThermalMotion.random(seed, i + 400)) % 1.0);
            double angle = i * GOLDEN + seed + 2.0;
            double r = radius * 0.75 * ThermalMotion.random(seed, i + 420);
            if (!f.inside(angle, r)) continue;
            Vec3 at = f.at(angle, r, 0.05).add(rise.scale(cycle * (0.6 + 0.4 * size)))
                    .add(f.out(angle + 1.57).scale(Math.sin(time * 0.05 + i) * 0.08 * cycle));
            card(p, rot, at, right, up, 0.03, 0.03, MOLD, seed + 440 + i, TINT, a * (float) Math.sin(Math.PI * cycle));
        }
    }

    /**
     * One small fruiting cap from {@code base} along {@code dir}, {@code tall} high and {@code width} across: a pale stalk
     * over a dark rot ribbon, the cap's dark gills, its pale top and its shell seen from the side.
     */
    static void cap(PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up, Vec3 base, Vec3 dir, double tall, double width,
            int seed, float alpha) {
        if (tall <= 0.01 || width <= 0.01 || alpha <= 0.003F) return;
        Vec3 bend = (Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).cross(dir).normalize();
        Vec3 top = base.add(dir.scale(tall));
        Vec3 mid = base.lerp(top, 0.5).add(bend.scale(Math.sin(seed) * tall * 0.12));
        List<Vec3> stalk = List.of(base, mid, top);
        ribbonPath(p, rot, stalk, eye, width * 0.26, width * 0.16, RIBBON, seed, TINT, alpha);
        for (int k = 0; k < 3; k++) {
            Vec3 at = base.lerp(top, 0.15 + 0.3 * k);
            card(p, rot, at, right, up, width * 0.2, width * 0.24, FLESH, seed + 1 + k, TINT, alpha);
        }
        Vec3 a = bend, b = dir.cross(bend).normalize();
        // The gills under the cap, the cap's pale top seen from above and its domed flesh seen from the side.
        card(p, rot, top.subtract(dir.scale(width * 0.1)), a, b, width * 0.95, width * 0.95, POOL, seed + 5, CLOT, alpha);
        card(p, rot, top.add(dir.scale(width * 0.06)), a, b, width, width, FLESH, seed + 6, TINT, alpha);
        Vec3 shell = top.add(dir.scale(width * 0.22));
        card(p, rot, shell, right, up, width * 1.05, width * 0.5, FLESH, seed + 7, TINT, alpha);
        card(p, rot, shell.subtract(dir.scale(width * 0.12)), right, up, width * 1.1, width * 0.22, POOL, seed + 8, CLOT, alpha * 0.85F);
    }

    /** A rot vein's spine over the plane from {@code from} to {@code to} out along {@code angle}, cut where the footprint ends. */
    private static List<Vec3> vein(TurnedPoolFrame f, double angle, double from, double to, int seed) {
        List<Vec3> spine = new ArrayList<>(10);
        Vec3 across = f.out(angle + Math.PI / 2);
        for (int k = 0; k <= 8; k++) {
            double t = k / 8.0;
            double r = from + (to - from) * t;
            double wander = Math.sin(t * 7.0 + seed * 1.7) * 0.09 * (to - from) * t;
            double du = Math.cos(angle) * r - Math.sin(angle) * wander, dv = Math.sin(angle) * r + Math.cos(angle) * wander;
            if (!f.inside(Math.atan2(dv, du), Math.hypot(du, dv))) break;
            spine.add(f.at(angle, r, 0.02).add(across.scale(wander)));
        }
        return spine;
    }

    /** A flat card lying in the frame's plane at {@code at}. */
    private static void flat(PoseStack p, VertexConsumer v, TurnedPoolFrame f, Vec3 at, double size, int shape, int seed, int color, float alpha) {
        card(p, v, at, f.u, f.w, size, size, shape, seed, color, alpha);
    }

    // ── The cues ──

    /** The rot spreading as a pool turns, or a body touched standing in one; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (MortemWakingRules.touchCue(packet.count())) touch(packet, p, rot, eye, right, up, time, age, alpha);
        else spread(packet, p, rot, eye, right, up, time, age, alpha);
    }

    /**
     * The pool going to rot: a dark ring runs out across the surface, the sludge blooms from the middle, a ring of caps
     * shoots up and sinks back into the bed, and a cloud of spores rolls up off it.
     */
    private static void spread(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        Direction facing = Direction.from3DDataValue(MortemWakingRules.facingOf(packet.count()));
        TurnedPoolFrame f = new TurnedPoolFrame(facing);
        Vec3 rise = f.rise();
        double radius = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.5) / 0.5)));

        // The dark ring running out, and the sludge blooming behind it.
        double ringT = HemoEasing.easeOutCubic(Math.min(1.0, age / (life * 0.6)));
        double ring = radius * (0.2 + 1.3 * ringT) / 0.76;
        Vec3 c = f.normal.scale(0.02);
        surface(p, rot, c.subtract(f.u.scale(ring)).subtract(f.w.scale(ring)), c.add(f.u.scale(ring)).subtract(f.w.scale(ring)),
                c.add(f.u.scale(ring)).add(f.w.scale(ring)), c.subtract(f.u.scale(ring)).add(f.w.scale(ring)), RIPPLE, seed, TINT,
                alpha * (float) (1.0 - ringT));
        double bloom = radius * (0.3 + 0.9 * ringT);
        card(p, rot, f.normal.scale(0.015), f.u, f.w, bloom, bloom, SLUDGE, seed + 1, TINT, fade);

        // Hyphae shooting out from the middle.
        double shoot = HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0));
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI * 2 / 9 + seed;
            List<Vec3> line = new ArrayList<>(6);
            for (int k = 0; k <= 5; k++) {
                double s = k / 5.0;
                line.add(f.at(angle + Math.sin(s * 5 + i) * 0.15, radius * 1.1 * shoot * s, 0.03));
            }
            ribbonPath(p, rot, line, eye, 0.06, 0.012, RIBBON, seed + 10 + i, TINT, fade);
            card(p, rot, line.getLast().add(f.normal.scale(0.03)), right, up, 0.11, 0.1, MOLD, seed + 20 + i, TINT, fade);
        }

        // A ring of caps shooting up and sinking back.
        double pop = Math.sin(Math.PI * Math.min(1.0, age / (life * 0.7)));
        for (int i = 0; i < 7; i++) {
            double angle = i * GOLDEN + seed;
            double r = radius * (0.25 + 0.5 * ThermalMotion.random(seed, i));
            Vec3 dir = rise.add(f.out(angle).scale(0.45)).normalize();
            cap(p, rot, eye, right, up, f.at(angle, r, 0.01), dir, (0.25 + 0.15 * ThermalMotion.random(seed, i + 9)) * pop,
                    (0.12 + 0.06 * ThermalMotion.random(seed, i + 19)) * pop, seed + 40 + i, fade);
        }

        // The spore cloud rolling up off it.
        double roll = HemoEasing.easeOutCubic(Math.min(1.0, age / life));
        for (int i = 0; i < 7; i++) {
            double angle = i * GOLDEN + seed + 1.0;
            Vec3 at = f.at(angle, radius * 0.5 * roll, 0.1).add(rise.scale(0.2 + 0.9 * roll + 0.1 * i));
            double cloud = (0.3 + 0.5 * roll) * (0.7 + 0.3 * ThermalMotion.random(seed, i + 50));
            card(p, rot, at, right, up, cloud, cloud, WISP, seed + 60 + i, TINT, alpha * (float) (0.85 * (1.0 - t)));
        }
        for (int i = 0; i < 14; i++) {
            double angle = i * GOLDEN + seed + 3.0;
            Vec3 at = f.at(angle, radius * (0.3 + 0.9 * roll) * ThermalMotion.random(seed, i + 70), 0.05)
                    .add(rise.scale((0.3 + 0.8 * ThermalMotion.random(seed, i + 90)) * roll));
            card(p, rot, at, right, up, 0.045, 0.045, MOLD, seed + 80 + i, TINT, fade);
        }
    }

    /** A body touched where it stands in the rot: hyphae creep up its legs, mold fuzzes over them, spores puff at its shins. */
    private static void touch(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double half = Math.max(0.2, packet.radius());
        double tall = Math.max(0.5, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double creep = HemoEasing.easeOutCubic(Math.min(1.0, age / 8.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.55) / 0.45)));

        // The rot staining the ground under it.
        card(p, rot, new Vec3(0, 0.03, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), half * (1.4 + 0.5 * creep), half * (1.4 + 0.5 * creep),
                SLUDGE, seed, TINT, fade);
        // Hyphae creeping up the legs, mold fuzzing along them.
        for (int i = 0; i < 5; i++) {
            double start = i * Math.PI * 2 / 5 + seed;
            List<Vec3> creepers = new ArrayList<>(8);
            for (int k = 0; k <= 7; k++) {
                double s = k / 7.0 * creep;
                double angle = start + Math.sin(s * 4 + i) * 0.5;
                double r = half * (1.02 + 0.05 * Math.sin(s * 9 + i));
                creepers.add(new Vec3(Math.cos(angle) * r, 0.03 + s * tall * 0.45, Math.sin(angle) * r));
            }
            ribbonPath(p, rot, creepers, eye, 0.05, 0.018, RIBBON, seed + 10 + i, TINT, fade);
            for (int k = 2; k < creepers.size(); k += 2) {
                card(p, rot, creepers.get(k), right, up, 0.08, 0.07, MOLD, seed + 20 + i * 4 + k, TINT, fade * 0.9F);
            }
        }
        // The puff at its shins.
        double puff = HemoEasing.easeOutCubic(Math.min(1.0, age / life));
        for (int i = 0; i < 4; i++) {
            double angle = i * 1.57 + seed;
            Vec3 at = new Vec3(Math.cos(angle) * half * (1.0 + puff), 0.15 + 0.35 * puff, Math.sin(angle) * half * (1.0 + puff));
            card(p, rot, at, right, up, 0.18 + 0.2 * puff, 0.18 + 0.2 * puff, WISP, seed + 50 + i, TINT, alpha * (float) (0.7 * (1.0 - t)));
        }
        card(p, rot, new Vec3(0, tall * 0.2, 0), right, up, half * 0.9, half * 0.9, FOCUS, seed + 60, CLOT, fade * 0.35F);
    }
}
