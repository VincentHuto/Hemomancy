package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.client.render.entity.misc.IchorianSigilPreviewRenderer;
import com.vincenthuto.hemomancy.client.render.world.MnemonicBlueprintPattern;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ProgressScreenContext;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteRecipe;
import com.vincenthuto.hemomancy.common.recipe.CardinalRiteType;
import com.vincenthuto.hemomancy.common.recipe.RecipeDegreeGates;
import com.vincenthuto.hemomancy.common.rite.floor.CardinalRiteFloorDefinition;
import com.vincenthuto.hemomancy.common.rite.floor.CardinalRiteFloorRegistry;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilDefinition;
import com.vincenthuto.hemomancy.common.rite.sigil.IchorianSigilRegistry;
import com.vincenthuto.hemomancy.common.util.HemoText;
import com.vincenthuto.hutoslib.client.HLTextUtils;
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/**
 * Static rendering and hit-testing helpers for the <em>Cardinal Rites</em>
 * browser tab, shared by both the Harbinger and Unstained progress screens.
 * <p>
 * All mutable tab state lives in {@link RitesTabState}; the shared screen
 * geometry / font / player-degree context lives in {@link ProgressScreenContext}.
 * The main screen calls {@link #draw} once per frame.
 */
public final class RitesTabView {

	private RitesTabView() {}

	// ── Shared layer-button size (matches ScreenDrawUtils) ────────
	private static final int LAYER_BTN_SIZE = 16;
	private static final long MATERIAL_CYCLE_MILLIS = 2000L;
	private static final double SURFACE_DECORATION_Y_OFFSET = 0.015D;

	// ────────────────────────────────────────────────────────────
	//  Degree gate
	// ────────────────────────────────────────────────────────────

	private static int rankupTextColor() {
		float pulse = (Mth.sin((System.currentTimeMillis() % 4000L) / 4000.0F * (float) (Math.PI * 2.0)) + 1.0F) * 0.5F;
		return lerpArgb(0xFFFF3030, 0xFFFFD45A, pulse);
	}

	private static int lerpArgb(int from, int to, float amount) {
		int a = Mth.lerpInt(amount, from >>> 24, to >>> 24);
		int r = Mth.lerpInt(amount, from >> 16 & 0xFF, to >> 16 & 0xFF);
		int g = Mth.lerpInt(amount, from >> 8 & 0xFF, to >> 8 & 0xFF);
		int b = Mth.lerpInt(amount, from & 0xFF, to & 0xFF);
		return a << 24 | r << 16 | g << 8 | b;
	}

	private static int withAlpha(int argb, int alpha) {
		return alpha << 24 | argb & 0x00FFFFFF;
	}

	// ────────────────────────────────────────────────────────────
	//  Top-level draw call
	// ────────────────────────────────────────────────────────────

	/**
	 * Draws the full Rites tab content (sidebar + 3D model + info panel).
	 * Called inside a scissor region from the main screen.
	 */
	public static void draw(GuiGraphics gfx, ProgressScreenContext ctx,
							RitesTabState state, int mouseX, int mouseY, float partial) {
		if (state.riteRecipes.isEmpty()) {
			gfx.drawCenteredString(ctx.font(), Component.translatable("screen.hemomancy.rites_tab_view.no_cardinal_rites_found"),
					ctx.guiLeft() + ctx.guiWidth() / 2,
					ctx.guiTop()  + ctx.guiHeight() / 2, 0xFF666666);
			return;
		}

		int contentX = ctx.guiLeft() + ProgressScreenContext.TIER_SIDEBAR_W + 6;
		int contentW  = ctx.guiWidth() - ProgressScreenContext.TIER_SIDEBAR_W - 10;

		if (state.selectedRiteTier == null) {
			gfx.pose().pushPose();
			gfx.pose().translate(0, 0, 400);
			drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
			gfx.drawCenteredString(ctx.font(), Component.translatable(state.unstainedStages ? "screen.hemomancy.crafting_tab_view.select_a_stage" : "screen.hemomancy.rites_tab_view.select_a_degree"),
					contentX + contentW / 2, ctx.guiTop() + ctx.guiHeight() / 2, 0xFF555555);
			gfx.pose().popPose();
			return;
		}

		List<CardinalRiteRecipe> tierRites =
				state.ritesByTier.getOrDefault(state.selectedRiteTier, List.of());
		if (tierRites.isEmpty()) {
			gfx.pose().pushPose();
			gfx.pose().translate(0, 0, 400);
			drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
			gfx.drawCenteredString(ctx.font(), Component.translatable(state.unstainedStages ? "screen.hemomancy.rites_tab_view.no_rites_at_this_stage" : "screen.hemomancy.rites_tab_view.no_rites_at_this_degree"),
					contentX + contentW / 2, ctx.guiTop() + ctx.guiHeight() / 2, 0xFF555555);
			gfx.pose().popPose();
			return;
		}
		if (state.selectedRiteIndexInTier >= tierRites.size()) state.selectedRiteIndexInTier = 0;
		CardinalRiteRecipe rite = tierRites.get(state.selectedRiteIndexInTier);

		int modelAreaW = contentW / 2;
		int modelX  = contentX;
		int infoX   = contentX + modelAreaW + 10;
		int infoW   = contentW - modelAreaW - 20;

		// 3D model rendered first (z ≈ 300)
		IchorianSigilDefinition selectedSigil = state.selectedIchorianSigilId == null
				? null : IchorianSigilRegistry.get(state.selectedIchorianSigilId);
		if (state.selectedIchorianSigilId != null && selectedSigil == null) {
			state.selectedIchorianSigilId = null;
		}
		if (selectedSigil != null) {
			long elapsedTicks = Minecraft.getInstance().level == null ? 0L
					: Math.max(0L, Minecraft.getInstance().level.getGameTime()
							- state.ichorianSigilPreviewStartTick);
			int previewX = modelX + 10;
			int previewY = ctx.guiTop() + 30;
			int previewW = modelAreaW - 20;
			int previewH = ctx.guiHeight() - 60;
			boolean rendered;
			gfx.enableScissor(previewX, previewY, previewX + previewW, previewY + previewH);
			try {
				rendered = IchorianSigilPreviewRenderer.render(gfx, selectedSigil,
						previewX, previewY, previewW, previewH,
						state.riteRotationAngle, elapsedTicks, partial);
			} finally {
				gfx.disableScissor();
			}
			if (!rendered) {
				gfx.drawCenteredString(ctx.font(), Component.translatable("screen.hemomancy.rites_tab_view.preview_unavailable"),
						modelX + modelAreaW / 2, ctx.guiTop() + ctx.guiHeight() / 2, 0xFF777777);
			}
		} else {
			drawModel(gfx, state, ctx, modelX + 10, ctx.guiTop() + 30,
					modelAreaW - 20, ctx.guiHeight() - 60, partial);
		}

		// All 2D overlays above the model
		gfx.pose().pushPose();
		gfx.pose().translate(0, 0, 400);

		drawTierSidebar(gfx, ctx, state, mouseX, mouseY);
		if (selectedSigil == null) {
			ScreenDrawUtils.drawLayerButtons(gfx, ctx.font(),
					ctx.layerBtnX(), ctx.layerBtnCenterY(),
					state.riteMaxLayer, state.riteVisibleLayer,
					state.tabColor, mouseX, mouseY);
		}
		drawInfoPanel(gfx, ctx, state, rite, infoX, ctx.guiTop() + 30, infoW, mouseX, mouseY);
		Component previewHint = selectedSigil == null ? Component.translatable("screen.hemomancy.crafting_tab_view.drag_to_rotate")
				: Component.translatable("screen.hemomancy.rites_tab_view.morphing_cycle_drag_to_rotate", selectedSigil.displayName());
		gfx.drawCenteredString(ctx.font(), previewHint,
				modelX + modelAreaW / 2, ctx.guiTop() + ctx.guiHeight() - 18, 0x44888888);

		gfx.pose().popPose();
	}

