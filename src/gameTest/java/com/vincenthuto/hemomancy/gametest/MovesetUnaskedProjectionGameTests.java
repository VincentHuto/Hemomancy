package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.entity.summon.EntityIronWall;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.ferric.FerricConstructShapes;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.ferric.LodeDrawSculpting;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.PyreticForgeRules;
import com.vincenthuto.hemomancy.common.manipulation.flammeus.PyreticForgeSculpting;
import com.vincenthuto.hemomancy.common.manipulation.mortem.LignumMortisSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.Verb;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.aim;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.blood;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.feet;
import static com.vincenthuto.hemomancy.gametest.FirstConversionsGameTests.project;

/**
 * Blood moveset, stage 2 (the target decides), the Projection memories: with each memory known and nothing selected on
 * the radial, aiming and holding Projection is answered by the memory that works the thing aimed at. Sanguine
 * Mending on a damaged drop and a worn anvil (and ahead of Pyretic Forge, so an iron tool is mended, not melted),
 * Pyretic Forge on a drop that smelts and on its recipe block, Lode Draw on ore, Lignum Mortis on a log and its worked
 * form only once unlocked, Furnace Veins on a furnace, the kindling only on the light itself (and then on its
 * neighbour too, as selected), Vital Effusion on a crop and never on grass. An unasked claim still asks {@code admits}
 * on every pulse, so protected ground pays nothing.
 */
@GameTestHolder("sculpting_validation")
@PrefixGameTestTemplate(false)
public final class MovesetUnaskedProjectionGameTests {
	private static final String EMPTY = "bastion/mobs/empty";

	private MovesetUnaskedProjectionGameTests() {
	}

	// ── Fixtures ──

	/**
	 * Active blood, both verbs, each of {@code known} known (the first also equipped, as before), nothing selected on
	 * either ring, Temper carried.
	 */
	private static void knowing(ServerPlayer player, double blood, String... known) {
		FirstConversionsGameTests.prepare(player, known.length == 0 ? null : known[0], blood);
		for (int i = 1; i < known.length; i++) MovesetFixtures.learn(player, known[i]);
		HemoCapabilityAccess.getKnownManipulations(player).setSelectedManip(BloodManipulation.BLANK);
		MovesetFixtures.selectTool(player, null);
	}

	/** The memory that would answer held Projection now, unasked; "nothing" when none would, "selected" if it was not unasked. */
	private static String answering(ServerPlayer player) {
		return SculptingDispatcher.currentClaim(player, Verb.PROJECT)
				.map(claim -> claim.selected().unasked() ? claim.selected().manipulation().getName() : "selected")
				.orElse("nothing");
	}

