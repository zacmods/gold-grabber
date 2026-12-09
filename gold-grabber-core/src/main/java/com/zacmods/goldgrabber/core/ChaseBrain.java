package com.zacmods.goldgrabber.core;

import java.util.function.IntPredicate;

/**
 * PLACEHOLDER guard AI: good enough to playtest the rules, not a copy of the original.
 *
 * <p>Like the 8-bit guards it is deliberately simple: get onto the runner's row, then run at
 * them. It treats open holes as solid floor, so guards walk straight into your traps. The next
 * step is replacing this with a port of the original's guard logic, which is what gives the
 * classic game its "I can bait them" feel.
 */
public final class ChaseBrain implements GuardBrain {

    @Override
    public Move choose(BoardState b, Guard g) {
        Runner r = b.runner();
        int gx = g.tileX(), gy = g.tileY();
        int rx = r.tileX(), ry = r.tileY();

        if (ry == gy && rx != gx && clearRun(b, gx, rx, gy)) {
            return rx < gx ? Move.LEFT : Move.RIGHT;
        }

        if (ry < gy) {                                   // runner is above: find a way up
            if (b.isLadder(gx, gy) && b.canEnter(gx, gy - 1)) return Move.UP;
            if (g.offY() > 0 && b.isLadder(gx, gy + 1)) return Move.UP;
            int col = nearest(b, gx, gy, rx, x -> b.isLadder(x, gy) && b.canEnter(x, gy - 1));
            if (col != Integer.MIN_VALUE) return toward(gx, col);
        } else if (ry > gy) {                            // runner is below: find a way down
            if (canDescend(b, gx, gy)) return Move.DOWN;
            int col = nearest(b, gx, gy, rx, x -> canDescend(b, x, gy) || isLedgeEdge(b, x, gy));
            if (col != Integer.MIN_VALUE) return toward(gx, col);
        }

        if (rx != gx) return rx < gx ? Move.LEFT : Move.RIGHT;
        return Move.NONE;
    }

    private static Move toward(int from, int to) {
        if (to < from) return Move.LEFT;
        if (to > from) return Move.RIGHT;
        return Move.NONE;
    }

    /** Guards think an open hole is floor. That's what makes them trappable. */
    private static boolean looksStandable(BoardState b, int x, int y) {
        return b.isStandable(x, y) || b.isHole(x, y + 1);
    }

    private static boolean canDescend(BoardState b, int x, int y) {
        if (b.isHole(x, y + 1)) return false;
        if (b.isLadder(x, y + 1)) return true;
        if (b.isLadder(x, y) && b.canEnter(x, y + 1)) return true;
        return b.isBar(x, y) && b.canEnter(x, y + 1);
    }

    /** A cell you'd simply drop from (no floor under it). */
    private static boolean isLedgeEdge(BoardState b, int x, int y) {
        return !looksStandable(b, x, y) && b.canEnter(x, y + 1);
    }

    private static boolean clearRun(BoardState b, int from, int to, int y) {
        int dir = to < from ? -1 : 1;
        for (int x = from + dir; x != to + dir; x += dir) {
            if (!b.canEnter(x, y) || !looksStandable(b, x, y)) return false;
        }
        return true;
    }

    /** Nearest column on this row matching {@code goal} that can be walked to. MIN_VALUE if none. */
    private static int nearest(BoardState b, int gx, int y, int rx, IntPredicate goal) {
        int best = Integer.MIN_VALUE, bestDist = Integer.MAX_VALUE;
        for (int dir = -1; dir <= 1; dir += 2) {
            for (int x = gx + dir, d = 1; ; x += dir, d++) {
                if (!b.canEnter(x, y)) break;
                if (goal.test(x)) {
                    boolean better = d < bestDist
                            || (d == bestDist && Math.abs(x - rx) < Math.abs(best - rx));
                    if (better) {
                        best = x;
                        bestDist = d;
                    }
                    break;
                }
                if (!looksStandable(b, x, y)) break;
            }
        }
        return best;
    }
}
