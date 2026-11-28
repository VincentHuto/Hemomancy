package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMovesetLookRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The condensed Blood Cloud's feed (blood moveset, stage 3). The cloud itself keeps the {@code CLOUD} form; this draws
 * what feeds it: a thread of blood from the head of the caster's Staff up to the cloud's belly, sagging under its own
 * weight and dripping, thicker with every fed tick; the belly hanging lower and darker toward clot as the rain quickens;
 * and, let go, the thread snapping and dripping away while the cloud bursts, its rain falling twice as thick and its
 * billows thinning to nothing.
 *
 * <p>Drawn from the synced cloud ({@link CloudEntityBlood#condensed}, {@link CloudEntityBlood#condenserId},
 * {@link CloudEntityBlood#fedTicks}, {@link CloudEntityBlood#bursting}), so onlookers see the feed. Timeline in
 * {@link AnimusMovesetLookRules}: the thread grows over the forming, holds, and on release snaps. In first person the
 * near part of the thread is skipped. Points are world-axis offsets from the cloud's centre.
 */
public final class BloodCloudCondenseGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int THREAD_SAMPLES = 18;
    private static final double RANGE = 96;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Where each feeding caster's Staff head was last drawn, by cloud id, so a snapped thread falls from there. */
    private static final Map<Integer, Vec3> LAST_HEAD = new HashMap<>();

    /** Forgets every caster's last Staff head (entity ids are reused in the next world); called on logout. */
    public static void clear() {
        LAST_HEAD.clear();
    }

    private static ClientLevel seen;

    private BloodCloudCondenseGeometry() {}

    /** The manipulation pass's hook, on the Animus material. */
    static void collect(ClientLevel level, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial) {
        if (level != seen) {
            LAST_HEAD.clear();
            seen = level;
        }
        LAST_HEAD.keySet().removeIf(id -> !(level.getEntity(id) instanceof CloudEntityBlood));
        Minecraft mc = Minecraft.getInstance();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof CloudEntityBlood cloud) || !cloud.condensed() || cloud.distanceToSqr(camera) > RANGE * RANGE)
                continue;
            Vec3 centre = cloud.getPosition(partial);
            boolean firstPerson = false;
            Vec3 head = null;
            if (!cloud.bursting() && level.getEntity(cloud.condenserId()) instanceof Player caster) {
                head = AnimusStaffAnchor.head(caster, partial);
                LAST_HEAD.put(cloud.getId(), head);
                firstPerson = caster == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == caster;
            } else {
                head = LAST_HEAD.get(cloud.getId());
            }
            p.pushPose();
            p.translate(centre.x - camera.x, centre.y - camera.y, centre.z - camera.z);
            draw(cloud, p, v, camera.subtract(centre), right, up, time, partial, head == null ? null : head.subtract(centre),
                    firstPerson);
            p.popPose();
        }
    }

    private static void draw(CloudEntityBlood cloud, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial, Vec3 head, boolean firstPerson) {
        int seed = Math.floorMod(cloud.getId() * 43, 113);
        double fed = cloud.fedTicks() + (cloud.bursting() ? 0 : partial);
        double burst = cloud.bursting() ? cloud.burstAge() + partial : 0;
        double radius = cloud.radius();
        double belly = AnimusMovesetLookRules.cloudBelly(fed);
        double left = cloud.bursting() ? AnimusMovesetLookRules.cloudBurstLeft(burst) : 1;
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        Vec3 underside = UP.scale(-0.2 - 0.25 * belly);

        // 1. Shell: the belly hanging lower and darker toward clot as the feed quickens the rain; it thins as it bursts.
        for (int i = 0; i < 6; i++) {
            double a = i * 2.39996 + seed + time * 0.01;
            double d = radius * 0.55 * ((i * 0.37) % 1);
            Vec3 at = underside.add(Math.cos(a) * d, -0.08 * (i % 2), Math.sin(a) * d);
            double size = radius * (0.45 + 0.15 * belly) * (0.85 + 0.15 * Math.sin(time * 0.9 + i * 1.7 + seed));
            card(p, v, at, right, up, size, size * 0.55, WISP, seed + i, CLOT, (float) (left * (0.26 + 0.4 * belly)));
        }
        card(p, v, underside, right, up, radius * 0.35, radius * 0.22, ANIMUS_FOCUS, seed + 6, CLOT,
                (float) (left * (0.25 + 0.35 * belly) * (0.8 + 0.2 * pulse)));

        // The cloudburst: rain twice as thick, falling faster, from billows thinning to nothing.
        if (cloud.bursting()) {
            for (int i = 0; i < 20; i++) {
                double a = i * 2.39996 + seed, d = radius * 0.85 * ((i * 0.37) % 1);
                double cycle = (time * 0.13 + i * 0.17) % 1;
                Vec3 top = underside.add(Math.cos(a) * d, 0, Math.sin(a) * d), drop = top.add(0, -cycle * 3.2, 0);
                ribbonPath(p, v, List.of(drop.add(0, 0.45, 0), drop), camera, 0.006, 0.025, RIBBON, seed + 20 + i, TINT,
                        (float) (0.7 * left) * (float) (1 - cycle * 0.4));
                card(p, v, drop, right, up, 0.03, 0.05, FOCUS, seed + 45 + i, i % 3 == 0 ? CLOT : TINT, (float) (0.8 * left));
            }
            for (int i = 0; i < 5; i++) {
                double a = i * 1.9 + seed;
                Vec3 at = new Vec3(Math.cos(a) * radius * 0.5, 0.15 + burst * 0.02, Math.sin(a) * radius * 0.5);
                double size = radius * (0.55 + 0.3 * (1 - left));
                card(p, v, at, right, up, size, size * 0.6, WISP, seed + 70 + i, TINT, (float) (0.35 * left));
            }
        }

        if (head == null) return;
        // The thread: it grows from the Staff to the belly while forming, holds, and on release snaps in the middle
        // and its two halves fall and drip away.
        double grow = AnimusMovesetLookRules.cloudForm(fed);
        double snap = cloud.bursting() ? AnimusMovesetLookRules.cloudSnap(burst) : 0;
        if (snap >= 1) return;
        double thread = AnimusMovesetLookRules.cloudThread(fed);
        Vec3 end = underside;
        double length = head.distanceTo(end);
        double sagDepth = Math.min(1.6, 0.12 * length) * (1 + snap * 2);
        List<Vec3> path = new ArrayList<>(THREAD_SAMPLES + 1);
        List<Double> stations = new ArrayList<>(THREAD_SAMPLES + 1);
        for (int i = 0; i <= THREAD_SAMPLES; i++) {
            double t = i / (double) THREAD_SAMPLES * grow;
            if (firstPerson && t < AnimusMovesetLookRules.FIRST_PERSON_SKIP) continue;
            // Snapped, the middle falls away first.
            if (snap > 0 && Math.abs(t - 0.5) < 0.5 * snap) continue;
            double fall = snap * snap * 1.5 * Math.sin(t * Math.PI);
            Vec3 at = head.lerp(end, t).add(UP.scale(-Math.sin(t * Math.PI) * sagDepth - fall));
            path.add(at);
            stations.add(t);
        }
        float body = (float) (1 - snap);
        // 2. Sinew and shell of the thread, drawn as its unbroken runs.
        List<Vec3> run = new ArrayList<>();
        List<Double> runStations = new ArrayList<>();
        for (int i = 0; i < path.size(); i++) {
            boolean broken = i > 0 && stations.get(i) - stations.get(i - 1) > 1.5 / THREAD_SAMPLES;
            if (broken) {
                threadRun(p, v, camera, run, runStations, thread, time, seed, body);
                run = new ArrayList<>();
                runStations = new ArrayList<>();
            }
            run.add(path.get(i));
            runStations.add(stations.get(i));
        }
        threadRun(p, v, camera, run, runStations, thread, time, seed, body);

        // 3. Knots: where the thread drinks into the belly, and where it leaves the Staff.
        if (grow >= 1 && snap <= 0) {
            double size = 0.16 + 0.12 * belly + 0.06 * pulse;
            card(p, v, end, right, up, size, size, ANIMUS_FOCUS, seed + 90, TINT, 0.9f);
            if (!firstPerson) card(p, v, head, right, up, 0.1, 0.1, FOCUS, seed + 91, CORE, 0.8f);
        }

        // 4. Drips falling off the thread, more as it thickens and as it snaps.
        int drips = 3 + (int) Math.round(3 * belly) + (snap > 0 ? 4 : 0);
        for (int i = 0; i < drips && path.size() >= 2; i++) {
            double cycle = (time * 0.08 + i * 0.31 + seed * 0.01) % 1;
            Vec3 from = path.get((int) ((i * 0.618 % 1) * (path.size() - 1)));
            Vec3 drop = from.add(0, -cycle * 1.6, 0);
            card(p, v, drop, right, up, 0.03, 0.05, SLASH, seed + 100 + i, i % 2 == 0 ? TINT : CLOT, body * (float) (1 - cycle));
        }
    }

    /** One unbroken run of the thread: a soft sheath, the blood itself bulging as it climbs, a pale seam. */
    private static void threadRun(PoseStack p, VertexConsumer v, Vec3 camera, List<Vec3> run, List<Double> stations,
            double thread, double time, int seed, float body) {
        if (run.size() < 2) return;
        double[] blood = new double[run.size()], sheath = new double[run.size()], seam = new double[run.size()];
        for (int i = 0; i < run.size(); i++) {
            double t = stations.get(i);
            // Bulges climb from the Staff toward the cloud.
            double bulge = Math.pow(Math.max(0, Math.sin((t * 2.5 - time * 0.07) * Math.PI * 2)), 6);
            blood[i] = thread * (1 - 0.3 * t) * (1 + 0.6 * bulge);
            sheath[i] = blood[i] * 2.1;
            seam[i] = blood[i] * 0.3;
        }
        ribbonPath(p, v, run, camera, sheath, WISP, seed + 80, TINT, body * 0.28f);
        ribbonPath(p, v, run, camera, blood, RIBBON, seed + 81, TINT, body * 0.95f);
        ribbonPath(p, v, run, camera, seam, RIBBON, seed + 82, CORE, body * 0.7f);
    }
}
