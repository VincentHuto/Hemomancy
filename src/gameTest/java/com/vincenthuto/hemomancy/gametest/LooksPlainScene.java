package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;

/**
 * Plain blood's looks ({@code docs/looks/plain.md}): the plain kit in the weapon grip, each fired with no Temper and again
 * with Animus set at the Staff Cradle. A smooth stone pad, husks to whip and to strike the guard, a skeleton for the swat, a
 * wall a block ahead to cling to and one twelve blocks ahead for the Tendon Line, and a cow to lead.
 */
public final class LooksPlainScene implements LooksClientReview.Scene {
	@Override
	public String school() {
		return "plain";
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1 Blood Lash, heavy: the charge and its let-go, a snap from the orb, and a flicked throw swept and left to fade.
				look("5.1", "blood_lash-heavy").plainKit().scene(LooksPlainScene::lashTargets).aim(0.5, 1.2, 5.5)
						.input(Inputs.heavy(26))
						.at("charge-10", 10).at("charge-20", 20).when("release-1", run -> run.released(1)).limit(40),
				look("5.1", "blood_lash-snap").plainKit().scene(LooksPlainScene::lashTargets).aim(0.5, 1.2, 5.5)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(12)))
						.at("snap-1", 13).limit(30),
				look("5.1", "blood_lash-flick").plainKit().scene(LooksPlainScene::lashTargets).aim(0.5, 1.2, 5.5).camera(90)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.both(Inputs.turn(20, 22, 9.0F),
								Inputs.both(Inputs.turn(26, 30, -9.0F), Inputs.turn(30, 33, 9.0F)))))
						.at("throw-2", 22).at("sweep", 29).at("fade-20", 59).limit(70),
				// 5.2 Blood Lash, light: the tap.
				look("5.2", "blood_lash-light").plainKit().scene(LooksPlainScene::lashTargets).aim(0.5, 1.2, 5.5)
						.input(Inputs.light())
						.at("t2", 2).at("t4", 4).at("t5", 5).at("t8", 8).limit(20),
				// 5.3 The crack: a half-charged orb snapped at the near husk.
				look("5.3", "blood_lash-crack").plainKit().scene(LooksPlainScene::lashTargets).aim(0.5, 1.2, 5.5).camera(90)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(20)))
						.when("t1", run -> run.tick() > 20 && run.cue(Form.STRAND_ACCENT, 1))
						.when("t3", run -> run.cue(Form.STRAND_ACCENT, 3))
						.when("t8", run -> run.cue(Form.STRAND_ACCENT, 8)).limit(50),
				// 5.4 Hematic Riposte: the arm on a raised guard, a landed melee parry, and a swatted arrow.
				look("5.4", "hematic_riposte-arm").plainKit().scene(LooksPlainScene::guardHusk).aim(0.5, 1.2, 2.5).camera(45)
						.input(Inputs.guard(20))
						.when("t1", run -> run.cue(Form.RIPOSTE, 1)).when("t4", run -> run.cue(Form.RIPOSTE, 4))
						.when("t7", run -> run.cue(Form.RIPOSTE, 7)).when("t12", run -> run.cue(Form.RIPOSTE, 12)).limit(40),
				look("5.4", "hematic_riposte-strike").plainKit().scene(LooksPlainScene::guardHusk).aim(0.5, 1.2, 2.5).camera(45)
						.input(Inputs.guard(24)).server(3, LooksClientReview::swing)
						.when("t2", run -> run.cue(Form.RIPOSTE_STRIKE, 2)).when("t6", run -> run.cue(Form.RIPOSTE_STRIKE, 6)).limit(40),
				look("5.4", "hematic_riposte-swat").plainKit().scene(LooksPlainScene::archer).aim(0.5, 1.4, 8.5).camera(45)
						.input(Inputs.guard(24)).server(1, LooksClientReview::shoot)
						.when("t2", run -> run.cue(Form.RIPOSTE_STRIKE, 2)).when("t6", run -> run.cue(Form.RIPOSTE_STRIKE, 6)).limit(40),
				// 5.5 The plain guard: raised, struck by the husk's swing past the parry, held, lowered.
				look("5.5", "plain_guard").plainKit().scene(LooksPlainScene::guardNoParry).aim(0.5, 1.2, 2.5).camera(45)
						.input(Inputs.guard(40)).server(12, LooksClientReview::swing)
						.at("raise-2", 2)
						.when("struck-1", run -> run.cue(Form.RIPOSTE_STRIKE, 1)).when("struck-3", run -> run.cue(Form.RIPOSTE_STRIKE, 3))
						.at("hold-30", 30).when("lower-3", run -> run.released(3)).limit(60),
				// 5.6 The Tendon Line: rooted on the far wall, hauling, ending in a cling; and let go mid-haul.
				look("5.6", "tendon_line").plainKit().scene(LooksPlainScene::farWall).aim(0.5, 4.5, 12.9).camera(90)
						.focus(0.5, 3.0, 7.0)
						.input(Inputs.moveHold(-1))
						.when("root-1", run -> run.since("root", run.anchored()) >= 1)
						.when("haul-10", run -> run.since("root", run.anchored()) >= 10)
						.when("cling-1", run -> run.since("cling", run.clinging()) >= 1).limit(80),
				look("5.6", "tendon_line-letgo").plainKit().scene(LooksPlainScene::farWall).aim(0.5, 4.5, 12.9).camera(90)
						.focus(0.5, 3.0, 5.0)
						.input(Inputs.moveHold(8))
						.when("t2", run -> run.released(2)).limit(30),
				// 5.7 The creature leash: the Tendon Line thrown into a cow from the open grip, then hauled with Absorption.
				look("5.7", "tendon_leash").plainKit().grip(StaffGrip.OPEN).scene(LooksPlainScene::cow).aim(0.5, 0.9, 6.5)
						.input(Inputs.project(20).then(22, Inputs.absorb(-1)))
						.at("led", 18).at("hauled-10", 32).limit(45),
				// 5.8 Venous Cling: rooted on the near wall, held, crawling up, let go; and under a ceiling.
				look("5.8", "venous_cling").plainKit().scene(LooksPlainScene::nearWall).stand(0.5, 0, 1.69).aim(0.5, 1.6, 2.0)
						.camera(110).focus(0.5, 1.6, 1.5)
						.input(Inputs.both(Inputs.moveHold(10), Inputs.both(Inputs.walk(42, 72), Inputs.jump(76))))
						.when("root-1", run -> run.since("cling", run.clinging()) >= 1)
						.when("root-3", run -> run.since("cling", run.clinging()) >= 3)
						.at("wall-40", 40).at("crawl-30", 72).at("letgo-2", 78).at("after-20", 96).limit(110),
				look("5.8", "venous_cling-ceiling").plainKit().scene(LooksPlainScene::ceiling).aim(0.5, 3.0, 1.5).camera(100)
						.focus(0.5, 1.4, 0.5).rise(-1.2)
						.input(Inputs.both(Inputs.jump(0), Inputs.moveHold(-1)))
						.when("t20", run -> run.since("cling", run.clinging()) >= 20).limit(60),
				// 5.9 Blood Rush: the press, side-on.
				look("5.9", "blood_rush").plainKit().aim(0.5, 1.6, 12.0).camera(90).focus(0.5, 1.0, 3.0)
						.input(Inputs.move())
						.at("t2", 2).at("t6", 6).at("t14", 14).limit(24));
	}

	/** Two husks facing the caster at 5 and 7 blocks straight ahead, the far one a block to the left. */
	static void lashTargets(ServerLevel level, ServerPlayer player) {
		LooksClientReview.mobs(LooksClientReview.husk(level, 0.5, 5.5), LooksClientReview.husk(level, 1.5, 7.5));
	}

	/** One husk at a block and a half, facing the caster, to swing once at the guard. */
	static void guardHusk(ServerLevel level, ServerPlayer player) {
		LooksClientReview.mobs(LooksClientReview.husk(level, 0.5, 2.0));
	}

	/** The guard's husk, with Riposte cooling down so the shield shows alone. */
	static void guardNoParry(ServerLevel level, ServerPlayer player) {
		guardHusk(level, player);
		ManipulationInit.hematic_riposte.get().restartCooldown(player);
	}

	/** A skeleton eight blocks ahead, to loose one arrow at the guard. */
	static void archer(ServerLevel level, ServerPlayer player) {
		LooksClientReview.mobs(LooksClientReview.skeleton(level, 0.5, 8.5));
	}

	/** A smooth stone wall six wide and six tall, twelve blocks ahead. */
	static void farWall(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 13, 3, 5, 13, Blocks.SMOOTH_STONE.defaultBlockState());
	}

	/** A smooth stone wall six wide and six tall, a block ahead. */
	static void nearWall(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 2, 3, 5, 2, Blocks.SMOOTH_STONE.defaultBlockState());
	}

	/** A smooth stone ceiling two blocks over the caster. */
	static void ceiling(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 2, -2, 3, 2, 3, Blocks.SMOOTH_STONE.defaultBlockState());
	}

	/** A cow six blocks ahead that may be led: no goals of its own, so the leash alone moves it. */
	static void cow(ServerLevel level, ServerPlayer player) {
		Cow cow = EntityType.COW.create(level);
		if (cow == null) return;
		var pos = LooksClientReview.at(0.5, 0, 6.5);
		cow.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		cow.goalSelector.removeAllGoals(goal -> true);
		cow.targetSelector.removeAllGoals(goal -> true);
		cow.setPersistenceRequired();
		cow.setSilent(true);
		level.addFreshEntity(cow);
		LooksClientReview.mobs(cow);
	}
}
