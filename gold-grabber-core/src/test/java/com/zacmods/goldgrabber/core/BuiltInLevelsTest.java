package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class BuiltInLevelsTest {
    @Test
    void firstLevelIsAlwaysOpen() {
        assertTrue(BuiltInLevels.unlocked(0, List.of()));
        assertFalse(BuiltInLevels.unlocked(1, List.of()));
    }

    @Test
    void clearingALevelOpensTheNext() {
        List<String> cleared = List.of(BuiltInLevels.NAMES.get(0));
        assertTrue(BuiltInLevels.unlocked(1, cleared));
        assertFalse(BuiltInLevels.unlocked(2, cleared));
    }

    @Test
    void aClearedLevelStaysOpen() {
        assertTrue(BuiltInLevels.unlocked(5, List.of(BuiltInLevels.NAMES.get(5))));
    }

    @Test
    void outOfRangeIsClosed() {
        assertFalse(BuiltInLevels.unlocked(BuiltInLevels.NAMES.size(), List.copyOf(BuiltInLevels.NAMES)));
    }
}
