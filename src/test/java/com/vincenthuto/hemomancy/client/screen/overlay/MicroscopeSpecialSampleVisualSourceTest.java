package com.vincenthuto.hemomancy.client.screen.overlay;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class MicroscopeSpecialSampleVisualSourceTest {
    private static final Path ROOT = Path.of(System.getProperty("user.dir"));
    private static final Path TEXTURES = ROOT.resolve("src/main/resources/assets/hemomancy/textures/gui/microscope");

    @Test
    void specialSamplesUseExplicitSpecimenRulesAndAuthoredSprites() throws Exception {

        for (String sprite : List.of(
                "special/hemolymph_cell.png", "special/hemolymph_spot.png", "special/hemolymph_filament.png",
                "special/hemorath_iron.png", "special/hemorath_void.png",
                "special/seraphae_halo.png", "special/seraphae_mote.png",
                "special/putriciel_ember.png", "special/putriciel_spore.png",
                "special/velorum_crystal.png", "special/velorum_shadow.png")) {
            Path path = TEXTURES.resolve(sprite);
            assertTrue(Files.isRegularFile(path), () -> "Missing authored microscope sprite: " + sprite);
            var image = ImageIO.read(path.toFile());
            assertNotNull(image, () -> "Unreadable microscope sprite: " + sprite);
            assertTrue(image.getWidth() <= 32 && image.getHeight() <= 32,
                    () -> "Floating microscope sprites must stay native-grid sized: " + sprite);
        }
    }

}
