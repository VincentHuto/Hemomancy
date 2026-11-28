package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.FerricMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuardRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Retort guard, Ferric's school guard (blood moveset, stage 3): the barbs. The forearm stays bare, so the plain
 * block keeps its silhouette; the guard is a collar. Blood leaves the Body section at the sternum and hardens into short
 * iron spine buds over the chest and shoulders (raise, 0 to 4 ticks, staggered). Held, the buds breathe on a heartbeat
 * along a blood-dark seam, and for every melee striker within four blocks that carries needles a spine a needle rises
 * from the collar and points at it, longer as its count grows. A turned hit fires the spine nearest the striker as a
 * short iron streak in a blood sheath, and a bud regrows in its place (0 to 6). A repel fires every spine aimed at the
 * striker at once and the collar recoils with an overshoot (0 to 8), while {@code RETORT_REPEL} rips the needles out of
 * the striker. Lowered, the spines soften back into blood and fray as droplets (0 to 6).
 *
 * <p>{@code RETORT_GUARD} is keyed to the caster and refreshed each pulse; a turned hit, a repel and the lower change its
 * count, so each is timed here from the frame it was first seen. Iron in the solid pass, blood in the Ductilis flow pass.
 */
public final class IronRetortGuardGeometry {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    private static final int LINE = 0, POINT = 3, BLOOD_SHAPE = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Buds on the collar, the arc they span either side of the chest (radians), and how many strikers get spines. */
    private static final int BUDS = 9, STRIKERS = 3;
    private static final double SPAN = Math.toRadians(118);
    /** Spine length bare, and what each needle in its striker adds. */
    private static final double SPINE_BASE = 0.3, SPINE_PER_NEEDLE = 0.14, SPINE_WIDTH = 0.045;
    /** A collar bud's length (and the seeded share added to it) and width, read at a glance from behind the shoulder. */
    private static final double BUD_LENGTH = 0.2, BUD_VARY = 0.08, BUD_WIDTH = 0.055;

    /** What each caster's collar has shown, timed on this client. Render thread only. */
    private static final Map<Integer, Collar> COLLARS = new HashMap<>();

    private static final class Collar {
        /** When the cue was born (its identity) and when the collar last rose (its raise's clock). */
        double born, raisedAt;
        ManipulationVisualPacket seen;
        double turnAt = -99, repelAt = -99, loweredAt = Double.NaN;
        Vec3 turnTo = Vec3.ZERO, repelTo = Vec3.ZERO;
        int repelNeedles;
    }

    private IronRetortGuardGeometry() {}

    /** The collars are keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        COLLARS.clear();
    }

    static boolean handles(Form form) {
        return form == Form.RETORT_GUARD || form == Form.RETORT_REPEL;
    }

    /** The collar is drawn from the caster's pose; the repel is a burst at the striker. */
    static boolean anchored(Form form) {
        return form == Form.RETORT_GUARD;
    }

