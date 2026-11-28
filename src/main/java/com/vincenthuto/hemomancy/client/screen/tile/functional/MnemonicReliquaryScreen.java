package com.vincenthuto.hemomancy.client.screen.tile.functional;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.screen.manips.ManipulationIconResolver;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.*;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.memories.BloodMemoryItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.ferric.ConjurationManip;
import com.vincenthuto.hemomancy.common.menu.tile.functional.MnemonicReliquaryMenu;
import com.vincenthuto.hemomancy.common.network.PacketHandler;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.EquipManipulationPacket;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import com.vincenthuto.hemomancy.client.screen.skilltree.harbinger.VeinBackgroundRenderer;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryIconFrames;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.util.HemoText;

/**
 * The open casket holds the Temper drawers and the preserved Noetic relic.
 * Its front plate lays out Thelemic tinctures beside the vascular regions they serve.
 *
 * <p>One job (the owner's correction, 2026-11-27): equipping the radial, the memories the player selects there and
 * casts with R. The drawers list what the Reliquary can equip ({@link ReliquaryPool}: memories with an R cast, tools
 * chosen by selection); the relic holds what is equipped against the radial's slots ({@link EntryEquip#used}). Nothing
 * here is bound to a key, and nothing here sets the Staff's moveset: its Temper, its heavy family and a family's variant
 * are the Staff Cradle's. A Living weapon form is never here: it is known, not equipped, and G flicks the Cradle
 * Temper's form (weapon forms in the moveset, 2026-11-28).
 */
public class MnemonicReliquaryScreen extends AbstractContainerScreen<MnemonicReliquaryMenu> {

	private static final ResourceLocation ATLAS = Hemomancy.rloc("textures/gui/mnemonic_reliquary.png");
	private static final int ATLAS_WIDTH = 424;
	private static final int ATLAS_HEIGHT = 512;
	private static final int GUI_WIDTH = 424;
	private static final int GUI_HEIGHT = 344;
	private static final int ICON_SIZE = 16;
	private static final int SCREEN_PADDING = 8;

	// Casket layout in unscaled panel pixels.
	private static final int EAVE_BOTTOM = 42;
	private static final int WALL_W = 104;
	private static final int FRONT_TOP = 174;
	private static final int PLINTH_TOP = 310;
	private static final int BRAIN_CY = 106;
	private static final int BRAIN_RX = 77;
	private static final int BRAIN_RY = 46;
	private static final int SOCKET_RX = 61;
	private static final int SOCKET_RY = 34;
	private static final int VASCULAR_CENTER = GUI_WIDTH / 2 + 7;
	private static final int TINCTURE_X = WALL_W + 23;
	private static final int VASCULAR_LABEL_X = VASCULAR_CENTER + 52;
	private static final int DRAWER_LABEL_H = 12;
	private static final int DRAWER_GAP = 4;
	private static final EnumBloodTemper[] LEFT_WALL = { EnumBloodTemper.ANIMUS, EnumBloodTemper.FLAMMEUS,
			EnumBloodTemper.DUCTILIS, EnumBloodTemper.LUX };
	private static final EnumBloodTemper[] RIGHT_WALL = { EnumBloodTemper.MORTEM, EnumBloodTemper.CONGEATIO,
			EnumBloodTemper.FERRIC, EnumBloodTemper.TENEBRIS };
	private static final VascularNode[] VASCULAR_NODES = {
			new VascularNode(EnumVeinSections.HEAD, VASCULAR_CENTER, 200),
			new VascularNode(EnumVeinSections.HEART, VASCULAR_CENTER - 8, 223),
			new VascularNode(EnumVeinSections.ARMS, VASCULAR_CENTER + 37, 246),
			new VascularNode(EnumVeinSections.BODY, VASCULAR_CENTER, 269),
			new VascularNode(EnumVeinSections.LEGS, VASCULAR_CENTER + 9, 292)
	};

	// Text and live accents use the same colors as the painted atlas.
	private static final int BONE = 0xFFD4C4A6;
	private static final int BONE_PALE = 0xFFE2D4B8;
	private static final int BONE_SHADE = 0xFF9C8C70;
	private static final int LACQUER_DEEP = 0xFF5C0C18;
	private static final int CAVITY = 0xFF220E12;
	private static final int VEIN_DIM = 0xFF5A2228;
	private static final int VEIN_CORE = 0xFFEC3440;
	private static final int VEIN_HOT = 0xFFFFAA96;
	/** The shade over a memory listed only while the plinth's toggle is on: one that is also part of a moveset. */
	private static final int MOVESET_MEMORY_SHADE = 0x66220E12;
	/** The plinth's toggle, in unscaled panel pixels: between the plinth's two inner bone brackets. */
	private static final int TOGGLE_LEFT = 150;
	private static final int TOGGLE_RIGHT = 274;
	private static final int TOGGLE_TOP = 314;
	private static final int TOGGLE_H = 14;

	/**
	 * Whether the drawers also list the memories that can go on the radial for their own R cast but are also part of a
	 * moveset: families, their forms, the base kit and school moves (the owner's ruling, 2026-11-27: by default the
	 * drawers show only the memories whose one use is their R cast, so the default view stays calm). Off by default;
	 * kept for the game's session, not saved.
	 */
	private static boolean showMovesetMemories;

	private final VeinBackgroundRenderer veins = new VeinBackgroundRenderer(VeinBackgroundRenderer.Style.CRIMSON);
	private int guiLeft;
	private int guiTop;
	private int currentGuiWidth = GUI_WIDTH;
	private int currentGuiHeight = GUI_HEIGHT;
	private int currentIconSize = ICON_SIZE;
	private float currentLayoutScale = 1.0F;
	private float animTime = 0f;

	private final Map<String, ItemStack> manipItemCache = new HashMap<>();
	private final Map<EnumBloodTemper, List<BloodManipulation>> temperGroups = new LinkedHashMap<>();
	private List<BloodManipulation> equippedManips = new ArrayList<>();
	private List<ThelemicMemory> knownThelemicMemories = new ArrayList<>();
	private List<ThelemicMemory> preparedThelemicMemories = new ArrayList<>();
	private List<ThelemicMemory> equippedThelemicMemories = new ArrayList<>();
	private Set<String> equippedNames = new HashSet<>();
	private int maxSlots;
	/** How many moveset memories the drawers leave out while the toggle is off. */
	private int hiddenMovesetMemories;
	/** The radial's slots in use: every equipped Noetic and Thelemic memory. */
	private int reliquaryUsed;

	private BloodManipulation draggingManip;
	private ThelemicMemory draggingThelemicMemory;

	private final List<ManipIcon> knownIcons = new ArrayList<>();
	private final List<ManipIcon> equippedIcons = new ArrayList<>();
	private final List<int[]> emptySockets = new ArrayList<>();
	private final List<PreparedThelemicIcon> preparedThelemicIcons = new ArrayList<>();
	private final List<Drawer> drawers = new ArrayList<>();
	private int refreshTicker;

