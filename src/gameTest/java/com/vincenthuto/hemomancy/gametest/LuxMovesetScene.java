package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.data.SpecularPaneClientState;
import com.vincenthuto.hemomancy.client.render.outpouring.OutpouringClientState;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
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
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareBeamSculpting;
import com.vincenthuto.hemomancy.common.manipulation.lux.FlareGlintLight;
import com.vincenthuto.hemomancy.common.manipulation.lux.LuxFocus;
import com.vincenthuto.hemomancy.common.manipulation.lux.SpecularPaneGuard;
import com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideMove;
import com.vincenthuto.hemomancy.common.manipulation.lux.WakeGlideRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * Lux's scene in the moveset tuning client (blood moveset, stage 3): the Lux gallery. Husks lit and unlit for the glint,
 * a wall and a pillar of cover to bank it round, a line of husks (one unseen) for the Reveal, a still husk to hold the
 * searchlight on until the release would loose the White Verdict, archers loosing true at the pane (one lit, so its
 * arrow comes home; one met at an angle, so its arrow banks), a husk that walks in and strikes it, towers to glide from
 * over a row of husks in a cruise, a stoop and a pull-up, and the Reliquary's Lux drawer with the pane and the glide
 * forgotten and the Verdict unlearned. Every move and heavy gesture in first and third person.
 *
 * <p>A shot's own client steps (the glide's fall and latch, the release, the Reveal's cast, the archer's arrows) run in
 * its {@code ready} test, timed from its first check; each scene resets that clock on the server before the pose lands.
 */
public final class LuxMovesetScene implements MovesetTuningScene {
	private static final String FLARE = "hematic_flare";
	/** Every Lux memory the shots need known; the Flare family carried and selected, so Lux's school moves answer. */
	private static final List<String> LUX = List.of("hematic_flare", "white_verdict", "specular_pane", "radiant_wake");
	/** The movement key's name; looked up by name so this scene needs nothing from the key registry. */
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";

	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 TARGET = new Vec3(0.5, 0, 8.5);
	private static final Vec3 TARGET_CHEST = TARGET.add(0, 1.2, 0);
	private static final Vec3 SPAWN = new Vec3(0.5, 0, 0.5);
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	/**
	 * The bank: a wall whose face toward the spawn side is x 6, a pillar of cover between the caster and the husk. The
	 * wall stands past block reach: a click on a block in reach mines it (a light strike leaves such a click to vanilla),
	 * so a glint banks only off a face further than the hand reaches.
	 */
	private static final int BANK_WALL_X = 6;
	private static final Vec3 BANK_STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 BANK_AIM = new Vec3(5.98, 1.5, 6.5);
	private static final Vec3 BANK_HUSK = new Vec3(1.3, 0, 11.6);
	/** The miss: the floor, past block reach for the same reason. */
	private static final Vec3 MISS_AIM = new Vec3(0.5, 0, 9.5);
	/** Where the archers stand, and the angled aim that turns the pane 35 degrees off their line. */
	private static final Vec3 ARCHER = new Vec3(0.5, 0, 10.5);
	private static final Vec3 ANGLED_AIM = new Vec3(2.8, 1.6, 6.8);
	/** The glide's towers: a low one to cruise from and a tall one to stoop and pull up from; husks along the run below. */
	private static final int LOW_TOWER = 8, HIGH_TOWER = 11;
	/** The cruise's look once it glides: down the run, under the stoop's pitch. */
	private static final float CRUISE_PITCH = 40.0F;
	/** How often the archer looses while the pane is up, and how fast. */
	private static final int LOOSE_EVERY = 24;
	private static final float ARROW_SPEED = 2.4F;
	/** Ticks after a return is first drawn before its still: the outgoing leg runs out from the second tick. */
	private static final int RETURN_SHOWN = 3;

