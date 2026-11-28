package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.screen.tile.functional.HarbingerEquipmentScreen;
import com.vincenthuto.hemomancy.client.screen.tile.functional.StaffCradleLayout;
import com.vincenthuto.hemomancy.client.screen.tile.functional.StaffCradleScreen;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.StaffCradleBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.CradleMoveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.menu.tile.crafting.ScarMenuProvider;
import com.vincenthuto.hemomancy.common.menu.tile.functional.StaffCradleMenu;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.StaffCradleBlockEntity;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Input;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Shot;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The Staff Cradle in the moveset tuning client (2026-11-27): the block empty and with a Staff seated, then its screen
 * with the Staff's moveset set at a Temper and heavy (Congeatio's Grasp), a family with variants (the needles, the Fan
 * chosen), a fitting on the Staff's head, a family with slots still to learn (Lux's guard and movement forgotten), plain
 * blood (the default) and Animus with plain blood's whip as its heavy; then the Scarlet Vanity without its old fitting
 * slot, and a player holding a fitted Staff and a weapon form of it; then every weapon form with two fittings, from a
 * close side camera and in the first person ({@code cradle-fitted-}). {@code -PmovesetOnly=cradle} runs only these.
 *
 * <p>The Staff sits in the Cradle only while its owner has the Cradle's menu open, so the seated block's still opens the
 * menu and then lays the screen aside on this client alone: the server still holds the menu open and the Staff seated.
 * Each shot opens the Cradle once its pose is done, through the block's own {@link StaffCradleBlock#open}, so the
 * seating and the menu are real.
 */
public final class StaffCradleMovesetScene implements MovesetTuningScene {
	/** The families the shots read, one of several Tempers, their forms, and what the player has equipped at the Reliquary. */
	private static final List<String> FAMILIES = List.of("glacial_grasp", "blood_needle", "blood_binding", "hematic_flare",
			"vitric_combustion", "synaptic_jolt", "insatiable_hunger", "blood_eclipse", "blood_shot", "blood_cloud");
	private static final List<String> FORMS = List.of("blood_needle_fan", "blood_needle_lance", "cryogenic_pulse",
			"rimebound_sentence", "lingering_blood_binding", "chain_blood_binding", "white_verdict", "guided_blood_shot");
	private static final List<String> CARRIED = List.of("glacial_grasp", "blood_needle", "hemorrhage");
	/** Plain blood's whip, which Animus may choose as its heavy. */
	private static final String PLAIN_WHIP = "blood_lash";
	/** Lux's school guard and movement, forgotten for the unlearned still. */
	private static final List<String> FORGOTTEN = List.of("specular_pane", "radiant_wake");
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 SIDE_STAND = new Vec3(1.7, 0, 0.4);
	private static final Vec3 CRADLE = new Vec3(0.0, 0, 2.0);
	private static final Vec3 CRADLE_FACE = CRADLE.add(0.5, 0.8, 0.5);
	private static final int SETTLE_TICKS = 14;
	/** The held stills look past the Cradle; their weapon form is the axe, which keeps the Staff's fitting. */
	private static final Vec3 HELD_AIM = new Vec3(0.5, 1.2, 7.5);
	private static final String HELD_FORM = "conjure_axe";
	/** The eight weapon forms, and the seven fittings in the order the Cradle's stills give them out. */
	private static final List<String> WEAPON_FORMS = List.of("conjure_axe", "conjure_spear", "conjure_claws", "conjure_crossbow",
			"conjure_torch", "conjure_flail", "conjure_sickle", "conjure_blade");
	private static final List<String> FITTINGS = List.of("worn_vow_fitting", "barbed_fitting", "chitinite_fitting",
			"prismatic_fitting", "crimson_vestment_fitting", "monolithic_frame_fitting", "assumed_limb_fitting");
	/** The fitted-form stills' side camera: close, in front of the caster's right hand, looking at it. */
	private static final Vec3 HELD_CAMERA = new Vec3(-1.9, 1.45, 2.7);
	private static final Vec3 HELD_LOOK = new Vec3(0.1, 0.85, 0.6);

