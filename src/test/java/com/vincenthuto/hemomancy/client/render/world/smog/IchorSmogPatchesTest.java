package com.vincenthuto.hemomancy.client.render.world.smog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class IchorSmogPatchesTest {
	@Test
	void a_pool_smokes_over_its_surface() {
		List<int[]> surface = new ArrayList<>();
		for (int x = 0; x < 6; x++) for (int z = 0; z < 6; z++) surface.add(new int[] { x, 40, z });
		List<IchorSmogPatches.Patch> patches = IchorSmogPatches.plan(surface, List.of());
		assertEquals(1, patches.size());
		IchorSmogPatches.Patch pool = patches.get(0);
		assertEquals(IchorSmogPatches.Kind.POOL, pool.kind());
		assertEquals(41.0D, pool.surface(), 1e-9);
		assertTrue(pool.y() > pool.surface() && pool.y() - pool.ry() < pool.surface(), "the smog sits on the surface");
		assertEquals(3.0D, pool.x(), 1e-9);
		assertTrue(pool.rx() >= IchorSmogPatches.MIN_POOL_HALF_WIDTH);
	}

	@Test
	void a_pool_smokes_no_higher_than_a_block_and_a_half() {
		List<int[]> lake = new ArrayList<>();
		for (int x = 0; x < 10; x++) for (int z = 0; z < 10; z++) lake.add(new int[] { x, 40, z });
		List<int[]> puddle = new ArrayList<>();
		for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) puddle.add(new int[] { x + 20, 40, z + 20 });
		for (List<int[]> surface : List.of(lake, puddle)) {
			IchorSmogPatches.Patch pool = IchorSmogPatches.plan(surface, List.of()).get(0);
			double top = pool.y() + pool.ry() - pool.surface();
			assertTrue(top <= 1.5D + 1e-9, "the haze tops out at a block and a half, not " + top);
			assertTrue(top >= 1.0D, "but stands at least a block over the blood, not " + top);
		}
	}

	@Test
	void a_lone_block_does_not_smoke() {
		assertTrue(IchorSmogPatches.plan(List.<int[]>of(new int[] { 5, 40, 5 }), List.of()).isEmpty());
	}

	@Test
	void a_fall_becomes_a_tall_column() {
		List<int[]> falling = new ArrayList<>();
		for (int y = 30; y < 42; y++) falling.add(new int[] { 9, y, 9 });
		List<IchorSmogPatches.Patch> patches = IchorSmogPatches.plan(List.of(), falling);
		assertEquals(1, patches.size());
		IchorSmogPatches.Patch fall = patches.get(0);
		assertEquals(IchorSmogPatches.Kind.FALL, fall.kind());
		assertTrue(fall.ry() > fall.rx() * 2.0D, "taller than wide");
		assertTrue(fall.y() - fall.ry() <= 30 && fall.y() + fall.ry() >= 42, "covers the whole fall");
	}

	@Test
	void a_lake_breaks_into_overlapping_cells() {
		List<int[]> surface = new ArrayList<>();
		for (int x = 0; x < 30; x++) for (int z = 0; z < 30; z++) surface.add(new int[] { x, 40, z });
		assertEquals(9, IchorSmogPatches.plan(surface, List.of()).size());
	}
}
