package com.vincenthuto.hemomancy.client.screen.overlay.bloodhud;

import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout;
import com.vincenthuto.hemomancy.client.screen.overlay.BloodHudLayout.Reserve;
import com.vincenthuto.hemomancy.support.RepoPaths;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Bakes every HUD state's binding to {@code textures/gui/blood_hud/layouts/<state>.png} (with {@code _dormant} and
 * {@code _apotheos}) for hand editing. A state with baked files draws them as-is; one without grows from the tiles.
 * Run with {@code ./gradlew.bat exportHudLayouts}; existing files are kept unless {@code -Pforce}.
 */
public final class HudLayoutExport {
    private HudLayoutExport() {
    }

    public static void main(String[] args) throws IOException {
        boolean force = args.length > 0 && args[0].equals("force");
        File dir = RepoPaths.ASSETS.resolve("textures/gui/blood_hud/layouts").toFile();
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("cannot create " + dir);
        HudMasks masks = HudMasksFixture.masks();
        int wrote = 0, kept = 0;
        for (BloodHudLayout layout : everyState()) {
            HudAssembly assembly = HudAssembly.build(layout, masks);
            BindingTile layers = assembly.binding().layers();
            String name = layout.fileName();
            List<int[]> images = new ArrayList<>(List.of(layers.art(), layers.dormant(), layers.apotheos()));
            List<String> suffixes = new ArrayList<>(List.of("", "_dormant", "_apotheos"));
            for (int i = 0; i < images.size(); i++) {
                File file = new File(dir, name + suffixes.get(i) + ".png");
                if (file.exists() && !force) {
                    kept++;
                    continue;
                }
                BufferedImage image = new BufferedImage(layers.width(), layers.height(), BufferedImage.TYPE_INT_ARGB);
                image.setRGB(0, 0, layers.width(), layers.height(), images.get(i), 0, layers.width());
                ImageIO.write(image, "png", file);
                wrote++;
            }
        }
        System.out.println("HUD layouts: wrote " + wrote + ", kept " + kept + " in " + dir);
    }

    /** Every state the HUD can show, on both sides. */
    static List<BloodHudLayout> everyState() {
        List<BloodHudLayout> states = new ArrayList<>();
        for (boolean mirrored : new boolean[]{false, true}) for (Reserve reserve : Reserve.values()) {
            for (int bits = 0; bits < 8; bits++) {
                var layout = new BloodHudLayout((bits & 1) != 0, reserve, (bits & 2) != 0, (bits & 4) != 0, mirrored);
                if (!layout.empty()) states.add(layout);
            }
        }
        return states;
    }
}
