package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Umbral Rend's tear through an Obscured body. The ink already clinging to the victim is drawn tight, three parallel
 * rends rip across it on a seeded diagonal facing the caster, the wounds gape over a void with blood spitting out of
 * them, then the lips fray into rising smoke. Everything is ink on the Umbra material; points are offsets from the
 * victim's middle.
 *
 * <p>The cue attached to a body is the Rend family's seam instead (blood moveset, stage 3): a dark stitched seam on the
 * body facing the caster, its cross-stitches pulled in one by one, and a sagging thread of ink run from it back toward
 * the caster's hand, a knot of dark travelling down it. Its points are offsets from the body's feet.
 */
final class UmbralRendGeometry {
    private static final int INK = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int SAMPLES = 10, THREAD_SAMPLES = 8;
    /** The seam's thread stops this far short of the caster's hand, so it never crosses their own view. */
    private static final double THREAD_SHORT = 0.8;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private UmbralRendGeometry() {}

    static boolean handles(Form form) {
        return form == Form.UMBRAL_REND;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        if (alpha <= 0) return;
        if (packet.entityId() >= 0) {
            stitch(packet, p, v, camera, right, up, time, age, alpha);
            return;
        }
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        double r = Math.max(0.5, packet.radius());
        Vec3 toward = packet.to().subtract(packet.from());
        toward = new Vec3(toward.x, 0, toward.z);
        toward = toward.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : toward.normalize();
        Vec3 side = toward.cross(UP).normalize();
        double slant = UmbralRendRules.slant(packet.count());
        Vec3 along = side.scale(Math.cos(slant)).add(UP.scale(Math.sin(slant)));
        Vec3 across = side.scale(-Math.sin(slant)).add(UP.scale(Math.cos(slant)));
        double gather = UmbralRendRules.gather(age), gape = UmbralRendRules.gape(age), fray = UmbralRendRules.fray(age);
        float a = alpha * (float) (1 - fray * 0.9);
        double[] offsets = slashOffsets();

        // 1. Gather: the shadow already on the body is pulled taut toward it before the tear.
        float drawIn = alpha * (float) (1 - HemoEasing.smoothstep((age - UmbralRendRules.REND_END) / 2.0));
        if (drawIn > 0.002)
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3 + seed;
                Vec3 rim = side.scale(Math.cos(angle) * 1.4 * r).add(UP.scale(Math.sin(angle) * 1.4 * r)).add(toward.scale(-0.2 * r));
                Vec3 tip = rim.scale(1 - 0.75 * gather);
                Vec3 mid = rim.lerp(tip, 0.5).add(toward.scale(0.15 * r * Math.sin(time * 0.4 + i)));
                ribbonPath(p, v, List.of(rim, mid, tip), camera, 0.06 * r, 0.012 * r, RIBBON, seed + i, INK, drawIn * 0.8f);
                double wisp = 0.22 * r * (1 - gather * 0.6);
                card(p, v, rim, right, up, wisp, wisp * 1.2, WISP, seed + 10 + i, INK, drawIn * 0.45f);
            }

        // 2. The void behind the wounds, opening as they gape.
        if (gape > 0.02)
            card(p, v, toward.scale(-0.05 * r), right, up, 0.55 * r * gape, 0.6 * r * gape, POOL, seed + 20, INK, a * 0.85f);

        // 3. The rends: an ink lip, a violet cut and a thin line of blood, torn across in sequence.
        for (int claw = 0; claw < 3; claw++) {
            double tear = UmbralRendRules.tear(age, claw);
            if (tear <= 0.01) continue;
            Vec3 start = across.scale(offsets[claw] * r * 0.8).subtract(along.scale(0.75 * r));
            List<Vec3> path = new ArrayList<>(SAMPLES + 1);
            for (int i = 0; i <= SAMPLES; i++) {
                double t = tear * i / SAMPLES;
                // Rends bow toward the caster at their middle, as if dragged out of the body.
                double bow = Math.sin(t / Math.max(0.01, tear) * Math.PI) * 0.12 * r;
                path.add(start.add(along.scale(1.5 * r * t)).add(toward.scale(bow)).add(UP.scale(fray * 0.4 * r * t)));
            }
            double flicker = 0.85 + 0.2 * Math.sin(time * 0.9 + claw * 1.7 + seed);
            double lip = 0.075 * r * flicker * (1 + fray * 0.9);
            ribbonPath(p, v, path, camera, lip * 0.5, lip, RIBBON, seed + 30 + claw, INK, a);
            ribbonPath(p, v, path, camera, 0.035 * r * (1 + gape * 0.8), 0.02 * r, SLASH, seed + 33 + claw, INK, a);
            if (gape > 0.05) {
                int from = SAMPLES / 6, to = SAMPLES - SAMPLES / 6;
                ribbonPath(p, v, path.subList(from, to + 1), camera, 0.014 * r * (1 + gape), RIBBON, seed + 36 + claw, CLOT, a);
            }
            if (tear < 1) card(p, v, path.getLast(), right, up, 0.13 * r, 0.13 * r, FOCUS, seed + 39 + claw, CORE, a);
        }

