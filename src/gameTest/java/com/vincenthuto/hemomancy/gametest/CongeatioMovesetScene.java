package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.client.data.GlacialCourseClientState;
import com.vincenthuto.hemomancy.client.render.world.ManipulationAmbientParticles;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.projectile.CruorJavelinEntity;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.CruorJavelinLight;
import com.vincenthuto.hemomancy.common.manipulation.congeatio.GlacialCourseMove;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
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
 * Congeatio's yard in the moveset tuning client (blood moveset, stage 3): the rime string's flurry in flight, its burst
 * and crust on a knot of three husks and the fan's three bursts; a drawn javelin through a Set husk; the Glacial Course
 * on grass, across a pond and paving a five-block gap, and its kick-off from a Set husk; the swept ice wall beside a
 * husk; the Grasp's quick-release Cryogenic Pulse and its full-grip Rimebound Sentence; Crystalline Bloom on three
 * rimed husks; and the Reliquary's Congeatio drawer with the movement socket dim (a Degree 1 player, the course
 * unknown) and lit, and the Grasp family's fan. Every move in first and third person.
 *
 * <p>The taps, holds and the movement key are the real controls. What a still needs past one press (the string's second
 * and third beats, a hold let go at its moment, the Bloom's pinned cast) is staged from the shot's own wait: the client
 * lets the use key up itself, and the server's part runs from a ticker under {@code "congeatio.review"} through the
 * moves' own public entries. Each still waits on what the client sees: a flurry in the air, a flurry gone, a javelin
 * past the first husk, the course's kick-off.
 */
public final class CongeatioMovesetScene implements MovesetTuningScene {
	private static final String TICKER = "congeatio.review";
	private static final String GRASP = "glacial_grasp";
	private static final String JAVELIN = "cruor_javelin";
	private static final String COURSE = "glacial_course";
	private static final List<String> LEARNED = List.of(GRASP, "cryogenic_pulse", "rimebound_sentence", JAVELIN,
			"glacial_rampart", "osseous_bloom", COURSE);
	/** Families set as the heavy at the Cradle for this yard, beside what the stage carries. */
	private static final List<String> CARRIED = List.of(GRASP, JAVELIN);
	/** The rime string's beats come this many ticks apart: the Rime build limit, inside the string's window. */
	private static final int BEAT_GAP = 11;
	/** A drawn javelin's full draw and the Grasp's full grip, in held ticks, with a little room. */
	private static final int FULL_DRAW = 48, FULL_GRIP = 84, QUICK = 2;
	/** Rime on a staged husk lasts long enough for any still. */
	private static final int RIME_TICKS = 600;
	private static final float VEIN_WHOLE = 100.0F;
	/** The first-person paving still's look, tipped down onto the road; and the wait tick the side-view flurry is thrown. */
	private static final float PAVING_PITCH = 55.0F;
	private static final int THROW_IN_VIEW = 3;

	// Offsets from the arena floor's centre: the caster stands back and faces the far end.
	private static final Vec3 STAND = new Vec3(0.5, 0, -6.5);
	private static final Vec3 AHEAD = new Vec3(0.5, 1.0, 4.0);
	/** The course's look in its own shots: low enough that the road under and ahead of the feet is in view. */
	private static final Vec3 COURSE_LOOK = new Vec3(0.5, -0.5, -0.5);
	private static final Vec3 OVER_THE_LEDGE = new Vec3(0.5, 5.2, 8.0);
	private static final Vec3 KNOT_CHEST = new Vec3(0.5, 1.2, -2.5);
	private static final Vec3 FLOOR_NEAR = new Vec3(0.5, -0.5, -1.5);
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final Vec3 RELIQUARY_FACE = RELIQUARY.add(0.5, 0.5, 0.5);
	private static final Vec3 RELIQUARY_STAND = new Vec3(0.5, 0, 0.5);

	/** What the current shot's wait has seen and done; written on the client thread, reset by the shot's scene. */
	private static volatile boolean sawFlurry;
	private static volatile boolean staged;
	private static volatile long letGoAt = -1;
	/** When a staged step's first press was made (the retap and the dry press). */
	private static volatile long pressedAt = -1;
	/** The course's shots: the caster's own moves are sent while the side camera is the view (see {@link #relayMoves}). */
	private static volatile boolean relay;
	private static boolean relaying;

	@Override
	public String name() {
		return "congeatio";
	}

	@Override
	public List<MovesetTuningClient.Shot> shots() {
		List<MovesetTuningClient.Shot> shots = new ArrayList<>();
		// The rime string: a flurry opening in flight, its burst and crust on a knot of three, and the fan's three bursts.
		// The flight is shot down an empty yard, so the flurry flies its full four ticks rather than bursting on the knot
		// in three; in third person that is inside the side camera's own turn-on, so the beat is thrown from the server
		// once the side camera is the view.
		shots.add(new MovesetTuningClient.Shot("congeatio-flurry-flight", GRASP, StaffGrip.WEAPON, false, STAND, KNOT_CHEST,
				MovesetTuningClient.Input.TAP, mc -> flurry(mc).anyMatch(f -> f.flurryAge() >= 2), 0, 1,
				(level, player) -> prepare(player)));
		shots.add(new MovesetTuningClient.Shot("congeatio-flurry-flight-third-person", GRASP, StaffGrip.WEAPON, true, STAND,
				KNOT_CHEST, MovesetTuningClient.Input.NONE, CongeatioMovesetScene::thrownInView, 0, 1,
				(level, player) -> prepare(player)));
		both(shots, "congeatio-flurry-burst", GRASP, KNOT_CHEST, MovesetTuningClient.Input.TAP,
				CongeatioMovesetScene::burstSeen, 1, 3, CongeatioMovesetScene::knot);
		both(shots, "congeatio-flurry-fan", GRASP, KNOT_CHEST, MovesetTuningClient.Input.TAP,
				CongeatioMovesetScene::fanBurst, 1, 3, CongeatioMovesetScene::fanYard);
		// The drawn javelin, let go at full draw, through a Set husk to strike the one behind.
		both(shots, "congeatio-javelin-pierce", JAVELIN, new Vec3(0.5, 1.2, -2.5), MovesetTuningClient.Input.HOLD_USE,
				CongeatioMovesetScene::javelinThrough, 0, 2, CongeatioMovesetScene::pierceYard);
		// The Glacial Course: on grass, across a pond, paving a gap held, and kicking off a Set husk.
		both(shots, "congeatio-course-grass", GRASP, COURSE_LOOK, MovesetTuningClient.Input.MOVE_TAP,
				mc -> sliding(mc) && MovesetTuningClient.waited(6), 0, 3, CongeatioMovesetScene::grass);
		both(shots, "congeatio-course-pond", GRASP, COURSE_LOOK, MovesetTuningClient.Input.MOVE_TAP,
				mc -> sliding(mc) && MovesetTuningClient.waited(7), 0, 3, CongeatioMovesetScene::pond);
		// Looking a little up, over the ledge across the arena, so the held key finds nothing for the tendon and paves.
		both(shots, "congeatio-course-paving", GRASP, OVER_THE_LEDGE, MovesetTuningClient.Input.MOVE_HOLD,
				mc -> pavingInView(mc) && MovesetTuningClient.waited(12), 0, 3, CongeatioMovesetScene::gap);
		both(shots, "congeatio-course-kick-off", GRASP, AHEAD, MovesetTuningClient.Input.MOVE_TAP,
				CongeatioMovesetScene::kicked, 0, 3, CongeatioMovesetScene::kickYard);
		// The school guard: the swept ice wall rising beside a husk, which takes Rime.
		both(shots, "congeatio-guard-wall", GRASP, FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 14), 0, 2, CongeatioMovesetScene::wallYard);
		// The Grasp family's gestures: the quick-release pulse, and the Sentence's cage after the hand opens.
		// The pulse needs no aim: the look is on the floor two blocks ahead, where its clots land.
		both(shots, "congeatio-grasp-pulse", GRASP, new Vec3(0.5, -0.5, -4.5), MovesetTuningClient.Input.HOLD_USE,
				mc -> letGo(mc, QUICK, 3), 0, 2, CongeatioMovesetScene::pulseYard);
		both(shots, "congeatio-grasp-sentence", GRASP, new Vec3(0.5, 1.2, -3.5), MovesetTuningClient.Input.HOLD_USE,
				mc -> letGo(mc, FULL_GRIP, 6), 0, 2, CongeatioMovesetScene::sentenceYard);
		// The quick release tapped right after another pulse (batch A's review fix): still the pulse, not nothing.
		both(shots, "congeatio-grasp-retap", GRASP, new Vec3(0.5, -0.5, -4.5), MovesetTuningClient.Input.NONE,
				CongeatioMovesetScene::retapped, 0, 2, CongeatioMovesetScene::pulseYard);
		// A dry press (every Temper pool empty): the course still slides, slower, carried by the server.
		both(shots, "congeatio-course-dry", GRASP, COURSE_LOOK, MovesetTuningClient.Input.NONE,
				CongeatioMovesetScene::dryPressed, 0, 3, CongeatioMovesetScene::grass);
		// The Living Flail (Congeatio's weapon form): its sneaking use raises the rampart, and the movement key is the course.
		shots.add(new MovesetTuningClient.Shot("congeatio-form-flail-guard-third-person", "conjure_flail", StaffGrip.WEAPON, true, STAND,
				FLOOR_NEAR, MovesetTuningClient.Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.holding(mc, MovesetSlot.GUARD, 14), 0, 2,
				(level, player) -> {
					wallYard(level, player);
					MovesetTuningClient.form("conjure_flail");
				}));
		shots.add(new MovesetTuningClient.Shot("congeatio-form-flail-move-third-person", "conjure_flail", StaffGrip.WEAPON, true, STAND,
				COURSE_LOOK, MovesetTuningClient.Input.MOVE_TAP, mc -> sliding(mc) && MovesetTuningClient.waited(6), 0, 3,
				(level, player) -> {
					grass(level, player);
					MovesetTuningClient.form("conjure_flail");
				}));
		// Crystalline Bloom on three rimed husks, cast as R would.
		both(shots, "congeatio-bloom", GRASP, KNOT_CHEST, MovesetTuningClient.Input.NONE,
				CongeatioMovesetScene::bloomed, 0, 3, CongeatioMovesetScene::bloomYard);
		// The Reliquary's Congeatio drawer: the movement socket dim for a Degree 1 player who has not learned the course,
		// then lit; the Grasp family's fan held open.
		shots.add(new MovesetTuningClient.Shot("congeatio-reliquary-moveset-row-dim", null, StaffGrip.WEAPON, false,
				RELIQUARY_STAND, RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY, mc -> MovesetTuningClient.waited(12), 0, 1,
				(level, player) -> reliquary(level, player, false),
				MovesetTuningClient.Target.socket(EnumBloodTemper.CONGEATIO, MovesetSlot.MOVE, EnumBloodTemper.CONGEATIO)));
		shots.add(new MovesetTuningClient.Shot("congeatio-reliquary-moveset-row-lit", null, StaffGrip.WEAPON, false,
				RELIQUARY_STAND, RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY, mc -> MovesetTuningClient.waited(12), 0, 1,
				(level, player) -> reliquary(level, player, true),
				MovesetTuningClient.Target.socket(EnumBloodTemper.CONGEATIO, MovesetSlot.MOVE, EnumBloodTemper.CONGEATIO)));
		shots.add(new MovesetTuningClient.Shot("congeatio-reliquary-grasp-fan", null, StaffGrip.WEAPON, false, RELIQUARY_STAND,
				RELIQUARY_FACE, MovesetTuningClient.Input.RELIQUARY_HOLD, mc -> MovesetTuningClient.waited(30), 0, 1,
				(level, player) -> reliquary(level, player, true), MovesetTuningClient.Target.known(GRASP)));
		return List.copyOf(shots);
	}

	/** A shot in first person and again from the side camera. */
	private static void both(List<MovesetTuningClient.Shot> shots, String name, String family, Vec3 aim,
			MovesetTuningClient.Input input, Predicate<Minecraft> ready, int delay, int stills,
			BiConsumer<ServerLevel, ServerPlayer> scene) {
		shots.add(new MovesetTuningClient.Shot(name, family, StaffGrip.WEAPON, false, STAND, aim, input, ready, delay, stills, scene));
		shots.add(new MovesetTuningClient.Shot(name + "-third-person", family, StaffGrip.WEAPON, true, STAND, aim, input, ready, delay,
				stills, scene));
	}

	// ── What a still waits on, as the client sees it ──

	private static java.util.stream.Stream<CruorJavelinEntity> flurry(Minecraft mc) {
		return mc.level.getEntitiesOfClass(CruorJavelinEntity.class, mc.player.getBoundingBox().inflate(16),
				f -> f.isAlive() && f.kind() == CruorJavelinEntity.Kind.FLURRY).stream();
	}

	/** A flurry has been seen in the air and is gone: it has burst. */
	private static boolean burstSeen(Minecraft mc) {
		if (flurry(mc).findAny().isPresent()) {
			sawFlurry = true;
			return false;
		}
		return sawFlurry;
	}

	/**
	 * The string's second and third beats thrown from the server once the tap's first beat is out, each a beat's gap
	 * after the last; ready once the fan's three have flown and burst.
	 */
	private static boolean fanBurst(Minecraft mc) {
		if (!staged) {
			staged = true;
			onServer(mc, player -> MovesetTicks.start(player, TICKER, new MovesetTicks.Ticker() {
				int since = -1, thrown = 1, idle;

				@Override
				public boolean tick(ServerPlayer caster) {
					if (since < 0) {
						if (CruorJavelinLight.lastBeat(caster) == 1) since = 0;
						return ++idle < 200;
					}
					if (++since % BEAT_GAP != 0) return since < BEAT_GAP * 4;
					new CruorJavelinLight().strike(caster);
					return ++thrown < 3;
				}
			}));
		}
		long flying = flurry(mc).count();
		if (flying >= 3) sawFlurry = true;
		return sawFlurry && flying == 0;
	}

	/** The javelin let go at full draw, and seen past the Set husk it went through. */
	private static boolean javelinThrough(Minecraft mc) {
		if (letGoAt < 0 && mc.player.getTicksUsingItem() >= FULL_DRAW) {
			KeyMapping.set(mc.options.keyUse.getKey(), false);
			letGoAt = mc.level.getGameTime();
		}
		if (letGoAt < 0) return false;
		Vec3 set = MovesetTuningClient.at(new Vec3(0.5, 0, -2.5));
		return mc.level.getEntitiesOfClass(CruorJavelinEntity.class, mc.player.getBoundingBox().inflate(16),
				j -> j.isAlive() && j.kind() == CruorJavelinEntity.Kind.JAVELIN).stream().anyMatch(j -> j.getZ() > set.z + 0.8D)
				|| mc.level.getGameTime() - letGoAt > 12;
	}

	/** The use key let up after {@code held} ticks of the hold, and {@code after} ticks since. */
	private static boolean letGo(Minecraft mc, int held, int after) {
		if (letGoAt < 0 && mc.player.getTicksUsingItem() >= held) {
			KeyMapping.set(mc.options.keyUse.getKey(), false);
			letGoAt = mc.level.getGameTime();
		}
		return letGoAt >= 0 && mc.level.getGameTime() - letGoAt >= after;
	}

	/**
	 * The Grasp's quick release tapped inside a cadence of another pulse: the server records a pulse of the player's now,
	 * then the use key goes down and comes up {@link #QUICK} ticks later. Ready three ticks after the release; the log says
	 * whether Cryogenic Pulse was cast (its cooldown runs).
	 */
	private static boolean retapped(Minecraft mc) {
		long now = mc.level.getGameTime();
		if (!staged) {
			staged = true;
			onServer(mc, player -> {
				try {
					var record = SculptingSessions.class.getDeclaredMethod("recordPulse", net.minecraft.world.entity.player.Player.class, long.class);
					record.setAccessible(true);
					record.invoke(null, player, player.level().getGameTime());
				} catch (ReflectiveOperationException problem) {
					com.vincenthuto.hemomancy.Hemomancy.LOGGER.warn("MOVESET_REVIEW congeatio-grasp-retap could not record a pulse: {}", problem.toString());
				}
			});
			pressedAt = now;
			return false;
		}
		if (pressedAt >= 0 && now - pressedAt == 1 && !mc.options.keyUse.isDown()) {
			KeyMapping.click(mc.options.keyUse.getKey());
			KeyMapping.set(mc.options.keyUse.getKey(), true);
		}
		if (letGoAt < 0 && now - pressedAt >= 1 + QUICK) {
			KeyMapping.set(mc.options.keyUse.getKey(), false);
			letGoAt = now;
			return false;
		}
		boolean ready = letGoAt >= 0 && now - letGoAt >= 3;
		if (ready && now - letGoAt == 3) {
			var pulse = ManipulationInit.getByName("cryogenic_pulse");
			com.vincenthuto.hemomancy.Hemomancy.LOGGER.info("MOVESET_REVIEW congeatio-grasp-retap pulse cooling={}",
					pulse != null && pulse.getRemainingCooldownTicks(mc.player) > 0);
		}
		return ready;
	}

	/**
	 * A dry press: every Temper pool emptied on the server, then the movement key tapped two ticks later. Ready once the
	 * slide has run six ticks.
	 */
	private static boolean dryPressed(Minecraft mc) {
		long now = mc.level.getGameTime();
		if (!staged) {
			staged = true;
			onServer(mc, player -> {
				var temper = HemoCapabilityAccess.getBloodTemper(player);
				for (EnumBloodTemper school : EnumBloodTemper.values())
					temper.set(school, 0.0F, com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules.MAX_CAP);
			});
			pressedAt = now;
			return false;
		}
		var move = moveKey(mc);
		if (letGoAt < 0 && now - pressedAt >= 2 && move != null) {
			KeyMapping.click(move.getKey());
			KeyMapping.set(move.getKey(), true);
			letGoAt = now;
			return false;
		}
		if (letGoAt >= 0 && move != null) KeyMapping.set(move.getKey(), false);
		return letGoAt >= 0 && now - letGoAt >= 6;
	}

	private static KeyMapping moveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) if ("key.hemomancy.moveset_move.desc".equals(key.getName())) return key;
		return null;
	}

	private static boolean sliding(Minecraft mc) {
		return GlacialCourseClientState.sliding(mc.player);
	}

	private static boolean paving(Minecraft mc) {
		GlacialCourseClientState.Run run = GlacialCourseClientState.run(mc.player.getId());
		return run != null && run.paving() && run.endedAt() < 0;
	}

	/**
	 * Paving, and once it is (the hold has latched, so the crosshair no longer decides cling or tendon) the first-person
	 * view tips down onto the road being laid; the heading reads only the look's bearing, so the slide keeps its line.
	 */
	private static boolean pavingInView(Minecraft mc) {
		if (!paving(mc)) return false;
		if (mc.options.getCameraType().isFirstPerson()) mc.player.setXRot(PAVING_PITCH);
		return true;
	}

	/** The third-person flurry: one beat thrown on the server once the side camera is up; ready while it flies. */
	private static boolean thrownInView(Minecraft mc) {
		if (!staged && MovesetTuningClient.waited(THROW_IN_VIEW)) {
			staged = true;
			onServer(mc, player -> new CruorJavelinLight().strike(player));
		}
		return staged && flurry(mc).findAny().isPresent();
	}

	/** The course has kicked off a body, a tick or two ago. */
	private static boolean kicked(Minecraft mc) {
		GlacialCourseClientState.Run run = GlacialCourseClientState.run(mc.player.getId());
		return run != null && run.kickAt() >= 0 && mc.level.getGameTime() - run.kickAt() >= 1;
	}

	/** The Bloom cast once from the server as the wait begins; ready once its spars have erupted. */
	private static boolean bloomed(Minecraft mc) {
		if (!staged) {
			staged = true;
			letGoAt = mc.level.getGameTime();
			onServer(mc, player -> ManipulationInit.osseous_bloom.get().getAction(player, player.serverLevel(), ItemStack.EMPTY,
					player.blockPosition()));
		}
		return mc.level.getGameTime() - letGoAt >= 7;
	}

	/**
	 * While the side camera is the view, vanilla's client sends no moves of its own player (it sends only for the
	 * camera's entity), so the server would see a slide stop where the camera changed and lay no ice past it. The
	 * course's shots send the caster's place every client tick in its stead, as the player's own camera would.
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

	private static void onServer(Minecraft mc, java.util.function.Consumer<ServerPlayer> work) {
		MinecraftServer server = mc.getSingleplayerServer();
		UUID uuid = mc.player.getUUID();
		if (server != null) server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player != null) work.accept(player);
		});
	}

	// ── Staging, on the server ──

	/** The yard's knowledge and carried families; the shot's wait starts afresh. */
	private static void prepare(ServerPlayer player) {
		sawFlurry = false;
		staged = false;
		letGoAt = -1;
		pressedAt = -1;
		relay = false;
		MovesetTuningClient.learnAll(player, LEARNED);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		for (String family : CARRIED) if (!equipped.contains(family)) equipped.add(family);
		known.setEquippedManipNames(equipped);
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// The shot a moment ago is still inside the tap's cooldown, the string's beat window and the course's cooldown.
		StrandService.forgetTaps(player);
		CruorJavelinLight.logout(player);
		GlacialCourseMove.logout(player);
		GlacialCourseMove.clearClient();
		// A hold the last shot let go from the side camera, its pulse clock (a new session's first pulse waits a cadence
		// from the last one, which would let a quick release go before the Grasp opens) and the R casts' cooldowns.
		SculptingSessions.end(player, true);
		SculptingSessions.logout(player);
		MovesetHolds.end(player);
		for (String cast : LEARNED) ManipulationInit.getByName(cast).capCooldown(player, 0);
		// Every shot stands at the same mark: the frost powder the last shot's cast left round the body (it swells to a
		// block wide) would hang round this shot's eye.
		Minecraft.getInstance().execute(ManipulationAmbientParticles::clear);
	}

	/** Three husks a block or so apart, four blocks ahead: one flurry's splash takes them all. */
	private static void knot(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk middle = husk(level, new Vec3(0.5, 0, -2.5));
		Husk left = husk(level, new Vec3(1.7, 0, -2.0));
		Husk right = husk(level, new Vec3(-0.7, 0, -2.0));
		MovesetTuningClient.sceneMobs(middle.getId(), left.getId(), right.getId());
	}

	/** Three husks spread across the fan's front, one in each of its bursts. */
	private static void fanYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk middle = husk(level, new Vec3(0.5, 0, -1.5));
		Husk left = husk(level, new Vec3(2.8, 0, -1.8));
		Husk right = husk(level, new Vec3(-1.8, 0, -1.8));
		MovesetTuningClient.sceneMobs(middle.getId(), left.getId(), right.getId());
	}

	/** A Set husk four blocks out and another four behind it, in line. */
	private static void pierceYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk set = husk(level, new Vec3(0.5, 0, -2.5));
		Husk behind = husk(level, new Vec3(0.5, 0, 1.5));
		SchoolStates.apply(player, set, SchoolState.RIME, RIME_TICKS, 3);
		MovesetTuningClient.sceneMobs(set.getId(), behind.getId());
	}

	/** A strip of grass down the course's line. */
	private static void grass(ServerLevel level, ServerPlayer player) {
		prepare(player);
		relayMoves();
		fill(level, new Vec3(-1, -1, -8), new Vec3(2, -1, 8), Blocks.GRASS_BLOCK.defaultBlockState());
	}

	/** A pond six wide across the course's line, its near bank three blocks ahead. */
	private static void pond(ServerLevel level, ServerPlayer player) {
		prepare(player);
		relayMoves();
		fill(level, new Vec3(-2, -1, -3), new Vec3(3, -1, 3), Blocks.WATER.defaultBlockState());
		fill(level, new Vec3(-2, -2, -3), new Vec3(3, -2, 3), Blocks.STONE_BRICKS.defaultBlockState());
	}

	/**
	 * A gap five long and three deep across the course's line, its near edge six blocks ahead: the slide reaches it after
	 * the hold has latched and begun to pave.
	 */
	private static void gap(ServerLevel level, ServerPlayer player) {
		prepare(player);
		relayMoves();
		fill(level, new Vec3(-2, -3, 0), new Vec3(3, -1, 4), Blocks.AIR.defaultBlockState());
	}

	/** A Set husk in the course's path. */
	private static void kickYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		relayMoves();
		Husk set = husk(level, new Vec3(0.5, 0, -2.5));
		SchoolStates.apply(player, set, SchoolState.RIME, RIME_TICKS, 3);
		MovesetTuningClient.sceneMobs(set.getId());
	}

	/** A husk beside the floor the wall is swept along. */
	private static void wallYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		MovesetTuningClient.sceneMobs(husk(level, new Vec3(1.8, 0, -1.5)).getId());
	}

	/** Two husks inside the pulse's reach. */
	private static void pulseYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk one = husk(level, new Vec3(2.0, 0, -4.5));
		Husk two = husk(level, new Vec3(-1.2, 0, -4.0));
		MovesetTuningClient.sceneMobs(one.getId(), two.getId());
	}

	/** One husk for the hand to hold until the Sentence passes. */
	private static void sentenceYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		MovesetTuningClient.sceneMobs(husk(level, new Vec3(0.5, 0, -3.5)).getId());
	}

	/** Three husks with three, two and one Rime levels, inside the Bloom's six blocks. */
	private static void bloomYard(ServerLevel level, ServerPlayer player) {
		prepare(player);
		Husk three = husk(level, new Vec3(-1.5, 0, -3.5));
		Husk two = husk(level, new Vec3(0.5, 0, -2.5));
		Husk one = husk(level, new Vec3(2.5, 0, -3.5));
		SchoolStates.apply(player, three, SchoolState.RIME, RIME_TICKS, 3);
		SchoolStates.apply(player, two, SchoolState.RIME, RIME_TICKS, 2);
		SchoolStates.apply(player, one, SchoolState.RIME, RIME_TICKS, 1);
		MovesetTuningClient.sceneMobs(three.getId(), two.getId(), one.getId());
	}

	/** The Reliquary on the floor ahead; {@code course} false forgets the Glacial Course, as a Degree 1 player has. */
	private static void reliquary(ServerLevel level, ServerPlayer player, boolean course) {
		prepare(player);
		if (!course) HemoCapabilityAccess.getKnownManipulations(player).getKnownManips().keySet()
				.removeIf(known -> known != null && COURSE.equals(known.getName()));
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	private static void fill(ServerLevel level, Vec3 from, Vec3 to, net.minecraft.world.level.block.state.BlockState state) {
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(MovesetTuningClient.at(from)),
				BlockPos.containing(MovesetTuningClient.at(to))))
			level.setBlock(pos, state, 2);
	}

	/** A still husk, heavy enough to stand through a string. */
	private static Husk husk(ServerLevel level, Vec3 offset) {
		return MovesetTuningClient.husk(level, offset, true);
	}
}
