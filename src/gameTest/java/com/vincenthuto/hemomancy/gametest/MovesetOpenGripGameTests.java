package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.manips.StaffVerbPacket;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.SanguineCondenserBlockEntity;
import com.vincenthuto.hemomancy.common.world.farm.BloodFedGround;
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
 * Blood moveset, stage 1 (Task 5, the open grip): the Living Staff held open channels the two verbs and no moveset.
 * {@link StaffVerbPacket} turns the verb only in the open grip; the plain verb still pours into a tank; a tool
 * Sculpting still answers the selected memory; a family's kit move never answers a verb. The buttons themselves are
 * client input (the attack button's use is held by a client mixin), so these drive the server half: the verb the
 * packet sets, then the Staff's own use, use tick and stop, the way vanilla drives them.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetOpenGripGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;

	private MovesetOpenGripGameTests() {
	}

	// ── Fixtures ──

	/**
	 * Active blood, both verbs known, each of {@code known} known and equipped; {@code selected} is the selected memory,
	 * or nothing when null. The Staff is held open with Projection active. Temper is carried.
	 */
	private static void prepare(ServerPlayer player, String selected, String... known) {
		MovesetFixtures.prepare(player, BLOOD, selected, known);
		IKnownManipulations memories = HemoCapabilityAccess.getKnownManipulations(player);
		memories.setStaffGrip(StaffGrip.OPEN);
		memories.setActiveVerb(Verb.PROJECT);
	}

	/** A button on the open Staff: the verb it sends, then a press of the Staff's use. */
	private static void press(ServerPlayer player, Verb verb) {
		StaffVerbPacket.accept(player, verb);
		ItemStack staff = player.getMainHandItem();
		staff.use(player.level(), player, InteractionHand.MAIN_HAND);
	}

	private static Husk dummy(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	// ── The verb packet ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void staffVerbPacketSetsVerbOnlyInOpenGrip(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, "blood_lash", "blood_lash");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			BloodManipulation selected = known.getSelectedManip();
			holdStaff(player);

			known.setStaffGrip(StaffGrip.WEAPON);
			helper.assertTrue(!StaffVerbPacket.accept(player, Verb.ABSORB), "the weapon grip took a verb");
			helper.assertTrue(known.getActiveVerb() == Verb.PROJECT, "the weapon grip turned the verb");

			known.setStaffGrip(StaffGrip.OPEN);
			helper.assertTrue(StaffVerbPacket.accept(player, Verb.ABSORB), "the open grip refused Absorption");
			helper.assertTrue(known.getActiveVerb() == Verb.ABSORB, "the open grip did not turn the verb to Absorption");
			helper.assertTrue(known.getSelectedManip() == selected, "the verb packet put the selection down");
			helper.assertTrue(Moveset.openGrip(player), "the verb packet moved the grip");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get()), "the verb packet changed the Staff");
			helper.assertTrue(StaffVerbPacket.accept(player, Verb.PROJECT) && known.getActiveVerb() == Verb.PROJECT,
					"the open grip did not turn the verb back to Projection");

			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.blood_projection.get()));
			helper.assertTrue(!StaffVerbPacket.accept(player, Verb.ABSORB), "a cell hand took the Staff's verb");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.blood_projection.get()),
					"the verb packet turned a cell hand");
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			helper.assertTrue(!StaffVerbPacket.accept(player, Verb.ABSORB) && player.getMainHandItem().isEmpty(),
					"an empty hand took the Staff's verb or conjured a hand");
			helper.assertTrue(known.getActiveVerb() == Verb.PROJECT, "a refused verb packet still turned the verb");

			holdStaff(player);
			press(player, Verb.PROJECT);
			helper.assertTrue(player.isUsingItem(), "the open Staff did not start its use");
			helper.assertTrue(!StaffVerbPacket.accept(player, Verb.ABSORB) && known.getActiveVerb() == Verb.PROJECT,
					"a running channel was turned to the other verb");
			release(player);
		}
		helper.succeed();
	}

	// ── The verbs still work the world ──

	/** Aimed at a cauldron, open-grip Projection still seats a Condenser and pours blood into it. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void openGripProjectionFeedsATank(GameTestHelper helper) {
		clear(helper);
		BlockPos cauldron = at(helper, 10, 1, 9);
		helper.getLevel().setBlock(cauldron, Blocks.CAULDRON.defaultBlockState(), 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, null);
		holdStaff(player);
		aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(cauldron));
		press(player, Verb.PROJECT);
		helper.assertTrue(player.isUsingItem() && !MovesetHolds.holding(player), "the open Staff began a moveset hold");
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 40) return;
			aim(player, feet(helper, 10.5D, 12.5D), Vec3.atCenterOf(cauldron));
			useTick(player);
		});
		helper.runAtTickTime(45, () -> {
			try {
				helper.assertTrue(helper.getLevel().getBlockEntity(cauldron) instanceof SanguineCondenserBlockEntity,
						"open-grip Projection did not seat a Condenser in the cauldron");
				helper.assertTrue(blood(player) < BLOOD, "open-grip Projection poured no blood: " + blood(player));
			} finally {
				release(player);
				captured.close();
			}
			helper.succeed();
		});
	}

	/** Vital Effusion selected and held on a crop in the open grip: the tool Sculpting feeds the soil under it. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void openGripRunsAToolSculpting(GameTestHelper helper) {
		clear(helper);
		BlockPos soil = at(helper, 10, 0, 9);
		BlockPos crop = soil.above();
		helper.getLevel().setBlock(soil, Blocks.FARMLAND.defaultBlockState(), 3);
		helper.getLevel().setBlock(crop, Blocks.WHEAT.defaultBlockState(), 3);
		Vec3 aimAt = new Vec3(crop.getX() + 0.5D, crop.getY() + 0.05D, crop.getZ() + 0.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, "vital_effusion", "vital_effusion");
		holdStaff(player);
		aim(player, feet(helper, 10.5D, 12.5D), aimAt);
		press(player, Verb.PROJECT);
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 40) return;
			aim(player, feet(helper, 10.5D, 12.5D), aimAt);
			useTick(player);
		});
		helper.runAtTickTime(45, () -> {
			try {
				helper.assertTrue(BloodFedGround.stamped(helper.getLevel(), BloodFedGround.soilOf(crop)),
						"open-grip Projection with Vital Effusion selected did not feed the crop's soil");
			} finally {
				release(player);
				captured.close();
			}
			helper.succeed();
		});
	}

	// ── No moveset in the open grip ──

	/** Glacial Grasp selected and held on a creature in the open grip: no ice hand, no lash. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void openGripNeverRunsAKitMove(GameTestHelper helper) {
		clear(helper);
		Husk husk = dummy(helper, feet(helper, 10.5D, 9.5D));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, "glacial_grasp", "glacial_grasp", "blood_lash");
			holdStaff(player);
			aim(player, feet(helper, 10.5D, 12.5D), husk.getBoundingBox().getCenter());
			press(player, Verb.PROJECT);
			helper.assertTrue(player.isUsingItem() && !MovesetHolds.holding(player), "the open Staff began a moveset hold");
			for (int i = 0; i < 20; i++) {
				aim(player, feet(helper, 10.5D, 12.5D), husk.getBoundingBox().getCenter());
				useTick(player);
				SculptingSessions.Session session = SculptingSessions.current(player);
				helper.assertTrue(session == null || !"glacial_grasp".equals(session.manipulation()),
						"open-grip Projection opened the ice hand");
				helper.assertTrue(!StrandService.isOpen(player), "open-grip Projection opened a lash");
			}
			release(player);
			press(player, Verb.ABSORB);
			for (int i = 0; i < 20; i++) {
				aim(player, feet(helper, 10.5D, 12.5D), husk.getBoundingBox().getCenter());
				useTick(player);
				SculptingSessions.Session session = SculptingSessions.current(player);
				helper.assertTrue(session == null || !"glacial_grasp".equals(session.manipulation()),
						"open-grip Absorption ran a Glacial Grasp kit move");
			}
			release(player);
		} finally {
			husk.discard();
		}
		helper.succeed();
	}
}
