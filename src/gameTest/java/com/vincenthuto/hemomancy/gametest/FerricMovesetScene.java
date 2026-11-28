package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.FerricMovesetPoseState;
import com.vincenthuto.hemomancy.client.render.outpouring.OutpouringClientState;
import com.vincenthuto.hemomancy.client.render.world.IronRetortGuardGeometry;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricCooldowns;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRecoilMove;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricRunSculpting;
import com.vincenthuto.hemomancy.common.manipulation.ferric.IronRetortGuard;
import com.vincenthuto.hemomancy.common.manipulation.ferric.NeedleVolleySculpting;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Ferric's scene in the moveset tuning client (blood moveset, stage 3): the Ferric yard. Still husks to lodge needles in
 * and read them off, needled husks for the volley, the run's forks and its accent, the pillar's pin and the Recoil's
 * shove, a husk that strikes for the Retort guard's turned hit and repel, a wall to bank off and a column to fall from,
 * and the Reliquary's Ferric drawer. Every move and heavy gesture in first and third person.
 *
 * <p>A shot's own client steps (letting go of the heavy, the accent click, walking at the wall, the fall) run in its
 * {@code ready} test, timed from its first check; each scene resets that clock on the server before the pose lands.
 */
public final class FerricMovesetScene implements MovesetTuningScene {
	private static final String NEEDLES = "blood_needle";
	private static final String MAGNETISM = "sanguine_magnetism";
	/** Every Ferric memory the shots need known; the needle family equipped beside the stage's Magnetism family. */
	private static final List<String> FERRIC = List.of("blood_needle", "blood_needle_fan", "blood_needle_lance", "iron_retort",
			"ferric_recoil", "sanguine_magnetism", "ferric_spikes", "ferric_rampart");
	/** The movement key's name; looked up by name so this scene needs nothing from the key registry. */
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";

	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 TARGET = new Vec3(0.5, 0, 7.5);
	private static final Vec3 TARGET_CHEST = TARGET.add(0, 1.2, 0);
	/** The stage's Mnemonic Reliquary spot, two blocks ahead of the spawn, which its Reliquary input opens. */
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final Vec3 SPAWN = new Vec3(0.5, 0, 0.5);
	/** The bank's wall: its face toward the spawn is z 9. Pale stone, so the dark iron print reads on it. */
	private static final int WALL_Z = 9;
	/** The fall's column, seven blocks high, and where to stand on it. */
	private static final Vec3 COLUMN = new Vec3(0.0, 0, 3.0);
	private static final Vec3 COLUMN_TOP = new Vec3(0.5, 7, 3.5);

	/** The step clock: game tick of the first ready check, and of the step it waits after. Reset by each scene. */
	private static volatile long started = -1, marked = -1;
	/** The husk a scene set, for steps that act on it from the client. */
	private static volatile int sceneHusk = -1;
	private static final float VEIN_WHOLE = 100.0F;
	/** The Recoil shots: the caster's own moves are sent while the side camera is the view (see {@link #relayMoves}). */
	private static volatile boolean relay;
	private static boolean relaying;

