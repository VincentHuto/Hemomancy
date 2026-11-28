package com.vincenthuto.hemomancy.gametest;

import com.mojang.authlib.GameProfile;
import com.vincenthuto.hemomancy.Hemomancy;
import com.vincenthuto.hemomancy.common.block.harbinger.crafting.SomaticLoomBlock;
import com.vincenthuto.hemomancy.common.block.harbinger.rite.BrazierBlock;
import com.vincenthuto.hemomancy.common.capability.HemoCapabilityAccess;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.bloodvolume.IBloodVolume;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.IKnownManipulations;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationGrantHelper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulationGrantHelper.MemoryGrantStatus;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.entity.boss.saint.EnumSaintType;
import com.vincenthuto.hemomancy.common.init.BlockInit;
import com.vincenthuto.hemomancy.common.init.ItemInit;
import com.vincenthuto.hemomancy.common.init.ManipulationInit;
import com.vincenthuto.hemomancy.common.init.MovesetGestureInit;
import com.vincenthuto.hemomancy.common.item.harbinger.memories.BloodMemoryItem;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.ManipLevel;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationRankGates;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFamilyRegistry;
import com.vincenthuto.hemomancy.common.manipulation.family.ManipulationFormDefinition;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovePart;
import com.vincenthuto.hemomancy.common.manipulation.moveset.Moveset;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetGesture;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetKit;
import com.vincenthuto.hemomancy.common.manipulation.moveset.MovesetSlot;
import com.vincenthuto.hemomancy.common.manipulation.moveset.StaffGrip;
import com.vincenthuto.hemomancy.common.manipulation.saint.CanonGifts;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingDispatcher;
import com.vincenthuto.hemomancy.common.recipe.MemoryWeavingRecipe;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.SomaticLoomBlockEntity;
import com.vincenthuto.hemomancy.common.tile.harbinger.crafting.SomaticWeaveRules;
import com.vincenthuto.hemomancy.common.tile.harbinger.rite.IronBrazierBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.holdStaff;
import static com.vincenthuto.hemomancy.gametest.MovesetFixtures.learn;

/**
 * Blood moveset, stage 3 (the Loom and the Degrees; closing pass): every memory tied to the moveset is learned at the
 * Brazier only at its Degree, a form only once its baseline is known at the form's mastery level, and its slot or
 * gesture wakes only then. Walks the registry, not a hand list: plain blood's owners, every Temper's school owners, every
 * kit's owners and every gesture the Reliquary reads ({@link Moveset#gestures}). Before the grant, with a family of the
 * Temper active, the slot is answered by plain blood or the family's baseline, never by the unknown memory and never by
 * nothing; after it, by the memory. One test per Temper, each failure naming its memory. The last three weave a
 * moveset memory at each Loom stage, burn it at a lit Iron Brazier through the real rite and see its slot wake.
 */
@GameTestHolder("strand_validation")
@PrefixGameTestTemplate(false)
public final class MovesetUnlockGameTests {
	private static final String EMPTY = "empty";
	private static final String PLAIN = "plain blood";
	private static final String NOTHING = "nothing";
	private static final MovesetSlot[] SCHOOL_SLOTS = {MovesetSlot.LIGHT, MovesetSlot.GUARD, MovesetSlot.MOVE};

	private MovesetUnlockGameTests() {
	}

