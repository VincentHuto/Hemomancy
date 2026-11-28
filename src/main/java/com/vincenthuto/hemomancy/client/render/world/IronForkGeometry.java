package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A fork of the Magnetism family's run (blood moveset, stage 3): the needles in a bitten body are the road the run's
 * blades take to the next needled bodies. One of the bitten body's shafts rips out downward along its leg line and
 * sinks into the ground at its feet with an overshoot, leaving a clot bead at the wound (dive, 0 to 3 ticks). Then a
 * narrower, lower trail of the run's blades crawls toward the target's feet, the needle itself riding point first just
 * above the ground at its head; the blades behind it settle back into the ground (crawl, to the end of its life). On
 * reaching its target the shaft drives up into the shins with an overshoot and the fork's last three blades stand and
 * crack (bite, 0 to 5); a fork that lost its target folds its blades down and its shaft frays into droplets (sink, 0
 * to 6). The bitten body is not moved, so nothing is drawn on it but the shaft leaving.
 *
 * <p>Three burst cues: radius 0 launches (from the bitten body's feet to the target's, count the target's id), radius 1
 * bites (from the fork's head to the target), radius 2 sinks (at the fork's head). A launch's crawl stops at the tick its
 * bite or sink arrives. Iron in the solid pass, blood in the Ductilis flow pass.
 */
public final class IronForkGeometry {
    private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    private static final int LINE = 0, POINT = 3, BLOOD_SHAPE = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Blade spacing along the crawl, a blade's rise and settle (ticks), and the run's blade height at full scale. */
    private static final double SPACING = 0.34, RISE = 1.5, SETTLE = 6, BLADE = 0.62;
    private static final double NEEDLE = 0.4, NEEDLE_WIDTH = 0.024;
    /** When each target's fork ended (bit or sank), by the target's id, in game ticks. Render thread only. */
    private static final Map<Integer, Double> ENDED = new HashMap<>();

    private IronForkGeometry() {}

    /** The ended forks are keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        ENDED.clear();
    }

    static boolean handles(Form form) {
        return form == Form.IRON_FORK;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        int stage = Math.round(packet.radius());
        int seed = Math.floorMod(packet.count() * 29 + (int) Math.floor(packet.from().x * 7 + packet.from().z * 3), 113);
        if (stage == 0) crawl(packet, p, iron, flow, camera, right, up, time, age, alpha, seed);
        else {
            ended(packet.count(), time - age, time);
            if (stage == 1) bite(packet, p, iron, flow, camera, right, up, age, alpha, seed);
            else sink(packet, p, iron, flow, camera, right, up, age, alpha, seed);
        }
    }

    // ── Launch: dive and crawl ──

    private static void crawl(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, int seed) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        float partial = (float) (time - Math.floor(time));
        double born = time - age;
        Double end = ENDED.get(packet.count());
        double stop = end != null && end >= born - 0.5 ? end - born : Double.MAX_VALUE;
        Entity target = level.getEntity(packet.count());
        Vec3 goal = (target == null ? packet.to() : target.getPosition(partial)).subtract(packet.from());
        Vec3 flat = goal.multiply(1, 0, 1);
        Vec3 heading = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();

        // 1. Dive: one shaft rips out of the bitten body downward and goes under at its feet.
        double height = bittenHeight(level, packet.from());
        Vec3 wound = UP.scale(height * 0.55).add(heading.scale(0.28));
        Vec3 under = heading.scale(0.32).add(0, -0.08, 0);
        if (age < FerricRunRules.FORK_DIVE_TICKS + 2) {
            double d = HemoEasing.clamp01(age / FerricRunRules.FORK_DIVE_TICKS);
            // Down the leg line, then under with an overshoot, so the point breaks the ground before it settles.
            double sinkIn = d + Math.sin(d * Math.PI) * 0.25;
            Vec3 point = wound.lerp(under, sinkIn);
            Vec3 axis = heading.scale(-0.35).add(UP.scale(1)).normalize();
            LodgedNeedleMarks.shaft(p, iron, point, axis, NEEDLE * (1 - 0.4 * d), NEEDLE_WIDTH, seed, alpha * (float) (1 - d * 0.5));
            if (flow != FerricDuctilisGeometry.DISCARD) {
                ribbonPath(p, flow, List.of(wound, wound.lerp(point, 0.5).add(heading.scale(0.04)), point), camera, 0.035, 0.012,
                        BLOOD_SHAPE, seed + 1, BLOOD, alpha * (float) (1 - d * 0.6));
                LuxUmbraGeometry.card(p, flow, wound, right, up, 0.06, 0.05, BLOOD_SHAPE, seed + 2, CLOT, alpha);
                if (d >= 1) LuxUmbraGeometry.card(p, flow, under.add(0, 0.1, 0), right, up, 0.18 * (1 - (age - 3) / 2), 0.12,
                        POINT, seed + 3, CORE, alpha);
            }
        } else if (flow != FerricDuctilisGeometry.DISCARD) {
            // The clot bead stays at the wound while the crawl runs.
            LuxUmbraGeometry.card(p, flow, wound, right, up, 0.06, 0.05, BLOOD_SHAPE, seed + 2, CLOT,
                    alpha * (float) (1 - HemoEasing.smoothstep((age - 3) / 12.0)));
        }

        // 2. Crawl: blades at 0.55 of the run's, rising behind the needle and settling back, along the ground to the target.
        double crawled = Math.max(0, Math.min(age, stop) - FerricRunRules.FORK_DIVE_TICKS) * FerricRunRules.FORK_SPEED;
        double reach = Math.max(0, flat.length() - FerricRunRules.FORK_BITE_RADIUS);
        double travelled = Math.min(crawled, reach);
        Vec3 start = under.multiply(1, 0, 1);
        double scale = FerricRunRules.FORK_SCALE;
        int stations = (int) Math.floor(travelled / SPACING);
        for (int i = 0; i <= stations; i++) {
            double along = i * SPACING;
            // How long ago the head passed this blade, in ticks.
            double since = (crawled - along) / FerricRunRules.FORK_SPEED + Math.max(0, age - stop);
            double rise = HemoEasing.smoothstep(since / RISE) * (1 - HemoEasing.smoothstep((since - 2) / SETTLE));
            if (rise <= 0.02) continue;
            Vec3 at = start.add(heading.scale(along)).add(0, groundRise(goal, along, flat.length()), 0);
            double lean = (i % 2 == 0 ? 1 : -1) * (0.16 + 0.1 * ((i * 0.37) % 1.0));
            blade(p, iron, at.add(perpendicular(heading).scale(lean * 0.25)), heading, lean, BLADE * scale * rise, 0.07 * scale + 0.03,
                    seed + 10 + i, alpha);
            if (flow != FerricDuctilisGeometry.DISCARD && i > 0) {
                Vec3 back = start.add(heading.scale(along - SPACING)).add(0, groundRise(goal, along - SPACING, flat.length()) + 0.03, 0);
                ribbonPath(p, flow, List.of(back, at.add(0, 0.03, 0)), camera, 0.05 * rise, BLOOD_SHAPE, seed + 40 + i, CLOT,
                        alpha * (float) (0.7 * rise));
            }
        }
        // The needle at the head, point first, riding just above the ground while it crawls.
        boolean crawling = age >= FerricRunRules.FORK_DIVE_TICKS && age < stop && crawled < reach + 0.2;
        if (crawling) {
            Vec3 head = start.add(heading.scale(travelled)).add(0, groundRise(goal, travelled, flat.length()) + 0.16, 0);
            double bob = Math.sin(time * 1.3 + seed) * 0.03;
            LodgedNeedleMarks.shaft(p, iron, head.add(heading.scale(NEEDLE * 0.5)).add(0, bob, 0), heading.scale(-1), NEEDLE, NEEDLE_WIDTH,
                    seed + 60, alpha);
            if (flow != FerricDuctilisGeometry.DISCARD) {
                ribbonPath(p, flow, List.of(head.subtract(heading.scale(0.5)), head), camera, 0.02, 0.008, LINE, seed + 61, CORE,
                        alpha * 0.8f);
                LuxUmbraGeometry.card(p, flow, head.add(heading.scale(NEEDLE * 0.5)), right, up, 0.06, 0.06, POINT, seed + 62, CORE,
                        alpha * 0.7f);
            }
        }
    }

    // ── Bite and sink ──

    /** The fork reached its target: the shaft drives up into the shins and the last three blades stand and crack. */
    private static void bite(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, float age, float alpha, int seed) {
        Vec3 shin = packet.to().subtract(packet.from()).add(0, 0.38, 0);
        Vec3 flat = shin.multiply(1, 0, 1);
        Vec3 heading = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        double t = HemoEasing.clamp01(age / 2.0);
        // Up out of the ground into the shins, overshooting a little.
        double drive = t + Math.sin(t * Math.PI) * 0.18;
        Vec3 point = new Vec3(0, -0.1, 0).lerp(shin, drive);
        Vec3 axis = point.subtract(new Vec3(0, -0.1, 0)).normalize().scale(-1);
        float fade = alpha * (float) (1 - HemoEasing.smoothstep((age - 2.5) / 2.5));
        LodgedNeedleMarks.shaft(p, iron, point, axis, NEEDLE, NEEDLE_WIDTH, seed + 70, fade);
        double crack = HemoEasing.smoothstep((age - 1) / 4.0);
        for (int i = 0; i < 3; i++) {
            Vec3 at = heading.scale(-SPACING * (i + 0.5));
            double rise = HemoEasing.smoothstep(age / 1.2) * (1 - crack * 0.7);
            blade(p, iron, at, heading, (i - 1) * 0.3, BLADE * FerricRunRules.FORK_SCALE * 1.3 * rise, 0.08, seed + 80 + i,
                    alpha * (float) (1 - crack));
        }
        if (flow == FerricDuctilisGeometry.DISCARD) return;
        ribbonPath(p, flow, List.of(new Vec3(0, 0.02, 0), point.lerp(new Vec3(0, 0.02, 0), 0.5), point), camera, 0.05, 0.015,
                BLOOD_SHAPE, seed + 71, BLOOD, fade);
        if (age < 3) LuxUmbraGeometry.card(p, flow, shin, right, up, 0.22 * (1 - age / 3), 0.22 * (1 - age / 3), POINT, seed + 72, CORE, alpha);
        for (int d = 0; d < 3; d++) {
            double own = Math.max(0, age - 1 - d * 0.6);
            if (own <= 0) continue;
            Vec3 drop = shin.add(perpendicular(heading).scale((d - 1) * 0.12)).add(0, 0.1 * own - 0.09 * own * own, 0);
            LuxUmbraGeometry.card(p, flow, drop, right, up, 0.035, 0.05, BLOOD_SHAPE, seed + 73 + d, d == 1 ? CLOT : BLOOD,
                    alpha * (float) Math.max(0, 1 - own / 4));
        }
    }

    /** The fork lost its target: its blades fold down where it stopped and its shaft frays into droplets. */
    private static void sink(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, float age, float alpha, int seed) {
        double t = HemoEasing.smoothstep(age / (double) FerricRunRules.FORK_SINK_TICKS);
        Vec3 heading = new Vec3(Math.cos(seed), 0, Math.sin(seed));
        for (int i = 0; i < 3; i++) {
            Vec3 at = heading.scale(-SPACING * i);
            // Folding over as they go back into the ground.
            blade(p, iron, at.add(0, -0.25 * t, 0), heading, (i - 1) * 0.3 + t * 1.2 * (i % 2 == 0 ? 1 : -1),
                    BLADE * FerricRunRules.FORK_SCALE * (1 - t), 0.07, seed + 90 + i, alpha * (float) (1 - t * 0.6));
        }
        LodgedNeedleMarks.shaft(p, iron, new Vec3(0, 0.16 - 0.2 * t, 0).add(heading.scale(NEEDLE * 0.5)), heading.scale(-1), NEEDLE,
                NEEDLE_WIDTH, seed + 95, alpha * (float) (1 - t));
        if (flow == FerricDuctilisGeometry.DISCARD) return;
        for (int d = 0; d < 4; d++) {
            double own = Math.max(0, age - d * 0.7);
            Vec3 drop = heading.scale(NEEDLE * (0.2 + 0.25 * d)).add(perpendicular(heading).scale((d % 2 == 0 ? 1 : -1) * 0.06))
                    .add(0, 0.16 + 0.05 * own - 0.06 * own * own, 0);
            LuxUmbraGeometry.card(p, flow, drop, right, up, 0.03, 0.045, BLOOD_SHAPE, seed + 96 + d, d % 2 == 0 ? BLOOD : CLOT,
                    alpha * (float) Math.max(0, 1 - own / 5));
        }
    }

    // ── Helpers ──

    /**
     * One of the run's standing blades, at a fork's narrower scale: a forged blade from the ground at {@code at}, leaning
     * {@code lean} radians across the travel.
     */
    private static void blade(PoseStack p, VertexConsumer iron, Vec3 at, Vec3 heading, double lean, double height, double radius,
            int seed, float alpha) {
        if (iron == FerricDuctilisGeometry.DISCARD || height < 0.03 || alpha <= 0.002) return;
        p.pushPose();
        p.translate(at.x, at.y - 0.05, at.z);
        p.mulPose(Axis.YP.rotation((float) -Math.atan2(heading.z, heading.x)));
        p.mulPose(Axis.XP.rotation((float) lean));
        p.mulPose(Axis.ZP.rotation((float) (-0.18 - 0.1 * ((seed * 0.53) % 1.0))));
        FerricDuctilisGeometry.spike(p, iron, height, radius, seed, alpha);
        p.popPose();
    }

    /** Records that the fork toward {@code target} ended at {@code at}, and forgets old ends. */
    private static void ended(int target, double at, double now) {
        Double had = ENDED.get(target);
        if (had == null || Math.abs(had - at) > 0.5) ENDED.put(target, at);
        if (ENDED.size() > 32) ENDED.values().removeIf(old -> now - old > 40 || now < old - 1);
    }

    /** The ground's rise under a point {@code along} the way to a target {@code distance} off, read as a straight slope. */
    private static double groundRise(Vec3 goal, double along, double distance) {
        return distance < 1e-3 ? 0 : goal.y * HemoEasing.clamp01(along / distance);
    }

    /** The height of the body bitten at {@code feet}, or a body's height when none stands there now. */
    private static double bittenHeight(net.minecraft.client.multiplayer.ClientLevel level, Vec3 feet) {
        double best = 1.8, closest = 1.0;
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(1.0, 0.5, 1.0))) {
            double distance = body.position().distanceToSqr(feet);
            if (distance < closest) {
                closest = distance;
                best = body.getBbHeight();
            }
        }
        return best;
    }

    private static Vec3 perpendicular(Vec3 heading) {
        return new Vec3(-heading.z, 0, heading.x);
    }
}
