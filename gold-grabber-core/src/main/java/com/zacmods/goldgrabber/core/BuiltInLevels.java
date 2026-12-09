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
            "01-first-dig",
            "02-trap-practice",
            "03-bar-crossing",
            "04-two-towers",
            "05-dig-deep",
            "06-trapdoors");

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
