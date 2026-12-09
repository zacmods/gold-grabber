package com.zacmods.goldgrabber.core;

import org.junit.jupiter.api.Test;

import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class BoardStateTest {

    private static final Rules RULES = Rules.classic();

    private static BoardState board(GuardBrain brain, Rules rules, String... rows) {
        return new BoardState(Level.parse("test", String.join("\n", rows)), rules, 42L, brain);
    }

    private static BoardState board(GuardBrain brain, String... rows) {
        return board(brain, RULES, rows);
    }

    private static void run(BoardState b, Move m, int ticks) {
        for (int i = 0; i < ticks; i++) b.tick(m);
    }

    /** Tick with {@code m} until {@code done} holds; fails after {@code limit} ticks. */
    private static int runUntil(BoardState b, Move m, int limit, Predicate<BoardState> done) {
        for (int i = 1; i <= limit; i++) {
            b.tick(m);
            if (done.test(b)) return i;
        }
        fail("condition not reached in " + limit + " ticks\n" + b.toAscii());
        return -1;
    }

    @Test
    void digOpensHoleDiagonallyAndItRefills() {
        BoardState b = board(GuardBrain.IDLE,
                "   $ ",
                "&    ",
                "#####",
                "@@@@@");
        b.tick(Move.DIG_RIGHT);
        assertEquals(Hole.Phase.DIGGING, b.holeAt(1, 2).phase());
        assertTrue(b.runner().isDigging());

        run(b, Move.NONE, RULES.digTicks() - 1);
        assertEquals(Hole.Phase.OPEN, b.holeAt(1, 2).phase());
        assertFalse(b.runner().isDigging());

        run(b, Move.NONE, RULES.holeOpenTicks());
        assertEquals(Hole.Phase.FILLING, b.holeAt(1, 2).phase());

        run(b, Move.NONE, RULES.holeFillTicks());
        assertNull(b.holeAt(1, 2));
        assertEquals(Tile.BRICK, b.tileAt(1, 2));
    }

    @Test
    void cannotDigSolidOrUnderALadder() {
        BoardState solid = board(GuardBrain.IDLE,
                "   $ ",
                "&    ",
                "#@###",
                "@@@@@");
        solid.tick(Move.DIG_RIGHT);
        assertNull(solid.holeAt(1, 2));

        BoardState ladder = board(GuardBrain.IDLE,
                " H $ ",
                "&H   ",
                "#####",
                "@@@@@");
        ladder.tick(Move.DIG_RIGHT);
        assertNull(ladder.holeAt(1, 2));
    }

    @Test
    void cannotDigUnderAGuard() {
        BoardState b = board(GuardBrain.IDLE,
                "   $ ",
                "&0   ",
                "#####",
                "@@@@@");
        b.tick(Move.DIG_RIGHT);
        assertNull(b.holeAt(1, 2));
    }

    @Test
    void walkingOffALedgeFallsAndLands() {
        BoardState b = board(GuardBrain.IDLE,
                " $   ",
                "&    ",
                "#    ",
                "     ",
                "@@@@@");
        run(b, Move.RIGHT, 3);
        run(b, Move.NONE, 20);
        assertEquals(1, b.runner().tileX());
        assertEquals(3, b.runner().tileY());
        assertEquals(0, b.runner().offY());
        assertEquals(0, b.runner().offX());
    }

    @Test
    void barsHoldYouAndDownDropsYou() {
        BoardState b = board(GuardBrain.IDLE,
                "   $ ",
                "&--  ",
                "#    ",
                "     ",
                "@@@@@");
        run(b, Move.RIGHT, 10);
        assertEquals(2, b.runner().tileX());
        assertEquals(1, b.runner().tileY());
        run(b, Move.NONE, 10);
        assertEquals(1, b.runner().tileY(), "hanging on the bar, not falling");

        run(b, Move.DOWN, 1);
        run(b, Move.NONE, 20);
        assertEquals(3, b.runner().tileY());
    }

    @Test
    void guardFallsInRunnerWalksOverItsHeadThenItClimbsOut() {
        BoardState b = board(new ClassicBrain(),
                "        $",
                "&   0    ",
                "#########",
                "@@@@@@@@@");
        b.tick(Move.DIG_RIGHT);
        Guard g = b.guards().get(0);
        runUntil(b, Move.NONE, 60, s -> g.state() == Guard.State.TRAPPED);
        assertEquals(1, g.tileX());
        assertEquals(2, g.tileY());

        // Walk across the trapped guard's head.
        runUntil(b, Move.RIGHT, 30, s -> s.runner().tileX() == 3 && s.runner().offX() == 0);
        assertTrue(b.runner().isAlive());
        assertEquals(1, b.runner().tileY(), "the trapped guard works as a floor");
        assertEquals(Guard.State.TRAPPED, g.state());

        // The hole stays open longer than the trap time, so the guard gets out alive.
        runUntil(b, Move.NONE, RULES.guardTrapTicks() + 40,
                s -> g.state() == Guard.State.EXITING || g.state() == Guard.State.ACTIVE);
        assertNotEquals(Guard.State.DEAD, g.state());
        assertEquals(1, g.tileY());
    }

    @Test
    void holeRefillingCrushesATrappedGuardWhoRespawnsAtTheTop() {
        Rules slowEscape = new Rules(5, 8, 150, 20, 10_000, 20, 100, 25, 75);
        BoardState b = board(new ClassicBrain(), slowEscape,
                "        $",
                "&   0    ",
                "#########",
                "@@@@@@@@@");
        b.tick(Move.DIG_RIGHT);
        Guard g = b.guards().get(0);
        runUntil(b, Move.NONE, 60, s -> g.state() == Guard.State.TRAPPED);
        runUntil(b, Move.NONE, 200, s -> g.state() == Guard.State.DEAD);
        assertNull(b.holeAt(1, 2));
        assertTrue(b.runner().isAlive());

        runUntil(b, Move.NONE, slowEscape.guardRespawnTicks() + 1, s -> g.state() == Guard.State.ACTIVE);
        assertEquals(0, g.tileY(), "respawns on the top row");
    }

    @Test
    void trappedGuardDropsCarriedGoldOnTopOfTheHole() {
        BoardState b = board(new ClassicBrain(),
                "         ",
                "&  $ 0   ",
                "#########",
                "@@@@@@@@@");
        b.tick(Move.DIG_RIGHT);
        Guard g = b.guards().get(0);
        runUntil(b, Move.NONE, 30, s -> g.isCarryingGold());
        assertFalse(b.hasGold(3, 1));
        runUntil(b, Move.NONE, 60, s -> g.state() == Guard.State.TRAPPED);
        assertFalse(g.isCarryingGold());
        assertTrue(b.hasGold(1, 1));
        assertEquals(1, b.goldLeft(), "gold the guard carried still counts as uncollected");
    }

    @Test
    void runnerInsideARefillingHoleIsCrushed() {
        BoardState b = board(GuardBrain.IDLE,
                "    $",
                "&    ",
                "#####",
                "@@@@@");
        b.tick(Move.DIG_RIGHT);
        run(b, Move.NONE, RULES.digTicks());
        runUntil(b, Move.RIGHT, 20, s -> s.runner().tileY() == 2);
        assertEquals(1, b.runner().tileX());
        runUntil(b, Move.NONE, RULES.holeOpenTicks() + RULES.holeFillTicks(),
                s -> s.status() == BoardState.Status.LOST);
        assertFalse(b.runner().isAlive());
    }

    @Test
    void touchingAGuardKillsTheRunner() {
        BoardState b = board(GuardBrain.IDLE,
                "    $",
                "&  0 ",
                "#####");
        runUntil(b, Move.RIGHT, 20, s -> s.status() == BoardState.Status.LOST);
    }

    @Test
    void collectingAllGoldRevealsLaddersAndReachingTheTopWins() {
        BoardState b = board(GuardBrain.IDLE,
                "  S ",
                "  S ",
                "&$S ",
                "####");
        assertFalse(b.isLadder(2, 1));
        runUntil(b, Move.RIGHT, 10, s -> s.goldLeft() == 0);
        assertTrue(b.laddersRevealed());
        assertTrue(b.isLadder(2, 1));

        runUntil(b, Move.RIGHT, 10, s -> s.runner().tileX() == 2 && s.runner().offX() == 0);
        runUntil(b, Move.UP, 15, s -> s.status() == BoardState.Status.WON);
    }

    @Test
    void climbingUpALadderLetsYouStandOnTop() {
        BoardState b = board(GuardBrain.IDLE,
                "   $",
                "    ",
                "#H  ",
                " H  ",
                "&H  ",
                "@@@@");
        run(b, Move.RIGHT, 5);
        run(b, Move.UP, 30);
        assertEquals(1, b.runner().tileX());
        assertEquals(1, b.runner().tileY(), "standing on top of the ladder");
        run(b, Move.NONE, 10);
        assertEquals(1, b.runner().tileY(), "and not falling back down");
    }

    @Test
    void sameSeedAndInputsGiveTheSameGame() {
        String[] rows = {
                "  $     S   ",
                "####H###S###",
                "    H   S   ",
                "&   H  0  $ ",
                "@@@@@@@@@@@@"};
        BoardState a = board(new ClassicBrain(), rows);
        BoardState c = board(new ClassicBrain(), rows);
        Move[] script = {Move.RIGHT, Move.RIGHT, Move.UP, Move.DIG_LEFT, Move.NONE, Move.LEFT};
        for (int i = 0; i < 400; i++) {
            Move m = script[(i / 7) % script.length];
            a.tick(m);
            c.tick(m);
            assertEquals(a.toAscii(), c.toAscii(), "diverged at tick " + i);
        }
    }

    @Test
    void doubleDigGetsThroughTwoLayers() {
        BoardState b = board(GuardBrain.IDLE,
                "      $",
                "   &   ",
                "#######",
                "#######",
                "       ",
                "@@@@@@@");
        Route r = new Route(b);
        r.dig(1);           // hole at (4,2)
        r.go(2).dig(1);     // step back, hole at (3,2) beside it
        r.go(3);            // drop into (3,2), standing on the second layer
        r.dig(1);           // from inside the hole, dig the second layer under the other hole
        r.go(4);            // and fall through both layers
        assertEquals(4, b.runner().tileY(), "through both layers\n" + b.toAscii());
    }
}
