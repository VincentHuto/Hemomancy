package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ANIMUS_FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ANIMUS_SLASH;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.FOCUS;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.POOL;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIBBON;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.RIPPLE;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.WISP;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.surface;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusWakingRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A woken Animus pool's major (ground blood, stage 3): the hearts it tears loose and their ruptures.
 * <ul>
 * <li><b>A crawling heart</b>, keyed to the body it seeks and replaying the server's crawl (the same step, from where it
 * left the pool toward the body): it tears out of the pool on a rope of blood that stretches and parts (0 to 5 ticks),
 * then drags itself over the ground on vessel legs that reach ahead, plant and haul, beating hard (two beats a second),
 * its aorta stubs curling off its top, a dark smear behind it.</li>
 * <li><b>The rupture</b>, a burst at the body's middle: the heart's chambers blow out of the body with a hot flash,
 * torn vessels whip out and hang, a sphere of spray streaks away and falls, a ring of blood runs out round the body,
 * and a clotted haze lingers. Each level of Pressure spent makes it larger and wetter.</li>
 * </ul>
 * Points are offsets from the cue's origin: the body's feet for the heart, the body's middle for the rupture.
 */
final class CrawlingHeartGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final double GOLDEN = 2.39996;
    /** The heart's tear from the pool, and its beat in ticks. */
    private static final double TEAR = 5.0, BEAT = 10.0;
    private static final int LEGS = 6, SMEAR = 6;
    /** The rupture's timeline, in ticks. */
    private static final double FLASH = 5.0, WHIP = 9.0;

    private CrawlingHeartGeometry() {}

    static boolean handles(Form form) {
        return form == Form.CRAWLING_HEART || form == Form.HEART_RUPTURE;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up, Vec3 origin,
            double time, float age, float alpha, @Nullable Entity body) {
        if (alpha <= 0) return;
        if (packet.form() == Form.HEART_RUPTURE) rupture(packet, p, blood, eye, right, up, time, age, alpha);
        else if (body != null) crawl(packet, p, blood, eye, right, up, origin, time, age, alpha, body);
    }

    // ── The crawl ──

    private static void crawl(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            Vec3 origin, double time, float age, float alpha, Entity body) {
        Direction facing = Direction.from3DDataValue(AnimusWakingRules.facingOf(packet.count()));
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal());
        int seed = Math.floorMod(AnimusWakingRules.heartSeed(packet.count()) * 37, 113);
        // The server's crawl, replayed from where the heart left toward where its body is now.
        AABB box = body.getBoundingBox().inflate(AnimusWakingRules.HEART_REACH);
        Vec3 aim = AnimusWakingRules.heartAim(body.position(), body.getBbHeight());
        Vec3 start = packet.to();
        Vec3 at = start;
        List<Vec3> path = new ArrayList<>();
        path.add(at);
        int steps = (int) Math.floor(age);
        Vec3 next = at;
        for (int k = 0; k <= steps && k < AnimusWakingRules.HEART_LIFE_TICKS; k++) {
            if (box.contains(at)) break;
            next = AnimusWakingRules.crawl(at, aim);
            if (k == steps) break;
            at = next;
            path.add(at);
        }
        Vec3 here = box.contains(at) ? at : at.lerp(next, age - steps);
        Vec3 centre = here.subtract(origin);
        Vec3 motion = aim.subtract(here);
        motion = new Vec3(motion.x, 0, motion.z);
        motion = motion.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : motion.normalize();
        Vec3 side = new Vec3(-motion.z, 0, motion.x);
        double beat = Math.exp(-Math.pow(((time + seed) % BEAT) / 1.2, 2)) + 0.6 * Math.exp(-Math.pow(((time + seed) % BEAT - 2.4) / 1.2, 2));
        double size = 0.4 * (1.0 + 0.22 * beat);
        Vec3 heart = centre.add(0, size * 0.55, 0);

        // 1. The tear: a rope of blood from the pool's mouth to the heart, stretching and parting.
        if (age < TEAR) {
            double part = age / TEAR;
            Vec3 mouth = start.subtract(origin).subtract(normal.scale(0.08));
            List<Vec3> rope = new ArrayList<>(6);
            for (int k = 0; k <= 5; k++) {
                double s = k / 5.0;
                rope.add(mouth.lerp(heart, s).add(0, -0.15 * Math.sin(Math.PI * s) * part, 0));
            }
            ribbonPath(p, blood, rope, eye, 0.12 * (1.0 - part) + 0.02, 0.03, RIBBON, seed, CLOT, alpha * (float) (1.0 - part));
            card(p, blood, mouth.add(normal.scale(0.1)), right, up, 0.35 * (1 - part) + 0.1, 0.35 * (1 - part) + 0.1, ANIMUS_FOCUS,
                    seed + 1, CLOT, alpha * (float) (1.0 - part));
        }
        // 2. The smear it drags behind it.
        List<Vec3> smear = new ArrayList<>(SMEAR);
        for (int i = Math.max(0, path.size() - SMEAR); i < path.size(); i++) {
            Vec3 point = path.get(i).subtract(origin);
            smear.add(new Vec3(point.x, Math.min(point.y, centre.y) + 0.03, point.z));
        }
        smear.add(new Vec3(centre.x, centre.y + 0.03, centre.z));
        if (smear.size() >= 2) ribbonPath(p, blood, smear, eye, 0.04, 0.16, RIBBON, seed + 2, CLOT, alpha * 0.85F);
        // 3. Sinew: vessel legs reaching ahead, planting and hauling, three to a side, out of step.
        for (int i = 0; i < LEGS; i++) {
            double sideOf = i < LEGS / 2 ? -1 : 1;
            int row = i % (LEGS / 2);
            double gait = ((time * 0.18 + row * 0.33 + (sideOf > 0 ? 0.5 : 0.0)) % 1.0);
            double reach = 0.12 + 0.28 * gait;
            Vec3 root = heart.add(side.scale(sideOf * size * 0.55)).add(motion.scale((row - 1) * size * 0.4)).add(0, -size * 0.2, 0);
            Vec3 foot = centre.add(side.scale(sideOf * (size * 0.9 + 0.12))).add(motion.scale((row - 1) * 0.18 + reach)).add(0, 0.02, 0);
            Vec3 knee = root.lerp(foot, 0.5).add(side.scale(sideOf * 0.1)).add(0, 0.14 + 0.08 * Math.sin(Math.PI * gait), 0);
            ribbonPath(p, blood, List.of(root, knee, foot), eye, 0.045, 0.015, RIBBON, seed + 10 + i, CLOT, alpha);
            card(p, blood, foot, right, up, 0.035, 0.035, FOCUS, seed + 20 + i, TINT, alpha);
        }
        // 4. Shell and knots: the heart itself, two glossy lobes over a pointed body, lit from within on the beat.
        card(p, blood, heart, right, up, size * 2.2, size * 2.0, ANIMUS_FOCUS, seed + 30, CLOT, alpha * (0.3F + 0.35F * (float) beat));
        card(p, blood, heart.add(0, -size * 0.35, 0), right, up, size * 0.62, size * 0.72, FOCUS, seed + 31, TINT, alpha);
        card(p, blood, heart.add(right.scale(-size * 0.36)).add(up.scale(size * 0.12)), right, up, size * 0.55, size * 0.52, FOCUS,
                seed + 32, TINT, alpha);
        card(p, blood, heart.add(right.scale(size * 0.36)).add(up.scale(size * 0.12)), right, up, size * 0.55, size * 0.52, FOCUS,
                seed + 33, TINT, alpha);
        card(p, blood, heart.add(right.scale(size * 0.2)).add(up.scale(-size * 0.25)), right, up, size * 0.35, size * 0.35, FOCUS,
                seed + 34, CLOT, alpha * 0.9F);
        card(p, blood, heart.add(right.scale(-size * 0.3)).add(up.scale(size * 0.2)), right, up, size * 0.22, size * 0.22, ANIMUS_FOCUS,
                seed + 35, CORE, alpha * (0.4F + 0.6F * (float) beat));
        // 5. The aorta and its stubs, curling off the top, and the vessels wrapping it.
        for (int i = 0; i < 3; i++) {
            double lean = (i - 1) * 0.5;
            Vec3 base = heart.add(right.scale((i - 1) * size * 0.3)).add(up.scale(size * 0.45));
            List<Vec3> stub = new ArrayList<>(5);
            for (int k = 0; k <= 4; k++) {
                double s = k / 4.0;
                double curl = Math.sin(time * 0.3 + i * 1.7 + seed) * 0.05 * s;
                stub.add(base.add(right.scale((lean * s + curl) * size)).add(up.scale(s * size * (0.6 + 0.15 * i)))
                        .add(motion.scale(-s * s * size * 0.4)));
            }
            ribbonPath(p, blood, stub, eye, 0.06 * (1 + 0.3 * beat), 0.03, RIBBON, seed + 40 + i, CLOT, alpha);
        }
        for (int i = 0; i < 2; i++) {
            List<Vec3> wrap = new ArrayList<>(7);
            for (int k = 0; k <= 6; k++) {
                double s = k / 6.0;
                double a = s * Math.PI + i * 0.8 + seed;
                wrap.add(heart.add(right.scale(Math.cos(a) * size * 0.6)).add(up.scale(Math.sin(a) * size * 0.5 - 0.1 * size * i)));
            }
            ribbonPath(p, blood, wrap, eye, 0.02 * (1 + 0.5 * beat), 0.012, RIBBON, seed + 50 + i, CLOT, alpha);
        }
        // 6. Motion: drops beaten off it on each beat.
        for (int i = 0; i < 3; i++) {
            double cycle = ((time + seed) % BEAT) / BEAT;
            double angle = i * GOLDEN + Math.floor((time + seed) / BEAT);
            Vec3 drop = heart.add(Math.cos(angle) * size * (0.6 + cycle), 0.15 * cycle - 0.5 * cycle * cycle, Math.sin(angle) * size * (0.6 + cycle));
            card(p, blood, drop, right, up, 0.035, 0.045, FOCUS, seed + 60 + i, TINT, alpha * (float) (1.0 - cycle));
        }
    }

    // ── The rupture ──

    private static void rupture(ManipulationVisualPacket packet, PoseStack p, VertexConsumer blood, Vec3 eye, Vec3 right, Vec3 up,
            double time, float age, float alpha) {
        double life = Math.max(WHIP + 1, packet.ticks());
        if (age >= life) return;
        int levels = Math.max(0, packet.count() - 1);
        double scale = 1.0 + 0.18 * levels;
        double half = Math.max(0.3, packet.radius());
        double r = (0.9 + half) * scale;
        int seed = Math.floorMod((int) (packet.from().x * 31 + packet.from().z * 17 + packet.from().y * 7), 113);
        double settle = HemoEasing.smoothstep(Math.max(0.0, (age - 12) / (life - 12)));
        float body = alpha * (float) (1.0 - settle);

        // 1. The flash: a hot blow inside the body, and a dark burst over it.
        if (age < FLASH + 2) {
            double flash = 1.0 - age / (FLASH + 2);
            card(p, blood, Vec3.ZERO, right, up, r * (0.9 + 0.8 * (1 - flash)), r * (0.9 + 0.8 * (1 - flash)), ANIMUS_FOCUS, seed, CLOT,
                    alpha * (float) flash * 0.9F);
            card(p, blood, Vec3.ZERO, right, up, 0.8 * scale * (0.5 + flash), 0.8 * scale * (0.5 + flash), ANIMUS_FOCUS, seed + 1, CORE,
                    alpha * (float) flash);
        }
        // 2. The chambers: four glossy shreds of the heart blown out and falling.
        for (int i = 0; i < 4; i++) {
            Vec3 at = spray(i, seed, age, r * 0.9, 0.0);
            double s = 0.3 * scale * (1.0 - 0.5 * settle);
            card(p, blood, at, right, up, s, s * 0.85, FOCUS, seed + 10 + i, i % 2 == 0 ? TINT : CLOT, body);
        }
        // 3. Sinew: torn vessels whipping out, then hanging limp.
        int vessels = 6 + 2 * Math.min(3, levels);
        for (int i = 0; i < vessels; i++) {
            Vec3 tip = spray(i + 7, seed, Math.min(age, WHIP), r * 0.85, 0.0);
            double limp = HemoEasing.smoothstep(Math.max(0.0, (age - WHIP) / 8.0));
            Vec3 mid = tip.scale(0.5).add(0, 0.25 * (1 - limp) - 0.3 * limp, 0);
            Vec3 end = tip.add(0, -0.4 * limp, 0);
            ribbonPath(p, blood, List.of(Vec3.ZERO, mid, end), eye, 0.1 * scale, 0.015, RIBBON, seed + 20 + i, i % 2 == 0 ? CLOT : TINT, body);
        }
        // 4. Motion: a sphere of spray, each drop trailing a streak, falling.
        int drops = 14 + 4 * Math.min(3, levels);
        for (int i = 0; i < drops; i++) {
            Vec3 head = spray(i + 20, seed, age, r, 0.02);
            Vec3 tail = spray(i + 20, seed, Math.max(0.0, age - 1.5), r, 0.02);
            float a = alpha * (float) Math.max(0.0, 1.0 - age / (life * 0.85));
            ribbonPath(p, blood, List.of(tail, tail.lerp(head, 0.5), head), eye, 0.03, 0.05, ANIMUS_SLASH, seed + 40 + i, CLOT, a);
            card(p, blood, head, right, up, 0.05, 0.06, FOCUS, seed + 80 + i, TINT, a);
        }
        // 5. The ring: blood running out round the body over the ground.
        double ringT = HemoEasing.easeOutCubic(Math.min(1.0, age / 12.0));
        double ring = r * (0.4 + 1.1 * ringT) / 0.76;
        Vec3 floor = new Vec3(0, -Math.max(0.3, packet.to().y - packet.from().y) + 0.04, 0);
        surface(p, blood, floor.add(-ring, 0, -ring), floor.add(ring, 0, -ring), floor.add(ring, 0, ring), floor.add(-ring, 0, ring),
                RIPPLE, seed + 120, TINT, alpha * (float) (1.0 - ringT));
        double inner = ring * 0.7;
        surface(p, blood, floor.add(-inner, 0.002, -inner), floor.add(inner, 0.002, -inner), floor.add(inner, 0.002, inner),
                floor.add(-inner, 0.002, inner), RIPPLE, seed + 121, CORE, alpha * (float) (1.0 - ringT));
        // The splash it leaves under the body, spreading and darkening.
        double splash = r * (0.3 + 0.55 * ringT);
        surface(p, blood, floor.add(-splash, 0.004, -splash), floor.add(splash, 0.004, -splash), floor.add(splash, 0.004, splash),
                floor.add(-splash, 0.004, splash), POOL, seed + 122, CLOT, body * 0.85F);
        // 6. The haze: clotted wisps that linger and drift up.
        for (int i = 0; i < 5; i++) {
            double angle = i * 1.26 + seed;
            double drift = age * 0.03;
            Vec3 at = new Vec3(Math.cos(angle) * r * 0.35, drift + 0.1 * i, Math.sin(angle) * r * 0.35);
            card(p, blood, at, right, up, 0.35 + 0.3 * settle, 0.35 + 0.3 * settle, WISP, seed + 130 + i, CLOT,
                    alpha * (float) (0.45 * Math.sin(Math.PI * Math.min(1.0, age / life))));
        }
    }

    /** Where shred or drop {@code i} sits {@code age} ticks after the rupture: flung outward and up, then falling. */
    private static Vec3 spray(int i, int seed, double age, double radius, double gravity) {
        double spin = ThermalMotion.random(seed, i) * Math.PI * 2;
        double rise = ThermalMotion.random(seed, i + 41) * 2 - 1;
        double h = Math.sqrt(1 - rise * rise);
        Vec3 heading = new Vec3(Math.cos(spin) * h, rise * 0.7 + 0.3, Math.sin(spin) * h).normalize();
        double speed = radius * 0.42 * (0.5 + 0.5 * ThermalMotion.random(seed, i + 83));
        return heading.scale(speed * (1 - Math.exp(-age * 0.35)) / 0.35).add(0, -(0.012 + gravity) * age * age, 0);
    }
}
