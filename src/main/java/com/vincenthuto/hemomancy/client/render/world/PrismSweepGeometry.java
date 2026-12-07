package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.CORE;
import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.GOLD;
import static com.vincenthuto.hemomancy.client.render.world.LensPoolGeometry.TINT;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.SLASH;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WHITE_BEAM;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A woken Lux pool's prism sweep (ground blood, stage 3), on the Lux material. Not a beam from a hand and not a pane: a
 * three-sided prism of light stands up out of the pool, turns once, and the light it throws splits as it leaves it.
 * <ul>
 * <li><b>The prism</b> (the facing cue, at the pool): three bright edges and their two triangles, rising out of the blood
 * 0 to 4 ticks and turning a full circle over the cue; a fan of split light sweeps round the pool with it, white, gold
 * and rose bands spreading apart toward the reach; a ring of light runs out over the ground.</li>
 * <li><b>A ray</b> ({@code rayCue(index)}, from the prism to a lit body): three bands that leave the prism apart and
 * converge on the body, a white core along them, a splash and a ring where they meet; struck one after another by index.</li>
 * </ul>
 * Points are offsets from the cue's start.
 */
final class PrismSweepGeometry {
    private static final double RISE_TICKS = 4.0, RAY_DELAY = 2.0;

    private PrismSweepGeometry() {}

