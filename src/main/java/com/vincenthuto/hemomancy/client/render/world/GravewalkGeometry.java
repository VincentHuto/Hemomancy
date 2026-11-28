package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.data.GravewalkClientState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gravewalk, Mortem's school movement (blood moveset, stage 3): the walker under the ground and the grave they rise
 * from. Back to front:
 * <ul>
 * <li>the sink (0 to 4): blood leaves the legs into a pool of rot spreading under the feet, and the body is gone by
 * tick 3 ({@link MortemMovesetVisualRules#HIDE_FROM});</li>
 * <li>the passage (4 to 14): a low ridge of rot ribbons hugging the ground just ahead of the hidden walker, hyphal
 * threads breaking the surface and drawing back, and a furrow of grave dust fading behind; lying under, the mound
 * beats where it stopped;</li>
 * <li>the rise ({@code GRAVE_RISE}, 0 to 6 with a {@code sin} overshoot, fray to 20): hyphal fingers break through on
 * the look side of the exit in a seeded scatter (more the longer the walker lay), each in three passes, clots flung
 * forward, and the pool drawn back up into the risen body.</li>
 * </ul>
 * Points are world-axis offsets from the walker's feet (the rise's from its exit). In first person the near ridge is
 * skipped: the walker sees the furrow and the vignette layer. Rot on the Mortem flow material, blood on the Animus one.
 */
public final class GravewalkGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Mortem's own shapes: a pool of rot, the same laced with pale capillaries, a pale hyphal tip, and its dark clot. */
    private static final int ROT_POOL = 2, VEINED = 8, HYPHA = 10, ROT_FOCUS = 4;
    private static final double GROUND = 0.04;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** Where each walker's walk went under, for the furrow: the cue's origin before it lies under. Render thread only. */
    private static final Map<Integer, Vec3> STARTS = new HashMap<>();

    private GravewalkGeometry() {}

    /** Every start is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        STARTS.clear();
    }

    static boolean handles(Form form) {
        return form == Form.GRAVEWALK || form == Form.GRAVE_RISE;
    }

    /**
     * {@code walker} is the keyed cue's body (null for the rise) and {@code feet} where it is drawn this frame;
     * {@code firstPerson} when it is this client's own view.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, Entity walker, Vec3 feet, boolean firstPerson) {
        if (alpha <= 0) return;
        if (packet.form() == Form.GRAVE_RISE) rise(packet, p, rot, blood, camera, right, up, time, age, alpha);
        else under(packet, p, rot, blood, camera, right, up, time, age, alpha, walker, feet, firstPerson);
    }

    /** The sink, the passage and the lying under, drawn round the hidden walker's feet. */
    private static void under(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, Entity walker, Vec3 feet, boolean firstPerson) {
        GravewalkClientState.Walk walk = GravewalkClientState.of(walker);
        Vec3 heading = heading(packet, walk);
        Vec3 side = heading.cross(UP).normalize();
        // The cue's origin is where the walk went under until it is resent for the lying, which keeps the first one.
        if (packet.count() != 2 || !STARTS.containsKey(packet.entityId())) STARTS.put(packet.entityId(), packet.from());
        Vec3 start = STARTS.get(packet.entityId()).subtract(feet);
        int seed = Math.floorMod(packet.entityId() * 41, 113);
        boolean lying = packet.count() == 2 || walk != null && walk.phase() == GravewalkRules.Phase.LYING;
        double sink = GravewalkRules.sink(age);
        float beat = (float) MortemMovesetVisualRules.heartbeat(time);

        // The sink: blood runs down out of the legs into a pool of rot spreading under the feet.
        double pool = (0.4 + 0.75 * HemoEasing.smoothstep(sink)) * (lying ? 1 + 0.08 * beat : 1);
        ground(p, rot, UP.scale(GROUND), pool, ROT_POOL, seed, TINT, alpha * 0.85f);
        ground(p, rot, UP.scale(GROUND + 0.005), pool * 0.75, VEINED, seed + 1, TINT, alpha * 0.7f);
        if (age < GravewalkRules.SINK_END + 2 && !firstPerson) {
            double drain = HemoEasing.easeInOutCubic(Math.clamp(age / (double) GravewalkRules.SINK_END, 0.0, 1.0));
            for (int leg = 0; leg < 4; leg++) {
                Vec3 knee = side.scale((leg % 2 == 0 ? -1 : 1) * 0.12).add(heading.scale((leg / 2 - 0.5) * 0.1)).add(UP.scale(0.75));
                Vec3 sole = knee.multiply(0.6, 0, 0.6).add(UP.scale(GROUND));
                Vec3 top = knee.lerp(sole, drain);
                float run = alpha * (float) (1 - HemoEasing.smoothstep((age - GravewalkRules.SINK_END) / 2.0));
                ribbonPath(p, blood, List.of(top, top.lerp(sole, 0.5), sole), camera, 0.08, 0.12, RIBBON, seed + 2 + leg, TINT, run);
            }
        }
        if (age < GravewalkRules.SINK_END - 1) return;

        // The furrow: grave dust laid along the way the walker came, faintest furthest back.
        Vec3 back = new Vec3(start.x, 0, start.z);
        double behind = back.length();
        for (int i = 1; i <= 14; i++) {
            double along = i * 0.5;
            if (along > behind) break;
            Vec3 at = back.normalize().scale(along).add(side.scale(Math.sin(seed + i * 1.3) * 0.08)).add(UP.scale(GROUND + 0.01));
            float faint = alpha * (float) (1 - along / Math.max(1, behind + 0.5)) * 0.8f;
            card(p, rot, at.add(UP.scale(0.08)), right, up, 0.28, 0.16, WISP, seed + 10 + i, TINT, faint * 0.7f);
            ground(p, rot, at, 0.32, VEINED, seed + 30 + i, TINT, faint);
        }

        // The ridge: low ribbons of rot hugging the ground ahead of the walker, arched over where they pass.
        double swell = lying ? 0.26 + 0.07 * beat : 0.32;
        if (!firstPerson) {
            for (int band = -1; band <= 1; band++) {
                List<Vec3> ridge = new ArrayList<>(9);
                for (int i = 0; i <= 8; i++) {
                    double t = i / 8.0;
                    double along = -MortemMovesetVisualRules.RIDGE_TAIL + t * (MortemMovesetVisualRules.RIDGE_LEAD + MortemMovesetVisualRules.RIDGE_TAIL);
                    double arch = Math.sin(t * Math.PI) * swell * (band == 0 ? 1 : 0.7);
                    ridge.add(heading.scale(along).add(side.scale(band * 0.24 * (1 - 0.3 * Math.sin(t * Math.PI))))
                            .add(UP.scale(GROUND + arch)));
                }
                ribbonPath(p, rot, ridge, camera, band == 0 ? 0.3 : 0.22, band == 0 ? 0.16 : 0.12, RIBBON, seed + 50 + band, band == 0 ? CLOT : TINT,
                        alpha * 0.9f);
            }
            card(p, rot, heading.scale(MortemMovesetVisualRules.RIDGE_LEAD * 0.8).add(UP.scale(GROUND + 0.1)), right, up, 0.24, 0.16,
                    ROT_FOCUS, seed + 55, TINT, alpha * 0.8f);
        }

        // Hyphal threads breaking the surface round the ridge and drawing back, faster while the walker lies still.
        for (int i = 0; i < 5; i++) {
            double cycle = Math.sin(time * (lying ? 0.7 : 0.45) + i * 1.7 + seed);
            double height = 0.5 * Math.max(0, cycle);
            if (height < 0.02) continue;
            Vec3 base = heading.scale(Math.sin(seed + i * 2.3) * 0.7).add(side.scale(Math.cos(seed + i * 1.1) * 0.5)).add(UP.scale(GROUND));
            if (firstPerson && base.lengthSqr() < 0.36) continue;
            Vec3 tip = base.add(UP.scale(height)).add(heading.scale(0.05 * Math.sin(time * 0.3 + i)));
            ribbonPath(p, rot, List.of(base, base.lerp(tip, 0.5).add(side.scale(0.05)), tip), camera, 0.06, 0.025, RIBBON, seed + 60 + i, TINT, alpha);
            card(p, rot, tip, right, up, 0.08, 0.08, HYPHA, seed + 70 + i, TINT, alpha);
        }
    }

    /** The rise: fingers of hyphae break through on the look side, clots fly forward and the pool draws back up. */
    private static void rise(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        Vec3 heading = flat(packet.to().subtract(packet.from()), new Vec3(0, 0, 1));
        Vec3 side = heading.cross(UP).normalize();
        int lain = Math.max(0, packet.count());
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        double risen = GravewalkRules.rise(age);
        double fray = HemoEasing.smoothstep((age - 6) / (double) (MortemMovesetVisualRules.RISE_FRAY_END - 6));
        float a = alpha * (float) (1 - fray);
        if (a <= 0.002f) return;
        Vec3 drift = UP.scale(fray * 0.3);

        // The pool draws back up into the risen body.
        double pool = 1.1 * (1 - HemoEasing.smoothstep(Math.min(1, risen)));
        if (pool > 0.02) {
            ground(p, rot, UP.scale(GROUND), pool, ROT_POOL, seed, TINT, a * 0.7f);
            for (int strand = 0; strand < 3; strand++) {
                double angle = strand * Math.PI * 2 / 3 + seed;
                Vec3 base = new Vec3(Math.cos(angle) * pool * 0.6, GROUND, Math.sin(angle) * pool * 0.6);
                Vec3 top = UP.scale(0.4 + 0.9 * Math.min(1, risen));
                ribbonPath(p, rot, List.of(base, base.lerp(top, 0.5), top), camera, 0.12, 0.04, RIBBON, seed + 1 + strand, CLOT, a * 0.8f);
            }
        }

        // The fingers: a seeded scatter breaking through on the look side, more the longer the walker lay.
        int fingers = MortemMovesetVisualRules.riseFingers(lain);
        for (int f = 0; f < fingers; f++) {
            double reach = 0.6 + 1.3 * ((f * 0.618 + seed * 0.07) % 1.0);
            double spread = Math.sin(seed + f * 2.4) * 0.9;
            Vec3 base = heading.scale(reach).add(side.scale(spread)).add(UP.scale(GROUND));
            double own = GravewalkRules.rise(Math.max(0, age - (f % 3)));
            double height = (0.7 + 0.5 * ((f * 0.37 + seed * 0.013) % 1.0)) * own;
            if (height < 0.02) continue;
            Vec3 curl = base.scale(-1).normalize().scale(0.26 * Math.min(1, own));
            Vec3 knuckle = base.add(UP.scale(height * 0.65)).add(drift.scale(0.5));
            Vec3 tip = base.add(UP.scale(height)).add(curl).add(drift);
            double widen = 1 + fray;
            ribbonPath(p, rot, List.of(base, knuckle), camera, 0.13 * widen, 0.09 * widen, RIBBON, seed + 10 + f, TINT, a);
            ribbonPath(p, blood, List.of(knuckle, tip), camera, 0.09 * widen, 0.025, ANIMUS_SLASH, seed + 20 + f, CLOT, a);
            ribbonPath(p, blood, List.of(base, knuckle.lerp(tip, 0.5)), camera, 0.025, 0.015, RIBBON, seed + 30 + f, CORE, a * 0.85f);
            if (tip.distanceTo(camera) > MortemMovesetVisualRules.RISE_EYE_CLEAR) card(p, rot, tip, right, up, 0.09, 0.09, HYPHA, seed + 40 + f, TINT, a);
            ground(p, rot, base.add(UP.scale(0.003)), 0.26, VEINED, seed + 50 + f, TINT, a * 0.75f);
        }

        // Clots flung forward out of the opening ground.
        for (int d = 0; d < 6; d++) {
            double flight = Math.max(0, age - d * 0.4);
            if (flight <= 0) continue;
            Vec3 throwDir = heading.add(side.scale(Math.sin(seed + d * 1.9) * 0.5)).normalize();
            Vec3 drop = throwDir.scale(0.12 * flight).add(UP.scale(GROUND + 0.2 * flight - 0.016 * flight * flight));
            if (drop.y < GROUND || drop.distanceTo(camera) < MortemMovesetVisualRules.RISE_EYE_CLEAR) continue;
            card(p, blood, drop, right, up, 0.09, 0.12, FOCUS, seed + 60 + d, d % 2 == 0 ? CLOT : TINT, a);
        }
    }

    /** The walk's heading laid flat: as the walker's server last sent it, else from the cue's end. */
    private static Vec3 heading(ManipulationVisualPacket packet, GravewalkClientState.Walk walk) {
        if (walk != null && walk.dirX() * walk.dirX() + walk.dirZ() * walk.dirZ() > 1e-6)
            return new Vec3(walk.dirX(), 0, walk.dirZ()).normalize();
        return flat(packet.to().subtract(packet.from()), new Vec3(0, 0, 1));
    }

    private static Vec3 flat(Vec3 v, Vec3 fallback) {
        Vec3 flat = new Vec3(v.x, 0, v.z);
        return flat.lengthSqr() < 1e-6 ? fallback : flat.normalize();
    }
}
