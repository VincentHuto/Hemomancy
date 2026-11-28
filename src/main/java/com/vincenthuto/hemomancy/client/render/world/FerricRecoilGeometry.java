package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.player.FerricMovesetPoseState;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Ferric Recoil, Ferric's school movement (blood moveset, stage 3), at the push point. A print of iron plates spreads
 * over the face's plane from the contact, laid flat on it, not turned to the camera; on a shoved body the print sits on
 * its hide facing the caster (strike, 0 to 2 ticks). A blood ribbon runs from the caster's soles (a kick) or palm (a
 * shove) to the print, stretched and thinning as they part, and breaks (push, 2 to 6). The print cracks into plates that
 * drop away with gravity and the ribbon's ends fray upward (fray, 6 to 14).
 *
 * <p>A burst cue: {@code from} the contact, {@code to} the caster's feet at the push, radius the kind (1 shove, 2 wall,
 * 3 floor, 4 ceiling), count the shoved body's id or the face's 3D data value. The caster is the player nearest
 * {@code to} when the cue is first drawn. Iron in the solid pass, blood in the Ductilis flow pass.
 */
final class FerricRecoilGeometry {
    private static final int CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    private static final int LINE = 0, POINT = 3, BLOOD_SHAPE = 4;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    /** Plates in the print, and how far it spreads on a face and on a hide. */
    private static final int PLATES = 9;
    private static final double SPREAD = 0.8, HIDE_SPREAD = 0.4;
    /** Plate size against the first build's (read too small at a stride's distance in the client proof). */
    private static final double PLATE_SCALE = 1.5;
    private static final int RIBBON_SAMPLES = 10;
    /** The ribbon's width where the limb meets the print, and the least share of it a long push thins it to. */
    private static final double RIBBON_WIDTH = 0.24, LEAST_THIN = 0.7;
    /** How far the ribbon writhes across its line, so it reads as blood running, not a drawn wire. */
    private static final double WRITHE = 0.07;
    /** The caster each cue found when first drawn (the player id, or -1). */
    private static final WeakHashMap<ManipulationVisualPacket, Integer> CASTERS = new WeakHashMap<>();

    private FerricRecoilGeometry() {}

    static boolean handles(Form form) {
        return form == Form.FERRIC_RECOIL;
    }

