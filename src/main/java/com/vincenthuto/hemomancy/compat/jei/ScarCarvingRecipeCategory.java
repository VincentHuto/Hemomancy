package com.vincenthuto.hemomancy.compat.jei;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.encounter.carve.ScarCarvingRules;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.scar.ItemScar;
import com.vincenthuto.hemomancy.common.recipe.ScarLayers;
import com.vincenthuto.hemomancy.common.recipe.ScarRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * JEI category for a scar carved in the Chamber: each layer's offering in layer order down the left, the layered 8x8
 * pattern with every cell in its layer's tint (a blade line sweeps the layers in turn), and the scar learned. The
 * Vivianite Scalpel is its catalyst.
 */
public class ScarCarvingRecipeCategory implements IRecipeCategory<ScarRecipe> {

	private static final int W = 176;
	private static final int H = 102;
	private static final int FOOTER_Y = 86;

	private static final int INPUT_X = 14;
	private static final int INPUT_Y = 4;
	private static final int INPUT_STEP = 20;
	private static final int OUTPUT_X = 148;
	private static final int OUTPUT_Y = 32;

	private static final int CELL = 8;
	private static final int GRID_X = 52;
	private static final int GRID_Y = 8;

	private final IDrawable icon;

	public ScarCarvingRecipeCategory(IGuiHelper guiHelper) {
		icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ItemInit.vivianite_scalpel.get()));
	}

	@Override public IDrawable getIcon() { return icon; }
	@Override public int getWidth() { return W; }
	@Override public int getHeight() { return H; }
	@Override public RecipeType<ScarRecipe> getRecipeType() { return JEIPlugin.scar_carving_recipe_type; }
	@Nonnull @Override public Component getTitle() { return Component.translatable("hemomancy.jei.scar_carving"); }

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, ScarRecipe recipe, IFocusGroup focuses) {
		List<Ingredient> offerings = recipe.offerings();
		for (int layer = 1; layer <= offerings.size(); layer++) {
			ItemStack[] items = offerings.get(layer - 1).getItems();
			if (items.length == 0) continue;
			builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, slotY(layer))
					.addIngredients(VanillaTypes.ITEM_STACK, Arrays.asList(items));
		}
		builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, OUTPUT_Y)
				.addIngredient(VanillaTypes.ITEM_STACK, recipe.getResultItem());
	}

	private static int slotY(int layer) {
		return INPUT_Y + (layer - 1) * INPUT_STEP;
	}

	private static List<JeiPanel.Stat> footer(ScarRecipe recipe) {
		JeiPanel.Theme t = JeiPanel.BLOOD;
		List<JeiPanel.Stat> stats = new ArrayList<>();
		stats.add(JeiPanel.Stat.of(JeiPanel.Icon.DEGREE,
				Component.translatable("hemomancy.jei.stat.degree", ScarCarvingRules.DEGREE), t.title(),
				Component.translatable("hemomancy.jei.scar_carving.degree.tip", ScarCarvingRules.DEGREE)));
		if (recipe.getTier() >= ScarCarvingRules.DEEP_INSCRIPTION_TIER) {
			stats.add(JeiPanel.Stat.of(JeiPanel.Icon.NONE, Component.translatable("hemomancy.jei.scar_carving.deep"),
					0xFFFF7AD0, Component.translatable("skill.hemomancy.skill_deep_inscription.desc")));
		}
		return stats;
	}

	private static int temperColor(ScarRecipe recipe) {
		ItemStack result = recipe.getResultItem();
		if (result == null || !(result.getItem() instanceof ItemScar scar) || scar.getScarDefinition() == null) {
			return JeiPanel.BLOOD.text();
		}
		EnumBloodTemper temper = scar.getScarDefinition().getAssignedTemper();
		if (temper == null) return JeiPanel.BLOOD.text();
		com.vincenthuto.hutoslib.client.particle.util.ParticleColor color = temper.getColor();
		return 0xFF000000 | ((int) color.getRed() << 16) | ((int) color.getGreen() << 8) | (int) color.getBlue();
	}

	@Override
	public void draw(ScarRecipe recipe, IRecipeSlotsView slots, GuiGraphics gfx, double mouseX, double mouseY) {
		Font font = Minecraft.getInstance().font;
		JeiPanel.Theme t = JeiPanel.BLOOD;
		float time = JeiPanel.time();
		int temper = temperColor(recipe);
		int count = recipe.offerings().size();

		JeiPanel.panel(gfx, t, W, H, FOOTER_Y);
		for (int layer = 1; layer <= count; layer++) {
			int tint = ScarCarvingRules.tint(layer, count, temper);
			int y = slotY(layer);
			JeiPanel.tintedSlot(gfx, t, INPUT_X, y, tint);
			// Each offering threads into the grid's edge in its layer's tint.
			gfx.fill(INPUT_X + 18, y + 8, GRID_X - 2, y + 9, JeiPanel.lerpColor(t.ring(), tint, 0.6f));
		}

		drawLayeredGrid(gfx, t, recipe, temper, time);

		JeiProgressArrow.draw(gfx, GRID_X + ScarLayers.SIZE * CELL + 4, OUTPUT_Y + 7, OUTPUT_X - 6, time, t);
		JeiPanel.resultSlot(gfx, t, OUTPUT_X, OUTPUT_Y, temper, time);
		JeiPanel.label(gfx, font, Component.translatable("hemomancy.jei.scar_carving.tier", recipe.getTier()),
				OUTPUT_X + 8, OUTPUT_Y + 23, temper);

		JeiPanel.footer(gfx, font, footer(recipe), W, FOOTER_Y);
	}

	/** The layered pattern: each cell glows in its layer's tint, and the layer the blade is on brightens in turn. */
	private static void drawLayeredGrid(GuiGraphics gfx, JeiPanel.Theme t, ScarRecipe recipe, int temper, float time) {
		ScarLayers layers = recipe.layers();
		int count = layers.count();
		int size = ScarLayers.SIZE * CELL;
		gfx.fill(GRID_X - 2, GRID_Y - 2, GRID_X + size + 2, GRID_Y + size + 2, t.frameDark());
		JeiPanel.bevel(gfx, GRID_X - 2, GRID_Y - 2, size + 4, size + 4, t.slotDark(), t.slotLight());
		int cutting = count == 0 ? 0 : 1 + (int) (time * 0.5f) % count;
		for (int row = 0; row < ScarLayers.SIZE; row++) {
			for (int col = 0; col < ScarLayers.SIZE; col++) {
				int x = GRID_X + col * CELL;
				int y = GRID_Y + row * CELL;
				gfx.fill(x, y, x + CELL, y + CELL, 0xFF1E0B0D);
				int layer = layers.layerAt(row * ScarLayers.SIZE + col);
				if (layer == 0) {
					gfx.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0xFF120607);
					continue;
				}
				int tint = ScarCarvingRules.tint(layer, count, temper);
				float beat = 0.82f + 0.18f * Mth.sin(time * 3f + row * 0.4f + col * 0.3f);
				float lit = layer == cutting ? 1f : 0.55f;
				int body = JeiPanel.lerpColor(0xFF1E0B0D, tint, Mth.clamp(beat * lit, 0f, 1f));
				gfx.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, body);
				gfx.fill(x + 1, y + 1, x + CELL - 1, y + 2, JeiPanel.lerpColor(body, 0xFFFFE8E0, layer == cutting ? 0.45f : 0.15f));
			}
		}
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, ScarRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
		JeiPanel.footerTooltip(tooltip, Minecraft.getInstance().font, footer(recipe), W, FOOTER_Y, H, mouseX, mouseY);
	}
}
