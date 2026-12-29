package com.zacmods.goldgrabber.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The scene built behind a board, one kind per world (like the changing backgrounds of Lode Runner:
 * The Legend Returns): a slice of Minecraft cut out like a diorama. Each level gets its own variation
 * of its world's scene.
 *
 * <p>Coordinates: {@code x} is the board column (0 is the left edge, and the scene runs past both
 * sides), {@code y} is rows above the board's bottom row, and {@code z} is blocks behind the board's
 * plane (always {@link #NEAREST} or further, so the board stands clear of it).
 *
 * <p>Lighting does the rest: players have no night vision on a board. The board is lit by a layer of
 * invisible light blocks just in front of it ({@link #boardLights}); the scene gets only its own
 * lamps and a faint fill of invisible light, so it sits in shadow and the board stands out.
 *
 * <p>Nothing here looks like something you can play with: no ladders, chains across, cobblestone,
 * cobwebs, TNT, honey, gold, ice or portals.
 */
public final class Backdrop {
    /** Columns the scene reaches past each side of the board, at most. */
    public static final int SIDE = 28;
    /** Rows below the board's bottom row. */
    public static final int BELOW = 8;
    /** Rows above the board's top row. */
    public static final int ABOVE = 16;
    /** The back wall's z. */
    public static final int BACK = -20;
    /** The scene's nearest blocks' z: one empty layer behind the board. */
    public static final int NEAREST = -2;
    /** The floor's top layer (y). */
    static final int FLOOR = -3;
    /** Boards sit this far apart (Arena.SLOT_SPACING); neighbouring scenes must not touch. */
    static final int SLOT_SPACING = 96;

    public record Block(int x, int y, int z, Deco deco) {
    }

    /** The box a scene can fill: x, y and z ranges, inclusive. */
    public record Box(int x0, int x1, int y0, int y1, int z0, int z1) {
    }

    private Backdrop() {
    }

    public static Box bounds(int width, int height) {
        int side = Math.max(0, Math.min(SIDE, (SLOT_SPACING - width) / 2 - 4));
        return new Box(-side, width - 1 + side, -BELOW, height - 1 + ABOVE, BACK, NEAREST);
    }

    /** The scene for a board of this size. The same theme, size and seed always give the same scene. */
    public static List<Block> build(Theme theme, int width, int height, long seed) {
        Scene s = new Scene(width, height, seed);
        switch (theme) {
            case TOPSOIL -> outdoors(s, false);
            case MINESHAFT -> mineshaft(s);
            case STRONGHOLD -> stronghold(s);
            case ANCIENT_CITY -> ancientCity(s);
            case HIVE -> outdoors(s, true);
            case TRIAL_CHAMBERS -> trialChambers(s);
            case WOODLAND_MANSION -> mansion(s);
        }
        s.fill(switch (theme) {
            case TOPSOIL, HIVE -> Deco.LIGHT_6;          // moonlight
            case MINESHAFT -> Deco.LIGHT_3;
            case ANCIENT_CITY -> Deco.LIGHT_2;
            case STRONGHOLD, TRIAL_CHAMBERS, WOODLAND_MANSION -> Deco.LIGHT_4;
        });
        return s.blocks();
    }

    /**
     * The light that shows the board: invisible light blocks (level 15) in the layer just in front
     * of it, one cell past each edge. Same coordinates as the scene, at z = 1.
     */
    public static List<Block> boardLights(int width, int height) {
        List<Block> out = new ArrayList<>();
        for (int x = -1; x <= width; x++) {
            for (int y = -1; y <= height; y++) out.add(new Block(x, y, 1, Deco.LIGHT_15));
        }
        return out;
    }

    // ------------------------------------------------------------------ the scenes

    /** Grass hills rising to a ridge, trees and flowers; for the Hive, a flower meadow with bee nests. */
    private static void outdoors(Scene s, boolean meadow) {
        Wave hills = new Wave(s.rnd, 0.08, 0.19);
        Wave ridge = new Wave(s.rnd, 0.05, 0.13);
        int depth = NEAREST - BACK + 1;
        int[][] top = new int[s.x1 - s.x0 + 1][depth];
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = NEAREST; z >= BACK; z--) {
                double t = (NEAREST - z) / (double) (NEAREST - BACK);      // 0 at the front, 1 at the back
                double rise = meadow ? 0.45 * s.h + 3 : 0.7 * s.h + 5;
                int y = FLOOR + (int) Math.round(Math.pow(t, 1.8) * rise * (0.3 + 0.7 * hills.at(x + z * 1.1)));
                if (!meadow && z <= BACK + 1) y = Math.max(y, FLOOR + (int) Math.round(s.h * 0.6 + 14 * ridge.at(x)));
                top[x - s.x0][NEAREST - z] = Math.min(y, s.y1);
            }
        }
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = NEAREST; z >= BACK; z--) {
                int y = top[x - s.x0][NEAREST - z];
                // Only the skin of the ground: down to the lowest neighbour (closing the steps), and to
                // the bottom along the cut edges, so the slice shows its layers.
                boolean edge = z == NEAREST || x == s.x0 || x == s.x1;
                int low = y - 1;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0], nz = z + d[1];
                    if (nx < s.x0 || nx > s.x1 || nz > NEAREST || nz < BACK) continue;
                    low = Math.min(low, top[nx - s.x0][NEAREST - nz]);
                }
                int bottom = edge ? s.y0 : Math.max(s.y0, low);
                for (int yy = bottom; yy <= y; yy++) {
                    Deco d;
                    if (yy == y) d = !meadow && yy >= s.h + 6 ? Deco.SNOW_BLOCK : Deco.GRASS_BLOCK;
                    else if (yy >= y - 3) d = Deco.DIRT;
                    else d = s.chance(0.07) ? (s.chance(0.5) ? Deco.ANDESITE : Deco.GRANITE) : Deco.STONE;
                    s.put(x, yy, z, d);
                }
                if (!edge) s.put(x, s.y0, z, Deco.STONE);
            }
        }
        // Trees, back to front.
        int trees = Math.max(5, (s.x1 - s.x0) * (meadow ? 2 : 3) / 14);
        List<int[]> spots = new ArrayList<>();
        for (int i = 0; i < trees; i++) spots.add(new int[] {s.x0 + 2 + s.rnd.nextInt(s.x1 - s.x0 - 3), -6 - s.rnd.nextInt(12)});
        spots.sort((p, q) -> Integer.compare(p[1], q[1]));
        for (int[] spot : spots) {
            int x = spot[0], z = spot[1];
            int ground = top[x - s.x0][NEAREST - z];
            if (ground >= s.y1 - 9 || ground >= s.h + 5) continue;
            boolean birch = meadow ? s.chance(0.6) : s.chance(0.25);
            int trunk = 4 + s.rnd.nextInt(3);
            Deco log = birch ? Deco.BIRCH_LOG : Deco.OAK_LOG;
            Deco leaves = birch ? Deco.BIRCH_LEAVES : Deco.OAK_LEAVES;
            for (int k = 1; k <= trunk; k++) s.put(x, ground + k, z, log);
            int crown = ground + trunk;
            for (int dy = -2; dy <= 1; dy++) {
                int r = dy <= -1 ? 2 : 1;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        boolean corner = Math.abs(dx) == r && Math.abs(dz) == r;
                        if (corner && (r == 1 || s.chance(0.6))) continue;
                        if (dx == 0 && dz == 0 && dy < 1) continue;
                        s.put(x + dx, crown + dy + 1, z + dz, leaves);
                    }
                }
            }
            if (meadow && s.chance(0.7)) s.put(x, crown - 2, z + 1, Deco.BEE_NEST);
        }
        Deco[] flowers = meadow
                ? new Deco[] {Deco.POPPY, Deco.DANDELION, Deco.ALLIUM, Deco.CORNFLOWER, Deco.OXEYE_DAISY, Deco.AZURE_BLUET,
                        Deco.PINK_PETALS, Deco.SHORT_GRASS}
                : new Deco[] {Deco.SHORT_GRASS, Deco.SHORT_GRASS, Deco.SHORT_GRASS, Deco.FERN, Deco.POPPY, Deco.DANDELION};
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = NEAREST; z >= BACK; z--) {
                int y = top[x - s.x0][NEAREST - z] + 1;
                if (y > s.y1 || s.at(x, y - 1, z) != Deco.GRASS_BLOCK || s.at(x, y, z) != null) continue;
                if (s.chance(meadow ? 0.45 : 0.16)) s.put(x, y, z, flowers[s.rnd.nextInt(flowers.length)]);
            }
        }
    }

    /** Deep in a mine: a dark deepslate face with ore, and timbered tunnels with rails running off into it. */
    private static void mineshaft(Scene s) {
        Blobs rock = new Blobs(s.rnd, 0.15);
        Wave seam = new Wave(s.rnd, 0.07, 0.17);
        for (int x = s.x0; x <= s.x1; x++) {
            int deep = s.h + 3 + (int) Math.round(seam.at(x) * 6);     // deepslate below, stone above
            for (int y = s.y0; y <= s.y1; y++) {
                boolean slate = y < deep;
                double r = rock.at(x, y);
                Deco d = slate ? (r > 0.8 ? Deco.TUFF : Deco.DEEPSLATE) : (r > 0.8 ? Deco.DIORITE : r < 0.15 ? Deco.GRANITE : Deco.STONE);
                if (s.chance(0.02)) {
                    double o = s.rnd.nextDouble();
                    d = slate ? (o < 0.45 ? Deco.DEEPSLATE_COAL_ORE : o < 0.75 ? Deco.DEEPSLATE_IRON_ORE
                            : o < 0.9 ? Deco.DEEPSLATE_COPPER_ORE : o < 0.96 ? Deco.DEEPSLATE_LAPIS_ORE : Deco.DEEPSLATE_DIAMOND_ORE)
                            : (o < 0.6 ? Deco.COAL_ORE : o < 0.85 ? Deco.IRON_ORE : Deco.COPPER_ORE);
                }
                s.put(x, y, BACK, d);
            }
        }
        s.floor(x -> s.chance(0.25) ? Deco.TUFF : Deco.DEEPSLATE);
        // Tunnels running from the face towards you: rails between timber frames.
        int tunnels = Math.max(2, (s.x1 - s.x0) / 18);
        int span = (s.x1 - s.x0) / tunnels;
        for (int i = 0; i < tunnels; i++) {
            int x = s.x0 + i * span + 3 + s.rnd.nextInt(Math.max(1, span - 6));
            int start = BACK + 1 + s.rnd.nextInt(3);
            for (int z = start; z <= -6; z++) {
                s.put(x, FLOOR + 1, z, Deco.RAIL);
                if ((z - start) % 4 == 0) {
                    for (int k = 1; k <= 3; k++) {
                        s.put(x - 2, FLOOR + k, z, Deco.OAK_FENCE);
                        s.put(x + 2, FLOOR + k, z, Deco.OAK_FENCE);
                    }
                    for (int dx = -2; dx <= 2; dx++) s.put(x + dx, FLOOR + 4, z, Deco.OAK_PLANKS);
                    if (s.chance(0.4)) s.put(x, FLOOR + 3, z, Deco.LANTERN_HANGING);
                }
            }
        }
    }

    /** A stronghold library: bookcases two storeys high, an oak gallery, chandeliers, an end portal frame. */
    private static void stronghold(Scene s) {
        int phase = s.rnd.nextInt(6);
        int gallery = FLOOR + 9 + s.rnd.nextInt(3);
        for (int x = s.x0; x <= s.x1; x++) {
            boolean post = Math.floorMod(x + phase, 6) == 0;
            for (int y = s.y0; y <= s.y1; y++) {
                int up = y - FLOOR;
                Deco d;
                if (up <= 1) d = s.chance(0.3) ? Deco.MOSSY_STONE_BRICKS : Deco.STONE_BRICKS;
                else if (post) d = Deco.OAK_PLANKS;
                else if (y == gallery || y == s.y1 - 1) d = Deco.OAK_PLANKS;
                else d = Deco.BOOKSHELF;
                s.put(x, y, BACK, d);
                if (post && up > 1) s.put(x, y, BACK + 1, Deco.OAK_LOG);
            }
            // The gallery: a walkway three deep with a railing.
            for (int z = BACK + 1; z <= BACK + 3; z++) s.put(x, gallery, z, Deco.OAK_PLANKS);
            s.put(x, gallery + 1, BACK + 3, Deco.OAK_FENCE);
        }
        s.floor(x -> s.chance(0.25) ? Deco.MOSSY_STONE_BRICKS : s.chance(0.2) ? Deco.CRACKED_STONE_BRICKS : Deco.STONE_BRICKS);
        for (int x = s.x0 + 2 + s.rnd.nextInt(8); x <= s.x1; x += 10) {
            int z = -9 - s.rnd.nextInt(6);
            for (int k = 1; k <= 3; k++) s.put(x, s.y1 - k, z, Deco.IRON_CHAIN);
            s.put(x, s.y1 - 4, z, Deco.LANTERN_HANGING);
        }
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = BACK; z <= NEAREST; z++) s.put(x, s.y1, z, Math.floorMod(x + phase, 6) == 0 ? Deco.OAK_LOG_X : Deco.OAK_PLANKS);
        }
        int cx = s.w / 2, cz = -9;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if ((Math.abs(dx) == 2) != (Math.abs(dz) == 2)) s.put(cx + dx, FLOOR + 1, cz + dz, Deco.END_PORTAL_FRAME);
            }
        }
    }

    /** The deep dark: a reinforced deepslate gateway, broken walls and pillars in the void, sculk underfoot. */
    private static void ancientCity(Scene s) {
        Wave rim = new Wave(s.rnd, 0.13, 0.31);
        Blobs sculk = new Blobs(s.rnd, 0.22);
        String[] gate = {
                "RR...................RR",
                ".RR.................RR.",
                "..RRRRRRRRRRRRRRRRRRR..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..R.................R..",
                "..RR...............RR..",
                ".RRRRRRRRRRRRRRRRRRRRR.",
        };
        int gw = gate[0].length();
        int gx = s.w / 2 - gw / 2;
        // Low broken walls far out to the sides, never behind the board.
        for (int x = s.x0; x <= s.x1; x++) {
            if (x >= -3 && x <= s.w + 2) continue;
            int wallTop = FLOOR + 2 + (int) Math.round(rim.at(x) * 7);
            for (int y = FLOOR + 1; y <= wallTop; y++) {
                if (sculk.at(x * 1.4, y * 1.1) < 0.15) continue;        // holes
                Deco d = sculk.at(x, y) > 0.78 ? Deco.SCULK : Math.floorMod(y - FLOOR, 4) == 0 ? Deco.POLISHED_DEEPSLATE
                        : Math.floorMod(x * 7 + y * 3, 11) == 0 ? Deco.CRACKED_DEEPSLATE_BRICKS : Deco.DEEPSLATE_TILES;
                s.put(x, y, BACK, d);
            }
        }
        for (int row = 0; row < gate.length; row++) {
            int y = FLOOR + gate.length - row;
            for (int col = 0; col < gw; col++) {
                if (gate[row].charAt(col) == 'R') s.put(gx + col, y, BACK + 1, Deco.REINFORCED_DEEPSLATE);
            }
        }
        s.floor(x -> Deco.DEEPSLATE_TILES);
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = BACK; z <= NEAREST; z++) {
                if (sculk.at(x, z * 1.7 + 40) > 0.6) s.put(x, FLOOR, z, Deco.SCULK);
            }
        }
        int phase = s.rnd.nextInt(9);
        for (int x = s.x0 + 2 + phase; x <= s.x1 - 1; x += 9) {
            int z = -8 - s.rnd.nextInt(8);
            int tall = 4 + s.rnd.nextInt(7);
            for (int k = 1; k <= tall; k++) s.put(x, FLOOR + k, z, k == tall ? Deco.CHISELED_DEEPSLATE : Deco.POLISHED_DEEPSLATE);
            s.put(x, FLOOR + tall + 1, z, Deco.SOUL_LANTERN);
        }
    }

    /** Trial chambers: panels of copper in every stage of weathering, framed in tuff, lit by copper bulbs. */
    private static void trialChambers(Scene s) {
        Deco[] copper = {Deco.CUT_COPPER, Deco.CUT_COPPER, Deco.EXPOSED_CUT_COPPER, Deco.WEATHERED_CUT_COPPER};
        int px = s.rnd.nextInt(8), py = s.rnd.nextInt(7);
        Map<Long, Deco> panel = new java.util.HashMap<>();
        for (int x = s.x0; x <= s.x1; x++) {
            int col = Math.floorMod(x + px, 8);
            for (int y = s.y0; y <= s.y1; y++) {
                int row = Math.floorMod(y + py, 7);
                long id = ((long) Math.floorDiv(x + px, 8) << 20) ^ Math.floorDiv(y + py, 7);
                Deco fill = panel.computeIfAbsent(id, k -> copper[s.rnd.nextInt(copper.length)]);
                Deco d;
                if (col == 0 || row == 0) d = (col == 0 && row == 0) ? Deco.CHISELED_TUFF : Deco.OXIDIZED_CUT_COPPER;
                else if (col == 4 && row == 3 && Math.floorMod(id, 3) == 0) d = Deco.COPPER_BULB_LIT;   // a lamp in one panel of three
                else if (col >= 3 && col <= 5 && row >= 2 && row <= 4) d = fill == Deco.WEATHERED_CUT_COPPER ? Deco.OXIDIZED_COPPER_GRATE : Deco.COPPER_GRATE;
                else d = fill;
                s.put(x, y, BACK, d);
            }
        }
        s.floor(x -> Deco.POLISHED_TUFF);
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = BACK; z <= NEAREST; z++) {
                if (Math.floorMod(x + z, 2) == 0) s.put(x, FLOOR, z, Deco.CHISELED_TUFF_BRICKS);
                s.put(x, s.y1, z, Math.floorMod(x + px, 16) == 4 && Math.floorMod(z, 6) == 0 ? Deco.COPPER_BULB_LIT
                        : Math.floorMod(x + z, 3) == 0 ? Deco.WEATHERED_CUT_COPPER : Deco.POLISHED_TUFF);
            }
        }
        for (int x = s.x0 + 5 + s.rnd.nextInt(8); x <= s.x1; x += 16) {
            int z = -10 - s.rnd.nextInt(5);
            for (int y = FLOOR + 1; y < s.y1; y++) s.put(x, y, z, Math.floorMod(y - FLOOR, 6) == 0 ? Deco.CHISELED_TUFF : Deco.POLISHED_TUFF);
        }
    }

    /** A woodland mansion hall: birch panelling between dark oak posts, tall windows, bookcases, chandeliers. */
    private static void mansion(Scene s) {
        int phase = s.rnd.nextInt(6);
        for (int x = s.x0; x <= s.x1; x++) {
            int bay = Math.floorDiv(x + phase, 6);
            int inBay = Math.floorMod(x + phase, 6);
            boolean books = Math.floorMod(bay, 3) == 2;
            for (int y = s.y0; y <= s.y1; y++) {
                int up = y - FLOOR;
                if (inBay == 0) {
                    s.put(x, y, BACK + 1, Deco.DARK_OAK_LOG);
                    s.put(x, y, BACK, Deco.DARK_OAK_PLANKS);
                    continue;
                }
                int storey = Math.floorMod(up, 10);
                Deco d = up <= 1 ? Deco.DARK_OAK_PLANKS : Deco.BIRCH_PLANKS;
                if (books && up > 1 && storey >= 2 && storey <= 8) d = Deco.BOOKSHELF;
                if (!books && inBay >= 2 && inBay <= 4 && storey >= 3 && storey <= 8 && up > 1) d = Deco.GLASS;
                s.put(x, y, BACK, d);
            }
        }
        s.floor(x -> Math.floorMod(x + phase, 6) == 0 ? Deco.BIRCH_PLANKS : Deco.DARK_OAK_PLANKS);
        for (int x = s.x0; x <= s.x1; x++) {
            for (int z = BACK; z <= NEAREST; z++) s.put(x, s.y1, z, Math.floorMod(x + phase, 6) == 0 ? Deco.DARK_OAK_LOG_X : Deco.DARK_OAK_PLANKS);
        }
        for (int x = s.x0 + 3 + phase; x <= s.x1; x += 9) {
            int z = -8 - s.rnd.nextInt(6);
            for (int k = 1; k <= 3; k++) s.put(x, s.y1 - k, z, Deco.IRON_CHAIN);
            s.put(x, s.y1 - 4, z, Deco.LANTERN_HANGING);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** The blocks of one scene, by position. */
    private static final class Scene {
        final int w, h, x0, x1, y0, y1;
        final Random rnd;
        private final Map<Long, Deco> cells = new LinkedHashMap<>();

        Scene(int w, int h, long seed) {
            this.w = w;
            this.h = h;
            Box b = bounds(w, h);
            x0 = b.x0();
            x1 = b.x1();
            y0 = b.y0();
            y1 = b.y1();
            rnd = new Random(seed);
        }

        boolean chance(double p) {
            return rnd.nextDouble() < p;
        }

        private static long key(int x, int y, int z) {
            return ((long) (x + 1024) << 32) | ((long) (y + 1024) << 12) | (z + 1024);
        }

        void put(int x, int y, int z, Deco d) {
            if (x < x0 || x > x1 || y < y0 || y > y1 || z < BACK || z > NEAREST) return;
            long k = key(x, y, z);
            cells.put(k, d);
        }

        void putIfEmpty(int x, int y, int z, Deco d) {
            if (at(x, y, z) == null) put(x, y, z, d);
        }

        void remove(int x, int y, int z) {
            cells.remove(key(x, y, z));
        }

        Deco at(int x, int y, int z) {
            return cells.get(key(x, y, z));
        }

        /** The floor: one layer at {@link #FLOOR}, from the back wall to the front. */
        void floor(java.util.function.IntFunction<Deco> pick) {
            for (int x = x0; x <= x1; x++) {
                for (int z = BACK; z <= NEAREST; z++) put(x, FLOOR, z, pick.apply(x));
            }
        }

        /** A faint, even fill of invisible light through the scene's open air. */
        void fill(Deco light) {
            for (int x = x0 + 2; x <= x1; x += 4) {
                for (int y = y0 + 2; y <= y1; y += 4) {
                    for (int z = -14; z <= -8; z += 6) putIfEmpty(x, y, z, light);
                }
            }
        }

        List<Block> blocks() {
            List<Block> out = new ArrayList<>();
            for (Map.Entry<Long, Deco> e : cells.entrySet()) {
                long k = e.getKey();
                Deco d = e.getValue();
                int x = (int) (k >>> 32) - 1024;
                int y = (int) ((k >>> 12) & 0xFFFFF) - 1024;
                int z = (int) (k & 0xFFF) - 1024;
                out.add(new Block(x, y, z, d));
            }
            return out;
        }
    }

    /** A smooth wiggle between 0 and 1 along one axis. */
    private static final class Wave {
        private final double f1, f2, p1, p2, p3;

        Wave(Random rnd, double f1, double f2) {
            this.f1 = f1;
            this.f2 = f2;
            p1 = rnd.nextDouble() * 100;
            p2 = rnd.nextDouble() * 100;
            p3 = rnd.nextDouble() * 100;
        }

        double at(double x) {
            double v = 0.55 * Math.sin(x * f1 + p1) + 0.3 * Math.sin(x * f2 + p2) + 0.15 * Math.sin(x * 0.53 + p3);
            return (v + 1) / 2;
        }
    }

    /** Smooth patches between 0 and 1 over a plane. */
    private static final class Blobs {
        private final double f, a, b, c, d;

        Blobs(Random rnd, double f) {
            this.f = f;
            a = rnd.nextDouble() * 100;
            b = rnd.nextDouble() * 100;
            c = rnd.nextDouble() * 100;
            d = rnd.nextDouble() * 100;
        }

        double at(double x, double y) {
            double v = Math.sin(x * f + a) * Math.cos(y * f * 1.3 + b)
                    + 0.5 * Math.sin((x + y) * f * 1.9 + c) + 0.35 * Math.cos((x - y) * f * 2.7 + d);
            return Math.min(1, Math.max(0, (v / 1.85 + 1) / 2));
        }
    }
}
