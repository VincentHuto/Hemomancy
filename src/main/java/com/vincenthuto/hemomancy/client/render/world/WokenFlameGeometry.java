package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.FlammeusWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Flammeus blood woken (ground blood, stage 2): crimson flame standing over a turned pool's whole footprint, and the two
 * short cues round it. The flame is drawn, never placed, so it lies on a floor, up a wall or under a ceiling alike:
 * <ol>
 * <li>a bed of embers flat on the surface, under a heat glow that reads from across a room;</li>
 * <li>tongues rooted on a sunflower spread over the drawn disc (only where the surface holds blood), rising off a floor,
 * leaning out and up off a wall, rolling outward under a ceiling; each sways and flickers on its own clock;</li>
 * <li>a short hot core at every other root, so the base burns brighter than the tips;</li>
 * <li>embers lifting off and, as the flame gutters, smoke.</li>
 * </ol>
 * The turn's flare ({@code WOKEN_FLAME}, a burst from the anchor) throws a ring of tall tongues and a pale flash across
 * the pool as it catches; a body burned standing in it gets a column of tongues climbing it from the feet.
 */
final class WokenFlameGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, EMBER_RED = 0xFF5A3A;
    /** Flame shader shapes: a drifting puff of smoke, a soft ember glow. */
    private static final int SMOKE = 1, EMBER = 2;
    private static final double GOLDEN = 2.39996;
    /** Tongues a square block of burning surface, and the most one pool draws. */
    private static final double TONGUES_PER_BLOCK = 5.0;
    private static final int LEAST_TONGUES = 5, MOST_TONGUES = 40;
    /** Ticks the flame takes to stand up, and to gutter at the end of its turn. */
    private static final double RISE_TICKS = 5.0, GUTTER_TICKS = 22.0;
    /** How far the embers and the tongues' roots sit off the surface. */
    private static final double LIFT = 0.02;

    private WokenFlameGeometry() {}

    static boolean handles(Form form) {
        return form == Form.WOKEN_FLAME;
    }

    // ── The standing flame ──

    /**
     * A turned pool's flame, points as offsets from the pool's anchor: {@code cells} are the footprint the pool is drawn
     * on, {@code radius} its drawn radius, {@code time} the level clock with the partial tick.
     */
    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        if (cells.isEmpty() || radius <= 0.02) return;
        VertexConsumer flame = batch.vertices(LuxUmbraBatch.Material.FLAME);
        double elapsed = time - (pool.turnedUntil() - FlammeusWakingRules.FLAME_TICKS);
        double left = pool.turnedUntil() - time;
        double envelope = HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, elapsed / RISE_TICKS)))
                * HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, left / GUTTER_TICKS)));
        if (envelope <= 0.002) return;
        float a = (float) envelope;
        int seed = Math.floorMod(pool.seed(), 113);
        Direction facing = pool.facing();
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double cu = BloodPoolFootprint.u(facing, pool.anchor()), cv = BloodPoolFootprint.v(facing, pool.anchor());
        Vec3 plane = BloodPoolFootprint.point(pool, cu, cv, 0.0).subtract(pool.anchor());
        double size = Math.min(1.0, radius);

        // The roots: a sunflower spread over the disc, kept where the footprint holds blood.
        int wanted = (int) Math.round(Math.PI * radius * radius * TONGUES_PER_BLOCK);
        int n = Math.max(LEAST_TONGUES, Math.min(MOST_TONGUES, wanted));
        List<Vec3> roots = new ArrayList<>(n);
        List<Vec3> outward = new ArrayList<>(n);
        List<Double> rims = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double r = radius * 0.92 * Math.sqrt((i + 0.5) / n);
            double angle = i * GOLDEN + seed;
            double du = Math.cos(angle) * r, dv = Math.sin(angle) * r;
            if (!inside(cells, cu + du, cv + dv)) continue;
            roots.add(plane.add(u.scale(du)).add(w.scale(dv)).add(normal.scale(LIFT)));
            outward.add(r < 1e-4 ? u : u.scale(du / r).add(w.scale(dv / r)));
            rims.add(r / radius);
        }
        if (roots.isEmpty()) return;

        // 1. Shell: the ember bed lying flat on the surface, and the heat over it.
        for (int i = 0; i < roots.size(); i++) {
            double s = (0.28 + 0.14 * ThermalMotion.random(seed, i)) * (0.7 + 0.3 * size);
            Vec3 at = roots.get(i).add(normal.scale(0.004 * (i % 3)));
            float glow = a * (float) (0.45 + 0.2 * Math.sin(time * 0.35 + i * 1.7 + seed));
            surface(p, flame, at.subtract(u.scale(s)).subtract(w.scale(s)), at.add(u.scale(s)).subtract(w.scale(s)),
                    at.add(u.scale(s)).add(w.scale(s)), at.subtract(u.scale(s)).add(w.scale(s)), EMBER, seed + i,
                    i % 4 == 0 ? CORE : EMBER_RED, glow);
        }
        Vec3 heart = plane.add(normal.scale(0.25 + 0.2 * size)).add(lift(facing).scale(0.15));
        card(p, flame, heart, right, up, radius * 1.2 + 0.4, radius * 1.2 + 0.4, EMBER, seed + 200, EMBER_RED, a * 0.22F);

        // 2. Sinew: the tongues, each on its own flicker; shorter at the rim, taller when the pool is wide.
        for (int i = 0; i < roots.size(); i++) {
            double flicker = 0.78 + 0.22 * Math.sin(time * 0.9 + i * 1.7 + seed);
            double height = (0.75 + 0.6 * ThermalMotion.random(seed, i + 40)) * (0.9 + 0.5 * size)
                    * (1.0 - 0.4 * rims.get(i)) * flicker * envelope;
            double width = (0.17 + 0.08 * ThermalMotion.random(seed, i + 80)) * (0.85 + 0.4 * size) * (0.6 + 0.4 * envelope);
            List<Vec3> spine = spine(roots.get(i), facing, normal, outward.get(i), height, time, seed + i);
            ThermalGeometry.flameRibbon(p, flame, spine, eye, width, seed + 10 + i, a * 0.95F);
            // 3. Knots: a short hot core at every other root.
            if (i % 2 == 0) {
                List<Vec3> core = spine(roots.get(i), facing, normal, outward.get(i), height * 0.5, time + 7, seed + 300 + i);
                ThermalGeometry.flameRibbon(p, flame, core, eye, width * 0.65, seed + 400 + i, a);
            }
        }

        // 4. Motion: embers lifting off, and smoke as the flame gutters.
        int embers = Math.max(3, roots.size() / 3);
        for (int i = 0; i < embers; i++) {
            double cycle = (time * 0.045 + ThermalMotion.random(seed, i + 500)) % 1.0;
            Vec3 root = roots.get((i * 7) % roots.size());
            Vec3 at = root.add(lift(facing).scale(0.15 + cycle * (0.9 + 0.5 * size)))
                    .add(outward.get((i * 7) % roots.size()).scale(Math.sin(time * 0.2 + i) * 0.08));
            float fade = a * (float) (Math.sin(Math.PI * cycle));
            card(p, flame, at, right, up, 0.06, 0.06, EMBER, seed + 600 + i, CORE, fade);
        }
        double gutter = 1.0 - HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, left / GUTTER_TICKS)));
        if (gutter > 0.01) {
            for (int k = 0; k < 3; k++) {
                Vec3 at = plane.add(u.scale(Math.sin(k * 2.1 + seed) * radius * 0.4)).add(w.scale(Math.cos(k * 2.1 + seed) * radius * 0.4))
                        .add(lift(facing).scale(0.4 + gutter * (0.5 + 0.3 * k)));
                card(p, flame, at, right, up, 0.25 + 0.3 * gutter, 0.3 + 0.35 * gutter, SMOKE, seed + 700 + k, TINT,
                        (float) (0.4 * gutter * Math.min(1.0, envelope * 3.0)));
            }
        }
    }

    /**
     * A tongue's spine from {@code root}: off a floor it rises; off a wall it leans out and climbs; under a ceiling it
     * hangs a little and rolls outward along the surface. Its upper half sways.
     */
    private static List<Vec3> spine(Vec3 root, Direction facing, Vec3 normal, Vec3 outward, double height, double time, int seed) {
        List<Vec3> spine = new ArrayList<>(7);
        Vec3 across = normal.cross(outward);
        if (across.lengthSqr() < 1e-6) across = new Vec3(1, 0, 0);
        else across = across.normalize();
        for (int i = 0; i <= 6; i++) {
            double t = i / 6.0;
            double sway = Math.sin(time * 0.3 + seed * 1.7 + t * 3) * 0.18 * t * t * height;
            Vec3 at = switch (facing) {
                case UP -> root.add(0, t * height, 0).add(outward.scale(0.08 * t * t * height));
                case DOWN -> root.add(normal.scale(0.6 * height * Math.sin(t * Math.PI * 0.6)))
                        .add(outward.scale(0.6 * t * height));
                default -> root.add(normal.scale(0.38 * height * Math.sqrt(t))).add(0, 0.9 * t * height, 0);
            };
            spine.add(at.add(across.scale(sway)));
        }
        return spine;
    }

    /** Which way heat leaves a surface facing {@code facing}: up, except under a ceiling, where it spreads along. */
    private static Vec3 lift(Direction facing) {
        return facing == Direction.DOWN ? new Vec3(0, -0.35, 0) : new Vec3(0, 1, 0);
    }

    private static boolean inside(List<BloodPoolFootprint.Cell> cells, double u, double v) {
        for (BloodPoolFootprint.Cell cell : cells) {
            if (u >= cell.minU() && u <= cell.maxU() && v >= cell.minV() && v <= cell.maxV()) return true;
        }
        return false;
    }

    // ── The cues ──

    /** The flare as a pool catches, or a body burning in one; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (FlammeusWakingRules.touchCue(packet.count())) burn(packet, p, flame, eye, right, up, time, age, alpha);
        else flare(packet, p, flame, eye, right, up, time, age, alpha);
    }

    /** The pool catching: a pale flash, then a ring of tall tongues thrown up across it that sink to the standing flame. */
    private static void flare(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        Direction facing = Direction.from3DDataValue(FlammeusWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double radius = Math.max(0.2, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double flash = Math.max(0.0, 1.0 - age / 7.0);
        double surge = Math.sin(Math.PI * Math.min(1.0, age / (life * 0.8)));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.6) / 0.4)));

        // The flash: a pale blow on the surface as it catches.
        if (flash > 0) {
            Vec3 at = normal.scale(0.2);
            double s = radius * (0.9 + 1.0 * (1.0 - flash)) + 0.5;
            card(p, flame, at, right, up, s, s, EMBER, seed, CORE, alpha * (float) flash);
            card(p, flame, at, right, up, s * 1.6, s * 1.6, EMBER, seed + 1, EMBER_RED, alpha * (float) flash * 0.6F);
        }
        // The ring: tall tongues thrown up round the pool, leaning out, sinking back as the standing flame takes over.
        int tongues = 8 + (int) Math.min(10, radius * 6);
        for (int i = 0; i < tongues; i++) {
            double angle = i * Math.PI * 2 / tongues + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            Vec3 root = out.scale(radius * (0.45 + 0.35 * HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0))));
            double height = (1.3 + 0.8 * radius) * surge * (0.75 + 0.35 * ThermalMotion.random(seed, i));
            if (height < 0.02) continue;
            List<Vec3> spine = spine(root.add(normal.scale(LIFT)), facing, normal, out, height, time, seed + i);
            ThermalGeometry.flameRibbon(p, flame, spine, eye, 0.2 + 0.08 * radius, seed + 20 + i, fade);
        }
        // Sparks thrown off the ring.
        for (int i = 0; i < 8; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            double fly = HemoEasing.easeOutCubic(t);
            Vec3 at = out.scale(radius * (0.5 + 0.9 * fly)).add(lift(facing).scale(0.2 + 0.9 * fly - 0.5 * fly * fly));
            card(p, flame, at, right, up, 0.08, 0.08, EMBER, seed + 60 + i, CORE, fade * (float) (1.0 - t));
        }
    }

    /** A body burning where it stands in the flame: tongues climbing it from the feet, a flash at its feet. */
    private static void burn(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double half = Math.max(0.2, packet.radius());
        double tall = Math.max(0.5, packet.to().y - packet.from().y);
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double climb = Math.sin(Math.PI * t);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.55) / 0.45)));
        card(p, flame, new Vec3(0, 0.15, 0), right, up, half * 2.2, half * 1.2, EMBER, seed, EMBER_RED, fade * (float) (1.0 - t) * 0.7F);
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 2 / 5 + seed + time * 0.05;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 root = out.scale(half * 0.95).add(0, 0.05, 0);
            double height = tall * (0.5 + 0.3 * ThermalMotion.random(seed, i)) * climb;
            if (height < 0.03) continue;
            List<Vec3> spine = ThermalGeometry.tongue(root, out.scale(-0.05), height, time, seed + i);
            ThermalGeometry.flameRibbon(p, flame, spine, eye, 0.19, seed + 10 + i, fade);
        }
        for (int i = 0; i < 4; i++) {
            double cycle = (t * 1.4 + i * 0.25) % 1.0;
            double angle = i * GOLDEN + seed;
            Vec3 at = new Vec3(Math.cos(angle) * half, 0.2 + cycle * tall * 0.9, Math.sin(angle) * half);
            card(p, flame, at, right, up, 0.04, 0.04, EMBER, seed + 30 + i, CORE, fade * (float) Math.sin(Math.PI * cycle));
        }
    }
}
