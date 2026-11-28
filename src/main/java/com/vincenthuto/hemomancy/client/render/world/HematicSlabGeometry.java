package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMovesetLookRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Hematic Slab (blood moveset, stage 3): a standing membrane of the caster's blood, ragged along its top and thicker
 * at its foot, thinning as its pool is spent. Three sinew columns root it into the floor with a vein web beating between
 * them, droplet knots sit where each column drinks from the ground, a struck blow leaves a clot-dark dent that heals over
 * with an overshoot, and a fluid stream with travelling bulges feeds its foot from the head of the caster's Staff.
 *
 * <p>Drawn from the synced slab ({@link HematicSlabEntity}): its phase, facing, pool and last strike, so every client
 * sees it. Timeline in {@link AnimusMovesetLookRules}: it emerges from the floor over the raise, holds on the heartbeat,
 * topples away from the caster over the fall and splashes into drips where it lands; a burst runs the splash alone. In
 * first person the near part of the stream is skipped. Points are world-axis offsets from the slab's foot.
 */
final class HematicSlabGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int COLUMNS = 6, ROWS = 4, STREAM_SAMPLES = 16;
    private static final double RANGE = 96;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** The slab's axes and its topple: {@code across} its width, {@code away} from its caster. */
    private record Frame(Vec3 across, Vec3 away, double thick, double tall, double tilt) {
        /** A point on the slab: {@code u} across, {@code y} up, {@code w} through it (positive away from the caster). */
        Vec3 point(double u, double y, double w) {
            // Toppled about its far foot edge, away from the caster.
            double edge = w - thick / 2;
            double cos = Math.cos(tilt), sin = Math.sin(tilt);
            double outward = edge * cos + y * sin;
            double rise = y * cos - edge * sin;
            return across.scale(u).add(UP.scale(rise)).add(away.scale(outward + thick / 2));
        }
    }

    private HematicSlabGeometry() {}

    /** The manipulation pass's hook, on the Animus material. */
    static void collect(ClientLevel level, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial) {
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof HematicSlabEntity slab) || slab.distanceToSqr(camera) > RANGE * RANGE) continue;
            Vec3 foot = slab.getPosition(partial);
            Vec3 head = null;
            boolean firstPerson = false;
            if (slab.standing() && level.getEntity(slab.ownerId()) instanceof Player caster) {
                head = AnimusStaffAnchor.head(caster, partial);
                Minecraft mc = Minecraft.getInstance();
                firstPerson = caster == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == caster;
            }
            p.pushPose();
            p.translate(foot.x - camera.x, foot.y - camera.y, foot.z - camera.z);
            draw(slab, p, v, camera.subtract(foot), right, up, time, partial, head == null ? null : head.subtract(foot), firstPerson);
            p.popPose();
        }
    }

    private static void draw(HematicSlabEntity slab, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial, Vec3 head, boolean firstPerson) {
        int seed = Math.floorMod(slab.getId() * 37, 113);
        double age = slab.phaseAge() + partial;
        HematicSlabRules.Phase phase = slab.phase();
        double emerge = phase == HematicSlabRules.Phase.RAISE ? AnimusMovesetLookRules.slabEmerge(age) : 1;
        double topple = 0, splash = 0;
        if (phase == HematicSlabRules.Phase.FALL) {
            topple = AnimusMovesetLookRules.slabTopple(age);
            splash = AnimusMovesetLookRules.slabSplash(age - AnimusMovesetLookRules.SLAB_TOPPLE_END);
        } else if (phase == HematicSlabRules.Phase.BURST) {
            splash = AnimusMovesetLookRules.slabSplash(age);
        }
        float body = (float) (1 - splash * 0.9);
        if (body <= 0) return;
        double radians = Math.toRadians(slab.facing());
        Vec3 toward = new Vec3(-Math.sin(radians), 0, Math.cos(radians));
        Vec3 away = toward.scale(-1);
        Vec3 across = new Vec3(-away.z, 0, away.x);
        double thick = HematicSlabRules.THICKNESS * AnimusMovesetLookRules.slabThickness(slab.pool());
        double tall = HematicSlabRules.HEIGHT * emerge;
        Frame f = new Frame(across, away, thick, tall, topple * Math.PI / 2);
        double half = HematicSlabRules.WIDTH / 2;
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        // Splashing, everything drifts down and spreads.
        Vec3 sag = UP.scale(-splash * 0.6);

        // The struck dent: where on the far face, from the tick of the strike, and how deep now.
        int since = slab.sinceStruck();
        double dent = since == Integer.MAX_VALUE ? 0 : AnimusMovesetLookRules.slabDimple(since + partial);
        int strike = slab.tickCount - since;
        double dentU = Math.sin(strike * 1.7 + seed) * half * 0.6;
        double dentY = HematicSlabRules.HEIGHT * (0.35 + 0.35 * ((Math.sin(strike * 0.9) + 1) / 2));

        // 1. Shell: both faces of the membrane, ragged along the top, thicker at the foot, dented where struck.
        double[] tops = new double[COLUMNS + 1];
        for (int c = 0; c <= COLUMNS; c++)
            tops[c] = tall * (0.86 + 0.1 * Math.sin(seed + c * 2.3 + time * 0.1) + 0.04 * pulse);
        for (int side = -1; side <= 1; side += 2) {
            for (int c = 0; c < COLUMNS; c++) {
                double u0 = -half + HematicSlabRules.WIDTH * c / COLUMNS, u1 = -half + HematicSlabRules.WIDTH * (c + 1) / COLUMNS;
                for (int r = 0; r < ROWS; r++) {
                    double t0 = r / (double) ROWS, t1 = (r + 1) / (double) ROWS;
                    Vec3 a = face(f, u0, tops[c] * t0, side, dent, dentU, dentY).add(sag.scale(t0));
                    Vec3 b = face(f, u1, tops[c + 1] * t0, side, dent, dentU, dentY).add(sag.scale(t0));
                    Vec3 cc = face(f, u1, tops[c + 1] * t1, side, dent, dentU, dentY).add(sag.scale(t1));
                    Vec3 d = face(f, u0, tops[c] * t1, side, dent, dentU, dentY).add(sag.scale(t1));
                    // The whole cell filled (the shell shape), so the faces read as one membrane, not stacked bands.
                    surface(p, v, a, b, cc, d, LUX_SHELL, seed + c * 7 + r, TINT, body * 0.28f);
                }
            }
        }
        List<Vec3> rim = new ArrayList<>(COLUMNS + 1);
        for (int c = 0; c <= COLUMNS; c++) rim.add(f.point(-half + HematicSlabRules.WIDTH * c / COLUMNS, tops[c], 0).add(sag));
        ribbonPath(p, v, rim, camera, 0.09 * (1 + splash), RIBBON, seed + 60, TINT, body * 0.45f);
        if (!firstPerson) {
            for (int c = 0; c <= COLUMNS; c += 2) {
                double flicker = 0.85 + 0.25 * Math.sin(time * 0.9 + c * 1.7 + seed);
                double size = 0.2 * flicker * (1 + splash * 0.6);
                card(p, v, rim.get(c).add(UP.scale(0.12 + splash * 0.3)), right, up, size, size * 1.25, WISP, seed + 70 + c,
                        TINT, body * 0.3f);
            }
        }

        // 2. Sinew: three columns rooted into the floor, a vein web beating between them.
        float sinew = body * (0.75f + 0.25f * pulse);
        List<List<Vec3>> sinews = new ArrayList<>(3);
        for (int k = 0; k < 3; k++) {
            double u = (k - 1) * half * 0.66;
            List<Vec3> column = new ArrayList<>(9);
            for (int i = 0; i <= 8; i++) {
                double t = i / 8.0;
                double sway = Math.sin(time * 0.15 + t * 4 + k * 2.1 + seed) * 0.05;
                column.add(f.point(u + sway, -0.15 + (tall * 0.92 + 0.15) * t, 0).add(sag.scale(t)));
            }
            sinews.add(column);
            ribbonPath(p, v, column.subList(0, 4), camera, 0.085 * (1 + splash), 0.065, RIBBON, seed + 80 + k, TINT, sinew);
            ribbonPath(p, v, column.subList(3, 7), camera, 0.065 * (1 + splash), 0.045, RIBBON, seed + 83 + k, TINT, sinew);
            ribbonPath(p, v, column.subList(6, 9), camera, 0.045 * (1 + splash), 0.03, RIBBON, seed + 86 + k, TINT, sinew);
        }
        for (int k = 0; k < 2; k++) {
            for (int level = 1; level <= 4; level++) {
                double t0 = level / 5.0, t1 = (level + 0.5) / 5.0;
                Vec3 from = sinews.get(k).get((int) Math.round(t0 * 8)), to = sinews.get(k + 1).get((int) Math.round(t1 * 8));
                Vec3 mid = from.lerp(to, 0.5).add(UP.scale(Math.sin(time * 0.3 + level + k) * 0.06));
                float beat = (float) Math.pow(Math.max(0, Math.sin(time * 0.6 - level * 0.5 - k)), 4);
                ribbonPath(p, v, List.of(from, mid, to), camera, 0.018, RIBBON, seed + 90 + k * 5 + level, CLOT,
                        body * (0.45f + 0.45f * beat));
            }
        }

        // 3. Knots: droplets where each column drinks from the floor.
        for (int k = 0; k < 3; k++) {
            double size = 0.15 * (1 + 0.25 * pulse) * (1 + splash);
            card(p, v, sinews.get(k).get(0).add(UP.scale(0.12)), right, up, size, size, FOCUS, seed + 100 + k, TINT, body);
        }

        // 4. Business end: the struck dent, clot-dark, with streaks across it as the blow lands.
        if (dent > 0) {
            Vec3 at = f.point(dentU, dentY * emerge, f.thick() / 2 - 0.05 * dent).add(sag);
            double size = 0.32 * dent;
            card(p, v, at, right, up, size * 1.2, size, ANIMUS_FOCUS, seed + 110, CLOT, body);
            card(p, v, at, right, up, size * 0.4, size * 0.4, FOCUS, seed + 111, CORE, body * 0.8f);
            if (since < AnimusMovesetLookRules.SLAB_STRUCK_END) {
                for (double offset : slashOffsets())
                    stream(p, v, at.add(across.scale(-0.4)).add(UP.scale(offset * 0.5)), at.add(across.scale(0.4)).add(UP.scale(offset * 0.5)),
                            camera, 0.035, 0.04, time * 0.2, SLASH, seed + 112, TINT, body * (float) dent);
            }
        }

        // 5. Motion: the feeding stream from the Staff's head to the slab's foot, its bulges travelling down it.
        if (head != null && slab.standing()) {
            Vec3 end = f.point(0, 0.2, -f.thick() / 2);
            double length = head.distanceTo(end);
            List<Vec3> path = new ArrayList<>(STREAM_SAMPLES + 1);
            List<Double> widths = new ArrayList<>(STREAM_SAMPLES + 1);
            for (int i = 0; i <= STREAM_SAMPLES; i++) {
                double t = i / (double) STREAM_SAMPLES;
                if (firstPerson && t < AnimusMovesetLookRules.FIRST_PERSON_SKIP) continue;
                double bulge = Math.pow(Math.max(0, Math.sin((t * 2 - time * 0.08) * Math.PI * 2)), 6);
                path.add(head.lerp(end, t).add(UP.scale(-Math.sin(t * Math.PI) * 0.12 * length / 4)));
                widths.add((0.07 - 0.025 * t) * (1 + 0.7 * bulge) * emerge);
            }
            if (path.size() >= 2) {
                double[] w = widths.stream().mapToDouble(Double::doubleValue).toArray();
                double[] seam = new double[w.length];
                for (int i = 0; i < w.length; i++) seam[i] = w[i] * 0.3;
                ribbonPath(p, v, path, camera, w, RIBBON, seed + 120, TINT, body * 0.9f);
                ribbonPath(p, v, path, camera, seam, RIBBON, seed + 121, CORE, body * 0.7f);
            }
        }

        // The splash: a clot pool spreading where it landed or burst, and drips falling off what is left.
        if (splash > 0) {
            Vec3 pool = phase == HematicSlabRules.Phase.FALL ? away.scale(HematicSlabRules.HEIGHT * 0.5) : Vec3.ZERO;
            double spread = 0.6 + 0.9 * splash;
            ground(p, v, pool.add(UP.scale(0.03)), spread * half * 0.8, POOL, seed + 130, CLOT, (float) (1 - splash) * 0.8f);
            for (int i = 0; i < 8; i++) {
                double u = Math.sin(i * 2.39996 + seed) * half;
                double y = HematicSlabRules.HEIGHT * ((i * 0.37) % 1) * (1 - splash);
                Vec3 drip = f.point(u, y, 0).add(sag).subtract(UP.scale(splash * 0.8 * ((i * 0.53) % 1)));
                card(p, v, drip, right, up, 0.05, 0.08, SLASH, seed + 140 + i, i % 2 == 0 ? TINT : CLOT, (float) (1 - splash));
            }
        }
    }

    /** A point on one face ({@code side} -1 toward the caster, 1 away), thicker at the foot and dented where struck. */
    private static Vec3 face(Frame f, double u, double y, int side, double dent, double dentU, double dentY) {
        double foot = 1.3 - 0.6 * Math.min(1, y / HematicSlabRules.HEIGHT);
        double w = side * f.thick() / 2 * foot;
        if (dent > 0) {
            double du = u - dentU, dy = y - dentY;
            double fall = Math.exp(-(du * du + dy * dy) / 0.35);
            // A blow from beyond the slab pushes the membrane in, toward the caster.
            w -= dent * 0.35 * fall;
        }
        return f.point(u, y, w);
    }
}
