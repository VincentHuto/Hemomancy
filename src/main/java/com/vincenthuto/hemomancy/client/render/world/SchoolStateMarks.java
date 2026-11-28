package com.vincenthuto.hemomancy.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.client.render.world.SchoolStateVisuals.Mark;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.*;
import static com.vincenthuto.hemomancy.client.render.world.SchoolStateVisualRules.*;

final class SchoolStateMarks {
    private static final int BASE = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020;
    private static final int ROT_PATCH = 8, MOLTEN_FISSURE = 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final double TURN = Math.PI * 2;

    private SchoolStateMarks() {}

    static void pressure(PoseStack p, VertexConsumer v, Mark m) {
        var b = m.body();
        double spacing = m.count() >= 4 ? .25 : .33;
        for (int side = -1; side <= 1; side += 2) {
            Vec3 normal = new Vec3(side, 0, 0);
            Vec3 previous = null;
            for (int i = 0; i < m.count(); i++) {
                double growth = m.growth(i);
                if (growth <= .01) break;
                int seed = m.seed(i + side * 7);
                Vec3 base = new Vec3(side * b.flank() * b.width(), b.height() * (PRESSURE_HEIGHT + (b.chicken() ? -.05 : 0) + .025 * (i % 2)),
                        (i - (m.count() - 1) / 2.0) * spacing * b.length() * 1.5 * b.width());
                Vec3 at = m.drift(base, normal, i).add(normal.scale(b.width() * .024));
                Vec3 right = UP.cross(normal);
                Vec3 front = normal.scale(b.width() * .009);
                double beat = Math.pow(Math.max(0, Math.sin(m.time() * .6 + seed * .19)), 4);
                double size = b.width() * PRESSURE_SIZE * growth * (1 + .17 * beat);
                float alpha = m.alpha() * (float) m.flicker(i);
                if (previous != null) {
                    Vec3 end = previous.lerp(at, growth);
                    Vec3 mid = previous.lerp(end, .5).add(0, -b.height() * (m.count() >= 4 ? .006 : .023), 0);
                    ribbonPath(p, v, List.of(previous, mid, end), b.camera(), b.width() * .046 * m.frayedWidth(),
                            RIBBON, seed, BASE, alpha * .87f);
                }
                card(p, v, at, right, UP, size * 1.31 * m.frayedWidth(), size * 1.43, FOCUS, seed, BASE, alpha * .47f);
                card(p, v, at.add(front), right, UP, size * .98, size * 1.29, FOCUS, seed, BASE, alpha);
                card(p, v, at.add(front.scale(2)).add(right.scale(size * .34)).add(0, -size * .27, 0),
                        right, UP, size * .59, size * .57, FOCUS, seed, CLOT, alpha * .73f);
                card(p, v, at.add(front.scale(3)).add(right.scale(-size * .29)).add(0, size * .24, 0),
                        right, UP, size * .53, size * .42, ANIMUS_FOCUS, seed, CORE, alpha);
                previous = at;
            }
        }
    }

    static void necrosis(PoseStack p, VertexConsumer v, Mark m, float debt) {
        var b = m.body();
        for (int i = 0; i < m.count(); i++) {
            double growth = m.growth(i);
            if (growth <= .01) continue;
            int seed = m.seed(i);
            // Front and flanks get the same debt pattern, on separate planes of the torso.
            for (int face = 0; face < 4; face++) {
                double angle = face * TURN / 4;
                Vec3 normal = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 across = UP.cross(normal);
                double span = (face % 2 == 0 ? b.length() : b.flank()) * b.width();
                double lane = (i + 1) / 2 * (i % 2 == 0 ? -1 : 1) * .33;
                Vec3 root = b.skin(angle, (b.fourLegged() ? .61 : ROT_HEIGHT) + (i % 2 == 0 ? -.015 : .07))
                        .add(across.scale(lane * span)).add(normal.scale(b.width() * .018));
                Vec3 at = m.drift(root, normal, i);
                double size = b.width() * ROT_SIZE * (.86 + debt / 30) * growth;
                float alpha = m.alpha() * (float) m.flicker(seed + face);
                card(p, v, at, across, UP, size * 1.36 * m.frayedWidth(), size * .94, WISP, seed, CLOT, alpha);
                card(p, v, at.add(normal.scale(size * .04)), across, UP, size, size * .71, ROT_PATCH, seed, BASE, alpha * .94f);
                Vec3 start = at.add(normal.scale(size * .06));
                for (int branch = -1; branch <= 1; branch += 2) {
                    Vec3 elbow = start.add(across.scale(size * branch * .67)).add(0, size * .31, 0);
                    Vec3 tip = elbow.add(across.scale(size * branch * .5)).add(0, size * (branch > 0 ? .56 : -.47), 0);
                    ribbonPath(p, v, List.of(start, elbow, tip), b.camera(), size * .11 * m.frayedWidth(),
                            size * .025, RIBBON, seed + branch, CORE, alpha * .69f);
                }
            }
        }
    }