	@Override
	public String name() {
		return "ferric";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// LIGHT: the flick at the Staff's head, and the needles it leaves.
		// The first person's first still waits a tick for the cue, so it lands in the forge, not before it.
		shots.add(new Shot("ferric-flick", NEEDLES, StaffGrip.WEAPON, false, NEAR, TARGET_CHEST, Input.TAP, MovesetTuningClient::tapped, 1, 3,
				FerricMovesetScene::flickScene));
		shots.add(new Shot("ferric-flick-third-person", NEEDLES, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.TAP,
				MovesetTuningClient::tapped, 0, 3, FerricMovesetScene::flickScene));
		pair(shots, "ferric-needled-husk", NEEDLES, NEAR, TARGET_CHEST, Input.NONE, mc -> MovesetTuningClient.waited(6), 0, 1,
				(level, player) -> needledScene(level, player, 3));
		shots.add(new Shot("ferric-needles-rip-out-third-person", NEEDLES, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.NONE,
				spendAt(4, 1), 0, 2, (level, player) -> needledScene(level, player, 3)));
		// HEAVY, the needle family: a burst on the quick release, then a gathered volley let go to home on a needled husk.
		pair(shots, "ferric-needle-burst", NEEDLES, NEAR, TARGET_CHEST, Input.HOLD_USE, letGoAt(2, 1), 0, 2, FerricMovesetScene::volleyScene);
		pair(shots, "ferric-needle-volley-gathered", NEEDLES, NEAR, TARGET_CHEST, Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 34), 0, 2, FerricMovesetScene::volleyScene);
		pair(shots, "ferric-needle-volley-homing", NEEDLES, NEAR, TARGET_CHEST, Input.HOLD_USE, letGoAt(38, 2), 0, 3,
				FerricMovesetScene::volleyScene);
		// HEAVY, the Magnetism family: the run turning onto a needled husk and forking through it, and its accent.
		pair(shots, "ferric-run-fork", MAGNETISM, NEAR, TARGET.add(0, 0, -0.5), Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 17), 0, 4, FerricMovesetScene::forkScene);
		pair(shots, "ferric-run-accent", MAGNETISM, NEAR, TARGET.add(0, 0, -0.5), Input.HOLD_USE, accentAt(14, 2), 0, 3,
				FerricMovesetScene::accentScene);
		// The pillar: its ghost and name while Spikes is unknown, then a quick release pinning a needled husk.
		shots.add(new Shot("ferric-pillar-ghost", MAGNETISM, StaffGrip.WEAPON, false, NEAR, new Vec3(0.5, -0.5, 8.5), Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 10), 0, 1, FerricMovesetScene::ghostScene));
		shots.add(new Shot("ferric-pillar-ghost-third-person", MAGNETISM, StaffGrip.WEAPON, true, NEAR, new Vec3(0.5, -0.5, 8.5),
				Input.HOLD_USE, mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 10), 0, 1, FerricMovesetScene::ghostScene));
		shots.add(new Shot("ferric-pillar-pin-third-person", MAGNETISM, StaffGrip.WEAPON, true, NEAR, new Vec3(0.5, -0.5, 6.2),
				Input.HOLD_USE, letGoAt(2, 10), 0, 3, FerricMovesetScene::pinScene));
		// GUARD: the Retort raised with Magnetism active, its spines on a needled husk; a turned hit; a repel at the cap.
		pair(shots, "ferric-retort-raised", MAGNETISM, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 10), 0, 2, (level, player) -> needledScene(level, player, 2));
		pair(shots, "ferric-retort-turn", NEEDLES, NEAR, new Vec3(0.5, 1.2, 5.5), Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 6) && mc.player.hurtTime > 0, 0, 3,
				(level, player) -> strikerScene(level, player, 1));
		pair(shots, "ferric-retort-repel", NEEDLES, NEAR, new Vec3(0.5, 1.2, 5.5), Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 6) && mc.player.hurtTime > 0, 0, 3,
				(level, player) -> strikerScene(level, player, 3));
		// MOVE: Recoil banking off a wall run at, braking a fall, and shoving a needled husk apart.
		pair(shots, "ferric-recoil-bank", NEEDLES, new Vec3(0.5, 0, 5.5), new Vec3(2.5, 1.6, WALL_Z), Input.NONE, walkThenKick(5, 3),
				0, 3, FerricMovesetScene::wallScene);
		shots.add(new Shot("ferric-recoil-brake-third-person", NEEDLES, StaffGrip.WEAPON, true, COLUMN_TOP, new Vec3(0.5, -0.5, 6.5),
				Input.NONE, fallThenKick(3, 2), 0, 3, FerricMovesetScene::columnScene));
		pair(shots, "ferric-recoil-shove", NEEDLES, NEAR, TARGET_CHEST.add(0, 0, -2.0), Input.MOVE_TAP, mc -> MovesetTuningClient.waited(3),
				0, 3, FerricMovesetScene::shoveScene);
		// The Lodestone icon over a needled husk, close: it prints the needle count (III), not the state's one level.
		shots.add(new Shot("ferric-lodestone-count", NEEDLES, StaffGrip.WEAPON, false, NEAR, TARGET.add(0, 2.0, 0),
				Input.NONE, mc -> MovesetTuningClient.waited(8), 0, 1, (level, player) -> needledScene(level, player, 3)));
		// The Retort's collar from the front: the side camera stands ahead of the caster, looking back at the raised guard.
		shots.add(new Shot("ferric-retort-front-third-person", MAGNETISM, StaffGrip.WEAPON, true, NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 10), 0, 2, (level, player) -> {
					needledScene(level, player, 2);
					MovesetTuningClient.camera(NEAR.add(1.6, 2.0, 3.4), NEAR.add(0, 1.0, 0));
				}));
		// The brake's floor print: the brake seen from above, the print on the floor under the falling caster.
		shots.add(new Shot("ferric-recoil-brake-print-third-person", NEEDLES, StaffGrip.WEAPON, true, COLUMN_TOP, new Vec3(0.5, -0.5, 6.5),
				Input.NONE, fallThenKick(3, 2), 0, 3, (level, player) -> {
					columnScene(level, player);
					MovesetTuningClient.camera(new Vec3(-3.0, 5.0, 4.0), new Vec3(0.5, 0.0, 5.0));
				}));
		// The Living Axe (Ferric's weapon form): the sneaking use raises the Retort, the movement key is Recoil.
		for (String[] form : new String[][] { { "axe", "conjure_axe" } }) {
			shots.add(new Shot("ferric-form-" + form[0] + "-guard-third-person", form[1], StaffGrip.WEAPON, true, NEAR, TARGET_CHEST,
					Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 10), 0, 2, (level, player) -> {
						needledScene(level, player, 2);
						MovesetTuningClient.form(form[1]);
					}));
			shots.add(new Shot("ferric-form-" + form[0] + "-move-third-person", form[1], StaffGrip.WEAPON, true, NEAR,
					TARGET_CHEST.add(0, 0, -2.0), Input.MOVE_TAP, mc -> MovesetTuningClient.waited(3), 0, 3, (level, player) -> {
						shoveScene(level, player);
						MovesetTuningClient.form(form[1]);
					}));
		}
		// The Reliquary: the Ferric drawer's moveset row (flick, Retort, Recoil lit), and the needle family's tooltip.
		shots.add(new Shot("ferric-reliquary-drawer", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1, FerricMovesetScene::reliquaryScene,
				Target.socket(EnumBloodTemper.FERRIC, MovesetSlot.LIGHT, EnumBloodTemper.FERRIC)));
		shots.add(new Shot("ferric-reliquary-needle-family", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
				Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				FerricMovesetScene::reliquaryScene, Target.known(NEEDLES)));
		return List.copyOf(shots);
	}

	/** A first-person shot and its third-person twin. */
	private static void pair(List<Shot> shots, String name, String family, Vec3 stand, Vec3 aim, Input input, Predicate<Minecraft> ready,
			int delay, int stills, java.util.function.BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new Shot(name, family, StaffGrip.WEAPON, false, stand, aim, input, ready, delay, stills, scene));
		shots.add(new Shot(name + "-third-person", family, StaffGrip.WEAPON, true, stand, aim, input, ready, delay, stills, scene));
	}

	// ── Scenes (server) ──

	/** Every Ferric memory known, the needle family carried, the step clock reset. */
	private static void ferric(ServerPlayer player) {
		started = -1;
		marked = -1;
		sceneHusk = -1;
		relay = false;
		// The last shot's release may have raised a pillar or loosed a burst: each shot starts with its gestures ready.
		FerricCooldowns.logout(player);
		FerricRecoilMove.clearClient();
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// A hold the last shot let go from the side camera, its pulse clock, the tap's cooldown and the R casts' cooldowns.
		StrandService.forgetTaps(player);
		FerricRunSculpting.logout(player);
		NeedleVolleySculpting.logout(player);
		IronRetortGuard.logout(player);
		SculptingSessions.end(player, true);
		SculptingSessions.logout(player);
		MovesetHolds.end(player);
		// Every shot stands at the same mark: the last shot's standing blades, cracked plates and fallen iron would litter it.
		Minecraft.getInstance().execute(() -> {
			ManipulationVisualRenderer.clearAll();
			OutpouringClientState.clear();
			IronRetortGuardGeometry.clear();
			FerricMovesetPoseState.clear();
		});
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		if (!equipped.contains(NEEDLES)) equipped.add(NEEDLES);
		known.setEquippedManipNames(equipped);
		MovesetTuningClient.learnAll(player, FERRIC);
		for (String cast : FERRIC) {
			var manipulation = ManipulationInit.getByName(cast);
			if (manipulation != null) manipulation.capCooldown(player, 0);
		}
	}

	/** A still husk at {@code offset}; {@code needles} lodged in it by {@code player}; it may be shoved and thrown. */
	private static Husk husk(ServerLevel level, ServerPlayer player, Vec3 offset, int needles, boolean movable) {
		Husk husk = MovesetTuningClient.husk(level, offset, true);
		if (husk == null) return null;
		if (movable) husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
		for (int i = 0; i < needles; i++) LodgedNeedles.lodge(player, husk, null);
		return husk;
	}

	private static void flickScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		Husk husk = husk(level, player, TARGET, 0, false);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	private static void needledScene(ServerLevel level, ServerPlayer player, int needles) {
		ferric(player);
		Husk husk = husk(level, player, TARGET, needles, false);
		if (husk == null) return;
		sceneHusk = husk.getId();
		MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** A needled husk a few degrees off the aim and a bare one beside it: the volley turns onto the needled one. */
	private static void volleyScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		Husk needled = husk(level, player, TARGET.add(0.45, 0, 0), 2, false);
		Husk bare = husk(level, player, TARGET.add(-1.4, 0, 0.5), 0, false);
		if (needled != null && bare != null) MovesetTuningClient.sceneMobs(needled.getId(), bare.getId());
	}

	/** A husk with three needles ahead, two with one each within six of it, and a bare one: the forks find the two. */
	private static void forkScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		Husk a = husk(level, player, TARGET, 3, false);
		Husk b = husk(level, player, TARGET.add(3.0, 0, 1.5), 1, false);
		Husk c = husk(level, player, TARGET.add(-3.0, 0, 2.0), 1, false);
		Husk d = husk(level, player, TARGET.add(0.5, 0, 3.5), 0, false);
		if (a != null && b != null && c != null && d != null) MovesetTuningClient.sceneMobs(a.getId(), b.getId(), c.getId(), d.getId());
	}

	/** Three needled husks round where the run will be when the accent stands it up: each is thrown by its count. */
	private static void accentScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		Husk a = husk(level, player, TARGET.add(-1.6, 0, 0), 1, true);
		Husk b = husk(level, player, TARGET.add(1.6, 0, 0.4), 2, true);
		Husk c = husk(level, player, TARGET.add(0, 0, 2.0), 3, true);
		if (a != null && b != null && c != null) MovesetTuningClient.sceneMobs(a.getId(), b.getId(), c.getId());
	}

	/** Ferric Spikes forgotten, so the Magnetism family's whole heavy is the pillar and its ghost shows. */
	private static void ghostScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().keySet().removeIf(manipulation -> manipulation != null && "ferric_spikes".equals(manipulation.getName()));
		KnownManipulationEvents.syncPlayerEvent(player);
	}

	/** A needled husk that may be drawn, a pillar's reach ahead; Spikes known again, so a quick release is the pillar. */
	private static void pinScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		Husk husk = husk(level, player, TARGET, 2, true);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** A husk that walks in and strikes, carrying {@code needles}: one turns its blow; at the cap it is thrown off. */
	private static void strikerScene(ServerLevel level, ServerPlayer player, int needles) {
		ferric(player);
		Husk striker = MovesetTuningClient.husk(level, new Vec3(0.5, 0, 6.0), false);
		if (striker == null) return;
		for (int i = 0; i < needles; i++) LodgedNeedles.lodge(player, striker, null);
		striker.setTarget(player);
		MovesetTuningClient.sceneMobs(striker.getId());
	}

	/** A wall across the arena, its face toward the spawn at z 9, to run at slant and bank off. */
	private static void wallScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		relayMoves();
		for (BlockPos pos : BlockPos.betweenClosed(block(-6, 0, WALL_Z), block(9, 4, WALL_Z)))
			level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
	}

	/** A column seven blocks high to walk off, the floor below to brake against. */
	private static void columnScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		relayMoves();
		for (BlockPos pos : BlockPos.betweenClosed(block((int) COLUMN.x, 0, (int) COLUMN.z), block((int) COLUMN.x, 6, (int) COLUMN.z)))
			level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
	}

	/** A needled husk that may be pushed, in the crosshair four blocks off. */
	private static void shoveScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		relayMoves();
		Husk husk = husk(level, player, TARGET.add(0, 0, -2.0), 2, true);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** The Ferric school moves known, with a Mnemonic Reliquary on the floor ahead, facing the spawn. */
	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		ferric(player);
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/**
	 * While the side camera is the view, vanilla's client sends no moves of its own player (only the camera entity's), so
	 * the server would see the caster stand where the camera changed. The Recoil shots send the caster's place each
	 * client tick in its stead, as the player's own camera would.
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

	/** Clicks the attack button once the heavy has been held {@code held} ticks: the accent. Ready {@code after} ticks later. */
	private static Predicate<Minecraft> accentAt(int held, int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, held)) {
				clearMissTime(mc);
				KeyMapping.click(mc.options.keyAttack.getKey());
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** On {@code at}, every needle in the scene's husk is spent on the server; ready {@code after} ticks later. */
	private static Predicate<Minecraft> spendAt(int at, int after) {
		return mc -> {
			long now = clock(mc);
			MinecraftServer server = mc.getSingleplayerServer();
			if (marked < 0 && now >= at && server != null) {
				int id = sceneHusk;
				server.execute(() -> {
					for (ServerLevel level : server.getAllLevels())
						if (level.getEntity(id) instanceof LivingEntity body) LodgedNeedles.spendAll(body);
				});
				marked = now;
			}
			return marked >= 0 && now - marked >= after;
		};
	}

	/** Walks at the wall for {@code walk} ticks, then presses the movement key with the walk still carrying in; ready after. */
	private static Predicate<Minecraft> walkThenKick(int walk, int after) {
		return mc -> {
			long now = clock(mc);
			KeyMapping.set(mc.options.keyUp.getKey(), marked < 0 || now - marked < 1);
			if (marked < 0 && now >= walk) {
				moveKey(mc);
				marked = now;
			} else if (marked >= 0) releaseMoveKey(mc);
			return marked >= 0 && now - marked >= after;
		};
	}

	/** Walks off the column for {@code walk} ticks, then presses the movement key falling, the floor within reach; ready after. */
	private static Predicate<Minecraft> fallThenKick(int walk, int after) {
		return mc -> {
			long now = clock(mc);
			KeyMapping.set(mc.options.keyUp.getKey(), now < walk);
			double floor = MovesetTuningClient.at(Vec3.ZERO).y;
			boolean falling = !mc.player.onGround() && mc.player.getDeltaMovement().y < -0.25D;
			if (marked < 0 && falling && mc.player.getEyeY() - floor < 3.6D) {
				moveKey(mc);
				marked = now;
			} else if (marked >= 0) releaseMoveKey(mc);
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

	/** A background window keeps vanilla's miss time high, which swallows the click before the accent sees it. */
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
