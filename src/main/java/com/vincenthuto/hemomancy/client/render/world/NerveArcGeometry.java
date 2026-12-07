package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One leg of a woken Ductilis arc (ground blood, stage 3): the nerve the bolt runs along, drawn under the yellow-white
 * bolt {@code DuctilisLightningEffects} throws over it, on the Ductilis nerve material. Not a beam and not a tendon: a
 * bundle of nerve fibre strung for an instant from where the leg leaves to the body it strikes. Back to front:
 * <ol>
 * <li><b>Hillock</b> (the first leg only): rootlets drawn up out of the pool from a ring round the leg's base, converging
 * into a bright knot where the fibre leaves;</li>
 * <li><b>Sheath</b>: a faint glow round the fibre;</li>
 * <li><b>Fibre</b>: two braided strands, a pale core between them, kinked every half block and re-kinked as it holds;</li>
 * <li><b>Nodes</b>: a bead at every kink, flaring one after another as the pulse runs out along it;</li>
 * <li><b>Synapse</b>: at the struck body the fibre splits into a terminal arbor wrapping it, a crackle and a flash.</li>
 * </ol>
 * Timeline: the fibre strikes out 0 to 2 ticks, holds bright 2 to 7 with the pulse running, frays 7 to its end (widths
 * grow, alpha falls, it drifts up). Points are offsets from the leg's start.
 */