	/** Whether this shot has asked the server to open the Cradle; reset by each scene. */
	private static volatile boolean opened;
	/** The game tick the seated still laid its screen aside, or -1. */
	private static volatile long hiddenAt = -1;
	/** A hand-worked screen shot's next click, the game tick it went out (-1 before), and whether its result was logged. */
	private static volatile int step;
	private static volatile long clickedAt = -1;
	/** The game tick the last click was answered, and the ticks a hand waits after it before the next click. */
	private static volatile long answeredAt = Long.MIN_VALUE / 2;
	private static final int CLICK_GAP = 8;
	private static volatile boolean readLogged;

	@Override
	public String name() {
		return "cradle";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		shots.add(new Shot("cradle-block-empty", null, StaffGrip.WEAPON, false, SIDE_STAND, CRADLE_FACE, Input.NONE,
				mc -> quiet(mc) && MovesetTuningClient.waited(SETTLE_TICKS), 2, 1, (level, player) -> stage(level, player, Setup.PLAIN)));
		shots.add(new Shot("cradle-block-seated", null, StaffGrip.WEAPON, false, SIDE_STAND, CRADLE_FACE, Input.NONE,
				StaffCradleMovesetScene::seatedAndAside, 2, 1, (level, player) -> stage(level, player, Setup.PLAIN)));
		shots.add(screen("cradle-screen-family", "glacial_grasp", Setup.PLAIN));
		shots.add(screen("cradle-screen-variant", "blood_needle", Setup.PLAIN));
		shots.add(screen("cradle-screen-fitting", "blood_binding", Setup.FITTING));
		shots.add(screen("cradle-screen-unlearned", "hematic_flare", Setup.UNLEARNED));
		// Plain blood, the Staff's default; and Animus with plain blood's whip chosen over its families.
		shots.add(screen("cradle-screen-plain", null, Setup.PLAIN));
		shots.add(screen("cradle-screen-animus-whip", PLAIN_WHIP, Setup.PLAIN));
		// The moveset set by hand on the screen (2026-11-27), from plain blood: the needles' Temper clicked, then the needles
		// as its heavy, then Blood Needle itself as the variant (the stage left the Fan chosen), then the Fan again. Each
		// click waits for the server's answer before the next; the panel on the right reads the result.
		String needles = "blood_needle", fan = "blood_needle_fan";
		shots.add(clicked("cradle-pick-temper", List.of(Click.temper(needles))));
		shots.add(clicked("cradle-pick-heavy", List.of(Click.temper(needles), Click.family(needles))));
		shots.add(clicked("cradle-pick-variant-needle", List.of(Click.temper(needles), Click.family(needles),
				Click.variant(needles, needles))));
		shots.add(clicked("cradle-pick-variant-fan", List.of(Click.temper(needles), Click.family(needles),
				Click.variant(needles, needles), Click.variant(needles, fan))));
		shots.add(new Shot("cradle-vanity", null, StaffGrip.WEAPON, false, STAND, CRADLE_FACE, Input.NONE,
				StaffCradleMovesetScene::vanityOpen, 2, 1, (level, player) -> stage(level, player, Setup.PLAIN)));
		shots.add(new Shot("cradle-held-fitted-third-person", null, StaffGrip.WEAPON, true, STAND, HELD_AIM, Input.NONE,
				mc -> quiet(mc) && MovesetTuningClient.waited(SETTLE_TICKS), 2, 1, (level, player) -> stage(level, player, Setup.HELD)));
		shots.add(new Shot("cradle-held-form-third-person", null, StaffGrip.WEAPON, true, STAND, HELD_AIM, Input.NONE,
				mc -> quiet(mc) && MovesetTuningClient.waited(SETTLE_TICKS), 2, 1, (level, player) -> {
					stage(level, player, Setup.HELD);
					MovesetTuningClient.form(HELD_FORM);
				}));
		// Every weapon form with two fittings (all seven across the forms), seen close from the side and in the hand.
		for (int index = 0; index < WEAPON_FORMS.size(); index++) {
			String form = WEAPON_FORMS.get(index);
			for (int fitting : new int[] {index % FITTINGS.size(), (index + 3) % FITTINGS.size()}) {
				String fittingId = FITTINGS.get(fitting);
				String name = "cradle-fitted-" + form.substring("conjure_".length()) + "-" + fittingId.replace("_fitting", "");
				shots.add(new Shot(name + "-third-person", null, StaffGrip.WEAPON, true, STAND, HELD_AIM, Input.NONE,
						mc -> quiet(mc) && MovesetTuningClient.waited(SETTLE_TICKS), 2, 1, (level, player) -> {
							stage(level, player, Setup.HELD, fittingId);
							MovesetTuningClient.form(form);
							MovesetTuningClient.camera(HELD_CAMERA, HELD_LOOK);
						}));
				shots.add(new Shot(name + "-first-person", null, StaffGrip.WEAPON, false, STAND, HELD_AIM, Input.NONE,
						mc -> quiet(mc) && MovesetTuningClient.waited(SETTLE_TICKS), 2, 1, (level, player) -> {
							stage(level, player, Setup.HELD, fittingId);
							MovesetTuningClient.form(form);
						}));
			}
		}
		return List.copyOf(shots);
	}

