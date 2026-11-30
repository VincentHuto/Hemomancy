package com.vincenthuto.hemomancy.client.model.item.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.RenderType;

/** Shared renderer for the authored book rigs. */
public final class HemoBookModel extends Model {
    private final AuthoredBookRig rig;

    HemoBookModel(AuthoredBookRig rig) {
        super(RenderType::entityCutout);
        this.rig = rig;
    }

    public void setupAnim(float open) {
        rig.pose(open, true, 0);
    }

    public void setupHeld(float open, boolean opening, float pagePhase) {
        rig.poseHeld(open, opening, pagePhase);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
            int packedColor) {
        rig.root.render(poseStack, buffer, packedLight, packedOverlay, packedColor);
    }
}
