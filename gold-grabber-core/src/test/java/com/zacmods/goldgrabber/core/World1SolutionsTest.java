package com.zacmods.goldgrabber.core;

import org.junit.jupiter.api.Test;

/**
 * Every World 1 level, won by its intended solution against the real guards. If a change to the
 * rules, timings or guard AI breaks a level, this is where it shows up.
 */
class World1SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    private static void assertFails(String why, Runnable route) {
        try {
            route.run();
        } catch (Route.Failed expected) {
            return;
        }
        org.junit.jupiter.api.Assertions.fail(why);
    }

    private static java.util.function.Predicate<BoardState> guardAt(int id, int x, int y) {
        return s -> s.guards().get(id).tileX() == x && s.guards().get(id).tileY() == y
                && s.guards().get(id).offX() == 0 && s.guards().get(id).offY() == 0;
    }

    @Test
    void bait() {
        play("w1-04-bait")
                .waitTicks(40)          // he's busy running up and down the ladder
                .go(6).go(5)            // drop into the sunken spot: now the gap is his way to you
                .waitUntil("guard in the gap", guardAt(0, 12, 5))
                .go(6).climb(4)
                .go(20)                 // over his head
                .go(17).climb(1)
                .go(19)                 // last gold
                .go(21).climb(0)
                .won();
    }

    @Test
    void goldThief() {
        play("w1-05-gold-thief")
                .go(4)                  // platform gold
                .go(6)                  // and straight down to the main floor, so he takes the right-hand gap
                .waitUntil("thief down with the gold", s -> s.guards().get(0).tileY() == 8
                        && s.guards().get(0).isCarryingGold() && !s.guardFalling(s.guards().get(0)))
                .waitUntil("thief close", Route.guardWithin(0, 3))
                .dig(1)
                .waitUntil("thief trapped", Route.guardTrapped(0))
                .go(7)                  // the gold popped out on top of his hole
                .go(21).climb(0)
                .won();
    }

    // ------------------------------------------------------------------ the puzzles have teeth

    @Test
    void goldThiefDawdlingLosesTheGoldInThePit() {
        Route r = play("w1-05-gold-thief").go(4).waitTicks(120);
        Guard g = r.board().guards().get(0);
        org.junit.jupiter.api.Assertions.assertTrue(g.tileX() == 8 && g.tileY() == 6 && g.isCarryingGold(),
                "left on the platform, the thief should carry the gold into the pit\n" + r.board().toAscii());
    }


    @Test
    void baitStayingUpTopTheGuardNeverFillsTheGap() {
        Route r = play("w1-04-bait").waitTicks(600);
        Guard g = r.board().guards().get(0);
        org.junit.jupiter.api.Assertions.assertFalse(g.tileX() == 12 && g.tileY() == 5,
                "without bait the guard shouldn't drop into the gap");
    }

    // ------------------------------------------------------------------ 1-01 Ground Rules

    @Test
    void groundRules() {
        play("w1-01-ground-rules")
                .go(12)                 // gold in the pit, on the way to the ladder
                .go(7).climb(1)
                .go(4)                  // gold on the left ledge
                .go(16)                 // along the bar to the right ledge: gold
                .dig(1).go(17)          // dig into the pocket below
                .dig(1)                 // and through its floor
                .go(21)                 // into the chamber: last gold, the escape ladder appears
                .climb(0)
                .won();
    }

    @Test
    void groundRulesDiggingDownTooSoonStrandsYou() {
        assertFails("the chamber has no way back up until all the gold is taken", () ->
                play("w1-01-ground-rules")
                        .go(7).climb(1)
                        .go(16).dig(1).go(17).dig(1)
                        .go(21).climb(0));
    }

    // ------------------------------------------------------------------ 1-02 Heads Up

    @Test
    void headsUp() {
        play("w1-02-heads-up")
                .go(7)
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(1)
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(20)                 // across his head to the gold
                .go(21).climb(5)        // down the ladder; he'll follow once he's out
                .go(18).dig(1)          // dig the one dirt block behind you, straight away
                .waitUntil("guard buried", s -> s.guards().get(0).state() == Guard.State.DEAD)
                .waitUntil("guard back, in the cage", s -> s.guards().get(0).state() == Guard.State.ACTIVE)
                .go(2)                  // the dead end's gold
                .go(23).climb(0)
                .won();
    }

    @Test
    void headsUpDiggingLateGetsYouCornered() {
        assertFails("dug when he's close, the guard climbs out and corners you in the dead end", () ->
                play("w1-02-heads-up")
                        .go(7)
                        .waitUntil("guard close", Route.guardWithin(0, 3))
                        .dig(1)
                        .waitUntil("guard trapped", Route.guardTrapped(0))
                        .go(20).go(21).climb(5)
                        .go(18)
                        .waitUntil("guard close", Route.guardWithin(0, 2))
                        .dig(1)
                        .waitUntil("guard trapped", Route.guardTrapped(0))
                        .go(2).go(23).climb(0));
    }

    // ------------------------------------------------------------------ 1-03 Below the Surface

    @Test
    void belowTheSurface() {
        play("w1-03-below-the-surface")
                .go(5).go(17)           // both top-floor gold: there's no coming back up
                .go(9).dig(1)           // over the one dirt block in the second layer
                .go(8).dig(1)           // a second hole beside it
                .go(9)                  // drop into that one
                .dig(1)                 // dig the second layer under the first hole
                .go(10)                 // and fall through into the room
                .go(3)                  // room gold first
                .go(13).land()          // the odd block is fake: into the vault
                .go(19).go(20).climb(0)
                .won();
    }

    @Test
    void belowTheSurfaceTheFakeBlockFirstStrandsYou() {
        assertFails("falling into the vault before the room's gold leaves it out of reach", () ->
                play("w1-03-below-the-surface")
                        .go(5).go(17)
                        .go(9).dig(1).go(8).dig(1).go(9).dig(1).go(10)
                        .go(13).go(3));
    }

}
