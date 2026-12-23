package com.zacmods.goldgrabber.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Can a level be finished? Ignoring guards, it checks that the runner can reach every piece of
 * gold, and from each one, once the escape ladders appear, the top row.
 *
 * <p>It moves tile by tile with the real rules: run, climb, hang on bars, drop, fall, dig one brick
 * at a time (dig beside, then drop into the hole), and the trench dig through several layers. It's a little generous (it doesn't
 * count how long a hole stays open), so it catches levels that are impossible, like a trap brick
 * on the only path, rather than proving a level is fun.
 */
public final class LevelCheck {
    private LevelCheck() {
    }

    /** Problems found, in plain words; empty if the level can be finished. */
    public static List<String> problems(Level level) {
        List<String> out = new ArrayList<>();
        Level.Point start = level.runnerStart();
        boolean[][] before = reach(level, start.x(), start.y(), false);
        boolean anyGold = false;
        for (int y = 0; y < level.height(); y++) {
            for (int x = 0; x < level.width(); x++) {
                if (!level.gold(x, y)) continue;
                anyGold = true;
                if (!before[y][x]) {
                    out.add("gold at column " + (x + 1) + ", row " + (y + 1) + " can't be reached");
                } else if (!reachesTop(reach(level, x, y, true))) {
                    out.add("after the gold at column " + (x + 1) + ", row " + (y + 1) + " there's no way to the top");
                }
            }
        }
        if (!anyGold && !reachesTop(reach(level, start.x(), start.y(), true))) {
            out.add("there's no way to the top");
        }
        return out;
    }

    private static boolean reachesTop(boolean[][] seen) {
        for (boolean b : seen[0]) {
            if (b) return true;
        }
        return false;
    }

    /** Every cell the runner can be in, starting from (sx, sy). */
    static boolean[][] reach(Level lv, int sx, int sy, boolean laddersOut) {
        int w = lv.width(), h = lv.height();
        boolean[][] seen = new boolean[h][w];
        Deque<int[]> todo = new ArrayDeque<>();
        visit(seen, todo, sx, sy);
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            int x = c[0], y = c[1];
            if (!standable(lv, x, y, laddersOut)) {
                if (enterable(lv, x, y + 1)) visit(seen, todo, x, y + 1);   // falling: nothing else
                continue;
            }
            for (int d = -1; d <= 1; d += 2) {
                if (enterable(lv, x + d, y)) visit(seen, todo, x + d, y);
                // Dig beside-and-below, step over, drop into the hole.
                if (tile(lv, x + d, y + 1) == Tile.BRICK && openAir(lv, x + d, y, laddersOut)) {
                    visit(seen, todo, x + d, y + 1);
                }
                // Trench dig, n layers deep: a trench n wide along the floor, then from inside it one
                // fewer each layer down, so the holes make a triangle. The double dig is n = 2.
                for (int n = 2; n <= 6; n++) {
                    if (!trenchTop(lv, x, y, d, n, laddersOut)) break;
                    for (int near = 0; near <= 1; near++) {
                        boolean ok = true;
                        for (int k = 2; k <= n && ok; k++) {
                            for (int i = 1; i <= n - k + 1 && ok; i++) {
                                int col = near == 1 ? x + i * d : x + (i + k - 1) * d;
                                ok = tile(lv, col, y + k) == Tile.BRICK;
                            }
                        }
                        if (ok) visit(seen, todo, near == 1 ? x + d : x + n * d, y + n);
                    }
                }
            }
            if (ladder(lv, x, y, laddersOut) && enterable(lv, x, y - 1)) visit(seen, todo, x, y - 1);
            if (enterable(lv, x, y + 1)
                    && (ladder(lv, x, y, laddersOut) || ladder(lv, x, y + 1, laddersOut) || tile(lv, x, y) == Tile.BAR)) {
                visit(seen, todo, x, y + 1);
            }
            // Standing in a dug hole: the brick around it is still solid, so only the moves above apply.
        }
        return seen;
    }

    /** n bricks in a row beside (x, y) in direction d, with open air above them to walk over. */
    private static boolean trenchTop(Level lv, int x, int y, int d, int n, boolean laddersOut) {
        for (int i = 1; i <= n; i++) {
            if (tile(lv, x + i * d, y + 1) != Tile.BRICK || !openAir(lv, x + i * d, y, laddersOut)) return false;
        }
        return true;
    }

    private static void visit(boolean[][] seen, Deque<int[]> todo, int x, int y) {
        if (y < 0 || y >= seen.length || x < 0 || x >= seen[0].length || seen[y][x]) return;
        seen[y][x] = true;
        todo.add(new int[]{x, y});
    }

    private static Tile tile(Level lv, int x, int y) {
        if (x < 0 || y < 0 || x >= lv.width() || y >= lv.height()) return Tile.SOLID;
        return lv.tile(x, y);
    }

    private static boolean enterable(Level lv, int x, int y) {
        Tile t = tile(lv, x, y);
        return t != Tile.SOLID && t != Tile.BRICK;
    }

    private static boolean ladder(Level lv, int x, int y, boolean laddersOut) {
        Tile t = tile(lv, x, y);
        return t == Tile.LADDER || (laddersOut && t == Tile.HIDDEN_LADDER);
    }

    private static boolean openAir(Level lv, int x, int y, boolean laddersOut) {
        Tile t = tile(lv, x, y);
        return t == Tile.EMPTY || (!laddersOut && t == Tile.HIDDEN_LADDER);
    }

    private static boolean standable(Level lv, int x, int y, boolean laddersOut) {
        if (ladder(lv, x, y, laddersOut) || tile(lv, x, y) == Tile.BAR) return true;
        if (y + 1 >= lv.height()) return true;
        Tile below = tile(lv, x, y + 1);
        return below == Tile.BRICK || below == Tile.SOLID || ladder(lv, x, y + 1, laddersOut);
    }
}
