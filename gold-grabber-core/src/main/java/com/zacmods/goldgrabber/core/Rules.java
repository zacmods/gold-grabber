package com.zacmods.goldgrabber.core;

/**
 * Tunable timings. Every duration is in game ticks (Minecraft runs 20 ticks per second).
 *
 * @param sub               sub-steps per tile. Actors move one sub-step per tick, so with 5 the
 *                          runner crosses 4 tiles per second. Must be odd so a tile has a true center.
 * @param digTicks          how long the runner is locked in place while a hole is being dug
 * @param holeOpenTicks     how long a finished hole stays fully open
 * @param holeFillTicks     how long the refill animation lasts; anything inside when it ends is crushed
 * @param guardTrapTicks    how long a guard sits in a hole before trying to climb out
 * @param guardRespawnTicks delay between a guard being crushed and reappearing at the top
 * @param guardSpeedNum     guards move on guardSpeedNum out of every guardSpeedDen ticks
 * @param guardSpeedDen     (see guardSpeedNum)
 * @param guardCarryMin     shortest time a guard holds gold before it may drop it
 * @param guardCarryMax     longest time a guard holds gold before it may drop it
 */
public record Rules(
        int sub,
        int digTicks,
        int holeOpenTicks,
        int holeFillTicks,
        int guardTrapTicks,
        int guardRespawnTicks,
        int guardSpeedNum,
        int guardSpeedDen,
        int guardCarryMin,
        int guardCarryMax
) {
    public Rules {
        if (sub < 3 || sub % 2 == 0) throw new IllegalArgumentException("sub must be odd and >= 3");
        if (guardSpeedNum <= 0 || guardSpeedDen <= 0 || guardSpeedNum > guardSpeedDen)
            throw new IllegalArgumentException("guard speed must be a fraction in (0, 1]");
        if (guardCarryMin < 0 || guardCarryMax < guardCarryMin)
            throw new IllegalArgumentException("bad guard carry range");
    }

    /** Starting values chosen to feel close to the 8-bit originals. Tune freely. */
    public static Rules classic() {
        return new Rules(5, 8, 150, 20, 70, 20, 3, 4, 40, 200);
    }
}
