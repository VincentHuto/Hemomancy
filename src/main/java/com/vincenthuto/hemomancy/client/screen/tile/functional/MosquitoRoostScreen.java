package com.vincenthuto.hemomancy.client.screen.tile.functional;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.VeinBackgroundRenderer;
import com.vincenthuto.hemomancy.client.screen.util.InventoryPanelTextures;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.menu.tile.functional.MosquitoRoostMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class MosquitoRoostScreen extends AbstractContainerScreen<MosquitoRoostMenu> {
    private static final int[] RIM = {0xFF854750, 0xFF4C2734, 0xFF1D111C};
    private final VeinBackgroundRenderer veins = new VeinBackgroundRenderer(new VeinBackgroundRenderer.Style(
            VeinBackgroundRenderer.Field.MACHINE.seed(1212144L), VeinBackgroundRenderer.Palette.MACHINE,
            VeinBackgroundRenderer.Speckles.Scattered.MACHINE));

    public MosquitoRoostScreen(MosquitoRoostMenu menu, Inventory bag, Component title) {
        super(menu, bag, title);
        imageHeight = 202;
        inventoryLabelY = 107;
    }

    @Override
    protected void init() {
        super.init();
        action(0, 10, "collect");
        action(1, 91, "track");
    }

    private void action(int id, int x, String key) {
        Component text = Component.translatable("screen.hemomancy.mosquito_roost." + key);
        addRenderableWidget(new Button(leftPos + x, topPos + 81, 75, 18, text, button -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }, java.util.function.Supplier::get) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                int px = getX(), py = getY();
                boolean focused = isHoveredOrFocused();
                graphics.fillGradient(px, py, px + getWidth(), py + getHeight(),
                        focused ? 0xFF7B4156 : 0xFF4B2739, focused ? 0xFF492639 : 0xFF2B1726);
                ScreenDrawUtils.drawBevelBorder(graphics, px, py, getWidth(), getHeight(),
                        focused ? 0xFFD19086 : 0xFF925E64, 0xFF1C101B);
                graphics.drawCenteredString(font, getMessage(), px + getWidth() / 2, py + 5, 0xFFF5D5CF);
            }
        });
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        float time = minecraft == null || minecraft.level == null ? 0 : AnimationTime.gameTime(minecraft.level, partialTick);
        veins.draw(g, x, y, imageWidth, imageHeight, time * 0.04F);
        ScreenDrawUtils.drawRingBorder(g, x, y, imageWidth, imageHeight, RIM);
        ScreenDrawUtils.drawCornerAccents(g, x, y, imageWidth, imageHeight, 2, 0xFFA55F61);
        g.fillGradient(x + 6, y + 31, x + 170, y + 69, 0xE52D1825, 0xF01B111A);
        ScreenDrawUtils.drawBevelBorder(g, x + 6, y + 31, 164, 38, 0xFF61404B, 0xFF190F18);
        InventoryPanelTextures.blit(g, InventoryPanelTextures.BLOODY, x + 2, y + 112);

        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            int rim = i == 3 ? 0xFF72918A : i == 1 ? 0xFFAA705C : 0xFF59333F;
            ScreenDrawUtils.drawSlotWell(g, x + slot.x, y + slot.y, 0xFF160B13, 0xFF211019, rim);
        }
        g.fill(x + 102, y + 21, x + 165, y + 27, 0xFF170D16);
        g.renderOutline(x + 101, y + 20, 65, 8, 0xFF57313F);
        int fill = Math.round(63 * Math.clamp(menu.status(0) / 200F, 0F, 1F));
        if (fill > 0) g.fillGradient(x + 102, y + 21, x + 102 + fill, y + 27, 0xFFCD6672, 0xFF6E243E);

    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 7, 0xF5D5CF, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xF5D5CF, false);
        g.drawString(font, Component.translatable("screen.hemomancy.mosquito_roost.feed", menu.status(0)), 8, 20, 0xEAA099, false);
        String[] labels = { menu.status(5) == 1 ? "ready" : "brood", "scent", "vial", "return" };
        for (int i = 0; i < labels.length; i++) g.drawCenteredString(font,
                Component.translatable("screen.hemomancy.mosquito_roost." + labels[i]), 28 + i * 40, 59, 0xEAA099);
        Component status = switch (menu.status(2)) {
            case 1 -> {
                var type = BuiltInRegistries.ENTITY_TYPE.byId(menu.status(3));
                yield Component.translatable("screen.hemomancy.mosquito_roost.away",
                        type == null ? Component.empty() : type.getDescription(), menu.status(1));
            }
            case 2 -> Component.translatable("screen.hemomancy.mosquito_roost.sample_found");
            case 3 -> Component.translatable("screen.hemomancy.mosquito_roost.habitat",
                    Component.translatable("direction." + Direction.from3DDataValue(menu.status(4)).getName()));
            case 4 -> Component.translatable("screen.hemomancy.mosquito_roost.empty");
            default -> Component.empty();
        };
        g.drawString(font, font.plainSubstrByWidth(status.getString(), 160), 8, 71, 0xF5D5CF, false);
    }
}
