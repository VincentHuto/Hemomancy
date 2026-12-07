package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Ductilis impulse (ground blood, stage 3), on the Ductilis nerve material: the major's charge leaping body to
 * body, node to node, as a signal leaps along a sheathed nerve. Not the arc's strung fibre and not a beam: a line of
 * bright nodes the impulse jumps between, and a shock where it lands.
 * <ul>
 * <li><b>Crossing</b> ({@code impulseCue(hop, false, false)}, from where it leaves to the body): a sheathed path of
 * internodes laid out ahead of it, the nodes lighting as the head jumps from one to the next over
 * {@link DuctilisWakingRules#HOP_TICKS}; the head a hot white knot in a crackle; behind it each node keeps a dying bead.
 * Leaving the pool, the blood rears up into the first node from a ring of rootlets.</li>
 * <li><b>Arriving</b> ({@code impulseCue(hop, true, seized)}, at the body's middle): a flash, three rings of the action
 * potential running out round the body (feet, waist, crown) and short bolts thrown off it; a body seized at a full stack
 * is caged in jagged current, re-struck every two ticks, for the cue's life.</li>
 * </ul>
 * Points are offsets from the cue's start.
 */
final class WokenImpulseGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4, BOLT = LiveNetGeometry.BOLT;
    /** Ductilis shader shapes. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3, STREAK = 4;
    /** How far apart the impulse's nodes stand along its path, in blocks. */
    private static final double NODE_SPACING = 0.55;

    private WokenImpulseGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_IMPULSE;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0 || age >= Math.max(1, packet.ticks())) return;
        if (DuctilisWakingRules.arrived(packet.count())) arrive(packet, p, v, eye, right, up, age, alpha);
        else cross(packet, p, v, eye, right, up, time, age, alpha);
    }

    /** The impulse crossing to its body, node to node. */
    private static void cross(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        Vec3 end = packet.to().subtract(packet.from());
        double length = end.length();
        if (length < 0.2) return;
        Vec3 axis = end.scale(1.0 / length);
        int hop = DuctilisWakingRules.hopOf(packet.count());
        int seed = Math.floorMod((int) (packet.from().x * 37 + packet.from().z * 11 + packet.from().y * 5) + hop * 17, 113);
        double hopTicks = DuctilisWakingRules.HOP_TICKS;
        double progress = Math.min(1.0, age / hopTicks);
        double after = Math.max(0.0, age - hopTicks);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01(after / Math.max(1.0, packet.ticks() - hopTicks))));
        int nodes = Math.max(2, (int) Math.round(length / NODE_SPACING));
        Vec3 side = LuxUmbraGeometry.facingSide(axis, eye.subtract(end.scale(0.5)));
        // The node positions, a slight wander across the line so it never reads as a ruler.
        List<Vec3> points = new ArrayList<>(nodes + 1);
        for (int k = 0; k <= nodes; k++) {
            double t = k / (double) nodes;
            points.add(end.scale(t).add(side.scale(LiveNetGeometry.hash(seed, k) * 0.07 * Math.sin(t * Math.PI))));
        }
        int head = (int) Math.min(nodes, Math.floor(progress * nodes + 0.5));
        // The sheathed internodes, laid out to where the impulse will land, dim ahead of the head and lit behind it.
        ribbonPath(p, v, points, eye, 0.55, 0.45, GLOW, seed, BOLT, fade * 0.8F);
        for (int k = 0; k < nodes; k++) {
            boolean lit = k < head;
            Vec3 a = points.get(k).lerp(points.get(k + 1), 0.18), b = points.get(k).lerp(points.get(k + 1), 0.82);
            ribbonPath(p, v, List.of(a, a.lerp(b, 0.5), b), eye, lit ? 0.26 : 0.16, lit ? 0.26 : 0.16, LINE, seed + 10 + k, NERVE,
                    fade * (lit ? 1.0F : 0.55F));
            if (lit) {
                ribbonPath(p, v, List.of(a, b), eye, 0.18, STREAK, seed + 30 + k, BOLT, fade * 0.8F);
                ribbonPath(p, v, List.of(a, b), eye, 0.09, LINE, seed + 40 + k, CORE, fade);
            }
        }
        // Each node the head passed keeps a dying bead; the head itself is a hot knot in a crackle.
        for (int k = 0; k <= nodes; k++) {
            double since = progress * nodes - k;
            if (since < 0) {
                card(p, v, points.get(k), right, up, 0.1, 0.1, SPARK, seed + 70 + k, NERVE, fade * 0.7F);
                continue;
            }
            float glow = (float) Math.exp(-since * 0.9);
            card(p, v, points.get(k), right, up, 0.14 + 0.3 * glow, 0.14 + 0.3 * glow, SPARK, seed + 70 + k, CORE, fade * (0.5F + 0.5F * glow));
            if (glow > 0.2F) card(p, v, points.get(k), right, up, 0.5 * glow, 0.5 * glow, CRACKLE, seed + 85 + k, NERVE, fade * glow);
        }
        if (progress < 1.0) {
            Vec3 at = points.get(head);
            float flick = (float) (0.75 + 0.25 * Math.sin(time * 3.1 + seed));
            card(p, v, at, right, up, 0.85 * flick, 0.85 * flick, CRACKLE, seed + 100, NERVE, alpha);
            card(p, v, at, right, up, 0.55, 0.55, SPARK, seed + 101, CORE, alpha);
            card(p, v, at, right, up, 1.3, 1.3, GLOW, seed + 102, BOLT, alpha);
            // Short sparks leaping ahead of it to the next node.
            if (head < nodes) {
                Vec3 next = points.get(head + 1);
                ribbonPath(p, v, LiveNetGeometry.jag(List.of(at, next), seed + head * 7 + (int) Math.floor(age), 0.06), eye, 0.2, 0.08, LINE,
                        seed + 103, CORE, alpha);
            }
        }
        // Leaving the pool, the blood rears into the first node from a ring of rootlets.
        if (hop == 0 && age < hopTicks + 3) {
            float rear = alpha * (float) (1.0 - HemoEasing.clamp01((age - hopTicks) / 3.0));
            Vec3 knot = points.get(Math.min(1, nodes));
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4 + seed;
                Vec3 foot = new Vec3(Math.cos(angle) * 0.55, 0.02, Math.sin(angle) * 0.55);
                ribbonPath(p, v, List.of(foot, foot.lerp(knot, 0.5).add(0, 0.12, 0), knot), eye, 0.18, 0.08, LINE, seed + 110 + i, NERVE, rear);
            }
            card(p, v, Vec3.ZERO, right, up, 1.0, 1.0, CRACKLE, seed + 120, NERVE, rear);
            card(p, v, Vec3.ZERO, right, up, 1.2, 1.2, GLOW, seed + 121, BOLT, rear);
        }
    }

    /** The impulse landing: a flash, the action potential's three rings, bolts thrown off, and a cage if it seized. */
    private static void arrive(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        double half = packet.to().y - packet.from().y;
        double width = Math.max(0.3, packet.radius());
        int hop = DuctilisWakingRules.hopOf(packet.count());
        boolean seized = DuctilisWakingRules.seized(packet.count());
        int seed = Math.floorMod((int) (packet.from().x * 23 + packet.from().z * 41) + hop * 13, 113);
        float flash = (float) Math.max(0.0, 1.0 - age / 7.0);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.35) / 0.65)));
        double run = HemoEasing.easeOutCubic(Math.min(1.0, age / 7.0));
        card(p, v, Vec3.ZERO, right, up, 0.7 + 1.1 * flash, 0.7 + 1.1 * flash, SPARK, seed, CORE, alpha * Math.max(flash, 0.3F));
        card(p, v, Vec3.ZERO, right, up, 1.6 + width, 1.6 + width, GLOW, seed + 1, BOLT, fade);
        card(p, v, Vec3.ZERO, right, up, 1.2 + width, 1.2 + width, CRACKLE, seed + 2, NERVE, fade);
        // The action potential: three rings running out round the body, crown first.
        for (int r = 0; r < 3; r++) {
            double y = half * (0.9 - 0.9 * r);
            double ring = width * (1.1 + 1.6 * run) + 0.15 * r;
            float ra = fade * (float) (1.0 - run * 0.7);
            List<Vec3> loop = new ArrayList<>(25);
            for (int k = 0; k <= 24; k++) {
                double angle = k * Math.PI * 2 / 24;
                loop.add(new Vec3(Math.cos(angle) * ring, y + 0.05 * LiveNetGeometry.hash(seed + r, k), Math.sin(angle) * ring));
            }
            ribbonPath(p, v, loop, eye, 0.24, LINE, seed + 10 + r, NERVE, ra);
            ribbonPath(p, v, loop, eye, 0.09, LINE, seed + 20 + r, CORE, ra);
        }
        // Short bolts thrown off the body.
        for (int i = 0; i < 6; i++) {
            if (age > 10) break;
            double angle = i * Math.PI / 3 + seed * 0.3;
            Vec3 out = new Vec3(Math.cos(angle), 0.35 * LiveNetGeometry.hash(seed, i), Math.sin(angle)).normalize();
            Vec3 from = out.scale(width * 0.6), to = out.scale(width + 0.6 + 0.6 * run);
            List<Vec3> bolt = LiveNetGeometry.jag(List.of(from, from.lerp(to, 0.5), to), seed + i * 5 + (int) Math.floor(age / 2.0), 0.1);
            ribbonPath(p, v, bolt, eye, 0.26, 0.06, LINE, seed + 30 + i, NERVE, fade);
            ribbonPath(p, v, bolt, eye, 0.09, 0.02, LINE, seed + 40 + i, CORE, fade);
        }
        if (!seized) return;
        // Seized: a cage of jagged current round the body, re-struck every two ticks, for the cue's life.
        int strike = (int) Math.floor(age / 2.0);
        float cage = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.75) / 0.25)));
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + seed + strike * 0.15;
            Vec3 foot = new Vec3(Math.cos(angle) * width * 1.15, -half * 1.05, Math.sin(angle) * width * 1.15);
            Vec3 crown = new Vec3(Math.cos(angle + 0.5) * width * 0.9, half * 1.05, Math.sin(angle + 0.5) * width * 0.9);
            List<Vec3> bar = LiveNetGeometry.jag(List.of(foot, foot.lerp(crown, 0.33), foot.lerp(crown, 0.66), crown), seed + i * 11 + strike, 0.12);
            ribbonPath(p, v, bar, eye, 0.36, GLOW, seed + 65 + i, BOLT, cage);
            ribbonPath(p, v, bar, eye, 0.26, LINE, seed + 50 + i, NERVE, cage);
            ribbonPath(p, v, bar, eye, 0.1, LINE, seed + 60 + i, CORE, cage);
        }
        card(p, v, new Vec3(0, half * 0.6, 0), right, up, width * 1.6, width * 1.6, CRACKLE, seed + 70 + strike, NERVE, cage);
        card(p, v, new Vec3(0, -half * 0.6, 0), right, up, width * 1.6, width * 1.6, CRACKLE, seed + 71 + strike, NERVE, cage);
    }
}
