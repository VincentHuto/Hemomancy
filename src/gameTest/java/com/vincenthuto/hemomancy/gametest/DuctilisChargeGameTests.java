package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.manipulation.SchoolHitHelper;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.DuctilisChargeRules;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetDispatcher;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Ductilis's one charge (the owner's ruling of 2026-11-27): Disrupted stacks, and a Ductilis hit on a charged body arcs
 * to the bodies round it, a level on each. The caster stands at (10.5, 12.5) facing north; the struck husk stands four
 * blocks ahead and its neighbours stand behind it, out of the tap's way. Each arc is driven by a real arc tap
 * ({@link MovesetDispatcher#light}) or a real R cast of the Conductive Mark.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class DuctilisChargeGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;

	private DuctilisChargeGameTests() {
	}

	private static ServerPlayer caster(GameTestHelper helper, CapturedPlayer captured) {
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "deadly_gaze", "deadly_gaze", "blood_lash", "blood_rush", "venous_cling");
		learn(player, "synaptic_jolt");
		learn(player, "conductive_mark");
		holdStaff(player);
		return player;
	}

	private static Husk husk(GameTestHelper helper, double x, double z) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		Vec3 at = feet(helper, x, z);
		husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static int levels(LivingEntity body) {
		return SchoolStates.levels(body, SchoolState.DISRUPTED);
	}

	private static void tap(GameTestHelper helper, ServerPlayer player, LivingEntity at) {
		aim(player, feet(helper, 10.5D, 12.5D), at.getBoundingBox().getCenter());
		helper.assertTrue(MovesetDispatcher.light(player), "the arc tap was not taken");
	}

	/** One tap on a charged husk lays a level on the three husks nearest it, and the fourth, further, takes none. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anArcTapOnAChargedHuskChargesThreeNeighbours(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(helper, captured);
		Husk struck = husk(helper, 10.5D, 8.5D);
		List<Husk> near = List.of(husk(helper, 10.5D, 6.5D), husk(helper, 8.5D, 6.5D), husk(helper, 12.5D, 6.0D));
		Husk fourth = husk(helper, 10.5D, 4.0D);
		try {
			SchoolHitHelper.charge(null, struck, 1);
			tap(helper, player, struck);
			helper.assertTrue(levels(struck) == 2, "the struck husk holds " + levels(struck) + " levels, not 2");
			for (Husk husk : near) {
				helper.assertTrue(levels(husk) == DuctilisChargeRules.ARC_LEVELS,
						"a neighbour holds " + levels(husk) + " levels, not 1");
				helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "a neighbour the arc reached took no hit");
			}
			helper.assertTrue(levels(fourth) == 0 && fourth.getHealth() == fourth.getMaxHealth(),
					"the arc from a body short of full reached a fourth husk");
			helper.succeed();
		} finally {
			struck.discard();
			near.forEach(Husk::discard);
			fourth.discard();
			captured.close();
		}
	}

	/** The arc lays a level on a charged neighbour but never arcs on from it: a husk past the struck one's reach is spared. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anArcHitNeverArcsAgain(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(helper, captured);
		Husk struck = husk(helper, 10.5D, 8.5D);
		Husk relay = husk(helper, 10.5D, 5.0D);
		Husk beyond = husk(helper, 10.5D, 1.5D);
		try {
			SchoolHitHelper.charge(null, struck, 1);
			SchoolHitHelper.charge(null, relay, 1);
			tap(helper, player, struck);
			helper.assertTrue(levels(relay) == 2, "the charged neighbour holds " + levels(relay) + " levels, not 2");
			helper.assertTrue(levels(beyond) == 0 && beyond.getHealth() == beyond.getMaxHealth(),
					"an arc hit arced on into a husk seven blocks from the struck one");
			helper.succeed();
		} finally {
			struck.discard();
			relay.discard();
			beyond.discard();
			captured.close();
		}
	}

	/**
	 * A group at two levels: one tap takes the struck husk to a full stack, its arc (a full conductor now) takes all four
	 * neighbours there too, and every one is paralysed. Built to full again inside the gap, none is paralysed a second
	 * time; past the gap, it is.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aGroupReachesFullStackAndIsParalysedOnce(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(helper, captured);
		Husk struck = husk(helper, 10.5D, 8.5D);
		List<Husk> group = List.of(husk(helper, 10.5D, 6.5D), husk(helper, 8.5D, 6.5D), husk(helper, 12.5D, 6.5D),
				husk(helper, 10.5D, 4.5D));
		List<Husk> all = new java.util.ArrayList<>(group);
		all.add(struck);
		Runnable rebuild = () -> all.forEach(husk -> {
			SchoolStates.setLevels(husk, SchoolState.DISRUPTED, 2);
			SchoolHitHelper.charge(null, husk, 1);
		});
		helper.startSequence()
				.thenExecute(() -> {
					all.forEach(husk -> SchoolHitHelper.charge(null, husk, 2));
					helper.assertTrue(all.stream().noneMatch(husk -> husk.hasEffect(EffectInit.paralysis)),
							"two levels paralysed a husk");
					tap(helper, player, struck);
					for (Husk husk : all) {
						helper.assertTrue(levels(husk) == 3, "a husk holds " + levels(husk) + " levels, not 3");
						helper.assertTrue(husk.hasEffect(EffectInit.paralysis), "a husk reached a full stack unparalysed");
					}
				})
				.thenWaitUntil(() -> helper.assertTrue(all.stream().noneMatch(husk -> husk.hasEffect(EffectInit.paralysis)),
						"the full-stack paralysis did not wear off"))
				.thenExecuteAfter(DuctilisChargeRules.FULL_PARALYSIS_TICKS, () -> {
					rebuild.run();
					helper.assertTrue(all.stream().noneMatch(husk -> husk.hasEffect(EffectInit.paralysis)),
							"a husk was paralysed by its stack twice inside the gap");
				})
				.thenExecuteAfter(DuctilisChargeRules.FULL_PARALYSIS_GAP_TICKS, () -> {
					rebuild.run();
					helper.assertTrue(all.stream().allMatch(husk -> husk.hasEffect(EffectInit.paralysis)),
							"a husk past the gap was not paralysed by its full stack");
				})
				.thenExecute(() -> {
					all.forEach(Husk::discard);
					captured.close();
				})
				.thenSucceed();
	}

	/** The Conductive Mark's R cast lays two levels on the husk in its look and throws its stronger arc from it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theConductiveMarkLaysTwoLevelsAndArcsHarder(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(helper, captured);
		Husk marked = husk(helper, 10.5D, 8.5D);
		Husk beside = husk(helper, 10.5D, 6.0D);
		try {
			aim(player, feet(helper, 10.5D, 12.5D), marked.getBoundingBox().getCenter());
			ManipulationInit.conductive_mark.get().getAction(player, helper.getLevel(), ItemStack.EMPTY, player.blockPosition());
			helper.assertTrue(levels(marked) == DuctilisChargeRules.MARK_LEVELS,
					"the Mark laid " + levels(marked) + " levels, not 2");
			helper.assertTrue(levels(beside) == 1, "the Mark's arc laid " + levels(beside) + " levels on its neighbour");
			float dealt = beside.getMaxHealth() - beside.getHealth();
			helper.assertTrue(Math.abs(dealt - DuctilisChargeRules.MARK_ARC_DAMAGE) < 0.01F,
					"the Mark's arc dealt " + dealt + ", not " + DuctilisChargeRules.MARK_ARC_DAMAGE);
			helper.succeed();
		} finally {
			marked.discard();
			beside.discard();
			captured.close();
		}
	}

	/** The caster's own wolf beside a charged husk is never arced; a husk beside it is. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCastersAlliesAreNeverArced(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = caster(helper, captured);
		Husk struck = husk(helper, 10.5D, 8.5D);
		Husk enemy = husk(helper, 12.5D, 6.5D);
		Wolf wolf = EntityType.WOLF.create(helper.getLevel());
		Vec3 at = feet(helper, 10.5D, 6.5D);
		wolf.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		wolf.setNoAi(true);
		wolf.tame(player);
		helper.getLevel().addFreshEntity(wolf);
		try {
			SchoolHitHelper.charge(null, struck, 1);
			tap(helper, player, struck);
			helper.assertTrue(levels(enemy) == 1, "the arc did not reach the husk");
			helper.assertTrue(levels(wolf) == 0 && wolf.getHealth() == wolf.getMaxHealth(), "the arc struck the caster's wolf");
			helper.succeed();
		} finally {
			struck.discard();
			enemy.discard();
			wolf.discard();
			captured.close();
		}
	}
}