    static void lodestone(PoseStack p, VertexConsumer v, Mark m, Vec3 field) {
        var b = m.body();
        double growth = m.growth(0);
        if (growth <= .01) return;
        for (int group = -1; group <= 1; group++) {
            Vec3 outside = group == 0 ? new Vec3(0, .52, -1).normalize() : new Vec3(group, .19, 0).normalize();
            for (int i = 0; i < 5; i++) {
                int slot = (group + 1) * 5 + i;
                double offset = (i - 2) * .092 * b.width();
                double height = b.fourLegged() ? .91 : SHOULDER_HEIGHT;
                Vec3 root = group == 0
                        ? new Vec3(0, b.height() * (height + .07 + .015 * (i % 2)), offset - b.length() * b.width() * .43)
                        : new Vec3(group * b.flank() * b.width(), b.height() * (height - .047 * (i % 2)), offset + b.width() * .16);
                if (b.fourLegged()) root = root.add(outside.scale(b.width() * .022));
                Vec3 axis = outside.scale(.65).add(field.scale(.95))
                        .add(0, 0, (m.flicker(slot) - .9) * 1.8).normalize();
                double length = b.width() * FILING_LENGTH * growth * (.64 + .66 * ThermalMotion.random(b.seed(), slot));
                float alpha = m.alpha();
                if (ThermalMotion.random(b.seed(), slot + 30) * .7 > alpha) continue;
                Vec3 center = m.drift(root, outside, slot).add(axis.scale(length * .38));
                p.pushPose();
                p.translate(center.x, center.y, center.z);
                p.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) axis.x, (float) axis.y, (float) axis.z));
                FerricDuctilisGeometry.plate(p, v, Vec3.ZERO, length * .26 * m.frayedWidth(), length,
                        length * .19, m.seed(slot), alpha);
                p.popPose();
            }
        }
    }

    static void searing(PoseStack p, VertexConsumer molten, VertexConsumer flame, Mark m) {
        var b = m.body();
        double growth = m.growth(0);
        if (growth <= .01) return;
        int cracks = b.fourLegged() ? 4 : 2;
        double heat = burnMass(m.left());
        for (int i = 0; i < cracks; i++) {
            double angle = (i + .5) * TURN / cracks;
            Vec3 near = leg(b, angle, CRACK_HEIGHT);
            Vec3 normal = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 across = UP.cross(normal);
            Vec3 center = m.drift(near, normal, i);
            double reach = b.width() * (.08 + .035 * heat) * growth;
            List<Vec3> fracture = List.of(
                    center.add(across.scale(-reach)).add(0, -reach * .35, 0),
                    center.add(across.scale(-reach * .35)).add(0, reach * .15, 0),
                    center.add(across.scale(reach * .31)).add(0, -reach * .12, 0),
                    center.add(across.scale(reach)).add(0, reach * .47, 0));
            ribbonPath(p, molten, fracture, b.camera(), reach * .31 * m.frayedWidth(), reach * .16,
                    MOLTEN_FISSURE, m.seed(i), BASE, m.alpha() * (float) ((.53 + .117 * heat) * m.flicker(i)));
            ribbonPath(p, molten, fracture.subList(1, 3), b.camera(), reach * .12,
                    MOLTEN_FISSURE, m.seed(i), CORE, m.alpha() * .88f);
        }
        for (int i = 0; i < m.count(); i++) {
            double unit = m.growth(i) * burnUnit(i, m.left());
            if (unit <= .01) continue;
            double angle = TURN * (.125 + i * .25);
            Vec3 normal = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 root = m.drift(leg(b, angle, CRACK_HEIGHT - .04), normal, i).add(normal.scale(b.width() * .065));
            var tongue = ThermalGeometry.tongue(root, normal.scale(.22),
                    b.height() * .32 * unit * m.flicker(i), m.time(), m.seed(i));
            ThermalGeometry.flameRibbon(p, flame, tongue, b.camera(), b.width() * .19 * unit * m.frayedWidth(), m.seed(i), m.alpha());
        }
    }

    static void rime(PoseStack p, VertexConsumer core, VertexConsumer frost, Mark m) {
        var b = m.body();
        int facets = rimeFacets(b.width());
        for (int band = 0; band < m.count(); band++) {
            double growth = m.growth(band);
            if (growth <= .01) continue;
            for (int i = 0; i < facets; i++) {
                int slot = band * facets + i;
                double angle = (i + .34 + band * .13) * TURN / facets;
                Vec3 normal = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                double zone = rimeHeight(band);
                Vec3 skin = band < 2 ? leg(b, angle, zone) : b.skin(angle, zone);
                Vec3 at = m.drift(skin, normal, slot).subtract(normal.scale(b.width() * .032));
                double size = rimeSize(b.width()) * (.95 + .20 * ThermalMotion.random(b.seed(), slot)) * growth * (.95 + .05 * m.flicker(slot));
                ThermalGeometry.crust(p, core, frost, at, size * m.frayedWidth(), m.seed(slot),
                        angle + m.leaving() * .55 * m.flicker(slot), m.alpha());
            }
        }
    }

    private static Vec3 leg(SchoolStateVisuals.Body b, double angle, double zone) {
        double x = Math.cos(angle), z = Math.sin(angle);
        if (b.fourLegged()) {
            return new Vec3((Math.copySign(.27, x) + x * .13) * b.width(), zone * b.height(),
                    (Math.copySign(.42, z) + .13 * z) * b.width());
        }
        return new Vec3((Math.copySign(.18, x) + x * .14) * b.width(), zone * b.height(), z * .27 * b.width());
    }

    static void disrupted(PoseStack p, VertexConsumer v, Mark m) {
        var b = m.body();
        double age = 10 - m.left();
        double snap = HemoEasing.smoothstep((age + .8) / 2);
        float alpha = (float) (1 - HemoEasing.smoothstep((age - 4) / 6));
        double radius = b.headRadius() * (2.04 - .49 * snap + .22 * m.leaving());
        for (int i = 0; i < 4; i++) {
            double angle = (i + .5) * TURN / 4;
            List<Vec3> arc = new ArrayList<>(5);
            for (int j = 0; j < 5; j++) {
                double turn = angle + (j % 2 == 0 ? -.29 : .19) * m.flicker(i + j * 4);
                double spread = radius * (.68 + .35 * Math.sin(j * Math.PI / 4));
                arc.add(b.head(Math.cos(turn) * spread, 1.19 - .096 * j * snap + .05 * m.leaving(),
                        Math.sin(turn) * spread));
            }
            ribbonPath(p, v, arc, b.camera(), b.width() * .155 * m.frayedWidth(), b.width() * .073,
                    RIBBON, m.seed(i), BASE, alpha * (float) m.flicker(i));
            ribbonPath(p, v, arc, b.camera(), b.width() * .058, RIBBON, m.seed(i), CORE, alpha);
        }
    }

    static void illuminated(PoseStack p, VertexConsumer v, Mark m) {
        var b = m.body();
        double growth = m.growth(0);
        if (growth <= .01) return;
        double radius = b.headRadius() * (1.31 + .21 * m.leaving()) * growth;
        double height = CROWN_HEIGHT + .06 * m.leaving();
        double rotation = m.time() * .032 + m.seed(0);
        List<Vec3> circle = new ArrayList<>(CORONA_SEGMENTS + 1);
        for (int i = 0; i <= CORONA_SEGMENTS; i++) {
            double a = i * TURN / CORONA_SEGMENTS + rotation;
            circle.add(b.head(radius * Math.cos(a), height - .045 * Math.sin(a), radius * Math.sin(a)));
        }
        ribbonPath(p, v, circle, b.camera(), b.width() * .112 * growth * m.frayedWidth(),
                RIBBON, m.seed(0), BASE, m.alpha());
        for (int i = 0; i < 8; i++) {
            double a = i * TURN / 8 + rotation;
            Vec3 root = circle.get(i * CORONA_SEGMENTS / 8);
            double length = growth * (.045 + .078 * ThermalMotion.random(b.seed(), i)) * m.flicker(i);
            Vec3 tip = b.head((radius + length * .34) * Math.cos(a), height + length - .045 * Math.sin(a), (radius + length * .34) * Math.sin(a));
            ribbonPath(p, v, List.of(root, tip), b.camera(), b.width() * .066 * growth,
                    b.width() * .013, RIBBON, m.seed(i + 1), CORE, m.alpha() * .9f);
        }

        // Keep a short, translucent rim on one lit shoulder and down its flank.
        Vec3 shoulder = b.skin(.34, b.fourLegged() ? .92 : .83);
        Vec3 flank = b.skin(.33, b.fourLegged() ? .73 : .66);
        Vec3 end = b.skin(.50, b.fourLegged() ? .57 : .43);
        ribbonPath(p, v, List.of(shoulder, shoulder.lerp(flank, growth), shoulder.lerp(end, growth)),
                b.camera(), b.width() * .095 * m.frayedWidth(), b.width() * .035, WISP, m.seed(12), CORE,
                m.alpha() * .53f);
    }

    static void obscured(PoseStack p, VertexConsumer v, Mark m) {
        var b = m.body();
        double growth = m.growth(0);
        if (growth <= .01) return;
        for (int i = 0; i < 7; i++) {
            double angle = i * TURN / 5;
            double radius = b.headRadius() * 1.40;
            Vec3 at = i < 5 ? b.head(radius * Math.cos(angle) * growth, BROW_HEIGHT + (b.fourLegged() ? .035 : 0), radius * Math.sin(angle) * growth)
                    : b.head(radius * (i == 5 ? -.95 : .95), .72, -radius * .59);
            smoke(p, v, m, at, b.width() * (i < 5 ? .32 : .22) * growth, i, i < 5 ? .90f : .39f);
        }
    }

    static void veiled(PoseStack p, VertexConsumer v, Mark m) {
        var b = m.body();
        double growth = m.growth(0);
        if (growth <= .01) return;
        for (int i = 0; i < 6; i++) {
            double angle = i * TURN / 3 + (i < 3 ? 0 : .94);
            Vec3 at = b.skin(angle, i < 3 ? .38 : .72);
            smoke(p, v, m, at, b.width() * .32 * growth, i + 11, .29f);
        }
    }

    private static void smoke(PoseStack p, VertexConsumer v, Mark m, Vec3 anchor, double size, int slot, float alpha) {
        var b = m.body();
        Vec3 toward = b.camera().subtract(anchor).normalize();
        Vec3 right = b.right(anchor);
        double travel = Math.sin(m.time() * .091 + m.seed(slot)) * size * .24;
        Vec3 at = m.drift(anchor, toward, slot).add(right.scale(travel)).add(0, travel * .38, 0);
        card(p, v, at, right, UP, size * m.frayedWidth(), size * .63 * m.frayedWidth(), UMBRA_WISP,
                m.seed(slot), BASE, m.alpha() * alpha * (float) m.flicker(slot));
    }
}
