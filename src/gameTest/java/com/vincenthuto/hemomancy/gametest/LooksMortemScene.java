package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Inputs;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.Look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.husk;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.look;
import static com.vincenthuto.hemomancy.gametest.LooksClientReview.mobs;

/**
 * Mortem's looks ({@code docs/looks/mortem.md}) on plain stone, the camera 45 degrees right of the look: Lignum Mortis and
 * its forms on an oak, Carrion Communion, Exsanguinate, Hemorrhage and the reaping cut, Insatiable Hunger and the Hunger's
 * tether, bite, fork and wrench, Grave Debt, Blackhearted, the Funeral Bell, Fruiting Contagion, Dead Pledge, Gravewalk,
 * the Necrosis payoff, the Sickle's drain and a Will's casts. R casts are fired with nothing held, as the brief stages them.
 */
public final class LooksMortemScene implements LooksClientReview.Scene {
	private static final String HUNGER = "insatiable_hunger";
	private static final double CAMERA = 135.0D;

	@Override
	public String school() {
		return "mortem";
	}

	@Override
	public Block floor() {
		return Blocks.STONE;
	}

	@Override
	public List<Look> looks() {
		return List.of(
				// 5.1 Lignum Mortis held on an oak's trunk, Canopy Mortis from its top log, Worked Lignum on a plank wall, the R channel.
				look("5.1", "lignum_mortis").learn("lignum_mortis").grip(StaffGrip.OPEN).scene(LooksMortemScene::oak)
						.aim(0.5, 1.5, 5.5).camera(CAMERA).focus(0.5, 3.0, 5.5).input(Inputs.project(70))
						.at("t10", 10).at("t30", 30).at("t60", 60).when("fell", run -> run.released(2)).limit(85),
				look("5.1", "canopy_mortis").select("canopy_mortis").grip(StaffGrip.OPEN).scene(LooksMortemScene::oak).note("the crawl starts on the trunk under the crown: the top log is closed in leaves")
						.aim(0.5, 3.5, 5.5).camera(CAMERA).focus(0.5, 4.0, 5.5).input(Inputs.project(70))
						.at("t20", 20).at("t60", 60).when("fell", run -> run.released(2)).limit(85),
				look("5.1", "worked_lignum").select("worked_lignum").grip(StaffGrip.OPEN).scene(LooksMortemScene::planks)
						.aim(0.5, 1.5, 5.0).camera(CAMERA).focus(0.5, 1.5, 5.0).input(Inputs.project(60))
						.at("t20", 20).at("t50", 50).when("fell", run -> run.released(2)).limit(75),
				look("5.1", "lignum_mortis-r").select("lignum_mortis").noStaff().scene(LooksMortemScene::oak).aim(0.5, 1.5, 5.5)
						.camera(CAMERA).focus(0.5, 3.0, 5.5).input(Inputs.rHold(60)).at("t20", 20).at("t50", 50)
						.when("fell", run -> run.released(3)).limit(75),
				// 5.2 Carrion Communion: the R channel on afflicted husks, and held Absorption drawing remains.
				look("5.2", "carrion_communion").select("carrion_communion").noStaff().scene(LooksMortemScene::afflictedRow)
						.aim(0.5, 1.2, 5.0).camera(CAMERA).input(Inputs.rHold(45)).at("pulse-1", 22).at("pulse-2", 42).limit(55),
				look("5.2", "carrion_communion-draw").learn("carrion_communion").grip(StaffGrip.OPEN).scene(LooksMortemScene::remains)
						.aim(0.5, 0.2, 3.5).camera(CAMERA).focus(0.5, 0.5, 3.5).input(Inputs.absorb(-1))
						.at("t12", 12).at("t22", 22).at("t42", 42).limit(50),
				// 5.3 Exsanguinate's kill on a husk at two health.
				look("5.3", "exsanguinate").select("exsanguinate").noStaff().scene(LooksMortemScene::dying).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.MORTEM_BURST, 2)).when("t8", run -> run.cue(Form.MORTEM_BURST, 8))
						.when("t20", run -> run.cue(Form.MORTEM_BURST, 20)).limit(40),
				// 5.4 Hemorrhage's wound.
				look("5.4", "hemorrhage").select("hemorrhage").noStaff().scene(LooksMortemScene::single).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.WOUND, 2)).when("t10", run -> run.cue(Form.WOUND, 10))
						.when("t60", run -> run.cue(Form.WOUND, 60)).limit(80),
				// 5.5 The reaping cut: three cuts on one husk, the third reaping.
				look("5.5", "reaping_cut").cradle(EnumBloodTemper.MORTEM, "").learn("hemorrhage").scene(LooksMortemScene::near)
						.aim(0.5, 1.2, 2.5).camera(CAMERA).focus(0.5, 1.2, 2.0).input(Inputs.clicks(0, 9, 18))
						.at("cut-2", 2).at("cut-4", 4).at("reap-2", 20).at("reap-5", 23).limit(35),
				// 5.6 Insatiable Hunger's bite and hold, and a heal cut short on the husk.
				look("5.6", "insatiable_hunger").select(HUNGER).noStaff().scene(LooksMortemScene::single).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).input(Inputs.rCast()).server(30, (level, player) -> healFirst(level))
						.when("t2", run -> run.cue(Form.HUNGER, 2)).when("t20", run -> run.cue(Form.HUNGER, 20))
						.when("collapse", run -> run.cue(Form.HUNGER_COLLAPSE, 2) || run.tick() >= 45).limit(55),
				// 5.7 The Hunger: latched and drinking, the bite, and the fork with Carrion chosen.
				look("5.7", "hunger").moveset(HUNGER).scene(LooksMortemScene::single).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.heavy(-1)).at("latch-4", 6).at("drink-25", 25).limit(35),
				look("5.7", "hunger-bite").moveset(HUNGER).scene(LooksMortemScene::single).aim(0.5, 1.2, 6.0).camera(CAMERA)
						.input(Inputs.heavy(3)).when("t2", run -> run.cue(Form.HUNGER_BITE, 1) || run.tick() >= 6).limit(15),
				look("5.7", "hunger-fork").moveset(HUNGER).variant(HUNGER, "carrion_communion").scene(LooksMortemScene::afflictedRow)
						.aim(0.5, 1.2, 3.0).camera(CAMERA).focus(0.5, 1.0, 4.0).input(Inputs.heavy(-1)).at("fork-25", 25).limit(35),
				// 5.8 The wrench: the tether on a husk at a quarter health, the attack button wrenching it.
				look("5.8", "hunger-wrench").moveset(HUNGER).learn("exsanguinate").scene(LooksMortemScene::lowHusk)
						.aim(0.5, 1.2, 6.0).camera(CAMERA).input(Inputs.both(Inputs.heavy(-1), Inputs.clicks(24)))
						.when("taut-2", run -> run.cue(Form.HUNGER_WRENCH, 2) || run.tick() >= 30)
						.when("tear-6", run -> run.cue(Form.HUNGER_WRENCH, 6) || run.tick() >= 34)
						.when("fray-12", run -> run.cue(Form.HUNGER_WRENCH, 12) || run.tick() >= 40).limit(50),
				// 5.9 Grave Debt marked, then the body struck under a quarter: the call.
				look("5.9", "grave_debt").select("grave_debt").noStaff().scene(LooksMortemScene::graveYard).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).input(Inputs.rCast()).server(20, (level, player) -> strikeFirst(level, player, 2.5F))
						.when("mark-10", run -> run.cue(Form.GRAVE, 10))
						.when("call-2", run -> run.cue(Form.MORTEM_BURST, 2) || run.tick() >= 30)
						.when("call-10", run -> run.cue(Form.MORTEM_BURST, 10) || run.tick() >= 38).limit(50),
				// 5.10 Blackhearted under Wither: the heart, and its rupture.
				look("5.10", "blackhearted").passive("blackhearted").noStaff().scene(LooksMortemScene::withering)
						.aim(0.5, 1.6, 6.0).camera(30).focus(0.5, 1.2, 0.5)
						.when("heart", run -> run.cue(Form.BLACK_HEART, 10) || run.tick() >= 60)
						.when("rupture", run -> run.cue(Form.BLACKHEART_RUPTURE, 3) || run.tick() >= 300).limit(310)
						.note("the rupture waits on the heart's saturation reaching twelve under Wither"),
				// 5.11 The Funeral Bell: charged, then tolled over three bodies, one afflicted.
				look("5.11", "funeral_bell").select("funeral_bell").noStaff().scene(LooksMortemScene::bellRow).aim(0.5, 1.2, 5.0)
						.camera(CAMERA).focus(0.5, 1.0, 3.0).input(Inputs.rHold(80)).at("charge-40", 40).at("charge-78", 78)
						.when("toll-2", run -> run.cue(Form.BELL, 2)).when("toll-10", run -> run.cue(Form.BELL, 10))
						.when("toll-28", run -> run.cue(Form.BELL, 28)).limit(130),
				// 5.12 Fruiting Contagion: two Necrotic carriers fruiting and spreading to the third.
				look("5.12", "fruiting_contagion").select("fruiting_contagion").noStaff().scene(LooksMortemScene::afflictedRow)
						.aim(0.5, 1.2, 5.0).camera(CAMERA).focus(0.5, 1.0, 5.0).input(Inputs.rCast())
						.when("grow-3", run -> run.cue(Form.CONTAGION, 3)).when("burst-8", run -> run.cue(Form.CONTAGION, 8))
						.when("arc-12", run -> run.cue(Form.CONTAGION, 12)).when("wither-20", run -> run.cue(Form.CONTAGION, 20)).limit(40),
				// 5.13 Dead Pledge: raised, a husk's blows pledged, the pledge owed, and redeemed with a strike; the R pledge.
				look("5.13", "dead_pledge").cradle(EnumBloodTemper.MORTEM, "").learn("dead_pledge", "hemorrhage")
						.scene(LooksMortemScene::near).aim(0.5, 1.2, 2.5).camera(45).focus(0.5, 1.2, 1.5)
						.input(Inputs.both(Inputs.guard(50), Inputs.clicks(72)))
						.server(10, LooksClientReview::swing).server(22, LooksClientReview::swing)
						.at("raise-2", 2).at("knot", 12).at("held-40", 40).when("owed", run -> run.released(8))
						.at("redeem", 75).limit(90),
				look("5.13", "dead_pledge-r").select("dead_pledge").noStaff().scene(LooksMortemScene::near).aim(0.5, 1.2, 2.5)
						.camera(45).focus(0.5, 1.2, 1.5).input(Inputs.rCast()).server(10, LooksClientReview::swing)
						.at("t5", 5).at("knot", 12).limit(25),
				// 5.14 Gravewalk: the press (sink, passage, rise), the walk held under, and the R walk.
				look("5.14", "gravewalk").cradle(EnumBloodTemper.MORTEM, "").learn("gravewalk").scene(LooksMortemScene::path)
						.aim(0.5, 1.0, 9.0).camera(90).focus(0.5, 0.5, 4.5).input(Inputs.move())
						.at("sink-3", 3).at("passage-8", 8).when("rise-2", run -> run.cue(Form.GRAVE_RISE, 2))
						.when("rise-10", run -> run.cue(Form.GRAVE_RISE, 10)).limit(40),
				look("5.14", "gravewalk-held").cradle(EnumBloodTemper.MORTEM, "").learn("gravewalk").scene(LooksMortemScene::path)
						.aim(0.5, 1.0, 9.0).camera(90).focus(0.5, 0.5, 4.5).input(Inputs.moveHold(36))
						.at("lying-20", 20).when("rise-4", run -> run.cue(Form.GRAVE_RISE, 4)).limit(60),
				look("5.14", "gravewalk-r").select("gravewalk").noStaff().scene(LooksMortemScene::path).aim(0.5, 1.0, 9.0).camera(90)
						.focus(0.5, 0.5, 4.5).input(Inputs.rCast()).at("passage-8", 8).when("rise-4", run -> run.cue(Form.GRAVE_RISE, 4))
						.limit(40),
				// 5.15 Necrosis spent by the Funeral Bell's toll, and the Mortem reaction.
				look("5.15", "necrosis_spent").select("funeral_bell").noStaff().scene(LooksMortemScene::necrotic).aim(0.5, 1.2, 3.0)
						.camera(CAMERA).focus(0.5, 0.6, 3.0).input(Inputs.rHold(80))
						.when("t2", run -> run.cue(Form.MORTEM_BURST, 2) || run.released(8))
						.when("t8", run -> run.cue(Form.MORTEM_BURST, 8) || run.released(14)).limit(110),
				look("5.15", "mortem_reaction").select(HUNGER).noStaff().scene(LooksMortemScene::reacting).aim(0.5, 1.2, 6.0)
						.camera(CAMERA).focus(0.5, 1.0, 6.0).input(Inputs.rCast())
						.when("t2", run -> run.cue(Form.MORTEM_BURST, 2) || run.tick() >= 8)
						.when("t8", run -> run.cue(Form.MORTEM_BURST, 8) || run.tick() >= 14).limit(25),
				// 5.16 The Living Sickle's drain on a Necrotic husk.
				look("5.16", "sickle_drain").cradle(EnumBloodTemper.MORTEM, "").form("conjure_sickle").scene(LooksMortemScene::necroticNear)
						.aim(0.5, 1.2, 3.0).camera(CAMERA).focus(0.5, 1.2, 2.0).input(Inputs.both(Inputs.heavy(20), Inputs.clicks(24, 36)))
						.when("t2", run -> run.cue(Form.DRAIN, 2) || run.tick() >= 40)
						.when("t10", run -> run.cue(Form.DRAIN, 10) || run.tick() >= 48).limit(60)
						.note("the Blood Hook is thrown by the form's own controls; the moments fall back to ticks"),
				// 5.17 A Will's Hemorrhage and Insatiable Hunger.
				look("5.17", "will-hemorrhage").learn("hemorrhage").scene(LooksMortemScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, "hemorrhage"))
						.at("t2", 3).at("t10", 11).limit(15).note("a Will stands in for Vesper, the Drudges and the Loom"),
				look("5.17", "will-insatiable_hunger").learn(HUNGER).scene(LooksMortemScene::will).aim(0.5, 1.2, 8.5).camera(90)
						.focus(-1.5, 1.2, 5.0).server(0, (level, player) -> LooksAnimusScene.willCast(level, HUNGER))
						.at("t2", 3).at("t10", 11).limit(15));
	}

	// ── Staging, on the server ──

	/** An oak five blocks ahead: six logs and a crown of leaves that do not decay. */
	private static void oak(ServerLevel level, ServerPlayer player) {
		var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
		LooksClientReview.fill(level, -2, 4, 3, 2, 6, 7, leaves);
		for (int y = 0; y <= 5; y++) LooksClientReview.set(level, 0, y, 5, Blocks.OAK_LOG.defaultBlockState());
	}

	/** A four by three wall of oak planks five blocks ahead, a row of oak stairs on top. */
	private static void planks(ServerLevel level, ServerPlayer player) {
		LooksClientReview.fill(level, -1, 0, 5, 2, 2, 5, Blocks.OAK_PLANKS.defaultBlockState());
		LooksClientReview.fill(level, -1, 3, 5, 2, 3, 5, Blocks.OAK_STAIRS.defaultBlockState()
				.setValue(StairBlock.FACING, net.minecraft.core.Direction.SOUTH));
	}

	/** Three husks at three, five and seven blocks, two apart; the first two carry Necrosis. */
	private static void afflictedRow(ServerLevel level, ServerPlayer player) {
		Husk a = husk(level, 0.5, 3.0), b = husk(level, 2.5, 5.0), c = husk(level, -1.5, 7.0);
		for (Husk husk : new Husk[]{a, b}) if (husk != null) SchoolStates.apply(player, husk, SchoolState.NECROSIS, 400, 3);
		mobs(a, b, c);
	}

	/** Three rotten flesh and two bones on the ground three blocks ahead, a skeleton skull beside them, a bone block behind. */
	private static void remains(ServerLevel level, ServerPlayer player) {
		var at = LooksClientReview.at(0.5, 0.0, 3.5);
		ItemEntity flesh = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.ROTTEN_FLESH, 3), 0, 0, 0);
		ItemEntity bones = new ItemEntity(level, at.x + 0.6, at.y, at.z, new ItemStack(Items.BONE, 2), 0, 0, 0);
		flesh.setUnlimitedLifetime();
		bones.setUnlimitedLifetime();
		level.addFreshEntity(flesh);
		level.addFreshEntity(bones);
		LooksClientReview.set(level, -1, 0, 3, Blocks.SKELETON_SKULL.defaultBlockState());
		LooksClientReview.set(level, 0, 0, 5, Blocks.BONE_BLOCK.defaultBlockState());
		mobs(flesh, bones);
	}

	/** One husk six blocks down the look and a second 2.5 to its right. */
	private static void single(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 6.0), husk(level, -2.0, 6.0));
	}

	/** The single husk at two health, under Exsanguinate's thirty percent. */
	private static void dying(ServerLevel level, ServerPlayer player) {
		Husk husk = LooksClientReview.lightHusk(level, 0.5, 6.0);
		if (husk != null) husk.setHealth(2.0F);
		mobs(husk);
	}

	/** The single husk at a quarter of its health, for the wrench's execute. */
	private static void lowHusk(ServerLevel level, ServerPlayer player) {
		Husk husk = LooksClientReview.lightHusk(level, 0.5, 6.0);
		if (husk != null) husk.setHealth(husk.getMaxHealth() * 0.25F);
		mobs(husk);
	}

	/** A husk two blocks ahead. */
	private static void near(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 0.5, 2.0));
	}

	/** The Grave Debt husk at six health, and two beside it for the call. */
	private static void graveYard(ServerLevel level, ServerPlayer player) {
		Husk husk = LooksClientReview.lightHusk(level, 0.5, 6.0);
		if (husk != null) husk.setHealth(6.0F);
		mobs(husk, husk(level, 2.5, 6.5), husk(level, -1.5, 7.0));
	}

	/** The caster withering, so Blackhearted metabolises it. */
	private static void withering(ServerLevel level, ServerPlayer player) {
		player.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 4));
	}

	/** Three husks at three, five and seven blocks; one has Wither and Blood Loss. */
	private static void bellRow(ServerLevel level, ServerPlayer player) {
		Husk a = husk(level, 0.5, 3.0), b = husk(level, 2.5, 5.0), c = husk(level, -1.5, 7.0);
		if (b != null) {
			b.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 0));
			b.addEffect(new MobEffectInstance(EffectInit.blood_loss, 600, 0));
		}
		mobs(a, b, c);
	}

	/** Nine blocks of open floor ahead, two husks beside the path. */
	private static void path(ServerLevel level, ServerPlayer player) {
		mobs(husk(level, 1.6, 4.0), husk(level, -0.6, 7.0));
	}

	/** A husk carrying Necrosis three blocks ahead, inside a full toll's reach. */
	private static void necrotic(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 3.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.NECROSIS, 400, 3);
		mobs(husk);
	}

	private static void necroticNear(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 3.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolState.NECROSIS, 400, 3);
		mobs(husk);
	}

	/** A husk carrying the state of Mortem's opposite. */
	private static void reacting(ServerLevel level, ServerPlayer player) {
		Husk husk = husk(level, 0.5, 6.0);
		if (husk != null) SchoolStates.apply(player, husk, SchoolStates.primaryState(EnumBloodTemper.MORTEM.opposite()), 400, 3);
		mobs(husk);
	}

	private static void will(ServerLevel level, ServerPlayer player) {
		LooksClientReview.mobs(LooksClientReview.will(level, -1.5, 1.5), husk(level, -1.5, 8.5));
	}

	/** The scene's first body heals, so a Hunger cuts it. */
	private static void healFirst(ServerLevel level) {
		var bodies = LooksClientReview.sceneBodies(level);
		if (!bodies.isEmpty() && bodies.get(0) instanceof Husk husk) {
			husk.setHealth(husk.getMaxHealth() * 0.5F);
			husk.heal(8.0F);
		}
	}

	/** The scene's first body struck by the caster to {@code health}. */
	private static void strikeFirst(ServerLevel level, ServerPlayer player, float health) {
		var bodies = LooksClientReview.sceneBodies(level);
		if (!bodies.isEmpty() && bodies.get(0) instanceof Husk husk)
			husk.hurt(level.damageSources().playerAttack(player), Math.max(0.5F, husk.getHealth() - health));
	}
}
