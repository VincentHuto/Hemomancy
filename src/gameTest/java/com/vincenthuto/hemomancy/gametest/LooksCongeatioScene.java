package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Congeatio's looks ({@code docs/looks/congeatio.md}) on a polished deepslate pad, three husks in an arc five blocks out,
 * the camera behind the caster's right shoulder 30 degrees off the line: the Pulse, the Stillness, the Rampart and its
 * guard and cells, Glacial Grasp's R, freeze, thaw and ice hand, the Sentence, the Course and its bridge, the Bloom, the
 * javelin cast, drawn, thrown, strung and recalled, the Rime marks, the struck body's frost, the Living Flail, a Will's
 * casts, and Rime spent by a Ferric hit and by the reaction.
 */
public final class LooksCongeatioScene implements LooksClientReview.Scene {
	private static final String GRASP = "glacial_grasp";
	private static final String JAVELIN = "cruor_javelin";
	private static final double CAMERA = 150.0D;

	@Override
	public String school() {
		return "congeatio";
	}

	@Override
	public Block floor() {
		return Blocks.POLISHED_DEEPSLATE;
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// P1 Cryogenic Pulse: the R cast among the arc, and the grasp's quick release.
				look("P1", "cryogenic_pulse").select("cryogenic_pulse").scene(LooksCongeatioScene::arcNear).aim(0.5, 1.2, 3.5)
						.camera(CAMERA).focus(0.5, 0.8, 0.5).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.CRYOGENIC_PULSE, 2)).when("t6", run -> run.cue(Form.CRYOGENIC_PULSE, 6))
						.when("t14", run -> run.cue(Form.CRYOGENIC_PULSE, 14)).when("t24", run -> run.cue(Form.CRYOGENIC_PULSE, 24)).limit(40),
				look("P1", "cryogenic_pulse-gesture").moveset(GRASP).learn("cryogenic_pulse").scene(LooksCongeatioScene::arcNear)
						.aim(0.5, 1.2, 3.5).camera(CAMERA).focus(0.5, 0.8, 0.5).input(Inputs.heavy(3))
						.when("t2", run -> run.cue(Form.CRYOGENIC_PULSE, 2) || run.tick() >= 10)
						.when("t10", run -> run.cue(Form.CRYOGENIC_PULSE, 10) || run.tick() >= 18).limit(30),
				// P2 Absolute Stillness: the field held round the caster, an arrow loosed across it, and the end.
				look("P2", "absolute_stillness").select("absolute_stillness").scene(LooksCongeatioScene::arcNear).aim(0.5, 1.2, 4.0)
						.camera(CAMERA).focus(0.5, 1.0, 0.5).input(Inputs.rHold(60)).server(2, (level, player) -> crossArrow(level))
						.at("t5", 5).at("arrow", 8).at("t20", 20).at("t45", 45).when("end", run -> run.released(4)).limit(75),
				// P3 Glacial Rampart: the wall raised, standing, thawing at its end; the bastion; the guard's columns.
				look("P3", "glacial_rampart").select("glacial_rampart").scene(LooksCongeatioScene::arcFar).aim(0.5, 0.0, 4.5)
						.camera(CAMERA).focus(0.5, 1.5, 4.5).input(Inputs.rCast())
						.when("form-2", run -> run.cue(Form.CRUOR_FORM, 2) || run.tick() >= 6).at("stand-40", 40)
						.at("thaw-2", 244).at("thaw-8", 250).limit(260),
				look("P3", "glacial_rampart-bastion").select("glacial_rampart").sneak().aim(0.5, 0.0, 4.5).camera(CAMERA)
						.focus(0.5, 1.5, 0.5).rise(4.0).input(Inputs.rCast()).at("t4", 4).at("t30", 30).limit(40),
				look("P3", "glacial_rampart-guard").cradle(EnumBloodTemper.CONGEATIO, "").learn("glacial_rampart")
						.scene(LooksCongeatioScene::arcFar).aim(0.5, 0.0, 3.0).camera(CAMERA).focus(0.5, 1.5, 3.0)
						.input(Inputs.both(Inputs.guard(-1), Inputs.turn(6, 26, 1.5F))).at("t5", 5).at("t25", 25).limit(35),
				// W1 Glacial Grasp's R over the pool and the arc, one husk standing wet in the water.
				look("W1", "glacial_grasp").select(GRASP).scene(LooksCongeatioScene::poolArc).aim(0.5, 0.0, 7.0).camera(CAMERA)
						.focus(0.5, 0.5, 6.0).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.FROST_ADVANCE, 2) || run.tick() >= 6).at("t10", 10)
						.when("t24", run -> run.cue(Form.ICE, 20) || run.tick() >= 26).limit(40),
				// W2 The freeze: held Projection walked across the pool from the open grip.
				look("W2", "glacial_grasp-freeze").learn(GRASP).grip(StaffGrip.OPEN).scene(LooksCongeatioScene::pool)
						.aim(-1.5, 0.0, 6.0).camera(CAMERA).focus(0.5, 0.0, 7.0).input(Inputs.both(Inputs.project(-1), Inputs.turn(10, 40, -1.5F)))
						.at("t10", 10).at("t30", 30).at("t45", 45).limit(55),
				// W3 The thaw: held Absorption on Frozen Cruor cells.
				look("W3", "glacial_grasp-thaw").learn(GRASP).grip(StaffGrip.OPEN).scene(LooksCongeatioScene::iceCells)
						.aim(0.5, 0.5, 4.5).camera(CAMERA).focus(0.5, 0.8, 4.5).input(Inputs.absorb(-1))
						.at("t10", 10).at("t25", 25).at("t40", 40).limit(50),
				// W4 The ice hand: forming, formed, at full grip; and the squeeze.
				look("W4", "ice_hand").moveset(GRASP).scene(LooksCongeatioScene::one).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.input(Inputs.heavy(-1)).at("form-10", 16).at("formed-20", 26).at("full-grip", 86).limit(95),
				look("W4", "ice_hand-squeeze").moveset(GRASP).scene(LooksCongeatioScene::one).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(40))).at("squeeze-2", 42).at("squeeze-8", 48)
						.at("squeeze-16", 56).limit(65),
				// W5 Rimebound Sentence: the R charge and release, and the grasp's full-grip gesture.
				look("W5", "rimebound_sentence").select("rimebound_sentence").scene(LooksCongeatioScene::one).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).input(Inputs.rHold(70)).at("charge-35", 35).at("charge-70", 68)
						.when("release-2", run -> run.released(3)).when("cage-20", run -> run.released(20)).limit(110),
				look("W5", "rimebound_sentence-gesture").moveset(GRASP).learn("rimebound_sentence").scene(LooksCongeatioScene::one)
						.aim(0.5, 1.2, 5.0).camera(CAMERA).input(Inputs.heavy(88))
						.when("sentence-2", run -> run.released(3)).when("sentence-20", run -> run.released(20)).limit(120),
				// W6 Glacial Course: the press (bloom and glide), and a held course paving across the pool.
				look("W6", "glacial_course").follow().cradle(EnumBloodTemper.CONGEATIO, "").learn("glacial_course")
						.scene(LooksCongeatioScene::poolArc).aim(0.5, 1.2, 10.0).camera(90).focus(0.5, 0.5, 4.0).input(Inputs.move())
						.at("bloom-2", 2).at("glide-8", 8).at("end-18", 18).limit(30),
				look("W6", "glacial_course-held").follow().cradle(EnumBloodTemper.CONGEATIO, "").learn("glacial_course")
						.scene(LooksCongeatioScene::poolArc).aim(0.5, 1.2, 10.0).camera(90).focus(0.5, 0.5, 6.0).input(Inputs.moveHold(40))
						.at("paving-20", 20).at("paving-35", 35).limit(50),
				// W7 The rime bridge laid over a trench from its edge.
				look("W7", "rime_bridge").select("glacial_course").scene(LooksCongeatioScene::trench).aim(0.5, -0.5, 8.0)
						.camera(90).focus(0.5, -0.5, 5.0).input(Inputs.rCast()).at("t2", 2).at("t20", 20).limit(30),
				// W8 Crystalline Bloom on husks at one, two and three Rime.
				look("W8", "crystalline_bloom").select("osseous_bloom").scene(LooksCongeatioScene::rimedArc).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).input(Inputs.rCast())
						.when("cracks-2", run -> run.cue(Form.CRYSTALLINE_BLOOM, 2)).when("erupt-6", run -> run.cue(Form.CRYSTALLINE_BLOOM, 6))
						.when("hold-10", run -> run.cue(Form.CRYSTALLINE_BLOOM, 10)).when("fall-18", run -> run.cue(Form.CRYSTALLINE_BLOOM, 18))
						.limit(35),
				// W9 Cruor Javelin's R at the middle husk.
				look("W9", "cruor_javelin").select(JAVELIN).scene(LooksCongeatioScene::arcFar).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.input(Inputs.rCast())
						.when("form-1", run -> run.cue(Form.CRUOR_JAVELIN, 1)).when("flight-3", run -> run.cue(Form.CRUOR_JAVELIN, 3))
						.when("impact-5", run -> run.cue(Form.CRUOR_JAVELIN, 5)).when("shatter-12", run -> run.cue(Form.CRUOR_JAVELIN, 12))
						.limit(30),
				// W10 The javelin drawn through its three stages, thrown at the middle husk, and breaking on it.
				look("W10", "cruor_javelin-drawn").moveset(JAVELIN).scene(LooksCongeatioScene::arcFar).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).input(Inputs.heavy(46)).at("draw-15", 15).at("draw-30", 30).at("draw-45", 45)
						.when("throw-2", run -> run.released(2)).when("break-4", run -> run.cue(Form.CRUOR_BREAK, 4) || run.released(12))
						.limit(70),
				// W11 The rime string: three beats, the third a fan.
				look("W11", "rime_string").moveset(JAVELIN).scene(LooksCongeatioScene::arcFar).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.input(Inputs.clicks(0, 12, 24))
						.when("beat-2", run -> run.cue(Form.RIME_SPLASH, 2) || run.tick() >= 8).at("beat-2b", 16)
						.at("fan-4", 30).at("flake-10", 36).limit(45),
				// W12 The recall: a javelin thrown into a wall and clicked back.
				look("W12", "cruor_javelin-recall").moveset(JAVELIN).scene(LooksCongeatioScene::wall).aim(0.5, 1.5, 4.0)
						.camera(CAMERA).focus(0.5, 1.5, 2.5).input(Inputs.both(Inputs.heavy(20), Inputs.clicks(40)))
						.at("stuck", 36).at("recall-2", 42).at("recall-6", 46).limit(55),
				// W13 The Rime and Set marks: husks at one, two, three and five levels, and a fresh level stamped.
				look("W13", "rime_marks").scene(LooksCongeatioScene::marks).aim(0.5, 1.2, 5.0).camera(CAMERA).focus(0.5, 1.0, 5.0)
						.server(0, (level, player) -> stamp(level, player)).at("stamp-1", 1).at("levels", 20).limit(30),
				// W14 The struck body's frost: the grasp's R on a husk standing wet in the pool.
				look("W14", "frozen_veins").select(GRASP).scene(LooksCongeatioScene::wetHusk).aim(0.5, 1.0, 7.0).camera(CAMERA)
						.focus(0.5, 1.0, 7.0).input(Inputs.rCast())
						.when("t1", run -> run.cue(Form.FROZEN_VEINS, 1) || run.tick() >= 4)
						.when("t6", run -> run.cue(Form.FROZEN_VEINS, 6) || run.tick() >= 9).limit(20),
				// W15 The Living Flail's glows: a strike and a charged swing.
				look("W15", "living_flail").cradle(EnumBloodTemper.CONGEATIO, "").form("conjure_flail").scene(LooksCongeatioScene::arcNear)
						.aim(0.5, 1.2, 2.5).camera(CAMERA).focus(0.5, 1.2, 1.5).input(Inputs.both(Inputs.clicks(0), Inputs.heavy(40).then(20, Inputs.none())))
						.at("strike-3", 3).at("strike-8", 8).at("charge-30", 30).when("impact", run -> run.released(4)).limit(60),
				// W16 A Will's Pulse and Grasp.
				look("W16", "will-cryogenic_pulse").learn("cryogenic_pulse").scene(LooksCongeatioScene::will).aim(0.5, 1.2, 8.5)
						.camera(90).focus(-1.5, 1.0, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "cryogenic_pulse"))
						.at("t2", 3).at("t14", 15).limit(25).note("a Will stands in for Vesper, the Drudges and the Loom"),
				look("W16", "will-glacial_grasp").learn(GRASP).scene(LooksCongeatioScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.0, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, GRASP))
						.at("t2", 3).at("t14", 15).limit(25),
				// W17 Rime spent: a Ferric needle on a Set husk (the shatter), and the Congeatio reaction.
				look("W17", "ferric_shatter").select("blood_needle").scene(LooksCongeatioScene::setHusk).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).focus(0.5, 1.0, 5.0).input(Inputs.rHold(30))
						.when("t2", run -> run.cue(Form.CRUOR_BREAK, 2) || run.released(6))
						.when("t8", run -> run.cue(Form.CRUOR_BREAK, 8) || run.released(12)).limit(60),
				look("W17", "congeatio_reaction").select(JAVELIN).scene(LooksCongeatioScene::reacting).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).focus(0.5, 1.0, 5.0).input(Inputs.rCast()).at("t4", 4).at("t10", 10).limit(20));
	}

	// ── Staging, on the server ──

	/** Three husks on an arc five blocks out, two apart. */
	private static void arcFar(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, -1.5, 4.5), husk(level, 0.5, 5.0), husk(level, 2.5, 4.5));
	}

	/** The arc pulled in to three blocks, inside the Pulse's and the Stillness's reach. */
	private static void arcNear(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, -1.5, 3.0), husk(level, 0.5, 3.5), husk(level, 2.5, 3.0));
	}

	private static void one(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.0));
	}

	/** A five by seven pool of still water a block deep, six blocks out. */
	private static void pool(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, -1, 6, 2, -1, 12, Blocks.WATER.defaultBlockState());
	}

	/** The pool, the arc pulled back behind it, one husk standing in the water. */
	private static void poolArc(ServerLevel level, ServerPlayer player) {
		pool(level, player);
		mobs(husk(level, -2.5, 4.5), husk(level, 0.5, 8.0), husk(level, 3.5, 4.5));
	}

	/** One husk standing wet in the pool. */
	private static void wetHusk(ServerLevel level, ServerPlayer player) {
		pool(level, player);
		mobs(husk(level, 0.5, 7.0));
	}

	/** A three by two wall of Frozen Cruor four blocks out. */
	private static void iceCells(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -1, 0, 4, 1, 1, 4, BlockInit.frozen_cruor.get().defaultBlockState());
	}

	/** A trench three wide, eight long and three deep from two blocks ahead. */
	private static void trench(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -1, -3, 2, 1, -1, 9, Blocks.AIR.defaultBlockState());
	}

	/** A wall of the floor's block four blocks ahead, for the javelin to stick in. */
	private static void wall(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 4, 2, 3, 4, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
	}

	/** The arc at one, two and three levels of Rime. */
	private static void rimedArc(ServerLevel level, ServerPlayer player) {
		arcFar(level, player);
		int levels = 1;
		for (var body : LooksClientReview.sceneBodies(level))
			if (body instanceof Husk husk) SchoolStates.apply(player, husk, SchoolState.RIME, 400, levels++);
	}

	/** Husks at one, two, three and five levels of Rime, and a bare one stamped at the first tick. */
	private static void marks(ServerLevel level, ServerPlayer player) {
		Husk one = husk(level, -3.0, 5.0), two = husk(level, -1.0, 5.0), three = husk(level, 1.0, 5.0), five = husk(level, 3.0, 5.0);
		Husk fresh = husk(level, 0.5, 8.0);
		if (one != null) SchoolStates.apply(player, one, SchoolState.RIME, 400, 1);
		if (two != null) SchoolStates.apply(player, two, SchoolState.RIME, 400, 2);
		if (three != null) SchoolStates.apply(player, three, SchoolState.RIME, 400, 3);
		if (five != null) SchoolStates.apply(player, five, SchoolState.RIME, 400, 5);
		mobs(one, two, three, five, fresh);
	}

	private static void stamp(ServerLevel level, ServerPlayer player) {
		var bodies = LooksClientReview.sceneBodies(level);
		if (bodies.size() >= 5 && bodies.get(4) instanceof Husk fresh) SchoolStates.apply(player, fresh, SchoolState.RIME, 400, 1);
	}

	/** One husk Set at three levels of Rime. */
	private static void setHusk(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 5.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.RIME, 400, 3);
		mobs(husk);
	}

	/** One husk carrying the state of Congeatio's opposite. */
	private static void reacting(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 5.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolStates.primaryState(EnumBloodTemper.CONGEATIO.opposite()), 400, 3);
		mobs(husk);
	}

	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -2.5, 6.0), husk(level, -0.5, 6.5));
	}

	/** An arrow loosed across the field from ten blocks to its side, owned by the arc's first husk. */
	private static void crossArrow(ServerLevel level) {
		var bodies = LooksClientReview.sceneBodies(level);
		if (bodies.isEmpty() || !(bodies.get(0) instanceof Husk owner)) return;
		Arrow arrow = new Arrow(EntityType.ARROW, level);
		arrow.setOwner(owner);
		var from = LooksClientReview.at(-9.5, 1.5, 2.0);
		arrow.setPos(from.x, from.y, from.z);
		arrow.shoot(1.0, 0.0, 0.0, 2.0F, 0.0F);
		arrow.setNoGravity(true);
		level.addFreshEntity(arrow);
	}
}
