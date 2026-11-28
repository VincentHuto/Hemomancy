package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.DuctilisMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentRules;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticWebRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * The Current, the Synaptic Jolt family's heavy (blood moveset, stage 3): a web re-strung each pulse, never one bolt and
 * never a tether. One cue a pulse for the trunk, keyed to the caster (to the root's chest, count the root's id), and a
 * burst for each link (from the root's chest to the link's, radius its index from 1, count its id). Back to front:
 * <ol>
 * <li><b>Shell</b>: a faint glow sheath on the trunk only.</li>
 * <li><b>Trunk</b>: from the casting hand (the first-person palm, or the posed hand) to the root, a crisp line with a
 * kink every 0.8 blocks, re-seeded each pulse; never a smooth curve and never a rope.</li>
 * <li><b>Links</b>: from the root to each linked body, a thinner line that forks once mid-span into two short crackling
 * branches that rejoin; thinner still for each further link, so three links read as a star, not a bundle.</li>
 * <li><b>Nodes</b>: a spark on each struck body's chest, flaring on the strike; a body the current struck keeps a dim
 * bead for the rest of its live time ({@link #collect}), so the player sees what the next sweep can link.</li>
 * </ol>
 * Nothing is drawn at the feet. Timeline per pulse ({@link SynapticWebRules}): the trunk strikes 0 to 1, the links run
 * out 1 to 2, the beads flare 1 to 4, the web holds dim 4 to 8 and frays 8 to 10 (widths grow, it drifts up) before the
 * next pulse re-strings it. Widths stay fine; brightness carries the force. On the Ductilis nerve material.
 */
public final class SynapticCurrentGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4;
    /** Ductilis shader shapes. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** How far a live body's bead is drawn from the camera. */
    private static final double LIVE_RANGE = 48;
    /** Each struck body's id and the game tick its bead was last struck, for the beads between pulses. */
    private static final Map<Integer, Double> LIVE = new HashMap<>();

    private SynapticCurrentGeometry() {}

    static boolean handles(Form form) {
        return form == Form.SYNAPTIC_WEB;
    }

    /** Entity ids are reused by the next world: forgotten on logout. */
    public static void clear() {
        LIVE.clear();
    }

    /**
     * Draws one pulse's part: the trunk (keyed to the caster; {@code frame} its pose, points as offsets from its feet) or a
     * link (a burst; points as offsets from the root's chest at the pulse). {@code body} is the root for the trunk, the
     * linked body for a link (null when not loaded here); {@code from} where the cue is drawn from.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha, CasterFrame frame, Entity body, Vec3 from) {
        if (alpha <= 0) return;
        float partial = (float) (time - Math.floor(time));
        double born = time - age;
        int seed = CueSeed.of(packet, Math.round(born));
        LIVE.merge(packet.count(), born + SynapticWebRules.FLARE_START, Math::max);
        float bright = SynapticWebRules.brightness(age) * alpha;
        if (bright <= 0.002) return;
        double fray = SynapticWebRules.fray(age);
        float flare = SynapticWebRules.flare(age);
        Vec3 target = body == null ? packet.to().subtract(from) : chest(body, partial).subtract(from);
        if (packet.entityId() >= 0) {
            if (age < SynapticWebRules.DIM_END) DuctilisMovesetPoseState.current(packet.entityId(), time);
            trunk(p, v, camera, right, up, frame, target, seed, SynapticWebRules.trunkReach(age), fray, bright);
        } else {
            link(p, v, camera, right, up, target, (int) Math.round(packet.radius()), seed, SynapticWebRules.linkReach(age), fray, bright);
        }
        // The struck body's bead, flaring on the strike.
        if (flare > 0.002 || age >= SynapticWebRules.FLARE_START) {
            Vec3 node = target.add(UP.scale(0.4 * fray * fray));
            card(p, v, node, right, up, 0.18 + 0.24 * flare, 0.18 + 0.24 * flare, SPARK, seed + 30, NERVE, bright);
            if (flare > 0.002) {
                card(p, v, node, right, up, 0.14 + 0.2 * flare, 0.14 + 0.2 * flare, SPARK, seed + 31, CORE, alpha * flare);
                card(p, v, node, right, up, 0.5 * flare, 0.5 * flare, GLOW, seed + 32, NERVE, alpha * flare * 0.45f);
                card(p, v, node, right, up, 0.55 * flare, 0.55 * flare, CRACKLE, seed + 33, NERVE, alpha * flare);
            }
        }
    }

    /** The trunk from the hand to the root, kinked, struck out to {@code reach} of its length. */
    private static void trunk(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, CasterFrame frame, Vec3 root, int seed,
            double reach, double fray, float bright) {
        Vec3 hand = frame == null ? UP.scale(1.2) : frame.hand();
        List<Vec3> points = kinked(hand, root, seed, fray);
        List<Vec3> struck = cut(points, reach);
        if (struck.size() < 2) return;
        // In first person the shell's soft glow is dropped by the hand, where it would turn blocky.
        List<Vec3> shell = frame != null && frame.firstPerson() ? struck.subList(Math.min(struck.size() - 2, struck.size() / 3), struck.size())
                : struck;
        ribbonPath(p, v, shell, camera, 0.24 * (1 + fray), 0.18 * (1 + fray), GLOW, seed + 1, NERVE, bright * 0.2f);
        double width = SynapticWebRules.TRUNK_WIDTH * (1 + fray * 1.2);
        ribbonPath(p, v, struck, camera, width, width * 0.8, LINE, seed + 2, NERVE, bright);
        ribbonPath(p, v, struck, camera, width * 0.45, width * 0.4, LINE, seed + 3, CORE, bright * 0.85f);
        // The trunk's head while it strikes out: a pale spark racing to the root.
        if (reach < 1) card(p, v, struck.getLast(), right, up, 0.2, 0.2, SPARK, seed + 4, CORE, bright);
    }

    /** A link from the root to a linked body: a line that forks into two crackling branches mid-span, then rejoins. */
    private static void link(PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, Vec3 end, int index, int seed, double reach, double fray,
            float bright) {
        if (reach <= 0) return;
        double share = SynapticWebRules.linkShare(Math.max(1, index));
        double width = SynapticWebRules.TRUNK_WIDTH * share * (1 + fray * 1.2);
        Vec3 axis = end;
        double length = axis.length();
        if (length < 0.2) return;
        Vec3[] basis = basis(axis);
        Vec3 drift = UP.scale(0.4 * fray * fray);
        Vec3 fork = axis.scale(SynapticWebRules.FORK_AT).add(drift);
        Vec3 rejoin = axis.scale(SynapticWebRules.REJOIN_AT).add(drift);
        Vec3 tip = axis.scale(reach).add(drift.scale(reach));
        Vec3 kink = axis.scale(SynapticWebRules.FORK_AT * 0.5).add(basis[0].scale(hash(seed, 1) * 0.08)).add(basis[1].scale(hash(seed, 2) * 0.08));
        // Root to the fork.
        List<Vec3> first = cut(List.of(Vec3.ZERO, kink, fork), Math.min(1, reach / SynapticWebRules.FORK_AT));
        ribbonPath(p, v, first, camera, width, width * 0.85, LINE, seed + 10, NERVE, bright);
        if (reach <= SynapticWebRules.FORK_AT) return;
        // The fork: two short crackling branches bowed apart, rejoining.
        double branchReach = Math.min(1, (reach - SynapticWebRules.FORK_AT) / (SynapticWebRules.REJOIN_AT - SynapticWebRules.FORK_AT));
        double bow = Math.min(0.22, length * 0.06) * (1 + fray * 0.5);
        for (int sign = -1; sign <= 1; sign += 2) {
            Vec3 out = basis[0].scale(sign * bow).add(basis[1].scale(hash(seed, 3 + sign) * bow * 0.5));
            List<Vec3> branch = cut(List.of(fork, fork.lerp(rejoin, 0.5).add(out), rejoin), branchReach);
            ribbonPath(p, v, branch, camera, width * 0.9, width * 0.75, LINE, seed + 12 + sign, NERVE, bright * 0.9f);
        }
        // The crackle where the link splits.
        card(p, v, fork, right, up, 0.3 * share, 0.3 * share, CRACKLE, seed + 14, NERVE, bright * 0.8f);
        if (reach <= SynapticWebRules.REJOIN_AT) return;
        double lastReach = (reach - SynapticWebRules.REJOIN_AT) / (1 - SynapticWebRules.REJOIN_AT);
        Vec3 kink2 = rejoin.lerp(tip, 0.5).add(basis[1].scale(hash(seed, 6) * 0.07));
        ribbonPath(p, v, cut(List.of(rejoin, kink2, axis.add(drift)), lastReach), camera, width * 0.85, width * 0.6, LINE, seed + 15,
                NERVE, bright);
    }

    /**
     * The live beads between pulses: a dim spark on each body this client saw the current strike within its live time,
     * so the bodies the next sweep can link stay marked. Drawn from the one world-effect pass, in the flow pass.
     */
    static void collect(ClientLevel level, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up, double time, float partial) {
        if (LIVE.isEmpty()) return;
        Iterator<Map.Entry<Integer, Double>> live = LIVE.entrySet().iterator();
        while (live.hasNext()) {
            Map.Entry<Integer, Double> entry = live.next();
            if (!SynapticWebRules.liveBead(entry.getValue(), time) && time > entry.getValue()) {
                live.remove();
                continue;
            }
            if (!(level.getEntity(entry.getKey()) instanceof LivingEntity body) || !body.isAlive() || body.isInvisible()) continue;
            Vec3 chest = chest(body, partial);
            if (chest.distanceToSqr(camera) > LIVE_RANGE * LIVE_RANGE) continue;
            double since = time - entry.getValue();
            float glow = SynapticWebRules.LIVE_GLOW * (float) (1 - 0.5 * Math.max(0, since) / SynapticCurrentRules.LIVE_TICKS);
            float flicker = (float) (0.8 + 0.2 * Math.sin(time * 1.1 + entry.getKey()));
            p.pushPose();
            p.translate(chest.x - camera.x, chest.y - camera.y, chest.z - camera.z);
            card(p, v, Vec3.ZERO, right, up, 0.15, 0.15, SPARK, entry.getKey(), NERVE, glow * flicker);
            card(p, v, Vec3.ZERO, right, up, 0.24, 0.24, GLOW, entry.getKey() + 1, NERVE, glow * 0.5f);
            p.popPose();
        }
    }

    /** The trunk's points: the hand, a kink every {@link SynapticWebRules#KINK_SPACING}, the root; drifting up as it frays. */
    private static List<Vec3> kinked(Vec3 from, Vec3 to, int seed, double fray) {
        Vec3 axis = to.subtract(from);
        int kinks = SynapticWebRules.kinks(axis.length());
        Vec3[] basis = basis(axis);
        List<Vec3> points = new ArrayList<>(kinks + 2);
        points.add(from);
        for (int k = 1; k <= kinks; k++) {
            double t = k / (double) (kinks + 1);
            double throwAt = SynapticWebRules.KINK_THROW * Math.sin(t * Math.PI) * (1 + fray);
            points.add(from.add(axis.scale(t)).add(basis[0].scale(hash(seed, k) * throwAt)).add(basis[1].scale(hash(seed, k + 40) * throwAt))
                    .add(UP.scale(0.4 * fray * fray * Math.sin(t * Math.PI))));
        }
        points.add(to);
        return points;
    }

    /** The path cut at {@code share} of its point count, its last point interpolated. */
    private static List<Vec3> cut(List<Vec3> points, double share) {
        if (share >= 1) return points;
        if (share <= 0 || points.size() < 2) return List.of();
        double end = share * (points.size() - 1);
        int whole = (int) Math.floor(end);
        List<Vec3> kept = new ArrayList<>(points.subList(0, whole + 1));
        if (whole + 1 < points.size()) kept.add(points.get(whole).lerp(points.get(whole + 1), end - whole));
        return kept.size() < 2 ? List.of() : kept;
    }

    /** Two unit vectors across {@code axis}. */
    private static Vec3[] basis(Vec3 axis) {
        Vec3 a = axis.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : axis.normalize();
        Vec3 first = a.cross(Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP).normalize();
        return new Vec3[] {first, first.cross(a).normalize()};
    }

    private static Vec3 chest(Entity body, float partial) {
        return body.getPosition(partial).add(0, body.getBbHeight() * 0.5, 0);
    }

    /** Deterministic noise in -1..1, re-seeded with each pulse's seed. */
    private static double hash(int seed, int slot) {
        double x = Math.sin(seed * 12.9898 + slot * 78.233) * 43758.5453;
        return (x - Math.floor(x)) * 2 - 1;
    }
}
