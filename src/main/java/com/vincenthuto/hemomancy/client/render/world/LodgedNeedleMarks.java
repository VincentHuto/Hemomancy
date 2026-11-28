package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.render.world.SchoolStateVisuals.Body;
import com.vincenthuto.hemomancy.client.render.world.SchoolStateVisuals.Mark;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronPillar;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedleRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.WeakHashMap;

/**
 * Ferric's lodged needles (blood moveset, stage 3), drawn in a body in place of its bare Lodestone mark: one forged
 * shaft a needle, seated on the upper two thirds of the hide by the body's id and the needle's slot (no arrival
 * direction is synced). Per needle, back to front: a dark clot bead at the wound, the iron shaft, a pale core line down
 * it and a thin run of blood from the wound. A new shaft sinks in with an overshoot; a held one flickers at the tail and
 * quivers when the body is hurt; a spent one ({@code NEEDLE_SPENT}) rips out along its seat and frays into droplets,
 * bent toward a magnetic pillar when one stands beside the body.
 *
 * <p>The shafts are read from the synced count, so they live in the school-state pass in the body's own frame (iron in
 * the solid pass, blood in the Ductilis flow pass, the other buffer {@link FerricDuctilisGeometry#DISCARD}); the rip-out
 * is a cue on the body. {@link #shaft} is the school's one needle body, shared by every Ferric look that shows a needle.
 */
final class LodgedNeedleMarks {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    /** Ductilis shader shapes: the pale running line, the point glow and the blood streak. */
    private static final int LINE = 0, POINT = 3, BLOOD_SHAPE = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** How far out of the hide a sinking shaft starts, and the drawn length and width a body's width gives it. */
    private static final double SINK = 0.35, LENGTH = 1.05, WIDTH = 0.075;
    /** When each body's shafts were first seen, by slot, and how many it carried last frame. Render thread only. */
    private static final WeakHashMap<LivingEntity, Seats> SEATS = new WeakHashMap<>();

    private static final class Seats {
        final double[] born = new double[LodgedNeedleRules.RAISED_CAP];
        int count;
    }

    private LodgedNeedleMarks() {}

    static boolean handles(Form form) {
        return form == Form.NEEDLE_SPENT;
    }

    // ── The shafts at rest, from the synced count ──

    /**
     * Draws {@code needles} shafts in {@code living}, in the body frame the school-state pass set up. Called in both
     * passes; iron draws only into a real {@code iron}, blood only into a real {@code flow}.
     */
    static void draw(PoseStack p, VertexConsumer iron, VertexConsumer flow, LivingEntity living, Mark mark, int needles) {
        Body b = mark.body();
        if (b.camera().lengthSqr() > LodgedNeedleRules.DRAW_RANGE * LodgedNeedleRules.DRAW_RANGE) return;
        int count = Math.min(LodgedNeedleRules.RAISED_CAP, Math.max(0, needles));
        Seats seats = SEATS.computeIfAbsent(living, ignored -> new Seats());
        // Count risen: the new slots sink in from now. Fallen: the spent cue draws the shafts that left.
        for (int slot = seats.count; slot < count; slot++) seats.born[slot] = mark.time();
        seats.count = count;
        float alpha = mark.alpha();
        double hurt = living.hurtTime > 0 ? living.hurtTime / (double) Math.max(1, living.hurtDuration) : 0;
        for (int slot = 0; slot < count; slot++) {
            Seat seat = seat(b, slot);
            double arrived = LodgedNeedleRules.arrive(mark.time() - seats.born[slot]);
            int seed = b.seed() * 31 + slot;
            // The tail flickers on its own seed and quivers when the body is struck.
            double flicker = Math.sin(mark.time() * 0.37 + seed * 1.7) * 0.025;
            double quiver = hurt * Math.sin(mark.time() * 2.6 + slot * 1.9) * 0.16;
            Vec3 axis = bend(seat.axis, seat.across, flicker + quiver);
            double length = b.width() * LENGTH * (0.85 + 0.3 * ((seed * 0.618) % 1.0));
            Vec3 wound = mark.drift(seat.wound, seat.normal, slot);
            Vec3 point = wound.add(axis.scale(-length * 0.32 + SINK * (1 - arrived)));
            if (iron != FerricDuctilisGeometry.DISCARD) shaft(p, iron, point, axis, length, b.width() * WIDTH, seed, alpha);
            if (flow == FerricDuctilisGeometry.DISCARD) continue;
            Vec3 right = b.right(wound);
            // 1. The clot bead at the wound, a little proud of the hide.
            double bead = b.width() * 0.1 * Math.min(1, arrived);
            LuxUmbraGeometry.card(p, flow, wound.add(seat.normal.scale(0.012)), right, UP, bead * 1.3, bead, BLOOD_SHAPE, seed, CLOT,
                    alpha * 0.9f);
            // 3. The pale core line down the shaft's visible length.
            Vec3 tail = point.add(axis.scale(length));
            ribbonPath(p, flow, List.of(wound.add(axis.scale(0.02)), wound.lerp(tail, 0.85)), b.camera(), b.width() * 0.016,
                    LINE, seed + 3, CORE, alpha * 0.75f);
            // 4. A thin run of blood down the hide from the wound.
            double run = b.height() * 0.07 * Math.min(1, arrived) * (1 + 0.15 * Math.sin(mark.time() * 0.6 + seed));
            ribbonPath(p, flow, List.of(wound, wound.add(seat.normal.scale(0.006)).add(0, -run * 0.5, 0),
                    wound.add(seat.normal.scale(0.004)).add(0, -run, 0)), b.camera(), b.width() * 0.03, b.width() * 0.01,
                    BLOOD_SHAPE, seed + 5, BLOOD, alpha * 0.8f);
        }
    }

