package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Ductilis blood woken (ground blood, stage 3): a turned pool gone live, and its two short cues, on the Ductilis nerve
 * material. Not flame, frost or iron: the blood has become a sheet of nerve, a net of living threads strung between a few
 * cell bodies, with current running in it. Back to front:
 * <ol>
 * <li>a haze of charge lying low over the footprint;</li>
 * <li>the net: a few somas (bright knots) inside the pool, each sending branching dendrites out to the rim, re-strung
 * every few ticks so the net crawls; beads of current race along them;</li>
 * <li>a membrane ring swelling out from the heart once a shock (the pool fires on its own beat), and short arcs leaping up
 * off the surface and back down to it, white at their core.</li>
 * </ol>
 * The turn ({@code WOKEN_CURRENT}, a burst from the anchor) fires the net from the heart: dendrites race out, a flash at
 * the centre and three arcs thrown up. A shock (the touch) sends current climbing a body standing in it from its feet,
 * three jagged threads wound up it with a crackle at the knee and the chest.
 */
final class LiveNetGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4, BLOOD = FerricDuctilisGeometry.BLOOD;
    /** The yellow of the school's bolts, for the sheaths round the threads. */
    static final int BOLT = 0xFFE84A;
    /** Ductilis shader shapes. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3, STREAK = 4;
    private static final double GOLDEN = 2.39996;
    /** Ticks the net takes to string itself, and to die down at the end of the turn; how often it re-strings. */
    private static final double RISE_TICKS = 5.0, FALL_TICKS = 10.0, RESTRING_TICKS = 3.0;

    private LiveNetGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_CURRENT;
    }

    // ── The live pool ──

    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        double elapsed = time - (pool.turnedUntil() - DuctilisWakingRules.LIVE_TICKS);
        double left = pool.turnedUntil() - time;
        double live = HemoEasing.smoothstep(HemoEasing.clamp01(elapsed / RISE_TICKS))
                * HemoEasing.smoothstep(HemoEasing.clamp01(left / FALL_TICKS));
        if (live <= 0.002) return;
        VertexConsumer v = batch.vertices(LuxUmbraBatch.Material.DUCTILIS);
        float a = (float) live;
        int seed = Math.floorMod(pool.seed(), 113);
        TurnedPoolFrame f = new TurnedPoolFrame(pool, cells);
        double size = Math.min(1.0, radius);
        // The pool fires on its shock's beat: a sharp flare decaying over the gap.
        double beat = ((elapsed % DuctilisWakingRules.SHOCK_GAP) + DuctilisWakingRules.SHOCK_GAP) % DuctilisWakingRules.SHOCK_GAP;
        float fire = (float) Math.exp(-beat * 0.35);

        // 1. The haze of charge over the footprint, brightest as it fires.
        card(p, v, f.at(0, 0, 0.12), f.u, f.w, radius * 1.1, radius * 1.1, GLOW, seed, BOLT, a);
        card(p, v, f.at(0, 0, 0.14), f.u, f.w, radius * 0.9, radius * 0.9, GLOW, seed + 2, NERVE, a * (0.6F + 0.4F * fire));
        card(p, v, f.at(0, 0, 0.35), right, up, radius * 1.1, radius * 0.75, GLOW, seed + 1, BOLT, a * (0.5F + 0.5F * fire));

        // 2. The net: somas and their dendrites, re-strung every few ticks so the net crawls.
        int restring = (int) Math.floor(time / RESTRING_TICKS);
        int somas = Math.max(1, Math.min(5, (int) Math.round(radius * 2.4)));
        for (int s = 0; s < somas; s++) {
            double angle = s * GOLDEN + seed;
            double r = somas == 1 ? 0.0 : radius * (0.22 + 0.3 * ThermalMotion.random(seed, s));
            if (!f.inside(angle, r)) continue;
            Vec3 soma = f.at(angle, r, 0.03);
            float pulse = (float) (0.7 + 0.3 * Math.sin(time * 0.9 + s * 1.7 + seed));
            card(p, v, soma, right, up, 0.18 + 0.1 * size + 0.15 * fire, 0.18 + 0.1 * size + 0.15 * fire, SPARK, seed + 10 + s, CORE, a * pulse);
            card(p, v, soma, right, up, 0.4 + 0.25 * size, 0.4 + 0.25 * size, GLOW, seed + 20 + s, BOLT, a * pulse);
            card(p, v, soma, right, up, 0.3 + 0.15 * fire, 0.3 + 0.15 * fire, CRACKLE, seed + 25 + s, NERVE, a * (0.4F + 0.6F * fire));
            int dendrites = 3 + (s % 2);
            for (int d = 0; d < dendrites; d++) {
                double heading = angle + d * Math.PI * 2 / dendrites + 0.4 * Math.sin(seed + s * 3.1 + d);
                List<Vec3> branch = dendrite(f, soma, heading, radius, seed + s * 17 + d, restring);
                if (branch.size() < 2) continue;
                ribbonPath(p, v, branch, eye, 0.14 + 0.05 * size, 0.07, STREAK, seed + 30 + s * 7 + d, BOLT, a * 0.8F);
                ribbonPath(p, v, branch, eye, 0.22 + 0.08 * size, 0.1, LINE, seed + 40 + s * 7 + d, NERVE, a);
                ribbonPath(p, v, branch, eye, 0.09, 0.04, LINE, seed + 60 + s * 7 + d, CORE, a * (0.55F + 0.45F * fire));
                // A fork off its middle, out toward the rim.
                if (branch.size() > 3) {
                    Vec3 from = branch.get(branch.size() / 2);
                    double fork = heading + (d % 2 == 0 ? 0.7 : -0.7);
                    List<Vec3> twig = dendrite(f, from, fork, radius * 0.6, seed + s * 29 + d + 5, restring);
                    if (twig.size() >= 2) ribbonPath(p, v, twig, eye, 0.14, 0.05, LINE, seed + 80 + s * 7 + d, NERVE, a * 0.85F);
                }
                // A bead of current racing out along it.
                double run = (time * 0.18 + ThermalMotion.random(seed, s * 11 + d)) % 1.0;
                Vec3 bead = along(branch, run);
                card(p, v, bead.add(f.normal.scale(0.03)), right, up, 0.13 + 0.07 * fire, 0.13 + 0.07 * fire, SPARK, seed + 100 + s * 7 + d,
                        CORE, a);
            }
        }

        // 3. The membrane ring swelling from the heart as it fires, and arcs leaping off the surface.
        double swell = 1.0 - fire;
        ring(p, v, f, eye, radius * (0.15 + 0.85 * swell), 0.12 + 0.06 * size, seed + 140, NERVE, a * fire);
        ring(p, v, f, eye, radius * (0.1 + 0.8 * swell), 0.05, seed + 141, CORE, a * fire);
        int arcs = Math.max(2, Math.min(5, (int) Math.round(radius * 2.5)));
        Vec3 rise = f.rise();
        for (int i = 0; i < arcs; i++) {
            // Each arc lives a few ticks in a cycle of its own, then strikes again elsewhere.
            double cycle = 9.0 + 4.0 * ThermalMotion.random(seed, i + 160);
            double phase = (time + cycle * ThermalMotion.random(seed, i + 170)) / cycle;
            int strike = (int) Math.floor(phase);
            double t = phase - strike;
            if (t > 0.5) continue;
            float flash = (float) (1.0 - t / 0.5);
            int key = seed + 180 + i * 31 + strike * 7;
            double from = (key % 628) / 100.0, to = from + 0.9 + 1.2 * hash(key, 1);
            double r = radius * (0.55 + 0.35 * Math.abs(hash(key, 2)));
            if (!f.inside(from, r) || !f.inside(to, r)) continue;
            Vec3 a0 = f.at(from, r, 0.02), a1 = f.at(to, r, 0.02);
            Vec3 top = a0.lerp(a1, 0.5).add(rise.scale(0.35 + 0.45 * size));
            List<Vec3> bolt = jag(List.of(a0, a0.lerp(top, 0.5), top, top.lerp(a1, 0.5), a1), key, 0.09);
            ribbonPath(p, v, bolt, eye, 0.4, 0.3, GLOW, key + 5, BOLT, a * flash);
            ribbonPath(p, v, bolt, eye, 0.3, 0.22, LINE, key, NERVE, a * flash);
            ribbonPath(p, v, bolt, eye, 0.11, 0.09, LINE, key + 1, CORE, a * flash);
            card(p, v, top, right, up, 0.5 * flash, 0.5 * flash, CRACKLE, key + 2, NERVE, a * flash);
            card(p, v, a0, right, up, 0.2, 0.2, SPARK, key + 3, CORE, a * flash);
            card(p, v, a1, right, up, 0.2, 0.2, SPARK, key + 4, CORE, a * flash);
        }
        // The blood under the net, gone dark where the current drew it.
        card(p, v, f.at(0, 0, 0.01), f.u, f.w, radius * 0.5, radius * 0.5, STREAK, seed + 200, BLOOD, a * 0.35F);
    }

    // ── The cues ──

    /** The pool going live from its heart, or a shock climbing a body; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0) return;
        if (DuctilisWakingRules.touchCue(packet.count())) shock(packet, p, v, eye, right, up, time, age, alpha);
        else fire(packet, p, v, eye, right, up, time, age, alpha);
    }

    /** The turn: dendrites race out from the heart, a flash, and three arcs thrown up off the pool. */
    private static void fire(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(DuctilisWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        double radius = Math.max(0.3, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.4) / 0.6)));
        double run = HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0));
        float flash = (float) Math.max(0.0, 1.0 - age / 4.0);
        // The flash at the heart.
        card(p, v, f.normal.scale(0.1), right, up, 0.5 + 0.7 * flash, 0.5 + 0.7 * flash, SPARK, seed, CORE, alpha * Math.max(flash, 0.25F));
        card(p, v, f.normal.scale(0.15), right, up, radius * (1.0 + 0.8 * run), radius * (0.8 + 0.5 * run), GLOW, seed + 1, BOLT, fade);
        card(p, v, f.normal.scale(0.1), right, up, 0.9 * (0.5 + flash), 0.9 * (0.5 + flash), CRACKLE, seed + 2, NERVE, fade);
        // Dendrites racing out, each with a bright head while it runs.
        for (int i = 0; i < 9; i++) {
            double heading = i * Math.PI * 2 / 9 + seed + 0.3 * Math.sin(i * 2.3);
            List<Vec3> branch = dendrite(f, Vec3.ZERO, heading, radius * (1.05 + 0.15 * run), seed + i * 13, (int) Math.floor(age / 2.0));
            List<Vec3> grown = cut(branch, run);
            if (grown.size() < 2) continue;
            ribbonPath(p, v, grown, eye, 0.16, 0.08, STREAK, seed + 60 + i, BOLT, fade * 0.8F);
            ribbonPath(p, v, grown, eye, 0.28, 0.12, LINE, seed + 10 + i, NERVE, fade);
            ribbonPath(p, v, grown, eye, 0.1, 0.04, LINE, seed + 30 + i, CORE, fade);
            if (run < 0.98) card(p, v, grown.getLast(), right, up, 0.25, 0.25, SPARK, seed + 50 + i, CORE, alpha);
        }
        // Arcs thrown up off the pool, fraying upward.
        double fray = HemoEasing.smoothstep(HemoEasing.clamp01((age - 6.0) / 8.0));
        for (int i = 0; i < 3; i++) {
            if (age < 2 + i * 2) continue;
            int key = seed + 70 + i * 19 + (int) Math.floor(age / 2.0);
            double angle = i * Math.PI * 2 / 3 + seed;
            Vec3 base = f.at(angle, radius * 0.6, 0.02);
            Vec3 tip = base.add(rise.scale(0.9 + 0.5 * (i % 2) + 0.6 * fray)).add(f.out(angle).scale(0.4));
            List<Vec3> bolt = jag(List.of(base, base.lerp(tip, 0.33), base.lerp(tip, 0.66), tip), key, 0.12 * (1 + fray));
            ribbonPath(p, v, bolt, eye, 0.45 * (1 + fray), 0.2, GLOW, key + 3, BOLT, fade);
            ribbonPath(p, v, bolt, eye, 0.32 * (1 + fray), 0.1, LINE, key, NERVE, fade);
            ribbonPath(p, v, bolt, eye, 0.12, 0.04, LINE, key + 1, CORE, fade * (1 - (float) fray));
            card(p, v, tip, right, up, 0.45, 0.45, CRACKLE, key + 2, NERVE, fade * (1 - (float) fray));
        }
        ring(p, v, f, eye, radius * (0.2 + 1.0 * run), 0.16, seed + 90, NERVE, fade * (1 - (float) run * 0.5F));
    }

    /** A shock: three jagged threads climbing the body from its feet, a crackle at the knee and the chest. */
    private static void shock(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        Vec3 top = packet.to().subtract(packet.from());
        double height = Math.max(0.5, top.y), half = Math.max(0.25, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double climb = HemoEasing.easeOutCubic(Math.min(1.0, age / 4.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.5) / 0.5)));
        int strung = (int) Math.floor(age / 2.0);
        for (int s = 0; s < 3; s++) {
            List<Vec3> thread = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double y = height * climb * k / 8.0;
                double angle = s * Math.PI * 2 / 3 + k * 0.7 + seed;
                double r = half * (1.15 - 0.25 * k / 8.0);
                thread.add(new Vec3(Math.cos(angle) * r + 0.06 * hash(seed + s * 9 + strung, k), y, Math.sin(angle) * r
                        + 0.06 * hash(seed + s * 9 + strung, k + 20)));
            }
            ribbonPath(p, v, thread, eye, 0.3, 0.2, GLOW, seed + 15 + s, BOLT, fade);
            ribbonPath(p, v, thread, eye, 0.22, 0.12, LINE, seed + s, NERVE, fade);
            ribbonPath(p, v, thread, eye, 0.08, 0.04, LINE, seed + 5 + s, CORE, fade);
            if (climb < 0.99) card(p, v, thread.getLast(), right, up, 0.22, 0.22, SPARK, seed + 10 + s, CORE, alpha);
        }
        card(p, v, new Vec3(0, height * 0.3 * climb, 0), right, up, half * 1.6, half * 1.6, CRACKLE, seed + 20, NERVE, fade);
        if (climb > 0.6) card(p, v, new Vec3(0, height * 0.65, 0), right, up, half * 1.9, half * 1.9, CRACKLE, seed + 21, NERVE, fade);
        card(p, v, new Vec3(0, 0.05, 0), right, up, half * 2.4, half * 1.0, GLOW, seed + 22, BOLT, fade);
    }

    // ── Helpers ──

    /** A dendrite from {@code from} out along {@code heading} on the plane to {@code reach}, kinked, cut where blood ends. */
    private static List<Vec3> dendrite(TurnedPoolFrame f, Vec3 from, double heading, double reach, int seed, int restring) {
        List<Vec3> points = new ArrayList<>(7);
        Vec3 start = from.subtract(f.plane);
        double cu = start.dot(f.u), cw = start.dot(f.w);
        for (int k = 0; k <= 6; k++) {
            double s = k / 6.0;
            double bend = heading + 0.35 * hash(seed * 3 + restring, k);
            double du = cu + Math.cos(bend) * reach * s, dw = cw + Math.sin(bend) * reach * s;
            double r = Math.hypot(du, dw);
            if (k > 0 && !f.inside(Math.atan2(dw, du), r)) break;
            points.add(f.plane.add(f.u.scale(du)).add(f.w.scale(dw)).add(f.normal.scale(0.03 + 0.01 * k)));
        }
        return points;
    }

    /** A thin closed ring on the plane at {@code r}, only where the plane holds blood. */
    private static void ring(PoseStack p, VertexConsumer v, TurnedPoolFrame f, Vec3 eye, double r, double width, int seed, int color,
            float alpha) {
        if (alpha <= 0.002 || r <= 0.02) return;
        List<Vec3> arc = new ArrayList<>(25);
        for (int k = 0; k <= 24; k++) {
            double angle = k * Math.PI * 2 / 24;
            if (!f.inside(angle, r)) {
                if (arc.size() >= 2) ribbonPath(p, v, arc, eye, width, LINE, seed + k, color, alpha);
                arc = new ArrayList<>(25);
                continue;
            }
            arc.add(f.at(angle, r, 0.04));
        }
        if (arc.size() >= 2) ribbonPath(p, v, arc, eye, width, LINE, seed, color, alpha);
    }

    /** {@code points} with each inner point thrown across by up to {@code throwAt}, re-seeded by {@code seed}. */
    static List<Vec3> jag(List<Vec3> points, int seed, double throwAt) {
        List<Vec3> out = new ArrayList<>(points.size() * 2);
        for (int i = 0; i < points.size(); i++) {
            Vec3 at = points.get(i);
            if (i > 0) {
                Vec3 prev = points.get(i - 1);
                Vec3 mid = prev.lerp(at, 0.5).add(hash(seed, i * 3) * throwAt, hash(seed, i * 3 + 1) * throwAt, hash(seed, i * 3 + 2) * throwAt);
                out.add(mid);
            }
            out.add(i == 0 || i == points.size() - 1 ? at
                    : at.add(hash(seed, i * 5 + 40) * throwAt, hash(seed, i * 5 + 41) * throwAt, hash(seed, i * 5 + 42) * throwAt));
        }
        return out;
    }

    /** The point {@code share} of the way along a path, by its point count. */
    private static Vec3 along(List<Vec3> points, double share) {
        double end = Math.max(0, Math.min(1, share)) * (points.size() - 1);
        int whole = Math.min(points.size() - 2, (int) Math.floor(end));
        return points.get(whole).lerp(points.get(whole + 1), end - whole);
    }

    /** The path cut at {@code share} of its point count, its last point interpolated. */
    private static List<Vec3> cut(List<Vec3> points, double share) {
        if (share >= 1) return points;
        if (share <= 0 || points.size() < 2) return List.of();
        double end = share * (points.size() - 1);
        int whole = (int) Math.floor(end);
        List<Vec3> kept = new ArrayList<>(points.subList(0, whole + 1));
        if (whole + 1 < points.size()) kept.add(points.get(whole).lerp(points.get(whole + 1), end - whole));
        return kept.size() < 2 ? List.of() : kept;
    }

    /** Deterministic noise in -1..1. */
    static double hash(int seed, int slot) {
        double x = Math.sin(seed * 12.9898 + slot * 78.233) * 43758.5453;
        return (x - Math.floor(x)) * 2 - 1;
    }
}
