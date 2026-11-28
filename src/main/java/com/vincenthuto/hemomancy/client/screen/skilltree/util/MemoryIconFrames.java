package com.vincenthuto.hemomancy.client.screen.skilltree.util;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Kind;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Piece;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout.Rect;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Draws a moveset icon's frame (blood moveset, closing pass) over an icon already drawn, in the radial, the moveset
 * panel and the Staff Cradle (the Reliquary keeps only the R-only rim), from what {@link MemoryFrameLayout} lays out: a family's bracket with its slot notches, a
 * R-only memory's rim and tab, a school move's slot letter, a tool's bone frame. Neutral colours only, the living
 * HUD's bone and iron, with the one Temper pip. Also finds a family's crest, drawn in its frame in place of its icon.
 */
public final class MemoryIconFrames {
	public static final int BONE = 0xFFD4C4A6;
	public static final int BONE_PALE = 0xFFF0E4CC;
	public static final int BONE_SHADE = 0xFF9C8C70;
	public static final int IRON = 0xFF343335;
	/** Above an item icon (drawn at 150), below a tooltip (400). */
	private static final float Z = 200.0F;

	private static final Map<String, Optional<ResourceLocation>> CRESTS = new HashMap<>();

	private MemoryIconFrames() {
	}

	/** What one icon's frame needs: its kind, the slots a family fills itself, whether it has forms, its Temper's colour. */
	public record Frame(Kind kind, Set<MovesetSlot> filled, boolean forms, int temper, MovesetSlot letter) {
		public static final Frame NONE = new Frame(Kind.NONE, Set.of(), false, 0, null);

		public Frame withForms(boolean forms) {
			return new Frame(kind, filled, forms, temper, letter);
		}
	}

	/**
	 * The frame of {@code manipulation}'s icon for {@code player}: from its role ({@link ReliquaryPool#role}); a family's
	 * notches are the slots the kit it answers with now fills ({@link FamilyEntries#answeringEntry}); a school move's
	 * letter is the first slot it answers ({@link Moveset#slotsOf}).
	 */
	public static Frame frameFor(BloodManipulation manipulation, Player player) {
		if (manipulation == null) return Frame.NONE;
		BloodManipulation registered = ManipulationInit.getByName(manipulation.getName());
		if (registered == null) return Frame.NONE;
		Kind kind = MemoryFrameLayout.kind(ReliquaryPool.role(registered));
		Set<MovesetSlot> filled = EnumSet.noneOf(MovesetSlot.class);
		MovesetSlot letter = null;
		if (kind == Kind.FAMILY) {
			BloodManipulation answering = player == null ? registered : FamilyEntries.answeringEntry(player, registered);
			// A heavy family is neither a base nor a school owner, so its slots are the ones its kit fills.
			filled.addAll(Moveset.slotsOf(answering));
		} else if (kind == Kind.SCHOOL) {
			letter = Moveset.slotsOf(registered).stream().findFirst().orElse(null);
		}
		return new Frame(kind, filled, false, temperColour(registered.getTend()), letter);
	}

	/** Draws {@code frame} round the icon at ({@code x}, {@code y}), {@code size} pixels, laid {@code outset} pixels out. */
	public static void draw(GuiGraphics gfx, Font font, Frame frame, int x, int y, int size, int outset) {
		if (frame.kind() == Kind.NONE && !frame.forms()) return;
		Rect box = MemoryFrameLayout.box(x, y, size, outset);
		gfx.pose().pushPose();
		gfx.pose().translate(0.0F, 0.0F, Z);
		for (Piece piece : MemoryFrameLayout.pieces(frame.kind(), frame.filled(), frame.forms(), box)) fill(gfx, piece, frame.temper());
		if (frame.kind() == Kind.SCHOOL && frame.letter() != null) drawLetterPlate(gfx, font, frame.letter(), box);
		// A family's own frame lays its forms mark; any other memory with forms to choose wears it alone.
		if (frame.forms() && frame.kind() != Kind.FAMILY) {
			for (Piece piece : MemoryFrameLayout.formsMark(box)) fill(gfx, piece, frame.temper());
		}
		gfx.pose().popPose();
	}

