package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Animus's looks ({@code docs/looks/animus.md}) on a smooth stone pad: the cloud family and its carrier and ground mark,
 * the condensed cloud, the bindings and the heave, Vital Effusion over farmland, the shots and the halo, the tide and the
 * slab, the avatar's five stages, the aneurysm, the coronation, the Pressure rupture, the reaction, Crimson Tithe and a
 * Will's casts. The plain kit under Animus (5.16) is fired by {@link LooksPlainScene}'s plain-kit looks, whose Animus
 * stills land in this school's folder.
 */
public final class LooksAnimusScene implements LooksClientReview.Scene {
	private static final String TICKER = "looks.animus";

	@Override
	public String school() {
		return "animus";
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1, 5.2, 5.4 The cloud: its carrier thrown, unfolding, formed, held over two husks and raining on them.
				look("5.1", "blood_cloud").also("5.2", "5.4").select("blood_cloud").scene(LooksAnimusScene::cloudHusks)
						.aim(0.5, 0.0, 6.5).focus(0.5, 2.5, 6.0).rise(1.0).input(Inputs.rCast())
						.at("carrier", 2).when("unfold", run -> run.cue(Form.CLOUD, 1)).when("form", run -> run.cue(Form.CLOUD, 6))
						.when("ground", run -> run.cue(Form.CLOUD, 12)).when("hold", run -> run.cue(Form.CLOUD, 40))
						.when("rain", run -> run.cue(Form.CLOUD, 70)).limit(120),
				look("5.1", "expansive_blood_cloud").select("expansive_blood_cloud").scene(LooksAnimusScene::cloudHusks)
						.aim(0.5, 0.0, 6.5).focus(0.5, 2.5, 6.0).rise(1.0).input(Inputs.rCast())
						.when("hold", run -> run.cue(Form.CLOUD, 30)).limit(90),
				look("5.1", "pursuing_blood_cloud").select("pursuing_blood_cloud").scene(LooksAnimusScene::pursued)
						.aim(0.5, 0.0, 5.5).focus(0.5, 2.5, 7.0).rise(1.0).input(Inputs.rCast())
						.when("chase", run -> run.cue(Form.CLOUD, 40)).limit(100),
				// 5.3 The Tempest: held, its strike every 20 ticks (the lash and the grip), and its end at 160.
				look("5.1", "sanguine_tempest").also("5.3").select("sanguine_tempest").scene(LooksAnimusScene::cloudHusks)
						.aim(0.5, 0.0, 6.5).focus(0.5, 2.5, 6.0).rise(1.0).input(Inputs.rCast())
						.when("hold", run -> run.cue(Form.CLOUD, 10)).when("lash", run -> run.cue(Form.CLOUD, 21))
						.when("grip", run -> run.cue(Form.CLOUD, 23)).at("end", 158).limit(220),
				// 5.5 The condensed cloud: the Blood Cloud family's heavy, formed, fed, swollen (Expansive) and let rain out.
				look("5.5", "blood_cloud-condense").moveset("blood_cloud").variant("blood_cloud", "expansive_blood_cloud")
						.scene(LooksAnimusScene::cloudHusks).aim(0.5, 0.0, 4.5).focus(0.5, 3.0, 5.0).rise(1.0)
						.input(Inputs.heavy(70))
						.when("form", run -> condensed(run, 3)).when("fed", run -> condensed(run, 36))
						.when("swell", run -> run.sees(CloudEntityBlood.class, c -> c.condensed() && c.radius() >= 3.8D) || run.tick() >= 62)
						.when("rainout", run -> run.released(6)).limit(110),
				// 5.6 Blood Binding and its variants.
				look("5.6", "blood_binding").select("blood_binding").scene(LooksAnimusScene::oneHusk)
						.aim(0.5, 1.0, 6.5).camera(90).input(Inputs.rCast())
						.at("ground", 4).at("coil", 12).at("hold", 40).at("retract", 126).limit(140),
				look("5.6", "lingering_blood_binding").select("lingering_blood_binding").scene(LooksAnimusScene::oneHusk)
						.aim(0.5, 1.0, 6.5).camera(90).input(Inputs.rCast()).at("set", 20).limit(30),
				look("5.6", "chain_blood_binding").select("chain_blood_binding").scene(LooksAnimusScene::chain)
						.aim(0.5, 1.0, 5.5).camera(90).focus(1.5, 1.0, 6.0).input(Inputs.rCast()).at("hold", 24).limit(34),
				look("5.6", "blood_lattice").select("blood_lattice").scene(LooksAnimusScene::lattice)
						.aim(0.5, 1.0, 6.5).focus(0.5, 1.0, 6.5).input(Inputs.rCast()).at("hold", 24).limit(34),
				// 5.7 Vital Effusion: the R cast over farmland, and held Projection on a crop from the open grip.
				look("5.7", "vital_effusion").select("vital_effusion").scene(LooksAnimusScene::farmland)
						.aim(0.5, 0.0, 4.5).focus(0.5, 0.5, 4.5).input(Inputs.rCast())
						.at("soak", 2).at("climb", 8).at("feed", 16).limit(30),
				look("5.7", "vital_effusion-held").learn("vital_effusion").grip(StaffGrip.OPEN).scene(LooksAnimusScene::farmland)
						.aim(0.5, 0.2, 4.5).focus(0.5, 0.5, 4.5).input(Inputs.project(-1))
						.at("held", 25).limit(40),
				// 5.8 The shots: Blood Shot, Guided, and the charged Hematic Mortar.
				look("5.8", "blood_shot").select("blood_shot").scene(LooksAnimusScene::farHusk)
						.aim(0.5, 1.2, 12.5).camera(90).input(Inputs.rCast())
						.at("flight", 1).at("splash", 5).limit(20),
				look("5.8", "guided_blood_shot").select("guided_blood_shot").scene(LooksAnimusScene::farHusk)
						.aim(0.5, 1.2, 12.5).camera(90).input(Inputs.rCast()).at("flight", 2).limit(20),
				look("5.8", "hematic_mortar").select("hematic_mortar").scene(LooksAnimusScene::farHusk)
						.aim(0.5, 1.6, 12.5).camera(90).input(Inputs.rHold(42))
						.at("charge", 20).at("full", 40).when("flight", run -> run.released(3))
						.when("splash", run -> run.cue(Form.BLOOD_SPLASH, 2) || run.released(20)).limit(80),
				// 5.9 The halo: orbiting, and a shot loosed at a husk.
				look("5.9", "sanguine_halo").select("sanguine_halo").scene(LooksAnimusScene::oneHusk)
						.aim(0.5, 1.2, 6.5).focus(0.5, 1.4, 1.5).camera(60).input(Inputs.rCast())
						.at("orbit", 8).at("loose", 13).limit(30),
				// 5.10 The heave: three chain-bound husks reeled and snapped; a heavy ravager tugged.
				look("5.10", "blood_binding-heave").moveset("blood_binding").variant("blood_binding", "chain_blood_binding")
						.scene(LooksAnimusScene::heaveHusks).aim(0.5, 1.0, 5.0).camera(90).focus(0.5, 1.0, 3.0)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(40)))
						.when("tear", run -> run.cue(Form.BINDING_HEAVE, 1)).when("reel", run -> run.cue(Form.BINDING_HEAVE, 5))
						.when("snap", run -> run.cue(Form.BINDING_HEAVE, 12)).limit(90),
				look("5.10", "blood_binding-heave-tug").moveset("blood_binding").scene(LooksAnimusScene::heavy)
						.aim(0.5, 1.4, 5.0).camera(90).focus(0.5, 1.0, 3.0)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(40)))
						.when("tug", run -> run.cue(Form.BINDING_HEAVE, 2)).limit(90),
				// 5.11 The tide: gathered to stage 1 and 3 by the hold, rolled by itself, carrying two husks, breaking.
				look("5.11", "hematic_tide").moveset("hematic_tide").scene(LooksAnimusScene::tideHusks).aim(0.5, -0.5, 3.0)
						.focus(0.5, 1.0, 6.0).camera(110).input(Inputs.heavy(-1))
						.when("gather-1", run -> tide(run, HematicTideEntity.Phase.GATHER, 1, 6))
						.when("gather-3", run -> tide(run, HematicTideEntity.Phase.GATHER, 3, 6))
						.when("roll", run -> tide(run, HematicTideEntity.Phase.ROLL, 0, 2))
						.when("carry", run -> run.sees(HematicTideEntity.class, t -> t.phase() == HematicTideEntity.Phase.ROLL && t.carried() > 0)
								|| tide(run, HematicTideEntity.Phase.ROLL, 0, 8))
						.when("break", run -> tide(run, HematicTideEntity.Phase.BREAK, 0, 3)).limit(220),
				// 5.12 The slab: Animus's guard behind the Blood Shot family, raised, held, struck by arrows, toppled, burst.
				look("5.12", "hematic_slab").moveset("blood_shot").learn("hematic_slab").scene(LooksAnimusScene::archer)
						.aim(0.5, -0.5, 3.5).focus(0.5, 1.2, 3.5).input(Inputs.guard(-1))
						.when("raise", run -> slab(run, HematicSlabRules.Phase.RAISE, 2) || slab(run, HematicSlabRules.Phase.HOLD, 0))
						.when("hold", run -> slab(run, HematicSlabRules.Phase.HOLD, 12))
						.when("struck", run -> run.sees(HematicSlabEntity.class, s -> s.sinceStruck() <= 2) || run.tick() >= 90).limit(100),
				look("5.12", "hematic_slab-ends").moveset("blood_shot").learn("hematic_slab").scene(LooksAnimusScene::slabFalls)
						.aim(0.5, -0.5, 3.5).focus(0.5, 1.0, 3.8).input(Inputs.guard(-1))
						.when("topple", run -> slab(run, HematicSlabRules.Phase.FALL, 3))
						.when("burst", run -> slab(run, HematicSlabRules.Phase.BURST, 2) || run.tick() >= 110).limit(120),
				// 5.13 The avatar's shell at each of its five stages, worn and facing the camera.
				avatar("summon_avatar", 1), avatar("summon_avatar_arms", 2), avatar("summon_avatar_armor", 3),
				avatar("summon_avatar_legs", 4), avatar("summon_avatar_complete", 5),
				// 5.14 Blood Aneurysm: the charge, full, and the rupture on the nearest husk.
				look("5.14", "blood_aneurysm").select("blood_aneurysm").scene(LooksAnimusScene::oneHusk)
						.aim(0.5, 1.2, 6.5).camera(90).input(Inputs.rHold(42))
						.at("charge", 20).at("full", 40).when("swell", run -> run.cue(Form.ANEURYSM_RUPTURE, 2))
						.when("jet", run -> run.cue(Form.ANEURYSM_RUPTURE, 5)).when("recoil", run -> run.cue(Form.ANEURYSM_RUPTURE, 12))
						.limit(90),
				// 5.15 Crimson Coronation: the charge, the crown worn, a sword launched at a striking husk, and its hit.
				look("5.15", "crimson_coronation").select("crimson_coronation").scene(LooksAnimusScene::striker)
						.aim(0.5, 1.6, 4.0).camera(30).focus(0.5, 1.6, 1.5).input(Inputs.rHold(82))
						.at("charge", 40).when("crown", run -> run.released(20))
						.server(110, LooksClientReview::swing)
						.when("launch", run -> run.tick() >= 111).when("hit", run -> run.cue(Form.ANIMUS_IMPACT, 2) || run.tick() >= 125)
						.limit(140),
				// 5.17 The Pressure rupture: the aneurysm, a Living Blade chain and Crimson Tithe's release on Pressured husks.
				look("5.17", "pressure-rupture-aneurysm").select("blood_aneurysm").scene(LooksAnimusScene::pressured)
						.aim(0.5, 1.2, 4.5).camera(20).focus(0.5, 1.0, 4.5).input(Inputs.rHold(42))
						.when("burst", run -> run.cue(Form.ANIMUS_IMPACT, 3) || run.released(20)).limit(80),
				look("5.17", "pressure-rupture-blade").cradle(EnumBloodTemper.ANIMUS, "").form("conjure_blade")
						.scene(LooksAnimusScene::pressuredNear).aim(0.5, 1.2, 2.5).camera(20).focus(0.5, 1.0, 2.5)
						.input(Inputs.both(Inputs.heavy(40), Inputs.clicks(44)))
						.when("burst", run -> run.cue(Form.ANIMUS_IMPACT, 3) || run.tick() >= 70).limit(80)
						.note("the unleashed Blade's full charge on ready Pressure is approximated by a charged hold and a strike"),
				look("5.17", "pressure-rupture-tithe").select("crimson_tithe").scene(LooksAnimusScene::pressured)
						.aim(0.5, 1.2, 4.5).camera(20).focus(0.5, 1.0, 4.5).input(Inputs.rHold(40))
						.when("burst", run -> run.cue(Form.ANIMUS_IMPACT, 3) || run.released(30)).limit(90),
				// 5.18 The Animus reaction: an Animus hit on a husk carrying its opposite's state.
				look("5.18", "reaction").select("blood_shot").scene(LooksAnimusScene::reacting)
						.aim(0.5, 1.2, 6.5).camera(20).focus(0.5, 1.0, 6.5).input(Inputs.rCast())
						.when("flush", run -> run.cue(Form.RUPTURE, 2) || run.tick() >= 30)
						.when("crack", run -> run.cue(Form.RUPTURE, 7) || run.tick() >= 40).limit(50),
				// 5.19 Crimson Tithe: its chains, brimming, and the release.
				look("5.19", "crimson_tithe").select("crimson_tithe").scene(LooksAnimusScene::tithed)
						.aim(0.5, 1.2, 6.0).focus(0.5, 1.2, 4.0).input(Inputs.rHold(60))
						.at("chain", 20).at("brimming", 56).when("release", run -> run.released(12)).limit(100),
				// 5.20 A Will's Blood Shot and Blood Binding, cast through their entity casts at a husk.
				look("5.20", "will-blood_shot").learn("blood_shot").scene(LooksAnimusScene::will).aim(0.5, 1.2, 8.5)
						.focus(-1.5, 1.4, 5.0).camera(90).server(0, (level, player) -> willCast(level, "blood_shot"))
						.at("t2", 2).at("t6", 6).limit(20)
						.note("Vesper and the Loom echoes are not staged here; a Will stands in for the entity casts"),
				look("5.20", "will-blood_binding").learn("blood_binding").scene(LooksAnimusScene::will).aim(0.5, 1.2, 8.5)
						.focus(-1.5, 1.4, 5.0).camera(90).server(0, (level, player) -> willCast(level, "blood_binding"))
						.at("t8", 8).at("t20", 20).limit(30));
	}

	private static Look avatar(String stage, int number) {
		return look("5.13", "summon_avatar-stage-" + number).select(stage).aim(0.5, 1.6, 6.0).camera(20)
				.focus(0.5, 1.4, 0.5).input(Inputs.rCast()).at("worn", 40).limit(50);
	}

	// ── What a moment waits on ──

	private static boolean condensed(LooksClientReview.Run run, int fed) {
		return run.sees(CloudEntityBlood.class, c -> c.condensed() && c.condenserId() == run.player().getId() && c.fedTicks() >= fed);
	}

	private static boolean tide(LooksClientReview.Run run, HematicTideEntity.Phase phase, int stage, int age) {
		return run.sees(HematicTideEntity.class, t -> t.ownerId() == run.player().getId() && t.phase() == phase
				&& (stage == 0 || t.stage() == stage) && t.phaseAge() >= age);
	}

	private static boolean slab(LooksClientReview.Run run, HematicSlabRules.Phase phase, int age) {
		return run.sees(HematicSlabEntity.class, s -> s.ownerId() == run.player().getId() && s.phase() == phase && s.phaseAge() >= age);
	}

	// ── Staging, on the server ──

	/** Two husks under where the cloud forms. */
	private static void cloudHusks(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 1.6, 6.5), husk(level, -0.6, 7.3));
	}

	/** A husk ten blocks off for the pursuing cloud to follow. */
	private static void pursued(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 4.5, 10.5));
	}

	private static void oneHusk(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 6.5));
	}

	private static void farHusk(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 12.5));
	}

	/** Three husks three blocks apart for the chain. */
	private static void chain(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.5), husk(level, 3.0, 7.0), husk(level, 0.0, 9.0));
	}

	/** A hub husk with five others within four blocks for the lattice. */
	private static void lattice(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 6.5), husk(level, 3.0, 6.0), husk(level, -2.0, 7.0), husk(level, 1.5, 9.0),
				husk(level, -1.0, 4.5), husk(level, 2.5, 8.5));
	}

	/** A five by five patch of farmland with young wheat, two saplings and a melon stem, three blocks ahead. */
	private static void farmland(ServerLevel level, ServerPlayer player) {
		for (int x = -2; x <= 2; x++) {
			for (int z = 2; z <= 6; z++) {
				LooksClientReview.set(level, x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
				LooksClientReview.set(level, x, 0, z, Blocks.WHEAT.defaultBlockState());
			}
		}
		LooksClientReview.set(level, -2, -1, 2, Blocks.DIRT.defaultBlockState());
		LooksClientReview.set(level, -2, 0, 2, Blocks.OAK_SAPLING.defaultBlockState());
		LooksClientReview.set(level, 2, -1, 6, Blocks.DIRT.defaultBlockState());
		LooksClientReview.set(level, 2, 0, 6, Blocks.OAK_SAPLING.defaultBlockState());
		LooksClientReview.set(level, 0, 0, 4, Blocks.MELON_STEM.defaultBlockState());
	}

	/** Three husks four and a half blocks out, light enough to be reeled. */
	private static void heaveHusks(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.lightHusk(level, 0.5, 5.0), LooksClientReview.lightHusk(level, 2.0, 5.3),
				LooksClientReview.lightHusk(level, -1.0, 5.3));
	}

	/**
	 * A ravager past Animus's mass by its health, for the tug: an iron golem would be the brief's body, but the strict
	 * harm rule refuses it, so the binding never takes it.
	 */
	private static void heavy(ServerLevel level, ServerPlayer player) {
		Ravager ravager = EntityType.RAVAGER.create(level);
		if (ravager == null) return;
		var pos = LooksClientReview.at(0.5, 0, 5.0);
		ravager.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		ravager.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0D);
		ravager.setHealth(ravager.getMaxHealth());
		ravager.goalSelector.removeAllGoals(goal -> true);
		ravager.targetSelector.removeAllGoals(goal -> true);
		ravager.setPersistenceRequired();
		ravager.setSilent(true);
		level.addFreshEntity(ravager);
		mobs(ravager);
	}

	/** Two light husks in the tide's path. */
	private static void tideHusks(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.lightHusk(level, 0.5, 5.5), LooksClientReview.lightHusk(level, 1.8, 7.0));
	}

	/** A skeleton eight blocks ahead loosing at the caster every three quarters of a second from tick 24. */
	private static void archer(ServerLevel level, ServerPlayer player) {
		var archer = LooksClientReview.skeleton(level, 0.5, 8.5);
		mobs(archer);
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (archer == null || !archer.isAlive() || ticks[0] > 200) return false;
			if (ticks[0] >= 24 && ticks[0] % 15 == 0) LooksClientReview.loose(archer, caster);
			return true;
		});
	}

	/** A husk in the slab's fall; the slab let fall once it has stood, then struck past its pool. */
	private static void slabFalls(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.0));
		int[] ticks = {0};
		boolean[] fell = {false};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			var standing = HematicSlabs.standing(caster);
			if (!fell[0]) {
				if (standing.isEmpty()) return ticks[0] < 150;
				if (standing.get().phase() != HematicSlabRules.Phase.HOLD || standing.get().phaseAge() < 10) return true;
				HematicSlabs.fall(caster);
				fell[0] = true;
				return true;
			}
			if (standing.isPresent() && standing.get().phase() == HematicSlabRules.Phase.HOLD && standing.get().phaseAge() >= 10) {
				HematicSlabs.strike(caster, standing.get(), HematicSlabRules.POOL + 5.0D);
				return false;
			}
			return ticks[0] < 150;
		});
	}

	/** A husk a block and a half ahead that strikes the crowned caster when the look asks. */
	private static void striker(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 2.0));
	}

	/** A husk carrying Pressure at its full depth. */
	private static void pressured(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 4.5);
		mobs(husk);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.PRESSURE, 400, 5);
	}

	private static void pressuredNear(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 2.5);
		mobs(husk);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.PRESSURE, 400, 5);
	}

	/** A husk carrying the state of Animus's opposite, for an Animus hit to burst. */
	private static void reacting(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 6.5);
		mobs(husk);
		if (husk != null) SchoolStates.apply(player, husk, SchoolStates.primaryState(EnumBloodTemper.ANIMUS.opposite()), 400, 3);
	}

	/** Three husks in the Tithe's reach. */
	private static void tithed(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 4.0), husk(level, 2.5, 5.0), husk(level, -1.5, 6.0));
	}

	/** A Will standing still two blocks to the caster's left, and a husk ahead for it to cast at. */
	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 8.5));
	}

	/** The scene's Will casts {@code id} at the scene's husk. */
	static void willCast(ServerLevel level, String id) {
		LivingEntity caster = null, target = null;
		for (var body : LooksClientReview.sceneBodies(level)) {
			if (body instanceof Husk husk) target = husk;
			else if (body instanceof LivingEntity living && caster == null) caster = living;
		}
		if (caster != null && target != null) {
			caster.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
			LooksClientReview.entityCast(caster, id, target);
		}
	}
}
