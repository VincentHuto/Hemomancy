package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ANIMUS_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Animus blood woken (ground blood, stage 3): a turned pool beating where it lies, and the two short cues round it. Not
 * a flame and not a field: the pool is flesh, a bed of vessels round a swollen sac, and every
 * {@link AnimusWakingRules#BEAT_GAP} ticks it beats, lub and dub:
 * <ol>
 * <li>vessels run out from the sac to the rim over the footprint (only where the surface holds blood), forking once,
 * swelling on each beat;</li>
 * <li>the sac at the middle heaves up off the surface on the lub and again, smaller, on the dub, glowing as it fills;</li>
 * <li>knots where the vessels fork, and a bright bolus running out along every vessel after each beat;</li>
 * <li>a ring of blood running out across the pool from the sac on the lub, and drops thrown up off it.</li>
 * </ol>
 * The turn's first beat ({@code WOKEN_PULSE}, a burst from the anchor) throws the vessels out from the middle with one
 * great heave; a body pressed standing in it gets vessels clutching up its legs and a ring tightening round its feet.
 */
final class WokenPulseGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The beat: one lub and dub a {@link AnimusWakingRules#BEAT_GAP}; the dub falls this far into it. */
    private static final double BEAT = AnimusWakingRules.BEAT_GAP, DUB = 0.2, BEAT_WIDTH = 0.045;
    /** Ticks the bed takes to rise, and to sink at the end of its turn; a bolus's run from sac to rim. */
    private static final double RISE_TICKS = 5.0, SINK_TICKS = 14.0, BOLUS_TICKS = 9.0;
    /** How far the vessels lie off the surface. */
    private static final double LIFT = 0.025;
    private static final int STATIONS = 9;

    private WokenPulseGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_PULSE;
    }

    /** The beat's swell at {@code elapsed} ticks into a turn: 1 on the lub, about 0.6 on the dub, 0 between. */
    static double beat(double elapsed) {
        double phase = sinceLub(elapsed) / BEAT;
        double lub = Math.exp(-Math.pow(phase / BEAT_WIDTH, 2)) + Math.exp(-Math.pow((phase - 1.0) / BEAT_WIDTH, 2));
        double dub = 0.6 * Math.exp(-Math.pow((phase - DUB) / BEAT_WIDTH, 2));
        return Math.min(1.0, lub + dub);
    }

    /** Ticks since the last lub. */
    private static double sinceLub(double elapsed) {
        return elapsed - Math.floor(elapsed / BEAT) * BEAT;
    }

    // ── The beating bed ──

    /**
     * A turned pool's beat, points as offsets from the pool's anchor: {@code cells} are the footprint the pool is drawn
     * on, {@code radius} its drawn radius, {@code time} the level clock with the partial tick.
     */
    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        VertexConsumer blood = batch.vertices(LuxUmbraBatch.Material.ANIMUS);
        double elapsed = time - (pool.turnedUntil() - AnimusWakingRules.BEAT_TICKS);
        double left = pool.turnedUntil() - time;
        double envelope = HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, elapsed / RISE_TICKS)))
                * HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, left / SINK_TICKS)));
        if (envelope <= 0.002) return;
        float a = (float) envelope;
        int seed = Math.floorMod(pool.seed(), 113);
        Direction facing = pool.facing();
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double cu = BloodPoolFootprint.u(facing, pool.anchor()), cv = BloodPoolFootprint.v(facing, pool.anchor());
        Vec3 plane = BloodPoolFootprint.point(pool, cu, cv, 0.0).subtract(pool.anchor());
        double size = Math.min(1.0, radius);
        double swell = beat(elapsed) * envelope;
        double since = sinceLub(elapsed);

        // 1. Sinew: vessels from the sac to the rim, forking once, swelling on the beat.
        int vessels = Math.max(5, Math.min(12, (int) Math.round(radius * 9.0)));
        for (int i = 0; i < vessels; i++) {
            double angle = i * Math.PI * 2 / vessels + seed + 0.25 * Math.sin(i * 1.7 + seed);
            double reach = radius * (0.78 + 0.17 * ThermalMotion.random(seed, i));
            List<Vec3> trunk = vessel(plane, u, w, normal, cu, cv, cells, angle, 0.06, reach, swell, seed + i);
            float va = a * (0.85F + 0.15F * (float) swell);
            ribbonPath(p, blood, trunk, eye, (0.08 + 0.04 * size) * (1 + 0.8 * swell), 0.025, RIBBON, seed + 10 + i, CLOT, va);
            ribbonPath(p, blood, trunk, eye, (0.035 + 0.015 * size) * (1 + 0.5 * swell), 0.01, RIBBON, seed + 30 + i, CORE, va);
            // The beat lights the vessel from within.
            for (int k = 2; k < trunk.size(); k += 3) {
                card(p, blood, trunk.get(k).add(normal.scale(0.02)), right, up, 0.12 + 0.06 * size, 0.12 + 0.06 * size, ANIMUS_FOCUS,
                        seed + 130 + i * 4 + k, CORE, a * (float) (0.15 + 0.55 * swell));
            }
            // The fork, two thirds of the way out, and the knot where it leaves.
            double fork = angle + (i % 2 == 0 ? 0.55 : -0.55);
            double from = reach * 0.55;
            List<Vec3> branch = vessel(plane, u, w, normal, cu, cv, cells, fork, from, from + reach * 0.4, swell, seed + 50 + i);
            Vec3 root = onPlane(plane, u, w, normal, angle, from, LIFT + 0.01);
            if (branch.size() >= 2) {
                branch.set(0, root);
                ribbonPath(p, blood, branch, eye, 0.05 * (1 + 0.6 * swell), 0.015, RIBBON, seed + 70 + i, CLOT, va * 0.9F);
            }
            if (inside(cells, cu, cv, angle, from)) {
                double knot = (0.045 + 0.02 * size) * (1 + 0.5 * swell);
                card(p, blood, root.add(normal.scale(0.02)), right, up, knot, knot, FOCUS, seed + 90 + i, CLOT, a);
            }
            // 3. The bolus: a bright pulse running out along the vessel after each lub.
            if (since < BOLUS_TICKS && trunk.size() >= 2) {
                double run = since / BOLUS_TICKS;
                Vec3 at = along(trunk, HemoEasing.easeOutCubic(run));
                double s = 0.07 + 0.04 * size;
                card(p, blood, at.add(normal.scale(0.02)), right, up, s, s, ANIMUS_FOCUS, seed + 110 + i, CORE,
                        a * (float) (1.0 - run * run));
            }
        }

        // 2. The sac: a glossy swelling at the middle, heaving up on the beat and lit from within as it fills.
        double sac = (0.16 + 0.2 * Math.min(1.6, radius)) * (1.0 + 0.4 * swell);
        Vec3 heart = plane.add(normal.scale(LIFT + sac * 0.55 + 0.07 * swell));
        card(p, blood, heart, right, up, sac * 1.7, sac * 1.7, ANIMUS_FOCUS, seed + 200, CLOT, a * (0.25F + 0.4F * (float) swell));
        card(p, blood, heart, right, up, sac, sac * 1.08, FOCUS, seed + 201, TINT, a);
        card(p, blood, heart.add(right.scale(sac * 0.28)).add(up.scale(-sac * 0.22)), right, up, sac * 0.5, sac * 0.45, FOCUS,
                seed + 202, CLOT, a * 0.85F);
        card(p, blood, heart.add(right.scale(-sac * 0.25)).add(up.scale(sac * 0.3)), right, up, sac * 0.28, sac * 0.28,
                ANIMUS_FOCUS, seed + 203, CORE, a * (0.35F + 0.65F * (float) swell));

        // 4. Motion: the ring a lub sends out across the pool, and drops thrown up off it.
        if (since < BEAT * 0.6) {
            double run = since / (BEAT * 0.6);
            double ring = radius * (0.15 + 0.9 * HemoEasing.easeOutCubic(run));
            ring(p, blood, plane, u, w, normal, cu, cv, cells, ring, eye, 0.05 * (1.0 - run) + 0.015, seed + 300,
                    a * (float) (1.0 - run));
            for (int i = 0; i < 4; i++) {
                double angle = i * GOLDEN + seed + Math.floor(elapsed / BEAT) * 1.3;
                double r = radius * (0.25 + 0.4 * ThermalMotion.random(seed + (int) Math.floor(elapsed / BEAT), i));
                if (!inside(cells, cu, cv, angle, r)) continue;
                double hop = Math.sin(Math.PI * Math.min(1.0, since / 7.0)) * (0.18 + 0.12 * size);
                Vec3 at = onPlane(plane, u, w, normal, angle, r + run * 0.15, LIFT).add(lift(facing).scale(hop));
                card(p, blood, at, right, up, 0.045, 0.05, FOCUS, seed + 320 + i, TINT, a * (float) (1.0 - run));
            }
        }
    }

    /** A vessel's spine over the plane from {@code from} to {@code to} out along {@code angle}, cut where the footprint ends. */
    private static List<Vec3> vessel(Vec3 plane, Vec3 u, Vec3 w, Vec3 normal, double cu, double cv, List<BloodPoolFootprint.Cell> cells,
            double angle, double from, double to, double swell, int seed) {
        List<Vec3> spine = new ArrayList<>(STATIONS + 1);
        Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
        Vec3 across = u.scale(-Math.sin(angle)).add(w.scale(Math.cos(angle)));
        for (int k = 0; k <= STATIONS; k++) {
            double t = k / (double) STATIONS;
            double r = from + (to - from) * t;
            double wander = Math.sin(t * 5.0 + seed * 1.3) * 0.06 * (to - from) * t;
            double du = Math.cos(angle) * r - Math.sin(angle) * wander, dv = Math.sin(angle) * r + Math.cos(angle) * wander;
            if (!inside(cells, cu + du, cv + dv)) break;
            double bulge = LIFT + 0.03 * swell * Math.sin(Math.PI * t);
            spine.add(plane.add(out.scale(r)).add(across.scale(wander)).add(normal.scale(bulge)));
        }
        return spine;
    }

    /** A ring of {@code ring} radius over the plane, drawn in runs wherever the footprint holds blood. */
    private static void ring(PoseStack p, VertexConsumer blood, Vec3 plane, Vec3 u, Vec3 w, Vec3 normal, double cu, double cv,
            List<BloodPoolFootprint.Cell> cells, double ring, Vec3 eye, double width, int seed, float alpha) {
        if (alpha <= 0.003F) return;
        int steps = 28;
        List<Vec3> run = new ArrayList<>();
        for (int k = 0; k <= steps; k++) {
            double angle = k * Math.PI * 2 / steps;
            if (inside(cells, cu, cv, angle, ring)) {
                run.add(onPlane(plane, u, w, normal, angle, ring, LIFT + 0.01));
            } else {
                if (run.size() >= 2) ribbonPath(p, blood, run, eye, width, RIBBON, seed, TINT, alpha);
                run = new ArrayList<>();
            }
        }
        if (run.size() >= 2) ribbonPath(p, blood, run, eye, width, RIBBON, seed, TINT, alpha);
    }

    private static Vec3 onPlane(Vec3 plane, Vec3 u, Vec3 w, Vec3 normal, double angle, double r, double lift) {
        return plane.add(u.scale(Math.cos(angle) * r)).add(w.scale(Math.sin(angle) * r)).add(normal.scale(lift));
    }

    /** The point {@code t} of the way along {@code path}, by its stations. */
    private static Vec3 along(List<Vec3> path, double t) {
        double at = Math.max(0.0, Math.min(1.0, t)) * (path.size() - 1);
        int i = Math.min(path.size() - 2, (int) Math.floor(at));
        return path.get(i).lerp(path.get(i + 1), at - i);
    }

    /** Which way a drop thrown off a surface facing {@code facing} rises: up, except under a ceiling, where it falls away. */
    private static Vec3 lift(Direction facing) {
        return facing == Direction.DOWN ? new Vec3(0, -1, 0) : facing.getAxis().isHorizontal()
                ? Vec3.atLowerCornerOf(facing.getNormal()).scale(0.6).add(0, 0.4, 0) : new Vec3(0, 1, 0);
    }

    private static boolean inside(List<BloodPoolFootprint.Cell> cells, double cu, double cv, double angle, double r) {
        return inside(cells, cu + Math.cos(angle) * r, cv + Math.sin(angle) * r);
    }

    private static boolean inside(List<BloodPoolFootprint.Cell> cells, double u, double v) {
        for (BloodPoolFootprint.Cell cell : cells) {
            if (u >= cell.minU() && u <= cell.maxU() && v >= cell.minV() && v <= cell.maxV()) return true;
        }
        return false;
    }

    // ── The cues ──

    /** The first beat as a pool turns, or a body pressed standing in one; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (AnimusWakingRules.touchCue(packet.count())) press(packet, p, blood, eye, right, up, time, age, alpha);
        else heave(packet, p, blood, eye, right, up, time, age, alpha);
    }

    /**
     * The pool waking: the sac heaves up out of it with a pale flash, vessels shoot out from the middle to past the rim,
     * a great ring of blood runs out across the surface, and drops are flung up; all of it sinks back into the bed.
     */
    private static void heave(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        Direction facing = Direction.from3DDataValue(AnimusWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double radius = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double heave = Math.sin(Math.PI * Math.min(1.0, age / 8.0));
        double shoot = HemoEasing.easeOutCubic(Math.min(1.0, age / 5.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.55) / 0.45)));

        // The flash and the heaving sac.
        double flash = Math.max(0.0, 1.0 - age / 5.0);
        Vec3 sacAt = normal.scale(0.12 + 0.45 * heave);
        double sac = (0.2 + 0.25 * Math.min(1.0, radius)) * (1.0 + 0.6 * heave);
        if (flash > 0) card(p, blood, normal.scale(0.25), right, up, radius * 1.6 + 0.4, radius * 1.6 + 0.4, ANIMUS_FOCUS, seed,
                CORE, alpha * (float) flash * 0.7F);
        card(p, blood, sacAt, right, up, sac * 1.8, sac * 1.8, ANIMUS_FOCUS, seed + 1, CLOT, fade * 0.5F);
        card(p, blood, sacAt, right, up, sac, sac * 1.1, FOCUS, seed + 2, TINT, fade);
        card(p, blood, sacAt.add(right.scale(-sac * 0.25)).add(up.scale(sac * 0.3)), right, up, sac * 0.3, sac * 0.3, ANIMUS_FOCUS,
                seed + 3, CORE, fade * (float) heave);

        // The vessels shooting out from the middle, past the rim and back.
        int vessels = 10;
        double reach = radius * (0.4 + 0.9 * shoot) * (1.0 - 0.25 * t);
        for (int i = 0; i < vessels; i++) {
            double angle = i * Math.PI * 2 / vessels + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            Vec3 across = out.cross(normal);
            List<Vec3> spine = new ArrayList<>(8);
            for (int k = 0; k <= 7; k++) {
                double s = k / 7.0;
                double arch = Math.sin(Math.PI * s) * 0.2 * heave;
                spine.add(out.scale(reach * s).add(normal.scale(0.03 + arch)).add(across.scale(Math.sin(s * 6 + i) * 0.05 * s)));
            }
            ribbonPath(p, blood, spine, eye, 0.07 * (1 + heave), 0.02, RIBBON, seed + 10 + i, CLOT, fade);
            ribbonPath(p, blood, spine, eye, 0.03, 0.01, RIBBON, seed + 30 + i, TINT, fade);
        }

        // The ring running out across the surface.
        double ringT = HemoEasing.easeOutCubic(Math.min(1.0, age / (life * 0.7)));
        double ring = radius * (0.3 + 1.4 * ringT);
        Vec3 c = normal.scale(0.02);
        surface(p, blood, c.subtract(u.scale(ring / 0.76)).subtract(w.scale(ring / 0.76)), c.add(u.scale(ring / 0.76)).subtract(w.scale(ring / 0.76)),
                c.add(u.scale(ring / 0.76)).add(w.scale(ring / 0.76)), c.subtract(u.scale(ring / 0.76)).add(w.scale(ring / 0.76)),
                RIPPLE, seed + 50, TINT, alpha * (float) (1.0 - ringT));

        // Drops flung up off the heave.
        for (int i = 0; i < 10; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            double speed = 0.06 + 0.06 * ThermalMotion.random(seed, i);
            Vec3 launch = out.scale(speed).add(normal.scale(0.14 + 0.1 * ThermalMotion.random(seed, i + 20)));
            double tt = Math.max(0.0, age - 1.0);
            Vec3 at = launch.scale(tt).add(0, -0.01 * tt * tt, 0);
            card(p, blood, at, right, up, 0.06, 0.07, FOCUS, seed + 60 + i, TINT, fade);
        }
    }

    /** A body pressed where it stands in the beat: vessels clutch up its legs and a ring tightens round its feet. */
    private static void press(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double half = Math.max(0.2, packet.radius());
        double tall = Math.max(0.5, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double climb = HemoEasing.easeOutCubic(Math.min(1.0, age / 5.0));
        double squeeze = Math.sin(Math.PI * Math.min(1.0, age / 6.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.5) / 0.5)));

        // The ring tightening round the feet, and the glow of the press under it.
        double ring = half * (1.6 - 0.55 * climb);
        Vec3 c = new Vec3(0, 0.04, 0);
        surface(p, blood, c.add(-ring / 0.76, 0, -ring / 0.76), c.add(ring / 0.76, 0, -ring / 0.76), c.add(ring / 0.76, 0, ring / 0.76),
                c.add(-ring / 0.76, 0, ring / 0.76), RIPPLE, seed, TINT, fade);
        card(p, blood, new Vec3(0, 0.15, 0), right, up, half * 1.8, half, ANIMUS_FOCUS, seed + 1, CLOT, fade * (float) squeeze * 0.6F);

        // Vessels spiralling up the legs from the pool.
        for (int i = 0; i < 4; i++) {
            double start = i * Math.PI / 2 + seed;
            List<Vec3> coil = new ArrayList<>(9);
            int stations = 8;
            for (int k = 0; k <= stations; k++) {
                double s = k / (double) stations * climb;
                double angle = start + s * 2.4;
                double r = half * (1.05 - 0.1 * s) * (1.0 - 0.12 * squeeze);
                coil.add(new Vec3(Math.cos(angle) * r, 0.03 + s * tall * 0.55, Math.sin(angle) * r));
            }
            ribbonPath(p, blood, coil, eye, 0.06, 0.025, RIBBON, seed + 10 + i, CLOT, fade);
            ribbonPath(p, blood, coil, eye, 0.025, 0.01, RIBBON, seed + 20 + i, TINT, fade);
            card(p, blood, coil.getLast(), right, up, 0.06, 0.06, FOCUS, seed + 30 + i, TINT, fade);
        }
    }
}
