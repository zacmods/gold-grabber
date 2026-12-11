package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** Honey: it slows everyone in it, and a guard can't climb out of a honeyed hole. */
class HoneyTest {

    private static BoardState board(GuardBrain brain, String... rows) {
        return new BoardState(Level.parse("test", String.join("\n", rows)), Rules.classic(), 42L, brain);
    }

    private static int ticksToWalk(String row) {
        BoardState b = board(GuardBrain.IDLE, row, "@@@@@@@@@@@@");
        return new Route(b).go(9).ticks();
    }

    @Test
    void honeySlowsTheRunner() {
        int plain = ticksToWalk("&         $ ");
        int honeyed = ticksToWalk("&   ~     $ ");
        // A cell of honey takes three times as long to cross.
        assertTrue(honeyed >= plain + 8 && honeyed <= plain + 12, "plain " + plain + ", honey " + honeyed);
    }

    @Test
    void laidHoneyDropsToTheGroundAndStays() {
        BoardState b = board(GuardBrain.IDLE,
                "        $ ",
                "&Y        ",
                "@@@       ",
                "@@@       ",
                "@@@@@@@@@@");
        new Route(b).go(2).use(1).waitTicks(300);
        assertTrue(b.honeyAt(3, 3), b.toAscii());
        assertNull(b.runner().item());
    }

    @Test
    void honeySlowsAGuard() {
        int[] reach = new int[2];
        String[] rows = {"&         0 ", "            "};
        for (int k = 0; k < 2; k++) {
            BoardState b = board(new ClassicBrain(),
                    k == 0 ? "&$        0 " : "&$  ~~    0 ",
                    "@@@@@@@@@@@@");
            int t = 0;
            while (b.guards().get(0).tileX() > 2 && t < 2000) { b.tick(Move.NONE); t++; }
            reach[k] = t;
        }
        // Two cells of honey, three times as slow through each.
        assertTrue(reach[1] >= reach[0] + 30, "plain " + reach[0] + ", honey " + reach[1]);
    }

    private static boolean guardDiesInHole(boolean withHoney) {
        BoardState b = board(new ClassicBrain(),
                "          $ ",
                "&Y      0   ",
                "############",
                "@@@@@@@@@@@@");
        Route r = new Route(b).go(1);
        if (withHoney) {
            r.use(1);
            assertTrue(b.honeyAt(2, 1));
        }
        r.dig(1);
        if (withHoney) assertTrue(b.honeyAt(2, 2), "the honey sank into the hole\n" + b.toAscii());
        r.waitUntil("trapped", Route.guardTrapped(0));
        int t = 0;
        while (b.holeAt(2, 2) != null && t < 1000) {
            b.tick(Move.NONE);
            t++;
        }
        if (withHoney) assertFalse(b.honeyAt(2, 2), "the honey is buried when the hole fills");
        return b.guards().get(0).state() == Guard.State.DEAD;
    }

    @Test
    void aGuardCantClimbOutOfAHoneyedHole() {
        assertTrue(guardDiesInHole(true));
        assertFalse(guardDiesInHole(false), "without honey he climbs out in time");
    }

    @Test
    void honeyLaidIntoAnOpenHoleSinksToItsBottom() {
        BoardState b = board(GuardBrain.IDLE,
                "          $ ",
                "&Y          ",
                "############",
                "@@@@@@@@@@@@");
        Route r = new Route(b).go(1).holding(Item.HONEY).dig(1);   // hole at column 2
        r.use(1);
        assertTrue(b.honeyAt(2, 2), b.toAscii());
    }

    @Test
    void aBlastClearsHoney() {
        BoardState b = board(GuardBrain.IDLE,
                "          $ ",
                "&T  ~       ",
                "@@@@@@@@@@@@");
        new Route(b).go(1).go(2).use(1).go(9).waitUntil("blast", s -> s.bombs().isEmpty());
        assertFalse(b.honeyAt(4, 1), b.toAscii());
    }

    @Test
    void honeyOnTheMapParses() {
        Level lv = Level.parse("t", "&~ $\n@@@@");
        assertTrue(lv.honey(1, 0));
        assertFalse(lv.honey(0, 0));
    }
}