	/** The step clock: game tick of the first ready check, and of the step it waits after. Reset by each scene. */
	private static volatile long started = -1, marked = -1;
	/** The archer a scene set, for the client to have loose at the pane. */
	private static volatile int sceneArcher = -1;
	private static final float VEIN_WHOLE = 100.0F;
	/** The glide shots: the caster's own moves are sent while the side camera is the view (see {@link #relayMoves}). */
	private static volatile boolean relay;
	private static boolean relaying;

	@Override
	public String name() {
		return "lux";
	}

	@Override
	public List<Shot> shots() {
		List<Shot> shots = new ArrayList<>();
		// LIGHT: the glint on an unlit husk, on a lit one (heat), banked round cover, and a miss on the floor.
		pair(shots, "lux-glint-unlit", NEAR, TARGET_CHEST, Input.TAP, glinted(), 1, 3, (level, player) -> huskScene(level, player, false));
		pair(shots, "lux-glint-lit", NEAR, TARGET_CHEST, Input.TAP, glinted(), 1, 3, (level, player) -> huskScene(level, player, true));
		pair(shots, "lux-glint-banked", BANK_STAND, BANK_AIM, Input.TAP, glinted(), 1, 3, LuxMovesetScene::bankScene);
		pair(shots, "lux-glint-miss", SPAWN, MISS_AIM, Input.TAP, glinted(), 1, 3, (level, player) -> lux(player));
		// The Flare's R cast: the Reveal down a line of husks, one unseen until it passes; stood back, so the first person sees
		// the line leave the Staff before the first husk takes it.
		pair(shots, "lux-reveal", SPAWN, TARGET_CHEST, Input.NONE, revealAt(2, 3), 0, 3, LuxMovesetScene::lineScene);
		// HEAVY: the searchlight held to full heat (primed), then let go: the Verdict.
		pair(shots, "lux-beam-primed", NEAR, TARGET_CHEST, Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 56) && primed(mc), 0, 3, (level, player) -> huskScene(level, player, true));
		pair(shots, "lux-verdict-release", NEAR, TARGET_CHEST, Input.HOLD_USE, releaseWhenPrimed(2), 0, 3,
				(level, player) -> huskScene(level, player, true));
		// GUARD: the pane raised (side-on in third person), fresh, returning a lit archer's arrow, banking an unlit one's,
		// and glaring a striker.
		pair(shots, "lux-pane-fresh", NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.guardUp(mc, 3) && SpecularPaneClientState.raised(mc.player.getId()), 0, 2, (level, player) -> lux(player));
		pair(shots, "lux-pane-raised", NEAR, TARGET_CHEST, Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.guardUp(mc, 12) && SpecularPaneClientState.raised(mc.player.getId()), 0, 2, (level, player) -> lux(player));
		pair(shots, "lux-pane-return-lit", NEAR, ARCHER.add(0, 1.5, 0), Input.SNEAK_HOLD_USE, looseUntilReturned(), 0, 3,
				(level, player) -> archerScene(level, player, true));
		pair(shots, "lux-pane-return-banked", NEAR, ANGLED_AIM, Input.SNEAK_HOLD_USE, looseUntilReturned(), 0, 3,
				(level, player) -> archerScene(level, player, false));
		pair(shots, "lux-pane-glare", NEAR, new Vec3(0.5, 1.2, 5.5), Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.guardUp(mc, 6) && mc.player.hurtTime > 0, 0, 3, LuxMovesetScene::strikerScene);
		// MOVE: the glide off a tower over a row of husks, a stoop, and a pull-up out of the stoop.
		pair(shots, "lux-glide-cruise", new Vec3(0.5, LOW_TOWER, 0.5), new Vec3(0.5, 4, 12.5), Input.NONE,
				glide(false, false), 0, 3, (level, player) -> towerScene(level, player, LOW_TOWER));
		pair(shots, "lux-glide-stoop", new Vec3(0.5, HIGH_TOWER, 0.5), new Vec3(0.5, HIGH_TOWER - 1, 12.5), Input.NONE,
				glide(true, false), 0, 2, (level, player) -> towerScene(level, player, HIGH_TOWER));
		pair(shots, "lux-glide-pull-up", new Vec3(0.5, HIGH_TOWER, 0.5), new Vec3(0.5, HIGH_TOWER - 1, 12.5), Input.NONE,
				glide(true, true), 0, 2, (level, player) -> towerScene(level, player, HIGH_TOWER));
		// The stoop's and the pull-up's streams up close: the side camera nearer the glider.
		shots.add(new Shot("lux-glide-stoop-close-third-person", FLARE, StaffGrip.WEAPON, true, new Vec3(0.5, HIGH_TOWER, 0.5),
				new Vec3(0.5, HIGH_TOWER - 1, 12.5), Input.NONE, glide(true, false), 0, 2, (level, player) -> {
					towerScene(level, player, HIGH_TOWER);
					MovesetTuningClient.frame(new Vec3(0.5, HIGH_TOWER - 1.5, 7.5), 5.0);
				}));
		shots.add(new Shot("lux-glide-pull-up-close-third-person", FLARE, StaffGrip.WEAPON, true, new Vec3(0.5, HIGH_TOWER, 0.5),
				new Vec3(0.5, HIGH_TOWER - 1, 12.5), Input.NONE, glide(true, true), 0, 2, (level, player) -> {
					towerScene(level, player, HIGH_TOWER);
					MovesetTuningClient.frame(new Vec3(0.5, HIGH_TOWER - 1.5, 8.5), 5.0);
				}));
		// The Living Spear (Lux's weapon form): its sneaking use raises the pane, and the movement key, held falling, glides.
		shots.add(new Shot("lux-form-spear-guard-third-person", "conjure_spear", StaffGrip.WEAPON, true, NEAR, TARGET_CHEST,
				Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.guardUp(mc, 12) && SpecularPaneClientState.raised(mc.player.getId()), 0, 2,
				(level, player) -> {
					lux(player);
					MovesetTuningClient.form("conjure_spear");
				}));
		shots.add(new Shot("lux-form-spear-move-third-person", "conjure_spear", StaffGrip.WEAPON, true, new Vec3(0.5, LOW_TOWER, 0.5),
				new Vec3(0.5, 4, 12.5), Input.NONE, glide(false, false), 0, 3, (level, player) -> {
					towerScene(level, player, LOW_TOWER);
					MovesetTuningClient.form("conjure_spear");
				}));
		// The Reliquary: the Lux drawer's moveset row (the glint lit; the pane and the Wake dim with their Degree), and the
		// Flare family's tooltip with the Verdict's gesture dim.
		shots.add(new Shot("lux-reliquary-drawer", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				(level, player) -> reliquaryScene(level, player, List.of("specular_pane", "radiant_wake")),
				Target.socket(EnumBloodTemper.LUX, MovesetSlot.GUARD, EnumBloodTemper.LUX)));
		shots.add(new Shot("lux-reliquary-drawer-move", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5), Input.RELIQUARY,
				mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				(level, player) -> reliquaryScene(level, player, List.of("specular_pane", "radiant_wake")),
				Target.socket(EnumBloodTemper.LUX, MovesetSlot.MOVE, EnumBloodTemper.LUX)));
		shots.add(new Shot("lux-reliquary-flare-family", null, StaffGrip.WEAPON, false, SPAWN, RELIQUARY.add(0.5, 0.5, 0.5),
				Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12), 0, 1,
				(level, player) -> reliquaryScene(level, player, List.of("white_verdict")), Target.known(FLARE)));
		return List.copyOf(shots);
	}

	/** A first-person shot and its third-person twin, the Flare family selected. */
	private static void pair(List<Shot> shots, String name, Vec3 stand, Vec3 aim, Input input, Predicate<Minecraft> ready, int delay,
			int stills, BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new Shot(name, FLARE, StaffGrip.WEAPON, false, stand, aim, input, ready, delay, stills, scene));
		shots.add(new Shot(name + "-third-person", FLARE, StaffGrip.WEAPON, true, stand, aim, input, ready, delay, stills, scene));
	}

	// ── Scenes (server) ──

	/** Every Lux memory known, the Flare family carried, every clock and lockout reset. */
	private static void lux(ServerPlayer player) {
		started = -1;
		marked = -1;
		sceneArcher = -1;
		relay = false;
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		StrandService.forgetTaps(player);
		FlareGlintLight.logout(player);
		FlareBeamSculpting.logout(player);
		LuxFocus.logout(player);
		SpecularPaneGuard.logout(player);
		WakeGlideMove.logout(player);
		SculptingSessions.end(player, true);
		SculptingSessions.logout(player);
		MovesetHolds.end(player);
		Minecraft.getInstance().execute(() -> {
			ManipulationVisualRenderer.clearAll();
			OutpouringClientState.clear();
			SpecularPaneClientState.clear();
		});
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		if (!equipped.contains(FLARE)) equipped.add(FLARE);
		known.setEquippedManipNames(equipped);
		MovesetTuningClient.learnAll(player, LUX);
		for (String cast : LUX) {
			var manipulation = ManipulationInit.getByName(cast);
			if (manipulation != null) manipulation.capCooldown(player, 0);
		}
	}

	/** A still husk straight ahead, lit first when {@code lit}, so the glint warms it and the beam has a focus. */
	private static void huskScene(ServerLevel level, ServerPlayer player, boolean lit) {
		lux(player);
		Husk husk = MovesetTuningClient.husk(level, TARGET, true);
		if (husk == null) return;
		if (lit) SchoolStates.apply(player, husk, SchoolState.ILLUMINATED, 2400);
		MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** A wall to bank off, a pillar of cover hiding the husk from the caster's eye, and the husk behind it. */
	private static void bankScene(ServerLevel level, ServerPlayer player) {
		lux(player);
		for (BlockPos pos : BlockPos.betweenClosed(block(BANK_WALL_X, 0, 4), block(BANK_WALL_X, 3, 9)))
			level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
		for (BlockPos pos : BlockPos.betweenClosed(block(0, 0, 6), block(1, 3, 6)))
			level.setBlock(pos, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), 2);
		MovesetTuningClient.frame(new Vec3(3.0, 1.0, 7.0), 9.0);
		Husk husk = MovesetTuningClient.husk(level, BANK_HUSK, true);
		if (husk != null) MovesetTuningClient.sceneMobs(husk.getId());
	}

	/** Three husks in a line down the look, the middle one unseen. */
	private static void lineScene(ServerLevel level, ServerPlayer player) {
		lux(player);
		Husk a = MovesetTuningClient.husk(level, TARGET.add(0, 0, -2.5), true);
		Husk b = MovesetTuningClient.husk(level, TARGET, true);
		Husk c = MovesetTuningClient.husk(level, TARGET.add(0, 0, 3.0), true);
		if (a == null || b == null || c == null) return;
		b.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 2400, 0, false, false));
		MovesetTuningClient.sceneMobs(a.getId(), b.getId(), c.getId());
	}

	/** A still archer straight ahead, lit when {@code lit}, whose arrows the client has loosed at the caster. */
	private static void archerScene(ServerLevel level, ServerPlayer player, boolean lit) {
		lux(player);
		Skeleton archer = MovesetTuningClient.skeleton(level, ARCHER, player);
		if (archer == null) return;
		archer.setNoAi(true);
		if (lit) SchoolStates.apply(player, archer, SchoolState.ILLUMINATED, 2400);
		sceneArcher = archer.getId();
		MovesetTuningClient.sceneMobs(archer.getId());
	}

	/** A husk that walks in and strikes the pane. */
	private static void strikerScene(ServerLevel level, ServerPlayer player) {
		lux(player);
		Husk striker = MovesetTuningClient.husk(level, new Vec3(0.5, 0, 6.0), false);
		if (striker == null) return;
		striker.setTarget(player);
		MovesetTuningClient.sceneMobs(striker.getId());
	}

	/** A tower {@code height} high to walk off, and a row of still husks along the run below it. */
	private static void towerScene(ServerLevel level, ServerPlayer player, int height) {
		lux(player);
		relayMoves();
		// Near the glider as the still is taken, the husks below in the frame, and the camera under the cloud layer.
		MovesetTuningClient.frame(new Vec3(0.5, height - 3.0, 5.5), 8.0);
		for (BlockPos pos : BlockPos.betweenClosed(block(0, 0, 0), block(0, height - 1, 0)))
			level.setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), 2);
		List<Integer> ids = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			Husk husk = MovesetTuningClient.husk(level, new Vec3(0.5 + (i % 2 == 0 ? 0.8 : -0.8), 0, 4.5 + i * 3.0), true);
			if (husk != null) ids.add(husk.getId());
		}
		MovesetTuningClient.sceneMobs(ids.stream().mapToInt(Integer::intValue).toArray());
	}

	/** The Lux school moves known but {@code forgotten}, with a Mnemonic Reliquary on the floor ahead, facing the spawn. */
	private static void reliquaryScene(ServerLevel level, ServerPlayer player, List<String> forgotten) {
		lux(player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().keySet().removeIf(manipulation -> manipulation != null && forgotten.contains(manipulation.getName()));
		KnownManipulationEvents.syncPlayerEvent(player);
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	/**
	 * While the side camera is the view, vanilla's client sends no moves of its own player (only the camera entity's), so
	 * the server would see the caster stand on the tower. The glide shots send the caster's place each client tick in its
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

	/**
	 * The needle is drawn. The scene cleared every cue before the pose, so a needle drawn now is this shot's tap; the swing
	 * is not asked, since a cue that arrives late (the first shot after the world loads) can outlast it.
	 */
	private static Predicate<Minecraft> glinted() {
		return mc -> ManipulationVisualRenderer.showing(ManipulationVisuals.Form.FLARE_GLINT);
	}

	/** The searchlight's cue says a release now would loose the Verdict. */
	private static boolean primed(Minecraft mc) {
		ManipulationVisualPacket beam = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.STRAND_ACCENT);
		return beam != null && beam.to().y > 0.5D;
	}

	/** Lets go of the heavy once it is primed; ready when the Verdict is drawn and {@code after} ticks have passed. */
	private static Predicate<Minecraft> releaseWhenPrimed(int after) {
		return mc -> {
			long now = clock(mc);
			if (marked < 0 && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 52) && primed(mc)) {
				KeyMapping.set(mc.options.keyUse.getKey(), false);
				marked = now;
			}
			return marked >= 0 && now - marked >= after && ManipulationVisualRenderer.showing(ManipulationVisuals.Form.WHITE_VERDICT);
		};
	}

	/** Casts the Flare's R (the Reveal) on the server at {@code at}; ready when its line is drawn, {@code after} ticks on. */
	private static Predicate<Minecraft> revealAt(int at, int after) {
		return mc -> {
			long now = clock(mc);
			MinecraftServer server = mc.getSingleplayerServer();
			if (marked < 0 && now >= at && server != null) {
				UUID uuid = mc.player.getUUID();
				server.execute(() -> {
					ServerPlayer caster = server.getPlayerList().getPlayer(uuid);
					var flare = ManipulationInit.getByName(FLARE);
					if (caster != null && flare != null)
						flare.getAction(caster, caster.level(), caster.getMainHandItem(), caster.blockPosition());
				});
				marked = now;
			}
			return marked >= 0 && now - marked >= after && ManipulationVisualRenderer.showing(ManipulationVisuals.Form.FLARE);
		};
	}

	/**
	 * With the pane up, the scene's archer looses one arrow true at the caster's eye every {@link #LOOSE_EVERY} ticks
	 * until one is returned; ready once the return's outgoing leg has left the glass.
	 */
	private static Predicate<Minecraft> looseUntilReturned() {
		return mc -> {
			long now = clock(mc);
			boolean up = MovesetTuningClient.guardUp(mc, 8) && SpecularPaneClientState.raised(mc.player.getId());
			if (ManipulationVisualRenderer.showing(ManipulationVisuals.Form.PANE_RETURN)) {
				if (marked < 0) marked = now;
				return now - marked >= RETURN_SHOWN;
			}
			MinecraftServer server = mc.getSingleplayerServer();
			if (up && server != null && now % LOOSE_EVERY == 0) {
				UUID uuid = mc.player.getUUID();
				int id = sceneArcher;
				server.execute(() -> loose(server.getPlayerList().getPlayer(uuid), id));
			}
			return false;
		};
	}

	/** One arrow from the archer's eye, owned by it, loosed true at the caster's eye. */
	private static void loose(ServerPlayer caster, int archerId) {
		if (caster == null) return;
		ServerLevel level = caster.serverLevel();
		if (!(level.getEntity(archerId) instanceof LivingEntity archer)) return;
		Arrow arrow = EntityType.ARROW.create(level);
		if (arrow == null) return;
		Vec3 from = archer.getEyePosition().add(0, 0, -0.6);
		Vec3 to = caster.getEyePosition();
		arrow.setOwner(archer);
		arrow.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
		Vec3 aim = to.subtract(from);
		double ticks = aim.length() / ARROW_SPEED;
		arrow.shoot(aim.x, aim.y + 0.05D * ticks * (ticks + 1) * 0.5D, aim.z, ARROW_SPEED, 0.0F);
		level.addFreshEntity(arrow);
	}

	/**
	 * Walks off the tower and, falling, presses the movement key and keeps it down, so the plain rush becomes a glide at
	 * the latch. {@code stoop}: falls longer first and looks steeply down before the latch, so the glide is a stoop;
	 * {@code pullUp}: then looks up out of the stoop. Ready once the glide's cue says so and it has run a few ticks.
	 */
	private static Predicate<Minecraft> glide(boolean stoop, boolean pullUp) {
		return mc -> {
			long now = clock(mc);
			LocalPlayer player = mc.player;
			boolean falling = !player.onGround() && player.getDeltaMovement().y < (stoop ? -0.4D : -0.05D);
			KeyMapping.set(mc.options.keyUp.getKey(), marked < 0);
			if (marked < 0 && falling) {
				moveKey(mc);
				marked = now;
			}
			if (marked < 0) return false;
			long since = now - marked;
			if (stoop && since == 3) player.setXRot(60.0F);
			ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(player.getId(), ManipulationVisuals.Form.WAKE_GLIDE);
			// The cruise looks down the run once the glide has the hold (looking down at the latch would cling to the tower),
			// under the stoop's pitch, so the first person sees the husks it lights.
			if (!stoop && cue != null && cue.count() == WakeGlideRules.CUE_CRUISE) player.setXRot(CRUISE_PITCH);
			if (pullUp && cue != null && cue.count() == WakeGlideRules.CUE_STOOP && since >= 10) player.setXRot(-25.0F);
			int want = pullUp ? WakeGlideRules.CUE_PULL_UP : stoop ? WakeGlideRules.CUE_STOOP : WakeGlideRules.CUE_CRUISE;
			return cue != null && cue.count() == want
					&& ManipulationVisualRenderer.liveCueAge(player.getId(), ManipulationVisuals.Form.WAKE_GLIDE,
							mc.level.getGameTime()) >= 4;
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
}
