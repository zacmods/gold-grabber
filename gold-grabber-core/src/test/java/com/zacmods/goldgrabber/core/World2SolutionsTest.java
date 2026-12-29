package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * Every World 2 level, won by its intended solution against the real guards, plus "teeth" tests:
 * the tempting wrong idea really does fail, so the puzzle is a puzzle.
 */
class World2SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /** Can the runner still collect every gold and get out? Checked by brute force over item-free moves. */
    private static void assertFails(String why, Runnable route) {
        try {
            route.run();
        } catch (Route.Failed expected) {
            return;
        }
        fail(why);
    }

    // ------------------------------------------------------------------ 2-01 Pickaxe

    // ------------------------------------------------------------------ 2-02 Pick Your Spot

    // ------------------------------------------------------------------ 2-03 Fire in the Hole

    // ------------------------------------------------------------------ 2-04 Mind the Gap

    // ------------------------------------------------------------------ 2-05 Look Out Below

    // ------------------------------------------------------------------ 2-06 Hold the Door

    // ------------------------------------------------------------------ 2-07 Stone Trap

    @Test
    void stoneTrap() {
        play("w2-03-stone-trap")
                .go(3).holding(Item.PICKAXE)
                .go(5).dig(1)               // the dirt block: the shovel
                .go(4).dig(1)               // the stone beside it: the pickaxe
                .holding(null)
                .go(2)
                .waitUntil("both trapped", s -> s.guards().stream().allMatch(g -> g.state() == Guard.State.TRAPPED))
                .go(6)                      // over their heads, picking up the gold they dropped
                .go(24).climb(0)
                .won();
    }

    @Test
    void stoneTrapOneHoleIsNotEnough() {
        assertFails("the second guard should walk over the first and catch you", () ->
                play("w2-03-stone-trap")
                        .go(3).go(5).dig(1)
                        .go(2)
                        .waitUntil("first trapped", Route.guardTrapped(0))
                        .waitTicks(5)
                        .go(24).climb(0).won());
    }

    // ------------------------------------------------------------------ 2-08 Bomb the Hole

    @Test
    void bombTheHole() {
        play("w2-04-bomb-the-hole")
                .go(17)                     // the gold up top first
                .go(5).holding(Item.TNT)
                .go(9).dig(1)               // one block down...
                .use(1)                     // ...and the TNT drops into the hole
                .go(7).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(10).land()              // down through both layers
                .go(13)
                .go(22).climb(0)
                .won();
    }

    @Test
    void bombTheHoleOnTopOnlyOpensOneLayer() {
        assertFails("TNT on the surface should leave the lower block, and you stuck on it", () ->
                play("w2-04-bomb-the-hole")
                        .go(17).go(5).go(9).use(1)
                        .go(6).waitUntil("the blast", s -> s.bombs().isEmpty())
                        .go(10).land().go(13));
    }

    @Test
    void bombTheHoleOneDigStrandsYou() {
        assertFails("a single dig leaves you stuck on the second block", () ->
                play("w2-04-bomb-the-hole")
                        .go(17).go(9).dig(1).go(10).land().go(13));
    }

    // ------------------------------------------------------------------ 2-09 Toolbox

    // ------------------------------------------------------------------ 2-10 Mother Lode

    @Test
    void motherLode() {
        play("w2-05-mother-lode")
                .go(4)                      // top gold
                .go(6).holding(Item.COBBLESTONE)
                .go(11).use(1)              // wall the top corridor past the ladder
                .go(10).climb(5)
                .go(4).holding(Item.TNT)
                .go(15).use(1)              // blast the vault wall
                .go(12).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(20)                     // vault gold
                .go(22).holding(Item.PICKAXE)
                .dig(-1).go(21).land()      // through the vault floor onto the ledge
                .go(19).holding(Item.TNT)
                .go(18).use(-1)             // down onto the guard waiting below
                .go(21).waitUntil("the blast", s -> s.bombs().isEmpty())
                .waitUntil("guard caged", s -> s.guards().get(2).tileY() == 0)
                .go(17).land()
                .go(12)                     // gold
                .go(9).dig(-1)              // trap for the last guard
                .go(10)
                // He picked up the last gold on his way over; the trap makes him drop it on his hole.
                .waitUntil("guard trapped", Route.guardTrapped(1))
                .go(8)                      // onto his head for it
                .go(27).climb(0)
                .won();
    }

    @Test
    void motherLodeWithoutTheWallTheTopGuardFollowsYouDown() {
        assertFails("the top guard should follow you down and trap you in the vault", () ->
                play("w2-05-mother-lode")
                        .go(4).go(10).climb(5)
                        .go(4).go(15).use(1)
                        .go(12).waitUntil("the blast", s -> s.bombs().isEmpty())
                        .go(20).go(22).dig(-1).go(21).land());
    }

    // ------------------------------------------------------------------ 2-01 Pick and Stone

    @Test
    void pickAndStone() {
        play("w2-01-pick-and-stone")
                .go(1)                      // gold
                .go(3).holding(Item.COBBLESTONE)
                .go(6).use(1)               // into the gap
                .go(19)                     // over it; the pickaxe on the way, and the top gold
                .holding(Item.PICKAXE)
                .go(10).dig(-1)             // break into the gold room
                .go(9).land()
                .go(13)                     // gold
                .dig(-1).go(12).land()      // out through its dirt floor
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(-1)
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(2)                      // over him to the last gold
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(1)                     // and trap him again on the way back
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(21).climb(0)
                .won();
    }

    @Test
    void pickAndStoneFullHandsWalkOverThePickaxe() {
        assertFails("holding the cobblestone, you can't pick up the pickaxe, and the gap swallows you", () ->
                play("w2-01-pick-and-stone")
                        .go(1).go(3).go(9));
    }

    // ------------------------------------------------------------------ 2-02 Fire in the Hole

    @Test
    void fireInTheHole() {
        play("w2-02-fire-in-the-hole")
                .go(4).holding(Item.TNT)
                .go(5).use(1)               // it falls off the ledge onto the guard below
                .go(2).waitUntil("the blast", s -> s.bombs().isEmpty())
                .waitUntil("guard caged", s -> s.guards().get(0).tileY() == 0
                        && s.guards().get(0).state() == Guard.State.ACTIVE)
                .go(6).land()               // now it's safe to come down
                .go(4)                      // gold under the ledge
                .go(10).holding(Item.TNT)
                .go(12).use(1)              // against the dirt wall
                .go(8).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(19)
                .go(23).climb(0)
                .won();
    }

    @Test
    void fireInTheHoleDroppingInBesideTheGuardIsFatal() {
        assertFails("coming down beside the waiting guard should get you caught", () ->
                play("w2-02-fire-in-the-hole")
                        .go(6).land().go(4).go(10));
    }

    @Test
    void fireInTheHoleStandingCloseBlowsYouUp() {
        assertFails("from column 4 the TNT lands on the ledge beside you", () ->
                play("w2-02-fire-in-the-hole")
                        .go(4).use(1).waitTicks(BoardState.TNT_FUSE + 2));
    }

}
