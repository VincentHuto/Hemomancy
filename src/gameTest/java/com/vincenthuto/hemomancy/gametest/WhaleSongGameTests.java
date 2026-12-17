package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.damage.SchoolDamage;
import com.vincenthuto.hemomancy.common.damage.SchoolHitContext;
import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStates;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.TemperWeaponHelper;
import net.minecraft.world.entity.LivingEntity;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlick;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.FormFlickRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingHarpoonArtRules;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffFittingHelper;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.LivingStaffWeaponFormRules;
import com.vincenthuto.hemomancy.common.item.weaponart.WeaponArtService;
import com.vincenthuto.hemomancy.common.entity.projectile.HarpoonHeadEntity;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonHeads;
import com.vincenthuto.hemomancy.common.item.harbinger.tool.living.HarpoonRules;
import com.vincenthuto.hemomancy.common.manipulation.animus.WokenForce;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FormGuard;
import com.vincenthuto.hemomancy.common.manipulation.moveset.ReliquaryPool;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.voyager.WhaleSongProgress;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberEntryDefinitions;
import com.vincenthuto.hemomancy.common.capability.player.shared.knowledge.discovery.LiberKnowledgeHelper;
import com.vincenthuto.hemomancy.common.entity.mob.aquatic.MnemonicWhaleEntity;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerVoyagerEntity;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.item.component.AncientRecordings;
import com.vincenthuto.hemomancy.common.mission.voyager.LongDive;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSongRules;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.ClairaudiographBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.WhaleSongPlayback;
import com.vincenthuto.hemomancy.common.worldgen.structure.voyager.ActiveHarbingerVoyagerNpcSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import net.minecraft.world.phys.AABB;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.ManipulationCostLedger;
import com.vincenthuto.hemomancy.common.entity.npc.harbinger.HarbingerMnemonistEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.mission.artificer.ArtificerAssignments;
import com.vincenthuto.hemomancy.common.mission.voyager.MnemonicDrowningRules;
import com.vincenthuto.hemomancy.common.mission.voyager.WhaleSin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.EffectCures;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The Whale Song and the Living Harpoon (2026-12-10). Task 2: the Whalesong Scrimshaw seated on the Living Staff makes G
 * flick the Living Harpoon whatever the Cradle says, the form carries the charm back to the Staff, its strokes and its
 * flick carry no Temper (the owner, 2026-12-11), and the form is on no memory surface. Task 3: the thrown head lodges, drags and
 * reels, its chain is paid by the block, and it never outlives its owner's state or the body it holds. Task 4: the Long
 * Dive records, hears and hands in a whale song, and every Survey Cog carries a Clairaudiograph. Task 5: a harpoon hit on
 * a whale is the sin, Mnemonic Drowning marks it, and a fresh recording or the Mnemonist's tithe lifts it.
 */
