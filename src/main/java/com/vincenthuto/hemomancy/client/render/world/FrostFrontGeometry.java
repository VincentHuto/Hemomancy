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
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CongeatioWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Congeatio pool's major (ground blood, stage 3), a burst from the pool's anchor on the cruor and rime
 * materials: the frost front running out over the surface to {@link CongeatioWakingRules#FRONT_REACH}, at the server's
 * pace ({@link CongeatioWakingRules#front}). Back to front:
 * <ol>
 * <li>the frozen ground it leaves: a disc of frost spread and frosted glass growing behind the crest, cracks running out
 * across it;</li>
 * <li>the crest: a ring of jagged blood-ice shards breaking up out of the surface where the front stands, leaning out,
 * each in three passes (a frosted shell, a dark root, a pale core), the ones it has left behind sinking into stubs;</li>
 * <li>a wall of cold rolling ahead of the crest.</li>
 * </ol>
 * When the front has run its course the shards crack and fall, and the frost fades. It lies on a floor, up a wall or under
 * a ceiling, as its pool did.
 */
final class FrostFrontGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    private static final int SHARDS = 36, CRACKS = 12;
    /** A shard the crest left behind sinks to a stub over this many ticks. */
    private static final double SINK = 10.0;

    private FrostFrontGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FROST_FRONT;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer cruor, VertexConsumer rime, Vec3 eye, Vec3 right,
            Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        double life = Math.max(CongeatioWakingRules.FRONT_TICKS + 1, packet.ticks());
        if (age >= life) return;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(CongeatioWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double reach = CongeatioWakingRules.front(age);
        double after = Math.max(0.0, age - CongeatioWakingRules.FRONT_TICKS);
        double shatter = HemoEasing.smoothstep(HemoEasing.clamp01(after / (life - CongeatioWakingRules.FRONT_TICKS)));
        float a = alpha * (float) (1.0 - shatter);

        // 1. The frozen ground behind the crest, and cracks across it.
        card(p, rime, f.normal.scale(0.03), f.u, f.w, reach * 1.05, reach * 1.05, FROST, seed + 1, TINT, a * 0.85F);
        for (int i = 0; i < 14; i++) {
            double angle = i * GOLDEN + seed;
            double r = reach * Math.sqrt((i + 0.5) / 14.0) * 0.85;
            double skin = 0.35 + 0.25 * ThermalMotion.random(seed, i + 300);
            card(p, rime, f.at(angle, r, 0.035 + 0.001 * i), f.u, f.w, skin, skin, FROST, seed + 300 + i, TINT, a * 0.9F);
        }
        for (int i = 0; i < CRACKS; i++) {
            double angle = i * Math.PI * 2 / CRACKS + seed + 0.25 * Math.sin(i * 1.3);
            List<Vec3> crack = new ArrayList<>(7);
            for (int k = 0; k <= 6; k++) {
                double s = k / 6.0;
                crack.add(f.at(angle + Math.sin(s * 7 + i) * 0.08, reach * s, 0.04));
            }
            ribbonPath(p, rime, crack, eye, 0.045, 0.01, FROSTED, seed + 10 + i, TINT, a);
            ribbonPath(p, cruor, crack, eye, 0.015, 0.004, SOLID, seed + 30 + i, CLOT, a);
        }
        // 2. The crest: shards breaking up where the front stands, the ones left behind sinking to stubs.
        for (int i = 0; i < SHARDS; i++) {
            double angle = i * Math.PI * 2 / SHARDS + seed + 0.09 * Math.sin(i * 3.1);
            double at = CongeatioWakingRules.FRONT_REACH * (0.25 + 0.75 * ((i * GOLDEN) % 1.0));
            if (at > reach) {
                // Not yet reached: this shard waits for the crest.
                continue;
            }
            double since = ticksSince(at, age);
            double sink = HemoEasing.smoothstep(HemoEasing.clamp01(since / SINK));
            double near = Math.abs(reach - at) < 0.45 ? 1.0 : 0.0;
            double tall = (0.35 + 0.45 * ThermalMotion.random(seed, i)) * (1.0 - 0.65 * sink) * (0.6 + 0.4 * (at / CongeatioWakingRules.FRONT_REACH));
            Vec3 root = f.at(angle, at, -0.02);
            Vec3 dir = rise.add(f.out(angle).scale(0.55 + 0.3 * ThermalMotion.random(seed, i + 40))).normalize();
            Vec3 drop = shatter > 0.0 ? rise.scale(-shatter * tall * 0.8).add(f.out(angle).scale(shatter * 0.25)) : Vec3.ZERO;
            Vec3 tip = root.add(dir.scale(tall)).add(drop);
            Vec3 mid = root.lerp(tip, 0.5).add(f.out(angle + Math.PI / 2).scale(0.03 * Math.sin(i)));
            List<Vec3> spine = List.of(root, mid, tip);
            float flicker = (float) (0.85 + 0.15 * Math.sin(time * 0.9 + i * 1.7 + seed));
            ribbonPath(p, rime, spine, eye, 0.1 + 0.05 * near, 0.004, SOLID, seed + 60 + i, TINT, a * flicker);
            ribbonPath(p, cruor, spine.subList(0, 2), eye, 0.06, 0.03, SOLID, seed + 100 + i, CLOT, a);
            ribbonPath(p, cruor, spine, eye, 0.025, 0.002, FROSTED, seed + 140 + i, CORE, a);
            card(p, rime, root.add(f.normal.scale(0.05)), right, up, 0.14, 0.1, FROST, seed + 180 + i, TINT, a * 0.9F);
        }
        // The crest itself: a ring of tall shards breaking up where the front stands now, riding out with it.
        if (shatter < 1.0 && age <= CongeatioWakingRules.FRONT_TICKS + 2) {
            double grow = 1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((age - CongeatioWakingRules.FRONT_TICKS) / 3.0));
            int crest = 22;
            for (int i = 0; i < crest; i++) {
                double angle = i * Math.PI * 2 / crest + seed * 0.3 + 0.12 * Math.sin(i * 2.1);
                Vec3 root = f.at(angle, reach, -0.02);
                Vec3 dir = rise.add(f.out(angle).scale(0.35 + 0.25 * ThermalMotion.random(seed, i + 500))).normalize();
                double tall = (0.55 + 0.5 * ThermalMotion.random(seed, i + 520)) * grow * Math.min(1.0, age / 3.0 + 0.3);
                Vec3 tip = root.add(dir.scale(tall));
                List<Vec3> spine = List.of(root, root.lerp(tip, 0.5), tip);
                ribbonPath(p, rime, spine, eye, 0.16, 0.004, SOLID, seed + 540 + i, TINT, alpha);
                ribbonPath(p, cruor, spine.subList(0, 2), eye, 0.1, 0.05, SOLID, seed + 570 + i, CLOT, alpha);
                ribbonPath(p, cruor, spine, eye, 0.035, 0.002, FROSTED, seed + 600 + i, CORE, alpha);
            }
        }
        // 3. The cold rolling ahead of the crest.
        if (shatter < 1.0) {
            int rolls = 14;
            for (int i = 0; i < rolls; i++) {
                double angle = i * Math.PI * 2 / rolls + seed + time * 0.01;
                Vec3 at = f.at(angle, reach + 0.15, 0.15).add(rise.scale(0.1 * Math.sin(time * 0.2 + i)));
                double puff = 0.45 + 0.3 * ThermalMotion.random(seed, i + 220);
                card(p, rime, at, right, up, puff, puff * 0.7, WISP, seed + 230 + i, TINT,
                        alpha * (float) (0.7 * (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01(after / 8.0)))));
            }
        }
    }

    /** Ticks since the front reached {@code at} from its pool, {@code age} ticks out; 0 before it did. */
    private static double ticksSince(double at, double age) {
        for (int tick = 0; tick <= CongeatioWakingRules.FRONT_TICKS; tick++) {
            if (CongeatioWakingRules.front(tick) >= at) return Math.max(0.0, age - tick);
        }
        return 0.0;
    }
}
