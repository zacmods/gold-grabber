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

    @Test
    void pickaxe() {
        play("w2-01-pickaxe")
                .go(5).holding(Item.PICKAXE)
                .go(6).dig(1)               // break the stone over the gold room
                .go(7).land()
                .go(8)                      // gold
                .dig(-1).go(7).land()       // out through the dirt floor (the shovel; no pickaxe left)
                .go(22).climb(1)
                .go(14)                     // the last gold, up top
                .go(22).climb(0)
                .won();
    }

    // ------------------------------------------------------------------ 2-02 Pick Your Spot

    @Test
    void pickYourSpot() {
        play("w2-02-pick-your-spot")
                .go(12).holding(Item.PICKAXE)
                .go(5).dig(-1)              // into the LEFT room, where the second pickaxe is
                .go(4).land()
                .go(5).go(7).holding(Item.PICKAXE)
                .go(8).dig(1).go(9).land()  // out through the floor
                .go(24).climb(1)
                .go(15).dig(1)              // now the right room
                .go(16).land().go(17)
                .dig(1).go(18).land()
                .go(24).climb(0)
                .won();
    }

    @Test
    void pickYourSpotRightRoomFirstStrandsYou() {
        assertFails("the left room should be out of reach once the pickaxe is spent on the right", () ->
                play("w2-02-pick-your-spot")
                        .go(12)
                        .go(15).dig(1).go(16).land().go(17)
                        .dig(1).go(18).land()
                        .go(24).climb(1)
                        .go(5).dig(-1));    // no pickaxe left: the stone won't break
    }

    // ------------------------------------------------------------------ 2-03 Fire in the Hole

    @Test
    void fireInTheHole() {
        play("w2-03-fire-in-the-hole")
                .go(3).holding(Item.TNT)
                .go(5).use(1)               // tossed against the wall
                .go(2).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(10)                     // through the gap, gold
                .go(14).holding(Item.TNT)
                .go(16).use(1)
                .go(13).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(21)
                .go(22).climb(0)
                .won();
    }

    @Test
    void fireInTheHoleStandingCloseGetsYouCaught() {
        assertFails("standing next to the TNT should be fatal", () ->
                play("w2-03-fire-in-the-hole")
                        .go(3).go(5).use(1)
                        .waitTicks(BoardState.TNT_FUSE + 2));
    }

    // ------------------------------------------------------------------ 2-04 Mind the Gap

    @Test
    void mindTheGap() {
        play("w2-04-mind-the-gap")
                .go(3).holding(Item.COBBLESTONE)
                .go(6).use(1)               // fills the shallow pit
                .go(9).holding(Item.COBBLESTONE)
                .go(15).use(1)              // the deep pit: first block to the bottom...
                .go(11).holding(Item.COBBLESTONE)
                .go(15).use(1)              // ...second on top of it
                .go(20)
                .go(25).climb(0)
                .won();
    }

    @Test
    void mindTheGapOneBlockInTheDeepPitIsNotEnough() {
        assertFails("one block in the deep pit should leave you stuck in it", () ->
                play("w2-04-mind-the-gap")
                        .go(3).go(6).use(1)
                        .go(9).go(15).use(1)
                        .go(20));
    }

    // ------------------------------------------------------------------ 2-05 Look Out Below

    @Test
    void lookOutBelow() {
        play("w2-05-look-out-below")
                .go(4).holding(Item.TNT)
                .go(5).use(1)               // it falls off the ledge onto the guard below
                .go(2).waitUntil("the blast", s -> s.bombs().isEmpty())
                .waitUntil("guard gone", s -> s.guards().get(0).state() == Guard.State.DEAD)
                .waitUntil("guard caged", s -> s.guards().get(0).tileY() == 0
                        && s.guards().get(0).state() == Guard.State.ACTIVE)
                .go(6).land()               // now it's safe to come down
                .go(4).go(19)
                .go(23).climb(0)
                .won();
    }

    @Test
    void lookOutBelowDroppingInIsFatal() {
        assertFails("coming down beside the waiting guard should get you caught", () ->
                play("w2-05-look-out-below")
                        .go(6).land().go(4).go(19));
    }

    @Test
    void lookOutBelowTossingTooEarlyBlowsYouUp() {
        assertFails("from column 4 the TNT lands on the ledge beside you", () ->
                play("w2-05-look-out-below")
                        .go(4).use(1).waitTicks(BoardState.TNT_FUSE + 2));
    }

    // ------------------------------------------------------------------ 2-06 Hold the Door

    @Test
    void holdTheDoor() {
        play("w2-06-hold-the-door")
                .go(4)                      // gold
                .go(6).holding(Item.COBBLESTONE)
                .go(10).use(1)              // wall the corridor just past the ladder
                .go(9).climb(4)
                .go(20)                     // gold at the end of the dead end
                .go(9).climb(1)
                .go(0).climb(0)
                .won();
    }

    @Test
    void holdTheDoorWithoutTheWallHeCornersYou() {
        assertFails("the guard should follow you down and corner you", () ->
                play("w2-06-hold-the-door")
                        .go(4).go(9).climb(4)
                        .go(20).go(9).climb(1));
    }

    @Test
    void holdTheDoorWallingTheWrongSideShutsYouOut() {
        assertFails("a wall before the ladder keeps you out of the dead end", () ->
                play("w2-06-hold-the-door")
                        .go(4).go(6).go(7).use(1)
                        .go(9));
    }

    // ------------------------------------------------------------------ 2-07 Stone Trap

    @Test
    void stoneTrap() {
        play("w2-07-stone-trap")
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
                play("w2-07-stone-trap")
                        .go(3).go(5).dig(1)
                        .go(2)
                        .waitUntil("first trapped", Route.guardTrapped(0))
                        .waitTicks(5)
                        .go(24).climb(0).won());
    }

    // ------------------------------------------------------------------ 2-08 Bomb the Hole

    @Test
    void bombTheHole() {
        play("w2-08-bomb-the-hole")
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
                play("w2-08-bomb-the-hole")
                        .go(17).go(5).go(9).use(1)
                        .go(6).waitUntil("the blast", s -> s.bombs().isEmpty())
                        .go(10).land().go(13));
    }

    @Test
    void bombTheHoleOneDigStrandsYou() {
        assertFails("a single dig leaves you stuck on the second block", () ->
                play("w2-08-bomb-the-hole")
                        .go(17).go(9).dig(1).go(10).land().go(13));
    }

    // ------------------------------------------------------------------ 2-09 Toolbox

    @Test
    void toolbox() {
        play("w2-09-toolbox")
                .go(8).holding(Item.PICKAXE)
                .go(5).dig(-1)              // break in on the LEFT of the cobblestone
                .go(4).land()
                .go(2)                      // gold
                .go(3).holding(Item.TNT)
                .go(7).holding(Item.TNT)    // full hands walk over the cobblestone
                .use(1)                     // TNT beside the dirt wall
                .go(5).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(6).holding(Item.COBBLESTONE)
                .go(13).use(1)              // fill the pit
                .go(20)
                .go(25).climb(0)
                .won();
    }

    @Test
    void toolboxLandingOnTheRightLeavesYouHoldingTheWrongThing() {
        assertFails("landing right of the cobblestone makes you carry it, and the wall stays shut", () ->
                play("w2-09-toolbox")
                        .go(8).dig(-1).go(7).land()
                        .go(2).go(3)
                        .holding(Item.TNT));
    }

    // ------------------------------------------------------------------ 2-10 Mother Lode

    @Test
    void motherLode() {
        play("w2-10-mother-lode")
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
                play("w2-10-mother-lode")
                        .go(4).go(10).climb(5)
                        .go(4).go(15).use(1)
                        .go(12).waitUntil("the blast", s -> s.bombs().isEmpty())
                        .go(20).go(22).dig(-1).go(21).land());
    }
}
