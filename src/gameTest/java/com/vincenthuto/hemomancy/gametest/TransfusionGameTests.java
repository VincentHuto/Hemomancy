package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.BloodVolumeEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.BloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.IBloodTemperament;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperEvents;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TemperRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionRules.Refusal;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.TransfusionService;
import com.vincenthuto.hemomancy.common.entity.mob.animal.HollowhindEntity;
import com.vincenthuto.hemomancy.common.init.EffectInit;
import com.vincenthuto.hemomancy.common.init.EntityInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.item.harbinger.tile.functional.SpecimenJarData;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.network.capa.harbinger.BloodTemperamentServerPacket;
import com.vincenthuto.hemomancy.config.HemoServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.vincenthuto.hemomancy.common.block.harbinger.functional.SpecimenVatBlock;
import com.vincenthuto.hemomancy.common.block.harbinger.functional.TransfusionChairBlock;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionChairBlockEntity;
import com.vincenthuto.hemomancy.common.tile.shared.FillerBlockEntity;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.DataComponentInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.item.harbinger.BloodSamplingCost;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.DonorBloodRules;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.EngorgedTickItem;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenBrood;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionBlood;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.VellumTransfusionSacItem;
import com.vincenthuto.hemomancy.common.mission.alchemist.BloodResearch;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.SpecimenJarBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVatBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.SpecimenVessel;
import com.vincenthuto.hemomancy.common.tile.harbinger.menagerie.VatVigorRules;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

import com.vincenthuto.hemomancy.common.entity.utility.TransfusionSeatEntity;
import com.vincenthuto.hemomancy.common.event.HarbingerAdvancementGranter;
import com.vincenthuto.hemomancy.common.event.TransientServerStateEvents;
import com.vincenthuto.hemomancy.common.item.harbinger.transfusion.TransfusionDonor;
import com.vincenthuto.hemomancy.common.menu.tile.functional.TransfusionChairMenu;
import com.vincenthuto.hemomancy.common.tile.CoagulationRules;
import com.vincenthuto.hemomancy.common.tile.harbinger.functional.TransfusionView;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper.*;

/**
 * Temperament transfusion, stage 1 (2026-12-10). Task 0: the Hollowhind and the Hollowhart (TI-9) are one kind
 * with a sex that is rolled once and kept. Task 2: the service's core with a real player: the pulse, the day's
 * budget, the gate list, Assimilating and the checks in order. Task 3: the Vellum Transfusion Sac fills from a kept
 * creature for Vigor and clots on the level clock; the hide drops and smokes to Insatiate Vellum, a leather. Task 4: a
 * Lantern Tick bred in a vat is taken out on a cord as an Engorged Tick, drinks one kind, never clots, eats its load
 * and starves. Task 5: the Transfusion Chair stands with its Drip Stand, holds a bag and a cannula, drops them when
 * broken, and swaps a starved tick on its hook for the husk. Task 6: the sitting runs the day's allowance over fifty
 * seconds, keeps what moved when it ends early, refuses before the line opens, and ends once whether the sitter
 * stands, is hit hard, dies or leaves, or the chair is broken.
 */
@GameTestHolder("transfusion_validation")
@PrefixGameTestTemplate(false)
public final class TransfusionGameTests {
	private static final String EMPTY = "empty";

	private TransfusionGameTests() {
	}

	// ── Fixtures ──

	private static HollowhindEntity deer(GameTestHelper helper) {
		HollowhindEntity deer = EntityInit.hollowhind.get().create(helper.getLevel());
		if (deer == null) throw new IllegalStateException("hollowhind creation returned null");
		return deer;
	}

	private static String key(Component name) {
		return name.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : name.getString();
	}

	private static final ResourceLocation COW = ResourceLocation.withDefaultNamespace("cow");
	private static final ResourceLocation SPIDER = ResourceLocation.withDefaultNamespace("spider");

