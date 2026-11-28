package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.DuctilisMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryTrailRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Saltatory Conduction, Ductilis's school movement (blood moveset, stage 3): the signal run drawn as a path being
 * ridden, one cue a leg. Not an origin and an arrival: the leg is rebuilt from the cue and drawn as the caster rides it,
 * its head always on the caster's own rendered position, so a predicted run and a correction are drawn as they happen.
 * Back to front:
 * <ol>
 * <li><b>Road ahead</b>: the leg's nodes ahead of the rider, faint unlit sparks (the caster's own first-person road is
 * drawn whole, as the aim cue); no line joins them yet.</li>
 * <li><b>Sheath behind</b>: dark clot myelin laid node to node behind the rider as it passes, broken at each node, so the
 * ridden part of the path is solid and the part ahead is not. At the contact it splits round the body and closes.</li>
 * <li><b>Nodes</b>: the nodes of Ranvier, sparks that flare as the rider's chest crosses them and then cool.</li>
 * <li><b>The rider</b>: a tight cage of crackling filaments round the body from the feet to the shoulders, streaming
 * back along the run; a hot pale core on the node a tick ahead of the body (the signal leaps, the body follows); a
 * translucent wake a body behind, narrowing. In first person there is no cage: the core sits just below the crosshair
 * and a thin crackle runs along the bottom of the view.</li>
 * <li><b>Contact</b>: crackling sparks thrown out from the node along the shove, a pale flash; the conductive arc's own
 * bolts come from the server when a mark is spent.</li>
 * </ol>
 * Once the body is let go the laid sheath frays (widths grow, alpha falls, strands drift up). A chain leaves up to three
 * ridden paths joined end to end, fraying in turn. A burst cue: {@code from} the caster's chest at the press, {@code to}
 * the node's chest, radius the overrun, count the caster's id shifted left with the node's airborne flag in the low
 * bit; timing is {@link SaltatoryTrailRules}. On the Ductilis nerve material; points are offsets from the leg's start.
 */
