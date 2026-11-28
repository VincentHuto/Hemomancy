package com.vincenthuto.hemomancy.common.capability.player.shared.skill;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class LivingStaffSkillSourceTest {

	private LivingStaffSkillSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		String docs = read("docs/HEMOMANCY_REFERENCE.md");

		assertContains("living conduit lang", lang, "skill.hemomancy.skill_living_conduit.desc");
		assertContains("vascular draw lang", lang, "skill.hemomancy.skill_vascular_draw.desc");
		assertContains("crimson projection lang", lang, "skill.hemomancy.skill_crimson_projection.desc");
		assertContains("weapons master lang", lang, "skill.hemomancy.skill_weapons_master.desc");
		assertContains("dragging siphon lang", lang, "skill.hemomancy.skill_dragging_siphon.desc");
		assertContains("mobile conduit lang", lang, "skill.hemomancy.skill_mobile_conduit.desc");
		assertContains("blood tolerance lang", lang, "skill.hemomancy.skill_blood_tolerance.desc");
		assertContains("unbound siphon lang", lang, "skill.hemomancy.skill_unbound_siphon.desc");
		assertContains("quickened draw lang", lang, "skill.hemomancy.skill_quickened_draw.desc");
		assertContains("hungry pulse lang", lang, "skill.hemomancy.skill_hungry_pulse.desc");
		assertContains("arterial cadence lang", lang, "skill.hemomancy.skill_arterial_cadence.desc");

		assertContains("living conduit docs", docs, "Living Conduit");
		assertContains("vascular draw docs", docs, "Vascular Draw");
		assertContains("crimson projection docs", docs, "Crimson Projection");
		assertContains("weapons master docs", docs, "Weapons Master");
		assertContains("dragging siphon docs", docs, "Dragging Siphon");
		assertContains("mobile conduit docs", docs, "Mobile Conduit");
		assertContains("blood tolerance docs", docs, "Blood Tolerance");
		assertContains("unbound siphon docs", docs, "Unbound Siphon");
		assertContains("quickened draw docs", docs, "Quickened Draw");
		assertContains("hungry pulse docs", docs, "Hungry Pulse");
		assertContains("arterial cadence docs", docs, "Arterial Cadence");
	}

}
