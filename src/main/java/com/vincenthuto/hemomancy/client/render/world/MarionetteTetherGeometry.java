package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.card;
import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.player.DuctilisMovesetPoseState;
import com.vincenthuto.hemomancy.common.entity.menagerie.MenagerieLeash;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.MarionetteTetherRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Command's puppet (blood moveset, stage 3: Sanguine Marionette held as the Command family's hold). A puppeteer's
 * control, never a leash, and nothing at the nape, which is left to Hematic Impressment's sigil (the nerve command's own
 * look) that the accent hands over to. Back to front:
 * <ol>
 * <li><b>Cross-bar</b>: a short crackling bar floating over the caster's hand (the first-person palm, or the posed
 * hand), tipping toward the side the puppet is steered to.</li>
 * <li><b>Strings</b>: four fine lines in a faint glow shell from the bar's ends to the puppet's two shoulders and two
 * knees, with a slight catenary sag and a seeded sway.</li>
 * <li><b>Order</b>: each order snaps taut the strings that move the limbs toward it (a pale pulse runs down them, the
 * others slacken); at an ordered face a nerve sprig pinned into the block flares and withers; at an ordered enemy its
 * body crackles.</li>
 * <li><b>Joints</b>: a spark where each string meets its joint.</li>
 * </ol>
 * Timeline ({@link MarionetteTetherRules}): the strings emerge from the bar 0 to 4, sway while held, snap 0 to 6 on an
 * order, and part from the bar first as the hold lets go. The cues are the existing {@code MARIONETTE_TETHER} (keyed to
 * the puppet, to the caster's eyes, radius its height, count the caster's id) and {@code MARIONETTE_ORDER} (keyed to
 * the puppet, to the destination, count the ordered enemy's id or -1). A creature on a menagerie leash and Vesper's
 * borrowed threads share those forms and keep the older thread ({@link #puppet}). On the Ductilis nerve material;
 * points are offsets from the puppet's feet.
 */
public final class MarionetteTetherGeometry {
    private static final int NERVE = FerricDuctilisGeometry.NERVE, CORE = 0xFFD2C4;
    /** Ductilis shader shapes. */
    private static final int LINE = 0, GLOW = 1, CRACKLE = 2, SPARK = 3;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int STRING_SAMPLES = 10;
    /** A ground order counts as new when its point moves this far; an enemy order when its enemy changes. */
    private static final double ORDER_MOVED = 0.6;
    /** An order no cue has refreshed for this long is forgotten. */
    private static final double ORDER_KEEP = 100;

    /** The last order seen on each puppet: where, at whom, when it snapped, and which side of the puppet it lies. */
    private record Order(Vec3 to, int enemy, double at, double side, double seen) {}

    private static final Map<Integer, Order> ORDERS = new HashMap<>();

    private MarionetteTetherGeometry() {}

    static boolean handles(Form form) {
        return form == Form.MARIONETTE_TETHER || form == Form.MARIONETTE_ORDER;
    }

    /**
     * The Command's puppet the cue is keyed to, or null when the cue is someone else's use of the form: a burst with no
     * body (Vesper's threads) or a creature on a menagerie leash, which keep the older thread.
     */
    static LivingEntity puppet(ManipulationVisualPacket packet, Entity body) {
        if (packet.entityId() < 0 || !(body instanceof LivingEntity living) || MenagerieLeash.isLed(body)) return null;
        return living;
    }

    /** Entity ids are reused by the next world: forgotten on logout. */
    public static void clear() {
        ORDERS.clear();
    }

    /**
     * Draws a puppet's strings (the tether cue: {@code frame} is the caster's, {@code caster} the caster) or its order
     * (the order cue). {@code camera} and every point are offsets from the puppet's feet {@code from}.
     */
    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha, LivingEntity puppet, Entity caster, CasterFrame frame, Vec3 from, ClientLevel level) {
        if (alpha <= 0) return;
        float partial = (float) (time - Math.floor(time));
        if (packet.form() == Form.MARIONETTE_ORDER) order(packet, p, v, camera, right, up, time, alpha, puppet, from, level, partial);
        else if (caster != null && frame != null) strings(packet, p, v, camera, right, up, time, age, alpha, puppet, caster, frame, partial);
    }

    private static void strings(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float age, float alpha, LivingEntity puppet, Entity caster, CasterFrame frame, float partial) {
        int seed = Math.floorMod(packet.entityId(), 113);
        double h = Math.max(0.6, puppet.getBbHeight()), w = Math.max(0.3, puppet.getBbWidth());
        Order order = ORDERS.get(puppet.getId());
        double since = order == null ? -1 : time - order.at();
        double snap = MarionetteTetherRules.snap(since);
        DuctilisMovesetPoseState.command(caster.getId(), time, order == null ? Double.NaN : order.at());

        // The caster's frame of the bar: its right along the aim's flat right, tipped toward the side the puppet goes.
        Vec3 look = frame.look().lengthSqr() < 1e-6 ? frame.forward() : frame.look().normalize();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-6 ? frame.forward() : flat.normalize();
        Vec3 barRight = flat.cross(UP).normalize();
        double tip = order == null ? 0 : Mth.clamp(order.side(), -1, 1) * MarionetteTetherRules.BAR_TIP * (0.4 + 0.6 * snap);
        Vec3 center = frame.hand().add(UP.scale(MarionetteTetherRules.BAR_RISE * frame.scale())).add(look.scale(0.08));
        Vec3 half = barRight.scale(MarionetteTetherRules.BAR_HALF * frame.scale());
        Vec3 barLeft = center.subtract(half).add(UP.scale(tip * MarionetteTetherRules.BAR_HALF));
        Vec3 barRightEnd = center.add(half).subtract(UP.scale(tip * MarionetteTetherRules.BAR_HALF));

        // The puppet's joints, its right side turned to the bar's right so the strings never cross.
        double yaw = Math.toRadians(Mth.rotLerp(partial, puppet.yBodyRotO, puppet.yBodyRot));
        Vec3 puppetRight = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        if (puppetRight.dot(barRight) < 0) puppetRight = puppetRight.scale(-1);

        double fray = 1 - alpha;
        double parted = MarionetteTetherRules.partedFromBar(fray);
        double emerge = MarionetteTetherRules.emerge(age);

        // 1. The cross-bar.
        float barAlpha = alpha * (float) (1 - parted);
        if (barAlpha > 0.002) {
            float flicker = (float) (0.75 + 0.25 * Math.sin(time * 1.4 + seed));
            ribbonPath(p, v, List.of(barLeft, barLeft.lerp(barRightEnd, 0.5).add(UP.scale(0.015)), barRightEnd), camera, 0.12, 0.12,
                    LINE, seed, NERVE, barAlpha * flicker);
            ribbonPath(p, v, List.of(barLeft, barRightEnd), camera, 0.05, 0.05, LINE, seed + 1, CORE, barAlpha * 0.75f);
            card(p, v, barLeft.lerp(barRightEnd, 0.5), right, up, 0.22, 0.12, CRACKLE, seed + 4, NERVE, barAlpha * flicker);
            card(p, v, barLeft, right, up, 0.13, 0.13, SPARK, seed + 2, NERVE, barAlpha);
            card(p, v, barRightEnd, right, up, 0.13, 0.13, SPARK, seed + 3, NERVE, barAlpha);
        }

        // 2. and 4. The strings and their joints.
        for (int i = 0; i < MarionetteTetherRules.STRINGS; i++) {
            boolean rightEnd = MarionetteTetherRules.rightEnd(i), shoulder = MarionetteTetherRules.shoulder(i);
            Vec3 anchor = rightEnd ? barRightEnd : barLeft;
            Vec3 joint = UP.scale(h * (shoulder ? MarionetteTetherRules.SHOULDER_HEIGHT : MarionetteTetherRules.KNEE_HEIGHT))
                    .add(puppetRight.scale((rightEnd ? 1 : -1) * w * (shoulder ? MarionetteTetherRules.SHOULDER_OUT : MarionetteTetherRules.KNEE_OUT)));
            boolean taut = order != null && MarionetteTetherRules.taut(i, order.enemy() >= 0, order.side());
            double sag = MarionetteTetherRules.sag(taut, snap);
            double length = anchor.distanceTo(joint);
            Vec3 sway = barRight.scale(Math.sin(time * 0.09 + seed + i * 1.3) * 0.035 * (taut ? 1 - snap : 1));
            List<Vec3> points = new ArrayList<>(STRING_SAMPLES + 1);
            for (int k = 0; k <= STRING_SAMPLES; k++) {
                double t = k / (double) STRING_SAMPLES;
                if (t < parted - 1e-6 || t > emerge + 1e-6) continue;
                double bow = Math.sin(t * Math.PI);
                // A parted string falls slack onto the puppet from the bar's end down.
                points.add(anchor.lerp(joint, t).subtract(UP.scale(sag * length * bow + fray * 0.5 * (1 - t)))
                        .add(sway.scale(bow)));
            }
            if (points.size() >= 2) {
                float bright = alpha * (float) (taut ? 0.85 + 0.15 * snap : 0.7 - 0.25 * snap);
                ribbonPath(p, v, points, camera, 0.14, 0.12, GLOW, seed + 10 + i, NERVE, bright * 0.22f);
                ribbonPath(p, v, points, camera, 0.1, 0.085, LINE, seed + 20 + i, NERVE, bright);
                double pulse = taut ? MarionetteTetherRules.pulse(since) : -1;
                if (pulse >= 0) {
                    Vec3 at = points.get((int) Math.min(points.size() - 1, Math.round(pulse * (points.size() - 1))));
                    card(p, v, at, right, up, 0.18, 0.18, SPARK, seed + 30 + i, CORE, alpha * (float) (0.6 + 0.4 * snap));
                }
            }
            if (emerge >= 1) {
                float beat = (float) (0.8 + 0.2 * Math.sin(time * 0.7 + i * 1.7 + seed));
                card(p, v, joint, right, up, 0.14 + 0.08 * (taut ? snap : 0), 0.14 + 0.08 * (taut ? snap : 0), SPARK, seed + 40 + i,
                        NERVE, alpha * beat);
            }
        }
    }

    /** An order: a nerve sprig pinned into an ordered face, or a crackle over an ordered enemy; the snap is timed here. */
    private static void order(ManipulationVisualPacket packet, PoseStack p, VertexConsumer v, Vec3 camera, Vec3 right, Vec3 up,
            double time, float alpha, LivingEntity puppet, Vec3 from, ClientLevel level, float partial) {
        ORDERS.values().removeIf(old -> time - old.seen() > ORDER_KEEP);
        int enemyId = packet.count();
        Entity enemy = enemyId >= 0 ? level.getEntity(enemyId) : null;
        Vec3 destination = enemy != null ? enemy.getPosition(partial) : packet.to();
        double yaw = Math.toRadians(Mth.rotLerp(partial, puppet.yBodyRotO, puppet.yBodyRot));
        Vec3 puppetRight = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 toward = destination.subtract(from).multiply(1, 0, 1);
        double side = toward.lengthSqr() < 1e-6 ? 0 : puppetRight.dot(toward.normalize());
        Order last = ORDERS.get(puppet.getId());
        boolean fresh = last == null || last.enemy() != enemyId
                || enemyId < 0 && last.to().distanceToSqr(packet.to()) > ORDER_MOVED * ORDER_MOVED;
        Order now = fresh ? new Order(packet.to(), enemyId, time, side, time) : new Order(last.to(), last.enemy(), last.at(), side, time);
        ORDERS.put(puppet.getId(), now);
        double since = time - now.at();
        int seed = Math.floorMod(packet.entityId() * 31 + enemyId, 113);
        if (enemy instanceof LivingEntity body) {
            // The ordered enemy's body crackles, bright on the order, then a low steady crackle while it stands.
            float strength = alpha * (float) (0.25 + 0.75 * MarionetteTetherRules.snap(since));
            Vec3 feet = destination.subtract(from);
            double h = body.getBbHeight(), w = body.getBbWidth();
            double step = Math.floor(time * 3);
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2 + seed + step * 0.7;
                Vec3 round = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(w * 0.55);
                Vec3 low = feet.add(round).add(UP.scale(h * 0.2));
                Vec3 high = feet.add(round.scale(0.7)).add(UP.scale(h * 0.85));
                Vec3 mid = low.lerp(high, 0.5).add(round.scale(0.35 * Math.sin(step + k)));
                ribbonPath(p, v, List.of(low, mid, high), camera, 0.12, 0.06, LINE, seed + k, NERVE, strength);
            }
            float flash = (float) MarionetteTetherRules.snap(since);
            if (flash > 0.002) card(p, v, feet.add(UP.scale(h * 0.55)), right, up, 0.5 * flash, 0.5 * flash, SPARK, seed + 8, CORE,
                    alpha * flash);
            return;
        }
        // An ordered face: a nerve sprig pinned into the block, flaring and withering to a stub while the order stands.
        float sprig = MarionetteTetherRules.sprig(since);
        if (sprig <= 0.002) return;
        Vec3 root = packet.to().subtract(from).subtract(UP.scale(0.04));
        double grown = Math.min(1, since / MarionetteTetherRules.SPRIG_FLARE_TICKS);
        double wither = Math.max(0, (since - MarionetteTetherRules.SPRIG_FLARE_TICKS)
                / (MarionetteTetherRules.SNAP_TICKS - MarionetteTetherRules.SPRIG_FLARE_TICKS));
        double height = 0.6 * grown * (1 - 0.45 * Math.min(1, wither));
        Vec3 top = root.add(UP.scale(height));
        ribbonPath(p, v, List.of(root, root.lerp(top, 0.5).add(0.02 * Math.sin(seed), 0, 0.02 * Math.cos(seed)), top), camera, 0.12, 0.05,
                LINE, seed, NERVE, alpha * sprig);
        for (int k = 0; k < 3; k++) {
            double a = k * Math.PI * 2 / 3 + seed;
            Vec3 at = root.lerp(top, 0.45 + 0.2 * k);
            // The branches reach out on the flare and droop as the sprig withers.
            Vec3 twig = at.add(Math.cos(a) * 0.2 * grown, (0.12 - 0.24 * Math.min(1, wither)) * grown, Math.sin(a) * 0.2 * grown);
            ribbonPath(p, v, List.of(at, twig), camera, 0.07, 0.025, LINE, seed + 1 + k, NERVE, alpha * sprig * 0.9f);
        }
        card(p, v, top, right, up, 0.14 + 0.24 * sprig, 0.14 + 0.24 * sprig, SPARK, seed + 5, CORE, alpha * sprig);
    }
}