    // ── A spent shaft ripping out ──

    /**
     * {@code NEEDLE_SPENT} on a body: the shafts in slots {@code count} up to {@code count + radius - 1} rip out along
     * their seats, or toward a pillar standing beside the body, and fray into droplets. The pose is at the body's feet.
     */
    static void spent(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, LivingEntity living, float partial) {
        if (alpha <= 0 || living == null || living.isInvisible()) return;
        if (camera.lengthSqr() > LodgedNeedleRules.DRAW_RANGE * LodgedNeedleRules.DRAW_RANGE) return;
        int first = Math.max(0, packet.count());
        int ripped = Math.min(LodgedNeedleRules.RAISED_CAP - first, Math.max(1, Math.round(packet.radius())));
        float yaw = Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot);
        Vec3 local = camera.yRot(yaw * Mth.DEG_TO_RAD);
        Body b = Body.of(living, local, yaw, partial);
        Vec3 pillar = pillar(living, partial);
        double out = LodgedNeedleRules.spent(age);
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(-yaw));
        for (int i = 0; i < ripped; i++) {
            int slot = first + i;
            Seat seat = seat(b, slot);
            int seed = b.seed() * 31 + slot;
            // Toward the pillar's iron when one draws the body, else straight out along the seat.
            Vec3 away = pillar == null ? seat.axis
                    : seat.axis.lerp(pillar.yRot(yaw * Mth.DEG_TO_RAD).subtract(seat.wound).normalize(), 0.7).normalize();
            double length = b.width() * LENGTH * (0.85 + 0.3 * ((seed * 0.618) % 1.0));
            double travel = out * (0.9 + 0.25 * (slot % 2));
            Vec3 point = seat.wound.add(away.scale(-length * 0.32 + travel)).add(0, -out * out * 0.25, 0);
            // The shaft turns over as it leaves and comes apart through the second half.
            Vec3 axis = bend(away, seat.across, out * (1.4 + 0.3 * slot));
            float formation = (float) (1 - HemoEasing.smoothstep((out - 0.45) / 0.55));
            if (iron != FerricDuctilisGeometry.DISCARD) shaft(p, iron, point, axis, length, b.width() * WIDTH, seed, alpha * formation);
            if (flow == FerricDuctilisGeometry.DISCARD) continue;
            Vec3 cardRight = b.right(seat.wound);
            // The wound opens: a clot bead swells and a thread of blood stretches after the leaving shaft.
            double bead = b.width() * (0.07 + 0.04 * out);
            LuxUmbraGeometry.card(p, flow, seat.wound.add(seat.normal.scale(0.015)), cardRight, UP, bead * 1.3, bead,
                    BLOOD_SHAPE, seed, CLOT, alpha * (float) (1 - out * 0.4));
            if (out < 0.8) ribbonPath(p, flow, List.of(seat.wound, seat.wound.lerp(point, 0.5).add(0, -0.03, 0), point),
                    b.camera(), b.width() * 0.03 * (1 - out), b.width() * 0.01, BLOOD_SHAPE, seed + 7, BLOOD, alpha * (float) (1 - out));
            // The fray: three droplets thrown off the tail, falling.
            for (int d = 0; d < 3; d++) {
                double t = Math.max(0, out - 0.35 - d * 0.08);
                if (t <= 0) continue;
                Vec3 drop = point.add(axis.scale(length * (0.6 + 0.15 * d))).add(seat.across.scale((d - 1) * 0.05))
                        .add(0, 0.12 * t - 0.55 * t * t, 0);
                double size = b.width() * 0.035 * (1 - t * 0.5);
                LuxUmbraGeometry.card(p, flow, drop, cardRight, UP, size, size * 1.5, BLOOD_SHAPE, seed + 11 + d, d == 1 ? CLOT : BLOOD,
                        alpha * (float) (1 - t));
            }
            // A pale flash where the shaft tears free.
            if (age < 3) LuxUmbraGeometry.card(p, flow, seat.wound.add(seat.normal.scale(0.03)), cardRight, UP, b.width() * 0.12,
                    b.width() * 0.12, POINT, seed + 17, CORE, alpha * (1 - age / 3f));
        }
        p.popPose();
    }

    // ── The needle body ──

    /**
     * One forged needle, Ferric's: a square-section shaft from its {@code point} back along {@code axis} (a unit vector,
     * point to tail) for {@code length}, swelling to a bodkin shoulder near the point and squared off at the tail, with
     * two crossed fletching blades. Iron only; a no-op on {@link FerricDuctilisGeometry#DISCARD}.
     */
    static void shaft(PoseStack p, VertexConsumer iron, Vec3 point, Vec3 axis, double length, double width, int seed, float alpha) {
        if (iron == FerricDuctilisGeometry.DISCARD || length < 1e-3 || alpha <= 0.002) return;
        Vec3[] b = basis(axis);
        // Stations from the point: the tip, the bodkin shoulder, the neck behind it and the tail.
        double[] at = {0, 0.16, 0.26, 1};
        double[] radius = {0.0005, width * 1.35, width * 0.8, width};
        Vec3[][] rings = new Vec3[at.length][4];
        for (int s = 0; s < at.length; s++) {
            Vec3 centre = point.add(axis.scale(length * at[s]));
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2 + Math.PI / 4;
                rings[s][k] = centre.add(b[0].scale(Math.cos(a) * radius[s])).add(b[1].scale(Math.sin(a) * radius[s]));
            }
        }
        for (int s = 0; s + 1 < at.length; s++)
            for (int k = 0; k < 4; k++)
                FerricDuctilisGeometry.quad(p, iron, rings[s][k], rings[s + 1][k], rings[s + 1][(k + 1) % 4], rings[s][(k + 1) % 4],
                        0, seed + s * 4 + k, TINT, alpha);
        FerricDuctilisGeometry.quad(p, iron, rings[3][0], rings[3][1], rings[3][2], rings[3][3], 0, seed + 16, TINT, alpha);
        // Fletching: two crossed blades at the tail, swept back.
        Vec3 tail = point.add(axis.scale(length));
        for (int fin = 0; fin < 2; fin++) {
            Vec3 out = b[fin].scale(width * 2.2);
            Vec3 root = tail.subtract(axis.scale(length * 0.22));
            FerricDuctilisGeometry.quad(p, iron, root.subtract(out.scale(0.2)), root.add(out.scale(0.2)), tail.add(out),
                    tail.subtract(out), 0, seed + 20 + fin, TINT, alpha);
        }
    }

    // ── Seats ──

    /** A shaft's seat on the hide in the body's frame: the wound, the hide's outward normal, the shaft's axis and its side. */
    private record Seat(Vec3 wound, Vec3 normal, Vec3 axis, Vec3 across) {}

    private static Seat seat(Body b, int slot) {
        double[] seated = LodgedNeedleRules.seat(b.seed(), slot);
        double zone = b.fourLegged() ? 0.55 + 0.4 * (seated[0] - (1 - LodgedNeedleRules.SHAFT_BAND)) / LodgedNeedleRules.SHAFT_BAND
                : seated[0];
        double angle = seated[1];
        Vec3 wound = b.skin(angle, zone);
        // The hide's outward normal on the body's ellipse, so a shaft on the flank stands off the flank.
        Vec3 normal = new Vec3(Math.cos(angle) / Math.max(0.05, b.flank()), 0, Math.sin(angle) / Math.max(0.05, b.length())).normalize();
        Vec3 across = UP.cross(normal).normalize();
        // Struck from range, a needle leans a little down and out; the seat's tilt turns it about the hide.
        Vec3 axis = normal.scale(Math.cos(seated[2])).add(UP.scale(Math.sin(seated[2]) * 0.6 + 0.12)).normalize();
        return new Seat(wound, normal, axis, across);
    }

    /** {@code axis} turned {@code angle} radians toward {@code across}. */
    private static Vec3 bend(Vec3 axis, Vec3 across, double angle) {
        return axis.scale(Math.cos(angle)).add(across.scale(Math.sin(angle))).normalize();
    }

    /** The nearest magnetic pillar's iron beside {@code living}, as an offset from its feet, or null. */
    private static Vec3 pillar(LivingEntity living, float partial) {
        Vec3 feet = living.getPosition(partial);
        EntityIronPillar nearest = null;
        double best = 2.5 * 2.5;
        for (EntityIronPillar pillar : living.level().getEntitiesOfClass(EntityIronPillar.class, living.getBoundingBox().inflate(2.5),
                EntityIronPillar::isAlive)) {
            double distance = pillar.distanceToSqr(living);
            if (distance < best) {
                best = distance;
                nearest = pillar;
            }
        }
        return nearest == null ? null : nearest.getPosition(partial).add(0, nearest.getBbHeight() * 0.45, 0).subtract(feet);
    }

    /** Two unit vectors perpendicular to {@code axis} and to each other. */
    private static Vec3[] basis(Vec3 axis) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize();
        return new Vec3[] {first, first.cross(a).normalize()};
    }
}
