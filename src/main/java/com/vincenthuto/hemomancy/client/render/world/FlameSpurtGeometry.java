package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One jet of a Flammeus pool's spurt (ground blood, stage 2), from the pool's mouth to its reach: the jet shoots out
 * (emerge 0 to 4 ticks, the head running ahead on an ease-out), holds and thins (4 to 10), then frays into embers and
 * smoke (10 to 18). Back to front:
 * <ol>
 * <li>a broad flame shell along a wavering spine, and a blood-dark sheath under it where it leaves the pool;</li>
 * <li>a thin hot core inside it;</li>
 * <li>the lick at the mouth: three tongues fanned round the jet's root, curling back toward the pool;</li>
 * <li>a fireball at the running head, pale at its heart;</li>
 * <li>embers shed along the jet that drift out and rise, and smoke at the reach as it frays.</li>
 * </ol>
 * Points are offsets from the mouth.
 */
final class FlameSpurtGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, EMBER_RED = 0xFF5A3A;
    /** Flame shader shapes: a drifting puff of smoke, a soft ember glow. */
    private static final int SMOKE = 1, EMBER = 2;
    /** The timeline, in ticks. */
    private static final double EMERGE = 4.0, HOLD = 10.0;
    private static final int STATIONS = 10, EMBERS = 9;

    private FlameSpurtGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FLAME_SPURT;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer blood, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        double life = Math.max(HOLD + 1, packet.ticks());
        if (alpha <= 0 || age >= life) return;
        Vec3 path = packet.to().subtract(packet.from());
        double reach = path.length();
        if (reach < 0.05) return;
        Vec3 aim = path.scale(1.0 / reach);
        int seed = Math.floorMod(packet.count() * 37, 113);
        double head = HemoEasing.easeOutCubic(Math.min(1.0, age / EMERGE));
        double fray = Math.max(0.0, (age - HOLD) / (life - HOLD));
        float shown = alpha * (float) (1.0 - HemoEasing.smoothstep(fray));
        Vec3 side = LuxUmbraGeometry.facingSide(aim, eye.subtract(path.scale(0.5)));
        Vec3 bend = aim.cross(side);

        // The spine: from the mouth to the running head, wavering and sagging a touch at its far end.
        List<Vec3> spine = new ArrayList<>(STATIONS + 1);
        for (int i = 0; i <= STATIONS; i++) {
            double t = i / (double) STATIONS * head;
            double waver = Math.sin(time * 0.8 + t * 7 + seed) * 0.08 * t;
            spine.add(aim.scale(reach * t).add(side.scale(waver)).add(bend.scale(Math.sin(t * Math.PI) * 0.12))
                    .add(0, -0.15 * t * t * fray, 0));
        }
        double thin = 1.0 - 0.45 * Math.min(1.0, Math.max(0.0, (age - EMERGE) / (HOLD - EMERGE)));

        // 1. Shell: a broad flame along the spine, the blood it was made of dark under it near the mouth.
        if (shown > 0.003F) {
            ThermalGeometry.flameRibbon(p, flame, spine, eye, 0.85 * thin * (1 + 0.6 * fray), seed, shown * 0.9F);
            ribbonPath(p, blood, spine.subList(0, Math.max(2, STATIONS / 3)), eye, 0.2 * thin, 0.05, RIBBON, seed + 1, CLOT,
                    shown * 0.8F);
        }
        // 2. Sinew: the hot core, thinner and shorter than the shell.
        if (fray < 0.7) {
            List<Vec3> core = spine.subList(0, Math.max(2, (int) (STATIONS * (0.85 - 0.5 * fray))));
            ThermalGeometry.flameRibbon(p, flame, core, eye, 0.32 * thin, seed + 2, shown);
        }
        // 3. The lick: three tongues fanned round the mouth, curling back over the pool.
        double lick = Math.sin(Math.PI * Math.min(1.0, age / (HOLD + 2)));
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI * 2 / 3 + seed;
            Vec3 fan = side.scale(Math.cos(angle)).add(bend.scale(Math.sin(angle)));
            List<Vec3> tongue = new ArrayList<>(6);
            for (int k = 0; k <= 5; k++) {
                double t = k / 5.0;
                tongue.add(fan.scale(0.1 + 0.55 * t).add(aim.scale(0.7 * t - 0.35 * t * t)).add(0, 0.4 * t * t, 0)
                        .add(side.scale(Math.sin(time * 0.6 + i * 1.7 + t * 3) * 0.04 * t)));
            }
            ThermalGeometry.flameRibbon(p, flame, tongue, eye, 0.2 * lick, seed + 10 + i, alpha * (float) lick);
        }
        // 4. Business end: the fireball at the head while it runs, swelling as it lands.
        Vec3 tip = spine.getLast();
        double ball = (0.35 + 0.25 * head) * (1.0 - fray);
        if (ball > 0.01) {
            card(p, flame, tip, right, up, ball * 1.6, ball * 1.6, EMBER, seed + 20, EMBER_RED, shown * 0.8F);
            card(p, flame, tip, right, up, ball * 0.7, ball * 0.7, EMBER, seed + 21, CORE, shown);
        }
        // 5. Motion: embers shed along the jet, drifting out and rising; smoke where it reached.
        for (int i = 0; i < EMBERS; i++) {
            double at = (i + 0.5) / EMBERS;
            if (at > head) continue;
            double drift = Math.max(0.0, age - at * EMERGE) * 0.04;
            double off = ThermalMotion.random(seed, i) * 2 - 1;
            Vec3 ember = aim.scale(reach * at).add(side.scale(off * drift * 2)).add(0, drift * (1.2 + ThermalMotion.random(seed, i + 9)), 0);
            float a = alpha * (float) Math.max(0.0, 1.0 - drift * 1.6);
            card(p, flame, ember, right, up, 0.07, 0.07, EMBER, seed + 30 + i, CORE, a);
        }
        if (fray > 0) {
            for (int k = 0; k < 3; k++) {
                Vec3 at = aim.scale(reach * (0.65 + 0.15 * k)).add(0, 0.15 + fray * (0.4 + 0.2 * k), 0);
                card(p, flame, at, right, up, 0.22 + 0.3 * fray, 0.28 + 0.35 * fray, SMOKE, seed + 50 + k, TINT,
                        alpha * (float) (0.45 * Math.sin(Math.PI * fray)));
            }
        }
    }
}