	// ────────────────────────────────────────────────────────────
	//  Tier sidebar
	// ────────────────────────────────────────────────────────────

	public static void drawTierSidebar(GuiGraphics gfx, ProgressScreenContext ctx,
									   RitesTabState state, int mouseX, int mouseY) {
		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;

		if (state.showIchorianSigils) {
			sy = drawIchorianDropdown(gfx, ctx, state, sx, sy, sw, mouseX, mouseY);
		}
		gfx.drawString(ctx.font(), state.sidebarTitle().copy()
				.withStyle(s -> s.withColor(state.tabColor).withBold(true)), sx + 2, sy, 0);
		sy += 14;

		gfx.fill(sx, sy, sx + sw, sy + 1, state.separatorColor);
		sy += 4;

		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		gfx.enableScissor(sx, clipTop, sx + sw, clipBottom);

		sy -= state.riteSidebarScroll;

		for (int type : RecipeDegreeGates.LEVELS) {
			boolean selected = (state.selectedRiteTier != null && type == state.selectedRiteTier);
			List<CardinalRiteRecipe> recipes =
					state.ritesByTier.getOrDefault(type, List.of());

			if (state.hideEmptyTiers && recipes.isEmpty()) continue;

			boolean locked   = state.enableDegreeLock && ctx.playerDegree() < type;

			boolean hovered = mouseX >= sx && mouseX <= sx + sw
					&& mouseY >= sy && mouseY <= sy + rowH
					&& mouseY >= clipTop && mouseY <= clipBottom;

			int bg = selected ? state.rowBgSelected
					: (hovered && !locked ? state.rowBgHovered : state.rowBgNormal);
			gfx.fill(sx, sy, sx + sw, sy + rowH, bg);

			int bc = locked ? 0xFF333333 : (selected ? state.tabColor : 0xFF555555);
			gfx.fill(sx, sy,           sx + sw, sy + 1,     bc);
			gfx.fill(sx, sy + rowH - 1, sx + sw, sy + rowH, bc);
			gfx.fill(sx, sy,           sx + 1,  sy + rowH,  bc);
			gfx.fill(sx + sw - 1, sy, sx + sw,  sy + rowH,  bc);

			String tierLabel = state.tierLabel(type).getString();

			if (locked) {
				gfx.fill(sx + 1, sy + 1, sx + sw - 1, sy + rowH - 1, 0xBB000000);
				// Long stage names ("Enlightened") leave no room for the suffix; [X] already says locked.
				String lockedLabel = Component.translatable("screen.hemomancy.crafting_tab_view.locked_tier", tierLabel).getString();
				if (ctx.font().width(lockedLabel) > sw - 8) lockedLabel = "[X] " + tierLabel;
				gfx.drawString(ctx.font(), lockedLabel, sx + 4, sy + (rowH - 8) / 2, 0xFF444444, false);
			} else {
				int textCol = selected ? state.nameColor : 0xFF999999;
				gfx.drawString(ctx.font(),
						tierLabel + " (" + recipes.size() + ")",
						sx + 4, sy + (rowH - 8) / 2, textCol, false);
			}

			if (selected && !locked) {
				sy += rowH + 2;
				for (int j = 0; j < recipes.size(); j++) {
					CardinalRiteRecipe r = recipes.get(j);
					int recH = state.recipeRowHeight(r);
					boolean recSel = (j == state.selectedRiteIndexInTier);
					boolean recHov = mouseX >= sx + 4 && mouseX <= sx + sw - 4
							&& mouseY >= sy && mouseY <= sy + recH
							&& mouseY >= clipTop && mouseY <= clipBottom;
					boolean recLocked = isRiteLocked(state, r);

					int recBg = recSel ? state.rowBgSelected
							: (recHov ? state.rowBgHovered : 0x00000000);
					gfx.fill(sx + 2, sy, sx + sw - 2, sy + recH, recBg);
					if (recSel) gfx.fill(sx + 2, sy, sx + 3, sy + recH, state.tabColor);

					int recCol = recLocked ? 0xFF555555 : recSel ? state.nameColor : 0xFF888888;
					List<String> recLines = sidebarLines(ctx.font(), state, r);
					for (int line = 0; line < recLines.size(); line++) {
						String recName = recLines.get(line);
						int textY = sy + 4 + line * 10;
						if (r.isRankup() && !recLocked) {
							int pulse = rankupTextColor();
							int glowCol = withAlpha(pulse, 0x70);
							gfx.drawString(ctx.font(), recName, sx + 7, textY, glowCol, false);
							gfx.drawString(ctx.font(), recName, sx + 9, textY, glowCol, false);
							gfx.drawString(ctx.font(), recName, sx + 8, textY - 1, glowCol, false);
							gfx.drawString(ctx.font(), recName, sx + 8, textY + 1, glowCol, false);
							gfx.drawString(ctx.font(), recName, sx + 8, textY, pulse, false);
						} else {
							gfx.drawString(ctx.font(), recName, sx + 8, textY, recCol, false);
						}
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
			if (state.riteSidebarScroll > 0)
				gfx.drawCenteredString(ctx.font(), "\u25B2", sx + sw / 2, clipTop, 0xAAFFFFFF);
			if (state.riteSidebarScroll < contentH - visibleH)
				gfx.drawCenteredString(ctx.font(), "\u25BC", sx + sw / 2, clipBottom - 10, 0xAAFFFFFF);
		}
	}

	/** Width available to a rite name inside an expanded sidebar row. */
	private static int sidebarNameWidth() {
		return ProgressScreenContext.TIER_SIDEBAR_W - 8 - 16;
	}

	/**
	 * Wraps every rite name once against the live font so drawing, hit-testing and scroll
	 * height agree on which rows take two lines.
	 */
	public static void cacheSidebarLabels(net.minecraft.client.gui.Font font, RitesTabState state) {
		state.sidebarLabels.clear();
		for (CardinalRiteRecipe recipe : state.riteRecipes) {
			state.sidebarLabels.put(recipe.getId(), twoLines(font, RitesTabState.displayName(recipe), sidebarNameWidth()));
		}
	}

	private static List<String> sidebarLines(net.minecraft.client.gui.Font font, RitesTabState state,
			CardinalRiteRecipe recipe) {
		List<String> cached = state.sidebarLabels.get(recipe.getId());
		return cached != null ? cached
				: List.of(ScreenDrawUtils.truncateText(font, RitesTabState.displayName(recipe), sidebarNameWidth()));
	}

	static List<String> twoLines(net.minecraft.client.gui.Font font, String text, int width) {
		List<String> lines = ScreenDrawUtils.wrapText(font, text, width);
		if (lines.isEmpty()) return List.of(text);
		if (lines.size() <= 2) return List.copyOf(lines);
		String rest = String.join(" ", lines.subList(1, lines.size()));
		return List.of(lines.get(0), ScreenDrawUtils.truncateText(font, rest, width));
	}

	/** A rite inside an open stage can still wait on its own purity or clarity threshold. */
	private static boolean isRiteLocked(RitesTabState state, CardinalRiteRecipe recipe) {
		Minecraft minecraft = Minecraft.getInstance();
		return state.enableDegreeLock && minecraft.player != null
				&& !RecipeDegreeGates.playerMeets(minecraft.player, recipe);
	}

	public static void drawMapInspector(GuiGraphics gfx, ProgressScreenContext ctx, RitesTabState state,
			CardinalRiteRecipe rite, IchorianSigilDefinition sigil, CardinalRiteFloorDefinition floor,
			RecipeMapInspectorLayout layout, int mouseX, int mouseY, float partial) {
		gfx.pose().pushPose();
		gfx.pose().translate(0, 0, 500);
		RecipeMapInspectorView.drawChrome(gfx, ctx, layout, 0xFF0A0308, state.tabColor, mouseX, mouseY);
		if (!layout.expanded()) {
			gfx.pose().popPose();
			return;
		}

		RecipeMapInspectorLayout.IntRect preview = layout.previewContent();
		gfx.enableScissor(preview.left(), preview.top(), preview.right(), preview.bottom());
		if (sigil != null) {
			long elapsedTicks = Minecraft.getInstance().level == null ? 0L
					: Math.max(0L, Minecraft.getInstance().level.getGameTime() - state.ichorianSigilPreviewStartTick);
			boolean rendered = IchorianSigilPreviewRenderer.render(gfx, sigil,
					preview.left(), preview.top(), preview.width(), preview.height(),
					state.riteRotationAngle, elapsedTicks, partial);
			if (!rendered) gfx.drawCenteredString(ctx.font(), Component.translatable("screen.hemomancy.rites_tab_view.preview_unavailable"),
					preview.left() + preview.width() / 2, preview.top() + preview.height() / 2, 0xFF777777);
		} else if (rite != null) {
			drawModelForRite(gfx, state, rite, preview.left(), preview.top(), preview.width(), preview.height());
		} else if (floor != null) {
			drawModelForPattern(gfx, state, floor.pattern(), preview.left(), preview.top(),
					preview.width(), preview.height());
		}
		gfx.disableScissor();
		RecipeMapInspectorView.drawPreviewControls(gfx, ctx, layout,
				rite == null && floor == null ? 0 : state.riteMaxLayer, state.riteVisibleLayer,
				state.tabColor, mouseX, mouseY);

		RecipeMapInspectorLayout.IntRect info = layout.infoContent();
		state.inspectorHotspots.clear();
		if (sigil != null || rite != null || floor != null) {
			int x = info.left();
			int top = info.top() - state.riteInfoScroll;
			int w = info.width();
			drawDetails(gfx, ctx, state, d -> sigil != null ? sigilDetails(d, sigil, x, top, w)
							: rite != null ? riteDetails(d, state, rite, x, top, w) : floorDetails(d, floor, x, top, w),
					x, info.top(), w, info.bottom(),
					measureInspectorDetails(ctx.font(), state, rite, sigil, floor, w), layout.cornerIndent());
		}
		gfx.pose().popPose();
	}

	private static int drawIchorianDropdown(GuiGraphics gfx, ProgressScreenContext ctx,
			RitesTabState state, int x, int y, int width, int mouseX, int mouseY) {
		gfx.fill(x, y, x + width, y + 18, state.rowBgNormal);
		gfx.drawString(ctx.font(), Component.translatable("screen.hemomancy.rites_tab_view.ichorian_sigils",
						state.ichorianSigilsExpanded ? "▲" : "▼"),
				x + 3, y + 5, 0xFFE8B75A, false);
		y += 20;
		if (!state.ichorianSigilsExpanded) return y + 2;
		Minecraft minecraft = Minecraft.getInstance();
		var knowledge = minecraft.player == null ? null
				: HemoCapabilityAccess.getIchorianKnowledge(minecraft.player);
		List<IchorianSigilDefinition> definitions = sortedIchorianSigils();
		for (IchorianSigilDefinition sigil : definitions) {
			boolean known = knowledge != null && knowledge.isKnown(sigil.id());
			int partial = knowledge == null ? 0 : knowledge.discoveredNodeCount(sigil.id());
			if (!known && partial == 0) continue;
			boolean selected = known && sigil.id().equals(state.selectedIchorianSigilId);
			boolean hovered = known && mouseX >= x + 2 && mouseX <= x + width - 2
					&& mouseY >= y && mouseY <= y + IchorianSigilSidebarLayout.ROW_HEIGHT;
			int rowBackground = selected ? state.rowBgSelected
					: hovered ? state.rowBgHovered : 0x99100616;
			gfx.fill(x + 2, y, x + width - 2, y + 14, rowBackground);
			if (selected) {
				gfx.fill(x + 2, y, x + 3, y + 14, 0xFFE8B75A);
				gfx.fill(x + width - 3, y, x + width - 2, y + 14, 0xFFE8B75A);
			}
			int color = 0xFF000000 | sigil.color();
			gfx.fill(x + 4, y + 3, x + 10, y + 10, color);
			Component label = known
					? Component.translatable("screen.hemomancy.rites_tab_view.sigil_row", sigil.displayName(), sigil.bloodCostMl())
					: Component.translatable("screen.hemomancy.rites_tab_view.unknown_shape", partial, sigil.nodes().size());
			gfx.drawString(ctx.font(), label, x + 13, y + 3, known ? 0xFFE9D8AE : 0xFF9B879F, false);
			int pipX = x + 13;
			for (int i = 0; i < sigil.nodes().size() && pipX + i * 3 < x + width - 4; i++) {
				boolean seen = knowledge != null && knowledge.hasDiscoveredNode(sigil.id(), i);
				gfx.fill(pipX + i * 3, y + 12, pipX + i * 3 + 2, y + 13,
						seen ? color : 0xFF392D3B);
			}
			y += 16;
		}
		return y + 4;
	}

	private static int ichorianDropdownHeight(RitesTabState state) {
		if (!state.showIchorianSigils) return 0;
		if (!state.ichorianSigilsExpanded) return 22;
		Minecraft minecraft = Minecraft.getInstance();
		var knowledge = minecraft.player == null ? null
				: HemoCapabilityAccess.getIchorianKnowledge(minecraft.player);
		long visible = IchorianSigilRegistry.all().stream().filter(sigil ->
				knowledge != null && (knowledge.isKnown(sigil.id())
						|| knowledge.discoveredNodeCount(sigil.id()) > 0)).count();
		return 24 + (int) visible * 16;
	}

	private static List<IchorianSigilDefinition> sortedIchorianSigils() {
		return IchorianSigilRegistry.all().stream()
				.sorted(java.util.Comparator.comparingInt(IchorianSigilDefinition::tier)
						.thenComparing(definition -> definition.id().toString()))
				.toList();
	}

	public static ResourceLocation knownSigilUnder(ProgressScreenContext ctx, RitesTabState state,
			double mouseX, double mouseY) {
		if (!state.showIchorianSigils || !state.ichorianSigilsExpanded) return null;
		Minecraft minecraft = Minecraft.getInstance();
		var knowledge = minecraft.player == null ? null
				: HemoCapabilityAccess.getIchorianKnowledge(minecraft.player);
		if (knowledge == null) return null;
		List<IchorianSigilDefinition> listed = sortedIchorianSigils().stream()
				.filter(sigil -> knowledge.isKnown(sigil.id())
						|| knowledge.discoveredNodeCount(sigil.id()) > 0)
				.toList();
		int index = IchorianSigilSidebarLayout.rowIndexAt(mouseX, mouseY,
				ctx.guiLeft() + 4, ctx.guiTop() + 24,
				ProgressScreenContext.TIER_SIDEBAR_W - 8, true, listed.size());
		if (index < 0) return null;
		IchorianSigilDefinition sigil = listed.get(index);
		return knowledge.isKnown(sigil.id()) ? sigil.id() : null;
	}

	public static boolean isOverIchorianDropdown(ProgressScreenContext ctx, RitesTabState state,
			double mouseX, double mouseY) {
		if (!state.showIchorianSigils) return false;
		int x = ctx.guiLeft() + 4;
		int y = ctx.guiTop() + 24;
		int width = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + 18;
	}

	// ────────────────────────────────────────────────────────────
	//  3D model renderer
	// ────────────────────────────────────────────────────────────

	/**
	 * Renders the multiblock pattern as an isometric 3D preview.
	 * Also updates {@link RitesTabState#riteMaxLayer} from the structure bounds.
	 */
	public static void drawModel(GuiGraphics gfx, RitesTabState state,
								 ProgressScreenContext ctx,
								 int areaX, int areaY, int areaW, int areaH, float partial) {
		if (state.selectedRiteTier == null) return;
		List<CardinalRiteRecipe> tierRites =
				state.ritesByTier.getOrDefault(state.selectedRiteTier, List.of());
		if (state.selectedRiteIndexInTier >= tierRites.size()) return;
		CardinalRiteRecipe rite = tierRites.get(state.selectedRiteIndexInTier);
		drawModelForRite(gfx, state, rite, areaX, areaY, areaW, areaH);
	}

	static void drawModelForRite(GuiGraphics gfx, RitesTabState state,
										  CardinalRiteRecipe rite,
										  int areaX, int areaY, int areaW, int areaH) {
		long cycle = materialCycleIndex();
		List<BlockPosBlockPair> pairs = MnemonicBlueprintPattern.fromRite(rite).displayBlockPairs(cycle);
		drawModelForCells(gfx, state, pairs, areaX, areaY, areaW, areaH);
	}

	static void drawModelForPattern(GuiGraphics gfx, RitesTabState state, MultiblockPattern pattern,
			int areaX, int areaY, int areaW, int areaH) {
		if (pattern == null) return;
		drawModelForCells(gfx, state, pattern.getDisplayBlockPosBlockList(materialCycleIndex()),
				areaX, areaY, areaW, areaH);
	}

	private static void drawModelForCells(GuiGraphics gfx, RitesTabState state,
			List<BlockPosBlockPair> blockPairs, int areaX, int areaY, int areaW, int areaH) {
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

		state.riteMaxLayer = maxY - minY;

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
		pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(state.riteRotationAngle));

		float offX = -(minX + sizeX / 2f);
		float offY = -(minY + sizeY / 2f);
		float offZ = -(minZ + sizeZ / 2f);

		MultiBufferSource.BufferSource buf = Minecraft.getInstance().renderBuffers().bufferSource();

		for (BlockPosBlockPair pair : blockPairs) {
			Block block = pair.getBlock();
			if (block == null || block == Blocks.AIR) continue;
			BlockPos pos = pair.getPos();
			int relY = pos.getY() - minY;
			if (state.riteVisibleLayer >= 0 && relY > state.riteVisibleLayer) continue;

			pose.pushPose();
			pose.translate(pos.getX() + offX, pos.getY() + offY, pos.getZ() + offZ);
			if (isSurfaceDecorationBlock(block)) {
				pose.translate(0.0D, SURFACE_DECORATION_Y_OFFSET, 0.0D);
			}
			boolean dimmed = state.riteVisibleLayer >= 0 && relY < state.riteVisibleLayer;
			try {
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
		pose.popPose();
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

	private static ItemStack materialStackFor(Block block) {
		if (block == BlockInit.engram_block.get()) {
			return new ItemStack(ItemInit.engram_stamp.get());
		}
		return new ItemStack(block);
	}

	private static long materialCycleIndex() {
		return System.currentTimeMillis() / MATERIAL_CYCLE_MILLIS;
	}

	private static String materialLabelFor(MultiblockPatternKey key, ItemStack currentStack) {
		if (key.isTag()) {
			return key.displayLabel() + " (" + currentStack.getHoverName().getString() + ")";
		}
		return currentStack.getHoverName().getString();
	}

	static record OfferingDisplayEntry(Ingredient ingredient, int count) {
		ItemStack stack(long cycleIndex) {
			ItemStack[] accepted = ingredient.getItems();
			if (accepted.length == 0) return ItemStack.EMPTY;
			ItemStack stack = accepted[Math.floorMod(cycleIndex, accepted.length)].copy();
			stack.setCount(1);
			return stack;
		}
	}

	static List<OfferingDisplayEntry> offeringDisplayEntries(
			List<CardinalRiteRecipe.BrazierRequirement> requirements) {
		List<OfferingDisplayEntry> entries = new ArrayList<>();
		for (CardinalRiteRecipe.BrazierRequirement requirement : requirements) {
			entries.add(new OfferingDisplayEntry(requirement.ingredient(), requirement.count()));
		}
		return List.copyOf(entries);
	}

	public static void drawInfoPanel(GuiGraphics gfx, ProgressScreenContext ctx,
									 RitesTabState state, CardinalRiteRecipe rite,
									 int panelX, int panelY, int panelW,
									 int mouseX, int mouseY) {
		drawInfoPanel(gfx, ctx, state, rite, panelX, panelY, panelW, ctx.guiTop() + ctx.guiHeight() - 8, mouseX, mouseY);
	}

	/** Draws the rite's details in a column, clipped to {@code clipBottom} and scrolled by the state. */
	public static void drawInfoPanel(GuiGraphics gfx, ProgressScreenContext ctx,
									 RitesTabState state, CardinalRiteRecipe rite,
									 int panelX, int panelY, int panelW, int clipBottom,
									 int mouseX, int mouseY) {
		drawDetails(gfx, ctx, state, d -> riteDetails(d, state, rite, panelX,
				panelY - state.riteInfoScroll, panelW), panelX, panelY, panelW, clipBottom,
				measureInfoPanelHeight(ctx.font(), ctx.playerDegree(), rite, panelW, state.enableDegreeLock), 0);
	}

	/** Measures the total (un-clipped) height of the rite info panel. */
	public static int measureInfoPanelHeight(net.minecraft.client.gui.Font font,
											  int playerDegree,
											  CardinalRiteRecipe rite, int panelW,
											  boolean enableDegreeLock) {
		RitesTabState probe = new RitesTabState();
		probe.enableDegreeLock = enableDegreeLock;
		return riteDetails(InspectorDetails.measuring(font), probe, rite, 0, 0, panelW);
	}

	/** Height the inspector's details need for whichever of rite, sigil or floor is shown. */
	public static int measureInspectorDetails(net.minecraft.client.gui.Font font, RitesTabState state,
			CardinalRiteRecipe rite, IchorianSigilDefinition sigil, CardinalRiteFloorDefinition floor, int width) {
		InspectorDetails d = InspectorDetails.measuring(font).cornerIndent(RecipeMapInspectorLayout.TITLE_INDENT, RecipeMapInspectorLayout.CORNER_CLEARANCE);
		if (sigil != null) return sigilDetails(d, sigil, 0, 0, width);
		if (rite != null) return riteDetails(d, state, rite, 0, 0, width);
		if (floor != null) return floorDetails(d, floor, 0, 0, width);
		return 0;
	}

	/** Names the slot under the pointer, if any. */
	public static void renderInspectorTooltip(GuiGraphics gfx, ProgressScreenContext ctx,
			RitesTabState state, int mouseX, int mouseY) {
		InspectorDetails.renderTooltip(gfx, ctx.font(), state.inspectorHotspots, mouseX, mouseY);
	}

	private static void drawDetails(GuiGraphics gfx, ProgressScreenContext ctx, RitesTabState state,
			java.util.function.ToIntFunction<InspectorDetails> pass, int x, int top, int w, int clipBottom, int totalH,
			int titleIndent) {
		int maxScroll = Math.max(0, totalH - (clipBottom - top));
		if (state.riteInfoScroll > maxScroll) state.riteInfoScroll = maxScroll;
		state.inspectorHotspots.clear();
		gfx.enableScissor(x - 2, top, x + w + 2, clipBottom);
		pass.applyAsInt(InspectorDetails.drawing(gfx, ctx.font(), state.inspectorHotspots, state.separatorColor,
				top, clipBottom).cornerIndent(titleIndent, top + RecipeMapInspectorLayout.CORNER_CLEARANCE));
		gfx.disableScissor();
		RecipeMapInspectorView.drawScrollbar(gfx, x + w + 4, top, clipBottom,
				state.riteInfoScroll, maxScroll, totalH, state.tabColor);
	}

	private static int floorDetails(InspectorDetails d, CardinalRiteFloorDefinition floor, int x, int top, int w) {
		Component tier = CardinalRiteFloorDefinition.tierName(floor.tier());
		Component style = CardinalRiteFloorDefinition.styleName(floor.style());
		int y = d.title(HemoText.translatable("screen.hemomancy.rites_tab_view.floor", tier, style)
				.withStyle(text -> text.withBold(true)), x, top, w, 0xFFE8B75A);
		y = d.rule(x, y, w);
		y = d.lines(Component.translatable("screen.hemomancy.rites_tab_view.focused_construction_view_of_this_ritual"),
				x, y, w, 0xFFBBBBBB);
		y += 4;
		int cube = 2 * floor.half() + 1;
		y = d.pairs(List.of(Component.translatable("screen.hemomancy.rites_tab_view.style", style),
				Component.translatable("screen.hemomancy.rites_tab_view.rite_form", tier),
				Component.translatable("screen.hemomancy.rites_tab_view.floor_size",
						floor.tier().getSize(), floor.tier().getSize()),
				Component.translatable("screen.hemomancy.rites_tab_view.footprint_radius",
						String.format(java.util.Locale.ROOT, "%.1f", floor.footprintRadius())),
				Component.translatable("screen.hemomancy.rites_tab_view.braziers_count_in", cube, cube, cube)), x, y, w, 0xFF999999);
		return y - top;
	}

	private static int sigilDetails(InspectorDetails d, IchorianSigilDefinition sigil, int x, int top, int w) {
		int y = d.title(sigil.displayName().withStyle(style -> style.withBold(true)), x, top, w, 0xFFE8B75A);
		y = d.rule(x, y, w);
		y = d.lines(sigil.displayPurpose(), x, y, w, 0xFFBBBBBB);
		y += 4;
		y = d.pairs(List.of(
				Component.translatable("screen.hemomancy.rites_tab_view.kind", Component.translatable(switch (sigil.kind()) {
					case SUPPORT -> "ichorian_sigil_kind.hemomancy.support";
					case RESPONSE -> "ichorian_sigil_kind.hemomancy.response";
				})),
				Component.translatable("screen.hemomancy.rites_tab_view.sigil_tier", sigil.tier()),
				Component.translatable("screen.hemomancy.rites_tab_view.stability", sigil.stability()),
				Component.translatable("screen.hemomancy.rites_tab_view.capacity", sigil.capacityMl()),
				Component.translatable("screen.hemomancy.rites_tab_view.inscription_cost", sigil.bloodCostMl())), x, y, w, 0xFF999999);
		return y - top;
	}

	/**
	 * The rite's details: name, floor, description, its numbers, then the medium and result as one labelled
	 * row of slots and the offerings and materials as slot grids with counts.
	 */
	/** "Degree 6" rather than "Degree 6 - Sanctified of the Bloodline Covenant": the number is what the pane needs. */
	private static MutableComponent shortRequirement(MutableComponent label) {
		if (label.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents named
				&& named.getKey().equals("message.hemomancy.recipe_degree_gates.degree_named")
				&& named.getArgs().length > 0) {
			return Component.translatable("message.hemomancy.recipe_degree_gates.degree", named.getArgs()[0]);
		}
		return label;
	}

	private static int riteDetails(InspectorDetails d, RitesTabState state, CardinalRiteRecipe rite,
			int x, int top, int w) {
		String name = rite.displayName().getString();
		if (name == null || name.isEmpty()) {
			String p = rite.getId().getPath();
			if (p.contains("/")) p = p.substring(p.lastIndexOf('/') + 1);
			name = HLTextUtils.toProperCase(p.replace("_", " "));
		}
		int y = d.title(Component.literal(name).withStyle(s -> s.withColor(state.nameColor & 0xFFFFFF).withBold(true)),
				x, top, w, 0xFFFFFFFF);
		if (rite.hasLayeredStation()) {
			Component floor = CardinalRiteFloorRegistry.get(rite.getFloorId())
					.<Component>map(CardinalRiteFloorDefinition::styleAndTier)
					.orElseGet(() -> Component.literal(HLTextUtils.toProperCase(rite.getFloorId().getPath().replace('_', ' '))));
			y = d.lines(Component.translatable("screen.hemomancy.rites_tab_view.minimum_floor",
					HemoText.translatable("screen.hemomancy.rites_tab_view.higher_same_style_tiers_valid", floor)
							.withStyle(s -> s.withColor(0xBB7777))).withStyle(s -> s.withColor(0x888888)), x, y, w, 0xFFFFFFFF);
			if (rite.getRequiredStructure() != null) {
				String structure = rite.shouldConsumeRequiredStructure() ? "screen.hemomancy.rites_tab_view.consumed_on_success"
						: "screen.hemomancy.rites_tab_view.reusable";
				y = d.lines(Component.translatable("screen.hemomancy.rites_tab_view.upper_structure",
						Component.translatable(structure).withStyle(s -> s.withColor(0xAAAAAA)))
						.withStyle(s -> s.withColor(0x888888)), x, y, w, 0xFFFFFFFF);
			}
		}
		y = d.rule(x, y, w);

		String desc = rite.displayDescription().getString();
		if (desc != null && !desc.isEmpty()) {
			y = d.lines(Component.literal(desc).withStyle(s -> s.withColor(0x999999).withItalic(true)), x, y, w, 0xFFFFFFFF);
			y += 4;
		}

		CardinalRiteType type = rite.getRiteType();
		List<Component> stats = new ArrayList<>();
		stats.add(Component.translatable("screen.hemomancy.rites_tab_view.rite_form",
				CardinalRiteFloorDefinition.tierWithSize(type).withStyle(s -> s.withColor(state.tabColor & 0xFFFFFF)))
				.withStyle(s -> s.withColor(0x888888)));
		MutableComponent bloodLabel = rite.hasInteractiveCeremony() && rite.getBloodCost() == 0.0D
				? Component.translatable("screen.hemomancy.rites_tab_view.none")
				: Component.translatable("screen.hemomancy.rites_tab_view.ml", (int) rite.getBloodCost());
		stats.add(Component.translatable("screen.hemomancy.rites_tab_view.upfront_blood",
				bloodLabel.withStyle(s -> s.withColor(0xCC5555))).withStyle(s -> s.withColor(0x888888)));
		if (state.enableDegreeLock && RecipeDegreeGates.getRequiredDegree(rite) > 0) {
			MutableComponent degName = shortRequirement(RecipeDegreeGates.requirementLabel(rite));
			boolean meets = Minecraft.getInstance().player != null
					&& RecipeDegreeGates.playerMeets(Minecraft.getInstance().player, rite);
			int degColor = meets ? 0x88CC88 : 0xCC4444;
			stats.add(Component.translatable("screen.hemomancy.rites_tab_view.requires",
					degName.withStyle(s -> s.withColor(degColor))).withStyle(s -> s.withColor(0x888888)));
		}
		float seconds = (rite.hasInteractiveCeremony()
				? rite.getCeremony().targetDurationTicks()
				: type.getCastingDurationTicks()) / 20f;
		stats.add(Component.translatable("screen.hemomancy.rites_tab_view.cast_time",
				HemoText.translatable("screen.hemomancy.rites_tab_view.seconds", String.format("%.1f", seconds))
						.withStyle(s -> s.withColor(0xAAAA88))).withStyle(s -> s.withColor(0x888888)));
		y = d.pairs(stats, x, y, w, 0xFFFFFFFF);
		y += 3;

		if (rite.isPuppeteerTrial()) {
			String summon = rite.getPuppeteerTrial().summonName();
			y = d.lines(Component.translatable("screen.hemomancy.rites_tab_view.victory_binding",
					Component.translatableWithFallback("entity.hemomancy." + summon,
									HLTextUtils.toProperCase(summon.replace('_', ' ')))
							.withStyle(s -> s.withColor(0xFFAAAA))).withStyle(s -> s.withColor(0x888888)), x, y, w, 0xFFFFFFFF);
			y = d.lines(Component.translatable("screen.hemomancy.rites_tab_view.defeat_the_manifested_puppet"),
					x, y, w, 0xFFAAAAAA);
			y += 3;
		}

		// Medium, an arrow to the result, then the offerings and materials, side by side while there is room.
		List<InspectorDetails.Group> groups = new ArrayList<>();
		long cycleIndex = materialCycleIndex();
		if (rite.hasMedium()) {
			ItemStack[] media = rite.getMedium().getItems();
			ItemStack medium = media.length == 0 ? ItemStack.EMPTY : media[(int) (cycleIndex % media.length)];
			if (!medium.isEmpty()) {
				groups.add(new InspectorDetails.Group(Component.translatable(rite.shouldConsumeMediumOnSuccess()
						? "screen.hemomancy.rites_tab_view.slot_medium"
						: "screen.hemomancy.rites_tab_view.slot_kept_medium"), List.of(InspectorDetails.Slot.of(medium)), null));
			}
		}
		ItemStack result = rite.getResult();
		if (result != null && !result.isEmpty()) {
			groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.rites_tab_view.slot_result"),
					List.of(InspectorDetails.Slot.of(result)), groups.isEmpty() ? null : "→"));
		}
		List<InspectorDetails.Slot> offerings = new ArrayList<>();
		for (OfferingDisplayEntry offering : offeringDisplayEntries(rite.getBrazierSignature())) {
			ItemStack stack = offering.stack(cycleIndex);
			if (!stack.isEmpty()) offerings.add(new InspectorDetails.Slot(stack, offering.count(), stack.getHoverName()));
		}
		groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.rites_tab_view.slot_offerings"),
				offerings, null));
		List<InspectorDetails.Slot> materials = new ArrayList<>();
		for (MnemonicBlueprintPattern.MaterialCount material : MnemonicBlueprintPattern.fromRite(rite).materialCounts(false)) {
			MultiblockPatternKey key = material.key();
			Block block = key.displayBlock(cycleIndex);
			if (block == null || block == Blocks.AIR) continue;
			ItemStack bs = materialStackFor(block);
			if (!bs.isEmpty()) materials.add(new InspectorDetails.Slot(bs, material.count(),
					Component.literal(materialLabelFor(key, bs))));
		}
		groups.add(new InspectorDetails.Group(Component.translatable("screen.hemomancy.rites_tab_view.slot_materials"),
				materials, null));
		y = d.groups(groups, x, y, w);
		return y - top;
	}

	// ────────────────────────────────────────────────────────────
	//  Hit testing
	// ────────────────────────────────────────────────────────────

	/** Returns the required degree clicked in the sidebar, or {@code null}. */
	public static Integer tierUnder(ProgressScreenContext ctx,
											  RitesTabState state, double mx, double my) {
		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24 + ichorianDropdownHeight(state) + 14 + 4;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;
		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		if (my < clipTop || my > clipBottom) return null;
		sy -= state.riteSidebarScroll;

		for (int type : RecipeDegreeGates.LEVELS) {
			boolean selected = (state.selectedRiteTier != null && type == state.selectedRiteTier);
			List<CardinalRiteRecipe> recipes =
					state.ritesByTier.getOrDefault(type, List.of());
			if (state.hideEmptyTiers && recipes.isEmpty()) continue;
			if (mx >= sx && mx <= sx + sw && my >= sy && my <= sy + rowH
					&& my >= clipTop && my <= clipBottom) return type;
			if (selected) sy += rowH + 2 + state.expandedRowsHeight(recipes);
			sy += rowH + 2;
		}
		return null;
	}

	/** Returns the recipe index clicked within the selected tier, or {@code -1}. */
	public static int recipeUnder(ProgressScreenContext ctx,
								   RitesTabState state, double mx, double my) {
		if (state.selectedRiteTier == null) return -1;
		List<CardinalRiteRecipe> recipes =
				state.ritesByTier.getOrDefault(state.selectedRiteTier, List.of());
		if (recipes.isEmpty()) return -1;

		int sx  = ctx.guiLeft() + 4;
		int sy  = ctx.guiTop()  + 24 + ichorianDropdownHeight(state) + 14 + 4;
		int sw  = ProgressScreenContext.TIER_SIDEBAR_W - 8;
		int rowH = 22;
		int clipTop    = sy;
		int clipBottom = ctx.guiTop() + ctx.guiHeight() - 4;
		if (my < clipTop || my > clipBottom) return -1;
		sy -= state.riteSidebarScroll;

		for (int type : RecipeDegreeGates.LEVELS) {
			boolean selected = (state.selectedRiteTier != null && type == state.selectedRiteTier);
			List<CardinalRiteRecipe> tierRecipes =
					state.ritesByTier.getOrDefault(type, List.of());
			if (state.hideEmptyTiers && tierRecipes.isEmpty()) continue;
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
											   RitesTabState state, double mx, double my) {
		if (state.selectedIchorianSigilId != null || state.riteMaxLayer <= 0) return false;
		int cy = ctx.layerBtnCenterY();
		return ScreenDrawUtils.isOverLayerButton(mx, my,
				ctx.layerBtnX(), cy - LAYER_BTN_SIZE - 14);
	}

	/** Returns {@code true} if the mouse is over the layer-down button. */
	public static boolean isOverLayerDownButton(ProgressScreenContext ctx,
												 RitesTabState state, double mx, double my) {
		if (state.selectedIchorianSigilId != null || state.riteMaxLayer <= 0) return false;
		int cy = ctx.layerBtnCenterY();
		return ScreenDrawUtils.isOverLayerButton(mx, my,
				ctx.layerBtnX(), cy + 14);
	}
}
