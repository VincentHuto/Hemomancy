package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMassRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMovesetLookRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideRules;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Hematic Tide's crest (blood moveset, stage 3): a wall of blood the width of the crest, curling over at its lip. A
 * broad translucent shell runs from the crest's foot over its top and forward to the lip, column by column across its
 * width; three thick sinew strands run the width at the lip, tapering at the ends and pulsing with the heartbeat; knots
 * grip the bodies it carries and flatten against the ones it stops; the lip sheds droplets off a dark clot underside;
 * a wake lies on the ground behind and spray trails against the roll.
 *
 * <p>Drawn from what every client sees, with no cue of its own: the synced crest ({@link HematicTideEntity}) gives its
 * phase, stage, heading and age, so onlookers see the gather at the caster's feet before the release. Timeline in
 * {@link AnimusMovesetLookRules}: the gather swells a stage at a time, the lip curls once a block as it rolls, and on the
 * break the lip falls forward with an overshoot and the crest frays. Points are world-axis offsets from the crest's
 * foot.
 */
public final class HematicTideGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int PROFILE_SAMPLES = 10;
    private static final double RANGE = 96;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** What the look remembers of each crest between frames, by entity id. */
    private static final Map<Integer, Track> TRACKS = new HashMap<>();

    /** Forgets every caster's crest track (entity ids are reused in the next world); called on logout. */
    public static void clear() {
        TRACKS.clear();
    }

    private static ClientLevel seen;

    /** One crest's drawn swell and the wake it has left. */
    private static final class Track {
        double from, to, since;
        final ArrayDeque<Vec3> wake = new ArrayDeque<>();
        int sampledAt = -1;

        Track(int stage, double time) {
            from = stage;
            to = stage;
            since = time - AnimusMovesetLookRules.TIDE_SWELL_TICKS;
        }

        double shown(double time) {
            return AnimusMovesetLookRules.tideStageShown(from, to, time - since);
        }
    }

    /** A body at the front: gripped and carried, or piled against and stopped. */
    private record Knot(Vec3 at, boolean stopped, double near) {}

    private HematicTideGeometry() {}

    /** The manipulation pass's hook, on the Animus material. */
    static void collect(ClientLevel level, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float partial) {
        if (level != seen) {
            TRACKS.clear();
            seen = level;
        }
        TRACKS.keySet().removeIf(id -> !(level.getEntity(id) instanceof HematicTideEntity));
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof HematicTideEntity crest) || crest.distanceToSqr(camera) > RANGE * RANGE) continue;
            Track track = TRACKS.computeIfAbsent(crest.getId(), id -> new Track(crest.stage(), time));
            if (crest.stage() != track.to) {
                track.from = track.shown(time);
                track.to = crest.stage();
                track.since = time;
            }
            Vec3 foot = crest.getPosition(partial);
            if (crest.tickCount != track.sampledAt) {
                track.sampledAt = crest.tickCount;
                if (crest.phase() == HematicTideEntity.Phase.ROLL) {
                    track.wake.addFirst(crest.position());
                    while (track.wake.size() > AnimusMovesetLookRules.TIDE_WAKE_SAMPLES) track.wake.removeLast();
                } else if (crest.phase() == HematicTideEntity.Phase.GATHER) {
                    track.wake.clear();
                }
            }
            p.pushPose();
            p.translate(foot.x - camera.x, foot.y - camera.y, foot.z - camera.z);
            draw(crest, track, knots(level, crest, foot), p, v, camera.subtract(foot), right, up, time, partial, foot);
            p.popPose();
        }
    }

    /** The bodies at a rolling crest's front, as offsets from its foot. */
    private static List<Knot> knots(ClientLevel level, HematicTideEntity crest, Vec3 foot) {
        if (crest.phase() != HematicTideEntity.Phase.ROLL) return List.of();
        double half = HematicTideRules.width(crest.stage()) / 2.0;
        Vec3 h = crest.heading(), s = new Vec3(-h.z, 0, h.x);
        List<Knot> knots = new ArrayList<>();
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, new AABB(foot, foot).inflate(half + 1.5, 3, half + 1.5),
                body -> body.isAlive() && body.isPickable() && body.getId() != crest.ownerId())) {
            Vec3 offset = body.position().subtract(foot);
            double along = offset.dot(h), across = offset.dot(s);
            if (along < -HematicTideRules.FRONT_BEHIND || along > HematicTideRules.FRONT_AHEAD + 1.2 || Math.abs(across) > half + 0.6) continue;
            boolean stopped = !AnimusMassRules.movable(body);
            if (!stopped && crest.carried() == 0) continue;
            knots.add(new Knot(offset.add(0, body.getBbHeight() * 0.5, 0), stopped,
                    1 - Math.min(1, Math.max(0, along) / (HematicTideRules.FRONT_AHEAD + 1.2))));
        }
        return knots;
    }

    private static void draw(HematicTideEntity crest, Track track, List<Knot> knots, PoseStack p, VertexConsumer v,
            Vec3 camera, Vec3 right, Vec3 up, double time, float partial, Vec3 feet) {
        int seed = Math.floorMod(crest.getId() * 31, 113);
        HematicTideEntity.Phase phase = crest.phase();
        double age = crest.phaseAge() + partial;
        double stage = track.shown(time);
        double width = AnimusMovesetLookRules.tideWidth(stage);
        double height = AnimusMovesetLookRules.tideHeight(stage);
        Vec3 h = crest.heading(), s = new Vec3(-h.z, 0, h.x);
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);

        double curl, fall = 0, fray = 0, rise = 1;
        Vec3 origin = Vec3.ZERO;
        if (phase == HematicTideEntity.Phase.GATHER) {
            // It rises at the caster's feet and stands just ahead of them, swelling on the heartbeat.
            rise = AnimusMovesetLookRules.tideSwell(age);
            height *= rise * (1 + 0.06 * pulse);
            curl = 0.15 + 0.1 * Math.sin(time * 0.2 + seed);
            origin = h.scale(height * 0.9 * AnimusMovesetLookRules.TIDE_GATHER_AHEAD);
        } else if (phase == HematicTideEntity.Phase.ROLL) {
            curl = AnimusMovesetLookRules.tideLipCurl(age * HematicTideRules.speed(crest.stage()));
        } else {
            curl = 1;
            fall = AnimusMovesetLookRules.tideLipFall(age);
            fray = AnimusMovesetLookRules.tideFray(age);
        }
        float body = (float) (1 - fray * 0.9);
        if (body <= 0) return;
        double half = width / 2;
        int columns = Math.max(3, (int) Math.ceil(width) + 1);

        // The columns' profiles: every layer reads them.
        List<List<Vec3>> profiles = new ArrayList<>(columns);
        double[] spans = new double[columns];
        for (int c = 0; c < columns; c++) {
            double across = -half + width * c / (columns - 1);
            double tall = height * AnimusMovesetLookRules.tideColumnHeight(across, half) * (1 - 0.6 * Math.min(1, fall));
            spans[c] = tall;
            profiles.add(profile(origin.add(s.scale(across)), h, tall, curl, fall, fray, time, seed + c));
        }

        // 1. Shell: a broad translucent ribbon over each column, wisps flickering off the back against the roll.
        for (int c = 0; c < columns; c++) {
            ribbonPath(p, v, profiles.get(c), camera, 0.5 * (1 + fray * 0.6), 0.32 * (1 + fray * 0.6), RIBBON, seed + c,
                    TINT, body * 0.28f);
            double flicker = 0.85 + 0.25 * Math.sin(time * 0.9 + c * 1.7 + seed);
            double size = (0.22 + 0.12 * spans[c]) * flicker * (1 + fray * 0.6);
            Vec3 back = at(profiles.get(c), 0.4).subtract(h.scale(0.3 + 0.2 * flicker)).add(UP.scale(0.1 + fray * 0.3));
            card(p, v, back, right, up, size, size * 1.25, WISP, seed + 20 + c, TINT, body * 0.3f);
        }

        // 2. Sinew: three thick strands across the width at the lip, tapering at the ends, pulsing like a heartbeat.
        float sinew = body * (0.75f + 0.25f * pulse);
        double[] stations = { 0.6, 0.78, 0.93 };
        for (int k = 0; k < stations.length; k++) {
            List<Vec3> strand = new ArrayList<>(columns);
            double[] widths = new double[columns];
            for (int c = 0; c < columns; c++) {
                double across = -half + width * c / (columns - 1);
                double taper = 1 - 0.7 * Math.abs(across) / Math.max(0.01, half);
                double wobble = Math.sin(time * 0.15 + c * 1.3 + k * 2.1 + seed) * 0.04;
                strand.add(at(profiles.get(c), stations[k]).add(UP.scale(wobble)));
                widths[c] = (0.09 - 0.015 * k) * taper * (1 + 0.15 * pulse) * (1 + fray * 1.5);
            }
            ribbonPath(p, v, strand, camera, widths, RIBBON, seed + 30 + k, k == 2 ? CLOT : TINT, sinew);
        }

        // 3. Knots: where a carried body is gripped, larger at contact; flattened where the crest piles on a stopped one.
        for (int i = 0; i < knots.size(); i++) {
            Knot knot = knots.get(i);
            if (knot.stopped()) {
                double wide = 0.55 + 0.2 * pulse;
                card(p, v, knot.at().subtract(h.scale(0.35)), right, up, wide, wide * 0.32, ANIMUS_FOCUS, seed + 40 + i, CLOT, body);
                card(p, v, knot.at().subtract(h.scale(0.4)), right, up, wide * 0.5, wide * 0.18, FOCUS, seed + 50 + i, CORE, body * 0.8f);
            } else {
                double size = (0.24 + 0.16 * knot.near()) * (1 + 0.15 * pulse);
                card(p, v, knot.at(), right, up, size, size, ANIMUS_FOCUS, seed + 40 + i, TINT, body * 0.9f);
                card(p, v, knot.at(), right, up, size * 0.45, size * 0.45, FOCUS, seed + 50 + i, CORE, body);
            }
        }

        // 4. Business end: the curling lip, its clot underside, a pale seam, and droplets breaking off it.
        for (int c = 0; c < columns; c++) {
            List<Vec3> column = profiles.get(c);
            List<Vec3> lip = column.subList(PROFILE_SAMPLES * 7 / 10, column.size());
            List<Vec3> under = new ArrayList<>(lip.size());
            for (Vec3 point : lip) under.add(point.subtract(UP.scale(0.1 + 0.05 * spans[c])).subtract(h.scale(0.06)));
            ribbonPath(p, v, under, camera, 0.11 * (1 + fray), 0.06, SLASH, seed + 60 + c, CLOT, body);
            ribbonPath(p, v, lip, camera, 0.02, 0.012, RIBBON, seed + 70 + c, CORE, body * 0.85f);
            Vec3 tip = column.get(column.size() - 1);
            int drops = fray > 0 ? 4 : 2;
            for (int d = 0; d < drops; d++) {
                double cycle = (time * 0.09 + d * 0.37 + c * 0.21 + seed * 0.013) % 1;
                Vec3 drop = tip.add(h.scale(0.25 * cycle)).add(s.scale((d - (drops - 1) / 2.0) * 0.18))
                        .subtract(UP.scale(cycle * Math.max(0.6, spans[c]) * 0.8));
                card(p, v, drop, right, up, 0.055, 0.08, SLASH, seed + 80 + c * 4 + d, d % 2 == 0 ? TINT : CLOT,
                        body * (float) (1 - cycle));
            }
        }

        // 5. Motion: the wake lying on the ground behind the crest, and spray trailing against the roll.
        if (track.wake.size() >= 2) {
            Vec3 previous = null;
            int i = 0;
            for (Vec3 sample : track.wake) {
                Vec3 here = sample.subtract(feet).add(UP.scale(0.03));
                if (previous != null) {
                    double fade = 1 - i / (double) track.wake.size();
                    double lane = half * 0.8 * (0.6 + 0.4 * fade);
                    surface(p, v, previous.subtract(s.scale(lane)), here.subtract(s.scale(lane)), here.add(s.scale(lane)),
                            previous.add(s.scale(lane)), POOL, seed + 90 + i, CLOT, body * 0.55f * (float) fade);
                }
                previous = here;
                i++;
            }
        }
        if (phase == HematicTideEntity.Phase.ROLL) {
            for (int i = 0; i < 6; i++) {
                double cycle = (time * 0.11 + i * 0.29 + seed * 0.01) % 1;
                double across = Math.sin(i * 2.39996 + seed) * half * 0.8;
                Vec3 spray = origin.add(s.scale(across)).add(UP.scale(height * (0.7 + 0.4 * cycle)))
                        .subtract(h.scale(0.4 + 1.2 * cycle));
                double size = 0.18 + 0.2 * cycle;
                card(p, v, spray, right, up, size, size * 1.2, WISP, seed + 100 + i, TINT, body * 0.32f * (float) (1 - cycle));
            }
        }
    }

    /**
     * One column of the crest: a cubic Bezier from its foot behind, over its top and forward to the lip, which curls
     * down as {@code curl} rises; on the break the lip falls forward to the ground and the column frays upward.
     */
    private static List<Vec3> profile(Vec3 base, Vec3 h, double tall, double curl, double fall, double fray, double time, int seed) {
        double depth = Math.max(0.8, tall * 1.1);
        double sway = Math.sin(time * 0.2 + seed * 1.7) * 0.05;
        Vec3 p0 = base.add(h.scale(-0.75 * depth));
        Vec3 p1 = base.add(h.scale(-0.55 * depth)).add(UP.scale(tall * 1.05));
        Vec3 p2 = base.add(h.scale((0.35 + 0.2 * curl + sway) * depth)).add(UP.scale(tall * 1.2));
        double lipUp = tall * (0.62 - 0.3 * curl) * (1 - Math.min(1, fall));
        Vec3 p3 = base.add(h.scale((0.55 + 0.25 * curl + 0.6 * fall) * depth)).add(UP.scale(Math.max(0.05, lipUp)));
        List<Vec3> points = new ArrayList<>(PROFILE_SAMPLES + 1);
        for (int i = 0; i <= PROFILE_SAMPLES; i++) {
            double t = i / (double) PROFILE_SAMPLES;
            points.add(bezier(p0, p1, p2, p3, t).add(UP.scale(fray * 0.35 * t)));
        }
        return points;
    }

    /** The point {@code t} of the way along a column's profile. */
    private static Vec3 at(List<Vec3> profile, double t) {
        double f = Math.max(0, Math.min(1, t)) * (profile.size() - 1);
        int i = Math.min(profile.size() - 2, (int) f);
        return profile.get(i).lerp(profile.get(i + 1), f - i);
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double t) {
        double u = 1 - t;
        return a.scale(u * u * u).add(b.scale(3 * u * u * t)).add(c.scale(3 * u * t * t)).add(d.scale(t * t * t));
    }
}
