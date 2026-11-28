package com.vincenthuto.hemomancy.client.render.world;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.NerveCommandRules;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class NerveCommandGeometryTest {
    @Test void bothCommandsStayFiniteAndBounded() {
        for (int mode : new int[] { NerveCommandRules.REBUKE, NerveCommandRules.IMPRESS, NerveCommandRules.READ })
            for (float age : new float[] { 0, 2, 5, 12, 40 }) {
                var mesh = new HematicRiposteGeometryTest.Capture();
                NerveCommandGeometry.draw(new ManipulationVisualPacket(Form.NERVE_COMMAND, 7, Vec3.ZERO, new Vec3(0, 1.6, 6), 1.9F, 10, mode),
                        new PoseStack(), mesh, new Vec3(3, 2, -4), new Vec3(1, 0, 0), new Vec3(0, 1, 0), 300 + age, age, 1, null);
                assertFalse(mesh.points.isEmpty());
                assertEquals(0, mesh.points.size() % 4);
                assertTrue(mesh.points.size() <= 600, "command mesh too heavy: " + mesh.points.size());
                assertTrue(mesh.points.stream().allMatch(p -> Double.isFinite(p.lengthSqr()) && p.length() < 8));
            }
    }

}
