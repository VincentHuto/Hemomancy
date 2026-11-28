package com.vincenthuto.hemomancy.client.player;

import java.util.HashMap;
import java.util.Map;

/**
 * What Ferric's moveset cues have shown on each body (blood moveset, stage 3), kept for its third-person pose: when a
 * needle flick snapped, when the Retort guard rose and lowered, when a Recoil pushed and of which kind. The geometry
 * that draws each cue stamps it here from the cue's own birth, so every client poses what the server's cue says, the
 * caster's own and an onlooker's alike. Times are game ticks. Render thread only.
 */
public final class FerricMovesetPoseState {
    /** How long a stamp is kept once its move is over, and how long a standing Retort outlives its last stamp. */
    private static final double KEEP_TICKS = 40, STANDING_TICKS = 3;

    private record Stamp(double at, double until, int kind, double seen) {}

    private static final Map<Integer, Stamp> FLICKS = new HashMap<>();
    private static final Map<Integer, Stamp> RETORTS = new HashMap<>();
    private static final Map<Integer, Stamp> RECOILS = new HashMap<>();

    private FerricMovesetPoseState() {}

    /** Every stamp is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        FLICKS.clear();
        RETORTS.clear();
        RECOILS.clear();
    }

    /** A flick left {@code entityId}'s Staff at {@code born}. */
    public static void flicked(int entityId, double born) {
        FLICKS.put(entityId, new Stamp(born, Double.NaN, 0, born));
    }

    /**
     * {@code entityId}'s Retort rose at {@code raised}; {@code lowered} is when it came down, or NaN while it stands.
     * Stamped each frame its collar is drawn, at {@code now}.
     */
    public static void retort(int entityId, double raised, double lowered, double now) {
        RETORTS.put(entityId, new Stamp(raised, lowered, 0, now));
    }

    /** A Recoil of {@code kind} (the cue's radius: 1 shove, 2 wall, 3 floor, 4 ceiling) pushed {@code entityId} at {@code born}. */
    public static void recoiled(int entityId, double born, int kind) {
        RECOILS.put(entityId, new Stamp(born, Double.NaN, kind, born));
    }

    /** Ticks since {@code entityId}'s last flick at {@code now}, or -1 with none kept. */
    public static double sinceFlick(int entityId, double now) {
        return since(FLICKS, entityId, now);
    }

    /** Ticks since {@code entityId}'s Retort rose, or -1 with none standing or lowering. */
    public static double sinceRetortRaised(int entityId, double now) {
        return since(RETORTS, entityId, now);
    }

    /** Ticks since {@code entityId}'s Retort lowered, or -1 while it stands (or with none). */
    public static double sinceRetortLowered(int entityId, double now) {
        Stamp stamp = RETORTS.get(entityId);
        if (stamp == null || Double.isNaN(stamp.until())) return -1;
        return now - stamp.until();
    }

    /** Ticks since {@code entityId}'s last Recoil, or -1 with none kept. */
    public static double sinceRecoil(int entityId, double now) {
        return since(RECOILS, entityId, now);
    }

    /** The kind of {@code entityId}'s last Recoil (1 shove, 2 wall, 3 floor, 4 ceiling), or 0. */
    public static int recoilKind(int entityId) {
        Stamp stamp = RECOILS.get(entityId);
        return stamp == null ? 0 : stamp.kind();
    }

    private static double since(Map<Integer, Stamp> stamps, int entityId, double now) {
        Stamp stamp = stamps.get(entityId);
        if (stamp == null) return -1;
        boolean standing = stamps == RETORTS && Double.isNaN(stamp.until());
        double end = Double.isNaN(stamp.until()) ? stamp.at() : stamp.until();
        // Old stamps go, a standing Retort whose collar is no longer drawn goes, and so do stamps from a clock that has
        // since run backwards (another world).
        boolean stale = standing ? now - stamp.seen() > STANDING_TICKS : now - end > KEEP_TICKS;
        if (stale || now < stamp.at() - 1) {
            stamps.remove(entityId);
            return -1;
        }
        return Math.max(0, now - stamp.at());
    }
}
