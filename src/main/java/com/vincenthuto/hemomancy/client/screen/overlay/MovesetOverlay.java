package com.vincenthuto.hemomancy.client.screen.overlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.registry.KeyMappings;
import com.vincenthuto.hemomancy.client.screen.manips.ManipulationIconResolver;
import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Rect;
import com.vincenthuto.hemomancy.client.screen.overlay.MovesetHudLayout.Box;
import com.vincenthuto.hemomancy.client.screen.overlay.bloodhud.BindingTextures;
import com.vincenthuto.hemomancy.client.screen.overlay.bloodhud.HudBinding;
import com.vincenthuto.hemomancy.client.screen.overlay.bloodhud.HudHeartbeat;
import com.vincenthuto.hemomancy.client.screen.overlay.bloodhud.HudMasks;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryFrameLayout;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.MemoryIconFrames;
import com.vincenthuto.hemomancy.client.screen.skilltree.util.ScreenDrawUtils;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.EnumArchonPath;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemoryEntryKind;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.thelemicmemory.ThelemicMemory;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormHelper;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovePart;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveReadiness;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel;
import com.vincenthuto.hemomancy.config.HemoClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * The moveset panel, shown while the Living Staff or one of its weapon forms is in the main hand. It hangs beside the
 * blood HUD as one more part of it: no backdrop, its wells seated in the HUD's own living binding (grown by
 * {@link HudBinding#seated} from the HUD's tiles, drawn at the HUD's art scale and beating with its heart), wells in the
 * binding's iron and black, and under it two labels in the vessel's own label style, the moveset (the Staff Cradle's
 * heavy family, else its Temper, else plain blood) and the grip. In the open grip the first label names the selected
 * memory's tool Sculpting instead, or "the target decides" when it has none (stage 2).
 * <p>The top row is the Staff's moveset as the Staff Cradle set it (the owner's correction, 2026-11-27): what each slot
 * answers with now (the Cradle's heavy family's move, its Temper's school move, or plain blood's, faint while plain
 * blood's memory is still to be learned, ringed while its slot is held). In the open grip it gives way to the two verbs,
 * the one being channelled ringed. With a weapon form out, its light and heavy are the weapon's own, the heavy's
 * finisher named under it, and its guard and movement are its Temper's (the guard cell stays empty on a form that keeps
 * its sneak-use).
 * <p>The bottom row is the radial's one selected memory, the one R casts, with its cooldown, and its name beside it; and
 * at its end the Cradle Temper's weapon form, the one G flicks (weapon forms in the moveset, 2026-11-28): its icon under
 * G's key, ringed while G would flick, dimmed with why under the movement slot when it would not (a Mortem form still to
 * come is not drawn or named). Nothing here is bound to a key but R and G, and the radial never changes the top row.
 * {@code VerbChannelOverlay} keeps the reticle and the price while something is held.
 */
public final class MovesetOverlay {
	/** The binding's own iron and black, and a hollow a shade under its lattice. */
	private static final int WELL_DARK = 0xFF040404;
	private static final int WELL = 0xFF0C0506;
	private static final int WELL_LIGHT = 0xFF343335;
	private static final int LIT = 0xFFC0273A;
	/** The vessel's label colours: its degree line and its volume line. */
	private static final int NAME = 0xFFD9A29A;
	private static final int WEAPON = 0xFFE05A5A;
	private static final int OPEN = 0xFFE2D2D2;
	private static final int BONE = 0xFFB8A888;
	private static final int FAINT_TEXT = 0xFF8E8486;
	private static final int SWEEP = 0xD0040404;
	private static final int SWEEP_EDGE = 0xFF8A7E68;
	private static final int PIP_ON = 0xFFD24438;
	private static final int PIP_OFF = 0xFF2A2A2B;
	/** The vessel's degree label scale, snapped to whole screen pixels. */
	private static final float TEXT_SCALE = 0.65F;
	private static final float LETTER_SCALE = 0.4F;
	/** A memory still to be learned is drawn this clear. */
	private static final float UNLEARNED_ALPHA = 0.3F;
	/** A school move that cannot answer right now is drawn this clear, and the plain move answering instead this clear. */
	private static final float NOT_READY_ALPHA = 0.4F;
	private static final float PLAIN_INSET_ALPHA = 0.85F;
	private static final int INSET_BACK = 0xE0040404;
	/** A reason's words: the bone of the cell letters, a shade dimmer. */
	private static final int REASON_TEXT = 0xFFB0A288;
	/** Where a weapon form's finisher is named, by the form's memory id ({@code conjure_blade}). */
	static final String FINISHER_PREFIX = "hud.hemomancy.moveset.finisher.";
	private static final int ART_MARGIN = BloodHudLayout.MARGIN;
	private static final String PROJECTION_ICON = "blood_projection";
	private static final String ABSORPTION_ICON = "blood_absorption";