final class NerveArcGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4, BOLT = LiveNetGeometry.BOLT;
    /** Ductilis shader shapes. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3, STREAK = 4;
    private static final double STRIKE_TICKS = 2.0, HOLD_TICKS = 8.0, KINK_SPACING = 0.5;

    private NerveArcGeometry() {}

    static boolean handles(Form form) {
        return form == Form.NERVE_ARC;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 eye, Vec3 right, Vec3 up, double time,
            float age, float alpha) {
        if (alpha <= 0) return;
        double life = Math.max(HOLD_TICKS + 1, packet.ticks());
        if (age >= life) return;
        Vec3 end = packet.to().subtract(packet.from());
        double length = end.length();
        if (length < 0.2) return;
        int leg = DuctilisWakingRules.legOf(packet.count());
        int seed = Math.floorMod(DuctilisWakingRules.legSeed(packet.count()) * 7 + leg, 1000);
        double reach = HemoEasing.easeOutCubic(Math.min(1.0, age / STRIKE_TICKS));
        double fray = HemoEasing.smoothstep(HemoEasing.clamp01((age - HOLD_TICKS) / (life - HOLD_TICKS)));
        float bright = alpha * (float) (1.0 - fray);
        float flash = (float) Math.max(0.0, 1.0 - Math.abs(age - STRIKE_TICKS) / 2.5);
        Vec3 drift = new Vec3(0, 0.35 * fray * fray, 0);
        Vec3 axis = end.scale(1.0 / length);
        Vec3[] basis = basis(axis);

        // 1. The hillock: rootlets drawn up out of the pool into the fibre's base.
        if (leg == 0) {
            double spread = Math.max(0.35, packet.radius() * 0.9);
            Vec3 knot = axis.scale(Math.min(0.45, length * 0.2));
            for (int i = 0; i < 7; i++) {
                double angle = i * Math.PI * 2 / 7 + seed;
                Vec3 foot = basis[0].scale(Math.cos(angle) * spread).add(basis[1].scale(Math.sin(angle) * spread)).subtract(axis.scale(0.05));
                Vec3 bend = foot.lerp(knot, 0.5).add(basis[0].scale(LiveNetGeometry.hash(seed, i) * 0.08));
                ribbonPath(p, v, List.of(foot, bend, knot), eye, 0.2, 0.1, LINE, seed + 10 + i, NERVE, bright);
                ribbonPath(p, v, List.of(foot, bend, knot), eye, 0.07, 0.04, LINE, seed + 40 + i, CORE, bright);
                card(p, v, foot, right, up, 0.13, 0.13, SPARK, seed + 20 + i, CORE, bright);
            }
            card(p, v, knot, right, up, 0.35 + 0.35 * flash, 0.35 + 0.35 * flash, SPARK, seed + 30, CORE, alpha * Math.max(flash, 0.7F));
            card(p, v, knot, right, up, 0.6, 0.6, CRACKLE, seed + 32, NERVE, bright);
            card(p, v, knot, right, up, spread * 1.8, spread * 1.8, GLOW, seed + 31, BOLT, bright);
        }

        // 2-3. The fibre: two braided strands round a pale core, kinked, struck out to its reach.
        int kinks = Math.max(2, (int) Math.ceil(length / KINK_SPACING));
        int restring = (int) Math.floor(Math.max(0, age - STRIKE_TICKS) / 2.0);
        List<Vec3> core = new ArrayList<>(kinks + 1), left = new ArrayList<>(kinks + 1), rightStrand = new ArrayList<>(kinks + 1);
        double braid = 0.06 * (1 + fray * 1.5);
        for (int k = 0; k <= kinks; k++) {
            double t = k / (double) kinks;
            if (t > reach + 1e-6) break;
            double throwAt = 0.16 * Math.sin(t * Math.PI) * (1 + fray);
            Vec3 at = end.scale(t).add(basis[0].scale(LiveNetGeometry.hash(seed + restring, k) * throwAt))
                    .add(basis[1].scale(LiveNetGeometry.hash(seed + restring, k + 50) * throwAt)).add(drift.scale(Math.sin(t * Math.PI)));
            double twist = t * 9.0 + time * 0.5;
            Vec3 off = basis[0].scale(Math.cos(twist) * braid).add(basis[1].scale(Math.sin(twist) * braid));
            core.add(at);
            left.add(at.add(off));
            rightStrand.add(at.subtract(off));
        }
        if (core.size() >= 2) {
            ribbonPath(p, v, core, eye, 0.6 * (1 + fray), 0.45 * (1 + fray), GLOW, seed + 40, BOLT, bright);
            ribbonPath(p, v, core, eye, 0.2, 0.15, STREAK, seed + 44, BOLT, bright * 0.8F);
            ribbonPath(p, v, left, eye, 0.26 * (1 + fray), 0.18, LINE, seed + 41, NERVE, bright);
            ribbonPath(p, v, rightStrand, eye, 0.26 * (1 + fray), 0.18, LINE, seed + 42, NERVE, bright);
            ribbonPath(p, v, core, eye, 0.13, 0.09, LINE, seed + 43, CORE, bright * (0.7F + 0.3F * flash));
            // 4. The nodes, flaring one after another as the pulse runs out along the fibre.
            double pulse = (age - STRIKE_TICKS) / 3.0;
            for (int k = 1; k < core.size(); k++) {
                double t = k / (double) kinks;
                float lit = (float) Math.exp(-Math.pow((pulse - t) * 4.0, 2.0));
                card(p, v, core.get(k), right, up, 0.12 + 0.2 * lit, 0.12 + 0.2 * lit, SPARK, seed + 50 + k, CORE, bright * (0.6F + 0.4F * lit));
                if (lit > 0.3F) card(p, v, core.get(k), right, up, 0.35 * lit, 0.35 * lit, CRACKLE, seed + 90 + k, NERVE, bright * lit);
            }
            if (reach < 0.99) card(p, v, core.getLast(), right, up, 0.4, 0.4, SPARK, seed + 49, CORE, alpha);
        }

        // 5. The synapse: a terminal arbor wrapping the struck body, a crackle and a flash.
        if (reach >= 0.99) {
            Vec3 tip = end.add(drift);
            double wrap = 0.35 + Math.min(0.5, packet.radius());
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3 + seed;
                Vec3 out = basis[0].scale(Math.cos(angle)).add(basis[1].scale(Math.sin(angle))).add(axis.scale(0.4)).normalize();
                Vec3 mid = tip.add(out.scale(wrap * 0.55)).add(0, LiveNetGeometry.hash(seed, i + 70) * 0.1, 0);
                Vec3 last = tip.add(out.scale(wrap)).add(axis.scale(-0.15)).add(0, LiveNetGeometry.hash(seed, i + 80) * 0.25, 0);
                ribbonPath(p, v, List.of(tip, mid, last), eye, 0.18 * (1 + fray), 0.06, LINE, seed + 60 + i, NERVE, bright);
                card(p, v, last, right, up, 0.14, 0.14, SPARK, seed + 70 + i, CORE, bright);
            }
            card(p, v, tip, right, up, 0.9 * (0.6 + flash), 0.9 * (0.6 + flash), CRACKLE, seed + 80, NERVE, bright);
            card(p, v, tip, right, up, 0.45 + 0.5 * flash, 0.45 + 0.5 * flash, SPARK, seed + 81, CORE, alpha * Math.max(flash, 0.5F));
            card(p, v, tip, right, up, wrap * 2.2, wrap * 2.2, GLOW, seed + 82, BOLT, bright);
        }
    }

    /** Two unit vectors across {@code axis}. */
    private static Vec3[] basis(Vec3 axis) {
        Vec3 first = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        return new Vec3[] {first, first.cross(axis).normalize()};
    }
}
