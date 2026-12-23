package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextWrapTest {
    private static int chars(String s) {
        return s.length();
    }

    @Test
    void aLongHintBreaksBetweenWordsAndKeepsEveryWord() {
        String hint = "All stone, four guards, two webs and one pickaxe. Make every one count.  (Press a key to start.)";
        List<String> lines = TextWrap.wrap(hint, 30, TextWrapTest::chars);
        for (String l : lines) assertTrue(l.length() <= 30, l);
        assertEquals(hint.replaceAll("\\s+", " "), String.join(" ", lines));
    }

    @Test
    void aWordWiderThanTheLineGetsALineOfItsOwn() {
        assertEquals(List.of("a", "bbbbbbbbbb", "c"), TextWrap.wrap("a bbbbbbbbbb c", 4, TextWrapTest::chars));
    }

    @Test
    void shortTextStaysOnOneLine() {
        assertEquals(List.of("Cleared!"), TextWrap.wrap("Cleared!", 100, TextWrapTest::chars));
    }

    @Test
    void keysArePackedWithoutSplittingAnyOfThem() {
        List<String> keys = List.of("Arrows/WASD move", "Z/X dig", "Space use", "drag look", "Esc leave");
        List<String> lines = TextWrap.pack(keys, "   ", 30, TextWrapTest::chars);
        assertEquals(List.of("Arrows/WASD move   Z/X dig", "Space use   drag look", "Esc leave"), lines);
        assertEquals(List.of(String.join("   ", keys)), TextWrap.pack(keys, "   ", 500, TextWrapTest::chars));
    }
}
