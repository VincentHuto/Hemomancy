package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

/**
 * Crimson Flame Conjuration's held paint: while the caster channels it, a ball of crimson flame burns at the head of the
 * Living Staff (or the palm without it), so the painting reads before any flame is laid. A glowing ember core, flame
 * tongues licking up off it on their own clocks, and a few embers circling it. It swells in over the first ticks and
 * fades when the channel lets go. Points are offsets from the cue's origin, the caster's feet.
 */
final class FlamePaintHeldGeometry {
    private static final int CORE = 0xFFD2C4, EMBER_RED = 0xFF5A3A;
    /** Flame shader shapes. */
    private static final int EMBER = 2;
    private static final int TONGUES = 6, ORBITERS = 3;
    /** Ticks the ball takes to swell to full size. */
    private static final float SWELL_TICKS = 6.0F;

    private FlamePaintHeldGeometry() {}

    static boolean anchored(Form form) {
        return form == Form.FLAME_PAINT_HELD;
    }

    /** The ball at {@code head} (an offset from the feet), sized by the caster's scale and kept small in first person. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer flame, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha, CasterFrame frame, Vec3 head) {
        if (alpha <= 0 || head == null) return;
        int seed = Math.floorMod(packet.entityId() * 31, 113);
        double swell = HemoEasing.smoothstep(Math.min(1.0F, age / SWELL_TICKS));
        double s = frame.scale() * swell;
        if (s <= 1e-3) return;
        double breath = 1.0 + 0.08 * Math.sin(time * 0.5 + seed);
        Vec3 centre;
        if (frame.firstPerson()) {
            // The first-person Staff fills the corner of the view and would bury the ball: draw it pulled toward the eye,
            // which keeps it over the head on screen but in front of the model, and a little smaller there.
            Vec3 toEye = eye.subtract(head);
            centre = head.add(toEye.normalize().scale(Math.min(0.35, toEye.length() * 0.4)));
            s *= 0.7;
        } else {
            // Above the spiral head rather than inside it.
            centre = head.add(0.0, 0.16 * s, 0.0);
        }
        float a = alpha;

        // 1. Core: a hot pale heart inside a wider red glow.
        card(p, flame, centre, right, up, 0.32 * s * breath, 0.32 * s * breath, EMBER, seed, EMBER_RED, a * 0.75F);
        card(p, flame, centre, right, up, 0.15 * s * breath, 0.15 * s * breath, EMBER, seed + 1, CORE, a);

        // 2. Tongues: roots spread round the ball's lower half, licking up and out, each on its own flicker.
        for (int i = 0; i < TONGUES; i++) {
            double angle = i * 2.39996 + time * 0.03 + seed;
            double around = 0.12 * s;
            Vec3 root = centre.add(Math.cos(angle) * around, -0.08 * s, Math.sin(angle) * around);
            Vec3 lean = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).scale(0.08);
            double height = (0.28 + 0.14 * ThermalMotion.random(seed, i)) * s
                    * (0.8 + 0.25 * Math.sin(time * 0.9 + i * 1.7 + seed));
            ThermalGeometry.flameRibbon(p, flame, ThermalGeometry.tongue(root, lean, height, time, seed + 10 + i), eye,
                    0.08 * s, seed + 10 + i, a * 0.95F);
        }

        // 3. Embers: a few sparks circling the ball and rising off it, never crowding the view in first person.
        if (!frame.firstPerson()) {
            for (int i = 0; i < ORBITERS; i++) {
                double cycle = (time * 0.04 + i / (double) ORBITERS + seed * 0.05) % 1.0;
                double angle = time * 0.12 + i * Math.PI * 2 / ORBITERS;
                Vec3 at = centre.add(Math.cos(angle) * 0.24 * s, cycle * 0.45 * s, Math.sin(angle) * 0.24 * s);
                card(p, flame, at, right, up, 0.05 * s, 0.05 * s, EMBER, seed + 30 + i, CORE, a * (float) (1.0 - cycle));
            }
        }
    }
}
