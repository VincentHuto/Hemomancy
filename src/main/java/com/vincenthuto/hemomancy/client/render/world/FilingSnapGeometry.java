package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Ferric pool's snap (ground blood, stage 3) and the clash that ends it.
 * <ul>
 * <li><b>The snap</b>, keyed to each snapped body and drawn from where it is each frame toward what draws it (the other
 * body, so the two halves meet, or its point in the pool): three field lines bowed between them, each beaded with iron
 * filings that stream along it point first, tightening as the bodies close; blood dragged off the body along the lines;
 * a hum of nerve-light at the body.</li>
 * <li><b>The clash</b>, a burst where they met: a white-hot flash, iron splinters thrown out tumbling, sparks raking
 * outward, blood flung off the blow and a ring of filings slapped flat round it.</li>
 * </ul>
 * Iron goes to the solid pass, blood and sparks to the Ferric flow pass.
 */
final class FilingSnapGeometry {
    private static final int BLOOD = FerricDuctilisGeometry.BLOOD, NERVE = FerricDuctilisGeometry.NERVE;
    private static final double GOLDEN = 2.39996;
    private static final int LINES = 3, BEADS = 10;

    private FilingSnapGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FILING_SNAP || form == Form.FILING_CLASH;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye, Vec3 right,
            Vec3 up, Vec3 origin, double time, float age, float alpha, Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.FILING_CLASH) clash(packet, p, iron, flow, eye, right, up, time, age, alpha);
        else if (body != null) snap(packet, p, iron, flow, eye, right, up, origin, time, age, alpha, body);
    }

    // ── The snap ──

    private static void snap(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, Vec3 origin, double time, float age, float alpha, Entity body) {
        double life = Math.max(1, packet.ticks());
        if (age >= life) return;
        boolean pool = packet.count() == FerricWakingRules.TOWARD_POOL;
        double tall = Math.max(0.5, body.getBbHeight());
        Vec3 start = new Vec3(0, tall * 0.45, 0);
        Vec3 target = packet.to().subtract(origin);
        Vec3 end = pool ? target.add(0, 0.05, 0) : start.lerp(new Vec3(target.x, start.y, target.z), 0.5);
        Vec3 path = end.subtract(start);
        if (path.lengthSqr() < 1e-4) return;
        int seed = Math.floorMod(body.getId() * 29, 113);
        double grip = HemoEasing.easeOutCubic(Math.min(1.0, age / 3.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (age - life + 4) / 4.0)));
        Vec3 axis = path.normalize();
        Vec3 side = axis.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 bend = axis.cross(side);
        // A hum of nerve-light at the body as the field takes it.
        FerricDuctilisGeometry.card(p, flow, start, right, up, 0.5 + 0.2 * Math.sin(time * 1.3), 0.5 + 0.2 * Math.sin(time * 1.3), 3, seed,
                NERVE, fade * 0.45F);
        for (int line = 0; line < LINES; line++) {
            double angle = line * Math.PI * 2 / LINES + seed;
            double bow = 0.35 * Math.min(1.0, path.length() / 3.0);
            Vec3 off = side.scale(Math.cos(angle) * bow).add(bend.scale(Math.sin(angle) * bow));
            List<Vec3> arc = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0 * grip;
                arc.add(start.lerp(end, s).add(off.scale(Math.sin(Math.PI * s))));
            }
            // Blood dragged off the body along the line.
            for (int k = 0; k + 1 < arc.size(); k += 2) {
                FerricDuctilisGeometry.ribbon(p, flow, arc.get(k), arc.get(Math.min(arc.size() - 1, k + 2)), 0.13, 0.03, time, seed + 10 + line * 5 + k,
                        eye, BLOOD, fade * 0.9F);
                FerricDuctilisGeometry.ribbon(p, flow, arc.get(k), arc.get(Math.min(arc.size() - 1, k + 2)), 0.035, 0.02, time, seed + 20 + line * 5 + k,
                        eye, NERVE, fade * 0.7F);
            }
            // The filings, beaded along it, streaming toward what draws the body.
            for (int b = 0; b < BEADS; b++) {
                double s = ((b + 0.5) / BEADS + time * 0.12) % 1.0;
                if (s > grip) continue;
                Vec3 at = along(arc, s / Math.max(grip, 1e-3));
                Vec3 ahead = along(arc, Math.min(1.0, s / Math.max(grip, 1e-3) + 0.05));
                LodestoneBedGeometry.needle(p, iron, at, ahead.subtract(at), 0.26, 0.032, seed + 30 + line * BEADS + b);
            }
        }
    }

    // ── The clash ──

    private static void clash(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        if (age >= life) return;
        double size = Math.max(0.5, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double t = age / life;
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.5) / 0.5)));
        // 1. The flash: white-hot where iron met iron.
        double flash = Math.max(0.0, 1.0 - age / 4.0);
        if (flash > 0) {
            FerricDuctilisGeometry.card(p, flow, Vec3.ZERO, right, up, size * (2.0 + 1.5 * (1 - flash)), size * (2.0 + 1.5 * (1 - flash)), 3, seed, NERVE,
                    alpha * (float) flash);
            FerricDuctilisGeometry.card(p, flow, Vec3.ZERO, right, up, size * 1.3, size * 1.3, 4, seed + 1, BLOOD, alpha * (float) flash);
        }
        // 2. Splinters of iron thrown out, tumbling and falling.
        for (int i = 0; i < 14; i++) {
            double angle = i * GOLDEN + seed;
            double rise = 0.15 + 0.25 * ThermalMotion.random(seed, i);
            Vec3 out = new Vec3(Math.cos(angle), rise, Math.sin(angle)).normalize();
            double speed = (0.16 + 0.12 * ThermalMotion.random(seed, i + 20)) * size;
            double tt = Math.min(age, life);
            Vec3 at = out.scale(speed * tt).add(0, -0.02 * tt * tt, 0);
            double spin = tt * 0.7 + i;
            Vec3 dir = out.scale(Math.cos(spin)).add(new Vec3(0, 1, 0).scale(Math.sin(spin)));
            LodestoneBedGeometry.needle(p, iron, at, dir, 0.3, 0.035, seed + 40 + i);
        }
        // 3. Sparks raking outward, shortening as they cool.
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + seed * 0.3;
            Vec3 out = new Vec3(Math.cos(angle), 0.25 * Math.sin(i * 1.3 + seed), Math.sin(angle));
            double reach = size * (0.4 + 1.6 * HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0)));
            double length = 0.8 * (1.0 - t);
            FerricDuctilisGeometry.ribbon(p, flow, out.scale(reach), out.scale(reach + length), 0.06, 0.02, time, seed + 60 + i, eye, NERVE,
                    fade);
        }
        // 4. Blood flung off the blow.
        for (int i = 0; i < 10; i++) {
            double angle = i * GOLDEN * 1.3 + seed;
            Vec3 out = new Vec3(Math.cos(angle), 0.4 + 0.4 * ThermalMotion.random(seed, i + 70), Math.sin(angle));
            Vec3 at = out.scale(0.12 * size * age).add(0, -0.018 * age * age, 0);
            FerricDuctilisGeometry.card(p, flow, at, right, up, 0.12, 0.12, 4, seed + 80 + i, BLOOD, fade);
        }
        // 5. A ring of filings slapped flat round it on the ground.
        double ring = size * (0.5 + 1.2 * HemoEasing.easeOutCubic(Math.min(1.0, age / 8.0)));
        Vec3 floor = new Vec3(0, -Math.max(0.3, packet.to().y - packet.from().y) + 0.03, 0);
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8 + seed;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 at = floor.add(out.scale(ring));
            Vec3 dir = out.add(0, 0.35, 0);
            LodestoneBedGeometry.needle(p, iron, at, dir, 0.18 * (1.0 - 0.5 * t), 0.02, seed + 100 + i);
        }
    }

    private static Vec3 along(List<Vec3> path, double t) {
        double at = Math.max(0.0, Math.min(1.0, t)) * (path.size() - 1);
        int i = Math.min(path.size() - 2, (int) Math.floor(at));
        return path.get(i).lerp(path.get(i + 1), at - i);
    }
}
