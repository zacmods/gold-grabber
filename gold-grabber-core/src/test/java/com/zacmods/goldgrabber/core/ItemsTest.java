package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Pickaxe, TNT and cobblestone. */
class ItemsTest {

    private static BoardState board(GuardBrain brain, String... rows) {
        return new BoardState(Level.parse("test", String.join("\n", rows)), Rules.classic(), 42L, brain);
    }

    private static Route route(BoardState b) {
        return new Route(b);
    }

    @Test
    void walkingOverAnItemPicksItUpOneAtATime() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&PT     ",
                "@@@@@@@@");
        route(b).go(1).holding(Item.PICKAXE).go(2).holding(Item.PICKAXE);
        assertEquals(Item.TNT, b.itemAt(2, 1), "the TNT stays put while your hands are full");
    }

    @Test
    void pickaxeDigsStoneAndTheHoleFillsBackIn() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&P      ",
                "@@@@@@@@",
                "        ",
                "@@@@@@@@");
        Route r = route(b).go(1).use(1);
        assertTrue(b.isHole(2, 2), "the stone beside you is open\n" + b.toAscii());
        assertNull(b.runner().item(), "the pickaxe is used up");
        r.go(2).land();
        assertEquals(3, b.runner().tileY(), "you dropped through the stone");
        r.waitTicks(Rules.classic().holeOpenTicks() + Rules.classic().holeFillTicks() + 2);
        assertEquals(Tile.SOLID, b.tileAt(2, 2));
        assertFalse(b.isHole(2, 2));
    }

    @Test
    void theDigKeysUseThePickaxeOnStoneButTheShovelOnDirt() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                " &P     ",
                "#@@@@@@@",
                "        ",
                "@@@@@@@@");
        route(b).go(2).go(1).dig(-1);
        assertEquals(Item.PICKAXE, b.runner().item(), "dirt doesn't need the pickaxe");
        route(b).dig(1);
        assertNull(b.runner().item(), "stone took the pickaxe");
        assertTrue(b.isHole(2, 2));
    }

    @Test
    void withoutAPickaxeStoneWontDig() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&       ",
                "@@@@@@@@");
        b.tick(Move.DIG_RIGHT);
        assertTrue(b.holes().isEmpty());
    }

    @Test
    void tntBlowsOpenTheDirtAroundItAndKillsAGuard() {
        BoardState b = board(GuardBrain.IDLE,
                "          $ ",
                "&T     0    ",
                "############",
                "@@@@@@@@@@@@");
        Route r = route(b).go(1).go(6).use(1);   // tossed into column 7, where the guard stands
        assertNotNull(b.bombAt(7, 1));
        r.go(2).waitUntil("the blast", s -> s.bombs().isEmpty());
        for (int x = 6; x <= 8; x++) assertTrue(b.isHole(x, 2), "dirt at column " + x + " blown open\n" + b.toAscii());
        assertFalse(b.isHole(5, 2));
        assertFalse(b.isHole(9, 2));
        assertEquals(Guard.State.DEAD, b.guards().get(0).state());
        assertEquals(BoardState.Status.PLAYING, b.status());
    }

    @Test
    void tntAtYourFeetCatchesYouIfYouStay() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "@T&     ",
                "########");
        route(b).go(1).holding(Item.TNT);   // facing the wall on the left
        b.tick(Move.USE);
        assertNotNull(b.bombAt(1, 1), "dropped at your feet\n" + b.toAscii());
        for (int i = 0; i < BoardState.TNT_FUSE + 2; i++) b.tick(Move.NONE);
        assertEquals(BoardState.Status.LOST, b.status());
    }

    @Test
    void tossedTntFallsToTheGround() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&T      ",
                "##   ###",
                "########");
        route(b).go(1).use(1);
        assertNotNull(b.bombAt(2, 2), "the TNT dropped into the pit\n" + b.toAscii());
    }

    @Test
    void stoneShrugsOffTnt() {
        BoardState b = board(GuardBrain.IDLE,
                "      $ ",
                "&T      ",
                "@@@@@@@@");
        route(b).go(1).use(1).go(6).waitUntil("the blast", s -> s.bombs().isEmpty());
        assertTrue(b.holes().isEmpty());
    }

    @Test
    void oneBlastSetsOffTheNext() {
        BoardState b = board(GuardBrain.IDLE,
                "            $ ",
                "&TT           ",
                "@@@@@@@@@@@@@@");
        Route r = route(b).go(1).use(1);      // lit at column 2...
        r.go(2).use(1);                       // ...and the second at column 3
        int first = -1, second = -1;
        for (int i = 0; i < 100 && second < 0; i++) {
            for (BoardEvent e : b.tick(Move.RIGHT)) {
                if (e.type() == BoardEvent.Type.TNT_EXPLODED) {
                    if (first < 0) first = i; else second = i;
                }
            }
        }
        assertEquals(first + 1, second, "the second went off the tick after the first");
        assertTrue(first >= 0 && second >= 0, "both went off");
    }

    @Test
    void cobblestoneMakesAWallTheGuardCantPass() {
        BoardState b = board(GuardBrain.IDLE,
                "         $",
                "&C        ",
                "@@@@@@@@@@");
        route(b).go(1).use(1);
        assertTrue(b.isRock(2, 1));
        assertEquals(Tile.SOLID, b.tileAt(2, 1));
        assertFalse(b.canEnter(2, 1));
    }

    @Test
    void cobblestoneFallsIntoAPitAndMakesAStep() {
        BoardState b = board(GuardBrain.IDLE,
                "      $  ",
                "&C       ",
                "##   ####",
                "##   ####",
                "#########");
        route(b).go(1).use(1);
        assertTrue(b.isRock(2, 3), "the rock fell to the bottom of the pit\n" + b.toAscii());
    }

    @Test
    void cobblestonePlugsAnOpenHole() {
        BoardState b = board(GuardBrain.IDLE,
                "      $  ",
                "&C       ",
                "#########",
                "#########");
        route(b).go(1).dig(1).use(1);
        assertFalse(b.isHole(2, 2), "the hole is plugged");
        assertFalse(b.isRock(2, 1), "the rock went into the hole");
        assertTrue(b.isFloor(2, 2));
    }

    @Test
    void aRockOnATrappedGuardsHeadBuriesHim() {
        BoardState b = board(new ClassicBrain(),
                "            S",
                "&C        0 S",
                "############S",
                "@@@@@@@@@@@@@");
        Route r = route(b).go(1).go(4).dig(1);
        r.waitUntil("guard trapped", Route.guardTrapped(0)).use(1);
        assertTrue(b.isRock(5, 1), "the rock sits on the guard\n" + b.toAscii());
        r.waitUntil("guard buried", s -> s.guards().get(0).state() == Guard.State.DEAD);
    }

    @Test
    void tntDestroysCobblestone() {
        BoardState b = board(GuardBrain.IDLE,
                "        $ ",
                "T&C       ",
                "@@@@@@@@@@");
        Route r = route(b).go(2).use(1);      // a rock wall at column 3
        assertTrue(b.isRock(3, 1));
        r.go(0).holding(Item.TNT).go(1).use(1);   // TNT into column 2, beside the wall
        r.go(0).waitUntil("the blast", s -> s.bombs().isEmpty());
        assertFalse(b.isRock(3, 1), "the wall is gone\n" + b.toAscii());
        assertEquals(BoardState.Status.PLAYING, b.status());
    }
}
