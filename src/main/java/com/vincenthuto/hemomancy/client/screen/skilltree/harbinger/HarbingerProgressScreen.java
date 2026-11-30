package com.vincenthuto.hemomancy.client.screen.skilltree.harbinger;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.MaterialsTabController;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.RitesAndCraftsTabController;
import com.vincenthuto.hemomancy.client.screen.skilltree.shared.SkillsTabController;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.*;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class HarbingerProgressScreen extends Screen {

    // ── Tabs ──
    private enum Tab {
        SKILLS("screen.hemomancy.harbinger_progress.tab.skills", 0xFFCC3333, 0, false),
        TEMPERS("screen.hemomancy.harbinger_progress.tab.tempers", 0xFFCC8833, 3, false),
        RITES("screen.hemomancy.harbinger_progress.tab.rites", 0xFF8844CC, 0, false),
        MATERIALS("screen.hemomancy.harbinger_progress.tab.materials", 0xFFCC6644, 0, false),
        SUMMONS("screen.hemomancy.harbinger_progress.tab.summons", 0xFFBB3355, 2, true),
        BESTIARY("screen.hemomancy.harbinger_progress.tab.bestiary", 0xFF77AA66, 2, true);

        final String labelKey;
        final int color;
        final int requiredDegree;
        final boolean bottomRight;
        Tab(String labelKey, int color, int requiredDegree, boolean bottomRight) {
            this.labelKey = labelKey;
            this.color = color;
            this.requiredDegree = requiredDegree;
            this.bottomRight = bottomRight;
        }

        Component label() {
            return Component.translatable(labelKey);
        }

        boolean visibleAtDegree(int degree, boolean puppetry) {
            return degree >= requiredDegree && (this != SUMMONS || puppetry);
        }
    }

    private Tab activeTab = Tab.SKILLS;
    private static final int TAB_HEIGHT = 16;
    private static final int TAB_PAD = 4;
    private static final int HOME_BTN_SIZE = 16;
    private static final int HOME_BTN_PAD  = 4;
	private static final int ZOOM_LABEL_GAP = 5;
    private static final float SCREEN_CHROME_Z = 200.0F;

    private int guiLeft, guiTop, guiWidth, guiHeight;
    private boolean isDragging;
    private PanZoomState view;

	private final ProgressTabRegistry<Tab> tabs = new ProgressTabRegistry<>(Tab.class, this::createController);
	private final PanZoomState fallbackView = new PanZoomState();

    private final VeinBackgroundRenderer  veinBg        = new VeinBackgroundRenderer();

    private int playerDegree = 0;
    /** The Puppeteering tab stays hidden until the player knows a summon. */
    private boolean puppetry;
    private final int focusedSkillId;
	private boolean focusedSkillPending;

    public HarbingerProgressScreen() {
        this(-1);
    }

    private HarbingerProgressScreen(int focusedSkillId) {
        super(Component.translatable("screen.hemomancy.skill_tree"));
        this.focusedSkillId = focusedSkillId;
    }

    public static void openScreen() {
        Minecraft.getInstance().setScreen(new HarbingerProgressScreen());
    }

    public static void openScreen(int skillId) {
        Minecraft.getInstance().setScreen(new HarbingerProgressScreen(skillId));
    }

    private IProgressTab activeController() {
        return activeController(activeTab);
    }

    private IProgressTab activeController(Tab tab) {
		ProgressScreenContext ctx = makeContext();
		IProgressTab controller = tabs.activate(tab, ctx);
		if (tab == Tab.SKILLS && focusedSkillPending && controller instanceof SkillsTabController skills) {
			skills.focusSkill(focusedSkillId, ctx);
			focusedSkillPending = false;
		}
		return controller;
	}

	private IProgressTab createController(Tab tab) {
        return switch (tab) {
			case SKILLS -> new SkillsTabController();
			case TEMPERS -> new ManipulationsTabController();
			case RITES -> new RitesAndCraftsTabController();
			case SUMMONS -> new SummonsTabController();
			case MATERIALS -> new MaterialsTabController();
			case BESTIARY -> new BestiaryTabController();
        };
    }

    @Override
    protected void init() {
        super.init();
        RecipeLookup.clearCache();
        int margin = 16;
        guiLeft = margin; guiTop = margin;
        guiWidth = width - margin * 2;
        guiHeight = height - margin * 2;
        clearWidgets();

        if (Minecraft.getInstance().player != null) {
            playerDegree = HemoCapabilityAccess.getInitiatoryDegree(Minecraft.getInstance().player).getDegreeNumber();
            puppetry = !HemoCapabilityAccess.getKnownSummons(Minecraft.getInstance().player).getKnownSummonNames().isEmpty();
        }
        if (!activeTab.visibleAtDegree(playerDegree, puppetry)) {
            activeTab = firstVisibleTab(playerDegree, puppetry);
        }

		tabs.invalidateInitializations();
		focusedSkillPending = focusedSkillId >= 0;
		activeController(activeTab);
        view = viewForTab(activeTab);
    }

    private PanZoomState viewForTab(Tab tab) {
        PanZoomState ps = activeController(tab).getPanZoomState();
		return ps != null ? ps : (view != null ? view : fallbackView);
    }

    private void switchTab(Tab tab) {
        if (tab == activeTab) return;
        if (!tab.visibleAtDegree(playerDegree, puppetry)) return;
        if (view != null && activeController(activeTab).getPanZoomState() != null) {
            view.clamp(contentWForTab(activeTab), contentHForTab(activeTab),
                    activeController(activeTab).getNavigationViewportWidth(makeContext()), guiHeight);
        }
        activeTab = tab;
		IProgressTab controller = activeController(tab);
		PanZoomState ps = controller.getPanZoomState();
        if (ps != null) view = ps;
    }

    private int contentWForTab(Tab tab) {
        return activeController(tab).getContentW();
    }

    private int contentHForTab(Tab tab) {
        return activeController(tab).getContentH();
    }

    private boolean insideGui(double mx, double my) {
        return mx >= guiLeft && mx < guiLeft + guiWidth
            && my >= guiTop  && my < guiTop  + guiHeight;
    }

    private ProgressScreenContext makeContext() {
        return new ProgressScreenContext(font, guiLeft, guiTop, guiWidth, guiHeight, playerDegree);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int btn) {
		if (btn == 1 && hasShiftDown() && insideGui(mx, my)
				&& activeController().mouseClicked(makeContext(), mx, my, btn)) return true;
        if (btn == 0) {
            PanZoomState activeView = activeController().getPanZoomState();
            if (activeView != null && isOverHomeButton(mx, my)) {
                view = activeView;
                activeController().resetView(makeContext());
                return true;
            }
            Tab clicked = tabUnder(mx, my);
            if (clicked != null) { switchTab(clicked); return true; }

            if (insideGui(mx, my)) {
                if (activeController().mouseClicked(makeContext(), mx, my, btn)) return true;
                if (activeController().getPanZoomState() != null) isDragging = true;
                return true;
            }
        }
        return super.mouseClicked(mx, my, btn);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int btn) {
        if (btn == 0) {
            isDragging = false;
            activeController().mouseReleased(makeContext(), mx, my, btn);
        }
        return super.mouseReleased(mx, my, btn);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int btn, double dx, double dy) {
        if (activeController().mouseDragged(makeContext(), mx, my, btn, dx, dy)) return true;
        if (isDragging && btn == 0 && view != null) {
            view.applyDrag(dx, dy);
            view.clamp(contentWForTab(activeTab), contentHForTab(activeTab),
                    activeController().getNavigationViewportWidth(makeContext()), guiHeight);
            return true;
        }
        return super.mouseDragged(mx, my, btn, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        ProgressScreenContext ctx = makeContext();

            if (activeController().mouseScrolled(ctx, mx, my, scrollY)) return true;

        if (view != null) {
                  view.applyScroll(guiLeft, guiTop, mx, my, scrollY);
            view.clamp(contentWForTab(activeTab), contentHForTab(activeTab),
                    activeController().getNavigationViewportWidth(ctx), guiHeight);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (activeController().keyPressed(makeContext(), keyCode, scanCode, modifiers)) return true;
        if (ProgressDetailKeyHandler.handle(keyCode, activeController()::closeDetails)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (activeController().charTyped(makeContext(), codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partial) {
            // Do NOT call renderBackground() — it applies blur. This is not a pause screen.
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        ProgressScreenContext ctx = makeContext();
		IProgressTab active = activeController();
		float deepFade = active instanceof SkillsTabController skills ? skills.updateAndGetDeepFade(ctx) : 0.0F;
		veinBg.render(gfx, guiLeft, guiTop, guiWidth, guiHeight, deepFade);
        ScreenDrawUtils.drawBorder(gfx, guiLeft, guiTop, guiWidth, guiHeight, 0xFF330808, 0xFF220606);
        HarbingerChromeRenderer.drawFrame(gfx, guiLeft, guiTop, guiWidth, guiHeight,
                activeTab.color, HarbingerChromeRenderer.State.ACTIVE);

        gfx.enableScissor(guiLeft + 2, guiTop + 2, guiLeft + guiWidth - 2, guiTop + guiHeight - 2);
		active.render(gfx, ctx, mouseX, mouseY, partial);
		gfx.flush();
        gfx.disableScissor();

		active.renderOverlay(gfx, ctx, mouseX, mouseY);

        drawTabsAboveCanvas(gfx, mouseX, mouseY);
		PanZoomState activeView = active.getPanZoomState();
        if (activeView != null) {
            view = activeView;
            drawHomeButton(gfx, mouseX, mouseY);
        }

		if (active.getPanZoomState() != null) {
            drawZoomPercentage(gfx);
        }

		active.renderTooltip(gfx, ctx, mouseX, mouseY);

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
        super.render(gfx, mouseX, mouseY, partial);
    }

    /**
     * In MC 1.21.1, Screen#renderBackground triggers the menu_blur post-process effect
     * which blurs everything previously drawn this frame. We render our own background
     * (vein art) and want the screen contents crisp, so we override this to a no-op.
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // intentionally empty — no blur, no dimming
    }

    private List<ScreenDrawUtils.TabDesc> buildTabDescs() {
        List<ScreenDrawUtils.TabDesc> descs = new ArrayList<>();
        for (Tab tab : visibleTabs(playerDegree, puppetry)) {
            descs.add(new ScreenDrawUtils.TabDesc(tab.label().getString(), tab.color, tab == activeTab));
        }
        return descs;
    }

    private void drawTabs(GuiGraphics gfx, int mouseX, int mouseY) {
        ScreenDrawUtils.drawTabs(gfx, font, buildTabDescs(), guiLeft, guiTop, guiWidth, TAB_HEIGHT, TAB_PAD, mouseX, mouseY);
        ScreenDrawUtils.drawHarbingerTabFrames(gfx, font, buildTabDescs(), guiLeft, guiTop, guiWidth,
                TAB_HEIGHT, TAB_PAD, mouseX, mouseY);
    }

    private void drawTabsAboveCanvas(GuiGraphics gfx, int mouseX, int mouseY) {
        var pose = gfx.pose();
        pose.pushPose();
        pose.translate(0.0F, 0.0F, SCREEN_CHROME_Z);
        drawTabs(gfx, mouseX, mouseY);
        drawBottomRightTabs(gfx, mouseX, mouseY);
        pose.popPose();
    }

    private void drawZoomPercentage(GuiGraphics gfx) {
		int x = homeButtonX() + HOME_BTN_SIZE + ZOOM_LABEL_GAP;
        int y = homeButtonY() + (HOME_BTN_SIZE - font.lineHeight) / 2;
        gfx.drawString(font, String.format("%.0f%%", view.zoom * 100), x, y, 0x55888888, false);
    }

    private Tab tabUnder(double mx, double my) {
        Tab bottomRight = bottomRightTabUnder(mx, my);
        if (bottomRight != null) {
            return bottomRight;
        }
        List<Tab> visibleTabs = visibleTabs(playerDegree, puppetry);
        int idx = ScreenDrawUtils.tabIndexUnder(font, buildTabDescs(), guiLeft, guiTop, guiWidth, TAB_HEIGHT, TAB_PAD, mx, my);
        return idx >= 0 ? visibleTabs.get(idx) : null;
    }

    private void drawBottomRightTabs(GuiGraphics gfx, int mouseX, int mouseY) {
        List<Tab> tabs = bottomRightTabs(playerDegree, puppetry);
        List<BottomRightTabLayout.Bounds> bounds = bottomRightTabBounds(tabs);
        for (int i = 0; i < tabs.size(); i++) {
            Tab tab = tabs.get(i);
            BottomRightTabLayout.Bounds tabBounds = bounds.get(i);
            int tw = tabBounds.width();
            int tx = tabBounds.x();
            int ty = tabBounds.y();
            boolean hovered = tabBounds.contains(mouseX, mouseY);
            boolean active = tab == activeTab;
            gfx.fill(tx, ty, tx + tw, ty + TAB_HEIGHT, active ? 0xFF07120B : (hovered ? 0xFF0A160D : 0xFF050B07));
            ScreenDrawUtils.drawSimpleBorder(gfx, tx, ty, tw, TAB_HEIGHT, active ? tab.color : 0xFF444444);
            HarbingerChromeRenderer.drawFrame(gfx, tx, ty, tw, TAB_HEIGHT, tab.color,
                    active ? HarbingerChromeRenderer.State.ACTIVE
                            : hovered ? HarbingerChromeRenderer.State.HOVERED : HarbingerChromeRenderer.State.IDLE);
            if (active) {
                gfx.fill(tx + 1, ty + 1, tx + tw - 1, ty + 2, tab.color);
            }
            gfx.drawCenteredString(font, tab.label(), tx + tw / 2, ty + (TAB_HEIGHT - 8) / 2,
                    active ? tab.color : (hovered ? 0xFFB8C8B8 : 0xFF777777));
        }
    }

    private Tab bottomRightTabUnder(double mx, double my) {
        List<Tab> tabs = bottomRightTabs(playerDegree, puppetry);
        List<BottomRightTabLayout.Bounds> bounds = bottomRightTabBounds(tabs);
        for (int i = 0; i < tabs.size(); i++) {
            if (bounds.get(i).contains(mx, my)) return tabs.get(i);
        }
        return null;
    }

    private List<BottomRightTabLayout.Bounds> bottomRightTabBounds(List<Tab> tabs) {
        List<Integer> widths = tabs.stream().map(tab -> font.width(tab.label()) + 14).toList();
        return BottomRightTabLayout.layout(guiLeft, guiTop, guiWidth, guiHeight,
                TAB_PAD, TAB_HEIGHT, widths);
    }

    private static Tab firstVisibleTab(int degree, boolean puppetry) {
        return visibleTabs(degree, puppetry).getFirst();
    }

    private static List<Tab> visibleTabs(int degree, boolean puppetry) {
        List<Tab> visible = new ArrayList<>();
        for (Tab tab : Tab.values()) {
            if (!tab.bottomRight && tab.visibleAtDegree(degree, puppetry)) {
                visible.add(tab);
            }
        }
        return visible;
    }

    private static List<Tab> bottomRightTabs(int degree, boolean puppetry) {
        List<Tab> visible = new ArrayList<>();
        for (Tab tab : Tab.values()) {
            if (tab.bottomRight && tab.visibleAtDegree(degree, puppetry)) {
                visible.add(tab);
            }
        }
        return visible;
    }

    static List<String> topTabLabelKeys(int degree) {
        return visibleTabs(degree, false).stream().map(tab -> tab.labelKey).toList();
    }

    static List<String> bottomRightTabLabelKeys(int degree, boolean puppetry) {
        return bottomRightTabs(degree, puppetry).stream().map(tab -> tab.labelKey).toList();
    }

    private boolean isOverHomeButton(double mx, double my) {
        int bx = homeButtonX(), by = homeButtonY();
        return mx >= bx && mx <= bx + HOME_BTN_SIZE && my >= by && my <= by + HOME_BTN_SIZE;
    }

    private void drawHomeButton(GuiGraphics gfx, int mouseX, int mouseY) {
        boolean hovered = isOverHomeButton(mouseX, mouseY);
        ScreenDrawUtils.drawHomeButton(gfx, font, homeButtonX(), homeButtonY(), HOME_BTN_SIZE, hovered,
                0xDD1A0505, 0x99120303, 0xFFCC3333, 0xFF444444, 0xFFFFAAAA, 0xFF888888);
        HarbingerChromeRenderer.drawFrame(gfx, homeButtonX(), homeButtonY(), HOME_BTN_SIZE, HOME_BTN_SIZE,
                activeTab.color, hovered ? HarbingerChromeRenderer.State.HOVERED : HarbingerChromeRenderer.State.IDLE);
        if (hovered) gfx.renderTooltip(font, Component.translatable("screen.hemomancy.harbinger_progress.return_to_center"), mouseX, mouseY);
    }

    private int homeButtonX() {
        return guiLeft + HOME_BTN_PAD;
    }

    private int homeButtonY() {
        return guiTop + guiHeight - HOME_BTN_PAD - HOME_BTN_SIZE;
    }

    @Override
    public boolean isPauseScreen() { return false; }

	@Override
	public void removed() {
		tabs.close();
		super.removed();
	}
}
