package com.vincenthuto.hemomancy.client.player;

import java.util.HashMap;
import java.util.Map;

/**
 * What Ductilis's moveset cues have shown on each caster (blood moveset, stage 3), kept for its poses: when a signal run's
 * leg began and how long its ride lasts, while the Current's trunk is drawn from the hand, and while the Command's
 * cross-bar is held and when its last order snapped. The geometry that draws each cue stamps it here from the cue's own
 * birth or each frame it draws, so every client poses what the server's cue says, the caster's own and an onlooker's
 * alike. Times are game ticks. Render thread only.
 */
public final class DuctilisMovesetPoseState {
    /** How long a run's stamp is kept past its ride, and how long a held move outlives its last drawn frame. */
    private static final double KEEP_TICKS = 20, HELD_TICKS = 3;

    private record Stamp(double at, double until, double seen) {}

    private static final Map<Integer, Stamp> RUNS = new HashMap<>();
    private static final Map<Integer, Stamp> CURRENTS = new HashMap<>();
    private static final Map<Integer, Stamp> COMMANDS = new HashMap<>();

    private DuctilisMovesetPoseState() {}

    /** Every stamp is keyed by entity id, which the next world reuses: forgotten on logout. */
    public static void clear() {
        RUNS.clear();
        CURRENTS.clear();
        COMMANDS.clear();
    }

    /** A leg of the signal run carried {@code entityId} from {@code born}, its ride lasting {@code ride} ticks. */
    public static void ran(int entityId, double born, int ride) {
        Stamp last = RUNS.get(entityId);
        if (last != null && last.at() >= born) return;
        RUNS.put(entityId, new Stamp(born, born + ride, born));
    }

    /** {@code entityId}'s Current trunk was drawn from its hand at {@code now}. */
    public static void current(int entityId, double now) {
        Stamp last = CURRENTS.get(entityId);
        boolean fresh = last == null || now - last.seen() > HELD_TICKS;
        CURRENTS.put(entityId, new Stamp(fresh ? now : last.at(), Double.NaN, now));
    }

    /** {@code entityId}'s Command cross-bar was drawn at {@code now}; {@code order} is when its last order snapped, or NaN. */
    public static void command(int entityId, double now, double order) {
        Stamp last = COMMANDS.get(entityId);
        boolean fresh = last == null || now - last.seen() > HELD_TICKS;
        COMMANDS.put(entityId, new Stamp(fresh ? now : last.at(), order, now));
    }

    /** Ticks since {@code entityId}'s leg began at {@code now}, or -1 with none kept. */
    public static double sinceRun(int entityId, double now) {
        Stamp stamp = RUNS.get(entityId);
        if (stamp == null) return -1;
        if (now - stamp.until() > KEEP_TICKS || now < stamp.at() - 1) {
            RUNS.remove(entityId);
            return -1;
        }
        return Math.max(0, now - stamp.at());
    }

    /** How many ticks {@code entityId}'s last leg is carried, or 0 with none kept. */
    public static double runTicks(int entityId) {
        Stamp stamp = RUNS.get(entityId);
        return stamp == null ? 0 : stamp.until() - stamp.at();
    }

    /** Ticks {@code entityId} has held the Current, or -1 when its trunk is no longer drawn. */
    public static double sinceCurrent(int entityId, double now) {
        return held(CURRENTS, entityId, now);
    }

    /** Ticks {@code entityId} has held the Command's cross-bar, or -1 when it is no longer drawn. */
    public static double sinceCommand(int entityId, double now) {
        return held(COMMANDS, entityId, now);
    }

    /** Ticks since {@code entityId}'s last order snapped its strings, or -1 with none. */
    public static double sinceOrder(int entityId, double now) {
        Stamp stamp = COMMANDS.get(entityId);
        if (stamp == null || Double.isNaN(stamp.until())) return -1;
        return Math.max(0, now - stamp.until());
    }

    private static double held(Map<Integer, Stamp> stamps, int entityId, double now) {
        Stamp stamp = stamps.get(entityId);
        if (stamp == null) return -1;
        // A held move whose look is no longer drawn has ended, and so has a stamp from a clock that has run backwards.
        if (now - stamp.seen() > HELD_TICKS || now < stamp.at() - 1) {
            stamps.remove(entityId);
            return -1;
        }
        return Math.max(0, now - stamp.at());
    }
}
