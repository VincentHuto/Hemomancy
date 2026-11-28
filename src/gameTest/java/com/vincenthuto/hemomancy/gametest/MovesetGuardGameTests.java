package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteEvents;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetHolds;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;


import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 1 (Task 2, the guard): a sneaking hold with the Staff in the weapon grip raises the plain block,
 * which halves a frontal direct hit at 4 mL a point blocked, holds its bearer to half pace and costs its upkeep each
 * second; it drops whole when blood runs short. Raised with Hematic Riposte known, it opens the parry window, charged
 * only when it catches something. A cell hand never guards, and death or logout clears it. Driven through the Staff's
 * own use and use tick; the block through its {@code DamageStages} entry, so difficulty scaling never touches the
 * numbers.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetGuardGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;

	private MovesetGuardGameTests() {
	}

	// ── Fixtures ──

	/** A clear room: a stone floor at y 0 over x 0..10, z 0..10 and air above it to y 4. */
	private static void clear(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 0; x <= 10; x++) {
			for (int z = 0; z <= 10; z++) {
				level.setBlock(helper.absolutePos(new BlockPos(x, 0, z)), Blocks.STONE.defaultBlockState(), 2);
				for (int y = 1; y <= 4; y++)
					level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), Blocks.AIR.defaultBlockState(), 2);
			}
		}
	}

	/** Active blood, both verbs known, each of {@code known} known (not equipped), nothing selected, the weapon grip. */
	private static void prepare(ServerPlayer player, double blood, String... known) {
		MovesetFixtures.prepare(player, blood, null);
		for (String id : known) learn(player, id);
	}

	/** Stands the player in the room's middle facing +Z, every yaw agreed. */
	private static void stand(GameTestHelper helper, ServerPlayer player) {
		BlockPos base = helper.absolutePos(new BlockPos(5, 1, 5));
		player.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, 0.0F, 0.0F);
		player.setYHeadRot(0.0F);
		player.setYBodyRot(0.0F);
		player.setOldPosAndRot();
	}

	/** The Staff into the main hand and a sneaking press of the use button: the guard goes up. */
	private static void raise(ServerPlayer player) {
		raiseGuard(player);
	}

	/** A still zombie {@code dz} blocks along +Z from the player: in front when positive, behind when negative. */
	private static Zombie zombie(GameTestHelper helper, ServerPlayer player, double dz) {
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.setPos(player.position().add(0.0D, 0.0D, dz));
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		return zombie;
	}

	/** A zombie's {@code amount}-point hit reaching the guard's stage. */
	private static LivingDamageEvent.Pre hit(ServerPlayer player, Zombie zombie, float amount) {
		LivingDamageEvent.Pre event = new LivingDamageEvent.Pre(player,
				new DamageContainer(player.damageSources().mobAttack(zombie), amount));
		GuardService.block(event);
		return event;
	}

	private static double upkeep() {
		return MovesetTuning.get().guardUpkeepMlPerSecond();
	}

	private static void lower(ServerPlayer player) {
		player.stopUsingItem();
		SculptingSessions.end(player, true);
		player.setShiftKeyDown(false);
	}

	// ── The block ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardHalvesAFrontalHit(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash");
			stand(helper, player);
			raise(player);
			helper.assertTrue(MovesetHolds.held(player) == MovesetSlot.GUARD, "a sneaking press is not the guard");
			helper.assertTrue(GuardService.guarding(player), "the sneaking press raised no guard: " + captured.said());
			double raised = blood(player);
			helper.assertTrue(Math.abs(BLOOD - upkeep() - raised) < 1.0E-6D, "the raise did not pay its first second: " + raised);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				helper.assertTrue(Math.abs(event.getNewDamage() - 5.0F) < 1.0E-4F,
						"a frontal 10-point hit did not land as 5: " + event.getNewDamage());
				helper.assertTrue(Math.abs(raised - blood(player) - 20.0D) < 1.0E-6D,
						"blocking 5 points did not cost 20 mL: " + (raised - blood(player)));
				helper.assertTrue(GuardService.guarding(player), "a paid block dropped the guard");
			} finally {
				zombie.discard();
				lower(player);
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardIgnoresAHitFromBehind(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash");
			stand(helper, player);
			raise(player);
			double raised = blood(player);
			Zombie zombie = zombie(helper, player, -1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				helper.assertTrue(event.getNewDamage() == 10.0F, "a hit from behind was blocked: " + event.getNewDamage());
				helper.assertTrue(blood(player) == raised, "a hit from behind cost blood");
			} finally {
				zombie.discard();
				lower(player);
			}
		}
		helper.succeed();
	}

	/** Too little blood to pay the block: the hit lands whole, nothing is paid, and the guard is down. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardDropsWhenBloodRunsShort(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, 12.0D, "blood_lash");
			stand(helper, player);
			raise(player);
			helper.assertTrue(GuardService.guarding(player), "the guard did not go up on 12 mL");
			double raised = blood(player);
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				helper.assertTrue(event.getNewDamage() == 10.0F, "an unpaid block still blocked: " + event.getNewDamage());
				helper.assertTrue(blood(player) == raised, "an unpaid block took blood: " + blood(player));
				helper.assertTrue(!GuardService.guarding(player) && !GuardService.hasSession(player),
						"the guard outlived running dry");
				helper.assertTrue(!player.isUsingItem(), "the use outlived the dry guard");
			} finally {
				zombie.discard();
				lower(player);
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardUpkeepIsPaidEachSecond(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash");
			stand(helper, player);
			raise(player);
			for (int tick = 0; tick < 40; tick++) useTick(player);
			double spent = BLOOD - blood(player);
			helper.assertTrue(Math.abs(spent - 3.0D * upkeep()) < 1.0E-6D,
					"two seconds held did not cost the raise and two upkeeps: " + spent);
			helper.assertTrue(GuardService.guarding(player), "a paid upkeep dropped the guard");
			lower(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardSlowsTheBearer(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash");
			stand(helper, player);
			raise(player);
			double pace = MovesetTuning.get().guardPace();
			helper.assertTrue(GuardService.movement(player).orElse(-1.0D) == pace, "the guard names no pace");
			helper.assertTrue(VerbChannel.declaresMovement(player) && VerbChannel.movementMultiplier(player) == pace,
					"the channel does not hold the guard to its pace: " + VerbChannel.movementMultiplier(player));
			lower(player);
			helper.assertTrue(GuardService.movement(player).isEmpty(), "a lowered guard still slows");
		}
		helper.succeed();
	}

	// ── The parry ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void raiseOpensTheRiposteWindowWhenKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash", "hematic_riposte");
			stand(helper, player);
			raise(player);
			BloodManipulation riposte = ManipulationInit.hematic_riposte.get();
			helper.assertTrue(HematicRiposteEvents.isParrying(player), "raising the guard opened no parry window");
			helper.assertTrue(Math.abs(BLOOD - upkeep() - blood(player)) < 1.0E-6D,
					"the window was charged before it caught anything: " + (BLOOD - blood(player)));
			helper.assertTrue(riposte.getRemainingCooldownTicks(player) > HematicRiposteRules.REFUND_COOLDOWN,
					"the window started no cooldown, so mashing the guard would parry every time");
			lower(player);
		}
		helper.succeed();
	}

	/** A guard-opened window that catches a frontal blow is paid for then, through Riposte, and shortens its cooldown. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void landedParryIsChargedToRiposte(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash", "hematic_riposte");
			stand(helper, player);
			raise(player);
			double raised = blood(player);
			BloodManipulation riposte = ManipulationInit.hematic_riposte.get();
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingIncomingDamageEvent blow = new LivingIncomingDamageEvent(player,
						new DamageContainer(player.damageSources().mobAttack(zombie), 6.0F));
				NeoForge.EVENT_BUS.post(blow);
				helper.assertTrue(blow.isCanceled(), "the guard's window did not parry a frontal blow");
				helper.assertTrue(raised - blood(player) > 0.0D, "the landed parry was not charged");
				helper.assertTrue(riposte.getRemainingCooldownTicks(player) <= HematicRiposteRules.REFUND_COOLDOWN,
						"the landed parry did not shorten Riposte's cooldown");
			} finally {
				zombie.discard();
				lower(player);
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void noParryWithoutRiposteKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash");
			stand(helper, player);
			raise(player);
			helper.assertTrue(GuardService.guarding(player), "the plain block needs no memory, yet did not go up");
			helper.assertTrue(!HematicRiposteEvents.isParrying(player), "the guard parried without Riposte known");
			lower(player);
		}
		helper.succeed();
	}

	// ── Hygiene and who may guard ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void guardClearsOnDeathAndLogout(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer leaving = CapturedPlayer.create(helper); CapturedPlayer dying = CapturedPlayer.create(helper)) {
			ServerPlayer left = leaving.player;
			prepare(left, BLOOD, "blood_lash");
			stand(helper, left);
			raise(left);
			helper.assertTrue(GuardService.hasSession(left), "no guard to clear on logout");
			TransientServerStateEvents.endPlayerSession(left);
			helper.assertTrue(!GuardService.hasSession(left), "the guard outlived the logout");
			lower(left);

			ServerPlayer died = dying.player;
			prepare(died, BLOOD, "blood_lash");
			stand(helper, died);
			raise(died);
			helper.assertTrue(GuardService.hasSession(died), "no guard to clear on death");
			GuardService.onDeath(new LivingDeathEvent(died, died.damageSources().generic()));
			helper.assertTrue(!GuardService.hasSession(died), "the guard outlived its bearer's death");
			lower(died);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cellHandCannotGuard(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_lash", "hematic_riposte");
			stand(helper, player);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.blood_projection.get()));
			player.setShiftKeyDown(true);
			player.startUsingItem(InteractionHand.MAIN_HAND);
			GuardService.raise(player);
			helper.assertTrue(!GuardService.hasSession(player) && !GuardService.guarding(player), "a cell hand raised the guard");
			helper.assertTrue(!HematicRiposteEvents.isParrying(player), "a cell hand's guard opened the parry window");
			Zombie zombie = zombie(helper, player, 1.5D);
			try {
				LivingDamageEvent.Pre event = hit(player, zombie, 10.0F);
				helper.assertTrue(event.getNewDamage() == 10.0F, "a cell hand blocked a hit");
				helper.assertTrue(blood(player) == BLOOD, "a cell hand paid for a guard");
			} finally {
				zombie.discard();
				lower(player);
			}
		}
		helper.succeed();
	}
}
