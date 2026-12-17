package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTicks;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Ferric's looks ({@code docs/looks/ferric.md}) on smooth quartz, the default row of three husks five blocks ahead:
 * Ironhearted, Iron Retort's R and guard, the Iron Choir, the needles cast and held, Sanguine Magnetism and its item draw,
 * the Rampart and the Spikes, Ferric Recoil, Lodestone Collapse, Sanguine Mending, Lode Draw, Hematic Hewing, the
 * Lodestone mark and payoff, a Will's casts, and the gouge cut.
 */
public final class LooksFerricScene implements LooksClientReview.Scene {
	private static final String TICKER = "looks.ferric";
	private static final double CAMERA = 135.0D;

	@Override
	public String school() {
		return "ferric";
	}

	@Override
	public Block floor() {
		return Blocks.SMOOTH_QUARTZ;
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1 Ironhearted: the charge, the seat, the hearts held, and a heart spent by a husk's blow.
				look("5.1", "ironhearted").select("ironhearted").scene(LooksFerricScene::striker).aim(0.5, 1.4, 5.0).camera(CAMERA)
						.focus(0.5, 1.3, 0.8).input(Inputs.rHold(44)).server(88, LooksClientReview::swing)
						.at("charge-half", 20).at("charge-full", 43).when("seat", run -> run.released(6))
						.when("held", run -> run.released(40)).at("spent", 92).limit(100),
				look("5.1", "ironhearted-front").select("ironhearted").scene(LooksFerricScene::striker).aim(0.5, 1.4, 5.0).camera(10)
						.focus(0.5, 1.3, 0.5).input(Inputs.rHold(44)).when("held", run -> run.released(40)).limit(100),
				// 5.2 Iron Retort's R: cast, armed, and a husk's blow reflected.
				look("5.2", "iron_retort").select("iron_retort").scene(LooksFerricScene::striker).aim(0.5, 1.4, 5.0).camera(CAMERA)
						.focus(0.5, 1.3, 1.0).input(Inputs.rCast()).server(32, LooksClientReview::swing)
						.at("cast", 3).at("armed", 30).at("reflect-bite", 36).at("reflect-shed", 42).limit(50),
				look("5.2", "iron_retort-front").select("iron_retort").scene(LooksFerricScene::striker).aim(0.5, 1.4, 5.0).camera(10)
						.focus(0.5, 1.3, 0.5).input(Inputs.rCast()).at("armed", 30).limit(40),
				// 5.3 The Iron Choir: open, singing a needle, striking an arrow down, and two intercepts left.
				look("5.3", "iron_choir").select("iron_choir").scene(LooksFerricScene::choirYard).aim(0.5, 1.4, 5.0).camera(CAMERA)
						.focus(0.5, 1.3, 2.0).input(Inputs.rHold(60))
						.at("open", 6).at("sing", 22).when("intercept", run -> run.cue(Form.FERRIC_IMPACT, 2) || run.tick() >= 34)
						.at("two-left", 40).limit(70),
				look("5.3", "iron_choir-front").select("iron_choir").scene(LooksFerricScene::row).aim(0.5, 1.4, 5.0).camera(10)
						.focus(0.5, 1.3, 0.5).input(Inputs.rHold(20)).at("open", 6).limit(30),
				// 5.4 The needle R casts: plain, Fan and Lance.
				needles("blood_needle", 20), needles("blood_needle_fan", 20), needles("blood_needle_lance", 30),
				// 5.5 The held volley: two needles, six, loosed; and the quick release's burst.
				look("5.5", "needle_volley").moveset("blood_needle").scene(LooksFerricScene::row).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.input(Inputs.heavy(62)).at("two", 20).at("six", 60).when("loose", run -> run.released(2)).limit(80),
				look("5.5", "needle_volley-burst").moveset("blood_needle").scene(LooksFerricScene::row).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).input(Inputs.heavy(3)).when("burst", run -> run.released(2)).limit(20),
				// 5.6 The Retort guard on a husk that strikes it.
				look("5.6", "iron_retort-guard").cradle(EnumBloodTemper.FERRIC, "").learn("iron_retort").scene(LooksFerricScene::striker)
						.aim(0.5, 1.2, 1.5).camera(CAMERA).focus(0.5, 1.2, 1.0).input(Inputs.guard(40))
						.server(14, LooksClientReview::swing).server(26, LooksClientReview::swing)
						.at("raised", 6).at("turn", 17).at("repel", 30).when("lowered", run -> run.released(3)).limit(55),
				// 5.7 Sanguine Magnetism's pillar among four husks: rising, its field, and the crush at its end.
				look("5.7", "sanguine_magnetism").select("sanguine_magnetism").scene(LooksFerricScene::pillarRing).aim(0.5, 0.0, 8.0)
						.camera(CAMERA).focus(0.5, 1.0, 8.0).input(Inputs.rCast())
						.at("rise", 4).at("field", 40).at("crush", 124).limit(135),
				// 5.8 The item draw: held Absorption on dropped cobblestone.
				look("5.8", "item_draw").learn("sanguine_magnetism").grip(StaffGrip.OPEN).scene(LooksFerricScene::cobbles)
						.aim(0.5, 0.2, 5.0).camera(CAMERA).focus(0.5, 0.5, 3.5).input(Inputs.absorb(-1)).at("draw", 10).limit(20),
				// 5.9 The Rampart: risen, standing, failing.
				look("5.9", "ferric_rampart").select("ferric_rampart").scene(LooksFerricScene::row).aim(0.5, 0.0, 4.0).camera(CAMERA)
						.focus(0.5, 1.2, 4.0).input(Inputs.rCast()).at("rise", 4).at("stand", 100).at("fail", 196).limit(210),
				// 5.10 The Spikes: erupting, standing, shearing.
				look("5.10", "ferric_spikes").select("ferric_spikes").scene(LooksFerricScene::row).aim(0.5, 0.0, 4.0).camera(CAMERA)
						.focus(0.5, 0.8, 4.0).input(Inputs.rCast()).at("erupt", 4).at("stand", 60).at("shear", 116).limit(130),
				// 5.11 Ferric Recoil: banked off a wall, and shoved off a needled husk.
				// The bank needs the caster running at the wall: four blocks of walking, then the press short of it.
				look("5.11", "ferric_recoil-bank").cradle(EnumBloodTemper.FERRIC, "").learn("ferric_recoil").scene(LooksFerricScene::wall)
						.stand(0.5, 0, -1.5).aim(0.5, 1.5, 3.0).camera(90).focus(0.5, 1.2, 1.5)
						.input(Inputs.both(Inputs.walk(0, 14), Inputs.none().then(10, Inputs.move())))
						.when("strike", run -> run.cue(Form.FERRIC_RECOIL, 1)).when("push", run -> run.cue(Form.FERRIC_RECOIL, 4))
						.when("fray", run -> run.cue(Form.FERRIC_RECOIL, 10)).limit(25),
				look("5.11", "ferric_recoil-shove").cradle(EnumBloodTemper.FERRIC, "").learn("ferric_recoil")
						.scene(LooksFerricScene::needledRow).aim(0.5, 1.2, 5.0).camera(90).focus(0.5, 1.2, 2.5).input(Inputs.move())
						.when("strike", run -> run.cue(Form.FERRIC_RECOIL, 1)).when("push", run -> run.cue(Form.FERRIC_RECOIL, 4))
						.when("fray", run -> run.cue(Form.FERRIC_RECOIL, 10)).limit(25),
				// 5.12 Lodestone Collapse at a ring of six husks twelve blocks out, at a small and a full charge.
				collapse("lodestone_collapse-r3", 20), collapse("lodestone_collapse-r7", 74),
				// 5.13 Sanguine Mending held on a damaged pickaxe and on a damaged anvil.
				look("5.13", "sanguine_mending-pickaxe").learn("sanguine_mending").grip(StaffGrip.OPEN).scene(LooksFerricScene::pickaxe)
						.aim(0.5, 0.15, 2.5).camera(CAMERA).focus(0.5, 0.5, 2.0).input(Inputs.project(-1)).at("set", 7).limit(15),
				look("5.13", "sanguine_mending-anvil").learn("sanguine_mending").grip(StaffGrip.OPEN).scene(LooksFerricScene::anvil)
						.aim(0.5, 0.6, 3.5).camera(CAMERA).focus(0.5, 0.6, 3.0).input(Inputs.project(-1))
						.at("set", 7).at("anvil-stage", 84).limit(95),
				// 5.14 Lode Draw on a lode of iron ore running in from a stone face.
				look("5.14", "lode_draw").learn("lode_draw").grip(StaffGrip.OPEN).scene(LooksFerricScene::lode).aim(0.5, 1.5, 2.0)
						.camera(CAMERA).focus(0.5, 1.5, 3.0).input(Inputs.project(36))
						.at("crawl", 30).when("break", run -> run.released(2)).limit(50),
				// 5.15 Hematic Hewing into a stone face: a tunnel, and a face while sneaking.
				look("5.15", "hematic_hewing").select("hematic_hewing").grip(StaffGrip.OPEN).scene(LooksFerricScene::face)
						.aim(0.5, 1.0, 2.0).camera(CAMERA).focus(0.5, 1.2, 2.5).input(Inputs.project(-1))
						.at("strike", 2).at("score", 6).limit(15),
				look("5.15", "hematic_hewing-face").select("hematic_hewing").grip(StaffGrip.OPEN).scene(LooksFerricScene::face).sneak()
						.aim(0.5, 1.0, 2.0).camera(CAMERA).focus(0.5, 1.2, 2.5).input(Inputs.project(-1))
						.at("strike", 2).at("score", 6).limit(15),
				// 5.16 The Lodestone mark on the row, one husk also carrying lodged needles.
				look("5.16", "lodestone_mark").scene(LooksFerricScene::lodestoneRow).aim(0.5, 1.2, 5.0).camera(CAMERA)
						.focus(0.5, 1.2, 5.0).at("mark", 10).limit(15),
				// 5.17 The Lodestone payoff: a Collapse spends the mark on a husk carrying it.
				look("5.17", "lodestone_payoff").select("lodestone_collapse").scene(LooksFerricScene::lodestoneOne).aim(0.5, 0.0, 5.0)
						.camera(CAMERA).focus(0.5, 1.0, 5.0).input(Inputs.rHold(40))
						.when("burst", run -> run.cue(Form.FERRIC_IMPACT, 3) || run.released(8)).limit(70),
				// 5.18 A Will's needles and Iron Retort.
				look("5.18", "will-blood_needle").learn("blood_needle").scene(LooksFerricScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "blood_needle"))
						.at("t3", 4).at("t8", 9).limit(15).note("a Will stands in for Vesper and the Drudges; the Loom echoes are not staged"),
				look("5.18", "will-iron_retort").learn("iron_retort").scene(LooksFerricScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 4.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "iron_retort"))
						.at("t3", 4).at("t20", 21).limit(25),
				// 5.19 Vascular Dowsing's gouge cut swept across a smooth stone wall.
				look("5.19", "gouge_cut").select("vascular_dowsing").grip(StaffGrip.OPEN).scene(LooksFerricScene::wall)
						.aim(-1.5, 1.5, 3.0).camera(CAMERA).focus(0.5, 1.5, 3.0)
						.input(Inputs.both(Inputs.project(-1), Inputs.turn(2, 14, -2.5F))).at("score-2", 6).at("score-12", 14).limit(20));
	}

	private static Look needles(String id, int charge) {
		return look("5.4", id).select(id).scene(LooksFerricScene::row).aim(0.5, 1.2, 5.0).camera(CAMERA)
				.input(Inputs.rHold(charge)).at("charge-half", charge / 2).at("charge-full", charge - 1)
				.when("flight", run -> run.released(3)).limit(charge + 20);
	}

	private static Look collapse(String id, int charge) {
		return look("5.12", id).select("lodestone_collapse").scene(LooksFerricScene::collapseRing).aim(0.5, 0.0, 12.0)
				.camera(CAMERA).focus(0.5, 1.0, 12.0).input(Inputs.rHold(charge)).at("charge", charge - 1)
				.when("field", run -> run.released(3)).when("draw", run -> run.released(10)).when("crush", run -> run.released(15))
				.when("sink", run -> run.released(24)).limit(charge + 40);
	}

	// ── Staging, on the server ──

	/** The default row: three husks at five blocks, a block and a half apart. */
	private static void row(ServerLevel level, ServerPlayer player) {
		mobs(tough(level, -1.0, 5.0), tough(level, 0.5, 5.0), tough(level, 2.0, 5.0));
	}

	/** A husk of 1024 health, so it lives through the scene. */
	private static Husk tough(ServerLevel level, double x, double z) {
		Husk husk = husk(level, x, z);
		if (husk != null) {
			husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024.0D);
			husk.setHealth(husk.getMaxHealth());
		}
		return husk;
	}

	/** One husk a block and a half ahead, to strike the caster when the look asks. */
	private static void striker(ServerLevel level, ServerPlayer player) {
		mobs(tough(level, 0.5, 1.5));
	}

	/** The row, and a skeleton seven blocks out loosing an arrow at the caster every ten ticks while the choir holds. */
	private static void choirYard(ServerLevel level, ServerPlayer player) {
		AbstractSkeleton archer = LooksClientReview.skeleton(level, 3.5, 7.0);
		mobs(tough(level, -1.0, 5.0), tough(level, 0.5, 5.0), archer);
		int[] ticks = {0};
		MovesetTicks.start(player, TICKER, caster -> {
			ticks[0]++;
			if (archer == null || !archer.isAlive() || ticks[0] > 120) return false;
			if (ticks[0] >= 24 && ticks[0] % 10 == 0) LooksClientReview.loose(archer, caster);
			return true;
		});
	}

	/** Four husks five to seven blocks round where the pillar rises, eight blocks out. */
	private static void pillarRing(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.lightHusk(level, -4.5, 8.0), LooksClientReview.lightHusk(level, 6.0, 8.5),
				LooksClientReview.lightHusk(level, 0.5, 2.5), LooksClientReview.lightHusk(level, 1.0, 14.5));
	}

	/** Eight cobblestone stacks dropped three to seven blocks ahead. */
	private static void cobbles(ServerLevel level, ServerPlayer player) {
		List<ItemEntity> items = new ArrayList<>();
		for (int i = 0; i < 8; i++) {
			var at = LooksClientReview.at(-1.5 + (i % 4), 0.0, 3.0 + i * 0.5);
			ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE, 4), 0, 0, 0);
			item.setUnlimitedLifetime();
			level.addFreshEntity(item);
			items.add(item);
		}
		mobs(items.toArray(new ItemEntity[0]));
	}

	/** A smooth stone wall six wide and four tall, three blocks ahead. */
	private static void wall(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 3, 3, 3, 3, Blocks.SMOOTH_STONE.defaultBlockState());
	}

	/** The row, every husk carrying lodged needles. */
	private static void needledRow(ServerLevel level, ServerPlayer player) {
		row(level, player);
		for (var body : LooksClientReview.sceneBodies(level))
			if (body instanceof Husk husk) { com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.lodge(player, husk, null); com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.lodge(player, husk, null); }
	}

	/** Six husks on a ring of five round the point twelve blocks out. */
	private static void collapseRing(ServerLevel level, ServerPlayer player) {
		List<Husk> husks = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			double angle = Math.PI * 2 * i / 6;
			husks.add(LooksClientReview.lightHusk(level, 0.5 + Math.sin(angle) * 5, 12.0 + Math.cos(angle) * 5));
		}
		mobs(husks.toArray(new Husk[0]));
	}

	/** A damaged iron pickaxe dropped two blocks ahead. */
	private static void pickaxe(ServerLevel level, ServerPlayer player) {
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		pickaxe.setDamageValue(pickaxe.getMaxDamage() / 2);
		var at = LooksClientReview.at(0.5, 0.0, 2.5);
		ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, pickaxe, 0, 0, 0);
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		mobs(item);
	}

	/** A damaged anvil three blocks ahead. */
	private static void anvil(ServerLevel level, ServerPlayer player) {
		LooksClientReview.set(level, 0, 0, 3, Blocks.DAMAGED_ANVIL.defaultBlockState());
	}

	/** A stone face six wide and four tall two blocks ahead, a lode of six iron ore running in from it at eye height. */
	private static void lode(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 2, 3, 3, 8, Blocks.STONE.defaultBlockState());
		for (int z = 2; z <= 7; z++) LooksClientReview.set(level, 0, 1, z, Blocks.IRON_ORE.defaultBlockState());
	}

	/** A stone face six wide and four tall two blocks ahead, three deep. */
	private static void face(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, 0, 2, 3, 3, 4, Blocks.STONE.defaultBlockState());
	}

	/** The row with Lodestone on all three; one also carries two lodged needles. */
	private static void lodestoneRow(ServerLevel level, ServerPlayer player) {
		row(level, player);
		var bodies = LooksClientReview.sceneBodies(level);
		for (var body : bodies) if (body instanceof Husk husk) SchoolStates.apply(player, husk, SchoolState.LODESTONE, 400, 2);
		if (!bodies.isEmpty() && bodies.get(2) instanceof Husk needled)
			{ com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.lodge(player, needled, null); com.vincenthuto.hemomancy.common.manipulation.ferric.LodgedNeedles.lodge(player, needled, null); }
	}

	/** One husk carrying Lodestone five blocks ahead. */
	private static void lodestoneOne(ServerLevel level, ServerPlayer player) {
		Husk husk = tough(level, 0.5, 5.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.LODESTONE, 400, 2);
		mobs(husk);
	}

	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), tough(level, -1.5, 7.0));
	}
}
