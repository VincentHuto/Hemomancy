package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.tenebris.TenebrisWaking;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPool;
import com.vincenthuto.hemomancy.common.world.ground.pool.BloodPools;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyRules;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.SympathyService;
import com.vincenthuto.hemomancy.common.world.ground.sympathy.WokenReaction;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.function.BiConsumer;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Tenebris's looks ({@code docs/looks/tenebris.md}) on white concrete with a strip of polished deepslate across every cast
 * line four to seven blocks out; where the mechanic needs dark, a Tenebris pool turned to shade is laid under the
 * landing or the caster. Black Veil, Eclipse Well, Gloam's cut, crack, lash and tap, Umbral Step and the shade step,
 * Umbral Reversal, Void Shroud and the slip, Penumbral Drift, Blood Eclipse's dome, flash, cone and snuff, Umbral Rend and
 * its seam, the Living Baghnakh, a Will's casts, and the Obscured and Veiled marks. Husks stand in for the brief's
 * zombies, which the noon sun would burn.
 */
public final class LooksTenebrisScene implements LooksClientReview.Scene {
	private static final String GLOAM = "gloam_laceration";
	private static final String ECLIPSE = "blood_eclipse";
	private static final String REND = "umbral_rend";
	private static final double CAMERA = 135.0D;

	@Override
	public String school() {
		return "tenebris";
	}

