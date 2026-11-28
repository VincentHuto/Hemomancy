package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.event.LivingStaffMorphClientEvents;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.mortem.MortemMovesetVisualRules;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Mortem's moveset poses (blood moveset, stage 3), read from the live cues so every viewer poses a caster as the cue is
 * drawn. Third person, a claiming entry of {@code PlayerAnimationRegistry.THIRD_PERSON}:
 * <ul>
 * <li>the Dead Pledge: the off forearm raised and laid across the chest where {@code DeadPledgeGeometry} knots it, the
 * Staff low and a little back; a blow knocks the guarding arm back;</li>
 * <li>the reaping cut: the Staff arm sweeps across the look from the swing's side, the body turning with it, held
 * through the hang and let back through the fray;</li>
 * <li>the Hunger's draw: the Staff arm thrust along the look at the tether, the free hand clawed back and the body
 * leaning away, as if it pulls.</li>
 * </ul>
 * First person, {@link #firstPerson} sweeps the held Staff across the view with the cut. Gravewalk needs no pose: the
 * walker crawls (the forced pose) and is hidden while under.
 */
public final class MortemMovesetPlayerPose {
    /** The cut's sweep either side of the look, in radians, and its first-person sweep in blocks and degrees. */
    private static final float CUT_SWEEP = 0.85F, FIRST_SWEEP = 0.42F, FIRST_ROLL = 38.0F;

    private MortemMovesetPlayerPose() {
    }

    /** Third person; true when one of Mortem's moves claims the frame. */
    static boolean apply(Player player, HumanoidModel<?> model, float partial) {
        double now = AnimationTime.gameTime(player.level(), (double) partial);
        boolean claimed = pledge(player, model, now, partial) || cut(player, model, now) || draw(player, model, now);
        if (claimed && model instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(model.rightArm);
            playerModel.leftSleeve.copyFrom(model.leftArm);
            playerModel.jacket.copyFrom(model.body);
        }
        return claimed;
    }

    private static boolean pledge(Player player, HumanoidModel<?> model, double now, float partial) {
        float age = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.PLEDGE, now);
        if (age < 0) return false;
        float raise = (float) MortemMovesetVisualRules.raised(age);
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart guard = right ? model.leftArm : model.rightArm;
        ModelPart staff = right ? model.rightArm : model.leftArm;
        // A forward-pointing arm turns to the body's right with a positive yaw: the off arm crosses the chest that way.
        float across = right ? 1.0F : -1.0F;
        float struck = player.hurtTime > 0 ? Mth.sin((player.hurtDuration - player.hurtTime + partial) / Math.max(1, player.hurtDuration)
                * Mth.PI) * 0.3F : 0.0F;
        blend(guard, MortemMovesetVisualRules.GUARD_ARM_PITCH + struck, across * MortemMovesetVisualRules.GUARD_ARM_IN, 0.0F, raise);
        blend(staff, MortemMovesetVisualRules.STAFF_ARM_PITCH, -across * 0.1F, -across * MortemMovesetVisualRules.STAFF_ARM_OUT, raise);
        model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.08F, raise);
        return true;
    }

    private static boolean cut(Player player, HumanoidModel<?> model, double now) {
        float age = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.REAPING_CUT, now);
        if (age < 0 || age >= ReapingCutRules.FRAY_END) return false;
        ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(player.getId(), ManipulationVisuals.Form.REAPING_CUT);
        float side = cue != null && cue.radius() >= 1.5F ? -1.0F : 1.0F;
        ModelPart staff = player.getMainArm() == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float sweep = (float) ReapingCutRules.cut(age);
        float weight = 1.0F - HemoEasing.smoothstep((float) ReapingCutRules.fray(age));
        // Wound up on the swing's side through the draw, across the look through the cut, held, then let back.
        float yaw = side * CUT_SWEEP * (1.0F - 2.0F * sweep);
        blend(staff, -1.5F + model.head.xRot * 0.6F, model.head.yRot + yaw, side * 0.2F * (1.0F - sweep), weight);
        model.body.yRot = HemoEasing.lerp(model.body.yRot, yaw * 0.4F, weight);
        return true;
    }

    private static boolean draw(Player player, HumanoidModel<?> model, double now) {
        float age = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.HUNGER_DRAW, now);
        if (age < 0) return false;
        float weight = HemoEasing.smoothstep(Math.min(1.0F, age / 4.0F));
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart staff = right ? model.rightArm : model.leftArm;
        ModelPart free = right ? model.leftArm : model.rightArm;
        float out = right ? -1.0F : 1.0F;
        blend(staff, -Mth.HALF_PI + model.head.xRot, model.head.yRot, 0.0F, weight);
        blend(free, -0.55F, out * 0.25F, out * 0.55F, weight);
        model.body.xRot = HemoEasing.lerp(model.body.xRot, -0.1F, weight);
        return true;
    }

    /**
     * First person: while the reaping cut swings, the held Staff sweeps across the view from the swing's side and rolls
     * into it, then settles back. Returns false (the hold as it was) when no cut is live.
     */
    public static boolean firstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
            float equipProgress, float swingProgress) {
        if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
        double now = AnimationTime.gameTime(player.level(), (double) partial);
        float age = ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.REAPING_CUT, now);
        if (age < 0 || age >= ReapingCutRules.FRAY_END) return false;
        ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(player.getId(), ManipulationVisuals.Form.REAPING_CUT);
        float side = cue != null && cue.radius() >= 1.5F ? -1.0F : 1.0F;
        float sweep = (float) ReapingCutRules.cut(age);
        float weight = 1.0F - HemoEasing.smoothstep((float) ReapingCutRules.fray(age));
        float across = side * (1.0F - 2.0F * sweep) * weight;
        // The cut is the swing's whole motion: vanilla's chop would carry the Staff's head off the crescent.
        LivingStaffMorphClientEvents.applyHeldItemTransform(poses, arm, equipProgress, 0.0F);
        poses.translate(FIRST_SWEEP * across, 0.06F * weight, -0.08F * weight);
        poses.mulPose(Axis.ZP.rotationDegrees(-FIRST_ROLL * across));
        poses.mulPose(Axis.XP.rotationDegrees(-12.0F * weight));
        return true;
    }

    private static void blend(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = HemoEasing.lerp(part.xRot, x, weight);
        part.yRot = HemoEasing.lerp(part.yRot, y, weight);
        part.zRot = HemoEasing.lerp(part.zRot, z, weight);
    }
}
