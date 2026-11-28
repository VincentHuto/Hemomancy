package com.vincenthuto.hemomancy.client.render.world;

import static com.vincenthuto.hemomancy.client.render.world.LuxUmbraGeometry.ribbonPath;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricConstructShapes;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricPlacement;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The magnetic pillar's placement ghost (blood moveset, stage 3), shown to the caster alone while the Magnetism family's
 * heavy is only the pillar (Ferric Spikes not yet known), so the release lands where they meant: the pillar's four
 * courses of plates standing half-formed at the aimed floor, iron flickering in and out of being over a breath of
 * blood, and pale edge lines up its corners. Where the pillar would be refused (no clear, supported floor) the iron is
 * clot-dark and the lines fall away. Read on the client from {@link FerricPlacement#aimed} exactly as the server
 * places it; it decides nothing.
 */
final class MagnetismPillarGhost {
    private static final int TINT = 0xFFFFFF, CORE = 0xFFD2C4, CLOT = 0x7A1020, BLOOD = FerricDuctilisGeometry.BLOOD;
    private static final int LINE = 0, CLOUD = 1;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private MagnetismPillarGhost() {}

    /** Draws the local player's ghost into this pass's buffer: iron in the solid pass, blood and light in the flow pass. */
    static void collect(PoseStack p, VertexConsumer iron, VertexConsumer flow, Vec3 camera, double time, boolean solids) {
        var mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null || !FerricRunSculpting.pillarOnly(player)) return;
        double range = FerricRunRules.PILLAR_RANGE * SkillPointHelper.getSanguineReachMultiplier(player);
        FerricPlacement.Placement placement = FerricPlacement.aimed(player, FerricConstructShapes.Kind.PILLAR, range);
        boolean refused = placement == null || placement.origins().isEmpty();
        Vec3 at = refused ? desired(player, range) : placement.origins().getFirst();
        if (at == null) return;
        int seed = Math.floorMod(BlockPos.containing(at).hashCode(), 113);
        double breath = 0.5 + 0.5 * Math.sin(time * 0.35);
        float pulse = (float) Math.pow(Math.max(0, Math.sin(time * 0.6)), 4);
        p.pushPose();
        Vec3 offset = at.subtract(camera);
        p.translate(offset.x, offset.y, offset.z);
        Vec3 eye = camera.subtract(at);
        if (solids) {
            // Four courses of plates and the crown's three points, half there: the shader eats the iron as its formation drops.
            int tint = refused ? CLOT : TINT;
            for (int row = 0; row < 4; row++) {
                float formation = (float) (0.42 + 0.22 * breath - 0.05 * row);
                FerricDuctilisGeometry.quad(p, iron, new Vec3(-0.375, row * 0.7, 0.36), new Vec3(0.375, row * 0.7, 0.36),
                        new Vec3(0.375, row * 0.7 + 0.7, 0.36), new Vec3(-0.375, row * 0.7 + 0.7, 0.36), 0, seed + row, tint, formation);
                FerricDuctilisGeometry.quad(p, iron, new Vec3(0.375, row * 0.7, -0.36), new Vec3(-0.375, row * 0.7, -0.36),
                        new Vec3(-0.375, row * 0.7 + 0.7, -0.36), new Vec3(0.375, row * 0.7 + 0.7, -0.36), 0, seed + 4 + row, tint, formation);
                FerricDuctilisGeometry.quad(p, iron, new Vec3(0.36, row * 0.7, 0.375), new Vec3(0.36, row * 0.7, -0.375),
                        new Vec3(0.36, row * 0.7 + 0.7, -0.375), new Vec3(0.36, row * 0.7 + 0.7, 0.375), 0, seed + 8 + row, tint, formation);
                FerricDuctilisGeometry.quad(p, iron, new Vec3(-0.36, row * 0.7, -0.375), new Vec3(-0.36, row * 0.7, 0.375),
                        new Vec3(-0.36, row * 0.7 + 0.7, 0.375), new Vec3(-0.36, row * 0.7 + 0.7, -0.375), 0, seed + 12 + row, tint, formation);
            }
        } else {
            float alpha = refused ? 0.35f : 0.55f + 0.2f * pulse;
            // A breath of blood on the floor where the pillar would draw from, and pale lines up its four corners.
            LuxUmbraGeometry.ground(p, flow, new Vec3(0, 0.04, 0), 0.7 + 0.1 * breath, CLOUD, seed, refused ? CLOT : BLOOD, alpha * 0.7f);
            if (!refused) for (int i = 0; i < 4; i++) {
                double x = (i % 2 == 0 ? 1 : -1) * 0.37, z = (i < 2 ? 1 : -1) * 0.37;
                double top = 2.8 * (0.85 + 0.15 * breath);
                ribbonPath(p, flow, List.of(new Vec3(x, 0.02, z), new Vec3(x, top * 0.5, z), new Vec3(x, top, z)), eye, 0.018, 0.008,
                        LINE, seed + 20 + i, CORE, alpha);
            }
            // The crown: three short pale points over the top course.
            if (!refused) for (int i = 0; i < 3; i++) {
                Vec3 base = new Vec3((i - 1) * 0.24, 2.8, 0);
                ribbonPath(p, flow, List.of(base, base.add(UP.scale(0.45))), eye, 0.03, 0.002, LINE, seed + 30 + i, CORE, alpha * 0.8f);
            }
        }
        p.popPose();
    }

    /** Where the pillar was aimed when the server would refuse it: the floor under the aim, as the placement reads it. */
    private static Vec3 desired(Player player, double range) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(range));
        var hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 point = hit.getType() == HitResult.Type.MISS ? player.position().add(player.getLookAngle().scale(Math.min(8, range)))
                : hit.getLocation();
        return Vec3.atBottomCenterOf(BlockPos.containing(point));
    }
}
