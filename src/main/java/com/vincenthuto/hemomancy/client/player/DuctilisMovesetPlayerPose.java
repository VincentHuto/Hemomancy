package com.vincenthuto.hemomancy.client.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffItem;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.MarionetteTetherRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ductilis's moveset poses (blood moveset, stage 3), read from what its cues showed ({@link DuctilisMovesetPoseState}),
 * so every client poses the same caster alike. Third person, a claiming entry of {@code PlayerAnimationRegistry.THIRD_PERSON}:
 * <ul>
 * <li>the signal run: the body pitched along the run, the head up, the arms swept back from the shoulders and the legs
 * trailing, a body carried rather than running;</li>
 * <li>the Current: the Staff arm thrust at the root and held there, trembling with the pulse, the free arm drawn back;</li>
 * <li>the Command: the hand raised high holding the cross-bar, the free arm out for balance, and a flick of the wrist on
 * each order.</li>
 * </ul>
 * First person, {@link #firstPerson} sweeps the held Staff low and back on the run, thrusts it at the root while the
 * Current is held and lifts it while the Command's bar is held.
 */
public final class DuctilisMovesetPlayerPose {
    /** The run's pose blends in over this share of a tick count and out over the last ticks of the ride. */
    private static final float RUN_IN = 2.0F, RUN_OUT = 4.0F;
    /** The held moves blend in over this many ticks. */
    private static final float HELD_IN = 3.0F;
    /** The Current's tremble, in radians, and how fast it shakes. */
    private static final float TREMBLE = 0.045F, TREMBLE_RATE = 2.3F;
    /** First person: the run's sweep, the Current's thrust and the Command's lift, in blocks and degrees. */
    private static final float FIRST_RUN_DROP = 0.12F, FIRST_RUN_BACK = 0.1F, FIRST_RUN_TIP = 18.0F;
    private static final float FIRST_THRUST = 0.14F, FIRST_LIFT = 0.13F, FIRST_LIFT_TIP = 14.0F;

    private DuctilisMovesetPlayerPose() {
    }

    /** Third person; true when one of Ductilis's moves claims the frame. */
    static boolean apply(Player player, HumanoidModel<?> model, float partial) {
        double now = AnimationTime.gameTime(player.level(), (double) partial);
        boolean claimed = run(player, model, now) || current(player, model, now) || command(player, model, now);
        if (claimed && model instanceof PlayerModel<?> playerModel) {
            playerModel.rightSleeve.copyFrom(model.rightArm);
            playerModel.leftSleeve.copyFrom(model.leftArm);
            playerModel.rightPants.copyFrom(model.rightLeg);
            playerModel.leftPants.copyFrom(model.leftLeg);
            playerModel.jacket.copyFrom(model.body);
        }
        return claimed;
    }

    private static float runWeight(Player player, double now) {
        double age = DuctilisMovesetPoseState.sinceRun(player.getId(), now);
        if (age < 0) return 0.0F;
        double ride = DuctilisMovesetPoseState.runTicks(player.getId());
        float in = HemoEasing.smoothstep((float) (age / RUN_IN));
        float out = 1.0F - HemoEasing.smoothstep((float) ((age - ride) / RUN_OUT));
        return Math.max(0.0F, in * out);
    }

    private static boolean run(Player player, HumanoidModel<?> model, double now) {
        float weight = runWeight(player, now);
        if (weight <= 0.001F) return false;
        // Carried, not running: pitched along the run with the head up, arms swept back, legs trailing.
        model.body.xRot = HemoEasing.lerp(model.body.xRot, 0.55F, weight);
        model.head.xRot = HemoEasing.lerp(model.head.xRot, model.head.xRot - 0.45F, weight);
        blend(model.rightArm, 0.95F, 0.0F, 0.42F, weight);
        blend(model.leftArm, 0.95F, 0.0F, -0.42F, weight);
        blend(model.rightLeg, 0.62F, 0.0F, 0.06F, weight);
        blend(model.leftLeg, 0.28F, 0.0F, -0.06F, weight);
        return true;
    }

    private static boolean current(Player player, HumanoidModel<?> model, double now) {
        double held = DuctilisMovesetPoseState.sinceCurrent(player.getId(), now);
        if (held < 0) return false;
        float weight = HemoEasing.smoothstep((float) (held / HELD_IN));
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart staff = right ? model.rightArm : model.leftArm;
        ModelPart free = right ? model.leftArm : model.rightArm;
        float in = right ? 1.0F : -1.0F;
        float tremble = TREMBLE * (float) Math.sin(now * TREMBLE_RATE);
        // The Staff arm thrust along the look at the root, held there and trembling with the current.
        blend(staff, -1.5F + model.head.xRot + tremble, model.head.yRot, in * tremble, weight);
        blend(free, 0.35F, 0.0F, -in * 0.3F, weight);
        model.body.yRot = HemoEasing.lerp(model.body.yRot, -in * 0.2F, weight);
        return true;
    }

    private static boolean command(Player player, HumanoidModel<?> model, double now) {
        double held = DuctilisMovesetPoseState.sinceCommand(player.getId(), now);
        if (held < 0) return false;
        float weight = HemoEasing.smoothstep((float) (held / HELD_IN));
        boolean right = player.getMainArm() == HumanoidArm.RIGHT;
        ModelPart hand = right ? model.rightArm : model.leftArm;
        ModelPart free = right ? model.leftArm : model.rightArm;
        float in = right ? 1.0F : -1.0F;
        // An order flicks the wrist down and back up as the strings snap.
        double order = DuctilisMovesetPoseState.sinceOrder(player.getId(), now);
        float flick = order < 0 ? 0.0F : (float) MarionetteTetherRules.snap(order) * 0.35F;
        blend(hand, -2.35F + flick + model.head.xRot * 0.3F, model.head.yRot * 0.5F, in * 0.08F, weight);
        blend(free, -0.2F, 0.0F, -in * 0.55F, weight);
        model.body.xRot = HemoEasing.lerp(model.body.xRot, -0.06F, weight);
        return true;
    }

    /**
     * First person: the held Staff swept low and back while the run carries the caster, thrust at the root while the
     * Current is held, lifted while the Command's bar is held. False (vanilla's transform) when none of them is live.
     */
    public static boolean firstPerson(PoseStack poses, Player player, HumanoidArm arm, ItemStack stack, float partial,
            float equipProgress, float swingProgress) {
        if (!(stack.getItem() instanceof LivingStaffItem) || arm != player.getMainArm()) return false;
        double now = AnimationTime.gameTime(player.level(), (double) partial);
        float run = runWeight(player, now);
        double current = DuctilisMovesetPoseState.sinceCurrent(player.getId(), now);
        double command = DuctilisMovesetPoseState.sinceCommand(player.getId(), now);
        if (run <= 0.001F && current < 0 && command < 0) return false;
        float held = run > 0.001F ? run : HemoEasing.smoothstep((float) ((current >= 0 ? current : command) / HELD_IN));
        StaffHoldPose.base(poses, player, arm, stack, partial, equipProgress, 0.0F, held);
        if (run > 0.001F) {
            poses.translate(0.0F, -FIRST_RUN_DROP * run, FIRST_RUN_BACK * run);
            poses.mulPose(Axis.XP.rotationDegrees(-FIRST_RUN_TIP * run));
        } else if (current >= 0) {
            float weight = HemoEasing.smoothstep((float) (current / HELD_IN));
            float tremble = 0.006F * (float) Math.sin(now * TREMBLE_RATE * 1.7);
            poses.translate(tremble, tremble * 0.6F, -FIRST_THRUST * weight);
        } else {
            float weight = HemoEasing.smoothstep((float) (command / HELD_IN));
            double order = DuctilisMovesetPoseState.sinceOrder(player.getId(), now);
            float flick = order < 0 ? 0.0F : (float) MarionetteTetherRules.snap(order);
            poses.translate(0.0F, FIRST_LIFT * weight - 0.03F * flick, 0.0F);
            poses.mulPose(Axis.XP.rotationDegrees(FIRST_LIFT_TIP * weight - 8.0F * flick));
        }
        return true;
    }

    private static void blend(ModelPart part, float x, float y, float z, float weight) {
        part.xRot = HemoEasing.lerp(part.xRot, x, weight);
        part.yRot = HemoEasing.lerp(part.yRot, y, weight);
        part.zRot = HemoEasing.lerp(part.zRot, z, weight);
    }
}