	private enum Setup { PLAIN, FITTING, UNLEARNED, HELD }

	/**
	 * The Cradle's screen with the Staff's moveset set to {@code highlight}'s Temper and, when it is a heavy family (or
	 * plain blood's whip), to it as the heavy; null for plain blood. The pose sets it from the shot's family
	 * ({@link MovesetFixtures#moveset}) after the stage.
	 */
	private static Shot screen(String name, String highlight, Setup setup) {
		return new Shot(name, highlight, StaffGrip.WEAPON, false, STAND, CRADLE_FACE, Input.NONE, screenOn(highlight, setup), 2, 1,
				(level, player) -> stage(level, player, setup));
	}

	/**
	 * The Cradle's screen worked by hand from plain blood: {@code clicks} in turn, each on its cell as the screen lays it
	 * out and each waiting until the client reads its answer; the still once the last has answered, the cursor off the
	 * panel.
	 */
	private static Shot clicked(String name, List<Click> clicks) {
		return new Shot(name, null, StaffGrip.WEAPON, false, STAND, CRADLE_FACE, Input.NONE, mc -> {
			quiet(mc);
			requestOpen(mc, false);
			if (!(mc.screen instanceof StaffCradleScreen screen) || !seated(mc)) return false;
			while (step < clicks.size()) {
				Click click = clicks.get(step);
				if (clickedAt < 0) {
					// At a hand's pace: the Cradle's payload takes one request a tick, so a second click in the same tick is dropped.
					if (mc.level.getGameTime() - answeredAt < CLICK_GAP) return false;
					StaffCradleLayout.Rect cell = click.cell(screen);
					if (cell == null) return false;
					screen.mouseClicked(screen.getGuiLeft() + cell.x() + cell.w() / 2.0D, screen.getGuiTop() + cell.y() + cell.h() / 2.0D, 0);
					clickedAt = mc.level.getGameTime();
					Hemomancy.LOGGER.info("MOVESET_REVIEW {} clicked {}", name, click.what());
				}
				if (!click.answered(mc, screen)) {
					if (mc.level.getGameTime() - clickedAt == 60) Hemomancy.LOGGER.warn("MOVESET_REVIEW {} no answer to {}", name, click.what());
					return false;
				}
				step++;
				clickedAt = -1;
				answeredAt = mc.level.getGameTime();
			}
			cursorAway(mc);
			if (!readLogged) Hemomancy.LOGGER.info("MOVESET_REVIEW {} reads temper={} heavy={} variant={}", name,
					CradleMoveset.temper(mc.player).map(Enum::name).orElse("-"),
					CradleMoveset.temper(mc.player).flatMap(temper -> CradleMoveset.heavy(mc.player, temper)).map(BloodManipulation::getName)
							.orElse("-"),
					HemoCapabilityAccess.getKnownManipulations(mc.player).getFamilyVariant("blood_needle"));
			readLogged = true;
			return MovesetTuningClient.waited(SETTLE_TICKS);
		}, 2, 1, (level, player) -> {
			stage(level, player, Setup.PLAIN);
			// Plain blood, with no heavy saved for the needles' Temper, so every click is a change.
			EnumBloodTemper temper = ManipulationInit.getByName("blood_needle").getTend();
			MovesetFixtures.cradle(player, temper, "");
			MovesetFixtures.cradle(player, null, "");
			KnownManipulationEvents.syncPlayerEvent(player);
		});
	}

