package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * A woken Ferric pool's major (ground blood, stage 3): plates of blood-iron closing on a body, and their crush.
 * <ul>
 * <li><b>The plates</b>, keyed to their body for the {@link FerricWakingRules#FOLD_TICKS} of the fold: a ring of
 * {@link FerricWakingRules#PLATES} slabs forms out of the blood round its feet (the iron filling up wet from the ground,
 * 0 to 6 ticks), lying open like petals; they fold inward on hinges at the ground, slowly at first and then slamming
 * shut over it ({@link FerricWakingRules#closed}), blood running down their faces and filings stitching their tops
 * together as they meet, a field's light tightening round the body at the last.</li>
 * <li><b>The crush</b>, a burst at the body's middle: a flash, the plates' shards thrown out tumbling, blood forced out
 * between them in a ring and a spray, and filings slapped flat round the feet.</li>
 * </ul>
 * Iron goes to the solid pass, blood and light to the Ferric flow pass. Points are offsets from the body's feet for the
 * plates and from its middle for the crush.
 */
final class ClosingPlatesGeometry {
    private static final int BLOOD = FerricDuctilisGeometry.BLOOD, NERVE = FerricDuctilisGeometry.NERVE;
    private static final double GOLDEN = 2.39996;
    private static final double FORM_TICKS = 6.0;
    /** How far a plate lies back from upright when open, and leans in over the body when shut, in radians. */
    private static final double OPEN = Math.toRadians(72.0), SHUT = Math.toRadians(-14.0);

    private ClosingPlatesGeometry() {}

    static boolean handles(Form form) {
        return form == Form.CLOSING_PLATES || form == Form.PLATE_CRUSH;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye, Vec3 right,
            Vec3 up, double time, float age, float alpha, Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.PLATE_CRUSH) crush(packet, p, iron, flow, eye, right, up, time, age, alpha);
        else if (body != null) fold(packet, p, iron, flow, eye, right, up, time, age, alpha, body);
    }

    // ── The fold ──

    private static void fold(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, Entity body) {
        // The crush takes over from the fold the tick the plates meet.
        if (age > FerricWakingRules.FOLD_TICKS + 0.5) return;
        double half = Math.max(0.25, body.getBbWidth() * 0.5);
        double tall = Math.max(0.6, body.getBbHeight());
        int seed = Math.floorMod(packet.count() * 37, 113);
        double closed = FerricWakingRules.closed(age);
        // A plate fills up wet from the ground as it forms, and runs back to blood if its body is lost.
        float form = (float) Math.min(1.0, age / FORM_TICKS) * Math.min(1.0F, alpha);
        int plates = FerricWakingRules.PLATES;
        double width = 2 * Math.PI * (half + 0.12) / plates * 1.08;
        double height = tall * 0.8 + 0.25;
        double reach = half + 0.08 + 0.75 * (1.0 - closed);
        double tilt = OPEN + (SHUT - OPEN) * closed;
        double spin = seed * 0.3;
        // 1. The plates, hinged at the ground round the feet, folding in.
        for (int i = 0; i < plates; i++) {
            double angle = i * Math.PI * 2 / plates + spin;
            double yaw = Math.atan2(Math.cos(angle), Math.sin(angle));
            double shiver = closed > 0.9 ? Math.sin(time * 3.1 + i) * 0.015 : 0.0;
            p.pushPose();
            p.translate(Math.cos(angle) * reach, 0.0, Math.sin(angle) * reach);
            p.mulPose(Axis.YP.rotation((float) yaw));
            p.mulPose(Axis.XP.rotation((float) (tilt + shiver)));
            FerricDuctilisGeometry.plate(p, iron, new Vec3(0, height * 0.5, 0), width, height, 0.09, seed + i * 9, form);
            // A second, narrower plate riveted on its face, so each reads as forged and layered.
            FerricDuctilisGeometry.plate(p, iron, new Vec3(0, height * 0.42, 0.06), width * 0.55, height * 0.62, 0.05, seed + i * 9 + 4, form);
            p.popPose();
        }
        // 2. Blood running down their faces, and filings stitching their tops as they meet.
        for (int i = 0; i < plates; i++) {
            double angle = i * Math.PI * 2 / plates + spin;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 hinge = out.scale(reach);
            Vec3 top = hinge.add(out.scale(Math.sin(tilt) * height)).add(0, Math.cos(tilt) * height, 0);
            Vec3 face = out.scale(0.06);
            double run = (time * 0.04 + i * 0.37) % 1.0;
            FerricDuctilisGeometry.ribbon(p, flow, top.lerp(hinge, 0.1).add(face), top.lerp(hinge, 0.1 + 0.8 * run).add(face), 0.07, 0.02, time,
                    seed + 50 + i, eye, BLOOD, alpha * form * 0.9F);
            if (closed > 0.6) {
                double next = (i + 1) * Math.PI * 2 / plates + spin;
                Vec3 otherOut = new Vec3(Math.cos(next), 0, Math.sin(next));
                Vec3 otherTop = otherOut.scale(reach).add(otherOut.scale(Math.sin(tilt) * height)).add(0, Math.cos(tilt) * height, 0);
                double stitch = (closed - 0.6) / 0.4;
                for (int k = 0; k < 3; k++) {
                    Vec3 at = top.lerp(otherTop, (k + 1) / 4.0).add(0, -0.1 * k, 0);
                    LodestoneBedGeometry.needle(p, iron, at, otherTop.subtract(top), 0.16 * stitch, 0.02, seed + 70 + i * 3 + k);
                }
            }
        }
        // 3. The field's light tightening round the body as the plates slam.
        double slam = HemoEasing.smoothstep(Math.max(0.0, (closed - 0.7) / 0.3));
        if (slam > 0) {
            FerricDuctilisGeometry.card(p, flow, new Vec3(0, tall * 0.5, 0), right, up, half * 2.6 * (1.4 - 0.4 * slam), tall * 0.8,
                    3, seed + 90, NERVE, alpha * (float) slam * 0.5F);
        }
        // 4. The blood the plates rose out of, pooled round the feet.
        FerricDuctilisGeometry.card(p, flow, new Vec3(0, 0.05, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), reach + 0.4, reach + 0.4, 4,
                seed + 95, BLOOD, alpha * 0.7F * (float) (1.0 - 0.5 * closed));
    }

    // ── The crush ──

    private static void crush(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        if (age >= life) return;
        double half = Math.max(0.3, packet.radius());
        double low = Math.max(0.3, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double t = age / life;
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.45) / 0.55)));
        // 1. The flash as the plates meet.
        double flash = Math.max(0.0, 1.0 - age / 5.0);
        if (flash > 0) {
            FerricDuctilisGeometry.card(p, flow, Vec3.ZERO, right, up, 1.6 + half, 1.8 + low, 3, seed, NERVE, alpha * (float) flash);
            FerricDuctilisGeometry.card(p, flow, Vec3.ZERO, right, up, 1.0 + half, 1.2 + low, 4, seed + 1, BLOOD, alpha * (float) flash);
        }
        // 2. The plates' shards thrown out tumbling.
        for (int i = 0; i < 12; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 out = new Vec3(Math.cos(angle), 0.3 + 0.5 * ThermalMotion.random(seed, i), Math.sin(angle));
            double speed = 0.14 + 0.1 * ThermalMotion.random(seed, i + 20);
            double tt = Math.min(age, life);
            Vec3 at = out.scale(speed * tt).add(0, -0.022 * tt * tt, 0);
            p.pushPose();
            p.translate(at.x, at.y, at.z);
            p.mulPose(Axis.YP.rotation((float) (angle + tt * 0.3)));
            p.mulPose(Axis.XP.rotation((float) (tt * (0.4 + 0.3 * ThermalMotion.random(seed, i + 40)))));
            double s = 0.18 + 0.12 * ThermalMotion.random(seed, i + 60);
            FerricDuctilisGeometry.plate(p, iron, Vec3.ZERO, s, s * 1.3, 0.06, seed + 80 + i, 1.0F);
            p.popPose();
        }
        // 3. Blood forced out between them: a spray, and a ring running out over the ground.
        for (int i = 0; i < 18; i++) {
            double angle = i * GOLDEN * 1.3 + seed;
            Vec3 out = new Vec3(Math.cos(angle), 0.2 + 0.6 * ThermalMotion.random(seed, i + 100), Math.sin(angle));
            Vec3 head = out.scale(0.2 * age).add(0, -0.016 * age * age, 0);
            Vec3 tail = out.scale(0.2 * Math.max(0, age - 1.5)).add(0, -0.016 * Math.max(0, age - 1.5) * Math.max(0, age - 1.5), 0);
            FerricDuctilisGeometry.ribbon(p, flow, tail, head, 0.05, 0.02, time, seed + 120 + i, eye, BLOOD, fade);
        }
        double ring = (half + 0.4) * (1.0 + 2.0 * HemoEasing.easeOutCubic(Math.min(1.0, age / 10.0)));
        FerricDuctilisGeometry.card(p, flow, new Vec3(0, -low + 0.04, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), ring, ring, 4, seed + 140, BLOOD,
                fade * 0.8F);
        // 4. Filings slapped flat round the feet.
        for (int i = 0; i < 18; i++) {
            double angle = i * Math.PI / 9 + seed;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 at = new Vec3(0, -low + 0.02, 0).add(out.scale(ring * (0.6 + 0.3 * ThermalMotion.random(seed, i + 160))));
            LodestoneBedGeometry.needle(p, iron, at, out.add(0, 0.2, 0), 0.2 * (1.0 - 0.6 * t), 0.022, seed + 180 + i);
        }
    }
}
