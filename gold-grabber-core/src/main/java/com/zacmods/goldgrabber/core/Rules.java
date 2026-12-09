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
 * @param guardPacePercent  guard speed as a percent of the original's pace, where guards share a
 *                          number of moves that grows with how many there are: one or two guards
 *                          each move at half the runner's speed, eight at about 3/8. 100 = original.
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
        int guardPacePercent,
        int guardCarryMin,
        int guardCarryMax
) {
    public Rules {
        if (sub < 3 || sub % 2 == 0) throw new IllegalArgumentException("sub must be odd and >= 3");
        if (guardPacePercent <= 0 || guardPacePercent > 200)
            throw new IllegalArgumentException("guard pace must be 1..200 percent");
        if (guardCarryMin < 0 || guardCarryMax < guardCarryMin)
            throw new IllegalArgumentException("bad guard carry range");
    }

    /** Starting values chosen to feel close to the 8-bit originals. Tune freely. */
    public static Rules classic() {
        return new Rules(5, 8, 150, 20, 70, 20, 100, 25, 75);
    }
}
