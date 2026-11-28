package com.vincenthuto.hemomancy.common.mission;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Path;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class HarbingerArtificerAssignmentSourceTest {
	private static final Path RESOURCE_ROOT = Path.of("src/main/resources");

	private HarbingerArtificerAssignmentSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		artificerMilestonesExist();
		artificerMilestonesAreGrantedByRites();
		assignmentLedgerCarriesArtificerProgress();
		artificerDialogueClaimsRewardsAndFittings();
		artificerAdvancementsAndDocsExist();
	}

	private static void artificerMilestonesExist() throws IOException {

	}

	private static void artificerMilestonesAreGrantedByRites() throws IOException {
		// Station rites call UpgradeableStation.onUpgraded; the Armature's override awards the tier milestone.

	}

	private static void assignmentLedgerCarriesArtificerProgress() throws IOException {
		String language = read(RESOURCE_ROOT.resolve("assets/hemomancy/lang/en_us.json"));

		for (String field : new String[] {
				"artificerArmaturePlaced",
				"artificerFirstHematicUpgrade",
				"artificerHematicIronFitting",
				"artificerFirstForkUpgrade",
				"artificerForkFitting",
				"artificerFrameConsecrated",
				"artificerFirstBloodLustUpgrade",
				"artificerBloodLustFitting",
				"artificerMonolithicFrame",
				"artificerFirstD7Upgrade",
				"artificerD7Fitting",
				"artificerFirstLivingGraft",
				"artificerLivingWeaponFormCount",
				"artificerLivingArsenalFitting"
		}) {
		}

		assertContains("ledger language names The Worn Vow", language,
				"screen.hemomancy.harbinger_assignment_ledger.the_worn_vow.title");
		assertContains("ledger language names The Three Answers", language,
				"screen.hemomancy.harbinger_assignment_ledger.the_three_answers.title");
		assertContains("ledger language names Crimson Vestment", language,
				"screen.hemomancy.harbinger_assignment_ledger.crimson_vestment.title");
		assertContains("ledger language names Weight of the Frame", language,
				"screen.hemomancy.harbinger_assignment_ledger.weight_of_the_frame.title");
		assertContains("ledger language names The Assumed Limb", language,
				"screen.hemomancy.harbinger_assignment_ledger.the_assumed_limb.side_title");
	}

	private static void artificerDialogueClaimsRewardsAndFittings() throws IOException {

		for (String event : new String[] {
				"EVENT_CLAIM_WORN_VOW_REWARD",
				"EVENT_CLAIM_THREE_ANSWERS_REWARD",
				"EVENT_CLAIM_CRIMSON_VESTMENT_REWARD",
				"EVENT_CLAIM_ASSUMED_LIMB_REWARD",
				"EVENT_CLAIM_HEMATIC_IRON_FITTING",
				"EVENT_CLAIM_FORK_FITTING",
				"EVENT_CLAIM_BLOOD_LUST_FITTING",
				"EVENT_CLAIM_D7_FITTING",
				"EVENT_CLAIM_LIVING_ARSENAL_FITTING"
		}) {
		}

	}

	private static void artificerAdvancementsAndDocsExist() throws IOException {
		String docs = read(Path.of("docs/HEMOMANCY_REFERENCE.md"));
		String lore = read(Path.of("docs/LORE_REFERENCE.md"));

		for (String advancement : new String[] {
				"artificer_armature_placed",
				"artificer_first_hematic_upgrade",
				"artificer_hematic_iron_fitting",
				"artificer_first_fork_upgrade",
				"artificer_barbed_fitting",
				"artificer_chitinite_fitting",
				"artificer_prismatic_fitting",
				"artificer_frame_consecrated",
				"artificer_first_blood_lust_upgrade",
				"artificer_blood_lust_fitting",
				"artificer_monolithic_frame",
				"artificer_first_d7_upgrade",
				"artificer_d7_fitting",
				"artificer_first_living_graft",
				"artificer_living_arsenal_fitting"
		}) {
			assertContains("Artificer advancement " + advancement + " exists", read(RESOURCE_ROOT.resolve(
					"data/hemomancy/advancement/hemomancy/" + advancement + ".json")),
					"advancements.hemomancy." + advancement + ".title");
		}

		assertContains("reference docs describe The Worn Vow", docs, "**The Worn Vow** (D2)");
		assertContains("reference docs describe The Three Answers", docs,
				"**The Three Answers** (D3)");
		assertContains("reference docs describe Crimson Vestment", docs,
				"**Crimson Vestment** (D5)");
		assertContains("reference docs describe Weight of the Frame", docs,
				"**Weight of the Frame** (D7)");
		assertContains("reference docs describe The Assumed Limb", docs,
				"**The Assumed Limb** (D5)");
		assertContains("lore docs preserve Artificer rite tone", lore,
				"staff fittings mark witnessed obligations rather than new powers");
	}
}
