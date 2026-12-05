package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralParoxysm;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The humoral paroxysm on the body: a crisis taking over shows as the veins standing out and surging in the colours of
 * the schools it opened, on a racing heartbeat. Each school climbs the body in its own veins from hip to shoulder, a
 * bright pulse running up each vein every beat, and the heart flares at the chest. It swells in over the first ticks
 * and fades as the cue's life runs out. Points are offsets from the cue's origin, the caster's feet.
 */
final class ParoxysmSurgeGeometry {
    private static final int CORE = 0xFFD2C4;
    /** A racing heart: one beat every this many ticks. */
    private static final double BEAT_TICKS = 8.0;
    private static final int VEINS_PER_SCHOOL = 2, POINTS = 11;
    private static final float SWELL_TICKS = 6.0F;

    private ParoxysmSurgeGeometry() {}

    static boolean handles(Form form) {
        return form == Form.PAROXYSM_SURGE;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, LuxUmbraBatch flows, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha, CasterFrame frame, double height) {
        List<EnumBloodTemper> schools = HumoralParoxysm.cueSchools(packet.count());
        if (alpha <= 0 || schools.isEmpty()) return;
        int seed = Math.floorMod(packet.entityId() * 17, 113);
        double s = frame.scale() * HemoEasing.smoothstep(Math.min(1.0F, age / SWELL_TICKS));
        if (s <= 1e-3) return;
        double phase = (time / BEAT_TICKS) % 1.0;
        float beat = (float) Math.exp(-phase * 6.0);
        double top = Math.min(frame.chest() + 0.25 * s, height * 0.85);
        double radius = 0.27 * s;

        // 1. The heart: a flare at the chest on every beat, in the first school's colour.
        if (!frame.firstPerson()) {
            Vec3 chest = CasterFrame.UP.scale(frame.chest()).add(frame.forward().scale(0.1 * s));
            EnumBloodTemper first = schools.get(0);
            card(p, flows.vertices(material(first)), chest, right, up, 0.16 * s * (1 + 0.5 * beat),
                    0.16 * s * (1 + 0.5 * beat), FOCUS, seed, tint(first), alpha * (0.35F + 0.5F * beat));
        }

        // 2. The veins: each school's own climbing the body, a pulse running up each one per beat.
        int veins = schools.size() * VEINS_PER_SCHOOL;
        for (int v = 0; v < veins; v++) {
            EnumBloodTemper school = schools.get(v % schools.size());
            var vertices = flows.vertices(material(school));
            double base = v * Math.PI * 2 / veins + seed;
            List<Vec3> path = new ArrayList<>(POINTS);
            for (int i = 0; i < POINTS; i++) {
                double t = i / (POINTS - 1.0);
                double y = 0.15 * s + (top - 0.15 * s) * t;
                if (frame.firstPerson() && y > 0.9 * s) break;
                double a = base + 0.55 * Math.sin(t * 5.0 + v * 1.3 + seed) + 0.15 * Math.sin(time * 0.05 + v);
                double r = radius * (1.0 + 0.06 * beat);
                path.add(new Vec3(Math.cos(a) * r, y, Math.sin(a) * r));
            }
            if (path.size() < 2) continue;
            ribbonPath(p, vertices, path, eye, 0.018 * s * (1 + 0.6 * beat), RIBBON, seed + v, tint(school),
                    alpha * (0.45F + 0.4F * beat));
            Vec3 pulse = path.get((int) Math.min(path.size() - 1, Math.floor(phase * path.size())));
            card(p, vertices, pulse, right, up, 0.05 * s, 0.05 * s, FOCUS, seed + 40 + v, CORE, alpha * beat);
        }
    }

    private static LuxUmbraBatch.Material material(EnumBloodTemper school) {
        return switch (school) {
            case ANIMUS -> LuxUmbraBatch.Material.ANIMUS;
            case FLAMMEUS -> LuxUmbraBatch.Material.FLAME;
            case LUX -> LuxUmbraBatch.Material.LUX;
            case FERRIC -> LuxUmbraBatch.Material.MOLTEN;
            case MORTEM -> LuxUmbraBatch.Material.MORTEM;
            case CONGEATIO -> LuxUmbraBatch.Material.RIME;
            case TENEBRIS -> LuxUmbraBatch.Material.UMBRA;
            case DUCTILIS -> LuxUmbraBatch.Material.DUCTILIS;
        };
    }

    private static int tint(EnumBloodTemper school) {
        return switch (school) {
            case ANIMUS -> 0xE0242B;
            case FLAMMEUS -> 0xFF7A1F;
            case LUX -> 0xF4EFE0;
            case FERRIC -> 0xB8B0A8;
            case MORTEM -> 0x5F9A45;
            case CONGEATIO -> 0x3D8BFF;
            case TENEBRIS -> 0x7A3FB0;
            case DUCTILIS -> 0xF2D530;
        };
    }
}
