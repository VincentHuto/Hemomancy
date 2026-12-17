package com.vincenthuto.hemomancy.client.screen.tile.functional;

import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.screen.HumoralCompass;
import com.vincenthuto.hemomancy.client.screen.item.HumoralLabels;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.VeinBackgroundRenderer;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.client.screen.widget.TemperPhials;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralReading;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.HumoralRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.menu.tile.functional.TransfusionChairMenu;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionView;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Transfusion Chair's screen, for its seated sitter: what hangs on the stand (its kind, its Tempers as far as the
 * sitter has read them, its fresh and clotted blood), the day's allowance left, the humoral compass now and after what
 * this sitting would move, each school that gains or loses, every known memory the sitting would put out of reach
 * (TI-8), and the one button that opens the line. The budget, fresh blood, refusal and flags come from the menu's
 * data; the preview is worked out here from the sitter's synced alignment with the same pure rules the chair uses.
 */
public class TransfusionChairScreen extends AbstractContainerScreen<TransfusionChairMenu> {
	private static final int WIDTH = 300;
	private static final int HEIGHT = 232;
	private static final int PAD = 10;
	private static final int RADIUS = 34;
	private static final int RIGHT_X = 100;
	private static final int BUTTON_H = 24;
	private static final int[] RINGS = {0xFF6B1010, 0xFF4A0C0C, 0xFF300808, 0xFF1A0404};
	private static final int CORNER = 0xFF8A1818;
	private static final int TITLE = 0xFFE0A0A0;
	private static final int TEXT = 0xFFE4D6D0;
	private static final int DIM = 0xFF9C8A86;
	private static final int FAINT = 0xFF6E5E5C;
	private static final int WARN = 0xFFE6A060;
	private static final int RULE = 0x663A1014;
	private static final int BAR_BACK = 0xFF140608;
	private static final int BAR_RIM = 0xFF3A1014;
	private static final int BAR_FILL = 0xFFB0283A;
	private static final VeinBackgroundRenderer.Style STYLE = new VeinBackgroundRenderer.Style(
			VeinBackgroundRenderer.Field.MACHINE.seed(20261210L), VeinBackgroundRenderer.Palette.MACHINE,
			VeinBackgroundRenderer.Speckles.Scattered.MACHINE);

	private final VeinBackgroundRenderer veins = new VeinBackgroundRenderer(STYLE);

	public TransfusionChairScreen(TransfusionChairMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		imageWidth = WIDTH;
		imageHeight = HEIGHT;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		// Everything is drawn in renderBg, inside the panel's own chrome.
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		int x = leftPos, y = topPos;
		float time = minecraft == null || minecraft.level == null ? 0.0F : AnimationTime.gameTime(minecraft.level, partialTick);
		veins.draw(graphics, x, y, imageWidth, imageHeight, time * 0.05F);
		ScreenDrawUtils.drawRingBorder(graphics, x, y, imageWidth, imageHeight, RINGS);
		ScreenDrawUtils.drawCornerAccents(graphics, x, y, imageWidth, imageHeight, 2, CORNER);
		graphics.drawCenteredString(font, title, x + imageWidth / 2, y + 7, FAINT);
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		if (player == null) return;

		int width = imageWidth - PAD * 2;
		ResourceLocation kind = kind();
		boolean read = kind != null && BloodResearch.knows(player, kind);
		boolean[] donor = read ? TransfusionService.donorSchools(kind, true) : new boolean[EnumBloodTemper.values().length];
		int line = drawDonor(graphics, kind, read, donor, x + PAD, y + 20, width);
		line = drawBudget(graphics, player, x + PAD, line + 2, width);
		graphics.fill(x + PAD, line + 3, x + PAD + width, line + 4, RULE);

		float[] grown = TransfusionService.grown(player);
		float[] scar = TransfusionService.scar(player);
		TransfusionRules.Shift shift = read ? TransfusionRules.preview(grown, donor, budget(), freshMl()) : null;
		boolean moves = shift != null && shift.taken() > 0.0F;
		HumoralReading now = HumoralRules.read(grown, scar);
		HumoralReading after = moves ? HumoralRules.read(shift.after(), scar) : null;
		int top = line + 8;
		HumoralCompass.draw(graphics, x + PAD + RADIUS + 4, top + RADIUS + 2, RADIUS, now, after);
		int right = drawShift(graphics, grown, shift, now, after, x + RIGHT_X, top, imageWidth - RIGHT_X - PAD);
		int lower = Math.max(top + RADIUS * 2 + 8, right + 4);
		int buttonY = y + imageHeight - PAD - BUTTON_H;
		if (moves) drawReach(graphics, TransfusionService.losingReach(player, shift.after()), x + PAD, lower, width, buttonY - 4);
		drawButton(graphics, x + PAD, buttonY, width, mouseX, mouseY);
	}

