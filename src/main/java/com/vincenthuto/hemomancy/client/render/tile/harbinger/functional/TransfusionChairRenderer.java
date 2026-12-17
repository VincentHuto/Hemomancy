package com.vincenthuto.hemomancy.client.render.tile.harbinger.functional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.TransfusionChairBlock;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.EngorgedTickItem;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Draws what the Transfusion Chair holds: the bag hung from the Drip Stand's hook and the Titration Cannula on the arm
 * board. The bags are small models from tools/model_export/transfusion_chair.py, each a shell with a blood volume inside
 * whose level follows what is left in it: the Vellum Transfusion Sac a bloodless vellum bladder that flushes where the
 * blood sits; the Engorged Tick hung by its mouthparts, its abdomen a taut, almost clear skin (one static translucent
 * render type) that shrinks back to a small, slack, opaque bag as it empties. The line itself is drawn elsewhere.
 * Positions are model pixels of the north-facing chair, the generator's HOOK and CANNULA.
 */
public class TransfusionChairRenderer implements BlockEntityRenderer<TransfusionChairBlockEntity> {
	public static final List<String> PART_MODELS = List.of("sac", "sac_blood", "tick", "tick_blood", "tick_slack");

	/** The hook's hang point and the arm board's cannula, in model pixels (transfusion_chair.py HOOK, CANNULA). */
	private static final float HOOK_X = 20.5F, HOOK_Y = 26.5F, HOOK_Z = 8.0F;
	private static final float CANNULA_X = 14.6F, CANNULA_Y = 11.55F, CANNULA_Z = 7.0F;
	/** Each bag model hangs from (8, BAG_TOP, 8) of its own model. */
	private static final float BAG_TOP = 16.0F;
	/** The blood volumes, one pixel tall above their floors, stretched by a full bag's depth times what is left. */
	private static final float SAC_FLOOR = 8.2F, SAC_DEPTH = 5.6F;
	private static final float TICK_FLOOR = 7.7F, TICK_DEPTH = 4.8F;
	/** Below this share of a full tick it hangs slack; a taut tick's body swells from SLACK_SCALE to full size as it fills. */
	private static final double SLACK_BELOW = 0.01D;
	private static final float SLACK_SCALE = 0.72F;
	/** How far toward the blood's colour a full sac's vellum is flushed. */
	private static final float SAC_FLUSH = 0.35F;

