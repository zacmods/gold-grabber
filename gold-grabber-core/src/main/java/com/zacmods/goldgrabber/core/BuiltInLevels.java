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
            "w1-13-the-gauntlet");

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
