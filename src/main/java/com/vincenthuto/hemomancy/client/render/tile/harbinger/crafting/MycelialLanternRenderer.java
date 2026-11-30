package com.vincenthuto.hemomancy.client.render.tile.harbinger.crafting;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.MycelialLanternBlock;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.MycelialLanternBlockEntity;
import com.vincenthuto.hutoslib.math.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the Lantern's culture (or finished enzyme) turning inside the cloche, or the crop planted under its bell, and
 * the stored blood standing in the crock's sight glass. Positions come from the painted art
 * (docs/art/stations/mycelial_lantern/mycelial_lantern.bbmodel) through tools/model_export/mycelial_lantern.py, which
 * checks them against it.
 */
public class MycelialLanternRenderer implements BlockEntityRenderer<MycelialLanternBlockEntity> {
    private static final int DISPLAY_ITEM_MAX_LIGHT = 11;
    public static final ModelResourceLocation GAUGE_BLOOD =
            ModelResourceLocation.standalone(Hemomancy.rloc("block/mycelial_lantern_blood"));
    /** The culture turns in the bell above the "Wick cup lip" (top 10.35 px). */
    private static final float ITEM_Y = 13.25F / 16F;
    /**
     * Gauge blood model ("Blood level reference", squeezed to one pixel tall from its floor on the gauge sill),
     * stretched to the stored level: a full gauge reaches the underside of "Gauge lintel 01" (5.15 px).
     */
    private static final float GAUGE_FLOOR = 1.95F / 16F;
    private static final float GAUGE_DEPTH = 3.2F;
    /** The top of the "Planting bed" soil inside the crock (mycelial_lantern.py BED_Y), where a planted crop stands. */
    private static final float PLANT_BED_Y = 6.75F / 16F;
    /** A crop scaled to stand inside the "Cloche and gauge glazing" bell (radius 5 px, up to 20 px). */
    private static final float PLANT_SCALE = 0.62F;

    private final ItemRenderer itemRenderer;

    public MycelialLanternRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public boolean shouldRenderOffScreen(MycelialLanternBlockEntity te) {
        return true;
    }

    @Override
    public void render(MycelialLanternBlockEntity te, float partialTick, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        renderGaugeBlood(te, poseStack, buffers, light, overlay);
        BlockState planted = te.plantedState();
        if (planted != null) {
            // The cloche (core-loop Track 7): the crop grows on the bed under the bell.
            renderPlant(te, planted, poseStack, buffers, displayItemLight(te, light), overlay);
            return;
        }
        ItemStack display = !te.getCultureStack().isEmpty() ? te.getCultureStack() : te.getOutputStack();
        if (!display.isEmpty()) {
            int itemLight = displayItemLight(te, light);
            renderDisplayItem(te, display, partialTick, poseStack, buffers, itemLight, overlay);
        }
    }

    private static void renderGaugeBlood(MycelialLanternBlockEntity te, PoseStack poseStack, MultiBufferSource buffers,
            int light, int overlay) {
        double max = te.getMaxBloodVolume();
        float fill = max <= 0 ? 0 : (float) Math.min(1, te.getBloodVolume() / max);
        if (fill <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        // Matches the blockstate's y rotation of the north-facing model.
        poseStack.mulPose(Axis.YP.rotationDegrees(switch (te.getBlockState().getValue(MycelialLanternBlock.FACING)) {
            case EAST -> -90; case SOUTH -> 180; case WEST -> 90; default -> 0;
        }));
        poseStack.translate(-0.5D, GAUGE_FLOOR, -0.5D);
        poseStack.scale(1, GAUGE_DEPTH * fill, 1);
        poseStack.translate(0, -GAUGE_FLOOR, 0);
        mc.getBlockRenderer().getModelRenderer().renderModel(poseStack.last(),
                buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS)), null,
                mc.getModelManager().getModel(GAUGE_BLOOD), 1, 1, 1, light, overlay);
        poseStack.popPose();
    }

    /** The planted crop standing on the bed inside the bell, at its stage, scaled to the bell's width. */
    private static void renderPlant(MycelialLanternBlockEntity te, BlockState planted, PoseStack poseStack,
            MultiBufferSource buffers, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(0.5D, PLANT_BED_Y, 0.5D);
        poseStack.scale(PLANT_SCALE, PLANT_SCALE, PLANT_SCALE);
        poseStack.translate(-0.5D, 0.0D, -0.5D);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(planted, poseStack, buffers, light, overlay,
                ModelData.EMPTY, null);
        poseStack.popPose();
    }

    private void renderDisplayItem(MycelialLanternBlockEntity te, ItemStack stack, float partialTick,
            PoseStack poseStack, MultiBufferSource buffers, int itemLight, int overlay) {
        float age = te.getLevel() != null ? AnimationTime.gameTime(te.getLevel(), partialTick) : partialTick;
        poseStack.pushPose();
        poseStack.translate(0.5D, ITEM_Y + Math.sin(age * 0.08F) * 0.02D, 0.5D);
        poseStack.mulPose(Vector3.YP.rotationDegrees(age * 2.0F).toMoj());
        poseStack.scale(0.6F, 0.6F, 0.6F);
        itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, itemLight, overlay, poseStack, buffers, te.getLevel(), 0);
        poseStack.popPose();
    }

    private static int displayItemLight(MycelialLanternBlockEntity te, int fallbackLight) {
        if (te.getLevel() == null) {
            return capPackedLight(fallbackLight, DISPLAY_ITEM_MAX_LIGHT);
        }
        int chamberLight = LevelRenderer.getLightColor(te.getLevel(), te.getBlockPos().above());
        return capPackedLight(chamberLight, DISPLAY_ITEM_MAX_LIGHT);
    }

    private static int capPackedLight(int packedLight, int maxLight) {
        int blockLight = (packedLight >> 4) & 0xF;
        int skyLight = (packedLight >> 20) & 0xF;
        return (Math.min(blockLight, maxLight) << 4) | (Math.min(skyLight, maxLight) << 20);
    }
}
