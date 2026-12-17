package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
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
 * Ductilis's looks ({@code docs/looks/ductilis.md}): smooth stone by day and polished deepslate by night, the third-person
 * camera 45 degrees right of the aim. The Jolt and the arc tap, Thread Ripper, Axonal Transduction, the family charge and
 * its releases, the charge arc, the held conductor on water and iron, the Current, the Mark, the Pulse, the sheath, the
 * signal run, the Command's strings, the Disrupted crown, paralysis, Living Circuit, the Living Crossbow's finisher, the
 * Gaze and the Stare, Sovereign Instinct and a Will's casts.
 */
public final class LooksDuctilisScene implements LooksClientReview.Scene {
	private static final String JOLT = "synaptic_jolt";
	private static final double CAMERA = 135.0D;

	@Override
	public String school() {
		return "ductilis";
	}

	@Override
	public Block floor(int light) {
		return light == LooksClientReview.NIGHT ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE;
	}

	@Override
	public List<Look> looks() {
		List<Look> looks = new ArrayList<>(List.of(
				// 5.1 Synaptic Jolt's R at the line's first body, and its conductor variant on the iron row with no body near.
				look("5.1", "synaptic_jolt").select(JOLT).scene(LooksDuctilisScene::line).aim(0.5, 1.2, 5.5).camera(CAMERA)
						.input(Inputs.rCast())
						.when("t0", run -> run.cue(Form.NERVE_HIT, 0)).when("t1", run -> run.cue(Form.NERVE_HIT, 1))
						.when("t3", run -> run.cue(Form.NERVE_HIT, 3)).when("t6", run -> run.cue(Form.NERVE_HIT, 6) || run.tick() >= 9)
						.when("t10", run -> run.cue(Form.NERVE_HIT, 10) || run.tick() >= 13).limit(30),
				look("5.1", "synaptic_jolt-conductor").select(JOLT).scene(LooksDuctilisScene::conductors).aim(3.5, 0.5, 5.5)
						.camera(CAMERA).input(Inputs.rCast()).at("t1", 2).at("t6", 7).limit(20),
				// 5.2 The arc tap: a tap, a second tap closing the circuit, and a tap at nothing.
				look("5.2", "arc_tap").moveset(JOLT).scene(LooksDuctilisScene::line).aim(0.5, 1.2, 5.5).camera(CAMERA)
						.input(Inputs.light())
						.when("t0", run -> run.cue(Form.NERVE_HIT, 0)).when("t1", run -> run.cue(Form.NERVE_HIT, 1))
						.when("t3", run -> run.cue(Form.NERVE_HIT, 3)).when("t6", run -> run.cue(Form.NERVE_HIT, 6)).limit(20),
				look("5.2", "arc_tap-circuit").moveset(JOLT).scene(LooksDuctilisScene::line).aim(0.5, 1.2, 5.5).camera(CAMERA)
						.input(Inputs.clicks(0, 14)).at("t0", 15).at("t2", 17).at("t5", 20).limit(30),
				look("5.2", "arc_tap-fizzle").moveset(JOLT).aim(0.5, 1.4, 8.0).camera(CAMERA).input(Inputs.light())
						.at("t0", 1).at("t2", 3).limit(10),
				// 5.3 Thread Ripper: the charge to full, and the cut on a husk (the DISRUPT outcome).
				look("5.3", "thread_ripper").select("thread_ripper").scene(LooksDuctilisScene::vex).aim(0.5, 1.4, 6.0).camera(CAMERA)
						.input(Inputs.rHold(31)).at("charge-10", 10).at("charge-30", 30)
						.when("release-1", run -> run.cue(Form.THREAD, 1)).when("release-3", run -> run.cue(Form.THREAD, 3))
						.when("release-8", run -> run.cue(Form.THREAD, 8)).when("release-14", run -> run.cue(Form.THREAD, 14)).limit(60)
						.note("the UNRAVEL outcome on a Vex is staged; DISRUPT needs a bound Puppeteer summon"),
				// 5.4 Axonal Transduction: the caster on a synaptic node at one end of a fourteen-block nerve fibre run.
				look("5.4", "axonal_transduction").passive("axonal_transduction").scene(LooksDuctilisScene::fibre).stand(0.5, 0, 0.5)
						.aim(0.5, 1.0, 17.5).camera(90).focus(0.5, 1.0, 9.5).input(Inputs.walk(0, 40))
						.at("depart-2", 9).at("depart-6", 13).at("depart-9", 16).at("travel", 19).at("arrive-2", 26)
						.at("arrive-4", 28).at("arrive-9", 33).limit(40)
						.note("the caster walks onto the node and on along the fibre; the traveller's own client shows its travel view, so"
								+ " the third-person travel and arrival need the onlooker client (Task F1)"),
				// 5.5 The family charge: Synaptic Storm's R charge at a quarter, half and full; the Current held 15 and 30.
				look("5.5", "lightning_charge").select("synaptic_storm").scene(LooksDuctilisScene::zigzag).aim(0.5, 1.2, 5.5)
						.camera(CAMERA).focus(0.5, 1.4, 1.5).input(Inputs.rHold(64)).at("charge-25", 15).at("charge-50", 30)
						.at("charge-100", 60).limit(70),
				look("5.5", "lightning_charge-current").moveset(JOLT).scene(LooksDuctilisScene::current).stand(0.5, 0, 3.5).aim(0.5, 1.2, 9.5)
						.camera(CAMERA).input(Inputs.heavy(-1)).at("hold-15", 15).at("hold-30", 30).limit(40),
				// 5.6 Activation Potential's release among a ring of bodies.
				look("5.6", "activation_potential").select("activation_potential").scene(LooksDuctilisScene::ring)
						.aim(0.5, 1.2, 4.0).camera(CAMERA).focus(0.5, 1.0, 0.5).input(Inputs.rHold(31))
						.when("t0", run -> run.released(1)).when("t2", run -> run.released(3)).when("t4", run -> run.released(5))
						.when("t8", run -> run.released(9)).limit(50),
				// 5.7 Synaptic Storm's chain: hops 1, 3 and 6, the web held, the fray.
				look("5.7", "synaptic_storm").select("synaptic_storm").scene(LooksDuctilisScene::zigzag).aim(0.5, 1.2, 5.5)
						.camera(CAMERA).focus(0.5, 1.0, 8.0).input(Inputs.rHold(61))
						.when("hop-1", run -> run.released(2)).when("hop-3", run -> run.released(6))
						.when("hop-6", run -> run.released(12)).when("web", run -> run.released(14))
						.when("fray", run -> run.released(24)).limit(100),
				// 5.8 The charge arc: the tap on a charged husk, arcing on to the charged husks beside it.
				look("5.8", "charge_arc").moveset(JOLT).scene(LooksDuctilisScene::chargedZigzag).aim(0.5, 1.2, 5.5).camera(CAMERA)
						.focus(0.5, 1.0, 7.0).input(Inputs.light()).at("t0", 1).at("t2", 3).at("t6", 7).limit(15),
				// 5.9 The held conductor: Projection held on a pool by the iron row, a husk standing in the water.
				look("5.9", "held_conductor").learn(JOLT).grip(StaffGrip.OPEN).scene(LooksDuctilisScene::pool)
						.aim(0.5, -0.1, 6.5).camera(CAMERA).focus(1.5, 0.5, 6.5).input(Inputs.project(30))
						.at("pulse-1", 1).at("pulse-6", 6).at("run-20", 20).at("shock-1", 21).at("shock-5", 25)
						.when("fade-36", run -> run.released(6)).limit(50),
				// 5.10 The Current: three linked husks round a root, a pulse's ticks 1, 3 and 7.
				look("5.10", "current").moveset(JOLT).scene(LooksDuctilisScene::current).stand(0.5, 0, 3.5).aim(0.5, 1.2, 9.5).camera(CAMERA)
						.input(Inputs.heavy(-1)).at("t1", 11).at("t3", 13).at("t7", 17).limit(25),
				// 5.11 Conductive Mark: stamped, held, and the retire.
				look("5.11", "conductive_mark").select("conductive_mark").scene(LooksDuctilisScene::line).aim(0.5, 1.2, 5.5)
						.camera(CAMERA).input(Inputs.rCast())
						.when("t0", run -> run.cue(Form.MARK, 0)).when("t3", run -> run.cue(Form.MARK, 3))
						.when("t30", run -> run.cue(Form.MARK, 30)).at("retire", 124).limit(130),
				// 5.12 Hemolymphal Pulse: the ring of bodies and three far ones at ten, fifteen and twenty blocks.
				look("5.12", "hemolymphal_pulse").select("hemolymphal_pulse").scene(LooksDuctilisScene::pulse).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).focus(0.5, 0.5, 6.0).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.NERVE_PULSE, 2)).when("t8", run -> run.cue(Form.NERVE_PULSE, 8))
						.when("t16", run -> run.cue(Form.NERVE_PULSE, 16)).when("t28", run -> run.cue(Form.NERVE_PULSE, 28)).limit(50),
				// 5.13 The sheath: held, struck from the front by a husk, and a skeleton's shot.
				look("5.13", "sanguine_sheath").moveset(JOLT).learn("sanguine_ward").scene(LooksDuctilisScene::sheath)
						.aim(0.5, 1.2, 5.0).camera(45).focus(0.5, 1.2, 1.0).input(Inputs.guard(-1))
						.server(28, LooksClientReview::swing).server(44, LooksClientReview::shoot)
						.at("held-20", 20).at("struck-1", 29).at("struck-4", 32).at("shot-2", 48).limit(60),
				// 5.14 The signal run: three Disrupted husks as nodes, the chain pressed on at 6 and 11.
				look("5.14", "saltatory_conduction").moveset(JOLT).learn("saltatory_conduction").scene(LooksDuctilisScene::nodes)
						.stand(0.5, 0, -6.5).aim(0.5, 1.2, 0.5).camera(90).focus(0.5, 1.0, 2.0)
						.input(Inputs.move().then(6, Inputs.move()).then(11, Inputs.move()))
						.at("mid-leg-4", 4).at("contact", 6).at("second-leg", 9).at("fray-18", 18).limit(30),
				// 5.15 Sanguine Marionette's R: the strings emerging and held on a husk, and let go.
				look("5.15", "sanguine_marionette").select("sanguine_marionette").scene(LooksDuctilisScene::commandable)
						.aim(0.5, 1.0, 6.5).camera(CAMERA).input(Inputs.rHold(40))
						.at("emerge-2", 3).at("held-30", 30).when("release", run -> run.released(2)).limit(50)
						.note("the order is not given: the Command's order needs the aim swung onto ground mid-hold"),
				// 5.16 Disrupted: husks at one, three and five levels, and a fresh level stamped.
				look("5.16", "disrupted").scene(LooksDuctilisScene::levels).aim(0.5, 1.6, 5.5).camera(CAMERA).focus(0.5, 1.6, 5.5)
						.server(0, (level, player) -> stamp(level)).at("stamp-1", 1).at("levels", 20).limit(30),
				// 5.17 Paralysis: a full Synaptic Storm on one husk.
				look("5.17", "paralysis").select("synaptic_storm").scene(LooksDuctilisScene::one).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.rHold(61)).when("t2", run -> run.released(3)).when("t15", run -> run.released(16))
						.when("end", run -> run.released(58)).limit(130),
				// 5.18 Living Circuit: the loop through the caster's own hands, an arc to a husk beside, and an armed punch.
				look("5.18", "living_circuit").select("living_circuit").noStaff().scene(LooksDuctilisScene::besideCaster)
						.aim(0.5, 1.2, 2.0).camera(CAMERA).focus(0.5, 1.2, 1.0)
						.input(Inputs.both(Inputs.rHold(40), Inputs.clicks(30)))
						.at("loop-5", 5).at("loop-15", 15).at("arc-1", 21).at("hit-1", 31).at("hit-4", 34).limit(50),
				// 5.19 The Living Crossbow's finisher on Disrupted husks.
				look("5.19", "crossbow_finisher").cradle(com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.DUCTILIS, "")
						.form("conjure_crossbow").scene(LooksDuctilisScene::chargedZigzag).aim(0.5, 1.2, 5.5).camera(CAMERA)
						.focus(0.5, 1.0, 7.0).input(Inputs.both(Inputs.heavy(24), Inputs.clicks(30, 40, 50)))
						.at("hop-1", 26).at("hop-4", 29).at("discharge-2", 44).at("discharge-8", 50).limit(70)
						.note("the chain's finisher is fired by the form's own controls; its hop and discharge ticks are from the press"),
				// 5.20 Deadly Gaze's R: the charge, the grip and the slam; and the Stare's line held on a walking husk.
				look("5.20", "deadly_gaze").select("deadly_gaze").scene(LooksDuctilisScene::one).aim(0.5, 1.4, 6.0).camera(CAMERA)
						.input(Inputs.rHold(41)).at("charge-50", 20).at("charge-100", 40)
						.when("grip-2", run -> run.released(2)).when("grip-10", run -> run.released(10))
						.when("slam-2", run -> run.released(14)).when("slam-10", run -> run.released(22)).limit(80),
				look("5.20", "deadly_gaze-stare").moveset("deadly_gaze").scene(LooksDuctilisScene::walker).aim(0.5, 1.4, 11.5)
						.camera(CAMERA).input(Inputs.heavy(-1)).at("line", 30).limit(40),
				// 5.21 Sovereign Instinct: ready, and turned on four husks closing on the caster.
				look("5.21", "sovereign_instinct").passive("sovereign_instinct").scene(LooksDuctilisScene::mob).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).focus(0.5, 1.2, 3.0)
						.when("ready", run -> run.tick() >= 21)
						.when("trigger-2", run -> run.cue(Form.SOVEREIGN_LASH, 2)).when("trigger-8", run -> run.cue(Form.SOVEREIGN_LASH, 8))
						.when("redirected-30", run -> run.since("lash", run.cueAge(Form.SOVEREIGN_LASH) >= 0) >= 30).limit(140),
				// 5.22 A Will's Jolt and Hemolymphal Pulse.
				look("5.22", "will-synaptic_jolt").learn(JOLT).scene(LooksDuctilisScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, JOLT))
						.at("t1", 2).at("t6", 7).limit(15)
						.note("a Will stands in for the Drudges and the Loom echo"),
				look("5.22", "will-hemolymphal_pulse").learn("hemolymphal_pulse").scene(LooksDuctilisScene::will).aim(0.5, 1.2, 8.5)
						.camera(90).focus(-1.5, 0.5, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "hemolymphal_pulse"))
						.at("t8", 9).at("t16", 17).limit(25)));
		return looks;
	}

	// ── Staging, on the server ──

	/** One husk at five blocks on the aim, two more at 6.5 and 8 either side. */
	private static void line(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.5), husk(level, 2.0, 7.0), husk(level, -1.0, 8.5));
	}

	private static void one(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 6.0));
	}

	/** A row of six iron blocks off the aim, nobody near it. */
	private static void conductors(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, 3, 0, 3, 3, 0, 8, Blocks.IRON_BLOCK.defaultBlockState());
	}

	/** A five by five pool a block deep five blocks ahead, the iron row beside it, a husk standing in it. */
	private static void pool(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -2, -1, 4, 2, -1, 8, Blocks.WATER.defaultBlockState());
		LooksClientReview.fill(level, 3, 0, 4, 3, 0, 9, Blocks.IRON_BLOCK.defaultBlockState());
		mobs(husk(level, 1.5, 7.5));
	}

	/** A nerve fibre run fourteen blocks long in the floor with a synaptic node under each end, two steps ahead of the caster. */
	private static void fibre(ServerLevel level, ServerPlayer player) {
		LooksClientReview.set(level, 0, -1, 2, BlockInit.synaptic_node.get().defaultBlockState());
		for (int z = 3; z <= 16; z++) LooksClientReview.set(level, 0, -1, z, BlockInit.nerve_fiber.get().defaultBlockState());
		LooksClientReview.set(level, 0, -1, 17, BlockInit.synaptic_node.get().defaultBlockState());
	}

	/** A Vex hanging still six blocks ahead: a foreign summon, whose tie the Ripper unravels. */
	private static void vex(ServerLevel level, ServerPlayer player) {
		var vex = EntityType.VEX.create(level);
		if (vex == null) return;
		var pos = LooksClientReview.at(0.5, 1.0, 6.0);
		vex.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		vex.setNoAi(true);
		vex.setNoGravity(true);
		vex.setPersistenceRequired();
		vex.setSilent(true);
		level.addFreshEntity(vex);
		mobs(vex);
	}

	/** Six husks in a loose zig-zag three to four blocks apart from five blocks ahead. */
	private static void zigzag(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 5.5), husk(level, 3.0, 8.0), husk(level, 0.0, 10.5), husk(level, 3.0, 13.0),
				husk(level, 0.0, 15.5), husk(level, 3.0, 18.0));
	}

	/** The zig-zag, each husk carrying two levels of Disrupted. */
	private static void chargedZigzag(ServerLevel level, ServerPlayer player) {
		zigzag(level, player);
		for (var body : LooksClientReview.sceneBodies(level))
			if (body instanceof Husk husk) SchoolHitHelper.charge(null, husk, 2);
	}

	/** A root husk under the aim and three husks a level Disrupted within five blocks of it. */
	private static void current(ServerLevel level, ServerPlayer player) {
		Husk root = husk(level, 0.5, 9.5);
		Husk a = husk(level, 3.5, 10.5), b = husk(level, -2.5, 11.0), c = husk(level, 0.5, 13.0);
		for (Husk linked : new Husk[]{a, b, c}) if (linked != null) SchoolHitHelper.charge(null, linked, 1);
		mobs(root, a, b, c);
	}

	/** Six husks on a ring three to five blocks round the caster. */
	private static void ring(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 3.5, 0.5), husk(level, -3.0, 1.0), husk(level, 0.5, 4.0), husk(level, 0.5, -3.5), husk(level, 3.0, 3.5),
				husk(level, -2.5, -2.5));
	}

	/** The ring, and three husks at ten, fifteen and twenty blocks. */
	private static void pulse(ServerLevel level, ServerPlayer player) {
		ring(level, player);
		LooksClientReview.moreMobs(husk(level, 0.5, 10.5), husk(level, 1.5, 15.5), husk(level, -0.5, 20.5));
	}

	/** A husk at two blocks to strike, and a skeleton at ten to shoot. */
	private static void sheath(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 2.0), LooksClientReview.skeleton(level, 0.5, 10.5));
	}

	/** Three Disrupted husks the run's legs ride between. */
	private static void nodes(ServerLevel level, ServerPlayer player) {
		Husk a = husk(level, 0.5, 0.5), b = husk(level, 0.9, 5.0), c = husk(level, 0.3, 9.5);
		for (Husk node : new Husk[]{a, b, c}) {
			if (node == null) continue;
			node.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
			SchoolHitHelper.charge(null, node, 1);
		}
		mobs(a, b, c);
	}

	/** A husk of vanilla health, its own goals left, that the Command can read. */
	private static void commandable(ServerLevel level, ServerPlayer player) {
		Husk husk = EntityType.HUSK.create(level);
		if (husk == null) return;
		var pos = LooksClientReview.at(0.5, 0, 6.5);
		husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		husk.setPersistenceRequired();
		husk.setSilent(true);
		husk.targetSelector.removeAllGoals(goal -> true);
		level.addFreshEntity(husk);
		mobs(husk);
	}

	/** Three husks with one, three and five levels of Disrupted, and a bare one stamped at the look's first tick. */
	private static void levels(ServerLevel level, ServerPlayer player) {
		Husk one = husk(level, -2.0, 5.5), three = husk(level, 0.5, 5.5), five = husk(level, 3.0, 5.5), fresh = husk(level, 0.5, 8.5);
		if (one != null) SchoolHitHelper.charge(null, one, 1);
		if (three != null) SchoolHitHelper.charge(null, three, 3);
		if (five != null) SchoolHitHelper.charge(null, five, 5);
		mobs(one, three, five, fresh);
	}

	private static void stamp(ServerLevel level) {
		List<net.minecraft.world.entity.Entity> bodies = LooksClientReview.sceneBodies(level);
		if (bodies.size() >= 4 && bodies.get(3) instanceof Husk fresh) SchoolHitHelper.charge(null, fresh, 1);
	}

	/** A husk beside the caster, for the circuit's arc and the armed punch. */
	private static void besideCaster(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 2.0));
	}

	/** A husk walking in from the far end, set on the caster. */
	private static void walker(ServerLevel level, ServerPlayer player) {
		Husk husk = EntityType.HUSK.create(level);
		if (husk == null) return;
		var pos = LooksClientReview.at(0.5, 0, 12.5);
		husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
		husk.setPersistenceRequired();
		husk.setSilent(true);
		level.addFreshEntity(husk);
		husk.setTarget(player);
		mobs(husk);
	}

	/** Four husks set on the caster from six to nine blocks out, closing in. */
	private static void mob(ServerLevel level, ServerPlayer player) {
		List<Husk> husks = new ArrayList<>();
		double[][] at = {{-3.0, 6.0}, {0.5, 7.5}, {4.0, 6.5}, {2.0, 9.0}};
		for (double[] place : at) {
			Husk husk = EntityType.HUSK.create(level);
			if (husk == null) continue;
			var pos = LooksClientReview.at(place[0], 0, place[1]);
			husk.moveTo(pos.x, pos.y, pos.z, 180.0F, 0.0F);
			husk.setPersistenceRequired();
			husk.setSilent(true);
			level.addFreshEntity(husk);
			husk.setTarget(player);
			husks.add(husk);
		}
		mobs(husks.toArray(new Husk[0]));
	}

	/** A Will standing still two blocks to the caster's left, and a husk ahead for it to cast at. */
	private static void will(ServerLevel level, ServerPlayer player) {
		mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 6.5));
	}
}
