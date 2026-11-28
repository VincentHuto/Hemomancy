package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.entity.menagerie.AnimalTaint;
import com.vincenthuto.hemomancy.common.entity.menagerie.MenagerieLeash;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.manipulation.animus.TendonLineSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.PacketSyncMenagerieLeash;
import com.vincenthuto.hemomancy.common.world.chum.ChumPools;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.absorbTick;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.project;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.aim;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.at;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.blood;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.feet;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.sessionOf;

/**
 * Blood moveset, stage 2 (the target decides), water, creatures and Absorption: with nothing selected, a known memory
 * answers what it works on its own. Water freezes before it conducts, and sneaking pours chum into it; ice thaws under
 * Absorption; iron is kept live but the Iron Brazier is fed; the Tendon Line leads a creature and reels in one it leads,
 * and sneaking doses an animal instead; Carrion Communion draws from remains ahead of Sanguine Magnetism, which pulls
 * every other drop; Blood Eclipse snuffs a light only when the light itself is aimed at. A refused unasked claim pays
 * nothing.
 */
@GameTestHolder("sculpting_validation")
@PrefixGameTestTemplate(false)
public final class MovesetUnaskedOtherGameTests {
	private static final String EMPTY = "bastion/mobs/empty";
	private static final double BLOOD = 2_000.0D;

	private MovesetUnaskedOtherGameTests() {
	}

	// ── Fixtures ──

