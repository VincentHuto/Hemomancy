package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Hunger, Mortem's heavy family (blood moveset, stage 3): a tether of hyphal threads from the Staff's head into an
 * afflicted body. Back to front: the roots, one thin taut thread rooted at each affliction on the body (so how many it
 * carries reads at a glance); the braid, the threads twisting into one strand only in the third nearest the Staff, a
 * dark underside and a pale highlight; the beads, clots riding each pulse home along every thread and merging at the
 * braid; the mouths, hooked hyphae fanned into the body at each root, curling in. Nothing sags and nothing swallows:
 * it is not the Mycophant's siphon rope nor Carrion's communion tendril.
 *
 * <ul>
 * <li>{@code HUNGER_DRAW} keyed to the caster: the tether (latch 0 to 4, a bead each pulse); a burst of it from body
 * to body is a communion fork, rooted the same way on the forked body.</li>
 * <li>{@code HUNGER_BITE}: one thread strikes out from the Staff's head and hooks back (0 to 6).</li>
 * <li>{@code HUNGER_WRENCH}: the braid snaps taut (0 to 3), the roots tear out of the body with its blood (3 to 8),
 * and the threads fray (8 to 16); the execute tears more than the tear.</li>
 * </ul>
 * Rot on the Mortem flow material, blood and the pale highlight on the Animus flow material. Points are offsets from the
 * cue's origin: the caster's feet for the tether, the burst's {@code from} for the rest.
 */