    /** {@code RETORT_GUARD}, body-anchored: points are world-axis offsets from the caster's feet, {@code feet}. */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha, CasterFrame frame, LivingEntity caster, Vec3 feet) {
        if (alpha <= 0) return;
        Collar collar = observe(packet, time, age);
        if (caster != null) FerricMovesetPoseState.retort(caster.getId(), collar.raisedAt, collar.loweredAt, time);
        double s = frame.scale();
        int seed = Math.floorMod(packet.entityId() * 17, 113);
        double since = time - collar.raisedAt;
        double raise = HemoEasing.smoothstep(since / IronRetortGuardRules.RAISE_TICKS);
        double lower = Double.isNaN(collar.loweredAt) ? 0
                : HemoEasing.smoothstep((time - collar.loweredAt) / IronRetortGuardRules.LOWER_TICKS);
        double sinceRepel = time - collar.repelAt;
        // The collar recoils at a repel: thrown wide, overshooting back.
        double recoil = sinceRepel >= 0 && sinceRepel < IronRetortGuardRules.REPEL_TICKS
                ? Math.sin(Math.min(1, sinceRepel / 3.0) * Math.PI) * (1 - sinceRepel / IronRetortGuardRules.REPEL_TICKS) : 0;
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        float body = alpha * (float) (1 - lower * 0.9);

        // The collar's line round the chest and shoulders, and each bud's base and outward lean on it.
        Vec3 f = frame.forward(), r = frame.right();
        double height = (frame.crouching() ? 1.08 : 1.34) * s;
        List<Vec3> line = new ArrayList<>(BUDS);
        List<Vec3> outward = new ArrayList<>(BUDS);
        for (int i = 0; i < BUDS; i++) {
            double a = SPAN * (i / (BUDS - 1.0) * 2 - 1);
            Vec3 out = f.scale(Math.cos(a)).add(r.scale(Math.sin(a)));
            double rise = 0.07 * s * Math.abs(Math.sin(a));
            double widen = 1 + 0.12 * recoil;
            Vec3 base = UP.scale(height + rise).add(f.scale(Math.cos(a) * 0.17 * s * widen)).add(r.scale(Math.sin(a) * 0.29 * s * widen));
            line.add(base);
            outward.add(out.add(UP.scale(0.45)).normalize());
        }
        Vec3 sternum = UP.scale(height - 0.22 * s).add(f.scale(0.14 * s));
        boolean near = frame.firstPerson();

        // 1. Raise and seam: blood leaves the Body section at the sternum, runs out to each bud, and lies dark along the collar.
        if (flow != FerricDuctilisGeometry.DISCARD && !near) {
            for (int i = 0; i < BUDS; i++) {
                double own = HemoEasing.smoothstep((since - i * 0.25) / 2.5);
                if (own <= 0.01) continue;
                Vec3 to = sternum.lerp(line.get(i), own).add(UP.scale(lower * 0.25 * s * (i % 3) * 0.5));
                ribbonPath(p, flow, List.of(sternum, sternum.lerp(to, 0.5).add(f.scale(0.03 * s)), to), camera, 0.03 * s * (1 + lower),
                        0.018 * s, BLOOD_SHAPE, seed + i, BLOOD, body * (0.7f + 0.3f * pulse) * (float) (1 - raise * 0.4));
            }
            if (raise > 0.5) ribbonPath(p, flow, line, camera, 0.04 * s * (1 + lower * 1.5), BLOOD_SHAPE, seed + 20, CLOT,
                    body * (float) ((raise - 0.5) * 2) * (0.75f + 0.25f * pulse));
            LuxUmbraGeometry.card(p, flow, sternum, right, up, 0.08 * s * (1.2 - raise * 0.5), 0.08 * s * (1.2 - raise * 0.5),
                    POINT, seed + 21, CORE, body * (float) (1 - raise * 0.6));
        }

        // 2. Buds: short iron spines, staggered as they harden, breathing on the heartbeat; softened back into blood when lowered.
        int firing = nearest(line, collar.turnTo.subtract(feet));
        double sinceTurn = time - collar.turnAt;
        boolean turned = sinceTurn >= 0 && sinceTurn < IronRetortGuardRules.TURN_TICKS;
        for (int i = 0; i < BUDS; i++) {
            if (near && Math.abs(i - (BUDS - 1) / 2.0) < 2.5) continue;
            double grow = HemoEasing.smoothstep((since - 0.5 - i * 0.3) / 2.0) * (1 - lower);
            // The bud that fired regrows over the turned hit's last ticks.
            if (turned && i == firing) grow *= HemoEasing.smoothstep((sinceTurn - 2) / 4.0);
            if (grow <= 0.01) continue;
            double length = (BUD_LENGTH + BUD_VARY * ((i * 0.618) % 1.0)) * s * grow * (1 + 0.18 * pulse * Math.sin(time * 0.9 + i * 1.7 + seed));
            spine(p, iron, line.get(i), outward.get(i), length, BUD_WIDTH * s, seed + 30 + i, body * (float) Math.min(1, grow * 1.4));
            if (flow != FerricDuctilisGeometry.DISCARD && !near && grow < 0.95)
                LuxUmbraGeometry.card(p, flow, line.get(i), right, up, 0.035 * s, 0.035 * s, BLOOD_SHAPE, seed + 40 + i, CLOT, body * (float) (1 - grow));
            // Lowered: the bud's blood runs off it as droplets.
            if (lower > 0 && flow != FerricDuctilisGeometry.DISCARD) {
                Vec3 drop = line.get(i).add(outward.get(i).scale(0.05 * s)).add(UP.scale(-0.4 * s * lower * lower));
                LuxUmbraGeometry.card(p, flow, drop, right, up, 0.03 * s, 0.045 * s, BLOOD_SHAPE, seed + 50 + i, i % 2 == 0 ? BLOOD : CLOT,
                        alpha * (float) (1 - lower));
            }
        }

        // 3. Spines aimed at needled strikers: one a needle, longer for every needle the striker already carries.
        if (Double.isNaN(collar.loweredAt) && caster != null) {
            float partial = (float) (time - Math.floor(time));
            List<LivingEntity> strikers = strikers(caster, feet);
            for (int k = 0; k < strikers.size(); k++) {
                LivingEntity striker = strikers.get(k);
                int needles = LodgedNeedles.count(striker);
                Vec3 chest = striker.getPosition(partial).add(0, striker.getBbHeight() * 0.6, 0).subtract(feet);
                boolean repelling = sinceRepel >= 0 && sinceRepel < 3 && collar.repelTo.subtract(feet).distanceToSqr(chest) < 4;
                for (int n = 0; n < needles; n++) {
                    int at = Math.min(BUDS - 1, Math.max(0, nearest(line, chest) + (n % 2 == 0 ? n / 2 : -(n + 1) / 2)));
                    Vec3 base = line.get(at);
                    if (near) base = base.add(f.scale(0.35 * s)).add(UP.scale(-0.08 * s));
                    Vec3 aim = chest.subtract(base).normalize();
                    double rose = HemoEasing.smoothstep((since - 1.5 - n * 0.4) / 2.5) * raise;
                    double length = (SPINE_BASE + SPINE_PER_NEEDLE * needles) * s * rose * (1 + 0.1 * pulse);
                    // A repel fires them all: each spine leaves the collar for the striker.
                    double flight = repelling ? HemoEasing.easeInOutCubic(sinceRepel / 3.0) : 0;
                    Vec3 root = base.lerp(chest.subtract(aim.scale(length)), flight);
                    spine(p, iron, root, aim, length, SPINE_WIDTH * s, seed + 60 + k * 7 + n, alpha * (float) Math.min(1, rose * 1.3));
                    if (flow != FerricDuctilisGeometry.DISCARD && rose > 0.3 && !near)
                        ribbonPath(p, flow, List.of(base, root.add(aim.scale(length * 0.2))), camera, 0.012 * s, 0.004 * s, LINE,
                                seed + 70 + n, CORE, alpha * 0.55f);
                }
            }
        }

        // 4. A turned hit: the spine nearest the striker fires as a short iron streak in a blood sheath.
        if (turned) {
            Vec3 base = line.get(firing);
            if (near) base = base.add(f.scale(0.35 * s));
            Vec3 target = collar.turnTo.subtract(feet).add(0, 1.0 * s, 0);
            Vec3 aim = target.subtract(base);
            double distance = Math.max(0.3, aim.length());
            aim = aim.scale(1 / distance);
            double t = HemoEasing.easeInOutCubic(Math.min(1, sinceTurn / 2.0));
            Vec3 dart = base.add(aim.scale(distance * t));
            float fade = alpha * (float) (1 - HemoEasing.smoothstep((sinceTurn - 2) / 4.0));
            if (sinceTurn < 3) spine(p, iron, dart.subtract(aim.scale(0.3 * s)), aim, 0.3 * s, 0.03 * s, seed + 90, fade);
            if (flow != FerricDuctilisGeometry.DISCARD) {
                ribbonPath(p, flow, List.of(base, base.lerp(dart, 0.5), dart), camera, 0.05 * s * (1 + sinceTurn * 0.15), 0.02 * s,
                        BLOOD_SHAPE, seed + 91, BLOOD, fade * 0.85f);
                ribbonPath(p, flow, List.of(base, dart), camera, 0.01 * s, LINE, seed + 92, CORE, fade);
                if (sinceTurn >= 2) for (int i = 0; i < 5; i++) {
                    double a = i * 2.39996 + seed;
                    Vec3 ray = aim.scale(-0.6).add(perpendicular(aim, a)).normalize();
                    double reach = (0.15 + 0.12 * (sinceTurn - 2)) * s;
                    ribbonPath(p, flow, List.of(target, target.add(ray.scale(reach))), camera, 0.02 * s, 0.004 * s, LINE,
                            seed + 93 + i, CORE, fade);
                }
            }
        }
    }

    /** {@code RETORT_REPEL} at the striker: its needles burst out away from the caster in blood, with a pale flash. */
    static void burst(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        int needles = Math.max(1, Math.min(5, Math.round(packet.radius())));
        Vec3 away = packet.from().subtract(packet.to()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : away.normalize();
        int seed = Math.floorMod(packet.count() * 13, 113);
        double out = HemoEasing.easeOutCubic(Math.min(1, age / 5.0));
        float fade = alpha * (float) (1 - HemoEasing.smoothstep((age - 3) / 5.0));
        for (int i = 0; i < needles; i++) {
            double a = i * 2.39996 + seed;
            Vec3 dir = away.scale(0.8).add(perpendicular(away, a).scale(0.65)).add(UP.scale(0.25)).normalize();
            Vec3 at = dir.scale(1.3 * out).add(UP.scale(-0.3 * age * age / 25));
            Vec3 axis = dir.scale(-1).add(UP.scale(0.4 * out)).normalize();
            LodgedNeedleMarks.shaft(p, iron, at, axis, 0.38, 0.022, seed + i, alpha * (float) (1 - HemoEasing.smoothstep((age - 3) / 4.0)));
            if (flow == FerricDuctilisGeometry.DISCARD) continue;
            ribbonPath(p, flow, List.of(dir.scale(0.1), dir.scale(0.6 * out).add(UP.scale(-0.04)), at), camera, 0.05 * (1 - out * 0.5),
                    0.012, BLOOD_SHAPE, seed + 10 + i, BLOOD, fade);
            LuxUmbraGeometry.card(p, flow, at.add(UP.scale(-0.2 * out)), right, up, 0.04, 0.06, BLOOD_SHAPE, seed + 20 + i, CLOT, fade);
        }
        if (flow == FerricDuctilisGeometry.DISCARD) return;
        double flash = Math.max(0.1, 0.55 - age * 0.09);
        LuxUmbraGeometry.card(p, flow, Vec3.ZERO, right, up, flash, flash, POINT, seed + 30, CORE, fade);
        LuxUmbraGeometry.card(p, flow, Vec3.ZERO, right, up, flash * 1.6, flash * 1.4, BLOOD_SHAPE, seed + 31, BLOOD, fade * 0.6f);
        // Three parallel streaks thrown away from the caster: the striker is flung back.
        for (int i = -1; i <= 1; i++) {
            Vec3 across = perpendicular(away, Math.PI / 2).scale(i * 0.14);
            double reach = 0.4 + 1.2 * out;
            ribbonPath(p, flow, List.of(across.subtract(away.scale(0.2)), across.add(away.scale(reach))), camera, 0.035, 0.008, LINE,
                    seed + 40 + i, CORE, fade * 0.9f);
        }
    }

    /** Records what changed on this caster's collar since the last frame, and returns it. */
    private static Collar observe(ManipulationVisualPacket packet, double time, float age) {
        double born = time - age;
        Collar collar = COLLARS.get(packet.entityId());
        if (collar == null || Math.abs(collar.born - born) > 0.5 || time < collar.born) {
            collar = new Collar();
            collar.born = born;
            collar.raisedAt = born;
            COLLARS.put(packet.entityId(), collar);
            if (COLLARS.size() > 64) COLLARS.values().removeIf(old -> time - old.born > 2400 || time < old.born);
        }
        if (collar.seen != packet) {
            collar.seen = packet;
            switch (packet.count()) {
                case 1 -> {
                    collar.turnAt = time;
                    collar.turnTo = packet.to();
                }
                case 2 -> {
                    collar.repelAt = time;
                    collar.repelTo = packet.to();
                    collar.repelNeedles = Math.round(packet.radius());
                }
                case 3 -> {
                    if (Double.isNaN(collar.loweredAt)) collar.loweredAt = time;
                }
                default -> {
                    // Raised again on a cue still lowering: the collar rises afresh.
                    if (!Double.isNaN(collar.loweredAt)) {
                        collar.loweredAt = Double.NaN;
                        collar.raisedAt = time;
                    }
                }
            }
        }
        return collar;
    }

    /** Living bodies within the spine range of {@code caster} that carry needles, nearest first. */
    private static List<LivingEntity> strikers(LivingEntity caster, Vec3 feet) {
        List<LivingEntity> found = new ArrayList<>(caster.level().getEntitiesOfClass(LivingEntity.class,
                caster.getBoundingBox().inflate(IronRetortGuardRules.SPINE_RANGE),
                body -> body != caster && body.isAlive() && !body.isInvisible() && LodgedNeedles.needled(body)));
        found.sort(Comparator.comparingDouble((Entity body) -> body.distanceToSqr(caster)));
        return found.size() > STRIKERS ? found.subList(0, STRIKERS) : found;
    }

    private static int nearest(List<Vec3> line, Vec3 to) {
        int best = (line.size() - 1) / 2;
        double closest = Double.MAX_VALUE;
        for (int i = 0; i < line.size(); i++) {
            double d = line.get(i).distanceToSqr(to);
            if (d < closest) {
                closest = d;
                best = i;
            }
        }
        return best;
    }

    /**
     * One iron spine from {@code base} along {@code direction} (a unit vector): a four-sided thorn, square at the root,
     * swelling a little before it narrows to the point, so it reads as forged rather than grown.
     */
    private static void spine(PoseStack p, VertexConsumer iron, Vec3 base, Vec3 direction, double length, double radius, int seed, float alpha) {
        if (iron == FerricDuctilisGeometry.DISCARD || length < 0.01 || alpha <= 0.002) return;
        Vec3 a = perpendicular(direction, Math.PI / 4), b = perpendicular(direction, Math.PI * 3 / 4);
        Vec3[] root = new Vec3[4], swell = new Vec3[4];
        Vec3 middle = base.add(direction.scale(length * 0.3));
        for (int k = 0; k < 4; k++) {
            Vec3 side = (k % 2 == 0 ? a : b).scale(k < 2 ? 1 : -1);
            root[k] = base.add(side.scale(radius));
            swell[k] = middle.add(side.scale(radius * 1.15));
        }
        Vec3 tip = base.add(direction.scale(length));
        int[] order = {0, 1, 2, 3};
        for (int i = 0; i < 4; i++) {
            int k = order[i], n = order[(i + 1) % 4];
            FerricDuctilisGeometry.quad(p, iron, root[k], root[n], swell[n], swell[k], 0, seed + i, TINT, alpha);
            FerricDuctilisGeometry.quad(p, iron, swell[k], swell[n], tip, tip, 0, seed + 4 + i, TINT, alpha);
        }
    }

    /** A unit vector perpendicular to {@code axis}, turned {@code angle} radians about it. */
    private static Vec3 perpendicular(Vec3 axis, double angle) {
        Vec3 a = axis.normalize();
        Vec3 reference = Math.abs(a.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = a.cross(reference).normalize(), second = first.cross(a).normalize();
        return first.scale(Math.cos(angle)).add(second.scale(Math.sin(angle)));
    }
}
