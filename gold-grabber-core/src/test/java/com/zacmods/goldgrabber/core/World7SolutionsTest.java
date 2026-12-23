package com.zacmods.goldgrabber.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/**
 * World 7, the Woodland Mansion: nothing new again. The hidden exit ladder becomes part of the
 * puzzle, alongside the old tools. Every level won against the real guards, and the tempting
 * wrong move shown to fail.
 */
class World7SolutionsTest {

    private static Route play(String name) {
        return new Route(new BoardState(BuiltInLevels.load(name), Rules.classic(), 1L, new ClassicBrain()));
    }

    /**
     * Follow a route in short steps: gN go to column N, eN walk toward column N until a portal takes
     * you, cN climb to row N, dN dig, uN use the item, wN wait, tN wait until guard N is trapped,
     * k drop, l land, b wait for the blast, F&lt;guard&gt;:&lt;x&gt;:&lt;y&gt; wait until that guard is in that cell,
     * n&lt;guard&gt;:&lt;tiles&gt; wait until that guard is that close on your row.
     */
    private static Route follow(Route r, String steps) {
        for (String st : steps.trim().split("\\s+")) {
            String arg = st.substring(1);
            switch (st.charAt(0)) {
                case 'g' -> r.go(Integer.parseInt(arg));
                case 'e' -> r.enter(Integer.parseInt(arg));
                case 'c' -> r.climb(Integer.parseInt(arg));
                case 'd' -> r.dig(Integer.parseInt(arg));
                case 'u' -> r.use(Integer.parseInt(arg));
                case 'w' -> r.waitTicks(Integer.parseInt(arg));
                case 't' -> r.waitUntil("guard " + arg + " trapped", Route.guardTrapped(Integer.parseInt(arg)));
                case 'k' -> r.drop();
                case 'l' -> r.land();
                case 'b' -> r.waitUntil("the blast", s -> s.bombs().isEmpty());
                case 'F' -> {
                    String[] q = arg.split(":");
                    int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                    r.waitUntil("guard " + id + " at " + gx + "," + gy,
                            s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy);
                }
                case 'n' -> {
                    String[] q = arg.split(":");
                    r.waitUntil("guard " + q[0] + " close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
                }
                default -> throw new IllegalArgumentException(st);
            }
        }
        return r;
    }

    private static void wins(String level, String steps) {
        follow(play(level), steps).won();
    }

    /** Following these steps gets you caught or stuck, or leaves the board unfinished. */
    private static void fails(String why, String level, String steps) {
        try {
            follow(play(level), steps).won();
        } catch (Route.Failed expected) {
            return;
        }
        fail(why);
    }

    @Test
    void excuseMe() {
        wins("w7-01-excuse-me", "g9 u1 F0:10:2 g23 g1 c0");
    }

    @Test
    void excuseMeAHoleDoesntHoldHimLongEnough() {
        fails("he climbs out before you're back", "w7-01-excuse-me", "g9 n0:2 d1 t0 g23 g1 c0");
    }

    @Test
    void mindTheBridge() {
        wins("w7-02-mind-the-bridge", "d1 g8 c3 u1 c2 g5 b g8 u1 g23 c0");
    }

    @Test
    void mindTheBridgeCobblestoneFirstAndTheTntBlowsItUp() {
        fails("the blast takes the bridge with it", "w7-02-mind-the-bridge", "g8 u1 c4 g6 g8 c2 u1 g5 b g20");
    }

    @Test
    void sinking() {
        wins("w7-03-sinking", "g9 d-1 g10 d-1 g11 d-1 g12 d-1 g9 d-1 g10 d-1 g11 d-1 g9 d-1 g10 d-1 g9 d-1 g4 g22 c0");
    }

    @Test
    void sinkingATrenchThreeWideRunsOutOfRoom() {
        fails("one layer short", "w7-03-sinking", "g9 d-1 g10 d-1 g11 d-1 g9 d-1 g10 d-1 g9 d-1 g4");
    }

    @Test
    void leapOfFaith() {
        wins("w7-04-leap-of-faith", "g5 d1 g4 d1 g1 g3 t0 t1 w150 g28 g27 g28 c0");
    }

    @Test
    void leapOfFaithRunningForItGetsYouCaught() {
        fails("they're between you and the shaft", "w7-04-leap-of-faith", "g1 g28");
    }

    @Test
    void theLastLadder() {
        wins("w7-05-the-last-ladder", "g2 F1:13:3 g22 g14 u-1 g26 g13 c0");
    }

    @Test
    void theLastLadderWithoutTheFreezeHeClimbsOutIntoYou() {
        fails("the top guard is in the exit", "w7-05-the-last-ladder", "g2 F1:13:3 g26 g13 c0");
    }

    @Test
    void theWoodlandMansion() {
        wins("w7-06-the-woodland-mansion",
                "g4 g9 g7 d-1 g8 d-1 g9 d-1 g7 d-1 g8 d-1 g7 d-1 g6"   // the attic: a trench, landing left of the cobblestone
                        + " g2 g8 u1 g6 b g8 u1 g16"                      // the hall: TNT, then the bridge
                        + " g19 c10 g12 g2 F1:22:11 g21 u1 g28 g22 c0");  // the cellar: freeze the top one
    }

    @Test
    void theWoodlandMansionLandingOnTheCobblestone() {
        fails("you can't pick up the TNT, and the wall stays shut", "w7-06-the-woodland-mansion",
                "g4 g9 g7 d-1 g8 d-1 g9 d-1 g7 d1 g6 d1 g8 d-1 g7 g8 u1 g16");
    }

    @Test
    void theWoodlandMansionWithoutTheFreeze() {
        fails("the top guard climbs out into you", "w7-06-the-woodland-mansion",
                "g4 g9 g7 d-1 g8 d-1 g9 d-1 g7 d-1 g8 d-1 g7 d-1 g6 g2 g8 u1 g6 b g8 u1 g16 g19 c10 g2 g28 g22 c0");
    }
}
