package com.vincenthuto.hemomancy.client.model.entity.mob.animal;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Hollowhind and the Hollowhart: two generated rigs on one animation (TI-9). */
class HollowDeerModelTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/hemomancy");
    private static final Path TEXTURES = ASSETS.resolve("textures/entity/hollowhind");

    private enum Sex {
        HIND("HollowhindModel", "model_hollowhind", HollowhindMesh::createRoot, HollowhindMesh.TEXTURE_WIDTH,
                HollowhindMesh.TEXTURE_HEIGHT),
        HART("HollowhartModel", "model_hollowhart", HollowhartMesh::createRoot, HollowhartMesh.TEXTURE_WIDTH,
                HollowhartMesh.TEXTURE_HEIGHT);

        final String bbmodel;
        final String texture;
        final Supplier<ModelPart> mesh;
        final int width;
        final int height;

        Sex(String bbmodel, String texture, Supplier<ModelPart> mesh, int width, int height) {
            this.bbmodel = bbmodel;
            this.texture = texture;
            this.mesh = mesh;
            this.width = width;
            this.height = height;
        }
    }

    @Test
    void eachMeshEmitsEveryAuthoredUvFaceAndItsGlowMatchesItsAtlas() throws Exception {
        for (Sex sex : Sex.values()) {
            var project = JsonParser.parseString(Files.readString(
                    ASSETS.resolve("models/entity/bbmodel/" + sex.bbmodel + ".bbmodel"))).getAsJsonObject();
            var atlas = ImageIO.read(TEXTURES.resolve(sex.texture + ".png").toFile());
            var glow = ImageIO.read(TEXTURES.resolve(sex.texture + "_glow.png").toFile());
            assertEquals(sex.width, atlas.getWidth(), sex + " atlas width");
            assertEquals(sex.height, atlas.getHeight(), sex + " atlas height");
            assertEquals(atlas.getWidth(), glow.getWidth());
            assertEquals(atlas.getHeight(), glow.getHeight());
            int litPixels = 0;
            for (int y = 0; y < atlas.getHeight(); y++) {
                for (int x = 0; x < atlas.getWidth(); x++) {
                    if (glow.getRGB(x, y) >>> 24 != 0) {
                        assertEquals(255, atlas.getRGB(x, y) >>> 24);
                        litPixels++;
                    }
                }
            }
            assertTrue(litPixels > 0, sex + " has no glow");
            Set<UvFace> expected = new HashSet<>();
            for (var element : project.getAsJsonArray("elements")) {
                for (var face : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                    var uv = face.getValue().getAsJsonObject().getAsJsonArray("uv");
                    expected.add(new UvFace(uv.get(0).getAsInt(), uv.get(1).getAsInt(),
                            uv.get(2).getAsInt(), uv.get(3).getAsInt()));
                }
            }
            var capture = new UvCapture(sex.width, sex.height);
            sex.mesh.get().render(new PoseStack(), capture, 0, 0, -1);
            assertEquals(expected.size() * 4, capture.vertices, sex + " vertex count");
            assertEquals(expected, capture.faces, sex + " faces");
        }
    }

    @Test
    void hoofArticulationAndFlankBreathingResetAcrossEntities() {
        for (HollowhindModel model : new HollowhindModel[]{HollowhindModel.hind(), HollowhindModel.hart()}) {
            var body = model.root().getChild("body");
            var hoof = body.getChild("left_hind_leg").getChild("left_hind_gaskin")
                    .getChild("left_hind_cannon").getChild("left_hind_hoof");
            var flank = body.getChild("exposed_flank");
            var vein = body.getChild("neck").getChild("raised_jugular");
            float restHoof = hoof.xRot;

            model.pose(0, 0, 2.5F, 0, 0, 0);
            assertTrue(flank.xScale > 1);
            assertTrue(vein.xScale > 1);
            model.pose(1.2F, 1, 18, 0, 0, 0);
            assertNotEquals(restHoof, hoof.xRot);
            assertEquals(1, flank.xScale);
            assertEquals(1, vein.xScale);
            model.pose(0, 0, 18, 0, 0, 0);
            assertEquals(restHoof, hoof.xRot);
        }
    }

    @Test
    void theHartCarriesAntlersAndTheHindDoesNot() {
        var hindHead = HollowhindMesh.createRoot().getChild("body").getChild("neck").getChild("head");
        var hartHead = HollowhartMesh.createRoot().getChild("body").getChild("neck").getChild("head");
        assertFalse(hindHead.hasChild("left_antler"), "the hind grew a left antler");
        assertFalse(hindHead.hasChild("right_antler"), "the hind grew a right antler");
        assertTrue(hartHead.hasChild("left_antler"), "the hart has no left antler");
        assertTrue(hartHead.hasChild("right_antler"), "the hart has no right antler");
    }

    private record UvFace(int left, int top, int right, int bottom) {}

    private static final class UvCapture implements VertexConsumer {
        final Set<UvFace> faces = new HashSet<>();
        final int width;
        final int height;
        int vertices;
        private int left;
        private int top;

        UvCapture(int width, int height) {
            this.width = width;
            this.height = height;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            int x = Math.round(u * width);
            int y = Math.round(v * height);
            if (vertices % 4 == 0) {
                left = x;
                top = y;
            } else if (vertices % 4 == 2) {
                faces.add(new UvFace(left, top, x, y));
            }
            vertices++;
            return this;
        }

        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }
}