	private static final BindingTextures BINDING_TEXTURES = new BindingTextures("moveset_binding");
	private static HudBinding binding;
	/** Each slot's readiness for the current client tick. */
	private static final MoveReadiness[] READINESS = new MoveReadiness[MovesetSlot.values().length];
	private static long readinessTick = Long.MIN_VALUE;
	private static Player readinessPlayer;
	/** The art size the binding was grown for. */
	private static int bindingW = -1, bindingH;

	private MovesetOverlay() {
	}

	/** Whether the panel shows for {@code player}: active blood, and the Staff or a weapon form in the main hand. */
	public static boolean shows(Player player) {
		return player != null && Moveset.focusedOrForm(player) && HemoCapabilityAccess.getBloodVolume(player).isActive();
	}

	public static void renderHUD(GuiGraphics gfx, int width, int height, float partialTick) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (mc.level == null || !shows(player)) return;
		int corner = HemoClientConfig.HUD_LOCATION.get();
		boolean left = corner == 0 || corner == 2, top = corner < 2;
		int gui = Math.max(1, (int) mc.getWindow().getGuiScale());
		BloodHudLayout hud = BloodVolumeOverlay.isHudAvailable(player) ? BloodVolumeOverlay.layout(player) : null;
		BloodHudLayout.Placement at = hud == null || hud.empty() ? null : BloodVolumeOverlay.placement(player, width, height);
		MovesetHudLayout layout = MovesetHudLayout.place(width, height, at == null ? null : bloodHudBox(hud, at), left, top);

		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		drawBinding(gfx, player, layout.seats(), artScale(at, gui), HudHeartbeat.seconds(mc.level.getGameTime(), partialTick));