	/** Active blood, Degree {@code degree}, only the given alignment (pairs of school and value) and empty pools. */
	static ServerPlayer harbinger(CapturedPlayer captured, int degree, Object... alignment) {
		ServerPlayer player = captured.player;
		HemoCapabilityAccess.getBloodVolume(player).setActive(true);
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(degree);
		align(player, alignment);
		BloodTemper temper = HemoCapabilityAccess.getBloodTemper(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temper.set(school, 0.0F, TemperRules.MAX_CAP);
		return player;
	}

	/** Sets grown alignment to exactly the given pairs, every other school to 0. */
	static void align(ServerPlayer player, Object... alignment) {
		IBloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
		for (EnumBloodTemper school : EnumBloodTemper.values()) temperament.setTemperAlignment(school, 0.0F);
		for (int i = 0; i < alignment.length; i += 2) {
			temperament.setTemperAlignment((EnumBloodTemper) alignment[i], ((Number) alignment[i + 1]).floatValue());
		}
	}

	/** The cow's blood read, as the chair needs it. */
	private static void examineCow(ServerPlayer player) {
		HemoCapabilityAccess.clinicalBlood(player).recordExamination(COW.toString());
	}

	private static float grown(ServerPlayer player, EnumBloodTemper school) {
		return HemoCapabilityAccess.getBloodTemperament(player).getBaseAlignment(school);
	}

	private static void near(GameTestHelper helper, double expected, double actual, String what) {
		helper.assertTrue(Math.abs(expected - actual) < 1.0E-3D, what + ": expected " + expected + ", got " + actual);
	}

	private static long now(ServerPlayer player) {
		return player.level().getGameTime();
	}

	/** Pulses with a full bag until the drip answers 0; returns how many pulses ran. */
	private static int drain(GameTestHelper helper, ServerPlayer player) {
		int pulses = 0;
		while (TransfusionService.pulse(player, TransfusionRules.FULL_ML) > 0.0D) {
			if (++pulses > 200) helper.fail("the drip never ended");
		}
		return pulses;
	}

	/** One base regeneration step on a half-full, fed body. */
	private static double regenerate(ServerPlayer player) {
		player.tickCount = 1;
		BloodVolumeEvents.playerTick(new PlayerTickEvent.Post(player));
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setBloodVolume(volume.getMaxBloodVolume() / 2.0D);
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(5.0F);
		double before = volume.getBloodVolume();
		player.tickCount = HemoServerConfig.BLOOD_REGEN_INTERVAL.get();
		BloodVolumeEvents.playerTick(new PlayerTickEvent.Post(player));
		return volume.getBloodVolume() - before;
	}

	// ── Task 0: the Hollowhind and the Hollowhart ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bothSexesSpawnAndKeepTheirSex(GameTestHelper helper) {
		int harts = 0;
		// One seeded random for all 32: the first bit of a fresh LCG barely changes across small sequential seeds.
		RandomSource roll = RandomSource.create(20_261_210L);
		for (int i = 0; i < 32; i++) {
			HollowhindEntity deer = deer(helper);
			deer.rollSex(roll);
			boolean hart = deer.isHart();
			if (hart) harts++;
			CompoundTag saved = new CompoundTag();
			helper.assertTrue(deer.save(saved), "a hollowhind would not save");
			var loaded = EntityType.create(saved, helper.getLevel()).orElse(null);
			helper.assertTrue(loaded instanceof HollowhindEntity, "the saved hollowhind loaded as " + loaded);
			helper.assertTrue(((HollowhindEntity) loaded).isHart() == hart,
					"deer " + i + " was " + (hart ? "a hart" : "a hind") + " and reloaded as the other");
		}
		helper.assertTrue(harts > 0 && harts < 32, "32 rolls made " + harts + " harts");
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aHartIsNamedHollowhartAndAHindHollowhind(GameTestHelper helper) {
		HollowhindEntity hind = deer(helper);
		hind.setHart(false);
		HollowhindEntity hart = deer(helper);
		hart.setHart(true);
		helper.assertValueEqual(key(hind.getTypeName()), "entity.hemomancy.hollowhind", "a hind's name");
		helper.assertValueEqual(key(hart.getTypeName()), "entity.hemomancy.hollowhart", "a hart's name");
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aKeptHartKeepsItsName(GameTestHelper helper) {
		HollowhindEntity hart = deer(helper);
		hart.setHart(true);
		HollowhindEntity hind = deer(helper);
		hind.setHart(false);
		helper.assertValueEqual(key(SpecimenJarData.getSpecimenName(SpecimenJarData.captureEntity(hart))),
				"entity.hemomancy.hollowhart", "a kept hart's name");
		helper.assertValueEqual(key(SpecimenJarData.getSpecimenName(SpecimenJarData.captureEntity(hind))),
				"entity.hemomancy.hollowhind", "a kept hind's name");
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theOldIdIsGone(GameTestHelper helper) {
		String old = "crimson" + "_doe";
		Stream.of(BuiltInRegistries.ENTITY_TYPE.keySet(), BuiltInRegistries.ITEM.keySet(),
						BuiltInRegistries.SOUND_EVENT.keySet())
				.flatMap(keys -> keys.stream())
				.filter(id -> id.getNamespace().equals(Hemomancy.MOD_ID))
				.map(ResourceLocation::getPath)
				.filter(path -> path.contains(old))
				.findFirst()
				.ifPresent(path -> helper.fail("still registered under the old name: " + path));
		helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(Hemomancy.rloc("hollowhind")),
				"no hollowhind entity type");
		helper.succeed();
	}

	// ── Task 2: the budget, Assimilating and the service's core ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aPulseMovesTheSharesAndLosesThreeInTen(GameTestHelper helper) {
		for (float scar : new float[] {0.0F, 3.0F}) {
			String with = scar > 0.0F ? " with a scar" : "";
			try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
				ServerPlayer player = harbinger(captured, 3, MORTEM, 200);
				BloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
				if (scar > 0.0F) temperament.addTransientAlignment(MORTEM, scar);
				BlockPos chair = helper.absolutePos(BlockPos.ZERO);
				helper.assertTrue(TransfusionService.open(player, chair, COW), "the line would not open" + with);
				helper.assertFalse(TransfusionService.open(player, chair, COW), "a second line opened over the first");
				helper.assertTrue(TransfusionService.dripping(player), "no drip after opening");
				for (int i = 0; i < 50; i++) {
					near(helper, 10.0D, TransfusionService.pulse(player, TransfusionRules.FULL_ML), "pulse " + i + " used");
				}
				near(helper, 190.0D, grown(player, MORTEM), "Mortem after the full drip" + with);
				near(helper, 7.0D, grown(player, ANIMUS), "Animus after the full drip" + with);
				near(helper, scar, temperament.getAlignmentByTemper(MORTEM) - grown(player, MORTEM), "the scar's lent Mortem");
				near(helper, 0.0D, temperament.transfusionShare(now(player)), "the day's budget after a full drip");
				helper.assertTrue(TransfusionService.pulse(player, TransfusionRules.FULL_ML) == 0.0D, "a 51st pulse moved blood");
				helper.assertFalse(captured.sent(BloodTemperamentServerPacket.class).isEmpty(), "the owner was never sent the move");
				helper.assertTrue(TransfusionService.close(player), "a drip that moved points closed as nothing");
				helper.assertFalse(TransfusionService.dripping(player), "the drip outlived its close");
				MobEffectInstance assimilating = player.getEffect(EffectInit.assimilating);
				helper.assertTrue(assimilating != null, "no Assimilating after the drip" + with);
				helper.assertValueEqual(assimilating.getDuration(), TransfusionRules.ASSIMILATING_TICKS, "Assimilating's length");
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theGateListNamesAMemoryTheSittingWouldLose(GameTestHelper helper) {
		List<BloodManipulation> all = ManipulationInit.MANIPS.getEntries().stream()
				.map(holder -> (BloodManipulation) holder.get()).toList();
		BloodManipulation gated = all.stream()
				.filter(manip -> manip.getTend() == MORTEM && manip.getAlignLevel() > 0.0D)
				.min(Comparator.comparingDouble(BloodManipulation::getAlignLevel)).orElse(null);
		BloodManipulation outOfReach = all.stream()
				.filter(manip -> manip.getTend() == LUX && manip.getAlignLevel() > 0.0D).findFirst().orElse(null);
		helper.assertTrue(gated != null, "no Mortem memory has a gate");
		helper.assertTrue(outOfReach != null, "no Lux memory has a gate");
		for (float scar : new float[] {0.0F, 5.0F}) {
			try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
				ServerPlayer player = harbinger(captured, 3, MORTEM, (float) gated.getAlignLevel(), FERRIC, 100);
				var known = HemoCapabilityAccess.getKnownManipulations(player).getKnownManips();
				known.put(gated, new ManipLevel(1, 0));
				known.put(outOfReach, new ManipLevel(1, 0));
				if (scar > 0.0F) HemoCapabilityAccess.getBloodTemperament(player).addTransientAlignment(MORTEM, scar);
				TransfusionRules.Shift preview = TransfusionRules.preview(TransfusionService.grown(player),
						TransfusionService.donorSchools(COW, false), 1.0F, TransfusionRules.FULL_ML);
				helper.assertTrue(preview.taken() > 0.0F, "the preview moved nothing");
				List<BloodManipulation> losing = TransfusionService.losingReach(player, preview.after());
				helper.assertFalse(losing.contains(outOfReach), "a memory already out of reach was listed");
				if (scar > 0.0F) {
					helper.assertTrue(losing.isEmpty(), "a scar's lent Mortem did not hold the memory: " + losing);
				} else {
					helper.assertTrue(losing.contains(gated), "the memory at its gate was not listed: " + losing);
				}
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void nothingMovesForADonorOfTheBodysOwnSchools(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, ANIMUS, 50);
			examineCow(player);
			helper.assertValueEqual(TransfusionService.check(player, true, COW, TransfusionRules.FULL_ML),
					Refusal.NOTHING_TO_MOVE, "a cow's blood into an Animus body");
			helper.assertTrue(TransfusionService.open(player, helper.absolutePos(BlockPos.ZERO), COW), "the line would not open");
			helper.assertTrue(TransfusionService.pulse(player, TransfusionRules.FULL_ML) == 0.0D, "a pulse moved blood");
			near(helper, 50.0D, grown(player, ANIMUS), "Animus");
			near(helper, 1.0D, HemoCapabilityAccess.getBloodTemperament(player).transfusionShare(now(player)), "the budget");
			helper.assertFalse(TransfusionService.close(player), "a drip that moved nothing closed as a sitting");
			helper.assertFalse(player.hasEffect(EffectInit.assimilating), "Assimilating after nothing moved");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theBudgetIsAShareOfTheDayAndOldSavesReadFull(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		long now = helper.getLevel().getGameTime();
		CompoundTag old = new CompoundTag();
		for (EnumBloodTemper school : EnumBloodTemper.values()) old.putFloat(school.toString(), 10.0F);
		BloodTemperament fromOld = new BloodTemperament();
		fromOld.deserializeNBT(registries, old);
		near(helper, 1.0D, fromOld.transfusionShare(now), "an old save's budget");
		CompoundTag full = new BloodTemperament().serializeNBT(registries);
		helper.assertFalse(full.contains("transfusion_share") || full.contains("transfusion_stamp"), "a full budget was written");

		BloodTemperament spent = new BloodTemperament();
		spent.spendTransfusion(0.5F, now);
		near(helper, 0.5D, spent.transfusionShare(now), "half spent");
		near(helper, 0.75D, spent.transfusionShare(now + 6_000L), "a quarter day later");
		near(helper, 1.0D, spent.transfusionShare(now + 24_000L), "a day later");
		BloodTemperament reloaded = new BloodTemperament();
		reloaded.deserializeNBT(registries, spent.serializeNBT(registries));
		near(helper, 0.5D, reloaded.transfusionShare(now), "half spent, reloaded");
		near(helper, 0.75D, reloaded.transfusionShare(now + 6_000L), "a quarter day later, reloaded");
		near(helper, 1.0D, reloaded.transfusionShare(now + 24_000L), "a day later, reloaded");
		reloaded.deserializeNBT(registries, old);
		near(helper, 1.0D, reloaded.transfusionShare(now), "an old save read over a spent budget");

		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, MORTEM, 200);
			BloodTemperament temperament = HemoCapabilityAccess.getBloodTemperament(player);
			temperament.spendTransfusion(0.5F, now(player));
			align(player, MORTEM, 400);
			helper.assertTrue(TransfusionService.open(player, helper.absolutePos(BlockPos.ZERO), COW), "the line would not open");
			drain(helper, player);
			near(helper, 390.0D, grown(player, MORTEM), "the half left of a 400-point body's day");
			near(helper, 7.0D, grown(player, ANIMUS), "seven in ten of the ten taken");
			TransfusionService.close(player);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void assimilatingStopsBaseRegenAndTheCoctionFloor(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3, MORTEM, 60, ANIMUS, 60);
			TemperEvents.settle(player, 10.0F);
			helper.assertTrue(HemoCapabilityAccess.getBloodTemper(player).get(MORTEM) > 0.0F, "a balanced body did not refill");
			harbinger(captured, 3, MORTEM, 60, ANIMUS, 60);
			player.addEffect(new MobEffectInstance(EffectInit.assimilating, TransfusionRules.ASSIMILATING_TICKS));
			TemperEvents.settle(player, 10.0F);
			near(helper, 0.0D, HemoCapabilityAccess.getBloodTemper(player).get(MORTEM), "Mortem's coction while Assimilating");
			near(helper, 0.0D, HemoCapabilityAccess.getBloodTemper(player).get(ANIMUS), "Animus's coction while Assimilating");

			IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
			volume.setMaxBloodVolume(5_000.0D);
			volume.setBloodVolume(1_000.0D);
			player.removeEffect(EffectInit.assimilating);
			if (HemoServerConfig.BLOOD_REGEN_ENABLED.get()) {
				helper.assertTrue(regenerate(player) > 0.0D, "the body made no blood without the effect");
			}
			player.addEffect(new MobEffectInstance(EffectInit.assimilating, TransfusionRules.ASSIMILATING_TICKS));
			near(helper, 0.0D, regenerate(player), "blood made while Assimilating");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theChecksRefuseInOrder(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			double ml = TransfusionRules.FULL_ML;
			ServerPlayer player = harbinger(captured, 2, MORTEM, 200);
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.BELOW_DEGREE, "Degree 2");
			harbinger(captured, 3, MORTEM, 200);
			HemoCapabilityAccess.getBloodVolume(player).setActive(false);
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.DORMANT, "dormant blood");
			HemoCapabilityAccess.getBloodVolume(player).setActive(true);
			player.addEffect(new MobEffectInstance(EffectInit.assimilating, TransfusionRules.ASSIMILATING_TICKS));
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.ASSIMILATING, "Assimilating");
			player.removeEffect(EffectInit.assimilating);
			helper.assertValueEqual(TransfusionService.check(player, false, COW, ml), Refusal.NO_CANNULA, "no cannula");
			helper.assertValueEqual(TransfusionService.check(player, true, null, ml), Refusal.NO_DONOR, "no donor");
			helper.assertValueEqual(TransfusionService.check(player, true, SPIDER, ml), Refusal.NO_TEMPER, "a spider");
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.UNREAD, "an unexamined cow");
			examineCow(player);
			helper.assertValueEqual(TransfusionService.check(player, true, COW, 0.0D), Refusal.CLOTTED, "clotted blood");
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.NONE, "everything in place");
			HemoCapabilityAccess.getBloodTemperament(player).spendTransfusion(1.0F, now(player));
			helper.assertValueEqual(TransfusionService.check(player, true, COW, ml), Refusal.SPENT, "a spent day");
		}
		helper.succeed();
	}

	// ── Task 3: hide, vellum, the sac and the cannula ──

	/** A Specimen Jar at {@code relative} keeping a fresh cow at {@code vigor}, owned by {@code owner}. */
	private static SpecimenJarBlockEntity cowJar(GameTestHelper helper, BlockPos relative, ServerPlayer owner, double vigor) {
		BlockPos pos = helper.absolutePos(relative);
		helper.getLevel().setBlock(pos, BlockInit.specimen_jar.get().defaultBlockState(), 3);
		SpecimenJarBlockEntity jar = (SpecimenJarBlockEntity) helper.getLevel().getBlockEntity(pos);
		jar.buffer().setOwner(owner.getUUID());
		keepCow(helper, jar, vigor);
		return jar;
	}

	/** A Specimen Vat at {@code relative} keeping a fresh cow at {@code vigor}, owned by {@code owner}. */
	private static SpecimenVatBlockEntity cowVat(GameTestHelper helper, BlockPos relative, ServerPlayer owner, double vigor) {
		BlockPos base = helper.absolutePos(relative);
		BlockState lower = BlockInit.specimen_vat.get().defaultBlockState().setValue(SpecimenVatBlock.FACING, Direction.SOUTH);
		helper.getLevel().setBlock(base, lower, 3);
		helper.getLevel().setBlock(base.above(), lower.setValue(SpecimenVatBlock.HALF, DoubleBlockHalf.UPPER), 3);
		SpecimenVatBlockEntity vat = (SpecimenVatBlockEntity) helper.getLevel().getBlockEntity(base);
		vat.buffer().setOwner(owner.getUUID());
		keepCow(helper, vat, vigor);
		return vat;
	}

	private static void keepCow(GameTestHelper helper, SpecimenVessel vessel, double vigor) {
		Mob cow = EntityType.COW.create(helper.getLevel());
		vessel.kept().keep(SpecimenJarData.captureEntity(cow), cow.getMaxHealth(), vigor, helper.getLevel().getGameTime());
		cow.discard();
	}

	/** {@code player} uses what is in their main hand on the vessel's block, as a right click does. */
	private static void useOn(GameTestHelper helper, ServerPlayer player, SpecimenVessel vessel) {
		BlockPos pos = ((BlockEntity) vessel).getBlockPos();
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		helper.getLevel().getBlockState(pos).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
				InteractionHand.MAIN_HAND, hit);
	}

	private static TransfusionBlood blood(ItemStack stack) {
		return stack.get(DataComponentInit.TRANSFUSION_BLOOD);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSacFillsFromAKeptCreatureForTwentyFiveVigor(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			helper.assertFalse(BloodResearch.met(player, COW), "the keeper had met cows before the test");
			SpecimenJarBlockEntity jar = cowJar(helper, new BlockPos(1, 1, 1), player, 60.0D);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vellum_transfusion_sac.get(), 3));
			useOn(helper, player, jar);
			ItemStack filled = player.getInventory().items.stream()
					.filter(stack -> blood(stack) != null).findFirst().orElse(ItemStack.EMPTY);
			TransfusionBlood held = blood(filled);
			helper.assertTrue(held != null && held.kind().equals(java.util.Optional.of(COW)), "the sac holds " + held);
			near(helper, DonorBloodRules.SAC_ML, held.ml(), "the sac's blood");
			helper.assertValueEqual(filled.getCount(), 1, "filled sacs taken");
			helper.assertValueEqual(filled.getMaxStackSize(), 1, "a filled sac's stack size");
			helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "empty sacs left in hand");
			helper.assertValueEqual(player.getMainHandItem().getMaxStackSize(), 16, "an empty sac's stack size");
			near(helper, 35.0D, jar.kept().vigor(), "the cow's Vigor after a full sac");
			helper.assertTrue(BloodResearch.met(player, COW), "filling a sac from a cow did not meet it");

			SpecimenVatBlockEntity vat = cowVat(helper, new BlockPos(4, 1, 1), player, 60.0D);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vellum_transfusion_sac.get()));
			useOn(helper, player, vat);
			TransfusionBlood fromVat = blood(player.getMainHandItem());
			helper.assertTrue(fromVat != null && fromVat.kind().equals(java.util.Optional.of(COW)), "the vat's sac holds " + fromVat);
			near(helper, 35.0D, vat.kept().vigor(), "the vat cow's Vigor after a full sac");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSacRefusesAtTheDrawFloorASecondFillAndAStranger(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer other = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			ServerPlayer stranger = harbinger(other, 3);
			SpecimenJarBlockEntity jar = cowJar(helper, new BlockPos(1, 1, 1), player, VatVigorRules.DRAW_FLOOR);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vellum_transfusion_sac.get()));
			useOn(helper, player, jar);
			helper.assertTrue(blood(player.getMainHandItem()) == null, "a cow at the draw floor filled a sac");
			near(helper, VatVigorRules.DRAW_FLOOR, jar.kept().vigor(), "Vigor after a refusal at the floor");

			jar.kept().setVigor(60.0D, helper.getLevel().getGameTime());
			ItemStack full = VellumTransfusionSacItem.filled(SPIDER, 300.0D, helper.getLevel().getGameTime());
			player.setItemInHand(InteractionHand.MAIN_HAND, full);
			useOn(helper, player, jar);
			TransfusionBlood still = blood(player.getMainHandItem());
			helper.assertTrue(still != null && still.kind().equals(java.util.Optional.of(SPIDER)) && Math.abs(still.ml() - 300.0D) < 1.0E-6D,
					"a sac that held blood was filled again: " + still);
			near(helper, 60.0D, jar.kept().vigor(), "Vigor after a second fill was refused");

			stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vellum_transfusion_sac.get()));
			useOn(helper, stranger, jar);
			helper.assertTrue(blood(stranger.getMainHandItem()) == null, "a stranger filled a sac from someone else's cow");
			near(helper, 60.0D, jar.kept().vigor(), "Vigor after a stranger was refused");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSacClotsOnTheLevelClock(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			long now = now(player);
			VellumTransfusionSacItem sacItem = (VellumTransfusionSacItem) ItemInit.vellum_transfusion_sac.get();
			near(helper, 500.0D, sacItem.freshMl(VellumTransfusionSacItem.filled(COW, 500.0D, now - 6_000L), now), "five minutes old");
			near(helper, 450.0D, sacItem.freshMl(VellumTransfusionSacItem.filled(COW, 500.0D, now - 7_200L), now), "six minutes old");
			near(helper, 0.0D, sacItem.freshMl(VellumTransfusionSacItem.filled(COW, 500.0D, now - 72_000L), now), "an hour old");

			ItemStack draining = VellumTransfusionSacItem.filled(COW, 500.0D, now);
			sacItem.drain(draining, 100.0D, now);
			near(helper, 400.0D, sacItem.freshMl(draining, now), "after a 100 mL draw");
			sacItem.drain(draining, 400.0D, now);
			helper.assertTrue(sacItem.kind(draining) == null && blood(draining) == null, "a drained sac kept its kind");
			helper.assertValueEqual(draining.getMaxStackSize(), 16, "a drained sac's stack size");

			player.setItemInHand(InteractionHand.MAIN_HAND, VellumTransfusionSacItem.filled(COW, 500.0D, now - 72_000L));
			player.setShiftKeyDown(true);
			player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
			helper.assertTrue(blood(player.getMainHandItem()) == null, "the emptied sac still holds blood");
			helper.assertTrue(player.getMainHandItem().is(ItemInit.vellum_transfusion_sac.get()), "the sac itself was lost");
			helper.assertValueEqual(player.getInventory().countItem(ItemInit.sanguine_formation.get()), 1,
					"Formations from a sac clotted through");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theDoeDropsHideAndHideSmokesToVellum(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		LootTable table = level.getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Hemomancy.rloc("entities/hollowhind")));
		HollowhindEntity deer = deer(helper);
		deer.setPos(helper.absoluteVec(new Vec3(1.5D, 1.0D, 1.5D)));
		LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.THIS_ENTITY, deer)
				.withParameter(LootContextParams.ORIGIN, deer.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
				.create(LootContextParamSets.ENTITY);
		RandomSource roll = RandomSource.create(20_261_211L);
		int with = 0, without = 0, most = 0;
		for (int i = 0; i < 64; i++) {
			int hides = table.getRandomItems(params, roll).stream()
					.filter(stack -> stack.is(ItemInit.hollow_hide.get())).mapToInt(ItemStack::getCount).sum();
			if (hides > 0) with++;
			else without++;
			most = Math.max(most, hides);
		}
		helper.assertTrue(with > 0 && without > 0, "64 kills dropped hide " + with + " times");
		helper.assertTrue(most <= 1, "a kill without Looting dropped " + most + " hides");

		var smoked = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING,
				new SingleRecipeInput(new ItemStack(ItemInit.hollow_hide.get())), level);
		helper.assertTrue(smoked.isPresent(), "the hide has no smoking recipe");
		helper.assertTrue(smoked.get().value().getResultItem(level.registryAccess()).is(ItemInit.insatiate_vellum.get()),
				"the hide smokes to something other than vellum");
		helper.assertValueEqual(smoked.get().value().getCookingTime(), 100, "the smoking time");
		helper.assertTrue(new ItemStack(ItemInit.insatiate_vellum.get()).is(Tags.Items.LEATHERS), "vellum is not in c:leathers");
		helper.succeed();
	}

	// ── Task 4: the Engorged Tick ──

	private static final ResourceLocation PIG = ResourceLocation.withDefaultNamespace("pig");

	/** An empty Specimen Vat at {@code relative}, owned by {@code owner} when given. */
	private static SpecimenVatBlockEntity vat(GameTestHelper helper, BlockPos relative, ServerPlayer owner) {
		BlockPos base = helper.absolutePos(relative);
		BlockState lower = BlockInit.specimen_vat.get().defaultBlockState().setValue(SpecimenVatBlock.FACING, Direction.SOUTH);
		helper.getLevel().setBlock(base, lower, 3);
		helper.getLevel().setBlock(base.above(), lower.setValue(SpecimenVatBlock.HALF, DoubleBlockHalf.UPPER), 3);
		SpecimenVatBlockEntity vat = (SpecimenVatBlockEntity) helper.getLevel().getBlockEntity(base);
		if (owner != null) vat.buffer().setOwner(owner.getUUID());
		return vat;
	}

	/** A fresh Lantern Tick, never added to the level, born in a vat when {@code vatBorn}. */
	private static Mob lanternTick(GameTestHelper helper, boolean vatBorn) {
		Mob tick = EntityInit.lantern_tick.get().create(helper.getLevel());
		if (tick == null) throw new IllegalStateException("lantern_tick creation returned null");
		if (vatBorn) HemoCapabilityAccess.markVatBorn(tick);
		return tick;
	}

	/** Keeps {@code mob} in {@code vessel} at full Vigor and discards it. */
	private static void keepMob(GameTestHelper helper, SpecimenVessel vessel, Mob mob) {
		vessel.kept().keep(SpecimenJarData.captureEntity(mob), mob.getMaxHealth(), 100.0D, helper.getLevel().getGameTime());
		mob.discard();
	}

	/** A Specimen Jar at {@code relative}, owned by {@code owner}, keeping {@code mob}. */
	private static SpecimenJarBlockEntity jarOf(GameTestHelper helper, BlockPos relative, ServerPlayer owner, Mob mob) {
		BlockPos pos = helper.absolutePos(relative);
		helper.getLevel().setBlock(pos, BlockInit.specimen_jar.get().defaultBlockState(), 3);
		SpecimenJarBlockEntity jar = (SpecimenJarBlockEntity) helper.getLevel().getBlockEntity(pos);
		jar.buffer().setOwner(owner.getUUID());
		keepMob(helper, jar, mob);
		return jar;
	}

	/** An empty tick taken out of a vat at {@code now}. */
	private static ItemStack emptyTick(GameTestHelper helper, long now) {
		Mob tick = lanternTick(helper, true);
		CompoundTag specimen = SpecimenJarData.captureEntity(tick);
		tick.discard();
		return EngorgedTickItem.tether(specimen, now);
	}

	private static EngorgedTickItem tickItem() {
		return (EngorgedTickItem) ItemInit.engorged_tick.get();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aBroodsYoungIsVatBornAndAWildTickIsNot(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			SpecimenVatBlockEntity bearer = vat(helper, new BlockPos(1, 1, 1), player);
			SpecimenVatBlockEntity mate = vat(helper, new BlockPos(2, 1, 1), player);
			SpecimenVatBlockEntity cradle = vat(helper, new BlockPos(3, 1, 1), null);
			keepMob(helper, bearer, lanternTick(helper, false));
			keepMob(helper, mate, lanternTick(helper, false));
			helper.assertFalse(bearer.kept().vatBorn(), "a wild tick kept in a vat reads as vat-born");
			helper.assertTrue(SpecimenBrood.deliver(helper.getLevel(), bearer.getBlockPos(), bearer, mate), "no young was born");
			helper.assertTrue(cradle.kept().living() && cradle.kept().type() == EntityInit.lantern_tick.get(), "no young tick in the cradle");
			helper.assertTrue(cradle.kept().vatBorn(), "the brood's young is not vat-born: " + cradle.kept().specimen());

			Mob wild = helper.spawn(EntityInit.lantern_tick.get(), new BlockPos(6, 1, 1));
			helper.assertFalse(HemoCapabilityAccess.isVatBorn(wild), "a spawned tick is vat-born");
			helper.assertFalse(SpecimenJarData.captureEntity(wild).getCompound("neoforge:attachments").contains("hemomancy:vat_born"),
					"a spawned tick saved a vat-born mark");
			wild.discard();
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void onlyAVatBornTickTakesTheCord(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			SpecimenJarBlockEntity wildJar = jarOf(helper, new BlockPos(1, 1, 1), player, lanternTick(helper, false));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.sinew_cord.get()));
			useOn(helper, player, wildJar);
			helper.assertTrue(player.getMainHandItem().is(ItemInit.sinew_cord.get()) && player.getMainHandItem().getCount() == 1,
					"the cord was spent on a wild tick");
			helper.assertTrue(wildJar.kept().living(), "a wild tick left its jar");
			helper.assertFalse(captured.chat.isEmpty(), "the wild tick's refusal was not said");

			SpecimenJarBlockEntity bredJar = jarOf(helper, new BlockPos(3, 1, 1), player, lanternTick(helper, true));
			helper.assertTrue(bredJar.kept().vatBorn(), "the bred tick lost its mark in the jar");
			useOn(helper, player, bredJar);
			ItemStack held = player.getMainHandItem();
			helper.assertTrue(held.is(ItemInit.engorged_tick.get()), "the tick is not in hand: " + held);
			helper.assertFalse(bredJar.kept().occupied(), "the jar still keeps the tick");
			helper.assertValueEqual(player.getInventory().countItem(ItemInit.sinew_cord.get()), 0, "cords left");
			TransfusionBlood carried = blood(held);
			helper.assertTrue(carried != null && !carried.holds(), "a fresh tick carries " + carried);
			CompoundTag specimen = SpecimenJarData.getSpecimen(held);
			helper.assertValueEqual(specimen.getString("id"), "hemomancy:lantern_tick", "the specimen the tick carries");
			helper.assertValueEqual(specimen.getInt("LatchedPlayerId"), -1, "the tick's latch");
			helper.assertValueEqual(key(held.getHoverName()), "item.hemomancy.engorged_tick.empty", "an empty tick's name");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTickDrinksOneKindAndNeverClots(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			long now = now(player);
			Mob cow = helper.spawn(EntityType.COW, new BlockPos(2, 1, 2));
			cow.setNoAi(true);
			float health = cow.getHealth();
			player.setItemInHand(InteractionHand.MAIN_HAND, emptyTick(helper, now));
			ItemStack tick = player.getMainHandItem();
			helper.assertTrue(tick.interactLivingEntity(player, cow, InteractionHand.MAIN_HAND).consumesAction(), "the tick did not bite");
			TransfusionBlood carried = blood(tick);
			helper.assertTrue(carried != null && carried.kind().equals(java.util.Optional.of(COW)), "the tick carries " + carried);
			near(helper, DonorBloodRules.TICK_ML, carried.ml(), "the tick's load");
			near(helper, health - DonorBloodRules.TICK_HEALTH_COST, cow.getHealth(), "the cow's health after the bite");
			helper.assertTrue(BloodSamplingCost.recentlyDrawn(cow), "the cow is not on its draw cooldown");
			helper.assertTrue(BloodResearch.met(player, COW), "the bite did not meet the cow");
			helper.assertValueEqual(key(tick.getHoverName()), "item.hemomancy.engorged_tick", "a full tick's name");
			helper.assertTrue(tickItem().kind(tick).equals(COW), "the donor kind");
			long week = now + 7L * 24_000L;
			double fresh = tickItem().freshMl(tick, week);
			near(helper, DonorBloodRules.tickMl(DonorBloodRules.TICK_ML, now, week), fresh, "a week later");
			helper.assertTrue(fresh > 0.0D, "the tick's blood clotted");

			tickItem().drain(tick, 50.0D, now);
			near(helper, 200.0D, tickItem().freshMl(tick, now), "after a 50 mL draw");
			tickItem().drain(tick, 200.0D, now);
			helper.assertTrue(tickItem().kind(tick) == null, "a drained tick kept its kind");

			// From a kept creature: the rest of its load, paid in Vigor.
			SpecimenJarBlockEntity jar = cowJar(helper, new BlockPos(4, 1, 1), player, 60.0D);
			ItemStack drinking = emptyTick(helper, now);
			drinking.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(java.util.Optional.of(COW), 50.0D, now));
			player.setItemInHand(InteractionHand.MAIN_HAND, drinking);
			useOn(helper, player, jar);
			TransfusionBlood topped = blood(player.getMainHandItem());
			helper.assertTrue(topped != null && topped.kind().equals(java.util.Optional.of(COW)), "the jar tick carries " + topped);
			near(helper, DonorBloodRules.TICK_ML, topped.ml(), "a tick topped up at a jar");
			near(helper, 60.0D - DonorBloodRules.vigorCost(200.0D), jar.kept().vigor(), "the jar cow's Vigor");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTickRefusesASecondKindAndAPlayer(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer other = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			long now = now(player);
			ItemStack tick = emptyTick(helper, now);
			TransfusionBlood cow = new TransfusionBlood(java.util.Optional.of(COW), 100.0D, now);
			tick.set(DataComponentInit.TRANSFUSION_BLOOD.get(), cow);
			player.setItemInHand(InteractionHand.MAIN_HAND, tick);
			Mob pig = helper.spawn(EntityType.PIG, new BlockPos(2, 1, 2));
			pig.setNoAi(true);
			float health = pig.getHealth();
			helper.assertFalse(tick.interactLivingEntity(player, pig, InteractionHand.MAIN_HAND).consumesAction(), "the tick bit a pig");
			helper.assertValueEqual(blood(tick), cow, "the tick after a pig");
			near(helper, health, pig.getHealth(), "the pig's health");
			helper.assertFalse(BloodSamplingCost.recentlyDrawn(pig), "the refused pig is on a draw cooldown");
			helper.assertFalse(BloodResearch.met(player, PIG), "a refused bite met the pig");

			ServerPlayer target = other.player;
			float playerHealth = target.getHealth();
			helper.assertFalse(tick.interactLivingEntity(player, target, InteractionHand.MAIN_HAND).consumesAction(), "the tick bit a player");
			helper.assertValueEqual(blood(tick), cow, "the tick after a player");
			near(helper, playerHealth, target.getHealth(), "the player's health");

			// A pig jar refuses the cow tick too, at no cost to the pig.
			Mob keptPig = EntityType.PIG.create(helper.getLevel());
			SpecimenJarBlockEntity jar = jarOf(helper, new BlockPos(4, 1, 1), player, keptPig);
			double vigor = jar.kept().vigor();
			useOn(helper, player, jar);
			helper.assertValueEqual(blood(player.getMainHandItem()), cow, "the tick after a pig jar");
			near(helper, vigor, jar.kept().vigor(), "the kept pig's Vigor");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aTickEatsItsLoadAndStarves(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			long now = now(player);
			ItemStack fed = emptyTick(helper, now);
			fed.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(java.util.Optional.of(COW), 250.0D, now - 24_000L));
			near(helper, 225.0D, tickItem().freshMl(fed, now), "a day's eating");

			player.getInventory().clearContent();
			ItemStack hungry = emptyTick(helper, now - 23_999L);
			ItemStack starved = emptyTick(helper, now - 24_000L);
			player.getInventory().setItem(0, hungry);
			player.getInventory().setItem(1, starved);
			player.getInventory().setItem(2, fed);
			player.tickCount = 20;
			for (int slot = 0; slot < 3; slot++) {
				player.getInventory().getItem(slot).inventoryTick(helper.getLevel(), player, slot, slot == 0);
			}
			helper.assertTrue(player.getInventory().getItem(0).is(ItemInit.engorged_tick.get()), "a tick a tick short of a day starved");
			helper.assertTrue(player.getInventory().getItem(1).is(ItemInit.chitinous_husk.get()),
					"a starved tick is " + player.getInventory().getItem(1));
			helper.assertTrue(player.getInventory().getItem(2).is(ItemInit.engorged_tick.get()), "a fed tick starved");
			helper.assertTrue(EngorgedTickItem.starved(starved, now) && !EngorgedTickItem.starved(hungry, now),
					"the starve check the chair asks");
		}
		helper.succeed();
	}

	// ── Task 5: the chair and its stand ──

	private static final BlockPos CHAIR = new BlockPos(6, 1, 6);

	/** The use context of {@code player} placing the chair at {@code relative}, from the south, looking north. */
	private static BlockPlaceContext chairPlacement(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
		BlockPos pos = helper.absolutePos(relative);
		// Looking north at the spot: the chair is placed facing the player, south, its stand at the sitter's right.
		player.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 2.5D, 180.0F, 0.0F);
		ItemStack item = new ItemStack(BlockInit.transfusion_chair.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, item);
		return new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, item,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** The chair placed at {@code relative} as {@code player}'s use of its item places it. */
	private static TransfusionChairBlockEntity placeChair(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
		BlockPlaceContext context = chairPlacement(helper, player, relative);
		helper.assertTrue(((BlockItem) BlockInit.transfusion_chair.get().asItem()).place(context).consumesAction(),
				"the chair would not place");
		BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(relative));
		helper.assertTrue(entity instanceof TransfusionChairBlockEntity, "the chair has no block entity: " + entity);
		return (TransfusionChairBlockEntity) entity;
	}

	private static BlockPos standOf(GameTestHelper helper, BlockPos relative) {
		BlockPos chair = helper.absolutePos(relative);
		return TransfusionChairBlock.standPos(chair, helper.getLevel().getBlockState(chair).getValue(TransfusionChairBlock.FACING));
	}

	/** A Degree 3 player who has crafted the chair, so the machine gate lets them use it. */
	private static ServerPlayer chairCrafter(CapturedPlayer captured) {
		ServerPlayer player = harbinger(captured, 3);
		player.awardStat(Stats.ITEM_CRAFTED.get(BlockInit.transfusion_chair.get().asItem()), 1);
		return player;
	}

	/** {@code player} uses the chair with what is in their main hand, as a right click does. */
	private static void useChair(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
		BlockPos pos = helper.absolutePos(relative);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
		BlockState state = helper.getLevel().getBlockState(pos);
		if (player.getMainHandItem().isEmpty()) state.useWithoutItem(helper.getLevel(), player, hit);
		else state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
	}

	private static ItemStack cowSac(long now) {
		return VellumTransfusionSacItem.filled(COW, DonorBloodRules.SAC_ML, now);
	}

	private static List<ItemEntity> dropsNear(GameTestHelper helper, BlockPos relative) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(2.0D));
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theChairStandsWithItsStandAndTakesItAway(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			ServerLevel level = helper.getLevel();
			BlockPos chair = helper.absolutePos(CHAIR);
			placeChair(helper, player, CHAIR);
			helper.assertValueEqual(level.getBlockState(chair).getValue(TransfusionChairBlock.FACING), Direction.SOUTH,
					"the chair's facing");
			BlockPos stand = standOf(helper, CHAIR);
			helper.assertValueEqual(stand, chair.west(), "the stand at the sitter's right");
			helper.assertTrue(level.getBlockState(stand).is(BlockInit.filler_block.get()), "no stand beside the chair");
			helper.assertTrue(level.getBlockEntity(stand) instanceof FillerBlockEntity filler && chair.equals(filler.getMainBlockPos()),
					"the stand does not answer to the chair");

			level.destroyBlock(chair, false);
			helper.assertTrue(level.getBlockState(chair).isAir(), "the chair stayed");
			helper.assertTrue(level.getBlockState(stand).isAir(), "breaking the chair left its stand: " + level.getBlockState(stand));

			placeChair(helper, player, CHAIR);
			level.destroyBlock(stand, false);
			helper.assertTrue(level.getBlockState(stand).isAir(), "the stand stayed");
			helper.assertTrue(level.getBlockState(chair).isAir(), "breaking the stand left the chair: " + level.getBlockState(chair));
			dropsNear(helper, CHAIR).forEach(Entity::discard);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theChairWillNotPlaceWithoutRoomForTheStand(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = harbinger(captured, 3);
			BlockPos chair = helper.absolutePos(CHAIR);
			helper.getLevel().setBlock(chair.west(), Blocks.STONE.defaultBlockState(), 3);
			BlockPlaceContext context = chairPlacement(helper, player, CHAIR);
			helper.assertTrue(BlockInit.transfusion_chair.get().getStateForPlacement(context) == null,
					"the chair would place with stone where its stand goes");
			helper.assertFalse(((BlockItem) BlockInit.transfusion_chair.get().asItem()).place(context).consumesAction(),
					"the item placed the chair anyway");
			helper.assertTrue(helper.getLevel().getBlockState(chair).isAir(), "a chair stands without its stand");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theChairHoldsABagAndACannulaAndDropsThem(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = chairCrafter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = placeChair(helper, player, CHAIR);

			player.setItemInHand(InteractionHand.MAIN_HAND, cowSac(now));
			useChair(helper, player, CHAIR);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the sac stayed in hand: " + captured.said());
			helper.assertTrue(chair.donor().is(ItemInit.vellum_transfusion_sac.get()), "nothing hangs on the hook");
			helper.assertValueEqual(VellumTransfusionSacItem.held(chair.donor()).kind(), java.util.Optional.of(COW), "the hung kind");

			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.titration_cannula.get(), 2));
			useChair(helper, player, CHAIR);
			helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "the cannulas left in hand");
			helper.assertTrue(chair.cannula().is(ItemInit.titration_cannula.get()), "no cannula on the arm");
			helper.assertFalse(chair.hang(player, cowSac(now)), "a second bag hung on a full hook");
			helper.assertFalse(chair.fit(player, new ItemStack(ItemInit.titration_cannula.get())), "a second cannula fitted");

			// Both survive a save and a load, and the client's copy carries them.
			var registries = helper.getLevel().registryAccess();
			CompoundTag saved = chair.saveWithFullMetadata(registries);
			BlockEntity loaded = BlockEntity.loadStatic(chair.getBlockPos(), chair.getBlockState(), saved, registries);
			helper.assertTrue(loaded instanceof TransfusionChairBlockEntity again
					&& again.donor().is(ItemInit.vellum_transfusion_sac.get()) && again.cannula().is(ItemInit.titration_cannula.get()),
					"the chair lost its bag or cannula over a save");
			helper.assertTrue(chair.getUpdateTag(registries).contains("Donor"), "the client is not sent the bag");

			// Sneaking with an empty hand takes the bag first, then the cannula.
			// The hand stays empty: what comes back goes to the first free slot, not the selected one.
			player.getInventory().clearContent();
			player.getInventory().selected = 8;
			player.setShiftKeyDown(true);
			useChair(helper, player, CHAIR);
			helper.assertTrue(chair.donor().isEmpty() && chair.cannula().is(ItemInit.titration_cannula.get()),
					"the first take did not take the bag first");
			helper.assertTrue(player.getInventory().contains(stack -> stack.is(ItemInit.vellum_transfusion_sac.get())), "the bag was not handed back");
			useChair(helper, player, CHAIR);
			helper.assertTrue(chair.cannula().isEmpty(), "the second take left the cannula");
			helper.assertTrue(player.getInventory().contains(stack -> stack.is(ItemInit.titration_cannula.get())), "the cannula was not handed back");
			helper.assertFalse(chair.take(player), "an empty chair gave something");
			player.setShiftKeyDown(false);

			// A broken chair drops what it holds.
			helper.assertTrue(chair.hang(player, cowSac(now)) && chair.fit(player, new ItemStack(ItemInit.titration_cannula.get())),
					"the chair would not take its bag and cannula again");
			helper.getLevel().destroyBlock(chair.getBlockPos(), false);
			List<ItemEntity> drops = dropsNear(helper, CHAIR);
			helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ItemInit.vellum_transfusion_sac.get())),
					"the broken chair kept its bag: " + drops);
			helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ItemInit.titration_cannula.get())),
					"the broken chair kept its cannula: " + drops);
			drops.forEach(Entity::discard);
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void anEmptyBagAndAStrangersHandAreRefused(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer other = CapturedPlayer.create(helper)) {
			ServerPlayer player = chairCrafter(captured);
			TransfusionChairBlockEntity chair = placeChair(helper, player, CHAIR);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemInit.vellum_transfusion_sac.get()));
			useChair(helper, player, CHAIR);
			helper.assertTrue(chair.donor().isEmpty(), "an empty sac hung");
			helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "the empty sac left the hand");
			helper.assertTrue(!captured.chat.isEmpty(), "the empty sac was refused in silence");

			ServerPlayer stranger = harbinger(other, 3);
			stranger.setItemInHand(InteractionHand.MAIN_HAND, cowSac(now(stranger)));
			useChair(helper, stranger, CHAIR);
			helper.assertTrue(chair.donor().isEmpty(), "a stranger who never made a chair hung a bag on it");
			helper.assertTrue(other.said().contains("Craft a") && other.said().contains("yourself"),
					"the stranger was not told why: " + other.said());
			stranger.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			useChair(helper, stranger, CHAIR);
			helper.assertTrue(chair.sitter() == null, "a stranger sat in the chair");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aStarvedTickOnTheHookBecomesAHusk(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = chairCrafter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = placeChair(helper, player, CHAIR);
			ItemStack tick = emptyTick(helper, now);
			tick.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(java.util.Optional.of(COW), 250.0D, now));
			helper.assertTrue(chair.hang(player, tick), "a fed tick would not hang");
			TransfusionChairBlockEntity.serverTick(helper.getLevel(), chair.getBlockPos(), chair.getBlockState(), chair);
			helper.assertTrue(chair.donor().is(ItemInit.engorged_tick.get()), "a fed tick starved on the hook");

			// It ate its last more than a day ago: it starves where it hangs.
			chair.donor().set(DataComponentInit.TRANSFUSION_BLOOD.get(),
					new TransfusionBlood(java.util.Optional.of(COW), 10.0D, now - 3L * 24_000L));
			helper.assertTrue(EngorgedTickItem.starved(chair.donor(), now), "the fixture tick has not starved");
			TransfusionChairBlockEntity.serverTick(helper.getLevel(), chair.getBlockPos(), chair.getBlockState(), chair);
			helper.assertTrue(chair.donor().is(ItemInit.chitinous_husk.get()), "the starved tick still hangs: " + chair.donor());
			helper.assertTrue(chair.take(player), "the husk could not be taken down");
			helper.assertTrue(player.getInventory().contains(stack -> stack.is(ItemInit.chitinous_husk.get())), "the husk was not handed back");
		}
		helper.succeed();
	}

	// ── Task 6: the sitting ──

	/** A Degree 3 sitter who crafted the chair and examined cows, grown only as given (Mortem 200 when nothing is). */
	private static ServerPlayer sitter(CapturedPlayer captured, Object... alignment) {
		ServerPlayer player = chairCrafter(captured);
		align(player, alignment.length == 0 ? new Object[] {MORTEM, 200} : alignment);
		examineCow(player);
		captured.vulnerable();
		return player;
	}

	/** The chair at {@code relative} with a cannula on its arm board, {@code donor} on its hook (unless empty) and {@code player} in it. */
	private static TransfusionChairBlockEntity dressedChair(GameTestHelper helper, ServerPlayer player, BlockPos relative, ItemStack donor) {
		TransfusionChairBlockEntity chair = placeChair(helper, player, relative);
		helper.assertTrue(chair.fit(player, new ItemStack(ItemInit.titration_cannula.get())), "the cannula would not fit");
		if (!donor.isEmpty()) helper.assertTrue(chair.hang(player, donor), "the donor would not hang");
		seat(helper, player, relative);
		return chair;
	}

	/** {@code player} sits in the chair at {@code relative} with an empty hand. */
	private static void seat(GameTestHelper helper, ServerPlayer player, BlockPos relative) {
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.setShiftKeyDown(false);
		useChair(helper, player, relative);
		helper.assertTrue(player.getVehicle() instanceof TransfusionSeatEntity seat && seat.isForChair(helper.absolutePos(relative)),
				"the player is not seated: " + player.getVehicle());
	}

	/** Runs the chair's server tick {@code ticks} times, as that many game ticks would. */
	private static void drip(TransfusionChairBlockEntity chair, int ticks) {
		for (int i = 0; i < ticks; i++) {
			TransfusionChairBlockEntity.serverTick(chair.getLevel(), chair.getBlockPos(), chair.getBlockState(), chair);
		}
	}

	/** The fresh blood left in what hangs on the hook. */
	private static double hungFresh(TransfusionChairBlockEntity chair, long now) {
		return chair.donor().getItem() instanceof TransfusionDonor bag ? bag.freshMl(chair.donor(), now) : 0.0D;
	}

	private static float budget(ServerPlayer player) {
		return HemoCapabilityAccess.getBloodTemperament(player).transfusionShare(now(player));
	}

	private static boolean noSitting(TransfusionChairBlockEntity chair, ServerPlayer player) {
		return !TransfusionService.dripping(player) && !chair.dripping() && chair.sitter() == null && player.getVehicle() == null;
	}

	/** The line was closed exactly once: the sitter heard "ended" once since {@code captured.chat} was cleared. */
	private static void endedOnce(GameTestHelper helper, CapturedPlayer captured) {
		String ended = english("message.hemomancy.transfusion.ended");
		helper.assertValueEqual(captured.chat.stream().filter(ended::equals).count(), 1L, "the drip's ends: " + captured.said());
	}

	/** The seat, left with no rider, is gone after its own next tick. */
	private static void seatGone(GameTestHelper helper, TransfusionSeatEntity seat) {
		helper.assertTrue(seat.getPassengers().isEmpty(), "the seat still carries " + seat.getPassengers());
		seat.tick();
		helper.assertFalse(seat.isAlive(), "a riderless seat outlived its tick");
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSittingMovesTheBudgetOverFiftySeconds(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			helper.assertTrue(player.containerMenu instanceof TransfusionChairMenu, "sitting opened no screen: " + player.containerMenu);
			TransfusionChairMenu menu = (TransfusionChairMenu) player.containerMenu;
			helper.assertTrue(menu.stillValid(player), "the seated sitter's screen is not valid");
			helper.assertValueEqual(menu.pos(), chair.getBlockPos(), "the screen's chair");
			helper.assertTrue(menu.clickMenuButton(player, TransfusionChairMenu.START_BUTTON), "the start button was not taken");
			helper.assertTrue(chair.dripping() && TransfusionService.dripping(player), "the line did not open: " + captured.said());
			TransfusionSeatEntity seat = (TransfusionSeatEntity) player.getVehicle();

			drip(chair, 500);
			helper.assertTrue(seat.dripping(), "the seat does not show the line midway");
			helper.assertTrue(seat.color() != 0, "the line has no colour");
			near(helper, 0.5D, budget(player), "the budget midway");
			drip(chair, 500);
			near(helper, 190.0D, grown(player, MORTEM), "Mortem after a full sitting");
			near(helper, 7.0D, grown(player, ANIMUS), "Animus after a full sitting");
			near(helper, 0.0D, hungFresh(chair, now), "the sac after a full sitting");
			near(helper, 0.0D, budget(player), "the budget after a full sitting");
			helper.assertFalse(chair.dripping() || TransfusionService.dripping(player), "the drip outlived the day's allowance");
			helper.assertFalse(seat.dripping(), "the seat still shows the line");
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after the sitting");
			helper.assertTrue(HarbingerAdvancementGranter.hasAdvancement(player, HarbingerAdvancementGranter.ADV_TRANSFUSED),
					"the first transfusion was not granted");
			helper.assertTrue(player.getVehicle() == seat && chair.sitter() != null, "the sitter was put out of the chair");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void standingUpKeepsWhatMovedAndLeavesTheRest(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the start");
			drip(chair, 500);
			player.stopRiding();
			near(helper, 195.0D, grown(player, MORTEM), "Mortem after half a sitting");
			near(helper, 3.5D, grown(player, ANIMUS), "Animus after half a sitting");
			near(helper, 250.0D, hungFresh(chair, now), "the sac after half a sitting");
			near(helper, 0.5D, budget(player), "the budget after half a sitting");
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after standing up");
			helper.assertTrue(noSitting(chair, player), "a sitting outlived standing up");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSecondSittingWaitsOutAssimilating(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the first start");
			drip(chair, 500);
			player.stopRiding();

			seat(helper, player, CHAIR);
			helper.assertValueEqual(chair.start(player), Refusal.ASSIMILATING, "a second start while Assimilating");
			helper.assertFalse(chair.dripping(), "a line opened while Assimilating");
			player.removeEffect(EffectInit.assimilating);
			TransfusionRules.Shift expected = TransfusionRules.preview(TransfusionService.grown(player),
					TransfusionService.donorSchools(COW, false), budget(player), hungFresh(chair, now));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the second start");
			drip(chair, 1_000);
			helper.assertFalse(chair.dripping(), "the second drip outlived the half left");
			for (EnumBloodTemper school : EnumBloodTemper.values()) {
				near(helper, expected.after()[school.ordinal()], grown(player, school), school + " after the half left");
			}
			near(helper, 0.0D, budget(player), "the budget after the half left");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void milkDoesNotEndAssimilating(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the first start");
			drip(chair, 500);
			player.stopRiding();
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after the sitting");

			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
			player.getMainHandItem().finishUsingItem(helper.getLevel(), player);
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "milk ended Assimilating");
			player.removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.PROTECTED_BY_TOTEM);
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "a totem's cure ended Assimilating");
			seat(helper, player, CHAIR);
			helper.assertValueEqual(chair.start(player), Refusal.ASSIMILATING, "a second start after milk");
			helper.assertFalse(chair.dripping(), "a line opened after milk");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aDonorOfTheBodysOwnSchoolsIsRefusedBeforeTheLineOpens(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured, ANIMUS, 50);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			TransfusionChairMenu menu = (TransfusionChairMenu) player.containerMenu;
			captured.chat.clear();
			menu.clickMenuButton(player, TransfusionChairMenu.START_BUTTON);
			helper.assertTrue(captured.said().contains("Nothing would move"), "the chair did not say why: " + captured.said());
			helper.assertValueEqual(chair.start(player), Refusal.NOTHING_TO_MOVE, "a cow's blood into an Animus body");
			helper.assertFalse(chair.dripping() || TransfusionService.dripping(player), "a line opened");
			near(helper, DonorBloodRules.SAC_ML, hungFresh(chair, now), "the sac");
			near(helper, 50.0D, grown(player, ANIMUS), "Animus");
			near(helper, 1.0D, budget(player), "the budget");
			helper.assertFalse(player.hasEffect(EffectInit.assimilating), "Assimilating with nothing moved");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theBagFailingMidDripEndsIt(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			// A sac clotted down to about a fifth of its blood.
			ServerPlayer player = sitter(captured);
			long now = now(player);
			long age = CoagulationRules.FRESH_WINDOW_TICKS;
			while (DonorBloodRules.sacFreshMl(DonorBloodRules.SAC_ML, 0L, age) > 120.0D) age += CoagulationRules.MINUTE_TICKS;
			double fresh = DonorBloodRules.sacFreshMl(DonorBloodRules.SAC_ML, 0L, age);
			helper.assertTrue(fresh > 0.0D, "the fixture sac clotted through");
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now - age));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the clotting sac's start");
			drip(chair, 1_000);
			double share = fresh / TransfusionRules.FULL_ML;
			helper.assertFalse(chair.dripping() || TransfusionService.dripping(player), "the drip outlived the sac's fresh blood");
			near(helper, 200.0D - 10.0D * share, grown(player, MORTEM), "Mortem from a clotting sac");
			near(helper, 7.0D * share, grown(player, ANIMUS), "Animus from a clotting sac");
			near(helper, 0.0D, hungFresh(chair, now), "the sac's fresh blood");
			near(helper, 1.0D - share, budget(player), "the budget left");
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after the sac ran out");
			player.stopRiding();
			helper.assertTrue(chair.take(player), "the spent sac would not come down");

			// A tick with 100 mL: a fifth of the allowance, and the tick is empty.
			ServerPlayer other = sitter(second);
			ItemStack tick = emptyTick(helper, now);
			tick.set(DataComponentInit.TRANSFUSION_BLOOD.get(), new TransfusionBlood(java.util.Optional.of(COW), 100.0D, now));
			helper.assertTrue(chair.hang(other, tick), "the tick would not hang");
			seat(helper, other, CHAIR);
			helper.assertValueEqual(chair.start(other), Refusal.NONE, "the tick's start");
			drip(chair, 1_000);
			helper.assertFalse(chair.dripping() || TransfusionService.dripping(other), "the drip outlived the tick's load");
			near(helper, 198.0D, grown(other, MORTEM), "Mortem from a tick");
			near(helper, 1.4D, grown(other, ANIMUS), "Animus from a tick");
			helper.assertTrue(chair.donor().is(ItemInit.engorged_tick.get()) && tickItem().kind(chair.donor()) == null,
					"the tick is not empty: " + chair.donor());
			for (EnumBloodTemper school : EnumBloodTemper.values()) {
				helper.assertTrue(grown(other, school) >= 0.0D, school + " went below zero");
			}
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aHardHitEndsTheDripAndALightOneDoesNot(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now(player)));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the start");
			drip(chair, 100);
			TransfusionSeatEntity seat = (TransfusionSeatEntity) player.getVehicle();
			captured.chat.clear();
			player.hurt(player.damageSources().generic(), TransfusionRules.INTERRUPT_DAMAGE - 1.0F);
			helper.assertTrue(chair.dripping() && player.getVehicle() != null, "a light hit ended the drip");
			player.invulnerableTime = 0;
			player.hurt(player.damageSources().generic(), TransfusionRules.INTERRUPT_DAMAGE);
			helper.assertTrue(noSitting(chair, player), "a hard hit left the sitting running");
			endedOnce(helper, captured);
			seatGone(helper, seat);
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after the hit");
			helper.assertTrue(captured.said().contains(english("message.hemomancy.transfusion.interrupted")),
					"the sitter was not told: " + captured.said());
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void breakingTheChairMidDripEndsItOnce(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now(player)));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the start");
			drip(chair, 100);
			captured.chat.clear();
			helper.getLevel().destroyBlock(chair.getBlockPos(), false);
			chair.stop();
			helper.assertTrue(noSitting(chair, player), "breaking the chair left the sitting running");
			helper.assertTrue(player.hasEffect(EffectInit.assimilating), "no Assimilating after the chair broke");
			String ended = english("message.hemomancy.transfusion.ended");
			helper.assertValueEqual(captured.chat.stream().filter(ended::equals).count(), 1L, "the drip's ends: " + captured.said());
			List<ItemEntity> drops = dropsNear(helper, CHAIR);
			helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ItemInit.vellum_transfusion_sac.get())),
					"the broken chair kept its bag: " + drops);
			helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(ItemInit.titration_cannula.get())),
					"the broken chair kept its cannula: " + drops);
			drops.forEach(Entity::discard);
			helper.assertTrue(helper.getLevel().getEntitiesOfClass(TransfusionSeatEntity.class,
					new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16.0D), Entity::isAlive).isEmpty(), "a seat outlived its chair");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void aSecondPlayerCannotTakeAnOccupiedChair(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			long now = now(player);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the start");
			ServerPlayer other = sitter(second);
			other.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			useChair(helper, other, CHAIR);
			helper.assertTrue(other.getVehicle() == null, "a second player sat in an occupied chair");
			helper.assertValueEqual(chair.sitter(), player.getUUID(), "the chair's sitter");
			helper.assertTrue(second.said().contains(english("message.hemomancy.transfusion_chair.occupied")),
					"the second player was not told: " + second.said());
			helper.assertFalse(chair.hang(other, cowSac(now)), "a bag hung over a running line");
			helper.assertFalse(chair.fit(other, new ItemStack(ItemInit.titration_cannula.get())), "a cannula fitted over a running line");
			helper.assertFalse(chair.take(other), "the bag came down from a running line");
			helper.assertFalse(chair.take(player), "the sitter took the bag down from a running line");
			helper.assertTrue(chair.dripping(), "the refusals ended the drip");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void logoutAndDeathLeaveNoSitting(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer player = sitter(captured);
			TransfusionChairBlockEntity chair = dressedChair(helper, player, CHAIR, cowSac(now(player)));
			helper.assertValueEqual(chair.start(player), Refusal.NONE, "the start");
			drip(chair, 100);
			TransfusionSeatEntity seat = (TransfusionSeatEntity) player.getVehicle();
			captured.chat.clear();
			TransientServerStateEvents.endPlayerSession(player);
			helper.assertTrue(noSitting(chair, player), "a logout left the sitting running");
			endedOnce(helper, captured);
			seatGone(helper, seat);

			ServerPlayer other = sitter(second);
			seat(helper, other, CHAIR);
			helper.assertValueEqual(chair.start(other), Refusal.NONE, "the start after a logout");
			drip(chair, 100);
			TransfusionSeatEntity otherSeat = (TransfusionSeatEntity) other.getVehicle();
			helper.assertTrue(otherSeat != seat, "the second sitter rode the dead seat");
			second.chat.clear();
			other.kill();
			helper.assertTrue(other.isDeadOrDying(), "the sitter did not die");
			helper.assertTrue(noSitting(chair, other), "a death left the sitting running");
			endedOnce(helper, second);
			seatGone(helper, otherSeat);

			player.removeEffect(EffectInit.assimilating);
			seat(helper, player, CHAIR);
			helper.assertValueEqual(chair.sitter(), player.getUUID(), "the chair after a death");
		}
		helper.succeed();
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void theMenuShowsEachViewerTheirOwnBudget(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper); CapturedPlayer second = CapturedPlayer.create(helper)) {
			ServerPlayer spent = sitter(captured);
			ServerPlayer fresh = sitter(second);
			TransfusionChairBlockEntity chair = dressedChair(helper, spent, CHAIR, cowSac(now(spent)));
			HemoCapabilityAccess.getBloodTemperament(spent).spendTransfusion(1.0F, now(spent));
			TransfusionView spentView = new TransfusionView(chair, spent);
			TransfusionView freshView = new TransfusionView(chair, fresh);
			helper.assertValueEqual(spentView.get(TransfusionView.BUDGET_X10000), 0, "the spent viewer's budget");
			helper.assertValueEqual(freshView.get(TransfusionView.BUDGET_X10000), 10_000, "the fresh viewer's budget");
			helper.assertValueEqual(spentView.get(TransfusionView.REFUSAL), Refusal.SPENT.ordinal(), "the spent viewer's refusal");
			helper.assertValueEqual(freshView.get(TransfusionView.REFUSAL), Refusal.NONE.ordinal(), "the fresh viewer's refusal");
			helper.assertValueEqual(freshView.get(TransfusionView.FRESH_ML_X10), 5_000, "the sac's fresh blood");
			helper.assertValueEqual(freshView.get(TransfusionView.FLAGS), TransfusionView.CANNULA | TransfusionView.DONOR, "the flags");
			helper.assertValueEqual(freshView.getCount(), TransfusionView.COUNT, "the view's size");
		}
		helper.succeed();
	}

	/** The English the server would show for {@code key}. */
	private static String english(String key) {
		return Component.translatable(key).getString();
	}
}
