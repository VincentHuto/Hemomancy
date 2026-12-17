package com.vincenthuto.hemomancy.client.model.entity.boss.annetta;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AnnettaKnowlesModelTest {
    private static final Path ART = Path.of("docs/art/annetta_npc_redesign");
    private static final Path TEXTURES = Path.of("src/main/resources/assets/hemomancy/textures/entity/boss/annetta");

    @Test
    void theEncounterBakesTheAuthoredBlockbenchCuboids() throws IOException {
        try (var reader = Files.newBufferedReader(ART.resolve("AnnettaKnowlesNPC.bbmodel"))) {
            int authored = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements").size();
            int baked = AnnettaKnowlesModel.createBodyLayer().bakeRoot()
                    .getAllParts().mapToInt(part -> part.cubes.size()).sum();
            assertEquals(authored, baked);
        }
    }

    @Test
    void theHeadSitsAtShoulderHeightWithoutANeck() {
        var body = AnnettaKnowlesModel.createBodyLayer().bakeRoot()
                .getChild("root").getChild("hips").getChild("body");
        var head = body.getChild("head");
        assertEquals(1, head.cubes.size(), "only the head cube belongs directly to the head");
        assertEquals(-9.0F, head.y, "the head pivot sits at shoulder height");
    }

    @Test
    void theEncounterUsesTheOriginalTexels() throws IOException {
        assertArrayEquals(Files.readAllBytes(ART.resolve("annetta_npc.png")),
                Files.readAllBytes(TEXTURES.resolve("annetta_knowles.png")));
    }
}
