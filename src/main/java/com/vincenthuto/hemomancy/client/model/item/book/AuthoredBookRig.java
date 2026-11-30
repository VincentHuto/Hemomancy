package com.vincenthuto.hemomancy.client.model.item.book;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/** A Blockbench book with per-face UVs and normalized clips driven by the guide-book state. */
final class AuthoredBookRig {
    record Asset(float[] bounds, float deskLift, Supplier<AuthoredBookRig> bake) {}
    record Face(Direction normal, int[] corners, float u, float v, float u2, float v2) {}
    record Track(String bone, boolean position, float[] keys) {}

    /** Fold retained from a flat spread when the book is held at maximum opening. */
    private static final float HELD_BEND = 24.0F * Mth.DEG_TO_RAD;

    final ModelPart root;
    private final Map<String, ModelPart> bones = new HashMap<>();
    private final ModelPart frontBoard;
    private final ModelPart spine;
    private final ModelPart turningLeaf;
    private final float spineHalfWidth;
    private final Track[] openClip;
    private final Track[] closeClip;
    private final Track[] pageForward;
    private final Track[] pageBackward;

    AuthoredBookRig(ModelPart root, Track[] openClip, Track[] closeClip, Track[] pageForward, Track[] pageBackward) {
        this.root = root;
        index(root);
        frontBoard = bones.get("front_board");
        spine = bones.getOrDefault("sewn_spine", bones.get("spine"));
        turningLeaf = bones.get("turning_leaf");
        spineHalfWidth = spine.cubes.getFirst().maxZ;
        this.openClip = openClip;
        this.closeClip = closeClip;
        this.pageForward = pageForward;
        this.pageBackward = pageBackward;
    }

    private void index(ModelPart part) {
        part.children.forEach((name, child) -> {
            bones.put(name, child);
            index(child);
        });
    }

    void pose(float openness, boolean opening, float pagePhase) {
        pose(openness, opening, pagePhase, false);
    }

    void poseHeld(float openness, boolean opening, float pagePhase) {
        pose(openness, opening, pagePhase, true);
    }

    private void pose(float openness, boolean opening, float pagePhase, boolean held) {
        float open = Mth.clamp(openness, 0, 1);
        root.resetPose();
        bones.values().forEach(ModelPart::resetPose);
        apply(opening ? openClip : closeClip, opening ? open : 1 - open, 1);
        if (held) {
            float oldHalfAngle = frontBoard.yRot / 2;
            float spread = Mth.clamp((Mth.PI + frontBoard.yRot) / Mth.PI, 0, 1);
            float fold = HELD_BEND * spread;
            frontBoard.yRot -= fold;
            spine.yRot -= fold / 2;
            // Slide the binding by the change in its projected half width.
            spine.z += spineHalfWidth * (Mth.sin(-frontBoard.yRot / 2) - Mth.sin(-oldHalfAngle));
        }
        // Turn the model about the spine so both boards open evenly in the renderer's coordinate system.
        root.yRot = -frontBoard.yRot / 2;
        // Adjacent intervals share the same endpoints, including when HutosLib reverses its page motion.
        float pageWeight = Mth.clamp((open - 0.86F) / 0.14F, 0, 1);
        pageWeight *= pageWeight * (3 - 2 * pageWeight);
        if (pageWeight > 0) {
            apply((Mth.floor(pagePhase) & 1) == 0 ? pageForward : pageBackward, Mth.frac(pagePhase), pageWeight);
            // The loose leaf still rests on either cover at the ends of a turn.
            if (held) turningLeaf.yRot *= (Mth.PI + frontBoard.yRot) / Mth.PI;
        }
    }

    private void apply(Track[] clip, float progress, float weight) {
        for (Track track : clip) {
            float[] keys = track.keys;
            int end = 4;
            while (end < keys.length - 4 && keys[end] < progress) end += 4;
            int start = end - 4;
            float ratio = Mth.clamp((progress - keys[start]) / (keys[end] - keys[start]), 0, 1);
            float x = weight * Mth.lerp(ratio, keys[start + 1], keys[end + 1]);
            float y = weight * Mth.lerp(ratio, keys[start + 2], keys[end + 2]);
            float z = weight * Mth.lerp(ratio, keys[start + 3], keys[end + 3]);
            ModelPart bone = bones.get(track.bone);
            if (track.position) {
                bone.x += x;
                bone.y += y;
                bone.z += z;
            } else {
                bone.xRot += x;
                bone.yRot += y;
                bone.zRot += z;
            }
        }
    }

    static ModelPart part(float x, float y, float z, float rx, float ry, float rz, List<ModelPart.Cube> cubes,
            Map<String, ModelPart> children) {
        ModelPart part = new ModelPart(cubes, children);
        part.setInitialPose(PartPose.offsetAndRotation(x, y, z, rx, ry, rz));
        part.resetPose();
        return part;
    }

    static ModelPart.Cube cube(float x, float y, float z, float dx, float dy, float dz, Face... faces) {
        Set<Direction> sides = EnumSet.noneOf(Direction.class);
        for (Face face : faces) sides.add(face.normal);
        ModelPart.Cube cube = new ModelPart.Cube(0, 0, x, y, z, dx, dy, dz, 0, 0, 0, false, 128, 128, sides);
        for (int i = 0; i < faces.length; i++) {
            Face face = faces[i];
            ModelPart.Vertex[] vertices = new ModelPart.Vertex[4];
            for (int j = 0; j < 4; j++) {
                int corner = face.corners[j];
                vertices[j] = new ModelPart.Vertex(x + ((corner & 1) != 0 ? dx : 0),
                        y + ((corner & 2) != 0 ? dy : 0), z + ((corner & 4) != 0 ? dz : 0), 0, 0);
            }
            cube.polygons[i] = new ModelPart.Polygon(vertices, face.u, face.v, face.u2, face.v2, 128, 128, false,
                    face.normal);
        }
        return cube;
    }
}
