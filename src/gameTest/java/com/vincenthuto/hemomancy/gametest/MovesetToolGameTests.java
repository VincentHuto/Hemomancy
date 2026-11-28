package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.tendon.TendonAnchor;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.UnaskedSculptings;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.aim;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.blood;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.clear;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.feet;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.latch;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.project;

/**
 * Blood moveset, stage 2 (the target decides), the foundation: a block that receives blood is fed whatever a known
 * memory would make of it; sneaking with nothing selected pours plainly, and letting go of sneak mid-hold hands the
 * channel to the memory on a later tick without paying twice; an unknown memory, or a locked family form, never answers;
 * a selected tool memory claims by its full rule. And the movement key's tendon ignores floor the player could run on
 * (the owner's ruling of 2026-11-25) but still takes a wall and a ledge.
 */
@GameTestHolder("sculpting_validation")
@PrefixGameTestTemplate(false)
public final class MovesetToolGameTests {
	private static final String EMPTY = "bastion/mobs/empty";

	private MovesetToolGameTests() {
	}

	/** Active blood, both verbs, {@code known} known (equipped as before), nothing selected on either ring. */
	private static void knowing(ServerPlayer player, String known, double blood) {
		FirstConversionsGameTests.prepare(player, known, blood);
		HemoCapabilityAccess.getKnownManipulations(player).setSelectedManip(BloodManipulation.BLANK);
		MovesetFixtures.selectTool(player, null);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTankIsFedEvenWhenAMemoryWouldClaimIt(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlockAndUpdate(pos, BlockInit.iron_brazier.get().defaultBlockState());
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "synaptic_jolt", 1000.0D);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(pos));
			double spent = project(player);
			IronBrazierBlockEntity brazier = (IronBrazierBlockEntity) helper.getLevel().getBlockEntity(pos);
			helper.assertTrue(brazier.getPooledBlood() > 0.0D, "the brazier took no blood: " + brazier.getPooledBlood());
			helper.assertTrue(spent > 0.0D && blood(player) < 1000.0D, "the pour into the brazier was not paid");
			helper.assertTrue("no session".equals(MovesetFixtures.sessionOf(player)),
					"a memory took the brazier unasked: " + MovesetFixtures.sessionOf(player));
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void sneakPoursPlainly(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos log = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(log, Blocks.OAK_LOG.defaultBlockState(), 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "lignum_mortis", 2000.0D);
		player.setShiftKeyDown(true);
		aim(player, feet(helper, 1, 2), Vec3.atCenterOf(log));
		helper.assertTrue(SculptingDispatcher.poursPlainly(player), "sneaking with nothing selected does not pour plainly");
		helper.assertTrue(SculptingDispatcher.currentClaim(player, Verb.PROJECT).isEmpty(), "a memory answered a sneaking pour");
		int[] tick = {0};
		String[] session = {"no session"};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 20) return;
			project(player);
			if (!"no session".equals(MovesetFixtures.sessionOf(player))) session[0] = MovesetFixtures.sessionOf(player);
		});
		helper.runAtTickTime(25, () -> {
			try {
				helper.assertTrue("no session".equals(session[0]), "a sneaking pour opened " + session[0]);
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void sneakReleasedMidHoldHandsOver(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos log = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(log, Blocks.OAK_LOG.defaultBlockState(), 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "lignum_mortis", 2000.0D);
		player.setShiftKeyDown(true);
		aim(player, feet(helper, 1, 2), Vec3.atCenterOf(log));
		int[] tick = {0};
		double[] recorded = {0.0D};
		int[] rotFrom = {-1};
		helper.onEachTick(() -> {
			int t = tick[0]++;
			if (t >= 40) return;
			// Sneak is let go after five ticks of the plain pour; the hold goes on.
			if (t == 5) player.setShiftKeyDown(false);
			recorded[0] += project(player);
			if (t < 5) {
				helper.assertTrue("no session".equals(MovesetFixtures.sessionOf(player)), "a sneaking pour opened a session");
			} else if (rotFrom[0] < 0 && "lignum_mortis".equals(MovesetFixtures.sessionOf(player))) {
				rotFrom[0] = t;
			}
		});
		helper.runAtTickTime(45, () -> {
			try {
				helper.assertTrue(rotFrom[0] >= 5, "no rot session opened once sneak was let go");
				double paid = 2000.0D - blood(player);
				helper.assertTrue(Math.abs(paid - recorded[0]) < 1.0E-6D,
						"paid " + paid + " mL but the pulses recorded " + recorded[0] + " mL");
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void unknownMemoryNeverAnswers(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos log = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(log, Blocks.OAK_LOG.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, null, 1000.0D);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(log));
			helper.assertTrue(UnaskedSculptings.candidates(player, Verb.PROJECT).isEmpty(),
					"an unknown memory is asked unasked: " + UnaskedSculptings.candidates(player, Verb.PROJECT));
			helper.assertTrue(SculptingDispatcher.currentClaim(player, Verb.PROJECT).isEmpty(), "an unknown memory answered");
			// Worked Lignum known but locked: its baseline is known below the form's level.
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.getKnownManips().put(ManipulationInit.lignum_mortis.get(), new ManipLevel(1, 0));
			known.getKnownManips().put(ManipulationInit.worked_lignum.get(), new ManipLevel(1, 0));
			helper.assertTrue(UnaskedSculptings.candidates(player, Verb.PROJECT).stream()
							.noneMatch(candidate -> candidate.manipulation() == ManipulationInit.worked_lignum.get()),
					"a locked family form is asked unasked");
			helper.assertTrue(UnaskedSculptings.candidates(player, Verb.PROJECT).stream()
							.anyMatch(candidate -> candidate.manipulation() == ManipulationInit.lignum_mortis.get()),
					"a known memory in the order is not asked");
			project(player);
			helper.assertTrue(!"worked_lignum".equals(MovesetFixtures.sessionOf(player)), "a locked form answered");
		}
		helper.succeed();
	}

	/**
	 * The three memories that act on any block face (the gouge, the light trace, the hewing) are in no unasked order:
	 * known, they never take a pour on a stone wall, and each takes the same aim once it is selected on the radial.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void selectedOnlyMemoriesStayQuietUnasked(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos wall = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
		String[] selectedOnly = { "vascular_dowsing", "hematic_beacon", "hematic_hewing" };
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, null, 1000.0D);
			for (String id : selectedOnly) MovesetFixtures.learn(player, id);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(wall));
			for (String id : selectedOnly) {
				helper.assertTrue(UnaskedSculptings.selectedOnly(ManipulationInit.getByName(id)), id + " is in an unasked order");
			}
			for (Verb verb : Verb.values()) {
				helper.assertTrue(SculptingDispatcher.currentClaim(player, verb).isEmpty(),
						"a selection-only memory answered " + verb + " unasked: " + SculptingDispatcher.currentClaim(player, verb));
			}
			for (String id : selectedOnly) {
				MovesetFixtures.selectTool(player, id);
				helper.assertTrue(SculptingDispatcher.currentClaim(player, Verb.PROJECT)
								.filter(claim -> claim.selected().manipulation() == ManipulationInit.getByName(id)).isPresent(),
						"selected " + id + " did not take the wall, so its quiet proves nothing");
			}
			MovesetFixtures.selectTool(player, null);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void selectedToolMemoryClaimsByItsFullRule(GameTestHelper helper) {
		clear(helper, 1, 6, 2, 3);
		BlockPos grass = helper.absolutePos(new BlockPos(4, 0, 2));
		helper.getLevel().setBlock(grass, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "vital_effusion", 1000.0D);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(grass).add(0.0D, 0.5D, 0.0D));
			MovesetFixtures.selectTool(player, "vital_effusion");
			helper.assertTrue(SculptingDispatcher.selectedTool(player).isPresent(), "the selection did not hold Vital Effusion");
			helper.assertTrue(SculptingDispatcher.currentClaim(player, Verb.PROJECT).isPresent(),
					"selected Vital Effusion did not claim the grass block");
			MovesetFixtures.selectTool(player, null);
			helper.assertTrue(SculptingDispatcher.currentClaim(player, Verb.PROJECT).isEmpty(),
					"unselected Vital Effusion claimed the grass block");
			// The Staff's moveset is not the selection (2026-11-27): setting it at the Cradle selects nothing.
			MovesetFixtures.moveset(player, "vital_effusion");
			helper.assertTrue(SculptingDispatcher.selectedTool(player).isEmpty(), "the Staff's moveset was read as the selection");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void sprintHeldOnOpenGroundThrowsNoTendon(GameTestHelper helper) {
		clear(helper, 1, 8, 2, 4);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "tendon_line", 1000.0D);
			// Running forward, the crosshair on the ground a few blocks ahead.
			Vec3 ground = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 2)));
			aim(player, feet(helper, 1, 2), ground);
			latch(player);
			TendonAnchor anchor = HemoCapabilityAccess.getTendonAnchor(player);
			helper.assertTrue(!anchor.isSet(), "the movement key threw a tendon at the floor: " + anchor.pos() + " " + anchor.face());
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void tendonStillTakesAWallAndALedge(GameTestHelper helper) {
		clear(helper, 1, 8, 2, 4);
		BlockPos wall = helper.absolutePos(new BlockPos(8, 2, 2));
		helper.getLevel().setBlock(wall, Blocks.STONE.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "tendon_line", 1000.0D);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(wall).add(-0.5D, 0.0D, 0.0D));
			latch(player);
			TendonAnchor anchor = HemoCapabilityAccess.getTendonAnchor(player);
			helper.assertTrue(anchor.isSet() && anchor.pos().equals(wall) && anchor.face() == Direction.WEST,
					"the tendon did not take the wall: " + anchor.pos() + " " + anchor.face());
		}
		// A ledge: a block on the floor, its top a full block above the feet. A fresh player, so no line is held.
		BlockPos ledge = helper.absolutePos(new BlockPos(5, 1, 2));
		helper.getLevel().setBlock(ledge, Blocks.STONE.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "tendon_line", 1000.0D);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(ledge).add(0.0D, 0.5D, 0.0D));
			latch(player);
			TendonAnchor anchor = HemoCapabilityAccess.getTendonAnchor(player);
			helper.assertTrue(anchor.isSet() && anchor.pos().equals(ledge) && anchor.face() == Direction.UP,
					"the tendon did not take the ledge: " + anchor.pos() + " " + anchor.face());
		}
		helper.succeed();
	}
}
