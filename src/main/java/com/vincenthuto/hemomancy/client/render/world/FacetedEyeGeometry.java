package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.CORE;
import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.GOLD;
import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.TINT;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.EYE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.SLASH;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WHITE_BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Lux pool's faceted eye and its answers (ground blood, stage 3), on the Lux material. Not Seraphae's eye opened
 * in a chest and not a pane: a cut gem of light standing over the spent pool, looking.
 * <ul>
 * <li><b>The eye</b> ({@code FACETED_EYE}, keyed by where it stands; its life closes it): a stalk of light rising from
 * the pool to it; a ring of eight facets, cut edges joining their points, turning slowly about it; two lids parting over
 * an iris ring and a white pupil, opening 0 to 6 ticks; glints running round the facets; at the end the lids close.</li>
 * <li><b>An answer</b> ({@code EYE_ANSWER}): a beam from the eye to the shooter, a dense white core in a sheath that
 * widens with range, a flare at the eye and a splash with rays at the shooter; or, for a shot burnt away with nothing to
 * answer, a flare where it burnt.</li>
 * </ul>
 * Points are offsets from the eye.
 */
final class FacetedEyeGeometry {
    private static final double OPEN_TICKS = 6.0, CLOSE_TICKS = 8.0;
    private static final int FACETS = 8;

