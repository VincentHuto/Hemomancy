package com.vincenthuto.hemomancy.client.screen.skilltree.shared;

import net.minecraft.util.Mth;

/**
 * Where the recipe-map inspector sits: the panel at the right of the map, the details at its top and the
 * structure preview under them, filling whatever height the details leave.
 */
public record RecipeMapInspectorLayout(IntRect mapViewport, IntRect panel, IntRect preview,
		IntRect info, boolean overlay, boolean expanded) {
	private static final int GAP = 8;
	private static final int COLLAPSED_WIDTH = 18;
	private static final int TAB_CLEARANCE = 20;
	/** Room kept clear of the book's frame: the screen clips its tabs 2px inside it. */
	private static final int EDGE = 3;
	/** Map left visible beside the widest overlay panel, so the map still shows what was picked. */
	private static final int OVERLAY_MAP_STRIP = 40;
	private static final int OVERLAY_MAX_WIDTH = 440;
	/** The least preview kept under the details; the structure scales (and zooms) to whatever it gets. */
	public static final int MIN_PREVIEW = 40;
	/** How far the details' title starts right of the column, clear of the collapse tab in the corner. */
	public static final int TITLE_INDENT = 12;
	private static final int TOGGLE_HEIGHT = 20;
	/** Height below the details' top that the collapse tab covers: text starting above it is indented. */
	public static final int CORNER_CLEARANCE = 14;
	private static final int LAYER_BUTTON = 16;
	private static final int LAYER_LABEL_WIDTH = 28;
	private static final int PREVIEW_LEFT_INSET = 8;
	private static final int PREVIEW_TOP_INSET = 3;
	private static final int PREVIEW_RIGHT_INSET = 6;
	private static final int PREVIEW_BOTTOM_INSET = 4;
	private static final int INFO_LEFT_INSET = 10;
	private static final int INFO_TOP_INSET = 6;
	private static final int INFO_RIGHT_INSET = 14;
	private static final int INFO_BOTTOM_INSET = 4;

	public static RecipeMapInspectorLayout calculate(int left, int top, int width, int height, boolean expanded) {
		int panelTop = top + TAB_CLEARANCE;
		int panelHeight = Math.max(1, height - TAB_CLEARANCE - EDGE);
		if (!expanded) {
			IntRect panel = new IntRect(left + width - EDGE - COLLAPSED_WIDTH, panelTop, COLLAPSED_WIDTH, panelHeight);
			return new RecipeMapInspectorLayout(new IntRect(left, top, width - COLLAPSED_WIDTH - GAP, height),
					panel, panel, new IntRect(panel.left(), panel.bottom(), panel.width(), 0), false, false);
		}
		boolean overlay = width < 700;
		int panelWidth = expandedPanelWidth(width);
		int mapWidth = overlay ? width : width - panelWidth - GAP;
		IntRect mapViewport = new IntRect(left, top, mapWidth, height);
		IntRect panel = new IntRect(left + width - EDGE - panelWidth, panelTop, panelWidth, panelHeight);
		int infoHeight = panelHeight - Mth.clamp((int) Math.floor(panelHeight * 0.42), MIN_PREVIEW, 240);
		return split(mapViewport, panel, infoHeight, overlay);
	}

	private static RecipeMapInspectorLayout split(IntRect mapViewport, IntRect panel, int infoHeight, boolean overlay) {
		int h = Mth.clamp(infoHeight, 1, Math.max(1, panel.height() - MIN_PREVIEW));
		IntRect info = new IntRect(panel.left(), panel.top(), panel.width(), h);
		IntRect preview = new IntRect(panel.left(), panel.top() + h, panel.width(), panel.height() - h);
		return new RecipeMapInspectorLayout(mapViewport, panel, preview, info, overlay, true);
	}

	public static int expandedPanelWidth(int width) {
		return width < 700 ? Math.min(240, Math.max(160, width - 48))
				: Mth.clamp((int) Math.floor(width * 0.26), 210, 280);
	}

	/** The widest this panel may grow to make its details fit: only an overlay panel grows, over the map. */
	public int maxPanelWidth() {
		if (!expanded || !overlay) return panel.width();
		return Math.max(panel.width(), Math.min(OVERLAY_MAX_WIDTH, mapViewport.width() - OVERLAY_MAP_STRIP));
	}

	/**
	 * The panel {@code width} wide (an overlay grows leftward over the map; a docked panel keeps its width),
	 * its details {@code infoContentHeight} tall and the preview taking the rest, never less than
	 * {@link #MIN_PREVIEW}.
	 */
	public RecipeMapInspectorLayout resized(int width, int infoContentHeight) {
		if (!expanded) return this;
		int w = overlay ? Mth.clamp(width, panel.width(), maxPanelWidth()) : panel.width();
		IntRect newPanel = new IntRect(panel.right() - w, panel.top(), w, panel.height());
		return split(mapViewport, newPanel, infoContentHeight + INFO_TOP_INSET + INFO_BOTTOM_INSET, overlay);
	}

	/** Whether details {@code infoContentHeight} tall fit over the least preview. */
	public boolean fits(int infoContentHeight) {
		return infoContentHeight + INFO_TOP_INSET + INFO_BOTTOM_INSET + MIN_PREVIEW <= panel.height();
	}

	/** Width of the details column for a panel this wide. */
	public static int infoContentWidth(int panelWidth) {
		return Math.max(1, panelWidth - INFO_LEFT_INSET - INFO_RIGHT_INSET);
	}

	/** How far text beside the collapse tab is indented. */
	public int cornerIndent() {
		return TITLE_INDENT;
	}

	/**
	 * The scale that fits a structure of these block sizes in an area, turned to any yaw under the preview's
	 * 30 degree pitch, times the viewer's {@code zoom}: wide flat floors fill a short strip instead of
	 * shrinking to its height.
	 */
	public static float previewScale(int areaW, int areaH, float sizeX, float sizeY, float sizeZ, float zoom) {
		float across = (float) Math.sqrt(sizeX * sizeX + sizeZ * sizeZ);
		float tall = sizeY * 0.866F + across * 0.5F;
		float fit = Math.min(areaW * 0.92F / Math.max(1F, across), areaH * 0.92F / Math.max(1F, tall));
		return fit * zoom;
	}

	/** The layer "up" button in the preview's bottom-right corner. */
	public IntRect layerUpButton() {
		IntRect c = previewContent();
		return new IntRect(c.right() - LAYER_BUTTON * 2 - LAYER_LABEL_WIDTH, c.bottom() - LAYER_BUTTON,
				LAYER_BUTTON, LAYER_BUTTON);
	}

	/** The layer "down" button, at the preview's bottom-right corner. */
	public IntRect layerDownButton() {
		IntRect c = previewContent();
		return new IntRect(c.right() - LAYER_BUTTON, c.bottom() - LAYER_BUTTON, LAYER_BUTTON, LAYER_BUTTON);
	}

	/** Centre of the layer label between the two buttons. */
	public int layerLabelX() {
		return previewContent().right() - LAYER_BUTTON - LAYER_LABEL_WIDTH / 2;
	}

	public IntRect previewContent() {
		return preview.inset(PREVIEW_LEFT_INSET, PREVIEW_TOP_INSET, PREVIEW_RIGHT_INSET, PREVIEW_BOTTOM_INSET);
	}

	/** The details column at the top of the panel, with a right gutter for its scrollbar. */
	public IntRect infoContent() {
		return info.inset(INFO_LEFT_INSET, INFO_TOP_INSET, INFO_RIGHT_INSET, INFO_BOTTOM_INSET);
	}

	public boolean isOverToggle(double mouseX, double mouseY) {
		return panel.width() > 0 && mouseX >= panel.left() && mouseX < panel.left() + COLLAPSED_WIDTH
				&& mouseY >= panel.top() && mouseY < panel.top() + TOGGLE_HEIGHT;
	}

	public int layerButtonAt(double mouseX, double mouseY, int maxLayer) {
		if (!expanded || maxLayer <= 0) return 0;
		if (layerUpButton().contains(mouseX, mouseY)) return 1;
		if (layerDownButton().contains(mouseX, mouseY)) return -1;
		return 0;
	}

	public record IntRect(int left, int top, int width, int height) {
		public int right() { return left + width; }
		public int bottom() { return top + height; }
		public boolean contains(double x, double y) {
			return x >= left && x < right() && y >= top && y < bottom();
		}
		public IntRect inset(int leftInset, int topInset, int rightInset, int bottomInset) {
			return new IntRect(left + leftInset, top + topInset,
					Math.max(1, width - leftInset - rightInset),
					Math.max(1, height - topInset - bottomInset));
		}
	}
}
