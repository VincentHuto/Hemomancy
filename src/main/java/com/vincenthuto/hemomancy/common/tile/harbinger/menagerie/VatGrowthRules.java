package com.vincenthuto.hemomancy.common.tile.harbinger.menagerie;

public final class VatGrowthRules {
    private VatGrowthRules() {}

    public static double cost(float adultHealth, boolean brood) {
        double field = Math.max(150.0, adultHealth * 30.0);
        return brood ? field * 0.75 : field;
    }

    public static int seconds(boolean brood) {
        return brood ? 90 : 120;
    }
}
