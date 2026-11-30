package com.vincenthuto.hemomancy.client.model.item.book;

import com.vincenthuto.hemomancy.support.ResourceReader;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class HemoBookModelTest {
    private static final String[] BOOKS = {"liber_sanguinum", "liber_immaculatus", "book_of_observances",
            "harbinger_assignment_ledger", "mnemonic_folio"};

    @Test
    void atlasesKeepEachSidesMetals() throws IOException {
        for (String name : BOOKS) {
            BufferedImage atlas = ImageIO.read(ResourceReader.path("assets/hemomancy/textures/entity/book/" + name + ".png").toFile());
            assertEquals(128, atlas.getWidth(), name + " atlas width");
            boolean unstained = name.equals("liber_immaculatus") || name.equals("book_of_observances");
            for (int y = 0; y < atlas.getHeight(); y++) {
                for (int x = 0; x < atlas.getWidth(); x++) {
                    int argb = atlas.getRGB(x, y);
                    if (argb >>> 24 == 0) continue;
                    int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
                    if (unstained) assertFalse(r > g + 60 && r > b + 60, name + " carries no blood red at " + x + "," + y);
                    else assertFalse(g > r + 20 && g > b, name + " carries no copper patina at " + x + "," + y);
                }
            }
        }
    }

}
