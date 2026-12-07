package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;
import static com.vincenthuto.hemomancy.client.render.world.RotBedGeometry.MOLD;
import static com.vincenthuto.hemomancy.client.render.world.RotBedGeometry.FLESH;
import static com.vincenthuto.hemomancy.client.render.world.RotBedGeometry.SLUDGE;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A woken Mortem pool's major (ground blood, stage 3), on the Mortem material: the fruiting body that rides a host, and
 * its seeding.
 * <ul>
 * <li><b>The fruiting body</b>, keyed to its host: a root cord runs from the pool's mouth to the feet and winds up the
 * body (0 to 8 ticks), then great caps break out of its shoulders and back on thick stalks, with smaller ones lower on
 * it, a crust of rot at their feet and cords wound round the torso. On every pulse (each
 * {@link MortemWakingRules#PULSE_GAP}) the caps clench and blow a cloud of spores, and the rot at their feet bleeds dark;
 * in its last ticks they droop.</li>
 * <li><b>The seeding</b>, a burst from the host to a neighbour: a stream of spores arcs over and lands, and a ring of small
 * caps bursts out of the seeded body. <b>The fall</b>, at the host as it dies: the caps blow apart in one great cloud,
 * flakes of cap tumble down and a ring of rot runs out over the ground.</li>
 * </ul>
 * Points are offsets from the cue's origin: the host's feet for the fruiting body, its middle for the seeding and the fall.
 */
final class FruitingBodyGeometry {
    private static final int TINT = 0xFFFFFF, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The fruiting body's timeline: the root to the feet, then the caps breaking out. */
    private static final double ROOT = 8.0, GROW = 16.0, WITHER = 14.0, CLENCH = 10.0;
    private static final int GREAT = 4, SMALL = 5;

    private FruitingBodyGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FRUITING_BODY || form == Form.FRUIT_SEED;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin,
            double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.FRUIT_SEED) {
            if (packet.count() == MortemWakingRules.FALLING) fall(packet, p, rot, eye, right, up, age, alpha);
            else seed(packet, p, rot, eye, right, up, age, alpha);
        } else if (body != null) {
            ride(packet, p, rot, eye, right, up, origin, time, age, alpha, body.getBbHeight());
        }
    }

    // ── The fruiting body ──

    private static void ride(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, double tall) {
        double half = Math.max(0.25, packet.radius());
        int seed = Math.floorMod(packet.count() * 41, 113);
        double life = Math.max(1, packet.ticks());
        double grow = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - ROOT * 0.6) / GROW));
        double droop = HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - WITHER)) / WITHER));
        // The clench before each pulse and the blow after it, by the pulse clock.
        double sincePulse = age - Math.floor(age / MortemWakingRules.PULSE_GAP) * MortemWakingRules.PULSE_GAP;
        boolean pulsed = age >= MortemWakingRules.PULSE_GAP;
        double clench = sincePulse > MortemWakingRules.PULSE_GAP - 4 ? (sincePulse - (MortemWakingRules.PULSE_GAP - 4)) / 4.0 : 0.0;
        double blow = pulsed && sincePulse < CLENCH ? 1.0 - sincePulse / CLENCH : 0.0;
        double squeeze = 1.0 - 0.18 * clench + 0.12 * blow;

        // 1. The root cord from the pool's mouth to the feet, winding up the body.
        Vec3 mouth = packet.to().subtract(origin);
        double run = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / ROOT));
        List<Vec3> cord = new ArrayList<>(16);
        if (mouth.lengthSqr() > 0.04) {
            for (int k = 0; k <= 6; k++) {
                double s = k / 6.0;
                Vec3 at = mouth.lerp(Vec3.ZERO, s);
                cord.add(new Vec3(at.x, Math.max(0.03, at.y * (1 - s)) + 0.02, at.z));
            }
        }
        int climbStations = 9;
        for (int k = 1; k <= climbStations; k++) {
            double s = k / (double) climbStations;
            double angle = seed + s * 4.2;
            cord.add(new Vec3(Math.cos(angle) * half * 1.08, s * tall * 0.8, Math.sin(angle) * half * 1.08));
        }
        int shown = Math.max(2, (int) Math.ceil(cord.size() * run));
        ribbonPath(p, rot, cord.subList(0, Math.min(shown, cord.size())), eye, 0.12, 0.07, RIBBON, seed, TINT, alpha);
        if (grow <= 0.01) return;

        // 2. Cords wound round the torso, and the crust of rot at the caps' feet.
        for (int i = 0; i < 3; i++) {
            List<Vec3> wrap = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0;
                double angle = seed + i * 2.1 + s * 3.6;
                wrap.add(new Vec3(Math.cos(angle) * half * 1.07, tall * (0.25 + 0.6 * s * grow), Math.sin(angle) * half * 1.07));
            }
            ribbonPath(p, rot, wrap, eye, 0.07, 0.045, RIBBON, seed + 10 + i, TINT, alpha);
        }
        // 3. The great caps out of the shoulders and back, and the small ones lower on it.
        for (int i = 0; i < GREAT + SMALL; i++) {
            boolean great = i < GREAT;
            int s = seed + 30 + i * 7;
            double angle = great ? seed * 0.4 + (i - 1.5) * 0.75 : i * GOLDEN + seed;
            double h = great ? tall * (0.72 + 0.18 * ThermalMotion.random(s, 0)) : tall * (0.3 + 0.35 * ThermalMotion.random(s, 0));
            double own = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - ROOT * 0.6 - (great ? i * 1.5 : 5 + i)) / GROW));
            if (own <= 0.01) continue;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 base = out.scale(half * 1.02).add(0, h, 0);
            Vec3 dir = out.scale(great ? 0.6 : 0.85).add(0, great ? 0.8 : 0.45, 0).normalize();
            Vec3 drooped = dir.lerp(out.scale(0.5).add(0, -0.9, 0), 0.55 * droop).normalize();
            double scale = (0.7 + 0.5 * Math.min(1.2, half / 0.3)) * own;
            double stalk = (great ? 0.38 + 0.2 * ThermalMotion.random(s, 1) : 0.18 + 0.08 * ThermalMotion.random(s, 1)) * scale;
            double width = (great ? 0.3 + 0.12 * ThermalMotion.random(s, 2) : 0.13 + 0.05 * ThermalMotion.random(s, 2)) * scale * squeeze;
            card(p, rot, base, right, up, width * 1.2, width * 1.0, SLUDGE, s + 3, TINT, alpha);
            RotBedGeometry.cap(p, rot, eye, right, up, base, drooped, stalk, width, s + 4, alpha);
            // The rot at its foot bleeds dark on each blow.
            if (blow > 0.0) card(p, rot, base, right, up, width * (0.6 + 0.5 * blow), width * (0.6 + 0.5 * blow), FOCUS, s + 5, CLOT,
                    alpha * (float) blow);
            // 4. The spore blow off each great cap after a pulse.
            if (great && blow > 0.0) {
                Vec3 top = base.add(drooped.scale(stalk + width * 0.4));
                double t = 1.0 - blow;
                double cloud = width * (1.4 + 3.0 * HemoEasing.easeOutCubic(t));
                card(p, rot, top.add(0, 0.25 + 0.6 * t, 0).add(out.scale(0.2 * t)), right, up, cloud, cloud, WISP, s + 6, TINT,
                        alpha * (float) (0.85 * blow));
                for (int k = 0; k < 5; k++) {
                    double a = k * GOLDEN + s;
                    Vec3 mote = top.add(new Vec3(Math.cos(a), 0.8, Math.sin(a)).scale(0.15 + 0.7 * t));
                    card(p, rot, mote, right, up, 0.05, 0.05, MOLD, s + 10 + k, TINT, alpha * (float) blow);
                }
            }
        }
        // 5. A few spores always lifting off it.
        for (int i = 0; i < 4; i++) {
            double cycle = ((time * 0.018 + ThermalMotion.random(seed, i + 150)) % 1.0);
            double angle = i * GOLDEN + seed + 0.5;
            Vec3 at = new Vec3(Math.cos(angle) * half * (1.2 + cycle), tall * (0.85 + 0.6 * cycle), Math.sin(angle) * half * (1.2 + cycle));
            card(p, rot, at, right, up, 0.15 + 0.2 * cycle, 0.15 + 0.2 * cycle, WISP, seed + 160 + i, TINT,
                    alpha * (float) (0.45 * Math.sin(Math.PI * cycle) * grow));
        }
    }

    // ── The seeding and the fall ──

    /** Spores carried from the host to a neighbour, and the small caps that burst out of it. */
    private static void seed(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(14, packet.ticks());
        if (age >= life) return;
        Vec3 line = packet.to().subtract(packet.from());
        double distance = line.length();
        if (distance < 0.2) return;
        int seed = Math.floorMod((int) (packet.to().x * 23 + packet.to().z * 41), 113);
        double travel = 10.0;
        double arc = HemoEasing.easeInOutCubic(HemoEasing.clamp01(age / travel));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((age - life * 0.55) / (life * 0.45))));
        // The stream of spores arcing over.
        List<Vec3> path = new ArrayList<>(13);
        for (int k = 0; k <= 12; k++) {
            double t = arc * k / 12.0;
            path.add(line.scale(t).add(0, Math.sin(Math.PI * t) * (0.4 + 0.25 * distance), 0));
        }
        ribbonPath(p, rot, path, eye, 0.06, 0.1, RIBBON, seed, TINT, fade * 0.8F);
        for (int k = 0; k < 7; k++) {
            double t = arc - k * 0.06;
            if (t <= 0 || t >= 1) continue;
            Vec3 at = line.scale(t).add(0, Math.sin(Math.PI * t) * (0.4 + 0.25 * distance), 0);
            card(p, rot, at, right, up, 0.32 - 0.03 * k, 0.32 - 0.03 * k, WISP, seed + 10 + k, TINT, fade * (1 - k / 8.0F));
            card(p, rot, at, right, up, 0.08, 0.08, MOLD, seed + 20 + k, TINT, fade);
        }
        // The landing: small caps bursting out of the seeded body, a dark splash and a puff.
        if (age >= travel) {
            double bloom = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - travel) / 6.0));
            card(p, rot, line, right, up, 0.3 * bloom + 0.1, 0.3 * bloom + 0.1, FOCUS, seed + 30, CLOT, fade * 0.8F);
            for (int k = 0; k < 5; k++) {
                double a = k * GOLDEN + seed;
                Vec3 dir = new Vec3(Math.cos(a), 0.7, Math.sin(a)).normalize();
                RotBedGeometry.cap(p, rot, eye, right, up, line.add(dir.scale(0.15)), dir, 0.26 * bloom, 0.13 * bloom, seed + 40 + k, fade);
            }
            double puff = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - travel) / (life - travel)));
            card(p, rot, line.add(0, 0.2 + 0.4 * puff, 0), right, up, 0.3 + 0.5 * puff, 0.3 + 0.5 * puff, WISP, seed + 50, TINT,
                    alpha * (float) (0.8 * (1.0 - puff)));
        }
    }

    /** The fruiting body falling with its host: the caps blown apart in one cloud, flakes of them tumbling down. */
    private static void fall(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(12, packet.ticks());
        if (age >= life) return;
        double half = Math.max(0.3, packet.radius());
        double height = Math.max(0.3, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double roll = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / life));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((age - life * 0.4) / (life * 0.6))));
        double r = 0.9 + half;

        if (age < 6) {
            double flash = 1.0 - age / 6.0;
            card(p, rot, new Vec3(0, height * 0.5, 0), right, up, r * (0.8 + 0.8 * (1 - flash)), r * (0.8 + 0.8 * (1 - flash)),
                    MOLD, seed, TINT, alpha * (float) flash * 0.8F);
        }
        // The great cloud.
        for (int i = 0; i < 9; i++) {
            double a = i * GOLDEN + seed;
            Vec3 at = new Vec3(Math.cos(a) * r * 0.7 * roll, height * 0.5 + 0.2 * i * roll, Math.sin(a) * r * 0.7 * roll);
            double cloud = 0.4 + 0.8 * roll;
            card(p, rot, at, right, up, cloud, cloud, WISP, seed + 10 + i, TINT, alpha * (float) (0.85 * Math.sin(Math.PI * Math.min(1.0, age / life))));
        }
        // Flakes of cap tumbling down.
        for (int i = 0; i < 10; i++) {
            double a = i * GOLDEN + seed + 1.0;
            double out = r * 0.9 * (1 - Math.exp(-age * 0.25)) * (0.5 + 0.5 * ThermalMotion.random(seed, i));
            Vec3 at = new Vec3(Math.cos(a) * out, height * 0.6 + 0.25 * age * 0.2 - 0.008 * age * age, Math.sin(a) * out);
            double tumble = Math.abs(Math.sin(age * 0.45 + i));
            card(p, rot, at, right, up, 0.16, 0.1 * (0.3 + 0.7 * tumble), i % 2 == 0 ? FLESH : MOLD, seed + 30 + i, TINT, fade);
        }
        for (int i = 0; i < 18; i++) {
            double a = i * GOLDEN + seed + 2.0;
            Vec3 at = new Vec3(Math.cos(a), 0.4 + ThermalMotion.random(seed, i + 50), Math.sin(a)).scale(r * 1.1 * roll).add(0, height * 0.5, 0);
            card(p, rot, at, right, up, 0.05, 0.05, MOLD, seed + 60 + i, TINT, fade);
        }
        // The ring of rot over the ground.
        Vec3 floor = new Vec3(0, -height + 0.04, 0);
        double ringT = HemoEasing.easeOutCubic(Math.min(1.0, age / 12.0));
        double ring = r * (0.5 + 1.3 * ringT) / 0.76;
        surface(p, rot, floor.add(-ring, 0, -ring), floor.add(ring, 0, -ring), floor.add(ring, 0, ring), floor.add(-ring, 0, ring),
                RIPPLE, seed + 90, TINT, alpha * (float) (1.0 - ringT));
        card(p, rot, floor.add(0, 0.004, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), r * 0.8, r * 0.8, SLUDGE, seed + 91, TINT, fade);
    }
}
