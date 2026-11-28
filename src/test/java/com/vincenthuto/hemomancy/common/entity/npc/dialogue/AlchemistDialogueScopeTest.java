package com.vincenthuto.hemomancy.common.entity.npc.dialogue;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

class AlchemistDialogueScopeTest {

    @Test
    void alchemistDoesNotTeachArtificerOrVicarSubjects() throws IOException {
        String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");

        assertFalse(lang.contains("hemomancy.alchemist.votary.armature_lore"));
        assertFalse(lang.contains("hemomancy.alchemist.votary.blood_structure_intro"));
        assertFalse(lang.contains("hemomancy.alchemist.illuminatus.blood_crafting_lore"));
    }

}