public final class SaltatoryStepGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    /** Ductilis shader shapes; 4 and up is its flowing blood. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3, BLOOD = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** The step the rider is found along the leg at, and how far off the leg it may be before the leg's own clock is used. */
    private static final double FIND_STEP = 0.25, LOST = 2.5;
    /** The laid sheath's width and the samples along each of its segments. */
    private static final double SHEATH_WIDTH = 0.15;
    private static final int SHEATH_SAMPLES = 6;
    /**
     * How much later than the newest leg's birth a leg may be born and still count as the newest: the frame clock wobbles
     * a little around a cue's birth, and a chained leg is born whole ticks after the one it bends out of.
     */
    private static final double NEWEST_SLACK = 0.5;
    /** How wide the sheath splits round the body at the contact, and over how long a stretch either side. */
    private static final double SPLIT = 0.24, SPLIT_SPAN = 1.0;
    /** Sparks thrown at the contact. */
    private static final int CONTACT_SPARKS = 6;
    /** The newest leg's birth for each caster: only it draws the rider, so a chained leg never shows two cages. */
    private static final Map<Integer, Double> LATEST = new HashMap<>();
    /** The furthest each cue's rider has been found along its leg, so a frame never draws the rider going backwards. */
    private static final WeakHashMap<ManipulationVisualPacket, double[]> RIDDEN = new WeakHashMap<>();

    private SaltatoryStepGeometry() {}

    static boolean handles(Form form) {
        return form == Form.SALTATORY_STEP;
    }

    /** The caster's entity id the cue carries. */
    static int caster(ManipulationVisualPacket packet) {
        return packet.count() >> 1;
    }

    /** Entity ids are reused by the next world: forgotten on logout. */
    public static void clear() {
        LATEST.clear();
        RIDDEN.clear();
    }

    /**
     * Draws one leg. {@code camera} is the eye as an offset from the leg's start; {@code caster} the rider (null when it is
     * not loaded here); {@code firstPerson} when this client is the rider and looks out of its own eyes.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha, Entity caster, boolean firstPerson, float partial) {
        if (alpha <= 0) return;
        Vec3 origin = packet.from();
        SaltatoryRules.Leg leg = SaltatoryRules.leg(origin, packet.to(), (packet.count() & 1) != 0).cut(packet.radius());
        double length = leg.length();
        if (!(length > 0.05)) return;
        int ride = SaltatoryTrailRules.rideTicks(length);
        int count = SaltatoryTrailRules.nodeCount(length);
        int seed = Math.floorMod(origin.hashCode(), 113);
        double born = time - age;
        int casterId = caster(packet);
        boolean newest = LATEST.merge(casterId, born, Math::max) <= born + NEWEST_SLACK;
        if (caster != null) DuctilisMovesetPoseState.ran(casterId, born, ride);
        boolean riding = SaltatoryTrailRules.riding(age, ride);
        double rider = riding ? rider(packet, leg, caster, age, partial) : length;
        float fray = SaltatoryTrailRules.fray(age, ride);
        Vec3 along = leg.along();
        Vec3 side = along.cross(UP);
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();

        double[] at = new double[count];
        Vec3[] nodes = new Vec3[count];
        for (int i = 0; i < count; i++) {
            at[i] = SaltatoryTrailRules.nodeAt(i, count, length);
            nodes[i] = leg.at(at[i]).subtract(origin);
        }
        // The contact: when the rider's chest crossed the node, and the split it opens in the sheath.
        double contactSince = age - SaltatoryTrailRules.crossedAt(leg.chord());
        float contact = SaltatoryTrailRules.contactFlare(contactSince);

        // 1. Road ahead: where the run goes, faint pricks with nothing joining them yet.
        if (riding) {
            float road = firstPerson ? SaltatoryTrailRules.ROAD_ALPHA_FIRST_PERSON : SaltatoryTrailRules.ROAD_ALPHA;
            for (int i = 0; i < count; i++) {
                if (SaltatoryTrailRules.behind(at[i], rider)) continue;
                float flicker = (float) (0.75 + 0.25 * Math.sin(time * 0.9 + i * 1.7 + seed));
                card(p, v, nodes[i], right, up, 0.2, 0.2, SPARK, seed + i, NERVE, alpha * road * flicker);
            }
        }

        // 2. Sheath behind: clot-dark myelin laid between the nodes the rider has passed.
        float sheathAlpha = alpha * (1 - fray);
        if (sheathAlpha > 0.002) {
            double drift = 0.55 * fray * fray;
            double width = SHEATH_WIDTH * (1 + fray * 1.4);
            for (int i = 0; i + 1 < count; i++) {
                double gap = SaltatoryTrailRules.NODE_GAP * (at[i + 1] - at[i]) * 0.5;
                double a = at[i] + gap, b = Math.min(at[i + 1] - gap, rider);
                if (b <= a) break;
                List<Vec3> segment = new ArrayList<>(SHEATH_SAMPLES + 1);
                List<Double> stations = new ArrayList<>(SHEATH_SAMPLES + 1);
                for (int k = 0; k <= SHEATH_SAMPLES; k++) {
                    double s = a + (b - a) * k / SHEATH_SAMPLES;
                    double sway = Math.sin(s * 3.1 + seed + time * 0.04) * 0.05 * (1 + fray * 2);
                    segment.add(leg.at(s).subtract(origin).add(UP.scale(drift * (0.6 + 0.4 * Math.sin(s * 2 + seed))))
                            .add(side.scale(sway)));
                    stations.add(s);
                }
                double split = SPLIT * contact;
                if (split > 0.005) {
                    // The body went through the sheath at the node: the strand parts round it and closes behind it.
                    for (int sign = -1; sign <= 1; sign += 2) {
                        List<Vec3> parted = new ArrayList<>(segment.size());
                        for (int k = 0; k < segment.size(); k++) {
                            double near = Math.max(0, 1 - Math.abs(stations.get(k) - leg.chord()) / SPLIT_SPAN);
                            parted.add(segment.get(k).add(side.scale(sign * split * near)).add(UP.scale(split * near * 0.4)));
                        }
                        sheath(p, v, parted, camera, width * 0.8, seed + i * 3 + sign, sheathAlpha);
                    }
                } else {
                    sheath(p, v, segment, camera, width, seed + i * 3, sheathAlpha);
                }
            }
        }

        // 3. Nodes: each flares as the rider's chest crosses it, then cools while the sheath stands.
        for (int i = 0; i < count; i++) {
            if (!SaltatoryTrailRules.behind(at[i], rider)) continue;
            float glow = SaltatoryTrailRules.nodeGlow(age - SaltatoryTrailRules.crossedAt(at[i])) * (1 - fray);
            if (glow <= 0.002) continue;
            Vec3 node = nodes[i].add(UP.scale(0.55 * fray * fray));
            card(p, v, node, right, up, 0.16 + 0.22 * glow, 0.16 + 0.22 * glow, SPARK, seed + 20 + i, NERVE, alpha * glow);
            if (glow > 0.6) card(p, v, node, right, up, 0.12 + 0.14 * glow, 0.12 + 0.14 * glow, SPARK, seed + 40 + i, CORE, alpha * glow);
        }

        // 4. The rider: the cage on the body, the signal's core a node ahead, the wake behind.
        if (riding && newest && caster != null && !caster.isInvisible()) {
            Vec3 feet = caster.getPosition(partial).subtract(origin);
            double h = caster.getBbHeight(), w = caster.getBbWidth();
            Vec3 chest = feet.add(UP.scale(h * 0.5));
            int core = SaltatoryTrailRules.coreNode(rider, count, length);
            if (firstPerson) {
                firstPersonRider(p, v, camera, right, up, time, alpha, caster, partial, seed);
            } else {
                cage(p, v, camera, feet, along, h, w, time, seed, alpha);
                ribbonPath(p, v, List.of(chest, chest.subtract(along.scale(SaltatoryTrailRules.WAKE_LENGTH * 0.5)),
                                chest.subtract(along.scale(SaltatoryTrailRules.WAKE_LENGTH))), camera, 0.5 * w / 0.6, 0.06,
                        GLOW, seed + 60, NERVE, alpha * SaltatoryTrailRules.WAKE_ALPHA);
                if (core >= 0) {
                    float beat = (float) (0.85 + 0.15 * Math.sin(time * 2.1 + seed));
                    card(p, v, nodes[core], right, up, 0.6 * beat, 0.6 * beat, GLOW, seed + 61, NERVE, alpha * 0.7f);
                    card(p, v, nodes[core], right, up, 0.38 * beat, 0.38 * beat, SPARK, seed + 62, CORE, alpha);
                    // The leap: a crackle from the rider's chest to the node the signal already sits on.
                    ribbonPath(p, v, List.of(chest, chest.lerp(nodes[core], 0.5).add(side.scale(hash(Math.floor(time * 3), seed, 3) * 0.12)),
                            nodes[core]), camera, 0.16, 0.08, LINE, seed + 63, CORE, alpha * 0.9f);
                }
            }
        }

        // 5. Contact: sparks thrown out along the shove from the node the body went through, and a pale flash.
        if (contact > 0.002) {
            Vec3 node = leg.node().subtract(origin);
            double out = HemoEasing.easeOutCubic(HemoEasing.clamp01(contactSince / SaltatoryTrailRules.CONTACT_FLARE_TICKS));
            for (int k = 0; k < CONTACT_SPARKS; k++) {
                double a = k * 2.39996 + seed;
                Vec3 dir = along.add(side.scale(Math.cos(a) * 0.7)).add(UP.scale(Math.sin(a) * 0.55)).normalize();
                Vec3 tip = node.add(dir.scale(0.45 + 1.25 * out));
                Vec3 mid = node.lerp(tip, 0.5).add(side.scale(Math.sin(a * 3 + time) * 0.1));
                ribbonPath(p, v, List.of(node.add(dir.scale(0.2 * out)), mid, tip), camera, 0.16, 0.05, LINE, seed + 70 + k,
                        NERVE, alpha * contact);
            }
            card(p, v, node, right, up, 0.8 * contact, 0.8 * contact, SPARK, seed + 80, CORE, alpha * contact);
            card(p, v, node, right, up, 0.9 * contact, 0.9 * contact, CRACKLE, seed + 82, NERVE, alpha * contact);
            card(p, v, node, right, up, 0.95 * contact, 0.85 * contact, GLOW, seed + 81, NERVE, alpha * contact * 0.55f);
        }
    }

    /** A laid stretch of myelin: a clot-dark blood strand, unlit, with a faint nerve running in it. */
    private static void sheath(PoseStack p, VertexConsumer v, List<Vec3> points, Vec3 camera, double width, int seed, float alpha) {
        ribbonPath(p, v, points, camera, width, width * 0.8, BLOOD, seed, CLOT, alpha * 0.9f);
        ribbonPath(p, v, points, camera, width * 0.9, width * 0.7, LINE, seed + 1, NERVE, alpha * 0.55f);
    }

    /** The cage of crackling filaments round a carried body, from the feet to the shoulders, streaming back along the run. */
    private static void cage(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 feet, Vec3 along, double h, double w,
            double time, int seed, float alpha) {
        double step = Math.floor(time * 3);
        for (int k = 0; k < SaltatoryTrailRules.CAGE_FILAMENTS; k++) {
            double a = k * Math.PI * 2 / SaltatoryTrailRules.CAGE_FILAMENTS + seed * 0.3;
            Vec3 round = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(w * 0.62);
            double twitch = hash(step, seed, k) * 0.05;
            Vec3 low = feet.add(round).add(UP.scale(0.12 + 0.08 * hash(step, seed, k + 9)));
            Vec3 high = feet.add(round.scale(0.8)).add(UP.scale(h * 0.84)).subtract(along.scale(SaltatoryTrailRules.CAGE_STREAM));
            Vec3 mid = low.lerp(high, 0.5).subtract(along.scale(SaltatoryTrailRules.CAGE_STREAM * 0.35))
                    .add(round.scale(0.25 + twitch));
            // Jagged, not bowed: two kinks thrown round the body, re-thrown three times a tick.
            Vec3 lowKink = low.lerp(mid, 0.5).add(round.scale(0.22 * hash(step, seed, k + 20)));
            Vec3 highKink = mid.lerp(high, 0.5).add(round.scale(0.22 * hash(step, seed, k + 30)));
            float flicker = (float) (0.6 + 0.4 * Math.pow(Math.max(0, Math.sin(time * 1.3 + k * 1.7 + seed)), 2));
            ribbonPath(p, v, List.of(low, lowKink, mid, highKink, high), camera, 0.13, 0.07, LINE, seed + 50 + k, NERVE,
                    alpha * flicker);
        }
    }

    /** First person: the core just below the crosshair and a thin crackle along the bottom of the view for the speed. */
    private static void firstPersonRider(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, double time,
            float alpha, Entity caster, float partial, int seed) {
        Vec3 look = caster.getViewVector(partial).normalize();
        float beat = (float) (0.8 + 0.2 * Math.sin(time * 2.1 + seed));
        Vec3 core = camera.add(look.scale(0.9)).subtract(up.scale(0.13));
        card(p, v, core, right, up, 0.1 * beat, 0.1 * beat, GLOW, seed + 61, NERVE, alpha * 0.6f);
        card(p, v, core, right, up, 0.07 * beat, 0.07 * beat, SPARK, seed + 62, CORE, alpha);
        double step = Math.floor(time * 3);
        for (int k = 0; k < 7; k++) {
            double x = (k - 3) * 0.15 + hash(step, seed, k) * 0.04;
            Vec3 base = camera.add(look.scale(0.55)).subtract(up.scale(0.3)).add(right.scale(x));
            Vec3 tip = base.subtract(up.scale(0.09 + 0.04 * hash(step, seed, k + 5))).add(right.scale(0.05 * hash(step, seed, k + 11)));
            ribbonPath(p, v, List.of(base, base.lerp(tip, 0.5).add(right.scale(0.02)), tip), camera, 0.04, 0.015, LINE,
                    seed + 90 + k, NERVE, alpha * 0.85f);
        }
    }

    /**
     * How far along the leg the rider is: its rendered chest found on the leg, never going back; the leg's own clock when
     * the body is off the leg (the next leg has bent out of it, or it is not loaded here).
     */
    private static double rider(ManipulationVisualPacket packet, SaltatoryRules.Leg leg, Entity caster, float age, float partial) {
        double expected = SaltatoryTrailRules.expectedRider(age, leg.length());
        double found = expected;
        if (caster != null) {
            Vec3 chest = caster.getPosition(partial).add(0, caster.getBbHeight() * 0.5, 0);
            double nearest = Double.MAX_VALUE;
            for (double s = 0; s <= leg.length() + 1e-6; s += FIND_STEP) {
                double d = leg.at(s).distanceToSqr(chest);
                if (d < nearest) {
                    nearest = d;
                    found = s;
                }
            }
            if (nearest > LOST * LOST) found = expected;
        }
        double[] furthest = RIDDEN.computeIfAbsent(packet, cue -> new double[] {0});
        furthest[0] = Math.max(furthest[0], Math.min(leg.length(), found));
        return furthest[0];
    }

    /** Deterministic noise in -1..1. */
    private static double hash(double step, int seed, int slot) {
        double x = Math.sin(step * 12.9898 + seed * 78.233 + slot * 37.719) * 43758.5453;
        return (x - Math.floor(x)) * 2 - 1;
    }
}