    static void draw(ManipulationVisualPacket packet, PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera,
            Vec3 right, Vec3 up, double time, float age, float alpha) {
        if (alpha <= 0) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        float partial = (float) (time - Math.floor(time));
        int kind = Math.round(packet.radius());
        boolean shove = kind == FerricRecoilRules.Kind.SHOVE.ordinal();
        Vec3 origin = packet.from();
        int seed = Math.floorMod(origin.hashCode(), 113);

        // Where the print lies and which way the face looks, as offsets from the contact.
        Vec3 anchor = Vec3.ZERO, normal;
        Entity shoved = shove ? level.getEntity(packet.count()) : null;
        if (shove) {
            Vec3 toCaster = packet.to().subtract(origin).multiply(1, 0, 1);
            normal = toCaster.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : toCaster.normalize();
            if (shoved instanceof LivingEntity body) {
                // The print rides the shoved body's hide, on the side toward where the caster stood.
                anchor = body.getPosition(partial).add(0, body.getBbHeight() * 0.55, 0).add(normal.scale(body.getBbWidth() * 0.52))
                        .subtract(origin);
            }
        } else {
            Direction face = Direction.from3DDataValue(Math.floorMod(packet.count(), 6));
            normal = Vec3.atLowerCornerOf(face.getNormal());
            anchor = normal.scale(0.03);
        }
        Vec3[] plane = plane(normal);

        int casterId = CASTERS.computeIfAbsent(packet, cue -> nearestPlayer(level, cue.to()));
        Entity caster = casterId >= 0 ? level.getEntity(casterId) : null;
        if (caster != null) FerricMovesetPoseState.recoiled(casterId, time - age, kind);

        double strike = HemoEasing.smoothstep(age / (double) FerricRecoilRules.STRIKE_END);
        double push = HemoEasing.clamp01((age - FerricRecoilRules.STRIKE_END) / (double) (FerricRecoilRules.PUSH_END - FerricRecoilRules.STRIKE_END));
        double fray = HemoEasing.smoothstep((age - FerricRecoilRules.PUSH_END) / (double) (FerricRecoilRules.FRAY_END - FerricRecoilRules.PUSH_END));
        double spread = (shove ? HIDE_SPREAD : SPREAD) * strike;
        // A pale strike flash at the contact.
        if (age < 3 && flow != FerricDuctilisGeometry.DISCARD)
            LuxUmbraGeometry.card(p, flow, anchor.add(normal.scale(0.05)), right, up, 0.55 * (1 - age / 3), 0.55 * (1 - age / 3), POINT,
                    seed, CORE, alpha);

        // 1. The print: plates laid flat over the plane from the contact, cracking and dropping away as it frays.
        for (int i = 0; i < PLATES; i++) {
            double a = i * 2.39996 + seed * 0.3;
            double r = i == 0 ? 0 : spread * (0.45 + 0.55 * ((i * 0.618) % 1.0));
            Vec3 at = anchor.add(plane[0].scale(Math.cos(a) * r)).add(plane[1].scale(Math.sin(a) * r * 1.35));
            double fall = fray * fray;
            // Cracked off the face: a little outward, then down with gravity, tumbling.
            at = at.add(normal.scale(0.15 * fray * (1 + i % 3 * 0.3))).add(UP.scale(-1.4 * fall));
            double size = (i == 0 ? 0.22 : 0.14 + 0.05 * (i % 3)) * PLATE_SCALE * (shove ? 0.7 : 1);
            float formation = alpha * (float) (strike * (1 - HemoEasing.smoothstep((fray - 0.55) / 0.45)));
            if (formation <= 0.002 || iron == FerricDuctilisGeometry.DISCARD) continue;
            p.pushPose();
            p.translate(at.x, at.y, at.z);
            p.mulPose(new Quaternionf().rotationTo(0, 0, 1, (float) normal.x, (float) normal.y, (float) normal.z));
            p.mulPose(Axis.ZP.rotation((float) (a + i)));
            p.mulPose(Axis.XP.rotation((float) (fray * (1.2 + 0.4 * (i % 3)))));
            FerricDuctilisGeometry.plate(p, iron, Vec3.ZERO, size, size * 0.8, 0.03, seed + i * 5, formation);
            p.popPose();
        }
        if (flow == FerricDuctilisGeometry.DISCARD) return;

        // 2. The ribbon from the caster's soles or palm to the print, stretched thinner as they part, broken by the fray.
        if (age >= FerricRecoilRules.STRIKE_END * 0.5 && fray < 1) {
            Vec3 limb = caster == null ? packet.to().subtract(origin) : limb(caster, partial, shove).subtract(origin);
            double distance = limb.distanceTo(anchor);
            double thin = Math.max(LEAST_THIN, 1.5 / Math.max(1.5, distance));
            // Whole while they part; from the fray it breaks in the middle and the gap widens.
            double gap = fray * 0.28;
            List<Vec3> path = new ArrayList<>(RIBBON_SAMPLES + 1);
            List<Vec3> loose = new ArrayList<>(RIBBON_SAMPLES + 1);
            for (int i = 0; i <= RIBBON_SAMPLES; i++) {
                double t = i / (double) RIBBON_SAMPLES;
                // The ribbon bows away from the face, sags a little, and its loose ends drift upward as it frays.
                Vec3 at = anchor.lerp(limb, t).add(normal.scale(Math.sin(t * Math.PI) * 0.2 * (1 - push * 0.6)))
                        .add(UP.scale(-Math.sin(t * Math.PI) * 0.12 * push + fray * 0.4 * Math.abs(t - 0.5)))
                        .add(plane[0].scale(Math.sin(t * Math.PI) * Math.sin(t * Math.PI * 3 + time * 0.9 + seed) * WRITHE * (1 - fray)));
                if (gap <= 0 || t < 0.5 - gap) path.add(at);
                else if (t > 0.5 + gap) loose.add(at);
            }
            float body = alpha * (float) (1 - fray * 0.9);
            double width = RIBBON_WIDTH * thin * (1 - push * 0.45) * (1 + fray * 1.4);
            for (List<Vec3> part : List.of(path, loose)) {
                if (part.size() < 2) continue;
                ribbonPath(p, flow, part, camera, width, width * 0.6, BLOOD_SHAPE, seed + 20 + part.size(), BLOOD, body);
                ribbonPath(p, flow, part, camera, 0.025 * thin, 0.01, LINE, seed + 30 + part.size(), CORE, body * 0.8f);
            }
            // A clot bead at each end, the print's and the limb's.
            LuxUmbraGeometry.card(p, flow, anchor.add(normal.scale(0.04)), right, up, 0.12, 0.12, BLOOD_SHAPE, seed + 40, CLOT, body);
            LuxUmbraGeometry.card(p, flow, limb, right, up, 0.09, 0.09, BLOOD_SHAPE, seed + 41, CLOT, body * 0.8f);
        }

        // 3. The fray: droplets shaken off the cracking print, falling.
        if (fray > 0) for (int d = 0; d < 4; d++) {
            double t = Math.max(0, fray - d * 0.12);
            if (t <= 0) continue;
            double a = d * 2.39996 + seed;
            Vec3 drop = anchor.add(plane[0].scale(Math.cos(a) * spread * 0.6)).add(plane[1].scale(Math.sin(a) * spread * 0.6))
                    .add(normal.scale(0.1 * t)).add(UP.scale(-1.1 * t * t));
            LuxUmbraGeometry.card(p, flow, drop, right, up, 0.06, 0.09, BLOOD_SHAPE, seed + 50 + d, d % 2 == 0 ? BLOOD : CLOT,
                    alpha * (float) (1 - t));
        }
    }

    /** Where the push left the caster: the soles for a kick, the main palm for a shove. */
    private static Vec3 limb(Entity caster, float partial, boolean shove) {
        Vec3 feet = caster.getPosition(partial);
        if (!shove) return feet.add(0, 0.12, 0);
        Vec3 look = caster.getViewVector(partial);
        return feet.add(0, caster.getEyeHeight() - 0.45, 0).add(look.scale(0.45));
    }

    /**
     * The caster: the player whose feet the push was sent from. Another player is drawn where the server last put them,
     * so they must stand within a step of it; this client's own player has already moved on its predicted kick by the
     * time the cue arrives, so it may be further off, but only while it is moving fast (a Loom echo's watcher is not).
     */
    private static int nearestPlayer(net.minecraft.client.multiplayer.ClientLevel level, Vec3 at) {
        Player nearest = null;
        double best = Double.MAX_VALUE;
        Player me = Minecraft.getInstance().player;
        for (Player player : level.players()) {
            double distance = player.position().distanceToSqr(at);
            boolean moving = player.getDeltaMovement().lengthSqr() > 0.25 * 0.25;
            double reach = player == me && moving ? 3.5 : 1.2;
            if (distance < reach * reach && distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest == null ? -1 : nearest.getId();
    }

    /** Two unit vectors across the face whose outward normal is {@code normal}. */
    private static Vec3[] plane(Vec3 normal) {
        Vec3 reference = Math.abs(normal.y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        Vec3 first = normal.cross(reference).normalize();
        return new Vec3[] {first, first.cross(normal).normalize()};
    }
}