	/** One click on the Cradle's screen: where it lands, and what the client reads once the server has taken it. */
	private record Click(String what, Function<StaffCradleScreen, StaffCradleLayout.Rect> at, BiPredicate<Minecraft, StaffCradleScreen> done) {
		StaffCradleLayout.Rect cell(StaffCradleScreen screen) {
			return at.apply(screen);
		}

		boolean answered(Minecraft mc, StaffCradleScreen screen) {
			return done.test(mc, screen);
		}

		/** {@code id}'s Temper cell; answered once the Staff's moveset is that Temper and the screen reads it. */
		static Click temper(String id) {
			EnumBloodTemper temper = ManipulationInit.getByName(id).getTend();
			return new Click("the Temper " + temper, screen -> StaffCradleLayout.temperCell(temper.ordinal()),
					(mc, screen) -> CradleMoveset.temper(mc.player).orElse(null) == temper && screen.viewedTemper().orElse(null) == temper);
		}

		/** {@code id}'s family cell; answered once it is highlighted and, for a heavy family, the Temper's heavy. */
		static Click family(String id) {
			BloodManipulation family = ManipulationInit.getByName(id);
			return new Click("the family " + id, screen -> {
				int index = indexOf(listed(screen, "families"), id);
				return index < 0 ? null : StaffCradleLayout.familyCell(index);
			}, (mc, screen) -> screen.highlighted().filter(id::equals).isPresent() && (!Moveset.heavyFamily(family)
					|| CradleMoveset.heavy(mc.player, family.getTend()).filter(family::equals).isPresent()));
		}

		/** The variant {@code formId} of the family {@code baselineId}; answered once the family answers with it. */
		static Click variant(String baselineId, String formId) {
			return new Click("the variant " + formId, screen -> {
				List<?> families = listed(screen, "families");
				int index = indexOf(variants(screen), formId);
				return index < 0 || families == null ? null : StaffCradleLayout.variantCell(families.size(), index);
			}, (mc, screen) -> {
				String stored = HemoCapabilityAccess.getKnownManipulations(mc.player).getFamilyVariant(baselineId);
				return formId.equals(baselineId) ? stored == null || stored.isBlank() : formId.equals(stored);
			});
		}
	}

	/** The screen's private list {@code field} (its families), or null. */
	private static List<?> listed(StaffCradleScreen screen, String field) {
		try {
			Field list = StaffCradleScreen.class.getDeclaredField(field);
			list.setAccessible(true);
			return list.get(screen) instanceof List<?> elements ? elements : null;
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not read the Cradle's {}: {}", field, problem.toString());
			return null;
		}
	}

