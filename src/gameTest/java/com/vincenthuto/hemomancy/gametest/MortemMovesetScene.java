package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.GravewalkClientState;
import com.vincenthuto.hemomancy.client.event.GravewalkClientEvents;
import com.vincenthuto.hemomancy.client.render.outpouring.OutpouringClientState;
import com.vincenthuto.hemomancy.client.render.world.DeadPledgeGeometry;
import com.vincenthuto.hemomancy.client.render.world.GravewalkGeometry;
import com.vincenthuto.hemomancy.client.render.world.HungerDrawGeometry;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.ReapingCutGeometry;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.mortem.DeadPledgeTally;
import com.vincenthuto.hemomancy.common.manipulation.mortem.GravewalkPassages;
import com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawSculpting;
import com.vincenthuto.hemomancy.common.manipulation.mortem.ReapingCutStrike;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Input;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Shot;
import com.vincenthuto.hemomancy.gametest.MovesetTuningClient.Target;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Mortem's scene in the moveset tuning client (blood moveset, stage 3): the Mortem arena. Still husks to cut and reap,
 * a husk carrying three afflictions for the Hunger's roots, afflicted husks round it for the communion's forks, a husk
 * near death for the wrench, a husk that walks in and strikes the pledge, and a dirt run with a one-high gap and a
 * wall at its end for Gravewalk; then the Reliquary's Mortem drawer. Every move and heavy gesture in first and third
 * person.
 *
 * <p>A shot's own client steps (letting go of the heavy, the accent click, the string of cuts, the pledge's points)
 * run in its {@code ready} test, timed from its first check; each scene resets that clock on the server before the
 * pose lands.
 */
public final class MortemMovesetScene implements MovesetTuningScene {
	private static final String HUNGER = "insatiable_hunger";
	/** Every Mortem memory the shots need known; Exsanguinate brings the Hunger to its level. */
	private static final List<String> MORTEM = List.of("hemorrhage", "insatiable_hunger", "exsanguinate", "fruiting_contagion",
			"carrion_communion", "dead_pledge", "gravewalk");

	private static final Vec3 SPAWN = new Vec3(0.5, 0, 0.5);
	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	/** The cut's husk, inside its reach from {@link #NEAR}; the Hunger's, further down the look. */
	private static final Vec3 CUT_HUSK = new Vec3(0.5, 0, 6.3);
	private static final Vec3 TARGET = new Vec3(0.5, 0, 8.5);
	private static final Vec3 TARGET_CHEST = TARGET.add(0, 1.2, 0);
	/** The stage's Mnemonic Reliquary spot, two blocks ahead of the spawn, which its Reliquary input opens. */
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	/** Gravewalk's run: dirt from the spawn, the one-high gap's wall across it, the husk it passes under, the far wall. */
	private static final int GAP_Z = 3, FAR_WALL_Z = 11;
	private static final Vec3 PASSED = new Vec3(1.3, 0, 5.5);
	private static final Vec3 RISE_HUSK = new Vec3(1.2, 0, 8.6);
	private static final float VEIN_WHOLE = 100.0F;
	/** The cut is shot mid-arc: this many ticks into its cue (the edge rides the arc from 1 to 4). */
	private static final int CUT_STILL_AGE = 2;
	/** A cut that has drawn nothing this long after its click is clicked again (the first shot after a world loads). */
	private static final int CUT_RETRY = 12;
	/** The pledge's side camera: across the guarding (off-hand) side, close, on the caster's chest. */
	private static final double PLEDGE_CAMERA_SIDE = -3.0D;
	/** The pledge's frame stands this far ahead of the caster, so the side camera (always 1.5 behind its frame) sees the chest. */
	private static final double PLEDGE_FRAME_AHEAD = 1.5D;
	/** Gravewalk's side camera: across the whole run from outside its walls. */
	private static final Vec3 RUN_MIDDLE = new Vec3(0.5, 1.4, 6.2);
	private static final double RUN_CAMERA_SIDE = 5.5D;
	/** The passage's frame, on the near side of the gap the walker passes under. */
	private static final Vec3 PASSAGE_MIDDLE = new Vec3(0.5, 1.0, 2.2);
	private static final double PASSAGE_CAMERA_SIDE = 4.5D;
	/** The sink's frame, on the spawn where the walk goes under. */
	private static final Vec3 SINK_MIDDLE = new Vec3(0.5, 1.0, 1.6);
	private static final double SINK_CAMERA_SIDE = 3.2D;
	/** The rise's frame, on the exit at the run's far end. */
	private static final Vec3 RISE_MIDDLE = new Vec3(0.5, 1.0, 8.6);
	private static final double RISE_CAMERA_SIDE = 4.2D;

