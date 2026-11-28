package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.AnimusMovesetPlayerPose;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMovesetLookRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Blood Binding's heave (blood moveset, stage 3), drawn over the bind's own tendrils: at the heave each binding's
 * tendrils tear off the body's limbs and wrap its waist in one thick cord, whose taut core runs straight to the head of
 * the caster's Staff and shortens as the body is reeled in. A knot grips the waist and squeezes smaller each tick of the
 * reel; on arrival the cord snaps back into the Staff, a clot splashes under the body's feet and droplets are thrown on
 * along its path, and a smear of clot drips lies along the way it came. One cord per body, never braided together.
 *
 * <p>Drawn from one {@code BINDING_HEAVE} cue per heaved body (sent at the heave: its landing point, a radius of 1 for a
 * reeled body and 0 for a tugged one, and the caster's entity id in {@code count}) and from the body's own synced motion,
 * so onlookers see it too. A tugged boss or player shows the tear and the snap only. Timeline in
 * {@link AnimusMovesetLookRules}. Points are world-axis offsets from the body's feet.
 */
public final class BloodBindingHeaveGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** How many of the path's clot drips one body keeps. */
    private static final int DRIPS = 24;
    /** Each heaved body's reel as the look remembers it, by entity id. */
    private static final Map<Integer, Reel> REELS = new HashMap<>();

    /** Forgets every caster's reel (entity ids are reused in the next world); called on logout. */
    public static void clear() {
        REELS.clear();
    }


    /** When the heave began, when the body arrived, and the drips it left on the way. */
    private static final class Reel {
        final double born;
        double arrived = -1;
        final ArrayDeque<double[]> drips = new ArrayDeque<>();
        long droppedAt = Long.MIN_VALUE;

        Reel(double born) {
            this.born = born;
        }
    }

    private BloodBindingHeaveGeometry() {}

    static boolean handles(Form form) {
        return form == Form.BINDING_HEAVE;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha, Entity body, Entity caster, Vec3 from, float partial) {
        if (alpha <= 0 || body == null) return;
        Reel reel = REELS.get(packet.entityId());
        double born = time - age;
        if (reel == null || Math.abs(reel.born - born) > 1) {
            if (REELS.size() > 64) REELS.clear();
            reel = new Reel(born);
            REELS.put(packet.entityId(), reel);
            AnimusMovesetPlayerPose.noteHeave(packet.count(), born);
        }
        boolean tugged = packet.radius() < 0.5F;
        if (reel.arrived < 0 && AnimusMovesetLookRules.heaveArrived(tugged, from.distanceTo(packet.to()), age)) reel.arrived = age;
        double since = reel.arrived < 0 ? -1 : age - reel.arrived;
        double snap = since < 0 ? 0 : AnimusMovesetLookRules.heaveSnap(since);
        int seed = Math.floorMod(packet.entityId() * 41, 113);
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        double tall = body.getBbHeight(), wide = body.getBbWidth();
        Vec3 waist = UP.scale(tall * 0.55);

        Minecraft mc = Minecraft.getInstance();
        boolean firstPerson = caster == mc.player && mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == caster;
        Vec3 head = caster instanceof Player player ? AnimusStaffAnchor.head(player, partial).subtract(from)
                : caster != null ? caster.getPosition(partial).add(0, caster.getBbHeight() * 0.7, 0).subtract(from) : null;

        // The drips along the way: one laid each tick while the body is reeled.
        long tick = body.level().getGameTime();
        if (!tugged && reel.arrived < 0 && tick != reel.droppedAt) {
            reel.droppedAt = tick;
            Vec3 at = body.position();
            reel.drips.addFirst(new double[] { at.x, at.y, at.z, time });
            while (reel.drips.size() > DRIPS) reel.drips.removeLast();
        }

        // 1. Shell: the tendrils tearing off the limbs into the waist, the cord wrapped round it and the broad cord out.
        double tear = AnimusMovesetLookRules.heaveTear(age);
        double tearing = age < AnimusMovesetLookRules.HEAVE_TEAR_END + 2 ? 1 - age / (AnimusMovesetLookRules.HEAVE_TEAR_END + 2) : 0;
        if (tearing > 0) {
            Vec3[] limbs = { new Vec3(wide * 0.5, 0.1, 0), new Vec3(-wide * 0.5, 0.1, 0), new Vec3(0, 0.1, wide * 0.5),
                    new Vec3(wide * 0.6, tall * 0.75, 0), new Vec3(-wide * 0.6, tall * 0.75, 0) };
            for (int i = 0; i < limbs.length; i++) {
                Vec3 limb = limbs[i].lerp(waist, 1 - tearing);
                Vec3 bow = limb.lerp(waist, 0.5).add(limbs[i].subtract(waist).normalize().scale(0.18 * tear));
                ribbonPath(p, v, List.of(limb, bow, waist), camera, 0.05, 0.08, RIBBON, seed + i, TINT, alpha * (float) tearing);
                ribbonPath(p, v, List.of(limb, bow), camera, 0.025, SLASH, seed + 8 + i, CLOT, alpha * (float) tearing);
            }
        }
        Vec3 toward = head == null ? new Vec3(0, 0, 1) : flat(head.subtract(waist));
        if (snap < 1) {
            // The wrap: a thick cord half round the waist on the caster's side, never a closed loop.
            List<Vec3> wrap = new ArrayList<>(9);
            Vec3 side = new Vec3(-toward.z, 0, toward.x);
            double girth = Math.max(0.25, wide * 0.62) * (1 + 0.15 * pulse) * (1 - snap);
            for (int i = 0; i <= 8; i++) {
                double a = Math.toRadians(-110 + 220 * i / 8.0);
                wrap.add(waist.add(toward.scale(Math.cos(a) * girth)).add(side.scale(Math.sin(a) * girth)));
            }
            ribbonPath(p, v, wrap, camera, 0.16 * tear, RIBBON, seed + 20, TINT, alpha * 0.38f);
            ribbonPath(p, v, wrap, camera, 0.06, RIBBON, seed + 21, TINT, alpha * 0.85f);
        }

        if (head != null && snap < 1) {
            // The cord's near end runs back into the Staff as it snaps.
            Vec3 start = waist.lerp(head, snap);
            Vec3 end = head;
            if (firstPerson) end = head.lerp(start, AnimusMovesetLookRules.FIRST_PERSON_SKIP);
            if (start.distanceToSqr(end) > 1e-4) {
                List<Vec3> cord = new ArrayList<>(9);
                for (int i = 0; i <= 8; i++) {
                    double t = i / 8.0;
                    // Taut: a tremor only, dying at both ends.
                    double tremor = Math.sin(time * 1.3 + t * 9 + seed) * 0.03 * Math.sin(t * Math.PI);
                    cord.add(start.lerp(end, t).add(UP.scale(tremor)));
                }
                ribbonPath(p, v, cord, camera, 0.32 * tear, 0.2, RIBBON, seed + 30, TINT, alpha * 0.38f);
                // 2. Sinew: the taut core, straight from the waist to the Staff's head, and its pale seam.
                ribbonPath(p, v, cord, camera, 0.11 * (1 + 0.2 * pulse), 0.075, RIBBON, seed + 31, TINT, alpha * (0.8f + 0.2f * pulse));
                ribbonPath(p, v, cord, camera, 0.03, RIBBON, seed + 32, CORE, alpha * 0.85f);
            }
        }

        // 3. Knot: where the cord grips the waist, squeezing smaller with each tick of the reel.
        if (snap < 1) {
            double reeled = reel.arrived < 0 ? age - AnimusMovesetLookRules.HEAVE_TEAR_END : reel.arrived - AnimusMovesetLookRules.HEAVE_TEAR_END;
            double size = 0.3 * AnimusMovesetLookRules.heaveKnot(reeled) * tear * (1 + 0.2 * pulse) * (1 - snap);
            Vec3 knot = waist.add(toward.scale(Math.max(0.2, wide * 0.5)));
            card(p, v, knot, right, up, size, size, ANIMUS_FOCUS, seed + 40, TINT, alpha);
            card(p, v, knot, right, up, size * 0.45, size * 0.45, FOCUS, seed + 41, CLOT, alpha);
        }

        // 4. Business end: on arrival the cord snaps home with a flash at the Staff, a clot splashes underfoot and
        // droplets are thrown on along the body's way.
        if (since >= 0) {
            double k = Math.min(1, since / 6.0);
            float fade = alpha * (float) (1 - k);
            if (fade > 0) {
                ground(p, v, UP.scale(0.03), Math.max(0.4, wide) * (0.6 + 0.6 * k), POOL, seed + 50, CLOT, fade * 0.8f);
                if (head != null && snap > 0.5 && !firstPerson) {
                    double flash = 0.22 * (1 - k);
                    card(p, v, head, right, up, flash, flash, ANIMUS_FOCUS, seed + 51, CORE, fade);
                }
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians((i - 2.5) * 18 + Math.sin(i * 2.39996 + seed) * 8);
                    Vec3 side = new Vec3(-toward.z, 0, toward.x);
                    Vec3 dir = toward.scale(Math.cos(a)).add(side.scale(Math.sin(a)));
                    Vec3 drop = waist.scale(0.5).add(dir.scale(0.2 + 0.9 * k)).add(UP.scale(0.35 * k - 0.6 * k * k));
                    card(p, v, drop, right, up, 0.05, 0.08, SLASH, seed + 52 + i, i % 2 == 0 ? TINT : CLOT, fade);
                }
            }
        }

        // 5. Motion: the smear of clot drips along the body's path, fading.
        int i = 0;
        for (double[] drip : reel.drips) {
            float left = (float) AnimusMovesetLookRules.heaveDrip(time - drip[3]);
            if (left > 0) {
                Vec3 at = new Vec3(drip[0], drip[1], drip[2]).subtract(from).add(UP.scale(0.03));
                ground(p, v, at, 0.14 + 0.06 * Math.sin(i * 1.7 + seed), POOL, seed + 60 + i, CLOT, alpha * left * 0.75f);
            }
            i++;
        }
    }

    private static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }
}
