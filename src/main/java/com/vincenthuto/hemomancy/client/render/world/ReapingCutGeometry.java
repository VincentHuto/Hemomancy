package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The reaping cut, Mortem's school light (blood moveset, stage 3): a short crescent drawn across the look from the
 * Staff's head. Back to front: a translucent shell of rot along the swing's cubic arc with grave-dust wisps trailing
 * against it; two dark sinews twisting round the arc, tapering; the business end, a thin edge in three passes (a blood
 * base, a clot tip and a pale core line) riding the arc's leading third; drops shed from the edge falling under their
 * own weight onto the body it cut, where Hemorrhage's wound mark already sits. The third cut on one body (the reap)
 * leaves a pale withering seam along the edge. Draw 0 to 1, cut 1 to 4 ({@code easeInOutCubic}), hang 4 to 7, fray 7 to
 * 12, from {@link ReapingCutRules}.
 *
 * <p>Body-anchored: points are world-axis offsets from the caster's feet, rooted at the Staff's head as it is held. The
 * look is frozen when the cut is first seen, so turning the head after the swing leaves the crescent where it was cut.
 * Rot on the Mortem flow material, blood on the Animus flow material. Nothing is drawn on a missed swing's far side but
 * the swing itself (count over 8).
 */
public final class ReapingCutGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Mortem's own shapes: a pale hyphal bloom (the withering seam), and its dark clot. */
    private static final int HYPHA = 10, ROT_FOCUS = 4;
    private static final int SAMPLES = 16, MISSED = 8;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** The look each caster's current cut was swung along, frozen when it was first drawn. Render thread only. */
    private record Frozen(double born, Vec3 look, Vec3 side) {}

    private static final Map<Integer, Frozen> FROZEN = new HashMap<>();

    private ReapingCutGeometry() {}

    /** Every frozen swing is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        FROZEN.clear();
    }

    static boolean handles(Form form) {
        return form == Form.REAPING_CUT;
    }

    /**
     * {@code head} is the held Staff's head as an offset from the caster's feet, or null when the Staff was not drawn;
     * {@code look} the caster's look now (frozen at the cut's first frame).
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, Vec3 head, Vec3 feet) {
        if (alpha <= 0) return;
        double s = frame.scale();
        int cut = Math.max(1, packet.count() > MISSED ? packet.count() - MISSED : packet.count());
        boolean missed = packet.count() > MISSED;
        int side = packet.radius() >= 1.5F ? -1 : 1;
        Frozen swing = frozen(packet.entityId(), time - age, frame);
        if (head == null) head = frame.hand();
        if (frame.firstPerson()) head = camera.add(swing.look().scale(MortemMovesetVisualRules.CUT_FIRST_PERSON_AHEAD * s))
                .add(UP.scale(-MortemMovesetVisualRules.CUT_FIRST_PERSON_DROP * s));
        int seed = Math.floorMod(packet.entityId() * 37 + (int) Math.floor(time - age), 113);

        double lead = ReapingCutRules.cut(age);
        double fray = HemoEasing.smoothstep(ReapingCutRules.fray(age));
        double draw = HemoEasing.smoothstep(age / (double) Math.max(1, ReapingCutRules.DRAW_END));
        float pulse = (float) MortemMovesetVisualRules.heartbeat(time);
        float body = alpha * (float) (1 - fray * 0.9);
        if (body <= 0.002f) return;

        // The swing's arc in the frozen look's frame, from the Staff's head out along the crescent.
        double[][] crescent = ReapingCutRules.crescent(side);
        double depth = frame.firstPerson() ? MortemMovesetVisualRules.CUT_FIRST_PERSON_DEPTH : 1;
        Vec3 a = local(head, swing, crescent[0], depth, side, s), b = local(head, swing, crescent[1], MortemMovesetVisualRules.CRESCENT_BOW * depth, side, s);
        Vec3 c = local(head, swing, crescent[2], MortemMovesetVisualRules.CRESCENT_BOW * depth, side, s), d = local(head, swing, crescent[3], depth, side, s);
        Vec3 drift = UP.scale(fray * 0.35 * s);
        List<Vec3> arc = new ArrayList<>(SAMPLES + 2);
        List<Double> stations = new ArrayList<>(SAMPLES + 2);
        // The stroke out of the Staff's head, then the crescent up to its leading point; in first person the head's
        // end sits at the screen's edge, so the first stretch is skipped.
        if (!frame.firstPerson()) { arc.add(head.add(drift.scale(0.2))); stations.add(-0.1); }
        for (int i = 0; i <= SAMPLES; i++) {
            double t = lead * i / (double) SAMPLES;
            if (frame.firstPerson() && t < 0.15) continue;
            arc.add(bezier(a, b, c, d, t).add(drift.scale(0.4 + t)));
            stations.add(t);
        }
        Vec3 swingDir = bezier(a, b, c, d, Math.min(1, lead + 0.02)).subtract(bezier(a, b, c, d, Math.max(0, lead - 0.02)));
        swingDir = swingDir.lengthSqr() < 1e-8 ? swing.side().scale(-side) : swingDir.normalize();

        // 0. Draw: the rot gathers in a knot at the Staff's head before the edge leaves it.
        if (age < ReapingCutRules.CUT_END && !frame.firstPerson()) {
            double knot = (0.2 + 0.16 * draw) * s * (1 - HemoEasing.smoothstep((age - ReapingCutRules.DRAW_END) / 2.0));
            card(p, rot, head, right, up, knot, knot, ROT_FOCUS, seed, TINT, body);
            card(p, blood, head, right, up, knot * 0.55, knot * 0.55, FOCUS, seed + 1, CLOT, body * 0.8f);
        }
        if (arc.size() < 2) return;

        // 1. Shell: a broad translucent crescent of rot, and grave dust trailing against the swing.
        double widen = 1 + fray * 0.8;
        ribbonPath(p, rot, arc, camera, 0.5 * s * widen, 0.22 * s * widen, RIBBON, seed + 2, TINT, body * 0.5f);
        for (int i = 0; i < arc.size(); i++) {
            double t = stations.get(i);
            if (t < 0 || (frame.firstPerson() && t < 0.3)) continue;
            double flicker = 0.85 + 0.25 * Math.sin(time * 0.9 + i * 1.7 + seed);
            double width = (0.32 - 0.12 * t) * s * flicker * widen;
            Vec3 at = arc.get(i).subtract(swingDir.scale((0.14 + 0.12 * (lead - t)) * s)).add(UP.scale(fray * 0.2 * t));
            card(p, rot, at, right, up, width, width * 1.2, WISP, seed + 3 + i, TINT, body * 0.4f);
        }

        // 2. Sinew: two dark strands twisting round the arc, tapering toward the edge.
        float sinew = body * (0.8f + 0.2f * pulse);
        for (int strand = 0; strand < 2; strand++) {
            List<Vec3> points = new ArrayList<>(arc.size());
            for (int i = 0; i < arc.size(); i++) {
                Vec3 tangent = arc.get(Math.min(i + 1, arc.size() - 1)).subtract(arc.get(Math.max(0, i - 1)));
                Vec3[] basis = basis(tangent);
                double angle = i * 0.9 + strand * Math.PI + time * 0.2;
                double radius = 0.09 * s * (1 + fray * 2);
                points.add(arc.get(i).add(basis[0].scale(Math.cos(angle) * radius)).add(basis[1].scale(Math.sin(angle) * radius)));
            }
            ribbonPath(p, rot, points, camera, 0.13 * s, 0.06 * s, RIBBON, seed + 30 + strand, strand == 0 ? TINT : CLOT, sinew);
        }

        // 3. The business end: the edge riding the arc's leading third, in three passes.
        int edgeFrom = 0;
        for (int i = 0; i < stations.size(); i++) if (stations.get(i) >= lead - MortemMovesetVisualRules.EDGE_SHARE) { edgeFrom = i; break; }
        List<Vec3> edge = arc.subList(Math.min(edgeFrom, arc.size() - 2), arc.size());
        if (edge.size() >= 2) {
            float keen = body * (age < ReapingCutRules.HANG_END ? 1 : 0.7f);
            ribbonPath(p, blood, edge, camera, 0.07 * s, 0.17 * s, SLASH, seed + 40, TINT, keen);
            List<Vec3> tip = edge.subList(Math.max(0, edge.size() - Math.max(2, edge.size() * 2 / 5)), edge.size());
            ribbonPath(p, blood, tip, camera, 0.1 * s, 0.12 * s, ANIMUS_SLASH, seed + 41, CLOT, keen);
            ribbonPath(p, blood, edge, camera, 0.02 * s, 0.05 * s, RIBBON, seed + 42, CORE, keen * 0.9f);
            if (age < ReapingCutRules.CUT_END + 1)
                card(p, blood, edge.get(edge.size() - 1), right, up, 0.24 * s, 0.24 * s, ANIMUS_FOCUS, seed + 43, CORE, keen);
            // The reap: a pale withering seam along the edge, shedding a little grey.
            if (ReapingCutRules.reaps(cut)) {
                List<Vec3> seam = new ArrayList<>(edge.size());
                for (int i = 0; i < edge.size(); i++) seam.add(edge.get(i).add(swingDir.scale(-0.03 * s)).add(UP.scale(0.015 * s)));
                ribbonPath(p, rot, seam, camera, 0.1 * s, 0.14 * s, HYPHA, seed + 44, TINT, keen);
                for (int k = 0; k < 4; k++) {
                    Vec3 from = edge.get(Math.min(edge.size() - 1, k * edge.size() / 4));
                    double lift = Math.max(0, age - ReapingCutRules.CUT_END) * 0.04 * s;
                    card(p, rot, from.add(UP.scale(lift + 0.04 * k)), right, up, 0.08 * s, 0.08 * s, HYPHA, seed + 45 + k, TINT, keen * 0.8f);
                }
            }
        }

        // 4. Motion: drops shed from the edge as it passes, falling under their own weight; onto the body it cut.
        if (!missed && age >= ReapingCutRules.DRAW_END) {
            Vec3 struck = packetTo(packet, feet);
            for (int k = 0; k < 5; k++) {
                double shed = ReapingCutRules.DRAW_END + (ReapingCutRules.CUT_END - ReapingCutRules.DRAW_END) * (0.35 + 0.13 * k);
                double fall = age - shed;
                if (fall <= 0) continue;
                Vec3 from = struck.add(swing.side().scale((k - 2) * 0.09 * s)).add(UP.scale(0.25 * s));
                Vec3 drop = from.add(UP.scale(-0.012 * fall * fall * s)).add(swingDir.scale(0.02 * fall * s));
                double size = 0.09 * s * (1 - fall / 14);
                if (size > 0) card(p, blood, drop, right, up, size, size * 1.5, FOCUS, seed + 50 + k, k % 2 == 0 ? CLOT : TINT,
                        alpha * (float) Math.max(0, 1 - fall / 10));
            }
        }
    }

    /** The caster's look for the cut born at {@code born}, frozen at its first frame. */
    private static Frozen frozen(int entityId, double born, CasterFrame frame) {
        Frozen had = FROZEN.get(entityId);
        if (had != null && Math.abs(had.born() - born) < 0.5) return had;
        Vec3 look = frame.look().lengthSqr() < 1e-6 ? frame.forward() : frame.look().normalize();
        Vec3 side = look.cross(UP);
        side = side.lengthSqr() < 1e-6 ? frame.right() : side.normalize();
        Frozen now = new Frozen(born, look, side);
        if (entityId >= 0) FROZEN.put(entityId, now);
        return now;
    }

    /**
     * A crescent point given as {@code {sideways, forward}} from the head, its forward reach pushed out by {@code bow},
     * high on the swing's own {@code side} and low on the other ({@link MortemMovesetVisualRules#CRESCENT_TILT}).
     */
    private static Vec3 local(Vec3 head, Frozen swing, double[] point, double bow, int side, double scale) {
        return head.add(swing.side().scale(point[0] * scale)).add(swing.look().scale(point[1] * bow * scale))
                .add(UP.scale(point[0] * side * MortemMovesetVisualRules.CRESCENT_TILT * scale));
    }

    /** The cut body's centre as an offset from the caster's feet now. */
    private static Vec3 packetTo(ManipulationVisualPacket packet, Vec3 feet) {
        return packet.to().subtract(feet);
    }

    private static Vec3[] basis(Vec3 axis) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize();
        return new Vec3[] { first, first.cross(a).normalize() };
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double u = 1 - t;
        return a.scale(u * u * u).add(b.scale(3 * u * u * t)).add(c.scale(3 * u * t * t)).add(d.scale(t * t * t));
    }
}
