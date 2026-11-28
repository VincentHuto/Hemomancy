package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicSlabEntity;
import com.vincenthuto.hemomancy.common.entity.manipulation.HematicTideEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodCloudCarrierEntity;
import com.vincenthuto.hemomancy.common.entity.projectile.CloudEntityBlood;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.animus.AnimusMassRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.AvatarManifestationManager;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingHeaveRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingHeaves;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingSculpting;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondenseRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodCloudCondensers;
import com.vincenthuto.hemomancy.common.manipulation.animus.BloodBindingManip;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteEvents;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicRiposteRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicSlabs;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideGathers;
import com.vincenthuto.hemomancy.common.manipulation.animus.HematicTideRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.SummonAvatarManip;
import com.vincenthuto.hemomancy.common.manipulation.moveset.GuardService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MoveService;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetTuning;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.verb.strand.StrandService;
import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.common.capability.player.shared.skill.SkillPointHelper;
import com.vincenthuto.hemomancy.common.damage.SchoolCombatState;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntConsumer;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3: Animus. The Hematic Tide (a family of one: gathered on the hold, rolled on release), the
 * Hematic Slab (Animus's school guard, raised at the floor the guard is aimed at), Blood Binding's heave (the accent
 * that reels every bound body to the caster's feet), the Blood Cloud family's condensing hold, the Riposte's parry
 * laying Sanguine Pressure, and the Avatar's R cast. Each move wakes only when its memory is known, pays through its
 * owner, does nothing or less on short blood, and does what its design says. Driven a tick at a time through the
 * Staff's weapon-grip hold; a caster's moveset work ({@code MovesetTicks}) through {@code MoveService.tick}. Bodies are
 * still husks, moved only by what the moves do to them.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class AnimusMovesetGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;
	/** The Warden's random for the binding's slip roll, seeded so the roll lands. */
	private static final long BOSS_SEED = 7L;

	private AnimusMovesetGameTests() {
	}

	// ── Fixtures ──

	/** The caster stands at the room's west end, x 2.5, z 7.5, looking level along +x. */
	private static Vec3 standWest(GameTestHelper helper, ServerPlayer player) {
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		aim(player, stand, stand.add(10.0D, player.getEyeHeight(), 0.0D));
		return stand;
	}

	/** A still husk on the floor at relative ({@code x}, {@code z}) with {@code health} to lose. */
	private static Husk husk(GameTestHelper helper, double x, double z, double health) {
		Vec3 at = feet(helper, x, z);
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		husk.setHealth((float) health);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static int pressure(LivingEntity body) {
		return SchoolStates.levels(body, SchoolState.PRESSURE);
	}

	/**
	 * Puts {@code levels} of Sanguine Pressure on {@code body} at once. {@code SchoolStates.apply} builds Pressure one level
	 * a hit whatever level count it is given, so the level is laid once and then set.
	 */
	private static void pressurise(ServerPlayer player, LivingEntity body, int levels) {
		SchoolStates.apply(player, body, SchoolState.PRESSURE, 200);
		SchoolStates.setLevels(body, SchoolState.PRESSURE, levels);
	}

	/** {@code base} through {@code owner}'s cost ledger with Temper carried, as a pulse is charged. */
	private static double price(ServerPlayer player, BloodManipulation owner, double base) {
		return base * ManipulationCostLedger.collect(player, owner, 1.0D, null).totalMultiplier();
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 0.05D;
	}

	/** Health {@code body} has lost from its maximum. */
	private static float lost(LivingEntity body) {
		return body.getMaxHealth() - body.getHealth();
	}

	private static float mastery(ServerPlayer player) {
		return (float) SkillPointHelper.getCrimsonMasteryMultiplier(player);
	}


	/** Ticks of Sanguine Pressure {@code body} has left. */
	private static long pressureTicks(GameTestHelper helper, LivingEntity body) {
		SchoolCombatState.Entry entry = SchoolStates.data(body).get(SchoolState.PRESSURE);
		return entry == null ? 0L : entry.expires - helper.getLevel().getGameTime();
	}

	/**
	 * A second player in the level's entity storage (so a sweep finds it), survival and past its spawn protection; the
	 * test removes it with {@link #dropSecond}.
	 */
	private static ServerPlayer second(GameTestHelper helper, Vec3 feet) {
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "animus_second"), false);
		ServerPlayer other = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(),
				cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		new ServerGamePacketListenerImpl(helper.getLevel().getServer(), connection, other, cookie) {
			@Override
			public void send(net.minecraft.network.protocol.Packet<?> packet) {
			}
		};
		other.setGameMode(GameType.SURVIVAL);
		other.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
		helper.getLevel().addNewPlayer(other);
		CapturedPlayer.endSpawnProtection(other);
		return other;
	}

	/** Turns PvP on (server-wide: the test keeps its own batch) and returns what it was, for the test to put back. */
	private static boolean pvpOn(GameTestHelper helper) {
		boolean was = helper.getLevel().getServer().isPvpAllowed();
		helper.getLevel().getServer().setPvpAllowed(true);
		return was;
	}

	private static void dropSecond(ServerPlayer other) {
		other.serverLevel().removePlayerImmediately(other, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
	}

	/** A still Warden (a boss by the entity tag), standing at relative ({@code x}, {@code z}). */
	private static Warden boss(GameTestHelper helper, double x, double z) {
		Vec3 at = feet(helper, x, z);
		Warden warden = EntityType.WARDEN.create(helper.getLevel());
		warden.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		warden.setNoAi(true);
		helper.getLevel().addFreshEntity(warden);
		return warden;
	}

	/** The caster's own crest, anywhere near the room. */
	private static HematicTideEntity crest(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(HematicTideEntity.class, new AABB(at(helper, 10, 0, 7)).inflate(40.0D),
				crest -> player.getUUID().equals(crest.owner())).stream().findFirst().orElse(null);
	}

	/**
	 * Runs {@code step} once a tick with its index from 0 for {@code ticks} ticks, then {@code after} on the next and
	 * succeeds; the captured player is closed either way.
	 */
	private static void script(GameTestHelper helper, CapturedPlayer captured, int ticks, IntConsumer step, Runnable after) {
		int[] tick = {0};
		helper.onEachTick(() -> {
			int now = tick[0]++;
			if (now < ticks) step.accept(now);
		});
		helper.runAtTickTime(ticks + 1, () -> {
			try {
				after.run();
			} finally {
				captured.close();
			}
			helper.succeed();
		});
	}

	/** The tide carried, active and selected, plain blood's whip known beside it. */
	private static void prepareTide(ServerPlayer player, double blood) {
		prepare(player, blood, "hematic_tide", "hematic_tide", "blood_lash");
		holdStaff(player);
	}

	/** Holds the tide's heavy for {@code hold} ticks from tick 0 and lets go on tick {@code hold}. */
	private static void gatherAndRoll(ServerPlayer player, int now, int hold) {
		if (now == 0) pressStaff(player);
		if (now < hold) heavy(player);
		if (now == hold) release(player);
	}

	// ── The Hematic Tide ──

	/** Unknown, the active tide answers nothing and the heavy is plain blood's whip; known, the hold gathers a crest. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void tideWakesOnlyWhenKnown(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareTide(player, BLOOD);
			standWest(helper, player);
			BloodManipulation tide = ManipulationInit.hematic_tide.get();
			HemoCapabilityAccess.getKnownManipulations(player).getKnownManips().remove(tide);
			helper.assertTrue(Moveset.held(player, MovesetSlot.HEAVY).map(SculptingDispatcher.Selected::manipulation)
					.filter(ManipulationInit.blood_lash.get()::equals).isPresent(), "an unknown tide still answers the heavy");
			learn(player, "hematic_tide");
			helper.assertTrue(Moveset.held(player, MovesetSlot.HEAVY).map(SculptingDispatcher.Selected::manipulation)
					.filter(tide::equals).isPresent(), "the known tide does not answer the heavy");
			pressStaff(player);
			heavy(player);
			helper.assertTrue("hematic_tide".equals(sessionOf(player)), "the hold did not open the tide: " + sessionOf(player));
			helper.assertTrue(HematicTideGathers.gathering(player), "the first paid pulse raised no crest");
			release(player);
		}
		helper.succeed();
	}

	/**
	 * 40 mL raise the crest, then 20 mL a pulse to the full crest (120 mL in all), then 8 mL a pulse to keep it, each
	 * through Hematic Tide: stage 2 at twenty ticks, stage 3 at forty, and eighty ticks of paid gathering credit the
	 * tide one use of mastery.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void tidePaysEachGatherPulseThroughItsOwner(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		BloodManipulation tide = ManipulationInit.hematic_tide.get();
		double xp = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(tide).getXp();
		int level = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(tide).getCurrentLevel();
		double[] expected = {BLOOD};
		int[] stages = new int[3];
		script(helper, captured, 82, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
			if (now % HematicTideRules.CADENCE == 0) {
				expected[0] -= price(player, tide, HematicTideRules.price(now / HematicTideRules.CADENCE));
				helper.assertTrue(Math.abs(blood(player) - expected[0]) < 0.5D,
						"tick " + now + ": paid " + (BLOOD - blood(player)) + ", expected " + (BLOOD - expected[0]));
			}
			if (now == 40) {
				helper.assertTrue(Math.abs(BLOOD - blood(player) - price(player, tide, HematicTideRules.fullCrestPrice())) < 0.5D,
						"the full crest cost " + (BLOOD - blood(player)) + ", not 120 mL");
			}
			if (now == 10) stages[0] = HematicTideGathers.stage(player);
			if (now == 20) stages[1] = HematicTideGathers.stage(player);
			if (now == 40) stages[2] = HematicTideGathers.stage(player);
		}, () -> {
			helper.assertTrue(stages[0] == 1 && stages[1] == 2 && stages[2] == 3,
					"the gather's stages at 10, 20 and 40 ticks read " + java.util.Arrays.toString(stages));
			ManipLevel mastery = HemoCapabilityAccess.getKnownManipulations(player).getManipLevel(tide);
			helper.assertTrue(mastery.getXp() > xp || mastery.getCurrentLevel() > level,
					"eighty ticks of paid gathering credited the tide no mastery: " + xp + " -> " + mastery.getXp());
			release(player);
		});
	}

	/** A release starts the entry's own 60-tick cooldown; a hold during it does nothing, and once it ends a hold gathers. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void tideCooldownIsTheEntrys(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		BloodManipulation tide = ManipulationInit.hematic_tide.get();
		long[] left = {-1L};
		// The roll's cooldown, read at the release: 60 ticks, shortened by the memory's mastery level.
		int cooling = (int) cooldownOf(player, tide);
		script(helper, captured, cooling + 10, now -> {
			if (now <= 1) gatherAndRoll(player, now, 1);
			if (now == 1) left[0] = tide.getRemainingCooldownTicks(player);
			if (now == 2) pressStaff(player);
			if (now >= 2 && now < cooling) heavy(player);
			if (now == cooling - 1) {
				helper.assertTrue(!HematicTideGathers.gathering(player), "a hold on cooldown gathered a crest");
				helper.assertTrue(!"hematic_tide".equals(sessionOf(player)), "a hold on cooldown opened the tide");
				helper.assertTrue(tide.isOnCooldown(player), "the tide's cooldown ran out early");
				release(player);
			}
			if (now == cooling + 2) pressStaff(player);
			if (now >= cooling + 2) heavy(player);
		}, () -> {
			helper.assertTrue(left[0] == cooldownOf(player, tide),
					"the roll started " + left[0] + " ticks of cooldown, not the entry's " + cooldownOf(player, tide));
			helper.assertTrue(tide.getCooldownTicks() == 60, "the tide's entry cooldown is " + tide.getCooldownTicks() + ", not 60");
			helper.assertTrue(HematicTideGathers.gathering(player), "a hold after the cooldown gathered no crest");
			release(player);
		});
	}

	/** A husk in the path takes the stage's hit and one level of Sanguine Pressure. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void tideHitsAndLaysPressure(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 6.5D, 7.5D, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		script(helper, captured, 30, now -> gatherAndRoll(player, now, 1), () -> {
			helper.assertTrue(landed(player, husk, "hematic_tide", lost(husk), HematicTideRules.contact(1)),
					"a stage-1 crest dealt " + lost(husk) + ", not " + HematicTideRules.contact(1) + " x mastery");
			helper.assertTrue(pressure(husk) == 1, "the crest laid " + pressure(husk) + " Pressure levels, not one");
		});
	}

	/** A body under no Pressure rides four blocks and is shed while the crest rolls on. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void tideShedsAFreshBodyAfterFourBlocks(GameTestHelper helper) {
		clear(helper);
		husk(helper, 5.0D, 7.5D, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		double[] pickedUp = {-1.0D};
		double[] shed = {-1.0D};
		script(helper, captured, 40, now -> {
			gatherAndRoll(player, now, 1);
			HematicTideEntity crest = crest(helper, player);
			if (crest == null || crest.phase() != HematicTideEntity.Phase.ROLL) return;
			if (pickedUp[0] < 0.0D && crest.carried() == 1) pickedUp[0] = crest.travelled();
			if (pickedUp[0] >= 0.0D && shed[0] < 0.0D && crest.carried() == 0) shed[0] = crest.travelled();
		}, () -> {
			helper.assertTrue(pickedUp[0] >= 0.0D, "the crest never carried the husk");
			helper.assertTrue(shed[0] >= 0.0D, "the husk was not shed while the crest still rolled");
			double ridden = shed[0] - pickedUp[0];
			helper.assertTrue(ridden >= HematicTideRules.BASE_CARRY - 0.7D && ridden <= HematicTideRules.BASE_CARRY + 0.7D,
					"a fresh husk rode " + ridden + " blocks, not four");
		});
	}

	/** A body already at three levels of Pressure rides the whole roll. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void tideCarriesAPressuredBodyTheWholeWay(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 5.0D, 7.5D, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		pressurise(player, husk, 3);
		helper.assertTrue(pressure(husk) == 3, "the husk was not put under three levels: " + pressure(husk));
		boolean[] carried = {false};
		boolean[] dropped = {false};
		script(helper, captured, 40, now -> {
			gatherAndRoll(player, now, 1);
			HematicTideEntity crest = crest(helper, player);
			if (crest == null || crest.phase() != HematicTideEntity.Phase.ROLL) return;
			if (crest.carried() == 1) carried[0] = true;
			else if (carried[0]) dropped[0] = true;
		}, () -> {
			helper.assertTrue(carried[0], "the crest never carried the pressured husk");
			helper.assertTrue(!dropped[0], "the pressured husk was shed before the crest broke");
		});
	}

	/**
	 * A full crest meets a body over a hundred health, a boss and a player: none is carried. The heavy body is held
	 * staggered 10 ticks and the boss 5 (no motion of their own), then each is thrown at the stage's strength; the
	 * player is not held, only thrown.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 120, batch = "animus_tide_player")
	public static void tideNeverCarriesABossOrAPlayer(GameTestHelper helper) {
		clear(helper);
		Husk heavyHusk = husk(helper, 6.0D, 7.5D, 150.0D);
		Warden warden = boss(helper, 6.0D, 5.0D);
		ServerPlayer other = second(helper, feet(helper, 6.0D, 10.0D));
		boolean pvp = pvpOn(helper);
		List<LivingEntity> bodies = List.of(heavyHusk, warden, other);
		List<Vec3> stood = bodies.stream().map(LivingEntity::position).toList();
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		boolean[] carried = {false};
		int[] struck = {-1, -1, -1};
		int[] thrown = {-1, -1, -1};
		boolean[] heldStill = {true, true};
		double throwX = HematicTideRules.throwStrength(3);
		script(helper, captured, 80, now -> {
				gatherAndRoll(player, now, HematicTideRules.STAGE_THREE_PULSES * HematicTideRules.CADENCE - 9);
				HematicTideEntity crest = crest(helper, player);
				if (crest != null && crest.carried() > 0) carried[0] = true;
				for (int i = 0; i < bodies.size(); i++) {
					LivingEntity body = bodies.get(i);
					if (struck[i] < 0 && lost(body) > 0.0F) struck[i] = now;
					if (struck[i] < 0 || thrown[i] >= 0) continue;
					if (Math.abs(body.getDeltaMovement().x - throwX) < 1.0E-3D) thrown[i] = now;
					else if (i < 2 && body.getDeltaMovement().horizontalDistance() > 1.0E-6D) heldStill[i] = false;
				}
			}, () -> {
				try {
					helper.assertTrue(!carried[0], "the crest carried a body it may not move");
					for (int i = 0; i < bodies.size(); i++) {
						LivingEntity body = bodies.get(i);
						helper.assertTrue(struck[i] >= 0, "the full crest never struck body " + i);
						helper.assertTrue(landed(player, body, "hematic_tide", lost(body), HematicTideRules.contact(3)), "body " + i + " took " + lost(body)
								+ ", not the full crest's " + HematicTideRules.contact(3) + " x mastery");
						helper.assertTrue(body.position().distanceTo(stood.get(i)) < 0.5D, "body " + i + " was carried off");
						helper.assertTrue(thrown[i] >= 0, "body " + i + " was never thrown");
					}
					helper.assertTrue(heldStill[0] && thrown[0] - struck[0] == AnimusMassRules.holdTicks(false),
							"the heavy body was held " + (thrown[0] - struck[0]) + " ticks, not " + AnimusMassRules.holdTicks(false));
					helper.assertTrue(heldStill[1] && thrown[1] - struck[1] == AnimusMassRules.holdTicks(true),
							"the boss was held " + (thrown[1] - struck[1]) + " ticks, not " + AnimusMassRules.holdTicks(true));
					helper.assertTrue(thrown[2] == struck[2], "the player was held " + (thrown[2] - struck[2]) + " ticks before it was thrown");
				} finally {
					warden.discard();
					dropSecond(other);
					helper.getLevel().getServer().setPvpAllowed(pvp);
				}
			});
	}

	/** A pressured body carried into a face two high takes the slam as the crest breaks on it. */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void tideSlamsAtAWall(GameTestHelper helper) {
		clear(helper);
		for (int z = 3; z <= 12; z++) {
			for (int y = 1; y <= 2; y++) helper.getLevel().setBlock(at(helper, 14, y, z), Blocks.STONE.defaultBlockState(), 2);
		}
		Husk husk = husk(helper, 5.0D, 7.5D, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		pressurise(player, husk, 3);
		float[] beforeBreak = {-1.0F};
		HematicTideEntity.Broke[] broke = {HematicTideEntity.Broke.NONE};
		int hold = HematicTideRules.STAGE_TWO_PULSES * HematicTideRules.CADENCE - 9;
		script(helper, captured, 70, now -> {
			gatherAndRoll(player, now, hold);
			HematicTideEntity crest = crest(helper, player);
			if (crest == null) return;
			if (crest.phase() == HematicTideEntity.Phase.ROLL) beforeBreak[0] = husk.getHealth();
			if (crest.phase() == HematicTideEntity.Phase.BREAK) broke[0] = crest.broke();
		}, () -> {
			helper.assertTrue(broke[0] == HematicTideEntity.Broke.FACE, "the crest did not break on the wall: " + broke[0]);
			helper.assertTrue(beforeBreak[0] > 0.0F && landed(player, husk, "hematic_tide", beforeBreak[0] - husk.getHealth(), HematicTideRules.SLAM_MULTIPLIER),
					"the carried husk's slam took " + beforeBreak[0] + " -> " + husk.getHealth() + ", not "
							+ HematicTideRules.SLAM_MULTIPLIER + " x mastery");
			helper.assertTrue(landed(player, husk, "hematic_tide", lost(husk), HematicTideRules.contact(2) + HematicTideRules.SLAM_MULTIPLIER),
					"the husk lost " + lost(husk) + " to the crest, not its stage-2 contact and the slam");
		});
	}

	/** Blood for two pulses only: the third goes unpaid, the crest stops at stage 1, and the release rolls it. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void tideDryRollsWhatWasPaid(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		standWest(helper, player);
		BloodManipulation tide = ManipulationInit.hematic_tide.get();
		double enough = price(player, tide, HematicTideRules.FIRST_PRICE) + price(player, tide, HematicTideRules.GROW_PRICE) + 2.0D;
		HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(enough);
		int[] stage = {0};
		script(helper, captured, 40, now -> {
			gatherAndRoll(player, now, 31);
			HematicTideEntity crest = crest(helper, player);
			if (now == 32 && crest != null) stage[0] = crest.phase() == HematicTideEntity.Phase.ROLL ? crest.stage() : -1;
		}, () -> helper.assertTrue(stage[0] == 1, "the dry gather did not roll its last paid stage: " + stage[0]));
	}

	/** Too little blood for the first pulse: nothing gathers, the release rolls nothing and says so. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void tideUnpaidReleaseDoesNothing(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareTide(player, 10.0D);
		standWest(helper, player);
		script(helper, captured, 8, now -> gatherAndRoll(player, now, 5), () -> {
			helper.assertTrue(crest(helper, player) == null, "an unpaid gather left a crest");
			helper.assertTrue(captured.said().contains("Too little blood"), "the thin gather was not said: " + captured.said());
			helper.assertTrue(blood(player) == 10.0D, "an unpaid gather took blood");
		});
	}

	/** Rolls a stage-1 crest from the west end along +x and returns why and how far it broke, read on the break tick. */
	private static void rollToBreak(GameTestHelper helper, CapturedPlayer captured, Vec3 stand,
			java.util.function.BiConsumer<HematicTideEntity.Broke, Double> after) {
		ServerPlayer player = captured.player;
		prepareTide(player, BLOOD);
		aim(player, stand, stand.add(10.0D, player.getEyeHeight(), 0.0D));
		HematicTideEntity.Broke[] broke = {HematicTideEntity.Broke.NONE};
		double[] at = {-1.0D};
		script(helper, captured, 30, now -> {
			gatherAndRoll(player, now, 1);
			HematicTideEntity crest = crest(helper, player);
			if (crest != null && crest.phase() == HematicTideEntity.Phase.BREAK && broke[0] == HematicTideEntity.Broke.NONE) {
				broke[0] = crest.broke();
				at[0] = crest.getX();
			}
		}, () -> after.accept(broke[0], at[0]));
	}

	/** A crest that rolls onto water breaks there, short of its travel. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void tideBreaksOnWater(GameTestHelper helper) {
		clear(helper);
		for (int z = 5; z <= 10; z++) helper.getLevel().setBlock(at(helper, 8, 1, z), Blocks.WATER.defaultBlockState(), 2);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		rollToBreak(helper, captured, stand, (broke, x) -> {
			helper.assertTrue(broke == HematicTideEntity.Broke.LIQUID, "the crest did not break on the water: " + broke);
			helper.assertTrue(x < at(helper, 9, 0, 0).getX(), "the crest rolled past the water to x " + x);
		});
	}

	/** A crest that rolls off a five-block drop breaks over the edge; it falls a drop of four or less. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void tideBreaksPastAFourBlockDrop(GameTestHelper helper) {
		clear(helper);
		// A platform five high over x 0..8: the caster stands on it, and past x 8 the floor is five blocks down.
		for (int x = 0; x <= 8; x++) {
			for (int z = 0; z <= 14; z++) {
				for (int y = 1; y <= 5; y++) helper.getLevel().setBlock(at(helper, x, y, z), Blocks.STONE.defaultBlockState(), 2);
			}
		}
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		Vec3 stand = feet(helper, 2.5D, 7.5D).add(0.0D, 5.0D, 0.0D);
		rollToBreak(helper, captured, stand, (broke, x) -> {
			helper.assertTrue(broke == HematicTideEntity.Broke.DROP, "the crest did not break over the five-block drop: " + broke);
			helper.assertTrue(x < at(helper, 9, 0, 0).getX(), "the crest went over the edge to x " + x);
		});
	}

	/** The same crest falls a four-block drop and rolls on. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void tideFallsAFourBlockDrop(GameTestHelper helper) {
		clear(helper);
		for (int x = 0; x <= 8; x++) {
			for (int z = 0; z <= 14; z++) {
				for (int y = 1; y <= 4; y++) helper.getLevel().setBlock(at(helper, x, y, z), Blocks.STONE.defaultBlockState(), 2);
			}
		}
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		Vec3 stand = feet(helper, 2.5D, 7.5D).add(0.0D, 4.0D, 0.0D);
		rollToBreak(helper, captured, stand, (broke, x) -> {
			helper.assertTrue(broke == HematicTideEntity.Broke.END, "a crest falling four blocks broke: " + broke);
			helper.assertTrue(x > at(helper, 10, 0, 0).getX(), "the crest stopped at x " + x + " after its fall");
		});
	}

	// ── The Hematic Slab ──

	/** Blood Shot active (an Animus family), the slab and Riposte known, the floor ahead at z 9. */
	private static Vec3 prepareSlab(GameTestHelper helper, ServerPlayer player, double blood) {
		prepare(player, blood, "blood_shot", "blood_shot", "blood_lash", "hematic_riposte");
		learn(player, "hematic_slab");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		aim(player, stand, Vec3.atCenterOf(at(helper, 10, 0, 9)).add(0.0D, 0.5D, 0.0D));
		return stand;
	}

	/** Raises the slab with the first held guard tick; returns it. */
	private static HematicSlabEntity raiseSlab(GameTestHelper helper, ServerPlayer player) {
		raiseGuard(player);
		heavy(player);
		Optional<HematicSlabEntity> slab = HematicSlabs.standing(player);
		helper.assertTrue(slab.isPresent(), "the guard aimed at the floor raised no slab: " + sessionOf(player));
		return slab.get();
	}

	private static void lowerGuard(ServerPlayer player) {
		release(player);
		player.setShiftKeyDown(false);
	}

	/** An arrow from a skeleton meeting the slab: stopped, the caster unhurt, six mL a point paid. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabRaisesOnGroundAndStopsAnArrow(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			HematicSlabEntity slab = raiseSlab(helper, player);
			double raised = price(player, ManipulationInit.hematic_slab.get(), HematicSlabRules.RAISE_PRICE);
			helper.assertTrue(Math.abs(BLOOD - blood(player) - raised) < 1.0E-6D,
					"the raise cost " + (BLOOD - blood(player)) + ", not " + raised);
			helper.assertTrue("hematic_slab".equals(sessionOf(player)), "the slab is not the guard's session");
			helper.assertTrue(!GuardService.hasSession(player), "the plain block stood in while the slab stood");
			double before = blood(player);
			float health = player.getHealth();
			var skeleton = EntityType.SKELETON.create(helper.getLevel());
			skeleton.setPos(slab.position().add(0.0D, 0.0D, -4.0D));
			skeleton.setNoAi(true);
			helper.getLevel().addFreshEntity(skeleton);
			Arrow arrow = EntityType.ARROW.create(helper.getLevel());
			arrow.setOwner(skeleton);
			arrow.setPos(slab.position().add(0.0D, 1.0D, -1.0D));
			arrow.setDeltaMovement(0.0D, 0.0D, 1.5D);
			arrow.setBaseDamage(2.0D);
			ProjectileImpactEvent impact = new ProjectileImpactEvent(arrow, new EntityHitResult(slab));
			HematicSlabs.onProjectileImpact(impact);
			double points = HematicSlabRules.points(Math.ceil(1.5D * 2.0D), true);
			helper.assertTrue(impact.isCanceled() && arrow.isRemoved(), "the slab did not stop the arrow");
			helper.assertTrue(Math.abs(before - blood(player) - HematicSlabRules.strikePrice(points)) < 1.0E-6D,
					"the struck slab cost " + (before - blood(player)) + ", not six a point");
			helper.assertTrue(near(slab.pool(), HematicSlabRules.POOL - points), "the pool did not fall by the strike: " + slab.pool());
			helper.assertTrue(player.getHealth() == health, "the caster was hurt behind the slab");
			skeleton.discard();
			lowerGuard(player);
		}
		helper.succeed();
	}

	/**
	 * Raised on the very tick another Sculpting pulsed (the shot's hold, let go), the slab is up at once (BM-86): its
	 * raise is the guard's opening and waits out no other move's cadence.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabRisesAtOnceAfterAnotherSculptingsPulse(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			pressStaff(player);
			heavy(player);
			helper.assertTrue("blood_shot".equals(sessionOf(player)), "the shot's hold ran no pulse: " + sessionOf(player));
			release(player);
			raiseSlab(helper, player);
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** The slab answers the guard under an Animus family; under a Flammeus family it does not. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabAnswersOnlyUnderAnAnimusFamily(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			holdStaff(player);
			BloodManipulation slab = ManipulationInit.hematic_slab.get();
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(SculptingDispatcher.Selected::manipulation)
					.filter(slab::equals).isPresent(), "the slab does not answer the guard under Blood Shot");
			prepare(player, BLOOD, "crimson_flame_conjuration", "crimson_flame_conjuration", "blood_lash");
			learn(player, "hematic_slab");
			holdStaff(player);
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(SculptingDispatcher.Selected::manipulation)
					.filter(slab::equals).isEmpty(), "the slab answers the guard under a Flammeus family");
			prepare(player, BLOOD, null, "blood_lash");
			learn(player, "hematic_slab");
			holdStaff(player);
			helper.assertTrue(Moveset.held(player, MovesetSlot.GUARD).map(SculptingDispatcher.Selected::manipulation)
					.filter(slab::equals).isEmpty(), "the slab answers the guard with nothing active");
		}
		helper.succeed();
	}

	/** The slab known, the guard aimed at a zombie: the plain block stands in and its parry lands, laying Pressure. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void parryAnswersWhenTheGuardIsAimedAtACreature(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			Vec3 stand = prepareSlab(helper, player, BLOOD);
			Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
			zombie.setPos(stand.add(0.0D, 0.0D, -1.5D));
			zombie.setNoAi(true);
			helper.getLevel().addFreshEntity(zombie);
			aim(player, stand, zombie.getEyePosition());
			player.setYBodyRot(player.getYRot());
			raiseGuard(player);
			heavy(player);
			helper.assertTrue(HematicSlabs.standing(player).isEmpty(), "a guard aimed at a zombie raised the slab");
			helper.assertTrue(GuardService.hasSession(player), "the plain block did not stand in");
			helper.assertTrue(HematicRiposteEvents.isParrying(player), "the standing-in block opened no parry");
			LivingIncomingDamageEvent blow = new LivingIncomingDamageEvent(player,
					new DamageContainer(player.damageSources().mobAttack(zombie), 6.0F));
			NeoForge.EVENT_BUS.post(blow);
			helper.assertTrue(blow.isCanceled(), "the parry did not land");
			helper.assertTrue(pressure(zombie) == 1, "a parry under an Animus family laid no Pressure: " + pressure(zombie));
			zombie.discard();
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** The caster's own blow on the slab costs nothing and takes nothing off its pool. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabIgnoresItsOwnersBlows(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			HematicSlabEntity slab = raiseSlab(helper, player);
			double before = blood(player);
			helper.assertTrue(!slab.hurt(player.damageSources().playerAttack(player), 5.0F), "the caster's blow struck the slab");
			helper.assertTrue(blood(player) == before, "the caster's blow was charged");
			helper.assertTrue(near(slab.pool(), HematicSlabRules.POOL), "the caster's blow took from the pool");
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** Twenty points soaked: the slab bursts, the guard ends and the entry's cooldown starts. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabBurstsWhenItsPoolIsSpent(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			HematicSlabEntity slab = raiseSlab(helper, player);
			Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
			zombie.setPos(slab.position().add(0.0D, 0.0D, -1.0D));
			double before = blood(player);
			helper.assertTrue(slab.hurt(player.damageSources().mobAttack(zombie), (float) HematicSlabRules.POOL),
					"the zombie's blow did not strike the slab");
			helper.assertTrue(Math.abs(before - blood(player) - HematicSlabRules.maxSoakPrice()) < 1.0E-6D,
					"the spent pool cost " + (before - blood(player)));
			helper.assertTrue(slab.phase() == HematicSlabRules.Phase.BURST, "a spent slab did not burst: " + slab.phase());
			helper.assertTrue(HematicSlabs.standing(player).isEmpty() && !player.isUsingItem(), "the guard outlived the burst");
			long cooldown = ManipulationInit.hematic_slab.get().getRemainingCooldownTicks(player);
			helper.assertTrue(cooldown == cooldownOf(player, ManipulationInit.hematic_slab.get()),
					"the burst started " + cooldown + " ticks of cooldown, not the slab's own 40 as mastery shortens it");
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** A strike the caster cannot pay for bursts the slab and takes nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabBurstsWhenAHitCannotBePaid(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			HematicSlabEntity slab = raiseSlab(helper, player);
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(10.0D);
			Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
			slab.hurt(player.damageSources().mobAttack(zombie), 5.0F);
			helper.assertTrue(slab.phase() == HematicSlabRules.Phase.BURST, "an unpaid strike did not burst the slab");
			helper.assertTrue(blood(player) == 10.0D, "an unpaid strike took blood");
			helper.assertTrue(HematicSlabs.standing(player).isEmpty(), "the guard outlived the unpaid strike");
			helper.assertTrue(ManipulationInit.hematic_slab.get().getRemainingCooldownTicks(player)
					== cooldownOf(player, ManipulationInit.hematic_slab.get()), "the unpaid burst did not start the slab's cooldown");
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** Let go, the slab topples on the husk beyond it: a hit and a level of Pressure; the fall is one upkeep pulse. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void slabFallsOnReleaseAndLaysPressure(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareSlab(helper, player, BLOOD);
		HematicSlabEntity[] slab = {null};
		Husk[] husk = {null};
		double[] paid = {0.0D};
		double[] upkeep = {0.0D};
		Vec3[] knocked = {null};
		BloodManipulation owner = ManipulationInit.hematic_slab.get();
		int releaseAt = HematicSlabRules.CADENCE + 3;
		script(helper, captured, releaseAt + HematicSlabRules.FALL_TICKS + 4, now -> {
			if (now == 0) {
				slab[0] = raiseSlab(helper, player);
				Vec3 beyond = slab[0].position().add(slab[0].away().scale(1.0D));
				husk[0] = husk(helper, beyond.x - feet(helper, 0.0D, 0.0D).x, beyond.z - feet(helper, 0.0D, 0.0D).z, 60.0D);
			}
			if (now > 0 && now < releaseAt) {
				double before = blood(player);
				heavy(player);
				// The held slab's upkeep: one 4 mL pulse a cadence, nothing between.
				if (now == HematicSlabRules.CADENCE) upkeep[0] = before - blood(player);
				else helper.assertTrue(blood(player) == before, "the held slab paid " + (before - blood(player)) + " off its cadence at tick " + now);
			}
			if (now == releaseAt) {
				double before = blood(player);
				lowerGuard(player);
				paid[0] = before - blood(player);
				helper.assertTrue(slab[0].phase() == HematicSlabRules.Phase.FALL, "the released slab did not fall");
			}
			if (knocked[0] == null && husk[0] != null && lost(husk[0]) > 0.0F) knocked[0] = husk[0].getDeltaMovement();
		}, () -> {
			double pulse = price(player, owner, HematicSlabRules.UPKEEP_PRICE);
			helper.assertTrue(Math.abs(upkeep[0] - pulse) < 1.0E-6D, "the held slab's upkeep pulse cost " + upkeep[0] + ", not " + pulse);
			helper.assertTrue(Math.abs(paid[0] - pulse) < 1.0E-6D, "the fall cost " + paid[0] + ", not one upkeep pulse");
			helper.assertTrue(landed(player, husk[0], "hematic_slab", lost(husk[0]), HematicSlabRules.FALL_DAMAGE),
					"the falling slab dealt " + lost(husk[0]) + ", not " + HematicSlabRules.FALL_DAMAGE + " x mastery");
			helper.assertTrue(pressure(husk[0]) == 1, "the fall laid " + pressure(husk[0]) + " Pressure levels, not one");
			Vec3 flat = new Vec3(knocked[0].x, 0.0D, knocked[0].z);
			// Read on the tick the strip is struck, after the body's own tick has taken its 0.98 drag off the knock.
			helper.assertTrue(flat.dot(slab[0].away()) >= HematicSlabRules.FALL_KNOCKBACK * 0.98D - 0.005D,
					"the strip was not knocked " + HematicSlabRules.FALL_KNOCKBACK + " away from the caster: " + knocked[0]);
			helper.assertTrue(owner.getRemainingCooldownTicks(player) > 0L, "the fall started no cooldown");
		});
	}

	/** The caster's own shot passes through the slab: nothing paid, nothing soaked, the shot flies on. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void slabLetsTheCastersOwnShotThrough(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareSlab(helper, player, BLOOD);
			HematicSlabEntity slab = raiseSlab(helper, player);
			double before = blood(player);
			Arrow shot = EntityType.ARROW.create(helper.getLevel());
			shot.setOwner(player);
			shot.setDeltaMovement(0.0D, 0.0D, -1.5D);
			ProjectileImpactEvent impact = new ProjectileImpactEvent(shot, new EntityHitResult(slab));
			HematicSlabs.onProjectileImpact(impact);
			helper.assertTrue(impact.isCanceled() && !shot.isRemoved(), "the caster's own shot did not pass through");
			helper.assertTrue(blood(player) == before && near(slab.pool(), HematicSlabRules.POOL), "the caster's shot was soaked");
			lowerGuard(player);
		}
		helper.succeed();
	}

	/** The caster leaves: the slab splashes at once and the session forgets it. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void slabGoesWhenItsOwnerLogsOut(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareSlab(helper, player, BLOOD);
		HematicSlabEntity[] slab = {null};
		script(helper, captured, 1, now -> {
			slab[0] = raiseSlab(helper, player);
			HematicSlabs.logout(player);
			captured.offline();
		}, () -> {
			helper.assertTrue(slab[0].phase() == HematicSlabRules.Phase.BURST || slab[0].isRemoved(),
					"the slab outlived its caster's logout: " + slab[0].phase());
			helper.assertTrue(!HematicSlabs.owns(player, slab[0]), "the session kept the slab");
		});
	}

	// ── Blood Binding ──

	/** Three still husks in a row before the caster, the first 4.5 blocks out along +x. */
	private static Husk[] pack(GameTestHelper helper, double health) {
		return new Husk[] {husk(helper, 7.0D, 7.5D, health), husk(helper, 8.0D, 6.5D, health), husk(helper, 8.0D, 8.5D, health)};
	}

	private static long bound(Husk[] husks) {
		return java.util.Arrays.stream(husks).filter(husk -> husk.hasEffect(EffectInit.blood_binding)).count();
	}

	/** The chosen chain variant binds three; the same family with the chain locked binds as the baseline. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bindingRunsTheChosenVariant(GameTestHelper helper) {
		clear(helper);
		Husk[] husks = pack(helper, 60.0D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareVariant(player, BLOOD, "chain_blood_binding");
			Vec3 stand = standWest(helper, player);
			aim(player, stand, husks[0].getEyePosition());
			pressStaff(player);
			heavy(player);
			helper.assertTrue("chain_blood_binding".equals(sessionOf(player)), "the chain was not the hold: " + sessionOf(player));
			helper.assertTrue(bound(husks) == 3, "the chain bound " + bound(husks) + " of three");
			release(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bindingFallsBackWhenTheVariantIsLocked(GameTestHelper helper) {
		clear(helper);
		Husk[] husks = pack(helper, 60.0D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareVariant(player, BLOOD, "chain_blood_binding");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.getKnownManips().put(ManipulationInit.blood_binding.get(), new ManipLevel(1, 0));
			Vec3 stand = standWest(helper, player);
			aim(player, stand, husks[0].getEyePosition());
			pressStaff(player);
			heavy(player);
			helper.assertTrue("blood_binding".equals(sessionOf(player)), "a locked chain still answered: " + sessionOf(player));
			release(player);
		}
		helper.succeed();
	}

	/**
	 * Binds the pack with the chain, heaves on {@code heaveAt} and goes on ticking the caster's moveset work; the hold is
	 * let go on {@code releaseAt}.
	 */
	private static void heaveScript(GameTestHelper helper, CapturedPlayer captured, Husk[] husks, int heaveAt, int releaseAt,
			int ticks, double[] paid, Runnable after) {
		ServerPlayer player = captured.player;
		script(helper, captured, ticks, now -> {
			if (now == 0) pressStaff(player);
			if (now < releaseAt) heavy(player);
			if (now == heaveAt) {
				double before = blood(player);
				helper.assertTrue(SculptingSessions.accent(player), "the heave was refused: " + captured.said());
				paid[0] = before - blood(player);
			}
			if (now == releaseAt) release(player);
			MoveService.tick(player);
		}, after);
	}

	/** Three chain-bound husks are reeled to the caster's feet, unbound, each with a level of Pressure. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void heaveReelsEveryBoundBodyToTheCaster(GameTestHelper helper) {
		clear(helper);
		Husk[] husks = pack(helper, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareVariant(player, BLOOD, "chain_blood_binding");
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husks[0].getEyePosition());
		double[] paid = {0.0D};
		int heaveAt = BloodBindingHeaveRules.MIN_BOUND_TICKS + 1;
		// The check runs on the 20th tick after the heave.
		heaveScript(helper, captured, husks, heaveAt, 60, heaveAt + 19, paid, () -> {
			BloodManipulation chain = ManipulationInit.chain_blood_binding.get();
			double expected = price(player, chain, BloodBindingHeaveRules.price(
					BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.CHAIN)));
			helper.assertTrue(Math.abs(paid[0] - expected) < 1.0E-6D, "the heave cost " + paid[0] + ", not " + expected);
			helper.assertTrue(Math.abs(BloodBindingSculpting.bloodPerPulse(BloodBindingManip.Mode.CHAIN) * BloodBindingHeaveRules.PRICE_PULSES
					- 48.0D) < 1.0E-6D, "the chain's heave is not three of its pulses, 48 mL");
			for (Husk husk : husks) {
				helper.assertTrue(husk.position().distanceTo(stand) <= 3.0D, "20 ticks after the heave a husk stands "
						+ husk.position().distanceTo(stand) + " out");
				helper.assertTrue(!husk.hasEffect(EffectInit.blood_binding), "a heaved husk is still bound");
				helper.assertTrue(pressure(husk) == 1, "a heaved husk arrived with " + pressure(husk) + " Pressure levels, not one");
				helper.assertTrue(landed(player, husk, "chain_blood_binding", lost(husk), BloodBindingHeaveRules.ARRIVAL_DAMAGE),
						"a heaved husk took " + lost(husk) + ", not the arrival's " + BloodBindingHeaveRules.ARRIVAL_DAMAGE + " x mastery");
			}
			release(player);
		});
	}

	/** The heave, then the heavy let go at once: the husks still arrive. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void heaveKeepsReelingAfterRelease(GameTestHelper helper) {
		clear(helper);
		Husk[] husks = pack(helper, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareVariant(player, BLOOD, "chain_blood_binding");
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husks[0].getEyePosition());
		int heaveAt = BloodBindingHeaveRules.MIN_BOUND_TICKS + 1;
		heaveScript(helper, captured, husks, heaveAt, heaveAt + 1, 35, new double[1], () -> {
			for (Husk husk : husks) {
				helper.assertTrue(husk.position().distanceTo(stand) <= 3.0D, "a husk stopped " + husk.position().distanceTo(stand)
						+ " out when the heavy was let go");
			}
		});
	}

	/**
	 * A body too heavy to reel, a boss and a player are each tugged where they stand: barely moved, unbound, hit once on
	 * the spot and given one impulse toward the caster (0.7, a boss 0.35). The single binding holds one body a hold, so
	 * each is bound and heaved in turn, a heave's cooldown apart.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 220, batch = "animus_heave_player")
	public static void heaveTugsButNeverReelsABossOrAPlayer(GameTestHelper helper) {
		clear(helper);
		Husk heavyHusk = husk(helper, 7.0D, 7.5D, 150.0D);
		heavyHusk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		// The three stand in three directions from the caster, so the binding's aim takes only the one looked at.
		// Each inside the held verb's reach of the caster's eye.
		Warden warden = boss(helper, 2.5D, 3.0D);
		ServerPlayer other = second(helper, feet(helper, 2.5D, 12.0D));
		boolean pvp = pvpOn(helper);
		other.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		List<LivingEntity> bodies = List.of(heavyHusk, warden, other);
		List<Vec3> stood = bodies.stream().map(LivingEntity::position).toList();
		double[] strength = {BloodBindingHeaveRules.TUG, BloodBindingHeaveRules.BOSS_TUG, BloodBindingHeaveRules.TUG};
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "blood_binding", "blood_binding");
		holdStaff(player);
		Vec3 stand = standWest(helper, player);
		int heaveAt = BloodBindingHeaveRules.MIN_BOUND_TICKS + 1;
		int turn = heaveAt + BloodBindingHeaveRules.COOLDOWN_TICKS + 2;
		Vec3[] tugs = new Vec3[bodies.size()];
		int[] firstBound = {-1, -1, -1};
		int[] laid = {0};
		script(helper, captured, turn * bodies.size(), now -> {
			int i = now / turn;
			int at = now % turn;
			LivingEntity body = bodies.get(i);
			if (at == 0) {
				// A boss's binding may slip on its own roll: seeded, so this one takes.
				body.getRandom().setSeed(BOSS_SEED);
				aim(player, stand, body.getEyePosition());
				pressStaff(player);
			}
			// The second player is not ticked by a connection: its own tick runs here while it is bound, as the server runs
			// a connected player's, so its binding counts down and is renewed by each pulse as a creature's is.
			if (at < heaveAt && body == other) other.doTick();
			if (at < heaveAt) heavy(player);
			if (firstBound[i] < 0 && body.hasEffect(EffectInit.blood_binding)) firstBound[i] = at;
			if (at == heaveAt) {
				helper.assertTrue(body.hasEffect(EffectInit.blood_binding), "the binding did not take body " + i + ": " + captured.said()
						+ " session " + sessionOf(player));
				helper.assertTrue(SculptingSessions.accent(player), "the heave on body " + i + " was refused: " + captured.said()
						+ " (bound from tick " + firstBound[i] + " of its turn; session " + sessionOf(player) + ", heaved "
						+ BloodBindingHeaves.heaved(player) + ", reeling " + BloodBindingHeaves.reeling(player) + ")");
				tugs[i] = body.getDeltaMovement();
				if (i == 0) laid[0] = pressure(body);
				release(player);
			}
			MoveService.tick(player);
		}, () -> {
			try {
				for (int i = 0; i < bodies.size(); i++) {
					LivingEntity body = bodies.get(i);
					helper.assertTrue(body.position().distanceTo(stood.get(i)) < 1.5D, "body " + i + " was reeled in");
					helper.assertTrue(!body.hasEffect(EffectInit.blood_binding), "tugged body " + i + " is still bound");
					helper.assertTrue(landed(player, body, "blood_binding", lost(body), BloodBindingHeaveRules.ARRIVAL_DAMAGE),
							"body " + i + " was not hit once where it stood: " + lost(body));
					helper.assertTrue(tugged(tugs[i], stood.get(i), stand, strength[i]),
							"body " + i + " was tugged " + tugs[i] + ", not " + strength[i] + " toward the caster");
				}
				helper.assertTrue(laid[0] == 1, "the tugged husk took " + laid[0] + " Pressure levels, not one");
			} finally {
				warden.discard();
				dropSecond(other);
				helper.getLevel().getServer().setPvpAllowed(pvp);
			}
		});
	}

	/** Whether {@code motion} is a flat impulse of {@code strength} from {@code from} toward {@code caster}. */
	private static boolean tugged(Vec3 motion, Vec3 from, Vec3 caster, double strength) {
		if (motion == null) return false;
		Vec3 toward = new Vec3(caster.x - from.x, 0.0D, caster.z - from.z).normalize();
		Vec3 flat = new Vec3(motion.x, 0.0D, motion.z);
		return Math.abs(flat.dot(toward) - strength) < 1.0E-3D && flat.subtract(toward.scale(flat.dot(toward))).length() < 1.0E-3D;
	}

	/** Held on after a heave: nothing is bound and nothing paid; let go and held again, it binds. */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void heaveEndsTheHoldUntilRelease(GameTestHelper helper) {
		clear(helper);
		Husk[] husks = pack(helper, 60.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareVariant(player, BLOOD, "chain_blood_binding");
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husks[0].getEyePosition());
		int heaveAt = BloodBindingHeaveRules.MIN_BOUND_TICKS + 1;
		double[] afterHeave = {0.0D};
		script(helper, captured, 80, now -> {
			if (now == 0) pressStaff(player);
			if (now == heaveAt) helper.assertTrue(SculptingSessions.accent(player), "the heave was refused");
			if (now == heaveAt + 20) {
				// The husks now stand at the caster's feet: aim at the first again.
				aim(player, stand, husks[0].getEyePosition());
				afterHeave[0] = blood(player);
			}
			if (now < 70 || now > heaveAt + 60) heavy(player);
			if (now == heaveAt + 60) {
				helper.assertTrue(blood(player) == afterHeave[0], "the hold paid after the heave: " + (afterHeave[0] - blood(player)));
				helper.assertTrue(bound(husks) == 0, "the hold bound again after the heave");
				helper.assertTrue(BloodBindingHeaves.heaved(player), "the heave's hold ended before release");
				release(player);
				aim(player, stand, husks[0].getEyePosition());
				pressStaff(player);
			}
			MoveService.tick(player);
		}, () -> {
			helper.assertTrue(bound(husks) > 0, "released and held again, the binding did not hold");
			release(player);
		});
	}

	/**
	 * Lattice heaves four husks to the feet (one Pressure level each on arrival), one whip tap on each adds a second,
	 * and the pinned Aneurysm spends both levels on each body in its radius.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 160)
	public static void heaveThenAneurysmSpendsAtTheFeet(GameTestHelper helper) {
		clear(helper);
		// No husk starts a whole number of reel strides from its landing point plus the arrival distance: the reel's
		// arrival test then never sits on its own edge, so the heap lands the same at every origin.
		Husk[] husks = {husk(helper, 7.2D, 7.5D, 60.0D), husk(helper, 7.7D, 6.5D, 60.0D), husk(helper, 7.7D, 8.5D, 60.0D),
				husk(helper, 8.2D, 7.5D, 60.0D)};
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareVariant(player, BLOOD, "blood_lattice");
		learn(player, "blood_aneurysm");
		learn(player, "blood_lash");
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husks[0].getEyePosition());
		int heaveAt = BloodBindingHeaveRules.MIN_BOUND_TICKS + 1;
		// The reel lands them inside 12 ticks and holds them 10; the taps come after, a tap's gap apart.
		int firstTap = heaveAt + BloodBindingHeaveRules.REEL_TICKS + AnimusMassRules.STAGGER_TICKS + 2;
		int gap = 13;
		int[] arrived = new int[husks.length];
		heaveScript(helper, captured, husks, heaveAt, heaveAt + 1, firstTap + gap * husks.length, new double[1], () -> {});
		helper.runAtTickTime(firstTap - 1, () -> {
			for (int i = 0; i < husks.length; i++) arrived[i] = pressure(husks[i]);
		});
		for (int i = 0; i < husks.length; i++) {
			Husk husk = husks[i];
			helper.runAtTickTime(firstTap + gap * i, () -> {
				aim(player, clearLine(husk, husks), husk.getBoundingBox().getCenter());
				helper.assertTrue(StrandService.tap(player), "the whip tap on a heaved husk was refused");
			});
		}
		helper.runAtTickTime(firstTap + gap * husks.length, () -> {
			for (int i = 0; i < husks.length; i++) {
				helper.assertTrue(arrived[i] == 1, "heaved husk " + i + " arrived with " + arrived[i] + " Pressure levels, not one");
				int i0 = i;
				helper.assertTrue(pressure(husks[i]) == 2, "husk " + i + " holds " + pressure(husks[i]) + " levels after its tap, not two; all: "
						+ java.util.Arrays.stream(husks).map(h -> pressure(h) + "@" + h.position().subtract(stand)).toList() + " " + i0);
			}
			BloodManipulation aneurysm = ManipulationInit.blood_aneurysm.get();
			helper.assertTrue(aneurysm.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(),
					aneurysm.getRequiredChargeTicks()), "the Aneurysm did not fire: " + captured.said());
			for (int i = 0; i < husks.length; i++) {
				helper.assertTrue(pressure(husks[i]) == 0, "the Aneurysm left husk " + i + " " + pressure(husks[i]) + " levels");
			}
		});
	}

	/**
	 * Where to stand, three blocks from {@code target}, so the line from there to it passes furthest from every other body
	 * of the heap: the tap's line then meets {@code target} first (what lies past it does not matter).
	 */
	private static Vec3 clearLine(Husk target, Husk[] heap) {
		Vec3 best = null;
		double clearance = -1.0D;
		for (int step = 0; step < 24; step++) {
			double angle = Math.toRadians(step * 15.0D);
			Vec3 out = new Vec3(Math.cos(angle), 0.0D, Math.sin(angle));
			Vec3 from = target.position().add(out.scale(3.0D));
			double nearest = Double.MAX_VALUE;
			for (Husk other : heap) {
				if (other == target) continue;
				// Distance from the other body to the segment from the stand to the target.
				Vec3 a = from, b = target.position(), p = other.position();
				Vec3 ab = b.subtract(a);
				double t = Math.max(0.0D, Math.min(1.0D, p.subtract(a).dot(ab) / ab.lengthSqr()));
				nearest = Math.min(nearest, p.distanceTo(a.add(ab.scale(t))));
			}
			if (nearest > clearance) {
				clearance = nearest;
				best = from;
			}
		}
		return best;
	}

	// ── Plain blood's whip tap (BM-61) ──

	/** Taps the plain whip at ticks 0, 13 and 26 (its cooldown is 12), each tap asserted struck. */
	private static void threeTaps(GameTestHelper helper, ServerPlayer player, int now) {
		if (now % 13 == 0) helper.assertTrue(StrandService.tap(player), "plain blood's tap was refused at tick " + now);
	}

	/** Nothing active: three plain whip taps lay three levels of Pressure, and the pinned Aneurysm spends them. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aneurysmPinSpendsWhatTheTapLaid(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 6.5D, 7.5D, 200.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, null, "blood_lash");
		learn(player, "blood_aneurysm");
		holdStaff(player);
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husk.getBoundingBox().getCenter());
		script(helper, captured, 27, now -> threeTaps(helper, player, now), () -> {
			int laid = pressure(husk);
			helper.assertTrue(laid == 3, "three taps laid " + laid + " Pressure levels, not 3");
			helper.assertTrue(pressureTicks(helper, husk) > HematicRiposteRules.TAP_PRESSURE_TICKS - 13
					&& pressureTicks(helper, husk) <= HematicRiposteRules.TAP_PRESSURE_TICKS,
					"the last tap's Pressure runs " + pressureTicks(helper, husk) + " ticks, not " + HematicRiposteRules.TAP_PRESSURE_TICKS);
			BloodManipulation aneurysm = ManipulationInit.blood_aneurysm.get();
			helper.assertTrue(aneurysm.tryPerformAction(player, player.level(), player.getMainHandItem(), player.blockPosition(),
					aneurysm.getRequiredChargeTicks()), "the Aneurysm did not fire: " + captured.said());
			int left = pressure(husk);
			helper.assertTrue(left == 0, "the Aneurysm did not spend all three of the taps' levels: " + laid + " -> " + left);
			husk.discard();
		});
	}

	/** Another school's memory active and its own tap unknown: plain blood stands in and lays no Pressure (BM-61). */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void plainTapUnderAnotherSchoolLaysNoPressure(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 6.5D, 7.5D, 200.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "glacial_rampart", "glacial_rampart", "blood_lash");
		holdStaff(player);
		Vec3 stand = standWest(helper, player);
		aim(player, stand, husk.getBoundingBox().getCenter());
		script(helper, captured, 1, now -> helper.assertTrue(StrandService.tap(player), "plain blood's tap was refused"), () -> {
			helper.assertTrue(husk.getHealth() < 200.0F, "the plain tap missed the husk");
			helper.assertTrue(pressure(husk) == 0, "a plain tap under Congeatio laid " + pressure(husk) + " Pressure");
			husk.discard();
		});
	}

	// ── The Blood Cloud family ──

	private static List<BloodCloudCarrierEntity> lobs(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(BloodCloudCarrierEntity.class, new AABB(player.blockPosition()).inflate(24.0D),
				lob -> lob.getOwner() == player);
	}

	private static void prepareCloud(ServerPlayer player, String... forms) {
		prepare(player, BLOOD, "blood_cloud", "blood_cloud", "blood_lash");
		for (String form : forms) learn(player, form);
		holdStaff(player);
	}

	/** A quick release lobs Blood Cloud through its own cast. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cloudQuickReleaseLobs(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareCloud(player);
			standWest(helper, player);
			pressStaff(player);
			heavy(player);
			heavy(player);
			helper.assertTrue(blood(player) == BLOOD, "the quick-release window was paid for: " + (BLOOD - blood(player)));
			release(player);
			BloodManipulation cloud = ManipulationInit.blood_cloud.get();
			helper.assertTrue(lobs(helper, player).size() == 1, "the quick release lobbed " + lobs(helper, player).size() + " clouds");
			helper.assertTrue(Math.abs(BLOOD - blood(player) - price(player, cloud, 300.0D)) < 1.0E-6D,
					"the lob cost " + (BLOOD - blood(player)) + ", not Blood Cloud's 300 mL");
			helper.assertTrue(cloud.getRemainingCooldownTicks(player) == cooldownOf(player, cloud), "the lob was not Blood Cloud's cast");
			lobs(helper, player).forEach(lob -> lob.discard());
		}
		helper.succeed();
	}

	/** Pursuing unlocked and a husk in the crosshair: the quick release is Pursuing Blood Cloud's cast. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cloudQuickReleaseOnACreaturePursues(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 8.5D, 7.5D, 60.0D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepareCloud(player, "pursuing_blood_cloud");
			Vec3 stand = standWest(helper, player);
			aim(player, stand, husk.getEyePosition());
			pressStaff(player);
			heavy(player);
			release(player);
			BloodManipulation pursuing = ManipulationInit.pursuing_blood_cloud.get();
			helper.assertTrue(Math.abs(BLOOD - blood(player) - price(player, pursuing, 425.0D)) < 1.0E-6D,
					"the pursuing lob cost " + (BLOOD - blood(player)) + ", not Pursuing Blood Cloud's 425 mL");
			helper.assertTrue(ManipulationInit.pursuing_blood_cloud.get().isOnCooldown(player), "the lob was not the pursuing one");
			helper.assertTrue(!ManipulationInit.blood_cloud.get().isOnCooldown(player), "the plain lob was cast as well");
			lobs(helper, player).forEach(lob -> lob.discard());
		}
		helper.succeed();
	}

	/** Held, the cloud forms where the aim was for 100 mL, is fed 15 mL a pulse, and never moves with the aim. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void cloudHoldCondensesWhereItFormed(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player);
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		aim(player, stand, Vec3.atCenterOf(at(helper, 8, 0, 7)).add(0.0D, 0.5D, 0.0D));
		Vec3[] formedAt = {null};
		// The hold's first tick counts one: it forms on the tick its count reaches the quick window.
		int forms = MovesetTuning.get().quickReleaseTicks() - 1;
		script(helper, captured, 30, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
			Optional<CloudEntityBlood> cloud = BloodCloudCondensers.cloud(player);
			if (formedAt[0] == null && cloud.isPresent()) formedAt[0] = cloud.get().position();
			// The aim swings a quarter turn once the cloud stands.
			if (now == forms + 4) aim(player, stand, stand.add(0.0D, player.getEyeHeight(), 10.0D));
		}, () -> {
			helper.assertTrue(formedAt[0] != null, "the hold condensed no cloud");
			CloudEntityBlood cloud = BloodCloudCondensers.cloud(player).orElseThrow();
			helper.assertTrue(cloud.position().distanceTo(formedAt[0]) < 1.0E-6D, "the condensed cloud moved with the aim");
			BloodManipulation owner = ManipulationInit.blood_cloud.get();
			double expected = price(player, owner, BloodCloudCondenseRules.FORM_PRICE)
					+ 2 * price(player, owner, BloodCloudCondenseRules.FEED_PRICE);
			helper.assertTrue(Math.abs(BLOOD - blood(player) - expected) < 1.0D,
					"the cloud cost " + (BLOOD - blood(player)) + ", not " + expected);
			release(player);
		});
	}

	/** The look crossing the caster's own standing cloud takes it over for nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cloudHoldTakesOverTheCastersStandingLob(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player);
		Vec3 stand = standWest(helper, player);
		ServerLevel level = helper.getLevel();
		CloudEntityBlood lob = new CloudEntityBlood(EntityInit.blood_cloud.get(), level, player);
		lob.configure(1.25D, 100, CloudEntityBlood.Mode.STATIC);
		lob.setPos(stand.x + 6.0D, stand.y + player.getEyeHeight(), stand.z);
		level.addFreshEntity(lob);
		script(helper, captured, 10, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(BloodCloudCondensers.cloud(player).filter(lob::equals).isPresent(), "the hold did not take over the lob");
			helper.assertTrue(lob.condensed(), "the taken lob is not condensed");
			helper.assertTrue(Math.abs(BLOOD - blood(player)) < 1.0D, "taking over the lob cost " + (BLOOD - blood(player)));
			release(player);
		});
	}

	/** A husk kept under a fed cloud reaches three levels of Pressure from its rain alone. */
	@GameTest(template = EMPTY, timeoutTicks = 120)
	public static void condensedRainBuildsPressureOnOneBody(GameTestHelper helper) {
		clear(helper);
		Husk husk = husk(helper, 8.5D, 7.5D, 200.0D);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player);
		Vec3 stand = feet(helper, 2.5D, 7.5D);
		aim(player, stand, Vec3.atCenterOf(at(helper, 8, 0, 7)).add(0.0D, 0.5D, 0.0D));
		float[] health = {husk.getHealth()};
		int[] drops = {0};
		// Each drop is read on its tick against the hit as that tick prices it (the caster's alignment grows as the rain
		// lands, and with it the Temper affinity).
		double[] expected = {expectedHit(player, husk, "blood_cloud", BloodCloudCondenseRules.RAIN_DAMAGE)};
		script(helper, captured, 80, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
			float drop = health[0] - husk.getHealth();
			if (drop > 0.0F) {
				drops[0]++;
				helper.assertTrue(Math.abs(drop - expected[0]) <= 0.01D + expected[0] * 0.005D,
						"a drop of rain dealt " + drop + ", not 1.5 x mastery (" + expected[0] + ")");
			}
			health[0] = husk.getHealth();
			expected[0] = expectedHit(player, husk, "blood_cloud", BloodCloudCondenseRules.RAIN_DAMAGE);
		}, () -> {
			helper.assertTrue(pressure(husk) >= 3, "the rain built only " + pressure(husk) + " levels");
			helper.assertTrue(drops[0] >= 3, "the rain struck " + drops[0] + " times");
			release(player);
		});
	}

	/** Let go, the condensed cloud rains out and is gone within its burst. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void cloudReleasedRainsOut(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player);
		standWest(helper, player);
		CloudEntityBlood[] cloud = {null};
		script(helper, captured, 12 + BloodCloudCondenseRules.RAIN_OUT_TICKS + 2, now -> {
			if (now == 0) pressStaff(player);
			if (now < 12) heavy(player);
			if (now == 11) cloud[0] = BloodCloudCondensers.cloud(player).orElse(null);
			if (now == 12) {
				release(player);
				helper.assertTrue(cloud[0] != null && cloud[0].bursting(), "the released cloud is not raining out");
			}
		}, () -> helper.assertTrue(cloud[0].isRemoved(), "a condensed cloud outlived its burst"));
	}

	/** Expansive unlocked: past forty fed ticks the cloud swells to four and its pulses are Expansive's, 20 mL. */
	@GameTest(template = EMPTY, timeoutTicks = 100)
	public static void cloudSwellsToExpansive(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player, "expansive_blood_cloud");
		standWest(helper, player);
		int form = MovesetTuning.get().quickReleaseTicks() - 1;
		int swollenFeed = form + BloodCloudCondenseRules.FULL_CHARGE_TICKS + BloodCloudCondenseRules.CADENCE;
		double[] paid = {0.0D};
		script(helper, captured, swollenFeed + 2, now -> {
			if (now == 0) pressStaff(player);
			double before = blood(player);
			heavy(player);
			if (now == swollenFeed) paid[0] = before - blood(player);
		}, () -> {
			BloodManipulation expansive = ManipulationInit.expansive_blood_cloud.get();
			helper.assertTrue(Math.abs(paid[0] - price(player, expansive, BloodCloudCondenseRules.EXPANSIVE_FEED_PRICE)) < 0.5D,
					"the swollen feed cost " + paid[0]);
			CloudEntityBlood cloud = BloodCloudCondensers.cloud(player).orElseThrow();
			helper.assertTrue(near(cloud.radius(), BloodCloudCondenseRules.SWELL_RADIUS), "the cloud swelled to " + cloud.radius());
			release(player);
		});
	}

	/** Tempest unlocked: the attack button breaks the condensed cloud into a Tempest where it is, paid by the Tempest. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void cloudAccentBreaksIntoTempest(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper).online();
		ServerPlayer player = captured.player;
		prepareCloud(player, "sanguine_tempest");
		standWest(helper, player);
		CloudEntityBlood[] cloud = {null};
		double[] paid = {0.0D};
		long[] cooldown = {-1L};
		script(helper, captured, 12, now -> {
			if (now == 0) pressStaff(player);
			if (now < 10) heavy(player);
			if (now == 9) cloud[0] = BloodCloudCondensers.cloud(player).orElse(null);
			if (now == 10) {
				paid[0] = blood(player);
				helper.assertTrue(SculptingSessions.accent(player), "the accent did not break the cloud");
				paid[0] -= blood(player);
				cooldown[0] = ManipulationInit.sanguine_tempest.get().getRemainingCooldownTicks(player);
			}
		}, () -> {
			BloodManipulation tempest = ManipulationInit.sanguine_tempest.get();
			helper.assertTrue(cloud[0] != null && cloud[0].mode() == CloudEntityBlood.Mode.TEMPEST, "the cloud is no Tempest");
			helper.assertTrue(Math.abs(paid[0] - price(player, tempest, 600.0D)) < 1.0E-6D,
					"the Tempest cost " + paid[0] + ", not its 600 mL");
			helper.assertTrue(tempest.getCooldownTicks() == 120 && cooldown[0] == cooldownOf(player, tempest),
					"the Tempest started " + cooldown[0] + " ticks of cooldown, not its own 120 as mastery shortens it");
			helper.assertTrue(BloodCloudCondensers.cloud(player).isEmpty() && !player.isUsingItem(), "the hold outlived the Tempest");
		});
	}

	// ── Hematic Riposte ──

	/** Raises the plain guard (Riposte known) with a zombie 1.5 ahead and lands a parry on its blow. */
	private static Zombie parried(GameTestHelper helper, ServerPlayer player) {
		Vec3 stand = feet(helper, 10.5D, 7.5D);
		aim(player, stand, stand.add(0.0D, player.getEyeHeight(), 5.0D));
		Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
		zombie.setPos(stand.add(0.0D, 0.0D, 1.5D));
		zombie.setNoAi(true);
		helper.getLevel().addFreshEntity(zombie);
		raiseGuard(player);
		helper.assertTrue(HematicRiposteEvents.isParrying(player), "the guard opened no parry");
		LivingIncomingDamageEvent blow = new LivingIncomingDamageEvent(player,
				new DamageContainer(player.damageSources().mobAttack(zombie), 6.0F));
		double before = blood(player);
		NeoForge.EVENT_BUS.post(blow);
		helper.assertTrue(blow.isCanceled(), "the parry did not land");
		BloodManipulation riposte = ManipulationInit.hematic_riposte.get();
		helper.assertTrue(Math.abs(before - blood(player) - price(player, riposte, 60.0D)) < 1.0E-6D,
				"the landed parry cost " + (before - blood(player)) + ", not Riposte's 60 mL");
		return zombie;
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void riposteParryLaysPressure(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, null, "blood_lash", "hematic_riposte");
			Zombie zombie = parried(helper, player);
			helper.assertTrue(pressure(zombie) == 1, "a parry with nothing active laid no Pressure: " + pressure(zombie));
			helper.assertTrue(pressureTicks(helper, zombie) == HematicRiposteRules.PARRY_PRESSURE_TICKS,
					"the parry's Pressure runs " + pressureTicks(helper, zombie) + " ticks, not " + HematicRiposteRules.PARRY_PRESSURE_TICKS);
			// A projectile swatted in the same window lays nothing on its shooter (a husk: a skeleton holds no blood, so
			// no Pressure could land on it either way).
			Husk archer = EntityType.HUSK.create(helper.getLevel());
			archer.setPos(player.position().add(0.0D, 0.0D, 8.0D));
			archer.setNoAi(true);
			helper.getLevel().addFreshEntity(archer);
			Arrow arrow = EntityType.ARROW.create(helper.getLevel());
			arrow.setOwner(archer);
			arrow.setPos(player.getEyePosition().add(0.0D, 0.0D, 0.6D));
			arrow.setDeltaMovement(0.0D, 0.0D, -1.5D);
			ProjectileImpactEvent swat = new ProjectileImpactEvent(arrow, new EntityHitResult(player));
			HematicRiposteEvents.onProjectileImpact(swat);
			helper.assertTrue(swat.isCanceled(), "the open parry did not swat the arrow");
			helper.assertTrue(pressure(archer) == 0, "a swatted arrow laid Pressure on its archer");
			arrow.discard();
			archer.discard();
			zombie.discard();
			lowerGuard(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void riposteParryUnderAnotherTemperLaysNothing(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "hemorrhage", "hemorrhage", "blood_lash", "hematic_riposte");
			helper.assertTrue(Moveset.activeTemper(player).isPresent(), "Hemorrhage did not make a Temper active");
			Zombie zombie = parried(helper, player);
			helper.assertTrue(pressure(zombie) == 0, "a parry under a Mortem family laid Pressure");
			zombie.discard();
			lowerGuard(player);
		}
		helper.succeed();
	}

	// ── Summon Avatar ──

	/** R's cast manifests the chosen stage; pressed while manifest it dismisses; a changed choice waits for the next. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void avatarRCastsTheChosenStage(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper).online()) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, null, "summon_avatar");
			learn(player, "summon_avatar_arms");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			known.setFamilyVariant("summon_avatar", "summon_avatar_arms");
			SummonAvatarManip avatar = (SummonAvatarManip) ManipulationInit.summon_avatar.get();
			helper.assertTrue(AvatarManifestationManager.toggle(player, avatar), "R manifested nothing");
			helper.assertTrue("summon_avatar_arms".equals(known.getActiveAvatarForm()),
					"R did not manifest the chosen stage: " + known.getActiveAvatarForm());
			known.setFamilyVariant("summon_avatar", "summon_avatar");
			helper.assertTrue("summon_avatar_arms".equals(known.getActiveAvatarForm()), "a changed choice swapped the manifest stage");
			helper.assertTrue(!AvatarManifestationManager.toggle(player, avatar), "R pressed while manifest did not dismiss");
			helper.assertTrue(known.getActiveAvatarForm().isBlank(), "the manifest stage outlived the dismissal");
			helper.assertTrue(AvatarManifestationManager.toggle(player, avatar), "R did not manifest again");
			helper.assertTrue("summon_avatar".equals(known.getActiveAvatarForm()), "the changed choice did not take effect: "
					+ known.getActiveAvatarForm());
			AvatarManifestationManager.dismiss(player);
		}
		helper.succeed();
	}
}
