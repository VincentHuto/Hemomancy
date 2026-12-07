package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * A pool drawing back from its spiller (ground blood, stage 2): blood of the opposite of their strongest Temper shrinks
 * from them as they come near. Small and quiet, lying flat on the pool's own surface (floor, wall or ceiling): the near
 * edge's wet rim pulls in and fades, and two thin ripples run out across the far side, away from the spiller, over the
 * cue's 20 ticks. Drawn from one {@code BLOOD_RECOIL} burst (from the pool's anchor to the spiller's feet, radius the
 * pool's drawn radius, count its facing). Points are offsets from the anchor.
 */
final class BloodRecoilGeometry {
    private static final int RIM = 0x6A0C18, RIPPLE = 0x8A1424, SHEEN = 0xFFD2C4;
    /** How far off the surface the look lies, over the pool itself. */
    private static final double LIFT = 0.006;
    /** The near rim spans this many degrees either side of the spiller, the ripples this many either side of away. */
    private static final double RIM_SPAN = 70.0, RIPPLE_SPAN = 55.0;
    /** How far the near edge pulls in, as a share of the radius. */
    private static final double DRAW_BACK = 0.35;
    private static final int SEGMENTS = 10, RIPPLES = 2;

    private BloodRecoilGeometry() {}

    static boolean handles(Form form) {
        return form == Form.BLOOD_RECOIL;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, float age, float alpha) {
        double radius = packet.radius();
        double life = Math.max(1, packet.ticks());
        if (alpha <= 0 || radius <= 1e-3 || age > life) return;
        Direction facing = Direction.from3DDataValue(Math.floorMod(packet.count(), 6));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        Vec3 u = facing.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 w = facing.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        // Toward the spiller, flattened onto the pool's plane.
        Vec3 toward = packet.to().subtract(packet.from());
        toward = u.scale(toward.dot(u)).add(w.scale(toward.dot(w)));
        toward = toward.lengthSqr() < 1e-6 ? u : toward.normalize();
        Vec3 side = new Vec3(toward.dot(u), 0, toward.dot(w));
        Vec3 across = u.scale(-side.z).add(w.scale(side.x));
        Vec3 lift = normal.scale(LIFT);
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double t = Math.min(1.0, age / life);
        double drawn = HemoEasing.easeOutCubic(Math.min(1.0, t * 2.0));
        float fade = (float) (1.0 - HemoEasing.smoothstep(Math.max(0.0, (t - 0.45) / 0.55)));

        // 1. The near rim: the wet edge facing the spiller pulls in toward the centre and dulls as it goes.
        double rimRadius = radius * (1.0 - DRAW_BACK * drawn);
        arc(p, v, lift.add(lift), toward, across, rimRadius, radius * 0.07, RIM_SPAN, seed, RIM, alpha * 0.55F * fade);
        arc(p, v, lift.add(lift).add(lift), toward, across, rimRadius - radius * 0.02, radius * 0.018, RIM_SPAN * 0.8, seed + 1,
                SHEEN, alpha * 0.22F * fade);

        // 2. The ripples: two thin rings running out across the far side, away from the spiller, one after the other.
        Vec3 away = toward.scale(-1);
        for (int i = 0; i < RIPPLES; i++) {
            double local = Math.max(0.0, Math.min(1.0, (t - i * 0.18) / 0.7));
            if (local <= 0.0) continue;
            double ripple = radius * (0.55 + 0.6 * HemoEasing.easeOutCubic(local));
            float a = (float) (alpha * 0.45F * Math.sin(local * Math.PI));
            arc(p, v, lift.add(lift), away, across, ripple, radius * 0.03, RIPPLE_SPAN, seed + 4 + i, RIPPLE, a);
        }
    }

    /** A flat band on the plane, {@code width} wide at {@code radius}, spanning {@code span} degrees either side of {@code mid}. */
    private static void arc(PoseStack p, VertexConsumer v, Vec3 lift, Vec3 mid, Vec3 across, double radius, double width,
            double span, int seed, int color, float alpha) {
        if (alpha <= 0.002F || radius <= width) return;
        Vec3 previousIn = null, previousOut = null;
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = Math.toRadians(-span + 2 * span * i / SEGMENTS);
            Vec3 dir = mid.scale(Math.cos(angle)).add(across.scale(Math.sin(angle)));
            // The band thins toward its ends, so it reads as an edge and never as a cut-off strip.
            double taper = Math.sin(Math.PI * i / SEGMENTS);
            double half = width * 0.5 * (0.35 + 0.65 * taper);
            Vec3 in = lift.add(dir.scale(radius - half)), out = lift.add(dir.scale(radius + half));
            if (previousIn != null) surface(p, v, previousIn, in, out, previousOut, RIBBON, seed, color, alpha);
            previousIn = in;
            previousOut = out;
        }
    }
}
