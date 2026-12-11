package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Big TNT and the splash potion of slowness. */
class BigTntAndSlownessTest {

    private static BoardState board(GuardBrain brain, String... rows) {
        return new BoardState(Level.parse("test", String.join("\n", rows)), Rules.classic(), 42L, brain);
    }

    @Test
    void bigTntBreaksStoneForGoodAndReachesTwoCells() {
        BoardState b = board(GuardBrain.IDLE,
                "                $ ",
                "&B               ",
                "@@@@@@@@@@@@@@@@@",
                "@@@@@@@@@@@@@@@@@",
                "@@@@@@@@@@@@@@@@@");
        Route r = new Route(b).go(1).holding(Item.BIG_TNT).go(4).use(1);   // lands at column 5
        assertNotNull(b.bombAt(5, 1));
        r.go(0).waitUntil("the blast", s -> s.bombs().isEmpty());
        for (int x = 3; x <= 7; x++) {
            assertTrue(b.isGone(x, 2) && b.isGone(x, 3), "stone at column " + x + " broken two deep\n" + b.toAscii());
        }
        assertFalse(b.isGone(8, 2));
        assertFalse(b.isGone(5, 4), "only two cells down");
        r.waitTicks(400);
        assertEquals(Tile.EMPTY, b.tileAt(5, 2), "nothing grows back");
    }

    @Test
    void bigTntHasALongerReachForYouToo() {
        BoardState b = board(GuardBrain.IDLE,
                "         $ ",
                "&B         ",
                "@@@@@@@@@@@");
        Route r = new Route(b).go(1).use(1);    // lands at column 2
        r.go(4);                                // two away: still caught
        for (int i = 0; i < BoardState.BIG_TNT_FUSE + 2; i++) b.tick(Move.NONE);
        assertEquals(BoardState.Status.LOST, b.status());
    }

    @Test
    void bigTntKillsAGuardTwoCellsAway() {
        BoardState b = board(GuardBrain.IDLE,
                "          $  ",
                "&B     0     ",
                "@@@@@@@@@@@@@");
        new Route(b).go(1).go(4).use(1).go(0).waitUntil("the blast", s -> s.bombs().isEmpty());
        assertEquals(Guard.State.DEAD, b.guards().get(0).state());
    }

    @Test
    void thePotionFreezesTheFirstGuardInReach() {
        BoardState b2 = board(new ClassicBrain(),
                "              ",
                "&G       0    ",
                "@@@@@@@@@@@@@@");
        Route r = new Route(b2).go(1).holding(Item.SLOWNESS);
        r.waitUntil("guard close", s -> s.guards().get(0).tileX() <= 5);
        r.use(1);
        assertEquals(Guard.State.FROZEN, b2.guards().get(0).state(), b2.toAscii());
        int x = b2.guards().get(0).tileX();
        r.waitTicks(50);
        assertEquals(x, b2.guards().get(0).tileX(), "he doesn't move");
        assertEquals(BoardState.Status.PLAYING, b2.status());
        int t = 0;
        while (b2.guards().get(0).state() == Guard.State.FROZEN && t < 1000) { b2.tick(Move.NONE); t++; }
        assertTrue(t <= BoardState.FREEZE_TICKS, "he thaws in time, took " + t);
    }

    @Test
    void thePotionMissesBeyondItsReach() {
        BoardState b = board(new ClassicBrain(),
                "                   ",
                "&G         0       ",
                "@@@@@@@@@@@@@@@@@@@");
        new Route(b).go(1).use(1);
        assertEquals(Guard.State.ACTIVE, b.guards().get(0).state());
        assertNull(b.runner().item(), "the potion is gone anyway");
    }

    @Test
    void aFrozenGuardIsSolidButYouCanStandOnHim() {
        // A guard frozen in a pit is a stepping stone; frozen in a corridor he's a wall.
        BoardState b = board(new ClassicBrain(),
                "          $ ",
                "&G   0      ",
                "@@@@@@@@@@@@");
        Route r = new Route(b).go(1);
        r.waitUntil("guard close", s -> s.guards().get(0).tileX() <= 4).use(1);
        assertEquals(Guard.State.FROZEN, b.guards().get(0).state());
        int gx = b.guards().get(0).tileX();
        for (int i = 0; i < 30; i++) b.tick(Move.RIGHT);
        assertTrue(b.runner().tileX() < gx, "you can't walk through him\n" + b.toAscii());
        assertEquals(BoardState.Status.PLAYING, b.status());
    }

    @Test
    void aGuardFrozenFallingDownAShaftIsABridge() {
        BoardState b = board(new ClassicBrain(),
                "@         0  @",
                "@     @@@@@@@@",
                "@&G        $ @",
                "@@@@@ @@@@@@@@",
                "@@@@@ @@@@@@@@",
                "@@@@@ @@@@@@@@",
                "@@@@@@@@@@@@@@");
        // He walks off his ledge and drops down the shaft at column 5: catch him just below your row
        // and walk across his head.
        Route r = new Route(b).go(2).holding(Item.SLOWNESS);
        r.waitUntil("he's in the shaft below you", s -> s.guards().get(0).tileX() == 5 && s.guards().get(0).tileY() == 3);
        r.use(1);
        assertEquals(Guard.State.FROZEN, b.guards().get(0).state(), b.toAscii());
        r.go(11);
        assertEquals(11, b.runner().tileX(), "walked across on his head");
    }
}
