package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The plain blood guard (blood moveset, stage 1): the off forearm hardens into a fan of blood raised across the chest.
 * Built on the Riposte arm's layers: a translucent membrane with flickering wisps, three sinew strands wrapping the
 * forearm, knots at elbow, boss and wrist, and five ribs drawn like the Riposte's claws (a thick base, a clot tip and a
 * pale core). It is an open fan above the arm, never a closed rim.
 *
 * <p>Drawn from what every client sees, with no cue of its own: {@link GuardService#guarding} on the bearer (their own
 * hold, or an onlooker's sent held slot) raises it, the time the Staff has been in use hardens it, and a hit taken while
 * guarding ({@code hurtTime}) flexes the ribs back and streaks the face. The server's blocked-hit flash lands at the
 * same point. Timeline in {@link GuardRules}: raise, hold, struck, lower. Points are world-axis offsets from the
 * bearer's feet; in first person the fan sits low by the off hand and follows the look.
 */
public final class BloodGuardGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int RIBS = 5, FOREARM_SAMPLES = 9;
    /** How far the outer ribs lean from straight up, either side. */
    private static final double RIB_SPAN = Math.toRadians(72);
    private static final double RANGE = 64;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** When each bearer was last seen guarding, by entity id, so a lowered guard can fray. */
    private static final Map<Integer, Double> LAST_UP = new HashMap<>();
    private static ClientLevel seen;

    /** Forgets every bearer: entity ids are reused in the next world. */
    public static void clear() {
        LAST_UP.clear();
        seen = null;
    }

    /** The arm and the fan's axes, as offsets from the feet: {@code front} is the fan's facing, {@code rise} its up. */
    private record Brace(Vec3 elbow, Vec3 wrist, Vec3 front, Vec3 rise, double scale, boolean firstPerson) {
        Vec3 along() {
            Vec3 d = wrist.subtract(elbow);
            return d.lengthSqr() < 1e-8 ? rise.cross(front).normalize() : d.normalize();
        }

        Vec3 boss() {
            return elbow.lerp(wrist, 0.5).add(front.scale(0.06 * scale));
        }
    }

    private BloodGuardGeometry() {}

    /** The manipulation pass's hook, on the Animus material. */
    static void collect(ClientLevel level, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial) {
        if (level != seen) {
            LAST_UP.clear();
            seen = level;
        }
        LAST_UP.keySet().removeIf(id -> level.getEntity(id) == null);
        Minecraft mc = Minecraft.getInstance();
        for (Player player : level.players()) {
            if (player.isInvisible() || player.distanceToSqr(camera) > RANGE * RANGE) continue;
            boolean raised = GuardService.guarding(player);
            float shown;
            if (raised) {
                LAST_UP.put(player.getId(), time);
                shown = 1;
            } else {
                Double last = LAST_UP.get(player.getId());
                if (last == null) continue;
                shown = GuardRules.lowering(time - last);
                if (shown <= 0) {
                    LAST_UP.remove(player.getId());
                    continue;
                }
            }
            float grow = raised ? GuardRules.raise(player.getTicksUsingItem() + partial) : 1;
            float struck = raised && player.hurtTime > 0
                    ? GuardRules.struck(player.hurtDuration - player.hurtTime + partial) : 0;
            boolean firstPerson = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 feet = player.getPosition(partial);
            p.pushPose();
            p.translate(feet.x - camera.x, feet.y - camera.y, feet.z - camera.z);
            draw(p, v, camera.subtract(feet), right, up, time, brace(player, partial, firstPerson), player.getId(),
                    (float) HemoEasing.smoothstep((double) grow), struck, shown);
            p.popPose();
        }
    }

    /** Where the off forearm is braced: across the chest in third person, low by the off hand in first person. */
    private static Brace brace(Player player, float partial, boolean firstPerson) {
        double s = player.getScale();
        int side = player.getMainArm() == HumanoidArm.RIGHT ? -1 : 1;
        if (firstPerson) {
            Vec3 look = player.getViewVector(partial).normalize();
            Vec3 rightOf = look.cross(UP);
            rightOf = rightOf.lengthSqr() < 1e-6 ? new Vec3(-1, 0, 0) : rightOf.normalize();
            Vec3 rise = rightOf.cross(look).normalize();
            // Smaller and lower than the third-person brace: at 0.75 the fan filled the lower-left third of the
            // view (Task 11's stills), and a raised guard is for watching what comes.
            double fp = 0.55 * s;
            Vec3 boss = UP.scale(player.getEyeHeight()).add(look.scale(0.62 * s)).add(rise.scale(-0.36 * s))
                    .add(rightOf.scale(side * 0.36 * s));
            Vec3 elbow = boss.add(rightOf.scale(side * 0.22 * fp)).add(look.scale(-0.10 * fp));
            Vec3 wrist = boss.add(rightOf.scale(-side * 0.16 * fp)).add(look.scale(0.04 * fp));
            return new Brace(elbow, wrist, look, rise, fp, true);
        }
        float headYaw = Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot);
        double yaw = Math.toRadians(headYaw);
        Vec3 front = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 rightOf = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        double chest = (player.isCrouching() ? 0.86 : 1.12) * s;
        Vec3 elbow = UP.scale(chest).add(rightOf.scale(side * 0.30 * s)).add(front.scale(0.30 * s));
        Vec3 wrist = UP.scale(chest + 0.06 * s).add(rightOf.scale(-side * 0.10 * s)).add(front.scale(0.48 * s));
        return new Brace(elbow, wrist, front, UP, s, false);
    }

    private static void draw(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, double time, Brace b,
            int id, float grow, float struck, float shown) {
        double s = b.scale();
        int seed = Math.floorMod(id, 113);
        float fray = 1 - shown;
        float body = shown;
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        Vec3 along = b.along();
        Vec3 boss = b.boss();
        Vec3 drift = b.rise().scale(fray * 0.25 * s);

        // The ribs' paths first: every layer reads them.
        List<List<Vec3>> ribs = new ArrayList<>(RIBS);
        for (int i = 0; i < RIBS; i++) {
            double t = i / (double) (RIBS - 1);
            double angle = Mth.lerp(t, -RIB_SPAN, RIB_SPAN);
            Vec3 out = b.rise().scale(Math.cos(angle)).add(along.scale(Math.sin(angle)));
            Vec3 base = b.elbow().lerp(b.wrist(), 0.15 + 0.7 * t);
            double flicker = 0.92 + 0.08 * Math.sin(time * 0.9 + i * 1.7 + seed);
            double length = (0.40 + 0.10 * (1 - Math.abs(t - 0.5) * 2)) * s * grow * flicker;
            // Bowed forward like a buckler; a blocked hit bends the tips back toward the bearer.
            Vec3 mid = base.add(out.scale(length * 0.55)).add(b.front().scale((0.06 - struck * 0.08) * s)).add(drift.scale(0.5));
            Vec3 tip = base.add(out.scale(length)).add(b.front().scale((-0.04 - struck * 0.18) * s)).add(drift);
            ribs.add(List.of(base, mid, tip));
        }

        // 1. Membrane: broad translucent ribbons along every rib, and wisps flickering off the tips.
        float shellAlpha = body * (b.firstPerson() ? 0.18f : 0.28f);
        for (int i = 0; i < RIBS; i++) {
            ribbonPath(p, v, ribs.get(i), camera, 0.13 * s * (1 + fray * 0.4), 0.17 * s * (1 + fray * 0.6),
                    RIBBON, seed + i, TINT, shellAlpha);
            if (b.firstPerson()) continue;
            double flicker = 0.85 + 0.25 * Math.sin(time * 0.9 + i * 1.7 + seed);
            double width = 0.12 * s * flicker * (1 + fray * 0.6);
            Vec3 at = ribs.get(i).get(2).add(b.rise().scale(0.08 * s)).add(b.front().scale(struck * 0.12 * s));
            card(p, v, at, right, up, width, width * 1.25, WISP, seed + 20 + i, TINT, body * 0.30f);
        }

        // 2. Sinew: three strands wrapping the forearm from elbow to wrist, pulsing like a heartbeat.
        float sinew = body * (0.75f + 0.25f * pulse);
        Vec3[] around = basis(along);
        for (int strand = 0; strand < 3; strand++) {
            List<Vec3> points = new ArrayList<>(FOREARM_SAMPLES + 1);
            for (int i = 0; i <= FOREARM_SAMPLES; i++) {
                double t = i / (double) FOREARM_SAMPLES;
                double angle = t * 6 + strand * Math.PI * 2 / 3 + time * 0.15;
                double radius = (0.075 - 0.025 * t) * s * (1 + fray * 2.5);
                points.add(b.elbow().lerp(b.wrist(), t).add(around[0].scale(Math.cos(angle) * radius))
                        .add(around[1].scale(Math.sin(angle) * radius)).add(drift.scale(t)));
            }
            int third = FOREARM_SAMPLES / 3;
            ribbonPath(p, v, points.subList(0, third + 1), camera, 0.07 * s, RIBBON, seed + 30 + strand, TINT, sinew);
            ribbonPath(p, v, points.subList(third, 2 * third + 1), camera, 0.05 * s, RIBBON, seed + 33 + strand, TINT, sinew);
            ribbonPath(p, v, points.subList(2 * third, points.size()), camera, 0.035 * s, RIBBON, seed + 36 + strand,
                    TINT, sinew);
        }

        // 3. Knots: the elbow, the boss where the fan grows from, and the wrist. The boss bursts as the fan hardens.
        if (!b.firstPerson()) card(p, v, b.elbow(), right, up, 0.12 * s, 0.12 * s, FOCUS, seed + 40, TINT, body * 0.8f);
        double burst = grow < 1 ? 1.4 - 0.4 * grow : 1;
        card(p, v, boss.add(drift), right, up, 0.16 * s * burst, 0.16 * s * burst, FOCUS, seed + 41, TINT,
                body * (0.6f + 0.4f * pulse));
        card(p, v, b.wrist().add(drift), right, up, 0.10 * s, 0.10 * s, FOCUS, seed + 42, TINT, body * 0.85f);

        // 4. Ribs: each drawn as the Riposte's claw, a thick base, a dark clot tip and a thin pale core.
        for (int i = 0; i < RIBS; i++) {
            List<Vec3> rib = ribs.get(i);
            ribbonPath(p, v, List.of(rib.get(0), rib.get(1)), camera, 0.05 * s, SLASH, seed + 50 + i, TINT, body);
            ribbonPath(p, v, List.of(rib.get(1), rib.get(2)), camera, 0.032 * s, SLASH, seed + 55 + i, CLOT, body);
            ribbonPath(p, v, List.of(rib.get(0), rib.get(1).lerp(rib.get(2), 0.5)), camera, 0.012 * s, RIBBON,
                    seed + 60 + i, CORE, body * 0.9f);
        }

        // 5. Struck: a flash at the boss and parallel streaks across the fan's face.
        if (struck > 0) {
            double flash = (0.18 + 0.22 * struck) * s;
            card(p, v, boss.add(b.front().scale(0.05 * s)), right, up, flash, flash, FOCUS, seed + 70, TINT, body * struck);
            Vec3 face = boss.add(b.front().scale(0.08 * s)).add(b.rise().scale(0.18 * s));
            for (double offset : slashOffsets())
                stream(p, v, face.subtract(along.scale(0.32 * s)).add(b.rise().scale(offset * s)),
                        face.add(along.scale(0.32 * s)).add(b.rise().scale(offset * s)),
                        camera, 0.045 * s, 0.05, time * 0.2, SLASH, seed + 71, TINT, body * struck);
        }
    }

    /** Two unit vectors perpendicular to {@code axis} and to each other. */
    private static Vec3[] basis(Vec3 axis) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize();
        return new Vec3[] { first, first.cross(a).normalize() };
    }
}