	// ── The walk, one test per Temper ──

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void plainBloodsOwnersUnlockAtTheirDegree(GameTestHelper helper) {
		List<String> failures = new ArrayList<>();
		Map<String, BloodManipulation> owners = new LinkedHashMap<>();
		for (MovesetSlot slot : new MovesetSlot[] {MovesetSlot.LIGHT, MovesetSlot.HEAVY, MovesetSlot.GUARD}) {
			Moveset.baseOwner(slot).ifPresentOrElse(owner -> owners.putIfAbsent(owner.getName(), owner),
					() -> failures.add("plain blood's " + slot + ": no base owner registered"));
		}
		for (MovePart part : MovePart.values()) {
			Moveset.moveOwner(part).ifPresentOrElse(owner -> owners.putIfAbsent(owner.getName(), owner),
					() -> failures.add("plain blood's " + part + ": no movement owner registered"));
		}
		for (BloodManipulation owner : owners.values()) {
			degreeGate(helper, owner, failures);
			plainWake(helper, owner, failures);
		}
		finish(helper, failures);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void animusMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.ANIMUS);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void flammeusMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.FLAMMEUS);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void congeatioMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.CONGEATIO);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void ferricMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.FERRIC);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void ductilisMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.DUCTILIS);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void luxMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.LUX);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void mortemMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.MORTEM);
	}

	@GameTest(template = EMPTY, timeoutTicks = 40)
	public static void tenebrisMovesetUnlocksAtItsDegrees(GameTestHelper helper) {
		walk(helper, EnumBloodTemper.TENEBRIS);
	}

	/**
	 * Every owner of {@code temper}'s moveset: its three school moves, the slot owners of every kit of the Temper, and the
	 * gesture owners of those kits. Each is gated at the Brazier by its Degree (and a form by its mastery), and wakes in
	 * its slot only once granted.
	 */
	private static void walk(GameTestHelper helper, EnumBloodTemper temper) {
		List<String> failures = new ArrayList<>();
		Set<String> gated = new java.util.HashSet<>();

		// School slots, with another family of the Temper active.
		for (MovesetSlot slot : SCHOOL_SLOTS) {
			Optional<BloodManipulation> owner = Moveset.schoolOwner(temper, slot);
			if (owner.isEmpty()) {
				// Animus's light and movement are plain blood's own (the framework); every other gap is a missing move.
				if (!(temper == EnumBloodTemper.ANIMUS && slot != MovesetSlot.GUARD)) failures.add(temper + " " + slot + ": no school move");
				continue;
			}
			if (gated.add(owner.get().getName())) gateAll(helper, owner.get(), failures);
			Optional<BloodManipulation> family = familyLeaving(temper, slot, owner.get());
			if (family.isEmpty()) {
				// The school move is its Temper's only family that leaves the slot open (Lux's glint is the Flare family's
				// own light): it is reached through its own kit, which the kit walk below wakes.
				if (!canBeFamily(owner.get())) {
					failures.add(owner.get().getName() + " [school " + slot + "]: no " + temper + " family to answer it under");
				}
				continue;
			}
			wake(helper, owner.get(), slot, family.get(), null, "school " + slot + " under " + family.get().getName(), failures, List.of());
		}

		// Kit owners: the family active (through its baseline and chosen variant when the kit is a form's). A school move
		// with no heavy of its own is never a family (it takes no slot), and plain blood's owners are no family either:
		// both are woken above, under another family, or by the plain-blood test.
		int gestures = 0;
		for (BloodManipulation kitHolder : kitsOf(temper)) {
			MovesetKit kit = kitHolder.getKit().orElseThrow();
			boolean family = canBeFamily(kitHolder);
			BloodManipulation entry = entryFor(kitHolder);
			String variant = entry == kitHolder ? null : kitHolder.getName();
			for (MovesetSlot slot : MovesetSlot.values()) {
				Optional<String> slotOwner = slotOwner(kitHolder, kit, slot);
				if (slotOwner.isEmpty()) continue;
				BloodManipulation owner = ManipulationInit.getByName(slotOwner.get());
				if (owner == null) {
					failures.add(kitHolder.getName() + " " + slot + ": its kit names an unregistered owner " + slotOwner.get());
					continue;
				}
				if (gated.add(owner.getName())) gateAll(helper, owner, failures);
				if (family) wake(helper, owner, slot, entry, variant, "kit of " + kitHolder.getName() + " " + slot, failures, List.of());
			}
			// Gesture owners the slot-level owner does not already cover: forms and offers spread over the gestures. A
			// school move's gestures are played under another family of the Temper, with the school move known.
			for (MovesetSlot slot : MovesetSlot.values()) {
				Optional<String> slotOwner = slotOwner(kitHolder, kit, slot);
				for (MovesetGesture row : Moveset.gestures(kitHolder, slot)) {
					if (slotOwner.filter(row.ownerId()::equals).isPresent() || row.ownerId().equals(kitHolder.getName())) continue;
					BloodManipulation owner = ManipulationInit.getByName(row.ownerId());
					if (owner == null) {
						failures.add(kitHolder.getName() + " " + slot + " " + row.gesture() + ": gesture names an unregistered owner " + row.ownerId());
						continue;
					}
					if (gated.add(owner.getName())) gateAll(helper, owner, failures);
					if (family) {
						gestureWake(helper, owner, row, entry, variant, kitHolder, List.of(), failures);
					} else {
						Optional<BloodManipulation> under = familyLeaving(temper, slot, kitHolder);
						if (under.isEmpty()) {
							failures.add(owner.getName() + " [gesture of " + kitHolder.getName() + "]: no " + temper + " family to play it under");
							continue;
						}
						gestureWake(helper, owner, row, under.get(), null, kitHolder, List.of(kitHolder), failures);
					}
					gestures++;
				}
			}
		}
		boolean hasForms = kitsOf(temper).stream().anyMatch(holder -> MovesetGestureInit.of(holder.getName()).stream()
				.anyMatch(row -> !row.ownerId().equals(holder.getName())));
		if (hasForms && gestures == 0) failures.add(temper + ": its kits have gestures of other memories, but none was walked");
		helper.assertTrue(!gated.isEmpty(), temper + " has no moveset owner at all");
		finish(helper, failures);
	}

	// ── Gates at the Brazier ──

	/** The Degree gate, then the form's mastery gate when it is one. */
	private static void gateAll(GameTestHelper helper, BloodManipulation owner, List<String> failures) {
		degreeGate(helper, owner, failures);
		if (ManipulationFamilyRegistry.form(owner.getName()).isPresent()) masteryGate(helper, owner, failures);
	}

	/**
	 * One Degree below the memory's learn Degree the Brazier refuses it with the rank reason; at the learn Degree it is
	 * granted. A form's baseline is known at the form's level throughout, so only the Degree is tried.
	 */
	private static void degreeGate(GameTestHelper helper, BloodManipulation owner, List<String> failures) {
		Item memory = memoryItem(owner);
		if (memory == null) {
			failures.add(owner.getName() + ": no memory item to burn");
			return;
		}
		int degree = ManipulationRankGates.minDegreeFor(owner);
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile(owner.getName() + "/degree"))) {
			ServerPlayer player = captured.player;
			activeBlood(player);
			readyBaseline(player, owner, 0);
			endTrial(player, owner);
			if (degree > 0) {
				setDegree(player, degree - 1);
				MemoryGrantStatus below = KnownManipulationGrantHelper.checkMemoryGrant(player, owner, memory).status();
				if (below != MemoryGrantStatus.RANK_TOO_LOW) {
					failures.add(owner.getName() + ": at Degree " + (degree - 1) + " the Brazier answered " + below + ", not RANK_TOO_LOW");
				}
			}
			setDegree(player, degree);
			var at = KnownManipulationGrantHelper.checkMemoryGrant(player, owner, memory);
			if (!at.success()) failures.add(owner.getName() + ": refused at its learn Degree " + degree + ": " + at.status());
		}
	}

	/** A form at its Degree: refused with no baseline, and with the baseline a level short; granted at the level. */
	private static void masteryGate(GameTestHelper helper, BloodManipulation owner, List<String> failures) {
		ManipulationFormDefinition form = ManipulationFamilyRegistry.form(owner.getName()).orElseThrow();
		Item memory = memoryItem(owner);
		if (memory == null) return;
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile(owner.getName() + "/mastery"))) {
			ServerPlayer player = captured.player;
			activeBlood(player);
			endTrial(player, owner);
			setDegree(player, ManipulationRankGates.minDegreeFor(owner));
			MemoryGrantStatus bare = KnownManipulationGrantHelper.checkMemoryGrant(player, owner, memory).status();
			if (bare != MemoryGrantStatus.MASTERY_TOO_LOW) {
				failures.add(owner.getName() + ": with its baseline unknown the Brazier answered " + bare + ", not MASTERY_TOO_LOW");
			}
			readyBaseline(player, owner, -1);
			MemoryGrantStatus shy = KnownManipulationGrantHelper.checkMemoryGrant(player, owner, memory).status();
			if (shy != MemoryGrantStatus.MASTERY_TOO_LOW) {
				failures.add(owner.getName() + ": with its baseline at level " + (form.requiredLevel() - 1) + " the Brazier answered "
						+ shy + ", not MASTERY_TOO_LOW");
			}
			readyBaseline(player, owner, 0);
			var met = KnownManipulationGrantHelper.checkMemoryGrant(player, owner, memory);
			if (!met.success()) {
				failures.add(owner.getName() + ": refused with its baseline at mastery " + form.requiredLevel() + ": " + met.status());
			}
		}
	}

	// ── Waking ──

	/**
	 * With {@code entry} the active family (and {@code variant} chosen, when the kit is a form's), {@code slot} is
	 * answered by plain blood or the baseline while {@code owner} is unknown, and by {@code owner} once the Brazier grants
	 * it at its Degree.
	 */
	private static void wake(GameTestHelper helper, BloodManipulation owner, MovesetSlot slot, BloodManipulation entry,
			String variant, String where, List<String> failures, List<BloodManipulation> alsoKnown) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile(owner.getName() + "/" + where))) {
			ServerPlayer player = captured.player;
			caster(player, entry, owner, variant);
			alsoKnown.forEach(known -> learn(player, known.getName()));
			String before = answer(player, slot);
			if (before.equals(owner.getName())) failures.add(owner.getName() + " [" + where + "]: answered the slot before it was known");
			if (before.equals(NOTHING)) failures.add(owner.getName() + " [" + where + "]: nothing answered the slot before it was known");
			if (!grant(player, owner, where, failures)) return;
			String after = answer(player, slot);
			if (!after.equals(owner.getName())) {
				failures.add(owner.getName() + " [" + where + "]: once known the slot was answered by " + after);
			}
		}
	}

	/**
	 * A gesture's owner rides its kit's slot: unknown, its row is dim, the slot is still answered (by the kit, its school
	 * or plain blood) and never by it; granted, its row is lit and the slot still answers.
	 */
	private static void gestureWake(GameTestHelper helper, BloodManipulation owner, MovesetGesture row, BloodManipulation entry,
			String variant, BloodManipulation kitHolder, List<BloodManipulation> alsoKnown, List<String> failures) {
		String where = "gesture " + row.slot() + " " + row.gesture() + " of " + kitHolder.getName() + " under " + entry.getName();
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile(owner.getName() + "/" + where))) {
			ServerPlayer player = captured.player;
			caster(player, entry, owner, variant);
			alsoKnown.forEach(known -> learn(player, known.getName()));
			String before = answer(player, row.slot());
			if (Moveset.knows(player, owner)) failures.add(owner.getName() + " [" + where + "]: lit before it was known");
			if (before.equals(owner.getName()) || before.equals(NOTHING)) {
				failures.add(owner.getName() + " [" + where + "]: before it was known the slot was answered by " + before);
			}
			if (!grant(player, owner, where, failures)) return;
			if (!Moveset.knows(player, owner)) failures.add(owner.getName() + " [" + where + "]: still dim once granted");
			String after = answer(player, row.slot());
			if (after.equals(NOTHING)) failures.add(owner.getName() + " [" + where + "]: nothing answered the slot once it was known");
			if (!alsoKnown.isEmpty() && !after.equals(kitHolder.getName())) {
				failures.add(owner.getName() + " [" + where + "]: the school move " + kitHolder.getName() + " did not answer, " + after + " did");
			}
		}
	}

	/** Plain blood's own owner: its slot or movement part answers only once it is known. */
	private static void plainWake(GameTestHelper helper, BloodManipulation owner, List<String> failures) {
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile(owner.getName() + "/plain"))) {
			ServerPlayer player = captured.player;
			caster(player, null, owner, null);
			if (plainAnswers(player, owner)) failures.add(owner.getName() + " [plain blood]: answered before it was known");
			if (!grant(player, owner, "plain blood", failures)) return;
			if (!plainAnswers(player, owner)) failures.add(owner.getName() + " [plain blood]: did not answer once known");
		}
	}

	private static boolean plainAnswers(ServerPlayer player, BloodManipulation owner) {
		boolean answers = false;
		for (MovePart part : MovePart.values()) {
			if (Moveset.moveOwner(part).filter(owner::equals).isPresent()) answers |= Moveset.knows(player, owner);
		}
		if (Moveset.baseOwner(MovesetSlot.LIGHT).filter(owner::equals).isPresent()) answers |= Moveset.baseLight(player).isPresent();
		for (MovesetSlot slot : new MovesetSlot[] {MovesetSlot.HEAVY, MovesetSlot.GUARD}) {
			if (Moveset.baseOwner(slot).filter(owner::equals).isEmpty()) continue;
			answers |= Moveset.held(player, slot).map(SculptingDispatcher.Selected::manipulation).filter(owner::equals).isPresent()
					|| (owner.getKit().flatMap(kit -> kit.held(slot)).isEmpty() && Moveset.knows(player, owner));
		}
		return answers;
	}

	/**
	 * Who answers {@code slot} now: a memory's id, plain blood, or nothing. The guard key always guards in the weapon
	 * grip (the plain block stands in); the movement key's plain rush needs its owner known.
	 */
	private static String answer(ServerPlayer player, MovesetSlot slot) {
		return switch (slot) {
			case HEAVY -> Moveset.held(player, slot).map(selected -> nameOrPlain(slot, selected.manipulation())).orElse(NOTHING);
			case GUARD -> Moveset.held(player, slot).map(selected -> nameOrPlain(slot, selected.manipulation()))
					.orElse(Moveset.guardArmed(player) ? PLAIN : NOTHING);
			case LIGHT -> Moveset.answering(player, slot).map(BloodManipulation::getName)
					.orElse(Moveset.baseLight(player).isPresent() ? PLAIN : NOTHING);
			case MOVE -> Moveset.answering(player, slot).map(BloodManipulation::getName)
					.orElse(Moveset.moveOwner(MovePart.RUSH).filter(rush -> Moveset.knows(player, rush)).isPresent() ? PLAIN : NOTHING);
		};
	}

	private static String nameOrPlain(MovesetSlot slot, BloodManipulation owner) {
		return Moveset.baseOwner(slot).filter(owner::equals).isPresent() ? PLAIN : owner.getName();
	}

	// ── The caster ──

	/**
	 * Active blood, the verbs and plain blood's owners known (all but {@code owner}), {@code entry} equipped and selected
	 * as the active family and known unless it is {@code owner}, {@code variant} chosen, a form owner's baseline at its
	 * level, the Staff in the weapon grip. Degree 0: the grant sets its own.
	 */
	private static void caster(ServerPlayer player, BloodManipulation entry, BloodManipulation owner, String variant) {
		activeBlood(player);
		IKnownManipulations known = HemoCapabilityAccess.getKnownManipulations(player);
		known.getKnownManips().put(ManipulationInit.blood_projection.get(), new ManipLevel(1, 0));
		known.getKnownManips().put(ManipulationInit.blood_absorption.get(), new ManipLevel(1, 0));
		for (BloodManipulation plain : plainOwners()) if (!plain.equals(owner)) learn(player, plain.getName());
		if (entry != null && !entry.equals(owner)) learn(player, entry.getName());
		readyBaseline(player, owner, 0);
		known.setEquippedManipNames(entry == null ? List.of() : List.of(entry.getName()));
		MovesetFixtures.moveset(player, entry == null ? null : entry.getName());
		if (entry != null && variant != null) known.setFamilyVariant(entry.getName(), variant);
		known.setStaffGrip(StaffGrip.WEAPON);
		holdStaff(player);
	}

	/** The Brazier's grant at the owner's own Degree, as the rite's completion calls it. */
	private static boolean grant(ServerPlayer player, BloodManipulation owner, String where, List<String> failures) {
		setDegree(player, ManipulationRankGates.minDegreeFor(owner));
		endTrial(player, owner);
		var granted = KnownManipulationGrantHelper.grantMemory(player, owner, memoryItem(owner));
		if (!granted.success()) failures.add(owner.getName() + " [" + where + "]: the Brazier refused it at its Degree: " + granted.status());
		return granted.success();
	}

	private static void activeBlood(ServerPlayer player) {
		IBloodVolume volume = HemoCapabilityAccess.getBloodVolume(player);
		volume.setActive(true);
		volume.setMaxBloodVolume(5_000.0D);
		volume.setBloodVolume(4_000.0D);
	}

	private static void setDegree(ServerPlayer player, int degree) {
		HemoCapabilityAccess.getInitiatoryDegree(player).setDegreeNumber(degree);
	}

	/** A Saint's gift also needs its Saint's trial ended; recorded so only the Degree is tried. */
	private static void endTrial(ServerPlayer player, BloodManipulation owner) {
		EnumSaintType saint = CanonGifts.saintOf(owner);
		if (saint != null) HemoCapabilityAccess.getInitiatoryDegree(player).recordSaintTrialEnded(saint);
	}

	/** For a family form, its baseline known at the form's level plus {@code offset}; nothing for any other memory. */
	private static void readyBaseline(ServerPlayer player, BloodManipulation owner, int offset) {
		ManipulationFamilyRegistry.form(owner.getName()).ifPresent(form -> {
			BloodManipulation baseline = ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(owner.getName()));
			HemoCapabilityAccess.getKnownManipulations(player).getKnownManips()
					.put(baseline, new ManipLevel(Math.max(0, form.requiredLevel() + offset), 0));
		});
	}

	// ── The registry ──

	private static List<BloodManipulation> plainOwners() {
		List<BloodManipulation> owners = new ArrayList<>();
		for (MovesetSlot slot : new MovesetSlot[] {MovesetSlot.LIGHT, MovesetSlot.HEAVY, MovesetSlot.GUARD}) {
			Moveset.baseOwner(slot).filter(owner -> !owners.contains(owner)).ifPresent(owners::add);
		}
		for (MovePart part : MovePart.values()) Moveset.moveOwner(part).filter(owner -> !owners.contains(owner)).ifPresent(owners::add);
		return owners;
	}

	private static List<BloodManipulation> registered() {
		return ManipulationInit.MANIPS_TYPE_REGISTRY.stream().sorted(Comparator.comparing(BloodManipulation::getName)).toList();
	}

	/** Every memory of {@code temper} with a kit, in name order. */
	private static List<BloodManipulation> kitsOf(EnumBloodTemper temper) {
		return registered().stream().filter(manip -> manip.getTend() == temper && manip.getKit().isPresent()).toList();
	}

	/**
	 * Whether {@code manip} can be the active family: a heavy family the Cradle can choose ({@link Moveset#heavyFamily}),
	 * not a Living weapon form and not plain blood's own owner. A school move with no heavy, a memory cast only on R and a
	 * tool never are.
	 */
	private static boolean canBeFamily(BloodManipulation manip) {
		return Moveset.heavyFamily(manip) && !manip.getName().startsWith("conjure_") && !plainOwners().contains(manip);
	}

	/** The memory a kit is reached through: a form's kit through its baseline (the variant chosen), else itself. */
	private static BloodManipulation entryFor(BloodManipulation kitHolder) {
		if (ManipulationFamilyRegistry.form(kitHolder.getName()).isEmpty()) return kitHolder;
		return ManipulationInit.getByName(ManipulationFamilyRegistry.baselineId(kitHolder.getName()));
	}

	/** The memory that answers {@code slot} for this kit: a held move's paying owner, or the kit's own memory. */
	private static Optional<String> slotOwner(BloodManipulation kitHolder, MovesetKit kit, MovesetSlot slot) {
		return switch (slot) {
			case HEAVY, GUARD -> kit.held(slot).map(move -> move.ownerId());
			case LIGHT -> kit.light().map(strike -> kitHolder.getName());
			case MOVE -> kit.move().map(step -> kitHolder.getName());
		};
	}

	/**
	 * A family of {@code temper} that leaves {@code slot} to the school: a ring entry of the Temper, not a form and not
	 * the owner, whose kit does not fill the slot; the first by name.
	 */
	private static Optional<BloodManipulation> familyLeaving(EnumBloodTemper temper, MovesetSlot slot, BloodManipulation owner) {
		List<BloodManipulation> candidates = registered().stream()
				.filter(manip -> manip.getTend() == temper && !manip.equals(owner))
				.filter(manip -> ManipulationFamilyRegistry.form(manip.getName()).isEmpty())
				.filter(MovesetUnlockGameTests::canBeFamily)
				.filter(manip -> manip.getKit().map(kit -> !kit.fills(slot)).orElse(true))
				.toList();
		return candidates.stream().findFirst();
	}

	private static final Map<String, Item> MEMORIES = new java.util.HashMap<>();

	/** The memory item that teaches {@code owner}, or null. */
	private static Item memoryItem(BloodManipulation owner) {
		if (MEMORIES.isEmpty()) {
			for (Item item : BuiltInRegistries.ITEM) {
				if (item instanceof BloodMemoryItem memory && memory.getManip() != null) MEMORIES.putIfAbsent(memory.getManip().getName(), item);
			}
		}
		return MEMORIES.get(owner.getName());
	}

	private static GameProfile profile(String key) {
		UUID id = UUID.nameUUIDFromBytes(("moveset-unlock:" + key).getBytes(StandardCharsets.UTF_8));
		return new GameProfile(id, "unl_" + id.toString().substring(0, 8));
	}

	private static void finish(GameTestHelper helper, List<String> failures) {
		if (!failures.isEmpty()) helper.fail(failures.size() + " unlock failure(s):\n  " + String.join("\n  ", failures));
		helper.succeed();
	}

	// ── One real weave per Loom stage ──

	/** Base Loom: Ferric Recoil (Mediocritas, D1) woven, burned, and the Ferric movement key is the Recoil. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void baseLoomWeavesFerricRecoilAndTheMovementWakes(GameTestHelper helper) {
		weaveBurnAndWake(helper, "ferric_recoil", 0, "sanguine_magnetism", MovesetSlot.MOVE, false);
	}

	/** Ganglionic Loom: the Hematic Tide (Magister, D5) woven, burned, and the tide answers its own heavy. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void ganglionicLoomWeavesTheTideAndTheHeavyWakes(GameTestHelper helper) {
		weaveBurnAndWake(helper, "hematic_tide", 1, "hematic_tide", MovesetSlot.HEAVY, false);
	}

	/** Cortical Loom: White Verdict (Perfectus, D6, the Flare's level-4 form) woven, burned, and its full-charge gesture lights. */
	@GameTest(template = EMPTY, timeoutTicks = 200)
	public static void corticalLoomWeavesWhiteVerdictAndItsGestureWakes(GameTestHelper helper) {
		weaveBurnAndWake(helper, "white_verdict", 2, "hematic_flare", MovesetSlot.HEAVY, true);
	}

	/**
	 * A Loom at {@code stage} weaves {@code ownerId}'s memory for a caster with {@code entryId} active; the memory is
	 * offered to a lit Iron Brazier and drawn out by held Blood Absorption through the brazier's own endpoint; then the
	 * slot (or, for a gesture's owner, its row) wakes.
	 */
	private static void weaveBurnAndWake(GameTestHelper helper, String ownerId, int stage, String entryId, MovesetSlot slot,
			boolean gesture) {
		ServerLevel level = helper.getLevel();
		BloodManipulation owner = ManipulationInit.getByName(ownerId);
		BloodManipulation entry = ManipulationInit.getByName(entryId);
		helper.assertTrue(SomaticWeaveRules.stageFor(owner.getRank()) == stage, ownerId + " is not a stage " + stage + " weave");
		Item memory = memoryItem(owner);
		helper.assertTrue(memory != null, ownerId + " has no memory item");
		String recipeId = "memory_weaving/" + BuiltInRegistries.ITEM.getKey(memory).getPath();
		try (CapturedPlayer captured = CapturedPlayer.create(helper, profile("weave/" + ownerId))) {
			ServerPlayer player = captured.player;
			caster(player, entry, owner, null);
			String before = answer(player, slot);
			helper.assertTrue(!before.equals(ownerId) && !before.equals(NOTHING) && !Moveset.knows(player, owner),
					ownerId + " answered, or nothing did, before it was woven: " + before);

			// The weave, on a Loom raised to its stage.
			BlockPos loomPos = helper.absolutePos(new BlockPos(5, 1, 5));
			SomaticLoomBlockEntity loom = stockedLoom(helper, loomPos, recipeId, stage);
			player.moveTo(loomPos.getX() + 0.5D, loomPos.getY(), loomPos.getZ() - 2.5D);
			helper.assertTrue(loom.tryChargeRitualBlood(player, 10_000, false) && loom.isWeaving(), "the Loom took no blood for " + ownerId);
			helper.assertTrue(LoomWeaveTestSupport.weaveAll(level, loomPos, loom, player), "the weave of " + ownerId + " did not finish");
			ItemEntity woven = level.getEntitiesOfClass(ItemEntity.class, new AABB(loomPos).inflate(3.0D)).stream()
					.filter(item -> item.getItem().is(memory)).findFirst().orElse(null);
			helper.assertTrue(woven != null, "the Loom crystallised no " + ownerId + " memory");
			ItemStack offering = woven.getItem().copy();
			woven.discard();
			helper.assertTrue(!Moveset.knows(player, owner), "weaving taught " + ownerId + " without the Brazier");

			// The Brazier, lit, the memory offered, held Blood Absorption drawing it out at the memory's Degree.
			setDegree(player, ManipulationRankGates.minDegreeFor(owner));
			BlockPos brazierPos = helper.absolutePos(new BlockPos(10, 1, 5));
			level.setBlock(brazierPos, BlockInit.iron_brazier.get().defaultBlockState(), Block.UPDATE_ALL);
			level.setBlock(brazierPos, level.getBlockState(brazierPos).setValue(BrazierBlock.RITUAL_PHASE, 1), Block.UPDATE_ALL);
			IronBrazierBlockEntity brazier = (IronBrazierBlockEntity) level.getBlockEntity(brazierPos);
			helper.assertTrue(brazier != null && brazier.insertOffering(null, offering), "the Brazier would not take the memory");
			player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ItemInit.blood_absorption.get()));
			player.startUsingItem(InteractionHand.MAIN_HAND);
			for (int tick = 0; tick < 100 && brazier.hasOffering(); tick++) {
				BlockState state = level.getBlockState(brazierPos);
				((BrazierBlock) state.getBlock()).absorbBloodFromBlock(level, brazierPos, state, player, 1.0D);
			}
			player.stopUsingItem();
			helper.assertTrue(!brazier.hasOffering(), "the Brazier did not draw the memory out: " + String.join(" | ", captured.chat));
			helper.assertTrue(Moveset.knows(player, owner), ownerId + " was not learned at the Brazier");

			holdStaff(player);
			String after = answer(player, slot);
			if (gesture) {
				boolean lit = Moveset.gestures(entry, slot).stream().anyMatch(row -> row.ownerId().equals(ownerId))
						&& Moveset.knows(player, owner);
				helper.assertTrue(lit && !after.equals(NOTHING), ownerId + "'s gesture did not wake: slot answered by " + after);
			} else {
				helper.assertTrue(after.equals(ownerId), ownerId + " did not wake its slot: answered by " + after);
			}
		}
		helper.succeed();
	}

	/** A Loom at {@code stage} at {@code pos}, a blank memory and the recipe's catalysts in, its enzymes stocked, the weave chosen. */
	private static SomaticLoomBlockEntity stockedLoom(GameTestHelper helper, BlockPos pos, String recipeId, int stage) {
		ServerLevel level = helper.getLevel();
		MemoryWeavingRecipe weaving = (MemoryWeavingRecipe) level.getRecipeManager().byKey(Hemomancy.rloc(recipeId)).orElseThrow().value();
		level.removeBlock(pos, false);
		level.setBlock(pos, BlockInit.somatic_loom.get().defaultBlockState().setValue(SomaticLoomBlock.STAGE, stage), Block.UPDATE_ALL);
		SomaticLoomBlockEntity loom = (SomaticLoomBlockEntity) level.getBlockEntity(pos);
		loom.addItem(null, new ItemStack(ItemInit.hematic_memory.get()), null);
		for (var catalyst : weaving.getCatalysts()) loom.addItem(null, catalyst.getItems()[0].copyWithCount(1), null);
		CompoundTag tag = loom.saveWithoutMetadata(level.registryAccess());
		CompoundTag stock = new CompoundTag();
		for (EnumBloodTemper tend : EnumBloodTemper.values()) {
			if (weaving.getEnzymeRequirement(tend) > 0) stock.putInt(tend.name(), SomaticLoomBlockEntity.ENZYME_CAPACITY);
		}
		tag.put("storedEnzymes", stock);
		loom.loadWithComponents(tag, level.registryAccess());
		helper.assertTrue(loom.selectRecipe(null, Hemomancy.rloc(recipeId)), recipeId + " is not selectable on a stage " + stage + " Loom");
		return loom;
	}
}
