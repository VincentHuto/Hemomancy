package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeedVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * The vitric seed, Vitric Combustion's held heavy (blood moveset, stage 3): a bead of glass held at the aim, built of
 * faceted glass lumps round molten threads that coil faster as it charges, a hot core whose beat quickens toward
 * full, and glass spines growing out of it on a Fibonacci spread. While held a sagging molten tether runs to it from
 * the Staff's head; annealed, the tether is cut, the bead dims and its core ticks once every half second. The burst is a
 * pale flash, spines flying out along their axes, and one flame tongue rising off each creature the blast reached (a
 * short flicker when the burn was only chipped). A seed guttered unblown sinks in smoke and crumbling glass. Points are
 * offsets from the cue's origin: the caster's feet for the held and the annealed seed, the point for the burst.
 */
final class VitricSeedGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Flame shader shapes: a drifting puff of smoke, a soft ember glow. */
    private static final int SMOKE = 1, EMBER = 2;
    /** Glass shader shape: the clear pane. */
    private static final int PANE = 0;
    /** Molten shader shape: a soft pool card. */
    private static final int POOL = 0;
    private static final double GOLDEN = 2.39996;

    private VitricSeedGeometry() {}

    static boolean handles(Form form) {
        return form == Form.VITRIC_SEED || form == Form.VITRIC_SEED_ANNEALED || form == Form.VITRIC_SEED_BURST;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten, VertexConsumer glass,
            Vec3 eye, Vec3 right, Vec3 up, Vec3 origin, double time, float age, float alpha, float partial) {
        if (alpha <= 0) return;
        if (packet.form() == Form.VITRIC_SEED_BURST) burst(packet, p, flame, molten, glass, eye, right, up, origin, time, age, alpha);
        else seed(packet, p, flame, molten, glass, eye, right, up, origin, time, age, alpha, partial);
    }

    /** The held or annealed seed at its point, {@code origin} the caster's feet this frame. */
    private static void seed(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten,
            VertexConsumer glass, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin, double time, float age, float alpha, float partial) {
        boolean annealed = VitricSeedVisualRules.annealed(packet.count());
        int pulses = VitricSeedVisualRules.pulses(packet.count());
        double swell = Math.max(0, Math.min(1, packet.radius()));
        double radius = VitricSeedVisualRules.radius(swell, age);
        if (radius <= 0.005) return;
        int seed = Math.floorMod(packet.entityId() * 41, 113);
        Vec3 centre = packet.to().subtract(origin);
        Vec3 toEye = eye.subtract(centre).normalize();
        float dim = annealed ? 0.55f : 1f;
        float body = alpha * dim;

        // 1. Shell: the bead, a faceted lump of glass turning slowly round a smaller one inside it, so it holds a volume and
        // its facets catch the rim light. The glass shader shades by the face's normal, so a camera-facing card would read
        // as a flat square.
        lump(p, glass, centre, radius, seed, time * 0.015, PANE, body * 0.9f);
        lump(p, glass, centre, radius * 0.68, seed + 1, 1.3 - time * 0.022, PANE, body * 0.55f);

        // 2. Sinew: molten threads coiling inside, quicker as the charge climbs.
        double spin = time * (0.08 + 0.14 * swell) * (annealed ? 0.3 : 1);
        for (int thread = 0; thread < 3; thread++) {
            List<Vec3> coil = new ArrayList<>(10);
            for (int i = 0; i < 10; i++) {
                double t = i / 9.0;
                double a = spin + thread * Math.PI * 2 / 3 + t * 5.5;
                double r = radius * 0.55 * Math.sin(t * Math.PI);
                coil.add(centre.add(right.scale(Math.cos(a) * r)).add(up.scale((t - 0.5) * radius * 1.3))
                        .add(toEye.scale(Math.sin(a) * r * 0.6)));
            }
            ribbonPath(p, molten, coil, eye, 0.03 * (0.6 + swell), 0.012, POOL, seed + 10 + thread, TINT, body);
        }

        // 3. Knot: the core, its beat quickening toward full; annealed it only ticks.
        double beat = annealed ? VitricSeedVisualRules.tick(time) : VitricSeedVisualRules.beat(swell, time + seed);
        double core = radius * (0.5 + 0.3 * beat);
        card(p, flame, centre.add(toEye.scale(radius * 0.1)), right, up, core, core, EMBER, seed + 20, CORE,
                alpha * (float) (annealed ? 0.35 + 0.65 * beat : 0.6 + 0.4 * beat));
        // The heat the glass holds, a soft glow round the bead, so the dark glass reads as hot from across a room.
        card(p, flame, centre.add(toEye.scale(-radius * 0.3)), right, up, radius * 1.7, radius * 1.7, EMBER, seed + 21, TINT,
                body * (float) (0.25 + 0.2 * swell));

        // 4. Business end: glass spines out of the bead on a Fibonacci spread, longer with the charge.
        int spines = VitricSeedVisualRules.spines(pulses);
        double length = VitricSeedVisualRules.spineLength(radius, swell);
        for (int i = 0; i < spines; i++) {
            Vec3 dir = fibonacci(i, spines, seed);
            Vec3 base = centre.add(dir.scale(radius * 0.75));
            shard(p, glass, base.add(dir.scale(length * 0.45)), dir, length, seed + 30 + i, body);
        }

        // 5. Motion: the tether from the Staff's head while held, sagging under its own weight; cut on anneal.
        if (!annealed) {
            var level = Minecraft.getInstance().level;
            var caster = level == null ? null : level.getEntity(packet.entityId());
            if (caster instanceof LivingEntity living) {
                Vec3 head = caster instanceof Player player ? CellHandStreams.staffHead(player) : null;
                if (head == null) head = CellHandStreams.palm(living, false, partial);
                Vec3 from = head.subtract(origin);
                Vec3 to = centre.subtract(centre.subtract(from).normalize().scale(radius * 0.9));
                double span = from.distanceTo(to);
                if (span > 0.2) {
                    List<Vec3> tether = new ArrayList<>(13);
                    for (int i = 0; i <= 12; i++) {
                        double t = i / 12.0;
                        double sag = Math.sin(t * Math.PI) * span * VitricSeedVisualRules.SAG;
                        double sway = Math.sin(time * 0.3 + t * 6 + seed) * 0.03 * Math.sin(t * Math.PI);
                        tether.add(from.lerp(to, t).add(0, -sag + sway, 0));
                    }
                    ribbonPath(p, molten, tether, eye, 0.045, 0.03, POOL, seed + 50, TINT, alpha * 0.9f);
                    ribbonPath(p, molten, tether, eye, 0.016, 0.01, POOL, seed + 51, CORE, alpha);
                }
            }
        }
    }

    /** The burst at the seed's point, or the gutter when it was let go unblown. */
    private static void burst(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, VertexConsumer molten,
            VertexConsumer glass, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin, double time, float age, float alpha) {
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        int pulses = VitricSeedVisualRules.burstPulses(packet.count());
        if (VitricSeedVisualRules.guttered(packet.count()) || packet.radius() <= 0) {
            gutter(p, flame, glass, right, up, time, age, alpha, seed, pulses);
            return;
        }
        boolean spent = VitricSeedVisualRules.spent(packet.count());
        double reach = packet.radius();
        double flown = VitricSeedVisualRules.flown(age);
        double fray = VitricSeedVisualRules.frayed(age);
        double flash = VitricSeedVisualRules.flash(age);

        // The flash: a pale blow at the point.
        if (flash > 0) {
            card(p, flame, Vec3.ZERO, right, up, reach * (0.35 + 0.45 * flash), reach * (0.35 + 0.45 * flash), EMBER, seed, CORE,
                    alpha * (float) flash);
            lump(p, glass, Vec3.ZERO, reach * 0.22 * (1 + flash), seed + 1, age * 0.3, PANE, alpha * (float) flash * 0.6f);
        }
        // The spines: flying out along their axes, tumbling, then frayed out of sight.
        int spines = VitricSeedVisualRules.burstSpines(pulses);
        double size = 0.2 + 0.07 * pulses;
        float shown = alpha * (float) (1 - fray);
        if (shown > 0.003f) {
            for (int i = 0; i < spines; i++) {
                Vec3 dir = fibonacci(i, spines, seed);
                double out = 0.15 + reach * (0.55 + 0.45 * ThermalMotion.random(seed, i)) * flown;
                Vec3 at = dir.scale(out).add(0, -0.4 * fray * fray, 0);
                p.pushPose();
                p.translate(at.x, at.y, at.z);
                p.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z));
                p.mulPose(Axis.YP.rotation((float) (age * 0.25 + i)));
                ThermalGeometry.shard(p, glass, size * (1 - 0.4 * fray), seed + 10 + i, shown);
                p.popPose();
                if (age < VitricSeedVisualRules.SPINES_END)
                    ribbonPath(p, molten, List.of(dir.scale(Math.max(0.1, out - 0.6 * flown)), at), eye, 0.04, 0.01, POOL,
                            seed + 40 + i, TINT, shown * 0.7f);
            }
        }
        // A tongue off each creature the blast reached: tall where the burn was cashed, a short flicker where it was chipped.
        var level = Minecraft.getInstance().level;
        if (level != null && age < VitricSeedVisualRules.BURST_END) {
            Vec3 point = packet.from();
            double rise = HemoEasing.smoothstep(Math.min(1, age / 6.0));
            float lick = alpha * (float) (1 - fray);
            int i = 0;
            for (Mob body : level.getEntitiesOfClass(Mob.class, new AABB(point, point).inflate(reach + 1),
                    mob -> mob.isAlive() && mob.getBoundingBox().getCenter().distanceTo(point) <= reach + mob.getBbWidth() * 0.5)) {
                Vec3 root = body.position().add(0, body.getBbHeight() * 0.6, 0).subtract(point);
                double height = (spent ? 0.9 + 0.3 * body.getBbHeight() : 0.35) * rise * (spent ? 1 : 1 - fray);
                ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, new Vec3(0, 0, 0.02), height, time, seed + 60 + i), eye,
                        spent ? 0.2 : 0.1, seed + 60 + i, lick);
                if (++i >= 12) break;
            }
        }
        // Smoke where it was, as it frays.
        if (fray > 0) {
            for (int k = 0; k < 3; k++) {
                Vec3 at = new Vec3(Math.sin(k * 2.2 + seed) * 0.3, 0.2 + fray * (0.5 + 0.25 * k), Math.cos(k * 2.2 + seed) * 0.3);
                card(p, flame, at, right, up, 0.3 + 0.4 * fray, 0.4 + 0.45 * fray, SMOKE, seed + 80 + k, TINT, alpha * (float) (0.4 * fray));
            }
        }
    }

    /** A seed let go unblown: it sinks, its glass crumbling, its core going out in smoke. */
    private static void gutter(PoseStack p, VertexConsumer flame, VertexConsumer glass, Vec3 right, Vec3 up, double time, float age,
            float alpha, int seed, int pulses) {
        double t = Math.min(1, age / 12.0);
        if (t >= 1) return;
        float fade = alpha * (float) (1 - t);
        card(p, flame, new Vec3(0, -0.1 * t, 0), right, up, 0.18 * (1 - t), 0.18 * (1 - t), EMBER, seed, CLOT, fade);
        for (int i = 0; i < 4 + pulses; i++) {
            Vec3 dir = fibonacci(i, 4 + pulses, seed);
            Vec3 at = dir.scale(0.15 + 0.1 * t).add(0, -0.9 * t * t, 0);
            p.pushPose();
            p.translate(at.x, at.y, at.z);
            p.mulPose(Axis.ZP.rotation((float) (i * 1.3 + age * 0.2)));
            ThermalGeometry.shard(p, glass, 0.07, seed + 10 + i, fade);
            p.popPose();
        }
        for (int i = 0; i < 3; i++) {
            Vec3 at = new Vec3(Math.sin(i * 2.4 + seed) * 0.1, 0.1 + t * (0.4 + 0.15 * i), Math.cos(i * 2.4 + seed) * 0.1);
            card(p, flame, at, right, up, 0.15 + 0.2 * t, 0.2 + 0.25 * t, SMOKE, seed + 20 + i, TINT, fade * 0.6f);
        }
    }

    /** A faceted lump of glass at {@code at}, about {@code size} across its middle, turned {@code turn} about the upright. */
    private static void lump(PoseStack p, VertexConsumer glass, Vec3 at, double size, int seed, double turn, int shape, float alpha) {
        if (size <= 0.005 || alpha <= 0.003f) return;
        p.pushPose();
        p.translate(at.x, at.y, at.z);
        p.mulPose(Axis.YP.rotation((float) turn));
        p.mulPose(Axis.XP.rotation((float) (seed * 0.37)));
        ThermalGeometry.chunk(p, glass, size, seed, alpha, shape);
        p.popPose();
    }

    /** A glass spine standing along {@code dir}, its middle at {@code at}. */
    private static void shard(PoseStack p, VertexConsumer glass, Vec3 at, Vec3 dir, double length, int seed, float alpha) {
        if (length <= 0.01) return;
        p.pushPose();
        p.translate(at.x, at.y, at.z);
        p.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) dir.x, (float) dir.y, (float) dir.z));
        p.mulPose(Axis.YP.rotation((float) (seed * 0.7)));
        p.scale(0.55f, 1f, 0.55f);
        ThermalGeometry.shard(p, glass, length * 0.55, seed, alpha);
        p.popPose();
    }

    /** The {@code i}-th of {@code n} directions spread evenly over a sphere, turned by {@code seed}. */
    private static Vec3 fibonacci(int i, int n, int seed) {
        double y = 1 - 2 * (i + 0.5) / n, h = Math.sqrt(Math.max(0, 1 - y * y));
        double a = i * GOLDEN + seed;
        return new Vec3(Math.cos(a) * h, y, Math.sin(a) * h);
    }
}
