package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.BloodProjectionItem;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSelection;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineCondenserBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 1 (Task 1, the foundation): the Living Staff held in the weapon grip runs the active family's
 * heavy, or plain blood's whip, through the moveset alone, pours nothing into the world, and lets go cleanly; a cell
 * hand never lashes; the inner ring sets the grip only with the Staff in hand. Driven through the Staff's own use, use
 * tick and stop, the way vanilla drives them.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetGameTests {
	private static final String EMPTY = "empty";

	private MovesetGameTests() {
	}

	// ── Fixtures (the rest are MovesetFixtures) ──

	private static Husk dummy(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	// ── The heavy ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void heavyRunsTheActiveFamilyInWeaponGrip(GameTestHelper helper) {
		clear(helper);
		Husk husk = dummy(helper, feet(helper, 10.5D, 9.5D));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "glacial_grasp", "glacial_grasp", "blood_lash");
			aim(player, feet(helper, 10.5D, 12.5D), husk.getBoundingBox().getCenter());
			pressStaff(player);
			helper.assertTrue(player.isUsingItem() && MovesetHolds.holding(player), "a weapon-grip press opened no hold");
			helper.assertTrue(MovesetHolds.held(player) == MovesetSlot.HEAVY, "a plain press is not the heavy");
			useTick(player);
			SculptingSessions.Session session = SculptingSessions.current(player);
			helper.assertTrue(session != null && "glacial_grasp".equals(session.manipulation()),
					"the held heavy did not run the active family: " + (session == null ? "no session" : session.manipulation()));
			release(player);
		} finally {
			husk.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void heavyFallsBackToPlainBlood(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(at(helper, 10, 3, 2)));
			pressStaff(player);
			helper.assertTrue(Moveset.held(player, MovesetSlot.HEAVY).map(selected -> selected.manipulation().getName())
					.orElse("").equals("blood_lash"), "with nothing selected the heavy is not plain blood's whip");
			useTick(player);
			SculptingSessions.Session session = SculptingSessions.current(player);
			helper.assertTrue(session != null && "blood_lash".equals(session.manipulation()),
					"the plain heavy did not open the whip: " + (session == null ? "no session" : session.manipulation()));
			release(player);
		}
		helper.succeed();
	}

	/** Aimed at a cauldron for 40 ticks, the weapon grip's heavy leaves it a cauldron and takes no blood into it. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void weaponGripPoursNothing(GameTestHelper helper) {
		clear(helper);
		BlockPos cauldron = at(helper, 10, 1, 9);
		helper.getLevel().setBlock(cauldron, Blocks.CAULDRON.defaultBlockState(), 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, 4_000.0D, null, "blood_lash");
		aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(cauldron));
		pressStaff(player);
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 40) return;
			aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(cauldron));
			useTick(player);
		});
		helper.runAtTickTime(45, () -> {
			try {
				helper.assertTrue(player.isUsingItem(), "the hold let go on its own");
				helper.assertTrue(helper.getLevel().getBlockState(cauldron).is(Blocks.CAULDRON)
								&& !(helper.getLevel().getBlockEntity(cauldron) instanceof SanguineCondenserBlockEntity),
						"the weapon grip poured into the cauldron");
				helper.assertTrue(blood(player) == 4_000.0D, "the weapon grip spent blood on a cauldron: " + blood(player));
			} finally {
				release(player);
				captured.close();
			}
			helper.succeed();
		});
	}

	// ── Who may strike ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cellHandNeverLashes(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, "blood_lash", "blood_lash");
			aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(at(helper, 10, 3, 2)));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.blood_projection.get()));
			helper.assertTrue(StrandService.tapLash(player) == null, "a cell hand found a lash to tap");
			helper.assertTrue(!MovesetDispatcher.light(player), "a cell hand struck the light");
			helper.assertTrue(!StrandService.tap(player), "a cell hand tapped");
			player.startUsingItem(InteractionHand.MAIN_HAND);
			for (int i = 0; i < 12; i++) BloodProjectionItem.projectFromEntity(player.level(), player, 5.0D, 100.0D);
			helper.assertTrue(!StrandService.isOpen(player), "held Projection from a cell hand opened a lash");
			player.stopUsingItem();
			SculptingSessions.end(player, true);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			helper.assertTrue(!MovesetDispatcher.light(player), "an empty hand struck the light");
		}
		helper.succeed();
	}

	// ── Hold hygiene ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void holdEndsWhenStaffLeavesHand(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 4_000.0D, null, "blood_lash");
			aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(at(helper, 10, 3, 2)));
			ItemStack staff = pressStaff(player);
			useTick(player);
			helper.assertTrue(MovesetHolds.holding(player), "no hold to end");
			// The hotbar moves to an empty slot mid-hold.
			player.getInventory().selected = 1;
			staff.getItem().onUseTick(player.level(), player, staff, player.getUseItemRemainingTicks());
			helper.assertTrue(!player.isUsingItem(), "the use outlived the Staff leaving the hand");
			helper.assertTrue(!MovesetHolds.holding(player), "a hold outlived the Staff leaving the hand");
			helper.assertTrue(SculptingSessions.current(player) == null, "a session outlived the Staff leaving the hand");
			helper.assertTrue(!StrandService.isOpen(player), "a strand outlived the Staff leaving the hand");
		}
		helper.succeed();
	}
}
