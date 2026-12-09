package com.zacmods.goldgrabber.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClassicBrainTest {
    private final ClassicBrain brain = new ClassicBrain();

    /** A board where the guards don't move on their own; we only ask the brain what it wants. */
    private static BoardState still(String... rows) {
        return new BoardState(Level.parse("t", String.join("\n", rows)), Rules.classic(), 1L, GuardBrain.IDLE);
    }

    /** A board played by the classic brain. */
    private static BoardState live(String... rows) {
        return new BoardState(Level.parse("t", String.join("\n", rows)), Rules.classic(), 1L, new ClassicBrain());
    }

    @Test
    void walksStraightAtTheRunnerOnTheSameRow() {
        BoardState b = still(
                "       $",
                "&    0  ",
                "########");
        assertEquals(Move.LEFT, brain.choose(b, b.guards().get(0)));
    }

    @Test
    void headsForTheLadderThatReachesTheRunnersRow() {
        BoardState b = still(
                " &     $ ",
                "####H####",
                "    H    ",
                "    H  0 ",
                "#########");
        assertEquals(Move.LEFT, brain.choose(b, b.guards().get(0)));
    }

    @Test
    void climbsUpALadderToTheRunnersRow() {
        BoardState b = live(
                " &     $ ",
                "####H####",
                "    H    ",
                "    H  0 ",
                "#########");
        Guard g = b.guards().get(0);
        for (int i = 0; i < 300 && g.tileY() != 0; i++) b.tick(Move.NONE);
        assertEquals(0, g.tileY(), "the guard climbed to the runner's row\n" + b.toAscii());
    }

    @Test
    void dropsOffAnEdgeToReachARunnerBelow() {
        BoardState b = still(
                "   $    ",
                " @0     ",
                "  ####  ",
                "        ",
                "     &  ",
                "########");
        // A wall on its left; its floor ends to the right at x=6 (the first cell past the edge),
        // and dropping there lands on the runner's row, so it heads right.
        assertEquals(Move.RIGHT, brain.choose(b, b.guards().get(0)));
    }

    @Test
    void prefersReachingTheRunnersRowOverStoppingAbove() {
        // Left: a short ladder that tops out below the runner's row. Right: one that reaches it.
        BoardState b = still(
                "      &    $",
                "#H######H###",
                " H      H   ",
                "##H     H   ",
                "  H  0  H   ",
                "############");
        assertEquals(Move.RIGHT, brain.choose(b, b.guards().get(0)));
    }

    @Test
    void walksIntoAnOpenHole() {
        BoardState b = live(
                "   $     ",
                "&   0    ",
                "#########",
                "         ",
                "@@@@@@@@@");
        Guard g = b.guards().get(0);
        b.tick(Move.DIG_RIGHT);
        for (int i = 0; i < 400 && g.state() != Guard.State.TRAPPED; i++) b.tick(Move.NONE);
        assertEquals(Guard.State.TRAPPED, g.state());
        assertEquals(1, g.tileX());
    }

    @Test
    void aLoneGuardMovesAtHalfTheRunnersSpeed() {
        BoardState b = live(
                "                    $",
                "&                  0 ",
                "#####################");
        Guard g = b.guards().get(0);
        int start = g.px;
        for (int i = 0; i < 40; i++) b.tick(Move.NONE);
        assertEquals(20, start - g.px, "40 ticks at half speed = 20 sub-steps");
    }

    @Test
    void keepsComingWhenAHoleOpensInItsPath() {
        BoardState b = live(
                "          $",
                "&       0  ",
                "###########",
                "           ",
                "@@@@@@@@@@@");
        Guard g = b.guards().get(0);
        b.tick(Move.DIG_RIGHT);
        int lastX = g.px;
        for (int i = 0; i < 400 && g.state() != Guard.State.TRAPPED; i++) {
            b.tick(Move.NONE);
            assertTrue(g.px <= lastX, "the guard turned around at tick " + i + "\n" + b.toAscii());
            lastX = g.px;
        }
        assertEquals(Guard.State.TRAPPED, g.state());
    }

    @Test
    void twoGuardsMeetingOnALadderDontLockUp() {
        BoardState b = live(
                "  0    $",
                "##H#####",
                "  H     ",
                "& H     ",
                "##H#####",
                "  H     ",
                "  0     ",
                "########");
        for (int i = 0; i < 600 && b.status() == BoardState.Status.PLAYING; i++) b.tick(Move.NONE);
        assertEquals(BoardState.Status.LOST, b.status(), "a guard should get through and catch the runner\n" + b.toAscii());
    }
}
