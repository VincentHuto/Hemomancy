package com.vincenthuto.hemomancy.client.screen.overlay;

import com.mojang.blaze3d.systems.RenderSystem;
import com.vincenthuto.hemomancy.client.screen.manips.ManipulationIconResolver;
import com.vincenthuto.hemomancy.client.screen.overlay.MovesetHudLayout.Box;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.menagerie.AnimalTaint;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodAbsorptionItem;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.verb.ReceivesBlood;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbReach;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargeting;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.engram.EngramTracing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The idle verb preview (blood moveset, stage 2: the target decides). Outside the weapon grip, with a verb tool in hand
 * and nothing held, two small marks sit beside the crosshair, Absorption on the left and Projection on the right, as
 * the two buttons are: what each verb would do to the aim now. A memory's icon when one answers
 * ({@link SculptingDispatcher#preview}: the selected tool memory, or the first that answers unasked); the plain verb's
 * own mark when the aimed block receives blood ({@link ReceivesBlood}), or when the plain verb has a creature to dose or
 * draw from; nothing when the pour would only stain. Sneaking with nothing selected pours plainly, so it shows the plain
 * marks. Each verb tool shows its own verb: the Staff's open grip both, a cell hand its one. Hidden while anything is
 * held, where {@code VerbChannelOverlay} names the memory that answered, and outside first person, where vanilla hides
 * the crosshair. Drawn at whole screen pixels ({@link VerbPreviewLayout}) in the living HUD's well colours, partly
 * clear. Worked out once a client tick; safe for the client's own player only.
 */
public final class VerbPreviewOverlay {
	/** The binding's black and iron lip, and a hollow a shade under its lattice, all partly clear. */
	private static final int RIM_DARK = 0xC0040404;
	private static final int RIM_LIGHT = 0xC0343335;
	private static final int HOLLOW = 0x800C0506;
	/** The plain verb's mark is a little quieter than a memory's. */
	private static final float PLAIN_ALPHA = 0.85F;
	private static final String PROJECTION_ICON = "blood_projection";
	private static final String ABSORPTION_ICON = "blood_absorption";

	/** What one verb would do to the aim now. {@code memory} is the answering memory's registry entry, else null. */
	public record Mark(Kind kind, BloodManipulation memory) {
		public enum Kind { NONE, PLAIN, MEMORY }

		public static final Mark NONE = new Mark(Kind.NONE, null);
		public static final Mark PLAIN = new Mark(Kind.PLAIN, null);

		/** The answering memory's id, {@code "plain"} or {@code "none"}: for logs and review stills. */
		public String describe() {
			return switch (kind) {
				case MEMORY -> memory.getName();
				case PLAIN -> "plain";
				case NONE -> "none";
			};
		}
	}

	private static Player cachedFor;
	private static int cachedTick = Integer.MIN_VALUE;
	private static final Map<Verb, Mark> CACHED = new EnumMap<>(Verb.class);

	private VerbPreviewOverlay() {
	}

	public static void renderHUD(GuiGraphics gfx, int width, int height) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (mc.level == null || player == null || !mc.options.getCameraType().isFirstPerson()) return;
		Map<Verb, Mark> marks = marks(player, mc.gui.getGuiTicks());
		if (marks.isEmpty()) return;
		int gui = Math.max(1, (int) mc.getWindow().getGuiScale());
		VerbPreviewLayout layout = VerbPreviewLayout.place(width, height, gui);

		gfx.pose().pushPose();
		// Screen pixels, so the rim and the icon land on whole pixels at every GUI scale.
		gfx.pose().scale(1.0F / gui, 1.0F / gui, 1.0F);
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		marks.forEach((verb, mark) -> {
			if (mark.kind() == Mark.Kind.NONE) return;
			Box box = verb == Verb.PROJECT ? layout.projection() : layout.absorption();
			drawWell(gfx, box, layout.pixel());
			Box icon = layout.icon(box);
			String id = mark.kind() == Mark.Kind.MEMORY ? mark.memory().getName()
					: verb == Verb.PROJECT ? PROJECTION_ICON : ABSORPTION_ICON;
			float alpha = mark.kind() == Mark.Kind.MEMORY ? 1.0F : PLAIN_ALPHA;
			blit(gfx, icon, ManipulationIconResolver.base(id), alpha);
			blit(gfx, icon, ManipulationIconResolver.overlay(id), alpha);
		});
		RenderSystem.setShaderColor(1, 1, 1, 1);
		RenderSystem.disableBlend();
		gfx.pose().popPose();
	}

	/**
	 * The marks to draw for {@code player} now, by verb: empty when the preview does not show. Worked out at most once
	 * per {@code tick}.
	 */
	public static Map<Verb, Mark> marks(Player player, int tick) {
		if (player != cachedFor || tick != cachedTick) {
			cachedFor = player;
			cachedTick = tick;
			CACHED.clear();
			if (shows(player)) for (Verb verb : offered(player)) CACHED.put(verb, mark(player, verb));
		}
		return Collections.unmodifiableMap(CACHED);
	}

	/** Whether the preview shows: active blood, outside the weapon grip, and nothing being held. */
	public static boolean shows(Player player) {
		return player != null && !player.isUsingItem() && !Moveset.weaponGrip(player)
				&& HemoCapabilityAccess.getBloodVolume(player).isActive();
	}

	/**
	 * The verbs the tools in hand offer: both for the Staff in the open grip (the use button projects, the attack button
	 * absorbs), each cell hand its own. None in the weapon grip, which pours nothing.
	 */
	public static Set<Verb> offered(Player player) {
		Set<Verb> verbs = EnumSet.noneOf(Verb.class);
		if (Moveset.weaponGrip(player)) return verbs;
		if (Moveset.openGrip(player) && !EngramTracing.isTracing(player)) verbs.addAll(EnumSet.allOf(Verb.class));
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof BloodProjectionItem) verbs.add(Verb.PROJECT);
			else if (stack.getItem() instanceof BloodAbsorptionItem) verbs.add(Verb.ABSORB);
		}
		return verbs;
	}

	/** What {@code verb} would do to the aim now: the memory that answers, else the plain verb's mark, else nothing. */
	public static Mark mark(Player player, Verb verb) {
		Optional<SculptingDispatcher.Claim> claim = SculptingDispatcher.preview(player, verb);
		if (claim.isPresent()) return new Mark(Mark.Kind.MEMORY, claim.get().selected().manipulation());
		return plainAnswers(player, verb) ? Mark.PLAIN : Mark.NONE;
	}

	/**
	 * Whether the plain verb does more than stain: the aimed block receives blood; for Projection, an animal it would
	 * dose stands in the aim; for Absorption, a creature is in reach to draw from.
	 */
	private static boolean plainAnswers(Player player, Verb verb) {
		Level level = player.level();
		double reach = VerbReach.of(player, verb);
		Set<VerbTargetKind> wants = verb == Verb.PROJECT
				? VerbTargetKind.of(VerbTargetKind.BLOCK, VerbTargetKind.CREATURE) : VerbTargetKind.PLAIN;
		Optional<VerbTarget> aimed = VerbTargeting.pick(level, player, reach, wants);
		if (aimed.isPresent() && aimed.get() instanceof VerbTarget.Block block && ReceivesBlood.test(level, block, player)) {
			return true;
		}
		if (verb == Verb.PROJECT) {
			return aimed.isPresent() && aimed.get() instanceof VerbTarget.Creature creature
					&& AnimalTaint.doseable(creature.living());
		}
		return !BloodAbsorptionItem.absorptionTargets(player, reach).isEmpty();
	}

	/** A well {@code pixel} screen pixels deep: a clear hollow, the binding's black above and left, its iron below and right. */
	private static void drawWell(GuiGraphics gfx, Box box, int pixel) {
		gfx.fill(box.x() + pixel, box.y() + pixel, box.right() - pixel, box.bottom() - pixel, HOLLOW);
		gfx.fill(box.x(), box.y(), box.right(), box.y() + pixel, RIM_DARK);
		gfx.fill(box.x(), box.y() + pixel, box.x() + pixel, box.bottom(), RIM_DARK);
		gfx.fill(box.x() + pixel, box.bottom() - pixel, box.right(), box.bottom(), RIM_LIGHT);
		gfx.fill(box.right() - pixel, box.y() + pixel, box.right(), box.bottom() - pixel, RIM_LIGHT);
	}

	private static void blit(GuiGraphics gfx, Box icon, ResourceLocation texture, float alpha) {
		RenderSystem.enableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1, 1, 1, alpha);
		gfx.blit(texture, icon.x(), icon.y(), icon.w(), icon.h(), 0F, 0F, 16, 16, 16, 16);
		RenderSystem.setShaderColor(1, 1, 1, 1);
	}
}