	/** The step clock: game tick of the first ready check, and of the step it waits after. Reset by each scene. */
	private static volatile long started = -1, marked = -1;
	private static volatile int steps;

	@Override
	public String name() {
		return "mortem";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// LIGHT: the cut mid-arc, then a string of three on one husk for the reap's withering seam.
		pair(shots, "mortem-cut", HUNGER, NEAR, CUT_HUSK.add(0, 1.2, 0), Input.TAP, cutShown(CUT_STILL_AGE), 0, 3,
				(level, player) -> huskScene(level, player, CUT_HUSK, 0));
		pair(shots, "mortem-cut-reap", HUNGER, NEAR, CUT_HUSK.add(0, 1.2, 0), Input.NONE, cutsThen(3, 9, 3), 0, 2,
				(level, player) -> huskScene(level, player, CUT_HUSK, 0));
		// HEAVY, the Hunger: the bite on a quick release; the tether on a husk carrying three afflictions; the fruiting on
		// the open accent; the communion's forks; the wrench on a husk near death.
		pair(shots, "mortem-hunger-bite", HUNGER, NEAR, TARGET_CHEST, Input.HOLD_USE, biteShown(2, 2), 0, 2,
				(level, player) -> huskScene(level, player, TARGET, 0));
		pair(shots, "mortem-hunger-draw", HUNGER, NEAR, TARGET_CHEST, Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 24), 0, 3, (level, player) -> huskScene(level, player, TARGET, 3));
		pair(shots, "mortem-hunger-fruit", HUNGER, NEAR, TARGET_CHEST, Input.HOLD_USE, accentAt(3, 4), 0, 3,
				(level, player) -> huskScene(level, player, TARGET, 1));
		pair(shots, "mortem-hunger-communion", HUNGER, NEAR, TARGET_CHEST, Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 24), 0, 3, MortemMovesetScene::communionScene);
		pair(shots, "mortem-hunger-wrench", HUNGER, NEAR, TARGET_CHEST, Input.HOLD_USE, accentAt(18, 3), 0, 3,
				MortemMovesetScene::wrenchScene);
		// GUARD: the pledge raised with three knots on the forearm, a blow pledged where it struck, and what is owed once
		// it closes, with the guard cell's two fills and the panel's line.
		pair(shots, "mortem-pledge-knots", HUNGER, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE, pledgeAt(3, 6.0F, 14), 0, 2,
				MortemMovesetScene::pledgeArena);
		pair(shots, "mortem-pledge-struck", HUNGER, NEAR, new Vec3(0.5, 1.2, 5.5), Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 6) && mc.player.hurtTime > 0, 0, 2, MortemMovesetScene::strikerScene);
		pair(shots, "mortem-pledge-owed", HUNGER, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE, pledgeThenLetGo(3, 6.0F, 10, 3), 0, 3,
				MortemMovesetScene::pledgeArena);
		// MOVE: Gravewalk's sink, its ridge passing under the gap and a husk, lying under at the end, and the rise.
		pair(shots, "mortem-gravewalk-sink", HUNGER, SPAWN, new Vec3(0.5, 0.6, 9.0), Input.MOVE_TAP, walked(under(2)), 0, 1,
				MortemMovesetScene::sinkScene);
		pair(shots, "mortem-gravewalk-passage", HUNGER, SPAWN, new Vec3(0.5, 0.6, 9.0), Input.MOVE_TAP, walked(under(8)), 0, 2,
				MortemMovesetScene::passageScene);
		pair(shots, "mortem-gravewalk-lying", HUNGER, SPAWN, new Vec3(0.5, 0.6, 9.0), Input.MOVE_HOLD, walked(under(24)), 0, 2,
				MortemMovesetScene::riseScene);
		pair(shots, "mortem-gravewalk-rise", HUNGER, SPAWN, new Vec3(0.5, 0.6, 9.0), Input.MOVE_TAP,
				walked(mc -> ManipulationVisualRenderer.showing(ManipulationVisuals.Form.GRAVE_RISE)), 1, 3, MortemMovesetScene::riseScene);
		// The Living Sickle (Mortem's weapon form) keeps its own sneaking use, the mode cycle, and raises no guard; its
		// movement key is Gravewalk.
		shots.add(new Shot("mortem-form-sickle-sneak-use-third-person", "conjure_sickle", StaffGrip.WEAPON, true, NEAR, TARGET_CHEST,
				Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.waited(6)
						&& com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleItem.mode(mc.player.getMainHandItem())
								!= com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingSickleMode.defaultMode()
						&& !com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService.guarding(mc.player)
						&& !(com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.holding(mc.player)
								&& com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds.held(mc.player) == MovesetSlot.GUARD),
				0, 2, (level, player) -> {
					mortem(player);
					MovesetTuningClient.form("conjure_sickle");
				}));
		shots.add(new Shot("mortem-form-sickle-move-third-person", "conjure_sickle", StaffGrip.WEAPON, true, SPAWN, new Vec3(0.5, 0.6, 9.0),
				Input.MOVE_TAP, walked(under(8)), 0, 2, (level, player) -> {
					passageScene(level, player);
					MovesetTuningClient.form("conjure_sickle");
				}));
		// The Reliquary: the Mortem drawer's moveset row (the cut, the pledge and the walk), the Hunger family's tooltip,
		// and its fan held open (the communion is offered there once the kit-offer hook is applied).
		shots.add(new Shot("mortem-reliquary-drawer", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1, MortemMovesetScene::reliquaryScene,
				Target.socket(EnumBloodTemper.MORTEM, MovesetSlot.LIGHT, EnumBloodTemper.MORTEM)));
		// The same row with the pledge and the walk still to be learned: their sockets dim, their tooltips naming the Degree.
		shots.add(new Shot("mortem-reliquary-drawer-dim", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1, MortemMovesetScene::unlearnedScene,
				Target.socket(EnumBloodTemper.MORTEM, MovesetSlot.GUARD, EnumBloodTemper.MORTEM)));
		shots.add(new Shot("mortem-reliquary-drawer-move", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1, MortemMovesetScene::unlearnedScene,
				Target.socket(EnumBloodTemper.MORTEM, MovesetSlot.MOVE, EnumBloodTemper.MORTEM)));
		shots.add(new Shot("mortem-reliquary-hunger-family", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
				Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				MortemMovesetScene::reliquaryScene, Target.known(HUNGER)));
		shots.add(new Shot("mortem-reliquary-hunger-fan", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
				Input.RELIQUARY_HOLD, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(16), 0, 1,
				MortemMovesetScene::reliquaryScene, Target.known(HUNGER)));
		return List.copyOf(shots);
	}

	/** A first-person shot and its third-person twin. */
	private static void pair(List<Shot> shots, String name, String family, Vec3 stand, Vec3 aim, Input input, Predicate<Minecraft> ready,
			int delay, int stills, java.util.function.BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new Shot(name, family, StaffGrip.WEAPON, false, stand, aim, input, ready, delay, stills, scene));
		shots.add(new Shot(name + "-third-person", family, StaffGrip.WEAPON, true, stand, aim, input, ready, delay, stills, scene));
	}

	// ── Scenes (server) ──

	/** Every Mortem memory known, the Hunger family carried, the step clock and every Mortem session reset. */
	private static void mortem(ServerPlayer player) {
		started = -1;
		marked = -1;
		steps = 0;
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// The last shot's walk, pledge, tether, cut string and tear wait, and any hold the side camera let go.
		MovesetTicks.stop(player, GravewalkPassages.TICKER);
		GravewalkPassages.logout(player);
		DeadPledgeTally.clear(player);
		HungerDrawSculpting.logout(player);
		ReapingCutStrike.logout(player);
		StrandService.forgetTaps(player);
		SculptingSessions.end(player, true);
		SculptingSessions.logout(player);
		MovesetHolds.end(player);
		player.setHealth(player.getMaxHealth());
		// The wrench's kill leaves experience on the floor, into every later still.
		player.serverLevel().getEntitiesOfClass(ExperienceOrb.class, player.getBoundingBox().inflate(32.0D)).forEach(ExperienceOrb::discard);
		player.setExperienceLevels(0);
		player.setExperiencePoints(0);
		Minecraft.getInstance().execute(() -> {
			ManipulationVisualRenderer.clearAll();
			OutpouringClientState.clear();
			ReapingCutGeometry.clear();
			HungerDrawGeometry.clear();
			DeadPledgeGeometry.clear();
			GravewalkGeometry.clear();
		});
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		if (!equipped.contains(HUNGER)) equipped.add(HUNGER);
		known.setEquippedManipNames(equipped);
		known.setFamilyVariant(HUNGER, "");
		MovesetTuningClient.learnAll(player, MORTEM);
		for (String cast : MORTEM) {
			var manipulation = ManipulationInit.getByName(cast);
			if (manipulation != null) manipulation.capCooldown(player, 0);
		}
	}

	/** A still husk at {@code offset} carrying {@code afflictions} of Mortem's (Necrosis, Blood Loss, Wither, the Hunger). */
	private static Husk husk(ServerLevel level, ServerPlayer player, Vec3 offset, int afflictions) {
		Husk husk = MovesetTuningClient.husk(level, offset, true);
		if (husk == null) return null;
		if (afflictions >= 1) SchoolStates.apply(player, husk, SchoolState.NECROSIS, 600);
		if (afflictions >= 2) husk.addEffect(new MobEffectInstance(EffectInit.blood_loss, 600, 0, false, true), player);
		if (afflictions >= 3) husk.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 0, false, true), player);
		if (afflictions >= 4) husk.addEffect(new MobEffectInstance(EffectInit.insatiable_hunger, 600, 0, false, true), player);
		return husk;
	}

	private static void huskScene(ServerLevel level, ServerPlayer player, Vec3 at, int afflictions) {
		mortem(player);
		Husk husk = husk(level, player, at, afflictions);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** The communion chosen; a husk with three afflictions under the aim and three afflicted ones round it, one clean. */
	private static void communionScene(ServerLevel level, ServerPlayer player) {
		mortem(player);
		HemoCapabilityAccess.getKnownManipulations(player).setFamilyVariant(HUNGER, "carrion_communion");
		KnownManipulationEvents.syncPlayerEvent(player);
		Husk first = husk(level, player, TARGET, 3);
		Husk a = husk(level, player, TARGET.add(2.6, 0, 1.4), 2);
		Husk b = husk(level, player, TARGET.add(-2.8, 0, 1.0), 1);
		Husk c = husk(level, player, TARGET.add(0.6, 0, 3.6), 3);
		// Clear of the side camera's line to the first body, so the forks read past it.
		Husk clean = husk(level, player, TARGET.add(1.8, 0, -2.4), 0);
		if (first != null && a != null && b != null && c != null && clean != null)
			MovesetTuningClient.sceneMobs(first.getId(), a.getId(), b.getId(), c.getId(), clean.getId());
	}

	/** A husk with its rot banked and its health under a third: the wrench executes it. */
	private static void wrenchScene(ServerLevel level, ServerPlayer player) {
		mortem(player);
		Husk husk = husk(level, player, TARGET, 3);
		if (husk == null) return;
		husk.setHealth(husk.getMaxHealth() * 0.25F);
		MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** A husk that walks in and strikes the raised pledge. */
	private static void strikerScene(ServerLevel level, ServerPlayer player) {
		mortem(player);
		MovesetTuningClient.frame(NEAR.add(0, 1.1, PLEDGE_FRAME_AHEAD), PLEDGE_CAMERA_SIDE);
		Husk striker = MovesetTuningClient.husk(level, new Vec3(0.5, 0, 6.0), false);
		if (striker == null) return;
		striker.setTarget(player);
		MovesetTuningClient.sceneMobs(striker.getId());
	}

	/** The empty arena, the side camera brought round to the guarding forearm. */
	private static void pledgeArena(ServerLevel level, ServerPlayer player) {
		mortem(player);
		MovesetTuningClient.frame(NEAR.add(0, 1.1, PLEDGE_FRAME_AHEAD), PLEDGE_CAMERA_SIDE);
	}

	/**
	 * Gravewalk's run: dirt under the walk, a wall across it with a one-high gap at the floor to pass under, a still husk
	 * on the path, another at the exit to rise among, and a wall at the far end.
	 */
	private static void runScene(ServerLevel level, ServerPlayer player) {
		mortem(player);
		// The default side camera would stand behind the gap's wall and be pulled in against it.
		MovesetTuningClient.frame(RUN_MIDDLE, RUN_CAMERA_SIDE);
		for (BlockPos pos : BlockPos.betweenClosed(block(-2, -1, 0), block(3, -1, FAR_WALL_Z)))
			level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(block(-3, 1, GAP_Z), block(4, 3, GAP_Z)))
			level.setBlock(pos, Blocks.MUD_BRICKS.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(block(-3, 0, FAR_WALL_Z), block(4, 3, FAR_WALL_Z)))
			level.setBlock(pos, Blocks.MUD_BRICKS.defaultBlockState(), 2);
		Husk passed = husk(level, player, PASSED, 0);
		Husk risen = husk(level, player, RISE_HUSK, 0);
		if (passed != null && risen != null) MovesetTuningClient.sceneMobs(passed.getId(), risen.getId());
	}

	/** The run, framed close on the spawn where the walk sinks. */
	private static void sinkScene(ServerLevel level, ServerPlayer player) {
		runScene(level, player);
		MovesetTuningClient.frame(SINK_MIDDLE, SINK_CAMERA_SIDE);
	}

	/** The run, framed on the near side of the gap. */
	private static void passageScene(ServerLevel level, ServerPlayer player) {
		runScene(level, player);
		MovesetTuningClient.frame(PASSAGE_MIDDLE, PASSAGE_CAMERA_SIDE);
	}

	/** The run, framed on the exit where the walker lies under and rises. */
	private static void riseScene(ServerLevel level, ServerPlayer player) {
		runScene(level, player);
		MovesetTuningClient.frame(RISE_MIDDLE, RISE_CAMERA_SIDE);
	}

	/** The Mortem school moves known, with a Mnemonic Reliquary on the floor ahead, facing the spawn. */
	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		mortem(player);
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/** The Reliquary scene with Dead Pledge and Gravewalk forgotten, so the drawer shows their sockets dim. */
	private static void unlearnedScene(ServerLevel level, ServerPlayer player) {
		reliquaryScene(level, player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().keySet().removeIf(manipulation -> manipulation != null
				&& ("dead_pledge".equals(manipulation.getName()) || "gravewalk".equals(manipulation.getName())));
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	private static BlockPos block(int x, int y, int z) {
		return BlockPos.containing(MovesetTuningClient.at(new Vec3(x, y, z)));
	}

	// ── Steps (client) ──

	/** Game ticks since this shot's first ready check. */
	private static long clock(Minecraft mc) {
		long now = mc.level.getGameTime();
		if (started < 0) started = now;
		return now - started;
	}

	/** Clicks {@code cuts} times, {@code gap} ticks apart (past the cut's recovery); ready {@code after} ticks after the last. */
	private static Predicate<Minecraft> cutsThen(int cuts, int gap, int after) {
		return mc -> {
			long now = clock(mc);
			if (steps < cuts && now >= (long) steps * gap) {
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				steps++;
				if (steps == cuts) marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/**
	 * Ready once this player's cut has been drawn {@code age} ticks; a click that drew nothing after {@link #CUT_RETRY}
	 * ticks (the first shot after the world loads) is clicked again.
	 */
	private static Predicate<Minecraft> cutShown(int age) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0) marked = now;
			float shown = ManipulationVisualRenderer.liveCueAge(mc.player.getId(), ManipulationVisuals.Form.REAPING_CUT, mc.level.getGameTime());
			if (shown < 0 && now - marked >= CUT_RETRY) {
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				marked = now;
			}
			return shown >= age;
		};
	}

	/** Lets go of the heavy at {@code held} ticks (the bite); ready {@code after} ticks after the bite is first drawn. */
	private static Predicate<Minecraft> biteShown(int held, int after) {
		return mc -> {
			long now = clock(mc);
			if (steps == 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, held)) {
				KeyMapping.set(mc.options.keyUse.getKey(), false);
				steps = 1;
			} else if (steps == 1 && ManipulationVisualRenderer.showing(ManipulationVisuals.Form.HUNGER_BITE)) {
				marked = now;
				steps = 2;
			}
			return steps == 2 && now - marked >= after;
		};
	}

	/**
	 * Presses the attack button for a tick once the heavy has been held {@code held} ticks: the accent, which reads the
	 * button going down (a bare click count never reaches it). Ready {@code after} ticks later.
	 */
	private static Predicate<Minecraft> accentAt(int held, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, held)) {
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				KeyMapping.set(mc.options.keyAttack.getKey(), true);
				marked = now;
			} else if (marked >= 0 && now > marked) {
				KeyMapping.set(mc.options.keyAttack.getKey(), false);
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** Once the pledge has been held {@code held} ticks, {@code points} are pledged on the server; ready {@code after} later. */
	private static Predicate<Minecraft> pledgeAt(int held, float points, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.GUARD, held)) {
				pledge(mc, points);
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** {@code points} pledged at {@code held} ticks, the guard let go {@code hold} ticks later; ready {@code after} after that. */
	private static Predicate<Minecraft> pledgeThenLetGo(int held, float points, int hold, int after) {
		return mc -> {
			long now = clock(mc);
			if (steps == 0 && MovesetTuningClient.holding(mc, MovesetSlot.GUARD, held)) {
				pledge(mc, points);
				marked = now;
				steps = 1;
			} else if (steps == 1 && now - marked >= hold) {
				KeyMapping.set(mc.options.keyUse.getKey(), false);
				KeyMapping.set(mc.options.keyShift.getKey(), false);
				marked = now;
				steps = 2;
			}
			return steps == 2 && now - marked >= after;
		};
	}

	/**
	 * {@code ready}, with the walker's place copied to the server each check while the side camera holds the view: a
	 * player that is not the camera sends no movement (vanilla's {@code LocalPlayer.sendPosition}), so the server would
	 * keep the walker at the start and the rise would open there. A play session never needs it.
	 */
	private static Predicate<Minecraft> walked(Predicate<Minecraft> ready) {
		return mc -> {
			MinecraftServer server = mc.getSingleplayerServer();
			if (server != null && mc.getCameraEntity() != mc.player) {
				var id = mc.player.getUUID();
				Vec3 at = mc.player.position();
				server.execute(() -> {
					ServerPlayer player = server.getPlayerList().getPlayer(id);
					if (player != null) player.setPos(at);
				});
			}
			return ready.test(mc);
		};
	}

	/** Ready {@code ticks} after the walker went under, as this client heard it. */
	private static Predicate<Minecraft> under(int ticks) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && GravewalkClientState.under(mc.player)) marked = now;
			if (marked >= 0 && now - marked == ticks && !GravewalkClientEvents.hidden(mc.player) && ticks > 3)
				Hemomancy.LOGGER.warn("MOVESET_REVIEW mortem: the walker is still drawn {} ticks into the walk", ticks);
			return marked >= 0 && now - marked >= ticks;
		};
	}

	/** Pledges {@code points} on the server for the client's own player, as blows would. */
	private static void pledge(Minecraft mc, float points) {
		MinecraftServer server = mc.getSingleplayerServer();
		if (server == null) return;
		var id = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player != null) DeadPledgeTally.set(player, points, DeadPledgeTally.owed(player));
		});
	}

	/** A background window keeps vanilla's miss time high, which swallows the click before the strike sees it. */
	private static void clearMissTime(Minecraft mc) {
		try {
			var field = Minecraft.class.getDeclaredField("missTime");
			field.setAccessible(true);
			field.setInt(mc, 0);
		} catch (ReflectiveOperationException problem) {
			Hemomancy.LOGGER.warn("MOVESET_REVIEW could not clear the miss time: {}", problem.toString());
		}
	}
}
