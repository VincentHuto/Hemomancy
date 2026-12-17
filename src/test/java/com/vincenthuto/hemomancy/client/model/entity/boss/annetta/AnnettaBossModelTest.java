package com.vincenthuto.hemomancy.client.model.entity.boss.annetta;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AnnettaBossModelTest {
    private static final Path ART = Path.of("docs/art");
    private static final Path ASSETS = Path.of("src/main/resources/assets/hemomancy");

    @Test
    void latentUsesEveryAuthoredCuboidAndTheOriginalAtlas() throws IOException {
        var model = new LatentAnnettaInfectionModel(LatentAnnettaInfectionModel.createBodyLayer().bakeRoot());
        var project = checkAssets("latent_annetta_infection", "LatentAnnettaInfection");
        assertEquals(project.getAsJsonArray("elements").size(), count(model.root()));
    }

    @Test
    void priestessBakesBothArticulatedWingsAndLeavesTheItemToItsOwnRenderer() throws IOException {
        var model = new StainedPriestessModel(StainedPriestessModel.createBodyLayer().bakeRoot());
        var project = checkAssets("stained_priestess", "StainedPriestess");
        var item = read(ASSETS.resolve("models/item/bbmodel/AnnettasSanguisLanceaModel.bbmodel"));
        assertEquals(project.getAsJsonArray("elements").size() - item.getAsJsonArray("elements").size(),
                count(model.root()));
        assertEquals(12, model.root().getAllParts().filter(part -> part.hasChild("finger_tip")).count());
    }

    private static int count(ModelPart root) {
        return root.getAllParts().mapToInt(part -> part.cubes.size()).sum();
    }

    private static JsonObject checkAssets(String id, String model) throws IOException {
        Path project = ART.resolve(id).resolve(model + ".bbmodel");
        assertArrayEquals(Files.readAllBytes(project),
                Files.readAllBytes(ASSETS.resolve("models/entity/bbmodel/bosses/" + model + "Model.bbmodel")));
        assertArrayEquals(Files.readAllBytes(ART.resolve(id).resolve(id + ".png")),
                Files.readAllBytes(ASSETS.resolve("textures/entity/boss/annetta/" + id + ".png")));
        return read(project);
    }

    private static JsonObject read(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
