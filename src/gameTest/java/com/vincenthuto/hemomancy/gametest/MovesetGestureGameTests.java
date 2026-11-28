package com.vincenthuto.hemomancy.gametest;

import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.MemorySlotRef;
import com.vincenthuto.hemomancy.common.entity.projectile.BloodShotEntity;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.init.MovesetGestureInit;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.moveset.FamilyEntries;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture.Gesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetKit;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.mortem.HungerDrawSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingSessions;
import com.vincenthuto.hemomancy.common.manipulation.moveset.EntryEquip;
import com.vincenthuto.hemomancy.gametest.playthrough.PayloadContexts;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntConsumer;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.*;

/**
 * Blood moveset, stage 3, closing pass: the gesture data the Reliquary, the radial and the HUD show is the data the
 * kits carry, and it names the memories the play code really casts. Blood Shot's release, full charge and accent, the
 * Glacial Grasp's quick release and the Hunger's bite and wrench are driven through the Staff and the memory that
 * answered (its cooldown started) is the one the kit's table names. The fan's two behaviours: a family with a real
 * variant chooses it; a family whose forms ride its gestures never chooses, and a form is equipped at the Reliquary for its own R cast instead.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetGestureGameTests {
	private static final String EMPTY = "empty";
	private static final double BLOOD = 4_000.0D;

	private MovesetGestureGameTests() {
	}

	// ── Fixtures ──

	/**
	 * The memory {@code kit}'s table names for {@code gesture} in {@code slot} for {@code player} now: of the rows on that
	 * input, the last whose memory is known (a later row answers in an earlier's place once learned), else the first.
	 */
	private static String answeredBy(GameTestHelper helper, ServerPlayer player, String kit, MovesetSlot slot, Gesture gesture) {
		List<MovesetGesture> rows = kitOf(helper, kit).gestures(slot).stream().filter(row -> row.gesture() == gesture).toList();
		helper.assertTrue(!rows.isEmpty(), kit + " declares no " + gesture + " in its " + slot);
		String answer = rows.getFirst().ownerId();
		for (MovesetGesture row : rows) if (Moveset.knows(player, ManipulationInit.getByName(row.ownerId()))) answer = row.ownerId();
		return answer;
	}

	/** That {@code kit}'s table names {@code owner} on {@code gesture}: the row the Reliquary shows for it. */
	private static void names(GameTestHelper helper, String kit, MovesetSlot slot, Gesture gesture, String owner) {
		helper.assertTrue(kitOf(helper, kit).gestures(slot).stream().anyMatch(row -> row.gesture() == gesture && row.ownerId().equals(owner)),
				kit + "'s " + gesture + " does not name " + owner + ", which its play code casts");
	}

	private static MovesetKit kitOf(GameTestHelper helper, String kit) {
		Optional<MovesetKit> found = ManipulationInit.getByName(kit).getKit();
		helper.assertTrue(found.isPresent(), kit + " has no kit");
		return found.get();
	}

	private static boolean cooling(ServerPlayer player, String id) {
		return ManipulationInit.getByName(id).getRemainingCooldownTicks(player) > 0L;
	}

	/** Only {@code id} of {@code family} started its cooldown. */
	private static void onlyCooling(GameTestHelper helper, ServerPlayer player, String id, String... family) {
		helper.assertTrue(cooling(player, id), id + ", which the table names, did not answer the gesture");
		for (String other : family) {
			if (!other.equals(id)) helper.assertTrue(!cooling(player, other), other + " answered a gesture the table gives to " + id);
		}
	}

	private static List<BloodShotEntity> shots(GameTestHelper helper, ServerPlayer player) {
		return helper.getLevel().getEntitiesOfClass(BloodShotEntity.class, new AABB(player.blockPosition()).inflate(24.0D),
				shot -> shot.getOwner() == player);
	}

	private static Husk husk(GameTestHelper helper, Vec3 feet) {
		Husk husk = EntityType.HUSK.create(helper.getLevel());
		husk.moveTo(feet.x, feet.y, feet.z, 180.0F, 0.0F);
		husk.setNoAi(true);
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0D);
		husk.setHealth(300.0F);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
		helper.getLevel().addFreshEntity(husk);
		return husk;
	}

	private static void face(ServerPlayer player, Vec3 feet) {
		player.setPos(feet.x, feet.y, feet.z);
		player.setDeltaMovement(Vec3.ZERO);
		player.setYRot(0.0F);
		player.setXRot(0.0F);
		player.setYHeadRot(0.0F);
		player.setYBodyRot(0.0F);
		player.setOldPosAndRot();
		player.yHeadRotO = player.getYHeadRot();
		player.setOnGround(true);
	}

	/** {@code step} once a tick with its index for {@code ticks} ticks, then {@code after}; the player is closed either way. */
	private static void script(GameTestHelper helper, CapturedPlayer captured, int ticks, IntConsumer step, Runnable after) {
		int[] tick = { 0 };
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

	// ── The tables are the kits' ──

	/**
	 * Every kit carries the gestures its table declares, each answered by a registered memory of that family, that
	 * school, or an offer of the kit, and only in a slot the kit fills.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void everyKitCarriesTheGesturesItsTableDeclares(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		int kits = 0;
		for (BloodManipulation entry : ManipulationInit.getAllEntries()) {
			Optional<MovesetKit> kit = entry.getKit();
			if (kit.isEmpty()) continue;
			kits++;
			List<MovesetGesture> rows = kit.get().gestures();
			if (rows.isEmpty() || !rows.equals(MovesetGestureInit.of(entry.getName()))) wrong.add(entry.getName() + ": not its table");
			for (MovesetGesture row : rows) {
				BloodManipulation owner = ManipulationInit.getByName(row.ownerId());
				if (owner == null) {
					wrong.add(entry.getName() + ": " + row.ownerId() + " is not registered");
					continue;
				}
				boolean family = ManipulationFamilyRegistry.baselineId(owner.getName()).equals(ManipulationFamilyRegistry.baselineId(entry.getName()));
				boolean school = owner.getTend() == entry.getTend();
				if (!family && !school && !kit.get().offers().contains(owner.getName())) {
					wrong.add(entry.getName() + ": " + row.ownerId() + " is of neither its family nor its school");
				}
				if (!kit.get().fills(row.slot())) wrong.add(entry.getName() + ": a gesture in the empty " + row.slot());
			}
		}
		helper.assertTrue(kits >= 40, "too few kits: " + kits);
		helper.assertTrue(wrong.isEmpty(), "kits that do not play as their tables say: " + wrong);
		for (MovesetSlot slot : List.of(MovesetSlot.GUARD, MovesetSlot.MOVE)) {
			helper.assertTrue(!Moveset.plainGestures(slot).isEmpty(), "plain blood's " + slot + " has no gestures");
		}
		helper.assertTrue(Moveset.plainGestures(MovesetSlot.LIGHT).equals(Moveset.gestures(ManipulationInit.blood_lash.get(), MovesetSlot.LIGHT)),
				"plain blood's light is not its base owner's tap");
		helper.succeed();
	}

	// ── The gestures are what the play code casts ──

	/** Blood Shot's release fires the plain shot, then Guided once it is learned: the memory its table names each time. */
	@GameTest(template = EMPTY, timeoutTicks = 80)
	public static void bloodShotReleaseIsTheShotItsTableNames(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "blood_shot", "blood_shot");
		Vec3 stand = feet(helper, 10.5D, 12.5D);
		String[] family = { "blood_shot", "guided_blood_shot", "hematic_mortar", "sanguine_halo" };
		helper.startSequence()
				.thenExecute(() -> {
					aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
					String expected = answeredBy(helper, player, "blood_shot", MovesetSlot.HEAVY, Gesture.RELEASE);
					pressStaff(player);
					for (int i = 0; i < 3; i++) useTick(player);
					release(player);
					onlyCooling(helper, player, expected, family);
					shots(helper, player).forEach(Entity::discard);
				})
				.thenWaitUntil(() -> helper.assertTrue(!cooling(player, "blood_shot"), "the shot is still cooling"))
				.thenExecute(() -> {
					learn(player, "guided_blood_shot");
					String expected = answeredBy(helper, player, "blood_shot", MovesetSlot.HEAVY, Gesture.RELEASE);
					helper.assertTrue("guided_blood_shot".equals(expected), "the table does not hand the release to Guided once learned");
					pressStaff(player);
					for (int i = 0; i < 3; i++) useTick(player);
					release(player);
					onlyCooling(helper, player, expected, family);
					shots(helper, player).forEach(Entity::discard);
				})
				.thenExecute(captured::close)
				.thenSucceed();
	}

	/** Blood Shot's accent raises the Halo and its full charge lobs the Mortar: the memories its table names for them. */
	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void bloodShotAccentAndFullChargeAreTheFormsItsTableNames(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_shot", "blood_shot", "hematic_mortar", "sanguine_halo");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 1.6D, -10.0D));
			pressStaff(player);
			for (int i = 0; i < 2; i++) useTick(player);
			String accent = answeredBy(helper, player, "blood_shot", MovesetSlot.HEAVY, Gesture.ACCENT);
			helper.assertTrue(SculptingSessions.accent(player), "the accent was refused");
			helper.assertTrue(cooling(player, accent), accent + ", which the table names for the accent, did not answer it");
			String full = answeredBy(helper, player, "blood_shot", MovesetSlot.HEAVY, Gesture.FULL_CHARGE);
			BloodManipulation mortar = ManipulationInit.getByName(full);
			for (int i = 0; i < mortar.getRequiredChargeTicks() + 2; i++) useTick(player);
			release(player);
			try {
				helper.assertTrue(cooling(player, full), full + ", which the table names for the full charge, did not answer it");
				helper.assertTrue(!cooling(player, "blood_shot"), "the full charge fired the plain shot");
			} finally {
				helper.getLevel().getEntitiesOfClass(BloodShotEntity.class, new AABB(player.blockPosition()).inflate(24.0D),
						shot -> shot.getOwner() == player || shot.isOrbitingFor(player.getUUID())).forEach(Entity::discard);
			}
		}
		helper.succeed();
	}

	/** The Glacial Grasp's quick release bursts the form its table names, through that form's own cast. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void graspQuickReleaseIsThePulseItsTableNames(GameTestHelper helper) {
		clear(helper);
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "glacial_grasp", "glacial_grasp");
			learn(player, "cryogenic_pulse");
			learn(player, "rimebound_sentence");
			Vec3 stand = feet(helper, 10.5D, 12.5D);
			aim(player, stand, stand.add(0.0D, 30.0D, -1.0D));
			String expected = answeredBy(helper, player, "glacial_grasp", MovesetSlot.HEAVY, Gesture.QUICK_RELEASE);
			pressStaff(player);
			useTick(player);
			release(player);
			onlyCooling(helper, player, expected, "glacial_grasp", "cryogenic_pulse", "rimebound_sentence");
		}
		helper.succeed();
	}

	/** The Hunger's quick release bites through Insatiable Hunger's cast, the memory its table names for it. */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void hungerQuickReleaseIsTheBiteItsTableNames(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "insatiable_hunger", "insatiable_hunger");
		holdStaff(player);
		CapturedPlayer.endSpawnProtection(player);
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		String expected = answeredBy(helper, player, "insatiable_hunger", MovesetSlot.HEAVY, Gesture.QUICK_RELEASE);
		script(helper, captured, 3, now -> {
			if (now == 0) pressStaff(player);
			if (now < 2) heavy(player);
			if (now == 2) release(player);
		}, () -> {
			onlyCooling(helper, player, expected, "insatiable_hunger", "exsanguinate", "fruiting_contagion");
			husk.discard();
		});
	}

	/** The latched accent is Exsanguinate's wrench, an accent the table gives Exsanguinate. */
	@GameTest(template = EMPTY, timeoutTicks = 30)
	public static void hungerLatchedAccentIsTheWrenchItsTableNames(GameTestHelper helper) {
		clear(helper);
		CapturedPlayer captured = CapturedPlayer.create(helper);
		ServerPlayer player = captured.player;
		prepare(player, BLOOD, "insatiable_hunger", "insatiable_hunger");
		learn(player, "exsanguinate");
		holdStaff(player);
		CapturedPlayer.endSpawnProtection(player);
		Vec3 stand = feet(helper, 10.5D, 2.5D);
		face(player, stand);
		Husk husk = husk(helper, stand.add(0.0D, 0.0D, 4.0D));
		script(helper, captured, 9, now -> {
			if (now == 0) pressStaff(player);
			heavy(player);
		}, () -> {
			helper.assertTrue(HungerDrawSculpting.latched(player) == husk.getId(), "fixture: the tether did not latch");
			husk.setHealth(75.0F);
			names(helper, "insatiable_hunger", MovesetSlot.HEAVY, Gesture.ACCENT, "exsanguinate");
			helper.assertTrue(SculptingSessions.accent(player), "the wrench was refused");
			onlyCooling(helper, player, "exsanguinate", "insatiable_hunger", "exsanguinate", "fruiting_contagion");
			release(player);
			if (husk.isAlive()) husk.discard();
		});
	}

	// ── The fan ──

	/**
	 * A family whose play code reads the chosen variant offers it: a release on a real choice chooses it, the server
	 * takes it, and shift equips a form for its own R cast instead. The baseline clears the choice.
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void theFanChoosesARealVariant(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "blood_binding", "blood_binding");
			learn(player, "chain_blood_binding");
			helper.assertTrue(Moveset.choosesVariant("blood_binding") && Moveset.isChoice("blood_binding", "chain_blood_binding"),
					"Blood Binding's forms, each with its own kit, are not choices");
			helper.assertTrue(FamilyEntries.choose(player, "blood_binding", "chain_blood_binding"), "the server refused a real variant");
			helper.assertTrue("chain_blood_binding".equals(Moveset.variant(player, "blood_binding")), "the chosen variant does not answer");
			// The others whose play code reads the variant: the Avatar's stage, the needle Fan, the Hunger's communion.
			helper.assertTrue(Moveset.isChoice("summon_avatar", "summon_avatar_legs"), "the Avatar's stage is no choice");
			helper.assertTrue(Moveset.isChoice("blood_needle", "blood_needle_fan"), "the needle Fan is no choice");
			helper.assertTrue(Moveset.isChoice("insatiable_hunger", "carrion_communion"), "the Hunger's communion is no choice");
			// A form of a choosing family that rides a gesture is still no choice.
			helper.assertTrue(!Moveset.isChoice("blood_needle", "blood_needle_lance"), "the Lance, which rides the hold, was a choice");
			helper.assertTrue(!Moveset.isChoice("insatiable_hunger", "exsanguinate"), "Exsanguinate, which rides the accent, was a choice");
			learn(player, "exsanguinate");
			helper.assertTrue(!FamilyEntries.choose(player, "insatiable_hunger", "exsanguinate"), "the server took a gesture's form as a variant");
		}
		helper.succeed();
	}

	/**
	 * A family whose forms ride its gestures has nothing to choose at the Cradle: the server refuses a variant, and a form
	 * with an R cast of its own is equipped at the Reliquary as itself (2026-11-27).
	 */
	@GameTest(template = EMPTY, timeoutTicks = 20)
	public static void aGestureFormIsEquippedForItsRCastNotChosen(GameTestHelper helper) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper)) {
			ServerPlayer player = captured.player;
			prepare(player, BLOOD, "glacial_grasp", "glacial_grasp");
			learn(player, "cryogenic_pulse");
			for (String family : List.of("blood_shot", "blood_cloud", "scalding_updraft", "glacial_grasp", "synaptic_jolt",
					"hematic_rebuke", "sanguine_magnetism", "hematic_flare", "umbral_rend", "umbral_step")) {
				helper.assertTrue(!Moveset.choosesVariant(family), family + "'s forms ride its gestures, yet the fan offers a choice");
			}
			helper.assertTrue(!FamilyEntries.choose(player, "glacial_grasp", "cryogenic_pulse"), "the server took a gesture's form as a variant");
			IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
			helper.assertTrue(known.getFamilyVariant("glacial_grasp").isEmpty(), "a refused variant was stored");
			EntryEquip.request(player, "cryogenic_pulse", true);
			helper.assertTrue(known.isManipEquipped(ManipulationInit.cryogenic_pulse.get()), "the form was not equipped for its R cast");
			helper.assertTrue(!known.isManipEquipped(ManipulationInit.glacial_grasp.get()) || known.getEquippedManipNames()
					.contains("cryogenic_pulse"), "the form was equipped as its family");
		}
		helper.succeed();
	}
}
