package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ANIMUS_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One body seized by a woken Animus pool's tendons (ground blood, stage 3), keyed to the body and drawn from where it is
 * each frame to the pool's mouth, so the tendons stretch and shorten as it is reeled. Its own timeline:
 * <ol>
 * <li>lash (0 to 4 ticks): three tendons whip up out of the pool, heads running ahead on an ease-out, a gout of blood at
 * the mouth;</li>
 * <li>seize (3 to 7): their heads wrap the body at three heights, each coil closing round it with an overshoot;</li>
 * <li>reel (to the end): taut, trembling, beaded with clots that run back toward the pool as they haul.</li>
 * </ol>
 * A snapping tendon ({@link AnimusWakingRules#snapping}, a short cue sent when the reel ends) tears at its middle: the
 * pool's half drops and draws back into the pool, the body's half draws back up into its coil.
 * Back to front: a broad sheath over each tendon, a twisted pair of fibres inside it, knots at the mouth and the coils,
 * the coils themselves, then beads and drops.
 */
final class WokenTendonGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final double LASH = 4.0, SEIZE = 7.0;
    private static final int TENDONS = 3, STATIONS = 12;
    private static final double[] HEIGHTS = {0.25, 0.5, 0.75};

    private WokenTendonGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_TENDON;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, Entity body) {
        if (alpha <= 0) return;
        double life = Math.max(1, packet.ticks());
        if (age >= life) return;
        Direction facing = Direction.from3DDataValue(AnimusWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 mouth = packet.to().subtract(origin);
        double half = Math.max(0.2, body.getBbWidth() * 0.5);
        double tall = Math.max(0.4, body.getBbHeight());
        int seed = Math.floorMod(body.getId() * 31, 113);
        if (AnimusWakingRules.snapping(packet.count())) {
            snap(p, blood, eye, right, up, mouth, normal, half, tall, seed, time, age, life, alpha);
            return;
        }
        double lash = HemoEasing.easeOutCubic(Math.min(1.0, age / LASH));
        double seize = HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, (age - LASH + 1) / (SEIZE - LASH + 1))));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (age - life + 6) / 6.0)));
        double tremble = Math.sin(time * 2.7 + seed) * 0.025 * seize;

        // The gout at the mouth as the tendons tear out of the pool.
        double gout = Math.max(0.0, 1.0 - age / 6.0);
        if (gout > 0) {
            card(p, blood, mouth.add(normal.scale(0.15)), right, up, 0.5 * gout + 0.2, 0.5 * gout + 0.2, ANIMUS_FOCUS, seed, CLOT, alpha * (float) gout);
            card(p, blood, mouth.add(normal.scale(0.1)), right, up, 0.25, 0.25, ANIMUS_FOCUS, seed + 1, CORE, alpha * (float) gout);
        }
        card(p, blood, mouth.add(normal.scale(0.06)), right, up, 0.16, 0.13, FOCUS, seed + 2, TINT, fade);

        for (int i = 0; i < TENDONS; i++) {
            double around = i * Math.PI * 2 / TENDONS + seed;
            Vec3 out = new Vec3(Math.cos(around), 0, Math.sin(around));
            Vec3 grip = out.scale(half * 1.05).add(0, tall * HEIGHTS[i], 0);
            // From the mouth, low over the ground, rising to the body: the head runs ahead as the tendon lashes out.
            List<Vec3> spine = spine(mouth, grip, normal, lash, tremble, i, seed);
            double sheath = 0.13 + 0.03 * Math.sin(time * 0.6 + i * 1.7 + seed);
            // 1. Shell and sinew: a sheath, and two fibres twisted round inside it.
            ribbonPath(p, blood, spine, eye, sheath, 0.05, RIBBON, seed + 10 + i, CLOT, fade);
            ribbonPath(p, blood, fibre(spine, 0.04, 0.0, time), eye, 0.04, 0.02, RIBBON, seed + 20 + i, CORE, fade);
            ribbonPath(p, blood, fibre(spine, 0.04, Math.PI, time), eye, 0.035, 0.018, RIBBON, seed + 30 + i, TINT, fade * 0.9F);
            // 2. The coil: the head wrapped round the body at its height, closing with an overshoot.
            if (seize > 0) {
                double close = seize * (1.0 + 0.15 * Math.sin(Math.PI * seize));
                List<Vec3> coil = new ArrayList<>(10);
                for (int k = 0; k <= 9; k++) {
                    double s = k / 9.0;
                    double angle = around + s * Math.PI * 1.6 * close;
                    double r = half * (1.08 - 0.06 * close);
                    coil.add(new Vec3(Math.cos(angle) * r, tall * HEIGHTS[i] + (s - 0.5) * 0.12, Math.sin(angle) * r));
                }
                ribbonPath(p, blood, coil, eye, 0.09, 0.045, RIBBON, seed + 40 + i, CLOT, fade);
                ribbonPath(p, blood, coil, eye, 0.025, 0.012, RIBBON, seed + 50 + i, TINT, fade);
                // 3. Knots where the tendon takes hold.
                card(p, blood, grip, right, up, 0.09, 0.09, FOCUS, seed + 60 + i, TINT, fade);
            } else if (lash < 1.0) {
                // The running head before it seizes.
                Vec3 head = spine.getLast();
                card(p, blood, head, right, up, 0.12, 0.12, FOCUS, seed + 60 + i, TINT, alpha);
                card(p, blood, head, right, up, 0.2, 0.2, ANIMUS_FOCUS, seed + 61 + i, CORE, alpha * 0.5F);
            }
            // 4. Motion: clots running back down the tendon toward the pool as it hauls.
            if (seize > 0.5) {
                for (int k = 0; k < 2; k++) {
                    double run = 1.0 - ((time * 0.09 + k * 0.5 + i * 0.31) % 1.0);
                    Vec3 bead = along(spine, run);
                    card(p, blood, bead, right, up, 0.06, 0.06, ANIMUS_FOCUS, seed + 70 + i * 2 + k, CORE, fade * (float) Math.sin(Math.PI * run));
                }
            }
        }
    }

    /**
     * A tendon's spine from {@code mouth} to {@code grip}: it leaves the pool along its facing, runs low, and climbs to the
     * body, sagging a little, and only {@code reach} of it is out yet.
     */
    private static List<Vec3> spine(Vec3 mouth, Vec3 grip, Vec3 normal, double reach, double tremble, int index, int seed) {
        Vec3 path = grip.subtract(mouth);
        double length = path.length();
        Vec3 side = path.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : path.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 lift = mouth.add(normal.scale(Math.min(0.6, length * 0.25)));
        Vec3 sag = mouth.lerp(grip, 0.6).add(0, -0.2 * Math.min(1.0, length / 4.0), 0).add(side.scale((index - 1) * 0.18));
        List<Vec3> spine = new ArrayList<>(STATIONS + 1);
        for (int k = 0; k <= STATIONS; k++) {
            double t = k / (double) STATIONS * reach;
            double s = 1 - t;
            Vec3 at = mouth.scale(s * s * s).add(lift.scale(3 * s * s * t)).add(sag.scale(3 * s * t * t)).add(grip.scale(t * t * t));
            spine.add(at.add(side.scale(Math.sin(t * Math.PI * 3 + seed + index) * tremble)));
        }
        return spine;
    }

    /** A fibre twisting round {@code spine} at {@code offset}, starting at {@code phase}. */
    private static List<Vec3> fibre(List<Vec3> spine, double offset, double phase, double time) {
        List<Vec3> fibre = new ArrayList<>(spine.size());
        for (int k = 0; k < spine.size(); k++) {
            Vec3 at = spine.get(k);
            Vec3 tangent = spine.get(Math.min(k + 1, spine.size() - 1)).subtract(spine.get(Math.max(0, k - 1)));
            Vec3 a = tangent.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : tangent.cross(new Vec3(0, 1, 0));
            a = a.lengthSqr() < 1e-8 ? new Vec3(1, 0, 0) : a.normalize();
            Vec3 b = tangent.lengthSqr() < 1e-8 ? new Vec3(0, 1, 0) : tangent.normalize().cross(a);
            double turn = k * 0.9 + phase + time * 0.15;
            fibre.add(at.add(a.scale(Math.cos(turn) * offset)).add(b.scale(Math.sin(turn) * offset)));
        }
        return fibre;
    }

    /** The tendon torn: the pool's half draws back into the pool, the body's half draws back up into its coil. */
    private static void snap(PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up, Vec3 mouth, Vec3 normal, double half,
            double tall, int seed, double time, float age, double life, float alpha) {
        double t = Math.min(1.0, age / life);
        float fade = alpha * (float) (1.0 - t);
        for (int i = 0; i < TENDONS; i++) {
            double around = i * Math.PI * 2 / TENDONS + seed;
            Vec3 out = new Vec3(Math.cos(around), 0, Math.sin(around));
            Vec3 grip = out.scale(half * 1.05).add(0, tall * HEIGHTS[i], 0);
            List<Vec3> spine = spine(mouth, grip, normal, 1.0, 0.0, i, seed);
            int middle = spine.size() / 2;
            // The pool's half sinks and shortens back into the mouth.
            List<Vec3> back = new ArrayList<>();
            int keep = Math.max(2, (int) Math.round(middle * (1.0 - t)));
            for (int k = 0; k < keep; k++) back.add(spine.get(k).add(0, -0.3 * t * k / (double) keep, 0));
            ribbonPath(p, blood, back, eye, 0.08, 0.03, RIBBON, seed + 10 + i, CLOT, fade);
            // The body's half draws back up into the coil it held.
            List<Vec3> whip = new ArrayList<>();
            int from = middle + (int) Math.round((spine.size() - 1 - middle) * Math.min(1.0, t * 1.4));
            for (int k = Math.min(from, spine.size() - 2); k < spine.size(); k++) whip.add(spine.get(k));
            ribbonPath(p, blood, whip, eye, 0.1, 0.04, RIBBON, seed + 20 + i, CLOT, fade);
            card(p, blood, grip, right, up, 0.12, 0.12, FOCUS, seed + 25 + i, TINT, fade);
            // The tear: a burst of drops where it parted, falling.
            Vec3 tear = spine.get(middle);
            for (int k = 0; k < 4; k++) {
                double angle = k * 1.57 + i + seed;
                Vec3 at = tear.add(Math.cos(angle) * 0.25 * t, -0.5 * t * t + 0.15 * t, Math.sin(angle) * 0.25 * t);
                card(p, blood, at, right, up, 0.05, 0.06, FOCUS, seed + 30 + i * 4 + k, TINT, fade);
            }
            card(p, blood, tear, right, up, 0.25 * (1 - t) + 0.05, 0.25 * (1 - t) + 0.05, WISP, seed + 50 + i, CLOT, fade * 0.6F);
        }
    }

    private static Vec3 along(List<Vec3> path, double t) {
        double at = Math.max(0.0, Math.min(1.0, t)) * (path.size() - 1);
        int i = Math.min(path.size() - 2, (int) Math.floor(at));
        return path.get(i).lerp(path.get(i + 1), at - i);
    }
}