		boolean form = !Moveset.focused(player);
		StaffGrip grip = Moveset.grip(player);
		drawLabels(gfx, mc.font, player, layout, form, grip, gui);
		String formReason = drawForm(gfx, mc.font, player, layout.form(), gui);
		if (!form && grip == StaffGrip.OPEN) {
			drawVerbs(gfx, mc.font, player, layout.verbs(), gui);
			drawReasons(gfx, mc.font, layout, Arrays.asList(null, null, null, formReason), new boolean[4], gui);
		} else {
			drawSlots(gfx, mc.font, player, layout, form, formReason, gui);
		}
		drawSelected(gfx, mc.font, player, layout.selected(), layout.selectedName(), gui);
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
	}

	/** The blood HUD's box on screen. */
	private static Box bloodHudBox(BloodHudLayout hud, BloodHudLayout.Placement at) {
		int x = Mth.floor(at.x()), y = Mth.floor(at.y());
		return new Box(x, y, Mth.ceil(at.screenX(hud.width())) - x, Mth.ceil(at.screenY(hud.height())) - y);
	}

	/**
	 * GUI pixels per binding art pixel: the blood HUD's own, so both bindings share a grain, or what the HUD would use
	 * when it is hidden; brought down a screen pixel at a time while the art would overrun the panel's binding room.
	 */
	private static float artScale(BloodHudLayout.Placement at, int gui) {
		int pixels = at != null ? Math.max(1, Math.round(at.scale() * gui)) : Math.max(1, Math.round(BloodHudLayout.SCALE * gui));
		while (pixels > 1 && ART_MARGIN * pixels > MovesetHudLayout.BINDING * gui) pixels--;
		return pixels / (float) gui;
	}

	/** {@code scale} brought to a whole number of screen pixels per font pixel at {@code gui}, at least one. */
	private static float whole(float scale, int gui) {
		return Math.max(1, Math.round(scale * gui)) / (float) gui;
	}

	// ── The labels under the binding ──

	private static void drawLabels(GuiGraphics gfx, Font font, Player player, MovesetHudLayout layout, boolean form,
			StaffGrip grip, int gui) {
		// The open grip names the selected memory's tool, or none, and then the target decides. The weapon grip names the
		// moveset the Staff Cradle set: its heavy family, else its Temper's school, else plain blood.
		Component name = form ? player.getMainHandItem().getHoverName()
				: grip == StaffGrip.OPEN
						? SculptingDispatcher.selectedTool(player).<Component>map(BloodManipulation::getDisplayName)
								.orElseGet(() -> Component.translatable("hud.hemomancy.moveset.target_decides"))
						: movesetName(player);
		// While the Magnetism family's heavy is only the pillar, the panel names the gesture (blood moveset, stage 3).
		if (!form && grip == StaffGrip.WEAPON && com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting.pillarOnly(player))
			name = Component.translatable("hud.hemomancy.moveset.ferric_pillar");
		// While a school move's readout has something to read (pledged, or owed and falling due), the panel names it.
		if (!form && grip == StaffGrip.WEAPON) {
			Optional<Component> readout = MovesetReadouts.line(player);
			if (readout.isPresent()) name = readout.get();
		}
		centred(gfx, font, name, layout.name(), NAME, 0, gui);

		int colour = form ? BONE : grip == StaffGrip.WEAPON ? WEAPON : OPEN;
		String key = form ? "hud.hemomancy.moveset.grip.form" : "hud.hemomancy.moveset.grip." + grip.name().toLowerCase(Locale.ROOT);
		// A small mark before the word: a blade for the weapon grip, an open bar for the open grip.
		int markX = centred(gfx, font, Component.translatable(key), layout.grip(), colour, 5, gui) - 5;
		int my = layout.grip().y() + 1;
		if (!form && grip == StaffGrip.OPEN) ScreenDrawUtils.drawSimpleBorder(gfx, markX, my, 3, 5, colour);
		else gfx.fill(markX, my, markX + 3, my + 5, colour);
	}

	/** The Cradle's moveset by name: its heavy family, else its Temper, else plain blood. */
	private static Component movesetName(Player player) {
		Optional<BloodManipulation> family = Moveset.activeFamily(player);
		if (family.isPresent()) return family.get().getDisplayName();
		return Moveset.activeTemper(player)
				.<Component>map(temper -> Component.translatable("hud.hemomancy.moveset.temper", BloodManipulation.temperName(temper)))
				.orElseGet(() -> Component.translatable("hud.hemomancy.moveset.plain_blood"));
	}

	/**
	 * {@code text} centred in {@code box} after {@code lead} GUI pixels kept for a mark, at the vessel's label scale
	 * snapped to whole screen pixels, shrunk a screen pixel at a time to fit, then cut; returns the GUI column the text
	 * (not the mark) starts at.
	 */
	private static int centred(GuiGraphics gfx, Font font, Component text, Box box, int colour, int lead, int gui) {
		return centred(gfx, font, text, box, colour, lead, gui, whole(TEXT_SCALE, gui));
	}

	/** {@link #centred} starting from {@code start}, a whole number of screen pixels per font pixel. */
	private static int centred(GuiGraphics gfx, Font font, Component text, Box box, int colour, int lead, int gui, float start) {
		int room = box.w() - lead;
		float scale = start;
		int full = font.width(text);
		while (full * scale > room && scale * gui > 1) scale = (scale * gui - 1) / gui;
		FormattedText cut = font.substrByWidth(text, (int) (room / scale));
		float w = font.width(cut) * scale;
		int x = box.x() + lead + Math.max(0, Mth.floor((room - w) / 2.0F));
		float y = box.y() + Math.max(0, Math.round((box.h() - font.lineHeight * scale) / 2.0F * gui) / (float) gui);
		gfx.pose().pushPose();
		gfx.pose().translate(x, y, 0.0F);
		gfx.pose().scale(scale, scale, 1.0F);
		gfx.drawString(font, Language.getInstance().getVisualOrder(cut), 0, 0, colour, true);
		gfx.pose().popPose();
		return x;
	}

	// ── The weapon grip's slots ──

	/**
	 * The slots, and under them each one's reason: a not-ready move's why, the heavy's finisher with a form out, and under
	 * the movement slot, when it has no reason of its own, {@code formReason}, why G would not flick now.
	 */
	private static void drawSlots(GuiGraphics gfx, Font font, Player player, MovesetHudLayout layout, boolean form,
			String formReason, int gui) {
		List<Box> cells = layout.slots();
		boolean holding = MovesetHolds.holding(player);
		MovesetSlot heldSlot = MovesetHolds.held(player);
		boolean formGuards = form && Moveset.formGuards(player);
		List<String> reasons = new ArrayList<>(MovesetSlot.values().length);
		boolean[] named = new boolean[MovesetSlot.values().length];
		for (MovesetSlot slot : MovesetSlot.values()) {
			Box cell = cells.get(slot.ordinal());
			well(gfx, cell);
			String reason = null;
			boolean lit = switch (slot) {
				case GUARD -> (!form || formGuards) && (GuardService.guarding(player) || holding && heldSlot == MovesetSlot.GUARD);
				case HEAVY -> !form && holding && heldSlot == MovesetSlot.HEAVY;
				case MOVE -> HemoCapabilityAccess.getCling(player).isClinging();
				case LIGHT -> false;
			};
			if (form && (slot == MovesetSlot.LIGHT || slot == MovesetSlot.HEAVY)) {
				// A form's clicks are the weapon's own; its heavy's finisher is named under it.
				gfx.renderItem(player.getMainHandItem(), cell.x() + 1, cell.y() + 1);
				if (slot == MovesetSlot.HEAVY) {
					reason = finisherKey(player.getMainHandItem());
					named[slot.ordinal()] = reason != null;
				}
			// A form whose sneak and use already mean something on the weapon keeps its guard cell empty.
			} else if (!form || slot != MovesetSlot.GUARD || formGuards) {
				Answer answer = answer(player, slot);
				MoveReadiness readiness = answer.readiness();
				if (answer.owner() != null) {
					// A school move that cannot answer now stays in its cell, dimmed, with why under it and the plain move
					// that answers instead in its corner (the owner's decision, 2026-11-27).
					float alpha = !answer.learned() ? UNLEARNED_ALPHA : readiness.ready() ? 1.0F : NOT_READY_ALPHA;
					memoryIcon(gfx, cell, answer.owner().getName(), alpha);
					if (readiness.cooling()) sweep(gfx, cell, readiness.sweep());
					// A family answering wears its bracket on the well's rim (closing pass); a school move's letter is the cell's own.
					frame(gfx, font, player, cell, answer.owner(), MemoryFrameLayout.Kind.FAMILY);
					// A school move's readout over its cell, keyed by its owner (blood moveset, stage 3: the Dead Pledge).
					MovesetReadouts.fill(gfx, player, answer.owner().getName(), cell.x(), cell.y(), cell.w(), cell.h());
					if (!readiness.ready()) {
						reason = readiness.reasonKey();
						if (answer.plain() != null) plainInset(gfx, player, cell, answer.plain());
					}
				}
			}
			// The form's cell sits under the movement slot: its reason shows there when the movement has none.
			if (slot == MovesetSlot.MOVE && reason == null) reason = formReason;
			reasons.add(reason);
			if (slot == MovesetSlot.MOVE) drawMoveParts(gfx, player, cell);
			if (lit) ScreenDrawUtils.drawSimpleBorder(gfx, cell.x(), cell.y(), cell.w(), cell.h(), LIT);
			letter(gfx, font, Component.translatable(slot.langKey() + ".short"), cell, false, gui);
		}
		drawReasons(gfx, font, layout, reasons, named, gui);
	}

	/**
	 * Each not-ready slot's reason in the row under the slots, faint, in the binding's black; neighbours with the same
	 * reason share one label. Every reason is read in full (BM-154): side by side at the label scale when they fit, else
	 * smaller, else stacked on the row's two lines, else in their shorter lines ({@code <key>.short})
	 * ({@link MovesetHudLayout#planReasons}). On one line each label has its own well; stacked, the row is one well. A slot
	 * marked in {@code named} carries a name instead (a form's finisher), drawn in the label colour.
	 */
	private static void drawReasons(GuiGraphics gfx, Font font, MovesetHudLayout layout, List<String> reasons,
			boolean[] named, int gui) {
		if (reasons.stream().allMatch(Objects::isNull)) return;
		List<String> shortened = new ArrayList<>(reasons.size());
		for (String key : reasons) shortened.add(key != null && Language.getInstance().has(key + ".short") ? key + ".short" : key);
		MovesetHudLayout.ReasonPlan plan = layout.planReasons(reasons, shortened,
				key -> font.width(Component.translatable(key)), font.lineHeight, TEXT_SCALE, gui);
		if (plan.lines() > 1) textWell(gfx, layout.reasons());
		for (MovesetHudLayout.ReasonLabel label : plan.labels()) {
			if (plan.lines() <= 1) textWell(gfx, label.box());
			boolean name = label.first() < named.length && named[label.first()];
			centred(gfx, font, Component.translatable(label.reason()),
					new Box(label.box().x() + 1, label.box().y(), label.box().w() - 2, label.box().h()),
					name ? NAME : REASON_TEXT, 0, gui, plan.scale());
		}
	}

	/** The finisher's lang key for the weapon form {@code held}, or null for a form that names none. */
	private static String finisherKey(ItemStack held) {
		String form = LivingStaffWeaponFormHelper.currentFormName(held);
		if (form == null || form.isEmpty()) return null;
		String key = FINISHER_PREFIX + form;
		return Language.getInstance().has(key) ? key : null;
	}

	// ── The form G flicks ──

	/**
	 * The Cradle Temper's weapon form in the bottom row's last cell, under G's key as bound ({@link FormFlick#readiness}):
	 * with the form out, the weapon itself, ringed, since G takes it back; else the form's icon, ringed while G would flick
	 * it out, faint while it is still to be learned, dim while G cannot answer, the lockout swept off it. A Mortem form
	 * not yet the player's is neither drawn nor named (the owner's answer, 2026-11-28), and plain blood's cell stays empty.
	 * Returns why G would not answer now, as a lang key, or null when it would.
	 */
	private static String drawForm(GuiGraphics gfx, Font font, Player player, Box cell, int gui) {
		well(gfx, cell);
		MoveReadiness readiness = FormFlick.readiness(player);
		if (Moveset.formOut(player)) {
			gfx.renderItem(player.getMainHandItem(), cell.x() + 1, cell.y() + 1);
		} else {
			BloodManipulation form = FormFlick.formFor(player);
			if (form != null && !veiled(player, form)) {
				// A fitting's form (the Living Harpoon) is never learned: the seated charm gives it.
				boolean known = FormFlick.override(player) != null || Moveset.knows(player, form);
				float alpha = !known ? UNLEARNED_ALPHA : readiness.ready() ? 1.0F : NOT_READY_ALPHA;
				memoryIcon(gfx, cell, form.getName(), alpha);
			}
		}
		if (readiness.cooling()) sweep(gfx, cell, readiness.sweep());
		if (readiness.ready()) ScreenDrawUtils.drawSimpleBorder(gfx, cell.x(), cell.y(), cell.w(), cell.h(), LIT);
		letter(gfx, font, flickKey(font), cell, true, gui);
		return readiness.reasonKey();
	}

	/** Whether {@code form} is one the HUD must not show yet: still to be learned, and its reason is the veiled one. */
	private static boolean veiled(Player player, BloodManipulation form) {
		if (FormFlick.override(player) != null || Moveset.knows(player, form)) return false;
		return Moveset.cradleTemper(player).flatMap(FormFlickRules::formFor)
				.map(row -> FormFlickRules.VEILED.equals(row.unlearnedReason())).orElse(false);
	}

	/** G's key as bound, in the cell's corner; the short "G" when the binding's name is too long for it. */
	private static Component flickKey(Font font) {
		Component bound = KeyMappings.movesetFlick.getTranslatedKeyMessage();
		return font.width(bound) <= 12 ? bound : Component.translatable("hud.hemomancy.moveset.flick.short");
	}

	/** The plain-blood move that answers instead, small and faint in the cell's top-right corner on a dark backing. */
	private static void plainInset(GuiGraphics gfx, Player player, Box cell, BloodManipulation plain) {
		int x = cell.right() - 10, y = cell.y() + 1;
		gfx.fill(x - 1, y, x + 9, y + 10, INSET_BACK);
		float alpha = Moveset.knows(player, plain) ? PLAIN_INSET_ALPHA : UNLEARNED_ALPHA;
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1, 1, 1, alpha);
		gfx.blit(ManipulationIconResolver.base(plain.getName()), x, y + 1, 8, 8, 0F, 0F, 16, 16, 16, 16);
		gfx.blit(ManipulationIconResolver.overlay(plain.getName()), x, y + 1, 8, 8, 0F, 0F, 16, 16, 16, 16);
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	/**
	 * Who answers {@code slot} now and whether they are learned, the owner null when nothing answers; for a move ahead of
	 * plain blood, whether it can answer right now ({@link Moveset#readiness}) and the plain move that answers when not.
	 */
	private record Answer(BloodManipulation owner, boolean learned, MoveReadiness readiness, BloodManipulation plain) {
	}

	/**
	 * The active family's move or its Temper's school move when one answers ({@link Moveset#answering}, which only
	 * names a known owner), with its readiness, else plain blood's owner for the slot, faint until learned. The plain
	 * guard's block needs nothing learned; its owner is the parry. A school movement shows its owner; the pips still read
	 * plain blood's parts, which answer whatever it leaves to them.
	 */
	private static Answer answer(Player player, MovesetSlot slot) {
		Optional<BloodManipulation> answering = Moveset.answering(player, slot);
		if (answering.isPresent()) {
			return new Answer(answering.get(), true, readiness(player, slot), Moveset.plainOwner(slot).orElse(null));
		}
		Optional<BloodManipulation> owner = Moveset.plainOwner(slot);
		return owner.map(registered -> new Answer(registered, Moveset.knows(player, registered), MoveReadiness.READY, null))
				.orElse(new Answer(null, false, MoveReadiness.READY, null));
	}

	/** {@link Moveset#readiness}, read once a client tick per slot: a pick, a line of light samples, a node search. */
	private static MoveReadiness readiness(Player player, MovesetSlot slot) {
		long tick = player.level().getGameTime();
		if (tick != readinessTick || player != readinessPlayer) {
			Arrays.fill(READINESS, null);
			readinessTick = tick;
			readinessPlayer = player;
		}
		MoveReadiness cached = READINESS[slot.ordinal()];
		if (cached == null) READINESS[slot.ordinal()] = cached = Moveset.readiness(player, slot);
		return cached;
	}

	/**
	 * Three pips in the movement cell's corner: the rush, the cling and the tendon, each lit once its memory is known. A
	 * school movement whose gestures take the press (its kit says so, as the Reliquary reads it) shows the rush pip in
	 * bone: the press is the school's; the hold's cling and tendon stay plain blood's wherever they would take.
	 */
	private static void drawMoveParts(GuiGraphics gfx, Player player, Box cell) {
		int y = cell.bottom() - 3;
		boolean schoolPress = Moveset.answering(player, MovesetSlot.MOVE)
				.filter(owner -> Moveset.gestures(owner, MovesetSlot.MOVE).stream().anyMatch(row -> row.gesture().press()))
				.isPresent();
		for (MovePart part : MovePart.values()) {
			boolean known = Moveset.moveOwner(part).filter(owner -> Moveset.knows(player, owner)).isPresent();
			int x = cell.right() - 3 - (MovePart.values().length - 1 - part.ordinal()) * 3;
			int colour = part == MovePart.RUSH && schoolPress ? BONE : known ? PIP_ON : PIP_OFF;
			gfx.fill(x, y, x + 2, y + 2, colour);
		}
	}

	// ── The open grip's verbs ──

	private static void drawVerbs(GuiGraphics gfx, Font font, Player player, List<Box> cells, int gui) {
		Optional<Verb> channelled = VerbChannel.channelling(player);
		for (Verb verb : Verb.values()) {
			Box cell = cells.get(verb.ordinal());
			// A well two cells wide: the hollow, then the binding's black above and its iron lip below.
			gfx.fill(cell.x() + 1, cell.y() + 1, cell.right() - 1, cell.bottom() - 1, WELL);
			ScreenDrawUtils.drawBevelBorder(gfx, cell.x(), cell.y(), cell.w(), cell.h(), WELL_DARK, WELL_LIGHT);
			Box icon = new Box(cell.x(), cell.y(), MovesetHudLayout.CELL, MovesetHudLayout.CELL);
			memoryIcon(gfx, icon, verb == Verb.PROJECT ? PROJECTION_ICON : ABSORPTION_ICON, 1.0F);
			boolean lit = channelled.orElse(null) == verb;
			// The short name ("Project", "Absorb"): the full one cannot fit beside the icon at a readable size.
			centred(gfx, font, Component.translatable(verb.langKey() + ".short"),
					new Box(icon.right(), cell.y(), cell.right() - icon.right() - 1, cell.h()), lit ? NAME : FAINT_TEXT, 0, gui);
			if (lit) ScreenDrawUtils.drawSimpleBorder(gfx, cell.x(), cell.y(), cell.w(), cell.h(), LIT);
		}
	}

	// ── The selected memory ──

	/**
	 * The radial's one selected memory, which R casts (the owner's correction, 2026-11-27): its icon in the bottom row's
	 * cell under R's key with its cooldown sweeping off it, and its name in the well beside it, with the seconds still to
	 * run while it cools. Nothing selected (or selected but no longer on the radial) leaves the cell empty and says so.
	 */
	private static void drawSelected(GuiGraphics gfx, Font font, Player player, Box cell, Box nameWell, int gui) {
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		well(gfx, cell);
		textWell(gfx, nameWell);
		MemorySlotRef ref = known.getSelectedMemoryRef();
		Component name = null;
		long seconds = 0;
		if (ref != null && !ref.id().isEmpty() && known.isMemoryEquipped(ref)) {
			if (ref.kind() == MemoryEntryKind.MANIPULATION) {
				BloodManipulation selected = ManipulationInit.getByName(ref.id());
				if (selected != null) {
					memoryIcon(gfx, cell, selected.getName(), Moveset.knows(player, selected) ? 1.0F : UNLEARNED_ALPHA);
					sweep(gfx, cell, selected, player);
					frame(gfx, font, player, cell, selected, null);
					name = selected.getDisplayName();
					long remaining = selected.getRemainingCooldownTicks(player);
					if (remaining > 0) seconds = Math.max(1L, (remaining + 19L) / 20L);
				}
			} else {
				Optional<ThelemicMemory> memory = ref.thelemicMemory();
				if (memory.isPresent()) {
					gfx.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(Hemomancy.rloc("tincture_" + memory.get().id()))),
							cell.x() + 1, cell.y() + 1);
					name = Component.translatable("thelemic_memory.hemomancy." + memory.get().id());
				}
			}
		}
		letter(gfx, font, castKey(font), cell, true, gui);
		Box text = new Box(nameWell.x() + 2, nameWell.y(), nameWell.w() - 4, nameWell.h());
		if (name == null) {
			centred(gfx, font, Component.translatable("hud.hemomancy.moveset.nothing_selected"), text, FAINT_TEXT, 0, gui);
		} else if (seconds > 0) {
			centred(gfx, font, Component.translatable("hud.hemomancy.moveset.selected.cooling", name, seconds), text,
					FAINT_TEXT, 0, gui);
		} else {
			centred(gfx, font, name, text, NAME, 0, gui);
		}
	}

	/** R's key as bound, in the cell's corner; the short "R" when the binding's name is too long for it. */
	private static Component castKey(Font font) {
		Component bound = KeyMappings.useManip.getTranslatedKeyMessage();
		return font.width(bound) <= 12 ? bound : Component.translatable("hud.hemomancy.moveset.selected.short");
	}

	/** A long well for a line of text: the hollow, then the binding's black above and its iron lip below. */
	private static void textWell(GuiGraphics gfx, Box box) {
		gfx.fill(box.x() + 1, box.y() + 1, box.right() - 1, box.bottom() - 1, WELL);
		ScreenDrawUtils.drawBevelBorder(gfx, box.x(), box.y(), box.w(), box.h(), WELL_DARK, WELL_LIGHT);
	}

	/** The cooldown still to run: the icon darkened from the top, with a bone line where the dark ends. */
	private static void sweep(GuiGraphics gfx, Box cell, BloodManipulation selected, Player player) {
		long remaining = selected.getRemainingCooldownTicks(player);
		if (remaining <= 0) return;
		sweep(gfx, cell, remaining / (float) Math.max(remaining, selected.getCooldownTicks()));
	}

	/** {@code share} of a rest still to run, the icon darkened from the top, with a bone line where the dark ends. */
	private static void sweep(GuiGraphics gfx, Box cell, float share) {
		if (share <= 0.0F) return;
		int h = Mth.clamp(Mth.ceil(16.0F * share), 1, 16);
		gfx.fill(cell.x() + 1, cell.y() + 1, cell.x() + 17, cell.y() + 1 + h, SWEEP);
		if (h < 16) gfx.fill(cell.x() + 1, cell.y() + 1 + h, cell.x() + 17, cell.y() + 2 + h, SWEEP_EDGE);
	}

	// ── Drawing ──

	private static void well(GuiGraphics gfx, Box cell) {
		ScreenDrawUtils.drawSlotWell(gfx, cell.x() + 1, cell.y() + 1, WELL_DARK, WELL, WELL_LIGHT);
	}

	/** A memory's icon, or the crest of a heavy family that has one ({@link MemoryIconFrames#crest}). */
	private static void memoryIcon(GuiGraphics gfx, Box cell, String id, float alpha) {
		Optional<ResourceLocation> crest = Moveset.heavyFamily(ManipulationInit.getByName(id)) ? MemoryIconFrames.crest(id) : Optional.empty();
		if (crest.isPresent()) {
			blitIcon(gfx, cell, crest.get(), alpha);
			return;
		}
		blitIcon(gfx, cell, ManipulationIconResolver.base(id), alpha);
		blitIcon(gfx, cell, ManipulationIconResolver.overlay(id), alpha);
	}

	/**
	 * The frame {@code owner}'s kind wears (closing pass), on the well's rim round the icon; only {@code only} when one
	 * is named. A known tool's frame is the Reliquary's alone.
	 */
	private static void frame(GuiGraphics gfx, Font font, Player player, Box cell, BloodManipulation owner, MemoryFrameLayout.Kind only) {
		MemoryIconFrames.Frame frame = MemoryIconFrames.frameFor(owner, player);
		if (frame.kind() == MemoryFrameLayout.Kind.TOOL || only != null && frame.kind() != only) return;
		MemoryIconFrames.draw(gfx, font, frame, cell.x() + 1, cell.y() + 1, 16, 1);
	}

	private static void blitIcon(GuiGraphics gfx, Box cell, ResourceLocation texture, float alpha) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1, 1, 1, alpha);
		gfx.blit(texture, cell.x() + 1, cell.y() + 1, 16, 16, 0F, 0F, 16, 16, 16, 16);
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}

	/** A small letter in the cell's top-left corner, or its bottom-left for the cast key, at whole screen pixels. */
	private static void letter(GuiGraphics gfx, Font font, Component letter, Box cell, boolean bottom, int gui) {
		float scale = whole(LETTER_SCALE, gui);
		float y = bottom ? cell.bottom() - 1 - Math.round(7 * scale * gui) / (float) gui : cell.y() + 2;
		gfx.pose().pushPose();
		gfx.pose().translate(cell.x() + 2, y, 200.0F);
		gfx.pose().scale(scale, scale, 1.0F);
		gfx.drawString(font, letter, 0, 0, BONE, true);
		gfx.pose().popPose();
	}

	// ── The living binding round the seats ──

	/**
	 * The blood HUD's binding grown round the seats with {@link HudBinding#seated}, at {@code scale} GUI pixels per art
	 * pixel from a corner {@link BloodHudLayout#MARGIN} art pixels out, so its lattice shows between the wells and its
	 * band rings them. Its red darkens with the HUD's heartbeat.
	 */
	private static void drawBinding(GuiGraphics gfx, Player player, Box seats, float scale, float seconds) {
		HudMasks masks = BloodVolumeOverlay.masks();
		if (masks == null) return;
		int seatW = Mth.ceil(seats.w() / scale), seatH = Mth.ceil(seats.h() / scale);
		int artW = seatW + ART_MARGIN * 2, artH = seatH + ART_MARGIN * 2;
		if (binding == null || artW != bindingW || artH != bindingH) {
			binding = HudBinding.seated(artW, artH, List.of(new Rect(ART_MARGIN, ART_MARGIN, seatW, seatH)), masks.binding());
			bindingW = artW;
			bindingH = artH;
		}
		int degree = Mth.clamp(HemoCapabilityAccess.getPlayerDegreeNumber(player), 0, 8);
		boolean apotheos = degree >= 8 && HemoCapabilityAccess.getInitiatoryDegree(player).getArchonPath() == EnumArchonPath.APOTHEOS;
		var volume = HemoCapabilityAccess.getBloodVolume(player);
		float ratio = volume.getMaxBloodVolume() > 0
				? (float) Mth.clamp(volume.getBloodVolume() / volume.getMaxBloodVolume(), 0, 1) : 0F;
		gfx.pose().pushPose();
		gfx.pose().translate(seats.x() - ART_MARGIN * scale, seats.y() - ART_MARGIN * scale, 0.0F);
		gfx.pose().scale(scale, scale, 1.0F);
		BINDING_TEXTURES.draw(gfx, binding, List.of(artW, artH), degree, apotheos, seconds, ratio);
		gfx.pose().popPose();
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
	}

	/** Forgets the binding; the next frame grows it again from the current resources. */
	public static void clearCaches() {
		BINDING_TEXTURES.release();
		readinessPlayer = null;
		binding = null;
		bindingW = -1;
	}
}