public final class HungerDrawGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int ROT_FOCUS = 4;
    private static final int THREAD_SAMPLES = 8, BRAID_SAMPLES = 10;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    /** When each caster's tether cue last changed (a pulse refreshed it), for the bead it sends home. Render thread only. */
    private record Pulse(ManipulationVisualPacket packet, double at) {}

    private static final Map<Integer, Pulse> PULSES = new HashMap<>();

    private HungerDrawGeometry() {}

    /** Every pulse stamp is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        PULSES.clear();
    }

    static boolean handles(Form form) {
        return form == Form.HUNGER_DRAW || form == Form.HUNGER_BITE || form == Form.HUNGER_WRENCH;
    }

    /** The tether and its forks ride the caster's frame; the bite and the wrench are bursts in the world. */
    static boolean anchored(Form form) {
        return form == Form.HUNGER_DRAW;
    }

    /**
     * The tether, or a communion fork (a burst, entity -1). {@code head} is the held Staff's head as an offset from the
     * caster's feet ({@code feet}), or null when it was not drawn.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, Vec3 head, Vec3 feet, ClientLevel level,
            float partial) {
        if (alpha <= 0) return;
        if (packet.entityId() < 0) {
            fork(packet, p, rot, blood, camera, right, up, time, age, alpha, level, partial);
            return;
        }
        double s = frame.scale();
        Entity body = level == null ? null : level.getEntity(packet.count());
        if (body != null && body.isInvisible()) return;
        if (head == null) head = frame.hand();
        Vec3 centre = body == null ? packet.to().subtract(feet) : body.getPosition(partial).add(0, body.getBbHeight() * 0.5, 0).subtract(feet);
        double height = body == null ? 1.8 : body.getBbHeight(), width = body == null ? 0.6 : body.getBbWidth();
        int roots = MortemMovesetVisualRules.roots(Math.round(packet.radius()));
        int seed = Math.floorMod(packet.entityId() * 31 + packet.count(), 113);
        float latch = (float) HungerDrawRules.latch(age);
        float pulse = (float) MortemMovesetVisualRules.heartbeat(time);

        // The pulse the server just refreshed the cue with sends a bead home.
        Pulse stamp = PULSES.get(packet.entityId());
        if (stamp == null || stamp.packet() != packet) {
            stamp = new Pulse(packet, time);
            PULSES.put(packet.entityId(), stamp);
        }
        double bead = (time - stamp.at()) / HungerDrawRules.BEAD_TICKS;

        // In first person the head sits at the screen's edge: the braid starts a little out along the tether.
        Vec3 from = frame.firstPerson() ? head.lerp(centre, 0.12) : head;
        Vec3 braidEnd = from.lerp(centre, 1 - MortemMovesetVisualRules.BRAID_AT);
        List<Vec3> marks = marks(centre, height, width, from, roots, seed);

        // 1. Roots: one taut thread from the braid's end to each mark, grown out along the latch.
        for (int i = 0; i < marks.size(); i++) {
            List<Vec3> thread = taut(braidEnd, marks.get(i), latch, time, seed + i, 0.02 * s);
            ribbonPath(p, rot, thread, camera, 0.075 * s, 0.05 * s, RIBBON, seed + i, TINT, alpha);
            ribbonPath(p, blood, thread, camera, 0.022 * s, 0.016 * s, RIBBON, seed + 10 + i, CLOT, alpha * 0.85f);
        }

        // 2. Braid: the threads twisted into one strand over the third nearest the Staff, dark below and pale above.
        List<Vec3> core = new ArrayList<>(BRAID_SAMPLES + 1);
        for (int i = 0; i <= BRAID_SAMPLES; i++) core.add(from.lerp(braidEnd, Math.min(1, latch * 3) * i / (double) BRAID_SAMPLES));
        if (core.size() >= 2) {
            ribbonPath(p, rot, core, camera, 0.15 * s, 0.1 * s, RIBBON, seed + 20, TINT, alpha * (0.85f + 0.15f * pulse));
            for (int strand = 0; strand < 2; strand++) {
                List<Vec3> twist = new ArrayList<>(core.size());
                for (int i = 0; i < core.size(); i++) {
                    Vec3[] basis = basis(braidEnd.subtract(from));
                    double angle = i * 1.3 + strand * Math.PI + time * 0.25;
                    double radius = 0.05 * s;
                    twist.add(core.get(i).add(basis[0].scale(Math.cos(angle) * radius)).add(basis[1].scale(Math.sin(angle) * radius)));
                }
                if (strand == 0) ribbonPath(p, rot, twist, camera, 0.065 * s, 0.05 * s, RIBBON, seed + 21, CLOT, alpha);
                else ribbonPath(p, blood, twist, camera, 0.035 * s, 0.028 * s, RIBBON, seed + 22, CORE, alpha * 0.85f);
            }
        }

        // 3. Beads: a clot rides every thread home on each pulse, the clots merging at the braid's end.
        if (latch >= 1 && bead >= 0 && bead < 1) {
            double alongThreads = Math.min(1, bead / 0.6), alongBraid = Math.max(0, (bead - 0.6) / 0.4);
            if (alongBraid <= 0) {
                for (int i = 0; i < marks.size(); i++) {
                    Vec3 at = marks.get(i).lerp(braidEnd, HemoEasing.easeInOutCubic(alongThreads));
                    card(p, blood, at, right, up, 0.09 * s, 0.11 * s, FOCUS, seed + 30 + i, CLOT, alpha);
                }
            } else {
                double size = (0.1 + 0.025 * marks.size()) * s;
                Vec3 at = braidEnd.lerp(from, HemoEasing.easeInOutCubic(alongBraid));
                if (!frame.firstPerson() || alongBraid < 0.8)
                    card(p, blood, at, right, up, size, size * 1.2, FOCUS, seed + 40, CLOT, alpha);
            }
        }

        // 4. Mouths: hooked hyphae fanned into the body at each root, curling in, and the root's own clot.
        for (int i = 0; i < marks.size(); i++) mouth(p, rot, blood, camera, right, up, marks.get(i), centre, time, seed + 50 + i * 4, s * latch, alpha);
    }

    /** The bite and the wrench, bursts in the world from the cue's {@code from}. */
    static void burst(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera, Vec3 right,
            Vec3 up, double time, float age, float alpha, ClientLevel level, float partial) {
        if (alpha <= 0) return;
        if (packet.form() == Form.HUNGER_BITE) bite(packet, p, rot, blood, camera, right, up, time, age, alpha, level, partial);
        else if (packet.form() == Form.HUNGER_WRENCH) wrench(packet, p, rot, blood, camera, right, up, time, age, alpha);
    }

    /** The bite: one thread out from the Staff's head to the body and back, hooking at the far end. */
    private static void bite(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, ClientLevel level, float partial) {
        Entity body = level == null ? null : level.getEntity(packet.count());
        Vec3 target = body == null ? packet.to() : body.getPosition(partial).add(0, body.getBbHeight() * 0.5, 0);
        Vec3 line = target.subtract(packet.from());
        double reach = MortemMovesetVisualRules.bite(age);
        float a = alpha * (float) (1 - HemoEasing.smoothstep((age - HungerDrawRules.BITE_TICKS + 1.5) / 1.5));
        if (a <= 0.002f || line.lengthSqr() < 1e-4) return;
        int seed = Math.floorMod(packet.count() * 17, 113);
        Vec3 tip = line.scale(reach);
        List<Vec3> thread = taut(Vec3.ZERO, tip, 1, time, seed, 0.04);
        ribbonPath(p, rot, thread, camera, 0.12, 0.07, RIBBON, seed, TINT, a);
        ribbonPath(p, blood, thread, camera, 0.03, 0.02, RIBBON, seed + 1, CORE, a * 0.85f);
        // The hook at the thread's head opens on the way out and closes as it bites.
        double bitten = age >= MortemMovesetVisualRules.BITE_OUT ? 1 : 0;
        mouth(p, rot, blood, camera, right, up, tip, tip.add(line.normalize().scale(0.3)), time, seed + 4, 1.6 - 0.4 * bitten, a);
        if (age >= MortemMovesetVisualRules.BITE_OUT - 0.5 && age < MortemMovesetVisualRules.BITE_OUT + 2) {
            double flash = 0.42 * (1 - (age - MortemMovesetVisualRules.BITE_OUT + 0.5) / 2.5);
            card(p, blood, line, right, up, flash, flash, ANIMUS_FOCUS, seed + 9, CLOT, a);
        }
    }

    /** The wrench: the braid snaps taut, the roots tear out of the body with its blood, and the threads fray. */
    private static void wrench(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        Vec3 home = packet.to().subtract(packet.from());
        if (home.lengthSqr() < 1e-4) return;
        boolean execute = packet.count() == HungerDrawRules.WRENCH_EXECUTE;
        double height = Math.max(0.6, packet.radius());
        int seed = Math.floorMod(packet.from().hashCode(), 113);
        double taut = MortemMovesetVisualRules.taut(age), tear = MortemMovesetVisualRules.tear(age), fray = MortemMovesetVisualRules.wrenchFray(age);
        float a = alpha * (float) (1 - fray);
        if (a <= 0.002f) return;
        Vec3 toward = home.normalize();
        Vec3[] basis = basis(toward);

        // Taut: one thick strand from the body to the Staff's head, shivering until it locks.
        if (age < HungerDrawRules.WRENCH_TEAR) {
            double shiver = (1 - taut) * 0.08;
            List<Vec3> strand = new ArrayList<>(9);
            for (int i = 0; i <= 8; i++) {
                double t = i / 8.0;
                strand.add(home.scale(t).add(basis[0].scale(Math.sin(t * Math.PI) * Math.sin(time * 2.1 + i) * shiver)));
            }
            float snap = a * (float) (0.5 + 0.5 * taut) * (float) (1 - tear * 0.7);
            ribbonPath(p, rot, strand, camera, 0.18, 0.11, RIBBON, seed, TINT, snap);
            ribbonPath(p, blood, strand, camera, 0.04, 0.026, RIBBON, seed + 1, CORE, snap);
        }

        // Tear: the roots ripped out of the body along the strand, blood flung after them, and a burst of rot at the body.
        int roots = execute ? 6 : 4;
        for (int i = 0; i < roots; i++) {
            double angle = i * 2.39996 + seed;
            Vec3 out = basis[0].scale(Math.cos(angle)).add(basis[1].scale(Math.sin(angle))).normalize();
            Vec3 seat = out.scale(0.22).add(UP.scale((((i * 0.37 + seed * 0.01) % 1) - 0.5) * height * 0.5));
            double pulled = tear * (0.45 + 0.1 * (i % 3)) * home.length() * 0.4;
            Vec3 end = seat.add(toward.scale(pulled)).add(UP.scale(fray * 0.4));
            List<Vec3> root = List.of(seat.scale(1 - tear * 0.3), seat.lerp(end, 0.5).add(out.scale(0.08 * tear)), end);
            ribbonPath(p, rot, root, camera, 0.085 * (1 + fray), 0.035, RIBBON, seed + 10 + i, TINT, a);
            if (tear > 0) {
                mouth(p, rot, blood, camera, right, up, end, end.subtract(toward.scale(0.2)), time, seed + 20 + i * 4, 0.8, a * (float) tear);
                for (int d = 0; d < 2; d++) {
                    double flung = Math.max(0, age - HungerDrawRules.WRENCH_TAUT - d);
                    Vec3 drop = seat.add(out.scale(0.08 * flung)).add(toward.scale(0.03 * flung)).add(UP.scale(0.05 * flung - 0.012 * flung * flung));
                    card(p, blood, drop, right, up, 0.08, 0.11, FOCUS, seed + 40 + i * 2 + d, d == 0 ? CLOT : TINT,
                            a * (float) Math.max(0, 1 - flung / 9));
                }
            }
        }
        if (tear > 0) {
            double bloom = (execute ? 1.15 : 0.7) * (0.4 + 0.6 * tear) * (1 + fray * 0.5);
            card(p, rot, UP.scale(0.05), right, up, bloom, bloom, WISP, seed + 60, TINT, a * 0.6f);
            card(p, rot, Vec3.ZERO, right, up, bloom * 0.45, bloom * 0.45, ROT_FOCUS, seed + 61, TINT, a * (float) (1 - tear * 0.6));
            if (execute) card(p, blood, Vec3.ZERO, right, up, bloom * 0.35, bloom * 0.35, ANIMUS_FOCUS, seed + 62, CLOT, a * (float) (1 - tear));
        }
    }

    /** A communion fork: threads from the first body's marks to the forked body's, and a bead riding it home. */
    private static void fork(ManipulationVisualPacket packet, PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, ClientLevel level, float partial) {
        Entity forked = level == null ? null : level.getEntity(packet.count());
        Vec3 end = forked == null ? packet.to().subtract(packet.from())
                : forked.getPosition(partial).add(0, forked.getBbHeight() * 0.5, 0).subtract(packet.from());
        if (end.lengthSqr() < 0.04) return;
        double grow = HemoEasing.smoothstep(age / 3.0), fade = HemoEasing.smoothstep((age - HungerDrawRules.BEAD_TICKS + 3) / 3.0);
        float a = alpha * (float) (1 - fade);
        if (a <= 0.002f) return;
        int roots = MortemMovesetVisualRules.roots(Math.round(packet.radius()));
        int seed = Math.floorMod(packet.count() * 13, 113);
        double height = forked == null ? 1.8 : forked.getBbHeight(), width = forked == null ? 0.6 : forked.getBbWidth();
        List<Vec3> theirs = marks(end, height, width, Vec3.ZERO, roots, seed);
        List<Vec3> ours = marks(Vec3.ZERO, 1.6, 0.6, end, roots, seed + 7);
        double bead = Math.max(0, (age - 2) / (HungerDrawRules.BEAD_TICKS - 3.0));
        for (int i = 0; i < roots; i++) {
            List<Vec3> thread = taut(ours.get(i), theirs.get(i), (float) grow, time, seed + i, 0.025);
            ribbonPath(p, rot, thread, camera, 0.09, 0.065, RIBBON, seed + i, TINT, a);
            ribbonPath(p, blood, thread, camera, 0.026, 0.02, RIBBON, seed + 10 + i, CLOT, a * 0.85f);
            mouth(p, rot, blood, camera, right, up, theirs.get(i), end, time, seed + 20 + i * 4, 0.85 * grow, a);
            if (grow >= 1 && bead > 0 && bead < 1)
                card(p, blood, theirs.get(i).lerp(ours.get(i), HemoEasing.easeInOutCubic(bead)), right, up, 0.08, 0.1, FOCUS,
                        seed + 40 + i, CLOT, a);
        }
    }

    /**
     * {@code roots} marks on a body centred at {@code centre}, seeded, on the side that faces {@code toward}: where its
     * afflictions sit, and where the threads root.
     */
    private static List<Vec3> marks(Vec3 centre, double height, double width, Vec3 toward, int roots, int seed) {
        Vec3 facing = new Vec3(toward.x - centre.x, 0, toward.z - centre.z);
        double base = facing.lengthSqr() < 1e-6 ? seed : Math.atan2(facing.z, facing.x);
        List<Vec3> marks = new ArrayList<>(roots);
        for (int i = 0; i < roots; i++) {
            double spread = (i - (roots - 1) / 2.0) * 0.42 + Math.sin(seed + i * 1.7) * 0.12;
            double angle = base + spread;
            double rise = ((i * 0.618 + seed * 0.013) % 1.0 - 0.5) * height * 0.55;
            marks.add(centre.add(Math.cos(angle) * width * 0.62, rise, Math.sin(angle) * width * 0.62));
        }
        return marks;
    }

    /** A taut thread from {@code a} toward {@code b}, grown out to {@code grown} of its length, with a small live tremor. */
    private static List<Vec3> taut(Vec3 a, Vec3 b, float grown, double time, int seed, double tremor) {
        List<Vec3> points = new ArrayList<>(THREAD_SAMPLES + 1);
        Vec3 span = b.subtract(a);
        Vec3 side = basis(span)[0];
        for (int i = 0; i <= THREAD_SAMPLES; i++) {
            double t = grown * i / (double) THREAD_SAMPLES;
            points.add(a.add(span.scale(t)).add(side.scale(Math.sin(t * Math.PI) * Math.sin(time * 0.7 + seed + t * 6) * tremor)));
        }
        return points;
    }

    /**
     * Three hooked hyphae fanned into the body at {@code at}, curling toward {@code centre}, each in three passes: a rot
     * base, a clot tip and a pale core; with the root's own dark clot under them.
     */
    private static void mouth(PoseStack p, VertexConsumer rot, VertexConsumer blood, Vec3 camera, Vec3 right, Vec3 up, Vec3 at,
            Vec3 centre, double time, int seed, double scale, float alpha) {
        if (scale <= 0.01 || alpha <= 0) return;
        Vec3 in = centre.subtract(at);
        in = in.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : in.normalize();
        Vec3[] basis = basis(in);
        double curl = 0.6 + 0.4 * Math.sin(time * 0.35 + seed);
        card(p, rot, at, right, up, 0.12 * scale, 0.12 * scale, ROT_FOCUS, seed, TINT, alpha);
        for (int claw = 0; claw < 3; claw++) {
            double angle = (claw - 1) * 0.9 + seed;
            Vec3 fan = basis[0].scale(Math.cos(angle)).add(basis[1].scale(Math.sin(angle)));
            Vec3 mid = at.add(fan.scale(0.14 * scale)).add(in.scale(0.06 * scale));
            Vec3 tip = at.add(fan.scale(0.09 * scale * (1 - curl * 0.5))).add(in.scale(0.22 * scale * curl));
            ribbonPath(p, rot, List.of(at, mid), camera, 0.05 * scale, 0.038 * scale, RIBBON, seed + 1 + claw, TINT, alpha);
            ribbonPath(p, blood, List.of(mid, tip), camera, 0.04 * scale, 0.012 * scale, ANIMUS_SLASH, seed + 4 + claw, CLOT, alpha);
            ribbonPath(p, blood, List.of(at, mid.lerp(tip, 0.5)), camera, 0.014 * scale, 0.01 * scale, RIBBON, seed + 7 + claw, CORE,
                    alpha * 0.8f);
        }
    }

    private static Vec3[] basis(Vec3 axis) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize();
        return new Vec3[] { first, first.cross(a).normalize() };
    }
}
