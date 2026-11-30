package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryGuard;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftVisualRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.VitricSeeds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Flammeus's scene in the moveset tuning client (blood moveset, stage 3): the sear down a file of husks, Cautery raised
 * cold and hot, drinking a blaze's shot and venting on release, the Updraft's three jets, the hang and the slam, the
 * vitric seed at half and full charge, annealed and blown, the moveset panel with Vitric Combustion active and the
 * Reliquary's Flammeus drawer. Each shot holds the controls as a hand would and waits on what the client draws (the
 * school's own cues through {@link ManipulationVisualRenderer#liveCue} and {@link ManipulationVisualRenderer#showing});
 * where a shot needs a step a plain input lacks (a heat banked, a release mid-hold, an accent, a crouched press) its
 * wait condition does that step once. {@code -PmovesetOnly=flammeus} runs only these.
 */
public final class FlammeusMovesetScene implements MovesetTuningScene {
	private static final String VITRIC = "vitric_combustion";
	/** Every Flammeus memory the moveset reads; the Updraft's baseline ahead of its forms, so the forms open. */
	private static final List<String> LEARNED = List.of("searing_lash", "cauterizing_rebuke", "scalding_updraft", "soaring_updraft",
			"suspended_updraft", "expulsive_updraft", "vitric_combustion", "crimson_flame_conjuration");
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	private static final Vec3 AHEAD = new Vec3(0.5, 1.2, 9.5);
	/**
	 * Up and away from the ledge and the walls, so the movement key's latch finds nothing for the cling or the line, and
	 * under the Soaring gesture's forty degrees.
	 */
	private static final Vec3 OPEN_SKY = new Vec3(-2.5, 4.2, 3.5);
	/**
	 * Nearly straight up: the hang is shot off the Soaring jet, which the steep look lights, so the side camera, which
	 * looks a third of the way to the aim, frames the body hanging ten blocks up.
	 */
	private static final Vec3 HIGH_SKY = new Vec3(-1.5, 30.0, 2.5);
	/** A level look a few blocks ahead: the guard and the Expulsive jet. */
	private static final Vec3 NEAR_LOOK = new Vec3(0.5, 1.6, 4.0);
	/** Far enough out that the held cast's fire off the arm, low in first person, does not stand in front of the seed. */
	private static final Vec3 SEED_FLOOR = new Vec3(0.5, 0.0, 8.0);
	/** The floor a few blocks ahead, inside the paint's reach. */
	private static final Vec3 PAINT_FLOOR = new Vec3(0.5, 0.0, 3.5);
	/** Held this long the seed has taken all four pulses. */
	private static final int FULL_HOLD = 48;
	/** Ticks the anneal's click is given to take before the scene anneals on the server and says so. */
	private static final int ACCENT_GRACE = 10;
	/** Ticks a movement press is given to light the Updraft before it is pressed again. */
	private static final int RETRY_TICKS = 12;
	/** The stage 3 Reliquary's place, as the tuning client opens it: two blocks ahead of the spawn. */
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	private static final float VEIN_WHOLE = 100.0F;

	/** Which one-off step of the current shot has run; the shot's scene resets it. */
	private static volatile int step;
	/** The client tick the anneal's click, or the first wait on a launch, was made. */
	private static long clicked;

	@Override
	public String name() {
		return "flammeus";
	}

