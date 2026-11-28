package com.vincenthuto.hemomancy.client.render.item.harbinger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * The Living Staff's fitting on a weapon form drawn by its own renderer (2026-11-27 follow-up): a collar on the haft
 * under the head or guard and a cap on the pommel, in the fitting's material and motif. The form carries the Staff's
 * {@code hemomancy:staff_fitting} component; this draws the attachment model generated for that form and fitting
 * ({@code models/item/form_fitting/<form>_<fitting>.json}, from {@code tools/model_export/living_form_fittings.py}).
 *
 * <p>The attachment's coordinates are the form's own model pixels plus 8 (and a {@link #LIFT} for a long form), so a renderer calls {@link #render} in the
 * pose it hands its model's {@code renderToBuffer}: the collar and cap land on the haft in every view, the hand, the
 * inventory and the ground alike. The baghnakh and crossbow have plain item models and take the fitting through their
 * model overrides on the {@code hemomancy:staff_fitting} property instead.
 */
public final class FormFittingRenderer {
	/** The forms whose renderer draws the attachment; each has a model for every fitting. */
	public static final List<String> RENDERED_FORMS = List.of("axe", "spear", "blade", "sickle", "torch", "flail");
	/** The fittings by the name their models use: the fitting item's id without its "_fitting". */
	public static final List<String> FITTINGS = List.of("worn_vow", "barbed", "chitinite", "prismatic", "crimson_vestment",
			"monolithic_frame", "assumed_limb");
	/**
	 * Blocks a long form's attachment was written lower than its model pixels, to stay in the range an item model allows
	 * (the generator's {@code LIFT}); drawn this much higher again.
	 */
	private static final Map<String, Float> LIFT = Map.of("axe", 1.0F, "spear", 1.0F);

	private FormFittingRenderer() {
	}

	/** The standalone model for {@code form} wearing {@code fitting}. */
	public static ModelResourceLocation model(String form, String fitting) {
		return ModelResourceLocation.standalone(Hemomancy.rloc("item/form_fitting/" + form + "_" + fitting));
	}

	/** The name {@code fitting}'s models use: its item id without "_fitting". */
	public static String fittingName(Item fitting) {
		String path = BuiltInRegistries.ITEM.getKey(fitting).getPath();
		return path.endsWith("_fitting") ? path.substring(0, path.length() - "_fitting".length()) : path;
	}

	/** Draws {@code stack}'s fitting on {@code form}, in the pose the form's model is drawn in; nothing when it has none. */
	public static void render(String form, ItemStack stack, PoseStack poseStack, MultiBufferSource buffers, int light,
			int overlay) {
		if (stack == null || stack.isEmpty()) return;
		Item fitting = LivingStaffFittingHelper.fittingItem(stack);
		if (fitting == null) return;
		Minecraft minecraft = Minecraft.getInstance();
		BakedModel model = minecraft.getModelManager().getModel(model(form, fittingName(fitting)));
		if (model == minecraft.getModelManager().getMissingModel()) return;
		poseStack.pushPose();
		poseStack.translate(-0.5F, -0.5F - LIFT.getOrDefault(form, 0.0F), -0.5F);
		minecraft.getItemRenderer().renderModelLists(model, stack, light, overlay, poseStack,
				buffers.getBuffer(Sheets.cutoutBlockSheet()));
		poseStack.popPose();
	}
}
