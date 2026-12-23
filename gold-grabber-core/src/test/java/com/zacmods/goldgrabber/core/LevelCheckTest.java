package com.zacmods.goldgrabber.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LevelCheckTest {

    @Test
    void everyBuiltInLevelCanBeFinished() {
        for (Level lv : BuiltInLevels.all()) {
            if (lv.needsGuards() || lv.hasItems() || lv.hasPortals()) continue;   // proven by its scripted solution instead
            List<String> problems = LevelCheck.problems(lv);
            assertTrue(problems.isEmpty(), lv.name() + ": " + problems);
        }
    }

    @Test
    void aTrenchGoesDownAsManyLayersAsItIsWide() {
        String[] rows = {
                "@@@@@@@@@@S",
                "@ &     @@S",
                "@@@####@@@S",
                "@@@####@@@S",
                "@@@####@@@S",
                "@@@####@@@S",
                "@ $       S",
                "@@@@@@@@@@@"};
        assertEquals(List.of(), LevelCheck.problems(Level.parse("t", String.join("\n", rows))));
        // Three wide is one layer short.
        for (int y = 2; y <= 5; y++) rows[y] = rows[y].substring(0, 6) + "@" + rows[y].substring(7);
        assertFalse(LevelCheck.problems(Level.parse("t", String.join("\n", rows))).isEmpty());
    }

    @Test
    void aTrapBrickOnTheOnlyPathIsCaught() {
        Level lv = Level.parse("t", String.join("\n",
                "S        ",
                "S  $     ",
                "S##X##&  ",
                "S        ",
                "@@@@@@@@@"));
        assertFalse(LevelCheck.problems(lv).isEmpty());
    }

    @Test
    void goldUnderTheFloorCountsWhenYouCanDigToIt() {
        Level lv = Level.parse("t", String.join("\n",
                "S      ",
                "S  &   ",
                "S######",
                "S  $   ",
                "@@@@@@@"));
        assertEquals(List.of(), LevelCheck.problems(lv));
    }

    @Test
    void goldWithNoWayOutAfterIsCaught() {
        Level lv = Level.parse("t", String.join("\n",
                "S       ",
                "S &     ",
                "S#######",
                "@@@ $ @@",
                "@@@@@@@@"));
        assertFalse(LevelCheck.problems(lv).isEmpty());
    }
}
