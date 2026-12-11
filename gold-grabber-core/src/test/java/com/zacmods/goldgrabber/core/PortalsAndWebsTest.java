package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Portal pairs and cobweb snares. */
class PortalsAndWebsTest {

    private static BoardState board(GuardBrain brain, String... rows) {
        return new BoardState(Level.parse("test", String.join("\n", rows)), Rules.classic(), 42L, brain);
    }

    @Test
    void walkingIntoAPortalBringsYouOutOfItsPartnerStillGoing() {
        BoardState b = board(GuardBrain.IDLE,
                "            $ ",
                "&  1  @  1    ",
                "@@@@@@@@@@@@@@");
        new Route(b).enter(3);
        assertEquals(9, b.runner().tileX(), "came out of the other portal\n" + b.toAscii());
        new Route(b).go(11);   // keeps walking right, past the wall
        assertEquals(11, b.runner().tileX());
    }

    @Test
    void youDontBounceStraightBack() {
        BoardState b = board(GuardBrain.IDLE,
                "            $ ",
                "&  1     1    ",
                "@@@@@@@@@@@@@@");
        new Route(b).enter(3);
        assertEquals(9, b.runner().tileX());
        for (int i = 0; i < 10; i++) b.tick(Move.NONE);
        assertEquals(9, b.runner().tileX(), "standing in the far portal does nothing");
        new Route(b).go(10).enter(9);        // step off and back on: through again
        assertEquals(3, b.runner().tileX(), b.toAscii());
    }

    @Test
    void fallingIntoAPortalWorksToo() {
        BoardState b = board(GuardBrain.IDLE,
                "          $ ",
                "&  @@@@@@@@@",
                "@@ @     2 @",
                "@@ @@@@@@@@@",
                "@@2@@@@@@@@@",
                "@@@@@@@@@@@@");
        new Route(b).go(1);
        for (int i = 0; i < 40 && b.runner().tileY() != 2; i++) b.tick(Move.RIGHT);
        new Route(b).land();
        assertEquals(9, b.runner().tileX(), "dropped into portal 2, out of its partner\n" + b.toAscii());
        assertEquals(2, b.runner().tileY());
    }

    @Test
    void aGuardWalkingThroughAPortalIsSentAway() {
        BoardState b = board(new ClassicBrain(),
                "@@@@@@@@@@@@@@@@@@@@",
                "@&      1     0   $@",
                "@@@@@@@@@@@@@@@@@@@@",
                "@   1              @",
                "@@@@@@@@@@@@@@@@@@@@");
        for (int i = 0; i < 200 && b.guards().get(0).tileY() == 1; i++) b.tick(Move.NONE);
        assertEquals(3, b.guards().get(0).tileY(), "the guard went through the portal to the floor below\n" + b.toAscii());
        assertEquals(BoardState.Status.PLAYING, b.status());
    }

    @Test
    void aCobwebCatchesTheFirstGuardAndLetsYouWalkThroughHim() {
        BoardState b = board(new ClassicBrain(),
                "                 $ ",
                "& W         0      ",
                "@@@@@@@@@@@@@@@@@@@");
        Route r = new Route(b).go(2).holding(Item.COBWEB).use(1);
        assertTrue(b.webAt(3, 1));
        r.waitUntil("snared", s -> s.guards().get(0).state() == Guard.State.SNARED);
        assertEquals(3, b.guards().get(0).tileX());
        assertFalse(b.webAt(3, 1), "the web is used up");
        r.go(17);                              // straight through him
        assertEquals(BoardState.Status.PLAYING, b.status());
        r.waitTicks(BoardState.SNARE_TICKS);
        assertEquals(Guard.State.ACTIVE, b.guards().get(0).state(), "he breaks free in the end");
    }

    @Test
    void aSnaredGuardDropsHisGold() {
        BoardState b = board(new ClassicBrain(),
                "                  ",
                "& W        %      ",
                "@@@@@@@@@@@@@@@@@@");
        Route r = new Route(b).go(2).use(1);
        r.waitUntil("snared", s -> s.guards().get(0).state() == Guard.State.SNARED);
        assertFalse(b.guards().get(0).isCarryingGold());
        assertTrue(b.hasGold(3, 1), "his gold is in the web with him\n" + b.toAscii());
    }

    @Test
    void aSnaredGuardBlocksTheOthers() {
        BoardState b = board(new ClassicBrain(),
                "                    ",
                "& W        0  0     ",
                "@@@@@@@@@@@@@@@@@@@@");
        Route r = new Route(b).go(2).use(1);
        r.waitUntil("snared", s -> s.guards().get(0).state() == Guard.State.SNARED);
        r.waitTicks(60);
        assertTrue(b.guards().get(1).tileX() >= 4, "the second guard is held up behind the first\n" + b.toAscii());
        assertEquals(BoardState.Status.PLAYING, b.status());
    }

    @Test
    void aCobwebDropsToTheGround() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&W      ",
                "@@  @@@@",
                "@@@@@@@@");
        new Route(b).go(1).use(1);
        assertTrue(b.webAt(2, 2), b.toAscii());
    }

    @Test
    void portalsMustComeInPairs() {
        assertThrows(IllegalArgumentException.class, () -> Level.parse("odd", "& 1 $\n@@@@@"));
    }
}
