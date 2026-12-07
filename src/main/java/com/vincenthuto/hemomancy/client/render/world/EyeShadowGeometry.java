package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.UMBRA_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.UMBRA_WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.CUT;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.INK_LINE;
import static com.vincenthuto.hemomancy.client.render.world.ShadePoolGeometry.VOID;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A woken Tenebris pool's major (ground blood, stage 3), on the Umbra material: a shadow torn out of the pool that clings
 * to a body's eyes, keyed to the body.
 * <ul>
 * <li><b>The tear</b> (0 to {@link #LEAP} ticks): a scrap of ink peels off the pool's mouth and leaps on an arc to the
 * body's head, a tail of ink streaming behind it.</li>
 * <li><b>The cling</b>: a hunched mass of shade sits on the back of the head; long ink fingers reach round both sides of
 * the skull and close over the eyes, where the ink lies thickest in two blots and a smear between them; ink runs from
 * under them down the face, longer as it clings, and loose strands stream behind. On every pulse (each
 * {@link TenebrisWakingRules#PULSE_GAP}) the fingers clench, a violet cut flashes across the eyes and a drop falls.</li>
 * <li><b>The letting go</b>: in its last ticks the fingers unwind and slide off, and the mass sinks away down the back.</li>
 * </ul>
 * Points are offsets from the body's feet.
 */
final class EyeShadowGeometry {
    private static final int INK = 0xFFFFFF, CLOT = 0x7A1020;
    /** The shadow's timeline: the leap to the head, its fingers closing, the clench at each pulse, its letting go. */
    private static final double LEAP = 8.0, CLOSE = 6.0, CLENCH = 5.0, LET_GO = 14.0;
    private static final int FINGERS = 3;

    private EyeShadowGeometry() {}

    static boolean handles(Form form) {
        return form == Form.EYE_SHADOW;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer ink, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin,
            double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0 || body == null) return;
        double half = Math.max(0.25, packet.radius());
        double eyes = body.getEyeHeight();
        int seed = Math.floorMod(packet.count() * 41, 113);
        double life = Math.max(1, packet.ticks());
        double yaw = Math.toRadians(-body.getYHeadRot());
        Vec3 facing = new Vec3(Math.sin(yaw), 0, Math.cos(yaw));
        Vec3 side = new Vec3(facing.z, 0, -facing.x);
        Vec3 head = new Vec3(0, eyes, 0);

        // 1. The tear: a scrap of ink leaping from the pool's mouth to the head.
        if (age < LEAP + 4) {
            Vec3 mouth = packet.to().subtract(origin);
            double leap = HemoEasing.easeInOutCubic(HemoEasing.clamp01(age / LEAP));
            double span = mouth.distanceTo(head);
            List<Vec3> arc = new ArrayList<>(13);
            for (int k = 0; k <= 12; k++) {
                double s = Math.max(0.0, leap - 0.45 + 0.45 * k / 12.0);
                arc.add(mouth.lerp(head, s).add(0, Math.sin(Math.PI * s) * (0.5 + 0.2 * span), 0));
            }
            float trail = alpha * (float) (1.0 - HemoEasing.clamp01((age - LEAP) / 4.0));
            ribbonPath(p, ink, arc, eye, 0.04, 0.28, INK_LINE, seed, INK, trail);
            ribbonPath(p, ink, arc, eye, 0.01, 0.04, CUT, seed + 1, INK, trail * 0.6F);
            if (age < LEAP) {
                card(p, ink, arc.getLast(), right, up, 0.3, 0.26, VOID, seed + 2, INK, alpha);
                card(p, ink, arc.getLast(), right, up, 0.42, 0.36, UMBRA_WISP, seed + 3, INK, alpha * 0.7F);
            }
            if (age < LEAP * 0.6) return;
        }

        double close = HemoEasing.easeOutCubic(HemoEasing.clamp01((age - LEAP * 0.6) / CLOSE));
        double letGo = HemoEasing.smoothstep(HemoEasing.clamp01((age - (life - LET_GO)) / LET_GO));
        float a = alpha * (float) (close * (1.0 - 0.85 * letGo));
        if (a <= 0.003F) return;
        double sincePulse = age - Math.floor(age / TenebrisWakingRules.PULSE_GAP) * TenebrisWakingRules.PULSE_GAP;
        boolean pulsed = age >= TenebrisWakingRules.PULSE_GAP;
        double clench = pulsed && sincePulse < CLENCH ? 1.0 - sincePulse / CLENCH : 0.0;
        double grip = half * (1.12 - 0.1 * clench) * (1.0 + 0.5 * letGo);
        Vec3 front = facing.scale(grip).add(head);
        Vec3 nape = facing.scale(-grip * 1.05).add(head).add(0, 0.06, 0);

        // 2. The mass on the back of the head, swaying; it sinks down the back as it lets go.
        Vec3 sink = new Vec3(0, -0.6 * letGo, 0);
        double sway = Math.sin(time * 0.07 + seed) * 0.04;
        Vec3 mass = nape.add(facing.scale(-0.1)).add(side.scale(sway)).add(0, 0.08, 0).add(sink);
        card(p, ink, mass, right, up, half * 1.2, half * 1.05, UMBRA_WISP, seed + 3, INK, a * 0.85F);
        card(p, ink, mass.add(0, -0.05, 0), right, up, half * 0.95, half * 0.85, VOID, seed + 4, INK, a);
        card(p, ink, mass.add(0, 0.04, 0), right, up, half * 0.25, half * 0.25, UMBRA_FOCUS, seed + 5, CLOT, a * 0.7F);

        // 3. The fingers: from the mass round both sides of the skull to the eyes, closing as it takes hold.
        for (int hand = -1; hand <= 1; hand += 2) {
            for (int finger = 0; finger < FINGERS; finger++) {
                double tilt = (finger - (FINGERS - 1) / 2.0) * 0.07;
                double reach = close * (1.0 - 0.9 * letGo);
                List<Vec3> path = new ArrayList<>(10);
                for (int k = 0; k <= 9; k++) {
                    double s = k / 9.0 * reach;
                    double angle = Math.PI * (1.0 - s);
                    Vec3 round = facing.scale(Math.cos(angle) * grip).add(side.scale(hand * Math.sin(angle) * grip * (1.0 + 0.08 * finger)));
                    path.add(head.add(round).add(0, tilt + 0.05 * Math.sin(s * Math.PI) + 0.02 * Math.sin(time * 0.12 + finger + hand), 0)
                            .add(sink.scale(1.0 - s)));
                }
                ribbonPath(p, ink, path, eye, 0.13, 0.045, INK_LINE, seed + 10 + finger * 2 + hand, INK, a);
            }
        }

        // 4. Over the eyes: two blots and a smear between them, thickest where the fingers meet.
        double cover = HemoEasing.smoothstep(HemoEasing.clamp01((close - 0.6) / 0.4)) * (1.0 - letGo);
        if (cover > 0.01) {
            Vec3 upward = new Vec3(0, 1, 0);
            card(p, ink, front, side, upward, half * 1.05 * cover, 0.16 * cover, VOID, seed + 20, INK, a);
            // The shade it throws round the head, so the blinding reads from across a fight.
            card(p, ink, head.add(facing.scale(half * 0.4)), right, up, half * 2.0 * cover, half * 1.3 * cover, UMBRA_WISP, seed + 19, INK,
                    a * 0.45F);
            for (int k = -1; k <= 1; k += 2) {
                card(p, ink, front.add(side.scale(k * half * 0.42)).add(facing.scale(0.01)), side, upward, 0.13 * cover, 0.12 * cover,
                        VOID, seed + 21 + k, INK, a);
            }
            // The violet cut across the eyes on each pulse.
            if (clench > 0.0) {
                List<Vec3> cut = List.of(front.add(side.scale(-half * 0.9)), front.add(facing.scale(0.03)), front.add(side.scale(half * 0.9)));
                ribbonPath(p, ink, cut, eye, 0.06 * clench, CUT, seed + 24, INK, a * (float) clench);
            }
            // 5. Ink running down the face from under the eyes, longer as it clings, a drop falling on each pulse.
            double run = HemoEasing.clamp01((age - LEAP) / (life * 0.6));
            for (int k = -1; k <= 1; k += 2) {
                Vec3 under = front.add(side.scale(k * half * 0.4)).add(0, -0.06, 0);
                List<Vec3> streak = new ArrayList<>(5);
                for (int s = 0; s <= 4; s++) {
                    double d = s / 4.0;
                    streak.add(under.add(facing.scale(-0.04 * d)).add(side.scale(k * 0.02 * Math.sin(d * 4 + seed)))
                            .add(0, -d * (0.08 + 0.35 * run), 0));
                }
                ribbonPath(p, ink, streak, eye, 0.035 * cover, 0.015 * cover, INK_LINE, seed + 26 + k, INK, a * 0.9F);
                if (pulsed && sincePulse < 10.0) {
                    double fall = sincePulse / 10.0;
                    Vec3 drop = streak.getLast().add(0, -fall * fall * 0.9, 0);
                    card(p, ink, drop, right, up, 0.035, 0.05, UMBRA_FOCUS, seed + 30 + k, INK, a * (float) (1.0 - fall));
                }
            }
        }

        // 6. Loose strands streaming behind, and shade breathing off the mass.
        for (int strand = 0; strand < 4; strand++) {
            List<Vec3> loose = new ArrayList<>(7);
            double spread = (strand - 1.5) * 0.12;
            for (int k = 0; k <= 6; k++) {
                double s = k / 6.0;
                double wave = Math.sin(time * 0.11 + strand * 1.7 + s * 3.0) * 0.1 * s;
                loose.add(mass.add(facing.scale(-0.45 * s)).add(side.scale(spread * (1.0 + s) + wave)).add(0, -0.15 * s + 0.08 * Math.sin(s * 3), 0));
            }
            ribbonPath(p, ink, loose, eye, 0.06, 0.01, INK_LINE, seed + 40 + strand, INK, a * 0.8F);
        }
        double cycle = (time * 0.02 + seed * 0.01) % 1.0;
        card(p, ink, mass.add(0, 0.15 + 0.45 * cycle, 0).add(facing.scale(-0.1 * cycle)), right, up, 0.2 + 0.25 * cycle, 0.2 + 0.25 * cycle,
                UMBRA_WISP, seed + 50, INK, a * (float) (0.5 * Math.sin(Math.PI * cycle)));
    }
}
