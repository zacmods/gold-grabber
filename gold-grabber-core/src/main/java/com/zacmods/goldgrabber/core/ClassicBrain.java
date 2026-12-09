package com.zacmods.goldgrabber.core;

/**
 * Guard AI modeled on how the 1983 original's guards decide, as documented by fans who
 * reverse-engineered it (this is an independent implementation of that behavior, not a copy of
 * anyone's code). The point is predictability: guards aren't path-finders, so players can learn
 * to bait them.
 *
 * <ol>
 *   <li>On the runner's row with a walkable path to them (and the runner not falling): walk at them.</li>
 *   <li>Otherwise, look along the floor the guard is on. For every column it can reach, consider
 *       going down there (if the cell below is open) or up there (if it's a ladder), follow that
 *       column as far as it leads, and rate where it ends up:
 *       on the runner's row = how far the column is from the guard (lower is better);
 *       above the runner = 100 + rows apart; below the runner = 200 + rows apart.
 *       The guard's own column is tried first, then the left side, then the right side; on a tie the
 *       earlier one wins. That fixed order is why guards sometimes go the "wrong" way.</li>
 * </ol>
 *
 * Like the original's, these guards can't see holes: a dug hole looks like the brick it was, so a
 * guard keeps coming at you and walks straight in.
 */
public final class ClassicBrain implements GuardBrain {
    private static final int WORST = 255;
    private static final int ABOVE = 100;
    private static final int BELOW = 200;

    @Override
    public Move choose(BoardState b, Guard g) {
        Runner r = b.runner();
        int gx = g.tileX(), gy = g.tileY();
        int rx = r.tileX(), ry = r.tileY();

        if (gy == ry && !runnerFalling(b, r)) {
            Move chase = chaseOnRow(b, g, gx, rx, gy, r);
            if (chase != null) return chase;
        }
        return scanFloor(b, gx, gy, ry);
    }

    // ------------------------------------------------------------------ same row

    private static Move chaseOnRow(BoardState b, Guard g, int gx, int rx, int y, Runner r) {
        if (gx == rx) {
            // Same tile: close the last bit of distance.
            if (r.px < g.px) return Move.LEFT;
            if (r.px > g.px) return Move.RIGHT;
            return Move.NONE;
        }
        int dir = rx < gx ? -1 : 1;
        for (int x = gx + dir; x != rx; x += dir) {
            if (!enter(b, x, y) || !walkable(b, x, y)) return null;
        }
        return dir < 0 ? Move.LEFT : Move.RIGHT;
    }

    private static boolean runnerFalling(BoardState b, Runner r) {
        int tx = r.tileX(), ty = r.tileY();
        if (b.isLadder(tx, ty) || (b.isBar(tx, ty) && r.offY() == 0)) return false;
        return r.offY() < 0 || !b.isStandable(tx, ty);
    }

    /** Can a guard pass through (x, y) without dropping? Like the original, a bar below counts. */
    private static boolean walkable(BoardState b, int x, int y) {
        return b.isLadder(x, y) || b.isBar(x, y) || y >= b.height() - 1
                || floor(b, x, y + 1) || b.isBar(x, y + 1) || b.guardAt(x, y + 1, null) != null;
    }

    // ------------------------------------------------------------------ floor scan

    private static Move scanFloor(BoardState b, int gx, int gy, int ry) {
        int left = floorEnd(b, gx, gy, -1);
        int right = floorEnd(b, gx, gy, 1);
        int best = WORST;
        Move move = Move.NONE;

        // The guard's own column first.
        if (openBelow(b, gx, gy)) {
            int rating = rate(scanDown(b, gx, gy, ry), ry, gx, gx);
            if (rating < best) {
                best = rating;
                move = Move.DOWN;
            }
        }
        if (b.isLadder(gx, gy)) {
            int rating = rate(scanUp(b, gx, gy, ry), ry, gx, gx);
            if (rating < best) {
                best = rating;
                move = Move.UP;
            }
        }
        // Then the left side, from the far end in.
        for (int x = left; x < gx; x++) {
            if (openBelow(b, x, gy)) {
                int rating = rate(scanDown(b, x, gy, ry), ry, x, gx);
                if (rating < best) {
                    best = rating;
                    move = Move.LEFT;
                }
            }
            if (b.isLadder(x, gy)) {
                int rating = rate(scanUp(b, x, gy, ry), ry, x, gx);
                if (rating < best) {
                    best = rating;
                    move = Move.LEFT;
                }
            }
        }
        // Then the right side, from the far end in.
        for (int x = right; x > gx; x--) {
            if (openBelow(b, x, gy)) {
                int rating = rate(scanDown(b, x, gy, ry), ry, x, gx);
                if (rating < best) {
                    best = rating;
                    move = Move.RIGHT;
                }
            }
            if (b.isLadder(x, gy)) {
                int rating = rate(scanUp(b, x, gy, ry), ry, x, gx);
                if (rating < best) {
                    best = rating;
                    move = Move.RIGHT;
                }
            }
        }
        return move;
    }

    /**
     * How far along this row the guard can go in one direction: walk while there's something to
     * stand on, and include the first cell past an edge (where it would drop). Walls stop it.
     */
    private static int floorEnd(BoardState b, int gx, int y, int dir) {
        int x = gx;
        while (true) {
            int nx = x + dir;
            if (!enter(b, nx, y)) return x;
            x = nx;
            if (!walkable(b, x, y)) return x;
        }
    }

    private static boolean openBelow(BoardState b, int x, int y) {
        return y < b.height() - 1 && enter(b, x, y + 1);
    }

    /** Follow a column down; return the row where the guard would end up. */
    private static int scanDown(BoardState b, int x, int y, int ry) {
        while (y < b.height() - 1 && enter(b, x, y + 1)) {
            y++;
            if (y >= ry && sideExit(b, x, y)) break;
        }
        return y;
    }

    /** Follow a ladder up; return the row where the guard would end up. */
    private static int scanUp(BoardState b, int x, int y, int ry) {
        while (y > 0 && b.isLadder(x, y) && enter(b, x, y - 1)) {
            y--;
            if (y <= ry && sideExit(b, x, y)) break;
        }
        return y;
    }

    /** Could a guard step off this column sideways at row y? */
    private static boolean sideExit(BoardState b, int x, int y) {
        for (int d = -1; d <= 1; d += 2) {
            int nx = x + d;
            if (enter(b, nx, y) && (b.isLadder(nx, y) || b.isBar(nx, y) || floor(b, nx, y + 1))) return true;
        }
        return false;
    }

    /** Can the guard step into this cell, as far as it can tell? Holes look like solid brick. */
    private static boolean enter(BoardState b, int x, int y) {
        return b.canEnter(x, y) && !b.isHole(x, y);
    }

    /** Would the guard stand on this cell, as far as it can tell? Holes look like solid brick. */
    private static boolean floor(BoardState b, int x, int y) {
        return b.isFloor(x, y) || b.isHole(x, y);
    }

    private static int rate(int endRow, int ry, int column, int gx) {
        if (endRow == ry) return Math.abs(column - gx);
        if (endRow > ry) return BELOW + (endRow - ry);
        return ABOVE + (ry - endRow);
    }
}
