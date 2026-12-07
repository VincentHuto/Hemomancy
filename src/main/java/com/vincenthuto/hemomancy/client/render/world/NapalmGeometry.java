package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ANIMUS_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.FlammeusWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A Flammeus pool's major waking (ground blood, stage 2): the burst, the orbs it throws and the napalm they leave.
 * <ul>
 * <li><b>The burst</b>, from the pool's anchor: a pale flash (0 to 3 ticks), blood flung up out of the pool in arcs and
 * a ring of tall tongues running out across the surface (0 to 10), a fire dome over it, then smoke as it frays (10 to
 * 28).</li>
 * <li><b>An orb</b>, keyed to the body it seeks: a burning clot of blood following the server's own flight (the same
 * launch and steer, from where it left the pool toward the body), its halo pale at the heart, tongues streaming back off
 * it, a trail of flame thinning to smoke, and drops of blood falling from it.</li>
 * <li><b>Napalm clinging</b>, keyed to the burning body: dark clots stuck round it at three heights, each with its own
 * tongue hugging the body as it climbs, a glow round the whole and embers lifting off its head, for as long as it burns.
 * Water does not dim it.</li>
 * </ul>
 * Points are offsets from the cue's origin: the anchor for the burst, the body's feet for the orb and the napalm.
 */
