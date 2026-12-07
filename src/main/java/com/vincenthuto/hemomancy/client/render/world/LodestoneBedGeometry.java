package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Ferric blood woken (ground blood, stage 3): a turned pool stood up as a bed of iron filings, and its two short cues.
 * Not flame and not flesh: the blood has gone to iron grains that stand on end along the field of a lodestone at the
 * pool's heart, as filings round a magnet do.
 * <ol>
 * <li>the lodestone: a knot of dark blood-iron plates at the middle, wet;</li>
 * <li>the filings: needles of iron on a sunflower over the footprint (only where the surface holds blood), upright at the
 * heart and leaning out along the field toward the rim, shivering as the field breathes;</li>
 * <li>the field lines under them: blood drawn into channels running out from the heart, and a few burrs, spiked grains,
 * lying ready among them.</li>
 * </ol>
 * Iron goes to the solid pass ({@link #poolIron}), blood to the Ferric flow pass ({@link #pool}). The turn's cue throws
 * the filings up out of the pool in a fountain that falls back standing; a body a burr lodges in gets a spiked grain
 * flicked up out of the bed into its shin.
 */
final class LodestoneBedGeometry {
    private static final int CORE = 0xFFD2C4, BLOOD = FerricDuctilisGeometry.BLOOD, NERVE = FerricDuctilisGeometry.NERVE;
    private static final double GOLDEN = 2.39996;
    /** Filings a square block of surface, and the most one pool draws. */
    private static final double FILINGS_PER_BLOCK = 22.0;
    private static final int LEAST_FILINGS = 12, MOST_FILINGS = 110;
    /** Ticks the filings take to stand, and to lie down at the end of the turn. */
    private static final double RISE_TICKS = 6.0, FALL_TICKS = 12.0;
    /** The most a filing at the rim leans out from upright, in radians. */
    private static final double RIM_LEAN = Math.toRadians(62.0);

    private LodestoneBedGeometry() {}

    static boolean handles(Form form) {
        return form == Form.LODESTONE_BED;
    }

    /** How far the bed stands, 0 to 1, at {@code time} for a pool turned until {@code until}. */
    private static double standing(long until, double time) {
        double elapsed = time - (until - FerricWakingRules.FIELD_TICKS);
        double left = until - time;
        return HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, elapsed / RISE_TICKS)))
                * HemoEasing.smoothstep(Math.max(0.0, Math.min(1.0, left / FALL_TICKS)));
    }

    // ── The bed ──

    /** The blood of a turned pool, in the flow pass: field channels from the heart to the rim. */
    static void pool(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, LuxUmbraBatch batch,
            Vec3 eye, Vec3 right, Vec3 up, double time) {
        double stand = standing(pool.turnedUntil(), time);
        if (cells.isEmpty() || radius <= 0.02 || stand <= 0.002) return;
        VertexConsumer flow = batch.vertices(LuxUmbraBatch.Material.DUCTILIS);
        Frame f = new Frame(pool);
        int seed = Math.floorMod(pool.seed(), 113);
        int lines = Math.max(6, Math.min(16, (int) Math.round(radius * 10)));
        for (int i = 0; i < lines; i++) {
            double angle = i * Math.PI * 2 / lines + seed;
            double reach = radius * 0.95;
            if (!f.inside(cells, angle, reach * 0.5)) continue;
            double end = f.inside(cells, angle, reach) ? reach : reach * 0.55;
            FerricDuctilisGeometry.ribbon(p, flow, f.at(angle, 0.12, 0.012), f.at(angle, end, 0.012), 0.05 + 0.02 * Math.min(1, radius),
                    0.06, time, seed + i, eye, BLOOD, (float) stand * 0.85F);
        }
        double breath = 0.5 + 0.5 * Math.sin(time * 0.35 + seed);
        FerricDuctilisGeometry.card(p, flow, f.at(0, 0, 0.18), right, up, 0.35 + 0.25 * Math.min(1, radius), 0.35 + 0.25 * Math.min(1, radius),
                3, seed + 40, NERVE, (float) (stand * (0.18 + 0.12 * breath)));
    }

    /** The iron of a turned pool, in the solid pass: the lodestone at its heart and the filings standing on its field. */
    static void poolIron(BloodPool pool, List<BloodPoolFootprint.Cell> cells, double radius, PoseStack p, VertexConsumer iron,
            Vec3 eye, double time) {
        double stand = standing(pool.turnedUntil(), time);
        if (cells.isEmpty() || radius <= 0.02 || stand <= 0.002) return;
        Frame f = new Frame(pool);
        int seed = Math.floorMod(pool.seed(), 113);
        double size = Math.min(1.0, radius);
        // 1. The lodestone: a knot of plates at the heart, rising out of the blood.
        if (f.inside(cells, 0, 0)) {
            for (int i = 0; i < 3; i++) {
                double angle = i * 2.1 + seed;
                Vec3 at = f.at(angle, 0.06, -0.04 + 0.08 * stand + 0.04 * i);
                double s = (0.16 + 0.1 * size) * (1.0 - 0.2 * i);
                FerricDuctilisGeometry.plate(p, iron, at, s, s * 0.8, s * 0.7, seed + i * 7, 1.0F);
            }
        }
        // 2. The filings: upright at the heart, leaning out along the field to the rim, shivering as it breathes.
        int wanted = (int) Math.round(Math.PI * radius * radius * FILINGS_PER_BLOCK);
        int n = Math.max(LEAST_FILINGS, Math.min(MOST_FILINGS, wanted));
        for (int i = 0; i < n; i++) {
            double rim = Math.sqrt((i + 0.5) / n);
            double r = radius * (0.12 + 0.83 * rim);
            double angle = i * GOLDEN + seed;
            if (!f.inside(cells, angle, r)) continue;
            double shiver = Math.sin(time * 0.9 + i * 1.7 + seed) * 0.08;
            double lean = RIM_LEAN * rim + shiver;
            Vec3 dir = f.normal.scale(Math.cos(lean)).add(f.out(angle).scale(Math.sin(lean)));
            double length = (0.12 + 0.16 * ThermalMotion.random(seed, i) + 0.1 * size * (1.0 - rim)) * stand;
            needle(p, iron, f.at(angle, r, 0.0), dir, length, 0.018 + 0.008 * ThermalMotion.random(seed, i + 90), seed + i);
        }
        // 3. Burrs lying ready among them.
        int burrs = Math.max(2, Math.min(6, (int) Math.round(radius * 3)));
        for (int i = 0; i < burrs; i++) {
            double angle = i * GOLDEN * 1.7 + seed + 1;
            double r = radius * (0.35 + 0.45 * ThermalMotion.random(seed, i + 200));
            if (!f.inside(cells, angle, r)) continue;
            burr(p, iron, f.at(angle, r, 0.06 * stand), 0.09 * stand, time * 0.05 + i, seed + 300 + i);
        }
    }

    // ── The cues ──

    /** The filings standing up as a pool turns, or a burr lodging in a body; points are offsets from the cue's origin. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye, Vec3 right,
            Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (FerricWakingRules.touchCue(packet.count())) lodge(packet, p, iron, flow, eye, right, up, age, alpha);
        else fountain(packet, p, iron, flow, eye, right, up, time, age, alpha);
    }

    /** The turn: a fountain of filings thrown up out of the pool that tumble and fall back, a ring of blood under them. */
    private static void fountain(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        Direction facing = Direction.from3DDataValue(FerricWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        double radius = Math.max(0.3, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.6) / 0.4)));
        // The flash of the field taking hold.
        double flash = Math.max(0.0, 1.0 - age / 5.0);
        if (flash > 0) FerricDuctilisGeometry.card(p, flow, normal.scale(0.2), right, up, radius + 0.5, radius + 0.5, 3, seed, NERVE,
                alpha * (float) flash * 0.6F);
        // Blood drawn out along the field lines as the filings rise from it.
        double draw = HemoEasing.easeOutCubic(Math.min(1.0, age / 6.0));
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI / 5 + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            FerricDuctilisGeometry.ribbon(p, flow, out.scale(0.1).add(normal.scale(0.02)), out.scale(radius * (0.3 + 1.0 * draw)).add(normal.scale(0.02)),
                    0.06, 0.05, time, seed + 10 + i, eye, BLOOD, fade);
        }
        // The fountain: needles thrown up and out, tumbling, falling back to stand.
        for (int i = 0; i < 18; i++) {
            double angle = i * GOLDEN + seed;
            Vec3 out = u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
            double speed = 0.05 + 0.05 * ThermalMotion.random(seed, i);
            double lift = 0.2 + 0.12 * ThermalMotion.random(seed, i + 30);
            double tt = Math.min(age, 14.0);
            Vec3 at = out.scale(speed * tt).add(normal.scale(lift * tt - 0.025 * tt * tt * (facing == Direction.UP ? 1 : 0)))
                    .add(0, facing == Direction.UP ? 0 : -0.02 * tt * tt, 0);
            double spin = tt * 0.6 + i;
            Vec3 dir = normal.scale(Math.cos(spin)).add(out.scale(Math.sin(spin)));
            needle(p, iron, at, dir, 0.22, 0.022, seed + 40 + i);
        }
    }

    /** A burr lodging: a spiked grain flicked up out of the bed into the body's shin, and blood where it bites. */
    private static void lodge(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 eye,
            Vec3 right, Vec3 up, float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = Math.min(1.0, age / life);
        if (t >= 1.0) return;
        double half = Math.max(0.2, packet.radius());
        int seed = Math.floorMod((int) (packet.from().x * 13 + packet.from().z * 29), 113);
        double angle = seed * 0.7;
        Vec3 shin = new Vec3(Math.cos(angle) * half, 0.35, Math.sin(angle) * half);
        Vec3 start = new Vec3(Math.cos(angle) * (half + 0.5), 0.02, Math.sin(angle) * (half + 0.5));
        double fly = HemoEasing.easeOutCubic(Math.min(1.0, age / 3.0));
        Vec3 at = start.lerp(shin, fly).add(0, 0.25 * Math.sin(Math.PI * fly), 0);
        burr(p, iron, at, 0.1, age * 0.8, seed);
        if (fly >= 1.0) {
            double bite = 1.0 - Math.min(1.0, (age - 3.0) / 6.0);
            FerricDuctilisGeometry.card(p, flow, shin, right, up, 0.18 * bite + 0.05, 0.18 * bite + 0.05, 4, seed + 1, BLOOD, alpha * (float) bite);
            FerricDuctilisGeometry.card(p, flow, shin, right, up, 0.12 * bite, 0.12 * bite, 3, seed + 2, NERVE, alpha * (float) bite);
        }
    }

    // ── Pieces ──

    /** An iron needle from {@code root} along {@code dir}: a slim four-sided shaft swelling a third of the way and tapering to a point. */
    static void needle(PoseStack p, VertexConsumer iron, Vec3 root, Vec3 dir, double length, double width, int seed) {
        if (iron == FerricDuctilisGeometry.DISCARD || length <= 0.005) return;
        Vec3 axis = dir.lengthSqr() < 1e-8 ? new Vec3(0, 1, 0) : dir.normalize();
        Vec3 a = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 b = axis.cross(a);
        Vec3 tip = root.add(axis.scale(length));
        Vec3 swell = root.add(axis.scale(length * 0.3));
        Vec3[] ring = {swell.add(a.scale(width)), swell.add(b.scale(width)), swell.subtract(a.scale(width)), swell.subtract(b.scale(width))};
        Vec3 foot = root.subtract(axis.scale(length * 0.05));
        for (int k = 0; k < 4; k++) {
            Vec3 c = ring[k], d = ring[(k + 1) % 4];
            FerricDuctilisGeometry.quad(p, iron, c, d, tip, tip, 0, seed + k, 0xFFFFFF, 1.0F);
            FerricDuctilisGeometry.quad(p, iron, d, c, foot, foot, 0, seed + 4 + k, 0xFFFFFF, 1.0F);
        }
    }

    /** A burr: a grain of iron with six spikes standing out of it, turned by {@code turn}. */
    static void burr(PoseStack p, VertexConsumer iron, Vec3 at, double size, double turn, int seed) {
        if (iron == FerricDuctilisGeometry.DISCARD || size <= 0.005) return;
        Vec3[] axes = {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1)};
        double c = Math.cos(turn), s = Math.sin(turn);
        for (int k = 0; k < 3; k++) {
            Vec3 axis = axes[k];
            Vec3 turned = new Vec3(axis.x * c - axis.z * s, axis.y * c + axis.x * s * 0.5, axis.z * c + axis.x * s).normalize();
            needle(p, iron, at, turned, size, size * 0.28, seed + k * 8);
            needle(p, iron, at, turned.scale(-1), size, size * 0.28, seed + k * 8 + 4);
        }
    }

    /** A pool's plane: its facing, the two ways along it, its centre on the plane and where the footprint holds blood. */
    private static final class Frame {
        final Vec3 normal, u, w, plane;
        final double cu, cv;

        Frame(BloodPool pool) {
            Direction facing = pool.facing();
            normal = Vec3.atLowerCornerOf(facing.getNormal());
            u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
            w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
            cu = BloodPoolFootprint.u(facing, pool.anchor());
            cv = BloodPoolFootprint.v(facing, pool.anchor());
            plane = BloodPoolFootprint.point(pool, cu, cv, 0.0).subtract(pool.anchor());
        }

        Vec3 out(double angle) {
            return u.scale(Math.cos(angle)).add(w.scale(Math.sin(angle)));
        }

        Vec3 at(double angle, double r, double lift) {
            return plane.add(out(angle).scale(r)).add(normal.scale(lift));
        }

        boolean inside(List<BloodPoolFootprint.Cell> cells, double angle, double r) {
            double pu = cu + Math.cos(angle) * r, pv = cv + Math.sin(angle) * r;
            for (BloodPoolFootprint.Cell cell : cells) {
                if (pu >= cell.minU() && pu <= cell.maxU() && pv >= cell.minV() && pv <= cell.maxV()) return true;
            }
            return false;
        }
    }
}
