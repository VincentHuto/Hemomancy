package com.vincenthuto.hemomancy.common.worldgen.terrain.cortical;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** The Cortical Storm's cloud banks (revision 2), planned from real archipelago plans. */
class CorticalCloudBanksTest {
	private static final CorticalArchipelagoPlan.SpotFilter ACCEPT_ALL = (x, z, radius) -> true;

	private record Archipelago(int mindX, int mindY, int mindZ, List<CorticalCloudBanks.Node> nodes,
			List<CorticalCloudBanks.Cable> cables) {
		List<CorticalCloudBanks.Bank> banks() {
			return CorticalCloudBanks.plan(mindX, mindY, mindZ, nodes, cables);
		}
	}

	private static Archipelago archipelago(long seed, int mindX, int mindZ) {
		List<CorticalArchipelagoPlan.Node> planned = CorticalArchipelagoPlan.plan(seed, mindX, mindZ, ACCEPT_ALL);
		List<CorticalNetworkPlan.Island> centres = new ArrayList<>();
		Map<CorticalNetworkPlan.Island, Integer> index = new HashMap<>();
		for (CorticalArchipelagoPlan.Node node : planned) {
			CorticalNetworkPlan.Island centre = new CorticalNetworkPlan.Island(node.x(), node.y(), node.z());
			if (index.putIfAbsent(centre, index.size()) == null) centres.add(centre);
		}
		List<CorticalCloudBanks.Cable> cables = new ArrayList<>();
		for (CorticalNetworkPlan.Cable cable : CorticalNetworkPlan.connect(centres, seed)) {
			cables.add(new CorticalCloudBanks.Cable(index.get(cable.from()), index.get(cable.to())));
		}
		return new Archipelago(mindX, 96 + (int) Math.floorMod(seed, 45L), mindZ, CorticalCloudBanks.nodesOf(planned),
				cables);
	}

	@Test
	void deterministic_for_a_seed() {
		for (long seed = 1; seed < 20; seed++) {
			Archipelago archipelago = archipelago(seed, 712, 1480);
			assertEquals(archipelago.banks(), archipelago.banks(), "seed " + seed);
		}
		assertNotEquals(archipelago(3L, 712, 1480).banks(), archipelago(4L, 2000, -640).banks());
	}

	@Test
	void sizes_within_range() {
		for (long seed = 1; seed < 40; seed++) {
			for (CorticalCloudBanks.Bank bank : archipelago(seed, (int) (seed * 977), (int) (-seed * 433)).banks()) {
				assertTrue(bank.largest() >= CorticalCloudBanks.MIN_RADIUS - 1.0E-9
						&& bank.largest() <= CorticalCloudBanks.MAX_RADIUS + 1.0E-9, bank.toString());
				assertTrue(Math.min(bank.rx(), Math.min(bank.ry(), bank.rz())) >= CorticalCloudBanks.MIN_THICKNESS - 1.0E-9,
						bank.toString());
				if (bank.kind() != CorticalCloudBanks.Kind.WISP) {
					assertTrue(bank.ry() <= bank.rx() * 0.95D, "banks are wider than tall: " + bank);
				}
			}
		}
	}

	@Test
	void no_bank_centred_in_terrain() {
		for (long seed = 1; seed < 40; seed++) {
			Archipelago archipelago = archipelago(seed, 0, 0);
			for (CorticalCloudBanks.Bank bank : archipelago.banks()) {
				assertFalse(CorticalCloudBanks.insideTerrain(bank.x(), bank.y(), bank.z(), archipelago.mindX(),
						archipelago.mindY(), archipelago.mindZ(), archipelago.nodes()), "seed " + seed + ": " + bank);
			}
		}
	}

	@Test
	void every_kind_present_and_count_in_range() {
		for (long seed = 1; seed < 40; seed++) {
			List<CorticalCloudBanks.Bank> banks = archipelago(seed, 0, 0).banks();
			Set<CorticalCloudBanks.Kind> kinds = EnumSet.noneOf(CorticalCloudBanks.Kind.class);
			banks.forEach(bank -> kinds.add(bank.kind()));
			assertEquals(EnumSet.allOf(CorticalCloudBanks.Kind.class), kinds, "seed " + seed);
			assertTrue(banks.size() >= CorticalCloudBanks.MIN_BANKS && banks.size() <= CorticalCloudBanks.MAX_BANKS,
					"seed " + seed + ": " + banks.size() + " banks");
		}
	}

