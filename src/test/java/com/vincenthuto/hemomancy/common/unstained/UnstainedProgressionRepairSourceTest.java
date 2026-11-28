package com.vincenthuto.hemomancy.common.unstained;

import org.junit.jupiter.api.Test;
import com.vincenthuto.hemomancy.common.capability.player.unstained.UnstainedProgress;
import com.vincenthuto.hemomancy.common.mission.unstained.UnstainedObservances;

import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class UnstainedProgressionRepairSourceTest {
	private UnstainedProgressionRepairSourceTest() {}

	@Test
	void allChecksPass() throws IOException {
		observanceStateRoundTripsAndUnlocksByStage();

		String glassLungs = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/glass_lungs.json");
		assertContains(glassLungs, "\"required_clarity\": 50");
		assertContains(glassLungs, "\"id\": \"hemomancy:lethean_chalice\"");

		String moonWashed = read("src/main/resources/data/hemomancy/recipe/cardinal_rite/moon_washed_copper.json");
		assertContains(moonWashed, "\"required_clarity\": 75");
		assertContains(moonWashed, "\"id\": \"hemomancy:pale_silver_bell\"");
		assertNotContains(moonWashed, "verdigris_censer");

		for (String event : new String[] {
				"acolyte_task_gather_ghost_pipe", "acolyte_task_wreath", "acolyte_task_hemolytic",
				"acolyte_task_consecrate", "acolyte_task_chalice" }) {
		}

		assertContains(read("src/main/resources/assets/hemomancy/models/block/stillwater_condenser.json"), "\"name\": \"coil\"");

		assertContains(read("src/main/resources/assets/hemomancy/models/item/book_of_observances.json"), "\"parent\": \"builtin/entity\"");
		String latticeModel = read("src/main/resources/assets/hemomancy/models/block/verdigris_lattice.json");
		assertContains(latticeModel, "\"name\": \"copper_frame\"");
		assertContains(latticeModel, "\"name\": \"ward_core\"");
	}

	private static void observanceStateRoundTripsAndUnlocksByStage() {
		UnstainedProgress original = new UnstainedProgress();
		original.setBegunPurification(true);
		original.setPurity(50f);
		original.setAcceptedObservances(0b00111);
		original.setClaimedObservances(0b00011);
		if (!UnstainedObservances.isAvailable(original,
				UnstainedObservances.Observance.PREPARE_HEMOLYTIC)) {
			throw new AssertionError("50 Purity should unlock the hemolytic observance");
		}
		if (UnstainedObservances.isAvailable(original,
				UnstainedObservances.Observance.CONSECRATE_COPPER)) {
			throw new AssertionError("consecration should remain locked before full Purity");
		}
		UnstainedProgress restored = new UnstainedProgress();
		restored.deserializeNBT(null, original.serializeNBT(null));
		if (restored.getAcceptedObservances() != 0b00111 || restored.getClaimedObservances() != 0b00011) {
			throw new AssertionError("observance masks did not survive NBT round trip");
		}
	}

	private static void assertContains(String source, String expected) {
		if (!source.contains(expected)) throw new AssertionError("missing " + expected);
	}

	private static void assertNotContains(String source, String unexpected) {
		if (source.contains(unexpected)) throw new AssertionError("unexpected " + unexpected);
	}
}