	/** A known tool's bone frame, one pixel outside its icon. */
	public static void drawTool(GuiGraphics gfx, int x, int y, int size) {
		for (Piece piece : MemoryFrameLayout.pieces(Kind.TOOL, Set.of(), false, MemoryFrameLayout.box(x, y, size, 0))) fill(gfx, piece, 0);
	}

	/**
	 * A school move's slot letter in the box's top left corner (a round icon leaves it bare), one screen pixel per font
	 * pixel, on an iron plate one screen pixel wider than the letter all round.
	 */
	private static void drawLetterPlate(GuiGraphics gfx, Font font, MovesetSlot slot, Rect box) {
		Component letter = Component.translatable(slot.langKey() + ".short");
		float scale = 1.0F / guiScale();
		gfx.pose().pushPose();
		gfx.pose().translate(box.x(), box.y(), 0.0F);
		gfx.pose().scale(scale, scale, 1.0F);
		gfx.fill(0, 0, font.width(letter) + 1, 9, IRON);
		gfx.drawString(font, letter, 1, 1, BONE_PALE, false);
		gfx.pose().popPose();
	}

	/**
	 * A drawer's moveset row letter beside its socket ({@link MemoryFrameLayout#rowSocketX}), at whole screen pixels,
	 * bone when the move answers, shade when not.
	 */
	public static void drawRowLetter(GuiGraphics gfx, Font font, MovesetSlot slot, int socketX, int socketY, int socket, boolean lit) {
		int gui = guiScale();
		int pixels = MemoryFrameLayout.letterPixels(socket, gui);
		float scale = pixels / (float) gui;
		int room = MemoryFrameLayout.letterRoom(socket, gui);
		float y = socketY + Math.round((socket - 7 * scale) / 2.0F * gui) / (float) gui;
		gfx.pose().pushPose();
		gfx.pose().translate(socketX - room, y, 0.0F);
		gfx.pose().scale(scale, scale, 1.0F);
		gfx.drawString(font, Component.translatable(slot.langKey() + ".short"), 0, 0, lit ? BONE_PALE : BONE_SHADE, false);
		gfx.pose().popPose();
	}

	private static void fill(GuiGraphics gfx, Piece piece, int temper) {
		Rect r = piece.rect();
		int colour = switch (piece.tone()) {
			case BONE -> BONE;
			case BONE_PALE -> BONE_PALE;
			case BONE_SHADE -> BONE_SHADE;
			case IRON -> IRON;
			case TEMPER -> temper;
		};
		gfx.fill(r.x(), r.y(), r.right(), r.bottom(), colour);
	}

	private static int guiScale() {
		return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
	}

	/**
	 * The Temper's colour for its pip, lifted toward bone when it is too dark to read on the HUD's iron (Ferric, Mortem,
	 * Tenebris).
	 */
	public static int temperColour(EnumBloodTemper temper) {
		if (temper == null) return BONE_SHADE;
		var colour = temper.getColor();
		int r = (int) colour.getRed(), g = (int) colour.getGreen(), b = (int) colour.getBlue();
		if (r * 299 + g * 587 + b * 114 < 90_000) {
			// Halfway to bone shade, then a step lighter.
			r = (r + 0x9C) / 2 + 30;
			g = (g + 0x8C) / 2 + 30;
			b = (b + 0x70) / 2 + 30;
		}
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	// ── Crests ──

	/**
	 * The crest a family draws inside its frame in place of its icon, when the owner has added one at
	 * {@code assets/hemomancy/textures/gui/moveset_crest/<id>.png} (16 by 16). Looked up once per id until resources
	 * reload.
	 */
	public static Optional<ResourceLocation> crest(String id) {
		return CRESTS.computeIfAbsent(id, key -> {
			ResourceLocation location = Hemomancy.rloc(MemoryFrameLayout.crestPath(key));
			return Minecraft.getInstance().getResourceManager().getResource(location).isPresent()
					? Optional.of(location) : Optional.empty();
		});
	}

	/** Forgets the crests looked up; called on resource reload and on leaving a world. */
	public static void clearCaches() {
		CRESTS.clear();
	}
}
