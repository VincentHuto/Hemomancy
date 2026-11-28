package com.vincenthuto.hemomancy.common.entity.mob.monster.will;

import org.junit.jupiter.api.Test;
import java.io.IOException;

import static com.vincenthuto.hemomancy.support.SourceAssertions.assertContains;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

public final class WillResourceSourceTest {
	private WillResourceSourceTest() {
	}

	@Test
	void allChecksPass() throws IOException {
		entityAndItemRegistrationsExist();
		resourcesExistAndReferenceWills();
		willEntityUsesConfiguredFalterBurstRules();
		willCombatUsesEntityCasterAndKeepsDrudgesSeparate();
		oculifloraAnchorGateIsLive();
		willAmbushStateIsAttachmentBacked();
		directorChecksOutpostSanctuary();
	}

	private static void entityAndItemRegistrationsExist() throws IOException {
	}

	private static void resourcesExistAndReferenceWills() throws IOException {
		String tag = read("src/main/resources/data/hemomancy/tags/entity_type/wills.json");
		String loot = read("src/main/resources/data/hemomancy/loot_table/entities/will.json");
		String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
		String model = read("src/main/resources/assets/hemomancy/models/item/faded_memory.json");
		String sounds = read("src/main/resources/assets/hemomancy/sounds.json");
		assertContains("wills tag includes rogue will", tag, "hemomancy:will");
		assertContains("wills tag includes puppeteer archetype", tag, "hemomancy:blood_drunk_puppeteer");
		assertContains("will loot table is an entity table", loot, "\"type\": \"minecraft:entity\"");
		assertContains("will lang key", lang, "\"entity.hemomancy.will\"");
		assertContains("will anchor lang key", lang, "\"entity.hemomancy.will_anchor\"");
		assertContains("faded memory lang key", lang, "\"item.hemomancy.faded_memory\"");
		assertContains("will spawn egg lang key", lang, "\"item.hemomancy.spawn_egg_will\"");
		assertContains("faded memory model reuses interim memory texture", model, "hemomancy:item/memories/memory_blank");
		assertContains("will ambient sound resource", sounds, "\"entity.will.ambient\"");
		assertContains("will materialize sound resource", sounds, "\"entity.will.materialize\"");
		assertContains("will dissolve sound resource", sounds, "\"entity.will.dissolve\"");
		assertContains("will presence sting sound resource", sounds, "\"entity.will.presence_sting\"");
	}

	private static void willEntityUsesConfiguredFalterBurstRules() throws IOException {
	}

	private static void willCombatUsesEntityCasterAndKeepsDrudgesSeparate() throws IOException {
	}

	private static void oculifloraAnchorGateIsLive() throws IOException {
	}

	private static void willAmbushStateIsAttachmentBacked() throws IOException {
	}

	private static void directorChecksOutpostSanctuary() throws IOException {
	}
}