	@Override
	public List<MovesetTuningClient.Shot> shots() {
		List<MovesetTuningClient.Shot> shots = new ArrayList<>();
		// The light: the sear down a file of three husks, tick 3 (the seam halfway) and tick 6, both views.
		// First person waits a tick longer: its stills begin before the server's cue has come back.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("flammeus-sear" + view(third), third, STAND, AHEAD, MovesetTuningClient.Input.TAP,
					MovesetTuningClient::tapped, third ? 2 : 3, 3, FlammeusMovesetScene::fileScene));
		// The guard: Cautery raised cold, then hot at twelve heat.
		for (boolean third : new boolean[] { false, true }) {
			shots.add(shot("flammeus-cautery-raised" + view(third), third, STAND, NEAR_LOOK, MovesetTuningClient.Input.SNEAK_HOLD_USE,
					mc -> MovesetTuningClient.guardUp(mc, 8) && heat(mc) >= 0, 0, 1, FlammeusMovesetScene::learnScene));
			shots.add(shot("flammeus-cautery-hot" + view(third), third, STAND, NEAR_LOOK, MovesetTuningClient.Input.SNEAK_HOLD_USE,
					mc -> MovesetTuningClient.guardUp(mc, 6) && banked(mc, 12), 0, 1, FlammeusMovesetScene::learnScene));
		}
		// The drink: a blaze's shot met from the front.
		shots.add(shot("flammeus-cautery-drink-third-person", true, STAND, new Vec3(0.5, 1.6, 9.5),
				MovesetTuningClient.Input.SNEAK_HOLD_USE, FlammeusMovesetScene::drunk, 0, 2, FlammeusMovesetScene::blazeScene));
		// The vent: eight heat banked, then let go; the slug in flight, its splash, its tongues standing.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("flammeus-cautery-vent" + view(third), third, STAND, AHEAD, MovesetTuningClient.Input.SNEAK_HOLD_USE,
					FlammeusMovesetScene::vented, 3, 4, FlammeusMovesetScene::ventScene));
		// The movement: the plain jet, the Soaring jet looking up, Expulsive's throw crouched, the hang, the slam. The aims
		// sit near, so the side camera, which frames the caster and a third of the way to the aim, keeps the body in view;
		// the plain jet's look stays under the Soaring gesture's forty degrees even from a crouched eye.
		shots.add(shot("flammeus-updraft-scalding-third-person", true, STAND, new Vec3(0.5, 3.6, 4.0),
				MovesetTuningClient.Input.MOVE_TAP, mc -> rising(mc, 1), 0, 3,
				FlammeusMovesetScene::launchScene));
		shots.add(shot("flammeus-updraft-soaring-third-person", true, STAND, new Vec3(0.5, 9.0, 4.0),
				MovesetTuningClient.Input.MOVE_TAP, mc -> rising(mc, 2), 0, 3,
				FlammeusMovesetScene::launchScene));
		shots.add(shot("flammeus-updraft-expulsive-third-person", true, STAND, NEAR_LOOK,
				MovesetTuningClient.Input.SNEAK, FlammeusMovesetScene::expelled, 0, 3, FlammeusMovesetScene::throwScene));
		shots.add(shot("flammeus-updraft-hang-third-person", true, STAND, HIGH_SKY, MovesetTuningClient.Input.MOVE_HOLD,
				mc -> hanging(mc, 2, 3), 0, 2, FlammeusMovesetScene::hangScene));
		shots.add(shot("flammeus-updraft-slam-third-person", true, STAND, OPEN_SKY, MovesetTuningClient.Input.MOVE_HOLD,
				FlammeusMovesetScene::slammed, 0, 3, FlammeusMovesetScene::hangScene));
		// The first-person Updraft and its hang, and the plunge's comet tail before the slam lands.
		// First person the jet and the hang are under the caster: once each is under way the view tips down onto it. (A
		// first-person slam after the hang shot never launched in the review run; the slam is seen in third person.)
		shots.add(shot("flammeus-updraft-scalding", false, STAND, new Vec3(0.5, 3.6, 4.0), MovesetTuningClient.Input.MOVE_TAP,
				lookingDown(mc -> rising(mc, 1)), 0, 3, FlammeusMovesetScene::launchScene));
		shots.add(shot("flammeus-updraft-hang", false, STAND, HIGH_SKY, MovesetTuningClient.Input.MOVE_HOLD,
				lookingDown(mc -> hanging(mc, 2, 3)), 0, 2, FlammeusMovesetScene::hangScene));
		shots.add(shot("flammeus-updraft-plunge-third-person", true, STAND, HIGH_SKY, MovesetTuningClient.Input.MOVE_HOLD,
				FlammeusMovesetScene::plunging, 0, 2, FlammeusMovesetScene::freshHangScene));
		// The Living Torch (Flammeus's weapon form): its sneaking use raises Cautery, and the movement key is the Updraft.
		shots.add(new MovesetTuningClient.Shot("flammeus-form-torch-guard-third-person", "conjure_torch", StaffGrip.WEAPON, true, STAND,
				NEAR_LOOK, MovesetTuningClient.Input.SNEAK_HOLD_USE, mc -> MovesetTuningClient.guardUp(mc, 8), 0, 2,
				(level, player) -> {
					learnScene(level, player);
					MovesetTuningClient.form("conjure_torch");
				}));
		shots.add(new MovesetTuningClient.Shot("flammeus-form-torch-move-third-person", "conjure_torch", StaffGrip.WEAPON, true, STAND,
				new Vec3(0.5, 3.6, 4.0), MovesetTuningClient.Input.MOVE_TAP, mc -> rising(mc, 1), 0, 3,
				(level, player) -> {
					launchScene(level, player);
					MovesetTuningClient.form("conjure_torch");
				}));
		// The heavy: the vitric seed at half and full charge with its tether, annealed, and blown at tick 6.
		shots.add(shot("flammeus-seed-half", false, STAND, SEED_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 16) && seeded(mc), 0, 1, FlammeusMovesetScene::seedScene));
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("flammeus-seed-full" + view(third), third, STAND, SEED_FLOOR, MovesetTuningClient.Input.HOLD_USE,
					mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, FULL_HOLD) && seeded(mc), 0, 2, FlammeusMovesetScene::seedScene));
		shots.add(shot("flammeus-seed-half-third-person", true, STAND, SEED_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 16) && seeded(mc), 0, 1, FlammeusMovesetScene::seedScene));
		shots.add(shot("flammeus-seed-annealed-third-person", true, STAND, SEED_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				FlammeusMovesetScene::annealed, 3, 2, FlammeusMovesetScene::annealScene));
		shots.add(shot("flammeus-seed-burst-third-person", true, STAND, SEED_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				FlammeusMovesetScene::blown, 3, 3, FlammeusMovesetScene::seedScene));
		// The other heavy: Crimson Flame's paint held, its ball of flame burning at the Staff's head (2026-11-29).
		for (boolean third : new boolean[] { false, true })
			shots.add(new MovesetTuningClient.Shot("flammeus-paint-held" + view(third), "crimson_flame_conjuration", StaffGrip.WEAPON,
					third, STAND, PAINT_FLOOR, MovesetTuningClient.Input.HOLD_USE,
					mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 16) && mc.player != null
							&& ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.FLAME_PAINT_HELD) != null,
					0, 2, FlammeusMovesetScene::learnScene));
		// The panel with Vitric Combustion active: the sear, the seed, Cautery and the Updraft.
		shots.add(shot("flammeus-hud", false, STAND, AHEAD, MovesetTuningClient.Input.NONE,
				mc -> MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.FLAMMEUS, MovesetSlot.LIGHT)
						&& MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.FLAMMEUS, MovesetSlot.GUARD)
						&& MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.FLAMMEUS, MovesetSlot.MOVE),
				2, 1, FlammeusMovesetScene::learnScene));
		// The Reliquary's Flammeus drawer: the moveset row's three sockets, and the active family's tooltip.
		shots.add(reliquary("flammeus-reliquary-light-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.FLAMMEUS, MovesetSlot.LIGHT, EnumBloodTemper.FLAMMEUS)));
		shots.add(reliquary("flammeus-reliquary-move-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.FLAMMEUS, MovesetSlot.MOVE, EnumBloodTemper.FLAMMEUS)));
		shots.add(reliquary("flammeus-reliquary-guard-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.FLAMMEUS, MovesetSlot.GUARD, EnumBloodTemper.FLAMMEUS)));
		shots.add(reliquary("flammeus-reliquary-vitric-tooltip", MovesetTuningClient.Target.known(VITRIC)));
		return List.copyOf(shots);
	}

	private static MovesetTuningClient.Shot shot(String name, boolean third, Vec3 stand, Vec3 aim, MovesetTuningClient.Input input,
			java.util.function.Predicate<Minecraft> ready, int delay, int stills,
			java.util.function.BiConsumer<ServerLevel, ServerPlayer> scene) {
		return new MovesetTuningClient.Shot(name, VITRIC, StaffGrip.WEAPON, third, stand, aim, input, ready, delay, stills, scene);
	}

	private static MovesetTuningClient.Shot reliquary(String name, MovesetTuningClient.Target target) {
		return new MovesetTuningClient.Shot(name, VITRIC, StaffGrip.WEAPON, false, STAND, RELIQUARY.add(0.5, 0.5, 0.5),
				MovesetTuningClient.Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12),
				0, 1, FlammeusMovesetScene::reliquaryScene, target);
	}

	private static String view(boolean third) {
		return third ? "-third-person" : "";
	}

	// ── Scenes, on the server ──

	private static void learnScene(ServerLevel level, ServerPlayer player) {
		step = 0;
		MovesetTuningClient.learnAll(player, LEARNED);
		// The selection resolves only to an equipped memory, and the school answers only through the selection.
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		if (!equipped.contains(VITRIC)) equipped.add(VITRIC);
		known.setEquippedManipNames(equipped);
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// A blaze's shot or a scald a shot ago would still burn in this one, an Updraft or a blast a shot ago still cools.
		player.clearFire();
		UpdraftMove.logout(player);
		UpdraftMove.clearClient();
		VitricSeeds.logout(player);
	}

	/** Three still husks in a file down the look, and one a block off the line that the sear leaves alone. */
	private static void fileScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		// The first-person sear a moment ago is still inside the tap's cooldown.
		StrandService.forgetTaps(player);
		mobs(level, new Vec3(0.5, 0, 4.5), new Vec3(0.5, 0, 7.0), new Vec3(0.5, 0, 9.5), new Vec3(2.5, 0, 7.0));
	}

	/** A still blaze ahead, whose shot the scene looses once the guard is up. */
	private static void blazeScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		Blaze blaze = EntityType.BLAZE.create(level);
		if (blaze == null) return;
		Vec3 at = MovesetTuningClient.at(new Vec3(0.5, 0, 9.5));
		blaze.moveTo(at.x, at.y, at.z, 180.0F, 0.0F);
		blaze.setNoAi(true);
		blaze.setPersistenceRequired();
		level.addFreshEntity(blaze);
		MovesetTuningClient.sceneMobs(blaze.getId());
	}

	/** A husk where the slug stops and one behind it in the splash's fan. */
	private static void ventScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(0.5, 0, 5.5), new Vec3(1.2, 0, 7.5));
	}

	/** Two husks by the take-off, on the far side from the side camera. */
	private static void launchScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(1.8, 0, 1.2), new Vec3(1.1, 0, 2.6));
	}

	/** Husks inside the throw's three blocks, round the feet, none between the caster and the side camera. */
	private static void throwScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(2.4, 0, 0.5), new Vec3(1.4, 0, 2.4), new Vec3(-0.6, 0, 2.6));
	}

	/** Husks under where the hang holds and the slam lands. */
	private static void hangScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(1.7, 0, 0.5), new Vec3(-0.7, 0, 1.4), new Vec3(0.5, 0, -0.9));
	}

	/** The hang's husks, with every Flammeus memory's cooldown run out: the shot a moment ago spent the jet. */
	private static void freshHangScene(ServerLevel level, ServerPlayer player) {
		hangScene(level, player);
		for (String id : LEARNED) {
			var memory = com.vincenthuto.hemomancy.common.init.ManipulationInit.getByName(id);
			if (memory != null) memory.capCooldown(player, 0);
		}
	}

	/** A cluster of husks round where the seed sits on the floor. */
	private static void seedScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(-0.7, 0, 7.4), new Vec3(1.8, 0, 8.6), new Vec3(0.3, 0, 9.8));
	}

	/** Husks well off the seed, so the annealed seed waits on its fuse instead of blowing at once. */
	private static void annealScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		mobs(level, new Vec3(-3.5, 0, 11.0), new Vec3(4.0, 0, 11.5));
	}

	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		learnScene(level, player);
		// Facing the spawn, as a player standing there would have set it.
		level.setBlock(BlockPos.containing(MovesetTuningClient.at(RELIQUARY)), BlockInit.mnemonic_reliquary.get().defaultBlockState()
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
	}

	private static void mobs(ServerLevel level, Vec3... offsets) {
		int[] ids = new int[offsets.length];
		int n = 0;
		for (Vec3 offset : offsets) {
			Husk husk = MovesetTuningClient.husk(level, offset, true);
			if (husk != null) ids[n++] = husk.getId();
		}
		MovesetTuningClient.sceneMobs(java.util.Arrays.copyOf(ids, n));
	}

	// ── What a shot waits on, and the one step it takes on the way ──

	/** The raised guard's heat as its cue carries it, or -1 when no Cautery cue is live. */
	private static int heat(Minecraft mc) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.CAUTERY_GUARD);
		return cue == null ? -1 : CauteryRules.heatOf(cue.count());
	}

	/** Banks {@code heat} on the raised guard once, and holds until the guard's cue shows it (an upkeep re-sends it). */
	private static boolean banked(Minecraft mc, int heat) {
		if (heat(mc) < 0) return false;
		if (once(1)) server(mc, player -> CauteryGuard.setHeat(player, heat));
		return heat(mc) >= heat;
	}

	/** Looses the blaze's shot at the raised guard once, and holds until the drink is drawn. */
	private static boolean drunk(Minecraft mc) {
		if (!MovesetTuningClient.guardUp(mc, 8) || heat(mc) < 0) return false;
		if (once(1)) server(mc, FlammeusMovesetScene::loose);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.CAUTERY_DRINK);
	}

	/** Banks eight heat, lets the guard go once the cue shows it, and holds until the vent is drawn. */
	private static boolean vented(Minecraft mc) {
		if (step < 2 && !(MovesetTuningClient.guardUp(mc, 6) && banked(mc, 8))) return false;
		if (once(2)) KeyMapping.set(mc.options.keyUse.getKey(), false);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.CAUTERY_VENT);
	}

	/** The Updraft's launch cue for the form whose count is {@code count} is live on the player. */
	private static boolean launched(Minecraft mc, int count) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UPDRAFT_LAUNCH);
		return cue != null && cue.count() == count;
	}

	/**
	 * The Updraft's launch cue for the form whose count is {@code count} is live and the body is rising. A press that lit
	 * nothing in {@link #RETRY_TICKS} (the tap is down a single tick, and the pose's teleport can leave the body a tick
	 * off its footing) is pressed again once, and said so.
	 */
	private static boolean rising(Minecraft mc, int count) {
		if (launched(mc, count) && mc.player.getDeltaMovement().y > 0.2D) return true;
		long now = mc.level.getGameTime();
		if (once(1)) clicked = now;
		if (step == 1 && now - clicked >= RETRY_TICKS && mc.player.onGround()) {
			Optional<KeyMapping> move = moveKey(mc);
			if (move.isPresent() && once(2)) {
				Hemomancy.LOGGER.warn("MOVESET_REVIEW the Updraft press lit nothing in {} ticks; pressing again", RETRY_TICKS);
				KeyMapping.click(move.get().getKey());
				KeyMapping.set(move.get().getKey(), true);
			}
		} else if (step == 2 && once(3)) {
			moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
		}
		return false;
	}

	/** Crouched (the input's own wait), presses the movement key once and lets it up, and holds until the throw shows. */
	private static boolean expelled(Minecraft mc) {
		Optional<KeyMapping> move = moveKey(mc);
		if (move.isEmpty()) return false;
		if (once(1)) {
			KeyMapping.click(move.get().getKey());
			KeyMapping.set(move.get().getKey(), true);
			return false;
		}
		if (once(2)) KeyMapping.set(move.get().getKey(), false);
		return launched(mc, 3);
	}

	/**
	 * The hang has banked {@code stoke} and its last pulse's cue has run {@code ticks}, and the body is not yet plunging.
	 * Each pulse re-sends the cue, so its age never passes the pulse's ten ticks.
	 */
	private static boolean hanging(Minecraft mc, int stoke, int ticks) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UPDRAFT_HANG);
		if (cue == null || UpdraftVisualRules.plunging(cue.count()) || UpdraftVisualRules.hangStoke(cue.count()) < stoke) return false;
		double time = com.vincenthuto.hemomancy.client.render.AnimationTime.gameTime(mc.level, 0.0D);
		return ManipulationVisualRenderer.liveCueAge(mc.player.getId(), ManipulationVisuals.Form.UPDRAFT_HANG, time) >= ticks;
	}

	/** Lets the movement key go once the hang has banked two stoke, and holds until the slam is drawn. */
	private static boolean slammed(Minecraft mc) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UPDRAFT_HANG);
		if (step < 1 && (cue == null || UpdraftVisualRules.hangStoke(cue.count()) < 2)) return false;
		if (once(1)) moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.UPDRAFT_SLAM);
	}

	/** Lets the movement key go once the hang has banked two stoke, and holds for the first tick of the fall, before it lands. */
	private static boolean plunging(Minecraft mc) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UPDRAFT_HANG);
		if (step < 1 && (cue == null || UpdraftVisualRules.hangStoke(cue.count()) < 2)) return false;
		if (once(1)) {
			moveKey(mc).ifPresent(key -> KeyMapping.set(key.getKey(), false));
			clicked = mc.level.getGameTime();
			return false;
		}
		return !mc.player.onGround() && mc.player.getDeltaMovement().y < -0.2D;
	}

	/** {@code ready}, and once it holds the first-person view tips down onto the caster's own feet and waits a tick. */
	private static java.util.function.Predicate<Minecraft> lookingDown(java.util.function.Predicate<Minecraft> ready) {
		return mc -> {
			if (step < 9 && !ready.test(mc)) return false;
			if (step < 9) {
				step = 9;
				mc.player.setXRot(70.0F);
				return false;
			}
			mc.player.setXRot(70.0F);
			return true;
		};
	}

	/** The held seed's cue is live on the player. */
	private static boolean seeded(Minecraft mc) {
		return ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.VITRIC_SEED) != null;
	}

	/**
	 * At two pulses, clicks the accent once, lets the hold go once the seed is annealed, and holds until it shows. A
	 * click that has not annealed it after {@link #ACCENT_GRACE} ticks is reported and the accent is run on the server,
	 * so the annealed seed is still seen.
	 */
	private static boolean annealed(Minecraft mc) {
		boolean shown = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.VITRIC_SEED_ANNEALED) != null;
		if (step < 1 && !(MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 22) && seeded(mc))) return false;
		if (once(1)) {
			clicked = mc.level.getGameTime();
			clearMissTime(mc);
			KeyMapping.click(mc.options.keyAttack.getKey());
			KeyMapping.set(mc.options.keyAttack.getKey(), true);
			return false;
		}
		if (once(2)) KeyMapping.set(mc.options.keyAttack.getKey(), false);
		if (!shown && step == 2 && mc.level.getGameTime() - clicked >= ACCENT_GRACE) {
			step = 3;
			Hemomancy.LOGGER.warn("MOVESET_REVIEW flammeus-seed-annealed: the accent click did not anneal the seed; annealing it on the server");
			server(mc, SculptingSessions::accent);
		}
		if (shown && step < 4) {
			step = 4;
			KeyMapping.set(mc.options.keyUse.getKey(), false);
			Hemomancy.LOGGER.info("MOVESET_REVIEW flammeus-seed-annealed: annealed {} ticks after the click", mc.level.getGameTime() - clicked);
		}
		return shown && step >= 4;
	}

	/** At full charge lets the hold go once, and holds until the blast is drawn. */
	private static boolean blown(Minecraft mc) {
		if (step < 1 && !(MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, FULL_HOLD) && seeded(mc))) return false;
		if (once(1)) KeyMapping.set(mc.options.keyUse.getKey(), false);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.VITRIC_SEED_BURST);
	}

	/** Whether this shot has yet to take step {@code n}; true once, the first time it is asked. Steps run in order. */
	private static boolean once(int n) {
		if (step >= n) return false;
		step = n;
		return true;
	}

	/** Runs {@code action} for the player on the integrated server. */
	private static void server(Minecraft mc, Consumer<ServerPlayer> action) {
		var server = mc.getSingleplayerServer();
		if (server == null) return;
		UUID uuid = mc.player.getUUID();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(uuid);
			if (player != null) action.accept(player);
		});
	}

	/** The scene's blaze looses one small fireball straight at the player's chest. */
	private static void loose(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		Blaze blaze = level.getEntitiesOfClass(Blaze.class, player.getBoundingBox().inflate(20.0D)).stream().findFirst().orElse(null);
		if (blaze == null) return;
		Vec3 from = blaze.getEyePosition();
		Vec3 to = player.position().add(0, player.getBbHeight() * 0.6D, 0);
		Vec3 path = to.subtract(from).normalize();
		SmallFireball ball = new SmallFireball(EntityType.SMALL_FIREBALL, level);
		ball.setOwner(blaze);
		ball.setPos(from.x + path.x, from.y + path.y, from.z + path.z);
		ball.setDeltaMovement(path.scale(0.9D));
		level.addFreshEntity(ball);
	}

	private static Optional<KeyMapping> moveKey(Minecraft mc) {
		for (KeyMapping key : mc.options.keyMappings) if (MOVE_KEY.equals(key.getName())) return Optional.of(key);
		return Optional.empty();
	}

	/** A background window keeps vanilla's miss time high, which would swallow the accent's click. */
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
