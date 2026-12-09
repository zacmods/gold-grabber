package com.zacmods.goldgrabber.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardClockTest {

    @Test
    void runsTwentyTicksPerSecondAtFullSpeed() {
        BoardClock c = new BoardClock(100);
        int ticks = 0;
        for (int i = 0; i < 60; i++) ticks += c.advance(1_000_000_000L / 60);
        assertTrue(ticks >= 19 && ticks <= 20, "got " + ticks);
    }

    @Test
    void eightyPercentRunsSixteenTicksPerSecond() {
        BoardClock c = new BoardClock();
        assertEquals(80, c.percent());
        int ticks = 0;
        for (int i = 0; i < 20; i++) ticks += c.advance(BoardClock.BASE_TICK_NANOS);
        assertEquals(16, ticks);
    }

    @Test
    void speedStepsStopAtTheEnds() {
        BoardClock c = new BoardClock(50);
        assertFalse(c.slower());
        assertTrue(c.faster());
        assertEquals(60, c.percent());
        c.setPercent(1000);
        assertFalse(c.faster());
        assertEquals(150, c.percent());
    }

    @Test
    void aLongStallDoesNotFastForward() {
        BoardClock c = new BoardClock(100);
        assertEquals(4, c.advance(10_000_000_000L));
        assertEquals(0, c.advance(0));
    }
}