	public MnemonicReliquaryScreen(MnemonicReliquaryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageWidth = GUI_WIDTH;
		this.imageHeight = GUI_HEIGHT;
	}

	@Override
	protected void init() {
		updateScaledLayout();
		super.init();
		updateScaledLayout();

		buildItemCache();
		refreshCapabilityData();
		buildLayout();
	}

	private void updateScaledLayout() {
		this.currentLayoutScale = fitScale(this.width, this.height);
		this.currentGuiWidth = Math.max(1, Math.round(GUI_WIDTH * currentLayoutScale));
		this.currentGuiHeight = Math.max(1, Math.round(GUI_HEIGHT * currentLayoutScale));
		this.currentIconSize = Math.max(10, Math.round(ICON_SIZE * currentLayoutScale));
		this.imageWidth = currentGuiWidth;
		this.imageHeight = currentGuiHeight;
		this.guiLeft = Math.max(SCREEN_PADDING, (this.width - currentGuiWidth) / 2);
		this.guiTop = Math.max(SCREEN_PADDING, (this.height - currentGuiHeight) / 2);
		this.leftPos = this.guiLeft;
		this.topPos = this.guiTop;
	}

	private static float fitScale(int screenWidth, int screenHeight) {
		int availableWidth = Math.max(1, screenWidth - SCREEN_PADDING * 2);
		int availableHeight = Math.max(1, screenHeight - SCREEN_PADDING * 2);
		float fit = Math.min(availableWidth / (float) GUI_WIDTH, availableHeight / (float) GUI_HEIGHT);
		return Math.min(1.0F, fit);
	}

	private int scaled(int value) {
		return Math.max(1, Math.round(value * currentLayoutScale));
	}

	/** Panel x in screen pixels. */
	private int px(int value) {
		return guiLeft + Math.round(value * currentLayoutScale);
	}

	/** Panel y in screen pixels. */
	private int py(int value) {
		return guiTop + Math.round(value * currentLayoutScale);
	}

