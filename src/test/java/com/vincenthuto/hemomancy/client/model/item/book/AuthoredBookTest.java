package com.vincenthuto.hemomancy.client.model.item.book;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.support.ResourceReader;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class AuthoredBookTest {
    @Test
    void runtimeAtlasesMatchTheBlockbenchArt() throws IOException {
        for (String name : List.of("liber_sanguinum", "liber_immaculatus", "book_of_observances",
                "harbinger_assignment_ledger", "mnemonic_folio")) {
            Path art = Path.of("outputs", name.replace('_', '-'), name + ".png");
            // outputs/ is local-only, so a clean clone has no Blockbench art to compare against.
            assumeTrue(Files.isRegularFile(art), "local Blockbench art not present: " + art);
            byte[] authored = Files.readAllBytes(art);
            byte[] runtime = Files.readAllBytes(ResourceReader.path("assets/hemomancy/textures/entity/book/" + name + ".png"));
            assertArrayEquals(authored, runtime, name);
        }
    }

    @Test
    void authoredBooksFollowTheirCoversAndArticulatedPageClips() {
        for (AuthoredBookRig.Asset asset : assets()) {
            AuthoredBookRig rig = asset.bake().get();
            ModelPart book = rig.root.children.values().iterator().next();
            ModelPart cover = book.getChild("front_board");
            ModelPart leaf = book.getChild("turning_leaf");
            ModelPart middle = leaf.getChild("turning_leaf_middle");
            rig.pose(0, true, 0);
            assertEquals(-Math.PI, cover.yRot, 1e-5);
            assertEquals(Math.PI / 2, rig.root.yRot, 1e-5);
            rig.pose(0.5F, true, 0);
            float opening = cover.yRot;
            rig.pose(0.5F, false, 0);
            assertNotEquals(opening, cover.yRot, "uses the distinct closing clip");
            rig.pose(1, true, 0.45F);
            assertEquals(0, cover.yRot, 1e-5);
            assertTrue(leaf.yRot > 1 && leaf.yRot < 2);
            assertTrue(middle.yRot > 0.05F, "the page curls forward");
            rig.pose(1, true, 1);
            assertEquals(Math.PI, leaf.yRot, 1e-5, "the backward clip starts on the opposite spread");
            rig.pose(1, true, 1.45F);
            assertTrue(middle.yRot < -0.05F, "the page curls backward");
            rig.pose(0, false, -0.5F);
            assertEquals(-Math.PI, cover.yRot, 1e-5);
            assertEquals(0, leaf.yRot, 1e-5, "the closed book tucks its leaf in");
        }
    }

    @Test
    void heldBooksKeepAShallowCreaseAndLandTheTurningPageOnEitherSide() {
        float bend = (float) Math.toRadians(24);
        for (AuthoredBookRig.Asset asset : assets()) {
            AuthoredBookRig rig = asset.bake().get();
            HemoBookModel model = new HemoBookModel(rig);
            ModelPart book = rig.root.children.values().iterator().next();
            ModelPart front = book.getChild("front_board");
            ModelPart spine = book.children.getOrDefault("sewn_spine", book.children.get("spine"));
            ModelPart leaf = book.getChild("turning_leaf");
            model.setupHeld(1, true, 0);
            assertEquals(-bend, front.yRot, 1e-5);
            assertEquals(bend / 2, rig.root.yRot, 1e-5);
            assertEquals(-bend / 2, spine.yRot, 1e-5);
            assertEquals(spine.cubes.getFirst().maxZ * Math.sin(bend / 2), spine.z, 1e-3);
            assertEquals(0, leaf.yRot, 1e-5);
            model.setupHeld(1, true, 1);
            assertEquals(Math.PI + front.yRot, leaf.yRot, 1e-5);
            model.setupHeld(0, false, 1);
            assertEquals(-Math.PI, front.yRot, 1e-5);
            assertEquals(0, leaf.yRot, 1e-5);
            model.setupAnim(1);
            assertEquals(0, front.yRot, 1e-5, "station spread lies flat");
            assertEquals(0, spine.z, 1e-5);
        }
    }

    @Test
    void authoredShutFramingUsesTheTransformedGeometry() {
        for (AuthoredBookRig.Asset asset : assets()) {
            AuthoredBookRig rig = asset.bake().get();
            rig.pose(0, false, 0);
            float[] actual = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY,
                    Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY};
            rig.root.visit(new PoseStack(), (pose, path, index, cube) -> {
                for (ModelPart.Polygon face : cube.polygons) {
                    for (ModelPart.Vertex vertex : face.vertices) {
                        Vector3f point = pose.pose().transformPosition(new Vector3f(vertex.pos).div(16)).mul(16);
                        for (int axis = 0; axis < 3; axis++) {
                            actual[axis] = Math.min(actual[axis], point.get(axis));
                            actual[axis + 3] = Math.max(actual[axis + 3], point.get(axis));
                        }
                    }
                }
            });
            assertArrayEquals(asset.bounds(), actual, 1e-4F);
        }
    }

    @Test
    void mnemonicFolioUntiesAndFastensItsBoneToggle() {
        AuthoredBookRig rig = AuthoredBookAssets.MNEMONIC_FOLIO.bake().get();
        ModelPart tie = rig.root.getChild("mnemonic_folio").getChild("front_board").getChild("bone_tie");
        ModelPart toggle = tie.getChild("toggle_end");
        rig.pose(0, true, 0);
        assertEquals(-Math.PI / 2, tie.yRot, 1e-5);
        assertEquals(0, toggle.yRot, 1e-5);
        rig.pose(0.1F, true, 0);
        assertTrue(toggle.yRot > 0.3F, "the toggle flexes to release the tie");
        rig.pose(1, true, 0);
        assertEquals(Math.toRadians(-9), tie.yRot, 1e-5);
        assertEquals(Math.toRadians(-19), toggle.yRot, 1e-5);
        rig.pose(0, false, 0);
        assertEquals(-Math.PI / 2, tie.yRot, 1e-5);
        assertEquals(0, toggle.yRot, 1e-5);
    }

    private static List<AuthoredBookRig.Asset> assets() {
        return List.of(AuthoredBookAssets.LIBER_SANGUINUM, AuthoredBookAssets.LIBER_IMMACULATUS,
                AuthoredBookAssets.BOOK_OF_OBSERVANCES, AuthoredBookAssets.HARBINGER_ASSIGNMENT_LEDGER,
                AuthoredBookAssets.MNEMONIC_FOLIO);
    }
}