	/** The highlighted family's variants as the screen lists them (its private {@code variants}), or null. */
	private static List<?> variants(StaffCradleScreen screen) {
		try {
			Method variants = StaffCradleScreen.class.getDeclaredMethod("variants", net.minecraft.client.player.LocalPlayer.class);
			variants.setAccessible(true);
			return screen.highlighted().isEmpty() ? null : (List<?>) variants.invoke(screen, Minecraft.getInstance().player);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not read the Cradle's variants: {}", problem.toString());
			return null;
		}
	}

	/** The index of the record in {@code elements} whose {@code memory()} is {@code id}, or -1. */
	private static int indexOf(List<?> elements, String id) {
		if (elements == null) return -1;
		for (int index = 0; index < elements.size(); index++) {
			Object element = elements.get(index);
			try {
				Method memory = element.getClass().getDeclaredMethod("memory");
				memory.setAccessible(true);
				if (memory.invoke(element) instanceof BloodManipulation manipulation && manipulation.getName().equals(id)) return index;
			} catch (ReflectiveOperationException problem) {
				return -1;
			}
		}
		return -1;
	}

	// ── On the client ──

	/**
	 * The Cradle's screen open on its seated Staff with {@code highlight} highlighted (or plain blood read, for null), the
	 * cursor rested off the panel.
	 */
	private static Predicate<Minecraft> screenOn(String highlight, Setup setup) {
		return mc -> {
			quiet(mc);
			requestOpen(mc, setup == Setup.FITTING);
			if (!(mc.screen instanceof StaffCradleScreen screen) || !seated(mc)) return false;
			cursorAway(mc);
			if (setup == Setup.FITTING && !(mc.player.containerMenu instanceof StaffCradleMenu menu
					&& menu.cradle() != null && !menu.cradle().fitting().isEmpty())) return false;
			if (highlight == null) return screen.viewedTemper().isEmpty() && MovesetTuningClient.waited(SETTLE_TICKS);
			return screen.highlight(highlight) && MovesetTuningClient.waited(SETTLE_TICKS);
		};
	}

	/**
	 * The Cradle opened with the Staff seated, then its screen laid aside on this client only (the menu stays open on the
	 * server, so the Staff stays seated), and the block seen for a few ticks.
	 */
	private static boolean seatedAndAside(Minecraft mc) {
		quiet(mc);
		requestOpen(mc, false);
		if (mc.screen instanceof StaffCradleScreen) {
			if (!seated(mc)) return false;
			mc.setScreen(null);
			hiddenAt = mc.level.getGameTime();
			return false;
		}
		long aside = hiddenAt;
		return aside >= 0 && seated(mc) && mc.level.getGameTime() - aside >= 10;
	}

	/** The Scarlet Vanity's screen open, as its block opens it, the cursor rested off the panel. */
	private static boolean vanityOpen(Minecraft mc) {
		if (!opened) {
			MinecraftServer server = mc.getSingleplayerServer();
			if (server == null) return false;
			opened = true;
			UUID uuid = mc.player.getUUID();
			server.execute(() -> {
				ServerPlayer player = server.getPlayerList().getPlayer(uuid);
				if (player != null) player.openMenu(new ScarMenuProvider(true));
			});
		}
		if (!(mc.screen instanceof HarbingerEquipmentScreen)) return false;
		cursorAway(mc);
		return MovesetTuningClient.waited(SETTLE_TICKS);
	}

	/**
	 * Clears the action bar: the stage's variant choice says so there, and the line would sit over the still. Always
	 * true, so a shot's readiness can begin with it.
	 */
	private static boolean quiet(Minecraft mc) {
		mc.gui.setOverlayMessage(Component.empty(), false);
		return true;
	}

	private static boolean seated(Minecraft mc) {
		return mc.level.getBlockEntity(BlockPos.containing(MovesetTuningClient.at(CRADLE))) instanceof StaffCradleBlockEntity cradle
				&& cradle.hasSeatedStaff();
	}

