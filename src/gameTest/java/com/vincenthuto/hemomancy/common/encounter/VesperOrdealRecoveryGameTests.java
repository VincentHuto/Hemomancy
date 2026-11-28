package com.vincenthuto.hemomancy.common.encounter;

import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheCrownedRefusalEntity;
import com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperTheEveningStarEntity;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(Hemomancy.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VesperOrdealRecoveryGameTests {
	private VesperOrdealRecoveryGameTests() { }

	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 80,
			batch = "vesperOrdealRecovery")
	public static void loadedDuplicateVespersLeaveOneOwnedBoss(GameTestHelper helper) {
		var level = helper.getLevel();
		UUID ownerId = UUID.randomUUID();
		UUID bloomId = UUID.randomUUID();
		BlockPos center = helper.absolutePos(new BlockPos(8, 3, 8));
		long bloomOrigin = center.below().asLong();
		ServerPlayer owner = new ServerPlayer(level.getServer(), level,
				new GameProfile(ownerId, "vesper-recovery"), ClientInformation.createDefault());
		owner.getPersistentData().putLong("hemomancy:vesper_ordeal_bloom", bloomOrigin);
		owner.getPersistentData().putUUID("hemomancy:vesper_ordeal_bloom_id", bloomId);
		try {
			for (int i = 0; i < 2; i++) {
				VesperTheCrownedRefusalEntity boss = EntityInit.vesper_crowned_refusal.get().create(level);
				boss.setOrdeal(ownerId, bloomOrigin, bloomId);
				boss.moveTo(center.getX() + i, center.getY(), center.getZ());
				level.addFreshEntity(boss);
			}
			helper.assertTrue(VesperOrdealManager.findOwnedVesper(level, owner, center) != null,
					"Recovery must retain one matching Crowned Refusal");
			helper.assertTrue(level.getEntitiesOfClass(VesperTheCrownedRefusalEntity.class,
					new AABB(center).inflate(5)).size() == 1,
					"Recovery must remove the duplicate Crowned Refusal loaded after login");
			helper.succeed();
		} finally {
			owner.discard();
		}
	}

	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 80,
			batch = "vesperOrdealRecovery")
	public static void phaseTwoWinsOverLateLoadedFirstPhase(GameTestHelper helper) {
		var level = helper.getLevel();
		UUID ownerId = UUID.randomUUID();
		UUID bloomId = UUID.randomUUID();
		BlockPos center = helper.absolutePos(new BlockPos(8, 3, 8));
		long bloomOrigin = center.below().asLong();
		ServerPlayer owner = new ServerPlayer(level.getServer(), level,
				new GameProfile(ownerId, "vesper-phase-recovery"), ClientInformation.createDefault());
		owner.getPersistentData().putLong("hemomancy:vesper_ordeal_bloom", bloomOrigin);
		owner.getPersistentData().putUUID("hemomancy:vesper_ordeal_bloom_id", bloomId);
		try {
			VesperTheCrownedRefusalEntity first = EntityInit.vesper_crowned_refusal.get().create(level);
			first.setOrdeal(ownerId, bloomOrigin, bloomId);
			first.moveTo(center.getX(), center.getY(), center.getZ());
			level.addFreshEntity(first);
			VesperTheEveningStarEntity second = EntityInit.vesper_evening_star.get().create(level);
			second.setOrdeal(ownerId, bloomOrigin, bloomId);
			second.moveTo(center.getX() + 1, center.getY(), center.getZ());
			level.addFreshEntity(second);
			helper.assertTrue(VesperOrdealManager.findOwnedVesper(level, owner, center) == second
					&& !first.isAlive(), "Late first-phase load must not reset an active Evening Star");
			helper.succeed();
		} finally {
			owner.discard();
		}
	}

	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 80,
			batch = "vesperOrdealRecovery")
	public static void reloadMidBurrowSurfacesIntoRecovery(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(8, 3, 8));
		VesperTheCrownedRefusalEntity boss = EntityInit.vesper_crowned_refusal.get().create(level);
		boss.moveTo(center.getX(), center.getY(), center.getZ());
		level.addFreshEntity(boss);
		call(boss, "startBurrow", new Class<?>[] { boolean.class }, false);
		for (int i = 0; i < 40; i++) boss.tick();
		helper.assertTrue(boss.isBurrowing(), "the burrow must be underway before the save");
		net.minecraft.nbt.CompoundTag saved = boss.saveWithoutId(new net.minecraft.nbt.CompoundTag());
		boss.discard();
		VesperTheCrownedRefusalEntity loaded = EntityInit.vesper_crowned_refusal.get().create(level);
		loaded.load(saved);
		helper.assertTrue(loaded.getBurrowStage() == com.vincenthuto.hemomancy.common.entity.boss.endgame.VesperBurrowRules.Stage.RECOVERY,
				"a reload never resumes an unseen hunt; it surfaces into recovery");
		helper.assertTrue(!loaded.isInvisible() && !loaded.isSubmerged() && !loaded.isNoAi(),
				"the reloaded mount is visible, hittable and never left without AI");
		helper.succeed();
	}

	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 80,
			batch = "vesperOrdealRecovery")
	public static void reloadMidWoundKeepsProgress(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(8, 3, 8));
		ServerPlayer drainer = new ServerPlayer(level.getServer(), level,
				new GameProfile(UUID.randomUUID(), "vesper-drainer"), ClientInformation.createDefault());
		try {
			VesperTheCrownedRefusalEntity boss = EntityInit.vesper_crowned_refusal.get().create(level);
			boss.moveTo(center.getX(), center.getY(), center.getZ());
			level.addFreshEntity(boss);
			call(boss, "exposeAnchor", new Class<?>[] { int.class }, 1);
			boss.drainWound(drainer, 30.0F);
			helper.assertTrue(Math.abs(boss.getWoundDrained() - 30.0F) < 0.01F, "the drain must register");
			net.minecraft.nbt.CompoundTag saved = boss.saveWithoutId(new net.minecraft.nbt.CompoundTag());
			boss.discard();
			VesperTheCrownedRefusalEntity loaded = EntityInit.vesper_crowned_refusal.get().create(level);
			loaded.load(saved);
			helper.assertTrue(loaded.getActiveAnchor() == 1, "the neck wound stays open across a reload");
			helper.assertTrue(Math.abs(loaded.getWoundDrained() - 30.0F) < 0.01F, "drain progress survives a reload");
			helper.assertTrue(!loaded.isNoAi(), "an open wound never persists NoAI");
			helper.succeed();
		} finally {
			drainer.discard();
		}
	}

	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 80,
			batch = "vesperOrdealRecovery")
	public static void encounterCleanupUnspoolsPuppetsInsteadOfPoppingThem(GameTestHelper helper) {
		var level = helper.getLevel();
		BlockPos center = helper.absolutePos(new BlockPos(8, 3, 8));
		VesperTheCrownedRefusalEntity boss = EntityInit.vesper_crowned_refusal.get().create(level);
		boss.moveTo(center.getX(), center.getY(), center.getZ());
		level.addFreshEntity(boss);
		net.minecraft.world.entity.Mob puppet = EntityInit.gorebound_hulk.get().create(level);
		puppet.moveTo(center.getX() + 3, center.getY(), center.getZ());
		puppet.addTag("HemomancyVesperPuppet");
		level.addFreshEntity(puppet);
		Class<?> actions;
		try {
			actions = Class.forName("com.vincenthuto.hemomancy.common.entity.boss.endgame.EndgameBossActions");
		} catch (ClassNotFoundException missing) {
			throw new IllegalStateException(missing);
		}
		callStatic(actions, "clearVesperPuppets", new Class<?>[] { net.minecraft.world.entity.Mob.class }, boss);
		helper.assertTrue(com.vincenthuto.hemomancy.common.entity.summon.puppeteer.PuppetStrings.isUnspooling(puppet),
				"phase-end cleanup hauls puppets away on their strings");
		helper.succeed();
	}

	/**
	 * 07 T4 (CR-22): the Vesper victory as its owner lives it, in the Chamber of Will the test grid loads. A D7 Silence
	 * whose own Bloom is severed open enters the ordeal and is taken to the arena, where the Crowned Refusal stands; the
	 * Evening Star that follows is beaten (its absorption's end is {@code completeVictory}, called here as
	 * {@code completeBloodAbsorption} calls it). The owner gains the victory's 180 experience, the Bloom is sealed,
	 * {@code vesper_defeated} is earned, the first victory's Memory lands in the inventory, and the owner is home.
	 */
	@GameTest(templateNamespace = "minecraft", template = "bastion/mobs/empty", timeoutTicks = 200,
			batch = "vesper_victory_chamber")
	public static void vesperVictoryGivesItsExperienceSealsTheBloomAndBringsTheOwnerHome(GameTestHelper helper) {
		var level = helper.getLevel();
		var chamber = com.vincenthuto.hemomancy.gametest.ChamberFixtures.require(helper);
		var owner = com.vincenthuto.hemomancy.gametest.CapturedPlayer.create(helper).online();
		ServerPlayer player = owner.player;
		BlockPos home = helper.absolutePos(new BlockPos(4, 2, 4));
		player.moveTo(home.getX() + 0.5D, home.getY(), home.getZ() + 0.5D, 0.0F, 0.0F);
		var degree = com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess.getInitiatoryDegree(player);
		degree.setDegreeNumber(7);
		degree.setArchonPath(com.vincenthuto.hemomancy.common.capability.player.harbinger.degree.EnumArchonPath.SILENT_PENDING);
		var blooms = com.vincenthuto.hemomancy.common.rite.harbinger.QliphothBloomSavedData.get(level.getServer().overworld());
		var bloom = new com.vincenthuto.hemomancy.common.rite.harbinger.QliphothBloomSavedData.BloomEntry(player.getUUID(),
				helper.absolutePos(new BlockPos(8, 2, 8)), level.dimension().location().toString(), 3, level.getGameTime());
		blooms.addBloom(bloom);
		helper.assertTrue(blooms.severBloom(bloom), "the owner's Bloom is severed open");
		com.vincenthuto.hemomancy.gametest.playthrough.PlaythroughCleanup.onEnd(helper, () -> {
			VesperOrdealManager.abandonAttempt(player);
			if (player.level() == chamber) ChamberOfWillManager.get(level.getServer()).exitChamber(player);
			blooms.removeBloomInChunk(bloom.center(), bloom.dimension());
			owner.close();
		});
		helper.assertTrue(VesperOrdealManager.enter(player, bloom), "the open wound takes its owner to the ordeal");
		helper.assertTrue(player.level() == chamber && VesperOrdealManager.isActive(player), "the owner stands in the arena");
		int experience = player.totalExperience;
		BlockPos arena = VesperOrdealManager.arenaCenter(player);
		VesperTheCrownedRefusalEntity[] crowned = new VesperTheCrownedRefusalEntity[1];
		helper.startSequence()
				// The arena's chunk shows its entities a few ticks after the owner arrives.
				.thenWaitUntil(() -> {
					crowned[0] = VesperOrdealManager.findOwnedVesper(chamber, player, arena) instanceof VesperTheCrownedRefusalEntity found
							? found : null;
					helper.assertTrue(crowned[0] != null, "the Crowned Refusal stands in the arena");
				})
				.thenExecute(() -> {
					VesperTheEveningStarEntity evening = EntityInit.vesper_evening_star.get().create(chamber);
					VesperOrdealManager.copyOrdeal(crowned[0], evening);
					evening.moveTo(crowned[0].getX(), crowned[0].getY(), crowned[0].getZ());
					chamber.addFreshEntity(evening);
					crowned[0].discard();
					VesperOrdealManager.completeVictory(evening);
					evening.discard();

					helper.assertTrue(player.level() == level && player.blockPosition().closerThan(home, 2.0D),
							"the victory brings the owner home, at " + player.blockPosition());
					helper.assertTrue(player.totalExperience == experience + VesperOrdealManager.VICTORY_XP,
							"the victory gives its " + VesperOrdealManager.VICTORY_XP + " experience: "
									+ (player.totalExperience - experience));
					helper.assertTrue(blooms.getState(bloom) == com.vincenthuto.hemomancy.common.rite.harbinger.SeveredQliphothState.SEALED,
							"the Bloom is sealed");
					helper.assertTrue(com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter.hasAdvancement(player,
							com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter.ADV_VESPER_DEFEATED), "vesper_defeated is earned");
					helper.assertTrue(!VesperOrdealManager.isActive(player), "the ordeal is over");
					helper.assertTrue(player.getInventory().countItem(com.vincenthuto.hemomancy.common.init.ItemInit.memory_of_vesper.get()) == 1,
							"the first victory's Memory of Vesper lands in the inventory");
				})
				.thenSucceed();
	}

	private static void call(Object target, String name, Class<?>[] types, Object... args) {
		try {
			var method = target.getClass().getDeclaredMethod(name, types);
			method.setAccessible(true);
			method.invoke(target, args);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(name, exception);
		}
	}

	private static void callStatic(Class<?> owner, String name, Class<?>[] types, Object... args) {
		try {
			var method = owner.getDeclaredMethod(name, types);
			method.setAccessible(true);
			method.invoke(null, args);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException(name, exception);
		}
	}
}