	/** A room: stone floor at y 0 over x 0..7, z 0..5, air to y 4. */
	private static void room(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 7, 4, 5);
	}

	/** A still item lying on the floor at {@code x}, {@code z} (relative). */
	private static ItemEntity drop(GameTestHelper helper, int x, int z, ItemStack stack) {
		ServerLevel level = helper.getLevel();
		Vec3 ground = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(x, 1, z)));
		ItemEntity item = new ItemEntity(level, ground.x, ground.y, ground.z, stack);
		item.setDeltaMovement(Vec3.ZERO);
		item.setNoGravity(true);
		level.addFreshEntity(item);
		return item;
	}

	/** Discards the items this test dropped and every item that came of them. */
	private static void sweep(GameTestHelper helper, List<UUID> own, BlockPos around) {
		ServerLevel level = helper.getLevel();
		for (UUID id : own) {
			if (level.getEntity(id) instanceof ItemEntity item) item.discard();
		}
		level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(3.0D)).forEach(ItemEntity::discard);
	}

	private static int count(GameTestHelper helper, BlockPos around, net.minecraft.world.item.Item kind) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(2.0D), item -> item.getItem().is(kind))
				.stream().mapToInt(item -> item.getItem().getCount()).sum();
	}

	// ── Sanguine Mending ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void mendingAnswersADamagedTool(GameTestHelper helper) {
		room(helper);
		BlockPos at = helper.absolutePos(new BlockPos(4, 1, 2));
		ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
		worn.setDamageValue(100);
		ItemEntity tool = drop(helper, 4, 2, worn);
		List<UUID> own = new ArrayList<>(List.of(tool.getUUID()));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "sanguine_mending");
			aim(player, feet(helper, 1, 2), tool.getBoundingBox().getCenter());
			helper.assertTrue("sanguine_mending".equals(answering(player)), "a damaged tool was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D, "the unasked mending did not pay for its pulse");
			helper.assertTrue(tool.getItem().getDamageValue() < 100, "the unasked pulse mended nothing: " + tool.getItem().getDamageValue());
			SculptingSessions.end(player, true);
			tool.discard();
			// A worn anvil answers too.
			helper.getLevel().setBlock(at, Blocks.DAMAGED_ANVIL.defaultBlockState(), 3);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(at));
			helper.assertTrue("sanguine_mending".equals(answering(player)), "a worn anvil was answered by " + answering(player));
		} finally {
			sweep(helper, own, at);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void aDamagedIronToolIsMendedNotMelted(GameTestHelper helper) {
		room(helper);
		BlockPos at = helper.absolutePos(new BlockPos(4, 1, 2));
		ItemStack worn = new ItemStack(Items.IRON_PICKAXE);
		worn.setDamageValue(100);
		ItemEntity tool = drop(helper, 4, 2, worn);
		List<UUID> own = new ArrayList<>(List.of(tool.getUUID()));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "pyretic_forge", "sanguine_mending");
			aim(player, feet(helper, 1, 2), tool.getBoundingBox().getCenter());
			helper.assertTrue("sanguine_mending".equals(answering(player)),
					"with both known, a damaged iron tool was answered by " + answering(player));
			project(player);
			helper.assertTrue(tool.isAlive() && tool.getItem().is(Items.IRON_PICKAXE), "the iron tool was melted");
			helper.assertTrue(tool.getItem().getDamageValue() < 100, "the iron tool was not mended");
			helper.assertTrue(count(helper, at, Items.IRON_NUGGET) == 0, "the forge smelted the tool into nuggets");
			SculptingSessions.end(player, true);
			// Without Mending the same drop is the forge's: the order, not the forge's rule, keeps the tool.
			HemoCapabilityAccess.getKnownManipulations(player).getKnownManips().remove(ManipulationInit.sanguine_mending.get());
			helper.assertTrue("pyretic_forge".equals(answering(player)),
					"without Mending the iron tool was answered by " + answering(player));
		} finally {
			sweep(helper, own, at);
		}
		helper.succeed();
	}

	/**
	 * An injured rampart the player raised is Mending's ahead of the Tendon Line, and its maker is read from the synced
	 * owner, not the field the server alone sets: a client decides the same claim.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void aFriendlyConstructIsMendedBeforeTheLine(GameTestHelper helper) {
		room(helper);
		ServerLevel level = helper.getLevel();
		Vec3 spot = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 1, 2)));
		try (CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel()) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "sanguine_mending", "tendon_line");
			EntityIronWall wall = new EntityIronWall(EntityInit.ferric_rampart.get(), level, player);
			wall.moveTo(spot.x, spot.y, spot.z, Direction.NORTH.toYRot(), 0.0F);
			wall.configure(player, FerricConstructShapes.Kind.WALL, Direction.NORTH, 200);
			level.addFreshEntity(wall);
			try {
				wall.setHealth(wall.getMaxHealth() - 4.0F);
				wall.creator = null;
				helper.assertTrue(wall.getCreator() == player, "the rampart's maker was not read from its synced owner");
				wall.creator = null;
				aim(player, feet(helper, 1, 2), wall.getBoundingBox().getCenter());
				helper.assertTrue("sanguine_mending".equals(answering(player)),
						"knowing both, the player's injured rampart was answered by " + answering(player));
				HemoCapabilityAccess.getKnownManipulations(player).getKnownManips().remove(ManipulationInit.sanguine_mending.get());
				helper.assertTrue("tendon_line".equals(answering(player)),
						"without Mending the rampart was answered by " + answering(player));
			} finally {
				wall.discard();
			}
		}
		helper.succeed();
	}

	/**
	 * A wild golem hunting a player is claimed by Mending on both sides (whom it hunts is the server's to know) and
	 * refused in {@code admits}, unpaid and unhealed.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void aHuntingGolemIsClaimedAndRefusedUnpaid(GameTestHelper helper) {
		room(helper);
		IronGolem golem = helper.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 1, 2));
		golem.setNoAi(true);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).joinLevel()) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "sanguine_mending", "tendon_line");
			golem.setHealth(golem.getMaxHealth() - 20.0F);
			golem.setTarget(player);
			float hurt = golem.getHealth();
			aim(player, feet(helper, 1, 2), golem.getBoundingBox().getCenter());
			helper.assertTrue("sanguine_mending".equals(answering(player)),
					"a hunting golem was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent == 0.0D, "the refused mending cost " + spent + " mL");
			helper.assertTrue(golem.getHealth() == hurt, "the hunting golem was healed");
			SculptingSessions.end(player, true);
		} finally {
			golem.discard();
		}
		helper.succeed();
	}

	// ── Pyretic Forge ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void pyreticSmeltsADrop(GameTestHelper helper) {
		room(helper);
		BlockPos at = helper.absolutePos(new BlockPos(4, 1, 2));
		ItemEntity ore = drop(helper, 4, 2, new ItemStack(Items.RAW_IRON, 5));
		List<UUID> own = new ArrayList<>(List.of(ore.getUUID()));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "pyretic_forge");
			aim(player, feet(helper, 1, 2), ore.getBoundingBox().getCenter());
			helper.assertTrue("pyretic_forge".equals(answering(player)), "raw iron on the ground was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D, "the unasked forge did not pay for its pulse");
			int smelted = PyreticForgeRules.itemsPerPulse(1.0D, 1.0D);
			helper.assertTrue(ore.getItem().getCount() == 5 - smelted,
					"one unasked pulse did not smelt " + smelted + ": " + ore.getItem().getCount() + " raw iron left");
			helper.assertTrue(count(helper, at, Items.IRON_INGOT) == smelted, "the smelted iron did not land where the ore lay");
			SculptingSessions.end(player, true);
		} finally {
			sweep(helper, own, at);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void pyreticFiresItsRecipeBlock(GameTestHelper helper) {
		room(helper);
		BlockPos sand = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(sand, Blocks.SAND.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "pyretic_forge");
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(sand));
			helper.assertTrue("pyretic_forge".equals(answering(player)), "sand was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D && PyreticForgeSculpting.fedInto(player, sand) > 0.0D,
					"the unasked forge did not start heating the sand");
			SculptingSessions.end(player, true);
		}
		helper.succeed();
	}

	// ── Lode Draw ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void lodeDrawAnswersOre(GameTestHelper helper) {
		room(helper);
		BlockPos ore = helper.absolutePos(new BlockPos(4, 1, 2));
		// A lode of four, so the first pulse does not reach all of it and break it at once.
		for (int i = 0; i < 4; i++) helper.getLevel().setBlock(ore.east(i), Blocks.IRON_ORE.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "lode_draw");
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(ore));
			helper.assertTrue("lode_draw".equals(answering(player)), "iron ore was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D && LodeDrawSculpting.drawSize(player) >= 1, "the unasked draw took nothing");
			SculptingSessions.end(player, true);
			helper.assertTrue(helper.getLevel().getBlockState(ore).isAir(), "the unasked draw did not break its ore on release");
		} finally {
			sweep(helper, List.of(), ore);
		}
		helper.succeed();
	}

	/** Review focus 4: an unasked claim still asks {@code admits} first, so protected ground pays nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void lodeDrawUnaskedIsRefusedOnProtectedGround(GameTestHelper helper) {
		room(helper);
		BlockPos ore = helper.absolutePos(new BlockPos(4, 1, 2));
		helper.getLevel().setBlock(ore, Blocks.IRON_ORE.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "lode_draw");
			player.setGameMode(GameType.ADVENTURE);
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(ore));
			// Still claimed, so it is the guard and not a missed claim that keeps the ore.
			helper.assertTrue("lode_draw".equals(answering(player)), "iron ore was answered by " + answering(player));
			float[] temper = HemoCapabilityAccess.getBloodTemper(player).snapshot();
			double spent = project(player);
			helper.assertTrue(spent == 0.0D && blood(player) == 2000.0D, "a refused unasked draw was paid for: " + blood(player));
			helper.assertTrue(java.util.Arrays.equals(temper, HemoCapabilityAccess.getBloodTemper(player).snapshot()),
					"a refused unasked draw spent Temper");
			helper.assertTrue(captured.said().contains(StaffMiningGameTests.REFUSED), "the refusal was silent: " + captured.said());
			helper.assertTrue(LodeDrawSculpting.drawSize(player) == 0, "a draw began on protected ground");
			SculptingSessions.end(player, true);
			helper.assertTrue(helper.getLevel().getBlockState(ore).is(Blocks.IRON_ORE), "a refused draw broke the ore");
		}
		helper.succeed();
	}

	// ── Lignum Mortis and its worked form ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void lignumRotsALog(GameTestHelper helper) {
		room(helper);
		BlockPos log = helper.absolutePos(new BlockPos(4, 1, 2));
		// A trunk of four, so the first pulse does not reach all of it and fell it at once.
		for (int y = 0; y < 4; y++) helper.getLevel().setBlock(log.above(y), Blocks.OAK_LOG.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "lignum_mortis");
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(log));
			helper.assertTrue("lignum_mortis".equals(answering(player)), "an oak log was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D && LignumMortisSculpting.crawlSize(player) >= 1, "the unasked rot reached nothing");
			SculptingSessions.end(player, true);
			helper.assertTrue(helper.getLevel().getBlockState(log).isAir(), "the unasked rot did not fell its log on release");
		} finally {
			sweep(helper, List.of(), log);
		}
		helper.succeed();
	}

	/** Review focus 3: a family form that is not unlocked never answers unasked; once unlocked, it does. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void workedLignumNeedsItsForm(GameTestHelper helper) {
		room(helper);
		BlockPos planks = helper.absolutePos(new BlockPos(4, 1, 2));
		// A post of four planks, so the first pulse does not reach all of it and fell it at once.
		for (int y = 0; y < 4; y++) helper.getLevel().setBlock(planks.above(y), Blocks.OAK_PLANKS.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "lignum_mortis");
			// Worked Lignum known, but its baseline below the form's level: locked.
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.getKnownManips().put(ManipulationInit.lignum_mortis.get(), new ManipLevel(1, 0));
			known.getKnownManips().put(ManipulationInit.worked_lignum.get(), new ManipLevel(1, 0));
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(planks));
			helper.assertTrue("nothing".equals(answering(player)), "planks were answered while the worked form was locked: "
					+ answering(player));
			MovesetFixtures.learn(player, "worked_lignum");
			helper.assertTrue("worked_lignum".equals(answering(player)),
					"planks were answered by " + answering(player) + " once the worked form was unlocked");
			double spent = project(player);
			helper.assertTrue(spent > 0.0D && LignumMortisSculpting.crawlSize(player) >= 1, "the unlocked form reached nothing");
			SculptingSessions.end(player, true);
		} finally {
			sweep(helper, List.of(), planks);
		}
		helper.succeed();
	}

	// ── Furnace Veins ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void furnaceVeinsAnswersAFurnace(GameTestHelper helper) {
		room(helper);
		BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 2));
		ServerLevel level = helper.getLevel();
		level.setBlock(pos, Blocks.FURNACE.defaultBlockState(), 3);
		((AbstractFurnaceBlockEntity) level.getBlockEntity(pos)).setItem(0, new ItemStack(Items.RAW_IRON, 2));
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "furnace_veins");
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(pos));
			helper.assertTrue("furnace_veins".equals(answering(player)), "a furnace was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D, "the unasked stoke did not pay for its pulse");
			helper.assertTrue(level.getBlockState(pos).getValue(AbstractFurnaceBlock.LIT), "the unasked stoke did not light the furnace");
			SculptingSessions.end(player, true);
		}
		helper.succeed();
	}

	// ── Crimson Flame Conjuration's kindling ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void kindlingAnswersOnlyTheLightItself(GameTestHelper helper) {
		room(helper);
		ServerLevel level = helper.getLevel();
		BlockPos stone = helper.absolutePos(new BlockPos(4, 1, 2));
		BlockPos candle = helper.absolutePos(new BlockPos(4, 1, 3));
		BlockPos neighbour = helper.absolutePos(new BlockPos(5, 1, 3));
		level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
		level.setBlock(candle, Blocks.CANDLE.defaultBlockState(), 3);
		level.setBlock(neighbour, Blocks.CANDLE.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "crimson_flame_conjuration");
			aim(player, feet(helper, 1, 2), Vec3.atCenterOf(stone));
			helper.assertTrue("nothing".equals(answering(player)), "a stone beside a candle was answered by " + answering(player));
			// Selected, the kindling still takes anything within reach of a light.
			MovesetFixtures.selectTool(player, "crimson_flame_conjuration");
			helper.assertTrue("selected".equals(answering(player)), "selected kindling did not take the stone beside a candle");
			MovesetFixtures.selectTool(player, null);
			aim(player, feet(helper, 1, 2), Vec3.atBottomCenterOf(candle).add(0.0D, 0.15D, 0.0D));
			helper.assertTrue("crimson_flame_conjuration".equals(answering(player)),
					"an unlit candle was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D, "the unasked kindling did not pay for its pulse");
			helper.assertTrue(level.getBlockState(candle).getValue(AbstractCandleBlock.LIT), "the aimed candle did not take fire");
			// Answered unasked, it works as selected: the light beside it takes fire on the same pulse.
			helper.assertTrue(level.getBlockState(neighbour).getValue(AbstractCandleBlock.LIT), "the neighbouring candle did not take fire");
			SculptingSessions.end(player, true);
		}
		helper.succeed();
	}

	// ── Vital Effusion ──

	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void effusionAnswersACropNotGrass(GameTestHelper helper) {
		room(helper);
		ServerLevel level = helper.getLevel();
		BlockPos soil = helper.absolutePos(new BlockPos(4, 0, 2));
		BlockPos crop = soil.above();
		BlockPos grass = helper.absolutePos(new BlockPos(4, 0, 4));
		level.setBlock(soil, Blocks.FARMLAND.defaultBlockState(), 3);
		level.setBlock(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3), 3);
		level.setBlock(grass, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			knowing(player, 2000.0D, "vital_effusion");
			aim(player, feet(helper, 1, 4), Vec3.atCenterOf(grass).add(0.0D, 0.5D, 0.0D));
			helper.assertTrue("nothing".equals(answering(player)), "a grass block was answered by " + answering(player));
			aim(player, feet(helper, 1, 2), Vec3.atBottomCenterOf(crop).add(0.0D, 0.25D, 0.0D));
			helper.assertTrue("vital_effusion".equals(answering(player)), "a wheat crop was answered by " + answering(player));
			double spent = project(player);
			helper.assertTrue(spent > 0.0D, "the unasked growth did not pay for its pulse");
			// Bone meal raises a crop at least two stages, so every roll passes.
			helper.assertTrue(level.getBlockState(crop).getValue(CropBlock.AGE) > 3,
					"the unasked growth did not grow the wheat: " + level.getBlockState(crop));
			SculptingSessions.end(player, true);
		}
		helper.succeed();
	}
}
