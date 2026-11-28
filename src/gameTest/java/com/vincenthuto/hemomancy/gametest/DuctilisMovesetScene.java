package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.DuctilisMovesetPoseState;
import com.vincenthuto.hemomancy.client.render.outpouring.OutpouringClientState;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.render.world.MarionetteTetherGeometry;
import com.vincenthuto.hemomancy.client.render.world.SaltatoryStepGeometry;
import com.vincenthuto.hemomancy.client.render.world.SynapticCurrentGeometry;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DeadlyGazeSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SanguineSheathSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticArcLight;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting;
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
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Ductilis's scene in the moveset tuning client (blood moveset, stage 3): the Ductilis yard. A still husk for the arc tap
 * and its closing circuit, a husk that walks in behind the caster for the sheath, marked husks in a line for the signal
 * run's legs and its three-node chain, a knot of charged husks round a root for the Current's web and its Storm, a
 * commandable husk for the Command's strings and an order, a walking husk to stare down, and the Reliquary's Ductilis
 * drawer with the movement socket dim. Every school move and heavy gesture in first and third person.
 *
 * <p>A shot's own client steps (the second tap, the chained presses, swinging the aim, letting go) run in its
 * {@code ready} test, timed from its first check; each scene resets that clock on the server before the pose lands. The
 * run and the swung aim send the caster's place and look while the side camera is the view ({@link #relayMoves}).
 */
public final class DuctilisMovesetScene implements MovesetTuningScene {
	private static final String JOLT = "synaptic_jolt";
	private static final String REBUKE = "hematic_rebuke";
	private static final String GAZE = "deadly_gaze";
	private static final String RUN = "saltatory_conduction";
	/** Every Ductilis memory the shots need known; the three families equipped. */
	private static final List<String> DUCTILIS = List.of(JOLT, "activation_potential", "synaptic_storm", "sanguine_ward", RUN,
			GAZE, REBUKE, "sanguine_marionette", "hematic_impressment", "conductive_mark");
	private static final List<String> FAMILIES = List.of(JOLT, REBUKE, GAZE);
	/** The movement key's name; looked up by name so this scene needs nothing from the key registry. */
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";

	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 TARGET = new Vec3(0.5, 0, 7.5);
	private static final Vec3 TARGET_CHEST = TARGET.add(0, 1.2, 0);
	/** The run's start, far back so a chain of three legs and its overruns stays inside the arena. */
	private static final Vec3 RUN_START = new Vec3(0.5, 0, -6.5);
	private static final Vec3[] RUN_NODES = {new Vec3(0.5, 0, 0.5), new Vec3(0.9, 0, 6.5), new Vec3(0.3, 0, 12.5)};
	/**
	 * The chain's nodes, closer than the single leg's so the third leg's overrun ends short of the far pillar, and the presses
	 * (ticks after the first) that bend each next leg out of the last one's overrun.
	 */
	private static final Vec3[] CHAIN_NODES = {new Vec3(0.5, 0, 0.5), new Vec3(0.9, 0, 5.0), new Vec3(0.3, 0, 9.5)};
	private static final int[] CHAIN_PRESSES = {6, 11};
	/** Where the side camera looks across the chain from, far enough off to hold the whole route. */
	private static final Vec3 CHAIN_FRAME = new Vec3(0.5, 1.0, 2.0);
	private static final double CHAIN_FRAME_SIDE = 10.0D;
	/** The Current's root, and the charged husks within its five blocks. */
	private static final Vec3 ROOT = new Vec3(0.5, 0, 9.5);
	private static final Vec3[] LINKED = {new Vec3(3.5, 0, 10.5), new Vec3(-2.5, 0, 11.0), new Vec3(0.5, 0, 13.0)};
	private static final Vec3 BARE = new Vec3(-4.5, 0, 6.5);
	/** The swung shot stands nearer, so the linked husk it swings onto is inside the root cone's seven blocks. */
	private static final Vec3 SWING_STAND = new Vec3(0.5, 0, 5.0);
	/** The ground the Command's order shot swings the aim onto, and how near the puppet's order must land to count. */
	private static final Vec3 ORDER_GROUND = new Vec3(-3.5, 0.0, 8.5);
	private static final double ORDER_NEAR = 1.5D;
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final Vec3 SPAWN = new Vec3(0.5, 0, 0.5);
	/** Long enough that no mark runs out over a shot. */
	private static final float VEIN_WHOLE = 100.0F;

