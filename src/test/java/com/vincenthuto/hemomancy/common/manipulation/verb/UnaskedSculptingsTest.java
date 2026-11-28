package com.vincenthuto.hemomancy.common.manipulation.verb;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import com.vincenthuto.hemomancy.common.capability.player.harbinger.vascular.EnumVeinSections;
import com.vincenthuto.hemomancy.common.manipulation.BloodManipulation;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationRank;
import com.vincenthuto.hemomancy.common.manipulation.EnumManipulationType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blood moveset, stage 2: a memory that sculpts a verb but is in neither unasked order is selection-only (it acts on any
 * face and answers only when selected). Stand-in manipulations, so the rule runs without a registry.
 */
class UnaskedSculptingsTest {
	@AfterEach
	void clearOrders() {
		UnaskedSculptings.register(Verb.PROJECT);
		UnaskedSculptings.register(Verb.ABSORB);
	}

	@Test
	void selectedOnlyIsWhatNoOrderHolds() {
		BloodManipulation lignum = manip("stand_in_lignum").setProjectionSculpting(StandIn::new);
		BloodManipulation magnetism = manip("stand_in_magnetism").setAbsorptionSculpting(StandIn::new);
		BloodManipulation hewing = manip("stand_in_hewing").setProjectionSculpting(StandIn::new);
		BloodManipulation dowsing = manip("stand_in_dowsing").setAbsorptionSculpting(StandIn::new);
		BloodManipulation hemorrhage = manip("stand_in_hemorrhage");
		UnaskedSculptings.register(Verb.PROJECT, lignum);
		UnaskedSculptings.register(Verb.ABSORB, magnetism);

		assertFalse(UnaskedSculptings.selectedOnly(lignum), "a memory in the Projection order answers unasked");
		assertFalse(UnaskedSculptings.selectedOnly(magnetism), "a memory in the Absorption order answers unasked");
		assertTrue(UnaskedSculptings.selectedOnly(hewing), "a Projection Sculpting in no order answers only when selected");
		assertTrue(UnaskedSculptings.selectedOnly(dowsing), "an Absorption Sculpting in no order answers only when selected");
		assertFalse(UnaskedSculptings.selectedOnly(hemorrhage), "a memory with no verb Sculpting is never selection-only");
		assertFalse(UnaskedSculptings.selectedOnly(null));
	}

	@Test
	void registeringKeepsTheGivenOrderOnce() {
		BloodManipulation mending = manip("stand_in_mending").setProjectionSculpting(StandIn::new);
		BloodManipulation forge = manip("stand_in_forge").setProjectionSculpting(StandIn::new);
		UnaskedSculptings.register(Verb.PROJECT, mending, forge, mending);
		assertEquals(List.of(mending, forge), UnaskedSculptings.order(Verb.PROJECT));
		assertEquals(List.of(), UnaskedSculptings.order(Verb.ABSORB));
		assertTrue(UnaskedSculptings.selectedOnly(manip("stand_in_beacon").setAbsorptionSculpting(StandIn::new)));
	}

	private static BloodManipulation manip(String name) {
		return new BloodManipulation(name, 10, 0, 0, EnumManipulationType.QUICK, EnumManipulationRank.HUMILIS,
				EnumBloodTemper.ANIMUS, EnumVeinSections.HEAD);
	}

	/** A Sculpting that claims nothing. */
	private static final class StandIn implements VerbSculpting {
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
}
