package com.vincenthuto.hemomancy.mixin.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.model.morphling.MorphlingPlayerPartVisibility;
import com.vincenthuto.hemomancy.client.player.LivingStaffMorphClientState;
import com.vincenthuto.hemomancy.client.player.PlayerAnimationClientState;
import com.vincenthuto.hemomancy.client.player.BloodVialInjectionClientState;
import com.vincenthuto.hemomancy.client.data.CardinalRiteStaffPlantingClientState;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.SporiticThuribleItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingFlailItem;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PlayerAnimationKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerItemInHandLayer.class)
public abstract class MixinPlayerItemInHandLayer {
    /** Set while the off arm is drawn again with the main-hand stack of a pair worn on both hands. */
    @Unique
    private boolean hemomancy$mirroring;

    @Shadow(remap = false)
    protected abstract void renderArmWithItem(LivingEntity livingEntity, ItemStack itemStack,
            ItemDisplayContext displayContext, HumanoidArm arm, PoseStack poseStack, MultiBufferSource buffer,
            int packedLight);

    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void hemomancy$hideHeldItemsForMorphlingReplacementParts(LivingEntity livingEntity,
            ItemStack itemStack, ItemDisplayContext displayContext, HumanoidArm arm,
            PoseStack poseStack, MultiBufferSource buffer, int packedLight, CallbackInfo ci) {
        // A pair worn on both hands (the Living Claws): the busy off arm draws the main-hand stack in its own off-hand
        // context, like any held item, through every check below; its own item stays hidden in its slot.
        if (!this.hemomancy$mirroring && arm != livingEntity.getMainArm()
                && com.vincenthuto.hemomancy.common.item.TwoHandLock.mirrored(livingEntity)) {
            ci.cancel();
            this.hemomancy$mirroring = true;
            try {
                this.renderArmWithItem(livingEntity, livingEntity.getMainHandItem(), displayContext, arm, poseStack,
                        buffer, packedLight);
            } finally {
                this.hemomancy$mirroring = false;
            }
            return;
        }
        boolean clearBreathOffhand = PlayerAnimationClientState.isBreathing(livingEntity)
                && ((PlayerAnimationClientState.hand(livingEntity, PlayerAnimationKind.LIVING_TORCH_BREATH)
                        == net.minecraft.world.InteractionHand.MAIN_HAND)
                        == (arm != livingEntity.getMainArm()));
        var injection = BloodVialInjectionClientState.animation(livingEntity);
        boolean injectingArm = injection != null && (arm == HumanoidArm.RIGHT) == injection.packet.right();
        if (com.vincenthuto.hemomancy.client.player.HematicMicroscopeClientState.animation(livingEntity) != null
                || injectingArm || CardinalRiteStaffPlantingClientState.isAnimating(livingEntity)
				|| LivingStaffMorphClientState.affectsArm(livingEntity, arm)
                || clearBreathOffhand
                || MorphlingPlayerPartVisibility.shouldHideHeldItem(arm)
                || itemStack.is(Items.SPYGLASS) && MorphlingPlayerPartVisibility.isHeadHidden()
                || itemStack.getItem() instanceof SporiticThuribleItem
                || itemStack.getItem() instanceof LivingFlailItem
                || arm != livingEntity.getMainArm() && !this.hemomancy$mirroring
                        && com.vincenthuto.hemomancy.common.item.TwoHandLock.locked(livingEntity)
                // The Crasis Gauge's glance: the off arm is up at the face, empty.
                || arm != livingEntity.getMainArm() && livingEntity instanceof net.minecraft.world.entity.player.Player glancer
                        && com.vincenthuto.hemomancy.client.player.CrasisGlance.progress(glancer, 1.0F) > 0.001F) {
            ci.cancel();
        }
    }
}
