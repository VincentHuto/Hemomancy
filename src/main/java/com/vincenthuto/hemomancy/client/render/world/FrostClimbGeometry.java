package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.GlazeGeometry.FROST;
import static com.vincenthuto.hemomancy.client.render.world.GlazeGeometry.FROSTED;
import static com.vincenthuto.hemomancy.client.render.world.GlazeGeometry.SOLID;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Congeatio pool's middle (ground blood, stage 3), keyed to the body it takes, on the cruor and rime materials:
 * frost leaves the pool's mouth and runs over the ground to the body's feet as a white track with a crack down it (0 to
 * 6 ticks), then climbs it: a crust of frosted cruor panes closing round its legs and up to its waist, frozen spikes
 * bristling out of the crust and leaning up, frost spreading white over them, a puff of cold off the top. The ice holds,
 * then sheds flakes and thaws. Points are offsets from the body's feet.
 */
final class FrostClimbGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The climb's timeline: the track to the feet, the climb, and the thaw at the end of the cue. */
    private static final double TRACK = 6.0, CLIMB = 10.0, THAW = 12.0;
    private static final int PANES = 10, SPIKES = 12;

    private FrostClimbGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FROST_CLIMB;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor, VertexConsumer rime, Vec3 eye, Vec3 right,
            Vec3 up, Vec3 origin, double time, float age, float alpha, Entity body) {
        if (alpha <= 0 || body == null) return;
        double life = Math.max(THAW + 1, packet.ticks());
        if (age >= life) return;
        double tall = body.getBbHeight();
        double half = Math.max(0.25, packet.radius());
        int seed = Math.floorMod(packet.count() * 29, 113);
        double thaw = HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - THAW)) / THAW));
        float a = alpha * (float) (1.0 - thaw);

        // 1. The track over the ground from the pool's mouth to the feet.
        Vec3 mouth = packet.to().subtract(origin);
        double run = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / TRACK));
        if (mouth.lengthSqr() > 0.04) {
            List<Vec3> track = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0 * run;
                Vec3 at = mouth.lerp(Vec3.ZERO, s);
                track.add(new Vec3(at.x, Math.max(0.02, at.y * (1 - s)) + 0.02, at.z));
            }
            for (int k = 0; k < track.size(); k++) {
                double crust = 0.16 + 0.06 * ThermalMotion.random(seed, k);
                card(p, rime, track.get(k), new Vec3(1, 0, 0), new Vec3(0, 0, 1), crust, crust, FROST, seed + k, TINT, a * 0.9F);
            }
            ribbonPath(p, rime, track, eye, 0.03, 0.03, FROSTED, seed + 10, TINT, a);
        }
        double climb = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - TRACK * 0.7) / CLIMB));
        if (climb <= 0.01) return;
        double reach = tall * 0.55 * climb;

        // 2. The crust: panes of frosted cruor closing round the legs, frost white over them.
        for (int i = 0; i < PANES; i++) {
            double angle = i * Math.PI * 2 / PANES + seed;
            double r = half * (1.12 - 0.08 * climb);
            Vec3 foot = new Vec3(Math.cos(angle) * r * 1.15, 0.0, Math.sin(angle) * r * 1.15);
            Vec3 top = new Vec3(Math.cos(angle) * r * 0.95, reach * (0.75 + 0.25 * ThermalMotion.random(seed, i)), Math.sin(angle) * r * 0.95);
            ribbonPath(p, rime, List.of(foot, foot.lerp(top, 0.5), top), eye, 0.1 * (0.6 + half), 0.04, SOLID, seed + 20 + i, TINT, a);
            for (int k = 0; k < 3; k++) {
                Vec3 at = foot.lerp(top, 0.2 + 0.3 * k).scale(1.05);
                card(p, rime, at, right, up, 0.16 + 0.06 * half, 0.18 + 0.06 * half, FROST, seed + 40 + i * 3 + k, TINT, a * 0.9F);
            }
        }
        // 3. Spikes bristling out of the crust and leaning up, in three passes: a frosted base, a dark root, a pale core.
        for (int i = 0; i < SPIKES; i++) {
            double angle = i * GOLDEN + seed;
            double h = reach * (0.15 + 0.8 * ThermalMotion.random(seed, i + 60));
            double own = HemoEasing.easeOutCubic(HemoEasing.clamp01((climb * reach - h) / Math.max(0.05, tall * 0.12) + 0.3));
            if (own <= 0.01) continue;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 root = out.scale(half * 1.05).add(0, h, 0);
            double length = (0.28 + 0.22 * ThermalMotion.random(seed, i + 80)) * own * (1.0 - 0.4 * thaw);
            Vec3 tip = root.add(out.scale(0.75).add(0, 0.65, 0).normalize().scale(length));
            List<Vec3> spike = List.of(root, root.lerp(tip, 0.5), tip);
            ribbonPath(p, rime, spike, eye, 0.09, 0.003, SOLID, seed + 100 + i, TINT, a);
            ribbonPath(p, cruor, spike.subList(0, 2), eye, 0.035, 0.02, SOLID, seed + 120 + i, CLOT, a);
            ribbonPath(p, cruor, spike, eye, 0.015, 0.001, FROSTED, seed + 140 + i, CORE, a);
        }
        // 4. Cold puffing off the top, and flakes shed as it thaws.
        double puff = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - TRACK) / 14.0));
        for (int i = 0; i < 4; i++) {
            double angle = i * 1.57 + seed;
            Vec3 at = new Vec3(Math.cos(angle) * half * (1.1 + 0.6 * puff), reach + 0.1 + 0.3 * puff, Math.sin(angle) * half * (1.1 + 0.6 * puff));
            card(p, rime, at, right, up, 0.2 + 0.25 * puff, 0.2 + 0.25 * puff, WISP, seed + 160 + i, TINT,
                    alpha * (float) (0.65 * (1.0 - puff)));
        }
        if (thaw > 0.0) {
            for (int i = 0; i < 8; i++) {
                double angle = i * GOLDEN + seed + 2.0;
                double fall = thaw * 0.6;
                Vec3 at = new Vec3(Math.cos(angle) * half * (1.2 + thaw * 0.5), reach * ThermalMotion.random(seed, i + 180) - fall, Math.sin(angle) * half * (1.2 + thaw * 0.5));
                card(p, rime, at.add(0, Math.max(0.0, 0.05 - at.y), 0), right, up, 0.05, 0.05, FROST, seed + 190 + i, TINT, alpha * (float) (1.0 - thaw));
            }
        }
    }
}
