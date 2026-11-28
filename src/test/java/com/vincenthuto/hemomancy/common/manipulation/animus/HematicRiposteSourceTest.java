package com.vincenthuto.hemomancy.common.manipulation.animus;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static com.vincenthuto.hemomancy.support.SourceAssertions.read;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

class HematicRiposteSourceTest {
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final String ID = "hematic_riposte";

    @Test
    void memoryAndResourcesExist() throws IOException {
        String lang = read("src/main/resources/assets/hemomancy/lang/en_us.json");
        for (String key : new String[] { "hemomancy.manipulation." + ID, "hemomancy.manipulation." + ID + ".desc",
                "item.hemomancy.memory_" + ID, "hemomancy.mnemonist.item_inquiry.memory_" + ID + ".line1",
                "subtitle.hemomancy.manipulation." + ID + ".emerge", "subtitle.hemomancy.manipulation." + ID + ".parry",
                "subtitle.hemomancy.manipulation." + ID + ".swat" })
            assertTrue(lang.contains("\"" + key + "\""), "missing lang " + key);
        for (String path : new String[] { "src/main/resources/assets/hemomancy/models/item/memory_" + ID + ".json",
                "src/main/resources/assets/hemomancy/textures/item/memories/memory_" + ID + "_overlay.png",
                "src/main/resources/data/hemomancy/recipe/memory_weaving/memory_" + ID + ".json",
                "src/main/resources/data/hemomancy/dialogue_inquiry/mnemonist/hemomancy/memory_" + ID + ".json" })
            assertTrue(Files.exists(ROOT.resolve(path)), "missing " + path);
        String sounds = read("src/main/resources/assets/hemomancy/sounds.json");
        for (String cue : new String[] { "emerge", "parry", "swat" })
            assertTrue(sounds.contains("\"manipulation." + ID + "." + cue + "\""), "missing sound " + cue);
    }

    @Test
    void documentationMentionsTheParry() throws IOException {
        assertTrue(read("docs/HEMOMANCY_REFERENCE.md").contains("`" + ID + "`"));
        assertTrue(read("wiki/School-Combat.md").contains("`" + ID + "`"));
    }
}