    static boolean handles(Form form) {
        return form == Form.PRISM_SWEEP;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0 || age >= Math.max(1, packet.ticks())) return;
        if (LuxWakingRules.rayCueOf(packet.count())) ray(packet, p, v, eye, right, up, age, alpha);
        else prism(packet, p, v, eye, right, up, age, alpha);
    }

    /** The prism standing up out of the pool and turning, the split fan sweeping round with it. */
    private static void prism(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        double life = Math.max(1, packet.ticks());
        double t = age / life;
        TurnedPoolFrame f = new TurnedPoolFrame(Direction.from3DDataValue(LuxWakingRules.facingOf(packet.count())));
        Vec3 rise = f.rise();
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double grown = HemoEasing.smoothstep(HemoEasing.clamp01(age / RISE_TICKS));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.55) / 0.45)));
        double turn = HemoEasing.easeInOutCubic(HemoEasing.clamp01(age / (life * 0.8))) * Math.PI * 2 + seed;
        double reach = Math.max(1.0, packet.radius());
        double half = 0.42, tall = 1.25 * grown;
        // 1. The prism: three edges standing up, and the triangles at its foot and its head.
        List<Vec3> foot = new ArrayList<>(4), head = new ArrayList<>(4);
        for (int i = 0; i <= 3; i++) {
            double angle = turn + i * Math.PI * 2 / 3;
            Vec3 at = f.out(angle).scale(half).add(f.normal.scale(0.25));
            foot.add(at);
            head.add(at.add(rise.scale(tall)));
        }
        for (int i = 0; i < 3; i++) {
            ribbonPath(p, v, List.of(foot.get(i), head.get(i)), eye, 0.14, RIBBON, seed + i, TINT, fade);
            card(p, v, head.get(i), right, up, 0.12, 0.12, FOCUS, seed + 5 + i, CORE, fade);
        }
        ribbonPath(p, v, foot, eye, 0.07, RIBBON, seed + 10, GOLD, fade);
        ribbonPath(p, v, head, eye, 0.07, RIBBON, seed + 11, TINT, fade);
        Vec3 heart = rise.scale(0.25 + tall * 0.5);
        card(p, v, heart, right, up, 0.9, tall * 0.7 + 0.3, POOL, seed + 12, TINT, fade * 0.8F);
        card(p, v, heart, right, up, 0.35 + 0.3 * (1 - grown), 0.35 + 0.3 * (1 - grown), FOCUS, seed + 13, TINT, alpha);
        // 2. The split fan sweeping round with it: three bands leaving the prism together and spreading toward the reach.
        if (grown > 0.5) {
            int[] spectrum = {TINT, GOLD, CORE};
            for (int fan = 0; fan < 2; fan++) {
                double heading = turn + fan * Math.PI;
                for (int s = 0; s < 3; s++) {
                    double spread = (s - 1) * 0.16;
                    Vec3 start = heart;
                    Vec3 end = f.out(heading + spread).scale(reach).add(rise.scale(0.5 + 0.2 * s));
                    ribbonPath(p, v, List.of(start, start.lerp(end, 0.5), end), eye, 0.12, 0.45, BEAM, seed + 20 + fan * 3 + s, spectrum[s],
                            fade * 0.75F);
                }
                Vec3 end = f.out(heading).scale(reach).add(rise.scale(0.7));
                ribbonPath(p, v, List.of(heart, end), eye, 0.14, 0.05, WHITE_BEAM, seed + 30 + fan, TINT, fade);
            }
        }
        // 3. A ring of light running out over the ground.
        double run = HemoEasing.easeOutCubic(HemoEasing.clamp01(age / (life * 0.6)));
        card(p, v, f.normal.scale(0.05), f.u, f.w, reach * run * 1.2, reach * run * 1.2, RIPPLE, seed + 40, TINT, fade * (float) (1 - run * 0.6));
        card(p, v, f.normal.scale(0.06), f.u, f.w, reach * run, reach * run, RIPPLE, seed + 41, GOLD, fade * (float) (1 - run * 0.6));
    }

    /** One ray: three bands leaving the prism apart and converging on the body, a core, a splash where they meet. */
    private static void ray(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up,
            float age, float alpha) {
        int index = LuxWakingRules.rayIndex(packet.count());
        double local = age - RAY_DELAY * index;
        if (local < 0) return;
        double life = Math.max(1, packet.ticks() - RAY_DELAY * index);
        double t = local / life;
        Vec3 end = packet.to().subtract(packet.from());
        double length = end.length();
        if (length < 0.2) return;
        int seed = Math.floorMod((int) (packet.to().x * 23 + packet.to().z * 41) + index * 7, 113);
        double reach = HemoEasing.easeOutCubic(HemoEasing.clamp01(local / 3.0));
        float fade = alpha * (float) (1.0 - HemoEasing.smoothstep(HemoEasing.clamp01((t - 0.4) / 0.6)));
        Vec3 side = LuxUmbraGeometry.facingSide(end.scale(1.0 / length), eye.subtract(end.scale(0.5)));
        Vec3 lift = end.scale(1.0 / length).cross(side).normalize();
        Vec3 tip = end.scale(reach);
        int[] spectrum = {TINT, GOLD, CORE};
        for (int s = 0; s < 3; s++) {
            Vec3 apart = side.scale((s - 1) * 0.22).add(lift.scale(0.06 * (s == 1 ? 1 : -1)));
            Vec3 mid = end.scale(0.35 * reach).add(apart);
            ribbonPath(p, v, List.of(apart.scale(0.3), mid, tip), eye, 0.2, 0.14, BEAM, seed + s, spectrum[s], fade * 0.85F);
        }
        ribbonPath(p, v, List.of(Vec3.ZERO, tip), eye, 0.16, 0.08, WHITE_BEAM, seed + 5, TINT, fade);
        if (reach < 0.99) {
            card(p, v, tip, right, up, 0.3, 0.3, FOCUS, seed + 6, TINT, alpha);
            return;
        }
        float flash = (float) Math.max(0.0, 1.0 - (local - 3.0) / 5.0);
        double w = Math.max(0.3, packet.radius());
        card(p, v, tip, right, up, 0.5 + 0.6 * flash, 0.5 + 0.6 * flash, FOCUS, seed + 7, TINT, fade * Math.max(flash, 0.4F));
        card(p, v, tip, right, up, w * 3.0, w * 3.0, RIPPLE, seed + 8, GOLD, fade);
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + seed;
            Vec3 out = right.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            ribbonPath(p, v, List.of(tip.add(out.scale(0.15)), tip.add(out.scale(0.5 + 0.5 * flash))), eye, 0.05, 0.006, SLASH, seed + 10 + i,
                    i % 2 == 0 ? TINT : GOLD, fade);
        }
    }
}