	private void buildItemCache() {
		manipItemCache.clear();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item instanceof BloodMemoryItem memItem) {
				BloodManipulation manip = memItem.getManip();
				if (manip != null) {
					manipItemCache.put(manip.getName(), new ItemStack(item));
				}
			}
		}
	}

	private void refreshCapabilityData() {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;

		maxSlots = ManipSlotHelper.getMaxSlots(player);
		equippedManips.clear();
		knownThelemicMemories.clear();
		preparedThelemicMemories.clear();
		equippedThelemicMemories.clear();
		equippedNames.clear();
		temperGroups.clear();
		for (EnumBloodTemper tend : EnumBloodTemper.values()) temperGroups.put(tend, new ArrayList<>());

		var known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = known.getEquippedManipNames();
		equippedNames.addAll(equipped);
		reliquaryUsed = EntryEquip.used(known);
		hiddenMovesetMemories = 0;

		// The memories whose one use is their R cast; with the plinth's toggle on, every moveset memory that can go on the
		// radial too, each on its own (a family's forms beside it, no fan).
		Set<String> listed = new HashSet<>();
		for (BloodManipulation manip : known.getKnownManips().keySet()) {
			if (manip == null || !known.isManipulationAvailable(manip)) continue;
			if (ManipulationEquipHelper.isFixedMechanicalManip(manip.getName())) {
				continue;
			}
			BloodManipulation registered = ManipulationInit.getByName(manip.getName());
			if (registered == null || !onTheRadial(registered) || !listed.add(registered.getName())) continue;
			if (!showMovesetMemories && !castOnlyWithR(registered)) {
				hiddenMovesetMemories++;
				continue;
			}
			EnumBloodTemper tend = registered.getTend();
			if (tend != null && temperGroups.containsKey(tend)) {
				temperGroups.get(tend).add(registered);
			}
		}

		// The relic holds what the radial carries: every equipped entry.
		ManipulationWheelOrder.resolve(known.getManipList(), equipped).stream()
				.map(ManipulationWheelOrder.Entry::manipulation)
				.filter(manip -> !LivingStaffWeaponFormRules.isStaffWeaponFormManip(manip.getName()))
				.forEach(equippedManips::add);
		var thelemicState = HemoCapabilityAccess.thelemicMemory(player);
		knownThelemicMemories.addAll(thelemicState.knownMemories());
		knownThelemicMemories.sort(Comparator.comparingInt(Enum::ordinal));
		for (ThelemicMemory memory : knownThelemicMemories) {
			if (thelemicState.reserveTicks(memory) > 0) {
				preparedThelemicMemories.add(memory);
			}
			if (equippedNames.contains(MemorySlotRef.thelemicMemory(memory).storageKey())) {
				equippedThelemicMemories.add(memory);
			}
		}

		// The memories cast only with R first, then families with their forms, then base-kit and school moves.
		for (List<BloodManipulation> list : temperGroups.values()) {
			list.sort(Comparator.comparingInt(MnemonicReliquaryScreen::drawerOrder)
					.thenComparingInt(MnemonicReliquaryScreen::familyRank)
					.thenComparing(m -> ManipulationFamilyRegistry.baselineId(m.getName()))
					.thenComparing(m -> FamilyEntries.form(m.getName()))
					.thenComparingInt(m -> m.getRank().ordinal()));
		}
	}

	/** Whether the Reliquary lists {@code registered}: it can be equipped onto the radial. */
	private static boolean onTheRadial(BloodManipulation registered) {
		return ReliquaryPool.equippable(MemorySlotRef.manipulation(registered.getName()));
	}

	/** A memory whose one use is its R cast: the drawers' default list. */
	private static boolean castOnlyWithR(BloodManipulation manip) {
		return drawerOrder(manip) == 0;
	}

	/** Whether the drawers also list the moveset memories that can go on the radial. */
	public static boolean showsMovesetMemories() {
		return showMovesetMemories;
	}

	/** Sets the plinth's toggle, as clicking it does; the review client uses it to stage a still. */
	public void showMovesetMemories(boolean show) {
		showMovesetMemories = show;
		refreshCapabilityData();
		buildLayout();
	}

	private static int drawerOrder(BloodManipulation manip) {
		if (FamilyEntries.form(manip.getName())) return 1;
		return ReliquaryPool.role(manip).map(role -> switch (role) {
			case CASTS -> 0;
			case FAMILY -> 1;
			default -> 2;
		}).orElse(2);
	}

	/** A family's forms sort under their family's own rank, so they sit together. */
	private static int familyRank(BloodManipulation manip) {
		BloodManipulation baseline = ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(manip.getName()));
		return (baseline != null ? baseline : manip).getRank().ordinal();
	}

	private void buildLayout() {
		knownIcons.clear();
		equippedIcons.clear();
		emptySockets.clear();
		preparedThelemicIcons.clear();
		drawers.clear();

		layoutWall(LEFT_WALL, 0);
		layoutWall(RIGHT_WALL, GUI_WIDTH - WALL_W);
		layoutTinctures();
		layoutSockets();
	}

	private static int guiScale() {
		return Math.max(1, (int) Minecraft.getInstance().getWindow().getGuiScale());
	}

	/**
	 * Stacks a drawer per Temper down one side wall. Each drawer is as tall as its memories need and the spare height
	 * is shared out; a wall that cannot hold its memories at full size draws its icons smaller, never past its foot.
	 */
	private void layoutWall(EnumBloodTemper[] tempers, int wallX) {
		int innerLeft = px(wallX + 8);
		int innerWidth = px(wallX + WALL_W - 8) - innerLeft;
		int top = py(EAVE_BOTTOM + 6);
		int bottom = py(PLINTH_TOP - 6);
		int labelH = scaled(DRAWER_LABEL_H);
		int gap = scaled(DRAWER_GAP);
		int iconGap = scaled(2);
		int pad = scaled(3);

		// The memories cast only with R first; what the toggle adds starts a row of its own under them.
		int[] firsts = new int[tempers.length];
		int[] seconds = new int[tempers.length];
		for (int t = 0; t < tempers.length; t++) {
			for (BloodManipulation manip : temperGroups.getOrDefault(tempers[t], Collections.emptyList())) {
				if (castOnlyWithR(manip)) firsts[t]++;
				else seconds[t]++;
			}
		}

		int size = currentIconSize;
		int minSize = Math.max(8, Math.round(currentIconSize * 0.55F));
		int cols;
		int needed;
		while (true) {
			int step = size + iconGap;
			cols = Math.max(1, (innerWidth - pad * 2 + iconGap) / step);
			needed = gap * (tempers.length - 1);
			for (int t = 0; t < tempers.length; t++) {
				needed += labelH + pad * 2 + drawerRows(firsts[t], seconds[t], cols) * step + split(firsts[t], seconds[t]);
			}
			if (needed <= bottom - top || size <= minSize) break;
			size--;
		}
		int step = size + iconGap;
		int spare = Math.max(0, (bottom - top) - needed) / tempers.length;

		int y = top;
		for (int t = 0; t < tempers.length; t++) {
			EnumBloodTemper tend = tempers[t];
			int rows = drawerRows(firsts[t], seconds[t], cols);
			int split = split(firsts[t], seconds[t]);
			int height = labelH + pad * 2 + rows * step + split + spare;
			int gridLeft = innerLeft + pad;
			int gridTop = y + labelH + pad;
			int firstRows = (firsts[t] + cols - 1) / cols;
			// The toggle's rows start a little lower, under a dotted line clear of the R-cast rims and tabs above.
			int divider = split > 0 ? gridTop + firstRows * step + split - scaled(2) : -1;
			drawers.add(new Drawer(tend, innerLeft, y, innerWidth, height, divider));

			List<BloodManipulation> entries = temperGroups.getOrDefault(tend, Collections.emptyList());
			for (int i = 0; i < entries.size(); i++) {
				boolean second = i >= firsts[t];
				int at = second ? i - firsts[t] : i;
				int ix = gridLeft + (at % cols) * step;
				int iy = gridTop + ((second ? firstRows : 0) + at / cols) * step + (second ? split : 0);
				knownIcons.add(new ManipIcon(entries.get(i), ix, iy, size, tend, second));
			}
			y += height + gap;
		}
	}

	/** The gap over the toggle's own rows in a drawer that has both kinds; none otherwise. */
	private int split(int first, int second) {
		return first > 0 && second > 0 ? scaled(3) : 0;
	}

	/** A drawer's rows: its R-cast memories, then what the toggle adds on rows of its own; one row at least. */
	private static int drawerRows(int first, int second, int cols) {
		return Math.max(1, (first + cols - 1) / cols + (second + cols - 1) / cols);
	}

	private void layoutTinctures() {
		for (VascularNode node : VASCULAR_NODES) {
			int x = px(TINCTURE_X) - currentIconSize / 2;
			int y = py(node.y) - currentIconSize / 2;
			for (ThelemicMemory memory : preparedThelemicMemories) {
				if (memory.section() != node.section) continue;
				preparedThelemicIcons.add(new PreparedThelemicIcon(memory, x, y, currentIconSize));
				x += currentIconSize + scaled(6);
			}
		}
	}

	/**
	 * A socket on the relic's cortex for every memory on the radial and every radial slot still free, round the brain
	 * from its left temple over the crown to its right, leaving the stem's side open.
	 */
	private void layoutSockets() {
		int free = Math.max(0, maxSlots - reliquaryUsed);
		int count = equippedManips.size() + free;
		if (count == 0) return;
		int cx = px(GUI_WIDTH / 2);
		int cy = py(BRAIN_CY);
		double rx = SOCKET_RX * currentLayoutScale;
		double ry = SOCKET_RY * currentLayoutScale;
		double start = Math.toRadians(140);
		double sweep = Math.toRadians(260);
		for (int i = 0; i < count; i++) {
			double angle = count == 1 ? Math.toRadians(270) : start + sweep * i / (count - 1);
			int ix = cx - currentIconSize / 2 + (int) Math.round(rx * Math.cos(angle));
			int iy = cy - currentIconSize / 2 + (int) Math.round(ry * Math.sin(angle));
			if (i < equippedManips.size()) {
				BloodManipulation manip = equippedManips.get(i);
				equippedIcons.add(new ManipIcon(manip, ix, iy, currentIconSize, manip.getTend(), false));
			} else {
				emptySockets.add(new int[] { ix, iy });
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		refreshTicker++;
		if (refreshTicker >= 10) {
			refreshTicker = 0;
			refreshCapabilityData();
			buildLayout();
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
		this.renderTransparentBackground(graphics);

		animTime += 0.016f; // ~60 FPS approximation
		drawCasket(graphics);
		drawVascularChannels(graphics);
		graphics.drawCenteredString(font, this.title, px(GUI_WIDTH / 2), py(12), BONE_PALE);
		graphics.drawCenteredString(font, Component.translatable("screen.hemomancy.mnemonic_reliquary.noetic_memories"),
				px(GUI_WIDTH / 2), py(46), BONE);

		drawRelic(graphics);
		drawMemoryVeins(graphics);
		drawSockets(graphics);
		drawEquippedManips(graphics);
		drawDrawers(graphics);
		drawKnownManips(graphics);
		drawPreparedTinctures(graphics);
		drawVascularSectionSlots(graphics);
		drawCounter(graphics);
		drawToggle(graphics, mouseX, mouseY);

		if (draggingManip != null) {
			renderManipulationIcon(graphics, draggingManip,
					mouseX - currentIconSize / 2, mouseY - currentIconSize / 2, currentIconSize);
		}
		if (draggingThelemicMemory != null) {
			renderScaledItem(graphics, tinctureStackFor(draggingThelemicMemory),
					mouseX - currentIconSize / 2, mouseY - currentIconSize / 2, currentIconSize);
		}
		drawTooltips(graphics, mouseX, mouseY);
	}

	private float pulse(float speed, float phase) {
		return 0.5F + 0.5F * Mth.sin(animTime * speed + phase);
	}

	// ── The casket ──────────────────────────────────────────────

	private void drawCasket(GuiGraphics graphics) {
		int left = px(WALL_W);
		int top = py(EAVE_BOTTOM);
		veins.draw(graphics, left, top, px(GUI_WIDTH - WALL_W) - left, py(FRONT_TOP) - top, animTime);
		blitAtlas(graphics, guiLeft, guiTop, currentGuiWidth, currentGuiHeight, 0, 0, GUI_WIDTH, GUI_HEIGHT);
	}

	private void drawVascularChannels(GuiGraphics graphics) {
		for (VascularNode node : VASCULAR_NODES) {
			boolean matching = draggingThelemicMemory != null && draggingThelemicMemory.section() == node.section;
			int y = py(node.y);
			int colour = matching ? VEIN_CORE : VEIN_DIM;
			graphics.fill(px(TINCTURE_X + 36), y, px(VASCULAR_LABEL_X - 3), y + 1, colour);
		}
		graphics.drawCenteredString(font, Component.translatable("screen.hemomancy.mnemonic_reliquary.thelemic_memories"),
				px(GUI_WIDTH / 2), py(FRONT_TOP + 4), BONE);
	}

	private static void blitAtlas(GuiGraphics graphics, int x, int y, int width, int height,
			int u, int v, int sourceWidth, int sourceHeight) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		graphics.blit(ATLAS, x, y, width, height, (float) u, (float) v, sourceWidth, sourceHeight, ATLAS_WIDTH, ATLAS_HEIGHT);
		RenderSystem.disableBlend();
	}

	// ── The relic ───────────────────────────────────────────────

	/** The painted relic sits above the cavity's live veins. */
	private void drawRelic(GuiGraphics graphics) {
		int cx = px(GUI_WIDTH / 2);
		int cy = py(BRAIN_CY);
		double rx = BRAIN_RX * currentLayoutScale;
		double ry = BRAIN_RY * currentLayoutScale;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		int haloAlpha = (int) ((draggingManip != null ? 68 : 22) + 24 * pulse(1.6F, 0));
		for (int ring = 3; ring >= 1; ring--) {
			int grow = scaled(ring * 3);
			fillEllipse(graphics, cx, cy, rx + grow, ry + grow, (haloAlpha / ring) << 24 | 0xEC3440);
		}
		RenderSystem.disableBlend();
		int x = px(125);
		int y = py(61);
		blitAtlas(graphics, x, y, px(299) - x, py(165) - y, 0, 344, 174, 104);
	}

	private static void fillEllipse(GuiGraphics graphics, int cx, int cy, double rx, double ry, int colour) {
		int rows = (int) Math.ceil(ry);
		for (int dy = -rows; dy <= rows; dy++) {
			double norm = dy / ry;
			int half = (int) Math.round(rx * Math.sqrt(Math.max(0, 1 - norm * norm)));
			if (half > 0) graphics.fill(cx - half, cy + dy, cx + half, cy + dy + 1, colour);
		}
	}

	/** A vein from the stem to each socket: lit and beating for a carried memory, dim for a free slot. */
	private void drawMemoryVeins(GuiGraphics graphics) {
		int cx = px(GUI_WIDTH / 2);
		int cy = py(BRAIN_CY);
		int stemY = cy + (int) (BRAIN_RY * currentLayoutScale * 0.55);
		for (int[] socket : emptySockets) {
			drawVein(graphics, cx, cy, stemY, socket[0], socket[1], VEIN_DIM, false);
		}
		for (int i = 0; i < equippedIcons.size(); i++) {
			ManipIcon icon = equippedIcons.get(i);
			int colour = FastColor.ARGB32.lerp(pulse(2.4F, i * 0.7F), VEIN_CORE, VEIN_HOT);
			drawVein(graphics, cx, cy, stemY, icon.x, icon.y, colour, true);
		}
	}

	private void drawVein(GuiGraphics graphics, int cx, int cy, int stemY, int iconX, int iconY, int colour, boolean lit) {
		int sx = iconX + currentIconSize / 2;
		int sy = iconY + currentIconSize / 2;
		int c1y = stemY - (int) (BRAIN_RY * currentLayoutScale * 0.4);
		int c2x = cx + (sx - cx) / 2;
		if (lit) {
			ScreenDrawUtils.drawCubicTrace(graphics, cx, stemY, cx, c1y, c2x, sy, sx, sy, 3, 0xFF7A1A22);
		}
		ScreenDrawUtils.drawCubicTrace(graphics, cx, stemY, cx, c1y, c2x, sy, sx, sy, 1, colour);
	}

	/** Bone-rimmed sockets set in the cortex; a carried memory's socket glows. */
	private void drawSockets(GuiGraphics graphics) {
		for (int[] socket : emptySockets) {
			drawSocket(graphics, socket[0], socket[1], false, 0);
		}
		for (int i = 0; i < equippedIcons.size(); i++) {
			drawSocket(graphics, equippedIcons.get(i).x, equippedIcons.get(i).y, true, i);
		}
	}

	private void drawSocket(GuiGraphics graphics, int x, int y, boolean filled, int index) {
		int ring = scaled(2);
		int inner = filled ? FastColor.ARGB32.lerp(pulse(2.4F, index * 0.7F), 0xFF4A0A12, 0xFF8A1622) : CAVITY;
		graphics.fill(x, y, x + currentIconSize, y + currentIconSize, inner);
		int size = currentIconSize + ring * 2;
		blitAtlas(graphics, x - ring, y - ring, size, size, 176, 384, 20, 20);
		if (!filled) {
			int c = currentIconSize / 2;
			graphics.fill(x + c - 1, y + c - 1, x + c + 1, y + c + 1, VEIN_DIM);
		}
	}

	private void drawEquippedManips(GuiGraphics graphics) {
		for (ManipIcon icon : equippedIcons) {
			renderManipulationIcon(graphics, icon.manip, icon.x, icon.y, icon.size);
			drawRCastRim(graphics, icon);
		}
	}

	/**
	 * A memory whose one use is its R cast wears the round rim and tab of {@link MemoryIconFrames} (closing pass C14;
	 * the frame keeps its old kind name, {@code KEY_ONLY}, though no key but R is bound to anything); every other icon
	 * here is plain. Returns whether it drew one.
	 */
	private boolean drawRCastRim(GuiGraphics graphics, ManipIcon icon) {
		MemoryIconFrames.Frame frame = MemoryIconFrames.frameFor(icon.manip, Minecraft.getInstance().player);
		if (frame.kind() != MemoryFrameLayout.Kind.KEY_ONLY) return false;
		MemoryIconFrames.draw(graphics, font, frame, icon.x, icon.y, icon.size, 0);
		return true;
	}

	// ── The drawers ─────────────────────────────────────────────

	/** Each Temper's drawer: a bone-lipped recess under a label strip with the Temper's colour pip. */
	private void drawDrawers(GuiGraphics graphics) {
		int labelH = scaled(DRAWER_LABEL_H);
		for (Drawer drawer : drawers) {
			blitAtlas(graphics, drawer.x, drawer.y + labelH, drawer.width, drawer.height - labelH, 176, 356, 88, 24);
			blitAtlas(graphics, drawer.x, drawer.y, drawer.width, labelH, 176, 344, 88, 12);
			ScreenDrawUtils.drawSimpleBorder(graphics, drawer.x, drawer.y, drawer.width, drawer.height, BONE_SHADE);

			int pip = Math.max(4, scaled(6));
			int pipX = drawer.x + scaled(3);
			int pipY = drawer.y + (labelH - pip) / 2 + 1;
			graphics.fill(pipX - 1, pipY - 1, pipX + pip + 1, pipY + pip + 1, BONE);
			graphics.fill(pipX, pipY, pipX + pip, pipY + pip, temperColour(drawer.temper));
			drawDrawerLabel(graphics, BloodManipulation.temperName(drawer.temper), pipX + pip + scaled(4), drawer, labelH);
			if (drawer.divider >= 0) {
				// The toggle's own rows start under a dotted bone line.
				for (int x = drawer.x + scaled(4); x < drawer.x + drawer.width - scaled(4); x += 3) {
					graphics.fill(x, drawer.divider, x + 1, drawer.divider + 1, BONE_SHADE);
				}
			}
		}
	}

	/**
	 * A drawer's Temper name on its label strip, shrunk when the casket is drawn small, so a long name (Congeatio) never
	 * runs past the drawer's edge or below the strip.
	 */
	private void drawDrawerLabel(GuiGraphics graphics, Component name, int x, Drawer drawer, int labelH) {
		int room = drawer.x + drawer.width - scaled(2) - x;
		int width = font.width(name);
		float scale = Math.min(1.0F, Math.min(room / (float) Math.max(1, width), labelH / (float) (font.lineHeight - 1)));
		int textH = Math.round((font.lineHeight - 1) * scale);
		graphics.pose().pushPose();
		graphics.pose().translate(x, drawer.y + (labelH - textH) / 2.0F + 1.0F, 0.0F);
		graphics.pose().scale(scale, scale, 1.0F);
		graphics.drawString(font, name, 0, 0, BONE_PALE, false);
		graphics.pose().popPose();
	}

	private static int temperColour(EnumBloodTemper tend) {
		int r = (int) tend.getColor().getRed();
		int g = (int) tend.getColor().getGreen();
		int b = (int) tend.getColor().getBlue();
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	/**
	 * Each drawer memory as a plain icon. One on the radial sits on a lit vein-red bed; one cast only with R keeps its
	 * rim and tab; one listed only while the plinth's toggle is on (a moveset memory) is drawn dimmer, on rows of its own.
	 */
	private void drawKnownManips(GuiGraphics graphics) {
		for (ManipIcon icon : knownIcons) {
			if (heldHere(icon.manip)) drawCarriedMark(graphics, icon.x, icon.y, icon.size);
			renderManipulationIcon(graphics, icon.manip, icon.x, icon.y, icon.size);
			drawRCastRim(graphics, icon);
			int shade = icon.movesetMemory && !heldHere(icon.manip) ? MOVESET_MEMORY_SHADE : 0;
			if (shade != 0) {
				graphics.pose().pushPose();
				graphics.pose().translate(0.0F, 0.0F, 200.0F);
				graphics.fill(icon.x, icon.y, icon.x + icon.size, icon.y + icon.size, shade);
				graphics.pose().popPose();
			}
		}
	}

	/** Whether {@code manip} is on the radial now, taking one of its slots. */
	private boolean heldHere(BloodManipulation manip) {
		return equippedManips.stream().anyMatch(held -> held.getName().equals(manip.getName()));
	}

	/** A memory already on the radial sits on a lit vein-red bed in its drawer. */
	private void drawCarriedMark(GuiGraphics graphics, int x, int y, int size) {
		graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, VEIN_CORE);
		graphics.fill(x, y, x + size, y + size, 0xFF6A0E18);
	}

	private void drawPreparedTinctures(GuiGraphics graphics) {
		for (PreparedThelemicIcon icon : preparedThelemicIcons) {
			if (equippedNames.contains(MemorySlotRef.thelemicMemory(icon.memory).storageKey())) {
				drawCarriedMark(graphics, icon.x, icon.y, icon.size);
			}
			renderScaledItem(graphics, tinctureStackFor(icon.memory), icon.x, icon.y, icon.size);
		}
	}

	private void drawVascularSectionSlots(GuiGraphics graphics) {
		for (VascularNode node : VASCULAR_NODES) {
			int x = px(node.x) - currentIconSize / 2;
			int y = py(node.y) - currentIconSize / 2;
			ThelemicMemory assigned = equippedThelemicMemories.stream()
					.filter(memory -> memory.section() == node.section).findFirst().orElse(null);
			drawSocket(graphics, x, y, assigned != null, node.section.ordinal());
			if (assigned != null) {
				renderScaledItem(graphics, tinctureStackFor(assigned), x, y, currentIconSize);
			}
			boolean matching = draggingThelemicMemory != null && draggingThelemicMemory.section() == node.section;
			if (matching) {
				int rim = scaled(2);
				ScreenDrawUtils.drawSimpleBorder(graphics, x - rim, y - rim,
						currentIconSize + rim * 2, currentIconSize + rim * 2, VEIN_HOT);
			}
			int labelColour = matching ? VEIN_HOT : assigned != null ? BONE_PALE : BONE_SHADE;
			graphics.drawString(font, sectionName(node.section), px(VASCULAR_LABEL_X),
					py(node.y) - font.lineHeight / 2, labelColour, false);
		}
	}

	private ItemStack tinctureStackFor(ThelemicMemory memory) {
		return new ItemStack(BuiltInRegistries.ITEM.get(Hemomancy.rloc("tincture_" + memory.id())));
	}

	private static Component sectionName(EnumVeinSections section) {
		return Component.translatable("screen.hemomancy.mnemonic_reliquary.section."
				+ section.name().toLowerCase(Locale.ROOT));
	}

	private ItemStack iconStackFor(BloodManipulation manip) {
		if (manip == null) {
			return null;
		}
		ItemStack cached = manipItemCache.get(manip.getName());
		if (cached != null) {
			return cached;
		}
		if (manip instanceof ConjurationManip conjuration) {
			ItemStack stack = new ItemStack(conjuration.getItem().get());
			manipItemCache.put(manip.getName(), stack);
			return stack;
		}
		return null;
	}

	private void renderScaledItem(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
		if (size == ICON_SIZE) {
			graphics.renderItem(stack, x, y);
			return;
		}
		float iconScale = size / (float) ICON_SIZE;
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0.0F);
		graphics.pose().scale(iconScale, iconScale, 1.0F);
		graphics.renderItem(stack, 0, 0);
		graphics.pose().popPose();
	}

	/** The radial's slots in use against its pool, on a bone plaque in the lid's inscription band. */
	private void drawCounter(GuiGraphics graphics) {
		int cx = px(GUI_WIDTH / 2);
		int used = reliquaryUsed;
		Component text = Component.translatable("screen.hemomancy.mnemonic_reliquary.memorized", used, maxSlots);
		int half = Math.max(scaled(46), font.width(text) / 2 + scaled(6));
		int top = py(23);
		int height = font.lineHeight + scaled(3);
		ScreenDrawUtils.drawSimpleBorder(graphics, cx - half, top, half * 2, height, BONE_SHADE);
		graphics.fill(cx - half + 1, top + 1, cx + half - 1, top + height - 1, LACQUER_DEEP);
		graphics.drawCenteredString(font, text, cx, top + scaled(2), used >= maxSlots ? VEIN_HOT : BONE);
	}

	private boolean overCounter(double mouseX, double mouseY) {
		int cx = px(GUI_WIDTH / 2);
		Component text = Component.translatable("screen.hemomancy.mnemonic_reliquary.memorized", reliquaryUsed, maxSlots);
		int half = Math.max(scaled(46), font.width(text) / 2 + scaled(6));
		int top = py(23);
		return mouseX >= cx - half && mouseX < cx + half && mouseY >= top && mouseY < top + font.lineHeight + scaled(3);
	}

	/** What the Reliquary is for: the radial's pool, its selection and R; the moveset is the Staff Cradle's. */
	private List<Component> counterTooltip() {
		return List.of(
				Component.translatable("screen.hemomancy.mnemonic_reliquary.counter.title").withStyle(s -> s.withBold(true)),
				Component.translatable("screen.hemomancy.mnemonic_reliquary.counter.radial",
						KeyMappings.openVascCharmMenu.getTranslatedKeyMessage(), KeyMappings.useManip.getTranslatedKeyMessage())
						.withStyle(ChatFormatting.GRAY),
				Component.translatable("screen.hemomancy.mnemonic_reliquary.counter.cradle").withStyle(ChatFormatting.DARK_GRAY));
	}

	/**
	 * The plinth's toggle: a lacquer plaque between its inner brackets with a bone check box and its label. Checked, the
	 * drawers also list the families, forms, base-kit and school moves that can go on the radial for their own R cast.
	 */
	private void drawToggle(GuiGraphics graphics, int mouseX, int mouseY) {
		int left = px(TOGGLE_LEFT), right = px(TOGGLE_RIGHT), top = py(TOGGLE_TOP), bottom = py(TOGGLE_TOP + TOGGLE_H);
		boolean hovered = overToggle(mouseX, mouseY);
		graphics.fill(left + 1, top + 1, right - 1, bottom - 1, LACQUER_DEEP);
		ScreenDrawUtils.drawSimpleBorder(graphics, left, top, right - left, bottom - top, hovered ? VEIN_HOT : BONE_SHADE);
		int box = Math.max(6, scaled(8));
		int boxX = left + scaled(3);
		int boxY = top + (bottom - top - box) / 2;
		graphics.fill(boxX, boxY, boxX + box, boxY + box, BONE);
		graphics.fill(boxX + 1, boxY + 1, boxX + box - 1, boxY + box - 1, CAVITY);
		if (showMovesetMemories) graphics.fill(boxX + 2, boxY + 2, boxX + box - 2, boxY + box - 2, VEIN_CORE);
		Component label = Component.translatable("screen.hemomancy.mnemonic_reliquary.toggle");
		int textX = boxX + box + scaled(4);
		int room = right - scaled(3) - textX;
		int width = font.width(label);
		float scale = Math.min(1.0F, Math.min(room / (float) Math.max(1, width), (bottom - top - 2) / (float) (font.lineHeight - 1)));
		int textH = Math.round((font.lineHeight - 1) * scale);
		graphics.pose().pushPose();
		graphics.pose().translate(textX, top + (bottom - top - textH) / 2.0F + 0.5F, 0.0F);
		graphics.pose().scale(scale, scale, 1.0F);
		graphics.drawString(font, label, 0, 0, showMovesetMemories || hovered ? BONE_PALE : BONE, false);
		graphics.pose().popPose();
	}

	private boolean overToggle(double mouseX, double mouseY) {
		return mouseX >= px(TOGGLE_LEFT) && mouseX < px(TOGGLE_RIGHT) && mouseY >= py(TOGGLE_TOP)
				&& mouseY < py(TOGGLE_TOP + TOGGLE_H);
	}

	private List<Component> toggleTooltip() {
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable("screen.hemomancy.mnemonic_reliquary.toggle").withStyle(s -> s.withBold(true)));
		lines.add(Component.translatable(showMovesetMemories ? "screen.hemomancy.mnemonic_reliquary.toggle.on"
				: "screen.hemomancy.mnemonic_reliquary.toggle.off").withStyle(ChatFormatting.GRAY));
		if (!showMovesetMemories && hiddenMovesetMemories > 0) {
			lines.add(Component.translatable("screen.hemomancy.mnemonic_reliquary.toggle.hidden", hiddenMovesetMemories)
					.withStyle(ChatFormatting.DARK_GRAY));
		}
		return lines;
	}

	// ── Tooltips and hit tests ──────────────────────────────────

	private void drawTooltips(GuiGraphics graphics, int mouseX, int mouseY) {
		if (draggingManip != null || draggingThelemicMemory != null) return;
		PreparedThelemicIcon prepared = getHoveredPreparedThelemic(mouseX, mouseY);
		if (prepared != null) {
			ThelemicMemory memory = prepared.memory;
			long seconds = (HemoCapabilityAccess.thelemicMemory(Minecraft.getInstance().player)
					.reserveTicks(memory) + 19L) / 20L;
			List<Component> tooltip = List.of(
					Component.translatable("item.hemomancy.tincture_" + memory.id()).withStyle(s -> s.withBold(true)),
					Component.translatable("screen.hemomancy.mnemonic_reliquary.prepared_thelemic_memory"),
					HemoText.translatable("screen.hemomancy.mnemonic_reliquary.vascular_section", BloodManipulation.sectionName(memory.section())),
					HemoText.translatable("screen.hemomancy.mnemonic_reliquary.reserve", String.format(Locale.ROOT, "%d", seconds / 60L), String.format(Locale.ROOT, "%02d", seconds % 60L)));
			graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
			return;
		}

		EnumVeinSections hoveredSection = getHoveredSection(mouseX, mouseY);
		if (hoveredSection != null) {
			ThelemicMemory hoveredMemory = equippedThelemicMemories.stream()
					.filter(memory -> memory.section() == hoveredSection).findFirst().orElse(null);
			List<Component> tooltip = new ArrayList<>();
			tooltip.add(HemoText.translatable("screen.hemomancy.mnemonic_reliquary.vascular_section",
					BloodManipulation.sectionName(hoveredSection)).withStyle(s -> s.withBold(true)));
			if (hoveredMemory != null) {
				tooltip.add(Component.translatable("item.hemomancy.tincture_" + hoveredMemory.id()));
			}
			tooltip.add(Component.translatable("screen.hemomancy.mnemonic_reliquary.click_to_cycle_learned_thelemic_memories"));
			graphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY);
			return;
		}

		BloodManipulation hovered = getHoveredManip(mouseX, mouseY);
		if (hovered != null) {
			drawManipTooltip(graphics, mouseX, mouseY, hovered);
			return;
		}
		if (getHoveredEmptySocket(mouseX, mouseY) != null) {
			graphics.renderTooltip(font, Component.translatable("screen.hemomancy.mnemonic_reliquary.empty_socket"),
					mouseX, mouseY);
			return;
		}
		if (overToggle(mouseX, mouseY)) renderWrapped(graphics, toggleTooltip(), mouseX, mouseY);
		else if (overCounter(mouseX, mouseY)) renderWrapped(graphics, counterTooltip(), mouseX, mouseY);
	}

	/**
	 * A short tooltip: the name; its Temper and rank; its type, cost and cooldown; that it is on the radial and R casts
	 * it once selected there, or how to put it on; and for a family, a form or a school move, one line pointing to the
	 * Staff Cradle, where the Staff's moveset is set.
	 */
	private void drawManipTooltip(GuiGraphics graphics, int mouseX, int mouseY, BloodManipulation hovered) {
		List<Component> tooltip = new ArrayList<>();
		tooltip.add(hovered.getDisplayName().withStyle(s -> s.withBold(true)));
		tooltip.add(HemoText.translatable("screen.hemomancy.mnemonic_reliquary.memory_summary",
				BloodManipulation.temperName(hovered.getTend()), hovered.getRankName()));
		Component type = hovered.getTypeName();
		String cost = String.format("%.1f", hovered.getCost());
		tooltip.add(hovered.getCooldownTicks() > 0
				? HemoText.translatable("screen.hemomancy.mnemonic_reliquary.memory_stats", type, cost,
						String.format("%.1f", hovered.getCooldownTicks() / 20.0))
				: HemoText.translatable("screen.hemomancy.mnemonic_reliquary.memory_stats_no_cooldown", type, cost));
		if (heldHere(hovered)) {
			tooltip.add(Component.translatable("screen.hemomancy.mnemonic_reliquary.on_radial",
					KeyMappings.useManip.getTranslatedKeyMessage()).withStyle(ChatFormatting.DARK_GRAY));
		} else {
			tooltip.add(Component.translatable("screen.hemomancy.mnemonic_reliquary.drop_to_equip").withStyle(ChatFormatting.DARK_GRAY));
		}
		Component cradle = cradleLine(hovered);
		if (cradle != null) tooltip.add(cradle);
		renderWrapped(graphics, tooltip, mouseX, mouseY);
	}

	/** The one line that sends a moveset question to the Staff Cradle; null for a memory cast only with R. */
	private static Component cradleLine(BloodManipulation hovered) {
		String key;
		ReliquaryPool.Role role = ReliquaryPool.role(hovered).orElse(ReliquaryPool.Role.TOOL);
		if (Moveset.heavyFamily(hovered)) {
			key = "screen.hemomancy.mnemonic_reliquary.cradle.family";
		} else if (FamilyEntries.form(hovered.getName())) {
			key = "screen.hemomancy.mnemonic_reliquary.cradle.form";
		} else if (Moveset.choosesVariant(hovered.getName())) {
			key = "screen.hemomancy.mnemonic_reliquary.cradle.choice";
		} else if (role == ReliquaryPool.Role.SCHOOL) {
			if (Moveset.baseOwner(com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot.LIGHT).filter(hovered::equals).isPresent()
					|| Moveset.baseOwner(com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot.GUARD).filter(hovered::equals).isPresent()) {
				key = "screen.hemomancy.mnemonic_reliquary.cradle.plain";
			} else {
				return HemoText.translatable("screen.hemomancy.mnemonic_reliquary.cradle.school",
						BloodManipulation.temperName(hovered.getTend())).withStyle(ChatFormatting.GRAY);
			}
		} else {
			return null;
		}
		return Component.translatable(key).withStyle(ChatFormatting.GRAY);
	}

	/** A tooltip with each line wrapped to a third of the screen, so a Cradle line never runs off its side. */
	private void renderWrapped(GuiGraphics graphics, List<Component> lines, int mouseX, int mouseY) {
		List<FormattedCharSequence> wrapped = new ArrayList<>();
		int wrap = Math.max(150, width / 3);
		for (Component line : lines) wrapped.addAll(font.split(line, wrap));
		graphics.renderTooltip(font, wrapped, mouseX, mouseY);
	}

	private BloodManipulation getHoveredManip(int mouseX, int mouseY) {
		for (ManipIcon icon : equippedIcons) {
			if (contains(icon, mouseX, mouseY)) return icon.manip;
		}
		for (ManipIcon icon : knownIcons) {
			if (contains(icon, mouseX, mouseY)) return icon.manip;
		}
		return null;
	}

	private int[] getHoveredEmptySocket(int mouseX, int mouseY) {
		for (int[] socket : emptySockets) {
			if (mouseX >= socket[0] && mouseX < socket[0] + currentIconSize
					&& mouseY >= socket[1] && mouseY < socket[1] + currentIconSize) return socket;
		}
		return null;
	}

	private EnumVeinSections getHoveredSection(int mouseX, int mouseY) {
		for (VascularNode node : VASCULAR_NODES) {
			int x = px(node.x) - currentIconSize / 2;
			int y = py(node.y) - currentIconSize / 2;
			if (mouseX >= x && mouseX < x + currentIconSize
					&& mouseY >= y && mouseY < y + currentIconSize) return node.section;
		}
		return null;
	}

	private void renderManipulationIcon(GuiGraphics graphics, BloodManipulation manip, int x, int y, int size) {
		ItemStack stack = iconStackFor(manip);
		if (stack != null) {
			renderScaledItem(graphics, stack, x, y, size);
			return;
		}
		float scale = size / 16.0F;
		graphics.pose().pushPose();
		graphics.pose().translate(x, y, 0.0F);
		graphics.pose().scale(scale, scale, 1.0F);
		graphics.blit(ManipulationIconResolver.base(manip.getName()), 0, 0, 0, 0, 16, 16, 16, 16);
		graphics.blit(ManipulationIconResolver.overlay(manip.getName()), 0, 0, 0, 0, 16, 16, 16, 16);
		graphics.pose().popPose();
	}

	private PreparedThelemicIcon getHoveredPreparedThelemic(int mouseX, int mouseY) {
		for (PreparedThelemicIcon icon : preparedThelemicIcons) {
			if (mouseX >= icon.x && mouseX < icon.x + icon.size
					&& mouseY >= icon.y && mouseY < icon.y + icon.size) return icon;
		}
		return null;
	}

	private void cycleVascularSection(EnumVeinSections section) {
		ThelemicMemory current = equippedThelemicMemories.stream()
				.filter(memory -> memory.section() == section).findFirst().orElse(null);
		ThelemicMemory next = MemoryEquipRules.nextPreparedInSection(preparedThelemicMemories, current, section);
		if (current == null && next == null) return;
		if (current == null && reliquaryUsed >= maxSlots) return;
		if (current != null) {
			String currentKey = MemorySlotRef.thelemicMemory(current).storageKey();
			PacketHandler.sendToServer(new EquipManipulationPacket(currentKey, false));
			equippedNames.remove(currentKey);
			equippedThelemicMemories.remove(current);
			reliquaryUsed--;
		}
		if (next != null) {
			String nextKey = MemorySlotRef.thelemicMemory(next).storageKey();
			PacketHandler.sendToServer(new EquipManipulationPacket(nextKey, true));
			equippedNames.add(nextKey);
			equippedThelemicMemories.add(next);
			reliquaryUsed++;
		}
		buildLayout();
	}

	/** Anywhere on the relic, its halo included, takes a dropped memory. */
	private boolean isOverRelic(int mouseX, int mouseY) {
		double dx = (mouseX - px(GUI_WIDTH / 2)) / ((BRAIN_RX + 10) * currentLayoutScale);
		double dy = (mouseY - py(BRAIN_CY)) / ((BRAIN_RY + 10) * currentLayoutScale);
		return dx * dx + dy * dy <= 1.0;
	}

	/** A tincture is set by dropping it on the relic or on its own section's socket. */
	private boolean isTinctureDropTarget(ThelemicMemory memory, int mouseX, int mouseY) {
		return isOverRelic(mouseX, mouseY) || getHoveredSection(mouseX, mouseY) == memory.section();
	}

	private boolean contains(ManipIcon icon, double mouseX, double mouseY) {
		return mouseX >= icon.x && mouseX < icon.x + icon.size
				&& mouseY >= icon.y && mouseY < icon.y + icon.size;
	}

	/**
	 * A drawer memory dropped on the relic goes on the radial, taking one of its slots, for its R cast once selected there.
	 * The server decides ({@code EntryEquip}); these checks only say why sooner.
	 */
	private void tryEquipManip(BloodManipulation manipulation) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) return;
		MemorySlotRef ref = MemorySlotRef.manipulation(manipulation.getName());
		if (heldHere(manipulation)) {
			player.displayClientMessage(Component.translatable("screen.hemomancy.mnemonic_reliquary.already_memorized").withStyle(ChatFormatting.YELLOW), true);
			return;
		}
		if (reliquaryUsed >= maxSlots) {
			player.displayClientMessage(Component.translatable("screen.hemomancy.mnemonic_reliquary.no_free_memory_slots").withStyle(ChatFormatting.RED), true);
			return;
		}
		if (!ReliquaryPool.equippable(ref)) {
			player.displayClientMessage(Component.translatable("message.hemomancy.moveset.reliquary.nothing_to_equip").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		PacketHandler.sendToServer(new EquipManipulationPacket(manipulation.getName(), true));
		equippedNames.add(manipulation.getName());
		equippedManips.add(manipulation);
		reliquaryUsed++;
		buildLayout();
	}

	/** A socket's memory taken off the relic, and out of the radial's pool. */
	private void unequipFromRelic(BloodManipulation manipulation) {
		PacketHandler.sendToServer(new EquipManipulationPacket(manipulation.getName(), false));
		equippedNames.remove(manipulation.getName());
		equippedManips.remove(manipulation);
		reliquaryUsed = Math.max(0, reliquaryUsed - 1);
		buildLayout();
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

		if (draggingManip == null && draggingThelemicMemory == null && overToggle(mouseX, mouseY)) {
			Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
			showMovesetMemories(!showMovesetMemories);
			return true;
		}
		int mx = (int) mouseX;
		int my = (int) mouseY;
		EnumVeinSections section = getHoveredSection(mx, my);
		if (section != null) {
			cycleVascularSection(section);
			return true;
		}

		for (ManipIcon icon : equippedIcons) {
			if (contains(icon, mx, my)) {
				unequipFromRelic(icon.manip);
				return true;
			}
		}

		for (ManipIcon icon : knownIcons) {
			if (contains(icon, mx, my)) {
				if (!heldHere(icon.manip)) draggingManip = icon.manip;
				return true;
			}
		}
		for (PreparedThelemicIcon icon : preparedThelemicIcons) {
			if (mx >= icon.x && mx < icon.x + icon.size
					&& my >= icon.y && my < icon.y + icon.size) {
				if (!equippedNames.contains(MemorySlotRef.thelemicMemory(icon.memory).storageKey())) {
					draggingThelemicMemory = icon.memory;
				}
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	@Override
	public boolean mouseReleased(double mouseX, double mouseY, int button) {
		if (draggingThelemicMemory != null) {
			ThelemicMemory replaced = equippedThelemicMemories.stream()
					.filter(memory -> memory.section() == draggingThelemicMemory.section())
					.findFirst().orElse(null);
			boolean dropped = isTinctureDropTarget(draggingThelemicMemory, (int) mouseX, (int) mouseY);
			if (dropped && (replaced != null || reliquaryUsed < maxSlots)) {
				String key = MemorySlotRef.thelemicMemory(draggingThelemicMemory).storageKey();
				PacketHandler.sendToServer(new EquipManipulationPacket(key, true));
				if (replaced != null) {
					equippedNames.remove(MemorySlotRef.thelemicMemory(replaced).storageKey());
					equippedThelemicMemories.remove(replaced);
				} else {
					reliquaryUsed++;
				}
				equippedNames.add(key);
				equippedThelemicMemories.add(draggingThelemicMemory);
				buildLayout();
			}
			draggingThelemicMemory = null;
			return true;
		}
		if (draggingManip != null) {
			if (isOverRelic((int) mouseX, (int) mouseY)) tryEquipManip(draggingManip);
			draggingManip = null;
			return true;
		}
		return super.mouseReleased(mouseX, mouseY, button);
	}

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
		// Intentionally left empty.
		// Calling super.renderBackground(...) from renderBg causes recursive
		// AbstractContainerScreen.renderBackground -> renderBg -> ... in 1.21.1.
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
	}

	/** A memory's icon; {@code movesetMemory} when it is listed only while the plinth's toggle is on. */
	private record ManipIcon(BloodManipulation manip, int x, int y, int size, EnumBloodTemper temper, boolean movesetMemory) {
	}

	private record PreparedThelemicIcon(ThelemicMemory memory, int x, int y, int size) {
	}

	private record VascularNode(EnumVeinSections section, int x, int y) {
	}

	/** A Temper's drawer; {@code divider} is the y of the line over the toggle's own rows, -1 when there are none. */
	private record Drawer(EnumBloodTemper temper, int x, int y, int width, int height, int divider) {
	}

}