	// ── The donor and the day ──

	private int drawDonor(GuiGraphics graphics, @Nullable ResourceLocation kind, boolean read,
			boolean[] donor, int x, int y, int width) {
		if (kind == null) {
			graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.no_donor"), x, y, DIM, false);
			return y + 12;
		}
		Component name = Component.translatable("screen.hemomancy.transfusion_chair.donor", VellumTransfusionSacItem.kindName(kind));
		graphics.drawString(font, ScreenDrawUtils.truncateText(font, name.getString(), width), x, y, TITLE, false);
		y += 12;
		if (!read) {
			TemperPhials.drawUnread(graphics, x, y, 1);
			y = wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.unread"), x + TemperPhials.WIDTH + 4,
					y, width - TemperPhials.WIDTH - 4, FAINT);
		} else {
			int tx = x;
			boolean any = false;
			for (EnumBloodTemper school : EnumBloodTemper.values()) {
				if (!donor[school.ordinal()]) continue;
				any = true;
				TemperPhials.draw(graphics, tx, y, school, 1.0F, false);
				Component temper = BloodManipulation.temperName(school);
				graphics.drawString(font, temper, tx + TemperPhials.WIDTH + 3, y + 1, colour(school), false);
				tx += TemperPhials.WIDTH + 3 + font.width(temper) + 10;
			}
			if (!any) graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.no_temper"), x, y + 1, DIM, false);
			y += 12;
		}
		graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.blood", number(freshMl()),
				number(clottedMl())), x, y, TEXT, false);
		return y + 10;
	}

	private int drawBudget(GuiGraphics graphics, LocalPlayer player, int x, int y, int width) {
		float points = TransfusionRules.allowance(TransfusionService.grown(player));
		graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.budget",
				number(points * budget()), number(points)), x, y, DIM, false);
		y += 10;
		graphics.fill(x, y, x + width, y + 6, BAR_BACK);
		ScreenDrawUtils.drawSimpleBorder(graphics, x, y, width, 6, BAR_RIM);
		int filled = Math.round((width - 2) * Math.max(0.0F, Math.min(1.0F, budget())));
		if (filled > 0) graphics.fillGradient(x + 1, y + 1, x + 1 + filled, y + 5, BAR_FILL, 0xFF6A1822);
		return y + 6;
	}

	// ── What would move ──

	private int drawShift(GuiGraphics graphics, float[] grown, @Nullable TransfusionRules.Shift shift, HumoralReading now,
			@Nullable HumoralReading after, int x, int y, int width) {
		y = wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.now", HumoralLabels.label(now)), x, y,
				width, TEXT);
		if (after == null || shift == null) {
			return wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.nothing_moves"), x, y + 2, width, FAINT);
		}
		y = wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.after", HumoralLabels.label(after)), x, y,
				width, TITLE);
		y += 3;
		int column = width / 2;
		int cell = 0;
		for (EnumBloodTemper school : EnumBloodTemper.values()) {
			float change = shift.after()[school.ordinal()] - grown[school.ordinal()];
			if (Math.abs(change) < 0.05F) continue;
			Component row = Component.translatable("screen.hemomancy.transfusion_chair.shift", BloodManipulation.temperName(school),
					String.format(Locale.ROOT, "%+.1f", change));
			graphics.drawString(font, row, x + (cell % 2) * column, y + (cell / 2) * 10, colour(school), false);
			cell++;
		}
		y += ((cell + 1) / 2) * 10;
		return wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.lost",
				number(shift.taken() - shift.landed())), x, y + 1, width, FAINT);
	}

	/** Every known memory the sitting would put out of reach, in two columns, as many as fit above {@code bottom}. */
	private void drawReach(GuiGraphics graphics, List<BloodManipulation> losing, int x, int y, int width, int bottom) {
		graphics.fill(x, y, x + width, y + 1, RULE);
		y += 4;
		if (losing.isEmpty()) {
			wrap(graphics, Component.translatable("screen.hemomancy.transfusion_chair.reach_none"), x, y, width, DIM);
			return;
		}
		graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.reach"), x, y, WARN, false);
		y += 11;
		int column = width / 2;
		int rows = Math.max(0, (bottom - y) / 10);
		int room = rows * 2;
		List<BloodManipulation> shown = new ArrayList<>(losing);
		int hidden = 0;
		if (shown.size() > room) {
			hidden = shown.size() - (room - 1);
			shown = shown.subList(0, Math.max(0, room - 1));
		}
		for (int i = 0; i < shown.size(); i++) {
			BloodManipulation memory = shown.get(i);
			int colour = memory.getTend() == null ? TEXT : colour(memory.getTend());
			graphics.drawString(font, ScreenDrawUtils.truncateText(font, memory.getDisplayName().getString(), column - 6),
					x + (i % 2) * column, y + (i / 2) * 10, colour, false);
		}
		if (hidden > 0) {
			int i = shown.size();
			graphics.drawString(font, Component.translatable("screen.hemomancy.transfusion_chair.reach_more", hidden),
					x + (i % 2) * column, y + (i / 2) * 10, DIM, false);
		}
	}

	// ── The button ──

	private void drawButton(GuiGraphics graphics, int x, int y, int width, int mouseX, int mouseY) {
		boolean enabled = pressable();
		boolean hovered = enabled && overButton(mouseX, mouseY);
		graphics.fill(x, y, x + width, y + BUTTON_H, !enabled ? 0xCC1A0E10 : hovered ? 0xEE5A1018 : 0xDD3A0A10);
		ScreenDrawUtils.drawBevelBorder(graphics, x, y, width, BUTTON_H, enabled ? 0xFF8A2A30 : 0xFF3A2224,
				enabled ? 0xFF2A0608 : 0xFF140A0C);
		Component text;
		if (menu.flag(TransfusionView.DRIPPING)) text = Component.translatable("screen.hemomancy.transfusion_chair.dripping");
		else if (enabled) text = Component.translatable("screen.hemomancy.transfusion_chair.start");
		else text = Component.translatable(TransfusionRules.messageKey(refusal()));
		List<FormattedCharSequence> lines = font.split(text, width - 8);
		int shown = Math.min(2, lines.size());
		int ty = y + (BUTTON_H - shown * 10) / 2 + 1;
		for (int i = 0; i < shown; i++) {
			graphics.drawCenteredString(font, lines.get(i), x + width / 2, ty + i * 10, enabled ? TEXT : DIM);
		}
	}

	private boolean pressable() {
		return !menu.flag(TransfusionView.DRIPPING) && refusal() == TransfusionRules.Refusal.NONE;
	}

	private TransfusionRules.Refusal refusal() {
		TransfusionRules.Refusal[] values = TransfusionRules.Refusal.values();
		int ordinal = menu.data(TransfusionView.REFUSAL);
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : TransfusionRules.Refusal.NONE;
	}

	private boolean overButton(double mouseX, double mouseY) {
		int bx = leftPos + PAD, by = topPos + imageHeight - PAD - BUTTON_H;
		return mouseX >= bx && mouseX < bx + imageWidth - PAD * 2 && mouseY >= by && mouseY < by + BUTTON_H;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0 && overButton(mouseX, mouseY) && pressable() && minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, TransfusionChairMenu.START_BUTTON);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	// ── Reading the chair ──

	private ItemStack donorStack() {
		TransfusionChairBlockEntity chair = menu.chair();
		return chair == null ? ItemStack.EMPTY : chair.donor();
	}

	@Nullable
	private ResourceLocation kind() {
		ItemStack stack = donorStack();
		return stack.getItem() instanceof TransfusionDonor bag ? bag.kind(stack) : null;
	}

	private float budget() {
		return menu.data(TransfusionView.BUDGET_X10000) / 10_000.0F;
	}

	private double freshMl() {
		return menu.data(TransfusionView.FRESH_ML_X10) / 10.0D;
	}

	/** A sac's blood past fresh has clotted in it; a tick keeps its blood alive, so it holds no clot. */
	private double clottedMl() {
		ItemStack stack = donorStack();
		if (!(stack.getItem() instanceof VellumTransfusionSacItem)) return 0.0D;
		return Math.max(0.0D, VellumTransfusionSacItem.held(stack).ml() - freshMl());
	}

	// ── Small parts ──

	private static int colour(EnumBloodTemper school) {
		return 0xFF000000 | school.getColor().getColor();
	}

	private int wrap(GuiGraphics graphics, Component text, int x, int y, int width, int colour) {
		for (FormattedCharSequence line : font.split(text, width)) {
			graphics.drawString(font, line, x, y, colour, false);
			y += 10;
		}
		return y;
	}

	private static String number(double value) {
		return value == Math.rint(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
	}
}
