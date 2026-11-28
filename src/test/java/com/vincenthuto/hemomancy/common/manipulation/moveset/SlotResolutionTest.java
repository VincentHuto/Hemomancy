package com.vincenthuto.hemomancy.common.manipulation.moveset;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.manip.KnownManipulations;
import com.vincenthuto.hemomancy.common.manipulation.moveset.SlotResolution.Layer;
import com.vincenthuto.hemomancy.common.manipulation.verb.SculptingPulse;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbSculpting;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTarget;
import com.vincenthuto.hemomancy.common.manipulation.verb.VerbTargetKind;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 3: a slot is answered by the active family's own kit, then the school move of the family's
 * Temper, then plain blood; a layer whose memory is not known is passed over, so an unknown school move falls to plain
 * blood and never to nothing. A family's chosen variant falls back to its baseline when it is not, or no longer, an
 * unlocked form of that family. Stand-in kits, no registry.
 */
class SlotResolutionTest {
	private static final class Stub implements VerbSculpting {
		@Override
		public Set<VerbTargetKind> wants() {
			return Set.of();
		}

		@Override
		public boolean claims(Player player, VerbTarget target) {
			return false;
		}

		@Override
		public void pulse(ServerPlayer player, VerbTarget target, SculptingPulse pulse) {
		}

		@Override
		public double bloodPerPulse() {
			return 0.0D;
		}
	}

	private record Strike(boolean wanted) implements LightStrike {
		@Override
		public boolean wants(Player player) {
			return wanted;
		}

		@Override
		public boolean strike(ServerPlayer player) {
			return true;
		}
	}

	private static final class Step implements MoveStrike {
		@Override
		public boolean press(ServerPlayer player, Vec3 direction, boolean predicted) {
			return true;
		}

		@Override
		public boolean hold(ServerPlayer player) {
			return false;
		}
	}

	private static final Stub FAMILY_HEAVY = new Stub();
	private static final Stub SCHOOL_WALL = new Stub();
	private static final Stub PLAIN_WHIP = new Stub();
	private static final Strike FAMILY_TAP = new Strike(true);
	private static final Strike SCHOOL_TAP = new Strike(true);
	private static final Strike PLAIN_TAP = new Strike(true);
	private static final Step SCHOOL_STEP = new Step();

	/** A family with a heavy of its own and no light, guard or movement (an ice hand). */
	private static final MovesetKit FAMILY = MovesetKit.of().heavy("family", () -> FAMILY_HEAVY).build();
	/** A school owner with a light, a guard and a movement of its own. */
	private static final MovesetKit SCHOOL = MovesetKit.of().light(SCHOOL_TAP).guard("school", () -> SCHOOL_WALL)
			.move(() -> SCHOOL_STEP).build();
	/** Plain blood's base owner: the whip tap and the charged whip. */
	private static final MovesetKit PLAIN = MovesetKit.of().light(PLAIN_TAP).heavy("plain", () -> PLAIN_WHIP).build();

	private static List<Layer<String>> layers(boolean schoolKnown) {
		return List.of(new Layer<>("family", FAMILY, true), new Layer<>("school", SCHOOL, schoolKnown),
				new Layer<>("plain", PLAIN, true));
	}

	@Test
	void theFamilysOwnMoveAnswersFirst() {
		Optional<SlotResolution.Answer<String, KitMove>> heavy = SlotResolution.held(layers(true), MovesetSlot.HEAVY, id -> true);
		assertEquals("family", heavy.orElseThrow().owner());
		assertSame(FAMILY_HEAVY, heavy.orElseThrow().move().sculpting());
	}

	@Test
	void theSchoolAnswersWhatTheFamilyLeavesEmpty() {
		Optional<SlotResolution.Answer<String, KitMove>> guard = SlotResolution.held(layers(true), MovesetSlot.GUARD, id -> true);
		assertEquals("school", guard.orElseThrow().owner());
		assertSame(SCHOOL_WALL, guard.orElseThrow().move().sculpting());
		assertSame(SCHOOL_TAP, SlotResolution.lights(layers(true), strike -> strike.wants(null)).getFirst().move());
		assertSame(SCHOOL_STEP, SlotResolution.move(layers(true)).orElseThrow().move());
	}

