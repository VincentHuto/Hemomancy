package com.vincenthuto.hemomancy.client.screen.tile.functional;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.screen.manips.ManipulationIconResolver;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.VeinBackgroundRenderer;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryIconFrames;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.client.screen.tile.functional.StaffCradleLayout.Rect;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationRankGates;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFormDefinition;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GestureLines;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetPreview;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.ChooseFamilyVariantPacket;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.CradleMovesetPacket;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The Staff Cradle's screen (the moveset at the Cradle, 2026-11-27): what the Living Staff does, set here and nowhere
 * else. Where everything sits is {@link StaffCradleLayout}.
 *
 * <ul>
 *   <li><b>The moveset choice</b> (left). The eight Tempers and plain blood; a Temper the player knows nothing of is
 *   drawn grey, the Staff's own is marked. Clicking one makes it the Staff's Temper ({@link CradleMovesetPacket#temper}).
 *   Under it, that Temper's known heavy families (and, for Animus, plain blood's whip), the heavy marked; clicking one
 *   makes it the heavy ({@link CradleMovesetPacket#activate}) and shows its variants. A family with variants but no heavy
 *   (the Avatar) is listed dimmer, for its variant alone. Under them, the highlighted family's variants: the unlocked
 *   ones to pick ({@link ChooseFamilyVariantPacket}), the locked ones dim with their mastery level (pips) and Degree.
 *   The status under them starts with the Temper's weapon form, the one G flicks with that Temper set (weapon forms in
 *   the moveset, 2026-11-28): learned, still to be grafted, none for plain blood, and Mortem's "none yet", unnamed until
 *   it is the player's; the Temper's tooltip says the same.</li>
 *   <li><b>The Staff</b> (middle). The seated Staff's own model, its fitting and growth rings read from the stack, so the
 *   fitting slot's change shows at once.</li>
 *   <li><b>What the Staff does</b> (right). The four slots with the Temper and heavy above, laid out as the controls (the
 *   light and heavy strikes as the mouse's two buttons, the guard under the heavy beside the sneak key, the movement key
 *   along the bottom), each with the memory that answers it ({@link MovesetPreview}) and its inputs
 *   ({@link Moveset#gestures}), lit when known and dim with its Degree when not; the full lines ({@link GestureLines})
 *   on hover.</li>
 * </ul>
 * The screen never touches the radial: the Mnemonic Reliquary sets what R casts, and nothing here counts its slots.
 */
public class StaffCradleScreen extends AbstractContainerScreen<StaffCradleMenu> {
	private static final int PANEL = 0xFF120809;
	private static final int COLUMN = 0xFF1A0D0F;
	private static final int BORDER_OUTER = 0xFF3A1416;
	private static final int BORDER_INNER = 0xFF6B2A2C;
	private static final int BEVEL_DARK = 0xFF070304;
	private static final int BEVEL_LIGHT = 0xFF4A2224;
	private static final int SLOT_DARK = 0xFF0A0405;
	private static final int SLOT_BG = 0xFF241012;
	private static final int SLOT_LIGHT = 0xFF4A2224;
	private static final int WELL = 0xFF0C0506;
	private static final int LIT = 0xFFC0273A;
	private static final int HIGHLIGHT = 0x40F0E4CC;
	private static final int TEXT = MemoryIconFrames.BONE_PALE;
	private static final int TEXT_SOFT = MemoryIconFrames.BONE;
	private static final int TEXT_DIM = 0xFF7A6E62;
	/** A memory still to be learned, or a Temper known for nothing, is drawn this clear, as on the moveset panel. */
	private static final float UNLEARNED_ALPHA = 0.3F;
	private static final int REFRESH_TICKS = 10;
	/** The Staff's turn and tilt as it stands in the screen, in degrees. */
	private static final float STAFF_YAW = -32.0F;
	private static final float STAFF_TILT = 8.0F;
	/** The Living Staff item model's own shaft axis (x, z) in its model pixels, as the Cradle's renderer reads it. */
	private static final float STAFF_AXIS_X = 8.0F, STAFF_AXIS_Z = 8.5F;
	/** The pale column behind the Staff: bands of this tint, each narrower than the last. */
	private static final int HALO = 0x05F0E4CC;
	private static final int HALO_BANDS = 9;
	private static final int HALO_HALF_WIDTH = 30;
	private static final int HALO_STEP = 3;
	private static final FormattedText ELLIPSIS = FormattedText.of("…");
	/** The slots in the map's order: {@link StaffCradleLayout#LIGHT}, {@code HEAVY}, {@code GUARD}, {@code MOVE}. */
	private static final MovesetSlot[] SLOT_ORDER = {MovesetSlot.LIGHT, MovesetSlot.HEAVY, MovesetSlot.GUARD, MovesetSlot.MOVE};
	/** The join between the sneak key and the guard it is held for: a symbol, not English. */
	private static final Component PLUS = Component.translatable("screen.hemomancy.staff_cradle.map.plus");
	private static final EnumBloodTemper[] TEMPERS = EnumBloodTemper.values();

	private final VeinBackgroundRenderer veins = new VeinBackgroundRenderer(VeinBackgroundRenderer.Style.MACHINE);
	/** The Temper whose families and moveset the screen reads: the Staff's own, unless just clicked ahead of the sync. */
	@Nullable
	private EnumBloodTemper viewed;
	/** The Staff's Temper as last synced, so a change from the server moves the view with it. */
	@Nullable
	private EnumBloodTemper lastActive;
	private boolean read;
	/** The viewed Temper's families: plain blood's whip (Animus), its heavy families, then those listed for a variant. */
	private final List<Family> families = new ArrayList<>();
	@Nullable
	private BloodManipulation highlighted;
	private int ticks;

	public StaffCradleScreen(StaffCradleMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = StaffCradleLayout.PANEL_W;
		this.imageHeight = StaffCradleLayout.PANEL_H;
	}

	@Override
	protected void init() {
		super.init();
		this.leftPos = StaffCradleLayout.left(width);
		this.topPos = StaffCradleLayout.top(height);
		refresh();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (++ticks % REFRESH_TICKS == 0) refresh();
	}

	/**
	 * Reads the family {@code id} on the screen: its Temper's families shown and it highlighted, as clicking its Temper and
	 * then it would show them, without asking the server for anything. True when it is listed. The review client uses it
	 * to stage a still (its scene sets the Staff's moveset on the server first).
	 */
	public boolean highlight(String id) {
		BloodManipulation registered = ManipulationInit.getByName(id);
		if (registered == null) return false;
		EnumBloodTemper temper = registered.getTend();
		refresh();
		viewed = temper;
		rebuild();
		for (Family family : families) {
			if (family.memory().getName().equals(id)) {
				highlighted = family.memory();
				return true;
			}
		}
		return false;
	}

	/** The family whose variants show, if any. */
	public Optional<String> highlighted() {
		return Optional.ofNullable(highlighted).map(BloodManipulation::getName);
	}

	/** The Temper the screen reads, or empty for plain blood. */
	public Optional<EnumBloodTemper> viewedTemper() {
		return Optional.ofNullable(viewed);
	}

	// ── State ──

	private void refresh() {
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		if (player == null) return;
		EnumBloodTemper active = CradleMoveset.temper(player).orElse(null);
		if (!read || active != lastActive) {
			viewed = active;
			lastActive = active;
			read = true;
		}
		rebuild();
	}

	/** The viewed Temper's families, and the highlight kept on one of them. */
	private void rebuild() {
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		families.clear();
		if (player == null) return;
		if (viewed != null) {
			if (Moveset.choosesPlainWhip(viewed)) Moveset.plainWhip().ifPresent(whip -> families.add(new Family(whip, Kind.WHIP)));
			for (BloodManipulation family : Moveset.heavyFamilies(player, viewed)) families.add(new Family(family, Kind.HEAVY));
			for (BloodManipulation family : CradleMoveset.variantFamilies(player, viewed)) {
				if (families.stream().noneMatch(listed -> listed.memory().getName().equals(family.getName()))) {
					families.add(new Family(family, Kind.VARIANT_ONLY));
				}
			}
		}
		while (families.size() > StaffCradleLayout.FAMILIES) families.remove(families.size() - 1);
		if (highlighted == null || families.stream().noneMatch(family -> family.memory().getName().equals(highlighted.getName()))) {
			highlighted = heavyEntry(player).orElse(families.isEmpty() ? null : families.get(0).memory());
		}
	}

	/** The heavy the viewed Temper plays: its chosen or first learned family; for Animus, else the whip; else none. */
	private Optional<BloodManipulation> heavyEntry(LocalPlayer player) {
		if (viewed == null) return Optional.empty();
		Optional<BloodManipulation> heavy = CradleMoveset.heavy(player, viewed);
		if (heavy.isPresent()) return heavy;
		return Moveset.choosesPlainWhip(viewed) ? Moveset.plainWhip() : Optional.empty();
	}

	/** Whether {@code memory} is the viewed Temper's heavy now. */
	private boolean isHeavy(LocalPlayer player, BloodManipulation memory) {
		return heavyEntry(player).filter(heavy -> heavy.getName().equals(memory.getName())).isPresent();
	}

	/** Whether the player knows anything that answers for {@code temper}: a heavy family, a school move or a variant. */
	private static boolean knowsAnything(LocalPlayer player, EnumBloodTemper temper) {
		if (!Moveset.heavyFamilies(player, temper).isEmpty() || !CradleMoveset.variantFamilies(player, temper).isEmpty()) return true;
		for (MovesetSlot slot : MovesetSlot.values()) {
			if (Moveset.schoolOwner(temper, slot).filter(owner -> Moveset.knows(player, owner)).isPresent()) return true;
		}
		return false;
	}

	/** The Temper in grid cell {@code index}, or null for plain blood. */
	@Nullable
	private static EnumBloodTemper temperAt(int index) {
		return index < TEMPERS.length ? TEMPERS[index] : null;
	}

	// ── Drawing ──

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		List<Component> tooltip = tooltipAt(mouseX, mouseY);
		if (!tooltip.isEmpty()) graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);
		else renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL);
		ScreenDrawUtils.drawBorder(graphics, leftPos, topPos, imageWidth, imageHeight, BORDER_OUTER, BORDER_INNER);
		drawCentre(graphics);
		LocalPlayer player = minecraft.player;
		drawChoice(graphics, player, mouseX, mouseY);
		drawMoveset(graphics, player, mouseX, mouseY);
		for (Slot slot : menu.slots) {
			ScreenDrawUtils.drawSlotWell(graphics, leftPos + slot.x, topPos + slot.y, SLOT_DARK, SLOT_BG, SLOT_LIGHT);
		}
	}

	/** The title and the fitting's label are drawn with the panel; the inventory needs no label under the Staff. */
	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
	}

	private void drawCentre(GuiGraphics graphics) {
		Rect room = StaffCradleLayout.STAFF.offset(leftPos, topPos);
		veins.render(graphics, room.x(), room.y(), room.w(), room.h());
		ScreenDrawUtils.drawBevelBorder(graphics, room.x(), room.y(), room.w(), room.h(), BEVEL_DARK, BEVEL_LIGHT);
		graphics.drawCenteredString(font, title, leftPos + StaffCradleLayout.STAFF_CX, topPos + StaffCradleLayout.TITLE_Y, TEXT);
		int cx = leftPos + StaffCradleLayout.STAFF_CX, foot = topPos + StaffCradleLayout.STAFF_FOOT;
		// A pale column behind the Staff, so its dark shaft reads against the veins.
		for (int band = 0; band < HALO_BANDS; band++) {
			int half = HALO_HALF_WIDTH - band * HALO_STEP;
			graphics.fill(cx - half, room.y() + 2, cx + half, foot, HALO);
		}
		Rect fitting = StaffCradleLayout.fittingSlot().offset(leftPos, topPos);
		// The fitting's lead: a bone line from its slot in to the Staff's head.
		graphics.fill(cx + 8, fitting.y() + 8, fitting.x() - 1, fitting.y() + 9, MemoryIconFrames.BONE_SHADE);
		Component fittingLabel = Component.translatable("screen.hemomancy.staff_cradle.fitting");
		graphics.drawString(font, fittingLabel, fitting.x() + fitting.w() / 2 - font.width(fittingLabel) / 2, fitting.bottom() + 3,
				TEXT_SOFT, false);
		// The cradle's foot plate under the Staff.
		graphics.fill(cx - 14, foot, cx + 14, foot + 2, MemoryIconFrames.IRON);
		graphics.fill(cx - 10, foot - 1, cx + 10, foot, MemoryIconFrames.BONE_SHADE);
		StaffCradleBlockEntity cradle = menu.cradle();
		ItemStack staff = cradle == null ? ItemStack.EMPTY : cradle.seatedStaff();
		if (staff.isEmpty()) {
			drawWrapped(graphics, Component.translatable("screen.hemomancy.staff_cradle.no_staff"), room.x() + 8,
					room.y() + room.h() / 2 - 4, room.w() - 16, TEXT_DIM, true, 3);
			return;
		}
		drawStaff(graphics, staff);
	}

	/** The seated Staff's own model, standing on its foot plate, as large as its room allows. */
	private void drawStaff(GuiGraphics graphics, ItemStack staff) {
		BakedModel model = minecraft.getItemRenderer().getModel(staff, minecraft.level, minecraft.player, 0);
		float scale = StaffCradleLayout.staffScale();
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(leftPos + StaffCradleLayout.STAFF_CX, topPos + StaffCradleLayout.STAFF_FOOT, 120.0F);
		pose.scale(scale, -scale, scale);
		pose.mulPose(Axis.XP.rotationDegrees(STAFF_TILT));
		pose.mulPose(Axis.YP.rotationDegrees(STAFF_YAW));
		// The item renderer moves the model back by half a block on each axis: undo it so the shaft's foot sits here.
		pose.translate(0.5F - STAFF_AXIS_X / 16.0F, 0.5F, 0.5F - STAFF_AXIS_Z / 16.0F);
		// Lit face-on, as a flat item is: the GUI's three-quarter light leaves a Staff turned this way in shadow.
		Lighting.setupForFlatItems();
		minecraft.getItemRenderer().render(staff, ItemDisplayContext.NONE, false, pose, graphics.bufferSource(),
				LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, model);
		graphics.flush();
		Lighting.setupFor3DItems();
		pose.popPose();
	}

	// ── Left: the choice ──

	private void drawChoice(GuiGraphics graphics, @Nullable LocalPlayer player, int mouseX, int mouseY) {
		Rect column = StaffCradleLayout.LEFT.offset(leftPos, topPos);
		graphics.fill(column.x(), column.y(), column.right(), column.bottom(), COLUMN);
		ScreenDrawUtils.drawBevelBorder(graphics, column.x(), column.y(), column.w(), column.h(), BEVEL_DARK, BEVEL_LIGHT);
		if (player == null) return;
		int textX = column.x() + StaffCradleLayout.TEXT_INSET;
		int textW = StaffCradleLayout.textWidth(StaffCradleLayout.LEFT);
		graphics.drawString(font, clip(Component.translatable("screen.hemomancy.staff_cradle.temper_header"), textW), textX,
				topPos + StaffCradleLayout.TEMPER_HEADER_Y + 2, TEXT, false);
		drawTempers(graphics, player, mouseX, mouseY);
		Component name = viewed == null ? Component.translatable("hud.hemomancy.moveset.plain_blood") : BloodManipulation.temperName(viewed);
		graphics.drawString(font, clip(name, textW), textX, topPos + StaffCradleLayout.TEMPER_NAME_Y,
				viewed == lastActive ? TEXT_SOFT : TEXT_DIM, false);

		header(graphics, "screen.hemomancy.staff_cradle.heavy_header", StaffCradleLayout.HEAVY_HEADER_Y);
		drawFamilies(graphics, player, mouseX, mouseY);

		int count = families.size();
		List<Variant> variants = highlighted == null ? List.of() : variants(player);
		if (highlighted != null) {
			header(graphics, "screen.hemomancy.staff_cradle.variants_header", StaffCradleLayout.variantHeaderY(count));
			drawVariants(graphics, variants, mouseX, mouseY);
		}
		int statusTop = highlighted == null ? StaffCradleLayout.variantHeaderY(count) : StaffCradleLayout.statusY(count, variants.size());
		int lines = Math.max(0, (StaffCradleLayout.LEFT.bottom() - 2 - statusTop) / StaffCradleLayout.LINE_PITCH);
		int y = topPos + statusTop;
		for (Component line : status(player, variants)) {
			if (lines <= 0) break;
			List<FormattedCharSequence> wrapped = lines(line, textW, lines);
			for (FormattedCharSequence part : wrapped) {
				graphics.drawString(font, part, textX, y, TEXT_DIM, false);
				y += StaffCradleLayout.LINE_PITCH;
			}
			lines -= wrapped.size();
		}
	}

	/** A section's header with a rule above it. */
	private void header(GuiGraphics graphics, String key, int y) {
		Rect column = StaffCradleLayout.LEFT.offset(leftPos, topPos);
		int at = topPos + y;
		graphics.fill(column.x() + 4, at - 2, column.right() - 4, at - 1, BEVEL_LIGHT);
		graphics.drawString(font, clip(Component.translatable(key), StaffCradleLayout.textWidth(StaffCradleLayout.LEFT)),
				column.x() + StaffCradleLayout.TEXT_INSET, at + 1, TEXT, false);
	}

	private void drawTempers(GuiGraphics graphics, LocalPlayer player, int mouseX, int mouseY) {
		for (int index = 0; index < StaffCradleLayout.TEMPERS; index++) {
			EnumBloodTemper temper = temperAt(index);
			Rect cell = StaffCradleLayout.temperCell(index).offset(leftPos, topPos);
			boolean active = temper == lastActive;
			boolean known = temper == null || knowsAnything(player, temper);
			graphics.fill(cell.x(), cell.y(), cell.right(), cell.bottom(), WELL);
			if (temper == viewed) graphics.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, HIGHLIGHT);
			ScreenDrawUtils.drawBevelBorder(graphics, cell.x(), cell.y(), cell.w(), cell.h(), BEVEL_DARK,
					active ? LIT : known ? MemoryIconFrames.BONE_SHADE : BEVEL_LIGHT);
			if (temper == null) drawPlainDrop(graphics, cell.x() + 1, cell.y() + 1);
			else blit(graphics, temperIcon(temper), cell.x() + 1, cell.y() + 1, known ? 1.0F : UNLEARNED_ALPHA);
			// The Staff's own Temper: a lit vein under its cell.
			if (active) graphics.fill(cell.x() + 3, cell.bottom(), cell.right() - 3, cell.bottom() + 1, LIT);
			if (cell.contains(mouseX, mouseY)) graphics.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, HIGHLIGHT);
		}
	}

	/** Plain blood's cell: a drop of blood, drawn, since plain blood has no Temper's sigil. */
	private static void drawPlainDrop(GuiGraphics graphics, int x, int y) {
		int cx = x + 8;
		graphics.fill(cx - 1, y + 3, cx + 1, y + 5, LIT);
		graphics.fill(cx - 2, y + 5, cx + 2, y + 7, LIT);
		graphics.fill(cx - 3, y + 7, cx + 3, y + 12, LIT);
		graphics.fill(cx - 2, y + 12, cx + 2, y + 13, LIT);
		graphics.fill(cx - 2, y + 8, cx - 1, y + 10, TEXT_SOFT);
	}

	private void drawFamilies(GuiGraphics graphics, LocalPlayer player, int mouseX, int mouseY) {
		if (families.isEmpty()) {
			Rect area = StaffCradleLayout.familyArea(0).offset(leftPos, topPos);
			String key = viewed == null ? "screen.hemomancy.staff_cradle.plain_short" : "screen.hemomancy.staff_cradle.no_heavy_short";
			graphics.drawString(font, clip(Component.translatable(key), area.w()), area.x(), area.y() + 5, TEXT_DIM, false);
			return;
		}
		for (int index = 0; index < families.size(); index++) {
			Family family = families.get(index);
			Rect cell = StaffCradleLayout.familyCell(index).offset(leftPos, topPos);
			boolean heavy = family.kind() != Kind.VARIANT_ONLY && isHeavy(player, family.memory());
			boolean isHighlighted = highlighted != null && highlighted.getName().equals(family.memory().getName());
			graphics.fill(cell.x(), cell.y(), cell.right(), cell.bottom(), WELL);
			if (isHighlighted) graphics.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, HIGHLIGHT);
			ScreenDrawUtils.drawBevelBorder(graphics, cell.x(), cell.y(), cell.w(), cell.h(), BEVEL_DARK,
					heavy ? LIT : family.kind() == Kind.VARIANT_ONLY ? BEVEL_LIGHT : MemoryIconFrames.BONE_SHADE);
			float alpha = family.kind() == Kind.VARIANT_ONLY ? 0.6F : Moveset.knows(player, family.memory()) ? 1.0F : UNLEARNED_ALPHA;
			drawIcon(graphics, family.memory(), cell.x() + 1, cell.y() + 1, alpha);
			if (family.kind() != Kind.WHIP) {
				MemoryIconFrames.draw(graphics, font, frameOf(family.memory()), cell.x() + 1, cell.y() + 1, StaffCradleLayout.ICON, 0);
			}
			// The heavy: a lit vein under it.
			if (heavy) graphics.fill(cell.x() + 3, cell.bottom(), cell.right() - 3, cell.bottom() + 1, LIT);
			if (cell.contains(mouseX, mouseY)) graphics.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, HIGHLIGHT);
		}
	}

	private void drawVariants(GuiGraphics graphics, List<Variant> variants, int mouseX, int mouseY) {
		int count = families.size();
		for (int index = 0; index < variants.size() && index < StaffCradleLayout.VARIANTS; index++) {
			Variant variant = variants.get(index);
			Rect cell = StaffCradleLayout.variantCell(count, index).offset(leftPos, topPos);
			graphics.fill(cell.x(), cell.y(), cell.right(), cell.bottom(), WELL);
			ScreenDrawUtils.drawBevelBorder(graphics, cell.x(), cell.y(), cell.w(), cell.h(), BEVEL_DARK,
					variant.chosen() ? LIT : variant.unlocked() ? MemoryIconFrames.BONE_SHADE : BEVEL_LIGHT);
			drawIcon(graphics, variant.memory(), cell.x() + 1, cell.y() + 1, variant.unlocked() ? 1.0F : UNLEARNED_ALPHA);
			if (!variant.unlocked()) drawLock(graphics, variant, cell);
			if (variant.chosen()) graphics.fill(cell.x() + 3, cell.bottom(), cell.right() - 3, cell.bottom() + 1, LIT);
			if (cell.contains(mouseX, mouseY)) graphics.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, HIGHLIGHT);
		}
	}

	/**
	 * A locked variant's marks: its mastery level as pips along the top (one a level) and the Degree it is learned at in
	 * the bottom right corner. The tooltip says both in words.
	 */
	private void drawLock(GuiGraphics graphics, Variant variant, Rect cell) {
		for (int pip = 0; pip < variant.mastery() && pip < 5; pip++) {
			int x = cell.x() + 2 + pip * 3;
			graphics.fill(x, cell.y() + 2, x + 2, cell.y() + 4, MemoryIconFrames.BONE_SHADE);
		}
		String degree = Integer.toString(ManipulationRankGates.minDegreeFor(variant.memory()));
		int w = font.width(degree);
		int x = cell.right() - 2 - w, y = cell.bottom() - 9;
		graphics.fill(x - 1, y - 1, cell.right() - 1, cell.bottom() - 1, BEVEL_DARK);
		graphics.drawString(font, degree, x, y, TEXT_SOFT, false);
	}

	/** The left column's status, paragraph by paragraph, as much as fits. */
	private List<Component> status(LocalPlayer player, List<Variant> variants) {
		List<Component> status = new ArrayList<>();
		status.add(formLine(player, viewed));
		if (viewed == null) {
			status.add(Component.translatable("screen.hemomancy.staff_cradle.plain_blood_line"));
		} else if (families.stream().noneMatch(family -> family.kind() != Kind.VARIANT_ONLY)) {
			status.add(Component.translatable("screen.hemomancy.staff_cradle.no_heavy_known"));
		} else if (heavyEntry(player).isEmpty()) {
			status.add(Component.translatable("screen.hemomancy.staff_cradle.heavy_unchosen"));
		}
		if (viewed != lastActive) status.add(Component.translatable("screen.hemomancy.staff_cradle.not_yet_active"));
		if (highlighted != null) {
			Variant chosen = variants.stream().filter(Variant::chosen).findFirst().orElse(null);
			if (variants.isEmpty()) {
				status.add(Component.translatable("screen.hemomancy.staff_cradle.variant_none", highlighted.getDisplayName()));
			} else if (chosen == null || chosen.memory().getName().equals(highlighted.getName())) {
				status.add(Component.translatable("screen.hemomancy.staff_cradle.plays_as_itself", highlighted.getDisplayName()));
			} else {
				status.add(Component.translatable("screen.hemomancy.staff_cradle.plays_as", highlighted.getDisplayName(),
						chosen.memory().getDisplayName()));
			}
		}
		return status;
	}

	// ── Right: what the Staff does ──

	private void drawMoveset(GuiGraphics graphics, @Nullable LocalPlayer player, int mouseX, int mouseY) {
		Rect column = StaffCradleLayout.RIGHT.offset(leftPos, topPos);
		graphics.fill(column.x(), column.y(), column.right(), column.bottom(), COLUMN);
		ScreenDrawUtils.drawBevelBorder(graphics, column.x(), column.y(), column.w(), column.h(), BEVEL_DARK, BEVEL_LIGHT);
		if (player == null) return;
		int textX = column.x() + StaffCradleLayout.TEXT_INSET, textW = StaffCradleLayout.textWidth(StaffCradleLayout.RIGHT);
		graphics.drawString(font, clip(Component.translatable("screen.hemomancy.staff_cradle.map_title"), textW), textX,
				topPos + StaffCradleLayout.MAP_TITLE_Y + 2, TEXT, false);
		int y = topPos + StaffCradleLayout.NOTE_Y;
		for (FormattedCharSequence line : lines(Component.translatable("screen.hemomancy.staff_cradle.map_note"), textW,
				StaffCradleLayout.NOTE_LINES)) {
			graphics.drawString(font, line, textX, y, TEXT_DIM, false);
			y += StaffCradleLayout.LINE_PITCH;
		}
		BloodManipulation heavy = answeringHeavy(player);
		drawMouseSeam(graphics);
		drawSneakKey(graphics, mouseX, mouseY);
		for (MovesetPreview.Fill fill : MovesetPreview.of(player, viewed, heavy)) {
			drawCell(graphics, player, heavy, fill, mouseX, mouseY);
		}
	}

	/**
	 * The entry whose kit fills the heavy, as the Staff plays it: the heavy family through its chosen variant, or null for
	 * plain blood's whip (which the preview answers as plain blood).
	 */
	@Nullable
	private BloodManipulation answeringHeavy(LocalPlayer player) {
		if (viewed == null) return null;
		BloodManipulation heavy = CradleMoveset.heavy(player, viewed).orElse(null);
		return heavy == null ? null : FamilyEntries.answeringEntry(player, heavy);
	}

	/**
	 * One slot's cell on the map: its input glyph and name on the title line, the memory's icon in the top right corner,
	 * the memory's name under them and its gestures' inputs (or where the answer comes from, or the Degree it is learned
	 * at), all lit when known and dim when not. The two mouse buttons have their outer top corner rounded.
	 */
	private void drawCell(GuiGraphics graphics, LocalPlayer player, @Nullable BloodManipulation heavy, MovesetPreview.Fill fill,
			int mouseX, int mouseY) {
		RowView view = rowView(player, heavy, fill);
		int index = slotIndex(fill.slot());
		Rect cell = StaffCradleLayout.slotCell(index).offset(leftPos, topPos);
		graphics.fill(cell.x(), cell.y(), cell.right(), cell.bottom(), WELL);
		if (cell.contains(mouseX, mouseY)) graphics.fill(cell.x(), cell.y(), cell.right(), cell.bottom(), HIGHLIGHT);
		ScreenDrawUtils.drawBevelBorder(graphics, cell.x(), cell.y(), cell.w(), cell.h(), BEVEL_DARK,
				view.lit() ? MemoryIconFrames.BONE_SHADE : BEVEL_LIGHT);
		if (index == StaffCradleLayout.LIGHT) roundCorner(graphics, cell.x(), cell.y(), 1);
		if (index == StaffCradleLayout.HEAVY) roundCorner(graphics, cell.right() - 1, cell.y(), -1);
		int titleX = cell.x() + StaffCradleLayout.CELL_TITLE_X;
		int titleY = cell.y() + StaffCradleLayout.CELL_TITLE_Y;
		int titleWidth = StaffCradleLayout.cellTitleWidth(index);
		if (fill.slot() == MovesetSlot.MOVE) {
			// The key's name gets what the slot's name leaves of the title line.
			int key = drawKey(graphics, KeyMappings.movesetMove.getTranslatedKeyMessage(), cell.x() + 3, titleY - 2,
					titleWidth + StaffCradleLayout.CELL_TITLE_X - 3 - 8 - 4
							- font.width(Component.translatable(mapKey(fill.slot()))) - 2);
			titleX = cell.x() + 3 + key + 4;
			titleWidth = StaffCradleLayout.cellIcon(cell).x() - titleX - 2;
		} else {
			drawInput(graphics, fill.slot(), view.accent(), cell.x() + 3, titleY - 1);
		}
		graphics.drawString(font, clip(Component.translatable(mapKey(fill.slot())), titleWidth), titleX, titleY,
				view.lit() ? TEXT_SOFT : TEXT_DIM, false);
		Rect icon = StaffCradleLayout.cellIcon(cell);
		graphics.fill(icon.x(), icon.y(), icon.right(), icon.bottom(), PANEL);
		ScreenDrawUtils.drawBevelBorder(graphics, icon.x(), icon.y(), icon.w(), icon.h(), BEVEL_DARK,
				view.lit() ? MemoryIconFrames.BONE_SHADE : BEVEL_LIGHT);
		if (view.owner() != null) {
			drawIcon(graphics, view.owner(), icon.x() + 1, icon.y() + 1, view.lit() ? 1.0F : UNLEARNED_ALPHA);
			if (view.lit()) MemoryIconFrames.draw(graphics, font, frameOf(view.owner()), icon.x() + 1, icon.y() + 1,
					StaffCradleLayout.ICON, 0);
		}
		int width = StaffCradleLayout.cellTextWidth(index);
		int lines = StaffCradleLayout.cellLines(index);
		List<FormattedCharSequence> name = lines(view.name(), width, StaffCradleLayout.NAME_LINES);
		List<FormattedCharSequence> detail = lines(view.detail(), width, lines - name.size());
		int textX = cell.x() + 3;
		int y = cell.y() + StaffCradleLayout.cellTextY(index);
		for (FormattedCharSequence line : name) {
			graphics.drawString(font, line, textX, y, view.lit() ? TEXT : TEXT_DIM, false);
			y += StaffCradleLayout.LINE_PITCH;
		}
		for (FormattedCharSequence line : detail) {
			graphics.drawString(font, line, textX, y, view.lit() ? TEXT_SOFT : TEXT_DIM, false);
			y += StaffCradleLayout.LINE_PITCH;
		}
	}

	/** Rounds a mouse button's outer top corner at ({@code x}, {@code y}), {@code inward} 1 for a left corner, -1 a right. */
	private static void roundCorner(GuiGraphics graphics, int x, int y, int inward) {
		int x0 = Math.min(x, x + inward), x1 = Math.max(x, x + inward) + 1;
		graphics.fill(x0, y, x1, y + 1, COLUMN);
		graphics.fill(x, y + 1, x + 1, y + 2, COLUMN);
	}

	/** The mouse between its two buttons: the seam down the middle and the wheel at its top. */
	private void drawMouseSeam(GuiGraphics graphics) {
		Rect seam = StaffCradleLayout.mouseSeam().offset(leftPos, topPos);
		int cx = seam.x() + seam.w() / 2;
		graphics.fill(cx - 1, seam.y() + 2, cx + 1, seam.bottom(), MemoryIconFrames.IRON);
		graphics.fill(seam.x(), seam.y() + 6, seam.right(), seam.y() + 17, MemoryIconFrames.BONE_SHADE);
		graphics.fill(cx - 1, seam.y() + 7, cx + 1, seam.y() + 16, MemoryIconFrames.IRON);
		graphics.fill(cx - 1, seam.y() + 9, cx + 1, seam.y() + 10, TEXT_DIM);
		graphics.fill(cx - 1, seam.y() + 12, cx + 1, seam.y() + 13, TEXT_DIM);
	}

	/** Beside the guard: the sneak key it is held with, its name on the key, and a lead into the guard's cell. */
	private void drawSneakKey(GuiGraphics graphics, int mouseX, int mouseY) {
		Rect area = StaffCradleLayout.sneakKey().offset(leftPos, topPos);
		Component key = minecraft.options.keyShift.getTranslatedKeyMessage();
		int keyWidth = Math.min(area.w() - 10, font.width(key) + 8);
		int keyX = area.x() + (area.w() - keyWidth) / 2;
		int keyY = area.y() + area.h() / 2 - 12;
		graphics.drawString(font, clip(Component.translatable("screen.hemomancy.staff_cradle.map.sneak"), area.w() - 4),
				area.x() + 3, area.y() + StaffCradleLayout.CELL_TITLE_Y, TEXT_SOFT, false);
		drawKey(graphics, key, keyX, keyY, keyWidth - 8);
		// The lead: from the key, under it and across into the guard's cell, which it is held with.
		int leadY = keyY + 18;
		graphics.fill(keyX + keyWidth / 2, keyY + 13, keyX + keyWidth / 2 + 1, leadY, MemoryIconFrames.BONE_SHADE);
		graphics.fill(keyX + keyWidth / 2, leadY, area.right() + StaffCradleLayout.MAP_GAP, leadY + 1, MemoryIconFrames.BONE_SHADE);
		graphics.drawString(font, PLUS, area.right() - 7, leadY - 9, TEXT_SOFT, false);
		if (area.contains(mouseX, mouseY)) graphics.fill(area.x(), area.y(), area.right(), area.bottom(), HIGHLIGHT);
	}

	/** A key cap with {@code key} on it, at most {@code maxText} wide; returns the cap's width. */
	private int drawKey(GuiGraphics graphics, Component key, int x, int y, int maxText) {
		FormattedCharSequence text = clip(key, maxText);
		int width = font.width(text) + 8;
		graphics.fill(x, y, x + width, y + 13, MemoryIconFrames.BONE_SHADE);
		graphics.fill(x + 1, y + 1, x + width - 1, y + 11, MemoryIconFrames.IRON);
		graphics.fill(x + 1, y + 11, x + width - 1, y + 12, BEVEL_DARK);
		graphics.drawString(font, text, x + 4, y + 2, TEXT, false);
		return width;
	}

	/**
	 * The slot's input, drawn small before its name as the input map shows it: the mouse with its left button lit for the
	 * light strike and its right for the heavy (its left marked too when the heavy has an accent), the right with the
	 * sneak bar under it for the guard.
	 */
	private static void drawInput(GuiGraphics graphics, MovesetSlot slot, boolean accent, int x, int y) {
		graphics.fill(x + 1, y, x + 7, y + 9, MemoryIconFrames.BONE_SHADE);
		graphics.fill(x + 2, y + 1, x + 6, y + 8, MemoryIconFrames.IRON);
		graphics.fill(x + 1, y + 4, x + 7, y + 5, MemoryIconFrames.BONE_SHADE);
		if (slot == MovesetSlot.LIGHT) graphics.fill(x + 2, y + 1, x + 4, y + 4, LIT);
		else graphics.fill(x + 4, y + 1, x + 6, y + 4, LIT);
		if (accent) graphics.fill(x + 2, y + 2, x + 3, y + 3, TEXT);
		if (slot == MovesetSlot.GUARD) graphics.fill(x, y + 9, x + 8, y + 10, LIT);
	}

	// ── Text and icons ──

	/** {@code text} wrapped to {@code width}, at most {@code max} lines, the last cut with an ellipsis when it runs on. */
	private List<FormattedCharSequence> lines(Component text, int width, int max) {
		List<FormattedCharSequence> out = new ArrayList<>();
		if (max <= 0) return out;
		List<FormattedText> parts = font.getSplitter().splitLines(text, width, Style.EMPTY);
		for (int index = 0; index < parts.size() && index < max; index++) {
			FormattedText part = parts.get(index);
			if (index == max - 1 && parts.size() > max) {
				part = FormattedText.composite(font.substrByWidth(part, Math.max(0, width - font.width(ELLIPSIS))), ELLIPSIS);
			}
			out.add(Language.getInstance().getVisualOrder(part));
		}
		return out;
	}

	private static ResourceLocation temperIcon(EnumBloodTemper temper) {
		return Hemomancy.rloc("textures/gui/scriptorium/" + temper.name().toLowerCase(Locale.ROOT) + ".png");
	}

	private static void blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, float alpha) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
		graphics.blit(texture, x, y, 16, 16, 0F, 0F, 16, 16, 16, 16);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}

	private void drawIcon(GuiGraphics graphics, BloodManipulation memory, int x, int y, float alpha) {
		String id = memory.getName();
		Optional<ResourceLocation> crest = Moveset.heavyFamily(ManipulationInit.getByName(id)) ? MemoryIconFrames.crest(id)
				: Optional.empty();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
		if (crest.isPresent()) {
			graphics.blit(crest.get(), x, y, 16, 16, 0F, 0F, 16, 16, 16, 16);
		} else {
			graphics.blit(ManipulationIconResolver.base(id), x, y, 16, 16, 0F, 0F, 16, 16, 16, 16);
			graphics.blit(ManipulationIconResolver.overlay(id), x, y, 16, 16, 0F, 0F, 16, 16, 16, 16);
		}
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.disableBlend();
	}

	private MemoryIconFrames.Frame frameOf(BloodManipulation memory) {
		MemoryIconFrames.Frame frame = MemoryIconFrames.frameFor(memory, minecraft.player);
		return frame.withForms(Moveset.choosesVariant(memory.getName()));
	}

	private void drawWrapped(GuiGraphics graphics, Component text, int x, int y, int width, int colour, boolean centred, int max) {
		int line = 0;
		for (FormattedCharSequence part : lines(text, width, max)) {
			int at = centred ? x + (width - font.width(part)) / 2 : x;
			graphics.drawString(font, part, at, y + line * StaffCradleLayout.LINE_PITCH, colour, false);
			line++;
		}
	}

	/** {@code text} as it fits {@code width}, cut with an ellipsis when it runs over; the tooltip carries it whole. */
	private FormattedCharSequence clip(Component text, int width) {
		if (font.width(text) <= width) return text.getVisualOrderText();
		int room = Math.max(0, width - font.width(ELLIPSIS));
		return Language.getInstance().getVisualOrder(FormattedText.composite(font.substrByWidth(text, room), ELLIPSIS));
	}

	// ── What each part shows ──

	/**
	 * One slot's cell: the memory that answers it (or plain blood), lit when known; its inputs, or where the answer comes
	 * from when the slot has no gestures of its own, or the Degree it is learned at; and its tooltip.
	 */
	private RowView rowView(LocalPlayer player, @Nullable BloodManipulation heavy, MovesetPreview.Fill fill) {
		MovesetPreview.Answer designed = fill.designed();
		BloodManipulation owner = designed.owner();
		MovesetSlot slot = fill.slot();
		boolean lit = designed.known() || designed.source() == MovesetPreview.Source.WEAPON;
		Component name = owner != null ? owner.getDisplayName() : Component.translatable("hud.hemomancy.moveset.plain_blood");
		List<MovesetGesture> rows = switch (designed.source()) {
			case FAMILY -> heavy == null ? List.of() : Moveset.gestures(heavy, slot);
			case SCHOOL -> Moveset.gestures(owner, slot);
			case PLAIN -> Moveset.plainGestures(slot);
			case WEAPON -> List.of();
		};
		String source = designed.source().name().toLowerCase(Locale.ROOT);
		Component detail;
		if (!lit && owner != null) {
			detail = Component.translatable("screen.hemomancy.staff_cradle.degree", ManipulationRankGates.minDegreeFor(owner));
		} else if (!rows.isEmpty()) {
			detail = inputs(rows);
		} else {
			detail = Component.translatable("screen.hemomancy.staff_cradle.source_line." + source);
		}
		List<Component> tooltip = new ArrayList<>();
		tooltip.add(Component.translatable("screen.hemomancy.staff_cradle.slot_input", Component.translatable(slotKey(slot)),
				Component.translatable(inputKey(slot))).withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("screen.hemomancy.staff_cradle.answered_by", name,
				Component.translatable("screen.hemomancy.staff_cradle.source." + source)).withStyle(ChatFormatting.WHITE));
		if (!rows.isEmpty()) tooltip.addAll(GestureLines.of(player, rows));
		if (!lit && owner != null) {
			tooltip.add(Component.translatable("screen.hemomancy.staff_cradle.learned_at",
					ManipulationRankGates.minDegreeFor(owner)).withStyle(ChatFormatting.DARK_GRAY));
			MovesetPreview.Answer now = fill.now();
			Component meanwhile = now.owner() != null ? now.owner().getDisplayName()
					: Component.translatable("hud.hemomancy.moveset.plain_blood");
			tooltip.add(Component.translatable("screen.hemomancy.staff_cradle.meanwhile", meanwhile).withStyle(ChatFormatting.GRAY));
		}
		boolean accent = rows.stream().anyMatch(row -> row.gesture() == MovesetGesture.Gesture.ACCENT);
		return new RowView(owner, name, detail, lit, accent, tooltip);
	}

	/** The distinct inputs of a slot's gestures, in the order the kit declares them: "Hold · Release · Accent". */
	private static Component inputs(List<MovesetGesture> rows) {
		MutableComponent joined = null;
		Set<MovesetGesture.Gesture> seen = new LinkedHashSet<>();
		for (MovesetGesture row : rows) {
			if (!seen.add(row.gesture())) continue;
			Component input = Component.translatable(row.gesture().langKey());
			joined = joined == null ? input.copy() : Component.translatable("screen.hemomancy.staff_cradle.join", joined, input);
		}
		return joined == null ? Component.empty() : joined;
	}

	/**
	 * The highlighted family's real variants: its baseline, then each form or offer that changes what it does when chosen
	 * ({@link Moveset#isChoice}). Empty when it has none.
	 */
	private List<Variant> variants(LocalPlayer player) {
		String baselineId = highlighted.getName();
		if (!Moveset.choosesVariant(baselineId)) return List.of();
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		String chosen = chosenVariant(player, known, baselineId);
		List<String> ids = new ArrayList<>();
		ids.add(baselineId);
		for (ManipulationFormDefinition form : FamilyEntries.forms(baselineId)) {
			if (Moveset.isChoice(baselineId, form.id())) ids.add(form.id());
		}
		for (String offer : Moveset.offers(highlighted)) if (!ids.contains(offer)) ids.add(offer);
		List<Variant> variants = new ArrayList<>();
		for (String id : ids) {
			BloodManipulation memory = ManipulationInit.getByName(id);
			if (memory == null) continue;
			variants.add(new Variant(memory, id.equals(chosen), known.isManipulationAvailable(memory),
					ManipulationFamilyRegistry.form(id).map(ManipulationFormDefinition::requiredLevel).orElse(0)));
		}
		return variants;
	}

	/** The variant the family answers with now: a chosen offer, else {@link Moveset#variant}. */
	private static String chosenVariant(LocalPlayer player, IKnownManipulations known, String baselineId) {
		String stored = known.getFamilyVariant(baselineId);
		BloodManipulation baseline = ManipulationInit.getByName(baselineId);
		if (stored != null && !stored.isBlank() && Moveset.offers(baseline).contains(stored)) return stored;
		return Moveset.variant(player, baselineId);
	}

	/** The slot's place on the map: {@link StaffCradleLayout#LIGHT} to {@link StaffCradleLayout#MOVE}. */
	private static int slotIndex(MovesetSlot slot) {
		for (int index = 0; index < SLOT_ORDER.length; index++) if (SLOT_ORDER[index] == slot) return index;
		return 0;
	}

	private static String mapKey(MovesetSlot slot) {
		return "screen.hemomancy.staff_cradle.map." + slot.name().toLowerCase(Locale.ROOT);
	}

	private static String slotKey(MovesetSlot slot) {
		return "screen.hemomancy.staff_cradle.slot." + slot.name().toLowerCase(Locale.ROOT);
	}

	private static String inputKey(MovesetSlot slot) {
		return "screen.hemomancy.staff_cradle.input." + slot.name().toLowerCase(Locale.ROOT);
	}

	// ── Tooltips ──

	private List<Component> tooltipAt(int mouseX, int mouseY) {
		double x = mouseX - leftPos, y = mouseY - topPos;
		LocalPlayer player = minecraft.player;
		if (player == null || !menu.getCarried().isEmpty()) return List.of();
		int temper = temperIndexAt(x, y);
		if (temper >= 0) return temperTooltip(player, temperAt(temper));
		Family family = familyAt(x, y);
		if (family != null) return familyTooltip(player, family);
		if (highlighted != null) {
			List<Variant> variants = variants(player);
			int index = variantIndexAt(variants, x, y);
			if (index >= 0) return variantTooltip(variants.get(index));
		}
		BloodManipulation heavy = answeringHeavy(player);
		boolean sneak = StaffCradleLayout.sneakKey().contains(x, y);
		for (MovesetPreview.Fill fill : MovesetPreview.of(player, viewed, heavy)) {
			int index = slotIndex(fill.slot());
			if (StaffCradleLayout.slotCell(index).contains(x, y) || sneak && index == StaffCradleLayout.GUARD) {
				return rowView(player, heavy, fill).tooltip();
			}
		}
		return List.of();
	}

	private List<Component> temperTooltip(LocalPlayer player, @Nullable EnumBloodTemper temper) {
		List<Component> lines = new ArrayList<>();
		lines.add((temper == null ? Component.translatable("hud.hemomancy.moveset.plain_blood") : BloodManipulation.temperName(temper))
				.copy().withStyle(ChatFormatting.WHITE));
		if (temper == null) lines.add(Component.translatable("screen.hemomancy.staff_cradle.plain_blood_line").withStyle(ChatFormatting.GRAY));
		else if (!knowsAnything(player, temper)) {
			lines.add(Component.translatable("screen.hemomancy.staff_cradle.temper_unknown").withStyle(ChatFormatting.GRAY));
		}
		lines.add(formLine(player, temper).copy().withStyle(ChatFormatting.GRAY));
		lines.add(Component.translatable(temper == lastActive ? "screen.hemomancy.staff_cradle.temper_active"
				: "screen.hemomancy.staff_cradle.temper_choose").withStyle(ChatFormatting.DARK_GRAY));
		return lines;
	}

	/**
	 * {@code temper}'s weapon form, the one G flicks out of the Staff while that Temper is set here: named with G's key
	 * once learned, named with how to get it while it is still to be grafted, none for plain blood. Mortem's form stays
	 * unnamed until it is the player's (the owner's answer, 2026-11-28: it stays endgame and a mystery). A seated Staff
	 * whose fitting overrides the form (the Whalesong Scrimshaw's Living Harpoon) names that form for every Temper.
	 */
	private Component formLine(LocalPlayer player, @Nullable EnumBloodTemper temper) {
		StaffCradleBlockEntity cradle = menu.cradle();
		String override = cradle == null ? null : LivingStaffFittingHelper.formOverride(cradle.seatedStaff());
		if (override != null) {
			return Component.translatable("screen.hemomancy.staff_cradle.form.fitting",
					new ItemStack(LivingStaffWeaponFormHelper.itemForForm(override)).getHoverName(),
					KeyMappings.movesetFlick.getTranslatedKeyMessage());
		}
		Optional<FormFlickRules.Form> row = FormFlickRules.formFor(temper);
		if (row.isEmpty()) return Component.translatable("screen.hemomancy.staff_cradle.form.none");
		BloodManipulation form = ManipulationInit.getByName(row.get().manipulation());
		boolean known = form != null && Moveset.knows(player, form);
		if (!known && FormFlickRules.VEILED.equals(row.get().unlearnedReason())) {
			return Component.translatable("screen.hemomancy.staff_cradle.form.none_yet");
		}
		Component name = new ItemStack(LivingStaffWeaponFormHelper.itemForForm(row.get().manipulation())).getHoverName();
		return known
				? Component.translatable("screen.hemomancy.staff_cradle.form.known", name, KeyMappings.movesetFlick.getTranslatedKeyMessage())
				: Component.translatable("screen.hemomancy.staff_cradle.form.graft", name);
	}

	private List<Component> familyTooltip(LocalPlayer player, Family family) {
		List<Component> lines = new ArrayList<>();
		lines.add(family.memory().getDisplayName().copy().withStyle(ChatFormatting.WHITE));
		String hint = switch (family.kind()) {
			case WHIP -> isHeavy(player, family.memory()) ? "screen.hemomancy.staff_cradle.plain_whip_heavy"
					: "screen.hemomancy.staff_cradle.plain_whip_choose";
			case HEAVY -> isHeavy(player, family.memory()) ? "screen.hemomancy.staff_cradle.family_heavy"
					: "screen.hemomancy.staff_cradle.family_choose";
			case VARIANT_ONLY -> "screen.hemomancy.staff_cradle.family_variant_only";
		};
		lines.add(Component.translatable(hint).withStyle(ChatFormatting.GRAY));
		return lines;
	}

	private List<Component> variantTooltip(Variant variant) {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("screen.hemomancy.staff_cradle.variant").withStyle(ChatFormatting.GOLD));
		lines.add(variant.memory().getDisplayName().copy().withStyle(variant.unlocked() ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY));
		if (!variant.unlocked()) {
			int degree = ManipulationRankGates.minDegreeFor(variant.memory());
			lines.add((variant.mastery() > 0
					? Component.translatable("moveset.hemomancy.gesture_locked.form", degree, variant.mastery())
					: Component.translatable("moveset.hemomancy.gesture_locked", degree)).withStyle(ChatFormatting.DARK_GRAY));
		} else {
			lines.add(Component.translatable(variant.chosen() ? "screen.hemomancy.staff_cradle.variant_chosen"
					: "screen.hemomancy.staff_cradle.variant_choose").withStyle(ChatFormatting.GRAY));
		}
		return lines;
	}

	// ── Input ──

	/** The Temper cell under panel point ({@code x}, {@code y}), or -1. */
	private static int temperIndexAt(double x, double y) {
		for (int index = 0; index < StaffCradleLayout.TEMPERS; index++) {
			if (StaffCradleLayout.temperCell(index).contains(x, y)) return index;
		}
		return -1;
	}

	@Nullable
	private Family familyAt(double x, double y) {
		for (int index = 0; index < families.size(); index++) {
			if (StaffCradleLayout.familyCell(index).contains(x, y)) return families.get(index);
		}
		return null;
	}

	private int variantIndexAt(List<Variant> variants, double x, double y) {
		for (int index = 0; index < variants.size() && index < StaffCradleLayout.VARIANTS; index++) {
			if (StaffCradleLayout.variantCell(families.size(), index).contains(x, y)) return index;
		}
		return -1;
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		double x = mouseX - leftPos, y = mouseY - topPos;
		LocalPlayer player = minecraft.player;
		if (button == 0 && player != null && menu.getCarried().isEmpty()) {
			int temperIndex = temperIndexAt(x, y);
			if (temperIndex >= 0) {
				EnumBloodTemper temper = temperAt(temperIndex);
				if (temper != lastActive) PacketHandler.sendToServer(CradleMovesetPacket.temper(temper));
				if (temper != viewed) highlighted = null;
				viewed = temper;
				rebuild();
				return true;
			}
			Family family = familyAt(x, y);
			if (family != null) {
				highlighted = family.memory();
				// Choosing a heavy makes its Temper the Staff's too, so what the screen shows is what the Staff does.
				if (family.kind() != Kind.VARIANT_ONLY && viewed != null && (!isHeavy(player, family.memory()) || viewed != lastActive)) {
					PacketHandler.sendToServer(CradleMovesetPacket.activate(viewed, family.memory().getName()));
				}
				return true;
			}
			if (highlighted != null) {
				List<Variant> variants = variants(player);
				int index = variantIndexAt(variants, x, y);
				if (index >= 0) {
					Variant variant = variants.get(index);
					if (variant.unlocked() && !variant.chosen()) {
						String baselineId = highlighted.getName();
						String formId = variant.memory().getName().equals(baselineId) ? "" : variant.memory().getName();
						PacketHandler.sendToServer(new ChooseFamilyVariantPacket(baselineId, formId));
					}
					return true;
				}
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	// ── Records ──

	/** How a family is listed: plain blood's whip (Animus), a heavy family, or a family listed for its variant alone. */
	private enum Kind { WHIP, HEAVY, VARIANT_ONLY }

	private record Family(BloodManipulation memory, Kind kind) {
		Family {
			Objects.requireNonNull(memory);
		}
	}

	private record RowView(@Nullable BloodManipulation owner, Component name, Component detail, boolean lit, boolean accent,
			List<Component> tooltip) {
	}

	private record Variant(BloodManipulation memory, boolean chosen, boolean unlocked, int mastery) {
	}
}
