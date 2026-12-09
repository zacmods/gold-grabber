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

    private static java.util.function.Predicate<BoardState> guardAt(int id, int x, int y) {
        return s -> s.guards().get(id).tileX() == x && s.guards().get(id).tileY() == y
                && s.guards().get(id).offX() == 0 && s.guards().get(id).offY() == 0;
    }

    @Test
    void runAndClimb() {
        play("w1-01-run-and-climb")
                .go(6)                  // gold on the ground
                .go(14).climb(4)        // up to the middle floor
                .go(16)                 // gold
                .go(14).climb(7)
                .go(1).climb(2)         // up the long ladder
                .go(3).go(10)           // last two gold: the escape ladder appears
                .go(17).climb(0)
                .won();
    }

    @Test
    void handOverHand() {
        play("w1-02-hand-over-hand")
                .go(9)                  // gold on the ground
                .go(1).climb(1)
                .go(5).drop()           // along the bar, let go over the first shelf
                .go(3)                  // walk off the shelf back to the ground
                .go(1).climb(1)
                .go(13).drop()          // the second shelf
                .go(15)
                .go(18).climb(1)
                .go(16)                 // last gold, on the right platform
                .go(0).climb(0)         // back along the bar to the escape ladder
                .won();
    }

    @Test
    void digDown() {
        play("w1-03-dig-down")
                .go(8)                  // gold on the top floor
                .go(3).dig(1).go(4)     // into the first pocket
                .dig(1).go(5)           // second pocket
                .dig(-1).go(4)          // third pocket
                .dig(1).go(5)           // down to the bottom corridor
                .go(10)                 // last gold
                .go(15).climb(1)
                .go(14).climb(0)
                .won();
    }

    @Test
    void firstGuard() {
        play("w1-04-first-guard")
                .go(7)
                .waitUntil("guard close", Route.guardWithin(0, 4))
                .dig(1)
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(18)                 // across his head to the last gold
                .go(19).climb(0)
                .won();
    }

    @Test
    void steppingStone() {
        play("w1-05-stepping-stone")
                .go(4)
                .waitUntil("guard in the gap", guardAt(0, 10, 6))
                .go(19)                 // over his head, collecting the last two gold
                .climb(0)
                .won();
    }

    @Test
    void twoSides() {
        play("w1-06-two-sides")
                .waitUntil("guards close", Route.guardWithin(0, 6))
                .dig(-1).dig(1)
                .waitUntil("both trapped", s -> s.guards().get(0).state() == Guard.State.TRAPPED
                        && s.guards().get(1).state() == Guard.State.TRAPPED)
                .go(12)                 // gold the right guard dropped
                .go(10)                 // gold the left guard dropped: the ladder appears here
                .climb(0)
                .won();
    }

    @Test
    void doubleDig() {
        play("w1-07-double-dig")
                .go(5)                  // the top-floor gold first: there's no coming back up
                .go(9).dig(1)           // hole above the one dirt block in the second layer
                .go(8).dig(1)           // step back, second hole beside it
                .go(9)                  // drop into it
                .dig(1)                 // dig the second layer under the first hole
                .go(10)                 // and fall through into the room below
                .go(2).go(15)           // the rest of the gold: the escape ladder appears
                .go(17).climb(0)
                .won();
    }

    @Test
    void hiddenDoor() {
        play("w1-08-hidden-door")
                .go(8)                  // gold on the top floor
                .go(13).land()          // the odd block out is fake: into the vault
                .go(10)                 // vault gold on the way
                .dig(1).go(11)          // dig through the vault floor into the corridor
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(-1)
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(3)                  // over him to the last gold
                .waitUntil("guard out again", s -> s.guards().get(0).state() == Guard.State.ACTIVE)
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(1)                 // trap him a second time on the way back
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(19).climb(0)        // the exit ladder rises in the shaft on the right
                .won();
    }

    @Test
    void buryHim() {
        play("w1-09-bury-him")
                .go(14)                 // gold on the top floor
                .go(4)                  // drop down the gap into the corridor
                .go(6).dig(1)           // dig right away, so the hole fills in while he's in it
                .waitUntil("guard buried", s -> s.guards().get(0).state() == Guard.State.DEAD)
                .waitUntil("guard back, in the cage", s -> s.guards().get(0).state() == Guard.State.ACTIVE)
                .go(22)                 // the corridor is clear: last gold
                .go(4).climb(0)         // the escape ladder rises through the gap
                .won();
    }

    @Test
    void bait() {
        play("w1-10-bait")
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
        play("w1-11-gold-thief")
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

    @Test
    void chainDig() {
        java.util.function.Predicate<BoardState> allTrapped = s -> s.guards().stream()
                .allMatch(g -> g.state() == Guard.State.TRAPPED);
        play("w1-12-chain-dig")
                .go(8).dig(1)           // first hole, furthest out
                .go(7).dig(1)           // step back, second hole beside it
                .waitUntil("both trapped", allTrapped)
                .go(22)                 // across both heads to the gold
                .go(23).climb(0)
                .won();
    }

    @Test
    void theGauntlet() {
        play("w1-13-the-gauntlet")
                // Top floor: bury the guard, or he follows you down into the vault.
                .go(2).dig(1)
                .waitUntil("top guard buried", s -> s.guards().get(0).state() == Guard.State.DEAD)
                .waitUntil("top guard in the cage", s -> s.guards().get(0).state() == Guard.State.ACTIVE)
                .go(20)                 // top gold
                .go(24).climb(8)        // down to the middle floor
                .go(18)                 // middle gold, right of the hidden door
                .go(12).land()          // the hidden door: into the vault
                .go(10)                 // vault gold
                .go(12).dig(1)          // double dig out of the vault
                .go(11).dig(1)
                .go(12).dig(1)
                .go(13)                 // into the bottom corridor
                .dig(1)                 // dig at once: bury the second guard too
                .go(3)                  // last gold
                .waitUntil("bottom guard buried", s -> s.guards().get(1).state() == Guard.State.DEAD)
                .go(27).climb(0)
                .won();
    }

    // ------------------------------------------------------------------ the puzzles have teeth

    @Test
    void chainDigOneHoleIsNotEnough() {
        Route r = play("w1-12-chain-dig").go(8).dig(1);
        try {
            r.waitTicks(400);
        } catch (Route.Failed caught) {
            return;   // the second guard walked over the first and caught the runner
        }
        org.junit.jupiter.api.Assertions.fail("with one hole the runner should have been caught\n" + r.board().toAscii());
    }


    @Test
    void goldThiefDawdlingLosesTheGoldInThePit() {
        Route r = play("w1-11-gold-thief").go(4).waitTicks(120);
        Guard g = r.board().guards().get(0);
        org.junit.jupiter.api.Assertions.assertTrue(g.tileX() == 8 && g.tileY() == 6 && g.isCarryingGold(),
                "left on the platform, the thief should carry the gold into the pit\n" + r.board().toAscii());
    }


    @Test
    void buryHimDiggingLateDoesNotWork() {
        Route r = play("w1-09-bury-him").go(14).go(4).go(6)
                .waitUntil("guard close", Route.guardWithin(0, 3))
                .dig(1)
                .waitUntil("guard trapped", Route.guardTrapped(0));
        r.waitUntil("hole closed", s -> s.holes().isEmpty() || s.guards().get(0).state() != Guard.State.TRAPPED);
        org.junit.jupiter.api.Assertions.assertTrue(
                r.board().guards().get(0).state() != Guard.State.DEAD,
                "dug late, the guard should climb out instead of being buried");
    }

    @Test
    void baitStayingUpTopTheGuardNeverFillsTheGap() {
        Route r = play("w1-10-bait").waitTicks(600);
        Guard g = r.board().guards().get(0);
        org.junit.jupiter.api.Assertions.assertFalse(g.tileX() == 12 && g.tileY() == 5,
                "without bait the guard shouldn't drop into the gap");
    }
}
