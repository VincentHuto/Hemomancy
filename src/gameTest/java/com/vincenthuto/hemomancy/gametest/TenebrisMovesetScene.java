package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.client.player.TenebrisMovesetPoseState;
import com.vincenthuto.hemomancy.client.render.AnimationTime;
import com.vincenthuto.hemomancy.client.render.world.ManipulationVisualRenderer;
import com.vincenthuto.hemomancy.client.screen.tile.functional.MnemonicReliquaryScreen;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.VascularSystemEvents;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationReactiveEvents;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.EclipseDomeSculpting;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.ShadeStepMove;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisShade;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilyRules;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.UmbralRendFamilySculpting;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.VeilSlipRules;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Tenebris's scene in the moveset tuning client (blood moveset, stage 3): the slip drawn, a husk's blow slipped through
 * the shed shade and the sheath re-forming, the shade step to a dark landing and its cross-up behind a husk, Umbral
 * Reversal on the back press, Gloam's tap ambushing in shade and its gathered whip, Blood Eclipse's cone, dome and flash,
 * the Rend's quick release, its seam on two husks, the Well's charge and the full Well, the accent lapsing a standing
 * well, the moveset panel in shade and in light, and the Reliquary's Tenebris drawer.
 *
 * <p>Tenebris reads the light, so the scene sets the hour: its dark shots stand at midnight (raw light 4 on the open arena,
 * shade by the one rule) with Night Vision on the player so the stills stay readable, and its lit shots at noon without
 * it; every dark shot waits until the client's own reading says shade. The last shot (the Reliquary) leaves the arena at
 * noon, as the tuning client staged it, for any scene after this one. Each shot holds the controls as a hand would and
 * waits on what the client draws; where a shot needs a step a plain input lacks (a blow taken, a release mid-hold, the
 * back press, an accent), its wait condition does that step once. {@code -PmovesetOnly=tenebris} runs only these.
 */
public final class TenebrisMovesetScene implements MovesetTuningScene {
	private static final String ECLIPSE = "blood_eclipse";
	private static final String REND = "umbral_rend";
	private static final String GLOAM = "gloam_laceration";
	/** Every Tenebris memory the moveset reads; each family's baseline ahead of its forms, so the forms open. */
	private static final List<String> LEARNED = List.of(GLOAM, "void_shroud", "umbral_step", "umbral_reversal", ECLIPSE, REND,
			"eclipse_well", "black_veil_covenant", "penumbral_drift");
	private static final String MOVE_KEY = "key.hemomancy.moveset_move.desc";
	private static final Vec3 STAND = new Vec3(0.5, 0, 0.5);
	/** A husk's chest three blocks ahead: the tap's mark and the slip's striker. */
	private static final Vec3 NEAR = new Vec3(0.5, 0, 3.5);
	private static final Vec3 NEAR_CHEST = NEAR.add(0, 1.2, 0);
	/** Down the arena along the floor: the step's look, which lands near its eight-block reach. */
	private static final Vec3 DOWN_THE_ARENA = new Vec3(0.5, 1.0, 10.5);
	/** Where the Rend's husks stand, and the one the seam's aim rests on first. */
	private static final Vec3 REND_LEFT = new Vec3(-0.6, 0, 6.5), REND_RIGHT = new Vec3(1.8, 0, 7.5);
	private static final Vec3 REND_AIM = REND_LEFT.add(0, 1.2, 0);
	/** Far enough out that the well's charge sits on open floor in both views. */
	private static final Vec3 WELL_FLOOR = new Vec3(0.5, 0.0, 9.0);
	/** The stage 3 Reliquary's place, as the tuning client opens it: two blocks ahead of the spawn. */
	private static final Vec3 RELIQUARY = new Vec3(0.0, 0, 2.0);
	/** Midnight and noon on the arena's frozen clock. */
	private static final long MIDNIGHT = 18000L, NOON = 6000L;
	/** Night Vision long enough to outlast every dark shot, kept from flickering out. */
	private static final int NIGHT_VISION_TICKS = 20 * 60 * 20;
	/** Held this long the Rend's hold is a full Well. */
	private static final int WELL_HOLD = UmbralRendFamilyRules.WELL_FULL + 2;
	/** A quick release lets go this many ticks into the hold, inside the quick window. */
	private static final int QUICK_HOLD = 2;
	/**
	 * The slip shots' side camera: across the caster's shoulders, a little toward the striker, from close off the left. Framed
	 * high, so the camera stand (four blocks along the look) stays above the floor.
	 */
	private static final Vec3 SLIP_FRAME = new Vec3(0.5, 1.6, 0.9);
	private static final double SLIP_CAMERA_SIDE = 2.6;
	/** The Reversal shot's side camera: across the middle of the line back from the spawn, from well off the left. */
	private static final Vec3 REVERSAL_FRAME = new Vec3(0.5, 1.2, -2.5);
	private static final double REVERSAL_CAMERA_SIDE = 8.0;
	/** Ticks after the slip the re-forming still is taken: past the slip's Veil, short of the recharge. */
	private static final int REFORMING_STILL = VeilSlipRules.VEILED_TICKS + 6;
	/** The blow the slip's husk lands. */
	private static final float BLOW = 4.0F;
	/** Ticks a click is given to take before the scene runs the accent on the server and says so. */
	private static final int ACCENT_GRACE = 10;
	private static final float VEIN_WHOLE = 100.0F;

