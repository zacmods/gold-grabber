package com.zacmods.goldgrabber.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The levels that ship with the game, in play order. They live in
 * {@code src/main/resources/goldgrabber/levels/}; add a file there and its name here.
 */
public final class BuiltInLevels {
    public static final List<String> NAMES = List.of(
            // World 1: the classic game, one idea at a time
            "w1-01-run-and-climb",
            "w1-02-hand-over-hand",
            "w1-03-dig-down",
            "w1-04-first-guard",
            "w1-05-stepping-stone",
            "w1-06-two-sides",
            "w1-07-double-dig",
            "w1-08-hidden-door",
            "w1-09-bury-him",
            "w1-10-bait",
            "w1-11-gold-thief",
            "w1-12-chain-dig",
            "w1-13-the-gauntlet",
            "w1-14-one-way-down",
            "w1-15-switchback",
            "w1-16-rope-bridge",
            "w1-17-dig-site",
            "w1-18-crossfire",
            // World 2: the mineshaft. Pickaxes, TNT and cobblestone, one at a time
            "w2-01-pickaxe",
            "w2-02-pick-your-spot",
            "w2-03-fire-in-the-hole",
            "w2-04-mind-the-gap",
            "w2-05-look-out-below",
            "w2-06-hold-the-door",
            "w2-07-stone-trap",
            "w2-08-bomb-the-hole",
            "w2-09-toolbox",
            "w2-10-mother-lode",
            "w2-11-quarry",
            "w2-12-demolition",
            "w2-13-rockslide",
            "w2-14-powder-keg",
            "w2-15-deep-mine",
            // World 3: the stronghold. Portals and cobwebs
            "w3-01-portals",
            "w3-02-cobweb",
            "w3-03-send-him-away",
            "w3-04-hall-of-mirrors",
            "w3-05-web-weaver",
            "w3-06-revolving-door",
            "w3-07-ambush",
            "w3-08-crossed-wires",
            "w3-09-guard-duty",
            "w3-10-the-stronghold",
            // World 4: the ancient city. Big TNT and the splash potion of slowness
            "w4-01-big-tnt",
            "w4-02-slowness",
            "w4-03-two-vaults",
            "w4-04-frozen-bridge",
            "w4-05-cold-storage",
            "w4-06-shockwave",
            "w4-07-the-ancient-city",
            // World 5: the hive. Honey
            "w5-01-honey",
            "w5-02-pour-it-in",
            "w5-03-wading",
            "w5-04-bee-line",
            "w5-05-slow-lane",
            "w5-06-the-hive",
            // World 6: the trial chambers. Nothing new: the old tools, and the guards, used together
            "w6-01-head-count",
            "w6-02-pile-up",
            "w6-03-after-you",
            "w6-04-special-delivery",
            "w6-05-catch",
            "w6-06-second-life",
            "w6-07-bombing-run",
            "w6-08-musical-chairs",
            "w6-09-express-delivery",
            "w6-10-the-trial-chambers",
            // World 7: the woodland mansion. Secret ways out: the hidden exit ladder as part of the puzzle
            "w7-01-excuse-me",
            "w7-02-mind-the-bridge",
            "w7-03-sinking",
            "w7-04-leap-of-faith",
            "w7-05-the-last-ladder",
            "w7-06-the-woodland-mansion");

    /** A world: its number, its name, and where its levels sit in {@link #NAMES}. */
    public record World(int number, String title, int first, int count) {
        public List<String> names() {
            return NAMES.subList(first, first + count);
        }
    }

    private static final List<String> WORLD_TITLES = List.of("Topsoil", "The Mineshaft", "The Stronghold", "The Ancient City", "The Hive",
            "The Trial Chambers",
            "The Woodland Mansion");

    /** The worlds, in order. A level's world is the number after the "w" in its name. */
    public static List<World> worlds() {
        List<World> out = new ArrayList<>();
        int start = 0;
        for (int i = 1; i <= NAMES.size(); i++) {
            if (i == NAMES.size() || worldOf(NAMES.get(i)) != worldOf(NAMES.get(start))) {
                int n = worldOf(NAMES.get(start));
                String title = n - 1 < WORLD_TITLES.size() ? WORLD_TITLES.get(n - 1) : "World " + n;
                out.add(new World(n, title, start, i - start));
                start = i;
            }
        }
        return out;
    }

    private static int worldOf(String name) {
        int dash = name.indexOf('-');
        return Integer.parseInt(name.substring(1, dash));
    }

    private static List<Level> cache;

    private BuiltInLevels() {
    }

    /** All built-in levels, parsed once. */
    public static synchronized List<Level> all() {
        if (cache == null) {
            List<Level> out = new ArrayList<>();
            for (String name : NAMES) out.add(load(name));
            cache = List.copyOf(out);
        }
        return cache;
    }

    /**
     * Can level {@code index} be played, given the names of the levels already cleared? The first
     * level always can; after that, a level opens once the one before it is cleared (and a cleared
     * level stays open).
     */
    public static boolean unlocked(int index, java.util.Collection<String> cleared) {
        if (index <= 0) return true;
        if (index >= NAMES.size()) return false;
        return cleared.contains(NAMES.get(index)) || cleared.contains(NAMES.get(index - 1));
    }

    public static Level load(String name) {
        String path = "/goldgrabber/levels/" + name + ".txt";
        try (InputStream in = BuiltInLevels.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing built-in level " + path);
            return Level.parse(name, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
