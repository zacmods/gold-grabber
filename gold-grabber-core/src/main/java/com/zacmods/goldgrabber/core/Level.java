package com.zacmods.goldgrabber.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * An immutable level layout, read from the classic text format:
 *
 * <pre>
 *   ' ' or '.'  empty        '#'  brick (diggable)   '@'  solid (not diggable)
 *   'H'         ladder       '-'  bar                'X'  trap brick (fall-through)
 *   'S'         hidden ladder (appears once all gold is collected)
 *   '$'         gold         '0'  guard start        '&amp;'  runner start (exactly one)
 * </pre>
 *
 * Lines starting with ';' are comments. Short lines are padded with empty space, so editors that
 * strip trailing spaces are fine. Row 0 is the top of the board; finishing means reaching row 0.
 */
public final class Level {
    public record Point(int x, int y) {}

    private final String name;
    private final int width;
    private final int height;
    private final Tile[][] tiles;      // [y][x]
    private final boolean[][] gold;    // [y][x]
    private final Point runnerStart;
    private final List<Point> guardStarts;

    private Level(String name, Tile[][] tiles, boolean[][] gold, Point runnerStart, List<Point> guardStarts) {
        this.name = name;
        this.height = tiles.length;
        this.width = tiles[0].length;
        this.tiles = tiles;
        this.gold = gold;
        this.runnerStart = runnerStart;
        this.guardStarts = List.copyOf(guardStarts);
    }

    public static Level load(Path file) throws IOException {
        String fileName = file.getFileName().toString();
        String name = fileName.endsWith(".txt") ? fileName.substring(0, fileName.length() - 4) : fileName;
        return parse(name, Files.readString(file, StandardCharsets.UTF_8));
    }

    public static Level parse(String name, String text) {
        List<String> rows = new ArrayList<>();
        for (String line : text.split("\n", -1)) {
            if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
            if (line.startsWith(";")) continue;
            rows.add(line);
        }
        while (!rows.isEmpty() && rows.get(rows.size() - 1).isBlank()) rows.remove(rows.size() - 1);
        if (rows.isEmpty()) throw new IllegalArgumentException(name + ": level is empty");

        int width = rows.stream().mapToInt(String::length).max().orElse(0);
        int height = rows.size();
        if (width == 0) throw new IllegalArgumentException(name + ": level is empty");

        Tile[][] tiles = new Tile[height][width];
        boolean[][] gold = new boolean[height][width];
        Point runner = null;
        List<Point> guards = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            String row = rows.get(y);
            for (int x = 0; x < width; x++) {
                char c = x < row.length() ? row.charAt(x) : ' ';
                Tile t = Tile.EMPTY;
                switch (c) {
                    case ' ', '.' -> { }
                    case '#' -> t = Tile.BRICK;
                    case '@' -> t = Tile.SOLID;
                    case 'H' -> t = Tile.LADDER;
                    case '-' -> t = Tile.BAR;
                    case 'X' -> t = Tile.TRAP;
                    case 'S' -> t = Tile.HIDDEN_LADDER;
                    case '$' -> gold[y][x] = true;
                    case '0' -> guards.add(new Point(x, y));
                    case '&' -> {
                        if (runner != null)
                            throw new IllegalArgumentException(name + ": more than one runner '&'");
                        runner = new Point(x, y);
                    }
                    default -> throw new IllegalArgumentException(
                            name + ": unknown character '" + c + "' at column " + x + ", row " + y);
                }
                tiles[y][x] = t;
            }
        }
        if (runner == null) throw new IllegalArgumentException(name + ": no runner '&'");
        return new Level(name, tiles, gold, runner, guards);
    }

    public String name() { return name; }
    public int width() { return width; }
    public int height() { return height; }
    public Tile tile(int x, int y) { return tiles[y][x]; }
    public boolean gold(int x, int y) { return gold[y][x]; }
    public Point runnerStart() { return runnerStart; }
    public List<Point> guardStarts() { return guardStarts; }
}
