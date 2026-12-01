package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ProgressScreenContext;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.util.HemoText;
import com.vincenthuto.hutoslib.math.BlockPosBlockPair;
import com.vincenthuto.hutoslib.math.MultiblockPattern;
import com.vincenthuto.hutoslib.math.MultiblockPatternKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

/**
 * Static rendering and hit-testing helpers for the <em>Blood Crafting</em>
 * browser tab, shared by both the Harbinger and Unstained progress screens.
 * <p>
 * All mutable tab state lives in {@link CraftingTabState}; the shared screen
 * geometry / font / player-degree context lives in {@link ProgressScreenContext}.
 */
public final class CraftingTabView {

	private CraftingTabView() {}

	private static final int LAYER_BTN_SIZE = 16;
	private static final long MATERIAL_CYCLE_MILLIS = 2000L;
	private static final double SURFACE_DECORATION_Y_OFFSET = 0.015D;

	private static long materialCycleIndex() {
		return System.currentTimeMillis() / MATERIAL_CYCLE_MILLIS;
	}

	private static String materialLabelFor(MultiblockPatternKey key, ItemStack currentStack) {
		if (key.isTag()) {
			return key.displayLabel() + " (" + currentStack.getHoverName().getString() + ")";
		}
		return currentStack.getHoverName().getString();
	}

	// ────────────────────────────────────────────────────────────
	//  Top-level draw call
	// ────────────────────────────────────────────────────────────

	/**
	 * Draws the full Crafting tab content (sidebar + 3D model + info panel).
	 */
	public static void draw(GuiGraphics gfx, ProgressScreenContext ctx,
							CraftingTabState state, int mouseX, int mouseY, float partial) {
		if (state.craftingRecipes.isEmpty()) {
			gfx.drawCenteredString(ctx.font(), Component.translatable("screen.hemomancy.crafting_tab_view.no_blood_crafting_recipes_found"),
					ctx.guiLeft() + ctx.guiWidth() / 2,
					ctx.guiTop()  + ctx.guiHeight() / 2, 0xFF666666);
			return;
		}

		int contentX = ctx.guiLeft() + ProgressScreenContext.TIER_SIDEBAR_W + 6;
		int contentW  = ctx.guiWidth() - ProgressScreenContext.TIER_SIDEBAR_W - 10;

		if (state.selectedCraftingTier == null) {
			gfx.pose().pushPose();
			gfx.pose().translate(0, 0, 400);
			drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
			gfx.drawCenteredString(ctx.font(), Component.translatable(state.unstainedStages ? "screen.hemomancy.crafting_tab_view.select_a_stage" : "screen.hemomancy.crafting_tab_view.select_a_tier"),
					contentX + contentW / 2, ctx.guiTop() + ctx.guiHeight() / 2, 0xFF555555);
			gfx.pose().popPose();
			return;
		}

		List<CraftingMapRecipe> tierRecipes =
				state.craftingByTier.getOrDefault(state.selectedCraftingTier, List.of());
		if (tierRecipes.isEmpty()) {
			gfx.pose().pushPose();
			gfx.pose().translate(0, 0, 400);
			drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
			gfx.drawCenteredString(ctx.font(), Component.translatable(state.unstainedStages ? "screen.hemomancy.crafting_tab_view.no_recipes_at_this_stage" : "screen.hemomancy.crafting_tab_view.no_recipes_in_this_tier"),
					contentX + contentW / 2, ctx.guiTop() + ctx.guiHeight() / 2, 0xFF555555);
			gfx.pose().popPose();
			return;
		}
		if (state.selectedCraftingIndexInTier >= tierRecipes.size())
			state.selectedCraftingIndexInTier = 0;
		CraftingMapRecipe recipe = tierRecipes.get(state.selectedCraftingIndexInTier);

		int modelAreaW = contentW / 2;
		int modelX  = contentX;
		int infoX   = contentX + modelAreaW + 10;
		int infoW   = contentW - modelAreaW - 20;

		// 3D model first (z ≈ 300)
		drawModel(gfx, state, modelX + 10, ctx.guiTop() + 30,
				modelAreaW - 20, ctx.guiHeight() - 60, recipe);

		gfx.pose().pushPose();
		gfx.pose().translate(0, 0, 400);

		drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
		ScreenDrawUtils.drawLayerButtons(gfx, ctx.font(),
				ctx.layerBtnX(), ctx.layerBtnCenterY(),
				state.craftingMaxLayer, state.craftingVisibleLayer,
				state.tabColor, mouseX, mouseY);
		drawInfoPanel(gfx, ctx, state, recipe, infoX, ctx.guiTop() + 30, infoW);
		gfx.drawCenteredString(ctx.font(), Component.translatable("screen.hemomancy.crafting_tab_view.drag_to_rotate"),
				modelX + modelAreaW / 2, ctx.guiTop() + ctx.guiHeight() - 18, 0x44888888);

		gfx.pose().popPose();
	}

