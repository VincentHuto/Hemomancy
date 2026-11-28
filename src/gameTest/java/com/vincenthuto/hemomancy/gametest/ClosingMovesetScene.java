package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Input;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Shot;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Target;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * The closing pass's scene in the moveset tuning client (blood moveset, stage 3): the eight Tempers side by side. The
 * moveset panel with one family of each Temper active, and in the open grip; then the Mnemonic Reliquary with every
 * memory known, a family's short tooltip and a memory cast only with R on the radial. Each Reliquary still is read at the review window's size: nothing may run out of its drawer or cover the screen.
 *
 * <p>It runs after the schools' scenes and leaves everything known, so it is the last in {@link MovesetTuningScenes#ALL}.
 * {@code -PmovesetOnly=closing} runs only these.
 */
public final class ClosingMovesetScene implements MovesetTuningScene {
	/** One family of each Temper, for the panel. */
	private static final Map<EnumBloodTemper, String> FAMILIES = new EnumMap<>(Map.of(
			EnumBloodTemper.ANIMUS, "blood_binding",
			EnumBloodTemper.FLAMMEUS, "vitric_combustion",
			EnumBloodTemper.CONGEATIO, "glacial_grasp",
			EnumBloodTemper.FERRIC, "blood_needle",
			EnumBloodTemper.DUCTILIS, "synaptic_jolt",
			EnumBloodTemper.LUX, "hematic_flare",
			EnumBloodTemper.MORTEM, "insatiable_hunger",
			EnumBloodTemper.TENEBRIS, "blood_eclipse"));
	/** The forms the panel's families answer with, so each family's kit is whole. */
	private static final List<String> FORMS = List.of("blood_needle_fan", "blood_needle_lance", "cryogenic_pulse", "rimebound_sentence",
			"exsanguinate", "white_verdict", "umbral_reversal", "soaring_updraft", "lingering_blood_binding", "chain_blood_binding");
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 AHEAD = new Vec3(0.5, 1.2, 7.5);
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final Vec3 RELIQUARY_FACE = RELIQUARY.add(0.5, 0.5, 0.5);
	private static final long MIDNIGHT = 18000L, NOON = 6000L;
	private static final int NIGHT_VISION_TICKS = 20 * 60 * 20;

	@Override
	public String name() {
		return "closing";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// The panel: one family of each Temper in the weapon grip (Tenebris in shade), then the open grip.
		for (EnumBloodTemper temper : EnumBloodTemper.values()) {
			String family = FAMILIES.get(temper);
			shots.add(new Shot("closing-hud-" + temper.name().toLowerCase(java.util.Locale.ROOT), family, StaffGrip.WEAPON, false, STAND,
					AHEAD, Input.NONE, mc -> Moveset.activeTemper(mc.player).orElse(null) == temper && MovesetTuningClient.waited(24), 2, 1,
					(level, player) -> hud(level, player, family, temper == EnumBloodTemper.TENEBRIS)));
		}
		shots.add(new Shot("closing-hud-open-grip", FAMILIES.get(EnumBloodTemper.CONGEATIO), StaffGrip.OPEN, false, STAND, AHEAD, Input.NONE,
				mc -> MovesetTuningClient.waited(24), 2, 1,
				(level, player) -> hud(level, player, FAMILIES.get(EnumBloodTemper.CONGEATIO), false)));
		// Everything known: every drawer as full as it gets, then a family's short tooltip (its line to the Staff Cradle).
		// By default the drawers list only the memories cast on a key alone; the plinth's toggle lists the rest, dimmer.
		shots.add(reliquary("closing-reliquary-all-known", Input.RELIQUARY, opened(false), ClosingMovesetScene::allKnown, Target.away()));
		shots.add(reliquary("closing-reliquary-all-known-toggled", Input.RELIQUARY, opened(true), ClosingMovesetScene::allKnown,
				Target.away()));
		shots.add(reliquary("closing-reliquary-family-tooltip", Input.RELIQUARY, opened(true), ClosingMovesetScene::allKnown,
				Target.known("blood_needle")));
		// The icon frames (C14): a memory cast only with R, equipped, its R-only rim and tab.
		shots.add(reliquary("closing-reliquary-r-only", Input.RELIQUARY, opened(false), ClosingMovesetScene::rOnlyEquipped,
				Target.away()));
		return List.copyOf(shots);
	}

