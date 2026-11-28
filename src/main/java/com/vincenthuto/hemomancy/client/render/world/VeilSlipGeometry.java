package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.TenebrisMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlipRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The slip, Tenebris's school guard (blood moveset, stage 3): the caster's own shade lying loose on the skin, then
 * peeling off in a blow's way. While drawn, a thin, partly clear ink sheath hangs over the shoulders and down the sides
 * and back on six spines under a yoke, its wisps trailing against the motion, with three dark seams down the arms and the
 * spine pulsing on a heartbeat where it lies loose. When a blow is slipped, five broad strips of it, each still rooted on
 * the body's outline, peel their free ends toward the blow; one cut opens through them where the blow passed, a pale core
 * in a violet cut over a void, with a knot of dark at the contact; then the strips fray and drift up, and the sheath is
 * missing on the struck side and creeps back over the recharge. Skin peeling, never a second figure. Everything is ink
 * on the Umbra material; points are world-axis offsets from the wearer's feet.
 *
 * <p>The cue is keyed to the caster and only refreshed when its state changes, so the slip's timeline runs from the frame
 * its count changed ({@link TenebrisMovesetPoseState#slipSeen}), not from the cue's birth. Phases from the slip
 * ({@link VeilSlipRules}): struck 0 to 2, hang 2 to 8, fray 8 to 16, re-form 16 to 60.
 */
final class VeilSlipGeometry {
    private static final int INK = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Umbra shapes: the ink ribbon, the liquid void, the violet-cored cut. */
    private static final int INK_LINE = RIBBON, VOID = POOL, CUT = SLASH;
    /** Where the sheath's spines stand round the torso, degrees from the body's facing: the sides and the back, the chest clear. */
    private static final double[] SPINE_ANGLES = {68, 112, 152, 208, 248, 292};
    /** The yoke runs over the shoulders between these, round the back. */
    private static final double YOKE_FROM = 60, YOKE_TO = 300;
    /** The shed strips: each rooted this many degrees off the blow, at this share of the way from shoulder (0) to hip (1). */
    private static final double[] STRIP_ANGLES = {-48, 22, -12, 40, -30};
    private static final double[] STRIP_HEIGHTS = {0.0, 0.18, 0.45, 0.72, 0.95};
    /** How far round from the gap's edge the sheath fades back in, radians. */
    private static final double GAP_SOFTNESS = 0.4;
    private static final int SPINE_SAMPLES = 7, YOKE_SAMPLES = 14, SEAM_SAMPLES = 5, STRIP_SAMPLES = 7, CUT_SAMPLES = 9;
    /** How far a shed strip's free end peels off toward the blow, blocks at full size. */
    private static final double PEEL_REACH = 0.8;
    /** How far the shed shade and the cut drop in first person, so they show at the bottom edge of the view. */
    private static final double FIRST_PERSON_DROP = 0.2;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private VeilSlipGeometry() {}

    static boolean handles(Form form) {
        return form == Form.VEIL_SLIP;
    }

    /**
     * Whether this cue draws while its caster is hidden: a slipped blow does, because the slip Veils its caster on the
     * tick it sheds, and the Veil hides the body from every viewer. The shed shade and the cut still show where the body
     * was; the sheath and seams, which lie on the body, do not.
     */
    static boolean showsWhileHidden(ManipulationVisualPacket packet) {
        return packet.form() == Form.VEIL_SLIP && packet.count() == VeilSlipRules.CUE_SLIPPED;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha, CasterFrame frame, boolean hidden) {
        if (packet.count() <= 0) return;
        // Stamped before anything is drawn: the pose reads when this state began.
        double since = TenebrisMovesetPoseState.slipSeen(packet.entityId(), packet.count(), time, age);
        if (alpha <= 0) return;
        Torso torso = Torso.of(frame);
        int seed = Math.floorMod(packet.entityId() * 31 + 7, 113);
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6 + seed)), 4);
        boolean slipped = packet.count() == VeilSlipRules.CUE_SLIPPED;
        Vec3 blow = slipped ? blow(packet, frame) : frame.forward();
        double gap = slipped ? VeilSlipRules.gapHalfAngle(since) : 0;
        double grow = slipped ? 1 : VeilSlipRules.raised(since);
        // In first person the sheath and its seams would wall off the view: only the shed shade and the cut show. A hidden
        // body shows no sheath either.
        if (!frame.firstPerson() && !hidden) {
            shell(p, v, eye, right, up, time, alpha, frame, torso, seed, pulse, grow, blow, gap);
            seams(p, v, eye, time, alpha, frame, torso, seed, pulse, grow, blow, gap);
        }
        if (slipped && since < VeilSlipRules.FRAY_END) {
            shed(p, v, eye, right, up, time, since, alpha, frame, torso, seed, blow);
            cut(p, v, eye, right, up, time, since, alpha, frame, torso, seed, blow);
        }
    }

    /** 1. Shell: the yoke over the shoulders and six spines down the sides and back, partly clear, wisps trailing. */
    private static void shell(PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time, float alpha,
            CasterFrame frame, Torso torso, int seed, float pulse, double grow, Vec3 blow, double gap) {
        double s = torso.scale();
        Vec3 trail = trail(frame);
        // The yoke closes first, then the spines run down from it.
        float yoke = alpha * (float) HemoEasing.smoothstep(grow * 2);
        List<Vec3> edge = new ArrayList<>(YOKE_SAMPLES + 1);
        for (int i = 0; i <= YOKE_SAMPLES; i++) {
            double degrees = YOKE_FROM + (YOKE_TO - YOKE_FROM) * i / YOKE_SAMPLES;
            Vec3 dir = torso.around(degrees);
            if (keep(dir, blow, gap) < 0.5) {
                ribbonPath(p, v, edge, eye, 0.18 * s, INK_LINE, seed, INK, yoke * 0.6f);
                edge = new ArrayList<>(YOKE_SAMPLES + 1);
                continue;
            }
            edge.add(torso.outline(dir, 0, 0.02 * s).add(UP.scale(0.05 * s)));
        }
        ribbonPath(p, v, edge, eye, 0.18 * s, INK_LINE, seed, INK, yoke * 0.6f);

        double reach = HemoEasing.smoothstep((grow - 0.3) / 0.7);
        if (reach <= 0.01) return;
        for (int spine = 0; spine < SPINE_ANGLES.length; spine++) {
            Vec3 dir = torso.around(SPINE_ANGLES[spine]);
            float kept = alpha * (float) keep(dir, blow, gap);
            if (kept <= 0.01f) continue;
            double flicker = 0.85 + 0.25 * Math.sin(time * 0.9 + spine * 1.7 + seed);
            List<Vec3> points = new ArrayList<>(SPINE_SAMPLES + 1);
            for (int i = 0; i <= SPINE_SAMPLES; i++) {
                double t = reach * i / SPINE_SAMPLES;
                // Bowed out from the body at its middle, breathing on the heartbeat.
                double out = (0.06 + 0.12 * Math.sin(Math.PI * t) + 0.03 * pulse) * s;
                points.add(torso.outline(dir, t, out));
            }
            ribbonPath(p, v, points, eye, 0.26 * s * flicker, 0.16 * s * flicker, INK_LINE, seed + 1 + spine, INK, kept * 0.6f);
            // A violet glint down the spine on the heartbeat, so the sheath reads against a dark body and a dark night.
            ribbonPath(p, v, points, eye, 0.045 * s, 0.02 * s, CUT, seed + 30 + spine, INK, kept * (0.35f + 0.35f * pulse));
            // Wisps of shade trail against the motion off every other spine.
            if (spine % 2 == 0) {
                for (int w = 0; w < 3; w++) {
                    double t = reach * (0.25 + 0.33 * w);
                    double size = (0.26 - 0.08 * t) * s * flicker;
                    Vec3 at = torso.outline(dir, t, 0.14 * s).add(trail.scale((0.08 + 0.14 * t) * s));
                    card(p, v, at, right, up, size, size * 1.2, UMBRA_WISP, seed + 10 + spine * 3 + w, INK, kept * 0.5f);
                }
            }
        }
    }

    /** 2. Seams: three short dark strands where the sheath lies loose, down both arms and the spine, on a heartbeat. */
    private static void seams(PoseStack p, VertexConsumer v, Vec3 eye, double time, float alpha, CasterFrame frame, Torso torso,
            int seed, float pulse, double grow, Vec3 blow, double gap) {
        double s = torso.scale();
        int side = frame.hand().dot(frame.right()) < -1e-3 ? -1 : 1;
        Vec3 f = frame.forward(), r = frame.right();
        Vec3 mainShoulder = torso.shoulderAt().add(r.scale(side * 0.36 * s));
        Vec3 offShoulder = torso.shoulderAt().add(r.scale(-side * 0.36 * s));
        // The main arm runs to the posed hand; the free arm hangs low and loose behind the hip, as the stance holds it.
        Vec3 mainEnd = mainShoulder.lerp(frame.hand(), 0.62);
        Vec3 offEnd = offShoulder.add(UP.scale(-0.5 * s)).add(r.scale(-side * 0.06 * s)).add(f.scale(-0.1 * s));
        Vec3 backTop = torso.shoulderAt().add(UP.scale(-0.05 * s)).add(f.scale(-0.27 * s));
        Vec3 backEnd = UP.scale(torso.hip()).add(f.scale(-0.22 * s));
        Vec3[][] seams = {{mainShoulder, mainEnd}, {offShoulder, offEnd}, {backTop, backEnd}};
        Vec3[] dirs = {r.scale(side), r.scale(-side), f.scale(-1)};
        float beat = 0.85f + 0.3f * pulse;
        for (int seam = 0; seam < seams.length; seam++) {
            float kept = alpha * (float) keep(dirs[seam], blow, gap);
            if (kept <= 0.01f) continue;
            Vec3 from = seams[seam][0], to = seams[seam][1];
            Vec3 across = LuxUmbraGeometry.facingSide(to.subtract(from).normalize(), eye.subtract(from));
            List<Vec3> line = new ArrayList<>(SEAM_SAMPLES + 1);
            for (int i = 0; i <= SEAM_SAMPLES; i++) {
                double t = grow * i / SEAM_SAMPLES;
                double wave = Math.sin(t * Math.PI * 2 + time * 0.25 + seam * 1.7 + seed) * 0.025 * s;
                line.add(from.lerp(to, t).add(across.scale(wave)).add(dirs[seam].scale(0.13 * s)));
            }
            ribbonPath(p, v, line, eye, 0.13 * s * beat, 0.08 * s * beat, INK_LINE, seed + 20 + seam, CLOT, kept);
            ribbonPath(p, v, line, eye, 0.045 * s, 0.02 * s, CUT, seed + 23 + seam, INK, kept * (0.5f + 0.5f * pulse));
        }
    }

    /** 3. The shed shade: five broad strips, rooted on the body's outline, their free ends peeling toward the blow. */
    private static void shed(PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time, double since,
            float alpha, CasterFrame frame, Torso torso, int seed, Vec3 blow) {
        double s = torso.scale();
        double peel = VeilSlipRules.peel(since), fray = VeilSlipRules.fray(since);
        float a = alpha * (float) (1 - fray);
        if (a <= 0.003f || peel <= 0.01) return;
        // First person: lowered and only the free ends, at the edge of the view on the struck side.
        Vec3 lower = frame.firstPerson() ? UP.scale(-FIRST_PERSON_DROP * s) : Vec3.ZERO;
        for (int strip = 0; strip < STRIP_ANGLES.length; strip++) {
            Vec3 dir = rotate(blow, STRIP_ANGLES[strip]);
            Vec3 root = torso.outline(dir, STRIP_HEIGHTS[strip], 0.02 * s).add(lower);
            Vec3 outward = dir.scale(0.6).add(blow.scale(0.4)).normalize();
            Vec3 across = outward.cross(UP).normalize();
            List<Vec3> path = new ArrayList<>(STRIP_SAMPLES + 1);
            List<Double> widths = new ArrayList<>(STRIP_SAMPLES + 1);
            for (int i = 0; i <= STRIP_SAMPLES; i++) {
                double t = i / (double) STRIP_SAMPLES;
                if (frame.firstPerson() && t < 0.4) continue;
                // It lies down the body, and only the end lifts off it, the more the further out.
                Vec3 lie = UP.scale(-0.42 * s * t * (1 - 0.55 * peel));
                Vec3 lift = outward.scale(PEEL_REACH * s * peel * t * t).add(UP.scale(0.25 * s * peel * t * t));
                Vec3 drift = UP.scale(0.4 * s * fray * t).add(outward.scale(0.15 * s * fray * t));
                Vec3 wave = across.scale(Math.sin(time * 0.9 + strip * 1.7 + t * 3 + seed) * 0.05 * s * t * peel);
                path.add(root.add(lie).add(lift).add(drift).add(wave));
                widths.add((0.24 + 0.14 * Math.sin(Math.PI * t) - 0.08 * t) * s * (1 + 0.8 * fray));
            }
            if (path.size() < 2) continue;
            double[] outer = new double[widths.size()], inner = new double[widths.size()];
            for (int i = 0; i < outer.length; i++) {
                outer[i] = widths.get(i);
                inner[i] = widths.get(i) * 0.5;
            }
            ribbonPath(p, v, path, eye, outer, INK_LINE, seed + 40 + strip, INK, a * 0.85f);
            // The wet underside, where it came away from the skin.
            ribbonPath(p, v, path, eye, inner, VOID, seed + 50 + strip, CLOT, a * 0.55f);
            // A violet edge down each strip, so the five read apart where they cross.
            ribbonPath(p, v, path, eye, 0.05 * s, CUT, seed + 55 + strip, INK, a * 0.75f);
            // The free end frays into shadow.
            double size = (0.22 + 0.3 * fray) * s;
            card(p, v, path.getLast().add(UP.scale(0.1 * s * fray)), right, up, size, size * 1.2, UMBRA_WISP, seed + 60 + strip, INK,
                    a * 0.6f);
        }
    }

    /** 4. The cut through the shed shade where the blow passed, gaping with an overshoot, a knot of dark at the contact. */
    private static void cut(PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time, double since,
            float alpha, CasterFrame frame, Torso torso, int seed, Vec3 blow) {
        double s = torso.scale();
        double open = VeilSlipRules.cut(since);
        if (open <= 0.01) return;
        float a = alpha * (float) (1 - 0.85 * VeilSlipRules.fray(since));
        Vec3 lower = frame.firstPerson() ? UP.scale(-FIRST_PERSON_DROP * s) : Vec3.ZERO;
        Vec3 contact = UP.scale(torso.shoulder() - 0.3 * s).add(lower);
        Vec3 centre = contact.add(blow.scale(0.48 * s));
        Vec3 across = blow.cross(UP).normalize();
        double slant = Math.toRadians(seed % 2 == 0 ? 35 : -35);
        Vec3 along = across.scale(Math.cos(slant)).add(UP.scale(Math.sin(slant)));
        Vec3 parallel = along.cross(blow).normalize();
        double length = 0.95 * s * Math.min(1.15, open);
        double flicker = 0.9 + 0.15 * Math.sin(time * 0.9 + seed);
        // The void the cut opens on.
        card(p, v, centre.subtract(blow.scale(0.04 * s)), right, up, 0.3 * s * open, 0.4 * s * open, VOID, seed + 70, INK, a * 0.7f);
        double[] offsets = slashOffsets();
        for (int k = 0; k < offsets.length; k++) {
            Vec3 shift = parallel.scale(offsets[k] * 0.35 * s);
            List<Vec3> path = new ArrayList<>(CUT_SAMPLES + 1);
            for (int i = 0; i <= CUT_SAMPLES; i++) {
                double t = i / (double) CUT_SAMPLES - 0.5;
                // Bowed toward the blow at its middle, as if the blow had dragged it.
                double bow = Math.cos(t * Math.PI) * 0.08 * s * open;
                path.add(centre.add(shift).add(along.scale(length * t)).add(blow.scale(bow)));
            }
            if (offsets[k] == 0) {
                ribbonPath(p, v, path, eye, 0.18 * s * flicker, 0.08 * s, INK_LINE, seed + 71, INK, a);
                ribbonPath(p, v, path, eye, 0.1 * s * (1 + 0.5 * open), 0.035 * s, CUT, seed + 72, INK, a);
                ribbonPath(p, v, path, eye, 0.04 * s, CUT, seed + 73, CORE, a * 0.9f);
            } else {
                ribbonPath(p, v, path, eye, 0.06 * s, 0.025 * s, CUT, seed + 74 + k, INK, a * 0.45f);
            }
        }
        double knot = (0.2 + 0.1 * open) * s;
        card(p, v, contact.add(blow.scale(0.3 * s)), right, up, knot, knot, UMBRA_FOCUS, seed + 78, INK, a);
    }

    /** Where the blow came from, flat: the cue's {@code to} sits a block above the feet and one toward it. */
    private static Vec3 blow(ManipulationVisualPacket packet, CasterFrame frame) {
        Vec3 d = packet.to().subtract(packet.from()).subtract(0, 1, 0);
        Vec3 flat = new Vec3(d.x, 0, d.z);
        return flat.lengthSqr() < 1e-6 ? frame.forward() : flat.normalize();
    }

    /** Against the motion, or back and up while the wearer stands still. */
    private static Vec3 trail(CasterFrame frame) {
        Vec3 motion = new Vec3(frame.motion().x, 0, frame.motion().z);
        if (motion.lengthSqr() < 1e-4) return UP.scale(0.6).subtract(frame.forward().scale(0.5)).normalize();
        return motion.normalize().scale(-1).add(UP.scale(0.3)).normalize();
    }

    /** How much of the sheath stands at {@code dir}: none inside the spent gap round the blow, fading back in past its edge. */
    private static double keep(Vec3 dir, Vec3 blow, double gap) {
        if (gap <= 1e-3) return 1;
        double angle = Math.acos(Math.max(-1, Math.min(1, dir.dot(blow))));
        return HemoEasing.smoothstep((angle - gap) / GAP_SOFTNESS);
    }

    private static Vec3 rotate(Vec3 flat, double degrees) {
        double a = Math.toRadians(degrees), c = Math.cos(a), sn = Math.sin(a);
        return new Vec3(flat.x * c - flat.z * sn, 0, flat.x * sn + flat.z * c);
    }

    /** The wearer's torso as the sheath sees it: shoulder and hip heights, and the crouch's lean forward at the shoulders. */
    private record Torso(Vec3 forward, Vec3 right, double scale, double shoulder, double hip, Vec3 lean) {
        static Torso of(CasterFrame frame) {
            double s = frame.scale();
            boolean crouch = frame.crouching();
            return new Torso(frame.forward(), frame.right(), s, (crouch ? 1.12 : 1.4) * s, (crouch ? 0.6 : 0.78) * s,
                    frame.forward().scale(crouch ? 0.18 * s : 0));
        }

        /** The flat direction {@code degrees} round from the body's facing toward its right. */
        Vec3 around(double degrees) {
            double a = Math.toRadians(degrees);
            return forward.scale(Math.cos(a)).add(right.scale(Math.sin(a)));
        }

        /** Between the shoulders. */
        Vec3 shoulderAt() {
            return UP.scale(shoulder).add(lean);
        }

        /** A point on the body's outline facing {@code dir}, {@code t} of the way from the shoulders to the hips, {@code out} proud of it. */
        Vec3 outline(Vec3 dir, double t, double out) {
            double y = shoulder + (hip - shoulder) * t;
            double radius = (0.31 - 0.07 * t) * scale + out;
            return UP.scale(y).add(lean.scale(1 - t)).add(dir.scale(radius));
        }
    }
}
