package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.CauteryGuard;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.UpdraftMove;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Flammeus's looks ({@code docs/looks/flammeus.md}) on smooth stone, the third-person camera 35 degrees off the look line
 * on the caster's right: every R cast and held Sculpting, the moveset's sear, lash, seed, paint, Cautery and Updraft, the
 * Searing payoff and a Will's Pyretic Forge. Husks stand in for the brief's zombies, which the noon sun would burn.
 */
public final class LooksFlammeusScene implements LooksClientReview.Scene {
	private static final String TICKER = "looks.flammeus";
	/** The heavy family the school's light, guard and movement are taken under, as the moveset scene does. */
	private static final String VITRIC = "vitric_combustion";
	private static final double CAMERA = 145.0D;

	@Override
	public String school() {
		return "flammeus";
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 6.1 Crimson Flame Conjuration's R cast at the floor six blocks ahead.
				look("6.1", "crimson_flame_conjuration").select("crimson_flame_conjuration").aim(0.5, 0.0, 6.5).camera(CAMERA)
						.focus(0.5, 0.6, 6.5).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.FLAME_CONJURE, 2)).when("t6", run -> run.cue(Form.FLAME_CONJURE, 6))
						.when("t14", run -> run.cue(Form.FLAME_CONJURE, 14)).when("t26", run -> run.cue(Form.FLAME_CONJURE, 26)).limit(50),
				// 6.2 Flame Kindle: held Projection from the open grip on two unlit candles and an unlit campfire.
				look("6.2", "flame_kindle").learn("crimson_flame_conjuration").grip(StaffGrip.OPEN).scene(LooksFlammeusScene::candles)
						.aim(0.5, 0.3, 4.5).camera(CAMERA).focus(0.5, 0.5, 4.5).input(Inputs.project(-1))
						.when("t2", run -> run.cue(Form.FLAME_CONJURE, 2)).when("t6", run -> run.cue(Form.FLAME_CONJURE, 6))
						.when("t14", run -> run.cue(Form.FLAME_CONJURE, 14)).limit(50),
				// 6.3 Flame Paint: the heavy laying a line of cells from four to nine blocks out over a husk, then the flare.
				look("6.3", "flame_paint").moveset("crimson_flame_conjuration").scene(LooksFlammeusScene::paintHusk)
						.aim(0.5, 0.0, 4.0).camera(CAMERA).focus(0.5, 0.6, 6.5)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.tilt(2, 20, 0.9F)))
						.at("cells-2", 4).at("cells-40", 40).at("cells-90", 90).limit(100),
				look("6.3", "flame_paint-flare").moveset("crimson_flame_conjuration").scene(LooksFlammeusScene::paintHusk)
						.aim(0.5, 0.0, 4.0).camera(CAMERA).focus(0.5, 0.8, 6.5)
						.input(Inputs.both(Inputs.both(Inputs.heavy(-1), Inputs.tilt(2, 20, 0.9F)), Inputs.clicks(30)))
						.when("flare-2", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 2))
						.when("flare-8", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 8))
						.when("flare-16", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 16)).limit(70),
				// 6.4 Pyretic Forge's R cast with sixteen raw iron in hand, the caster turned three quarters to the camera.
				look("6.4", "pyretic_forge").select("pyretic_forge").hold(() -> new ItemStack(Items.RAW_IRON, 16))
						.aim(0.5, 1.0, 6.0).camera(40).focus(0.5, 1.2, 0.8).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.FORGE, 2)).when("t6", run -> run.cue(Form.FORGE, 6))
						.when("t9", run -> run.cue(Form.FORGE, 9)).when("t12", run -> run.cue(Form.FORGE, 12))
						.when("t20", run -> run.cue(Form.FORGE, 20)).limit(40),
				// 6.5 Pyretic Forge held: on eight dropped raw iron, and on a cobblestone block its infusion fires.
				look("6.5", "pyretic_forge-items").learn("pyretic_forge").grip(StaffGrip.OPEN).scene(LooksFlammeusScene::droppedIron)
						.aim(0.5, 0.15, 3.5).camera(CAMERA).focus(0.5, 0.3, 3.5).input(Inputs.project(-1))
						.when("t4", run -> run.cue(Form.FORGE, 4)).when("t12", run -> run.cue(Form.FORGE, 12)).limit(60),
				look("6.5", "pyretic_forge-block").learn("pyretic_forge").grip(StaffGrip.OPEN).scene(LooksFlammeusScene::cobble)
						.aim(0.5, 1.0, 3.5).camera(CAMERA).focus(0.5, 0.6, 3.5).input(Inputs.project(-1))
						.when("t2", run -> run.cue(Form.FORGE, 2)).when("t8", run -> run.cue(Form.FORGE, 8))
						.when("t16", run -> run.cue(Form.FORGE, 16)).limit(220)
						.note("the block's moments wait on its conversion, which takes the infusion's whole time"),
				// 6.6 A Will's Pyretic Forge on a husk.
				look("6.6", "will-pyretic_forge").learn("pyretic_forge").scene(LooksFlammeusScene::will).aim(0.5, 1.2, 8.5)
						.focus(-1.5, 1.2, 6.0).camera(90).server(0, (level, player) -> LooksAnimusScene.willCast(level, "pyretic_forge"))
						.at("t6", 7).at("t9", 10).at("t12", 13).at("t20", 21).limit(30),
				// 6.7 Sanguine Ignition among the area bodies.
				look("6.7", "sanguine_ignition").select("sanguine_ignition").scene(LooksFlammeusScene::areaAtCaster)
						.aim(0.5, 1.2, 6.0).camera(CAMERA).focus(0.5, 0.5, 0.5).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.IGNITION, 2)).when("t5", run -> run.cue(Form.IGNITION, 5))
						.when("t9", run -> run.cue(Form.IGNITION, 9)).when("t15", run -> run.cue(Form.IGNITION, 15)).limit(40),
				// 6.8 Vitric Combustion's R: the charge, and the blast among bodies ten blocks out.
				look("6.8", "vitric_combustion").select("vitric_combustion").scene(LooksFlammeusScene::areaFar)
						.aim(0.5, 0.0, 10.5).camera(CAMERA).input(Inputs.rHold(60))
						.at("charge-20", 20).at("charge-40", 40).at("charge-58", 58)
						.when("blast-2", run -> run.cue(Form.GLASS, 2)).when("blast-6", run -> run.cue(Form.GLASS, 6))
						.when("blast-14", run -> run.cue(Form.GLASS, 14)).when("blast-24", run -> run.cue(Form.GLASS, 24)).limit(110),
				// 6.9 The vitric seed: held to full, annealed and waiting on its fuse, blown among husks, and guttered unblown.
				look("6.9", "vitric_seed").moveset(VITRIC).scene(LooksFlammeusScene::seedFar).aim(0.5, 0.0, 8.0).camera(CAMERA)
						.input(Inputs.heavy(-1)).at("held-10", 10).at("held-20", 20).at("held-40", 40).limit(50),
				look("6.9", "vitric_seed-annealed").moveset(VITRIC).scene(LooksFlammeusScene::seedFar).aim(0.5, 0.0, 8.0).camera(CAMERA)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(44)))
						.when("annealed-20", run -> run.cue(Form.VITRIC_SEED_ANNEALED, 20)).limit(100),
				look("6.9", "vitric_seed-burst").moveset(VITRIC).scene(LooksFlammeusScene::seedNear).aim(0.5, 0.0, 8.0).camera(CAMERA)
						.input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(44)))
						.when("burst-2", run -> run.cue(Form.VITRIC_SEED_BURST, 2)).when("burst-8", run -> run.cue(Form.VITRIC_SEED_BURST, 8))
						.when("burst-16", run -> run.cue(Form.VITRIC_SEED_BURST, 16)).limit(180),
				look("6.9", "vitric_seed-gutter").moveset(VITRIC).scene(LooksFlammeusScene::seedFar).aim(0.5, 0.0, 8.0).camera(CAMERA)
						.input(Inputs.heavy(16)).when("gutter-6", run -> run.cue(Form.VITRIC_SEED_BURST, 6) || run.released(10)).limit(40),
				// 6.10 Cauterizing Rebuke's R: clean, and purging poison and wither; the caster faces the camera.
				look("6.10", "cauterizing_rebuke").select("cauterizing_rebuke").scene(LooksFlammeusScene::areaAtCaster)
						.aim(0.5, 1.2, 6.0).camera(30).focus(0.5, 1.0, 0.5).input(Inputs.rCast())
						.at("t1", 2).at("t4", 5).at("t8", 9).at("t18", 19).limit(30),
				look("6.10", "cauterizing_rebuke-purge").select("cauterizing_rebuke").scene(LooksFlammeusScene::poisoned)
						.aim(0.5, 1.2, 6.0).camera(30).focus(0.5, 1.0, 0.5).input(Inputs.rCast())
						.at("t1", 2).at("t4", 5).at("t8", 9).at("t18", 19).limit(30),
				// 6.11 Cautery: raised, drinking a skeleton's arrow, and vented at heat 2, 6 and 12.
				look("6.11", "cautery").moveset(VITRIC).learn("cauterizing_rebuke").scene(LooksFlammeusScene::archer)
						.aim(0.5, 1.4, 8.5).camera(CAMERA).focus(0.5, 1.2, 2.0).input(Inputs.guard(-1))
						.server(16, LooksClientReview::shoot)
						.at("raised-2", 2).when("drink-3", run -> run.cue(Form.CAUTERY_DRINK, 3) || run.tick() >= 40)
						.at("raised-20", 44).limit(60),
				vent(2), vent(6), vent(12),
				// 6.12 and 6.21 Scalding Updraft's R and its three forms' R casts.
				updraftCast("scalding_updraft", false), updraftCast("soaring_updraft", false),
				updraftCast("suspended_updraft", false).at("t20", 21), updraftCast("expulsive_updraft", true),
				// 6.13 The Searing payoff: a Searing husk caught in a full Vitric Combustion, which spends the burn.
				look("6.13", "searing_payoff").select("vitric_combustion").scene(LooksFlammeusScene::searingHusk)
						.aim(0.5, 0.0, 5.5).camera(CAMERA).focus(0.5, 0.8, 5.0).input(Inputs.rHold(60))
						.when("t1", run -> run.cue(Form.IGNITION, 1) || run.released(6)).when("t4", run -> run.cue(Form.IGNITION, 4) || run.released(9))
						.when("t10", run -> run.cue(Form.IGNITION, 10) || run.released(15)).limit(90),
				// 6.14 Searing Lash's R at the five-block husk of a file.
				look("6.14", "searing_lash").select("searing_lash").scene(LooksFlammeusScene::file).aim(0.5, 1.5, 5.5)
						.camera(CAMERA).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.SEARING_LASH, 2)).when("t5", run -> run.cue(Form.SEARING_LASH, 5))
						.when("t9", run -> run.cue(Form.SEARING_LASH, 9)).when("t14", run -> run.cue(Form.SEARING_LASH, 14)).limit(30),
				// 6.15 The sear down the file.
				look("6.15", "sear").moveset(VITRIC).learn("searing_lash").scene(LooksFlammeusScene::file).aim(0.5, 1.2, 7.0)
						.camera(CAMERA).input(Inputs.light())
						.when("t1", run -> run.cue(Form.STRAND_ACCENT, 1)).when("t3", run -> run.cue(Form.STRAND_ACCENT, 3))
						.when("t5", run -> run.cue(Form.STRAND_ACCENT, 5)).when("t9", run -> run.cue(Form.STRAND_ACCENT, 9)).limit(25),
				// 6.16 Searing Lash's heavy: the charge, a thrown and live whip, a snap's crack, and the fade.
				look("6.16", "searing_lash-heavy").moveset("searing_lash").scene(LooksFlammeusScene::arc).aim(0.5, 1.2, 5.5)
						.camera(CAMERA).input(Inputs.heavy(-1)).at("charge-20", 20).at("charge-40", 40).limit(50),
				look("6.16", "searing_lash-throw").moveset("searing_lash").scene(LooksFlammeusScene::arc).aim(-1.5, 1.2, 5.0)
						.camera(CAMERA).input(Inputs.both(Inputs.heavy(-1), Inputs.both(Inputs.turn(42, 44, 10.0F), Inputs.turn(46, 50, -6.0F))))
						.at("throw-2", 44).at("live-8", 50).at("fade-10", 66).limit(80),
				look("6.16", "searing_lash-crack").moveset("searing_lash").scene(LooksFlammeusScene::arc).aim(0.5, 1.2, 5.5)
						.camera(CAMERA).input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(30)))
						.when("crack", run -> run.tick() > 30 && run.cue(Form.STRAND_ACCENT, 2)).limit(50),
				// 6.17 Furnace Veins' R channel among bodies and two Frozen Cruor blocks.
				look("6.17", "furnace_veins").select("furnace_veins").scene(LooksFlammeusScene::veinsYard).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).focus(0.5, 0.3, 1.5).input(Inputs.rHold(36))
						.at("t4", 4).at("t10", 10).at("t30", 30).when("release-6", run -> run.released(6)).limit(60),
				// 6.18 Furnace Veins held on a row of three loaded furnaces.
				look("6.18", "furnace_veins-held").learn("furnace_veins").grip(StaffGrip.OPEN).scene(LooksFlammeusScene::furnaces)
						.aim(0.5, 0.5, 4.5).camera(CAMERA).focus(0.5, 0.8, 4.5).input(Inputs.project(-1))
						.when("t2", run -> run.cue(Form.FURNACE, 2)).when("t8", run -> run.cue(Form.FURNACE, 8))
						.at("t30", 34).limit(50),
				// 6.19 Phoenix Debt: armed (its ready heart), then a lethal blow, the eruption, the beats and the fold.
				look("6.19", "phoenix_debt").passive("phoenix_debt").aim(0.5, 1.6, 6.0).camera(25).focus(0.5, 1.5, 0.5)
						.server(30, (level, player) -> player.hurt(level.damageSources().generic(), 1000.0F))
						.when("ready", run -> run.tick() >= 26).when("t3", run -> run.cue(Form.PHOENIX, 3))
						.when("t10", run -> run.cue(Form.PHOENIX, 10)).when("t20", run -> run.cue(Form.PHOENIX, 20))
						.when("t30", run -> run.cue(Form.PHOENIX, 30)).when("t42", run -> run.cue(Form.PHOENIX, 42)).limit(110),
				// 6.20 and 6.21 The Updraft: Scalding, Soaring looking up, Expulsive sneaking, the hang, the slam.
				look("6.20", "updraft-scalding").moveset(VITRIC).learn("scalding_updraft").scene(LooksFlammeusScene::fresh)
						.aim(0.5, 3.6, 4.0).camera(100).focus(0.5, 2.0, 0.5).input(Inputs.move()).at("t2", 2).at("t8", 8).limit(20),
				look("6.20", "updraft-soaring").also("6.21").follow().moveset(VITRIC).learn("scalding_updraft", "soaring_updraft")
						.scene(LooksFlammeusScene::fresh).aim(0.5, 9.0, 4.0).camera(100).focus(0.5, 3.0, 0.5).input(Inputs.move())
						.at("t6", 6).limit(20),
				look("6.20", "updraft-expulsive").moveset(VITRIC).learn("scalding_updraft", "expulsive_updraft")
						.scene(LooksFlammeusScene::throwHusks).aim(0.5, 1.6, 4.0).camera(100).focus(0.5, 1.0, 1.0).sneak()
						.input(Inputs.move()).at("t4", 4).limit(20),
				look("6.20", "updraft-hang").follow().moveset(VITRIC).learn("scalding_updraft", "soaring_updraft", "suspended_updraft")
						.scene(LooksFlammeusScene::fresh).aim(-1.5, 30.0, 2.5).camera(100).focus(0.5, 6.0, 1.0).rise(4.0)
						.input(Inputs.moveHold(-1))
						.when("hang-5", run -> run.since("hang", UpdraftMove.hanging(run.player())) >= 5)
						.when("hang-25", run -> run.since("hang", UpdraftMove.hanging(run.player())) >= 25).limit(90),
				look("6.20", "updraft-slam").follow().moveset(VITRIC).learn("scalding_updraft", "soaring_updraft", "suspended_updraft")
						.scene(LooksFlammeusScene::fresh).aim(-1.5, 30.0, 2.5).camera(100).focus(0.5, 3.0, 1.0).rise(2.0)
						.input(Inputs.both(Inputs.moveHold(-1), Inputs.tilt(30, 36, 25.0F)))
						.when("slam-2", run -> run.cue(Form.UPDRAFT_SLAM, 2)).when("slam-8", run -> run.cue(Form.UPDRAFT_SLAM, 8))
						.limit(140));
	}

	private static Look vent(int heat) {
		return look("6.11", "cautery-vent-heat" + heat).moveset(VITRIC).learn("cauterizing_rebuke")
				.scene((level, player) -> ventHusks(level, player, heat)).aim(0.5, 1.2, 6.0).camera(CAMERA).focus(0.5, 0.8, 4.5)
				.input(Inputs.guard(24))
				.when("vent-1", run -> run.cue(Form.CAUTERY_VENT, 1)).when("vent-5", run -> run.cue(Form.CAUTERY_VENT, 5))
				.when("vent-12", run -> run.cue(Form.CAUTERY_VENT, 12)).when("vent-20", run -> run.cue(Form.CAUTERY_VENT, 20)).limit(70);
	}

	private static Look updraftCast(String id, boolean area) {
		Look updraft = look("6.12", id).also("6.21").learn("scalding_updraft").select(id).aim(0.5, 1.6, 6.0).camera(100)
				.focus(0.5, 1.5, 0.5).rise(1.0).input(Inputs.rCast())
				.when("t2", run -> run.cue(Form.UPDRAFT, 2)).when("t6", run -> run.cue(Form.UPDRAFT, 6))
				.when("t12", run -> run.cue(Form.UPDRAFT, 12)).limit(40);
		return area ? updraft.scene(LooksFlammeusScene::areaAtCaster) : updraft.scene(LooksFlammeusScene::fresh);
	}

	// ── Staging, on the server ──

	/** Every Flammeus session a look before may have left running, ended. */
	private static void fresh(ServerLevel level, ServerPlayer player) {
		UpdraftMove.logout(player);
		player.clearFire();
	}

	private static void candles(ServerLevel level, ServerPlayer player) {
		LooksClientReview.set(level, 0, 0, 4, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
		LooksClientReview.set(level, 1, 0, 4, Blocks.RED_CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
		LooksClientReview.set(level, -1, 0, 5, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false)
				.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
	}

	/** A husk standing on the fourth cell of the painted line. */
	private static void paintHusk(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 7.5));
	}

	private static void droppedIron(ServerLevel level, ServerPlayer player) {
		Vec3 at = LooksClientReview.at(0.5, 0.0, 3.5);
		ItemEntity iron = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.RAW_IRON, 8), 0, 0, 0);
		iron.setUnlimitedLifetime();
		level.addFreshEntity(iron);
		mobs(iron);
	}

	private static void cobble(ServerLevel level, ServerPlayer player) {
		LooksClientReview.set(level, 0, 0, 3, Blocks.COBBLESTONE.defaultBlockState());
	}

	/** A Will standing still two blocks to the caster's left, and a husk ahead for it to cast at. */
	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 8.5));
	}

	/** Four husks on a ring of 2.5 blocks round the caster, and one at 4.5 where the reach ends. */
	private static void areaAtCaster(ServerLevel level, ServerPlayer player) {
		fresh(level, player);
		mobs(husk(level, 3.0, 0.5), husk(level, -2.0, 0.5), husk(level, 0.5, 3.0), husk(level, 0.5, -2.0), husk(level, 3.7, 3.7));
	}

	/** The area's husks round a point ten blocks out. */
	private static void areaFar(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 3.0, 10.5), husk(level, -2.0, 10.5), husk(level, 0.5, 13.0), husk(level, 0.5, 8.0), husk(level, 3.7, 13.7));
	}

	/** Husks well off the seed, so it waits on its fuse. */
	private static void seedFar(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, -3.5, 11.0), husk(level, 4.0, 11.5));
	}

	/** Husks round the seed, so it blows. */
	private static void seedNear(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, -0.7, 7.4), husk(level, 1.8, 8.6), husk(level, 0.3, 9.8));
	}

	/** The area's husks, the caster poisoned and withering so the Rebuke purges two. */
	private static void poisoned(ServerLevel level, ServerPlayer player) {
		areaAtCaster(level, player);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
		player.addEffect(new MobEffectInstance(MobEffects.WITHER, 400, 0));
	}

	/** A skeleton at eight blocks to loose at the raised guard. */
	private static void archer(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.skeleton(level, 0.5, 8.5));
	}

	/** A husk where the slug stops and one behind it; the guard banked to {@code heat} once raised, then let go. */
	private static void ventHusks(ServerLevel level, ServerPlayer player, int heat) {
		mobs(husk(level, 0.5, 5.5), husk(level, 1.2, 7.5));
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (ticks[0] > 120) return false;
			if (!CauteryGuard.raised(caster)) return true;
			CauteryGuard.setHeat(caster, heat);
			return false;
		});
	}

	/** A husk carrying Searing, four blocks ahead. */
	private static void searingHusk(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 5.5);
		mobs(husk);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.SEARING, 400, 3);
	}

	/** Three husks at three, five and seven blocks along the look. */
	private static void file(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 3.5), husk(level, 0.5, 5.5), husk(level, 0.5, 7.5));
	}

	/** Three husks on an arc at five blocks. */
	private static void arc(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.5), husk(level, -2.5, 4.5), husk(level, 3.5, 4.5));
	}

	/** The area's husks and two Frozen Cruor blocks three blocks out. */
	private static void veinsYard(ServerLevel level, ServerPlayer player) {
		areaAtCaster(level, player);
		LooksClientReview.set(level, -3, 0, 1, BlockInit.frozen_cruor.get().defaultBlockState());
		LooksClientReview.set(level, 3, 0, -2, BlockInit.frozen_cruor.get().defaultBlockState());
	}

	/** Three furnaces in a row four blocks ahead, raw iron in each and no fuel. */
	private static void furnaces(ServerLevel level, ServerPlayer player) {
		for (int x = -1; x <= 1; x++) {
			var pos = LooksClientReview.block(x, 0, 4);
			level.setBlock(pos, Blocks.FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 2);
			if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity oven) oven.setItem(0, new ItemStack(Items.RAW_IRON, 8));
		}
	}

	/** Husks round the feet for the Expulsive throw. */
	private static void throwHusks(ServerLevel level, ServerPlayer player) {
		fresh(level, player);
		mobs(husk(level, 2.4, 0.5), husk(level, 1.4, 2.4), husk(level, -0.6, 2.6));
	}
}