	@Override
	public Block floor() {
		return Blocks.WHITE_CONCRETE;
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1 Black Veil Covenant among the area bodies: spread, held, ending.
				look("5.1", "black_veil_covenant").select("black_veil_covenant").scene(with(LooksTenebrisScene::area))
						.aim(0.5, 1.2, 6.0).camera(CAMERA).focus(0.5, 2.0, 0.5).input(Inputs.rCast())
						.at("spread", 8).at("hold", 200).at("end", 592).limit(600),
				// 5.2 Eclipse Well: the R charge, the well released, held, biting, and a full well's collapse; the family's hold.
				look("5.2", "eclipse_well").select("eclipse_well").scene(with(LooksTenebrisScene::wellBodies)).aim(0.5, 0.0, 12.0)
						.camera(CAMERA).focus(0.5, 1.0, 10.0).input(Inputs.rHold(81)).at("charge-40", 40).at("charge-80", 80)
						.when("release-3", run -> run.released(3)).when("hold-30", run -> run.released(30))
						.when("bite-40", run -> run.released(41)).when("collapse-6", run -> run.released(206)).limit(300),
				look("5.2", "eclipse_well-family").moveset(REND).learn("eclipse_well").scene(with(LooksTenebrisScene::wellBodies))
						.aim(0.5, 1.0, 12.0).camera(CAMERA).input(Inputs.heavy(-1)).at("hold-60", 60).limit(70),
				// 5.3 Gloam's cut: a hit, a miss, and an ambush from shade.
				look("5.3", "gloam_laceration").select(GLOAM).scene(with(LooksTenebrisScene::near)).aim(0.5, 1.2, 4.0).camera(CAMERA)
						.input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.UMBRA_SLASH, 2)).when("t5", run -> run.cue(Form.UMBRA_SLASH, 5))
						.when("t10", run -> run.cue(Form.UMBRA_SLASH, 10)).limit(25),
				look("5.3", "gloam_laceration-miss").select(GLOAM).scene(with((level, player) -> { })).aim(0.5, 1.2, 4.0)
						.camera(CAMERA).input(Inputs.rCast()).when("t5", run -> run.cue(Form.UMBRA_SLASH, 5)).limit(20),
				look("5.3", "gloam_laceration-ambush").select(GLOAM).scene(with(LooksTenebrisScene::ambush)).aim(0.5, 1.2, 4.0)
						.camera(CAMERA).input(Inputs.rCast()).when("t5", run -> run.cue(Form.UMBRA_SLASH, 5)).limit(20),
				// 5.4 Gloam's crack: a charged whip snapped, and a tap chain's finisher.
				look("5.4", "gloam_crack").moveset(GLOAM).scene(with(LooksTenebrisScene::line)).aim(0.5, 1.2, 6.0).camera(90)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(32)))
						.when("t2", run -> run.tick() > 32 && run.cue(Form.STRAND_ACCENT, 2))
						.when("t8", run -> run.tick() > 32 && run.cue(Form.STRAND_ACCENT, 8)).limit(60),
				look("5.4", "gloam_crack-finisher").moveset(GLOAM).scene(with(LooksTenebrisScene::near)).aim(0.5, 1.2, 4.0).camera(90)
						.input(Inputs.clicks(0, 8, 16)).at("t2", 19).at("t6", 23).limit(30),
				// 5.5 Gloam's lash: the orb at 15 and 30, the whip mid-throw, a tap landing.
				look("5.5", "gloam_lash").moveset(GLOAM).scene(with(LooksTenebrisScene::line)).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.turn(31, 33, 10.0F)))
						.at("orb-15", 15).at("orb-30", 30).at("throw", 33).limit(40),
				look("5.5", "gloam_tap").moveset(GLOAM).scene(with(LooksTenebrisScene::near)).aim(0.5, 1.2, 4.0).camera(CAMERA)
						.input(Inputs.light()).at("landing", 5).limit(15),
				// 5.6 Umbral Step: landing on the deepslate strip, and on concrete, each laid with shade.
				look("5.6", "umbral_step-strip").select("umbral_step").scene(with((level, player) -> shade(level, player, 0.5, 5.5)))
						.aim(0.5, 0.0, 5.5).camera(90).focus(0.5, 1.0, 3.0).input(Inputs.rCast())
						.when("depart-4", run -> run.cue(Form.TELEPORT, 4)).when("arrive-6", run -> run.cue(Form.UMBRA_ARRIVAL, 6))
						.when("depart-10", run -> run.cue(Form.TELEPORT, 10)).when("arrive-14", run -> run.cue(Form.UMBRA_ARRIVAL, 14))
						.limit(30),
				look("5.6", "umbral_step-concrete").select("umbral_step").scene(with((level, player) -> shade(level, player, 0.5, 10.5)))
						.aim(0.5, 0.0, 10.5).camera(90).focus(0.5, 1.0, 5.5).input(Inputs.rCast())
						.when("depart-4", run -> run.cue(Form.TELEPORT, 4)).when("arrive-6", run -> run.cue(Form.UMBRA_ARRIVAL, 6))
						.when("depart-10", run -> run.cue(Form.TELEPORT, 10)).when("arrive-14", run -> run.cue(Form.UMBRA_ARRIVAL, 14))
						.limit(30),
				// 5.7 The shade step across the strip, and through a body.
				look("5.7", "shade_step").cradle(EnumBloodTemper.TENEBRIS, "").learn("umbral_step")
						.scene(with((level, player) -> shade(level, player, 0.5, 6.0))).aim(0.5, 1.2, 8.0).camera(90).focus(0.5, 1.0, 4.0)
						.input(Inputs.move()).when("t3", run -> run.cue(Form.SHADE_STEP, 3)).when("t6", run -> run.cue(Form.SHADE_STEP, 6))
						.limit(20),
				look("5.7", "shade_step-through").cradle(EnumBloodTemper.TENEBRIS, "").learn("umbral_step")
						.scene(with(LooksTenebrisScene::stepThrough)).aim(0.5, 1.2, 8.0).camera(90).focus(0.5, 1.0, 4.0)
						.input(Inputs.move()).when("t3", run -> run.cue(Form.SHADE_STEP, 3)).when("t6", run -> run.cue(Form.SHADE_STEP, 6))
						.limit(20),
				// 5.8 Umbral Reversal with two bodies at the origin.
				look("5.8", "umbral_reversal").select("umbral_reversal").scene(with(LooksTenebrisScene::reversal)).aim(0.5, 1.2, 5.0)
						.camera(90).focus(0.5, 1.0, -2.0).input(Inputs.rCast()).at("t2", 3).at("t5", 6).at("t12", 13).limit(25),
				// 5.9 Void Shroud.
				look("5.9", "void_shroud").select("void_shroud").scene(with(LooksTenebrisScene::near)).aim(0.5, 1.2, 4.0).camera(CAMERA)
						.focus(0.5, 1.2, 0.5).input(Inputs.rCast())
						.when("t3", run -> run.cue(Form.VEIL, 3)).when("t8", run -> run.cue(Form.VEIL, 8))
						.when("t14", run -> run.cue(Form.VEIL, 14)).limit(25),
				// 5.10 The slip: drawn in shade, a husk's blow slipped, and the re-form.
				look("5.10", "veil_slip").cradle(EnumBloodTemper.TENEBRIS, "").learn("void_shroud").scene(with(LooksTenebrisScene::slipYard))
						.aim(0.5, 1.2, 2.0).camera(CAMERA).focus(0.5, 1.2, 1.0).input(Inputs.guard(-1)).server(24, LooksClientReview::swing)
						.at("drawn", 20).at("struck-1", 26).at("struck-5", 30).at("reform-30", 55).limit(65),
				// 5.11 Penumbral Drift walked in a curve, and its end.
				look("5.11", "penumbral_drift").select("penumbral_drift").scene(with(LooksTenebrisScene::area)).aim(0.5, 1.4, 8.0).follow()
						.camera(90).focus(0.5, 1.2, 3.0).input(Inputs.both(Inputs.rHold(50), Inputs.both(Inputs.walk(4, 50), Inputs.turn(4, 50, 2.0F))))
						.at("mid", 30).when("end-10", run -> run.released(10)).limit(70),
				// 5.12 The dome: held to 10, 30 and full at 66.
				look("5.12", "eclipse_dome").moveset(ECLIPSE).scene(with(LooksTenebrisScene::area)).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.focus(0.5, 2.0, 0.5).input(Inputs.heavy(-1)).at("hold-10", 10).at("hold-30", 30).at("hold-66", 66).limit(75),
				// 5.13 The flash under a full dome.
				look("5.13", "eclipse_flash").moveset(ECLIPSE).scene(with(LooksTenebrisScene::area)).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.focus(0.5, 2.0, 0.5).input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(62)))
						.at("t3", 65).at("t6", 68).at("t16", 78).limit(85),
				// 5.14 The cone: the R cast into the line.
				look("5.14", "blood_eclipse").select(ECLIPSE).scene(with(LooksTenebrisScene::line)).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.rCast()).at("t3", 3).at("eclipse", 10).at("cover-20", 20).limit(30),
				// 5.15 Eclipse Snuff on three lit candles and a campfire, and the hung field it leaves.
				look("5.15", "eclipse_snuff").learn(ECLIPSE).grip(StaffGrip.OPEN).scene(with(LooksTenebrisScene::lights))
						.aim(0.5, 0.3, 4.5).camera(CAMERA).focus(0.5, 1.0, 4.5).input(Inputs.absorb(40))
						.when("candle-1", run -> run.cue(Form.UMBRA_MIST, 1) || run.tick() >= 14)
						.when("candle-6", run -> run.cue(Form.UMBRA_MIST, 6) || run.tick() >= 19)
						.when("field", run -> run.released(20)).limit(80),
				// 5.16 Umbral Rend on three Obscured bodies.
				look("5.16", "umbral_rend").select(REND).scene(with(LooksTenebrisScene::obscuredLine)).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.UMBRAL_REND, 2)).when("t6", run -> run.cue(Form.UMBRAL_REND, 6))
						.when("t9", run -> run.cue(Form.UMBRAL_REND, 9)).when("t15", run -> run.cue(Form.UMBRAL_REND, 15)).limit(30),
				// 5.17 The seam: held on the Obscured line.
				look("5.17", "umbral_rend-seam").moveset(REND).scene(with(LooksTenebrisScene::obscuredLine)).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).input(Inputs.heavy(-1)).at("hold-12", 12).at("hold-24", 24).limit(30),
				// 5.18 The Living Baghnakh: a chain hit, and a blindside from behind an Obscured husk.
				look("5.18", "living_claws").cradle(EnumBloodTemper.TENEBRIS, "").form("conjure_claws").scene(with(LooksTenebrisScene::close))
						.aim(0.5, 1.2, 1.8).camera(CAMERA).focus(0.5, 1.2, 1.5).input(Inputs.light()).at("hit-3", 3).limit(15),
				look("5.18", "living_claws-blindside").cradle(EnumBloodTemper.TENEBRIS, "").form("conjure_claws")
						.scene(with(LooksTenebrisScene::turnedAway)).aim(0.5, 1.2, 1.8).camera(CAMERA).focus(0.5, 1.2, 1.5)
						.input(Inputs.light()).at("t3", 3).at("t10", 10).limit(20),
				// 5.19 A Will's Gloam and Void Shroud.
				look("5.19", "will-gloam_laceration").learn(GLOAM).scene(with(LooksTenebrisScene::will)).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, GLOAM))
						.at("t3", 4).at("t8", 9).limit(15).note("a Will stands in for Vesper, the Drudges and the Loom"),
				look("5.19", "will-void_shroud").learn("void_shroud").scene(with(LooksTenebrisScene::will)).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "void_shroud"))
						.at("t3", 4).at("t8", 9).limit(15),
				// 5.20 The Obscured and Veiled marks.
				look("5.20", "obscured_marks").scene(with(LooksTenebrisScene::marked)).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.focus(0.5, 1.2, 3.0).at("marks", 10).limit(15));
	}

	// ── Staging, on the server ──

	/** The deepslate strip across the cast line, then {@code inner}. */
	private static BiConsumer<ServerLevel, ServerPlayer> with(BiConsumer<ServerLevel, ServerPlayer> inner) {
		return (level, player) -> {
			LooksClientReview.fill(level, -24, -1, 4, 24, -1, 6, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
			inner.accept(level, player);
		};
	}

	/** A Tenebris pool laid at an offset and turned to shade, so the ground there is dark. */
	static void shade(ServerLevel level, ServerPlayer player, double x, double z) {
		var laid = BloodPools.spill(level, LooksClientReview.at(x, 0.0, z), Direction.UP, 120.0F,
				BloodPool.mask(List.of(EnumBloodTemper.TENEBRIS)), ResourceLocation.withDefaultNamespace("pig"), player);
		laid.ifPresent(pool -> {
			var enemies = SympathyService.enemies(player, pool.anchor(), SympathyRules.REACH, SympathyRules.MAX_TARGETS);
			WokenReaction turn = TenebrisWaking.TURN;
			float spent = turn.wake(new WokenReaction.Waking(level, player, pool, enemies, RandomSource.create(3L)));
			if (spent > 0.0F) BloodPools.take(level, pool, spent, BloodPools.Removal.WOKEN);
		});
	}

	/** Three bodies along the line at four, six and eight blocks, a block left, on it, a block right. */
	private static void line(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 1.5, 4.0), husk(level, 0.5, 6.0), husk(level, -0.5, 8.0));
	}

	private static void near(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 4.0));
	}

	/** Four bodies, two at half an eight-block radius and two at its edge. */
	private static void area(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 4.5, 0.5), husk(level, -3.5, 1.5), husk(level, 0.5, 8.5), husk(level, -6.5, 5.0));
	}

	/** The well's bodies round where it lands, twelve blocks out. */
	private static void wellBodies(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 2.5, 12.0), husk(level, -1.5, 12.5), husk(level, 0.5, 15.5), husk(level, 4.5, 9.5));
	}

	/** The caster in shade, a body ahead: the cut's ambush. */
	private static void ambush(ServerLevel level, ServerPlayer player) {
		shade(level, player, 0.5, 0.5);
		near(level, player);
	}

	/** Shade past a body standing in the step's line. */
	private static void stepThrough(ServerLevel level, ServerPlayer player) {
		shade(level, player, 0.5, 6.5);
		mobs(husk(level, 0.5, 3.5));
	}

	/** Two bodies by the caster, shade behind them where the reversal lands. */
	private static void reversal(ServerLevel level, ServerPlayer player) {
		shade(level, player, 0.5, -5.0);
		mobs(husk(level, 1.5, 2.0), husk(level, -0.5, 2.5));
	}

	/** The caster in shade, a husk with its own goals two blocks off to strike them. */
	private static void slipYard(ServerLevel level, ServerPlayer player) {
		shade(level, player, 0.5, 0.5);
		Husk husk = EntityType.HUSK.create(level);
		if (husk == null) return;
		var pos = LooksClientReview.at(-0.5, 0, 2.0);
		husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		husk.setPersistenceRequired();
		husk.setSilent(true);
		level.addFreshEntity(husk);
		mobs(husk);
	}

	/** Three lit candles and a lit campfire four blocks ahead. */
	private static void lights(ServerLevel level, ServerPlayer player) {
		var candle = Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true);
		LooksClientReview.set(level, -1, 0, 4, candle);
		LooksClientReview.set(level, 0, 0, 5, candle);
		LooksClientReview.set(level, 1, 0, 4, candle);
		LooksClientReview.set(level, 2, 0, 5, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
	}

	/** The line, every body Obscured. */
	private static void obscuredLine(ServerLevel level, ServerPlayer player) {
		line(level, player);
		for (var body : LooksClientReview.sceneBodies(level))
			if (body instanceof Husk husk) SchoolStates.apply(player, husk, SchoolState.OBSCURED, 200);
	}

	private static void close(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 1.8));
	}

	/** An Obscured husk close ahead, its back to the caster. */
	private static void turnedAway(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 1.8, 0.0F);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.OBSCURED, 200);
		mobs(husk);
	}

	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 5.0));
	}

	/** Husks Obscured, and one Veiled, side by side. */
	private static void marked(ServerLevel level, ServerPlayer player) {
		Husk a = husk(level, -1.5, 4.0), b = husk(level, 0.5, 4.0), c = husk(level, 2.5, 4.0);
		if (a != null) SchoolStates.apply(player, a, SchoolState.OBSCURED, 400);
		if (b != null) SchoolStates.apply(player, b, SchoolState.OBSCURED, 400, 3);
		if (c != null) SchoolStates.apply(player, c, SchoolState.VEILED, 400);
		mobs(a, b, c);
	}
}
