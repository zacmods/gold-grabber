package com.zacmods.goldgrabber.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Breaks on-screen text into lines that fit a width. The measuring is passed in (the game's font
 * in Minecraft, character counts in tests), so this stays plain Java.
 */
public final class TextWrap {
    private TextWrap() {
    }

    /** Word-wraps {@code text} into lines no wider than {@code max}. A word too long for a line gets a line of its own. */
    public static List<String> wrap(String text, int max, ToIntFunction<String> width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty()) continue;
            String tryLine = line.isEmpty() ? word : line + " " + word;
            if (line.isEmpty() || width.applyAsInt(tryLine) <= max) {
                line.setLength(0);
                line.append(tryLine);
            } else {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    /**
     * Packs short pieces (like "Z/X dig") into as few lines as fit {@code max}, joined by {@code gap}.
     * A piece is never split.
     */
    public static List<String> pack(List<String> pieces, String gap, int max, ToIntFunction<String> width) {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String p : pieces) {
            String tryLine = line.isEmpty() ? p : line + gap + p;
            if (line.isEmpty() || width.applyAsInt(tryLine) <= max) {
                line = tryLine;
            } else {
                lines.add(line);
                line = p;
            }
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }
}