@GameTestHolder("whale_song_validation")
@PrefixGameTestTemplate(false)
public final class WhaleSongGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 2_000.0D;
	private static final double BODY_HEALTH = 300.0D;
	private static final double HAULED_HEALTH = 60.0D;

	private WhaleSongGameTests() {
	}

	// ── Fixtures ──

	/** Active blood, a full Temper pool, {@code temper} set at the Cradle (null for plain blood), {@code forms} known, the Staff in hand. */
	private static ItemStack ready(ServerPlayer player, EnumBloodTemper temper, boolean charm, String... forms) {
		MovesetFixtures.prepare(player, BLOOD, null);
		for (String form : forms) MovesetFixtures.learn(player, form);
		MovesetFixtures.cradle(player, temper, "");
		ItemStack staff = MovesetFixtures.holdStaff(player);
		if (charm) LivingStaffFittingHelper.fit(staff, new ItemStack(ItemInit.whalesong_scrimshaw.get()));
		return staff;
	}

	private static Map<EnumBloodTemper, Float> tempers(ServerPlayer player) {
		Map<EnumBloodTemper, Float> pool = new EnumMap<>(EnumBloodTemper.class);
		for (EnumBloodTemper school : EnumBloodTemper.values()) pool.put(school, HemoCapabilityAccess.getBloodTemper(player).get(school));
		return pool;
	}

	private static boolean holdsHarpoon(ServerPlayer player) {
		return player.getMainHandItem().is(ItemInit.living_harpoon.get());
	}

	// ── The flick ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCharmFlicksTheHarpoonWithNoTemper(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ready(player, null, true);
			helper.assertTrue(FormFlick.press(player), "G refused the harpoon with plain blood at the Cradle");
			helper.assertTrue(holdsHarpoon(player), "G flicked out " + player.getMainHandItem() + ", not the Living Harpoon");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCharmBeatsATempersLearnedForm(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ready(player, EnumBloodTemper.LUX, true, LivingStaffWeaponFormRules.CONJURE_SPEAR);
			helper.assertTrue(FormFlick.press(player), "G refused the harpoon with Lux set");
			helper.assertTrue(holdsHarpoon(player) && !player.getMainHandItem().is(ItemInit.living_spear.get()),
					"G flicked out " + player.getMainHandItem() + " with the charm seated");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theCharmBeatsAVeiledForm(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ready(player, EnumBloodTemper.MORTEM, true);
			helper.assertTrue(FormFlick.press(player), "G refused the harpoon with Mortem's form unlearned");
			helper.assertTrue(holdsHarpoon(player), "G flicked out " + player.getMainHandItem() + ", not the harpoon");
		}
		helper.succeed();
	}

	/** Review Focus 3: the harpoon keeps the Staff inside it, charm and all, and G brings that Staff back. */
	@GameTest(template = EMPTY, timeoutTicks = 60)
	public static void flickingBackRestoresAStaffThatStillCarriesTheCharm(GameTestHelper helper) {
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		ready(player, EnumBloodTemper.LUX, true, LivingStaffWeaponFormRules.CONJURE_SPEAR);
		long[] flickedAt = {0L};
		helper.startSequence()
				.thenExecute(() -> {
					helper.assertTrue(FormFlick.press(player) && holdsHarpoon(player), "G did not flick the harpoon out");
					flickedAt[0] = player.level().getGameTime();
				})
				.thenWaitUntil(() -> helper.assertTrue(player.level().getGameTime() - flickedAt[0] >= FormFlickRules.LOCKOUT_TICKS,
						"the lockout is still running"))
				.thenExecute(() -> {
					helper.assertTrue(FormFlick.press(player), "G did not flick the harpoon back");
					helper.assertTrue(player.getMainHandItem().is(ItemInit.living_staff.get()), "the flick back gave "
							+ player.getMainHandItem());
					helper.assertTrue(LivingStaffFittingHelper.fittingItem(player.getMainHandItem()) == ItemInit.whalesong_scrimshaw.get(),
							"the Staff came back without its charm");
				})
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Review Focus 3: a Staff whose charm was taken off flicks its Temper's own form again. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aStaffWithoutTheCharmFlicksItsTempersForm(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			ItemStack staff = ready(player, EnumBloodTemper.LUX, true, LivingStaffWeaponFormRules.CONJURE_SPEAR);
			ItemStack charm = LivingStaffFittingHelper.unfit(staff);
			helper.assertTrue(charm.is(ItemInit.whalesong_scrimshaw.get()), "unfitting did not hand the charm back");
			helper.assertTrue(FormFlick.press(player), "G refused Lux's Spear once the charm was off");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.living_spear.get()),
					"without the charm G flicked out " + player.getMainHandItem());
		}
		helper.succeed();
	}

	/** The harpoon is a plain weapon (the owner, 2026-12-11): its flick burns no Temper, whatever the Cradle holds. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flickingTheHarpoonBurnsNoTemper(GameTestHelper helper) {
		try (CapturedPlayer ferricCaptured = CapturedPlayer.create(helper);
				CapturedPlayer luxCaptured = CapturedPlayer.create(helper);
				CapturedPlayer plainCaptured = CapturedPlayer.create(helper)) {
			for (CapturedPlayer captured : List.of(ferricCaptured, luxCaptured, plainCaptured)) {
				ServerPlayer player = captured.player;
				EnumBloodTemper temper = captured == ferricCaptured ? EnumBloodTemper.FERRIC
						: captured == luxCaptured ? EnumBloodTemper.LUX : null;
				ready(player, temper, true);
				Map<EnumBloodTemper, Float> pool = tempers(player);
				double blood = MovesetFixtures.blood(player);
				helper.assertTrue(FormFlick.press(player) && holdsHarpoon(player), "G did not flick the harpoon out with " + temper);
				helper.assertTrue(pool.equals(tempers(player)), "the harpoon's flick with " + temper + " burned Temper: "
						+ pool + " -> " + tempers(player));
				helper.assertTrue(MovesetFixtures.blood(player) < blood, "the harpoon's flick with " + temper + " paid no blood");
			}
		}
		helper.succeed();
	}

	// ── The strokes ──

	/** A husk standing still at relative {@code x}, {@code z} with {@code health}, its knockback resisted. */
	private static Husk heldHusk(GameTestHelper helper, double x, double z, double health) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, x, z);
		husk.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
		husk.setHealth((float) health);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	/** {@code player} stands at relative {@code x}, {@code z} facing north (toward -Z). */
	private static void faceNorth(GameTestHelper helper, ServerPlayer player, double x, double z) {
		Vec3 stand = MovesetFixtures.feet(helper, x, z);
		player.setPos(stand.x, stand.y, stand.z);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		player.setXRot(0.0F);
		player.setOldPosAndRot();
	}

	/** The school states {@code body} carries, by name; empty when it carries none. */
	private static List<String> statesOn(LivingEntity body) {
		List<String> states = new ArrayList<>();
		for (SchoolState state : SchoolState.values()) if (SchoolStates.has(body, state)) states.add(state.name());
		return states;
	}

	/**
	 * The harpoon is a plain weapon (the owner, 2026-12-11): with Lux (the Spear's Temper) or Ferric at the Cradle its
	 * strokes and its thrown head carry no school, so a jab and a thrown hit land and leave no school state. A Living Spear
	 * jab in the same room proves the state checked is the one the Spear lays. A husk, so no sun burns it.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 240)
	public static void harpoonHitsCarryNoTemperWhateverTheCradleHolds(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer luxCaptured = CapturedPlayer.create(helper);
		CapturedPlayer ferricCaptured = CapturedPlayer.create(helper);
		CapturedPlayer spearCaptured = CapturedPlayer.create(helper);
		ServerPlayer lux = luxCaptured.player;
		ready(lux, EnumBloodTemper.LUX, true, LivingStaffWeaponFormRules.CONJURE_SPEAR);
		helper.assertTrue(FormFlick.press(lux) && holdsHarpoon(lux), "G did not flick the harpoon out with Lux");
		SchoolHitContext luxHit = SchoolDamage.weaponContext(lux, lux.getMainHandItem());
		helper.assertTrue(luxHit == null, "with Lux at the Cradle the harpoon's hit carries " + (luxHit == null ? null : luxHit.primary()));

		ServerPlayer ferric = ferricCaptured.player;
		ready(ferric, EnumBloodTemper.FERRIC, true);
		helper.assertTrue(FormFlick.press(ferric) && holdsHarpoon(ferric), "G did not flick the harpoon out with Ferric");
		SchoolHitContext ferricHit = SchoolDamage.weaponContext(ferric, ferric.getMainHandItem());
		helper.assertTrue(ferricHit == null, "with Ferric at the Cradle the harpoon's hit carries "
				+ (ferricHit == null ? null : ferricHit.primary()));
		helper.assertTrue(TemperWeaponHelper.getWeaponTemper(ferric.getMainHandItem()).isEmpty()
				&& TemperWeaponHelper.getWeaponSecondaryTemper(ferric.getMainHandItem()).isEmpty(), "the harpoon has a Temper");

		ServerPlayer spear = spearCaptured.player;
		ready(spear, EnumBloodTemper.LUX, false, LivingStaffWeaponFormRules.CONJURE_SPEAR);
		helper.assertTrue(FormFlick.press(spear) && spear.getMainHandItem().is(ItemInit.living_spear.get()),
				"G did not flick the Living Spear out with Lux");

		faceNorth(helper, lux, 4.5D, 7.5D);
		faceNorth(helper, spear, 14.5D, 7.5D);
		Husk jabbed = heldHusk(helper, 4.5D, 5.0D, BODY_HEALTH);
		Husk spearJabbed = heldHusk(helper, 14.5D, 5.0D, BODY_HEALTH);
		Husk thrownAt = heldHusk(helper, 9.5D, 1.5D, BODY_HEALTH);
		WeaponArtService.press(lux);
		helper.assertTrue(LivingHarpoonArtRules.JAB.id().equals(WeaponArtService.playing(lux)),
				"a press did not start the harpoon's jab: " + WeaponArtService.playing(lux));
		WeaponArtService.press(spear);
		helper.assertTrue(WeaponArtService.playing(spear) != null, "a press did not start the Spear's stroke");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(lux) && !WeaponArtService.busy(spear),
						"a jab is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(jabbed.getHealth() < BODY_HEALTH, "the harpoon's jab did not land on the husk");
					helper.assertTrue(statesOn(jabbed).isEmpty(), "the harpoon's jab left " + statesOn(jabbed));
					helper.assertTrue(spearJabbed.getHealth() < BODY_HEALTH, "the Spear's jab did not land on its husk");
					helper.assertTrue(SchoolStates.has(spearJabbed, SchoolState.ILLUMINATED),
							"the Spear's jab left no Illuminated, so the check proves nothing: " + statesOn(spearJabbed));
					MovesetFixtures.aim(lux, MovesetFixtures.feet(helper, 9.5D, 9.5D), thrownAt.getBoundingBox().getCenter());
					helper.assertTrue(HarpoonHeads.throwHead(lux, 1.0F), "the head was not thrown");
				})
				.thenWaitUntil(() -> helper.assertTrue(stateOf(lux) == HarpoonHeadEntity.State.LODGED_BODY
						&& HarpoonHeads.headOf(lux).lodgedInId() == thrownAt.getId(), "the head has not lodged in the husk"))
				.thenExecute(() -> {
					helper.assertTrue(thrownAt.getHealth() < BODY_HEALTH, "the thrown head did no harm");
					helper.assertTrue(statesOn(thrownAt).isEmpty(), "the thrown head left " + statesOn(thrownAt));
					HarpoonHeads.recall(lux);
					jabbed.discard();
					spearJabbed.discard();
					thrownAt.discard();
					luxCaptured.close();
					ferricCaptured.close();
					spearCaptured.close();
				})
				.thenSucceed();
	}

	// ── Never a memory ──

	/** A player who knows every registered memory still has no harpoon to equip, select or weave. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theHarpoonIsOnNoMemorySurface(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, BLOOD, null);
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			List<String> keys = new ArrayList<>();
			for (var holder : ManipulationInit.MANIPS.getEntries()) {
				known.getKnownManips().put(holder.get(), new ManipLevel(1, 0));
				keys.add(holder.get().getName());
			}
			helper.assertTrue(keys.contains(LivingStaffWeaponFormRules.CONJURE_HARPOON), "the harpoon's form is not registered");
			helper.assertTrue(!ReliquaryPool.carried(keys).contains(LivingStaffWeaponFormRules.CONJURE_HARPOON),
					"the Reliquary can equip the harpoon");
			helper.assertTrue(!ReliquaryPool.kind(ManipulationInit.getByName(LivingStaffWeaponFormRules.CONJURE_HARPOON)).equippable(),
					"the harpoon is something to equip");
			helper.assertTrue(LivingStaffWeaponFormRules.isFittingForm(LivingStaffWeaponFormRules.CONJURE_HARPOON),
					"the harpoon is not marked as a form nobody learns");
		}
		helper.succeed();
	}

	// ── The thrown head (Task 3) ──

	/** The harpoon flicked out with plain blood at the Cradle, the player standing at {@code feet} looking at {@code at}. */
	private static ServerPlayer harpooner(GameTestHelper helper, CapturedPlayer captured, Vec3 feet, Vec3 at) {
		ServerPlayer player = captured.player;
		ready(player, null, true);
		helper.assertTrue(FormFlick.press(player) && holdsHarpoon(player), "G did not flick the harpoon out");
		MovesetFixtures.aim(player, feet, at);
		return player;
	}

	/** What the owner's client does with the motion the server gave it: the body moves by it. */
	private static void step(ServerPlayer player) {
		player.move(MoverType.SELF, player.getDeltaMovement());
	}

	private static HarpoonHeadEntity.State stateOf(ServerPlayer player) {
		HarpoonHeadEntity head = HarpoonHeads.headOf(player);
		return head == null ? null : head.state();
	}

	/** A stone wall across the room at relative {@code x}, from the floor to y 5, z 0 to {@code zMax}. */
	private static void wall(GameTestHelper helper, int x, int zMax) {
		for (int z = 0; z <= zMax; z++) {
			for (int y = 1; y <= 5; y++) helper.getLevel().setBlock(MovesetFixtures.at(helper, x, y, z), Blocks.STONE.defaultBlockState(), 2);
		}
	}

	/** A husk standing still at relative {@code x}, {@code z}: no walking of its own, so only the chain moves it. */
	private static Husk standingHusk(GameTestHelper helper, double x, double z) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, x, z);
		husk.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
		husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
		// Hardy enough to outlast the thrown hit, light enough for the mass to move.
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HAULED_HEALTH);
		husk.setHealth((float) HAULED_HEALTH);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	/** The point a throw aims at on a wall's face at relative {@code x}, level with the player's eyes. */
	private static Vec3 wallFace(GameTestHelper helper, ServerPlayer player, int x, double z) {
		Vec3 base = MovesetFixtures.feet(helper, x, z);
		return new Vec3(base.x, MovesetFixtures.feet(helper, 0, 0).y + player.getEyeHeight(), base.z);
	}

	/** The player's real water state, as their own tick would set it. */
	private static void settleInWater(ServerPlayer player) {
		try {
			Method update = Entity.class.getDeclaredMethod("updateInWaterStateAndDoFluidPushing");
			update.setAccessible(true);
			update.invoke(player);
		} catch (ReflectiveOperationException exception) {
			throw new IllegalStateException("Could not update the player's water state", exception);
		}
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aBlockHitDragsThePlayerToTheBlock(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D), wallFace(helper, captured.player, 12, 3.5D));
		ItemStack harpoon = player.getMainHandItem();
		harpoon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		helper.assertTrue(player.isUsingItem(), "the use did not start the draw");
		harpoon.releaseUsing(helper.getLevel(), player, harpoon.getUseDuration(player) - HarpoonRules.MIN_DRAW_TICKS);
		player.stopUsingItem();
		helper.assertTrue(HarpoonHeads.headOf(player) != null, "the release threw no head");
		double face = MovesetFixtures.feet(helper, 12, 0).x;
		boolean[] lodged = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (HarpoonHeads.headOf(player) != null) {
						lodged[0] |= stateOf(player) == HarpoonHeadEntity.State.LODGED_BLOCK;
						step(player);
					}
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out");
				})
				.thenExecute(() -> {
					helper.assertTrue(lodged[0], "the head never lodged in the wall");
					helper.assertTrue(face - player.getX() <= 2.0D, "the drag left the player " + (face - player.getX())
							+ " blocks from the wall");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aCreatureHitWaitsThenASecondUseDragsItIn(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D),
				husk.getBoundingBox().getCenter());
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		double[] lodgedAt = {0.0D};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY
						&& HarpoonHeads.headOf(player).lodgedInId() == husk.getId(), "the head has not lodged in the husk"))
				.thenExecute(() -> {
					helper.assertTrue(husk.getHealth() < HAULED_HEALTH, "the head's hit did no harm");
					lodgedAt[0] = husk.distanceTo(player);
				})
				.thenIdle(10)
				.thenExecute(() -> {
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY, "the head let go before the second use");
					helper.assertTrue(husk.distanceTo(player) >= lodgedAt[0] - 0.1D, "the husk came in before the second use: "
							+ lodgedAt[0] + " -> " + husk.distanceTo(player));
					ItemStack harpoon = player.getMainHandItem();
					harpoon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
					helper.assertTrue(!player.isUsingItem(), "the second use drew a throw instead of pulling");
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.HAULING, "the second use did not start the drag");
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					helper.assertTrue(husk.distanceTo(player) <= 2.5D, "the husk ended " + husk.distanceTo(player)
							+ " blocks from the player");
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aBodyTooHeavyPullsThePlayerToIt(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		IronGolem golem = EntityType.IRON_GOLEM.create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, 11.5D, 3.5D);
		golem.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
		golem.setNoAi(true);
		helper.getLevel().addFreshEntity(golem);
		helper.assertTrue(!WokenForce.movable(golem), "the mass rule would move an iron golem");
		CapturedPlayer captured = CapturedPlayer.create(helper);
		Vec3 start = MovesetFixtures.feet(helper, 3.5D, 3.5D);
		ServerPlayer player = harpooner(helper, captured, start, golem.getBoundingBox().getCenter());
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		Vec3 golemAt = golem.position();
		boolean[] lodged = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (HarpoonHeads.headOf(player) != null) {
						lodged[0] |= stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY;
						step(player);
					}
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out");
				})
				.thenExecute(() -> {
					helper.assertTrue(lodged[0], "the head never lodged in the golem");
					helper.assertTrue(player.position().distanceTo(start) > 3.0D, "the player was not pulled to the golem");
					helper.assertTrue(golem.position().distanceTo(golemAt) < 0.3D, "the golem moved "
							+ golem.position().distanceTo(golemAt));
					golem.discard();
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void landRangeIsAThirdOfWaterRange(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 31, 11, 23);
		// A glass tank of still water, z 13 to 19, x 1 to 25, up to y 8.
		for (int x = 0; x <= 26; x++) {
			for (int z = 12; z <= 20; z++) {
				for (int y = 1; y <= 8; y++) {
					boolean edge = x == 0 || x == 26 || z == 12 || z == 20;
					helper.getLevel().setBlock(MovesetFixtures.at(helper, x, y, z),
							(edge ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2);
				}
			}
		}
		CapturedPlayer landCaptured = CapturedPlayer.create(helper);
		CapturedPlayer waterCaptured = CapturedPlayer.create(helper);
		Vec3 landFeet = MovesetFixtures.feet(helper, 1.5D, 4.5D).add(0.0D, 4.0D, 0.0D);
		ServerPlayer land = harpooner(helper, landCaptured, landFeet, landFeet.add(10.0D, eyeHeight(landCaptured), 0.0D));
		Vec3 waterFeet = MovesetFixtures.feet(helper, 1.5D, 16.5D).add(0.0D, 2.0D, 0.0D);
		ServerPlayer water = harpooner(helper, waterCaptured, waterFeet, waterFeet.add(10.0D, eyeHeight(waterCaptured), 0.0D));
		settleInWater(land);
		settleInWater(water);
		helper.assertTrue(!land.isInWater() && water.isInWater(), "the lanes are not land and water");
		helper.assertTrue(HarpoonHeads.throwHead(land, 1.0F) && HarpoonHeads.throwHead(water, 1.0F), "a head was not thrown");
		Vec3 landFrom = HarpoonHeads.headOf(land).position();
		Vec3 waterFrom = HarpoonHeads.headOf(water).position();
		double[] landFarthest = {0.0D};
		helper.startSequence()
				.thenWaitUntil(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(land);
					if (head != null) landFarthest[0] = Math.max(landFarthest[0], head.position().distanceTo(landFrom));
					helper.assertTrue(head == null || head.state() == HarpoonHeadEntity.State.REELING, "the land head is still flying");
				})
				.thenExecute(() -> helper.assertTrue(landFarthest[0] <= HarpoonRules.LAND_RANGE + 0.01D
						&& landFarthest[0] >= HarpoonRules.LAND_RANGE - 1.0D, "the land head turned at " + landFarthest[0]))
				.thenWaitUntil(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(water);
					helper.assertTrue(head != null && head.state() == HarpoonHeadEntity.State.FLYING
							&& head.position().distanceTo(waterFrom) > HarpoonRules.LAND_RANGE + 1.0D,
							"the water head has not flown past the land range");
				})
				.thenExecute(() -> {
					HarpoonHeads.recall(water);
					landCaptured.close();
					waterCaptured.close();
				})
				.thenSucceed();
	}

	/** Eye height, so a look aimed level from the feet's height plus this goes straight out. */
	private static double eyeHeight(CapturedPlayer captured) {
		return captured.player.getEyeHeight();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void theChainIsPaidByTheBlock(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		// 10.4 blocks from the eyes to the wall's face: ten whole blocks of chain.
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 1.6D, 3.5D),
				wallFace(helper, captured.player, 12, 3.5D));
		double before = MovesetFixtures.blood(player);
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BLOCK, "the head has not lodged"))
				.thenIdle(2)
				.thenExecute(() -> {
					double paid = before - MovesetFixtures.blood(player);
					helper.assertTrue(Math.abs(paid - 10 * HarpoonRules.CHAIN_ML_PER_BLOCK) <= 5.0D,
							"ten blocks of chain cost " + paid + " mL");
					HarpoonHeads.recall(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void theChainStopsWhenBloodRunsOut(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		Vec3 feet = MovesetFixtures.feet(helper, 1.5D, 3.5D).add(0.0D, 3.0D, 0.0D);
		ServerPlayer player = harpooner(helper, captured, feet, feet.add(10.0D, eyeHeight(captured), 0.0D));
		HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(12.0D);
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		double[] farthest = {0.0D};
		double[] least = {12.0D};
		boolean[] reeled = {false};
		helper.startSequence()
				.thenWaitUntil(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(player);
					least[0] = Math.min(least[0], MovesetFixtures.blood(player));
					if (head != null) {
						farthest[0] = Math.max(farthest[0], head.position().distanceTo(HarpoonHeadEntity.chainAnchor(player)));
						reeled[0] |= head.state() == HarpoonHeadEntity.State.REELING;
					}
					helper.assertTrue(head == null, "the head is still out");
				})
				.thenExecute(() -> {
					helper.assertTrue(reeled[0], "the head never reeled");
					helper.assertTrue(farthest[0] <= 3.0D + 1.0E-3D, "the head flew " + farthest[0] + " blocks on 12 mL");
					helper.assertTrue(least[0] >= 2.0D - 1.0E-6D, "the chain drew blood down to " + least[0] + " mL");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void leftClickRecallsAndStartsNoStroke(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D),
				wallFace(helper, captured.player, 12, 3.5D));
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		helper.startSequence()
				// The player is never moved here, so the drag to the wall never completes.
				.thenWaitUntil(() -> helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BLOCK, "the head has not lodged"))
				.thenExecute(() -> {
					WeaponArtService.press(player);
					helper.assertTrue(!WeaponArtService.busy(player), "the press started a stroke: " + WeaponArtService.playing(player));
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.REELING, "the press did not reel the head");
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					helper.assertTrue(!WeaponArtService.busy(player), "a stroke is playing after the recall");
					helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "the recall left the player moving");
					captured.close();
				})
				.thenSucceed();
	}

	/** Review Focus 1: flicking back, dropping the harpoon or dying mid-drag takes the head and stops the drag. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void theHeadDiesWithItsOwnersState(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 20);
		wall(helper, 12, 20);
		CapturedPlayer[] captured = {CapturedPlayer.create(helper), CapturedPlayer.create(helper), CapturedPlayer.create(helper)};
		ServerPlayer[] players = new ServerPlayer[3];
		for (int i = 0; i < 3; i++) {
			double z = 3.5D + 7.0D * i;
			players[i] = harpooner(helper, captured[i], MovesetFixtures.feet(helper, 3.5D, z), wallFace(helper, captured[i].player, 12, z));
		}
		long flickedAt = helper.getLevel().getGameTime();
		for (ServerPlayer player : players) helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "a head was not thrown");
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (ServerPlayer player : players) {
						helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BLOCK, "a head has not lodged");
						helper.assertTrue(player.getDeltaMovement().lengthSqr() > 0.01D, "a drag is not running");
					}
					helper.assertTrue(helper.getLevel().getGameTime() - flickedAt >= FormFlickRules.LOCKOUT_TICKS, "the lockout is still running");
				})
				.thenExecute(() -> {
					helper.assertTrue(FormFlick.press(players[0]) && players[0].getMainHandItem().is(ItemInit.living_staff.get()),
							"the harpoon was not flicked back");
					players[1].setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					players[2].setHealth(0.0F);
				})
				.thenWaitUntil(() -> {
					for (ServerPlayer player : players) helper.assertTrue(HarpoonHeads.headOf(player) == null, "a head outlived its owner's state");
				})
				.thenIdle(3)
				.thenExecute(() -> {
					String[] cases = {"the flick back", "the drop", "the death"};
					for (int i = 0; i < 3; i++) {
						helper.assertTrue(players[i].getDeltaMovement().lengthSqr() < 1.0E-6D, "after " + cases[i]
								+ " the drag still moves the player: " + players[i].getDeltaMovement());
					}
					for (CapturedPlayer each : captured) each.close();
				})
				.thenSucceed();
	}

	/** Review Focus 2: a body that vanishes mid-drag lets the head go home, and the player is never drawn after it. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aLodgedCreatureThatVanishesReelsTheHead(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		Vec3 start = MovesetFixtures.feet(helper, 3.5D, 3.5D);
		ServerPlayer player = harpooner(helper, captured, start, husk.getBoundingBox().getCenter());
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		long[] vanishedAt = {0L};
		boolean[] reeled = {false};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY, "the head has not lodged"))
				.thenExecute(() -> helper.assertTrue(HarpoonHeads.pull(player), "the pull did not start"))
				.thenIdle(3)
				.thenExecute(() -> {
					husk.discard();
					vanishedAt[0] = helper.getLevel().getGameTime();
				})
				.thenWaitUntil(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(player);
					if (head != null) reeled[0] |= head.state() == HarpoonHeadEntity.State.REELING;
					step(player);
					helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "the player is being drawn after the husk");
					helper.assertTrue(head == null, "the head is still out");
				})
				.thenExecute(() -> {
					helper.assertTrue(reeled[0], "the head never reeled");
					helper.assertTrue(helper.getLevel().getGameTime() - vanishedAt[0] <= 40, "the head took "
							+ (helper.getLevel().getGameTime() - vanishedAt[0]) + " ticks to come home");
					helper.assertTrue(player.position().distanceTo(start) < 1.0E-6D, "the player moved toward the husk's old place");
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void sneakUseIsStillTheGuardWhileTheHeadIsLodged(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D),
				husk.getBoundingBox().getCenter());
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY, "the head has not lodged"))
				.thenExecute(() -> {
					player.setShiftKeyDown(true);
					player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
					helper.assertTrue(FormGuard.holding(player), "sneak and use did not raise the guard");
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY, "sneak and use pulled the husk");
				})
				.thenIdle(2)
				.thenExecute(() -> {
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BODY, "the guard let the head go");
					player.stopUsingItem();
					player.setShiftKeyDown(false);
					HarpoonHeads.recall(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	// ── The head's limits (final review, F1 and F2) ──

	/** A husk lodged and waiting for the second use, the player at relative 3.5, 3.5. */
	private static ServerPlayer lodgedInHusk(GameTestHelper helper, CapturedPlayer captured, Husk husk) {
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D), husk.getBoundingBox().getCenter());
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		return player;
	}

	private static boolean lodgedIn(ServerPlayer player, Entity body) {
		HarpoonHeadEntity head = HarpoonHeads.headOf(player);
		return head != null && head.state() == HarpoonHeadEntity.State.LODGED_BODY && head.lodgedInId() == body.getId();
	}

	/** F1 (a): a lodged body that blinks away is let go at once, and the jump costs no chain. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aTeleportingLodgedBodyLetsTheHeadGoWithoutCharge(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = lodgedInHusk(helper, captured, husk);
		double[] before = {0.0D};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lodgedIn(player, husk), "the head has not lodged in the husk"))
				.thenExecute(() -> {
					before[0] = MovesetFixtures.blood(player);
					husk.teleportTo(husk.getX(), husk.getY() + HarpoonRules.TELEPORT_JUMP + 2.0D, husk.getZ());
				})
				.thenWaitUntil(() -> helper.assertTrue(MovesetFixtures.blood(player) != before[0] || !lodgedIn(player, husk),
						"the head has neither charged nor let go"))
				.thenExecute(() -> {
					helper.assertTrue(MovesetFixtures.blood(player) == before[0], "the jump cost "
							+ (before[0] - MovesetFixtures.blood(player)) + " mL of chain");
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.REELING, "the head did not reel: " + stateOf(player));
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** F1 (b): a thrower who leaves a lodged head far behind lets it go, and pays for no chain past the range. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aLodgedChainPastItsRangeLetsGo(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = lodgedInHusk(helper, captured, husk);
		double[] before = {0.0D};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lodgedIn(player, husk), "the head has not lodged in the husk"))
				.thenExecute(() -> {
					before[0] = MovesetFixtures.blood(player);
					// Straight up, well past the land range and its margin.
					player.setPos(player.getX(), player.getY() + HarpoonRules.LAND_RANGE + HarpoonRules.LEASH_MARGIN + 6.0D, player.getZ());
				})
				.thenWaitUntil(() -> helper.assertTrue(MovesetFixtures.blood(player) != before[0] || !lodgedIn(player, husk),
						"the head has neither charged nor let go"))
				.thenExecute(() -> {
					helper.assertTrue(MovesetFixtures.blood(player) == before[0], "the chain past the range cost "
							+ (before[0] - MovesetFixtures.blood(player)) + " mL");
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.REELING, "the head did not reel: " + stateOf(player));
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** F1 (c): a head lodged in a body and never pulled gives up after the flight's own wait. */
	@GameTest(template = EMPTY, timeoutTicks = 320)
	public static void aLodgedHeadGivesUpAfterItsWait(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		Husk husk = standingHusk(helper, 11.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = lodgedInHusk(helper, captured, husk);
		long[] lodgedAt = {0L};
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(lodgedIn(player, husk), "the head has not lodged in the husk"))
				.thenExecute(() -> lodgedAt[0] = helper.getLevel().getGameTime())
				.thenWaitUntil(() -> helper.assertTrue(!lodgedIn(player, husk), "the head is still waiting in the husk"))
				.thenExecute(() -> {
					long waited = helper.getLevel().getGameTime() - lodgedAt[0];
					helper.assertTrue(waited >= HarpoonRules.GIVE_UP_TICKS && waited <= HarpoonRules.GIVE_UP_TICKS + 4,
							"the head gave up after " + waited + " ticks");
					helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.REELING, "the head did not reel: " + stateOf(player));
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head is still out"))
				.thenExecute(() -> {
					husk.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** F1 (d): a heavy body that dies, is discarded or blinks away mid-drag stops the drag where the player is. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aHeavyBodyThatVanishesStopsDraggingThePlayer(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 20);
		CapturedPlayer[] captured = {CapturedPlayer.create(helper), CapturedPlayer.create(helper), CapturedPlayer.create(helper)};
		IronGolem[] golems = new IronGolem[3];
		ServerPlayer[] players = new ServerPlayer[3];
		for (int i = 0; i < 3; i++) {
			double z = 3.5D + 7.0D * i;
			IronGolem golem = EntityType.IRON_GOLEM.create(helper.getLevel());
			Vec3 at = MovesetFixtures.feet(helper, 11.5D, z);
			golem.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
			golem.setNoAi(true);
			helper.getLevel().addFreshEntity(golem);
			golems[i] = golem;
			players[i] = harpooner(helper, captured[i], MovesetFixtures.feet(helper, 3.5D, z), golem.getBoundingBox().getCenter());
			helper.assertTrue(HarpoonHeads.throwHead(players[i], 1.0F), "a head was not thrown");
		}
		Vec3[] stoodAt = new Vec3[3];
		long[] vanishedAt = {0L};
		String[] cases = {"the death", "the discard", "the teleport"};
		helper.startSequence()
				.thenWaitUntil(() -> {
					for (int i = 0; i < 3; i++) {
						helper.assertTrue(lodgedIn(players[i], golems[i]), "a head has not lodged in its golem");
						helper.assertTrue(players[i].getDeltaMovement().lengthSqr() > 0.01D, "a drag is not running");
					}
				})
				.thenExecute(() -> {
					for (int i = 0; i < 3; i++) stoodAt[i] = players[i].position();
					golems[0].kill();
					golems[1].discard();
					golems[2].teleportTo(golems[2].getX(), golems[2].getY() + HarpoonRules.TELEPORT_JUMP + 2.0D, golems[2].getZ());
					vanishedAt[0] = helper.getLevel().getGameTime();
				})
				.thenWaitUntil(() -> {
					// From the tick after the vanishing on (this wait first runs in the same tick, after the heads moved).
					if (helper.getLevel().getGameTime() > vanishedAt[0]) for (ServerPlayer player : players) step(player);
					for (int i = 0; i < 3; i++) {
						helper.assertTrue(stateOf(players[i]) == null || stateOf(players[i]) == HarpoonHeadEntity.State.REELING,
								"after " + cases[i] + " the head still holds");
					}
				})
				.thenExecute(() -> {
					long took = helper.getLevel().getGameTime() - vanishedAt[0];
					helper.assertTrue(took <= 3, "the heads took " + took + " ticks to let go");
					for (int i = 0; i < 3; i++) {
						helper.assertTrue(players[i].getDeltaMovement().lengthSqr() < 1.0E-6D, "after " + cases[i]
								+ " the drag still moves the player: " + players[i].getDeltaMovement());
						step(players[i]);
						helper.assertTrue(players[i].position().distanceTo(stoodAt[i]) < 1.0E-6D, "after " + cases[i]
								+ " the player moved " + players[i].position().distanceTo(stoodAt[i]) + " blocks");
					}
				})
				.thenWaitUntil(() -> {
					for (ServerPlayer player : players) helper.assertTrue(HarpoonHeads.headOf(player) == null, "a head is still out");
				})
				.thenExecute(() -> {
					for (IronGolem golem : golems) if (!golem.isRemoved()) golem.discard();
					for (CapturedPlayer each : captured) each.close();
				})
				.thenSucceed();
	}

	/** A head lodged in a wall at relative x 12, dragging a player who is never moved. */
	private static ServerPlayer draggedToWall(GameTestHelper helper, CapturedPlayer captured) {
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D), wallFace(helper, captured.player, 12, 3.5D));
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		return player;
	}

	private static void awaitDrag(GameTestHelper helper, ServerPlayer player) {
		helper.assertTrue(stateOf(player) == HarpoonHeadEntity.State.LODGED_BLOCK, "the head has not lodged");
		helper.assertTrue(player.getDeltaMovement().lengthSqr() > 0.01D, "the drag is not running");
	}

	/** F2: leaving the server takes the head and its table entry, and stops the drag. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void logoutRemovesTheHeadAndTheSessionEntry(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = draggedToWall(helper, captured);
		HarpoonHeadEntity[] head = {null};
		helper.startSequence()
				.thenWaitUntil(() -> awaitDrag(helper, player))
				.thenExecute(() -> {
					head[0] = HarpoonHeads.headOf(player);
					TransientServerStateEvents.endPlayerSession(player);
					helper.assertTrue(head[0].isRemoved(), "the head outlived the logout");
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the table still holds the head");
					helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "the drag still moves the player");
					captured.close();
				})
				.thenSucceed();
	}

	/** F2: a head left in another level is dropped by the owner's own tick, so the owner may throw again. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aHeadInAnotherLevelIsDroppedSoTheOwnerCanThrowAgain(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = draggedToWall(helper, captured);
		helper.startSequence()
				.thenWaitUntil(() -> awaitDrag(helper, player))
				.thenExecute(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(player);
					// The owner passed a portal; the head, in a chunk nobody ticks now, never ran its own tick.
					player.setServerLevel(helper.getLevel().getServer().getLevel(Level.NETHER));
					HarpoonHeads.ownerTick(player);
					player.setServerLevel(helper.getLevel());
					helper.assertTrue(head.isRemoved(), "the head left behind is still in the world");
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the table still holds the head left behind");
					helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "the drag still moves the player");
					helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the owner cannot throw again");
					HarpoonHeads.recall(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the second head is still out"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** F2: a head unloaded with its chunk (which skips {@code remove}) still stops the drag and leaves the table. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void anUnloadedHeadStopsItsDrag(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		wall(helper, 12, 6);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = draggedToWall(helper, captured);
		helper.startSequence()
				.thenWaitUntil(() -> awaitDrag(helper, player))
				.thenExecute(() -> {
					HarpoonHeadEntity head = HarpoonHeads.headOf(player);
					head.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
					helper.assertTrue(player.getDeltaMovement().lengthSqr() < 1.0E-6D, "the unload left the drag moving the player: "
							+ player.getDeltaMovement());
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the table still holds the unloaded head");
					helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the owner cannot throw again");
					HarpoonHeads.recall(player);
				})
				.thenWaitUntil(() -> helper.assertTrue(HarpoonHeads.headOf(player) == null, "the second head is still out"))
				.thenExecute(captured::close)
				.thenSucceed();
	}

	// ── The Long Dive (Task 4) ──

	/** Degree 3, active blood, The Reef Watch reported when {@code reported}: a player a Voyager may offer the Long Dive. */
	private static ServerPlayer diver(CapturedPlayer captured, boolean reported) {
		ServerPlayer player = captured.player;
		MovesetFixtures.prepare(player, BLOOD, null);
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(3);
		if (reported) {
			CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
			CompoundTag reefWatch = new CompoundTag();
			reefWatch.putBoolean("Observed", true);
			reefWatch.putBoolean("Reported", true);
			persisted.put("hemomancy:voyager_introduction", reefWatch);
			player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
		}
		return player;
	}

	/** A Voyager standing still beside {@code player}. */
	private static HarbingerVoyagerEntity voyagerBeside(GameTestHelper helper, ServerPlayer player) {
		HarbingerVoyagerEntity voyager = EntityInit.harbinger_voyager.get().create(helper.getLevel());
		voyager.setNoAi(true);
		voyager.moveTo(player.getX() + 1.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(voyager);
		return voyager;
	}

	/**
	 * A glass tank of still water over a stone floor, x 0 to 26, z 0 to 8, water from y 1 to 5, with a dry stone strip
	 * at z 10 to 14 beside it.
	 */
	private static void tank(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 26, 8, 14);
		for (int x = 0; x <= 26; x++) {
			for (int z = 0; z <= 8; z++) {
				for (int y = 1; y <= 5; y++) {
					boolean edge = x == 0 || x == 26 || z == 0 || z == 8;
					helper.getLevel().setBlock(MovesetFixtures.at(helper, x, y, z), (edge ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), 2);
				}
			}
		}
	}

	/** A still Mnemonic Whale in the tank at relative {@code x}, {@code z}, a block off the floor. */
	private static MnemonicWhaleEntity whaleAt(GameTestHelper helper, double x, double z) {
		MnemonicWhaleEntity whale = EntityInit.mnemonic_whale.get().create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, x, z).add(0.0D, 1.0D, 0.0D);
		whale.moveTo(at.x, at.y, at.z, 90.0F, 0.0F);
		whale.setNoAi(true);
		helper.getLevel().addFreshEntity(whale);
		return whale;
	}

	/** Puts {@code player} at relative {@code x}, {@code z} ({@code lift} above the floor) and settles their water state. */
	private static void standAt(GameTestHelper helper, ServerPlayer player, double x, double z, double lift) {
		Vec3 at = MovesetFixtures.feet(helper, x, z).add(0.0D, lift, 0.0D);
		player.setPos(at.x, at.y, at.z);
		player.setOldPosAndRot();
		settleInWater(player);
	}

	private static ItemStack blankCylinders(int count) {
		return new ItemStack(ItemInit.ambergris_cylinder.get(), count);
	}

	private static int count(ServerPlayer player, java.util.function.Predicate<ItemStack> match) {
		int total = 0;
		for (ItemStack stack : player.getInventory().items) if (match.test(stack)) total += stack.getCount();
		for (ItemStack stack : player.getInventory().offhand) if (match.test(stack)) total += stack.getCount();
		return total;
	}

	private static int blanks(ServerPlayer player) {
		return count(player, LongDive::blankAmbergris);
	}

	private static int songs(ServerPlayer player) {
		return count(player, stack -> AncientRecordings.get(stack) == AncientRecordings.WHALE_SONG);
	}

	private static int charms(ServerPlayer player) {
		return count(player, stack -> stack.is(ItemInit.whalesong_scrimshaw.get()));
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theVoyagerOffersOnlyAfterTheReefWatchIsReported(GameTestHelper helper) {
		try (CapturedPlayer early = CapturedPlayer.create(helper); CapturedPlayer reported = CapturedPlayer.create(helper)) {
			ServerPlayer before = diver(early, false);
			helper.assertTrue(!LongDive.canOffer(before), "the Long Dive was offered before The Reef Watch was reported");
			helper.assertTrue(!LongDive.progress(before).offered(), "the ledger shows an offer before The Reef Watch");
			ServerPlayer after = diver(reported, true);
			helper.assertTrue(LongDive.canOffer(after), "the Long Dive was not offered once The Reef Watch was reported");
			helper.assertTrue(LongDive.progress(after).offered() && !LongDive.progress(after).accepted(),
					"the ledger reads " + LongDive.progress(after));
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void acceptingOwesOneBlankAmbergrisCylinder(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			helper.assertTrue(LongDive.accept(player, voyager), "the Voyager did not give the Long Dive");
			helper.assertTrue(blanks(player) == 1, "accepting gave " + blanks(player) + " blank cylinders");
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).accepted() && !LongDive.canOffer(player),
					"accepting did not record the quest as taken");
			helper.assertTrue(!LongDive.accept(player, voyager), "the Long Dive was accepted twice");
			helper.assertTrue(blanks(player) == 1, "a second accept gave another cylinder: " + blanks(player));
			voyager.discard();
		}
		helper.succeed();
	}

	/** Review Focus 5: a stack of two blank cylinders carves exactly one. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void swimmingBesideAWhaleCarvesOneCylinder(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HemoCapabilityAccess.whaleSong(player).setAccepted(true);
			player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(2));
			standAt(helper, player, 3.5D, 4.5D, 1.0D);
			helper.assertTrue(player.isInWater(), "the diver is not in the water");
			HemoCapabilityAccess.whaleSong(player).setRecordTicks(WhaleSongRules.RECORD_TICKS - 40);
			LongDive.recordStep(player);
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).recordTicks() == WhaleSongRules.RECORD_TICKS - 20,
					"a second beside the whale counted " + HemoCapabilityAccess.whaleSong(player).recordTicks());
			helper.assertTrue(!HemoCapabilityAccess.whaleSong(player).recorded(), "the song carved a second early");
			LongDive.recordStep(player);
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).recorded(), "the song never carved");
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).recordTicks() == 0, "the counter was not reset");
			helper.assertTrue(blanks(player) == 1 && songs(player) == 1, "the diver holds " + blanks(player)
					+ " blank and " + songs(player) + " whale-song cylinders");
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void recordingStopsOutOfWaterOrOutOfRange(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer nearCaptured = CapturedPlayer.create(helper);
				CapturedPlayer farCaptured = CapturedPlayer.create(helper);
				CapturedPlayer landCaptured = CapturedPlayer.create(helper)) {
			ServerPlayer near = diver(nearCaptured, true);
			ServerPlayer far = diver(farCaptured, true);
			ServerPlayer land = diver(landCaptured, true);
			for (ServerPlayer player : List.of(near, far, land)) {
				HemoCapabilityAccess.whaleSong(player).setAccepted(true);
				player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(1));
			}
			standAt(helper, near, 3.5D, 4.5D, 1.0D);
			standAt(helper, far, 23.5D, 4.5D, 1.0D);
			standAt(helper, land, 9.5D, 12.5D, 0.0D);
			helper.assertTrue(near.isInWater() && far.isInWater() && !land.isInWater(), "the lanes are not water, water and land");
			helper.assertTrue(far.distanceTo(whale) > 13.0D, "the far diver is only " + far.distanceTo(whale) + " blocks off");
			for (ServerPlayer player : List.of(near, far, land)) LongDive.recordStep(player);
			helper.assertTrue(HemoCapabilityAccess.whaleSong(near).recordTicks() == 20, "the near diver did not record");
			helper.assertTrue(HemoCapabilityAccess.whaleSong(far).recordTicks() == 0, "the diver 14 blocks off recorded");
			helper.assertTrue(HemoCapabilityAccess.whaleSong(land).recordTicks() == 0, "the player on land recorded");
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	/** Review Focus 5: nobody off the quest carves a cylinder or even gains the record. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aPlayerNotOnTheQuestRecordsNothing(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(1));
			standAt(helper, player, 3.5D, 4.5D, 1.0D);
			for (int i = 0; i < WhaleSongRules.RECORD_TICKS / 20 + 1; i++) LongDive.recordStep(player);
			helper.assertTrue(blanks(player) == 1 && songs(player) == 0, "a player off the quest carved a cylinder");
			helper.assertTrue(!HemoCapabilityAccess.hasWhaleSong(player) || HemoCapabilityAccess.whaleSong(player).recordTicks() == 0,
					"a player off the quest counted recording time");
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	/** A recorder who lost the carved cylinder before handing in records again, and keeps having heard it. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aLostRecordingCanBeCarvedAgain(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HemoCapabilityAccess.whaleSong(player).setAccepted(true);
			HemoCapabilityAccess.whaleSong(player).setRecorded(true);
			HemoCapabilityAccess.whaleSong(player).setHeard(true);
			player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(1));
			standAt(helper, player, 3.5D, 4.5D, 1.0D);
			helper.assertTrue(songs(player) == 0, "the diver still carries a song");
			HemoCapabilityAccess.whaleSong(player).setRecordTicks(WhaleSongRules.RECORD_TICKS - 20);
			LongDive.recordStep(player);
			helper.assertTrue(songs(player) == 1 && blanks(player) == 0, "a lost recording was not carved again: "
					+ songs(player) + " songs, " + blanks(player) + " blanks");
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).recorded() && HemoCapabilityAccess.whaleSong(player).heard(),
					"carving again lost Recorded or Heard");
			HemoCapabilityAccess.whaleSong(player).setRecordTicks(0);
			player.setItemInHand(InteractionHand.OFF_HAND, blankCylinders(1));
			for (int i = 0; i < 3; i++) LongDive.recordStep(player);
			helper.assertTrue(HemoCapabilityAccess.whaleSong(player).recordTicks() == 0,
					"a diver still carrying the song counted recording time");
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	/** Review Focus 5: two listeners at one Clairaudiograph; only the one on step 3 is credited. */
	@GameTest(template = EMPTY, timeoutTicks = 400)
	public static void playingTheSongCreditsEachEligibleListener(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 12, 6, 12);
		BlockPos machinePos = MovesetFixtures.at(helper, 6, 1, 6);
		helper.getLevel().setBlock(machinePos, BlockInit.clairaudiograph.get().defaultBlockState(), 3);
		CapturedPlayer listenerCaptured = CapturedPlayer.create(helper).joinLevel();
		CapturedPlayer strangerCaptured = CapturedPlayer.create(helper).joinLevel();
		ServerPlayer listener = diver(listenerCaptured, true);
		ServerPlayer stranger = diver(strangerCaptured, false);
		WhaleSongProgress progress = HemoCapabilityAccess.whaleSong(listener);
		progress.setAccepted(true);
		progress.setRecorded(true);
		standAt(helper, listener, 4.5D, 6.5D, 0.0D);
		standAt(helper, stranger, 8.5D, 6.5D, 0.0D);
		ClairaudiographBlockEntity machine = (ClairaudiographBlockEntity) helper.getLevel().getBlockEntity(machinePos);
		helper.assertTrue(machine != null, "no Clairaudiograph stands");
		machine.inventory.setStackInSlot(1, AncientRecordings.cylinder(AncientRecordings.WHALE_SONG));
		machine.startPlayback(false);
		helper.assertTrue(machine.playing() && machine.program() == AncientRecordings.WHALE_SONG, "the whale song did not play");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(HemoCapabilityAccess.whaleSong(listener).heard(), "the listener has not heard it"))
				.thenExecute(() -> {
					helper.assertTrue(machine.elapsed() >= WhaleSongPlayback.CREDIT_TICKS, "the listener was credited after "
							+ machine.elapsed() + " ticks");
					helper.assertTrue(!HemoCapabilityAccess.hasWhaleSong(stranger) || !HemoCapabilityAccess.whaleSong(stranger).heard(),
							"a player never offered the quest was credited");
					machine.stopPlayback();
					listenerCaptured.close();
					strangerCaptured.close();
				})
				.thenSucceed();
	}

	/** A diver on step 4: accepted, recorded, heard as asked, carrying one whale-song cylinder, a Voyager beside. */
	private static HarbingerVoyagerEntity readyToHandIn(GameTestHelper helper, ServerPlayer player, boolean heard) {
		WhaleSongProgress progress = HemoCapabilityAccess.whaleSong(player);
		progress.setAccepted(true);
		progress.setRecorded(true);
		progress.setHeard(heard);
		player.getInventory().add(AncientRecordings.cylinder(AncientRecordings.WHALE_SONG));
		return voyagerBeside(helper, player);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void handInBeforeHearingIsRefused(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HarbingerVoyagerEntity voyager = readyToHandIn(helper, player, false);
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.REFUSED, "a recording nobody heard was taken");
			helper.assertTrue(songs(player) == 1 && charms(player) == 0, "the refused hand-in changed the inventory");
			voyager.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void handInOwesTheCharmOnceAndCompletes(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HarbingerVoyagerEntity voyager = readyToHandIn(helper, player, true);
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.FIRST, "the first hand-in was not FIRST");
			helper.assertTrue(charms(player) == 1 && songs(player) == 0, "the hand-in left " + charms(player) + " charms and "
					+ songs(player) + " recordings");
			WhaleSongProgress progress = HemoCapabilityAccess.whaleSong(player);
			helper.assertTrue(progress.charmEarned() && !progress.recorded() && !progress.heard(), "the quest state after the hand-in");
			helper.assertTrue(LongDive.progress(player).complete(), "the ledger does not show the Long Dive done");
			var advancement = player.server.getAdvancements().get(LongDive.ADV_COMPLETE);
			helper.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(),
					"the Long Dive's advancement was not granted");
			helper.assertTrue(LiberKnowledgeHelper.hasEntry(player, LiberEntryDefinitions.LIVING_HARPOON),
					"the Living Harpoon's page did not open");
			player.getInventory().add(AncientRecordings.cylinder(AncientRecordings.WHALE_SONG));
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.REFUSED, "a second recording was taken");
			helper.assertTrue(charms(player) == 1 && songs(player) == 1, "the second hand-in changed the inventory");
			voyager.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aLostCharmIsReplacedForAFreshRecording(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HarbingerVoyagerEntity voyager = readyToHandIn(helper, player, true);
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.FIRST, "the first hand-in was not FIRST");
			player.getInventory().clearContent();
			helper.assertTrue(!LongDive.hasCharm(player), "a charm thrown away still counts as had");
			player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(1));
			standAt(helper, player, 3.5D, 4.5D, 1.0D);
			HemoCapabilityAccess.whaleSong(player).setRecordTicks(WhaleSongRules.RECORD_TICKS - 20);
			LongDive.recordStep(player);
			helper.assertTrue(songs(player) == 1, "the replacement recording did not carve");
			voyager.moveTo(player.getX() + 1.0D, player.getY(), player.getZ());
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.REPLACED, "the lost charm was not replaced");
			helper.assertTrue(charms(player) == 1 && songs(player) == 0, "the replacement left " + charms(player) + " charms");
			voyager.discard();
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void progressSurvivesDeath(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			WhaleSongProgress progress = HemoCapabilityAccess.whaleSong(player);
			progress.setAccepted(true);
			progress.setRecorded(true);
			progress.setHeard(false);
			progress.setCharmEarned(true);
			progress.setDrowning(true);
			progress.setRecordTicks(340);
			try (CapturedPlayer respawned = CapturedPlayer.create(helper, player.getGameProfile())) {
				respawned.player.restoreFrom(player, false);
				WhaleSongProgress copy = HemoCapabilityAccess.whaleSong(respawned.player);
				helper.assertTrue(copy.accepted() && copy.recorded() && !copy.heard() && copy.charmEarned() && copy.drowning()
						&& copy.recordTicks() == 340, "death lost the Long Dive's state");
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theVesselSpawnerPlacesOneClairaudiograph(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 14, 8, 14);
		for (int x = 4; x <= 10; x++) {
			for (int z = 4; z <= 10; z++) {
				helper.getLevel().setBlock(MovesetFixtures.at(helper, x, 1, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), 2);
			}
		}
		BlockPos low = MovesetFixtures.at(helper, 4, 1, 4);
		BlockPos high = MovesetFixtures.at(helper, 10, 6, 10);
		BoundingBox box = BoundingBox.fromCorners(low, high);
		ActiveHarbingerVoyagerNpcSpawner.spawnForActiveVessel(helper.getLevel(), box, MovesetFixtures.at(helper, 7, 2, 7),
				RandomSource.create(7L));
		int machines = 0;
		for (BlockPos pos : BlockPos.betweenClosed(low, high)) {
			if (helper.getLevel().getBlockState(pos).is(BlockInit.clairaudiograph.get())) machines++;
		}
		for (Entity crew : helper.getLevel().getEntities((Entity) null, AABB.of(box).inflate(4.0D),
				entity -> entity instanceof HarbingerVoyagerEntity || entity.getType() == EntityInit.harbinger_votary_wayfarer.get())) {
			crew.discard();
		}
		helper.assertTrue(machines == 1, "the vessel has " + machines + " Clairaudiographs");
		helper.succeed();
	}

	// ── The whale sin, Mnemonic Drowning and the atonements (Task 5) ──

	/** A whale out of the water on the room's floor, still and hardy enough to outlast a few blows. */
	private static MnemonicWhaleEntity beachedWhale(GameTestHelper helper, double x, double z) {
		MnemonicWhaleEntity whale = EntityInit.mnemonic_whale.get().create(helper.getLevel());
		Vec3 at = MovesetFixtures.feet(helper, x, z);
		whale.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
		whale.setNoAi(true);
		whale.getAttribute(Attributes.MAX_HEALTH).setBaseValue(BODY_HEALTH);
		whale.setHealth((float) BODY_HEALTH);
		helper.getLevel().addFreshEntity(whale);
		return whale;
	}

	/** The harpoon flicked out with plain blood, the player at relative {@code x}, {@code z} facing north (-z). */
	private static ServerPlayer harpoonerFacingNorth(GameTestHelper helper, CapturedPlayer captured, double x, double z) {
		ServerPlayer player = captured.player;
		ready(player, null, true);
		helper.assertTrue(FormFlick.press(player) && holdsHarpoon(player), "G did not flick the harpoon out");
		Vec3 stand = MovesetFixtures.feet(helper, x, z);
		player.setPos(stand.x, stand.y, stand.z);
		player.setYRot(180.0F);
		player.setYHeadRot(180.0F);
		player.setXRot(0.0F);
		player.setOldPosAndRot();
		return player;
	}

	/** Whether the charm is gone everywhere: not carried, not seated, not owed, not kept for the next conjure. */
	private static boolean charmGone(ServerPlayer player) {
		return !ArtificerAssignments.hasFitting(player, ItemInit.whalesong_scrimshaw.get())
				&& HemoCapabilityAccess.getLivingStaffProgress(player).getDispelledFitting() == null;
	}

	private static boolean marked(ServerPlayer player) {
		return WhaleSin.drowning(player) && player.hasEffect(EffectInit.mnemonic_drowning);
	}

	/** How many times the sin's message reached the player. */
	private static long sinMessages(CapturedPlayer captured) {
		String sin = Component.translatable("message.hemomancy.whale_sin.committed").getString();
		return captured.chat.stream().filter(sin::equals).count();
	}

	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aMeleeStrokeOnAWhaleIsTheSin(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpoonerFacingNorth(helper, captured, 10.5D, 10.5D);
		MnemonicWhaleEntity whale = beachedWhale(helper, 10.5D, 7.0D);
		double before = MovesetFixtures.blood(player);
		WeaponArtService.press(player);
		helper.assertTrue(LivingHarpoonArtRules.JAB.id().equals(WeaponArtService.playing(player)), "the jab did not start");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(WhaleSin.drowning(player), "the stroke on the whale was no sin"))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the stroke is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(whale.getHealth() < BODY_HEALTH, "the stroke did no harm to the whale");
					helper.assertTrue(player.getMainHandItem().isEmpty(), "the harpoon is still in hand: " + player.getMainHandItem());
					helper.assertTrue(charmGone(player), "the charm survived the sin");
					helper.assertTrue(MovesetFixtures.blood(player) <= before, "the sin refunded blood: " + before + " -> "
							+ MovesetFixtures.blood(player));
					helper.assertTrue(marked(player), "the mark is not on the player");
					helper.assertTrue(sinMessages(captured) == 1, "the sin was told " + sinMessages(captured) + " times");
					whale.discard();
					captured.close();
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void aThrownHeadOnAWhaleIsTheSin(GameTestHelper helper) {
		MovesetFixtures.floor(helper, 20, 8, 6);
		MnemonicWhaleEntity whale = beachedWhale(helper, 12.5D, 3.5D);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpooner(helper, captured, MovesetFixtures.feet(helper, 3.5D, 3.5D), whale.getBoundingBox().getCenter());
		double before = MovesetFixtures.blood(player);
		helper.assertTrue(HarpoonHeads.throwHead(player, 1.0F), "the head was not thrown");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(WhaleSin.drowning(player), "the thrown head on the whale was no sin"))
				.thenExecute(() -> {
					helper.assertTrue(HarpoonHeads.headOf(player) == null, "the head outlived the sin");
					helper.assertTrue(whale.getHealth() < BODY_HEALTH, "the head did no harm to the whale");
					helper.assertTrue(player.getMainHandItem().isEmpty(), "the harpoon is still in hand: " + player.getMainHandItem());
					helper.assertTrue(charmGone(player), "the charm survived the sin");
					helper.assertTrue(MovesetFixtures.blood(player) <= before, "the sin refunded blood");
					helper.assertTrue(marked(player), "the mark is not on the player");
				})
				.thenIdle(3)
				.thenExecute(() -> {
					helper.assertTrue(helper.getLevel().getEntitiesOfClass(HarpoonHeadEntity.class, whale.getBoundingBox().inflate(30.0D)).isEmpty(),
							"a harpoon head is still in the world");
					whale.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Review Focus 4: one stroke across two whales marks once, removes the Staff once, and throws nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void oneSweepAcrossTwoWhalesSinsOnce(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpoonerFacingNorth(helper, captured, 10.5D, 10.5D);
		MnemonicWhaleEntity left = beachedWhale(helper, 8.25D, 7.0D);
		MnemonicWhaleEntity right = beachedWhale(helper, 12.75D, 7.0D);
		WeaponArtService.press(player);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(left.getHealth() < BODY_HEALTH && right.getHealth() < BODY_HEALTH,
						"the stroke has not reached both whales"))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the stroke is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(marked(player), "the mark is not on the player");
					helper.assertTrue(sinMessages(captured) == 1, "the sin was committed " + sinMessages(captured) + " times");
					helper.assertTrue(player.getMainHandItem().isEmpty() && charmGone(player), "the Staff or its charm survived");
					left.discard();
					right.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** F3: a player already marked who strikes a whale with a harpoon (a spare charm) still loses the Staff and the charm. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void aMarkedPlayerWhoStrikesAgainStillLosesTheStaffAndCharm(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = harpoonerFacingNorth(helper, captured, 10.5D, 10.5D);
		HemoCapabilityAccess.whaleSong(player).setDrowning(true);
		WhaleSin.keep(player);
		helper.assertTrue(marked(player), "the player is not marked before the stroke");
		MnemonicWhaleEntity whale = beachedWhale(helper, 10.5D, 7.0D);
		WeaponArtService.press(player);
		helper.assertTrue(LivingHarpoonArtRules.JAB.id().equals(WeaponArtService.playing(player)), "the jab did not start");
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(whale.getHealth() < BODY_HEALTH, "the stroke has not reached the whale"))
				.thenWaitUntil(() -> helper.assertTrue(!WeaponArtService.busy(player), "the stroke is still playing"))
				.thenExecute(() -> {
					helper.assertTrue(player.getMainHandItem().isEmpty(), "the marked player kept the harpoon: " + player.getMainHandItem());
					helper.assertTrue(charmGone(player), "the marked player kept the charm");
					helper.assertTrue(marked(player), "the mark is gone");
					helper.assertTrue(sinMessages(captured) == 0, "the first sin's message was told again");
					whale.discard();
					captured.close();
				})
				.thenSucceed();
	}

	/** Review Focus 4: a marked player striking a whale again, with any other weapon, changes nothing. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aMarkedPlayerHittingAWhaleWithAnotherWeaponChangesNothing(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harpoonerFacingNorth(helper, captured, 10.5D, 10.5D);
			MnemonicWhaleEntity whale = beachedWhale(helper, 10.5D, 8.0D);
			WhaleSin.commit(player);
			helper.assertTrue(marked(player) && sinMessages(captured) == 1, "the sin did not land");
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player.attack(whale);
			WhaleSin.commit(player);
			helper.assertTrue(whale.getHealth() < BODY_HEALTH, "the sword did no harm");
			helper.assertTrue(marked(player) && sinMessages(captured) == 1, "a second blow sinned again");
			helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "the sword was taken: " + player.getMainHandItem());
			whale.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aWhaleHitByAnotherWeaponIsNoSin(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, BLOOD, null);
			MovesetFixtures.aim(player, MovesetFixtures.feet(helper, 10.5D, 10.5D), MovesetFixtures.feet(helper, 10.5D, 8.0D));
			MnemonicWhaleEntity whale = beachedWhale(helper, 10.5D, 8.0D);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player.attack(whale);
			helper.assertTrue(whale.getHealth() < BODY_HEALTH, "the sword did no harm");
			helper.assertTrue(!WhaleSin.drowning(player) && !player.hasEffect(EffectInit.mnemonic_drowning), "a sword on a whale was the sin");
			whale.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMarkSurvivesDeathAndMilk(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harpoonerFacingNorth(helper, captured, 10.5D, 10.5D);
			WhaleSin.commit(player);
			helper.assertTrue(marked(player), "the sin did not mark");
			player.removeEffectsCuredBy(EffectCures.MILK);
			helper.assertTrue(marked(player), "milk washed the mark away");
			player.removeAllEffects();
			WhaleSin.keep(player);
			helper.assertTrue(marked(player), "the mark did not come back once its effect was stripped");
			try (CapturedPlayer respawned = CapturedPlayer.create(helper, player.getGameProfile())) {
				respawned.player.restoreFrom(player, false);
				helper.assertTrue(WhaleSin.drowning(respawned.player), "death lifted the mark");
				WhaleSin.keep(respawned.player);
				helper.assertTrue(marked(respawned.player), "the mark's effect did not return after death");
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMarkRaisesCostByATenthAndCutsDamageByAFifth(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			MovesetFixtures.prepare(player, BLOOD, null, "blood_shot");
			MovesetFixtures.aim(player, MovesetFixtures.feet(helper, 10.5D, 10.5D), MovesetFixtures.feet(helper, 10.5D, 5.0D));
			var bloodShot = ManipulationInit.getByName("blood_shot");
			double plainCost = ManipulationCostLedger.collect(player, bloodShot).effectiveCost();
			Husk plainBody = standingHusk(helper, 8.5D, 6.5D);
			Husk markedBody = standingHusk(helper, 12.5D, 6.5D);
			player.getRandom().setSeed(11L);
			try (var cast = SchoolDamage.cast(bloodShot, player, 1.0F)) {
				SchoolDamage.hurt(plainBody, player.damageSources().indirectMagic(player, player), 10.0F, 0, 0);
			}
			HemoCapabilityAccess.whaleSong(player).setDrowning(true);
			double markedCost = ManipulationCostLedger.collect(player, bloodShot).effectiveCost();
			player.getRandom().setSeed(11L);
			try (var cast = SchoolDamage.cast(bloodShot, player, 1.0F)) {
				SchoolDamage.hurt(markedBody, player.damageSources().indirectMagic(player, player), 10.0F, 0, 0);
			}
			helper.assertTrue(Math.abs(markedCost - plainCost * MnemonicDrowningRules.COST_MULTIPLIER) <= 1.0E-6D * plainCost + 1.0E-9D,
					"the marked cost is " + markedCost + " against " + plainCost);
			double plainHit = HAULED_HEALTH - plainBody.getHealth();
			double markedHit = HAULED_HEALTH - markedBody.getHealth();
			helper.assertTrue(plainHit > 0.0D, "the plain hit did nothing");
			helper.assertTrue(Math.abs(markedHit - plainHit * MnemonicDrowningRules.DAMAGE_MULTIPLIER) <= 0.01D,
					"the marked hit dealt " + markedHit + " against " + plainHit);
			plainBody.discard();
			markedBody.discard();
		}
		helper.succeed();
	}

	/** A sinner who earned the charm: marked, the Long Dive done long ago, holding nothing. */
	private static ServerPlayer sinner(GameTestHelper helper, CapturedPlayer captured) {
		ServerPlayer player = diver(captured, true);
		WhaleSongProgress progress = HemoCapabilityAccess.whaleSong(player);
		progress.setAccepted(true);
		progress.setCharmEarned(true);
		progress.setDrowning(true);
		WhaleSin.keep(player);
		helper.assertTrue(marked(player), "the sinner is not marked");
		return player;
	}

	/** A fresh recording carved beside a whale in the tank: the last second of it, a blank cylinder in hand. */
	private static void recordFresh(GameTestHelper helper, ServerPlayer player) {
		player.setItemInHand(InteractionHand.MAIN_HAND, blankCylinders(1));
		standAt(helper, player, 3.5D, 4.5D, 1.0D);
		HemoCapabilityAccess.whaleSong(player).setRecordTicks(WhaleSongRules.RECORD_TICKS - 20);
		LongDive.recordStep(player);
		helper.assertTrue(songs(player) == 1, "the recording did not carve");
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aVoyagerLiftsTheMarkForAFreshRecordingAndCarvesANewCharm(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sinner(helper, captured);
			recordFresh(helper, player);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.ATONED, "the Voyager did not take the atonement");
			helper.assertTrue(!WhaleSin.drowning(player) && !player.hasEffect(EffectInit.mnemonic_drowning), "the mark stayed");
			helper.assertTrue(charms(player) == 1 && songs(player) == 0, "the atonement left " + charms(player) + " charms");
			helper.assertTrue(!HemoCapabilityAccess.whaleSong(player).recorded(), "the recording still counts");
			voyager.discard();
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	private static HarbingerMnemonistEntity mnemonistBeside(GameTestHelper helper, ServerPlayer player) {
		HarbingerMnemonistEntity mnemonist = EntityInit.harbinger_mnemonist.get().create(helper.getLevel());
		mnemonist.setNoAi(true);
		mnemonist.moveTo(player.getX() + 1.0D, player.getY(), player.getZ(), 0.0F, 0.0F);
		helper.getLevel().addFreshEntity(mnemonist);
		return mnemonist;
	}

	private static int ambergris(ServerPlayer player) {
		return count(player, stack -> stack.is(ItemInit.mnemonic_ambergris.get()));
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMnemonistLiftsTheMarkForTheTitheAndGivesNoCharm(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sinner(helper, captured);
			player.getInventory().add(new ItemStack(ItemInit.mnemonic_ambergris.get(), 2));
			HarbingerMnemonistEntity mnemonist = mnemonistBeside(helper, player);
			double before = MovesetFixtures.blood(player);
			helper.assertTrue(WhaleSin.tithe(player, mnemonist), "the Mnemonist refused the tithe");
			helper.assertTrue(Math.abs(before - MovesetFixtures.blood(player) - MnemonicDrowningRules.TITHE_ML) <= 1.0E-6D,
					"the tithe took " + (before - MovesetFixtures.blood(player)) + " mL");
			helper.assertTrue(ambergris(player) == 1, "the tithe left " + ambergris(player) + " ambergris");
			helper.assertTrue(charms(player) == 0 && !LongDive.hasCharm(player), "the tithe gave a charm");
			helper.assertTrue(!WhaleSin.drowning(player) && !player.hasEffect(EffectInit.mnemonic_drowning), "the mark stayed");
			mnemonist.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theTitheIsRefusedWholeWhenBloodIsShort(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sinner(helper, captured);
			HemoCapabilityAccess.getBloodVolume(player).setBloodVolume(1_400.0D);
			player.getInventory().add(new ItemStack(ItemInit.mnemonic_ambergris.get(), 1));
			HarbingerMnemonistEntity mnemonist = mnemonistBeside(helper, player);
			helper.assertTrue(!WhaleSin.tithe(player, mnemonist), "a tithe was taken from 1,400 mL");
			helper.assertTrue(MovesetFixtures.blood(player) == 1_400.0D, "a refused tithe took blood: " + MovesetFixtures.blood(player));
			helper.assertTrue(ambergris(player) == 1, "a refused tithe took the ambergris");
			helper.assertTrue(marked(player), "a refused tithe lifted the mark");
			mnemonist.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void afterTheTitheAVoyagerStillReplacesTheCharm(GameTestHelper helper) {
		tank(helper);
		MnemonicWhaleEntity whale = whaleAt(helper, 9.5D, 4.5D);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sinner(helper, captured);
			player.getInventory().add(new ItemStack(ItemInit.mnemonic_ambergris.get(), 1));
			HarbingerMnemonistEntity mnemonist = mnemonistBeside(helper, player);
			helper.assertTrue(WhaleSin.tithe(player, mnemonist), "the Mnemonist refused the tithe");
			mnemonist.discard();
			recordFresh(helper, player);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			helper.assertTrue(LongDive.handIn(player, voyager) == LongDive.HandIn.REPLACED, "the Voyager did not replace the charm");
			helper.assertTrue(charms(player) == 1, "the replacement left " + charms(player) + " charms");
			voyager.discard();
		} finally {
			whale.discard();
		}
		helper.succeed();
	}

	// ── Dialogue (Task 6) ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theVoyagersTreeHasTheWhaleTopicForAHarbinger(GameTestHelper helper) {
		try (CapturedPlayer early = CapturedPlayer.create(helper); CapturedPlayer reported = CapturedPlayer.create(helper)) {
			ServerPlayer before = diver(early, false);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, before);
			var tree = voyager.progressionDialogue(before);
			helper.assertTrue(tree.getNode("whales") != null && tree.getNode("whales_adrift") != null,
					"a Harbinger's Voyager tree has no whale topic");
			helper.assertTrue(tree.getNode("long_dive") == null, "the Long Dive shows before The Reef Watch is reported");
			ServerPlayer after = diver(reported, true);
			var offered = voyager.progressionDialogue(after);
			helper.assertTrue(offered.getNode("long_dive") != null && offered.getNode("long_dive").options().stream()
					.anyMatch(option -> com.vincenthuto.hemomancy.common.entity.npc.dialogue.WhaleSongDialogue.VOYAGER_ACCEPT
							.equals(option.eventId())), "a player with The Reef Watch reported is not offered the Long Dive");
			helper.assertTrue(!HemoCapabilityAccess.hasWhaleSong(before),
					"opening the Voyager's tree gave the Long Dive's state to a player who never touched it");
			voyager.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void thePurifyingTreeHasNoWhaleTopic(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HemoCapabilityAccess.getUnstainedProgress(player).setBegunPurification(true);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			var tree = voyager.progressionDialogue(player);
			helper.assertTrue(tree.getNode("whales") == null && tree.getNode("long_dive") == null,
					"the purifying Voyager tree talks about the whales or the Long Dive");
			voyager.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theAcceptEventRunsOnlyAtAVoyager(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = diver(captured, true);
			HarbingerMnemonistEntity mnemonist = mnemonistBeside(helper, player);
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			String accept = com.vincenthuto.hemomancy.common.entity.npc.dialogue.WhaleSongDialogue.VOYAGER_ACCEPT;
			helper.assertTrue(com.vincenthuto.hemomancy.common.network.dialogue.DialogueOptionPacket.dispatch(
					player, accept, mnemonist.getId()) == null, "a Mnemonist gave the Long Dive");
			helper.assertTrue(!LongDive.progress(player).accepted() && blanks(player) == 0,
					"the Long Dive was taken from a Mnemonist");
			var event = com.vincenthuto.hemomancy.common.network.dialogue.DialogueOptionPacket.dispatch(player, accept, voyager.getId());
			helper.assertTrue(event != null && event.wasRewardDelivered() && LongDive.progress(player).accepted(),
					"the Voyager's accept event did not give the Long Dive");
			helper.assertTrue(blanks(player) == 1, "accepting gave " + blanks(player) + " blank cylinders");
			mnemonist.discard();
			voyager.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theTitheEventRunsOnlyAtAMnemonist(GameTestHelper helper) {
		MovesetFixtures.clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sinner(helper, captured);
			player.getInventory().add(new ItemStack(ItemInit.mnemonic_ambergris.get(), 1));
			HarbingerVoyagerEntity voyager = voyagerBeside(helper, player);
			HarbingerMnemonistEntity mnemonist = mnemonistBeside(helper, player);
			String tithe = com.vincenthuto.hemomancy.common.entity.npc.dialogue.WhaleSongDialogue.MNEMONIST_TITHE;
			double before = MovesetFixtures.blood(player);
			helper.assertTrue(com.vincenthuto.hemomancy.common.network.dialogue.DialogueOptionPacket.dispatch(
					player, tithe, voyager.getId()) == null, "a Voyager took the Mnemonist's tithe");
			helper.assertTrue(marked(player) && ambergris(player) == 1 && MovesetFixtures.blood(player) == before,
					"the tithe was taken at a Voyager");
			var event = com.vincenthuto.hemomancy.common.network.dialogue.DialogueOptionPacket.dispatch(player, tithe, mnemonist.getId());
			helper.assertTrue(event != null && event.wasRewardDelivered() && !WhaleSin.drowning(player),
					"the Mnemonist's tithe event did not lift the mark");
			helper.assertTrue(ambergris(player) == 0 && charms(player) == 0, "the tithe event left the ambergris or gave a charm");
			voyager.discard();
			mnemonist.discard();
		}
		helper.succeed();
	}
}