	// ────────────────────────────────────────────────────────────
	//  Tier sidebar
	// ────────────────────────────────────────────────────────────

	public static void drawTierSidebar(GuiGraphics gfx, ProgressScreenContext ctx,
									   CraftingTabState state, int mouseX, int mouseY) {
		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;

		gfx.drawString(ctx.font(), state.sidebarTitle().copy()
				.withStyle(s -> s.withColor(state.tabColor).withBold(true)), sx + 2, sy, 0);
		sy += 14;

		gfx.fill(sx, sy, sx + sw, sy + 1, state.separatorColor);
		sy += 4;

		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		gfx.enableScissor(sx, clipTop, sx + sw, clipBottom);

		sy -= state.craftingSidebarScroll;

		for (int i = 0; i < CraftingTabState.TIER_NAMES.length; i++) {
			String tierName = CraftingTabState.TIER_NAMES[i];
			if (state.isTierHidden(tierName)) continue;
			String tierLabel = state.tierLabel(i).getString();
			boolean locked   = state.enableDegreeLock && ctx.playerDegree() < CraftingTabState.TIER_DEGREE_REQ[i];
			boolean selected = tierName.equals(state.selectedCraftingTier);
			List<CraftingMapRecipe> recipes =
					state.craftingByTier.getOrDefault(tierName, List.of());

			boolean hovered = mouseX >= sx && mouseX <= sx + sw
					&& mouseY >= sy && mouseY <= sy + rowH
					&& mouseY >= clipTop && mouseY <= clipBottom;

			int bg = selected ? state.rowBgSelected : (hovered && !locked ? state.rowBgHovered : state.rowBgNormal);
			gfx.fill(sx, sy, sx + sw, sy + rowH, bg);

			int bc = locked ? 0xFF333333 : (selected ? state.tabColor : 0xFF555555);
			gfx.fill(sx, sy,           sx + sw, sy + 1,     bc);
			gfx.fill(sx, sy + rowH - 1, sx + sw, sy + rowH, bc);
			gfx.fill(sx, sy,           sx + 1,  sy + rowH,  bc);
			gfx.fill(sx + sw - 1, sy, sx + sw,  sy + rowH,  bc);

			if (locked) {
				gfx.fill(sx + 1, sy + 1, sx + sw - 1, sy + rowH - 1, 0xBB000000);
				// Long stage names ("Enlightened") leave no room for the suffix; [X] already says locked.
				String lockedLabel = Component.translatable("screen.hemomancy.crafting_tab_view.locked_tier", tierLabel).getString();
				if (ctx.font().width(lockedLabel) > sw - 8) lockedLabel = "[X] " + tierLabel;
				gfx.drawString(ctx.font(), lockedLabel, sx + 4, sy + (rowH - 8) / 2, 0xFF444444, false);
			} else {
				String label = tierLabel + " (" + recipes.size() + ")";
				int textCol = selected ? state.nameColor : 0xFF999999;
				gfx.drawString(ctx.font(), label, sx + 4, sy + (rowH - 8) / 2, textCol, false);
			}

			if (selected && !locked) {
				sy += rowH + 2;
				for (int j = 0; j < recipes.size(); j++) {
					CraftingMapRecipe r = recipes.get(j);
					int recH = state.recipeRowHeight(r);
					boolean recSel = (j == state.selectedCraftingIndexInTier);
					boolean recHov = mouseX >= sx + 4 && mouseX <= sx + sw - 4
							&& mouseY >= sy && mouseY <= sy + recH
							&& mouseY >= clipTop && mouseY <= clipBottom;

					int recBg = recSel ? state.rowBgSelected : (recHov ? state.rowBgHovered : 0x00000000);
					gfx.fill(sx + 2, sy, sx + sw - 2, sy + recH, recBg);
					if (recSel) gfx.fill(sx + 2, sy, sx + 3, sy + recH, state.tabColor);

					int recCol = recSel ? state.nameColor : 0xFF888888;
					List<String> recLines = sidebarLines(ctx.font(), state, r);
					for (int line = 0; line < recLines.size(); line++) {
						gfx.drawString(ctx.font(), recLines.get(line), sx + 8, sy + 4 + line * 10, recCol, false);
					}
					sy += recH + RitesTabState.RECIPE_ROW_GAP;
				}
			}
			sy += rowH + 2;
		}

		gfx.disableScissor();

		int contentH = state.sidebarContentH();
		int visibleH = ctx.tierSidebarVisibleH();
		if (contentH > visibleH) {
			if (state.craftingSidebarScroll > 0)
				gfx.drawCenteredString(ctx.font(), "\u25B2", sx + sw / 2, clipTop, 0xAAFFFFFF);
			if (state.craftingSidebarScroll < contentH - visibleH)
				gfx.drawCenteredString(ctx.font(), "\u25BC", sx + sw / 2, clipBottom - 10, 0xAAFFFFFF);
		}
	}

