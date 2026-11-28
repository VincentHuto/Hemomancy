package com.vincenthuto.hemomancy.common.damage;

public final class SchoolStateRules {
    private SchoolStateRules() {}

    /** How many levels Pressure, Rime and Disrupted build to for anyone (SS-1; Disrupted from 2026-11-27). */
    public static final int BASE_CAP = 3;
    /** How many they build to for a caster whose cap is raised (a full Edacious set). */
    public static final int RAISED_CAP = 5;
    /** The most levels any state can hold: what save, sync and a hit's application are held to. */
    public static final int MAX_LEVELS = RAISED_CAP;
    /** Living Blade's rupture and the Ferric shatter fire from this many levels up (SS-2). */
    public static final int FINISHER_LEVELS = 3;
    /** Rime's slow stops deepening at this level: 45 percent, never a root. */
    public static final int RIME_SLOW_LEVELS = 3;

    /** The cap a build is held to. Only Pressure, Rime and Disrupted build levels, so only they are raised. */
    public static int cap(SchoolState state, boolean raised) {
        return raised && stacks(state) ? RAISED_CAP : BASE_CAP;
    }

    /** Whether {@code state} builds levels: Pressure, Rime and, since the owner's ruling of 2026-11-27, Disrupted. */
    public static boolean stacks(SchoolState state) {
        return state == SchoolState.PRESSURE || state == SchoolState.RIME || state == SchoolState.DISRUPTED;
    }

    /** Adds levels up to {@code cap}. A level already standing above the builder's cap is never lowered. */
    public static int build(int current, int added, int cap) {
        int held = Math.max(0, current);
        return held >= cap ? held : Math.min(cap, held + Math.max(0, added));
    }

    public static int pressure(int current, boolean bloodless) {
        return pressure(current, bloodless, BASE_CAP);
    }

    public static int pressure(int current, boolean bloodless, int cap) {
        return bloodless ? 0 : build(current, 1, cap);
    }

    public static float ruptureDamage(int levels) {
        return 2 * Math.clamp(levels, 0, MAX_LEVELS);
    }

    public static int rime(int current, int added, long now, long lastBuild) {
        return rime(current, added, now, lastBuild, BASE_CAP);
    }

    public static int rime(int current, int added, long now, long lastBuild, int cap) {
        return now - lastBuild < 10 ? current : build(current, added, cap);
    }

    /** Whether a level-gated finisher (Living Blade's rupture, the Ferric shatter) may fire. */
    public static boolean finisherReady(int levels) {
        return levels >= FINISHER_LEVELS;
    }

    /** A Ferric hit shattering Rime: 4 at three levels and 1 more for each level above. */
    public static float shatterDamage(int levels) {
        return finisherReady(levels) ? 4 + Math.min(levels, MAX_LEVELS) - FINISHER_LEVELS : 0;
    }

    /** The deepest any state reads on the depth scale (SS-3). */
    public static final int MAX_DEPTH = 5;
    /** What each point of depth adds to a Gorge hit (SS-4): 6 percent, 30 at the deepest. */
    public static final float GORGE_PER_DEPTH = 0.06F;
    /** Which state is deepest when two read the same, after the state of the hit's own school. */
    public static final java.util.List<SchoolState> DEPTH_ORDER = java.util.List.of(SchoolState.PRESSURE, SchoolState.RIME,
            SchoolState.NECROSIS, SchoolState.SEARING, SchoolState.LODESTONE, SchoolState.ILLUMINATED,
            SchoolState.OBSCURED, SchoolState.DISRUPTED);

    /**
     * How deep a state a body carries is, on one scale of 0 to 5 (SS-3). Pressure, Rime and Disrupted read their levels. Necrosis
     * reads 1 and 1 more for each 1.5 of banked debt. Searing reads its seconds of burn left, rounded up, to 4. The
     * states that are only on or off read 1. Veiled is the caster's own concealment and reads 0.
     */
    public static int depth(SchoolState state, int levels, float stored, long burnTicksLeft) {
        return switch (state) {
            case PRESSURE, RIME, DISRUPTED -> Math.clamp(levels, 0, MAX_DEPTH);
            case NECROSIS -> Math.min(MAX_DEPTH, 1 + (int) (Math.max(0, stored) / 1.5F));
            case SEARING -> (int) Math.clamp((Math.max(0, burnTicksLeft) + 19) / 20, 1, 4);
            case LODESTONE, ILLUMINATED, OBSCURED -> 1;
            case VEILED -> 0;
        };
    }

    /**
     * The deepest of {@code depths}: the greatest depth, a tie going to {@code own} (the state of the hit's own
     * school) and then down {@link #DEPTH_ORDER}. Null when nothing reads above 0.
     */
    @javax.annotation.Nullable
    public static SchoolState deepest(java.util.Map<SchoolState, Integer> depths, @javax.annotation.Nullable SchoolState own) {
        SchoolState best = null;
        int most = 0;
        if (own != null && depths.getOrDefault(own, 0) > 0) {
            best = own;
            most = depths.get(own);
        }
        for (SchoolState state : DEPTH_ORDER) {
            int depth = depths.getOrDefault(state, 0);
            if (depth > most) {
                best = state;
                most = depth;
            }
        }
        return best;
    }

    /** What a Gorge hit is multiplied by against a body whose deepest state reads {@code depth}. */
    public static float gorgeMultiplier(int depth) {
        return 1 + GORGE_PER_DEPTH * Math.clamp(depth, 0, MAX_DEPTH);
    }

    /** A full Rimebound Sentence sets three levels and leaves a deeper Rime as it is. */
    public static int sentenceLevels(int current) {
        return Math.max(current, BASE_CAP);
    }

    public static float necrosisDebt(float stored, float healthDamage, boolean direct) {
        return Math.clamp(stored + (direct ? Math.max(0, healthDamage) * 0.25f : 0), 0, 6);
    }

    public static float combustionDamage(long remainingTicks) {
        return Math.clamp((remainingTicks + 19) / 20, 0, 4);
    }

    public static float combustionDamage(long expires, long nextTick, long now) {
        long first = Math.max(nextTick, now);
        return first > expires ? 0 : Math.clamp(1 + (expires - first) / 20, 0, 4);
    }

    public static int rimeAfterHeat(int levels) {
        return Math.max(0, levels - 1);
    }

    public static boolean mayIgnite(int rime, boolean wet, boolean fireImmune) {
        return rime == 0 && !wet && !fireImmune;
    }

    public static boolean canPerceive(boolean obscured, boolean veiled, boolean illuminated,
                                     boolean scriptedBoss, double distanceSquared) {
        return scriptedBoss || illuminated || distanceSquared <= 16 || (!obscured && !veiled);
    }
}
