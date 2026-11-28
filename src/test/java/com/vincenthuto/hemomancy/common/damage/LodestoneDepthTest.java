package com.vincenthuto.hemomancy.common.damage;

import com.vincenthuto.hemomancy.common.capability.player.harbinger.temperament.EnumBloodTemper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Lodged needles (blood moveset, stage 3) are a count beside Lodestone, never its levels: at every count Lodestone reads
 * one level and depth 1, and the count is saved and read back with the entry under {@code needles}.
 */
class LodestoneDepthTest {
	@Test
	void lodestoneReadsOneLevelAndDepthOneAtEveryNeedleCount() {
		for (int needles = 0; needles <= SchoolStateRules.MAX_LEVELS; needles++) {
			SchoolCombatState state = new SchoolCombatState();
			SchoolCombatState.Entry entry = new SchoolCombatState.Entry(SchoolHitContext.direct(
					ResourceLocation.fromNamespaceAndPath("hemomancy", "blood_needle"), EnumBloodTemper.FERRIC, null, null), 0L, 160);
			entry.needles = needles;
			state.put(SchoolState.LODESTONE, entry);
			CompoundTag saved = state.serializeNBT(null);
			assertNotNull(saved);
			SchoolCombatState read = new SchoolCombatState();
			read.deserializeNBT(null, saved);
			SchoolCombatState.Entry back = read.get(SchoolState.LODESTONE);
			assertNotNull(back, "Lodestone did not survive the save");
			assertEquals(1, back.levels, "needles became Lodestone levels at " + needles);
			assertEquals(needles, back.needles, "the count did not survive the save");
			assertEquals(1, SchoolStateRules.depth(SchoolState.LODESTONE, back.levels, back.stored, 0L),
					"Lodestone's depth moved with its needles at " + needles);
		}
	}
}
