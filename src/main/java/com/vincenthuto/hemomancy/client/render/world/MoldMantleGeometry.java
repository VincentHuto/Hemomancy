package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;
import static com.vincenthuto.hemomancy.client.render.world.RotBedGeometry.MOLD;
import static com.vincenthuto.hemomancy.client.render.world.RotBedGeometry.SLUDGE;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A woken Mortem pool's middle (ground blood, stage 3), on the Mortem material: the mold that takes a body, and the
 * wound it reopens.
 * <ul>
 * <li><b>The mold</b>, keyed to its body: a dark thread runs from the pool's mouth over the ground to the body's feet
 * (0 to 8 ticks), then mold climbs it from the feet: rot veins up its sides, pale fuzzed patches over a darker crust, a
 * spore now and then; at its chest a sore, a dark clot ringed in mold that throbs, waiting for the next blow.</li>
 * <li><b>The reopening</b>, a burst at the body's middle: the sore tears open with a dark blow, rot sprays out and falls,
 * flakes of mold are flung off tumbling, torn hyphae whip out and hang, a cloud of spores rolls off it and a ring of rot
 * runs out over the ground.</li>
 * </ul>
 * Points are offsets from the cue's origin: the body's feet for the mold, its middle for the reopening.
 */
final class MoldMantleGeometry {
    private static final int TINT = 0xFFFFFF, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The mold's timeline: the thread to the feet, then the climb. */
    private static final double THREAD = 8.0, CLIMB = 18.0;
    private static final int PATCHES = 28;
    private static final int FLESH_CORE = RotBedGeometry.FLESH;

    private MoldMantleGeometry() {}

