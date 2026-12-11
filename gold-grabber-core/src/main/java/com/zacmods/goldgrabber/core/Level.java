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
 *   '%'         a guard standing on gold (he picks it up straight away)
 *   'P' pickaxe   'T' TNT   'C' cobblestone   'W' cobweb   'B' big TNT   'G' slowness potion
 *   '1'..'9'    portals: each digit twice, a linked pair
 * </pre>
 *
 * Lines starting with ';' are comments, except {@code ; key: value} settings: {@code title},
 * {@code hint} (shown for the first few seconds of the level) and {@code needs-guards}. Short lines are padded with
 * empty space, so editors that strip trailing spaces are fine. Row 0 is the top of the board;
 * finishing means reaching row 0.
 */
public final class Level {
    public record Point(int x, int y) {}

    private final String name;
    private final String title;
    private final String hint;
    private final java.util.Map<String, String> meta;
    private final int width;
    private final int height;
    private final Tile[][] tiles;      // [y][x]
    private final boolean[][] gold;    // [y][x]
    private final Item[][] items;      // [y][x]
    private final boolean hasItems;
    private final int[][] portals;     // [y][x]: 0 = none, else the pair's digit 1..9
    private final boolean hasPortals;
    private final boolean[][] honey;   // [y][x]: honey already on the ground
    private final Point runnerStart;
    private final List<Point> guardStarts;

    private Level(String name, java.util.Map<String, String> meta, Tile[][] tiles, boolean[][] gold, Item[][] items,
            int[][] portals, boolean[][] honey, Point runnerStart, List<Point> guardStarts) {
        this.honey = honey;
        this.name = name;
        this.meta = java.util.Map.copyOf(meta);
        this.title = meta.getOrDefault("title", name);
        this.hint = meta.getOrDefault("hint", "");
        this.height = tiles.length;
        this.width = tiles[0].length;
        this.tiles = tiles;
        this.gold = gold;
        this.items = items;
        boolean any = false;
        for (Item[] row : items) for (Item i : row) any |= i != null;
        this.hasItems = any;
        this.portals = portals;
        boolean anyPortal = false;
        for (int[] row : portals) for (int p : row) anyPortal |= p != 0;
        this.hasPortals = anyPortal;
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
        java.util.Map<String, String> meta = new java.util.HashMap<>();
        for (String line : text.split("\n", -1)) {
            if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
            if (line.startsWith(";")) {
                // "; key: value" lines are level settings (title, hint, needs-guards); others are comments.
                String c = line.substring(1).trim();
                int colon = c.indexOf(':');
                if (colon > 0 && c.substring(0, colon).matches("[a-zA-Z-]+")) {
                    meta.put(c.substring(0, colon).trim().toLowerCase(java.util.Locale.ROOT), c.substring(colon + 1).trim());
                }
                continue;
            }
            rows.add(line);
        }
        while (!rows.isEmpty() && rows.get(rows.size() - 1).isBlank()) rows.remove(rows.size() - 1);
        if (rows.isEmpty()) throw new IllegalArgumentException(name + ": level is empty");

        int width = rows.stream().mapToInt(String::length).max().orElse(0);
        int height = rows.size();
        if (width == 0) throw new IllegalArgumentException(name + ": level is empty");

        Tile[][] tiles = new Tile[height][width];
        boolean[][] gold = new boolean[height][width];
        Item[][] items = new Item[height][width];
        boolean[][] honey = new boolean[height][width];
        int[][] portals = new int[height][width];
        int[] portalCount = new int[10];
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
                    case '%' -> {                       // a guard standing on gold: he takes it at once
                        guards.add(new Point(x, y));
                        gold[y][x] = true;
                    }
                    case '&' -> {
                        if (runner != null)
                            throw new IllegalArgumentException(name + ": more than one runner '&'");
                        runner = new Point(x, y);
                    }
                    case 'P', 'T', 'C', 'W', 'B', 'G', 'Y' -> items[y][x] = Item.bySymbol(c);
                    case '~' -> honey[y][x] = true;
                    case '1', '2', '3', '4', '5', '6', '7', '8', '9' -> {
                        portals[y][x] = c - '0';
                        portalCount[c - '0']++;
                    }
                    default -> throw new IllegalArgumentException(
                            name + ": unknown character '" + c + "' at column " + x + ", row " + y);
                }
                tiles[y][x] = t;
            }
        }
        if (runner == null) throw new IllegalArgumentException(name + ": no runner '&'");
        for (int p = 1; p <= 9; p++) {
            if (portalCount[p] != 0 && portalCount[p] != 2) {
                throw new IllegalArgumentException(name + ": portal " + p + " appears " + portalCount[p]
                        + " times; portals come in pairs");
            }
        }
        return new Level(name, meta, tiles, gold, items, portals, honey, runner, guards);
    }

    public String name() { return name; }
    /** The name shown to players ({@code ; title:}), or the file name if there's none. */
    public String title() { return title; }
    /** One line shown at the start of the level ({@code ; hint:}); empty if there's none. */
    public String hint() { return hint; }
    /** Any {@code ; key: value} setting from the file, or null. */
    public String meta(String key) { return meta.get(key); }
    /**
     * {@code ; needs-guards: yes}: the level can't be finished without the guards' help (say, a
     * guard has to fill a gap), so {@link LevelCheck}, which ignores guards, would call it
     * impossible. Such a level must instead be proven by a scripted solution.
     */
    public boolean needsGuards() { return "yes".equalsIgnoreCase(meta.get("needs-guards")); }
    public int width() { return width; }
    public int height() { return height; }
    public Tile tile(int x, int y) { return tiles[y][x]; }
    public boolean gold(int x, int y) { return gold[y][x]; }
    /** The item lying at (x, y) at the start, or null. */
    public Item item(int x, int y) { return items[y][x]; }
    /** Any items on this board? Such levels are proven by scripted solutions, not {@link LevelCheck}. */
    public boolean hasItems() { return hasItems; }
    /** The portal pair at (x, y): its digit 1..9, or 0 for none. */
    public int portal(int x, int y) { return portals[y][x]; }
    public boolean hasPortals() { return hasPortals; }
    /** Is there honey on the ground at (x, y) at the start ({@code ~})? */
    public boolean honey(int x, int y) { return honey[y][x]; }
    public Point runnerStart() { return runnerStart; }
    public List<Point> guardStarts() { return guardStarts; }
}