	/**
	 * Wraps every recipe's result name once against the live font so drawing, hit-testing and
	 * scroll height agree on which rows take two lines.
	 */
	public static void cacheSidebarLabels(net.minecraft.client.gui.Font font, CraftingTabState state) {
		state.sidebarLabels.clear();
		int width = ProgressScreenContext.TIER_SIDEBAR_W - 8 - 16;
		for (CraftingMapRecipe recipe : state.craftingRecipes) {
			state.sidebarLabels.put(recipe.getId(), RitesTabView.twoLines(font, CraftingTabState.displayName(recipe), width));
		}
	}

	private static List<String> sidebarLines(net.minecraft.client.gui.Font font, CraftingTabState state,
			CraftingMapRecipe recipe) {
		List<String> cached = state.sidebarLabels.get(recipe.getId());
		return cached != null ? cached : List.of(ScreenDrawUtils.truncateText(font, CraftingTabState.displayName(recipe),
				ProgressScreenContext.TIER_SIDEBAR_W - 8 - 16));
	}

	// ────────────────────────────────────────────────────────────
	//  3D model renderer
	// ────────────────────────────────────────────────────────────

	/**
	 * Renders the blood-structure multiblock as an isometric 3D preview.
	 * Also updates {@link CraftingTabState#craftingMaxLayer}.
	 */
	public static void drawModel(GuiGraphics gfx, CraftingTabState state,
								 int areaX, int areaY, int areaW, int areaH,
								 CraftingMapRecipe recipe) {
		if (recipe.getPattern() == null) return;
		List<BlockPosBlockPair> blockPairs = recipe.getPattern().getDisplayBlockPosBlockList(materialCycleIndex());
		if (blockPairs.isEmpty()) return;

		int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
		int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
		int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
		for (BlockPosBlockPair pair : blockPairs) {
			BlockPos pos = pair.getPos();
			Block block  = pair.getBlock();
			if (block == null || block == Blocks.AIR) continue;
			minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
			minY = Math.min(minY, pos.getY()); maxY = Math.max(maxY, pos.getY());
			minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
		}
		if (minX > maxX) return;

		state.craftingMaxLayer = maxY - minY;

		float sizeX = maxX - minX + 1;
		float sizeY = maxY - minY + 1;
		float sizeZ = maxZ - minZ + 1;
		float scale = RecipeMapInspectorLayout.previewScale(areaW, areaH, sizeX, sizeY, sizeZ, state.previewZoom);

		int centerX = areaX + areaW / 2;
		int centerY = areaY + areaH / 2;

		PoseStack pose = gfx.pose();
		pose.pushPose();
		pose.translate(centerX, centerY, 300);
		pose.scale(scale, -scale, scale);
		pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(30));
		pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(state.craftingRotationAngle));

		float offX = -(minX + sizeX / 2f);
		float offY = -(minY + sizeY / 2f);
		float offZ = -(minZ + sizeZ / 2f);

		MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();
		boolean usedBlend = false;

		for (BlockPosBlockPair pair : blockPairs) {
			Block block = pair.getBlock();
			if (block == null || block == Blocks.AIR) continue;
			BlockPos pos = pair.getPos();
			int relY = pos.getY() - minY;
			if (state.craftingVisibleLayer >= 0 && relY > state.craftingVisibleLayer) continue;

			pose.pushPose();
			pose.translate(pos.getX() + offX, pos.getY() + offY, pos.getZ() + offZ);
			if (isSurfaceDecorationBlock(block)) {
				pose.translate(0.0D, SURFACE_DECORATION_Y_OFFSET, 0.0D);
			}
			boolean dimmed = state.craftingVisibleLayer >= 0 && relY < state.craftingVisibleLayer;
			try {
				if (dimmed) {
					RenderSystem.enableBlend();
					RenderSystem.defaultBlendFunc();
					usedBlend = true;
				}
				Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
						block.defaultBlockState(), pose, buf,
						dimmed ? 0x60006 : LightTexture.FULL_BRIGHT,
						OverlayTexture.NO_OVERLAY);
			} catch (RuntimeException ignored) {
				// A malformed preview block should not interrupt the rest of the map.
			}
			pose.popPose();
		}

		buf.endBatch();
		if (usedBlend) {
			RenderSystem.defaultBlendFunc();
			RenderSystem.disableBlend();
		}
		pose.popPose();
	}

	public static void drawMapInspector(GuiGraphics gfx, ProgressScreenContext ctx, CraftingTabState state,
			CraftingMapRecipe recipe, RecipeMapInspectorLayout layout, int mouseX, int mouseY) {
		gfx.pose().pushPose();
		gfx.pose().translate(0, 0, 500);
		state.inspectorHotspots.clear();
		RecipeMapInspectorView.drawChrome(gfx, ctx, layout, 0xFF0A0303, state.tabColor, mouseX, mouseY);
		if (!layout.expanded()) {
			gfx.pose().popPose();
			return;
		}
		RecipeMapInspectorLayout.IntRect preview = layout.previewContent();
		gfx.enableScissor(preview.left(), preview.top(), preview.right(), preview.bottom());
		if (recipe != null) drawModel(gfx, state, preview.left(), preview.top(), preview.width(), preview.height(), recipe);
		gfx.disableScissor();
		RecipeMapInspectorView.drawPreviewControls(gfx, ctx, layout,
				recipe == null ? 0 : state.craftingMaxLayer, state.craftingVisibleLayer,
				state.tabColor, mouseX, mouseY);
		if (recipe != null) {
			RecipeMapInspectorLayout.IntRect info = layout.infoContent();
			drawDetailsColumn(gfx, ctx, state, recipe, info.left(), info.top(), info.width(), info.bottom(),
					layout.cornerIndent());
		}
		gfx.pose().popPose();
	}

	private static boolean isSurfaceDecorationBlock(Block block) {
		return block == BlockInit.engram_block.get()
				|| block == BlockInit.befouling_ash_trail.get()
				|| block == BlockInit.smouldering_ash_trail.get()
				|| block == BlockInit.active_befouling_ash_trail.get()
				|| block == BlockInit.active_smouldering_ash_trail.get()
				|| block == BlockInit.virid_salis_trail.get();
	}

	// ────────────────────────────────────────────────────────────
	//  Info panel
	// ────────────────────────────────────────────────────────────

	public static void drawInfoPanel(GuiGraphics gfx, ProgressScreenContext ctx,
									 CraftingTabState state, CraftingMapRecipe recipe,
									 int panelX, int panelY, int panelW) {
		drawDetailsColumn(gfx, ctx, state, recipe, panelX, panelY, panelW, ctx.guiTop() + ctx.guiHeight() - 8, 0);
	}

	/** Draws the craft's details in a column, clipped to {@code clipBottom} and scrolled by the state. */
	private static void drawDetailsColumn(GuiGraphics gfx, ProgressScreenContext ctx,
									 CraftingTabState state, CraftingMapRecipe recipe,
									 int panelX, int panelY, int panelW, int clipBottom, int titleIndent) {
		int visibleH = clipBottom - panelY;
		int totalH = details(InspectorDetails.measuring(ctx.font()).cornerIndent(titleIndent, RecipeMapInspectorLayout.CORNER_CLEARANCE), 0, recipe, 0, 0, panelW);
		int maxScroll = Math.max(0, totalH - visibleH);
		if (state.craftingInfoScroll > maxScroll) state.craftingInfoScroll = maxScroll;

		state.inspectorHotspots.clear();
		gfx.enableScissor(panelX - 2, panelY, panelX + panelW + 2, clipBottom);
		details(InspectorDetails.drawing(gfx, ctx.font(), state.inspectorHotspots, state.separatorColor,
				panelY, clipBottom).cornerIndent(titleIndent, panelY + RecipeMapInspectorLayout.CORNER_CLEARANCE), state.tabColor, recipe, panelX, panelY - state.craftingInfoScroll, panelW);
		gfx.disableScissor();
		RecipeMapInspectorView.drawScrollbar(gfx, panelX + panelW + 4, panelY, clipBottom,
				state.craftingInfoScroll, maxScroll, totalH, state.tabColor);
	}

	/** Measures the total (un-clipped) height of the crafting info panel. */
	public static int measureInfoPanelHeight(net.minecraft.client.gui.Font font,
											  CraftingMapRecipe recipe, int panelW) {
		return details(InspectorDetails.measuring(font), 0, recipe, 0, 0, panelW);
	}

	/** Height of the craft's details as the recipe-map inspector draws them. */
	public static int measureInspectorDetails(net.minecraft.client.gui.Font font, CraftingMapRecipe recipe, int width) {
		return details(InspectorDetails.measuring(font).cornerIndent(RecipeMapInspectorLayout.TITLE_INDENT, RecipeMapInspectorLayout.CORNER_CLEARANCE),
				0, recipe, 0, 0, width);
	}

	/** Draws the tooltip of the slot under the pointer, if any. */
	public static void renderInspectorTooltip(GuiGraphics gfx, ProgressScreenContext ctx,
			CraftingTabState state, int mouseX, int mouseY) {
		InspectorDetails.renderTooltip(gfx, ctx.font(), state.inspectorHotspots, mouseX, mouseY);
	}

	/**
	 * The craft's details: title, cost, then the recipe as one labelled row of slots (held item + the block
	 * it is used on, an arrow to the result) and the offerings and materials as slot grids with counts.
	 */
	private static int details(InspectorDetails d, int tabColor, CraftingMapRecipe recipe, int x, int top, int w) {
		int y = d.title(Component.literal(CraftingTabState.displayName(recipe))
				.withStyle(s -> s.withColor(tabColor & 0xFFFFFF).withBold(true)), x, top, w, 0xFFFFFFFF);
		y += 1;
		y = d.lines((recipe.isWorking()
				? Component.translatable("screen.hemomancy.crafting_tab_view.feed")
				: Component.translatable("screen.hemomancy.crafting_tab_view.blood_cost"))
				.withStyle(s -> s.withColor(0x888888))
				.append(HemoText.translatable("screen.hemomancy.crafting_tab_view.ml",
						(int) recipe.getBloodCost()).withStyle(s -> s.withColor(0xCC5555))), x, y, w, 0xFFFFFFFF);
		if (recipe.isWorking()) {
			y = d.lines(Component.translatable("screen.hemomancy.crafting_tab_view.floor",
					recipe.floorLabel().copy().withStyle(s -> s.withColor(0xDDDDDD)))
					.withStyle(s -> s.withColor(0x888888)), x, y, w, 0xFFFFFFFF);
		}
		y = d.rule(x, y, w);

		// The recipe reads as a row (held item + the block it is used on, an arrow to the result), with the
		// offerings and materials beside it when there is room.
		List<InspectorDetails.Group> groups = new java.util.ArrayList<>();
		ItemStack held = recipe.getHeldItem();
		if (held != null && !held.isEmpty()) {
			groups.add(new InspectorDetails.Group(Component.translatable(recipe.isWorking()
					? "screen.hemomancy.crafting_tab_view.slot_focus"
					: "screen.hemomancy.crafting_tab_view.slot_held_item"), List.of(InspectorDetails.Slot.of(held)), null));
		}
		Block hitBlock = recipe.getHitBlock();
		ItemStack hit = hitBlock == null || hitBlock == Blocks.AIR ? ItemStack.EMPTY : new ItemStack(hitBlock);
		if (!hit.isEmpty()) {
			groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.crafting_tab_view.slot_hit_block"),
					List.of(InspectorDetails.Slot.of(hit)), "+"));
		}
		ItemStack result = recipe.getResult();
		if (result != null && !result.isEmpty()) {
			groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.crafting_tab_view.slot_result"),
					List.of(InspectorDetails.Slot.of(result)), groups.isEmpty() ? null : "→"));
		}

		long cycleIndex = materialCycleIndex();
		List<InspectorDetails.Slot> offerings = new java.util.ArrayList<>();
		for (CraftingMapRecipe.Offering offering : recipe.getOfferings()) {
			List<ItemStack> stacks = List.of(offering.ingredient().getItems());
			if (stacks.isEmpty()) continue;
			ItemStack display = stacks.get((int) (cycleIndex % stacks.size()));
			offerings.add(new InspectorDetails.Slot(display, offering.count(), display.getHoverName()));
		}
		groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.crafting_tab_view.slot_offerings"),
				offerings, null));

		List<InspectorDetails.Slot> materials = new java.util.ArrayList<>();
		if (recipe.getPattern() != null) {
			for (MultiblockPattern.MaterialCount material : recipe.getPattern().getMaterialCounts(false)) {
				MultiblockPatternKey key = material.key();
				Block block = key.displayBlock(cycleIndex);
				if (block == null || block == Blocks.AIR) continue;
				ItemStack bs = new ItemStack(block);
				if (bs.isEmpty()) continue;
				materials.add(new InspectorDetails.Slot(bs, material.count(), Component.literal(materialLabelFor(key, bs))));
			}
		}
		groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.crafting_tab_view.slot_materials"),
				materials, null));
		y = d.groups(groups, x, y, w);
		return y - top;
	}

	// ────────────────────────────────────────────────────────────
	//  Hit testing
	// ────────────────────────────────────────────────────────────

	/** Returns the tier name clicked in the crafting sidebar, or {@code null}. */
	public static String tierUnder(ProgressScreenContext ctx,
								   CraftingTabState state, double mx, double my) {
		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24 + 14 + 4;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;
		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		if (my < clipTop || my > clipBottom) return null;
		sy -= state.craftingSidebarScroll;

		for (int i = 0; i < CraftingTabState.TIER_NAMES.length; i++) {
			String tierName = CraftingTabState.TIER_NAMES[i];
			boolean selected = tierName.equals(state.selectedCraftingTier);
			List<CraftingMapRecipe> recipes =
					state.craftingByTier.getOrDefault(tierName, List.of());
			if (state.isTierHidden(tierName)) continue;
			if (mx >= sx && mx <= sx + sw && my >= sy && my <= sy + rowH
					&& my >= clipTop && my <= clipBottom) return tierName;
			if (selected) sy += rowH + 2 + state.expandedRowsHeight(recipes);
			sy += rowH + 2;
		}
		return null;
	}

	/** Returns the recipe index clicked within the selected crafting tier, or {@code -1}. */
	public static int recipeUnder(ProgressScreenContext ctx,
								   CraftingTabState state, double mx, double my) {
		if (state.selectedCraftingTier == null) return -1;
		List<CraftingMapRecipe> recipes =
				state.craftingByTier.getOrDefault(state.selectedCraftingTier, List.of());
		if (recipes.isEmpty()) return -1;

		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24 + 14 + 4;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;
		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		if (my < clipTop || my > clipBottom) return -1;
		sy -= state.craftingSidebarScroll;

		for (int i = 0; i < CraftingTabState.TIER_NAMES.length; i++) {
			String tierName = CraftingTabState.TIER_NAMES[i];
			boolean selected = tierName.equals(state.selectedCraftingTier);
			List<CraftingMapRecipe> tierRecipes =
					state.craftingByTier.getOrDefault(tierName, List.of());
			if (state.isTierHidden(tierName)) continue;
			sy += rowH + 2;
			if (selected) {
				for (int j = 0; j < tierRecipes.size(); j++) {
					int recH = state.recipeRowHeight(tierRecipes.get(j));
					if (mx >= sx + 4 && mx <= sx + sw - 4
							&& my >= sy && my <= sy + recH
							&& my >= clipTop && my <= clipBottom) return j;
					sy += recH + RitesTabState.RECIPE_ROW_GAP;
				}
				return -1;
			}
		}
		return -1;
	}

	/** Returns {@code true} if the mouse is over the layer-up button. */
	public static boolean isOverLayerUpButton(ProgressScreenContext ctx,
											   CraftingTabState state, double mx, double my) {
		if (state.craftingMaxLayer <= 0) return false;
		int cy = ctx.layerBtnCenterY();
		return ScreenDrawUtils.isOverLayerButton(mx, my, ctx.layerBtnX(), cy - LAYER_BTN_SIZE - 14);
	}

	/** Returns {@code true} if the mouse is over the layer-down button. */
	public static boolean isOverLayerDownButton(ProgressScreenContext ctx,
												 CraftingTabState state, double mx, double my) {
		if (state.craftingMaxLayer <= 0) return false;
		int cy = ctx.layerBtnCenterY();
		return ScreenDrawUtils.isOverLayerButton(mx, my, ctx.layerBtnX(), cy + 14);
	}
}
