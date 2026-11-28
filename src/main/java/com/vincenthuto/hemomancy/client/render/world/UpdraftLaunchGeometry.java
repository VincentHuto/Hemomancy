package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ground;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMoveRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Updraft, Flammeus's school movement (blood moveset, stage 3): a seeded scorch of molten clots on the take-off
 * ground, one standing flame jet pressing down from the soles for as long as the jet burns with hot knots at the soles,
 * and a flame trail back toward the take-off (longer for Soaring); Expulsive throws seven low tongues out along the
 * ground with gaps between them. The hang shortens the jet to a stiff column under the soles that thickens with each
 * stoke and shudders on each pulse; the plunge flips it into a comet tail streaming up behind the falling body; the slam
 * throws a crater of clots out flat with flame tongues standing up at its broken edge. Not the R casts' {@code UPDRAFT}
 * column, which is {@code ThermalGeometry}'s. Points are offsets from the wearer's feet (the slam's, from the landing).
 */
final class UpdraftLaunchGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Flame shader shapes: a drifting puff of smoke, a soft ember glow. */
    private static final int SMOKE = 1, EMBER = 2;
    /** Molten shader shapes. */
    private static final int POOL = 0, GLOSS = 1, CRUST = 2;
    private UpdraftLaunchGeometry() {}

    static boolean handles(Form form) {
        return form == Form.UPDRAFT_LAUNCH || form == Form.UPDRAFT_HANG || form == Form.UPDRAFT_SLAM;
    }

    /** The launch and the hang ride the wearer; the slam is a burst at the landing. */
    static boolean anchored(Form form) {
        return form == Form.UPDRAFT_LAUNCH || form == Form.UPDRAFT_HANG;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame) {
        if (alpha <= 0) return;
        int seed = Math.floorMod(packet.entityId() * 37, 113);
        if (packet.form() == Form.UPDRAFT_LAUNCH) launch(packet, p, flame, molten, eye, right, up, time, age, alpha, frame, seed);
        else if (UpdraftVisualRules.plunging(packet.count())) plunge(packet, p, flame, molten, eye, right, up, time, alpha, frame, seed);
        else hang(packet, p, flame, molten, eye, right, up, time, age, alpha, frame, seed);
    }

    private static void launch(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, int seed) {
        UpdraftMoveRules.Form form = UpdraftVisualRules.launchForm(packet.count());
        double s = frame.scale();
        // The cue was sent from the take-off: where the scorch and the throw stay while the body rises off it.
        Vec3 takeoff = frame.origin();
        double fade = UpdraftVisualRules.trailing(age, form);

        // 1. Scorch: an irregular splat of molten clots on the take-off ground, never a ring.
        double scorch = HemoEasing.smoothstep(UpdraftVisualRules.scorched(age));
        float lie = alpha * (float) fade;
        for (int i = 0; i < 9; i++) {
            double a = i * 2.39996 + seed, d = 0.55 * Math.sqrt(ThermalMotion.random(seed, i)) * scorch;
            Vec3 at = takeoff.add(Math.cos(a) * d, 0.02 + i * 0.002, Math.sin(a) * d);
            ground(p, molten, at, (0.14 + 0.18 * ThermalMotion.random(seed, 10 + i)) * scorch, POOL, seed + i, lerpColor(TINT, CLOT, 1 - fade), lie);
            if (i % 3 == 0) chunk(p, molten, at.add(0, 0.03, 0), 0.05 * scorch, seed + 20 + i, a, lie, CRUST);
        }

        // 2. Jet: one standing flame column from the soles, pressing down, for as long as the jet burns.
        double burning = UpdraftVisualRules.burning(age, form);
        if (burning > 0) {
            double length = UpdraftVisualRules.jetLength(form) * s * burning * (0.92 + 0.08 * Math.sin(time * 1.3 + seed));
            float jetAlpha = alpha * (float) burning * (frame.firstPerson() ? 0.75f : 1f);
            List<Vec3> column = new ArrayList<>(7);
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0;
                double sway = Math.sin(time * 0.7 + seed + t * 4) * 0.05 * t * s;
                column.add(new Vec3(sway, 0.02 - t * length, Math.cos(time * 0.6 + seed + t * 3) * 0.05 * t * s));
            }
            ThermalGeometry.flameRibbon(p, flame, column, eye, 0.55 * s, seed + 30, jetAlpha);
            ThermalGeometry.flameRibbon(p, flame, column.subList(0, 5), eye, 0.28 * s, seed + 31, jetAlpha);
            ribbonPath(p, molten, column.subList(0, 4), eye, 0.1 * s, 0.015, POOL, seed + 32, CORE, jetAlpha * 0.8f);
            // The column's heat, a soft glow round its upper half, so it reads as one body of fire and not a wisp.
            if (!frame.firstPerson())
                card(p, flame, column.get(2), right, up, 0.42 * s, 0.6 * s, EMBER, seed + 34, CORE, jetAlpha * 0.55f);
            // Hot knots at the soles.
            if (!frame.firstPerson()) {
                Vec3 side = frame.right().scale(0.12 * s);
                for (int foot = -1; foot <= 1; foot += 2)
                    card(p, flame, side.scale(foot).add(0, 0.03, 0), right, up, 0.13 * s, 0.13 * s, EMBER, seed + 33 + foot, CORE,
                            jetAlpha * (0.75f + 0.25f * (float) Math.sin(time * 1.1 + foot)));
            }
        }

        // 3. Trail: a flame ribbon from the soles back down toward the take-off, longer for the Soaring jet.
        double trail = UpdraftVisualRules.trailLength(form) * s;
        Vec3 back = takeoff;
        double down = back.length();
        if (down > 0.15 && fade > 0) {
            Vec3 toward = back.scale(1 / down);
            double reach = Math.min(down, trail) * fade;
            List<Vec3> path = new ArrayList<>(7);
            for (int i = 0; i <= 6; i++) {
                double t = i / 6.0;
                path.add(toward.scale(t * reach).add(Math.sin(time * 0.5 + t * 5 + seed) * 0.06 * t, 0, 0));
            }
            ThermalGeometry.flameRibbon(p, flame, path, eye, 0.3 * s * fade, seed + 40, alpha * (float) (0.75 * fade));
            ribbonPath(p, molten, path, eye, 0.05 * s * fade, 0.005, POOL, seed + 41, TINT, alpha * (float) (0.6 * fade));
        }

        // 4. Throw (Expulsive): seven low tongues lying out along the ground in seeded directions, with gaps.
        if (form == UpdraftMoveRules.Form.EXPULSIVE) {
            double thrown = UpdraftVisualRules.thrown(age);
            float lick = alpha * (float) (1 - HemoEasing.smoothstep(Math.max(0, (age - UpdraftVisualRules.THROW_END) / 6.0)));
            for (int i = 0; i < UpdraftVisualRules.THROW_TONGUES; i++) {
                double a = i * Math.PI * 2 / UpdraftVisualRules.THROW_TONGUES + (ThermalMotion.random(seed, 50 + i) - 0.5) * 0.6;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                double reach = UpdraftMoveRules.THROW_RADIUS * (0.55 + 0.45 * ThermalMotion.random(seed, 60 + i)) * HemoEasing.easeOutCubic(thrown);
                Vec3 root = takeoff.add(out.scale(reach * 0.35)).add(0, 0.04, 0);
                List<Vec3> tongue = ThermalGeometry.tongue(root, out.scale(1.6), 0.55 + 0.3 * ThermalMotion.random(seed, 70 + i), time, seed + 70 + i);
                ThermalGeometry.flameRibbon(p, flame, tongue, eye, 0.2, seed + 70 + i, lick);
            }
        }
    }

    /** The hang: the jet shortened to a stiff, pressing column under the soles, thickening with each stoke and shuddering on each pulse. */
    private static void hang(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, int seed) {
        int stoke = UpdraftVisualRules.hangStoke(packet.count());
        double s = frame.scale();
        double shudder = UpdraftVisualRules.shudder(age);
        double length = UpdraftVisualRules.hangLength(stoke) * s * (1 + 0.25 * shudder);
        double width = UpdraftVisualRules.hangWidth(stoke) * s * (1 + 0.3 * shudder);
        List<Vec3> column = new ArrayList<>(6);
        for (int i = 0; i <= 5; i++) {
            double t = i / 5.0;
            double jolt = shudder * Math.sin(time * 4.0 + i * 1.9 + seed) * 0.04 * s;
            column.add(new Vec3(jolt, 0.02 - t * length, -jolt));
        }
        float a = alpha * (frame.firstPerson() ? 0.75f : 1f);
        ThermalGeometry.flameRibbon(p, flame, column, eye, width, seed, a);
        ThermalGeometry.flameRibbon(p, flame, column.subList(0, 4), eye, width * 0.5, seed + 1, a);
        ribbonPath(p, molten, column, eye, width * 0.3, width * 0.08, POOL, seed + 2, CORE, a * (0.6f + 0.4f * (float) shudder));
        // The stoke banked: a knot at the soles that grows with it.
        double knot = (0.12 + 0.05 * stoke) * s * (1 + 0.3 * shudder);
        card(p, flame, new Vec3(0, 0.02, 0), right, up, knot, knot, EMBER, seed + 3, CORE, a);
        if (shudder > 0.5 && !frame.firstPerson())
            card(p, flame, new Vec3(0, -length * 0.5, 0), right, up, width * 2.2, width * 2.2, EMBER, seed + 4, TINT, a * (float) shudder * 0.6f);
    }

    /** The plunge: the jet flipped above the body as a comet tail streaming up behind the fall. */
    private static void plunge(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye,
            Vec3 right, Vec3 up, double time, float alpha, CasterFrame frame, int seed) {
        int stoke = UpdraftVisualRules.hangStoke(packet.count());
        double s = frame.scale();
        double speed = Math.max(0, -frame.motion().y);
        double length = UpdraftVisualRules.tailLength(speed) * s * (1 + 0.15 * stoke);
        double top = (frame.crouching() ? 1.5 : 1.85) * s;
        List<Vec3> tail = new ArrayList<>(8);
        for (int i = 0; i <= 7; i++) {
            double t = i / 7.0;
            double sway = Math.sin(time * 0.9 + t * 5 + seed) * 0.08 * t * s;
            tail.add(new Vec3(sway, top - 0.5 * s + t * (length + 0.5 * s), Math.cos(time * 0.8 + t * 4 + seed) * 0.08 * t * s));
        }
        // In first person the tail rises behind the eye: only its far end shows, above the view.
        List<Vec3> drawn = frame.firstPerson() ? tail.subList(3, tail.size()) : tail;
        ThermalGeometry.flameRibbon(p, flame, drawn, eye, (0.3 + 0.06 * stoke) * s, seed, alpha);
        ThermalGeometry.flameRibbon(p, flame, drawn.subList(0, Math.max(2, drawn.size() - 3)), eye, 0.15 * s, seed + 1, alpha);
        ribbonPath(p, molten, drawn, eye, 0.07 * s, 0.01, POOL, seed + 2, TINT, alpha * 0.8f);
        if (!frame.firstPerson()) {
            // Embers stripped off the tail as it streams.
            for (int i = 0; i < 4; i++) {
                double cycle = (time * 0.12 + i * 0.25 + seed * 0.03) % 1.0;
                Vec3 at = tail.get(2).add(0, cycle * length, 0).add(Math.sin(i * 2.4 + seed) * 0.25 * cycle, 0, Math.cos(i * 2.4 + seed) * 0.25 * cycle);
                card(p, flame, at, right, up, 0.05 * s, 0.05 * s, EMBER, seed + 10 + i, CORE, alpha * (float) (1 - cycle));
            }
        }
        // The soles lead the fall: the stoke's knot under the feet.
        card(p, flame, new Vec3(0, 0.02, 0), right, up, (0.14 + 0.05 * stoke) * s, (0.14 + 0.05 * stoke) * s, EMBER, seed + 20, CORE, alpha);
    }

    /** The slam: a seeded crater splash of clots thrown out flat, flame tongues standing up at its broken edge. */
    static void slam(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, Vec3 eye, Vec3 right,
            Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        int stoke = UpdraftVisualRules.slamStoke(packet.count());
        double radius = Math.max(1.0, packet.radius());
        double spread = HemoEasing.easeOutCubic(UpdraftVisualRules.slamSpread(age));
        double stand = UpdraftVisualRules.slamStanding(age);
        double fray = UpdraftVisualRules.slamFray(age);
        int color = lerpColor(TINT, CLOT, fray);
        float lie = alpha * (float) (1 - 0.5 * fray);

        // The impact: a hot flash and a pool punched into the ground.
        float flash = alpha * (float) Math.max(0, 1 - age / 4.0);
        if (flash > 0) card(p, flame, new Vec3(0, 0.3, 0), right, up, 0.5 + 0.8 * flash + 0.15 * stoke, 0.5 + 0.8 * flash, EMBER,
                seed, CORE, flash);
        ground(p, molten, new Vec3(0, 0.025, 0), radius * 0.35 * (0.4 + 0.6 * spread), POOL, seed + 1, color, lie);

        // Clots thrown out flat on low arcs, lying where they land.
        int clots = 8 + 3 * stoke;
        for (int i = 0; i < clots; i++) {
            double a = i * 2.39996 + seed + (ThermalMotion.random(seed, i) - 0.5) * 0.5;
            double reach = radius * (0.3 + 0.65 * ThermalMotion.random(seed, 20 + i)) * spread;
            double arc = Math.sin(Math.min(1, age / UpdraftVisualRules.SLAM_SPLASH_END) * Math.PI) * 0.35;
            Vec3 at = new Vec3(Math.cos(a) * reach, 0.03 + Math.max(0, arc), Math.sin(a) * reach);
            double size = (0.1 + 0.16 * ThermalMotion.random(seed, 40 + i));
            if (age < UpdraftVisualRules.SLAM_SPLASH_END) chunk(p, molten, at, size * 0.45, seed + 60 + i, a + age, alpha, GLOSS);
            else ground(p, molten, at.multiply(1, 0, 1).add(0, 0.03 + i * 0.001, 0), size, POOL, seed + 60 + i, color, lie);
        }
        // Tongues at the edge in a broken spread: gaps, uneven heights, sized by the stoke.
        if (stand > 0) {
            int tongues = UpdraftVisualRules.slamTongues(stoke);
            for (int i = 0; i < tongues; i++) {
                if (ThermalMotion.random(seed, 100 + i) < 0.22) continue;
                double a = i * Math.PI * 2 / tongues + (ThermalMotion.random(seed, 110 + i) - 0.5) * 0.7 + seed;
                double reach = radius * (0.7 + 0.3 * ThermalMotion.random(seed, 120 + i)) * spread;
                Vec3 root = new Vec3(Math.cos(a) * reach, 0.04, Math.sin(a) * reach);
                double height = (0.5 + 0.9 * ThermalMotion.random(seed, 130 + i)) * (0.7 + 0.15 * stoke) * stand;
                Vec3 lean = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(0.06);
                ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, lean, height, time, seed + 140 + i), eye,
                        0.18 + 0.07 * ThermalMotion.random(seed, 150 + i), seed + 140 + i, alpha * (float) (0.7 + 0.3 * stand));
            }
        }
        if (fray > 0) {
            for (int i = 0; i < 3; i++) {
                double a = i * 2.1 + seed;
                Vec3 at = new Vec3(Math.cos(a) * radius * 0.4, 0.35 + fray * (0.6 + 0.2 * i), Math.sin(a) * radius * 0.4);
                card(p, flame, at, right, up, 0.35 + 0.35 * fray, 0.45 + 0.4 * fray, SMOKE, seed + 200 + i, TINT, alpha * (float) (0.4 * fray));
            }
        }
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
}
