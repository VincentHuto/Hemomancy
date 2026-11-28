package com.vincenthuto.hemomancy.client.render.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vincenthuto.hemomancy.common.manipulation.ManipulationVisuals.Form;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SaltatoryRun;
import com.vincenthuto.hemomancy.common.manipulation.ductilis.SynapticCurrentSculpting;
import com.vincenthuto.hemomancy.common.network.particle.ManipulationVisualPacket;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Ductilis's moveset looks stay finite, bounded and light across their timelines (blood moveset, stage 3). */
class DuctilisMovesetGeometryTest {
    private static final Vec3 RIGHT = new Vec3(1, 0, 0), UP = new Vec3(0, 1, 0);

    @Test
    void theSignalRunsLegStaysOnItsPathAndLight() {
        Vec3 start = new Vec3(10, 65, 10), node = new Vec3(19, 65.4, 14);
        for (int airborne = 0; airborne <= 1; airborne++)
            for (float age : new float[] {0, 2, 6, 9, 12, 15}) {
                var mesh = new HematicRiposteGeometryTest.Capture();
                var packet = new ManipulationVisualPacket(Form.SALTATORY_STEP, -1, start, node, 2.5F, SaltatoryRun.CUE_TICKS,
                        (42 << 1) | airborne);
                SaltatoryStepGeometry.draw(packet, new PoseStack(), mesh, new Vec3(-3, 2, -4), RIGHT, UP, 500 + age, age, 1, null,
                        false, 0.5F);
                assertFalse(mesh.points.isEmpty(), "the leg draws at age " + age);
                assertEquals(0, mesh.points.size() % 4);
                assertTrue(mesh.points.size() <= 1600, "leg mesh too heavy: " + mesh.points.size());
                assertTrue(mesh.points.stream().allMatch(p -> Double.isFinite(p.lengthSqr()) && p.length() < 16));
            }
        assertEquals(42, SaltatoryStepGeometry.caster(new ManipulationVisualPacket(Form.SALTATORY_STEP, -1, start, node, 2.5F, 22,
                (42 << 1) | 1)));
        SaltatoryStepGeometry.clear();
    }

    @Test
    void theCurrentsTrunkAndLinksStayFiniteAndFine() {
        for (float age : new float[] {0, 0.5F, 1.5F, 3, 6, 9}) {
            var trunk = new HematicRiposteGeometryTest.Capture();
            SynapticCurrentGeometry.draw(new ManipulationVisualPacket(Form.SYNAPTIC_WEB, 7, Vec3.ZERO, new Vec3(0, 1.2, 6), 0,
                            SynapticCurrentSculpting.WEB_CUE_TICKS, 99), new PoseStack(), trunk, new Vec3(0, 1.6, -3), RIGHT, UP,
                    300 + age, age, 1, CasterFrame.standing(false), null, Vec3.ZERO);
            assertEquals(0, trunk.points.size() % 4);
            assertTrue(trunk.points.size() <= 600, "trunk too heavy: " + trunk.points.size());
            assertTrue(trunk.points.stream().allMatch(p -> Double.isFinite(p.lengthSqr()) && p.length() < 10));
            for (int index = 1; index <= 3; index++) {
                var link = new HematicRiposteGeometryTest.Capture();
                Vec3 root = new Vec3(0, 1, 6);
                SynapticCurrentGeometry.draw(new ManipulationVisualPacket(Form.SYNAPTIC_WEB, -1, root, root.add(3, 0, index), index,
                                SynapticCurrentSculpting.WEB_CUE_TICKS, 100 + index), new PoseStack(), link, new Vec3(0, 1.6, -9), RIGHT, UP,
                        300 + age, age, 1, CasterFrame.standing(false), null, root);
                assertEquals(0, link.points.size() % 4);
                assertTrue(link.points.size() <= 400, "link too heavy: " + link.points.size());
                assertTrue(link.points.stream().allMatch(p -> Double.isFinite(p.lengthSqr()) && p.length() < 8));
            }
        }
        SynapticCurrentGeometry.clear();
    }
}
