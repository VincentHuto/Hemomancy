package com.vincenthuto.hemomancy.common.entity.menagerie;

import java.util.List;

public final class WildParasiteRules {
    private WildParasiteRules() {}

    public static WildParasite pick(List<WildParasite> eligible, boolean initial, double roll, int choice) {
        if (eligible.isEmpty() || roll >= (initial ? .20 : .10)) return null;
        return eligible.get(choice);
    }

    public static long nextRoll(long now, boolean collected) {
        return now + (collected ? 48_000 : 24_000);
    }
}
