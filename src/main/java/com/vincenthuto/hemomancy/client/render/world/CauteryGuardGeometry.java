package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ground;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Cautery, Flammeus's school guard (blood moveset, stage 3): the guarding forearm crusts over with dark clot whose seeded
 * cracks glow from clot to a pale core as the heat banks, knots of heat show through at the elbow and the wrist, and the
 * cupped palm holds a molten clot that grows with the bank and sheds flakes of crust. A drunk shot's spatter is pulled
 * into the palm along a short molten ribbon. On release the clot leaves as one slug with a short tail, flying straight,
 * and splashes flat where it stops: molten spatter thrown along the look over the ground, and flame tongues standing up
 * out of it at seeded points, uneven and with gaps, that shrink as the spatter darkens to clot. A guard dropped with heat
 * in it gives the heat up as smoke. Points are offsets from the cue's origin: the wearer's feet for the raised guard.
 */
final class CauteryGuardGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** The crust's own shade: dark clot cold, a dull ember red at full heat, so the cracks carry the glow. */
    private static final int CRUST_COLD = 0x4A0A14, CRUST_HOT = 0x9A2A22;
    /** Flame shader shapes. */
    private static final int FLAME = 0, SMOKE = 1, EMBER = 2;
    /** Molten shader shapes: a soft pool card, a glossy solid face, a crusted solid face. */
    private static final int POOL = 0, GLOSS = 1, CRUST = 2;
    private static final int CRUST_SAMPLES = 7, CRACKS = 3, FLAKES = 3;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private CauteryGuardGeometry() {}

    static boolean handles(Form form) {
        return form == Form.CAUTERY_GUARD || form == Form.CAUTERY_DRINK || form == Form.CAUTERY_VENT;
    }

    /** The raised guard is drawn from the wearer's pose; the drink and the vent are bursts. */
    static boolean anchored(Form form) {
        return form == Form.CAUTERY_GUARD;
    }

    /** The raised guard on the wearer's off forearm, its heat on the cue's count. */
    static void guard(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame) {
        if (alpha <= 0) return;
        int heat = CauteryRules.heatOf(packet.count());
        double share = CauteryVisualRules.heatShare(heat);
        int seed = Math.floorMod(packet.entityId() * 31, 113);
        double s = frame.scale();
        double grow = HemoEasing.smoothstep(CauteryVisualRules.raised(age));
        // The Staff is in the main hand; the guard is the other forearm.
        int mainSide = frame.hand().dot(frame.right()) < -1e-3 ? -1 : 1;
        int side = -mainSide;
        double pitch = -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, frame.look().y))));
        Vec3 elbow, wrist, palm, forward;
        if (frame.firstPerson()) {
            // The off forearm reaches in from the lower edge of the view, toward where the vent will go: raised a little
            // over the estimated hand, which sits just under the frame's edge.
            Vec3 look = frame.look().lengthSqr() < 1e-6 ? frame.forward() : frame.look().normalize();
            wrist = CasterFrame.estimateHand(frame.headYaw(), s, frame.crouching(), true, look, side).add(UP.scale(0.1 * s))
                    .add(look.scale(0.08 * s));
            elbow = wrist.subtract(look.scale(0.38 * s)).add(UP.scale(-0.16 * s));
            forward = look;
            palm = wrist.add(look.scale(0.1 * s));
        } else {
            elbow = vec(CauteryVisualRules.alongArm(frame.bodyYaw(), pitch, frame.crouching(), s, side, grow, CauteryVisualRules.ELBOW));
            wrist = vec(CauteryVisualRules.alongArm(frame.bodyYaw(), pitch, frame.crouching(), s, side, grow, CauteryVisualRules.WRIST));
            palm = vec(CauteryVisualRules.alongArm(frame.bodyYaw(), pitch, frame.crouching(), s, side, grow, 1.0));
            Vec3 along = palm.subtract(elbow);
            forward = along.lengthSqr() < 1e-6 ? frame.forward() : along.normalize();
        }
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6 + seed)), 4);
        float body = alpha * (float) grow;

        // 1. Shell: one wrapped crust of dark clot over the forearm, closing from the elbow to the wrist as it is raised.
        List<Vec3> crust = new ArrayList<>(CRUST_SAMPLES);
        for (int i = 0; i < CRUST_SAMPLES; i++) {
            double t = i / (CRUST_SAMPLES - 1.0);
            // In first person the near part of the arm would wall off the view.
            if (frame.firstPerson() && t < 0.4) continue;
            if (t > grow + 1e-3) break;
            crust.add(elbow.lerp(wrist, t));
        }
        if (crust.size() >= 2) {
            double[] widths = new double[crust.size()];
            // Wider than the arm's own half-thickness (two pixels), so the crust wraps it rather than lying on it.
            for (int i = 0; i < widths.length; i++) widths[i] = (0.2 - 0.04 * i / (widths.length - 1.0)) * s;
            int shell = lerpColor(CRUST_COLD, CRUST_HOT, share);
            ribbonPath(p, molten, crust, eye, widths, CRUST, seed, shell, body);
            // The crust's broken edge: plates of clot standing a little proud of the shell.
            for (int i = 1; i < crust.size(); i += 2) {
                Vec3 at = crust.get(i).add(eye.subtract(crust.get(i)).normalize().scale(0.03 * s));
                chunk(p, molten, at, 0.05 * s, seed + 40 + i, i * 1.3 + seed, body, CRUST);
            }

            // 2. Sinew: the seeded cracks, glowing from clot to pale core as the heat climbs, widening, on a heartbeat.
            int color = lerpColor(CLOT, CORE, share);
            float glow = body * (float) (0.45 + 0.55 * share) * (0.8f + 0.2f * pulse);
            double width = (0.012 + 0.03 * share) * s * (0.85 + 0.3 * pulse);
            for (int crack = 0; crack < CRACKS; crack++) {
                List<Vec3> line = new ArrayList<>(crust.size());
                for (int i = 0; i < crust.size(); i++) {
                    Vec3 at = crust.get(i);
                    Vec3 toEye = eye.subtract(at).normalize();
                    Vec3 across = LuxUmbraGeometry.facingSide(forward, eye.subtract(at));
                    double jag = (ThermalMotion.random(seed + crack * 7, i) - 0.5) * 0.16 * s + (crack - 1) * 0.05 * s;
                    line.add(at.add(across.scale(jag)).add(toEye.scale(0.045 * s)));
                }
                ribbonPath(p, molten, line, eye, width, POOL, seed + 10 + crack, color, glow);
            }
        }

        // 3. Knots: heat showing through the crust at the elbow and the wrist; the wrist swells with the bank.
        float knot = alpha * (float) grow * (0.6f + 0.4f * pulse);
        if (!frame.firstPerson())
            card(p, flame, elbow.add(eye.subtract(elbow).normalize().scale(0.06 * s)), right, up, 0.09 * s, 0.09 * s, EMBER,
                    seed + 20, CORE, knot * (float) (0.4 + 0.6 * share));
        double wristSize = (0.08 + 0.16 * share) * s * (1 + 0.15 * pulse);
        card(p, flame, wrist.add(eye.subtract(wrist).normalize().scale(0.06 * s)), right, up, wristSize, wristSize, EMBER,
                seed + 21, CORE, knot);

        // 4. Business end: the palm cupped outward, holding a molten clot that grows with the heat.
        Vec3 clot = palm.add(forward.scale(0.06 * s));
        double size = (0.06 + 0.12 * share) * s * grow;
        chunk(p, molten, clot, size, seed + 30, time * 0.02 + seed, alpha, GLOSS);
        card(p, flame, clot, right, up, size * 2.2, size * 2.2, EMBER, seed + 31, CORE, alpha * (float) (0.35 + 0.5 * share));
        int licks = 1 + heat / 4;
        for (int i = 0; i < licks; i++) {
            double a = i * 2.39996 + seed;
            Vec3 lean = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(0.05);
            Vec3 root = clot.add(Math.cos(a) * size * 0.6, size * 0.5, Math.sin(a) * size * 0.6);
            double height = (0.12 + 0.4 * share) * s * (0.8 + 0.2 * Math.sin(time * 0.9 + i * 1.7 + seed));
            ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, lean, height, time, seed + 32 + i), eye,
                    0.04 * s + 0.04 * s * share, seed + 32 + i, alpha);
        }
        // Flakes of crust lift off the clot and are carried up by its heat; never near the eye in first person.
        if (!frame.firstPerson()) {
            for (int i = 0; i < FLAKES; i++) {
                double cycle = (time * (0.03 + 0.02 * share) + i / (double) FLAKES + seed * 0.07) % 1.0;
                Vec3 at = clot.add(Math.sin(i * 2.1 + seed) * 0.08 * s, cycle * 0.45 * s, Math.cos(i * 2.1 + seed) * 0.08 * s);
                chunk(p, molten, at, 0.018 * s * (1 - cycle * 0.5), seed + 50 + i, cycle * 6 + i, alpha * (float) (1 - cycle), CRUST);
            }
        }
    }

    /** The drink and the vent, drawn from their own origins. */
    static void burst(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        if (packet.form() == Form.CAUTERY_DRINK) drink(packet, p, flame, molten, eye, right, up, time, age, alpha, seed);
        else if (packet.radius() <= 0) lost(p, flame, molten, right, up, time, age, alpha, seed);
        else vent(packet, p, flame, molten, eye, right, up, time, age, alpha, seed);
    }

    /** A drunk shot: its spatter drawn from where it struck into the palm along a short molten ribbon, with a hiss. */
    private static void drink(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, int seed) {
        Vec3 span = packet.to().subtract(packet.from());
        double t = age / (double) CauteryVisualRules.DRINK_END;
        if (t >= 1 || span.lengthSqr() < 1e-6) return;
        double head = HemoEasing.easeInOutCubic(Math.min(1, t * 1.6));
        double tail = HemoEasing.smoothstep(Math.max(0, t * 1.6 - 0.6));
        List<Vec3> path = new ArrayList<>(8);
        Vec3 across = LuxUmbraGeometry.facingSide(span.normalize(), eye);
        for (int i = 0; i <= 7; i++) {
            double u = tail + (head - tail) * i / 7.0;
            // The ribbon bows a little as it is drawn in, so it reads as pulled, not shot.
            path.add(span.scale(u).add(across.scale(Math.sin(u * Math.PI) * 0.08)));
        }
        if (head - tail > 0.02) {
            ribbonPath(p, molten, path, eye, 0.12, 0.04, POOL, seed, TINT, alpha);
            ribbonPath(p, molten, path, eye, 0.045, 0.015, POOL, seed + 1, CORE, alpha);
        }
        // The spatter at the struck point: beads of it ride in with the ribbon's head.
        for (int i = 0; i < 4; i++) {
            double lag = Math.max(0, head - 0.12 * i);
            Vec3 at = span.scale(lag).add(across.scale((ThermalMotion.random(seed, i) - 0.5) * 0.2 * (1 - lag)));
            chunk(p, molten, at, 0.05 * (1 - 0.15 * i), seed + 5 + i, age * 0.5 + i, alpha, GLOSS);
        }
        float flash = alpha * (float) Math.max(0, 1 - age / 3.0);
        card(p, flame, Vec3.ZERO, right, up, 0.6 * flash, 0.6 * flash, EMBER, seed + 10, CORE, flash);
        // The hiss as it meets the palm.
        if (t > 0.5) {
            double rise = (t - 0.5) * 2;
            card(p, flame, span.add(0, 0.1 + rise * 0.35, 0), right, up, 0.12 + 0.12 * rise, 0.18 + 0.15 * rise, SMOKE, seed + 11,
                    TINT, alpha * (float) (0.6 * (1 - rise)));
        }
    }

    /** The vent: one slug flying straight from the palm, then a flat splash along the look with flame tongues standing out of it. */
    private static void vent(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, int seed) {
        int heat = CauteryRules.heatOf(packet.count());
        double share = CauteryVisualRules.heatShare(heat);
        Vec3 span = packet.to().subtract(packet.from());
        double distance = span.length();
        int flight = CauteryVisualRules.flight(distance);
        Vec3 dir = distance < 1e-4 ? new Vec3(0, 0, 1) : span.scale(1 / distance);

        // The slug: a molten clot with a short tail, leaving the palm and flying straight.
        if (age < flight + 0.5) {
            double flown = CauteryVisualRules.thrown(age, flight);
            Vec3 at = span.scale(flown);
            double size = (0.09 + 0.012 * heat);
            chunk(p, molten, at, size, seed, age * 0.7, alpha, GLOSS);
            card(p, flame, at, right, up, size * 2.4, size * 2.4, EMBER, seed + 1, CORE, alpha * 0.8f);
            double tailBack = Math.min(distance * flown, 0.8 + 0.05 * heat);
            List<Vec3> tail = List.of(at, at.subtract(dir.scale(tailBack * 0.5)), at.subtract(dir.scale(tailBack)));
            ribbonPath(p, molten, tail, eye, size * 0.8, 0.01, POOL, seed + 2, TINT, alpha);
            ThermalGeometry.flameRibbon(p, flame, tail, eye, size * 0.9, seed + 3, alpha * 0.8f);
        }
        double landed = age - flight;
        if (landed < 0) return;

        // Where it lands: the ground under the stop, so a splash off a body still lies on the floor.
        Vec3 stop = span;
        Vec3 floor = floorUnder(packet.to()).subtract(packet.from());
        Vec3 flat = new Vec3(dir.x, 0, dir.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 across = new Vec3(-flat.z, 0, flat.x);
        double spread = HemoEasing.smoothstep(CauteryVisualRules.splashed(landed));
        double fray = CauteryVisualRules.fray(landed, flight);
        double stand = CauteryVisualRules.standing(landed, flight);
        double halfAngle = Math.toRadians(CauteryRules.SPLASH_HALF_ANGLE);
        double depth = Math.max(0.5, packet.radius());
        int spatterColor = lerpColor(TINT, CLOT, fray);
        float lie = alpha * (float) (1 - 0.55 * fray);

        // Flash where the slug struck.
        float flash = alpha * (float) Math.max(0, 1 - landed / 3.0);
        if (flash > 0) {
            card(p, flame, stop, right, up, 0.6 * flash + 0.1, 0.6 * flash + 0.1, EMBER, seed + 4, CORE, flash);
            card(p, flame, stop, right, up, 0.35 * flash, 0.35 * flash, EMBER, seed + 5, TINT, flash);
        }
        // Droplets flung from the stop on low arcs, falling to the floor.
        if (landed < 8) {
            for (int i = 0; i < 6; i++) {
                double a = (ThermalMotion.random(seed, 60 + i) * 2 - 1) * halfAngle;
                Vec3 out = flat.scale(Math.cos(a)).add(across.scale(Math.sin(a)));
                double t = landed / 8.0, reach = depth * (0.4 + 0.5 * ThermalMotion.random(seed, 70 + i)) * HemoEasing.easeOutCubic(t);
                Vec3 at = stop.add(out.scale(reach)).add(0, Math.max(floor.y - stop.y, 0.5 * Math.sin(t * Math.PI) - 1.2 * t * t), 0);
                chunk(p, molten, at, 0.035, seed + 80 + i, landed * 0.6 + i, alpha * (float) (1 - t), GLOSS);
            }
        }
        // The spatter, laid flat along the look.
        int pieces = 10 + heat;
        for (int i = 0; i < pieces; i++) {
            double a = (ThermalMotion.random(seed, i) * 2 - 1) * halfAngle;
            double reach = depth * Math.sqrt(ThermalMotion.random(seed, 20 + i)) * spread;
            Vec3 out = flat.scale(Math.cos(a)).add(across.scale(Math.sin(a)));
            Vec3 at = new Vec3(stop.x, floor.y + 0.02 + i * 0.0015, stop.z).add(out.scale(reach));
            double size = (0.16 + 0.24 * ThermalMotion.random(seed, 40 + i)) * (0.5 + 0.5 * spread);
            ground(p, molten, at, size, POOL, seed + 100 + i, spatterColor, lie);
        }
        // The tongues: standing straight up out of the splash at seeded points, uneven, with gaps between them.
        if (stand > 0) {
            int tongues = CauteryVisualRules.tongues(heat);
            for (int i = 0; i < tongues; i++) {
                double a = ((i + 0.5) / tongues * 2 - 1) * halfAngle + (ThermalMotion.random(seed, 140 + i) - 0.5) * 0.3;
                double reach = depth * (0.25 + 0.7 * ThermalMotion.random(seed, 160 + i)) * spread;
                Vec3 out = flat.scale(Math.cos(a)).add(across.scale(Math.sin(a)));
                Vec3 root = new Vec3(stop.x, floor.y + 0.03, stop.z).add(out.scale(reach));
                double height = (0.6 + 0.9 * ThermalMotion.random(seed, 180 + i)) * (0.6 + 0.4 * share) * stand;
                Vec3 lean = new Vec3(ThermalMotion.random(seed, 200 + i) - 0.5, 0, ThermalMotion.random(seed, 220 + i) - 0.5).scale(0.08);
                ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, lean, height, time, seed + 240 + i), eye,
                        0.17 + 0.08 * ThermalMotion.random(seed, 260 + i), seed + 240 + i, alpha * (float) (0.7 + 0.3 * stand));
                card(p, flame, root.add(0, 0.05, 0), right, up, 0.12 * stand, 0.08 * stand, EMBER, seed + 280 + i, CORE,
                        alpha * (float) (stand * (1 - fray)));
            }
        }
        // Smoke off the splash as it darkens.
        if (fray > 0) {
            for (int i = 0; i < 3; i++) {
                Vec3 at = new Vec3(stop.x, floor.y, stop.z).add(flat.scale(depth * (0.2 + 0.3 * i))).add(0, 0.3 + fray * (0.5 + 0.3 * i), 0);
                card(p, flame, at, right, up, 0.3 + 0.3 * fray, 0.4 + 0.35 * fray, SMOKE, seed + 300 + i, TINT, alpha * (float) (0.45 * fray));
            }
        }
    }

    /** Heat lost from a dropped guard: the clot crumbles and its heat goes up as smoke. */
    private static void lost(PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 right, Vec3 up, double time, float age,
            float alpha, int seed) {
        double t = Math.min(1, age / (double) CauteryVisualRules.LOST_TICKS);
        if (t >= 1) return;
        if (t < 0.5) {
            double fall = t * 2;
            chunk(p, molten, new Vec3(0, -0.35 * fall * fall, 0), 0.06 * (1 - 0.5 * fall), seed, age * 0.2, alpha * (float) (1 - fall), CRUST);
        }
        for (int i = 0; i < 4; i++) {
            double rise = Math.min(1, t * 1.3 + i * 0.08);
            Vec3 at = new Vec3(Math.sin(i * 2.3 + seed) * 0.08, 0.05 + rise * (0.6 + 0.15 * i), Math.cos(i * 2.3 + seed) * 0.08);
            card(p, flame, at, right, up, 0.1 + 0.2 * rise, 0.14 + 0.25 * rise, SMOKE, seed + 10 + i, TINT,
                    alpha * (float) (0.65 * (1 - rise)));
        }
    }

    /** The first solid floor under {@code at} within four blocks, in world space; {@code at} itself when there is none. */
    private static Vec3 floorUnder(Vec3 at) {
        var level = Minecraft.getInstance().level;
        if (level == null) return at;
        var hit = level.clip(new ClipContext(at.add(0, 0.2, 0), at.add(0, -4, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : at;
    }

    private static void chunk(PoseStack p, VertexConsumer molten, Vec3 at, double size, int seed, double rotation, float alpha,
            int shape) {
        if (size <= 0.004 || alpha <= 0.003f) return;
        p.pushPose();
        p.translate(at.x, at.y, at.z);
        p.mulPose(Axis.YP.rotation((float) rotation));
        ThermalGeometry.chunk(p, molten, size, seed, alpha, shape);
        p.popPose();
    }

    private static int lerpColor(int from, int to, double t) {
        double k = Math.max(0, Math.min(1, t));
        int r = (int) Math.round(((from >> 16) & 255) + (((to >> 16) & 255) - ((from >> 16) & 255)) * k);
        int g = (int) Math.round(((from >> 8) & 255) + (((to >> 8) & 255) - ((from >> 8) & 255)) * k);
        int b = (int) Math.round((from & 255) + ((to & 255) - (from & 255)) * k);
        return r << 16 | g << 8 | b;
    }

    private static Vec3 vec(double[] xyz) {
        return new Vec3(xyz[0], xyz[1], xyz[2]);
    }
}
