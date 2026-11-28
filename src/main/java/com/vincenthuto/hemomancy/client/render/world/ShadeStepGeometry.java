package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.TenebrisMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The shade step, Tenebris's school movement (blood moveset, stage 3): the body's shade drains into the ground where it
 * stood, runs low along the line as one broad ink ribbon with a dark underside and a bulge travelling with its head,
 * puffing where it crosses dark ground, splits round any body it passed and closes behind it with a faint cut on that
 * body's shade, and at the landing spreads into a pool the body is drawn up out of, two ribbons climbing the legs. Then
 * it frays. Everything is ink on the Umbra material; points are offsets from the origin's feet (the cue's {@code from}),
 * the landing at {@code to}. Phases ({@link ShadeStepRules}): sink 0 to 3, run 1 to 5 (the tail 3 to 7), rise 3 to 7,
 * fray 7 to 14. Onlookers see it from the burst every tracker gets. In first person the run is drawn only beyond three
 * blocks of the eyes and the rise skips the legs.
 */
final class ShadeStepGeometry {
    private static final int INK = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Umbra shapes: the ink ribbon, the liquid void, the violet-cored cut. */
    private static final int INK_LINE = RIBBON, VOID = POOL, CUT = SLASH;
    private static final int RUN_SAMPLES = 18, LEG_SAMPLES = 6;
    /** The run's half-width, and the bulge that travels with its head. */
    private static final double RUN_WIDTH = 0.5, BULGE = 0.45, BULGE_SPREAD = 0.12;
    /** How far round a passed body the run splits. */
    private static final double SPLIT_HALF = 0.55, SPLIT_OUT = 0.5;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** The bodies each step's line passed, as offsets from its origin, found once on the cue's first frames. */
    private static final Map<ManipulationVisualPacket, List<Vec3>> PASSED = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<ManipulationVisualPacket, List<Vec3>> eldest) {
            return size() > 16;
        }
    };

    private ShadeStepGeometry() {}

    static boolean handles(Form form) {
        return form == Form.SHADE_STEP;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha, long born) {
        if (alpha <= 0 || age >= ShadeStepRules.FRAY_END) return;
        Vec3 span = packet.to().subtract(packet.from());
        Vec3 flat = new Vec3(span.x, 0, span.z);
        flat = flat.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 across = new Vec3(-flat.z, 0, flat.x);
        int side = ShadeStepRules.side(packet.count());
        int seed = Math.floorMod(CueSeed.of(packet, born), 113);
        Player caster = caster(packet);
        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = caster != null && caster == mc.player && mc.options.getCameraType().isFirstPerson();
        // The caster's pose rises with the look; stamped from the cue's birth, so every viewer poses it alike.
        if (caster != null && age < ShadeStepRules.RISE_END) TenebrisMovesetPoseState.stepped(caster.getId(), time - age);
        double fray = ShadeStepRules.fray(age);
        List<Vec3> passed = ShadeStepRules.crossed(packet.count()) ? passed(packet, caster, age) : List.of();

        sink(p, v, eye, right, up, time, age, alpha, seed);
        run(packet, p, v, eye, right, up, time, age, alpha, seed, span, across, side, passed, firstPerson);
        rise(p, v, eye, right, up, time, age, alpha, seed, span, flat, across, firstPerson);
        // Fray: the last of the ink drifts up off the landing.
        if (fray > 0)
            for (int i = 0; i < 4; i++) {
                Vec3 at = span.add(UP.scale(0.3 + fray * (1.0 + 0.25 * i))).add(across.scale((i - 1.5) * 0.22));
                double size = 0.2 + 0.2 * fray;
                card(p, v, at, right, up, size, size * 1.25, UMBRA_WISP, seed + 90 + i, INK, alpha * (float) (0.5 * (1 - fray)));
            }
    }

    /** 1. The sink: the body's shade drains into a dark pool at the origin in three ticks, and the pool shrinks. */
    private static void sink(PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time, float age, float alpha,
            int seed) {
        double drain = ShadeStepRules.sink(age);
        double pool = 0.6 * HemoEasing.smoothstep(age / 1.5) * (1 - HemoEasing.smoothstep((age - ShadeStepRules.SINK_END) / 5.0));
        if (pool > 0.02) {
            ground(p, v, UP.scale(0.03), pool, VOID, seed, INK, alpha * 0.9f);
            // Shade swirls in across the floor toward the pool's heart.
            for (int i = 0; i < 4; i++) {
                double a = i * Math.PI / 2 + seed + time * 0.06;
                double reach = pool * (0.95 - 0.5 * drain);
                ground(p, v, new Vec3(Math.cos(a) * reach, 0.04 + i * 0.002, Math.sin(a) * reach), 0.22 * pool, UMBRA_WISP, seed + 1 + i,
                        INK, alpha * 0.6f);
            }
            card(p, v, UP.scale(0.14), right, up, 0.2 * pool / 0.6, 0.14 * pool / 0.6, UMBRA_FOCUS, seed + 5, INK, alpha);
        }
        // The body's shade, a column sinking into it.
        if (drain < 0.99)
            for (int i = 0; i < 5; i++) {
                double h = (0.2 + 0.36 * i) * (1 - drain);
                double width = 0.32 * (1 - 0.4 * drain);
                card(p, v, UP.scale(h), right, up, width, 0.26, UMBRA_WISP, seed + 10 + i, INK, alpha * 0.7f * (float) (1 - drain));
            }
    }

    /** 2 and 3. The run along the line, split round any body it passed, with puffs over dark ground and a cut on each body. */
    private static void run(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha, int seed, Vec3 span, Vec3 across, int side, List<Vec3> passed, boolean firstPerson) {
        double head = ShadeStepRules.runHead(age), tail = ShadeStepRules.runTail(age);
        double length = span.length();
        if (head <= 0.01 || tail >= 0.99 || length < 1e-3) return;
        double fray = ShadeStepRules.fray(age);
        float a = alpha * (float) (1 - fray);
        double du = SPLIT_HALF / length;
        double[] at = new double[passed.size()];
        for (int i = 0; i < at.length; i++) at[i] = passed.get(i).dot(span) / (length * length);

        // The ribbon, broken where it splits round a body and, in first person, near the eyes.
        List<Vec3> points = new ArrayList<>(RUN_SAMPLES + 1);
        List<Double> widths = new ArrayList<>(RUN_SAMPLES + 1);
        for (int i = 0; i <= RUN_SAMPLES; i++) {
            double u = tail + (head - tail) * i / RUN_SAMPLES;
            Vec3 point = along(span, across, side, u);
            boolean gap = firstPerson && point.distanceTo(eye) < ShadeStepRules.FIRST_PERSON_NEAR;
            for (double body : at) gap |= Math.abs(u - body) < du;
            if (gap) {
                runSegment(p, v, eye, points, widths, seed, a);
                points = new ArrayList<>(RUN_SAMPLES + 1);
                widths = new ArrayList<>(RUN_SAMPLES + 1);
                continue;
            }
            double bulge = BULGE * Math.exp(-Math.pow((u - head + 0.04) / BULGE_SPREAD, 2));
            points.add(point);
            widths.add((RUN_WIDTH + bulge) * (1 + 0.6 * fray));
        }
        runSegment(p, v, eye, points, widths, seed, a);

        // The split: two thinner arms round each passed body, closing behind it, and a faint cut on its shade.
        for (int b = 0; b < at.length; b++) {
            double from = at[b] - du, to = at[b] + du;
            if (head < from || tail > to) continue;
            for (int arm = -1; arm <= 1; arm += 2) {
                List<Vec3> branch = new ArrayList<>(7);
                for (int k = 0; k <= 6; k++) {
                    double w = k / 6.0, u = from + (to - from) * w;
                    if (u > head || u < tail) continue;
                    branch.add(along(span, across, side, u).add(across.scale(arm * SPLIT_OUT * Math.sin(Math.PI * w))));
                }
                ribbonPath(p, v, branch, eye, 0.2, 0.14, INK_LINE, seed + 30 + b * 2 + (arm + 1) / 2, INK, a * 0.85f);
            }
            double passedFor = Math.max(0, head - at[b]) * 4;
            float gash = a * 0.45f * (float) HemoEasing.smoothstep(passedFor);
            if (gash > 0.01f) {
                Vec3 body = passed.get(b).add(UP.scale(1.0));
                Vec3 dir = span.normalize();
                double[] offsets = slashOffsets();
                for (int k = 0; k < offsets.length; k++) {
                    Vec3 shift = UP.scale(offsets[k] * 0.45);
                    ribbon(p, v, body.add(shift).subtract(dir.scale(0.4)), body.add(shift).add(dir.scale(0.4)), eye, 0.07, CUT,
                            seed + 40 + b * 3 + k, INK, gash, 0, 1);
                }
            }
        }

        // Puffs where the run crosses dark ground, rising off it once the head has passed.
        var level = Minecraft.getInstance().level;
        for (int block = 1; block < length; block++) {
            double u = block / length;
            if (u > head || u < tail - 0.15) continue;
            Vec3 point = along(span, across, side, u);
            if (firstPerson && point.distanceTo(eye) < ShadeStepRules.FIRST_PERSON_NEAR) continue;
            if (level != null && !TenebrisShade.dark(level, BlockPos.containing(packet.from().add(point))))
                continue;
            double left = Math.min(1, (head - u) * 3);
            double size = 0.35 + 0.2 * left;
            card(p, v, point.add(UP.scale(0.12 + 0.25 * left)), right, up, size, size * 1.2, UMBRA_WISP, seed + 50 + block, INK,
                    a * 0.6f * (float) (1 - 0.6 * left));
        }
    }

    /** One unbroken stretch of the run: the dark underside, the ink over it, and a violet glint along its top. */
    private static void runSegment(PoseStack p, VertexConsumer v, Vec3 eye, List<Vec3> points, List<Double> widths, int seed, float a) {
        if (points.size() < 2) return;
        double[] top = new double[widths.size()], under = new double[widths.size()];
        List<Vec3> below = new ArrayList<>(points.size()), glint = new ArrayList<>(points.size());
        for (int i = 0; i < top.length; i++) {
            top[i] = widths.get(i);
            under[i] = widths.get(i) * 0.75;
            below.add(points.get(i).add(UP.scale(-0.05)));
            glint.add(points.get(i).add(UP.scale(0.04)));
        }
        ribbonPath(p, v, below, eye, under, VOID, seed + 20, CLOT, a * 0.6f);
        ribbonPath(p, v, points, eye, top, INK_LINE, seed + 21, INK, a * 0.9f);
        ribbonPath(p, v, glint, eye, 0.12, CUT, seed + 22, INK, a * 0.85f);
    }

    /** 4. The rise: the landing's pool spreads and the body is drawn up out of it, two ribbons climbing the legs. */
    private static void rise(PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time, float age, float alpha,
            int seed, Vec3 span, Vec3 flat, Vec3 across, boolean firstPerson) {
        double rise = ShadeStepRules.rise(age), fray = ShadeStepRules.fray(age);
        double spread = HemoEasing.smoothstep((age - ShadeStepRules.RISE_START + 1) / 3.0);
        if (spread <= 0.01) return;
        float a = alpha * (float) (1 - fray);
        double pool = 0.62 * spread * (1 - 0.7 * fray);
        ground(p, v, span.add(UP.scale(0.03)), pool, VOID, seed + 60, INK, a * 0.9f);
        ground(p, v, span.add(UP.scale(0.035)), pool * 1.25, UMBRA_WISP, seed + 61, INK, a * 0.35f);
        // The pool's heart flashes as the body comes up through it.
        float flash = a * (float) Math.max(0, 1 - Math.abs(age - ShadeStepRules.RISE_START - 1) / 2.0);
        if (flash > 0.01f) card(p, v, span.add(UP.scale(0.15)), right, up, 0.3, 0.2, UMBRA_FOCUS, seed + 62, INK, flash);
        if (firstPerson || rise <= 0.01) return;
        double top = 1.0 * rise * (1 + 0.2 * fray);
        for (int leg = 0; leg < 2; leg++) {
            List<Vec3> climb = new ArrayList<>(LEG_SAMPLES + 1);
            for (int k = 0; k <= LEG_SAMPLES; k++) {
                double t = k / (double) LEG_SAMPLES;
                double phi = t * 2.6 + leg * Math.PI + time * 0.1 + seed;
                Vec3 wrap = across.scale(Math.cos(phi) * 0.14).add(flat.scale(Math.sin(phi) * 0.14));
                climb.add(span.add(across.scale(leg == 0 ? -0.12 : 0.12)).add(wrap).add(UP.scale(0.02 + top * t)));
            }
            ribbonPath(p, v, climb, eye, 0.16, 0.07, INK_LINE, seed + 63 + leg, INK, a);
            ribbonPath(p, v, climb, eye, 0.05, 0.02, CUT, seed + 65 + leg, CORE, a * 0.6f);
        }
        for (int i = 0; i < 3; i++) {
            double h = top * (0.3 + 0.3 * i);
            card(p, v, span.add(UP.scale(h)), right, up, 0.3, 0.26, UMBRA_WISP, seed + 70 + i, INK, a * 0.4f);
        }
    }

    /** A point on the run, {@code u} of the way from origin to landing: low over the line, bowed to its seeded side. */
    private static Vec3 along(Vec3 span, Vec3 across, int side, double u) {
        return span.scale(u).add(UP.scale(0.14 + 0.22 * Math.sin(Math.PI * u))).add(across.scale(ShadeStepRules.bow(side, u)));
    }

    /** The player the step landed: whoever stands at the landing on the cue's first frames. */
    private static Player caster(ManipulationVisualPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null) return null;
        Player nearest = null;
        double best = 1.6 * 1.6;
        for (Player player : level.players()) {
            double d = player.position().distanceToSqr(packet.to());
            if (d < best) {
                best = d;
                nearest = player;
            }
        }
        return nearest;
    }

    /**
     * The bodies the step's line passed, as offsets from its origin, nearest first: found once, on the cue's first frames,
     * from the living things on the line other than the caster (the client never knew which the server Obscured).
     */
    private static List<Vec3> passed(ManipulationVisualPacket packet, Player caster, float age) {
        List<Vec3> known = PASSED.get(packet);
        if (known != null) return known;
        var level = Minecraft.getInstance().level;
        if (level == null || age > ShadeStepRules.RUN_END) return List.of();
        Vec3 from = packet.from(), to = packet.to();
        Vec3 line = to.subtract(from);
        double lengthSqr = Math.max(1e-6, line.lengthSqr());
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.5),
                entity -> entity != caster && entity.isAlive() && !entity.isSpectator());
        List<Vec3> found = new ArrayList<>();
        for (LivingEntity body : near.stream().sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(from))).toList()) {
            Vec3 at = body.position().subtract(from);
            double u = at.dot(line) / lengthSqr;
            if (u < 0.05 || u > 0.95) continue;
            Vec3 closest = line.scale(u);
            if (new Vec3(at.x - closest.x, 0, at.z - closest.z).length() > ShadeStepRules.SWEEP_RADIUS + body.getBbWidth() * 0.5) continue;
            found.add(at);
            if (found.size() >= ShadeStepRules.MAX_CROSSED) break;
        }
        List<Vec3> kept = List.copyOf(found);
        PASSED.put(packet, kept);
        return kept;
    }
}