	@Test
	void anUnknownSchoolMoveFallsToPlainBlood() {
		assertTrue(SlotResolution.held(layers(false), MovesetSlot.GUARD, id -> true).isEmpty(),
				"plain blood has no guard move of its own: the plain block answers");
		List<SlotResolution.Answer<String, LightStrike>> lights = SlotResolution.lights(layers(false), strike -> strike.wants(null));
		assertEquals(1, lights.size());
		assertSame(PLAIN_TAP, lights.getFirst().move(), "the light falls to the whip tap, never to nothing");
		assertTrue(SlotResolution.move(layers(false)).isEmpty(), "the movement key falls to plain blood's rush and latch");
	}

	@Test
	void aMoveWhoseOwnerIsNotKnownIsPassedOver() {
		Optional<SlotResolution.Answer<String, KitMove>> heavy = SlotResolution.held(layers(true), MovesetSlot.HEAVY,
				id -> !id.equals("family"));
		assertEquals("plain", heavy.orElseThrow().owner(), "a family form not unlocked leaves the heavy to plain blood");
	}

	@Test
	void lightsAreTriedInOrderAndEachOnce() {
		MovesetKit family = MovesetKit.of().light(FAMILY_TAP).build();
		List<Layer<String>> layers = List.of(new Layer<>("family", family, true), new Layer<>("school", SCHOOL, true),
				new Layer<>("plain", PLAIN, true), new Layer<>("again", PLAIN, true));
		List<SlotResolution.Answer<String, LightStrike>> lights = SlotResolution.lights(layers, strike -> strike.wants(null));
		assertEquals(List.of("family", "school", "plain"), lights.stream().map(SlotResolution.Answer::owner).toList());
		MovesetKit shy = MovesetKit.of().light(new Strike(false)).build();
		assertEquals("school", SlotResolution.lights(List.of(new Layer<>("family", shy, true),
				new Layer<>("school", SCHOOL, true)), strike -> strike.wants(null)).getFirst().owner(),
				"a family strike that does not want this click lets the school's answer");
	}

	@Test
	void aMissingOwnerOrKitIsNoLayer() {
		assertTrue(Layer.of(null, Optional.of(FAMILY), true).isEmpty());
		assertTrue(Layer.of("family", Optional.empty(), true).isEmpty());
		assertTrue(Layer.of("family", Optional.of(FAMILY), true).isPresent());
	}

	@Test
	void aChosenVariantFallsBackToItsBaseline() {
		Set<String> forms = Set.of("guided_shot", "mortar");
		Set<String> unlocked = Set.of("guided_shot");
		assertEquals("guided_shot", SlotResolution.variant("shot", "guided_shot", forms::contains, unlocked::contains));
		assertEquals("shot", SlotResolution.variant("shot", "mortar", forms::contains, unlocked::contains),
				"a form not unlocked, or unlocked once and lost, falls back");
		assertEquals("shot", SlotResolution.variant("shot", "ice_hand", forms::contains, id -> true),
				"a form of another family falls back");
		assertEquals("shot", SlotResolution.variant("shot", "", forms::contains, unlocked::contains));
		assertEquals("shot", SlotResolution.variant("shot", null, forms::contains, unlocked::contains));
	}

	@Test
	void aFamilyVariantIsKeptPerBaselineAndCleared() {
		KnownManipulations known = new KnownManipulations();
		assertEquals("", known.getFamilyVariant("shot"));
		known.setFamilyVariant("shot", "guided_shot");
		known.setFamilyVariant("binding", "chain_binding");
		assertEquals("guided_shot", known.getFamilyVariant("shot"));
		assertEquals(2, known.getFamilyVariants().size());
		known.setFamilyVariant("shot", "");
		assertEquals("", known.getFamilyVariant("shot"));
		assertEquals(1, known.getFamilyVariants().size());
	}
}
