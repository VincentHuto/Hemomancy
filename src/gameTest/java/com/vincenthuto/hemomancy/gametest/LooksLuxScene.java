package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Lux's looks ({@code docs/looks/lux.md}): calcite by day and polished deepslate by night, the third-person camera 45
 * degrees right of the look. The Reveal, the glint, the searchlight and its flash, White Verdict, Prismatic Reproof, the
 * Beacon and its trace, Lumen Suture, the Specular Pane, Radiant Wake and its glide, the Living Spear, the Unclosing Eye,
 * the payoff and the reaction, a Will's casts, and the expiry mist.
 */
public final class LooksLuxScene implements LooksClientReview.Scene {
	private static final String FLARE = "hematic_flare";
	private static final double CAMERA = 135.0D;

	@Override
	public String school() {
		return "lux";
	}

	@Override
	public Block floor(int light) {
		return light == LooksClientReview.NIGHT ? Blocks.POLISHED_DEEPSLATE : Blocks.CALCITE;
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1 The Reveal down a line of three bodies.
				look("5.1", "hematic_flare").select(FLARE).scene(LooksLuxScene::line).aim(0.5, 1.4, 9.0).camera(CAMERA)
						.input(Inputs.rCast())
						.when("t1", run -> run.cue(Form.FLARE, 1)).when("t2", run -> run.cue(Form.FLARE, 2))
						.when("t6", run -> run.cue(Form.FLARE, 6)).when("t12", run -> run.cue(Form.FLARE, 12)).limit(30),
				// 5.2 The glint at the line's first body.
				look("5.2", "flare_glint").moveset(FLARE).scene(LooksLuxScene::line).aim(1.0, 1.3, 6.0).camera(CAMERA)
						.input(Inputs.light())
						.when("t1", run -> run.cue(Form.FLARE_GLINT, 1)).when("t2", run -> run.cue(Form.FLARE_GLINT, 2))
						.when("t5", run -> run.cue(Form.FLARE_GLINT, 5)).limit(20)
						.note("the banked leg off a wall is not staged"),
				// 5.3 The searchlight: opening, held, primed at full heat; and its flash.
				look("5.3", "searchlight").moveset(FLARE).scene(LooksLuxScene::line).aim(1.0, 1.3, 6.0).camera(CAMERA)
						.input(Inputs.heavy(-1)).at("open-3", 3).at("hold-20", 20).at("primed", 64).limit(70),
				look("5.3", "searchlight-flash").moveset(FLARE).scene(LooksLuxScene::line).aim(1.0, 1.3, 6.0).camera(CAMERA)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(30)))
						.when("flash-2", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 2))
						.when("flash-8", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 8)).limit(60),
				// 5.4 White Verdict: the charge, and the line loosed at full charge.
				look("5.4", "white_verdict").select("white_verdict").scene(LooksLuxScene::line).aim(0.5, 1.4, 9.0).camera(CAMERA)
						.input(Inputs.rHold(60)).at("charge-30", 30).at("charge-58", 58)
						.when("t2", run -> run.cue(Form.WHITE_VERDICT, 2)).when("t10", run -> run.cue(Form.WHITE_VERDICT, 10))
						.when("t30", run -> run.cue(Form.WHITE_VERDICT, 30)).limit(110),
				// 5.5 Prismatic Reproof into a cone of four bodies.
				look("5.5", "prismatic_reproof").select("prismatic_reproof").scene(LooksLuxScene::cone).aim(0.5, 1.3, 7.0)
						.camera(CAMERA).input(Inputs.rCast())
						.when("t1", run -> run.cue(Form.VERDICT, 1)).when("t4", run -> run.cue(Form.VERDICT, 4))
						.when("t10", run -> run.cue(Form.VERDICT, 10)).limit(25),
				// 5.6 The Beacon set on the floor among the cone's bodies: its first pulse, a later one, and its end.
				look("5.6", "hematic_beacon").select("hematic_beacon").scene(LooksLuxScene::cone).aim(0.5, 0.0, 7.0)
						.camera(CAMERA).focus(0.5, 1.0, 7.0).input(Inputs.rCast())
						.at("t2", 3).at("pulse-20", 22).at("t60", 62).at("end", 158).limit(170),
				// 5.7 The Lux trace: held Projection on a wall's face from the open grip, the Beacon selected.
				look("5.7", "lux_trace").select("hematic_beacon").grip(StaffGrip.OPEN).scene(LooksLuxScene::wall).aim(0.5, 1.5, 6.0)
						.camera(CAMERA).focus(0.5, 1.5, 5.0).input(Inputs.both(Inputs.project(-1), Inputs.turn(0, 40, 1.0F)))
						.at("t10", 10).at("t30", 30).at("t60", 60).limit(70),
				// 5.8 Lumen Suture on the caster, set to half health first.
				look("5.8", "lumen_suture").select("lumen_suture").scene(LooksLuxScene::hurt).aim(0.5, 1.4, 6.0).camera(25)
						.focus(0.5, 1.2, 0.5).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.LUX_MENDING, 2)).when("t8", run -> run.cue(Form.LUX_MENDING, 8))
						.when("t20", run -> run.cue(Form.LUX_MENDING, 20)).limit(40),
				// 5.9 The Specular Pane: raised, held, glaring a husk's blow, turning an arrow back, lowered.
				look("5.9", "specular_pane").moveset(FLARE).learn("specular_pane").scene(LooksLuxScene::paneYard)
						.aim(0.5, 1.4, 6.0).camera(CAMERA).focus(0.5, 1.4, 1.5).input(Inputs.guard(56))
						.server(22, LooksClientReview::swing).server(36, LooksClientReview::shoot)
						.at("raise-2", 2).at("hold-20", 20).at("struck-2", 24)
						.when("return-1", run -> run.cue(Form.PANE_RETURN, 1) || run.tick() >= 48)
						.when("return-4", run -> run.cue(Form.PANE_RETURN, 4) || run.tick() >= 52)
						.when("lower-3", run -> run.released(3)).limit(70),
				// 5.10 Radiant Wake's channel among four bodies: the unfurl and two pulses.
				look("5.10", "radiant_wake").select("radiant_wake").scene(LooksLuxScene::cone).aim(0.5, 1.4, 6.0).camera(CAMERA)
						.focus(0.5, 1.4, 2.0).input(Inputs.rHold(50)).at("unfurl-3", 3).at("pulse-20", 21).at("pulse-40", 41)
						.limit(55),
				// 5.11 The glide off a four-high pillar, the movement key held in the air over the cone's bodies.
				look("5.11", "wake_glide").moveset(FLARE).learn("radiant_wake").scene(LooksLuxScene::pillar).stand(0.5, 4, 0.5)
						.aim(0.5, 2.0, 8.0).camera(90).focus(0.5, 3.0, 4.0)
						.input(Inputs.both(Inputs.jump(0), Inputs.both(Inputs.walk(0, 30), Inputs.moveHold(-1).then(4, Inputs.none()))))
						.at("cruise-10", 10).at("cruise-20", 20).limit(30),
				// 5.12 The Living Spear on Illuminated husks: struck to fill its charge, then a lunge through one.
				look("5.12", "living_spear").cradle(EnumBloodTemper.LUX, "").form("conjure_spear").scene(LooksLuxScene::litNear)
						.aim(0.5, 1.2, 2.5).camera(CAMERA).focus(0.5, 1.2, 2.5)
						.input(Inputs.both(Inputs.clicks(0, 14, 28, 42), Inputs.move().then(56, Inputs.move())))
						.when("blast", run -> run.cue(Form.FLARE, 2) || run.tick() >= 50)
						.when("lunge", run -> run.tick() > 56 && run.cue(Form.WHITE_VERDICT, 2) || run.tick() >= 66).limit(75)
						.note("the spear's Lux charge and lunge are fired by its own controls; the moments fall back to ticks"),
				// 5.13 The Unclosing Eye: the beam loosed at full charge and its Lapse.
				look("5.13", "unclosing_eye").select("unclosing_eye").scene(LooksLuxScene::line).aim(0.5, 1.4, 9.0).camera(CAMERA)
						.input(Inputs.rHold(50)).at("charge-25", 25)
						.when("beam-2", run -> run.released(2)).when("beam-20", run -> run.released(20))
						.when("beam-38", run -> run.released(38)).when("lapse", run -> run.released(46)).limit(110),
				// 5.14 Illuminated spent by a Reproof, and the Lux reaction.
				look("5.14", "illuminated_spent").select("prismatic_reproof").scene(LooksLuxScene::lit).aim(0.5, 1.3, 6.0)
						.camera(CAMERA).focus(0.5, 0.6, 6.0).input(Inputs.rCast())
						.at("t1", 2).at("t4", 5).at("t10", 11).limit(20),
				look("5.14", "lux_reaction").select("prismatic_reproof").scene(LooksLuxScene::reacting).aim(0.5, 1.3, 6.0)
						.camera(CAMERA).focus(0.5, 1.0, 6.0).input(Inputs.rCast())
						.at("t1", 2).at("t4", 5).at("t10", 11).limit(20),
				// 5.15 A Will's Flare and Reproof.
				look("5.15", "will-hematic_flare").learn(FLARE).scene(LooksLuxScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, FLARE))
						.at("t2", 3).at("t8", 9).limit(15).note("a Will stands in for Vesper, the Drudges and the Loom"),
				look("5.15", "will-prismatic_reproof").learn("prismatic_reproof").scene(LooksLuxScene::will).aim(0.5, 1.2, 8.5)
						.camera(90).focus(-1.5, 1.2, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "prismatic_reproof"))
						.at("t2", 3).at("t8", 9).limit(15),
				// 5.16 The expiry mist as a Reproof's bands run out.
				look("5.16", "lux_mist").select("prismatic_reproof").scene(LooksLuxScene::cone).aim(0.5, 1.3, 7.0).camera(CAMERA)
						.input(Inputs.rCast()).at("t13", 14).at("t18", 19).limit(25));
	}

	// ── Staging, on the server ──

	/** Three bodies down the look at 6, 9 and 12 blocks, each half a block off the line, alternating sides. */
	private static void line(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 1.0, 6.0), husk(level, 0.0, 9.0), husk(level, 1.0, 12.0));
	}

	/** Four bodies six to eight blocks out, spread three blocks either side of the look. */
	private static void cone(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, -2.5, 6.0), husk(level, 3.5, 6.5), husk(level, -0.5, 8.0), husk(level, 2.0, 7.5));
	}

	/** A seven by four wall of the floor's block six blocks ahead. */
	private static void wall(ServerLevel level, ServerPlayer player) {
		Block block = level.getBlockState(LooksClientReview.block(0, -1, 0)).getBlock();
		LooksClientReview.fill(level, -3, 0, 6, 3, 3, 6, block.defaultBlockState());
	}

	private static void hurt(ServerLevel level, ServerPlayer player) {
		player.setHealth(10.0F);
	}

	/** A husk two blocks off to swing at the pane, and a skeleton at ten to shoot. */
	private static void paneYard(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 2.0), LooksClientReview.skeleton(level, 0.5, 10.5));
	}

	/** A four-high pillar under the caster, the cone's bodies ahead below it. */
	private static void pillar(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, 0, 0, 0, 0, 3, 0, Blocks.CALCITE.defaultBlockState());
		cone(level, player);
	}

	/** Husks lit by a Reveal two to four blocks ahead. */
	private static void litNear(ServerLevel level, ServerPlayer player) {
		Husk a = husk(level, 0.5, 2.5), b = husk(level, 1.5, 4.0);
		for (Husk husk : new Husk[]{a, b}) if (husk != null) SchoolStates.apply(player, husk, SchoolState.ILLUMINATED, 400, 3);
		mobs(a, b);
	}

	/** One husk lit by a Reveal six blocks ahead. */
	private static void lit(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 6.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.ILLUMINATED, 400, 3);
		mobs(husk);
	}

	/** One husk carrying the state of Lux's opposite. */
	private static void reacting(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 6.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolStates.primaryState(EnumBloodTemper.LUX.opposite()), 400, 3);
		mobs(husk);
	}

	/** A Will standing still two blocks to the caster's left, and a husk ahead for it to cast at. */
	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 8.5));
	}
}