    private FacetedEyeGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FACETED_EYE || form == Form.EYE_ANSWER;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0 || age >= Math.max(1, packet.ticks())) return;
        if (packet.form() == Form.FACETED_EYE) gem(packet, p, v, eye, right, up, time, age, alpha);
        else answer(packet, p, v, eye, right, up, age, alpha);
    }

    /** The eye standing over the pool. */
    private static void gem(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double open = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / OPEN_TICKS))
                * (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - CLOSE_TICKS)) / CLOSE_TICKS)));
        float a = alpha * (float) Math.max(0.15, open);
        Vec3 ground = packet.to().subtract(packet.from());
        double pool = Math.max(0.3, packet.radius());
        double breath = 1.0 + 0.06 * Math.sin(time * 0.35 + seed);
        double size = 0.55 * breath;
        // 1. The stalk of light from the pool to the eye, and a glow on the ground under it.
        ribbonPath(p, v, List.of(ground, ground.scale(0.5), Vec3.ZERO), eye, new double[] {pool * 0.7, 0.3, 0.12}, BEAM, seed, TINT, a * 0.6F);
        ribbonPath(p, v, List.of(ground, Vec3.ZERO), eye, 0.12, 0.06, WHITE_BEAM, seed + 1, TINT, a * 0.8F);
        card(p, v, ground.add(0, 0.05, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), pool * 1.4, pool * 1.4, FOCUS, seed + 2, GOLD, a * 0.6F);
        card(p, v, ground.add(0, 0.06, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), pool * 1.2, pool * 1.2, RIPPLE, seed + 3, TINT, a);
        // 2. The facets: eight points on a ring round the eye in the camera's plane, cut edges between them, turning.
        double turn = time * 0.03 + seed;
        List<Vec3> ring = new ArrayList<>(FACETS + 1), inner = new ArrayList<>(FACETS + 1);
        for (int i = 0; i <= FACETS; i++) {
            double angle = turn + i * Math.PI * 2 / FACETS;
            double reach = size * (i % 2 == 0 ? 1.55 : 1.2) * (0.6 + 0.4 * open);
            ring.add(right.scale(Math.cos(angle) * reach).add(up.scale(Math.sin(angle) * reach)));
            inner.add(right.scale(Math.cos(angle + Math.PI / FACETS) * size * 0.85).add(up.scale(Math.sin(angle + Math.PI / FACETS) * size * 0.85)));
        }
        card(p, v, Vec3.ZERO, right, up, size * 3.2, size * 3.2, POOL, seed + 4, TINT, a * 0.7F);
        card(p, v, Vec3.ZERO, right, up, size * 2.2, size * 2.2, POOL, seed + 7, GOLD, a * 0.6F);
        ribbonPath(p, v, ring, eye, 0.12, RIBBON, seed + 5, TINT, a);
        ribbonPath(p, v, inner, eye, 0.09, RIBBON, seed + 6, GOLD, a);
        for (int i = 0; i < FACETS; i++) {
            ribbonPath(p, v, List.of(ring.get(i), inner.get(i)), eye, 0.08, RIBBON, seed + 10 + i, i % 2 == 0 ? TINT : CORE, a);
            ribbonPath(p, v, List.of(ring.get(i), Vec3.ZERO), eye, 0.05, RIBBON, seed + 60 + i, TINT, a * 0.45F);
            float glint = (float) Math.pow(Math.max(0.0, Math.sin(time * 0.5 + i * 0.8 + seed)), 8.0);
            if (glint > 0.05F) {
                card(p, v, ring.get(i), right, up, 0.1 + 0.22 * glint, 0.1 + 0.22 * glint, FOCUS, seed + 20 + i, TINT, a * glint);
                Vec3 out = ring.get(i).normalize();
                ribbonPath(p, v, List.of(ring.get(i), ring.get(i).add(out.scale(0.4 * glint))), eye, 0.04, 0.005, SLASH, seed + 30 + i, GOLD,
                        a * glint);
            }
        }
        // 3. The lids parting over an iris ring and a white pupil.
        double gape = 0.32 * size * open;
        card(p, v, Vec3.ZERO, right, up, size * 1.2, Math.max(0.03, gape * 1.4), EYE, seed + 40, TINT, a);
        card(p, v, Vec3.ZERO, right, up, size * 0.85 * open, size * 0.85 * open, RIPPLE, seed + 41, GOLD, a);
        card(p, v, Vec3.ZERO, right, up, size * 0.7 * open, size * 0.7 * open, RIPPLE, seed + 43, TINT, a);
        card(p, v, Vec3.ZERO, right, up, size * 0.55 * open + 0.1, size * 0.55 * open + 0.1, FOCUS, seed + 42, TINT, alpha);
        for (int s = -1; s <= 1; s += 2) {
            List<Vec3> lid = new ArrayList<>(7);
            for (int i = 0; i <= 6; i++) {
                double x = (i / 6.0 - 0.5) * 2.0;
                lid.add(right.scale(x * size * 0.95).add(up.scale(s * gape * (1.0 - x * x) + s * 0.02)));
            }
            ribbonPath(p, v, lid, eye, 0.1, RIBBON, seed + 45 + s, TINT, a);
        }
        // A haze of light round it, drifting up.
        for (int i = 0; i < 3; i++) {
            double cycle = (time * 0.02 + i / 3.0) % 1.0;
            card(p, v, up.scale(0.2 + 0.8 * cycle).add(right.scale(0.3 * Math.sin(i * 2.1 + seed))), right, up, 0.5, 0.6, WISP, seed + 50 + i, TINT,
                    a * 0.3F * (float) Math.sin(Math.PI * cycle));
        }
    }

    /** A beam answering a shot, or a flare where a shot was burnt away. */
    private static void answer(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = age / life;
        int seed = Math.floorMod((int) (packet.to().x * 23 + packet.to().z * 41), 113);
        Vec3 end = packet.to().subtract(packet.from());
        float flash = (float) Math.max(0.0, 1.0 - age / 4.0);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.3) / 0.7)));
        if (packet.count() == LuxWakingRules.BURNT) {
            card(p, v, end, right, up, 0.4 + 0.6 * flash, 0.4 + 0.6 * flash, FOCUS, seed, TINT, fade);
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3 + seed;
                Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
                ribbonPath(p, v, List.of(end.add(out.scale(0.1)), end.add(out.scale(0.5 + 0.4 * flash))), eye, 0.05, 0.006, SLASH, seed + 1 + i,
                        GOLD, fade);
            }
            ribbonPath(p, v, List.of(Vec3.ZERO, end), eye, 0.06, 0.02, RIBBON, seed + 8, TINT, fade * 0.6F);
            return;
        }
        double length = end.length();
        if (length < 0.2) return;
        Vec3 dir = end.scale(1.0 / length);
        double grow = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / 2.0));
        Vec3 tip = end.scale(grow);
        // 1. The sheath, widening with range, and the dense white core.
        int n = 8;
        List<Vec3> sheath = new ArrayList<>(n + 1);
        double[] widths = new double[n + 1];
        for (int i = 0; i <= n; i++) {
            double s = i / (double) n;
            sheath.add(tip.scale(s));
            widths[i] = 0.35 + 0.08 * length * s;
        }
        ribbonPath(p, v, sheath, eye, widths, BEAM, seed + 10, TINT, fade);
        ribbonPath(p, v, List.of(Vec3.ZERO, tip), eye, 0.4, 0.32, WHITE_BEAM, seed + 11, TINT, fade);
        ribbonPath(p, v, List.of(Vec3.ZERO, tip), eye, 0.14, 0.1, RIBBON, seed + 12, GOLD, fade);
        Vec3 side = LuxUmbraGeometry.facingSide(dir, eye.subtract(end.scale(0.5)));
        for (int i = 0; i < 2; i++) {
            Vec3 off = side.scale((i == 0 ? -1 : 1) * 0.1);
            ribbonPath(p, v, List.of(off, tip.add(off)), eye, 0.08, WHITE_BEAM, seed + 13 + i, TINT, fade * 0.45F);
        }
        // 2. The flare at the eye, and the splash with rays at the shooter.
        card(p, v, Vec3.ZERO, right, up, 0.5 + 0.7 * flash, 0.5 + 0.7 * flash, FOCUS, seed + 20, TINT, alpha * Math.max(flash, 0.3F));
        if (grow < 0.99) return;
        card(p, v, tip, right, up, 0.5 + 0.5 * flash, 0.5 + 0.5 * flash, FOCUS, seed + 21, TINT, fade);
        card(p, v, tip, right, up, Math.max(0.3, packet.radius()) * 3.0, Math.max(0.3, packet.radius()) * 3.0, RIPPLE, seed + 22, GOLD, fade);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + seed;
            Vec3 ray = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle))).subtract(dir.scale(0.4)).normalize();
            ribbonPath(p, v, List.of(tip.add(ray.scale(0.1)), tip.add(ray.scale(0.6 + 0.5 * flash))), eye, 0.05, 0.006, SLASH, seed + 30 + i,
                    i % 2 == 0 ? TINT : CORE, fade);
        }
    }
}
