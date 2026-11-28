package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Dead Pledge, Mortem's school guard (blood moveset, stage 3), drawn on the pledger's own body and nowhere else:
 * nothing is drawn on a foe, so Grave Debt's mark stays the only Mortem mark of its kind on an enemy. Back to front:
 * bone-pale necrotic veins spreading over the guarding forearm and onto the chest as it rises, partly clear; a dark
 * knot of clot on the forearm for every two points pledged, beating with the hold; where a blow struck, a knot forms
 * and is drawn to the guard. What is owed sits as knots on the chest with the veins there darkened; each instalment
 * sinks a knot into the chest, and a redeemed knot lifts off the pledger as a drop and streams to the afflicted body
 * that was struck.
 *
 * <ul>
 * <li>{@code PLEDGE} keyed: the raise (0 to 3) and the held guard, knots by its count; a burst of it is a knot forming
 * (0 to 5) where a blow struck, drawn to the pledger.</li>
 * <li>{@code PLEDGE_OWED} keyed: the owed knots on the chest; a burst with count 1 is an instalment sinking in (0 to 8),
 * count 2 a redeemed knot streaming to the struck body (0 to 10).</li>
 * </ul>
 * Body-anchored: points are world-axis offsets from the pledger's feet; the forearm is where
 * {@code MortemMovesetPlayerPose} holds it ({@link MortemMovesetVisualRules#forearm}). In first person the forearm lies
 * across the bottom of the view and the chest is not drawn. Rot on the Mortem flow material, blood on the Animus one.
 */
public final class DeadPledgeGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Mortem's own shapes: a pool laced with pale capillaries (the necrotic veins), and its dark clot. */
    private static final int VEINED = 8, ROT_FOCUS = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int SINK = 1, REDEEM = 2;

    /** Each pledger's last knot count and when it grew, so the newest knot forms in. Render thread only. */
    private record Knots(int count, double grew) {}

    private static final Map<Integer, Knots> KNOTS = new HashMap<>();

    private DeadPledgeGeometry() {}

    /** Every knot count is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        KNOTS.clear();
    }

    static boolean handles(Form form) {
        return form == Form.PLEDGE || form == Form.PLEDGE_OWED;
    }

    /** {@code mainRight} when the pledger's main arm is the right, so the off forearm guards on the left. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, boolean mainRight) {
        if (alpha <= 0) return;
        if (packet.entityId() < 0) {
            if (packet.form() == Form.PLEDGE) knotForming(packet, p, rot, blood, camera, right, up, time, age, alpha);
            else if (packet.count() == REDEEM) redeemed(packet, p, rot, blood, camera, right, up, time, age, alpha);
            else if (packet.count() == SINK) sinking(packet, p, rot, blood, right, up, age, alpha);
            return;
        }
        if (packet.form() == Form.PLEDGE) guard(packet, p, rot, blood, camera, right, up, time, age, alpha, frame, mainRight);
        else if (!frame.firstPerson()) owed(packet, p, rot, blood, camera, right, up, time, alpha, frame);
    }

    /** The held pledge: veins up the guarding forearm and onto the chest, and a knot for every two points pledged. */
    private static void guard(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, boolean mainRight) {
        double s = frame.scale();
        Vec3[] arm = forearm(frame, mainRight);
        // In third person the veins and knots ride the arm's face toward the viewer, not its middle inside the model.
        Vec3 face = frame.firstPerson() ? Vec3.ZERO
                : flatToward(camera.subtract(arm[0].lerp(arm[1], 0.5))).scale(MortemMovesetVisualRules.FOREARM_STANDOFF * s);
        Vec3 elbow = arm[0].add(face), wrist = arm[1].add(face);
        Vec3 sternum = frame.firstPerson() ? null : UP.scale((frame.crouching() ? 0.86 : MortemMovesetVisualRules.STERNUM) * s)
                .add(frame.forward().scale(MortemMovesetVisualRules.STERNUM_AHEAD * s));
        int seed = Math.floorMod(packet.entityId() * 29, 113);
        double raise = MortemMovesetVisualRules.raised(age);
        float beat = (float) MortemMovesetVisualRules.heartbeat(time);
        float clear = frame.firstPerson() ? 0.55f : 1;

        // 1. Veins: pale capillaries laid over the forearm from the wrist up, then a few dark vessels onto the chest.
        int patches = 5;
        for (int i = 0; i < patches; i++) {
            double t = i / (double) (patches - 1);
            if (t > raise * 1.05) break;
            Vec3 at = wrist.lerp(elbow, t).add(UP.scale(0.02 * s));
            double size = (0.17 + 0.035 * Math.sin(seed + i * 1.9)) * s * (frame.firstPerson() ? 0.7 : 1);
            card(p, rot, at, right, up, size, size * 0.8, VEINED, seed + i, TINT, alpha * clear * (0.5f + 0.15f * beat));
        }
        List<Vec3> vessel = new ArrayList<>(6);
        for (int i = 0; i <= 5; i++) {
            double t = Math.min(raise, i / 5.0);
            vessel.add(wrist.lerp(elbow, t).add(perpendicular(elbow.subtract(wrist), seed + i * 1.3).scale(0.035 * s)));
        }
        ribbonPath(p, rot, vessel, camera, 0.04 * s, 0.055 * s, RIBBON, seed + 10, TINT, alpha * clear * 0.9f);
        if (sternum != null && raise > 0.6) {
            double onto = HemoEasing.smoothstep((raise - 0.6) / 0.4);
            for (int branch = 0; branch < 3; branch++) {
                Vec3 end = sternum.add(perpendicular(frame.forward(), seed + branch * 2.1).scale(0.16 * s)).add(UP.scale((branch - 1) * 0.08 * s));
                ribbonPath(p, rot, List.of(elbow, elbow.lerp(sternum, 0.5).add(UP.scale(0.03 * s)), elbow.lerp(end, onto)), camera,
                        0.04 * s, 0.02 * s, RIBBON, seed + 20 + branch, CLOT, alpha * 0.75f);
            }
            card(p, rot, sternum, right, up, 0.2 * s * onto, 0.17 * s * onto, VEINED, seed + 24, TINT, alpha * 0.45f);
        }

        // 2. Knots: one per two points pledged along the forearm, the newest forming in; each beats with the hold.
        int knots = MortemMovesetVisualRules.knotsDrawn(Math.max(1, packet.count()));
        Knots had = KNOTS.get(packet.entityId());
        if (had == null || had.count() != knots) {
            had = new Knots(knots, had == null || knots < had.count() ? time - DeadPledgeRules.KNOT_TICKS : time);
            KNOTS.put(packet.entityId(), had);
        }
        double forming = HemoEasing.smoothstep((time - had.grew()) / DeadPledgeRules.KNOT_TICKS);
        for (int k = 0; k < knots; k++) {
            // Spread over the forearm whatever their number, so each knot stands apart and the tally counts.
            double t = (k + 0.5) / knots;
            Vec3 at = wrist.lerp(elbow, 0.08 + t * 0.84).add(UP.scale(0.05 * s));
            double grown = k == knots - 1 ? forming : 1;
            double size = (0.075 + 0.018 * beat) * s * grown * (frame.firstPerson() ? 0.75 : 1) * raise;
            if (size <= 0.002) continue;
            // A pale rim behind each dark knot, so the tally counts at a glance against skin, cloth or a struck red body.
            card(p, blood, at, right, up, size * 1.45, size * 1.4, FOCUS, seed + 50 + k, CORE, alpha * clear * 0.6f);
            card(p, rot, at, right, up, size * 1.3, size * 1.15, ROT_FOCUS, seed + 30 + k, TINT, alpha * clear);
            card(p, blood, at.add(UP.scale(size * 0.25)), right, up, size * 0.55, size * 0.55, FOCUS, seed + 40 + k, CLOT, alpha * clear);
        }
    }

    /** What is owed: knots on the chest, the veins there darkened, sinking a little with every beat. */
    private static void owed(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float alpha, CasterFrame frame) {
        double s = frame.scale();
        int seed = Math.floorMod(packet.entityId() * 23, 113);
        Vec3 sternum = UP.scale((frame.crouching() ? 0.86 : MortemMovesetVisualRules.STERNUM) * s)
                .add(frame.forward().scale(MortemMovesetVisualRules.STERNUM_AHEAD * s));
        float beat = (float) MortemMovesetVisualRules.heartbeat(time + 2.6);
        for (int branch = 0; branch < 4; branch++) {
            Vec3 out = perpendicular(frame.forward(), seed + branch * 1.6).scale(0.27 * s);
            ribbonPath(p, rot, List.of(sternum, sternum.add(out.scale(0.5)).add(UP.scale(0.02 * s)), sternum.add(out)), camera,
                    0.05 * s, 0.02 * s, RIBBON, seed + branch, CLOT, alpha * 0.85f);
        }
        int knots = MortemMovesetVisualRules.knotsDrawn(packet.count());
        for (int k = 0; k < knots; k++) {
            double angle = k * 2.39996 + seed;
            Vec3 at = sternum.add(perpendicular(frame.forward(), angle).scale(0.1 * s * Math.sqrt(k))).add(frame.forward().scale(0.02 * s));
            double size = (0.095 - 0.006 * k + 0.015 * beat) * s;
            card(p, blood, at, right, up, size * 1.5, size * 1.5, FOCUS, seed + 20 + k, CORE, alpha * 0.5f);
            card(p, rot, at, right, up, size * 1.2, size * 1.2, ROT_FOCUS, seed + 10 + k, TINT, alpha);
            card(p, blood, at, right, up, size * 0.6, size * 0.6, FOCUS, seed + 30 + k, CLOT, alpha);
        }
    }

    /** A blow pledged: the knot forms where it struck and is drawn along a low arc into the pledger. */
    private static void knotForming(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood,
            Vec3 camera, Vec3 right, Vec3 up, double time, float age, float alpha) {
        Vec3 to = packet.to().subtract(packet.from()).add(UP.scale(0.15));
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        double size = (0.12 + 0.04 * Math.sqrt(Math.max(0, packet.radius())));
        double form = HemoEasing.smoothstep(age / 2.0), drawn = HemoEasing.easeInOutCubic(Math.clamp((age - 1.5) / (DeadPledgeRules.KNOT_TICKS - 1.5), 0.0, 1.0));
        float a = alpha * (float) (1 - HemoEasing.smoothstep((age - DeadPledgeRules.KNOT_TICKS) / 2.0));
        if (a <= 0.002f) return;
        Vec3 lift = UP.scale(Math.sin(drawn * Math.PI) * 0.25);
        Vec3 at = to.scale(drawn).add(lift);
        double knot = size * form * (1 - 0.4 * drawn);
        if (drawn > 0.05) ribbonPath(p, rot, List.of(Vec3.ZERO, to.scale(drawn * 0.5).add(lift.scale(0.8)), at), camera, 0.025, 0.05,
                RIBBON, seed, TINT, a * 0.8f);
        card(p, rot, at, right, up, knot * 1.3, knot * 1.15, ROT_FOCUS, seed + 1, TINT, a);
        card(p, blood, at, right, up, knot * 0.6, knot * 0.6, FOCUS, seed + 2, CLOT, a);
        if (age < 2) card(p, blood, Vec3.ZERO, right, up, 0.3 * (1 - age / 2), 0.3 * (1 - age / 2), ANIMUS_FOCUS, seed + 3, CLOT, a);
    }

    /** An instalment falls due: a knot sinks into the chest and a little blood seeps from where it went. */
    private static void sinking(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 right,
            Vec3 up, float age, float alpha) {
        double t = Math.clamp(age / (double) DeadPledgeRules.SINK_TICKS, 0.0, 1.0);
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        Vec3 chest = UP.scale(0.25);
        double size = 0.15 * (1 - HemoEasing.easeInOutCubic(t));
        if (size > 0.002) card(p, rot, chest.add(UP.scale(-0.05 * t)), right, up, size * 1.3, size * 1.2, ROT_FOCUS, seed, CLOT, alpha);
        for (int d = 0; d < 3; d++) {
            double seep = Math.max(0, age - 2 - d);
            if (seep <= 0) continue;
            Vec3 drop = chest.add(perpendicular(UP, seed + d * 2.1).scale(0.08)).add(UP.scale(-0.02 * seep * seep));
            card(p, blood, drop, right, up, 0.06, 0.09, FOCUS, seed + 1 + d, CLOT, alpha * (float) Math.max(0, 1 - seep / 6));
        }
    }

    /** A knot redeemed: it lifts off the pledger as a drop and streams to the afflicted body that was struck. */
    private static void redeemed(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        Vec3 to = packet.to().subtract(packet.from());
        int seed = Math.floorMod(packet.to().hashCode(), 113);
        double lift = HemoEasing.smoothstep(age / 3.0), stream = HemoEasing.easeInOutCubic(Math.clamp((age - 3) / (DeadPledgeRules.REDEEM_TICKS - 4.0), 0.0, 1.0));
        float a = alpha * (float) (1 - HemoEasing.smoothstep((age - DeadPledgeRules.REDEEM_TICKS + 1.5) / 1.5));
        if (a <= 0.002f) return;
        Vec3 risen = UP.scale(0.35 + 0.25 * lift);
        Vec3 peak = risen.lerp(to, 0.5).add(UP.scale(0.4 + 0.1 * to.length()));
        Vec3 at = stream <= 0 ? UP.scale(0.1).lerp(risen, lift) : bezier(risen, peak, to, stream);
        if (stream > 0) {
            List<Vec3> trail = new ArrayList<>(7);
            for (int i = 0; i <= 6; i++) trail.add(bezier(risen, peak, to, Math.max(0, stream - 0.3 + 0.05 * i)));
            ribbonPath(p, blood, trail, camera, 0.015, 0.06, RIBBON, seed, CORE, a * 0.8f);
        }
        card(p, blood, at, right, up, 0.11, 0.14, FOCUS, seed + 1, TINT, a);
        card(p, blood, at, right, up, 0.06, 0.06, ANIMUS_FOCUS, seed + 2, CORE, a * 0.9f);
        // The dark of the knot it was falls away from the drop as it rises.
        if (stream <= 0) card(p, rot, UP.scale(0.1), right, up, 0.13 * (1 - lift), 0.13 * (1 - lift), ROT_FOCUS, seed + 3, TINT, a);
    }

    /** The guarding forearm's elbow and wrist as offsets from the feet, by the pose or across the first-person view. */
    private static Vec3[] forearm(CasterFrame frame, boolean mainRight) {
        double s = frame.scale();
        Vec3 guardSide = frame.right().scale(mainRight ? -1 : 1);
        if (frame.firstPerson()) {
            Vec3 look = frame.look().lengthSqr() < 1e-6 ? frame.forward() : frame.look().normalize();
            Vec3 eye = UP.scale((frame.crouching() ? 1.27 : 1.62) * s);
            Vec3 elbow = eye.add(look.scale(0.55 * s)).add(guardSide.scale(0.36 * s)).add(UP.scale(-0.27 * s));
            Vec3 wrist = eye.add(look.scale(0.65 * s)).add(guardSide.scale(-0.04 * s)).add(UP.scale(-0.2 * s));
            return new Vec3[] { elbow, wrist };
        }
        double[][] arm = MortemMovesetVisualRules.forearm(frame.crouching());
        Vec3 forward = frame.forward();
        Vec3[] points = new Vec3[2];
        for (int i = 0; i < 2; i++)
            points[i] = guardSide.scale(arm[i][0] * s).add(UP.scale(arm[i][1] * s)).add(forward.scale(arm[i][2] * s));
        return points;
    }

    /** {@code v} laid flat and made a unit vector, or nothing when it points straight up or down. */
    private static Vec3 flatToward(Vec3 v) {
        Vec3 flat = new Vec3(v.x, 0, v.z);
        return flat.lengthSqr() < 1e-6 ? Vec3.ZERO : flat.normalize();
    }

    /** A unit vector perpendicular to {@code axis}, turned {@code angle} radians about it. */
    private static Vec3 perpendicular(Vec3 axis, double angle) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize(), second = first.cross(a).normalize();
        return first.scale(Math.cos(angle)).add(second.scale(Math.sin(angle)));
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, double t) {
        double u = 1 - t;
        return a.scale(u * u).add(b.scale(2 * u * t)).add(c.scale(t * t));
    }
}