	private static final RenderType BLOOD = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
	private static final RenderType SKIN = RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);

	private final ItemRenderer itemRenderer;

	public TransfusionChairRenderer(BlockEntityRendererProvider.Context context) {
		this.itemRenderer = context.getItemRenderer();
	}

	public static ModelResourceLocation part(String name) {
		return ModelResourceLocation.standalone(Hemomancy.rloc("block/transfusion_chair_" + name));
	}

	@Override
	public AABB getRenderBoundingBox(TransfusionChairBlockEntity chair) {
		return new AABB(chair.getBlockPos()).inflate(1.0D, 0.0D, 1.0D).expandTowards(0.0D, 1.0D, 0.0D);
	}

	@Override
	public void render(TransfusionChairBlockEntity chair, float partialTick, PoseStack pose, MultiBufferSource buffers,
			int light, int overlay) {
		ItemStack donor = chair.donor();
		ItemStack cannula = chair.cannula();
		if ((donor.isEmpty() && cannula.isEmpty()) || chair.getLevel() == null) return;
		Direction facing = chair.getBlockState().getValue(TransfusionChairBlock.FACING);
		long now = chair.getLevel().getGameTime();
		BlockPos stand = TransfusionChairBlock.standPos(chair.getBlockPos(), facing);
		int bagLight = LevelRenderer.getLightColor(chair.getLevel(), stand.above());

		pose.pushPose();
		pose.translate(0.5D, 0.0D, 0.5D);
		// Matches the blockstate's y rotation of the north-facing model.
		pose.mulPose(Axis.YP.rotationDegrees(switch (facing) {
			case EAST -> -90; case SOUTH -> 180; case WEST -> 90; default -> 0;
		}));
		pose.translate(-0.5D, 0.0D, -0.5D);
		if (donor.getItem() instanceof VellumTransfusionSacItem) {
			float fill = (float) VellumTransfusionSacItem.fullness(donor, now);
			bag(pose, buffers, "sac", "sac_blood", SAC_FLOOR, SAC_DEPTH, fill, 1.0F, 1.0F - SAC_FLUSH * fill, bagLight, overlay);
		} else if (donor.getItem() instanceof EngorgedTickItem) {
			double fill = EngorgedTickItem.fullness(donor, now);
			if (fill < SLACK_BELOW) {
				hung(pose, 1.0F);
				model(pose, buffers.getBuffer(SKIN), "tick_slack", 1.0F, bagLight, overlay);
				pose.popPose();
			} else {
				float scale = SLACK_SCALE + (1.0F - SLACK_SCALE) * (float) fill;
				bag(pose, buffers, "tick", "tick_blood", TICK_FLOOR, TICK_DEPTH, (float) fill, scale, 1.0F, bagLight, overlay);
			}
		} else if (!donor.isEmpty()) {
			// Whatever else hangs there (a starved tick's husk) dangles from the hook as itself.
			pose.pushPose();
			pose.translate(HOOK_X / 16.0F, (HOOK_Y - 3.0F) / 16.0F, HOOK_Z / 16.0F);
			pose.scale(0.45F, 0.45F, 0.45F);
			itemRenderer.renderStatic(donor, ItemDisplayContext.FIXED, bagLight, overlay, pose, buffers, chair.getLevel(), 0);
			pose.popPose();
		}
		if (!cannula.isEmpty()) {
			pose.pushPose();
			pose.translate(CANNULA_X / 16.0F, CANNULA_Y / 16.0F, CANNULA_Z / 16.0F);
			pose.mulPose(Axis.XP.rotationDegrees(90.0F));
			pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
			pose.scale(0.42F, 0.42F, 0.42F);
			itemRenderer.renderStatic(cannula, ItemDisplayContext.FIXED, light, overlay, pose, buffers, chair.getLevel(), 0);
			pose.popPose();
		}
		pose.popPose();
	}

	/** One hung bag: its blood standing to {@code fill} of its depth, then its shell, scaled about the hang point. */
	private static void bag(PoseStack pose, MultiBufferSource buffers, String shell, String blood, float floor, float depth,
			float fill, float scale, float shellTint, int light, int overlay) {
		hung(pose, scale);
		if (fill > 0.0F) {
			pose.pushPose();
			pose.translate(0.0F, floor / 16.0F, 0.0F);
			pose.scale(1.0F, depth * fill, 1.0F);
			pose.translate(0.0F, -floor / 16.0F, 0.0F);
			model(pose, buffers.getBuffer(BLOOD), blood, 1.0F, light, overlay);
			pose.popPose();
		}
		model(pose, buffers.getBuffer(SKIN), shell, shellTint, light, overlay);
		pose.popPose();
	}

	/** Pushes a pose that moves a bag model's hang point under the hook, scaled about it. */
	private static void hung(PoseStack pose, float scale) {
		pose.pushPose();
		pose.translate(HOOK_X / 16.0F, HOOK_Y / 16.0F, HOOK_Z / 16.0F);
		pose.scale(scale, scale, scale);
		pose.translate(-0.5F, -BAG_TOP / 16.0F, -0.5F);
	}

	private static void model(PoseStack pose, VertexConsumer consumer, String name, float tint,
			int light, int overlay) {
		Minecraft mc = Minecraft.getInstance();
		mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), consumer, null,
				mc.getModelManager().getModel(part(name)), 1.0F, tint, tint, light, overlay);
	}
}