	/** The step clock: game tick of the first ready check, and of the step it waits after. Reset by each scene. */
	private static volatile long started = -1, marked = -1;
	/** Steps already taken this shot (the chained presses). */
	private static volatile int steps;
	private static volatile boolean relay;
	private static boolean relaying;

	@Override
	public String name() {
		return "ductilis";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// LIGHT: the arc tap on the nearest body in the cone, and a second tap that closes the circuit and marks it.
		pair(shots, "ductilis-arc-tap", JOLT, NEAR, TARGET_CHEST, Input.TAP, mc -> MovesetTuningClient.tapped(mc) && struck(mc), 0, 2,
				DuctilisMovesetScene::tapScene);
		pair(shots, "ductilis-arc-circuit", JOLT, NEAR, TARGET_CHEST, Input.TAP, tapAgainAt(14, 2), 0, 2,
				DuctilisMovesetScene::tapScene);
		// The charge (the owner's ruling of 2026-11-27): a tap on a charged husk with four more behind it, the arc jumping to
		// the three nearest and their icons rising a level; then the same group at two levels, all filled and paralysed.
		pair(shots, "ductilis-charge-arc-group", JOLT, NEAR, TARGET_CHEST, Input.TAP, mc -> MovesetTuningClient.tapped(mc) && struck(mc),
				0, 3, DuctilisMovesetScene::groupScene);
		pair(shots, "ductilis-charge-full-paralysis", JOLT, NEAR, TARGET_CHEST, Input.TAP,
				mc -> MovesetTuningClient.tapped(mc) && struck(mc), 0, 3, DuctilisMovesetScene::fullGroupScene);
		// GUARD: the sheath raised, a husk striking it from behind.
		pair(shots, "ductilis-sheath-struck-from-behind", JOLT, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.guardUp(mc, 10) && mc.player.hurtTime > 0, 0, 2, DuctilisMovesetScene::sheathScene);
		// MOVE: one leg ridden mid-leg, at the contact and in the overrun; then a three-node chain with its paths laid.
		Vec3 firstChest = RUN_NODES[0].add(0, 1.0, 0);
		pair(shots, "ductilis-run-mid-leg", JOLT, RUN_START, firstChest, Input.MOVE_TAP, mc -> MovesetTuningClient.waited(2), 0, 1,
				DuctilisMovesetScene::runScene);
		pair(shots, "ductilis-run-contact", JOLT, RUN_START, firstChest, Input.MOVE_TAP, mc -> MovesetTuningClient.waited(5), 0, 1,
				DuctilisMovesetScene::runScene);
		pair(shots, "ductilis-run-overrun", JOLT, RUN_START, firstChest, Input.MOVE_TAP, mc -> MovesetTuningClient.waited(8), 0, 2,
				DuctilisMovesetScene::runScene);
		pair(shots, "ductilis-run-chain", JOLT, RUN_START, firstChest, Input.MOVE_TAP, chainAt(2, CHAIN_PRESSES), 0, 3,
				DuctilisMovesetScene::chainScene);
		// The Living Crossbow (Ductilis's weapon form): its sneaking use raises the sheath, the movement key is the signal run.
		shots.add(new Shot("ductilis-form-crossbow-guard-third-person", "conjure_crossbow", StaffGrip.WEAPON, true, NEAR, TARGET_CHEST,
				Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.guardUp(mc, 10), 0, 2, (level, player) -> {
					sheathScene(level, player);
					MovesetTuningClient.form("conjure_crossbow");
				}));
		shots.add(new Shot("ductilis-form-crossbow-move-third-person", "conjure_crossbow", StaffGrip.WEAPON, true, RUN_START, firstChest,
				Input.MOVE_TAP, mc -> MovesetTuningClient.waited(5), 0, 2, (level, player) -> {
					runScene(level, player);
					MovesetTuningClient.form("conjure_crossbow");
				}));
		// HEAVY, the Current: a root with three charged husks round it and a bare one left alone; the same web after the
		// aim is swung onto a linked husk; the charge carried to a full release and the Storm.
		Vec3 rootChest = ROOT.add(0, 1.2, 0);
		pair(shots, "ductilis-current-web", JOLT, NEAR, rootChest, Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 24), 0, 2, DuctilisMovesetScene::currentScene);
		pair(shots, "ductilis-current-swung", JOLT, SWING_STAND, rootChest, Input.HOLD_USE,
				swingAt(22, LINKED[0].add(0, 1.2, 0), 13), 0, 2, DuctilisMovesetScene::currentScene);
		pair(shots, "ductilis-current-storm", JOLT, NEAR, rootChest, Input.HOLD_USE, letGoAt(64, 3), 0, 3,
				DuctilisMovesetScene::currentScene);
		// HEAVY, the Command: the read body made a puppet on the hold, its strings; then an order to the ground snapping them.
		pair(shots, "ductilis-command-strings", REBUKE, NEAR, new Vec3(0.5, 1.0, 6.5), Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 22), 0, 2, DuctilisMovesetScene::commandScene);
		pair(shots, "ductilis-command-order", REBUKE, NEAR, new Vec3(0.5, 1.0, 6.5), Input.HOLD_USE,
				ordered(swingAt(20, ORDER_GROUND, 1)), 0, 2, DuctilisMovesetScene::commandScene);
		// HEAVY, the Stare: a walking husk stared down at half charge.
		pair(shots, "ductilis-stare-half", GAZE, NEAR, new Vec3(0.5, 1.4, 11.5), Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 22), 0, 2, DuctilisMovesetScene::stareScene);
		// The Reliquary: the Ductilis drawer's moveset row (the arc tap and the sheath lit, the run dim, as at Degree 2),
		// and the Current family's tooltip.
		shots.add(new Shot("ductilis-reliquary-drawer", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				DuctilisMovesetScene::reliquaryScene, Target.socket(EnumBloodTemper.DUCTILIS, MovesetSlot.MOVE, EnumBloodTemper.DUCTILIS)));
		shots.add(new Shot("ductilis-reliquary-current-family", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
				Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				DuctilisMovesetScene::reliquaryScene, Target.known(JOLT)));
		return List.copyOf(shots);
	}

	/** A first-person shot and its third-person twin. */
	private static void pair(List<Shot> shots, String name, String family, Vec3 stand, Vec3 aim, Input input, Predicate<Minecraft> ready,
			int delay, int stills, BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new Shot(name, family, StaffGrip.WEAPON, false, stand, aim, input, ready, delay, stills, scene));
		shots.add(new Shot(name + "-third-person", family, StaffGrip.WEAPON, true, stand, aim, input, ready, delay, stills, scene));
	}

	// ── Scenes (server) ──

	/** Every Ductilis memory known, the three families carried, every session and the step clock reset. */
	private static void ductilis(ServerPlayer player) {
		started = -1;
		marked = -1;
		steps = 0;
		relay = false;
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// The last shot's run, puppet, stare, sheath, current and tap pace.
		MovesetTicks.stop(player, SaltatoryRun.TICKER);
		SaltatoryRun.logout(player);
		SynapticArcLight.logout(player);
		SanguineSheathSculpting.logout(player);
		SynapticCurrentSculpting.logout(player);
		NerveCommandSculpting.logout(player);
		DeadlyGazeSculpting.logout(player);
		StrandService.forgetTaps(player);
		SculptingSessions.end(player, true);
		SculptingSessions.logout(player);
		MovesetHolds.end(player);
		// Every shot stands at the same mark: the last shot's laid paths, webs and strings would litter it.
		Minecraft.getInstance().execute(() -> {
			ManipulationVisualRenderer.clearAll();
			OutpouringClientState.clear();
			SaltatoryStepGeometry.clear();
			SynapticCurrentGeometry.clear();
			MarionetteTetherGeometry.clear();
			DuctilisMovesetPoseState.clear();
			SaltatoryRun.clearClient();
		});
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		for (String family : FAMILIES) if (!equipped.contains(family)) equipped.add(family);
		known.setEquippedManipNames(equipped);
		MovesetTuningClient.learnAll(player, DUCTILIS);
		for (String cast : DUCTILIS) {
			var manipulation = ManipulationInit.getByName(cast);
			if (manipulation != null) manipulation.capCooldown(player, 0);
		}
	}

	/** A still husk at {@code offset}, charged with a level of Disrupted when {@code marked}; shoved freely when {@code movable}. */
	private static Husk husk(ServerLevel level, Vec3 offset, boolean marked, boolean movable) {
		Husk husk = MovesetTuningClient.husk(level, offset, true);
		if (husk == null) return null;
		if (movable) husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
		if (marked) com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper.charge(null, husk, 1);
		return husk;
	}

	private static void tapScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		Husk husk = husk(level, TARGET, false, false);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** The group behind the tapped husk: three within the arc's reach of it, nearest first, and a fourth further off. */
	private static final Vec3[] GROUP = {new Vec3(-1.5, 0, 9.5), new Vec3(2.5, 0, 9.5), new Vec3(0.5, 0, 11.0),
			new Vec3(-2.0, 0, 11.5)};

	/** The tapped husk and its group at one level: its arc reaches three (II), and the fourth stays at I. */
	private static void groupScene(ServerLevel level, ServerPlayer player) {
		chargedGroup(level, player, 1);
	}

	/** The same group at two levels: the tap fills the struck husk, its arc as a full conductor fills all four. */
	private static void fullGroupScene(ServerLevel level, ServerPlayer player) {
		chargedGroup(level, player, 2);
	}

	private static void chargedGroup(ServerLevel level, ServerPlayer player, int levels) {
		ductilis(player);
		Husk struck = husk(level, TARGET, false, false);
		if (struck == null) return;
		com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper.charge(null, struck, levels);
		List<Integer> ids = new ArrayList<>(List.of(struck.getId()));
		for (Vec3 at : GROUP) {
			Husk husk = husk(level, at, false, false);
			if (husk == null) continue;
			com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper.charge(null, husk, levels);
			ids.add(husk.getId());
		}
		MovesetTuningClient.sceneMobs(ids.stream().mapToInt(Integer::intValue).toArray());
	}

	/** A husk that walks in behind the caster and strikes the sheath. */
	private static void sheathScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		Husk striker = MovesetTuningClient.husk(level, NEAR.add(0, 0, -2.5), false);
		if (striker == null) return;
		striker.setTarget(player);
		MovesetTuningClient.sceneMobs(striker.getId());
	}

	/** Three marked husks in a line ahead of the run's start, each in the cone from where the last leg lets go. */
	private static void runScene(ServerLevel level, ServerPlayer player) {
		marked(level, player, RUN_NODES);
	}

	/** The chain's closer line of marked husks, framed wide so the whole route stays in the side camera. */
	private static void chainScene(ServerLevel level, ServerPlayer player) {
		marked(level, player, CHAIN_NODES);
		MovesetTuningClient.frame(CHAIN_FRAME, CHAIN_FRAME_SIDE);
	}

	private static void marked(ServerLevel level, ServerPlayer player, Vec3[] nodes) {
		ductilis(player);
		relayMoves();
		int[] ids = new int[nodes.length];
		for (int i = 0; i < nodes.length; i++) {
			Husk husk = husk(level, nodes[i], true, true);
			if (husk == null) return;
			ids[i] = husk.getId();
		}
		MovesetTuningClient.sceneMobs(ids);
	}

	/** A root under the aim, three marked husks within its five blocks, and a bare husk the web must leave alone. */
	private static void currentScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		relayMoves();
		Husk root = husk(level, ROOT, false, false);
		Husk bare = husk(level, BARE, false, false);
		if (root == null || bare == null) return;
		List<Integer> ids = new ArrayList<>(List.of(root.getId(), bare.getId()));
		for (Vec3 at : LINKED) {
			Husk linked = husk(level, at, true, false);
			if (linked != null) ids.add(linked.getId());
		}
		MovesetTuningClient.sceneMobs(ids.stream().mapToInt(Integer::intValue).toArray());
	}

	/** A commandable husk three blocks ahead (a walking husk: a still one is too stout to be read). */
	private static void commandScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		relayMoves();
		Husk husk = MovesetTuningClient.husk(level, new Vec3(0.5, 0, 6.5), false);
		if (husk == null) return;
		MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** A husk walking in from the far end, to be stared down. */
	private static void stareScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		Husk husk = MovesetTuningClient.husk(level, new Vec3(0.5, 0, 12.5), false);
		if (husk == null) return;
		husk.setTarget(player);
		MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** The Ductilis school moves known but the run, as at Degree 2, with a Mnemonic Reliquary on the floor ahead. */
	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		ductilis(player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().keySet().removeIf(manipulation -> manipulation != null && RUN.equals(manipulation.getName()));
		KnownManipulationEvents.syncPlayerEvent(player);
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/**
	 * While the side camera is the view, vanilla's client sends no moves of its own player (only the camera entity's), so
	 * the server would see the caster stand and look where the camera changed: the run would never reach its node and a
	 * swung aim would never move the Current's root. These shots send the caster's place and look each client tick in its
	 * stead, as the player's own camera would.
	 */
	private static synchronized void relayMoves() {
		relay = true;
		if (relaying) return;
		relaying = true;
		NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
			Minecraft mc = Minecraft.getInstance();
			LocalPlayer player = mc.player;
			if (!relay || player == null || mc.getCameraEntity() == player) return;
			player.connection.send(new ServerboundMovePlayerPacket.PosRot(player.getX(), player.getY(), player.getZ(),
					player.getYRot(), player.getXRot(), player.onGround()));
		});
	}

	// ── Steps (client) ──

	/** A husk within the arena has just been hurt: the tap landed on the server and came back. */
	private static boolean struck(Minecraft mc) {
		return !mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(16.0D), husk -> husk.hurtTime > 0).isEmpty();
	}

	/** Game ticks since this shot's first ready check. */
	private static long clock(Minecraft mc) {
		long now = mc.level.getGameTime();
		if (started < 0) started = now;
		return now - started;
	}

	/** Taps again {@code at} ticks after the first tap, inside the circuit's window; ready {@code after} ticks later. */
	private static Predicate<Minecraft> tapAgainAt(int at, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && now >= at) {
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** Presses the movement key again at each of {@code presses} ticks after the first (the chain); ready at the last. */
	private static Predicate<Minecraft> chainAt(int after, int... presses) {
		return mc -> {
			long now = clock(mc);
			releaseMoveKey(mc);
			if (steps < presses.length && now >= presses[steps]) {
				moveKey(mc);
				steps++;
				if (steps == presses.length) marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** Turns the caster's look onto {@code aim} once the heavy has been held {@code held} ticks; ready {@code after} ticks later. */
	private static Predicate<Minecraft> swingAt(int held, Vec3 aim, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, held)) {
				Vec3 eye = mc.player.getEyePosition();
				Vec3 to = MovesetTuningClient.at(aim);
				double dx = to.x - eye.x, dy = to.y - eye.y, dz = to.z - eye.z;
				mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
				mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
				mc.player.setYHeadRot(mc.player.getYRot());
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/**
	 * {@code swung}, then the order it gives standing in the client's cues (the server re-aims the puppet every few ticks,
	 * and the first order went to the ground behind it), so the still lands on the new order's snap.
	 */
	private static Predicate<Minecraft> ordered(Predicate<Minecraft> swung) {
		return mc -> {
			if (!swung.test(mc)) return false;
			Vec3 ground = MovesetTuningClient.at(ORDER_GROUND);
			for (Husk husk : mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(16.0D))) {
				var order = ManipulationVisualRenderer.liveCue(husk.getId(), ManipulationVisuals.Form.MARIONETTE_ORDER);
				if (order != null && order.to().distanceToSqr(ground) < ORDER_NEAR * ORDER_NEAR) return true;
			}
			return false;
		};
	}

	/** Lets go of the heavy once it has been held {@code held} ticks; ready {@code after} ticks later. */
	private static Predicate<Minecraft> letGoAt(int held, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, held)) {
				KeyMapping.set(mc.options.keyUse.getKey(), false);
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	private static void moveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) {
			if (!MOVE_KEY.equals(key.getName())) continue;
			KeyMapping.click(key.getKey());
			KeyMapping.set(key.getKey(), true);
			return;
		}
		Hemomancy.LOGGER.warn("MOVESET_REVIEW no key named {} is registered", MOVE_KEY);
	}

	private static void releaseMoveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) if (MOVE_KEY.equals(key.getName())) KeyMapping.set(key.getKey(), false);
	}

	/** A background window keeps vanilla's miss time high, which swallows the click before the tap sees it. */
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