        // 4. Blood spits out of the open wounds toward the caster.
        if (gape > 0.05 && fray < 0.8)
            for (int claw = 0; claw < 3; claw++)
                for (int i = 0; i < 2; i++) {
                    Vec3 wound = across.scale(offsets[claw] * r * 0.8).add(along.scale((i - 0.5) * 0.5 * r));
                    Vec3 spray = toward.add(UP.scale(0.3 - 0.5 * i)).add(along.scale(0.2 * (claw - 1))).normalize();
                    stream(p, v, wound, wound.add(spray.scale(0.5 * r * gape)), camera, 0.03 * r, 0.06, time * 0.1 + claw,
                            SLASH, seed + 50 + claw * 2 + i, CLOT, a * (float) (1 - fray));
                }

        // 5. Fray: the torn lips come apart as smoke drifting upward.
        if (fray > 0)
            for (int i = 0; i < 5; i++) {
                double rise = fray * 0.9 * r;
                Vec3 at = across.scale(offsets[i % 3] * r * 0.8).add(along.scale((i - 2) * 0.3 * r)).add(UP.scale(rise));
                double width = 0.18 * r * (1 + fray);
                card(p, v, at, right, up, width, width * 1.3, WISP, seed + 60 + i, INK, alpha * (float) ((1 - fray) * 0.5));
            }
    }

    /**
     * The seam on a stitched body: a vertical seam of ink on the side facing the caster at its chest ({@code radius} up),
     * three cross-stitches pulled in over the first ticks, and a thread back toward the caster's eyes ({@code to}).
     */
    private static void stitch(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        int order = Math.max(1, packet.count());
        int seed = Math.floorMod(packet.entityId() * 17 + order, 113);
        double r = Math.max(0.4, packet.radius());
        Vec3 caster = packet.to().subtract(packet.from());
        Vec3 toward = new Vec3(caster.x, 0, caster.z);
        toward = toward.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : toward.normalize();
        Vec3 side = toward.cross(UP).normalize();
        // Each body's seam leans its own way, by the order it was stitched in.
        double lean = ((order % 3) - 1) * 0.25;
        Vec3 along = UP.scale(Math.cos(lean)).add(side.scale(Math.sin(lean)));
        Vec3 centre = UP.scale(r).add(toward.scale(0.34));
        double in = HemoEasing.smoothstep(age / 4.0);
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6 + seed)), 4);
        double half = 0.36 * r;

        // The seam: drawn down from the top as it is stitched, an ink lip over a line of clot.
        List<Vec3> seam = new ArrayList<>(SAMPLES + 1);
        for (int i = 0; i <= SAMPLES; i++) {
            double t = in * i / SAMPLES;
            seam.add(centre.add(along.scale(half * (1 - 2 * t))).add(side.scale(Math.sin(t * Math.PI * 3 + seed) * 0.02)));
        }
        ribbonPath(p, v, seam, camera, 0.13 * (0.9 + 0.2 * pulse), 0.08, RIBBON, seed, INK, alpha);
        ribbonPath(p, v, seam, camera, 0.05, 0.03, POOL, seed + 1, CLOT, alpha * 0.8f);
        // The cross-stitches, pulled in one by one.
        for (int k = 0; k < 3; k++) {
            double shown = HemoEasing.smoothstep(in * 3 - k);
            if (shown <= 0.01) continue;
            Vec3 at = centre.add(along.scale(half * (0.6 - 0.6 * k)));
            Vec3 a = at.subtract(side.scale(0.13 * shown)).add(along.scale(0.05));
            Vec3 b = at.add(side.scale(0.13 * shown)).subtract(along.scale(0.05));
            ribbon(p, v, a, b, camera, 0.06, SLASH, seed + 2 + k, INK, alpha, 0, 1);
        }
        card(p, v, centre.add(toward.scale(0.03)), right, up, 0.12 * r * (1 + 0.25 * pulse), 0.12 * r * (1 + 0.25 * pulse),
                UMBRA_FOCUS, seed + 5, INK, alpha);

        // The thread back toward the caster's hand, sagging, a knot of dark travelling down it to the seam.
        Vec3 hand = caster.add(0, -0.45, 0);
        Vec3 span = hand.subtract(centre);
        double length = span.length();
        if (length <= THREAD_SHORT + 0.3) return;
        Vec3 end = centre.add(span.scale((length - THREAD_SHORT) / length * in));
        List<Vec3> thread = new ArrayList<>(THREAD_SAMPLES + 1);
        for (int i = 0; i <= THREAD_SAMPLES; i++) {
            double t = i / (double) THREAD_SAMPLES;
            thread.add(centre.lerp(end, t).add(UP.scale(-Math.sin(t * Math.PI) * 0.06 * length * in)));
        }
        ribbonPath(p, v, thread, camera, 0.07, 0.035, RIBBON, seed + 6, INK, alpha * 0.85f);
        // A violet glint along the thread, so it reads across a dark floor.
        ribbonPath(p, v, thread, camera, 0.02, 0.01, SLASH, seed + 8, INK, alpha * 0.6f);
        double travel = 1 - (time * 0.08 + order * 0.17) % 1.0;
        Vec3 knot = thread.get((int) Math.round(travel * THREAD_SAMPLES));
        card(p, v, knot, right, up, 0.16, 0.16, UMBRA_FOCUS, seed + 7, INK, alpha * 0.8f);
    }
}
