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
}