	/** Which one-off step of the current shot has run; the shot's scene resets it. */
	private static volatile int step;
	/** The client tick of the current shot's last one-off step. */
	private static long clicked;

	@Override
	public String name() {
		return "tenebris";
	}

	@Override
	public List<MovesetTuningClient.Shot> shots() {
		List<MovesetTuningClient.Shot> shots = new ArrayList<>();
		// The guard: the slip drawn in shade, both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-slip-drawn" + view(third), ECLIPSE, third, STAND, NEAR_CHEST,
					MovesetTuningClient.Input.SNEAK_HOLD_USE, mc -> shaded(mc) && drawn(mc, VeilSlipRules.RAISE_TICKS + 2), 0, 1,
					TenebrisMovesetScene::slipScene));
		// A husk's blow slipped: the strips peeling, the cut open, the fray; both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-slip-struck" + view(third), ECLIPSE, third, STAND, NEAR_CHEST,
					MovesetTuningClient.Input.SNEAK_HOLD_USE, TenebrisMovesetScene::struck, 0, 3, TenebrisMovesetScene::slipScene));
		// The sheath re-forming over the struck side, once the slip's own Veil (which hides the body) has run out.
		shots.add(shot("tenebris-slip-reforming-third-person", ECLIPSE, true, STAND, NEAR_CHEST,
				MovesetTuningClient.Input.SNEAK_HOLD_USE, mc -> struck(mc) && slippedFor(mc, REFORMING_STILL), 0, 1,
				TenebrisMovesetScene::slipScene));
		// The movement: the shade step down the arena, the sink and run, the rise, the fray; both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-step" + view(third), ECLIPSE, third, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.MOVE_TAP,
					mc -> ManipulationVisualRenderer.showing(ManipulationVisuals.Form.SHADE_STEP), 0, 3, TenebrisMovesetScene::darkScene));
		// The cross-up: a husk on the line, the run splitting round it and the landing behind it.
		shots.add(shot("tenebris-step-cross-up-third-person", ECLIPSE, true, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.MOVE_TAP,
				mc -> ManipulationVisualRenderer.showing(ManipulationVisuals.Form.SHADE_STEP), 1, 2, TenebrisMovesetScene::crossUpScene));
		// The cross-up again, the side camera close on the passed husk the moment the step shows, for the run's split.
		shots.add(shot("tenebris-step-cross-up-split-third-person", ECLIPSE, true, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.NONE,
				TenebrisMovesetScene::steppedAtNight, 0, 3, (level, player) -> {
					crossUpScene(level, player);
					MovesetTuningClient.frame(new Vec3(0.5, 1.0, 4.5), 3.5);
				}));
		// The Living Claws (Tenebris's weapon form): the sneaking use draws the slip, the movement key is the shade step.
		shots.add(shot("tenebris-form-claws-guard-third-person", "conjure_claws", true, STAND, NEAR_CHEST,
				MovesetTuningClient.Input.SNEAK_HOLD_USE, mc -> nightSeen(mc) && shaded(mc) && drawn(mc, VeilSlipRules.RAISE_TICKS + 2), 0, 2,
				(level, player) -> {
					slipScene(level, player);
					MovesetTuningClient.form("conjure_claws");
				}));
		shots.add(shot("tenebris-form-claws-move-third-person", "conjure_claws", true, STAND, DOWN_THE_ARENA,
				MovesetTuningClient.Input.NONE, TenebrisMovesetScene::steppedAtNight, 0, 3, (level, player) -> {
					darkScene(level, player);
					MovesetTuningClient.form("conjure_claws");
				}));
		// The back press with a husk near: Umbral Reversal's own tear, in its form's look.
		shots.add(shot("tenebris-reversal-third-person", ECLIPSE, true, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
				TenebrisMovesetScene::reversed, 2, 2, TenebrisMovesetScene::reversalScene));
		// The light: Gloam's tap on a husk standing in shade, both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-tap-ambush" + view(third), ECLIPSE, third, STAND, NEAR_CHEST, MovesetTuningClient.Input.TAP,
					mc -> shaded(mc) && MovesetTuningClient.tapped(mc), third ? 2 : 3, 2, TenebrisMovesetScene::strikerScene));
		// Gloam's own family: the whip gathered on the hold.
		shots.add(shot("tenebris-gloam-whip-third-person", GLOAM, true, STAND, NEAR_CHEST, MovesetTuningClient.Input.HOLD_USE,
				mc -> shaded(mc) && MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 24), 0, 1, TenebrisMovesetScene::strikerScene));
		// Blood Eclipse: the cone on a quick release (both views), the dome held, the flash.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-eclipse-cone" + view(third), ECLIPSE, third, STAND, DOWN_THE_ARENA,
					MovesetTuningClient.Input.HOLD_USE, TenebrisMovesetScene::coned, 1, 2, TenebrisMovesetScene::eclipseScene));
		shots.add(shot("tenebris-eclipse-dome-third-person", ECLIPSE, true, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 40)
						&& ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UMBRAL_FIELD) != null,
				0, 1, TenebrisMovesetScene::eclipseScene));
		shots.add(shot("tenebris-eclipse-flash-third-person", ECLIPSE, true, STAND, DOWN_THE_ARENA, MovesetTuningClient.Input.HOLD_USE,
				TenebrisMovesetScene::flashed, 1, 2, TenebrisMovesetScene::eclipseScene));
		// The Rend: the quick release on two Obscured husks, both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-rend-quick" + view(third), REND, third, STAND, REND_AIM, MovesetTuningClient.Input.HOLD_USE,
					TenebrisMovesetScene::rent, 1, 2, TenebrisMovesetScene::rendScene));
		// The seam: the aim held on one husk, then turned onto the other, both stitched; both views.
		for (boolean third : new boolean[] { false, true })
			shots.add(shot("tenebris-rend-seam" + view(third), REND, third, STAND, REND_AIM, MovesetTuningClient.Input.HOLD_USE,
					TenebrisMovesetScene::seamedBoth, 2, 2, TenebrisMovesetScene::rendScene));
		// The Well: its charge at sixty ticks, then the full Well let go.
		shots.add(shot("tenebris-rend-well-charge-third-person", REND, true, STAND, WELL_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				mc -> MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 60)
						&& ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.WELL_CHARGE) != null,
				0, 1, TenebrisMovesetScene::rendScene));
		shots.add(shot("tenebris-rend-well-full-third-person", REND, true, STAND, WELL_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				TenebrisMovesetScene::welled, 4, 2, TenebrisMovesetScene::rendScene));
		// The accent on one's own standing well: it lapses.
		shots.add(shot("tenebris-rend-lapse-third-person", REND, true, STAND, WELL_FLOOR, MovesetTuningClient.Input.HOLD_USE,
				TenebrisMovesetScene::lapsed, 1, 2, TenebrisMovesetScene::wellScene));
		// The panel with Blood Eclipse active: in shade the light, guard and step lit; in light the guard and step plain.
		shots.add(shot("tenebris-hud-shade", ECLIPSE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
				mc -> shaded(mc) && MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.TENEBRIS, MovesetSlot.LIGHT)
						&& MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.TENEBRIS, MovesetSlot.GUARD)
						&& MovesetTuningClient.schoolAnswers(mc, EnumBloodTemper.TENEBRIS, MovesetSlot.MOVE),
				2, 1, TenebrisMovesetScene::darkScene));
		shots.add(shot("tenebris-hud-light", ECLIPSE, false, STAND, NEAR_CHEST, MovesetTuningClient.Input.NONE,
				mc -> !shaded(mc) && MovesetTuningClient.waited(10), 2, 1, TenebrisMovesetScene::litScene));
		// The Reliquary's Tenebris drawer: the moveset row's three sockets, and the Rend's family hovered.
		shots.add(reliquary("tenebris-reliquary-light-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.TENEBRIS, MovesetSlot.LIGHT, EnumBloodTemper.TENEBRIS)));
		shots.add(reliquary("tenebris-reliquary-guard-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.TENEBRIS, MovesetSlot.GUARD, EnumBloodTemper.TENEBRIS)));
		shots.add(reliquary("tenebris-reliquary-move-socket",
				MovesetTuningClient.Target.socket(EnumBloodTemper.TENEBRIS, MovesetSlot.MOVE, EnumBloodTemper.TENEBRIS)));
		shots.add(reliquary("tenebris-reliquary-rend-tooltip", MovesetTuningClient.Target.known(REND)));
		return List.copyOf(shots);
	}

	private static MovesetTuningClient.Shot shot(String name, String family, boolean third, Vec3 stand, Vec3 aim,
			MovesetTuningClient.Input input, Predicate<Minecraft> ready, int delay, int stills,
			BiConsumer<ServerLevel, ServerPlayer> scene) {
		return new MovesetTuningClient.Shot(name, family, StaffGrip.WEAPON, third, stand, aim, input, ready, delay, stills, scene);
	}

	private static MovesetTuningClient.Shot reliquary(String name, MovesetTuningClient.Target target) {
		return new MovesetTuningClient.Shot(name, ECLIPSE, StaffGrip.WEAPON, false, STAND, RELIQUARY.add(0.5, 0.5, 0.5),
				MovesetTuningClient.Input.RELIQUARY, mc -> mc.screen instanceof MnemonicReliquaryScreen && MovesetTuningClient.waited(12),
				0, 1, TenebrisMovesetScene::reliquaryScene, target);
	}

	private static String view(boolean third) {
		return third ? "-third-person" : "";
	}

	// ── Scenes, on the server ──

	private static void learnScene(ServerPlayer player) {
		step = 0;
		MovesetTuningClient.learnAll(player, LEARNED);
		// The selection resolves only to an equipped memory, and the school answers only through the selection.
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		List<String> equipped = new ArrayList<>(known.getEquippedManipNames());
		for (String family : List.of(ECLIPSE, REND, GLOAM)) if (!equipped.contains(family)) equipped.add(family);
		known.setEquippedManipNames(equipped);
		// The holds strain the veins shot after shot; a dead section refuses every later cast.
		var vascular = HemoCapabilityAccess.getVascularSystem(player);
		Map<EnumVeinSections, Float> whole = vascular.getVascularSystem();
		for (EnumVeinSections section : EnumVeinSections.values()) whole.put(section, VEIN_WHOLE);
		vascular.setVascularSystem(whole);
		VascularSystemEvents.syncVascular(player, vascular);
		// The last shot's slip, step, dome, Rend and Well would still be spent or resting in this one.
		VeilSlip.logout(player);
		ShadeStepMove.logout(player);
		EclipseDomeSculpting.logout(player);
		UmbralRendFamilySculpting.logout(player);
		StrandService.forgetTaps(player);
		for (String id : List.of(ECLIPSE, REND, "eclipse_well", "umbral_reversal", "umbral_step")) {
			BloodManipulation memory = ManipulationInit.getByName(id);
			if (memory != null) memory.capCooldown(player, 0L);
		}
	}

	/** Midnight on the open arena, Night Vision on the player so the stills stay readable. */
	private static void darkScene(ServerLevel level, ServerPlayer player) {
		learnScene(player);
		level.setDayTime(MIDNIGHT);
		player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, false, false, false));
	}

	/** Noon, as the tuning client staged it, and no Night Vision. */
	private static void litScene(ServerLevel level, ServerPlayer player) {
		learnScene(player);
		level.setDayTime(NOON);
		player.removeEffect(MobEffects.NIGHT_VISION);
	}

	/** In shade, one still husk close ahead: the slip's striker and the tap's mark. */
	private static void strikerScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, NEAR);
	}

	/** The striker's scene, the side camera close on the caster's flank so the sheath and the shed shade fill the still. */
	private static void slipScene(ServerLevel level, ServerPlayer player) {
		strikerScene(level, player);
		MovesetTuningClient.frame(SLIP_FRAME, SLIP_CAMERA_SIDE);
	}

	/** In shade, a husk on the step's line, so the step crosses up behind it. */
	private static void crossUpScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, new Vec3(0.5, 0, 4.5));
	}

	/** In shade, a husk within Reversal's four blocks, beside the caster rather than between them and the camera. */
	private static void reversalScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, new Vec3(1.8, 0, 2.6));
		// Framed wide across the line back, so the landing behind the caster is in the still with the tear.
		MovesetTuningClient.frame(REVERSAL_FRAME, REVERSAL_CAMERA_SIDE);
	}

	/** In shade, husks down the arena inside the cone and the dome's reach. */
	private static void eclipseScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, new Vec3(-1.5, 0, 3.0), new Vec3(2.2, 0, 4.0), new Vec3(0.5, 0, 9.0));
	}

	/** In shade, two husks ahead already Obscured: the Rend's to spend, the seam's to stitch. */
	private static void rendScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, REND_LEFT, REND_RIGHT);
		for (Husk husk : level.getEntitiesOfClass(Husk.class, new AABB(MovesetTuningClient.at(REND_LEFT), MovesetTuningClient.at(REND_RIGHT))
				.inflate(2.0D))) {
			SchoolStates.apply(player, husk, SchoolState.OBSCURED, 600);
		}
	}

	/** In shade, the player's own well already standing where the aim rests, and husks round it. */
	private static void wellScene(ServerLevel level, ServerPlayer player) {
		darkScene(level, player);
		mobs(level, new Vec3(-1.0, 0, 8.0), new Vec3(2.0, 0, 9.5));
		ManipulationReactiveEvents.createEclipseWell(level, MovesetTuningClient.at(WELL_FLOOR), 4.0D, 400, player.getUUID());
	}

	private static void reliquaryScene(ServerLevel level, ServerPlayer player) {
		litScene(level, player);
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

	/**
	 * The client has the night the scene set: the server sends the hour once a second, so a shot taken straight after a
	 * lit scene would otherwise be drawn in daylight while the server already plays it in the dark.
	 */
	private static boolean nightSeen(Minecraft mc) {
		long hour = mc.level.getDayTime() % 24000L;
		return hour > 13000L && hour < 23000L;
	}

	/** Once the client has the night, presses the movement key once and lets it up; holds until the step shows. */
	private static boolean steppedAtNight(Minecraft mc) {
		if (!nightSeen(mc) || !shaded(mc)) return false;
		Optional<KeyMapping> move = moveKey(mc);
		if (move.isEmpty()) return false;
		if (once(1)) {
			KeyMapping.click(move.get().getKey());
			KeyMapping.set(move.get().getKey(), true);
			return false;
		}
		if (once(2)) KeyMapping.set(move.get().getKey(), false);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.SHADE_STEP);
	}

	/** The client's own reading puts the player's feet in shade. */
	private static boolean shaded(Minecraft mc) {
		return TenebrisShade.dark(mc.level, mc.player.blockPosition());
	}

	/** The slip's drawn cue is live on the player and its sheath has had {@code ticks} to close. */
	private static boolean drawn(Minecraft mc, int ticks) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.VEIL_SLIP);
		if (cue == null || cue.count() != VeilSlipRules.CUE_DRAWN) return false;
		double now = AnimationTime.gameTime(mc.level, 0.0D);
		return TenebrisMovesetPoseState.sinceSlip(mc.player.getId(), VeilSlipRules.CUE_DRAWN, now) >= ticks;
	}

	/** The slip's cue shows a blow slipped. */
	private static boolean slipped(Minecraft mc) {
		ManipulationVisualPacket cue = ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.VEIL_SLIP);
		return cue != null && cue.count() == VeilSlipRules.CUE_SLIPPED;
	}

	/** The blow was slipped {@code ticks} ago or more. */
	private static boolean slippedFor(Minecraft mc, int ticks) {
		double now = AnimationTime.gameTime(mc.level, 0.0D);
		return TenebrisMovesetPoseState.sinceSlip(mc.player.getId(), VeilSlipRules.CUE_SLIPPED, now) >= ticks;
	}

	/** With the slip drawn, the scene's husk swings and lands one blow on the player once; holds until the slip shows it. */
	private static boolean struck(Minecraft mc) {
		if (step < 1 && !(shaded(mc) && drawn(mc, VeilSlipRules.RAISE_TICKS + 2))) return false;
		if (once(1)) server(mc, TenebrisMovesetScene::strike);
		return slipped(mc);
	}

	/** Holds the back key and presses the movement key once, lets both go, and holds until Reversal's arrival shows. */
	private static boolean reversed(Minecraft mc) {
		if (!shaded(mc)) return false;
		if (once(1)) {
			KeyMapping.set(mc.options.keyDown.getKey(), true);
			clicked = mc.level.getGameTime();
			return false;
		}
		Optional<KeyMapping> move = moveKey(mc);
		if (move.isEmpty()) return false;
		// The back key two ticks down, so the press carries it.
		if (step == 1 && mc.level.getGameTime() - clicked >= 2 && once(2)) {
			KeyMapping.click(move.get().getKey());
			KeyMapping.set(move.get().getKey(), true);
			return false;
		}
		boolean arrived = ManipulationVisualRenderer.showing(ManipulationVisuals.Form.UMBRA_ARRIVAL);
		if (step == 2 && (arrived || mc.level.getGameTime() - clicked >= 20) && once(3)) {
			KeyMapping.set(move.get().getKey(), false);
			KeyMapping.set(mc.options.keyDown.getKey(), false);
			if (!arrived) Hemomancy.LOGGER.warn("MOVESET_REVIEW tenebris-reversal: the back press showed no Reversal in 20 ticks");
		}
		return arrived;
	}

	/** Lets the heavy go inside the quick window once, and holds until Blood Eclipse's cone has set its cooldown. */
	private static boolean coned(Minecraft mc) {
		if (step < 1 && !(shaded(mc) && MovesetHolds.holding(mc.player) && mc.player.getTicksUsingItem() >= QUICK_HOLD)) return false;
		if (once(1)) KeyMapping.set(mc.options.keyUse.getKey(), false);
		BloodManipulation eclipse = ManipulationInit.getByName(ECLIPSE);
		return eclipse != null && eclipse.getRemainingCooldownTicks(mc.player) > 0;
	}

	/** With the dome grown for forty ticks, clicks the accent once, and holds until the flash is drawn. */
	private static boolean flashed(Minecraft mc) {
		if (step < 1 && !(MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 40)
				&& ManipulationVisualRenderer.liveCue(mc.player.getId(), ManipulationVisuals.Form.UMBRAL_FIELD) != null)) return false;
		return accent(mc, "tenebris-eclipse-flash", ManipulationVisualRenderer.showing(ManipulationVisuals.Form.STRAND_ACCENT));
	}

	/** Lets the Rend go inside the quick window once, and holds until its rend is drawn on the Obscured husks. */
	private static boolean rent(Minecraft mc) {
		if (step < 1 && !(shaded(mc) && MovesetHolds.holding(mc.player) && mc.player.getTicksUsingItem() >= QUICK_HOLD)) return false;
		if (once(1)) KeyMapping.set(mc.options.keyUse.getKey(), false);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.UMBRAL_REND);
	}

	/** How many of the scene's husks carry a seam's stitch now. */
	private static int seamed(Minecraft mc) {
		int seamed = 0;
		for (Husk husk : mc.level.getEntitiesOfClass(Husk.class, mc.player.getBoundingBox().inflate(16.0D))) {
			if (ManipulationVisualRenderer.liveCue(husk.getId(), ManipulationVisuals.Form.UMBRAL_REND) != null) seamed++;
		}
		return seamed;
	}

	/** Once the first husk is stitched, turns the aim onto the second once, and holds until both carry a stitch. */
	private static boolean seamedBoth(Minecraft mc) {
		if (!MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, QUICK_HOLD)) return false;
		if (seamed(mc) >= 1 && once(1)) look(mc, REND_RIGHT.add(0, 1.2, 0));
		return seamed(mc) >= 2;
	}

	/** Turns the player's own look onto {@code offset} (from the arena); the client sends it on with its next move. */
	private static void look(Minecraft mc, Vec3 offset) {
		Vec3 eye = mc.player.getEyePosition();
		Vec3 target = MovesetTuningClient.at(offset);
		double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
		float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
		mc.player.setYRot(yaw);
		mc.player.setXRot(pitch);
		mc.player.setYHeadRot(yaw);
	}

	/** Holds the Rend to a full Well, lets go once, and holds until the Well is drawn. */
	private static boolean welled(Minecraft mc) {
		if (step < 1 && !MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, WELL_HOLD)) return false;
		if (once(1)) KeyMapping.set(mc.options.keyUse.getKey(), false);
		return ManipulationVisualRenderer.showing(ManipulationVisuals.Form.WELL);
	}

	/** With the Rend held and the player's own well standing, clicks the accent once, and holds until the well has gone. */
	private static boolean lapsed(Minecraft mc) {
		if (step < 1 && !(MovesetTuningClient.holding(mc, MovesetSlot.HEAVY, 10) && ManipulationVisualRenderer.showing(ManipulationVisuals.Form.WELL)))
			return false;
		return accent(mc, "tenebris-rend-lapse", step >= 2 && !ManipulationVisualRenderer.showing(ManipulationVisuals.Form.WELL));
	}

	/**
	 * Clicks the attack button once (the accent of the held move), and returns {@code shown}. A click that has shown
	 * nothing after {@link #ACCENT_GRACE} ticks is reported and the accent is run on the server, so the still is taken.
	 */
	private static boolean accent(Minecraft mc, String shot, boolean shown) {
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
			Hemomancy.LOGGER.warn("MOVESET_REVIEW {}: the accent click showed nothing; running the accent on the server", shot);
			server(mc, SculptingSessions::accent);
		}
		return shown;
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

	/** The nearest scene husk swings and lands one blow on the player, as its own melee would. */
	private static void strike(ServerPlayer player) {
		ServerLevel level = player.serverLevel();
		Husk husk = level.getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(6.0D)).stream()
				.min(java.util.Comparator.comparingDouble(body -> body.distanceToSqr(player))).orElse(null);
		if (husk == null) return;
		husk.swing(InteractionHand.MAIN_HAND);
		player.invulnerableTime = 0;
		player.hurt(level.damageSources().mobAttack(husk), BLOW);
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
