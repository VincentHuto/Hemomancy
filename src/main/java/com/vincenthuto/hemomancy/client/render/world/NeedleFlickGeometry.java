package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.FerricMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleFlickRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The needle flick, Ferric's school light (blood moveset, stage 3), at the Staff's head. A bead of blood runs up the
 * shaft from the grip hand while three splinters of iron close on the head; the bead hardens there into one
 * square-section flechette (forge, 0 to 2 ticks). The head ticks forward, the ribbon behind the bead breaks and a pale
 * core streak runs off along the look (snap, 2 to 3). The broken ribbon frays upward along the shaft and two clot
 * droplets fall from the head (fray, 3 to 8). The needle in flight is the projectile's own renderer.
 *
 * <p>Body-anchored: points are world-axis offsets from the caster's feet, the grip and head read from the Staff as it is
 * actually held ({@code HeldWeaponPose}) in either view, with an estimate from the cast hand when it was not drawn.
 * Iron is drawn in the solid pass and blood in the Ductilis flow pass; each call discards the other.
 */
final class NeedleFlickGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    private static final int LINE = 0, POINT = 3, BLOOD_SHAPE = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** The forged flechette's length and width, and how far the head ticks forward at the snap. */
    private static final double NEEDLE = 0.5, NEEDLE_WIDTH = 0.034, SNAP_REACH = 0.14;
    private static final int RIBBON_SAMPLES = 9;

    private NeedleFlickGeometry() {}

    static boolean handles(Form form) {
        return form == Form.NEEDLE_FLICK;
    }

    /**
     * {@code grip} and {@code head} are the held Staff's grip and head as offsets from the caster's feet, or null when
     * the Staff was not drawn this frame.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, Vec3 grip, Vec3 head) {
        if (alpha <= 0) return;
        if (packet.entityId() >= 0) FerricMovesetPoseState.flicked(packet.entityId(), time - age);
        double s = frame.scale();
        Vec3 look = frame.look().lengthSqr() < 1e-6 ? frame.forward() : frame.look().normalize();
        if (grip == null) grip = frame.hand();
        if (head == null || head.distanceToSqr(grip) < 0.01) head = grip.add(UP.scale(0.78 * s)).add(look.scale(0.18 * s));
        // In first person the near grip sits at the screen's edge: start the bead a third of the way up the shaft.
        Vec3 from = frame.firstPerson() ? grip.lerp(head, 0.35) : grip;
        int seed = Math.floorMod(packet.entityId() * 31 + (int) Math.floor(time - age), 113);

        double forge = HemoEasing.smoothstep(age / (double) NeedleFlickRules.FORGE_END);
        double snap = HemoEasing.clamp01((age - NeedleFlickRules.FORGE_END) / (double) (NeedleFlickRules.SNAP_END - NeedleFlickRules.FORGE_END));
        double fray = HemoEasing.smoothstep((age - NeedleFlickRules.SNAP_END) / (double) (NeedleFlickRules.FRAY_END - NeedleFlickRules.SNAP_END));
        // The head ticks forward through the snap and settles back with a small overshoot as it frays.
        double tick = snap < 1 ? HemoEasing.easeInOutCubic(snap) : 1 - HemoEasing.smoothstep(fray * 1.6) * 1.15
                + 0.15 * Math.sin(Math.min(1, fray * 1.6) * Math.PI);
        Vec3 crown = head.add(look.scale(SNAP_REACH * s * Math.max(0, tick)));
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);

        // 1. Forge: the iron closes on the head and the flechette hardens there, point along the look.
        if (age < NeedleFlickRules.SNAP_END && iron != FerricDuctilisGeometry.DISCARD) {
            for (int i = 0; i < 3; i++) {
                double a = i * Math.PI * 2 / 3 + seed * 0.4 + age * 0.9;
                double r = 0.16 * s * (1 - forge);
                Vec3 splinter = crown.add(perpendicular(look, a).scale(r)).add(look.scale(-0.04 * s * (1 - forge)));
                if (forge < 0.98) LodgedNeedleMarks.shaft(p, iron, splinter, look.scale(-1), NEEDLE * s * 0.35, NEEDLE_WIDTH * s * 0.7,
                        seed + 40 + i, alpha * (float) (0.4 + 0.6 * (1 - forge)));
            }
            double hardened = HemoEasing.smoothstep((age - 0.6) / 1.4);
            if (hardened > 0) LodgedNeedleMarks.shaft(p, iron, crown.add(look.scale(NEEDLE * s * 0.55)), look.scale(-1),
                    NEEDLE * s * (0.45 + 0.55 * hardened), NEEDLE_WIDTH * s, seed, alpha * (float) hardened);
        }
        if (flow == FerricDuctilisGeometry.DISCARD) return;

        // 2. The bead's ribbon up the shaft: whole while it climbs, broken behind the bead at the snap, then frayed upward.
        double climb = Math.min(1, forge);
        Vec3 bead = from.lerp(crown, climb);
        List<Vec3> path = new ArrayList<>(RIBBON_SAMPLES + 1);
        double broken = snap > 0 ? 0.18 + 0.25 * snap + 0.3 * fray : 0;
        for (int i = 0; i <= RIBBON_SAMPLES; i++) {
            double t = climb * i / (double) RIBBON_SAMPLES;
            if (t > climb - broken * climb) break;
            // The ribbon wraps the shaft a little, so it reads as blood running up the iron, not a beam.
            Vec3 at = from.lerp(crown, t).add(perpendicular(look, t * 7 + seed).scale(0.035 * s * Math.sin(t * Math.PI)))
                    .add(UP.scale(fray * 0.35 * s * t * t));
            path.add(at);
        }
        float body = alpha * (float) (1 - fray * 0.85);
        if (path.size() >= 2) {
            double width = 0.075 * s * (1 + fray * 1.2);
            ribbonPath(p, flow, path, camera, width, width * 0.55, BLOOD_SHAPE, seed + 1, BLOOD, body * (0.75f + 0.25f * pulse));
            ribbonPath(p, flow, path, camera, 0.02 * s, 0.01 * s, LINE, seed + 2, CORE, body * 0.8f);
        }
        // The bead itself, a hot point while it climbs.
        if (snap <= 0) {
            double size = 0.08 * s * (0.7 + 0.3 * forge);
            if (!frame.firstPerson() || climb > 0.4)
                LuxUmbraGeometry.card(p, flow, bead, right, up, size, size, POINT, seed + 3, CORE, alpha);
            LuxUmbraGeometry.card(p, flow, bead, right, up, size * 1.5, size * 1.8, BLOOD_SHAPE, seed + 4, BLOOD, alpha * 0.8f);
        }

        // 3. Snap: a thin pale streak off the head along the look, longest at the snap and gone as it frays.
        if (age >= NeedleFlickRules.FORGE_END && age < NeedleFlickRules.FRAY_END - 2) {
            double reach = (0.6 + 2.4 * HemoEasing.easeOutCubic(snap)) * s;
            float streak = alpha * (float) (1 - HemoEasing.smoothstep((age - NeedleFlickRules.SNAP_END) / 3.0));
            Vec3 tip = crown.add(look.scale(reach));
            ribbonPath(p, flow, List.of(crown, crown.lerp(tip, 0.5), tip), camera, 0.035 * s, 0.006 * s, LINE, seed + 5, CORE, streak);
            ribbonPath(p, flow, List.of(crown, crown.lerp(tip, 0.35)), camera, 0.085 * s, 0.015 * s, BLOOD_SHAPE, seed + 6, BLOOD,
                    streak * 0.6f);
            if (snap < 1) LuxUmbraGeometry.card(p, flow, crown, right, up, 0.15 * s, 0.15 * s, POINT, seed + 7, CORE, alpha);
        }

        // 4. Fray: two clot droplets fall from the head.
        if (age >= NeedleFlickRules.SNAP_END) {
            double t = age - NeedleFlickRules.SNAP_END;
            for (int d = 0; d < 2; d++) {
                double own = Math.max(0, t - d * 1.2);
                if (own <= 0) continue;
                Vec3 drop = head.add(perpendicular(look, seed + d * 2.4).scale(0.05 * s)).add(UP.scale((-0.035 * own * own + 0.02 * own) * s));
                double size = 0.055 * s * (1 - own / 8);
                LuxUmbraGeometry.card(p, flow, drop, right, up, size, size * 1.6, BLOOD_SHAPE, seed + 8 + d, CLOT,
                        alpha * (float) Math.max(0, 1 - own / 5.5));
            }
        }
    }

    /** A unit vector perpendicular to {@code axis}, turned {@code angle} radians about it. */
    private static Vec3 perpendicular(Vec3 axis, double angle) {
        Vec3 a = axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize(), second = first.cross(a).normalize();
        return first.scale(Math.cos(angle)).add(second.scale(Math.sin(angle)));
    }
}