    static boolean handles(Form form) {
        return form == Form.MOLD_MANTLE || form == Form.MOLD_REOPEN;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin,
            double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.MOLD_REOPEN) reopen(packet, p, rot, eye, right, up, age, alpha);
        else if (body != null) mantle(packet, p, rot, eye, right, up, origin, time, age, alpha, body.getBbHeight());
    }

    // ── The mold ──

    private static void mantle(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, double tall) {
        double half = Math.max(0.25, packet.radius());
        int seed = Math.floorMod(packet.count() * 37, 113);
        double climb = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - THREAD * 0.5) / CLIMB));
        double reach = tall * 0.9 * climb;

        // 1. The thread from the pool's mouth to the feet, running and then fading to a stain.
        Vec3 mouth = packet.to().subtract(origin);
        double run = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / THREAD));
        float thread = alpha * (float) (1.0 - 0.75 * HemoEasing.smoothstep(HemoEasing.clamp01((age - THREAD) / 20.0)));
        if (mouth.lengthSqr() > 0.04) {
            List<Vec3> line = new ArrayList<>(9);
            for (int k = 0; k <= 8; k++) {
                double s = k / 8.0 * run;
                Vec3 at = mouth.lerp(Vec3.ZERO, s);
                Vec3 side = new Vec3(-mouth.z, 0, mouth.x).normalize().scale(Math.sin(s * 9 + seed) * 0.06);
                line.add(new Vec3(at.x, Math.max(0.02, at.y * (1 - s)) + 0.02, at.z).add(side));
            }
            ribbonPath(p, rot, line, eye, 0.11, 0.06, RIBBON, seed, TINT, thread);
            for (int k = 1; k < line.size(); k += 2) {
                card(p, rot, line.get(k).add(0, 0.04, 0), right, up, 0.09, 0.08, MOLD, seed + 1 + k, TINT, thread * 0.85F);
            }
        }
        if (climb <= 0.01) return;

        // 2. Rot veins climbing its sides.
        for (int i = 0; i < 5; i++) {
            double start = i * Math.PI * 2 / 5 + seed;
            List<Vec3> vein = new ArrayList<>(8);
            for (int k = 0; k <= 7; k++) {
                double s = k / 7.0;
                double angle = start + Math.sin(s * 3 + i * 1.3) * 0.45;
                double r = half * (1.06 - 0.12 * s);
                vein.add(new Vec3(Math.cos(angle) * r, 0.02 + s * reach * (0.85 + 0.15 * ThermalMotion.random(seed, i)), Math.sin(angle) * r));
            }
            ribbonPath(p, rot, vein, eye, 0.07, 0.02, RIBBON, seed + 10 + i, TINT, alpha);
        }
        // 3. The crust and the pale mold over it, patch by patch from the feet up.
        for (int i = 0; i < PATCHES; i++) {
            double h = tall * 0.9 * Math.pow((i + 0.5) / PATCHES, 0.9);
            if (h > reach) continue;
            double own = HemoEasing.smoothstep(HemoEasing.clamp01((reach - h) / (tall * 0.15)));
            double angle = i * GOLDEN + seed;
            double r = half * 1.1;
            Vec3 at = new Vec3(Math.cos(angle) * r, h, Math.sin(angle) * r);
            double s = (0.17 + 0.1 * ThermalMotion.random(seed, i + 30)) * (0.6 + 0.6 * half) * own;
            double breath = 1.0 + 0.06 * Math.sin(time * 0.15 + i * 1.7 + seed);
            card(p, rot, at.scale(0.97), right, up, s * 1.35, s * 1.2, SLUDGE, seed + 40 + i, TINT, alpha * 0.9F);
            card(p, rot, at, right, up, s * breath, s * 0.9 * breath, MOLD, seed + 60 + i, TINT, alpha);
            card(p, rot, at.add(0, s * 0.35, 0), right, up, s * 0.45, s * 0.4, MOLD, seed + 80 + i, TINT, alpha * 0.9F);
        }
        // 4. The sore at its chest, throbbing, ringed in mold: where the next blow opens it.
        double sore = HemoEasing.smoothstep(HemoEasing.clamp01((age - THREAD - CLIMB * 0.5) / 8.0));
        if (sore > 0.01) {
            // The sore faces whoever looks, so the wound that will reopen is always seen.
            double angle = Math.atan2(eye.z, eye.x) + 0.35 * Math.sin(seed);
            Vec3 at = new Vec3(Math.cos(angle) * half * 1.5, tall * 0.62, Math.sin(angle) * half * 1.5);
            double throb = 1.0 + 0.18 * Math.pow(Math.max(0.0, Math.sin(time * 0.35 + seed)), 4);
            double s = (0.22 + 0.1 * half) * sore * throb;
            card(p, rot, at, right, up, s * 2.2, s * 2.2, FOCUS, seed + 100, CLOT, alpha * 0.7F);
            card(p, rot, at, right, up, s, s, FOCUS, seed + 101, CLOT, alpha);
            for (int k = 0; k < 7; k++) {
                double a = k * Math.PI * 2 / 7 + time * 0.01;
                Vec3 rim = at.add(right.scale(Math.cos(a) * s * 1.15)).add(up.scale(Math.sin(a) * s * 1.15));
                card(p, rot, rim, right, up, s * 0.5, s * 0.45, MOLD, seed + 110 + k, TINT, alpha * (float) sore);
            }
        }
        // 5. Spores lifting off it now and then.
        for (int i = 0; i < 4; i++) {
            double cycle = ((time * 0.02 + ThermalMotion.random(seed, i + 150)) % 1.0);
            double angle = i * GOLDEN + seed + 1.0;
            Vec3 at = new Vec3(Math.cos(angle) * half * (1.1 + cycle * 0.6), reach * (0.3 + 0.6 * ThermalMotion.random(seed, i + 160))
                    + cycle * 0.6, Math.sin(angle) * half * (1.1 + cycle * 0.6));
            card(p, rot, at, right, up, 0.12 + 0.2 * cycle, 0.12 + 0.2 * cycle, WISP, seed + 170 + i, TINT,
                    alpha * (float) (0.5 * Math.sin(Math.PI * cycle)));
        }
    }

    // ── The reopening ──

    private static void reopen(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(12, packet.ticks());
        if (age >= life) return;
        double half = Math.max(0.3, packet.radius());
        double height = Math.max(0.3, packet.to().y - packet.from().y);
        double r = 0.8 + half;
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double settle = HemoEasing.smoothstep(HemoEasing.clamp01((age - 8) / (life - 8)));
        float body = alpha * (float) (1.0 - settle);

        // 1. The tear: a dark blow out of the sore, a pale rot-light at its heart.
        if (age < 10) {
            double flash = 1.0 - age / 10.0;
            card(p, rot, Vec3.ZERO, right, up, r * (1.0 + 1.1 * (1 - flash)), r * (1.0 + 1.1 * (1 - flash)), FOCUS, seed, CLOT,
                    alpha * (float) Math.min(1.0, flash * 1.4));
            card(p, rot, Vec3.ZERO, right, up, 0.3 * (0.4 + flash), 0.3 * (0.4 + flash), FLESH_CORE, seed + 1, TINT, alpha * (float) (flash * flash));
        }
        // 2. Torn hyphae whipping out, then hanging.
        for (int i = 0; i < 8; i++) {
            Vec3 tip = spray(i, seed, Math.min(age, 7.0), r * 0.8, 0.0);
            double limp = HemoEasing.smoothstep(HemoEasing.clamp01((age - 7) / 8.0));
            Vec3 mid = tip.scale(0.5).add(0, 0.2 * (1 - limp) - 0.25 * limp, 0);
            ribbonPath(p, rot, List.of(Vec3.ZERO, mid, tip.add(0, -0.35 * limp, 0)), eye, 0.09, 0.015, RIBBON, seed + 10 + i, TINT, body);
        }
        // 3. Rot sprayed out and falling, each drop trailing a streak.
        for (int i = 0; i < 24; i++) {
            Vec3 head = spray(i + 20, seed, age, r, 0.02);
            Vec3 tail = spray(i + 20, seed, Math.max(0.0, age - 1.5), r, 0.02);
            float a = alpha * (float) Math.max(0.0, 1.0 - age / (life * 0.85));
            ribbonPath(p, rot, List.of(tail, tail.lerp(head, 0.5), head), eye, 0.05, 0.07, RIBBON, seed + 40 + i, TINT, a);
            card(p, rot, head, right, up, 0.09, 0.1, FOCUS, seed + 70 + i, CLOT, a);
        }
        // 4. Flakes of mold flung off, tumbling and drifting down.
        for (int i = 0; i < 18; i++) {
            Vec3 at = spray(i + 50, seed, age, r * 0.9, -0.009);
            double tumble = Math.abs(Math.sin(age * 0.5 + i));
            double s = (0.12 + 0.07 * ThermalMotion.random(seed, i + 60)) * (1.0 - 0.4 * settle);
            card(p, rot, at, right, up, s, s * (0.35 + 0.65 * tumble), MOLD, seed + 100 + i, TINT, body);
        }
        // 5. The spore cloud rolling off it.
        double roll = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / life));
        for (int i = 0; i < 6; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 at = new Vec3(Math.cos(angle) * r * 0.5 * roll, 0.15 * i * roll + 0.3 * roll, Math.sin(angle) * r * 0.5 * roll);
            double cloud = 0.5 + 0.8 * roll;
            card(p, rot, at, right, up, cloud, cloud, WISP, seed + 130 + i, TINT, alpha * (float) (0.8 * Math.sin(Math.PI * Math.min(1.0, age / life))));
        }
        // 6. The ring of rot running out over the ground, and the stain it leaves.
        Vec3 floor = new Vec3(0, -height + 0.04, 0);
        double ringT = HemoEasing.easeOutCubic(Math.min(1.0, age / 12.0));
        double ring = r * (0.4 + 1.2 * ringT) / 0.76;
        surface(p, rot, floor.add(-ring, 0, -ring), floor.add(ring, 0, -ring), floor.add(ring, 0, ring), floor.add(-ring, 0, ring),
                RIPPLE, seed + 150, TINT, alpha * (float) (1.0 - ringT));
        double stain = r * (0.35 + 0.5 * ringT);
        card(p, rot, floor.add(0, 0.004, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), stain, stain, SLUDGE, seed + 151, TINT, body * 0.9F);
    }

    /** Where drop {@code i} sits {@code age} ticks after the tear: flung outward and up, then falling. */
    private static Vec3 spray(int i, int seed, double age, double radius, double gravity) {
        double spin = ThermalMotion.random(seed, i) * Math.PI * 2;
        double rise = ThermalMotion.random(seed, i + 41) * 2 - 1;
        double h = Math.sqrt(1 - rise * rise);
        Vec3 heading = new Vec3(Math.cos(spin) * h, rise * 0.6 + 0.35, Math.sin(spin) * h).normalize();
        double speed = radius * 0.4 * (0.5 + 0.5 * ThermalMotion.random(seed, i + 83));
        return heading.scale(speed * (1 - Math.exp(-age * 0.35)) / 0.35).add(0, -(0.012 + gravity) * age * age, 0);
    }
}
