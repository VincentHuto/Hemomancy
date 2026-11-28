package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuardRules;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleFlickRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ferric's moveset poses (blood moveset, stage 3), read from what its cues showed ({@link FerricMovesetPoseState}), so
 * every client poses the same caster alike. Third person, a claiming entry of {@code PlayerAnimationRegistry.THIRD_PERSON}:
 * <ul>
 * <li>the Retort guard: braced, chest forward and squared so the collar reads, the Staff held low across the body and
 * the free arm drawn back and out; the forearm stays bare;</li>
 * <li>the needle flick: the Staff arm cocks up, snaps forward with the head (forge, snap) and recovers as it frays;</li>
 * <li>Ferric Recoil: a kick off a wall or a ceiling is the near leg driven out and the arms flung wide; the air brake
 * drops both legs bent under the body; a shove thrusts both arms forward and the body back.</li>
 * </ul>
 * First person, {@link #firstPerson} snaps the held Staff forward with the flick.
 */
public final class FerricMovesetPlayerPose {
    /** How long the Recoil's pose lasts, and the share of it spent blending in. */
    private static final float RECOIL_TICKS = 10.0F, RECOIL_IN = 0.2F;
    /** The flick's first-person snap: how far the Staff pushes forward and tips, in blocks and degrees. */
    private static final float FIRST_SNAP_REACH = 0.16F, FIRST_SNAP_TIP = 16.0F;

    private FerricMovesetPlayerPose() {
    }

    /** Third person; true when one of Ferric's moves claims the frame. */
    static boolean apply(Player player, HumanoidModel<?> model, float partial) {
        double now = AnimationTime.gameTime(player.level(), (double) partial);
        boolean claimed = retort(player, model, now) || flick(player, model, now) || recoil(player, model, now);
        if (claimed && model instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(model.rightArm);
            playerModel.leftSleeve.copyFrom(model.leftArm);
            playerModel.rightPants.copyFrom(model.rightLeg);
            playerModel.leftPants.copyFrom(model.leftLeg);
            playerModel.jacket.copyFrom(model.body);
        }
        return claimed;
    }

    private static boolean retort(Player player, HumanoidModel<?> model, double now) {
        double raised = FerricMovesetPoseState.sinceRetortRaised(player.getId(), now);
        if (raised < 0) return false;
        double lowered = FerricMovesetPoseState.sinceRetortLowered(player.getId(), now);
        float weight = (float) (HemoEasing.smoothstep(raised / IronRetortGuardRules.RAISE_TICKS)
                * (lowered < 0 ? 1 : 1 - HemoEasing.smoothstep(lowered / IronRetortGuardRules.LOWER_TICKS)));
        if (weight <= 0.001F) return false;
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart staff = right ? model.rightArm : model.leftArm;
        ModelPart free = right ? model.leftArm : model.rightArm;
        float in = right ? 1.0F : -1.0F;
        // Chest forward and squared: the collar faces the striker.
        model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.16F, weight);
        model.head.xRot = HemoEasing.lerp(model.head.xRot, model.head.xRot - 0.08F, weight);
        // The Staff held low across the body, the free arm drawn back and out from the chest.
        blend(staff, -0.55F, in * 0.5F, in * 0.12F, weight);
        blend(free, 0.3F, -in * 0.2F, -in * 0.42F, weight);
        // A wide, low stance.
        blend(model.rightLeg, model.rightLeg.xRot - 0.12F, 0.0F, 0.1F, weight);
        blend(model.leftLeg, model.leftLeg.xRot + 0.12F, 0.0F, -0.1F, weight);
        return true;
    }

    private static boolean flick(Player player, HumanoidModel<?> model, double now) {
        double age = FerricMovesetPoseState.sinceFlick(player.getId(), now);
        if (age < 0 || age >= NeedleFlickRules.FRAY_END) return false;
        ModelPart staff = player.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float in = player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        float x;
        if (age < NeedleFlickRules.FORGE_END) {
            // Cocked up and back while the bead climbs the shaft.
            x = -0.9F - 0.9F * HemoEasing.smoothstep((float) (age / NeedleFlickRules.FORGE_END));
        } else if (age < NeedleFlickRules.SNAP_END) {
            // The snap: down and forward along the look.
            float t = (float) ((age - NeedleFlickRules.FORGE_END) / (NeedleFlickRules.SNAP_END - NeedleFlickRules.FORGE_END));
            x = -1.8F + 0.55F * (float) HemoEasing.easeInOutCubic(t);
        } else {
            float t = HemoEasing.smoothstep((float) ((age - NeedleFlickRules.SNAP_END) / (NeedleFlickRules.FRAY_END - NeedleFlickRules.SNAP_END)));
            x = HemoEasing.lerp(-1.25F, staff.xRot, t);
        }
        staff.xRot = x + model.head.xRot * 0.5F;
        staff.yRot = model.head.yRot - in * 0.15F;
        model.body.yRot = HemoEasing.lerp(model.body.yRot, -in * 0.18F, (float) Math.max(0, 1 - age / NeedleFlickRules.FRAY_END));
        return true;
    }

    private static boolean recoil(Player player, HumanoidModel<?> model, double now) {
        double age = FerricMovesetPoseState.sinceRecoil(player.getId(), now);
        if (age < 0 || age >= RECOIL_TICKS) return false;
        float t = (float) (age / RECOIL_TICKS);
        float weight = HemoEasing.smoothstep(t / RECOIL_IN) * (1 - HemoEasing.smoothstep((t - 0.55F) / 0.45F));
        if (weight <= 0.001F) return false;
        int kind = FerricMovesetPoseState.recoilKind(player.getId());
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        if (kind == FerricRecoilRules.Kind.SHOVE.ordinal()) {
            // Both arms thrust out along the look, the body thrown back.
            blend(model.rightArm, -1.55F + model.head.xRot, 0.12F, 0.0F, weight);
            blend(model.leftArm, -1.55F + model.head.xRot, -0.12F, 0.0F, weight);
            model.body.xRot = HemoEasing.lerp(model.body.xRot, -0.22F, weight);
        } else if (kind == FerricRecoilRules.Kind.FLOOR.ordinal()) {
            // The air brake: both legs bent under, the arms out for the catch.
            blend(model.rightLeg, -0.75F, 0.0F, 0.12F, weight);
            blend(model.leftLeg, -0.55F, 0.0F, -0.12F, weight);
            blend(model.rightArm, -0.35F, 0.0F, 0.85F, weight);
            blend(model.leftArm, -0.35F, 0.0F, -0.85F, weight);
            model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.25F, weight);
        } else {
            // A kick off a wall or a ceiling: the near leg driven out, the other tucked, the arms flung wide.
            ModelPart kick = right ? model.rightLeg : model.leftLeg;
            ModelPart tuck = right ? model.leftLeg : model.rightLeg;
            float out = right ? 1.0F : -1.0F;
            boolean ceiling = kind == FerricRecoilRules.Kind.CEILING.ordinal();
            blend(kick, ceiling ? -2.6F : -1.35F, 0.0F, out * 0.3F, weight);
            blend(tuck, 0.55F, 0.0F, -out * 0.1F, weight);
            blend(model.rightArm, -0.6F, 0.0F, 1.1F, weight);
            blend(model.leftArm, -0.6F, 0.0F, -1.1F, weight);
            model.body.xRot = HemoEasing.lerp(model.body.xRot, ceiling ? 0.35F : -0.15F, weight);
        }
        return true;
    }

    /**
     * First person: while a flick snaps, the held Staff is drawn pushed forward and tipped along the look, then settles
     * back. Returns false (vanilla's transform) when no flick is live; the weapon grip's transform otherwise.
     */
    public static boolean firstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
            float equipProgress, float swingProgress) {
        if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
        double age = FerricMovesetPoseState.sinceFlick(player.getId(), AnimationTime.gameTime(player.level(), (double) partial));
        if (age < 0 || age >= NeedleFlickRules.FRAY_END) return false;
        float snap;
        if (age < NeedleFlickRules.FORGE_END) snap = -0.35F * HemoEasing.smoothstep((float) (age / NeedleFlickRules.FORGE_END));
        else if (age < NeedleFlickRules.SNAP_END)
            snap = -0.35F + 1.35F * (float) HemoEasing.easeInOutCubic((age - NeedleFlickRules.FORGE_END)
                    / (NeedleFlickRules.SNAP_END - NeedleFlickRules.FORGE_END));
        else snap = 1.0F - HemoEasing.smoothstep((float) ((age - NeedleFlickRules.SNAP_END) / (NeedleFlickRules.FRAY_END - NeedleFlickRules.SNAP_END)));
        // The snap is the flick's whole motion: vanilla's chop would carry the Staff's head off the forged needle.
        LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, 0.0F);
        poses.translate(0.0F, 0.0F, -FIRST_SNAP_REACH * snap);
        poses.mulPose(Axis.XP.rotationDegrees(-FIRST_SNAP_TIP * snap));
        return true;
    }

    private static void blend(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = HemoEasing.lerp(part.xRot, x, weight);
        part.yRot = HemoEasing.lerp(part.yRot, y, weight);
        part.zRot = HemoEasing.lerp(part.zRot, z, weight);
    }
}