	/** A stone room over x 0..8, z 0..6, air to y 4. */
	private static void room(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 8, 4, 6);
	}

	/** A three by three pond of still water sunk into the floor at x 4..6, z 2..4; returns the middle of its surface. */
	private static Vec3 pond(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (int x = 4; x <= 6; x++) {
			for (int z = 2; z <= 4; z++) {
				level.setBlock(at(helper, x, -1, z), Blocks.STONE.defaultBlockState(), 2);
				level.setBlock(at(helper, x, 0, z), Blocks.WATER.defaultBlockState(), 3);
			}
		}
		BlockPos middle = at(helper, 5, 0, 3);
		return new Vec3(middle.getX() + 0.5D, middle.getY() + level.getFluidState(middle).getHeight(level, middle),
				middle.getZ() + 0.5D);
	}

	private static int frozen(GameTestHelper helper) {
		int count = 0;
		for (int x = 4; x <= 6; x++) {
			for (int z = 2; z <= 4; z++) {
				if (helper.getLevel().getBlockState(at(helper, x, 0, z)).is(BlockInit.frozen_cruor.get())) count++;
			}
		}
		return count;
	}

	/** Active blood, both verbs, each of {@code known} known and equipped, nothing selected on either ring. */
	private static void knowing(ServerPlayer player, String... known) {
		MovesetFixtures.prepare(player, BLOOD, null, known);
		MovesetFixtures.selectTool(player, null);
	}

	/** {@link #knowing}, at the third Degree, so a creature may be led. */
	private static void keeper(ServerPlayer player, String... known) {
		knowing(player, known);
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(3);
	}

	/** The memory that would answer {@code verb} now, or "nothing". */
	private static String answering(ServerPlayer player, Verb verb) {
		Optional<SculptingDispatcher.Claim> claim = SculptingDispatcher.currentClaim(player, verb);
		return claim.map(found -> found.selected().manipulation().getName()).orElse("nothing");
	}

	private static Vec3 standing(GameTestHelper helper) {
		return feet(helper, 2.5D, 3.5D);
	}

	private static ItemEntity drop(GameTestHelper helper, ItemStack stack, int x, int z) {
		BlockPos cell = at(helper, x, 1, z);
		ItemEntity item = new ItemEntity(helper.getLevel(), cell.getX() + 0.5D, cell.getY(), cell.getZ() + 0.5D, stack,
				0.0D, 0.0D, 0.0D);
		item.setPickUpDelay(40);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	// ── Water ──

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void waterFreezesBeforeItConducts(GameTestHelper helper) {
		room(helper);
		Vec3 surface = pond(helper);
		// Synaptic Jolt alone answers the water, so it is the order that gives it to the freeze below.
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "synaptic_jolt");
			aim(player, standing(helper), surface);
			helper.assertTrue("synaptic_jolt".equals(answering(player, Verb.PROJECT)),
					"Synaptic Jolt alone did not answer the water: " + answering(player, Verb.PROJECT));
		}
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "glacial_grasp", "synaptic_jolt");
		aim(player, standing(helper), surface);
		helper.assertTrue("glacial_grasp".equals(answering(player, Verb.PROJECT)),
				"knowing both, the water was not given to the freeze: " + answering(player, Verb.PROJECT));
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 15) return;
			aim(player, standing(helper), surface);
			project(player);
		});
		helper.runAtTickTime(20, () -> {
			try {
				helper.assertTrue(frozen(helper) > 0, "the held pour froze no water");
				helper.assertTrue(blood(player) < BLOOD, "the freeze was not paid for");
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void waterTakesChumWhenSneaking(GameTestHelper helper) {
		room(helper);
		Vec3 surface = pond(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "glacial_grasp", "synaptic_jolt");
			player.setShiftKeyDown(true);
			aim(player, standing(helper), surface);
			helper.assertTrue("nothing".equals(answering(player, Verb.PROJECT)),
					"a memory answered a sneaking pour on water: " + answering(player, Verb.PROJECT));
			for (int i = 0; i < 5; i++) project(player);
			helper.assertTrue(ChumPools.at(helper.getLevel(), surface) != null, "the sneaking pour made no chum");
			helper.assertTrue(frozen(helper) == 0, "a sneaking pour froze the water");
			helper.assertTrue("no session".equals(sessionOf(player)), "a sneaking pour opened " + sessionOf(player));
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void freezeUnaskedIsRefusedOnProtectedGround(GameTestHelper helper) {
		room(helper);
		Vec3 surface = pond(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "glacial_grasp");
			player.setGameMode(GameType.ADVENTURE);
			aim(player, standing(helper), surface);
			helper.assertTrue("glacial_grasp".equals(answering(player, Verb.PROJECT)),
					"the freeze did not answer the water, so the guard was never reached");
			float[] temper = HemoCapabilityAccess.getBloodTemper(player).snapshot();
			double spent = project(player);
			helper.assertTrue(spent == 0.0D && blood(player) == BLOOD, "a refused unasked freeze was paid for: " + blood(player));
			helper.assertTrue(java.util.Arrays.equals(temper, HemoCapabilityAccess.getBloodTemper(player).snapshot()),
					"a refused unasked freeze spent Temper");
			helper.assertTrue(frozen(helper) == 0, "a refused freeze froze the water");
			helper.assertTrue(ChumPools.at(helper.getLevel(), surface) == null, "a refused claim let the plain pour make chum");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void thawAnswersIce(GameTestHelper helper) {
		room(helper);
		BlockPos ice = at(helper, 5, 1, 3);
		helper.getLevel().setBlock(ice, Blocks.ICE.defaultBlockState(), 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "glacial_grasp");
		aim(player, standing(helper), Vec3.atCenterOf(ice));
		helper.assertTrue("glacial_grasp".equals(answering(player, Verb.ABSORB)),
				"the thaw did not answer the ice: " + answering(player, Verb.ABSORB));
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 20) return;
			aim(player, standing(helper), Vec3.atCenterOf(ice));
			absorbTick(player);
		});
		helper.runAtTickTime(25, () -> {
			try {
				player.stopUsingItem();
				helper.assertTrue(!helper.getLevel().getBlockState(ice).is(Blocks.ICE), "held Absorption did not thaw the ice");
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	// ── Conductors ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void conductorAnswersIronNotTheBrazier(GameTestHelper helper) {
		room(helper);
		BlockPos iron = at(helper, 5, 1, 3);
		BlockPos brazier = at(helper, 5, 1, 5);
		helper.getLevel().setBlock(iron, Blocks.IRON_BLOCK.defaultBlockState(), 3);
		helper.getLevel().setBlock(brazier, BlockInit.iron_brazier.get().defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "synaptic_jolt");
			aim(player, standing(helper), Vec3.atCenterOf(brazier));
			helper.assertTrue("nothing".equals(answering(player, Verb.PROJECT)),
					"a memory answered the Iron Brazier, which receives blood: " + answering(player, Verb.PROJECT));
			aim(player, standing(helper), Vec3.atCenterOf(iron));
			helper.assertTrue("synaptic_jolt".equals(answering(player, Verb.PROJECT)),
					"Synaptic Jolt did not answer an iron block: " + answering(player, Verb.PROJECT));
			double spent = project(player);
			helper.assertTrue("synaptic_jolt".equals(sessionOf(player)), "no live session opened on the iron: " + sessionOf(player));
			helper.assertTrue(spent > 0.0D, "keeping the iron live was not paid for");
		}
		helper.succeed();
	}

	// ── Creatures ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void tendonLeadsACreature(GameTestHelper helper) {
		room(helper);
		Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 1, 3));
		pig.setNoAi(true);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		try {
			keeper(player, "tendon_line");
			aim(player, standing(helper), pig.getBoundingBox().getCenter());
			helper.assertTrue("tendon_line".equals(answering(player, Verb.PROJECT)),
					"the Tendon Line did not answer a creature: " + answering(player, Verb.PROJECT));
			double spent = project(player);
			helper.assertTrue(MenagerieLeash.leads(player, pig), "the unasked line did not lead the pig");
			helper.assertTrue(spent > 0.0D, "throwing the line cost nothing");
			helper.assertTrue(!AnimalTaint.tainted(pig), "the pig was dosed as well as led");
		} finally {
			MenagerieLeash.release(pig, false);
			pig.discard();
			captured.close();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aCowIsDosedWhenSneaking(GameTestHelper helper) {
		room(helper);
		Cow cow = helper.spawn(EntityType.COW, new BlockPos(5, 1, 3));
		cow.setNoAi(true);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		try {
			keeper(player, "tendon_line");
			player.setShiftKeyDown(true);
			aim(player, standing(helper), cow.getBoundingBox().getCenter());
			helper.assertTrue("nothing".equals(answering(player, Verb.PROJECT)),
					"a memory answered a sneaking pour on a cow: " + answering(player, Verb.PROJECT));
			double spent = project(player);
			helper.assertTrue(Math.abs(spent - AnimalTaint.DOSE_ML) < 1.0E-6D, "the dose cost " + spent + " mL");
			helper.assertTrue(AnimalTaint.tainted(cow), "the sneaking pour did not dose the cow");
			helper.assertTrue(!MenagerieLeash.isLed(cow), "the sneaking pour led the cow");
		} finally {
			MenagerieLeash.release(cow, false);
			cow.discard();
			captured.close();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void haulAnswersALedMob(GameTestHelper helper) {
		room(helper);
		Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 1, 3));
		pig.setNoAi(true);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		try {
			keeper(player, "tendon_line");
			aim(player, standing(helper), pig.getBoundingBox().getCenter());
			helper.assertTrue("nothing".equals(answering(player, Verb.ABSORB)),
					"the haul answered a creature the player does not lead: " + answering(player, Verb.ABSORB));
			MenagerieLeash.leash(player, pig);
			helper.assertTrue("tendon_line".equals(answering(player, Verb.ABSORB)),
					"the haul did not answer a led pig: " + answering(player, Verb.ABSORB));
			helper.assertTrue("nothing".equals(answering(player, Verb.PROJECT)),
					"the throw answered a pig already led: " + answering(player, Verb.PROJECT));
		} finally {
			MenagerieLeash.release(pig, false);
			pig.discard();
			captured.close();
		}
		helper.succeed();
	}

	/**
	 * Who leads a creature is told to the clients tracking it, and a copy given only that claims the lead and the haul
	 * as the led creature does: the keeper's client names the same memory in the preview and the channel readout.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aLedMobReadsAlikeOnAClientCopy(GameTestHelper helper) {
		room(helper);
		Pig pig = helper.spawn(EntityType.PIG, new BlockPos(5, 1, 3));
		Pig copy = helper.spawn(EntityType.PIG, new BlockPos(5, 1, 5));
		pig.setNoAi(true);
		copy.setNoAi(true);
		CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer player = captured.player;
		TendonLineSculpting.Throw lead = new TendonLineSculpting.Throw();
		TendonLineSculpting.Haul haul = new TendonLineSculpting.Haul();
		VerbTarget onPig = new VerbTarget.Creature(pig, pig.getBoundingBox().getCenter());
		VerbTarget onCopy = new VerbTarget.Creature(copy, copy.getBoundingBox().getCenter());
		try {
			keeper(player, "tendon_line");
			MenagerieLeash.leash(player, pig);
			PacketSyncMenagerieLeash told = MenagerieLeash.syncPacket(pig);
			helper.assertTrue(told.entityId() == pig.getId() && told.keeper().equals(Optional.of(player.getUUID())),
					"the trackers were not told who leads the pig: " + told);
			MenagerieLeash.mirror(copy, told.keeper().orElse(null));
			helper.assertTrue(haul.answersUnasked(player, onPig) && haul.answersUnasked(player, onCopy),
					"the haul did not answer the led pig on both sides");
			helper.assertTrue(!lead.answersUnasked(player, onPig) && !lead.answersUnasked(player, onCopy),
					"the lead answered a pig already led on one side");
			MenagerieLeash.release(pig, false);
			told = MenagerieLeash.syncPacket(pig);
			helper.assertTrue(told.keeper().isEmpty(), "a let-go pig still names a keeper: " + told);
			MenagerieLeash.mirror(copy, told.keeper().orElse(null));
			helper.assertTrue(!haul.answersUnasked(player, onCopy) && lead.answersUnasked(player, onCopy),
					"the copy did not read as free once the pig was let go");
		} finally {
			MenagerieLeash.release(pig, false);
			MenagerieLeash.mirror(copy, null);
			pig.discard();
			copy.discard();
			captured.close();
		}
		helper.succeed();
	}

	// ── Drops ──

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void carrionBeforeMagnetism(GameTestHelper helper) {
		room(helper);
		ItemEntity flesh = drop(helper, new ItemStack(Items.ROTTEN_FLESH, 4), 5, 3);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "carrion_communion", "sanguine_magnetism");
		aim(player, standing(helper), flesh.position());
		helper.assertTrue("carrion_communion".equals(answering(player, Verb.ABSORB)),
				"knowing both, rotten flesh was not given to Carrion Communion: " + answering(player, Verb.ABSORB));
		int[] tick = {0};
		String[] magnetism = {null};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 20 || !flesh.isAlive()) return;
			aim(player, standing(helper), flesh.position());
			absorbTick(player);
			if ("sanguine_magnetism".equals(sessionOf(player))) magnetism[0] = "at tick " + tick[0];
		});
		helper.runAtTickTime(25, () -> {
			try {
				player.stopUsingItem();
				helper.assertTrue(magnetism[0] == null, "Sanguine Magnetism took the remains " + magnetism[0]);
				helper.assertTrue(!flesh.isAlive() || flesh.getItem().getCount() < 4, "Carrion Communion drew nothing from the flesh");
				helper.assertTrue(!player.getInventory().contains(new ItemStack(Items.ROTTEN_FLESH)),
						"the remains were pulled in, not drawn from");
			} finally {
				flesh.discard();
				captured.close();
			}
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void magnetismAnswersOtherDrops(GameTestHelper helper) {
		room(helper);
		ItemEntity iron = drop(helper, new ItemStack(Items.RAW_IRON, 2), 5, 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, "carrion_communion", "sanguine_magnetism");
			aim(player, standing(helper), iron.position());
			helper.assertTrue("sanguine_magnetism".equals(answering(player, Verb.ABSORB)),
					"Sanguine Magnetism did not answer dropped raw iron: " + answering(player, Verb.ABSORB));
		} finally {
			iron.discard();
		}
		helper.succeed();
	}

	// ── Lights ──

	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void snuffAnswersOnlyTheLightItself(GameTestHelper helper) {
		room(helper);
		BlockPos stone = at(helper, 5, 1, 3);
		BlockPos campfire = at(helper, 5, 1, 4);
		helper.getLevel().setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
		helper.getLevel().setBlock(campfire, Blocks.CAMPFIRE.defaultBlockState(), 3);
		Vec3 onCampfire = new Vec3(campfire.getX() + 0.5D, campfire.getY() + 0.2D, campfire.getZ() + 0.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		knowing(player, "blood_eclipse");
		// A stone beside the lit campfire: the full claim would take it, the unasked one does not.
		aim(player, standing(helper), Vec3.atCenterOf(stone));
		helper.assertTrue("nothing".equals(answering(player, Verb.ABSORB)),
				"Blood Eclipse answered a stone beside a light unasked: " + answering(player, Verb.ABSORB));
		MovesetFixtures.selectTool(player, "blood_eclipse");
		helper.assertTrue("blood_eclipse".equals(answering(player, Verb.ABSORB)),
				"selected Blood Eclipse did not take the stone beside the light");
		MovesetFixtures.selectTool(player, null);
		aim(player, standing(helper), onCampfire);
		helper.assertTrue("blood_eclipse".equals(answering(player, Verb.ABSORB)),
				"Blood Eclipse did not answer the lit campfire itself: " + answering(player, Verb.ABSORB));
		int[] tick = {0};
		helper.onEachTick(() -> {
			if (tick[0]++ >= 20) return;
			aim(player, standing(helper), onCampfire);
			absorbTick(player);
		});
		helper.runAtTickTime(25, () -> {
			try {
				player.stopUsingItem();
				helper.assertTrue(!helper.getLevel().getBlockState(campfire).getValue(CampfireBlock.LIT),
						"held Absorption did not snuff the campfire");
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}
}
