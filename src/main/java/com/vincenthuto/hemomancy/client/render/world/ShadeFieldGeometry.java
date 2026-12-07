package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.UMBRA_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.UMBRA_WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.CUT;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.INK_LINE;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.VOID;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.circle;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.flat;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.thread;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A woken Tenebris pool's middle (ground blood, stage 3), on the Umbra material: the low dark field, and the bodies it
 * holds blind.
 * <ul>
 * <li><b>The field</b>, a burst keyed by where it stands (a zero life sinks it): ink runs out of the pool across the
 * surface to the field's reach in its first ticks, a ragged ink edge with a violet thread marking how far it holds. Inside
 * it the ground lies under a low, partly clear shade, long fronds of ink reach from the pool to the edge and curl at their
 * ends as ink does in water, and slow drifts of shade roll along a hand above the ground. In its last ticks the fronds draw
 * back into the pool and the edge closes after them.</li>
 * <li><b>A body held blind</b>, keyed to it: a thread of the field's ink climbs its back to its head and knots into a band
 * across its eyes, two loose tails hanging from the knot behind; it lets go as the field sinks.</li>
 * </ul>
 * Points are offsets from the cue's origin: the pool's anchor for the field, the body's feet for the band.
 */
final class ShadeFieldGeometry {
    private static final int INK = 0xFFFFFF, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The field's timeline: the ink running out, and drawing back in its last ticks. */
    private static final double RUN_TICKS = 10.0, SINK_TICKS = 14.0;
    /** The band's climb up the body. */
    private static final double CLIMB_TICKS = 8.0;
    private static final int FRONDS = 16;

    private ShadeFieldGeometry() {}

