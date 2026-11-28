package com.vincenthuto.hemomancy.client.render.world;

import com.vincenthuto.hemomancy.common.damage.SchoolState;
import com.vincenthuto.hemomancy.common.damage.SchoolStateRules;
import com.vincenthuto.hemomancy.common.util.HemoEasing;

/** Presentation of synced school meters in body-relative units. */
final class SchoolStateVisualRules {
    static final double PRESSURE_HEIGHT = .64, ROT_HEIGHT = .49, SHOULDER_HEIGHT = .73;
    static final double CRACK_HEIGHT = .28, BROW_HEIGHT = .86, CROWN_HEIGHT = 1.22;
    static final double PRESSURE_SIZE = .116, ROT_SIZE = .16, FILING_LENGTH = .19, RIME_SIZE = .205;
    static final int CORONA_SEGMENTS = 32;

    private SchoolStateVisualRules() {}

    static int levelMarks(int levels) {
        return SchoolStateRules.depth(SchoolState.RIME, levels, 0, 0);
    }

    static int rotMarks(float debt) {
        return SchoolStateRules.depth(SchoolState.NECROSIS, 1, debt, 0);
    }

    static int burnMarks(double ticksLeft) {
        return ticksLeft <= 0 ? 0 : SchoolStateRules.depth(SchoolState.SEARING, 1, 0, (long) Math.ceil(ticksLeft));
    }

    static double burnUnit(int slot, double ticksLeft) {
        return HemoEasing.smoothstep((ticksLeft - slot * 20) / 10);
    }

    static double burnMass(double ticksLeft) {
        double mass = 0;
        int marks = burnMarks(ticksLeft);
        for (int i = 0; i < marks; i++) mass += burnUnit(i, ticksLeft);
        return mass;
    }
    static double arrival(double age) {
        return HemoEasing.smoothstep(age / 8);
    }

    static double fray(double ticksLeft) {
        return 1 - HemoEasing.smoothstep(ticksLeft / 10);
    }

    static double rimeHeight(int band) {
        return .13 + band * .18;
    }

    static int rimeFacets(double width) {
        return width < .65 ? 2 : width < 1.2 ? 4 : 5;
    }

    static double rimeSize(double width) {
        return width * RIME_SIZE / Math.max(1, width);
    }
}