final class NapalmGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, EMBER_RED = 0xFF5A3A;
    /** Flame shader shapes: a drifting puff of smoke, a soft ember glow. */
    private static final int SMOKE = 1, EMBER = 2;
    private static final double GOLDEN = 2.39996;
    /** The burst's timeline, in ticks. */
    private static final double FLASH = 5.0, BLOOM = 10.0;
    private static final int TRAIL = 7;

    private NapalmGeometry() {}

    static boolean handles(Form form) {
        return form == Form.NAPALM_BURST || form == Form.NAPALM_ORB || form == Form.NAPALM_CLING;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, LuxUmbraBatch batch, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0) return;
        VertexConsumer flame = batch.vertices(LuxUmbraBatch.Material.FLAME);
        VertexConsumer blood = batch.vertices(LuxUmbraBatch.Material.ANIMUS);
        switch (packet.form()) {
            case NAPALM_BURST -> burst(packet, p, flame, blood, eye, right, up, time, age, alpha);
            case NAPALM_ORB -> {
                if (body != null) orb(packet, p, flame, blood, eye, right, up, origin, time, age, alpha, body);
            }
            default -> {
                if (body != null) cling(packet, p, flame, blood, eye, right, up, time, age, alpha, body);
            }
        }
    }

    // ── The burst ──

    private static void burst(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer blood, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        double life = Math.max(BLOOM + 1, packet.ticks());
        if (age >= life) return;
        Direction facing = Direction.from3DDataValue(FlammeusWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double reach = Math.max(0.5, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double flash = Math.max(0.0, 1.0 - age / FLASH);
        double bloom = HemoEasing.easeOutCubic(Math.min(1.0, age / BLOOM));
        double fray = Math.max(0.0, (age - BLOOM) / (life - BLOOM));
        float shown = alpha * (float) (1.0 - HemoEasing.smoothstep(fray));

        // 1. The flash: a pale blow out of the pool.
        if (flash > 0) {
            Vec3 at = normal.scale(0.35);
            double s = 0.9 + reach * 0.6 * (1.0 - flash);
            card(p, flame, at, right, up, s * 2.2, s * 2.2, EMBER, seed, EMBER_RED, alpha * (float) flash * 0.8F);
            card(p, flame, at, right, up, s, s, EMBER, seed + 1, CORE, alpha * (float) flash);
        }
        // 2. The fire dome: big flames standing over the pool, sinking as it frays.
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + seed;
            Vec3 at = u.scale(Math.cos(angle) * reach * 0.25).add(w.scale(Math.sin(angle) * reach * 0.25))
                    .add(normal.scale(0.2 + 0.5 * bloom));
            double s = (0.7 + 0.7 * bloom) * (1.0 - 0.6 * fray);
            ThermalGeometry.fire(p, flame, at, right, up, s * 0.7, s * 1.2, seed + 10 + i, shown * 0.9F);
        }
        // 3. The ring: tall tongues running out across the surface to the burst's reach.
        int tongues = 16;
        for (int i = 0; i < tongues; i++) {
            double angle = i * Math.PI * 2 / tongues + seed * 0.1;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            Vec3 root = out.scale(reach * (0.2 + 0.7 * bloom)).add(normal.scale(0.02));
            double height = (1.1 + 0.8 * ThermalMotion.random(seed, i)) * Math.sin(Math.PI * Math.min(1.0, age / (BLOOM + 6)))
                    * (0.8 + 0.2 * Math.sin(time * 0.9 + i * 1.7));
            if (height < 0.03) continue;
            List<Vec3> spine = new ArrayList<>(7);
            for (int k = 0; k <= 6; k++) {
                double t = k / 6.0;
                double sway = Math.sin(time * 0.3 + i * 1.7 + t * 3) * 0.15 * t * t * height;
                spine.add(root.add(normal.scale(t * height)).add(out.scale(0.3 * t * t * height))
                        .add(out.cross(normal).scale(sway)).add(facing.getAxis().isHorizontal() ? new Vec3(0, 0.5 * t * t * height, 0) : Vec3.ZERO));
            }
            ThermalGeometry.flameRibbon(p, flame, spine, eye, 0.24, seed + 20 + i, shown);
        }
        // 4. The blood: drops flung up out of the pool in arcs, each a short streak with a glossy head.
        for (int i = 0; i < 12; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            double speed = 0.12 + 0.08 * ThermalMotion.random(seed, i + 40);
            Vec3 launch = out.scale(speed).add(normal.scale(0.16 + 0.1 * ThermalMotion.random(seed, i + 50)));
            double t0 = Math.max(0.0, age - 2.5), t1 = age;
            Vec3 tail = arc(launch, t0), head = arc(launch, t1);
            float a = alpha * (float) Math.max(0.0, 1.0 - age / (life * 0.8));
            if (a <= 0.003F) continue;
            ribbonPath(p, blood, List.of(tail, tail.lerp(head, 0.5), head), eye, 0.035, 0.1, RIBBON, seed + 60 + i, CLOT, a);
            card(p, blood, head, right, up, 0.14, 0.14, ANIMUS_FOCUS, seed + 80 + i, TINT, a);
        }
        // 5. Embers and smoke as it frays.
        for (int i = 0; i < 10; i++) {
            double angle = i * GOLDEN * 1.3 + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            double fly = HemoEasing.easeOutCubic(Math.min(1.0, age / life));
            Vec3 at = out.scale(reach * (0.3 + 0.8 * fly)).add(normal.scale(0.3 + 1.2 * fly)).add(0, 0.6 * fly, 0);
            card(p, flame, at, right, up, 0.09, 0.09, EMBER, seed + 100 + i, CORE, alpha * (float) (1.0 - fly));
        }
        if (fray > 0) {
            for (int k = 0; k < 5; k++) {
                double angle = k * 1.26 + seed;
                Vec3 at = u.scale(Math.cos(angle) * reach * 0.35).add(w.scale(Math.sin(angle) * reach * 0.35))
                        .add(normal.scale(0.6 + fray * (0.8 + 0.25 * k))).add(0, fray * 0.6, 0);
                card(p, flame, at, right, up, 0.4 + 0.5 * fray, 0.5 + 0.55 * fray, SMOKE, seed + 120 + k, TINT,
                        alpha * (float) (0.5 * Math.sin(Math.PI * fray)));
            }
        }
    }

    /** A flung drop's place {@code ticks} after it left at {@code launch} a tick, falling. */
    private static Vec3 arc(Vec3 launch, double ticks) {
        return launch.scale(ticks).add(0, -0.012 * ticks * ticks, 0);
    }

    // ── An orb ──

    private static void orb(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer blood, Vec3 eye,
            Vec3 right, Vec3 up, Vec3 origin, double time, float age, float alpha, Entity body) {
        Direction facing = Direction.from3DDataValue(FlammeusWakingRules.facingOf(packet.count()));
        int seed = Math.floorMod((packet.count() - 1) / 6 * 37, 113);
        // The server's flight, replayed from where the orb left toward where its body is now.
        AABB box = body.getBoundingBox().inflate(FlammeusWakingRules.ORB_STICK_REACH);
        Vec3 target = body.getBoundingBox().getCenter();
        Vec3 at = packet.to();
        Vec3 heading = FlammeusWakingRules.launch(Vec3.atLowerCornerOf(facing.getNormal()), target.subtract(at));
        List<Vec3> path = new ArrayList<>();
        path.add(at);
        int steps = (int) Math.floor(age);
        Vec3 next = at;
        for (int k = 0; k <= steps && k < FlammeusWakingRules.ORB_LIFE_TICKS; k++) {
            if (box.contains(at)) break;
            heading = FlammeusWakingRules.steer(heading, target.subtract(at));
            next = at.add(heading);
            if (k == steps) break;
            at = next;
            path.add(at);
        }
        Vec3 here = box.contains(at) ? at : at.lerp(next, age - steps);
        path.add(here);
        Vec3 centre = here.subtract(origin);
        Vec3 motion = heading.lengthSqr() < 1e-8 ? new Vec3(0, 1, 0) : heading.normalize();

        // 1. Trail: flame thinning back along the flight, smoke behind it.
        List<Vec3> trail = new ArrayList<>(TRAIL);
        for (int i = Math.max(0, path.size() - TRAIL); i < path.size(); i++) trail.add(path.get(i).subtract(origin));
        if (trail.size() >= 2) ThermalGeometry.flameRibbon(p, flame, trail, eye, 0.22, seed, alpha * 0.85F);
        for (int i = 0; i + 2 < trail.size(); i += 2) {
            float a = alpha * 0.35F * (i + 1) / trail.size();
            card(p, flame, trail.get(i).add(0, 0.08, 0), right, up, 0.28, 0.34, SMOKE, seed + 10 + i, TINT, a);
        }
        // 2. Shell: the halo, red outside, pale at its heart.
        double beat = Math.pow(Math.max(0.0, Math.sin(time * 0.6 + seed)), 4);
        card(p, flame, centre, right, up, 0.6 + 0.08 * beat, 0.6 + 0.08 * beat, EMBER, seed + 20, EMBER_RED, alpha * 0.85F);
        // 3. Business end: the clot of blood itself, glossy and dark, and the hot core showing through it.
        card(p, blood, centre, right, up, 0.27, 0.27, ANIMUS_FOCUS, seed + 21, CLOT, alpha);
        card(p, flame, centre, right, up, 0.17 + 0.05 * beat, 0.17 + 0.05 * beat, EMBER, seed + 22, CORE, alpha);
        // 4. Sinew: tongues streaming back off the clot, each on its own flicker.
        Vec3 side = LuxUmbraGeometry.facingSide(motion, eye.subtract(centre));
        Vec3 bend = motion.cross(side);
        for (int i = 0; i < 3; i++) {
            double angle = i * Math.PI * 2 / 3 + time * 0.2;
            Vec3 fan = side.scale(Math.cos(angle)).add(bend.scale(Math.sin(angle)));
            List<Vec3> tongue = new ArrayList<>(6);
            double length = 0.75 * (0.8 + 0.25 * Math.sin(time * 0.9 + i * 1.7 + seed));
            for (int k = 0; k <= 5; k++) {
                double t = k / 5.0;
                tongue.add(centre.add(fan.scale(0.1 + 0.12 * t)).subtract(motion.scale(length * t)).add(0, 0.12 * t * t, 0));
            }
            ThermalGeometry.flameRibbon(p, flame, tongue, eye, 0.14, seed + 30 + i, alpha);
        }
        // 5. Motion: drops of blood falling from the flight.
        for (int i = 0; i < 3; i++) {
            int from = Math.max(0, trail.size() - 2 - i * 2);
            double fall = (age * 0.5 + i * 0.7) % 1.5;
            Vec3 drop = trail.get(from).add(0, -0.6 * fall * fall, 0);
            card(p, blood, drop, right, up, 0.06, 0.08, ANIMUS_FOCUS, seed + 40 + i, CLOT, alpha * (float) (1.0 - fall / 1.5));
        }
    }

    // ── Napalm clinging ──

    private static void cling(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer blood, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, Entity body) {
        double life = Math.max(1, packet.ticks());
        double grip = HemoEasing.smoothstep(Math.min(1.0, age / 4.0)) * (1.0 - HemoEasing.smoothstep(Math.max(0.0, (age - life + 15) / 15.0)));
        if (grip <= 0.002) return;
        float a = alpha * (float) grip;
        double half = Math.max(0.2, body.getBbWidth() * 0.5);
        double tall = Math.max(0.4, body.getBbHeight());
        int seed = Math.floorMod(body.getId() * 31, 113);

        // 1. Shell: a glow round the whole burning body.
        card(p, flame, new Vec3(0, tall * 0.5, 0), right, up, half * 2.2 + 0.4, tall * 0.75 + 0.3, EMBER, seed, EMBER_RED, a * 0.4F);
        // 2. Knots and sinew: the clots stuck round the body at three heights, each with its tongue hugging it as it climbs.
        double[] heights = {0.18, 0.5, 0.8};
        for (int ring = 0; ring < heights.length; ring++) {
            int around = ring == 1 ? 5 : 4;
            for (int i = 0; i < around; i++) {
                double angle = i * Math.PI * 2 / around + ring * 0.9 + seed;
                Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 root = out.scale(half * 1.04).add(0, tall * heights[ring], 0);
                double flicker = 0.75 + 0.25 * Math.sin(time * 0.9 + (ring * 5 + i) * 1.7 + seed);
                double height = (0.75 + 0.5 * ThermalMotion.random(seed, ring * 5 + i)) * flicker * (0.7 + 0.3 * Math.min(1.0, tall / 1.8));
                ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, out.scale(0.12), height, time, seed + ring * 5 + i), eye,
                        0.21, seed + 10 + ring * 5 + i, a);
                card(p, blood, root.add(out.scale(0.02)), right, up, 0.15, 0.12, ANIMUS_FOCUS, seed + 40 + ring * 5 + i, CLOT, a);
                card(p, flame, root.add(out.scale(0.04)), right, up, 0.1, 0.1, EMBER, seed + 60 + ring * 5 + i, CORE, a * 0.8F);
            }
        }
        // 3. Motion: embers lifting off the head, a thread of smoke above it.
        for (int i = 0; i < 6; i++) {
            double cycle = (time * 0.05 + ThermalMotion.random(seed, i + 90)) % 1.0;
            double angle = i * GOLDEN + seed;
            Vec3 at = new Vec3(Math.cos(angle) * half * 0.8, tall * (0.7 + 0.6 * cycle), Math.sin(angle) * half * 0.8);
            card(p, flame, at, right, up, 0.07, 0.07, EMBER, seed + 100 + i, CORE, a * (float) Math.sin(Math.PI * cycle));
        }
        for (int k = 0; k < 2; k++) {
            double cycle = (time * 0.03 + k * 0.5) % 1.0;
            Vec3 at = new Vec3(Math.sin(time * 0.05 + k) * 0.1, tall + 0.2 + cycle * 0.8, Math.cos(time * 0.05 + k) * 0.1);
            card(p, flame, at, right, up, 0.18 + 0.2 * cycle, 0.22 + 0.25 * cycle, SMOKE, seed + 120 + k, TINT,
                    a * (float) (0.35 * Math.sin(Math.PI * cycle)));
        }
    }
}