    static boolean handles(Form form) {
        return form == Form.SHADE_FIELD || form == Form.SHADE_BLIND;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin,
            double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.SHADE_FIELD) field(packet, p, ink, eye, right, up, time, age, alpha);
        else if (body != null) blind(packet, p, ink, eye, right, up, origin, time, age, alpha, body);
    }

    // ── The field ──

    private static void field(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(TenebrisWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        double reach = Math.max(1.0, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double out = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / RUN_TICKS));
        double back = HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - SINK_TICKS)) / SINK_TICKS));
        double held = out * (1.0 - back);
        if (held <= 0.002) return;
        float a = alpha * (float) Math.min(1.0, held * 1.6);
        double edge = reach * held;

        // 1. The low shade over the ground inside the edge: dark at the middle, thinning outward, slowly turning.
        int patches = 22;
        for (int i = 0; i < patches; i++) {
            double rim = Math.sqrt((i + 0.5) / patches);
            double angle = i * GOLDEN + seed + time * 0.006;
            double size = (1.0 + 0.4 * ThermalMotion.random(seed, i)) * (1.0 - 0.35 * rim);
            flat(p, ink, f, f.at(angle, edge * 0.8 * rim, 0.01 + 0.001 * i), size * (0.5 + 0.5 * held), UMBRA_WISP, seed + i, INK,
                    a * (float) (0.75 - 0.3 * rim));
        }
        // The pool itself as the well the field rose from, the ground about it darkest.
        flat(p, ink, f, f.normal.scale(0.03), 0.9 + 0.5 * held, UMBRA_WISP, seed + 19, INK, a * 0.8F);
        flat(p, ink, f, f.normal.scale(0.035), 0.45 + 0.25 * held, VOID, seed + 20, INK, a * 0.95F);

        // 2. The edge: a bank of shade a hand high, soft and ragged, with a thin ink line at its foot.
        List<Vec3> ring = circle(f, edge, 0.03, seed, 48);
        ribbonPath(p, ink, ring, eye, 0.06, INK_LINE, seed + 30, INK, a * 0.6F);
        for (int k = 0; k < 44; k++) {
            double angle = k * Math.PI * 2 / 44 + seed + 0.1 * Math.sin(k * 3.7);
            double drift = Math.sin(time * 0.05 + k * 1.9) * 0.08;
            Vec3 at = f.at(angle, edge * (0.96 + drift * 0.3), 0.0).add(rise.scale(0.2 + 0.12 * ThermalMotion.random(seed, k + 200)));
            double puff = 0.5 + 0.25 * ThermalMotion.random(seed, k + 220);
            card(p, ink, at, right, up, puff, puff * 0.55, UMBRA_WISP, seed + 230 + k, INK, a * 0.45F);
        }

        // 3. Fronds from the pool to the edge, curling at their ends, with blots where they curl.
        for (int i = 0; i < FRONDS; i++) {
            double angle = i * Math.PI * 2 / FRONDS + seed + 0.25 * Math.sin(i * 2.3 + seed);
            double length = edge * (0.6 + 0.35 * ThermalMotion.random(seed, i + 40));
            List<Vec3> frond = thread(f, angle, 0.3, Math.max(0.35, length), seed + i);
            // The curl: the frond's end hooks round, swaying.
            Vec3 tip = frond.getLast();
            double hook = (i % 2 == 0 ? 1.0 : -1.0) * (1.2 + 0.4 * Math.sin(time * 0.06 + i));
            for (int k = 1; k <= 4; k++) {
                double s = k / 4.0;
                frond.add(tip.add(f.out(angle + hook * s * 1.6).scale(0.22 * s * held)).subtract(f.out(angle).scale(0.05 * s)));
            }
            ribbonPath(p, ink, frond, eye, 0.13, 0.025, INK_LINE, seed + 50 + i, INK, a * 0.9F);
            if (i % 3 == 0) ribbonPath(p, ink, frond.subList(0, frond.size() / 2), eye, 0.022, 0.01, CUT, seed + 70 + i, INK, a * 0.4F);
            flat(p, ink, f, frond.get(frond.size() - 3).add(f.normal.scale(0.012)), 0.06, VOID, seed + 90 + i, INK, a * 0.85F);
        }

        // 4. Drifts of shade rolling a hand above the ground, outward from the pool.
        for (int i = 0; i < 8; i++) {
            double cycle = (time * 0.008 + ThermalMotion.random(seed, i + 110)) % 1.0;
            double angle = i * GOLDEN + seed + 2.0;
            Vec3 at = f.at(angle, edge * (0.15 + 0.7 * cycle), 0.0).add(rise.scale(0.25 + 0.25 * ThermalMotion.random(seed, i + 120)));
            double cloud = 0.45 + 0.35 * cycle;
            card(p, ink, at, right, up, cloud, cloud * 0.6, UMBRA_WISP, seed + 130 + i, INK, a * (float) (0.32 * Math.sin(Math.PI * cycle)));
        }

        // 5. As it rises: a ring of dark thrown off the pool and a puff of shade.
        if (age < RUN_TICKS * 1.4) {
            double rush = HemoEasing.clamp01(age / (RUN_TICKS * 1.4));
            ribbonPath(p, ink, circle(f, reach * rush, 0.05, seed + 3, 32), eye, 0.18 * (1.0 - rush) + 0.02, INK_LINE, seed + 140, CLOT,
                    alpha * (float) (1.0 - rush));
            card(p, ink, rise.scale(0.4 + 0.5 * rush), right, up, 0.6 + 0.8 * rush, 0.6 + 0.8 * rush, UMBRA_WISP, seed + 141, INK,
                    alpha * (float) (0.7 * (1.0 - rush)));
        }
    }

    // ── A body held blind ──

    private static void blind(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, Entity body) {
        double half = Math.max(0.25, packet.radius());
        double eyes = body.getEyeHeight();
        int seed = Math.floorMod(packet.count() * 37, 113);
        double life = Math.max(1, packet.ticks());
        double climb = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / CLIMB_TICKS));
        double letGo = HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - 10.0)) / 10.0));
        float a = alpha * (float) (1.0 - letGo);
        if (a <= 0.003F) return;
        double yaw = Math.toRadians(-body.getYHeadRot());
        Vec3 facing = new Vec3(Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 side = new Vec3(facing.z, 0, -facing.x);
        Vec3 behind = facing.scale(-half * 1.1);

        // A thread of the field's ink from the ground toward the field, up the back to the head.
        Vec3 toField = packet.to().subtract(origin);
        Vec3 ground = new Vec3(toField.x, 0.02, toField.z);
        Vec3 foot = ground.lengthSqr() > 1.0E-4 ? ground.normalize().scale(Math.min(0.9, ground.length())).add(0, 0.02, 0) : behind;
        List<Vec3> thread = new ArrayList<>(10);
        thread.add(foot);
        for (int k = 0; k <= 7; k++) {
            double s = k / 7.0;
            thread.add(behind.add(side.scale(0.06 * Math.sin(s * 5 + time * 0.1))).add(0, 0.05 + s * eyes * 0.95, 0));
        }
        int shown = Math.max(2, (int) Math.ceil(thread.size() * climb));
        ribbonPath(p, ink, thread.subList(0, Math.min(shown, thread.size())), eye, 0.06, 0.035, INK_LINE, seed, INK, a * 0.85F);
        if (climb < 0.9) return;

        // The band across the eyes, tight round the head.
        double tie = HemoEasing.smoothstep(HemoEasing.clamp01((age - CLIMB_TICKS) / 5.0));
        List<Vec3> band = new ArrayList<>(19);
        for (int k = 0; k <= 18; k++) {
            double angle = k * Math.PI * 2 / 18;
            Vec3 round = facing.scale(Math.cos(angle)).add(side.scale(Math.sin(angle))).scale(half * (1.18 - 0.06 * tie));
            band.add(round.add(0, eyes + 0.03 * Math.sin(angle * 2), 0));
        }
        ribbonPath(p, ink, band, eye, 0.08 * tie, INK_LINE, seed + 1, INK, a);
        ribbonPath(p, ink, band, eye, 0.02 * tie, CUT, seed + 2, INK, a * 0.5F);
        // Where it crosses the eyes the ink lies thickest.
        card(p, ink, facing.scale(half * 1.16).add(0, eyes, 0), side, new Vec3(0, 1, 0), half * 0.75 * tie, 0.09 * tie, VOID, seed + 3, INK,
                a * 0.9F);
        // The knot behind, and its two tails swaying loose.
        Vec3 knot = behind.add(0, eyes, 0);
        card(p, ink, knot, right, up, 0.08 * tie, 0.08 * tie, UMBRA_FOCUS, seed + 4, INK, a);
        for (int tail = -1; tail <= 1; tail += 2) {
            List<Vec3> loose = new ArrayList<>(6);
            for (int k = 0; k <= 5; k++) {
                double s = k / 5.0;
                double sway = Math.sin(time * 0.09 + tail + s * 2.0) * 0.08 * s;
                loose.add(knot.add(facing.scale(-0.25 * s * tie)).add(side.scale(tail * 0.07 * s + sway)).add(0, -0.3 * s * tie, 0));
            }
            ribbonPath(p, ink, loose, eye, 0.05 * tie, 0.012, INK_LINE, seed + 5 + tail, INK, a * 0.85F);
        }
    }
}