	@Test
	void collar_is_ragged_not_a_ring() {
		Archipelago archipelago = archipelago(11L, 0, 0);
		double near = Double.MAX_VALUE;
		double far = 0.0D;
		double low = Double.MAX_VALUE;
		double high = -Double.MAX_VALUE;
		for (CorticalCloudBanks.Bank bank : archipelago.banks()) {
			if (bank.kind() != CorticalCloudBanks.Kind.COLLAR) continue;
			double distance = Math.hypot(bank.x(), bank.z());
			near = Math.min(near, distance);
			far = Math.max(far, distance);
			low = Math.min(low, bank.y());
			high = Math.max(high, bank.y());
		}
		assertTrue(far - near > 30.0D, "collar distances should differ: " + near + ".." + far);
		assertTrue(high - low > 30.0D, "collar heights should differ: " + low + ".." + high);
	}

	@Test
	void free_banks_orbit_and_wrap_exactly() {
		CorticalCloudBanks.Bank free = archipelago(5L, 0, 0).banks().stream()
				.filter(bank -> bank.kind() == CorticalCloudBanks.Kind.FREE).findFirst().orElseThrow();
		double[] start = CorticalCloudBanks.centre(free, 0, 0, 0L, 0.0F);
		double[] later = CorticalCloudBanks.centre(free, 0, 0, free.orbitTicks() / 4L, 0.0F);
		double[] wrapped = CorticalCloudBanks.centre(free, 0, 0, 2147483648L * free.orbitTicks(), 0.0F);
		assertTrue(Math.hypot(later[0] - start[0], later[2] - start[2]) > 10.0D, "a free bank should move");
		assertEquals(start[0], wrapped[0], 1.0E-6D);
		assertEquals(start[2], wrapped[2], 1.0E-6D);
		assertEquals(free.orbitRadius(), Math.hypot(later[0], later[2]), 1.0E-6D);
	}

	@Test
	void lightning_hops_to_neighbours() {
		Archipelago archipelago = archipelago(7L, 0, 0);
		List<CorticalCloudBanks.Bank> banks = archipelago.banks();
		List<double[]> centres = banks.stream().map(bank -> CorticalCloudBanks.centre(bank, 0, 0, 0L, 0.0F)).toList();
		int from = CorticalCloudBanks.nearest(banks, centres, 150, 120, 0);
		assertTrue(from >= 0);
		for (long seed = 0; seed < 50; seed++) {
			List<Integer> hops = CorticalCloudBanks.hops(banks, centres, from, CorticalStormRules.MAX_HOPS, seed);
			assertTrue(hops.size() <= CorticalStormRules.MAX_HOPS);
			for (int hop : hops) {
				assertNotEquals(from, hop);
				double[] a = centres.get(from);
				double[] b = centres.get(hop);
				assertTrue(Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2))
						<= CorticalCloudBanks.HOP_RANGE + 1.0E-9);
			}
		}
		double[] inside = CorticalCloudBanks.pointToward(banks.get(from), centres.get(from), 150, 120, 0, 0.5D);
		assertTrue(CorticalCloudBanks.reach(banks.get(from), centres.get(from), inside[0], inside[1], inside[2]) <= 0.75D);
	}

	@Test
	void strikes_go_up_into_a_bank_above_the_node() {
		CorticalCloudBanks.Bank below = new CorticalCloudBanks.Bank(CorticalCloudBanks.Kind.RIM, 0, 80, 0, 30, 12, 25, 0,
				1L, 0, 0, 0);
		CorticalCloudBanks.Bank above = new CorticalCloudBanks.Bank(CorticalCloudBanks.Kind.FREE, 40, 160, 0, 30, 12, 25,
				0, 2L, 0, 0, 0);
		List<CorticalCloudBanks.Bank> banks = List.of(below, above);
		List<double[]> centres = List.of(new double[] { 0, 80, 0 }, new double[] { 40, 160, 0 });
		// The bank below is nearer, but the strike goes up.
		assertEquals(0, CorticalCloudBanks.nearest(banks, centres, 0, 100, 0));
		assertEquals(1, CorticalCloudBanks.strikeTarget(banks, centres, 0, 100, 0));
		// With nothing above, it still finds a bank.
		assertEquals(0, CorticalCloudBanks.strikeTarget(List.of(below), List.of(new double[] { 0, 80, 0 }), 0, 100, 0));
	}
}