	/** Once a shot: asks the server to open the scene's Cradle as a hand on it would. */
	private static void requestOpen(Minecraft mc, boolean fitting) {
		if (opened) return;
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null) return;
		opened = true;
		UUID uuid = mc.player.getUUID();
		server.execute(() -> openCradle(server.getPlayerList().getPlayer(uuid), fitting));
	}

	/** The cursor in the screen's top left corner, over nothing, so the still shows no tooltip. */
	private static void cursorAway(Minecraft mc) {
		try {
			Field xpos = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
			Field ypos = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
			xpos.setAccessible(true);
			ypos.setAccessible(true);
			xpos.setDouble(mc.mouseHandler, 2.0D);
			ypos.setDouble(mc.mouseHandler, 2.0D);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not move the cursor: {}", problem.toString());
		}
	}

	// ── On the server ──

	/**
	 * The families and their school moves known, three equipped at the Reliquary, the needles' Fan chosen,
	 * the Cradle on the floor ahead; for the unlearned still, Lux's guard and movement forgotten.
	 */
	private static void stage(ServerLevel level, ServerPlayer player, Setup setup) {
		stage(level, player, setup, "prismatic_fitting");
	}

	/** As {@link #stage(ServerLevel, ServerPlayer, Setup)}; a held still's Staff wears the fitting {@code fittingId}. */
	private static void stage(ServerLevel level, ServerPlayer player, Setup setup, String fittingId) {
		opened = false;
		hiddenAt = -1;
		step = 0;
		clickedAt = -1;
		readLogged = false;
		answeredAt = Long.MIN_VALUE / 2;
		// A menu the last shot left open goes first, handing its Staff back.
		player.closeContainer();
		List<String> learned = new ArrayList<>(FAMILIES);
		for (EnumBloodTemper temper : EnumBloodTemper.values())
			for (MovesetSlot slot : MovesetSlot.values())
				Moveset.schoolOwner(temper, slot).map(BloodManipulation::getName).ifPresent(learned::add);
		learned.addAll(FORMS);
		MovesetTuningClient.learnAll(player, learned);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		if (setup == Setup.UNLEARNED) {
			known.getKnownManips().keySet().removeIf(memory -> memory != null && FORGOTTEN.contains(memory.getName()));
		}
		known.setEquippedManipNames(new ArrayList<>(CARRIED));
		FamilyEntries.choose(player, "blood_needle", "blood_needle_fan");
		KnownManipulationEvents.syncPlayerEvent(player);
		// The Staff the last shot's Cradle handed back may carry a fitting; each shot starts from a bare one (or, for the
		// held stills, a fitted one), and no second Staff in the pack.
		for (int slot = 0; slot < player.getInventory().items.size(); slot++) player.getInventory().items.set(slot, ItemStack.EMPTY);
		ItemStack staff = new ItemStack(ItemInit.living_staff.get());
		if (setup == Setup.HELD) {
			LivingStaffFittingHelper.fit(staff, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
					Hemomancy.rloc(fittingId))));
		}
		player.getInventory().selected = 0;
		player.setItemInHand(InteractionHand.MAIN_HAND, staff);
		// Facing the spawn, as a player standing there would have set it.
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(CRADLE)), BlockInit.staff_cradle.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}


	/** Opens the scene's Cradle for {@code player} through the block's own seating; with {@code fitting}, fits the Staff. */
	private static void openCradle(ServerPlayer player, boolean fitting) {
		if (player == null) return;
		BlockPos pos = BlockPos.containing(MovesetTuningClient.at(CRADLE));
		if (!(player.serverLevel().getBlockEntity(pos) instanceof StaffCradleBlockEntity cradle)) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW no Staff Cradle at {}", pos);
			return;
		}
		if (!StaffCradleBlock.open(player, cradle)) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW the Staff Cradle at {} did not open", pos);
			return;
		}
		if (fitting) cradle.setFitting(new ItemStack(ItemInit.prismatic_fitting.get()));
	}
}