	private static Shot reliquary(String name, Input input, Predicate<Minecraft> ready, BiConsumer<ServerLevel, ServerPlayer> scene,
			Target target) {
		return new Shot(name, null, StaffGrip.WEAPON, false, STAND, RELIQUARY_FACE, input, ready, 0, 1, scene, target);
	}

	/**
	 * The Reliquary open and settled (its layout is rebuilt every ten ticks), its plinth's toggle set to {@code also}: the
	 * toggle is kept for the session, so each shot sets it.
	 */
	private static Predicate<Minecraft> opened(boolean also) {
		return mc -> {
			if (!(mc.screen instanceof MnemonicReliquaryScreen screen)) return false;
			if (MnemonicReliquaryScreen.showsMovesetMemories() != also) screen.showMovesetMemories(also);
			return MovesetTuningClient.waited(14);
		};
	}

	// ── Scenes, on the server ──

	/**
	 * Every school move, the panel's families and their forms known; {@code first} equipped first on the radial; the hour
	 * set.
	 */
	private static void prepare(ServerLevel level, ServerPlayer player, String first, boolean dark) {
		List<String> learned = new ArrayList<>(FAMILIES.values());
		for (EnumBloodTemper temper : EnumBloodTemper.values())
			for (MovesetSlot slot : MovesetSlot.values())
				Moveset.schoolOwner(temper, slot).map(BloodManipulation::getName).ifPresent(learned::add);
		learned.addAll(FORMS);
		MovesetTuningClient.learnAll(player, learned);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		equipped.remove(first);
		equipped.add(0, first);
		for (String family : FAMILIES.values()) if (!equipped.contains(family)) equipped.add(family);
		known.setEquippedManipNames(equipped);
		KnownManipulationEvents.syncPlayerEvent(player);
		level.setDayTime(dark ? MIDNIGHT : NOON);
		if (dark) player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, false, false, false));
		else player.removeEffect(MobEffects.NIGHT_VISION);
	}

	private static void hud(ServerLevel level, ServerPlayer player, String family, boolean dark) {
		prepare(level, player, family, dark);
		MovesetTuningClient.targetScene(level, player);
	}

	/**
	 * What the Reliquary's player carries: a full radial of three (Blood Shot, the needles, Hemorrhage), the pool a
	 * Degree-0 player has, not the pile of families the earlier shots equipped, so the cortex and its count read as a
	 * player's would.
	 */
	private static void carryAPlayersLoad(ServerPlayer player) {
		HemoCapabilityAccess.getKnownManipulations(player).setEquippedManipNames(
				new ArrayList<>(List.of("blood_shot", "blood_needle", "hemorrhage")));
	}

	private static void placeReliquary(ServerLevel level) {
		// Facing the spawn, as a player standing there would have set it.
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/**
	 * {@link #allKnown}, with the first registered memory that casts only on R carried in Hemorrhage's place (the pool
	 * stays full at three), so a relic socket shows the R-cast frame.
	 */
	private static void rOnlyEquipped(ServerLevel level, ServerPlayer player) {
		allKnown(level, player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		ManipulationInit.MANIPS.getEntries().stream().map(holder -> holder.get())
				.filter(memory -> com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.role(memory).orElse(null) == com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool.Role.CASTS)
				.filter(memory -> !FamilyEntries.form(memory.getName()))
				.findFirst().ifPresent(memory -> {
					List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
					equipped.remove("hemorrhage");
					equipped.add(memory.getName());
					known.setEquippedManipNames(equipped);
				});
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	/** Every registered memory known, the needle family's Fan chosen: the drawers as full as they get. */
	private static void allKnown(ServerLevel level, ServerPlayer player) {
		prepare(level, player, FAMILIES.get(EnumBloodTemper.FERRIC), false);
		List<String> every = ManipulationInit.MANIPS.getEntries().stream().map(holder -> holder.get().getName()).toList();
		MovesetTuningClient.learnAll(player, every);
		FamilyEntries.choose(player, "blood_needle", "blood_needle_fan");
		carryAPlayersLoad(player);
		KnownManipulationEvents.syncPlayerEvent(player);
		placeReliquary(level);
	}
}
