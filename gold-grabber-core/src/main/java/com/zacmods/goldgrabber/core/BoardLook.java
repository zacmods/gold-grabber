package com.zacmods.goldgrabber.core;

/**
 * Which blocks of a board are drawn. Deep inside a mass of stone nothing can ever happen, so those
 * cells are left out and the backdrop shows through. Every cell next to somewhere you can be (even
 * corner to corner) stays, so each open space keeps a wall at least one block thick, and so does the
 * board's outside edge.
 */
public final class BoardLook {
    private BoardLook() {
    }

    /** True if the cell is drawn as nothing: stone with stone on all eight sides. */
    public static boolean hollow(BoardState s, int x, int y) {
        if (!closed(s, x, y)) return false;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && !closed(s, x + dx, y + dy)) return false;
            }
        }
        return true;
    }

    /** All the hollow cells, as {@code [y][x]}. */
    public static boolean[][] hollow(BoardState s) {
        boolean[][] out = new boolean[s.height()][s.width()];
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) out[y][x] = hollow(s, x, y);
        }
        return out;
    }

    /**
     * Where the way out is, as {@code {x, y}} cells: the top of every climb that uses the escape
     * ladder (it may join an ordinary ladder on the way up). On today's boards that is the top row,
     * but it needn't be.
     */
    public static java.util.List<int[]> exits(BoardState s) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (int y = 0; y < s.height(); y++) {
            for (int x = 0; x < s.width(); x++) {
                if (s.tileAt(x, y) != Tile.HIDDEN_LADDER) continue;
                int top = y;
                while (top > 0 && (s.tileAt(x, top - 1) == Tile.HIDDEN_LADDER || s.tileAt(x, top - 1) == Tile.LADDER)) top--;
                if (seen.add(((long) x << 32) | top)) out.add(new int[] {x, top});
            }
        }
        return out;
    }

    /**
     * Plain stone that is still there: not a dropped rock, not dug or blasted, nothing in it. Outside
     * the board counts as open, which keeps the board's edge.
     */
    private static boolean closed(BoardState s, int x, int y) {
        if (!s.inBounds(x, y)) return false;
        return s.tileAt(x, y) == Tile.SOLID && !s.isRock(x, y) && s.holeAt(x, y) == null
                && s.portalAt(x, y) == 0 && s.itemAt(x, y) == null && !s.hasGold(x, y);
    }
}
