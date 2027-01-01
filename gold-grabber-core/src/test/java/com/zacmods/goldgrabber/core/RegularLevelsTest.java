package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * The regular (harder) levels at the end of each world: each won by a scripted solution against the
 * real guards, with "teeth" tests where there's a tempting wrong move.
 */
class RegularLevelsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /**
     * Follow a route written in short steps (as the design-time solver prints them): gN go to column
     * N, cN climb to row N, dN dig (-1 left, 1 right), uN use the item, wN wait N ticks, tN wait until
     * guard N is trapped, k drop, l land.
     */
    private static Route follow(Route r, String steps) {
        for (String st : steps.trim().split("\\s+")) {
            String arg = st.substring(1);
            switch (st.charAt(0)) {
                case 'g' -> r.go(Integer.parseInt(arg));
                case 'c' -> r.climb(Integer.parseInt(arg));
                case 'd' -> r.dig(Integer.parseInt(arg));
                case 'u' -> r.use(Integer.parseInt(arg));
                case 'w' -> r.waitTicks(Integer.parseInt(arg));
                case 'k' -> r.drop();
                case 'l' -> r.land();
                case 't' -> r.waitUntil("guard " + arg + " trapped", Route.guardTrapped(Integer.parseInt(arg)));
                case 'b' -> r.waitUntil("the blast", bs -> bs.bombs().isEmpty());
                case 'n' -> {
                    String[] q = arg.split(":");
                    r.waitUntil("guard close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
                }
                default -> throw new IllegalArgumentException(st);
            }
        }
        return r;
    }

    private static void assertFails(String why, Runnable route) {
        try {
            route.run();
        } catch (Route.Failed expected) {
            return;
        }
        fail(why);
    }

    // ------------------------------------------------------------------ 1-14 One Way Down

    @Test
    void oneWayDown() {
        play("w1-07-one-way-down")
                .go(2).go(22)               // both top golds first: there's no coming back up
                .go(17).dig(-1).go(16).land()   // into the RIGHT shelf, the higher one
                .go(21)
                .go(12).land()              // walk off its edge into the left room
                .go(2)
                .go(8).dig(1).go(9).land()  // the higher shelf again: right first
                .go(10)
                .go(6).land()
                .go(2)
                .go(3).dig(1).go(4).land()  // the bottom, and the guard
                .dig(1)
                .waitUntil("guard trapped", Route.guardTrapped(0))
                .go(21)
                .go(25).climb(0)
                .won();
    }

    @Test
    void oneWayDownTheNearestDropStrandsYou() {
        assertFails("dropping into the left room first should cut off the right shelf", () ->
                play("w1-07-one-way-down")
                        .go(2).go(22).go(4).dig(-1).go(3).land()
                        .go(21));
    }

    @Test
    void oneWayDownTheSecondNearestDropStrandsYouToo() {
        assertFails("dropping to the low shelf first should cut off the high one", () ->
                play("w1-07-one-way-down")
                        .go(2).go(22)
                        .go(17).dig(-1).go(16).land().go(21).go(12).land()
                        .go(2).dig(1).go(3).land()
                        .go(10));
    }

    // ------------------------------------------------------------------ 1-15 Switchback

    @Test
    void switchback() {
        play("w1-08-switchback")
                .waitTicks(120)             // let the first guard come down to you...
                .dig(1).waitUntil("first trapped", Route.guardTrapped(1))
                .go(3)                      // ...he dropped the gold he took on the way
                .go(9).dig(1).waitUntil("second trapped", Route.guardTrapped(0))
                .go(18).go(20).climb(7)
                .go(14).go(2).go(3).climb(4)
                .waitTicks(30).dig(1).waitUntil("trapped again", Route.guardTrapped(1))
                .go(11).dig(1).waitUntil("and the other", Route.guardTrapped(0))
                .go(19).go(20).climb(1)
                .climb(0)
                .won();
    }

    // ------------------------------------------------------------------ 1-16 Rope Bridge

    @Test
    void ropeBridge() {
        play("w1-09-rope-bridge")
                .go(2).go(9).drop().land()  // onto the first ledge
                .go(11).land()              // off it, onto the chasm floor
                .dig(1).dig(-1)             // they come down both ladders: a hole each side
                .waitUntil("left one trapped", Route.guardTrapped(0))
                .waitUntil("right one trapped", Route.guardTrapped(1))
                .go(6).climb(3)
                .go(13).drop().land()       // the low ledge
                .go(14).land()
                .go(19).climb(3)
                .go(16).drop().land()       // the last ledge
                .go(18).land()
                .go(19).climb(3)
                .go(24)
                .go(23).climb(0)
                .won();
    }

    @Test
    void ropeBridgeOneHoleIsNotEnough() {
        assertFails("with a hole on one side only, the other guard should get you", () ->
                play("w1-09-rope-bridge")
                        .go(2).go(9).drop().land().go(11).land()
                        .dig(1)
                        .waitUntil("trapped", Route.guardTrapped(0))
                        .waitUntil("trapped", Route.guardTrapped(1)));
    }

    // ------------------------------------------------------------------ 1-17 Dig Site

    @Test
    void digSite() {
        follow(play("w1-06-dig-site"),
                "g2 g14"                                            // the surface gold
                + " g2 d-1 g3 d-1 g4 d-1"                           // a three-wide trench over the left pocket, from its right
                + " g3 g2 d-1 g3 d-1 g2 d-1 g1 l"                   // down through three layers
                + " g2 d1 g1 d1 g2 d1 g3 l"                         // the pocket's gold, then two wide into the passage
                + " g6 g9 c5 g12"                                   // up the ladder into A: its gold
                + " d1 g11 d1 g12 d1 g13 l"                         // two wide through A's floor into B
                + " g16 g15 d1 g14 d1 g13 d1"                       // B's gold, then three wide through its floor
                + " g14 g15 d1 g14 d1 g15 d1 g16 l"
                + " g17 g3 g20 c0")
                .won();
    }

    @Test
    void digSiteTheMiddleFirstStrandsTheLeftGold() {
        assertFails("in through the middle, the left pocket's gold is out of reach for good", () ->
                follow(play("w1-06-dig-site"),
                        "g2 g14 g9 d1 g8 d1 g7 d1 g8 g9 d1 g8 d1 g9 d1 g10 l"
                        + " g12 d1 g11 d1 g12 d1 g13 l"
                        + " g16 g15 d1 g14 d1 g13 d1 g14 g15 d1 g14 d1 g15 d1 g16 l"
                        + " g17 g3 g20 c0"));
    }

    @Test
    void digSiteTwoWideIsNotEnough() {
        assertFails("a two-wide trench through three layers leaves you in a hole that fills in", () ->
                follow(play("w1-06-dig-site"), "g2 g14 g12 d1 g11 d1 g12 w200 g13"));
    }

    // ------------------------------------------------------------------ 1-18 Crossfire

    @Test
    void crossfire() {
        follow(play("w1-10-crossfire"),
                "g13 c6 g8 g20"             // up the middle, the middle floor's gold
                + " d1 d-1 w60"             // a hole each side and let them fall in
                + " g26 c9 g1 c1"           // round by the side ladders to the top
                + " g16 d1 g20"             // through the top floor onto the hidden bar
                + " g13 c1 g14 c0")
                .won();
    }

    // ------------------------------------------------------------------ 2-11 Quarry

    @Test
    void quarry() {
        play("w2-06-quarry")
                .go(6).go(10)
                .dig(1).go(11).land()           // into A, not B
                .go(13).go(15).holding(Item.PICKAXE)
                .go(16).land()                  // off A's edge into B
                .go(19)
                .go(17).dig(-1).go(16).land()   // B's floor at its LEFT end: you land left of the TNT
                .go(13).holding(Item.PICKAXE)
                .go(11)
                .go(17).holding(Item.PICKAXE)   // stand on the TNT, pickaxe in hand...
                .dig(1).holding(Item.TNT)       // ...break the floor: empty hands grab the TNT
                .go(18).land()
                .go(20)
                .go(14).use(-1)                 // the dirt wall
                .go(16).waitUntil("the blast", s -> s.bombs().isEmpty())
                .go(11)
                .go(23).climb(0)
                .won();
    }

    @Test
    void quarryTheNearChamberHasNoWayOn() {
        assertFails("breaking straight into B leaves no pickaxe for its floor", () ->
                play("w2-06-quarry")
                        .go(6).go(10).go(17).dig(1).go(18).land()
                        .go(19).go(16).dig(1));
    }

    @Test
    void quarryLandingRightOfTheTntCostsYouTheWall() {
        assertFails("carrying the TNT first means it's gone before the wall", () ->
                play("w2-06-quarry")
                        .go(6).go(10).dig(1).go(11).land().go(13).go(15).go(16).land().go(19)
                        .dig(1).go(20).land()
                        .go(13).holding(Item.TNT)
                        .use(-1).go(10).waitUntil("the blast", s -> s.bombs().isEmpty())
                        .go(13).go(11).go(17).dig(1).go(18).land().go(20)
                        .go(11));
    }

    // ------------------------------------------------------------------ 2-12 Demolition

    @Test
    void demolition() {
        follow(play("w2-07-demolition"),
                "g5 g7 u1 w40"              // the pair, both in one blast
                + " g11 g19"                // second TNT, and the ledge gold while it's quiet
                + " g14 u1 w40"             // the last guard and the wall together
                + " g15 k l g6 g12 g19"     // straight down, the hall's gold, through the gap
                + " g22 c0")
                .won();
    }

    @Test
    void demolitionTheWallFirstClosesBeforeYouGetThere() {
        assertFails("blasting the wall before the pair leaves no time to get through", () ->
                follow(play("w2-07-demolition"),
                        "g5 g14 u1 w40 g11 g7 u1 w40 g8 k l g6 g12 g19"));
    }

    // ------------------------------------------------------------------ 2-13 Rockslide

    @Test
    void rockslide() {
        follow(play("w2-08-rockslide"),
                "g13 g14 g16 g17 g19 u-1"   // a cobblestone wall on the top floor
                + " g19 g20 g19 g20 g22 g20 c1 g19 g20 c3 c4 c5 c6"
                + " g22 g20 g19 g17 g16 g14 g13 g11 g13 g14 d1 w20 d-1"
                + " g19 g1 g3 c2 g1 g3 c0")
                .won();
    }

    // ------------------------------------------------------------------ 2-14 Powder Keg

    @Test
    void powderKeg() {
        follow(play("w2-09-powder-keg"),
                "g6 g1 g2 c5 g13 c9"
                + " g4 u-1"                 // TNT for the guard on the stone floor
                + " g9 g1 g2 c6 g23 c9 g24 g23 c1 g24 g23 c0")
                .won();
    }

    // ------------------------------------------------------------------ 2-15 Deep Mine

    @Test
    void deepMine() {
        follow(play("w2-10-deep-mine"),
                "g20 g16 n0:3 d-1 t0"       // trap the surface guard on the dirt
                + " g2 g6 d1 g7 l"          // its gold and the pickaxe; break through into the middle
                + " g8 u1"                  // the cobblestone walls its guard out
                + " g5 g4 u-1 g7 b"         // TNT against the dirt wall; stand back
                + " g2 d-1 g1 l"            // the dead end's gold, down the shaft
                + " d1 t2 g3 d1 t3"         // the bottom pair, one trap each
                + " g23 g25 c0")
                .won();
    }

    @Test
    void deepMineWithoutTheWallTheMiddleGuardCornersYou() {
        assertFails("the middle guard follows you into the dead end", () ->
                follow(play("w2-10-deep-mine"), "g20 g16 n0:3 d-1 t0 g2 g6 d1 g7 l g8 g3 u-1 g5 g4 u-1 g7 b g2 d-1 g1 l"));
    }

    @Test
    void deepMineOneTrapDoesntStopTheBottomPair() {
        assertFails("the second bottom guard walks over the first and catches you", () ->
                follow(play("w2-10-deep-mine"),
                        "g20 g16 n0:3 d-1 t0 g2 g6 d1 g7 l g8 u1 g5 g4 u-1 g7 b g2 d-1 g1 l d1 t2 g10 g23 g25 c0"));
    }
}
